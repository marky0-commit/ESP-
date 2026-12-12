package esp;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;

public final class EspScreen extends Screen {
	private static final int PANEL_WIDTH = 560;
	private static final int PANEL_HEIGHT = 380;

	private static final int PANEL_BG = 0xF0181A1F;
	private static final int PANEL_BORDER = 0xFF33363D;
	private static final int ACCENT = 0xFF4DA6FF;
	private static final int SECTION = 0xFF8FA0B5;
	private static final int LABEL = 0xFFD8D8D8;
	private static final int MUTED = 0xFF8A8A8A;

	private static final int[] TEAM_COLORS = {
		0xFF55FFFF, 0xFF55FF55, 0xFFFFFF55, 0xFFFFAA00,
		0xFFB060FF, 0xFFFF66CC, 0xFFFF5555, 0xFFFFFFFF
	};

	private int panelX;
	private int panelY;
	private int panelW;
	private int panelH;
	private int leftX;
	private int rightX;
	private int colW;
	private int generalY;
	private int categoriesY;
	private int specialY;
	private int featuresY;
	private int rangeY;
	private int teamSectionY;
	private int ignoreSectionY;
	private int teamListY;
	private int ignoreListY;
	private EditBox teamInput;
	private EditBox ignoreInput;

	public EspScreen() {
		super(Component.literal("ESP+ Settings"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	@Override
	protected void init() {
		EspConfig cfg = EspClient.config;
		panelW = Math.min(PANEL_WIDTH, width - 16);
		panelH = Math.min(PANEL_HEIGHT, height - 16);
		panelX = (width - panelW) / 2;
		panelY = (height - panelH) / 2;

		int pad = 18;
		colW = (panelW - pad * 2 - 16) / 2;
		leftX = panelX + pad;
		rightX = leftX + colW + 16;
		int top = panelY + 50;

		generalY = top;
		namedToggle("Enabled", leftX, generalY + 12, colW, 20, () -> cfg.enabled, () -> cfg.enabled = !cfg.enabled);
		namedToggle("HUD", leftX, generalY + 36, colW, 20, () -> cfg.hud, () -> cfg.hud = !cfg.hud);

		categoriesY = generalY + 60;
		int catY = categoriesY + 12;
		for (EspCategory category : EspCategory.values()) {
			int rowY = catY;
			stateToggle(leftX + colW - 46, rowY + 1, 46, 16, () -> cfg.category(category),
				() -> cfg.setCategory(category, !cfg.category(category)));
			catY += 18;
		}

		specialY = catY + 8;
		int specY = specialY + 12;
		stateToggle(leftX + colW - 46, specY + 1, 46, 16, () -> cfg.spectators,
			() -> cfg.spectators = !cfg.spectators);
		specY += 18;
		stateToggle(leftX + colW - 46, specY + 1, 46, 16, () -> cfg.invisible,
			() -> cfg.invisible = !cfg.invisible);

		int colorY = specY + 26;
		addRenderableWidget(Button.builder(colorLabel(), button -> {
			cfg.teamColor = nextTeamColor(cfg.teamColor);
			button.setMessage(colorLabel());
		}).bounds(leftX, colorY, colW, 20).tooltip(Tooltip.create(Component.literal("Cycle the team highlight color"))).build());

		int filterY = colorY + 24;
		int filterHalf = (colW - 4) / 2;
		addRenderableWidget(Button.builder(Component.literal("Mobs..."), button -> openMobFilter())
			.bounds(leftX, filterY, filterHalf, 20).tooltip(Tooltip.create(Component.literal("Choose which mob types to track"))).build());
		addRenderableWidget(Button.builder(Component.literal("Containers..."), button -> openContainerFilter())
			.bounds(leftX + filterHalf + 4, filterY, colW - filterHalf - 4, 20).tooltip(Tooltip.create(Component.literal("Choose which container types to track"))).build());

		featuresY = top;
		int half = (colW - 4) / 2;
		int featY = featuresY + 12;
		namedToggle("Box", rightX, featY, half, 20, () -> cfg.box, () -> cfg.box = !cfg.box);
		namedToggle("Tracer", rightX + half + 4, featY, half, 20, () -> cfg.tracer, () -> cfg.tracer = !cfg.tracer);
		namedToggle("Labels", rightX, featY + 24, half, 20, () -> cfg.labels, () -> cfg.labels = !cfg.labels);
		namedToggle("Glow", rightX + half + 4, featY + 24, half, 20, () -> cfg.glow, () -> cfg.glow = !cfg.glow);

		rangeY = featY + 56;
		addRenderableWidget(new RangeSlider(rightX, rangeY + 12, colW, 20, cfg.range));

		teamSectionY = rangeY + 46;
		int teamRow = teamSectionY + 12;
		int fieldW = colW - 96;
		teamInput = new EditBox(font, rightX, teamRow, fieldW, 20, Component.literal("Player name"));
		teamInput.setMaxLength(16);
		teamInput.setHint(Component.literal("Player name"));
		addRenderableWidget(teamInput);
		addRenderableWidget(Button.builder(Component.literal("Add"), button -> {
			String name = teamInput.getValue().trim();
			if (name.isEmpty()) return;
			cfg.addTeam(name);
			cfg.save(EspClient.LOGGER);
			teamInput.setValue("");
		}).bounds(rightX + colW - 92, teamRow, 44, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Remove"), button -> {
			String name = teamInput.getValue().trim();
			if (name.isEmpty()) return;
			cfg.removeTeam(name);
			cfg.save(EspClient.LOGGER);
			teamInput.setValue("");
		}).bounds(rightX + colW - 46, teamRow, 46, 20).build());
		teamListY = teamRow + 24;

		ignoreSectionY = teamListY + 34;
		int ignoreRow = ignoreSectionY + 12;
		ignoreInput = new EditBox(font, rightX, ignoreRow, fieldW, 20, Component.literal("Player name"));
		ignoreInput.setMaxLength(16);
		ignoreInput.setHint(Component.literal("Player name"));
		addRenderableWidget(ignoreInput);
		addRenderableWidget(Button.builder(Component.literal("Add"), button -> {
			String name = ignoreInput.getValue().trim();
			if (name.isEmpty()) return;
			cfg.addIgnored(name);
			cfg.save(EspClient.LOGGER);
			ignoreInput.setValue("");
		}).bounds(rightX + colW - 92, ignoreRow, 44, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Remove"), button -> {
			String name = ignoreInput.getValue().trim();
			if (name.isEmpty()) return;
			cfg.removeIgnored(name);
			cfg.save(EspClient.LOGGER);
			ignoreInput.setValue("");
		}).bounds(rightX + colW - 46, ignoreRow, 46, 20).build());
		ignoreListY = ignoreRow + 24;

		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
			.bounds(panelX + (panelW - 90) / 2, panelY + panelH - 28, 90, 20).build());
	}

