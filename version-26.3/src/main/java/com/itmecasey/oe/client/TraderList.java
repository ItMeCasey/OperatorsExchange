package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.oe.deal.TradePayload.Task;
import com.itmecasey.oe.deal.TradePayload.Trader;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/** Horizontal strip of compact trader cards with portraits, loyalty badges, standing, and restock countdown. */
final class TraderList extends CoreWidget implements HoverInfo {
    static final int CARD_W = 60;
    static final int CARD_H = 58;
    static final int GAP = 2;
    private static final int PICTURE = 26;

    private final Supplier<List<Trader>> traders;
    private final IntSupplier picked;
    private final IntConsumer pick;
    private final IntUnaryOperator refillSeconds;
    private int scrollX;

    TraderList(int x, int y, int width, int height, Component name, Supplier<List<Trader>> traders, IntSupplier picked, IntConsumer pick, IntUnaryOperator refillSeconds) {
        super(x, y, width, height, name);
        this.traders = traders;
        this.picked = picked;
        this.pick = pick;
        this.refillSeconds = refillSeconds;
    }

    private int totalWidth(int count) {
        return count <= 0 ? 0 : count * CARD_W + (count - 1) * GAP;
    }

    private int maxScroll(int count) {
        return Math.max(0, totalWidth(count) - width);
    }

