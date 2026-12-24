package com.benji.oasiso.client.ketel;

import com.benji.oasiso.Oasiso;
import com.mojang.math.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.client.event.ViewportEvent;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class KetelGround {
    private static final double HEIGHT = .84;
    private static final ArrayDeque<Field> fields = new ArrayDeque<>();
    private static long shakeAt = -100;
    private static float intensity;

    private record Tile(BlockPos pos, BlockState state, double distance, double gain, float rx, float rz) {
    }

    private record Field(long born, Vec3 center, List<Tile> surface) {
    }

    private static final MultiBufferSource.BufferSource GROUND = MultiBufferSource.immediate(new BufferBuilder(512 * 1024));

    public static void impact(Vec3 center, boolean jump, boolean lifted) {
        var world = Minecraft.getInstance().level;
        if (world == null) return;
        long now = world.getGameTime();
        if (lifted) {
            shakeAt = now;
            intensity = jump ? 1.65F : 3.1F;
        }
        List<Tile> surface = new ArrayList<>();
        int radius = jump ? 4 : 6;
        var rng = new java.util.Random(BlockPos.containing(center).asLong() ^ now);
        BlockPos base = BlockPos.containing(center.add(0, -.1, 0));
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPos column = base.offset(x, 0, z);
                double r = Math.hypot(column.getX() + .5 - center.x, column.getZ() + .5 - center.z);
                if (r > radius || !world.hasChunkAt(column)) continue;
                for (int y = 3; y >= -3; y--) {
                    BlockPos pos = column.offset(0, y, 0);
                    BlockState state = world.getBlockState(pos);
                    if (state.isAir() || state.canBeReplaced()) continue;
                    if (!state.hasBlockEntity() && state.getFluidState().isEmpty() && state.getRenderShape() == RenderShape.MODEL && state.isSolidRender(world, pos) && state.isCollisionShapeFullBlock(world, pos) && open(world, pos)) {
                        double gain = (1 - r / radius) * (.65 + .55 * rng.nextDouble()) * (jump ? .65 : 1);
                        surface.add(new Tile(pos, state, r, gain, rng.nextFloat() - .5F, rng.nextFloat() - .5F));
                        for (int i = 0; i < 1 + (int) (gain * 5); i++) {
                            world.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state).setPos(pos), pos.getX() + rng.nextDouble(), pos.getY() + 1.05, pos.getZ() + rng.nextDouble(), x * .035, .18 + gain * (.55 + rng.nextDouble()), z * .035);
                        }
                    }
                    break;
                }
            }
        }
        if (fields.size() >= 8) fields.removeFirst();
        fields.addLast(new Field(now, center, surface));
    }

    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles e) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        double t = level.getGameTime() - shakeAt + e.getPartialTick();
        if (t < 0 || t >= 10) return;
        double f = intensity * Math.pow(1 - t / 10, 2);
        e.setPitch(e.getPitch() + (float) (f * Math.cos(t * 2.6)));
        e.setYaw(e.getYaw() + (float) (f * .6 * Math.sin(t * 3.4)));
        e.setRoll(e.getRoll() + (float) (f * .65 * Math.sin(t * 2.15)));
    }

    private static boolean open(ClientLevel world, BlockPos pos) {
        var above = pos.above();
        var cover = world.getBlockState(above);
        return cover.getFluidState().isEmpty() && cover.getCollisionShape(world, above).isEmpty();
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            fields.clear();
            shakeAt = -100;
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (fields.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel world = mc.level;
        if (world == null) return;
        double now = world.getGameTime() + (double) event.getPartialTick();
        Vec3 eye = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var dispatcher = mc.getBlockRenderer();
        fields.removeIf(field -> now - field.born > 24 || now < field.born);
        for (Field field : fields) {
            if (field.center.distanceToSqr(eye) > 64 * 64) continue;
            for (Tile tile : field.surface) {
                double t = now - field.born - tile.distance * .68;
                if (t <= 0 || t >= 18) continue;
                double rise = t < 3 ? Math.sin(t * Math.PI / 6) : .5 + .5 * Math.cos((t - 3) * Math.PI / 15);
                double offset = HEIGHT * tile.gain * rise;
                if (offset < .008) continue;
                BlockPos pos = tile.pos;
                if (!world.hasChunkAt(pos) || world.getBlockState(pos) != tile.state || !open(world, pos)) continue;
                if (!event.getFrustum().isVisible(new net.minecraft.world.phys.AABB(pos).expandTowards(0, HEIGHT, 0)))
                    continue;
                int light = LevelRenderer.getLightColor(world, pos.above());
                pose.pushPose();
                try {
                    pose.translate(pos.getX() - eye.x, pos.getY() + offset - eye.y, pos.getZ() - eye.z);
                    pose.translate(.5, .5, .5);
                    pose.mulPose(Axis.XP.rotation((float) (tile.rx * offset)));
                    pose.mulPose(Axis.ZP.rotation((float) (tile.rz * offset)));
                    pose.translate(-.5, -.5, -.5);
                    pose.translate(.001, 0, .001);
                    pose.scale(.998F, 1F, .998F);
                    dispatcher.renderSingleBlock(tile.state, pose, GROUND, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
                } finally {
                    pose.popPose();
                }
            }
        }
        GROUND.endBatch();
    }

    private KetelGround() {
    }
}