	private void openMobFilter() {
		minecraft.setScreenAndShow(new EspFilterScreen(this, "MOB TYPES",
			"Checked mobs are tracked when Hostile or Passive is on.",
			EspFilters.mobs(), EspClient.config.mobFilter, EspClient.config::setMobFilter));
	}

	private void openContainerFilter() {
		minecraft.setScreenAndShow(new EspFilterScreen(this, "CONTAINER TYPES",
			"Checked containers are tracked when Containers is on.",
			EspFilters.containers(), EspClient.config.containerFilter, EspClient.config::setContainerFilter));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		drawPanel(graphics);
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		drawLists(graphics);
	}

	private void drawPanel(GuiGraphicsExtractor graphics) {
		EspConfig cfg = EspClient.config;
		graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL_BG);
		graphics.outline(panelX, panelY, panelW, panelH, PANEL_BORDER);
		graphics.fill(panelX, panelY, panelX + panelW, panelY + 2, ACCENT);

		graphics.text(font, "ESP+ SETTINGS", panelX + 18, panelY + 12, 0xFFFFFFFF, false);
		graphics.text(font, "Player, mob and container tracker", panelX + 18, panelY + 25, MUTED, false);

		String status = cfg.enabled ? "ENABLED" : "DISABLED";
		int statusColor = cfg.enabled ? 0xFF55FF55 : 0xFFFF6666;
		int statusWidth = font.width(status);
		graphics.fill(panelX + panelW - statusWidth - 26, panelY + 12, panelX + panelW - 18, panelY + 26,
			cfg.enabled ? 0x5533AA55 : 0x55AA3333);
		graphics.text(font, status, panelX + panelW - statusWidth - 22, panelY + 15, statusColor, false);

		graphics.fill(panelX + 18, panelY + 38, panelX + panelW - 18, panelY + 39, PANEL_BORDER);

