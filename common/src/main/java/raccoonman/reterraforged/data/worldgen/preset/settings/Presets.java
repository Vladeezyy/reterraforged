package raccoonman.reterraforged.data.worldgen.preset.settings;

import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings.BiomeNoise;
import raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings.BiomeShape;
import raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings.RangeValue;
import raccoonman.reterraforged.data.worldgen.preset.settings.FilterSettings.Erosion;
import raccoonman.reterraforged.data.worldgen.preset.settings.FilterSettings.Smoothing;
import raccoonman.reterraforged.data.worldgen.preset.settings.RiverSettings.Lake;
import raccoonman.reterraforged.data.worldgen.preset.settings.RiverSettings.River;
import raccoonman.reterraforged.data.worldgen.preset.settings.RiverSettings.Wetland;
import raccoonman.reterraforged.data.worldgen.preset.settings.TerrainSettings.General;
import raccoonman.reterraforged.data.worldgen.preset.settings.TerrainSettings.Terrain;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings.Continent;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings.ControlPoints;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings.Properties;
import raccoonman.reterraforged.world.worldgen.noise.function.DistanceFunction;

public class Presets {

	// the mod's main preset: the terrain and biome shares of the 0.0.47 Default with a modest amount of everything added
	// since 0.0.40, so a new world shows it without a visit to the settings. Latitude climate, mushroom islands and terrain
	// size stay off
	public static Preset makeDefault() {
		Preset preset = makeBase();
		preset.miscellaneous().calderaLakes = 0.5F;
		preset.miscellaneous().lavaFlows = 0.5F;
		preset.miscellaneous().basaltColumns = 0.5F;
		preset.miscellaneous().plateauTiers = 0.5F;
		preset.miscellaneous().landArches = 0.5F;
		preset.miscellaneous().junglePillars = 0.5F;
		preset.miscellaneous().rockSpires = 0.5F;
		preset.miscellaneous().mushroomRocks = 0.5F;
		preset.miscellaneous().tiltedStrata = 0.5F;
		preset.miscellaneous().undercutCliffs = 0.5F;
		preset.miscellaneous().weathering = 0.5F;
		preset.miscellaneous().canyonWaterfalls = 0.5F;
		preset.miscellaneous().hotSprings = 0.5F;
		preset.miscellaneous().largeLakes = 0.5F;
		preset.miscellaneous().iceSpires = 0.5F;
		preset.miscellaneous().duneWind = 0.5F;
		preset.miscellaneous().farIslands = 0.5F;
		return preset;
	}

	// what Default and the presets below have in common
	private static Preset makeBase() {
		Preset preset = makePlainDefault();
		preset.climate().warmRainforestOceans = true;
		preset.rivers().course.aroundMountains = 0.6F;
		preset.rivers().course.curves = 0.3F;
		preset.rivers().course.canyons = 0.3F;
		preset.rivers().sizeVariance = 0.35F;
		preset.rivers().deltas.chance = 0.35F;
		preset.rivers().lakes.separateChance = 0.4F;
		preset.rivers().lakes.chance = 0.35F;
		preset.miscellaneous().fallenTrees = 0.6F;
		preset.miscellaneous().boulders = 0.6F;
		preset.miscellaneous().shingleBeaches = 0.5F;
		preset.miscellaneous().blackBeaches = 1.0F;
		preset.miscellaneous().coastalCliffs = 0.3F;
		// "rtf beaches": as common along the coast as in vanilla, 34 blocks wide (vanilla 42, 10 without)
		preset.miscellaneous().beachWidth = 0.7F;
		preset.miscellaneous().seaStacks = 0.6F;
		preset.miscellaneous().iceSheets = 0.4F;
		preset.miscellaneous().dunes = 0.35F;
		preset.miscellaneous().dryRivers = 0.3F;
		preset.miscellaneous().fjords = 0.2F;
		preset.miscellaneous().treeVariety = 0.4F;
		preset.miscellaneous().volcanoBiomeUsage = 1.0F;
		// the sea: a wider shelf, banks in the open sea, ridges and atolls ("rtf seafloor": half of the sea is deep, 77 % before)
		preset.world().controlPoints.deepOcean = 0.05F;
		preset.miscellaneous().shallowSeas = 0.35F;
		preset.miscellaneous().oceanRidges = 0.6F;
		preset.miscellaneous().atolls = 0.5F;
		preset.miscellaneous().oases = 0.4F;
		// there is more deep sea than in vanilla (a third of its sea), so nearly every place of the monuments' grid got one:
		// three times vanilla's for the same sea (#80, "rtf monuments"). Vanilla's 32 and 5 chunks, its salt
		preset.structures().entries.put(BuiltinStructureSets.OCEAN_MONUMENTS, new StructureSettings.StructureSetEntry(42, 7, 10387313, false));
		return preset;
	}

