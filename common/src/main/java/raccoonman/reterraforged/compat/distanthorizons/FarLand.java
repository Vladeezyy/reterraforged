package raccoonman.reterraforged.compat.distanthorizons;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.RandomState;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.data.worldgen.preset.PresetPlacedFeatures;
import raccoonman.reterraforged.world.worldgen.OverworldRegistries;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.densityfunction.CellSampler;
import raccoonman.reterraforged.world.worldgen.feature.ErodeFeature;
import raccoonman.reterraforged.world.worldgen.sky.FloatingLand;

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
		// an island in the air: DH draws a column down from it, a pillar in the sea; the sea is there until the chunks are
		if (found > y && context.skyIslands != null && found >= context.skyIslands.climateFrom() && context.skyIslands.look(context.generator.getHeightmap(), x >> 4, z >> 4) != null) {
			return y;
		}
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

	/** DH is about to make the column: in a floating world it needs the lowest block of the land there */
	public static void column(RandomState randomState, int x, int z) {
		GeneratorContext context = context(randomState);
		FloatingLand land = context == null ? null : context.generator.getHeightmap().floatingLand();
		if (land != null) {
			FLOOR.get()[0] = land.bottom(CellSampler.cell(context.lookup, x, z), x, z) + context.preset.world().properties.worldDepth;
		} else if (floating) {
			FLOOR.get()[0] = 0;
		}
		floating |= land != null;
	}

	/**
	 * DH's column of rock down to the bottom of the world (the first point, counted from there), cut off at the floor of the
	 * floating land: air below. Its point class is no class of ours, so by handles.
	 */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	public static void cutColumn(List points) {
		if (!floating || points.size() < 2) {
			return;
		}
		int floor = FLOOR.get()[0];
		Object ground = points.get(0), air = points.get(points.size() - 1);
		try {
			Point point = Point.of(ground.getClass());
			int top = (int) point.top.invoke(ground);
			// the last point is the air above everything
			if (floor <= 0 || (int) point.bottom.invoke(ground) != 0 || top <= 1) {
				return;
			}
			floor = Math.min(floor, top - 1);
			Object biome = point.biome.invoke(ground);
			points.set(0, point.create.invoke((byte) 0, (int) point.light.invoke(ground), (int) point.skyLight.invoke(ground), floor, top, point.block.invoke(ground), biome));
			points.add(0, point.create.invoke((byte) 0, 0, 15, 0, floor, point.block.invoke(air), biome));
		} catch (Throwable e) {
			// another DH: its columns stay
			floating = false;
			RTFCommon.LOGGER.warn("[RTF] cannot cut Distant Horizons' columns at the bottom of the floating land", e);
		}
	}

	// whether there has been a floating world: in all others nothing is asked or kept
	private static volatile boolean floating;
	private static final ThreadLocal<int[]> FLOOR = ThreadLocal.withInitial(() -> new int[1]);

	private record Point(MethodHandle bottom, MethodHandle top, MethodHandle light, MethodHandle skyLight, MethodHandle block, MethodHandle biome, MethodHandle create) {
		@Nullable
		private static volatile Point point;

		static Point of(Class<?> type) throws ReflectiveOperationException {
			Point found = point;
			if (found == null) {
				MethodHandles.Lookup lookup = MethodHandles.publicLookup();
				Method create = Arrays.stream(type.getMethods()).filter((method) -> method.getName().equals("create") && method.getParameterCount() == 7).findFirst().orElseThrow(NoSuchMethodException::new);
				point = found = new Point(getter(lookup, type, "bottomYBlockPos"), getter(lookup, type, "topYBlockPos"), getter(lookup, type, "blockLightLevel"), getter(lookup, type, "skyLightLevel"),
					getter(lookup, type, "blockStateWrapper"), getter(lookup, type, "biomeWrapper"), lookup.unreflect(create));
			}
			return found;
		}

		private static MethodHandle getter(MethodHandles.Lookup lookup, Class<?> type, String name) throws ReflectiveOperationException {
			return lookup.unreflectGetter(type.getField(name));
		}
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