    private int cardAt(double mx, double my) {
        if (mx < getX() || mx >= getX() + width || my < getY() || my >= getY() + CARD_H) {
            return -1;
        }
        List<Trader> all = traders.get();
        double rel = mx - getX() + scrollX;
        int stride = CARD_W + GAP;
        int idx = (int) Math.floor(rel / stride);
        double inside = rel - idx * stride;
        if (idx >= 0 && idx < all.size() && inside < CARD_W) {
            return idx;
        }
        return -1;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        List<Trader> all = traders.get();
        scrollX = Math.clamp(scrollX, 0, maxScroll(all.size()));
        int hovered = cardAt(mouseX, mouseY);
        int selected = picked.getAsInt();

        canvas.enableScissor(getX(), getY(), getX() + width, getY() + CARD_H);
        for (int i = 0; i < all.size(); i++) {
            int cx = getX() + i * (CARD_W + GAP) - scrollX;
            if (cx + CARD_W <= getX() || cx >= getX() + width) {
                continue;
            }
            Trader trader = all.get(i);
            boolean active = i == selected;
            boolean open = trader.answers();
            boolean hover = i == hovered && open && !active;

            int bg = active ? TradeStyle.BG_SURFACE : hover ? TradeStyle.BG_HOVER : TradeStyle.BG_PANEL;
            int border = active ? TradeStyle.AMBER : hover ? TradeStyle.AMBER_SOFT : TradeStyle.BORDER_STEEL;
            TradeStyle.box(canvas, cx, getY(), CARD_W, CARD_H, bg, border);

            // Active top hairline highlight
            if (active) {
                canvas.fill(cx + 1, getY() + 1, cx + CARD_W - 1, getY() + 2, TradeStyle.AMBER);
            }

            // Portrait centered in top half
            int px = cx + (CARD_W - PICTURE) / 2;
            int py = getY() + 3;
            TradeStyle.box(canvas, px - 1, py - 1, PICTURE + 2, PICTURE + 2, TradeStyle.BG_DEEP, active ? TradeStyle.AMBER_DIM : TradeStyle.BORDER_DIM);
            canvas.image(trader.id().getNamespace(), "textures/gui/trader/" + trader.id().getPath() + ".png", px, py, PICTURE, PICTURE, 256, -1);
            if (!open) {
                canvas.fill(px, py, px + PICTURE, py + PICTURE, TradeStyle.DIM_SCRIM);
            }

            // Top-left loyalty badge (or lock marker)
            if (open) {
                String lvl = TradeStyle.roman(trader.level());
                int bw = Math.max(11, canvas.font().width(lvl) + 4);
                TradeStyle.box(canvas, cx + 2, getY() + 2, bw, 10, active ? TradeStyle.AMBER_BG : TradeStyle.BG_DEEP, active ? TradeStyle.AMBER : TradeStyle.BORDER_STEEL);
                canvas.text(Component.literal(lvl), cx + 2 + (bw - canvas.font().width(lvl)) / 2, getY() + 3, active ? TradeStyle.AMBER : TradeStyle.TEXT);
            } else {
                TradeStyle.box(canvas, cx + 2, getY() + 2, 10, 10, TradeStyle.BG_DEEP, TradeStyle.BORDER_STEEL);
                TradeStyle.lock(canvas, cx + 4, getY() + 3, TradeStyle.TEXT_MUTED);
            }

            // Top-right ready task indicator
            if (open && trader.tasks().stream().anyMatch(Task::ready)) {
                int dotX = cx + CARD_W - 7;
                int dotY = getY() + 3;
                canvas.fill(dotX, dotY, dotX + 5, dotY + 5, TradeStyle.BG_DEEP);
                canvas.fill(dotX + 1, dotY + 1, dotX + 4, dotY + 4, TradeStyle.GREEN);
            }

            // Name line
            String shortName = TradeStyle.fit(canvas, TradeScreen.name(trader.id()).getString(), CARD_W - 4);
            int nameX = cx + (CARD_W - canvas.font().width(shortName)) / 2;
            canvas.text(Component.literal(shortName), nameX, getY() + 31, open ? (active ? TradeStyle.TEXT : TradeStyle.TEXT) : TradeStyle.TEXT_MUTED);

            // Standing + restock line
            if (open) {
                String rep = TradeStyle.compact(trader.standing());
                canvas.text(Component.literal(rep), cx + 3, getY() + 40, TradeStyle.AMBER_SOFT);

                int rem = refillSeconds.applyAsInt(i);
                String t = rem > 0 ? TradeStyle.timer(rem) : "--";
                int tw = canvas.font().width(t);
                canvas.text(Component.literal(t), cx + CARD_W - 3 - tw, getY() + 48, TradeStyle.TEXT_MUTED);
            } else {
                String locked = "LOCKED";
                int lw = canvas.font().width(locked);
                canvas.text(Component.literal(locked), cx + (CARD_W - lw) / 2, getY() + 42, TradeStyle.TEXT_DIM);
            }

            // Bottom progress bar for loyalty standing
            int barX = cx + 2;
            int barW = CARD_W - 4;
            int barY = getY() + CARD_H - 4;
            canvas.fill(barX, barY, barX + barW, barY + 2, TradeStyle.BG_DEEP);
            if (open) {
                int filled = trader.next() == 0 ? barW : (int) Math.min(barW, barW * trader.standing() / Math.max(1, trader.next()));
                canvas.fill(barX, barY, barX + filled, barY + 2, active ? TradeStyle.AMBER : TradeStyle.AMBER_DIM);
            }
        }
        canvas.disableScissor();
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        int idx = cardAt(mouseX, mouseY);
        if (idx < 0) {
            return List.of();
        }
        Trader trader = traders.get().get(idx);
        Component name = TradeScreen.name(trader.id());
        if (!trader.answers()) {
            return List.of(name, Component.translatable("gui.oe.locked", TradeScreen.name(trader.needs()), trader.needsLevel()));
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(name.getString() + "  [" + "LL" + trader.level() + "]"));
        Component standing = trader.next() == 0
            ? TradeScreen.number(trader.standing())
            : Component.translatable("gui.oe.standing", TradeScreen.number(trader.standing()), TradeScreen.number(trader.next()));
        lines.add(standing);
        int rem = refillSeconds.applyAsInt(idx);
        if (rem > 0) {
            lines.add(Component.translatable("gui.oe.refill", TradeStyle.timer(rem)));
        }
        long ready = trader.tasks().stream().filter(Task::ready).count();
        if (ready > 0) {
            lines.add(Component.literal(ready + " ready task" + (ready == 1 ? "" : "s")));
        }
        return lines;
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        int idx = cardAt(x, y);
        if (key == MouseKey.LEFT && idx >= 0 && traders.get().get(idx).answers()) {
            pick.accept(idx);
            return true;
        }
        return false;
    }

    @Override
    protected boolean scroll(double amount) {
        int max = maxScroll(traders.get().size());
        if (max > 0) {
            scrollX = Math.clamp(scrollX - (int) Math.round(amount * (CARD_W / 2.0)), 0, max);
            return true;
        }
        return false;
    }
}
