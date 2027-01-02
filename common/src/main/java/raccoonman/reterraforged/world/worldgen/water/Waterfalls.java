package raccoonman.reterraforged.world.worldgen.water;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

/**
 * Waterfalls down the walls of canyons, gorges and deep valleys: a stream that rises on the high ground near the edge, falls down
 * the wall and runs into the river. The water stands still: every column of the stream has a source at its own level, and under a
 * step the water that falls onto it, just as the game's own rules would leave it, so nothing flows or is counted when a chunk is
 * loaded.
 */
public final class Waterfalls extends Sites<Waterfalls.Fall> {
	private static final int CELL = 128;
	/** All of one is at most this far from its middle */
	public static final int REACH = 50;
	private static final int TRIES = 9, LONGEST = 86;
	// blocks from the top to the river, and down the steepest part of the wall, at least
	private static final int LEAST_FALL = 12, LEAST_WALL = 7;
	static final int NONE = Integer.MIN_VALUE;
	private static final Stream NO_STREAM = new Stream();

	private final Levels levels;
	private final int seed;
	private final float amount;

	private Waterfalls(Levels levels, int seed, float amount) {
		super(CELL, REACH);
		this.levels = levels;
		this.seed = seed;
		this.amount = amount;
	}

	/** Null: none */
	@Nullable
	static Waterfalls make(Levels levels, int seed, float amount) {
		return amount > 0.0F ? new Waterfalls(levels, seed + 35_201, Math.min(1.0F, amount)) : null;
	}

	/** topX, topZ: where it rises; wayX, wayZ: towards the river; length: blocks to the river's middle */
	public static final class Fall implements Site {
		private final int x, z;
		public final int seed;
		final float topX, topZ, wayX, wayZ, width;
		final int length;
		// in the coldest lands
		final boolean frozen;
		private volatile Stream stream;

		private Fall(float topX, float topZ, float wayX, float wayZ, int length, float width, boolean frozen, int seed) {
			this.topX = topX;
			this.topZ = topZ;
			this.wayX = wayX;
			this.wayZ = wayZ;
			this.length = length;
			this.width = width;
			this.frozen = frozen;
			this.seed = seed;
			this.x = Math.round(topX + wayX * length * 0.5F);
			this.z = Math.round(topZ + wayZ * length * 0.5F);
		}

		@Override
		public int x() {
			return this.x;
		}

		@Override
		public int z() {
			return this.z;
		}

		/** On the ground as the tiles have it, after the erosion: the same in every chunk. Without levels where it has no good way down */
		public Stream stream(GeneratorContext ctx) {
			Stream stream = this.stream;
			if (stream == null) {
				this.stream = stream = this.isCrossed(ctx) ? NO_STREAM : new Stream(this, ctx);
			}
			return stream;
		}

		// two that could cross would cut each other's banks: only the one with the lower seed is there
		private boolean isCrossed(GeneratorContext ctx) {
			List<Fall> others = new ArrayList<>();
			Heightmap heightmap = ctx.generator.getHeightmap();
			heightmap.waters().waterfalls().around(heightmap, this.x - REACH, this.z - REACH, this.x + REACH, this.z + REACH, others);
			for (Fall other : others) {
				float dx = other.x - this.x, dz = other.z - this.z, clear = (this.length + other.length) * 0.5F + 10.0F;
				if (other.seed < this.seed && dx * dx + dz * dz < clear * clear && !other.stream(ctx).isEmpty()) {
					return true;
				}
			}
			return false;
		}

		// how far the stream swings to the side
		private float side(float along) {
			float calm = Math.min(1.0F, Math.min(along, this.length - along) / 12.0F);
			return (SeaStack.value(this.seed + 1, along / 13.0F, 0.0F, 0.5F) - 0.5F) * 7.0F * Math.max(0.0F, calm);
		}
	}

	/** The way down: a level for each block of the way, the Y of the water's top block, never rising */
	public static final class Stream {
		private final Fall fall;
		private final int[] level;
		private final float[] half;
		/** The highest step: where it ends on the way, its height */
		public final int step, drop;

		private Stream() {
			this.fall = null;
			this.level = null;
			this.half = null;
			this.step = this.drop = 0;
		}

		private Stream(Fall fall, GeneratorContext ctx) {
			this.fall = fall;
			int n = fall.length + 1, water = ctx.levels.waterY;
			int[] level = new int[n];
			this.half = new float[n];
			Cell cell = new Cell();
			int last = Integer.MAX_VALUE, end = 0, highest = 0, at = 0;
			boolean river = false;
			for (int i = 0; i < n && !river; i++) {
				float side = fall.side(i), half = fall.width * (0.8F + 0.4F * SeaStack.value(fall.seed + 2, i / 7.0F, 0.0F, 0.5F)) + (i < 5 ? 1.2F : 0.0F);
				// the lowest ground across the stream and beside it: its banks hold the water
				int low = Integer.MAX_VALUE, middle = 0;
				for (int j = -2; j <= 2; j++) {
					int ground = ground(ctx, cell, fall.topX + fall.wayX * i - fall.wayZ * (side + j * (half + 1.0F) / 2.0F), fall.topZ + fall.wayZ * i + fall.wayX * (side + j * (half + 1.0F) / 2.0F));
					low = Math.min(low, ground);
					middle = j == 0 ? ground : middle;
				}
				river = low < water && middle < water;
				int here = Math.max(water, Math.min(last, low));
				// not through a hill
				if (middle - here > 8) {
					this.level = null;
					this.step = this.drop = 0;
					return;
				}
				// the steepest part of the way, over four blocks
				int before = i == 0 ? here : level[Math.max(0, i - 4)];
				if (before - here > highest) {
					highest = before - here;
					at = i;
				}
				level[i] = last = here;
				this.half[i] = half;
				end = i;
			}
			if (!river || highest < LEAST_WALL || level[0] - water < LEAST_FALL) {
				this.level = null;
				this.step = this.drop = 0;
				return;
			}
			this.level = java.util.Arrays.copyOf(level, end + 1);
			this.step = at;
			this.drop = highest;
			// a pool under it
			for (int i = at; i < Math.min(end, at + 5); i++) {
				this.half[i] += 1.3F;
			}
		}

