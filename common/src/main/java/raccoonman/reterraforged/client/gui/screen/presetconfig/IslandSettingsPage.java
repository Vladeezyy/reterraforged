package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.Optional;

import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;
import raccoonman.reterraforged.client.data.RTFTranslationKeys;
import raccoonman.reterraforged.client.gui.screen.page.LinkedPageScreen.Page;
import raccoonman.reterraforged.client.gui.screen.presetconfig.PresetListPage.PresetEntry;
import raccoonman.reterraforged.client.gui.widget.Slider;
import raccoonman.reterraforged.client.gui.widget.ValueButton;
import raccoonman.reterraforged.data.worldgen.preset.settings.IslandSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;

public class IslandSettingsPage extends PresetEditorPage {
	private CycleButton<Boolean> enableArchipelago;
	private Slider islandDensity;
	private Slider islandSize;
	private Slider islandHeight;
	private Slider islandBaseScale;
	private Slider islandVerticalScale;
	private Slider islandHorizontalScale;
	private Slider mountainChance;
	private Slider volcanoChance;
	private Slider offshoreDepth;
	private Slider beachWidth;
	private Slider beachCoverage;
	private ValueButton<Integer> seedOffset;
	private Slider coastNoiseOctaves;
	private Slider coastNoiseGain;
	private Slider coastNoiseLacunarity;
	private Slider continentDistance;
	private CycleButton<Boolean> continentMountains;
	private Slider mushroomIslands;

	public IslandSettingsPage(PresetConfigScreen screen, PresetEntry preset) {
		super(screen, preset);
	}

