package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.deal.DealPayload;
import com.itmecasey.oe.deal.InsurePayload;
import com.itmecasey.oe.deal.TradePayload.Cover;
import com.itmecasey.oe.deal.TradePayload.Policy;
import com.itmecasey.oe.deal.TaskPayload;
import com.itmecasey.oe.deal.Kits;
import com.itmecasey.oe.deal.TradePayload;
import com.itmecasey.oe.deal.TradePayload.Good;
import com.itmecasey.oe.deal.TradePayload.Offer;
import com.itmecasey.oe.deal.TradePayload.Slot;
import com.itmecasey.oe.deal.TradePayload.Trader;
import com.itmecasey.oe.market.Appraisal;
import com.itmecasey.oe.trade.Drift;
import com.itmecasey.oe.trade.InsuranceQuote;
import com.itmecasey.oe.trade.Sale;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

/** Pick what to sell and what to take, then deal. The server decides everything; this shows what it last said and adds up with the same rules. */
public final class TradeScreen extends CoreScreen {
    private static final int WIDTH = 450;
    private static final int HEIGHT = 238;
    private static final int LEFT = 8;
    private static final int LIST_TOP = 20;
    private static final int LIST_WIDTH = 136;
    private static final int TOP = 32;
    private static final int GOODS = LEFT + LIST_WIDTH + 5;
    private static final int BOTTOM = 188;
    private static final int GRID = 4 * Cells.CELL + 8;
    private static final int OWN = GOODS + GRID + 5;
    private static final int SUMS = 194;
    private static final int LINE = 11;
    private static final int BUTTON = 62;
    private static final int RED = 0xFFE05A4E;

    private TradePayload now;
    private long received = Util.getMillis();
    private int picked;
    private final Map<Integer, Integer> sell = new TreeMap<>();
    private final Map<String, Integer> take = new TreeMap<>();
    private boolean closed;
    private boolean changed = true;
    private long laidOut;
    private long earned;
    private long cost;
    private Cells goods;
    private Cells own;
    private TextButton deal;
    private TextButton clear;
    private TaskList list;
    private TextButton view;
    private boolean tasks;
    private boolean insurance;
    private TextButton insureView;
    private TextButton insure;
    private TextButton collect;
    private Cells covers;
    /** The inventory slots picked to be insured. */
    private final Map<Integer, Integer> cover = new TreeMap<>();

    public TradeScreen(TradePayload now) {
        super(Component.translatable("block.oe.radio"), WIDTH, HEIGHT);
        this.now = now;
    }

    static void show(TradePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        TradeScreen screen = minecraft.gui.screen() instanceof TradeScreen open ? open : null;
        switch (payload.state()) {
            case OPEN -> {
                if (screen != null) {
                    screen.closed = true; // or its goodbye would end what was just opened
                }
                minecraft.gui.setScreen(new TradeScreen(payload));
            }
            case UPDATE, DONE -> {
                if (screen != null) {
                    if (payload.state() == TradePayload.State.DONE) {
                        screen.sell.clear();
                        screen.take.clear();
                    }
                    screen.update(payload);
                }
            }
            case CLOSE -> {
                if (screen != null) {
                    screen.closed = true;
                    minecraft.gui.setScreen(null);
                }
            }
        }
    }

    /** Keeps what was picked as far as it is still there. */
    private void update(TradePayload payload) {
        Map<Integer, ItemStack> before = new HashMap<>();
        now.slots().forEach(slot -> before.put(slot.index(), slot.stack()));
        changed = true;
        now = payload;
        received = Util.getMillis();
        picked = Math.min(picked, Math.max(0, now.traders().size() - 1));
        Map<Integer, ItemStack> after = new HashMap<>();
        now.slots().forEach(slot -> after.put(slot.index(), slot.stack()));
        sell.keySet().removeIf(slot -> !after.containsKey(slot) || !ItemStack.isSameItemSameComponents(after.get(slot), before.getOrDefault(slot, ItemStack.EMPTY)));
        sell.replaceAll((slot, count) -> Math.min(count, after.get(slot).getCount()));
        Map<String, Integer> left = new HashMap<>();
        if (trader() != null) {
            trader().goods().forEach(good -> left.put(good.id(), good.level() <= trader().level() ? good.left() : 0));
        }
        take.replaceAll((good, count) -> Math.min(count, left.getOrDefault(good, 0)));
        take.values().removeIf(count -> count <= 0);
        cover.keySet().removeIf(slot -> policy().items().stream().noneMatch(one -> one.slot() == slot));
    }

