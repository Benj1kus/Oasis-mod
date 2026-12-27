package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = Oasiso.MODID)
public final class RalseiaLanding {
    private record Slam(ServerLevel level, Vec3 from, int start) {}
    private static final WeakHashMap<ServerPlayer, Slam> pending = new WeakHashMap<>();

    static void watch(ServerPlayer p) {
        pending.put(p, new Slam(p.serverLevel(), p.position(), p.tickCount));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Slam s = pending.get(p);
        if (s == null) return;
        if (p.level() != s.level || p.tickCount - s.start > 35 || p.isSpectator()
                || p.isInWater() || p.isPassenger() || p.distanceToSqr(s.from) > 32 * 32) {
            pending.remove(p);
        } else if (p.onGround() && p.tickCount > s.start) {
            pending.remove(p);
            if (p.getY() < s.from.y - .5) RalseiaVolley.crater(s.level, p.position(), p.getId());
        } else if (!p.isAlive()) pending.remove(p);
    }
}
