package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.Optional;

import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;
import raccoonman.reterraforged.client.data.RTFTranslationKeys;
import raccoonman.reterraforged.client.gui.screen.page.LinkedPageScreen.Page;
import raccoonman.reterraforged.client.gui.screen.presetconfig.PresetListPage.PresetEntry;
import raccoonman.reterraforged.client.gui.widget.Slider;
import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;

public class MiscellaneousPage extends PresetEditorPage {
	private CycleButton<Boolean> smoothLayerDecorator;
	private Slider strataRegionSize;
	private CycleButton<Boolean> strataDecorator;
	private Slider strataMinLayers;
	private Slider strataMaxLayers;
	private Slider strataMinDepth;
	private Slider strataMaxDepth;
	private CycleButton<Boolean> oreCompatibleStoneOnly;
	private CycleButton<Boolean> erosionDecorator;
	private CycleButton<Boolean> plainStoneErosion;
	private CycleButton<Boolean> naturalSnowDecorator;
	private CycleButton<Boolean> snowLine;
	private Slider snowLineHeight;
	private Slider snowLineVariation;
	private Slider snowLineWarmRise;
	private Slider snowLineDepth;
	private Slider snowLinePeakDepth;
	private Slider snowLineDepthRange;
	private CycleButton<Boolean> customBiomeFeatures;
	private Slider grassDensity;
	private Slider treeDensity;
	private Slider treeVariety;
	private Slider plantDensity;
	private Slider desertPlantDensity;
	private Slider dunes;
	private Slider duneHeight;
	private Slider dryRivers;
	private Slider fjords;
	private Slider coastalCliffs;
	private Slider beachWidth;
	private Slider shallowSeas;
	private Slider oceanRidges;
	private Slider atolls;
	private Slider oases;
	private Slider calderaLakes;
	private Slider lavaFlows;
	private Slider basaltColumns;
	private Slider plateauTiers;
	private Slider landArches;
	private Slider junglePillars;
	private Slider rockSpires;
	private Slider mushroomRocks;
	private Slider tiltedStrata;
	private Slider undercutCliffs;
	private Slider weathering;
	private CycleButton<Boolean> rockSteps;
	private Slider duneWind;
	private Slider hotSprings;
	private Slider canyonWaterfalls;
	private Slider largeLakes;
	private Slider iceSpires;
	private Slider farIslands;
	private Slider skyIslands;
	private Slider shingleBeaches;
	private Slider blackBeaches;
	private Slider seaStacks;
	private Slider seaStackHeight;
	private Slider iceSheets;
	private Slider iceSheetSize;
	private Slider fallenTrees;
	private Slider boulders;
	private CycleButton<Boolean> vanillaSprings;
	private CycleButton<Boolean> vanillaLavaLakes;
	private CycleButton<Boolean> vanillaLavaSprings;
	private Slider mountainBiomeUsage;
	private Slider volcanoBiomeUsage;
	
	public MiscellaneousPage(PresetConfigScreen screen, PresetEntry preset) {
		super(screen, preset);
	}

	@Override
	public Component title() {
		return Component.translatable(RTFTranslationKeys.GUI_MISCELLANEOUS_SETTINGS_TITLE);
	}

