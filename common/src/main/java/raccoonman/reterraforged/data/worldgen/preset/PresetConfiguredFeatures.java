package raccoonman.reterraforged.data.worldgen.preset;

import java.util.List;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;

import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.data.worldgen.placement.TreePlacements;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.WeightedPlacedFeature;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.PlaceOnGroundDecorator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import raccoonman.reterraforged.world.worldgen.feature.template.decorator.TemplateDecorators;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.RandomOffsetPlacement;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.SurfaceSettings;
import raccoonman.reterraforged.world.worldgen.feature.DecorateSnowFeature;
import raccoonman.reterraforged.world.worldgen.feature.ErodeFeature;
import raccoonman.reterraforged.world.worldgen.feature.RTFFeatures;
import raccoonman.reterraforged.world.worldgen.feature.BeachesFeature;
import raccoonman.reterraforged.world.worldgen.feature.BouldersFeature;
import raccoonman.reterraforged.world.worldgen.feature.OasisFeature;
import raccoonman.reterraforged.world.worldgen.feature.OceanFormationsFeature;
import raccoonman.reterraforged.world.worldgen.feature.WindfallFeature;
import raccoonman.reterraforged.world.worldgen.feature.SwampSurfaceFeature;
import raccoonman.reterraforged.world.worldgen.feature.chance.ChanceFeature;
import raccoonman.reterraforged.world.worldgen.feature.chance.ChanceModifier;
import raccoonman.reterraforged.world.worldgen.feature.chance.RTFChanceModifiers;
import raccoonman.reterraforged.world.worldgen.feature.template.TemplateTreeFeature;
import raccoonman.reterraforged.world.worldgen.feature.template.decorator.DecoratorConfig;
import raccoonman.reterraforged.world.worldgen.feature.template.decorator.TemplateDecorator;
import raccoonman.reterraforged.world.worldgen.feature.template.decorator.TreeContext;
import raccoonman.reterraforged.world.worldgen.feature.template.paste.PasteConfig;
import raccoonman.reterraforged.world.worldgen.feature.template.placement.TemplatePlacements;

public class PresetConfiguredFeatures {
	public static final ResourceKey<ConfiguredFeature<?, ?>> ERODE = createKey("erode");
	public static final ResourceKey<ConfiguredFeature<?, ?>> DECORATE_SNOW = createKey("decorate_snow");
	public static final ResourceKey<ConfiguredFeature<?, ?>> SWAMP_SURFACE = createKey("swamp_surface");
	public static final ResourceKey<ConfiguredFeature<?, ?>> OCEAN_FORMATIONS = createKey("ocean_formations");
	public static final ResourceKey<ConfiguredFeature<?, ?>> OASES = createKey("oases");
	public static final ResourceKey<ConfiguredFeature<?, ?>> ATOLL_REEFS = createKey("atoll_reefs");
	public static final ResourceKey<ConfiguredFeature<?, ?>> VOLCANOES = createKey("volcanoes");
	public static final ResourceKey<ConfiguredFeature<?, ?>> ROCKS = createKey("rocks");
	public static final ResourceKey<ConfiguredFeature<?, ?>> WATERS = createKey("waters");
	public static final ResourceKey<ConfiguredFeature<?, ?>> SKY_ISLANDS = createKey("sky_islands");
	public static final ResourceKey<ConfiguredFeature<?, ?>> LOOSE_BLOCKS = createKey("loose_blocks");
	public static final ResourceKey<ConfiguredFeature<?, ?>> UNDERGROUND = createKey("underground");
	public static final ResourceKey<ConfiguredFeature<?, ?>> CAVE_THEMES = createKey("cave_themes");
	public static final ResourceKey<ConfiguredFeature<?, ?>> PLATEAU_GARDENS = createKey("plateau_gardens");
	public static final ResourceKey<ConfiguredFeature<?, ?>> OASIS_PLANTS = createKey("oasis_plants");
	public static final ResourceKey<ConfiguredFeature<?, ?>> ICE_SHEETS = createKey("ice_sheets");
	public static final ResourceKey<ConfiguredFeature<?, ?>> WINDFALL = createKey("windfall");
	public static final ResourceKey<ConfiguredFeature<?, ?>> BOULDERS = createKey("boulders");
	public static final ResourceKey<ConfiguredFeature<?, ?>> BEACHES = createKey("beaches");

