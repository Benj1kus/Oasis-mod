package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.model.BetelProjModel;
import com.benji.oasiso.common.entity.BetelProjEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BetelProjRenderer extends GeoEntityRenderer<BetelProjEntity> {
    public BetelProjRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new BetelProjModel());
        this.shadowRadius = 0.5f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public boolean shouldRender(BetelProjEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}