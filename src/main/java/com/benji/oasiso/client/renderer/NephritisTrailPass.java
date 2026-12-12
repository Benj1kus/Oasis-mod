package com.benji.oasiso.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;

import java.util.function.BiConsumer;

public final class NephritisTrailPass {
    private static final MultiBufferSource.BufferSource TRAILS = MultiBufferSource.immediate(new BufferBuilder(65536));

    private NephritisTrailPass() {
    }

    public static void submit(PoseStack poses, MultiBufferSource fallback, BiConsumer<PoseStack, MultiBufferSource> draw) {
        if (!LateOutlineQueue.isCollecting()) {
            draw.accept(poses, fallback);
            return;
        }

        PoseStack snapshot = new PoseStack();
        snapshot.last().pose().set(poses.last().pose());
        snapshot.last().normal().set(poses.last().normal());
        Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix());
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorting = RenderSystem.getVertexSorting();

        LateOutlineQueue.submit(() -> {
            PoseStack stack = RenderSystem.getModelViewStack();
            Matrix4f previous = new Matrix4f(RenderSystem.getProjectionMatrix());
            var previousSorting = RenderSystem.getVertexSorting();
            stack.pushPose();
            try {
                stack.last().pose().set(view);
                RenderSystem.applyModelViewMatrix();
                RenderSystem.setProjectionMatrix(projection, sorting);
                draw.accept(snapshot, TRAILS);
                TRAILS.endBatch();
            } finally {
                stack.popPose();
                RenderSystem.applyModelViewMatrix();
                RenderSystem.setProjectionMatrix(previous, previousSorting);
            }
        });
    }
}
