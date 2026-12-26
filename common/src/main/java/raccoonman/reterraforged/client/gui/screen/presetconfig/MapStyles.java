package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.List;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.platform.ModLoaderUtil;

/**
 * The looks of the preset screen's maps: the preset list, the settings pages' preview and the seed finder share one. Until
 * the player picks another, it is the look of the map mod they play with, JourneyMap's without one.
 */
public final class MapStyles {
	public static final List<RenderMode> ALL = List.of(RenderMode.JOURNEYMAP, RenderMode.XAERO, RenderMode.RELIEF, RenderMode.BIOME_TYPE);
	private static final List<String> XAERO = List.of("xaeroworldmap", "xaerominimap", "xaerominimapfair", "xaerobetterpvp");
	// the player's choice, while the game runs
	@Nullable
	private static RenderMode chosen;

	private MapStyles() {
	}

	public static RenderMode current() {
		return chosen != null ? chosen : byMod(ModLoaderUtil::isLoaded);
	}

	/** The preview's other modes (temperature, slope...) are no looks for a map: the last one stays */
	public static void choose(RenderMode mode) {
		if(ALL.contains(mode)) {
			chosen = mode;
		}
	}

	static RenderMode byMod(Predicate<String> loaded) {
		return !loaded.test("journeymap") && XAERO.stream().anyMatch(loaded) ? RenderMode.XAERO : RenderMode.JOURNEYMAP;
	}
}
