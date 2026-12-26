package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.client.widget.Scroller;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.oe.deal.TradePayload.Trader;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/** The traders with their pictures, levels and standing. */
final class TraderList extends CoreWidget implements HoverInfo {
    static final int ROW = 35;
    private static final int PICTURE = 32;
    private static final int TEXT = PICTURE + 8;

    private final Supplier<List<Trader>> traders;
    private final IntSupplier picked;
    private final IntConsumer pick;
    private final Scroller scroller;
    private boolean dragging;

    TraderList(int x, int y, int width, int height, Component name, Supplier<List<Trader>> traders, IntSupplier picked, IntConsumer pick) {
        super(x, y, width, height, name);
        this.traders = traders;
        this.picked = picked;
        this.pick = pick;
        this.scroller = new Scroller(() -> traders.get().size() * ROW, height, ROW);
    }

    private boolean scrollable() {
        return scroller.overflow() > 0;
    }

    private int rowWidth() {
        return scrollable() ? width - Scroller.WIDTH - 2 : width;
    }

    private int barLeft() {
        return getX() + width - Scroller.WIDTH;
    }

    private int rowAt(double x, double y) {
        if (x < getX() || x >= getX() + rowWidth() || y < getY() || y >= getY() + height) {
            return -1;
        }
        int row = (int) Math.floor((y - getY() + scroller.value()) / ROW);
        return row >= 0 && row < traders.get().size() ? row : -1;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int hovered = rowAt(mouseX, mouseY);
        List<Trader> all = traders.get();
        int rowW = rowWidth();
        int scroll = scroller.value();
        canvas.enableScissor(getX(), getY(), getX() + rowW, getY() + height);
        for (int i = 0; i < all.size(); i++) {
            int y = getY() + i * ROW - scroll;
            if (y + ROW <= getY() || y >= getY() + height) {
                continue;
            }
            Trader trader = all.get(i);
            int x = getX();
            Panels.button(canvas, x, y, rowW, ROW - 1, trader.answers(), i == hovered && trader.answers());
            if (i == picked.getAsInt()) {
                canvas.outline(x, y, rowW, ROW - 1, canvas.color(Color.ACCENT));
            }
            canvas.image(trader.id().getNamespace(), "textures/gui/trader/" + trader.id().getPath() + ".png", x + 2, y + 1, PICTURE, PICTURE, 256, -1);
            if (!trader.answers()) {
                canvas.fill(x + 2, y + 1, x + 2 + PICTURE, y + 1 + PICTURE, 0xB0000000);
            }
            int clipTop = Math.max(getY(), y);
            int clipBottom = Math.min(getY() + height, y + ROW - 1);
            if (clipBottom > clipTop) {
                canvas.enableScissor(x, clipTop, x + rowW - 2, clipBottom);
                canvas.text(TradeScreen.name(trader.id()), x + TEXT - 3, y + 4, canvas.color(trader.answers() ? Color.TEXT : Color.TEXT_MUTED));
                if (trader.answers()) {
                    canvas.text(Component.translatable("gui.oe.level", trader.level()), x + TEXT - 3, y + 15, canvas.color(Color.TEXT_MUTED));
                }
                canvas.disableScissor();
            }
            if (trader.answers()) {
                int left = x + TEXT - 3;
                int full = x + rowW - 6 - left;
                canvas.fill(left, y + 27, left + full, y + 30, canvas.color(Color.TRACK));
                int filled = trader.next() == 0 ? full : (int) Math.min(full, full * trader.standing() / trader.next());
                canvas.fill(left, y + 27, left + filled, y + 30, canvas.color(Color.ACCENT));
            }
        }
        canvas.disableScissor();
        if (scrollable()) {
            scroller.draw(canvas, barLeft(), getY(), height);
        }
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        int row = rowAt(mouseX, mouseY);
        if (row < 0) {
            return List.of();
        }
        Trader trader = traders.get().get(row);
        Component name = TradeScreen.name(trader.id());
        if (!trader.answers()) {
            return List.of(name, Component.translatable("gui.oe.locked", TradeScreen.name(trader.needs()), trader.needsLevel()));
        }
        Component standing = trader.next() == 0 ? TradeScreen.number(trader.standing()) : Component.translatable("gui.oe.standing", TradeScreen.number(trader.standing()), TradeScreen.number(trader.next()));
        return List.of(name, standing);
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (key == MouseKey.LEFT && scrollable() && x >= barLeft()) {
            dragging = true;
            scroller.grab(y, getY(), height);
            return true;
        }
        int row = rowAt(x, y);
        if (key == MouseKey.LEFT && row >= 0 && traders.get().get(row).answers()) {
            pick.accept(row);
        }
        return true;
    }

    @Override
    protected void drag(double x, double y) {
        if (dragging) {
            scroller.drag(y, getY(), height);
        }
    }

    @Override
    protected void release() {
        dragging = false;
        scroller.release();
    }

    @Override
    protected boolean scroll(double amount) {
        if (scrollable()) {
            scroller.wheel(amount);
            return true;
        }
        return false;
    }
}