	// the "Default" of 0.0.32 to 0.0.47: the one of ReTerraForged 0.0.6 (TerraForged's default settings) with better
	// biome shares. Older worlds have it
	public static Preset makePlainDefault() {
		Preset preset = makeLegacyDefault();
		// new presets keep the biome mods' swamps low (#28); without them all swamps are that low anyway
		preset.climate().swampMaxHeight = 12;
		// new presets: most of the land with a forest climate is forest (0.0.6 made three quarters of it plains); about
		// twice as much forest as plains, as in vanilla
		preset.climate().forests = 0.8F;
		// new presets: biome shares nearer vanilla's (rtf biomeshare, seed 20261013, against vanilla): swamps in the wet
		// lowlands, a third of the tundra snowy, badlands in a third of the deserts, plateau biomes on the plateaus
		preset.climate().lowlandSwamps = 4;
		preset.climate().snowyTundra = 0.3F;
		preset.climate().badlands = 0.3F;
		preset.climate().plateauBiomes = 0.4F;
		// cherry groves on low ground in a twentieth of their regions: 0.8% of the land against 0.38% on the plateaus
		// alone and vanilla's 0.45% (rtf biomeshare, seed 20261013)
		preset.climate().lowlandGroves = 0.05F;
		// new presets (#52): land from 55 blocks above the sea has vanilla's mountain biomes by its height (upland, slopes
		// from 72, peaks from 94); the flat ground above the rock line keeps its grass, snow and trees, only slopes are rock
		preset.climate().altitudeBiomes = 55;
		preset.surface().erosion().rockLineSteepness = 0.4F;
		return preset;
	}

	// The other presets, each the base of "Default" with other values. Measured with "rtf presetsurvey" on six seeds: every one has a
	// flat 64x64 plot within some 500 blocks of the search center (Vast Lands 750) and its mountains well under the top
	// of the world

	// for a first world: low hills and wide meadows to build on, every kind of land and climate nearer than usual, no gorges
	// and few steep slopes
	public static Preset makeEasyStart() {
		Preset preset = makeBase();
		preset.climate().biomeShape.biomeSize = 180;
		preset.climate().snowyTundra = 0.25F;
		preset.terrain().plains.weight = 3.0F;
		preset.terrain().steppe.weight = 1.5F;
		preset.terrain().hills.weight = 1.5F;
		preset.terrain().dales.weight = 1.2F;
		preset.terrain().plateau.weight = 1.0F;
		preset.terrain().badlands.weight = 0.7F;
		preset.terrain().torridonian.weight = 0.8F;
		preset.terrain().mountains.weight = 1.5F;
		preset.terrain().volcano.weight = 1.0F;
		preset.terrain().general.globalVerticalScale = 0.85F;
		preset.rivers().riverCount = 10;
		preset.rivers().valleyWidth = 1.3F;
		preset.rivers().valleySlope = 45;
		preset.rivers().gorgeChance = 0.05F;
		preset.rivers().lakes.chance = 0.4F;
		preset.rivers().wetlands.chance = 0.4F;
		preset.miscellaneous().coastalCliffs = 0.1F;
		preset.miscellaneous().fjords = 0.0F;
		preset.miscellaneous().oases = 0.5F;
		return preset;
	}

	// also for a first world, for its views: smaller regions, so mountains, cliffs, canyons, fjords, islands and volcanoes are
	// all within a walk
	public static Preset makeScenic() {
		Preset preset = makeBase();
		preset.climate().biomeShape.biomeSize = 170;
		preset.climate().plateauBiomes = 0.6F;
		preset.climate().lowlandGroves = 0.15F;
		preset.terrain().general.terrainRegionSize = 950;
		preset.terrain().mountains.weight = 3.0F;
		preset.terrain().mountains.verticalScale = 1.15F;
		preset.terrain().volcano.weight = 3.0F;
		preset.terrain().plateau.weight = 2.0F;
		preset.terrain().torridonian.weight = 2.0F;
		preset.island().enableArchipelago = true;
		preset.island().islandDensity = 0.45F;
		preset.island().islandSize = 300.0F;
		preset.island().continentDistance = 0.4F;
		preset.island().mushroomIslands = 0.03F;
		preset.rivers().course.canyons = 0.5F;
		preset.rivers().course.curves = 0.5F;
		preset.rivers().deltas.chance = 0.5F;
		preset.rivers().riverCount = 11;
		preset.rivers().valleyWidth = 1.3F;
		preset.rivers().lakes.chance = 0.45F;
		preset.miscellaneous().coastalCliffs = 0.4F;
		preset.miscellaneous().fjords = 0.5F;
		preset.miscellaneous().dunes = 0.6F;
		preset.miscellaneous().seaStacks = 1.0F;
		preset.miscellaneous().snowLine.enabled = true;
		preset.miscellaneous().snowLine.height = 185;
		// "rtf snowheights": about one in six of the warm mountains above the line keeps its snow
		preset.miscellaneous().snowLine.warmRise = 30;
		preset.miscellaneous().snowLine.peakDepth = 5;
		preset.miscellaneous().treeVariety = 0.7F;
		preset.miscellaneous().plantDensity = 1.2F;
		preset.miscellaneous().shallowSeas = 0.4F;
		preset.miscellaneous().oceanRidges = 0.7F;
		preset.miscellaneous().atolls = 0.9F;
		preset.miscellaneous().oases = 0.8F;
		return preset;
	}

