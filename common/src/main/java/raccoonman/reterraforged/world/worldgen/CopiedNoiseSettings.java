package raccoonman.reterraforged.world.worldgen;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.mixin.NoiseBasedChunkGeneratorAccessor;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.world.worldgen.densityfunction.CellSampler;

/**
 * An overworld that has a copy of ReTerraForged's noise settings in place of a reference to them, as some mods leave it
 * on the create world screen. The copy keeps the world height of the preset that was applied when it was made, and with
 * a higher one applied later the terrain was cut off flat at the old height, in a world as high as the new preset.
 */
public final class CopiedNoiseSettings {

	private CopiedNoiseSettings() {
	}

	/** Once per world, before its levels are made */
	public static void repair(RegistryAccess registries) {
		if (registries.registry(RTFRegistries.PRESET).filter((presets) -> presets.containsKey(Preset.KEY)).isEmpty()) {
			return;
		}
		LevelStem overworld = registries.registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.OVERWORLD);
		if (overworld == null || !(overworld.generator() instanceof NoiseBasedChunkGenerator generator) || generator.generatorSettings().unwrapKey().isPresent()) {
			return;
		}
		Holder<NoiseGeneratorSettings> settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolder(NoiseGeneratorSettings.OVERWORLD).orElse(null);
		// a datapack's own settings stay: only a copy of ours is replaced, and only by ours
		if (settings == null || !isOurs(settings.value()) || !isOurs(generator.generatorSettings().value())) {
			return;
		}
		RTFCommon.LOGGER.warn("[RTF] another mod left a copy of the noise settings in this world (terrain up to {}): the preset's are used instead (up to {})",
			top(generator.generatorSettings().value()), top(settings.value()));
		((NoiseBasedChunkGeneratorAccessor) (Object) generator).reterraforged$setSettings(settings);
	}

	private static int top(NoiseGeneratorSettings settings) {
		NoiseSettings noise = settings.noiseSettings();
		return noise.minY() + noise.height();
	}

	private static boolean isOurs(NoiseGeneratorSettings settings) {
		boolean[] found = { false };
		settings.noiseRouter().mapAll(new DensityFunction.Visitor() {

			@Override
			public DensityFunction apply(DensityFunction function) {
				found[0] |= function instanceof CellSampler.Marker;
				return function;
			}
		});
		return found[0];
	}
}
