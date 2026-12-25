package com.itmecasey.oe.client;

import com.itmecasey.oe.block.RadioBlock;
import com.itmecasey.oe.find.FindEntity;
import com.itmecasey.oe.find.Searches;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.slf4j.Logger;

/** With a weapon of Operator's Armory in the hand the use button aims. This tells it that loot, furniture and the radio come first. */
final class WeaponUse {
    private static final Logger LOG = LogUtils.getLogger();

    private WeaponUse() {
    }

    static void init() {
        Predicate<HitResult> ours = WeaponUse::isOurs;
        try {
            MethodHandles.publicLookup().findStatic(Class.forName("com.itmecasey.oa.client.GunHands"), "usable", MethodType.methodType(void.class, Predicate.class)).invoke(ours);
        } catch (Throwable e) {
            LOG.warn("This version of Operator's Armory does not let anybody search furniture or take loot with a weapon in the hand", e);
        }
    }

    private static boolean isOurs(HitResult hit) {
        Minecraft minecraft = Minecraft.getInstance();
        return hit instanceof EntityHitResult entity && entity.getEntity() instanceof FindEntity
            || hit instanceof BlockHitResult block && !minecraft.player.isSecondaryUseActive() && (Searches.isFurniture(minecraft.level, block.getBlockPos()) || minecraft.level.getBlockState(block.getBlockPos()).getBlock() instanceof RadioBlock);
    }
}
