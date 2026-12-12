package esp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

public final class EspFilterScreen extends Screen {
	private static final int PANEL_WIDTH = 460;
	private static final int PANEL_HEIGHT = 380;
	private static final int ROW_HEIGHT = 20;

	private static final int PANEL_BG = 0xF0181A1F;
	private static final int PANEL_BORDER = 0xFF33363D;
	private static final int ACCENT = 0xFF4DA6FF;
	private static final int MUTED = 0xFF8A8A8A;

	private static final MouseButtonEvent CLICK = new MouseButtonEvent(0, 0, new MouseButtonInfo(0, 0));

	private final Screen parent;
	private final String title;
	private final String subtitle;
	private final List<EspFilters.Entry> entries;
	private final Set<String> selected = new LinkedHashSet<>();
	private final Consumer<Set<String>> apply;
	private final List<Checkbox> checkboxes = new ArrayList<>();
	private final List<Integer> shown = new ArrayList<>();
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
		listTop = panelY + 70;
		listRight = panelX + panelW - 26;
		listBottom = panelY + panelH - 44;
		visibleRows = Math.max(1, (listBottom - listTop) / ROW_HEIGHT);

		checkboxes.clear();
		for (EspFilters.Entry entry : entries) {
			String id = entry.id();
			Checkbox checkbox = Checkbox.builder(Component.literal(entry.label()), font)
				.pos(listLeft + 4, -50)
				.selected(selected.contains(id))
				.maxWidth(listRight - listLeft - 8)
				.onValueChange((box, value) -> {
					if (value) selected.add(id); else selected.remove(id);
					changed = true;
				})
				.build();
			checkboxes.add(checkbox);
			addRenderableWidget(checkbox);
		}

		EditBox search = new EditBox(font, listLeft, panelY + 44, listRight - listLeft, 18,
			Component.literal("Search"));
		search.setHint(Component.literal("Search..."));
		search.setResponder(this::applySearch);
		addRenderableWidget(search);
		setFocused(search);

		applySearch("");

		addRenderableWidget(Button.builder(Component.literal("All"), button -> setAll(true))
			.bounds(panelX + panelW - 102, panelY + 10, 40, 20).build());
		addRenderableWidget(Button.builder(Component.literal("None"), button -> setAll(false))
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

		drawScrollbar(graphics);

		if (shown.isEmpty()) {
			graphics.text(font, "No matches", listLeft + 4, listTop + 4, MUTED, false);
		}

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
		int thumbHeight = Math.max(14, trackHeight * visibleRows / shown.size());
		int thumbY = trackTop + (trackHeight - thumbHeight) * scrollRow / maxScroll;
		graphics.fill(trackX, thumbY, trackX + 4, thumbY + thumbHeight, ACCENT);
	}

	private void applySearch(String text) {
		shown.clear();
		String query = text.trim().toLowerCase(Locale.ROOT);
		for (int index = 0; index < entries.size(); index++) {
			if (query.isEmpty() || entries.get(index).label().toLowerCase(Locale.ROOT).contains(query)) {
				shown.add(index);
			}
		}
		scrollRow = 0;
		maxScroll = Math.max(0, shown.size() - visibleRows);
		layoutRows();
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (mouseX >= listLeft && mouseX < listRight && mouseY >= listTop && mouseY < listBottom) {
			if (maxScroll > 0) {
				int next = Math.clamp(scrollRow - (int) Math.signum(scrollY), 0, maxScroll);
				if (next != scrollRow) {
					scrollRow = next;
					layoutRows();
				}
			}
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void layoutRows() {
		for (Checkbox checkbox : checkboxes) {
			checkbox.setY(-50);
			checkbox.visible = false;
			checkbox.active = false;
		}
		int end = Math.min(shown.size(), scrollRow + visibleRows);
		for (int position = scrollRow; position < end; position++) {
			Checkbox checkbox = checkboxes.get(shown.get(position));
			checkbox.setX(listLeft + 4);
			checkbox.setY(listTop + (position - scrollRow) * ROW_HEIGHT + 1);
			checkbox.visible = true;
			checkbox.active = true;
		}
	}

	private void setAll(boolean value) {
		for (int index : shown) {
			Checkbox checkbox = checkboxes.get(index);
			if (checkbox.selected() != value) checkbox.onPress(CLICK);
		}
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
