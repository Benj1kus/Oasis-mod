package com.benji.oasiso.client.queen;

import com.benji.oasiso.common.queen.QueenNetwork;
import com.benji.oasiso.common.queen.QueenSand;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT)
public final class QueenClient {
    private static final float DEPTH = .90F;
    private static final Map<Integer, Hold> HELD = new HashMap<>();
    private static final ResourceLocation SPACE = icon("space"), HINT = icon("space_hint"), DOWN = icon("space_pressed");
    private static long lastPress = -1000;
    private static int taps;

    private record Hold(int token, long started) {
    }

    private static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath("oasiso", "textures/gui/" + name + ".png");
    }

    public static void state(int id, int token, boolean active) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Hold old = HELD.get(id);
        if (active) {
            if (old != null && old.token == token) return;
            HELD.put(id, new Hold(token, mc.level.getGameTime()));
            if (mc.player != null && mc.player.getId() == id) {
                taps = 0;
                lastPress = -1000;
            }
        } else {
            if (old == null || old.token != token) return;
            HELD.remove(id);
        }
        if (mc.level.getEntity(id) instanceof AbstractClientPlayer player) {
            if (active) player.setDeltaMovement(Vec3.ZERO);
            player.refreshDimensions();
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent e) {
        if (e.getEntity() instanceof AbstractClientPlayer p) HELD.remove(p.getId());
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) {
        if (e.getLevel().isClientSide()) {
            HELD.clear();
            lastPress = -1000;
            taps = 0;
            QueenWave.clear();
        }
    }

    @SubscribeEvent
    public static void key(InputEvent.Key e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !mc.isWindowActive() || e.getKey() != GLFW.GLFW_KEY_SPACE || e.getAction() != GLFW.GLFW_PRESS)
            return;
        Hold h = HELD.get(mc.player.getId());
        if (h == null || taps >= QueenSand.PRESSES) return;
        lastPress = Util.getMillis();
        taps++;
        QueenNetwork.press(h.token);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void input(MovementInputUpdateEvent e) {
        if (!HELD.containsKey(e.getEntity().getId())) return;
        var in = e.getInput();
        in.left = in.right = in.up = in.down = in.shiftKeyDown = in.jumping = false;
        in.leftImpulse = in.forwardImpulse = 0;
        e.getEntity().setSprinting(false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.player instanceof AbstractClientPlayer p && HELD.containsKey(p.getId())) {
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0;
        }
    }

    @SuppressWarnings("removal")
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void eye(EntityEvent.Size e) {
        if (e.getEntity() instanceof AbstractClientPlayer p && HELD.containsKey(p.getId()))
            e.setNewEyeHeight(Math.max(.3F, e.getNewEyeHeight() - DEPTH));
    }

    private static float sink(RenderPlayerEvent e) {
        var p = e.getEntity();
        Hold h = HELD.get(p.getId());
        if (h == null) return 0;
        float t = Math.min(1, (p.level().getGameTime() - h.started + e.getPartialTick()) / 6F);
        return DEPTH * t * t * (3 - 2 * t);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void pre(RenderPlayerEvent.Pre e) {
        if (HELD.containsKey(e.getEntity().getId())) e.getPoseStack().translate(0, -sink(e), 0);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void post(RenderPlayerEvent.Post e) {
        if (HELD.containsKey(e.getEntity().getId())) e.getPoseStack().translate(0, sink(e), 0);
    }

    @Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Hud {
        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("queen_space", (gui, g, partial, w, h) -> draw(g, w, h));
        }
    }

    private static void draw(GuiGraphics g, int w, int h) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        Hold hold = HELD.get(mc.player.getId());
        long age = Util.getMillis() - lastPress;
        if (hold == null && (taps < QueenSand.PRESSES || age >= 145)) return;
        double kick = Math.max(0, 1 - age / 160.);
        int size = 32 + (int) Math.round(kick * 9);
        int x = (w - size) / 2 + (int) Math.round(kick * 2.6 * Math.cos(age * .16 + taps));
        int y = (h - size) / 2 + (int) Math.round(kick * 2 * Math.sin(age * .23));
        boolean hint = hold != null && ((mc.level.getGameTime() - hold.started) / 20 & 1) == 1;
        ResourceLocation sprite = age < 145 ? DOWN : hint ? HINT : SPACE;
        g.blit(sprite, x, y, size, size, 0F, 0F, 16, 16, 16, 16);
    }
}
