package com.benji.oasiso.common.soulcast;

import com.benji.oasiso.ModSounds;
import com.benji.oasiso.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = "oasiso")
public final class BondMove {
    public static final int DASH_TICKS = 10, SLIDE_TICKS = 30;
    public static final double DASH_BLOCKS = 5.0, SLIDE_BLOCKS = 6.0;
    private static final Map<Player, Action> ACTIVE = Collections.synchronizedMap(new IdentityHashMap<>());

    public static final class Action {
        public final boolean slide;
        public final float yaw, pitch;
        public final Vec3 direction;
        public final int duration;
        public final long token;
        public int elapsed;

        Action(boolean slide, float yaw, float pitch, long token, int elapsed) {
            this.slide = slide;
            this.yaw = yaw;
            this.pitch = pitch;
            this.direction = Vec3.directionFromRotation(slide ? 0F : pitch, yaw).normalize();
            this.duration = slide ? SLIDE_TICKS : DASH_TICKS;
            this.token = token;
            this.elapsed = elapsed;
        }

        private double distance(double t) {
            if (slide) return SLIDE_BLOCKS * t * (1.75 - .75 * t);
            return DASH_BLOCKS * t * t * (3 - 2 * t);
        }

        public Vec3 velocity(Player p) {
            double step = distance((elapsed + 1.0) / duration) - distance((double) elapsed / duration);
            Vec3 v = direction.scale(step);
            return slide ? new Vec3(v.x, Math.min(0, p.getDeltaMovement().y), v.z) : v;
        }
    }

    private BondMove() {
    }

    public static boolean worn(Player p) {
        return p != null && p.isAlive() && !p.isSpectator() && p.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.AZAVIL_BOND.get());
    }

    public static boolean available(Player p) {
        return worn(p) && !p.isPassenger() && !p.isSleeping() && !p.isFallFlying() && !p.getAbilities().flying && !p.isSwimming();
    }

    public static Action current(Player p) {
        return ACTIVE.get(p);
    }

    static void request(ServerPlayer p, boolean slide) {
        if (!available(p) || ACTIVE.containsKey(p) || SoulCast.isCasting(p) || RelaxBath.isActive(p)) return;
        if (slide && (!p.isSprinting() || !p.onGround())) return;
        Action a = new Action(slide, p.getYRot(), p.getXRot(), p.level().getGameTime(), 0);
        begin(p, a);
        BondNetwork.broadcast(p, a, true);
        if (!slide) {
            p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(),
                    ModSounds.LILY_JUMP.get(), SoundSource.PLAYERS, 0.85F, 1.0F);
        }
    }

    public static void receive(Player p, boolean active, boolean slide, float yaw, float pitch, long token, int elapsed) {
        if (!p.level().isClientSide) return;
        Action old = current(p);
        if (!active) {
            if (old != null && old.token == token) finish(p, old);
            return;
        }
        if (old != null && old.token == token) return;
        if (old != null) finish(p, old);
        if (!worn(p)) return;
        Action a = new Action(slide, yaw, pitch, token, elapsed);
        if (elapsed >= 0 && elapsed < a.duration) begin(p, a);
    }

    private static void begin(Player p, Action a) {
        ACTIVE.put(p, a);
        if (a.slide) p.refreshDimensions();
    }

    @SuppressWarnings("removal")
    @SubscribeEvent
    public static void size(EntityEvent.Size e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Action a = current(p);
        if (a == null || !a.slide) return;
        e.setNewSize(EntityDimensions.scalable(e.getNewSize().width, 1F));
        e.setNewEyeHeight(.80F);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        Player p = event.player;
        Action a = current(p);
        if (a == null) return;
        boolean stop = !worn(p) || p.isPassenger() || p.isSleeping() || p.isFallFlying() || p.getAbilities().flying || (p instanceof ServerPlayer sp && RelaxBath.isActive(sp));
        if (stop) {
            if (p instanceof ServerPlayer sp) BondNetwork.broadcast(sp, a, false);
            finish(p, a);
        } else if (event.phase == TickEvent.Phase.END && ++a.elapsed >= a.duration) {
            finish(p, a);
        }
    }

    private static void finish(Player p, Action a) {
        ACTIVE.remove(p);
        if (p instanceof ServerPlayer || p.isLocalPlayer()) {
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(0, Math.min(0, v.y), 0);
        }
        if (!a.slide) return;
        if (p.isAlive() && !p.isSleeping() && !p.isPassenger() && p.getForcedPose() == null) {
            Pose pose = p.isShiftKeyDown() ? Pose.CROUCHING : Pose.STANDING;
            if (!fits(p, pose)) pose = fits(p, Pose.CROUCHING) ? Pose.CROUCHING : Pose.SWIMMING;
            p.setPose(pose);
        }
        p.refreshDimensions();
    }

    private static boolean fits(Player p, Pose pose) {
        return p.level().noCollision(p, p.getDimensions(pose).makeBoundingBox(p.position()).deflate(1.0E-6));
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer watcher && e.getTarget() instanceof ServerPlayer p) {
            Action a = current(p);
            if (a != null) BondNetwork.track(watcher, p, a);
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent e) {
        if (e.getEntity() instanceof Player p) {
            Action a = current(p);
            if (a != null) finish(p, a);
        }
    }
}
