package com.benji.oasiso.client.ketel;

import com.benji.oasiso.ModSounds;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class RalseiaCrater {
    private static final double DEPTH = .88, RIM = 1.16;
    private static final double RADIUS = 4.5, BOWL = 2.6;
    private static final double WAVE_TICKS = 5.0, RISE = 2.6, SETTLE = 20;
    private static final double CHIP_CHANCE = .65, GRAVITY = .075;
    private static final double LIFE = WAVE_TICKS + RISE + SETTLE + 1;
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new BufferBuilder(256 * 1024));
    private static final Deque<Field> fields = new ArrayDeque<>();
    private static long shake = -100;

    private record Chip(double vx, double vy, double vz, float size, float spinX, float spinZ) {
    }

    private record Tile(BlockPos pos, BlockState state, double height, double delay, float pitch, float yaw, float roll,
                        Chip chip) {
    }

    private record Profile(double radius, double depth, double rim, double chaos) {}
    private static final Profile DEFAULT = new Profile(RADIUS, DEPTH, RIM, 1);
    private static final Profile[] MARONETTE = {
            new Profile(2.55, .50, .64, .85),
            new Profile(3.45, .66, .84, 1.00),
            new Profile(4.85, .95, 1.23, 1.24),
            new Profile(6.30, 1.31, 1.65, 1.52),
            new Profile(6.0, 1.24, 1.52, 1.40)
    };

    private static final class Field {
        final int owner;
        final long born;
        final Vec3 origin;
        final List<Tile> tiles;
        int nextBurst;

        Field(long born, Vec3 origin, List<Tile> tiles, int owner) {
            this.owner = owner;
            this.born = born;
            this.origin = origin;
            this.tiles = tiles;
            tiles.sort(Comparator.comparingDouble(Tile::delay));
        }
    }

    private static Tile makeTile(BlockPos pos, BlockState state, Vec3 origin, double r, double nearest, Random rng, Profile profile) {
        double dx = pos.getX() + .5 - origin.x, dz = pos.getZ() + .5 - origin.z;
        double wave = Math.max(0, (r - nearest) / (profile.radius - nearest));
        double delay = wave * WAVE_TICKS;
        double lip = BOWL * (profile.radius / RADIUS) + .38 * profile.chaos * (rng.nextDouble() - .5);
        double height;
        if (r < lip) {
            double f = (r * r - nearest * nearest) / (lip * lip - nearest * nearest);
            double noise = (rng.nextDouble() - .5) * .34 * profile.chaos * Math.min(1, wave * 5);
            height = -Math.min(profile.depth, Math.max(.045, profile.depth * (1 - f) + noise));
        } else {
            double f = (r - lip) / (profile.radius - lip);
            height = profile.rim * (.12 + .88 * Math.sin(Math.PI * f * .92)) * (.70 + .60 * rng.nextDouble());
        }
        float tilt = (float) profile.chaos * (height > 0 ? .39F : .29F);
        float pitch = (rng.nextFloat() * 2 - 1) * tilt;
        float roll = (rng.nextFloat() * 2 - 1) * tilt;
        float yaw = (rng.nextFloat() * 2 - 1) * .32F;
        Chip chip = null;
        if (rng.nextDouble() < CHIP_CHANCE) {
            double angle = Math.atan2(dz, dx) + (rng.nextDouble() - .5) * 1.2;
            double speed = .065 + rng.nextDouble() * .16;
            chip = new Chip(Math.cos(angle) * speed, .40 + rng.nextDouble() * .30, Math.sin(angle) * speed, .13F + rng.nextFloat() * .21F, (rng.nextFloat() - .5F) * .94F, (rng.nextFloat() - .5F) * .94F);
        }
        return new Tile(pos, state, height, delay, pitch, yaw, roll, chip);
    }

    static void impact(Vec3 origin, int victim) {
        create(origin, victim, DEFAULT, -1, null);
    }

    static void maronette(int owner, Vec3[] centers, int stage) {
        if (stage > 0) fields.removeIf(f -> f.owner == owner);
        for (Vec3 center : centers)
            create(center, -1, MARONETTE[stage], owner, centers);
    }

    private static boolean nearerOther(BlockPos p, Vec3 center, Vec3[] centers, double radius) {
        for (Vec3 other : centers) {
            if (other == center) continue;
            double d = Math.hypot(p.getX() + .5 - other.x, p.getZ() + .5 - other.z);
            if (d < radius || (d == radius && (other.x < center.x || other.x == center.x && other.z < center.z))) return true;
        }
        return false;
    }

    private static void create(Vec3 origin, int victim, Profile profile, int owner, Vec3[] centers) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        long now = level.getGameTime();
        if (mc.player != null && mc.player.getId() == victim) shake = now;
        BlockPos base = BlockPos.containing(origin.add(0, -.06, 0));
        double nearest = Math.hypot(base.getX() + .5 - origin.x, base.getZ() + .5 - origin.z);
        List<Tile> tiles = new ArrayList<>();
        var rng = new Random(base.asLong() ^ now);
        int extent = (int) Math.ceil(profile.radius);
        for (int x = -extent; x <= extent; x++)
            for (int z = -extent; z <= extent; z++) {
                BlockPos col = base.offset(x, 0, z);
                double r = Math.hypot(col.getX() + .5 - origin.x, col.getZ() + .5 - origin.z);
                if (r > profile.radius || !level.hasChunkAt(col)) continue;
                if (centers != null && nearerOther(col, origin, centers, r)) continue;
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos pos = col.offset(0, dy, 0);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.canBeReplaced()) continue;
                    if (state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getRenderShape() != RenderShape.MODEL || !state.isSolidRender(level, pos) || !state.isCollisionShapeFullBlock(level, pos) || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty())
                        break;
                    tiles.add(makeTile(pos, state, origin, r, nearest, rng, profile));
                    break;
                }
            }
        if (profile == DEFAULT) {
            var sound = level.random.nextBoolean()
                    ? ModSounds.KETEL_IMPACT1.get()
                    : ModSounds.KETEL_IMPACT2.get();
            level.playLocalSound(origin.x, origin.y, origin.z, sound, SoundSource.HOSTILE, 1.0F, 1.0F, false);
        }
        if (fields.size() >= 6) fields.removeFirst();
        fields.addLast(new Field(now, origin, tiles, owner));
    }

    @SubscribeEvent
    public static void dust(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || fields.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || mc.isPaused()) return;
        long now = level.getGameTime();
        fields.removeIf(f -> now - f.born >= LIFE || now < f.born);
        for (Field field : fields) {
            while (field.nextBurst < field.tiles.size()) {
                Tile tile = field.tiles.get(field.nextBurst);
                if (now - field.born < tile.delay) break;
                field.nextBurst++;
                BlockPos p = tile.pos;
                if (!level.hasChunkAt(p) || level.getBlockState(p) != tile.state) continue;
                var dust = new BlockParticleOption(ParticleTypes.BLOCK, tile.state).setPos(p);
                double dx = p.getX() + .5 - field.origin.x, dz = p.getZ() + .5 - field.origin.z;
                for (int i = 0; i < 2; i++) {
                    level.addParticle(dust, p.getX() + level.random.nextDouble(), p.getY() + 1.06, p.getZ() + level.random.nextDouble(), dx * .055, .23 + level.random.nextDouble() * .37, dz * .055);
                }
            }
        }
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
        Vec3 eye = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        for (Field f : fields) {
            if (eye.distanceToSqr(f.origin) > 64 * 64) continue;
            for (Tile tile : f.tiles) {
                double t = now - f.born - tile.delay;
                if (t <= 0) break;
                BlockPos p = tile.pos;
                if (t >= RISE + SETTLE || !level.hasChunkAt(p) || level.getBlockState(p) != tile.state) continue;
                int light = LevelRenderer.getLightColor(level, p.above());
                double k = lift(t);
                double h = tile.height * k;
                if (h < -.004) {
                    recess(mc, tile, eye, pose, light, -h, k);
                } else if (h > .004) {
                    double x = p.getX() + .5 - eye.x, y = p.getY() + .5 - eye.y, z = p.getZ() + .5 - eye.z;
                    if (h > 1.55) block(mc, pose, tile.state, light, x, y + h - 1.52, z, 0, 0, 0, .81F, 1F, .81F);
                    if (h > .55) block(mc, pose, tile.state, light, x, y + h - .55, z, 0, 0, 0, .83F, 1F, .83F);
                    block(mc, pose, tile.state, light, x, y + h, z, tile.pitch * k, tile.yaw * k, tile.roll * k, .998F, 1F, .998F);
                }
                if (tile.chip != null) debris(mc, tile, eye, pose, light, t);
            }
        }
        BUFFERS.endBatch();
    }

    private static double lift(double t) {
        if (t <= 0 || t >= RISE + SETTLE) return 0;
        return t < RISE ? Math.sin(t * Math.PI / (2 * RISE)) : .5 + .5 * Math.cos((t - RISE) * Math.PI / SETTLE);
    }

    private static void debris(Minecraft mc, Tile tile, Vec3 eye, PoseStack pose, int light, double t) {
        Chip c = tile.chip;
        double launch = tile.height > 0 ? RISE * .66 : 0;
        double age = t - launch;
        double startHeight = tile.height * lift(launch);
        double flight = (c.vy + Math.sqrt(c.vy * c.vy + 2 * GRAVITY * startHeight)) / GRAVITY;
        if (age <= 0 || age >= flight) return;
        float size = c.size * (float) Math.min(1, (flight - age) / 3);
        double y = tile.pos.getY() + 1.08 + startHeight + age * (c.vy - .5 * GRAVITY * age);
        block(mc, pose, tile.state, light, tile.pos.getX() + .5 + c.vx * age - eye.x, y - eye.y, tile.pos.getZ() + .5 + c.vz * age - eye.z, tile.pitch + c.spinX * age, tile.yaw + .17 * age, tile.roll + c.spinZ * age, size, size * .64F, size * .82F);
    }

    private static void block(Minecraft mc, PoseStack pose, BlockState state, int light, double x, double y, double z, double pitch, double yaw, double roll, float sx, float sy, float sz) {
        pose.pushPose();
        try {
            pose.translate(x, y, z);
            pose.mulPose(Axis.YP.rotation((float) yaw));
            pose.mulPose(Axis.XP.rotation((float) pitch));
            pose.mulPose(Axis.ZP.rotation((float) roll));
            pose.scale(sx, sy, sz);
            pose.translate(-.5, -.5, -.5);
            mc.getBlockRenderer().renderSingleBlock(state, pose, BUFFERS, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        } finally {
            pose.popPose();
        }
    }

    private static void recess(Minecraft mc, Tile tile, Vec3 eye, PoseStack pose, int light, double depth, double k) {
        BlockPos p = tile.pos;
        double y = p.getY() + 1 - eye.y;
        if (y >= -.04) return;
        double x = p.getX() - eye.x, z = p.getZ() - eye.z;
        var model = mc.getBlockRenderer().getBlockModel(tile.state);
        var faces = model.getQuads(tile.state, Direction.UP, RandomSource.create(p.asLong()));
        TextureAtlasSprite sprite = faces.isEmpty() ? model.getParticleIcon() : faces.get(0).getSprite();
        int tint = faces.isEmpty() || !faces.get(0).isTinted() ? 0xffffff : mc.getBlockColors().getColor(tile.state, mc.level, p, faces.get(0).getTintIndex());
        VertexConsumer b = BUFFERS.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
        float shade = (float) (1 - .49 * depth);
        double plane = y + .006;
        double yaw = tile.yaw * k, cs = Math.cos(yaw), sn = Math.sin(yaw);
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < 4; i++) {
                boolean u = i >= 2, v = i == 1 || i == 2;
                double a = u ? .5 : -.5, d = v ? .5 : -.5;
                double px = a, pz = d;
                float value = shade * .50F;
                if (layer == 1) {
                    double drop = Math.max(0, depth + k * (tile.pitch * d - tile.roll * a));
                    double parallax = Math.min(drop / (drop - y), .28 * k / Math.max(1, Math.hypot(x + .5, z + .5)));
                    double rx = (a * cs + d * sn) * (1 - .09 * k);
                    double rz = (d * cs - a * sn) * (1 - .09 * k);
                    px = clamp(rx - (x + .5 + rx) * parallax);
                    pz = clamp(rz - (z + .5 + rz) * parallax);
                    value = (float) Math.min(1, shade + .30 * (depth - drop));
                }
                b.vertex(pose.last().pose(), (float) (x + .5 + px), (float) (plane + layer * .003), (float) (z + .5 + pz)).color((int) ((tint >> 16 & 255) * value), (int) ((tint >> 8 & 255) * value), (int) ((tint & 255) * value), 255).uv(u ? sprite.getU1() : sprite.getU0(), v ? sprite.getV1() : sprite.getV0()).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.last().normal(), 0, 1, 0).endVertex();
            }
        }
    }

    private static double clamp(double n) {
        return Math.max(-.5, Math.min(.5, n));
    }
}
