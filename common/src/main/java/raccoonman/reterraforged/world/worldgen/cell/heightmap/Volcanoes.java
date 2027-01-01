package raccoonman.reterraforged.world.worldgen.cell.heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Filterable;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil.Vec2f;
import raccoonman.reterraforged.world.worldgen.noise.domain.Domain;
import raccoonman.reterraforged.world.worldgen.noise.domain.Domains;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * What the volcanoes have beyond their cone: a caldera with a lake in it instead of the crater, or lava flows down the slopes
 * (LavaFlows). Each cone (VolcanoPopulator sets them on a grid of their own, not in the
 * middles of the terrain regions) is measured once, from its summit outwards; a caldera is in the ground itself
 * (Heightmap.applyRivers) and, after the erosion, once more in the tiles. VolcanoFeature puts the blocks.
 */
public final class Volcanoes {
	// the rays the cone is measured on, blocks between the places on them
	private static final int RAYS = 32;
	// the narrowest lake there is
	private static final float LEAST_LAKE = 20.0F;
	// the rays to each side the shore is smoothed over
	private static final int ROUND = 3;
	private static final float STEP = 6.0F;
	private static final float MIN_REACH = 120.0F, MAX_REACH = 560.0F;
	// the bowl's wall: how far out from the water it is still cut
	private static final float WALL = 64.0F;
	private static final float SHORE = 3.0F, WALL_SLOPE = 1.3F;
	// the outline wanders by this many blocks to each side
	private static final float WAVES = 5.0F;
	private static final int MAX_SITES = 1 << 12;
	private static final float TERRAIN_HEIGHT = 0.5F;

	private final Levels levels;
	private final int seed;
	private final int coneSeed;
	// of the cones' grid, and the blocks to a place of the terrain's noises
	private final float frequency, scale;
	private final Domain warp;
	private final float calderaLakes;
	private final float lavaFlows;
	private final float reach;
	private final Noise outline, floor;
	private final ConcurrentHashMap<Long, Optional<Volcano>> sites = new ConcurrentHashMap<>();

	/** x, z: the summit; reach: nothing of it is further away, in blocks along each axis */
	public record Volcano(float x, float z, float top, @Nullable Caldera caldera, LavaFlows.Flow[] flows, float reach) {
	}

	/**
	 * shore: the distance from the middle to the water's edge in RAYS directions; level: the Y of the water's top block; island: a
	 * cinder cone in the lake, height 0: none
	 */
	public record Caldera(float x, float z, float[] shore, float widest, int level, int depth, float islandX, float islandZ, float islandRadius, float islandHeight, long seed) {
	}

	private Volcanoes(Levels levels, int seed, RegionConfig region, float scale, float calderaLakes, float lavaFlows) {
		this.levels = levels;
		this.seed = seed;
		this.coneSeed = region.seed();
		this.scale = scale;
		this.frequency = 1.0F / (region.scale() * scale);
		this.warp = Domains.domain(region.warpX(), region.warpZ(), Noises.constant(region.warpStrength()));
		this.calderaLakes = calderaLakes;
		this.lavaFlows = lavaFlows;
		this.reach = NoiseUtil.clamp(region.scale() * scale * 0.5F, MIN_REACH, MAX_REACH);
		this.outline = Noises.simplex(seed + 1, 42, 2);
		this.floor = Noises.simplex(seed + 2, 17, 2);
	}

	/** scale: the global horizontal scale; null: nothing but their cones */
	@Nullable
	public static Volcanoes make(Levels levels, int seed, RegionConfig region, float scale, float calderaLakes, float lavaFlows) {
		return calderaLakes > 0.0F || lavaFlows > 0.0F ? new Volcanoes(levels, seed + 15739, region, scale, Math.min(1.0F, calderaLakes), Math.min(1.0F, lavaFlows)) : null;
	}

	/** The volcano whose cone a place belongs to, null: none, or only its cone */
	@Nullable
	private Volcano coneAt(Heightmap heightmap, float x, float z) {
		float px = x / this.scale, pz = z / this.scale;
		float atX = (px + this.warp.getOffsetX(px, pz, 0)) * this.scale * this.frequency, atZ = (pz + this.warp.getOffsetZ(px, pz, 0)) * this.scale * this.frequency;
		int cellX = NoiseUtil.floor(atX), cellZ = NoiseUtil.floor(atZ);
		float nearest = Float.MAX_VALUE, centerX = 0.0F, centerZ = 0.0F;
		for (int j = cellZ - 1; j <= cellZ + 1; j++) {
			for (int i = cellX - 1; i <= cellX + 1; i++) {
				Vec2f vec = NoiseUtil.cell(this.coneSeed, i, j);
				float dx = i + vec.x() - atX, dz = j + vec.y() - atZ, distance = dx * dx + dz * dz;
				if (distance < nearest) {
					nearest = distance;
					centerX = (i + vec.x()) / this.frequency;
					centerZ = (j + vec.y()) / this.frequency;
				}
			}
		}
		return this.at(heightmap, centerX, centerZ);
	}

