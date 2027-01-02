package raccoonman.reterraforged.server;

import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import javax.imageio.ImageIO;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.sky.FloatingLand;
import raccoonman.reterraforged.world.worldgen.sky.SkyIslands;

/**
 * "rtf places sky_island": the chunks around the nearest group built: whether its water lies still, what grows there and in
 * which biome. "rtf places floating": a floating world: a map of it, chunks built around the spawn, the structures there and
 * where the spawn is. Both with a view from above and two cuts (rtf-place-<kind>.png).
 */
final class RTFSkyTest {
	private static final int[][] SIDES = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 0, 1 }, { 0, 0, -1 }, { 0, -1, 0 } };

	private RTFSkyTest() {
	}

	// blocks motion: a fluid's own block does not (blocksMotion was renamed in 26.3)
	private static boolean solid(BlockState state) {
		return Heightmap.Types.MOTION_BLOCKING.isOpaque().test(state) && !(state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock);
	}

	static String run(MinecraftServer server, ServerLevel level, GeneratorContext ctx, String kind, int midX, int midZ, int chunks) throws java.io.IOException {
		boolean floating = ctx.generator.getHeightmap().floatingLand() != null;
		int cx0 = (midX >> 4) - chunks / 2, cz0 = (midZ >> 4) - chunks / 2, sea = ctx.levels.waterY;
		for (int i = -1; i <= chunks; i++) for (int j = -1; j <= chunks; j++) level.getChunk(cx0 + i, cz0 + j, ChunkStatus.FULL, true);
		int from = floating ? level.dimensionType().minY() : sea + 4, top = from + level.dimensionType().height() - (from - level.dimensionType().minY());
		int rock = 0, water = 0, leaks = 0, ground = 0, empty = 0;
		Map<String, Integer> tops = new TreeMap<>(), biomes = new TreeMap<>(), structures = new TreeMap<>(), plants = new TreeMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < chunks; i++) for (int j = 0; j < chunks; j++) {
			ChunkAccess chunk = level.getChunk(cx0 + i, cz0 + j);
			chunk.getAllStarts().forEach((structure, start) -> {
				if (start.isValid()) structures.merge(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getKey(structure).getPath() + "@" + start.getBoundingBox().minY(), 1, Integer::sum);
			});
			// the vanilla springs in the rock run, its ponds do not
			SkyIslands.SkyChunk ponds = floating ? null : ctx.skyIslands.at(ctx.generator.getHeightmap(), cx0 + i, cz0 + j);
			if (ponds != null && ponds.group == null) ponds = null;
			for (int k = 0; k < 256; k++) {
				int x = (cx0 + i << 4) + (k & 15), z = (cz0 + j << 4) + (k >> 4);
				boolean any = false;
				for (int y = from; y < top; y++) {
					BlockState state = chunk.getBlockState(pos.set(x, y, z));
					if (state.isAir()) continue;
					if (!state.getFluidState().isEmpty() && !solid(state)) {
						water++;
						if (state.getFluidState().isSource() && ponds != null && SkyIslands.SkyChunk.is(ponds.water[k])) {
							for (int[] side : SIDES) {
								if (!level.getBlockState(pos.set(x + side[0], y + side[1], z + side[2])).isAir()) continue;
								if (++leaks < 6) RTFCommon.LOGGER.info("[RTF places] open side of {} at {} {} {}", name(state), x, y, z);
							}
						}
						continue;
					}
					if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || !solid(state)) {
						plants.merge(name(state), 1, Integer::sum);
						continue;
					}
					rock++;
					any = true;
				}
				int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, k & 15, k >> 4);
				if (any && y >= from) {
					ground++;
					tops.merge(name(chunk.getBlockState(pos.set(x, y, z))), 1, Integer::sum);
					biomes.merge(level.getBiome(pos).unwrapKey().get().identifier().getPath(), 1, Integer::sum);
				} else {
					empty++;
				}
			}
		}
		image(server, level, kind, cx0 << 4, cz0 << 4, chunks * 16, floating ? from : sea - 30, floating ? 280 : 230, midX, midZ);
		int off = offLand(level, ctx, cx0 << 4, cz0 << 4, chunks * 16);
		String more = "";
		if (floating) {
			map(server, ctx);
			BlockPos spawn = level.getRespawnData().pos();
			more = String.format(Locale.ROOT, "; spawn %s on %s", spawn.toShortString(), name(level.getBlockState(spawn.below())));
		}
		return String.format(Locale.ROOT, "[RTF places] %s %s at %d %d: %d columns of ground, %d of nothing, %d rock, %d water, %d open sides, %d %% of the land off; top %s; biomes %s; plants %s; structures %s%s", kind, leaks > 0 || ground == 0 || off > 30 ? "FAIL" : "ok", midX, midZ, ground, empty, rock, water, leaks, off, tops, biomes, plants, structures, more);
	}

	// % of the columns whose ground is not where the land has it: a shape must not move the ground (one once cut it off in steps of 8)
	private static int offLand(ServerLevel level, GeneratorContext ctx, int minX, int minZ, int size) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		Cell cell = new Cell();
		int off = 0, all = 0;
		for (int x = minX + 2; x < minX + size; x += 4) for (int z = minZ + 2; z < minZ + size; z += 4) {
			ctx.lookup.applyCell(cell.reset(), x, z, true, false);
			if (FloatingLand.isVoid(cell)) continue;
			int land = ctx.levels.scale(cell.height), y = land + 10;
			for (; y > level.dimensionType().minY(); y--) {
				BlockState state = level.getBlockState(pos.set(x, y, z));
				if (solid(state) && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) break;
			}
			all++;
			if (Math.abs(y - land) > 2) off++;
		}
		return 100 * off / Math.max(1, all);
	}

	private static String name(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	private static int color(BlockState state) {
		return state.isAir() ? 0xDCEBFF : !state.getFluidState().isEmpty() ? 0x3060E0 : state.getBlock().defaultMapColor().col;
	}

	private static void image(MinecraftServer server, ServerLevel level, String kind, int minX, int minZ, int size, int bottom, int height, int midX, int midZ) throws java.io.IOException {
		BufferedImage image = new BufferedImage(size * 3 + 8, Math.max(size, height), BufferedImage.TYPE_INT_RGB);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int a = 0; a < size; a++) {
			for (int b = 0; b < size; b++) {
				int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, minX + a, minZ + b) - 1;
				int color = color(level.getBlockState(pos.set(minX + a, y, minZ + b))), beside = level.getHeight(Heightmap.Types.WORLD_SURFACE, minX + a - 1, minZ + b) - 1;
				image.setRGB(a, b, y < level.dimensionType().minY() ? 0xDCEBFF : y > beside ? color : y < beside ? (color >> 1 & 0x7F7F7F) + (color >> 2 & 0x3F3F3F) : color - (color >> 3 & 0x1F1F1F));
			}
			for (int b = 0; b < height; b++) {
				image.setRGB(size + 4 + a, b, color(level.getBlockState(pos.set(minX + a, bottom + height - 1 - b, midZ))));
				image.setRGB(size * 2 + 8 + a, b, color(level.getBlockState(pos.set(midX, bottom + height - 1 - b, minZ + a))));
			}
		}
		ImageIO.write(image, "png", RTFSurfaceMap.outputFile(server, "rtf-place-", kind, ".png").toFile());
	}

	// 6 km of it: where there is land, lighter the higher, and how deep it goes
	private static void map(MinecraftServer server, GeneratorContext ctx) throws java.io.IOException {
		int size = 768, step = 8, land = 0;
		BufferedImage image = new BufferedImage(size * 2 + 4, size, BufferedImage.TYPE_INT_RGB);
		FloatingLand floating = ctx.generator.getHeightmap().floatingLand();
		Cell cell = new Cell();
		for (int a = 0; a < size; a++) for (int b = 0; b < size; b++) {
			int x = (a - size / 2) * step, z = (b - size / 2) * step;
			ctx.generator.getHeightmap().applyGroundColumn(cell.reset(), x, z);
			boolean none = FloatingLand.isVoid(cell);
			if (!none) land++;
			int y = ctx.levels.scale(cell.height), deep = none ? 0 : y - floating.bottom(cell, x, z);
			image.setRGB(a, b, none ? 0xB0CDEB : 0x204010 + 0x010101 * Math.min(180, Math.max(0, y - 60)));
			image.setRGB(size + 4 + a, b, none ? 0xB0CDEB : 0x010101 * Math.min(255, deep * 2));
		}
		ImageIO.write(image, "png", RTFSurfaceMap.outputFile(server, "rtf-place-", "floating-map", ".png").toFile());
		RTFCommon.LOGGER.info("[RTF places] floating world: {} % land", 100 * land / size / size);
	}
}
