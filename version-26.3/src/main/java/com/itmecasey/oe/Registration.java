package com.itmecasey.oe;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations.Entry;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import com.itmecasey.oe.deal.Kits;
import com.itmecasey.oe.recipe.LootEnabled;
import com.itmecasey.oe.recipe.RadioRecipe;
import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Names what there is to register, and only touches {@link OeContent} once the registries ask for it. */
final class Registration {
    private Registration() {
    }

    static void init() {
        BarelyCoreRegistrations.registerAll(Registries.DATA_COMPONENT_TYPE, List.of(new Entry<DataComponentType<?>>(ModInfo.ID, "kit", key -> Kits.MARK)));
        BarelyCoreRegistrations.registerAll(Registries.BLOCK, Arrays.stream(OeContent.BlockName.values())
            .map(name -> new Entry<Block>(ModInfo.ID, name.name().toLowerCase(Locale.ROOT), key -> OeContent.block(name))).toList());
        BarelyCoreRegistrations.registerAll(Registries.BLOCK, Catalog.findBlocks().stream().map(kind -> new Entry<Block>(ModInfo.ID, kind, key -> OeContent.FINDS.get(kind))).toList());
        BarelyCoreRegistrations.registerAll(Registries.ENTITY_TYPE, List.of(new Entry<EntityType<?>>(ModInfo.ID, "find", key -> OeContent.FIND), new Entry<EntityType<?>>(ModInfo.ID, "searched", key -> OeContent.SEARCHED)));
        BarelyCoreRegistrations.registerAll(Registries.ITEM, Stream.of(Catalog.MONEY.keySet().stream(), Catalog.LOOT.keySet().stream(), Stream.of("radio", "telephone", "shelf"), Catalog.findBlocks().stream())
            .flatMap(names -> names).map(name -> new Entry<Item>(ModInfo.ID, name, key -> OeContent.ITEMS.get(name))).toList());
        BarelyCoreRegistrations.registerAll(Registries.BLOCK_ENTITY_TYPE, List.of(
            new Entry<BlockEntityType<?>>(ModInfo.ID, "shelf", key -> OeContent.shelfType()),
            new Entry<BlockEntityType<?>>(ModInfo.ID, "crate", key -> OeContent.crateType()),
            new Entry<BlockEntityType<?>>(ModInfo.ID, "find", key -> OeContent.findType())));
        BarelyCoreRegistrations.registerAll(Registries.RECIPE_SERIALIZER, List.of(new Entry<RecipeSerializer<?>>(ModInfo.ID, "radio", key -> RadioRecipe.SERIALIZER)));
        BarelyCoreRegistrations.registerAll(Registries.LOOT_CONDITION_TYPE, List.of(new Entry<MapCodec<? extends LootItemCondition>>(ModInfo.ID, "loot_enabled", key -> LootEnabled.CODEC)));
        BarelyCoreTabs.register(ModInfo.ID, "main", Component.translatable("itemGroup.oe"), () -> OeContent.ITEMS.get("radio"), output -> {
            output.accept(OeContent.ITEMS.get("radio"));
            output.accept(OeContent.ITEMS.get("telephone"));
            output.accept(OeContent.ITEMS.get("shelf"));
            OeContent.ITEMS.forEach((name, item) -> {
                if (!name.equals("radio") && !name.equals("telephone") && !name.equals("shelf")) {
                    output.accept(item);
                }
            });
        });
    }
}
