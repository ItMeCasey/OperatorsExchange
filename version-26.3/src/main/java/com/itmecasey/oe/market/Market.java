package com.itmecasey.oe.market;

import com.google.gson.JsonElement;
import com.itmecasey.oe.trade.Drift;
import com.itmecasey.oe.trade.ShelfStep;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Everything the data packs say about trading. */
public record Market(Map<Identifier, Value> values, List<Trader> traders, Rules rules) {
    static final Market EMPTY = new Market(Map.of(), List.of(), new Rules(Map.of(), 0, List.of(), List.of()));

    /** What an item is worth. With {@code full} it holds that many rounds, and is worth less with fewer. */
    public record Value(String kind, double value, String rarity, int full) {
    }

    record ValueFile(String kind, Map<Identifier, Entry> items) {
        record Entry(double value, String rarity, int full) {
            static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.doubleRange(0, 1e9).fieldOf("value").forGetter(Entry::value),
                Codec.STRING.optionalFieldOf("rarity", "common").forGetter(Entry::rarity),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("full", 0).forGetter(Entry::full)).apply(i, Entry::new));
        }

        static final Codec<ValueFile> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("kind").forGetter(ValueFile::kind),
            Codec.unboundedMap(Identifier.CODEC, Entry.CODEC).fieldOf("items").forGetter(ValueFile::items)).apply(i, ValueFile::new));
    }

    public record Needs(Identifier trader, int level) {
        static final Codec<Needs> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("trader").forGetter(Needs::trader), ExtraCodecs.POSITIVE_INT.fieldOf("level").forGetter(Needs::level)).apply(i, Needs::new));
    }

    /** {@code with} is a mod without which this trader is not there. */
    record TraderFile(int order, String wants, Map<String, Double> pays, Optional<Needs> needs, Optional<String> with, Map<String, String> levelNeeds, double insurance, int insuranceMinutes) {
        static final Codec<TraderFile> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("order", 100).forGetter(TraderFile::order),
            Codec.STRING.optionalFieldOf("wants", "").forGetter(TraderFile::wants),
            Codec.unboundedMap(Codec.STRING, Codec.doubleRange(0, 10)).fieldOf("pays").forGetter(TraderFile::pays),
            Needs.CODEC.optionalFieldOf("needs").forGetter(TraderFile::needs),
            Codec.STRING.optionalFieldOf("with").forGetter(TraderFile::with),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("level_needs", Map.of()).forGetter(TraderFile::levelNeeds),
            Codec.doubleRange(0, 10).optionalFieldOf("insurance", 0.0).forGetter(TraderFile::insurance),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("insurance_minutes", 0).forGetter(TraderFile::insuranceMinutes)).apply(i, TraderFile::new));
    }

    /** {@code without} is a mod these goods are not for: with it there is something better. */
    record GoodsFile(Identifier trader, Optional<String> without, List<Entry> goods) {
        /** {@code components} is read when the item is made, because reading some of them takes the registries of a running server. */
        record Entry(String id, Identifier item, Optional<JsonElement> components, int count, int level, int stock, Optional<Integer> price, String faction) {
            static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(Entry::id),
                Identifier.CODEC.fieldOf("item").forGetter(Entry::item),
                ExtraCodecs.JSON.optionalFieldOf("components").forGetter(Entry::components),
                Codec.intRange(1, 1024).optionalFieldOf("count", 1).forGetter(Entry::count),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("level", 1).forGetter(Entry::level),
                Codec.intRange(1, 1024).optionalFieldOf("stock", 1).forGetter(Entry::stock),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("price").forGetter(Entry::price),
                Codec.STRING.optionalFieldOf("faction", "").forGetter(Entry::faction)).apply(i, Entry::new));
        }

        static final Codec<GoodsFile> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("trader").forGetter(GoodsFile::trader), Codec.STRING.optionalFieldOf("without").forGetter(GoodsFile::without), Entry.CODEC.listOf().fieldOf("goods").forGetter(GoodsFile::goods)).apply(i, GoodsFile::new));
    }

    /** A trader's tasks. {@code with} are the mods without which they cannot be done, and so are not there. */
    record TaskFile(Identifier trader, List<String> with, List<Task> tasks) {
        static final Codec<TaskFile> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("trader").forGetter(TaskFile::trader), Codec.STRING.listOf().optionalFieldOf("with", List.of()).forGetter(TaskFile::with),
            Task.CODEC.listOf().fieldOf("tasks").forGetter(TaskFile::tasks)).apply(i, TaskFile::new));
    }

    /**
     * One thing to do: {@code hand} over items, {@code have} one, {@code kill} a kind of creature, {@code headshot} one, {@code range} kill one from at
     * least {@code distance} meters, {@code place} an item at a {@code spot}, {@code reach} a named {@code spot}, {@code extract} from a raid, or
     * {@code exit} via a named {@code extract}, on a {@code map} and after {@code kills} of a {@code group} if those are given, and with {@code night}
     * only in a night raid. {@code found} asks for what carries the found-in-raid mark.
     */
    public record Goal(String type, Optional<Identifier> item, Optional<Identifier> entity, int count, String map, String group, int kills, boolean found,
            List<Identifier> weapons, boolean night, String spot, String extract, double distance) {
        static final Codec<Goal> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("type").forGetter(Goal::type), Identifier.CODEC.optionalFieldOf("item").forGetter(Goal::item), Identifier.CODEC.optionalFieldOf("entity").forGetter(Goal::entity),
            Codec.intRange(1, 100_000).optionalFieldOf("count", 1).forGetter(Goal::count), Codec.STRING.optionalFieldOf("map", "").forGetter(Goal::map),
            Codec.STRING.optionalFieldOf("group", "any").forGetter(Goal::group), Codec.INT.optionalFieldOf("kills", 0).forGetter(Goal::kills),
            Codec.BOOL.optionalFieldOf("found", false).forGetter(Goal::found),
            Identifier.CODEC.listOf().optionalFieldOf("weapons", List.of()).forGetter(Goal::weapons),
            Codec.BOOL.optionalFieldOf("night", false).forGetter(Goal::night),
            Codec.STRING.optionalFieldOf("spot", "").forGetter(Goal::spot),
            Codec.STRING.optionalFieldOf("extract", "").forGetter(Goal::extract),
            Codec.doubleRange(0, 10_000).optionalFieldOf("distance", 0.0).forGetter(Goal::distance)).apply(i, Goal::new));
    }

    public record Reward(Identifier item, int count, Optional<JsonElement> components) {
        static final Codec<Reward> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("item").forGetter(Reward::item), Codec.intRange(1, 1024).optionalFieldOf("count", 1).forGetter(Reward::count),
            ExtraCodecs.JSON.optionalFieldOf("components").forGetter(Reward::components)).apply(i, Reward::new));
    }

    /**
     * Open once the player reaches {@code level} with the trader and every task in {@code after} is done; one that is not there counts as done. A task with
     * {@code with} is there only with those mods. {@code choice} is what one is picked from, and {@code skills} is experience for skills of Operator's Theater.
     * With {@code repeatHours} it can be done again that long after it was. With a {@code rotation} of {@code daily} or {@code weekly}
     * it is one of a pool from which a few are picked for each player, anew each day or week; it is then no prerequisite and no level takes it.
     */
    public record Task(String id, String title, String text, List<String> after, int level, List<Goal> goals, List<Reward> items, int standing, int xp, List<Reward> choice, int scrip,
            Map<String, Integer> skills, double repeatHours, List<String> with, String rotation) {
        static final Codec<Task> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(Task::id), Codec.STRING.fieldOf("title").forGetter(Task::title), Codec.STRING.optionalFieldOf("text", "").forGetter(Task::text),
            Codec.STRING.listOf().optionalFieldOf("after", List.of()).forGetter(Task::after),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("level", 1).forGetter(Task::level),
            Goal.CODEC.listOf().fieldOf("goals").forGetter(Task::goals),
            Reward.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(Task::items), Codec.INT.optionalFieldOf("standing", 0).forGetter(Task::standing),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(Task::xp), Reward.CODEC.listOf().optionalFieldOf("choice", List.of()).forGetter(Task::choice),
            Codec.INT.optionalFieldOf("scrip", 0).forGetter(Task::scrip), Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("skills", Map.of()).forGetter(Task::skills),
            Codec.doubleRange(0, 8760).optionalFieldOf("repeat_hours", 0.0).forGetter(Task::repeatHours),
            Codec.STRING.listOf().optionalFieldOf("with", List.of()).forGetter(Task::with),
            Codec.STRING.optionalFieldOf("rotation", "").forGetter(Task::rotation)).apply(i, Task::new));
    }

    record SwapFile(Identifier trader, List<Entry> swaps) {
        record Entry(String id, Map<Identifier, Integer> give, Identifier item, Optional<JsonElement> components, int count, int level, int stock) {
            static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(Entry::id),
                Codec.unboundedMap(Identifier.CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("give").forGetter(Entry::give),
                Identifier.CODEC.fieldOf("item").forGetter(Entry::item),
                ExtraCodecs.JSON.optionalFieldOf("components").forGetter(Entry::components),
                Codec.intRange(1, 1024).optionalFieldOf("count", 1).forGetter(Entry::count),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("level", 1).forGetter(Entry::level),
                Codec.intRange(1, 1024).optionalFieldOf("stock", 1).forGetter(Entry::stock)).apply(i, Entry::new));
        }

        static final Codec<SwapFile> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("trader").forGetter(SwapFile::trader), Entry.CODEC.listOf().fieldOf("swaps").forGetter(SwapFile::swaps)).apply(i, SwapFile::new));
    }

    public record Rules(Map<String, Drift.Rule> rarities, double backPerHour, List<Integer> levels, List<ShelfStep> shelf) {
        private static final Codec<Drift.Rule> RULE = RecordCodecBuilder.create(i -> i.group(
            Codec.doubleRange(0, 1).fieldOf("per_sale").forGetter(Drift.Rule::perSale), Codec.doubleRange(0, 1).fieldOf("lowest").forGetter(Drift.Rule::lowest)).apply(i, Drift.Rule::new));
        private static final Codec<ShelfStep> STEP = RecordCodecBuilder.create(i -> i.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("have").forGetter(ShelfStep::have), Codec.doubleRange(0, 10).fieldOf("pays").forGetter(ShelfStep::pays),
            Codec.doubleRange(0, 1000).optionalFieldOf("back", 1.0).forGetter(ShelfStep::back)).apply(i, ShelfStep::new));
        static final Codec<Rules> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, RULE).fieldOf("rarities").forGetter(Rules::rarities),
            Codec.doubleRange(0, 1000).fieldOf("back_per_hour").forGetter(Rules::backPerHour),
            ExtraCodecs.POSITIVE_INT.listOf().fieldOf("levels").forGetter(Rules::levels),
            STEP.listOf().optionalFieldOf("shelf", List.of()).forGetter(Rules::shelf)).apply(i, Rules::new));
    }

    /** Something for sale. {@code price} is for the whole stack and without the server's price factor. {@code faction} restricts visibility when non-empty. */
    public record Good(String id, ItemStack item, double price, int level, int stock, String faction) {
    }

    /** {@code worth} is what the things to give are worth together. */
    public record Swap(String id, Map<Item, Integer> give, ItemStack item, int level, int stock, double worth) {
    }

    /** Goods and swaps have different ids within one trader, and are in the order of their level. {@code levelNeeds} is the task a level takes besides standing; {@code insurance}
     * is the share of an item's value the trader takes to insure it, 0 for one who does not; {@code insuranceMinutes} is the return delay in real minutes, 0 for Theater's default. */
    public record Trader(Identifier id, String wants, Map<String, Double> pays, @Nullable Needs needs, Map<Integer, String> levelNeeds, List<Good> goods, List<Swap> swaps, List<Task> tasks, double insurance, int insuranceMinutes) {
        static final Comparator<Good> BY_LEVEL = Comparator.comparingInt(Good::level);

        public @Nullable Good good(String id) {
            return goods.stream().filter(good -> good.id.equals(id)).findFirst().orElse(null);
        }

        public @Nullable Swap swap(String id) {
            return swaps.stream().filter(swap -> swap.id.equals(id)).findFirst().orElse(null);
        }
    }

    public @Nullable Trader trader(Identifier id) {
        return traders.stream().filter(trader -> trader.id.equals(id)).findFirst().orElse(null);
    }

    public @Nullable Value value(ItemStack stack) {
        return stack.isEmpty() ? null : values.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public Drift.Rule rule(Value value) {
        return rules.rarities.getOrDefault(value.rarity, Drift.Rule.NONE);
    }

    static final Codec<DataComponentPatch> COMPONENTS = DataComponentPatch.CODEC;
}
