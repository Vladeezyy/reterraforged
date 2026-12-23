package raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.biome.Erosion;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.biome.Weirdness;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.ITerrain;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainCategory;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;
import raccoonman.reterraforged.world.worldgen.util.Seed;

/**
 * The ground of the deserts: dunes on their flat land (#65) and rivers without water (#66). A filter after the erosion,
 * which would wash the dunes away, and before the shores. Both fade out over some 50 blocks at the edge of their land:
 * the terrain and the climate are asked every 8 blocks in and around the tile, at the same places for every tile, so
 * neighbouring tiles agree. Tiles without a desert stop at the first look.
 */
public final class DesertGround {
	// the blocks between two places asked, and how many places the fade looks around, twice
	private static final int STEP = 8;
	private static final int BLUR = 3;
	// a dune is this many times as long, from trough to trough, as high
	static final float LENGTH = 9.0F;
	// the part of a dune's length the wind blows up
	static final float CREST = 0.7F;
	// coarser maps (the preset screen's) have no dunes: narrower than a few points, they would be specks
	private static final float MAX_DUNE_ZOOM = 6.0F;

	private final Levels levels;
	private final float dunes, dryRivers;
	private final int duneHeight;
	// the control points of the coast and of the land behind it (cell.continentEdge)
	private final float coast, inland;
	private final float length, windX, windZ;
	private final Noise bend, ripple, size, duneLand, dryLand;
	private final Heightmap heightmap;

	private DesertGround(GeneratorContext context, Heightmap heightmap, MiscellaneousSettings settings) {
		this.heightmap = heightmap;
		this.levels = context.levels;
		this.dunes = NoiseUtil.clamp(settings.dunes, 0.0F, 1.0F);
		this.dryRivers = NoiseUtil.clamp(settings.dryRivers, 0.0F, 1.0F);
		this.duneHeight = settings.duneHeight;
		this.coast = heightmap.controlPoints().coast;
		this.inland = Math.max(heightmap.controlPoints().inland, this.coast + 0.01F);
		this.length = this.duneHeight * LENGTH;
		// seeds of its own, so all other noises keep theirs
		Seed seed = context.seed.offset(6571);
		float wind = (seed.next() & 1023) / 1024.0F * NoiseUtil.PI2;
		this.windX = NoiseUtil.cos(wind);
		this.windZ = NoiseUtil.sin(wind);
		this.bend = Noises.perlin2(seed.next(), Math.round(this.length * 4.0F), 1);
		this.ripple = Noises.perlin2(seed.next(), Math.round(this.length * 0.9F), 1);
		this.size = Noises.perlin2(seed.next(), Math.round(this.length * 1.7F), 1);
		this.duneLand = Noises.simplex(seed.next(), 700, 1);
		this.dryLand = Noises.simplex(seed.next(), 1600, 1);
	}

	/** null: neither is on */
	@Nullable
	public static DesertGround make(GeneratorContext context, Heightmap heightmap) {
		MiscellaneousSettings settings = context.preset.miscellaneous();
		return settings.dunes > 0.0F || settings.dryRivers > 0.0F ? new DesertGround(context, heightmap, settings) : null;
	}

	/** x, z: the block of the map's first column; zoom: blocks from a column to the next */
	public void apply(Filterable map, float x, float z, float zoom) {
		int total = map.getBlockSize().total();
		boolean dunes = this.dunes > 0.0F && zoom <= MAX_DUNE_ZOOM;
		if (!dunes && this.dryRivers <= 0.0F || !hasDesert(map, total)) {
			return;
		}
		Land land = this.look(x, z, total * zoom, zoom <= 1.0F ? STEP : Math.round(Math.max(STEP, zoom * 4.0F)));
		if (this.dryRivers > 0.0F) {
			this.dry(map, land, total, x, z, zoom);
		}
		if (dunes) {
			this.raise(map, land, total, x, z, zoom);
		}
	}

