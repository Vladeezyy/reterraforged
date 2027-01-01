package raccoonman.reterraforged.world.worldgen.cell.terrain.populator;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.CellPopulator;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * The floor of the deep sea with relief: shallow banks (MiscellaneousSettings.shallowSeas: the share of the open sea), mountain
 * ridges that wind from ocean to ocean with a rift along the crest (oceanRidges: the share of them that rises) and atolls. It
 * stands in for the plain deep sea, so the slope up to a coast's shelf and the islands go on from it. Asked for columns of the
 * deep sea only.
 */
public final class SeaFloorPopulator implements CellPopulator {
	// depths under the sea's surface, in blocks: the tops of the banks and the crests of the ridges
	private static final float BANK_TOP = 9.0F, BANK_SWELL = 13.0F;
	private static final float CREST = 9.0F, CREST_VARIATION = 12.0F, RIFT = 9.0F;
	// how far from the middle of a ridge its foot is, in the noise's values: some 200 blocks
	private static final float RIDGE_WIDTH = 0.11F;

	private final CellPopulator floor;
	@Nullable
	private final Atolls atolls;
	@Nullable
	private final FarIslands farIslands;
	private final float water, unit;
	private final float shallowSeas, ridges;
	private final Noise banks, swell, line, ridgeLand, crags;

	private SeaFloorPopulator(CellPopulator floor, @Nullable Atolls atolls, @Nullable FarIslands farIslands, Levels levels, int seed, float shallowSeas, float ridges) {
		this.floor = floor;
		this.atolls = atolls;
		this.farIslands = farIslands;
		this.water = levels.water;
		this.unit = levels.unit;
		this.shallowSeas = shallowSeas;
		this.ridges = ridges;
		this.banks = Noises.warpPerlin(Noises.simplex(seed + 1, 2400, 3), seed + 2, 300, 2, 140.0F);
		this.swell = Noises.simplex(seed + 3, 210, 3);
		this.line = Noises.warpPerlin(Noises.simplex(seed + 4, 4800, 1), seed + 5, 700, 2, 260.0F);
		this.ridgeLand = Noises.simplex(seed + 6, 6000, 1);
		this.crags = Noises.simplex(seed + 7, 75, 3);
	}

	/** The floor itself when the preset has none of them */
	public static CellPopulator make(CellPopulator floor, @Nullable Atolls atolls, @Nullable FarIslands farIslands, Levels levels, int seed, MiscellaneousSettings settings) {
		float shallowSeas = NoiseUtil.clamp(settings.shallowSeas, 0.0F, 1.0F), ridges = NoiseUtil.clamp(settings.oceanRidges, 0.0F, 1.0F);
		return shallowSeas > 0.0F || ridges > 0.0F || atolls != null || farIslands != null ? new SeaFloorPopulator(floor, atolls, farIslands, levels, seed + 8747, shallowSeas, ridges) : floor;
	}

	@Override
	public void apply(Cell cell, float x, float z) {
		this.floor.apply(cell, x, z);
		float bank = this.shallowSeas > 0.0F ? part(this.banks.compute(x, z, 0), this.shallowSeas, 0.05F) : 0.0F;
		if (this.ridges > 0.0F && bank < 1.0F) {
			this.raiseRidge(cell, x, z);
		}
		if (bank > 0.0F) {
			float top = this.water - (BANK_TOP + BANK_SWELL * this.swell.compute(x, z, 0)) * this.unit;
			cell.height = NoiseUtil.lerp(cell.height, Math.max(cell.height, top), bank);
			if (bank > 0.5F) {
				cell.terrain = TerrainType.SHALLOW_OCEAN;
			}
		}
		if (this.atolls != null) {
			this.atolls.apply(cell, x, z);
		}
		if (this.farIslands != null) {
			this.farIslands.apply(cell, x, z);
		}
	}

	private void raiseRidge(Cell cell, float x, float z) {
		float near = 1.0F - Math.abs(this.line.compute(x, z, 0) - 0.5F) / RIDGE_WIDTH;
		if (near <= 0.0F) {
			return;
		}
		float share = part(this.ridgeLand.compute(x, z, 0), this.ridges, 0.08F);
		if (share <= 0.0F) {
			return;
		}
		float crag = this.crags.compute(x, z, 0);
		float depth = CREST + CREST_VARIATION * crag;
		// the rift where the two sides drift apart
		depth += RIFT * fade((near - 0.9F) / 0.08F);
		float top = this.water - depth * this.unit;
		if (top > cell.height) {
			// a broad foot, steeper to the crest, broken up by the crags
			float rise = NoiseUtil.clamp(near * (0.75F + 0.6F * crag), 0.0F, 1.0F);
			cell.height = NoiseUtil.lerp(cell.height, top, fade(rise * 1.15F) * share);
		}
	}

	// 1 on this share of the sea, 0 on the rest, in between over "blend" of the noise's values to each side
	static float part(float noise, float share, float blend) {
		if (share >= 1.0F) {
			return 1.0F;
		}
		float edge = 0.85F - 0.7F * share;
		return fade((noise - edge + blend) / (2.0F * blend));
	}

	static float fade(float value) {
		float t = NoiseUtil.clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}