	/** The volcano with its summit at a middle of the cones' grid, in blocks before the warp */
	@Nullable
	private Volcano at(Heightmap heightmap, float centerX, float centerZ) {
		long key = (long) Float.floatToIntBits(centerX) << 32 | Float.floatToIntBits(centerZ) & 0xFFFFFFFFL;
		Optional<Volcano> site = this.sites.get(key);
		if (site == null) {
			// a server that runs for long: emptied when full, what is needed again is worked out again, the same
			if (this.sites.size() >= MAX_SITES) {
				this.sites.clear();
			}
			// once, also when all of a tile's threads ask
			site = this.sites.computeIfAbsent(key, (k) -> Optional.ofNullable(this.find(heightmap, centerX, centerZ)));
		}
		return site.orElse(null);
	}

	/** Those with something in the area, in blocks */
	public List<Volcano> around(Heightmap heightmap, float minX, float minZ, float maxX, float maxZ) {
		List<Volcano> found = List.of();
		// a summit is warped away from its place in the grid by the warp's strength at most
		float far = this.reach + 220.0F * this.scale;
		int x1 = NoiseUtil.floor((maxX + far) * this.frequency) + 1, z1 = NoiseUtil.floor((maxZ + far) * this.frequency) + 1;
		for (int cellZ = NoiseUtil.floor((minZ - far) * this.frequency) - 1; cellZ <= z1; cellZ++) {
			for (int cellX = NoiseUtil.floor((minX - far) * this.frequency) - 1; cellX <= x1; cellX++) {
				// as VolcanoPopulator's cone has it
				Vec2f vec = NoiseUtil.cell(this.coneSeed, cellX, cellZ);
				float centerX = (cellX + vec.x()) / this.frequency, centerZ = (cellZ + vec.y()) / this.frequency;
				if (centerX < minX - far || centerX > maxX + far || centerZ < minZ - far || centerZ > maxZ + far) {
					continue;
				}
				Volcano volcano = this.at(heightmap, centerX, centerZ);
				if (volcano != null && volcano.x + volcano.reach >= minX && volcano.x - volcano.reach <= maxX && volcano.z + volcano.reach >= minZ && volcano.z - volcano.reach <= maxZ) {
					if (found.isEmpty()) {
						found = new ArrayList<>(2);
					}
					found.add(volcano);
				}
			}
		}
		return found;
	}

	/** The caldera in the ground, before the tile's filters */
	void apply(Heightmap heightmap, Cell cell, float x, float z) {
		if (this.calderaLakes <= 0.0F || !cell.terrain.isVolcano()) {
			return;
		}
		Volcano volcano = this.coneAt(heightmap, x, z);
		if (volcano != null && volcano.caldera != null) {
			this.shape(volcano.caldera, cell, x, z);
		}
	}

	/** After the erosion, which fills the bowls and washes the rims away; x, z: the block of the map's first column; zoom: blocks from a column to the next */
	public void apply(Heightmap heightmap, Filterable map, float x, float z, float zoom) {
		int total = map.getBlockSize().total();
		float size = total * zoom;
		for (Volcano volcano : this.around(heightmap, x, z, x + size, z + size)) {
			if (volcano.caldera != null) {
				Caldera caldera = volcano.caldera;
				float far = caldera.widest + WALL + WAVES;
				int minX = Math.max(0, (int) ((caldera.x - far - x) / zoom)), maxX = Math.min(total - 1, (int) ((caldera.x + far - x) / zoom) + 1);
				int minZ = Math.max(0, (int) ((caldera.z - far - z) / zoom)), maxZ = Math.min(total - 1, (int) ((caldera.z + far - z) / zoom) + 1);
				for (int j = minZ; j <= maxZ; j++) {
					for (int i = minX; i <= maxX; i++) {
						Cell cell = map.getCellRaw(i, j);
						if (cell.terrain.isVolcano()) {
							this.shape(caldera, cell, x + i * zoom, z + j * zoom);
						}
					}
				}
			}
			LavaFlows.apply(volcano.flows, this.levels, map, total, x, z, zoom);
		}
	}

