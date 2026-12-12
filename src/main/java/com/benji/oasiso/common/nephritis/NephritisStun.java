package com.benji.oasiso.common.nephritis;

import com.benji.oasiso.Oasiso;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Oasiso.MODID)
public final class NephritisStun {
    private static final String END = "oasiso.nephritisStunEnd";
    private static final String DISABLED = "oasiso.nephritisDisabledAi";

    private NephritisStun() {
    }

    static long apply(Mob mob) {
        if (mob.getAttributeBaseValue(Attributes.MAX_HEALTH) >= 200.0 || !mob.isAlive()) return 0;
        CompoundTag tag = mob.getPersistentData();
        long end = Math.max(tag.getLong(END), mob.level().getGameTime() + 60 + mob.getRandom().nextInt(81));
        tag.putLong(END, end);
        if (!mob.isNoAi()) {
            tag.putBoolean(DISABLED, true);
            mob.setNoAi(true);
        }
        mob.getNavigation().stop();
        mob.stopUsingItem();
        mob.setDeltaMovement(Vec3.ZERO);
        mob.hurtMarked = true;
        return end;
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        CompoundTag tag = mob.getPersistentData();
        if (!tag.contains(END)) return;
        if (mob.level().getGameTime() >= tag.getLong(END) || !mob.isAlive()) {
            if (tag.getBoolean(DISABLED)) mob.setNoAi(false);
            tag.remove(END);
            tag.remove(DISABLED);
            return;
        }
        mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        mob.setXxa(0);
        mob.setYya(0);
        mob.setZza(0);
        mob.setJumping(false);
    }
}
