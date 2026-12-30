package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.random.RandomGenerator;

import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.TerrainSettings;

/**
 * A preset by chance: one of the mod's own, with the settings that give a world its character moved within the ranges
 * the built-in presets use. The rest (world height, sea level, control points, caves, structures) stays: by chance
 * those make broken worlds, not other ones. Settings that are off by default stay off.
 */
final class RandomPreset {

	private RandomPreset() {
	}

	static Preset make(RandomGenerator random) {
		Preset preset = BuiltinPresets.ALL.get(random.nextInt(BuiltinPresets.ALL.size())).factory().get().copy();
		vary(preset, random);
		return preset;
	}

	static void vary(Preset preset, RandomGenerator random) {
		var continent = preset.world().continent;
		continent.continentScale = round(scaled(continent.continentScale, 0.6F, 1.8F, random), 50);

		var climate = preset.climate();
		climate.biomeShape.biomeSize = round(scaled(climate.biomeShape.biomeSize, 0.6F, 1.8F, random), 5);
		climate.temperature.bias = Math.max(-1.0F, Math.min(1.0F, hundredths(climate.temperature.bias + bias(random))));
		climate.moisture.bias = Math.max(-1.0F, Math.min(1.0F, hundredths(climate.moisture.bias + bias(random))));

		TerrainSettings terrain = preset.terrain();
		terrain.general.terrainRegionSize = round(scaled(terrain.general.terrainRegionSize, 0.7F, 1.6F, random), 25);
		for(TerrainSettings.Terrain type : new TerrainSettings.Terrain[] { terrain.steppe, terrain.plains, terrain.hills, terrain.dales, terrain.plateau, terrain.badlands, terrain.torridonian, terrain.mountains, terrain.volcano }) {
			type.weight = hundredths(Math.min(10.0F, scaled(type.weight, 0.35F, 2.8F, random)));
		}
		terrain.mountains.horizontalScale = hundredths(scaled(terrain.mountains.horizontalScale, 0.8F, 1.3F, random));
		terrain.hills.verticalScale = hundredths(scaled(terrain.hills.verticalScale, 0.8F, 1.25F, random));

		var rivers = preset.rivers();
		rivers.riverCount = Math.max(4, Math.min(20, Math.round(scaled(rivers.riverCount, 0.6F, 2.0F, random))));
		rivers.lakes.chance = hundredths(random.nextFloat() * 0.6F);
		rivers.wetlands.chance = hundredths(0.2F + random.nextFloat() * 0.7F);
		rivers.gorgeChance = hundredths(random.nextFloat() * 0.5F);
	}

	// evenly in the ratio: half as much is as likely as twice as much
	private static float scaled(float value, float min, float max, RandomGenerator random) {
		return value * (float) Math.exp(Math.log(min) + random.nextFloat() * (Math.log(max) - Math.log(min)));
	}

	// most worlds stay near the usual climate
	private static float bias(RandomGenerator random) {
		return hundredths((random.nextFloat() - random.nextFloat()) * 0.35F);
	}

	private static int round(float value, int step) {
		return Math.max(step, Math.round(value / step) * step);
	}

	private static float hundredths(float value) {
		return Math.round(value * 100.0F) / 100.0F;
	}
}
