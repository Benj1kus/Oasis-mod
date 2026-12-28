package com.benji.oasiso.registry;

import com.benji.oasiso.Oasiso;

import static com.benji.oasiso.Oasiso.MODID;

import com.benji.oasiso.common.cowrit.CowritFoods;
import com.benji.oasiso.common.item.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Oasiso.MODID);

    public static final RegistryObject<Item> QUI_MILK_BUCKET = ITEMS.register("qui_milk_bucket", () -> new QuiMilkBucketItem(new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));
    public static final RegistryObject<Item> LIE_BLOCK_ITEM = ITEMS.register("lie_block", () -> new BlockItem(ModBlocks.LIE_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<Item> SANDSTONE_TILES_ITEM = ITEMS.register("sandstone_tiles", () -> new BlockItem(ModBlocks.SANDSTONE_TILES.get(), new Item.Properties()));
    public static final RegistryObject<Item> SANDSTONE_POLISHED_ITEM = ITEMS.register("sandstone_polished", () -> new BlockItem(ModBlocks.SANDSTONE_POLISHED.get(), new Item.Properties()));

    public static final RegistryObject<Item> CHAOS_EYE_ITEM = ITEMS.register("chaos_eye", () -> new BlockItem(ModBlocks.CHAOS_EYE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SANDSTONE_COLUMN_ITEM = ITEMS.register("sandstone_column", () -> new BlockItem(ModBlocks.SANDSTONE_COLUMN.get(), new Item.Properties()));

    public static final RegistryObject<Item> SCARLET_LEAVES_ITEM = ITEMS.register("scarlet_leaves", () -> new BlockItem(ModBlocks.SCARLET_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> SCARLET_GRASS_ITEM = ITEMS.register("scarlet_grass", () -> new BlockItem(ModBlocks.SCARLET_GRASS.get(), new Item.Properties()));
    public static final RegistryObject<Item> SCARLET_LOG_ITEM = ITEMS.register("scarlet_log", () -> new BlockItem(ModBlocks.SCARLET_LOG.get(), new Item.Properties()));

    public static final RegistryObject<Item> NEPHRITIS_COLUMN_ITEM = ITEMS.register("nephritis_column", () -> new BlockItem(ModBlocks.NEPHRITIS_COLUMN.get(), new Item.Properties()));
    public static final RegistryObject<Item> NEPHRITIS_BRICKS_ITEM = ITEMS.register("nephritis_bricks", () -> new BlockItem(ModBlocks.NEPHRITIS_BRICKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> NEPHRITIS_COMPRESSED_ITEM = ITEMS.register("nephritis_compressed", () -> new BlockItem(ModBlocks.NEPHRITIS_COMPRESSED.get(), new Item.Properties()));
    public static final RegistryObject<Item> NEPHRITIS_SPIRAL_ITEM = ITEMS.register("nephritis_spiral", () -> new BlockItem(ModBlocks.NEPHRITIS_SPIRAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> NEPHRITIS_POLISHED_ITEM = ITEMS.register("nephritis_polished", () -> new BlockItem(ModBlocks.NEPHRITIS_POLISHED.get(), new Item.Properties()));
    public static final RegistryObject<Item> NEPHRITIS_CORNER_ITEM = ITEMS.register("nephritis_corner", () -> new BlockItem(ModBlocks.NEPHRITIS_CORNER.get(), new Item.Properties()));
    public static final RegistryObject<Item> NEPHRITIS_LINE_ITEM = ITEMS.register("nephritis_line", () -> new BlockItem(ModBlocks.NEPHRITIS_LINE.get(), new Item.Properties()));
    public static final RegistryObject<Item> AZUMALIT_BLOCK_ITEM = ITEMS.register("azumalit_block", () -> new BlockItem(ModBlocks.AZUMALIT_BLOCK.get(), new Item.Properties()));


    public static final RegistryObject<Item> KR_SAND_ITEM = ITEMS.register("kr_sand", () -> new BlockItem(ModBlocks.KR_SAND.get(), new Item.Properties()));
    public static final RegistryObject<Item> SCORCHING_KR_SAND_ITEM = ITEMS.register("scorching_kr_sand", () -> new BlockItem(ModBlocks.SCORCHING_KR_SAND.get(), new Item.Properties()));
    public static final RegistryObject<Item> KR_GRASS_ITEM = ITEMS.register("kr_grass", () -> new BlockItem(ModBlocks.KR_GRASS.get(), new Item.Properties()));
    public static final RegistryObject<Item> KR_STONE_ITEM = ITEMS.register("kr_stone", () -> new BlockItem(ModBlocks.KR_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> KR_SANDGRASS_ITEM = ITEMS.register("kr_sandgrass", () -> new BlockItem(ModBlocks.KR_SANDGRASS.get(), new Item.Properties()));
    public static final RegistryObject<Item> KR_WATER_BUCKET = ITEMS.register("kr_water_bucket", () -> new BucketItem(ModKarakFluids.KR_WATER, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item> KR_BIGGRASS_ITEM = ITEMS.register("kr_biggrass", () -> new BlockItem(ModBlocks.KR_BIGGRASS.get(), new Item.Properties()));
    public static final RegistryObject<Item> KR_SMALLGRASS_ITEM = ITEMS.register("kr_smallgrass", () -> new BlockItem(ModBlocks.KR_SMALLGRASS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_WATER_BUCKET = ITEMS.register("entropy_water_bucket", () -> new BucketItem(ModKarakFluids.ENTROPY_WATER, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item> KR_BRICKS_ITEM = ITEMS.register("kr_bricks", () -> new BlockItem(ModBlocks.KR_BRICKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> KR_COLUMN_ITEM = ITEMS.register("kr_column", () -> new BlockItem(ModBlocks.KR_COLUMN.get(), new Item.Properties()));
    public static final RegistryObject<Item> KR_COLUMN_CORE_ITEM = ITEMS.register("kr_column_core", () -> new BlockItem(ModBlocks.KR_COLUMN_CORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> GUILTY_EYE_ITEM = ITEMS.register("guilty_eye", () -> new GeoBlockItem(ModBlocks.GUILTY_EYE.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/guilty_eye.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/guilty_eye.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/guilty_eye.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> SOUL_FRAME_ITEM = ITEMS.register("soul_frame", () -> new BlockItem(ModBlocks.SOUL_FRAME.get(), new Item.Properties()));
    public static final RegistryObject<Item> SOUL_COLUMN_ITEM = ITEMS.register("soul_column", () -> new BlockItem(ModBlocks.SOUL_COLUMN.get(), new Item.Properties()));
    public static final RegistryObject<Item> SOUL_PCORE_ITEM = ITEMS.register("soul_pcore", () -> new BlockItem(ModBlocks.SOUL_PCORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SOUL_CLOUD_ITEM = ITEMS.register("soul_cloud", () -> new BlockItem(ModBlocks.SOUL_CLOUD.get(), new Item.Properties()));
    public static final RegistryObject<Item> SOUL_PORTAL_ITEM = ITEMS.register("soul_portal", () -> new BlockItem(ModBlocks.SOUL_PORTAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> RELAX_WATER_BUCKET = ITEMS.register("relax_water_bucket", () -> new BucketItem(ModKarakFluids.RELAX_WATER, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    public static final RegistryObject<Item> KRS_COLUMN_ITEM = ITEMS.register("krs_column", () -> new BlockItem(ModBlocks.KRS_COLUMN.get(), new Item.Properties()));
    public static final RegistryObject<Item> KRS_BRICKS_ITEM = ITEMS.register("krs_bricks", () -> new BlockItem(ModBlocks.KRS_BRICKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> KRS_TILES_ITEM = ITEMS.register("krs_tiles", () -> new BlockItem(ModBlocks.KRS_TILES.get(), new Item.Properties()));
    public static final RegistryObject<Item> KRS_POLISH_ITEM = ITEMS.register("krs_polish", () -> new BlockItem(ModBlocks.KRS_POLISH.get(), new Item.Properties()));
    public static final RegistryObject<Item> KRS_SLAB_ITEM = ITEMS.register("krs_slab", () -> new BlockItem(ModBlocks.KRS_SLAB.get(), new Item.Properties()));
    public static final RegistryObject<Item> KRS_STAIRS_ITEM = ITEMS.register("krs_stairs", () -> new BlockItem(ModBlocks.KRS_STAIRS.get(), new Item.Properties()));
    public static final RegistryObject<Item> KRS_WALL_ITEM = ITEMS.register("krs_wall", () -> new BlockItem(ModBlocks.KRS_WALL.get(), new Item.Properties()));

    public static final RegistryObject<Item> KR_SLAB_ITEM = ITEMS.register("kr_slab", () -> new BlockItem(ModBlocks.KR_SLAB.get(), new Item.Properties()));
    public static final RegistryObject<Item> KR_STAIRS_ITEM = ITEMS.register("kr_stairs", () -> new BlockItem(ModBlocks.KR_STAIRS.get(), new Item.Properties()));
    public static final RegistryObject<Item> KR_WALL_ITEM = ITEMS.register("kr_wall", () -> new BlockItem(ModBlocks.KR_WALL.get(), new Item.Properties()));

    public static final RegistryObject<Item> MEMORY_PUZ_ITEM = ITEMS.register("memory_puz", () -> new BlockItem(ModBlocks.MEMORY_PUZ.get(), new Item.Properties()));
    public static final RegistryObject<Item> MEMORY_CORE_ITEM = ITEMS.register("memory_core", () -> new BlockItem(ModBlocks.MEMORY_CORE.get(), new Item.Properties()));


    public static final RegistryObject<Item> SANDSTONE_COLORED_ITEM = ITEMS.register("sandstone_colored", () -> new BlockItem(ModBlocks.SANDSTONE_COLORED.get(), new Item.Properties()));
    public static final RegistryObject<Item> SANDSTONE_STRIPE_ITEM = ITEMS.register("sandstone_stripe", () -> new BlockItem(ModBlocks.SANDSTONE_STRIPE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SANDSTONE_FLOORB_ITEM = ITEMS.register("sandstone_floorb", () -> new BlockItem(ModBlocks.SANDSTONE_FLOORB.get(), new Item.Properties()));

    public static final RegistryObject<Item> KARAKOLIT_BLOCK_ITEM = ITEMS.register("karakolit_block", () -> new BlockItem(ModBlocks.KARAKOLIT_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> NEPHRITIS_BLOCK_ITEM = ITEMS.register("nephritis_block", () -> new BlockItem(ModBlocks.NEPHRITIS_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<Item> WIZARD_EYE_ITEM = ITEMS.register("wizard_eye", () -> new BlockItem(ModBlocks.WIZARD_EYE.get(), new Item.Properties()));
    public static final RegistryObject<Item> WIZARD_COLUMN_ITEM = ITEMS.register("wizard_column", () -> new BlockItem(ModBlocks.WIZARD_COLUMN.get(), new Item.Properties()));

    public static final RegistryObject<Item> SANDSTONE_ROOF_ITEM = ITEMS.register("sandstone_roof", () -> new BlockItem(ModBlocks.SANDSTONE_ROOF.get(), new Item.Properties()));
    public static final RegistryObject<Item> SANDSTONE_BRICKED_ITEM = ITEMS.register("sandstone_bricked", () -> new BlockItem(ModBlocks.SANDSTONE_BRICKED.get(), new Item.Properties()));
    public static final RegistryObject<Item> SANDSTONE_AZAZEL_ITEM = ITEMS.register("sandstone_azazel", () -> new BlockItem(ModBlocks.SANDSTONE_AZAZEL.get(), new Item.Properties()));

    public static final RegistryObject<Item> ENTROPY_CONNECTOR_ITEM = ITEMS.register("entropy_connector", () -> new BlockItem(ModBlocks.ENTROPY_CONNECTOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_SOIL_ITEM = ITEMS.register("entropy_soil", () -> new BlockItem(ModBlocks.ENTROPY_SOIL.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_MAGMA_ITEM = ITEMS.register("entropy_magma", () -> new BlockItem(ModBlocks.ENTROPY_MAGMA.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_MAGMA_LITTLE_ITEM = ITEMS.register("entropy_magma_little", () -> new BlockItem(ModBlocks.ENTROPY_MAGMA_LITTLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> NEPHRITIS_MAGMA_ITEM = ITEMS.register("nephritis_magma", () -> new BlockItem(ModBlocks.NEPHRITIS_MAGMA.get(), new Item.Properties()));

    public static final RegistryObject<Item> ENTROPY_SOIL_STAIRS_ITEM = ITEMS.register("entropy_soil_stairs", () -> new BlockItem(ModBlocks.ENTROPY_SOIL_STAIRS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_SOIL_WALL_ITEM = ITEMS.register("entropy_soil_wall", () -> new BlockItem(ModBlocks.ENTROPY_SOIL_WALL.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_SOIL_SLAB_ITEM = ITEMS.register("entropy_soil_slab", () -> new BlockItem(ModBlocks.ENTROPY_SOIL_SLAB.get(), new Item.Properties()));

    public static final RegistryObject<Item> ENTROPY_BLOCK_ITEM = ITEMS.register("entropy_block", () -> new BlockItem(ModBlocks.ENTROPY_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_VEIN_ITEM = ITEMS.register("entropy_vein", () -> new BlockItem(ModBlocks.ENTROPY_VEIN.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHAOS_SPAWNER_ITEM = ITEMS.register("chaos_spawner", () -> new BlockItem(ModBlocks.CHAOS_SPAWNER.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_FOUNTAIN_ITEM = ITEMS.register("entropy_fountain", () -> new BlockItem(ModBlocks.ENTROPY_FOUNTAIN.get(), new Item.Properties()));
    public static final RegistryObject<Item> KARAK_LOG_ITEM = ITEMS.register("karak_log", () -> new BlockItem(ModBlocks.KARAK_LOG.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_LOG_ITEM = ITEMS.register("entropy_log", () -> new BlockItem(ModBlocks.ENTROPY_LOG.get(), new Item.Properties()));

    public static final RegistryObject<Item> SANDSTONE_CORNER_ITEM = ITEMS.register("sandstone_corner", () -> new BlockItem(ModBlocks.SANDSTONE_CORNER.get(), new Item.Properties()));
    public static final RegistryObject<Item> SANDSTONE_LINE_ITEM = ITEMS.register("sandstone_line", () -> new BlockItem(ModBlocks.SANDSTONE_LINE.get(), new Item.Properties()));

    public static final RegistryObject<Item> E_BRICKS_ITEM = ITEMS.register("e_bricks", () -> new BlockItem(ModBlocks.E_BRICKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> E_POLISH_ITEM = ITEMS.register("e_polish", () -> new BlockItem(ModBlocks.E_POLISH.get(), new Item.Properties()));
    public static final RegistryObject<Item> E_TILE_ITEM = ITEMS.register("e_tile", () -> new BlockItem(ModBlocks.E_TILE.get(), new Item.Properties()));
    public static final RegistryObject<Item> E_COLUMN_ITEM = ITEMS.register("e_column", () -> new BlockItem(ModBlocks.E_COLUMN.get(), new Item.Properties()));

    public static final RegistryObject<Item> FLOWERY_ITEM = ITEMS.register("flowery", () -> new BlockItem(ModBlocks.FLOWERY.get(), new Item.Properties()));
    public static final RegistryObject<Item> CACTULO_ITEM = ITEMS.register("cactulo", () -> new BlockItem(ModBlocks.CACTULO.get(), new Item.Properties()));

    public static final RegistryObject<Item> SAD_FLOWER_ITEM = ITEMS.register("sad_flower", () -> new BlockItem(ModBlocks.SAD_FLOWER.get(), new Item.Properties()));
    public static final RegistryObject<Item> ANGER_FLOWER_ITEM = ITEMS.register("anger_flower", () -> new BlockItem(ModBlocks.ANGER_FLOWER.get(), new Item.Properties()));
    public static final RegistryObject<Item> HAPPY_FLOWER_ITEM = ITEMS.register("happy_flower", () -> new BlockItem(ModBlocks.HAPPY_FLOWER.get(), new Item.Properties()));

    public static final RegistryObject<Item> SAD_BUSH_ITEM = ITEMS.register("sad_bush", () -> new BlockItem(ModBlocks.SAD_BUSH.get(), new Item.Properties()));
    public static final RegistryObject<Item> ANGER_BUSH_ITEM = ITEMS.register("anger_bush", () -> new BlockItem(ModBlocks.ANGER_BUSH.get(), new Item.Properties()));
    public static final RegistryObject<Item> HAPPY_BUSH_ITEM = ITEMS.register("happy_bush", () -> new BlockItem(ModBlocks.HAPPY_BUSH.get(), new Item.Properties()));

    public static final RegistryObject<Item> TOOTH_BUSH_ITEM = ITEMS.register("tooth_bush", () -> new BlockItem(ModBlocks.TOOTH_BUSH.get(), new Item.Properties()));
    public static final RegistryObject<Item> TONGUE_PLANT_ITEM = ITEMS.register("tongue_plant", () -> new BlockItem(ModBlocks.TONGUE_PLANT.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOOTHY_PLANT_ITEM = ITEMS.register("toothy_plant", () -> new BlockItem(ModBlocks.TOOTHY_PLANT.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOOTH_SMALLGRASS_ITEM = ITEMS.register("tooth_smallgrass", () -> new BlockItem(ModBlocks.TOOTH_SMALLGRASS.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOOTH_VINE_ITEM = ITEMS.register("tooth_vine", () -> new BlockItem(ModBlocks.TOOTH_VINE.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOOTH_ROOTS_ITEM = ITEMS.register("tooth_roots", () -> new BlockItem(ModBlocks.TOOTH_ROOTS.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOOTH_GRASS_ITEM = ITEMS.register("tooth_grass", () -> new BlockItem(ModBlocks.TOOTH_GRASS.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOOTH_LOG_ITEM = ITEMS.register("tooth_log", () -> new BlockItem(ModBlocks.TOOTH_LOG.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOOTH_LEAVES_ITEM = ITEMS.register("tooth_leaves", () -> new BlockItem(ModBlocks.TOOTH_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> FERAL_SAPLING_ITEM = ITEMS.register("feral_sapling", () -> new BlockItem(ModBlocks.FERAL_SAPLING.get(), new Item.Properties()));

    public static final RegistryObject<Item> MUSCIPULA_ITEM = ITEMS.register("muscipula", () -> new BlockItem(ModBlocks.MUSCIPULA.get(), new Item.Properties()));
    public static final RegistryObject<Item> FERAL_PETALS_ITEM = ITEMS.register("feral_petals", () -> new BlockItem(ModBlocks.FERAL_PETALS.get(), new Item.Properties()));
    public static final RegistryObject<Item> SMALL_PALM_ITEM = ITEMS.register("small_palm", () -> new BlockItem(ModBlocks.SMALL_PALM.get(), new Item.Properties()));
    public static final RegistryObject<Item> PROTOTAXITES_ITEM = ITEMS.register("prototaxites", () -> new BlockItem(ModBlocks.PROTOTAXITES.get(), new Item.Properties()));
    public static final RegistryObject<Item> GLUMINUS_ITEM = ITEMS.register("gluminus", () -> new BlockItem(ModBlocks.GLUMINUS.get(), new Item.Properties()));
    public static final RegistryObject<Item> LILY_ITEM = ITEMS.register("lily", () -> new PlaceOnWaterBlockItem(ModBlocks.LILY.get(), new Item.Properties()));
    public static final RegistryObject<Item> PIPUS_ITEM = ITEMS.register("pipus", () -> new BlockItem(ModBlocks.PIPUS.get(), new Item.Properties()));

    public static final RegistryObject<Item> AZAZUL_STATUE_ITEM = ITEMS.register("azazul_statue", () -> new BlockItem(ModBlocks.AZAZUL_STATUE.get(), new Item.Properties()));
    public static final RegistryObject<Item> GRAVE_ITEM = ITEMS.register("grave", () -> new BlockItem(ModBlocks.GRAVE.get(), new Item.Properties()));
    public static final RegistryObject<Item> GEYSER_SMALL_ITEM = ITEMS.register("geyser_small", () -> new BlockItem(ModBlocks.GEYSER_SMALL.get(), new Item.Properties()));
    public static final RegistryObject<Item> GEYSER_BIG_ITEM = ITEMS.register("geyser_big", () -> new BlockItem(ModBlocks.GEYSER_BIG.get(), new Item.Properties()));
    public static final RegistryObject<Item> GEN_VASE_ITEM = ITEMS.register("gen_vase", () -> new BlockItem(ModBlocks.GEN_VASE.get(), new Item.Properties()));
    public static final RegistryObject<Item> WAR_SWORD_ITEM = ITEMS.register("war_sword", () -> new BlockItem(ModBlocks.WAR_SWORD.get(), new Item.Properties()));
    public static final RegistryObject<Item> BALL_CACTUS_ITEM = ITEMS.register("ball_cactus", () -> new BlockItem(ModBlocks.BALL_CACTUS.get(), new Item.Properties()));
    public static final RegistryObject<Item> STORM_TOTEM_ITEM = ITEMS.register("storm_totem", () -> new BlockItem(ModBlocks.STORM_TOTEM.get(), new Item.Properties()));
    public static final RegistryObject<Item> AZAZEL_DESERTSTATUE_ITEM = ITEMS.register("azazel_desertstatue", () -> new BlockItem(ModBlocks.AZAZEL_DESERTSTATUE.get(), new Item.Properties()));
    public static final RegistryObject<Item> STAT_LANTERN_ITEM = ITEMS.register("stat_lantern", () -> new BlockItem(ModBlocks.STAT_LANTERN.get(), new Item.Properties()));
    public static final RegistryObject<Item> NEPHRITIS_LAMP_ITEM = ITEMS.register("nephritis_lamp", () -> new BlockItem(ModBlocks.NEPHRITIS_LAMP.get(), new Item.Properties()));
    public static final RegistryObject<Item> STAT_ITEM = ITEMS.register("stat", () -> new BlockItem(ModBlocks.STAT.get(), new Item.Properties()));
    public static final RegistryObject<Item> SANDED_CHEST_ITEM = ITEMS.register("sanded_chest", () -> new GeoBlockItem(ModBlocks.SANDED_CHEST.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/sanded_chest.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/sanded_chest.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/sanded_chest.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> DASHER_STATUE_ITEM = ITEMS.register("dasher_statue", () -> new GeoBlockItem(ModBlocks.DASHER_STATUE.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/dasher_statue.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/dasher_statue.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/empty.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> MONKI_STATUE_ITEM = ITEMS.register("monki_statue", () -> new GeoBlockItem(ModBlocks.MONKI_STATUE.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/monki_statue.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/monki_statue.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/empty.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> SKELET_BELIEVER_ITEM = ITEMS.register("skelet_believer", () -> new BlockItem(ModBlocks.SKELET_BELIEVER.get(), new Item.Properties()));
    public static final RegistryObject<Item> SAND_GOOSE_ITEM = ITEMS.register("sand_goose", () -> new BlockItem(ModBlocks.SAND_GOOSE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHAOS_ALTAR_ITEM = ITEMS.register("chaos_altar", () -> new GeoBlockItem(ModBlocks.CHAOS_ALTAR.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/chaos_altar.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/chaos_altar.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/chaos_altar.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> MOUTH_POINT_ITEM = ITEMS.register("mouth_point", () -> new GeoBlockItem(ModBlocks.MOUTH_POINT.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/mouth_point.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/mouth_point.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/mouth_point.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> TITANA_STATUE_ITEM = ITEMS.register("titana_statue", () -> new GeoBlockItem(ModBlocks.TITANA_STATUE.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/titana_statue.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/titana_statue.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/empty.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> CACTOS_ITEM = ITEMS.register("cactos", () -> new BlockItem(ModBlocks.CACTOS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_LANTERN_ITEM = ITEMS.register("entropy_lantern", () -> new BlockItem(ModBlocks.ENTROPY_LANTERN.get(), new Item.Properties()));
    public static final RegistryObject<Item> AZUMALIT_CRYSTAL_ITEM = ITEMS.register("azumalit_crystal", () -> new BlockItem(ModBlocks.AZUMALIT_CRYSTAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> AZUMALINE_GROWTH_ITEM = ITEMS.register("azumaline_growth", () -> new BlockItem(ModBlocks.AZUMALINE_GROWTH.get(), new Item.Properties()));
    public static final RegistryObject<Item> NOT_AZUMALIT_CRYSTAL_ITEM = ITEMS.register("not_azumalit_crystal", () -> new BlockItem(ModBlocks.NOT_AZUMALIT_CRYSTAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> APOL_ALTAR_ITEM = ITEMS.register("apol_altar", () -> new GeoBlockItem(ModBlocks.APOL_ALTAR.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/apol_altar.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/apol_altar.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/apol_altar.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> EPIPE_ITEM = ITEMS.register("e_pipe", () -> new BlockItem(ModBlocks.E_PIPE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_BARREL_ITEM = ITEMS.register("entropy_barrel", () -> new BlockItem(ModBlocks.ENTROPY_BARREL.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_WELL_ITEM = ITEMS.register("entropy_well", () -> new GeoBlockItem(ModBlocks.ENTROPY_WELL.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/entropy_well.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/entropy_well.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/entropy_well.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> WINDMILL_ITEM = ITEMS.register("windmill", () -> new GeoBlockItem(ModBlocks.WINDMILL.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/windmill.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/windmill.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/windmill.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> FACTORY_CORE_ITEM = ITEMS.register("factory_core", () -> new GeoBlockItem(ModBlocks.FACTORY_CORE.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/factory_core.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/factory_core.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/factory_core.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> VIBRIT_ITEM = ITEMS.register("vibrit", () -> new GeoBlockItem(ModBlocks.VIBRIT.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/vibrit.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/vibrit.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/vibrit.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));

    public static final RegistryObject<Item> FLUWIRUS_ITEM = ITEMS.register("fluwirus", () -> new GeoBlockItem(ModBlocks.FLUWIRUS.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/fluwirus.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/fluwirus.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/fluwirus.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));
    public static final RegistryObject<Item> FLUWIRUS_HEAD = ITEMS.register("fluwirus_head", () -> new FluwirusHeadItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CRUSADER_SKEL_ITEM = ITEMS.register("crusader_skel", () -> new GeoBlockItem(ModBlocks.CRUSADER_SKEL.get(), new Item.Properties(), ResourceLocation.fromNamespaceAndPath(MODID, "geo/crusader_skel.geo.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/crusader_skel.png"), ResourceLocation.fromNamespaceAndPath(MODID, "animations/crusader_skel.animation.json"), ResourceLocation.fromNamespaceAndPath(MODID, "textures/block/empty.png")));

    public static final RegistryObject<Item> KARAKOLIT_INGOT = ITEMS.register("karakolit_ingot", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> NEPHRITIS = ITEMS.register("nephritis", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> NEPHRITIS_CORE = ITEMS.register("nephritis_core", () -> new CoreItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MELTED_NEPHRITIS = ITEMS.register("melted_nephritis", () -> new MeltedNephritisItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> AZUMALIT_SHARD = ITEMS.register("azumalit_shard", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> AZUMALIT_UPGRADE = ITEMS.register("azumalit_upgrade", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> AZUMALIT_PIECE = ITEMS.register("azumalit_piece", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> CHAOS_SCISSORS = ITEMS.register("chaos_scissors", () -> new ChaosScissorsItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CONFIG_SCROLL = ITEMS.register("config_scroll", () -> new ConfigScrollItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> COREREM = ITEMS.register("corerem", () -> new CoreremItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WAR_CORE = ITEMS.register("war_core", () -> new WarCoreItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> COWRIT_FAT = ITEMS.register("cowrit_fat", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> COWRIT_MEAT = ITEMS.register("cowrit_meat", () -> new Item(new Item.Properties().stacksTo(64).food(CowritFoods.RAW)));
    public static final RegistryObject<Item> SMOKED_COWRIT_MEAT = ITEMS.register("smoked_cowrit_meat", () -> new Item(new Item.Properties().stacksTo(64).food(CowritFoods.SMOKED)));
    public static final RegistryObject<Item> RELAX_BOTTLE = ITEMS.register("relax_bottle", () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> ORB_CHAOS = ITEMS.register("orb_chaos", () -> new ChaosItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ORB_DOMINATION = ITEMS.register("orb_domination", () -> new DominanceItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> KARAKOLIT_KEY = ITEMS.register("karakolit_key", () -> new KkeyItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CHAOS_BOMB_ITEM = ITEMS.register("chaos_bomb_item", () -> new LoadItem(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> CACTUS_SPIKE = ITEMS.register("cactus_spike", () -> new LoadItem(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> ENTROPY_CHESTPLATE_GLOVE = ITEMS.register("entropy_chestplate_glove", () -> new EntropyChestplateGloveItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ENCHANTED_BOOK_HAMMER = ITEMS.register("enchanted_book_hammer", () -> new HammerEnchantmentBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> BOMBUL_BOTTLE = ITEMS.register("bombul_bottle", () -> new BombulBottleItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BOMBUL_BOTTLE_EMPTY = ITEMS.register("bombul_bottle_empty", () -> new EmptyBotItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> TITANA_HAMMER = ITEMS.register("titana_hammer", () -> new TitanaHammerItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> APOL_SPEAR = ITEMS.register("apol_spear", () -> new ApolSpearItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SCIENCE_HEART = ITEMS.register("science_heart", () -> new com.benji.oasiso.common.item.ScienceHeartItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SOUL_BOTTLE = ITEMS.register("soul_bottle", () -> new SoulBotItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SUPER_GOLD_HELMET = ITEMS.register("super_gold_helmet", () -> new SuperGoldArmorItem(ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SUPER_GOLD_CHESTPLATE = ITEMS.register("super_gold_chestplate", () -> new SuperGoldArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SUPER_GOLD_LEGGINGS = ITEMS.register("super_gold_leggings", () -> new SuperGoldArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SUPER_GOLD_BOOTS = ITEMS.register("super_gold_boots", () -> new SuperGoldArmorItem(ArmorItem.Type.BOOTS, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> AZUMALIT_HELMET = ITEMS.register("azumalit_helmet", () -> new AzumalitArmorItem(ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> AZUMALIT_CHESTPLATE = ITEMS.register("azumalit_chestplate", () -> new AzumalitArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> AZUMALIT_LEGGINGS = ITEMS.register("azumalit_leggings", () -> new AzumalitArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> AZUMALIT_BOOTS = ITEMS.register("azumalit_boots", () -> new AzumalitArmorItem(ArmorItem.Type.BOOTS, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> AZAVIL_BOND = ITEMS.register("azavil_bond", () -> new BondArmorItem(ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SOUL_HELMET = ITEMS.register("soul_helmet", () -> new SoulArmorItem(ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SOUL_CHESTPLATE = ITEMS.register("soul_chestplate", () -> new SoulArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SOUL_LEGGINGS = ITEMS.register("soul_leggings", () -> new SoulArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SOUL_BOOTS = ITEMS.register("soul_boots", () -> new SoulArmorItem(ArmorItem.Type.BOOTS, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> APOL_WINGS = ITEMS.register("apol_wings", () -> new ApolWingsArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ENTROPY_CHESTPLATE = ITEMS.register("entropy_chestplate", () -> new EntropyChestplateItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> SCARAB_CORE = ITEMS.register("scarab_core", () -> new ScarabCoreItem(ModEntities.SCARAB, 0xFFFFFF, 0xFFFFFF, new Item.Properties().durability(5)));
    public static final RegistryObject<Item> NEPHRIYING_GLASS = ITEMS.register("nephriying_glass", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> AZAVIL_COIN = ITEMS.register("azavil_coin", () -> new Item(new Item.Properties().stacksTo(32)));

    public static final RegistryObject<Item> SEEMLESS_CURVE_BANNER_ITEM = ITEMS.register("seemless_curve_banner", () -> new SeamlessCurveBannerItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SEEMLESS_CURVE_CHAIN_ITEM = ITEMS.register("seemless_curve_chain", () -> new SeamlessCurveChainItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> MARONETTE_SPAWN_EGG = ITEMS.register("maronette_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.MARONETTE, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> RALSEIA_SPAWN_EGG = ITEMS.register("ralseia_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.RALSEIA, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> BETEL_SPAWN_EGG = ITEMS.register("betel_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.BETEL, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> KETEL_SPAWN_EGG = ITEMS.register("ketel_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.KETEL, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> SCARABQ_SPAWN_EGG = ITEMS.register("scarabq_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.SCARAB_QUEEN, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> AZAVIL_SPAWN_EGG = ITEMS.register("azavil_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.AZAVIL, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> AZAVIL_WAR_SPAWN_EGG = ITEMS.register("azavil_war_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.AZAVIL_WAR, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> AZAVIL_MON_SPAWN_EGG = ITEMS.register("azavil_mon_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.AZAVIL_MON, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> KWORM_SPAWN_EGG = ITEMS.register("kworm_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.KARAK_WORM, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> COWRIT_SPAWN_EGG = ITEMS.register("cowrit_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.COWRIT, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> QUI_SPAWN_EGG = ITEMS.register("qui_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.QUI, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> GIVER_SPAWN_EGG = ITEMS.register("giver_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.SOUL_GIVER, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> CSCIENCE_SPAWN_EGG = ITEMS.register("cscience_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CRUSADER_SCIENCE, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> CASSASIN_SPAWN_EGG = ITEMS.register("cassasin_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CRUSADER_ASSASIN, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> CTANK_SPAWN_EGG = ITEMS.register("ctank_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CRUSADER_TANK, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> CWARRIOR_SPAWN_EGG = ITEMS.register("cwarrior_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CRUSADER_WARRIOR, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> CWIZARD_SPAWN_EGG = ITEMS.register("cwizard_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CRUSADER_WIZARD, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> CPALADIN_SPAWN_EGG = ITEMS.register("cpaladin_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.PALADIN, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> MONKI_SPAWN_EGG = ITEMS.register("monki_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.MONKI, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> KROMBUL_SPAWN_EGG = ITEMS.register("krombul_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.KROMBUL, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> BOMBUL_SPAWN_EGG = ITEMS.register("bombul_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.BOMBUL, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> TITANA_SPAWN_EGG = ITEMS.register("titana_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.TITANA, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> CACTO_SPAWN_EGG = ITEMS.register("cacto_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CACTO, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> DASHER_SPAWN_EGG = ITEMS.register("dasher_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.DASHER, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> CASER_SPAWN_EGG = ITEMS.register("caser_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CASER, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> SAND_GOLEM_SPAWN_EGG = ITEMS.register("sand_golem_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.SAND_GOLEM, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> ENTROPY_CREATURE_SPAWN_EGG = ITEMS.register("entropy_creature_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ENTROPY_CREATURE, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> ESPIDER_CREATURE_SPAWN_EGG = ITEMS.register("espider_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ENTROPY_SPIDER, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> EWORM_CREATURE_SPAWN_EGG = ITEMS.register("eworm_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ENTROPY_WORM, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> APOLLYON_SPAWN_EGG = ITEMS.register("apollyon_spawn_egg", () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.APOLLYON, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));

    public static final RegistryObject<Item> DOUM_PALM_SIGN_ITEM = ITEMS.register("doum_palm_sign", () -> new SignItem(new Item.Properties().stacksTo(16), ModBlocks.DOUM_PALM_SIGN.get(), ModBlocks.DOUM_PALM_WALL_SIGN.get()));
    public static final RegistryObject<Item> DOUM_PALM_HANGING_SIGN_ITEM = ITEMS.register("doum_palm_hanging_sign", () -> new HangingSignItem(ModBlocks.DOUM_PALM_HANGING_SIGN.get(), ModBlocks.DOUM_PALM_WALL_HANGING_SIGN.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> DOUM_PALM_BUTTON_ITEM = ITEMS.register("doum_palm_button", () -> new BlockItem(ModBlocks.DOUM_PALM_BUTTON.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_PRESSURE_PLATE_ITEM = ITEMS.register("doum_palm_pressure_plate", () -> new BlockItem(ModBlocks.DOUM_PALM_PRESSURE_PLATE.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_SLAB_ITEM = ITEMS.register("doum_palm_slab", () -> new BlockItem(ModBlocks.DOUM_PALM_SLAB.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_STAIRS_ITEM = ITEMS.register("doum_palm_stairs", () -> new BlockItem(ModBlocks.DOUM_PALM_STAIRS.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_WOOD_ITEM = ITEMS.register("doum_palm_wood", () -> new BlockItem(ModBlocks.DOUM_PALM_WOOD.get(), new Item.Properties()));
    public static final RegistryObject<Item> STRIPPED_DOUM_PALM_WOOD_ITEM = ITEMS.register("stripped_doum_palm_wood", () -> new BlockItem(ModBlocks.STRIPPED_DOUM_PALM_WOOD.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_LOG_ITEM = ITEMS.register("doum_palm_log", () -> new BlockItem(ModBlocks.DOUM_PALM_LOG.get(), new Item.Properties()));
    public static final RegistryObject<Item> STRIPPED_DOUM_PALM_LOG_ITEM = ITEMS.register("stripped_doum_palm_log", () -> new BlockItem(ModBlocks.STRIPPED_DOUM_PALM_LOG.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_PLANKS_ITEM = ITEMS.register("doum_palm_planks", () -> new BlockItem(ModBlocks.DOUM_PALM_PLANKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_LEAVES_ITEM = ITEMS.register("doum_palm_leaves", () -> new BlockItem(ModBlocks.DOUM_PALM_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_SAPLING_ITEM = ITEMS.register("doum_palm_sapling", () -> new BlockItem(ModBlocks.DOUM_PALM_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_DOOR_ITEM = ITEMS.register("doum_palm_door", () -> new BlockItem(ModBlocks.DOUM_PALM_DOOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_TRAPDOOR_ITEM = ITEMS.register("doum_palm_trapdoor", () -> new BlockItem(ModBlocks.DOUM_PALM_TRAPDOOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_FENCE_ITEM = ITEMS.register("doum_palm_fence", () -> new BlockItem(ModBlocks.DOUM_PALM_FENCE.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_FENCE_GATE_ITEM = ITEMS.register("doum_palm_fence_gate", () -> new BlockItem(ModBlocks.DOUM_PALM_FENCE_GATE.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUM_PALM_BOAT_ITEM = ITEMS.register("doum_palm_boat", () -> new DoumPalmBoatItem(false, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> DOUM_PALM_CHEST_BOAT_ITEM = ITEMS.register("doum_palm_chest_boat", () -> new DoumPalmBoatItem(true, new Item.Properties().stacksTo(1)));

    private ModItems() {
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
