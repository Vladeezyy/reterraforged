package raccoonman.reterraforged.world.worldgen.cell.terrain.populator;

import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings.ControlPoints;
import raccoonman.reterraforged.world.worldgen.biome.Erosion;
import raccoonman.reterraforged.world.worldgen.biome.Weirdness;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.continent.Continent;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * Lone islands out in the open sea, each of one of three kinds: a table of rock with sheer walls around a hidden valley; the
 * broken ring of a drowned volcano around a deep bay, with a young cone in it; a shoal with a crowd of steep towers. The sea is a
 * grid with at most one to a square, which has all of it, so a column asks for one place.
 */
public final class FarIslands {
	public enum Kind {
		TABLE, RING, TOWERS
	}

	private static final int CELL = 2200;
	private static final float MIN_RADIUS = 78.0F, MAX_RADIUS = 150.0F, SLOPE = 90.0F;
	// the outline's waves: at most this much wider or narrower than the radius
	private static final float WAVES = 0.2F;
	private static final float REACH = MAX_RADIUS * (1.0F + WAVES) + SLOPE;
	private static final int TRIES = 4, MAX_SITES = 1 << 12;

	private final Continent continent;
	@Nullable
	private final Atolls atolls;
	private final ControlPoints controlPoints;
	private final int seed;
	private final float amount, water, unit, frequency;
	private final Noise outline, swell, crag;
	private final ConcurrentHashMap<Long, Optional<Island>> sites = new ConcurrentHashMap<>();

	/** towers: x, z, radius and height of each; way: where the ring is open and the table has its landing place */
	public record Island(Kind kind, float x, float z, float radius, float height, float wayX, float wayZ, float[] towers) {
	}

	private FarIslands(Continent continent, @Nullable Atolls atolls, Levels levels, ControlPoints controlPoints, int seed, float amount, float frequency) {
		this.continent = continent;
		this.atolls = atolls;
		this.controlPoints = controlPoints;
		this.seed = seed;
		this.amount = amount;
		this.water = levels.water;
		this.unit = levels.unit;
		this.frequency = frequency;
		this.outline = Noises.simplex(seed + 1, 84, 3);
		this.swell = Noises.simplex(seed + 2, 52, 2);
		this.crag = Noises.simplex(seed + 3, 13, 2);
	}

	/** frequency: the terrain's (Heightmap.terrainFrequency), the places given to apply are scaled by it. Null: none */
	@Nullable
	public static FarIslands make(Continent continent, @Nullable Atolls atolls, Levels levels, ControlPoints controlPoints, int seed, float amount, float frequency) {
		return amount > 0.0F ? new FarIslands(continent, atolls, levels, controlPoints, seed + 33_857, Math.min(amount, 1.0F), frequency) : null;
	}

	/** On the cell of the deep sea: its height, and the terrain on the shelf, the beaches and the land */
	void apply(Cell cell, float x, float z) {
		Island island = this.at(NoiseUtil.floor(x / CELL), NoiseUtil.floor(z / CELL));
		if (island == null) {
			return;
		}
		float dx = x - island.x, dz = z - island.z, distance = NoiseUtil.sqrt(dx * dx + dz * dz);
		if (distance > REACH) {
			return;
		}
		// from the edge of the shelf, positive inside
		float in = island.radius * (1.0F - WAVES + 2.0F * WAVES * this.outline.compute(x, z, 0)) - distance;
		if (in <= -SLOPE) {
			return;
		}
		if (in <= 0.0F) {
			float t = 1.0F + in / SLOPE, height = NoiseUtil.lerp(cell.height, this.water - 9.0F * this.unit, t * t * t);
			cell.height = Math.max(cell.height, height);
			if (in > -SLOPE * 0.2F) {
				cell.terrain = TerrainType.SHALLOW_OCEAN;
			}
			return;
		}
		float crag = this.crag.compute(x, z, 0), swell = this.swell.compute(x, z, 0);
		// how far to the open side, 1 to -1
		float facing = distance < 0.01F ? 0.0F : (dx * island.wayX + dz * island.wayZ) / distance;
		float above = switch (island.kind) {
			case TABLE -> table(island, in, facing, crag, swell);
			case RING -> ring(island, in, distance, facing, crag, swell);
			case TOWERS -> towers(island, x, z, in, crag, swell);
		};
		cell.height = Math.max(cell.height, this.water + above * this.unit);
		if (above <= 0.0F) {
			cell.terrain = TerrainType.SHALLOW_OCEAN;
			if (above > -Atolls.EDGE) {
				cell.continentEdge = Math.max(cell.continentEdge, NoiseUtil.lerp(this.controlPoints.shallowOcean, this.controlPoints.beach, 0.5F));
			}
		} else if (above < 3.2F) {
			cell.terrain = TerrainType.ISLAND_BEACH;
			cell.continentEdge = Math.max(cell.continentEdge, NoiseUtil.lerp(this.controlPoints.shallowOcean, this.controlPoints.beach, 0.5F));
		} else {
			cell.terrain = TerrainType.ISLAND;
			cell.continentEdge = Math.max(cell.continentEdge, this.controlPoints.inland);
			cell.erosion = Erosion.LEVEL_4.mid();
			cell.weirdness = Weirdness.MID_SLICE_NORMAL_DESCENDING.mid();
		}
	}

