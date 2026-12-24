package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BetelParry {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "betel_parry"),
            () -> "1", "1"::equals, "1"::equals);

    private record Swing(int id) {}

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> CHANNEL.messageBuilder(Swing.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> buf.writeVarInt(msg.id()))
                .decoder(buf -> new Swing(buf.readVarInt()))
                .consumerMainThread((msg, ctx) -> {
                    var player = ctx.get().getSender();
                    if (player != null && !player.isUsingItem()
                            && player.level().getEntity(msg.id()) instanceof BetelProjEntity hand)
                        hand.parry(player);
                }).add());
    }

    public static void swing(BetelProjEntity hand) {
        CHANNEL.sendToServer(new Swing(hand.getId()));
    }
}
