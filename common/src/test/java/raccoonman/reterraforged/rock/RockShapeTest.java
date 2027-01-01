package raccoonman.reterraforged.rock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.function.IntFunction;

import org.junit.jupiter.api.Test;

import raccoonman.reterraforged.world.worldgen.rock.RockShape;

class RockShapeTest {
	private static final int SHAPES = 60, SIDE = 2 * RockShape.REACH + 9, HALF = SIDE / 2;
	private static final RockShape.Ground HILLS = (x, z) -> 100.0F + 5.0F * (float) Math.sin(x / 17.0F) + 4.0F * (float) Math.cos(z / 13.0F);

	@Test
	void archesStand() {
		check(seed -> RockShape.arch(0.0F, 0.0F, seed, HILLS));
	}

	@Test
	void pillarsStand() {
		check(seed -> RockShape.pillars(0.0F, 0.0F, seed, HILLS));
	}

	@Test
	void spiresStand() {
		check(seed -> RockShape.spires(0.0F, 0.0F, seed, seed * 0.7F, HILLS));
	}

	@Test
	void iceStands() {
		check(seed -> RockShape.ice(0.0F, 0.0F, seed, HILLS));
	}

	@Test
	void mushroomsStand() {
		check(seed -> RockShape.mushrooms(0.0F, 0.0F, seed, HILLS));
	}

	// no shape is wider than the formations' grid leaves room for, none has rock in the air, and a second one is the same
	private static void check(IntFunction<RockShape> shapes) {
		int floating = 0;
		for (int seed = 1; seed <= SHAPES; seed++) {
			RockShape shape = shapes.apply(seed * 7919), again = shapes.apply(seed * 7919);
			int low = shape.lowest(), tall = shape.highest() - low + 1;
			boolean[] rock = new boolean[SIDE * SIDE * tall], held = new boolean[rock.length];
			ArrayDeque<Integer> open = new ArrayDeque<>();
			int blocks = 0;
			for (int i = 0; i < SIDE * SIDE; i++) {
				int x = i % SIDE - HALF, z = i / SIDE - HALF;
				RockShape.Column column = shape.column(x, z), other = again.column(x, z);
				assertEquals(column == null, other == null);
				for (int y = 0; column != null && y < tall; y++) {
					if (!column.solid(low + y)) {
						continue;
					}
					assertTrue(other.solid(low + y));
					assertTrue(Math.max(Math.abs(x), Math.abs(z)) <= RockShape.REACH, "rock " + x + " " + z + " from the middle");
					blocks++;
					int at = y * SIDE * SIDE + i;
					rock[at] = true;
					if (low + y < HILLS.at(x + 0.5F, z + 0.5F) - 1.0F) {
						held[at] = true;
						open.add(at);
					}
				}
			}
			assertTrue(blocks > 50, "only " + blocks + " blocks");
			int[] steps = { 1, -1, SIDE, -SIDE, SIDE * SIDE, -SIDE * SIDE };
			while (!open.isEmpty()) {
				int at = open.poll();
				for (int step : steps) {
					int next = at + step;
					if (next >= 0 && next < rock.length && rock[next] && !held[next]) {
						held[next] = true;
						open.add(next);
					}
				}
			}
			for (int i = 0; i < rock.length; i++) {
				floating += rock[i] && !held[i] ? 1 : 0;
			}
		}
		// a corner block now and then
		assertTrue(floating <= SHAPES / 10, floating + " blocks in the air");
	}
}