	// as on Earth: big continents with real mountain ranges, cold in the north and hot in the south, rivers that go around the
	// mountains, bare rock and snow by height
	public static Preset makeRealistic() {
		Preset preset = makeBase();
		preset.world().properties.worldHeight = 416;
		preset.world().continent.continentScale = 5000;
		preset.world().properties.oceanDepth = 90;
		preset.surface().erosion().rockMin = 175;
		preset.climate().biomeShape.biomeSize = 380;
		preset.climate().latitude = LatitudeMode.NORTH_SOUTH;
		preset.climate().latitudeSize = 10000;
		preset.climate().latitudeStrength = 0.8F;
		preset.climate().altitudeBiomes = 80;
		preset.terrain().general.legacyMountainScaling = false;
		preset.terrain().general.terrainRegionSize = 1800;
		preset.terrain().general.terrainSize = 1.4F;
		preset.terrain().mountains.verticalScale = 0.8F;
		preset.rivers().deltas.chance = 0.6F;
		preset.rivers().course.aroundMountains = 1.0F;
		preset.rivers().course.curves = 0.5F;
		preset.rivers().course.canyons = 0.5F;
		preset.rivers().sizeVariance = 0.7F;
		preset.rivers().valleyWidth = 1.5F;
		preset.rivers().riverCount = 10;
		preset.rivers().connectedRivers = 1;
		preset.rivers().mainRivers.bedWidth = 8;
		preset.rivers().lakes.chance = 0.4F;
		preset.rivers().lakes.sizeMax = 250;
		preset.rivers().wetlands.chance = 0.5F;
		preset.rivers().valleyFollowsMeanders = true;
		preset.miscellaneous().snowLine.enabled = true;
		preset.miscellaneous().snowLine.height = 215;
		// "rtf snowheights": about one in six of the warm mountains above the line keeps its snow
		preset.miscellaneous().snowLine.warmRise = 70;
		preset.miscellaneous().snowLine.variation = 20;
		preset.miscellaneous().snowLine.peakDepth = 6;
		preset.miscellaneous().coastalCliffs = 0.45F;
		preset.miscellaneous().beachWidth = 0.5F;
		preset.miscellaneous().fjords = 0.5F;
		preset.miscellaneous().shingleBeaches = 0.7F;
		preset.miscellaneous().dunes = 0.5F;
		preset.miscellaneous().dryRivers = 0.6F;
		preset.miscellaneous().boulders = 1.0F;
		preset.miscellaneous().fallenTrees = 1.0F;
		preset.miscellaneous().treeVariety = 0.6F;
		preset.miscellaneous().seaStacks = 0.8F;
		preset.miscellaneous().shallowSeas = 0.25F;
		// more of its sea is deep
		preset.structures().entries.put(BuiltinStructureSets.OCEAN_MONUMENTS, new StructureSettings.StructureSetEntry(50, 8, 10387313, false));
		preset.miscellaneous().oceanRidges = 0.9F;
		preset.miscellaneous().oases = 0.3F;
		return preset;
	}

