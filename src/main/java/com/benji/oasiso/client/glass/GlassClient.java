package com.benji.oasiso.client.glass;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.glass.GlassMagic;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import static com.benji.oasiso.client.glass.GlassArt.X;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, value = Dist.CLIENT)
public final class GlassClient {
    public static void open() {
        Minecraft mc=Minecraft.getInstance();
        if(mc.screen==null && mc.player!=null)mc.setScreen(new GlassScreen(mc.player));
    }

    public static void reply(int op,long nonce,int value) {
        if(Minecraft.getInstance().screen instanceof GlassScreen screen)screen.response(op,nonce,value);
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var stack=event.getItemStack();
        long seconds=(GlassMagic.remaining(stack)+19)/20;
        if(seconds==0)return;
        event.getToolTip().add(Component.literal("⟡ "+seconds/60+":"+String.format(java.util.Locale.ROOT,"%02d",seconds%60))
                .withStyle(s->s.withColor(0x13F2A2)));
        GlassMagic.effects(stack).forEach((enchantment,level)->event.getToolTip().add(
                Component.literal("  ").append(Component.translatable(enchantment.getDescriptionId()))
                        .append(" "+GlassScreen.roman(level)).withStyle(s->s.withColor(0xf4b7fa))));
    }
}
