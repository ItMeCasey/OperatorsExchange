package com.itmecasey.oe.deal;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The traders' tasks. A task is open to a player as soon as the ones before it are done; kills and ways out of raids count from then on, and what is
 * to be handed over is looked for in the inventory when the player hands the task in.
 */
public final class Tasks {
    private static final Logger LOG = LogUtils.getLogger();
    /** What each player has killed in the raid they are in, by group and as {@code any}. */
    private static final Map<UUID, Map<String, Integer>> KILLS = new HashMap<>();
    private static @Nullable MinecraftServer server;

    private Tasks() {
    }

    public static void init() {
        BarelyCoreEvents.serverStarted(started -> server = started);
        BarelyCoreEvents.serverStopping(stopping -> {
            server = null;
            KILLS.clear();
        });
        BarelyCoreEvents.livingDeath((entity, source) -> {
            if (source.getEntity() instanceof ServerPlayer player && entity != player) {
                killed(player, entity);
            }
        });
        if (BarelyCoreMods.isLoaded("ot")) {
            try {
                Class<?> raids = Class.forName("com.itmecasey.ot.raid.RaidEvents");
                raids.getMethod("onExtracted", BiConsumer.class).invoke(null, (BiConsumer<UUID, Identifier>) Tasks::extracted);
                raids.getMethod("onDied", BiConsumer.class).invoke(null, (BiConsumer<UUID, Identifier>) (player, map) -> KILLS.remove(player));
            } catch (ReflectiveOperationException e) {
                LOG.error("This version of Operator's Theater does not say who got out of a raid, so tasks cannot count it", e);
            }
        }
    }

    /** The tasks of a trader that a player can work on. */
    static List<Market.Task> open(MinecraftServer running, UUID player, Market.Trader trader) {
        TaskProgress progress = TaskProgress.of(running);
        return trader.tasks().stream().filter(task -> !progress.done(player, task.id()) && task.after().stream().allMatch(before -> progress.done(player, before))).toList();
    }

    /** Counts towards every open goal that {@code counts} takes. */
    private static void count(UUID player, Predicate<Market.Goal> counts) {
        if (server == null) {
            return;
        }
        Market market = MarketLoader.get(server);
        Ledgers ledgers = Ledgers.of(server);
        TaskProgress progress = TaskProgress.of(server);
        for (Market.Trader trader : market.traders()) {
            if (!Trading.answers(ledgers, market, player, trader)) {
                continue;
            }
            for (Market.Task task : open(server, player, trader)) {
                for (int i = 0; i < task.goals().size(); i++) {
                    if (counts.test(task.goals().get(i))) {
                        progress.add(player, task.id(), i, task.goals().get(i).count());
                    }
                }
            }
        }
    }

    private static void killed(ServerPlayer player, LivingEntity victim) {
        Identifier kind = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
        count(player.getUUID(), goal -> goal.type().equals("kill") && goal.entity().filter(kind::equals).isPresent());
        String group = kind.getNamespace().equals("ot") ? group(victim) : null;
        if (group != null) {
            Map<String, Integer> kills = KILLS.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
            kills.merge(group, 1, Integer::sum);
            kills.merge("any", 1, Integer::sum);
        }
    }

