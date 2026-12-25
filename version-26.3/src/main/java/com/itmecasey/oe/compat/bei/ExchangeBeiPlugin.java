package com.itmecasey.oe.compat.bei;

import com.itmecasey.bei.api.BeiPlugin;
import com.itmecasey.bei.api.CardPainter;
import com.itmecasey.bei.api.CustomRecipe;
import com.itmecasey.bei.api.IBeiPlugin;
import com.itmecasey.bei.api.ICategoryRegistration;
import com.itmecasey.bei.api.IRecipeRegistration;
import com.itmecasey.bei.api.RecipeCategory;
import com.itmecasey.oe.compat.Kind;
import com.itmecasey.oe.compat.Pages;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Barely Enough Items finds this class by its annotation, so only BEI loads it. */
@BeiPlugin
public class ExchangeBeiPlugin implements IBeiPlugin {
    private final Map<Kind, RecipeCategory> categories = new EnumMap<>(Kind.class);

    /** BEI's published API has no way to ask for its recipes again, so this asks BEI itself, by name. */
    private static void rebuild() {
        if (Minecraft.getInstance().level != null) {
            try {
                Class.forName("com.itmecasey.bei.index.RecipeIndex").getMethod("buildLocal").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("this version of BEI cannot be asked for its recipes again", e);
            }
        }
    }

    @Override
    public void registerCategories(ICategoryRegistration registration) {
        for (Kind kind : Kind.values()) {
            RecipeCategory.Builder builder = RecipeCategory.builder(kind.id).title(kind.title()).station(kind.station()).size(kind.width(), kind.height());
            for (int i = 0; i < kind.inputs; i++) {
                builder.input(kind.inputX(i), kind.inputY(i));
            }
            for (int i = 0; i < kind.outputs; i++) {
                builder.output(kind.outputX(i), kind.outputY(i));
            }
            CardPainter text = (g, recipe, mouseX, mouseY) -> {
                if (recipe.data() instanceof Pages.Page page) {
                    int line = 0;
                    for (Component one : page.lines()) {
                        g.text(Minecraft.getInstance().font, one, 2, kind.lineY(line++), 0xFF808080, false);
                    }
                }
            };
            RecipeCategory category = builder.painter(text).build();
            categories.put(kind, category);
            registration.register(category);
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Pages.onChange("BEI", ExchangeBeiPlugin::rebuild);
        categories.forEach((kind, category) -> {
            for (Pages.Page page : Pages.of(kind)) {
                CustomRecipe.Builder builder = CustomRecipe.builder().id(page.id().toString());
                for (int i = 0; i < kind.inputs; i++) {
                    if (i < page.inputs().size()) {
                        builder.input(page.inputs().get(i));
                    } else {
                        builder.emptyInput();
                    }
                }
                page.outputs().forEach(builder::output);
                registration.add(category, builder.data(page).build());
            }
        });
    }
}
