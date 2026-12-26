package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.deal.DealPayload;
import com.itmecasey.oe.deal.InsurePayload;
import com.itmecasey.oe.deal.Kits;
import com.itmecasey.oe.deal.TaskPayload;
import com.itmecasey.oe.deal.TradePayload;
import com.itmecasey.oe.deal.TradePayload.Cover;
import com.itmecasey.oe.deal.TradePayload.Good;
import com.itmecasey.oe.deal.TradePayload.Offer;
import com.itmecasey.oe.deal.TradePayload.Policy;
import com.itmecasey.oe.deal.TradePayload.Slot;
import com.itmecasey.oe.deal.TradePayload.Trader;
import com.itmecasey.oe.market.Appraisal;
import com.itmecasey.oe.trade.Drift;
import com.itmecasey.oe.trade.InsuranceQuote;
import com.itmecasey.oe.trade.Sale;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

/**
 * Tarkov-inspired 3-column trading terminal with Escape from Varga / Departures charcoal + amber styling.
 * The server decides everything; this screen mirrors the same pricing rules for instant feedback.
 */
public final class TradeScreen extends CoreScreen {
    // Fits comfortably inside 1920x1080 GUI scale 3 (640x360) with room for the top tab bar flush above.
    private static final int WIDTH = 592;
    private static final int HEIGHT = 304;
    private static final int PAD = 8;
    private static final int TAB_H = 16;

    // Top trader strip + right player summary
    private static final int STRIP_Y = 18;
    private static final int STRIP_H = TraderList.CARD_H; // 58
    private static final int STRIP_W = 7 * TraderList.CARD_W + 6 * TraderList.GAP; // 432
    private static final int SUMMARY_X = PAD + STRIP_W + 6; // 446
    private static final int SUMMARY_W = WIDTH - PAD - SUMMARY_X; // 138

    // Main floor (3 columns on TRADE tab)
    private static final int FLOOR_Y = STRIP_Y + STRIP_H + 6; // 82
    private static final int FLOOR_H = HEIGHT - FLOOR_Y - PAD; // 214
    private static final int HEADER_H = 16;
    private static final int GRID_Y = FLOOR_Y + HEADER_H + 2; // 100
    private static final int GRID_H = FLOOR_H - HEADER_H - 2; // 196

    private static final int STOCK_X = PAD; // 8
    private static final int STOCK_W = 224; // 6 cols * 36 + 6 scrollbar + 2 border
    private static final int CENTER_X = STOCK_X + STOCK_W + 6; // 238
    private static final int CENTER_W = 148;
    private static final int OWN_X = CENTER_X + CENTER_W + 6; // 392
    private static final int OWN_W = WIDTH - PAD - OWN_X; // 192

    private enum Tab {
        TRADE, TASKS, INSURANCE
    }

    private TradePayload now;
    private long received = Util.getMillis();
    private int picked;
    private final Map<Integer, Integer> sell = new TreeMap<>();
    private final Map<String, Integer> take = new TreeMap<>();
    private final Map<Integer, Integer> cover = new TreeMap<>();
    private boolean closed;
    private boolean changed = true;
    private long laidOut;
    private long earned;
    private long cost;

    private Tab activeTab = Tab.TRADE;
    private boolean sellMode;
    /** 0 = ALL, 1..4 = loyalty level filter. */
    private int levelFilter;
    private String selectedGoodId = "";
    private int selectedSlot = -1;

    private Cells goods;
    private Cells own;
    private Cells covers;
    private TaskList list;
    private TabStrip tabStrip;
    private FilterStrip filterStrip;
    private ModeStrip modeStrip;
    private ActionBtn helperBtn;
    private ActionBtn clearBtn;
    private ActionBtn dealBtn;
    private ActionBtn insureBtn;
    private ActionBtn collectBtn;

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
                    screen.closed = true;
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

    private long left(int seconds) {
        return Math.max(0, seconds - (Util.getMillis() - received) / 1000);
    }

    private Trader trader() {
        return picked < now.traders().size() ? now.traders().get(picked) : null;
    }

