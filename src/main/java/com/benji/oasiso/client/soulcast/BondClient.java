package com.benji.oasiso.client.soulcast;

import com.benji.oasiso.common.soulcast.BondMove;
import com.benji.oasiso.common.soulcast.BondNetwork;
import com.benji.oasiso.mixin.client.BondCameraAccess;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT)
public final class BondClient {
    private static final long DOUBLE_SHIFT_MS = 300L;
    private static long firstShift = -1;
    private static ClientLevel world;
    private static final Map<UUID, SoulPlayerVisual> MODELS = new HashMap<>();
    private static final MultiBufferSource.BufferSource BODY = MultiBufferSource.immediate(new BufferBuilder(32768));

    private BondClient() {
    }

    private static void checkWorld() {
        var mc = Minecraft.getInstance();
        if (world != mc.level || mc.player == null) {
            world = mc.level;
            MODELS.clear();
            BondEffects.clear();
            firstShift = -1;
        }
    }

    public static void receive(BondNetwork.State msg) {
        checkWorld();
        if (world == null) return;
        var p = world.getPlayerByUUID(msg.id());
        if (p == null) return;
        BondMove.receive(p, msg.active(), msg.slide(), msg.yaw(), msg.pitch(), msg.token(), msg.elapsed());
    }

    @SubscribeEvent
    public static void key(InputEvent.Key event) {
        if (event.getAction() != GLFW.GLFW_PRESS) return; // no key repeats
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (mc.screen != null || !mc.isWindowActive() || mc.getCameraEntity() != p || !BondMove.available(p) || BondMove.current(p) != null) {
            firstShift = -1;
            return;
        }
        int key = event.getKey();
        if (key == GLFW.GLFW_KEY_LEFT_SHIFT || key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            long now = Util.getMillis();
            if (firstShift >= 0 && now - firstShift <= DOUBLE_SHIFT_MS) {
                firstShift = -1;
                BondNetwork.request(false);
            } else firstShift = now;
        } else if ((key == GLFW.GLFW_KEY_LEFT_CONTROL || key == GLFW.GLFW_KEY_RIGHT_CONTROL) && p.isSprinting() && p.onGround()) {
            firstShift = -1;
            BondNetwork.request(true);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        checkWorld();
        var mc = Minecraft.getInstance();
        if (world == null || mc.player == null) return;
        if (!BondMove.worn(mc.player) || mc.screen != null) firstShift = -1;
        if (mc.isPaused()) return;
        MODELS.values().removeIf(a -> a.player.isRemoved() || BondMove.current(a.player) != a.move);
        BondEffects.tick(world);
    }

    @SubscribeEvent
    public static void input(MovementInputUpdateEvent e) {
        var p = e.getEntity();
        if (p != Minecraft.getInstance().player) return;
        var a = BondMove.current(p);
        if (a == null || !BondMove.worn(p)) return;
        var input = e.getInput();
        input.forwardImpulse = input.leftImpulse = 0;
        input.jumping = input.shiftKeyDown = false;
        p.setDeltaMovement(a.velocity(p));
    }

    private static SoulPlayerVisual model(AbstractClientPlayer p) {
        if (p == null) return null;
        var a = BondMove.current(p);
        if (a == null || !BondMove.worn(p)) return null;
        SoulPlayerVisual v = MODELS.get(p.getUUID());
        if (v == null || v.move != a) {
            v = new SoulPlayerVisual(p, a);
            MODELS.put(p.getUUID(), v);
        }
        return v;
    }

    static boolean firstPerson(Minecraft mc) {
        return mc.player != null && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    @SubscribeEvent
    public static void player(RenderPlayerEvent.Pre e) {
        if (!(e.getEntity() instanceof AbstractClientPlayer p) || p.isInvisible()) return;
        SoulPlayerVisual v = model(p);
        if (v == null) return;
        e.setCanceled(true);
        v.draw(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), false);
    }

    @SubscribeEvent
    public static void hands(RenderHandEvent e) {
        var mc = Minecraft.getInstance();
        if (firstPerson(mc) && model(mc.player) != null) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void body(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        if (!firstPerson(mc) || mc.player.isInvisible()) return;
        var v = model(mc.player);
        if (v == null) return;
        var pos = mc.player.getPosition(e.getPartialTick()).subtract(e.getCamera().getPosition());
        var pose = e.getPoseStack();
        pose.pushPose();
        try {
            pose.translate(pos.x, pos.y, pos.z);
            v.draw(pose, BODY, LevelRenderer.getLightColor(mc.level, mc.player.blockPosition()), true);
            BODY.endBatch();
        } finally {
            pose.popPose();
        }
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        var mc = Minecraft.getInstance();
        if (!firstPerson(mc) || e.getCamera().getEntity() != mc.player) return;
        var v = model(mc.player);
        if (v == null) return;
        var head = v.head();
        var eye = head.transformPosition(new Vector3f(0, 27.648F / 16F, 0));
        var forward = head.transformDirection(new Vector3f(0, 0, -1)).normalize();
        var up = head.transformDirection(new Vector3f(0, 1, 0)).normalize();
        float blend = v.blend();
        Vec3 body = mc.player.getPosition((float) e.getPartialTick());
        Vec3 anchor = body.add(0, mc.player.getEyeHeight(), 0);
        Vec3 target = e.getCamera().getPosition().lerp(body.add(eye.x, eye.y, eye.z), blend);
        // Don't push the lens through a wall or into the ceiling of a crawlspace.
        var hit = mc.level.clip(new ClipContext(anchor, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() != HitResult.Type.MISS) target = hit.getLocation().lerp(anchor, .12);
        float headYaw = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));
        float headPitch = (float) Math.toDegrees(-Math.asin(Mth.clamp(forward.y, -1F, 1F)));
        float yaw = Mth.rotLerp(blend, e.getYaw(), headYaw);
        float pitch = Mth.lerp(blend, e.getPitch(), headPitch);
        double yr = Math.toRadians(headYaw);
        float roll = (float) Math.toDegrees(Math.atan2(-up.x * Math.cos(yr) - up.z * Math.sin(yr), up.y));
        var access = (BondCameraAccess) (Object) e.getCamera();
        access.oasiso$bondPosition(target.x, target.y, target.z);
        access.oasiso$bondRotation(yaw, pitch);
        e.setYaw(yaw);
        e.setPitch(pitch);
        e.setRoll(e.getRoll() + roll * blend);
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        var mc = Minecraft.getInstance();
        if (!firstPerson(mc) || !e.usedConfiguredFov()) return;
        var a = BondMove.current(mc.player);
        if (a != null && !a.slide && BondMove.worn(mc.player))
            e.setFOV(e.getFOV() + 9 * BondEffects.pulse(a, (float) e.getPartialTick()));
    }
}
