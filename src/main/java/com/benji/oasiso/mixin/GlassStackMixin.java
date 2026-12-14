package com.benji.oasiso.mixin;

import com.benji.oasiso.common.glass.GlassMagic;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.common.extensions.IForgeItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.LinkedHashMap;
import java.util.Map;

@Mixin(ItemStack.class)
abstract class GlassStackMixin implements IForgeItemStack {
    @Override
    public int getEnchantmentLevel(Enchantment enchantment) {
        ItemStack stack = (ItemStack)(Object)this;
        return GlassMagic.level(stack, enchantment, stack.getItem().getEnchantmentLevel(stack, enchantment));
    }

    @Override
    public Map<Enchantment, Integer> getAllEnchantments() {
        ItemStack stack = (ItemStack)(Object)this;
        var base = stack.getItem().getAllEnchantments(stack);
        if (!GlassMagic.active(stack)) return base;
        var result = new LinkedHashMap<>(base);
        GlassMagic.effects(stack).forEach((e, lvl) -> result.merge(e, lvl, Math::max));
        return result;
    }

    @Inject(method = "hasFoil", at = @At("RETURN"), cancellable = true)
    private void oasiso$glassGlint(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && GlassMagic.active((ItemStack)(Object)this)) cir.setReturnValue(true);
    }
}
