package com.benji.oasiso.client;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.client.particle.*;
import com.benji.oasiso.client.renderer.*;
import com.benji.oasiso.registry.ModBlockEntities;
import com.benji.oasiso.registry.ModEntities;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import com.benji.oasiso.client.dimension.ChaosDimensionEffects;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.benji.oasiso.client.event.AzumaalMegaBeamCameraShake;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(
        modid = Oasiso.MODID,
        bus = Mod.EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT
)
public class ClientModEvents {

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MinecraftForge.EVENT_BUS.register(AzumaalMegaBeamCameraShake.class));
    }

    @SubscribeEvent
    public static void registerDimensionEffects(
            RegisterDimensionSpecialEffectsEvent event
    ) {
        event.register(
                Oasiso.CHAOS_SKY_EFFECTS,
                new ChaosDimensionEffects()
        );
    }

    @SubscribeEvent
    public static void registerParticleProviders(
            RegisterParticleProvidersEvent event
    ) {
        event.registerSpriteSet(
                Oasiso.PURPLE_STARS.get(),
                PurpleStarsParticle.Provider::new
        );
        event.registerSpriteSet(
                Oasiso.CHAOS_BOMB_CENTER_SMOKE.get(),
                ChaosBombCenterSmokeParticle.Provider::new
        );

        event.registerSpriteSet(
                Oasiso.ARM_SMOKE.get(),
                ArmSmokeParticle.Provider::new
        );

        event.registerSpriteSet(
                Oasiso.MOUTH_SMOKE.get(),
                MouthSmokeParticleProvider::new
        );

        event.registerSpriteSet(
                Oasiso.CHAOS_BOMB_FIRE_SMOKE.get(),
                ChaosBombFireSmokeParticle.Provider::new
        );

        event.registerSpriteSet(
                Oasiso.ENTROPY_FLAME.get(),
                EntropyFlameParticle.Provider::new
        );

        event.registerSpriteSet(
                Oasiso.AZUMAAL_MOUTH_SMOKE.get(),
                AzumaalMouthSmokeParticleProvider::new
        );

        event.registerSpriteSet(
                Oasiso.CHAOS_BOMB_SPARKS.get(),
                ChaosBombSparksParticle.Provider::new
        );
        event.registerSpriteSet(
                Oasiso.GOLDEN_STARS.get(),
                GoldenStarsParticle.Provider::new
        );

        event.registerSpriteSet(
                Oasiso.WIZARD_PIXELS.get(),
                WizardPixelParticle.Provider::new
        );

        event.registerSpriteSet(
                Oasiso.GOLDEN_HEART.get(),
                GoldenHeartParticle.Provider::new
        );
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {

        event.registerEntityRenderer(
                Oasiso.MONKI.get(),
                MonkiRenderer::new
        );

        event.registerBlockEntityRenderer(
                Oasiso.LIE_BLOCK_BE.get(),
                com.benji.oasiso.client.renderer.LieBlockRenderer::new
        );

        event.registerBlockEntityRenderer(
                Oasiso.STORM_TOTEM_BLOCK_ENTITY.get(),
                StormTotemRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.MEMORY_PUZ_BE.get(),
                MemoryPuzzleBlockRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.SEEMLESS_CURVE_BANNER_BE.get(),
                SeamlessCurveBannerRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.SEEMLESS_CURVE_CHAIN_BE.get(),
                SeamlessCurveChainRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.MEMORY_CORE_BE.get(),
                MemoryCoreBlockRenderer::new
        );

        event.registerBlockEntityRenderer(
                Oasiso.DOUM_PALM_SIGN_BE.get(),
                net.minecraft.client.renderer.blockentity.SignRenderer::new
        );

        event.registerBlockEntityRenderer(
                Oasiso.DOUM_PALM_HANGING_SIGN_BE.get(),
                net.minecraft.client.renderer.blockentity.HangingSignRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.ENTROPY_CONNECTOR_BE.get(),
                EntropyConnectorRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.SAND_GOLEM.get(),
                SandGolemRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.ENT_ZOMBIE.get(),
                EntZombieRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.GRAVE_SOUL.get(),
                GraveSoulRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.ENT_CREEPER.get(),
                EntCreeperRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.CRUSADER_SCIENCE.get(),
                CrusaderScienceRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.BOMBO_BOT.get(),
                BomboBotRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.HAPPINESS.get(),
                HappinessRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.SADNESS.get(),
                SadnessRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.ANGER.get(),
                AngerRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.SOUL_GUARDIAN.get(),
                SoulGuardianRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.OSIRIS_TENTACLE.get(),
                OsirisTentacleRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.OSIRIS_SPLIT.get(),
                OsirisSplitRenderer::new
        );


        event.registerEntityRenderer(
                Oasiso.DAMAGE_NUMBER.get(),
                DamageNumberRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.WIZARD_PILLAR_ENTITY.get(),
                WizardPillarRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.BATTLE_HINT_ARROW.get(),
                BattleHintArrowRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.CIRCLE_HINT.get(),
                CircleHintRenderer::new
        );


        event.registerEntityRenderer(net.minecraft.world.entity.EntityType.WANDERING_TRADER, com.benji.oasiso.client.renderer.DesertWanderingTraderRenderer::new);

        event.registerEntityRenderer(
                Oasiso.DESERT_BALL.get(),
                DesertBallRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.DOUM_PALM_BOAT.get(),
                context -> new DoumPalmBoatRenderer(context, false)
        );

        event.registerEntityRenderer(
                Oasiso.DOUM_PALM_CHEST_BOAT.get(),
                context -> new DoumPalmBoatRenderer(context, true)
        );

        event.registerEntityRenderer(
                Oasiso.CACTO_PROJ.get(),
                CactoProjRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.MONKI_BIG.get(),
                MonkiBigRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.SCARAB.get(),
                ScarabRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.TITANA.get(),
                TitanaRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.QUI.get(),
                QuiRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.KARAK_WORM.get(),
                KarakWormRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.AZAVIL.get(),
                AzavilRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.AZAVIL_WAR.get(),
                AzavilWarRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.AZAVIL_MON.get(),
                AzavilMonRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.COWRIT.get(),
                CowritRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.BABY_COWRIT.get(),
                BabyCowritRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.ENTROPY_CREATURE.get(),
                EntropyCreatureRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.ENTROPY_WORM.get(),
                EntropyWormRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.ENTROPY_SPIDER.get(),
                EntropySpiderRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.SPEAR_ATTACK.get(),
                SpearAttackRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.APOLLYON.get(),
                ApollyonRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.SCARAB_QUEEN.get(),
                ScarabQueenRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.KETEL.get(),
                KetelRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.BETEL.get(),
                BetelRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.RALSEIA.get(),
                RalseiaRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.MARONETTE.get(),
                MaronetteRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.BETEL_PROJ.get(),
                BetelProjRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.QUEEN_PROJ.get(),
                QueenProjRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.SOUL_GIVER.get(),
                SoulGiverRenderer::new
        );


        event.registerEntityRenderer(
                Oasiso.KROMBUL.get(),
                KrombulRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.CASER.get(),
                CaserRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.CRUSADER_TANK.get(),
                CrusaderTankRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.CRUSADER_WARRIOR.get(),
                CrusaderWarriorRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.PALADIN.get(),
                PaladinRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.SWORD_HEART.get(),
                SwordHeartRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.CRUSADER_WIZARD.get(),
                CrusaderWizardRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.CRUSADER_ASSASIN.get(),
                CrusaderAssasinRenderer::new
        );

        event.registerEntityRenderer(
                ModEntities.CHAOS_PORTAL_ENTITY.get(),
                ChaosPortalEntityRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.BOMBUL.get(),
                BombulRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.GASTER.get(),
                GasterRenderer::new
        );


        event.registerEntityRenderer(
                Oasiso.AZUMAAL.get(),
                AzumaalRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.BOSS_PORTAL.get(),
                BossPortalRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.CHAOS_BOMB.get(),
                ChaosBombRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.SAND_HAND.get(),
                SandHandRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.EYELID.get(),
                EyelidRenderer::new
        );

        event.registerEntityRenderer(
                Oasiso.DASHER.get(),
                DasherRenderer::new
        );


        event.registerEntityRenderer(
                Oasiso.CACTO.get(),
                CactoRenderer::new
        );

        event.registerBlockEntityRenderer(
                Oasiso.STAT_BE.get(),
                StatBlockEntityRenderer::new
        );

        event.registerBlockEntityRenderer(
                Oasiso.STATUE_BE.get(),
                StatueRenderer::new
        );

        event.registerBlockEntityRenderer(
                Oasiso.SANDED_CHEST_BE.get(),
                SandedChestRenderer::new
        );

        event.registerBlockEntityRenderer(
                Oasiso.CHAOS_ALTAR_BE.get(),
                ChaosAltarRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.CLEAN_GEO_BE.get(),
                GuiltyEyeRenderer::new
        );


        event.registerBlockEntityRenderer(
                ModBlockEntities.APOL_ALTAR_BE.get(),
                ApolAltarRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.FLUWIRUS_BE.get(),
                FluwirusRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.CRUSADER_SKEL_BE.get(),
                CrusaderSkelRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.WINDMILL_BE.get(),
                WindmillRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.VIBRIT_BE.get(),
                VibritRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.FACTORY_CORE_BE.get(),
                FactoryCoreRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.MOUTH_POINT_BE.get(),
                MouthPointRenderer::new
        );

    }
}