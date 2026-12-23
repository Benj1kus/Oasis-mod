package com.benji.oasiso.client.sound;

import com.benji.oasiso.ModSounds;
import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.ScarabQueenEntity;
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
public final class ScarabQueenMusic {
    private static final double RADIUS = 25.0;
    private static final float MAX_VOLUME = 0.65F;
    private static final int FADE_IN_TICKS = 20;
    private static final int FADE_OUT_TICKS = 40;

    private static ClientLevel world;
    private static Theme track;
    private static int checkIn;

    private ScarabQueenMusic() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (world != mc.level || mc.player == null) {
            if (track != null) track.close(mc);
            track = null;
            world = mc.level;
        }
        if (world == null || mc.player == null || mc.isPaused()) return;

        boolean audible = false;
        if (mc.player.isAlive() && mc.options.getSoundSourceVolume(SoundSource.MASTER) > 0F && mc.options.getSoundSourceVolume(SoundSource.MUSIC) > 0F) {
            for (var entity : world.entitiesForRendering()) {
                if (entity instanceof ScarabQueenEntity queen && queen.showMiniBossHealthBar() && mc.player.distanceToSqr(queen) < RADIUS * RADIUS) {
                    audible = true;
                    break;
                }
            }
        }

        if (track != null && (track.isStopped() || (--checkIn <= 0 && !mc.getSoundManager().isActive(track)))) {
            track = null;
        }
        if (audible && track == null) {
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
            super(ModSounds.SCARABQ_THEME.get(), SoundSource.MUSIC, RandomSource.create());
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