    private Policy policy() {
        return trader() == null ? Policy.NONE : trader().policy();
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

    private long premium() {
        return policy().items().stream().filter(one -> cover.containsKey(one.slot())).mapToLong(Cover::price).sum();
    }

    private <K> void add(Map<K, Integer> map, K key, int by, int most) {
        changed = true;
        int count = Math.clamp((long) map.getOrDefault(key, 0) + by, 0, Math.max(0, most));
        if (count == 0) {
            map.remove(key);
        } else {
            map.put(key, count);
        }
    }

    private Good findGood(String id) {
        Trader trader = trader();
        if (trader == null || id.isEmpty()) {
            return null;
        }
        for (Good good : trader.goods()) {
            if (good.id().equals(id)) {
                return good;
            }
        }
        return null;
    }

    private Slot findSlot(int slotIndex) {
        if (slotIndex < 0) {
            return null;
        }
        for (Slot slot : now.slots()) {
            if (slot.index() == slotIndex) {
                return slot;
            }
        }
        return null;
    }

    private void autoFillHelper() {
        Trader trader = trader();
        if (trader == null) {
            return;
        }
        if (sellMode) {
            // Fill all sellable stacks for this trader.
            for (int i = 0; i < now.slots().size(); i++) {
                Slot slot = now.slots().get(i);
                if (trader.offers().get(i).share() > 0) {
                    sell.put(slot.index(), slot.stack().getCount());
                }
            }
            changed = true;
            return;
        }
        // In BUY mode: add max affordable (up to stock) of the selected offer.
        Good good = findGood(selectedGoodId);
        if (good != null && good.level() <= trader.level() && good.left() > 0) {
            if (good.id().equals(Kits.ID) || !good.give().isEmpty() || good.price() <= 0) {
                add(take, good.id(), good.left(), good.left());
            } else {
                long available = now.money() + earned - cost;
                int canBuy = (int) Math.max(0, Math.min(good.left() - take.getOrDefault(good.id(), 0), available / good.price()));
                if (canBuy > 0) {
                    add(take, good.id(), canBuy, good.left());
                }
            }
        }
    }

    private List<Cells.Cell> goodCells() {
        List<Cells.Cell> out = new ArrayList<>();
        Trader trader = trader();
        if (trader == null) {
            return out;
        }
        int lastLevel = 0;
        boolean swapsHeading = false;
        for (Good good : trader.goods()) {
            if (good.id().equals(Kits.ID)) {
                if (levelFilter != 0 && levelFilter != 1) {
                    continue;
                }
                List<Component> again = good.left() > 0 ? List.of() : List.of(text("again", TradeStyle.timer(left(good.again()))));
                out.add(new Cells.Cell("g:" + good.id(), text("free"), "FREE", good.left() > 0 ? "1" : "0", List.of(), good.item(),
                    take.getOrDefault(good.id(), 0), good.left() > 0, false, again, by -> {
                    sellMode = false;
                    selectedGoodId = good.id();
                    selectedSlot = -1;
                    add(take, good.id(), by, good.left());
                }));
                continue;
            }
            if (levelFilter != 0 && good.level() != levelFilter) {
                continue;
            }
            boolean swap = !good.give().isEmpty();
            if (swap && !swapsHeading) {
                out.add(Cells.Cell.heading(text("swap")));
                swapsHeading = true;
                lastLevel = trader.level();
            }
            if (!swap && levelFilter == 0 && good.level() > Math.max(lastLevel, trader.level())) {
                lastLevel = good.level();
                out.add(Cells.Cell.heading(text("level", lastLevel)));
            }
            boolean locked = good.level() > trader.level();
            boolean open = !locked && good.left() > 0;
            int count = take.getOrDefault(good.id(), 0);
            List<Component> more = new ArrayList<>();
            if (!swap) {
                more.add(text("price", number(good.price())));
            }
            more.add(locked ? text("level", good.level()) : good.left() > 0 ? text("left", good.left()) : text("sold_out"));
            String badge = locked ? TradeStyle.roman(good.level()) : (levelFilter == 0 && good.level() > 1 ? TradeStyle.roman(good.level()) : "");
            String stock = good.left() > 0 ? Integer.toString(good.left()) : "0";
            out.add(new Cells.Cell("g:" + good.id(), swap ? Component.literal("\u2192") : Component.literal(TradeStyle.compact(good.price())),
                badge, stock, good.give(), good.item(), count, open, locked, more, by -> {
                sellMode = false;
                selectedGoodId = good.id();
                selectedSlot = -1;
                add(take, good.id(), by, good.left());
            }));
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
                long unit = Sale.price(slot.value(), offer.share(), sale.part(Appraisal.key(slot.stack())));
                Component price = Component.literal(TradeStyle.compact(unit));
                out.add(new Cells.Cell("s:" + slot.index(), price, "", Integer.toString(slot.stack().getCount()), List.of(), slot.stack(),
                    count, true, false, List.of(text("pays", number(unit))), by -> {
                    sellMode = true;
                    selectedSlot = slot.index();
                    selectedGoodId = "";
                    add(sell, slot.index(), by, slot.stack().getCount());
                }));
            }
        }
        return out;
    }

    private int sellableCount() {
        Trader trader = trader();
        if (trader == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < now.slots().size() && i < trader.offers().size(); i++) {
            if (trader.offers().get(i).share() > 0) {
                count++;
            }
        }
        return count;
    }

