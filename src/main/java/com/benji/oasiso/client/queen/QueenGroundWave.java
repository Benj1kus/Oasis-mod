package com.benji.oasiso.client.queen;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.ScarabQueenEntity;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class QueenGroundWave {
    private static final double HEIGHT = .27;
    private static final double SPEED = 1.40;
    private static final double WIDTH = 4.8;
    private static final int RADIUS = ScarabQueenEntity.STEP_RADIUS;
    private static final double LIFE = (RADIUS + WIDTH) / SPEED;
    private static final MultiBufferSource.BufferSource GROUND = MultiBufferSource.immediate(new BufferBuilder(512 * 1024));
    private static final Map<Integer, Field> fields = new HashMap<>();

    private record Tile(BlockPos pos, BlockState state, double distance, double gain) {
    }

    private static final class Field {
        final ScarabQueenEntity queen;
        final Vec3 center;
        final List<Tile> surface = new ArrayList<>();
        final ArrayDeque<Long> pulses = new ArrayDeque<>();

        Field(ScarabQueenEntity queen, ClientLevel world) {
            this.queen = queen;
            center = queen.position();
            BlockPos base = queen.blockPosition().below();
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS; z++) {
                    BlockPos column = base.offset(x, 0, z);
                    double r = Math.hypot(column.getX() + .5 - center.x, column.getZ() + .5 - center.z);
                    if (r > RADIUS || !world.hasChunkAt(column)) continue;
                    for (int y = 3; y >= -3; y--) {
                        BlockPos pos = column.offset(0, y, 0);
                        BlockState state = world.getBlockState(pos);
                        if (state.isAir() || state.canBeReplaced()) continue;
                        if (!state.hasBlockEntity() && state.getFluidState().isEmpty() && state.getRenderShape() == RenderShape.MODEL && state.isSolidRender(world, pos) && state.isCollisionShapeFullBlock(world, pos) && open(world, pos)) {
                            double gain = (.82 + .18 * Math.sin(2.4 * x + z)) * Mth.clamp((RADIUS - r) / 2.5, 0, 1);
                            surface.add(new Tile(pos, state, r + .21 * Math.sin(x * .83 + z * .52), gain));
                        }
                        break;
                    }
                }
            }
        }
    }

    private static boolean open(ClientLevel world, BlockPos pos) {
        var above = pos.above();
        var cover = world.getBlockState(above);
        return cover.getFluidState().isEmpty() && cover.getCollisionShape(world, above).isEmpty();
    }

    public static void stomp(ScarabQueenEntity queen) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || queen.level() != mc.level || !queen.isAlive() || queen.position().distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) > 56 * 56)
            return;
        Field field = fields.get(queen.getId());
        if (field == null || field.queen != queen || field.center.distanceToSqr(queen.position()) > 2.25) {
            field = new Field(queen, mc.level);
            fields.put(queen.getId(), field);
        }
        long tick = mc.level.getGameTime();
        if (field.pulses.isEmpty() || field.pulses.getLast() != tick) field.pulses.addLast(tick);
    }

    private static double lift(double age, double distance) {
        double t = (age * SPEED - distance) / WIDTH;
        if (t <= 0 || t >= 1) return 0;
        double s = Math.sin(t * Math.PI);
        return HEIGHT * s * s;
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) fields.clear();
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
        var it = fields.values().iterator();
        while (it.hasNext()) {
            Field field = it.next();
            var pulses = field.pulses;
            while (!pulses.isEmpty() && now - pulses.getFirst() > LIFE) pulses.removeFirst();
            if (field.queen.level() != world || !field.queen.isAlive() || pulses.isEmpty() || now < pulses.getLast()) {
                it.remove();
                continue;
            }
            if (field.center.distanceToSqr(eye) > 56 * 56) continue;
            for (Tile tile : field.surface) {
                double offset = 0;
                for (long start : pulses) offset = Math.max(offset, lift(now - start, tile.distance));
                offset *= tile.gain;
                if (offset < .008) continue;
                BlockPos pos = tile.pos;
                if (!world.hasChunkAt(pos) || world.getBlockState(pos) != tile.state || !open(world, pos)) continue;
                if (!event.getFrustum().isVisible(new net.minecraft.world.phys.AABB(pos).expandTowards(0, HEIGHT, 0)))
                    continue;
                int light = LevelRenderer.getLightColor(world, pos.above());
                pose.pushPose();
                try {
                    pose.translate(pos.getX() - eye.x, pos.getY() + offset - eye.y, pos.getZ() - eye.z);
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

    private QueenGroundWave() {
    }
}
