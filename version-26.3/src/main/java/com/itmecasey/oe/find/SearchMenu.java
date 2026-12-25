package com.itmecasey.oe.find;

import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Things only come out. The client is told how many are still hidden, but not what they are. */
public final class SearchMenu extends AbstractContainerMenu {
    /** Where the slots start on the screen, and the player's own. */
    public static final int LEFT = 8;
    public static final int TOP = 18;

    private final int count;
    private final @Nullable Cache cache;
    private final @Nullable ServerLevel level;
    private final BlockPos pos;
    private final Predicate<Player> near;
    private final int round;
    private final String searcher;
    private final DataSlot found;
    private final DataSlot total;
    private final DataSlot percent;

    /** The client's side. */
    SearchMenu(int id, Inventory inventory, int slots) {
        this(id, inventory, new SimpleContainer(Math.clamp(slots, 1, 54)), null, null, BlockPos.ZERO, player -> true);
    }

    SearchMenu(int id, Inventory inventory, Container items, @Nullable Cache cache, @Nullable ServerLevel level, BlockPos pos, Predicate<Player> near) {
        super(Searches.SEARCH.type(), id);
        this.count = items.getContainerSize();
        this.cache = cache;
        this.level = level;
        this.pos = pos;
        this.near = near;
        this.round = cache == null ? 0 : cache.round();
        this.searcher = inventory.player.getGameProfile().name();
        for (int i = 0; i < count; i++) {
            // few slots stand in the middle
            addSlot(new Slot(items, i, LEFT + (9 - Math.min(9, count)) * 9 + i % 9 * 18, TOP + i / 9 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        addStandardInventorySlots(inventory, LEFT, inventoryTop(count));
        found = addDataSlot(seen(() -> cache == null ? 0 : cache.found()));
        total = addDataSlot(seen(() -> cache == null ? 0 : cache.total()));
        percent = addDataSlot(seen(() -> cache == null || level == null ? 0 : cache.percent(level)));
    }

    private DataSlot seen(IntSupplier now) {
        return cache == null ? DataSlot.standalone() : new DataSlot() {
            @Override
            public int get() {
                return now.getAsInt();
            }

            @Override
            public void set(int value) {
            }
        };
    }

    public static int inventoryTop(int slots) {
        return TOP + (slots + 8) / 9 * 18 + 14;
    }

    public int slotCount() {
        return count;
    }

    /** Slots from here on up to {@link #total} hold something nobody has found yet. */
    public int found() {
        return found.get();
    }

    public int total() {
        return total.get();
    }

    public int percent() {
        return percent.get();
    }

    /** Runs every tick for everybody who has it open. */
    @Override
    public void broadcastChanges() {
        if (cache != null && level != null) {
            cache.search(level, pos, searcher);
        }
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return near.test(player) && (cache == null || cache.round() == round);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index >= count || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!moveItemStackTo(stack, count, slots.size(), true)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (cache != null && level != null) {
            cache.close(level, pos);
        }
    }
}
