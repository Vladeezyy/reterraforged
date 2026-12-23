package raccoonman.reterraforged.client.gui.screen.presetconfig;

import raccoonman.reterraforged.client.gui.screen.page.LinkedPageScreen.Page;

/** What the client test (RTFClientTest) does on the preset screen that the pages keep to their package */
public final class PresetTestHooks {

	private PresetTestHooks() {
	}

	// the Climate page of the preset being edited, its preview in the Biomes mode (the biome sliders and what they do)
	public static boolean showClimateBiomes(PresetConfigScreen screen) {
		return showClimate(screen, RenderMode.BIOMES);
	}

	// the same page with the preview's Slope or Rivers mode (#58)
	public static boolean showClimate(PresetConfigScreen screen, boolean slope) {
		return showClimate(screen, slope ? RenderMode.SLOPE : RenderMode.RIVERS);
	}

	private static boolean showClimate(PresetConfigScreen screen, RenderMode mode) {
		Page current = screen.getCurrentPage();
		if (!(current instanceof PresetEditorPage editor)) {
			return false;
		}
		ClimateSettingsPage page = new ClimateSettingsPage(screen, editor.preset);
		page.initialRenderMode = mode;
		screen.setPage(page);
		return true;
	}
}
