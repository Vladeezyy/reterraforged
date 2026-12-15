package raccoonman.reterraforged.server;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;

/**
 * "rtf biomeshare [step] [radius]" (with -Drtf.selftest=true): the share of the land each biome has at the surface, on a
 * grid from the generator and the biome source, no chunk built (65 000 points in seconds, where counting with vanilla
 * commands needs the chunks loaded). Land: not an ocean, river, beach, stony shore or mushroom island. The same command
 * in a vanilla world is the reference. Writes rtf-biomeshare-<rtf|vanilla>.txt in the server folder and prints
 * "[RTF biomeshare] <rtf|vanilla> land=N is_forest=F% is_taiga=T% forest=..% plains=..%".
 */
public final class RTFBiomeShare {

	private RTFBiomeShare() {
	}

	public static String run(MinecraftServer server, int step, int radius) {
		try {
			return count(server, step, radius);
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF biomeshare] exception", t);
			return "[RTF biomeshare] FAIL exception: " + t;
		}
	}

	private static String count(MinecraftServer server, int step, int radius) throws Exception {
		ServerLevel level = server.overworld();
		var gen = level.getChunkSource().getGenerator();
		var rs = level.getChunkSource().randomState();
		var source = gen.getBiomeSource();
		String kind = (Object) rs instanceof RTFRandomState s && s.generatorContext() != null ? "rtf" : "vanilla";

		// one uncached climate sampler and biome resolver for the whole grid (26.3: RandomState has no shared sampler)
		var resolver = source.createResolver(rs.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED));
		Map<String, Integer> counts = new HashMap<>();
		int total = 0, land = 0, forest = 0, taiga = 0;
		long t0 = System.nanoTime();
		for (int x = -radius; x <= radius; x += step) {
			for (int z = -radius; z <= radius; z += step) {
				int top = gen.getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
				Holder<Biome> biome = resolver.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top), QuartPos.fromBlock(z));
				total++;
				if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_BEACH) || biome.is(Biomes.STONY_SHORE) || biome.is(Biomes.MUSHROOM_FIELDS)) {
					continue;
				}
				land++;
				if (biome.is(BiomeTags.IS_FOREST)) forest++;
				if (biome.is(BiomeTags.IS_TAIGA)) taiga++;
				counts.merge(biome.unwrapKey().map((key) -> key.identifier().toString()).orElse("?"), 1, Integer::sum);
			}
		}
		long ms = (System.nanoTime() - t0) / 1_000_000;
		final int landCount = Math.max(1, land);

		List<String> lines = new ArrayList<>();
		lines.add("# " + kind + " world, seed " + level.getSeed() + ", grid step " + step + " radius " + radius + ": " + total + " points, " + land + " land, " + ms + " ms");
		lines.add(String.format("%-40s %7d %6.2f%%", "#minecraft:is_forest", forest, 100.0 * forest / landCount));
		lines.add(String.format("%-40s %7d %6.2f%%", "#minecraft:is_taiga", taiga, 100.0 * taiga / landCount));
		counts.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
			.forEach((e) -> lines.add(String.format("%-40s %7d %6.2f%%", e.getKey(), e.getValue(), 100.0 * e.getValue() / landCount)));
		Path file = server.getServerDirectory().resolve("rtf-biomeshare-" + kind + ".txt");
		Files.write(file, lines);
		lines.forEach((line) -> RTFCommon.LOGGER.info("[RTF biomeshare] {}", line));

		return String.format("[RTF biomeshare] %s land=%d is_forest=%.2f%% is_taiga=%.2f%% forest=%.2f%% plains=%.2f%% (%d ms)", kind, land,
			100.0 * forest / landCount, 100.0 * taiga / landCount, 100.0 * counts.getOrDefault("minecraft:forest", 0) / landCount,
			100.0 * counts.getOrDefault("minecraft:plains", 0) / landCount, ms);
	}
}
