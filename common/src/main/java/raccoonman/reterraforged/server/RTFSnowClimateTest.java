package raccoonman.reterraforged.server;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.server.stress.RTFStressTest;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.feature.DecorateSnowFeature;
import raccoonman.reterraforged.world.worldgen.feature.SnowLineRise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;

/**
 * "rtf snowclimate <x> <z>" (with -Drtf.selftest=true): snowy mountains next to warm land (#79). Around x z: the built
 * columns with snow or ice by their climate and biome, below and above the snow line and its rise in warm climates; within 6000 blocks, from the generator's cells: the land in warm
 * climates above the snow line, the highest of it built and surveyed the same way, and the snowy mountain biomes with warm land within 128 blocks.
 */
public final class RTFSnowClimateTest {
	private static final int CHUNKS = 12, RADIUS = 6000, STEP = 32, NEAR = 128;

	private RTFSnowClimateTest() {
	}

	private static int level(float temperature) {
		int i = 0;
		for (Temperature t : Temperature.values()) {
			if (temperature < t.max()) return i;
			i++;
		}
		return i - 1;
	}

	private static final long[] SEEDS = {2209203340978297449L, 20261013L, 1L, -77777L};
	private static final int HEIGHTS_RADIUS = 8000, PEAK = 256;

	/**
	 * "rtf snowheights": how high the mountains of each climate are in the built-in presets with a snow line, to choose
	 * Snow Line Rise in Warm Climates. A peak is the highest land within 256 blocks; for the peaks above the preset's line
	 * by climate (cold: levels 0 to 2, warm 3, hot 4): how many are above the line raised by 0, 10, 20... blocks. Cells
	 * without the erosion, four seeds, 16 x 16 thousand blocks each.
	 */
	public static String heights(MinecraftServer server) {
		String[] names = {"Scenic", "Realistic", "High Fantasy", "Towering Peaks", "Frozen North"};
		for (String name : names) {
			Preset preset = RTFStressTest.makePreset("preset:" + name);
			HolderLookup.Provider patch = preset.buildPatch(server.registries().getAccessForLoading(RegistryLayer.DIMENSIONS));
			Preset patched = patch.lookupOrThrow(RTFRegistries.PRESET).getOrThrow(Preset.KEY).value();
			MiscellaneousSettings.SnowLine line = patched.miscellaneous().snowLine;
			int size = 2 * HEIGHTS_RADIUS / STEP + 1, reach = PEAK / STEP;
			long[] land = new long[3], landAbove = new long[3];
			List<List<Integer>> peaks = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
			double[] rise = new double[3];
			for (long seed : SEEDS) {
				GeneratorContext ctx = GeneratorContext.makeUncached(patched, patch.lookupOrThrow(RTFRegistries.NOISE), GeneratorContext.terrainSeed(seed, patched), 4, 0, 1);
				short[][] heights = new short[size][size];
				byte[][] climate = new byte[size][size];
				IntStream.range(0, size).parallel().forEach(a -> {
					Cell cell = new Cell();
					for (int b = 0; b < size; b++) {
						ctx.lookup.applyCell(cell, a * STEP - HEIGHTS_RADIUS, b * STEP - HEIGHTS_RADIUS, true);
						heights[a][b] = cell.height <= ctx.levels.water ? Short.MIN_VALUE : (short) ctx.levels.scale(cell.height);
						climate[a][b] = (byte) Math.max(0, level(cell.temperature) - 2);
					}
				});
				for (int a = reach; a < size - reach; a++) for (int b = reach; b < size - reach; b++) {
					int y = heights[a][b], c = climate[a][b];
					if (y == Short.MIN_VALUE) continue;
					land[c]++;
					if (y < line.height) continue;
					landAbove[c]++;
					boolean top = true;
					long sum = 0;
					int n = 0;
					for (int i = -reach; i <= reach && top; i++) for (int j = -reach; j <= reach; j++) {
						int other = heights[a + i][b + j];
						if (other > y || other == y && (i < 0 || i == 0 && j < 0)) {
							top = false;
							break;
						}
						if (other != Short.MIN_VALUE) {
							sum += other;
							n++;
						}
					}
					if (top) {
						peaks.get(c).add(y);
						rise[c] += y - (double) sum / n;
					}
				}
			}
			for (int c = 0; c < 3; c++) {
				List<Integer> list = peaks.get(c);
				Collections.sort(list);
				StringBuilder above = new StringBuilder();
				for (int r = 0; r <= 150; r += 10) {
					int raised = line.height + r;
					above.append(r == 0 ? "" : " ").append("+").append(r).append(':').append(list.stream().filter(y -> y >= raised).count());
				}
				RTFCommon.LOGGER.info("[RTF snowheights] {} line {} {}: land {} above the line {} ({} %), peaks above the line {}, median Y {} p90 {} top {}, {} blocks over the land around; with the line raised {}",
					name, line.height, c == 0 ? "cold and temperate" : c == 1 ? "warm" : "hot", land[c], landAbove[c], String.format(Locale.ROOT, "%.2f", 100.0 * landAbove[c] / Math.max(1, land[c])), list.size(),
					list.isEmpty() ? 0 : list.get(list.size() / 2), list.isEmpty() ? 0 : list.get(list.size() * 9 / 10), list.isEmpty() ? 0 : list.get(list.size() - 1), Math.round(rise[c] / Math.max(1, list.size())), above);
			}
		}
		RTFCommon.LOGGER.info("[RTF snowheights] DONE");
		return "[RTF snowheights] DONE";
	}

