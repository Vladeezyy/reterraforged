package raccoonman.reterraforged.server;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.core.Direction;
import raccoonman.reterraforged.RTFCommon;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.feature.BeachesFeature;
import raccoonman.reterraforged.world.worldgen.feature.BouldersFeature;
import raccoonman.reterraforged.world.worldgen.feature.GroundUtils;
import raccoonman.reterraforged.world.worldgen.feature.WindfallFeature;

/**
 * "rtf groundcover [biome biome ...]" (with -Drtf.selftest=true): builds 14 x 14 chunks in some biomes and counts the fallen trees and the
 * groups of boulders in them, with places to look at. A lying log with nothing but air under it for more than two
 * blocks in a row fails the test.
 */
public final class RTFGroundCoverTest {
	private static final int CHUNKS = 14;
	private static final String[] BIOMES = { "forest", "taiga", "old_growth_pine_taiga", "dark_forest", "jungle", "birch_forest", "savanna", "plains", "desert", "windswept_hills", "stony_peaks", "snowy_taiga" };

	private RTFGroundCoverTest() {
	}

	/**
	 * "rtf groundcover villages": the villages nearest to places around the spawn are generated; no block of a boulder or
	 * a fallen tree may be inside a house (the pieces but the streets, whose boxes are mostly open ground).
	 */
	private static String villages(ServerLevel level) {
		var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		var tag = structures.getOrThrow(StructureTags.VILLAGE);
		Set<BlockPos> seen = new HashSet<>();
		int houses = 0, hit = 0, inHouses = 0, onStreets = 0, near = 0;
		for (int i = 0; i < 9; i++) {
			BlockPos from = new BlockPos((i % 3 - 1) * 3000, 80, (i / 3 - 1) * 3000);
			var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, tag, from, 3, false);
			if (found == null || !seen.add(found.getFirst())) {
				continue;
			}
			var start = level.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(found.getSecond().value());
			if (start == null || start.getPieces().isEmpty()) {
				continue;
			}
			GroundUtils.takeWritten();
			var box = start.getBoundingBox();
			for (int x = (box.minX() >> 4) - 1; x <= (box.maxX() >> 4) + 1; x++) for (int z = (box.minZ() >> 4) - 1; z <= (box.maxZ() >> 4) + 1; z++) level.getChunk(x, z, ChunkStatus.FULL, true);
			List<BlockPos> written = GroundUtils.takeWritten();
			near += (int) written.stream().filter(p -> box.isInside(p)).count();
			for (var piece : start.getPieces()) {
				boolean street = piece.toString().contains("street") || piece instanceof PoolElementStructurePiece pool && pool.getElement().toString().contains("streets/");
				List<BlockPos> inside = written.stream().filter(p -> piece.getBoundingBox().isInside(p)).toList();
				if (street) {
					onStreets += inside.size();
					continue;
				}
				houses++;
				if (!inside.isEmpty()) {
					hit++;
					inHouses += inside.size();
					RTFCommon.LOGGER.info("[RTF groundcover] {} blocks in {} at {}, first {} {}", inside.size(), piece instanceof PoolElementStructurePiece pool ? pool.getElement() : piece, piece.getBoundingBox().getCenter().toShortString(), inside.get(0).toShortString(), level.getBlockState(inside.get(0)));
				}
			}
		}
		String result = String.format(Locale.ROOT, "[RTF groundcover] %s villages: %d villages, %d houses and decorations, %d of them with %d blocks of boulders or trees inside, %d blocks in the streets' boxes, %d in the villages' boxes", hit == 0 ? "PASS" : "FAIL", seen.size(), houses, hit, inHouses, onStreets, near);
		RTFCommon.LOGGER.info(result);
		return result;
	}

	/**
	 * "rtf groundcover beaches" (shingleBeaches and blackBeaches 1): the beaches nearest to the spawn that should have
	 * shingle or black sand are generated and have it, and none of the powder was made concrete by the sea.
	 */
	private static String beaches(ServerLevel level) {
		GeneratorContext ctx = ((RTFRandomState) (Object) level.getChunkSource().randomState()).generatorContext();
		var heightmap = ctx.generator.getHeightmap();
		List<ChunkPos> coasts = new ArrayList<>();
		Cell cell = new Cell();
		for (int x = -6000; x <= 6000; x += 48) for (int z = -6000; z <= 6000; z += 48) {
			cell.reset();
			heightmap.applyColumn(cell, x, z, true);
			int y = ctx.levels.scale(cell.height);
			if (cell.continentEdge < heightmap.controlPoints().beach && cell.terrain.isCoast() && y >= ctx.levels.waterY && y <= ctx.levels.waterY + 3) coasts.add(new ChunkPos(x >> 4, z >> 4));
		}
		coasts.sort(java.util.Comparator.comparingInt(p -> p.x() * p.x() + p.z() * p.z()));
		int bad = 0;
		StringBuilder result = new StringBuilder(coasts.size() + " coasts");
		for (boolean black : new boolean[] { false, true }) {
			int found = 0, changed = 0, concrete = 0;
			long time = 0L;
			StringBuilder cameras = new StringBuilder();
			for (ChunkPos coast : coasts) {
				if (found == 5) break;
				if (BeachesFeature.at(ctx, coast.x(), coast.z(), black) < 1.0F || !black && BeachesFeature.at(ctx, coast.x(), coast.z(), true) > 0.0F) continue;
				long start = System.nanoTime();
				int here = 0, sand = 0;
				java.util.Map<String, Integer> left = new java.util.TreeMap<>();
				for (int i = 0; i < 9; i++) {
					// the edge of such a coast goes over into sand
					if (BeachesFeature.at(ctx, coast.x() + i % 3 - 1, coast.z() + i / 3 - 1, black) < 1.0F) continue;
					ChunkAccess chunk = level.getChunk(coast.x() + i % 3 - 1, coast.z() + i / 3 - 1, ChunkStatus.FULL, true);
					for (int c = 0; c < 256; c++) {
						int y = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, c & 15, c >> 4);
						// the beach itself: vanilla lays patches of sand under water later (disk_sand)
						if (y <= ctx.levels.waterY || y > ctx.levels.waterY + 6) continue;
						BlockState state = chunk.getBlockState(new BlockPos(c & 15, y, c >> 4));
						if (state.is(BlockTags.SAND)) {
							sand++;
							left.merge(level.getBiome(new BlockPos(chunk.getPos().getBlockX(c & 15), y, chunk.getPos().getBlockZ(c >> 4))).getRegisteredName(), 1, Integer::sum);
						}
						if (state.is(Blocks.CONCRETE.black()) || state.is(Blocks.CONCRETE.gray())) concrete++;
						if (black ? state.is(Blocks.CONCRETE_POWDER.black()) || state.is(Blocks.BLACKSTONE) : state.is(Blocks.GRAVEL)) here++;
					}
				}
				time += System.nanoTime() - start;
				if (here + sand < 60) continue;
				found++;
				changed += here > sand ? 1 : 0;
				cameras.append(' ').append(coast.getMiddleBlockX()).append(',').append(coast.getMiddleBlockZ()).append(" (").append(here).append(" of ").append(here + sand).append(sand > here ? ", sand in " + left : "").append(')');
			}
			if (changed < found || concrete > 0) bad++;
			result.append(String.format(Locale.ROOT, "; %s: %d of %d, %d concrete, %.1f ms a chunk:%s", black ? "black" : "shingle", changed, found, concrete, found == 0 ? 0.0 : time / 1.0E6 / 9 / found, cameras));
		}
		String line = "[RTF groundcover] " + (bad == 0 ? "PASS " : "FAIL ") + "beaches: " + result;
		RTFCommon.LOGGER.info(line);
		return line;
	}

	public static String run(MinecraftServer server, String only) {
		ServerLevel level = server.overworld();
		if ("beaches".equals(only)) {
			return beaches(level);
		}
		if ("villages".equals(only)) {
			return villages(level);
		}
		int trees = 0, hanging = 0;
		for (String name : BIOMES) {
			if (only != null && !List.of(only.split(" ")).contains(name)) {
				continue;
			}
			ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(name));
			Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(b -> b.is(key), new BlockPos(0, 100, 0), 6400, 32, 64);
			if (found == null) {
				RTFCommon.LOGGER.info("[RTF groundcover] {} not found", name);
				continue;
			}
			WindfallFeature.PLACED.clear();
			WindfallFeature.BRANCHES.clear();
			BouldersFeature.PLACED.clear();
			BouldersFeature.SCREE.clear();
			int cx = found.getFirst().getX() >> 4, cz = found.getFirst().getZ() >> 4;
			long time = System.nanoTime();
			for (int x = 0; x < CHUNKS; x++) for (int z = 0; z < CHUNKS; z++) level.getChunk(cx + x - CHUNKS / 2, cz + z - CHUNKS / 2, ChunkStatus.FULL, true);
			time = System.nanoTime() - time;
			List<WindfallFeature.Placed> felled = new ArrayList<>(WindfallFeature.PLACED);
			List<BlockPos> rocks = new ArrayList<>(BouldersFeature.PLACED);
			trees += felled.size();
			for (WindfallFeature.Placed tree : felled) {
				String bad = hangs(level, tree);
				if (bad != null) {
					hanging++;
					RTFCommon.LOGGER.info("[RTF groundcover] hanging log at {} (tree {})", bad, tree.pos().toShortString());
				}
			}
			List<BlockPos> branches = new ArrayList<>(WindfallFeature.BRANCHES);
			for (BlockPos branch : branches) {
				boolean held = false;
				// on a log, or on a rock: vanilla's boulders of a neighbour chunk replace whatever is there, the trunk too
				for (Direction direction : Direction.values()) {
					BlockState next = level.getBlockState(branch.relative(direction));
					held |= next.is(BlockTags.BLOCKS_MOTION) && !next.is(BlockTags.LEAVES);
				}
				if (!held && level.getBlockState(branch).is(BlockTags.LOGS)) {
					hanging++;
					RTFCommon.LOGGER.info("[RTF groundcover] loose branch at {}", branch.toShortString());
				}
			}
			List<BlockPos> scree = new ArrayList<>(BouldersFeature.SCREE);
			RTFCommon.LOGGER.info(String.format(Locale.ROOT, "[RTF groundcover] %s: %d fallen trees, %d groups of boulders, %d big rocks under slopes, %d columns with a lying log, %.1f ms a chunk; cameras tree=%s boulder=%s scree=%s", name, felled.size(), rocks.size(), scree.size(), lying(level, cx - CHUNKS / 2, cz - CHUNKS / 2), time / 1.0e6 / (CHUNKS * CHUNKS), camera(level, felled.stream().map(RTFGroundCoverTest::points).toList(), 11.0), camera(level, rocks(rocks), 13.0), camera(level, rocks(scree), 16.0)));
		}
		String result = "[RTF groundcover] " + (hanging == 0 ? "PASS " : "FAIL ") + trees + " fallen trees, " + hanging + " hang in the air";
		RTFCommon.LOGGER.info(result);
		return result;
	}

	// logs on their side right on the ground, of any mod
	private static int lying(ServerLevel level, int minX, int minZ) {
		int count = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < CHUNKS * CHUNKS; i++) {
			ChunkAccess chunk = level.getChunk(minX + i % CHUNKS, minZ + i / CHUNKS);
			for (int c = 0; c < 256; c++) {
				int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c & 15, c >> 4);
				BlockState state = chunk.getBlockState(pos.set(c & 15, y, c >> 4));
				if (state.is(BlockTags.LOGS) && state.hasProperty(RotatedPillarBlock.AXIS) && state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y && chunk.getBlockState(pos.set(c & 15, y - 1, c >> 4)).is(BlockTags.SUBSTRATE_OVERWORLD)) {
					count++;
				}
			}
		}
		return count;
	}

	// a place in the open that sees all of the points, "x,y,z,yaw,pitch" for tools/clienttest.sh SPOTS
	private static String camera(ServerLevel level, List<double[][]> things, double distance) {
		String best = "";
		int most = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (double[][] points : things) {
			double[] middle = points[points.length / 2];
			for (int a = 0; a < 16; a++) {
				for (double up = 2.5; up <= 5.5; up += 1.5) {
					double x = middle[0] + Math.cos(a * Math.PI / 8) * distance, y = middle[1] + up, z = middle[2] + Math.sin(a * Math.PI / 8) * distance;
					int seen = 0;
					for (double[] p : points) {
						boolean clear = true;
						for (double t = 0.0; t < 0.8 && clear; t += 0.02) {
							BlockState state = level.getBlockState(pos.set((int) Math.floor(x + (p[0] - x) * t), (int) Math.floor(y + (p[1] - y) * t), (int) Math.floor(z + (p[2] - z) * t)));
							clear = !state.is(BlockTags.BLOCKS_MOTION) && !state.is(BlockTags.LEAVES) && state.getFluidState().isEmpty();
						}
						if (clear) seen++;
					}
					int score = seen * 100 / points.length + (seen == points.length ? points.length : 0);
					if (score > most) {
						most = score;
						double dx = middle[0] - x, dy = middle[1] - y - 0.6, dz = middle[2] - z;
						best = String.format(Locale.ROOT, "%.0f,%.0f,%.0f,%.0f,%.0f", x, y, z, Math.toDegrees(Math.atan2(-dx, dz)), Math.toDegrees(-Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
					}
				}
			}
		}
		return best;
	}

	private static List<double[][]> rocks(List<BlockPos> list) {
		return list.stream().map(p -> new double[][] { { p.getX() + 0.5, p.getY() + 7, p.getZ() + 0.5 }, { p.getX() + 0.5, p.getY() + 4, p.getZ() + 5.5 }, { p.getX() + 5.5, p.getY() + 4, p.getZ() + 0.5 }, { p.getX() + 0.5, p.getY() + 4, p.getZ() - 4.5 }, { p.getX() - 4.5, p.getY() + 4, p.getZ() + 0.5 } }).toList();
	}

	private static double[][] points(WindfallFeature.Placed tree) {
		double[][] points = new double[tree.base().length][];
		for (int i = 0; i < points.length; i++) points[i] = new double[] { tree.pos().getX() + 0.5 + tree.way().getStepX() * i, tree.base()[i] + tree.width() + 0.9, tree.pos().getZ() + 0.5 + tree.way().getStepZ() * i };
		return points;
	}

	private static String hangs(ServerLevel level, WindfallFeature.Placed tree) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		Direction side = tree.way().getClockWise();
		int air = 0;
		for (int i = tree.from(); i < tree.base().length; i++) {
			boolean lies = false;
			for (int w = 0; w < tree.width(); w++) {
				lies |= level.getBlockState(pos.set(tree.pos().getX() + tree.way().getStepX() * i + side.getStepX() * w, tree.base()[i], tree.pos().getZ() + tree.way().getStepZ() * i + side.getStepZ() * w)).is(BlockTags.BLOCKS_MOTION);
			}
			air = lies ? 0 : air + 1;
			if (air > 2) return pos.toShortString();
		}
		return null;
	}
}
