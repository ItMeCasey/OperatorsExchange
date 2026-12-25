package com.itmecasey.oe.compat;

import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.block.CrateBlockEntity;
import com.itmecasey.oe.block.RadioBlock;
import com.itmecasey.oe.block.ShelfBlockEntity;
import com.itmecasey.oe.deal.Orders;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** What Jade and SMWTI say about a crate, a shelf or a radio. */
public final class LookAt {
    private LookAt() {
    }

    public static List<Component> of(ServerLevel level, BlockPos pos, @Nullable BlockEntity entity) {
        if (entity instanceof CrateBlockEntity crate) {
            return crate.ownerName().isEmpty() ? List.of() : List.of(Component.translatable("look.oe.crate", crate.ownerName()));
        }
        if (entity instanceof ShelfBlockEntity shelf) {
            return List.of(Component.translatable("look.oe.shelf", shelf.pieces().size(), Catalog.SHELF.size()));
        }
        if (level.getBlockState(pos).getBlock() instanceof RadioBlock) {
            GlobalPos here = GlobalPos.of(level.dimension(), pos);
            List<Orders.Order> orders = Orders.of(level.getServer()).at(here);
            if (orders.isEmpty()) {
                return List.of();
            }
            long left = orders.stream().mapToLong(Orders.Order::due).min().getAsLong() - level.getServer().overworld().getGameTime();
            Component count = Component.translatable("look.oe.orders", orders.size());
            return left <= 0 ? List.of(count) : List.of(count, Component.translatable("look.oe.next", String.format("%d:%02d", left / 1200, left / 20 % 60)));
        }
        return List.of();
    }
}
