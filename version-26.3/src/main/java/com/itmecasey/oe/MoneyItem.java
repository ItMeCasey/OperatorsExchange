package com.itmecasey.oe;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Used, ten become one of the next kind; used while sneaking, one becomes ten of the kind below. */
public final class MoneyItem extends Item {
    private static final int STEP = 10;
    private final int kind;

    MoneyItem(Properties properties, int kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean down = player.isSecondaryUseActive();
        if (down ? kind == 0 : kind == OeContent.MONEY.size() - 1 || held.getCount() < STEP) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack made = new ItemStack(OeContent.MONEY.get(down ? kind - 1 : kind + 1), down ? STEP : 1);
            held.shrink(down ? 1 : STEP);
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, .6F, 1);
            if (held.isEmpty()) {
                // the game puts the result into the hand, over whatever was put there meanwhile
                return InteractionResult.SUCCESS.heldItemTransformedTo(made);
            }
            player.getInventory().placeItemBackInInventory(made, Prediction.SERVER_ONLY);
        }
        return InteractionResult.SUCCESS;
    }
}
