package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload; // core-bypass: the payload type BarelyCorePayloads takes
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Everything the trading screen shows. {@code seconds} until the next of the {@code orders} lands. {@code problem} is why the last deal did not happen, or empty. */
// core-bypass: the payload type BarelyCorePayloads takes
public record TradePayload(State state, int revision, String problem, long money, int orders, int seconds, List<Slot> slots, List<Trader> traders) implements CustomPacketPayload {
    public enum State {
        OPEN, UPDATE,
        /** The deal happened. */
        DONE, CLOSE
    }

    /** Something in the inventory that some trader pays for. {@code value} is for one piece. */
    public record Slot(int index, ItemStack stack, double value, double perSale, double lowest) {
        static final StreamCodec<RegistryFriendlyByteBuf, Slot> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Slot::index, ItemStack.STREAM_CODEC, Slot::stack,
            ByteBufCodecs.DOUBLE, Slot::value, ByteBufCodecs.DOUBLE, Slot::perSale, ByteBufCodecs.DOUBLE, Slot::lowest, Slot::new);
    }

    /** For each slot the part of the value this trader pays, 0 for what they do not want, and how far that price is down. */
    public record Offer(double share, double part) {
        static final StreamCodec<RegistryFriendlyByteBuf, Offer> CODEC = StreamCodec.composite(ByteBufCodecs.DOUBLE, Offer::share, ByteBufCodecs.DOUBLE, Offer::part, Offer::new);
    }

    /** Something for sale when {@code give} is empty, or else a swap. {@code again} is how many seconds until there is another kit. */
    public record Good(String id, List<ItemStack> give, ItemStack item, int price, int level, int left, int again) {
        static final StreamCodec<RegistryFriendlyByteBuf, Good> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Good::id, ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()), Good::give,
            ItemStack.STREAM_CODEC, Good::item, ByteBufCodecs.VAR_INT, Good::price, ByteBufCodecs.VAR_INT, Good::level, ByteBufCodecs.VAR_INT, Good::left, ByteBufCodecs.VAR_INT, Good::again, Good::new);
    }

    /** One thing a task asks for, and how far it is. */
    public record Goal(Component label, int have, int need) {
        static final StreamCodec<RegistryFriendlyByteBuf, Goal> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, Goal::label, ByteBufCodecs.VAR_INT, Goal::have,
            ByteBufCodecs.VAR_INT, Goal::need, Goal::new);
    }

    /** An available or accepted task. {@code accepted} means the player took it on; {@code ready} means it can be handed in; {@code rotation} is daily, weekly or empty. */
    public record Task(String id, String title, String text, List<Goal> goals, List<ItemStack> rewards, List<ItemStack> choice, int scrip, int standing, int xp, List<Component> skills, boolean accepted, boolean ready, String rotation) {
        static final StreamCodec<RegistryFriendlyByteBuf, Task> CODEC = StreamCodec.of(
            (buf, task) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, task.id);
                ByteBufCodecs.STRING_UTF8.encode(buf, task.title);
                ByteBufCodecs.STRING_UTF8.encode(buf, task.text);
                Goal.CODEC.apply(ByteBufCodecs.list()).encode(buf, task.goals);
                ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, task.rewards);
                ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, task.choice);
                ByteBufCodecs.VAR_INT.encode(buf, task.scrip);
                ByteBufCodecs.VAR_INT.encode(buf, task.standing);
                ByteBufCodecs.VAR_INT.encode(buf, task.xp);
                ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, task.skills);
                ByteBufCodecs.BOOL.encode(buf, task.accepted);
                ByteBufCodecs.BOOL.encode(buf, task.ready);
                ByteBufCodecs.STRING_UTF8.encode(buf, task.rotation);
            },
            buf -> new Task(
                ByteBufCodecs.STRING_UTF8.decode(buf),
                ByteBufCodecs.STRING_UTF8.decode(buf),
                ByteBufCodecs.STRING_UTF8.decode(buf),
                Goal.CODEC.apply(ByteBufCodecs.list()).decode(buf),
                ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf),
                ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                ByteBufCodecs.BOOL.decode(buf),
                ByteBufCodecs.BOOL.decode(buf),
                ByteBufCodecs.STRING_UTF8.decode(buf)));
    }

    /** An item that can be insured, where it is in the inventory and what that costs. */
    public record Cover(int slot, ItemStack stack, int price) {
        static final StreamCodec<RegistryFriendlyByteBuf, Cover> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Cover::slot, ItemStack.STREAM_CODEC, Cover::stack,
            ByteBufCodecs.VAR_INT, Cover::price, Cover::new);
    }

    /** A trader's insurance: return delay in minutes (0 = Theater default), what can be insured, and insured gear that has come back and is waiting. */
    public record Policy(boolean sold, int returnMinutes, List<Cover> items, List<ItemStack> returned) {
        public static final Policy NONE = new Policy(false, 0, List.of(), List.of());
        static final StreamCodec<RegistryFriendlyByteBuf, Policy> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Policy::sold, ByteBufCodecs.VAR_INT, Policy::returnMinutes,
            Cover.CODEC.apply(ByteBufCodecs.list()), Policy::items, ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()), Policy::returned, Policy::new);
    }

    /** A task that is not yet unlocked. {@code after} holds the titles of uncompleted prerequisite tasks. */
    public record LockedTask(String id, String title, int needsLevel, List<String> after) {
        static final StreamCodec<RegistryFriendlyByteBuf, LockedTask> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, LockedTask::id, ByteBufCodecs.STRING_UTF8, LockedTask::title,
            ByteBufCodecs.VAR_INT, LockedTask::needsLevel, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), LockedTask::after, LockedTask::new);
    }

    /** {@code next} is the standing the next level takes, or 0 at the last one. {@code needs} is empty for a trader who answers. {@code refill} is in seconds. */
    public record Trader(Identifier id, int level, long standing, int next, String needs, int needsLevel, int refill, List<Offer> offers, List<Good> goods, List<Task> tasks, Policy policy, List<LockedTask> locked) {
        static final StreamCodec<RegistryFriendlyByteBuf, Trader> CODEC = StreamCodec.composite(Identifier.STREAM_CODEC, Trader::id, ByteBufCodecs.VAR_INT, Trader::level,
            ByteBufCodecs.VAR_LONG, Trader::standing, ByteBufCodecs.VAR_INT, Trader::next, ByteBufCodecs.STRING_UTF8, Trader::needs, ByteBufCodecs.VAR_INT, Trader::needsLevel,
            ByteBufCodecs.VAR_INT, Trader::refill, Offer.CODEC.apply(ByteBufCodecs.list()), Trader::offers, Good.CODEC.apply(ByteBufCodecs.list()), Trader::goods, Task.CODEC.apply(ByteBufCodecs.list()), Trader::tasks, Policy.CODEC, Trader::policy,
            LockedTask.CODEC.apply(ByteBufCodecs.list()), Trader::locked, Trader::new);

        public boolean answers() {
            return needs.isEmpty();
        }
    }

    public static final Type<TradePayload> TYPE = new Type<>(Ids.id("trade"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TradePayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.idMapper(i -> State.values()[Math.floorMod(i, State.values().length)], State::ordinal), TradePayload::state, ByteBufCodecs.VAR_INT, TradePayload::revision,
        ByteBufCodecs.STRING_UTF8, TradePayload::problem, ByteBufCodecs.VAR_LONG, TradePayload::money, ByteBufCodecs.VAR_INT, TradePayload::orders, ByteBufCodecs.VAR_INT, TradePayload::seconds,
        Slot.CODEC.apply(ByteBufCodecs.list()), TradePayload::slots, Trader.CODEC.apply(ByteBufCodecs.list()), TradePayload::traders, TradePayload::new);

    static TradePayload close() {
        return new TradePayload(State.CLOSE, 0, "", 0, 0, 0, List.of(), List.of());
    }

    @Override
    public Type<TradePayload> type() {
        return TYPE;
    }
}
