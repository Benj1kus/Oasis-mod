package com.benji.oasiso.client.ketel;

import com.benji.oasiso.common.entity.KetelEntity;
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
import net.minecraft.core.particles.ParticleTypes;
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
public final class KetelFx {
    private static final String[] PORTS = {"flame_right", "flame_right2", "flame_right3", "flame_left", "flame_left2", "flame_left3"};
    private static final String[] PIPES = {"smoke", "smoke2", "smoke3", "smoke4"};
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    private static final double LIFE = 5.0, PIXEL = .065;
    private static final Map<KetelEntity, Visual> effects = new HashMap<>();

    private record Edge(double time, Vec3 top, Vec3 middle, Vec3 bottom) {
        Vec3 point(int index) {
            return index <= 10 ? top.lerp(middle, index * .1) : middle.lerp(bottom, (index - 10) * .1);
        }
    }

    private static class Visual {
        final Vec3[] vents = new Vec3[6];
        final Deque<Edge> edges = new ArrayDeque<>();
        double seen = -1;
        long smoke = -1;
        boolean attacking;
    }

    private static void chain(PoseStack pose, GeoBone bone) {
        if (bone.getParent() != null) chain(pose, bone.getParent());
        RenderUtils.prepMatrixForBone(pose, bone);
    }

    private static Vec3 pivot(GeoRenderEvent.Entity.Post event, PoseStack pose, Vec3 origin, String name) {
        GeoBone bone = event.getModel().getBone(name).orElse(null);
        if (bone == null || bone.isHidden()) return null;
        pose.pushPose();
        chain(pose, bone);
        RenderUtils.translateToPivotPoint(pose, bone);
        if (name.startsWith("flame_left") && Math.abs(bone.getPivotX() - 9.9F) < .01F) pose.translate(-28.0 / 16, 0, 0);
        Vector3f p = pose.last().pose().getTranslation(new Vector3f());
        pose.popPose();
        return p.isFinite() ? origin.add(p.x, p.y, p.z) : null;
    }

