package com.itmecasey.oe.block;

import com.itmecasey.oe.Catalog;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Two blocks wide and two high. PART is 1 for the right half as seen from the front, plus 2 for the upper one; part 0 has the pieces. */
public final class ShelfBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final int RIGHT = 1;
    private static final int UPPER = 2;
    private static final double DEPTH = 11;

    public ShelfBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, LIT);
    }

    /** From part 0 to this one. */
    private static BlockPos at(BlockPos base, Direction facing, int part) {
        BlockPos pos = (part & RIGHT) != 0 ? base.relative(facing.getCounterClockWise()) : base;
        return (part & UPPER) != 0 ? pos.above() : pos;
    }

    private static BlockPos base(BlockState state, BlockPos pos) {
        BlockPos low = (state.getValue(PART) & UPPER) != 0 ? pos.below() : pos;
        return (state.getValue(PART) & RIGHT) != 0 ? low.relative(state.getValue(FACING).getClockWise()) : low;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        for (int part = 1; part < 4; part++) {
            BlockPos pos = at(context.getClickedPos(), facing, part);
            if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).canBeReplaced(context)) {
                return null;
            }
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        // without telling the neighbors before all four stand, or the first ones would fall
        for (int part = 1; part < 4; part++) {
            level.setBlock(at(pos, state.getValue(FACING), part), state.setValue(PART, part), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (by instanceof Player player && !level.isClientSide() && level.getBlockEntity(pos) instanceof ShelfBlockEntity shelf) {
            shelf.own(player.getUUID(), player.getGameProfile().name());
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        int part = state.getValue(PART);
        Direction across = (part & RIGHT) != 0 ? state.getValue(FACING).getClockWise() : state.getValue(FACING).getCounterClockWise();
        Direction up = (part & UPPER) != 0 ? Direction.DOWN : Direction.UP;
        int other = side == across ? part ^ RIGHT : side == up ? part ^ UPPER : part;
        if (other != part && !(neighbor.is(this) && neighbor.getValue(PART) == other && neighbor.getValue(FACING) == state.getValue(FACING))) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
    }

    private static boolean guarded(BlockState state, BlockGetter level, BlockPos pos, @Nullable Player from) {
        return level.getBlockEntity(base(state, pos)) instanceof ShelfBlockEntity shelf && shelf.guards(from);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return guarded(state, level, pos, player) ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
        if (!guarded(state, level, pos, null)) {
            super.onExplosionHit(state, level, pos, explosion, onHit);
        }
    }

    /** In creative part 0 must go without its drop, or breaking another part would give the shelf back. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos base = base(state, pos);
        if (!level.isClientSide() && player.preventsBlockDrops() && !base.equals(pos) && level.getBlockState(base).is(this)) {
            level.setBlock(base, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    static void light(Level level, BlockPos base, BlockState state, boolean lit) {
        if (state.getValue(LIT) != lit) {
            for (int part = 0; part < 4; part++) {
                BlockPos pos = at(base, state.getValue(FACING), part);
                BlockState there = level.getBlockState(pos);
                if (there.is(state.getBlock())) {
                    level.setBlock(pos, there.setValue(LIT, lit), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        String piece = ShelfBlockEntity.piece(stack);
        if (piece == null) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide() && level.getBlockEntity(base(state, pos)) instanceof ShelfBlockEntity shelf) {
            shelf.put(player, piece, stack);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos base = base(state, pos);
        if (!level.isClientSide() && level.getBlockEntity(base) instanceof ShelfBlockEntity shelf) {
            shelf.take(player, nearest(shelf, state.getValue(FACING), hit.getLocation().subtract(Vec3.atLowerCornerOf(base))));
        }
        return InteractionResult.SUCCESS;
    }

    /** The piece that stands where was clicked, if one is near. */
    private static @Nullable String nearest(ShelfBlockEntity shelf, Direction facing, Vec3 hit) {
        Vec3 right = facing.getCounterClockWise().getUnitVec3();
        double across = hit.subtract(.5, 0, .5).dot(right) + .5;
        String best = null;
        double most = .35;
        for (String piece : shelf.pieces().keySet()) {
            Vec3 foot = Catalog.SHELF.get(piece).foot();
            double far = Math.hypot(foot.x - across, foot.y + .2 - hit.y);
            if (far < most) {
                most = far;
                best = piece;
            }
        }
        return best;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new ShelfBlockEntity(pos, state) : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> box(0, 0, 0, 16, 16, DEPTH);
            case NORTH -> box(0, 0, 16 - DEPTH, 16, 16, 16);
            case EAST -> box(0, 0, 0, DEPTH, 16, 16);
            default -> box(16 - DEPTH, 0, 0, 16, 16, 16);
        };
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** A mirror swaps left and right, so the halves trade places. */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return mirror == Mirror.NONE ? state : state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(PART, state.getValue(PART) ^ RIGHT);
    }
}
