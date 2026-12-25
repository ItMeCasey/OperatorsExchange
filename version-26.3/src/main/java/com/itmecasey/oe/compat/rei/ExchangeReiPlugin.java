package com.itmecasey.oe.compat.rei;

import com.itmecasey.oe.compat.Kind;
import com.itmecasey.oe.compat.Pages;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.entry.EntryStack;
import net.minecraft.world.item.ItemStack;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;

/** REI: trading, selling and what can be found. Each loader has a small class with REI's annotation. */
public class ExchangeReiPlugin implements REIClientPlugin {
    private static CategoryIdentifier<PageDisplay> id(Kind kind) {
        return CategoryIdentifier.of(kind.id);
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        for (Kind kind : Kind.values()) {
            registry.add(new Category(kind));
            registry.configure(id(kind), config -> config.addWorkstations(EntryStacks.of(kind.station())));
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        // asked every time somebody looks, so pages that arrive or change later are there too
        for (Kind kind : Kind.values()) {
            registry.registerDisplayGenerator(id(kind), new Live(kind));
        }
    }

    private record Live(Kind kind) implements DynamicDisplayGenerator<PageDisplay> {
        private Optional<List<PageDisplay>> matching(Predicate<Pages.Page> wanted) {
            List<PageDisplay> found = Pages.of(kind).stream().filter(wanted).map(page -> new PageDisplay(kind, page)).toList();
            return found.isEmpty() ? Optional.empty() : Optional.of(found);
        }

        private static boolean has(EntryStack<?> entry, Stream<ItemStack> stacks) {
            return entry.getValue() instanceof ItemStack wanted && stacks.anyMatch(stack -> ItemStack.isSameItem(stack, wanted));
        }

        @Override
        public Optional<List<PageDisplay>> getRecipeFor(EntryStack<?> entry) {
            return matching(page -> has(entry, page.outputs().stream()));
        }

        @Override
        public Optional<List<PageDisplay>> getUsageFor(EntryStack<?> entry) {
            return entry.getValue() instanceof ItemStack wanted && ItemStack.isSameItem(wanted, kind.station()) ? matching(page -> true) : matching(page -> has(entry, page.inputs().stream().flatMap(List::stream)));
        }

        @Override
        public Optional<List<PageDisplay>> generate(ViewSearchBuilder builder) {
            return builder.getCategories().contains(id(kind)) && builder.getRecipesFor().isEmpty() && builder.getUsagesFor().isEmpty() ? matching(page -> true) : Optional.empty();
        }
    }

    /** One recipe as REI sees it. */
    static final class PageDisplay extends BasicDisplay {
        /** These displays never travel, so the serializer only exists because REI asks every display for one. */
        private static final DisplaySerializer<PageDisplay> SERIALIZER = DisplaySerializer.of(
                MapCodec.unit(() -> {
                    throw new UnsupportedOperationException("client-side only");
                }),
                StreamCodec.of((buf, display) -> {
                    throw new UnsupportedOperationException("client-side only");
                }, buf -> {
                    throw new UnsupportedOperationException("client-side only");
                }),
                false);

        private final Kind kind;
        private final Pages.Page page;

        PageDisplay(Kind kind, Pages.Page page) {
            super(page.inputs().stream().map(EntryIngredients::ofItemStacks).toList(), page.outputs().stream().map(EntryIngredients::of).toList(), Optional.of(page.id()));
            this.kind = kind;
            this.page = page;
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return id(kind);
        }

        @Override
        public DisplaySerializer<? extends PageDisplay> getSerializer() {
            return SERIALIZER;
        }
    }

    private record Category(Kind kind) implements DisplayCategory<PageDisplay> {
        @Override
        public CategoryIdentifier<? extends PageDisplay> getCategoryIdentifier() {
            return id(kind);
        }

        @Override
        public Component getTitle() {
            return kind.title();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(kind.station());
        }

        @Override
        public int getDisplayHeight() {
            return kind.height() + 8;
        }

        @Override
        public int getDisplayWidth(PageDisplay display) {
            return kind.width() + 8;
        }

        @Override
        public List<Widget> setupDisplay(PageDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int x = bounds.x + 5;
            int y = bounds.y + 5;
            List<EntryIngredient> inputs = display.getInputEntries();
            for (int i = 0; i < inputs.size() && i < kind.inputs; i++) {
                widgets.add(Widgets.createSlot(new Point(x + kind.inputX(i), y + kind.inputY(i))).entries(inputs.get(i)).markInput());
            }
            if (kind.inputs > 0) {
                widgets.add(Widgets.createArrow(new Point(x + kind.arrowX(), y + kind.outputY(0))));
            }
            List<EntryIngredient> outputs = display.getOutputEntries();
            for (int i = 0; i < outputs.size() && i < kind.outputs; i++) {
                widgets.add(Widgets.createSlot(new Point(x + kind.outputX(i), y + kind.outputY(i))).entries(outputs.get(i)).markOutput());
            }
            for (int i = 0; i < display.page.lines().size(); i++) {
                widgets.add(Widgets.createLabel(new Point(x + 2, y + kind.lineY(i)), display.page.lines().get(i)).leftAligned().noShadow().color(0xFF808080, 0xFFBBBBBB));
            }
            return widgets;
        }
    }
}
