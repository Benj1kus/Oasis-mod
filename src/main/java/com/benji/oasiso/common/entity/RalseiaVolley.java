package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RalseiaVolley {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "ralseia_volley"), () -> "1", "1"::equals, "1"::equals);

    public record Cue(int boss, int id, int barrel, Vec3 point, Vec3 vector) {
        private void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(boss).writeInt(id).writeByte(barrel);
            buf.writeDouble(point.x).writeDouble(point.y).writeDouble(point.z);
            buf.writeFloat((float) vector.x).writeFloat((float) vector.y).writeFloat((float) vector.z);
        }

        private static Cue decode(FriendlyByteBuf buf) {
            return new Cue(buf.readVarInt(), buf.readInt(), buf.readByte(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat()));
        }
    }

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CHANNEL.messageBuilder(Cue.class, 0, NetworkDirection.PLAY_TO_CLIENT).encoder(Cue::encode).decoder(Cue::decode).consumerMainThread((msg, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.benji.oasiso.client.ketel.RalseiaFx.receive(msg))).add();
        });
    }

    public static final int BLOCK = -1, PLAYER = -2, CRATER = -3, BOUNCE = -4, BURST = -5, EXPIRE = -6;

    static void crater(net.minecraft.server.level.ServerLevel level, Vec3 pos, int shaken) {
        Cue event = new Cue(-1, shaken, CRATER, pos, Vec3.ZERO);
        for (var player : level.players()) {
            if (player.distanceToSqr(pos) <= 64 * 64)
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), event);
        }
    }

    static void send(RalseiaEntity boss, int id, int barrel, Vec3 point, Vec3 vector) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> boss), new Cue(boss.getId(), id, barrel, point, vector));
    }
}
