package raccoonman.reterraforged.world.worldgen.cell.heightmap;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.biome.Continentalness;
import raccoonman.reterraforged.world.worldgen.biome.Erosion;
import raccoonman.reterraforged.world.worldgen.biome.Weirdness;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.terrain.Terrain;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;
import raccoonman.reterraforged.world.worldgen.util.Seed;

/**
 * Altitude Biomes (ClimateSettings.altitudeBiomes, #52): high land gets the climate of vanilla's mountains by its height.
 * The terrain types give the erosion and weirdness from their own noises, not from the height, so a tall hill, a plateau
 * or the blend between a mountain chain and the land around it had the biomes of the lowland (plains on a mountain top),
 * and the top of a mountain chain read as vanilla's high or middle slice (slopes, plateaus, plains) while its flanks had
 * the peaks. Here the height before the tile's filters (the same with and without a tile) picks a level; the region's
 * temperature and moisture (unchanged) pick the biome of that level from vanilla's table (OverworldBiomeBuilder, 1.21.1):
 * <ul>
 * <li>UPLAND: the high slice, erosion 2, mid or far inland: the plateau biomes (meadows; forests, taigas, dark forests
 * where wetter; savanna plateaus; badlands; snowy plains and taigas when frozen). The normal sign: no cherry groves or
 * ice spikes (the variant), those stay with Lowland Groves and the plateaus;</li>
 * <li>SLOPE: the middle slice, erosion 0: snowy slopes (dry) and groves when frozen, cold or temperate, the plateau
 * biomes when warm or hot;</li>
 * <li>PEAK: the peak slice, erosion 0: jagged peaks (normal sign) and frozen peaks (variant sign) when frozen, cold or
 * temperate, stony peaks when warm, badlands when hot. The sign is the cell's: about half and half, as in vanilla.</li>
 * </ul>
 * Thresholds in blocks above the sea: upland from the setting, slopes from 1.3 times, peaks from 1.7 times as high, each
 * moved up or down by a smooth noise (a seventh of the setting) so the borders are no contour lines. Rivers, lakes,
 * wetlands and volcanoes keep theirs. Cost: a compare for every cell below the lowest threshold, one noise sample above it.
 */
public final class AltitudeBiomes {
	public static final int NONE = 0, UPLAND = 1, SLOPE = 2, PEAK = 3;
	public static final float SLOPE_FACTOR = 1.3F, PEAK_FACTOR = 1.7F;
	// continentalness the plateau biomes need (vanilla's mid inland and further)
	public static final float CONTINENTALNESS = Continentalness.MID_INLAND.min() + 0.05F;

	private final float upland, slope, peak, jitter, lowest;
	private final Noise noise;

	private AltitudeBiomes(float upland, float slope, float peak, float jitter, Noise noise) {
		this.upland = upland;
		this.slope = slope;
		this.peak = peak;
		this.jitter = jitter;
		this.lowest = upland - jitter;
		this.noise = noise;
	}

	// null when off: the heightmap does nothing for it
	@Nullable
	public static AltitudeBiomes make(int blocks, Levels levels, Seed seed) {
		if (blocks <= 0) {
			return null;
		}
		float water = levels.water;
		float unit = levels.scale(1);
		// its own seed, so the other noises keep theirs
		Noise noise = Noises.perlin(seed.offset(9241).next(), 220, 2);
		return new AltitudeBiomes(water + blocks * unit, water + blocks * SLOPE_FACTOR * unit, water + blocks * PEAK_FACTOR * unit, blocks / 7.0F * unit, noise);
	}

	// the high part of a volcano (VOLCANO_CONE and VOLCANO_CRATER, flat land before generation version 6) has them; a caldera's lake and its
	// shore keep the biome of their climate
	private static boolean isVolcanoFoot(Terrain terrain) {
		return terrain == TerrainType.VOLCANO || terrain == TerrainType.VOLCANO_SLOPE || terrain == TerrainType.VOLCANO_PIPE || terrain == TerrainType.VOLCANO_LAKE || terrain == TerrainType.VOLCANO_SHORE;
	}

	public void apply(Cell cell, float x, float z) {
		if (cell.height < this.lowest || cell.terrain.isRiver() || cell.terrain.isLake() || cell.terrain.isWetland() || isVolcanoFoot(cell.terrain)) {
			return;
		}
		float height = cell.height + (NoiseUtil.clamp(this.noise.compute(x, z, 0), 0.0F, 1.0F) * 2.0F - 1.0F) * this.jitter;
		if (height >= this.peak) {
			cell.altitudeBiome = PEAK;
			cell.erosion = Erosion.LEVEL_0.mid();
			cell.weirdness = cell.weirdness < 0.0F ? Weirdness.PEAK_NORMAL.mid() : Weirdness.PEAK_VARIANT.mid();
		} else if (height >= this.slope) {
			cell.altitudeBiome = SLOPE;
			cell.erosion = Erosion.LEVEL_0.mid();
			cell.weirdness = Weirdness.MID_SLICE_NORMAL_DESCENDING.mid();
		} else if (height >= this.upland) {
			cell.altitudeBiome = UPLAND;
			cell.erosion = Erosion.LEVEL_2.mid();
			cell.weirdness = Weirdness.HIGH_SLICE_NORMAL_DESCENDING.mid();
		}
	}
}
