package com.benji.oasiso.mixin.client;

import com.benji.oasiso.client.glass.GlassItemOutline;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
abstract class GlassItemOutlineMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void oasiso$glassStart(ItemStack stack, ItemDisplayContext context, boolean left,
                                   PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                   BakedModel model, CallbackInfo ci) {
        GlassItemOutline.begin(stack, context, pose, buffers);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void oasiso$glassFinish(ItemStack stack, ItemDisplayContext context, boolean left,
                                    PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                    BakedModel model, CallbackInfo ci) {
        GlassItemOutline.end();
    }
}
