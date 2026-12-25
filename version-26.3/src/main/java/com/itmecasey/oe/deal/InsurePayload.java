package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload; // core-bypass: the payload type BarelyCorePayloads takes
import net.minecraft.resources.Identifier;

/** A player insures the items in these inventory slots, or with none takes back what has been returned. */
// core-bypass: the payload type BarelyCorePayloads takes
public record InsurePayload(int revision, String trader, List<Integer> slots) implements CustomPacketPayload {
    public static final Type<InsurePayload> TYPE = new Type<>(Ids.id("insure"));
    public static final StreamCodec<RegistryFriendlyByteBuf, InsurePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, InsurePayload::revision,
        ByteBufCodecs.stringUtf8(256), InsurePayload::trader, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), InsurePayload::slots, InsurePayload::new);

    public static InsurePayload with(int revision, Identifier trader, List<Integer> slots) {
        return new InsurePayload(revision, trader.toString(), slots);
    }

    @Override
    public Type<InsurePayload> type() {
        return TYPE;
    }
}
