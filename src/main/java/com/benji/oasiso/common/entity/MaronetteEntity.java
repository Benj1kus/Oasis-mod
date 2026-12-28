package com.benji.oasiso.common.entity;

import com.benji.oasiso.ModSounds;
import com.benji.oasiso.Oasiso;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class MaronetteEntity extends Monster implements GeoEntity, GlowmaskEntity, MiniBossHealthBar {
    private static final double HOVER_HEIGHT = 5.0, BOB = .16;
    private static final int FRAME_TICKS = 4;
    private static final ResourceLocation[] BASE = frames("textures/entity/maronette");
    private static final ResourceLocation[] GLOW = frames("textures/entity/emissive/maronette_emissive");

    private static ResourceLocation[] frames(String prefix) {
        ResourceLocation[] result = new ResourceLocation[6];
        for (int i = 0; i < result.length; i++) {
            String suffix = i == 0 ? "" : "_" + (i + 1);
            result[i] = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, prefix + suffix + ".png");
        }
        return result;
    }

    private Vec3 wind = Vec3.ZERO, lastWind = Vec3.ZERO;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public MaronetteEntity(EntityType<? extends Mob> type, Level level) {
        super((EntityType<? extends Monster>) type, level);
        setNoGravity(true);
    }

    @Override
    public boolean showMiniBossHealthBar() {
        return isAlive();
    }


    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation POSES = RawAnimation.begin().thenPlayAndHold("poses");
    private static final int BLEND = 3;

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 600.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    public static final int REST = 0, HOOK = 1, WHIP = 2, POSE = 3, REEL = 4;
    public static final int LATCH = 9, SLAM = 23, WHIP_END = 46, REEL_TIME = 7;
    public static final double WHIP_RADIUS = 5, POSE_RADIUS = 10;
    private static final int[] KEYS = {BLEND + 5, BLEND + 24, BLEND + 43};
    private static final byte LATCH_FX = 90, WHIP_FX = 91, POSE_FX = 92;
    private static final EntityDataAccessor<CompoundTag> ACTION =
            SynchedEntityData.defineId(MaronetteEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final double NEAR = 5.5, FAR = 11;
    private static final float SIDE_HOOK_CHANCE = .55F;
    private static final float POSE_CHANCE = .42F;
    private static final int HOOK_MIN_DELAY = 80, HOOK_MAX_DELAY = 130;
    private int rest = 26, hookCooldown = 24;
    private boolean lastWasPose;

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, new CompoundTag());
    }

    public int action() { return entityData.get(ACTION).getInt("mode"); }
    public int ends() { return entityData.get(ACTION).getInt("n"); }
    public double age(float partial) {
        return Math.max(0, level().getGameTime() - entityData.get(ACTION).getLong("start") + (double) partial);
    }

    public Vec3 endpoint(int i) {
        CompoundTag tag = entityData.get(ACTION);
        return new Vec3(tag.getDouble("x" + i), tag.getDouble("y" + i), tag.getDouble("z" + i));
    }

    private void begin(int mode, Vec3... points) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("mode", mode);
        tag.putLong("start", level().getGameTime());
        tag.putInt("n", points.length);
        for (int i = 0; i < points.length; i++) {
            tag.putDouble("x" + i, points[i].x);
            tag.putDouble("y" + i, points[i].y);
            tag.putDouble("z" + i, points[i].z);
        }
        entityData.set(ACTION, tag);
    }

    private void finish(int delay) {
        begin(REST);
        rest = delay;
    }

    private Vec3 ground(Vec3 from, double down) {
        if (!level().hasChunkAt(BlockPos.containing(from))) return null;
        var hit = level().clip(new ClipContext(from, from.add(0, -down, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP
                ? hit.getLocation() : null;
    }

    private boolean clearTo(Vec3 point) {
        return level().clip(new ClipContext(position().add(0, 1.25, 0), point.add(0, .05, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private boolean hook(Player player, double distance) {
        for (int i = 0; i < 20; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double r = 6 + random.nextDouble() * 3.4;
            double x = Math.floor(player.getX() + Math.cos(angle) * r) + .5;
            double z = Math.floor(player.getZ() + Math.sin(angle) * r) + .5;
            Vec3 anchor = ground(new Vec3(x, player.getY() + 2.5, z), 8);
            if (anchor == null || anchor.distanceToSqr(player.position()) > 100) continue;
            double travel = anchor.subtract(position()).horizontalDistance();
            if (travel < 4 || travel > 30 || (distance > FAR && travel > distance) || !clearTo(anchor)) continue;
            if (!level().noCollision(this, getBoundingBox().move(anchor.add(0, HOVER_HEIGHT, 0).subtract(position()))))
                continue;
            face(anchor);
            begin(HOOK, anchor);
            hookCooldown = HOOK_MIN_DELAY + random.nextInt(HOOK_MAX_DELAY - HOOK_MIN_DELAY + 1);
            return true;
        }
        hookCooldown = 30;
        return false;
    }

    private void face(Vec3 p) {
        Vec3 d = p.subtract(position());
        if (d.horizontalDistanceSqr() < .001) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        setYRot(yaw);
        yHeadRot = yBodyRot = yaw;
    }

    private void choose(Player player) {
        Vec3 delta = player.position().subtract(position()).multiply(1, 0, 1);
        double d = delta.length();
        face(player.position());
        if (rest > 0 || !hasLineOfSight(player)) return;
        if (hookCooldown == 0 && (d < NEAR || d > FAR || random.nextFloat() < SIDE_HOOK_CHANCE)
                && hook(player, d)) return;

        if (d <= POSE_RADIUS && !lastWasPose && random.nextFloat() < POSE_CHANCE) {
            Vec3 floor = ground(position().add(0, .1, 0), HOVER_HEIGHT + 2);
            if (floor != null) {
                begin(POSE, floor);
                lastWasPose = true;
                return;
            }
        }
        Vec3 forward = d < .01 ? Vec3.directionFromRotation(0, getYRot()) : delta.normalize();
        Vec3 side = new Vec3(forward.z, 0, -forward.x);
        int n = 1 << random.nextInt(3);
        Vec3[] tips = new Vec3[n];
        for (int i = 0; i < n; i++) {
            double lane = i - (n - 1) * .5;
            Vec3 aim = player.position().add(side.scale(lane * 2.9))
                    .add(forward.scale(n == 4 ? (Math.abs(lane) > 1 ? -1.2 : 1.2) : 0));
            tips[i] = ground(aim.add(0, 1.2, 0), 9);
            if (tips[i] == null || !clearTo(tips[i])) {
                Vec3 center = ground(player.position().add(0, 1, 0), 9);
                if (center == null || !clearTo(center)) {
                    rest = 10;
                    return;
                }
                tips = new Vec3[]{center};
                break;
            }
        }
        lastWasPose = false;
        begin(WHIP, tips);
    }

    private void chainSound(Vec3 p, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, p.x, p.y, p.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    private Vec3 pull(int tick) {
        Vec3 anchor = endpoint(0);
        if (tick < LATCH) return Vec3.ZERO;
        Vec3 here = ground(anchor.add(0, .15, 0), .3);
        Vec3 to = anchor.subtract(position()).multiply(1, 0, 1);
        double d = to.length();
        if (here == null || !clearTo(anchor) || d < .12 || tick > LATCH + 64) {
            begin(REEL, anchor);
            return Vec3.ZERO;
        }
        if (tick == LATCH) {
            chainSound(anchor, SoundEvents.CHAIN_PLACE, 2F, 1.42F);
            level().broadcastEntityEvent(this, LATCH_FX);
        }
        int t = tick - LATCH;
        if (t % 4 == 2) chainSound(position(), SoundEvents.CHAIN_STEP, 1.45F, 1.05F + .35F * random.nextFloat());
        double speed = Math.min(Math.min(.96, .16 * t), d * .32);
        Vec3 step = to.scale(speed / d);
        if (!level().noCollision(this, getBoundingBox().move(step))) {
            begin(REEL, anchor);
            return Vec3.ZERO;
        }
        return step;
    }

    private void strike(int pose) {
        boolean pulse = pose > 0;
        double radius = pulse ? POSE_RADIUS : WHIP_RADIUS;
        if (pulse) playSound(ModSounds.QUI_HURT.get(), 1.6F, 1F);
        else {
            int count = ends();
            float volume = 1.4F / (float) Math.sqrt(count);
            for (int i = 0; i < count; i++) {
                SoundEvent hit = random.nextBoolean() ? ModSounds.KETEL_IMPACT1.get() : ModSounds.KETEL_IMPACT2.get();
                chainSound(endpoint(i), hit, volume, .93F + random.nextFloat() * .14F);
            }
        }
        level().broadcastEntityEvent(this, pulse ? (byte) (POSE_FX + pose - 1) : WHIP_FX);
        for (Player player : level().players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) continue;
            for (int i = 0; i < ends(); i++) {
                Vec3 diff = player.position().subtract(endpoint(i));
                if (diff.horizontalDistanceSqr() > radius * radius || Math.abs(diff.y) > 4) continue;
                if (player.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE)) && pulse) {
                    Vec3 velocity = player.getDeltaMovement();
                    player.setDeltaMovement(velocity.x, .55, velocity.z);
                    player.hurtMarked = true;
                }
                break;
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id >= LATCH_FX && id < POSE_FX + KEYS.length) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.benji.oasiso.client.ketel.MaronetteFx.impact(this, id - WHIP_FX));
        } else super.handleEntityEvent(id);
    }

    private Vec3 combat() {
        if (hookCooldown > 0) hookCooldown--;
        if (rest > 0) rest--;
        int tick = action() == REST ? 0 : (int) age(0);
        switch (action()) {
            case HOOK -> { return pull(tick); }
            case REEL -> { if (tick >= REEL_TIME) finish(7); }
            case WHIP -> {
                if (tick == SLAM) strike(0);
                if (tick >= WHIP_END) finish(26 + random.nextInt(25));
            }
            case POSE -> {
                for (int i = 0; i < KEYS.length; i++) if (tick == KEYS[i]) strike(i + 1);
                if (tick >= BLEND + 60) finish(32 + random.nextInt(20));
            }
            default -> {
                if (getTarget() instanceof Player player && player.isAlive()) choose(player);
            }
        }
        return Vec3.ZERO;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!isAlive() || isPassenger()) return;
        setNoGravity(true);
        fallDistance = 0;
        Vec3 pos = position();
        var floor = level().clip(new ClipContext(pos.add(0, .05, 0),
                new Vec3(pos.x, level().getMinBuildHeight() - 1, pos.z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        Vec3 velocity = getDeltaMovement();
        double target = floor.getType() == HitResult.Type.MISS ? pos.y
                : floor.getLocation().y + HOVER_HEIGHT + BOB * Math.cos(tickCount * Math.PI / 30);
        double vy = Mth.clamp(velocity.y * .56 + (target - pos.y) * .088, -.26, .26);
        Vec3 step = combat();
        setDeltaMovement(step.x, vy, step.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            lastWind = wind;
            Vec3 delta = position().subtract(xo, yo, zo);
            wind = delta.lengthSqr() > 9 ? Vec3.ZERO : wind.lerp(delta, .30);
        }
    }

    public Vec3 flameMotion(float partial) {
        return lastWind.lerp(wind, partial);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", BLEND,
                event -> event.setAndContinue(action() == POSE ? POSES : IDLE)));
    }

    private int frame() {
        return (tickCount / FRAME_TICKS) % BASE.length;
    }

    public ResourceLocation bodyTexture() {
        return BASE[frame()];
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return GLOW[frame()];
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
