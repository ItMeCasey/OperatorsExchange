package com.itmecasey.oe.find;

import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.ModInfo;
import com.itmecasey.oe.script.ScriptEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One thing that lies still until somebody takes it. */
public final class FindEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(FindEntity.class, EntityDataSerializers.ITEM_STACK);
    /** Smaller things can still be hit. */
    private static final float SMALLEST = .22F;
    private static final double SEEN_FROM = 48;
    private static final Catalog.Rest OTHER = new Catalog.Rest(.5F, new Vec3(-90, 0, 0), new Vec3(0, .02, 0), new Vec3(.4, .1, .4));

    public FindEntity(EntityType<? extends FindEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** How the thing lies. What is not from this mod is laid flat. */
    public static Catalog.Rest rest(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals(ModInfo.ID) ? Catalog.RESTS.getOrDefault(id.getPath(), OTHER) : OTHER;
    }

    public ItemStack item() {
        return entityData.get(ITEM);
    }

    public void setItem(ItemStack stack) {
        entityData.set(ITEM, stack);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ITEM, ItemStack.EMPTY);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (ITEM.equals(accessor)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        // called while the entity is made, before there is an item
        if (entityData == null) {
            return super.getDimensions(pose);
        }
        Vec3 size = rest(item()).size();
        return EntityDimensions.fixed((float) Math.max(SMALLEST, Math.max(size.x, size.z)), (float) Math.max(SMALLEST / 2, size.y));
    }

    @Override
    public void tick() {
        if (!level().isClientSide() && item().isEmpty()) {
            discard();
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (level() instanceof ServerLevel level && isAlive() && !player.isSpectator()) {
            ItemStack stack = item().copy();
            int before = stack.getCount();
            player.getInventory().add(stack);
            if (stack.getCount() < before) {
                ScriptEvents.fire("pickup", player.getGameProfile().name(), "", BuiltInRegistries.ITEM.getKey(item().getItem()).toString(), before - stack.getCount(), 0);
                level.playSound(null, blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .3F, .9F + random.nextFloat() * .3F);
                if (stack.isEmpty()) {
                    discard();
                } else {
                    setItem(stack);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Only for the crosshair, which the client looks for. On the server it would stop bullets and arrows. */
    @Override
    public boolean isPickable() {
        return level().isClientSide() && !isRemoved();
    }

    /** Also not on the client, or its arrows would bounce off while the server's fly on. */
    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    /** Small things would otherwise vanish a few steps away. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double far = SEEN_FROM * getViewScale();
        return distance < far * far;
    }

    @Override
    public boolean skipAttackInteraction(Entity source) {
        return true;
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
    public @Nullable ItemStack getPickResult() {
        return item().copyWithCount(1);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setItem(input.read("item", ItemStack.CODEC).orElse(ItemStack.EMPTY));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        if (!item().isEmpty()) {
            output.store("item", ItemStack.CODEC, item());
        }
    }
}
