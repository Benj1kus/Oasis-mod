package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.light.BoneLightEntityRenderer;
import com.benji.oasiso.client.model.BetelModel;
import com.benji.oasiso.common.entity.BetelEntity;
import com.benji.oasiso.common.entity.CowritEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BetelRenderer extends BoneLightEntityRenderer<BetelEntity> {
    public BetelRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new BetelModel());
        this.shadowRadius = 1.5f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public boolean shouldRender(BetelEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}