	// close to the vanilla game: gentler land, vanilla's rock, plants and caves, none of the mod's own features. For packs with
	// their own
	public static Preset makeVanillaFriendly() {
		Preset preset = makeBase();
		preset.world().continent.continentScale = 2200;
		preset.caves().entranceCaveProbability = 1.0F;
		preset.climate().biomeShape.biomeSize = 170;
		preset.terrain().plains.weight = 3.0F;
		preset.terrain().steppe.weight = 0.8F;
		preset.terrain().hills.weight = 2.0F;
		preset.terrain().dales.weight = 1.5F;
		preset.terrain().plateau.weight = 1.0F;
		preset.terrain().badlands.weight = 0.8F;
		preset.terrain().torridonian.weight = 1.0F;
		preset.terrain().mountains.weight = 1.8F;
		preset.terrain().volcano.weight = 0.0F;
		preset.rivers().deltas.chance = 0.0F;
		preset.rivers().course.canyons = 0.0F;
		preset.miscellaneous().customBiomeFeatures = false;
		preset.miscellaneous().strataDecorator = false;
		preset.miscellaneous().volcanoBiomeUsage = 0.0F;
		preset.miscellaneous().fallenTrees = 0.0F;
		preset.miscellaneous().boulders = 0.0F;
		preset.miscellaneous().shingleBeaches = 0.0F;
		preset.miscellaneous().blackBeaches = 0.0F;
		preset.miscellaneous().coastalCliffs = 0.0F;
		preset.miscellaneous().beachWidth = 1.0F;
		preset.miscellaneous().seaStacks = 0.0F;
		preset.miscellaneous().iceSheets = 0.0F;
		preset.miscellaneous().dunes = 0.0F;
		preset.miscellaneous().dryRivers = 0.0F;
		preset.miscellaneous().fjords = 0.0F;
		preset.miscellaneous().treeVariety = 0.0F;
		preset.miscellaneous().shallowSeas = 0.5F;
		preset.miscellaneous().oceanRidges = 0.0F;
		preset.miscellaneous().atolls = 0.0F;
		preset.miscellaneous().oases = 0.0F;
		return preset;
	}

	// larger than life: tall steps and plateaus, high sea stacks, canyons, many volcanoes, islands and cherry groves
	public static Preset makeHighFantasy() {
		Preset preset = makeBase();
		preset.world().properties.worldHeight = 384;
		preset.surface().erosion().rockMin = 180;
		preset.climate().biomeShape.biomeSize = 200;
		preset.climate().lowlandGroves = 0.3F;
		preset.climate().plateauBiomes = 0.8F;
		preset.climate().swampBasins = 0.1F;
		preset.climate().altitudeBiomes = 85;
		preset.terrain().mountains.weight = 4.5F;
		preset.terrain().mountains.size = 1.6F;
		preset.terrain().torridonian.weight = 3.5F;
		preset.terrain().torridonian.verticalScale = 1.4F;
		preset.terrain().plateau.weight = 2.5F;
		preset.terrain().plateau.verticalScale = 1.4F;
		preset.terrain().volcano.weight = 3.0F;
		preset.terrain().hills.weight = 2.0F;
		preset.terrain().plains.weight = 1.5F;
		preset.terrain().steppe.weight = 0.6F;
		preset.terrain().dales.weight = 2.0F;
		preset.terrain().badlands.weight = 2.0F;
		preset.island().enableArchipelago = true;
		preset.island().islandDensity = 0.5F;
		preset.island().islandSize = 350.0F;
		preset.island().continentDistance = 0.4F;
		preset.island().mountainChance = 0.5F;
		preset.island().volcanoChance = 0.25F;
		preset.island().mushroomIslands = 0.06F;
		preset.rivers().course.canyons = 0.8F;
		preset.rivers().gorgeChance = 0.4F;
		preset.rivers().valleyWidth = 1.4F;
		preset.rivers().course.curves = 0.5F;
		preset.rivers().lakes.chance = 0.45F;
		preset.miscellaneous().coastalCliffs = 0.6F;
		preset.miscellaneous().beachWidth = 0.5F;
		preset.miscellaneous().fjords = 0.7F;
		preset.miscellaneous().seaStacks = 1.5F;
		preset.miscellaneous().seaStackHeight = 80;
		preset.miscellaneous().treeDensity = 1.25F;
		preset.miscellaneous().plantDensity = 1.5F;
		preset.miscellaneous().treeVariety = 1.0F;
		preset.miscellaneous().snowLine.enabled = true;
		preset.miscellaneous().snowLine.height = 230;
		// "rtf snowheights": about one in six of the warm mountains above the line keeps its snow
		preset.miscellaneous().snowLine.warmRise = 40;
		preset.miscellaneous().snowLine.peakDepth = 6;
		preset.miscellaneous().oceanRidges = 1.0F;
		preset.miscellaneous().atolls = 1.0F;
		preset.miscellaneous().oases = 0.7F;
		return preset;
	}

