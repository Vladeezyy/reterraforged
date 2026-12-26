package raccoonman.reterraforged.client.gui.screen.presetconfig;

import net.minecraft.client.gui.components.CycleButton;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import raccoonman.reterraforged.client.data.RTFTranslationKeys;
import raccoonman.reterraforged.client.gui.screen.page.LinkedPageScreen.Page;
import raccoonman.reterraforged.client.gui.screen.presetconfig.PresetListPage.PresetEntry;
import raccoonman.reterraforged.client.gui.widget.Slider;
import raccoonman.reterraforged.client.gui.widget.ValueButton;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.RiverSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.RiverSettings.Lake;
import raccoonman.reterraforged.data.worldgen.preset.settings.RiverSettings.River;
import raccoonman.reterraforged.data.worldgen.preset.settings.RiverSettings.Wetland;

class RiverSettingsPage extends PresetEditorPage {
	private ValueButton<Integer> seedOffset;
	private Slider riverCount;
	private Slider valleyWidth;
	private Slider valleySlope;
	private CycleButton<Boolean> valleyFollowsMeanders;
	private Slider gorgeChance;
	
	private Slider mainRiverBedDepth;
	private Slider mainRiverMinBankHeight;
	private Slider mainRiverMaxBankHeight;
	private Slider mainRiverBedWidth;
	private Slider mainRiverBankWidth;
	private Slider mainRiverFade;
	private Slider branchAmount;
	private Slider sizeVariance;
	private Slider connectedRivers;
	private Slider aroundMountains;
	private Slider curves;
	private Slider canyons;
	private Slider deltaChance;
	private Slider deltaSize;
	private Slider deltaArms;

	private Slider branchRiverBedDepth;
	private Slider branchRiverMinBankHeight;
	private Slider branchRiverMaxBankHeight;
	private Slider branchRiverBedWidth;
	private Slider branchRiverBankWidth;
	private Slider branchRiverFade;
	private CycleButton<Boolean> branchSizeFromMain;
	
	private Slider lakeChance;
	private Slider lakeSeparateChance;
	private Slider lakeMinStartDistance;
	private Slider lakeMaxStartDistance;
	private Slider lakeDepth;
	private Slider lakeSizeMin;
	private Slider lakeSizeMax;
	private Slider lakeMinBankHeight;
	private Slider lakeMaxBankHeight;
	
	private Slider wetlandChance;
	private Slider wetlandSizeMin;
	private Slider wetlandSizeMax;
	
	public RiverSettingsPage(PresetConfigScreen screen, PresetEntry preset) {
		super(screen, preset);
	}
	
	@Override
	public Component title() {
		return Component.translatable(RTFTranslationKeys.GUI_RIVER_SETTINGS_TITLE);
	}
	
