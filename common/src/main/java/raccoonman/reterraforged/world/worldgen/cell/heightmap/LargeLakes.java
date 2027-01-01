package raccoonman.reterraforged.world.worldgen.cell.heightmap;

import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * Large lakes in the cold lands, away from the rivers: bays, a deep middle, often an island or two, and land that slopes down to
 * the shore. They lie at the level of the sea, so the water, the biomes and the fish are the game's own. The world is a grid with
 * at most one lake to a square, which has all of it, so a column asks for one place.
 */
public final class LargeLakes {
	private static final int CELL = 1000;
	private static final float MIN_RADIUS = 66.0F, MAX_RADIUS = 128.0F;
	// how far from the water the land is lowered to it
	private static final float SHORE = 96.0F;
	// the shore wanders by this part of the distance to the middle
	private static final float WAVES = 0.26F;
	private static final float REACH = (MAX_RADIUS + SHORE) / (1.0F - WAVES);
	// the land it is made in: blocks above the sea at most, near the water and on all of the shore
	private static final int LOW = 24, HIGH = 44;
	private static final int TRIES = 7, MAX_SITES = 1 << 12;

	private final Levels levels;
	private final int seed;
	private final float amount, coast;
	private final Noise outline, floor;
	private final ConcurrentHashMap<Long, Optional<Lake>> sites = new ConcurrentHashMap<>();

	/** islands: x, z, radius and height of each */
	public record Lake(float x, float z, float radius, float depth, float[] islands) {
	}

	private LargeLakes(Levels levels, int seed, float amount, float coast) {
		this.levels = levels;
		this.seed = seed;
		this.amount = amount;
		this.coast = coast;
		this.outline = Noises.simplex(seed + 1, 130, 3);
		this.floor = Noises.simplex(seed + 2, 34, 2);
	}

	/** coast: the control point of the land behind the beaches. Null: none */
	@Nullable
	public static LargeLakes make(Levels levels, int seed, float amount, float coast) {
		return amount > 0.0F ? new LargeLakes(levels, seed + 31_337, Math.min(1.0F, amount), coast) : null;
	}

	void apply(Heightmap heightmap, Cell cell, float x, float z) {
		Lake lake = this.at(heightmap, NoiseUtil.floor(x / CELL), NoiseUtil.floor(z / CELL));
		if (lake == null) {
			return;
		}
		float dx = x - lake.x, dz = z - lake.z, square = dx * dx + dz * dz;
		if (square > REACH * REACH || cell.terrain.isVolcano()) {
			return;
		}
		float from = this.fromWater(lake, x, z, NoiseUtil.sqrt(square));
		if (from >= SHORE) {
			return;
		}
		float rough = this.floor.compute(x, z, 0), unit = this.levels.unit;
		if (from >= 0.0F) {
			float bank = this.levels.water + (1.4F + 1.6F * rough + from * 0.05F) * unit;
			if (cell.height > bank) {
				cell.height = NoiseUtil.lerp(bank, cell.height, fade(from / SHORE));
			} else if (from < 10.0F) {
				// no way out for the water where the land is lower
				cell.height = bank;
			}
			cell.riverMask = Math.min(cell.riverMask, fade(from / SHORE));
			return;
		}
		// shallow bays, a shelf, then the deep middle
		float deep = fade(-from / 46.0F), depth = 1.2F + 2.2F * fade(-from / 9.0F) + (lake.depth - 3.4F + 4.0F * (rough - 0.5F)) * deep;
		float ground = -depth;
		for (int i = 0; i < lake.islands.length; i += 4) {
			float ix = x - lake.islands[i], iz = z - lake.islands[i + 1];
			float t = NoiseUtil.sqrt(ix * ix + iz * iz) * (0.75F + 0.5F * rough) / lake.islands[i + 2];
			if (t < 1.8F) {
				ground = Math.max(ground, t < 1.0F ? 1.0F + (lake.islands[i + 3] - 1.0F) * fade(1.0F - t) : 1.0F - (t - 1.0F) * 16.0F);
			}
		}
		cell.height = this.levels.water + ground * unit;
		if (ground < 0.0F) {
			cell.terrain = TerrainType.LAKE;
			cell.riverMask = Math.min(cell.riverMask, 1.0F - fade(-from / 46.0F));
		} else {
			cell.riverMask = Math.min(cell.riverMask, 0.5F);
		}
	}

	private float fromWater(Lake lake, float x, float z, float distance) {
		return distance * (1.0F - WAVES + 2.0F * WAVES * this.outline.compute(x, z, 0)) - lake.radius;
	}

