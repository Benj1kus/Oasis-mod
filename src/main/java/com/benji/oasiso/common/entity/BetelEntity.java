package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.benji.oasiso.ModSounds;
import com.benji.oasiso.common.queen.QueenBurst;
import com.benji.oasiso.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BetelEntity extends BrotherBoss implements MiniBossHealthBar {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public BetelEntity(EntityType<? extends Mob> type, Level level) {
        super((EntityType<? extends PathfinderMob>) type, level);
    }

    @Override
    public boolean showMiniBossHealthBar() {
        return isAlive() && !inDuoIntro();
    }

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final int BLEND = 3;

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 300.0D).add(Attributes.MOVEMENT_SPEED, 0.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.5D).add(Attributes.ATTACK_DAMAGE, 10.0D).add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    private static final int IDLE_STATE = 0, WARP = 1, MELEE = 2, DASH = 3, SHOT = 4, DANCE = 5, DODGE = 6;
    public static final int WARP_TIME = 16;
    private static final int THROW_DMG = 14, DASH_START = 10, DASH_HIT = 18, SHOT_1 = 8, SHOT_2 = 24, FINISH_SHOT = 100;
    private static final RawAnimation[] CLIPS = {IDLE, IDLE, RawAnimation.begin().thenPlayAndHold("attack"), RawAnimation.begin().thenPlayAndHold("attack_dash"), RawAnimation.begin().thenPlayAndHold("shot"), RawAnimation.begin().thenLoop("dance"), RawAnimation.begin().thenPlayAndHold("dodge")};
    private static final EntityDataAccessor<Boolean> IN_DUO_INTRO=SynchedEntityData.defineId(BetelEntity.class,EntityDataSerializers.BOOLEAN);
    public boolean inDuoIntro() { return entityData.get(IN_DUO_INTRO) && isAlive(); }

    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(BetelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(BetelEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<BlockPos> DEST = SynchedEntityData.defineId(BetelEntity.class, EntityDataSerializers.BLOCK_POS);
    private int age, rest = 25, nextWarp = -1, ring = -100;
    private boolean closeWarp, pendingDodge;
    private ServerPlayer victim;
    private KetelEntity dancingWith;
    private Vec3 dashStep = Vec3.ZERO;
    private BetelProjEntity first, second, caught;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(IN_DUO_INTRO,false);
        entityData.define(ACTION, IDLE_STATE);
        entityData.define(START, 0L);
        entityData.define(DEST, BlockPos.ZERO);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    public boolean warping() {
        return isAlive() && entityData.get(ACTION) == WARP;
    }

    public Vec3 destination() {
        return Vec3.atBottomCenterOf(entityData.get(DEST));
    }

    public float elapsed(float partial) {
        return level().getGameTime() - entityData.get(START) + partial;
    }

    public boolean dashing() {
        float t = elapsed(0) - BLEND;
        return entityData.get(ACTION) == DASH && t >= DASH_START && t < DASH_HIT;
    }

    public float visibility(float partial) {
        if (!warping()) return 1;
        float f = elapsed(partial);
        return Mth.clamp(Math.max(1 - f / 4, (f - 12) / 4), 0, 1);
    }

    private void begin(int action) {
        age = 0;
        entityData.set(START, level().getGameTime());
        entityData.set(ACTION, action);
        if (action == WARP) {
            playSound(ModSounds.BETEL_TEL.get(), 1.4F, .95F + random.nextFloat() * .1F);
        }
    }

    private void finish(int wait) {
        if (entityData.get(ACTION) == SHOT) {
            if (first != null) first.fade();
            if (second != null) second.fade();
            first = second = caught = null;
        }
        dancingWith = null;
        victim = null;
        rest = wait;
        begin(IDLE_STATE);
    }

    private void face(Player p) {
        Vec3 d = p.position().subtract(position());
        setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        yHeadRot = yBodyRot = getYRot();
    }

    private boolean valid(ServerPlayer p) {
        return p != null && p.isAlive() && !p.isRemoved() && p.level() == level() && canAttack(p);
    }

    boolean prepareBehind(KetelEntity ketel, float yaw) {
        for (int distance=3; distance<=6; distance++) {
            for (int angle : new int[]{0, 25, -25, 50, -50, 75, -75}) {
                Vec3 back=Vec3.directionFromRotation(0, yaw+angle).scale(-distance);
                BlockPos base=BlockPos.containing(ketel.position().add(back));
                for (int dy : new int[]{0, 1, -1, 2, -2, -3}) {
                    BlockPos pos=base.above(dy);
                    if (!free(pos)) continue;
                    moveTo(pos.getX()+.5, pos.getY(), pos.getZ()+.5, yaw, 0);
                    yHeadRot=yHeadRotO=yBodyRot=yBodyRotO=yaw;
                    entityData.set(IN_DUO_INTRO,ketel.inCutscene());
                    return true;
                }
            }
        }
        return false;
    }

    private boolean free(BlockPos p) {
        if (!level().hasChunkAt(p) || !level().getWorldBorder().isWithinBounds(p) || !level().getBlockState(p.below()).isFaceSturdy(level(), p.below(), net.minecraft.core.Direction.UP))
            return false;
        AABB box = getDimensions(getPose()).makeBoundingBox(Vec3.atBottomCenterOf(p));
        return level().noCollision(this, box) && !level().containsAnyLiquid(box) && level().getEntities(this, box, e -> e instanceof LivingEntity && e.isAlive()).isEmpty();
    }

    private boolean warp(boolean melee) {
        for (int i = 0; i < 36; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = melee ? 2.7 + random.nextDouble() * 1.4 : 4 + random.nextDouble() * 10.5;
            BlockPos base = BlockPos.containing(victim.position().add(Math.cos(a) * r, 0, Math.sin(a) * r));
            for (int j = 0; j <= 10; j++) {
                BlockPos pos = base.above(j % 2 == 0 ? j / 2 : -(j + 1) / 2);
                Vec3 point = Vec3.atBottomCenterOf(pos);
                if (point.distanceToSqr(victim.position()) > (melee ? 24 : 225) || point.distanceToSqr(position()) < 2 || !free(pos))
                    continue;
                if (level().clip(new ClipContext(point.add(0, 2, 0), victim.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS)
                    continue;
                entityData.set(DEST, pos);
                closeWarp = melee;
                begin(WARP);
                return true;
            }
        }
        return false;
    }

    private boolean dance() {
        if (!(brother() instanceof KetelEntity k) || k.isNoAi() || k.furious() || distanceToSqr(k)>48*48) return false;
        if (!k.reserveDance(this)) return false;
        dancingWith = k;
        begin(DANCE);
        return true;
    }

    public boolean conducting(KetelEntity k) {
        return isAlive() && !isNoAi() && entityData.get(ACTION) == DANCE && dancingWith == k && level() == k.level();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (inDuoIntro()) return;
        if (nextWarp > 0 && getTarget() != null) nextWarp--;
        int action = entityData.get(ACTION);
        if (action != IDLE_STATE) {
            advance(action);
            return;
        }
        if (pendingDodge) {
            pendingDodge = false;
            begin(DODGE);
            return;
        }
        if (!(getTarget() instanceof ServerPlayer p) || !valid(p)) return;
        if (nextWarp < 0) nextWarp = 200 + random.nextInt(101);
        face(p);
        victim = p;
        if (nextWarp <= 0) {
            if (warp(false)) return;
            nextWarp = 20;
        }
        if (rest > 0) {
            rest=Math.max(0,rest-cooldownStep());
            return;
        }
        int pick = random.nextInt(4);
        if (pick == 0 && warp(true)) return;
        if (pick == 3 && dance()) return;
        begin((pick == 1 || (pick != 2 && random.nextBoolean())) ? DASH : SHOT);
    }

    private void advance(int action) {
        int t = ++age - BLEND;
        if (action == DODGE) {
            if (t >= 20) finish(6);
            return;
        }
        if (action == WARP) {
            if (age == 12) {
                if (!free(entityData.get(DEST))) {
                    nextWarp = 20;
                    finish(8);
                    return;
                }
                Vec3 to = destination();
                teleportTo(to.x, to.y, to.z);
                nextWarp = 200 + random.nextInt(101);
                if (valid(victim)) face(victim);
            }
            if (age >= WARP_TIME) {
                if (closeWarp && valid(victim)) begin(MELEE);
                else finish(8);
            }
            return;
        }
        if (!valid(victim)) {
            finish(15);
            return;
        }
        if (action == DANCE) {
            if (t >= 60) {
                if (dancingWith != null) dancingWith.enrage(this, victim);
                finish(32);
            }
            return;
        }
        if (action != DASH || t <= DASH_START) face(victim);
        if (action == MELEE) {
            if (t == THROW_DMG) strike(5, 1.605);
            if (t >= 35) finish(32);
        } else if (action == DASH) {
            if (t == DASH_START) {
                playSound(ModSounds.BETEL_DASH.get(), 1.5F, 1.0F);
                Vec3 flat = victim.position().subtract(position()).multiply(1, 0, 1);
                dashStep = flat.normalize().scale(Math.max(0, flat.length() - 1.8) / (DASH_HIT - DASH_START));
            }
            if (t >= DASH_START && t < DASH_HIT) {
                move(MoverType.SELF, dashStep);
                if (horizontalCollision) dashStep = Vec3.ZERO;
            }
            if (t == DASH_HIT) strike(5, 1.003);
            if (t >= 25) finish(34);
        } else if (action == SHOT) {
            if (t == SHOT_1) first = shoot(true);
            if (t == SHOT_2) second = shoot(false);
            if (t >= FINISH_SHOT) finish(38);
        }
    }

    private void strike(double reach, double power) {
        playSound(random.nextBoolean() ? ModSounds.BETEL_SWING1.get() : ModSounds.BETEL_SWING2.get(), 1.4F, .95F + random.nextFloat() * .1F);
        if (distanceTo(victim) > reach || !hasLineOfSight(victim)) return;
        Vec3 d = victim.position().subtract(position()).multiply(1, 0, 1).normalize();
        if (doHurtTarget(victim)) {
            if (PairMotion.carried(victim)) return;
            victim.setDeltaMovement(d.x * power, .34, d.z * power);
            victim.hurtMarked = true;
        }
    }

    private BetelProjEntity shoot(boolean right) {
        ServerLevel world = (ServerLevel) level();
        Vec3 offset = right ? new Vec3(-2.293, 4.917, -1.530) : new Vec3(2.699, 4.346, -1.232);
        Vec3 at = position().add(offset.yRot(-getYRot() * Mth.DEG_TO_RAD));
        Vec3 aim = victim.getBoundingBox().getCenter().subtract(at).normalize();
        QueenBurst.impact(world, at, aim, 0);
        world.playSound(null, at.x, at.y, at.z, ModSounds.SCARABQ_SHOT.get(), SoundSource.HOSTILE, 1.65F, .96F + random.nextFloat() * .08F);
        BetelProjEntity hand = ModEntities.BETEL_PROJ.get().create(world);
        if (hand != null) {
            hand.launch(this, victim, at, aim, right ? 1 : -1);
            world.addFreshEntity(hand);
        }
        return hand;
    }

    boolean owns(BetelProjEntity hand) {
        return isAlive() && !isNoAi() && entityData.get(ACTION) == SHOT && (hand == first || hand == second);
    }

    boolean claim(BetelProjEntity hand) {
        if (!owns(hand) || caught != null) return false;
        caught = hand;
        return true;
    }

    void releaseHand(BetelProjEntity hand) {
        if (caught == hand) caught = null;
    }

    void confirmHand(BetelProjEntity hand) {
        if (caught != hand || !owns(hand)) return;
        BetelProjEntity other = hand == first ? second : first;
        if (other != null && !other.rebounding()) other.fade();
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (inDuoIntro() && !src.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                && !src.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) return false;
        Entity e = src.getDirectEntity();
        if (src.is(DamageTypeTags.IS_PROJECTILE) || e instanceof Projectile || e instanceof QueenProjEntity || e instanceof OsirisSplitEntity || src.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD) || src.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL))
            return super.hurt(src, amount);
        if (!level().isClientSide && isAlive() && e instanceof LivingEntity && e == src.getEntity() && tickCount - ring >= 4) {
            playSound(SoundEvents.ANVIL_LAND, .56F, 1.65F);
            ring = tickCount;
            if (entityData.get(ACTION) == IDLE_STATE) begin(DODGE);
            else if (entityData.get(ACTION) != DODGE) pendingDodge = true;
        }
        return false;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (warping() && destination().distanceToSqr(x, y, z) < .25) {
            super.lerpTo(x, y, z, yaw, pitch, 1, true);
            setPos(x, y, z);
            xo = x;
            yo = y;
            zo = z;
            xOld = x;
            yOld = y;
            zOld = z;
            return;
        }
        super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
    }

    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        super.travel(Vec3.ZERO);
    }

    @Override
    public void tick() {
        if (!level().isClientSide) entityData.set(IN_DUO_INTRO,brother() instanceof KetelEntity k && k.inCutscene());
        super.tick();
        if (!level().isClientSide) yHeadRot = yBodyRot = getYRot();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        var controller = new AnimationController<BetelEntity>(this, "controller", BLEND, state -> state.setAndContinue(CLIPS[entityData.get(ACTION)]));
        controller.setCustomInstructionKeyframeHandler(e -> {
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
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/emissive/betel_emissive.png");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
