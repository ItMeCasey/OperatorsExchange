package com.itmecasey.oe.compat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.Ids;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.RaidRules;
import com.itmecasey.oe.deal.Kits;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import com.itmecasey.oe.trade.Money;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload; // core-bypass: the payload type BarelyCorePayloads takes
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

/** What the recipe viewers show: trading, selling and what can be found. Only the server knows it, so it is made there and sent. */
// core-bypass: the payload type BarelyCorePayloads takes
public record Pages(List<Page> pages) implements CustomPacketPayload {
    public record Page(Identifier id, Kind kind, List<List<ItemStack>> inputs, List<ItemStack> outputs, List<Component> lines) {
        static final StreamCodec<RegistryFriendlyByteBuf, Page> CODEC = StreamCodec.composite(Identifier.STREAM_CODEC, Page::id,
            ByteBufCodecs.idMapper(i -> Kind.values()[Math.floorMod(i, Kind.values().length)], Kind::ordinal), Page::kind,
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()), Page::inputs, ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()), Page::outputs,
            ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), Page::lines, Page::new);
    }

    public static final Type<Pages> TYPE = new Type<>(Ids.id("pages"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Pages> CODEC = StreamCodec.composite(Page.CODEC.apply(ByteBufCodecs.list()), Pages::pages, Pages::new);

    /** On the client, what the server last sent. */
    public static volatile List<Page> known = List.of();

    private static final java.util.Map<String, Runnable> TOLD = new java.util.concurrent.ConcurrentHashMap<>();

    /** The viewers build their lists before the pages arrive, and scripts change them later: each plugin says here how to catch up. */
    public static void onChange(String viewer, Runnable listener) {
        TOLD.put(viewer, listener);
    }

    public static void receive(List<Page> pages) {
        known = pages;
        TOLD.forEach((viewer, listener) -> {
            try {
                listener.run();
            } catch (RuntimeException | LinkageError e) {
                com.mojang.logging.LogUtils.getLogger().warn("{} could not show the new pages: {}", viewer, e.toString());
            }
        });
    }

    public static List<Page> of(Kind kind) {
        return known.stream().filter(page -> page.kind == kind).toList();
    }

    @Override
    public Type<Pages> type() {
        return TYPE;
    }

    public static Pages build(MinecraftServer server) {
        List<Page> out = new ArrayList<>();
        Market market = MarketLoader.get(server);
        trade(market, out);
        sell(market, out);
        finds(server, market, out);
        if (!RaidRules.in(server)) {
            found(server, "chests", Component.translatable("recipe.oe.chests"), Catalog.CHESTS.stream().map(chest -> "extra/" + chest).toList(), out);
            found(server, "illagers", Component.translatable("recipe.oe.illagers"), List.of("drops/illager"), out);
        }
        return new Pages(out);
    }

    private static void trade(Market market, List<Page> out) {
        for (Market.Trader trader : market.traders()) {
            Component name = trader(trader.id());
            for (Market.Good good : trader.goods()) {
                long price = Math.clamp(Math.round(good.price() * OeConfig.priceFactor.get()), 1, 1_000_000_000);
                out.add(new Page(page("buy", trader.id(), good.id()), Kind.TRADE, money(price).stream().map(List::of).toList(), List.of(good.item()),
                    List.of(Component.translatable("recipe.oe.trader", name, good.level()), Component.translatable("gui.oe.price", number(price)))));
            }
            for (Market.Swap swap : trader.swaps()) {
                out.add(new Page(page("swap", trader.id(), swap.id()), Kind.TRADE, swap.give().entrySet().stream().map(e -> List.of(new ItemStack(e.getKey(), e.getValue()))).toList(),
                    List.of(swap.item()), List.of(Component.translatable("recipe.oe.trader", name, swap.level()), Component.translatable("gui.oe.swap"))));
            }
        }
    }

    private static void sell(Market market, List<Page> out) {
        market.values().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> BuiltInRegistries.ITEM.getOptional(entry.getKey()).ifPresent(item -> {
            Market.Value value = entry.getValue();
            List<Component> lines = new ArrayList<>();
            double best = 0;
            for (Market.Trader trader : market.traders()) {
                double share = trader.pays().getOrDefault(value.kind(), 0.0);
                if (share > 0) {
                    long pays = Math.round(value.value() * share * OeConfig.priceFactor.get());
                    best = Math.max(best, pays);
                    lines.add(Component.translatable("recipe.oe.pays", trader(trader.id()), number(pays)));
                }
            }
            if (best >= 1) {
                out.add(new Page(Ids.id("sell/" + entry.getKey().getNamespace() + "/" + entry.getKey().getPath()), Kind.SELL, List.of(List.of(new ItemStack(item))), money(Math.round(best)), lines));
            }
        }));
    }

    private static void finds(MinecraftServer server, Market market, List<Page> out) {
        boolean armory = BarelyCoreMods.isLoaded("oa");
        Catalog.FINDS.keySet().forEach(kind -> found(server, "find/" + kind, Component.translatable("find.oe." + kind), List.of("container/" + kind, "container/armory/" + kind), out));
        Catalog.PLACES.forEach(place -> found(server, "place/" + place, Component.translatable("place.oe." + place), List.of("places/" + place), out));
        if (OeConfig.kitHours.get() > 0) {
            for (Market.Trader trader : market.traders()) {
                String id = trader.id().getPath();
                String folder = armory && Kits.offered(server, trader.id()) && server.getResourceManager().getResource(Ids.id("loot_table/kit/armory/" + id + ".json")).isPresent() ? "kit/armory/" : "kit/";
                found(server, "kit/" + trader.id().getNamespace() + "/" + id, Component.translatable("recipe.oe.kit", trader(trader.id())), List.of(folder + id), out);
            }
        }
    }

    private static void found(MinecraftServer server, String id, Component title, List<String> tables, List<Page> out) {
        List<ItemStack> items = new ArrayList<>();
        tables.forEach(table -> table(server, Ids.id(table), items, 0));
        if (id.startsWith("kit/") && RaidRules.in(server)) {
            items.removeIf(RaidRules::vanilla);
        }
        for (int from = 0; from < items.size(); from += Kind.FINDS.outputs) {
            out.add(new Page(Ids.id(id + "/" + from / Kind.FINDS.outputs), Kind.FINDS, List.of(), items.subList(from, Math.min(items.size(), from + Kind.FINDS.outputs)).stream().toList(),
                List.of(title)));
        }
    }

    /** Read from the files, so that a data pack that changes a table changes the page. A table that is not there adds nothing. */
    private static void table(MinecraftServer server, Identifier table, List<ItemStack> out, int depth) {
        var file = server.getResourceManager().getResource(table.withPath(path -> "loot_table/" + path + ".json"));
        if (file.isEmpty() || depth > 4) {
            return;
        }
        try (Reader reader = file.get().openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            if (json.has("pools")) {
                json.getAsJsonArray("pools").forEach(pool -> entries(server, pool.getAsJsonObject().getAsJsonArray("entries"), out, depth));
            }
        } catch (IOException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().warn("{} cannot be shown in recipe viewers: {}", table, e.toString());
        }
    }

    private static void entries(MinecraftServer server, JsonArray entries, List<ItemStack> out, int depth) {
        if (entries == null) {
            return;
        }
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.has("children")) {
                entries(server, entry.getAsJsonArray("children"), out, depth);
            } else if (entry.has("name")) {
                BuiltInRegistries.ITEM.getOptional(Identifier.parse(entry.get("name").getAsString())).ifPresent(item -> {
                    ItemStack stack = new ItemStack(item);
                    components(server, entry.get("modifier"), stack);
                    if (out.stream().noneMatch(one -> ItemStack.isSameItem(one, stack) && (one.getComponentsPatch().isEmpty() || stack.getComponentsPatch().isEmpty()))) {
                        out.add(stack);
                    }
                });
            } else if (entry.has("value") && entry.get("value").isJsonPrimitive()) {
                table(server, Identifier.parse(entry.get("value").getAsString()), out, depth + 1);
            }
        }
    }

    /** A gun is shown with its parts. */
    private static void components(MinecraftServer server, JsonElement modifier, ItemStack stack) {
        if (modifier != null && modifier.isJsonObject() && modifier.getAsJsonObject().has("components")) {
            DataComponentPatch.CODEC.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), modifier.getAsJsonObject().get("components")).result().ifPresent(stack::applyComponents);
        }
    }

    /** The scrip that makes up this much, largest piece first. */
    private static List<ItemStack> money(long amount) {
        int[] change = Money.change(amount);
        List<ItemStack> out = new ArrayList<>();
        for (int kind = Money.KINDS - 1; kind >= 0; kind--) {
            if (change[kind] > 0) {
                out.add(new ItemStack(OeContent.MONEY.get(kind), Math.min(change[kind], OeContent.MONEY.get(kind).getDefaultMaxStackSize())));
            }
        }
        return out;
    }

    private static Component trader(Identifier id) {
        return Component.translatable("trader." + id.getNamespace() + "." + id.getPath());
    }

    private static Component number(long amount) {
        return Component.literal(String.format(Locale.US, "%,d", amount));
    }

    private static Identifier page(String what, Identifier trader, String id) {
        return Ids.id(what + "/" + trader.getNamespace() + "/" + trader.getPath() + "/" + id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_"));
    }

}
