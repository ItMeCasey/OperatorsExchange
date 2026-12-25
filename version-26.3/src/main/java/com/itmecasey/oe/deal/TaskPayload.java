package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload; // core-bypass: the payload type BarelyCorePayloads takes
import net.minecraft.resources.Identifier;

/** A player hands a task in to a trader. */
// core-bypass: the payload type BarelyCorePayloads takes
public record TaskPayload(int revision, String trader, String task, int choice) implements CustomPacketPayload {
    public static final Type<TaskPayload> TYPE = new Type<>(Ids.id("task"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TaskPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, TaskPayload::revision, ByteBufCodecs.stringUtf8(256), TaskPayload::trader,
        ByteBufCodecs.stringUtf8(256), TaskPayload::task, ByteBufCodecs.VAR_INT, TaskPayload::choice, TaskPayload::new);

    /** {@code choice} is which of the rewards to pick from, or 0 when there is nothing to pick. */
    public static TaskPayload with(int revision, Identifier trader, String task, int choice) {
        return new TaskPayload(revision, trader.toString(), task, choice);
    }

    @Override
    public Type<TaskPayload> type() {
        return TYPE;
    }
}
