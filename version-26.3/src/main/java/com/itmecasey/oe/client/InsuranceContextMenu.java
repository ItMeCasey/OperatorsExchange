package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.oe.Ids;
import com.itmecasey.oe.deal.ContextInsurePayload;
import com.itmecasey.oe.deal.InsuranceRatesPayload;
import com.itmecasey.oe.deal.Kits;
import com.itmecasey.oe.trade.InsuranceQuote;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** Registers per-trader Insure actions in Operator's Armory's right-click item context menu via reflection. */
final class InsuranceContextMenu {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String GEAR_OWN = "com.itmecasey.oa.bench.GearMenu$Own";
    private static final int SECURE_PLACE = 2;

    private static @Nullable Method inRaidMethod;
    private static @Nullable Method insurableMethod;

    private InsuranceContextMenu() {
    }

    static void init() {
        try {
            inRaidMethod = Class.forName("com.itmecasey.ot.client.RaidView").getMethod("inRaid");
            insurableMethod = Class.forName("com.itmecasey.ot.api.Insurance").getMethod("insurable", ItemStack.class);
        } catch (ReflectiveOperationException e) {
            LOG.warn("This Operator's Theater does not expose RaidView.inRaid or Insurance.insurable for context menu insurance", e);
            return;
        }
        try {
            Class<?> itemMenus = Class.forName("com.itmecasey.oa.api.client.ItemMenus");
            Class<?> contextType = Class.forName("com.itmecasey.oa.api.client.ItemMenus$Context");
            Class<?> providerType = Class.forName("com.itmecasey.oa.api.client.ItemMenus$Provider");
            Class<?> actionType = Class.forName("com.itmecasey.oa.api.client.ItemMenus$Action");
            Method getSlot = contextType.getMethod("slot");
            Method getStack = contextType.getMethod("stack");
            Method getContainerId = contextType.getMethod("containerId");
            Method getSlotIndex = contextType.getMethod("slotIndex");
            Constructor<?> actionCtor = actionType.getConstructor(Identifier.class, Component.class, boolean.class, Consumer.class);
            Identifier id = Ids.id("insure");

            Object provider = Proxy.newProxyInstance(providerType.getClassLoader(), new Class<?>[] {providerType}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "actions" -> {
                        return actions(args[0], getSlot, getStack, getContainerId, getSlotIndex, actionCtor);
                    }
                    case "hashCode" -> {
                        return System.identityHashCode(proxy);
                    }
                    case "equals" -> {
                        return proxy == args[0];
                    }
                    case "toString" -> {
                        return "oe insure menu";
                    }
                    default -> {
                        return null;
                    }
                }
            });
            itemMenus.getMethod("register", Identifier.class, int.class, providerType)
                .invoke(null, id, 110, provider);
        } catch (ReflectiveOperationException e) {
            LOG.warn("This Operator's Armory has no item context menu for Insure", e);
        }
    }

    private static List<Object> actions(
        Object ctx,
        Method getSlot,
        Method getStack,
        Method getContainerId,
        Method getSlotIndex,
        Constructor<?> actionCtor
    ) {
        InsuranceRatesPayload rates = InsuranceRatesPayload.current();
        if (!rates.enabled() || rates.traders().isEmpty() || inRaid()) {
            return List.of();
        }
        try {
            Slot slot = (Slot) getSlot.invoke(ctx);
            ItemStack stack = (ItemStack) getStack.invoke(ctx);
            if (stack.isEmpty() || Kits.marked(stack) || !owned(slot) || carrying(slot) == SECURE_PLACE || !insurable(stack)) {
                return List.of();
            }
            int containerId = (int) getContainerId.invoke(ctx);
            int slotIndex = (int) getSlotIndex.invoke(ctx);
            List<Object> out = new ArrayList<>();
            for (InsuranceRatesPayload.Option trader : rates.traders()) {
                int price = rates.estimate(stack, trader);
                if (price <= 0) {
                    continue;
                }
                Component traderName = TradeScreen.name(trader.id());
                String eta = InsuranceQuote.formatMinutes(trader.returnMinutes());
                Component label = !eta.isEmpty()
                    ? Component.translatable("gui.oe.menu.insure", traderName, TradeScreen.number(price), eta)
                    : Component.translatable("gui.oe.menu.insure_no_time", traderName, TradeScreen.number(price));
                Identifier actionId = Ids.id("insure/" + trader.id().getNamespace() + "_" + trader.id().getPath());
                String traderId = trader.id().toString();
                Consumer<Object> onClick = ignored -> BarelyCorePayloads.sendToServer(new ContextInsurePayload(containerId, slotIndex, traderId));
                out.add(actionCtor.newInstance(actionId, label, true, onClick));
            }
            return out;
        } catch (ReflectiveOperationException e) {
            LOG.warn("Failed to build Insure context menu actions", e);
            return List.of();
        }
    }

    private static boolean inRaid() {
        try {
            return inRaidMethod == null || (boolean) inRaidMethod.invoke(null);
        } catch (ReflectiveOperationException e) {
            return true;
        }
    }

    private static boolean insurable(ItemStack stack) {
        try {
            return insurableMethod != null && (boolean) insurableMethod.invoke(null, stack);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static boolean owned(Slot slot) {
        return slot.container instanceof Inventory || slot.getClass().getName().equals(GEAR_OWN);
    }

    private static int carrying(Slot slot) {
        if (!slot.getClass().getName().equals(GEAR_OWN)) {
            return -1;
        }
        try {
            return (int) slot.getClass().getMethod("carrying").invoke(slot);
        } catch (ReflectiveOperationException e) {
            return -1;
        }
    }
}
