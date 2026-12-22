package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.light.BoneLightEntityRenderer;
import com.benji.oasiso.client.model.ScarabQueenModel;
import com.benji.oasiso.client.soulcast.QueenDuelClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.GeoBone;
import com.benji.oasiso.common.entity.ScarabQueenEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;


public class ScarabQueenRenderer extends BoneLightEntityRenderer<ScarabQueenEntity> {
    public ScarabQueenRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new ScarabQueenModel());
        this.shadowRadius = 2.5f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public void renderRecursively(PoseStack pose, ScarabQueenEntity queen, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer vertices, boolean reRender, float partial, int light, int overlay, float red, float green, float blue, float alpha) {
        if (!reRender && "camera".equals(bone.getName())) QueenDuelClient.capture(queen, bone);
        super.renderRecursively(pose, queen, bone, type, buffers, vertices, reRender, partial, light, overlay, red, green, blue, alpha);
    }

    @Override
    public boolean shouldRender(ScarabQueenEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}