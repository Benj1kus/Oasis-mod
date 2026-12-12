package com.benji.oasiso.client.renderer;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.AbstractAzavilEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class AzavilTalkBubble {
    private static final int ALPHA = 155;
    private static final int FRAME_TICKS = 4;
    private static final ResourceLocation[] FRAMES = new ResourceLocation[4];

    static {
        for (int i = 0; i < FRAMES.length; i++) {
            String name = "/talking" + (i + 1) + ".png";
            ResourceLocation frame = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/particles" + name);
            if (Minecraft.getInstance().getResourceManager().getResource(frame).isEmpty()) {
                frame = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/particle" + name);
            }
            FRAMES[i] = frame;
        }
    }

    private AzavilTalkBubble() {
    }

    static void render(AbstractAzavilEntity mob, PoseStack poses, MultiBufferSource buffers, int light) {
        if (!mob.isTalking() || mob.isInvisible()) return;
        int frame = (int) ((mob.level().getGameTime() / FRAME_TICKS) % FRAMES.length);
        VertexConsumer vertices = buffers.getBuffer(RenderType.entityTranslucent(FRAMES[frame]));
        poses.pushPose();
        poses.translate(0, mob.getBbHeight() + 0.42, 0);
        poses.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        poses.scale(0.075F, 0.075F, 0.075F);
        PoseStack.Pose pose = poses.last();
        vertex(vertices, pose, -4.5F, -3.5F, 0, 1, light);
        vertex(vertices, pose, 4.5F, -3.5F, 1, 1, light);
        vertex(vertices, pose, 4.5F, 3.5F, 1, 0, light);
        vertex(vertices, pose, -4.5F, 3.5F, 0, 0, light);
        poses.popPose();
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float u, float v, int light) {
        vertices.vertex(pose.pose(), x, y, 0).color(255, 255, 255, ALPHA).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 0, 1).endVertex();
    }
}