	/** The Y of the water's top block in a cell of VOLCANO_LAKE */
	public int lakeLevel(Heightmap heightmap, Cell cell, float x, float z) {
		Volcano volcano = this.coneAt(heightmap, x, z);
		return volcano == null || volcano.caldera == null ? this.levels.scale(cell.height) : volcano.caldera.level;
	}

	/** The nearest one with a caldera (or with lava flows) whose summit is within the radius */
	@Nullable
	public Volcano nearest(Heightmap heightmap, int x, int z, int radius, boolean caldera, java.util.function.BooleanSupplier stopped) {
		Volcano best = null;
		double nearest = radius;
		int middleX = NoiseUtil.floor(x * this.frequency), middleZ = NoiseUtil.floor(z * this.frequency), rings = (int) (radius * this.frequency) + 2;
		for (int ring = 0; ring <= rings && !stopped.getAsBoolean(); ring++) {
			if ((ring - 3) / this.frequency > nearest) {
				break;
			}
			for (int j = -ring; j <= ring; j++) for (int i = -ring; i <= ring; i += Math.abs(j) == ring ? 1 : Math.max(1, 2 * ring)) {
				Vec2f vec = NoiseUtil.cell(this.coneSeed, middleX + i, middleZ + j);
				Volcano volcano = this.at(heightmap, (middleX + i + vec.x()) / this.frequency, (middleZ + j + vec.y()) / this.frequency);
				if (volcano == null || (caldera ? volcano.caldera == null : volcano.flows.length == 0)) {
					continue;
				}
				double distance = Math.hypot(volcano.x - x, volcano.z - z);
				if (distance < nearest) {
					nearest = distance;
					best = volcano;
				}
			}
		}
		return best;
	}

	/** For the tests: the volcanoes whose summit is within the radius, those with a caldera, those with flows, those with lava */
	public int[] census(Heightmap heightmap, int radius) {
		int[] count = new int[4];
		int cells = (int) (radius * this.frequency);
		Cell cell = new Cell();
		for (int j = -cells; j <= cells; j++) for (int i = -cells; i <= cells; i++) {
			Vec2f vec = NoiseUtil.cell(this.coneSeed, i, j);
			float centerX = (i + vec.x()) / this.frequency, centerZ = (j + vec.y()) / this.frequency;
			float[] middle = this.middle(centerX, centerZ);
			heightmap.applyPlainGround(cell.reset(), middle[0], middle[1]);
			if (!cell.terrain.isVolcano()) {
				continue;
			}
			count[0]++;
			Volcano volcano = this.at(heightmap, centerX, centerZ);
			if (volcano != null) {
				count[1] += volcano.caldera != null ? 1 : 0;
				count[2] += volcano.flows.length > 0 ? 1 : 0;
				count[3] += java.util.Arrays.stream(volcano.flows).anyMatch((flow) -> flow.live() > 0) ? 1 : 0;
			}
		}
		return count;
	}

	/** The blocks from the water's edge: negative in the lake (its island too) */
	public float fromWater(Caldera caldera, float x, float z) {
		float dx = x - caldera.x, dz = z - caldera.z;
		float distance = NoiseUtil.sqrt(dx * dx + dz * dz);
		if (distance > caldera.widest + WALL + WAVES) {
			return WALL + WAVES;
		}
		float at = (float) (Math.atan2(dz, dx) / (Math.PI * 2.0D) + 1.0D) * RAYS;
		int ray = (int) at;
		float shore = NoiseUtil.lerp(caldera.shore[ray % RAYS], caldera.shore[(ray + 1) % RAYS], at - ray);
		return distance - shore + (this.outline.compute(x, z, 0) * 2.0F - 1.0F) * WAVES;
	}

	/** The Y of the lake's bed, or of its island's ground (above the water's level) */
	public int bed(Caldera caldera, float fromWater, float x, float z) {
		return NoiseUtil.floor(this.bedHeight(caldera, fromWater, x, z));
	}