    static Component name(Identifier trader) {
        return Component.translatable("trader." + trader.getNamespace() + "." + trader.getPath());
    }

    static Component name(String trader) {
        return name(Identifier.parse(trader));
    }

    static Component number(long amount) {
        return Component.literal(String.format(Locale.US, "%,d", amount));
    }

    private static Component text(String key, Object... with) {
        return Component.translatable("gui.oe." + key, with);
    }

    private static Component time(long seconds) {
        return Component.literal(seconds >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60) : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60));
    }

    /** What is left of a time the server sent. */
    private long left(int seconds) {
        return Math.max(0, seconds - (Util.getMillis() - received) / 1000);
    }

    private Trader trader() {
        return picked < now.traders().size() ? now.traders().get(picked) : null;
    }

    private Sale sale() {
        Trader trader = trader();
        Map<String, Double> parts = new HashMap<>();
        for (int i = 0; trader != null && i < now.slots().size(); i++) {
            parts.put(Appraisal.key(now.slots().get(i).stack()), trader.offers().get(i).part());
        }
        Sale sale = new Sale(item -> parts.getOrDefault(item, 1.0));
        for (int i = 0; trader != null && i < now.slots().size(); i++) {
            Slot slot = now.slots().get(i);
            sale.add(Appraisal.key(slot.stack()), slot.value(), trader.offers().get(i).share(), new Drift.Rule(slot.perSale(), slot.lowest()), sell.getOrDefault(slot.index(), 0));
        }
        return sale;
    }

    private long cost() {
        return trader() == null ? 0 : trader().goods().stream().mapToLong(good -> (long) good.price() * take.getOrDefault(good.id(), 0)).sum();
    }

    /** Changes a count within 0 and {@code most}. */
    private <K> void add(Map<K, Integer> map, K key, int by, int most) {
        changed = true;
        int count = Math.clamp((long) map.getOrDefault(key, 0) + by, 0, Math.max(0, most));
        if (count == 0) {
            map.remove(key);
        } else {
            map.put(key, count);
        }
    }

    private List<Cells.Cell> goodCells() {
        List<Cells.Cell> out = new ArrayList<>();
        Trader trader = trader();
        if (trader == null) {
            return out;
        }
        int level = 0;
        boolean swaps = false;
        for (Good good : trader.goods()) {
            if (good.id().equals(Kits.ID)) {
                List<Component> again = good.left() > 0 ? List.of() : List.of(text("again", time(left(good.again()))));
                out.add(new Cells.Cell(text("free"), List.of(), good.item(), take.getOrDefault(good.id(), 0), good.left() > 0, again, by -> add(take, good.id(), by, good.left())));
                continue;
            }
            boolean swap = !good.give().isEmpty();
            if (swap && !swaps) {
                out.add(Cells.Cell.heading(text("swap")));
                swaps = true;
                level = trader.level();
            }
            if (good.level() > Math.max(level, trader.level())) {
                level = good.level();
                out.add(Cells.Cell.heading(text("level", level)));
            }
            boolean open = good.level() <= trader.level() && good.left() > 0;
            int count = take.getOrDefault(good.id(), 0);
            List<Component> more = new ArrayList<>();
            if (!swap) {
                more.add(text("price", number(good.price())));
            }
            more.add(good.level() > trader.level() ? text("level", good.level()) : good.left() > 0 ? text("left", good.left()) : text("sold_out"));
            out.add(new Cells.Cell(swap ? Component.literal("\u2192") : number(good.price()), good.give(), good.item(), count, open, more, by -> add(take, good.id(), by, good.left())));
        }
        return out;
    }

    private List<Cells.Cell> ownCells() {
        List<Cells.Cell> out = new ArrayList<>();
        Trader trader = trader();
        Sale sale = sale();
        for (int i = 0; trader != null && i < now.slots().size(); i++) {
            Slot slot = now.slots().get(i);
            Offer offer = trader.offers().get(i);
            if (offer.share() > 0) {
                int count = sell.getOrDefault(slot.index(), 0);
                Component price = number(Sale.price(slot.value(), offer.share(), sale.part(Appraisal.key(slot.stack()))));
                out.add(new Cells.Cell(price, List.of(), slot.stack(), count, true, List.of(text("pays", price)), by -> add(sell, slot.index(), by, slot.stack().getCount())));
            }
        }
        return out;
    }

    private void pick(int trader) {
        if (trader != picked) {
            picked = trader;
            changed = true;
            sell.clear();
            take.clear();
            cover.clear();
            covers.toTop();
            goods.toTop();
            own.toTop();
            list.toTop();
        }
    }

    private void deal() {
        if (trader() != null) {
            BarelyCorePayloads.sendToServer(DealPayload.with(now.revision(), trader().id(), new TreeMap<>(sell), new TreeMap<>(take)));
        }
    }

    private Policy policy() {
        return trader() == null ? Policy.NONE : trader().policy();
    }

    private long premium() {
        return policy().items().stream().filter(one -> cover.containsKey(one.slot())).mapToLong(Cover::price).sum();
    }

    private List<Cells.Cell> coverCells() {
        String eta = InsuranceQuote.formatMinutes(policy().returnMinutes());
        return policy().items().stream().map(one -> {
            List<Component> tooltip = !eta.isEmpty()
                ? List.of(text("price", number(one.price())), text("insure_return", eta))
                : List.of(text("price", number(one.price())));
            return new Cells.Cell(number(one.price()), List.of(), one.stack(), cover.getOrDefault(one.slot(), 0), true, tooltip,
                by -> add(cover, one.slot(), by, 1));
        }).toList();
    }

    private void insure(List<Integer> slots) {
        if (trader() != null) {
            BarelyCorePayloads.sendToServer(InsurePayload.with(now.revision(), trader().id(), slots));
        }
    }

    private void handIn(String task, int choice) {
        if (trader() != null) {
            BarelyCorePayloads.sendToServer(TaskPayload.with(now.revision(), trader().id(), task, choice));
        }
    }

    @Override
    protected void initWidgets() {
        changed = true;
        int x = panelLeft();
        int y = panelTop();
        addRenderableWidget(new TraderList(x + LEFT, y + LIST_TOP, LIST_WIDTH, 6 * TraderList.ROW, title, () -> now.traders(), () -> picked, this::pick));
        goods = addRenderableWidget(new Cells(x + GOODS, y + TOP, GRID, BOTTOM - TOP, text("buy"), this::goodCells));
        own = addRenderableWidget(new Cells(x + OWN, y + TOP, GRID, BOTTOM - TOP, text("own"), this::ownCells));
        list = addRenderableWidget(new TaskList(x + GOODS, y + TOP, WIDTH - GOODS - LEFT, HEIGHT - TOP - LEFT, text("tasks"),
            () -> trader() == null ? List.of() : trader().tasks(),
            () -> trader() == null ? List.of() : trader().locked(), this::handIn));
        covers = addRenderableWidget(new Cells(x + GOODS, y + TOP, GRID, BOTTOM - TOP, text("insure"), this::coverCells));
        int right = x + WIDTH - LEFT - BUTTON;
        // Stay left of CoreScreen's theme and close header buttons.
        int headerRight = x + WIDTH - 3 - GlyphButton.SIZE - Dock.GAP - GlyphButton.SIZE - 4 - BUTTON;
        insureView = addRenderableWidget(new TextButton(headerRight - BUTTON - 3, y + 4, BUTTON, text(insurance ? "trade" : "insurance"), () -> {
            insurance = !insurance;
            tasks = false;
            changed = true;
            rebuildWidgets();
        }));
        insure = addRenderableWidget(new TextButton(right, y + SUMS, BUTTON, text("insure"), () -> insure(List.copyOf(cover.keySet()))));
        collect = addRenderableWidget(new TextButton(right, y + SUMS + TextButton.HEIGHT + 3, BUTTON, text("collect"), () -> insure(List.of())));
        view = addRenderableWidget(new TextButton(headerRight, y + 4, BUTTON, text(tasks ? "trade" : "tasks"), () -> {
            tasks = !tasks;
            insurance = false;
            changed = true;
            rebuildWidgets();
        }));
        deal = addRenderableWidget(new TextButton(right, y + SUMS, BUTTON, text("deal"), this::deal));
        clear = addRenderableWidget(new TextButton(right, y + SUMS + TextButton.HEIGHT + 3, BUTTON, text("clear"), () -> {
            sell.clear();
            take.clear();
            changed = true;
        }));
    }

    @Override
    protected void updateWidgets() {
        // the time until another kit is in the list
        long second = Util.getMillis() / 1000;
        if (changed || second != laidOut) {
            changed = false;
            laidOut = second;
            earned = sale().earned();
            cost = cost();
            goods.layout();
            own.layout();
            list.layout();
            covers.layout();
        }
        // another trader may sell none
        insurance &= policy().sold();
        insureView.visible = policy().sold();
        covers.visible = insure.visible = collect.visible = insurance;
        insure.active = !cover.isEmpty() && now.money() >= premium();
        collect.active = !policy().returned().isEmpty();
        tasks &= OeConfig.tasks.get();
        view.visible = OeConfig.tasks.get();
        list.visible = tasks;
        goods.visible = own.visible = deal.visible = clear.visible = !tasks && !insurance;
        boolean any = !sell.isEmpty() || !take.isEmpty();
        deal.active = any && now.money() + earned >= cost;
        clear.active = any;
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int x = panelLeft();
        int y = panelTop();
        int muted = canvas.color(Color.TEXT_MUTED);
        Trader trader = trader();
        if (tasks) {
            canvas.text(text("tasks"), x + GOODS + 1, y + TOP - 10, muted);
            return;
        }
        if (insurance) {
            canvas.text(text("insure"), x + GOODS + 1, y + TOP - 10, muted);
            String formatted = InsuranceQuote.formatMinutes(policy().returnMinutes());
            if (!formatted.isEmpty()) {
                Component eta = text("insure_return", formatted);
                canvas.text(eta, x + GOODS + GRID - canvas.textWidth(eta), y + TOP - 10, muted);
            }
            line(canvas, "money", number(now.money()), x + GOODS, y + SUMS, canvas.color(Color.TEXT));
            line(canvas, "cost", number(premium()), x + GOODS, y + SUMS + LINE, canvas.color(Color.TEXT));
            if (!policy().returned().isEmpty()) {
                canvas.text(text("returned"), x + OWN + 1, y + TOP - 10, muted);
                for (int i = 0; i < policy().returned().size(); i++) {
                    int itemX = x + OWN + 1 + i % 5 * 18;
                    int itemY = y + TOP + i / 5 * 18;
                    canvas.item(policy().returned().get(i), itemX, itemY);
                    canvas.itemDecorations(policy().returned().get(i), itemX, itemY);
                }
            }
            if (!now.problem().isEmpty()) {
                canvas.text(Component.translatable("problem.oe." + now.problem()), x + OWN - 30, y + SUMS + 2 * LINE, RED);
            }
            return;
        }
        canvas.text(text("buy"), x + GOODS + 1, y + TOP - 10, muted);
        canvas.text(text("own"), x + OWN + 1, y + TOP - 10, muted);
        if (trader != null && left(trader.refill()) > 0) {
            Component refill = text("refill", time(left(trader.refill())));
            canvas.text(refill, x + GOODS + GRID - canvas.textWidth(refill), y + TOP - 10, muted);
        }
        long total = earned - cost;
        line(canvas, "money", number(now.money()), x + GOODS, y + SUMS, canvas.color(Color.TEXT));
        line(canvas, "earned", number(earned), x + GOODS, y + SUMS + LINE, canvas.color(Color.TEXT));
        line(canvas, "cost", number(cost), x + GOODS, y + SUMS + 2 * LINE, canvas.color(Color.TEXT));
        Component signed = Component.literal(total > 0 ? "+" : "").append(number(total));
        line(canvas, "total", signed, x + OWN - 30, y + SUMS, now.money() + total < 0 ? RED : canvas.color(Color.ACCENT));
        if (now.orders() > 0) {
            line(canvas, "orders", time(left(now.seconds())), x + OWN - 30, y + SUMS + LINE, canvas.color(Color.TEXT));
        }
        if (!now.problem().isEmpty()) {
            canvas.text(Component.translatable("problem.oe." + now.problem()), x + OWN - 30, y + SUMS + 2 * LINE, RED);
        }
    }

    private static void line(Canvas canvas, String key, Component value, int x, int y, int color) {
        canvas.text(text(key), x, y, canvas.color(Color.TEXT_MUTED));
        canvas.text(value, x + 104 - canvas.textWidth(value), y, color);
    }

    @Override
    public void removed() {
        super.removed();
        if (!closed && Minecraft.getInstance().getConnection() != null) {
            BarelyCorePayloads.sendToServer(DealPayload.closed());
        }
    }
}
