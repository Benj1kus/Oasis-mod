package com.benji.oasiso.common.nephritis;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.client.renderer.NephritisTrailPass;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NephritisRenderer extends EntityRenderer<NephritisProjectile> {
    private static final ResourceLocation THROWING = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "throwing");
    private static final ResourceLocation TRAIL = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "dynamic/nephritis_trail");
    private static final ResourceLocation STAR = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/particle/stun_star.png");
    private static final float LENGTH = 2.65F;
    private static final float TEXTURE_SIZE = 32.0F;
    private static final float THICKNESS_PIXELS = 1.0F;
    private static final double BLOCK_DEPTH = 0.42;
    private static final double MOB_DEPTH = 1.0;
    private static final double TRAIL_LENGTH = 8.5;
    private static final double PIXEL_STEP = 0.105;
    private static final int TRAIL_TICKS = 5;
    private static final Direction[] FACES = Direction.values();
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    private final ItemStack modelStack = new ItemStack(NephritisSpearItem.SPEAR.get());
    private final RandomSource random = RandomSource.create();

    public NephritisRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(NephritisSpearItem.SPEAR.get(), THROWING, (stack, world, holder, seed) -> holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1.0F : 0.0F);

            // A single white texel lets the emissive shader use the exact vertex colour.
            DynamicTexture white = new DynamicTexture(1, 1, false);
            white.getPixels().setPixelRGBA(0, 0, 0xFFFFFFFF);
            white.upload();
            Minecraft.getInstance().getTextureManager().register(TRAIL, white);
        });
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(NephritisSpearItem.PROJECTILE.get(), NephritisRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(NephritisProjectile entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public boolean shouldRender(NephritisProjectile spear, Frustum frustum, double x, double y, double z) {
        double radius = spear.history.isEmpty() ? LENGTH : TRAIL_LENGTH;
        return spear.distanceToSqr(x, y, z) < 160.0 * 160.0 && frustum.isVisible(spear.getBoundingBox().inflate(radius));
    }

    private static Vec3 interpolated(net.minecraft.world.entity.Entity entity, float partial) {
        return new Vec3(Mth.lerp(partial, entity.xOld, entity.getX()), Mth.lerp(partial, entity.yOld, entity.getY()), Mth.lerp(partial, entity.zOld, entity.getZ()));
    }

    @Override
    public void render(NephritisProjectile spear, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light) {
        CompoundTag data = spear.impact();
        Vec3 origin = interpolated(spear, partial);
        boolean stuck = !data.isEmpty();
        Vec3 tip = stuck ? NephritisProjectile.readVector(data, "Point") : origin;
        double age = stuck ? spear.level().getGameTime() - data.getLong("Time") + partial : 0;
        if (!spear.history.isEmpty() && age < TRAIL_TICKS) {
            float strength = Mth.clamp(1.0F - (float) age / TRAIL_TICKS, 0, 1);
            Vec3 head = tip;
            List<Vec3> history = List.copyOf(spear.history);
            Vec3 camera = entityRenderDispatcher.camera.getPosition();
            Vector3f right = new Vector3f(1, 0, 0).rotate(entityRenderDispatcher.cameraOrientation());
            Vector3f up = new Vector3f(0, 1, 0).rotate(entityRenderDispatcher.cameraOrientation());
            NephritisTrailPass.submit(poses, buffers, (snapshot, target) -> renderTrail(history, snapshot, target, origin, head, strength, camera, right, up));
        }

        Vec3 direction = stuck ? NephritisProjectile.readVector(data, "Dir") : spear.getDeltaMovement().normalize();
        if (stuck) {
            if (data.hasUUID("Target")) {
                LivingEntity target = spear.attachedTo();
                if (target == null) return;
                float angle = -Mth.rotLerp(partial, target.yBodyRotO, target.yBodyRot) * Mth.DEG_TO_RAD;
                Vec3 base = interpolated(target, partial);
                tip = base.add(NephritisProjectile.readVector(data, "Offset").yRot(angle));
                direction = direction.yRot(angle);
                if (target.isAlive() && spear.level().getGameTime() < data.getLong("Stun")) {
                    stars(poses, buffers, base.subtract(origin), target, age);
                }
            }
            tip = tip.add(direction.scale(data.hasUUID("Target") ? MOB_DEPTH : BLOCK_DEPTH));
        }
        if (direction.lengthSqr() < 0.001) return;
        float opacity = Mth.clamp((float) (NephritisProjectile.LIFETIME - age) / 20F, 0F, 1F);
        if (opacity <= 0) return;

        renderSpear(spear, tip.subtract(origin), direction, poses, buffers, light, opacity);
    }

    private void renderSpear(NephritisProjectile spear, Vec3 tip, Vec3 direction, PoseStack poses, MultiBufferSource buffers, int light, float opacity) {
        BakedModel model = Minecraft.getInstance().getItemRenderer().getModel(modelStack, spear.level(), null, 0);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS));
        float heading = (float) Math.atan2(direction.z, direction.x);
        float pitch = (float) Math.atan2(direction.y, direction.horizontalDistance());
        float scale = LENGTH / (float) Math.sqrt(2.0);

        poses.pushPose();
        poses.translate(tip.x, tip.y, tip.z);
        poses.mulPose(Axis.YP.rotation(-heading));
        poses.mulPose(Axis.ZP.rotation(pitch));
        poses.mulPose(Axis.XP.rotationDegrees(25));
        poses.mulPose(Axis.ZP.rotationDegrees(-45));
        float depthScale = scale * 16.0F * THICKNESS_PIXELS / TEXTURE_SIZE;
        poses.scale(scale, scale, depthScale);
        poses.translate(-1.0, -1.0, -0.5);
        drawFace(model, null, poses.last(), out, light, opacity);
        for (Direction face : FACES) drawFace(model, face, poses.last(), out, light, opacity);
        poses.popPose();
    }

    private void drawFace(BakedModel model, Direction face, PoseStack.Pose pose, VertexConsumer out, int light, float opacity) {
        random.setSeed(42L);
        for (BakedQuad quad : model.getQuads(null, face, random)) {
            out.putBulkData(pose, quad, 1.0F, 1.0F, 1.0F, opacity, light, OverlayTexture.NO_OVERLAY, false);
        }
    }

    private void stars(PoseStack poses, MultiBufferSource buffers, Vec3 base, LivingEntity mob, double age) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(STAR));
        double radius = Math.max(0.48, mob.getBbWidth() * 0.62);
        double size = 0.145;
        for (int i = 0; i < 7; i++) {
            double phase = i * Math.PI * 2 / 7;
            double angle = age * 0.105 + phase;
            double bounce = (i % 2 == 0 ? 0.13 : 0.035) * Math.sin(age * 0.22 + phase * 2);
            poses.pushPose();
            poses.translate(base.x + radius * Math.cos(angle), base.y + mob.getBbHeight() + 0.42 + bounce, base.z + radius * Math.sin(angle));
            poses.mulPose(entityRenderDispatcher.cameraOrientation());
            PoseStack.Pose pose = poses.last();
            vertex(out, pose, new Vec3(-size, -size, 0), 0, 1, 255, LightTexture.FULL_BRIGHT);
            vertex(out, pose, new Vec3(size, -size, 0), 1, 1, 255, LightTexture.FULL_BRIGHT);
            vertex(out, pose, new Vec3(size, size, 0), 1, 0, 255, LightTexture.FULL_BRIGHT);
            vertex(out, pose, new Vec3(-size, size, 0), 0, 0, 255, LightTexture.FULL_BRIGHT);
            poses.popPose();
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, float u, float v, int alpha, int light) {
        out.vertex(pose.pose(), (float) p.x, (float) p.y, (float) p.z).color(255, 255, 255, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
    }

    private static void renderTrail(List<Vec3> history, PoseStack poses, MultiBufferSource buffers, Vec3 origin, Vec3 head, float strength, Vec3 camera, Vector3f right, Vector3f up) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(TRAIL));
        Vec3 cameraRight = new Vec3(right.x(), right.y(), right.z());
        Vec3 cameraUp = new Vec3(up.x(), up.y(), up.z());
        Vec3 pixelX = cameraRight.scale(0.058);
        Vec3 pixelY = cameraUp.scale(0.058);
        Vec3 moteX = cameraRight.scale(0.043);
        Vec3 moteY = cameraUp.scale(0.043);
        Vec3 start = head;
        double travelled = 0;
        int column = 0;
        for (Vec3 end : history) {
            Vec3 delta = end.subtract(start);
            double length = delta.length();
            if (length < 0.001) continue;
            Vec3 tangent = delta.scale(1.0 / length);
            Vec3 side = tangent.cross(camera.subtract(start));
            side = side.lengthSqr() < 0.0001 ? cameraRight : side.normalize();

            while (column * PIXEL_STEP < travelled + length) {
                double distance = column * PIXEL_STEP;
                if (distance >= TRAIL_LENGTH) return;
                Vec3 center = start.add(tangent.scale(distance - travelled));
                double cameraDistance = center.distanceToSqr(camera);
                if (distance >= 0.55 && cameraDistance > 1.0) {
                    double fade = (1.0 - distance / TRAIL_LENGTH) * Math.min(1.0, (cameraDistance - 1) / 6.0);
                    Vec3 local = center.subtract(origin);
                    for (int row = -2; row <= 2; row++) {
                        double density = fade * (1.0 - Math.abs(row) * 0.33);
                        int threshold = BAYER[(column & 3) + ((row & 3) << 2)];
                        if (density * 16 <= threshold) continue;
                        Vec3 p = local.add(side.scale(row * 0.095));
                        int alpha = (int) (245 * strength * Math.sqrt(density));
                        pixel(out, poses.last(), p, pixelX, pixelY, alpha);
                    }
                    if (column % 3 == 0) {
                        double angle = column * 2.4;
                        double radius = 0.16 + 0.22 * (1.0 - fade);
                        Vec3 mote = local.add(cameraRight.scale(Math.cos(angle) * radius)).add(cameraUp.scale(Math.sin(angle) * radius));
                        pixel(out, poses.last(), mote, moteX, moteY, (int) (220 * strength * fade));
                    }
                }
                column++;
            }
            travelled += length;
            start = end;
        }
    }

    private static void pixel(VertexConsumer out, PoseStack.Pose pose, Vec3 center, Vec3 x, Vec3 y, int alpha) {
        green(out, pose, center, x, y, -1, -1, alpha);
        green(out, pose, center, x, y, 1, -1, alpha);
        green(out, pose, center, x, y, 1, 1, alpha);
        green(out, pose, center, x, y, -1, 1, alpha);
    }

    private static void green(VertexConsumer out, PoseStack.Pose pose, Vec3 center, Vec3 right, Vec3 up, int sx, int sy, int alpha) {
        float x = (float) (center.x + sx * right.x + sy * up.x);
        float y = (float) (center.y + sx * right.y + sy * up.y);
        float z = (float) (center.z + sx * right.z + sy * up.z);
        out.vertex(pose.pose(), x, y, z).color(0x39, 0xDB, 0x6C, alpha).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
