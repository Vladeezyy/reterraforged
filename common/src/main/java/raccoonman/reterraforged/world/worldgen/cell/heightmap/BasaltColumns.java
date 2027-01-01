package raccoonman.reterraforged.world.worldgen.cell.heightmap;

import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Filterable;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

/**
 * Fields of basalt columns: six-sided pillars side by side, each with a flat top of its own height. They stand on the slopes
 * of volcanoes and, as causeways into the sea, on the coasts beside them. The heights are in the ground (a tile's filter,
 * after the erosion), the basalt comes from VolcanoFeature. The world is a grid with at most one field to a square.
 */
public final class BasaltColumns {
	private static final int CELL = 128;
	private static final float MIN_RADIUS = 13.0F, MAX_RADIUS = 27.0F;
	// a field's ragged edge
	private static final float REACH = MAX_RADIUS * 1.15F + 4.0F;
	private static final int TRIES = 14;
	// how far from a volcano a coast still has them
	private static final int VOLCANO_STEP = 64, VOLCANO_STEPS = 3;
	private static final int MAX_SITES = 1 << 13;
	private static final float MAX_ZOOM = 2.0F;
	private static final float ROW = 0.8660254F;

	private final Levels levels;
	private final int seed;
	private final float amount;
	private final ConcurrentHashMap<Long, Optional<Field>> sites = new ConcurrentHashMap<>();

	/** spacing: blocks between the middles of two columns; lift: how far the middle of the field rises above the ground */
	public record Field(int x, int z, float radius, float spacing, float lift, boolean shore, int seed) {
	}

	/** The column a place belongs to: its middle and a hash of its own; out: outside the field */
	public static final class Column {
		public float x, z;
		public int hash;
		public boolean out;
		float dome;
	}

	private BasaltColumns(Levels levels, int seed, float amount) {
		this.levels = levels;
		this.seed = seed;
		this.amount = amount;
	}

	/** Null: none */
	@Nullable
	public static BasaltColumns make(Levels levels, int seed, float amount) {
		return amount > 0.0F ? new BasaltColumns(levels, seed + 18143, Math.min(1.0F, amount)) : null;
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
	public Field nearest(Heightmap heightmap, int x, int z, int radius, java.util.function.BooleanSupplier stopped) {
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

	/** The column a place of the field is in */
	public static void column(Field field, float x, float z, Column column) {
		float spacing = field.spacing, row = spacing * ROW;
		float dx = x - field.x, dz = z - field.z;
		int j0 = NoiseUtil.floor(dz / row);
		float best = Float.MAX_VALUE;
		for (int j = j0; j <= j0 + 1; j++) {
			float shift = (j & 1) * 0.5F;
			int i = NoiseUtil.floor(dx / spacing - shift + 0.5F);
			float cx = (i + shift) * spacing, cz = j * row;
			float distance = (dx - cx) * (dx - cx) + (dz - cz) * (dz - cz);
			if (distance < best) {
				best = distance;
				column.x = cx + field.x;
				column.z = cz + field.z;
				column.hash = LavaFlows.hash(field.seed, i, j);
			}
		}
		dx = column.x - field.x;
		dz = column.z - field.z;
		float out = NoiseUtil.sqrt(dx * dx + dz * dz) / (field.radius * (0.75F + 0.4F * ((column.hash >>> 20) / 4096.0F)));
		column.out = out >= 1.0F;
		column.dome = 1.0F - out * out;
	}

	/** Whether the area can have a part of the field */
	public static boolean reaches(Field field, float minX, float minZ, float maxX, float maxZ) {
		return field.x + REACH >= minX && field.x - REACH <= maxX && field.z + REACH >= minZ && field.z - REACH <= maxZ;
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
				Field field = this.at(heightmap, cellX * CELL + 1, cellZ * CELL + 1);
				if (field != null && reaches(field, x, z, x + size, z + size)) {
					this.raise(map, field, total, x, z, zoom);
				}
			}
		}
	}