	public static final ResourceKey<ConfiguredFeature<?, ?>> OAK_SMALL = createKey("oak/small");
	public static final ResourceKey<ConfiguredFeature<?, ?>> OAK_FOREST = createKey("oak/forest");
	public static final ResourceKey<ConfiguredFeature<?, ?>> OAK_LARGE = createKey("oak/large");
	public static final ResourceKey<ConfiguredFeature<?, ?>> BIRCH_SMALL = createKey("birch/small");
	public static final ResourceKey<ConfiguredFeature<?, ?>> BIRCH_FOREST = createKey("birch/forest");
	public static final ResourceKey<ConfiguredFeature<?, ?>> BIRCH_LARGE = createKey("birch/large");
	public static final ResourceKey<ConfiguredFeature<?, ?>> ACACIA_BUSH = createKey("acacia/bush");
	public static final ResourceKey<ConfiguredFeature<?, ?>> ACACIA_SMALL = createKey("acacia/small");
	public static final ResourceKey<ConfiguredFeature<?, ?>> ACACIA_LARGE = createKey("acacia/large");
	public static final ResourceKey<ConfiguredFeature<?, ?>> DARK_OAK_SMALL = createKey("dark_oak/small");
	public static final ResourceKey<ConfiguredFeature<?, ?>> DARK_OAK_LARGE = createKey("dark_oak/large");
	public static final ResourceKey<ConfiguredFeature<?, ?>> HUGE_BROWN_MUSHROOM = createKey("mushrooms/huge_brown_mushroom");
	public static final ResourceKey<ConfiguredFeature<?, ?>> HUGE_RED_MUSHROOM = createKey("mushrooms/huge_red_mushroom");
	public static final ResourceKey<ConfiguredFeature<?, ?>> WILLOW_SMALL = createKey("willow/small");
	public static final ResourceKey<ConfiguredFeature<?, ?>> WILLOW_LARGE = createKey("willow/large");
	public static final ResourceKey<ConfiguredFeature<?, ?>> PINE = createKey("pine");
	public static final ResourceKey<ConfiguredFeature<?, ?>> SPRUCE_SMALL = createKey("spruce/small");
	public static final ResourceKey<ConfiguredFeature<?, ?>> SPRUCE_LARGE = createKey("spruce/large");
	public static final ResourceKey<ConfiguredFeature<?, ?>> REDWOOD_LARGE = createKey("redwood/large");
	public static final ResourceKey<ConfiguredFeature<?, ?>> REDWOOD_HUGE = createKey("redwood/huge");
	public static final ResourceKey<ConfiguredFeature<?, ?>> JUNGLE_SMALL = createKey("jungle/small");
	public static final ResourceKey<ConfiguredFeature<?, ?>> JUNGLE_LARGE = createKey("jungle/large");
	public static final ResourceKey<ConfiguredFeature<?, ?>> JUNGLE_HUGE = createKey("jungle/huge");


	// a meadow's oak with a bee nest, as the vanilla meadow trees always have one
	public static final ResourceKey<ConfiguredFeature<?, ?>> MEADOW_TREE = createKey("oak/meadow");

	public static final ResourceKey<ConfiguredFeature<?, ?>> FOREST_GRASS = createKey("forest_grass");
	public static final ResourceKey<ConfiguredFeature<?, ?>> BIRCH_FOREST_GRASS = createKey("birch_forest_grass");
	
