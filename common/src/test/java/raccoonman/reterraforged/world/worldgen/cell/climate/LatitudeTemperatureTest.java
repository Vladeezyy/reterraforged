package raccoonman.reterraforged.world.worldgen.cell.climate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import raccoonman.reterraforged.data.worldgen.preset.settings.LatitudeMode;

class LatitudeTemperatureTest {
	private static final float EPS = 1.0E-5F;

	private static LatitudeTemperature of(LatitudeMode mode, float strength, float bias, float min, float max) {
		return new LatitudeTemperature(mode, 1000.0F, strength, bias, min, max);
	}

	@Test
	void polesAreWarmestAtTheEquatorAndColdestAtTheSize() {
		LatitudeTemperature t = of(LatitudeMode.POLES, 1.0F, 0.0F, 0.0F, 1.0F);
		assertEquals(1.0F, t.latitude(0), EPS);
		assertEquals(0.5F, t.latitude(500), EPS);
		assertEquals(0.5F, t.latitude(-500), EPS);
		assertEquals(0.0F, t.latitude(1000), EPS);
		assertEquals(0.0F, t.latitude(-1000), EPS);
		assertEquals(1.0F, t.latitude(2000), EPS);
		assertEquals(0.5F, t.latitude(-2500), EPS);
	}

	@Test
	void northSouthIsColdToTheNorthAndWarmToTheSouth() {
		LatitudeTemperature t = of(LatitudeMode.NORTH_SOUTH, 1.0F, 0.0F, 0.0F, 1.0F);
		assertEquals(0.5F, t.latitude(0), EPS);
		assertEquals(0.0F, t.latitude(-1000), EPS);
		assertEquals(1.0F, t.latitude(1000), EPS);
		assertEquals(0.5F, t.latitude(2000), EPS);
		assertEquals(0.0F, t.latitude(3000), EPS);
		assertEquals(1.0F, t.latitude(-3000), EPS);
	}

	@Test
	void strengthMixesWithTheNoiseAndTheRangeHoldsTheLatitude() {
		assertEquals(0.3F, of(LatitudeMode.POLES, 0.0F, 0.0F, 0.0F, 1.0F).apply(0.3F, 0), EPS);
		assertEquals(0.65F, of(LatitudeMode.POLES, 0.5F, 0.0F, 0.0F, 1.0F).apply(0.3F, 0), EPS);
		// the temperature's own min and max and bias, as the noise has them
		assertEquals(0.8F, of(LatitudeMode.POLES, 1.0F, 0.0F, 0.2F, 0.8F).apply(0.3F, 0), EPS);
		assertEquals(0.2F, of(LatitudeMode.POLES, 1.0F, 0.0F, 0.2F, 0.8F).apply(0.3F, 1000), EPS);
		assertEquals(0.25F, of(LatitudeMode.POLES, 1.0F, 0.25F, 0.0F, 1.0F).apply(0.3F, 1000), EPS);
	}

	@Test
	void offByDefault() {
		assertNull(LatitudeTemperature.of(new raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings(null, null, null, null)));
	}
}
