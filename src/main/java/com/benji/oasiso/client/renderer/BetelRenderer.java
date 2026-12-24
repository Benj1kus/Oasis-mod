package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.model.BetelModel;
import com.benji.oasiso.common.entity.BetelEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class BetelRenderer extends PixelBossRenderer<BetelEntity> {
    public BetelRenderer(EntityRendererProvider.Context context) {
        super(context,new BetelModel(),1.5F);
    }
    @Override public boolean shouldRender(BetelEntity entity, Frustum camera,double x,double y,double z) {
        return !entity.inDuoIntro();
    }
}
