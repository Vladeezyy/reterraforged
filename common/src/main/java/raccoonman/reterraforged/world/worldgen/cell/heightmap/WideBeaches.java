package raccoonman.reterraforged.world.worldgen.cell.heightmap;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.biome.Erosion;
import raccoonman.reterraforged.world.worldgen.biome.Weirdness;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * Wider beaches on the continents' low coasts ("rtf beaches": a beach was 10 blocks wide, vanilla's are 40, and what mods and
 * the game build on beaches came 10 to 20 times less often). A beach ends where the continent's edge value passes the beach
 * control point: here the ground behind that is levelled to a gentle slope and its edge value drawn back below the point, so
 * the tiles, the lookups without them and the biomes all take it for the beach it is. The width changes along the coast, down
 * to nothing more than before; high ground by the sea, cliffs and the islands stay as they are.
 */
public final class WideBeaches {
	// how far the widest beaches go on past the beach point: the edge value on a continent of SCALE blocks, for others the same in
	// blocks; the slope up to the land behind, as a part of the width
	private static final float WIDEST = 0.13F, SCALE = 3000.0F, BACK = 0.55F;
	// the ground's height above the sea in blocks: at the water and at the back of a beach; what is LOW is levelled, what is HIGH is not
	private static final float FRONT = 0.7F, REAR = 2.6F, LOW = 9.0F, HIGH = 20.0F;

	private final float widest, narrow, sea, beach, water, unit;
	private final Noise width;

	private WideBeaches(Levels levels, int seed, float amount, float widest, float sea, float beach) {
		this.widest = widest;
		// the share of the coasts whose beaches stay narrow
		this.narrow = 0.5F - 0.45F * amount;
		this.sea = sea;
		this.beach = beach;
		this.water = levels.water;
		this.unit = levels.unit;
		this.width = Noises.simplex(seed + 1, 520, 2);
	}

	/** sea, beach, inland: the continent's edge value where the open sea ends, where the beaches do and where the coast does */
	@Nullable
	public static WideBeaches make(Levels levels, int seed, float amount, int continentScale, float sea, float beach, float inland) {
		amount = Math.min(amount, 1.0F);
		float widest = amount * WIDEST * SCALE / Math.max(continentScale, 1);
		// the ground is the continent's again where the coast ends
		widest = Math.min(widest, (inland - beach) / (1.0F + BACK) - 0.002F);
		return amount > 0.0F && widest > 0.0F ? new WideBeaches(levels, seed + 73_410, amount, widest, sea, beach) : null;
	}

	public void apply(Cell cell, float x, float z) {
		// most places are no coast: nothing more is asked there
		if (cell.continentEdge <= this.sea || cell.continentEdge >= this.beach + this.widest * (1.0F + BACK) + 0.002F) {
			return;
		}
		float above = (cell.height - this.water) / this.unit;
		if (above <= 0.0F || above >= HIGH || cell.terrain.isVolcano() || Heightmap.isIslandTerrain(cell)) {
			return;
		}
		float wide = this.widest * fade((this.width.compute(x, z, 0) - this.narrow) / 0.35F);
		float past = cell.continentEdge - this.beach;
		// all of the beach, then the slope up to the land behind it
		float here = (1.0F - fade((past - wide) / (wide * BACK + 0.002F))) * (1.0F - fade((above - LOW) / (HIGH - LOW)));
		if (wide <= 0.0F || here <= 0.0F) {
			return;
		}
		float level = NoiseUtil.lerp(FRONT, REAR, NoiseUtil.clamp((cell.continentEdge - this.sea) / (this.beach + wide - this.sea), 0.0F, 1.0F));
		if (above > level) {
			cell.height = this.water + NoiseUtil.lerp(above, level, here) * this.unit;
		}
		// the borders of the beaches are not contour lines, but the ground is level: less of the noise
		cell.beachNoise *= 1.0F - 0.65F * here;
		if (past > 0.0F) {
			cell.continentEdge = NoiseUtil.lerp(cell.continentEdge, this.beach - 0.01F, here);
		}
	}

	/** After the climate: the slice of the biome table that has the beaches, whatever land is behind them */
	public void applyClimate(Cell cell) {
		if (cell.terrain == TerrainType.COAST && cell.continentEdge < this.beach && cell.height > this.water && cell.height + cell.beachNoise < this.water + 5.0F * this.unit) {
			cell.erosion = Erosion.LEVEL_4.mid();
			cell.weirdness = Weirdness.MID_SLICE_NORMAL_DESCENDING.mid();
		}
	}

	private static float fade(float value) {
		float t = NoiseUtil.clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}
