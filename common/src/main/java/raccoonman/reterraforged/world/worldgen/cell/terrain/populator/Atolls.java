package raccoonman.reterraforged.world.worldgen.cell.terrain.populator;

import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings.ControlPoints;
import raccoonman.reterraforged.world.worldgen.biome.Erosion;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.biome.Weirdness;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.climate.Climate;
import raccoonman.reterraforged.world.worldgen.cell.continent.Continent;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * Atolls in the warm seas: a ring of reef on a drowned mountain, with low sand islets on it, one to three passes for the
 * tide and a shallow lagoon inside; one in three is under water all around. The sea is a grid with at most one atoll to a
 * square, which has all of it, so a column asks for one place.
 */
public final class Atolls {
	private static final int CELL = 800;
	private static final float MIN_RADIUS = 48.0F, MAX_RADIUS = 118.0F, SLOPE = 72.0F;
	// the outline's waves: at most this much wider or narrower than the radius
	private static final float WAVES = 0.2F;
	private static final float REACH = MAX_RADIUS * (1.0F + WAVES) + SLOPE;
	// how deep the water is, in blocks, that a beach may be spread over
	public static final float EDGE = 1.0F;
	private static final int MAX_SITES = 1 << 13;

	private final Continent continent;
	private final Climate climate;
	private final ControlPoints controlPoints;
	private final int seed;
	private final float amount, water, unit, frequency;
	private final Noise outline, islets, bed;
	private final ConcurrentHashMap<Long, Optional<Atoll>> sites = new ConcurrentHashMap<>();

	private record Atoll(float x, float z, float radius, float rim, float lagoon, boolean drowned, float[] passes) {
	}

	private Atolls(Continent continent, Climate climate, Levels levels, ControlPoints controlPoints, int seed, float amount, float frequency) {
		this.continent = continent;
		this.climate = climate;
		this.controlPoints = controlPoints;
		this.seed = seed;
		this.amount = amount;
		this.water = levels.water;
		this.unit = levels.unit;
		this.frequency = frequency;
		this.outline = Noises.simplex(seed + 1, 95, 2);
		this.islets = Noises.simplex(seed + 2, 46, 2);
		this.bed = Noises.simplex(seed + 3, 24, 2);
	}

	/** frequency: the terrain's (Heightmap.terrainFrequency), the places given to apply are scaled by it. Null: none */
	@Nullable
	public static Atolls make(Continent continent, Climate climate, Levels levels, ControlPoints controlPoints, int seed, float amount, float frequency) {
		return amount > 0.0F ? new Atolls(continent, climate, levels, controlPoints, seed + 9173, Math.min(amount, 1.0F), frequency) : null;
	}

