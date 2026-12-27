package com.benji.oasiso.common.queen;

import com.benji.oasiso.common.entity.ScarabQueenEntity;
import com.benji.oasiso.common.entity.RalseiaEntity;
import net.minecraft.world.entity.monster.Monster;
import com.benji.oasiso.ModSounds;
import net.minecraft.sounds.SoundSource;
import com.benji.oasiso.common.soulcast.SoulCast;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.IdentityHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = "oasiso")
public final class QueenDuel {
    public enum Phase {FLIGHT, WALK, MASH, SUCCESS, FAILURE, END}

    public static final int PRESSES = 20, WINDOW = 100, CAMERA_IN = 8, CAMERA_OUT = 7;
    public static final int WIN_TICKS = 26, LOSS_TICKS = 19;
    private static final int LOSS_SOUND_TICK = 10;
    private boolean lossSoundPlayed;
    private static final double THROW_SPEED = 1.70;
    private static final Map<ServerPlayer, QueenDuel> PLAYERS = new IdentityHashMap<>();
    private static int serial;
    public static final int RALSEIA_PRESSES = 15, RALSEIA_WIN = 18, RALSEIA_LOSS = 17;
    public static final int RALSEIA_WIN_HIT = 3, RALSEIA_LOSS_HIT = 8;
    private final Monster queen;
    private final boolean ralseia;
    private boolean resolved;
    private ServerPlayer target;
    private int token, presses;
    private float yaw;
    private Phase phase = Phase.END;
    private long since;
    private Vec3 anchor;
    private boolean airborne;

    public QueenDuel(Monster queen) {
        this.queen = queen;
        this.ralseia = queen instanceof RalseiaEntity;
    }

    private int required() {
        return ralseia ? RALSEIA_PRESSES : PRESSES;
    }

    private int duration(boolean win) {
        if (ralseia) return win ? RALSEIA_WIN : RALSEIA_LOSS;
        return win ? WIN_TICKS : LOSS_TICKS;
    }

    public static boolean held(ServerPlayer p) {
        return PLAYERS.containsKey(p);
    }

    public boolean active() {
        return target != null;
    }

    public boolean recovering() {
        return (phase == Phase.SUCCESS && age() >= duration(true)) || (phase == Phase.FAILURE && age() >= duration(false));
    }

    public ServerPlayer player() {
        return target;
    }

    public double stopDistance() {
        return Math.max(ralseia ? 1.90 : 3.75, queen.getBbWidth() * .5 + .45);
    }

    private int age() {
        return (int) (queen.level().getGameTime() - since);
    }

    public boolean launch(ServerPlayer p) {
        if (held(p) || QueenSand.held(p) || SoulCast.busyForQueen(p) || p.isPassenger() || p.isSleeping() || p.isFallFlying() || p.isCreative() || p.isSpectator())
            return false;
        Vec3 dir = p.position().subtract(queen.position()).multiply(1, 0, 1).normalize();
        if (dir.lengthSqr() < .01) dir = Vec3.directionFromRotation(0, queen.getYRot());
        yaw = (float) Math.toDegrees(Math.atan2(dir.x, -dir.z));
        target = p;
        token = ++serial;
        presses = 0;
        resolved = false;
        lossSoundPlayed = false;
        airborne = !p.onGround();
        PLAYERS.put(p, this);
        p.stopUsingItem();
        p.setSprinting(false);
        p.fallDistance = 0;
        double speed = airborne ? 1.10 : THROW_SPEED;
        if (ralseia) speed = airborne ? 1.12 : 1.71;
        p.setDeltaMovement(dir.x * speed, ralseia ? .67 : .39, dir.z * speed);
        p.hurtMarked = true;
        change(Phase.FLIGHT);
        return true;
    }

    private DuelNetwork.Scene scene() {
        return new DuelNetwork.Scene(target.getId(), queen.getId(), token, phase, age(), yaw);
    }

    private void change(Phase next) {
        phase = next;
        since = queen.level().getGameTime();
        if (target != null && !target.hasDisconnected()) DuelNetwork.send(target, scene());
    }

    private boolean valid() {
        return target != null && !target.hasDisconnected() && target.isAlive() && !target.isSpectator() && !target.isCreative() && !target.isPassenger() && !target.isSleeping() && queen.isAlive() && queen.level() == target.level() && queen.distanceToSqr(target) < 32 * 32;
    }

