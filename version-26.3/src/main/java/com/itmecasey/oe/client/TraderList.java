package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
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

    TraderList(int x, int y, int width, int height, Component name, Supplier<List<Trader>> traders, IntSupplier picked, IntConsumer pick) {
        super(x, y, width, height, name);
        this.traders = traders;
        this.picked = picked;
        this.pick = pick;
    }

    private int rowAt(double x, double y) {
        int row = (int) Math.floor((y - getY()) / ROW);
        return x >= getX() && x < getX() + width && row >= 0 && row < traders.get().size() ? row : -1;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int hovered = rowAt(mouseX, mouseY);
        List<Trader> all = traders.get();
        for (int i = 0; i < all.size(); i++) {
            Trader trader = all.get(i);
            int x = getX();
            int y = getY() + i * ROW;
            Panels.button(canvas, x, y, width, ROW - 1, trader.answers(), i == hovered && trader.answers());
            if (i == picked.getAsInt()) {
                canvas.outline(x, y, width, ROW - 1, canvas.color(Color.ACCENT));
            }
            canvas.image(trader.id().getNamespace(), "textures/gui/trader/" + trader.id().getPath() + ".png", x + 2, y + 1, PICTURE, PICTURE, 256, -1);
            if (!trader.answers()) {
                canvas.fill(x + 2, y + 1, x + 2 + PICTURE, y + 1 + PICTURE, 0xB0000000);
            }
            canvas.enableScissor(x, y, x + width - 2, y + ROW - 1);
            canvas.text(TradeScreen.name(trader.id()), x + TEXT - 3, y + 4, canvas.color(trader.answers() ? Color.TEXT : Color.TEXT_MUTED));
            if (trader.answers()) {
                canvas.text(Component.translatable("gui.oe.level", trader.level()), x + TEXT - 3, y + 15, canvas.color(Color.TEXT_MUTED));
            }
            canvas.disableScissor();
            if (trader.answers()) {
                int left = x + TEXT - 3;
                int full = x + width - 6 - left;
                canvas.fill(left, y + 27, left + full, y + 30, canvas.color(Color.TRACK));
                int filled = trader.next() == 0 ? full : (int) Math.min(full, full * trader.standing() / trader.next());
                canvas.fill(left, y + 27, left + filled, y + 30, canvas.color(Color.ACCENT));
            }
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
        int row = rowAt(x, y);
        if (key == MouseKey.LEFT && row >= 0 && traders.get().get(row).answers()) {
            pick.accept(row);
        }
        return true;
    }
}
