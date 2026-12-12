package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.model.AzavilWarModel;
import com.benji.oasiso.common.entity.AzavilWarEntity;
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
    public boolean shouldRender(AzavilWarEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}