package com.benji.oasiso.client.ketel;

import com.benji.oasiso.common.entity.RalseiaEntity;
import com.benji.oasiso.common.entity.RalseiaVolley.Cue;
import net.minecraftforge.event.TickEvent;
import com.benji.oasiso.client.renderer.NephritisTrailPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.event.GeoRenderEvent;
import software.bernie.geckolib.util.RenderUtils;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.*;

@Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT)
public final class RalseiaFx {
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    private static final int JADE = 0x00EBA0;
    private static final String[] PORTS = {"hole_right1", "hole_right2", "hole_right3", "hole_right4", "hole_left1", "hole_left2", "hole_left3", "hole_left4", "flame", "flame2"};

    private static final class Rig {
        final Vec3[] pivots = new Vec3[10];
        double seen;
    }

    private record Shot(Cue cue, long start) {
    }

    private record Scar(Vec3 pos, Vec3 normal, long start, int seed) {
    }

    private record Wake(Vec3 from, Vec3 to, Vec3 side, long start) {
    }

    private static final Map<RalseiaEntity, Rig> rigs = new WeakHashMap<>();
    private static final Map<Integer, Shot> shots = new HashMap<>();
    private static final List<Scar> scars = new ArrayList<>();
    private static final List<Wake> wakes = new ArrayList<>();

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) {
        if (!e.getLevel().isClientSide()) return;
        rigs.clear();
        shots.clear();
        scars.clear();
        wakes.clear();
    }

    public static void receive(Cue c) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        long tick = level.getGameTime();
        if (c.barrel() >= 0) {
            shots.put(c.id(), new Shot(c, tick));
            return;
        }
        shots.remove(c.id());
        if (c.barrel() != -1) return;
        Vec3 point = c.point().add(c.vector().scale(.009));
        scars.add(new Scar(point, c.vector(), tick, c.id()));
        for (int i = 0; i < 5; i++) {
            double a = i * 2.4 + random(c.id()) * 6;
            Vec3 d = new Vec3(Math.sin(a), 0, Math.cos(a));
            PairFx.puff(point, point.add(d.scale(.3)), new Vec3(d.z, 0, -d.x), d.scale(-1), tick, c.id() + 173 * i, i);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return;
        long now = mc.level.getGameTime();
        shots.values().removeIf(s -> now - s.start >= 34);
        scars.removeIf(s -> now - s.start >= 38);
        wakes.removeIf(w -> now - w.start >= 9);
        rigs.keySet().removeIf(r -> r.isRemoved());
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof RalseiaEntity r) || r.isInvisible() || !(r.dashing() || r.braking())) continue;
            Vec3 old = new Vec3(r.xo, r.yo, r.zo);
            Vec3 delta = r.position().subtract(old).multiply(1, 0, 1);
            if (delta.lengthSqr() < .0001 || delta.lengthSqr() > 36) continue;
            Vec3 d = delta.normalize(), side = new Vec3(d.z, 0, -d.x);
            if (r.dashing()) wakes.add(new Wake(old, r.position(), side, now));
            else for (int i = 0; i < 2; i++) {
                Vec3 offset = side.scale(i == 0 ? -.37 : .37);
                PairFx.puff(old.add(offset), r.position().add(offset), side, d, now, r.getId() * 91 + r.tickCount * 37 + i, r.tickCount + i);
            }
        }
    }

    private static void chain(PoseStack p, GeoBone b) {
        if (b.getParent() != null) chain(p, b.getParent());
        RenderUtils.prepMatrixForBone(p, b);
    }

    @SubscribeEvent
    public static void capture(GeoRenderEvent.Entity.Post e) {
        if (!(e.getEntity() instanceof RalseiaEntity r) || !r.isAlive() || r.isInvisible()) return;
        float t = e.getPartialTick();
        Rig rig = rigs.computeIfAbsent(r, ignored -> new Rig());
        rig.seen = r.level().getGameTime() + (double) t;
        PoseStack pose = new PoseStack();
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(t, r.yBodyRotO, r.yBodyRot)));
        pose.translate(0, .01, 0);
        for (int i = r.dashing() ? 8 : 0; i < (r.dashing() ? 10 : 8); i++) {
            GeoBone bone = e.getModel().getBone(PORTS[i]).orElse(null);
            if (bone == null) continue;
            pose.pushPose();
            chain(pose, bone);
            RenderUtils.translateToPivotPoint(pose, bone);
            Vector3f v = pose.last().pose().getTranslation(new Vector3f());
            pose.popPose();
            if (v.isFinite()) rig.pivots[i] = r.getPosition(t).add(v.x, v.y, v.z);
        }
    }

    private static float random(int n) {
        n = (n ^ (n >>> 16)) * 0x7feb352d;
        n = (n ^ (n >>> 15)) * 0x846ca68b;
        return ((n ^ (n >>> 16)) & 65535) / 65536F;
    }

    private static float dither(int x, int y) {
        return (BAYER[(x & 3) + 4 * (y & 3)] + .5F) / 16F;
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || (shots.isEmpty() && scars.isEmpty() && wakes.isEmpty() && rigs.keySet().stream().noneMatch(RalseiaEntity::dashing)))
            return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 camera = e.getCamera().getPosition();
        var rotation = e.getCamera().rotation();
        var xAxis = rotation.transform(new org.joml.Vector3f(1, 0, 0));
        var yAxis = rotation.transform(new org.joml.Vector3f(0, 1, 0));
        Vec3 right = new Vec3(xAxis.x, xAxis.y, xAxis.z), up = new Vec3(yAxis.x, yAxis.y, yAxis.z);
        float partial = e.getPartialTick();
        NephritisTrailPass.submit(e.getPoseStack(), mc.renderBuffers().bufferSource(), (pose, buffers) -> draw(pose.last().pose(), camera, right, up, partial));
    }

    private static void draw(Matrix4f mat, Vec3 camera, Vec3 right, Vec3 up, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var previous = RenderSystem.getShader();
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST), blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE), write = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        float[] tint = RenderSystem.getShaderColor().clone();
        try {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            double now = mc.level.getGameTime() + (double) partial;
            for (Shot shot : shots.values()) {
                Cue c = shot.cue;
                double age = Math.max(0, now - shot.start);
                Vec3 muzzle = c.point();
                if (age < 2 && mc.level.getEntity(c.boss()) instanceof RalseiaEntity actor) {
                    Rig rig = rigs.get(actor);
                    int port = c.barrel() < 4 ? c.barrel() : c.barrel() - 4;
                    if (rig != null && now - rig.seen < 2 && rig.pivots[port] != null) muzzle = rig.pivots[port];
                }
                Vec3 p = muzzle.lerp(c.point(), smooth(age / 2)).add(c.vector().scale(age));
                Vec3 dir = c.vector().normalize();
                if (age < 2) flare(b, mat, muzzle.subtract(camera), right, up, age);
                streak(b, mat, p.subtract(camera), dir, right, up, now, false);
            }
            for (var entry : rigs.entrySet()) {
                var actor = entry.getKey();
                if (!actor.dashing() || now - entry.getValue().seen > 1) continue;
                Vec3 back = Vec3.directionFromRotation(0, actor.yBodyRot).scale(-1).add(0, -.18, 0).normalize();
                for (int i = 8; i < 10; i++) {
                    Vec3 vent = entry.getValue().pivots[i];
                    if (vent != null) streak(b, mat, vent.subtract(camera), back.scale(-1), right, up, now + i, true);
                }
            }
            for (Wake w : wakes) {
                double fade = 1 - smooth((now - w.start) / 9);
                int steps = (int) Math.ceil(w.from.distanceTo(w.to) / .075);
                for (int i = 0; i < steps; i++) {
                    Vec3 center = w.from.lerp(w.to, i / (double) steps).subtract(camera);
                    for (int j = -2; j <= 2; j++) {
                        double wave = .1 * Math.sin(now * .75 + j + i * .27);
                        Vec3 p = center.add(w.side.scale(j * .29)).add(0, 1.38 + j * .43 + wave, 0);
                        for (int y = -1; y <= 1; y++)
                            dot(b, mat, p.add(0, y * .085, 0), right, up, .062, y == 0 && j == 0 ? 0xBFFFF0 : JADE, fade * (y == 0 ? .85 : .4), i, y + j);
                    }
                }
            }
            for (Scar scar : scars) crack(b, mat, scar, camera, now - scar.start);
            BufferUploader.drawWithShader(b.end());
        } finally {
            RenderSystem.setShaderColor(tint[0], tint[1], tint[2], tint[3]);
            if (cull) RenderSystem.enableCull();
            else RenderSystem.disableCull();
            RenderSystem.depthMask(write);
            if (depth) RenderSystem.enableDepthTest();
            else RenderSystem.disableDepthTest();
            if (blend) RenderSystem.enableBlend();
            else RenderSystem.disableBlend();
            if (previous != null) RenderSystem.setShader(() -> previous);
        }
    }


    private static void dot(BufferBuilder b, Matrix4f m, Vec3 p, Vec3 right, Vec3 up, double size, int rgb, double alpha, int x, int y) {
        if (alpha < .02 || p.lengthSqr() < .1 || dither(x, y) > alpha * 1.5) return;
        tile(b, m, p.x, p.y, p.z, right.scale(size), up.scale(size), rgb, (int) (Math.min(1, alpha) * 225));
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static void flare(BufferBuilder b, Matrix4f mat, Vec3 p, Vec3 right, Vec3 up, double age) {
        double fade = 1 - smooth(age / 2);
        for (int i = -5; i <= 5; i++) {
            double v = fade * (1 - Math.abs(i) / 6.);
            dot(b, mat, p.add(right.scale(.068 * i)), right, up, .042, JADE, v, i, 1);
            dot(b, mat, p.add(up.scale(.052 * i)), right, up, .042, JADE, v, 1, i);
        }
        dot(b, mat, p, right, up, .082, 0xFFFFFF, fade, 0, 0);
    }

    private static void streak(BufferBuilder b, Matrix4f mat, Vec3 head, Vec3 dir, Vec3 right, Vec3 up, double now, boolean jet) {
        int count = jet ? 23 : 12;
        double step = jet ? .078 : .053;
        for (int i = count - 1; i >= 0; i--) {
            double t = i / (double) count;
            double w = jet ? 1 - t : Math.min(1, .56 + i * .43) * (1 - t * .88);
            Vec3 center = head.subtract(dir.scale(step * i));
            if (jet)
                center = center.add(right.scale(.08 * t * Math.sin(now * 1.8 - i * .5))).add(0, .12 * t * Math.cos(i * .56 - now), 0);
            for (int j = -3; j <= 3; j++) {
                double edge = Math.abs(j) / 3.;
                double alpha = (1 - t) * (w * 1.65 - edge + .18 * Math.sin(now + i + j));
                double size = jet ? .085 : .044;
                Vec3 p = center.add(up.scale(size * j));
                dot(b, mat, p, right, up, size * .63, JADE, alpha, i, j);
                if (j != 0)
                    dot(b, mat, center.add(right.scale(size * j)), right, up, size * .63, JADE, alpha * .88, j, i);
            }
            if (t < .65)
                dot(b, mat, center, right, up, jet ? .061 : .035, jet ? 0xCFFFF8 : 0xFFFFFF, 1 - t * .55, i, 0);
        }
    }

    private static void crack(BufferBuilder b, Matrix4f mat, Scar scar, Vec3 camera, double age) {
        Vec3 p = scar.pos.subtract(camera);
        Vec3 n = scar.normal;
        Vec3 u = Math.abs(n.y) > .5 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 v = n.cross(u);
        double fade = 1 - smooth((age - 14) / 24.);
        for (int ray = 0; ray < 6; ray++) {
            int seed = scar.seed + ray * 101;
            double angle = ray * Math.PI / 3 + .6 * random(seed);
            int len = 5 + (int) (random(seed + 7) * 8);
            double x = 0, y = 0;
            for (int i = 0; i < len && i < 3 + age * 6; i++) {
                if (i % 3 == 0) angle += (random(seed + i) - .5) * 1.35;
                x += Math.cos(angle);
                y += Math.sin(angle);
                Vec3 at = p.add(u.scale(.041 * Math.round(x))).add(v.scale(.041 * Math.round(y)));
                dot(b, mat, at, u, v, .023, i < 2 ? 0xBEFFF1 : JADE, fade * (1 - .44 * i / len), ray, i);
            }
        }
    }

    private static void tile(BufferBuilder b, Matrix4f m, double x, double y, double z, Vec3 u, Vec3 v, int rgb, int alpha) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, blue = rgb & 255;
        b.vertex(m, (float) (x - u.x - v.x), (float) (y - u.y - v.y), (float) (z - u.z - v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x + u.x - v.x), (float) (y + u.y - v.y), (float) (z + u.z - v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x + u.x + v.x), (float) (y + u.y + v.y), (float) (z + u.z + v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x - u.x + v.x), (float) (y - u.y + v.y), (float) (z - u.z + v.z)).color(r, g, blue, alpha).endVertex();
    }

}
