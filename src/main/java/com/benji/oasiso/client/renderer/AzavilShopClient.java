package com.benji.oasiso.client.renderer;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.AzavilMonEntity;
import com.benji.oasiso.common.entity.AzavilShopNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import static com.benji.oasiso.common.entity.AzavilMonEntity.*;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class AzavilShopClient {
    private static final ResourceLocation[] CARDS = {texture("buy_glass"), texture("buy_glass_point"), texture("buy_bond"), texture("buy_bond_point")};
    private static AzavilMonEntity trader;
    private static long session, lastResult;
    private static int side, ticks, flash, flashSide;
    private static boolean waitRelease;
    private static int appeared;

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/gui/" + name + ".png");
    }

    private static int hover(Minecraft mc) {
        if (trader == null || mc.screen != null || mc.player == null || !mc.isWindowActive()) return 0;
        var camera = mc.gameRenderer.getMainCamera();
        return trader.pick(camera.getPosition(), new Vec3(camera.getLookVector()), 0);
    }

    @SubscribeEvent
    public static void use(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isUseItem() && (side != 0 || waitRelease || hover(Minecraft.getInstance()) != 0)) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    private static void stop() {
        if (side != 0 && trader != null && !trader.isRemoved()) AzavilShopNetwork.send(trader, 0, false);
        ticks = side = 0;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || trader == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != trader.level() || !trader.isAlive() || !trader.shopping(mc.player) || trader.opened() != session) {
            trader = null;
            waitRelease = false;
            ticks = side = flash = 0;
            return;
        }
        if (mc.isPaused()) return;
        if (flash > 0) flash--;
        boolean down = mc.options.keyUse.isDown();
        if (lastResult != trader.resultTime()) {
            lastResult = trader.resultTime();
            flashSide = trader.result();
            flash = 9;
            stop();
            waitRelease = down;
        }
        if (!down) waitRelease = false;
        int over = hover(mc);
        if (!down || over == 0 || waitRelease || flash > 0) {
            stop();
            return;
        }
        if (side != over) {
            stop();
            side = over;
            AzavilShopNetwork.send(trader, side, false);
            return;
        }
        ticks++;
        if (ticks % 4 == 0 || ticks == HOLD_TICKS) {
            AzavilShopNetwork.send(trader, side, ticks >= HOLD_TICKS);
        }
        if (ticks <= HOLD_TICKS && ticks % 5 == 1) {
            float t = ticks / (float) HOLD_TICKS;
            mc.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.20F + 0.48F * t, 0.65F + 1.3F * t);
        }
    }

    static void render(AzavilMonEntity mob, float partial, PoseStack poses, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        if (!mob.shopping(mc.player) || !mob.isAlive() || mob.isInvisible()) return;
        if (trader != mob || session != mob.opened()) {
            trader = mob;
            session = mob.opened();
            lastResult = mob.resultTime();
            appeared = mob.tickCount;
            ticks = side = flash = 0;
            waitRelease = mc.options.keyUse.isDown();
        }
        Vec3 right = mob.right(mc.gameRenderer.getMainCamera().getPosition());
        int over = hover(mc);
        float age = mob.tickCount - appeared + partial;
        poses.pushPose();
        poses.translate(0, mob.getBbHeight() + HEIGHT, 0);
        poses.mulPose(Axis.YP.rotation((float) Math.atan2(-right.z, right.x)));
        for (int i = 1; i <= 2; i++) {
            float t = Mth.clamp((age - (i - 1) * 1.5F) / 8F, 0F, 1F);
            if (t <= 0) continue;
            float k = t - 1F;
            float pop = 1 + 2.70158F * k * k * k + 1.70158F * k * k;
            float progress = i == side ? Math.min(1F, (ticks + partial) / HOLD_TICKS) : 0;
            float shake = progress * progress;
            poses.pushPose();
            poses.translate((i == 1 ? -OFFSET : OFFSET) + 0.055 * shake * Math.sin(age * 2.85), 0.045 * shake * Math.cos(age * 2.32), 0);
            poses.mulPose(Axis.ZP.rotation(0.07F * shake * Mth.sin(age * 2.5F)));
            float scale = (float) (WIDTH / 48) * pop;
            poses.scale(scale, scale, scale);
            ResourceLocation texture = CARDS[2 * (i - 1) + (over == i ? 1 : 0)];
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(texture));
            float f = Math.abs(flashSide) == i ? Mth.clamp((flash - partial) / 6F, 0F, 1F) : 0;
            int overlay = OverlayTexture.pack(OverlayTexture.u(f), OverlayTexture.v(false));
            int gb = 255;
            if (flashSide < 0 && f > 0) {
                overlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(f > 0.15F));
                gb = (int) (255 * (1 - f));
            }
            vertex(out, poses.last(), -24, -12, 0, 1, overlay, gb);
            vertex(out, poses.last(), 24, -12, 1, 1, overlay, gb);
            vertex(out, poses.last(), 24, 12, 1, 0, overlay, gb);
            vertex(out, poses.last(), -24, 12, 0, 0, overlay, gb);
            poses.popPose();
        }
        poses.popPose();
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose p, float x, float y, float u, float v, int overlay, int gb) {
        out.vertex(p.pose(), x, y, 0).color(255, gb, gb, 255).uv(u, v).overlayCoords(overlay).uv2(LightTexture.FULL_BRIGHT).normal(p.normal(), 0, 0, 1).endVertex();
    }
}
