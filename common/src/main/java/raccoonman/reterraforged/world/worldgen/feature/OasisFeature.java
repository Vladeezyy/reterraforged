package raccoonman.reterraforged.world.worldgen.feature;

import java.util.Random;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Oases;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Oases.Oasis;
import raccoonman.reterraforged.world.worldgen.feature.OasisFeature.Config;
import raccoonman.reterraforged.world.worldgen.feature.util.PlaceContext;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

/**
 * A chunk's part of the oases (Oases has the land): the water, its bed and the grass around it before all other features, the
 * palms and the sugar cane with the plants (Config.plants).
 */
public record OasisFeature(Config config) implements Feature {
	public static final MapCodec<OasisFeature> CODEC = Config.CODEC.fieldOf("config").xmap(OasisFeature::new, OasisFeature::config);
	// a palm's leaves: along, up; for the straight fronds and for the diagonal ones (along on both axes)
	private static final int[][] FROND = {{1, 0}, {2, 0}, {3, -1}, {4, -2}}, DIAGONAL = {{1, 0}, {2, -1}, {3, -2}};

	@Override
	public MapCodec<OasisFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		return this.place(new PlaceContext<>(this.config, level, chunkGenerator, random, origin));
	}

	private boolean place(PlaceContext<Config> placeContext) {
		WorldGenLevel level = placeContext.level();
		RandomState randomState = level.getLevel().getChunkSource().randomState();
		// the feature is in every biome's list: nothing to do in the nether, the end and other generators' worlds
		if (!((Object) randomState instanceof RTFRandomState rtfRandomState) || rtfRandomState.generatorContext() == null) {
			return false;
		}
		var heightmap = rtfRandomState.generatorContext().generator.getHeightmap();
		Oases oases = heightmap.oases();
		if (oases == null) {
			return false;
		}
		int minX = placeContext.origin().getX() & ~15, minZ = placeContext.origin().getZ() & ~15;
		boolean placed = false;
		// an oasis is in one square of the grid: at most four of them meet in a chunk
		Oasis last = null;
		for (int i = 0; i < 4; i++) {
			Oasis oasis = oases.at(heightmap, minX + (i & 1) * 15, minZ + (i >> 1) * 15);
			if (oasis == null || oasis == last || Math.abs(oasis.x() - minX - 8) > Oases.REACH + 8 || Math.abs(oasis.z() - minZ - 8) > Oases.REACH + 8) {
				continue;
			}
			last = oasis;
			if (placeContext.config().plants()) {
				plant(level, oases, oasis, minX, minZ);
			} else {
				fill(level.getChunk(placeContext.origin()), oases, oasis, minX, minZ);
			}
			placed = true;
		}
		return placed;
	}

	private static void fill(ChunkAccess chunk, Oases oases, Oasis oasis, int minX, int minZ) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < 256; i++) {
			int x = minX + (i & 15), z = minZ + (i >> 4);
			float from = oases.fromWater(oasis, x, z);
			if (from >= oasis.green()) {
				continue;
			}
			int hash = hash(oasis.seed(), x, z);
			if (from < 0.0F) {
				int bed = oases.bed(oasis, from);
				for (int y = oasis.level(); y > bed; y--) {
					chunk.setBlockState(pos.set(x, y, z), Blocks.WATER.defaultBlockState());
				}
				// a cave under it would drain it
				BlockState ground = (hash(oasis.seed(), x >> 2, z >> 2) & 3) == 0 ? Blocks.CLAY.defaultBlockState() : Blocks.SAND.defaultBlockState();
				chunk.setBlockState(pos.set(x, bed, z), ground);
				support(chunk, pos, x, bed - 1, z);
				continue;
			}
			int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, i & 15, i >> 4);
			if (from < 3.0F && top < oasis.level()) {
				support(chunk, pos, x, oasis.level(), z);
				top = oasis.level();
			}
			// a little sand at the water, less and less grass to the edge
			boolean grass = from < 1.6F ? (hash & 3) != 0 : (hash >>> 4 & 255) < 330.0F * (1.0F - from / oasis.green());
			BlockState state = chunk.getBlockState(pos.set(x, top, z));
			if (state.isAir() || !state.getFluidState().isEmpty()) {
				continue;
			}
			chunk.setBlockState(pos, (grass ? Blocks.GRASS_BLOCK : Blocks.SAND).defaultBlockState());
			chunk.setBlockState(pos.setY(top - 1), (grass ? Blocks.DIRT : Blocks.SAND).defaultBlockState());
			// sand and gravel over a cave
			support(chunk, pos, x, top - 2, z);
		}
	}

	// two blocks from y down that hold
	private static void support(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int y, int z) {
		for (int i = 0; i < 2; i++) {
			BlockState state = chunk.getBlockState(pos.set(x, y - i, z));
			if (state.isAir() || !state.getFluidState().isEmpty()) {
				chunk.setBlockState(pos, Blocks.SANDSTONE.defaultBlockState());
			}
		}
	}

	private static void plant(WorldGenLevel level, Oases oases, Oasis oasis, int minX, int minZ) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		// the same places for each of its chunks, each palm once: in the chunk its foot is in
		Random random = new Random(oasis.seed());
		int palms = 5 + Math.round(oasis.pond() * 0.35F) + random.nextInt(4);
		for (int i = 0; i < palms; i++) {
			float angle = (i + random.nextFloat() * 0.8F) * NoiseUtil.PI2 / palms, far = 1.5F + random.nextFloat() * (oasis.green() - 4.0F);
			int height = 6 + random.nextInt(4), lean = random.nextInt(3), turn = random.nextInt(4);
			float distance = oasis.pond();
			// out from the pond's middle to its edge there
			float cos = NoiseUtil.cos(angle), sin = NoiseUtil.sin(angle);
			while (distance < Oases.REACH && oases.fromWater(oasis, oasis.x() + cos * distance, oasis.z() + sin * distance) < far) {
				distance += 1.0F;
			}
			int x = Math.round(oasis.x() + cos * distance), z = Math.round(oasis.z() + sin * distance);
			if (x >> 4 == minX >> 4 && z >> 4 == minZ >> 4) {
				palm(level, pos, x, z, height, lean, turn);
			}
		}
		for (int i = 0; i < 256; i++) {
			int x = minX + (i & 15), z = minZ + (i >> 4);
			if ((hash(oasis.seed(), x, z) >>> 12 & 7) > 2 || Math.abs(oases.fromWater(oasis, x, z) - 1.0F) > 1.5F) {
				continue;
			}
			int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
			BlockState cane = Blocks.SUGAR_CANE.defaultBlockState();
			int height = 1 + (hash(oasis.seed(), z, x) >>> 9 & 3);
			for (int up = 0; up < Math.min(height, 3); up++) {
				if (!level.isEmptyBlock(pos.set(x, y + up, z)) || !cane.canSurvive(level, pos)) {
					break;
				}
				level.setBlock(pos, cane, 2);
			}
		}
	}

	// a bare trunk that leans to one side and a crown of eight fronds
	private static void palm(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int height, int lean, int turn) {
		int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
		BlockState ground = level.getBlockState(pos.set(x, y - 1, z));
		if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.SAND) || !level.getFluidState(pos.set(x, y, z)).isEmpty()) {
			return;
		}
		int stepX = turn == 0 ? 1 : turn == 1 ? -1 : 0, stepZ = turn == 2 ? 1 : turn == 3 ? -1 : 0;
		BlockState log = Blocks.JUNGLE_LOG.defaultBlockState();
		for (int up = 0; up < height; up++) {
			// each bend has a log beside the one below, so the trunk stays in one piece
			if (up == height - 1 && lean > 0 || up == height / 2 && lean > 1) {
				x += stepX;
				z += stepZ;
				set(level, pos.set(x, y + up - 1, z), log);
			}
			set(level, pos.set(x, y + up, z), log);
		}
		int top = y + height;
		leaf(level, pos.set(x, top, z), 1);
		for (int side = 0; side < 4; side++) {
			int dx = side == 0 ? 1 : side == 1 ? -1 : 0, dz = side == 2 ? 1 : side == 3 ? -1 : 0;
			for (int[] at : FROND) {
				leaf(level, pos.set(x + dx * at[0], top + at[1], z + dz * at[0]), at[0] + 1 - at[1]);
			}
			int ax = (side & 1) * 2 - 1, az = (side >> 1) * 2 - 1;
			for (int[] at : DIAGONAL) {
				leaf(level, pos.set(x + ax * at[0], top + at[1], z + az * at[0]), Math.min(7, 2 * at[0] + 1 - at[1]));
			}
		}
	}

	private static void leaf(WorldGenLevel level, BlockPos pos, int distance) {
		// the fronds' ends touch only at their edges: the game would take them for loose leaves
		set(level, pos, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, distance).setValue(LeavesBlock.PERSISTENT, true));
	}

	private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
		BlockState there = level.getBlockState(pos);
		if (there.isAir() || there.canBeReplaced() && there.getFluidState().isEmpty()) {
			level.setBlock(pos, state, 2);
		}
	}

	private static int hash(long seed, int x, int z) {
		int h = (int) (seed ^ seed >>> 32) ^ x * 0x27d4eb2d ^ z * 0x165667b1;
		h ^= h >>> 15;
		h *= 0x85ebca6b;
		h ^= h >>> 13;
		h *= 0xc2b2ae35;
		return h ^ h >>> 16;
	}

	public record Config(boolean plants) {
		public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.BOOL.fieldOf("plants").forGetter(Config::plants)
		).apply(instance, Config::new));
	}
}
