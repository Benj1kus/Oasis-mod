package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.ketel.PairGlow;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.object.Color;
import com.benji.oasiso.client.model.BetelProjModel;
import com.benji.oasiso.common.entity.BetelProjEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BetelProjRenderer extends GeoEntityRenderer<BetelProjEntity> {
    public BetelProjRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new BetelProjModel());
        this.shadowRadius = 0;
        addRenderLayer(new PairGlow<>(this,BetelProjEntity::visibility));
    }

    @Override
    public boolean shouldRender(BetelProjEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override public Color getRenderColor(BetelProjEntity e,float partial,int light) {
        return Color.ofRGBA(1F,1F,1F,e.visibility(partial));
    }
    @Override public RenderType getRenderType(BetelProjEntity e,ResourceLocation texture,MultiBufferSource buffers,float partial) {
        return e.visibility(partial)<1 ? RenderType.entityTranslucent(texture) : super.getRenderType(e,texture,buffers,partial);
    }

    @Override protected void applyRotations(BetelProjEntity hand,PoseStack pose,float age,float yaw,float t) {
        transform(pose,hand,t);
    }
    public static void transform(PoseStack pose,BetelProjEntity hand,float t) {
        pose.mulPose(Axis.YP.rotationDegrees(180-hand.yaw(t)));
        pose.mulPose(Axis.XP.rotationDegrees(-hand.pitch(t)));
        pose.translate(0,-.385,4.5/16);
    }
}
