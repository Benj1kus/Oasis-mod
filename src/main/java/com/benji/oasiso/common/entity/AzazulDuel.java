package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.block.AzazulBlock;
import com.benji.oasiso.registry.ModBlocks;
import com.benji.oasiso.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.UUID;

public final class AzazulDuel {
    private static final int SELECT_TICKS = 200;
    private static final int JOIN_TICKS = 60;
    private static final int RADIUS = 10;
    private final ServerLevel level;
    private final BlockPos statue;
    private final AzavilWarEntity[] fighters;
    private final UUID[] owners = new UUID[2];
    private long deadline;
    private int first = -1;
    private boolean fighting;
    private boolean closed;
    private AzavilWarEntity winner;

    private AzazulDuel(ServerLevel level, BlockPos pos, AzavilWarEntity a, AzavilWarEntity b) {
        this.level = level;
        statue = pos.immutable();
        fighters = new AzavilWarEntity[]{a, b};
        deadline = level.getGameTime() + SELECT_TICKS;
    }

    public static void open(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "azavil_war"));
        if (type == null || !(type.create(level) instanceof AzavilWarEntity a) || !(type.create(level) instanceof AzavilWarEntity b)) {
            player.displayClientMessage(Component.literal("Не удалось создать бойцов. Проверь регистрацию oasiso:azavil_war."), true);
            return;
        }

        var pads = new ArrayList<BlockPos>();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-RADIUS, -RADIUS, -RADIUS), pos.offset(RADIUS, RADIUS, RADIUS))) {
            if (p.distSqr(pos) <= RADIUS * RADIUS && level.hasChunkAt(p) && level.getBlockState(p).is(ModBlocks.NEPHRITIS_COMPRESSED.get()))
                pads.add(p.immutable());
        }
        pads.sort(Comparator.comparingDouble(p -> p.distSqr(pos)));
        int placed = 0;
        for (BlockPos pad : pads) {
            AzavilWarEntity mob = placed == 0 ? a : b;
            mob.moveTo(pad.getX() + 0.5, pad.getY() + 1, pad.getZ() + 0.5, 0, 0);
            if (!level.noCollision(mob) || !level.getEntities(mob, mob.getBoundingBox(), e -> e.isAlive() && e.isPickable()).isEmpty())
                continue;
            if (placed == 1 && a.getBoundingBox().intersects(b.getBoundingBox())) continue;
            if (++placed == 2) break;
        }
        if (placed < 2) {
            player.displayClientMessage(Component.literal("Нужны две свободные площадки из сжатого нефрита в радиусе 10 блоков."), true);
            return;
        }
        AzazulDuel duel = new AzazulDuel(level, pos, a, b);
        a.enterDuel(duel, b);
        b.enterDuel(duel, a);
        duel.sync();
        if (!level.addFreshEntity(a) || !level.addFreshEntity(b)) {
            a.discard();
            b.discard();
            return;
        }
        level.setBlockAndUpdate(pos, state.setValue(AzazulBlock.ACTIVE, true));
        level.scheduleTick(pos, state.getBlock(), 1);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.35F);
        AzazulParticles.sparks(level, pos);
        AzazulParticles.smoke(level, a);
        AzazulParticles.smoke(level, b);
        player.displayClientMessage(Component.literal("Выбери бойца правой кнопкой мыши"), true);
    }

    private static AzazulDuel find(ServerLevel level, BlockPos pos) {
        for (AzavilWarEntity fighter : level.getEntitiesOfClass(AzavilWarEntity.class, new AABB(pos).inflate(18))) {
            if (fighter.duel != null && fighter.duel.statue.equals(pos) && !fighter.duel.closed) return fighter.duel;
        }
        return null;
    }

    public static void tickAt(ServerLevel level, BlockPos pos) {
        AzazulDuel duel = find(level, pos);
        if (duel == null) {
            reset(level, pos);
            return;
        }
        duel.tick();
        if (!duel.closed) level.scheduleTick(pos, level.getBlockState(pos).getBlock(), 1);
    }

    public static void cancelAt(ServerLevel level, BlockPos pos) {
        AzazulDuel duel = find(level, pos);
        if (duel != null) duel.close();
    }

    boolean valid(AzavilWarEntity fighter) {
        return !closed && fighter.level() == level && level.hasChunkAt(statue) && fighter.distanceToSqr(Vec3.atCenterOf(statue)) <= 16 * 16 && level.getBlockState(statue).getBlock() instanceof AzazulBlock && level.getBlockState(statue).getValue(AzazulBlock.ACTIVE);
    }

    boolean fighting() {
        return fighting && !closed && winner == null;
    }

    private void sync() {
        for (int i = 0; i < 2; i++) {
            fighters[i].syncDuel(owners[i], owners[1 - i], fighting, i == first);
        }
    }

    void select(AzavilWarEntity fighter, Player player) {
        if (closed || fighting || level.getGameTime() >= deadline || player.isSpectator() || !player.isAlive() || !valid(fighter))
            return;
        int side = fighter == fighters[0] ? 0 : 1;
        UUID id = player.getUUID();
        if (id.equals(owners[0]) || id.equals(owners[1])) return;
        if (owners[side] != null) {
            player.displayClientMessage(Component.literal("Этот боец уже выбран"), true);
            return;
        }
        owners[side] = id;
        level.playSound(null, fighter.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.3F);
        if (first >= 0) {
            begin();
            return;
        }
        first = side;
        boolean another = level.players().stream().anyMatch(p -> p != player && p.isAlive() && !p.isSpectator() && p.distanceToSqr(Vec3.atCenterOf(statue)) <= 16 * 16);
        if (another) {
            deadline = level.getGameTime() + JOIN_TICKS;
            sync();
        } else begin();
    }

    private void begin() {
        fighting = true;
        refreshCombatTimeout();
        sync();
        fighters[0].beginDuel(level.random.nextInt(6));
        fighters[1].beginDuel(level.random.nextInt(6));
    }

    void refreshCombatTimeout() {
        deadline = level.getGameTime() + 20 * 30;
    }

    private void tick() {
        long now = level.getGameTime();
        if (winner != null) {
            if (now >= deadline || !winner.isAlive()) close();
            return;
        }
        for (AzavilWarEntity fighter : fighters) {
            if (!fighter.isAlive() || !valid(fighter)) {
                close();
                return;
            }
        }
        if (now >= deadline) {
            if (!fighting && first >= 0) begin();
            else close();
        }
    }

    void knockedOut(AzavilWarEntity loser) {
        if (!fighting()) return;
        int side = loser == fighters[0] ? 1 : 0;
        winner = fighters[side];
        deadline = winner.celebrate();
        if (owners[side] == null) return;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owners[side]);
        if (player == null) return;
        ItemStack reward = new ItemStack(ModItems.SCARAB_CORE.get());
        if (!player.getInventory().add(reward)) player.drop(reward, false);
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.55F);
    }

    private void close() {
        if (closed) return;
        closed = true;
        for (AzavilWarEntity mob : fighters) {
            if (!mob.isRemoved()) {
                if (mob.isAlive()) AzazulParticles.smoke(level, mob);
                mob.discard();
            }
        }
        if (level.hasChunkAt(statue)) reset(level, statue);
    }

    private static void reset(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof AzazulBlock && state.getValue(AzazulBlock.ACTIVE)) {
            level.setBlockAndUpdate(pos, state.setValue(AzazulBlock.ACTIVE, false));
        }
    }
}
