package com.benji.oasiso.client.ketel;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.MaronetteEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import static com.benji.oasiso.common.entity.MaronetteEntity.*;

final class MaronetteChain {
    private static final ResourceLocation LINK = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/misc/chain_segment.png");
    private static final double LENGTH = 5.0 / 16;
    private static final int SAMPLES = 80;

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    static void draw(MaronetteEntity boss, Vec3 root, Vec3 front, Vec3 eye, float partial, PoseStack.Pose pose, MultiBufferSource buffers) {
        if (boss.action() >= AIM && boss.action() <= MISS) {
            tethers(boss, root, front, eye, partial, pose, buffers);
            return;
        }
        double t = boss.age(partial);
        int mode = boss.action();
        double visible = switch (mode) {
            case HOOK -> smooth(t / LATCH);
            case REEL -> 1 - smooth(t / REEL_TIME);
            case WHIP -> smooth(t / 11) * (1 - smooth((t - SLAM - 9) / (WHIP_END - SLAM - 9)));
            default -> 0;
        };
        if (visible <= .001) return;
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(LINK));
        Vec3[] curve = new Vec3[SAMPLES + 1];
        int count = boss.ends();
        for (int i = 0; i < count; i++) {
            double lane = count == 1 ? ((boss.getId() & 1) == 0 ? 1 : -1) : i - (count - 1) * .5;
            Vec3 side = new Vec3(front.z, 0, -front.x).scale(Math.signum(lane));
            shape(curve, root, boss.endpoint(i), front, side, Math.abs(lane), mode, t);
            links(curve, visible, eye, pose, out);
        }
    }

    private static void tethers(MaronetteEntity boss, Vec3 root, Vec3 front, Vec3 eye, float partial, PoseStack.Pose pose, MultiBufferSource buffers) {
        int mode = boss.action();
        double t = boss.age(partial);
        double visible = switch (mode) {
            case AIM -> smooth(t / (AIM_TICKS - 4));
            case MISS, SNAP -> 1 - smooth((t - 3) / (RETURN_TICKS - 3));
            default -> 1;
        };
        if (visible < .001) return;
        Vec3 point = boss.endpoint(0);
        if ((mode == AIM || mode == CAST) && boss.level().getEntity(boss.victimId()) instanceof net.minecraft.world.entity.player.Player p) {
            Vec3 low = p.getPosition(partial).add(0, p.getBbHeight() * .34, 0);
            if (mode == AIM) point = low;
            else if (low.distanceToSqr(boss.endpoint(1)) <= CATCH_RADIUS * CATCH_RADIUS)
                point = point.lerp(low, smooth((t - LOCK_TICKS) / RUSH_TICKS));
        }
        Vec3[] curve = new Vec3[SAMPLES + 1];
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(LINK));
        for (int i = 0; i < 4; i++) {
            double sign = i < 2 ? -1 : 1;
            Vec3 side = new Vec3(front.z, 0, -front.x).scale(sign);
            boolean high = (i & 1) != 0;
            double width = high ? 2.5 : 4.2;
            double spread = high ? 2.7 : .1;
            double wind = mode == AIM ? smooth(t / AIM_TICKS) : 1;
            double swing = mode == AIM ? 0 : mode == CAST ? smooth((t - LOCK_TICKS) / RUSH_TICKS) : 1;
            double clock = (boss.tickCount + partial) * .32 + i * 1.65;
            Vec3 tip = point;
            if (mode == AIM || mode == CAST) {
                Vec3 aim = mode == AIM ? point : boss.endpoint(1);
                Vec3 cocked = root.add(side.scale(width + .55 * Math.sin(clock))).add(front.scale(-3.8 + 5.2 * wind)).add(0, spread + .35 * Math.cos(clock), 0);
                Vec3 ready = cocked.lerp(aim, .19 * wind);
                tip = ready.lerp(point, swing).add(0, .85 * Math.sin(Math.PI * swing), 0);
            } else if (mode == MISS) {
                tip = point.add(side.scale(.8 * smooth(t / 6))).add(0, 2.4 * Math.abs(Math.sin(t * .61)) * Math.exp(-t * .25), 0);
            } else {
                tip = point.add(side.scale(.13)).add(0, high ? .37 : -.13, 0);
                if (mode == SNAP)
                    tip = tip.add(side.scale(1.6 * smooth(t / 5))).add(0, (high ? 2.8 : 1.2) * smooth(t / 6), 0).lerp(root, .32 * smooth(t / 7));
            }
            Vec3 a = root.add(front.scale(-2.35)).add(side.scale(width)).add(0, spread, 0);
            Vec3 b = root.add(side.scale(width * 1.5)).add(0, spread + 1, 0).lerp(root.lerp(tip, .76).add(side.scale(width * .39)).add(0, spread * .48, 0), swing);
            double tremor = mode == BOUND ? .32 + .30 * Math.exp(-t * .19) : .17;
            double phase = mode == BOUND ? clock * 2.7 : clock;
            for (int j = 0; j <= SAMPLES; j++) {
                double u = (double) j / SAMPLES, v = 1 - u;
                double strength = 4 * u * v * tremor;
                curve[j] = root.scale(v * v * v).add(a.scale(3 * v * v * u)).add(b.scale(3 * v * u * u)).add(tip.scale(u * u * u)).add(side.scale(strength * Math.sin(phase - u * 13))).add(0, strength * Math.cos(phase * .86 - u * 16), 0);
            }
            links(curve, visible, eye, pose, out);
        }
    }

    static void shape(Vec3[] curve, Vec3 root, Vec3 anchor, Vec3 front, Vec3 side, double lane, int mode, double t) {
        Vec3 a, b, tip = anchor;
        double length = anchor.distanceTo(root);
        double ripple;
        if (mode == WHIP) {
            double reach = Math.max(6, Math.min(17, length));
            double wind = smooth(t / 13);
            double swing = Math.max(0, Math.min(1, (t - (SLAM - 9)) / 9));
            swing *= swing;
            double arc = Math.sin(Math.PI * swing);
            double after = Math.max(0, t - SLAM);
            double spring = Math.abs(Math.sin(after * .62)) * Math.exp(-after * .22);
            double spread = 1.3 + lane * 1.5;
            Vec3 raised = root.add(front.scale(-reach * (.34 + .29 * wind + .08 * lane))).add(side.scale(spread + 1.4)).add(0, reach * (.04 + .26 * wind + .14 * lane), 0);
            tip = raised.lerp(anchor, swing).add(side.scale(arc * (spread + 1))).add(0, arc * (reach * .5 + 2) + 2.25 * spring, 0);
            a = root.add(front.scale(-1.65 - (1 - swing) * reach * .34)).add(side.scale(spread * (1 + swing))).add(0, .85 + wind + arc * 2, 0);
            Vec3 cocked = root.add(front.scale(-reach * .28)).add(side.scale(spread * 2.1)).add(0, -1.8 + wind * 2.4 + lane, 0);
            Vec3 strike = root.lerp(anchor, .72).add(side.scale(spread)).add(0, 1.05 + 2.8 * Math.exp(-after * .23), 0);
            b = cocked.lerp(strike, smooth((t - 12) / 9)).add(0, arc * 3, 0);
            ripple = .38 * Math.exp(-after * .14);
        } else {
            double time = mode == REEL ? 30 + t : t - LATCH;
            double tension = smooth(time / 6);
            double sway = Math.exp(-Math.max(0, time) * .095);
            a = root.add(front.scale(-1.55)).add(side.scale(2.2 - .48 * tension)).add(0, -.65, 0);
            b = root.lerp(anchor, .62).add(side.scale(.7 + sway * Math.sin(time * .62))).add(0, -Math.min(1.7, length * .09) * (1 - .8 * tension), 0);
            ripple = .07 + .27 * sway;
        }
        int last = curve.length - 1;
        curve[0] = root;
        for (int j = 1; j < last; j++) {
            double u = j / (double) last, v = 1 - u, phase = 10 * u - t * .55 + lane;
            double envelope = 4 * u * v * ripple;
            curve[j] = root.scale(v * v * v).add(a.scale(3 * v * v * u)).add(b.scale(3 * v * u * u)).add(tip.scale(u * u * u)).add(side.scale(envelope * Math.sin(phase))).add(0, envelope * Math.cos(phase), 0);
        }
        curve[last] = tip;
    }

    private static void links(Vec3[] curve, double visible, Vec3 eye, PoseStack.Pose pose, VertexConsumer out) {
        double length = 0;
        for (int j = 1; j < curve.length; j++) length += curve[j].distanceTo(curve[j - 1]);
        double total = length * visible;
        if (total < .04) return;
        int n = Math.max(1, (int) Math.round(total / LENGTH));
        double step = total / n;
        Vec3 p = curve[0].subtract(eye), width = null;
        int j = 1;
        double walked = 0, span = curve[0].distanceTo(curve[1]);
        for (int k = 1; k <= n; k++) {
            double next = step * k;
            while (j + 1 < curve.length && walked + span < next) {
                walked += span;
                j++;
                span = curve[j - 1].distanceTo(curve[j]);
            }
            Vec3 q = curve[j - 1].lerp(curve[j], Math.min(1, (next - walked) / Math.max(1e-8, span))).subtract(eye);
            Vec3 normal = q.subtract(p).cross(p);
            if (normal.lengthSqr() < 1e-8) normal = width == null ? new Vec3(1, 0, 0) : width;
            Vec3 edge = normal.normalize().scale(Math.min(step, LENGTH) * .30);
            if (width == null) width = edge;
            if (width.dot(edge) < 0) edge = edge.scale(-1);
            vertex(out, pose, p.subtract(width), 0, 0);
            vertex(out, pose, p.add(width), 1, 0);
            vertex(out, pose, q.add(edge), 1, 1);
            vertex(out, pose, q.subtract(edge), 0, 1);
            p = q;
            width = edge;
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, float u, float v) {
        out.vertex(pose.pose(), (float) p.x, (float) p.y, (float) p.z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
