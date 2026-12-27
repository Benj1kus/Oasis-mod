package com.benji.oasiso.common.entity;

import com.benji.oasiso.ModSounds;
import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.ai.BrotherReward;
import com.benji.oasiso.common.cutscene.CutsceneActor;
import com.benji.oasiso.common.cutscene.CutsceneServer;
import com.benji.oasiso.common.queen.QueenDuel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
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
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class RalseiaEntity extends Monster implements PixelDissolve, MiniBossHealthBar, CutsceneActor {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public RalseiaEntity(EntityType<? extends Mob> type, Level level) {
        super((EntityType<? extends Monster>) type, level);
    }

    @Override
    public boolean showMiniBossHealthBar() {
        return isAlive() && !inIntro();
    }


    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final int BLEND = 3;

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 600.0D).add(Attributes.MOVEMENT_SPEED, 0.25D).add(Attributes.KNOCKBACK_RESISTANCE, 1.5D).add(Attributes.ATTACK_DAMAGE, 15.0D).add(Attributes.FOLLOW_RANGE, 30.0D);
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
    private static final int THROW = 7, JUMP = 8, PUNCH = 9, ROTATE = 10, RUN = 11;
    private static final int INTRO = 12, APPROACH = 13, QTE = 14, WIN = 15, LOSE = 16, RECOVER = 17;
    private static final int DUEL = 5;
    private static final float QTE_CHANCE = .30F;
    private static final double QTE_REACH = 5.0;
    private static final ResourceLocation BARREL = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "chests/ralseia_barrel");
    private static final ResourceLocation INTRO_ID = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "ralseia");
    private static final EntityDataAccessor<Long> INTRO_AT = SynchedEntityData.defineId(RalseiaEntity.class, EntityDataSerializers.LONG);
    private final QueenDuel duel = new QueenDuel(this);
    private boolean introDone;
    private static final int NORMAL = 0, COMBO = 1, TOSS = 2, SPIN = 3, STRAFE = 4;
    private static final int PASSES = 3;
    private static final double RUN_RADIUS = 8.5, RUN_SPEED = .62;
    private static final float[] ENTRY_ANGLES = {.78F, -.78F, 1.57F, -1.57F, 0F, 2.36F, -2.36F, 3.14F};
    private static final double[] RUN_RADII = {RUN_RADIUS, 6.0, 11.0};
    private int passes, arcTicks, blockedEntries;
    private Vec3 arcCenter, arcStart;
    private static final int THROW_KEY = 13, JUMP_KEY = 13, PUNCH_KEY = 15, RISE_TICKS = 11;
    private static final float TRACK_DEGREES = 1.3F;
    private static final int MELEE_KEY = 9, SHOT_PERIOD = 2;
    private static final int ONE_START = 25, ONE_END = 67, TWO_START = 15, TWO_END = 56;
    private static final double SPREAD = 1.18;
    private static final double REACH = 3.6, DASH_SPEED = 2.48;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(RalseiaEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation[] CLIPS = {IDLE, once("attack"), once("onegun"), once("twogun"), once("prepare"), once("dash"), once("break"), once("break_throw"), once("jump"), once("jump_punch"), once("rotate_attack"), RawAnimation.begin().thenLoop("dash_run"), once("intro"), WALK, RawAnimation.begin().thenLoop("qte"), once("qte_win"), once("qte_lose"), IDLE};

    private static RawAnimation once(String clip) {
        return RawAnimation.begin().thenPlayAndHold(clip);
    }

    private final List<RalseiaBolt> bolts = new ArrayList<>();
    private int age, cooldown = 18, nextStep;
    private ServerPlayer victim;
    private Vec3 aim, heading = Vec3.ZERO;
    private double remaining, speed;
    private float facing;
    private int plan;
    private boolean aerialLanding;
    private Vec3 launch, apex, holdPoint;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, READY);
        entityData.define(INTRO_AT, 0L);
    }

    private boolean inIntro() {
        return entityData.get(ACTION) == INTRO;
    }

    @Override
    public void setCutscene(String animation, long startTick) {
        introDone = true;
        facing = getYRot();
        entityData.set(INTRO_AT, startTick);
        begin(INTRO);
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void endCutscene() {
        if (!inIntro()) return;
        entityData.set(INTRO_AT, 0L);
        finish();
        cooldown = 16;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("RalseiaIntroDone", introDone);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        introDone = tag.getBoolean("RalseiaIntroDone");
    }

    private void startIntro() {
        if (introDone || !isAlive() || isNoAi() || level().isClientSide) return;
        for (Player p : level().players()) {
            if (p.isAlive() && !p.isSpectator() && distanceToSqr(p) <= 32 * 32) {
                introDone = true;
                CutsceneServer.begin(this, INTRO_ID);
                break;
            }
        }
    }

    @Override
    public boolean isPushable() {
        return super.isPushable() && !inIntro() && !duel.active();
    }

    private void tickDuel() {
        getNavigation().stop();
        switch (duel.advance()) {
            case FLIGHT -> {
                if (++age >= 30) entityData.set(ACTION, RECOVER);
            }
            case WALK -> {
                turn(duel.player().position(), 30);
                entityData.set(ACTION, APPROACH);
            }
            case MASH -> {
                turn(duel.player().position(), 30);
                entityData.set(ACTION, QTE);
            }
            case SUCCESS -> {
                if (entityData.get(ACTION) == QTE) {
                    playSound(SoundEvents.ANVIL_LAND, 0.65F, 1.15F);
                }

                entityData.set(ACTION, duel.recovering() ? RECOVER : WIN);
            }

            case FAILURE -> {
                if (entityData.get(ACTION) == QTE) {
                    playSound(ModSounds.KETEL_STEP.get(), 1.6F, 0.65F);
                }

                entityData.set(ACTION, duel.recovering() ? RECOVER : LOSE);
            }
            case END -> finish();
        }
    }

    public boolean dashing() {
        return isAlive() && entityData.get(ACTION) == DASH;
    }

    public boolean braking() {
        return isAlive() && entityData.get(ACTION) == BRAKE;
    }

    private void begin(int action) {
        getNavigation().stop();
        entityData.set(ACTION, action);
        age = 0;
        if (action == DASH && !level().isClientSide) {
            playSound(ModSounds.BETEL_DASH.get(), 1.5F, 1.0F);
        }
    }

    @Override
    protected void tickDeath() {
        PixelDissolve.tick(this, world -> BrotherReward.finish(world, this, BARREL));
    }

    private void finish() {
        duel.close();
        begin(READY);
        cooldown = 21 + random.nextInt(22);
        victim = null;
        aim = null;
        plan = NORMAL;
        launch = apex = holdPoint = arcCenter = arcStart = null;
    }

    private Vec3 horizontal(Vec3 to) {
        Vec3 d = to.subtract(position()).multiply(1, 0, 1).normalize();
        return d.lengthSqr() > .1 ? d : Vec3.directionFromRotation(0, getYRot());
    }

    private void turn(Vec3 to, float limit) {
        Vec3 d = horizontal(to);
        float desired = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        facing = Mth.approachDegrees(facing, desired, limit);
        setYRot(facing);
        yBodyRot = yHeadRot = facing;
    }

    @Override
    public void tick() {
        startIntro();
        super.tick();
        if (level() instanceof ServerLevel world) {
            if (aerialLanding && onGround() && entityData.get(ACTION) == READY) aerialLanding = false;
            if (!inIntro() && (isNoAi() || !isAlive()) && entityData.get(ACTION) != READY) finish();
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
        if (a == INTRO) return;
        if (duel.active()) {
            tickDuel();
            return;
        }
        if (a >= APPROACH || (plan == DUEL && age >= MELEE_KEY)) {
            finish();
            return;
        }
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
                int roll = random.nextInt(12);
                plan = NORMAL;
                if (range <= REACH) {
                    if (random.nextFloat() < QTE_CHANCE && !QueenDuel.held(p)) plan = DUEL;
                    begin(ATTACK);
                } else if (onGround() && range <= 21 && roll >= 10) {
                    plan = STRAFE;
                    passes = blockedEntries = 0;
                    begin(PREPARE);
                } else if (onGround() && roll < 2) {
                    plan = SPIN;
                    begin(JUMP);
                } else if (onGround() && range <= 21 && roll < 6) {
                    plan = roll == 2 ? COMBO : roll == 3 ? TOSS : NORMAL;
                    begin(PREPARE);
                } else begin(random.nextBoolean() ? ONE : TWO);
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
            if (t >= 14) {
                if (plan == STRAFE && passes < PASSES && runTargetValid()) startEntry();
                else finish();
            }
            return;
        }
        if (a == DASH || a == RUN) return;
        if (victim == null || victim.isRemoved() || !victim.isAlive() || victim.level() != level() || !canAttack(victim)) {
            finish();
            return;
        }
        if (a == THROW) {
            throwStep(t);
        } else if (a == JUMP || a == PUNCH || a == ROTATE) {
            airStep(a, t);
        } else if (a == ATTACK) {
            if (t <= MELEE_KEY) turn(victim.position(), 36);
            if (t == MELEE_KEY) {
                if (plan == DUEL && distanceTo(victim) <= QTE_REACH && hasLineOfSight(victim) && duel.launch(victim))
                    return;
                plan = NORMAL;
                if (distanceTo(victim) <= REACH && hasLineOfSight(victim) && !QueenDuel.held(victim))
                    strike(victim, 3.42, .67);
            }
            if (t >= 30) finish();
        } else if (a == PREPARE) {
            turn(victim.position(), 30);
            if (t >= 14) {
                if (plan == STRAFE) {
                    startEntry();
                    return;
                }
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
            } else if (t < end && hasLineOfSight(victim)) {
                Vec3 drift = victim.position().subtract(aim).scale(.075);
                if (drift.lengthSqr() > .18 * .18) drift = drift.normalize().scale(.18);
                aim = aim.add(drift);
                turn(aim, TRACK_DEGREES);
            }
            if (t >= start && t < end && (t - start) % SHOT_PERIOD == 0) {
                int barrel = ((t - start) / SHOT_PERIOD) % 4;
                fire(dual ? 4 + barrel : barrel);
                if (dual) fire(8 + barrel);
            }
            if (t >= (dual ? 70 : 80)) {
                // A stationary volley replaces just one pass in a confined arena.
                if (plan == STRAFE && ++passes < PASSES && runTargetValid()) begin(PREPARE);
                else finish();
            }
        }
    }

    private void throwStep(int t) {
        if (t <= THROW_KEY) turn(victim.position(), 25);
        if (t == THROW_KEY) {
            if (distanceToSqr(victim) > 64 || !hasLineOfSight(victim) || victim.isPassenger()) {
                finish();
                return;
            }
            Vec3 toward = horizontal(victim.position());
            heading = toward;
            holdPoint = victim.position().add(0, 10, 0);
            victim.fallDistance = 0;
            victim.setDeltaMovement(0, 1.34, 0);
            victim.hurtMarked = true;
        }
        if (t >= 26) {
            if (plan == COMBO) begin(JUMP);
            else finish();
        }
    }

    private boolean holdPlayer(int elapsed) {
        if (victim.isPassenger() || victim.isFallFlying() || victim.distanceToSqr(holdPoint) > 16 || victim.onGround() || victim.isInWater())
            return false;
        Vec3 anchor = holdPoint.add(0, .16 * Math.sin(elapsed * .32), 0);
        Vec3 correction = anchor.subtract(victim.position()).scale(.48);
        if (correction.lengthSqr() > 1 || !level().noCollision(victim, victim.getBoundingBox().move(correction)))
            return false;
        victim.fallDistance = 0;
        victim.setDeltaMovement(correction);
        victim.hurtMarked = true;
        return true;
    }

    private void airStep(int a, int t) {
        if (plan == COMBO && (a == JUMP || (a == PUNCH && t <= PUNCH_KEY))) {
            if (!holdPlayer(a == JUMP ? t : t + JUMP_KEY + RISE_TICKS)) {
                finish();
                return;
            }
        }
        if (a == JUMP) {
            if (t < JUMP_KEY) {
                if (plan == COMBO) turn(victim.position(), 30);
                return;
            }
            if (t == JUMP_KEY) {
                if (!onGround()) {
                    finish();
                    return;
                }
                launch = position();
                apex = plan == SPIN ? launch.add(0, 10, 0) : holdPoint.subtract(heading.scale(1.25)).add(0, 1.9, 0);
                if (!level().noCollision(this, getBoundingBox().move(apex.subtract(launch)))) {
                    finish();
                    return;
                }
                aerialLanding = true;
                RalseiaVolley.crater((ServerLevel) level(), launch, -1);
            }
            if (t >= JUMP_KEY + RISE_TICKS) begin(plan == SPIN ? ROTATE : PUNCH);
        } else if (a == PUNCH) {
            if (t == PUNCH_KEY && distanceToSqr(victim) < 25 && hasLineOfSight(victim)) {
                doHurtTarget(victim);
                if (victim.isAlive()) {
                    victim.setDeltaMovement(heading.x * 1.05, -2.2, heading.z * 1.05);
                    victim.hurtMarked = true;
                    RalseiaLanding.watch(victim);
                }
            }
            if (t >= 25) finish();
        } else if (a == ROTATE) {
            if (t >= 5 && t < 60 && (t - 5) % SHOT_PERIOD == 0) {
                float yaw = facing - (t - 5) * 1080F / 55F;
                int port = (t - 5) / SHOT_PERIOD % 4;
                double radius = 5 + 3.6 * (1 + Math.cos((t - 5) * Math.PI / 27.5));
                for (int hand = 0; hand < 2; hand++) {
                    Vec3 radial = Vec3.directionFromRotation(0, yaw + (hand == 0 ? 90 : -90));
                    Vec3 goal = launch.add(radial.scale(radius + random.nextDouble() * 1.6 - .8));
                    RalseiaBolt.launch((ServerLevel) level(), this, 12 + port + hand * 4, yaw, goal, bolts);
                }
            }
            if (t >= 60) finish();
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        if (aerialLanding) {
            aerialLanding = false;
            return false;
        }
        return super.causeFallDamage(distance, multiplier, source);
    }

    private void fly(int action) {
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        if (action != JUMP) return;
        double f = (age - JUMP_KEY + 1) / (double) RISE_TICKS;
        Vec3 next = launch.lerp(apex, f);
        next = new Vec3(next.x, Mth.lerp(f * (2 - f), launch.y, apex.y), next.z);
        move(MoverType.SELF, next.subtract(position()));
        if (distanceToSqr(next) > .05) finish();
    }

    public boolean runningBurst() {
        return isAlive() && entityData.get(ACTION) == RUN;
    }

    private boolean runTargetValid() {
        return victim != null && victim.isAlive() && !victim.isRemoved() && victim.level() == level() && canAttack(victim) && distanceToSqr(victim) <= 40 * 40;
    }

    private boolean clearAt(Vec3 offset) {
        if (!safeFloor(offset)) return false;
        var box = getBoundingBox().move(offset).deflate(1.0E-5);
        return level().getWorldBorder().isWithinBounds(box)
                && (!level().getBlockCollisions(this, box).iterator().hasNext()
                || !level().getBlockCollisions(this, box.move(0, 1, 0)).iterator().hasNext());
    }

    private boolean clearRoute(Vec3 center, Vec3 radial) {
        Vec3 entry = center.add(radial);
        double length = entry.length();
        if (length < 1 || length > DASH_SPEED * 16) return false;
        int samples = (int) Math.ceil(length);
        for (int i = 1; i <= samples; i++)
            if (!clearAt(entry.scale(i / (double) samples))) return false;

        int ticks = (int) Math.ceil(Math.PI * radial.length() / RUN_SPEED);
        for (int i = 1; i <= ticks; i++)
            if (!clearAt(center.add(radial.yRot((float) (Math.PI * i / ticks))))) return false;
        return true;
    }

    private void startEntry() {
        if (!runTargetValid()) {
            finish();
            return;
        }
        Vec3 center = victim.position().subtract(position()).multiply(1, 0, 1);
        Vec3 outward = horizontal(victim.position()).scale(-1);
        if (blockedEntries < 2) {
            for (double radius : RUN_RADII) {
                for (int i = 0; i < ENTRY_ANGLES.length; i++) {
                    float angle = ENTRY_ANGLES[(i + blockedEntries) % ENTRY_ANGLES.length];
                    Vec3 radial = outward.yRot(angle).scale(radius);
                    if (!clearRoute(center, radial)) continue;
                    arcCenter = position().add(center);
                    arcStart = radial;
                    Vec3 entry = center.add(radial);
                    heading = entry.normalize();
                    remaining = entry.length();
                    speed = Math.min(DASH_SPEED, remaining / 4);
                    turn(position().add(entry), 180);
                    begin(DASH);
                    return;
                }
            }
        }
        blockedEntries = 0;
        speed = 0;
        aim = victim.position();
        begin(ONE);
    }

    private void enterArc() {
        arcTicks = (int) Math.ceil(Math.PI * arcStart.length() / RUN_SPEED);
        aim = victim.position();
        begin(RUN);
    }

    private void brakePass(boolean blocked) {
        if (blocked) {
            blockedEntries++;
            speed = 0;
        } else {
            passes++;
            blockedEntries = 0;
            speed = RUN_SPEED * .94;
        }
        begin(BRAKE);
    }

    private void moveStrafe(Vec3 step) {
        float previous = maxUpStep();
        try {
            setMaxUpStep(Math.max(previous, 1.0F));
            move(MoverType.SELF, step);
        } finally {
            setMaxUpStep(previous);
        }
    }

    private void runArc() {
        double f = Math.min(1, age / (double) arcTicks);
        Vec3 radial = arcStart.yRot((float) (Math.PI * f));
        Vec3 next = arcCenter.add(radial);
        Vec3 step = next.subtract(position()).multiply(1, 0, 1);
        if (step.lengthSqr() > RUN_SPEED * RUN_SPEED * 2.25 || !safeFloor(step)) {
            brakePass(true);
            return;
        }
        heading = new Vec3(radial.z, 0, -radial.x).normalize();
        turn(position().add(heading), 35);
        moveStrafe(step);
        if (horizontalCollision) {
            brakePass(true);
            return;
        }
        if (hasLineOfSight(victim)) {
            aim = aim.lerp(victim.position(), .17);
            if ((age - 1) % SHOT_PERIOD == 0) {
                int shot = (age - 1) / SHOT_PERIOD;
                fire(20 + (shot % 2) * 4 + (shot / 2) % 4);
            }
        }
        if (age >= arcTicks) brakePass(false);
    }

    private boolean safeFloor(Vec3 step) {
        Vec3 foot = position().add(step);
        var support = new net.minecraft.world.phys.AABB(foot.x - .30, foot.y - 1.35, foot.z - .30, foot.x + .30, foot.y + .05, foot.z + .30);
        return level().getBlockCollisions(this, support).iterator().hasNext();
    }

    private void runMotion(int action) {
        if (!runTargetValid()) {
            finish();
            return;
        }
        if (action == RUN) {
            runArc();
            return;
        }
        boolean entry = action == DASH;
        Vec3 step = heading.scale(entry && remaining <= speed + .05 ? remaining : speed);
        if (!safeFloor(step)) {
            if (entry) brakePass(true);
            else speed = 0;
            return;
        }
        moveStrafe(step);
        if (!entry) {
            speed = horizontalCollision ? 0 : speed * .77;
        } else {
            remaining -= step.length();
            if (horizontalCollision || (age >= 16 && remaining >= .05)) brakePass(true);
            else if (remaining < .05) enterArc();
        }
    }

    private void fire(int index) {
        double theta = random.nextDouble() * 2 * Math.PI;
        double radius = Math.sqrt(random.nextDouble()) * SPREAD;
        Vec3 goal = aim.add(radius * Math.cos(theta), .12, radius * Math.sin(theta));
        RalseiaBolt.launch((ServerLevel) level(), this, index, facing, goal, bolts);
    }

    private void strike(ServerPlayer p, double horizontalPower, double verticalPower) {
        Vec3 d = dashing() ? heading : horizontal(p.position());
        if (!doHurtTarget(p)) return;
        p.setDeltaMovement(d.x * horizontalPower, verticalPower, d.z * horizontalPower);
        p.hurtMarked = true;
    }

    @Override
    public void travel(Vec3 input) {
        if (inIntro()) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (!level().isClientSide && duel.active()) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (entityData.get(ACTION) == APPROACH) {
                Vec3 delta = duel.player().position().subtract(position()).multiply(1, 0, 1);
                double step = Mth.clamp(delta.length() - duel.stopDistance(), 0, .42);
                move(MoverType.SELF, delta.normalize().scale(step));
                if (horizontalCollision && onGround()) getJumpControl().jump();
            }
            super.travel(Vec3.ZERO);
            return;
        }
        if (level().isClientSide || !isAlive() || isNoAi() || entityData.get(ACTION) == READY) {
            super.travel(input);
            return;
        }
        int action = entityData.get(ACTION);
        if ((action == JUMP && age >= JUMP_KEY) || action == PUNCH || action == ROTATE) {
            fly(action);
            return;
        }
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (plan == STRAFE && (action == DASH || action == RUN || action == BRAKE)) {
            runMotion(action);
        } else if (dashing() || braking()) {
            boolean rush = dashing();
            Vec3 old = position();
            var box = getBoundingBox();
            move(MoverType.SELF, heading.scale(rush ? Math.min(remaining, speed) : speed));
            remaining -= position().subtract(old).horizontalDistance();
            if (rush) {
                boolean hit = victim != null && victim.level() == level() && canAttack(victim) && box.minmax(getBoundingBox()).inflate(.15).intersects(victim.getBoundingBox()) && hasLineOfSight(victim);
                if (hit && plan == NORMAL) strike(victim, 1.11, .34);
                if (hit || horizontalCollision || remaining < .05 || age >= 16) {
                    if (plan != NORMAL && victim != null && victim.isAlive() && victim.level() == level() && distanceToSqr(victim) <= 64 && hasLineOfSight(victim)) {
                        speed = 0;
                        begin(THROW);
                    } else {
                        speed = horizontalCollision ? 0 : .57;
                        begin(BRAKE);
                    }
                }
            } else speed = horizontalCollision ? 0 : speed * .77;
        }
        super.travel(Vec3.ZERO);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        var controller = new AnimationController<RalseiaEntity>(this, "controller", BLEND, event -> {
            int action = entityData.get(ACTION);

            if (action == INTRO && level().getGameTime() < entityData.get(INTRO_AT)) return event.setAndContinue(IDLE);

            return event.setAndContinue(action == READY ? (event.isMoving() ? WALK : IDLE) : CLIPS[action]);
        });

        controller.setCustomInstructionKeyframeHandler(event -> {
            String key = event.getKeyframeData().getInstructions();

            if (level().isClientSide && isAlive() && !isSilent() && entityData.get(ACTION) == QTE && key.contains("qte_punch")) {

                level().playLocalSound(getX(), getY(), getZ(), ModSounds.KETEL_STEP.get(), getSoundSource(), 1.3F, 1.0F, false);
            }
        });

        controllers.add(controller);
    }

    @Override
    protected SoundEvent getAmbientSound() {

        SoundEvent[] sounds = {ModSounds.BROS_IDLE1.get(), ModSounds.BROS_IDLE2.get(), ModSounds.BROS_IDLE3.get()};

        return sounds[this.random.nextInt(sounds.length)];
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return ModSounds.TITANA_HIT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.BROS_DEAD.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState blockIn) {
        this.playSound(ModSounds.KETEL_STEP.get(), 1.0F, 1.0F);
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/emissive/ralseia_emissive.png");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
