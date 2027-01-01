package raccoonman.reterraforged.world.worldgen.rock;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

/**
 * What the waves have worn out of the foot of the cliffs at the sea: a notch under an overhang, in some places a grotto with a
 * small beach at its back. From the heights around a chunk alone, so the chunks agree; RocksFeature takes the rock out.
 */
public final class UndercutCliffs {
	// the columns around a chunk that are looked at: a chunk on each side
	private static final int SIDE = 48, FAR = 99;
	// a wall from this high above the sea is a cliff
	private static final int LOW = 8, FULL = 13;
	private static final int ROOF = 3;

	private final int seed;
	private final float amount, inland;

	private UndercutCliffs(int seed, float amount, float inland) {
		this.seed = seed;
		this.amount = amount;
		this.inland = inland;
	}

	/** inland: the continent's edge value where the land is not a coast any more. Null: none */
	@Nullable
	static UndercutCliffs make(int seed, float amount, float inland) {
		return amount > 0.0F ? new UndercutCliffs(seed + 27_911, Math.min(1.0F, amount), inland) : null;
	}

	/** The part of a chunk and the columns beside it that is taken out: bottom is the highest block that stays, top the highest
	 *  that goes; top below bottom: nothing */
	public static final class Cut {
		private final int[] bottom = new int[18 * 18], top = new int[18 * 18];

		/** x, z: -1 to 16 */
		public int bottom(int x, int z) {
			return this.bottom[(z + 1) * 18 + x + 1];
		}

		public int top(int x, int z) {
			return this.top[(z + 1) * 18 + x + 1];
		}

		public boolean open(int x, int z) {
			return this.top(x, z) > this.bottom(x, z);
		}
	}

	/** How much of the cliffs here is undercut: 0 none, 1 all of it */
	public float strength(float x, float z) {
		float where = SeaStack.value(this.seed + 1, x / 130.0F, 0.0F, z / 130.0F);
		return fade((where - (1.0F - this.amount * 1.15F)) / 0.15F);
	}

	/** Null: nothing in this chunk */
	@Nullable
	public Cut cut(GeneratorContext ctx, int chunkX, int chunkZ) {
		int minX = chunkX << 4, minZ = chunkZ << 4;
		Tile.Chunk own = ctx.cache.provideAtChunk(chunkX, chunkZ).getChunkReader(chunkX, chunkZ);
		if (own.getCell(0, 0).continentEdge > this.inland && own.getCell(15, 15).continentEdge > this.inland && own.getCell(0, 15).continentEdge > this.inland && own.getCell(15, 0).continentEdge > this.inland) {
			return null;
		}
		if (this.strength(minX + 8, minZ + 8) <= 0.0F && this.strength(minX, minZ) <= 0.0F && this.strength(minX + 16, minZ + 16) <= 0.0F) {
			return null;
		}
		Levels levels = ctx.levels;
		int[] ground = new int[SIDE * SIDE];
		float[] away = new float[SIDE * SIDE];
		boolean sea = false, high = false;
		for (int cz = 0; cz < 3; cz++) for (int cx = 0; cx < 3; cx++) {
			Tile.Chunk chunk = cx == 1 && cz == 1 ? own : ctx.cache.provideAtChunk(chunkX + cx - 1, chunkZ + cz - 1).getChunkReader(chunkX + cx - 1, chunkZ + cz - 1);
			for (int i = 0; i < 256; i++) {
				Cell cell = chunk.getCell(i & 15, i >> 4);
				int at = (cz * 16 + (i >> 4)) * SIDE + cx * 16 + (i & 15);
				ground[at] = levels.scale(cell.height);
				boolean wet = ground[at] < levels.waterY && !cell.terrain.isRiver() && !cell.terrain.isLake();
				away[at] = wet ? 0.0F : FAR;
				sea |= wet;
				high |= ground[at] >= levels.waterY + LOW;
			}
		}
		if (!sea || !high) {
			return null;
		}
		distances(away);
		int[] wall = highest(ground);
		Cut cut = new Cut();
		boolean any = false;
		for (int z = -1; z <= 16; z++) for (int x = -1; x <= 16; x++) {
			int at = (z + 16) * SIDE + x + 16, i = (z + 1) * 18 + x + 1;
			cut.bottom[i] = 0;
			cut.top[i] = Integer.MIN_VALUE;
			float d = away[at];
			if (d <= 0.0F || d >= 16.0F || wall[at] < levels.waterY + LOW) {
				continue;
			}
			float px = minX + x, pz = minZ + z;
			float here = this.strength(px, pz) * fade((wall[at] - levels.waterY - LOW + 1.0F) / (FULL - LOW));
			if (here <= 0.0F) {
				continue;
			}
			float grotto = fade((SeaStack.value(this.seed + 2, px / 21.0F, 0.0F, pz / 21.0F) - 0.62F) / 0.2F);
			float deep = here * (2.0F + 5.5F * SeaStack.value(this.seed + 3, px / 9.0F, 0.0F, pz / 9.0F) + 8.0F * grotto);
			if (d >= deep) {
				continue;
			}
			float q = d / deep;
			float tall = 1.5F + 3.5F * SeaStack.value(this.seed + 4, px / 12.0F, 0.0F, pz / 12.0F) + 3.5F * grotto;
			int bottom = Math.round(levels.waterY - 3.0F + 4.0F * q), top = Math.round(levels.waterY + 1.0F + tall * (1.0F - q * q) + (SeaStack.value(this.seed + 5, px / 4.0F, 0.0F, pz / 4.0F) - 0.5F) * 2.0F);
			if (ground[at] <= top + 1) {
				// the lip in front of it goes with it
				top = ground[at];
			} else if (ground[at] < top + ROOF) {
				top = ground[at] - ROOF;
			}
			if (top > bottom) {
				cut.bottom[i] = bottom;
				cut.top[i] = top;
				any |= x >= 0 && z >= 0 && x < 16 && z < 16;
			}
		}
		// the columns beside the chunk count too: their water must not run into a cave of this one
		for (int i = 0; i < cut.top.length && !any; i++) {
			any = cut.top[i] > cut.bottom[i];
		}
		return any ? cut : null;
	}