	private float bedHeight(Caldera caldera, float fromWater, float x, float z) {
		float rough = this.floor.compute(x, z, 0);
		float bed = caldera.level - 0.5F - (caldera.depth - 2.0F + rough * 3.0F) * fade(-fromWater / 16.0F);
		if (caldera.islandHeight > 0.0F) {
			float dx = x - caldera.islandX, dz = z - caldera.islandZ;
			float t = NoiseUtil.sqrt(dx * dx + dz * dz) * (0.8F + 0.4F * rough) / caldera.islandRadius;
			if (t < 1.8F) {
				// a cone with a small hollow on top
				float cone = caldera.level + caldera.islandHeight * (1.0F - t) - Math.max(0.0F, 0.22F - t) * caldera.islandHeight * 1.8F;
				bed = Math.max(bed, cone);
			}
		}
		return bed;
	}

	private void shape(Caldera caldera, Cell cell, float x, float z) {
		float from = this.fromWater(caldera, x, z);
		if (from >= WALL) {
			return;
		}
		float unit = this.levels.unit;
		if (from < 0.0F) {
			float bed = this.bedHeight(caldera, from, x, z);
			cell.height = (NoiseUtil.floor(bed) + TERRAIN_HEIGHT) * unit;
			cell.terrain = bed >= caldera.level + 1 ? TerrainType.VOLCANO_SHORE : TerrainType.VOLCANO_LAKE;
			return;
		}
		// a narrow shore, then the wall up to where it meets the cone; never below the water
		float wall = caldera.level + 1.0F + from * 0.15F + Math.max(0.0F, from - SHORE - this.floor.compute(x, z, 0) * 5.0F) * WALL_SLOPE;
		float ground = cell.height / unit;
		if (wall < ground) {
			cell.height = wall * unit;
			cell.terrain = from < 9.0F ? TerrainType.VOLCANO_SHORE : TerrainType.VOLCANO_CONE;
		} else if (from < 12.0F && ground < caldera.level + 1.0F) {
			cell.height = (caldera.level + 1.0F + TERRAIN_HEIGHT) * unit;
			cell.terrain = TerrainType.VOLCANO_SHORE;
		}
	}

	@Nullable
	private Volcano find(Heightmap heightmap, float centerX, float centerZ) {
		Random random = new Random((long) Float.floatToIntBits(centerX) * 341873128712L + (long) Float.floatToIntBits(centerZ) * 132897987541L + this.seed);
		random.nextInt();
		boolean lake = random.nextFloat() < this.calderaLakes;
		boolean lava = random.nextFloat() < this.lavaFlows;
		if (!lake && !lava) {
			return null;
		}
		float[] middle = this.middle(centerX, centerZ);
		float x = middle[0], z = middle[1];
		Cell cell = new Cell();
		heightmap.applyPlainGround(cell, x, z);
		if (!cell.terrain.isVolcano()) {
			return null;
		}
		int places = (int) (this.reach / STEP);
		float[][] heights = new float[RAYS][places];
		float top = 0.0F;
		for (int ray = 0; ray < RAYS; ray++) {
			float cos = NoiseUtil.cos(ray * NoiseUtil.PI2 / RAYS), sin = NoiseUtil.sin(ray * NoiseUtil.PI2 / RAYS);
			boolean out = false;
			for (int i = 0; i < places; i++) {
				if (!out) {
					heightmap.applyPlainGround(cell.reset(), x + cos * i * STEP, z + sin * i * STEP);
					// a river, a coast or the next region: the cone ends there
					out = !cell.terrain.isVolcano() || cell.riverMask < 0.7F;
				}
				heights[ray][i] = out ? 0.0F : cell.height / this.levels.unit;
			}
			top = Math.max(top, heights[ray][crest(heights[ray], this.levels.waterLevel)]);
		}
		if (lake) {
			Caldera caldera = this.caldera(heights, places, x, z, top, random);
			if (caldera != null) {
				return new Volcano(x, z, top, caldera, LavaFlows.NONE, caldera.widest + WALL + WAVES);
			}
		}
		LavaFlows.Flow[] flows = lava ? LavaFlows.trace(heightmap, this.levels, heights, STEP, x, z, this.reach, random) : LavaFlows.NONE;
		if (flows.length == 0) {
			return null;
		}
		float far = 0.0F;
		for (LavaFlows.Flow flow : flows) {
			far = Math.max(far, Math.max(Math.max(x - flow.minX(), flow.maxX() - x), Math.max(z - flow.minZ(), flow.maxZ() - z)));
		}
		return new Volcano(x, z, top, null, flows, far);
	}

