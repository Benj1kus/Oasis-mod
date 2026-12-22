package com.benji.oasiso.client.queen;

import com.benji.oasiso.common.entity.*;
import com.benji.oasiso.client.renderer.NephritisTrailPass;
import com.benji.oasiso.client.renderer.LateOutlineQueue;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;

import java.util.function.Consumer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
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

@Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT)
public final class QueenFx {
    private static final double MIST_DENSITY = 1.15;
    private static final double CLOUD_DENSITY = 1.25;
    private static final int WORLD_TINT = 0x2C2C4A;
    private static final double TINT_OPACITY = 0.85;
    private static final int PIPE_INTERVAL = 4;
    private static ShaderInstance veil;
    private static double strength, lastTime = -1;
    private static final List<Consumer<MultiBufferSource>> shots = new ArrayList<>();

    @Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Shaders {
        @SubscribeEvent
        public static void register(RegisterShadersEvent e) throws java.io.IOException {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), ResourceLocation.fromNamespaceAndPath("oasiso", "queen_mist"), DefaultVertexFormat.POSITION), shader -> veil = shader);
        }
    }

    public static boolean deferBeetle() {
        return strength > 0 && LateOutlineQueue.isCollecting();
    }

    public static void queueBeetle(Consumer<MultiBufferSource> draw) {
        shots.add(draw);
    }

    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    private record Burst(Vec3 at, Vec3 direction, int kind, long born, int seed) {
    }

    private record Point(Vec3 at, double born) {
    }

    private static final List<Burst> bursts = new ArrayList<>();
    private static final Map<Integer, Deque<Point>> trails = new HashMap<>();
    private static final Map<ScarabQueenEntity, Long> pipes = new WeakHashMap<>();
    private static int serial;

    public static void add(Vec3 pos, Vec3 motion, int kind) {
        var world = Minecraft.getInstance().level;
        if (world != null) bursts.add(new Burst(pos, motion.normalize(), kind, world.getGameTime(), ++serial * 431));
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            bursts.clear();
            trails.clear();
            pipes.clear();
            shots.clear();
            strength = 0;
            lastTime = -1;
        }
    }

    private static void tilt(PoseStack pose, QueenProjEntity bug, float t) {
        float yaw = 180 - Mth.rotLerp(t, bug.yBodyRotO, bug.yBodyRot);
        pose.translate(0, bug.getBbHeight() * .5, 0);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(t, bug.xRotO, bug.getXRot())));
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(0, -bug.getBbHeight() * .5, 0);
    }

    @SubscribeEvent
    public static void pitch(GeoRenderEvent.Entity.Pre e) {
        if (e.getEntity() instanceof QueenProjEntity bug) tilt(e.getPoseStack(), bug, e.getPartialTick());
    }

    private static void chain(PoseStack pose, GeoBone bone) {
        if (bone.getParent() != null) chain(pose, bone.getParent());
        RenderUtils.prepMatrixForBone(pose, bone);
    }

    private static void exhaust(GeoRenderEvent.Entity.Post e, ScarabQueenEntity queen) {
        var mc = Minecraft.getInstance();
        if (mc.level != queen.level() || !queen.isAlive() || queen.isInvisible() || queen.position().distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) > 64 * 64)
            return;
        float partial = e.getPartialTick();
        long tick = queen.level().getGameTime();
        Long last = pipes.get(queen);
        if (mc.isPaused() || (last != null && tick >= last && tick - last < PIPE_INTERVAL)) return;
        GeoBone bone = e.getModel().getBone("smoke_pipe").orElse(null);
        if (bone == null || bone.isHidden()) return;
        PoseStack pose = new PoseStack();
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, queen.yBodyRotO, queen.yBodyRot)));
        pose.translate(0, .01, 0);
        chain(pose, bone);
        RenderUtils.translateToPivotPoint(pose, bone);
        Vector3f p = pose.last().pose().getTranslation(new Vector3f());
        if (!p.isFinite()) return;
        pipes.put(queen, tick);
        Vec3 origin = queen.getPosition(partial).add(p.x, p.y, p.z);
        mc.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, origin.x, origin.y, origin.z, 0, .065, 0);
    }

    @SubscribeEvent
    public static void tail(GeoRenderEvent.Entity.Post e) {
        if (e.getEntity() instanceof ScarabQueenEntity queen) {
            exhaust(e, queen);
            return;
        }
        if (!(e.getEntity() instanceof QueenProjEntity bug)) return;
        float t = e.getPartialTick();
        double now = bug.level().getGameTime() + (double) t;
        Deque<Point> points = trails.computeIfAbsent(bug.getId(), key -> new ArrayDeque<>());
        if (!points.isEmpty() && now - points.getLast().born < .22) return;
        GeoBone bone = e.getModel().getBone("mini_trail").orElse(null);
        Vec3 at;
        if (bone != null) {
            PoseStack pose = new PoseStack();
            tilt(pose, bug, t);
            pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(t, bug.yBodyRotO, bug.yBodyRot)));
            pose.translate(0, .01, 0);
            chain(pose, bone);
            RenderUtils.translateToPivotPoint(pose, bone);
            Vector3f p = pose.last().pose().getTranslation(new Vector3f());
            at = bug.getPosition(t).add(p.x, p.y, p.z);
        } else at = bug.getPosition(t).add(0, .22, 0).subtract(bug.getDeltaMovement().normalize().scale(.23));
        if (!points.isEmpty() && points.getLast().at.distanceToSqr(at) > 4) points.clear();
        points.addLast(new Point(at, now));
    }

    private static void updateVeil(RenderLevelStageEvent e, double now) {
        shots.clear();
        var mc = Minecraft.getInstance();
        double target = 0;
        Vec3 camera = e.getCamera().getPosition();
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof ScarabQueenEntity queen) || !queen.isAlive()) continue;
            var data = queen.mist();
            if (data.isEmpty()) continue;
            var player = mc.level.getEntity(data.getInt("Player"));
            if (player == null) continue;
            double distance = player.getPosition(e.getPartialTick()).add(0, 1.3, 0).distanceTo(camera);
            double amount = player == mc.player ? 1 : Mth.clamp((7 - distance) / 3, 0, 1);
            int n = data.getInt("Count");
            if (now - data.getLong("Since") > ScarabQueenEntity.fireAt(n, n - 1) + 10) continue;
            target = Math.max(target, amount);
        }
        double dt = lastTime < 0 ? 0 : Mth.clamp(now - lastTime, 0, 2);
        lastTime = now;
        strength += Mth.clamp(target - strength, -dt / 14, dt / 14);
        if (strength < .00001) strength = 0;
    }

    private static void drawVeil(double now) {
        if (veil == null || strength <= 0) return;
        double smooth = strength * strength * (3 - 2 * strength);
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(() -> veil);
        veil.safeGetUniform("Tint").set(((WORLD_TINT >> 16) & 255) / 255F, ((WORLD_TINT >> 8) & 255) / 255F, (WORLD_TINT & 255) / 255F, (float) TINT_OPACITY);
        veil.safeGetUniform("Mist").set((float) smooth, (float) MIST_DENSITY, (float) (now % 6283.18530718));
        BufferBuilder quad = Tesselator.getInstance().getBuilder();
        quad.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        quad.vertex(-1, -1, 0).endVertex();
        quad.vertex(1, -1, 0).endVertex();
        quad.vertex(1, 1, 0).endVertex();
        quad.vertex(-1, 1, 0).endVertex();
        BufferUploader.drawWithShader(quad.end());
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float t = e.getPartialTick();
        double now = mc.level.getGameTime() + (double) t;
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) updateVeil(e, now);
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        bursts.removeIf(b -> now - b.born >= 24 || now < b.born);
        trails.values().removeIf(points -> {
            while (!points.isEmpty() && (now - points.getFirst().born > 7 || now < points.getFirst().born))
                points.removeFirst();
            return points.isEmpty();
        });
        List<ScarabQueenEntity> fog = new ArrayList<>();
        for (var entity : mc.level.entitiesForRendering())
            if (entity instanceof ScarabQueenEntity q && q.isAlive() && !q.mist().isEmpty()) fog.add(q);
        if (fog.isEmpty() && bursts.isEmpty() && trails.isEmpty() && strength == 0 && shots.isEmpty()) return;
        Vec3 camera = e.getCamera().getPosition();
        var rotation = e.getCamera().rotation();
        var x = rotation.transform(new Vector3f(1, 0, 0));
        var y = rotation.transform(new Vector3f(0, 1, 0));
        Vec3 right = new Vec3(x.x, x.y, x.z), up = new Vec3(y.x, y.y, y.z);
        var beetles = List.copyOf(shots);
        shots.clear();
        NephritisTrailPass.submit(e.getPoseStack(), mc.renderBuffers().bufferSource(), (pose, buffers) -> draw(pose.last().pose(), camera, right, up, t, now, fog, beetles, buffers));
    }

    private static void draw(Matrix4f mat, Vec3 camera, Vec3 right, Vec3 up, float partial, double now, List<ScarabQueenEntity> fog, List<Consumer<MultiBufferSource>> beetles, MultiBufferSource buffers) {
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
            drawVeil(now);
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Canvas canvas = new Canvas(b, mat, camera, right, up, now);
            for (var queen : fog) canvas.mist(queen, partial, false);
            if (!beetles.isEmpty()) {
                BufferUploader.drawWithShader(b.end());
                RenderSystem.depthMask(true);
                for (var beetle : beetles) beetle.accept(buffers);
                if (buffers instanceof MultiBufferSource.BufferSource batch) batch.endBatch();
                RenderSystem.setShader(GameRenderer::getPositionColorShader);
                RenderSystem.setShaderColor(1, 1, 1, 1);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(false);
                RenderSystem.disableCull();
                b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            }
            for (var points : trails.values()) canvas.ribbon(points);
            for (var burst : bursts) canvas.smoke(burst);
            for (var queen : fog) canvas.mist(queen, partial, true);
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


    private static float random(int n) {
        n = (n ^ (n >>> 16)) * 0x7feb352d;
        n = (n ^ (n >>> 15)) * 0x846ca68b;
        return ((n ^ (n >>> 16)) & 65535) / 65536F;
    }

    private static float dither(int x, int y) {
        return (BAYER[(x & 3) + 4 * (y & 3)] + .5F) / 16F;
    }

    private static void tile(BufferBuilder b, Matrix4f m, double x, double y, double z, Vec3 u, Vec3 v, int rgb, int alpha) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, blue = rgb & 255;
        b.vertex(m, (float) (x - u.x - v.x), (float) (y - u.y - v.y), (float) (z - u.z - v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x + u.x - v.x), (float) (y + u.y - v.y), (float) (z + u.z - v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x + u.x + v.x), (float) (y + u.y + v.y), (float) (z + u.z + v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x - u.x + v.x), (float) (y - u.y + v.y), (float) (z - u.z + v.z)).color(r, g, blue, alpha).endVertex();
    }

    private record Canvas(BufferBuilder b, Matrix4f m, Vec3 camera, Vec3 right, Vec3 up, double now) {
        void pixel(Vec3 p, double x, double y, double size, int rgb, double alpha) {
            if (alpha <= 1 || size <= 0) return;
            tile(b, m, p.x + x * right.x + y * up.x, p.y + x * right.y + y * up.y, p.z + x * right.z + y * up.z, right.scale(size * .504), up.scale(size * .504), rgb, (int) Math.min(255, alpha));
        }

        void ribbon(Deque<Point> points) {
            Point prev = null;
            int n = 0;
            for (Point point : points) {
                if (prev != null) {
                    double distance = point.at.distanceTo(prev.at);
                    int steps = Math.max(1, (int) Math.ceil(distance / .052));
                    for (int i = 1; i <= steps; i++, n++) {
                        double t = i / (double) steps;
                        double life = 1 - (now - Mth.lerp(t, prev.born, point.born)) / 7;
                        Vec3 p = prev.at.lerp(point.at, t).subtract(camera);
                        double sway = .046 * Math.sin(life * 11 - now * .8) * (1 - life);
                        for (int j = -3; j <= 3; j++) {
                            double f = life * 1.32 - Math.abs(j) * .195;
                            if (f < dither(n, j) * .62) continue;
                            pixel(p, 0, sway + j * .048, .061, j == 0 && life > .68 ? 0xB8FFDF : 0x00F59A, 225 * life);
                        }
                        if (n % 4 == 1) pixel(p, .13 * Math.cos(n), .19 * Math.sin(n), .043, 0x00F59A, 145 * life);
                    }
                }
                prev = point;
            }
        }

        void smoke(Burst burst) {
            boolean blast = burst.kind == 2;
            double age = now - burst.born, t = age / (blast ? 24 : 15);
            if (t >= 1) return;
            double bloom = 1 - Math.pow(1 - t, 4), fade = 1 - t * t;
            Vec3 origin = burst.at.subtract(camera);
            for (int i = 0; i < (blast ? 18 : 9); i++) {
                int k = burst.seed + 97 * i;
                double a = random(k) * Math.PI * 2;
                double r = (.22 + .78 * random(k + 9)) * (blast ? 2.35 : .76) * bloom;
                Vec3 p = origin.add(r * Math.cos(a), (.2 + random(k + 1)) * bloom * (blast ? 1.65 : .75) + t * .65 - .24, r * Math.sin(a)).add(burst.direction.scale(bloom * (.25 + random(k + 3) * 1.3)));
                double step = (blast ? .16 : .086) * (.5 + .55 * random(k + 4)) * (.38 + bloom);
                for (int x = -5; x <= 5; x++)
                    for (int y = -5; y <= 5; y++) {
                        double q = (x * x + y * y) / 27.;
                        double d = dither(x + i, y + k);
                        if (q > 1 || fade * (1.35 - .64 * q) < d) continue;
                        double shade = y * .16 - x * .055 - q * .39 + .35 * d + .23 * random(k + 3);
                        int color = shade > .58 ? 0x84969D : shade > .19 ? 0x50606A : shade > -.32 ? 0x303642 : 0x171C28;
                        if (blast)
                            color = shade > .58 ? 0x717171 : shade > .19 ? 0x515151 : shade > -.32 ? 0x343434 : 0x1E1E1E;
                        pixel(p, x * step, y * step, step, color, fade * (202 - 65 * q));
                    }
            }
            if (blast) return;
            if (age < 4) flare(origin, 1, 1 - age / 4, .75, 0);
            for (int i = 0; i < 14; i++) {
                int k = burst.seed + i * 37;
                double a = random(k) * Math.PI * 2;
                Vec3 v = new Vec3(Math.cos(a), random(k + 5) * 1.8 - .5, Math.sin(a)).scale(1.65 * (.4 + .6 * random(k + 12)));
                for (int j = 0; j < 4; j++) {
                    double u = Math.max(0, t - .021 * j);
                    Vec3 p = origin.add(v.scale(1 - (1 - u) * (1 - u))).add(0, -u * u * 2, 0);
                    pixel(p, 0, 0, .068 * (1 - .15 * j) * fade, j == 0 ? 0xDBFFF5 : 0x00F5BC, (245 - j * 49) * fade);
                }
            }
        }

        void flare(Vec3 p, double progress, double opacity, double size, double tilt) {
            double spin = (1 - progress) * (1 - progress) * Math.PI * 1.4;
            double step = size * (.28 + .72 * progress) / 12;
            for (int x = -12; x <= 12; x++)
                for (int y = -12; y <= 12; y++) {
                    double r = Math.sqrt(x * x + y * y);
                    if (r > 12) continue;
                    double a = Math.atan2(y, x) - tilt + spin * (1 + r * .075);
                    double ray = Math.abs(Math.sin(2 * a)) * r * r;
                    double core = 1 - r / 4.6;
                    double light = Math.max(core, 1 - ray / 16 - r * .067);
                    if (light < dither(x, y) * .6 - .12 && r > 3.5) continue;
                    pixel(p, x * step, y * step, step, r < 2.25 || ray < 3 && r < 7 ? 0xFFFFFF : 0x00F5E5, opacity * (166 + 125 * Math.max(0, light)));
                }
            for (int i = 0; i < 3; i++)
                for (int j = 0; j < 13; j++) {
                    double a = i * 2.094 + tilt + spin + j * .12;
                    double r = (10 - j * .48) * (1 - .44 * progress);
                    pixel(p, Math.round(Math.cos(a) * r) * step, Math.round(Math.sin(a) * r) * step, step, 0x00F5E5, opacity * (215 - j * 13));
                }
        }

        void mist(ScarabQueenEntity queen, float partial, boolean flares) {
            var data = queen.mist();
            var player = queen.level().getEntity(data.getInt("Player"));
            if (player == null) return;
            int count = data.getInt("Count"), launch = ScarabQueenEntity.fireAt(count, count - 1);
            double age = now - data.getLong("Since");
            if (age < 0 || age > launch + 25) return;
            if (flares) {
                if (age >= launch) return;
                for (int i = 0; i < count; i++) {
                    double elapsed = age - ScarabQueenEntity.MIST_DELAY - i * ScarabQueenEntity.FLASH_STEP;
                    if (elapsed < 0) break;
                    int shot = ScarabQueenEntity.fireAt(count, i);
                    if (age >= shot || !data.contains("Spot" + i)) continue;
                    double progress = Math.min(1, elapsed / 10);
                    double tilt = data.getDouble("Tilt") + i * 0.5999908074;
                    flare(ScarabQueenEntity.glint(data, i).subtract(camera), progress, 1, .68 + .06 * Math.sin(now * .6 + i) + .36 * Math.max(0, 1 - (shot - age) / 5), tilt);
                }
                return;
            }
            Vec3 center = player.getPosition(partial).add(0, 1.3, 0).subtract(camera);
            double fade = Math.min(1, Math.min(age / 13, (launch + 25 - age) / 14));
            for (int i = 0; i < 38 && CLOUD_DENSITY > 0; i++) {
                double a = i * 2.4 + age * .009, r = 2 + random(i * 49) * 4;
                Vec3 p = center.add(Math.cos(a) * r, random(i + 90) * 3.5 - 1 + Math.sin(age * .07 + i) * .4, Math.sin(a) * r);
                if (p.lengthSqr() < 1) continue;
                for (int x = -8; x <= 8; x++)
                    for (int y = -4; y <= 4; y++) {
                        double edge = 1 - x * x / 72. - y * y / 21.;
                        if (edge < dither(x + i, y) * .46) continue;
                        pixel(p, x * .32, y * .32, .32, y > 0 ? 0x00F5B0 : 0x00BDA0, fade * edge * 74 * CLOUD_DENSITY);
                    }
            }
        }
    }
}
