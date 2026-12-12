package com.benji.oasiso.client.renderer;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.AzazulParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AzazulParticle extends TextureSheetParticle {
    private final SpriteSet frames;
    private final boolean smoke;

    private AzazulParticle(ClientLevel world, double x, double y, double z, double vx, double vy,
                           double vz, SpriteSet frames, boolean smoke) {
        super(world, x, y, z);
        this.frames = frames;
        this.smoke = smoke;
        xd = vx;
        yd = vy + (smoke ? 0.055 : 0.08);
        zd = vz;
        friction = smoke ? 0.91F : 0.93F;
        gravity = smoke ? -0.045F : 0.19F;
        lifetime = (smoke ? 20 : 15) + random.nextInt(9);
        quadSize = (smoke ? 0.23F : 0.085F) * (0.8F + random.nextFloat() * 0.65F);
        hasPhysics = false;
        setSprite(frames.get(0, 1));
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(AzazulParticles.SPARKS, frames -> (type, world, x, y, z, vx, vy, vz) ->
                new AzazulParticle(world, x, y, z, vx, vy, vz, frames, false));
        event.registerSpriteSet(AzazulParticles.SMOKE, frames -> (type, world, x, y, z, vx, vy, vz) ->
                new AzazulParticle(world, x, y, z, vx, vy, vz, frames, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) return;
        float t = (float) age / lifetime;
        int count = smoke ? 3 : 5;
        setSprite(frames.get(Math.min(count - 1, (int) (t * count)), count - 1));
        alpha = (smoke ? 0.85F : 1.0F) * (1 - t * t);
        quadSize *= smoke ? 1.018F : 0.98F;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partial) {
        return LightTexture.FULL_BRIGHT;
    }
}
