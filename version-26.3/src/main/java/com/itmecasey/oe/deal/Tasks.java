package com.itmecasey.oe.deal;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.trade.GoalMatch;
import com.itmecasey.oe.trade.Money;
import com.itmecasey.oe.trade.TaskGate;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
    /** Theater's {@code raidNight} and {@code extractedAtNight}, or null with a Theater that has no nights: then everything counts at any time. */
    private static @Nullable Method raidNight;
    private static @Nullable Method extractedAtNight;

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
            try {
                Class<?> theater = Class.forName("com.itmecasey.ot.api.Theater");
                raidNight = theater.getMethod("raidNight", UUID.class);
                extractedAtNight = theater.getMethod("extractedAtNight", UUID.class);
            } catch (ReflectiveOperationException e) {
                LOG.warn("This version of Operator's Theater has no nights, so night tasks count at any time");
            }
        }
    }

    /** Asks Theater whether it is night by one of its two calls: the one for a raid a player is in, or for the one they just got out of. */
    private static boolean night(@Nullable Method ask, UUID player) {
        if (ask == null) {
            return true;
        }
        try {
            return (boolean) ask.invoke(null, player);
        } catch (ReflectiveOperationException e) {
            LOG.error("Operator's Theater does not say whether it is night", e);
            return false;
        }
    }

    private static TaskGate.Spec spec(Market.Trader trader, Market.Task task) {
        return new TaskGate.Spec(trader.id().toString(), task.id(), task.after(), task.level(), task.rotation());
    }

    private static int traderLevel(MinecraftServer running, UUID player, Market.Trader trader) {
        Market market = MarketLoader.get(running);
        return Levels.of(running, Ledgers.of(running).account(player, trader.id()), player, trader, OeConfig.levels(market.rules().levels()));
    }

    private static Set<String> nonRotatingIds(Market market) {
        return market.traders().stream().flatMap(one -> one.tasks().stream()).filter(task -> task.rotation().isEmpty())
            .map(Market.Task::id).collect(Collectors.toSet());
    }

    /** The tasks of a trader that a player can work on. */
    static List<Market.Task> open(MinecraftServer running, UUID player, Market.Trader trader) {
        if (!OeConfig.tasks.get()) {
            return List.of();
        }
        TaskProgress progress = TaskProgress.of(running);
        Market market = MarketLoader.get(running);
        int level = traderLevel(running, player, trader);
        // a daily or weekly task is no prerequisite
        Set<String> there = nonRotatingIds(market);
        Predicate<Market.Task> reached = task -> TaskGate.isUnlocked(spec(trader, task), level,
            task.after().stream().filter(before -> progress.done(player, before)).collect(Collectors.toSet()), there);
        LocalDate today = LocalDate.now();
        Set<String> picked = new HashSet<>();
        picked.addAll(pick(progress, player, trader, "daily", today, OeConfig.dailyTasks.get(), reached));
        picked.addAll(pick(progress, player, trader, "weekly", today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)), OeConfig.weeklyTasks.get(), reached));
        return trader.tasks().stream().filter(task -> task.rotation().isEmpty()
            ? (!progress.done(player, task.id()) || OeConfig.repeatTasks.get() && progress.again(player, task.id(), task.repeatHours() * OeConfig.repeatWaitFactor.get())) && reached.test(task)
            : picked.contains(task.id()) && !progress.done(player, task.id())).toList();
    }

    private static List<String> pick(TaskProgress progress, UUID player, Market.Trader trader, String rotation, LocalDate since, int most, Predicate<Market.Task> reached) {
        List<Market.Task> pool = trader.tasks().stream().filter(task -> task.rotation().equals(rotation)).toList();
        return progress.picked(player, trader.id() + "|" + rotation, since.toEpochDay(), pool.stream().map(Market.Task::id).toList(),
            pool.stream().filter(reached).map(Market.Task::id).toList(), most);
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
                        progress.add(player, task.id(), i, need(task.goals().get(i)));
                    }
                }
            }
        }
    }

    private static void killed(ServerPlayer player, LivingEntity victim) {
        Identifier kind = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
        Identifier weapon = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem());
        String group = kind.getNamespace().equals("ot") ? group(victim) : null;
        // without an entity it is any of Theater's enemies of the group
        boolean night = night(raidNight, player.getUUID());
        count(player.getUUID(), goal -> goal.type().equals("kill") && (!goal.night() || night || !OeConfig.nightGoals.get()) && (goal.weapons().isEmpty() || goal.weapons().contains(weapon))
            && goal.entity().map(kind::equals).orElse(group != null && (goal.group().equals("any") || goal.group().equals(group))));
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
        boolean night = night(extractedAtNight, player);
        count(player, goal -> goal.type().equals("extract") && (!goal.night() || night || !OeConfig.nightGoals.get()) && (goal.map().isEmpty() || goal.map().equals(map.getPath()))
            && (kills == null ? 0 : kills.getOrDefault(goal.group(), 0)) >= goal.kills());
    }

    private static List<String> weaponIds(Market.Goal goal) {
        return goal.weapons().stream().map(Identifier::toString).toList();
    }

    private static String mapName(@Nullable Identifier map) {
        return map == null ? "" : map.getPath();
    }

    static void placed(UUID player, Identifier item, String spot, @Nullable Identifier map) {
        String itemId = item.toString();
        String mapId = mapName(map);
        count(player, goal -> goal.type().equals("place")
            && GoalMatch.place(goal.item().map(Identifier::toString).orElse(""), goal.spot(), goal.map(), itemId, spot, mapId));
    }

    static void reached(UUID player, String spot, @Nullable Identifier map) {
        String mapId = mapName(map);
        count(player, goal -> goal.type().equals("reach") && GoalMatch.reach(goal.spot(), goal.map(), spot, mapId));
    }

    static void headshot(UUID player, @Nullable String group, @Nullable Identifier entity, @Nullable Identifier weapon) {
        boolean night = night(raidNight, player);
        String victimEntity = entity == null ? "" : entity.toString();
        String victimGroup = group == null ? "" : group;
        String weaponId = weapon == null ? "" : weapon.toString();
        count(player, goal -> goal.type().equals("headshot")
            && GoalMatch.headshot(goal.entity().map(Identifier::toString).orElse(""), goal.group(), weaponIds(goal), goal.night(), OeConfig.nightGoals.get(),
                victimEntity, victimGroup, weaponId, night));
    }

    static void range(UUID player, @Nullable String group, @Nullable Identifier entity, @Nullable Identifier weapon, double meters) {
        boolean night = night(raidNight, player);
        String victimEntity = entity == null ? "" : entity.toString();
        String victimGroup = group == null ? "" : group;
        String weaponId = weapon == null ? "" : weapon.toString();
        count(player, goal -> goal.type().equals("range")
            && GoalMatch.range(goal.entity().map(Identifier::toString).orElse(""), goal.group(), weaponIds(goal), goal.distance(), goal.night(), OeConfig.nightGoals.get(),
                victimEntity, victimGroup, weaponId, meters, night));
    }

    static void exited(UUID player, Identifier map, String extract) {
        Map<String, Integer> kills = KILLS.get(player);
        boolean night = night(extractedAtNight, player);
        String mapId = mapName(map);
        count(player, goal -> goal.type().equals("exit")
            && GoalMatch.exit(goal.map(), goal.extract(), goal.kills(), goal.night(), OeConfig.nightGoals.get(),
                mapId, extract, kills == null ? 0 : kills.getOrDefault(goal.group(), 0), night));
    }

    private static boolean found(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBooleanOr("ot_found_in_raid", false);
    }

    private static boolean fits(Market.Goal goal, ItemStack stack, Item item) {
        return stack.is(item) && !Kits.marked(stack) && (!goal.found() || !OeConfig.foundInRaidGoals.get() || found(stack));
    }

    private static @Nullable Item item(Market.Goal goal) {
        return goal.item().flatMap(BuiltInRegistries.ITEM::getOptional).orElse(null);
    }

    private static int need(Market.Goal goal) {
        // a task that asks to have one thing asks for one of it, however much the others are multiplied
        return goal.type().equals("have") ? goal.count() : OeConfig.scaled(goal.count(), OeConfig.goalCountFactor.get());
    }

    /** How far a player is with one goal, up to what it needs. */
    private static int have(ServerPlayer player, TaskProgress progress, Market.Task task, int index) {
        Market.Goal goal = task.goals().get(index);
        if (!goal.type().equals("hand") && !goal.type().equals("have")) {
            return Math.min(need(goal), progress.count(player.getUUID(), task.id(), index));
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
        return Math.min(need(goal), have);
    }

    private static boolean ready(ServerPlayer player, TaskProgress progress, Market.Task task) {
        for (int i = 0; i < task.goals().size(); i++) {
            if (have(player, progress, task, i) < need(task.goals().get(i))) {
                return false;
            }
        }
        return true;
    }

    private static Component label(Market.Goal goal) {
        Component any = anyTime(goal);
        return goal.night() && OeConfig.nightGoals.get() ? Component.translatable("gui.oe.goal.night", any) : any;
    }

    private static Component target(Market.Goal goal) {
        return goal.entity().map(id -> (Component) Component.translatable("entity." + id.getNamespace() + "." + id.getPath()))
            .orElseGet(() -> Component.translatable("gui.oe.group." + goal.group()));
    }

    private static Component withWeapons(Market.Goal goal, Component action) {
        MutableComponent weapons = Component.empty();
        goal.weapons().forEach(id -> BuiltInRegistries.ITEM.getOptional(id).ifPresent(item -> weapons.append(weapons.getSiblings().isEmpty() ? "" : ", ").append(new ItemStack(item).getHoverName())));
        return goal.weapons().isEmpty() ? action : Component.translatable("gui.oe.goal.with", action, weapons);
    }

    private static Component anyTime(Market.Goal goal) {
        Component what = goal.item().flatMap(BuiltInRegistries.ITEM::getOptional).map(item -> new ItemStack(item).getHoverName()).orElse(Component.empty());
        return switch (goal.type()) {
            case "hand" -> Component.translatable(goal.found() && OeConfig.foundInRaidGoals.get() ? "gui.oe.goal.hand_found" : "gui.oe.goal.hand", what);
            case "have" -> Component.translatable("gui.oe.goal.have", what);
            case "place" -> goal.spot().isEmpty() ? Component.translatable("gui.oe.goal.place", what) : Component.translatable("gui.oe.goal.place_at", what, goal.spot());
            case "reach" -> Component.translatable("gui.oe.goal.reach", goal.spot().isEmpty() ? Component.translatable("raid_map.ot." + goal.map()) : Component.literal(goal.spot()));
            case "kill" -> withWeapons(goal, Component.translatable("gui.oe.goal.kill", target(goal)));
            case "headshot" -> withWeapons(goal, Component.translatable("gui.oe.goal.headshot", target(goal)));
            case "range" -> {
                String meters = goal.distance() == Math.rint(goal.distance()) ? Long.toString(Math.round(goal.distance())) : Double.toString(goal.distance());
                yield withWeapons(goal, Component.translatable("gui.oe.goal.range", target(goal), meters));
            }
            case "extract" -> {
                Component out = goal.map().isEmpty() ? Component.translatable("gui.oe.goal.extract") : Component.translatable("gui.oe.goal.extract_from", Component.translatable("raid_map.ot." + goal.map()));
                yield goal.kills() == 0 ? out : Component.translatable("gui.oe.goal.kills", out, goal.kills(), Component.translatable("gui.oe.group." + goal.group()));
            }
            case "exit" -> {
                Component out = goal.map().isEmpty()
                    ? Component.translatable("gui.oe.goal.exit", goal.extract())
                    : Component.translatable("gui.oe.goal.exit_from", Component.translatable("raid_map.ot." + goal.map()), goal.extract());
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
                goals.add(new TradePayload.Goal(label(task.goals().get(i)), have(player, progress, task, i), need(task.goals().get(i))));
            }
            List<Component> skills = new ArrayList<>();
            if (TheaterSkills.trains()) {
                skills(task).forEach((skill, xp) -> skills.add(Component.translatable("gui.oe.task_skill", xp, Component.translatable("skill.ot." + skill))));
            }
            out.add(new TradePayload.Task(task.id(), task.title(), task.text(), goals, stacks(running, task.items()), stacks(running, task.choice()), scrip(task), standing(task),
                xp(task), skills, ready(player, progress, task), task.rotation()));
        }
        return out;
    }

    /** Non-rotating tasks of a trader that are not yet done and not yet unlocked, with their missing level and prerequisite titles. */
    static List<TradePayload.LockedTask> lockedView(ServerPlayer player, Market.Trader trader) {
        if (!OeConfig.tasks.get()) {
            return List.of();
        }
        MinecraftServer running = player.level().getServer();
        TaskProgress progress = TaskProgress.of(running);
        Market market = MarketLoader.get(running);
        int level = traderLevel(running, player.getUUID(), trader);
        Map<String, String> titles = new HashMap<>();
        Set<String> there = new HashSet<>();
        for (Market.Trader one : market.traders()) {
            for (Market.Task task : one.tasks()) {
                titles.put(task.id(), task.title());
                if (task.rotation().isEmpty()) {
                    there.add(task.id());
                }
            }
        }
        Set<String> done = there.stream().filter(id -> progress.done(player.getUUID(), id)).collect(Collectors.toSet());
        List<TradePayload.LockedTask> out = new ArrayList<>();
        for (Market.Task task : trader.tasks()) {
            if (!task.rotation().isEmpty() || progress.done(player.getUUID(), task.id())) {
                continue;
            }
            TaskGate.Spec spec = spec(trader, task);
            if (!TaskGate.isUnlocked(spec, level, done, there)) {
                int needsLevel = TaskGate.missingLevel(spec, level);
                List<String> afterTitles = TaskGate.missingPrereqs(spec, done, there).stream()
                    .map(id -> titles.getOrDefault(id, id)).toList();
                out.add(new TradePayload.LockedTask(task.id(), task.title(), needsLevel, afterTitles));
            }
        }
        return out;
    }

    private static int scrip(Market.Task task) {
        return OeConfig.scaled(task.scrip(), OeConfig.rewardScripFactor.get());
    }

    private static int standing(Market.Task task) {
        return OeConfig.scaled(task.standing(), OeConfig.rewardStandingFactor.get());
    }

    private static int xp(Market.Task task) {
        return OeConfig.scaled(task.xp(), OeConfig.rewardXpFactor.get());
    }

    private static Map<String, Integer> skills(Market.Task task) {
        Map<String, Integer> out = new TreeMap<>();
        task.skills().forEach((skill, xp) -> {
            int scaled = OeConfig.scaled(xp, OeConfig.rewardSkillXpFactor.get());
            if (scaled > 0) {
                out.put(skill, scaled);
            }
        });
        return out;
    }

    /** The rewards that are there: what belongs to a mod that is not installed is left out. */
    private static List<ItemStack> stacks(MinecraftServer running, List<Market.Reward> rewards) {
        return rewards.stream().map(reward -> MarketLoader.stack(reward.item(), reward.components(), OeConfig.scaled(reward.count(), OeConfig.rewardItemFactor.get()), running)).filter(stack -> !stack.isEmpty()).toList();
    }

    private static void give(Inventory inventory, ItemStack stack) {
        for (int left = stack.getCount(); left > 0; left -= stack.getMaxStackSize()) {
            inventory.placeItemBackInInventory(stack.copyWithCount(Math.min(left, stack.getMaxStackSize())), Prediction.SERVER_ONLY);
        }
    }

    /** Takes what is to be handed over and pays. Returns why it did not happen, or an empty text. */
    static String handIn(ServerPlayer player, Market.Trader trader, String id, int choice) {
        MinecraftServer running = player.level().getServer();
        TaskProgress progress = TaskProgress.of(running);
        Market.Task task = open(running, player.getUUID(), trader).stream().filter(one -> one.id().equals(id)).findFirst().orElse(null);
        if (task == null) {
            boolean isLocked = trader.tasks().stream().anyMatch(one -> one.id().equals(id) && !progress.done(player.getUUID(), one.id()));
            return isLocked ? "locked" : "goods";
        }
        if (!ready(player, progress, task)) {
            return "goods";
        }
        List<ItemStack> choices = stacks(running, task.choice());
        if (!choices.isEmpty() && (choice < 0 || choice >= choices.size())) {
            return "goods";
        }
        Inventory inventory = player.getInventory();
        for (Market.Goal goal : task.goals()) {
            Item item = item(goal);
            if (!goal.type().equals("hand") || item == null) {
                continue;
            }
            int left = need(goal);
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
        ledgers.account(player.getUUID(), trader.id()).earn(standing(task));
        ledgers.setDirty();
        List<ItemStack> given = new ArrayList<>(stacks(running, task.items()));
        if (!choices.isEmpty()) {
            given.add(choices.get(choice));
        }
        MutableComponent got = Component.translatable("message.oe.task_done", task.title());
        given.forEach(stack -> got.append("\n ").append(Component.literal(stack.getCount() + " x ")).append(stack.getHoverName()));
        given.forEach(stack -> give(inventory, stack));
        int[] money = Money.change(scrip(task));
        for (int kind = Money.KINDS - 1; kind >= 0; kind--) {
            if (money[kind] > 0) {
                give(inventory, new ItemStack(OeContent.MONEY.get(kind), money[kind]));
            }
        }
        if (scrip(task) > 0) {
            got.append("\n ").append(Component.translatable("gui.oe.task_scrip", scrip(task)));
        }
        if (standing(task) > 0) {
            got.append("\n ").append(Component.translatable("gui.oe.task_standing", standing(task)));
        }
        if (xp(task) > 0) {
            got.append("\n ").append(Component.translatable("gui.oe.task_xp", xp(task)));
        }
        player.giveExperiencePoints(xp(task));
        if (TheaterSkills.trains()) {
            skills(task).forEach((skill, xp) -> {
                TheaterSkills.train(running, player.getUUID(), skill, xp);
                got.append("\n ").append(Component.translatable("gui.oe.task_skill", xp, Component.translatable("skill.ot." + skill)));
            });
        }
        player.sendSystemMessage(got);
        inventory.setChanged();
        return "";
    }
}
