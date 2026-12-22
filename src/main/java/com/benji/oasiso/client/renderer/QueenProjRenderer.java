package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.queen.QueenFx;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import com.benji.oasiso.client.model.QueenProjModel;
import com.benji.oasiso.common.entity.QueenProjEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class QueenProjRenderer extends GeoEntityRenderer<QueenProjEntity> {
    public QueenProjRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new QueenProjModel());
        this.shadowRadius = 0.1f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public void render(QueenProjEntity bug, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!QueenFx.deferBeetle()) {
            super.render(bug, yaw, partial, pose, buffers, light);
            return;
        }
        PoseStack copy = new PoseStack();
        copy.last().pose().set(pose.last().pose());
        copy.last().normal().set(pose.last().normal());
        QueenFx.queueBeetle(out -> super.render(bug, yaw, partial, copy, out, light));
    }

    @Override
    public boolean shouldRender(QueenProjEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}