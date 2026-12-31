package raccoonman.reterraforged.world.worldgen.feature;

import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

/**
 * How much higher the snow line is in a warm climate (Snow Line Rise): warmRise blocks where it is warm (savannas, jungles),
 * half as much again where it is hot (deserts). On Earth the snow starts at some 3000 m in the Alps, 5000 m at the equator
 * and 6000 m in the dry subtropics (#79). A climate region ends at a line, so the rise is the mean of the climates around a
 * place, asked at multiples of STEP blocks: on a mountain across the border the line climbs over some 150 blocks and has no
 * step. The places are the same for every chunk, so neighbours agree. Not thread safe: one for a feature's call.
 */
public final class SnowLineRise {
	private static final int STEP = 32, REACH = 2, WEIGHTS = (REACH + 1) * (REACH + 1), SIZE = 2 * REACH + 2;

	private final Heightmap heightmap;
	private final int snowLine, warmRise;
	private final Cell cell = new Cell();
	private final float[] samples = new float[SIZE * SIZE];
	// the rise at the corners of the square of the places asked that has the last column
	private boolean valid;
	private int squareX, squareZ;
	private float c00, c10, c01, c11;

	public SnowLineRise(Heightmap heightmap, int snowLine, int warmRise) {
		this.heightmap = heightmap;
		this.snowLine = snowLine;
		this.warmRise = warmRise;
	}

	/** The height of the snow line at a column */
	public int lineAt(int x, int z) {
		if (this.warmRise <= 0) {
			return this.snowLine;
		}
		int sx = Math.floorDiv(x, STEP), sz = Math.floorDiv(z, STEP);
		if (!this.valid || sx != this.squareX || sz != this.squareZ) {
			this.look(sx, sz);
		}
		float fx = (x - sx * STEP) / (float) STEP, fz = (z - sz * STEP) / (float) STEP;
		float share = NoiseUtil.lerp(NoiseUtil.lerp(this.c00, this.c10, fx), NoiseUtil.lerp(this.c01, this.c11, fx), fz);
		return this.snowLine + Math.round(this.warmRise * share);
	}

	/** The rise of one climate alone, in warmRise */
	public static float share(float temperature) {
		return temperature < Temperature.LEVEL_3.min() ? 0.0F : temperature < Temperature.LEVEL_4.min() ? 1.0F : 1.5F;
	}

	private void look(int sx, int sz) {
		for (int j = 0; j < SIZE; j++) {
			for (int i = 0; i < SIZE; i++) {
				int x = (sx + i - REACH) * STEP, z = (sz + j - REACH) * STEP;
				// the climate alone, as land: no terrain is asked
				this.cell.reset();
				this.cell.terrain = TerrainType.FLATS;
				this.cell.height = this.heightmap.levels().ground;
				this.heightmap.climate().biomeNoise().apply(this.cell, x, z, x, z, false);
				this.samples[j * SIZE + i] = share(this.cell.temperature);
			}
		}
		this.c00 = this.mean(0, 0);
		this.c10 = this.mean(1, 0);
		this.c01 = this.mean(0, 1);
		this.c11 = this.mean(1, 1);
		this.squareX = sx;
		this.squareZ = sz;
		this.valid = true;
	}

	// nearer places count for more
	private float mean(int i0, int j0) {
		float sum = 0.0F;
		for (int j = -REACH; j <= REACH; j++) {
			for (int i = -REACH; i <= REACH; i++) {
				sum += (REACH + 1 - Math.abs(i)) * (REACH + 1 - Math.abs(j)) * this.samples[(j0 + REACH + j) * SIZE + i0 + REACH + i];
			}
		}
		return sum / (WEIGHTS * WEIGHTS);
	}
}
