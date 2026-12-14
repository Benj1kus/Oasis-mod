package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.model.BondArmorModel;
import com.benji.oasiso.common.item.BondArmorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class BondArmorRenderer extends GeoArmorRenderer<BondArmorItem> {
    public BondArmorRenderer() {
        super(new BondArmorModel());
    }

    @Override
    public void renderRecursively(PoseStack pose, BondArmorItem item, GeoBone bone, RenderType type,
                                  MultiBufferSource buffers, VertexConsumer buffer, boolean reRender,
                                  float partial, int light, int overlay, float red, float green, float blue, float alpha) {
        pose.pushPose();
        try {
            BondRibbons.apply(pose, bone, getCurrentEntity(), partial);
            super.renderRecursively(pose, item, bone, type, buffers, buffer, reRender, partial,
                    light, overlay, red, green, blue, alpha);
        } finally {
            pose.popPose();
        }
    }
}
