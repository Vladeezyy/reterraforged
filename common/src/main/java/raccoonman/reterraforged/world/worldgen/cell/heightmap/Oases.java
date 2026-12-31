package raccoonman.reterraforged.world.worldgen.cell.heightmap;

import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.biome.Erosion;
import raccoonman.reterraforged.world.worldgen.biome.Humidity;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.biome.Weirdness;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.DesertGround;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Filterable;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * Oases on the flat land of the deserts: a hollow for a pond with level ground around it (a tile's filter, after the erosion
 * and the dunes), in the climate of a sparse jungle. OasisFeature puts the water, the grass and the palms. The world is a grid
 * with at most one oasis to a square, which has all of it, so a column asks for one place.
 */
public final class Oases {
	public static final int CELL = 640;
	private static final float MIN_POND = 8.0F, MAX_POND = 17.0F, MIN_GREEN = 9.0F, MAX_GREEN = 17.0F;
	// how far the level ground goes over into the land around
	private static final float FADE = 24.0F;
	// the outline wanders by this part of the distance to the middle
	private static final float WAVES = 0.18F;
	public static final float REACH = (MAX_POND + MAX_GREEN + FADE) / (1.0F - WAVES);
	// the land it is made on: at most this many blocks between its lowest and highest place
	private static final int MAX_SLOPE = 9;
	private static final int DEPTH = 4;
	// places tried in a square
	private static final int TRIES = 8;
	private static final int NONE = Integer.MIN_VALUE;
	private static final int MAX_SITES = 1 << 12;
	// coarser maps (the preset screen's) have none: a few points
	private static final float MAX_ZOOM = 6.0F;

	private final Levels levels;
	private final int seed;
	private final float amount;
	private final Noise outline, swell;
	private final ConcurrentHashMap<Long, Optional<Oasis>> sites = new ConcurrentHashMap<>();

	/** level: the Y of the water's top block and of the lowest ground around it; green: how far from the water the plants go */
	public record Oasis(int x, int z, float pond, float green, int level, long seed) {
	}

	private Oases(Levels levels, int seed, float amount) {
		this.levels = levels;
		this.seed = seed;
		this.amount = amount;
		this.outline = Noises.simplex(seed + 1, 26, 2);
		this.swell = Noises.simplex(seed + 2, 13, 2);
	}

	/** Null: none */
	@Nullable
	public static Oases make(Levels levels, int seed, float amount) {
		return amount > 0.0F ? new Oases(levels, seed + 11317, Math.min(amount, 1.0F)) : null;
	}

	/** The one oasis whose square has the place, null: none */
	@Nullable
	public Oasis at(Heightmap heightmap, float x, float z) {
		int cellX = NoiseUtil.floor(x / CELL), cellZ = NoiseUtil.floor(z / CELL);
		long key = (long) cellX << 32 | cellZ & 0xFFFFFFFFL;
		Optional<Oasis> site = this.sites.get(key);
		if (site == null) {
			site = Optional.ofNullable(this.find(heightmap, cellX, cellZ));
			// a server that runs for long: emptied when full, what is needed again is worked out again, the same
			if (this.sites.size() >= MAX_SITES) {
				this.sites.clear();
			}
			this.sites.put(key, site);
		}
		return site.orElse(null);
	}

	/** The nearest one within "squares" squares around the place */
	@Nullable
	public Oasis nearest(Heightmap heightmap, int x, int z, int squares) {
		Oasis best = null;
		double nearest = Double.MAX_VALUE;
		for (int i = -squares; i <= squares; i++) for (int j = -squares; j <= squares; j++) {
			Oasis oasis = this.at(heightmap, x + i * CELL, z + j * CELL);
			double distance = oasis == null ? Double.MAX_VALUE : Math.hypot(oasis.x - x, oasis.z - z);
			if (distance < nearest) {
				nearest = distance;
				best = oasis;
			}
		}
		return best;
	}

	/** The blocks from the water's edge: negative in the pond */
	public float fromWater(Oasis oasis, float x, float z) {
		float dx = x - oasis.x, dz = z - oasis.z;
		return NoiseUtil.sqrt(dx * dx + dz * dz) * (1.0F - WAVES + 2.0F * WAVES * this.outline.compute(x, z, 0)) - oasis.pond;
	}

	/** The Y of the pond's bed */
	public int bed(Oasis oasis, float fromWater) {
		return oasis.level - 1 - Math.round((DEPTH - 1) * fade(-fromWater / 7.0F));
	}