	@Override
	public void init() {
		super.init();
		
		Preset preset = this.preset.getPreset();
		RiverSettings river = preset.rivers();
		
		this.seedOffset = PresetWidgets.createRandomButton(RTFTranslationKeys.GUI_BUTTON_RIVER_SEED_OFFSET, river.seedOffset, (value) -> {
			river.seedOffset = value;
			this.regenerate();
		});
		this.riverCount = PresetWidgets.createIntSlider(river.riverCount, 0, 30, RTFTranslationKeys.GUI_SLIDER_RIVER_COUNT, (slider, value) -> {
			river.riverCount = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		
		// the valleys of all rivers and lakes; the defaults (x1, 90 degrees, off) are ReTerraForged 0.0.6's valleys
		this.valleyWidth = PresetWidgets.createFloatSlider(river.valleyWidth, 0.5F, 3.0F, RTFTranslationKeys.GUI_SLIDER_VALLEY_WIDTH, (slider, value) -> {
			river.valleyWidth = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.valleySlope = PresetWidgets.createIntSlider(river.valleySlope, 10, RiverSettings.NO_SLOPE_LIMIT, RTFTranslationKeys.GUI_SLIDER_VALLEY_SLOPE, (slider, value) -> {
			river.valleySlope = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.valleyFollowsMeanders = PresetWidgets.createToggle(river.valleyFollowsMeanders, RTFTranslationKeys.GUI_BUTTON_VALLEY_FOLLOWS_MEANDERS, (button, value) -> {
			river.valleyFollowsMeanders = value;
			this.regenerate();
		});
		
		this.gorgeChance = PresetWidgets.createFloatSlider(river.gorgeChance, 0.0F, 0.95F, RTFTranslationKeys.GUI_SLIDER_GORGE_CHANCE, (slider, value) -> {
			river.gorgeChance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		
		River mainRivers = river.mainRivers;
		this.mainRiverBedDepth = PresetWidgets.createIntSlider(mainRivers.bedDepth, 1, RiverSettings.MAX_BED_DEPTH, RTFTranslationKeys.GUI_SLIDER_RIVER_BED_DEPTH, (slider, value) -> {
			mainRivers.bedDepth = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.mainRiverMinBankHeight = PresetWidgets.createIntSlider(mainRivers.minBankHeight, 0, 10, RTFTranslationKeys.GUI_SLIDER_RIVER_MIN_BANK_HEIGHT, (slider, value) -> {
			mainRivers.minBankHeight = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.mainRiverMaxBankHeight = PresetWidgets.createIntSlider(mainRivers.maxBankHeight, 1, 10, RTFTranslationKeys.GUI_SLIDER_RIVER_MAX_BANK_HEIGHT, (slider, value) -> {
			mainRivers.maxBankHeight = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.mainRiverBedWidth = PresetWidgets.createIntSlider(mainRivers.bedWidth, 1, RiverSettings.MAX_BED_WIDTH, RTFTranslationKeys.GUI_SLIDER_RIVER_BED_WIDTH, (slider, value) -> {
			mainRivers.bedWidth = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.mainRiverBankWidth = PresetWidgets.createIntSlider(mainRivers.bankWidth, 1, RiverSettings.MAX_BANK_WIDTH, RTFTranslationKeys.GUI_SLIDER_RIVER_BANK_WIDTH, (slider, value) -> {
			mainRivers.bankWidth = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.mainRiverFade = PresetWidgets.createFloatSlider(mainRivers.fade, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_RIVER_FADE, (slider, value) -> {
			mainRivers.fade = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		
		// #55: how many branch rivers, how much the main rivers differ in width, pairs joined across the continent
		this.branchAmount = PresetWidgets.createFloatSlider(river.branchAmount, 0.0F, RiverSettings.MAX_BRANCH_AMOUNT, RTFTranslationKeys.GUI_SLIDER_BRANCH_AMOUNT, (slider, value) -> {
			river.branchAmount = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.sizeVariance = PresetWidgets.createFloatSlider(river.sizeVariance, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_RIVER_SIZE_VARIANCE, (slider, value) -> {
			river.sizeVariance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.connectedRivers = PresetWidgets.createIntSlider(river.connectedRivers, 0, RiverSettings.MAX_CONNECTED_RIVERS, RTFTranslationKeys.GUI_SLIDER_CONNECTED_RIVERS, (slider, value) -> {
			river.connectedRivers = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		
		// #73: the way the rivers take
		RiverSettings.Course course = river.course;
		this.aroundMountains = PresetWidgets.createFloatSlider(course.aroundMountains, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_RIVERS_AROUND_MOUNTAINS, (slider, value) -> {
			course.aroundMountains = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.curves = PresetWidgets.createFloatSlider(course.curves, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_RIVER_CURVES, (slider, value) -> {
			course.curves = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.canyons = PresetWidgets.createFloatSlider(course.canyons, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_PLATEAU_CANYONS, (slider, value) -> {
			course.canyons = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});

		RiverSettings.Delta delta = river.deltas;
		this.deltaChance = PresetWidgets.createFloatSlider(delta.chance, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_DELTA_CHANCE, (slider, value) -> {
			delta.chance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.deltaSize = PresetWidgets.createIntSlider(delta.size, RiverSettings.Delta.MIN_SIZE, RiverSettings.Delta.MAX_SIZE, RTFTranslationKeys.GUI_SLIDER_DELTA_SIZE, (slider, value) -> {
			delta.size = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.deltaArms = PresetWidgets.createIntSlider(delta.arms, RiverSettings.Delta.MIN_ARMS, RiverSettings.Delta.MAX_ARMS, RTFTranslationKeys.GUI_SLIDER_DELTA_ARMS, (slider, value) -> {
			delta.arms = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		
		River branchRivers = river.branchRivers;
		this.branchRiverBedDepth = PresetWidgets.createIntSlider(branchRivers.bedDepth, 1, RiverSettings.MAX_BED_DEPTH, RTFTranslationKeys.GUI_SLIDER_RIVER_BED_DEPTH, (slider, value) -> {
			branchRivers.bedDepth = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.branchRiverMinBankHeight = PresetWidgets.createIntSlider(branchRivers.minBankHeight, 0, 10, RTFTranslationKeys.GUI_SLIDER_RIVER_MIN_BANK_HEIGHT, (slider, value) -> {
			branchRivers.minBankHeight = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.branchRiverMaxBankHeight = PresetWidgets.createIntSlider(branchRivers.maxBankHeight, 1, 10, RTFTranslationKeys.GUI_SLIDER_RIVER_MAX_BANK_HEIGHT, (slider, value) -> {
			branchRivers.maxBankHeight = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.branchRiverBedWidth = PresetWidgets.createIntSlider(branchRivers.bedWidth, 1, RiverSettings.MAX_BED_WIDTH, RTFTranslationKeys.GUI_SLIDER_RIVER_BED_WIDTH, (slider, value) -> {
			branchRivers.bedWidth = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.branchRiverBankWidth = PresetWidgets.createIntSlider(branchRivers.bankWidth, 1, RiverSettings.MAX_BANK_WIDTH, RTFTranslationKeys.GUI_SLIDER_RIVER_BANK_WIDTH, (slider, value) -> {
			branchRivers.bankWidth = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		// on: the branch rivers take the size of the main river (as in TerraForged), their size sliders do nothing
		this.branchSizeFromMain = PresetWidgets.createToggle(river.branchSizeFromMain, RTFTranslationKeys.GUI_BUTTON_BRANCH_SIZE_FROM_MAIN, (button, value) -> {
			river.branchSizeFromMain = value;
			this.updateBranchSliders(value);
			this.regenerate();
		});
		this.branchRiverFade = PresetWidgets.createFloatSlider(branchRivers.fade, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_RIVER_FADE, (slider, value) -> {
			branchRivers.fade = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		
		Lake lake = river.lakes;
		this.lakeChance = PresetWidgets.createFloatSlider(lake.chance, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_LAKE_CHANCE, (slider, value) -> {
			lake.chance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.lakeSeparateChance = PresetWidgets.createFloatSlider(lake.separateChance, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_LAKE_SEPARATE_CHANCE, (slider, value) -> {
			lake.separateChance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.lakeMinStartDistance = PresetWidgets.createFloatSlider(lake.minStartDistance, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_LAKE_MIN_START_DISTANCE, (slider, value) -> {
			lake.minStartDistance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.lakeMaxStartDistance = PresetWidgets.createFloatSlider(lake.maxStartDistance, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_LAKE_MAX_START_DISTANCE, (slider, value) -> {
			lake.maxStartDistance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.lakeDepth = PresetWidgets.createIntSlider(lake.depth, 1, 20, RTFTranslationKeys.GUI_SLIDER_LAKE_DEPTH, (slider, value) -> {
			lake.depth = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.lakeSizeMin = PresetWidgets.createIntSlider(lake.sizeMin, 1, 100, RTFTranslationKeys.GUI_SLIDER_LAKE_SIZE_MIN, (slider, value) -> {
			lake.sizeMin = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.lakeSizeMax = PresetWidgets.createIntSlider(lake.sizeMax, 1, 500, RTFTranslationKeys.GUI_SLIDER_LAKE_SIZE_MAX, (slider, value) -> {
			lake.sizeMax = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.lakeMinBankHeight = PresetWidgets.createIntSlider(lake.minBankHeight, 1, 10, RTFTranslationKeys.GUI_SLIDER_LAKE_MIN_BANK_HEIGHT, (slider, value) -> {
			lake.minBankHeight = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.lakeMaxBankHeight = PresetWidgets.createIntSlider(lake.maxBankHeight, 1, 10, RTFTranslationKeys.GUI_SLIDER_LAKE_MAX_BANK_HEIGHT, (slider, value) -> {
			lake.maxBankHeight = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		
		Wetland wetland = river.wetlands;
		this.wetlandChance = PresetWidgets.createFloatSlider(wetland.chance, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_WETLAND_CHANCE, (slider, value) -> {
			wetland.chance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.wetlandSizeMin = PresetWidgets.createIntSlider(wetland.sizeMin, 50, RiverSettings.MAX_WETLAND_SIZE, RTFTranslationKeys.GUI_SLIDER_WETLAND_SIZE_MIN, (slider, value) -> {
			wetland.sizeMin = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.wetlandSizeMax = PresetWidgets.createIntSlider(wetland.sizeMax, 50, RiverSettings.MAX_WETLAND_SIZE, RTFTranslationKeys.GUI_SLIDER_WETLAND_SIZE_MAX, (slider, value) -> {
			wetland.sizeMax = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		
		this.left.addWidget(this.seedOffset);
		this.left.addWidget(this.riverCount);
		this.left.addWidget(PresetWidgets.createLabel(RTFTranslationKeys.GUI_LABEL_VALLEYS));
		this.left.addWidget(this.valleyWidth);
		this.left.addWidget(this.valleySlope);
		this.left.addWidget(this.valleyFollowsMeanders);
		this.left.addWidget(this.gorgeChance);
		this.left.addWidget(PresetWidgets.createLabel(RTFTranslationKeys.GUI_LABEL_MAIN_RIVERS));
		this.left.addWidget(this.mainRiverBedDepth);
		this.left.addWidget(this.mainRiverMinBankHeight);
		this.left.addWidget(this.mainRiverMaxBankHeight);
		this.left.addWidget(this.mainRiverBedWidth);
		this.left.addWidget(this.mainRiverBankWidth);
		this.left.addWidget(this.mainRiverFade);
		this.left.addWidget(this.branchAmount);
		this.left.addWidget(this.sizeVariance);
		this.left.addWidget(this.connectedRivers);
		this.left.addWidget(this.aroundMountains);
		this.left.addWidget(this.curves);
		this.left.addWidget(this.canyons);
		this.left.addWidget(this.deltaChance);
		this.left.addWidget(this.deltaSize);
		this.left.addWidget(this.deltaArms);
		
		this.left.addWidget(PresetWidgets.createLabel(RTFTranslationKeys.GUI_LABEL_BRANCH_RIVERS));
		this.left.addWidget(this.branchSizeFromMain);
		this.updateBranchSliders(river.branchSizeFromMain);
		this.left.addWidget(this.branchRiverBedDepth);
		this.left.addWidget(this.branchRiverMinBankHeight);
		this.left.addWidget(this.branchRiverMaxBankHeight);
		this.left.addWidget(this.branchRiverBedWidth);
		this.left.addWidget(this.branchRiverBankWidth);
		this.left.addWidget(this.branchRiverFade);
		
		this.left.addWidget(PresetWidgets.createLabel(RTFTranslationKeys.GUI_LABEL_LAKES));
		this.left.addWidget(this.lakeChance);
		this.left.addWidget(this.lakeSeparateChance);
		this.left.addWidget(this.lakeMinStartDistance);
		this.left.addWidget(this.lakeMaxStartDistance);
		this.left.addWidget(this.lakeDepth);
		this.left.addWidget(this.lakeSizeMin);
		this.left.addWidget(this.lakeSizeMax);
		this.left.addWidget(this.lakeMinBankHeight);
		this.left.addWidget(this.lakeMaxBankHeight);
		
		this.left.addWidget(PresetWidgets.createLabel(RTFTranslationKeys.GUI_LABEL_WETLANDS));
		this.left.addWidget(this.wetlandChance);
		this.left.addWidget(this.wetlandSizeMin);
		this.left.addWidget(this.wetlandSizeMax);
	}

	@Override
	public Optional<Page> previous() {
		// the page before is the islands page (">>" goes terrain, fake water biomes, islands, rivers); "<<" skipped two
		return Optional.of(new IslandSettingsPage(this.screen, this.preset));
	}

	@Override
	public Optional<Page> next() {
		return Optional.of(new FilterSettingsPage(this.screen, this.preset));
	}


	private void updateBranchSliders(boolean sizeFromMain) {
		PresetWidgets.setUsable(this.branchRiverBedDepth, RTFTranslationKeys.GUI_SLIDER_RIVER_BED_DEPTH, !sizeFromMain, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_BRANCH_SIZE_OFF);
		PresetWidgets.setUsable(this.branchRiverMinBankHeight, RTFTranslationKeys.GUI_SLIDER_RIVER_MIN_BANK_HEIGHT, !sizeFromMain, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_BRANCH_SIZE_OFF);
		PresetWidgets.setUsable(this.branchRiverMaxBankHeight, RTFTranslationKeys.GUI_SLIDER_RIVER_MAX_BANK_HEIGHT, !sizeFromMain, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_BRANCH_SIZE_OFF);
		PresetWidgets.setUsable(this.branchRiverBedWidth, RTFTranslationKeys.GUI_SLIDER_RIVER_BED_WIDTH, !sizeFromMain, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_BRANCH_SIZE_OFF);
		PresetWidgets.setUsable(this.branchRiverBankWidth, RTFTranslationKeys.GUI_SLIDER_RIVER_BANK_WIDTH, !sizeFromMain, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_BRANCH_SIZE_OFF);
	}
}
