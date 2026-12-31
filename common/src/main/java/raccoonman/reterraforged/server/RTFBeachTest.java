package raccoonman.reterraforged.server;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.WorldLookup;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainCategory;

/**
 * "rtf beaches [radius]" (with -Drtf.selftest=true, tools/servertest.sh BEACHES=<radius>): how wide the beaches are, in the
 * biomes of the chunks (from the tiles, as in the chunks being generated). A grid every 4 blocks: the length of the coast from
 * the borders between the sea's biomes and the others along its lines, the beaches' area over that length, and the share of the
 * coast's points on the sea's border that are a beach. In a ReTerraForged world also why low land by the sea has no beach.
 */
public final class RTFBeachTest {
	private static final int STEP = 4, SEA = 1, BEACH = 2, STONY = 3;

	private RTFBeachTest() {
	}

	public static String run(MinecraftServer server, int radius) {
		try {
			String r = test(server.overworld(), radius);
			RTFCommon.LOGGER.info(r);
			return r;
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF beaches] exception", t);
			return "[RTF beaches] FAIL exception: " + t;
		}
	}

	private static String test(ServerLevel level, int radius) {
		var random = level.getChunkSource().randomState();
		var source = level.getChunkSource().getGenerator().getBiomeSource();
		var ctx = (Object) random instanceof RTFRandomState s ? s.generatorContext() : null;
		int size = 2 * radius / STEP, quartY = QuartPos.fromBlock(level.getSeaLevel() + 1);
		byte[][] kinds = new byte[size][size];
		Map<String, Integer> why = new TreeMap<>();
		// by tiles: 32 lines are 128 blocks
		IntStream.range(0, (size + 31) / 32).parallel().forEach((strip) -> {
			Map<String, Integer> here = new TreeMap<>();
			Cell cell = new Cell();
			var resolver = source.createResolver(random.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED));
			WorldLookup.beginStructureGeneration();
			try {
				for (int part = 0; part < size; part += 32) for (int a = strip * 32; a < Math.min(size, strip * 32 + 32); a++) for (int b = part; b < Math.min(size, part + 32); b++) {
					int x = a * STEP - radius, z = b * STEP - radius;
					Holder<Biome> biome = resolver.getNoiseBiome(QuartPos.fromBlock(x), quartY, QuartPos.fromBlock(z));
					kinds[a][b] = (byte) (biome.is(BiomeTags.IS_OCEAN) ? SEA : biome.is(BiomeTags.IS_BEACH) ? BEACH : biome.is(Biomes.STONY_SHORE) ? STONY : 0);
					if (ctx == null || kinds[a][b] == SEA || kinds[a][b] == BEACH) continue;
					ctx.lookup.applyCell(cell.reset(), x, z, true, true);
					var points = ctx.preset.world().controlPoints;
					if (cell.height <= ctx.levels.water || cell.continentEdge >= points.inland || cell.height > ctx.levels.water(8)) continue;
					String reason = kinds[a][b] == STONY ? "stony" : cell.terrain.getDelegate() != TerrainCategory.BEACH ? (cell.continentEdge < points.beach ? "terrain " + cell.terrain.getName() : "past the beach point")
						: cell.height + cell.beachNoise >= ctx.levels.water(5) ? "high" : cell.temperature > 0.55F ? "hot" : cell.weirdness >= 0.0F ? "weirdness" : "erosion " + (cell.erosion < 0.05F ? "low" : "other");
					here.merge(reason, 1, Integer::sum);
				}
			} finally {
				WorldLookup.endStructureGeneration();
			}
			synchronized (why) {
				here.forEach((k, v) -> why.merge(k, v, Integer::sum));
			}
		});
		long sea = 0, beach = 0, stony = 0, border = 0, beachBorder = 0, stonyBorder = 0;
		for (int a = 0; a < size; a++) for (int b = 0; b < size; b++) {
			int kind = kinds[a][b];
			if (kind == SEA) sea++;
			if (kind == BEACH) beach++;
			if (kind == STONY) stony++;
			for (int side = 0; side < 2; side++) {
				if (side == 0 ? a + 1 == size : b + 1 == size) continue;
				int next = side == 0 ? kinds[a + 1][b] : kinds[a][b + 1];
				if ((kind == SEA) == (next == SEA)) continue;
				border++;
				int land = kind == SEA ? next : kind;
				if (land == BEACH) beachBorder++;
				if (land == STONY) stonyBorder++;
			}
		}
		// the crossings of a grid's lines both ways are 4 / pi of the length over the step
		double length = border * STEP * Math.PI / 4;
		return String.format(Locale.ROOT, "[RTF beaches] %s radius %d: sea %.1f%%, coast %.1f km, beach %.1f%% of it, stony %.1f%%; beach area %.3f km2, %.1f blocks wide over the whole coast, %.1f where there is one; stony %.3f km2; low land by the sea without a beach %s",
			ctx != null ? "rtf" : "vanilla", radius, 100.0 * sea / size / size, length / 1000, 100.0 * beachBorder / Math.max(1, border), 100.0 * stonyBorder / Math.max(1, border), beach * 16 / 1e6, beach * 16 / Math.max(1, length),
			beach * 16 / Math.max(1, length * beachBorder / Math.max(1, border)), stony * 16 / 1e6, why);
	}
}
