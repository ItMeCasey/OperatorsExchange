package com.itmecasey.oe.deal;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.market.Appraisal;
import com.itmecasey.oe.market.Market;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** The counter for Operator's Theater's insurance: Theater keeps the books and returns the gear, a trader sells the policy and hands the gear over. */
public final class Insurance {
    private static final Logger LOG = LogUtils.getLogger();
    private static @Nullable Method insurable;
    private static @Nullable Method insure;
    private static @Nullable Method ready;
    private static @Nullable Method take;
    private static @Nullable Method worn;
    private static @Nullable Method insureWorn;
    /** A worn rig or backpack is no inventory slot: it is this much more than its place in Theater's list of them. */
    static final int WORN = 1000;

    private Insurance() {
    }

    public static void init() {
        if (!BarelyCoreMods.isLoaded("ot")) {
            return;
        }
        try {
            Class<?> theater = Class.forName("com.itmecasey.ot.api.Insurance");
            insurable = theater.getMethod("insurable", ItemStack.class);
            insure = theater.getMethod("insure", ServerPlayer.class, ItemStack.class);
            ready = theater.getMethod("ready", ServerPlayer.class);
            take = theater.getMethod("take", ServerPlayer.class);
            theater.getMethod("provider").invoke(null);
        } catch (ReflectiveOperationException e) {
            // an older Theater: no trader sells insurance then
            insurable = null;
            LOG.info("This version of Operator's Theater has no insurance for traders to sell");
            return;
        }
        try {
            Class<?> theater = Class.forName("com.itmecasey.ot.api.Insurance");
            worn = theater.getMethod("worn", ServerPlayer.class);
            insureWorn = theater.getMethod("insureWorn", ServerPlayer.class, int.class);
        } catch (ReflectiveOperationException e) {
            worn = null;
            LOG.info("This version of Operator's Theater cannot insure a worn rig or backpack");
        }
    }

    static TradePayload.Policy view(ServerPlayer player, Market market, Market.Trader trader) {
        if (insurable == null || trader.insurance() <= 0) {
            return TradePayload.Policy.NONE;
        }
        try {
            List<TradePayload.Cover> items = new ArrayList<>();
            Inventory inventory = player.getInventory();
            List<ItemStack> returned = ((List<?>) ready.invoke(null, player)).stream().map(one -> ((ItemStack) one).copy()).toList();
            // switched off, what has already come back is still handed over
            if (!OeConfig.insurance.get()) {
                return new TradePayload.Policy(!returned.isEmpty(), List.of(), returned);
            }
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                offer(items, player, market, trader, slot, inventory.getItem(slot));
            }
            if (worn != null) {
                List<?> pieces = (List<?>) worn.invoke(null, player);
                for (int i = 0; i < pieces.size(); i++) {
                    offer(items, player, market, trader, WORN + i, (ItemStack) pieces.get(i));
                }
            }
            return new TradePayload.Policy(true, items, returned);
        } catch (ReflectiveOperationException e) {
            LOG.error("Operator's Theater did not answer about insurance", e);
            return TradePayload.Policy.NONE;
        }
    }

    private static void offer(List<TradePayload.Cover> items, ServerPlayer player, Market market, Market.Trader trader, int slot, ItemStack stack) throws ReflectiveOperationException {
        double value = stack.isEmpty() || Kits.marked(stack) ? 0 : Appraisal.value(market, stack, player.level().getServer().registryAccess()) * OeConfig.buyPrices();
        if (value > 0 && insurable != null && (boolean) insurable.invoke(null, stack)) {
            items.add(new TradePayload.Cover(slot, stack.copy(), (int) Math.max(1, Math.round(value * trader.insurance() * OeConfig.insurancePriceFactor.get()))));
        }
    }

    /** Insures what is in an inventory slot, or the worn piece at {@link #WORN} and on. */
    static boolean insure(ServerPlayer player, int slot) {
        try {
            if (slot >= WORN) {
                return insureWorn != null && (boolean) insureWorn.invoke(null, player, slot - WORN);
            }
            return insure != null && (boolean) insure.invoke(null, player, player.getInventory().getItem(slot));
        } catch (ReflectiveOperationException e) {
            LOG.error("Operator's Theater did not insure an item", e);
            return false;
        }
    }

    static void collect(ServerPlayer player, Market.Trader trader) {
        if (take == null || trader.insurance() <= 0) {
            return;
        }
        try {
            for (Object one : (List<?>) take.invoke(null, player)) {
                player.getInventory().placeItemBackInInventory(((ItemStack) one).copy(), Prediction.SERVER_ONLY);
            }
        } catch (ReflectiveOperationException e) {
            LOG.error("Operator's Theater did not hand over returned gear", e);
        }
    }
}
