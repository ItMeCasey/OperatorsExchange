package com.itmecasey.oe.deal;

import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * For other mods: a player's trader tasks, in types of the game and of Java, so that a mod can ask without compiling against this one. Names, arguments
 * and keys here stay as they are. On the server thread.
 */
public final class ExchangeTasks {
    private ExchangeTasks() {
    }

    /**
     * In the traders' order, the open and the finished tasks of every trader who answers this player. Each is a map: {@code id} (String),
     * {@code trader} (String, such as oe:peddler), {@code trader_name} (Component), {@code title} and {@code text} (String), {@code rotation} (String: daily, weekly or empty), {@code state} (String:
     * open, ready to hand in at the radio, or done) and {@code goals}, a list of maps with {@code text} (Component), {@code have} and {@code need}
     * (Integer). A finished task has no goals.
     */
    public static List<Map<String, Object>> list(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        Market market = MarketLoader.get(server);
        Ledgers ledgers = Ledgers.of(server);
        TaskProgress progress = TaskProgress.of(server);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Market.Trader trader : market.traders()) {
            if (!Trading.answers(ledgers, market, player.getUUID(), trader)) {
                continue;
            }
            Component name = Component.translatable("trader." + trader.id().getNamespace() + "." + trader.id().getPath());
            for (TradePayload.Task task : Tasks.view(player, trader)) {
                List<Map<String, Object>> goals = task.goals().stream().map(goal -> Map.<String, Object>of("text", goal.label(), "have", goal.have(), "need", goal.need())).toList();
                out.add(one(trader, name, task.id(), task.title(), task.text(), task.ready() ? "ready" : "open", goals, task.rotation()));
            }
            // one that has come around again is listed as open only
            trader.tasks().stream().filter(task -> progress.done(player.getUUID(), task.id()) && out.stream().noneMatch(listed -> listed.get("id").equals(task.id())))
                .forEach(task -> out.add(one(trader, name, task.id(), task.title(), task.text(), "done", List.of(), task.rotation())));
        }
        return out;
    }

    private static Map<String, Object> one(Market.Trader trader, Component name, String id, String title, String text, String state, List<Map<String, Object>> goals, String rotation) {
        Map<String, Object> task = new LinkedHashMap<>();
        task.put("id", id);
        task.put("trader", trader.id().toString());
        task.put("trader_name", name);
        task.put("title", title);
        task.put("text", text);
        task.put("state", state);
        task.put("rotation", rotation);
        task.put("goals", goals);
        return task;
    }
}