    @SubscribeEvent
    public static void capture(GeoRenderEvent.Entity.Post e) {
        if (!(e.getEntity() instanceof KetelEntity k) || !k.isAlive() || k.isInvisible()) return;
        Minecraft mc = Minecraft.getInstance();
        float t = e.getPartialTick();
        Vec3 origin = k.getPosition(t);
        if (mc.level != k.level() || origin.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) > 64 * 64)
            return;
        Visual fx = effects.computeIfAbsent(k, key -> new Visual());
        long tick = k.level().getGameTime();
        double now = tick + (double) t;
        if (now == fx.seen) return;
        if (now < fx.seen || now - fx.seen > 2) fx.edges.clear();
        fx.seen = now;
        PoseStack pose = new PoseStack();
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(t, k.yBodyRotO, k.yBodyRot)));
        pose.translate(0, .01, 0);
        for (int i = 0; i < PORTS.length; i++) fx.vents[i] = pivot(e, pose, origin, PORTS[i]);
        if (tick != fx.smoke && !mc.isPaused()) {
            fx.smoke = tick;
            for (int i = 0; i < PIPES.length; i++) {
                int interval = k.boiling() ? 4 : 16;
                if ((tick + k.getId() + i * (interval / 4)) % interval != 0) continue;
                Vec3 p = pivot(e, pose, origin, PIPES[i]);
                if (p != null)
                    k.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x, p.y, p.z, 0, k.boiling() ? .16 : .055, 0);
            }
        }
        while (!fx.edges.isEmpty() && now - fx.edges.getFirst().time > LIFE) fx.edges.removeFirst();
        if (!k.swinging()) {
            fx.attacking = false;
            return;
        }
        if (!fx.attacking) fx.edges.clear();
        fx.attacking = true;
        if (!fx.edges.isEmpty() && now - fx.edges.getLast().time < .16) return;
        Vec3 a = pivot(e, pose, origin, "blade_top"), b = pivot(e, pose, origin, "blade_middle"), c = pivot(e, pose, origin, "blade_bottom");
        if (a != null && b != null && c != null) fx.edges.addLast(new Edge(now, a, b, c));
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) {
        if (e.getLevel().isClientSide()) effects.clear();
    }

    private static float dither(int x, int y) {
        return (BAYER[(x & 3) + 4 * (y & 3)] + .5F) / 16F;
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || effects.isEmpty()) return;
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
            effects.entrySet().removeIf(entry -> entry.getKey().level() != mc.level || !entry.getKey().isAlive() || now - entry.getValue().seen > 1.5 || now < entry.getValue().seen - .1);
            for (var entry : effects.entrySet()) {
                Visual fx = entry.getValue();
                if (entry.getKey().isInvisible()) continue;
                Edge prev = null;
                for (Edge edge : fx.edges) {
                    if (prev != null) strip(b, mat, camera, prev, edge, now);
                    prev = edge;
                }
                for (int i = 0; i < 6; i++) {
                    if (fx.vents[i] != null)
                        fire(b, mat, fx.vents[i].subtract(camera), right, up, now, i + entry.getKey().getId() * 13);
                }
            }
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


    private static void fire(BufferBuilder b, Matrix4f m, Vec3 base, Vec3 right, Vec3 up, double time, int seed) {
        double phase = time * .59 + seed * 2.3;
        int height = 8 + (int) Math.round(1.55 * Math.sin(phase) + Math.sin(phase * .63));
        Vec3 u = right.scale(PIXEL * .505), v = up.scale(PIXEL * .505);
        for (int y = 0; y < height; y++) {
            double h = (double) y / height;
            double curl = h * (1.45 * Math.sin(phase - h * 5) + .65 * Math.sin(phase * 1.4 - h * 9));
            double width = (1 - h) * 2.4 + .72 * Math.sin(h * 4.2) + .34;
            for (int x = -4; x <= 4; x++) {
                double step = dither(x + seed, y);
                double d = Math.abs(x - curl) + (step - .5) * .85;
                if (d > width) continue;
                int color = d < width * .55 && h < .54 ? 0xB3FCFF : d > width - .78 && h < .74 ? 0x0095C2 : 0x16FAB7;
                Vec3 p = base.add(right.scale(x * PIXEL)).add(0, y * PIXEL, 0);
                tile(b, m, p.x, p.y, p.z, u, v, color, (int) (246 - 58 * h));
            }
        }
        for (int i = 0; i < 2; i++) {
            double h = ((time + seed * 7 + i * 8) % 16) / 16;
            double dx = Math.round(Math.sin(phase * .4 + h * 4 + i) * 2) * PIXEL;
            Vec3 puff = base.add(right.scale(dx)).add(0, .23 + h * .39, 0);
            for (int x = -1; x <= 1; x++)
                for (int y = -1; y <= 1; y++) {
                    if (dither(seed + x, y + i) > .9 - h * .57 - (x * x + y * y) * .18) continue;
                    Vec3 p = puff.add(right.scale(x * PIXEL)).add(up.scale(y * PIXEL));
                    tile(b, m, p.x, p.y, p.z, u, v, y > 0 ? 0xBEC6C8 : 0x707983, (int) (100 * (1 - h)));
                }
        }
    }

    private static void strip(BufferBuilder b, Matrix4f m, Vec3 eye, Edge a, Edge z, double now) {
        double length = Math.max(a.middle.distanceTo(z.middle), Math.max(a.top.distanceTo(z.top), a.bottom.distanceTo(z.bottom)));
        if (length > 9 || length < .008 || now - z.time >= LIFE) return;
        double speed = Math.min(1, length / (z.time - a.time) * 2.8);
        int count = Math.min(64, (int) Math.ceil(length / .085));
        Vec3 l = a.top.subtract(eye), r = z.top.subtract(eye);
        for (int y = 0; y < 20; y++) {
            Vec3 l2 = a.point(y + 1).subtract(eye), r2 = z.point(y + 1).subtract(eye);
            double edge = Math.min(y, 19 - y) / 9.0;
            for (int x = 0; x < count; x++) {
                double t = x / (double) count, next = (x + 1) / (double) count;
                double life = 1 - (now - Mth.lerp(t, a.time, z.time)) / LIFE;
                double fade = life * speed * (1 - .44 * edge);
                float threshold = dither(x + (int) (z.time * 4), y);
                if (threshold > fade * 1.6) continue;
                int color = (edge < .12 && life > .73) ? 0xB3FCFF : (threshold < life ? 0x00FFBB : 0x0095C2);
                int alpha = (int) (192 * fade);
                vertex(b, m, l.lerp(r, t), color, alpha);
                vertex(b, m, l.lerp(r, next), color, alpha);
                vertex(b, m, l2.lerp(r2, next), color, alpha);
                vertex(b, m, l2.lerp(r2, t), color, alpha);
            }
            l = l2;
            r = r2;
        }
    }

    private static void vertex(BufferBuilder b, Matrix4f m, Vec3 p, int c, int alpha) {
        b.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(c >> 16 & 255, c >> 8 & 255, c & 255, alpha).endVertex();
    }

    private static void tile(BufferBuilder b, Matrix4f m, double x, double y, double z, Vec3 u, Vec3 v, int rgb, int alpha) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, blue = rgb & 255;
        b.vertex(m, (float) (x - u.x - v.x), (float) (y - u.y - v.y), (float) (z - u.z - v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x + u.x - v.x), (float) (y + u.y - v.y), (float) (z + u.z - v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x + u.x + v.x), (float) (y + u.y + v.y), (float) (z + u.z + v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x - u.x + v.x), (float) (y - u.y + v.y), (float) (z - u.z + v.z)).color(r, g, blue, alpha).endVertex();
    }

}
