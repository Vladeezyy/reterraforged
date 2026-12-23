package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.UnaryOperator;

import org.jetbrains.annotations.Nullable;

/**
 * The changes of one preset on the preset screen, for undo and redo: the settings before each change, with the place of
 * the setting it changed. A slider that is dragged tells of every step on its way: changes of the same setting shortly
 * after one another are one.
 *
 * @param <S> the settings, copied when taken in and given out
 * @param <P> the place of a setting (page and id)
 */
final class PresetHistory<S, P> {
	static final int MAX = 200;
	private static final long SAME_CHANGE_MS = 700L;
	// one move of the mouse: a slider that pushes another one along changes both
	private static final long TOGETHER_MS = 40L;

	private final UnaryOperator<S> copy;
	private final Deque<Step<S, P>> undo = new ArrayDeque<>();
	private final Deque<Step<S, P>> redo = new ArrayDeque<>();
	// the settings of the last change
	private final Set<P> lastPlaces = new HashSet<>();
	private long lastTime;

	PresetHistory(UnaryOperator<S> copy) {
		this.copy = copy;
	}

	/** The settings to go to and the setting that changes */
	record Step<S, P>(S settings, P place) {
	}

	/** A setting changed: the settings as they were just before */
	void changed(S before, P place, long now) {
		long since = now - this.lastTime;
		boolean same = !this.lastPlaces.isEmpty() && (since < TOGETHER_MS || since < SAME_CHANGE_MS && this.lastPlaces.contains(place));
		if(!same) {
			this.lastPlaces.clear();
		}
		this.lastPlaces.add(place);
		this.lastTime = now;
		this.redo.clear();
		if(same) {
			return;
		}
		this.undo.addLast(new Step<>(this.copy.apply(before), place));
		if(this.undo.size() > MAX) {
			this.undo.removeFirst();
		}
	}

	boolean canUndo() {
		return !this.undo.isEmpty();
	}

	boolean canRedo() {
		return !this.redo.isEmpty();
	}

	@Nullable
	Step<S, P> undo(S now) {
		return this.move(this.undo, this.redo, now);
	}

	@Nullable
	Step<S, P> redo(S now) {
		return this.move(this.redo, this.undo, now);
	}

	@Nullable
	private Step<S, P> move(Deque<Step<S, P>> from, Deque<Step<S, P>> to, S now) {
		Step<S, P> step = from.pollLast();
		this.lastPlaces.clear();
		if(step != null) {
			to.addLast(new Step<>(this.copy.apply(now), step.place()));
		}
		return step;
	}
}
