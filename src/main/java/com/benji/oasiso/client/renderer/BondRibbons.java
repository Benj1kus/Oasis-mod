package com.benji.oasiso.client.renderer;

import com.benji.oasiso.common.item.BondArmorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

import java.util.IdentityHashMap;
import java.util.Map;

import static java.lang.Math.*;

@Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT)
public final class BondRibbons {
    private static final int IDLE_DELAY = 40;
    private static final int WIND_FADE_IN = 14;
    private static final double WIND_LEFT = 1.0;
    private static final double WIND_WAVE = 1.0;
    private static final double MOTION_SWAY = 1.0;
    private static final Map<AbstractClientPlayer, Rig> RIGS = new IdentityHashMap<>();

    private BondRibbons() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof AbstractClientPlayer p)) return;
        if (!p.isAlive() || !(p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof BondArmorItem)) {
            RIGS.remove(p);
            return;
        }
        Rig rig = RIGS.computeIfAbsent(p, key -> new Rig((key.getUUID().hashCode() & 1023) * (2 * PI / 1024)));
        rig.sample(p.getX(), p.getY(), p.getZ(), p.yHeadRot, p.getXRot(), p.onGround(), p.isSprinting(), p.getAbilities().flying, p.isFallFlying());
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof AbstractClientPlayer p) RIGS.remove(p);
    }

    public static void apply(PoseStack pose, GeoBone bone, Entity wearer, float partial) {
        if (!(wearer instanceof AbstractClientPlayer player)) return;
        int index = switch (bone.getName()) {
            case "bond_left" -> 0;
            case "bl1" -> 1;
            case "bl2" -> 2;
            case "bl3" -> 3;
            case "bond_right" -> 4;
            case "br1" -> 5;
            case "br2" -> 6;
            case "br3" -> 7;
            default -> -1;
        };
        if (index < 0) return;
        Rig rig = RIGS.get(player);
        if (rig == null) return;
        Link[] chain = index < 4 ? rig.left : rig.right;
        int i = index & 3;
        Link link = chain[i];
        float f = Mth.clamp(partial, 0F, 1F);
        float yaw = link.yaw.at(f);
        RenderUtils.translateToPivotPoint(pose, bone);
        if (i > 0) {
            Link prev = chain[i - 1];
            pose.mulPose(Axis.ZP.rotation(-prev.roll.at(f)));
            pose.mulPose(Axis.XP.rotation(-prev.pitch.at(f)));
            yaw -= prev.yaw.at(f);
        }
        pose.mulPose(Axis.YP.rotation(yaw));
        pose.mulPose(Axis.XP.rotation(link.pitch.at(f)));
        pose.mulPose(Axis.ZP.rotation(link.roll.at(f)));
        RenderUtils.translateAwayFromPivotPoint(pose, bone);
    }

    private static final class Spring {
        double old, angle, velocity;

        Spring(double rest) {
            old = angle = rest;
        }

        float at(float partial) {
            return (float) (old + partial * (angle - old));
        }

        void advance(double goal, double kick, double stiffness, double drag, double limit) {
            old = angle;
            velocity += kick;
            for (int n = 0; n < 3; n++) {
                velocity += ((goal - angle) * stiffness - drag * velocity) / 3;
                angle += velocity / 3;
            }
            if (abs(angle) > limit) {
                angle = copySign(limit, angle);
                velocity *= -.12;
            }
        }
    }

    private static final class Link {
        final Spring yaw, pitch, roll;

        Link(int i, int side) {
            yaw = new Spring(side * (.13 + .032 * i));
            pitch = new Spring(.56 + .23 * i);
            roll = new Spring(side * .10);
        }
    }

    private static Link[] chain(int side) {
        Link[] links = new Link[4];
        for (int i = 0; i < links.length; i++) links[i] = new Link(i, side);
        return links;
    }

    private static double bound(double v, double limit) {
        return max(-limit, min(limit, v));
    }

    private static final class Rig {
        final Link[] left = chain(-1), right = chain(1);
        double lastX, lastY, lastZ, lastYaw, lastPitch;
        double prevSide, prevUp, prevForward;
        double phase, idle, lift;
        int quiet;
        boolean ready;

        Rig(double phase) {
            this.phase = phase;
        }

        void sample(double x, double y, double z, double yaw, double pitch, boolean ground, boolean sprint, boolean creative, boolean gliding) {
            double dx = x - lastX, dy = y - lastY, dz = z - lastZ;
            double turn = bound(toRadians(Mth.wrapDegrees(yaw - lastYaw)), .72);
            double nod = bound(toRadians(pitch - lastPitch), .58);
            lastX = x;
            lastY = y;
            lastZ = z;
            lastYaw = yaw;
            lastPitch = pitch;
            if (!ready || dx * dx + dy * dy + dz * dz > 36) {
                ready = true;
                quiet = 0;
                prevSide = prevUp = prevForward = 0;
                return;
            }
            double rad = toRadians(yaw);
            double side = bound(-dx * cos(rad) - dz * sin(rad), .70);
            double forward = bound(-dx * sin(rad) + dz * cos(rad), .90);
            double up = bound(dy, .80);
            double speed = hypot(dx, dz);
            boolean air = creative || gliding;
            boolean still = ground && !air && speed < .008 && abs(dy) < .008;
            quiet = still ? min(quiet + 1, IDLE_DELAY + WIND_FADE_IN) : 0;
            if (still) {
                double f = max(0, (quiet - IDLE_DELAY) / (double) WIND_FADE_IN);
                idle = f * f * (3 - 2 * f);
            } else idle *= .56;
            double rush = min(1, speed * (sprint ? 3.65 : 3.0) + (air ? .42 : 0) + .19 * abs(up));
            lift += (rush - lift) * .46;
            phase += .175 + .34 * lift + (air ? .11 : 0);
            double sideKick = bound(.63 * (prevSide - side) + .70 * turn, .45);
            double pitchKick = bound(.53 * (up - prevUp) - .26 * (forward - prevForward) + .65 * nod, .42);
            double gravity = gliding ? .70 : bound(toRadians(pitch), .93);
            animate(left, -1, side, up, forward, sideKick, pitchKick, gravity, gliding);
            animate(right, 1, side, up, forward, sideKick, pitchKick, gravity, gliding);
            prevSide = side;
            prevUp = up;
            prevForward = forward;
        }

        private void animate(Link[] chain, int sign, double sideways, double up, double forward, double sideKick, double pitchKick, double gravity, boolean gliding) {
            for (int i = 0; i < 4; i++) {
                Link a = chain[i];
                double u = i / 3.;
                double wave = phase - i * .85 + sign * .39;
                double flutter = MOTION_SWAY * lift * (.060 + .16 * u);
                double breeze = WIND_WAVE * idle * (.11 + .19 * u);
                double fan = sign * (.13 + .032 * i + .08 * lift);
                double yaw = fan - atan(2.55 * sideways) * (.62 + .32 * u) - WIND_LEFT * idle * (.69 + .50 * u) + flutter * sin(wave * 1.07) + breeze * sin(wave);
                double hang = .56 + .23 * i;
                double flyingPitch = gliding ? .08 : .015 + .12 * u;
                double slope = hang + (flyingPitch - hang) * lift;
                slope += .30 * max(0, -forward);
                slope += (.19 + .13 * u + sign * .19 - slope) * idle;
                double pitch = slope + gravity * (.64 + .27 * u) + atan(up * 2.9) * (.62 + .29 * u) + flutter * (sin(wave * 1.23) + .32 * sin(wave * 2.05)) + breeze * (1.19 * cos(wave) + .31 * sin(phase * 1.63 - i * .87));
                double roll = sign * (.10 + .58 * lift) + .18 * sideways - idle * (.83 + .16 * sin(wave + .6)) + flutter * .95 * cos(wave);
                if (i > 0) {
                    Link parent = chain[i - 1];
                    yaw += .24 * (parent.yaw.angle - yaw);
                    pitch += .24 * (parent.pitch.angle - pitch);
                    roll += .30 * (parent.roll.angle - roll);
                }
                double k = .48 - .23 * u;
                double damping = .88 - .36 * u;
                double response = .37 + .36 * u;
                a.yaw.advance(yaw, sideKick * response, k, damping, 1.41);
                a.pitch.advance(pitch, pitchKick * response, k, damping, i == 0 ? 1.14 : 1.44);
                a.roll.advance(roll, -sideKick * .28, k * .8, damping, .99);
            }
        }
    }
}
