package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.List;
import java.util.function.Supplier;

import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.client.data.RTFTranslationKeys;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.Presets;

/**
 * The presets that come with the mod, in the order of the list. The id is the preset's own, whatever language its name
 * is shown in: the screen keeps its edits under it (a player's file of the same shown name is another preset).
 */
public final class BuiltinPresets {
	// first the ones to pick without a look at the settings, then one for each taste
	public static final List<Builtin> ALL = List.of(
		builtin("default", RTFTranslationKeys.GUI_DEFAULT_PRESET_NAME, Presets::makeDefault),
		builtin("easyStart", RTFTranslationKeys.GUI_EASY_START_PRESET_NAME, Presets::makeEasyStart),
		builtin("scenic", RTFTranslationKeys.GUI_SCENIC_PRESET_NAME, Presets::makeScenic),
		builtin("realistic", RTFTranslationKeys.GUI_REALISTIC_PRESET_NAME, Presets::makeRealistic),
		builtin("vanillaFriendly", RTFTranslationKeys.GUI_VANILLA_FRIENDLY_PRESET_NAME, Presets::makeVanillaFriendly),
		builtin("highFantasy", RTFTranslationKeys.GUI_HIGH_FANTASY_PRESET_NAME, Presets::makeHighFantasy),
		builtin("toweringPeaks", RTFTranslationKeys.GUI_TOWERING_PEAKS_PRESET_NAME, Presets::makeToweringPeaks),
		builtin("ruggedHighlands", RTFTranslationKeys.GUI_RUGGED_HIGHLANDS_PRESET_NAME, Presets::makeRuggedHighlands),
		builtin("rollingPlains", RTFTranslationKeys.GUI_ROLLING_PLAINS_PRESET_NAME, Presets::makeRollingPlains),
		builtin("riverValleys", RTFTranslationKeys.GUI_RIVER_VALLEYS_PRESET_NAME, Presets::makeRiverValleys),
		builtin("wetlands", RTFTranslationKeys.GUI_WETLANDS_PRESET_NAME, Presets::makeWetlands),
		builtin("lushWilds", RTFTranslationKeys.GUI_LUSH_WILDS_PRESET_NAME, Presets::makeLushWilds),
		builtin("archipelago", RTFTranslationKeys.GUI_ARCHIPELAGO_PRESET_NAME, Presets::makeArchipelago),
		builtin("endlessContinent", RTFTranslationKeys.GUI_ENDLESS_CONTINENT_PRESET_NAME, Presets::makeEndlessContinent),
		builtin("frozenNorth", RTFTranslationKeys.GUI_FROZEN_NORTH_PRESET_NAME, Presets::makeFrozenNorth),
		builtin("desertCanyons", RTFTranslationKeys.GUI_DESERT_CANYONS_PRESET_NAME, Presets::makeDesertCanyons),
		builtin("vastLands", RTFTranslationKeys.GUI_VAST_LANDS_PRESET_NAME, Presets::makeVastLands),
		builtin("floatingIslands", RTFTranslationKeys.GUI_FLOATING_ISLANDS_PRESET_NAME, Presets::makeFloatingIslands),
		builtin("lite", RTFTranslationKeys.GUI_LITE_PRESET_NAME, Presets::makeLite)
	);

	private BuiltinPresets() {
	}

	/** nameKey and descriptionKey are translation keys */
	public record Builtin(String id, String nameKey, String descriptionKey, Supplier<Preset> factory) {
	}

	// reterraforged.gui.preset.<id>.description, next to the name's reterraforged.gui.preset.<id>.name
	public static String descriptionKey(String id) {
		return RTFCommon.MOD_ID + ".gui.preset." + id + ".description";
	}

	private static Builtin builtin(String id, String nameKey, Supplier<Preset> factory) {
		return new Builtin(id, nameKey, descriptionKey(id), factory);
	}
}
