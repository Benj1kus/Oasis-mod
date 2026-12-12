package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.model.AzavilModel;
import com.benji.oasiso.common.entity.AzavilEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AzavilRenderer extends GeoEntityRenderer<AzavilEntity> {
    public AzavilRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new AzavilModel());
        this.shadowRadius = 0.4f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public void render(AzavilEntity entity, float yaw, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int packedLight) {
        super.render(entity, yaw, partialTick, poses, buffers, packedLight);
        AzavilTalkBubble.render(entity, poses, buffers, packedLight);
    }

    @Override
    public boolean shouldRender(AzavilEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}
