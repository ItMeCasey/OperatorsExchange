package com.itmecasey.oe.script;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.compat.Pages;
import com.itmecasey.oe.deal.Ledgers;
import com.itmecasey.oe.deal.Trading;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import com.itmecasey.oe.trade.Account;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The running server as scripts see it. */
public final class ScriptGame implements OeApi.Game {
    private static volatile boolean dirty;

    private final MinecraftServer server;

    private ScriptGame(MinecraftServer server) {
        this.server = server;
    }

    public static void start(MinecraftServer server) {
        OeApi.attach(new ScriptGame(server));
    }

    public static void stop() {
        OeApi.attach(null);
    }

    /** Recipe viewers get the new pages once, however many changes a script made. */
    public static void tick(MinecraftServer server) {
        if (dirty) {
            dirty = false;
            BarelyCorePayloads.sendToAll(server, Pages.build(server));
        }
    }

    @Override
    public void changed() {
        MarketLoader.invalidate();
        dirty = true;
    }

    private Market.Trader trader(String id) {
        Identifier name = Identifier.tryParse(id);
        return name == null ? null : MarketLoader.get(server).trader(name);
    }

    private ServerPlayer player(String name) {
        return server.getPlayerList().getPlayerByName(name);
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    @Override
    public List<String> traders() {
        return MarketLoader.get(server).traders().stream().map(trader -> trader.id().toString()).toList();
    }

    @Override
    public List<Map<String, Object>> goods(String trader) {
        Market.Trader found = trader(trader);
        return found == null ? List.of() : found.goods().stream().map(good -> Map.<String, Object>of("id", good.id(), "item", id(good.item()), "count", good.item().getCount(),
            "price", good.price(), "level", good.level(), "stock", good.stock())).toList();
    }

    @Override
    public List<Map<String, Object>> swaps(String trader) {
        Market.Trader found = trader(trader);
        if (found == null) {
            return List.of();
        }
        return found.swaps().stream().map(swap -> {
            Map<String, Integer> give = new LinkedHashMap<>();
            swap.give().forEach((item, count) -> give.put(BuiltInRegistries.ITEM.getKey(item).toString(), count));
            return Map.<String, Object>of("id", swap.id(), "give", give, "item", id(swap.item()), "count", swap.item().getCount(), "level", swap.level(), "stock", swap.stock());
        }).toList();
    }

    @Override
    public Map<String, Object> value(String item) {
        Identifier name = Identifier.tryParse(item);
        Market.Value value = name == null ? null : MarketLoader.get(server).values().get(name);
        return value == null ? null : Map.of("kind", value.kind(), "value", value.value(), "rarity", value.rarity());
    }

    @Override
    public Map<String, Object> account(String player, String trader) {
        ServerPlayer found = player(player);
        Market.Trader of = trader(trader);
        if (found == null || of == null) {
            return null;
        }
        Account account = Ledgers.of(server).account(found.getUUID(), of.id());
        return Map.of("level", account.level(OeConfig.levels(MarketLoader.get(server).rules().levels())), "standing", account.standing());
    }

    @Override
    public long money(String player) {
        ServerPlayer found = player(player);
        return found == null ? 0 : Trading.money(found);
    }

    @Override
    public boolean radioWorks() {
        return OeConfig.radioWorks();
    }
}
