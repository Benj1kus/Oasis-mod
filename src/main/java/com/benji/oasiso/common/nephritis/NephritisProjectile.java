package com.benji.oasiso.common.nephritis;

import com.benji.oasiso.common.entity.AzavilEntity;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayDeque;
import java.util.Deque;

public final class NephritisProjectile extends Projectile {
    static final int LIFETIME = 100;
    static final float DAMAGE = 6.0F;
    private static final EntityDataAccessor<CompoundTag> IMPACT = SynchedEntityData.defineId(NephritisProjectile.class, EntityDataSerializers.COMPOUND_TAG);
    final Deque<Vec3> history = new ArrayDeque<>();
    private int flightTicks;
    private ItemStack carriedSpear = ItemStack.EMPTY;
    private Direction blockFace;
    private boolean azavilThrow;

    public NephritisProjectile(EntityType<? extends NephritisProjectile> type, Level level) {
        super(type, level);
    }

    public void launchFromAzavil(AzavilEntity hunter, LivingEntity target) {
        azavilThrow = true;
        setOwner(hunter);
        setPos(hunter.getX(), hunter.getEyeY() - 0.10, hunter.getZ());
        Vec3 aim = target.getBoundingBox().getCenter().subtract(position());
        float speed = 2.5F;
        double ticks = aim.length() / speed;
        double lift = 0.025 * ticks * Math.max(0.0, ticks - 1.0);
        shoot(aim.x, aim.y + lift, aim.z, speed, 0.0F);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && (!azavilThrow || AzavilEntity.isPrey(entity)
                && (getOwner() == null || !getOwner().isAlliedTo(entity)));
    }

    void setCarriedSpear(ItemStack stack) {
        carriedSpear = stack.copyWithCount(1);
    }

    private void dropCarriedSpear(Vec3 point) {
        if (carriedSpear.isEmpty() || level().isClientSide) return;
        // The projectile sits on the surface. Keep the item outside the block, even under ceilings.
        if (blockFace != null) {
            point = point.add(Vec3.atLowerCornerOf(blockFace.getNormal()).scale(0.23)).add(0, -0.125, 0);
        }
        ItemEntity drop = new ItemEntity(level(), point.x, point.y, point.z, carriedSpear.copy());
        drop.setDefaultPickUpDelay();
        drop.setDeltaMovement(0, 0.06, 0);
        if (level().addFreshEntity(drop)) carriedSpear = ItemStack.EMPTY;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(IMPACT, new CompoundTag());
    }

    CompoundTag impact() {
        return entityData.get(IMPACT);
    }

    LivingEntity attachedTo() {
        CompoundTag data = impact();
        if (!data.hasUUID("Target")) return null;
        Entity target = level().getEntity(data.getInt("Id"));
        if (target == null || !target.getUUID().equals(data.getUUID("Target"))) {
            if (!(level() instanceof ServerLevel server)) return null;
            target = server.getEntity(data.getUUID("Target"));
            if (target != null) {
                CompoundTag updated = data.copy();
                updated.putInt("Id", target.getId());
                entityData.set(IMPACT, updated);
            }
        }
        return target instanceof LivingEntity living ? living : null;
    }

    static Vec3 readVector(CompoundTag tag, String key) {
        return new Vec3(tag.getDouble(key + "X"), tag.getDouble(key + "Y"), tag.getDouble(key + "Z"));
    }

