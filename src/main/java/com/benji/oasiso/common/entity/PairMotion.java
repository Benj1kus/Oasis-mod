package com.benji.oasiso.common.entity;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

final class PairMotion {
    private PairMotion() {
    }

    static boolean carried(ServerPlayer p) {
        return !p.level().getEntitiesOfClass(KetelEntity.class, p.getBoundingBox().inflate(5), k -> k.isAlive() && k.dragging(p)).isEmpty();
    }

    static boolean push(ServerPlayer p, Vec3 delta) {
        if (p.isPassenger()) p.stopRiding();
        Vec3 old = p.position();
        p.setDeltaMovement(Vec3.ZERO);
        p.move(MoverType.SELF, delta);
        boolean stopped = p.horizontalCollision || p.position().distanceToSqr(old) < .001;
        if (p.position().distanceToSqr(old) > .0001)
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
        p.hurtMarked = true;
        var floor = p.getOnPos();
        var state = p.level().getBlockState(floor);
        if (!state.isAir())
            p.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state).setPos(floor), p.getX(), p.getY() + .08, p.getZ(), 5, .25, .08, .25, .12);
        return stopped;
    }
}
