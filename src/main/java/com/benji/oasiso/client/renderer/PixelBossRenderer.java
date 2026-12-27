package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.common.entity.PixelDissolve;
import net.minecraft.world.entity.LivingEntity;
import com.benji.oasiso.client.light.OasisoLocalLights;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.core.object.Color;
import com.benji.oasiso.client.particle.GraveSoulPixelParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.*;
import software.bernie.geckolib.cache.object.*;

import java.lang.Math;
import java.util.WeakHashMap;

public class PixelBossRenderer<T extends LivingEntity & PixelDissolve> extends EmotionOutlineRenderer<T> {
    private record Emission(int tick, float progress) {
    }

    private final WeakHashMap<T, Emission> emissions = new WeakHashMap<>();
    private final float radius;
    private T drawing;
    private Matrix4f rootInverse;
    private float progress, previousProgress;
    private boolean emit;
    private int faceIndex, emitted;

    public PixelBossRenderer(EntityRendererProvider.Context context, GeoModel<T> model, float shadow) {
        super(context, model, 0x00FFBB);
        radius = shadow;
        addRenderLayer(new GlowmaskLayer<T>(this) {
            @Override
            public void render(PoseStack pose, T e, BakedGeoModel model, RenderType type, MultiBufferSource source, VertexConsumer buffer, float partial, int light, int overlay) {
                if (e.isDeadOrDying()) return;
                RenderType glow = RenderType.entityTranslucent(e.getGlowmaskTexture());
                getRenderer().reRender(model, pose, source, e, glow, source.getBuffer(glow), partial, 15728880, overlay, 1, 1, 1, e.visibility(partial));
            }
        });
    }

    @Override
    protected boolean drawOutline(T e) {
        return e.flameOutline() && !e.isDeadOrDying();
    }

    @Override
    protected boolean useFlames(T e) {
        return true;
    }

    @Override
    protected float outlineOpacity(T e, float t) {
        return .97F * e.visibility(t);
    }

    private float dissolve(T entity, float partial) {
        return Math.min(1F, (entity.deathTime + partial) / entity.pixelDeathTicks() * 1.32F);
    }

    private float opacity(T entity, float partial) {
        if (!entity.isDeadOrDying()) return entity.visibility(partial);
        float t = dissolve(entity, partial);
        return 1 - t * t * (3 - 2 * t);
    }

    @Override
    public Color getRenderColor(T e, float t, int light) {
        return Color.ofRGBA(1F, 1F, 1F, opacity(e, t));
    }

    @Override
    public RenderType getRenderType(T e, ResourceLocation texture, MultiBufferSource source, float partial) {
        return e.isDeadOrDying() || e.visibility(partial) < 1 ? RenderType.entityTranslucent(texture) : super.getRenderType(e, texture, source, partial);
    }

    @Override
    public void renderRecursively(PoseStack pose, T e, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer vertices, boolean reRender, float partial, int light, int overlay, float red, float green, float blue, float alpha) {
        if (!reRender && e.isAlive()) OasisoLocalLights.captureBone(e, bone, pose, partial);
        super.renderRecursively(pose, e, bone, type, buffers, vertices, reRender, partial, light, overlay, red, green, blue, alpha);
    }

