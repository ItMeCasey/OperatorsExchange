package com.itmecasey.oe.find;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.IntSupplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Where Operator's Armory has taken the inventory away, a search is shown beside what the player wears, on its screen instead of this mod's. With the inventory
 * there, this mod's window stays: the gear screen would hide it.
 */
public final class GearPanel {
    private static final Logger LOG = LogUtils.getLogger();
    /** The self test turns it off to look at this mod's own window. */
    public static boolean wanted = true;
    private static boolean looked;
    private static @Nullable MethodHandle open;
    private static @Nullable MethodHandle locked;

    private GearPanel() {
    }

    /** Null without Armory, or with one from before it had the panel. */
    private static @Nullable MethodHandle find() {
        if (!looked) {
            looked = true;
            if (BarelyCoreMods.isLoaded("oa")) {
                try {
                    locked = MethodHandles.publicLookup().findStatic(Class.forName("com.itmecasey.oa.item.Carry"), "locked", MethodType.methodType(boolean.class, Player.class));
                    open = MethodHandles.publicLookup().findStatic(Class.forName("com.itmecasey.oa.bench.GearMenu"), "open", MethodType.methodType(void.class,
                        ServerPlayer.class, Component.class, AbstractContainerMenu.class, IntSupplier.class, IntSupplier.class, IntSupplier.class));
                } catch (ReflectiveOperationException | LinkageError e) {
                    LOG.warn("This version of Operator's Armory cannot show a search beside the gear", e);
                }
            }
        }
        return wanted ? open : null;
    }

    static boolean shows(ServerPlayer player) {
        if (find() == null) {
            return false;
        }
        try {
            return (boolean) locked.invoke((Player) player);
        } catch (Throwable e) {
            throw new IllegalStateException("Operator's Armory could not say whether the inventory is locked", e);
        }
    }

    static void open(ServerPlayer player, Component title, SearchMenu search) {
        try {
            MethodHandle handle = find();
            IntSupplier known = search::found;
            handle.invoke(player, title, (AbstractContainerMenu) search, known, (IntSupplier) search::total, (IntSupplier) search::percent);
        } catch (Throwable e) {
            throw new IllegalStateException("Operator's Armory could not open its gear panel", e);
        }
    }
}
