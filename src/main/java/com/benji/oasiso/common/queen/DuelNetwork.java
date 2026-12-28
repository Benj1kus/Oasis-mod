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
public final class DuelNetwork {
    private DuelNetwork() {
    }

    private static final SimpleChannel NET = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath("oasiso", "queen_duel"), () -> "1", "1"::equals, "1"::equals);

    private record Watch(int frame) {}

    public static void watch(ServerPlayer player, int frame) {
        NET.send(PacketDistributor.PLAYER.with(() -> player), new Watch(frame));
    }

    private record ChainTap(int boss, long start) {}

    public static void chainTap(int boss, long start) {
        NET.sendToServer(new ChainTap(boss, start));
    }

    private record Tap(int token) {
    }

    public record Scene(int player, int queen, int token, QueenDuel.Phase phase, int age, float yaw) {
    }

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            NET.registerMessage(0, Tap.class, (m, b) -> b.writeInt(m.token), b -> new Tap(b.readInt()), (m, ctx) -> {
                var c = ctx.get();
                c.enqueueWork(() -> {
                    if (c.getSender() != null) QueenDuel.press(c.getSender(), m.token);
                });
                c.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
            NET.registerMessage(1, Scene.class, (m, b) -> {
                b.writeVarInt(m.player);
                b.writeVarInt(m.queen);
                b.writeInt(m.token);
                b.writeEnum(m.phase);
                b.writeVarInt(m.age);
                b.writeFloat(m.yaw);
            }, b -> new Scene(b.readVarInt(), b.readVarInt(), b.readInt(), b.readEnum(QueenDuel.Phase.class), b.readVarInt(), b.readFloat()), (m, ctx) -> {
                var c = ctx.get();
                c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.benji.oasiso.client.soulcast.QueenDuelClient.receive(m)));
                c.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
            NET.registerMessage(2, ChainTap.class, (m, b) -> {
                b.writeVarInt(m.boss);
                b.writeLong(m.start);
            }, b -> new ChainTap(b.readVarInt(), b.readLong()), (m, ctx) -> {
                var c = ctx.get();
                c.enqueueWork(() -> {
                    ServerPlayer p = c.getSender();
                    if (p != null && p.level().getEntity(m.boss) instanceof com.benji.oasiso.common.entity.MaronetteEntity boss)
                        boss.bindTap(p, m.start);
                });
                c.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
            NET.registerMessage(3, Watch.class, (m, b) -> b.writeByte(m.frame), b -> new Watch(b.readByte()), (m, ctx) -> {
                var c = ctx.get();
                c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        com.benji.oasiso.client.ketel.SpyglassHud.receive(m.frame)));
                c.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        });
    }

    public static void tap(int token) {
        NET.sendToServer(new Tap(token));
    }

    static void send(ServerPlayer p, Scene m) {
        NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), m);
    }

    static void track(ServerPlayer p, Scene m) {
        NET.send(PacketDistributor.PLAYER.with(() -> p), m);
    }
}
