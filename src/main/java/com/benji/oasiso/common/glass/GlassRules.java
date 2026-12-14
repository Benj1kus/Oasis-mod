package com.benji.oasiso.common.glass;

import com.benji.oasiso.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

public final class GlassRules {
    private GlassRules() {
    }

    public static final int MIN = 3, MAX = 16, SLOTS = 41;
    private static final Map<String, List<String>> VANILLA = new HashMap<>();

    private static void bind(String enchant, String... ingredients) {
        for (String item : ingredients)
            VANILLA.computeIfAbsent(item, k -> new ArrayList<>()).add(enchant);
    }

    static {
        bind("protection", "shield");
        bind("fire_protection", "lava_bucket", "blaze_powder");
        bind("projectile_protection", "arrow");
        bind("blast_protection", "tnt", "obsidian");
        bind("feather_falling", "feather", "slime_ball");
        bind("respiration", "sea_pickle", "sponge");
        bind("aqua_affinity", "prismarine_shard", "sea_lantern");
        bind("thorns", "cactus", "sweet_berries");
        bind("depth_strider", "kelp", "lily_pad");
        bind("frost_walker", "ice", "packed_ice");
        bind("vanishing_curse", "end_crystal", "ender_pearl");
        bind("binding_curse", "chain", "lead");
        bind("unbreaking", "iron_ingot", "anvil", "chipped_anvil", "damaged_anvil");
        bind("mending", "experience_bottle", "glowstone_dust");
        bind("sharpness", "flint");
        bind("smite", "glowstone", "phantom_membrane");
        bind("bane_of_arthropods", "cobweb", "spider_eye");
        bind("knockback", "piston");
        bind("fire_aspect", "flint_and_steel");
        bind("looting", "gold_nugget", "chest");
        bind("power", "bow", "bone");
        bind("punch", "snowball");
        bind("flame", "magma_cream", "fire_charge");
        bind("infinity", "arrow");
        bind("loyalty", "lead", "compass");
        bind("channeling", "lightning_rod");
        bind("impaling", "trident", "prismarine_crystals");
        bind("quick_charge", "redstone", "gunpowder");
        bind("multishot", "dispenser", "dropper", "tripwire_hook");
        bind("piercing", "pointed_dripstone");
        bind("efficiency", "redstone", "sugar");
        bind("silk_touch", "string", "cobweb");
        bind("fortune", "rabbit_foot", "emerald");
        bind("lure", "cod", "salmon", "pufferfish", "tropical_fish");
        bind("luck_of_the_sea", "nautilus_shell");
    }

    public static boolean target(ItemStack s) {
        return !s.isEmpty() && s.getCount() == 1 && s.getMaxStackSize() == 1 && !s.is(ModItems.NEPHRIYING_GLASS.get()) && !GlassMagic.active(s);
    }

    public static List<ResourceLocation> options(ItemStack s) {
        if (s.isEmpty() || s.is(ModItems.NEPHRIYING_GLASS.get()) || GlassMagic.active(s)) return List.of();
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(s.getItem());
        if (key == null) return List.of();
        if (!key.getNamespace().equals("minecraft")) {
            var ids = ForgeRegistries.ENCHANTMENTS.getKeys().stream().filter(id -> id.getNamespace().equals(key.getNamespace())).sorted().toList();
            return ids.isEmpty() ? List.of() : List.of(ids.get(Math.floorMod(key.hashCode(), ids.size())));
        }
        var names = s.getItem() instanceof HoeItem || s.is(ItemTags.LEAVES) ? List.of("sweeping") : VANILLA.getOrDefault(key.getPath(), List.of());
        return names.stream().map(path -> ResourceLocation.fromNamespaceAndPath("minecraft", path)).filter(ForgeRegistries.ENCHANTMENTS::containsKey).toList();
    }

    public static Enchantment enchant(ResourceLocation id) {
        return ForgeRegistries.ENCHANTMENTS.getValue(id);
    }
}