	// the sea floor of the shelf, blocks above the sea
	private static float shelf(float in, float swell) {
		return -8.0F + 4.0F * fade(in / 24.0F) + 2.0F * (swell - 0.5F);
	}

	// walls with a step and notches, a rim, and the valley lower than it; on one side a beach and a way up
	private static float table(Island island, float in, float facing, float crag, float swell) {
		float landing = fade((facing - 0.86F) / 0.1F), foot = 20.0F + 7.0F * (swell - 0.5F), wall = in - foot + (crag - 0.5F) * 7.0F;
		float beach = -8.0F + 10.0F * fade(in / foot);
		if (wall <= 0.0F) {
			return beach;
		}
		float rim = island.height * (0.88F + 0.24F * swell), step = rim * (0.4F + 0.2F * crag);
		float cliff = 2.0F + (step - 2.0F) * fade(wall / 4.0F) + (rim - step) * fade((wall - 8.0F) / 5.0F);
		float ramp = 2.0F + rim * 0.55F * fade(wall / (island.radius * 0.6F));
		float top = NoiseUtil.lerp(cliff, Math.min(cliff, ramp), landing);
		float valley = island.height * 0.3F + 9.0F * (swell - 0.5F) + 3.0F * crag;
		return NoiseUtil.lerp(top, Math.min(top, valley), fade((wall - 24.0F) / 26.0F));
	}

	// long slopes outside, walls inside, open to the sea on one side
	private static float ring(Island island, float in, float distance, float facing, float crag, float swell) {
		float bay = island.radius * 0.44F + (swell - 0.5F) * 10.0F, open = fade((facing - 0.55F) / 0.28F);
		float crest = island.height * (0.7F + 0.5F * swell) * (1.0F - open);
		float out = distance - bay + (crag - 0.5F) * 6.0F;
		if (out > 0.0F) {
			float width = Math.max(20.0F, in + out - 16.0F), up = fade((in - 16.0F) / width);
			float ground = -6.0F + 8.0F * fade(in / 16.0F) * (1.0F - open) + crest * up + 3.0F * (crag - 0.5F) * up;
			// the wall to the bay
			return NoiseUtil.lerp(-3.0F, ground, fade(out / 6.0F));
		}
		float floor = -3.0F - 17.0F * fade(-out / 16.0F);
		// the young cone
		float cone = 11.0F + island.height * 0.12F - distance * (0.75F + 0.3F * crag) + (distance < 4.0F ? distance - 4.0F : 0.0F);
		return Math.max(floor, cone);
	}

	private static float towers(Island island, float x, float z, float in, float crag, float swell) {
		float ground = shelf(in, swell);
		for (int i = 0; i < island.towers.length; i += 4) {
			float dx = x - island.towers[i], dz = z - island.towers[i + 1], radius = island.towers[i + 2];
			float square = dx * dx + dz * dz;
			if (square > (radius + 14.0F) * (radius + 14.0F)) {
				continue;
			}
			float t = radius + (crag - 0.5F) * 5.0F - NoiseUtil.sqrt(square);
			if (t > 0.0F) {
				// a wall that leans back a little, a round top
				float round = Math.min(1.0F, t / radius);
				ground = Math.max(ground, 2.0F + (island.towers[i + 3] - 2.0F) * (0.72F * fade(t / 3.5F) + 0.28F * NoiseUtil.sqrt(round)));
			} else {
				// sand at the foot of some
				ground = Math.max(ground, (swell > 0.55F ? 2.4F : 0.0F) + t * 0.45F);
			}
		}
		return ground;
	}

	@Nullable
	private Island at(int cellX, int cellZ) {
		long key = (long) cellX << 32 | cellZ & 0xFFFFFFFFL;
		Optional<Island> site = this.sites.get(key);
		if (site == null) {
			// a server that runs for long: emptied when full, what is needed again is worked out again, the same
			if (this.sites.size() >= MAX_SITES) {
				this.sites.clear();
			}
			site = this.sites.computeIfAbsent(key, (k) -> Optional.ofNullable(this.find(cellX, cellZ)));
		}
		return site.orElse(null);
	}

