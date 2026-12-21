package raccoonman.reterraforged.server;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;

/**
 * "rtf snowslope [spots]" (with -Drtf.selftest=true, tools/servertest.sh SNOWSLOPE=<spots>): snow on steep ground of
 * cold biomes by the column's place in its chunk. ReTerraForged takes the snow off steep rock chunk by chunk; a biome
 * mod's snow disks that reach into a neighbouring chunk made earlier (William Wythers' Overhauled Overworld) left snow
 * on that chunk's edges only: bare rock squares with snowy borders on cold mountain sides. On a grid within 6144
 * blocks of 0 0 it takes steep places (the height 8 blocks away at least 8 blocks off) whose surface biome snows, 512
 * blocks apart, builds 6 x 6 chunks around each and, for the steep columns (the ground under the snow 2 blocks or more
 * off a neighbour's) of the inner 4 x 4 chunks, counts those with snow on top: within 1 block of a chunk border
 * against 4 blocks and more inside (edge / inner about 1 when nothing works chunk by chunk). Writes
 * rtf-snowslope-<n>.png per spot: white snow, grey steep without, green flat without.
 */
public final class RTFSnowSlope {
	private static final int AREA = 6;

	private RTFSnowSlope() {
	}

	public static String run(MinecraftServer server, int spots) {
		try {
			return measure(server, spots);
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF snowslope] exception", t);
			return "[RTF snowslope] FAIL exception: " + t;
		}
	}

	private static String measure(MinecraftServer server, int spots) throws Exception {
		ServerLevel level = server.overworld();
		var gen = level.getChunkSource().getGenerator();
		var rs = level.getChunkSource().randomState();
		long t0 = System.nanoTime();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		List<long[]> grid = new ArrayList<>();
		int radius = 6144, step = 64;
		for (int x = -radius; x <= radius; x += step) for (int z = -radius; z <= radius; z += step) {
			long h = (x * 73856093L) ^ (z * 19349663L);
			h = (h ^ (h >>> 29)) * 0x9E3779B97F4A7C15L;
			grid.add(new long[] { h ^ (h >>> 32), x, z });
		}
		grid.sort((a, b) -> Long.compare(a[0], b[0]));
		List<int[]> picked = new ArrayList<>();
		for (long[] g : grid) {
			if (picked.size() >= spots) break;
			int x = (int) g[1], z = (int) g[2];
			int top = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
			if (top <= gen.getSeaLevel() + 8) continue;
			int lo = top, hi = top;
			for (int d = 0; d < 4; d++) {
				int nh = gen.getBaseHeight(x + (d == 0 ? 8 : d == 1 ? -8 : 0), z + (d == 2 ? 8 : d == 3 ? -8 : 0), Heightmap.Types.WORLD_SURFACE_WG, level, rs);
				lo = Math.min(lo, nh);
				hi = Math.max(hi, nh);
			}
			if (hi - lo < 8) continue;
			Holder<Biome> biome = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top), QuartPos.fromBlock(z), rs.sampler());
			if (!biome.value().coldEnoughToSnow(pos.set(x, top, z), gen.getSeaLevel())) continue;
			boolean near = false;
			for (int[] p : picked) near |= Math.abs(p[0] - x) < 512 && Math.abs(p[1] - z) < 512;
			if (near) continue;
			picked.add(new int[] { x, z, top });
		}
		if (picked.isEmpty()) {
			return "[RTF snowslope] FAIL no steep snowy place within " + radius + " blocks";
		}

		long edgeSteep = 0, edgeSnow = 0, innerSteep = 0, innerSnow = 0;
		Map<String, Integer> biomes = new HashMap<>();
		StringBuilder perSpot = new StringBuilder();
		int n = 0;
		for (int[] spot : picked) {
			int cx0 = (spot[0] >> 4) - AREA / 2, cz0 = (spot[1] >> 4) - AREA / 2;
			int size = AREA * 16;
			int[][] ground = new int[size][size];
			boolean[][] snow = new boolean[size][size];
			for (int cx = 0; cx < AREA; cx++) for (int cz = 0; cz < AREA; cz++) {
				ChunkAccess c = level.getChunk(cx0 + cx, cz0 + cz, ChunkStatus.FULL, true);
				for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
					int y = c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
					BlockState state = c.getBlockState(pos.set(x, y, z));
					snow[cx * 16 + x][cz * 16 + z] = state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW);
					int g = y;
					while (g > y - 16 && (c.getBlockState(pos.set(x, g, z)).isAir() || c.getBlockState(pos).is(Blocks.SNOW) || c.getBlockState(pos).is(Blocks.SNOW_BLOCK))) g--;
					ground[cx * 16 + x][cz * 16 + z] = g;
				}
			}
			long es = 0, esn = 0, is = 0, isn = 0;
			BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
			for (int x = 1; x < size - 1; x++) for (int z = 1; z < size - 1; z++) {
				int g = ground[x][z];
				int slope = Math.max(Math.max(Math.abs(g - ground[x + 1][z]), Math.abs(g - ground[x - 1][z])), Math.max(Math.abs(g - ground[x][z + 1]), Math.abs(g - ground[x][z - 1])));
				boolean steep = slope >= 2;
				image.setRGB(x, z, snow[x][z] ? 0xffffff : steep ? 0x707070 : 0x5a6e3c);
				// the inner chunks only: their neighbours are all built
				if (!steep || x < 16 || z < 16 || x >= size - 16 || z >= size - 16) continue;
				int lx = x & 15, lz = z & 15;
				int d = Math.min(Math.min(lx, 15 - lx), Math.min(lz, 15 - lz));
				if (d <= 1) { es++; esn += snow[x][z] ? 1 : 0; }
				else if (d >= 4) { is++; isn += snow[x][z] ? 1 : 0; }
			}
			edgeSteep += es; edgeSnow += esn; innerSteep += is; innerSnow += isn;
			String biome = level.getBiome(pos.set(spot[0], spot[2], spot[1])).unwrapKey().map((key) -> key.identifier().getPath()).orElse("?");
			biomes.merge(biome, 1, Integer::sum);
			perSpot.append(String.format(Locale.ROOT, " [%d %d %s: steep snowy edge %.0f%% inner %.0f%%]", spot[0], spot[1], biome, es == 0 ? 0 : 100.0 * esn / es, is == 0 ? 0 : 100.0 * isn / is));
			Path out = RTFSurfaceMap.outputFile(server, "rtf-snowslope-", String.valueOf(n++), ".png");
			ImageIO.write(image, "png", out.toFile());
		}
		double e = edgeSteep == 0 ? 0 : (double) edgeSnow / edgeSteep, i = innerSteep == 0 ? 0 : (double) innerSnow / innerSteep;
		String r = String.format(Locale.ROOT, "[RTF snowslope] %d spots: steep columns with snow, within 1 block of a chunk border %.1f%% (%d), 4 and more inside %.1f%% (%d), edge/inner %.2f; %d s; biomes %s;%s",
			picked.size(), 100 * e, edgeSteep, 100 * i, innerSteep, i > 0 ? e / i : 0, (System.nanoTime() - t0) / 1_000_000_000L, biomes, perSpot);
		RTFCommon.LOGGER.info(r);
		return r;
	}
}
