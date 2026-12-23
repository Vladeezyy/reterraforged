package raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DesertGroundTest {

	// gentle up the wind, steep down, and no higher than its height
	@Test
	void aDuneIsSteepOnOneSide() {
		float up = 0.0F, down = 0.0F;
		for (int i = 1; i <= 1000; i++) {
			float step = DesertGround.profile(i / 1000.0F) - DesertGround.profile((i - 1) / 1000.0F);
			up = Math.max(up, step * 1000.0F / DesertGround.LENGTH);
			down = Math.min(down, step * 1000.0F / DesertGround.LENGTH);
		}
		assertEquals(1.0F, DesertGround.profile(DesertGround.CREST), 1.0E-4F);
		assertEquals(0.0F, DesertGround.profile(0.0F), 1.0E-4F);
		assertTrue(up < 0.25F, "up " + up);
		assertTrue(down < -0.4F && down > -0.6F, "down " + down);
	}

	// a place's share depends on nothing past twice the radius, or neighbouring tiles would not agree
	@Test
	void theFadeLooksNoFurtherThanTheTileAsks() {
		int total = 32, radius = 3;
		boolean[] land = new boolean[total * total];
		for (int i = 0; i < land.length; i++) {
			land[i] = i % total < 16;
		}
		float[] before = DesertGround.blur(land, total, radius);
		assertEquals(1.0F, before[16 * total + 5], 1.0E-4F);
		assertEquals(0.0F, before[16 * total + 25], 1.0E-4F);
		for (int i = 0; i < land.length; i++) {
			if (Math.abs(i % total - 16) > 2 * radius || Math.abs(i / total - 16) > 2 * radius) {
				land[i] = !land[i];
			}
		}
		assertEquals(before[16 * total + 16], DesertGround.blur(land, total, radius)[16 * total + 16], 1.0E-4F);
	}

	@Test
	void theShareOfTheWorldGrows() {
		assertEquals(0.0F, DesertGround.part(0.5F, 0.2F), 0.0F);
		assertEquals(1.0F, DesertGround.part(0.5F, 0.8F), 0.0F);
		assertEquals(1.0F, DesertGround.part(0.0F, 1.0F), 0.0F);
	}
}
