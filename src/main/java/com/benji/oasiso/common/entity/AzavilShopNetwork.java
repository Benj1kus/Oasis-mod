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
public final class AzavilShopNetwork {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "azavil_shop"), () -> "1", "1"::equals, "1"::equals);

    private record Hold(int trader, long session, int side, boolean finish) {
    }

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> CHANNEL.messageBuilder(Hold.class, 0, NetworkDirection.PLAY_TO_SERVER).encoder((msg, buf) -> {
            buf.writeVarInt(msg.trader());
            buf.writeLong(msg.session());
            buf.writeByte(msg.side());
            buf.writeBoolean(msg.finish());
        }).decoder(buf -> new Hold(buf.readVarInt(), buf.readLong(), buf.readByte(), buf.readBoolean())).consumerMainThread((msg, context) -> {
            var player = context.get().getSender();
            if (player != null && player.level().getEntity(msg.trader()) instanceof AzavilMonEntity trader)
                trader.pulse(player, msg.session(), msg.side(), msg.finish());
        }).add());
    }

    public static void send(AzavilMonEntity trader, int side, boolean finish) {
        CHANNEL.sendToServer(new Hold(trader.getId(), trader.opened(), side, finish));
    }
}
