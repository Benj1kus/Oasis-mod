package com.benji.oasiso.client.ketel;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.MaronetteWatch;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class SpyglassHud {
    private static final ResourceLocation HINT = icon("need_spyglass");
    private static final ResourceLocation[] PROGRESS = new ResourceLocation[8];
    private static final int FADE = 12;
    private static long hintUntil, fadeUntil;
    private static int frame;

    static {
        for (int i = 0; i < PROGRESS.length; i++) PROGRESS[i] = icon("watch_progress" + (i + 1));
    }

    private static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/misc/" + name + ".png");
    }

    public static void receive(int value) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        if (value == MaronetteWatch.HINT) {
            hintUntil = now + 60 + FADE;
        } else if (value == MaronetteWatch.COMPLETE) {
            frame = 8;
            hintUntil = 0;
            fadeUntil = now + FADE;
        } else if (value >= 0 && value <= 8) {
            frame = value;
            fadeUntil = 0;
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) {
        if (e.getLevel().isClientSide()) clear();
    }

    private static void clear() {
        frame = 0;
        hintUntil = fadeUntil = 0;
    }

    private static float fade(double remaining) {
        float f = (float) Math.max(0, Math.min(1, remaining / FADE));
        return f * f * (3 - 2 * f);
    }

    @SubscribeEvent
    public static void draw(RenderGuiEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !mc.player.isAlive()) {
            clear();
            return;
        }
        if (mc.options.hideGui || (frame == 0 && hintUntil == 0)) return;
        double now = mc.level.getGameTime() + (double) e.getPartialTick();
        if (hintUntil <= now) hintUntil = 0;
        if (fadeUntil > 0 && fadeUntil <= now) {
            frame = 0;
            fadeUntil = 0;
        }
        if (frame == 0 && hintUntil == 0) return;
        GuiGraphics g = e.getGuiGraphics();
        int center = g.guiWidth() / 2, y = g.guiHeight() - 62;
        float[] tint = RenderSystem.getShaderColor().clone();
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        int sr = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dr = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int sa = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), da = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if (frame > 0) {
                RenderSystem.setShaderColor(1, 1, 1, fadeUntil == 0 ? 1 : fade(fadeUntil - now));
                g.blit(PROGRESS[frame - 1], center - 28, y - 16, 56, 16, 0F, 0F, 28, 8, 28, 8);
                y -= 20;
            }
            if (hintUntil > 0) {
                RenderSystem.setShaderColor(1, 1, 1, fade(hintUntil - now));
                g.blit(HINT, center - 16, y - 32, 32, 32, 0F, 0F, 16, 16, 16, 16);
            }
        } finally {
            RenderSystem.setShaderColor(tint[0], tint[1], tint[2], tint[3]);
            RenderSystem.blendFuncSeparate(sr, dr, sa, da);
            if (!blend) RenderSystem.disableBlend();
        }
    }
}
