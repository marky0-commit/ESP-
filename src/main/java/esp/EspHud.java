package esp;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class EspHud implements HudElement {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("esp-plus", "config");

	private static final int PANEL_X = 4;
	private static final int PANEL_Y = 4;
	private static final int PADDING = 5;
	private static final int LINE_HEIGHT = 10;
	private static final int LABEL_X = PADDING + 2;
	private static final int VALUE_X = PADDING + 88;

	private static final int BACKGROUND = 0xC8101010;
	private static final int BORDER = 0xFF3A3A3A;
	private static final int HEADER = 0xFFFFD700;
	private static final int LABEL = 0xFFE0E0E0;
	private static final int ENABLED = 0xFF55FF55;
	private static final int DISABLED = 0xFF777777;
	private static final int HINT = 0xFFAAAAAA;

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		EspConfig cfg = EspClient.config;
		Minecraft mc = Minecraft.getInstance();
		if (cfg == null || !cfg.enabled || !cfg.hud || mc.player == null || mc.level == null || mc.gui.screen() != null) return;

		List<Row> rows = new ArrayList<>();
		rows.add(new Row("ESP+", null, HEADER, HEADER));
		for (EspCategory category : EspCategory.values()) {
			boolean on = cfg.category(category);
			rows.add(new Row(category.label, state(on), on ? category.color : DISABLED, on ? ENABLED : DISABLED));
		}
		rows.add(new Row("Box " + state(cfg.box) + "  Tracer " + state(cfg.tracer), null, LABEL, LABEL));
		rows.add(new Row("Labels " + state(cfg.labels) + "  Glow " + state(cfg.glow), null, LABEL, LABEL));
		rows.add(new Row("Spec " + state(cfg.spectators) + "  Vanish " + state(cfg.invisible), null, LABEL, LABEL));
		rows.add(new Row("Team " + cfg.team.size() + "  Ignored " + cfg.ignored.size() + "  Range " + cfg.range + "m", null, LABEL, LABEL));
		rows.add(new Row("[V] toggle   [RShift] settings", null, HINT, HINT));

		int width = 0;
		for (Row row : rows) {
			width = Math.max(width, LABEL_X + mc.font.width(row.label()) + PADDING);
			if (row.value() != null) width = Math.max(width, VALUE_X + mc.font.width(row.value()) + PADDING);
		}
		int height = PADDING * 2 + rows.size() * LINE_HEIGHT;
		int right = PANEL_X + width;
		int bottom = PANEL_Y + height;

		graphics.fill(PANEL_X, PANEL_Y, right, bottom, BACKGROUND);
		graphics.outline(PANEL_X, PANEL_Y, width, height, BORDER);
		graphics.fill(PANEL_X, PANEL_Y, right, PANEL_Y + 1, 0xFF00AAFF);

		int y = PANEL_Y + PADDING;
		for (Row row : rows) {
			graphics.text(mc.font, row.label(), PANEL_X + LABEL_X, y, row.labelColor());
			if (row.value() != null) {
				graphics.text(mc.font, row.value(), PANEL_X + VALUE_X, y, row.valueColor());
			}
			y += LINE_HEIGHT;
		}
	}

	private static String state(boolean value) {
		return value ? "ON" : "OFF";
	}

	private record Row(String label, String value, int labelColor, int valueColor) {
	}
}
