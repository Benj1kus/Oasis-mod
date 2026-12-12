package com.benji.oasiso.common.nephritis;

import com.benji.oasiso.Oasiso;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Consumer;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class NephritisSpearItem extends Item {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "nephritis_spear");
    public static final RegistryObject<Item> SPEAR = RegistryObject.create(ID, ForgeRegistries.ITEMS);
    public static final RegistryObject<EntityType<NephritisProjectile>> PROJECTILE = RegistryObject.create(ID, ForgeRegistries.ENTITY_TYPES);

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.ITEMS, ID, NephritisSpearItem::new);
        event.register(ForgeRegistries.Keys.ENTITY_TYPES, ID, () -> EntityType.Builder.<NephritisProjectile>of(NephritisProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(1).build(ID.toString()));
    }

    @SubscribeEvent
    public static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) event.accept(SPEAR.get());
    }

    private final Multimap<Attribute, AttributeModifier> modifiers = ImmutableMultimap.of(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Spear damage", 2.0, AttributeModifier.Operation.ADDITION), Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Spear speed", -2.4, AttributeModifier.Operation.ADDITION));

    public NephritisSpearItem() {
        super(new Properties().stacksTo(16));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(PoseStack poses, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partialTick, float equip, float swing) {
                if (!player.isUsingItem() || player.getUseItem() != stack) return false;

                // Blend from the resting grip to the throwing pose in camera space.
                float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
                float progress = Mth.clamp((player.getTicksUsingItem() + partialTick) / 8.0F, 0.0F, 1.0F);
                float lift = progress * progress * (3.0F - 2.0F * progress);
                poses.translate(side * Mth.lerp(lift, 0.63F, 0.60F), Mth.lerp(lift, -0.345F, 0.25F) - 0.6F * equip, Mth.lerp(lift, -0.814F, -1.16F));
                poses.mulPose(Axis.XP.rotationDegrees(92.0F * (1.0F - lift)));
                poses.mulPose(Axis.YP.rotationDegrees(-20.0F * side * (1.0F - lift)));
                return true;
            }
        });
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (level.isClientSide || stack.isEmpty() || !(user instanceof Player player) || getUseDuration(stack) - remaining < 10 || player.getCooldowns().isOnCooldown(this))
            return;
        NephritisProjectile spear = new NephritisProjectile(PROJECTILE.get(), level);
        spear.setOwner(player);
        spear.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        spear.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 2.5F, 0.5F);
        boolean consume = !player.getAbilities().instabuild;
        if (consume) spear.setCarriedSpear(stack);
        if (level.addFreshEntity(spear)) {
            if (consume) stack.shrink(1);
            player.getCooldowns().addCooldown(this, 20);
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.9F, 1.1F);
        }
    }
}