    static void press(ServerPlayer p, int token) {
        QueenDuel d = PLAYERS.get(p);
        if (d == null || token != d.token || d.phase != Phase.MASH || !d.valid()) return;
        int elapsed = d.age() - CAMERA_IN;
        if (elapsed < 0 || elapsed >= WINDOW || d.presses >= d.required()) return;
        boolean finalTap = ++d.presses == d.required();
        var sound = d.queen.getRandom().nextBoolean() ? ModSounds.SCARABQ_QTE1 : ModSounds.SCARABQ_QTE2;
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), sound.get(),
                SoundSource.HOSTILE, finalTap ? 1.6F : .65F, finalTap ? 1.32F : 1F);
    }

    public Phase advance() {
        if (!valid()) {
            close();
            return Phase.END;
        }
        int t = age();
        switch (phase) {
            case FLIGHT -> {
                if (!target.onGround()) airborne = true;
                if (t >= 4 && target.onGround() && (airborne || t >= 15)) {
                    anchor = target.position();
                    target.setDeltaMovement(Vec3.ZERO);
                    target.hurtMarked = true;
                    change(Phase.WALK);
                } else if (t > 55 || target.isInWater()) close();
            }
            case WALK -> {
                Vec3 delta = target.position().subtract(queen.position());
                if (delta.horizontalDistance() <= stopDistance() + .14 && Math.abs(delta.y) < 1.6 && queen.hasLineOfSight(target))
                    change(Phase.MASH);
                else if (t >= 60) close();
            }
            case MASH -> {
                if (presses >= required()) change(Phase.SUCCESS);
                else if (t >= CAMERA_IN + WINDOW) change(Phase.FAILURE);
            }
            case SUCCESS, FAILURE -> {
                boolean win = phase == Phase.SUCCESS;
                if (ralseia) {
                    if (!resolved && t >= (win ? RALSEIA_WIN_HIT : RALSEIA_LOSS_HIT)) {
                        resolved = true;
                        if (win) {
                            queen.invulnerableTime = 0;
                            queen.hurt(queen.damageSources().playerAttack(target), 20F);
                        } else {
                            target.invulnerableTime = 0;
                            target.hurt(target.damageSources().mobAttack(queen), 20F);
                        }
                    }
                    if (t >= duration(win) + CAMERA_OUT) close();
                    return phase;
                }
                if (!win && !lossSoundPlayed && t >= LOSS_SOUND_TICK) {
                    lossSoundPlayed = true;
                    queen.playSound(ModSounds.SCARABQ_DAMAGE2.get(), 1.5F, 1F);
                }
                if (t >= (win ? WIN_TICKS : LOSS_TICKS) + CAMERA_OUT) {
                    var p = target;
                    close();
                    if (win) {
                        queen.invulnerableTime = 0;
                        queen.hurt(queen.damageSources().playerAttack(p), 20F);
                    } else {
                        p.invulnerableTime = 0;
                        p.hurt(p.damageSources().mobAttack(queen), 30F);
                    }
                }
            }
            case END -> {
            }
        }
        return phase;
    }

    public void close() {
        if (target == null) return;
        PLAYERS.remove(target);
        change(Phase.END);
        target = null;
        anchor = null;
    }

    @SubscribeEvent
    public static void lock(TickEvent.PlayerTickEvent e) {
        if (!(e.player instanceof ServerPlayer p)) return;
        QueenDuel d = PLAYERS.get(p);
        if (d == null) return;
        if (!d.valid() || d.queen.isNoAi() || d.age() > 160) {
            d.close();
            return;
        }
        p.fallDistance = 0;
        if (d.phase == Phase.FLIGHT) return;
        double error = p.position().distanceToSqr(d.anchor);
        if (error > 9 || !p.level().noCollision(p, p.getBoundingBox().move(d.anchor.subtract(p.position())).deflate(.001))) {
            d.close();
            return;
        }
        p.setDeltaMovement(Vec3.ZERO);
        if (e.phase == TickEvent.Phase.END && error > .003)
            p.connection.teleport(d.anchor.x, d.anchor.y, d.anchor.z, p.getYRot(), p.getXRot());
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && held(p)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer viewer && e.getTarget() instanceof ServerPlayer p) {
            QueenDuel d = PLAYERS.get(p);
            if (d != null) DuelNetwork.track(viewer, d.scene());
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent e) {
        if (e.getLevel().isClientSide()) return;
        if (e.getEntity() instanceof ServerPlayer p) {
            QueenDuel d = PLAYERS.get(p);
            if (d != null) d.close();
        } else if (e.getEntity() instanceof ScarabQueenEntity || e.getEntity() instanceof RalseiaEntity) {
            for (QueenDuel d : PLAYERS.values().toArray(QueenDuel[]::new))
                if (d.queen == e.getEntity()) d.close();
        }
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent e) {
        PLAYERS.clear();
    }
}
