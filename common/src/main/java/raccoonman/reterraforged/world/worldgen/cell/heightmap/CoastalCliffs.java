package raccoonman.reterraforged.world.worldgen.cell.heightmap;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * Coastal cliffs (#51): stretches of the continents' coasts where the land breaks off into the sea, its top falling gently
 * to the land behind. Before the fjords and the rivers, which cut into them. The sea stacks stand off such coasts and are
 * as high (OceanFormations). The shore stays where it is: the first block of ground above the sea rises to the cliff's top,
 * the first blocks of water below it fall to its foot.
 */
public final class CoastalCliffs {
	private static final float LOWEST = 13.0F, HIGHEST = 46.0F;
	// the ground's height above the sea, in blocks, at the foot and at the top of the wall
	private static final float FOOT = 0.12F, TOP = 0.8F;
	// how deep the water at the foot is, and how much steeper the sea floor falls to it
	private static final float DEPTH = 6.0F, FALL = 5.0F;

	private final float amount, coast, inland, water, unit;
	private final Noise where, height, ragged;

	private CoastalCliffs(Levels levels, int seed, float amount, float coast, float inland) {
		this.amount = amount;
		this.coast = coast;
		this.inland = inland;
		this.water = levels.water;
		this.unit = levels.unit;
		this.where = Noises.simplex(seed + 1, 900, 1);
		this.height = Noises.simplex(seed + 2, 420, 2);
		this.ragged = Noises.simplex(seed + 4, 26, 2);
	}

	/** coast: the continent's edge value where the land begins, inland: where it is not a coast any more */
	@Nullable
	public static CoastalCliffs make(Levels levels, int seed, float amount, float coast, float inland) {
		return amount > 0.0F ? new CoastalCliffs(levels, seed + 51_010, Math.min(amount, 1.0F), coast, Math.max(inland, coast + 0.02F)) : null;
	}

	public void apply(Cell cell, float x, float z) {
		// most places are no coast: nothing more is asked there
		if (cell.continentEdge > this.inland) {
			return;
		}
		float above = (cell.height - this.water) / this.unit;
		if (above <= -DEPTH || above >= HIGHEST) {
			return;
		}
		// 1 on the stretches with cliffs, all of the coast at an amount of 1
		float here = fade((this.where.compute(x, z, 0) - (1.0F - this.amount * 1.25F)) / 0.25F);
		if (here <= 0.0F) {
			return;
		}
		if (above <= 0.0F) {
			cell.height = this.water + NoiseUtil.lerp(above, Math.max(-DEPTH, above * FALL), here) * this.unit;
			return;
		}
		here *= 1.0F - fade((cell.continentEdge - this.coast) / (this.inland - this.coast));
		float wall = fade((above + (this.ragged.compute(x, z, 0) - 0.5F) * 0.5F - FOOT) / (TOP - FOOT));
		float high = LOWEST + (HIGHEST - LOWEST) * NoiseUtil.clamp((this.height.compute(x, z, 0) - 0.2F) / 0.6F, 0.0F, 1.0F);
		cell.height = this.water + Math.max(above, NoiseUtil.lerp(above, high * wall + above * 0.5F, here)) * this.unit;
	}

	private static float fade(float value) {
		float t = NoiseUtil.clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}
