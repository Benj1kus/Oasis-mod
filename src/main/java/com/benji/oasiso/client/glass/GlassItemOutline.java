package com.benji.oasiso.client.glass;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.glass.GlassMagic;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.*;
import software.bernie.geckolib.animatable.GeoItem;

import java.io.IOException;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GlassItemOutline {
    private static final float HAND_WIDTH_1080 = 20F;
    private static final float THIRD_PERSON_WIDTH_1080 = 6F;
    private static final float ARMOR_WIDTH_1080 = 6F;
    private static final float GUI_WIDTH = 2.85F;
    private static final Target HAND = new Target(false), ICON = new Target(false), ARMOR = new Target(true);
    private static ShaderInstance mask, distance, outline;
    private static int calls;
    private static Capture pending;
    private static boolean failed;

    private GlassItemOutline() {
    }

    @SubscribeEvent
    public static void register(RegisterShadersEvent event) {
        pending = null;
        calls = 0;
        failed = false;
        mask = distance = outline = null;
        HAND.release();
        ICON.release();
        ARMOR.release();
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "glass_silhouette"), DefaultVertexFormat.POSITION), s -> mask = s);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "glass_distance"), DefaultVertexFormat.POSITION), s -> distance = s);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "glass_edge"), DefaultVertexFormat.POSITION), s -> outline = s);
        } catch (IOException | RuntimeException e) {
            disable(e);
        }
    }

    private static void disable(Exception e) {
        failed = true;
        LogUtils.getLogger().warn("Nephriying Glass outline disabled until resource reload", e);
    }

    public static void begin(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource source) {
        begin(stack, context, pose, source, false);
    }

    public static void beginArmor(ItemStack stack, PoseStack pose, MultiBufferSource source) {
        begin(stack, ItemDisplayContext.NONE, pose, source, true);
    }

    private static void begin(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource source, boolean armor) {
        if (calls++ != 0) return;
        pending = null;
        if (failed || mask == null || distance == null || outline == null || stack.isEmpty()) return;
        boolean gui = context == ItemDisplayContext.GUI;
        boolean third = context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        boolean world = armor || third;
        if (!world && !gui && context != ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                && context != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
            return;
        Minecraft mc = Minecraft.getInstance();
        float phase = GlassMagic.outlinePhase(stack, mc.getFrameTime());
        if (phase < 0 || phase >= 1 || mc.level == null) return;
        MultiBufferSource.BufferSource buffers;
        if (source instanceof MultiBufferSource.BufferSource direct) buffers = direct;
        else if (world && source == mc.renderBuffers().outlineBufferSource()) {
            buffers = mc.renderBuffers().bufferSource();
        } else return;
        RenderTarget main = mc.getMainRenderTarget();
        if (!onMain(main)) return;
        Region area = world ? worldArea(main, pose, third, stack) : gui ? iconArea(main, pose)
                : new Region(0, 0, main.viewWidth, main.viewHeight, Math.max(2F, HAND_WIDTH_1080 * main.viewHeight / 1080F));
        if (area == null) return;
        Target target = world ? ARMOR : gui ? ICON : HAND;
        buffers.endBatch();
        if (!onMain(main)) return;
        try {
            target.snapshot(main, area);
            float time = ((mc.level.getGameTime() % 2400L) + mc.getFrameTime()) / 20F;
            pending = new Capture(buffers, target, area, phase, time, gui, stack);
        } catch (RuntimeException ex) {
            disable(ex);
        }
    }

    public static boolean capturing(ItemStack stack) {
        return calls == 1 && pending != null && pending.stack == stack;
    }

    public static void finishBeforeTrail(ItemStack stack) {
        if (capturing(stack)) finishCapture();
    }

    public static void end() {
        if (--calls == 0 && pending != null) finishCapture();
    }

    private static void finishCapture() {
        Capture pass = pending;
        pending = null;
        pass.buffers.endBatch();
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (!onMain(main)) return;
        try {
            pass.target.draw(main, pass);
        } catch (RuntimeException ex) {
            disable(ex);
        }
    }

    private static boolean onMain(RenderTarget main) {
        return main.viewWidth > 0 && main.viewHeight > 0 && main.getDepthTextureId() > 0 && GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) == main.frameBufferId;
    }

    private record Capture(MultiBufferSource.BufferSource buffers, Target target, Region area, float phase, float time,
                           boolean gui, ItemStack stack) {
    }

    private record Region(int x, int y, int w, int h, float radius) {
    }

    private static Region worldArea(RenderTarget main, PoseStack pose, boolean third, ItemStack stack) {
        int w = main.viewWidth, h = main.viewHeight;
        Matrix4f clip = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        float width = Math.max(2F, (third ? THIRD_PERSON_WIDTH_1080 : ARMOR_WIDTH_1080) * h / 1080F);
        float extent = third ? (stack.getItem() instanceof GeoItem ? 2.75F : 1.55F) : 1.75F;
        float lowY = third ? -extent : -1.25F, highY = third ? extent : 2.25F;
        float minX = w, maxX = 0, minY = h, maxY = 0;
        for (int i = 0; i < 8; i++) {
            Vector4f v = clip.transform(new Vector4f((i & 1) == 0 ? -extent : extent,
                    (i & 2) == 0 ? lowY : highY, (i & 4) == 0 ? -extent : extent, 1F));
            if (v.w <= 0.001F) return new Region(0, 0, w, h, width);
            float x = (v.x / v.w + 1) * w * .5F, y = (v.y / v.w + 1) * h * .5F;
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        width = Math.min(width, Math.max(1.5F, (maxY - minY) * (third ? .0385F / extent : .022F)));
        int pad = (int) Math.ceil(4 * width + 3);
        int left = Math.max(0, (int) Math.floor(minX) - pad), bottom = Math.max(0, (int) Math.floor(minY) - pad);
        int right = Math.min(w, (int) Math.ceil(maxX) + pad), top = Math.min(h, (int) Math.ceil(maxY) + pad);
        return left < right && bottom < top ? new Region(left, bottom, right - left, top - bottom, width) : null;
    }

    private static Region iconArea(RenderTarget main, PoseStack pose) {
        Matrix4f clip = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        Vector4f center = clip.transform(new Vector4f(0, 0, 0, 1));
        if (center.w <= 0) return null;
        int w = main.viewWidth, h = main.viewHeight;
        float cx = (center.x / center.w + 1) * w * .5F, cy = (center.y / center.w + 1) * h * .5F;
        float sx = (Math.abs(clip.m00()) + Math.abs(clip.m10())) * w * .5F / center.w;
        float sy = (Math.abs(clip.m01()) + Math.abs(clip.m11())) * h * .5F / center.w;
        float size = Math.max(sx, sy);
        int half = (int) Math.ceil(Math.max(size, 16) * 1.22) + 6;
        int x = Math.max(0, Math.round(cx) - half), y = Math.max(0, Math.round(cy) - half);
        int right = Math.min(w, Math.round(cx) + half), top = Math.min(h, Math.round(cy) + half);
        if (x >= right || y >= top) return null;
        return new Region(x, y, right - x, top - y, Math.max(1F, Math.min(6F, size * GUI_WIDTH / 16F)));
    }

    private static final class Target {
        final boolean armor;
        int w, h, step, color, depth, silhouette, rows, field, fbo, vao;

        Target(boolean armor) {
            this.armor = armor;
        }

        private static int cells(int size, int step) {
            return (size + step - 1) / step;
        }

        private static void attach(int texture) {
            GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        }

        void release() {
            if (fbo != 0) GL30.glDeleteFramebuffers(fbo);
            if (vao != 0) GL30.glDeleteVertexArrays(vao);
            if (color != 0) GL11.glDeleteTextures(color);
            if (depth != 0) GL11.glDeleteTextures(depth);
            if (silhouette != 0) GL11.glDeleteTextures(silhouette);
            if (rows != 0) GL11.glDeleteTextures(rows);
            if (field != 0) GL11.glDeleteTextures(field);
            w = h = step = color = depth = silhouette = rows = field = fbo = vao = 0;
        }

        private int texture(int internal, int format, int type, int tw, int th) {
            int name = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, name);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internal, tw, th, 0, format, type, 0L);
            return name;
        }

        private void ensure(int width, int height, int stride) {
            if (width <= w && height <= h && step == stride) return;
            int nextW = Math.max(w, (width + 63) & ~63), nextH = Math.max(h, (height + 63) & ~63);
            release();
            w = nextW;
            h = nextH;
            step = stride;
            int unpack = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
            int oldDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
            try {
                GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
                if (!armor) color = texture(GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, w, h);
                depth = texture(GL30.GL_DEPTH_COMPONENT32F, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, w, h);
                silhouette = texture(GL30.GL_R8, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, w, h);
                rows = texture(GL30.GL_R16F, GL11.GL_RED, GL11.GL_FLOAT, cells(w, step), h);
                field = texture(armor ? GL30.GL_RG32F : GL30.GL_R16F, armor ? GL30.GL_RG : GL11.GL_RED, GL11.GL_FLOAT, cells(w, step), cells(h, step));
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
                fbo = GL30.glGenFramebuffers();
                vao = GL30.glGenVertexArrays();
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fbo);
                for (int id : new int[]{field, rows, silhouette}) {
                    attach(id);
                    if (GL30.glCheckFramebufferStatus(GL30.GL_DRAW_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE)
                        throw new IllegalStateException("Incomplete Glass outline target");
                }
            } finally {
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, oldDraw);
                GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, unpack);
            }
        }

        void snapshot(RenderTarget main, Region r) {
            int oldRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
            int oldTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            try {
                int stride = this == HAND ? Math.max(1, Math.round(r.radius / 4F)) : 1;
                ensure(r.w, r.h, stride);
                GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
                if (!armor) {
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, color);
                    GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, r.x, r.y, r.w, r.h);
                }
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, depth);
                GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, r.x, r.y, r.w, r.h);
            } finally {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, oldTexture);
                GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, oldRead);
            }
        }

        private static void bind(int program, int index, int texture) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + index);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "Sampler" + index), index);
        }

        void draw(RenderTarget main, Capture pass) {
            Region r = pass.area;
            State saved = new State();
            try {
                GL30.glBindVertexArray(vao);
                GL11.glDisable(GL11.GL_CULL_FACE);
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
                GL11.glDisable(GL11.GL_STENCIL_TEST);
                GL11.glDisable(GL11.GL_BLEND);
                GL11.glDisable(GL11.GL_COLOR_LOGIC_OP);
                GL11.glDepthMask(false);
                GL11.glColorMask(true, true, true, true);
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fbo);
                attach(silhouette);
                GL11.glViewport(0, 0, r.w, r.h);
                int p = mask.getId();
                GL20.glUseProgram(p);
                bind(p, 0, armor ? main.getColorTextureId() : color);
                bind(p, 1, depth);
                bind(p, 2, main.getColorTextureId());
                bind(p, 3, main.getDepthTextureId());
                GL20.glUniform3f(GL20.glGetUniformLocation(p, "Origin"), r.x, r.y, armor ? 1F : 0F);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);

                int cols = cells(r.w, step), lines = cells(r.h, step);
                int reach = (int) Math.ceil(r.radius * 1.23F) + 2 * step;
                p = distance.getId();
                GL20.glUseProgram(p);
                GL20.glUniform4f(GL20.glGetUniformLocation(p, "Grid"), r.w, r.h, step, reach);
                GL20.glUniform3f(GL20.glGetUniformLocation(p, "Origin"), r.x, r.y, armor ? 1F : 0F);
                bind(p, 0, silhouette);
                bind(p, 1, main.getDepthTextureId());
                attach(rows);
                GL11.glViewport(0, 0, cols, r.h);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);

                attach(field);
                bind(p, 0, rows);
                GL20.glUniform4f(GL20.glGetUniformLocation(p, "Grid"), r.w, r.h, step, -reach);
                GL11.glViewport(0, 0, cols, lines);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);

                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, main.frameBufferId);
                GL11.glViewport(r.x, r.y, r.w, r.h);
                toggle(GL11.GL_SCISSOR_TEST, saved.scissor);
                toggle(GL11.GL_STENCIL_TEST, saved.stencil);
                GL11.glEnable(GL11.GL_BLEND);
                GL20.glBlendEquationSeparate(GL14.GL_FUNC_ADD, GL14.GL_FUNC_ADD);
                GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
                p = outline.getId();
                GL20.glUseProgram(p);
                bind(p, 0, silhouette);
                bind(p, 1, field);
                bind(p, 2, depth);
                GL20.glUniform1f(GL20.glGetUniformLocation(p, "Stride"), step);
                GL20.glUniform4f(GL20.glGetUniformLocation(p, "Bounds"), r.x, r.y, r.w, r.h);
                GL20.glUniform4f(GL20.glGetUniformLocation(p, "Style"), r.radius, pass.time, pass.phase, armor ? 2F : pass.gui ? 1F : 0F);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            } finally {
                saved.restore();
            }
        }
    }

    private static void toggle(int cap, boolean enabled) {
        if (enabled) GL11.glEnable(cap);
        else GL11.glDisable(cap);
    }

    private static final class State {
        final int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        final int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        final int vao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        final int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        final int[] textures = new int[4], viewport = new int[4], writes = new int[4];
        final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        final boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND), cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), stencil = GL11.glIsEnabled(GL11.GL_STENCIL_TEST);
        final boolean logic = GL11.glIsEnabled(GL11.GL_COLOR_LOGIC_OP);
        final int src = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dst = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        final int srcA = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), dstA = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        final int eq = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB), eqA = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);

        State() {
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
            GL11.glGetIntegerv(GL11.GL_COLOR_WRITEMASK, writes);
            for (int i = 0; i < 4; i++) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                textures[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            }
        }

        void restore() {
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            GL20.glUseProgram(program);
            GL30.glBindVertexArray(vao);
            for (int i = 0; i < 4; i++) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i]);
            }
            GL13.glActiveTexture(active);
            GL11.glColorMask(writes[0] != 0, writes[1] != 0, writes[2] != 0, writes[3] != 0);
            GL11.glDepthMask(depthWrite);
            GL20.glBlendEquationSeparate(eq, eqA);
            GL14.glBlendFuncSeparate(src, dst, srcA, dstA);
            toggle(GL11.GL_DEPTH_TEST, depth);
            toggle(GL11.GL_BLEND, blend);
            toggle(GL11.GL_CULL_FACE, cull);
            toggle(GL11.GL_SCISSOR_TEST, scissor);
            toggle(GL11.GL_STENCIL_TEST, stencil);
            toggle(GL11.GL_COLOR_LOGIC_OP, logic);
        }
    }
}
