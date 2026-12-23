package com.benji.oasiso.common.entity;

import com.benji.oasiso.ModSounds;
import com.benji.oasiso.common.entity.ai.ScarabQueenDeathReward;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.cutscene.CutsceneActor;
import com.benji.oasiso.common.cutscene.CutsceneServer;
import com.benji.oasiso.common.queen.QueenDuel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import com.benji.oasiso.common.queen.QueenSand;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ScarabQueenEntity extends Monster implements GeoEntity, GlowmaskEntity, MiniBossHealthBar, CutsceneActor {
    private static final int BACK = 13, CANNON = 14, FOG = 15, RETREAT = 16;
    private static final int SHOT = 3, CYCLE = 45;
    public static final int MIST_DELAY = 60, FLASH_STEP = 10, WARNING = 16, FIRE_STEP = 15;
    private static final double REST_DISTANCE = 6.5;
    private static final EntityDataAccessor<CompoundTag> MIST = SynchedEntityData.defineId(ScarabQueenEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private int salvo, orbitSign;
    private static final int SLEEP = 6, INTRO = 7, THROW = 8, APPROACH = 9, QTE = 10, WIN = 11, LOSE = 12;
    private static final EntityDataAccessor<Long> INTRO_AT = SynchedEntityData.defineId(ScarabQueenEntity.class, EntityDataSerializers.LONG);
    private final QueenDuel duel = new QueenDuel(this);
    private boolean fallbackIntro;
    private static final int IDLE = 0, DASH = 1, LEFT = 2, RIGHT = 3, RADIUS = 4, STEP = 5;
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
    private static final int DEATH_TICKS = 65; // 3.25 seconds at 20 TPS
    private static final int BLEND = 2, RADIUS_HIT = 13;
    private static final byte WAVE_EVENT = 71, STOMP_EVENT = 72;
    public static final int STEP_RADIUS = 16;
    private static final int STOMP_INTERVAL = 5;
    public static final double RANGE = 12.0;
    private static final double QTE_HIT_RANGE = 8.0;
    private static final double PUSH = 1.06, DASH_SPEED = .64;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(ScarabQueenEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation[] CLIPS = {RawAnimation.begin().thenLoop("idle"), RawAnimation.begin().thenLoop("walk"), RawAnimation.begin().thenPlay("attack_left"), RawAnimation.begin().thenPlay("attack_right"), RawAnimation.begin().thenPlay("radius_attack"), RawAnimation.begin().thenLoop("step_attack"), RawAnimation.begin().thenLoop("sleep"), RawAnimation.begin().thenPlayAndHold("intro"), RawAnimation.begin().thenPlayAndHold("radius_attack"), RawAnimation.begin().thenLoop("walk"), RawAnimation.begin().thenLoop("qte"), RawAnimation.begin().thenPlayAndHold("qte_complete"), RawAnimation.begin().thenPlayAndHold("qte_lose"), RawAnimation.begin().thenLoop("walk"), RawAnimation.begin().thenLoop("cannon"), RawAnimation.begin().thenLoop("walk"), RawAnimation.begin().thenLoop("walk")};
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int age, duration, pause, planned, victim = -1, lastWave = -100;
    private boolean caught, sideways;
    private Vec3 destination = Vec3.ZERO, facing = Vec3.ZERO;

    public ScarabQueenEntity(EntityType<? extends Mob> type, Level level) {
        super((EntityType<? extends Monster>) type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 700.0D).add(Attributes.MOVEMENT_SPEED, 0.35D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.ATTACK_DAMAGE, 15.0D).add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, SLEEP);
        entityData.define(MIST, new CompoundTag());
        entityData.define(INTRO_AT, 0L);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private static Vec3 flat(Vec3 d) {
        return new Vec3(d.x, 0, d.z);
    }

    private void turn(Vec3 d) {
        if (d.horizontalDistanceSqr() < 1E-6) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        setYRot(Mth.approachDegrees(getYRot(), yaw, 40F));
        yBodyRot = yHeadRot = getYRot();
    }

    private boolean asleep() {
        return entityData.get(ACTION) == SLEEP;
    }

    private boolean intro() {
        return entityData.get(ACTION) == INTRO;
    }

    @Override
    public boolean isPushable() {
        return isAlive() && !asleep() && !intro() && !duel.active() && super.isPushable();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isDeadOrDying()) return false;
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD))
            return super.hurt(source, amount);
        if (intro()) return false;
        if (entityData.get(ACTION) == FOG && source.getEntity() instanceof Player && !(source.getDirectEntity() instanceof QueenProjEntity))
            return false;
        if (!asleep()) return super.hurt(source, amount);
        if (!level().isClientSide && source.getEntity() instanceof ServerPlayer p && !p.isSpectator()) {
            playSound(ModSounds.SCARABQ_INTRO.get(), 1.65F, 1F);
            setNoAi(false);
            if (canAttack(p)) setTarget(p);
            CutsceneServer.begin(this, ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "scarab_queen"));
            if (!intro()) {
                setCutscene("intro", level().getGameTime());
                fallbackIntro = true;
            }
        }
        return false;
    }

    @Override
    public void setCutscene(String animation, long startTick) {
        entityData.set(INTRO_AT, startTick);
        entityData.set(ACTION, INTRO);
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void endCutscene() {
        fallbackIntro = false;
        entityData.set(INTRO_AT, 0L);
        halt(12);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("QueenAwake", !asleep());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ACTION, tag.getBoolean("QueenAwake") ? IDLE : SLEEP);
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            if (asleep() && !isNoAi()) setNoAi(true);
            if (fallbackIntro && level().getGameTime() - entityData.get(INTRO_AT) >= 45 + BLEND) endCutscene();
            if (entityData.get(ACTION) >= BACK && (!isAlive() || isNoAi())) halt(12);
            if (duel.active() && (!isAlive() || isNoAi())) {
                duel.close();
                halt(12);
            }
        }
        if (asleep() || intro()) setDeltaMovement(0, getDeltaMovement().y, 0);
        super.tick();
        if (isAlive()) yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (deathTime >= DEATH_TICKS + BLEND + 1 && !isRemoved() && level() instanceof ServerLevel server) {
            ScarabQueenDeathReward.finish(server, this);
            remove(RemovalReason.KILLED);
        }
    }

    private void halt(int rest) {
        if (entityData.get(ACTION) >= BACK) {
            planned = 0;
            entityData.set(MIST, new CompoundTag());
        }
        entityData.set(ACTION, IDLE);
        pause = rest;
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    private double reach() {
        return Math.max(3.3, getBbWidth() * .5 + 1.65);
    }

    private double approachRange() {
        return planned == STEP ? STEP_RADIUS : planned == RADIUS ? RANGE - .6 : reach();
    }

    private void rest(ServerPlayer target) {
        if (pause > 0) pause--;
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (target == null || planned != 0) {
            entityData.set(ACTION, IDLE);
            return;
        }
        Vec3 away = flat(position().subtract(target.position()));
        double gap = Math.max(REST_DISTANCE, reach() + 1.5) - away.length();
        boolean moving = entityData.get(ACTION) == RETREAT;
        if (gap < (moving ? .10 : 1.0) || horizontalCollision || pause == 0) {
            entityData.set(ACTION, IDLE);
            return;
        }
        if (away.lengthSqr() < .001) away = Vec3.directionFromRotation(0, getYRot()).scale(-1);
        Vec3 v = away.normalize().scale(Math.min(.52, gap));
        entityData.set(ACTION, RETREAT);
        setDeltaMovement(v.x, getDeltaMovement().y, v.z);
    }

    private void dash(ServerPlayer target) {
        Vec3 dir;
        double length;
        sideways = random.nextFloat() < .38F;
        if (target == null) {
            double angle = random.nextDouble() * Math.PI * 2;
            dir = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            length = 1.8 + random.nextDouble() * 2.3;
            facing = sideways ? new Vec3(-dir.z, 0, dir.x) : dir;
        } else {
            Vec3 offset = flat(target.position().subtract(position()));
            facing = offset.normalize();
            dir = facing;
            length = Math.min(5.2, Math.max(.15, offset.length() - approachRange() + .22));
            if (!hasLineOfSight(target) || horizontalCollision) {
                var path = getNavigation().createPath(target, 0);
                if (path != null && path.getNodeCount() > 1) {
                    Vec3 next = flat(path.getEntityPosAtNode(this, 1).subtract(position()));
                    dir = next.normalize();
                    length = Math.min(3.0, next.length());
                }
                sideways = false;
            } else if (sideways) {
                double sign = random.nextBoolean() ? 1 : -1;
                dir = dir.scale(.38).add(-dir.z * sign, 0, dir.x * sign).normalize();
                length = Math.min(3.2, offset.length() * .45);
            }
        }
        destination = position().add(dir.scale(length));
        age = 0;
        duration = (int) Math.ceil(length / DASH_SPEED) + 2;
        entityData.set(ACTION, DASH);
        moveBurst(target);
    }

    private void moveBurst(ServerPlayer target) {
        Vec3 d = flat(destination.subtract(position()));
        if (target != null && (planned == 0 || unavailable(target))) {
            planned = 0;
            halt(12);
            return;
        }
        if (target != null && distanceTo(target) <= approachRange() && hasLineOfSight(target)) {
            halt(0);
            return;
        }
        if (++age > duration || d.length() < .10) {
            halt(target == null ? 24 + random.nextInt(42) : 3 + random.nextInt(6));
            return;
        }
        turn(sideways ? (target == null ? facing : target.position().subtract(position())) : d);
        double speed = DASH_SPEED * getAttributeValue(Attributes.MOVEMENT_SPEED) / .35;
        Vec3 velocity = d.normalize().scale(Math.min(d.length(), speed));
        setDeltaMovement(velocity.x, getDeltaMovement().y, velocity.z);
        if (horizontalCollision && onGround()) getJumpControl().jump();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        int action = entityData.get(ACTION);
        if (action == SLEEP || action == INTRO) return;
        if (action == RETREAT) {
            ServerPlayer p = getTarget() instanceof ServerPlayer sp && canAttack(sp) ? sp : null;
            if (p != null) turn(p.position().subtract(position()));
            rest(p);
            return;
        }
        if (action >= BACK) {
            rangedTick(action);
            return;
        }
        if (duel.active() || action >= THROW) {
            duelTick(action);
            return;
        }
        if (action >= LEFT) {
            attackTick(action);
            return;
        }
        ServerPlayer target = getTarget() instanceof ServerPlayer p && canAttack(p) ? p : null;
        if (target != null && unavailable(target) && action != DASH && pause == 0) {
            double best = getAttributeValue(Attributes.FOLLOW_RANGE);
            for (Player candidate : level().players()) {
                if (candidate instanceof ServerPlayer other && !unavailable(other) && canAttack(other) && distanceTo(other) < best && hasLineOfSight(other)) {
                    target = other;
                    best = distanceTo(other);
                }
            }
            if (target != getTarget()) setTarget(target);
        }
        if (action == DASH) {
            moveBurst(target);
            return;
        }
        if (target != null) turn(target.position().subtract(position()));
        if (pause > 0) {
            rest(target);
            return;
        }
        if (target == null) {
            planned = 0;
            if (onGround() && random.nextInt(30) == 0) dash(null);
            return;
        }
        if (unavailable(target)) {
            planned = 0;
            pause = 10;
            rest(target);
            return;
        }
        if (planned == 0) planned = switch (random.nextInt(6)) {
            case 0 -> random.nextBoolean() ? LEFT : RIGHT;
            case 1 -> RADIUS;
            case 2 -> STEP;
            case 3 -> THROW;
            case 4 -> CANNON;
            default -> FOG;
        };
        if (planned == CANNON || planned == FOG) {
            victim = target.getId();
            age = 0;
            orbitSign = random.nextBoolean() ? 1 : -1;
            entityData.set(ACTION, BACK);
            return;
        }
        double range = approachRange();
        if (distanceTo(target) > range || !hasLineOfSight(target)) {
            dash(target);
            return;
        }
        victim = target.getId();
        age = 0;
        caught = false;
        duration = BLEND + switch (planned) {
            case STEP -> 10 * (3 + random.nextInt(3));
            case RADIUS -> 22;
            default -> 20;
        };
        entityData.set(ACTION, planned);
        if (planned == STEP) caught = QueenSand.catchPlayer(this, target);
        planned = 0;
    }

    public CompoundTag mist() {
        return entityData.get(MIST);
    }

    public static int fireAt(int count, int index) {
        return MIST_DELAY + (count - 1) * FLASH_STEP + WARNING + index * FIRE_STEP;
    }

    public static Vec3 glint(CompoundTag data, int i) {
        CompoundTag point = data.getCompound("Spot" + i);
        return new Vec3(point.getDouble("X"), point.getDouble("Y"), point.getDouble("Z"));
    }

    private void placeGlint(ServerPlayer p, int index) {
        CompoundTag data = mist().copy();
        Vec3 center = p.getBoundingBox().getCenter();
        for (int attempt = 0; attempt < 36; attempt++) {
            double a = random.nextDouble() * 2 * Math.PI;
            double r = attempt < 24 ? 5.4 + random.nextDouble() * 4.2 : 3.6 + random.nextDouble() * 2;
            double h = random.nextDouble();
            if (attempt < 12) h = index % 3 == 0 ? .58 + .40 * h : index % 3 == 1 ? .04 + .28 * h : .25 + .58 * h;
            double side = r * Math.sqrt(1 - h * h);
            Vec3 at = center.add(side * Math.cos(a), r * h, side * Math.sin(a));
            if (!level().noCollision(new net.minecraft.world.phys.AABB(at, at).inflate(.28))) continue;
            var ray = new net.minecraft.world.level.ClipContext(center, at, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p);
            if (level().clip(ray).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
            boolean clear = true;
            for (int j = 0; j < index; j++) {
                if (data.contains("Spot" + j) && glint(data, j).distanceToSqr(at) < 3.24) {
                    clear = false;
                    break;
                }
            }
            if (!clear) continue;
            CompoundTag spot = new CompoundTag();
            spot.putDouble("X", at.x);
            spot.putDouble("Y", at.y);
            spot.putDouble("Z", at.z);
            data.put("Spot" + index, spot);
            entityData.set(MIST, data);
            level().playSound(null, at.x, at.y, at.z, ModSounds.SCARABQ_FLARE.get(),
                    SoundSource.HOSTILE, 1F, .82F + random.nextFloat() * .44F);
            return;
        }
    }

    private void rangedTick(int action) {
        if (!(level().getEntity(victim) instanceof ServerPlayer p) || !canAttack(p) || !p.isAlive() || unavailable(p) || distanceToSqr(p) > 42 * 42) {
            halt(14);
            return;
        }
        age++;
        Vec3 to = flat(p.position().subtract(position()));
        double dist = to.length();
        Vec3 dir = dist < .01 ? Vec3.directionFromRotation(0, getYRot()) : to.normalize();
        turn(dir);
        Vec3 tangent = new Vec3(-dir.z, 0, dir.x).scale(orbitSign);
        if (action == BACK) {
            double gap = dist - (planned == CANNON ? 10 : 8);
            if (age < 45 && (Math.abs(gap) > .38 || !hasLineOfSight(p))) {
                Vec3 v = dir.scale(Mth.clamp(gap, -.75, .75));
                if (horizontalCollision || !hasLineOfSight(p)) {
                    v = v.scale(.55).add(tangent.scale(.55));
                    if (horizontalCollision && onGround()) getJumpControl().jump();
                }
                setDeltaMovement(v.x, getDeltaMovement().y, v.z);
                return;
            }
            setDeltaMovement(0, getDeltaMovement().y, 0);
            age = 0;
            entityData.set(ACTION, planned);
            if (planned == CANNON) salvo = 2 + random.nextInt(4);
            else {
                salvo = 5 + random.nextInt(6);
                CompoundTag data = new CompoundTag();
                data.putInt("Player", victim);
                data.putLong("Since", level().getGameTime());
                data.putInt("Count", salvo);
                data.putDouble("Tilt", random.nextDouble() * Math.PI * .5);
                entityData.set(MIST, data);
            }
            planned = 0;
            return;
        }
        if (action == CANNON) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            int frame = age - BLEND;
            if (frame >= 0 && frame % CYCLE == SHOT) {
                Vec3 muzzle = position().add(new Vec3(-.000693, 6.329245, -.012930).yRot((180 - getYRot()) * Mth.DEG_TO_RAD));
                QueenProjEntity.launch(this, muzzle, p, true);
            }
            if (frame >= CYCLE * salvo) halt(16);
            return;
        }
        if (horizontalCollision && age % 5 == 0) {
            orbitSign = -orbitSign;
            if (onGround()) getJumpControl().jump();
        }
        Vec3 v = tangent.scale(.91).add(dir.scale(Mth.clamp((dist - 8) * .32 + .05, -.72, .72)));
        setDeltaMovement(v.x, getDeltaMovement().y, v.z);
        int show = age - MIST_DELAY;
        if (show >= 0 && show % FLASH_STEP == 0 && show / FLASH_STEP < salvo) placeGlint(p, show / FLASH_STEP);
        int launch = age - fireAt(salvo, 0);
        if (launch >= 0 && launch % FIRE_STEP == 0 && launch / FIRE_STEP < salvo) {
            int i = launch / FIRE_STEP;
            if (mist().contains("Spot" + i)) {
                Vec3 at = glint(mist(), i);
                QueenProjEntity.launch(this, at, p, false);
                level().playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.HOSTILE, .58F, 1.65F + random.nextFloat() * .3F);
            }
        }
        if (age >= fireAt(salvo, salvo - 1) + 25) halt(18);
    }

    private static boolean unavailable(ServerPlayer p) {
        return QueenSand.held(p) || QueenDuel.held(p);
    }

    private void duelTick(int action) {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (action == THROW && !duel.active()) {
            if (age >= RADIUS_HIT) {
                halt(15);
                return;
            }
            age++;
            if (age < RADIUS_HIT) {
                if (level().getEntity(victim) instanceof ServerPlayer p) turn(p.position().subtract(position()));
                return;
            }
            if (!(level().getEntity(victim) instanceof ServerPlayer p) || !canAttack(p) || distanceToSqr(p) > QTE_HIT_RANGE * QTE_HIT_RANGE || !hasLineOfSight(p) || !duel.launch(p)) {
                halt(15);
                return;
            }
            playSound(ModSounds.SCARABQ_RADIUS.get(), 1.45F, 1F);
        }
        switch (duel.advance()) {
            case FLIGHT -> {
            }
            case WALK -> {
                entityData.set(ACTION, APPROACH);
                Vec3 d = flat(duel.player().position().subtract(position()));
                turn(d);
                Vec3 vel = d.normalize().scale(Mth.clamp(d.length() - duel.stopDistance(), 0, .46));
                setDeltaMovement(vel.x, getDeltaMovement().y, vel.z);
                if (horizontalCollision && onGround()) getJumpControl().jump();
            }
            case MASH -> {
                turn(duel.player().position().subtract(position()));
                entityData.set(ACTION, QTE);
            }
            case SUCCESS -> entityData.set(ACTION, duel.recovering() ? IDLE : WIN);
            case FAILURE -> entityData.set(ACTION, duel.recovering() ? IDLE : LOSE);
            case END -> halt(20);
        }
    }

    private void attackTick(int action) {
        age++;
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (action == RADIUS && age == RADIUS_HIT) shockwave();
        if (action == STEP && age > BLEND && (age - BLEND) % STOMP_INTERVAL == 0) {
            playSound(ModSounds.SCARABQ_STEP.get(), 1.3F, 1.04F + random.nextFloat() * .14F);
            level().broadcastEntityEvent(this, STOMP_EVENT);
        }
        if ((action == LEFT || action == RIGHT) && age == meleeImpact(action)) {
            playSound(random.nextBoolean() ? ModSounds.SCARABQ_DAMAGE1.get() : ModSounds.SCARABQ_DAMAGE2.get(),
                    1.15F, 1F);
        }
        if (level().getEntity(victim) instanceof ServerPlayer p && canAttack(p)) {
            Vec3 d = flat(p.position().subtract(position()));
            if (action == STEP && !caught && age < duration && distanceTo(p) <= STEP_RADIUS && hasLineOfSight(p))
                caught = QueenSand.catchPlayer(this, p);
            if (action == LEFT || action == RIGHT) {
                int impact = meleeImpact(action);
                if (age <= impact) turn(d);
                if (age >= impact - 4 && age < impact && hasLineOfSight(p)) {
                    double gap = d.length() - getBbWidth() * .5 - .65;
                    Vec3 v = d.normalize().scale(Mth.clamp(gap, 0, .55));
                    setDeltaMovement(v.x, getDeltaMovement().y, v.z);
                }
                if (age == impact && distanceTo(p) <= reach() + .25 && hasLineOfSight(p)) doHurtTarget(p);
            }
        }
        if (age >= duration) halt(15 + random.nextInt(15));
    }

    private static int meleeImpact(int action) {
        return BLEND + (action == LEFT ? 13 : 9);
    }

    private void shockwave() {
        playSound(ModSounds.SCARABQ_RADIUS.get(), 1.45F, 1F);
        level().broadcastEntityEvent(this, WAVE_EVENT);
        for (ServerPlayer p : level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(RANGE))) {
            if (!canAttack(p) || distanceToSqr(p) > RANGE * RANGE || QueenSand.held(p)) continue;
            Vec3 dir = flat(p.position().subtract(position())).normalize();
            if (dir.lengthSqr() < .01) dir = Vec3.directionFromRotation(0, getYRot());
            if (doHurtTarget(p) && p.isAlive()) {
                p.setDeltaMovement(dir.x * PUSH, .39, dir.z * PUSH);
                p.hurtMarked = true;
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == WAVE_EVENT) wave();
        else if (id == STOMP_EVENT) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.benji.oasiso.client.queen.QueenGroundWave.stomp(this));
        } else super.handleEntityEvent(id);
    }

    private void wave() {
        if (!level().isClientSide || tickCount - lastWave < 22) return;
        lastWave = tickCount;
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.benji.oasiso.client.queen.QueenWave.spawn(this));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        var controller = new AnimationController<ScarabQueenEntity>(this, "controller", BLEND, state -> {
            if (isDeadOrDying()) return state.setAndContinue(DEATH);
            int action = entityData.get(ACTION);
            if (action == INTRO && level().getGameTime() < entityData.get(INTRO_AT)) action = SLEEP;
            return state.setAndContinue(CLIPS[action]);
        });
        controller.setAnimationSpeedHandler(q -> q.isDeadOrDying() ? 1.0 : switch (q.entityData.get(ACTION)) {
            case DASH, BACK, RETREAT -> 2.3;
            case FOG -> 3.0;
            default -> 1.0;
        });
        controller.setCustomInstructionKeyframeHandler(e -> {
            String key = e.getKeyframeData().getInstructions();
            if (isAlive() && entityData.get(ACTION) == RADIUS && key.contains("radius_attack_key")) wave();
        });
        controllers.add(controller);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (isDeadOrDying()) return null;

        SoundEvent[] sounds = {ModSounds.SCARABQ_IDLE1.get(), ModSounds.SCARABQ_IDLE2.get(), ModSounds.SCARABQ_IDLE3.get()};

        return sounds[this.random.nextInt(sounds.length)];
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return ModSounds.SCARABQ_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SCARABQ_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState blockIn) {
        if (isAlive() && entityData.get(ACTION) != STEP)
            this.playSound(ModSounds.SCARABQ_STEP.get(), 1.0F, 1.0F);
    }


    @Override
    public boolean showMiniBossHealthBar() {
        return isAlive() && !asleep() && !intro();
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/emissive/scarab_queen_emissive.png");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
