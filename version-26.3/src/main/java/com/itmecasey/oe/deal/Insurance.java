package com.itmecasey.oe.deal;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.market.Appraisal;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.trade.InsuranceQuote;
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
    private static @Nullable Method insureTimed;
    private static @Nullable Method ready;
    private static @Nullable Method take;
    private static @Nullable Method worn;
    private static @Nullable Method insureWorn;
    private static @Nullable Method insureWornTimed;
    /** A worn rig or backpack is no inventory slot: it is this much more than its place in Theater's list of them. */
    static final int WORN = 1000;

    private Insurance() {
    }

    public static void init() {
        if (!BarelyCoreMods.isLoaded("ot")) {
            return;
        }
        Class<?> theater;
        try {
            theater = Class.forName("com.itmecasey.ot.api.Insurance");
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
            insureTimed = theater.getMethod("insure", ServerPlayer.class, ItemStack.class, int.class);
        } catch (ReflectiveOperationException e) {
            insureTimed = null;
        }
        try {
            worn = theater.getMethod("worn", ServerPlayer.class);
            insureWorn = theater.getMethod("insureWorn", ServerPlayer.class, int.class);
        } catch (ReflectiveOperationException e) {
            worn = null;
            LOG.info("This version of Operator's Theater cannot insure a worn rig or backpack");
            return;
        }
        try {
            insureWornTimed = theater.getMethod("insureWorn", ServerPlayer.class, int.class, int.class);
        } catch (ReflectiveOperationException e) {
            insureWornTimed = null;
        }
    }

    public static boolean available() {
        return insurable != null;
    }

    static boolean isInsurable(ItemStack stack) {
        if (insurable == null || stack.isEmpty()) {
            return false;
        }
        try {
            return (boolean) insurable.invoke(null, stack);
        } catch (ReflectiveOperationException e) {
            LOG.error("Operator's Theater did not answer whether an item is insurable", e);
            return false;
        }
    }

    static List<ItemStack> worn(ServerPlayer player) {
        if (worn == null) {
            return List.of();
        }
        try {
            return ((List<?>) worn.invoke(null, player)).stream().map(one -> ((ItemStack) one).copy()).toList();
        } catch (ReflectiveOperationException e) {
            LOG.error("Operator's Theater did not list worn gear", e);
            return List.of();
        }
    }

    static int quote(ServerPlayer player, Market market, Market.Trader trader, ItemStack stack) {
        if (!OeConfig.insurance.get() || trader.insurance() <= 0 || stack.isEmpty() || Kits.marked(stack) || !isInsurable(stack)) {
            return 0;
        }
        double value = Appraisal.value(market, stack, player.level().getServer().registryAccess()) * OeConfig.buyPrices();
        return InsuranceQuote.price(value, trader.insurance(), OeConfig.insurancePriceFactor.get());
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
                return new TradePayload.Policy(!returned.isEmpty(), trader.insuranceMinutes(), List.of(), returned);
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
            return new TradePayload.Policy(true, trader.insuranceMinutes(), items, returned);
        } catch (ReflectiveOperationException e) {
            LOG.error("Operator's Theater did not answer about insurance", e);
            return TradePayload.Policy.NONE;
        }
    }

    private static void offer(List<TradePayload.Cover> items, ServerPlayer player, Market market, Market.Trader trader, int slot, ItemStack stack) throws ReflectiveOperationException {
        double value = stack.isEmpty() || Kits.marked(stack) ? 0 : Appraisal.value(market, stack, player.level().getServer().registryAccess()) * OeConfig.buyPrices();
        if (InsuranceQuote.canOffer(stack.isEmpty(), Kits.marked(stack), insurable != null && (boolean) insurable.invoke(null, stack), value, trader.insurance())) {
            int price = InsuranceQuote.price(value, trader.insurance(), OeConfig.insurancePriceFactor.get());
            if (price > 0) {
                items.add(new TradePayload.Cover(slot, stack.copy(), price));
            }
        }
    }

    /** Insures what is in an inventory slot, or the worn piece at {@link #WORN} and on, using Theater's default delay. */
    static boolean insure(ServerPlayer player, int slot) {
        return insure(player, slot, 0);
    }

    /** Insures what is in an inventory slot, or the worn piece at {@link #WORN} and on, with a per-policy return delay when Theater supports it. */
    static boolean insure(ServerPlayer player, int slot, int minutes) {
        if (slot >= WORN) {
            return insureWornPiece(player, slot - WORN, minutes);
        }
        return insureStack(player, player.getInventory().getItem(slot), minutes);
    }

    static boolean insureStack(ServerPlayer player, ItemStack stack, int minutes) {
        try {
            if (minutes > 0 && insureTimed != null) {
                return (boolean) insureTimed.invoke(null, player, stack, minutes);
            }
            return insure != null && (boolean) insure.invoke(null, player, stack);
        } catch (ReflectiveOperationException e) {
            LOG.error("Operator's Theater did not insure an item", e);
            return false;
        }
    }

    static boolean insureWornPiece(ServerPlayer player, int index, int minutes) {
        try {
            if (minutes > 0 && insureWornTimed != null) {
                return (boolean) insureWornTimed.invoke(null, player, index, minutes);
            }
            return insureWorn != null && (boolean) insureWorn.invoke(null, player, index);
        } catch (ReflectiveOperationException e) {
            LOG.error("Operator's Theater did not insure a worn item", e);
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
