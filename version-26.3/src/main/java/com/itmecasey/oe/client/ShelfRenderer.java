package com.itmecasey.oe.client;

import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.block.ShelfBlock;
import com.itmecasey.oe.block.ShelfBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/** The pieces on a shelf, each on its own spot. */
final class ShelfRenderer implements BlockEntityRenderer<ShelfBlockEntity, ShelfRenderer.State> {
    private record Piece(Catalog.Spot spot, ItemStackRenderState item) {
    }

    static final class State extends BlockEntityRenderState {
        final List<Piece> pieces = new ArrayList<>();
        float turn;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ShelfBlockEntity shelf, State state, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderState.extractBase(shelf, state, breaking);
        state.pieces.clear();
        state.turn = -shelf.getBlockState().getValue(ShelfBlock.FACING).toYRot();
        shelf.pieces().forEach((name, stack) -> {
            ItemStackRenderState item = new ItemStackRenderState();
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.NONE, shelf.getLevel(), null, 0);
            state.pieces.add(new Piece(Catalog.SHELF.get(name), item));
        });
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(.5F, 0, .5F);
        pose.rotate(new Quaternionf().rotationY((float) Math.toRadians(state.turn)));
        pose.translate(-.5F, 0, -.5F);
        for (Piece piece : state.pieces) {
            Vec3 foot = piece.spot.foot();
            Vec3 low = piece.spot.low();
            float scale = piece.spot.scale();
            pose.pushPose();
            pose.translate(foot.x, foot.y, foot.z);
            pose.scale(scale, scale, scale);
            pose.translate(.5 - low.x, .5 - low.y, .5 - low.z);
            piece.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        pose.popPose();
    }

    // no @Override: only NeoForge has this on the renderer
    public AABB getRenderBoundingBox(ShelfBlockEntity shelf) {
        return new AABB(shelf.getBlockPos()).inflate(1);
    }
}
