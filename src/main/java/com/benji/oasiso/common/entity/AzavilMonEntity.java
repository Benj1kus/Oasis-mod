package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.ModSounds;
import com.benji.oasiso.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.Animation;
import java.util.EnumSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AzavilMonEntity extends PathfinderMob implements GeoEntity, GlowmaskEntity  {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public AzavilMonEntity(EntityType<? extends Mob> type, Level level) {
        super((EntityType<? extends PathfinderMob>) type, level);
    }

    private static final RawAnimation[] IDLES = {
            RawAnimation.begin().then("idle", Animation.LoopType.PLAY_ONCE),
            RawAnimation.begin().then("idle2", Animation.LoopType.PLAY_ONCE),
            RawAnimation.begin().then("idle3", Animation.LoopType.PLAY_ONCE)
    };
    private int currentIdle = -1;
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final int BLEND = 3;

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2D)
                .add(Attributes.ATTACK_DAMAGE, 0.0D)
                .add(Attributes.FOLLOW_RANGE, 30.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override public boolean canUse() { return customer != null; }
            @Override public boolean requiresUpdateEveryTick() { return true; }
            @Override public void tick() {
                getNavigation().stop();
                if (customer != null) getLookControl().setLookAt(customer, 40F, 40F);
            }
        });
        this.goalSelector.addGoal(2, new PanicGoal(this, 1.4D));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8D));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", BLEND,
                event -> {
                    if (event.isMoving() && !shop().hasUUID("Buyer")) {
                        currentIdle = -1;
                        return event.setAndContinue(WALK);
                    }
                    if (currentIdle < 0) currentIdle = 0;
                    else if (event.getController().hasAnimationFinished()) {
                        currentIdle = random.nextInt(IDLES.length);
                        event.getController().forceAnimationReset();
                    }
                    return event.setAndContinue(IDLES[currentIdle]);
                }));
    }

    @Override
    public ResourceLocation getGlowmaskTexture() {
        return ResourceLocation.fromNamespaceAndPath(
                Oasiso.MODID,
                "textures/entity/emissive/azavil_mon_emissive.png"
        );
    }

    @Override
    protected SoundEvent getAmbientSound() {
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
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
    public static final int OPEN_TICKS = 400, HOLD_TICKS = 60;
    public static final double OFFSET = 0.94, HEIGHT = 0.78, WIDTH = 1.68;
    private static final EntityDataAccessor<CompoundTag> SHOP =
            SynchedEntityData.defineId(AzavilMonEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private ServerPlayer customer;
    private int holding;
    private long started, lastPulse, readyAt;
    private boolean completed;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SHOP, new CompoundTag());
    }

    private CompoundTag shop() { return entityData.get(SHOP); }
    public long opened() { return shop().getLong("Opened"); }
    public long resultTime() { return shop().getLong("Time"); }
    public int result() { return shop().getInt("Result"); }
    public boolean shopping(Player p) {
        return p != null && shop().hasUUID("Buyer") && shop().getUUID("Buyer").equals(p.getUUID());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || player.isSpectator()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer buyer && customer == null) {
            for (AzavilMonEntity previous : level().getEntitiesOfClass(AzavilMonEntity.class,
                    getBoundingBox().inflate(16), m -> m.customer == buyer)) previous.closeShop();
            customer = buyer;
            getNavigation().stop();
            getLookControl().setLookAt(buyer, 60F, 60F);
            CompoundTag state = new CompoundTag();
            state.putUUID("Buyer", buyer.getUUID());
            state.putLong("Opened", level().getGameTime());
            entityData.set(SHOP, state);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void closeShop() {
        customer = null;
        holding = 0;
        completed = false;
        readyAt = 0;
        entityData.set(SHOP, new CompoundTag());
    }

    private boolean validBuyer() {
        return customer != null && customer.isAlive() && !customer.isRemoved()
                && !customer.isSpectator() && customer.level() == level() && isAlive()
                && distanceToSqr(customer) <= 64 && level().getGameTime() - opened() < OPEN_TICKS;
    }

    @Override
    public void tick() {
        super.tick();
        if (customer == null) return;
        if (!validBuyer()) {
            closeShop();
            return;
        }
        getNavigation().stop();
        lookAt(customer, 35F, 40F);
        setYBodyRot(getYRot());
        if (holding != 0 && (level().getGameTime() - lastPulse > 12 || !onCard(customer, holding))) {
            holding = 0;
        }
    }

    public Vec3 right(Vec3 eye) {
        return new Vec3(eye.z - getZ(), 0, getX() - eye.x).normalize();
    }

    public int pick(Vec3 eye, Vec3 ray, double tolerance) {
        Vec3 right = right(eye);
        Vec3 normal = new Vec3(right.z, 0, -right.x);
        Vec3 center = position().add(0, getBbHeight() + HEIGHT, 0);
        double denom = normal.dot(ray);
        if (denom < 0.001) return 0;
        double t = normal.dot(center.subtract(eye)) / denom;
        if (t < 0 || t > 12) return 0;
        Vec3 hit = eye.add(ray.scale(t));
        double x = hit.subtract(center).dot(right);
        if (Math.abs(Math.abs(x) - OFFSET) > WIDTH / 2 + tolerance
                || Math.abs(hit.y - center.y) > WIDTH / 4 + tolerance) return 0;
        if (level().clip(new ClipContext(eye, hit, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) return 0;
        return x < 0 ? 1 : 2;
    }

    private boolean onCard(Player buyer, int side) {
        return pick(buyer.getEyePosition(), buyer.getLookAngle(), 0.12) == side;
    }
    void pulse(ServerPlayer buyer, long session, int side, boolean finish) {
        if (buyer != customer || session != opened() || !validBuyer()) return;
        long now = level().getGameTime();
        if (side == 0) {
            holding = 0;
            completed = false;
            return;
        }
        if (completed || now < readyAt || side < 1 || side > 2 || !onCard(buyer, side)) return;
        if (holding != side || now - lastPulse > 12) {
            holding = side;
            started = now;
        }
        lastPulse = now;
        if (!finish || now - started < HOLD_TICKS) return;
        completed = true;
        holding = 0;
        readyAt = now + 8;
        boolean ok = purchase(buyer, side);
        CompoundTag state = shop().copy();
        state.putLong("Time", now);
        state.putInt("Result", ok ? side : -side);
        entityData.set(SHOP, state);
        buyer.playNotifySound(ok ? SoundEvents.PLAYER_LEVELUP : ModSounds.WARNING.get(),
                SoundSource.PLAYERS, 0.8F, ok ? 1.35F : 1F);
    }

    private static boolean purchase(ServerPlayer player, int side) {
        int cost = side == 1 ? 16 : 20;
        var inv = player.getInventory();
        var coin = ModItems.AZAVIL_COIN.get();
        int total = 0;
        boolean room = inv.getFreeSlot() >= 0;
        var stacks = new java.util.ArrayList<ItemStack>();
        for (ItemStack stack : inv.items) {
            if (!stack.is(coin)) continue;
            stacks.add(stack);
            total += stack.getCount();
            if (stack.getCount() <= cost) room = true;
        }
        stacks.sort(java.util.Comparator.comparingInt(ItemStack::getCount));
        ItemStack off = player.getOffhandItem();
        if (off.is(coin)) {
            stacks.add(off);
            total += off.getCount();
        }
        if (!room || total < cost) return false;
        for (ItemStack stack : stacks) {
            int take = Math.min(cost, stack.getCount());
            stack.shrink(take);
            cost -= take;
            if (cost == 0) break;
        }
        inv.setItem(inv.getFreeSlot(), new ItemStack(side == 1
                ? ModItems.NEPHRIYING_GLASS.get() : ModItems.AZAVIL_BOND.get()));
        inv.setChanged();
        player.containerMenu.broadcastChanges();
        return true;
    }
}
