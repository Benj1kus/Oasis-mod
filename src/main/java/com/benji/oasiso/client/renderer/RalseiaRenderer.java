package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.light.BoneLightEntityRenderer;
import com.benji.oasiso.client.model.RalseiaModel;
import com.benji.oasiso.common.entity.CowritEntity;
import com.benji.oasiso.common.entity.RalseiaEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RalseiaRenderer extends BoneLightEntityRenderer<RalseiaEntity> {
    public RalseiaRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new RalseiaModel());
        this.shadowRadius = 0.5f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public boolean shouldRender(RalseiaEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}