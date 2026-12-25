package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.client.widget.Scroller;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Things in cells with a price under each, headings between them, and swaps in rows of their own. */
final class Cells extends CoreWidget implements HoverInfo {
    static final int CELL = 34;
    private static final int CELL_HEIGHT = 30;
    private static final int HEADING_HEIGHT = 13;
    private static final int SWAP_HEIGHT = 22;
    private static final int ITEM = 16;

    /** Adds this many of what was clicked; less than none takes some back. */
    interface Pick {
        void add(int count);
    }

    /** {@code give} is empty for what is not a swap. A cell that is not {@code active} is dimmed and does nothing. {@code item} is empty for a heading. */
    record Cell(Component text, List<ItemStack> give, ItemStack item, int picked, boolean active, List<Component> more, Pick pick) {
        static Cell heading(Component text) {
            return new Cell(text, List.of(), ItemStack.EMPTY, 0, false, List.of(), count -> {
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
    private List<Placed> placed = List.of();
    private int total;
    private boolean dragging;

    Cells(int x, int y, int width, int height, Component name, Supplier<List<Cell>> cells) {
        super(x, y, width, height, name);
        this.cells = cells;
        this.columns = (width - 2 - Scroller.WIDTH) / CELL;
        this.scroller = new Scroller(() -> total, height - 2, CELL_HEIGHT);
        layout();
    }

    /** Called before every frame, so that clicks meet what is on the screen. */
    void layout() {
        List<Placed> out = new ArrayList<>();
        int column = 0;
        int y = 0;
        for (Cell cell : cells.get()) {
            if (cell.isWide()) {
                y += column > 0 ? CELL_HEIGHT : 0;
                column = 0;
                out.add(new Placed(cell, 0, y, columns * CELL));
                y += cell.height();
            } else {
                out.add(new Placed(cell, column * CELL, y, CELL));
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
        Panels.field(canvas, getX(), getY(), width, height);
        Placed hovered = at(mouseX, mouseY);
        canvas.enableScissor(getX() + 1, getY() + 1, barLeft(), getY() + height - 1);
        for (Placed one : placed) {
            int y = getY() + 1 + one.y - scroller.value();
            if (y + one.cell.height() > getY() && y < getY() + height) {
                draw(canvas, one.cell, getX() + 1 + one.x, y, one.width, one == hovered);
            }
        }
        canvas.disableScissor();
        scroller.draw(canvas, barLeft(), getY() + 1, height - 2);
    }

    private static void draw(Canvas canvas, Cell cell, int x, int y, int width, boolean hovered) {
        if (cell.isHeading()) {
            canvas.text(cell.text, x + 3, y + 3, canvas.color(Color.TEXT_MUTED));
            return;
        }
        int bottom = y + cell.height() - 1;
        if (cell.picked > 0) {
            canvas.fill(x, y, x + width - 1, bottom, canvas.color(Color.BUTTON));
            canvas.outline(x, y, width - 1, bottom - y, canvas.color(Color.ACCENT));
        } else if (hovered && cell.active) {
            canvas.fill(x, y, x + width - 1, bottom, canvas.color(Color.HOVER));
        }
        int itemX = cell.give.isEmpty() ? x + (width - 1 - ITEM) / 2 : x + width - ITEM - 6;
        int itemY = cell.give.isEmpty() ? y + 2 : y + 2;
        for (int i = 0; i < cell.give.size(); i++) {
            canvas.item(cell.give.get(i), x + 3 + i * (ITEM + 4), itemY);
            canvas.itemDecorations(cell.give.get(i), x + 3 + i * (ITEM + 4), itemY);
        }
        canvas.item(cell.item, itemX, itemY);
        canvas.itemDecorations(cell.item, itemX, itemY);
        if (!cell.active) {
            canvas.nextLayer();
            canvas.fill(x, y, x + width - 1, bottom, canvas.color(Color.SLOT) & 0xFFFFFF | 0xA0000000);
        }
        int color = canvas.color(cell.active ? Color.TEXT : Color.TEXT_MUTED);
        if (cell.give.isEmpty()) {
            canvas.text(cell.text, x + (width - canvas.textWidth(cell.text)) / 2, bottom - 9, color);
        } else {
            canvas.text(cell.text, itemX - 8 - canvas.textWidth(cell.text), y + 7, color);
        }
        if (cell.picked > 0) {
            Component count = Component.literal(Integer.toString(cell.picked));
            canvas.nextLayer();
            canvas.shadowText(count, x + 3, y + 2, canvas.color(Color.ACCENT));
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
            int x = getX() + 4 + i * (ITEM + 4);
            if (mouseX >= x && mouseX < x + ITEM) {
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
        if (one != null && one.cell.active && (key == MouseKey.LEFT || key == MouseKey.RIGHT)) {
            int count = Minecraft.getInstance().hasShiftDown() ? 1000 : 1;
            one.cell.pick.add(key == MouseKey.LEFT ? count : -count);
        }
        return true;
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
