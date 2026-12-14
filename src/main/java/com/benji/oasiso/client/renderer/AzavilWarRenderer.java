package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.layer.GlowmaskLayer;
import com.benji.oasiso.client.model.AzavilWarModel;
import com.benji.oasiso.common.entity.AzavilWarEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import java.util.ArrayList;

public class AzavilWarRenderer extends GeoEntityRenderer<AzavilWarEntity> {

    private boolean duelRender;
    public static final double OUTLINE_DISTANCE = 64.0;
    private static final int[] TRIANGLES = {0, 1, 2, 0, 2, 3};
    private final MultiBufferSource.BufferSource ownBuffers = MultiBufferSource.immediate(new BufferBuilder(131072));
    private final ArrayList<float[]> mesh = new ArrayList<>();
    private Matrix4f clipMatrix;
    private boolean capture, crossesCamera;
    private float minX, minY, maxX, maxY;

    public AzavilWarRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new AzavilWarModel());
        this.shadowRadius = 0.4f;
        addRenderLayer(new GlowmaskLayer<>(this));
    }

    @Override
    public void render(AzavilWarEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource source, int light) {
        int bet = entity.displayedStake();
        if (bet >= 0 && !entity.isInvisible()) {
            var font = Minecraft.getInstance().font;
            var number = net.minecraft.network.chat.Component.literal(Integer.toString(bet));
            pose.pushPose();
            pose.translate(0, entity.getBbHeight() + 0.47, 0);
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            pose.scale(-0.039F, -0.039F, 0.039F);
            font.drawInBatch8xOutline(number.getVisualOrderText(), -font.width(number) / 2F, -4F, 0xFF16F2BA, 0xFF0F6A94, pose.last().pose(), source, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        var player = Minecraft.getInstance().player;
        int color = player == null ? 0 : entity.outlineColor(player.getUUID());
        if (color == 0 || !EntropyCreatureShaders.duelReady()) {
            super.render(entity, yaw, partial, pose, source, light);
            AzavilTalkBubble.render(entity, pose, source, light);
            return;
        }
        duelRender = true;
        mesh.clear();
        minX = minY = Float.POSITIVE_INFINITY;
        maxX = maxY = Float.NEGATIVE_INFINITY;
        crossesCamera = false;
        clipMatrix = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());

        try {
            super.render(entity, yaw, partial, pose, ownBuffers, light);
        } finally {
            duelRender = false;
            capture = false;
            ownBuffers.endBatch();
        }
        if (mesh.isEmpty() || !EntropyCreatureShaders.duelReady()) return;
        int texture = Minecraft.getInstance().getTextureManager().getTexture(getTextureLocation(entity)).getId();
        float time = ((entity.level().getGameTime() % 40) + partial) / 20F;
        float pulse = color == 0xE5EAF0 ? 0.5F + 0.5F * (float) Math.cos(time * Math.PI * 3) : 1.0F;
        float opacity = 0.24F + 0.76F * pulse;
        EntropyCreatureOutlinePass.draw(mesh, texture, minX, minY, maxX, maxY, crossesCamera, time, opacity, color);
        mesh.clear();
    }

    @Override
    public void actuallyRender(PoseStack pose, AzavilWarEntity entity, BakedGeoModel model, RenderType type, MultiBufferSource source, VertexConsumer vertices, boolean reRender, float partial, int light, int overlay, float red, float green, float blue, float alpha) {
        boolean previous = capture;
        capture = duelRender && !reRender && !entity.isInvisible() && EntropyCreatureShaders.duelReady() && entity.position().distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) <= OUTLINE_DISTANCE * OUTLINE_DISTANCE;
        try {

            super.actuallyRender(pose, entity, model, type, source, vertices, reRender, partial, light, overlay, red, green, blue, alpha);
        } finally {
            capture = previous;
        }
    }

    @Override
    public void createVerticesOfQuad(GeoQuad quad, Matrix4f pose, Vector3f normal, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        super.createVerticesOfQuad(quad, pose, normal, buffer, light, overlay, red, green, blue, alpha);
        if (!capture) return;
        float[][] corners = new float[4][];
        for (int i = 0; i < 4; i++) {
            var vertex = quad.vertices()[i];
            Vector3f p = vertex.position();
            Vector4f transformed = pose.transform(new Vector4f(p.x(), p.y(), p.z(), 1));
            corners[i] = new float[]{transformed.x(), transformed.y(), transformed.z(), vertex.texU(), vertex.texV()};
            Vector4f clip = clipMatrix.transform(new Vector4f(transformed));
            if (clip.w() <= 0.0001F) {
                crossesCamera = true;
                continue;
            }
            float x = clip.x() / clip.w(), y = clip.y() / clip.w();
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        for (int index : TRIANGLES) mesh.add(corners[index]);
    }

    @Override
    public boolean shouldRender(AzavilWarEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }
}
