package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.client.widget.Scroller;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Scrollable grid of offer or inventory cells in the Escape from Varga charcoal + amber style. */
final class Cells extends CoreWidget implements HoverInfo {
    static final int CELL = 36;
    private static final int CELL_HEIGHT = 34;
    private static final int HEADING_HEIGHT = 13;
    private static final int SWAP_HEIGHT = 24;
    private static final int ITEM = 16;

    /** Adds this many of what was clicked; negative takes back. */
    interface Pick {
        void add(int count);
    }

    /**
     * {@code give} is empty for non-swaps. A cell that is not {@code active} is dimmed and does nothing.
     * {@code item} is empty for a section heading. {@code key} identifies the cell for selection previews.
     */
    record Cell(String key, Component text, String badge, String stock, List<ItemStack> give, ItemStack item, int picked, boolean active, boolean locked, List<Component> more, Pick pick) {
        static Cell heading(Component text) {
            return new Cell("", text, "", "", List.of(), ItemStack.EMPTY, 0, false, false, List.of(), count -> {
            });
        }

        boolean isHeading() {
            return item.isEmpty();
        }

        boolean isWide() {
            return isHeading() || !give.isEmpty();
        }

        int height() {
            return isHeading() ? HEADING_HEIGHT : give.isEmpty() ? CELL_HEIGHT : SWAP_HEIGHT;
        }
    }

    private record Placed(Cell cell, int x, int y, int width) {
    }

    private final Supplier<List<Cell>> cells;
    private final int columns;
    private final Scroller scroller;
    private final java.util.function.Consumer<Cell> onSelect;
    private final Supplier<String> selectedKey;
    private List<Placed> placed = List.of();
    private int total;
    private boolean dragging;

    Cells(int x, int y, int width, int height, Component name, Supplier<List<Cell>> cells) {
        this(x, y, width, height, name, cells, null, () -> "");
    }

    Cells(int x, int y, int width, int height, Component name, Supplier<List<Cell>> cells, java.util.function.Consumer<Cell> onSelect, Supplier<String> selectedKey) {
        super(x, y, width, height, name);
        this.cells = cells;
        this.onSelect = onSelect;
        this.selectedKey = selectedKey;
        this.columns = Math.max(1, (width - 2 - Scroller.WIDTH) / CELL);
        this.scroller = new Scroller(() -> total, height - 2, CELL_HEIGHT);
        layout();
    }

    /** Recomputes row/column placement after data or filter changes. */
    void layout() {
        List<Placed> out = new ArrayList<>();
        int column = 0;
        int y = 0;
        int innerW = width - 2 - Scroller.WIDTH;
        int padX = Math.max(0, (innerW - columns * CELL) / 2);
        for (Cell cell : cells.get()) {
            if (cell.isWide()) {
                y += column > 0 ? CELL_HEIGHT : 0;
                column = 0;
                out.add(new Placed(cell, padX, y, columns * CELL));
                y += cell.height();
            } else {
                out.add(new Placed(cell, padX + column * CELL, y, CELL));
                if (++column == columns) {
                    column = 0;
                    y += CELL_HEIGHT;
                }
            }
        }
        placed = out;
        total = y + (column > 0 ? CELL_HEIGHT : 0);
    }

    void toTop() {
        scroller.to(0);
    }

    private int barLeft() {
        return getX() + width - 1 - Scroller.WIDTH;
    }

    private Placed at(double x, double y) {
        if (x < getX() + 1 || x >= barLeft() || y < getY() + 1 || y >= getY() + height - 1) {
            return null;
        }
        double inX = x - getX() - 1;
        double inY = y - getY() - 1 + scroller.value();
        for (Placed one : placed) {
            if (!one.cell.isHeading() && inX >= one.x && inX < one.x + one.width && inY >= one.y && inY < one.y + one.cell.height()) {
                return one;
            }
        }
        return null;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        TradeStyle.box(canvas, getX(), getY(), width, height, TradeStyle.BG_DEEP, TradeStyle.BORDER_STEEL);
        Placed hovered = at(mouseX, mouseY);
        String sel = selectedKey.get();
        canvas.enableScissor(getX() + 1, getY() + 1, barLeft(), getY() + height - 1);
        for (Placed one : placed) {
            int y = getY() + 1 + one.y - scroller.value();
            if (y + one.cell.height() > getY() && y < getY() + height) {
                boolean isSel = !sel.isEmpty() && sel.equals(one.cell.key);
                drawCell(canvas, one.cell, getX() + 1 + one.x, y, one.width, one == hovered, isSel);
            }
        }
        canvas.disableScissor();
        scroller.draw(canvas, barLeft(), getY() + 1, height - 2);
    }

