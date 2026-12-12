package com.benji.oasiso.common.nephritis;

import com.benji.oasiso.Oasiso;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class NephritisShake {
    private static final Set<LivingEntity> SHAKING = Collections.newSetFromMap(new IdentityHashMap<>());

    private NephritisShake() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        if (!(event.getEntity() instanceof Mob mob) || !mob.isNoAi() || !mob.isAlive()) return;
        long now = mob.level().getGameTime();
        for (NephritisProjectile spear : mob.level().getEntitiesOfClass(NephritisProjectile.class, mob.getBoundingBox().inflate(1.5))) {
            if (spear.impact().getLong("Stun") <= now || spear.attachedTo() != mob) continue;
            double t = mob.tickCount + event.getPartialTick();
            if (SHAKING.add(mob)) {
                event.getPoseStack().pushPose();
                event.getPoseStack().translate(0.025 * Math.sin(t * 2.4), 0, 0.018 * Math.cos(t * 2.1));
            }
            return;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        if (SHAKING.remove(event.getEntity())) event.getPoseStack().popPose();
    }
}
