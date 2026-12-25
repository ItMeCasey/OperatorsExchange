package com.itmecasey.oe.find;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.ModInfo;
import com.itmecasey.oe.OeContent;
import java.util.function.Consumer;
import java.util.function.Predicate;
import com.itmecasey.oe.script.ScriptEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Searching, and putting out what can be searched or lies around. */
public final class Searches {
    public static final BarelyCoreMenu<SearchMenu, Integer> SEARCH = BarelyCoreMenu.register(ModInfo.ID, "search", ByteBufCodecs.VAR_INT, SearchMenu::new);
    public static final BarelyCoreMenu<SetupMenu, SetupMenu.Now> SETUP = BarelyCoreMenu.register(ModInfo.ID, "setup", SetupMenu.Now.CODEC, (id, inventory, now) -> new SetupMenu(id, now));

    private Searches() {
    }

    public static void init() {
        BarelyCoreEvents.rightClickBlock((player, level, hand, hit) -> {
            if (player.isSpectator() || player.isSecondaryUseActive() || level.getBlockState(hit.getBlockPos()).getBlock() instanceof FindBlock) {
                return InteractionResult.PASS;
            }
            SearchedEntity found = SearchedEntity.at(level, hit.getBlockPos());
            if (found == null) {
                return InteractionResult.PASS;
            }
            if (player instanceof ServerPlayer server) {
                found.search(server, hit.getBlockPos().immutable());
            }
            return InteractionResult.SUCCESS;
        });
        if (BarelyCoreMods.isLoaded("ot")) {
            TheaterLoot.init();
        }
    }

    /** Whether this block is furniture of a map that can be searched. Both sides know. */
    public static boolean isFurniture(Level level, BlockPos pos) {
        return SearchedEntity.at(level, pos) != null;
    }

    static Component title(String kind) {
        return Component.translatable("find.oe." + kind);
    }

    static void open(ServerPlayer player, Component title, Cache cache, BlockPos pos, Predicate<Player> near, Consumer<Boolean> opened) {
        ServerLevel level = player.level();
        if (GearPanel.shows(player)) {
            start(player, level, cache, pos, opened);
            // Armory never sends this one to the client: it only reads it and lets it search
            GearPanel.open(player, title, new SearchMenu(0, player.getInventory(), cache.items(), cache, level, pos, near));
            return;
        }
        SEARCH.open(player, title, cache.items().getContainerSize(), (id, inventory, who) -> {
            start(player, level, cache, pos, opened);
            return new SearchMenu(id, inventory, cache.items(), cache, level, pos, near);
        });
    }

    private static void start(ServerPlayer player, ServerLevel level, Cache cache, BlockPos pos, Consumer<Boolean> opened) {
        boolean first = cache.open(level, pos, player);
        opened.accept(first);
        if (first) {
            ScriptEvents.fire("open", player.getGameProfile().name(), cache.kind(), "", cache.total(), 0);
        }
    }

    /** Puts a container there, or marks the furniture that is already there. Returns whether it worked. */
    public static boolean putContainer(ServerLevel level, String kind, String place, BlockPos pos, Direction facing, boolean furniture) {
        BlockState there = level.getBlockState(pos);
        if (!Catalog.FINDS.containsKey(kind)) {
            return false;
        }
        if (furniture) {
            if (there.isAir()) {
                return false;
            }
            SearchedEntity marker = new SearchedEntity(OeContent.SEARCHED, level);
            marker.setPos(Vec3.atCenterOf(pos));
            marker.set(new Cache(kind, place));
            return level.addFreshEntity(marker);
        }
        FindBlock block = OeContent.FINDS.get(kind);
        if (block == null || !there.canBeReplaced() || facing.getAxis().isVertical()) {
            return false;
        }
        level.setBlock(pos, block.defaultBlockState().setValue(FindBlock.FACING, facing), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (level.getBlockEntity(pos) instanceof FindBlockEntity find) {
            find.set(place, 0);
            return true;
        }
        return false;
    }

    public static boolean putLoose(ServerLevel level, String place, Vec3 pos) {
        ItemStack stack = Finds.loose(level, place, pos);
        return !stack.isEmpty() && put(level, stack, pos);
    }

    public static boolean put(ServerLevel level, ItemStack stack, Vec3 pos) {
        FindEntity find = new FindEntity(OeContent.FIND, level);
        find.setItem(stack);
        find.setPos(pos);
        find.setYRot(level.getRandom().nextFloat() * 360);
        return level.addFreshEntity(find);
    }
}
