package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.light.BoneLightEntityRenderer;
import com.benji.oasiso.client.model.KetelModel;
import com.benji.oasiso.common.entity.CowritEntity;
import com.benji.oasiso.common.entity.KetelEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class KetelRenderer extends BoneLightEntityRenderer<KetelEntity> {
    public KetelRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new KetelModel());
        this.shadowRadius = 1.2f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public boolean shouldRender(KetelEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}