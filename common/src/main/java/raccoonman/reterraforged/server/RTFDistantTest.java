package raccoonman.reterraforged.server;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;

/**
 * "rtf distant [areas]" (with -Drtf.selftest=true): the land Distant Horizons 3.5+ draws from the seed (its rough
 * surface generator, no chunks) against the same columns of real chunks: heights, water, the ground's top block, the
 * share of columns under leaves, the time per section of 64 x 64 columns, in squares of 16 x 16 chunks (the steepest land
 * first). Reflection only: no build dependency on DH.
 * Prints "[RTF distant] detail=D ..." for one column every 2^D blocks.
 */
public final class RTFDistantTest {
	private static final int WIDTH = 64;
	// blocks
	private static final int AREA = 256;
	// the thread's own time: the wall clock says more about what else runs on the machine
	private static final java.lang.management.ThreadMXBean CPU = java.lang.management.ManagementFactory.getThreadMXBean();

	private RTFDistantTest() {
	}

	private record Column(int ground, BlockState top, boolean water, boolean leaves, boolean snow) {
	}

	public static String run(MinecraftServer server, int areas) {
		try {
			return test(server, areas);
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF distant] exception", t);
			return "[RTF distant] FAIL exception: " + t;
		}
	}

	private static String test(MinecraftServer server, int areas) throws Exception {
		ServerLevel level = server.overworld();
		Object generator = roughGenerator(level);
		if (generator == null) return "[RTF distant] FAIL no rough generator (Distant Horizons 3.5+ has one)";
		var generate = Arrays.stream(Class.forName("com.seibel.distanthorizons.core.wrapperInterfaces.worldGeneration.IRoughGenerator").getMethods())
			.filter((m) -> m.getName().equals("generateSurface")).findFirst().get();
		Object mode = Class.forName("com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiDistantGeneratorMode").getField("SURFACE").get(null);
		Class<?> sourceClass = Class.forName("com.seibel.distanthorizons.core.dataObjects.fullData.sources.FullDataSourceV2");
		var create = sourceClass.getMethod("createEmpty", long.class);
		var column = sourceClass.getMethod("getApiDataPointColumn", int.class, int.class);
		var encode = Class.forName("com.seibel.distanthorizons.core.pos.DhSectionPos").getMethod("encode", byte.class, int.class, int.class);

		StringBuilder report = new StringBuilder();
		for (int[] area : areas(level, areas)) {
			Map<Long, Column> real = real(level, area);
			for (boolean tile : new boolean[] { false, true }) {
				String line = compare(tile ? "the tile's cells" : "cells without the tile", area, real, cells(level, area, tile));
				RTFCommon.LOGGER.info(line);
				report.append(line).append('\n');
			}
			for (int detail : new int[] { 0, 2, 4 }) {
				int width = WIDTH << detail;
				List<Long> times = new ArrayList<>();
				Map<Long, Column> far = new HashMap<>();
				for (int x = Math.floorDiv(area[0], width); x * width < area[0] + AREA; x++) for (int z = Math.floorDiv(area[1], width); z * width < area[1] + AREA; z++) {
					Object source = create.invoke(null, (long) encode.invoke(null, (byte) (detail + 6), x, z));
					long t0 = CPU.getCurrentThreadCpuTime();
					generate.invoke(generator, (x * width) >> 4, (z * width) >> 4, x, z, (byte) detail, source, mode, (Consumer<Object>) (done) -> {});
					times.add(CPU.getCurrentThreadCpuTime() - t0);
					for (int cx = 0; cx < WIDTH; cx++) for (int cz = 0; cz < WIDTH; cz++) {
						long at = ChunkPos.asLong(x * width + (cx << detail), z * width + (cz << detail));
						if (real.containsKey(at)) far.put(at, far(level, (List<?>) column.invoke(source, cx, cz)));
					}
				}
				String line = compare("detail=" + detail, area, real, far) + floating(level, far.size()) + timing(times) + (surfaceRules(generator) ? "" : " | surface rules OFF");
				RTFCommon.LOGGER.info(line);
				report.append(line).append('\n');
			}
		}
		return report.append("[RTF distant] done").toString();
	}

	// only the heights mean something: the generator's own, before the noise router and Minecraft's cells
	private static Map<Long, Column> cells(ServerLevel level, int[] area, boolean tile) {
		Map<Long, Column> columns = new HashMap<>();
		if (!((Object) level.getChunkSource().randomState() instanceof RTFRandomState state) || state.generatorContext() == null) return columns;
		GeneratorContext context = state.generatorContext();
		for (int x = 0; x < AREA; x += 4) for (int z = 0; z < AREA; z += 4) {
			Cell cell = new Cell();
			context.lookup.applyCell(cell, area[0] + x, area[1] + z, tile, false);
			columns.put(ChunkPos.asLong(area[0] + x, area[1] + z), new Column(context.levels.scale(cell.height), Blocks.STONE.defaultBlockState(), cell.height <= context.levels.water, false, false));
		}
		return columns;
	}

	private static String timing(List<Long> times) {
		times.sort(null);
		return String.format(Locale.ROOT, " | CPU ms/section=%.1f (%d sections)", times.get(times.size() / 2) / 1e6, times.size());
	}

	// squares of 16 x 16 chunks: the steepest land of 300 places first, then land as it comes (a vanilla world: as it comes)
	private static List<int[]> areas(ServerLevel level, int count) {
		Random random = new Random(20261230L);
		List<int[]> places = new ArrayList<>();
		Map<int[], Float> steep = new HashMap<>();
		GeneratorContext context = (Object) level.getChunkSource().randomState() instanceof RTFRandomState state ? state.generatorContext() : null;
		for (int i = 0; i < 300; i++) {
			int[] area = { (random.nextInt(64) - 32) * AREA, (random.nextInt(64) - 32) * AREA };
			float gradient = 0;
			boolean land = true;
			for (int j = 0; context != null && j < 16; j++) {
				Cell cell = new Cell();
				context.lookup.applyCell(cell, area[0] + (j & 3) * 64 + 32, area[1] + (j >> 2) * 64 + 32, false, false);
				land &= cell.height > context.levels.water;
				gradient += cell.gradient;
			}
			if (land) {
				places.add(area);
				steep.put(area, gradient);
			}
		}
		int[] steepest = places.stream().max((a, b) -> Float.compare(steep.get(a), steep.get(b))).get();
		places.remove(steepest);
		places.add(0, steepest);
		return places.subList(0, Math.min(count, places.size()));
	}

	// DH turns the level's surface rules off for good after an exception in them and guesses the ground from the biome
	private static boolean surfaceRules(Object generator) throws Exception {
		var params = generator.getClass().getDeclaredField("genParams");
		params.setAccessible(true);
		java.lang.reflect.Field finder;
		try {
			finder = params.getType().getDeclaredField("surfaceBlockFinder");
		} catch (NoSuchFieldException e) {
			return true; // DH 3.4 has no surface rules there
		}
		finder.setAccessible(true);
		return (boolean) finder.getType().getMethod("isUsingSurfaceRules").invoke(finder.get(params.get(generator)));
	}

	private static Object roughGenerator(ServerLevel level) throws Exception {
		Object proxy = Class.forName("com.seibel.distanthorizons.api.DhApi$Delayed").getField("worldProxy").get(null);
		var wrappers = Class.forName("com.seibel.distanthorizons.api.interfaces.world.IDhApiWorldProxy").getMethod("getAllLoadedLevelWrappers");
		var unwrap = Class.forName("com.seibel.distanthorizons.api.interfaces.IDhApiUnsafeWrapper").getMethod("getWrappedMcObject");
		Class<?> injector = Class.forName("com.seibel.distanthorizons.coreapi.DependencyInjection.WorldGeneratorInjector");
		var get = injector.getMethod("get", Class.forName("com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper"));
		for (Object wrapper : (Iterable<?>) wrappers.invoke(proxy)) {
			if (unwrap.invoke(wrapper) != level) continue;
			Object generator = get.invoke(injector.getField("INSTANCE").get(null), wrapper);
			if (generator == null) continue;
			return generator.getClass().getField("roughGenerator").get(generator);
		}
		return null;
	}

	// a floating world: far columns whose rock goes down to the bottom of the world
	private static int pillars;
	private static long depths;

	private static String floating(ServerLevel level, int columns) {
		String line = RTFSelfTest.floating(level) ? String.format(Locale.ROOT, " | to the bottom of the world=%d of %d, %.0f blocks thick", pillars, columns, depths / (double) Math.max(1, columns)) : "";
		pillars = 0;
		depths = 0;
		return line;
	}

	private static String compare(String name, int[] area, Map<Long, Column> reals, Map<Long, Column> fars) {
		if (fars.isEmpty()) return "[RTF distant] " + name + " none";
		List<Integer> offs = new ArrayList<>();
		Map<String, Integer> tops = new HashMap<>();
		int n = 0, water = 0, sameTop = 0, leavesReal = 0, leavesFar = 0, snowReal = 0, snowFar = 0, snowWrong = 0;
		long signed = 0;
		for (var entry : fars.entrySet()) {
			Column real = reals.get(entry.getKey()), far = entry.getValue();
			n++;
			signed += far.ground - real.ground;
			offs.add(Math.abs(far.ground - real.ground));
			if (far.water != real.water) water++;
			if (far.leaves) leavesFar++;
			if (real.leaves) leavesReal++;
			if (far.snow) snowFar++;
			if (real.snow) snowReal++;
			if (far.snow != real.snow) snowWrong++;
			// under snow the ground is not seen
			if (far.top.getBlock() == real.top.getBlock() || far.snow && real.snow) {
				sameTop++;
			} else {
				tops.merge(name(real.top) + "->" + name(far.top), 1, Integer::sum);
			}
		}
		offs.sort(null);
		int over4 = (int) offs.stream().filter((o) -> o > 4).count();
		StringBuilder wrong = new StringBuilder();
		int all = n;
		tops.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(8)
			.forEach((e) -> wrong.append(String.format(Locale.ROOT, " %s %.1f%%", e.getKey(), 100.0 * e.getValue() / all)));
		return String.format(Locale.ROOT, "[RTF distant] %s at %d %d columns=%d height off mean=%.2f signed=%.2f p50=%d p95=%d max=%d over4=%.1f%% water wrong=%.1f%% top right=%.1f%% leaves real=%.1f%% far=%.1f%% snow real=%.1f%% far=%.1f%% wrong=%.1f%% | wrong tops:%s",
			name, area[0], area[1], n, offs.stream().mapToInt(Integer::intValue).average().orElse(0), signed / (double) n, offs.get(n / 2), offs.get(n * 95 / 100), offs.get(n - 1),
			100.0 * over4 / n, 100.0 * water / n, 100.0 * sameTop / n, 100.0 * leavesReal / n, 100.0 * leavesFar / n, 100.0 * snowReal / n, 100.0 * snowFar / n, 100.0 * snowWrong / n, wrong);
	}

	// the area's columns in built chunks, all asked for at once: built side by side instead of one after the other
	private static Map<Long, Column> real(ServerLevel level, int[] area) {
		List<ChunkPos> chunks = new ArrayList<>();
		for (int x = 0; x < AREA; x += 16) for (int z = 0; z < AREA; z += 16) chunks.add(new ChunkPos((area[0] + x) >> 4, (area[1] + z) >> 4));
		for (ChunkPos chunk : chunks) level.getChunkSource().addRegionTicket(TicketType.FORCED, chunk, 0, chunk);
		Map<Long, Column> columns = new HashMap<>();
		for (int x = 0; x < AREA; x++) for (int z = 0; z < AREA; z++) {
			columns.put(ChunkPos.asLong(area[0] + x, area[1] + z), real(level, area[0] + x, area[1] + z));
		}
		for (ChunkPos chunk : chunks) level.getChunkSource().removeRegionTicket(TicketType.FORCED, chunk, 0, chunk);
		return columns;
	}

	private static String name(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	// not the ground: plants, trees, snow layers, water (powder snow is ground: DH makes whole columns of it)
	private static boolean cover(BlockState state) {
		return !state.blocksMotion() && !state.is(Blocks.POWDER_SNOW) || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(Blocks.SNOW) || state.is(Blocks.ICE)
			|| state.is(Blocks.BAMBOO) || state.is(Blocks.CACTUS);
	}

	private static Column real(ServerLevel level, int x, int z) {
		ChunkAccess chunk = level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15), z);
		boolean water = false, leaves = false, snow = false;
		while (pos.getY() > level.getMinBuildHeight()) {
			BlockState state = chunk.getBlockState(pos);
			water |= state.getFluidState().is(FluidTags.WATER) || state.is(Blocks.ICE);
			leaves |= state.is(BlockTags.LEAVES);
			snow |= state.is(BlockTags.SNOW);
			if (!state.isAir() && !cover(state)) return new Column(pos.getY(), state, water, leaves, snow);
			pos.move(0, -1, 0);
		}
		return new Column(pos.getY(), Blocks.AIR.defaultBlockState(), water, leaves, snow);
	}

	// DH's points: heights above the world's floor, top first
	private static Column far(ServerLevel level, List<?> points) throws Exception {
		boolean water = false, leaves = false, snow = false;
		int highest = Integer.MIN_VALUE;
		BlockState top = Blocks.AIR.defaultBlockState();
		for (Object point : points) {
			Object wrapper = point.getClass().getField("blockStateWrapper").get(point);
			Object raw = Class.forName("com.seibel.distanthorizons.api.interfaces.IDhApiUnsafeWrapper").getMethod("getWrappedMcObject").invoke(wrapper);
			if (!(raw instanceof BlockState state) || state.isAir()) continue;
			water |= state.getFluidState().is(FluidTags.WATER) || state.is(Blocks.ICE);
			leaves |= state.is(BlockTags.LEAVES);
			snow |= state.is(BlockTags.SNOW);
			int y = point.getClass().getField("topYBlockPos").getInt(point), bottom = point.getClass().getField("bottomYBlockPos").getInt(point);
			if (bottom == 0) pillars++;
			if (state.canOcclude()) depths += y - bottom;
			if (!cover(state) && y > highest) {
				highest = y;
				top = state;
			}
		}
		return new Column(highest == Integer.MIN_VALUE ? level.getMinBuildHeight() : highest + level.getMinBuildHeight() - 1, top, water, leaves, snow);
	}
}
