package com.benji.oasiso.client.sound;

import com.benji.oasiso.ModSounds;
import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.BetelEntity;
import com.benji.oasiso.common.entity.KetelEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class BrothersMusic {
    private static final double RADIUS = 25.0;
    private static final float MAX_VOLUME = 0.65F;
    private static final int FADE_IN_TICKS = 20;
    private static final int FADE_OUT_TICKS = 40;

    private static final int START_DELAY = 5;
    private static int readyTicks;
    private static ClientLevel world;
    private static Theme track;
    private static int checkIn;

    private BrothersMusic() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (world != mc.level || mc.player == null) {
            if (track != null) track.close(mc);
            track = null;
            readyTicks = 0;
            world = mc.level;
        }
        if (world == null || mc.player == null || mc.isPaused()) return;

        boolean audible = false;
        if (mc.player.isAlive() && mc.options.getSoundSourceVolume(SoundSource.MASTER) > 0F && mc.options.getSoundSourceVolume(SoundSource.MUSIC) > 0F) {
            for (var entity : world.entitiesForRendering()) {
                boolean active = (entity instanceof KetelEntity ketel && !ketel.inCutscene()) || (entity instanceof BetelEntity betel && !betel.inDuoIntro());
                if (active && entity.isAlive() && mc.player.distanceToSqr(entity) <= RADIUS * RADIUS) {
                    audible = true;
                    break;
                }
            }
        }

        if (track != null && (track.isStopped() || (--checkIn <= 0 && !mc.getSoundManager().isActive(track)))) {
            track = null;
        }
        readyTicks = audible ? Math.min(START_DELAY, readyTicks + 1) : 0;
        if (readyTicks >= START_DELAY && track == null) {
            track = new Theme();
            checkIn = 40;
            mc.getSoundManager().play(track);
        }
        if (track != null) {
            track.audible = audible;
            if (checkIn <= 0) checkIn = 20;
            mc.getMusicManager().stopPlaying();
        }
    }

    private static final class Theme extends AbstractTickableSoundInstance {
        private boolean audible = true;
        private double gain;

        Theme() {
            super(ModSounds.BROTHERS_THEME.get(), SoundSource.MUSIC, RandomSource.create());
            relative = true;
            attenuation = Attenuation.NONE;
            x = y = z = 0;
            looping = true;
            delay = 0;
            pitch = 1F;
            volume = 0F;
        }

        void close(Minecraft mc) {
            stop();
            mc.getSoundManager().stop(this);
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            gain = audible ? Math.min(1, gain + 1.0 / FADE_IN_TICKS) : Math.max(0, gain - 1.0 / FADE_OUT_TICKS);
            volume = (float) (MAX_VOLUME * gain * gain * (3 - 2 * gain));
            if (!audible && gain <= 0) stop();
        }
    }
}
