package com.itmecasey.oe.deal;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** Operator's Theater's mark on what was found in a raid. Theater leaves money as it is. */
public final class RaidMark {
    private static final Logger LOG = LogUtils.getLogger();
    private static final @Nullable MethodHandle MARK = find();

    private RaidMark() {
    }

    private static @Nullable MethodHandle find() {
        if (!BarelyCoreMods.isLoaded("ot")) {
            return null;
        }
        try {
            return MethodHandles.publicLookup().findStatic(Class.forName("com.itmecasey.ot.raid.FoundInRaid"), "mark", MethodType.methodType(ItemStack.class, ItemStack.class));
        } catch (ReflectiveOperationException e) {
            LOG.error("This version of Operator's Theater cannot mark what is found in a raid", e);
            return null;
        }
    }

    /** Marks the stack itself. */
    public static void on(ItemStack stack) {
        if (MARK == null) {
            return;
        }
        try {
            MARK.invoke(stack);
        } catch (Throwable e) {
            LOG.error("Operator's Theater did not mark {}", stack, e);
        }
    }
}
