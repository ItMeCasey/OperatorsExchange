package com.itmecasey.oe;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.oe.block.CrateBlock;
import com.itmecasey.oe.block.CrateBlockEntity;
import com.itmecasey.oe.block.RadioBlock;
import com.itmecasey.oe.block.ShelfBlock;
import com.itmecasey.oe.block.ShelfBlockEntity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Blocks and items. Loading this class makes them, which only works while the registries are open: see {@link Registration}. */
public final class OeContent {
    public static final RadioBlock RADIO = new RadioBlock(block("radio").strength(2.5F, 6).sound(SoundType.METAL).noOcclusion().randomTicks().pushReaction(PushReaction.IMMOVEABLE));
    public static final ShelfBlock SHELF = new ShelfBlock(block("shelf").strength(2.5F, 3).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
        .lightLevel(state -> state.getValue(ShelfBlock.LIT) ? 10 : 0));
    public static final CrateBlock CRATE = new CrateBlock(block("crate").strength(-1, 3_600_000).sound(SoundType.WOOD).noOcclusion().noLootTable().pushReaction(PushReaction.IMMOVEABLE));

    /** From the smallest to the largest. */
    public static final List<Item> MONEY = new ArrayList<>();
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static BlockEntityType<ShelfBlockEntity> shelfType;
    private static BlockEntityType<CrateBlockEntity> crateType;

    static {
        Catalog.MONEY.forEach((id, stack) -> {
            Item item = new MoneyItem(item(id).stacksTo(stack), MONEY.size());
            MONEY.add(item);
            ITEMS.put(id, item);
        });
        Catalog.LOOT.forEach((id, loot) -> ITEMS.put(id, new Item(item(id).stacksTo(loot.stack()).rarity(Rarity.valueOf(loot.rarity().toUpperCase(Locale.ROOT))))));
        ITEMS.put("radio", new BlockItem(RADIO, item("radio").useBlockDescriptionPrefix()));
        ITEMS.put("shelf", new BlockItem(SHELF, item("shelf").useBlockDescriptionPrefix()));
    }

    private OeContent() {
    }

    private static BlockBehaviour.Properties block(String name) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, Ids.id(name)));
    }

    private static Item.Properties item(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Ids.id(name)));
    }

    static Block block(BlockName name) {
        return switch (name) {
            case RADIO -> RADIO;
            case SHELF -> SHELF;
            case CRATE -> CRATE;
        };
    }

    enum BlockName {
        RADIO, SHELF, CRATE
    }

    public static BlockEntityType<ShelfBlockEntity> shelfType() {
        if (shelfType == null) {
            shelfType = BarelyCoreRegistrations.blockEntityType(ShelfBlockEntity::new, SHELF);
        }
        return shelfType;
    }

    public static BlockEntityType<CrateBlockEntity> crateType() {
        if (crateType == null) {
            crateType = BarelyCoreRegistrations.blockEntityType(CrateBlockEntity::new, CRATE);
        }
        return crateType;
    }
}