    /** Which of Operator's Theater's enemies it is: a group's name, {@code boss}, or null for anything else. */
    private static @Nullable String group(LivingEntity victim) {
        try {
            if (Class.forName("com.itmecasey.ot.enemy.Boss").isInstance(victim)) {
                return "boss";
            }
            Object group = victim.getClass().getMethod("group").invoke(victim);
            return (String) group.getClass().getMethod("id").invoke(group);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static void extracted(UUID player, Identifier map) {
        Map<String, Integer> kills = KILLS.remove(player);
        count(player, goal -> goal.type().equals("extract") && (goal.map().isEmpty() || goal.map().equals(map.getPath()))
            && (kills == null ? 0 : kills.getOrDefault(goal.group(), 0)) >= goal.kills());
    }

    private static boolean found(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBooleanOr("ot_found_in_raid", false);
    }

    private static boolean fits(Market.Goal goal, ItemStack stack, Item item) {
        return stack.is(item) && !Kits.marked(stack) && (!goal.found() || found(stack));
    }

    private static @Nullable Item item(Market.Goal goal) {
        return goal.item().flatMap(BuiltInRegistries.ITEM::getOptional).orElse(null);
    }

    /** How far a player is with one goal, up to its count. */
    private static int have(ServerPlayer player, TaskProgress progress, Market.Task task, int index) {
        Market.Goal goal = task.goals().get(index);
        if (!goal.type().equals("hand") && !goal.type().equals("have")) {
            return Math.min(goal.count(), progress.count(player.getUUID(), task.id(), index));
        }
        Item item = item(goal);
        int have = 0;
        Inventory inventory = player.getInventory();
        for (int slot = 0; item != null && slot <= Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = Trading.at(inventory, slot);
            if (fits(goal, stack, item)) {
                have += stack.getCount();
            }
        }
        return Math.min(goal.count(), have);
    }

    private static boolean ready(ServerPlayer player, TaskProgress progress, Market.Task task) {
        for (int i = 0; i < task.goals().size(); i++) {
            if (have(player, progress, task, i) < task.goals().get(i).count()) {
                return false;
            }
        }
        return true;
    }

    private static Component label(Market.Goal goal) {
        Component what = goal.item().flatMap(BuiltInRegistries.ITEM::getOptional).map(item -> new ItemStack(item).getHoverName()).orElse(Component.empty());
        return switch (goal.type()) {
            case "hand" -> Component.translatable(goal.found() ? "gui.oe.goal.hand_found" : "gui.oe.goal.hand", what);
            case "have" -> Component.translatable("gui.oe.goal.have", what);
            case "kill" -> Component.translatable("gui.oe.goal.kill", goal.entity().map(id -> (Component) Component.translatable("entity." + id.getNamespace() + "." + id.getPath())).orElse(Component.empty()));
            case "extract" -> {
                Component out = goal.map().isEmpty() ? Component.translatable("gui.oe.goal.extract") : Component.translatable("gui.oe.goal.extract_from", Component.translatable("raid_map.ot." + goal.map()));
                yield goal.kills() == 0 ? out : Component.translatable("gui.oe.goal.kills", out, goal.kills(), Component.translatable("gui.oe.group." + goal.group()));
            }
            default -> Component.literal(goal.type());
        };
    }

    static List<TradePayload.Task> view(ServerPlayer player, Market.Trader trader) {
        MinecraftServer running = player.level().getServer();
        TaskProgress progress = TaskProgress.of(running);
        List<TradePayload.Task> out = new ArrayList<>();
        for (Market.Task task : open(running, player.getUUID(), trader)) {
            List<TradePayload.Goal> goals = new ArrayList<>();
            for (int i = 0; i < task.goals().size(); i++) {
                goals.add(new TradePayload.Goal(label(task.goals().get(i)), have(player, progress, task, i), task.goals().get(i).count()));
            }
            List<ItemStack> rewards = new ArrayList<>();
            task.items().forEach(reward -> BuiltInRegistries.ITEM.getOptional(reward.item()).ifPresent(item -> rewards.add(new ItemStack(item, reward.count()))));
            out.add(new TradePayload.Task(task.id(), task.title(), task.text(), goals, rewards, task.standing(), task.xp(), ready(player, progress, task)));
        }
        return out;
    }

    /** Takes what is to be handed over and pays. Returns why it did not happen, or an empty text. */
    static String handIn(ServerPlayer player, Market.Trader trader, String id) {
        MinecraftServer running = player.level().getServer();
        TaskProgress progress = TaskProgress.of(running);
        Market.Task task = open(running, player.getUUID(), trader).stream().filter(one -> one.id().equals(id)).findFirst().orElse(null);
        if (task == null || !ready(player, progress, task)) {
            return "goods";
        }
        Inventory inventory = player.getInventory();
        for (Market.Goal goal : task.goals()) {
            Item item = item(goal);
            if (!goal.type().equals("hand") || item == null) {
                continue;
            }
            int left = goal.count();
            for (int slot = Inventory.INVENTORY_SIZE; slot >= 0 && left > 0; slot--) {
                ItemStack stack = Trading.at(inventory, slot);
                if (fits(goal, stack, item)) {
                    int now = Math.min(left, stack.getCount());
                    stack.shrink(now);
                    left -= now;
                }
            }
        }
        progress.finish(player.getUUID(), task.id());
        Ledgers ledgers = Ledgers.of(running);
        ledgers.account(player.getUUID(), trader.id()).earn(task.standing());
        ledgers.setDirty();
        for (Market.Reward reward : task.items()) {
            BuiltInRegistries.ITEM.getOptional(reward.item()).ifPresent(item -> {
                int most = new ItemStack(item).getMaxStackSize();
                for (int left = reward.count(); left > 0; left -= most) {
                    inventory.placeItemBackInInventory(new ItemStack(item, Math.min(left, most)), Prediction.SERVER_ONLY);
                }
            });
        }
        player.giveExperiencePoints(task.xp());
        inventory.setChanged();
        return "";
    }
}
