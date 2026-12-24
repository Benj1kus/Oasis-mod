package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BetelProjEntity extends PathfinderMob implements GeoEntity, GlowmaskEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public BetelProjEntity(EntityType<? extends Mob> type, Level level) {
        super((EntityType<? extends PathfinderMob>) type, level);
    }

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0D).add(Attributes.MOVEMENT_SPEED, 0.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.ATTACK_DAMAGE, 10.0D).add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    public static final double HALF = 98.0 / 32;
    private static final int FADE_TIME = 8;
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(BetelProjEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> FADING = SynchedEntityData.defineId(BetelProjEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(BetelProjEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(BetelProjEntity.class, EntityDataSerializers.FLOAT);
    private BetelEntity owner;
    private ServerPlayer target;
    private Vec3 direction = Vec3.ZERO, axis, side, up, source, lastTip, push;
    private int sign, flyTime, reflected;
    private double flightDistance;
    private float oldYaw, oldPitch;
    private Vec3 correction = Vec3.ZERO;
    private int steps;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(HELD, -1);
        entityData.define(FADING, -1L);
        entityData.define(YAW, 0F);
        entityData.define(PITCH, 0F);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !fading() && entityData.get(HELD) < 0;
    }

    @Override
    public boolean ignoreExplosion() {
        return true;
    }

    public boolean holds(Player p) {
        return entityData.get(HELD) == p.getId();
    }

    public boolean fading() {
        return entityData.get(FADING) >= 0;
    }

    public float visibility(float t) {
        return fading() ? Mth.clamp(1 - (level().getGameTime() - entityData.get(FADING) + t) / FADE_TIME, 0, 1) : 1;
    }

    public float yaw(float t) {
        return Mth.rotLerp(t, oldYaw, entityData.get(YAW));
    }

    public float pitch(float t) {
        return Mth.lerp(t, oldPitch, entityData.get(PITCH));
    }

    void launch(BetelEntity boss, ServerPlayer player, Vec3 origin, Vec3 aim, int handedness) {
        owner = boss;
        target = player;
        sign = handedness;
        source = lastTip = origin;
        axis = aim;
        side = new Vec3(aim.z, 0, -aim.x).normalize();
        if (side.lengthSqr() < .1) side = new Vec3(1, 0, 0);
        up = axis.cross(side).normalize();
        flightDistance = origin.distanceTo(player.getBoundingBox().getCenter());
        flyTime = Mth.clamp((int) Math.ceil(flightDistance / .94), 12, 33);
        place(origin, aim);
    }

    private void place(Vec3 tip, Vec3 dir) {
        direction = dir;
        entityData.set(YAW, (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        entityData.set(PITCH, (float) -Math.toDegrees(Math.atan2(dir.y, dir.horizontalDistance())));
        setPos(tip.subtract(dir.scale(HALF)));
        bounds(dir);
        lastTip = tip;
    }

    private void bounds(Vec3 dir) {
        Vec3 half = dir.scale(HALF);
        setBoundingBox(new AABB(position().subtract(half), position().add(half)).inflate(.43));
    }

    void fade() {
        if (fading()) return;
        entityData.set(HELD, -1);
        entityData.set(FADING, level().getGameTime());
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int count, boolean teleport) {
        Vec3 end = new Vec3(x, y, z);
        steps = teleport ? 1 : Math.min(3, Math.max(1, count));
        correction = end.subtract(position()).scale(1.0 / steps);
    }

    @Override
    public void tick() {
        baseTick();
        if (level().isClientSide) {
            if (steps > 0) {
                setPos(position().add(correction));
                steps--;
            }
            if (tickCount <= 1) {
                oldYaw = entityData.get(YAW);
                oldPitch = entityData.get(PITCH);
            } else {
                oldYaw = yaw(.65F);
                oldPitch = pitch(.65F);
            }
            bounds(Vec3.directionFromRotation(pitch(1), yaw(1)));
            return;
        }
        if (fading()) {
            if (visibility(0) <= 0) discard();
            return;
        }
        if (owner == null || owner.level() != level() || !owner.owns(this) || target.level() != level() || target.isRemoved() || !target.isAlive() || !owner.canAttack(target) || tickCount > 105) {
            fade();
            return;
        }
        if (reflected > 0) {
            Vec3 end = lastTip.add(direction.scale(1.1));
            if (--reflected == 0 || blocked(lastTip, end)) fade();
            else place(end, direction);
            return;
        }
        if (holds(target) && PairMotion.carried(target)) {
            fade();
            return;
        }
        if (holds(target)) {
            if (target.position().distanceToSqr(lastTip) > 16) {
                fade();
                return;
            }
            PairMotion.push(target, push.scale(.63));
            place(target.getBoundingBox().getCenter().subtract(push.scale(.34)), push);
            return;
        }
        if (tickCount > flyTime + 17) {
            fade();
            return;
        }
        Vec3 center = target.getBoundingBox().getCenter();
        double f = Math.min(1, tickCount / (double) flyTime);
        Vec3 next;
        if (f < .72) {
            double angle = sign * f * Math.PI * 3.4;
            double radius = 1.65 * Math.sin(Math.PI * f) * Mth.clamp((.83 - f) / .28, 0, 1);
            next = source.add(axis.scale(flightDistance * f)).add(side.scale(radius * Math.cos(angle))).add(up.scale(radius * Math.sin(angle) * .73));
        } else {
            Vec3 aim = center.subtract(lastTip);
            double turn = Mth.clamp((f - .7) * 4 + .34, .34, 1);
            Vec3 guided = direction.lerp(aim.normalize(), turn).normalize();
            next = lastTip.add(guided.scale(Math.min(1.33, aim.length())));
        }
        Vec3 delta = next.subtract(lastTip);
        Vec3 dir = delta.lengthSqr() < 1e-6 ? direction : delta.normalize();
        if (blocked(lastTip, next)) {
            fade();
            return;
        }
        AABB hit = target.getBoundingBox().inflate(.4);
        boolean contact = hit.contains(next) || hit.clip(lastTip, next).isPresent();
        for (int i = 1; !contact && i <= 16; i++) {
            double back = 2 * HALF * i / 16;
            Vec3 a = lastTip.subtract(direction.scale(back)), b = next.subtract(dir.scale(back));
            contact = (hit.contains(b) || hit.clip(a, b).isPresent()) && !blocked(next, b);
        }
        if (contact) {
            if (PairMotion.carried(target) || !owner.claim(this)) {
                fade();
                return;
            }
            push = target.position().subtract(owner.position()).multiply(1, 0, 1).normalize();
            if (push.lengthSqr() < .1) push = Vec3.directionFromRotation(0, owner.getYRot());
            entityData.set(HELD, target.getId());
            place(center.subtract(push.scale(.34)), push);
        } else place(next, dir);
    }

    private boolean blocked(Vec3 a, Vec3 b) {
        return level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.BLOCK;
    }

    @Override
    public boolean hurt(DamageSource src, float damage) {
        if (!(src.getDirectEntity() instanceof Player p) || p.isSpectator() || !isPickable() || reflected > 0)
            return false;
        if (!level().isClientSide) {
            Vec3 diff = p.getEyePosition().subtract(position());
            if (diff.subtract(direction.scale(Mth.clamp(diff.dot(direction), -HALF, HALF))).lengthSqr() > 25)
                return false;
            playSound(SoundEvents.ANVIL_LAND, .56F, 1.65F);
            reflected = 7;
            direction = direction.scale(-1);
            place(position().add(direction.scale(HALF)), direction);
        }
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0, event -> event.setAndContinue(IDLE)));
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/emissive/betel_emissive.png");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