	private void raise(Filterable map, Field field, int total, float x0, float z0, float zoom) {
		int minX = Math.max(0, (int) ((field.x - REACH - x0) / zoom)), maxX = Math.min(total - 1, (int) ((field.x + REACH - x0) / zoom) + 1);
		int minZ = Math.max(0, (int) ((field.z - REACH - z0) / zoom)), maxZ = Math.min(total - 1, (int) ((field.z + REACH - z0) / zoom) + 1);
		int width = maxX - minX + 1, length = maxZ - minZ + 1;
		if (width <= 0 || length <= 0) {
			return;
		}
		// the ground before: a column's top is the height at its middle
		float[] ground = new float[width * length];
		for (int j = 0; j < length; j++) {
			for (int i = 0; i < width; i++) {
				ground[j * width + i] = map.getCellRaw(minX + i, minZ + j).height / this.levels.unit;
			}
		}
		Column column = new Column();
		for (int j = 0; j < length; j++) {
			for (int i = 0; i < width; i++) {
				column(field, x0 + (minX + i) * zoom, z0 + (minZ + j) * zoom, column);
				if (column.out) {
					continue;
				}
				Cell cell = map.getCellRaw(minX + i, minZ + j);
				if (cell.terrain == TerrainType.VOLCANO_LAKE || cell.terrain == TerrainType.VOLCANO_SHORE || cell.terrain.isRiver()) {
					continue;
				}
				int middleX = Math.round((column.x - x0) / zoom) - minX, middleZ = Math.round((column.z - z0) / zoom) - minZ;
				if (middleX < 0 || middleZ < 0 || middleX >= width || middleZ >= length) {
					continue;
				}
				float base = ground[middleZ * width + middleX];
				if (field.shore) {
					// the causeway: the sea floor comes up to the water
					base = NoiseUtil.lerp(base, Math.max(base, this.levels.waterY), Math.min(1.0F, column.dome * 1.6F));
				}
				int top = NoiseUtil.floor(base + field.lift * column.dome) + Math.round((column.hash & 255) % 5 * Math.min(1.0F, 0.35F + column.dome));
				cell.height = (top + 0.5F) * this.levels.unit;
			}
		}
	}

	@Nullable
	private Field find(Heightmap heightmap, int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount) {
			return null;
		}
		boolean slopes = random.nextFloat() < 0.45F;
		float free = CELL - 2.0F * REACH - 2.0F;
		Cell cell = new Cell();
		for (int i = 0; i < TRIES; i++) {
			int x = Math.round(cellX * CELL + REACH + 1.0F + random.nextFloat() * free), z = Math.round(cellZ * CELL + REACH + 1.0F + random.nextFloat() * free);
			float y = this.ground(heightmap, cell, x, z) - this.levels.waterY;
			if (cell.terrain.isRiver() || cell.terrain.isLake() || cell.terrain.isWetland() || cell.terrain == TerrainType.VOLCANO_LAKE || cell.terrain == TerrainType.VOLCANO_SHORE) {
				continue;
			}
			boolean shore = y > -5.0F && y < 4.0F;
			if (!shore && !(slopes && y > 8.0F && cell.terrain.isVolcano() && cell.riverMask > 0.7F)) {
				continue;
			}
			if (shore ? !this.nearVolcano(heightmap, cell, x, z) : !this.slope(heightmap, cell, x, z)) {
				if (shore) {
					// as far from one as the rest of the square
					return null;
				}
				continue;
			}
			float size = random.nextFloat();
			float radius = MIN_RADIUS + (MAX_RADIUS - MIN_RADIUS) * (shore ? 0.25F + 0.75F * size : 0.55F * size);
			return new Field(x, z, radius, 3.0F + random.nextFloat() * 1.2F, shore ? 5.0F + random.nextFloat() * 6.0F : 3.0F + random.nextFloat() * 4.0F, shore, random.nextInt());
		}
		return null;
	}

	private float ground(Heightmap heightmap, Cell cell, float x, float z) {
		heightmap.applyGround(cell.reset(), x, z);
		return cell.height / this.levels.unit;
	}

	private boolean slope(Heightmap heightmap, Cell cell, int x, int z) {
		float dx = this.ground(heightmap, cell, x + 7, z) - this.ground(heightmap, cell, x - 7, z);
		float dz = this.ground(heightmap, cell, x, z + 7) - this.ground(heightmap, cell, x, z - 7);
		float slope = NoiseUtil.sqrt(dx * dx + dz * dz) / 14.0F;
		return slope > 0.2F && slope < 1.0F;
	}

	private boolean nearVolcano(Heightmap heightmap, Cell cell, int x, int z) {
		for (int ring = 1; ring <= VOLCANO_STEPS; ring++) {
			for (int i = 0; i < 8; i++) {
				float angle = i * NoiseUtil.PI2 / 8.0F;
				heightmap.applyGround(cell.reset(), x + NoiseUtil.cos(angle) * ring * VOLCANO_STEP, z + NoiseUtil.sin(angle) * ring * VOLCANO_STEP);
				if (cell.terrain.isVolcano()) {
					return true;
				}
			}
		}
		return false;
	}
}
