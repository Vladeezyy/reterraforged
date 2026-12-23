package raccoonman.reterraforged.server;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class WorldInfoTest {

	@Test
	void theReportHasTheSettingsTheChatLeavesOut() {
		WorldInfo info = new WorldInfo(List.of("ReTerraForged"), 42L, false, List.of("preset: custom, 3 changes from Default:", "  a", "  and 2 more", "biome modifiers: none"), List.of("  b", "  c"), null);
		assertEquals(List.of("ReTerraForged", "seed: 42", "preset: custom, 3 changes from Default:", "  a", "  b", "  c", "biome modifiers: none"), info.report());
	}

	@Test
	void aShortReportIsTheChats() {
		WorldInfo info = new WorldInfo(List.of("ReTerraForged"), 42L, false, List.of("preset: Default, no changes from Default"), List.of(), null);
		assertEquals(info.lines(true), info.report());
	}
}
