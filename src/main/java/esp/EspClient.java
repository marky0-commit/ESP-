package esp;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.Nameable;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EspClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("esp-plus");
	public static EspConfig config;

	private static final long CONTAINER_SCAN_TICKS = 20;
	private static ClientLevel scannedLevel;
	private static long lastContainerScan = Long.MIN_VALUE;
	private static List<ContainerMark> containerMarks = List.of();

	@Override
	public void onInitializeClient() {
		config = EspConfig.load(LOGGER);

		KeyMapping toggle = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("Toggle ESP+", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, KeyMapping.Category.MISC));
		KeyMapping settings = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("ESP+ Settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, KeyMapping.Category.MISC));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (toggle.consumeClick()) {
				if (mc.gui.screen() != null) continue;
				config.enabled = !config.enabled;
				config.save(LOGGER);
				// Local chat only: LocalPlayer.sendSystemMessage never goes to the server.
				if (mc.player != null) mc.player.sendSystemMessage(Component.literal("ESP: " + (config.enabled ? "ON" : "OFF"))
					.withStyle(config.enabled ? ChatFormatting.GREEN : ChatFormatting.RED));
			}
			while (settings.consumeClick()) {
				if (mc.gui.screen() == null) mc.setScreenAndShow(new EspScreen());
			}
		});

		HudElementRegistry.addLast(EspHud.ID, new EspHud());
	}

	public static boolean isSpectator(AbstractClientPlayer player) {
		return player.isSpectator() || player.gameMode() == GameType.SPECTATOR;
	}

	// Used by the glow mixin: every entity the render loop currently tracks.
	public static boolean isTarget(Entity entity) {
		Minecraft mc = Minecraft.getInstance();
		EspConfig cfg = config;
		if (cfg == null || !cfg.enabled || entity == null || mc.player == null || entity == mc.player) return false;
		if (entity.distanceToSqr(mc.player) > (double) cfg.range * cfg.range) return false;

		if (entity instanceof AbstractClientPlayer player) {
			if (!cfg.players || cfg.isIgnored(player.getScoreboardName())) return false;
			if (isSpectator(player)) return cfg.spectators;
			if (player.isInvisible()) return cfg.invisible;
			return true;
		}
		if (entity instanceof ItemEntity) return cfg.items;
		if (entity instanceof Enemy) return cfg.hostile && cfg.mobAllowed(entity.getType());
		if (entity instanceof Mob) return cfg.passive && cfg.mobAllowed(entity.getType());
		return false;
	}

	// Called every frame while vanilla collects debug gizmos; always-on-top gizmos draw through walls.
	public static void emit(float partialTicks) {
		Minecraft mc = Minecraft.getInstance();
		EspConfig cfg = config;
		if (cfg == null || !cfg.enabled || mc.level == null || mc.player == null) return;

		Vector3fc fwd = mc.gameRenderer.mainCamera().forwardVector();
		Vec3 tracerStart = mc.gameRenderer.mainCamera().position().add(fwd.x(), fwd.y(), fwd.z());

		for (Entity entity : mc.level.entitiesForRendering()) {
			if (entity == mc.player || !entity.isAlive() || entity.isRemoved() || !isTarget(entity)) continue;

			Vec3 pos = entity.getPosition(partialTicks);
			AABB box = entity.getBoundingBox().move(pos.subtract(entity.position()));
			draw(box, label(entity), color(entity), tracerStart);
		}

		if (cfg.containers) drawContainers(mc, tracerStart);
	}

	private static void draw(AABB box, String label, int color, Vec3 tracerStart) {
		EspConfig cfg = config;
		if (cfg.box) Gizmos.cuboid(box, GizmoStyle.stroke(color, 2f)).setAlwaysOnTop();
		if (cfg.tracer) Gizmos.line(tracerStart, box.getCenter(), color, 1.5f).setAlwaysOnTop();
		if (cfg.labels && label != null) {
			Gizmos.billboardText(label, new Vec3(box.getCenter().x, box.maxY + 0.4, box.getCenter().z),
				TextGizmo.Style.forColorAndCentered(color)).setAlwaysOnTop();
		}
	}

	private static int color(Entity entity) {
		EspConfig cfg = config;
		if (entity instanceof AbstractClientPlayer player && cfg.isTeam(player.getScoreboardName())) {
			return cfg.teamColor;
		}
		if (entity instanceof AbstractClientPlayer player) {
			if (isSpectator(player)) return 0xFFB060FF;
			if (player.isInvisible()) return 0xFFFF66CC;
			LivingEntity living = player;
			float frac = Math.clamp(living.getHealth() / living.getMaxHealth(), 0f, 1f);
			return ARGB.color(255, (int) (255 * (1 - frac)), (int) (255 * frac), 0);
		}
		if (entity instanceof Enemy) return EspCategory.HOSTILE.color;
		if (entity instanceof LivingEntity) return EspCategory.PASSIVE.color;
		return EspCategory.ITEMS.color;
	}

	private static String label(Entity entity) {
		if (entity instanceof LivingEntity living) {
			String name = living.getName().getString();
			if (living instanceof AbstractClientPlayer player) {
				String prefix = "";
				if (isSpectator(player)) prefix += "[SPEC] ";
				else if (player.isInvisible()) prefix += "[VANISH] ";
				if (config.isTeam(player.getScoreboardName())) prefix += "\u2605 ";
				name = prefix + name;
			}
			return String.format(Locale.ROOT, "%s  %.1f HP", name, living.getHealth());
		}
		if (entity instanceof ItemEntity item) {
			ItemStack stack = item.getItem();
			return stack.getCount() > 1
				? stack.getHoverName().getString() + " x" + stack.getCount()
				: stack.getHoverName().getString();
		}
		return entity.getName().getString();
	}

	private static void drawContainers(Minecraft mc, Vec3 tracerStart) {
		long now = mc.level.getGameTime();
		if (mc.level != scannedLevel || now < lastContainerScan || now - lastContainerScan >= CONTAINER_SCAN_TICKS) {
			containerMarks = scanContainers(mc.level, mc.player.position(), config.range);
			scannedLevel = mc.level;
			lastContainerScan = now;
		}

		for (ContainerMark mark : containerMarks) {
			AABB box = new AABB(mark.pos());
			draw(box, mark.name(), EspCategory.CONTAINERS.color, tracerStart);
		}
	}

	private static List<ContainerMark> scanContainers(ClientLevel level, Vec3 center, int range) {
		List<ContainerMark> found = new ArrayList<>();
		double rangeSqr = (double) range * range;
		int centerChunkX = center.x() < 0 ? (int) Math.floor(center.x() / 16.0) : (int) (center.x() / 16.0);
		int centerChunkZ = center.z() < 0 ? (int) Math.floor(center.z() / 16.0) : (int) (center.z() / 16.0);
		int chunkRadius = (range >> 4) + 1;

		for (int chunkX = centerChunkX - chunkRadius; chunkX <= centerChunkX + chunkRadius; chunkX++) {
			for (int chunkZ = centerChunkZ - chunkRadius; chunkZ <= centerChunkZ + chunkRadius; chunkZ++) {
				LevelChunk chunk = level.getChunk(chunkX, chunkZ);
				if (chunk == null) continue;
				for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
					if (!(blockEntity instanceof Container)) continue;
					if (!config.containerAllowed(blockEntity.getType())) continue;
					BlockPos pos = blockEntity.getBlockPos();
					if (Vec3.atCenterOf(pos).distanceToSqr(center) > rangeSqr) continue;
					String name = blockEntity instanceof Nameable nameable ? nameable.getName().getString() : "Container";
					found.add(new ContainerMark(pos, name));
				}
			}
		}
		return found;
	}

	private record ContainerMark(BlockPos pos, String name) {
	}
}
