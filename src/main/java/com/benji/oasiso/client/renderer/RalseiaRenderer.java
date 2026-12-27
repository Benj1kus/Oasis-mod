package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.model.RalseiaModel;
import com.benji.oasiso.common.entity.RalseiaEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class RalseiaRenderer extends PixelBossRenderer<RalseiaEntity> {
    public RalseiaRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new RalseiaModel(), 0.5F);
    }

    @Override
    public boolean shouldRender(RalseiaEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}