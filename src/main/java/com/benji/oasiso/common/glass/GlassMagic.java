package com.benji.oasiso.common.glass;

import com.benji.oasiso.Oasiso;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.thread.EffectiveSide;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = Oasiso.MODID)
public final class GlassMagic {
    private static final String KEY = "oasiso:glass";
    private static volatile long serverTime, clientTime;
    // Keep the timestamp briefly after expiry, without extending any enchantment.
    public static final int DISSOLVE_TICKS = 24;

    private GlassMagic() {
    }

    @SubscribeEvent
    public static void time(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        if (event.level.isClientSide) clientTime = event.level.getGameTime();
        else if (event.level.dimension() == net.minecraft.world.level.Level.OVERWORLD)
            serverTime = event.level.getGameTime();
    }

    private static long now() {
        return EffectiveSide.get().isClient() ? clientTime : serverTime;
    }

    public static long remaining(ItemStack stack) {
        CompoundTag data = stack.getTagElement(KEY);
        return data == null ? 0 : Math.max(0, data.getLong("Until") - now());
    }

    /** -1 for no outline, 0 while charged, then 0..1 for the last visual fragments. */
    public static float outlinePhase(ItemStack stack, float partialTick) {
        CompoundTag data = stack.getTagElement(KEY);
        if (data == null || !data.contains("Until") || data.getCompound("Effects").isEmpty()) return -1F;
        long age = clientTime - data.getLong("Until");
        if (age < 0) return 0F;
        if (age >= DISSOLVE_TICKS) return -1F;
        return (age + partialTick) / DISSOLVE_TICKS;
    }

    public static boolean active(ItemStack stack) {
        return remaining(stack) > 0;
    }

    static void apply(ServerPlayer p, ItemStack stack, Collection<ResourceLocation> ids, int minutes, int level) {
        CompoundTag data = new CompoundTag();
        CompoundTag effects = new CompoundTag();
        for (ResourceLocation id : ids) effects.putInt(id.toString(), level);
        data.put("Effects", effects);
        data.putLong("Until", p.serverLevel().getServer().overworld().getGameTime() + minutes * 1200L);
        stack.getOrCreateTag().put(KEY, data);
    }

    public static int level(ItemStack stack, Enchantment enchant, int base) {
        if (!active(stack)) return base;
        ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(enchant);
        if (id == null) return base;
        return Math.max(base, stack.getTagElement(KEY).getCompound("Effects").getInt(id.toString()));
    }

    public static Map<Enchantment, Integer> effects(ItemStack stack) {
        if (!active(stack)) return Map.of();
        CompoundTag values = stack.getTagElement(KEY).getCompound("Effects");
        Map<Enchantment, Integer> result = new LinkedHashMap<>();
        for (String key : values.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            Enchantment e = id == null ? null : GlassRules.enchant(id);
            if (e != null) result.put(e, values.getInt(key));
        }
        return result;
    }

    @SubscribeEvent
    public static void clean(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || (p.tickCount % 20) != 0)
            return;
        var inventory = p.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack s = inventory.getItem(i);
            CompoundTag data = s.getTagElement(KEY);
            if (data != null && serverTime - data.getLong("Until") >= DISSOLVE_TICKS) {
                s.removeTagKey(KEY);
                inventory.setChanged();
            }
        }
    }
}
