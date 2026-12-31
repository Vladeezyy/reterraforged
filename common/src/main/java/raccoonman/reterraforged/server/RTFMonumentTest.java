package raccoonman.reterraforged.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;

/**
 * "rtf monuments <radius>" (with -Drtf.selftest=true): how many ocean monuments the world has against its ocean (#80), in a
 * vanilla world too. Every place of the structure set's grid within the radius of 0 0 is tried as the game does (the
 * biomes around it), no chunk is built.
 */
public final class RTFMonumentTest {
	private RTFMonumentTest() {
	}

	public static String run(MinecraftServer server, int radius) {
		ServerLevel level = server.overworld();
		var state = level.getChunkSource().getGeneratorState();
		var gen = level.getChunkSource().getGenerator();
		var rs = level.getChunkSource().randomState();
		String kind = (Object) rs instanceof RTFRandomState s && s.generatorContext() != null ? "rtf" : "vanilla";
		var set = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getOrThrow(BuiltinStructureSets.OCEAN_MONUMENTS).value();
		RandomSpreadStructurePlacement placement = (RandomSpreadStructurePlacement) set.placement();
		Structure structure = set.structures().get(0).structure().value();
		int cells = radius / 16 / placement.spacing();
		List<ChunkPos> found = IntStream.rangeClosed(-cells, cells).parallel().boxed().flatMap((a) -> {
			List<ChunkPos> row = new ArrayList<>();
			for (int b = -cells; b <= cells; b++) {
				ChunkPos pos = placement.getPotentialStructureChunk(state.getLevelSeed(), a * placement.spacing(), b * placement.spacing());
				if (structure.findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), gen, gen.getBiomeSource(), rs.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED), rs, server.getStructureTemplateManager(), state.getLevelSeed(), pos, level, structure.biomes()::contains)).isPresent()) row.add(pos);
			}
			return row.stream();
		}).toList();
		int step = 128;
		long[] sea = IntStream.rangeClosed(-radius / step, radius / step).parallel().mapToObj((a) -> {
			long[] n = new long[3];
			var resolver = gen.getBiomeSource().createResolver(rs.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED));
			for (int b = -radius / step; b <= radius / step; b++) {
				Holder<Biome> biome = resolver.getNoiseBiome(QuartPos.fromBlock(a * step), QuartPos.fromBlock(level.getSeaLevel()), QuartPos.fromBlock(b * step));
				n[0]++;
				if (biome.is(BiomeTags.IS_OCEAN)) n[1]++;
				if (biome.is(BiomeTags.IS_DEEP_OCEAN)) n[2]++;
			}
			return n;
		}).reduce(new long[3], (x, y) -> new long[] { x[0] + y[0], x[1] + y[1], x[2] + y[2] });
		// the way from each to its nearest one
		List<Double> near = new ArrayList<>();
		for (ChunkPos p : found) {
			double best = Double.MAX_VALUE;
			for (ChunkPos q : found) if (p != q) best = Math.min(best, Math.hypot(p.x() - q.x(), p.z() - q.z()) * 16);
			near.add(best);
		}
		near.sort(null);
		int all = (2 * cells + 1) * (2 * cells + 1);
		double area = Math.pow(2.0 * radius / 1000.0, 2);
		String r = String.format(Locale.ROOT, "[RTF monuments] %s radius %d: spacing %d separation %d, %d monuments of %d places (%.1f %%), %.2f per 1000 x 1000 blocks, %.2f per 1000 x 1000 of ocean, %.2f of deep ocean; ocean %.1f %% deep %.1f %% of the world; to the nearest: median %.0f blocks",
			kind, radius, placement.spacing(), placement.separation(), found.size(), all, 100.0 * found.size() / all, found.size() / area, found.size() / (area * sea[1] / sea[0]), found.size() / (area * sea[2] / sea[0]), 100.0 * sea[1] / sea[0], 100.0 * sea[2] / sea[0], near.isEmpty() ? 0.0 : near.get(near.size() / 2));
		RTFCommon.LOGGER.info(r);
		return r;
	}
}
