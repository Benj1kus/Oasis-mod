package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.model.KetelModel;
import com.benji.oasiso.common.entity.KetelEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class KetelRenderer extends PixelBossRenderer<KetelEntity> {
    public KetelRenderer(EntityRendererProvider.Context context) {
        super(context,new KetelModel(),1.2F);
    }
    @Override public boolean shouldRender(KetelEntity entity, Frustum camera,double x,double y,double z) {
        return true;
    }
}
