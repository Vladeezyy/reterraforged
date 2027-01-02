package raccoonman.reterraforged.data.worldgen.preset.settings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class MiscellaneousSettings {
	// the codec builder takes 16 fields at most: the ones added later are in CODEC, in the same object of the file
	private static final MapCodec<MiscellaneousSettings> FIRST_FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
		Codec.BOOL.fieldOf("smoothLayerDecorator").forGetter((s) -> s.smoothLayerDecorator),
		Codec.INT.fieldOf("strataRegionSize").forGetter((s) -> s.strataRegionSize),
		Codec.BOOL.fieldOf("strataDecorator").forGetter((s) -> s.strataDecorator),
		Codec.BOOL.fieldOf("oreCompatibleStoneOnly").forGetter((s) -> s.oreCompatibleStoneOnly),
		Codec.BOOL.fieldOf("erosionDecorator").forGetter((s) -> s.erosionDecorator),
		Codec.BOOL.fieldOf("plainStoneErosion").forGetter((s) -> s.plainStoneErosion),
		Codec.BOOL.fieldOf("naturalSnowDecorator").forGetter((s) -> s.naturalSnowDecorator),
		Codec.BOOL.fieldOf("customBiomeFeatures").forGetter((s) -> s.customBiomeFeatures),
		Codec.BOOL.fieldOf("vanillaSprings").forGetter((s) -> s.vanillaSprings),
		Codec.BOOL.fieldOf("vanillaLavaLakes").forGetter((s) -> s.vanillaLavaLakes),
		Codec.BOOL.fieldOf("vanillaLavaSprings").forGetter((s) -> s.vanillaLavaSprings),
		Codec.FLOAT.fieldOf("mountainBiomeUsage").forGetter((s) -> s.mountainBiomeUsage),
		Codec.FLOAT.fieldOf("volcanoBiomeUsage").forGetter((s) -> s.volcanoBiomeUsage),
		// added after 0.0.17: presets saved before get the strata of ReTerraForged 0.0.6
		Strata.CODEC.optionalFieldOf("strata").forGetter((s) -> java.util.Optional.of(s.strata)),
		// added in 0.0.25: presets saved before have no snow line (off)
		SnowLine.CODEC.optionalFieldOf("snowLine").forGetter((s) -> java.util.Optional.of(s.snowLine)),
		// presets saved before 0.0.20 have none: PresetMigration gives their settings that did nothing the values
		// that keep their worlds as they were
		Codec.INT.optionalFieldOf("settingsVersion", 0).forGetter((s) -> s.settingsVersion)
	).apply(instance, (smoothLayerDecorator, strataRegionSize, strataDecorator, oreCompatibleStoneOnly, erosionDecorator, plainStoneErosion, naturalSnowDecorator, customBiomeFeatures, vanillaSprings, vanillaLavaLakes, vanillaLavaSprings, mountainBiomeUsage, volcanoBiomeUsage, strata, snowLine, settingsVersion) -> {
		MiscellaneousSettings settings = new MiscellaneousSettings(smoothLayerDecorator, strataRegionSize, strataDecorator, oreCompatibleStoneOnly, erosionDecorator, plainStoneErosion, naturalSnowDecorator, customBiomeFeatures, vanillaSprings, vanillaLavaLakes, vanillaLavaSprings, mountainBiomeUsage, volcanoBiomeUsage, strata.orElseGet(Strata::makeDefault));
		settings.snowLine = snowLine.orElseGet(SnowLine::makeDefault);
		settings.settingsVersion = settingsVersion;
		return settings;
	}));
	private static final MapCodec<MiscellaneousSettings> SECOND_FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
		FIRST_FIELDS.forGetter((s) -> s),
		// presets saved before have the usual amounts (#37)
		Codec.FLOAT.optionalFieldOf("grassDensity", 1.0F).forGetter((s) -> s.grassDensity),
		Codec.FLOAT.optionalFieldOf("treeDensity", 1.0F).forGetter((s) -> s.treeDensity),
		Codec.FLOAT.optionalFieldOf("plantDensity", 1.0F).forGetter((s) -> s.plantDensity),
		// added in 0.0.40: presets saved before have the templates as they are
		Codec.FLOAT.optionalFieldOf("treeVariety", 0.0F).forGetter((s) -> s.treeVariety),
		// added in 0.0.41 (#54): before, cacti went with the plants and saguaros and Joshua trees with the trees
		Codec.FLOAT.optionalFieldOf("desertPlantDensity", 1.0F).forGetter((s) -> s.desertPlantDensity),
		// added in 0.0.43 (#51), 0 (none) for presets saved before
		Codec.FLOAT.optionalFieldOf("seaStacks", 0.0F).forGetter((s) -> s.seaStacks),
		Codec.INT.optionalFieldOf("seaStackHeight", MiscellaneousSettings.DEFAULT_SEA_STACK_HEIGHT).forGetter((s) -> s.seaStackHeight),
		Codec.FLOAT.optionalFieldOf("iceSheets", 0.0F).forGetter((s) -> s.iceSheets),
		Codec.INT.optionalFieldOf("iceSheetSize", MiscellaneousSettings.DEFAULT_ICE_SHEET_SIZE).forGetter((s) -> s.iceSheetSize),
		Codec.FLOAT.optionalFieldOf("fallenTrees", 0.0F).forGetter((s) -> s.fallenTrees),
		Codec.FLOAT.optionalFieldOf("boulders", 0.0F).forGetter((s) -> s.boulders)
	).apply(instance, (settings, grassDensity, treeDensity, plantDensity, treeVariety, desertPlantDensity, seaStacks, seaStackHeight, iceSheets, iceSheetSize, fallenTrees, boulders) -> {
		settings.grassDensity = grassDensity;
		settings.treeDensity = treeDensity;
		settings.plantDensity = plantDensity;
		settings.treeVariety = treeVariety;
		settings.desertPlantDensity = desertPlantDensity;
		settings.seaStacks = seaStacks;
		settings.seaStackHeight = seaStackHeight;
		settings.iceSheets = iceSheets;
		settings.iceSheetSize = iceSheetSize;
		settings.fallenTrees = fallenTrees;
		settings.boulders = boulders;
		return settings;
	}));
	private static final MapCodec<MiscellaneousSettings> THIRD_FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
		SECOND_FIELDS.forGetter((s) -> s),
		// added in 0.0.43 (#65, #66, #67, #69), 0 (none) for presets saved before
		Codec.FLOAT.optionalFieldOf("dunes", 0.0F).forGetter((s) -> s.dunes),
		Codec.INT.optionalFieldOf("duneHeight", MiscellaneousSettings.DEFAULT_DUNE_HEIGHT).forGetter((s) -> s.duneHeight),
		Codec.FLOAT.optionalFieldOf("dryRivers", 0.0F).forGetter((s) -> s.dryRivers),
		Codec.FLOAT.optionalFieldOf("shingleBeaches", 0.0F).forGetter((s) -> s.shingleBeaches),
		Codec.FLOAT.optionalFieldOf("blackBeaches", 0.0F).forGetter((s) -> s.blackBeaches),
		Codec.FLOAT.optionalFieldOf("fjords", 0.0F).forGetter((s) -> s.fjords),
		// added in 0.0.45 (#51)
		Codec.FLOAT.optionalFieldOf("coastalCliffs", 0.0F).forGetter((s) -> s.coastalCliffs),
		// added in 0.0.49, 0 (none) for presets saved before
		Codec.FLOAT.optionalFieldOf("shallowSeas", 0.0F).forGetter((s) -> s.shallowSeas),
		Codec.FLOAT.optionalFieldOf("oceanRidges", 0.0F).forGetter((s) -> s.oceanRidges),
		Codec.FLOAT.optionalFieldOf("atolls", 0.0F).forGetter((s) -> s.atolls),
		Codec.FLOAT.optionalFieldOf("oases", 0.0F).forGetter((s) -> s.oases),
		Codec.FLOAT.optionalFieldOf("beachWidth", 0.0F).forGetter((s) -> s.beachWidth)
	).apply(instance, (settings, dunes, duneHeight, dryRivers, shingleBeaches, blackBeaches, fjords, coastalCliffs, shallowSeas, oceanRidges, atolls, oases, beachWidth) -> {
		settings.dunes = dunes;
		settings.duneHeight = duneHeight;
		settings.dryRivers = dryRivers;
		settings.shingleBeaches = shingleBeaches;
		settings.blackBeaches = blackBeaches;
		settings.fjords = fjords;
		settings.coastalCliffs = coastalCliffs;
		settings.shallowSeas = shallowSeas;
		settings.oceanRidges = oceanRidges;
		settings.atolls = atolls;
		settings.oases = oases;
		settings.beachWidth = beachWidth;
		return settings;
	}));
	private static final MapCodec<MiscellaneousSettings> FOURTH_FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
		THIRD_FIELDS.forGetter((s) -> s),
		// added in 0.0.50, 0 (none) for presets saved before
		Codec.FLOAT.optionalFieldOf("calderaLakes", 0.0F).forGetter((s) -> s.calderaLakes),
		Codec.FLOAT.optionalFieldOf("lavaFlows", 0.0F).forGetter((s) -> s.lavaFlows),
		Codec.FLOAT.optionalFieldOf("basaltColumns", 0.0F).forGetter((s) -> s.basaltColumns),
		Codec.FLOAT.optionalFieldOf("plateauTiers", 0.0F).forGetter((s) -> s.plateauTiers),
		Codec.FLOAT.optionalFieldOf("landArches", 0.0F).forGetter((s) -> s.landArches),
		Codec.FLOAT.optionalFieldOf("junglePillars", 0.0F).forGetter((s) -> s.junglePillars),
		Codec.FLOAT.optionalFieldOf("rockSpires", 0.0F).forGetter((s) -> s.rockSpires),
		Codec.FLOAT.optionalFieldOf("mushroomRocks", 0.0F).forGetter((s) -> s.mushroomRocks),
		Codec.FLOAT.optionalFieldOf("tiltedStrata", 0.0F).forGetter((s) -> s.tiltedStrata),
		Codec.FLOAT.optionalFieldOf("undercutCliffs", 0.0F).forGetter((s) -> s.undercutCliffs),
		Codec.FLOAT.optionalFieldOf("weathering", 0.0F).forGetter((s) -> s.weathering),
		Codec.BOOL.optionalFieldOf("rockSteps", false).forGetter((s) -> s.rockSteps)
	).apply(instance, (settings, calderaLakes, lavaFlows, basaltColumns, plateauTiers, landArches, junglePillars, rockSpires, mushroomRocks, tiltedStrata, undercutCliffs, weathering, rockSteps) -> {
		settings.calderaLakes = calderaLakes;
		settings.lavaFlows = lavaFlows;
		settings.basaltColumns = basaltColumns;
		settings.plateauTiers = plateauTiers;
		settings.landArches = landArches;
		settings.junglePillars = junglePillars;
		settings.rockSpires = rockSpires;
		settings.mushroomRocks = mushroomRocks;
		settings.tiltedStrata = tiltedStrata;
		settings.undercutCliffs = undercutCliffs;
		settings.weathering = weathering;
		settings.rockSteps = rockSteps;
		return settings;
	}));
	public static final Codec<MiscellaneousSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		FOURTH_FIELDS.forGetter((s) -> s),
		// added in 0.0.50, 0 (none) for presets saved before
		Codec.FLOAT.optionalFieldOf("duneWind", 0.0F).forGetter((s) -> s.duneWind),
		Codec.FLOAT.optionalFieldOf("hotSprings", 0.0F).forGetter((s) -> s.hotSprings),
		Codec.FLOAT.optionalFieldOf("canyonWaterfalls", 0.0F).forGetter((s) -> s.canyonWaterfalls),
		Codec.FLOAT.optionalFieldOf("largeLakes", 0.0F).forGetter((s) -> s.largeLakes),
		Codec.FLOAT.optionalFieldOf("iceSpires", 0.0F).forGetter((s) -> s.iceSpires),
		Codec.FLOAT.optionalFieldOf("farIslands", 0.0F).forGetter((s) -> s.farIslands),
		Codec.FLOAT.optionalFieldOf("skyIslands", 0.0F).forGetter((s) -> s.skyIslands)
	).apply(instance, (settings, duneWind, hotSprings, canyonWaterfalls, largeLakes, iceSpires, farIslands, skyIslands) -> {
		settings.duneWind = duneWind;
		settings.hotSprings = hotSprings;
		settings.canyonWaterfalls = canyonWaterfalls;
		settings.largeLakes = largeLakes;
		settings.iceSpires = iceSpires;
		settings.farIslands = farIslands;
		settings.skyIslands = skyIslands;
		return settings;
	}));
	public static final int SETTINGS_VERSION = 2;
	public static final float MAX_GRASS_DENSITY = 3.0F;
	public static final float MAX_TREE_DENSITY = 2.0F;
	public static final float MAX_PLANT_DENSITY = 3.0F;
	public static final float MAX_DESERT_PLANT_DENSITY = 3.0F;
	public static final float MAX_SEA_STACKS = 3.0F;
	public static final float MAX_FALLEN_TREES = 3.0F;
	public static final float MAX_BOULDERS = 3.0F;
	public static final int MIN_SEA_STACK_HEIGHT = 10, MAX_SEA_STACK_HEIGHT = 120, DEFAULT_SEA_STACK_HEIGHT = 45;
	public static final int MIN_DUNE_HEIGHT = 3, MAX_DUNE_HEIGHT = 30, DEFAULT_DUNE_HEIGHT = 9;
	public static final int MIN_ICE_SHEET_SIZE = 12, MAX_ICE_SHEET_SIZE = 200, DEFAULT_ICE_SHEET_SIZE = 32;
	
	public boolean smoothLayerDecorator;
	public int strataRegionSize;
	public boolean strataDecorator;
	public boolean oreCompatibleStoneOnly;
	public boolean erosionDecorator;
	public boolean plainStoneErosion;
	public int settingsVersion = SETTINGS_VERSION;
	public boolean naturalSnowDecorator;
	public boolean customBiomeFeatures;
	// with custom biome features: 1 the usual amount, 0 none (PresetBiomeModifierData, VegetationDensity)
	public float grassDensity = 1.0F;
	public float treeDensity = 1.0F;
	public float plantDensity = 1.0F;
	// cacti, saguaros, Joshua trees and dead bushes, apart from the trees and plants (#54)
	public float desertPlantDensity = 1.0F;
	// #51 (OceanFormations): how many groups of sea stacks stand off the steep coasts (1 the usual amount, 0 none) and how
	// high they are at most (as high as the cliff beside them); how far the split ice reaches from the snowy coasts and how
	// much drifts out in the cold seas (0 none, 1 the most) and how wide a floe is, in blocks
	public float seaStacks = 0.0F;
	public int seaStackHeight = DEFAULT_SEA_STACK_HEIGHT;
	public float iceSheets = 0.0F;
	public int iceSheetSize = DEFAULT_ICE_SHEET_SIZE;
	// fallen trees in the woods (WindfallFeature), boulders and scree (BouldersFeature): 1 the usual amount, 0 none
	public float fallenTrees = 0.0F;
	public float boulders = 0.0F;
	// DesertGround: the share of the deserts' flat land with dunes and how high the highest are, in blocks (#65); the
	// share of the deserts' rivers that are dry beds (#66)
	public float dunes = 0.0F;
	public int duneHeight = DEFAULT_DUNE_HEIGHT;
	public float dryRivers = 0.0F;
	// BeachesFeature (#67): the share of the cold and rocky coasts with shingle, of the coasts by volcanoes with black sand
	public float shingleBeaches = 0.0F;
	public float blackBeaches = 0.0F;
	// Fjords (#69): the share of the places on the cold coasts that have one
	public float fjords = 0.0F;
	// CoastalCliffs (#51): the share of the continents' coasts that are cliffs
	public float coastalCliffs = 0.0F;
	// SeaFloorPopulator: the share of the open sea that is shallow banks, of the ocean ridges that rise from its floor
	public float shallowSeas = 0.0F;
	public float oceanRidges = 0.0F;
	// Atolls: the share of the places in the warm open seas that have one
	public float atolls = 0.0F;
	// Oases: the share of the places in the deserts that have one
	public float oases = 0.0F;
	// WideBeaches: how wide the beaches of the continents' low coasts are, 0 as narrow as they were
	public float beachWidth = 0.0F;
	// Volcanoes: the share of the volcanoes with a lake in a caldera; of the others, the share with lava flows
	public float calderaLakes = 0.0F;
	public float lavaFlows = 0.0F;
	// BasaltColumns: the share of the places on volcanoes and on the coasts beside them that have a field of columns
	public float basaltColumns = 0.0F;
	// Populators.makePlateau: the share of the plateaus' tops with a second step on them
	public float plateauTiers = 0.0F;
	// RockFormations: the share of the places in the deserts with an arch of rock, in the jungles with a group of pillars, in the
	// dry and windy lands with leaning spires, in the deserts with mushroom rocks
	public float landArches = 0.0F;
	public float junglePillars = 0.0F;
	public float rockSpires = 0.0F;
	public float mushroomRocks = 0.0F;
	// TiltedStrata: the share of the places in open land with a field of tilted beds of rock
	public float tiltedStrata = 0.0F;
	// UndercutCliffs: the share of the sea cliffs with a notch and grottoes at their foot
	public float undercutCliffs = 0.0F;
	// RocksFeature: how many streaks the cliffs have; slabs where slopes of rock step up
	public float weathering = 0.0F;
	public boolean rockSteps = false;
	// DesertGround: how far the wind turns over the deserts
	public float duneWind = 0.0F;
	// HotSprings: the share of the places near volcanoes with a field of pools
	public float hotSprings = 0.0F;
	// Waterfalls: the share of the steep places beside rivers with a waterfall
	public float canyonWaterfalls = 0.0F;
	// LargeLakes: the share of the places in the cold lands with a large lake
	public float largeLakes = 0.0F;
	// RockFormations: the share of the places in the snowy lands with a group of spires of ice
	public float iceSpires = 0.0F;
	// FarIslands: the share of the places in the open sea with a lone island
	public float farIslands = 0.0F;
	// how many places over the open sea have a group of islands in the air (SkyIslands), 0: none
	public float skyIslands = 0.0F;
	// with custom biome features: how much the mod's template trees differ from tree to tree (TemplateTreeFeature: a
	// taller trunk, some outer leaves gone), 0 the templates as they are
	public float treeVariety = 0.0F;
	public boolean vanillaSprings;
	public boolean vanillaLavaLakes;
	public boolean vanillaLavaSprings;
    public float mountainBiomeUsage;
    public float volcanoBiomeUsage;
    public final Strata strata;
    public SnowLine snowLine = SnowLine.makeDefault();
	
	public MiscellaneousSettings(
		boolean smoothLayerDecorator,
		int strataRegionSize,
		boolean strataDecorator,
		boolean oreCompatibleStoneOnly,
		boolean erosionDecorator,
		boolean plainStoneErosion,
		boolean naturalSnowDecorator,
		boolean customBiomeFeatures,
		boolean vanillaSprings,
		boolean vanillaLavaLakes,
		boolean vanillaLavaSprings,
	    float mountainBiomeUsage,
	    float volcanoBiomeUsage
	) {
		this(smoothLayerDecorator, strataRegionSize, strataDecorator, oreCompatibleStoneOnly, erosionDecorator, plainStoneErosion, naturalSnowDecorator, customBiomeFeatures, vanillaSprings, vanillaLavaLakes, vanillaLavaSprings, mountainBiomeUsage, volcanoBiomeUsage, Strata.makeDefault());
	}
	
	public MiscellaneousSettings(
		boolean smoothLayerDecorator,
		int strataRegionSize,
		boolean strataDecorator,
		boolean oreCompatibleStoneOnly,
		boolean erosionDecorator,
		boolean plainStoneErosion,
		boolean naturalSnowDecorator,
		boolean customBiomeFeatures,
		boolean vanillaSprings,
		boolean vanillaLavaLakes,
		boolean vanillaLavaSprings,
	    float mountainBiomeUsage,
	    float volcanoBiomeUsage,
	    Strata strata
	) {
		this.smoothLayerDecorator = smoothLayerDecorator;
		this.strataRegionSize = strataRegionSize;
		this.strataDecorator = strataDecorator;
		this.oreCompatibleStoneOnly = oreCompatibleStoneOnly;
		this.erosionDecorator = erosionDecorator;
		this.plainStoneErosion = plainStoneErosion;
		this.naturalSnowDecorator = naturalSnowDecorator;
		this.customBiomeFeatures = customBiomeFeatures;
		this.vanillaSprings = vanillaSprings;
		this.vanillaLavaLakes = vanillaLavaLakes;
		this.vanillaLavaSprings = vanillaLavaSprings;
		this.mountainBiomeUsage = mountainBiomeUsage;
		this.volcanoBiomeUsage = volcanoBiomeUsage;
		this.strata = strata;
	}
	
	public MiscellaneousSettings copy() {
		MiscellaneousSettings copy = new MiscellaneousSettings(this.smoothLayerDecorator, this.strataRegionSize, this.strataDecorator, this.oreCompatibleStoneOnly, this.erosionDecorator, this.plainStoneErosion, this.naturalSnowDecorator, this.customBiomeFeatures, this.vanillaSprings, this.vanillaLavaLakes, this.vanillaLavaSprings, this.mountainBiomeUsage, this.volcanoBiomeUsage, this.strata.copy());
		copy.snowLine = this.snowLine.copy();
		copy.settingsVersion = this.settingsVersion;
		copy.grassDensity = this.grassDensity;
		copy.treeDensity = this.treeDensity;
		copy.plantDensity = this.plantDensity;
		copy.desertPlantDensity = this.desertPlantDensity;
		copy.treeVariety = this.treeVariety;
		copy.seaStacks = this.seaStacks;
		copy.seaStackHeight = this.seaStackHeight;
		copy.iceSheets = this.iceSheets;
		copy.iceSheetSize = this.iceSheetSize;
		copy.fallenTrees = this.fallenTrees;
		copy.boulders = this.boulders;
		copy.dunes = this.dunes;
		copy.duneHeight = this.duneHeight;
		copy.dryRivers = this.dryRivers;
		copy.shingleBeaches = this.shingleBeaches;
		copy.blackBeaches = this.blackBeaches;
		copy.fjords = this.fjords;
		copy.coastalCliffs = this.coastalCliffs;
		copy.shallowSeas = this.shallowSeas;
		copy.oceanRidges = this.oceanRidges;
		copy.atolls = this.atolls;
		copy.oases = this.oases;
		copy.beachWidth = this.beachWidth;
		copy.calderaLakes = this.calderaLakes;
		copy.lavaFlows = this.lavaFlows;
		copy.basaltColumns = this.basaltColumns;
		copy.plateauTiers = this.plateauTiers;
		copy.landArches = this.landArches;
		copy.junglePillars = this.junglePillars;
		copy.rockSpires = this.rockSpires;
		copy.mushroomRocks = this.mushroomRocks;
		copy.tiltedStrata = this.tiltedStrata;
		copy.undercutCliffs = this.undercutCliffs;
		copy.weathering = this.weathering;
		copy.rockSteps = this.rockSteps;
		copy.duneWind = this.duneWind;
		copy.hotSprings = this.hotSprings;
		copy.canyonWaterfalls = this.canyonWaterfalls;
		copy.largeLakes = this.largeLakes;
		copy.iceSpires = this.iceSpires;
		copy.farIslands = this.farIslands;
		copy.skyIslands = this.skyIslands;
		return copy;
	}

	public boolean hasVolcanoFeatures() {
		return this.calderaLakes > 0.0F || this.lavaFlows > 0.0F || this.basaltColumns > 0.0F;
	}

	/** Anything WatersFeature has to do */
	public boolean hasWaters() {
		return this.canyonWaterfalls > 0.0F || this.hotSprings > 0.0F;
	}

	/** Anything RocksFeature has to do */
	public boolean hasRocks() {
		return this.landArches > 0.0F || this.junglePillars > 0.0F || this.rockSpires > 0.0F || this.mushroomRocks > 0.0F || this.iceSpires > 0.0F || this.tiltedStrata > 0.0F || this.undercutCliffs > 0.0F || this.weathering > 0.0F || this.rockSteps;
	}

	public boolean hasBeaches() {
		return this.shingleBeaches > 0.0F || this.blackBeaches > 0.0F;
	}

	/**
	 * Snow above a height whatever the biome (a mountain keeps the biome of its climate, so a warm one had no snow on
	 * its peaks): above Y {@code height}, give or take {@code variation} blocks, the ground and the trees get snow and
	 * still water freezes. Off by default: ReTerraForged 0.0.6 had none. The snow is {@code depth} layers deep (of 8, a
	 * full block) at the line and {@code peakDepth} layers {@code depthRange} blocks above it and higher, in between it
	 * goes from one to the other; 1 and 1 (the default, presets made before 0.0.26): one layer everywhere.
	 * In a warm climate (savannas, jungles) the line is {@code warmRise} blocks higher, in a hot one (deserts) half as much
	 * again, as on Earth: a hill in a savanna stays bare, a very high mountain has a white top (#79). Presets saved before
	 * read 0: the same height in every climate.
	 */
	public static class SnowLine {
		public static final Codec<SnowLine> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.BOOL.fieldOf("enabled").forGetter((s) -> s.enabled),
			Codec.INT.fieldOf("height").forGetter((s) -> s.height),
			Codec.INT.fieldOf("variation").forGetter((s) -> s.variation),
			Codec.INT.optionalFieldOf("depth", 1).forGetter((s) -> s.depth),
			Codec.INT.optionalFieldOf("peakDepth", 1).forGetter((s) -> s.peakDepth),
			Codec.INT.optionalFieldOf("depthRange", 64).forGetter((s) -> s.depthRange),
			Codec.INT.optionalFieldOf("warmRise", 0).forGetter((s) -> s.warmRise)
		).apply(instance, SnowLine::new));

		public boolean enabled;
		public int height;
		public int variation;
		public int depth;
		public int peakDepth;
		public int depthRange;
		public int warmRise;

		public SnowLine(boolean enabled, int height, int variation, int depth, int peakDepth, int depthRange, int warmRise) {
			this.enabled = enabled;
			this.height = height;
			this.variation = variation;
			this.depth = depth;
			this.peakDepth = peakDepth;
			this.depthRange = depthRange;
			this.warmRise = warmRise;
		}

		public static SnowLine makeDefault() {
			return new SnowLine(false, DEFAULT_HEIGHT, 12, 1, 1, DEFAULT_DEPTH_RANGE, DEFAULT_WARM_RISE);
		}

		public SnowLine copy() {
			return new SnowLine(this.enabled, this.height, this.variation, this.depth, this.peakDepth, this.depthRange, this.warmRise);
		}

		public static final int DEFAULT_HEIGHT = 140;
		public static final int DEFAULT_DEPTH_RANGE = 64;
		public static final int MAX_DEPTH = 8;
		public static final int DEFAULT_WARM_RISE = 40;
		public static final int MAX_WARM_RISE = 512;
	}

	/**
	 * The rock bands of the strata decorator: how many layers a strata region has and how thick they are relative to
	 * each other (a layer's thickness is its depth over the sum of all depths, times the height of the column).
	 * ReTerraForged 0.0.6: 10 to 30 layers, depths 0.1 to 1.5.
	 */
	public static class Strata {
		public static final Codec<Strata> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.fieldOf("minLayers").forGetter((s) -> s.minLayers),
			Codec.INT.fieldOf("maxLayers").forGetter((s) -> s.maxLayers),
			Codec.FLOAT.fieldOf("minDepth").forGetter((s) -> s.minDepth),
			Codec.FLOAT.fieldOf("maxDepth").forGetter((s) -> s.maxDepth)
		).apply(instance, Strata::new));
		
		public int minLayers;
		public int maxLayers;
		public float minDepth;
		public float maxDepth;
		
		public Strata(int minLayers, int maxLayers, float minDepth, float maxDepth) {
			this.minLayers = minLayers;
			this.maxLayers = maxLayers;
			this.minDepth = minDepth;
			this.maxDepth = maxDepth;
		}
		
		public static Strata makeDefault() {
			return new Strata(10, 30, 0.1F, 1.5F);
		}
		
		public Strata copy() {
			return new Strata(this.minLayers, this.maxLayers, this.minDepth, this.maxDepth);
		}
	}
}
