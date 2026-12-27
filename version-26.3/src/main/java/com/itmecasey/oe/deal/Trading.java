package com.itmecasey.oe.deal;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.block.TelephoneBlock;
import com.itmecasey.oe.market.Appraisal;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import com.itmecasey.oe.script.ScriptEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import com.itmecasey.oe.trade.Account;
import com.itmecasey.oe.trade.Drift;
import com.itmecasey.oe.trade.FactionGate;
import com.itmecasey.oe.trade.InsuranceQuote;
import com.itmecasey.oe.trade.Money;
import com.itmecasey.oe.trade.Sale;
import com.itmecasey.oe.trade.ShelfStep;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Who is at a radio, what they are shown and what they get. The server counts everything itself; the screen only says what was picked. */
public final class Trading {
    private static final int LOOK_EVERY = 10;
    private static final int SEND_EVERY = 600;
    /** Far more than anyone can click between two looks. Every answer is a whole screen, so a client that asks for more gets none. */
    private static final int MOST_ANSWERS = 20;
    private static final double REACH = 8;
    private static final long HOUR = 3_600_000;
    private static final String GEAR_OWN = "com.itmecasey.oa.bench.GearMenu$Own";
    private static final int SECURE_PLACE = 2;
    private static final Identifier SAFEHOUSE_DIM = Identifier.fromNamespaceAndPath("ot", "safehouse");

    /** {@code time} is the clock the prices on the screen were counted with; a deal is counted with the same. */
    private static final class Session {
        final GlobalPos radio;
        int revision;
        long time;
        int age;
        int answers;
        List<ItemStack> seen = List.of();
        Terms terms;

        Session(GlobalPos radio) {
            this.radio = radio;
        }
    }

    /** What the prices on the screen were made of. */
    private record Terms(Market market, double factor, boolean drift, ShelfStep shelf, double haggle, double fence) {
        static Terms now(MinecraftServer server, UUID player) {
            Market market = MarketLoader.get(server);
            return new Terms(market, OeConfig.sellPrices(), OeConfig.pricesDrift.get(), ShelfStep.of(market.rules().shelf(), Ledgers.of(server).pieces(server, player)),
                Math.min(0.9, TheaterSkills.bonus(server, player, TheaterSkills.BUY)), TheaterSkills.bonus(server, player, TheaterSkills.SELL));
        }

        boolean same(Terms other) {
            return other != null && market == other.market && factor == other.factor && drift == other.drift && shelf.equals(other.shelf) && haggle == other.haggle && fence == other.fence;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private Trading() {
    }

    public static void open(ServerPlayer player, BlockPos radio) {
        GlobalPos pos = GlobalPos.of(player.level().dimension(), radio.immutable());
        Session session = new Session(pos);
        if (!works(player, session)) {
            player.sendSystemMessage(Component.translatable("message.oe.no_signal"), true);
            return;
        }
        MinecraftServer server = player.level().getServer();
        Orders.of(server).moveTo(player.getUUID(), pos, Orders.now(server));
        SESSIONS.put(player.getUUID(), session);
        setPhoneInUse(server, pos, true);
        send(player, session, TradePayload.State.OPEN, "");
    }

    /** True for a block that opens the trading screen: a Trader Radio or a Safehouse Wall Telephone. */
    static boolean isTerminal(BlockState state) {
        return state.is(OeContent.RADIO) || state.is(OeContent.TELEPHONE);
    }

    private static void setPhoneInUse(MinecraftServer server, GlobalPos pos, boolean inUse) {
        var level = server.getLevel(pos.dimension());
        if (level == null || !level.isLoaded(pos.pos())) {
            return;
        }
        BlockState state = level.getBlockState(pos.pos());
        if (state.is(OeContent.TELEPHONE) && state.getValue(TelephoneBlock.IN_USE) != inUse) {
            level.setBlockAndUpdate(pos.pos(), state.setValue(TelephoneBlock.IN_USE, inUse));
        }
    }

    private static boolean instantDelivery(MinecraftServer server, GlobalPos terminal) {
        if (!SAFEHOUSE_DIM.equals(terminal.dimension().identifier())) {
            return false;
        }
        var level = server.getLevel(terminal.dimension());
        return level != null && level.isLoaded(terminal.pos()) && level.getBlockState(terminal.pos()).is(OeContent.TELEPHONE);
    }

    /** Asked before every deal and all the time while the screen is open. */
    private static boolean works(ServerPlayer player, Session session) {
        return OeConfig.radioWorks() && player.isAlive() && !player.isSpectator() && !Zones.closed(player) && player.level().dimension() == session.radio.dimension()
            && player.position().distanceToSqr(Vec3.atCenterOf(session.radio.pos())) <= REACH * REACH && isTerminal(player.level().getBlockState(session.radio.pos()));
    }

    public static void leave(ServerPlayer player) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            releasePhone(player.level().getServer(), session.radio);
        }
    }

