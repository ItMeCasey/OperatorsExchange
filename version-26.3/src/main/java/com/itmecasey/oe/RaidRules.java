package com.itmecasey.oe;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * A Raid world of Operator's Theater plays as an extraction game: nothing of vanilla's is sold, and no loot turns up in vanilla's chests or on its
 * mobs. Every other world is as if Theater were not there.
 */
public final class RaidRules {
    private static final Logger LOG = LogUtils.getLogger();
    private static final @Nullable MethodHandle IS = find();

    private RaidRules() {
    }

    private static @Nullable MethodHandle find() {
        if (!BarelyCoreMods.isLoaded("ot")) {
            return null;
        }
        try {
            return MethodHandles.publicLookup().findStatic(Class.forName("com.itmecasey.ot.RaidWorld"), "is", MethodType.methodType(boolean.class, MinecraftServer.class));
        } catch (ReflectiveOperationException e) {
            // from before there were Raid worlds: there is none
            return null;
        }
    }

    public static boolean in(MinecraftServer server) {
        if (IS == null) {
            return false;
        }
        try {
            return (boolean) IS.invokeExact(server);
        } catch (Throwable e) {
            LOG.error("Operator's Theater does not say whether this is a Raid world", e);
            return false;
        }
    }

    public static boolean vanilla(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("minecraft");
    }
}
