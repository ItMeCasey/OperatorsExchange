package com.itmecasey.oe.find;

import com.itmecasey.oe.Catalog;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** For map makers: which place a container counts as, and when it is filled again. Buttons below {@link #MINUTES} are places, 0 is none. */
public final class SetupMenu extends AbstractContainerMenu {
    public static final int MINUTES = 1000;

    public record Now(String place, int minutes) {
        static final StreamCodec<RegistryFriendlyByteBuf, Now> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Now::place, ByteBufCodecs.VAR_INT, Now::minutes, Now::new);
    }

    private final @Nullable FindBlockEntity find;
    public int place;
    public int minutes;

    /** The client's side. */
    SetupMenu(int id, Now now) {
        super(Searches.SETUP.type(), id);
        find = null;
        place = Catalog.PLACES.indexOf(now.place) + 1;
        minutes = now.minutes;
    }

    private SetupMenu(int id, FindBlockEntity find) {
        super(Searches.SETUP.type(), id);
        this.find = find;
    }

    /** The server's side. */
    public static SetupMenu of(int id, FindBlockEntity find) {
        return new SetupMenu(id, find);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (find == null || !player.canUseGameMasterBlocks() || button < 0 || button > MINUTES + FindBlockEntity.MOST_MINUTES || button < MINUTES && button > Catalog.PLACES.size()) {
            return false;
        }
        if (button >= MINUTES) {
            find.set(find.cache().place(), button - MINUTES);
        } else {
            find.set(button == 0 ? "" : Catalog.PLACES.get(button - 1), find.refillMinutes());
        }
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return find == null || player.canUseGameMasterBlocks() && find.near(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
