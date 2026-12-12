package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AzazulParticles {
    public static final SimpleParticleType SPARKS = new SimpleParticleType(false);
    public static final SimpleParticleType SMOKE = new SimpleParticleType(false);

    private AzazulParticles() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.PARTICLE_TYPES, helper -> {
            helper.register(ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "azazul_sparks"), SPARKS);
            helper.register(ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "azazul_smoke"), SMOKE);
        });
    }

    static void sparks(ServerLevel level, BlockPos pos) {
        level.sendParticles(SPARKS, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 44, 0.17, 0.32, 0.17, 0.13);
    }

    static void smoke(ServerLevel level, AzavilWarEntity fighter) {
        level.sendParticles(SMOKE, fighter.getX(), fighter.getY(0.45), fighter.getZ(), 32, 0.32, fighter.getBbHeight() * 0.32, 0.32, 0.055);
    }
}
