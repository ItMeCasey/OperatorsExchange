package com.itmecasey.oe.find;

import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.OeContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Not a container itself, so that hoppers and other mods cannot empty it without a search. */
public final class FindBlockEntity extends BlockEntity {
    public static final int MOST_MINUTES = 1440;
    /** Ticks until it is tried again when somebody is searching. */
    private static final int BUSY = 200;

    private Cache cache;
    /** After how many minutes there is something new in it, counted from the first search. 0: never. */
    private int refillMinutes;
    private long refillAt;

    public FindBlockEntity(BlockPos pos, BlockState state) {
        super(OeContent.findType(), pos, state);
        use(new Cache(state.getBlock() instanceof FindBlock block ? block.kind() : "", ""));
    }

    private void use(Cache cache) {
        this.cache = cache;
        cache.changed = this::setChanged;
    }

    public Cache cache() {
        return cache;
    }

    public int refillMinutes() {
        return refillMinutes;
    }

    /** From a map maker or a raid. Whatever was in it is gone. */
    public void set(String place, int minutes) {
        refillMinutes = Math.clamp(minutes, 0, MOST_MINUTES);
        refillAt = 0;
        cache.reset(Catalog.PLACES.contains(place) ? place : "");
        show(false);
    }

    void search(ServerPlayer player) {
        if (level instanceof ServerLevel server && !player.isSpectator()) {
            Searches.open(player, getBlockState().getBlock().getName(), cache, worldPosition, this::near, first -> {
                show(true);
                if (first && refillMinutes > 0) {
                    refillAt = server.getGameTime() + refillMinutes * 1200L;
                    server.scheduleTick(worldPosition, getBlockState().getBlock(), refillMinutes * 1200);
                    setChanged();
                }
            });
        }
    }

    void setUp(ServerPlayer player) {
        Searches.SETUP.open(player, getBlockState().getBlock().getName(), new SetupMenu.Now(cache.place(), refillMinutes), (id, inventory, who) -> SetupMenu.of(id, this));
    }

    boolean near(Player player) {
        return !isRemoved() && Container.stillValidBlockEntity(this, player);
    }

    void refill() {
        if (level instanceof ServerLevel server && refillAt > 0 && server.getGameTime() >= refillAt) {
            if (cache.searched()) {
                server.scheduleTick(worldPosition, getBlockState().getBlock(), BUSY);
            } else {
                set(cache.place(), refillMinutes);
            }
        }
    }

    private void show(boolean open) {
        if (level != null && !level.isClientSide() && getBlockState().getValue(FindBlock.OPEN) != open) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(FindBlock.OPEN, open));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("cache", Cache.CODEC, cache);
        output.putInt("refill_minutes", refillMinutes);
        output.putLong("refill_at", refillAt);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.read("cache", Cache.CODEC).ifPresent(this::use);
        refillMinutes = input.getIntOr("refill_minutes", 0);
        refillAt = input.getLongOr("refill_at", 0);
    }
}