	void applyClimate(Heightmap heightmap, Cell cell, float x, float z) {
		if (cell.biome != BiomeType.DESERT) {
			return;
		}
		Oasis oasis = this.at(heightmap, x, z);
		if (oasis == null || Math.abs(x - oasis.x) > REACH || Math.abs(z - oasis.z) > REACH || this.fromWater(oasis, x, z) >= oasis.green) {
			return;
		}
		// vanilla's sparse jungle
		cell.biome = BiomeType.TROPICAL_RAINFOREST;
		cell.temperature = Temperature.LEVEL_3.mid();
		cell.moisture = Humidity.LEVEL_3.mid();
		cell.erosion = Erosion.LEVEL_4.mid();
		cell.weirdness = Weirdness.MID_SLICE_VARIANT_ASCENDING.mid();
	}

	/** x, z: the block of the map's first column; zoom: blocks from a column to the next */
	public void apply(Heightmap heightmap, Filterable map, float x, float z, float zoom) {
		if (zoom > MAX_ZOOM) {
			return;
		}
		int total = map.getBlockSize().total();
		float size = total * zoom;
		for (int cellZ = NoiseUtil.floor(z / CELL); cellZ * CELL < z + size; cellZ++) {
			for (int cellX = NoiseUtil.floor(x / CELL); cellX * CELL < x + size; cellX++) {
				Oasis oasis = this.at(heightmap, cellX * CELL + 1, cellZ * CELL + 1);
				if (oasis != null && oasis.x + REACH >= x && oasis.x - REACH < x + size && oasis.z + REACH >= z && oasis.z - REACH < z + size) {
					this.level(map, oasis, total, x, z, zoom);
				}
			}
		}
	}

	private void level(Filterable map, Oasis oasis, int total, float x0, float z0, float zoom) {
		int minX = Math.max(0, (int) ((oasis.x - REACH - x0) / zoom)), maxX = Math.min(total - 1, (int) ((oasis.x + REACH - x0) / zoom) + 1);
		int minZ = Math.max(0, (int) ((oasis.z - REACH - z0) / zoom)), maxZ = Math.min(total - 1, (int) ((oasis.z + REACH - z0) / zoom) + 1);
		for (int j = minZ; j <= maxZ; j++) {
			for (int i = minX; i <= maxX; i++) {
				float x = x0 + i * zoom, z = z0 + j * zoom;
				float from = this.fromWater(oasis, x, z);
				if (from >= oasis.green + FADE) {
					continue;
				}
				Cell cell = map.getCellRaw(i, j);
				float y = from < 0.0F ? this.bed(oasis, from) : oasis.level + (0.5F + this.swell.compute(x, z, 0) * 1.6F) * fade(from / 5.0F);
				float height = (y + 0.5F) * this.levels.unit;
				cell.height = from <= oasis.green ? height : NoiseUtil.lerp(height, cell.height, fade((from - oasis.green) / FADE));
			}
		}
	}

	@Nullable
	private Oasis find(Heightmap heightmap, int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount) {
			return null;
		}
		float pond = MIN_POND + random.nextFloat() * random.nextFloat() * (MAX_POND - MIN_POND) + 1.0F, green = MIN_GREEN + random.nextFloat() * (MAX_GREEN - MIN_GREEN);
		// all of it in this square
		float free = CELL - 2.0F * REACH - 2.0F;
		Cell cell = new Cell();
		for (int i = 0; i < TRIES; i++) {
			int x = Math.round(cellX * CELL + REACH + 1.0F + random.nextFloat() * free), z = Math.round(cellZ * CELL + REACH + 1.0F + random.nextFloat() * free);
			int level = this.waterLevel(heightmap, cell, x, z, pond, green);
			if (level != NONE) {
				return new Oasis(x, z, pond, green, level, random.nextLong());
			}
		}
		return null;
	}

	// NONE: not flat desert all over, before the filters
	private int waterLevel(Heightmap heightmap, Cell cell, int x, int z, float pond, float green) {
		float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
		for (int i = 0; i < 13; i++) {
			// the middle first: most places are no desert
			float angle = i * NoiseUtil.PI2 / 6.0F, reach = i == 0 ? 0.0F : i < 7 ? pond : pond + green + 8.0F;
			float px = x + NoiseUtil.cos(angle) * reach, pz = z + NoiseUtil.sin(angle) * reach;
			heightmap.applyGround(cell.reset(), px, pz);
			heightmap.applyLandClimate(cell, px, pz, true);
			if (cell.biome != BiomeType.DESERT || cell.temperature < Temperature.LEVEL_4.min() || cell.height < this.levels.water(4) || !DesertGround.isDuneLand(cell)) {
				return NONE;
			}
			low = Math.min(low, cell.height);
			high = Math.max(high, cell.height);
			if (high - low > MAX_SLOPE * this.levels.unit) {
				return NONE;
			}
		}
		return this.levels.scale(NoiseUtil.lerp(low, high, 0.3F));
	}

	private static float fade(float value) {
		float t = NoiseUtil.clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}
