package com.benji.oasiso.common.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;

public abstract class PixelDeathMob extends PathfinderMob implements PixelDissolve {
    protected PixelDeathMob(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    protected void afterDissolve(ServerLevel world) {
    }

    @Override
    protected void tickDeath() {
        PixelDissolve.tick(this, this::afterDissolve);
    }
}
