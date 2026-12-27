package com.benji.oasiso.client.soulcast;

import com.benji.oasiso.common.entity.ScarabQueenEntity;
import com.benji.oasiso.common.entity.RalseiaEntity;
import net.minecraft.world.entity.monster.Monster;
import software.bernie.geckolib.event.GeoRenderEvent;
import com.benji.oasiso.common.queen.DuelNetwork;
import com.benji.oasiso.common.queen.QueenDuel;
import com.benji.oasiso.mixin.client.BondCameraAccess;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

import static com.benji.oasiso.common.queen.QueenDuel.Phase.*;

@Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT)
public final class QueenDuelClient {
    private static final Map<Integer, View> VIEWS = new HashMap<>();
    private static final MultiBufferSource.BufferSource BODY = MultiBufferSource.immediateWithBuffers(Map.of(RenderType.armorGlint(), new BufferBuilder(8192), RenderType.armorEntityGlint(), new BufferBuilder(8192)), new BufferBuilder(32768));
    private static final ResourceLocation SPACE = icon("space"), HINT = icon("space_hint"), DOWN = icon("space_pressed");
    private static final double ASPECT = 16D / 9, FOV = 70;
    private static long fadeAt = -100;

    private static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath("oasiso", "textures/gui/" + name + ".png");
    }

    private static float ease(float f) {
        float t = Mth.clamp(f, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static final float SUCCESS_SHAKE = 1.0F;
    private static final float FAILURE_SHAKE = 1.16F;
    private static final float LOSS_HIT = 8F;
    private static final float SHAKE_TICKS = 7F;

    private static final class View {
        double impactAt = Double.NaN;
        final int token, queen;
        final long start;
        final float yaw;
        long since, pressed = -1000;
        int taps;
        QueenDuel.Phase phase;
        SoulPlayerVisual visual;
        Matrix4f bone;

        View(DuelNetwork.Scene m, long now) {
            token = m.token();
            queen = m.queen();
            yaw = m.yaw();
            start = now - m.age() - (m.phase() == FLIGHT ? 0 : 6);
        }

        float age() {
            var mc = Minecraft.getInstance();
            return mc.level.getGameTime() - since + mc.getFrameTime();
        }

        boolean ralseia() {
            var level = Minecraft.getInstance().level;
            return level != null && level.getEntity(queen) instanceof RalseiaEntity;
        }

        float release() {
            if (phase != SUCCESS && phase != FAILURE) return 0;
            int duration = ralseia() ? (phase == SUCCESS ? QueenDuel.RALSEIA_WIN : QueenDuel.RALSEIA_LOSS)
                    : (phase == SUCCESS ? QueenDuel.WIN_TICKS : QueenDuel.LOSS_TICKS);
            return ease((age() - duration) / QueenDuel.CAMERA_OUT);
        }

        float lens() {
            return switch (phase) {
                case MASH -> ease(age() / QueenDuel.CAMERA_IN);
                case SUCCESS, FAILURE -> 1;
                default -> 0;
            };
        }

        boolean hideLocalBody() {
            if (ralseia()) return BondClient.firstPerson(Minecraft.getInstance()) || lens() > 0;
            return phase == MASH || phase == SUCCESS || phase == FAILURE;
        }

        boolean prompt() {
            return phase == MASH && age() >= QueenDuel.CAMERA_IN && age() < QueenDuel.CAMERA_IN + QueenDuel.WINDOW;
        }

        SoulPlayerVisual model(AbstractClientPlayer p) {
            if (visual == null || visual.player != p) visual = SoulPlayerVisual.fallen(p, start, yaw);
            visual.recovery = release();
            return visual;
        }
    }

    public static void receive(DuelNetwork.Scene m) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        View v = VIEWS.get(m.player());
        if (m.phase() == END) {
            if (v == null || v.token != m.token()) return;
            if (v == local() && (v.phase == FAILURE || (v.ralseia() && v.phase == SUCCESS))) fadeAt = now;
            VIEWS.remove(m.player());
            return;
        }
        if (v == null || v.token != m.token()) {
            v = new View(m, now);
            VIEWS.put(m.player(), v);
        }
        if ((m.phase() == SUCCESS || m.phase() == FAILURE) && v == local() && Double.isNaN(v.impactAt))
            v.impactAt = now + (double) mc.getFrameTime() - m.age() + (v.ralseia()
                    ? (m.phase() == FAILURE ? QueenDuel.RALSEIA_LOSS_HIT : QueenDuel.RALSEIA_WIN_HIT)
                    : (m.phase() == FAILURE ? LOSS_HIT : 0));
        v.phase = m.phase();
        v.since = now - m.age();
    }

    private static View local() {
        var p = Minecraft.getInstance().player;
        return p == null ? null : VIEWS.get(p.getId());
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) {
        if (e.getLevel().isClientSide()) {
            VIEWS.clear();
            fadeAt = -100;
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent e) {
        if (!e.getLevel().isClientSide()) return;
        if (e.getEntity() instanceof AbstractClientPlayer p) VIEWS.remove(p.getId());
        if (e.getEntity() instanceof ScarabQueenEntity || e.getEntity() instanceof RalseiaEntity)
            VIEWS.values().removeIf(v -> v.queen == e.getEntity().getId());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || VIEWS.isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) {
            VIEWS.clear();
            return;
        }
        VIEWS.entrySet().removeIf(entry -> entry.getValue().age() > 170 || (mc.level.getEntity(entry.getKey()) instanceof AbstractClientPlayer p && !p.isAlive()));
        var v = local();
        if (v != null && v.phase != FLIGHT) mc.player.setDeltaMovement(Vec3.ZERO);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void input(MovementInputUpdateEvent e) {
        View v = local();
        if (v == null || e.getEntity() != Minecraft.getInstance().player) return;
        var in = e.getInput();
        in.up = in.down = in.right = in.left = in.jumping = in.shiftKeyDown = false;
        in.forwardImpulse = in.leftImpulse = 0;
        e.getEntity().setSprinting(false);
        if (v.phase != FLIGHT) e.getEntity().setDeltaMovement(Vec3.ZERO);
    }

    @SubscribeEvent
    public static void interact(InputEvent.InteractionKeyMappingTriggered e) {
        if (local() != null) {
            e.setSwingHand(false);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void key(InputEvent.Key e) {
        View v = local();
        var mc = Minecraft.getInstance();
        if (v == null || !v.prompt() || mc.screen != null || !mc.isWindowActive() || e.getKey() != GLFW.GLFW_KEY_SPACE || e.getAction() != GLFW.GLFW_PRESS)
            return;
        v.pressed = Util.getMillis();
        v.taps++;
        DuelNetwork.tap(v.token);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void player(RenderPlayerEvent.Pre e) {
        if (!(e.getEntity() instanceof AbstractClientPlayer p) || p.isInvisible()) return;
        View v = VIEWS.get(p.getId());
        if (v == null) return;
        e.setCanceled(true);
        if (p == Minecraft.getInstance().player && v.hideLocalBody()) return;
        boolean near = p == Minecraft.getInstance().player;
        v.model(p).draw(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), near);
    }

    @SubscribeEvent
    public static void hands(RenderHandEvent e) {
        if (local() != null) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void body(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        View v = local();
        if (v == null || v.hideLocalBody() || !BondClient.firstPerson(mc) || mc.player.isInvisible()) return;
        var pos = mc.player.getPosition(e.getPartialTick()).subtract(e.getCamera().getPosition());
        var pose = e.getPoseStack();
        pose.pushPose();
        try {
            pose.translate(pos.x, pos.y, pos.z);
            v.model(mc.player).draw(pose, BODY, LevelRenderer.getLightColor(mc.level, mc.player.blockPosition()), true);
            BODY.endBatch();
        } finally {
            pose.popPose();
        }
    }

    @SubscribeEvent
    public static void captureRalseia(GeoRenderEvent.Entity.Post e) {
        if (e.getEntity() instanceof RalseiaEntity r && local() != null)
            e.getModel().getBone("camera").ifPresent(bone -> capture(r, bone));
    }

    public static void capture(Monster queen, GeoBone bone) {
        View v = local();
        if (v == null || v.queen != queen.getId() || v.lens() == 0 || v.release() > 0) return;
        if (!v.ralseia() && v.phase == MASH && v.age() < 4) return;
        PoseStack pose = new PoseStack();
        SoulPlayerVisual.applyParents(pose, bone);
        RenderUtils.translateToPivotPoint(pose, bone);
        v.bone = new Matrix4f(pose.last().pose());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        var mc = Minecraft.getInstance();
        View v = local();
        if (v == null || e.getCamera().getEntity() != mc.player) return;
        float partial = (float) e.getPartialTick();
        var model = v.model(mc.player);
        var mat = model.head();
        var eye = mat.transformPosition(new Vector3f(0, 27.648F / 16F, 0));
        var forward = mat.transformDirection(new Vector3f(0, 0, -1)).normalize();
        var up = mat.transformDirection(new Vector3f(0, 1, 0)).normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));
        float pitch = (float) Math.toDegrees(-Math.asin(Mth.clamp(forward.y, -1F, 1F)));
        double y = Math.toRadians(yaw);
        float roll = (float) Math.toDegrees(Math.atan2(-up.x * Math.cos(y) - up.z * Math.sin(y), up.y));
        Vec3 body = mc.player.getPosition(partial);
        Vec3 view = body.add(eye.x, Math.max(.16, eye.y), eye.z);
        float mount = v.lens();
        if (mount > 0 && mc.level.getEntity(v.queen) instanceof Monster queen) {
            float heading = Mth.rotLerp(partial, queen.yRotO, queen.getYRot());
            Vec3 base = queen.getPosition(partial);
            Matrix4f track = new Matrix4f().rotateY((180 - heading) * Mth.DEG_TO_RAD);
            if (v.bone == null && v.ralseia())
                track.translate(5F/16, 3F/16, -30F/16).rotateZYX(10*Mth.DEG_TO_RAD, -Mth.PI, 57*Mth.DEG_TO_RAD);
            else if (v.bone == null) track.translate(0, 0, -60F / 16).rotateY(-Mth.PI).rotateX(40 * Mth.DEG_TO_RAD);
            else track.mul(v.bone);
            var offset = track.transformPosition(new Vector3f());
            var look = track.transformDirection(new Vector3f(0, 0, -1)).normalize();
            var vertical = track.transformDirection(new Vector3f(0, 1, 0)).normalize();
            Vec3 lens = base.add(offset.x, offset.y, offset.z);
            lens = new Vec3(lens.x, Math.max(lens.y, Math.max(base.y, body.y) + .14), lens.z);
            float mountYaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
            float mountPitch = (float) Math.toDegrees(-Math.asin(Mth.clamp(look.y, -1F, 1F)));
            double radians = Math.toRadians(mountYaw);
            Vector3f right = new Vector3f((float) Math.cos(radians), 0, (float) Math.sin(radians));
            float mountRoll = (float) Math.toDegrees(Math.atan2(vertical.dot(right), vertical.dot(new Vector3f(look).cross(right).normalize())));
            view = view.lerp(lens, mount);
            yaw = Mth.rotLerp(mount, yaw, mountYaw);
            pitch = Mth.lerp(mount, pitch, mountPitch);
            roll = Mth.rotLerp(mount, roll, mountRoll);
        }
        Vec3 anchor = body.add(0, mc.player.getEyeHeight(), 0);
        var hit = mc.level.clip(new ClipContext(anchor, view, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() != HitResult.Type.MISS) view = hit.getLocation().lerp(anchor, .09);
        float blend = ease((float) model.age() / 4F) * (1 - v.release());
        Vec3 pos = e.getCamera().getPosition().lerp(view, blend);
        yaw = Mth.rotLerp(blend, e.getYaw(), yaw);
        pitch = Mth.lerp(blend, e.getPitch(), pitch);
        if ((v.phase == SUCCESS || v.phase == FAILURE) && !Double.isNaN(v.impactAt)) {
            double t = mc.level.getGameTime() + (double) partial - v.impactAt;
            if (t >= 0 && t < SHAKE_TICKS) {
                double fade = 1 - t / SHAKE_TICKS;
                double strength = (v.phase == FAILURE ? FAILURE_SHAKE : SUCCESS_SHAKE) * fade * fade;
                pitch -= (float) (6.2 * strength * Math.cos(t * 2.05));
                yaw += (float) (3.4 * strength * Math.sin(t * 2.35 + .55));
                roll += (float) (2.7 * strength * Math.cos(t * 1.74));
            }
        }
        var camera = (BondCameraAccess) (Object) e.getCamera();
        camera.oasiso$bondPosition(pos.x, pos.y, pos.z);
        camera.oasiso$bondRotation(yaw, pitch);
        e.setYaw(yaw);
        e.setPitch(pitch);
        e.setRoll(Mth.lerp(blend, e.getRoll(), roll));
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        View v = local();
        if (v == null || !e.usedConfiguredFov() || e.getCamera().getEntity() != Minecraft.getInstance().player) return;
        var window = Minecraft.getInstance().getWindow();
        double h = Math.max(1, window.getHeight());
        double visible = Math.max(1, Math.min(h, window.getWidth() / ASPECT));
        double fov = Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(FOV / 2)) * h / visible));
        e.setFOV(e.getFOV() + (fov - e.getFOV()) * v.lens() * (1 - v.release()));
    }

    @Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Hud {
        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("queen_duel", (gui, g, partial, w, h) -> draw(g, w, h, partial));
        }
    }

    private static void draw(GuiGraphics g, int w, int h, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        View v = local();
        float black = 1 - ease((mc.level.getGameTime() - fadeAt + partial) / 10F);
        if (v != null) {
            float bars = v.lens() * (1 - v.release());
            int xPad = Math.max(0, (int) Math.round((w - h * ASPECT) * .5 * bars));
            int yPad = Math.max(0, (int) Math.round((h - w / ASPECT) * .5 * bars));
            if (xPad > 0) {
                g.fill(0, 0, xPad, h, 0xFF000000);
                g.fill(w - xPad, 0, w, h, 0xFF000000);
            }
            if (yPad > 0) {
                g.fill(0, 0, w, yPad, 0xFF000000);
                g.fill(0, h - yPad, w, h, 0xFF000000);
            }
            if (v.ralseia() && (v.phase == SUCCESS || v.phase == FAILURE)) {
                float start = v.phase == SUCCESS ? QueenDuel.RALSEIA_WIN - 6 : QueenDuel.RALSEIA_LOSS_HIT + 1;
                black = ease((v.age() - start) / 6F);
            } else if (v.phase == FAILURE) black = ease((v.age() - LOSS_HIT - 2) / 6F);
            if (v.prompt()) {
                long ms = Util.getMillis() - v.pressed;
                double kick = Math.max(0, 1 - ms / 160.);
                int size = 32 + (int) Math.round(kick * 9);
                int x = (w - size) / 2 + (int) Math.round(kick * 2.6 * Math.cos(ms * .16 + v.taps));
                int y = (h - size) / 2 + (int) Math.round(kick * 2 * Math.sin(ms * .23));
                boolean hint = ((int) (v.age() - QueenDuel.CAMERA_IN) / 20 & 1) == 1;
                g.blit(ms < 145 ? DOWN : hint ? HINT : SPACE, x, y, size, size, 0F, 0F, 16, 16, 16, 16);
            }
        }
        if (black > 0) g.fill(0, 0, w, h, Math.round(255 * black) << 24);
    }
}