	// the archipelago is all these sliders shape: without it they do nothing
	private void updateIslandSliders(boolean archipelago) {
		PresetWidgets.setUsable(this.islandDensity, RTFTranslationKeys.GUI_SLIDER_ISLAND_DENSITY, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.islandSize, RTFTranslationKeys.GUI_SLIDER_ISLAND_SIZE, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.islandHeight, RTFTranslationKeys.GUI_SLIDER_ISLAND_HEIGHT, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.islandBaseScale, RTFTranslationKeys.GUI_SLIDER_ISLAND_BASE_SCALE, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.islandVerticalScale, RTFTranslationKeys.GUI_SLIDER_ISLAND_VERTICAL_SCALE, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.islandHorizontalScale, RTFTranslationKeys.GUI_SLIDER_ISLAND_HORIZONTAL_SCALE, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.mountainChance, RTFTranslationKeys.GUI_SLIDER_ISLAND_MOUNTAIN_CHANCE, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.volcanoChance, RTFTranslationKeys.GUI_SLIDER_ISLAND_VOLCANO_CHANCE, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.offshoreDepth, RTFTranslationKeys.GUI_SLIDER_ISLAND_OFFSHORE_DEPTH, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.beachWidth, RTFTranslationKeys.GUI_SLIDER_ISLAND_BEACH_WIDTH, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.beachCoverage, RTFTranslationKeys.GUI_SLIDER_ISLAND_BEACH_COVERAGE, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.seedOffset, RTFTranslationKeys.GUI_BUTTON_ISLAND_SEED_OFFSET, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.coastNoiseOctaves, RTFTranslationKeys.GUI_SLIDER_ISLAND_COAST_NOISE_OCTAVES, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.coastNoiseGain, RTFTranslationKeys.GUI_SLIDER_ISLAND_COAST_NOISE_GAIN, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.coastNoiseLacunarity, RTFTranslationKeys.GUI_SLIDER_ISLAND_COAST_NOISE_LACUNARITY, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.continentDistance, RTFTranslationKeys.GUI_SLIDER_ISLAND_CONTINENT_DISTANCE, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.continentMountains, RTFTranslationKeys.GUI_BUTTON_ISLAND_CONTINENT_MOUNTAINS, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
		PresetWidgets.setUsable(this.mushroomIslands, RTFTranslationKeys.GUI_SLIDER_MUSHROOM_ISLANDS, archipelago, RTFTranslationKeys.GUI_TOOLTIP_NEEDS_ARCHIPELAGO);
	}

	@Override
	public Component title() {
		return Component.translatable(RTFTranslationKeys.GUI_ISLAND_SETTINGS_TITLE);
	}
	
	@Override
	public void init() {
		super.init();

		Preset preset = this.preset.getPreset();
		IslandSettings island = preset.island();
		
		this.enableArchipelago = PresetWidgets.createToggle(island.enableArchipelago, RTFTranslationKeys.GUI_BUTTON_ENABLE_ARCHIPELAGO, (button, value) -> {
			island.enableArchipelago = value;
			this.updateIslandSliders(value);
			this.regenerate();
		});
		this.islandDensity = PresetWidgets.createFloatSlider(island.islandDensity, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_DENSITY, (slider, value) -> {
			island.islandDensity = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.islandSize = PresetWidgets.createFloatSlider(island.islandSize, 50.0F, 500.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_SIZE, (slider, value) -> {
			island.islandSize = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.islandHeight = PresetWidgets.createFloatSlider(island.islandHeight, 0.1F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_HEIGHT, (slider, value) -> {
			island.islandHeight = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.islandBaseScale = PresetWidgets.createFloatSlider(island.islandBaseScale, 0.1F, 2.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_BASE_SCALE, (slider, value) -> {
			island.islandBaseScale = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.islandVerticalScale = PresetWidgets.createFloatSlider(island.islandVerticalScale, 0.1F, 3.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_VERTICAL_SCALE, (slider, value) -> {
			island.islandVerticalScale = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.islandHorizontalScale = PresetWidgets.createFloatSlider(island.islandHorizontalScale, 0.1F, 3.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_HORIZONTAL_SCALE, (slider, value) -> {
			island.islandHorizontalScale = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.mountainChance = PresetWidgets.createFloatSlider(island.mountainChance, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_MOUNTAIN_CHANCE, (slider, value) -> {
			island.mountainChance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.volcanoChance = PresetWidgets.createFloatSlider(island.volcanoChance, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_VOLCANO_CHANCE, (slider, value) -> {
			island.volcanoChance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.offshoreDepth = PresetWidgets.createFloatSlider(island.offshoreDepth, 0.1F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_OFFSHORE_DEPTH, (slider, value) -> {
			island.offshoreDepth = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.beachWidth = PresetWidgets.createFloatSlider(island.beachWidth, 0.05F, 0.5F, RTFTranslationKeys.GUI_SLIDER_ISLAND_BEACH_WIDTH, (slider, value) -> {
			island.beachWidth = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.beachCoverage = PresetWidgets.createFloatSlider(island.beachCoverage, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_BEACH_COVERAGE, (slider, value) -> {
			island.beachCoverage = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.seedOffset = PresetWidgets.createRandomButton(RTFTranslationKeys.GUI_BUTTON_ISLAND_SEED_OFFSET, island.seedOffset, (value) -> {
			island.seedOffset = value;
			this.regenerate();
		});
		this.coastNoiseOctaves = PresetWidgets.createIntSlider(island.coastNoise.octaves, 1, 8, RTFTranslationKeys.GUI_SLIDER_ISLAND_COAST_NOISE_OCTAVES, (slider, value) -> {
			island.coastNoise.octaves = (int) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.coastNoiseGain = PresetWidgets.createFloatSlider(island.coastNoise.gain, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_COAST_NOISE_GAIN, (slider, value) -> {
			island.coastNoise.gain = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.coastNoiseLacunarity = PresetWidgets.createFloatSlider(island.coastNoise.lacunarity, 1.0F, 4.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_COAST_NOISE_LACUNARITY, (slider, value) -> {
			island.coastNoise.lacunarity = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.continentDistance = PresetWidgets.createFloatSlider(island.continentDistance, 0.0F, 1.0F, RTFTranslationKeys.GUI_SLIDER_ISLAND_CONTINENT_DISTANCE, (slider, value) -> {
			island.continentDistance = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});
		this.continentMountains = PresetWidgets.createToggle(island.continentMountains, RTFTranslationKeys.GUI_BUTTON_ISLAND_CONTINENT_MOUNTAINS, (button, value) -> {
			island.continentMountains = value;
			this.regenerate();
		});

		this.mushroomIslands = PresetWidgets.createFloatSlider(island.mushroomIslands, 0.0F, IslandSettings.MAX_MUSHROOM_ISLANDS, RTFTranslationKeys.GUI_SLIDER_MUSHROOM_ISLANDS, (slider, value) -> {
			island.mushroomIslands = (float) slider.scaleValue(value);
			this.regenerate();
			return value;
		});

		this.updateIslandSliders(island.enableArchipelago);
		this.left.addWidget(PresetWidgets.createLabel(RTFTranslationKeys.GUI_LABEL_ISLAND));
		this.left.addWidget(this.enableArchipelago);
		this.left.addWidget(this.seedOffset);
		this.left.addWidget(this.islandDensity);
		this.left.addWidget(this.continentDistance);
		this.left.addWidget(this.islandSize);
		this.left.addWidget(this.coastNoiseOctaves);
		this.left.addWidget(this.coastNoiseGain);
		this.left.addWidget(this.coastNoiseLacunarity);
		this.left.addWidget(this.islandHeight);
		this.left.addWidget(this.islandBaseScale);
		this.left.addWidget(this.islandVerticalScale);
		this.left.addWidget(this.islandHorizontalScale);
		this.left.addWidget(this.mountainChance);
		this.left.addWidget(this.continentMountains);
		this.left.addWidget(this.volcanoChance);
		this.left.addWidget(this.mushroomIslands);
		this.left.addWidget(this.offshoreDepth);
		this.left.addWidget(this.beachWidth);
		this.left.addWidget(this.beachCoverage);
	}

	@Override
	public Optional<Page> previous() {
		return Optional.of(new FakeWaterBiomeSettingsPage(this.screen, this.preset));
	}

	@Override
	public Optional<Page> next() {
		return Optional.of(new RiverSettingsPage(this.screen, this.preset));
	}
}
