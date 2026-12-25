package com.itmecasey.oe.find;

import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.deal.RaidMark;
import com.itmecasey.oe.deal.TheaterSkills;
import com.itmecasey.oe.deal.Zones;
import com.itmecasey.oe.market.Lenient;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import com.itmecasey.oe.script.ScriptEvents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * What is in one thing that can be searched. It is drawn when somebody opens it for the first time. From then on one after another comes to light while
 * somebody searches, and what is found is there for everybody.
 */
public final class Cache {
    private record Shown(int slot, ItemStack stack) {
        static final Codec<Shown> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("slot").forGetter(Shown::slot), ItemStack.CODEC.fieldOf("item").forGetter(Shown::stack)).apply(i, Shown::new));
    }

    public static final Codec<Cache> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("kind").forGetter(cache -> cache.kind),
        Codec.STRING.optionalFieldOf("place", "").forGetter(cache -> cache.place),
        Codec.BOOL.optionalFieldOf("filled", false).forGetter(cache -> cache.filled),
        Codec.INT.optionalFieldOf("found", 0).forGetter(cache -> cache.found),
        Lenient.list(Shown.CODEC).optionalFieldOf("items", List.of()).forGetter(Cache::shown),
        Lenient.list(ItemStack.CODEC).optionalFieldOf("hidden", List.of()).forGetter(cache -> cache.hidden)
    ).apply(i, Cache::new));

    private final String kind;
    private String place;
    private boolean filled;
    /** How many came to light, taken or not. The next one goes into the slot with this number. */
    private int found;
    private final List<ItemStack> hidden;
    private final SimpleContainer items;
    private int searchers;
    /** Who has looked into it since it was last filled, for the statistics. */
    private final Set<UUID> lookers = new HashSet<>();
    /** Goes up with every reset, which ends the searches before it. */
    private int round;
    private int progress;
    private long lastTick;
    private boolean loading;
    /** Called when there is something to save. */
    Runnable changed = () -> {
    };

    public Cache(String kind, String place) {
        this(kind, place, false, 0, List.of(), List.of());
    }

    private Cache(String kind, String place, boolean filled, int found, List<Shown> shown, List<ItemStack> hidden) {
        this.kind = kind;
        this.place = place;
        this.filled = filled;
        this.found = found;
        this.hidden = new ArrayList<>(hidden);
        this.items = new SimpleContainer(slots(kind)) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (!loading) {
                    changed.run();
                }
            }
        };
        loading = true;
        shown.stream().filter(one -> one.slot >= 0 && one.slot < items.getContainerSize()).forEach(one -> items.setItem(one.slot, one.stack.copy()));
        loading = false;
    }

    static int slots(String kind) {
        Catalog.Find find = Catalog.FINDS.get(kind);
        return find == null ? 9 : find.slots();
    }

    private List<Shown> shown() {
        List<Shown> out = new ArrayList<>();
        for (int slot = 0; slot < items.getContainerSize(); slot++) {
            if (!items.getItem(slot).isEmpty()) {
                out.add(new Shown(slot, items.getItem(slot).copy()));
            }
        }
        return out;
    }

    public String kind() {
        return kind;
    }

    public String place() {
        return place;
    }

    public boolean filled() {
        return filled;
    }

    public int found() {
        return found;
    }

    /** How many there were in it. */
    public int total() {
        return found + hidden.size();
    }

    public SimpleContainer items() {
        return items;
    }

    int round() {
        return round;
    }

    public boolean searched() {
        return searchers > 0;
    }

    /** How far the search for the next one is, from 0 to 100. */
    int percent(ServerLevel level) {
        return hidden.isEmpty() ? 0 : Math.min(100, progress * 100 / Math.max(1, ticks(level, hidden.getFirst())));
    }

    /** The next one to open it finds other things. */
    public void reset(String place) {
        this.place = place;
        round++;
        filled = false;
        found = 0;
        progress = 0;
        hidden.clear();
        lookers.clear();
        items.clearContent();
        changed.run();
    }

    /** Returns whether it was opened for the first time. */
    boolean open(ServerLevel level, BlockPos pos, ServerPlayer player) {
        boolean first = !filled;
        if (first) {
            fill(level, pos, player);
        }
        // a container of the game at this place is counted by Theater itself
        if (lookers.add(player.getUUID()) && !(level.getBlockEntity(pos) instanceof Container)) {
            TheaterSkills.searched(player.getUUID());
        }
        if (searchers++ == 0) {
            sound(level, pos, true);
        }
        return first;
    }

    void close(ServerLevel level, BlockPos pos) {
        if (searchers > 0 && --searchers == 0) {
            progress = 0;
            sound(level, pos, false);
        }
    }

    private void fill(ServerLevel level, BlockPos pos, ServerPlayer player) {
        filled = true;
        found = 0;
        hidden.clear();
        List<ItemStack> all = Finds.draw(level, kind, place, pos, player);
        if (Zones.inRaid(player.getUUID())) {
            all.forEach(RaidMark::on);
        }
        Collections.shuffle(all, new Random(level.getRandom().nextLong()));
        hidden.addAll(all.subList(0, Math.min(all.size(), items.getContainerSize())));
        changed.run();
    }

    /** Several searchers do not find things any faster. */
    void search(ServerLevel level, BlockPos pos, String searcher) {
        long now = level.getGameTime();
        if (now == lastTick || hidden.isEmpty()) {
            return;
        }
        lastTick = now;
        if (progress++ % 14 == 0) {
            level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, .35F, .8F + level.getRandom().nextFloat() * .3F);
        }
        while (!hidden.isEmpty() && progress >= ticks(level, hidden.getFirst())) {
            progress = 0;
            ItemStack next = hidden.removeFirst();
            String item = BuiltInRegistries.ITEM.getKey(next.getItem()).toString();
            int count = next.getCount();
            items.setItem(found++, next);
            ScriptEvents.fire("found", searcher, kind, item, count, 0);
            level.playSound(null, pos, SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.BLOCKS, .5F, .9F + level.getRandom().nextFloat() * .2F);
        }
    }

    static int ticks(ServerLevel level, ItemStack stack) {
        Market.Value value = MarketLoader.get(level.getServer()).values().get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        int ticks = switch (value != null ? value.rarity() : OeContent.MONEY.contains(stack.getItem()) ? "" : "gear") {
            case "uncommon" -> 20;
            case "gear" -> 24;
            case "rare" -> 32;
            case "epic" -> 48;
            default -> 12;
        };
        return (int) Math.round(ticks * OeConfig.searchTime.get());
    }

    private void sound(ServerLevel level, BlockPos pos, boolean opening) {
        SoundEvent sound = switch (Catalog.FINDS.containsKey(kind) ? Catalog.FINDS.get(kind).sound() : "") {
            case "metal" -> opening ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE;
            case "wood" -> opening ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE;
            default -> opening ? SoundEvents.BUNDLE_DROP_CONTENTS : SoundEvents.BUNDLE_INSERT_FAIL;
        };
        level.playSound(null, pos, sound, SoundSource.BLOCKS, .5F, .9F + level.getRandom().nextFloat() * .1F);
    }
}