    public static void clear() {
        SESSIONS.clear();
    }

    private static void releasePhone(MinecraftServer server, GlobalPos pos) {
        if (SESSIONS.values().stream().noneMatch(other -> other.radio.equals(pos))) {
            setPhoneInUse(server, pos, false);
        }
    }

    public static boolean isOpen(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static void tick(MinecraftServer server) {
        if (SESSIONS.isEmpty() || server.getTickCount() % LOOK_EVERY != 0) {
            return;
        }
        for (UUID id : List.copyOf(SESSIONS.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            Session session = SESSIONS.get(id);
            if (player == null) {
                SESSIONS.remove(id);
            } else if (!works(player, session)) {
                shut(player);
            } else {
                session.answers = 0;
                session.age += LOOK_EVERY;
                if (session.age >= SEND_EVERY || changed(player, session)) {
                    send(player, session, TradePayload.State.UPDATE, "");
                }
            }
        }
    }

    private static void shut(ServerPlayer player) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            releasePhone(player.level().getServer(), session.radio);
        }
        BarelyCorePayloads.sendToPlayer(player, TradePayload.close());
    }

    private static boolean changed(ServerPlayer player, Session session) {
        for (int i = 0; i < session.seen.size(); i++) {
            if (!ItemStack.matches(session.seen.get(i), at(player.getInventory(), i))) {
                return true;
            }
        }
        return !Terms.now(player.level().getServer(), player.getUUID()).same(session.terms);
    }

    /** The places of the inventory and, after them, the off hand, where change can end up. */
    static ItemStack at(Inventory inventory, int i) {
        return inventory.getItem(i < Inventory.INVENTORY_SIZE ? i : Inventory.SLOT_OFFHAND);
    }

    private static long refillEvery() {
        return Math.round(OeConfig.refillHours.get() * HOUR);
    }

    private static double back(Market market, ShelfStep shelf) {
        return OeConfig.pricesDrift.get() ? market.rules().backPerHour() * shelf.back() * OeConfig.priceRecoveryFactor.get() : 1e9;
    }

    private static Drift.Rule rule(Market market, Market.Value value) {
        if (!OeConfig.pricesDrift.get()) {
            return Drift.Rule.NONE;
        }
        Drift.Rule rule = market.rule(value);
        return new Drift.Rule(Math.min(1, rule.perSale() * OeConfig.priceFallFactor.get()), rule.lowest());
    }

    private static double share(Market.Trader trader, Market.Value value, Terms terms) {
        double share = trader.pays().getOrDefault(value.kind(), 0.0);
        return share * (1 + terms.shelf.pays()) * (1 + terms.fence);
    }

    private static int price(Market.Good good) {
        return (int) Math.clamp(Math.round(good.price() * OeConfig.buyPrices()), 1, 1_000_000_000);
    }

    /** What this player pays: less for a haggler, but never less than the best any trader would give them for it, so that skills open no resale. */
    private static int price(MinecraftServer server, Market.Good good, Terms terms) {
        int listed = price(good);
        if (terms.haggle <= 0) {
            return listed;
        }
        Market.Value value = terms.market.value(good.item());
        double best = 0;
        if (value != null) {
            double share = terms.market.traders().stream().mapToDouble(trader -> share(trader, value, terms)).max().orElse(0);
            best = Appraisal.value(terms.market, good.item(), server.registryAccess()) * terms.factor * good.item().getCount() * share;
        }
        long less = Math.max(Math.round(listed * (1 - terms.haggle)), (long) Math.ceil(best));
        return (int) Math.clamp(less, 1, listed);
    }