	// the built columns around a place by climate, biome and the snow line
	private static void survey(ServerLevel level, GeneratorContext ctx, MiscellaneousSettings.SnowLine line, String what, int px, int pz) {
		Cell cell = new Cell();
		SnowLineRise rise = new SnowLineRise(ctx.generator.getHeightmap(), line.height, line.warmRise);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		Map<String, int[]> local = new TreeMap<>();
		int cx0 = (px >> 4) - CHUNKS / 2, cz0 = (pz >> 4) - CHUNKS / 2;
		for (int cx = cx0; cx < cx0 + CHUNKS; cx++) for (int cz = cz0; cz < cz0 + CHUNKS; cz++) {
			ChunkAccess c = level.getChunk(cx, cz, ChunkStatus.FULL, true);
			for (int i = 0; i < 256; i++) {
				int x = (cx << 4) + (i & 15), z = (cz << 4) + (i >> 4);
				int y = c.getHeight(Heightmap.Types.MOTION_BLOCKING, i & 15, i >> 4);
				BlockState top = c.getBlockState(pos.set(x, y, z)), over = c.getBlockState(pos.set(x, y + 1, z));
				boolean layer = over.is(Blocks.SNOW) || top.is(Blocks.SNOW), ice = top.is(BlockTags.ICE) || top.is(Blocks.SNOW_BLOCK);
				ctx.lookup.applyCell(cell, x, z, true);
				int[] n = local.computeIfAbsent("t" + level(cell.temperature) + " " + level.getBiome(pos).unwrapKey().get().identifier().getPath() + (!line.enabled || y < line.height ? " below the line" : y < rise.lineAt(x, z) ? " below the raised line" : " above the line"), k -> new int[4]);
				n[0]++;
				if (layer) n[1]++;
				if (ice) n[2]++;
				n[3] = Math.max(n[3], y);
				if (x == px && z == pz) RTFCommon.LOGGER.info("[RTF snowclimate] at {} {} {}: temperature {} {} top {} over {}", x, y, z, cell.temperature, level.getBiome(pos).unwrapKey().get().identifier(), top, over);
			}
		}
		local.forEach((k, n) -> RTFCommon.LOGGER.info("[RTF snowclimate] {} {}: columns {} snow layers {} ice or snow blocks {} top {}", what, k, n[0], n[1], n[2], n[3]));
	}