    @Override
    public void render(T entity, float yaw, float partial, PoseStack pose, MultiBufferSource source, int light) {
        shadowRadius = radius * opacity(entity, partial);
        if (!entity.isDeadOrDying()) {
            super.render(entity, yaw, partial, pose, source, light);
            return;
        }
        drawing = entity;
        faceIndex = emitted = 0;
        progress = dissolve(entity, partial);
        rootInverse = new Matrix4f(pose.last().pose()).invert();
        Emission last = emissions.get(entity);
        previousProgress = last == null ? 0 : last.progress;
        emit = source instanceof MultiBufferSource.BufferSource && (last == null || last.tick != entity.tickCount) && entity.position().distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) < 64 * 64;
        if (emit) emissions.put(entity, new Emission(entity.tickCount, progress));
        try {
            super.render(entity, yaw, partial, pose, source, 0xF000F0);
        } finally {
            drawing = null;
            emit = false;
        }
    }

    @Override
    protected float getDeathMaxRotation(T e) {
        return 0;
    }

    @Override
    public void createVerticesOfQuad(GeoQuad quad, Matrix4f pose, Vector3f normal, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        if (drawing == null) {
            super.createVerticesOfQuad(quad, pose, normal, buffer, light, overlay, red, green, blue, alpha);
            return;
        }
        if (progress >= 1 && !emit) return;
        var v = quad.vertices();
        int face = faceIndex++;
        int nx = Math.max(1, Math.min(20, (int) Math.ceil(v[0].position().distance(v[1].position()) * 8)));
        int ny = Math.max(1, Math.min(20, (int) Math.ceil(v[0].position().distance(v[3].position()) * 8)));
        Vector3f area = pose.transformDirection(new Vector3f(v[1].position()).sub(v[0].position()));
        area.cross(pose.transformDirection(new Vector3f(v[3].position()).sub(v[0].position())));
        if (!area.isFinite() || area.lengthSquared() < 1e-10F) return;
        int rgb = drawing.pixelColor();
        for (int iy = 0; iy < ny; iy++)
            for (int ix = 0; ix < nx; ix++) {
                float cut = threshold(face, ix, iy, drawing.getId());
                float a = ix / (float) nx, b = iy / (float) ny, aa = (ix + 1F) / nx, bb = (iy + 1F) / ny;
                if (cut <= progress) {
                    if (emit && cut > previousProgress && emitted < 48 && threshold(face, iy, ix, 113) < .30F) {
                        Vector3f center = point(quad, (a + aa) * .5F, (b + bb) * .5F);
                        pose.transformPosition(center);
                        rootInverse.transformPosition(center);
                        GraveSoulPixelParticle.spawnFragment((ClientLevel) drawing.level(), drawing.getX() + center.x, drawing.getY() + center.y, drawing.getZ() + center.z, rgb);
                        emitted++;
                    }
                    continue;
                }
                float heat = 1 - Math.min(1, (cut - progress) * 6);
                float cr = red + (((rgb >> 16) & 255) / 255F - red) * heat;
                float cg = green + (((rgb >> 8) & 255) / 255F - green) * heat;
                float cb = blue + ((rgb & 255) / 255F - blue) * heat;
                vertex(quad, pose, normal, buffer, a, b, cr, cg, cb, alpha);
                vertex(quad, pose, normal, buffer, aa, b, cr, cg, cb, alpha);
                vertex(quad, pose, normal, buffer, aa, bb, cr, cg, cb, alpha);
                vertex(quad, pose, normal, buffer, a, bb, cr, cg, cb, alpha);
            }
    }

    static float threshold(int face, int x, int y, int seed) {
        int h = face * 73428767 ^ x * 912931 ^ y * 19349663 ^ seed * 83492791;
        h ^= h >>> 16;
        h *= 0x7feb352d;
        h ^= h >>> 15;
        h *= 0x846ca68b;
        h ^= h >>> 16;
        return ((h & 0xFFFFFF) + .5F) / 16777216F;
    }

    private static Vector3f point(GeoQuad quad, float a, float b) {
        var v = quad.vertices();
        return new Vector3f(v[0].position()).lerp(v[1].position(), a).lerp(new Vector3f(v[3].position()).lerp(v[2].position(), a), b);
    }

    private static void vertex(GeoQuad quad, Matrix4f pose, Vector3f n, VertexConsumer out, float a, float b, float r, float g, float blue, float alpha) {
        var v = quad.vertices();
        Vector3f p = point(quad, a, b);
        pose.transformPosition(p);
        float u = (v[0].texU() + (v[1].texU() - v[0].texU()) * a) * (1 - b) + (v[3].texU() + (v[2].texU() - v[3].texU()) * a) * b;
        float w = (v[0].texV() + (v[1].texV() - v[0].texV()) * a) * (1 - b) + (v[3].texV() + (v[2].texV() - v[3].texV()) * a) * b;
        out.vertex(p.x, p.y, p.z, r, g, blue, alpha, u, w, OverlayTexture.NO_OVERLAY, 0xF000F0, n.x, n.y, n.z);
    }
}
