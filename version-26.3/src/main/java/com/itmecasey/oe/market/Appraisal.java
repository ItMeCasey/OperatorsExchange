package com.itmecasey.oe.market;

import com.itmecasey.oe.deal.Kits;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What one piece of a stack is worth. Operator's Armory's guns and armor are worth what their parts are worth, each less the more it is worn.
 * Their data is read by name, so that this mod runs without Armory. A bag that still has things in it is worth nothing, so that nobody sells those by mistake. The rounds in a gun or magazine are worth what they are in a box. What came from a free kit is worth nothing, on a gun as well.
 */
public final class Appraisal {
    private static final String PARTS = "oa:parts";
    private static final String MARKS = "oa:marks";
    private static final String STATE = "oa:state";
    private static final String WEAR = "oa:wear";
    private static final String ROUNDS = "oa:rounds";
    private static final String KIT = "oe:kit";
    private static final List<String> CONTENTS = List.of("minecraft:container", "minecraft:bundle_contents");

    private Appraisal() {
    }

    public static double value(Market market, ItemStack stack, HolderLookup.Provider registries) {
        Market.Value own = market.value(stack);
        if (own == null || Kits.marked(stack)) {
            return 0;
        }
        double worn = stack.isDamageableItem() ? 1 - (double) stack.getDamageValue() / stack.getMaxDamage() : 1;
        DataComponentPatch patch = stack.getComponentsPatch();
        if (patch.isEmpty()) {
            return own.value() * worn;
        }
        CompoundTag data = DataComponentPatch.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), patch).result().filter(CompoundTag.class::isInstance).map(CompoundTag.class::cast).orElse(null);
        if (data == null || holding(data)) {
            return 0;
        }
        CompoundTag state = data.getCompoundOrEmpty(STATE);
        worn *= left(state.getFloatOr("wear", 0));
        if (own.full() > 0) {
            return own.value() * worn * rounds(data, own.full());
        }
        CompoundTag marks = data.getCompoundOrEmpty(MARKS);
        double sum = own.value() * left(data.getFloatOr(WEAR, 0));
        return worn * (sum + parts(market, data.getCompoundOrEmpty(PARTS), marks, "")) + rounds(market, data.get(ROUNDS)) + rounds(market, state.get("rounds")) + round(market, state.getStringOr("chamber", ""));
    }

    private static double rounds(Market market, @Nullable Tag runs) {
        double sum = 0;
        if (runs instanceof ListTag list) {
            for (Tag run : list) {
                sum += run instanceof CompoundTag one ? round(market, one.getStringOr("round", "")) * one.getIntOr("count", 1) : 0;
            }
        }
        return sum;
    }

    /** Loose rounds have no value of their own, because one is worth less than a coin; the box of the same name has. */
    private static double round(Market market, String round) {
        Identifier id = Identifier.tryParse(round);
        Market.Value box = id == null || !id.getPath().startsWith("round_") ? null : market.values().get(id.withPath("box_" + id.getPath().substring("round_".length())));
        return box == null || box.full() == 0 ? 0 : box.value() / box.full();
    }

    private static double parts(Market market, CompoundTag parts, CompoundTag marks, String path) {
        double sum = 0;
        for (String socket : parts.keySet()) {
            CompoundTag part = parts.getCompoundOrEmpty(socket);
            Identifier id = Identifier.tryParse(part.getStringOr("part", ""));
            Market.Value value = id == null ? null : market.values().get(id);
            CompoundTag mark = marks.getCompoundOrEmpty(path + socket);
            sum += value == null || mark.contains(KIT) ? 0 : value.value() * left(mark.getFloatOr(WEAR, 0));
            sum += parts(market, part.getCompoundOrEmpty("parts"), marks, path + socket + "/");
        }
        return sum;
    }

    private static double left(float wear) {
        return Math.clamp(1 - wear, 0, 1);
    }

    /** A box that was not touched is full. */
    private static double rounds(CompoundTag data, int full) {
        if (data.contains("!" + ROUNDS)) {
            return 0;
        }
        if (!(data.get(ROUNDS) instanceof ListTag runs)) {
            return 1;
        }
        int sum = 0;
        for (Tag run : runs) {
            sum += run instanceof CompoundTag one ? one.getIntOr("count", 1) : 0;
        }
        return Math.clamp((double) sum / full, 0, 1);
    }

    private static boolean holding(Tag tag) {
        if (tag instanceof CompoundTag map) {
            for (String key : map.keySet()) {
                Tag inside = map.get(key);
                if (CONTENTS.contains(key) && inside instanceof ListTag list && !list.isEmpty() || holding(inside)) {
                    return true;
                }
            }
        } else if (tag instanceof ListTag list) {
            return list.stream().anyMatch(Appraisal::holding);
        }
        return false;
    }

    public static String key(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