    private List<Cells.Cell> coverCells() {
        String eta = InsuranceQuote.formatMinutes(policy().returnMinutes());
        return policy().items().stream().map(one -> {
            List<Component> tooltip = !eta.isEmpty()
                ? List.of(text("price", number(one.price())), text("insure_return", eta))
                : List.of(text("price", number(one.price())));
            return new Cells.Cell("c:" + one.slot(), Component.literal(TradeStyle.compact(one.price())), "", "", List.of(),
                one.stack(), cover.getOrDefault(one.slot(), 0), true, false, tooltip,
                by -> add(cover, one.slot(), by, 1));
        }).toList();
    }

    private void pick(int traderIdx) {
        if (traderIdx != picked) {
            picked = traderIdx;
            changed = true;
            sell.clear();
            take.clear();
            cover.clear();
            selectedGoodId = "";
            selectedSlot = -1;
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

    private List<Tab> availableTabs() {
        List<Tab> tabs = new ArrayList<>();
        tabs.add(Tab.TRADE);
        if (OeConfig.tasks.get()) {
            tabs.add(Tab.TASKS);
        }
        if (policy().sold()) {
            tabs.add(Tab.INSURANCE);
        }
        return tabs;
    }

    private String selectedKey() {
        if (!sellMode && !selectedGoodId.isEmpty()) {
            return "g:" + selectedGoodId;
        }
        if (sellMode && selectedSlot >= 0) {
            return "s:" + selectedSlot;
        }
        return "";
    }

    @Override
    protected void initWidgets() {
        changed = true;
        int x = panelLeft();
        int y = panelTop();

        // Top tab bar flush ABOVE the window edge
        int tabY = Math.max(2, y - TAB_H);
        tabStrip = addRenderableWidget(new TabStrip(x, tabY, WIDTH, TAB_H, this::availableTabs, () -> activeTab, chosen -> {
            activeTab = chosen;
            changed = true;
        }));

        // Horizontal trader card strip
        addRenderableWidget(new TraderList(x + PAD, y + STRIP_Y, STRIP_W, STRIP_H, title, () -> now.traders(), () -> picked, this::pick,
            idx -> (int) left(now.traders().get(idx).refill())));

        // Left column: Loyalty filter pills + offer grid
        filterStrip = addRenderableWidget(new FilterStrip(x + STOCK_X + 106, y + FLOOR_Y + 2, 118, 12, () -> levelFilter, lvl -> {
            levelFilter = lvl;
            changed = true;
            goods.toTop();
        }));
        goods = addRenderableWidget(new Cells(x + STOCK_X, y + GRID_Y, STOCK_W, GRID_H, text("buy"), this::goodCells, cell -> {
            if (cell.key().startsWith("g:")) {
                sellMode = false;
                selectedGoodId = cell.key().substring(2);
                selectedSlot = -1;
            }
        }, this::selectedKey));

        // Center column: BUY | SELL switch, quick helper + CLEAR, bold amber DEAL button
        modeStrip = addRenderableWidget(new ModeStrip(x + CENTER_X, y + FLOOR_Y, CENTER_W, HEADER_H, () -> sellMode, isSell -> {
            sellMode = isSell;
            changed = true;
        }));
        int halfBtn = (CENTER_W - 4) / 2;
        helperBtn = addRenderableWidget(new ActionBtn(x + CENTER_X, y + FLOOR_Y + 19, halfBtn, 16, () -> text(sellMode ? "sell_all" : "auto"), this::autoFillHelper, false));
        clearBtn = addRenderableWidget(new ActionBtn(x + CENTER_X + halfBtn + 4, y + FLOOR_Y + 19, CENTER_W - halfBtn - 4, 16, () -> text("clear"), () -> {
            sell.clear();
            take.clear();
            changed = true;
        }, false));
        dealBtn = addRenderableWidget(new ActionBtn(x + CENTER_X, y + FLOOR_Y + 38, CENTER_W, 20, () -> text("deal_space"), this::deal, true));

        // Right column: Your gear / sellable inventory grid
        own = addRenderableWidget(new Cells(x + OWN_X, y + GRID_Y, OWN_W, GRID_H, text("own"), this::ownCells, cell -> {
            if (cell.key().startsWith("s:")) {
                sellMode = true;
                selectedSlot = Integer.parseInt(cell.key().substring(2));
                selectedGoodId = "";
            }
        }, this::selectedKey));

        // TASKS tab: full width under the trader strip
        list = addRenderableWidget(new TaskList(x + PAD, y + FLOOR_Y, WIDTH - PAD * 2, FLOOR_H, text("tasks"),
            () -> trader() == null ? List.of() : trader().tasks(),
            () -> trader() == null ? List.of() : trader().locked(), this::handIn));

        // INSURANCE tab
        covers = addRenderableWidget(new Cells(x + STOCK_X, y + GRID_Y, STOCK_W, GRID_H, text("insure"), this::coverCells));
        insureBtn = addRenderableWidget(new ActionBtn(x + CENTER_X, y + FLOOR_Y + 38, CENTER_W, 20, () -> text("insure"), () -> insure(List.copyOf(cover.keySet())), true));
        collectBtn = addRenderableWidget(new ActionBtn(x + CENTER_X, y + FLOOR_Y + 62, CENTER_W, 18, () -> text("collect"), () -> insure(List.of()), false));
    }

    @Override
    protected void updateWidgets() {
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
        if (activeTab == Tab.INSURANCE && !policy().sold()) {
            activeTab = Tab.TRADE;
        }
        if (activeTab == Tab.TASKS && !OeConfig.tasks.get()) {
            activeTab = Tab.TRADE;
        }
        boolean isTrade = activeTab == Tab.TRADE;
        boolean isTasks = activeTab == Tab.TASKS;
        boolean isInsure = activeTab == Tab.INSURANCE;

        goods.visible = own.visible = filterStrip.visible = modeStrip.visible = helperBtn.visible = clearBtn.visible = dealBtn.visible = isTrade;
        list.visible = isTasks;
        covers.visible = insureBtn.visible = collectBtn.visible = isInsure;

        boolean any = !sell.isEmpty() || !take.isEmpty();
        dealBtn.active = any && now.money() + earned >= cost;
        clearBtn.active = any;
        helperBtn.active = sellMode ? sellableCount() > 0 : (findGood(selectedGoodId) != null && trader() != null && findGood(selectedGoodId).level() <= trader().level() && findGood(selectedGoodId).left() > 0);
        insureBtn.active = !cover.isEmpty() && now.money() >= premium();
        collectBtn.active = !policy().returned().isEmpty();
    }

    @Override
    public boolean keyPressed(KeyEvent event) { // core-bypass: the screen's own key event
        if (event.key() == InputConstants.KEY_SPACE && activeTab == Tab.TRADE && dealBtn != null && dealBtn.active) {
            deal();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = panelLeft();
        int y = panelTop();

        // Base Escape from Varga panel shell + hairline steel border
        TradeStyle.box(canvas, x, y, WIDTH, HEIGHT, TradeStyle.BG_PANEL, TradeStyle.BORDER_STEEL);
        // Subtle header divider line
        canvas.fill(x + 1, y + 15, x + WIDTH - 1, y + 16, TradeStyle.BORDER_DIM);

        // Draw top tab bar flush above panel
        if (tabStrip != null) {
            tabStrip.drawTabs(canvas, mouseX, mouseY);
        }

        // Right-side player summary box next to trader strip
        drawPlayerSummary(canvas, x + SUMMARY_X, y + STRIP_Y, SUMMARY_W, STRIP_H);

        Trader trader = trader();
        if (activeTab == Tab.TRADE) {
            // Left header: STOCK + restock countdown
            canvas.text(text("stock"), x + STOCK_X + 1, y + FLOOR_Y + 4, TradeStyle.AMBER);
            if (trader != null && left(trader.refill()) > 0) {
                String timer = TradeStyle.timer(left(trader.refill()));
                canvas.text(Component.literal(timer), x + STOCK_X + 38, y + FLOOR_Y + 4, TradeStyle.TEXT_MUTED);
            }

            // Right header: YOUR GEAR + sellable count
            canvas.text(text("your_gear"), x + OWN_X + 1, y + FLOOR_Y + 4, TradeStyle.AMBER);
            int sc = sellableCount();
            String countLabel = sc + " item" + (sc == 1 ? "" : "s");
            canvas.text(Component.literal(countLabel), x + OWN_X + OWN_W - 2 - canvas.font().width(countLabel), y + FLOOR_Y + 4, TradeStyle.TEXT_MUTED);

            // Center column: selected offer/item preview + financial breakdown
            drawPreviewCard(canvas, x + CENTER_X, y + FLOOR_Y + 62, CENTER_W, 58);
            drawDealSummary(canvas, x + CENTER_X, y + FLOOR_Y + 124, CENTER_W, FLOOR_H - 124);
        } else if (activeTab == Tab.INSURANCE) {
            canvas.text(text("insure"), x + STOCK_X + 1, y + FLOOR_Y + 4, TradeStyle.AMBER);
            String formatted = InsuranceQuote.formatMinutes(policy().returnMinutes());
            if (!formatted.isEmpty()) {
                Component eta = text("insure_return", formatted);
                canvas.text(eta, x + STOCK_X + STOCK_W - canvas.textWidth(eta), y + FLOOR_Y + 4, TradeStyle.TEXT_MUTED);
            }
            // Insurance financial box in center
            int boxX = x + CENTER_X;
            int boxY = y + FLOOR_Y + 86;
            TradeStyle.box(canvas, boxX, boxY, CENTER_W, 54, TradeStyle.BG_DEEP, TradeStyle.BORDER_STEEL);
            summaryRow(canvas, boxX + 6, boxY + 8, CENTER_W - 12, text("balance"), number(now.money()), TradeStyle.TEXT);
            summaryRow(canvas, boxX + 6, boxY + 20, CENTER_W - 12, text("cost"), number(premium()), TradeStyle.AMBER);
            if (!now.problem().isEmpty()) {
                canvas.text(Component.translatable("problem.oe." + now.problem()), boxX + 6, boxY + 36, TradeStyle.RED);
            }
            // Returned items box on right
            canvas.text(text("returned"), x + OWN_X + 1, y + FLOOR_Y + 4, TradeStyle.AMBER);
            TradeStyle.box(canvas, x + OWN_X, y + GRID_Y, OWN_W, GRID_H, TradeStyle.BG_DEEP, TradeStyle.BORDER_STEEL);
            for (int i = 0; i < policy().returned().size(); i++) {
                int itemX = x + OWN_X + 8 + (i % 9) * 19;
                int itemY = y + GRID_Y + 8 + (i / 9) * 19;
                canvas.item(policy().returned().get(i), itemX, itemY);
                canvas.itemDecorations(policy().returned().get(i), itemX, itemY);
            }
        }
    }

    private void drawPlayerSummary(Canvas canvas, int x, int y, int w, int h) {
        TradeStyle.box(canvas, x, y, w, h, TradeStyle.BG_DEEP, TradeStyle.BORDER_STEEL);
        canvas.fill(x + 1, y + 1, x + w - 1, y + 2, TradeStyle.AMBER_DIM);

        String playerName = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getName().getString() : "OPERATOR";
        canvas.text(Component.literal(TradeStyle.fit(canvas, playerName.toUpperCase(Locale.ROOT), w - 12)), x + 6, y + 6, TradeStyle.TEXT_MUTED);

        // Balance readout
        String bal = TradeStyle.compact(now.money());
        canvas.text(Component.literal(bal), x + 6, y + 16, TradeStyle.AMBER);
        int balW = canvas.font().width(bal);
        canvas.text(Component.literal("SCRIP"), x + 10 + balW, y + 16, TradeStyle.TEXT_DIM);

        // Divider
        canvas.fill(x + 5, y + 27, x + w - 5, y + 28, TradeStyle.BORDER_DIM);

        // Active trader loyalty & standing progress
        Trader trader = trader();
        if (trader != null) {
            String tName = TradeStyle.fit(canvas, name(trader.id()).getString(), w - 38);
            canvas.text(Component.literal(tName), x + 6, y + 31, TradeStyle.TEXT);
            String ll = "LL" + trader.level();
            canvas.text(Component.literal(ll), x + w - 6 - canvas.font().width(ll), y + 31, TradeStyle.AMBER);

            String standingText = trader.next() == 0
                ? TradeStyle.compact(trader.standing()) + " MAX"
                : TradeStyle.compact(trader.standing()) + " / " + TradeStyle.compact(trader.next());
            canvas.text(Component.literal(standingText), x + 6, y + 41, TradeStyle.TEXT_MUTED);

            int barX = x + 6;
            int barW = w - 12;
            int barY = y + h - 7;
            canvas.fill(barX, barY, barX + barW, barY + 3, TradeStyle.BG_SURFACE);
            int filled = trader.next() == 0 ? barW : (int) Math.min(barW, barW * trader.standing() / Math.max(1, trader.next()));
            canvas.fill(barX, barY, barX + filled, barY + 3, TradeStyle.AMBER);
        }
        if (now.orders() > 0) {
            String eta = TradeStyle.timer(left(now.seconds()));
            canvas.text(Component.literal(eta), x + w - 6 - canvas.font().width(eta), y + 41, TradeStyle.GREEN);
        }
    }

    private void drawPreviewCard(Canvas canvas, int x, int y, int w, int h) {
        TradeStyle.box(canvas, x, y, w, h, TradeStyle.BG_DEEP, TradeStyle.BORDER_STEEL);
        Trader trader = trader();
        if (!sellMode) {
            Good good = findGood(selectedGoodId);
            if (good != null && trader != null) {
                TradeStyle.box(canvas, x + 5, y + 6, 20, 20, TradeStyle.BG_SURFACE, TradeStyle.BORDER_DIM);
                canvas.item(good.item(), x + 7, y + 8);
                canvas.itemDecorations(good.item(), x + 7, y + 8);
                String title = TradeStyle.fit(canvas, good.item().getHoverName().getString(), w - 34);
                canvas.text(Component.literal(title), x + 29, y + 7, TradeStyle.TEXT);
                if (good.id().equals(Kits.ID)) {
                    canvas.text(text("free"), x + 29, y + 17, TradeStyle.GREEN);
                } else if (!good.give().isEmpty()) {
                    canvas.text(Component.literal("BARTER"), x + 29, y + 17, TradeStyle.AMBER_SOFT);
                    for (int i = 0; i < Math.min(4, good.give().size()); i++) {
                        canvas.item(good.give().get(i), x + 6 + i * 20, y + 34);
                        canvas.itemDecorations(good.give().get(i), x + 6 + i * 20, y + 34);
                    }
                    return;
                } else {
                    canvas.text(number(good.price()).copy().append(" SCRIP"), x + 29, y + 17, TradeStyle.AMBER);
                }
                boolean locked = good.level() > trader.level();
                Component status = locked ? text("level", good.level()) : (good.left() > 0 ? text("left", good.left()) : text("sold_out"));
                canvas.text(status, x + 6, y + 32, locked ? TradeStyle.RED : TradeStyle.TEXT_MUTED);
                int pickedCount = take.getOrDefault(good.id(), 0);
                if (pickedCount > 0) {
                    String qty = "IN CART: x" + pickedCount;
                    canvas.text(Component.literal(qty), x + 6, y + 44, TradeStyle.AMBER_SOFT);
                }
                return;
            }
        } else {
            Slot slot = findSlot(selectedSlot);
            if (slot != null && trader != null) {
                int idx = now.slots().indexOf(slot);
                Offer offer = idx >= 0 && idx < trader.offers().size() ? trader.offers().get(idx) : null;
                TradeStyle.box(canvas, x + 5, y + 6, 20, 20, TradeStyle.BG_SURFACE, TradeStyle.BORDER_DIM);
                canvas.item(slot.stack(), x + 7, y + 8);
                canvas.itemDecorations(slot.stack(), x + 7, y + 8);
                String title = TradeStyle.fit(canvas, slot.stack().getHoverName().getString(), w - 34);
                canvas.text(Component.literal(title), x + 29, y + 7, TradeStyle.TEXT);
                if (offer != null && offer.share() > 0) {
                    long unit = Sale.price(slot.value(), offer.share(), sale().part(Appraisal.key(slot.stack())));
                    canvas.text(text("pays", number(unit)), x + 29, y + 17, TradeStyle.GREEN);
                }
                canvas.text(Component.literal("OWN: " + slot.stack().getCount()), x + 6, y + 32, TradeStyle.TEXT_MUTED);
                int pickedCount = sell.getOrDefault(slot.index(), 0);
                if (pickedCount > 0) {
                    canvas.text(Component.literal("SELLING: x" + pickedCount), x + 6, y + 44, TradeStyle.AMBER_SOFT);
                }
                return;
            }
        }
        Component hint = text("select_offer");
        canvas.text(hint, x + (w - canvas.textWidth(hint)) / 2, y + h / 2 - 4, TradeStyle.TEXT_DIM);
    }

    private void drawDealSummary(Canvas canvas, int x, int y, int w, int h) {
        TradeStyle.box(canvas, x, y, w, h, TradeStyle.BG_DEEP, TradeStyle.BORDER_STEEL);
        long net = earned - cost;
        boolean affordable = now.money() + net >= 0;
        boolean any = !sell.isEmpty() || !take.isEmpty();

        summaryRow(canvas, x + 6, y + 7, w - 12, text("balance"), number(now.money()), TradeStyle.TEXT);
        summaryRow(canvas, x + 6, y + 19, w - 12, text("earned"), earned > 0 ? Component.literal("+").append(number(earned)) : number(0), earned > 0 ? TradeStyle.GREEN : TradeStyle.TEXT_MUTED);
        summaryRow(canvas, x + 6, y + 31, w - 12, text("cost"), cost > 0 ? Component.literal("-").append(number(cost)) : number(0), cost > 0 ? TradeStyle.AMBER_SOFT : TradeStyle.TEXT_MUTED);
        canvas.fill(x + 5, y + 43, x + w - 5, y + 44, TradeStyle.BORDER_DIM);
        Component netLabel = Component.literal(net > 0 ? "+" : "").append(number(net));
        summaryRow(canvas, x + 6, y + 48, w - 12, text("net"), netLabel, !affordable ? TradeStyle.RED : TradeStyle.AMBER);

        int buyItems = take.values().stream().mapToInt(Integer::intValue).sum();
        int sellItems = sell.values().stream().mapToInt(Integer::intValue).sum();
        String cartLine = "BUY:" + buyItems + "  SELL:" + sellItems;
        canvas.text(Component.literal(cartLine), x + 6, y + 62, TradeStyle.TEXT_MUTED);

        int statusY = y + h - 14;
        if (!now.problem().isEmpty()) {
            String p = TradeStyle.fit(canvas, Component.translatable("problem.oe." + now.problem()).getString(), w - 12);
            canvas.text(Component.literal(p), x + 6, statusY, TradeStyle.RED);
        } else if (!affordable) {
            long deficit = -(now.money() + net);
            canvas.text(text("short", TradeStyle.compact(deficit)), x + 6, statusY, TradeStyle.RED);
        } else if (any) {
            canvas.text(text("ready"), x + 6, statusY, TradeStyle.GREEN);
        } else {
            canvas.text(text("cart_empty"), x + 6, statusY, TradeStyle.TEXT_DIM);
        }
    }

    private static void summaryRow(Canvas canvas, int x, int y, int w, Component label, Component value, int valueColor) {
        canvas.text(label, x, y, TradeStyle.TEXT_MUTED);
        canvas.text(value, x + w - canvas.textWidth(value), y, valueColor);
    }

    @Override
    public void removed() {
        super.removed();
        if (!closed && Minecraft.getInstance().getConnection() != null) {
            BarelyCorePayloads.sendToServer(DealPayload.closed());
        }
    }

    /** Departures-style top tab bar sitting flush above the panel edge. */
    private static final class TabStrip extends CoreWidget {
        private static final int TAB_W = 86;
        private static final int TAB_GAP = 3;
        private final java.util.function.Supplier<List<Tab>> tabs;
        private final java.util.function.Supplier<Tab> current;
        private final java.util.function.Consumer<Tab> onSelect;

        TabStrip(int x, int y, int width, int height, java.util.function.Supplier<List<Tab>> tabs, java.util.function.Supplier<Tab> current, java.util.function.Consumer<Tab> onSelect) {
            super(x, y, width, height, Component.empty());
            this.tabs = tabs;
            this.current = current;
            this.onSelect = onSelect;
        }

        private Tab tabAt(double mx, double my) {
            if (my < getY() || my >= getY() + height) {
                return null;
            }
            List<Tab> list = tabs.get();
            for (int i = 0; i < list.size(); i++) {
                int tx = getX() + i * (TAB_W + TAB_GAP);
                if (mx >= tx && mx < tx + TAB_W) {
                    return list.get(i);
                }
            }
            return null;
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
            // Rendered via drawTabs() in drawBackground so the active tab connects seamlessly down into the panel.
        }

        void drawTabs(Canvas canvas, int mouseX, int mouseY) {
            List<Tab> list = tabs.get();
            Tab active = current.get();
            Tab hovered = tabAt(mouseX, mouseY);
            for (int i = 0; i < list.size(); i++) {
                Tab tab = list.get(i);
                int tx = getX() + i * (TAB_W + TAB_GAP);
                boolean isActive = tab == active;
                boolean isHover = tab == hovered && !isActive;

                int bg = isActive ? TradeStyle.BG_PANEL : isHover ? TradeStyle.BG_HOVER : TradeStyle.BG_DEEP;
                int border = isActive ? TradeStyle.AMBER : isHover ? TradeStyle.AMBER_SOFT : TradeStyle.BORDER_STEEL;
                int txt = isActive ? TradeStyle.AMBER : isHover ? TradeStyle.TEXT : TradeStyle.TEXT_MUTED;

                canvas.fill(tx, getY(), tx + TAB_W, getY() + height, bg);
                canvas.fill(tx, getY(), tx + TAB_W, getY() + 1, border);
                canvas.fill(tx, getY(), tx + 1, getY() + height, border);
                canvas.fill(tx + TAB_W - 1, getY(), tx + TAB_W, getY() + height, border);
                if (isActive) {
                    canvas.fill(tx + 1, getY() + height - 1, tx + TAB_W - 1, getY() + height + 1, bg);
                } else {
                    canvas.fill(tx, getY() + height - 1, tx + TAB_W, getY() + height, border);
                }
                Component label = switch (tab) {
                    case TRADE -> text("tab.trade");
                    case TASKS -> text("tab.tasks");
                    case INSURANCE -> text("tab.insurance");
                };
                canvas.text(label, tx + (TAB_W - canvas.textWidth(label)) / 2, getY() + 4, txt);
            }
        }

        @Override
        protected boolean click(double x, double y, MouseKey key) {
            if (key == MouseKey.LEFT) {
                Tab hit = tabAt(x, y);
                if (hit != null) {
                    onSelect.accept(hit);
                    return true;
                }
            }
            return false;
        }
    }

    /** Loyalty filter pills: ALL | I | II | III | IV. */
    private static final class FilterStrip extends CoreWidget {
        private static final String[] LABELS = {"ALL", "I", "II", "III", "IV"};
        private static final int[] WIDTHS = {28, 18, 20, 22, 22};
        private static final int GAP = 2;
        private final IntSupplier current;
        private final IntConsumer onSelect;

        FilterStrip(int x, int y, int width, int height, IntSupplier current, IntConsumer onSelect) {
            super(x, y, width, height, Component.empty());
            this.current = current;
            this.onSelect = onSelect;
        }

        private int pillAt(double mx, double my) {
            if (my < getY() || my >= getY() + height) {
                return -1;
            }
            int cx = getX();
            for (int i = 0; i < LABELS.length; i++) {
                if (mx >= cx && mx < cx + WIDTHS[i]) {
                    return i;
                }
                cx += WIDTHS[i] + GAP;
            }
            return -1;
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
            int sel = current.getAsInt();
            int hov = pillAt(mouseX, mouseY);
            int cx = getX();
            for (int i = 0; i < LABELS.length; i++) {
                boolean active = i == sel;
                boolean hover = i == hov && !active;
                int bg = active ? TradeStyle.AMBER_BG : hover ? TradeStyle.BG_HOVER : TradeStyle.BG_DEEP;
                int border = active ? TradeStyle.AMBER : hover ? TradeStyle.BORDER_STEEL : TradeStyle.BORDER_DIM;
                int txt = active ? TradeStyle.AMBER : hover ? TradeStyle.TEXT : TradeStyle.TEXT_MUTED;
                TradeStyle.pill(canvas, cx, getY(), WIDTHS[i], height, LABELS[i], bg, border, txt);
                cx += WIDTHS[i] + GAP;
            }
        }

        @Override
        protected boolean click(double x, double y, MouseKey key) {
            if (key == MouseKey.LEFT) {
                int hit = pillAt(x, y);
                if (hit >= 0) {
                    onSelect.accept(hit);
                    return true;
                }
            }
            return false;
        }
    }

    /** BUY | SELL mode switch bar. */
    private static final class ModeStrip extends CoreWidget {
        private final BooleanSupplier isSell;
        private final java.util.function.Consumer<Boolean> onSelect;

        ModeStrip(int x, int y, int width, int height, BooleanSupplier isSell, java.util.function.Consumer<Boolean> onSelect) {
            super(x, y, width, height, Component.empty());
            this.isSell = isSell;
            this.onSelect = onSelect;
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
            int half = (width - 2) / 2;
            boolean sell = isSell.getAsBoolean();
            drawHalf(canvas, getX(), half, text("mode.buy"), !sell, mouseX >= getX() && mouseX < getX() + half && mouseY >= getY() && mouseY < getY() + height);
            drawHalf(canvas, getX() + half + 2, width - half - 2, text("mode.sell"), sell, mouseX >= getX() + half + 2 && mouseX < getX() + width && mouseY >= getY() && mouseY < getY() + height);
        }

        private void drawHalf(Canvas canvas, int x, int w, Component label, boolean active, boolean hover) {
            int bg = active ? TradeStyle.AMBER_BG : hover ? TradeStyle.BG_HOVER : TradeStyle.BG_DEEP;
            int border = active ? TradeStyle.AMBER : hover ? TradeStyle.BORDER_STEEL : TradeStyle.BORDER_DIM;
            int txt = active ? TradeStyle.AMBER : hover ? TradeStyle.TEXT : TradeStyle.TEXT_MUTED;
            TradeStyle.box(canvas, x, getY(), w, height, bg, border);
            canvas.text(label, x + (w - canvas.textWidth(label)) / 2, getY() + 4, txt);
        }

        @Override
        protected boolean click(double x, double y, MouseKey key) {
            if (key == MouseKey.LEFT && x >= getX() && x < getX() + width && y >= getY() && y < getY() + height) {
                onSelect.accept(x >= getX() + width / 2.0);
                return true;
            }
            return false;
        }
    }

    /** Custom charcoal/amber action button (DEAL uses bold amber primary styling). */
    private static final class ActionBtn extends CoreWidget {
        private final java.util.function.Supplier<Component> label;
        private final Runnable action;
        private final boolean primary;

        ActionBtn(int x, int y, int width, int height, java.util.function.Supplier<Component> label, Runnable action, boolean primary) {
            super(x, y, width, height, Component.empty());
            this.label = label;
            this.action = action;
            this.primary = primary;
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
            boolean hover = active && mouseX >= getX() && mouseX < getX() + width && mouseY >= getY() && mouseY < getY() + height;
            int bg;
            int border;
            int txt;
            if (primary) {
                bg = !active ? TradeStyle.BG_SURFACE : hover ? TradeStyle.AMBER_SOFT : TradeStyle.AMBER;
                border = !active ? TradeStyle.BORDER_DIM : TradeStyle.AMBER;
                txt = !active ? TradeStyle.TEXT_DIM : TradeStyle.BG_DEEP;
            } else {
                bg = !active ? TradeStyle.BG_DEEP : hover ? TradeStyle.BG_HOVER : TradeStyle.BG_SURFACE;
                border = !active ? TradeStyle.BORDER_DIM : hover ? TradeStyle.AMBER_SOFT : TradeStyle.BORDER_STEEL;
                txt = !active ? TradeStyle.TEXT_DIM : TradeStyle.TEXT;
            }
            TradeStyle.box(canvas, getX(), getY(), width, height, bg, border);
            Component text = label.get();
            canvas.text(text, getX() + (width - canvas.textWidth(text)) / 2, getY() + (height - 7) / 2, txt);
        }

        @Override
        protected boolean click(double x, double y, MouseKey key) {
            if (key == MouseKey.LEFT && active) {
                action.run();
                return true;
            }
            return false;
        }
    }
}
