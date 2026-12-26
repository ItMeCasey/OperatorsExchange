package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload; // core-bypass: the payload type BarelyCorePayloads takes

/** Insures a single slot from the player's currently open GearMenu with a specific trader. */
// core-bypass: the payload type BarelyCorePayloads takes
public record ContextInsurePayload(int containerId, int slotIndex, String trader) implements CustomPacketPayload {
    public static final Type<ContextInsurePayload> TYPE = new Type<>(Ids.id("insure_context"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ContextInsurePayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ContextInsurePayload::containerId,
        ByteBufCodecs.VAR_INT, ContextInsurePayload::slotIndex,
        ByteBufCodecs.stringUtf8(256), ContextInsurePayload::trader,
        ContextInsurePayload::new);

    @Override
    public Type<ContextInsurePayload> type() {
        return TYPE;
    }
}
