package com.benji.oasiso.client.ketel;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.BetelParry;
import com.benji.oasiso.common.entity.BetelProjEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class BetelParryInput {
    private static boolean down;

    @SubscribeEvent
    public static void release(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !Minecraft.getInstance().options.keyAttack.isDown()) down = false;
    }

    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack() || down) return;
        down = true;
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null || mc.screen != null || p.isSpectator() || p.isUsingItem()) return;
        boolean otherTarget = mc.hitResult instanceof EntityHitResult hit && !(hit.getEntity() instanceof BetelProjEntity);

        BetelProjEntity chosen = null;
        double best = Double.POSITIVE_INFINITY;
        for (var hand : mc.level.getEntitiesOfClass(BetelProjEntity.class, p.getBoundingBox().inflate(10))) {
            if (otherTarget && !hand.holds(p)) continue;
            double d = hand.parryDistance(p, 9);
            if (d < best) {
                chosen = hand;
                best = d;
            }
        }
        if (chosen != null) {
            event.setCanceled(true);
            event.setSwingHand(true);
            BetelParry.swing(chosen);
        }
    }
}
