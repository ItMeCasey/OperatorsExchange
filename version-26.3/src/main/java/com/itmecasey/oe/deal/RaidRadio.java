package com.itmecasey.oe.deal;

import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.RaidRules;
import java.util.List;
import net.minecraft.advancements.predicates.BlockPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.ItemStack;

/** Until the Safehouse has its telephone, a player of a Raid world, who can neither craft nor mine, is given a radio once. */
public final class RaidRadio {
    private RaidRadio() {
    }

    public static void give(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (!RaidRules.in(server) || Ledgers.of(server).hasRadio(player.getUUID())) {
            return;
        }
        Inventory inventory = player.getInventory();
        // the hotbar, because there may be no inventory besides it; with no room there, the next time
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (inventory.getItem(slot).isEmpty()) {
                ItemStack radio = new ItemStack(OeContent.ITEMS.get("radio"));
                // whoever plays a Raid world is in adventure mode, where only this lets it be put down
                radio.set(DataComponents.CAN_PLACE_ON, new AdventureModePredicate(List.of(BlockPredicate.Builder.block().build())));
                inventory.setItem(slot, radio);
                Ledgers.of(server).gaveRadio(player.getUUID());
                return;
            }
        }
    }
}