		public boolean isEmpty() {
			return this.level == null;
		}

		/** The Y of the stream's top block in a column, NONE beside it */
		int at(int x, int z) {
			Fall fall = this.fall;
			float dx = x - fall.topX, dz = z - fall.topZ;
			int along = Math.round(dx * fall.wayX + dz * fall.wayZ);
			if (along < 0 || along >= this.level.length) {
				return NONE;
			}
			float off = Math.abs(dz * fall.wayX - dx * fall.wayZ - fall.side(along));
			return off <= this.half[along] ? this.level[along] : NONE;
		}

		/** The place on the way in blocks from the top, moved to the side */
		public int[] place(float along, float side) {
			Fall fall = this.fall;
			float off = fall.side(along) + side;
			return new int[] { Math.round(fall.topX + fall.wayX * along - fall.wayZ * off), Math.round(fall.topZ + fall.wayZ * along + fall.wayX * off) };
		}
	}

	static int ground(GeneratorContext ctx, Cell cell, float x, float z) {
		ctx.lookup.applyCell(cell.reset(), Math.round(x), Math.round(z), true, false);
		return ctx.levels.scale(cell.height);
	}

	@Override
	@Nullable
	protected Fall find(Heightmap heightmap, int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount) {
			return null;
		}
		Cell cell = new Cell();
		for (int i = 0; i < TRIES; i++) {
			Fall fall = this.tryAt(heightmap, cell, random, cellX * CELL + random.nextInt(CELL), cellZ * CELL + random.nextInt(CELL));
			if (fall != null && Math.floorDiv(fall.x, CELL) == cellX && Math.floorDiv(fall.z, CELL) == cellZ) {
				return fall;
			}
		}
		return null;
	}

	@Nullable
	private Fall tryAt(Heightmap heightmap, Cell cell, Random random, float x, float z) {
		float mask = mask(heightmap, cell, x, z);
		if (mask >= 0.9F || cell.height < this.levels.water(-6) && !cell.terrain.isRiver()) {
			return null;
		}
		// down the valley to its river
		for (int i = 0; i < 9 && !this.isRiver(cell); i++) {
			float east = mask(heightmap, cell, x + 6.0F, z), south = mask(heightmap, cell, x, z + 6.0F);
			float dx = mask - east, dz = mask - south, length = NoiseUtil.sqrt(dx * dx + dz * dz);
			if (length < 1.0E-5F) {
				return null;
			}
			float step = 7.0F + 24.0F * mask;
			x += dx / length * step;
			z += dz / length * step;
			mask = mask(heightmap, cell, x, z);
		}
		if (!this.isRiver(cell)) {
			return null;
		}
		// the steepest high wall around
		float wanted = this.levels.water(LEAST_FALL + 1), rise = 6.0F * this.levels.unit, bestX = 0.0F, bestZ = 0.0F;
		int best = 0;
		float turn = random.nextFloat() * NoiseUtil.PI2;
		for (int ray = 0; ray < 10; ray++) {
			float wayX = NoiseUtil.cos(turn + ray * NoiseUtil.PI2 / 10.0F), wayZ = NoiseUtil.sin(turn + ray * NoiseUtil.PI2 / 10.0F), before = cell.height;
			for (int away = 8; away <= LONGEST - 20; away += 5) {
				heightmap.applyGroundColumn(cell.reset(), Math.round(x + wayX * away), Math.round(z + wayZ * away));
				if (cell.terrain.isVolcano()) {
					break;
				}
				if (cell.height >= wanted && cell.height - before > rise) {
					rise = cell.height - before;
					best = away;
					bestX = wayX;
					bestZ = wayZ;
				}
				before = cell.height;
			}
		}
		if (best == 0) {
			return null;
		}
		int length = Math.min(LONGEST, best + 10 + random.nextInt(8));
		float topX = x + bestX * length, topZ = z + bestZ * length;
		heightmap.applyColumn(cell.reset(), Math.round(topX), Math.round(topZ), true);
		if (cell.terrain.isRiver() || cell.terrain.isLake() || cell.height < wanted) {
			return null;
		}
		return new Fall(topX, topZ, -bestX, -bestZ, length, 1.1F + random.nextFloat() * random.nextFloat() * 2.6F, cell.temperature < Temperature.LEVEL_0.max(), random.nextInt());
	}

	private boolean isRiver(Cell cell) {
		return cell.terrain.isRiver() && cell.height < this.levels.water;
	}

	private static float mask(Heightmap heightmap, Cell cell, float x, float z) {
		heightmap.applyGroundColumn(cell.reset(), Math.round(x), Math.round(z));
		return cell.riverMask;
	}
}
