package com.benji.oasiso.common.soulcast;

import net.minecraft.network.FriendlyByteBuf;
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
import java.util.UUID;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = "oasiso", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BondNetwork {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath("oasiso", "azavil_bond"), () -> "1", "1"::equals, "1"::equals);

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CHANNEL.registerMessage(0, Request.class, (m, b) -> b.writeBoolean(m.slide), b -> new Request(b.readBoolean()), (m, ctx) -> {
                var c = ctx.get();
                c.enqueueWork(() -> {
                    if (c.getSender() != null) BondMove.request(c.getSender(), m.slide);
                });
                c.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
            CHANNEL.registerMessage(1, State.class, State::write, State::read, State::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        });
    }

    private record Request(boolean slide) {
    }

    public static void request(boolean slide) {
        CHANNEL.sendToServer(new Request(slide));
    }

    static void broadcast(ServerPlayer p, BondMove.Action a, boolean active) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new State(p, a, active));
    }

    static void track(ServerPlayer viewer, ServerPlayer p, BondMove.Action a) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), new State(p, a, true));
    }

    public record State(UUID id, boolean active, boolean slide, float yaw, float pitch, long token, int elapsed) {
        State(ServerPlayer p, BondMove.Action a, boolean active) {
            this(p.getUUID(), active, a.slide, a.yaw, a.pitch, a.token, a.elapsed);
        }

        static void write(State s, FriendlyByteBuf b) {
            b.writeUUID(s.id);
            b.writeBoolean(s.active);
            b.writeBoolean(s.slide);
            b.writeFloat(s.yaw);
            b.writeFloat(s.pitch);
            b.writeLong(s.token);
            b.writeVarInt(s.elapsed);
        }

        static State read(FriendlyByteBuf b) {
            return new State(b.readUUID(), b.readBoolean(), b.readBoolean(), b.readFloat(), b.readFloat(), b.readLong(), b.readVarInt());
        }

        static void handle(State s, Supplier<NetworkEvent.Context> ctx) {
            var c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.benji.oasiso.client.soulcast.BondClient.receive(s)));
            c.setPacketHandled(true);
        }
    }
}
