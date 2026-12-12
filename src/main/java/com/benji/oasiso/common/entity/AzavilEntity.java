package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public class AzavilEntity extends AbstractAzavilEntity {
    private static final float[] ESCAPE_ANGLES = {0, 30, -30, 60, -60, 85, -85};

    public AzavilEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0D).add(Attributes.MOVEMENT_SPEED, 0.20D).add(Attributes.KNOCKBACK_RESISTANCE, 0.2D).add(Attributes.ATTACK_DAMAGE, 0.0D).add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive() && !isNoAi() && source.getEntity() != null) {
            leavePair();
            flee(source.getEntity().position());
        }
        return hurt;
    }

    private void flee(Vec3 origin) {
        start(Action.FREE, 0);
        Vec3 away = position().subtract(origin).multiply(1, 0, 1).normalize();
        if (away.lengthSqr() < 0.01) away = Vec3.directionFromRotation(0, getYRot());
        int first = random.nextInt(3);
        for (float angle : ESCAPE_ANGLES) {
            Vec3 direction = away.yRot((float) Math.toRadians(angle));
            for (int i = 0; i < 3; i++) {
                int distance = 3 + (first + i) % 3;
                BlockPos target = BlockPos.containing(position().add(direction.scale(distance)));
                Path path = getNavigation().createPath(target, 0);
                if (path == null || !path.canReach() || path.getEndNode() == null) continue;
                Vec3 end = Vec3.atBottomCenterOf(path.getEndNode().asBlockPos());
                if (end.distanceToSqr(origin) <= position().distanceToSqr(origin)) continue;
                start(Action.RUN, 50);
                if (getNavigation().moveTo(path, 1.35)) return;
            }
        }
        start(Action.FREE, 0);
    }

    @Override
    protected boolean tickDefense(long now) {
        if (action() != Action.RUN) return false;
        if (now < actionEnd && !getNavigation().isDone()) return true;
        start(Action.FREE, 0);
        return false;
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/emissive/azavil_emissive.png");
    }
}
