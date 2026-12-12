package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import com.benji.oasiso.ModSounds;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public abstract class AbstractAzavilEntity extends PathfinderMob implements GeoEntity, GlowmaskEntity {
    protected static final int BLEND = 2;
    private static final int SOCIAL_INTERVAL = 100;
    private static final double RANGE = 8.0;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(AbstractAzavilEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");

    protected enum Action {
        FREE(IDLE), APPROACH(WALK), RUN(RawAnimation.begin().thenLoop("run")), TALK(RawAnimation.begin().thenLoop("talk")), CLAP(RawAnimation.begin().thenLoop("clap")), ATTACK(RawAnimation.begin().thenPlay("attack")), BLOCK(RawAnimation.begin().thenPlay("block")), ATTACK_RUN(RawAnimation.begin().thenLoop("attack_run")), RELOAD(IDLE), LOOT_RUN(RawAnimation.begin().thenLoop("run"));

        final RawAnimation animation;

        Action(RawAnimation animation) {
            this.animation = animation;
        }
    }

    private static final Action[] ACTIONS = Action.values();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private AbstractAzavilEntity partner;
    private Player audience;
    private long nextSocial;
    private Player pendingApplause;
    private long applauseDeadline;
    protected long actionEnd;

    protected AbstractAzavilEntity(EntityType<? extends Mob> type, Level level) {
        super((EntityType<? extends PathfinderMob>) type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, Action.FREE.ordinal());
    }

    protected final Action action() {
        return ACTIONS[entityData.get(ACTION)];
    }

    public final boolean isTalking() {
        return action() == Action.TALK && isAlive();
    }

    protected final void start(Action next, int ticks) {
        getNavigation().stop();
        entityData.set(ACTION, next.ordinal());
        actionEnd = level().getGameTime() + ticks;
        if (next != Action.CLAP) audience = null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        long now = level().getGameTime();
        if (pendingApplause != null && (now > applauseDeadline || !pendingApplause.isAlive() || pendingApplause.level() != level()))
            pendingApplause = null;
        if (tickDefense(now)) return;
        if (action() == Action.CLAP) {
            if (now < actionEnd) {
                if (audience != null && audience.isAlive() && audience.level() == level()) face(audience);
                return;
            }
            start(Action.FREE, 0);
        }
        if (pendingApplause != null) {
            applaud(now);
            return;
        }
        if (partner != null) {
            tickPair(now);
            return;
        }
        if (now >= nextSocial && (now + getId()) % 20 == 0) {
            tryPair(now);
            if (partner != null) return;
        }
        if (getNavigation().isDone() && random.nextInt(120) == 0) {
            Vec3 dest = LandRandomPos.getPos(this, 10, 7);
            if (dest != null) getNavigation().moveTo(dest.x, dest.y, dest.z, 0.8);
        }
    }

    protected abstract boolean tickDefense(long now);

    protected final void face(LivingEntity other) {
        getLookControl().setLookAt(other, 35.0F, 30.0F);
        lookAt(other, 25.0F, 25.0F);
    }

    private boolean available() {
        return isAlive() && !isNoAi() && action() == Action.FREE && getTarget() == null;
    }

    private void tryPair(long now) {
        if (!available()) return;
        AbstractAzavilEntity closest = null;
        double best = RANGE * RANGE;
        for (AbstractAzavilEntity other : level().getEntitiesOfClass(AbstractAzavilEntity.class, getBoundingBox().inflate(RANGE))) {
            if (other.getId() <= getId() || !other.available() || now < other.nextSocial) continue;
            double distance = distanceToSqr(other);
            if (distance <= best && hasLineOfSight(other)) {
                best = distance;
                closest = other;
            }
        }
        if (closest == null) return;
        nextSocial = now + SOCIAL_INTERVAL;
        if (random.nextFloat() >= 0.30F) return;
        partner = closest;
        closest.partner = this;
        start(Action.APPROACH, 100);
        closest.start(Action.APPROACH, 100);
    }

    private void tickPair(long now) {
        if (!partner.isAlive() || partner.level() != level() || partner.partner != this || partner.isNoAi() || now >= actionEnd || distanceToSqr(partner) > RANGE * RANGE) {
            leavePair();
            return;
        }
        face(partner);
        if (isTalking()) {
            if (distanceToSqr(partner) > 9 || !hasLineOfSight(partner)) {
                leavePair();
                return;
            }
            if ((actionEnd - now) % 20 == 0) {
                float pitch = 1.0F + random.nextFloat() * 0.3F;
                this.playSound(ModSounds.TALK.get(), 0.8F, pitch);
            }

            return;
        }
        if (distanceToSqr(partner) <= 4 && hasLineOfSight(partner)) {
            int duration = BLEND + 20 * (2 + random.nextInt(2));
            start(Action.TALK, duration);
            partner.start(Action.TALK, duration);
            partner.face(this);
        } else if ((actionEnd - now) % 10 == 0 || actionEnd - now == 99) {
            getNavigation().moveTo(partner, 0.95);
        }
    }

    protected final void leavePair() {
        if (partner == null) return;
        AbstractAzavilEntity other = partner;
        clearPair();
        if (other.partner == this) other.clearPair();
    }

    private void clearPair() {
        partner = null;
        nextSocial = level().getGameTime() + 160;
        start(Action.FREE, 0);
    }

    private void applaud(long now) {
        leavePair();
        int cycles = 2 + random.nextInt(2);
        start(Action.CLAP, BLEND + Math.round(0.4167F * 20 * cycles));
        audience = pendingApplause;
        pendingApplause = null;
        nextSocial = Math.max(nextSocial, now + SOCIAL_INTERVAL);
        face(audience);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMonsterDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || dead.getType().getCategory() != MobCategory.MONSTER || !(event.getSource().getEntity() instanceof Player player))
            return;

        for (AbstractAzavilEntity mob : player.level().getEntitiesOfClass(AbstractAzavilEntity.class, player.getBoundingBox().inflate(RANGE))) {
            if (!mob.isAlive() || mob.isNoAi() || mob.distanceToSqr(player) > RANGE * RANGE) continue;
            mob.pendingApplause = player;
            mob.applauseDeadline = mob.level().getGameTime() + 100;
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", BLEND, state -> {
            Action current = action();
            if (current == Action.FREE || current == Action.APPROACH)
                return state.setAndContinue(state.isMoving() ? WALK : IDLE);
            if ((current == Action.RUN || current == Action.LOOT_RUN || current == Action.ATTACK_RUN) && !state.isMoving())
                return state.setAndContinue(IDLE);
            return state.setAndContinue(current.animation);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