	/** On the cell of the deep sea: its height, and the terrain on the reef, in the lagoon and on the islets */
	public void apply(Cell cell, float x, float z) {
		Atoll atoll = this.at(x, z);
		if (atoll == null) {
			return;
		}
		float dx = x - atoll.x, dz = z - atoll.z;
		float distance = NoiseUtil.sqrt(dx * dx + dz * dz);
		if (distance > REACH) {
			return;
		}
		// from the reef's outer edge, positive outside
		float out = distance - atoll.radius * (1.0F - WAVES + 2.0F * WAVES * this.outline.compute(x, z, 0));
		if (out >= SLOPE) {
			return;
		}
		float reef = atoll.drowned ? 6.0F : 1.2F;
		if (out > 0.0F) {
			// steep under the reef, less so further down
			float t = 1.0F - out / SLOPE;
			float height = NoiseUtil.lerp(cell.height, this.water - reef * this.unit, t * t * t);
			if (height > cell.height) {
				cell.height = height;
			}
			if (out < SLOPE * 0.22F) {
				cell.terrain = TerrainType.SHALLOW_OCEAN;
			}
			return;
		}
		cell.terrain = TerrainType.SHALLOW_OCEAN;
		float bed = this.bed.compute(x, z, 0);
		// the lagoon: a sandy bed with knolls of coral
		float lagoon = atoll.lagoon - 2.5F * bed;
		float in = -out;
		// 1 on the ring, 0 in the lagoon
		float ring = 1.0F - SeaFloorPopulator.fade((in - atoll.rim) / 14.0F);
		float gap = gap(atoll, dx, dz, (this.islets.compute(x, z, 0) - 0.5F) * 26.0F);
		float depth = NoiseUtil.lerp(lagoon, NoiseUtil.lerp(reef, atoll.lagoon, gap), ring);
		if (!atoll.drowned && ring > 0.0F && gap < 1.0F) {
			// the islets lie on the middle of the ring, with gentle shores: steep ones are stony (SteepShores)
			float middle = SeaFloorPopulator.fade(in / 14.0F) * ring * (1.0F - gap);
			float islet = SeaFloorPopulator.fade((this.islets.compute(x, z, 0) - 0.34F) / 0.36F) * middle;
			depth -= islet * (3.6F + 1.2F * bed);
		}
		cell.height = Math.max(cell.height, this.water - depth * this.unit);
		if (depth <= -0.5F) {
			cell.terrain = TerrainType.ISLAND_BEACH;
		}
		// the water's edge too: the tiles spread the beach over whole quarts (NoiseCorrection)
		if (depth <= EDGE) {
			cell.continentEdge = Math.max(cell.continentEdge, NoiseUtil.lerp(this.controlPoints.shallowOcean, this.controlPoints.beach, 0.5F));
		}
	}

	/** Whether a place is on an atoll: x, z in the terrain's scale */
	public boolean contains(float x, float z) {
		Atoll atoll = this.at(x, z);
		return atoll != null && (x - atoll.x) * (x - atoll.x) + (z - atoll.z) * (z - atoll.z) < atoll.radius * atoll.radius * (1.0F + WAVES) * (1.0F + WAVES);
	}

	/** Whether anything of one is within the distance: x, z in the terrain's scale, at most a square away */
	boolean isNear(float x, float z, float distance) {
		for (int i = 0; i < 9; i++) {
			Atoll atoll = this.at(x + (i % 3 - 1) * CELL, z + (i / 3 - 1) * CELL);
			if (atoll != null && Math.hypot(atoll.x - x, atoll.z - z) < distance + REACH) {
				return true;
			}
		}
		return false;
	}

	/** Whether corals grow at the block: on the reef and the upper part of its slope */
	public boolean isReef(int blockX, int blockZ) {
		float x = blockX * this.frequency, z = blockZ * this.frequency;
		Atoll atoll = this.at(x, z);
		if (atoll == null) {
			return false;
		}
		float dx = x - atoll.x, dz = z - atoll.z;
		float out = NoiseUtil.sqrt(dx * dx + dz * dz) - atoll.radius * (1.0F - WAVES + 2.0F * WAVES * this.outline.compute(x, z, 0));
		return out > -atoll.rim && out < SLOPE * 0.4F;
	}

	/** The middle in blocks and the radius of the nearest one that is not under water, within "squares" squares around the place */
	@Nullable
	public float[] nearest(int x, int z, int squares) {
		float[] best = null;
		double nearest = Double.MAX_VALUE;
		for (int i = -squares; i <= squares; i++) for (int j = -squares; j <= squares; j++) {
			Atoll atoll = this.at(x * this.frequency + i * CELL, z * this.frequency + j * CELL);
			if (atoll == null || atoll.drowned) {
				continue;
			}
			double distance = Math.hypot(atoll.x / this.frequency - x, atoll.z / this.frequency - z);
			if (distance < nearest) {
				nearest = distance;
				best = new float[] {atoll.x / this.frequency, atoll.z / this.frequency, atoll.radius / this.frequency};
			}
		}
		return best;
	}

