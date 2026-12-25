package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.Dropdown;
import com.itmecasey.barelycore.api.client.widget.NumberStepper;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.find.FindBlockEntity;
import com.itmecasey.oe.find.SetupMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** For map makers. */
final class SetupScreen extends CoreContainerScreen<SetupMenu> {
    private static final int WIDTH = 200;
    private static final int FIELD = 100;
    private static final int FIRST = 24;
    private static final int SECOND = 48;
    private static final Component PLACE = Component.translatable("gui.oe.place");
    private static final Component REFILL = Component.translatable("gui.oe.refill_minutes");

    SetupScreen(SetupMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, 76);
    }

    @Override
    protected void initWidgets() {
        List<Component> places = new ArrayList<>(List.of(Component.translatable("gui.oe.no_place")));
        Catalog.PLACES.forEach(place -> places.add(Component.translatable("place.oe." + place)));
        int left = panelLeft() + WIDTH - 8 - FIELD;
        addRenderableWidget(new NumberStepper(left, panelTop() + SECOND, FIELD, 0, FindBlockEntity.MOST_MINUTES, () -> menu.minutes, minutes -> {
            int step = Minecraft.getInstance().hasShiftDown() ? 10 : 1;
            menu.minutes = Math.clamp(menu.minutes + (long) (minutes - menu.minutes) * step, 0, FindBlockEntity.MOST_MINUTES);
            sendButton(SetupMenu.MINUTES + menu.minutes);
        }, REFILL));
        addRenderableWidget(new Dropdown(left, panelTop() + FIRST, FIELD, places, () -> menu.place, place -> {
            menu.place = place;
            sendButton(place);
        }, PLACE));
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        super.drawLabels(canvas, mouseX, mouseY);
        canvas.text(PLACE, 8, FIRST + 4, canvas.color(Color.TEXT));
        canvas.text(REFILL, 8, SECOND + 4, canvas.color(Color.TEXT));
    }
}
