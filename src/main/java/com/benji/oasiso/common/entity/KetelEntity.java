package com.benji.oasiso.common.entity;

import com.benji.oasiso.ModSounds;
import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.ketel.KetelImpact;
import com.benji.oasiso.common.ketel.KetelGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class KetelEntity extends BrotherBoss implements MiniBossHealthBar, com.benji.oasiso.common.cutscene.CutsceneActor {
    private static final int READY = 0, SWING = 1, ONE = 2, HEAVY = 3, JUMP = 4, DODGE = 5;
    private static final int BLEND = 3;
    private static final double REACH = 5, HEAVY_RADIUS = 10, JUMP_RADIUS = 5;
    private static final float SLAM_DAMAGE = 15F;
    private static final int ONE_HAND_PERCENT = 35;
    private static final int ATTACK_DMG = 15, ONEHAND = 24, HEAVY_HIT = 16, JUMP_START = 9, JUMP_HIT = 36;
    private static final int[] LENGTH = {0, 26, 50, 30, 50, 15};
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SINGLE_WALK = RawAnimation.begin().thenLoop("walk_onehand");
    private static final RawAnimation[] CLIPS = {IDLE, RawAnimation.begin().thenPlayAndHold("attack"), RawAnimation.begin().thenPlayAndHold("attack_onehand"), RawAnimation.begin().thenPlayAndHold("attack_heavy"), RawAnimation.begin().thenPlayAndHold("attack_jump"), RawAnimation.begin().thenPlayAndHold("dodge")};
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(KetelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SINGLE = SynchedEntityData.defineId(KetelEntity.class, EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int age, rest, stanceTicks, leapCooldown, victim, lastRing = -100;
    private boolean pendingDodge, jumpingArc;
    private Vec3 from, to;
    private double arcHeight;
    private float lockedYaw;

    private static final int BOIL = 6, RAM = 7, BOIL_TIME = 71, MAX_RUNS = 3;
    private static final RawAnimation ANGER = RawAnimation.begin().thenLoop("anger");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
    private static final EntityDataAccessor<Integer> DRAG = SynchedEntityData.defineId(KetelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BURST = SynchedEntityData.defineId(KetelEntity.class, EntityDataSerializers.INT);
    private ServerPlayer rageTarget;
    private BetelEntity conductor;
    private Vec3 heading = Vec3.ZERO;
    private int tries, dragAge;
    private double remaining;

    public boolean boiling() {
        return entityData.get(ACTION) == BOIL;
    }

    public boolean ramming() {
        return entityData.get(ACTION) == RAM;
    }

    public boolean dragging(Player p) {
        return entityData.get(DRAG) == p.getId();
    }

    public int steamPulse() {
        return entityData.get(BURST);
    }

    public boolean furious() {
        return rageTarget != null || boiling() || ramming();
    }

    boolean reserveDance(BetelEntity betel) {
        if (furious() || (conductor != null && conductor.conducting(this))) return false;
        conductor = betel;
        return true;
    }

    void enrage(BetelEntity betel, ServerPlayer player) {
        if (conductor != betel || !isAlive() || level() != player.level() || isNoAi()) return;
        conductor = null;
        rageTarget = player;
        tries = 0;
        pendingDodge = false;
        if (entityData.get(ACTION) == READY) start(BOIL, player);
    }

    private void vapor(boolean finale) {
        int serial = Math.abs(steamPulse()) + 1;
        entityData.set(BURST, finale ? -serial : serial);
        playSound(SoundEvents.FIRE_EXTINGUISH, finale ? 2.6F : 1.05F, finale ? .58F : .9F + random.nextFloat() * .18F);
    }

    private void stopRage(boolean burst) {
        if (burst) vapor(true);
        entityData.set(DRAG, -1);
        entityData.set(ACTION, READY);
        pendingDodge = false;
        rageTarget = null;
        rest = 25;
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    private void miss() {
        if (tries >= MAX_RUNS) stopRage(true);
        else start(BOIL, rageTarget);
    }

    private void rageTick() {
        ServerPlayer p = rageTarget;
        if (p == null || p.level() != level() || p.isRemoved() || !p.isAlive() || !canAttack(p)) {
            stopRage(ramming());
            return;
        }
        if (!boiling() && !ramming()) start(BOIL, p);
        setSpeed(0);
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        int t = ++age - BLEND;
        if (boiling()) {
            face(p);
            if (t >= 7 && (t - 7) % 14 == 0 && t <= 63) vapor(false);
            if (t >= BOIL_TIME) {
                start(RAM, p);
                heading = Vec3.directionFromRotation(0, lockedYaw);
                remaining = p.position().subtract(position()).horizontalDistance() + 2.2;
                tries++;
                dragAge = 0;
            }
            return;
        }
        if (t < 0) return;
        Vec3 old = position();
        move(MoverType.SELF, heading.scale(.94));
        double moved = position().subtract(old).horizontalDistance();
        if (t % 4 == 0 && moved > .05 && onGround()) {
            playSound(ModSounds.KETEL_STEP.get(), 1.35F, .95F + random.nextFloat() * .1F);
        }
        boolean wall = horizontalCollision || moved < .08;
        remaining -= moved;
        if (!dragging(p) && getBoundingBox().expandTowards(heading.scale(.58)).inflate(.12).intersects(p.getBoundingBox()) && hasLineOfSight(p))
            entityData.set(DRAG, p.getId());
        if (dragging(p)) {
            Vec3 front = position().add(heading.scale(1.48));
            Vec3 step = front.subtract(p.position()).multiply(1, 0, 1);
            if (step.lengthSqr() > 9 || Math.abs(p.getY() - getY()) > 4) {
                stopRage(true);
                return;
            }
            boolean stuck = PairMotion.push(p, step);
            if (dragAge++ % 10 == 0) {
                p.hurt(damageSources().mobAttack(this), scaledHit(2F));
                p.setDeltaMovement(Vec3.ZERO);
                p.hurtMarked = true;
            }
            if (wall || (stuck && step.lengthSqr() > .04) || dragAge >= 120 || !p.isAlive()) stopRage(true);
        } else if (wall || remaining <= 0 || t > 60) miss();
    }

    private static final EntityDataAccessor<String> SCENE = SynchedEntityData.defineId(KetelEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> INTRO_START = SynchedEntityData.defineId(KetelEntity.class, EntityDataSerializers.LONG);
    private static final ResourceLocation INTRO_ID = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "ketel");
    private boolean introDone;
    private boolean betelPending;
    private int retryPartnerAt;
    private static final int BETEL_SPAWN_TICK = 55;

    private void spawnPartner(ServerLevel world) {
        if (!needsBrother()) {
            betelPending = false;
            return;
        }
        BetelEntity betel = com.benji.oasiso.registry.ModEntities.BETEL.get().create(world);
        if (betel != null && betel.prepareBehind(this, getYRot()) && addBrother(world, betel)) betelPending = false;
    }

    public boolean inCutscene() {
        return !entityData.get(SCENE).isEmpty();
    }

    @Override
    public void setCutscene(String animation, long start) {
        entityData.set(SCENE, animation);
        entityData.set(INTRO_START, start);
        lockedYaw = getYRot();
        yHeadRot = yBodyRot = lockedYaw;
    }

    @Override
    public void endCutscene() {
        entityData.set(SCENE, "");
        entityData.set(INTRO_START, 0L);
        retryPartnerAt = 0;
        rest = 15;
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("KetelIntroDone", introDone);
        tag.putBoolean("BetelPending", betelPending);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        introDone = tag.getBoolean("KetelIntroDone");
        betelPending = tag.getBoolean("BetelPending");
    }

    public KetelEntity(EntityType<? extends Mob> type, Level level) {
        super((EntityType<? extends PathfinderMob>) type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 800).add(Attributes.MOVEMENT_SPEED, .22).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ATTACK_DAMAGE, 20).add(Attributes.FOLLOW_RANGE, 30);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SCENE, "");
        entityData.define(INTRO_START, 0L);
        entityData.define(ACTION, READY);
        entityData.define(SINGLE, false);
        entityData.define(DRAG, -1);
        entityData.define(BURST, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean swinging() {
        int a = entityData.get(ACTION);
        return a >= SWING && a <= JUMP && isAlive();
    }

    private void face(Entity target) {
        Vec3 dir = target.position().subtract(position());
        if (dir.horizontalDistanceSqr() > .001) lockedYaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        setYRot(lockedYaw);
        yBodyRot = yHeadRot = lockedYaw;
    }

    private void start(int action, LivingEntity target) {
        getNavigation().stop();
        setSpeed(0);
        setDeltaMovement(0, getDeltaMovement().y, 0);
        lockedYaw = getYRot();
        if (target != null) face(target);
        victim = target == null ? -1 : target.getId();
        from = to = null;
        age = 0;
        entityData.set(ACTION, action);
    }

    private void chooseStance() {
        entityData.set(SINGLE, random.nextInt(100) < ONE_HAND_PERCENT);
        stanceTicks = 60 + random.nextInt(41);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (inCutscene()) return;
        if (leapCooldown > 0) leapCooldown = Math.max(0, leapCooldown - cooldownStep());
        int action = entityData.get(ACTION);
        if (conductor != null && !conductor.conducting(this)) conductor = null;
        if (action == RAM || action == BOIL || (action == READY && rageTarget != null)) {
            rageTick();
            return;
        }
        if (action == READY && conductor != null) {
            getNavigation().stop();
            setSpeed(0);
            if (getTarget() != null) face(getTarget());
            return;
        }
        if (action != READY) {
            advance(action);
            return;
        }
        if (pendingDodge) {
            pendingDodge = false;
            start(DODGE, getTarget());
            return;
        }
        if (rest > 0) rest = Math.max(0, rest - cooldownStep());
        if (!(getTarget() instanceof ServerPlayer p) || !canAttack(p)) {
            getNavigation().stop();
            return;
        }
        if (--stanceTicks <= 0) chooseStance();
        double distance = distanceTo(p);
        boolean visible = hasLineOfSight(p);
        if (visible && onGround() && rest == 0) {
            if (distance <= REACH) {
                start(random.nextInt(4) == 0 ? HEAVY : entityData.get(SINGLE) ? ONE : SWING, p);
                return;
            }
            if (distance >= 7 && distance <= 22 && leapCooldown == 0 && Math.abs(p.getY() - getY()) < 5) {
                leapCooldown = 125;
                if (random.nextFloat() < .72F) {
                    start(JUMP, p);
                    return;
                }
            }
            if (distance <= 9 && tickCount % (flameOutline() ? 6 : 12) == 0 && random.nextInt(4) == 0) {
                start(HEAVY, p);
                return;
            }
        }
        if (distance > 4.2 || !visible) {
            if (tickCount % 8 == 0 || getNavigation().isDone()) getNavigation().moveTo(p, 1.0);
            getLookControl().setLookAt(p, 25, 25);
        } else {
            getNavigation().stop();
            face(p);
        }
    }

    private void advance(int action) {
        int frame = ++age - BLEND;
        ServerPlayer p = level().getEntity(victim) instanceof ServerPlayer sp && sp.isAlive() && canAttack(sp) ? sp : null;
        int hit = switch (action) {
            case ONE -> ONEHAND;
            case HEAVY -> HEAVY_HIT;
            case JUMP -> JUMP_HIT;
            default -> ATTACK_DMG;
        };
        if (p != null && frame <= (action == JUMP ? JUMP_START : hit - 4)) face(p);
        setYRot(lockedYaw);
        yHeadRot = yBodyRot = lockedYaw;
        setSpeed(0);
        if (!jumpingArc) setDeltaMovement(0, getDeltaMovement().y, 0);
        if (action == JUMP && frame == JUMP_START && p != null) {
            playSound(ModSounds.KETEL_JUMP.get(), 1.5F, 1.0F);
            beginLeap(p);
        }
        if (frame == hit) {
            if (action == HEAVY || action == JUMP) {
                if (action == HEAVY || (from != null && onGround())) slam(action == JUMP);
            } else if (action == SWING || action == ONE) {
                playSound(random.nextBoolean() ? ModSounds.KETEL_SWING1.get() : ModSounds.KETEL_SWING2.get(), 1.4F, .95F + random.nextFloat() * .1F);
                if (p != null && distanceTo(p) <= REACH && hasLineOfSight(p)) {
                    doHurtTarget(p);
                }
            }
        }
        if (frame >= LENGTH[action]) {
            jumpingArc = false;
            entityData.set(ACTION, READY);
            if (action != DODGE) {
                rest = 14 + random.nextInt(15);
                chooseStance();
            }
        }
    }

    private void beginLeap(ServerPlayer p) {
        from = position();
        Vec3 flat = p.position().subtract(from).multiply(1, 0, 1);
        Vec3 aim = from.add(flat.normalize().scale(Math.max(0, flat.length() - 3.65)));
        Vec3 ground = groundAt(new Vec3(aim.x, p.getY(), aim.z), 2, 6);
        to = ground == null ? new Vec3(aim.x, from.y, aim.z) : ground;
        arcHeight = Mth.clamp(3 + flat.length() * .13, 3.5, 5.7);
        jumpingArc = true;
        fallDistance = 0;
    }

    private Vec3 groundAt(Vec3 at, double above, double below) {
        BlockHitResult result = level().clip(new ClipContext(at.add(0, above, 0), at.add(0, -below, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return result.getType() == HitResult.Type.BLOCK ? result.getLocation() : null;
    }

    @Override
    public void travel(Vec3 input) {
        if (!level().isClientSide && jumpingArc && isAlive() && !isNoAi()) {
            int i = age - BLEND - JUMP_START;
            int span = JUMP_HIT - JUMP_START;
            double t = Mth.clamp((i + 1) / (double) span, 0, 1);
            Vec3 goal = from.lerp(to, t).add(0, 4 * arcHeight * t * (1 - t), 0);
            Vec3 step = goal.subtract(position());
            double speed = Math.min(1, .85 / Math.max(.001, step.horizontalDistance()));
            double dy = Mth.clamp(step.y, -1.35, 1.15);
            if (i + 1 >= span) dy = Math.min(dy - .12, -.12);
            setDeltaMovement(step.x * speed, dy, step.z * speed);
            move(MoverType.SELF, getDeltaMovement());
            fallDistance = 0;
            if (i + 1 >= span) {
                jumpingArc = false;
                setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        super.travel(ramming() || boiling() ? Vec3.ZERO : input);
    }

    @Override
    public void tick() {
        if (!level().isClientSide && isAlive() && !introDone && !isNoAi()) {
            if (level().players().stream().anyMatch(p -> p.isAlive() && !p.isSpectator() && distanceToSqr(p) <= 32 * 32)) {
                introDone = true;
                betelPending = true;
                com.benji.oasiso.common.cutscene.CutsceneServer.begin(this, INTRO_ID);
            }
        }
        if (betelPending && isAlive() && level() instanceof ServerLevel world && (!inCutscene() || world.getGameTime() - entityData.get(INTRO_START) >= BETEL_SPAWN_TICK) && tickCount >= retryPartnerAt) {
            spawnPartner(world);
            retryPartnerAt = tickCount + 20;
        }
        if (jumpingArc && (!isAlive() || isNoAi())) jumpingArc = false;
        super.tick();
        if (!level().isClientSide && (inCutscene() || entityData.get(ACTION) != READY)) {
            setYRot(lockedYaw);
            yHeadRot = yBodyRot = lockedYaw;
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return jumpingArc ? false : super.causeFallDamage(distance, multiplier, source);
    }

    private void slam(boolean jump) {
        if (!(level() instanceof ServerLevel world)) return;
        double radius = jump ? JUMP_RADIUS : HEAVY_RADIUS;
        Vec3 blade = position().add(new Vec3(-.139, 0, 3.971).yRot(-lockedYaw * Mth.DEG_TO_RAD));
        Vec3 floor = groundAt(blade, 2.5, 4);
        if (floor == null) floor = position();
        playSound(jump ? ModSounds.KETEL_IMPACT1.get() : ModSounds.KETEL_IMPACT2.get(), 1.8F, 1.0F);
        for (ServerPlayer p : world.players()) {
            if (p.distanceToSqr(this) > 64 * 64) continue;
            boolean lifted = canAttack(p) && p.isAlive() && distanceToSqr(p) <= radius * radius && hasLineOfSight(p);
            if (lifted) {
                p.hurt(damageSources().mobAttack(this), scaledHit(SLAM_DAMAGE));
                if (p.isAlive()) {
                    p.setDeltaMovement(0, jump ? .685 : .91, 0);
                    p.fallDistance = 0;
                    p.hurtMarked = true;
                }
            }
            KetelImpact.send(p, floor, jump, lifted);
        }
    }

    public void parry() {
        if (inCutscene()) return;
        if (tickCount - lastRing >= 3) {
            playSound(SoundEvents.ANVIL_LAND, .56F, 1.65F);
            lastRing = tickCount;
        }
        int action = entityData.get(ACTION);
        if (furious()) return;
        if (action == READY) start(DODGE, getTarget());
        else if (action != DODGE) pendingDodge = true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile || direct instanceof QueenProjEntity || direct instanceof OsirisSplitEntity || source.is(DamageTypeTags.IS_PROJECTILE)) {
            if (!level().isClientSide && isAlive()) {
                if (direct != null && !(direct instanceof LivingEntity)) KetelGuard.reflect(this, direct);
                else parry();
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        var controller = new AnimationController<KetelEntity>(this, "controller", BLEND, state -> {
            if (inCutscene()) {
                if (level().getGameTime() < entityData.get(INTRO_START)) return state.setAndContinue(IDLE);
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold(entityData.get(SCENE)));
            }
            int a = entityData.get(ACTION);
            if (a == BOIL) return state.setAndContinue(ANGER);
            if (a == RAM) return state.setAndContinue(RUN);
            if (a != READY) return state.setAndContinue(CLIPS[a]);
            if (!state.isMoving() && getDeltaMovement().horizontalDistanceSqr() < .0004)
                return state.setAndContinue(IDLE);
            return state.setAndContinue(entityData.get(SINGLE) ? SINGLE_WALK : WALK);
        });
        controller.setCustomInstructionKeyframeHandler(event -> {
        });
        controllers.add(controller);
    }

    @Override
    public boolean showMiniBossHealthBar() {
        return isAlive() && !inCutscene();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/emissive/ketel_emissive.png");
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
        if (ramming()) return;
        this.playSound(ModSounds.KETEL_STEP.get(), 1.0F, 1.0F);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
