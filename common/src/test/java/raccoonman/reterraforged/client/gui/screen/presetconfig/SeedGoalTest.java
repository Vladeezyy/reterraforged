package raccoonman.reterraforged.client.gui.screen.presetconfig;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class SeedGoalTest {
	private static final int N = 128;

	private static SeedGoal.Land ocean() {
		SeedGoal.Land land = new SeedGoal.Land(N, 40.0F);
		Arrays.fill(land.sea, true);
		return land;
	}

	private static void box(boolean[] what, int x, int z, int width, boolean value) {
		for (int dz = 0; dz < width; dz++) {
			for (int dx = 0; dx < width; dx++) {
				what[(z + dz) * N + x + dx] = value;
			}
		}
	}

	@Test
	void landEverywhereIsABigContinentAndNoIsland() {
		SeedGoal.Land land = new SeedGoal.Land(N, 40.0F);
		assertTrue(SeedGoal.BIG_CONTINENT.matches(land));
		assertFalse(SeedGoal.LONE_ISLAND.matches(land));
		assertFalse(SeedGoal.ARCHIPELAGO.matches(land));
		box(land.sea, 0, 0, 40, true);
		assertFalse(SeedGoal.BIG_CONTINENT.matches(land));
	}

	@Test
	void anIslandAtTheSpawn() {
		SeedGoal.Land land = ocean();
		assertFalse(SeedGoal.LONE_ISLAND.matches(land));
		box(land.sea, 60, 60, 8, false);
		assertEquals(64, land.islandAtSpawn());
		assertTrue(SeedGoal.LONE_ISLAND.matches(land));
		assertFalse(SeedGoal.ARCHIPELAGO.matches(land));
		// one that reaches the edge of the map may be a continent
		for (int x = 60; x < N; x++) {
			land.sea[62 * N + x] = false;
		}
		assertEquals(0, land.islandAtSpawn());
	}

	// the spawn type Islands: the island nearest the middle, though the middle is far out at sea
	@Test
	void theSpawnMovesToTheNearestLand() {
		SeedGoal.Land land = ocean();
		box(land.sea, 80, 60, 8, false);
		box(land.sea, 10, 60, 8, false);
		assertFalse(SeedGoal.LONE_ISLAND.matches(land));
		land.spawnOnLand();
		assertEquals(80, land.spawnX);
		assertTrue(SeedGoal.LONE_ISLAND.matches(land));
	}

	@Test
	void manyIslandsAreAnArchipelago() {
		SeedGoal.Land land = ocean();
		for (int z = 4; z < 120; z += 20) {
			for (int x = 4; x < 120; x += 20) {
				box(land.sea, x, z, 10, false);
			}
		}
		int[] sizes = new int[36];
		Arrays.fill(sizes, 100);
		assertArrayEquals(sizes, land.islands());
		assertTrue(SeedGoal.ARCHIPELAGO.matches(land));
	}

	@Test
	void mountainsCountOnlyBesideTheSea() {
		SeedGoal.Land land = new SeedGoal.Land(N, 40.0F);
		box(land.mountain, 60, 50, 20, true);
		assertFalse(SeedGoal.MOUNTAINS_BY_SEA.matches(land));
		box(land.sea, 80, 50, 20, true);
		assertTrue(SeedGoal.MOUNTAINS_BY_SEA.matches(land));
	}

	@Test
	void aRiverCountsOnlyInTheDesert() {
		SeedGoal.Land land = new SeedGoal.Land(N, 40.0F);
		for (int x = 50; x < 80; x++) {
			land.river[64 * N + x] = true;
		}
		assertFalse(SeedGoal.DESERT_RIVER.matches(land));
		box(land.desert, 50, 65, 30, true);
		assertTrue(SeedGoal.DESERT_RIVER.matches(land));
	}
}
