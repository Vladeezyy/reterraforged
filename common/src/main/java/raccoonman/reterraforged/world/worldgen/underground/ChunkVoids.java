package raccoonman.reterraforged.world.worldgen.underground;

import java.util.Arrays;

import org.jetbrains.annotations.Nullable;

/** The tunnels and the halls in a chunk and in the columns beside it, as the noise step and the feature need them. */
public final class ChunkVoids {
	static final int SIDE = 18;
	private static final Layer[] NONE = new Layer[0];

	/** One tunnel or hall: nothing from low to high in each column, and the y of the fluid's top block */
	public static final class Layer {
		public final Object owner;
		public final int[] low = new int[SIDE * SIDE], high = new int[SIDE * SIDE], level = new int[SIDE * SIDE];
		public final boolean[] open = new boolean[SIDE * SIDE];
		int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;

		Layer(Object owner) {
			this.owner = owner;
			Arrays.fill(this.low, Integer.MAX_VALUE);
			Arrays.fill(this.high, Integer.MIN_VALUE);
			Arrays.fill(this.level, Column.DRY);
		}

		void add(int at, Column column) {
			this.low[at] = column.low;
			this.high[at] = column.high;
			this.level[at] = column.level;
			this.open[at] = column.open;
			this.lowest = Math.min(this.lowest, column.low);
			this.highest = Math.max(this.highest, column.high);
		}

		public boolean is(int at, int y) {
			return y >= this.low[at] && y <= this.high[at];
		}
	}

	public final int chunkX, chunkZ;
	public final Layer[] layers;

	ChunkVoids(int chunkX, int chunkZ, @Nullable java.util.List<Layer> layers) {
		this.chunkX = chunkX;
		this.chunkZ = chunkZ;
		this.layers = layers == null ? NONE : layers.toArray(NONE);
	}

	public boolean isEmpty() {
		return this.layers.length == 0;
	}

	public int lowest() {
		int lowest = Integer.MAX_VALUE;
		for (Layer layer : this.layers) {
			lowest = Math.min(lowest, layer.lowest);
		}
		return lowest;
	}

	public int highest() {
		int highest = Integer.MIN_VALUE;
		for (Layer layer : this.layers) {
			highest = Math.max(highest, layer.highest);
		}
		return highest;
	}

	/** For a block of this chunk */
	public boolean is(int x, int y, int z) {
		int at = index(x & 15, z & 15);
		for (Layer layer : this.layers) {
			if (layer.is(at, y)) {
				return true;
			}
		}
		return false;
	}

	// -1 to 16
	public static int index(int x, int z) {
		return (z + 1) * SIDE + x + 1;
	}
}