	// the highest mountains (about 235 blocks above the sea) with wide valleys between them, lakes and snow by height
	public static Preset makeToweringPeaks() {
		Preset preset = makeBase();
		preset.world().properties.worldHeight = 416;
		preset.surface().erosion().rockMin = 190;
		preset.climate().biomeShape.biomeSize = 300;
		preset.climate().altitudeBiomes = 90;
		preset.terrain().mountains.weight = 7.0F;
		preset.terrain().mountains.size = 1.8F;
		preset.terrain().hills.weight = 2.5F;
		preset.terrain().plains.weight = 1.5F;
		preset.terrain().steppe.weight = 0.5F;
		preset.terrain().dales.weight = 1.5F;
		preset.terrain().plateau.weight = 1.5F;
		preset.terrain().badlands.weight = 0.7F;
		preset.rivers().valleyWidth = 1.6F;
		preset.rivers().valleySlope = 55;
		preset.rivers().lakes.chance = 0.5F;
		preset.rivers().lakes.sizeMax = 220;
		preset.rivers().course.aroundMountains = 0.9F;
		preset.miscellaneous().snowLine.enabled = true;
		preset.miscellaneous().snowLine.height = 235;
		// "rtf snowheights": about one in six of the warm mountains above the line keeps its snow
		preset.miscellaneous().snowLine.warmRise = 50;
		preset.miscellaneous().snowLine.variation = 20;
		preset.miscellaneous().snowLine.peakDepth = 8;
		preset.miscellaneous().boulders = 1.2F;
		preset.miscellaneous().fjords = 0.6F;
		preset.miscellaneous().shingleBeaches = 0.8F;
		return preset;
	}

	// plateaus, terraced hills, badlands and volcanoes with canyons and cliffs, little flat ground
	public static Preset makeRuggedHighlands() {
		Preset preset = makeBase();
		preset.climate().forests = 0.6F;
		preset.terrain().plateau.weight = 5.0F;
		preset.terrain().plateau.verticalScale = 1.2F;
		preset.terrain().badlands.weight = 4.0F;
		preset.terrain().torridonian.weight = 5.0F;
		preset.terrain().hills.weight = 3.5F;
		preset.terrain().volcano.weight = 4.0F;
		preset.terrain().plains.weight = 1.2F;
		preset.terrain().steppe.weight = 0.8F;
		preset.terrain().dales.weight = 1.5F;
		preset.terrain().mountains.weight = 2.0F;
		preset.rivers().course.canyons = 0.9F;
		preset.rivers().gorgeChance = 0.4F;
		preset.rivers().lakes.chance = 0.4F;
		preset.miscellaneous().coastalCliffs = 0.7F;
		preset.miscellaneous().beachWidth = 0.35F;
		preset.miscellaneous().seaStacks = 1.3F;
		preset.miscellaneous().seaStackHeight = 60;
		preset.miscellaneous().boulders = 1.4F;
		preset.miscellaneous().shingleBeaches = 0.8F;
		preset.miscellaneous().fjords = 0.5F;
		preset.miscellaneous().treeDensity = 0.85F;
		return preset;
	}

	// wide, gentle plains and steppes with few mountains: room to build
	public static Preset makeRollingPlains() {
		Preset preset = makeBase();
		preset.climate().biomeShape.biomeSize = 280;
		preset.climate().forests = 0.55F;
		preset.climate().lowlandGroves = 0.12F;
		preset.terrain().plains.weight = 5.0F;
		preset.terrain().steppe.weight = 3.0F;
		preset.terrain().hills.weight = 1.5F;
		preset.terrain().dales.weight = 1.5F;
		preset.terrain().plateau.weight = 0.5F;
		preset.terrain().badlands.weight = 0.5F;
		preset.terrain().torridonian.weight = 0.3F;
		preset.terrain().mountains.weight = 0.6F;
		preset.terrain().volcano.weight = 0.4F;
		preset.terrain().general.globalVerticalScale = 0.7F;
		preset.terrain().general.terrainRegionSize = 1500;
		preset.rivers().gorgeChance = 0.0F;
		preset.rivers().valleySlope = 30;
		preset.rivers().valleyWidth = 1.5F;
		preset.rivers().lakes.chance = 0.4F;
		preset.filters().smoothing.iterations = 2;
		preset.miscellaneous().coastalCliffs = 0.0F;
		preset.miscellaneous().beachWidth = 0.9F;
		preset.miscellaneous().seaStacks = 0.0F;
		preset.miscellaneous().fjords = 0.0F;
		preset.miscellaneous().dunes = 0.2F;
		preset.miscellaneous().boulders = 0.3F;
		preset.miscellaneous().plantDensity = 1.2F;
		return preset;
	}

