package raccoonman.reterraforged.compat;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import raccoonman.reterraforged.data.worldgen.preset.PresetNoiseRouterData;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.platform.ModLoaderUtil;
import raccoonman.reterraforged.registries.RTFRegistries;

/** Seedgen (Voxygen), mod id seedgen; not Distant Horizons SeedGen (SeedGenCompat). See MixinSeedgenWorldgenRules. */
public final class SeedgenVoxygenCompat {
	public static final String MIXIN = "raccoonman.reterraforged.mixin.seedgen.MixinSeedgenWorldgenRules";

	private SeedgenVoxygenCompat() {
	}

	public static boolean isEnabled() {
		return ModLoaderUtil.isLoaded("seedgen");
	}

	/** null: not a world with a preset (also a server's: Seedgen only has the vanilla registries there). */
	@Nullable
	public static NoiseRouter withoutCaves(Holder<NoiseGeneratorSettings> settings, RegistryAccess registries, NoiseRouter original) {
		boolean preset = settings.is(NoiseGeneratorSettings.OVERWORLD) && registries.lookup(RTFRegistries.PRESET).flatMap((presets) -> presets.get(Preset.KEY)).isPresent();
		return preset ? PresetNoiseRouterData.withoutCaves(registries, original) : null;
	}
}
