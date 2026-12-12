package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.nephritis.NephritisProjectile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AzavilLoot {
    private final List<ItemStack> inventory = new ArrayList<>();
    private final Map<UUID, Integer> pending = new LinkedHashMap<>();
    private long collectUntil;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof AzavilEntity hunter) || !(event.getSource().getDirectEntity() instanceof NephritisProjectile) || !AzavilEntity.isPrey(event.getEntity()) || !hunter.isAlive() || hunter.level().isClientSide)
            return;

        AzavilLoot loot = hunter.loot;
        for (ItemEntity drop : event.getDrops()) {
            if (!drop.getItem().isEmpty()) loot.pending.put(drop.getUUID(), drop.getItem().getCount());
        }
        loot.collectUntil = hunter.level().getGameTime() + 240;
    }

    ItemEntity nearest(AzavilEntity hunter, long now) {
        if (now >= collectUntil) pending.clear();
        if (pending.isEmpty()) return null;
        ServerLevel level = (ServerLevel) hunter.level();
        ItemEntity nearest = null;
        double best = Double.MAX_VALUE;
        var entries = pending.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            Entity entity = level.getEntity(entry.getKey());
            if (!(entity instanceof ItemEntity item) || !item.isAlive() || item.getItem().isEmpty()) {
                entries.remove();
                continue;
            }
            double distance = hunter.distanceToSqr(item);
            if (distance <= 1.65 * 1.65 && hunter.hasLineOfSight(item)) {
                collect(hunter, item, entry.getValue());
                entries.remove();
            } else if (distance < best) {
                nearest = item;
                best = distance;
            }
        }
        return nearest;
    }

    private void collect(AzavilEntity hunter, ItemEntity item, int originalCount) {
        ItemStack remaining = item.getItem().copy();
        ItemStack collected = remaining.split(originalCount);
        hunter.take(item, collected.getCount());
        if (remaining.isEmpty()) item.discard();
        else item.setItem(remaining);
        hunter.playSound(SoundEvents.ITEM_PICKUP, 0.3F, 1.2F);
        for (ItemStack stack : inventory) {
            if (!ItemStack.isSameItemSameTags(stack, collected)) continue;
            int moved = Math.min(stack.getMaxStackSize() - stack.getCount(), collected.getCount());
            if (moved <= 0) continue;
            stack.grow(moved);
            collected.shrink(moved);
            if (collected.isEmpty()) return;
        }
        inventory.add(collected);
    }

    boolean hasItems() {
        return !inventory.isEmpty();
    }

    void dropAll(AzavilEntity hunter) {
        for (ItemStack stack : inventory) hunter.spawnAtLocation(stack);
        inventory.clear();
        pending.clear();
    }

    void save(CompoundTag tag) {
        ListTag stacks = new ListTag();
        for (ItemStack stack : inventory) stacks.add(stack.save(new CompoundTag()));
        tag.put("AzavilLoot", stacks);
        ListTag jobs = new ListTag();
        pending.forEach((id, count) -> {
            CompoundTag job = new CompoundTag();
            job.putUUID("Item", id);
            job.putInt("Count", count);
            jobs.add(job);
        });
        tag.put("AzavilPickup", jobs);
        tag.putLong("AzavilPickupUntil", collectUntil);
    }

    void load(CompoundTag tag) {
        inventory.clear();
        ListTag stacks = tag.getList("AzavilLoot", Tag.TAG_COMPOUND);
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = ItemStack.of(stacks.getCompound(i));
            if (!stack.isEmpty()) inventory.add(stack);
        }
        pending.clear();
        ListTag jobs = tag.getList("AzavilPickup", Tag.TAG_COMPOUND);
        for (int i = 0; i < jobs.size(); i++) {
            CompoundTag job = jobs.getCompound(i);
            if (job.hasUUID("Item") && job.getInt("Count") > 0) {
                pending.put(job.getUUID("Item"), job.getInt("Count"));
            }
        }
        collectUntil = tag.getLong("AzavilPickupUntil");
    }
}
