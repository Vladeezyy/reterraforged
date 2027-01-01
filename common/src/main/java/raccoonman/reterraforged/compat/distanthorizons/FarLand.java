package raccoonman.reterraforged.compat.distanthorizons;

import java.lang.ref.WeakReference;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.RandomState;
import raccoonman.reterraforged.data.worldgen.preset.PresetPlacedFeatures;
import raccoonman.reterraforged.world.worldgen.OverworldRegistries;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.densityfunction.CellSampler;
import raccoonman.reterraforged.world.worldgen.feature.ErodeFeature;

/**
 * What Distant Horizons 3.5+ gets wrong when it works out the far land of a ReTerraForged world from the seed (its rough
 * surface generator, no chunks): called by the mixins into it, which change nothing when DH's classes are others.
 */
public final class FarLand {
	// DH looks for the surface in steps of 8 blocks: further off than a step, something else shaped the terrain there
	// (another mod's or datapack's density functions), and DH's height stays
	private static final int STEP = 8;

	private record Erosion(WeakReference<RandomState> randomState, @Nullable ErodeFeature.Config config) {
	}

	@Nullable
	private static volatile Erosion erosion;

	private static final ThreadLocal<Boolean> COMPILING_RULES = new ThreadLocal<>();

	private FarLand() {
	}

	/** DH compiles the world's material rules on this thread: for single columns, no chunk is being built */
	public static boolean compilingRules() {
		return COMPILING_RULES.get() != null;
	}

	public static void compileRules(Runnable compile) {
		COMPILING_RULES.set(true);
		try {
			compile.run();
		} finally {
			COMPILING_RULES.remove();
		}
	}

	/**
	 * The y above the ground: the generator's own height. DH draws a straight line between the densities of two steps, but
	 * Minecraft's density above the ground is a quarter as steep as below it, and our surface is not interpolated: the far
	 * land was 2 blocks too high on average.
	 */
	public static int yAboveSurface(@Nullable RandomState randomState, int x, int z, int found) {
		GeneratorContext context = context(randomState);
		if (context == null) {
			return found;
		}
		// DH has just asked the density functions about this place: the thread's cache has its cell
		Cell cell = CellSampler.cell(context.lookup, x, z);
		if (cell.terrain == TerrainType.VOLCANO_LAKE) {
			// the water of a caldera's lake comes with the chunk's features
			return lakeLevel(context, cell, x, z) + 1;
		}
		int y = context.levels.scale(cell.height) + 1;
		return Math.abs(y - found) <= STEP ? y : found;
	}

	/**
	 * The ground's top block after the erosion decorator (rock and scree on slopes, volcanoes), which runs on chunks after
	 * the surface rules: without it every mountainside was grass.
	 *
	 * @param gradientX the rise over 2 blocks as DH has it, rounded
	 */
	public static BlockState ground(RandomState randomState, Holder<Biome> biome, int x, int z, int yAboveSurface, int gradientX, int gradientZ, BlockState top) {
		GeneratorContext context = context(randomState);
		ErodeFeature.Config config;
		if (context == null || yAboveSurface < context.preset.world().properties.seaLevel || (config = config(randomState)) == null) {
			return top;
		}
		Cell cell = CellSampler.cell(context.lookup, x, z);
		if (cell.terrain == TerrainType.VOLCANO_LAKE && yAboveSurface == lakeLevel(context, cell, x, z) + 1) {
			return Blocks.WATER.defaultBlockState();
		}
		boolean flat = gradientX == 0 && gradientZ == 0;
		// DH also grows a flat sample forest per biome at a made up height, near 0 0: that is not this land
		if (flat && Math.abs(context.levels.scale(cell.height) + 1 - yAboveSurface) > 2) {
			return top;
		}
		return ErodeFeature.farGround(config, context, cell, biome, new BlockPos.MutableBlockPos(x, yAboveSurface - 1, z), top, flat);
	}

	private static int lakeLevel(GeneratorContext context, Cell cell, int x, int z) {
		var heightmap = context.generator.getHeightmap();
		return heightmap.volcanoes() == null ? context.levels.scale(cell.height) : heightmap.volcanoes().lakeLevel(heightmap, cell, x, z);
	}

	@Nullable
	private static GeneratorContext context(@Nullable RandomState randomState) {
		return (Object) randomState instanceof RTFRandomState state ? state.generatorContext() : null;
	}

	// the erosion decorator's settings: the placed feature is only there when the preset has it on
	@Nullable
	private static ErodeFeature.Config config(RandomState randomState) {
		Erosion last = erosion;
		if (last == null || last.randomState().get() != randomState) {
			RegistryAccess registries = OverworldRegistries.get();
			ErodeFeature.Config config = registries == null ? null : registries.lookupOrThrow(Registries.PLACED_FEATURE).get(PresetPlacedFeatures.ERODE)
				.map((feature) -> feature.value().feature().value() instanceof ErodeFeature erode ? erode.config() : null).orElse(null);
			erosion = last = new Erosion(new WeakReference<>(randomState), config);
		}
		return last.config();
	}
}
