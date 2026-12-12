package com.benji.oasiso.registry;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.block.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Oasiso.MODID);

    public static final BlockSetType DOUM_PALM_SET_TYPE = BlockSetType.register(new BlockSetType(Oasiso.MODID + ":doum_palm"));

    public static final WoodType DOUM_PALM_WOOD_TYPE = WoodType.register(new WoodType(Oasiso.MODID + ":doum_palm", DOUM_PALM_SET_TYPE));

    private static final VoxelShape MONKI_SHAPE = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 20.0D, 13.0D);

    private static final VoxelShape DASHER_SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 50.0D, 16.0D);

    private static final VoxelShape TITANA_SHAPE = Block.box(-6.0D, 0.0D, -6.0D, 22.0D, 40.0D, 22.0D);

    public static final RegistryObject<Block> LIE_BLOCK = BLOCKS.register("lie_block", () -> new LieBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.SCULK_CATALYST).strength(80.0F).noOcclusion().explosionResistance(3_600_000.0F).dynamicShape().requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SANDSTONE_TILES = BLOCKS.register("sandstone_tiles", () -> new DirectionalPatternBlock(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SANDSTONE_POLISHED = BLOCKS.register("sandstone_polished", () -> new Block(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> CHAOS_EYE = BLOCKS.register("chaos_eye", () -> new ChaosEyeBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK).instabreak().noOcclusion().requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SANDSTONE_COLUMN = BLOCKS.register("sandstone_column", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> SCARLET_LEAVES = BLOCKS.register("scarlet_leaves", () -> new Block(BlockBehaviour.Properties.copy(Blocks.SPONGE).strength(1.0F).noOcclusion()));
    public static final RegistryObject<Block> SCARLET_GRASS = BLOCKS.register("scarlet_grass", () -> new Block(BlockBehaviour.Properties.copy(Blocks.SPONGE).strength(1.0F)));
    public static final RegistryObject<Block> SCARLET_LOG = BLOCKS.register("scarlet_log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.OAK_WOOD).strength(4.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> MEMORY_PUZ = BLOCKS.register("memory_puz", () -> new MemoryPuzzleBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(250.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> MEMORY_CORE = BLOCKS.register("memory_core", () -> new MemoryCoreBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(250.0F).requiresCorrectToolForDrops().noOcclusion()));

    public static final RegistryObject<Block> ENTROPY_CONNECTOR = BLOCKS.register("entropy_connector", () -> new EntropyConnectorBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.HONEY_BLOCK).lightLevel(state -> 10).strength(6.0F).noOcclusion().requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> KR_SAND = BLOCKS.register("kr_sand", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.ROOTED_DIRT).strength(0.5F)));
    public static final RegistryObject<Block> SCORCHING_KR_SAND = BLOCKS.register("scorching_kr_sand", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.ROOTED_DIRT).strength(0.2F)));
    public static final RegistryObject<Block> KR_STONE = BLOCKS.register("kr_stone", () -> new KarakStoneBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.STONE).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> KR_BRICKS = BLOCKS.register("kr_bricks", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.STONE).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> KR_COLUMN = BLOCKS.register("kr_column", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.STONE).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> KR_COLUMN_CORE = BLOCKS.register("kr_column_core", () -> new KrColumnCoreBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.STONE).strength(3.0F).lightLevel(state -> 5).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> GUILTY_EYE = BLOCKS.register("guilty_eye", () -> new SimpleGeoBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.STONE).strength(3.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> SOUL_FRAME = BLOCKS.register("soul_frame", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.STONE).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SOUL_COLUMN = BLOCKS.register("soul_column", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.STONE).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SOUL_PCORE = BLOCKS.register("soul_pcore", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.STONE).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SOUL_CLOUD = BLOCKS.register("soul_cloud", () -> new SoulCloudBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.SNOW).strength(10.0F).lightLevel(state -> 5).emissiveRendering((state, level, pos) -> true).hasPostProcess((state, level, pos) -> true).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> KRS_BRICKS = BLOCKS.register("krs_bricks", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.ROOTED_DIRT).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> KRS_COLUMN = BLOCKS.register("krs_column", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.ROOTED_DIRT).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> KRS_TILES = BLOCKS.register("krs_tiles", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.ROOTED_DIRT).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> KRS_POLISH = BLOCKS.register("krs_polish", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.ROOTED_DIRT).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> KRS_SLAB = BLOCKS.register("krs_slab", () -> new SlabBlock(BlockBehaviour.Properties.copy(ModBlocks.KRS_BRICKS.get())));
    public static final RegistryObject<Block> KRS_STAIRS = BLOCKS.register("krs_stairs", () -> new StairBlock(() -> ModBlocks.KRS_BRICKS.get().defaultBlockState(), BlockBehaviour.Properties.copy(ModBlocks.KRS_BRICKS.get())));
    public static final RegistryObject<Block> KRS_WALL = BLOCKS.register("krs_wall", () -> new WallBlock(BlockBehaviour.Properties.copy(ModBlocks.KRS_BRICKS.get())));

    public static final RegistryObject<Block> KR_SLAB = BLOCKS.register("kr_slab", () -> new SlabBlock(BlockBehaviour.Properties.copy(KR_STONE.get())));
    public static final RegistryObject<Block> KR_STAIRS = BLOCKS.register("kr_stairs", () -> new StairBlock(() -> KR_STONE.get().defaultBlockState(), BlockBehaviour.Properties.copy(KR_STONE.get())));
    public static final RegistryObject<Block> KR_WALL = BLOCKS.register("kr_wall", () -> new WallBlock(BlockBehaviour.Properties.copy(KR_STONE.get())));

    public static final RegistryObject<Block> KR_SANDGRASS = BLOCKS.register("kr_sandgrass", () -> new KarakSandGrassBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).instabreak().noOcclusion()));
    public static final RegistryObject<Block> KR_GRASS = BLOCKS.register("kr_grass", () -> new KrGrassBlock(BlockBehaviour.Properties.copy(Blocks.GRASS_BLOCK).sound(SoundType.ROOTED_DIRT).strength(0.5F)));
    public static final RegistryObject<LiquidBlock> KR_WATER = BLOCKS.register("kr_water", () -> new LiquidBlock(ModKarakFluids.KR_WATER, BlockBehaviour.Properties.copy(Blocks.WATER).lightLevel(state -> 10).noLootTable()));
    public static final RegistryObject<Block> KR_BIGGRASS = BLOCKS.register("kr_biggrass", () -> new KarakBigGrassBlock(BlockBehaviour.Properties.copy(Blocks.TALL_GRASS).noCollission().instabreak().noOcclusion()));
    public static final RegistryObject<Block> KR_SMALLGRASS = BLOCKS.register("kr_smallgrass", () -> new KarakSmallGrassBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).instabreak().noOcclusion()));
    public static final RegistryObject<LiquidBlock> ENTROPY_WATER = BLOCKS.register("entropy_water", () -> new LiquidBlock(ModKarakFluids.ENTROPY_WATER, BlockBehaviour.Properties.copy(Blocks.WATER).emissiveRendering((state, level, pos) -> true).hasPostProcess((state, level, pos) -> true).lightLevel(state -> 10).noLootTable()));
    public static final RegistryObject<Block> ENTROPY_LANTERN = BLOCKS.register("entropy_lantern", () -> new EntropyLanternBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).strength(5.0F).lightLevel(state -> 20).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<LiquidBlock> RELAX_WATER = BLOCKS.register("relax_water", () -> new LiquidBlock(ModKarakFluids.RELAX_WATER, BlockBehaviour.Properties.copy(Blocks.WATER).lightLevel(state -> 10).noLootTable()));

    public static final RegistryObject<Block> NEPHRITIS_COLUMN = BLOCKS.register("nephritis_column", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> NEPHRITIS_BRICKS = BLOCKS.register("nephritis_bricks", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(8.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> NEPHRITIS_COMPRESSED = BLOCKS.register("nephritis_compressed", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).strength(10.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> NEPHRITIS_SPIRAL = BLOCKS.register("nephritis_spiral", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).strength(5.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> NEPHRITIS_POLISHED = BLOCKS.register("nephritis_polished", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> NEPHRITIS_CORNER = BLOCKS.register("nephritis_corner", () -> new DirectionalPillarBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> NEPHRITIS_LINE = BLOCKS.register("nephritis_line", () -> new DirectionalPillarBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> AZUMALIT_BLOCK = BLOCKS.register("azumalit_block", () -> new Block(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK).strength(10.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> AZUMALIT_CRYSTAL = BLOCKS.register("azumalit_crystal", () -> new AzumalitCrystalBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK).strength(10.0F).lightLevel(state -> 5).emissiveRendering((state, level, pos) -> true).hasPostProcess((state, level, pos) -> true).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> NOT_AZUMALIT_CRYSTAL = BLOCKS.register("not_azumalit_crystal", () -> new Block(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK).strength(10.0F).lightLevel(state -> 5).emissiveRendering((state, level, pos) -> true).hasPostProcess((state, level, pos) -> true).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> AZUMALINE_GROWTH = BLOCKS.register("azumaline_growth", () -> new AzumalineBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK).instabreak().lightLevel(state -> 5).emissiveRendering((state, level, pos) -> true).hasPostProcess((state, level, pos) -> true).noOcclusion()));

    public static final RegistryObject<Block> E_BRICKS = BLOCKS.register("e_bricks", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).strength(5.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> E_POLISH = BLOCKS.register("e_polish", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).strength(5.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> E_TILE = BLOCKS.register("e_tile", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).strength(5.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> E_COLUMN = BLOCKS.register("e_column", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).strength(5.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> SANDSTONE_COLORED = BLOCKS.register("sandstone_colored", () -> new Block(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SANDSTONE_STRIPE = BLOCKS.register("sandstone_stripe", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SANDSTONE_FLOORB = BLOCKS.register("sandstone_floorb", () -> new Block(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> KARAKOLIT_BLOCK = BLOCKS.register("karakolit_block", () -> new Block(BlockBehaviour.Properties.copy(Blocks.NETHERITE_BLOCK).strength(5.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> NEPHRITIS_BLOCK = BLOCKS.register("nephritis_block", () -> new NephritisBlock(BlockBehaviour.Properties.copy(Blocks.RAW_GOLD_BLOCK).strength(5.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> SEEMLESS_CURVE_BANNER = BLOCKS.register("seemless_curve_banner", () -> new SeamlessCurveBannerBlock(BlockBehaviour.Properties.copy(Blocks.WHITE_WOOL).sound(SoundType.WOOL).strength(0.5F).noOcclusion().noCollission()));
    public static final RegistryObject<Block> SEEMLESS_CURVE_CHAIN = BLOCKS.register("seemless_curve_chain", () -> new SeamlessCurveChainBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.CHAIN).strength(0.5F).noOcclusion().noCollission()));

    public static final RegistryObject<Block> WIZARD_EYE = BLOCKS.register("wizard_eye", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).strength(5.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> WIZARD_COLUMN = BLOCKS.register("wizard_column", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).strength(5.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> SANDSTONE_ROOF = BLOCKS.register("sandstone_roof", () -> new Block(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SANDSTONE_BRICKED = BLOCKS.register("sandstone_bricked", () -> new Block(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SANDSTONE_AZAZEL = BLOCKS.register("sandstone_azazel", () -> new Block(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> ENTROPY_SOIL = BLOCKS.register("entropy_soil", () -> new EntropySoilBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).strength(5.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> ENTROPY_MAGMA = BLOCKS.register("entropy_magma", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).lightLevel(state -> 5).emissiveRendering((state, level, pos) -> true).hasPostProcess((state, level, pos) -> true).strength(5.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> ENTROPY_MAGMA_LITTLE = BLOCKS.register("entropy_magma_little", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).lightLevel(state -> 5).strength(5.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> NEPHRITIS_MAGMA = BLOCKS.register("nephritis_magma", () -> new NephritisMagmaBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).lightLevel(state -> 5).strength(5.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> ENTROPY_SOIL_SLAB = BLOCKS.register("entropy_soil_slab", () -> new SlabBlock(BlockBehaviour.Properties.copy(ENTROPY_SOIL.get())));
    public static final RegistryObject<Block> ENTROPY_SOIL_STAIRS = BLOCKS.register("entropy_soil_stairs", () -> new StairBlock(() -> ENTROPY_SOIL.get().defaultBlockState(), BlockBehaviour.Properties.copy(ENTROPY_SOIL.get())));
    public static final RegistryObject<Block> ENTROPY_SOIL_WALL = BLOCKS.register("entropy_soil_wall", () -> new WallBlock(BlockBehaviour.Properties.copy(ENTROPY_SOIL.get())));

    public static final RegistryObject<Block> ENTROPY_FOUNTAIN = BLOCKS.register("entropy_fountain", () -> new Block(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK).lightLevel(state -> 10).strength(10.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> KARAK_LOG = BLOCKS.register("karak_log", () -> new KarakLogBlock(BlockBehaviour.Properties.copy(Blocks.OAK_LOG).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> ENTROPY_LOG = BLOCKS.register("entropy_log", () -> new EntropyLogBlock(BlockBehaviour.Properties.copy(Blocks.OAK_LOG).strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> AZAZUL_STATUE = BLOCKS.register("azazul_statue", () -> new AzazulBlock(BlockBehaviour.Properties.of().sound(SoundType.DEEPSLATE_BRICKS).strength(3.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> TOOTH_LEAVES = BLOCKS.register("tooth_leaves", () -> new ToothLeavesBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.GRASS).noOcclusion().strength(0.2F)));
    public static final RegistryObject<Block> TOOTH_GRASS = BLOCKS.register("tooth_grass", () -> new ToothGrassBlock(BlockBehaviour.Properties.copy(Blocks.GRASS_BLOCK).sound(SoundType.ROOTED_DIRT).noOcclusion().strength(0.5F)));
    public static final RegistryObject<Block> TOOTH_LOG = BLOCKS.register("tooth_log", () -> new ToothLogBlock(BlockBehaviour.Properties.copy(Blocks.OAK_LOG).strength(3.0F).requiresCorrectToolForDrops(), TOOTH_LEAVES));
    public static final RegistryObject<Block> TOOTH_ROOTS = BLOCKS.register("tooth_roots", () -> new FeralRootsBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.MANGROVE_ROOTS).noOcclusion().strength(0.2F)));
    public static final RegistryObject<Block> TOOTH_BUSH = BLOCKS.register("tooth_bush", () -> new ToothFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).replaceable().instabreak().noOcclusion()));
    public static final RegistryObject<Block> TOOTHY_PLANT = BLOCKS.register("toothy_plant", () -> new ToothFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> TONGUE_PLANT = BLOCKS.register("tongue_plant", () -> new ToothFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> TOOTH_SMALLGRASS = BLOCKS.register("tooth_smallgrass", () -> new ToothFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).replaceable().instabreak().noOcclusion()));
    public static final RegistryObject<Block> TOOTH_VINE = BLOCKS.register("tooth_vine", () -> new ToothVineBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> FERAL_SAPLING = BLOCKS.register("feral_sapling", () -> new com.benji.oasiso.common.block.FeralSaplingBlock(BlockBehaviour.Properties.copy(Blocks.DANDELION).replaceable().instabreak().noOcclusion().randomTicks()));

    public static final RegistryObject<Block> FERAL_PETALS = BLOCKS.register("feral_petals", () -> new FeralBigGrassBlock(BlockBehaviour.Properties.copy(Blocks.TALL_GRASS).noCollission().instabreak().noOcclusion()));
    public static final RegistryObject<Block> SMALL_PALM = BLOCKS.register("small_palm", () -> new FeralBigGrassBlock(BlockBehaviour.Properties.copy(Blocks.TALL_GRASS).noCollission().instabreak().noOcclusion()));

    public static final RegistryObject<Block> MUSCIPULA = BLOCKS.register("muscipula", () -> new MuscipulaBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.GRASS).noCollission().noOcclusion().randomTicks().strength(0.2F)));
    public static final RegistryObject<Block> PROTOTAXITES = BLOCKS.register("prototaxites", () -> new ProtoBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).noOcclusion().strength(0.5F)));
    public static final RegistryObject<Block> GLUMINUS = BLOCKS.register("gluminus", () -> new GlumBlock(BlockBehaviour.Properties.of().sound(SoundType.ROOTS).lightLevel(state -> 5).noOcclusion().instabreak()));
    public static final RegistryObject<Block> LILY = BLOCKS.register("lily", () -> new LilyBlock(BlockBehaviour.Properties.of().sound(SoundType.ROOTS).noOcclusion().instabreak()));
    public static final RegistryObject<Block> PIPUS = BLOCKS.register("pipus", () -> new PipusBlock(BlockBehaviour.Properties.of().sound(SoundType.ROOTS).noOcclusion().randomTicks().instabreak()));

    public static final RegistryObject<Block> ENTROPY_BLOCK = BLOCKS.register("entropy_block", () -> new EntropyBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK).lightLevel(state -> 20).strength(10.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CHAOS_PORTAL = BLOCKS.register("chaos_portal", () -> new ChaosPortalBlock(BlockBehaviour.Properties.copy(Blocks.NETHER_PORTAL)));
    public static final RegistryObject<Block> ENTROPY_VEIN = BLOCKS.register("entropy_vein", () -> new EntropyVeinBlock(BlockBehaviour.Properties.copy(Blocks.SCULK_VEIN).sound(SoundType.SMALL_AMETHYST_BUD).lightLevel(state -> 10).noCollission().noOcclusion().replaceable().strength(0.2F)));
    public static final RegistryObject<Block> CHAOS_SPAWNER = BLOCKS.register("chaos_spawner", () -> new ChaosSpawnerBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.CHAIN).strength(50.0F).lightLevel(state -> state.getValue(ChaosSpawnerBlock.ACTIVE) ? 10 : 0).noOcclusion().explosionResistance(3_600_000.0F).dynamicShape().requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SANDSTONE_CORNER = BLOCKS.register("sandstone_corner", () -> new DirectionalPillarBlock(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SANDSTONE_LINE = BLOCKS.register("sandstone_line", () -> new DirectionalPillarBlock(BlockBehaviour.Properties.copy(Blocks.SANDSTONE).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SOUL_PORTAL = BLOCKS.register("soul_portal", () -> new SoulPortalBlock(BlockBehaviour.Properties.copy(Blocks.NETHER_PORTAL)));

    public static final RegistryObject<Block> FLOWERY = BLOCKS.register("flowery", () -> new OasisoFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> CACTULO = BLOCKS.register("cactulo", () -> new CactuloBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DEAD_BUSH).instabreak().noOcclusion()));
    public static final RegistryObject<Block> POTTED_FLOWERY = BLOCKS.register("potted_flowery", () -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, FLOWERY, BlockBehaviour.Properties.copy(Blocks.POTTED_DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> POTTED_CACTULO = BLOCKS.register("potted_cactulo", () -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, CACTULO, BlockBehaviour.Properties.copy(Blocks.POTTED_DANDELION).instabreak().noOcclusion()));

    public static final RegistryObject<Block> ANGER_FLOWER = BLOCKS.register("anger_flower", () -> new GenFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> SAD_FLOWER = BLOCKS.register("sad_flower", () -> new GenFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> HAPPY_FLOWER = BLOCKS.register("happy_flower", () -> new GenFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).instabreak().noOcclusion()));

    public static final RegistryObject<Block> ANGER_BUSH = BLOCKS.register("anger_bush", () -> new GenFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> SAD_BUSH = BLOCKS.register("sad_bush", () -> new GenFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> HAPPY_BUSH = BLOCKS.register("happy_bush", () -> new GenFlowerBlock(MobEffects.SATURATION, 1, BlockBehaviour.Properties.copy(Blocks.DANDELION).instabreak().noOcclusion()));

    public static final RegistryObject<Block> POTTED_ANGER = BLOCKS.register("potted_anger", () -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, ANGER_FLOWER, BlockBehaviour.Properties.copy(Blocks.POTTED_DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> POTTED_SAD = BLOCKS.register("potted_sad", () -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, SAD_FLOWER, BlockBehaviour.Properties.copy(Blocks.POTTED_DANDELION).instabreak().noOcclusion()));
    public static final RegistryObject<Block> POTTED_HAPPY = BLOCKS.register("potted_happy", () -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, HAPPY_FLOWER, BlockBehaviour.Properties.copy(Blocks.POTTED_DANDELION).instabreak().noOcclusion()));

    public static final RegistryObject<Block> GEN_VASE = BLOCKS.register("gen_vase", () -> new GenDecorateBlock(BlockBehaviour.Properties.copy(Blocks.DECORATED_POT).sound(SoundType.DECORATED_POT).instabreak().noOcclusion()));
    public static final RegistryObject<Block> GEYSER_SMALL = BLOCKS.register("geyser_small", () -> new GeyserSmallBlock(BlockBehaviour.Properties.copy(Blocks.STONE).lightLevel(state -> 10).sound(SoundType.BASALT).strength(5.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> GEYSER_BIG = BLOCKS.register("geyser_big", () -> new GeyserBigBlock(BlockBehaviour.Properties.copy(Blocks.STONE).lightLevel(state -> 10).sound(SoundType.BASALT).strength(10.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> GRAVE = BLOCKS.register("grave", () -> new GraveBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.BASALT).strength(5.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> WAR_SWORD = BLOCKS.register("war_sword", () -> new WarSwordBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.CHAIN).strength(5.0F).requiresCorrectToolForDrops().noOcclusion()));

    public static final RegistryObject<Block> BALL_CACTUS = BLOCKS.register("ball_cactus", () -> new com.benji.oasiso.common.block.BallCactusBlock(BlockBehaviour.Properties.copy(Blocks.WHITE_WOOL).sound(SoundType.WOOL).instabreak().noOcclusion().randomTicks()));
    public static final RegistryObject<Block> AZAZEL_DESERTSTATUE = BLOCKS.register("azazel_desertstatue", () -> new AzazelDecorateBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.NETHER_BRICKS).strength(2.0F).noOcclusion()));
    public static final RegistryObject<Block> STORM_TOTEM = BLOCKS.register("storm_totem", () -> new StormTotemBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.NETHER_BRICKS).strength(5.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> STAT_LANTERN = BLOCKS.register("stat_lantern", () -> new GenericDecorateBlock(BlockBehaviour.Properties.copy(Blocks.STONE).lightLevel(state -> 10).requiresCorrectToolForDrops().strength(2.0F).noOcclusion()));
    public static final RegistryObject<Block> NEPHRITIS_LAMP = BLOCKS.register("nephritis_lamp", () -> new NephritisLampBlock(BlockBehaviour.Properties.copy(Blocks.STONE).lightLevel(state -> 15).requiresCorrectToolForDrops().strength(8.0F).noOcclusion()));
    public static final RegistryObject<Block> STAT = BLOCKS.register("stat", () -> new StatBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SANDED_CHEST = BLOCKS.register("sanded_chest", () -> new SandedChestBlock(BlockBehaviour.Properties.copy(Blocks.OAK_WOOD).strength(2.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> DASHER_STATUE = BLOCKS.register("dasher_statue", () -> new StatueBlock(DASHER_SHAPE, BlockBehaviour.Properties.copy(Blocks.STONE).strength(200.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> MONKI_STATUE = BLOCKS.register("monki_statue", () -> new StatueBlock(MONKI_SHAPE, BlockBehaviour.Properties.copy(Blocks.STONE).strength(100.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> SKELET_BELIEVER = BLOCKS.register("skelet_believer", () -> new SkeletBlock(BlockBehaviour.Properties.copy(Blocks.SOUL_SAND).strength(5.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> SAND_GOOSE = BLOCKS.register("sand_goose", () -> new AnnoyingGooseBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(2.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> CHAOS_ALTAR = BLOCKS.register("chaos_altar", () -> new ChaosAltarBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(100.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> MOUTH_POINT = BLOCKS.register("mouth_point", () -> new MouthPointBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(50.0F).requiresCorrectToolForDrops().noOcclusion().dynamicShape()));
    public static final RegistryObject<Block> TITANA_STATUE = BLOCKS.register("titana_statue", () -> new StatueBlock(TITANA_SHAPE, BlockBehaviour.Properties.copy(Blocks.STONE).strength(300.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> CACTOS = BLOCKS.register("cactos", () -> new CactosBlock(BlockBehaviour.Properties.copy(Blocks.CACTUS).noOcclusion().instabreak()));
    public static final RegistryObject<Block> APOL_ALTAR = BLOCKS.register("apol_altar", () -> new ApolAltarBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(100.0F).lightLevel(state -> 10).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> ENTROPY_WELL = BLOCKS.register("entropy_well", () -> new EntropyWellBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(100.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> WINDMILL = BLOCKS.register("windmill", () -> new WindmillBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(100.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> WINDMILL_PART = BLOCKS.register("windmill_part", () -> new WindmillPartBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(100.0F).requiresCorrectToolForDrops().noOcclusion().noLootTable()));
    public static final RegistryObject<Block> FACTORY_CORE = BLOCKS.register("factory_core", () -> new FactoryCoreBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(100.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> FACTORY_CORE_PART = BLOCKS.register("factory_core_part", () -> new FactoryCorePartBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(100.0F).requiresCorrectToolForDrops().noOcclusion().noLootTable()));

    public static final RegistryObject<Block> FLUWIRUS = BLOCKS.register("fluwirus", () -> new FluwirusBlock(BlockBehaviour.Properties.copy(Blocks.STONE).noCollission().sound(SoundType.FLOWERING_AZALEA).instabreak().noOcclusion()));
    public static final RegistryObject<Block> CRUSADER_SKEL = BLOCKS.register("crusader_skel", () -> new CrusaderSkelBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion().sound(SoundType.BONE_BLOCK).instabreak()));

    public static final RegistryObject<Block> VIBRIT = BLOCKS.register("vibrit", () -> new VibritBlock(BlockBehaviour.Properties.of().sound(SoundType.BASALT).instabreak().noOcclusion()));

    public static final RegistryObject<Block> E_PIPE = BLOCKS.register("e_pipe", () -> new EPipeBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.NETHERITE_BLOCK).noOcclusion().strength(3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> ENTROPY_BARREL = BLOCKS.register("entropy_barrel", () -> new EntropyBarrelBlock(BlockBehaviour.Properties.copy(Blocks.STONE).sound(SoundType.NETHERITE_BLOCK).noOcclusion().strength(4.0F).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> DOUM_PALM_LOG = BLOCKS.register("doum_palm_log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_LOG)));
    public static final RegistryObject<Block> DOUM_PALM_WOOD = BLOCKS.register("doum_palm_wood", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_WOOD)));
    public static final RegistryObject<Block> STRIPPED_DOUM_PALM_LOG = BLOCKS.register("stripped_doum_palm_log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.STRIPPED_JUNGLE_LOG)));
    public static final RegistryObject<Block> STRIPPED_DOUM_PALM_WOOD = BLOCKS.register("stripped_doum_palm_wood", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.STRIPPED_JUNGLE_WOOD)));
    public static final RegistryObject<Block> DOUM_PALM_PLANKS = BLOCKS.register("doum_palm_planks", () -> new Block(BlockBehaviour.Properties.copy(Blocks.JUNGLE_PLANKS)));
    public static final RegistryObject<Block> DOUM_PALM_SLAB = BLOCKS.register("doum_palm_slab", () -> new SlabBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_SLAB)));
    public static final RegistryObject<Block> DOUM_PALM_STAIRS = BLOCKS.register("doum_palm_stairs", () -> new StairBlock(() -> DOUM_PALM_PLANKS.get().defaultBlockState(), BlockBehaviour.Properties.copy(Blocks.JUNGLE_STAIRS)));
    public static final RegistryObject<Block> DOUM_PALM_LEAVES = BLOCKS.register("doum_palm_leaves", () -> new LeavesBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_LEAVES).noOcclusion()));
    public static final RegistryObject<Block> DOUM_PALM_SAPLING = BLOCKS.register("doum_palm_sapling", () -> new com.benji.oasiso.common.block.DoumPalmSaplingBlock(new net.minecraft.world.level.block.grower.JungleTreeGrower(), BlockBehaviour.Properties.copy(Blocks.JUNGLE_SAPLING)));
    public static final RegistryObject<Block> DOUM_PALM_DOOR = BLOCKS.register("doum_palm_door", () -> new DoorBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_DOOR), net.minecraft.world.level.block.state.properties.BlockSetType.JUNGLE));
    public static final RegistryObject<Block> DOUM_PALM_TRAPDOOR = BLOCKS.register("doum_palm_trapdoor", () -> new TrapDoorBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_TRAPDOOR), net.minecraft.world.level.block.state.properties.BlockSetType.JUNGLE));
    public static final RegistryObject<Block> DOUM_PALM_FENCE = BLOCKS.register("doum_palm_fence", () -> new FenceBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_FENCE)));
    public static final RegistryObject<Block> DOUM_PALM_FENCE_GATE = BLOCKS.register("doum_palm_fence_gate", () -> new FenceGateBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_FENCE_GATE), DOUM_PALM_WOOD_TYPE));
    public static final RegistryObject<Block> DOUM_PALM_BUTTON = BLOCKS.register("doum_palm_button", () -> new ButtonBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_BUTTON), net.minecraft.world.level.block.state.properties.BlockSetType.JUNGLE, 30, true));
    public static final RegistryObject<Block> DOUM_PALM_PRESSURE_PLATE = BLOCKS.register("doum_palm_pressure_plate", () -> new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, BlockBehaviour.Properties.copy(Blocks.JUNGLE_PRESSURE_PLATE), net.minecraft.world.level.block.state.properties.BlockSetType.JUNGLE));
    public static final RegistryObject<Block> DOUM_PALM_SIGN = BLOCKS.register("doum_palm_sign", () -> new StandingSignBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_SIGN), DOUM_PALM_WOOD_TYPE) {
        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            return new com.benji.oasiso.common.block.entity.DoumPalmSignBlockEntity(pos, state);
        }
    });
    public static final RegistryObject<Block> DOUM_PALM_WALL_SIGN = BLOCKS.register("doum_palm_wall_sign", () -> new WallSignBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_WALL_SIGN), DOUM_PALM_WOOD_TYPE) {
        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            return new com.benji.oasiso.common.block.entity.DoumPalmSignBlockEntity(pos, state);
        }
    });
    public static final RegistryObject<Block> DOUM_PALM_HANGING_SIGN = BLOCKS.register("doum_palm_hanging_sign", () -> new CeilingHangingSignBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_HANGING_SIGN), DOUM_PALM_WOOD_TYPE) {
        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            return new com.benji.oasiso.common.block.entity.DoumPalmHangingSignBlockEntity(pos, state);
        }
    });
    public static final RegistryObject<Block> DOUM_PALM_WALL_HANGING_SIGN = BLOCKS.register("doum_palm_wall_hanging_sign", () -> new WallHangingSignBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_WALL_HANGING_SIGN), DOUM_PALM_WOOD_TYPE) {
        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            return new com.benji.oasiso.common.block.entity.DoumPalmHangingSignBlockEntity(pos, state);
        }
    });

    private ModBlocks() {
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