	// many winding rivers in wide valleys, big ones and brooks, with lakes, deltas and some gorges
	public static Preset makeRiverValleys() {
		Preset preset = makeBase();
		preset.rivers().riverCount = 14;
		preset.rivers().valleyWidth = 1.6F;
		preset.rivers().gorgeChance = 0.3F;
		preset.rivers().lakes.chance = 0.5F;
		preset.rivers().course.aroundMountains = 1.0F;
		preset.rivers().course.curves = 0.8F;
		preset.rivers().course.canyons = 0.6F;
		preset.rivers().sizeVariance = 0.8F;
		preset.rivers().connectedRivers = 2;
		preset.rivers().deltas.chance = 0.8F;
		preset.rivers().mainRivers.bedWidth = 8;
		preset.rivers().mainRivers.bankWidth = 24;
		preset.rivers().lakes.separateChance = 0.5F;
		preset.rivers().lakes.sizeMax = 200;
		preset.rivers().valleyFollowsMeanders = true;
		return preset;
	}

	// wide swamps just above the sea, river deltas, more lakes and wetlands
	public static Preset makeWetlands() {
		Preset preset = makeBase();
		preset.climate().swampBasins = 0.25F;
		preset.climate().lowlandSwamps = 12;
		preset.climate().moisture.bias = 0.12F;
		preset.terrain().general.globalVerticalScale = 0.85F;
		preset.terrain().mountains.weight = 1.5F;
		preset.terrain().badlands.weight = 0.5F;
		preset.terrain().plains.weight = 2.5F;
		preset.rivers().lakes.chance = 0.5F;
		preset.rivers().wetlands.chance = 0.9F;
		preset.rivers().deltas.chance = 1.0F;
		preset.rivers().deltas.arms = 6;
		preset.rivers().course.curves = 0.7F;
		preset.rivers().branchAmount = 1.4F;
		preset.rivers().gorgeChance = 0.1F;
		preset.miscellaneous().treeDensity = 1.1F;
		preset.miscellaneous().plantDensity = 1.3F;
		preset.miscellaneous().fallenTrees = 1.2F;
		preset.miscellaneous().treeVariety = 0.6F;
		return preset;
	}

	// a wet climate and dense, varied forests with fallen trees, more grass and flowers
	public static Preset makeLushWilds() {
		Preset preset = makeBase();
		preset.climate().forests = 1.0F;
		preset.climate().moisture.bias = 0.35F;
		preset.climate().lowlandGroves = 0.25F;
		preset.climate().plateauBiomes = 0.6F;
		preset.climate().snowyTundra = 0.2F;
		preset.terrain().dales.weight = 2.5F;
		preset.terrain().hills.weight = 2.5F;
		preset.terrain().badlands.weight = 0.5F;
		preset.rivers().lakes.chance = 0.45F;
		preset.miscellaneous().treeDensity = 1.5F;
		preset.miscellaneous().grassDensity = 1.4F;
		preset.miscellaneous().plantDensity = 1.8F;
		preset.miscellaneous().treeVariety = 1.0F;
		preset.miscellaneous().fallenTrees = 1.5F;
		preset.miscellaneous().boulders = 0.8F;
		return preset;
	}

	// broken up continents with many big islands between them, some volcanic, the spawn on an island
	public static Preset makeArchipelago() {
		Preset preset = makeBase();
		preset.world().continent.continentScale = 2600;
		preset.world().continent.continentSkipping = 0.45F;
		preset.world().properties.spawnType = SpawnType.ISLANDS;
		preset.world().properties.oceanDepth = 80;
		preset.climate().biomeShape.biomeSize = 180;
		preset.island().enableArchipelago = true;
		preset.island().islandDensity = 0.85F;
		preset.island().islandSize = 450.0F;
		preset.island().continentDistance = 0.3F;
		preset.island().mountainChance = 0.35F;
		preset.island().volcanoChance = 0.2F;
		preset.island().mushroomIslands = 0.04F;
		preset.miscellaneous().blackBeaches = 1.0F;
		preset.miscellaneous().seaStacks = 1.2F;
		preset.miscellaneous().coastalCliffs = 0.4F;
		preset.miscellaneous().atolls = 1.0F;
		return preset;
	}

	// one land without oceans, crossed by more rivers and lakes
	public static Preset makeEndlessContinent() {
		Preset preset = makeBase();
		preset.world().continent.continentType = ContinentType.INFINITE;
		preset.climate().biomeShape.biomeSize = 260;
		preset.rivers().riverCount = 12;
		preset.rivers().lakes.chance = 0.5F;
		preset.rivers().lakes.sizeMax = 260;
		preset.rivers().lakes.separateChance = 0.5F;
		preset.rivers().course.canyons = 0.5F;
		preset.rivers().course.curves = 0.5F;
		preset.miscellaneous().dunes = 0.5F;
		preset.miscellaneous().dryRivers = 0.4F;
		return preset;
	}

