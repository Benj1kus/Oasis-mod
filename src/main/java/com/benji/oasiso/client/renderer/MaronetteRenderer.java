package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.light.BoneLightEntityRenderer;
import com.benji.oasiso.client.model.MaronetteModel;
import com.benji.oasiso.common.entity.CowritEntity;
import com.benji.oasiso.common.entity.MaronetteEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MaronetteRenderer extends BoneLightEntityRenderer<MaronetteEntity> {
    public MaronetteRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MaronetteModel());
        this.shadowRadius = 0.5f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public boolean shouldRender(MaronetteEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}