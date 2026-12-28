package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.model.MaronetteModel;
import com.benji.oasiso.common.entity.MaronetteEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;

import java.util.ArrayList;
import java.util.List;

public class MaronetteRenderer extends PixelBossRenderer<MaronetteEntity> {
    private static final int[] TRIANGLES = {0, 1, 2, 0, 2, 3};
    private boolean inHead, clipped;
    private List<float[]> head;
    private Matrix4f clip;
    private float minX, minY, maxX, maxY;

    public MaronetteRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MaronetteModel(), 0.5F);
    }

    @Override
    protected boolean drawOutline(MaronetteEntity e) {
        return e.isAlive() && !e.inIntro() && e.closesAt() > 0
                && e.level().getGameTime() - e.closesAt() < MaronetteEntity.BURST_TICKS;
    }

    @Override
    protected boolean useFlames(MaronetteEntity e) {
        return false;
    }

    @Override
    protected EmotionOutlinePass.Reveal reveal(MaronetteEntity e, float partial) {
        long now = e.level().getGameTime();
        float flash = e.openedAt() < 0 ? 0 : Mth.clamp(1 - (now - e.openedAt() + partial) / MaronetteEntity.FLASH_TICKS, 0F, 1F);
        float burst = Mth.clamp((now - e.closesAt() + partial) / MaronetteEntity.BURST_TICKS, 0F, 1F);
        return new EmotionOutlinePass.Reveal(0x00FFA7, flash * flash * (3 - 2 * flash), burst);
    }

    @Override
    public void render(MaronetteEntity entity, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        var mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera();
        boolean capture = entity.isAlive() && LateOutlineQueue.isCollecting() && EntropyCreatureShaders.mask != null
                && EntropyCreatureShaders.maronetteFire != null && !entity.isInvisible()
                && camera.getPosition().distanceToSqr(entity.position()) <= 64 * 64;
        if (!capture) {
            super.render(entity, yaw, partial, pose, buffers, light);
            return;
        }
        head = new ArrayList<>(108);
        clipped = false;
        minX = minY = Float.POSITIVE_INFINITY;
        maxX = maxY = Float.NEGATIVE_INFINITY;
        clip = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
        try {
            super.render(entity, yaw, partial, pose, buffers, light);
            if (head.isEmpty() || clipped || !Float.isFinite(minX) || maxX <= minX || maxY <= minY) return;
            Vec3 velocity = entity.flameMotion(partial);
            double angle = Math.toRadians(camera.getYRot());
            double drift = velocity.x * Math.cos(angle) + velocity.z * Math.sin(angle);
            float lean = Mth.clamp((float) drift * 3.5F, -1.8F, 1.8F);
            float stretch = Mth.clamp((float) (velocity.horizontalDistance() * .82 - velocity.y * .9), -.24F, .5F);
            float time = (entity.tickCount + partial) / 20F + (entity.getId() & 255) * 1.37F;
            int texture = mc.getTextureManager().getTexture(getTextureLocation(entity)).getId();
            EntropyCreatureOutlinePass.headFire(head, texture, minX, minY, maxX, maxY, time, lean, stretch);
        } finally {
            head = null;
            inHead = false;
        }
    }

    @Override
    public void renderRecursively(PoseStack pose, MaronetteEntity entity, GeoBone bone, RenderType type,
                                  MultiBufferSource buffers, VertexConsumer vertices, boolean reRender,
                                  float partial, int light, int overlay, float red, float green, float blue, float alpha) {
        boolean previous = inHead;
        inHead = head != null && !reRender && "head".equals(bone.getName());
        try {
            super.renderRecursively(pose, entity, bone, type, buffers, vertices, reRender, partial,
                    light, overlay, red, green, blue, alpha);
        } finally {
            inHead = previous;
        }
    }

    @Override
    public void createVerticesOfQuad(GeoQuad quad, Matrix4f pose, Vector3f normal, VertexConsumer buffer,
                                     int light, int overlay, float red, float green, float blue, float alpha) {
        super.createVerticesOfQuad(quad, pose, normal, buffer, light, overlay, red, green, blue, alpha);
        if (!inHead || clipped) return;
        float[][] corners = new float[4][];
        for (int i = 0; i < 4; i++) {
            var vertex = quad.vertices()[i];
            Vector4f p = pose.transform(new Vector4f(vertex.position(), 1F));
            corners[i] = new float[]{p.x, p.y, p.z, vertex.texU(), vertex.texV()};
            clip.transform(p);
            if (!p.isFinite() || p.w <= .0001F) {
                clipped = true;
                return;
            }
            float x = p.x / p.w, y = p.y / p.w;
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
        }
        for (int i : TRIANGLES) head.add(corners[i]);
    }

    @Override
    public boolean shouldRender(MaronetteEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}