	private static boolean hasDesert(Filterable map, int total) {
		for (int z = 0; z < total; z += 4) {
			for (int x = 0; x < total; x += 4) {
				if (map.getCellRaw(x, z).biome == BiomeType.DESERT) {
					return true;
				}
			}
		}
		return false;
	}

	// the terrain as it is before the filters, at multiples of "step" from beyond the map's first column to beyond its last
	private Land look(float x, float z, float blocks, int step) {
		int around = step == STEP ? 2 * BLUR : 1;
		int firstX = NoiseUtil.floor(x / step) - around, firstZ = NoiseUtil.floor(z / step) - around;
		int n = NoiseUtil.floor(blocks / step) + 2 + 2 * around + 1;
		boolean[] desert = new boolean[n * n], flat = new boolean[n * n];
		float[] heights = new float[n * n];
		Cell cell = new Cell();
		float lowest = this.levels.water(2);
		for (int i = 0; i < desert.length; i++) {
			cell.reset();
			this.heightmap.applyColumn(cell, (firstX + i % n) * step, (firstZ + i / n) * step, true);
			heights[i] = cell.height;
			boolean here = isDesert(cell);
			// not the lakes and the flooded lowlands: a dry bed would cross them as a dam
			desert[i] = here && (cell.height > this.levels.water || cell.terrain.isRiver());
			flat[i] = here && cell.height >= lowest && isDuneLand(cell);
		}
		// not on slopes of more than one in three
		float steep = step * this.levels.unit / 3.0F;
		for (int i = 0; i < flat.length; i++) {
			flat[i] &= (i % n == n - 1 || Math.abs(heights[i + 1] - heights[i]) < steep) && (i / n == n - 1 || Math.abs(heights[i + n] - heights[i]) < steep);
		}
		int radius = step == STEP ? BLUR : 0;
		return new Land(n, step, firstX, firstZ, blur(desert, n, radius), blur(flat, n, radius));
	}

	/** The share of deserts and of land for dunes around the places asked */
	record Land(int n, int step, int firstX, int firstZ, float[] desert, float[] flat) {

		float at(float[] values, float x, float z) {
			float gx = x / this.step - this.firstX, gz = z / this.step - this.firstZ;
			int ix = (int) gx, iz = (int) gz;
			float fx = gx - ix, fz = gz - iz;
			int i = iz * this.n + ix;
			return NoiseUtil.lerp(NoiseUtil.lerp(values[i], values[i + 1], fx), NoiseUtil.lerp(values[i + this.n], values[i + this.n + 1], fx), fz);
		}
	}

	private static boolean isDesert(Cell cell) {
		return cell.biome == BiomeType.DESERT && cell.temperature >= Temperature.LEVEL_4.min() && !cell.terrain.isDeepOcean() && !cell.terrain.isShallowOcean();
	}

	// land that gets the desert biome: its badlands have less erosion (Heightmap, ClimateSettings.badlands)
	private static boolean isDuneLand(Cell cell) {
		ITerrain category = cell.terrain.getCategory();
		return (category == TerrainCategory.FLATLAND || category == TerrainCategory.LOWLAND) && !cell.terrain.isMountain() && !cell.terrain.isVolcano()
			&& cell.erosion >= Erosion.LEVEL_4.min() && cell.riverMask > 0.35F;
	}

	private void raise(Filterable map, Land land, int total, float x0, float z0, float zoom) {
		for (int i = 0; i < total * total; i++) {
			float x = x0 + i % total * zoom, z = z0 + i / total * zoom;
			float fade = fade(land.at(land.flat(), x, z), 0.45F, 1.0F);
			if (fade <= 0.0F) {
				continue;
			}
			Cell cell = map.getCellRaw(i % total, i / total);
			fade *= part(this.duneLand.compute(x, z, 0), this.dunes);
			// never on water: the pools and lakes between the places asked
			if (fade > 0.0F && cell.height > this.levels.water && !cell.terrain.isLake() && !cell.terrain.isWetland()) {
				cell.height += this.dune(x, z) * fade * this.duneHeight * this.levels.unit;
			}
		}
	}

