package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = Oasiso.MODID)
public final class AzavilCoins extends SavedData {
    private final Map<UUID, Integer> reserved = new HashMap<>();
    private final Map<UUID, Integer> pending = new HashMap<>();

    static AzavilCoins get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(AzavilCoins::load, AzavilCoins::new, "oasiso_azavil_coins");
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        pending.forEach((id, n) -> tag.putInt(id.toString(), n));
        reserved.forEach((id, n) -> tag.putInt(id.toString(), n + pending.getOrDefault(id, 0)));
        return tag;
    }

    private static AzavilCoins load(CompoundTag tag) {
        AzavilCoins coins = new AzavilCoins();
        for (String key : tag.getAllKeys()) {
            if (tag.getInt(key) > 0) coins.pending.put(UUID.fromString(key), tag.getInt(key));
        }
        return coins;
    }

    void reserve(UUID id, int n) {
        reserved.merge(id, n, Integer::sum);
        setDirty();
    }

    void release(UUID id, int n) {
        reserved.computeIfPresent(id, (key, total) -> total <= n ? null : total - n);
        setDirty();
    }

    void pay(ServerLevel level, UUID id, int amount, boolean win) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        if (player == null || !player.isAlive() || player.isRemoved()) {
            pending.merge(id, amount, Integer::sum);
            setDirty();
            return;
        }
        while (amount > 0) {
            int count = Math.min(32, amount);
            ItemStack coins = new ItemStack(ModItems.AZAVIL_COIN.get(), count);
            player.getInventory().add(coins);
            if (!coins.isEmpty()) player.drop(coins, false);
            amount -= count;
        }
        if (win) player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.55F);
    }

    private static void claim(PlayerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        AzavilCoins data = get(player.serverLevel());
        Integer n = data.pending.remove(player.getUUID());
        if (n != null) {
            data.setDirty();
            data.pay(player.serverLevel(), player.getUUID(), n, false);
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        claim(event);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        claim(event);
    }

    @SubscribeEvent
    public static void removed(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof AzavilWarEntity war && war.duel != null && event.getLevel() instanceof ServerLevel level) {
            AzazulDuel duel = war.duel;
            level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount(), duel::interrupted));
        }
    }
}
