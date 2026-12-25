package com.itmecasey.oe.neoforge.dev;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.oe.compat.Kind;
import java.util.List;

/** Development-only. Opens a category in whichever recipe viewer is installed; each one's classes are only touched when it is there. */
final class Viewers {
    private Viewers() {
    }

    static void open(Kind kind) {
        try {
            if (BarelyCoreMods.isLoaded("bei")) {
                Class.forName("com.itmecasey.bei.client.ViewerFacade").getMethod("showCategories", List.class).invoke(null, List.of(kind.id.toString()));
            } else if (BarelyCoreMods.isLoaded("jei")) {
                Jei.open(kind);
            } else if (BarelyCoreMods.isLoaded("roughlyenoughitems")) {
                Rei.open(kind);
            } else {
                System.out.println("OE-TOUR FAILED: no recipe viewer");
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            System.out.println("OE-TOUR FAILED: " + e);
        }
    }

    private static final class Jei {
        static void open(Kind kind) {
            ViewerJeiHook.runtime.getRecipesGui().showTypes(List.of(mezz.jei.api.recipe.types.IRecipeType.create(kind.id, com.itmecasey.oe.compat.Pages.Page.class)));
        }
    }

    private static final class Rei {
        static void open(Kind kind) {
            me.shedaniel.rei.api.client.view.ViewSearchBuilder.builder().addCategory(me.shedaniel.rei.api.common.category.CategoryIdentifier.of(kind.id)).open();
        }
    }
}
