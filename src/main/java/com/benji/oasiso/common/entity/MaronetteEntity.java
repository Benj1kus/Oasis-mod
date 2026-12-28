package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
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
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("poses");
    private static final int BLEND = 3;

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 600.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.FOLLOW_RANGE, 30.0D);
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
        setDeltaMovement(velocity.x, vy, velocity.z);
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
                event -> {
                    double dx = getX() - xo, dz = getZ() - zo;
                    return event.setAndContinue(dx * dx + dz * dz > .0001 ? WALK : IDLE);
                }));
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
