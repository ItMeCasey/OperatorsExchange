package com.itmecasey.oe.neoforge.dev;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.oe.script.ScriptEvents;
import com.itmecasey.oe.script.OeApi;
import com.itmecasey.oe.script.KubeJsBridge;
import com.itmecasey.oe.compat.Pages;
import com.itmecasey.oe.compat.LookAt;
import com.itmecasey.oe.compat.Kind;
import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.Ids;
import com.itmecasey.oe.ModInfo;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.block.CrateBlock;
import com.itmecasey.oe.block.CrateBlockEntity;
import com.itmecasey.oe.block.ShelfBlock;
import com.itmecasey.oe.block.ShelfBlockEntity;
import com.itmecasey.oe.deal.DealPayload;
import com.itmecasey.oe.deal.Kits;
import com.itmecasey.oe.deal.Ledgers;
import com.itmecasey.oe.deal.Orders;
import com.itmecasey.oe.deal.TradePayload;
import com.itmecasey.oe.deal.Trading;
import com.itmecasey.oe.deal.Zones;
import com.itmecasey.oe.find.GearPanel;
import com.itmecasey.oe.find.Cache;
import com.itmecasey.oe.find.FindBlock;
import com.itmecasey.oe.find.FindBlockEntity;
import com.itmecasey.oe.find.FindEntity;
import com.itmecasey.oe.find.Finds;
import com.itmecasey.oe.find.SearchMenu;
import com.itmecasey.oe.find.SearchedEntity;
import com.itmecasey.oe.find.Searches;
import com.itmecasey.oe.find.SetupMenu;
import com.itmecasey.oe.market.Appraisal;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Headless self test: runs on a real server at startup, prints SELFTEST lines and stops the server. */
public final class SelfTest {
    private static final Identifier PEDDLER = Ids.id("peddler");
    private static final Identifier TECHNICIAN = Ids.id("technician");
    private static final Identifier PAWNBROKER = Ids.id("pawnbroker");
    private static final Identifier QUARTERMASTER = Ids.id("quartermaster");
    private static final Identifier COLLECTOR = Ids.id("collector");
    private static final Identifier MEDIC = Ids.id("medic");
    private static final BlockPos RADIO = new BlockPos(8, 100, 8);
    private static final Map<UUID, TradePayload> TOLD = new HashMap<>();
    /** Everything that was dropped. Entities cannot be looked up while the server only starts. */
    private static final List<ItemStack> DROPPED = new ArrayList<>();
    private static int failures;
    /** Ticks until {@link #later}: entities can only be looked up once their chunk ticks. */
    private static int wait;
    private static MinecraftServer server;
    private static ServerLevel level;

    private SelfTest() {
    }

    public static void install() {
        BarelyCoreEvents.serverStarted(SelfTest::run);
        BarelyCoreEvents.serverTick(ticking -> {
            if (wait > 0 && --wait == 0) {
                guarded(SelfTest::later);
                System.out.println("SELFTEST DONE failures=" + failures);
                // a made-up player left on the server ends the last tick in an error
                List.copyOf(server.getPlayerList().getPlayers()).forEach(server.getPlayerList()::remove);
                server.halt(false);
            }
        });
        BarelyCoreEntities.onJoin(entity -> {
            if (entity instanceof ItemEntity item) {
                DROPPED.add(item.getItem().copy());
            }
        });
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static void same(String name, Object wanted, Object got) {
        check(name + (wanted.equals(got) ? "" : ": wanted " + wanted + ", got " + got), wanted.equals(got));
    }

    private static void run(MinecraftServer started) {
        failures = 0;
        server = started;
        level = server.overworld();
        EVENTS.clear();
        ScriptEvents.NAMES.forEach(name -> KubeJsBridge.API.on(name, event -> EVENTS.merge(event.name(), 1, Integer::sum)));
        guarded(() -> {
            content();
            if (BarelyCoreMods.isLoaded("ot")) {
                join("Buyer");
                join("Other");
                finds();
                if (BarelyCoreMods.isLoaded("oa")) {
                    armoryFinds();
                }
                return;
            }
            market();
            floor();
            selling();
            buying();
            crate();
            waiting();
            raid();
            settings();
            kits();
            shelf();
            saving();
            loot();
            if (BarelyCoreMods.isLoaded("oa")) {
                armory();
                armoryFinds();
            }
            finds();
            scripting();
        });
        for (int x = -1; x <= 1; x++) {
            for (int z = 1; z <= 3; z++) {
                level.setChunkForced(x, z, true);
            }
        }
        // made-up players do not live through a tick
        List.copyOf(server.getPlayerList().getPlayers()).forEach(server.getPlayerList()::remove);
        wait = 60;
    }

    private static final Map<String, Integer> EVENTS = new java.util.TreeMap<>();

    /** What recipe viewers, Jade, SMWTI and scripts are given. It changes the market, so it comes last. */
    private static void scripting() {
        ServerPlayer seller = server.getPlayerList().getPlayerByName("Buyer");
        seller.closeContainer();
        seller.teleportTo(RADIO.getX() + .5, RADIO.getY(), RADIO.getZ() + 3.5);
        level.setBlockAndUpdate(RADIO, OeContent.RADIO.defaultBlockState());
        var account = Ledgers.of(server).account(seller.getUUID(), PEDDLER);
        var steps = MarketLoader.get(server).rules().levels();
        account.earn(Math.max(0, steps.getLast() - 1 - account.standing()));
        seller.getInventory().clearContent();
        give(seller, 0, "mug", 1);
        open(seller);
        deal(seller, PEDDLER, Map.of(0, 1), Map.of());
        check("scripts hear of deals, levels, deliveries and searches: " + EVENTS, EVENTS.keySet().containsAll(List.of("sell", "buy", "swap", "kit", "level_up", "delivery", "open", "found")));
        Pages pages = Pages.build(server);
        for (Kind kind : Kind.values()) {
            check("recipe viewers have pages of " + kind.id, pages.pages().stream().anyMatch(page -> page.kind() == kind));
        }
        check("every page has its own id and something to show", pages.pages().stream().map(Pages.Page::id).distinct().count() == pages.pages().size()
            && pages.pages().stream().allMatch(page -> !page.outputs().isEmpty() && page.outputs().size() <= page.kind().outputs && page.inputs().size() <= page.kind().inputs));
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), server.registryAccess());
        Pages.CODEC.encode(buffer, pages);
        int size = buffer.readableBytes();
        check(pages.pages().size() + " pages arrive as they were sent, in " + size + " bytes", size < 1_000_000 && Pages.CODEC.decode(buffer).pages().size() == pages.pages().size());

        OeApi api = KubeJsBridge.API;
        api.addGood("oe:peddler", "melon", "minecraft:melon", 4, 20, 1, 2);
        api.setValue("minecraft:melon", "household", 3, "common");
        api.addSwap("oe:peddler", "melon_swap", Map.of("oe:matches", 2), "minecraft:melon", 1, 1, 1);
        api.remove("oe:peddler", "apple");
        check("a script adds a good", api.goods("oe:peddler").stream().anyMatch(good -> good.get("id").equals("melon") && good.get("price").equals(20.0)));
        check("and a swap", api.swaps("oe:peddler").stream().anyMatch(swap -> swap.get("id").equals("melon_swap")));
        check("and takes one away", api.goods("oe:peddler").stream().noneMatch(good -> good.get("id").equals("apple")));
        check("and says what something is worth", api.value("minecraft:melon") != null && api.value("minecraft:melon").get("value").equals(3.0));
        api.addGood("oe:peddler", "bread", "minecraft:bread", 1, 7, 1, 1);
        check("and replaces one", api.goods("oe:peddler").stream().filter(good -> good.get("id").equals("bread")).map(good -> good.get("price")).toList().equals(List.of(7.0)));
        check("six traders for scripts, seven with Armory", api.traders().size() == (BarelyCoreMods.isLoaded("oa") ? 7 : 6));