	// 0 in the troughs, 1 on the highest crests
	float dune(float x, float z) {
		float along = (x * this.windX + z * this.windZ) / this.length + this.bend.compute(x, z, 0) * 1.5F + this.ripple.compute(x, z, 0) * 0.15F;
		return profile(along - NoiseUtil.floor(along)) * (0.35F + 0.65F * fade(this.size.compute(x, z, 0), 0.25F, 0.7F));
	}

	// a dune across: the wind's side rises slowly to a sharp crest, the other falls steeply
	static float profile(float place) {
		float t = place < CREST ? place / CREST : (1.0F - place) / (1.0F - CREST);
		return t * t * (2.0F - t);
	}

	private void dry(Filterable map, Land land, int total, float x0, float z0, float zoom) {
		float bed = this.levels.water(1) + 0.4F * this.levels.unit;
		for (int i = 0; i < total * total; i++) {
			Cell cell = map.getCellRaw(i % total, i / total);
			// the beds go on under the sea: only on land, and near the coast the sea fills them
			if (cell.height >= bed || !cell.terrain.isRiver() || cell.continentEdge <= this.coast) {
				continue;
			}
			float x = x0 + i % total * zoom, z = z0 + i / total * zoom;
			float fade = fade(land.at(land.desert(), x, z), 0.5F, 0.95F);
			if (fade > 0.0F) {
				fade *= part(this.dryLand.compute(x, z, 0), this.dryRivers) * fade(cell.continentEdge, this.coast, this.inland);
			}
			if (fade <= 0.0F) {
				continue;
			}
			cell.height = NoiseUtil.lerp(cell.height, bed, fade);
			if (cell.height > this.levels.water(1)) {
				// a valley of the desert, no longer a river: neither its biome nor its bed of clay
				cell.terrain = TerrainType.FLATS;
				cell.erosion = Erosion.LEVEL_4.mid();
				cell.weirdness = Weirdness.LOW_SLICE_NORMAL_DESCENDING.mid();
			}
		}
	}

	// 1 on this share of the world, 0 on the rest: the noise's values lie around 0.5
	public static float part(float noise, float share) {
		if (share >= 1.0F) {
			return 1.0F;
		}
		float edge = 0.85F - 0.7F * share;
		return fade(noise, edge - 0.03F, edge + 0.03F);
	}

	private static float fade(float value, float from, float to) {
		float t = NoiseUtil.clamp((value - from) / (to - from), 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}

	// the share of the land in the squares around each place, twice: 0 to 1 without corners
	static float[] blur(boolean[] land, int total, int radius) {
		float[] values = new float[land.length];
		for (int i = 0; i < land.length; i++) {
			values[i] = land[i] ? 1.0F : 0.0F;
		}
		if (radius > 0) {
			float[] other = new float[land.length];
			for (int pass = 0; pass < 2; pass++) {
				blurRows(values, other, total, radius);
				blurRows(other, values, total, radius);
			}
		}
		return values;
	}

	// the means along the rows, written as columns: two calls blur both ways
	private static void blurRows(float[] from, float[] to, int total, int radius) {
		for (int row = 0; row < total; row++) {
			int start = row * total;
			int sum = 0;
			float total0 = 0.0F;
			for (int i = 0; i < Math.min(radius, total); i++) {
				total0 += from[start + i];
				sum++;
			}
			for (int i = 0; i < total; i++) {
				if (i + radius < total) {
					total0 += from[start + i + radius];
					sum++;
				}
				if (i - radius - 1 >= 0) {
					total0 -= from[start + i - radius - 1];
					sum--;
				}
				to[i * total + row] = total0 / sum;
			}
		}
	}
}
