package com.benji.oasiso.client.ketel;

import com.benji.oasiso.Oasiso;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class RalseiaCrater {
    private static final double DEPTH = .88, RIM = .33;
    private static final int LIFE = 26;
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new BufferBuilder(256 * 1024));
    private static final Deque<Field> fields = new ArrayDeque<>();
    private static long shake = -100;

    private record Tile(BlockPos pos, BlockState state, double height, double radius, float tilt) {
    }

    private record Field(long born, Vec3 origin, List<Tile> tiles) {
    }

    static void impact(Vec3 origin, int victim) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        long now = level.getGameTime();
        if (mc.player != null && mc.player.getId() == victim) shake = now;
        BlockPos base = BlockPos.containing(origin.add(0, -.06, 0));
        List<Tile> tiles = new ArrayList<>();
        var rng = new Random(base.asLong() ^ now);
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                BlockPos col = base.offset(x, 0, z);
                double r = Math.hypot(col.getX() + .5 - origin.x, col.getZ() + .5 - origin.z);
                if (r > 4.5 || !level.hasChunkAt(col)) continue;
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos pos = col.offset(0, dy, 0);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.canBeReplaced()) continue;
                    if (state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getRenderShape() != RenderShape.MODEL || !state.isSolidRender(level, pos) || !state.isCollisionShapeFullBlock(level, pos) || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty())
                        break;
                    double h = r < 2.6 ? -DEPTH * (1 - r * r / 6.76) : RIM * Math.sin(Math.PI * (r - 2.6) / 1.9);
                    tiles.add(new Tile(pos, state, h * (.9 + .2 * rng.nextDouble()), r, rng.nextFloat() - .5F));
                    for (int i = 0; i < 2; i++) {
                        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state).setPos(pos), pos.getX() + rng.nextDouble(), pos.getY() + 1.04, pos.getZ() + rng.nextDouble(), x * .06, .18 + rng.nextDouble() * .36, z * .06);
                    }
                    break;
                }
            }
        if (fields.size() >= 6) fields.removeFirst();
        fields.addLast(new Field(now, origin, tiles));
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        double t = level.getGameTime() - shake + event.getPartialTick();
        if (t < 0 || t >= 10) return;
        double a = 4.2 * Math.pow(1 - t / 10, 2);
        event.setPitch(event.getPitch() + (float) (a * Math.cos(t * 2.4)));
        event.setRoll(event.getRoll() + (float) (a * .54 * Math.sin(t * 2.9)));
        event.setYaw(event.getYaw() + (float) (a * .43 * Math.sin(t * 3.7)));
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            fields.clear();
            shake = -100;
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (fields.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        double now = level.getGameTime() + (double) event.getPartialTick();
        fields.removeIf(f -> now - f.born >= LIFE || now < f.born);
        Vec3 eye = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        for (Field f : fields) {
            if (eye.distanceToSqr(f.origin) > 64 * 64) continue;
            f.tiles.sort(Comparator.comparingDouble(t -> -eye.distanceToSqr(Vec3.atCenterOf(t.pos))));
            for (Tile tile : f.tiles) {
                BlockPos p = tile.pos;
                double t = now - f.born - tile.radius * .55;
                if (t <= 0 || t >= 23 || !level.hasChunkAt(p) || level.getBlockState(p) != tile.state) continue;
                double k = t < 3 ? Math.sin(t * Math.PI / 6) : .5 + .5 * Math.cos((t - 3) * Math.PI / 20);
                double h = tile.height * k;
                if (Math.abs(h) < .004) continue;
                int light = LevelRenderer.getLightColor(level, p.above());
                if (h < 0) {
                    recess(mc, tile, eye, pose, light, -h);
                    continue;
                }
                pose.pushPose();
                try {
                    pose.translate(p.getX() + .5 - eye.x, p.getY() + .5 + h - eye.y, p.getZ() + .5 - eye.z);
                    pose.mulPose(Axis.XP.rotation((float) (h * tile.tilt)));
                    pose.mulPose(Axis.ZP.rotation((float) (-h * tile.tilt * .63)));
                    pose.scale(.998F, 1, .998F);
                    pose.translate(-.5, -.5, -.5);
                    mc.getBlockRenderer().renderSingleBlock(tile.state, pose, BUFFERS, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
                } finally {
                    pose.popPose();
                }
            }
        }
        BUFFERS.endBatch();
    }

    private static void recess(Minecraft mc, Tile tile, Vec3 eye, PoseStack pose, int light, double depth) {
        BlockPos p = tile.pos;
        double y = p.getY() + 1 - eye.y;
        if (y >= -.04) return;
        double x = p.getX() - eye.x, z = p.getZ() - eye.z;
        var model = mc.getBlockRenderer().getBlockModel(tile.state);
        var faces = model.getQuads(tile.state, Direction.UP, RandomSource.create(p.asLong()));
        TextureAtlasSprite sprite = faces.isEmpty() ? model.getParticleIcon() : faces.get(0).getSprite();
        int tint = faces.isEmpty() || !faces.get(0).isTinted() ? 0xffffff : mc.getBlockColors().getColor(tile.state, mc.level, p, faces.get(0).getTintIndex());
        VertexConsumer b = BUFFERS.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
        double scale = -y / (depth - y);
        double inset = Math.max(1, Math.hypot(x + .5, z + .5) * (1 - scale) / .42);
        scale = 1 - (1 - scale) / inset;
        float shade = (float) (1 - .49 * depth);
        double plane = y + .006;
        face(b, pose, sprite, light, tint, shade * .58F, x, plane, z, 1);
        face(b, pose, sprite, light, tint, shade, x * scale, plane + .003, z * scale, scale);
    }

    private static void face(VertexConsumer b, PoseStack pose, TextureAtlasSprite s, int light, int tint, float shade, double x, double y, double z, double size) {
        for (int i = 0; i < 4; i++) {
            boolean u = i >= 2, v = i == 1 || i == 2;
            b.vertex(pose.last().pose(), (float) (x + (u ? size : 0)), (float) y, (float) (z + (v ? size : 0))).color((int) ((tint >> 16 & 255) * shade), (int) ((tint >> 8 & 255) * shade), (int) ((tint & 255) * shade), 255).uv(u ? s.getU1() : s.getU0(), v ? s.getV1() : s.getV0()).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.last().normal(), 0, 1, 0).endVertex();
        }
    }
}