	/** The nearest one within a radius, its places in blocks; kind: null, any */
	@Nullable
	public Island nearest(int x, int z, int radius, @Nullable Kind kind, BooleanSupplier stopped) {
		Island best = null;
		double nearest = radius;
		float cell = CELL / this.frequency;
		int cellX = NoiseUtil.floor(x / cell), cellZ = NoiseUtil.floor(z / cell);
		for (int ring = 0; (ring - 1) * cell <= nearest && !stopped.getAsBoolean(); ring++) {
			for (int j = -ring; j <= ring; j++) for (int i = -ring; i <= ring; i += Math.abs(j) == ring ? 1 : Math.max(1, 2 * ring)) {
				Island island = this.at(cellX + i, cellZ + j);
				if (island == null || kind != null && island.kind != kind) {
					continue;
				}
				double distance = Math.hypot(island.x / this.frequency - x, island.z / this.frequency - z);
				if (distance < nearest) {
					nearest = distance;
					best = new Island(island.kind, island.x / this.frequency, island.z / this.frequency, island.radius / this.frequency, island.height, island.wayX, island.wayZ, island.towers);
				}
			}
		}
		return best;
	}

	@Nullable
	private Island find(int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount) {
			return null;
		}
		Kind kind = Kind.values()[random.nextInt(3)];
		float size = random.nextFloat(), radius = MIN_RADIUS + size * (MAX_RADIUS - MIN_RADIUS), free = CELL - 2.0F * REACH;
		float way = random.nextFloat() * NoiseUtil.PI2;
		for (int i = 0; i < TRIES; i++) {
			float x = cellX * (float) CELL + REACH + random.nextFloat() * free, z = cellZ * (float) CELL + REACH + random.nextFloat() * free;
			if (!this.isOpenSea(x, z, radius)) {
				continue;
			}
			float height = switch (kind) {
				case TABLE -> 42.0F + 20.0F * size + random.nextFloat() * 22.0F;
				case RING -> 34.0F + 22.0F * size + random.nextFloat() * 16.0F;
				case TOWERS -> 30.0F + 30.0F * random.nextFloat();
			};
			return new Island(kind, x, z, radius, height, NoiseUtil.cos(way), NoiseUtil.sin(way), kind == Kind.TOWERS ? towers(random, x, z, radius, height) : new float[0]);
		}
		return null;
	}

	private static float[] towers(Random random, float x, float z, float radius, float height) {
		float[] towers = new float[4 * (12 + random.nextInt(14))];
		int made = 0;
		for (int i = 0; i < 160 && made < towers.length; i++) {
			float size = random.nextFloat() * random.nextFloat(), wide = 6.0F + 11.0F * size;
			float angle = random.nextFloat() * NoiseUtil.PI2, away = NoiseUtil.sqrt(random.nextFloat()) * (radius * (1.0F - WAVES) - wide - 8.0F);
			float px = x + NoiseUtil.cos(angle) * away, pz = z + NoiseUtil.sin(angle) * away;
			boolean free = true;
			for (int j = 0; j < made && free; j += 4) {
				// now and then two grow together
				free = Math.hypot(px - towers[j], pz - towers[j + 1]) > (wide + towers[j + 2]) * (random.nextInt(5) == 0 ? 0.7F : 1.15F);
			}
			if (free) {
				towers[made] = px;
				towers[made + 1] = pz;
				towers[made + 2] = wide;
				towers[made + 3] = height * (0.35F + 0.45F * size + 0.4F * random.nextFloat());
				made += 4;
			}
		}
		return java.util.Arrays.copyOf(towers, made);
	}

	private boolean isOpenSea(float x, float z, float radius) {
		for (int i = 0; i < 17; i++) {
			float angle = i * NoiseUtil.PI2 / 8.0F, reach = i == 0 ? 0.0F : i < 9 ? radius * 0.7F : radius * (1.0F + WAVES) + 20.0F;
			if (this.continent.getEdgeValue((x + NoiseUtil.cos(angle) * reach) / this.frequency, (z + NoiseUtil.sin(angle) * reach) / this.frequency) > 0.0F) {
				return false;
			}
		}
		return this.atolls == null || !this.atolls.isNear(x, z, REACH);
	}

	private static float fade(float value) {
		return SeaFloorPopulator.fade(value);
	}
}