    private static void drawCell(Canvas canvas, Cell cell, int x, int y, int width, boolean hovered, boolean isSelected) {
        if (cell.isHeading()) {
            canvas.fill(x + 1, y + 6, x + 3, y + 7, TradeStyle.AMBER_DIM);
            canvas.text(cell.text, x + 6, y + 3, TradeStyle.TEXT_MUTED);
            canvas.fill(x + 10 + canvas.textWidth(cell.text), y + 6, x + width - 3, y + 7, TradeStyle.BORDER_DIM);
            return;
        }
        int bottom = y + cell.height() - 1;
        int cellW = width - 1;
        int cellH = bottom - y;

        int bg = cell.picked > 0 ? TradeStyle.AMBER_BG : hovered && cell.active ? TradeStyle.BG_HOVER : TradeStyle.BG_PANEL;
        int border = cell.picked > 0 ? TradeStyle.AMBER : isSelected ? TradeStyle.AMBER_SOFT : hovered && cell.active ? TradeStyle.BORDER_STEEL : TradeStyle.BORDER_DIM;
        TradeStyle.box(canvas, x, y, cellW, cellH, bg, border);

        if (cell.give.isEmpty()) {
            int itemX = x + (cellW - ITEM) / 2;
            int itemY = y + 5;
            canvas.item(cell.item, itemX, itemY);
            canvas.itemDecorations(cell.item, itemX, itemY);

            if (!cell.active) {
                canvas.nextLayer();
                canvas.fill(x + 1, y + 1, x + cellW - 1, bottom - 1, 0x9C0A0B0A);
            }

            // Bottom price / indicator
            canvas.nextLayer();
            int textColor = cell.picked > 0 ? TradeStyle.AMBER : cell.active ? TradeStyle.TEXT : TradeStyle.TEXT_DIM;
            String priceText = TradeStyle.fit(canvas, cell.text.getString(), cellW - 2);
            canvas.text(Component.literal(priceText), x + (cellW - canvas.font().width(priceText)) / 2, bottom - 9, textColor);

            // Top-left picked count or loyalty badge
            if (cell.picked > 0) {
                Component count = Component.literal("x" + cell.picked);
                canvas.shadowText(count, x + 2, y + 1, TradeStyle.AMBER);
            } else if (!cell.badge.isEmpty()) {
                canvas.text(Component.literal(cell.badge), x + 2, y + 1, cell.locked ? TradeStyle.RED : TradeStyle.AMBER_SOFT);
            }

            // Top-right stock count or lock marker
            if (cell.locked) {
                TradeStyle.lock(canvas, x + cellW - 7, y + 1, TradeStyle.TEXT_MUTED);
            } else if (!cell.stock.isEmpty()) {
                int sw = canvas.font().width(cell.stock);
                canvas.text(Component.literal(cell.stock), x + cellW - 2 - sw, y + 1, TradeStyle.TEXT_MUTED);
            }
        } else {
            // Barter swap row
            int itemY = y + 3;
            for (int i = 0; i < cell.give.size(); i++) {
                int gx = x + 3 + i * (ITEM + 3);
                canvas.item(cell.give.get(i), gx, itemY);
                canvas.itemDecorations(cell.give.get(i), gx, itemY);
            }
            int itemX = x + cellW - ITEM - 4;
            canvas.item(cell.item, itemX, itemY);
            canvas.itemDecorations(cell.item, itemX, itemY);

            if (!cell.active) {
                canvas.nextLayer();
                canvas.fill(x + 1, y + 1, x + cellW - 1, bottom - 1, 0x9C0A0B0A);
            }

            canvas.nextLayer();
            int arrowColor = cell.picked > 0 ? TradeStyle.AMBER : cell.active ? TradeStyle.AMBER_SOFT : TradeStyle.TEXT_DIM;
            canvas.text(Component.literal("\u2192"), itemX - 10, y + 7, arrowColor);

            if (cell.picked > 0) {
                canvas.shadowText(Component.literal("x" + cell.picked), itemX - 24, y + 7, TradeStyle.AMBER);
            } else if (!cell.stock.isEmpty()) {
                int sw = canvas.font().width(cell.stock);
                canvas.text(Component.literal(cell.stock), itemX - 14 - sw, y + 7, TradeStyle.TEXT_MUTED);
            }
            if (cell.locked) {
                TradeStyle.lock(canvas, itemX - 21, y + 7, TradeStyle.TEXT_MUTED);
            }
        }
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        Placed one = at(mouseX, mouseY);
        if (one == null) {
            return List.of();
        }
        ItemStack stack = one.cell.item;
        for (int i = 0; i < one.cell.give.size(); i++) {
            int gx = getX() + 1 + one.x + 3 + i * (ITEM + 3);
            if (mouseX >= gx && mouseX < gx + ITEM) {
                stack = one.cell.give.get(i);
            }
        }
        List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), stack));
        if (stack == one.cell.item) {
            lines.addAll(one.cell.more);
        }
        return lines;
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (key == MouseKey.LEFT && x >= barLeft()) {
            dragging = true;
            scroller.grab(y, getY() + 1, height - 2);
            return true;
        }
        Placed one = at(x, y);
        if (one != null) {
            if (onSelect != null && key == MouseKey.LEFT) {
                onSelect.accept(one.cell);
            }
            if (one.cell.active && (key == MouseKey.LEFT || key == MouseKey.RIGHT)) {
                int count = Minecraft.getInstance().hasShiftDown() ? 1000 : 1;
                one.cell.pick.add(key == MouseKey.LEFT ? count : -count);
            }
            return true;
        }
        return false;
    }

    @Override
    protected void drag(double x, double y) {
        if (dragging) {
            scroller.drag(y, getY() + 1, height - 2);
        }
    }

    @Override
    protected void release() {
        dragging = false;
        scroller.release();
    }

    @Override
    protected boolean scroll(double amount) {
        scroller.wheel(amount);
        return true;
    }
}
