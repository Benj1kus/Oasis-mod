package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.model.AzavilWarModel;
import com.benji.oasiso.common.entity.AzavilWarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AzavilWarRenderer extends GeoEntityRenderer<AzavilWarEntity> {
    public AzavilWarRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new AzavilWarModel());
        this.shadowRadius = 0.4f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public void render(AzavilWarEntity entity, float yaw, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int packedLight) {
        super.render(entity, yaw, partialTick, poses, buffers, packedLight);
        AzavilTalkBubble.render(entity, poses, buffers, packedLight);
    }

    @Override
    public boolean shouldRender(AzavilWarEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}
