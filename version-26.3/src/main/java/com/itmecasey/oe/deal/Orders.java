package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.block.CrateBlock;
import com.itmecasey.oe.block.CrateBlockEntity;
import com.itmecasey.oe.market.Lenient;
import com.itmecasey.oe.script.ScriptEvents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

/** What was bought by radio and is not in a crate yet. Time is the game time of the world, so it passes without the buyer and without the chunk, but not while the server is off or pauses because it is empty. */
public final class Orders extends SavedData {
    private static final int EVERY = 20;

    /** {@code stacks} is how many there were when it was ordered. */
    public record Order(UUID buyer, String name, GlobalPos radio, long due, List<ItemStack> items, int stacks) {
        Order(UUID buyer, String name, GlobalPos radio, long due, List<ItemStack> items) {
            this(buyer, name, radio, due, items, items.size());
        }

        static final Codec<Order> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("buyer").forGetter(Order::buyer),
            Codec.STRING.fieldOf("name").forGetter(Order::name),
            GlobalPos.CODEC.fieldOf("radio").forGetter(Order::radio),
            Codec.LONG.fieldOf("due").forGetter(Order::due),
            Lenient.list(ItemStack.CODEC).fieldOf("items").forGetter(Order::items),
            Codec.INT.optionalFieldOf("stacks", 0).forGetter(Order::stacks)).apply(i, Order::new));
    }

    public static final SavedDataType<Orders> TYPE = new SavedDataType<>(Ids.id("orders"), Orders::new, Lenient.list(Order.CODEC).xmap(Orders::new, all -> all.orders));

    private final List<Order> orders = new ArrayList<>();

    private Orders() {
    }

    private Orders(List<Order> orders) {
        // the things of a mod that is gone are not read, which can leave an order with nothing in it
        orders.stream().filter(order -> !order.items.isEmpty()).forEach(this.orders::add);
    }

    public static Orders of(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    public void add(UUID buyer, String name, GlobalPos radio, long due, List<ItemStack> items) {
        if (!items.isEmpty()) {
            orders.add(new Order(buyer, name, radio, due, items));
            setDirty();
        }
    }

    public List<Order> of(UUID buyer) {
        return orders.stream().filter(order -> order.buyer.equals(buyer)).toList();
    }

    public List<Order> at(GlobalPos radio) {
        return orders.stream().filter(order -> order.radio.equals(radio)).toList();
    }

    /** Orders whose time is up and that found no place go to the radio their buyer uses now. */
    void moveTo(UUID buyer, GlobalPos radio, long now) {
        orders.replaceAll(order -> {
            if (order.buyer.equals(buyer) && order.due <= now && !order.radio.equals(radio)) {
                setDirty();
                return new Order(order.buyer, order.name, radio, order.due, order.items, order.stacks);
            }
            return order;
        });
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % EVERY == 0) {
            of(server).deliver(server);
        }
    }

    public void deliver(MinecraftServer server) {
        long now = now(server);
        List<Order> left = new ArrayList<>();
        boolean changed = false;
        for (Order order : orders) {
            Order rest = order.due <= now ? deliver(server, order) : order;
            changed |= rest != order;
            if (rest != null) {
                left.add(rest);
            }
        }
        if (changed) {
            orders.clear();
            orders.addAll(left);
            setDirty();
        }
    }

    /** Returns what is still to be delivered: the same order when nothing could be done, or null when all of it is in the crate. */
    private static Order deliver(MinecraftServer server, Order order) {
        ServerLevel level = server.getLevel(order.radio.dimension());
        BlockPos radio = order.radio.pos();
        if (level == null || !level.isLoaded(radio) || !Trading.isTerminal(level.getBlockState(radio)) || Direction.Plane.HORIZONTAL.stream().anyMatch(side -> !level.isLoaded(radio.relative(side)))) {
            return order;
        }
        CrateBlockEntity crate = crate(level, radio, order);
        if (crate == null) {
            return order;
        }
        List<ItemStack> rest = new ArrayList<>();
        boolean any = false;
        for (ItemStack stack : order.items) {
            ItemStack over = crate.put(stack);
            any |= over.getCount() < stack.getCount();
            if (!over.isEmpty()) {
                rest.add(over);
            }
        }
        if (!any) {
            return order;
        }
        if (rest.isEmpty()) {
            ScriptEvents.fire("delivery", order.name, "", "", Math.max(order.stacks, order.items.size()), 0);
        }
        level.playSound(null, crate.getBlockPos(), SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, .8F, .8F);
        ServerPlayer buyer = server.getPlayerList().getPlayer(order.buyer);
        if (buyer != null) {
            buyer.sendSystemMessage(Component.translatable("message.oe.arrived"), true);
        }
        return rest.isEmpty() ? null : new Order(order.buyer, order.name, order.radio, order.due, rest, order.stacks);
    }

    /** The buyer's crate beside the radio, or a new one, if there is a place for it. */
    private static CrateBlockEntity crate(ServerLevel level, BlockPos radio, Order order) {
        Direction front = level.getBlockState(radio).getValue(BlockStateProperties.HORIZONTAL_FACING);
        List<BlockPos> beside = List.of(radio.relative(front.getCounterClockWise()), radio.relative(front.getClockWise()), radio.relative(front.getOpposite()), radio.relative(front));
        for (BlockPos pos : beside) {
            if (level.getBlockEntity(pos) instanceof CrateBlockEntity crate && crate.belongsTo(order.buyer)) {
                return crate;
            }
        }
        BlockPos place = beside.stream().filter(pos -> free(level, pos)).min(Comparator.comparing(pos -> !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP))).orElse(null);
        if (place == null) {
            return null;
        }
        BlockState state = OeContent.CRATE.defaultBlockState().setValue(CrateBlock.FACING, front);
        if (!level.setBlockAndUpdate(place, state) || !(level.getBlockEntity(place) instanceof CrateBlockEntity crate)) {
            return null;
        }
        crate.own(order.buyer, order.name, order.radio);
        return crate;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        BlockState there = level.getBlockState(pos);
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos) && there.canBeReplaced() && there.getFluidState().isEmpty()
            && level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty();
    }
}
