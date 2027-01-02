package raccoonman.reterraforged.world.worldgen.underground;

import java.util.function.BooleanSupplier;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * Long winding tunnels with a river on their floor, all at one level: where a noise crosses its middle, in the lands a second
 * noise picks. Water at the level of the sea, which comes out in the valleys of the rivers and at the coast, or lava near the
 * bottom of the world.
 */
public final class Tunnels {
	// how steep the noise of the way is at most, for a block of its scale
	private static final float STEEPEST = 4.0F;
	private static final int STEP = 4, COARSE = 32;
	// of the land's mask: how far a tunnel takes to get to its full width
	private static final float TAPER = 0.07F;
	// the rock over a tunnel, and the ground over the water under which there is none
	private static final int ROOF = 6, COVER = 9;

	public final boolean lava;
	/** The y of the top block of its water or lava */
	public final int level;
	private final Levels levels;
	private final int seed, scale;
	private final float threshold, width, height;
	private final Noise way, land;

	private Tunnels(Levels levels, int seed, boolean lava, int level, float amount) {
		this.levels = levels;
		this.seed = seed;
		this.lava = lava;
		this.level = level;
		this.scale = lava ? 820 : 540;
		// the noise is about even between 0.15 and 0.85
		this.threshold = 0.8F - (lava ? 0.36F : 0.52F) * Math.min(1.0F, amount);
		this.width = lava ? 8.5F : 7.0F;
		this.height = lava ? 8.0F : 6.0F;
		this.way = Noises.simplex(seed, this.scale, 2);
		this.land = Noises.simplex(seed + 7, lava ? 1100 : 980, 1);
	}

	@Nullable
	static Tunnels make(Levels levels, int seed, boolean lava, int level, float amount) {
		return amount > 0.0F ? new Tunnels(levels, seed, lava, level, amount) : null;
	}

	/** Whether none can be within so many blocks of the place: two looks at the noises */
	boolean isFar(int x, int z, float reach) {
		float steepest = STEEPEST / this.scale * (reach + this.width * 1.6F);
		return Math.abs(this.way.compute(x, z, 0) - 0.5F) > steepest || this.land.compute(x, z, 0) < this.threshold - reach * STEEPEST / 980.0F;
	}

	/** The blocks from the middle of the way */
	private float away(int x, int z) {
		float here = this.way.compute(x, z, 0) - 0.5F;
		float east = this.way.compute(x + STEP, z, 0) - this.way.compute(x - STEP, z, 0);
		float south = this.way.compute(x, z + STEP, 0) - this.way.compute(x, z - STEP, 0);
		return Math.abs(here) * 2.0F * STEP / Math.max(1.0E-6F, NoiseUtil.sqrt(east * east + south * south));
	}

	private float half(int x, int z) {
		float in = NoiseUtil.clamp((this.land.compute(x, z, 0) - this.threshold) / TAPER, 0.0F, 1.0F);
		return in <= 0.0F ? 0.0F : this.width * (0.7F + 0.75F * SeaStack.value(this.seed + 1, x / 46.0F, 0.0F, z / 46.0F)) * NoiseUtil.sqrt(in);
	}

	/** Whether the ground around the place is a tunnel's: no water of its own there */
	boolean isNear(int x, int y, int z, int reach) {
		if (y < this.level - reach || y > this.level + 14 + reach || this.isFar(x, z, reach)) {
			return false;
		}
		float half = this.half(x, z);
		return half > 0.0F && this.away(x, z) < half + reach;
	}

