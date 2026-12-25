package com.itmecasey.oe.find;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Invisible: marks a piece of a map's own furniture as something to search and holds what is in it. An entity, because a raid's copy of the map is thrown
 * away with its entities, so nothing is left behind for the next raid. Clients know it too, or using the furniture would also use what is in the hand.
 */
public final class SearchedEntity extends Entity {
    /** No piece of furniture is longer. */
    private static final int REACH = 9;

    private Cache cache = new Cache("drawers", "");

    public SearchedEntity(EntityType<? extends SearchedEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public Cache cache() {
        return cache;
    }

    public void set(Cache cache) {
        this.cache = cache;
    }

    /** The one whose furniture has a part at this position. */
    static @Nullable SearchedEntity at(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return null;
        }
        int part = part(state);
        SearchedEntity best = null;
        for (SearchedEntity one : level.getEntitiesOfClass(SearchedEntity.class, new AABB(pos).inflate(part == 0 ? 0 : REACH), Entity::isAlive)) {
            BlockPos base = one.blockPosition();
            if (belongs(level.getBlockState(base), base, state, part, pos) && (best == null || base.distSqr(pos) < best.blockPosition().distSqr(pos))) {
                best = one;
            }
        }
        return best;
    }

    private static int part(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals("part") && property instanceof IntegerProperty part) {
                return state.getValue(part);
            }
        }
        return 0;
    }

    /** Operator's Theater numbers the parts of large furniture from the front left one, to the right, then to the back, then up. How large it is it does not say. */
    private static boolean belongs(BlockState first, BlockPos base, BlockState state, int part, BlockPos pos) {
        if (base.equals(pos)) {
            return part == 0;
        }
        if (part == 0 || first.getBlock() != state.getBlock() || !first.hasProperty(BlockStateProperties.HORIZONTAL_FACING) || part(first) != 0
            || first.getValue(BlockStateProperties.HORIZONTAL_FACING) != state.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
            return false;
        }
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos way = pos.subtract(base);
        int right = along(way, facing.getClockWise());
        int back = along(way, facing.getOpposite());
        int up = way.getY();
        if (right < 0 || back < 0 || up < 0) {
            return false;
        }
        for (int width = right + 1; width <= REACH; width++) {
            for (int length = back + 1; length <= REACH; length++) {
                if (right + back * width + up * width * length == part) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int along(BlockPos way, Direction direction) {
        return way.getX() * direction.getStepX() + way.getZ() * direction.getStepZ();
    }

    void search(ServerPlayer player, BlockPos clicked) {
        Searches.open(player, Searches.title(cache.kind()), cache, clicked, who -> !isRemoved() && who.isAlive() && who.isWithinBlockInteractionRange(clicked, 4) && at(level(), clicked) == this, first -> {
        });
    }

    @Override
    public void tick() {
        // it belongs to its block
        if (!level().isClientSide() && tickCount % 20 == 0 && level().getBlockState(blockPosition()).isAir()) {
            discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE_ENTITY;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.read("cache", Cache.CODEC).ifPresent(this::set);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.store("cache", Cache.CODEC, cache);
    }
}
