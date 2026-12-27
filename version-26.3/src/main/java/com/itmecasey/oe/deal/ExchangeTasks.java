package com.itmecasey.oe.deal;

import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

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
                if (!task.accepted()) {
                    continue;
                }
                List<Map<String, Object>> goals = task.goals().stream().map(goal -> Map.<String, Object>of("text", goal.label(), "have", goal.have(), "need", goal.need())).toList();
                out.add(one(trader, name, task.id(), task.title(), task.text(), task.ready() ? "ready" : "open", goals, task.rotation()));
            }
            // one that has come around again is listed as open only
            trader.tasks().stream().filter(task -> progress.done(player.getUUID(), task.id()) && out.stream().noneMatch(listed -> listed.get("id").equals(task.id())))
                .forEach(task -> out.add(one(trader, name, task.id(), task.title(), task.text(), "done", List.of(), task.rotation())));
        }
        return out;
    }

    /** Records that {@code player} placed {@code item} at {@code spot} (empty if any) on {@code map} (null if unspecified). */
    public static void placed(UUID player, Identifier item, String spot, @Nullable Identifier map) {
        Tasks.placed(player, item, spot, map);
    }

    /** Records that {@code player} reached named {@code spot} on {@code map} (null if unspecified). */
    public static void reached(UUID player, String spot, @Nullable Identifier map) {
        Tasks.reached(player, spot, map);
    }

    /** Records that {@code player} killed a target of {@code group} (or {@code entity}) with a headshot using {@code weapon}. */
    public static void headshot(UUID player, @Nullable String group, @Nullable Identifier entity, @Nullable Identifier weapon) {
        Tasks.headshot(player, group, entity, weapon);
    }

    /** Records that {@code player} killed a target of {@code group} (or {@code entity}) using {@code weapon} from {@code meters} away. */
    public static void range(UUID player, @Nullable String group, @Nullable Identifier entity, @Nullable Identifier weapon, double meters) {
        Tasks.range(player, group, entity, weapon, meters);
    }

    /** Records that {@code player} extracted from {@code map} via the named {@code extract}. */
    public static void exited(UUID player, Identifier map, String extract) {
        Tasks.exited(player, map, extract);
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
