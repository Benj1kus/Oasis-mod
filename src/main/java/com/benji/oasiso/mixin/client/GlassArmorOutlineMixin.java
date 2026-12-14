package com.benji.oasiso.mixin.client;

import com.benji.oasiso.client.glass.GlassItemOutline;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
abstract class GlassArmorOutlineMixin {
    @Inject(method = "renderArmorPiece", at = @At("HEAD"))
    private void oasiso$glassArmorStart(PoseStack pose, MultiBufferSource source, LivingEntity wearer,
                                        EquipmentSlot slot, int light, HumanoidModel<?> model, CallbackInfo ci) {
        GlassItemOutline.beginArmor(wearer.getItemBySlot(slot), pose, source);
    }

    @Inject(method = "renderArmorPiece", at = @At("RETURN"))
    private void oasiso$glassArmorEnd(CallbackInfo ci) {
        GlassItemOutline.end();
    }
}
