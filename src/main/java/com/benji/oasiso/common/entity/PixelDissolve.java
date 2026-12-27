package com.benji.oasiso.common.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoEntity;

import java.util.function.Consumer;

public interface PixelDissolve extends GeoEntity, GlowmaskEntity {
    default int pixelDeathTicks() { return 34; }
    default int pixelColor() { return 0x00FFBB; }
    default boolean flameOutline() { return false; }
    default float visibility(float partial) { return 1; }

    static <T extends LivingEntity & PixelDissolve> void tick(T boss, Consumer<ServerLevel> afterDissolve) {
        boss.deathTime++;
        boss.setDeltaMovement(0, 0, 0);
        if (boss.deathTime >= boss.pixelDeathTicks() && !boss.isRemoved()
                && boss.level() instanceof ServerLevel world) {
            afterDissolve.accept(world);
            boss.remove(Entity.RemovalReason.KILLED);
        }
    }
}
