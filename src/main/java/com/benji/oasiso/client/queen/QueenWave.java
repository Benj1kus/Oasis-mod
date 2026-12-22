package com.benji.oasiso.client.queen;

import com.benji.oasiso.common.entity.ScarabQueenEntity;
import com.benji.oasiso.client.renderer.NephritisTrailPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT)
public final class QueenWave {
    private static final int LIFE = 18, PLUMES = 48;
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    private record Wave(Vec3 center, long born, int seed) {
    }

    private static final List<Wave> WAVES = new ArrayList<>();

    public static void spawn(ScarabQueenEntity queen) {
        WAVES.add(new Wave(queen.position(), queen.level().getGameTime(), queen.getId() * 439 + queen.tickCount));
    }

    static void clear() {
        WAVES.clear();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || WAVES.isEmpty()) return;
        var world = Minecraft.getInstance().level;
        if (world == null) clear();
        else WAVES.removeIf(w -> world.getGameTime() - w.born >= LIFE || world.getGameTime() < w.born);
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
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || WAVES.isEmpty()) return;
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
            for (Wave w : WAVES) {
                if (w.center.distanceToSqr(camera) > 80 * 80) continue;
                float age = mc.level.getGameTime() - w.born + partial;
                if (age >= 0 && age < LIFE) ring(b, mat, w.center.subtract(camera), right, up, age, w.seed);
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


    private static void ring(BufferBuilder b, Matrix4f mat, Vec3 center, Vec3 right, Vec3 up, float age, int seed) {
        double t = age / LIFE;
        double radius = 1.25 + (ScarabQueenEntity.RANGE - 1.25) * (1 - Math.pow(1 - t, 3));
        double fade = 1 - Math.pow(t, 1.65);
        double bloom = .46 + .68 * Math.sin(Math.pow(t, .67) * Math.PI);
        double rotation = random(seed) * Math.PI * 2;
        for (int i = 0; i < PLUMES; i++) {
            int k = seed + i * 109;
            double a = rotation + (i + .18 * random(k)) * Math.PI * 2 / PLUMES;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 tangent = new Vec3(-out.z, 0, out.x);
            double r = radius - .30 * random(k + 2);
            double lean = out.dot(right) * .62;
            double rise = (.65 + .65 * random(k + 5)) * bloom;
            Vec3 foot = center.add(out.scale(r)).add(0, .075 + .12 * t, 0);
            double pitch = .065 + .034 * bloom;
            Vec3 u = right.scale(pitch * .51), v = up.scale(pitch * .51);
            for (int x = -7; x <= 7; x++) {
                double edge = Math.abs(x) / 7.;
                double ridge = Math.max(0, 1 - Math.abs(x - 3.) / 4.);
                double height = rise * (1 - .83 * edge + .33 * ridge + .22 * (random(k + x * 19) - .5));
                int rows = Math.max(1, (int) (height / pitch));
                for (int y = 0; y < rows; y++) {
                    double f = y / (double) rows;
                    double coverage = fade * (1.26 - .42 * f - .28 * edge);
                    float d = dither(x + k, y + i);
                    if (coverage < d) continue;
                    double shade = f + .28 * (d - .5) + .12 * ridge;
                    int rgb = y == rows - 1 || shade > .75 ? 0xFFFFFF : shade > .43 ? 0xE6EDF0 : shade > .18 ? 0xB0BCC5 : 0x828F9A;
                    double xx = (x + Math.round(lean * y)) * pitch;
                    double yy = y * pitch;
                    tile(b, mat, foot.x + right.x * xx + up.x * yy, foot.y + right.y * xx + up.y * yy, foot.z + right.z * xx + up.z * yy, u, v, rgb, (int) (fade * (135 + 80 * f)));
                }
            }
            for (int j = 0; j < 3; j++) {
                if (dither(i, j) > fade) continue;
                Vec3 p = foot.add(out.scale(.15 - j * .18)).add(0, -.025, 0);
                tile(b, mat, p.x, p.y, p.z, tangent.scale(r * Math.PI / PLUMES * 1.04), out.scale(.094), j == 0 ? 0xF9FFFF : 0xA7B6C1, (int) (fade * (165 - 40 * j)));
            }
            for (int j = 0; j < 4; j++) {
                double h = (.42 + random(k + j * 11)) * Math.sin(t * Math.PI);
                Vec3 p = foot.add(out.scale(.22 + random(k + 22 + j) * t)).add(0, h * 1.55, 0);
                double size = (.026 + .065 * random(k - j * 22)) * fade;
                tile(b, mat, p.x, p.y, p.z, right.scale(size), up.scale(size), 0xF4FAFF, (int) (210 * fade));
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
