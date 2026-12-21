package raccoonman.reterraforged.server;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.tags.RTFBlockTags;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;

/**
 * "rtf highground [spots]" (with -Drtf.selftest=true, tools/servertest.sh HIGHGROUND=<spots>, #52): what the flat high
 * ground is made of. On a grid within 6144 blocks of 0 0 it takes flat places (the height 8 blocks away in four
 * directions at most 3 blocks off) by their height above the sea, up to <spots> per band, 256 blocks apart, builds their
 * chunks and looks at every column's ground under the plants, leaves and snow layers: rock (stone, granite, diorite,
 * andesite...), soil (grass, dirt, podzol), coarse dirt, snow and ice, gravel, sand, terracotta, other; tree trunks per
 * chunk; the share of rock columns whose slope (the tile's gradient) is below the erosion's rock steepness (rock there
 * is from the height alone); the biomes. The places depend on the seed and the terrain only, so runs of two builds on
 * one seed look at the same chunks. Writes rtf-highground-<rtf|vanilla>.txt, a line per band and the spots with the
 * most rock.
 */
public final class RTFHighGround {
	private static final int[] BANDS = { 40, 80, 120, 160 };
	private static final String[] BAND_NAMES = { "40-80", "80-120", "120-160", "160+" };
	private static final String[] KINDS = { "rock", "soil", "coarse", "snow", "gravel", "sand", "terracotta", "other" };

	private RTFHighGround() {
	}

