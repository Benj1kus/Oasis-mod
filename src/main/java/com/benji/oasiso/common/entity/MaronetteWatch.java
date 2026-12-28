package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.queen.DuelNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = Oasiso.MODID)
public final class MaronetteWatch {
    public static final int HINT = -2, COMPLETE = -1, CLEAR = 0;
    public static final double RANGE = 48;
    private static final int REQUIRED = 100, PENALTY = 40, GRACE = 100;
    private static final Map<ServerPlayer, Focus> watching = new WeakHashMap<>();

    private static final class Focus {
        final int id;
        final UUID uuid;
        int ticks, frame;
        long resetAt;

        Focus(MaronetteEntity boss) {
            id = boss.getId();
            uuid = boss.getUUID();
        }

        void update(ServerPlayer player) {
            int next = (ticks + 19) / 20;
            if (frame != next) {
                frame = next;
                DuelNetwork.watch(player, frame);
            }
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) watching.remove(p);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Focus f = watching.get(p);
        boolean active = p.isAlive() && !p.isSpectator() && p.isUsingItem() && p.getUseItem().is(Items.SPYGLASS);
        if (!active && f == null) return;
        long now = p.level().getGameTime();
        if (f != null && (!p.isAlive() || p.isSpectator() || (f.resetAt != 0 && now >= f.resetAt)
                || !(p.level().getEntity(f.id) instanceof MaronetteEntity old)
                || !old.getUUID().equals(f.uuid) || !old.canObserve())) {
            watching.remove(p);
            DuelNetwork.watch(p, CLEAR);
            f = null;
        }

        MaronetteEntity target = active ? aim(p) : null;
        if (target == null) {
            if (f != null && f.resetAt == 0) {
                f.resetAt = now + GRACE;
                f.ticks = Math.max(0, f.ticks - PENALTY);
                f.update(p);
                if (f.ticks == 0) watching.remove(p);
            }
            return;
        }
        if (f == null || f.id != target.getId()) {
            f = new Focus(target);
            watching.put(p, f);
        }
        f.resetAt = 0;
        if (++f.ticks >= REQUIRED) {
            watching.remove(p);
            target.expose();
            DuelNetwork.watch(p, COMPLETE);
        } else f.update(p);
    }

    private static MaronetteEntity aim(ServerPlayer p) {
        Vec3 from = p.getEyePosition(), end = from.add(p.getLookAngle().scale(RANGE));
        Vec3 to = p.level().clip(new ClipContext(from, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, p)).getLocation();
        Entity first = null;
        double nearest = from.distanceToSqr(to);
        for (Entity e : p.level().getEntities(p, new AABB(from, to).inflate(1),
                e -> e.isPickable() && !e.isSpectator() && !e.isPassengerOfSameVehicle(p))) {
            AABB box = e.getBoundingBox().inflate(e.getPickRadius());
            Vec3 hit = box.contains(from) ? from : box.clip(from, to).orElse(null);
            if (hit == null) continue;
            double distance = from.distanceToSqr(hit);
            if (distance <= nearest) {
                nearest = distance;
                first = e;
            }
        }
        return first instanceof MaronetteEntity boss && boss.canObserve() && !boss.isInvisibleTo(p) ? boss : null;
    }
}
