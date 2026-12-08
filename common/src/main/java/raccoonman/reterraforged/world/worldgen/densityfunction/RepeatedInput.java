package raccoonman.reterraforged.world.worldgen.densityfunction;

import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

/**
 * The preset's final density reads sloped_cheese for every block, outside the interpolation (the terrain to the block):
 * range_choice(sloped_cheese, ..., sloped_cheese or with entrance caves min(sloped_cheese, entrances), caves). Where the
 * range choice takes that branch (above the cheese caves' depth: all the air over the ground and the ground near it)
 * sloped_cheese was computed a second time, through compute, block by block (JFR, Chunky, 1.21.1).
 * <p>
 * One cache_once for both reads: in a NoiseChunk the range choice fills its input as an array first and the min of the
 * branch then reads the value of the same block from that array. The values are the very same doubles, so is the world.
 * Both reads are one object, so the NoiseChunk wraps them into one CacheOnce (two CacheOnce over the same function, one only
 * read through compute, kept one value for a whole cell: D-42). Not with C2ME, which compiles the functions its own way.
 */
public final class RepeatedInput {
	private static final boolean C2ME_PRESENT = isC2MEPresent();

	private RepeatedInput() {
	}

	/** The range choice with its input read once, or the function as it was */
	public static DensityFunction cacheRepeatedInput(DensityFunction function) {
		if(C2ME_PRESENT || !(function instanceof DensityFunctions.RangeChoice choice) || isCacheOnce(choice.input())) {
			return function;
		}
		// without entrance caves (the Default preset) the branch is sloped_cheese itself
		if(choice.whenInRange().equals(choice.input())) {
			DensityFunction once = DensityFunctions.cacheOnce(choice.input());
			return DensityFunctions.rangeChoice(once, choice.minInclusive(), choice.maxExclusive(), once, choice.whenOutOfRange());
		}
		if(!(choice.whenInRange() instanceof DensityFunctions.TwoArgumentSimpleFunction min)
			|| min.type() != DensityFunctions.TwoArgumentSimpleFunction.Type.MIN
			|| !min.argument1().equals(choice.input())) {
			return function;
		}
		DensityFunction once = DensityFunctions.cacheOnce(choice.input());
		return DensityFunctions.rangeChoice(once, choice.minInclusive(), choice.maxExclusive(), DensityFunctions.min(once, min.argument2()), choice.whenOutOfRange());
	}

	// already read once (Terralith's overworld/sloped_cheese is a cache_once)
	private static boolean isCacheOnce(DensityFunction function) {
		while(function instanceof DensityFunctions.HolderHolder holder && holder.function() instanceof Holder.Direct<DensityFunction> direct) {
			function = direct.value();
		}
		return function instanceof DensityFunctions.Marker marker && marker.type() == DensityFunctions.Marker.Type.CacheOnce;
	}

	private static boolean isC2MEPresent() {
		try {
			Class.forName("com.ishland.c2me.base.common.GlobalExecutors");
			return true;
		} catch(ClassNotFoundException e) {
			return false;
		}
	}
}
