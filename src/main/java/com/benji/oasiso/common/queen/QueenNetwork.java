package com.benji.oasiso.common.queen;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

@Mod.EventBusSubscriber(modid = "oasiso", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class QueenNetwork {
    private QueenNetwork() {
    }

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath("oasiso", "queen_sand"), () -> "1", "1"::equals, "1"::equals);

    private record Press(int token) {
    }

    private record State(int player, int token, boolean active) {
    }

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CHANNEL.registerMessage(0, Press.class, (m, b) -> b.writeInt(m.token), b -> new Press(b.readInt()), (m, ctx) -> {
                var c = ctx.get();
                c.enqueueWork(() -> {
                    if (c.getSender() != null) QueenSand.press(c.getSender(), m.token);
                });
                c.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
            CHANNEL.registerMessage(1, State.class, (m, b) -> {
                b.writeVarInt(m.player);
                b.writeInt(m.token);
                b.writeBoolean(m.active);
            }, b -> new State(b.readVarInt(), b.readInt(), b.readBoolean()), (m, ctx) -> {
                var c = ctx.get();
                c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.benji.oasiso.client.queen.QueenClient.state(m.player, m.token, m.active)));
                c.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        });
    }

    public static void press(int token) {
        CHANNEL.sendToServer(new Press(token));
    }

    static void send(ServerPlayer p, int token, boolean active) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new State(p.getId(), token, active));
    }

    static void track(ServerPlayer viewer, ServerPlayer p, int token) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), new State(p.getId(), token, true));
    }
}
