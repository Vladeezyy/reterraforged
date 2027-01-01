package raccoonman.reterraforged.world.worldgen.rock;

import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.ITerrain;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainCategory;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Filterable;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

/**
 * Fields of tilted strata: beds of rock that were pushed up and broke, one sharp ridge behind the other. Each rises gently on
 * the side its beds dip to and falls off as a cliff on the other, and is cut into teeth along its length. The heights are in the
 * ground (a tile's filter, after the erosion), the bare rock comes from RocksFeature. The world is a grid with at most one field
 * to a square.
 */
public final class TiltedStrata {
	private static final int CELL = 416;
	private static final float MIN_LONG = 95.0F, MAX_LONG = 185.0F;
	private static final float REACH = MAX_LONG + 4.0F;
	private static final int TRIES = 5, MAX_SITES = 1 << 12;
	private static final float MAX_ZOOM = 4.0F;
	// blocks between the lowest and the highest ground under a field: on hills the ridges are lost
	private static final int MAX_RELIEF = 22;
	// the part of a ridge's width that rises
	private static final float CREST = 0.84F;

	private final Levels levels;
	private final int seed;
	private final float amount;
	private final ConcurrentHashMap<Long, Optional<Field>> sites = new ConcurrentHashMap<>();

	/** along, across: how far it goes along its ridges and across them; spacing: from one ridge to the next; height: of the ridges */
	public record Field(int x, int z, float along, float across, float cos, float sin, float spacing, float height, int seed) {
	}

	/** What a place of a field has: how much higher the ground is, where on its ridge it is (0 the foot, CREST the crest, 1 the
	 *  foot of the cliff) and the height of the bed it is in */
	public static final class Ridge {
		public float rise, place, slope;
		public int index;

		public boolean cliff() {
			return this.place > CREST - 0.03F;
		}
	}

	private TiltedStrata(Levels levels, int seed, float amount) {
		this.levels = levels;
		this.seed = seed;
		this.amount = amount;
	}

	/** Null: none */
	@Nullable
	static TiltedStrata make(Levels levels, int seed, float amount) {
		return amount > 0.0F ? new TiltedStrata(levels, seed + 27_511, Math.min(1.0F, amount)) : null;
	}

	/** The one field whose square has the place, null: none */
	@Nullable
	public Field at(Heightmap heightmap, float x, float z) {
		int cellX = NoiseUtil.floor(x / CELL), cellZ = NoiseUtil.floor(z / CELL);
		long key = (long) cellX << 32 | cellZ & 0xFFFFFFFFL;
		Optional<Field> site = this.sites.get(key);
		if (site == null) {
			site = Optional.ofNullable(this.find(heightmap, cellX, cellZ));
			if (this.sites.size() >= MAX_SITES) {
				this.sites.clear();
			}
			this.sites.put(key, site);
		}
		return site.orElse(null);
	}

	/** The nearest one within the radius */
	@Nullable
	public Field nearest(Heightmap heightmap, int x, int z, int radius, BooleanSupplier stopped) {
		Field best = null;
		double nearest = radius;
		for (int ring = 0; ring <= radius / CELL + 1 && (ring - 1) * CELL <= nearest && !stopped.getAsBoolean(); ring++) {
			for (int j = -ring; j <= ring; j++) for (int i = -ring; i <= ring; i += Math.abs(j) == ring ? 1 : Math.max(1, 2 * ring)) {
				Field field = this.at(heightmap, x + i * CELL, z + j * CELL);
				double distance = field == null ? Double.MAX_VALUE : Math.hypot(field.x - x, field.z - z);
				if (distance < nearest) {
					nearest = distance;
					best = field;
				}
			}
		}
		return best;
	}

	public static boolean reaches(Field field, float minX, float minZ, float maxX, float maxZ) {
		return field.x + REACH >= minX && field.x - REACH <= maxX && field.z + REACH >= minZ && field.z - REACH <= maxZ;
	}

	/** riverMask: the cell's, no ridge stands in a valley. False: nothing there */
	public static boolean ridge(Field field, float x, float z, float riverMask, Ridge ridge) {
		float dx = x - field.x, dz = z - field.z;
		float u = dx * field.cos + dz * field.sin, v = dz * field.cos - dx * field.sin;
		float in = 1.0F - u * u / (field.across * field.across) - v * v / (field.along * field.along);
		if (in <= 0.0F || riverMask < 0.5F) {
			return false;
		}
		float edge = fade((in * 2.2F + (SeaStack.value(field.seed + 1, x / 24.0F, 0.0F, z / 24.0F) - 0.5F) * 0.7F) * 0.8F) * fade((riverMask - 0.5F) / 0.3F);
		float bent = u / field.spacing + (SeaStack.value(field.seed + 2, v / 70.0F, 0.0F, u / 190.0F) - 0.5F) * 2.4F;
		int index = NoiseUtil.floor(bent);
		float place = bent - index;
		// teeth: gaps along the ridge, others in the next one
		float tooth = fade((SeaStack.value(field.seed + 3 + index * 17, v / (field.spacing * 0.75F), 0.0F, 0.0F) - 0.22F) * 2.4F);
		float high = field.height * (0.6F + 0.5F * SeaStack.unit(SeaStack.hash(field.seed + 4, index, 0))) * edge * tooth;
		ridge.index = index;
		ridge.place = place;
		ridge.slope = field.height / (CREST * field.spacing);
		ridge.rise = high * (place < CREST ? (float) Math.pow(place / CREST, 1.25F) : (1.0F - place) / (1.0F - CREST));
		return ridge.rise > 0.0F;
	}

