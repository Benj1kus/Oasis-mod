package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.ketel.PairGlow;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import software.bernie.geckolib.cache.object.BakedGeoModel;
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

    private static boolean ghost(BetelProjEntity hand) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.getCameraEntity() == mc.player
                && mc.options.getCameraType().isFirstPerson() && hand.wasCaught(mc.player);
    }

    @Override
    public void applyRenderLayers(PoseStack pose, BetelProjEntity hand, BakedGeoModel model,
                                  RenderType type, MultiBufferSource buffers, VertexConsumer buffer,
                                  float partial, int light, int overlay) {
        if (!ghost(hand))
            super.applyRenderLayers(pose, hand, model, type, buffers, buffer, partial, light, overlay);
    }

    @Override public Color getRenderColor(BetelProjEntity e,float partial,int light) {
        return Color.ofRGBA(1F,1F,1F,e.visibility(partial) * (ghost(e) ? .90F : 1F));
    }
    @Override public RenderType getRenderType(BetelProjEntity e,ResourceLocation texture,MultiBufferSource buffers,float partial) {
        if (ghost(e)) return BetelGhost.layer(texture);
        return e.visibility(partial)<1 ? RenderType.entityTranslucent(texture) : super.getRenderType(e,texture,buffers,partial);
    }

    @Override protected void applyRotations(BetelProjEntity hand,PoseStack pose,float age,float yaw,float t) {
        transform(pose,hand,t);
    }
    public static void transform(PoseStack pose,BetelProjEntity hand,float t) {
        pose.mulPose(Axis.YP.rotationDegrees(180-hand.yaw(t)));
        pose.mulPose(Axis.XP.rotationDegrees(-hand.pitch(t)));
        float spin = hand.spin(t);
        if (spin != 0) {
            pose.mulPose(Axis.ZP.rotationDegrees(spin));
            pose.mulPose(Axis.XP.rotationDegrees(spin * .65F));
        }
        pose.translate(0,-.385,4.5/16);
    }
}
