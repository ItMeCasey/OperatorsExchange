package com.itmecasey.oe.deal;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** What Operator's Theater's skills do to prices, and what its statistics are told of trading and searching. Without Theater, or with one from before it had them, nothing. */
public final class TheaterSkills {
    static final String BUY = "exchange.buy_price";
    static final String SELL = "exchange.sell_price";
    private static final Logger LOG = LogUtils.getLogger();
    private static @Nullable MethodHandle bonus;
    private static @Nullable MethodHandle addStat;
    private static @Nullable MethodHandle train;

    private TheaterSkills() {
    }

    /** Once, while the mods load: says which effects this mod carries out, so that the skills for them are shown. */
    public static void init() {
        if (!BarelyCoreMods.isLoaded("ot")) {
            return;
        }
        try {
            Class<?> theater = Class.forName("com.itmecasey.ot.api.Theater");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            MethodHandle provides = lookup.findStatic(theater, "provides", MethodType.methodType(void.class, String.class));
            bonus = lookup.findStatic(theater, "bonus", MethodType.methodType(double.class, MinecraftServer.class, UUID.class, String.class));
            addStat = lookup.findStatic(theater, "addStat", MethodType.methodType(void.class, UUID.class, String.class, double.class));
            train = lookup.findStatic(theater, "train", MethodType.methodType(void.class, MinecraftServer.class, UUID.class, String.class, double.class));
            provides.invoke(BUY);
            provides.invoke(SELL);
        } catch (ReflectiveOperationException e) {
            // from before there were skills
        } catch (Throwable e) {
            LOG.error("Operator's Theater's skills cannot be used", e);
        }
    }

    /** Theater counts what is looked into during a raid. It cannot see this mod's containers, which are none to the game. */
    public static void searched(UUID player) {
        if (Zones.inRaid(player)) {
            addStat(player, "searched.containers", 1);
        }
    }

    static boolean trains() {
        return train != null;
    }

    static void train(MinecraftServer server, UUID player, String skill, int xp) {
        if (train == null) {
            return;
        }
        try {
            train.invoke(server, player, skill, (double) xp);
        } catch (Throwable e) {
            LOG.error("Operator's Theater does not train {}", skill, e);
        }
    }

    static double bonus(MinecraftServer server, UUID player, String effect) {
        if (bonus == null) {
            return 0;
        }
        try {
            return Math.max(0, (double) bonus.invoke(server, player, effect));
        } catch (Throwable e) {
            LOG.error("Operator's Theater does not say what {} is", effect, e);
            return 0;
        }
    }

    static void addStat(UUID player, String key, long amount) {
        if (addStat == null || amount <= 0) {
            return;
        }
        try {
            addStat.invoke(player, key, (double) amount);
        } catch (Throwable e) {
            LOG.error("Operator's Theater does not count {}", key, e);
        }
    }
}
