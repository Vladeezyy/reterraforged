package raccoonman.reterraforged.client.gui.screen.presetconfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PresetHistoryTest {
	private final PresetHistory<String, String> history = new PresetHistory<>((settings) -> settings);

	@Test
	void undoAndRedoGoThroughTheChanges() {
		this.history.changed("0", "a", 0L);
		this.history.changed("1", "b", 5000L);
		assertEquals(new PresetHistory.Step<>("1", "b"), this.history.undo("2"));
		assertEquals(new PresetHistory.Step<>("0", "a"), this.history.undo("1"));
		assertNull(this.history.undo("0"));
		assertEquals(new PresetHistory.Step<>("1", "a"), this.history.redo("0"));
		assertEquals(new PresetHistory.Step<>("2", "b"), this.history.redo("1"));
		assertFalse(this.history.canRedo());
		assertTrue(this.history.canUndo());
	}

	@Test
	void aDraggedSliderIsOneChange() {
		for (int i = 0; i < 100; i++) {
			this.history.changed("" + i, "a", i * 200L);
		}
		assertEquals("0", this.history.undo("100").settings());
		assertFalse(this.history.canUndo());
	}

	@Test
	void aSliderThatPushesAnotherIsOneChange() {
		for (int i = 0; i < 20; i++) {
			this.history.changed("" + 2 * i, "b", i * 100L);
			this.history.changed("" + (2 * i + 1), "a", i * 100L + 1L);
		}
		assertEquals("0", this.history.undo("40").settings());
		assertFalse(this.history.canUndo());
	}

	@Test
	void aChangeAfterUndoDropsWhatWasUndone() {
		this.history.changed("0", "a", 0L);
		this.history.undo("1");
		// the same setting at once: still a new change
		this.history.changed("0", "a", 100L);
		assertFalse(this.history.canRedo());
		assertEquals("0", this.history.undo("3").settings());
	}

	@Test
	void theOldestChangesAreDropped() {
		for (int i = 0; i < PresetHistory.MAX + 10; i++) {
			this.history.changed("" + i, "a", i * 5000L);
		}
		int steps = 0;
		String last = null;
		for (PresetHistory.Step<String, String> step; (step = this.history.undo("now")) != null; steps++) {
			last = step.settings();
		}
		assertEquals(PresetHistory.MAX, steps);
		assertEquals("10", last);
	}
}