    private static void writeVector(CompoundTag tag, String key, Vec3 v) {
        tag.putDouble(key + "X", v.x);
        tag.putDouble(key + "Y", v.y);
        tag.putDouble(key + "Z", v.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (!impact().isEmpty()) {
            if (!history.isEmpty()) history.removeLast();
            LivingEntity target = attachedTo();
            if (target != null) {
                Vec3 offset = readVector(impact(), "Offset").yRot(-target.yBodyRot * ((float) Math.PI / 180));
                setPos(target.position().add(offset));
            }
            if (!level().isClientSide) {
                long now = level().getGameTime();
                // The stars can outlive the spear. Release the item as soon as the fade ends.
                if (now >= impact().getLong("Time") + LIFETIME) dropCarriedSpear(position());
                if (now >= impact().getLong("End") && carriedSpear.isEmpty()) discard();
            }
            return;
        }

        if (level().isClientSide) {
            history.addFirst(position());
            if (history.size() > 5) history.removeLast();
        } else {
            if (++flightTicks > 200) {
                dropCarriedSpear(position());
                if (carriedSpear.isEmpty()) discard();
                return;
            }
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS && !ForgeEventFactory.onProjectileImpact(this, hit)) {
                onHit(hit);
                return;
            }
        }
        Vec3 motion = getDeltaMovement();
        setPos(position().add(motion));
        setDeltaMovement(motion.scale(isInWater() ? 0.8 : 0.99).add(0, -0.05, 0));
        checkInsideBlocks();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity victim = hit.getEntity();
        boolean protectedPlayer = getOwner() instanceof Player owner && victim instanceof Player player && !owner.canHarmPlayer(player);
        if (protectedPlayer || !victim.hurt(damageSources().trident(this, getOwner()), DAMAGE) || !(victim instanceof LivingEntity living)) {
            setPos(hit.getLocation());
            dropCarriedSpear(position());
            if (carriedSpear.isEmpty()) discard();
            else stick(position(), null, 0);
            return;
        }
        long stunEnd = 0;
        if (living instanceof Mob mob) {
            stunEnd = NephritisStun.apply(mob);
            if (stunEnd > 0) {
                for (NephritisProjectile old : level().getEntitiesOfClass(NephritisProjectile.class, mob.getBoundingBox().inflate(2))) {
                    if (old != this && old.attachedTo() == mob && old.impact().getLong("Stun") > 0) {
                        CompoundTag previous = old.impact().copy();
                        previous.putLong("Stun", 0);
                        old.entityData.set(IMPACT, previous);
                    }
                }
            }
        }
        AABB box = living.getBoundingBox();
        Vec3 start = position();
        Vec3 dir = getDeltaMovement().normalize();
        Vec3 point = box.clip(start, start.add(getDeltaMovement()).add(dir)).orElseGet(() -> {
            Vec3 near = start.add(dir.scale(box.getCenter().subtract(start).dot(dir)));
            return new Vec3(Mth.clamp(near.x, box.minX, box.maxX), Mth.clamp(near.y, box.minY, box.maxY), Mth.clamp(near.z, box.minZ, box.maxZ));
        });
        stick(point, living, stunEnd);
        playSound(SoundEvents.TRIDENT_HIT, 0.9F, 1.1F);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        blockFace = hit.getDirection();
        stick(hit.getLocation(), null, 0);
        playSound(SoundEvents.TRIDENT_HIT_GROUND, 0.8F, 1.2F);
    }

    private void stick(Vec3 point, LivingEntity target, long stunEnd) {
        long now = level().getGameTime();
        CompoundTag data = new CompoundTag();
        data.putLong("Time", now);
        data.putLong("Stun", stunEnd);
        data.putLong("End", Math.max(now + LIFETIME, stunEnd));
        Vec3 direction = getDeltaMovement().normalize();
        if (target != null) {
            float yaw = target.yBodyRot * ((float) Math.PI / 180);
            data.putUUID("Target", target.getUUID());
            data.putInt("Id", target.getId());
            writeVector(data, "Offset", point.subtract(target.position()).yRot(yaw));
            direction = direction.yRot(yaw);
        }
        writeVector(data, "Dir", direction);
        writeVector(data, "Point", point);
        setPos(point);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(IMPACT, data);
        hasImpulse = true;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Impact", impact().copy());
        tag.putInt("Flight", flightTicks);
        tag.putBoolean("AzavilThrow", azavilThrow);
        if (!carriedSpear.isEmpty()) tag.put("CarriedSpear", carriedSpear.save(new CompoundTag()));
        if (blockFace != null) tag.putInt("BlockFace", blockFace.get3DDataValue());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(IMPACT, tag.getCompound("Impact"));
        flightTicks = tag.getInt("Flight");
        azavilThrow = tag.getBoolean("AzavilThrow");
        carriedSpear = tag.contains("CarriedSpear") ? ItemStack.of(tag.getCompound("CarriedSpear")) : ItemStack.EMPTY;
        blockFace = tag.contains("BlockFace") ? Direction.from3DDataValue(tag.getInt("BlockFace")) : null;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
