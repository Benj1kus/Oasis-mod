package com.benji.oasiso.client.ketel;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.client.renderer.NephritisTrailPass;
import com.benji.oasiso.common.entity.MaronetteEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.event.GeoRenderEvent;
import software.bernie.geckolib.util.RenderUtils;

import java.util.*;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class MaronetteFx {
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    private static final int[] FIRE = {0x0099CD, 0x02E295, 0xFFF24B, 0xFFFFFF};
    private static final int CYAN = 0x00FFCF;
    private static final Map<MaronetteEntity, Rig> rigs = new WeakHashMap<>();
    private static final List<Wave> waves = new ArrayList<>();
    private static final List<Flash> sparks = new ArrayList<>();

    private static final class Rig {
        Vec3 pivot;
        double seen;
        long pulse = -100;
        int stage;
    }

    private record Flash(Vec3 at, long start) {
    }

    private static final class Wave {
        final Vec3 at;
        final long start;
        final int radius, x0, z0, size;
        final double[] heights;

        Wave(Vec3 at, long start, int radius) {
            this.at = at;
            this.start = start;
            this.radius = radius;
            size = 2 * radius + 1;
            x0 = Mth.floor(at.x) - radius;
            z0 = Mth.floor(at.z) - radius;
            heights = new double[size * size];
            Arrays.fill(heights, Double.NaN);
            var world = Minecraft.getInstance().level;
            if (world == null) return;
            int base = Mth.floor(at.y - .01);
            for (int x = 0; x < size; x++)
                for (int z = 0; z < size; z++) {
                    BlockPos center = new BlockPos(x0 + x, base, z0 + z);
                    if (!world.hasChunkAt(center)) continue;
                    for (int k = 1; k >= -2; k--) {
                        BlockPos pos = center.offset(0, k, 0);
                        var shape = world.getBlockState(pos).getCollisionShape(world, pos);
                        if (shape.isEmpty()) continue;
                        heights[x + size * z] = pos.getY() + shape.max(Direction.Axis.Y);
                        break;
                    }
                }
        }

        double height(double x, double z) {
            int i = Mth.floor(x) - x0, j = Mth.floor(z) - z0;
            return i < 0 || i >= size || j < 0 || j >= size ? Double.NaN : heights[i + size * j];
        }
    }

    public static void miss(MaronetteEntity boss) {
        Vec3 p = boss.endpoint(0);
        waves.add(new Wave(p, boss.level().getGameTime(), (int) MaronetteEntity.CATCH_RADIUS));
        RalseiaCrater.maronette(boss.getId(), new Vec3[]{p}, 4);
    }

    public static void impact(MaronetteEntity boss, int cue) {
        if (boss.ends() == 0 || boss.level() != Minecraft.getInstance().level) return;
        long now = boss.level().getGameTime();
        if (cue < 0) {
            sparks.add(new Flash(boss.endpoint(0), now));
            return;
        }
        if (cue > 0) {
            Rig rig = rigs.computeIfAbsent(boss, key -> new Rig());
            rig.pulse = now;
            rig.stage = cue;
        }
        Vec3[] centers = new Vec3[boss.ends()];
        int radius = (int) (cue == 0 ? MaronetteEntity.WHIP_RADIUS : MaronetteEntity.POSE_RADIUS);
        for (int i = 0; i < centers.length; i++) {
            centers[i] = boss.endpoint(i);
            waves.add(new Wave(centers[i], now, radius));
        }
        RalseiaCrater.maronette(boss.getId(), centers, cue);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().level == null) return;
        long now = Minecraft.getInstance().level.getGameTime();
        waves.removeIf(w -> now - w.start >= 14 || now < w.start);
        sparks.removeIf(f -> now - f.start >= 9 || now < f.start);
        rigs.entrySet().removeIf(e -> e.getKey().isRemoved() || !e.getKey().isAlive() || now - e.getValue().seen > 2);
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (!event.getLevel().isClientSide()) return;
        rigs.clear();
        waves.clear();
        sparks.clear();
    }

    private static void transform(PoseStack stack, GeoBone bone) {
        if (bone.getParent() != null) transform(stack, bone.getParent());
        RenderUtils.prepMatrixForBone(stack, bone);
    }

    @SubscribeEvent
    public static void capture(GeoRenderEvent.Entity.Post e) {
        if (!(e.getEntity() instanceof MaronetteEntity boss) || !boss.isAlive() || boss.isInvisible()) return;
        Rig rig = rigs.computeIfAbsent(boss, key -> new Rig());
        float t = e.getPartialTick();
        rig.seen = boss.level().getGameTime() + (double) t;
        if (boss.action() == MaronetteEntity.POSE) return;
        rig.stage = 0;
        if (boss.action() == MaronetteEntity.REST && !boss.inIntro()) return;
        GeoBone bone = e.getModel().getBone("chains").orElse(null);
        if (bone == null) return;
        PoseStack stack = new PoseStack();
        stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(t, boss.yBodyRotO, boss.yBodyRot)));
        stack.translate(0, .01, 0);
        transform(stack, bone);
        RenderUtils.translateToPivotPoint(stack, bone);
        Vector3f p = stack.last().pose().getTranslation(new Vector3f());
        if (p.isFinite()) rig.pivot = boss.getPosition(t).add(p.x, p.y, p.z);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || (rigs.isEmpty() && waves.isEmpty() && sparks.isEmpty()))
            return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 eye = e.getCamera().getPosition();
        Vector3f x = e.getCamera().rotation().transform(new Vector3f(1, 0, 0));
        Vector3f y = e.getCamera().rotation().transform(new Vector3f(0, 1, 0));
        Vec3 right = new Vec3(x.x, x.y, x.z), up = new Vec3(y.x, y.y, y.z);
        float t = e.getPartialTick();
        double now = mc.level.getGameTime() + (double) t;
        NephritisTrailPass.submit(e.getPoseStack(), mc.renderBuffers().bufferSource(), (pose, buffers) -> draw(pose.last(), buffers, eye, right, up, t, now));
    }

    private static void draw(PoseStack.Pose pose, MultiBufferSource buffers, Vec3 eye, Vec3 right, Vec3 up, float t, double now) {
        boolean star = false, smoke = false;
        for (var entry : rigs.entrySet()) {
            var boss = entry.getKey();
            Rig rig = entry.getValue();
            if (boss.isInvisible() || !boss.isAlive() || now - rig.seen > 1) continue;
            smoke |= boss.distanceToSqr(eye) < 64 * 64;
            if (boss.action() == MaronetteEntity.POSE) {
                star |= rig.stage > 0;
            } else if (boss.action() != MaronetteEntity.REST && rig.pivot != null) {
                float yaw = Mth.rotLerp(t, boss.yBodyRotO, boss.yBodyRot);
                MaronetteChain.draw(boss, rig.pivot, Vec3.directionFromRotation(0, yaw), eye, t, pose, buffers);
            }
        }
        if (!smoke && !star && waves.isEmpty() && sparks.isEmpty()) return;
        Matrix4f m = pose.pose();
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
            if (smoke) for (var entry : rigs.entrySet()) {
                var boss = entry.getKey();
                if (!boss.isInvisible() && boss.isAlive() && now - entry.getValue().seen <= 1)
                    smoke(b, m, boss, entry.getValue(), eye, right, up, t);
            }
            for (Wave w : waves) square(b, m, w, eye, now - w.start);
            for (Flash f : sparks) lightning(b, m, f.at.subtract(eye), right, up, now - f.start);
            if (star) for (var entry : rigs.entrySet()) {
                var boss = entry.getKey();
                Rig rig = entry.getValue();
                if (boss.action() != MaronetteEntity.POSE || boss.isInvisible() || now - rig.seen > 1 || rig.stage == 0)
                    continue;
                Vec3 center = boss.getPosition(t).add(0, 1.65, 0).subtract(eye);
                flare(b, m, center.add(center.normalize().scale(1.05)), right, up, rig.stage, now - rig.pulse);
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

    private static double bayer(int x, int y) {
        return (BAYER[(x & 3) + 4 * (y & 3)] + .5) / 16;
    }

    private static final int SHADOW = 0x0A0E14, ASH = 0x091A26, TEAL = 0x0D3333;
    private static final double SMOKE_SIZE = 2.0, SMOKE_ALPHA = .80, DRAG = 3.2;

    private record Cell(int x, int y, double r, double cos, double sin, double edge, double warp, double d) {
    }

    private static final Cell[] CURL = curlGrid();

    private static Cell[] curlGrid() {
        List<Cell> cells = new ArrayList<>();
        for (int x = -15; x <= 15; x++)
            for (int y = -15; y <= 15; y++) {
                double r = Math.hypot(x, y) / 15;
                if (r > 1.02) continue;
                double a = Math.atan2(y, x);
                double phase = a + 9.3 * r + .33 * Math.sin(3 * a + 3 * r);
                double warp = .66 * Math.cos(a * 2 - r * 5) + .34 * Math.sin(a * 4 + r * 2);
                double edge = .865 + .067 * Math.sin(5 * a) + .047 * Math.cos(3 * a + .5);
                cells.add(new Cell(x, y, r, Math.cos(phase), Math.sin(phase), edge, warp, bayer(x, y)));
            }
        return cells.toArray(Cell[]::new);
    }

    private static void smoke(BufferBuilder b, Matrix4f m, MaronetteEntity boss, Rig rig, Vec3 eye, Vec3 right, Vec3 up, float t) {
        Vec3 center = boss.inIntro() && rig.pivot != null
                ? rig.pivot.add(0, .26, 0).subtract(eye)
                : boss.getPosition(t).add(0, 1.5, 0).subtract(eye);
        double distance = center.length();
        if (distance >= 64 || distance < .1) return;
        double opacity = SMOKE_ALPHA * Math.min(1, (64 - distance) / 12);
        double time = (boss.tickCount + (double) t) * .041 + (boss.getId() & 63) * 1.17;
        Vec3 back = Vec3.directionFromRotation(0, Mth.rotLerp(t, boss.yBodyRotO, boss.yBodyRot)).scale(-.65);
        Vec3 motion = boss.flameMotion(t);
        Vec3 away = center.normalize();
        double axial = away.dot(motion);
        Vec3 wake = motion.subtract(away.scale(axial)).scale(-DRAG).add(away.scale(Math.max(-.35, -axial * DRAG)));
        Vec3 base = center.add(away.scale(1.65)).add(back);
        for (int i = 0; i < 9; i++) {
            double sign = (i & 1) == 0 ? 1 : -1;
            double phase = time * (.79 + i * .048) + i * 2.4;
            double x, y, radius, lag;
            if (i < 4) {
                double life = (time * .145 + i * .25) % 1;
                double growth = Math.sin(Math.PI * life);
                x = sign * (1.18 + .83 * life + .26 * Math.cos(phase));
                y = -1.28 + 3.85 * life;
                radius = (.52 + growth * .56) * growth;
                lag = .5 + life;
            } else {
                x = i == 8 ? 0 : sign * (i < 6 ? .72 : 1.23);
                y = i == 8 ? -.13 : i < 6 ? -.62 : .48;
                x += .23 * Math.sin(phase);
                y += .22 * Math.cos(phase * .83);
                radius = (i == 8 ? 1.43 : 1.07) + .11 * Math.sin(phase + 2);
                lag = i == 8 ? .12 : .32 + .11 * (i - 4);
            }
            if (radius < .08) continue;
            Vec3 p = base.add(right.scale(x * SMOKE_SIZE)).add(up.scale(y * SMOKE_SIZE)).add(wake.scale(lag));
            double pixel = radius * SMOKE_SIZE / 15;
            Vec3 u = right.scale(pixel * .501), v = up.scale(pixel * .501);
            double cs = Math.cos(phase), sn = Math.sin(phase);
            double alpha = opacity * Math.min(1, radius * 1.6);
            double curl = .40 * Math.sin(phase * .81 + i), drift = .094 * Math.cos(phase * .77);
            for (Cell c : CURL) {
                double roll = c.cos * cs + c.sin * sn + c.warp * curl;
                double density = (c.edge + .09 * roll + drift * c.warp - c.r) * 4.4;
                if (density < c.d) continue;
                double light = .56 * roll + .017 * c.y + (c.d - .5) * .43 + drift;
                int color = light > .46 ? TEAL : light > -.06 ? ASH : SHADOW;
                double dx = sign * pixel * c.x, dy = pixel * c.y;
                tile(b, m, p.x + right.x * dx + up.x * dy, p.y + right.y * dx + up.y * dy, p.z + right.z * dx + up.z * dy, u, v, color, (int) (255 * alpha * Math.min(1, density)));
            }
        }
    }

    private static void square(BufferBuilder b, Matrix4f m, Wave wave, Vec3 eye, double age) {
        if (age < 0 || age >= 14 || eye.distanceToSqr(wave.at) > 4096) return;
        double f = Math.min(1, (age + .35) / 10);
        double radius = wave.radius * (1 - Math.pow(1 - f, 2));
        double opacity = Math.min(1, (14 - age) / 8);
        int n = Math.max(3, (int) Math.ceil(radius * 4));
        double cell = radius / n;
        Vec3 right = new Vec3(cell * .501, 0, 0), ahead = new Vec3(0, 0, cell * .501);
        for (int x = -n; x < n; x++)
            for (int z = -n; z < n; z++) {
                double edge = (Math.max(Math.abs(x + .5), Math.abs(z + .5)) + .5) / n;
                double power = (.62 * edge * edge * edge + .38 * Math.pow(edge, 22)) * opacity;
                double d = bayer(x, z);
                if (power < d * .63) continue;
                double wx = wave.at.x + (x + .5) * cell, wz = wave.at.z + (z + .5) * cell;
                double y = wave.height(wx, wz);
                if (Double.isNaN(y)) continue;
                tile(b, m, wx - eye.x, y + .055 + .08 * edge - eye.y, wz - eye.z, right, ahead, edge > .98 && d < .32 ? 0xACFFF5 : CYAN, (int) (255 * Math.min(1, power + .18 * opacity)));
            }
    }

    private static void flare(BufferBuilder b, Matrix4f m, Vec3 center, Vec3 right, Vec3 up, int stage, double age) {
        if (age < 0 || age >= 21) return;
        double impulse = Math.exp(-age * .20);
        double angle = (stage - impulse) * 2.18;
        double size = (2.85 + stage * .30) * (1 + .23 * impulse) * Math.min(1, (age + 1) / 2.5);
        double alpha = (.70 + .30 * impulse) * (stage == 3 ? Math.min(1, (17 - age) / 7) : 1);
        if (alpha <= 0) return;
        double step = size / 38, cs = Math.cos(angle), sn = Math.sin(angle);
        Vec3 u = right.scale(step * .501), v = up.scale(step * .501);
        for (int x = -38; x <= 38; x++)
            for (int y = -38; y <= 38; y++) {
                double a = Math.abs(x * cs + y * sn) / 38, c = Math.abs(y * cs - x * sn) / 38;
                double major = Math.max(a, c), minor = Math.min(a, c);
                double ray = major + minor * (1.65 + major * 7);
                double diagonal = (major + minor) * 1.08 + (major - minor) * (1.5 + major * 6);
                double field = Math.min(Math.min(ray, diagonal), Math.sqrt(a * a + c * c) * 2.80);
                double d = bayer(x, y);
                double value = 1 - field + (d - .5) * .104;
                if (value <= 0 || d > alpha + .24) continue;
                int layer = value > .44 ? 3 : value > .27 ? 2 : value > .115 ? 1 : 0;
                Vec3 p = center.add(right.scale(x * step)).add(up.scale(y * step));
                tile(b, m, p.x, p.y, p.z, u, v, FIRE[layer], (int) (255 * alpha));
            }
    }

    private static void lightning(BufferBuilder b, Matrix4f m, Vec3 origin, Vec3 right, Vec3 up, double age) {
        if (age < 0 || age >= 9) return;
        double fade = 1 - age / 9;
        Random rng = new Random(12377 + (int) (age * .75));
        for (int bolt = 0; bolt < 6; bolt++) {
            double theta = bolt * Math.PI / 3 + rng.nextDouble() * .48;
            Vec3 dir = new Vec3(Math.cos(theta), 0, Math.sin(theta));
            Vec3 side = new Vec3(dir.z, 0, -dir.x);
            Vec3 prev = origin.add(0, .065, 0);
            for (int j = 1; j <= 6; j++) {
                double f = j / 6.0;
                Vec3 next = origin.add(dir.scale(f * (1.5 - .48 * fade))).add(side.scale((rng.nextDouble() - .5) * .41)).add(0, .06 + Math.sin(f * Math.PI) * (.2 + .58 * rng.nextDouble()), 0);
                int steps = (int) Math.ceil(prev.distanceTo(next) / .04);
                for (int i = 0; i < steps; i++) {
                    if (bayer(i + j, bolt) > fade * 1.45) continue;
                    Vec3 p = prev.lerp(next, i / (double) steps);
                    tile(b, m, p.x, p.y, p.z, right.scale(.054), up.scale(.054), CYAN, (int) (135 * fade));
                    tile(b, m, p.x, p.y, p.z, right.scale(.023), up.scale(.023), 0xDAFFFA, (int) (255 * fade));
                }
                prev = next;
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
