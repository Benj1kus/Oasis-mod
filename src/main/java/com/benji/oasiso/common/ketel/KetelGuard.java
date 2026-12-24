package com.benji.oasiso.common.ketel;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraft.world.entity.projectile.ThrownTrident;
import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.*;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;

import java.util.Set;
import java.util.WeakHashMap;
import java.util.Collections;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KetelGuard {
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onImpact(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof KetelEntity boss && boss.isAlive()) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            reflect(boss, event.getProjectile());
        }
    }

    private static final Set<KetelEntity> bosses = Collections.newSetFromMap(new WeakHashMap<>());

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent e) {
        if (e.getLevel() instanceof ServerLevel && e.getEntity() instanceof KetelEntity boss) bosses.add(boss);
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent e) {
        if (e.getLevel() instanceof ServerLevel && e.getEntity() instanceof KetelEntity boss) bosses.remove(boss);
    }

    @SubscribeEvent
    public static void beforeMovement(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.level instanceof ServerLevel world)) return;
        for (KetelEntity boss : bosses) {
            if (boss.level() != world || !boss.isAlive()) continue;
            for (Entity shot : world.getEntities(boss, boss.getBoundingBox().inflate(5), e -> e instanceof QueenProjEntity || e instanceof OsirisSplitEntity || e instanceof HappyKnifeEntity || (e instanceof SpearAttackEntity spear && !spear.isLanded() && !spear.isArtillery()))) {
                Vec3 start = shot instanceof QueenProjEntity ? shot.getBoundingBox().getCenter() : shot.position();
                Vec3 end = start.add(shot.getDeltaMovement());
                var box = boss.getBoundingBox().inflate(.32 + shot.getBbWidth() * .5);
                if (end.distanceToSqr(box.getCenter()) >= start.distanceToSqr(box.getCenter())) continue;
                Vec3 hit = box.contains(start) ? start : box.clip(start, end).orElse(null);
                if (hit != null && world.clip(new ClipContext(start, hit, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shot)).getType() == HitResult.Type.MISS)
                    reflect(boss, shot);
            }
        }
    }

    public static void reflect(KetelEntity boss, Entity projectile) {
        if (!(boss.level() instanceof ServerLevel level) || !boss.isAlive()) return;
        var tag = projectile.getPersistentData();
        long now = level.getGameTime();
        if (tag.contains("KetelBounce") && tag.getLong("KetelBounce") == now) return;
        tag.putLong("KetelBounce", now);
        boss.parry();
        if (projectile.isRemoved()) return;

        Vec3 incoming = projectile.getDeltaMovement();
        Vec3 center = boss.getBoundingBox().getCenter();
        Vec3 outward = projectile.position().subtract(center);
        Vec3 direction = incoming.lengthSqr() > 1E-8 ? incoming.normalize().scale(-1) : outward.normalize();
        if (direction.lengthSqr() < 1E-8) direction = boss.getLookAngle();
        double speed = Mth.clamp(incoming.length(), .65, 4.0);
        Vec3 start = projectile.position();
        var bounds = boss.getBoundingBox().inflate(.42 + projectile.getBbWidth() * .5);
        for (int i = 0; i < 40 && bounds.contains(start); i++) start = start.add(direction.scale(.18));
        projectile.setPos(start.x, start.y, start.z);
        if (projectile instanceof Projectile shot && !(shot instanceof ThrownTrident) && !(shot instanceof SpearAttackEntity))
            shot.setOwner(boss);
        projectile.setDeltaMovement(direction.scale(speed));

        if (projectile instanceof AbstractHurtingProjectile fireball) {
            double power = Math.sqrt(fireball.xPower * fireball.xPower + fireball.yPower * fireball.yPower + fireball.zPower * fireball.zPower);
            fireball.xPower = direction.x * power;
            fireball.yPower = direction.y * power;
            fireball.zPower = direction.z * power;
        }
        projectile.setYRot((float) (Mth.atan2(direction.x, direction.z) * 180 / Math.PI));
        projectile.setXRot((float) (Mth.atan2(direction.y, direction.horizontalDistance()) * 180 / Math.PI));
        projectile.yRotO = projectile.getYRot();
        projectile.xRotO = projectile.getXRot();
        projectile.hasImpulse = true;
        level.getChunkSource().broadcastAndSend(projectile, new ClientboundTeleportEntityPacket(projectile));
        level.getChunkSource().broadcastAndSend(projectile, new ClientboundSetEntityMotionPacket(projectile));
    }

    private KetelGuard() {
    }
}
