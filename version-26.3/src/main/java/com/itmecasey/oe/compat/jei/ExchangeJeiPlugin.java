package com.itmecasey.oe.compat.jei;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.oe.Ids;
import com.itmecasey.oe.compat.Kind;
import com.itmecasey.oe.compat.Pages;
import java.util.EnumMap;
import java.util.List;
import mezz.jei.api.runtime.IJeiRuntime;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** JEI finds this class by its annotation. BEI runs JEI plugins too and has its own plugin here, so with BEI only the subtypes are registered. */
@JeiPlugin
public class ExchangeJeiPlugin implements IModPlugin {
    private static final Map<Kind, IRecipeType<Pages.Page>> TYPES = new EnumMap<>(Kind.class);

    static {
        for (Kind kind : Kind.values()) {
            TYPES.put(kind, IRecipeType.create(kind.id, Pages.Page.class));
        }
    }

    private static boolean bei() {
        return BarelyCoreMods.isLoaded("bei");
    }

    @Override
    public Identifier getPluginUid() {
        return Ids.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (!bei()) {
            for (Kind kind : Kind.values()) {
                registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper(), kind));
            }
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!bei()) {
            TYPES.forEach((kind, type) -> registration.addRecipes(type, Pages.of(kind)));
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        if (bei()) {
            return;
        }
        Map<Kind, List<Pages.Page>> shown = new EnumMap<>(Kind.class);
        TYPES.keySet().forEach(kind -> shown.put(kind, Pages.of(kind)));
        Pages.onChange("JEI", () -> TYPES.forEach((kind, type) -> {
            runtime.getRecipeManager().hideRecipes(type, shown.get(kind));
            shown.put(kind, Pages.of(kind));
            runtime.getRecipeManager().addRecipes(type, shown.get(kind));
        }));
    }

    @Override
    public void onRuntimeUnavailable() {
        Pages.onChange("JEI", () -> {
        });
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!bei()) {
            TYPES.forEach((kind, type) -> registration.addCraftingStation(type, kind.station().getItem()));
        }
    }

    private static final class Category implements IRecipeCategory<Pages.Page> {
        private final Kind kind;
        private final IDrawable icon;

        Category(IGuiHelper gui, Kind kind) {
            this.kind = kind;
            this.icon = gui.createDrawableItemStack(kind.station());
        }

        @Override
        public IRecipeType<Pages.Page> getRecipeType() {
            return TYPES.get(kind);
        }

        @Override
        public Component getTitle() {
            return kind.title();
        }

        @Override
        public int getWidth() {
            return kind.width();
        }

        @Override
        public int getHeight() {
            return kind.height();
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Pages.Page page, IFocusGroup focuses) {
            for (int i = 0; i < page.inputs().size() && i < kind.inputs; i++) {
                builder.addInputSlot(kind.inputX(i) + 1, kind.inputY(i) + 1).setStandardSlotBackground().addItemStacks(page.inputs().get(i));
            }
            for (int i = 0; i < page.outputs().size() && i < kind.outputs; i++) {
                builder.addOutputSlot(kind.outputX(i) + 1, kind.outputY(i) + 1).setStandardSlotBackground().add(page.outputs().get(i));
            }
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, Pages.Page page, IFocusGroup focuses) {
            if (kind.inputs > 0) {
                builder.addRecipeArrowWidget().setPosition(kind.arrowX(), kind.outputY(0));
            }
        }

        @Override
        public void draw(Pages.Page page, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
            for (int i = 0; i < page.lines().size(); i++) {
                graphics.text(Minecraft.getInstance().font, page.lines().get(i), 2, kind.lineY(i), 0xFF808080, false);
            }
        }

        @Override
        public Identifier getIdentifier(Pages.Page page) {
            return page.id();
        }
    }
}