	// the lake as wide as the cone is at the rim's height: the highest rim that leaves room for it,
	// or the one with the most room
	@Nullable
	private Caldera caldera(float[][] heights, int places, float x, float z, float top, Random random) {
		float foot = this.levels.waterLevel;
		float wanted = 30.0F + random.nextFloat() * 26.0F;
		int drop = 9 + random.nextInt(6);
		float wall = SHORE + drop / WALL_SLOPE + WAVES;
		float[] radius = null;
		float rim = 0.0F, narrowest = LEAST_LAKE;
		for (float part = 0.84F; part > 0.4F; part -= 0.04F) {
			float height = foot + (top - foot) * part;
			if (height - drop < foot + 8.0F) {
				break;
			}
			float[] wide = new float[RAYS];
			float least = Float.MAX_VALUE;
			for (int ray = 0; ray < RAYS; ray++) {
				float[] line = heights[ray];
				int crest = crest(line, foot), i = crest;
				while (i < places && line[i] >= height) {
					i++;
				}
				wide[ray] = i == crest || i == places ? 0.0F : line[i] <= 0.0F ? (i - 1) * STEP : (i - 1 + (line[i - 1] - height) / (line[i - 1] - line[i])) * STEP;
				least = Math.min(least, wide[ray] - wall);
			}
			if (least > narrowest) {
				narrowest = least;
				radius = wide;
				rim = height;
			}
			if (least >= wanted) {
				break;
			}
		}
		if (radius == null) {
			return null;
		}
		// round, and no wider than the cone anywhere: the least of the rays beside, then their mean
		float[] least = new float[RAYS], shore = new float[RAYS];
		float widest = 0.0F;
		for (int ray = 0; ray < RAYS; ray++) {
			least[ray] = Math.min(radius[ray] - wall, narrowest * 1.5F);
			for (int side = 1; side <= ROUND; side++) {
				least[ray] = Math.min(least[ray], Math.min(radius[(ray + side) % RAYS], radius[(ray + RAYS - side) % RAYS]) - wall);
			}
		}
		for (int ray = 0; ray < RAYS; ray++) {
			for (int side = -ROUND; side <= ROUND; side++) {
				shore[ray] += least[(ray + RAYS + side) % RAYS] / (2 * ROUND + 1);
			}
			widest = Math.max(widest, shore[ray]);
		}
		float islandRadius = 0.0F, islandHeight = 0.0F, angle = random.nextFloat() * NoiseUtil.PI2, off = narrowest * 0.35F * random.nextFloat();
		if (random.nextFloat() < 0.45F) {
			islandRadius = narrowest * (0.22F + random.nextFloat() * 0.16F);
			islandHeight = islandRadius * (0.6F + random.nextFloat() * 0.3F);
		}
		return new Caldera(x, z, shore, widest, NoiseUtil.floor(rim) - drop, 7 + random.nextInt(8), x + NoiseUtil.cos(angle) * off, z + NoiseUtil.sin(angle) * off, islandRadius, islandHeight, random.nextLong());
	}

	// the place of the rim on a ray: the highest before the ground falls by a third, what comes after is another cone
	static int crest(float[] line, float foot) {
		int crest = 0;
		for (int i = 1; i < line.length && line[i] > line[crest] - (line[crest] - foot) * 0.35F; i++) {
			if (line[i] > line[crest]) {
				crest = i;
			}
		}
		return crest;
	}

	// the place the warp moves to the middle in the grid: the summit
	private float[] middle(float centerX, float centerZ) {
		centerX /= this.scale;
		centerZ /= this.scale;
		float bestX = centerX, bestZ = centerZ, best = Float.MAX_VALUE;
		float fromX = centerX, fromZ = centerZ;
		for (float step = 25.0F, side = 225.0F; step > 0.5F; side = step * 1.5F, step /= 4.0F) {
			for (float dz = -side; dz <= side; dz += step) {
				for (float dx = -side; dx <= side; dx += step) {
					float x = fromX + dx, z = fromZ + dz;
					float ox = x + this.warp.getOffsetX(x, z, 0) - centerX, oz = z + this.warp.getOffsetZ(x, z, 0) - centerZ;
					float distance = ox * ox + oz * oz;
					if (distance < best) {
						best = distance;
						bestX = x;
						bestZ = z;
					}
				}
			}
			fromX = bestX;
			fromZ = bestZ;
		}
		return new float[] {bestX * this.scale, bestZ * this.scale};
	}

	static float fade(float value) {
		float t = NoiseUtil.clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}
