package com.benji.oasiso.client.glass;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import java.util.*;

import static com.benji.oasiso.client.glass.GlassArt.*;

final class GlassIcons {
    private static final int TILE = 32, SIDE = 256;
    private final int[][] icons = new int[41][TILE * TILE];
    final int[][] colors = new int[41][];

    GlassIcons(GuiGraphics main, ItemStack[] stacks) {
        Minecraft mc = Minecraft.getInstance();
        main.flush();
        var projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorting = RenderSystem.getVertexSorting();
        var shader = RenderSystem.getShader();
        var mv = RenderSystem.getModelViewStack();
        var target = new TextureTarget(SIDE, SIDE, true, Minecraft.ON_OSX);
        mv.pushPose();
        try (NativeImage image = new NativeImage(SIDE, SIDE, false)) {
            target.setClearColor(0, 0, 0, 0);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, SIDE, SIDE, 0, 1000, 21000), VertexSorting.ORTHOGRAPHIC_Z);
            mv.setIdentity();
            mv.translate(0, 0, -11000);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            GuiGraphics g = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
            g.pose().scale(2, 2, 1);
            for (int i = 0; i < stacks.length; i++) {
                if (stacks[i].isEmpty()) continue;
                g.renderItem(stacks[i], i % 8 * 16, i / 8 * 16);
                g.flush();
            }
            RenderSystem.bindTexture(target.getColorTextureId());
            image.downloadTexture(0, false);
            Random random = new Random();
            for (int i = 0; i < stacks.length; i++) {
                List<Integer> samples = new ArrayList<>();
                for (int k = 0; k < TILE * TILE; k++) {
                    int abgr = image.getPixelRGBA(i % 8 * TILE + k % TILE, SIDE - 1 - i / 8 * TILE - k / TILE);
                    if ((abgr >>> 24) < 45) continue;
                    int rgb = 0xff000000 | (abgr & 255) << 16 | (abgr & 0xff00) | ((abgr >>> 16) & 255);
                    icons[i][k] = rgb;
                    if (!samples.contains(rgb)) samples.add(rgb);
                }
                if (samples.isEmpty()) {
                    colors[i] = NEUTRAL;
                    continue;
                }
                Collections.shuffle(samples, random);
                colors[i] = new int[3];
                for (int j = 0; j < 3; j++) colors[i][j] = samples.get(j % samples.size());
            }
        } finally {
            mv.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            target.destroyBuffers();
            mc.getMainRenderTarget().bindWrite(true);
            if (shader != null) RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    void draw(GlassArt art, int slot, int cx, int cy, int size, int border, boolean dim) {
        if (slot < 0 || size < 1) return;
        for (int pass = border > 0 ? 0 : 1; pass <= 1; pass++) {
            for (int y = 0; y < size; y++)
                for (int x = 0; x < size; x++) {
                    int u = (2 * x + 1) * TILE / (2 * size), v = (2 * y + 1) * TILE / (2 * size);
                    int color = icons[slot][u + v * TILE];
                    if (color == 0) continue;
                    int px = cx + x - size / 2, py = cy + y - size / 2;
                    if (pass == 0) art.disk(px, py, border, ITEM_OUTLINE);
                    else art.dot(px, py, dim ? mix(color, INK, .73) : color);
                }
        }
    }
}