	public static final ResourceKey<ConfiguredFeature<?, ?>> PLAINS_TREES = createKey("plains_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> FOREST_TREES = createKey("forest_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> FLOWER_FOREST_TREES = createKey("flower_forest_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> BIRCH_TREES = createKey("birch_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> DARK_FOREST_TREES = createKey("dark_forest_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> SAVANNA_TREES = createKey("savanna_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> WOODED_BADLANDS_TREES = createKey("wooded_badlands_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> SWAMP_TREES = createKey("swamp_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> FIR_TREES = createKey("fir_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> SPRUCE_TREES = createKey("spruce_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> SPRUCE_TUNDRA_TREES = createKey("spruce_tundra_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> REDWOOD_TREES = createKey("redwood_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> JUNGLE_TREES = createKey("jungle_trees");
	public static final ResourceKey<ConfiguredFeature<?, ?>> JUNGLE_EDGE_TREES = createKey("jungle_edge_trees");
	
	public static void bootstrap(Preset preset, BootstrapContext<ConfiguredFeature<?, ?>> ctx) {
		MiscellaneousSettings miscellaneous = preset.miscellaneous();
		float variety = miscellaneous.treeVariety;
		SurfaceSettings surface = preset.surface();
		SurfaceSettings.Erosion erosion = surface.erosion();
		
		ErodeFeature.Config erodeConfig = new ErodeFeature.Config(erosion.rockVariance, erosion.rockMin, erosion.dirtVariance, erosion.dirtMin, erosion.rockSteepness, erosion.dirtSteepness, erosion.screeSteepness, 6F / 255F, 3F / 255F, 256, 3F / 255F, 0.55F, miscellaneous.plainStoneErosion, miscellaneous.volcanoBiomeUsage, erosion.rockLineSteepness);
		if(miscellaneous.erosionDecorator) {
			FeatureUtils.register(ctx, ERODE, RTFFeatures.ERODE, erodeConfig);
		}
		
		if(miscellaneous.naturalSnowDecorator || miscellaneous.smoothLayerDecorator || miscellaneous.snowLine.enabled) {
			FeatureUtils.register(ctx, DECORATE_SNOW, RTFFeatures.DECORATE_SNOW, new DecorateSnowFeature.Config(miscellaneous.naturalSnowDecorator, miscellaneous.smoothLayerDecorator, erodeConfig, miscellaneous.snowLine.enabled ? miscellaneous.snowLine.height : -1, miscellaneous.snowLine.variation, miscellaneous.snowLine.depth, miscellaneous.snowLine.peakDepth, miscellaneous.snowLine.depthRange, miscellaneous.snowLine.warmRise));
		}
		
		if(miscellaneous.fallenTrees > 0.0F) {
			FeatureUtils.register(ctx, WINDFALL, RTFFeatures.WINDFALL, new WindfallFeature.Config(miscellaneous.fallenTrees));
		}
		if(miscellaneous.boulders > 0.0F) {
			FeatureUtils.register(ctx, BOULDERS, RTFFeatures.BOULDERS, new BouldersFeature.Config(miscellaneous.boulders));
		}
		if(miscellaneous.hasBeaches()) {
			FeatureUtils.register(ctx, BEACHES, RTFFeatures.BEACHES, new BeachesFeature.Config(miscellaneous.shingleBeaches, miscellaneous.blackBeaches));
		}
		if(miscellaneous.iceSheets > 0.0F) {
			FeatureUtils.register(ctx, ICE_SHEETS, RTFFeatures.OCEAN_FORMATIONS, new OceanFormationsFeature.Config(0.0F, miscellaneous.seaStackHeight, miscellaneous.iceSheets, miscellaneous.iceSheetSize));
		}
		if(miscellaneous.seaStacks > 0.0F) {
			FeatureUtils.register(ctx, OCEAN_FORMATIONS, RTFFeatures.OCEAN_FORMATIONS, new OceanFormationsFeature.Config(miscellaneous.seaStacks, miscellaneous.seaStackHeight, 0.0F, miscellaneous.iceSheetSize));
		}

		if(miscellaneous.atolls > 0.0F) {
			FeatureUtils.register(ctx, ATOLL_REEFS, RTFFeatures.ATOLL_REEF, net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration.NONE);
		}
		if(miscellaneous.hasRocks()) {
			FeatureUtils.register(ctx, ROCKS, RTFFeatures.ROCKS, net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration.NONE);
		}
		if(miscellaneous.hasWaters()) {
			FeatureUtils.register(ctx, WATERS, RTFFeatures.WATERS, net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration.NONE);
		}
		if(preset.world().properties.fixes(raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings.Properties.LOOSE_BLOCKS_VERSION)) {
			FeatureUtils.register(ctx, LOOSE_BLOCKS, RTFFeatures.LOOSE_BLOCKS, net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration.NONE);
		}
		if(preset.caves().hasVoids()) {
			FeatureUtils.register(ctx, UNDERGROUND, RTFFeatures.UNDERGROUND, net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration.NONE);
		}
		if(preset.miscellaneous().skyIslands > 0.0F) {
			FeatureUtils.register(ctx, SKY_ISLANDS, RTFFeatures.SKY_ISLANDS, net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration.NONE);
		}
		if(preset.caves().caveThemes > 0.0F) {
			FeatureUtils.register(ctx, CAVE_THEMES, RTFFeatures.CAVE_THEMES, net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration.NONE);
		}
		if(miscellaneous.hasVolcanoFeatures()) {
			FeatureUtils.register(ctx, VOLCANOES, RTFFeatures.VOLCANO, net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration.NONE);
		}
		if(miscellaneous.plateauTiers > 0.0F) {
			FeatureUtils.register(ctx, PLATEAU_GARDENS, RTFFeatures.PLATEAU_GARDENS, net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration.NONE);
		}
		if(miscellaneous.oases > 0.0F) {
			FeatureUtils.register(ctx, OASES, RTFFeatures.OASIS, new OasisFeature.Config(false));
			FeatureUtils.register(ctx, OASIS_PLANTS, RTFFeatures.OASIS, new OasisFeature.Config(true));
		}

		FeatureUtils.register(ctx, SWAMP_SURFACE, RTFFeatures.SWAMP_SURFACE, new SwampSurfaceFeature.Config(Blocks.CLAY.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.DIRT.defaultBlockState(), preset.world().properties.generationFixes));
		
		if(miscellaneous.customBiomeFeatures) {
			HolderGetter<PlacedFeature> placedFeatures = ctx.lookup(Registries.PLACED_FEATURE);
			Holder<PlacedFeature> oakSmall = placedFeatures.getOrThrow(PresetPlacedFeatures.OAK_SMALL);
			Holder<PlacedFeature> oakLarge = placedFeatures.getOrThrow(PresetPlacedFeatures.OAK_LARGE);
			Holder<PlacedFeature> birchSmall = placedFeatures.getOrThrow(PresetPlacedFeatures.BIRCH_SMALL);
			Holder<PlacedFeature> birchLarge = placedFeatures.getOrThrow(PresetPlacedFeatures.BIRCH_LARGE);
			Holder<PlacedFeature> acaciaBush = placedFeatures.getOrThrow(PresetPlacedFeatures.ACACIA_BUSH);
			Holder<PlacedFeature> acaciaSmall = placedFeatures.getOrThrow(PresetPlacedFeatures.ACACIA_SMALL);
			Holder<PlacedFeature> acaciaLarge = placedFeatures.getOrThrow(PresetPlacedFeatures.ACACIA_LARGE);
			Holder<PlacedFeature> hugeBrownMushroom = placedFeatures.getOrThrow(PresetPlacedFeatures.HUGE_BROWN_MUSHROOM);
			Holder<PlacedFeature> hugeRedMushroom = placedFeatures.getOrThrow(PresetPlacedFeatures.HUGE_RED_MUSHROOM);
			Holder<PlacedFeature> willowSmall = placedFeatures.getOrThrow(PresetPlacedFeatures.WILLOW_SMALL);
			Holder<PlacedFeature> willowLarge = placedFeatures.getOrThrow(PresetPlacedFeatures.WILLOW_LARGE);
			Holder<PlacedFeature> spruceSmall = placedFeatures.getOrThrow(PresetPlacedFeatures.SPRUCE_SMALL);
			Holder<PlacedFeature> spruceLarge = placedFeatures.getOrThrow(PresetPlacedFeatures.SPRUCE_LARGE);
			Holder<PlacedFeature> redwoodLarge = placedFeatures.getOrThrow(PresetPlacedFeatures.REDWOOD_LARGE);
			Holder<PlacedFeature> redwoodHuge = placedFeatures.getOrThrow(PresetPlacedFeatures.REDWOOD_HUGE);
			Holder<PlacedFeature> jungleSmall = placedFeatures.getOrThrow(PresetPlacedFeatures.JUNGLE_SMALL);
			Holder<PlacedFeature> jungleLarge = placedFeatures.getOrThrow(PresetPlacedFeatures.JUNGLE_LARGE);
			Holder<PlacedFeature> jungleHuge = placedFeatures.getOrThrow(PresetPlacedFeatures.JUNGLE_HUGE);
			Holder<PlacedFeature> jungleBush = placedFeatures.getOrThrow(TreePlacements.JUNGLE_BUSH);

			FeatureUtils.register(ctx, OAK_SMALL, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.OAK_SMALL));
			FeatureUtils.register(ctx, MEADOW_TREE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.OAK_SMALL, beeNest(1.0F), 3));
			FeatureUtils.register(ctx, OAK_FOREST, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.OAK_FOREST));
			FeatureUtils.register(ctx, OAK_LARGE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.OAK_LARGE));
			FeatureUtils.register(ctx, BIRCH_SMALL, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.BIRCH_SMALL));
			FeatureUtils.register(ctx, BIRCH_FOREST, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.BIRCH_FOREST));
			FeatureUtils.register(ctx, BIRCH_LARGE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.BIRCH_LARGE));
			FeatureUtils.register(ctx, ACACIA_BUSH, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.ACACIA_BUSH, 2));
			FeatureUtils.register(ctx, ACACIA_SMALL, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.ACACIA_SMALL));
			FeatureUtils.register(ctx, ACACIA_LARGE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.ACACIA_LARGE));
			FeatureUtils.register(ctx, DARK_OAK_SMALL, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.DARK_OAK_SMALL));
			FeatureUtils.register(ctx, DARK_OAK_LARGE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.DARK_OAK_LARGE));
			FeatureUtils.register(ctx, HUGE_BROWN_MUSHROOM, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.BROWN_MUSHROOM, 0));
			FeatureUtils.register(ctx, HUGE_RED_MUSHROOM, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.RED_MUSHROOM));
			FeatureUtils.register(ctx, WILLOW_SMALL, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.WILLOW_SMALL));
			FeatureUtils.register(ctx, WILLOW_LARGE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.WILLOW_LARGE));
			FeatureUtils.register(ctx, PINE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.PINE));
			FeatureUtils.register(ctx, SPRUCE_SMALL, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.SPRUCE_SMALL));
			FeatureUtils.register(ctx, SPRUCE_LARGE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.SPRUCE_LARGE));
			FeatureUtils.register(ctx, REDWOOD_LARGE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.REDWOOD_LARGE));
			FeatureUtils.register(ctx, REDWOOD_HUGE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.REDWOOD_HUGE));
			FeatureUtils.register(ctx, JUNGLE_SMALL, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.JUNGLE_SMALL));
			FeatureUtils.register(ctx, JUNGLE_LARGE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.JUNGLE_LARGE));
			FeatureUtils.register(ctx, JUNGLE_HUGE, RTFFeatures.TEMPLATE, makeTree(variety, PresetTemplatePaths.JUNGLE_HUGE));
			
			
			// bee nests, as on the vanilla trees these replace (plains 5 %, flower forests 2 %, forests and birch
			// forests 0.2 %): the decorator was there but never used, not in 0.0.6 either, and those biomes had no bees
			Holder<PlacedFeature> oakForestBees005 = makeTreeWithBees(variety, PresetTemplatePaths.OAK_FOREST, 0.05F, Blocks.OAK_SAPLING);
			Holder<PlacedFeature> oakLargeBees005 = makeTreeWithBees(variety, PresetTemplatePaths.OAK_LARGE, 0.05F, Blocks.OAK_SAPLING);
			FeatureUtils.register(ctx, PLAINS_TREES, Feature.RANDOM_SELECTOR, makeRandom(oakForestBees005, List.of(
				makeWeighted(0.2F, oakForestBees005), 
				makeWeighted(0.3F, oakLargeBees005)
			)));
			// leaf litter under the trees of forests and dark forests, as on the vanilla trees these replace (#37)
			Holder<PlacedFeature> oakForestBees0002 = makeTree(variety, PresetTemplatePaths.OAK_FOREST, leafLitter(0.002F), Blocks.OAK_SAPLING);
			Holder<PlacedFeature> oakLargeBees0002 = makeTree(variety, PresetTemplatePaths.OAK_LARGE, leafLitter(0.002F), Blocks.OAK_SAPLING);
			FeatureUtils.register(ctx, FOREST_TREES, Feature.RANDOM_SELECTOR, makeRandom(oakForestBees0002, List.of(
				makeWeighted(0.2F, oakForestBees0002), 
				makeWeighted(0.3F, oakLargeBees0002)
			)));
			Holder<PlacedFeature> birchForestBees002 = makeTreeWithBees(variety, PresetTemplatePaths.BIRCH_FOREST, 0.02F, Blocks.BIRCH_SAPLING);
			FeatureUtils.register(ctx, FLOWER_FOREST_TREES, Feature.RANDOM_SELECTOR, makeRandom(birchForestBees002, List.of(
				makeWeighted(0.2F, birchForestBees002), 
				makeWeighted(0.2F, makeTreeWithBees(variety, PresetTemplatePaths.BIRCH_LARGE, 0.02F, Blocks.BIRCH_SAPLING)), 
				makeWeighted(0.2F, makeTreeWithBees(variety, PresetTemplatePaths.OAK_FOREST, 0.02F, Blocks.OAK_SAPLING)), 
				makeWeighted(0.2F, makeTreeWithBees(variety, PresetTemplatePaths.OAK_LARGE, 0.02F, Blocks.OAK_SAPLING))
			)));
			FeatureUtils.register(ctx, BIRCH_TREES, RTFFeatures.CHANCE, makeChance(
				makeChanceEntry(makeTreeWithBees(variety, PresetTemplatePaths.BIRCH_LARGE, 0.002F, Blocks.BIRCH_SAPLING), 0.2F, RTFChanceModifiers.elevation(0.25F, 0.0F), RTFChanceModifiers.biomeEdge(0.1F, 0.3F)),
				makeChanceEntry(makeTreeWithBees(variety, PresetTemplatePaths.BIRCH_FOREST, 0.002F, Blocks.BIRCH_SAPLING), 0.2F, RTFChanceModifiers.elevation(0.3F, 0.0F), RTFChanceModifiers.biomeEdge(0.05F, 0.2F)),
				makeChanceEntry(makeTreeWithBees(variety, PresetTemplatePaths.BIRCH_SMALL, 0.002F, Blocks.BIRCH_SAPLING), 0.1F, RTFChanceModifiers.biomeEdge(0.25F, 0.0F)),
				makeChanceEntry(makeTreeWithBees(variety, PresetTemplatePaths.BIRCH_SMALL, 0.002F, Blocks.BIRCH_SAPLING), 0.1F, RTFChanceModifiers.elevation(0.25F, 0.65F))
			));
			Holder<PlacedFeature> darkOakLargeLitter = makeTree(variety, PresetTemplatePaths.DARK_OAK_LARGE, leafLitter(0.0F), Blocks.DARK_OAK_SAPLING);
			FeatureUtils.register(ctx, DARK_FOREST_TREES, Feature.RANDOM_SELECTOR, makeRandom(darkOakLargeLitter, List.of(
				makeWeighted(0.025F, hugeBrownMushroom),
				makeWeighted(0.05F, hugeRedMushroom),
				makeWeighted(0.3F, darkOakLargeLitter),
				makeWeighted(0.2F, makeTree(variety, PresetTemplatePaths.DARK_OAK_SMALL, leafLitter(0.0F), Blocks.DARK_OAK_SAPLING)),
				makeWeighted(0.05F, makeTree(variety, PresetTemplatePaths.BIRCH_FOREST, leafLitter(0.0F), Blocks.BIRCH_SAPLING)),
				makeWeighted(0.025F, makeTree(variety, PresetTemplatePaths.OAK_FOREST, leafLitter(0.0F), Blocks.OAK_SAPLING))
			)));
			FeatureUtils.register(ctx, SAVANNA_TREES, Feature.RANDOM_SELECTOR, makeRandom(acaciaLarge, List.of(
				makeWeighted(0.4F, acaciaLarge), 
				makeWeighted(0.15F, acaciaSmall)
			)));
			FeatureUtils.register(ctx, WOODED_BADLANDS_TREES, Feature.RANDOM_SELECTOR, makeRandom(oakSmall, List.of(
				makeWeighted(0.3F, oakSmall), 
				makeWeighted(0.2F, acaciaBush)
			)));
			FeatureUtils.register(ctx, SWAMP_TREES, Feature.RANDOM_SELECTOR, makeRandom(willowLarge, List.of(
				makeWeighted(0.2F, willowSmall), 
				makeWeighted(0.35F, willowLarge)
			)));
			FeatureUtils.register(ctx, FIR_TREES, RTFFeatures.CHANCE, makeChance(
				makeChanceEntry(spruceSmall, 0.1F, RTFChanceModifiers.elevation(0.55F, 0.2F)),
				makeChanceEntry(spruceLarge, 0.25F, RTFChanceModifiers.elevation(0.3F, 0.0F))
			));
			FeatureUtils.register(ctx, REDWOOD_TREES, RTFFeatures.CHANCE, makeChance(
				makeChanceEntry(redwoodHuge, 0.4F, RTFChanceModifiers.elevation(0.15F, 0.0F), RTFChanceModifiers.biomeEdge(0.1F, 0.3F)),
				makeChanceEntry(redwoodLarge, 0.2F, RTFChanceModifiers.elevation(0.25F, 0.0F), RTFChanceModifiers.biomeEdge(0.05F, 0.25F)),
				makeChanceEntry(spruceLarge, 0.4F, RTFChanceModifiers.elevation(0.35F, 0.15F)),
				makeChanceEntry(spruceSmall, 0.2F, RTFChanceModifiers.elevation(0.5F, 0.2F))
			));
			FeatureUtils.register(ctx, JUNGLE_TREES, Feature.RANDOM_SELECTOR, makeRandom(jungleSmall, List.of(
				makeWeighted(0.2F, jungleSmall), 
				makeWeighted(0.3F, jungleLarge),
				makeWeighted(0.4F, jungleHuge),
				makeWeighted(0.5F, jungleBush)
			)));
			FeatureUtils.register(ctx, JUNGLE_EDGE_TREES, Feature.RANDOM_SELECTOR, makeRandom(jungleSmall, List.of(
				makeWeighted(0.2F, jungleSmall), 
				makeWeighted(0.3F, jungleLarge),
				makeWeighted(0.4F, jungleBush)
			)));
			FeatureUtils.register(ctx, FOREST_GRASS, Feature.RANDOM_SELECTOR, makeRandom(
				makePatch(Blocks.SHORT_GRASS, 48),
				List.of(
					makeWeighted(0.5F, makePatch(Blocks.SHORT_GRASS, 56)),
					makeWeighted(0.4F, makePatch(Blocks.TALL_GRASS, 56)),
					makeWeighted(0.2F, makePatch(Blocks.LARGE_FERN, 48)),
					makeWeighted(0.2F, makePatch(Blocks.FERN, 24))
				)
			));
			// as the forests' above, with a few of the birch forests' lilacs and peonies (#37): it was tall grass in 4 of 5
			// patches, 5 times as much as in forests and on top of 7 patches a chunk where a vanilla birch forest has none
			FeatureUtils.register(ctx, BIRCH_FOREST_GRASS, Feature.RANDOM_SELECTOR, makeRandom(
				makePatch(Blocks.SHORT_GRASS, 48),
				List.of(
					makeWeighted(0.5F, makePatch(Blocks.SHORT_GRASS, 56)),
					makeWeighted(0.25F, makePatch(Blocks.TALL_GRASS, 56)),
					makeWeighted(0.1F, makePatch(Blocks.LILAC, 64)),
					makeWeighted(0.1F, makePatch(Blocks.LARGE_FERN, 48)),
					makeWeighted(0.1F, makePatch(Blocks.FERN, 24)),
					makeWeighted(0.05F, makePatch(Blocks.PEONY, 32))
				)
			));

	        FeatureUtils.register(ctx, MiscOverworldFeatures.DISK_CLAY, RTFFeatures.DISK, new DiskConfiguration(RuleBasedStateProvider.simple(Blocks.CLAY), BlockPredicate.matchesBlocks(List.of(Blocks.DIRT, Blocks.CLAY)), UniformInt.of(2, 3), 1));
	        FeatureUtils.register(ctx, MiscOverworldFeatures.DISK_GRAVEL, RTFFeatures.DISK, new DiskConfiguration(RuleBasedStateProvider.simple(Blocks.GRAVEL), BlockPredicate.matchesBlocks(List.of(Blocks.DIRT, Blocks.GRASS_BLOCK)), UniformInt.of(2, 5), 2));
	        FeatureUtils.register(ctx, MiscOverworldFeatures.DISK_SAND, RTFFeatures.DISK, new DiskConfiguration(new RuleBasedStateProvider(BlockStateProvider.simple(Blocks.SAND), List.of(new RuleBasedStateProvider.Rule(BlockPredicate.matchesBlocks(Direction.DOWN.getUnitVec3i(), Blocks.AIR), BlockStateProvider.simple(Blocks.SANDSTONE)))), BlockPredicate.matchesBlocks(List.of(Blocks.DIRT, Blocks.GRASS_BLOCK)), UniformInt.of(2, 6), 2));
	    }
	}

	
	private static TemplateTreeFeature.Config<?> makeTree(float variety, List<Identifier> templates) {
		return makeTree(variety, templates, 3);
	}

	private static TemplateTreeFeature.Config<?> makeTree(float variety, List<Identifier> templates, int baseExtension) {
		return makeTree(variety, templates, ImmutableList.of(), baseExtension);
	}
	
	private static List<TemplateDecorator<TreeContext>> beeNest(float chance) {
		return ImmutableList.of(TemplateDecorators.beeNest(chance));
	}

	// the chance of a bee nest (0: none) and Minecraft's leaf litter on the ground around the tree (TreeFeatures)
	private static List<TemplateDecorator<TreeContext>> leafLitter(float beeChance) {
		ImmutableList.Builder<TemplateDecorator<TreeContext>> decorators = ImmutableList.builder();
		if (beeChance > 0.0F) {
			decorators.add(TemplateDecorators.beeNest(beeChance));
		}
		decorators.add(TemplateDecorators.tree(new PlaceOnGroundDecorator(96, 4, 2, new WeightedStateProvider(VegetationFeatures.leafLitterPatchBuilder(1, 3)))));
		decorators.add(TemplateDecorators.tree(new PlaceOnGroundDecorator(150, 2, 2, new WeightedStateProvider(VegetationFeatures.leafLitterPatchBuilder(1, 4)))));
		return decorators.build();
	}

	// a tree of a biome's trees with its chance of a bee nest, placed where its sapling would grow
	private static Holder<PlacedFeature> makeTreeWithBees(float variety, List<Identifier> templates, float chance, Block sapling) {
		return makeTree(variety, templates, beeNest(chance), sapling);
	}

	private static Holder<PlacedFeature> makeTree(float variety, List<Identifier> templates, List<TemplateDecorator<TreeContext>> decorators, Block sapling) {
		return Holder.direct(new PlacedFeature(Holder.direct(new ConfiguredFeature<>(RTFFeatures.TEMPLATE, makeTree(variety, templates, decorators, 3))), ImmutableList.of(PlacementUtils.filteredByBlockSurvival(sapling))));
	}

	private static TemplateTreeFeature.Config<?> makeTree(float variety, List<Identifier> templates, List<TemplateDecorator<TreeContext>> decorators, int baseExtension) {
		return new TemplateTreeFeature.Config<>(templates, TemplatePlacements.tree(), new PasteConfig(baseExtension, false, true, false, false), new DecoratorConfig<>(decorators, ImmutableMap.of()), variety);
	}
	
	private static ChanceFeature.Config makeChance(ChanceFeature.Entry... entries) {
		return new ChanceFeature.Config(ImmutableList.copyOf(entries));
	}

	private static ChanceFeature.Entry makeChanceEntry(Holder<PlacedFeature> feature, float chance, ChanceModifier... modifiers) {
		return new ChanceFeature.Entry(feature, chance, ImmutableList.copyOf(modifiers));
	}
	
	private static RandomFeatureConfiguration makeRandom(Holder<PlacedFeature> defaultFeature, List<WeightedPlacedFeature> entries) {
		return new RandomFeatureConfiguration(entries, defaultFeature);
	}

    private static WeightedPlacedFeature makeWeighted(float weight, Holder<PlacedFeature> feature) {
    	return new WeightedPlacedFeature(feature, weight);
    }
    
    // 26.1 has no random patch feature: the block with the same tries, spread (7 / 3, triangular) and "only in air"
    // as placement modifiers, as vanilla's patches are now
    private static Holder<PlacedFeature> makePatch(Block state, int tries) {
        return Holder.direct(new PlacedFeature(Holder.direct(new ConfiguredFeature<>(Feature.SIMPLE_BLOCK, new SimpleBlockConfiguration(BlockStateProvider.simple(state.defaultBlockState())))), List.of(
            CountPlacement.of(tries),
            RandomOffsetPlacement.ofTriangle(7, 3),
            BlockPredicateFilter.forPredicate(BlockPredicate.ONLY_IN_AIR_PREDICATE)
        )));
    }
    
	private static <FC extends FeatureConfiguration, F extends Feature<FC>> Holder<PlacedFeature> makeInlined(F feature, FC featureConfiguration) {
		return Holder.direct(new PlacedFeature(Holder.direct(new ConfiguredFeature<>(feature, featureConfiguration)), ImmutableList.of()));
	}

	protected static ResourceKey<ConfiguredFeature<?, ?>> createKey(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, RTFCommon.location(name));
	}
}
