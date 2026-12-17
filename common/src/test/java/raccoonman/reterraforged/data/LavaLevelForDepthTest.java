package raccoonman.reterraforged.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.SpawnType;

// #50: with a deeper world the default lava level stayed at -54, and every cave below it was lava
class LavaLevelForDepthTest {

	private static WorldSettings.Properties properties(int depth, int lava) {
		return new WorldSettings.Properties(SpawnType.CONTINENT_CENTER, 256, depth, 63, lava);
	}

	@Test
	void theDefaultLavaKeepsItsHeightAboveTheBottom() {
		assertEquals(-118, properties(64, -54).lavaLevelForDepth(128));
		assertEquals(-1014, properties(64, -54).lavaLevelForDepth(1024));
	}

	@Test
	void aShallowerWorldRaisesIt() {
		assertEquals(-22, properties(64, -54).lavaLevelForDepth(32));
		assertEquals(10, properties(64, -54).lavaLevelForDepth(0));
	}

	@Test
	void backAndForthIsTheSame() {
		WorldSettings.Properties p = properties(64, -54);
		p.lavaLevel = p.lavaLevelForDepth(256);
		p.worldDepth = 256;
		assertEquals(-54, p.lavaLevelForDepth(64));
	}

	// a world without depth: the lava 10 blocks above its bottom (Y 0) is still near the bottom
	@Test
	void nearTheBottomOfAWorldWithoutDepth() {
		assertEquals(-54, properties(0, 10).lavaLevelForDepth(64));
	}

	// lava up high is the player's choice (a world flooded with lava): it stays
	@Test
	void aLavaLevelHigherUpStays() {
		assertEquals(40, properties(64, 40).lavaLevelForDepth(256));
	}
}
