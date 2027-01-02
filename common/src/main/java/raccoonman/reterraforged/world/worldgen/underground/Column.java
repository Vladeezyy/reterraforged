package raccoonman.reterraforged.world.worldgen.underground;

/** One column of a place under the ground: nothing but air and its fluid from low to high. */
public final class Column {
	/** No fluid in this column */
	public static final int DRY = Integer.MIN_VALUE;

	public int low, high;
	// the y of the fluid's top block
	public int level;
	// open to the sky: there is no roof to keep
	public boolean open;

	boolean set(int low, int high, int level, boolean open) {
		this.low = low;
		this.high = high;
		this.level = level >= low ? level : DRY;
		this.open = open;
		return high >= low;
	}
}
