package raccoonman.reterraforged.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;

/**
 * "rtf volcanoes [count]" (with -Drtf.selftest=true, #76): what the volcanoes nearest to 0 0 are made of. A terrain region
 * with a volcano is walked from its middle outwards; every 4th column's terrain type and top block after the surface and
 * the erosion, by the height above the sea.
 */
public final class RTFVolcanoTest {
	private RTFVolcanoTest() {
	}

	public static String run(MinecraftServer server, int count) {
		try {
			return measure(server, count);
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF volcanoes] exception", t);
			return "[RTF volcanoes] FAIL exception: " + t;
		}
	}

	private static int share(Map<String, Map<String, Integer>> total, String key, String... blocks) {
		Map<String, Integer> kinds = total.getOrDefault(key, Map.of());
		int all = 0, found = 0;
		for (int n : kinds.values()) all += n;
		for (String block : blocks) found += kinds.getOrDefault(block, 0);
		return all == 0 ? -1 : Math.round(100F * found / all);
	}

	private static String measure(MinecraftServer server, int count) {
		ServerLevel level = server.overworld();
		GeneratorContext ctx = ((RTFRandomState) (Object) level.getChunkSource().randomState()).generatorContext();
		var heightmap = ctx.generator.getHeightmap();
		int sea = level.getSeaLevel();
		Cell cell = new Cell();
		// the peak of each volcano region: the highest column of its cells
		Map<Long, int[]> peaks = new HashMap<>();
		int radius = 8000, step = 32;
		for (int x = -radius; x <= radius; x += step) for (int z = -radius; z <= radius; z += step) {
			cell.reset();
			heightmap.applyGround(cell, x, z);
			if (!cell.terrain.isVolcano()) continue;
			long id = ((long) (int) cell.terrainRegionCenterX << 32) ^ ((int) cell.terrainRegionCenterZ & 0xFFFFFFFFL);
			peaks.computeIfAbsent(id, k -> new int[] { (int) cell.terrainRegionCenterX, (int) cell.terrainRegionCenterZ, 0 })[2]++;
		}
		List<int[]> volcanoes = new ArrayList<>(peaks.values());
		volcanoes.removeIf(v -> v[2] < 40);
		volcanoes.sort((a, b) -> Long.compare((long) a[0] * a[0] + (long) a[1] * a[1], (long) b[0] * b[0] + (long) b[1] * b[1]));
		RTFCommon.LOGGER.info("[RTF volcanoes] {} regions with a volcano", volcanoes.size());
		Map<String, Map<String, Integer>> total = new TreeMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int done = 0;
		for (int[] v : volcanoes) {
			if (done++ >= count) break;
			int top = Integer.MIN_VALUE, topX = 0, topZ = 0;
			for (int x = v[0] - 500; x <= v[0] + 500; x += 8) for (int z = v[1] - 500; z <= v[1] + 500; z += 8) {
				cell.reset();
				heightmap.applyGround(cell, x, z);
				if ((int) cell.terrainRegionCenterX != v[0] || (int) cell.terrainRegionCenterZ != v[1]) continue;
				int y = ctx.levels.scale(cell.height);
				if (y > top) { top = y; topX = x; topZ = z; }
			}
			Map<String, Integer> kinds = new TreeMap<>();
			StringBuilder line = new StringBuilder();
			for (int cx = (topX >> 4) - 9; cx <= (topX >> 4) + 9; cx++) for (int cz = (topZ >> 4) - 9; cz <= (topZ >> 4) + 9; cz++) {
				ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.SURFACE, true);
				var tile = ctx.cache.provideAtChunk(cx, cz).getChunkReader(cx, cz);
				for (int x = 0; x < 16; x += 4) for (int z = 0; z < 16; z += 4) {
					Cell c = tile.getCell(x, z);
					if ((int) c.terrainRegionCenterX != v[0] || (int) c.terrainRegionCenterZ != v[1]) continue;
					int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
					BlockState state = chunk.getBlockState(pos.set(cx * 16 + x, y, cz * 16 + z));
					String block = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
					String type = c.terrain.getName();
					int above = Math.max(0, y - sea) * 5 / Math.max(1, top - sea);
					String key = String.format(Locale.ROOT, "%s h%d/5", type, Math.min(4, above));
					total.computeIfAbsent(key, k -> new TreeMap<>()).merge(block, 1, Integer::sum);
					kinds.merge(type, 1, Integer::sum);
				}
			}
			RTFCommon.LOGGER.info("[RTF volcanoes] top {} at {} {}: columns {}", top, topX, topZ, kinds);
		}
		for (var e : total.entrySet()) {
			int all = e.getValue().values().stream().mapToInt(Integer::intValue).sum();
			StringBuilder blocks = new StringBuilder();
			e.getValue().entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(7).forEach(b -> blocks.append(' ').append(b.getKey()).append(' ').append(Math.round(100F * b.getValue() / all)).append('%'));
			RTFCommon.LOGGER.info("[RTF volcanoes] {} ({}):{}", e.getKey(), all, blocks);
		}
		// the high fifth of the cones: rock that is not basalt, and the craters: anything but the volcanic blocks
		int plain = share(total, "volcano_cone h4/5", "stone", "granite", "diorite", "andesite");
		int volcanic = share(total, "volcano_crater h4/5", "basalt", "blackstone", "magma_block");
		boolean ok = plain == 0 && volcanic >= 95;
		String result = (ok ? "PASS" : "FAIL") + " ordinary rock on the high cone " + plain + "%, volcanic blocks in the crater " + volcanic + "%";
		RTFCommon.LOGGER.info("[RTF volcanoes] {}", result);
		return "volcanoes: " + result;
	}
}
