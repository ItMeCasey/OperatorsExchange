package com.itmecasey.oe.find;

import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.Ids;
import com.itmecasey.oe.OeConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws what is in a container or lies around, all of it from loot tables. */
public final class Finds {
    private Finds() {
    }

    /** What is its own, what Operator's Armory adds, some of what fits the place, and money. */
    public static List<ItemStack> draw(ServerLevel level, String kind, String place, BlockPos pos, @Nullable ServerPlayer player) {
        List<ItemStack> out = new ArrayList<>();
        // a multiplier of 2.5 is twice over and, half the time, once more; of 0.5 it is half the time once
        double factor = OeConfig.lootFactor.get();
        for (int times = (int) factor + (level.getRandom().nextFloat() < factor - (int) factor ? 1 : 0); times > 0; times--) {
            draw(level, kind, place, pos, player, out);
        }
        out.removeIf(ItemStack::isEmpty);
        return out;
    }

    private static void draw(ServerLevel level, String kind, String place, BlockPos pos, @Nullable ServerPlayer player, List<ItemStack> out) {
        Vec3 at = Vec3.atCenterOf(pos);
        roll(level, Ids.id("container/" + kind), at, player, out);
        roll(level, Ids.id("container/armory/" + kind), at, player, out);
        Catalog.Find find = Catalog.FINDS.get(kind);
        if (find != null) {
            for (int left = level.getRandom().nextIntBetweenInclusive(find.leastFromPlace(), find.mostFromPlace()); left > 0 && !place.isEmpty(); left--) {
                roll(level, Ids.id("places/" + place), at, player, out);
            }
            if (level.getRandom().nextFloat() < find.money() * OeConfig.moneyChanceFactor.get()) {
                int before = out.size();
                roll(level, Ids.id("container/money/" + kind), at, player, out);
                if (out.size() == before) {
                    roll(level, Ids.id("money/" + (place.isEmpty() ? "house" : place)), at, player, out);
                }
            }
        }
    }

    /** What lies on a floor or a table. */
    public static ItemStack loose(ServerLevel level, String place, Vec3 pos) {
        List<ItemStack> out = new ArrayList<>();
        if (level.getRandom().nextFloat() < OeConfig.looseLootFactor.get()) {
            roll(level, Ids.id("loose/" + place), pos, null, out);
        }
        return out.isEmpty() ? ItemStack.EMPTY : out.getFirst();
    }

    private static LootTable table(MinecraftServer server, Identifier table) {
        return server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, table));
    }

    public static boolean exists(MinecraftServer server, Identifier table) {
        return table(server, table) != LootTable.EMPTY;
    }

    /** A table that is not there gives nothing. */
    public static void roll(ServerLevel level, Identifier table, Vec3 pos, @Nullable ServerPlayer player, List<ItemStack> out) {
        LootParams.Builder params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, pos);
        if (player != null) {
            params.withLuck(player.getLuck()).withParameter(LootContextParams.THIS_ENTITY, player);
        }
        table(level.getServer(), table).getRandomItems(params.create(LootContextParamSets.CHEST), out::add);
    }
}
