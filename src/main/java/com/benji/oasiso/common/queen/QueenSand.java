package com.benji.oasiso.common.queen;

import com.benji.oasiso.common.entity.ScarabQueenEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.IdentityHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = "oasiso")
public final class QueenSand {
    private QueenSand() {
    }

    public static final int PRESSES = 10;
    private static final Map<ServerPlayer, Trap> ACTIVE = new IdentityHashMap<>();
    private static int sequence;

    private static final class Trap {
        final ScarabQueenEntity queen;
        final Vec3 anchor;
        final BlockPos ground;
        final int token = ++sequence;
        int presses;

        Trap(ScarabQueenEntity q, ServerPlayer p) {
            queen = q;
            anchor = p.position();
            ground = p.getOnPos();
        }
    }

    public static boolean held(ServerPlayer player) {
        return ACTIVE.containsKey(player);
    }

    public static boolean catchPlayer(ScarabQueenEntity queen, ServerPlayer p) {
        if (held(p) || !p.isAlive() || p.isCreative() || p.isSpectator() || !p.onGround() || p.isPassenger() || p.isSleeping() || p.isInWater() || p.isFallFlying())
            return false;
        Trap trap = new Trap(queen, p);
        if (p.level().getBlockState(trap.ground).isAir()) return false;
        ACTIVE.put(p, trap);
        freeze(p);
        grit(p, trap, 46);
        QueenNetwork.send(p, trap.token, true);
        return true;
    }

    private static void grit(ServerPlayer p, Trap t, int count) {
        var block = p.level().getBlockState(t.ground);
        if (!block.isAir())
            p.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block), t.anchor.x, t.anchor.y + .12, t.anchor.z, count, .42, .14, .42, .14);
    }

    static void press(ServerPlayer p, int token) {
        Trap t = ACTIVE.get(p);
        if (t == null || t.token != token || !p.isAlive()) return;
        if (++t.presses >= PRESSES) release(p, true);
        else grit(p, t, 5);
    }

    private static void release(ServerPlayer p, boolean jump) {
        Trap t = ACTIVE.remove(p);
        if (t == null) return;
        QueenNetwork.send(p, t.token, false);
        if (!jump) return;
        p.setDeltaMovement(0, .56, 0);
        p.fallDistance = 0;
        p.hurtMarked = true;
        p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + .20, p.getZ(), 28, .35, .12, .35, .06);
    }

    private static void freeze(ServerPlayer p) {
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        p.setSprinting(false);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (!(e.player instanceof ServerPlayer p)) return;
        Trap t = ACTIVE.get(p);
        if (t == null) return;
        double error = p.position().distanceToSqr(t.anchor);
        if (!t.queen.isAlive() || t.queen.level() != p.level() || !p.isAlive() || p.isCreative() || p.isSpectator() || p.isPassenger() || p.isSleeping() || error > 16 || p.level().getBlockState(t.ground).isAir() || t.queen.distanceToSqr(p) > 32 * 32) {
            release(p, false);
            return;
        }
        freeze(p);
        if (e.phase == TickEvent.Phase.END) {
            if (error > .0025) p.connection.teleport(t.anchor.x, t.anchor.y, t.anchor.z, p.getYRot(), p.getXRot());
            if (p.tickCount % 5 == 0) grit(p, t, 5);
        }
    }

    @SubscribeEvent
    public static void damage(LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && held(p) && !e.getSource().is(DamageTypes.FELL_OUT_OF_WORLD) && !e.getSource().is(DamageTypes.GENERIC_KILL))
            e.setCanceled(true);
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer watcher && e.getTarget() instanceof ServerPlayer p) {
            Trap t = ACTIVE.get(p);
            if (t != null) QueenNetwork.track(watcher, p, t.token);
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) ACTIVE.remove(p);
        if (e.getEntity() instanceof ScarabQueenEntity q && !q.level().isClientSide)
            for (ServerPlayer player : ACTIVE.keySet().toArray(ServerPlayer[]::new))
                if (ACTIVE.get(player).queen == q) release(player, false);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) ACTIVE.remove(p);
    }
}