	/** As nearest, within a radius in blocks, one ring of squares after another */
	@Nullable
	public float[] nearestWithin(int x, int z, int radius, java.util.function.BooleanSupplier stopped) {
		float[] best = null;
		double nearest = radius;
		float cell = CELL / this.frequency;
		for (int ring = 0; (ring - 1) * cell <= nearest && !stopped.getAsBoolean(); ring++) {
			for (int j = -ring; j <= ring; j++) for (int i = -ring; i <= ring; i += Math.abs(j) == ring ? 1 : Math.max(1, 2 * ring)) {
				Atoll atoll = this.at(x * this.frequency + i * CELL, z * this.frequency + j * CELL);
				if (atoll != null && !atoll.drowned && Math.hypot(atoll.x / this.frequency - x, atoll.z / this.frequency - z) < nearest) {
					nearest = Math.hypot(atoll.x / this.frequency - x, atoll.z / this.frequency - z);
					best = new float[] {atoll.x / this.frequency, atoll.z / this.frequency, atoll.radius / this.frequency};
				}
			}
		}
		return best;
	}

	// 1 in a pass through the ring
	private static float gap(Atoll atoll, float dx, float dz, float bend) {
		float gap = 0.0F;
		for (int i = 0; i < atoll.passes.length; i += 3) {
			float along = dx * atoll.passes[i] + dz * atoll.passes[i + 1];
			if (along > 0.0F) {
				float across = Math.abs(dz * atoll.passes[i] - dx * atoll.passes[i + 1] + bend);
				gap = Math.max(gap, 1.0F - SeaFloorPopulator.fade((across - atoll.passes[i + 2]) / 12.0F));
			}
		}
		return gap;
	}

	@Nullable
	private Atoll at(float x, float z) {
		int cellX = NoiseUtil.floor(x / CELL), cellZ = NoiseUtil.floor(z / CELL);
		long key = (long) cellX << 32 | cellZ & 0xFFFFFFFFL;
		Optional<Atoll> site = this.sites.get(key);
		if (site == null) {
			site = Optional.ofNullable(this.find(cellX, cellZ));
			// a server that runs for long: emptied when full, what is needed again is worked out again, the same
			if (this.sites.size() >= MAX_SITES) {
				this.sites.clear();
			}
			this.sites.put(key, site);
		}
		return site.orElse(null);
	}

	@Nullable
	private Atoll find(int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount) {
			return null;
		}
		float radius = MIN_RADIUS + random.nextFloat() * random.nextFloat() * (MAX_RADIUS - MIN_RADIUS);
		// all of it in this square
		float free = CELL - 2.0F * REACH;
		float x = cellX * CELL + REACH + random.nextFloat() * free, z = cellZ * CELL + REACH + random.nextFloat() * free;
		float[] passes = new float[3 * (1 + random.nextInt(3))];
		for (int i = 0; i < passes.length; i += 3) {
			float angle = random.nextFloat() * NoiseUtil.PI2;
			passes[i] = NoiseUtil.cos(angle);
			passes[i + 1] = NoiseUtil.sin(angle);
			passes[i + 2] = 3.0F + random.nextFloat() * 6.0F;
		}
		Atoll atoll = new Atoll(x, z, radius, 13.0F + random.nextFloat() * 10.0F, 7.0F + radius * 0.05F, random.nextInt(3) == 0, passes);
		// the open sea all around, in a warm climate all over
		Cell cell = new Cell();
		for (int i = 0; i < 9; i++) {
			float angle = i * NoiseUtil.PI2 / 8.0F, reach = i == 8 ? 0.0F : radius * (1.0F + WAVES);
			if (!this.isWarmSea(cell, x + NoiseUtil.cos(angle) * reach, z + NoiseUtil.sin(angle) * reach)) {
				return null;
			}
		}
		return atoll;
	}

	private boolean isWarmSea(Cell cell, float x, float z) {
		x /= this.frequency;
		z /= this.frequency;
		if (this.continent.getEdgeValue(x, z) > 0.0F) {
			return false;
		}
		cell.reset();
		cell.terrain = TerrainType.DEEP_OCEAN;
		this.climate.biomeNoise().apply(cell, x, z, x, z, false);
		return cell.temperature >= Temperature.LEVEL_4.min();
	}
}