        BlockPos radio = RADIO;
        check("looking at a radio does not fail", LookAt.of(level, radio, level.getBlockEntity(radio)) != null);
    }

    private interface Part {
        void run() throws Exception;
    }

    private static void guarded(Part part) {
        try {
            part.run();
        } catch (Throwable t) {
            t.printStackTrace();
            check("self test threw " + t, false);
        }
    }

    private static ServerPlayer join(String name) {
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name);
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(server, level, profile, cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        // it takes the old one's place and keeps what would go to a client
        new ServerGamePacketListenerImpl(server, connection, player, cookie) {
            @Override
            public void send(Packet<?> packet) {
                if (packet instanceof ClientboundCustomPayloadPacket(var payload) && payload instanceof TradePayload told) {
                    TOLD.put(player.getUUID(), told);
                }
            }
        };
        player.connection.markClientLoaded();
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().invulnerable = true;
        player.teleportTo(RADIO.getX() + .5, RADIO.getY(), RADIO.getZ() + 3.5);
        return player;
    }

    private static Item item(String id) {
        return OeContent.ITEMS.get(id);
    }

    private static void give(ServerPlayer player, int slot, String id, int count) {
        player.getInventory().setItem(slot, new ItemStack(item(id), count));
    }

    private static int has(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }

    private static long money(ServerPlayer player) {
        return has(player, item("coin")) + 10L * has(player, item("note")) + 100L * has(player, item("notes")) + 1000L * has(player, item("bundle"));
    }

    private static TradePayload open(ServerPlayer player) {
        TOLD.remove(player.getUUID());
        Trading.open(player, RADIO);
        return TOLD.get(player.getUUID());
    }

    private static TradePayload.Trader trader(TradePayload shown, Identifier id) {
        return shown.traders().stream().filter(one -> one.id().equals(id)).findFirst().orElseThrow();
    }

    private static TradePayload deal(ServerPlayer player, Identifier trader, Map<Integer, Integer> sell, Map<String, Integer> take) {
        Trading.answer(player, DealPayload.with(TOLD.get(player.getUUID()).revision(), trader, sell, take));
        return TOLD.get(player.getUUID());
    }

    private static void content() {
        same("4 pieces of money", 4, OeContent.MONEY.size());
        same("67 pieces of loot", 67, Catalog.LOOT.size());
        check("every item is registered", OeContent.ITEMS.entrySet().stream().allMatch(e -> BuiltInRegistries.ITEM.getValue(Ids.id(e.getKey())) == e.getValue()));
        check("8 places on the shelf", Catalog.SHELF.size() == 8 && OeContent.ITEMS.keySet().containsAll(Catalog.SHELF.keySet()));
    }

    private static void market() {
        Market market = MarketLoader.get(server);
        same("the traders in order", BarelyCoreMods.isLoaded("oa") ? List.of(PEDDLER, TECHNICIAN, PAWNBROKER, QUARTERMASTER, COLLECTOR, Ids.id("importer"), MEDIC) : List.of(PEDDLER, TECHNICIAN, PAWNBROKER, QUARTERMASTER, COLLECTOR, MEDIC), market.traders().stream().map(Market.Trader::id).toList());
        check("all loot has a value and a trader who pays all of it", Catalog.LOOT.keySet().stream().allMatch(id -> {
            Market.Value value = market.value(new ItemStack(item(id)));
            return value != null && value.value() > 0 && market.traders().stream().anyMatch(trader -> trader.pays().getOrDefault(value.kind(), 0.0) == 1);
        }));
        check("money has no value of its own", OeContent.MONEY.stream().allMatch(money -> market.value(new ItemStack(money)) == null));
        same("the peddler has what the test pack adds, without the unknown thing", List.of("apple", "sword"), market.trader(PEDDLER).goods().stream().map(Market.Good::id).filter(id -> id.equals("apple") || id.equals("sword") || id.equals("unknown")).toList());
        boolean armory = BarelyCoreMods.isLoaded("oa");
        for (Market.Trader trader : market.traders()) {
            // medic intentionally sells only Operators' Infirmary and Operators' Territories items
            if (trader.id().equals(MEDIC)) {
                continue;
            }
            check(trader.id() + " sells things of the game at once and at every level", IntStream.rangeClosed(1, 3).allMatch(at -> trader.goods().stream().anyMatch(good -> good.level() == at && isPlain(good.item()))));
        }
        same("materials and weapons of the game only without Armory", !armory, market.trader(QUARTERMASTER).good("bow") != null && market.trader(TECHNICIAN).good("iron_ingot") != null);
        check("swaps for things of a mod that is not there are hidden", BarelyCoreMods.isLoaded("oi") || Stream.of("bandage_swap", "field_ration_swap", "splint_kit_swap", "morphine_pen_swap").allMatch(id -> market.traders().stream().allMatch(trader -> trader.swap(id) == null)));
        same("and so are those for gear", armory, market.trader(PEDDLER).swap("headlamp_swap") != null);
        check("things of the game are not bought", market.traders().stream().flatMap(trader -> trader.goods().stream()).filter(good -> isPlain(good.item())).allMatch(good -> Appraisal.value(market, good.item(), server.registryAccess()) == 0));
        made(market);
        ItemStack bundle = new ItemStack(item("coin"));
        same("money is worth nothing to sell", 0.0, Appraisal.value(market, bundle, server.registryAccess()));
    }

    private static boolean isPlain(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("minecraft");
    }

    /** Nothing that traders buy can be made with anything of the game they sell, not in many steps either and with everything else for free. */
    private static void made(Market market) {
        Set<Identifier> have = new HashSet<>();
        // without what the test pack adds
        market.traders().forEach(trader -> trader.goods().stream().filter(good -> isPlain(good.item()) && !good.id().equals("sword") && !good.id().equals("apple")).forEach(good -> have.add(BuiltInRegistries.ITEM.getKey(good.item().getItem()))));
        Map<Identifier, Set<Identifier>> recipes = new HashMap<>();
        int read = 0;
        for (var file : server.getResourceManager().listResources("recipe", id -> id.getPath().endsWith(".json")).entrySet()) {
            try (var reader = file.getValue().openAsReader()) {
                var recipe = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                // without a name it is one that changes the thing itself, like a trim
                if (recipe.has("result") && (!recipe.get("result").isJsonObject() || recipe.getAsJsonObject("result").has("id"))) {
                    var result = recipe.remove("result");
                    Identifier out = Identifier.parse(result.isJsonObject() ? result.getAsJsonObject().get("id").getAsString() : result.getAsString());
                    List.of("type", "category", "group", "pattern").forEach(recipe::remove);
                    names(recipe, recipes.computeIfAbsent(out, id -> new HashSet<>()));
                    read++;
                }
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }
        for (int before = -1; before != have.size();) {
            before = have.size();
            recipes.forEach((out, from) -> {
                if (from.stream().anyMatch(have::contains)) {
                    have.add(out);
                }
            });
        }
        check("the recipes are read: " + read + ", and from what is sold come " + have.size() + " things", read > 1000 && have.contains(Identifier.parse("minecraft:jack_o_lantern")));
        same("nothing that is bought can be made of them", List.of(), have.stream().filter(id -> market.values().containsKey(id)).toList());
    }

    private static void names(com.google.gson.JsonElement json, Set<Identifier> out) {
        if (json.isJsonObject()) {
            json.getAsJsonObject().entrySet().forEach(one -> names(one.getValue(), out));
        } else if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(one -> names(one, out));
        } else if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            String name = json.getAsString();
            if (name.startsWith("#")) {
                BuiltInRegistries.ITEM.getTagOrEmpty(net.minecraft.tags.TagKey.create(Registries.ITEM, Identifier.parse(name.substring(1)))).forEach(item -> out.add(BuiltInRegistries.ITEM.getKey(item.value())));
            } else if (Identifier.tryParse(name) != null) {
                out.add(Identifier.parse(name));
            }
        }
    }

    private static void kits() {
        ServerPlayer player = join("Beggar");
        Market market = MarketLoader.get(server);
        TradePayload shown = open(player);
        check("everybody who answers has a kit", shown.traders().stream().allMatch(trader -> trader.goods().stream().anyMatch(good -> good.id().equals("kit") && good.price() == 0 && good.left() == 1) == trader.answers()));
        deal(player, COLLECTOR, Map.of(), Map.of("kit", 1));
        check("none from who does not answer", Orders.of(server).of(player.getUUID()).isEmpty());
        deal(player, PEDDLER, Map.of(), Map.of("kit", 2));
        check("not two at once", Orders.of(server).of(player.getUUID()).isEmpty() && TOLD.get(player.getUUID()).problem().equals("stock"));
        shown = deal(player, PEDDLER, Map.of(), Map.of("kit", 1));
        TradePayload.Good next = trader(shown, PEDDLER).goods().getFirst();
        check("a kit is on its way, and costs and counts nothing", shown.orders() == 1 && shown.seconds() > 295 && trader(shown, PEDDLER).standing() == 0 && trader(shown, PEDDLER).refill() == 0);
        check("the next in four hours", next.id().equals("kit") && next.left() == 0 && next.again() > 4 * 3600 - 10 && next.again() <= 4 * 3600);
        deal(player, PEDDLER, Map.of(), Map.of("kit", 1));
        check("and not before", Orders.of(server).of(player.getUUID()).size() == 1 && TOLD.get(player.getUUID()).problem().equals("stock"));
        shown = deal(player, QUARTERMASTER, Map.of(), Map.of("kit", 1));
        same("each trader has their own", 2, shown.orders());
        var hours = OeConfig.kitHours;
        OeConfig.kitHours = () -> 0.0;
        shown = open(player);
        check("kits can be turned off", shown.traders().stream().flatMap(trader -> trader.goods().stream()).noneMatch(good -> good.id().equals("kit")));
        deal(player, TECHNICIAN, Map.of(), Map.of("kit", 1));
        same("then nobody gets one", 2, Orders.of(server).of(player.getUUID()).size());
        OeConfig.kitHours = hours;

        boolean armory = BarelyCoreMods.isLoaded("oa");
        CraftingRecipe mend = (CraftingRecipe) server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse("minecraft:repair_item"))).orElseThrow().value();
        check("two swords can be mended", mend.matches(CraftingInput.of(2, 1, List.of(new ItemStack(Items.IRON_SWORD), new ItemStack(Items.IRON_SWORD))), level));
        for (Market.Trader trader : market.traders()) {
            Set<Set<Item>> kinds = new HashSet<>();
            boolean armed = true;
            boolean worthless = true;
            boolean apart = true;
            boolean merged = false;
            int guns = 0;
            for (int i = 0; i < 300; i++) {
                List<ItemStack> kit = Kits.draw(player, trader.id());
                kinds.add(kit.stream().map(ItemStack::getItem).collect(java.util.stream.Collectors.toSet()));
                armed &= kit.stream().anyMatch(SelfTest::isWeapon);
                for (ItemStack stack : kit) {
                    if (Kits.marked(stack)) {
                        var two = CraftingInput.of(2, 1, List.of(stack.copyWithCount(1), new ItemStack(stack.getItem())));
                        merged |= mend.matches(two, level) || mend.matches(CraftingInput.of(2, 1, List.of(stack.copyWithCount(1), stack.copyWithCount(1))), level);
                    }
                    worthless &= Appraisal.value(market, stack, server.registryAccess()) == 0 && Kits.marked(stack) == (market.value(stack) != null);
                    if (BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().matches("m9c_frame|r6_frame|m9k_receiver|g12_receiver")) {
                        guns++;
                        // without the gun's own mark only its worn frame and the rounds are worth something, so every part has its mark
                        ItemStack bare = stack.copy();
                        bare.remove(Kits.MARK);
                        ItemStack frame = bare.copy();
                        frame.remove(BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(Identifier.parse("oa:parts")));
                        ItemStack whole = bare.copy();
                        whole.remove(BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(Identifier.parse("oa:marks")));
                        double left = Appraisal.value(market, bare, server.registryAccess());
                        apart &= left > 0 && Math.abs(left - Appraisal.value(market, frame, server.registryAccess())) < .01 && Appraisal.value(market, whole, server.registryAccess()) > left + 10;
                    }
                }
            }
            check(trader.id() + "'s kits always have a weapon", armed);
            check("nothing in them can be mended into one that is bought", !merged);
            check("no trader takes any of it, and it is not always the same: " + kinds.size(), worthless && kinds.size() > 3);
            check("nor the parts of the guns in it, " + guns, apart && (guns > 0) == (armory && !trader.id().equals(PEDDLER) && !trader.id().equals(COLLECTOR)));
        }
        ItemStack marked = new ItemStack(item("matches"), 3);
        marked.set(Kits.MARK, net.minecraft.util.Unit.INSTANCE);
        player.getInventory().setItem(0, marked);
        ItemStack coins = new ItemStack(item("bundle"), 3);
        coins.set(Kits.MARK, net.minecraft.util.Unit.INSTANCE);
        player.getInventory().setItem(1, coins);
        give(player, 2, "mug", 1);
        shown = open(player);
        check("what has the mark is not money and not for sale", shown.money() == 0 && shown.slots().stream().allMatch(slot -> slot.index() == 2));
        deal(player, PEDDLER, Map.of(), Map.of("bread_swap", 1));
        check("nor to swap", TOLD.get(player.getUUID()).problem().equals("goods") && has(player, item("mug")) == 1);
        player.getInventory().clearContent();
        crateOf(server.getPlayerList().getPlayerByName("Beggar"));
        time(6100);
        Orders.of(server).deliver(server);
        CrateBlockEntity crate = crateOf(player);
        check("both kits are in one crate", crate != null && Orders.of(server).of(player.getUUID()).isEmpty() && IntStream.range(0, crate.items().getContainerSize()).mapToObj(crate.items()::getItem).filter(SelfTest::isWeapon).count() >= 2);
        crate.items().clearContent();
        level.setBlockAndUpdate(crate.getBlockPos(), Blocks.AIR.defaultBlockState());
        server.getPlayerList().remove(player);
    }

    private static boolean isWeapon(ItemStack stack) {
        return stack.is(net.minecraft.tags.ItemTags.SWORDS) || stack.is(net.minecraft.tags.ItemTags.AXES)
            || BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().matches("oa:(knife_.*|crowbar|baton|machete|tomahawk|m9c_frame|r6_frame|m9k_receiver|g12_receiver)");
    }

    private static void floor() {
        for (BlockPos pos : BlockPos.betweenClosed(RADIO.offset(-6, -1, -6), RADIO.offset(6, -1, 6))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        if (level.getBlockState(RADIO).is(OeContent.RADIO)) {
            return;
        }
        level.setBlockAndUpdate(RADIO, OeContent.RADIO.defaultBlockState().setValue(CrateBlock.FACING, Direction.SOUTH));
    }

    private static void selling() {
        ServerPlayer player = join("Seller");
        TradePayload shown = open(player);
        check("the radio opens", shown != null && shown.state() == TradePayload.State.OPEN && shown.traders().size() == 6);
        check("the collector does not answer yet", !trader(shown, COLLECTOR).answers() && trader(shown, COLLECTOR).goods().isEmpty());
        give(player, 0, "mug", 8);
        give(player, 1, "golden_duck", 1);
        player.getInventory().setItem(2, new ItemStack(Items.DIRT, 5));
        Trading.answer(player, DealPayload.with(shown.revision(), PEDDLER, Map.of(0, 1), Map.of()));
        same("a deal with an old screen does nothing", 0L, money(player));
        shown = TOLD.get(player.getUUID());
        same("the screen has the mugs and the duck, not the dirt", List.of(0, 1), shown.slots().stream().map(TradePayload.Slot::index).toList());
        for (Map<Integer, Integer> wrong : List.of(Map.of(0, 9), Map.of(0, -1), Map.of(0, 0), Map.of(1, 2), Map.of(2, 1), Map.of(40, 1), Map.of(-1, 1), Map.of(5, 1))) {
            deal(player, PEDDLER, wrong, Map.of());
            check("selling " + wrong + " is refused", money(player) == 0 && has(player, item("mug")) == 8 && !TOLD.get(player.getUUID()).problem().isEmpty());
        }
        shown = deal(player, PEDDLER, Map.of(0, 8), Map.of());
        // 6 6 6 6 6 5 5 5: 6 less 2% for every one before it
        same("eight mugs", 45L, money(player));
        same("the screen hears that it is done", TradePayload.State.DONE, shown.state());
        check("the mugs are gone", has(player, item("mug")) == 0);
        same("standing", 45L, trader(shown, PEDDLER).standing());
        same("the money on the screen", 45L, shown.money());
        give(player, 10, "mug", 1);
        Trading.answer(player, DealPayload.with(shown.revision(), PEDDLER, Map.of(10, 1), Map.of()));
        shown = TOLD.get(player.getUUID());
        check("the price stays down", trader(shown, PEDDLER).offers().getLast().part() < .85);
        check("but not with others", trader(shown, PAWNBROKER).offers().stream().allMatch(offer -> offer.part() == 1));
        Ledgers.of(server).account(player.getUUID(), PAWNBROKER).earn(4000);
        shown = open(player);
        same("level 2", 2, trader(shown, PAWNBROKER).level());
        check("the collector answers", trader(shown, COLLECTOR).answers());
        long before = money(player);
        deal(player, COLLECTOR, Map.of(1, 1), Map.of());
        same("the duck brings all of its value", before + 2200, money(player));
        for (int slot = 0; slot < 36; slot++) {
            give(player, slot, "teddy_bear", 4);
        }
        open(player);
        DROPPED.clear();
        deal(player, PEDDLER, Map.of(0, 1), Map.of());
        same("money goes to the ground when there is no room", 35, DROPPED.stream().mapToInt(stack -> stack.getCount() * (stack.is(item("note")) ? 10 : 1)).sum());
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("coin"), 12));
        player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
        check("ten coins become a note", has(player, item("coin")) == 2 && has(player, item("note")) == 1);
        for (int slot : new int[] {0, 1}) {
            for (boolean full : new boolean[] {false, true}) {
                changeAll(player, slot, full, "coin", 10, false, 10);
                changeAll(player, slot, full, "bundle", 1, true, 1000);
            }
        }
        player.getInventory().clearContent();
        player.getInventory().setItem(net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND, new ItemStack(item("note"), 3));
        same("money in the off hand counts", 30L, open(player).money());
        deal(player, PEDDLER, Map.of(), Map.of("apple", 1));
        same("and pays", 5L, money(player));
        shown = open(player);
        give(player, 3, "mug", 1);
        shown = open(player);
        var factor = OeConfig.priceFactor;
        OeConfig.priceFactor = () -> 2.0;
        Trading.answer(player, DealPayload.with(shown.revision(), PEDDLER, Map.of(3, 1), Map.of()));
        check("a deal at prices that changed meanwhile does nothing", money(player) == 5 && has(player, item("mug")) == 1);
        OeConfig.priceFactor = factor;
        Trading.leave(player);
    }

    /** The way a player does it, through the game mode, which sets the hand afterwards. */
    private static void changeAll(ServerPlayer player, int slot, boolean full, String id, int count, boolean sneak, long worth) {
        player.getInventory().clearContent();
        for (int i = 0; full && i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }
        player.getInventory().setSelectedSlot(slot);
        give(player, slot, id, count);
        player.setShiftKeyDown(sneak);
        player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        player.getInventory().setSelectedSlot(0);
        check(count + " " + id + " in slot " + slot + (full ? ", all others full," : "") + " keep their worth", money(player) == worth && has(player, item(id)) == 0);
    }

    private static void buying() {
        ServerPlayer player = join("Buyer");
        give(player, 0, "note", 6);
        TradePayload shown = open(player);
        deal(player, PEDDLER, Map.of(), Map.of("apple", 3));
        check("too little money", money(player) == 60 && Orders.of(server).of(player.getUUID()).isEmpty() && TOLD.get(player.getUUID()).problem().equals("money"));
        deal(player, PEDDLER, Map.of(), Map.of("sword", 1));
        check("level too low", TOLD.get(player.getUUID()).problem().equals("level"));
        for (Map<String, Integer> wrong : List.of(Map.of("apple", -1), Map.of("apple", 0), Map.of("nothing", 1), Map.of("bread_swap", 1), Map.of("apple", Integer.MAX_VALUE), Map.of("bread_swap", Integer.MAX_VALUE))) {
            deal(player, PEDDLER, Map.of(), wrong);
            check("taking " + wrong + " is refused", money(player) == 60 && Orders.of(server).of(player.getUUID()).isEmpty());
        }
        deal(player, COLLECTOR, Map.of(), Map.of("apple", 1));
        check("who does not answer sells nothing", money(player) == 60);
        shown = deal(player, PEDDLER, Map.of(), Map.of("apple", 2));
        same("two apples for 50", 10L, money(player));
        check("nothing in the inventory", has(player, Items.APPLE) == 0);
        same("one order", 1, shown.orders());
        check("five minutes", shown.seconds() > 295 && shown.seconds() <= 300);
        same("one apple left", 1, trader(shown, PEDDLER).goods().stream().filter(good -> good.id().equals("apple")).findFirst().orElseThrow().left());
        check("refill in four hours", trader(shown, PEDDLER).refill() > 4 * 3600 - 10);
        give(player, 1, "matches", 5);
        give(player, 2, "mug", 1);
        open(player);
        deal(player, PEDDLER, Map.of(1, 3), Map.of("bread_swap", 1));
        check("what is sold cannot be swapped as well", has(player, item("matches")) == 5 && TOLD.get(player.getUUID()).problem().equals("goods"));
        long standing = trader(TOLD.get(player.getUUID()), PEDDLER).standing();
        shown = deal(player, PEDDLER, Map.of(1, 2), Map.of("bread_swap", 1));
        check("a swap and a sale in one", has(player, item("matches")) == 0 && has(player, item("mug")) == 0 && money(player) == 18);
        same("a swap counts by what was given", standing + 8 + 3 * 4 + 6, trader(shown, PEDDLER).standing());
        deal(player, PEDDLER, Map.of(), Map.of("bread_swap", 1));
        check("swaps run out", TOLD.get(player.getUUID()).problem().equals("stock"));
        player.teleportTo(RADIO.getX() + 30, RADIO.getY(), RADIO.getZ());
        Trading.answer(player, DealPayload.with(TOLD.get(player.getUUID()).revision(), PEDDLER, Map.of(), Map.of("apple", 1)));
        check("far away the screen closes", TOLD.get(player.getUUID()).state() == TradePayload.State.CLOSE && !Trading.isOpen(player) && money(player) == 18);
        player.teleportTo(RADIO.getX() + .5, RADIO.getY(), RADIO.getZ() + 3.5);
    }

    private static CrateBlockEntity crateOf(ServerPlayer player) {
        return Direction.Plane.HORIZONTAL.stream().map(side -> level.getBlockEntity(RADIO.relative(side))).filter(CrateBlockEntity.class::isInstance).map(CrateBlockEntity.class::cast)
            .filter(crate -> crate.belongsTo(player.getUUID())).findFirst().orElse(null);
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.closeContainer();
        level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
    }

    private static void time(long ticks) {
        level.getLevelData();
        server.getWorldData().overworldData().setGameTime(level.getGameTime() + ticks);
    }

    private static void crate() {
        ServerPlayer player = server.getPlayerList().getPlayerByName("Buyer");
        ServerPlayer other = join("Other");
        time(5 * 1200 - 40);
        Orders.of(server).deliver(server);
        check("no crate before the time", crateOf(player) == null);
        time(60);
        Orders.of(server).deliver(server);
        CrateBlockEntity crate = crateOf(player);
        check("a crate after five minutes", crate != null && Orders.of(server).of(player.getUUID()).isEmpty());
        BlockPos pos = crate.getBlockPos();
        same("apples and bread in it", List.of(2, 4), List.of(crate.items().countItem(Items.APPLE), crate.items().countItem(Items.BREAD)));
        use(other, pos);
        check("nobody else opens it", other.containerMenu == other.inventoryMenu);
        check("it cannot be broken", level.getBlockState(pos).getDestroyProgress(player, level, pos) == 0);
        level.explode(null, pos.getX() + .5, pos.getY() + 2, pos.getZ() + .5, 6, Level.ExplosionInteraction.TNT);
        check("explosions do nothing", level.getBlockEntity(pos) == crate);
        floor();
        check("no other mod sees a container", !((Object) crate instanceof net.minecraft.world.Container)
            && level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos, null) == null);
        BlockEntity copy = BlockEntity.loadStatic(pos, level.getBlockState(pos), crate.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check("it is saved", copy instanceof CrateBlockEntity saved && saved.belongsTo(player.getUUID()) && saved.items().countItem(Items.APPLE) == 2);
        use(player, pos);
        check("the buyer opens it", player.containerMenu != player.inventoryMenu);
        same("the lid is open", CrateBlock.Lid.OPEN, level.getBlockState(pos).getValue(CrateBlock.LID));
        player.getInventory().setItem(20, new ItemStack(Items.DIRT, 3));
        player.containerMenu.setCarried(new ItemStack(Items.DIRT));
        player.containerMenu.clicked(5, 0, ContainerInput.PICKUP, player);
        check("nothing goes in", crate.items().getItem(5).isEmpty() && player.containerMenu.getCarried().is(Items.DIRT));
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.containerMenu.quickMoveStack(player, 0);
        same("apples out", 2, has(player, Items.APPLE));
        player.closeContainer();
        same("closed again", CrateBlock.Lid.CLOSED, level.getBlockState(pos).getValue(CrateBlock.LID));
        level.removeBlock(pos, false);
        same("what is taken away in creative is an order again", 1, Orders.of(server).of(player.getUUID()).size());
        Orders.of(server).deliver(server);
        crate = crateOf(player);
        check("and comes back", crate != null && crate.items().countItem(Items.BREAD) == 4);
        use(player, crate.getBlockPos());
        player.containerMenu.quickMoveStack(player, 0);
        same("empty", CrateBlock.Lid.EMPTY, level.getBlockState(crate.getBlockPos()).getValue(CrateBlock.LID));
        player.closeContainer();
        check("gone once empty", crateOf(player) == null && has(player, Items.BREAD) == 4);
    }

    private static void waiting() {
        ServerPlayer player = server.getPlayerList().getPlayerByName("Buyer");
        give(player, 0, "bundle", 1);
        open(player);
        deal(player, PEDDLER, Map.of(), Map.of("apple", 1));
        same("change for a bundle", 1000L + 8 - 25, money(player));
        level.removeBlock(RADIO, false);
        time(6100);
        Orders.of(server).deliver(server);
        check("without the radio the order waits", crateOf(player) == null && Orders.of(server).of(player.getUUID()).size() == 1);
        BlockPos second = RADIO.offset(4, 0, 0);
        level.setBlockAndUpdate(second, OeContent.RADIO.defaultBlockState());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            level.setBlockAndUpdate(second.relative(side), Blocks.STONE.defaultBlockState());
        }
        Trading.open(player, second);
        Orders.of(server).deliver(server);
        same("without a place it waits as well", 1, Orders.of(server).of(player.getUUID()).size());
        level.removeBlock(second.relative(Direction.NORTH), false);
        Orders.of(server).deliver(server);
        check("it lands beside the next radio", level.getBlockEntity(second.relative(Direction.NORTH)) instanceof CrateBlockEntity crate && crate.items().countItem(Items.APPLE) == 1);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            level.removeBlock(second.relative(side), false);
        }
        level.removeBlock(second, false);
        floor();
        open(player);
        Orders.of(server).deliver(server);
    }

    private static void raid() {
        ServerPlayer player = server.getPlayerList().getPlayerByName("Buyer");
        CrateBlockEntity crate = crateOf(player);
        check("a crate to try", crate != null);
        give(player, 5, "teddy_bear", 2);
        give(player, 6, "matches", 3);
        give(player, 7, "mug", 1);
        long money = money(player);
        for (Map.Entry<Map<Integer, Integer>, Map<String, Integer>> way : List.of(Map.entry(Map.of(5, 1), Map.<String, Integer>of()), Map.entry(Map.<Integer, Integer>of(), Map.of("apple", 1)),
            Map.entry(Map.<Integer, Integer>of(), Map.of("bread_swap", 1)), Map.entry(Map.<Integer, Integer>of(), Map.of("kit", 1)))) {
            open(player);
            Zones.alsoClosed = who -> true;
            deal(player, PEDDLER, way.getKey(), way.getValue());
            check("in a raid nothing happens with " + way, money(player) == money && has(player, item("matches")) == 3 && TOLD.get(player.getUUID()).state() == TradePayload.State.CLOSE);
            Zones.alsoClosed = who -> false;
        }
        use(player, crate.getBlockPos());
        check("the crate opens outside", player.containerMenu != player.inventoryMenu);
        Zones.alsoClosed = who -> true;
        check("and shuts when a raid begins", !player.containerMenu.stillValid(player));
        use(player, crate.getBlockPos());
        check("and does not open in one", player.containerMenu == player.inventoryMenu);
        check("nor does the radio", open(player) == null);
        Zones.alsoClosed = who -> false;
        use(player, crate.getBlockPos());
        player.containerMenu.quickMoveStack(player, 0);
        player.closeContainer();
        player.getInventory().clearContent();
    }

    private static void settings() {
        ServerPlayer player = server.getPlayerList().getPlayerByName("Other");
        CraftingInput input = CraftingInput.of(3, 3, Stream.of(null, null, Items.COPPER_INGOT, Items.IRON_INGOT, Items.NOTE_BLOCK, Items.IRON_INGOT, Items.GLASS_PANE, Items.REDSTONE, Items.IRON_INGOT)
            .map(one -> one == null ? ItemStack.EMPTY : new ItemStack(one)).toList());
        CraftingRecipe recipe = (CraftingRecipe) server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Ids.id("radio"))).orElseThrow().value();
        check("the radio can be made", recipe.matches(input, level) && recipe.assemble(input).is(item("radio")));
        var radio = OeConfig.radio;
        OeConfig.radio = () -> OeConfig.Radio.OFF;
        check("not when it is off", !recipe.matches(input, level) && open(player) == null);
        OeConfig.radio = radio;
        var factor = OeConfig.priceFactor;
        OeConfig.priceFactor = () -> 2.0;
        give(player, 0, "matches", 1);
        TradePayload shown = open(player);
        same("double prices", List.of(50, 8.0), List.of(trader(shown, PEDDLER).goods().stream().filter(good -> good.id().equals("apple")).findFirst().orElseThrow().price(), shown.slots().getFirst().value()));
        OeConfig.priceFactor = factor;
        var drift = OeConfig.pricesDrift;
        OeConfig.pricesDrift = () -> false;
        give(player, 0, "mug", 8);
        open(player);
        deal(player, PEDDLER, Map.of(0, 8), Map.of());
        same("no drift", 48L, money(player));
        OeConfig.pricesDrift = drift;
        player.getInventory().clearContent();
    }

    private static ItemStack hold(ServerPlayer player, String id) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item(id)));
        return player.getMainHandItem();
    }

    private static void shelf() {
        ServerPlayer player = server.getPlayerList().getPlayerByName("Other");
        ServerPlayer thief = server.getPlayerList().getPlayerByName("Buyer");
        BlockPos ground = RADIO.offset(-4, -1, 3);
        player.teleportTo(level, ground.getX() + .5, ground.getY() + 1, ground.getZ() + 2.5, java.util.Set.of(), 180, 0, true);
        ItemStack held = hold(player, "shelf");
        ((BlockItem) held.getItem()).useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground).add(0, .5, 0), Direction.UP, ground, false)));
        BlockPos base = ground.above();
        List<BlockPos> parts = List.of(base, base.east(), base.above(), base.east().above());
        check("four parts, facing the player", parts.stream().allMatch(pos -> level.getBlockState(pos).is(OeContent.SHELF) && level.getBlockState(pos).getValue(ShelfBlock.FACING) == Direction.SOUTH)
            && IntStream.range(0, 4).allMatch(i -> level.getBlockState(parts.get(i)).getValue(ShelfBlock.PART) == i));
        ShelfBlockEntity shelf = (ShelfBlockEntity) level.getBlockEntity(base);
        List<String> pieces = List.copyOf(Catalog.SHELF.keySet());
        for (String piece : pieces) {
            level.getBlockState(parts.get(3)).useItemOn(hold(player, piece), level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(parts.get(3)), Direction.SOUTH, parts.get(3), false));
        }
        check("all eight stand on it", shelf.pieces().size() == 8 && player.getMainHandItem().isEmpty());
        check("and light it", parts.stream().allMatch(pos -> level.getBlockState(pos).getValue(ShelfBlock.LIT)));
        same("they count", 8, Ledgers.of(server).pieces(server, player.getUUID()));
        give(player, 9, "teddy_bear", 1);
        player.teleportTo(RADIO.getX() + .5, RADIO.getY(), RADIO.getZ() + 3.5);
        same("traders pay 8% more", 1.08, trader(open(player), PEDDLER).offers().getFirst().share());
        Vec3 foot = Catalog.SHELF.get("star_stone").foot();
        Vec3 hit = Vec3.atLowerCornerOf(base).add(foot.x, foot.y + .2, .5);
        BlockPos clicked = BlockPos.containing(hit);
        thief.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        level.getBlockState(clicked).useWithoutItem(level, thief, new BlockHitResult(hit, Direction.SOUTH, clicked, false));
        same("others take nothing", 8, shelf.pieces().size());
        for (BlockPos part : parts) {
            BlockState state = level.getBlockState(part);
            check("only the owner can break part " + parts.indexOf(part), state.getDestroyProgress(thief, level, part) == 0 && state.getDestroyProgress(player, level, part) > 0);
        }
        level.explode(null, base.getX() + 1, base.getY() + 1, base.getZ() + 1.5, 6, Level.ExplosionInteraction.TNT);
        check("explosions leave it alone", parts.stream().allMatch(pos -> level.getBlockState(pos).is(OeContent.SHELF)) && shelf.pieces().size() == 8);
        floor();
        level.getBlockState(clicked).useWithoutItem(level, player, new BlockHitResult(hit, Direction.SOUTH, clicked, false));
        check("the owner takes the piece that was clicked", has(player, item("star_stone")) == 1 && !shelf.pieces().containsKey("star_stone") && Ledgers.of(server).pieces(server, player.getUUID()) == 7);
        check("the light goes out", parts.stream().noneMatch(pos -> level.getBlockState(pos).getValue(ShelfBlock.LIT)));
        BlockEntity copy = BlockEntity.loadStatic(base, level.getBlockState(base), shelf.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check("it is saved", copy instanceof ShelfBlockEntity saved && saved.pieces().size() == 7);
        DROPPED.clear();
        player.gameMode.destroyBlock(parts.get(3));
        check("all of it falls", parts.stream().allMatch(pos -> level.getBlockState(pos).isAir()));
        List<ItemStack> dropped = List.copyOf(DROPPED);
        same("one shelf and seven pieces drop", List.of(1L, 7L), List.of(dropped.stream().filter(stack -> stack.is(item("shelf"))).count(), dropped.stream().filter(stack -> !stack.is(item("shelf"))).count()));
        check("the radio is in the recipe book", player.getRecipeBook().contains(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.itmecasey.oe.Ids.id("radio"))));
        Ledgers.of(server).shelf(net.minecraft.core.GlobalPos.of(level.dimension(), base), player.getUUID(), List.of("star_stone"));
        same("a shelf that a command took away does not count", 0, Ledgers.of(server).pieces(server, player.getUUID()));
        same("they do not count any more", 0, Ledgers.of(server).pieces(server, player.getUUID()));
        player.getInventory().clearContent();
    }

    private static void saving() {
        ServerPlayer player = server.getPlayerList().getPlayerByName("Buyer");
        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        Ledgers ledgers = Ledgers.of(server);
        Ledgers read = Ledgers.TYPE.codec().parse(ops, Ledgers.TYPE.codec().encodeStart(ops, ledgers).getOrThrow()).getOrThrow();
        same("standing is saved", ledgers.account(player.getUUID(), PEDDLER).standing(), read.account(player.getUUID(), PEDDLER).standing());
        check("so is the stock", read.account(player.getUUID(), PEDDLER).left("apple", 3) == 0 && read.account(player.getUUID(), PEDDLER).part("oe:matches", 0, .05) < 1);
        Orders orders = Orders.of(server);
        orders.add(player.getUUID(), "Buyer", net.minecraft.core.GlobalPos.of(level.dimension(), RADIO), Long.MAX_VALUE, List.of(new ItemStack(Items.APPLE, 7), new ItemStack(Items.BREAD)));
        String written = Orders.TYPE.codec().encodeStart(ops, orders).getOrThrow().toString();
        Orders again = Orders.TYPE.codec().parse(ops, com.google.gson.JsonParser.parseString(written)).getOrThrow();
        same("orders are saved", 7, again.of(player.getUUID()).getFirst().items().getFirst().getCount());
        again = Orders.TYPE.codec().parse(ops, com.google.gson.JsonParser.parseString(written.replace("minecraft:apple", "gone:thing"))).getOrThrow();
        same("things of a mod that is gone are left out alone", 1, again.of(player.getUUID()).getFirst().items().size());
    }

    private static int found(ResourceKey<LootTable> table, LootParams params, int times) {
        int found = 0;
        for (int i = 0; i < times; i++) {
            for (ItemStack stack : server.reloadableRegistries().getLootTable(table).getRandomItems(params)) {
                found += BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(ModInfo.ID) ? 1 : 0;
            }
        }
        return found;
    }

    private static ResourceKey<LootTable> vanilla(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(path));
    }

    private static void loot() {
        ServerPlayer player = server.getPlayerList().getPlayerByName("Buyer");
        LootParams chest = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, player.position()).create(LootContextParamSets.CHEST);
        for (String name : Catalog.CHESTS) {
            int found = found(vanilla("chests/" + name), chest, 60);
            check("loot in " + name + " (" + found + " in 60)", found > 20 && found < 260);
        }
        var loot = OeConfig.worldLoot;
        OeConfig.worldLoot = () -> false;
        same("none when it is off", 0, found(vanilla("chests/simple_dungeon"), chest, 100));
        OeConfig.worldLoot = loot;
        for (EntityType<?> type : List.of(EntityTypes.PILLAGER, EntityTypes.VINDICATOR, EntityTypes.EVOKER, EntityTypes.ZOMBIE)) {
            var mob = type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            LootParams killed = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, mob).withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player)).withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player).create(LootContextParamSets.ENTITY);
            int found = found(type.getDefaultLootTable().orElseThrow(), killed, 200);
            check(BuiltInRegistries.ENTITY_TYPE.getKey(type) + " drops " + found + " in 200", type == EntityTypes.ZOMBIE ? found == 0 : found > 30 && found < 100);
        }
    }

    private static double worth(ItemStack stack) {
        int coins = OeContent.MONEY.indexOf(stack.getItem());
        return coins >= 0 ? Math.pow(10, coins) * stack.getCount() : Appraisal.value(MarketLoader.get(server), stack, server.registryAccess()) * stack.getCount();
    }

    private static FindBlockEntity put(String kind, String place, BlockPos pos) {
        level.removeBlock(pos, false);
        check(kind + " is put down", Searches.putContainer(level, kind, place, pos, Direction.SOUTH, false) && level.getBlockState(pos).is(OeContent.FINDS.get(kind))
            && level.getBlockState(pos).getValue(FindBlock.FACING) == Direction.SOUTH && !level.getBlockState(pos).getValue(FindBlock.OPEN));
        return (FindBlockEntity) level.getBlockEntity(pos);
    }

    /** One tick for everybody who has something open. */
    private static void tick(ServerPlayer... players) {
        time(1);
        for (ServerPlayer player : players) {
            player.containerMenu.broadcastChanges();
        }
    }

    private static void gearPanel(ServerPlayer player, BlockPos pos) throws ReflectiveOperationException {
        GearPanel.wanted = true;
        level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
        check("with the inventory there a search keeps its own window", player.containerMenu instanceof SearchMenu);
        player.closeContainer();
        var lock = Class.forName("com.itmecasey.oa.OaConfig").getField("lockInventory");
        Object was = lock.get(null);
        lock.set(null, (java.util.function.Supplier<Boolean>) () -> true);
        level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
        check("with the inventory locked a search is beside the gear", player.containerMenu.getClass().getName().equals("com.itmecasey.oa.bench.GearMenu"));
        player.closeContainer();
        lock.set(null, was);
    }

    private static void finds() throws ReflectiveOperationException {
        ServerPlayer player = server.getPlayerList().getPlayerByName("Buyer");
        // what is searched is looked at through this mod's own window, then once through Armory's
        GearPanel.wanted = false;
        ServerPlayer other = server.getPlayerList().getPlayerByName("Other");
        player.getInventory().clearContent();
        other.getInventory().clearContent();
        same("20 kinds, 12 of them blocks", List.of(20, 12), List.of(Catalog.FINDS.size(), OeContent.FINDS.size()));
        BlockPos pos = new BlockPos(8, 100, 20);
        for (String kind : OeContent.FINDS.keySet()) {
            put(kind, "house", pos);
        }
        for (Map.Entry<String, Catalog.Find> kind : Catalog.FINDS.entrySet()) {
            int empty = 0;
            int most = 0;
            double sum = 0;
            for (int i = 0; i < 300; i++) {
                List<ItemStack> all = Finds.draw(level, kind.getKey(), "house", pos, player);
                empty += all.isEmpty() ? 1 : 0;
                most = Math.max(most, all.size());
                sum += all.stream().mapToDouble(SelfTest::worth).sum();
            }
            check("a " + kind.getKey() + " is worth " + Math.round(sum / 300) + ", " + empty + " of 300 empty, at most " + most + " things", sum > 0 && empty < 200 && most <= kind.getValue().slots());
        }
        for (String place : Catalog.PLACES) {
            check("something lies in " + place, IntStream.range(0, 50).noneMatch(i -> Finds.loose(level, place, Vec3.atCenterOf(pos)).isEmpty()) && !Finds.draw(level, "safe", place, pos, null).isEmpty());
        }
        check("more than one coin at once", IntStream.range(0, 50).anyMatch(i -> Finds.draw(level, "cash_register", "", pos, null).stream().anyMatch(stack -> stack.is(item("coin")) && stack.getCount() >= 8)));

        player.teleportTo(pos.getX() + .5, pos.getY(), pos.getZ() + 2.5);
        other.teleportTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 2.5);
        FindBlockEntity find = put("supply_crate", "bunker", pos);
        Cache cache = find.cache();
        check("nothing is drawn before it is opened", !cache.filled() && cache.total() == 0);
        use(player, pos);
        SearchMenu menu = (SearchMenu) player.containerMenu;
        int total = cache.total();
        check("all is hidden first", total >= 2 && cache.found() == 0 && menu.total() == total && cache.items().isEmpty() && menu.getItems().stream().allMatch(ItemStack::isEmpty));
        check("it stands open", level.getBlockState(pos).getValue(FindBlock.OPEN));
        int ticks = 0;
        while (cache.found() == 0 && ticks < 60) {
            tick(player);
            ticks++;
        }
        check("the first comes to light after " + ticks + " ticks", ticks >= 11 && ticks <= 48 && !menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty());
        BlockEntity copy = BlockEntity.loadStatic(pos, level.getBlockState(pos), find.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check("it is saved", copy instanceof FindBlockEntity saved && saved.cache().found() == 1 && saved.cache().total() == total && saved.cache().place().equals("bunker")
            && ItemStack.matches(saved.cache().items().getItem(0), cache.items().getItem(0)));
        player.containerMenu.setCarried(new ItemStack(Items.DIRT));
        player.containerMenu.clicked(5, 0, ContainerInput.PICKUP, player);
        check("nothing goes in", cache.items().getItem(5).isEmpty() && player.containerMenu.getCarried().is(Items.DIRT));
        player.containerMenu.setCarried(ItemStack.EMPTY);
        ItemStack first = cache.items().getItem(0).copy();
        player.containerMenu.quickMoveStack(player, 0);
        check("what was found is taken", cache.items().getItem(0).isEmpty() && has(player, first.getItem()) == first.getCount());
        tick(player);
        player.closeContainer();
        time(500);
        use(other, pos);
        check("nobody finds anything while it is shut, and the next one goes on", cache.found() == 1 && cache.total() == total && level.getBlockState(pos).getValue(FindBlock.OPEN));
        player.containerMenu.broadcastChanges();
        use(player, pos);
        int alone = ticks(cache.total(), cache, player, other);
        check("two find the rest in " + alone + " ticks, and both see it", alone >= 12 * (total - 1) - 1 && cache.found() == total
            && player.containerMenu.getSlot(total - 1).getItem() == other.containerMenu.getSlot(total - 1).getItem() && !player.containerMenu.getSlot(total - 1).getItem().isEmpty());
        player.closeContainer();
        other.closeContainer();
        use(player, pos);
        same("nothing new without a refill", total, cache.total());
        check("no other mod sees a container", !((Object) find instanceof net.minecraft.world.Container) && level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos, null) == null);
        check("it cannot be broken", level.getBlockState(pos).getDestroyProgress(player, level, pos) == 0);
        level.explode(null, pos.getX() + .5, pos.getY() + 2, pos.getZ() + .5, 6, Level.ExplosionInteraction.TNT);
        check("explosions do nothing", level.getBlockEntity(pos) == find);
        if (BarelyCoreMods.isLoaded("oa")) {
            player.closeContainer();
            gearPanel(player, pos);
            GearPanel.wanted = false;
            use(player, pos);
        }
        player.teleportTo(pos.getX() + 20, pos.getY(), pos.getZ());
        check("not from afar", !player.containerMenu.stillValid(player));
        player.closeContainer();
        player.teleportTo(pos.getX() + .5, pos.getY(), pos.getZ() + 2.5);

        find.set("office", 1);
        check("a map maker's change empties and shuts it", !cache.filled() && cache.place().equals("office") && !level.getBlockState(pos).getValue(FindBlock.OPEN));
        use(player, pos);
        level.getBlockState(pos).tick(level, pos, level.getRandom());
        check("no refill before the time", cache.filled() && pending(pos));
        time(1200);
        level.getBlockState(pos).tick(level, pos, level.getRandom());
        check("nor while somebody searches", cache.filled());
        find.set("office", 1);
        check("a change ends the search", !player.containerMenu.stillValid(player));
        use(player, pos);
        time(600);
        level.getBlockState(pos).tick(level, pos, level.getRandom());
        check("a tick from before the change does not end the refills", cache.filled() && pending(pos));
        player.closeContainer();
        // a world this young would count a saved time below zero, which no real one can
        time(200_000);
        find.set("office", 1);
        check("a change takes the tick away", !pending(pos));
        use(player, pos);
        ticks(1, cache, player);
        player.closeContainer();
        boolean before = cache.found() > 0;
        time(-100_000);
        use(player, pos);
        check("a time from an older world is due", before && cache.filled() && cache.found() == 0 && pending(pos));
        time(600);
        time(600);
        player.closeContainer();
        use(player, pos);
        check("due when it is opened again, it is new without the tick", cache.filled() && cache.found() == 0 && player.containerMenu.stillValid(player));
        time(1200);
        player.closeContainer();
        level.getBlockState(pos).tick(level, pos, level.getRandom());
        check("then it is new again", !cache.filled() && cache.items().isEmpty() && !level.getBlockState(pos).getValue(FindBlock.OPEN) && find.refillMinutes() == 1);

        SetupMenu setup = SetupMenu.of(1, find);
        check("a player cannot change it", !setup.clickMenuButton(player, 1) && !setup.clickMenuButton(player, SetupMenu.MINUTES + 5) && cache.place().equals("office"));
        server.getPlayerList().op(new net.minecraft.server.players.NameAndId(player.getGameProfile()));
        check("nor an operator who is not in creative mode", !setup.clickMenuButton(player, 1));
        player.setGameMode(GameType.CREATIVE);
        check("a map maker can", setup.clickMenuButton(player, Catalog.PLACES.indexOf("bank") + 1) && setup.clickMenuButton(player, SetupMenu.MINUTES + 5) && cache.place().equals("bank") && find.refillMinutes() == 5
            && !setup.clickMenuButton(player, -1) && !setup.clickMenuButton(player, Catalog.PLACES.size() + 1) && !setup.clickMenuButton(player, SetupMenu.MINUTES + FindBlockEntity.MOST_MINUTES + 1));
        check("and gets none", setup.clickMenuButton(player, 0) && cache.place().isEmpty());
        player.setGameMode(GameType.SURVIVAL);
        server.getPlayerList().deop(new net.minecraft.server.players.NameAndId(player.getGameProfile()));
        use(player, pos);
        for (int i = 0; i < 40; i++) {
            tick(player);
        }
        player.getInventory().setItem(0, new ItemStack(Items.DIRT));
        player.containerMenu.clicked(0, 0, ContainerInput.SWAP, player);
        check("nothing goes in with a number key", cache.items().countItem(Items.DIRT) == 0);
        player.setHealth(0);
        check("the dead do not search", !player.containerMenu.stillValid(player));
        player.setHealth(20);
        player.closeContainer();
        check("nobody is left searching", !cache.searched());
        find.set("bank", 0);
        var time = OeConfig.searchTime;
        OeConfig.searchTime = () -> 0.0;
        use(player, pos);
        tick(player);
        check("all at once when it is set so", cache.found() == cache.total());
        OeConfig.searchTime = time;
        player.closeContainer();
        for (int x = -3; x <= 3; x++) {
            level.setBlockAndUpdate(pos.offset(x, -1, 2), Blocks.STONE.defaultBlockState());
        }
        check("not where a wall is", !Searches.putContainer(level, "safe", "house", pos.offset(0, -1, 2), Direction.NORTH, false));
        check("no unknown kinds", !Searches.putContainer(level, "nothing", "house", pos.above(3), Direction.NORTH, false));
        check("no furniture in the air", !Searches.putContainer(level, "fridge", "house", pos.above(3), Direction.NORTH, true));
        for (int x = 0; x < 2; x++) {
            furniture(pos.offset(-3 + 2 * x, 0, 10), Direction.NORTH);
        }
        check("things lie down", Searches.put(level, new ItemStack(item("golden_duck")), new Vec3(10.5, 100, 30.5)) && Searches.putLoose(level, "house", new Vec3(12.5, 100, 30.5)));
        if (BarelyCoreMods.isLoaded("ot")) {
            theater();
        }
    }

    private static boolean pending(BlockPos pos) {
        return level.getBlockTicks().hasScheduledTick(pos, level.getBlockState(pos).getBlock());
    }

    private static int ticks(int until, Cache cache, ServerPlayer... players) {
        int ticks = 0;
        while (cache.found() < until && ticks < 2000) {
            tick(players);
            ticks++;
        }
        return ticks;
    }

    /** Two wide and two high, its parts numbered as in Operator's Theater. */
    private static void furniture(BlockPos pos, Direction facing) {
        for (int part = 0; part < 4; part++) {
            level.setBlock(pos.relative(facing.getClockWise(), part % 2).above(part / 2), OeContent.SHELF.defaultBlockState().setValue(ShelfBlock.FACING, facing).setValue(ShelfBlock.PART, part),
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
        }
        check("furniture is marked", Searches.putContainer(level, "wardrobe", "house", pos, facing, true));
    }

    private static boolean click(ServerPlayer player, BlockPos pos) {
        player.closeContainer();
        player.teleportTo(pos.getX() + .5, pos.getY(), pos.getZ() - 1.5);
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        return player.containerMenu instanceof SearchMenu;
    }

    private static void later() {
        ServerPlayer player = join("Searcher");
        player.getInventory().clearContent();
        List<Cache> caches = new ArrayList<>();
        for (int x = 0; x < 2; x++) {
            BlockPos pos = new BlockPos(5 + 2 * x, 100, 30);
            List<SearchedEntity> here = level.getEntitiesOfClass(SearchedEntity.class, new net.minecraft.world.phys.AABB(pos));
            check("one mark on the furniture", here.size() == 1);
            Cache cache = here.getFirst().cache();
            caches.add(cache);
            for (int part = 0; part < 4; part++) {
                int before = cache.filled() ? 1 : 0;
                check("part " + part + " opens it", click(player, pos.relative(Direction.EAST, part % 2).above(part / 2)) && cache.searched() && (before == 1 || part == 0));
                player.closeContainer();
            }
        }
        check("two beside each other are two", caches.getFirst() != caches.getLast());
        check("other blocks are left alone", !click(player, new BlockPos(8, 99, 22)));
        List<FindEntity> lying = level.getEntitiesOfClass(FindEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(8, 100, 30)).inflate(5));
        same("two things lie there", 2, lying.size());
        FindEntity duck = lying.stream().filter(find -> find.item().is(item("golden_duck"))).findFirst().orElseThrow();
        check("as large as they are", Math.abs(duck.getBbWidth() - .2411) < .001 && Math.abs(duck.getBbHeight() - .2491) < .001);
        check("bullets and arrows do not stop at them", !duck.isPickable() && !duck.canBeHitByProjectile());
        check("nothing hurts them", !duck.hurtServer(level, level.damageSources().genericKill(), 1000) && duck.isAlive() && duck.getY() == 100);
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
        }
        duck.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
        check("no room, so it stays", duck.isAlive());
        player.getInventory().setItem(3, ItemStack.EMPTY);
        duck.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
        check("taken", duck.isRemoved() && has(player, item("golden_duck")) == 1);
        level.removeBlock(new BlockPos(5, 100, 30), false);
        if (BarelyCoreMods.isLoaded("ot")) {
            check("the furniture of the raid is marked", level.getEntitiesOfClass(SearchedEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(2, 100, 40))).size() == 1);
            check("a thing lies in the raid", level.getEntitiesOfClass(FindEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(6, 100, 40))).size() == 1);
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                theaterFurniture(player, facing);
            }
        }
    }

    /** Hands over spots the way a raid does. */
    private static void theater() throws ReflectiveOperationException {
        check("the radio works beside Theater, which has no hideout yet", OeConfig.radioWorks());
        // it also says closed when Theater cannot be asked
        check("Theater says who is in a raid, and nobody is", !Zones.closed(server.getPlayerList().getPlayerByName("Buyer")));
        Class<?> spots = Class.forName("com.itmecasey.ot.raid.LootSpots");
        Class<?> container = Class.forName("com.itmecasey.ot.raid.LootSpots$Container");
        Class<?> loose = Class.forName("com.itmecasey.ot.raid.LootSpots$Loose");
        var makeContainer = container.getDeclaredConstructor(String.class, String.class, String.class, BlockPos.class, Direction.class, boolean.class);
        var makeLoose = loose.getDeclaredConstructor(String.class, String.class, Vec3.class);
        makeContainer.setAccessible(true);
        makeLoose.setAccessible(true);
        level.setBlockAndUpdate(new BlockPos(2, 100, 40), Blocks.BARREL.defaultBlockState());
        List<Object> containers = List.of(makeContainer.newInstance("fridge", "house", "a", new BlockPos(2, 100, 40), Direction.EAST, true), makeContainer.newInstance("safe", "bank", "a", new BlockPos(4, 100, 40), Direction.EAST, false));
        List<Object> things = List.of(makeLoose.newInstance("industrial", "a", new Vec3(6.5, 100, 40.5)));
        var place = Class.forName("com.itmecasey.ot.raid.RaidLoot").getDeclaredMethod("place", ServerLevel.class, UUID.class, Identifier.class, List.class, List.class);
        place.setAccessible(true);
        place.invoke(null, level, UUID.randomUUID(), Ids.id("map"), containers, things);
        BlockState safe = level.getBlockState(new BlockPos(4, 100, 40));
        check("Theater's safe stands there", safe.is(OeContent.FINDS.get("safe")) && safe.getValue(FindBlock.FACING) == Direction.EAST && level.getBlockEntity(new BlockPos(4, 100, 40)) instanceof FindBlockEntity find && find.cache().place().equals("bank"));
        int maps = 0;
        for (var file : server.getResourceManager().listResources("raid_loot", id -> id.getPath().endsWith(".json")).entrySet()) {
            try (var reader = file.getValue().openAsReader()) {
                var map = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                boolean known = true;
                for (var spot : map.getAsJsonArray("containers")) {
                    var one = spot.getAsJsonObject();
                    boolean own = !one.has("block") || !one.get("block").getAsBoolean();
                    known &= Catalog.FINDS.containsKey(one.get("kind").getAsString()) && Catalog.PLACES.contains(one.get("place").getAsString()) && own == OeContent.FINDS.containsKey(one.get("kind").getAsString());
                }
                for (var spot : map.getAsJsonArray("loose")) {
                    known &= Catalog.PLACES.contains(spot.getAsJsonObject().get("place").getAsString());
                }
                check("all kinds and places of " + file.getKey() + " are known", known);
                maps++;
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }
        check(maps + " maps", maps >= 6 && spots != null);
    }

    /** Every part of every large piece leads to its first one. */
    private static void theaterFurniture(ServerPlayer player, Direction facing) {
        int pieces = 0;
        for (net.minecraft.world.level.block.Block block : BuiltInRegistries.BLOCK) {
            if (!block.getClass().getSimpleName().equals("VehicleBlock")) {
                continue;
            }
            BlockPos base = new BlockPos(8, 100, 32);
            BlockPos.betweenClosed(base.offset(-10, 0, -10), base.offset(10, 6, 10)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS));
            BlockState state = block.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, facing);
            level.setBlockAndUpdate(base, state);
            block.setPlacedBy(level, base, state, player, ItemStack.EMPTY);
            Searches.putContainer(level, "trunk", "outdoors", base, facing, true);
            SearchedEntity mark = level.getEntitiesOfClass(SearchedEntity.class, new net.minecraft.world.phys.AABB(base)).getFirst();
            int parts = 0;
            int right = 0;
            for (BlockPos pos : BlockPos.betweenClosed(base.offset(-10, 0, -10), base.offset(10, 6, 10))) {
                if (level.getBlockState(pos).is(block)) {
                    parts++;
                    right += click(player, pos.immutable()) && mark.cache().searched() ? 1 : 0;
                }
            }
            player.closeContainer();
            check(BuiltInRegistries.BLOCK.getKey(block) + " to the " + facing + ": " + right + " of " + parts + " parts", parts > 0 && right == parts);
            mark.discard();
            pieces++;
        }
        check(pieces + " large pieces", pieces > 3);
    }

    private static void armoryFinds() {
        Map<String, Integer> kinds = new HashMap<>();
        List<ItemStack> guns = new ArrayList<>();
        for (String kind : Catalog.FINDS.keySet()) {
            for (int i = 0; i < 200; i++) {
                for (ItemStack stack : Finds.draw(level, kind, "barracks", RADIO, null)) {
                    if (BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("oa")) {
                        kinds.merge(kind, 1, Integer::sum);
                        if (stack.has(BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(Identifier.parse("oa:parts"))) && kind.equals("weapon_crate")) {
                            guns.add(stack);
                        }
                    }
                }
            }
        }
        check("gear by kind: " + kinds, kinds.getOrDefault("weapon_crate", 0) > 300 && kinds.getOrDefault("ammo_box", 0) > 300 && kinds.getOrDefault("supply_crate", 0) > 100 && !kinds.containsKey("medical_case") && !kinds.containsKey("fridge"));
        long whole = guns.stream().filter(gun -> worth(gun) > 100).count();
        check(guns.size() + " guns in 200 weapon crates, " + whole + " with their parts", guns.size() > 10 && guns.size() < 70 && whole == guns.size());
    }

    /** Only when Operator's Armory runs beside this mod. */
    private static void armory() {
        Market market = MarketLoader.get(server);
        Market.Trader seller = market.trader(QUARTERMASTER);
        check("the quartermaster sells " + seller.goods().size() + " things", seller.goods().size() > 120);
        check("everybody but the collector sells", market.traders().stream().allMatch(trader -> trader.id().equals(COLLECTOR) == trader.goods().stream().allMatch(good -> isPlain(good.item()))));
        double best = market.rules().shelf().getLast().pays() + 1;
        for (Market.Trader trader : market.traders()) {
            for (Market.Good good : trader.goods()) {
                double value = Appraisal.value(market, good.item(), server.registryAccess());
                double back = market.traders().stream().mapToDouble(one -> one.pays().getOrDefault("gear", 0.0)).max().orElse(0) * best * value;
                if (back >= good.price() || value != good.price() && !isPlain(good.item())) {
                    check(good.id() + " costs " + good.price() + ", is worth " + value + " and brings " + back, false);
                }
            }
        }
        ItemStack rifle = seller.goods().stream().filter(good -> good.id().equals("iw4_irons_gun")).findFirst().orElseThrow().item();
        double price = Appraisal.value(market, rifle, server.registryAccess());
        check("a plain rifle costs " + price, price > 1300 && price < 2000);
        ItemStack box = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("oa:box_9_fmj")));
        double full = Appraisal.value(market, box, server.registryAccess());
        Item round = BuiltInRegistries.ITEM.getValue(Identifier.parse("oa:round_9_fmj"));
        check("a full box is worth its price", full == 80);
        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var half = net.minecraft.core.component.DataComponentPatch.CODEC.parse(ops, com.google.gson.JsonParser.parseString("{\"oa:rounds\":[{\"round\":\"oa:round_9_fmj\",\"count\":64}]}")).getOrThrow();
        box.applyComponents(half);
        same("a half full one half of it", 40.0, Appraisal.value(market, box, server.registryAccess()));
        box.applyComponents(net.minecraft.core.component.DataComponentPatch.CODEC.parse(ops, com.google.gson.JsonParser.parseString("{\"!oa:rounds\":{}}")).getOrThrow());
        same("an empty one nothing", 0.0, Appraisal.value(market, box, server.registryAccess()));
        ItemStack worn = rifle.copy();
        worn.applyComponents(net.minecraft.core.component.DataComponentPatch.CODEC.parse(ops, com.google.gson.JsonParser.parseString("{\"oa:state\":{\"wear\":0.5}}")).getOrThrow());
        check("a half worn rifle half", Math.abs(Appraisal.value(market, worn, server.registryAccess()) - price / 2) < 1);
        ItemStack loaded = rifle.copy();
        loaded.applyComponents(net.minecraft.core.component.DataComponentPatch.CODEC.parse(ops, com.google.gson.JsonParser.parseString("{\"oa:state\":{\"wear\":0.5,\"chamber\":\"oa:round_9_fmj\",\"rounds\":[{\"round\":\"oa:round_9_fmj\",\"count\":31}]}}")).getOrThrow());
        same("the rounds in a gun as in a box", 32 * 80.0 / 128, Appraisal.value(market, loaded, server.registryAccess()) - Appraisal.value(market, worn, server.registryAccess()));
        ItemStack magazine = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("oa:iw4_magazine")));
        double empty = Appraisal.value(market, magazine, server.registryAccess());
        magazine.applyComponents(half);
        same("and in a magazine", 40.0, Appraisal.value(market, magazine, server.registryAccess()) - empty);
        ItemStack rig = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("oa:light_rig")));
        same("an empty rig its price", 300.0, Appraisal.value(market, rig, server.registryAccess()));
        rig.applyComponents(net.minecraft.core.component.DataComponentPatch.CODEC.parse(ops, com.google.gson.JsonParser.parseString("{\"minecraft:container\":[{\"slot\":0,\"item\":{\"id\":\"minecraft:apple\"}}]}")).getOrThrow());
        same("a rig with something in it is not bought", 0.0, Appraisal.value(market, rig, server.registryAccess()));
        same("a secure pouch never", 0.0, Appraisal.value(market, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("oa:secure_pouch"))), server.registryAccess()));
        check("rounds exist", round != Items.AIR);
        ServerPlayer player = server.getPlayerList().getPlayerByName("Other");
        Ledgers.of(server).account(player.getUUID(), QUARTERMASTER).earn(20000);
        give(player, 0, "bundle", 5);
        TradePayload shown = open(player);
        shown = deal(player, QUARTERMASTER, Map.of(), Map.of("iw4_irons_gun", 1, "box_556_fmj", 4));
        same("a rifle and four boxes", 5000L - Math.round(price) - 4 * 140, money(player));
        time(6100);
        Orders.of(server).deliver(server);
        CrateBlockEntity crate = crateOf(player);
        check("are in the crate as they were sold", crate != null && ItemStack.isSameItemSameComponents(crate.items().getItem(0).is(rifle.getItem()) ? crate.items().getItem(0) : crate.items().getItem(4), rifle));
    }
}