    static boolean answers(Ledgers ledgers, Market market, UUID player, Market.Trader trader) {
        return trader.needs() == null || market.trader(trader.needs().trader()) == null || Levels.of(ledgers.server(), ledgers.account(player, trader.needs().trader()), player, market.trader(trader.needs().trader()), OeConfig.levels(market.rules().levels())) >= trader.needs().level();
    }

    private static int[] purse(Inventory inventory) {
        int[] have = new int[Money.KINDS];
        for (int slot = 0; slot <= Inventory.INVENTORY_SIZE; slot++) {
            int kind = OeContent.MONEY.indexOf(at(inventory, slot).getItem());
            if (kind >= 0 && !Kits.marked(at(inventory, slot))) {
                have[kind] += at(inventory, slot).getCount();
            }
        }
        return have;
    }

    public static long money(ServerPlayer player) {
        return Money.total(purse(player.getInventory()));
    }

    private static void send(ServerPlayer player, Session session, TradePayload.State state, String problem) {
        BarelyCorePayloads.sendToPlayer(player, view(player, session, state, problem));
    }

    private static TradePayload view(ServerPlayer player, Session session, TradePayload.State state, String problem) {
        MinecraftServer server = player.level().getServer();
        Market market = MarketLoader.get(server);
        Ledgers ledgers = Ledgers.of(server);
        UUID id = player.getUUID();
        session.terms = Terms.now(server, id);
        ShelfStep shelf = session.terms.shelf;
        session.revision++;
        session.age = 0;
        session.time = System.currentTimeMillis();
        List<ItemStack> seen = new ArrayList<>();
        List<TradePayload.Slot> slots = new ArrayList<>();
        List<Market.Value> values = new ArrayList<>();
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            ItemStack stack = player.getInventory().getItem(i).copy();
            seen.add(stack);
            double value = Appraisal.value(market, stack, server.registryAccess()) * OeConfig.sellPrices();
            if (value > 0) {
                Market.Value kind = market.value(stack);
                values.add(kind);
                slots.add(new TradePayload.Slot(i, stack, value, rule(market, kind).perSale(), rule(market, kind).lowest()));
            }
        }
        seen.add(at(player.getInventory(), Inventory.INVENTORY_SIZE).copy());
        session.seen = seen;
        String faction = TheaterFactions.of(server, id);
        List<TradePayload.Trader> traders = new ArrayList<>();
        for (Market.Trader trader : market.traders()) {
            boolean answers = answers(ledgers, market, id, trader);
            Account account = ledgers.account(id, trader.id());
            account.refill(session.time, refillEvery());
            int level = Levels.of(server, account, id, trader, OeConfig.levels(market.rules().levels()));
            List<TradePayload.Offer> offers = new ArrayList<>();
            for (int i = 0; i < slots.size(); i++) {
                offers.add(new TradePayload.Offer(answers ? share(trader, values.get(i), session.terms) : 0, account.part(Appraisal.key(slots.get(i).stack()), session.time, back(market, shelf))));
            }
            List<TradePayload.Good> goods = new ArrayList<>();
            if (answers) {
                if (Kits.offered(server, trader.id())) {
                    goods.add(Kits.shown(account, session.time));
                }
                trader.goods().stream().filter(good -> FactionGate.allows(good.faction(), faction))
                    .forEach(good -> goods.add(new TradePayload.Good(good.id(), List.of(), good.item(), price(server, good, session.terms), good.level(), account.left(good.id(), OeConfig.scaled(good.stock(), OeConfig.stockFactor.get())), 0)));
                if (OeConfig.swaps.get()) {
                    trader.swaps().forEach(swap -> goods.add(new TradePayload.Good(swap.id(), swap.give().entrySet().stream().map(e -> new ItemStack(e.getKey(), e.getValue())).toList(), swap.item(), 0,
                    swap.level(), account.left(swap.id(), OeConfig.scaled(swap.stock(), OeConfig.stockFactor.get())), 0)));
                }
            }
            int next = level <= OeConfig.levels(market.rules().levels()).size() ? OeConfig.levels(market.rules().levels()).get(level - 1) : 0;
            traders.add(new TradePayload.Trader(trader.id(), level, account.standing(), next, answers ? "" : trader.needs().trader().toString(), answers ? 0 : trader.needs().level(),
                (int) (account.untilRefill(session.time, refillEvery()) / 1000), offers, goods, answers ? Tasks.view(player, trader) : List.of(), answers ? Insurance.view(player, market, trader) : TradePayload.Policy.NONE,
                List.of()));
        }
        List<Orders.Order> orders = Orders.of(server).of(id);
        long soonest = orders.stream().mapToLong(Orders.Order::due).min().orElse(0) - Orders.now(server);
        return new TradePayload(state, session.revision, problem, Money.total(purse(player.getInventory())), orders.size(), (int) Math.max(0, (soonest + 19) / 20), slots, traders);
    }

    public static void answer(ServerPlayer player, DealPayload deal) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            return;
        }
        if (deal.trader().isEmpty()) {
            leave(player);
        } else if (!works(player, session)) {
            shut(player);
        } else if (++session.answers > MOST_ANSWERS) {
            session.age = SEND_EVERY;
        } else if (deal.revision() != session.revision || changed(player, session)) {
            send(player, session, TradePayload.State.UPDATE, "");
        } else {
            String problem = deal(player, session, deal);
            send(player, session, problem.isEmpty() ? TradePayload.State.DONE : TradePayload.State.UPDATE, problem);
        }
    }

    public static void handIn(ServerPlayer player, TaskPayload task) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            return;
        }
        if (!works(player, session)) {
            shut(player);
            return;
        }
        if (++session.answers > MOST_ANSWERS) {
            session.age = SEND_EVERY;
            return;
        }
        MinecraftServer server = player.level().getServer();
        Market market = MarketLoader.get(server);
        Ledgers ledgers = Ledgers.of(server);
        Identifier name = Identifier.tryParse(task.trader());
        Market.Trader trader = name == null ? null : market.trader(name);
        if (trader == null || !answers(ledgers, market, player.getUUID(), trader)) {
            return;
        }
        Account account = ledgers.account(player.getUUID(), trader.id());
        int level = Levels.of(server, account, player.getUUID(), trader, OeConfig.levels(market.rules().levels()));
        String problem = task.revision() != session.revision ? "" : switch (task.action()) {
            case ACCEPT -> Tasks.accept(player, trader, task.task());
            case HAND_IN -> Tasks.handIn(player, trader, task.task(), task.choice());
        };
        int reached = Levels.of(server, account, player.getUUID(), trader, OeConfig.levels(market.rules().levels()));
        if (reached > level) {
            ScriptEvents.fire("level_up", player.getGameProfile().name(), task.trader(), "", 0, reached);
            BarelyCorePayloads.sendToPlayer(player, InsuranceRatesPayload.build(player));
        }
        send(player, session, TradePayload.State.UPDATE, problem);
    }

    /** All of it or nothing. Returns why it did not happen, or an empty text. */
    private static String deal(ServerPlayer player, Session session, DealPayload deal) {
        MinecraftServer server = player.level().getServer();
        Market market = MarketLoader.get(server);
        Ledgers ledgers = Ledgers.of(server);
        UUID id = player.getUUID();
        Identifier name = Identifier.tryParse(deal.trader());
        Market.Trader trader = name == null ? null : market.trader(name);
        if (trader == null || !answers(ledgers, market, id, trader)) {
            return "level";
        }
        Inventory inventory = player.getInventory();
        Account account = ledgers.account(id, trader.id());
        ShelfStep shelf = session.terms.shelf;
        double back = back(market, shelf);

        Sale sale = new Sale(item -> account.part(item, session.time, back));
        // told to scripts only once the whole deal happened
        List<Runnable> told = new ArrayList<>();
        String buyer = player.getGameProfile().name();
        for (Map.Entry<Integer, Integer> lot : new TreeMap<>(deal.sell()).entrySet()) {
            int slot = lot.getKey();
            ItemStack stack = slot >= 0 && slot < Inventory.INVENTORY_SIZE ? inventory.getItem(slot) : ItemStack.EMPTY;
            double value = Appraisal.value(market, stack, server.registryAccess()) * OeConfig.sellPrices();
            double share = value > 0 ? share(trader, market.value(stack), session.terms) : 0;
            if (share <= 0 || lot.getValue() < 1 || lot.getValue() > stack.getCount()) {
                return "goods";
            }
            long before = sale.earned();
            sale.add(Appraisal.key(stack), value, share, rule(market, market.value(stack)), lot.getValue());
            String sold = id(stack);
            long paid = sale.earned() - before;
            told.add(() -> ScriptEvents.fire("sell", buyer, deal.trader(), sold, lot.getValue(), paid));
        }

        int level = Levels.of(server, account, id, trader, OeConfig.levels(market.rules().levels()));
        String faction = TheaterFactions.of(server, id);
        long cost = 0;
        double swapped = 0;
        Map<Item, Integer> give = new LinkedHashMap<>();
        List<ItemStack> order = new ArrayList<>();
        boolean kit = false;
        for (Map.Entry<String, Integer> pick : deal.take().entrySet()) {
            Market.Good good = trader.good(pick.getKey());
            Market.Swap swap = good == null && OeConfig.swaps.get() ? trader.swap(pick.getKey()) : null;
            int count = pick.getValue();
            if (pick.getKey().equals(Kits.ID)) {
                if (count != 1 || !Kits.offered(server, trader.id()) || account.untilKit(session.time, Kits.every()) > 0) {
                    return "stock";
                }
                kit = true;
                continue;
            }
            if (good == null && swap == null || count < 1 || (good != null && !FactionGate.allows(good.faction(), faction))) {
                return "goods";
            }
            if ((good != null ? good.level() : swap.level()) > level) {
                return "level";
            }
            if (account.left(pick.getKey(), OeConfig.scaled(good != null ? good.stock() : swap.stock(), OeConfig.stockFactor.get())) < count) {
                return "stock";
            }
            if (good != null) {
                cost += (long) price(server, good, session.terms) * count;
            } else {
                swap.give().forEach((item, each) -> give.merge(item, each * count, Integer::sum));
                swapped += swap.worth() * OeConfig.sellPrices() * count;
            }
            ItemStack item = good != null ? good.item() : swap.item();
            String taken = id(item);
            long paid = good != null ? (long) price(server, good, session.terms) * count : 0;
            String event = good != null ? "buy" : "swap";
            told.add(() -> ScriptEvents.fire(event, buyer, deal.trader(), taken, item.getCount() * count, paid));
            for (int left = item.getCount() * count; left > 0; left -= item.getMaxStackSize()) {
                order.add(item.copyWithCount(Math.min(left, item.getMaxStackSize())));
            }
        }
        for (Map.Entry<Item, Integer> needed : give.entrySet()) {
            int have = 0;
            for (int slot = 0; slot <= Inventory.INVENTORY_SIZE; slot++) {
                if (counts(at(inventory, slot), needed.getKey())) {
                    have += at(inventory, slot).getCount() - deal.sell().getOrDefault(slot, 0);
                }
            }
            if (have < needed.getValue()) {
                return "goods";
            }
        }
        if (deal.sell().isEmpty() && order.isEmpty() && !kit) {
            return "";
        }
        int[] purse = purse(inventory);
        if (Money.total(purse) + sale.earned() < cost) {
            return "money";
        }
        if (kit) {
            List<ItemStack> given = Kits.draw(player, trader.id());
            if (given.isEmpty()) {
                return "goods";
            }
            order.addAll(given);
            told.add(() -> ScriptEvents.fire("kit", buyer, deal.trader(), "", given.size(), 0));
        }

        deal.sell().forEach((slot, count) -> inventory.getItem(slot).shrink(count));
        give.forEach((item, count) -> take(inventory, item, count));
        settle(inventory, purse, sale.earned() - cost);
        deal.take().forEach((good, count) -> {
            if (!good.equals(Kits.ID)) {
                account.take(good, count, session.time);
            }
        });
        if (kit) {
            account.takeKit(session.time);
        }
        account.sold(sale, session.time, back);
        account.earn(Math.round((sale.earned() + swapped) * OeConfig.tradeStandingFactor.get()));
        ledgers.setDirty();
        TheaterSkills.addStat(id, "money.earned", sale.earned());
        TheaterSkills.addStat(id, "money.spent", cost);
        boolean instant = instantDelivery(server, session.radio);
        long due = instant ? Orders.now(server) : Orders.now(server) + OeConfig.deliveryMinutes.get() * 1200L;
        Orders.of(server).add(id, buyer, session.radio, due, order);
        if (instant) {
            Orders.of(server).deliver(server);
        }
        told.forEach(Runnable::run);
        int reached = Levels.of(server, account, id, trader, OeConfig.levels(market.rules().levels()));
        if (reached > level) {
            ScriptEvents.fire("level_up", buyer, deal.trader(), "", 0, reached);
            BarelyCorePayloads.sendToPlayer(player, InsuranceRatesPayload.build(player));
        }
        return "";
    }

    /** Pays the player {@code net}, or takes it from them when it is less than nothing, with change. */
    private static void settle(Inventory inventory, int[] purse, long net) {
        if (net < 0) {
            int[] pay = Money.pay(purse, -net);
            for (int kind = 0; kind < Money.KINDS; kind++) {
                take(inventory, OeContent.MONEY.get(kind), pay[kind]);
            }
            net += Money.total(pay);
        }
        int[] change = Money.change(net);
        for (int kind = Money.KINDS - 1; kind >= 0; kind--) {
            Item money = OeContent.MONEY.get(kind);
            for (int left = change[kind]; left > 0; left -= money.getDefaultMaxStackSize()) {
                inventory.placeItemBackInInventory(new ItemStack(money, Math.min(left, money.getDefaultMaxStackSize())), Prediction.SERVER_ONLY);
            }
        }
        inventory.setChanged();
    }

    /** Insures what was picked, all of it or nothing, or hands over what has come back. */
    public static void insure(ServerPlayer player, InsurePayload wanted) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            return;
        }
        if (!works(player, session)) {
            shut(player);
            return;
        }
        if (++session.answers > MOST_ANSWERS) {
            session.age = SEND_EVERY;
            return;
        }
        MinecraftServer server = player.level().getServer();
        Market market = MarketLoader.get(server);
        Identifier name = Identifier.tryParse(wanted.trader());
        Market.Trader trader = name == null ? null : market.trader(name);
        if (trader == null || !answers(Ledgers.of(server), market, player.getUUID(), trader)) {
            return;
        }
        String problem = "";
        if (wanted.revision() == session.revision && !changed(player, session)) {
            if (wanted.slots().isEmpty()) {
                Insurance.collect(player, trader);
            } else {
                Inventory inventory = player.getInventory();
                Map<Integer, Integer> prices = new HashMap<>();
                Insurance.view(player, market, trader).items().forEach(cover -> prices.put(cover.slot(), cover.price()));
                long cost = wanted.slots().stream().distinct().mapToLong(slot -> prices.getOrDefault(slot, 0)).sum();
                int[] purse = purse(inventory);
                if (!prices.keySet().containsAll(wanted.slots())) {
                    problem = "goods";
                } else if (Money.total(purse) < cost) {
                    problem = "money";
                } else {
                    long paid = 0;
                    for (int slot : wanted.slots().stream().distinct().toList()) {
                        if (Insurance.insure(player, slot, trader.insuranceMinutes())) {
                            paid += prices.get(slot);
                        }
                    }
                    settle(inventory, purse(inventory), -paid);
                    TheaterSkills.addStat(player.getUUID(), "money.spent", paid);
                }
            }
        }
        send(player, session, TradePayload.State.UPDATE, problem);
    }

    /** Insures one slot from Operator's Armory's GearMenu with a chosen trader, outside a raid. */
    public static void insureContext(ServerPlayer player, ContextInsurePayload wanted) {
        if (!Insurance.available() || !OeConfig.insurance.get() || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (Zones.inRaid(player.getUUID())) {
            player.sendSystemMessage(Component.translatable("message.oe.insure_in_raid"), true);
            return;
        }
        if (player.containerMenu == null || player.containerMenu.containerId != wanted.containerId()) {
            return;
        }
        if (wanted.slotIndex() < 0 || wanted.slotIndex() >= player.containerMenu.slots.size()) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        Market market = MarketLoader.get(server);
        Identifier name = Identifier.tryParse(wanted.trader());
        Market.Trader trader = name == null ? null : market.trader(name);
        if (trader == null || trader.insurance() <= 0 || !answers(Ledgers.of(server), market, player.getUUID(), trader)) {
            return;
        }
        Slot slot = player.containerMenu.getSlot(wanted.slotIndex());
        boolean gearOwn = slot.getClass().getName().equals(GEAR_OWN);
        if (!(slot.container instanceof Inventory) && !gearOwn) {
            return;
        }
        int carrying = gearOwn ? carrying(slot) : -1;
        if (carrying == SECURE_PLACE) {
            return;
        }
        Inventory inventory = player.getInventory();
        Component traderName = Component.translatable("trader." + trader.id().getNamespace() + "." + trader.id().getPath());
        if (carrying >= 0) {
            List<ItemStack> worn = Insurance.worn(player);
            if (carrying >= worn.size()) {
                return;
            }
            ItemStack piece = worn.get(carrying);
            int cost = Insurance.quote(player, market, trader, piece);
            if (cost <= 0) {
                return;
            }
            int[] purse = purse(inventory);
            if (Money.total(purse) < cost) {
                player.sendSystemMessage(Component.translatable("message.oe.insure_short", cost), true);
                return;
            }
            if (Insurance.insureWornPiece(player, carrying, trader.insuranceMinutes())) {
                settle(inventory, purse(inventory), -cost);
                TheaterSkills.addStat(player.getUUID(), "money.spent", cost);
                player.containerMenu.broadcastChanges();
                sendInsuredMessage(player, traderName, cost, trader.insuranceMinutes());
            }
            return;
        }
        ItemStack stack = slot.getItem();
        int cost = Insurance.quote(player, market, trader, stack);
        if (cost <= 0) {
            return;
        }
        int[] purse = purse(inventory);
        if (Money.total(purse) < cost) {
            player.sendSystemMessage(Component.translatable("message.oe.insure_short", cost), true);
            return;
        }
        ItemStack marked = stack.copy();
        if (Insurance.insureStack(player, marked, trader.insuranceMinutes())) {
            slot.set(marked);
            slot.setChanged();
            settle(inventory, purse(inventory), -cost);
            TheaterSkills.addStat(player.getUUID(), "money.spent", cost);
            player.containerMenu.broadcastChanges();
            sendInsuredMessage(player, traderName, cost, trader.insuranceMinutes());
        }
    }

    private static void sendInsuredMessage(ServerPlayer player, Component traderName, int cost, int minutes) {
        String eta = InsuranceQuote.formatMinutes(minutes);
        if (!eta.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.oe.insured", traderName, cost, eta), true);
        } else {
            player.sendSystemMessage(Component.translatable("message.oe.insured_no_time", traderName, cost), true);
        }
    }

    private static int carrying(Slot slot) {
        try {
            return (int) slot.getClass().getMethod("carrying").invoke(slot);
        } catch (ReflectiveOperationException e) {
            return -1;
        }
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** What came in a kit is neither money nor to swap. */
    private static boolean counts(ItemStack stack, Item item) {
        return stack.is(item) && !Kits.marked(stack);
    }

    private static void take(Inventory inventory, Item item, int count) {
        for (int slot = Inventory.INVENTORY_SIZE; slot >= 0 && count > 0; slot--) {
            ItemStack stack = at(inventory, slot);
            if (counts(stack, item)) {
                int now = Math.min(count, stack.getCount());
                stack.shrink(now);
                count -= now;
            }
        }
    }
}
