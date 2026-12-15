package raccoonman.reterraforged.client.gui.screen.presetconfig;

import raccoonman.reterraforged.client.gui.screen.page.LinkedPageScreen.Page;

/** What the client test (RTFClientTest) does on the preset screen that the pages keep to their package */
public final class PresetTestHooks {

	private PresetTestHooks() {
	}

	// the Climate page of the preset being edited, its preview in the Biomes mode (the biome sliders and what they do)
	public static boolean showClimateBiomes(PresetConfigScreen screen) {
		Page current = screen.getCurrentPage();
		if (!(current instanceof PresetEditorPage editor)) {
			return false;
		}
		ClimateSettingsPage page = new ClimateSettingsPage(screen, editor.preset);
		page.initialRenderMode = RenderMode.BIOMES;
		screen.setPage(page);
		return true;
	}
}
