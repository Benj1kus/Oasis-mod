package com.benji.oasiso.mixin.client;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface BondCameraAccess {
    @Invoker("setPosition")
    void oasiso$bondPosition(double x, double y, double z);

    @Invoker("setRotation")
    void oasiso$bondRotation(float yaw, float pitch);
}
