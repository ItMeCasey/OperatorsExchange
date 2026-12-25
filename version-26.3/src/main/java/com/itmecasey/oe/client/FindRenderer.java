package com.itmecasey.oe.client;

import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.find.FindEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Quaternionf;

/** A thing at its real size, the way it lies. */
final class FindRenderer extends EntityRenderer<FindEntity, FindRenderer.State> {
    static final class State extends EntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        Catalog.Rest rest;
        float turn;
    }

    private final ItemModelResolver models;

    FindRenderer(EntityRendererProvider.Context context) {
        super(context);
        models = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FindEntity find, State state, float partialTicks) {
        super.extractRenderState(find, state, partialTicks);
        models.updateForNonLiving(state.item, find.item(), ItemDisplayContext.NONE, find);
        state.rest = FindEntity.rest(find.item());
        state.turn = find.getYRot();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Catalog.Rest rest = state.rest;
        pose.pushPose();
        pose.rotate(new Quaternionf().rotationY((float) Math.toRadians(-state.turn)));
        pose.translate(rest.offset().x, rest.offset().y, rest.offset().z);
        pose.rotate(new Quaternionf().rotationXYZ((float) Math.toRadians(rest.rotation().x), (float) Math.toRadians(rest.rotation().y), (float) Math.toRadians(rest.rotation().z)));
        pose.scale(rest.scale(), rest.scale(), rest.scale());
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
