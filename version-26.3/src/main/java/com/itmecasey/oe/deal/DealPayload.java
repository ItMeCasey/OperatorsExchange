package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload; // core-bypass: the payload type BarelyCorePayloads takes
import net.minecraft.resources.Identifier;

/** A deal with one trader: how many to sell from which slot, and how many of which good or swap to take. Without a trader the screen was closed. */
// core-bypass: the payload type BarelyCorePayloads takes
public record DealPayload(int revision, String trader, Map<Integer, Integer> sell, Map<String, Integer> take) implements CustomPacketPayload {
    public static final Type<DealPayload> TYPE = new Type<>(Ids.id("deal"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DealPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, DealPayload::revision, ByteBufCodecs.stringUtf8(256), DealPayload::trader,
        ByteBufCodecs.map(size -> new TreeMap<>(), ByteBufCodecs.VAR_INT, ByteBufCodecs.VAR_INT, 64), DealPayload::sell,
        ByteBufCodecs.map(size -> new TreeMap<>(), ByteBufCodecs.stringUtf8(256), ByteBufCodecs.VAR_INT, 512), DealPayload::take, DealPayload::new);

    public static DealPayload with(int revision, Identifier trader, Map<Integer, Integer> sell, Map<String, Integer> take) {
        return new DealPayload(revision, trader.toString(), sell, take);
    }

    public static DealPayload closed() {
        return new DealPayload(0, "", Map.of(), Map.of());
    }

    @Override
    public Type<DealPayload> type() {
        return TYPE;
    }
}
