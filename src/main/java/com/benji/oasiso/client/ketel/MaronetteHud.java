package com.benji.oasiso.client.ketel;

import com.benji.oasiso.ModSounds;
import com.benji.oasiso.common.entity.MaronetteEntity;
import com.benji.oasiso.common.queen.DuelNetwork;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.Arrays;
import java.util.Random;

import static com.benji.oasiso.common.entity.MaronetteEntity.*;

@Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT)
public final class MaronetteHud {
    private static final ResourceLocation LINK = icon("gui_chain"), SPACE = icon("space"), DOWN = icon("space_pressed"), HINT = icon("space_hint");
    private static final int TEAR_TIME = 12;
    private static Bind current;

    private static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath("oasiso", "textures/gui/" + name + ".png");
    }

    private record Strand(double x, double y, double endX, double endY, int start, int end) {
    }

    private static final class Bind {
        final MaronetteEntity boss;
        final long start;
        final Strand[] lines = new Strand[CHAIN_COUNT];
        final double[] torn = new double[CHAIN_COUNT];
        long pressed = -1000;
        int taps, broken;
        double previous = -1;

        Bind(MaronetteEntity boss) {
            this.boss = boss;
            start = boss.bindStart();
            Random rng = new Random(start ^ boss.getUUID().getLeastSignificantBits());
            Arrays.fill(torn, Double.POSITIVE_INFINITY);
            // Pick one end on each diagonal. Both heads meet at screen center.
            double x = rng.nextBoolean() ? 1 : 0, y = rng.nextBoolean() ? 1 : 0;
            lines[0] = new Strand(x, y, 1 - x, 1 - y, 0, 8);
            lines[1] = rng.nextBoolean() ? new Strand(1 - x, y, x, 1 - y, 0, 8) : new Strand(x, 1 - y, 1 - x, y, 0, 8);
            int edge = rng.nextInt(4);
            for (int i = 2; i < CHAIN_COUNT; i++) {
                double a = .08 + .84 * rng.nextDouble(), b = .08 + .84 * rng.nextDouble();
                int side = (edge + i) % 4;
                double s = side < 2 ? 0 : 1;
                int end = BUILD_TICKS - 2 * (CHAIN_COUNT - 1 - i);
                lines[i] = (side & 1) == 0 ? new Strand(s, a, 1 - s, b, end - 8, end) : new Strand(a, s, b, 1 - s, end - 8, end);
            }
        }

        boolean held() {
            var p = Minecraft.getInstance().player;
            return p != null && boss.action() == BOUND && boss.bindStart() == start && boss.victimId() == p.getId() && boss.isAlive() && !boss.isRemoved();
        }

        double age(float partial) {
            return boss.level().getGameTime() - start + (double) partial;
        }
    }

    public static void watch(MaronetteEntity boss) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.getId() != boss.victimId() || mc.level != boss.level()) return;
        if (current == null || current.boss != boss || current.start != boss.bindStart()) current = new Bind(boss);
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) current = null;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Bind v = current;
        var mc = Minecraft.getInstance();
        if (v == null || e.phase != TickEvent.Phase.END) return;
        if (mc.player == null || !mc.player.isAlive() || mc.level != v.boss.level() || !v.boss.isAlive() || v.boss.isRemoved()) {
            current = null;
            return;
        }
        if (mc.isPaused()) return;
        double now = v.age(0);
        if (v.held()) {
            mc.player.setDeltaMovement(Vec3.ZERO);
            mc.player.fallDistance = 0;
            for (int i = 0; i < CHAIN_COUNT; i++) {
                Strand s = v.lines[i];
                if (v.previous < s.start && now >= s.start && now < s.end)
                    mc.player.playSound(ModSounds.CHAIN_BUILD.get(), .65F, .93F + i * .06F);
                if (v.previous < s.end && now >= s.end && now < s.end + 4)
                    mc.player.playSound(ModSounds.CHAIN_COMP.get(), .55F, 1F + i * .045F);
            }
            v.previous = now;
        } else if (v.boss.action() != SNAP || v.boss.broken() != CHAIN_COUNT) {
            current = null;
            return;
        }
        while (v.broken < v.boss.broken() && v.broken < CHAIN_COUNT) v.torn[v.broken++] = now;
        if (now - v.torn[CHAIN_COUNT - 1] >= TEAR_TIME) current = null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void input(MovementInputUpdateEvent e) {
        if (current == null || !current.held() || e.getEntity() != Minecraft.getInstance().player) return;
        var in = e.getInput();
        in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
        in.forwardImpulse = in.leftImpulse = 0;
        e.getEntity().setSprinting(false);
    }

    @SubscribeEvent
    public static void key(InputEvent.Key e) {
        Bind v = current;
        var mc = Minecraft.getInstance();
        if (v == null || !v.held() || v.age(0) < BUILD_TICKS || mc.screen != null || !mc.isWindowActive() || e.getKey() != GLFW.GLFW_KEY_SPACE || e.getAction() != GLFW.GLFW_PRESS)
            return;
        v.pressed = Util.getMillis();
        v.taps++;
        DuelNetwork.chainTap(v.boss.getId(), v.start);
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post e) {
        Bind v = current;
        var mc = Minecraft.getInstance();
        if (v == null || mc.player == null || mc.options.hideGui || mc.level != v.boss.level()) return;
        GuiGraphics g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        double now = v.age(e.getPartialTick());
        g.flush();
        var shader = RenderSystem.getShader();
        int texture = RenderSystem.getShaderTexture(0);
        float[] tint = RenderSystem.getShaderColor().clone();
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST), blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        int sr = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dr = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int sa = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), da = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.disableDepthTest();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, LINK);
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            for (int i = 0; i < CHAIN_COUNT; i++)
                drawLine(b, g.pose().last().pose(), w, h, v.lines[i], i, now, now - v.torn[i]);
            BufferUploader.drawWithShader(b.end());
        } finally {
            if (depth) RenderSystem.enableDepthTest();
            if (cull) RenderSystem.enableCull();
            if (!blend) RenderSystem.disableBlend();
            RenderSystem.blendFuncSeparate(sr, dr, sa, da);
            RenderSystem.setShaderTexture(0, texture);
            RenderSystem.setShaderColor(tint[0], tint[1], tint[2], tint[3]);
            if (shader != null) RenderSystem.setShader(() -> shader);
        }
        if (v.held() && now >= BUILD_TICKS) {
            long ms = Util.getMillis() - v.pressed;
            double kick = Math.max(0, 1 - ms / 160.);
            int size = 32 + (int) Math.round(kick * 9);
            int x = (w - size) / 2 + (int) Math.round(kick * 2.6 * Math.cos(ms * .16 + v.taps));
            int y = (h - size) / 2 + (int) Math.round(kick * 2 * Math.sin(ms * .23));
            boolean hint = ((int) (now - BUILD_TICKS) / 20 & 1) == 1;
            g.blit(ms < 145 ? DOWN : hint ? HINT : SPACE, x, y, size, size, 0F, 0F, 16, 16, 16, 16);
        }
    }

    private static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static void drawLine(BufferBuilder out, Matrix4f mat, int w, int h, Strand s, int index, double now, double torn) {
        if (now <= s.start || torn >= TEAR_TIME) return;
        double dx = (s.endX - s.x) * w, dy = (s.endY - s.y) * h;
        double length = Math.hypot(dx, dy);
        double nx = -dy / length, ny = dx / length;
        int links = 2 * Math.max(3, (int) Math.round(length / (2 * Math.max(23, h * .092))));
        double width = length / links * 9 / 33;
        double progress = ease((now - s.start) / (s.end - s.start));
        double settle = Math.max(0, now - s.end);
        double release = torn < 0 ? 0 : ease(torn / TEAR_TIME);
        double phase = now * .36 + index * 2.3;
        for (int half = 0; half < 2; half++) {
            int first = half * links / 2;
            if (progress * links <= first) break;
            double side = half == 0 ? -1 : 1;
            double px = 0, py = 0;
            for (int j = first; j <= first + links / 2; j++) {
                double u = Math.min(progress, (double) j / links);
                double pull = 1 - Math.abs(2 * u - 1);
                double wave = .17 * Math.sin(phase - u * 5) + .65 * Math.sin(settle * .88) * Math.exp(-settle * .19) + (1 - progress) * Math.sin(phase - u * 8);
                double bend = width * Math.sin(Math.PI * u) * wave;
                if (torn >= 0) {
                    double time = torn / TEAR_TIME;
                    bend += width * side * pull * 3.4 * Math.sin(time * Math.PI) * Math.sin(time * 9 - 2 * pull);
                }
                double along = u + side * .78 * release;
                double x = s.x * w + dx * along + nx * bend;
                double y = s.y * h + dy * along + ny * bend + width * pull * (1.2 * (1 - progress) + 2.6 * release);
                if (j > first) {
                    float uv = (float) Math.min(1, progress * links - j + 1);
                    point(out, mat, px - nx * width, py - ny * width, 0, 0);
                    point(out, mat, x - nx * width, y - ny * width, uv, 0);
                    point(out, mat, x + nx * width, y + ny * width, uv, 1);
                    point(out, mat, px + nx * width, py + ny * width, 0, 1);
                }
                px = x;
                py = y;
                if (u >= progress) break;
            }
        }
    }

    private static void point(BufferBuilder out, Matrix4f m, double x, double y, float u, float v) {
        out.vertex(m, (float) x, (float) y, 0).uv(u, v).endVertex();
    }
}