	// a cold world: snowy plains, taiga and mountains cut by fjords, ice sheets on the sea; milder land in between
	public static Preset makeFrozenNorth() {
		Preset preset = makeBase();
		preset.climate().temperature.bias = -0.95F;
		preset.climate().snowyTundra = 0.5F;
		preset.climate().forests = 1.0F;
		preset.terrain().mountains.weight = 3.0F;
		preset.terrain().mountains.size = 1.2F;
		preset.terrain().badlands.weight = 0.3F;
		preset.terrain().steppe.weight = 0.7F;
		preset.rivers().lakes.chance = 0.5F;
		preset.rivers().valleyWidth = 1.3F;
		preset.miscellaneous().fjords = 0.8F;
		preset.miscellaneous().iceSheets = 1.0F;
		preset.miscellaneous().iceSheetSize = 48;
		preset.miscellaneous().shingleBeaches = 1.0F;
		preset.miscellaneous().coastalCliffs = 0.5F;
		preset.miscellaneous().seaStacks = 1.2F;
		preset.miscellaneous().snowLine.enabled = true;
		preset.miscellaneous().snowLine.height = 135;
		preset.miscellaneous().snowLine.variation = 16;
		preset.miscellaneous().snowLine.peakDepth = 7;
		preset.miscellaneous().boulders = 1.3F;
		preset.miscellaneous().dunes = 0.0F;
		return preset;
	}

	// a hot and dry world: dunes, dry river beds, badlands and plateaus cut by canyons
	public static Preset makeDesertCanyons() {
		Preset preset = makeBase();
		preset.climate().temperature.bias = 0.85F;
		preset.climate().moisture.bias = -0.7F;
		preset.climate().badlands = 0.5F;
		preset.climate().snowyTundra = 0.0F;
		preset.climate().lowlandSwamps = 1;
		preset.terrain().plateau.weight = 4.0F;
		preset.terrain().badlands.weight = 5.0F;
		preset.terrain().torridonian.weight = 1.5F;
		preset.terrain().mountains.weight = 1.8F;
		preset.terrain().steppe.weight = 2.0F;
		preset.terrain().volcano.weight = 1.5F;
		preset.rivers().course.canyons = 1.0F;
		preset.rivers().gorgeChance = 0.45F;
		preset.rivers().lakes.chance = 0.2F;
		preset.rivers().wetlands.chance = 0.15F;
		preset.miscellaneous().dunes = 0.8F;
		preset.miscellaneous().duneHeight = 16;
		preset.miscellaneous().dryRivers = 0.6F;
		preset.miscellaneous().desertPlantDensity = 1.5F;
		preset.miscellaneous().iceSheets = 0.0F;
		preset.miscellaneous().fjords = 0.0F;
		preset.miscellaneous().boulders = 1.0F;
		preset.miscellaneous().oases = 0.7F;
		return preset;
	}

	// everything larger: big continents, regions, biomes and mountains. For long journeys, horses and Distant Horizons
	public static Preset makeVastLands() {
		Preset preset = makeBase();
		preset.world().properties.worldHeight = 384;
		preset.world().continent.continentScale = 5000;
		preset.surface().erosion().rockMin = 160;
		preset.climate().biomeShape.biomeSize = 500;
		preset.climate().altitudeBiomes = 70;
		preset.terrain().general.terrainRegionSize = 2200;
		preset.terrain().general.terrainSize = 1.4F;
		preset.terrain().general.legacyMountainScaling = true;
		preset.rivers().riverCount = 12;
		preset.rivers().mainRivers.bedWidth = 8;
		preset.rivers().lakes.chance = 0.45F;
		preset.rivers().lakes.sizeMax = 260;
		preset.rivers().valleyWidth = 1.3F;
		return preset;
	}

	// land in pieces that float in the air, with every climate; no sea, and no rivers but the gaps they would run in
	public static Preset makeFloatingIslands() {
		Preset preset = makeBase();
		preset.world().properties.floatingIslands = true;
		preset.world().continent.continentType = ContinentType.INFINITE;
		preset.climate().biomeShape.biomeSize = 200;
		preset.climate().lowlandSwamps = 0;
		preset.terrain().general.terrainRegionSize = 900;
		preset.terrain().mountains.weight = 2.0F;
		preset.rivers().riverCount = 6;
		preset.rivers().branchAmount = 0.6F;
		return preset;
	}

