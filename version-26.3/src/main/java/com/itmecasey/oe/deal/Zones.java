package com.itmecasey.oe.deal;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.oe.Ids;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.dimension.DimensionType;
import org.slf4j.Logger;

/** Where nobody may trade: in a raid of Operator's Theater, and in dimensions other mods name in a tag. */
public final class Zones {
    public static final TagKey<DimensionType> NO_TRADING = TagKey.create(Registries.DIMENSION_TYPE, Ids.id("no_trading"));
    private static final Logger LOG = LogUtils.getLogger();
    private static final Predicate<UUID> IN_RAID = BarelyCoreMods.isLoaded("ot") ? theater() : player -> false;
    /** For the self test, which runs without Theater. */
    public static Predicate<ServerPlayer> alsoClosed = player -> false;

    private Zones() {
    }

    public static boolean inRaid(UUID player) {
        return IN_RAID.test(player);
    }

    public static boolean closed(ServerPlayer player) {
        return player.level().dimensionTypeRegistration().is(NO_TRADING) || IN_RAID.test(player.getUUID()) || alsoClosed.test(player);
    }

    /** When Theater cannot be asked nobody trades: a shut radio is better than an order in a raid. */
    private static Predicate<UUID> theater() {
        try {
            MethodHandle inRaid = MethodHandles.publicLookup().findStatic(Class.forName("com.itmecasey.ot.raid.RaidHost"), "inRaid", MethodType.methodType(boolean.class, UUID.class));
            return player -> {
                try {
                    return (boolean) inRaid.invokeExact(player);
                } catch (Throwable e) {
                    LOG.error("Operator's Theater does not say who is in a raid", e);
                    return true;
                }
            };
        } catch (ReflectiveOperationException e) {
            LOG.error("This version of Operator's Theater does not say who is in a raid, so nobody can trade", e);
            return player -> true;
        }
    }
}