	/** The ground beside the river nearest to the place, null: none within the radius or stopped */
	@Nullable
	public int[] nearest(GeneratorContext ctx, int x, int z, int radius, BooleanSupplier stopped) {
		Column column = new Column();
		Cell cell = new Cell();
		int[] best = null;
		double nearest = radius;
		for (int ring = 0; (ring - 1) * COARSE <= nearest && !stopped.getAsBoolean(); ring++) {
			for (int j = -ring; j <= ring; j++) for (int i = -ring; i <= ring; i += Math.abs(j) == ring ? 1 : Math.max(1, 2 * ring)) {
				int px = x + i * COARSE, pz = z + j * COARSE;
				if (Math.hypot(px - x, pz - z) - COARSE > nearest || this.isFar(px, pz, COARSE * 0.75F)) {
					continue;
				}
				for (int k = 0; k < 64; k++) {
					int bx = px + (k & 7) * 4 - 14, bz = pz + (k >> 3) * 4 - 14;
					double distance = Math.hypot(bx - x, bz - z);
					float share = distance < nearest ? this.share(bx, bz) : 2.0F;
					if (share < 0.72F || share > 0.9F) {
						continue;
					}
					ctx.generator.getHeightmap().applyGroundColumn(cell.reset(), bx, bz);
					if (this.column(column, cell, bx, bz) && !column.open && column.low > this.level && column.high > column.low + 2) {
						nearest = distance;
						best = new int[] { bx, column.low, bz };
					}
				}
			}
		}
		return best;
	}

	/** The distance from the middle of the way as a share of the tunnel's half width; above 1: outside */
	float share(int x, int z) {
		float half = this.half(x, z);
		return half < 1.5F ? 2.0F : this.away(x, z) / half;
	}

	public boolean column(Column column, Cell cell, int x, int z) {
		float half = this.half(x, z);
		if (half < 1.5F) {
			return false;
		}
		float away = this.away(x, z) + (SeaStack.value(this.seed + 2, x / 6.5F, 0.0F, z / 6.5F) - 0.5F) * 3.0F;
		if (away >= half) {
			return false;
		}
		int ground = this.levels.scale(cell.height), cover = ground - this.level;
		if (cover < COVER) {
			return !this.lava && this.inlet(column, cell, x, z, half, away, ground);
		}
		// it narrows where the land comes down to it, but for the valley or the shore it opens in
		if (!this.lava) {
			float outlet = this.outlet(cell);
			half *= Math.max(NoiseUtil.clamp((cover - COVER + 2) / 9.0F, 0.0F, 1.0F), outlet);
			if (away >= half) {
				return false;
			}
		}
		float share = away / half, arch = NoiseUtil.sqrt(1.0F - share * share), river = half * 0.66F;
		float rough = SeaStack.value(this.seed + 3, x / 4.5F, 0.0F, z / 4.5F), vault = SeaStack.value(this.seed + 4, x / 31.0F, 0.0F, z / 31.0F);
		int top = this.level + 2 + Math.round(this.height * (0.55F + 1.1F * vault) * arch + (rough - 0.5F) * 3.0F * arch);
		top = Math.min(top, ground - ROOF);
		return column.set(away < river ? this.bed(away, river, x, z) : this.bank(away - river, x, z), top, this.level, false);
	}

	// where it comes out: a cut through the low ground beside the river or the sea
	private boolean inlet(Column column, Cell cell, int x, int z, float half, float away, int ground) {
		float outlet = this.outlet(cell);
		if (outlet <= 0.0F || ground < this.level) {
			return false;
		}
		float river = half * 0.66F * outlet;
		int low = away < river ? this.bed(away, river, x, z) : this.level + 1 + Math.round((away - river) * 1.4F);
		return low <= ground && column.set(low, ground, this.level, true);
	}

	private int bed(float away, float river, int x, int z) {
		float share = away / river;
		return this.level - Math.round((this.lava ? 1.2F : 1.4F + 2.0F * SeaStack.value(this.seed + 5, x / 17.0F, 0.0F, z / 17.0F)) * NoiseUtil.sqrt(1.0F - share * share));
	}

	private int bank(float away, int x, int z) {
		return this.level + 1 + Math.round(Math.min(2.0F, away * 0.45F) * SeaStack.value(this.seed + 6, x / 5.0F, 0.0F, z / 5.0F));
	}

	// 0: no open water to run into here, 1: beside it
	private float outlet(Cell cell) {
		if (cell.terrain.isCoast() || cell.terrain.isShallowOcean() || cell.terrain.isDeepOcean() || cell.terrain.isRiver() || cell.terrain.isLake()) {
			return 1.0F;
		}
		return NoiseUtil.clamp((0.55F - cell.riverMask) / 0.25F, 0.0F, 1.0F);
	}
}