	@Override
	public void init() {
		super.init();
		
		Preset preset = this.preset.getPreset();
		MiscellaneousSettings miscellaneous = preset.miscellaneous();
		
		this.smoothLayerDecorator = PresetWidgets.createToggle(miscellaneous.smoothLayerDecorator, RTFTranslationKeys.GUI_BUTTON_SMOOTH_LAYER_DECORATOR, (button, value) -> {
			miscellaneous.smoothLayerDecorator = value;
		});
		this.strataRegionSize = PresetWidgets.createIntSlider(miscellaneous.strataRegionSize, 50, 1000, RTFTranslationKeys.GUI_SLIDER_STRATA_REGION_SIZE, (slider, value) -> {
			miscellaneous.strataRegionSize = (int) slider.scaleValue(value);
			return value;
		});
		this.strataDecorator = PresetWidgets.createToggle(miscellaneous.strataDecorator, RTFTranslationKeys.GUI_BUTTON_STRATA_DECORATOR, (button, value) -> {
			miscellaneous.strataDecorator = value;
		});
		MiscellaneousSettings.Strata strata = miscellaneous.strata;
		this.strataMinLayers = PresetWidgets.createIntSlider(strata.minLayers, 1, 64, RTFTranslationKeys.GUI_SLIDER_STRATA_MIN_LAYERS, (slider, value) -> {
			strata.minLayers = (int) slider.scaleValue(value);
			return value;
		});
		this.strataMaxLayers = PresetWidgets.createIntSlider(strata.maxLayers, 1, 64, RTFTranslationKeys.GUI_SLIDER_STRATA_MAX_LAYERS, (slider, value) -> {
			strata.maxLayers = (int) slider.scaleValue(value);
			return value;
		});
		this.strataMinDepth = PresetWidgets.createFloatSlider(strata.minDepth, 0.01F, 3.0F, RTFTranslationKeys.GUI_SLIDER_STRATA_MIN_DEPTH, (slider, value) -> {
			strata.minDepth = (float) slider.scaleValue(value);
			return value;
		});
		this.strataMaxDepth = PresetWidgets.createFloatSlider(strata.maxDepth, 0.01F, 3.0F, RTFTranslationKeys.GUI_SLIDER_STRATA_MAX_DEPTH, (slider, value) -> {
			strata.maxDepth = (float) slider.scaleValue(value);
			return value;
		});
		this.oreCompatibleStoneOnly = PresetWidgets.createToggle(miscellaneous.oreCompatibleStoneOnly, RTFTranslationKeys.GUI_BUTTON_ORE_COMPATIBLE_STONE_ONLY, (button, value) -> {
			miscellaneous.oreCompatibleStoneOnly = value;
		});
		this.erosionDecorator = PresetWidgets.createToggle(miscellaneous.erosionDecorator, RTFTranslationKeys.GUI_BUTTON_EROSION_DECORATOR, (button, value) -> {
			miscellaneous.erosionDecorator = value;
		});
		this.plainStoneErosion = PresetWidgets.createToggle(miscellaneous.plainStoneErosion, RTFTranslationKeys.GUI_BUTTON_PLAIN_STONE_EROSION, (button, value) -> {
			miscellaneous.plainStoneErosion = value;
		});
		this.naturalSnowDecorator = PresetWidgets.createToggle(miscellaneous.naturalSnowDecorator, RTFTranslationKeys.GUI_BUTTON_NATURAL_SNOW_DECORATOR, (button, value) -> {
			miscellaneous.naturalSnowDecorator = value;
		});
		MiscellaneousSettings.SnowLine snow = miscellaneous.snowLine;
		this.snowLine = PresetWidgets.createToggle(snow.enabled, RTFTranslationKeys.GUI_BUTTON_SNOW_LINE, (button, value) -> {
			snow.enabled = value;
		});
		// up to the top of the tallest world (World Height on the World page goes to 2032)
		this.snowLineHeight = PresetWidgets.createIntSlider(snow.height, -64, 2032, RTFTranslationKeys.GUI_SLIDER_SNOW_LINE_HEIGHT, (slider, value) -> {
			snow.height = (int) slider.scaleValue(value);
			return value;
		});
		this.snowLineVariation = PresetWidgets.createIntSlider(snow.variation, 0, 64, RTFTranslationKeys.GUI_SLIDER_SNOW_LINE_VARIATION, (slider, value) -> {
			snow.variation = (int) slider.scaleValue(value);
			return value;
		});
		this.snowLineWarmRise = PresetWidgets.createIntSlider(snow.warmRise, 0, MiscellaneousSettings.SnowLine.MAX_WARM_RISE, RTFTranslationKeys.GUI_SLIDER_SNOW_LINE_WARM_RISE, (slider, value) -> {
			snow.warmRise = (int) slider.scaleValue(value);
			return value;
		});
		this.snowLineDepth = PresetWidgets.createIntSlider(snow.depth, 1, MiscellaneousSettings.SnowLine.MAX_DEPTH, RTFTranslationKeys.GUI_SLIDER_SNOW_LINE_DEPTH, (slider, value) -> {
			snow.depth = (int) slider.scaleValue(value);
			return value;
		});
		this.snowLinePeakDepth = PresetWidgets.createIntSlider(snow.peakDepth, 1, MiscellaneousSettings.SnowLine.MAX_DEPTH, RTFTranslationKeys.GUI_SLIDER_SNOW_LINE_PEAK_DEPTH, (slider, value) -> {
			snow.peakDepth = (int) slider.scaleValue(value);
			return value;
		});
		this.snowLineDepthRange = PresetWidgets.createIntSlider(snow.depthRange, 1, 256, RTFTranslationKeys.GUI_SLIDER_SNOW_LINE_DEPTH_RANGE, (slider, value) -> {
			snow.depthRange = (int) slider.scaleValue(value);
			return value;
		});
		this.customBiomeFeatures = PresetWidgets.createToggle(miscellaneous.customBiomeFeatures, RTFTranslationKeys.GUI_BUTTON_CUSTOM_BIOME_FEATURES, (button, value) -> {
			miscellaneous.customBiomeFeatures = value;
		});
		this.grassDensity = PresetWidgets.createFloatSlider(miscellaneous.grassDensity, 0.0F, MiscellaneousSettings.MAX_GRASS_DENSITY, RTFTranslationKeys.GUI_SLIDER_GRASS_DENSITY, (slider, value) -> {
			miscellaneous.grassDensity = (float) slider.scaleValue(value);
			return value;
		});
		this.treeDensity = PresetWidgets.createFloatSlider(miscellaneous.treeDensity, 0.0F, MiscellaneousSettings.MAX_TREE_DENSITY, RTFTranslationKeys.GUI_SLIDER_TREE_DENSITY, (slider, value) -> {
			miscellaneous.treeDensity = (float) slider.scaleValue(value);
			return value;
		});
		this.treeVariety = PresetWidgets.createFloatSlider(miscellaneous.treeVariety, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_TREE_VARIETY, (slider, value) -> {
			miscellaneous.treeVariety = (float) slider.scaleValue(value);
			return value;
		});
		this.plantDensity = PresetWidgets.createFloatSlider(miscellaneous.plantDensity, 0.0F, MiscellaneousSettings.MAX_PLANT_DENSITY, RTFTranslationKeys.GUI_SLIDER_PLANT_DENSITY, (slider, value) -> {
			miscellaneous.plantDensity = (float) slider.scaleValue(value);
			return value;
		});
		this.desertPlantDensity = PresetWidgets.createFloatSlider(miscellaneous.desertPlantDensity, 0.0F, MiscellaneousSettings.MAX_DESERT_PLANT_DENSITY, RTFTranslationKeys.GUI_SLIDER_DESERT_PLANT_DENSITY, (slider, value) -> {
			miscellaneous.desertPlantDensity = (float) slider.scaleValue(value);
			return value;
		});
		this.fallenTrees = PresetWidgets.createFloatSlider(miscellaneous.fallenTrees, 0.0F, MiscellaneousSettings.MAX_FALLEN_TREES, RTFTranslationKeys.GUI_SLIDER_FALLEN_TREES, (slider, value) -> {
			miscellaneous.fallenTrees = (float) slider.scaleValue(value);
			return value;
		});
		this.boulders = PresetWidgets.createFloatSlider(miscellaneous.boulders, 0.0F, MiscellaneousSettings.MAX_BOULDERS, RTFTranslationKeys.GUI_SLIDER_BOULDERS, (slider, value) -> {
			miscellaneous.boulders = (float) slider.scaleValue(value);
			return value;
		});
		this.fjords = PresetWidgets.createFloatSlider(miscellaneous.fjords, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_FJORDS, (slider, value) -> {
			miscellaneous.fjords = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.coastalCliffs = PresetWidgets.createFloatSlider(miscellaneous.coastalCliffs, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_COASTAL_CLIFFS, (slider, value) -> {
			miscellaneous.coastalCliffs = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.beachWidth = PresetWidgets.createFloatSlider(miscellaneous.beachWidth, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_BEACH_WIDTH, (slider, value) -> {
			miscellaneous.beachWidth = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.shallowSeas = PresetWidgets.createFloatSlider(miscellaneous.shallowSeas, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_SHALLOW_SEAS, (slider, value) -> {
			miscellaneous.shallowSeas = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.oceanRidges = PresetWidgets.createFloatSlider(miscellaneous.oceanRidges, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_OCEAN_RIDGES, (slider, value) -> {
			miscellaneous.oceanRidges = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.atolls = PresetWidgets.createFloatSlider(miscellaneous.atolls, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ATOLLS, (slider, value) -> {
			miscellaneous.atolls = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.landArches = PresetWidgets.createFloatSlider(miscellaneous.landArches, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_LAND_ARCHES, (slider, value) -> {
			miscellaneous.landArches = (float) slider.scaleValue(value);
			return value;
		});
		this.junglePillars = PresetWidgets.createFloatSlider(miscellaneous.junglePillars, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_JUNGLE_PILLARS, (slider, value) -> {
			miscellaneous.junglePillars = (float) slider.scaleValue(value);
			return value;
		});
		this.rockSpires = PresetWidgets.createFloatSlider(miscellaneous.rockSpires, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ROCK_SPIRES, (slider, value) -> {
			miscellaneous.rockSpires = (float) slider.scaleValue(value);
			return value;
		});
		this.mushroomRocks = PresetWidgets.createFloatSlider(miscellaneous.mushroomRocks, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_MUSHROOM_ROCKS, (slider, value) -> {
			miscellaneous.mushroomRocks = (float) slider.scaleValue(value);
			return value;
		});
		this.tiltedStrata = PresetWidgets.createFloatSlider(miscellaneous.tiltedStrata, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_TILTED_STRATA, (slider, value) -> {
			miscellaneous.tiltedStrata = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.undercutCliffs = PresetWidgets.createFloatSlider(miscellaneous.undercutCliffs, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_UNDERCUT_CLIFFS, (slider, value) -> {
			miscellaneous.undercutCliffs = (float) slider.scaleValue(value);
			return value;
		});
		this.weathering = PresetWidgets.createFloatSlider(miscellaneous.weathering, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_WEATHERING, (slider, value) -> {
			miscellaneous.weathering = (float) slider.scaleValue(value);
			return value;
		});
		this.rockSteps = PresetWidgets.createToggle(miscellaneous.rockSteps, RTFTranslationKeys.GUI_BUTTON_ROCK_STEPS, (button, value) -> {
			miscellaneous.rockSteps = value;
		});
		this.duneWind = PresetWidgets.createFloatSlider(miscellaneous.duneWind, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_DUNE_WIND, (slider, value) -> {
			miscellaneous.duneWind = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.hotSprings = PresetWidgets.createFloatSlider(miscellaneous.hotSprings, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_HOT_SPRINGS, (slider, value) -> {
			miscellaneous.hotSprings = (float) slider.scaleValue(value);
			return value;
		});
		this.canyonWaterfalls = PresetWidgets.createFloatSlider(miscellaneous.canyonWaterfalls, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_CANYON_WATERFALLS, (slider, value) -> {
			miscellaneous.canyonWaterfalls = (float) slider.scaleValue(value);
			return value;
		});
		this.largeLakes = PresetWidgets.createFloatSlider(miscellaneous.largeLakes, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_LARGE_LAKES, (slider, value) -> {
			miscellaneous.largeLakes = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.iceSpires = PresetWidgets.createFloatSlider(miscellaneous.iceSpires, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ICE_SPIRES, (slider, value) -> {
			miscellaneous.iceSpires = (float) slider.scaleValue(value);
			return value;
		});
		this.farIslands = PresetWidgets.createFloatSlider(miscellaneous.farIslands, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_FAR_ISLANDS, (slider, value) -> {
			miscellaneous.farIslands = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.skyIslands = PresetWidgets.createFloatSlider(miscellaneous.skyIslands, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_SKY_ISLANDS, (slider, value) -> {
			miscellaneous.skyIslands = (float) slider.scaleValue(value);
			return value;
		});
		this.calderaLakes = PresetWidgets.createFloatSlider(miscellaneous.calderaLakes, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_CALDERA_LAKES, (slider, value) -> {
			miscellaneous.calderaLakes = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.lavaFlows = PresetWidgets.createFloatSlider(miscellaneous.lavaFlows, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_LAVA_FLOWS, (slider, value) -> {
			miscellaneous.lavaFlows = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.basaltColumns = PresetWidgets.createFloatSlider(miscellaneous.basaltColumns, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_BASALT_COLUMNS, (slider, value) -> {
			miscellaneous.basaltColumns = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.plateauTiers = PresetWidgets.createFloatSlider(miscellaneous.plateauTiers, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_PLATEAU_TIERS, (slider, value) -> {
			miscellaneous.plateauTiers = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.oases = PresetWidgets.createFloatSlider(miscellaneous.oases, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_OASES, (slider, value) -> {
			miscellaneous.oases = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.dunes = PresetWidgets.createFloatSlider(miscellaneous.dunes, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_DUNES, (slider, value) -> {
			miscellaneous.dunes = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.duneHeight = PresetWidgets.createIntSlider(miscellaneous.duneHeight, MiscellaneousSettings.MIN_DUNE_HEIGHT, MiscellaneousSettings.MAX_DUNE_HEIGHT, RTFTranslationKeys.GUI_SLIDER_DUNE_HEIGHT, (slider, value) -> {
			miscellaneous.duneHeight = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.dryRivers = PresetWidgets.createFloatSlider(miscellaneous.dryRivers, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_DRY_RIVERS, (slider, value) -> {
			miscellaneous.dryRivers = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.shingleBeaches = PresetWidgets.createFloatSlider(miscellaneous.shingleBeaches, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_SHINGLE_BEACHES, (slider, value) -> {
			miscellaneous.shingleBeaches = (float) slider.scaleValue(value);
			return value;
		});
		this.blackBeaches = PresetWidgets.createFloatSlider(miscellaneous.blackBeaches, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_BLACK_BEACHES, (slider, value) -> {
			miscellaneous.blackBeaches = (float) slider.scaleValue(value);
			return value;
		});
		this.seaStacks = PresetWidgets.createFloatSlider(miscellaneous.seaStacks, 0.0F, MiscellaneousSettings.MAX_SEA_STACKS, RTFTranslationKeys.GUI_SLIDER_SEA_STACKS, (slider, value) -> {
			miscellaneous.seaStacks = (float) slider.scaleValue(value);
			return value;
		});
		this.seaStackHeight = PresetWidgets.createIntSlider(miscellaneous.seaStackHeight, MiscellaneousSettings.MIN_SEA_STACK_HEIGHT, MiscellaneousSettings.MAX_SEA_STACK_HEIGHT, RTFTranslationKeys.GUI_SLIDER_SEA_STACK_HEIGHT, (slider, value) -> {
			miscellaneous.seaStackHeight = (int) slider.scaleValue(value);
			return value;
		});
		this.iceSheets = PresetWidgets.createFloatSlider(miscellaneous.iceSheets, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ICE_SHEETS, (slider, value) -> {
			miscellaneous.iceSheets = (float) slider.scaleValue(value);
			return value;
		});
		this.iceSheetSize = PresetWidgets.createIntSlider(miscellaneous.iceSheetSize, MiscellaneousSettings.MIN_ICE_SHEET_SIZE, MiscellaneousSettings.MAX_ICE_SHEET_SIZE, RTFTranslationKeys.GUI_SLIDER_ICE_SHEET_SIZE, (slider, value) -> {
			miscellaneous.iceSheetSize = (int) slider.scaleValue(value);
			return value;
		});
		this.vanillaSprings = PresetWidgets.createToggle(miscellaneous.vanillaSprings, RTFTranslationKeys.GUI_BUTTON_VANILLA_SPRINGS, (button, value) -> {
			miscellaneous.vanillaSprings = value;
		});
		this.vanillaLavaLakes = PresetWidgets.createToggle(miscellaneous.vanillaLavaLakes, RTFTranslationKeys.GUI_BUTTON_VANILLA_LAVA_LAKES, (button, value) -> {
			miscellaneous.vanillaLavaLakes = value;
		});
		this.vanillaLavaSprings = PresetWidgets.createToggle(miscellaneous.vanillaLavaSprings, RTFTranslationKeys.GUI_BUTTON_VANILLA_LAVA_SPRINGS, (button, value) -> {
			miscellaneous.vanillaLavaSprings = value;
		});
		this.mountainBiomeUsage = PresetWidgets.createFloatSlider(miscellaneous.mountainBiomeUsage, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_MOUNTAIN_BIOME_USAGE, (slider, value) -> {
			miscellaneous.mountainBiomeUsage = (float) slider.scaleValue(value);
			return value;
		});
		this.volcanoBiomeUsage = PresetWidgets.createFloatSlider(miscellaneous.volcanoBiomeUsage, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_VOLCANO_BIOME_USAGE, (slider, value) -> {
			miscellaneous.volcanoBiomeUsage = (float) slider.scaleValue(value);
			return value;
		});
		
		this.left.addWidget(this.smoothLayerDecorator);
		this.left.addWidget(this.strataRegionSize);
		this.left.addWidget(this.strataDecorator);
		this.left.addWidget(this.strataMinLayers);
		this.left.addWidget(this.strataMaxLayers);
		this.left.addWidget(this.strataMinDepth);
		this.left.addWidget(this.strataMaxDepth);
		this.left.addWidget(this.oreCompatibleStoneOnly);
		this.left.addWidget(this.erosionDecorator);
		this.left.addWidget(this.plainStoneErosion);
		this.left.addWidget(this.naturalSnowDecorator);
		this.left.addWidget(this.snowLine);
		this.left.addWidget(this.snowLineHeight);
		this.left.addWidget(this.snowLineVariation);
		this.left.addWidget(this.snowLineWarmRise);
		this.left.addWidget(this.snowLineDepth);
		this.left.addWidget(this.snowLinePeakDepth);
		this.left.addWidget(this.snowLineDepthRange);
		this.left.addWidget(this.customBiomeFeatures);
		this.left.addWidget(this.grassDensity);
		this.left.addWidget(this.treeDensity);
		this.left.addWidget(this.treeVariety);
		this.left.addWidget(this.plantDensity);
		this.left.addWidget(this.desertPlantDensity);
		this.left.addWidget(this.dunes);
		this.left.addWidget(this.duneHeight);
		this.left.addWidget(this.duneWind);
		this.left.addWidget(this.dryRivers);
		this.left.addWidget(this.oases);
		this.left.addWidget(this.plateauTiers);
		this.left.addWidget(this.landArches);
		this.left.addWidget(this.mushroomRocks);
		this.left.addWidget(this.junglePillars);
		this.left.addWidget(this.rockSpires);
		this.left.addWidget(this.iceSpires);
		this.left.addWidget(this.tiltedStrata);
		this.left.addWidget(this.weathering);
		this.left.addWidget(this.rockSteps);
		this.left.addWidget(this.fallenTrees);
		this.left.addWidget(this.boulders);
		this.left.addWidget(this.fjords);
		this.left.addWidget(this.coastalCliffs);
		this.left.addWidget(this.undercutCliffs);
		this.left.addWidget(this.beachWidth);
		this.left.addWidget(this.shingleBeaches);
		this.left.addWidget(this.blackBeaches);
		this.left.addWidget(this.seaStacks);
		this.left.addWidget(this.seaStackHeight);
		this.left.addWidget(this.iceSheets);
		this.left.addWidget(this.iceSheetSize);
		this.left.addWidget(this.shallowSeas);
		this.left.addWidget(this.oceanRidges);
		this.left.addWidget(this.atolls);
		this.left.addWidget(this.farIslands);
		this.left.addWidget(this.skyIslands);
		this.left.addWidget(this.vanillaSprings);
		this.left.addWidget(this.canyonWaterfalls);
		this.left.addWidget(this.largeLakes);
		this.left.addWidget(this.vanillaLavaLakes);
		this.left.addWidget(this.vanillaLavaSprings);
		this.left.addWidget(this.mountainBiomeUsage);
		this.left.addWidget(this.volcanoBiomeUsage);
		this.left.addWidget(this.calderaLakes);
		this.left.addWidget(this.lavaFlows);
		this.left.addWidget(this.basaltColumns);
		this.left.addWidget(this.hotSprings);
	}
	
	@Override
	public Optional<Page> previous() {
		return Optional.of(new StructureSettingsPage(this.screen, this.preset));
	}

	@Override
	public Optional<Page> next() {
		return Optional.empty();
	}

}
