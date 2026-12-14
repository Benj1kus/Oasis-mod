package com.benji.oasiso.common.entity;

import com.benji.oasiso.ModSounds;
import com.benji.oasiso.Oasiso;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class AzavilWarEntity extends AbstractAzavilEntity {
    private static final EntityDataAccessor<CompoundTag> DUEL = SynchedEntityData.defineId(AzavilWarEntity.class, EntityDataSerializers.COMPOUND_TAG);
    AzazulDuel duel;
    private AzavilWarEntity rival;
    private static final float BLOCK_CHANCE = 0.30F;
    private static final int ATTACK_TICKS = BLEND + 15;
    private static final int HIT_TICK = BLEND + 8;
    private static final double REACH = 2.0;
    private long nextAttack;
    private long nextPath;
    private static final double SIGHT = 15.0D;
    private long nextScan;
    private LivingEntity swingTarget;

    public AzavilWarEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.MOVEMENT_SPEED, 0.20D).add(Attributes.KNOCKBACK_RESISTANCE, 0.2D).add(Attributes.ATTACK_DAMAGE, 10.0D).add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DUEL, new CompoundTag());
    }

    void enterDuel(AzazulDuel match, AzavilWarEntity opponent) {
        duel = match;
        rival = opponent;
        setPersistenceRequired();
        start(Action.RELOAD, 0);
        turnToRival();
    }

    private void turnToRival() {
        float yaw = (float) Math.toDegrees(Math.atan2(rival.getZ() - getZ(), rival.getX() - getX())) - 90;
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        face(rival);
    }

    void syncDuel(UUID owner, UUID other, boolean fighting, boolean first, int stake) {
        CompoundTag state = new CompoundTag();
        if (owner != null) state.putUUID("Owner", owner);
        if (other != null) state.putUUID("Other", other);
        state.putBoolean("Fighting", fighting);
        state.putBoolean("First", first);
        state.putInt("Stake", stake);
        entityData.set(DUEL, state);
    }

    public int displayedStake() {
        CompoundTag data = entityData.get(DUEL);
        return data.contains("Stake") ? data.getInt("Stake") : -1;
    }

    public int outlineColor(UUID viewer) {
        CompoundTag data = entityData.get(DUEL);
        if (data.isEmpty()) return 0;
        if (data.hasUUID("Owner") && data.getUUID("Owner").equals(viewer)) return 0x248AFF;
        if (data.hasUUID("Other") && data.getUUID("Other").equals(viewer)) return 0xFF303A;
        if (!data.getBoolean("Fighting")) return 0xE5EAF0;
        return data.getBoolean("First") ? 0x248AFF : 0xFF303A;
    }

    void beginDuel(int delay) {
        start(Action.RELOAD, 0);
        nextAttack = level().getGameTime() + delay;
        setTarget(rival);
    }

    long celebrate() {
        setTarget(null);
        swingTarget = null;
        int cycles = 2 + random.nextInt(2);
        start(Action.CLAP, BLEND + Math.round(20 * 0.4167F * cycles));
        return actionEnd;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (entityData.get(DUEL).isEmpty()) return super.mobInteract(player, hand);
        if (duel != null) duel.select(this, player, hand);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPushable() {
        return entityData.get(DUEL).isEmpty() && super.isPushable();
    }

    @Override
    public boolean shouldBeSaved() {
        return duel == null && super.shouldBeSaved();
    }

    @Override
    protected boolean shouldDropLoot() {
        return duel == null && super.shouldDropLoot();
    }

    @Override
    public boolean shouldDropExperience() {
        return duel == null && super.shouldDropExperience();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (duel != null && (!duel.fighting() || source.getDirectEntity() != rival)) return false;
        if (!(level() instanceof ServerLevel server) || !isAlive() || isNoAi() || amount <= 0 || isInvulnerableTo(source)) {
            return super.hurt(source, amount);
        }
        if (duel != null) duel.refreshCombatTimeout();
        boolean blocked = random.nextFloat() < BLOCK_CHANCE;
        if (!blocked) {
            boolean damaged = super.hurt(source, amount);
            if (damaged && !isAlive() && duel != null) duel.knockedOut(this);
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
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.65), getZ(), 12, 0.32, 0.25, 0.32, 0.12);
            return false;
        }
        return true;
    }

    private Mob findEnemy() {
        Mob nearest = null;
        double best = SIGHT * SIGHT;

        for (Mob mob : level().getEntitiesOfClass(
                Mob.class,
                getBoundingBox().inflate(SIGHT),
                AzavilEntity::isPrey)) {

            double distance = distanceToSqr(mob);

            if (distance <= best
                    && mob.isAlive()
                    && !isAlliedTo(mob)
                    && canAttack(mob)
                    && getSensing().hasLineOfSight(mob)) {

                nearest = mob;
                best = distance;
            }
        }

        return nearest;
    }

    @Override
    protected boolean tickDefense(long now) {
        if (duel != null) {
            if (!duel.valid(this)) {
                discard();
                return true;
            }
            if (!duel.fighting()) {
                if (action() != Action.CLAP) turnToRival();
                return true;
            }
            if (!rival.isAlive()) return true;
            if (getTarget() != rival) setTarget(rival);
            if (action() == Action.RELOAD) start(Action.FREE, 0);
        }
        LivingEntity target = getTarget();
        if (target != null && (target.level() != level() || !target.isAlive() || !canAttack(target) || distanceToSqr(target) > 30 * 30)) {
            setTarget(null);
            target = null;
        }
        if (duel == null && target == null && now >= nextScan) {
            nextScan = now + 5;

            Mob enemy = findEnemy();

            if (enemy != null) {
                leavePair();

                if (action() == Action.CLAP) {
                    start(Action.FREE, 0);
                }

                setTarget(enemy);
                target = getTarget();
                nextPath = 0;
            }
        }
        if (target != null) face(target);
        if (action() == Action.BLOCK && now < actionEnd) return true;
        if (action() == Action.ATTACK && now < actionEnd) {
            if (now == actionEnd - ATTACK_TICKS + HIT_TICK && target != null && target == swingTarget && inReach(target)) {
                swingTarget = null;
                if (duel == null) doHurtTarget(target);
                else if (target == rival) rival.hurt(damageSources().mobAttack(this), 2.0F);
            }
            return true;
        }
        if (action() == Action.BLOCK || action() == Action.ATTACK) {
            swingTarget = null;
            start(Action.FREE, 0);
        }
        if (target == null) {
            if (action() == Action.RUN) start(Action.FREE, 0);
            return duel != null;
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

    @Override
    protected SoundEvent getAmbientSound() {
        if (isTalking()) return null;
        SoundEvent[] sounds = {ModSounds.AZAVIL_WAR_IDLE1.get(), ModSounds.AZAVIL_WAR_IDLE2.get()};

        return sounds[this.random.nextInt(sounds.length)];
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return ModSounds.AZAVIL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.AZAVIL_WAR_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState blockIn) {
        this.playSound(ModSounds.AZAVIL_WAR_STEP.get(), 1.0F, 1.0F);
    }

    private boolean inReach(LivingEntity target) {
        return distanceToSqr(target) <= REACH * REACH && hasLineOfSight(target);
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/emissive/azavil_war_emissive.png");
    }
}
