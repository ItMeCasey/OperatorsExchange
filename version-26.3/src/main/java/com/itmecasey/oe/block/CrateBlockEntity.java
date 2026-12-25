package com.itmecasey.oe.block;

import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.deal.Orders;
import com.itmecasey.oe.deal.Zones;
import com.itmecasey.oe.market.Lenient;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Not a container itself, so that hoppers and other mods cannot empty it. */
public final class CrateBlockEntity extends BlockEntity {
    public static final int SLOTS = 27;

    private @Nullable UUID owner;
    private String ownerName = "";
    private @Nullable GlobalPos radio;
    private boolean loading;
    private boolean open;
    private final SimpleContainer items = new SimpleContainer(SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            if (!loading) {
                CrateBlockEntity.this.setChanged();
                look();
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && belongsTo(player.getUUID()) && Container.stillValidBlockEntity(CrateBlockEntity.this, player) && player instanceof ServerPlayer server && !Zones.closed(server);
        }

        @Override
        public void startOpen(ContainerUser user) {
            open = true;
            look();
            sound(true);
        }

        @Override
        public void stopOpen(ContainerUser user) {
            open = false;
            sound(false);
            if (isEmpty()) {
                vanish();
            } else {
                look();
            }
        }
    };

    public CrateBlockEntity(BlockPos pos, BlockState state) {
        super(OeContent.crateType(), pos, state);
    }

    public void own(UUID owner, String name, GlobalPos radio) {
        this.owner = owner;
        this.ownerName = name;
        this.radio = radio;
        setChanged();
    }

    public String ownerName() {
        return ownerName;
    }

    public boolean belongsTo(UUID player) {
        return player.equals(owner);
    }

    public Container items() {
        return items;
    }

    /** Returns what did not fit. */
    public ItemStack put(ItemStack stack) {
        return items.addItem(stack.copy());
    }

    void use(ServerPlayer player) {
        if (items.isEmpty() && !open) {
            vanish();
        } else if (!belongsTo(player.getUUID())) {
            player.sendSystemMessage(Component.translatable("message.oe.not_yours", ownerName), true);
        } else if (Zones.closed(player)) {
            player.sendSystemMessage(Component.translatable("message.oe.no_signal"), true);
        } else {
            player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new CrateMenu(id, inventory, items), Component.translatable("block.oe.crate")));
        }
    }

    private void look() {
        if (level != null && !level.isClientSide() && !isRemoved() && level.getBlockState(worldPosition).is(OeContent.CRATE)) {
            CrateBlock.Lid lid = items.isEmpty() ? CrateBlock.Lid.EMPTY : open ? CrateBlock.Lid.OPEN : CrateBlock.Lid.CLOSED;
            BlockState state = level.getBlockState(worldPosition);
            if (state.getValue(CrateBlock.LID) != lid) {
                level.setBlockAndUpdate(worldPosition, state.setValue(CrateBlock.LID, lid));
            }
        }
    }

    private void sound(boolean opening) {
        if (level != null) {
            level.playSound(null, worldPosition, opening ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, .6F, .9F);
        }
    }

    private void vanish() {
        if (level != null && !isRemoved()) {
            level.removeBlock(worldPosition, false);
        }
    }

    /** Whatever takes the block away, such as a player in creative mode, does not take the order. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server && owner != null && radio != null) {
            List<ItemStack> left = contents();
            loading = true;
            items.clearContent();
            loading = false;
            Orders.of(server.getServer()).add(owner, ownerName, radio, server.getServer().overworld().getGameTime(), left);
        }
    }

    private List<ItemStack> contents() {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack stack : items.getItems()) {
            if (!stack.isEmpty()) {
                out.add(stack.copy());
            }
        }
        return out;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("owner", UUIDUtil.CODEC, owner);
        output.putString("owner_name", ownerName);
        output.storeNullable("radio", GlobalPos.CODEC, radio);
        output.store("items", ItemStack.CODEC.listOf(), contents());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        ownerName = input.getStringOr("owner_name", "");
        radio = input.read("radio", GlobalPos.CODEC).orElse(null);
        loading = true;
        items.clearContent();
        input.read("items", Lenient.list(ItemStack.CODEC)).orElse(List.of()).forEach(items::addItem);
        loading = false;
    }
}
