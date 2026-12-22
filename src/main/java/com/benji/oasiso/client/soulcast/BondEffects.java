package com.benji.oasiso.client.soulcast;

import com.benji.oasiso.common.soulcast.BondMove;
import com.benji.oasiso.client.renderer.NephritisTrailPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT)
public final class BondEffects {
    private static final ResourceLocation OVERLAY = ResourceLocation.fromNamespaceAndPath("oasiso", "textures/gui/bond_overlay.png");
    private static final int JADE = 0x36FFB1, CYAN = 0x24F4EB;
    private static final int RAY_COUNT = 66;
    private static final float RAY_LENGTH = 1.10F, RAY_WIDTH = 5.5F;
    private static final float SMOKE_SIZE = 1.12F, TRAIL_WIDTH = 1.08F;
    private static final int TRAIL_LIFE = 11, SMOKE_LIFE = 18;
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    private static final List<Mark> MARKS = new ArrayList<>();

    private record Mark(AbstractClientPlayer player, Vec3 from, Vec3 to, Vec3 side, Vec3 forward, boolean smoke,
                        long born, int seed, int step) {
    }

    private BondEffects() {
    }

    @SubscribeEvent
    public static void renderOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id()))
            return;

        overlay(
                event.getGuiGraphics(),
                event.getPartialTick(),
                event.getWindow().getGuiScaledWidth(),
                event.getWindow().getGuiScaledHeight()
        );
    }

    static float pulse(BondMove.Action a, float partial) {
        float t = Mth.clamp((a.elapsed + partial) / a.duration, 0, 1);
        return Mth.sin(t * Mth.PI);
    }

    private static void overlay(GuiGraphics g, float partial, int w, int h) {
        var mc = Minecraft.getInstance();
        if (!BondMove.worn(mc.player) || mc.options.hideGui || w <= 0 || h <= 0) return;
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST), blend = GL11.glIsEnabled(GL11.GL_BLEND);
        float[] old = RenderSystem.getShaderColor().clone();
        g.flush();
        try {
            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            g.setColor(1, 1, 1, 1);
            g.blit(OVERLAY, 0, 0, w, h, 0F, 0F, 1920, 1080, 1920, 1080);
            var a = BondMove.current(mc.player);
            if (a != null && !a.slide && BondClient.firstPerson(mc)) {
                speedLines(g, w, h, a.elapsed + partial, pulse(a, partial));
                g.flush();
            }
        } finally {
            g.setColor(old[0], old[1], old[2], old[3]);
            if (depth) RenderSystem.enableDepthTest();
            else RenderSystem.disableDepthTest();
            if (blend) RenderSystem.enableBlend();
            else RenderSystem.disableBlend();
        }
    }

    private static void speedLines(GuiGraphics g, int w, int h, float age, float strength) {
        if (strength < .02F) return;
        var previous = RenderSystem.getShader();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        try {
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            rays(b, g.pose().last().pose(), w, h, age, strength);
            BufferUploader.drawWithShader(b.end());
        } finally {
            if (previous != null) RenderSystem.setShader(() -> previous);
        }
    }

    private static void rays(BufferBuilder b, Matrix4f mat, int w, int h, float age, float strength) {
        int grid = Math.max(1, Math.round(h / 300F));
        int count = Mth.clamp(Math.round(RAY_COUNT * (w + h) / (2.78F * h)), 48, 104);
        for (int i = 0; i < count; ++i) {
            int k = i * 83 + 9;
            double s = 2.0 * (w + h) * (i + .12 + .76 * random(k)) / count;
            double dx, dy;
            if (s < w) {
                dx = s - w * .5;
                dy = -h * .5;
            } else if (s < w + h) {
                dx = w * .5;
                dy = s - w - h * .5;
            } else if (s < 2 * w + h) {
                dx = 1.5 * w + h - s;
                dy = h * .5;
            } else {
                dx = -w * .5;
                dy = 2 * w + 1.5 * h - s;
            }

            double cycle = (random(k + 1) + age * (.106 + .055 * random(k + 2))) % 1;
            double power = i % 4 == 0 ? .83 + .17 * random(k + 3) : .07 + .72 * random(k + 3);
            double span = (.13 + .33 * power) * RAY_LENGTH;
            double end = .72 + cycle * (.34 + span);
            double start = Math.max(.44, end - span);
            double opacity = strength * Math.min(1, cycle * 5) * Math.min(1, (1 - cycle) * 4);
            if (start >= 1 || opacity < .03) continue;
            int width = 1 + (int) (power * power * RAY_WIDTH);
            streak(b, mat, w, h, dx, dy, start, end, width, grid, opacity, i);
            if (power > .80) {
                double offset = (i % 3 == 0 ? -1 : 1) * .037;
                streak(b, mat, w, h, dx - offset * dy, dy + offset * dx, start + span * .34, end - .04, 1, grid, opacity * .72, i + 11);
            }
        }
    }

    private static void streak(BufferBuilder b, Matrix4f mat, int w, int h, double dx, double dy, double start, double end, int width, int grid, double opacity, int seed) {
        boolean horizontal = Math.abs(dx) >= Math.abs(dy);
        double major = Math.max(Math.abs(dx), Math.abs(dy));
        int first = (int) Math.ceil(start * major / grid);
        int last = (int) Math.ceil(Math.min(1.0, end) * major / grid);
        for (int n = first; n <= last; ++n) {
            double f = n * grid / major;
            double u = Math.min(1, (f - start) / (end - start));
            double taper = Math.min(1, Math.min(.13 + u * 1.35, (1 - u) * 6));
            int size = Math.max(1, (int) Math.round(width * taper)) * grid;
            int sx = horizontal ? grid : size, sy = horizontal ? size : grid;
            int x = (int) Math.round((w * .5 + dx * f - sx * .5) / grid) * grid;
            int y = (int) Math.round((h * .5 + dy * f - sy * .5) / grid) * grid;
            if (x + sx <= 0 || x >= w || y + sy <= 0 || y >= h) continue;
            double fade = Math.min(1, (.12 + u * 1.75)) * Math.min(1, (1 - u) * 8);
            int alpha = (int) (opacity * (width > 2 ? 244 : 204) * Math.floor(fade * 5 + dither(n, seed)) / 5);
            if (alpha < 4) continue;
            int rgb = u < .22 ? CYAN : (u > .69 || seed % 5 == 0 ? 0xC5FFF6 : JADE);
            rect(b, mat, x, y, sx, sy, rgb, alpha);
            if (size >= grid * 3 && u > .37)
                rect(b, mat, x + (horizontal ? 0 : sx / 2), y + (horizontal ? sy / 2 : 0), grid, grid, 0xE9FFFA, alpha * 3 / 4);
        }
    }

    private static void rect(BufferBuilder b, Matrix4f mat, int x, int y, int w, int h, int c, int alpha) {
        int r = c >> 16 & 255, g = c >> 8 & 255, blue = c & 255;
        b.vertex(mat, x, y, 0).color(r, g, blue, alpha).endVertex();
        b.vertex(mat, x, y + h, 0).color(r, g, blue, alpha).endVertex();
        b.vertex(mat, x + w, y + h, 0).color(r, g, blue, alpha).endVertex();
        b.vertex(mat, x + w, y, 0).color(r, g, blue, alpha).endVertex();
    }

    static void clear() {
        MARKS.clear();
    }

    static void tick(ClientLevel world) {
        long now = world.getGameTime();
        MARKS.removeIf(m -> m.player.isRemoved() || !BondMove.worn(m.player) || m.player.isInvisible() || now < m.born || now - m.born >= (m.smoke ? SMOKE_LIFE : TRAIL_LIFE));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void sample(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof AbstractClientPlayer p)) return;
        var a = BondMove.current(p);
        var viewer = Minecraft.getInstance().player;
        if (a == null || !BondMove.worn(p) || p.isInvisible() || viewer == null || p.distanceToSqr(viewer) > 64 * 64)
            return;
        Vec3 start = new Vec3(p.xo, p.yo, p.zo), end = p.position();
        double length = start.distanceToSqr(end);
        if (length < .00001 || length > 4 || (a.slide && !p.onGround())) return;
        double yaw = Math.toRadians(a.yaw);
        MARKS.add(new Mark(p, start, end, new Vec3(Math.cos(yaw), 0, Math.sin(yaw)), a.direction, a.slide, p.level().getGameTime(), p.getId() * 199 + a.elapsed * 37, a.elapsed));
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
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || MARKS.isEmpty()) return;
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
            MARKS.sort((a, c) -> Double.compare(c.from.distanceToSqr(camera), a.from.distanceToSqr(camera)));
            for (Mark m : MARKS) {
                if (m.player.level() != mc.level || !BondMove.worn(m.player)) continue;
                float age = mc.level.getGameTime() - m.born + partial;
                if (age < 0 || age >= (m.smoke ? SMOKE_LIFE : TRAIL_LIFE)) continue;
                if (m.from.distanceToSqr(camera) > 64 * 64) continue;
                Vec3 from = m.from.subtract(camera), to = from.lerp(m.to.subtract(camera), Math.min(1F, age));
                if (m.smoke) smoke(b, mat, m, from, to, age, right, up);
                else trail(b, mat, m, from, to, age, right, up);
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


    private record Slice(Vec3 center, Vec3 span, double life) {
    }

    private static Slice slice(Mark m, Vec3 base, Vec3 vertical, double frame, double behind, int lane) {
        double t = Math.min(1, Math.max(0, behind / TRAIL_LIFE));
        double life = 1 - t;
        double fan = Math.sin(Math.PI * Math.pow(t, .76));
        double path = frame - behind;
        double tail = smooth(path / (1.5 + lane * .62));
        double release = smooth((frame - BondMove.DASH_TICKS) / 2);
        double nose = 1 - release * (1 - smooth((BondMove.DASH_TICKS - path) / 1.65));
        double sweep = t * 4.7 - frame * .11;
        double angle = switch (lane) {
            case 0 -> .72 * Math.sin(sweep) + .55;
            case 1 -> 2.55 + t * 2.8 - frame * .08;
            case 2 -> -1.15 - t * 3.9 + frame * .06;
            default -> 3.85 + 1.7 * t + frame * .085;
        };
        double reach = lane == 0 ? .19 : lane == 3 ? .67 : .52;
        double spread = reach * (.27 + .76 * fan + .31 * t) * (.73 + .27 * tail);
        double side = Math.sin(angle) * spread;
        double rise = Math.cos(angle) * spread + .095 * Math.sin(t * 7 + lane * .7) + .12 * t * t;
        Vec3 center = base.add(0, .96, 0).add(m.side.scale(side)).add(vertical.scale(rise));
        double twist = lane == 0 ? .46 * Math.sin(sweep * 1.3) : angle + .20 * Math.cos(sweep * 1.8);
        double half = switch (lane) {
            case 0 -> .235;
            case 1 -> .142;
            case 2 -> .112;
            default -> .059;
        };
        half *= TRAIL_WIDTH * tail * nose * Math.pow(life, .64) * (.92 + .27 * Math.sin(Math.PI * t * 1.65 + lane * .72));
        Vec3 span = vertical.scale(Math.cos(twist) * half).add(m.side.scale(Math.sin(twist) * half));
        return new Slice(center, span, life);
    }

    private static void trail(BufferBuilder b, Matrix4f mat, Mark m, Vec3 from, Vec3 to, float age, Vec3 right, Vec3 up) {
        double emitted = Math.min(1, age);
        if (emitted <= 0) return;
        double frame = m.step + age;
        double finish = 1 - smooth((frame - BondMove.DASH_TICKS) / TRAIL_LIFE);
        Vec3 vertical = m.forward.cross(m.side).normalize();
        int steps = Math.max(1, (int) Math.ceil(m.from.distanceTo(m.to) * 20));
        for (int lane = 3; lane >= 0; lane--) {
            int bands = lane == 0 ? 12 : lane == 3 ? 3 : 6;
            Slice a = slice(m, from, vertical, frame, age, lane);
            for (int i = 0; i < steps && i < emitted * steps; i++) {
                double f = Math.min(emitted, (i + 1.) / steps);
                Slice c = slice(m, from.lerp(to, f / emitted), vertical, frame, age - f, lane);
                int n = m.step * 11 + i + lane * 3;
                double life = (a.life + c.life) * .5;
                if (a.center.lengthSqr() > .17 && c.center.lengthSqr() > .17 && life > .015) {
                    // Cool translucent outside, turquoise body, a narrow mint-white crest.
                    strip(b, mat, a, c, -1.48, 1.48, 0x0CDDCB, (int) (42 * life * finish));
                    for (int row = 0; row < bands; row++) {
                        double lo = 2. * row / bands - 1, hi = 2. * (row + 1) / bands - 1;
                        double edge = Math.abs((lo + hi) * .5);
                        double coverage = life * 1.74 + .17 - edge * edge * .64;
                        float d = dither(n, row + lane);
                        if (coverage < d) continue;
                        double tone = .54 * life + .37 * (lo + 1) * .5 + .21 * (d - .5);
                        int rgb = tone < .29 ? 0x087FA2 : tone < .50 ? 0x09C6CC : tone < .61 ? CYAN : JADE;
                        if (row == bands - 2 && life > .39) rgb = life > .69 ? 0xCFFFF2 : 0x72FFF1;
                        if (row == 0 && lane != 3) rgb = 0x109FA9;
                        if (lane == 0 && row > 2 && row < 6 && life < .63 - .15 * Math.cos(frame * .75 + row)) continue;
                        int alpha = (int) (finish * (.46 + .54 * life) * (row == bands - 2 ? 252 : 212));
                        strip(b, mat, a, c, lo, hi, rgb, alpha);
                    }
                    if ((n + 2 * lane) % 7 == 0) {
                        int seed = m.seed + i * 17 + lane * 103;
                        Vec3 spot = a.center.add(m.side.scale((random(seed) - .5) * .64)).add(vertical.scale((random(seed + 1) - .5) * .66 + .21 * (1 - life)));
                        double r = (.012 + .024 * random(seed + 2)) * Math.sqrt(life);
                        int alpha = (int) (245 * finish * life);
                        pixel(b, mat, spot, right.scale(r), up.scale(r), lane % 2 == 0 ? 0xBDFFF7 : CYAN, alpha);
                        if (random(seed + 3) > .78F) {
                            pixel(b, mat, spot, right.scale(.46 * r), up.scale(2.8 * r), 0xCFFFF5, alpha);
                            pixel(b, mat, spot, right.scale(2 * r), up.scale(.46 * r), 0xCFFFF5, alpha);
                        }
                    }
                }
                a = c;
            }
        }
    }

    private static void strip(BufferBuilder b, Matrix4f mat, Slice a, Slice c, double lo, double hi, int rgb, int alpha) {
        if (alpha < 3) return;
        quad(b, mat, a.center.add(a.span.scale(lo)), c.center.add(c.span.scale(lo)), c.center.add(c.span.scale(hi)), a.center.add(a.span.scale(hi)), rgb, alpha);
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private record Lobe(double x, double y, double z, double radius) {
    }

    private static void smoke(BufferBuilder b, Matrix4f mat, Mark m, Vec3 from, Vec3 to, float age, Vec3 right, Vec3 up) {
        double t = age / SMOKE_LIFE;
        double expand = 1 - Math.pow(1 - t, 3);
        double growth = (.36 + .76 * expand) * (1 - .49 * smooth((t - .62) / .38));
        int sign = (m.step & 1) == 0 ? 1 : -1;
        int k = m.seed;
        double size = SMOKE_SIZE * (.19 + .15 * random(k + 14)) * growth;
        double spin = t * 4.6 + random(k + 8) * 2.1;
        double lateral = .065 + (.16 + .20 * random(k + 3)) * expand + .066 * Math.sin(spin);
        double height = .05 + size * .45 + t * (.29 + .36 * random(k + 1)) + .08 * Math.sin(t * Math.PI);
        Vec3 center = from.lerp(to, .35).add(m.side.scale(sign * lateral)).subtract(m.forward.scale(.06 + expand * (.23 + .18 * random(k + 2)))).add(0, height, 0);
        if (center.lengthSqr() < .12) return;
        double opacity = smooth(age / 1.25) * (1 - smooth((t - .44) / .56));
        if (opacity <= .02) return;
        Vec3 view = right.cross(up);
        int res = center.lengthSqr() > 625 ? 3 : center.lengthSqr() > 144 ? 5 : 8;
        double pitch = size / res;
        Vec3 xAxis = right.scale(pitch), yAxis = up.scale(pitch);
        Vec3 dx = xAxis.scale(.505), dy = yAxis.scale(.505);
        Lobe[] cloud = new Lobe[5];
        cloud[0] = new Lobe(0, 0, 0, .93);
        for (int n = 1; n <= 4; ++n) {
            double turn = spin * .59 + n * 2.4;
            double spread = n == 4 ? 1.12 + .54 * t : .68 + .26 * random(k + 23 * n);
            double r = n == 4 ? .25 + .10 * random(k + 4) : .49 + .24 * random(k + n * 7);
            Vec3 offset = m.side.scale(sign * spread * Math.cos(turn)).add(m.forward.scale(.49 * Math.sin(turn * 1.38))).add(0, spread * .79 * Math.sin(turn), 0);
            cloud[n] = new Lobe(offset.dot(right), offset.dot(up), offset.dot(view), r);
        }
        int limit = res * 2;
        for (int y = -limit; y <= limit; ++y) {
            double py = y / (double) res;
            if (height + py * size * up.y < -.025 && up.y > .9) continue;
            for (int x = -limit; x <= limit; ++x) {
                double px = x / (double) res;
                double z = -10, shade = 0, rim = 0;
                for (Lobe l : cloud) {
                    double sx = px - l.x, sy = py - l.y;
                    double depth2 = l.radius * l.radius - sx * sx - sy * sy;
                    if (depth2 <= 0) continue;
                    double normal = Math.sqrt(depth2);
                    if (l.z + normal <= z) continue;
                    z = l.z + normal;
                    rim = normal / l.radius;
                    shade = (.84 * sy - .33 * sx + .39 * normal) / l.radius + .10 * py;
                }
                if (z < -9) continue;
                float d = dither(x + k, y);
                double cover = 1.28 * opacity + rim * .34 - .23;
                if (cover < d) continue;
                double tone = shade + .19 * (d - .5);
                int rgb = tone > .85 ? 0xFFFFFF : tone > .54 ? 0xF3F5F6 : tone > -.12 ? 0xADB7C0 : 0x818D99;
                if (rim < .25 && tone < .48) rgb = 0x7F8A95;
                int alpha = (int) (opacity * (tone > .54 ? 210 : 148) * (.70 + .30 * rim));
                double px0 = center.x + xAxis.x * x + yAxis.x * y;
                double py0 = center.y + xAxis.y * x + yAxis.y * y;
                double pz0 = center.z + xAxis.z * x + yAxis.z * y;
                tile(b, mat, px0, py0, pz0, dx, dy, rgb, alpha);
            }
        }
    }

    private static void pixel(BufferBuilder b, Matrix4f mat, Vec3 p, Vec3 x, Vec3 y, int rgb, int alpha) {
        tile(b, mat, p.x, p.y, p.z, x, y, rgb, alpha);
    }

    private static void tile(BufferBuilder b, Matrix4f m, double x, double y, double z, Vec3 u, Vec3 v, int rgb, int alpha) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, blue = rgb & 255;
        b.vertex(m, (float) (x - u.x - v.x), (float) (y - u.y - v.y), (float) (z - u.z - v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x + u.x - v.x), (float) (y + u.y - v.y), (float) (z + u.z - v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x + u.x + v.x), (float) (y + u.y + v.y), (float) (z + u.z + v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x - u.x + v.x), (float) (y - u.y + v.y), (float) (z - u.z + v.z)).color(r, g, blue, alpha).endVertex();
    }

    private static void quad(BufferBuilder b, Matrix4f mat, Vec3 a, Vec3 c, Vec3 d, Vec3 e, int rgb, int alpha) {
        vertex(b, mat, a, rgb, alpha);
        vertex(b, mat, c, rgb, alpha);
        vertex(b, mat, d, rgb, alpha);
        vertex(b, mat, e, rgb, alpha);
    }

    private static void vertex(BufferBuilder b, Matrix4f mat, Vec3 p, int rgb, int alpha) {
        b.vertex(mat, (float) p.x, (float) p.y, (float) p.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha).endVertex();
    }
}
