package com.benji.oasiso.client.ketel;

import com.benji.oasiso.common.entity.GlowmaskEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class PairGlow<T extends GeoAnimatable> extends GeoRenderLayer<T> {

    public interface Opacity<U> {
        float alpha(U e, float t);
    }

    private final Opacity<T> opacity;

    public PairGlow(GeoRenderer<T> entityRendererIn, Opacity<T> opacity) {
        super(entityRendererIn);
        this.opacity = opacity;
    }

    @Override
    public void render(PoseStack poseStack, T animatable, BakedGeoModel bakedModel, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {

        if (!(animatable instanceof GlowmaskEntity glowEntity)) return;

        ResourceLocation glowmaskTexture = glowEntity.getGlowmaskTexture();

        RenderType glowRenderType = RenderType.entityTranslucent(glowmaskTexture);


        getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glowRenderType, bufferSource.getBuffer(glowRenderType), partialTick, 15728880, packedOverlay, 1F, 1F, 1F, opacity.alpha(animatable, partialTick));
    }
}