	/** x, z: the block of the map's first column; zoom: blocks from a column to the next */
	public void apply(Heightmap heightmap, Filterable map, float x, float z, float zoom) {
		if (zoom > MAX_ZOOM) {
			return;
		}
		int total = map.getBlockSize().total();
		float size = total * zoom;
		Ridge ridge = new Ridge();
		for (int cellZ = NoiseUtil.floor(z / CELL); cellZ * CELL < z + size; cellZ++) {
			for (int cellX = NoiseUtil.floor(x / CELL); cellX * CELL < x + size; cellX++) {
				Field field = this.at(heightmap, cellX * CELL + 1, cellZ * CELL + 1);
				if (field == null || !reaches(field, x, z, x + size, z + size)) {
					continue;
				}
				int minX = Math.max(0, (int) ((field.x - REACH - x) / zoom)), maxX = Math.min(total - 1, (int) ((field.x + REACH - x) / zoom) + 1);
				int minZ = Math.max(0, (int) ((field.z - REACH - z) / zoom)), maxZ = Math.min(total - 1, (int) ((field.z + REACH - z) / zoom) + 1);
				for (int j = minZ; j <= maxZ; j++) {
					for (int i = minX; i <= maxX; i++) {
						Cell cell = map.getCellRaw(i, j);
						if (isLand(cell, this.levels) && ridge(field, x + i * zoom, z + j * zoom, cell.riverMask, ridge)) {
							// it comes up slowly behind a beach
							cell.height += ridge.rise * fade((cell.height - this.levels.water(1)) / (5.0F * this.levels.unit)) * this.levels.unit;
						}
					}
				}
			}
		}
	}

	static boolean isLand(Cell cell, Levels levels) {
		return cell.height > levels.water(1) && !cell.terrain.isRiver() && !cell.terrain.isLake() && !cell.terrain.isWetland() && !cell.terrain.isVolcano();
	}

	@Nullable
	private Field find(Heightmap heightmap, int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount * 0.6F) {
			return null;
		}
		float free = CELL - 2.0F * REACH - 2.0F;
		Cell cell = new Cell();
		for (int i = 0; i < TRIES; i++) {
			int x = Math.round(cellX * CELL + REACH + 1.0F + random.nextFloat() * free), z = Math.round(cellZ * CELL + REACH + 1.0F + random.nextFloat() * free);
			float along = MIN_LONG + random.nextFloat() * (MAX_LONG - MIN_LONG), across = along * (0.5F + random.nextFloat() * 0.3F);
			heightmap.applyColumn(cell.reset(), x, z, true);
			if (!fits(cell.biome) || !this.stands(heightmap, cell, x, z, across)) {
				continue;
			}
			// the beds of a region dip the same way, more or less
			float dip = SeaStack.value(this.seed + 5, x / 2400.0F, 0.0F, z / 2400.0F) * 2.0F * NoiseUtil.PI2 + (random.nextFloat() - 0.5F) * 0.6F;
			float spacing = 24.0F + random.nextFloat() * 18.0F;
			return new Field(x, z, along, across, NoiseUtil.cos(dip), NoiseUtil.sin(dip), spacing, spacing * (0.32F + random.nextFloat() * 0.2F), random.nextInt());
		}
		return null;
	}

	private static boolean fits(BiomeType biome) {
		return biome != BiomeType.TROPICAL_RAINFOREST && biome != BiomeType.TEMPERATE_RAINFOREST && biome != BiomeType.TEMPERATE_FOREST;
	}

	private boolean stands(Heightmap heightmap, Cell cell, int x, int z, float across) {
		int good = 0;
		float lowest = Float.MAX_VALUE, highest = -Float.MAX_VALUE;
		for (int i = 0; i < 13; i++) {
			float angle = i * NoiseUtil.PI2 / 6.0F, reach = i == 0 ? 0.0F : i < 7 ? across * 0.5F : across * 0.95F;
			heightmap.applyGroundColumn(cell.reset(), x + Math.round(NoiseUtil.cos(angle) * reach), z + Math.round(NoiseUtil.sin(angle) * reach));
			ITerrain category = cell.terrain.getCategory();
			boolean low = (category == TerrainCategory.FLATLAND || category == TerrainCategory.LOWLAND) && !cell.terrain.isMountain();
			if (low && isLand(cell, this.levels) && cell.riverMask > 0.7F) {
				good++;
				lowest = Math.min(lowest, cell.height);
				highest = Math.max(highest, cell.height);
			} else if (i == 0) {
				return false;
			}
		}
		return good >= 11 && highest - lowest <= MAX_RELIEF * this.levels.unit && !RockFormations.nearOasis(heightmap, x, z, REACH);
	}

	private static float fade(float value) {
		float t = NoiseUtil.clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}
