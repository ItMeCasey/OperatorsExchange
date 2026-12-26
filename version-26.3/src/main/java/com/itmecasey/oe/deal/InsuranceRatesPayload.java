package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import com.itmecasey.oe.trade.InsuranceQuote;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload; // core-bypass: the payload type BarelyCorePayloads takes
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Synced snapshot of which traders offer insurance to this player, their rates/return times, and base values of insurable items. */
// core-bypass: the payload type BarelyCorePayloads takes
public record InsuranceRatesPayload(boolean enabled, double priceFactor, List<Option> traders, Map<Identifier, Double> values) implements CustomPacketPayload {
    public record Option(Identifier id, double rate, int returnMinutes) {
        static final StreamCodec<RegistryFriendlyByteBuf, Option> CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, Option::id,
            ByteBufCodecs.DOUBLE, Option::rate,
            ByteBufCodecs.VAR_INT, Option::returnMinutes,
            Option::new);
    }

    public static final Type<InsuranceRatesPayload> TYPE = new Type<>(Ids.id("insurance_rates"));
    public static final StreamCodec<RegistryFriendlyByteBuf, InsuranceRatesPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, InsuranceRatesPayload::enabled,
        ByteBufCodecs.DOUBLE, InsuranceRatesPayload::priceFactor,
        Option.CODEC.apply(ByteBufCodecs.list()), InsuranceRatesPayload::traders,
        ByteBufCodecs.map(HashMap::new, Identifier.STREAM_CODEC, ByteBufCodecs.DOUBLE), InsuranceRatesPayload::values,
        InsuranceRatesPayload::new);

    public static final InsuranceRatesPayload EMPTY = new InsuranceRatesPayload(false, 1.0, List.of(), Map.of());
    private static volatile InsuranceRatesPayload current = EMPTY;

    public static void receive(InsuranceRatesPayload payload) {
        current = payload;
    }

    public static InsuranceRatesPayload current() {
        return current;
    }

    /** Client-side price estimate matching the server's formula for un-damaged base items. Server recomputes authoritatively. */
    public int estimate(ItemStack stack, Option trader) {
        if (!enabled || stack.isEmpty() || Kits.marked(stack)) {
            return 0;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Double base = values.get(id);
        if (base == null || base <= 0) {
            return 0;
        }
        double worn = stack.isDamageableItem() ? 1.0 - (double) stack.getDamageValue() / stack.getMaxDamage() : 1.0;
        return InsuranceQuote.price(base * worn, trader.rate(), priceFactor);
    }

    public static InsuranceRatesPayload build(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (!Insurance.available() || !OeConfig.insurance.get()) {
            return EMPTY;
        }
        Market market = MarketLoader.get(server);
        Ledgers ledgers = Ledgers.of(server);
        List<Option> traders = new ArrayList<>();
        for (Market.Trader trader : market.traders()) {
            if (trader.insurance() > 0 && Trading.answers(ledgers, market, player.getUUID(), trader)) {
                traders.add(new Option(trader.id(), trader.insurance(), trader.insuranceMinutes()));
            }
        }
        if (traders.isEmpty()) {
            return EMPTY;
        }
        Map<Identifier, Double> values = new HashMap<>();
        market.values().forEach((id, entry) -> {
            if (entry.value() > 0 && entry.full() == 0) {
                BuiltInRegistries.ITEM.getOptional(id).ifPresent(item -> {
                    if (item.getDefaultMaxStackSize() == 1) {
                        values.put(id, entry.value());
                    }
                });
            }
        });
        return new InsuranceRatesPayload(true, OeConfig.buyPrices() * OeConfig.insurancePriceFactor.get(), traders, values);
    }

    @Override
    public Type<InsuranceRatesPayload> type() {
        return TYPE;
    }
}
