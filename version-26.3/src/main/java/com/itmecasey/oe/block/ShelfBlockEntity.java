package com.itmecasey.oe.block;

import com.itmecasey.barelycore.api.look.SyncedBlockEntity;
import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.ModInfo;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.deal.Ledgers;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The pieces of the collection on a shelf, each in its own place. They count for whoever placed the shelf. */
public final class ShelfBlockEntity extends SyncedBlockEntity {
    private @Nullable UUID owner;
    private String ownerName = "";
    private final Map<String, ItemStack> pieces = new TreeMap<>();

    public ShelfBlockEntity(BlockPos pos, BlockState state) {
        super(OeContent.shelfType(), pos, state);
    }

    /** The name of the place this item has on a shelf, or null. */
    static @Nullable String piece(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return !stack.isEmpty() && id.getNamespace().equals(ModInfo.ID) && Catalog.SHELF.containsKey(id.getPath()) ? id.getPath() : null;
    }

    public Map<String, ItemStack> pieces() {
        return pieces;
    }

    void own(UUID owner, String name) {
        this.owner = owner;
        this.ownerName = name;
        setChanged();
    }

    /** Pieces are safe on it: only the owner can break a shelf that has some. */
    boolean guards(@Nullable Player from) {
        return !pieces.isEmpty() && owner != null && (from == null || !owner.equals(from.getUUID()));
    }

    private boolean may(Player player) {
        if (owner == null || owner.equals(player.getUUID())) {
            return true;
        }
        if (player instanceof ServerPlayer server) {
            server.sendSystemMessage(Component.translatable("message.oe.not_yours", ownerName), true);
        }
        return false;
    }

    void put(Player player, String piece, ItemStack stack) {
        if (may(player) && !pieces.containsKey(piece)) {
            pieces.put(piece, stack.consumeAndReturn(1, player));
            changed(true);
        }
    }

    void take(Player player, @Nullable String piece) {
        if (piece != null && may(player)) {
            ItemStack stack = pieces.remove(piece);
            changed(false);
            player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        }
    }

    private void changed(boolean put) {
        level.playSound(null, worldPosition, put ? SoundEvents.ITEM_FRAME_ADD_ITEM : SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, .8F, 1);
        setChanged();
        ShelfBlock.light(level, worldPosition, getBlockState(), pieces.size() == Catalog.SHELF.size());
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        remember(List.copyOf(pieces.keySet()));
    }

    private void remember(List<String> now) {
        if (owner != null && level != null && level.getServer() != null) {
            Ledgers.of(level.getServer()).shelf(GlobalPos.of(level.dimension(), worldPosition), owner, now);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide()) {
            Map<String, ItemStack> left = new LinkedHashMap<>(pieces);
            pieces.clear();
            remember(List.of());
            left.values().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("owner", UUIDUtil.CODEC, owner);
        output.putString("owner_name", ownerName);
        output.store("pieces", ItemStack.CODEC.listOf(), List.copyOf(pieces.values()));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        ownerName = input.getStringOr("owner_name", "");
        pieces.clear();
        input.read("pieces", ItemStack.CODEC.listOf()).orElse(List.of()).forEach(stack -> {
            String piece = piece(stack);
            if (piece != null) {
                pieces.put(piece, stack);
            }
        });
    }
}
