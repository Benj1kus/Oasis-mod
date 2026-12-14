package com.benji.oasiso.common.glass;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.client.glass.GlassClient;
import com.benji.oasiso.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

@Mod.EventBusSubscriber(modid = Oasiso.MODID)
public final class GlassNetwork {
    private static final SimpleChannel NET = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "nephriying_glass"), () -> "1", "1"::equals, "1"::equals);
    public static final int CANCEL = 0, ROLL = 1, REVEAL = 2, COMMIT = 3, FAIL = 4;

    public record Pick(int slot, ResourceLocation item, ResourceLocation enchant) {
    }

    private record Command(int op, long nonce, int target, ResourceLocation item, List<Pick> picks) {
    }

    private record Reply(int op, long nonce, int value) {
    }

    @Mod.EventBusSubscriber(modid = Oasiso.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void register(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> {
                NET.messageBuilder(Command.class, 0, NetworkDirection.PLAY_TO_SERVER).encoder((msg, b) -> {
                    b.writeByte(msg.op).writeLong(msg.nonce);
                    if (msg.op != ROLL) return;
                    b.writeByte(msg.target);
                    b.writeResourceLocation(msg.item);
                    b.writeByte(msg.picks.size());
                    for (Pick choice : msg.picks) {
                        b.writeByte(choice.slot);
                        b.writeResourceLocation(choice.item);
                        b.writeResourceLocation(choice.enchant);
                    }
                }).decoder(b -> {
                    int op = b.readByte();
                    long nonce = b.readLong();
                    if (op != ROLL) return new Command(op, nonce, -1, null, List.of());
                    int slot = b.readByte();
                    var item = b.readResourceLocation();
                    int n = b.readUnsignedByte();
                    if (n > GlassRules.MAX) throw new IllegalArgumentException("Too many glass slots");
                    List<Pick> picks = new ArrayList<>();
                    for (int i = 0; i < n; i++)
                        picks.add(new Pick(b.readByte(), b.readResourceLocation(), b.readResourceLocation()));
                    return new Command(op, nonce, slot, item, picks);
                }).consumerMainThread((msg, ctx) -> {
                    var player = ctx.get().getSender();
                    if (player != null) receive(player, msg);
                }).add();
                NET.messageBuilder(Reply.class, 1, NetworkDirection.PLAY_TO_CLIENT).encoder((r, b) -> b.writeByte(r.op).writeLong(r.nonce).writeByte(r.value)).decoder(b -> new Reply(b.readByte(), b.readLong(), b.readByte())).consumerMainThread((r, c) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GlassClient.reply(r.op, r.nonce, r.value))).add();
            });
        }
    }

    private static void use(PlayerInteractEvent event) {
        if (!event.getItemStack().is(ModItems.NEPHRIYING_GLASS.get()) || event.getEntity().isSpectator()) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (event.getLevel().isClientSide) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> GlassClient::open);
    }

    @SubscribeEvent
    public static void air(PlayerInteractEvent.RightClickItem event) {
        use(event);
    }

    @SubscribeEvent
    public static void block(PlayerInteractEvent.RightClickBlock event) {
        use(event);
    }

    public static void start(long nonce, int target, ResourceLocation item, List<Pick> choices) {
        NET.sendToServer(new Command(ROLL, nonce, target, item, choices));
    }

    public static void send(int op, long nonce) {
        NET.sendToServer(new Command(op, nonce, -1, null, List.of()));
    }

    private static final Map<UUID, Session> PENDING = new HashMap<>();

    private static final class Session {
        final Command plan;
        final Map<Integer, ItemStack> snapshot = new HashMap<>();
        final int minutes, power;
        final long start;
        long revealed = -1;

        Session(ServerPlayer p, Command msg, long now) {
            plan = msg;
            start = now;
            minutes = 1 + p.getRandom().nextInt(10);
            power = 1 + p.getRandom().nextInt(5);
            snapshot.put(msg.target, p.getInventory().getItem(msg.target).copy());
            for (Pick pick : msg.picks) snapshot.put(pick.slot, p.getInventory().getItem(pick.slot).copy());
        }

        boolean unchanged(ServerPlayer p) {
            for (var entry : snapshot.entrySet())
                if (!ItemStack.matches(entry.getValue(), p.getInventory().getItem(entry.getKey()))) return false;
            return true;
        }
    }

    private static boolean slot(int i) {
        return i >= 0 && i < GlassRules.SLOTS;
    }

    private static boolean valid(ServerPlayer p, Command plan) {
        if (!slot(plan.target) || plan.picks.size() < GlassRules.MIN || plan.picks.size() > GlassRules.MAX)
            return false;
        var inv = p.getInventory();
        ItemStack center = inv.getItem(plan.target);
        if (!GlassRules.target(center) || !plan.item.equals(ForgeRegistries.ITEMS.getKey(center.getItem())))
            return false;
        Set<ResourceLocation> unique = new HashSet<>();
        int[] units = new int[GlassRules.SLOTS];
        for (Pick pick : plan.picks) {
            if (!slot(pick.slot) || pick.slot == plan.target || !unique.add(pick.enchant)) return false;
            ItemStack s = inv.getItem(pick.slot);
            if (++units[pick.slot] > s.getCount() || !pick.item.equals(ForgeRegistries.ITEMS.getKey(s.getItem())) || !GlassRules.options(s).contains(pick.enchant) || GlassRules.enchant(pick.enchant) == null)
                return false;
            if (pick.slot >= 36 && pick.slot <= 39 && !p.isCreative() && net.minecraft.world.item.enchantment.EnchantmentHelper.hasBindingCurse(s))
                return false;
        }
        return true;
    }

    private static void reply(ServerPlayer p, Command cmd, int op, int value) {
        NET.send(PacketDistributor.PLAYER.with(() -> p), new Reply(op, cmd.nonce, value));
    }

    private static void receive(ServerPlayer p, Command cmd) {
        UUID id = p.getUUID();
        Session session = PENDING.get(id);
        long now = p.getServer().overworld().getGameTime();
        if (cmd.op == CANCEL) {
            if (session != null && session.plan.nonce == cmd.nonce) PENDING.remove(id);
            return;
        }
        if (!p.isAlive() || p.isSpectator() || !p.isHolding(ModItems.NEPHRIYING_GLASS.get()) || p.containerMenu != p.inventoryMenu) {
            PENDING.remove(id);
            reply(p, cmd, FAIL, 0);
            return;
        }
        if (cmd.op == ROLL && valid(p, cmd)) {
            session = new Session(p, cmd, now);
            PENDING.put(id, session);
            reply(p, cmd, ROLL, session.minutes);
            return;
        }
        if (session == null || session.plan.nonce != cmd.nonce || !session.unchanged(p) || now - session.start > 2400) {
            reply(p, cmd, FAIL, 0);
            return;
        }
        if (cmd.op == REVEAL && session.revealed < 0) {
            session.revealed = now;
            reply(p, cmd, REVEAL, session.power);
            return;
        }
        if (cmd.op == COMMIT && session.revealed >= 0 && valid(p, session.plan)) {
            PENDING.remove(id);
            var inv = p.getInventory();
            GlassMagic.apply(p, inv.getItem(session.plan.target), session.plan.picks.stream().map(Pick::enchant).toList(), session.minutes, session.power);
            for (Pick pick : session.plan.picks) inv.removeItem(pick.slot, 1);
            inv.setChanged();
            p.inventoryMenu.broadcastChanges();
            reply(p, cmd, COMMIT, 1);
            return;
        }
        reply(p, cmd, FAIL, 0);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) PENDING.remove(p.getUUID());
    }

    @SubscribeEvent
    public static void expire(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        Session session = PENDING.get(p.getUUID());
        if (session != null && (!p.isAlive() || p.getServer().overworld().getGameTime() - session.start > 2400))
            PENDING.remove(p.getUUID());
    }
}
