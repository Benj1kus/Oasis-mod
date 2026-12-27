package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.MoverType;
import net.minecraft.sounds.SoundEvents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class RalseiaEntity extends Monster implements GeoEntity, GlowmaskEntity, MiniBossHealthBar  {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public RalseiaEntity(EntityType<? extends Mob> type, Level level) {
        super((EntityType<? extends Monster>) type, level);
    }

    @Override
    public boolean showMiniBossHealthBar() {
        return isAlive();
    }


    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final int BLEND = 3;

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 600.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.5D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        var stroll = new WaterAvoidingRandomStrollGoal(this, .65);
        stroll.setInterval(240);
        goalSelector.addGoal(3, stroll);
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private static final int READY = 0, ATTACK = 1, ONE = 2, TWO = 3, PREPARE = 4, DASH = 5, BRAKE = 6;
    private static final int MELEE_KEY = 9, SHOT_PERIOD = 1;
    private static final int ONE_START = 25, ONE_END = 67, TWO_START = 15, TWO_END = 56;
    private static final double SPREAD = 1.18;
    private static final double REACH = 3.6, DASH_SPEED = 2.48;
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(RalseiaEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation[] CLIPS = {IDLE, once("attack"), once("onegun"), once("twogun"),
            once("prepare"), once("dash"), once("break")};
    private static RawAnimation once(String clip) {
        return RawAnimation.begin().thenPlayAndHold(clip);
    }

    private final List<RalseiaBolt> bolts = new ArrayList<>();
    private int age, cooldown = 18, nextStep;
    private ServerPlayer victim;
    private Vec3 aim, heading = Vec3.ZERO;
    private double remaining, speed;
    private float facing;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, READY);
    }

    public boolean dashing() { return isAlive() && entityData.get(ACTION) == DASH; }
    public boolean braking() { return isAlive() && entityData.get(ACTION) == BRAKE; }

    private void begin(int action) {
        getNavigation().stop();
        entityData.set(ACTION, action);
        age = 0;
    }

    private void finish() {
        begin(READY);
        cooldown = 21 + random.nextInt(22);
        victim = null;
        aim = null;
    }

    private Vec3 horizontal(Vec3 to) {
        Vec3 d = to.subtract(position()).multiply(1, 0, 1).normalize();
        return d.lengthSqr() > .1 ? d : Vec3.directionFromRotation(0, getYRot());
    }

    private void turn(Vec3 to, float limit) {
        Vec3 d = horizontal(to);
        float desired = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
        facing = Mth.approachDegrees(facing, desired, limit);
        setYRot(facing);
        yBodyRot = yHeadRot = facing;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel world) {
            bolts.removeIf(b -> b.advance(world, this));
            if (entityData.get(ACTION) != READY) {
                setYRot(facing);
                yHeadRot = yBodyRot = facing;
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        int a = entityData.get(ACTION);
        if (a == READY) {
            if (cooldown > 0) cooldown--;
            if (!(getTarget() instanceof ServerPlayer p) || !canAttack(p)) return;
            double range = distanceTo(p);
            facing = getYRot();
            turn(p.position(), 12);
            if (!hasLineOfSight(p)) {
                if (tickCount >= nextStep) {
                    getNavigation().moveTo(p, .68);
                    nextStep = tickCount + 40;
                }
                return;
            }
            if (cooldown == 0) {
                victim = p;
                aim = p.position();
                begin(range <= REACH ? ATTACK : range <= 21 && random.nextInt(4) == 0
                        ? PREPARE : random.nextBoolean() ? ONE : TWO);
            } else if (range > REACH && range < 10 && tickCount >= nextStep) {
                nextStep = tickCount + 70 + random.nextInt(50);
                Vec3 back = horizontal(p.position()).scale(-1.7).yRot(random.nextBoolean() ? .88F : -.88F);
                getNavigation().moveTo(getX() + back.x, getY(), getZ() + back.z, .58);
            }
            return;
        }
        getNavigation().stop();
        int t = ++age;
        if (a == BRAKE) {
            if (t >= 14) finish();
            return;
        }
        if (a == DASH) return;
        if (victim == null || !victim.isAlive() || victim.level() != level() || !canAttack(victim)) {
            finish();
            return;
        }
        if (a == ATTACK) {
            if (t <= MELEE_KEY) turn(victim.position(), 36);
            if (t == MELEE_KEY && distanceTo(victim) <= REACH && hasLineOfSight(victim))
                strike(victim, 1.71, .67);
            if (t >= 30) finish();
        } else if (a == PREPARE) {
            turn(victim.position(), 30);
            if (t >= 14) {
                heading = horizontal(victim.position());
                remaining = Math.min(22, position().subtract(victim.position()).horizontalDistance() + 1.6);
                speed = DASH_SPEED;
                begin(DASH);
            }
        } else {
            boolean dual = a == TWO;
            int start = dual ? TWO_START : ONE_START, end = dual ? TWO_END : ONE_END;
            if (t < start) {
                aim = aim.lerp(victim.position(), .28);
                turn(aim, 18);
            }
            if (t >= start && t < end && (t - start) % SHOT_PERIOD == 0) {
                int barrel = ((t - start) / SHOT_PERIOD) % 4;
                fire(dual ? 4 + barrel : barrel);
                if (dual) fire(8 + barrel);
                playSound(SoundEvents.FIREWORK_ROCKET_BLAST, .48F, 1.65F + random.nextFloat() * .18F);
            }
            if (t >= (dual ? 70 : 80)) finish();
        }
    }

    private void fire(int index) {
        double theta = random.nextDouble() * 2 * Math.PI;
        double radius = Math.sqrt(random.nextDouble()) * SPREAD;
        Vec3 goal = aim.add(radius * Math.cos(theta), .12, radius * Math.sin(theta));
        RalseiaBolt.launch((ServerLevel)level(), this, index, facing, goal, bolts);
    }

    private void strike(ServerPlayer p, double horizontalPower, double verticalPower) {
        Vec3 d = dashing() ? heading : horizontal(p.position());
        if (!doHurtTarget(p)) return;
        p.setDeltaMovement(d.x * horizontalPower, verticalPower, d.z * horizontalPower);
        p.hurtMarked = true;
    }

    @Override
    public void travel(Vec3 input) {
        if (level().isClientSide || !isAlive() || isNoAi() || entityData.get(ACTION) == READY) {
            super.travel(input);
            return;
        }
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (dashing() || braking()) {
            boolean rush = dashing();
            Vec3 old = position();
            var box = getBoundingBox();
            move(MoverType.SELF, heading.scale(rush ? Math.min(remaining, speed) : speed));
            remaining -= position().subtract(old).horizontalDistance();
            if (rush) {
                boolean hit = victim != null && victim.level() == level() && canAttack(victim)
                        && box.minmax(getBoundingBox()).inflate(.15).intersects(victim.getBoundingBox())
                        && hasLineOfSight(victim);
                if (hit) strike(victim, 1.11, .34);
                if (hit || horizontalCollision || remaining < .05 || age >= 16) {
                    speed = horizontalCollision ? 0 : .57;
                    begin(BRAKE);
                }
            } else speed = horizontalCollision ? 0 : speed * .77;
        }
        super.travel(Vec3.ZERO);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", BLEND, event -> {
            int action = entityData.get(ACTION);
            return event.setAndContinue(action == READY ? (event.isMoving() ? WALK : IDLE) : CLIPS[action]);
        }));
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(
                Oasiso.MODID,
                "textures/entity/emissive/ralseia_emissive.png"
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
