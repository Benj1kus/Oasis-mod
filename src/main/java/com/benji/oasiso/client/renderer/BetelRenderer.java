package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.ketel.PairGlow;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.object.Color;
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
        addRenderLayer(new PairGlow<>(this,BetelEntity::visibility));
    }

    @Override
    public boolean shouldRender(BetelEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override public Color getRenderColor(BetelEntity e,float partial,int light) {
        return Color.ofRGBA(1F,1F,1F,e.visibility(partial));
    }
    @Override public RenderType getRenderType(BetelEntity e,ResourceLocation texture,MultiBufferSource buffers,float partial) {
        return e.visibility(partial)<1 ? RenderType.entityTranslucent(texture) : super.getRenderType(e,texture,buffers,partial);
    }

    @Override public void render(BetelEntity e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        shadowRadius=1.5F*e.visibility(partial);
        super.render(e,yaw,partial,pose,buffers,light);
    }
}
