package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.ModSounds;
import com.benji.oasiso.common.queen.QueenBurst;
import com.benji.oasiso.registry.ModEntities;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.tags.DamageTypeTags;

public class QueenProjEntity extends PathfinderMob implements GeoEntity, GlowmaskEntity {
    private static final EntityDataAccessor<Boolean> ARC = SynchedEntityData.defineId(QueenProjEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double GRAVITY = .057, SPEED = .54;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private ScarabQueenEntity queen;
    private Player deflector;
    private Vec3 correction = Vec3.ZERO;
    private int correctionTicks;

    public QueenProjEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 5).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.FOLLOW_RANGE, 30);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ARC, true);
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
    public boolean ignoreExplosion() {
        return true;
    }

    @Override
    public float getPickRadius() {
        return .32F;
    }

    public static void launch(ScarabQueenEntity boss, Vec3 origin, ServerPlayer target, boolean arc) {
        ServerLevel world = target.serverLevel();
        QueenProjEntity shot = ModEntities.QUEEN_PROJ.get().create(world);
        if (shot == null) return;
        shot.queen = boss;
        shot.entityData.set(ARC, arc);
        shot.setPos(origin.add(0, -shot.getBbHeight() * .5, 0));
        Vec3 d = target.getBoundingBox().getCenter().subtract(origin);
        int ticks = Mth.clamp((int) Math.ceil(d.horizontalDistance() / .5), 18, 36);
        Vec3 velocity = arc ? d.scale(1.0 / ticks).add(0, GRAVITY * (ticks - 1) * .5, 0) : d.normalize().scale(SPEED);
        shot.setDeltaMovement(velocity);
        shot.face(velocity);
        shot.yBodyRotO = shot.yBodyRot;
        shot.xRotO = shot.getXRot();
        world.addFreshEntity(shot);
        if (arc) {
            QueenBurst.impact(world, origin, velocity, 0);
            world.playSound(null, origin.x, origin.y, origin.z, ModSounds.SCARABQ_SHOT.get(), SoundSource.HOSTILE, 1.65F, .96F + world.random.nextFloat() * .08F);
        }
    }

    private void face(Vec3 v) {
        if (v.lengthSqr() < 1e-8) return;
        yBodyRot = yHeadRot = (float) Math.toDegrees(Math.atan2(-v.x, v.z));
        setYRot(yBodyRot);
        setXRot((float) -Math.toDegrees(Math.atan2(v.y, v.horizontalDistance())));
    }

    @Override
    public void recreateFromPacket(net.minecraft.network.protocol.game.ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
        face(getDeltaMovement());
        yBodyRotO = yBodyRot;
        xRotO = getXRot();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        Vec3 destination = new Vec3(x, y, z);
        if (teleport || position().distanceToSqr(destination) > 9) {
            setPos(destination);
            correctionTicks = 0;
        } else {
            correction = destination.subtract(position()).scale(.5);
            correctionTicks = 2;
        }
    }

    @Override
    public void tick() {
        baseTick();
        if (isRemoved()) return;
        Vec3 v = getDeltaMovement();
        yBodyRotO = yBodyRot;
        xRotO = getXRot();
        face(v);
        if (level() instanceof ServerLevel world) {
            if (tickCount > 110 || queen == null) {
                discard();
                return;
            }
            Vec3 hit = collision(v);
            if (hit != null) {
                blast(world, hit);
                return;
            }
        }
        Vec3 step = correctionTicks > 0 ? v.add(correction) : v;
        if (correctionTicks > 0) correctionTicks--;
        setPos(position().add(step));
        if (entityData.get(ARC)) setDeltaMovement(v.add(0, -GRAVITY, 0));
    }

    private Vec3 collision(Vec3 velocity) {
        AABB box = getBoundingBox(), sweep = box.expandTowards(velocity).inflate(.001);
        Vec3 start = box.getCenter(), end = start.add(velocity), nearest = null;
        double r = getBbWidth() * .5;
        for (var shape : level().getBlockCollisions(this, sweep)) {
            for (AABB part : shape.toAabbs()) {
                nearest = closer(part.inflate(r), start, end, nearest);
            }
        }
        for (Entity e : level().getEntities(this, sweep, e -> e.isAlive() && !e.isSpectator() && !(e instanceof QueenProjEntity) && e != deflector && (e != queen || deflector != null) && (e.canBeHitByProjectile() || e.isPickable()))) {
            nearest = closer(e.getBoundingBox().inflate(r), start, end, nearest);
        }
        return nearest;
    }

    private static Vec3 closer(AABB box, Vec3 start, Vec3 end, Vec3 old) {
        if (box.contains(start)) return start;
        Vec3 hit = box.clip(start, end).orElse(null);
        return hit != null && (old == null || start.distanceToSqr(hit) < start.distanceToSqr(old)) ? hit : old;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof Player p) || p.isSpectator() || deflector != null || isRemoved() || p.distanceToSqr(this) > 36)
            return false;
        if (level() instanceof ServerLevel world) {
            deflector = p;
            entityData.set(ARC, true);
            Vec3 back = getDeltaMovement().multiply(-1, 0, -1).normalize();
            if (back.lengthSqr() < .01) back = p.getLookAngle().multiply(1, 0, 1).normalize();
            Vec3 velocity = back.scale(.78).add(0, .38, 0);
            setDeltaMovement(velocity);
            face(velocity);
            hurtMarked = hasImpulse = true;
            QueenBurst.impact(world, getBoundingBox().getCenter(), velocity, 1);
            playSound(SoundEvents.SHIELD_BLOCK, .85F, 1.6F);
        }
        return true;
    }

    private void blast(ServerLevel world, Vec3 at) {
        if (isRemoved()) return;
        Entity source = deflector == null ? queen : this;
        DamageSource damage = damageSources().explosion(this, deflector == null ? queen : deflector);
        Explosion blast = new Explosion(world, source, damage, null, at.x, at.y, at.z, 4F, false, Explosion.BlockInteraction.KEEP);
        discard();
        if (net.minecraftforge.event.ForgeEventFactory.onExplosionStart(world, blast)) return;
        blast.explode();
        for (Player hit : blast.getHitPlayers().keySet()) {
            if (hit instanceof ServerPlayer p) {
                p.hurtMarked = true;
                p.connection.send(new ClientboundSetEntityMotionPacket(p));
            }
        }
        QueenBurst.impact(world, at, Vec3.ZERO, 2);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3F, .78F + random.nextFloat() * .22F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0, e -> e.setAndContinue(IDLE)));
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/queen_proj.png");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
    @Mod.EventBusSubscriber(modid = Oasiso.MODID)
    public static final class ExplosionLimiter {

        private static final float MAX_DAMAGE = 16.0F;

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void limitDamage(LivingHurtEvent event) {
            if (!(event.getEntity() instanceof Player)) return;

            DamageSource source = event.getSource();

            if (!source.is(DamageTypeTags.IS_EXPLOSION)) return;
            if (!(source.getDirectEntity() instanceof QueenProjEntity)) return;

            event.setAmount(Math.min(event.getAmount(), MAX_DAMAGE));
        }
    }
}
