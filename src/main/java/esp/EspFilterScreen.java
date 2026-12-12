package esp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class EspFilterScreen extends Screen {
	private static final int PANEL_WIDTH = 460;
	private static final int PANEL_HEIGHT = 380;
	private static final int ROW_HEIGHT = 20;

	private static final int PANEL_BG = 0xF0181A1F;
	private static final int PANEL_BORDER = 0xFF33363D;
	private static final int ACCENT = 0xFF4DA6FF;
	private static final int LABEL = 0xFFD8D8D8;
	private static final int MUTED = 0xFF8A8A8A;
	private static final int ROW_ALT = 0x10FFFFFF;
	private static final int ROW_HOVER = 0x28FFFFFF;

	private final Screen parent;
	private final String title;
	private final String subtitle;
	private final List<EspFilters.Entry> entries;
	private final Set<String> selected = new LinkedHashSet<>();
	private final Consumer<Set<String>> apply;
	private boolean changed;

	private int panelX;
	private int panelY;
	private int panelW;
	private int panelH;
	private int listLeft;
	private int listTop;
	private int listRight;
	private int listBottom;
	private int visibleRows;
	private int maxScroll;
	private int scrollRow;

	public EspFilterScreen(Screen parent, String title, String subtitle, List<EspFilters.Entry> entries,
			Set<String> current, Consumer<Set<String>> apply) {
		super(Component.literal(title));
		this.parent = parent;
		this.title = title;
		this.subtitle = subtitle;
		this.entries = entries;
		this.apply = apply;
		if (current == null) {
			for (EspFilters.Entry entry : entries) selected.add(entry.id());
		} else {
			selected.addAll(current);
		}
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
		panelW = Math.min(PANEL_WIDTH, width - 16);
		panelH = Math.min(PANEL_HEIGHT, height - 16);
		panelX = (width - panelW) / 2;
		panelY = (height - panelH) / 2;

		listLeft = panelX + 18;
		listTop = panelY + 52;
		listRight = panelX + panelW - 26;
		listBottom = panelY + panelH - 44;
		visibleRows = Math.max(1, (listBottom - listTop) / ROW_HEIGHT);
		maxScroll = Math.max(0, entries.size() - visibleRows);
		scrollRow = Math.clamp(scrollRow, 0, maxScroll);

		addRenderableWidget(Button.builder(Component.literal("All"), button -> selectAll())
			.bounds(panelX + panelW - 102, panelY + 10, 40, 20).build());
		addRenderableWidget(Button.builder(Component.literal("None"), button -> selectNone())
			.bounds(panelX + panelW - 58, panelY + 10, 40, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
			.bounds(panelX + (panelW - 90) / 2, panelY + panelH - 30, 90, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL_BG);
		graphics.outline(panelX, panelY, panelW, panelH, PANEL_BORDER);
		graphics.fill(panelX, panelY, panelX + panelW, panelY + 2, ACCENT);

		graphics.text(font, title, panelX + 18, panelY + 12, 0xFFFFFFFF, false);
		graphics.text(font, subtitle, panelX + 18, panelY + 26, MUTED, false);
		graphics.fill(panelX + 18, panelY + 40, panelX + panelW - 18, panelY + 41, PANEL_BORDER);

		int rowY = listTop;
		graphics.enableScissor(listLeft, listTop, listRight, listBottom);
		for (int index = scrollRow; index < entries.size() && rowY < listBottom; index++) {
			EspFilters.Entry entry = entries.get(index);
			boolean checked = selected.contains(entry.id());
			boolean hovered = mouseX >= listLeft && mouseX < listRight && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;

			if (hovered) {
				graphics.fill(listLeft, rowY, listRight, rowY + ROW_HEIGHT, ROW_HOVER);
			} else if (index % 2 == 0) {
				graphics.fill(listLeft, rowY, listRight, rowY + ROW_HEIGHT, ROW_ALT);
			}

			int boxX = listLeft + 4;
			int boxY = rowY + 5;
			graphics.fill(boxX, boxY, boxX + 10, boxY + 10, 0xFF2A2D34);
			graphics.outline(boxX, boxY, 10, 10, 0xFF777C86);
			if (checked) graphics.fill(boxX + 2, boxY + 2, boxX + 8, boxY + 8, ACCENT);

			graphics.text(font, entry.label(), listLeft + 20, rowY + 6, checked ? LABEL : MUTED, false);
			rowY += ROW_HEIGHT;
		}
		graphics.disableScissor();

		drawScrollbar(graphics);

		graphics.text(font, selected.size() + " of " + entries.size() + " selected", panelX + 18, panelY + panelH - 24, MUTED, false);
		graphics.text(font, "ESC to go back", panelX + panelW - 100, panelY + panelH - 24, MUTED, false);

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	private void drawScrollbar(GuiGraphicsExtractor graphics) {
		if (maxScroll <= 0) return;

		int trackX = listRight + 4;
		int trackTop = listTop;
		int trackBottom = listBottom;
		graphics.fill(trackX, trackTop, trackX + 4, trackBottom, 0xFF2A2D34);

		int trackHeight = trackBottom - trackTop;
		int thumbHeight = Math.max(14, trackHeight * visibleRows / entries.size());
		int thumbY = trackTop + (trackHeight - thumbHeight) * scrollRow / maxScroll;
		graphics.fill(trackX, thumbY, trackX + 4, thumbY + thumbHeight, ACCENT);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			int index = rowAt(event.x(), event.y());
			if (index >= 0) {
				String id = entries.get(index).id();
				if (!selected.remove(id)) selected.add(id);
				changed = true;
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (mouseX >= listLeft && mouseX < listRight && mouseY >= listTop && mouseY < listBottom) {
			if (maxScroll > 0) {
				scrollRow = Math.clamp(scrollRow - (int) Math.signum(scrollY), 0, maxScroll);
			}
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private int rowAt(double mouseX, double mouseY) {
		if (mouseX < listLeft || mouseX >= listRight || mouseY < listTop || mouseY >= listBottom) return -1;
		int index = scrollRow + (int) ((mouseY - listTop) / ROW_HEIGHT);
		return index < entries.size() ? index : -1;
	}

	private void selectAll() {
		selected.clear();
		for (EspFilters.Entry entry : entries) selected.add(entry.id());
		changed = true;
	}

	private void selectNone() {
		selected.clear();
		changed = true;
	}

	@Override
	public void onClose() {
		if (changed) {
			apply.accept(new LinkedHashSet<>(selected));
			EspClient.config.save(EspClient.LOGGER);
		}
		if (parent != null) {
			minecraft.setScreenAndShow(parent);
		} else {
			super.onClose();
		}
	}
}