		section(graphics, "GENERAL", leftX, generalY);
		section(graphics, "TRACKED CATEGORIES", leftX, categoriesY);
		section(graphics, "SPECIAL PLAYERS", leftX, specialY);
		section(graphics, "RENDERING", rightX, featuresY);
		section(graphics, "TRACE RANGE", rightX, rangeY);
		section(graphics, "TEAM / FRIENDS", rightX, teamSectionY);
		section(graphics, "IGNORED PLAYERS", rightX, ignoreSectionY);

		int catY = categoriesY + 16;
		for (EspCategory category : EspCategory.values()) {
			graphics.fill(leftX, catY, leftX + 6, catY + 6, category.color);
			graphics.text(font, category.label, leftX + 10, catY, LABEL, false);
			catY += 18;
		}

		int specY = specialY + 16;
		graphics.fill(leftX, specY, leftX + 6, specY + 6, 0xFFB060FF);
		graphics.text(font, "Spectators", leftX + 10, specY, LABEL, false);
		specY += 18;
		graphics.fill(leftX, specY, leftX + 6, specY + 6, 0xFFFF66CC);
		graphics.text(font, "Invisible / vanished", leftX + 10, specY, LABEL, false);

		graphics.text(font, "Toggle: V    Settings: RShift", panelX + 18, panelY + panelH - 22, MUTED, false);
	}

	private void drawLists(GuiGraphicsExtractor graphics) {
		EspConfig cfg = EspClient.config;
		drawNameList(graphics, cfg.team, teamListY, "No friends added", cfg.teamColor);
		drawNameList(graphics, cfg.ignored, ignoreListY, "No ignored players", MUTED);
	}

	private void drawNameList(GuiGraphicsExtractor graphics, Set<String> names, int y, String empty, int color) {
		if (names.isEmpty()) {
			graphics.text(font, empty, rightX, y, MUTED, false);
			return;
		}
		int shown = 0;
		for (String name : names) {
			if (shown == 3) break;
			graphics.text(font, "- " + name, rightX, y, color, false);
			y += 10;
			shown++;
		}
		if (names.size() > shown) {
			graphics.text(font, "+" + (names.size() - shown) + " more", rightX, y, MUTED, false);
		}
	}

	private void section(GuiGraphicsExtractor graphics, String text, int x, int y) {
		graphics.fill(x, y + 1, x + 2, y + 9, ACCENT);
		graphics.text(font, text, x + 7, y, SECTION, false);
	}

	private void namedToggle(String name, int x, int y, int width, int height, BooleanSupplier getter, Runnable flip) {
		addRenderableWidget(Button.builder(namedLabel(name, getter.getAsBoolean()), button -> {
			flip.run();
			button.setMessage(namedLabel(name, getter.getAsBoolean()));
		}).bounds(x, y, width, height).build());
	}

	private void stateToggle(int x, int y, int width, int height, BooleanSupplier getter, Runnable flip) {
		addRenderableWidget(Button.builder(stateLabel(getter.getAsBoolean()), button -> {
			flip.run();
			button.setMessage(stateLabel(getter.getAsBoolean()));
		}).bounds(x, y, width, height).build());
	}

	private Component colorLabel() {
		int color = EspClient.config.teamColor;
		return Component.literal("Team color: " + hex(color)).withStyle(style -> style.withColor(color));
	}

	private static Component namedLabel(String name, boolean on) {
		return Component.literal(name + ": ").append(stateLabel(on));
	}

	private static Component stateLabel(boolean on) {
		return Component.literal(on ? "ON" : "OFF").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
	}

	private static int nextTeamColor(int current) {
		for (int i = 0; i < TEAM_COLORS.length; i++) {
			if (TEAM_COLORS[i] == current) return TEAM_COLORS[(i + 1) % TEAM_COLORS.length];
		}
		return TEAM_COLORS[0];
	}

	private static String hex(int color) {
		return String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF);
	}

	@Override
	public void onClose() {
		EspClient.config.save(EspClient.LOGGER);
		super.onClose();
	}

	private static final class RangeSlider extends AbstractSliderButton {
		RangeSlider(int x, int y, int width, int height, int blocks) {
			super(x, y, width, height, Component.empty(), (blocks - 8) / 120.0);
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.literal("Range: " + blocks() + " blocks"));
		}

		@Override
		protected void applyValue() {
			EspClient.config.range = blocks();
		}

		private int blocks() {
			return 8 + (int) Math.round(value * 120.0);
		}
	}
}
