package com.benji.oasiso.common.entity;

import com.benji.oasiso.common.entity.ai.BrotherReward;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;
import java.util.Comparator;

public abstract class BrotherBoss extends PixelDeathMob {
    private static final EntityDataAccessor<Boolean> ANGRY=SynchedEntityData.defineId(BrotherBoss.class,EntityDataSerializers.BOOLEAN);
    private static final UUID BONUS=UUID.fromString("b8913d13-bbc3-4ad6-81d4-5882ad209801");
    private static final int RANGE=40;
    private UUID mate;
    private boolean survivor, counted, payout;

    protected BrotherBoss(EntityType<? extends PathfinderMob> type, Level level) { super(type,level); }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ANGRY,false);
    }
    @Override public boolean flameOutline() { return entityData.get(ANGRY) && isAlive(); }
    protected int cooldownStep() { return flameOutline()?2:1; }
    protected float scaledHit(float amount) { return flameOutline()?amount*1.5F:amount; }

    private void ignite() {
        entityData.set(ANGRY,true);
        var damage=getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage!=null && damage.getModifier(BONUS)==null)
            damage.addTransientModifier(new AttributeModifier(BONUS,"Brother rage",.5,AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    protected BrotherBoss brother() {
        if (mate==null || !(level() instanceof ServerLevel world)) return null;
        return world.getEntity(mate) instanceof BrotherBoss b && b.isAlive() ? b : null;
    }
    protected final boolean needsBrother() {
        link();
        return mate==null && !survivor && !counted;
    }

    protected final boolean addBrother(ServerLevel world, BrotherBoss other) {
        if (mate!=null || survivor || counted || !world.addFreshEntity(other)) return false;
        mate=other.getUUID();
        other.mate=getUUID();
        return true;
    }

    private void link() {
        if (mate!=null || survivor || counted) return;
        BrotherBoss other=level().getEntitiesOfClass(BrotherBoss.class,getBoundingBox().inflate(48),
                b->b.isAlive() && !b.counted && !b.survivor && b.mate==null && b.getType()!=getType()
                        && distanceToSqr(b)<=48*48).stream()
                .min(Comparator.comparingDouble(b->distanceToSqr(b))).orElse(null);
        if (other!=null) {
            mate=other.getUUID();
            other.mate=getUUID();
        }
    }
    @Override public void tick() {
        if (level() instanceof ServerLevel world && isAlive() && (tickCount==1 || tickCount%10==0)) {
            if (mate!=null && !survivor && Pending.get(world).consume(getUUID())) survivor=true;
            link();
        }
        super.tick();
    }

    @Override public void die(DamageSource cause) {
        super.die(cause);
        if (dead && level() instanceof ServerLevel world) recordDeath(world);
    }
    private void recordDeath(ServerLevel world) {
        if (counted) return;
        link();
        counted=true;
        if (mate==null) return;
        if (survivor || Pending.get(world).consume(getUUID())) {
            payout=true;
            return;
        }
        BrotherBoss other=brother();
        if (other==null) {
            Pending.get(world).put(mate);
            return;
        }
        other.survivor=true;
        if (distanceToSqr(other)<=RANGE*RANGE) other.ignite();
    }
    @Override protected void afterDissolve(ServerLevel world) {
        recordDeath(world);
        if (payout) {
            payout=false;
            BrotherReward.finish(world,this);
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (mate!=null) tag.putUUID("BrotherId",mate);
        tag.putBoolean("BrotherSurvivor",survivor);
        tag.putBoolean("BrotherRage",entityData.get(ANGRY));
        tag.putBoolean("BrotherCounted",counted);
        tag.putBoolean("BrotherPayout",payout);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        mate=tag.hasUUID("BrotherId")?tag.getUUID("BrotherId"):null;
        survivor=tag.getBoolean("BrotherSurvivor");
        counted=tag.getBoolean("BrotherCounted");
        payout=tag.getBoolean("BrotherPayout");
        if (tag.getBoolean("BrotherRage")) ignite();
    }

    private static final class Pending extends SavedData {
        private final CompoundTag ids=new CompoundTag();
        static Pending get(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(Pending::read,Pending::new,"oasiso_surviving_brothers");
        }
        static Pending read(CompoundTag tag) {
            Pending result=new Pending();
            result.ids.merge(tag);
            return result;
        }
        @Override public CompoundTag save(CompoundTag tag) { return tag.merge(ids); }
        void put(UUID id) { ids.putBoolean(id.toString(),true); setDirty(); }
        boolean consume(UUID id) {
            if (!ids.contains(id.toString())) return false;
            ids.remove(id.toString());
            setDirty();
            return true;
        }
    }
}
