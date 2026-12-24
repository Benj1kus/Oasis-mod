package com.benji.oasiso.common.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;

public abstract class PixelDeathMob extends PathfinderMob implements GeoEntity, GlowmaskEntity {
    protected PixelDeathMob(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public int pixelDeathTicks() {
        return 34;
    }

    public int pixelColor() {
        return 0x00FFBB;
    }

    public boolean flameOutline() {
        return false;
    }

    public float visibility(float partial) {
        return 1;
    }

    public float deathProgress(float partial) {
        return isDeadOrDying() ? Math.min(1, (deathTime + partial) / pixelDeathTicks()) : 0;
    }

    public final float opacity(float partial) {
        if (!isDeadOrDying()) return visibility(partial);
        float t = Math.min(1, deathProgress(partial) * 1.32F);
        return 1 - t * t * (3 - 2 * t);
    }

    protected void afterDissolve(ServerLevel world) {
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        setDeltaMovement(0, 0, 0);
        if (deathTime >= pixelDeathTicks() && !isRemoved() && level() instanceof ServerLevel world) {
            afterDissolve(world);
            remove(RemovalReason.KILLED);
        }
    }
}
