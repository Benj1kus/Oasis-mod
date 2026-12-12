package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public class AzavilWarEntity extends AbstractAzavilEntity {
    private static final float BLOCK_CHANCE = 0.30F;
    private static final int ATTACK_TICKS = BLEND + 15;
    private static final int HIT_TICK = BLEND + 8;
    private static final double REACH = 2.0;
    private long nextAttack;
    private long nextPath;
    private LivingEntity swingTarget;

    public AzavilWarEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.20D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel server) || !isAlive() || isNoAi()
                || amount <= 0 || isInvulnerableTo(source)) {
            return super.hurt(source, amount);
        }
        boolean blocked = random.nextFloat() < BLOCK_CHANCE;
        if (!blocked) {
            boolean damaged = super.hurt(source, amount);
            if (!damaged || !isAlive()) return damaged;
        }

        if (source.getEntity() instanceof LivingEntity attacker && attacker != this && canAttack(attacker)) {
            leavePair();
            if (action() == Action.CLAP) start(Action.FREE, 0);
            setTarget(attacker);
            nextPath = 0;
        }
        if (blocked) {
            leavePair();
            swingTarget = null;
            start(Action.BLOCK, BLEND + 10);
            playSound(SoundEvents.ANVIL_LAND, 0.32F, 1.55F + random.nextFloat() * 0.3F);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.65), getZ(),
                    12, 0.32, 0.25, 0.32, 0.12);
            return false;
        }
        return true;
    }

    @Override
    protected boolean tickDefense(long now) {
        LivingEntity target = getTarget();
        if (target != null && (target.level() != level() || !target.isAlive() || !canAttack(target)
                || distanceToSqr(target) > 30 * 30)) {
            setTarget(null);
            target = null;
        }
        if (target != null) face(target);
        if (action() == Action.BLOCK && now < actionEnd) return true;
        if (action() == Action.ATTACK && now < actionEnd) {
            if (now == actionEnd - ATTACK_TICKS + HIT_TICK && target != null
                    && target == swingTarget && inReach(target)) {
                swingTarget = null;
                doHurtTarget(target);
            }
            return true;
        }
        if (action() == Action.BLOCK || action() == Action.ATTACK) {
            swingTarget = null;
            start(Action.FREE, 0);
        }
        if (target == null) {
            if (action() == Action.RUN) start(Action.FREE, 0);
            return false;
        }
        if (inReach(target)) {
            if (action() == Action.RUN) start(Action.FREE, 0);
            if (now >= nextAttack) {
                swingTarget = target;
                start(Action.ATTACK, ATTACK_TICKS);
                nextAttack = now + 24;
            }
        } else if (action() != Action.RUN || now >= nextPath) {
            if (action() != Action.RUN) start(Action.RUN, 0);
            getNavigation().moveTo(target, 1.35);
            nextPath = now + 7;
        }
        return true;
    }

    private boolean inReach(LivingEntity target) {
        return distanceToSqr(target) <= REACH * REACH && hasLineOfSight(target);
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/emissive/azavil_war_emissive.png");
    }
}