	public static String run(MinecraftServer server, int spots) {
		try {
			return measure(server, spots);
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF highground] exception", t);
			return "[RTF highground] FAIL exception: " + t;
		}
	}

	private static int band(int above) {
		for (int i = BANDS.length - 1; i >= 0; i--) {
			if (above >= BANDS[i]) return i;
		}
		return -1;
	}

	private static String measure(MinecraftServer server, int spots) throws Exception {
		ServerLevel level = server.overworld();
		var gen = level.getChunkSource().getGenerator();
		var rs = level.getChunkSource().randomState();
		GeneratorContext ctx = (Object) rs instanceof RTFRandomState s ? s.generatorContext() : null;
		String kind = ctx != null ? "rtf" : "vanilla";
		int sea = gen.getSeaLevel();
		long t0 = System.nanoTime();

		// the places, in an order that spreads them (a hash of the grid point), the first flat ones of each band
		List<long[]> grid = new ArrayList<>();
		int radius = 6144, step = 64;
		for (int x = -radius; x <= radius; x += step) for (int z = -radius; z <= radius; z += step) {
			long h = (x * 73856093L) ^ (z * 19349663L);
			h = (h ^ (h >>> 29)) * 0x9E3779B97F4A7C15L;
			grid.add(new long[] { h ^ (h >>> 32), x, z });
		}
		grid.sort((a, b) -> Long.compare(a[0], b[0]));
		List<List<int[]>> picked = new ArrayList<>();
		for (int i = 0; i < BANDS.length; i++) picked.add(new ArrayList<>());
		int full = 0;
		for (long[] g : grid) {
			if (full == BANDS.length) break;
			int x = (int) g[1], z = (int) g[2];
			int top = gen.getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
			int b = band(top - sea);
			if (b < 0 || picked.get(b).size() >= spots) continue;
			int lo = top, hi = top;
			for (int d = 0; d < 4; d++) {
				int nx = x + (d == 0 ? 8 : d == 1 ? -8 : 0), nz = z + (d == 2 ? 8 : d == 3 ? -8 : 0);
				int nh = gen.getFirstFreeHeight(nx, nz, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
				lo = Math.min(lo, nh);
				hi = Math.max(hi, nh);
			}
			if (hi - lo > 3) continue;
			boolean near = false;
			for (int[] p : picked.get(b)) near |= Math.abs(p[0] - x) < 256 && Math.abs(p[1] - z) < 256;
			if (near) continue;
			picked.get(b).add(new int[] { x, z, top });
			if (picked.get(b).size() == spots) full++;
		}

		List<String> lines = new ArrayList<>();
		lines.add("# " + kind + " world, seed " + level.getSeed() + ", up to " + spots + " flat spots per band within " + radius + " blocks, one chunk each");
		List<String> rocky = new ArrayList<>();
		StringBuilder summary = new StringBuilder();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int b = 0; b < BANDS.length; b++) {
			long[] kinds = new long[KINDS.length];
			long columns = 0, trunks = 0, rockFlat = 0, rockCount = 0;
			Map<String, Integer> biomes = new HashMap<>();
			for (int[] spot : picked.get(b)) {
				int cx = spot[0] >> 4, cz = spot[1] >> 4;
				ChunkAccess c = level.getChunk(cx, cz, ChunkStatus.FULL, true);
				Tile.Chunk tile = ctx != null ? ctx.cache.provideAtChunk(cx, cz).getChunkReader(cx, cz) : null;
				long[] spotKinds = new long[KINDS.length];
				long spotColumns = 0;
				for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
					int wx = cx * 16 + x, wz = cz * 16 + z;
					int y = c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
					BlockState ground = null;
					boolean trunk = false;
					for (; y > level.getMinY(); y--) {
						BlockState state = c.getBlockState(pos.set(wx, y, wz));
						if (state.isAir() || state.is(BlockTags.LEAVES) || state.is(Blocks.SNOW) || state.is(Blocks.VINE)) continue;
						if (state.is(BlockTags.LOGS)) {
							BlockState below = c.getBlockState(pos.set(wx, y - 1, wz));
							if (state.getOptionalValue(RotatedPillarBlock.AXIS).orElse(Direction.Axis.Y) == Direction.Axis.Y && !below.is(BlockTags.LOGS) && !below.isAir() && !below.is(BlockTags.LEAVES)) {
								trunk = true;
							}
							continue;
						}
						if (!state.getFluidState().isEmpty()) break;
						if (state.getCollisionShape(c, pos).isEmpty()) continue;
						ground = state;
						break;
					}
					if (ground == null) continue;
					int k = classify(ground);
					kinds[k]++;
					spotKinds[k]++;
					columns++;
					spotColumns++;
					if (trunk) trunks++;
					if (k == 0) {
						rockCount++;
						if (tile != null) {
							Cell cell = tile.getCell(x, z);
							// below the erosion's rock steepness of the default preset (0.65): rock from the height alone
							if (cell.gradient < 0.6F) rockFlat++;
						}
					}
					biomes.merge(level.getBiome(pos.set(wx, y + 1, wz)).unwrapKey().map((key) -> key.identifier().getPath()).orElse("?"), 1, Integer::sum);
				}
				// every spot 80 blocks above the sea or higher, and the rocky ones below
				if (spotColumns > 0 && (b >= 1 || spotKinds[0] * 2 >= spotColumns) && rocky.size() < 60) {
					String biome = level.getBiome(pos.set(spot[0], spot[2], spot[1])).unwrapKey().map((key) -> key.identifier().getPath()).orElse("?");
					rocky.add(String.format(Locale.ROOT, "  spot %s: %d %d %d %s rock=%d%% soil=%d%% snow=%d%%", BAND_NAMES[b], spot[0], spot[2], spot[1], biome, spotKinds[0] * 100 / spotColumns, spotKinds[1] * 100 / spotColumns, spotKinds[3] * 100 / spotColumns));
				}
			}
			long n = Math.max(1, columns);
			StringBuilder line = new StringBuilder(String.format(Locale.ROOT, "band %s: spots=%d", BAND_NAMES[b], picked.get(b).size()));
			for (int k = 0; k < KINDS.length; k++) line.append(String.format(Locale.ROOT, " %s=%.1f%%", KINDS[k], 100.0 * kinds[k] / n));
			line.append(String.format(Locale.ROOT, " trunks/chunk=%.1f rockNotSteep=%.0f%%", trunks * 256.0 / n, rockCount == 0 ? 0.0 : 100.0 * rockFlat / rockCount));
			StringBuilder top = new StringBuilder(" biomes:");
			biomes.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(6)
				.forEach((e) -> top.append(String.format(Locale.ROOT, " %s %.0f%%", e.getKey(), 100.0 * e.getValue() / n)));
			line.append(top);
			lines.add(line.toString());
			RTFCommon.LOGGER.info("[RTF highground/band] {} {}", kind, line);
			summary.append(String.format(Locale.ROOT, " %s rock=%.0f%% soil=%.0f%% trunks=%.1f;", BAND_NAMES[b], 100.0 * kinds[0] / n, 100.0 * kinds[1] / n, trunks * 256.0 / n));
		}
		lines.addAll(rocky);
		Files.write(server.getServerDirectory().resolve("rtf-highground-" + kind + ".txt"), lines);
		long ms = (System.nanoTime() - t0) / 1_000_000;
		return String.format(Locale.ROOT, "[RTF highground] %s%s (%d ms)", kind, summary, ms);
	}

	private static int classify(BlockState state) {
		if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM) || state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.MUD)) return 1;
		if (state.is(Blocks.COARSE_DIRT)) return 2;
		if (state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW) || state.is(BlockTags.ICE)) return 3;
		if (state.is(Blocks.GRAVEL)) return 4;
		if (state.is(BlockTags.SAND) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE) || state.is(Blocks.SMOOTH_SANDSTONE) || state.is(Blocks.SMOOTH_RED_SANDSTONE)) return 5;
		if (BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().endsWith("terracotta")) return 6;
		if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(RTFBlockTags.ROCK) || state.is(Blocks.CALCITE) || state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE)) return 0;
		return 7;
	}
}
