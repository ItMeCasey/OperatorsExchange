package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.oe.find.SearchMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** What is found comes to light slot by slot. */
final class SearchScreen extends CoreContainerScreen<SearchMenu> {
    private static final int SLOT = 16;

    SearchScreen(SearchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, SearchMenu.inventoryTop(menu.slotCount()) + 83);
    }

    @Override
    protected void drawOver(Canvas canvas, int mouseX, int mouseY) {
        if (menu.total() == 0) {
            Component empty = Component.translatable("gui.oe.empty");
            canvas.text(empty, (imageWidth - canvas.textWidth(empty)) / 2, (SearchMenu.TOP + SearchMenu.inventoryTop(menu.slotCount()) - 14) / 2 - 5, canvas.color(Color.TEXT));
        }
        for (int i = menu.found(); i < Math.min(menu.total(), menu.slotCount()); i++) {
            Slot slot = menu.slots.get(i);
            boolean now = i == menu.found();
            canvas.fill(slot.x, slot.y, slot.x + SLOT, slot.y + SLOT, canvas.color(Color.BUTTON));
            canvas.glyphIn(now ? Glyph.SEARCH : Glyph.QUESTION, slot.x, slot.y, SLOT, SLOT, canvas.color(now ? Color.TEXT : Color.TEXT_MUTED));
            if (now) {
                canvas.fill(slot.x, slot.y + SLOT - 2, slot.x + SLOT * menu.percent() / 100, slot.y + SLOT, canvas.color(Color.ACCENT));
            }
        }
    }
}
