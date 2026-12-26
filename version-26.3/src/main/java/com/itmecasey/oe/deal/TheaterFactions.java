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

/** Looks up a player's chosen faction from Operator's Theater without a hard dependency. */
public final class TheaterFactions {
    private static final Logger LOG = LogUtils.getLogger();
    private static boolean initialized;
    private static @Nullable MethodHandle getFactions;
    private static @Nullable MethodHandle factionOf;
    private static @Nullable MethodHandle factionId;

    private TheaterFactions() {
    }

    private static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        if (!BarelyCoreMods.isLoaded("ot")) {
            return;
        }
        try {
            Class<?> factionsClass = Class.forName("com.itmecasey.ot.faction.Factions");
            Class<?> factionClass = Class.forName("com.itmecasey.ot.faction.Faction");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            getFactions = lookup.findStatic(factionsClass, "get", MethodType.methodType(factionsClass, MinecraftServer.class));
            factionOf = lookup.findVirtual(factionsClass, "of", MethodType.methodType(factionClass, UUID.class));
            factionId = lookup.findVirtual(factionClass, "id", MethodType.methodType(String.class));
        } catch (ReflectiveOperationException e) {
            // older Theater build without factions
        }
    }

    /** Returns {@code "longstone"}, {@code "rubezh"}, {@code "kuroshio"}, or {@code null} if unset or Theater is absent. */
    public static @Nullable String of(MinecraftServer server, UUID player) {
        init();
        if (getFactions == null || factionOf == null || factionId == null) {
            return null;
        }
        try {
            Object factions = getFactions.invoke(server);
            Object faction = factionOf.invoke(factions, player);
            return faction == null ? null : (String) factionId.invoke(faction);
        } catch (Throwable e) {
            LOG.error("Operator's Theater faction lookup failed for {}", player, e);
            return null;
        }
    }
}
