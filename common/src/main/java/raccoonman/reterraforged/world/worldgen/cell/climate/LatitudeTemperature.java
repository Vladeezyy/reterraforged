package raccoonman.reterraforged.world.worldgen.cell.climate;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.LatitudeMode;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

/**
 * Latitude Climate: a region's temperature from its distance to the equator, mixed with the temperature noise. It
 * replaces the noise's value at the region's center only, so all that reads the region's temperature after it (the
 * biome type, the Snowy Tundra share, the islands' climate, the warm oceans, the cooling with height) works as before.
 * The latitude goes through the temperature's own range (its bias, min and max), as the noise does.
 */
public record LatitudeTemperature(LatitudeMode mode, float size, float strength, float bias, float min, float max) {

	// null when off: the temperature noise alone, every world as before
	@Nullable
	public static LatitudeTemperature of(ClimateSettings settings) {
		if (settings.latitude == LatitudeMode.OFF || settings.latitudeStrength <= 0.0F) {
			return null;
		}
		ClimateSettings.RangeValue range = settings.temperature;
		return new LatitudeTemperature(settings.latitude, Math.max(1, settings.latitudeSize), NoiseUtil.clamp(settings.latitudeStrength, 0.0F, 1.0F), range.getBias() / 2.0F, range.getMin(), range.getMax());
	}

	// 0 (the coldest) to 1 (the warmest) at block z, in straight lines between the poles and the equators
	public float latitude(float z) {
		float t = z / this.size;
		return switch (this.mode) {
		case POLES -> 1.0F - triangle(Math.abs(t));
		case NORTH_SOUTH -> triangle((t + 1.0F) / 2.0F);
		case OFF -> 0.5F;
		};
	}

	// the noise's temperature at a region whose center is at block z
	public float apply(float noise, float z) {
		float latitude = NoiseUtil.clamp(this.latitude(z) + this.bias, this.min, this.max);
		return NoiseUtil.lerp(noise, latitude, this.strength);
	}

	// 0 at 0, 1 at 1, 0 at 2 and so on, for any u
	private static float triangle(float u) {
		float f = u % 2.0F;
		if (f < 0.0F) {
			f += 2.0F;
		}
		return f <= 1.0F ? f : 2.0F - f;
	}
}