	public static String run(MinecraftServer server, int px, int pz) {
		ServerLevel level = server.overworld();
		RTFRandomState s = (RTFRandomState) (Object) level.getChunkSource().randomState();
		GeneratorContext ctx = s.generatorContext();
		MiscellaneousSettings.SnowLine line = s.preset().miscellaneous().snowLine;
		Noise rand = DecorateSnowFeature.randomNoise(ctx);
		Cell cell = new Cell();
		SnowLineRise rise = new SnowLineRise(ctx.generator.getHeightmap(), line.height, line.warmRise);
		survey(level, ctx, line, "near", px, pz);
		// the line from a column to the next along 200 lines of 4000 blocks: the climates' own rise has steps of the whole rise
		int step = 0, sharp = 0, borders = 0;
		long columns = 0;
		for (int a = 0; a < 200; a++) {
			int z = pz - RADIUS + a * 60, last = 0;
			float lastShare = 0.0F;
			for (int b = 0; b < 4000; b++, columns++) {
				int at = rise.lineAt(px - 2000 + b, z);
				ctx.generator.getHeightmap().climate().biomeNoise().apply(cell, px - 2000 + b, z, px - 2000 + b, z, false);
				float share = SnowLineRise.share(cell.temperature);
				if (b > 0) {
					step = Math.max(step, Math.abs(at - last));
					if (share != lastShare) borders++;
					sharp = Math.max(sharp, Math.round(Math.abs(share - lastShare) * line.warmRise));
				}
				last = at;
				lastShare = share;
			}
		}
		long start = System.nanoTime();
		for (int a = 0; a < 20000; a++) step = Math.max(step, rise.lineAt(px + a % 141 * 32, pz + a / 141 * 32) < 0 ? 1 : 0);
		RTFCommon.LOGGER.info("[RTF snowclimate] the line from a column to the next: at most {} blocks, by the climate alone {} ({} borders in {} columns); {} us for a square of 32 blocks", step, sharp, borders, columns, String.format(Locale.ROOT, "%.1f", (System.nanoTime() - start) / 20000.0 / 1000.0));
		int size = 2 * RADIUS / STEP + 1;
		var resolver = level.getChunkSource().getGenerator().getBiomeSource().createResolver(level.getChunkSource().randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED));
		byte[][] temperature = new byte[size][size];
		boolean[][] snowy = new boolean[size][size];
		int land = 0, warm = 0, warmAbove = 0, above = 0, warmTop = Integer.MIN_VALUE, warmX = 0, warmZ = 0;
		for (int a = 0; a < size; a++) for (int b = 0; b < size; b++) {
			int x = px - RADIUS + a * STEP, z = pz - RADIUS + b * STEP;
			ctx.lookup.applyCell(cell, x, z, true);
			temperature[a][b] = -1;
			if (cell.height <= ctx.levels.water) continue;
			int y = ctx.levels.scale(cell.height), t = level(cell.temperature);
			temperature[a][b] = (byte) t;
			land++;
			boolean high = line.enabled && DecorateSnowFeature.snowLineLayers(y, x, z, rise.lineAt(x, z), line.variation, line.depth, line.peakDepth, line.depthRange, rand) > 0;
			if (high) above++;
			if (t >= 3) {
				warm++;
				if (high) warmAbove++;
				if (y > warmTop) {
					warmTop = y;
					warmX = x;
					warmZ = z;
				}
			}
			String biome = resolver.getNoiseBiome(x >> 2, y >> 2, z >> 2).unwrapKey().get().identifier().getPath();
			snowy[a][b] = biome.equals("frozen_peaks") || biome.equals("jagged_peaks") || biome.equals("snowy_slopes") || biome.equals("grove");
		}
		int[] peaks = new int[5], nearWarm = new int[5];
		int reach = NEAR / STEP;
		for (int a = reach; a < size - reach; a++) for (int b = reach; b < size - reach; b++) {
			if (!snowy[a][b]) continue;
			boolean near = false;
			for (int i = -reach; i <= reach && !near; i++) for (int j = -reach; j <= reach && !near; j++) near = temperature[a + i][b + j] >= 3;
			peaks[temperature[a][b]]++;
			if (near) nearWarm[temperature[a][b]]++;
		}
		// the highest warm mountain: white above the raised line
		if (warm > 0) survey(level, ctx, line, "highest warm land " + warmX + " " + warmZ, warmX, warmZ);
		String r = String.format(Locale.ROOT, "[RTF snowclimate] DONE snow line=%s land=%d warm=%d above the line=%d of them warm=%d (%.2f %% of the warm land); snowy mountain biomes by temperature 0-4 %s, warm land within %d blocks %s",
			line.enabled ? line.height : "off", land, warm, above, warmAbove, 100.0 * warmAbove / Math.max(1, warm), java.util.Arrays.toString(peaks), NEAR, java.util.Arrays.toString(nearWarm));
		RTFCommon.LOGGER.info(r);
		return r;
	}
}
