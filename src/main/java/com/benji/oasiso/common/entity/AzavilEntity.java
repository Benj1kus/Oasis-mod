package com.benji.oasiso.common.entity;

import com.benji.oasiso.ModSounds;
import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.nephritis.NephritisProjectile;
import com.benji.oasiso.common.nephritis.NephritisSpearItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public class AzavilEntity extends AbstractAzavilEntity {
    private static final double SIGHT = 15.0;
    private static final double THROW_RANGE = 8.0;
    private static final int ATTACK_TICKS = BLEND + 23;
    private static final int RELEASE_TICK = BLEND + 7;
    private static final int RELOAD_TICKS = 60;
    private static final float[] ESCAPE_ANGLES = {0, 30, -30, 60, -60, 85, -85};

    final AzavilLoot loot = new AzavilLoot();
    private long nextScan;
    private long nextPath;
    private long nextThrow;
    private boolean released;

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
            setTarget(null);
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

    public static boolean isPrey(Entity entity) {
        return entity instanceof Mob && !(entity instanceof AbstractAzavilEntity) && (entity instanceof CowritEntity || entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER);
    }

    private boolean visiblePrey(LivingEntity mob) {
        return mob != null && mob.level() == level() && mob.isAlive() && isPrey(mob) && distanceToSqr(mob) <= SIGHT * SIGHT && !isAlliedTo(mob) && canAttack(mob) && getSensing().hasLineOfSight(mob);
    }

    private Mob findPrey() {
        Mob nearest = null;
        double best = SIGHT * SIGHT;
        for (Mob mob : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(SIGHT), AzavilEntity::isPrey)) {
            double distance = distanceToSqr(mob);
            if (distance <= best && visiblePrey(mob)) {
                nearest = mob;
                best = distance;
            }
        }
        return nearest;
    }

    @Override
    protected boolean tickDefense(long now) {
        if (action() == Action.RUN) {
            if (now < actionEnd && !getNavigation().isDone()) return true;
            start(Action.FREE, 0);
        }
        if (action() == Action.ATTACK) {
            if (now < actionEnd) {
                tickThrow(now);
                return true;
            }
            start(Action.FREE, 0);
        }

        ItemEntity drop = loot.nearest(this, now);
        if (drop != null) {
            leavePair();
            if (getTarget() != null) setTarget(null);
            approach(drop, Action.LOOT_RUN, now);
            return true;
        }
        if (action() == Action.LOOT_RUN) start(Action.FREE, 0);

        LivingEntity target = getTarget();
        if (target != null && !visiblePrey(target)) {
            setTarget(null);
            target = null;
        }
        if (target == null && now >= nextScan) {
            nextScan = now + 5;
            Mob candidate = findPrey();
            if (candidate != null) {
                setTarget(candidate);
                target = getTarget();
            }
        }
        if (!visiblePrey(target)) {
            if (action() == Action.ATTACK_RUN || action() == Action.RELOAD) start(Action.FREE, 0);
            return false;
        }

        leavePair();
        face(target);
        if (now < nextThrow) {
            if (action() != Action.RELOAD) start(Action.RELOAD, 0);
        } else if (distanceToSqr(target) > THROW_RANGE * THROW_RANGE) {
            approach(target, Action.ATTACK_RUN, now);
        } else {
            released = false;
            start(Action.ATTACK, ATTACK_TICKS);
        }
        return true;
    }

    private void approach(Entity goal, Action animation, long now) {
        if (action() != animation) {
            start(animation, 0);
            nextPath = now;
        }
        if (now >= nextPath) {
            getNavigation().moveTo(goal, 1.35);
            nextPath = now + 5;
        }
    }

    private void tickThrow(long now) {
        LivingEntity target = getTarget();
        boolean visible = visiblePrey(target);
        if (visible) face(target);
        // At 0.3333 s the animated spear bone scales to zero.
        if (released || now < actionEnd - ATTACK_TICKS + RELEASE_TICK) return;
        released = true;
        if (!visible) return;

        NephritisProjectile spear = new NephritisProjectile(NephritisSpearItem.PROJECTILE.get(), level());
        spear.launchFromAzavil(this, target);
        if (level().addFreshEntity(spear)) {
            nextThrow = actionEnd + RELOAD_TICKS;
            playSound(SoundEvents.TRIDENT_THROW, 0.9F, 1.1F);
        }
    }

    @Override
    public boolean requiresCustomPersistence() {
        return loot.hasItems() || super.requiresCustomPersistence();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        loot.dropAll(this);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        loot.save(tag);
        tag.putLong("AzavilNextThrow", nextThrow);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loot.load(tag);
        nextThrow = tag.getLong("AzavilNextThrow");
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (isTalking()) return null;
        SoundEvent[] sounds = {ModSounds.AZAVIL_IDLE1.get(), ModSounds.AZAVIL_IDLE2.get()};

        return sounds[this.random.nextInt(sounds.length)];
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return ModSounds.AZAVIL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.AZAVIL_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState blockIn) {
        this.playSound(ModSounds.AZAVIL_STEP.get(), 1.0F, 1.0F);
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/emissive/azavil_emissive.png");
    }
}