	// the fastest to generate: less erosion, simpler mountains and none of the extra features
	public static Preset makeLite() {
		Preset preset = makeBase();
		preset.world().properties.worldHeight = 256;
		preset.world().continent.continentScale = 2200;
		preset.climate().biomeShape.biomeSize = 180;
		preset.terrain().general.fancyMountains = false;
		preset.terrain().general.globalVerticalScale = 0.8F;
		preset.rivers().branchAmount = 0.7F;
		preset.rivers().course.aroundMountains = 0.0F;
		preset.rivers().course.curves = 0.2F;
		preset.rivers().course.canyons = 0.0F;
		preset.rivers().deltas.chance = 0.0F;
		preset.filters().erosion.dropletsPerChunk = 50;
		preset.miscellaneous().strataDecorator = false;
		preset.miscellaneous().fjords = 0.0F;
		preset.miscellaneous().coastalCliffs = 0.0F;
		preset.miscellaneous().seaStacks = 0.0F;
		preset.miscellaneous().iceSheets = 0.0F;
		preset.miscellaneous().fallenTrees = 0.0F;
		preset.miscellaneous().boulders = 0.0F;
		preset.miscellaneous().shingleBeaches = 0.0F;
		preset.miscellaneous().treeVariety = 0.0F;
		preset.miscellaneous().dunes = 0.0F;
		preset.miscellaneous().dryRivers = 0.0F;
		preset.miscellaneous().oceanRidges = 0.0F;
		preset.miscellaneous().atolls = 0.0F;
		preset.miscellaneous().oases = 0.0F;
		return preset;
	}

	public static Preset makeLegacyDefault() {
		return new Preset(
			new WorldSettings(
				new Continent(ContinentType.MULTI_IMPROVED, DistanceFunction.EUCLIDEAN, 3000, 0.7F, 0.25F, 0.25F, 5, 0.26F, 4.33F),
				new ControlPoints(ControlPoints.DEFAULT_ISLAND_INLAND, ControlPoints.DEFAULT_ISLAND_COAST, 0.1F, 0.25F, 0.327F, 0.448F, 0.502F), 
				new Properties(SpawnType.CONTINENT_CENTER, 320, 64, 63, -54)
			), 
			new SurfaceSettings(new SurfaceSettings.Erosion(30, 140, 40, 95, 0.65F, 0.475F, 0.4F)),
			new CaveSettings(0.0F, 1.5625F, 1.0F, 1.0F, 1.0F, 0.14285715F, 0.07F, 0.02F, true, false),
			new ClimateSettings(
				new RangeValue(0, 6, 2, 0.0F, 0.98F, 0.05F), 
				new RangeValue(0, 6, 1, 0.0F, 1.0F, 0.0F), 
				new BiomeShape(225, 8, 150, 80),
				new BiomeNoise(ClimateSettings.BiomeNoise.EdgeType.SIMPLEX, 24, 2, 0.5F, 2.65F, 14)
			), 
			new TerrainSettings(
				new General(0, 1200, 0.98F, 1.0F, true, true),
				new Terrain(1.0F, 1.0F, 1.0F, 1.0F), 
				new Terrain(2.0F, 1.0F, 1.0F, 1.0F), 
				new Terrain(2.0F, 1.0F, 1.0F, 1.0F),
				new Terrain(1.5F, 1.0F, 1.0F, 1.0F),
				new Terrain(1.5F, 1.0F, 1.0F, 1.0F), 
				new Terrain(1.0F, 1.0F, 1.0F, 1.0F), 
				new Terrain(2.0F, 1.0F, 1.0F, 1.0F), 
				new Terrain(2.5F, 1.0F, 1.0F, 1.0F),
				new Terrain(5.0F, 1.0F, 1.0F, 1.0F)
		    ), 
			IslandSettings.makeDefault(),
			FakeWaterBiomeSettings.makeDefault(),
			new RiverSettings(
				0, 8, 
				new River(5, 2, 6, 20, 8, 0.75F),
				new River(4, 1, 4, 14, 5, 0.975F), 
				new Lake(0.3F, 0.0F, 0.0F, 10, 75, 150, 2, 10),
				new Wetland(0.6F, 175, 225)
			), 
			new FilterSettings(
				new Erosion(135, 12, 0.7F, 0.7F, 0.5F, 0.5F),
				new Smoothing(1, 1.8F, 0.9F)
			), 
			new StructureSettings(),
			new MiscellaneousSettings(true, 600, true, true, true, false, true, true, true, true, true, 1.0F, 0.0F)
		); 
	}
}
