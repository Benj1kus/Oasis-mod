package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.model.AzavilMonModel;
import com.benji.oasiso.common.entity.AzavilMonEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AzavilMonRenderer extends GeoEntityRenderer<AzavilMonEntity> {
    public AzavilMonRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new AzavilMonModel());
        this.shadowRadius = 0.4f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public void render(AzavilMonEntity entity, float yaw, float partial, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partial, pose, buffers, light);
        AzavilShopClient.render(entity, partial, pose, buffers);
    }

    @Override
    public boolean shouldRender(AzavilMonEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}