	@Nullable
	private Lake at(Heightmap heightmap, int cellX, int cellZ) {
		long key = (long) cellX << 32 | cellZ & 0xFFFFFFFFL;
		Optional<Lake> site = this.sites.get(key);
		if (site == null) {
			// a server that runs for long: emptied when full, what is needed again is worked out again, the same
			if (this.sites.size() >= MAX_SITES) {
				this.sites.clear();
			}
			// once, also when all of a tile's threads ask
			site = this.sites.computeIfAbsent(key, (k) -> Optional.ofNullable(this.find(heightmap, cellX, cellZ)));
		}
		return site.orElse(null);
	}

	/** The nearest one within the radius */
	@Nullable
	public Lake nearest(Heightmap heightmap, int x, int z, int radius, BooleanSupplier stopped) {
		Lake best = null;
		double nearest = radius;
		int cellX = Math.floorDiv(x, CELL), cellZ = Math.floorDiv(z, CELL);
		for (int ring = 0; (ring - 1) * CELL <= nearest && !stopped.getAsBoolean(); ring++) {
			for (int j = -ring; j <= ring; j++) for (int i = -ring; i <= ring; i += Math.abs(j) == ring ? 1 : Math.max(1, 2 * ring)) {
				Lake lake = this.at(heightmap, cellX + i, cellZ + j);
				double distance = lake == null ? Double.MAX_VALUE : Math.hypot(lake.x - x, lake.z - z);
				if (distance < nearest) {
					nearest = distance;
					best = lake;
				}
			}
		}
		return best;
	}

	@Nullable
	private Lake find(Heightmap heightmap, int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount) {
			return null;
		}
		float radius = MIN_RADIUS + random.nextFloat() * (MAX_RADIUS - MIN_RADIUS), free = CELL - 2.0F * REACH - 2.0F;
		Cell cell = new Cell();
		for (int i = 0; i < TRIES; i++) {
			float x = cellX * (float) CELL + REACH + 1.0F + random.nextFloat() * free, z = cellZ * (float) CELL + REACH + 1.0F + random.nextFloat() * free;
			// a smaller one where there is no room for a large one
			float here = i < 3 ? radius : MIN_RADIUS + (radius - MIN_RADIUS) * 0.3F;
			if (this.fits(heightmap, cell, x, z, here)) {
				float[] islands = new float[4 * Math.max(0, random.nextInt(4) - 1)];
				float turn = random.nextFloat() * NoiseUtil.PI2;
				for (int j = 0; j < islands.length; j += 4) {
					float angle = turn + j / 4 * (1.9F + random.nextFloat()), away = here * (0.25F + 0.3F * random.nextFloat());
					islands[j] = x + NoiseUtil.cos(angle) * away;
					islands[j + 1] = z + NoiseUtil.sin(angle) * away;
					islands[j + 2] = here * (0.11F + 0.12F * random.nextFloat());
					islands[j + 3] = 3.0F + 5.0F * random.nextFloat();
				}
				return new Lake(x, z, here, 11.0F + here * 0.09F + random.nextFloat() * 5.0F, islands);
			}
		}
		return null;
	}

	// cold, rather low land all over, no river through it, no coast
	private boolean fits(Heightmap heightmap, Cell cell, float x, float z, float radius) {
		for (int i = 0; i < 31; i++) {
			int ring = i == 0 ? 0 : i < 7 ? 1 : i < 19 ? 2 : 3;
			float angle = i * NoiseUtil.PI2 / (ring == 1 ? 6.0F : 12.0F), reach = ring == 0 ? 0.0F : ring == 1 ? radius * 0.55F : ring == 2 ? radius * 1.1F : radius * 1.15F + SHORE * 0.6F;
			float px = x + NoiseUtil.cos(angle) * reach, pz = z + NoiseUtil.sin(angle) * reach;
			heightmap.applyPlainGround(cell.reset(), px, pz);
			if (cell.height < this.levels.water(1) || cell.height > this.levels.water(ring < 3 ? LOW : HIGH) || cell.continentEdge <= this.coast
				|| cell.riverMask < (ring < 3 ? 0.4F : 0.15F) || cell.terrain.isMountain() || cell.terrain.isVolcano() || cell.terrain.isLake() || cell.terrain.isWetland()) {
				return false;
			}
			if (ring < 2) {
				heightmap.climate().apply(cell, px, pz, true);
				if (cell.biome != BiomeType.TUNDRA && cell.biome != BiomeType.TAIGA && cell.biome != BiomeType.COLD_STEPPE) {
					return false;
				}
			}
		}
		return true;
	}

	static float fade(float value) {
		float t = NoiseUtil.clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}
