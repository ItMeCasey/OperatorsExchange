package com.itmecasey.oe.recipe;

import com.itmecasey.oe.OeConfig;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Whether the config lets loot turn up in the world. */
public final class LootEnabled implements LootItemCondition {
    public static final MapCodec<LootEnabled> CODEC = MapCodec.unit(new LootEnabled());

    private LootEnabled() {
    }

    @Override
    public MapCodec<LootEnabled> codec() {
        return CODEC;
    }

    @Override
    public boolean test(LootContext context) {
        return OeConfig.worldLoot.get();
    }
}
