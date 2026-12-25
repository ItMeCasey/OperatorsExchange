package com.itmecasey.oe.recipe;

import com.itmecasey.oe.Ids;
import com.itmecasey.oe.OeConfig;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

/** A shaped recipe that only works while the radio does. */
public record RadioRecipe(ShapedRecipe recipe) implements CraftingRecipe {
    public static final RecipeSerializer<RadioRecipe> SERIALIZER = new RecipeSerializer<>(
        ShapedRecipe.MAP_CODEC.xmap(RadioRecipe::new, RadioRecipe::recipe), ShapedRecipe.STREAM_CODEC.map(RadioRecipe::new, RadioRecipe::recipe));

    /** In the recipe book only while it works. */
    public static void show(ServerPlayer player) {
        player.level().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Ids.id("radio"))).ifPresent(recipe -> {
            if (OeConfig.radioWorks()) {
                player.awardRecipes(List.of(recipe));
            } else {
                player.resetRecipes(List.of(recipe));
            }
        });
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return OeConfig.radioWorks() && recipe.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return recipe.assemble(input);
    }

    @Override
    public boolean showNotification() {
        return recipe.showNotification();
    }

    @Override
    public String group() {
        return recipe.group();
    }

    @Override
    public CraftingBookCategory category() {
        return recipe.category();
    }

    @Override
    public RecipeSerializer<RadioRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public PlacementInfo placementInfo() {
        return recipe.placementInfo();
    }

    /** Asked while the server starts, before there is a config. */
    @Override
    public List<RecipeDisplay> display() {
        return recipe.display();
    }
}