	// to the nearest of the places at 0, in two passes
	private static void distances(float[] away) {
		float slant = 1.4142135F;
		for (int z = 0; z < SIDE; z++) for (int x = 0; x < SIDE; x++) {
			int i = z * SIDE + x;
			if (x > 0) away[i] = Math.min(away[i], away[i - 1] + 1.0F);
			if (z > 0) away[i] = Math.min(away[i], away[i - SIDE] + 1.0F);
			if (x > 0 && z > 0) away[i] = Math.min(away[i], away[i - SIDE - 1] + slant);
			if (x < SIDE - 1 && z > 0) away[i] = Math.min(away[i], away[i - SIDE + 1] + slant);
		}
		for (int z = SIDE - 1; z >= 0; z--) for (int x = SIDE - 1; x >= 0; x--) {
			int i = z * SIDE + x;
			if (x < SIDE - 1) away[i] = Math.min(away[i], away[i + 1] + 1.0F);
			if (z < SIDE - 1) away[i] = Math.min(away[i], away[i + SIDE] + 1.0F);
			if (x < SIDE - 1 && z < SIDE - 1) away[i] = Math.min(away[i], away[i + SIDE + 1] + slant);
			if (x > 0 && z < SIDE - 1) away[i] = Math.min(away[i], away[i + SIDE - 1] + slant);
		}
	}

	// the highest ground at most 7 blocks away, in rows and then in columns
	private static int[] highest(int[] ground) {
		int[] rows = new int[ground.length], all = new int[ground.length];
		for (int pass = 0; pass < 2; pass++) {
			int[] from = pass == 0 ? ground : rows, to = pass == 0 ? rows : all;
			int step = pass == 0 ? 1 : SIDE;
			for (int i = 0; i < ground.length; i++) {
				int place = pass == 0 ? i % SIDE : i / SIDE, best = Integer.MIN_VALUE;
				for (int k = Math.max(-7, -place); k <= Math.min(7, SIDE - 1 - place); k++) {
					best = Math.max(best, from[i + k * step]);
				}
				to[i] = best;
			}
		}
		return all;
	}

	private static float fade(float value) {
		float t = NoiseUtil.clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}
