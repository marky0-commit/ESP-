package esp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

public final class EspConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("esp.json");

	public boolean enabled = true;
	public boolean hud = true;

	public boolean box = true;
	public boolean tracer = true;
	public boolean labels = true;
	public boolean glow = true;
	public int range = 64;

	public boolean players = true;
	public boolean hostile = true;
	public boolean passive = false;
	public boolean items = false;
	public boolean containers = true;

	public boolean spectators = true;
	public boolean invisible = true;

	// null means "all types"; a set narrows tracking to the listed registry ids.
	public Set<String> mobFilter;
	public Set<String> containerFilter;

	public int teamColor = 0xFF55FFFF;
	public Set<String> team = new LinkedHashSet<>();
	public Set<String> ignored = new LinkedHashSet<>();

	public static EspConfig load(Logger logger) {
		if (Files.exists(FILE)) {
			try {
				EspConfig config = GSON.fromJson(Files.readString(FILE), EspConfig.class);
				if (config != null) {
					config.normalize();
					return config;
				}
			} catch (Exception e) {
				logger.warn("Could not read {}, using defaults", FILE, e);
			}
		}
		EspConfig config = new EspConfig();
		config.save(logger);
		return config;
	}

	public void save(Logger logger) {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			logger.warn("Could not save {}", FILE, e);
		}
	}

	private void normalize() {
		if (team == null) team = new LinkedHashSet<>();
		if (ignored == null) ignored = new LinkedHashSet<>();
		range = Math.clamp(range, 8, 128);
	}

	public boolean category(EspCategory category) {
		return switch (category) {
			case PLAYERS -> players;
			case HOSTILE -> hostile;
			case PASSIVE -> passive;
			case ITEMS -> items;
			case CONTAINERS -> containers;
		};
	}

	public void setCategory(EspCategory category, boolean value) {
		switch (category) {
			case PLAYERS -> players = value;
			case HOSTILE -> hostile = value;
			case PASSIVE -> passive = value;
			case ITEMS -> items = value;
			case CONTAINERS -> containers = value;
		}
	}

	public boolean isTeam(String name) {
		return contains(team, name);
	}

	public boolean mobAllowed(EntityType<?> type) {
		if (mobFilter == null) return true;
		Identifier id = EntityType.getKey(type);
		return id != null && mobFilter.contains(id.toString());
	}

	public boolean containerAllowed(BlockEntityType<?> type) {
		if (containerFilter == null) return true;
		Identifier id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
		return id != null && containerFilter.contains(id.toString());
	}

	public void setMobFilter(Set<String> filter) {
		mobFilter = filter == null ? null : new LinkedHashSet<>(filter);
	}

	public void setContainerFilter(Set<String> filter) {
		containerFilter = filter == null ? null : new LinkedHashSet<>(filter);
	}

	public boolean isIgnored(String name) {
		return contains(ignored, name);
	}

	// Team and ignore lists are mutually exclusive, so one name can never be both.
	public void addTeam(String name) {
		ignored.removeIf(entry -> entry.equalsIgnoreCase(name));
		if (!isTeam(name)) team.add(name);
	}

	public void addIgnored(String name) {
		team.removeIf(entry -> entry.equalsIgnoreCase(name));
		if (!isIgnored(name)) ignored.add(name);
	}

	public boolean removeTeam(String name) {
		return team.removeIf(entry -> entry.equalsIgnoreCase(name));
	}

	public boolean removeIgnored(String name) {
		return ignored.removeIf(entry -> entry.equalsIgnoreCase(name));
	}

	private static boolean contains(Set<String> names, String name) {
		for (String entry : names) {
			if (entry.equalsIgnoreCase(name)) return true;
		}
		return false;
	}
}
