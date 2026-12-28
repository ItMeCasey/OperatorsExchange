package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload; // core-bypass: the payload type BarelyCorePayloads takes
import net.minecraft.resources.Identifier;

/** A player accepts a task from a trader or hands it in. */
// core-bypass: the payload type BarelyCorePayloads takes
public record TaskPayload(int revision, String trader, String task, int choice, Action action) implements CustomPacketPayload {
    public enum Action {
        ACCEPT, HAND_IN
    }

    public static final Type<TaskPayload> TYPE = new Type<>(Ids.id("task"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TaskPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, TaskPayload::revision,
        ByteBufCodecs.stringUtf8(256), TaskPayload::trader,
        ByteBufCodecs.stringUtf8(256), TaskPayload::task,
        ByteBufCodecs.VAR_INT, TaskPayload::choice,
        ByteBufCodecs.idMapper(i -> {
            Action[] values = Action.values();
            if (i < 0 || i >= values.length) {
                throw new IllegalArgumentException("Invalid TaskPayload action ordinal: " + i);
            }
            return values[i];
        }, Action::ordinal), TaskPayload::action,
        TaskPayload::new);

    /** Accepts an available task from a trader so it begins tracking progress. */
    public static TaskPayload accept(int revision, Identifier trader, String task) {
        return new TaskPayload(revision, trader.toString(), task, 0, Action.ACCEPT);
    }

    /** {@code choice} is which of the rewards to pick from, or 0 when there is nothing to pick. */
    public static TaskPayload handIn(int revision, Identifier trader, String task, int choice) {
        return new TaskPayload(revision, trader.toString(), task, choice, Action.HAND_IN);
    }

    @Override
    public Type<TaskPayload> type() {
        return TYPE;
    }
}
