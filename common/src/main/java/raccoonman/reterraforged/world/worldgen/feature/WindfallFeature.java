package raccoonman.reterraforged.world.worldgen.feature;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import raccoonman.reterraforged.world.worldgen.feature.WindfallFeature.Config;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.chunk.ChunkGenerator;
import raccoonman.reterraforged.world.worldgen.feature.util.PlaceContext;
import raccoonman.reterraforged.world.worldgen.water.Waters;

/**
 * Fallen trees, once for each chunk after its trees are planted. Each is one of the kind that stands in the chunk (the logs
 * of a standing trunk, so the trees of other mods too), as thick and about as long as it, thinner towards the top, and follows
 * the ground a block up or down. It left a jagged stump, or its roots stand up with the earth in them beside the hole they
 * came from. Broken branches stick out, with leaves on fresh ones; moss and mushrooms grow on old ones.
 */
public record WindfallFeature(Config config) implements Feature {
	public static final MapCodec<WindfallFeature> CODEC = Config.CODEC.fieldOf("config").xmap(WindfallFeature::new, WindfallFeature::config);
	/** The places of the last ones, for the self test's commands. */
	public static final List<Placed> PLACED = Boolean.getBoolean("rtf.selftest") ? Collections.synchronizedList(new ArrayList<>()) : null;
	public static final List<BlockPos> BRANCHES = PLACED != null ? Collections.synchronizedList(new ArrayList<>()) : null;
	// for each standing tree of the chunk at an amount of 1
	private static final float CHANCE = 0.035F;
	private static final int MIN_LENGTH = 5, MAX_LENGTH = 11, MAX_THICK_LENGTH = 14;

	@Override
	public MapCodec<WindfallFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		return this.place(new PlaceContext<>(this.config, level, chunkGenerator, random, origin));
	}

	private boolean place(PlaceContext<Config> ctx) {
		WorldGenLevel level = ctx.level();
		if (!GroundUtils.isPresetWorld(level)) {
			return false;
		}
		// trunks: the highest block but leaves is a log (a thick trunk counts for each of its columns)
		ChunkAccess chunk = level.getChunk(ctx.origin());
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ();
		int[] trunks = null;
		int count = 0;
		for (int i = 0; i < 256; i++) {
			int x = i & 15, z = i >> 4;
			int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			if (top - chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) < 3 || !isLog(chunk.getBlockState(pos.set(minX + x, top, minZ + z)))) {
				continue;
			}
			if (trunks == null) {
				trunks = new int[256];
			}
			trunks[count++] = i;
		}
		if (count == 0) {
			return false;
		}
		RandomSource random = ctx.random();
		float expected = Math.min(1.2F, count * CHANCE) * ctx.config().amount();
		int amount = (int) expected + (random.nextFloat() < expected - (int) expected ? 1 : 0);
		if (amount == 0 || GroundUtils.hasBuildings(level, minX >> 4, minZ >> 4)) {
			return false;
		}
		boolean placed = false;
		for (int i = 0; i < amount; i++) {
			int trunk = trunks[random.nextInt(count)];
			// a few places near the tree
			for (int attempt = 0; attempt < 5; attempt++) {
				int x = Math.max(minX, Math.min(minX + 15, minX + (trunk & 15) + random.nextInt(13) - 6));
				int z = Math.max(minZ, Math.min(minZ + 15, minZ + (trunk >> 4) + random.nextInt(13) - 6));
				if (this.fell(level, random, pos, minX + (trunk & 15), minZ + (trunk >> 4), x, z)) {
					placed = true;
					break;
				}
			}
		}
		return placed;
	}

	private static boolean isLog(BlockState state) {
		return state.is(BlockTags.LOGS) && state.hasProperty(RotatedPillarBlock.AXIS);
	}

	private boolean fell(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, int treeX, int treeZ, int x, int z) {
		int treeTop = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, treeX, treeZ) - 1;
		// the trunk below the crown: a branch may be of wood with bark all around
		BlockState log = level.getBlockState(pos.set(treeX, treeTop, treeZ));
		int treeHeight = 0;
		while (treeHeight < 40 && isLog(level.getBlockState(pos.set(treeX, treeTop - treeHeight, treeZ)))) {
			log = level.getBlockState(pos);
			treeHeight++;
		}
		if (!isLog(log) || treeHeight < 3) {
			return false;
		}
		int low = treeTop - treeHeight + 1;
		// as thick as the tree, three blocks at most
		int width = treeHeight < 6 ? 1 : Math.min(thickness(level, pos, treeX, low, treeZ, 1, 0), thickness(level, pos, treeX, low, treeZ, 0, 1));
		int longest = width == 1 ? MAX_LENGTH : MAX_THICK_LENGTH;
		int wanted = Math.min(longest, Math.max(width == 1 ? MIN_LENGTH : 8, Math.round(treeHeight * (0.7F + random.nextFloat() * 0.35F))));

		// the way with the most room
		Direction way = null;
		int[] base = null;
		Direction first = Direction.Plane.HORIZONTAL.getRandomDirection(random);
		for (int i = 0; i < 4; i++) {
			Direction direction = first;
			int[] path = path(level, pos, x, z, treeX >> 4, treeZ >> 4, direction, width, wanted + 2);
			if (path != null && (base == null || path.length > base.length)) {
				way = direction;
				base = path;
			}
			if (base != null && base.length == wanted + 2) {
				break;
			}
			first = first.getClockWise();
		}
		// two blocks for the stump or the roots
		if (base == null || base.length < (width == 1 ? MIN_LENGTH : 7) + 2) {
			return false;
		}

		Biome biome = level.getBiome(pos.set(x, base[0], z)).value();
		boolean wet = biome.hasPrecipitation() && !biome.coldEnoughToSnow(pos, level.getSeaLevel());
		// old: overgrown, no branches
		float age = random.nextFloat();
		Direction side = way.getClockWise();
		boolean roots = random.nextFloat() < 0.5F;
		if (roots) {
			placeRoots(level, random, pos, x, z, base, way, side, width, log);
		} else {
			placeStump(level, random, pos, x, z, base[0], way, side, width, log);
		}

		BlockState lying = log.setValue(RotatedPillarBlock.AXIS, way.getAxis());
		int from = roots ? 1 : 2;
		for (int i = from; i < base.length; i++) {
			int thick = thick(i, base.length, width);
			for (int w = 0; w < width; w++) {
				int bx = x + way.getStepX() * i + side.getStepX() * w, bz = z + way.getStepZ() * i + side.getStepZ() * w;
				if (w < thick) {
					for (int h = 1; h <= thick; h++) {
						// round, not a beam: the upper edges of a very thick one are gone here and there
						if (thick == 3 && h == 3 && w != 1 && random.nextInt(3) != 0) {
							continue;
						}
						put(level, pos, bx, base[i] + h, bz, lying);
					}
					// no green grass under it
					if (level.getBlockState(pos.set(bx, base[i], bz)).is(Blocks.GRASS_BLOCK)) {
						level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
					}
				}
				if (wet && age > 0.35F) {
					cover(level, random, pos, bx, base[i] + (w < thick ? thick : 0) + 1, bz, age);
				}
			}
			if (wet && age > 0.5F) {
				// moss on the ground along it
				for (int w = -1; w <= width; w += width + 1) {
					int bx = x + way.getStepX() * i + side.getStepX() * w, bz = z + way.getStepZ() * i + side.getStepZ() * w;
					if (random.nextInt(3) == 0) {
						cover(level, random, pos, bx, base[i] + 1, bz, age);
					}
				}
			}
		}
		placeBranches(level, random, pos, x, z, base, way, side, width, log, age < 0.4F ? leaves(level, pos, treeX, treeTop, treeZ) : null);
		if (PLACED != null) {
			PLACED.add(new Placed(new BlockPos(x, base[0], z), way, from, width, base));
		}
		return true;
	}

	// the ground under the log from x, z on: a block up or down at a time, a dip of one block is bridged
	private static int[] path(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int chunkX, int chunkZ, Direction way, int width, int length) {
		Direction side = way.getClockWise();
		int[] base = new int[length];
		int steps = 0, last = 0;
		int i = 0;
		for (; i < length; i++) {
			// the chunk writes into its neighbours only, and branches stick out up to six blocks more
			int farX = x + way.getStepX() * i - (chunkX << 4), farZ = z + way.getStepZ() * i - (chunkZ << 4);
			if (Math.min(farX, farZ) < -10 || Math.max(farX, farZ) > 25) {
				break;
			}
			int y = GroundUtils.NONE;
			boolean open = true;
			for (int w = 0; w < width && open; w++) {
				int bx = x + way.getStepX() * i + side.getStepX() * w, bz = z + way.getStepZ() * i + side.getStepZ() * w;
				int ground = GroundUtils.ground(level, pos, bx, bz);
				open = ground != GroundUtils.NONE && (y == GroundUtils.NONE || Math.abs(ground - y) <= 1);
				y = Math.max(y, ground);
				for (int h = 1; h <= width && open; h++) {
					open = GroundUtils.isFree(level.getBlockState(pos.set(bx, y + h, bz)));
				}
			}
			if (!open || i > 0 && Math.abs(y - base[i - 1]) > 1) {
				break;
			}
			// a trunk, not stairs of logs: two steps at most, and not one right after the other
			if (i > 0 && y != base[i - 1]) {
				if (steps == 2 || steps > 0 && i - last < 3 && !(i > 1 && y == base[i - 2] && base[i - 1] < y)) {
					break;
				}
				steps++;
				last = i;
			}
			// up right after down: the log goes straight over the dip
			if (i > 1 && y == base[i - 2] && base[i - 1] < y) {
				base[i - 1] = y;
				steps = Math.max(0, steps - 2);
			}
			base[i] = y;
		}
		return i == 0 ? null : i == length ? base : java.util.Arrays.copyOf(base, i);
	}

	private static int thickness(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z, int stepX, int stepZ) {
		int logs = 1;
		for (int way = -1; way <= 1; way += 2) {
			for (int i = 1; i < 3 && isLog(level.getBlockState(pos.set(x + stepX * i * way, y, z + stepZ * i * way))); i++) {
				logs++;
			}
		}
		return Math.min(3, logs);
	}

	// thinner towards the top
	private static int thick(int i, int length, int width) {
		float along = i / (float) length;
		return width == 3 ? along < 0.45F ? 3 : along < 0.8F ? 2 : 1 : width == 2 && along > 0.68F ? 1 : width;
	}

	// broken off, not sawn: each column at its own height, with a few roots around it
	private static void placeStump(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, int x, int z, int ground, Direction way, Direction side, int width, BlockState log) {
		BlockState upright = log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
		for (int w = 0; w < width; w++) {
			for (int l = 0; l < width; l++) {
				int height = 1 + random.nextInt(width == 1 ? 2 : 3);
				for (int h = 1; h <= height; h++) {
					put(level, pos, x + side.getStepX() * w - way.getStepX() * l, ground + h, z + side.getStepZ() * w - way.getStepZ() * l, upright);
				}
			}
		}
		for (int i = 0; i < width * 2; i++) {
			// next to the stump on one side or the other, or behind it
			int turn = random.nextInt(3), along = random.nextInt(width);
			int w = turn == 0 ? -1 : turn == 1 ? width : along, l = turn == 2 ? width : along;
			int bx = x + side.getStepX() * w - way.getStepX() * l, bz = z + side.getStepZ() * w - way.getStepZ() * l;
			if (level.getBlockState(pos.set(bx, ground, bz)).is(BlockTags.BLOCKS_MOTION)) {
				put(level, pos, bx, ground + 1, bz, log.setValue(RotatedPillarBlock.AXIS, turn == 2 ? way.getAxis() : side.getAxis()));
			}
		}
	}

	// the round plate of roots and earth that came up with the tree, and the hole it left
	private static void placeRoots(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, int x, int z, int[] base, Direction way, Direction side, int width, BlockState log) {
		float middle = (width - 1) * 0.5F, height = width * 0.5F + 0.5F;
		float radius = width * 0.5F + 1.2F + random.nextFloat() * 0.7F;
		int reach = (int) Math.ceil(radius) + 1;
		for (int w = -reach; w <= width - 1 + reach; w++) {
			for (int h = 0; h <= height + reach; h++) {
				float across = w - middle, up = h - height;
				float distance = (float) Math.sqrt(across * across + up * up);
				boolean arm = Math.abs(across) < width * 0.5F || Math.abs(up) < width * 0.5F;
				float edge = radius * (0.8F + random.nextFloat() * 0.3F) + (arm && random.nextInt(3) == 0 ? 1.0F : 0.0F);
				if (distance > edge) {
					continue;
				}
				// roots run outwards from the trunk with earth between them
				BlockState root = log.setValue(RotatedPillarBlock.AXIS, distance < width * 0.5F + 0.1F ? way.getAxis() : Math.abs(across) > Math.abs(up) ? side.getAxis() : Direction.Axis.Y);
				boolean wood = distance < width * 0.5F + 0.1F || distance > radius || arm && random.nextInt(3) != 0;
				int bx = x + side.getStepX() * w, bz = z + side.getStepZ() * w;
				put(level, pos, bx, base[0] + h, bz, wood ? root : earth(random));
				// thicker in the middle
				if (distance < radius * 0.7F && random.nextInt(3) != 0) {
					put(level, pos, bx - way.getStepX(), base[0] + h, bz - way.getStepZ(), wood && random.nextBoolean() ? root : earth(random));
				}
			}
		}
		for (int w = -reach + 1; w <= width - 2 + reach; w++) {
			for (int back = 2; back <= 4; back++) {
				float across = (w - middle) / radius, along = (back - 2.5F) / 2.0F;
				float distance = across * across + along * along;
				int bx = x + side.getStepX() * w - way.getStepX() * back, bz = z + side.getStepZ() * w - way.getStepZ() * back;
				int ground = distance > 1.0F ? GroundUtils.NONE : GroundUtils.ground(level, pos, bx, bz);
				if (ground == GroundUtils.NONE || !level.getBlockState(pos.set(bx, ground, bz)).is(BlockTags.SUBSTRATE_OVERWORLD) || !level.getBlockState(pos.set(bx, ground + 1, bz)).getFluidState().isEmpty()) {
					continue;
				}
				if (distance < 0.6F && isDry(level, pos, bx, ground, bz)) {
					GroundUtils.set(level, pos, bx, ground + 1, bz, Blocks.AIR.defaultBlockState());
					level.setBlock(pos.set(bx, ground, bz), Blocks.AIR.defaultBlockState(), 2);
					level.setBlock(pos.set(bx, ground - 1, bz), earth(random), 2);
				} else if (random.nextInt(4) != 0) {
					level.setBlock(pos.set(bx, ground, bz), earth(random), 2);
				}
			}
		}
	}

	private static BlockState earth(RandomSource random) {
		int roll = random.nextInt(5);
		return (roll < 2 ? Blocks.ROOTED_DIRT : roll < 4 ? Blocks.COARSE_DIRT : Blocks.DIRT).defaultBlockState();
	}

	// whether a block may be dug out here: solid earth below, no water beside it
	private static boolean isDry(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z) {
		if (!level.getBlockState(pos.set(x, y - 1, z)).is(BlockTags.SUBSTRATE_OVERWORLD)) {
			return false;
		}
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			// the chunk beside this one may get its stream later
			if (!level.getBlockState(pos.set(x + direction.getStepX(), y, z + direction.getStepZ())).getFluidState().isEmpty()
				|| Waters.isWater(level, x + direction.getStepX(), z + direction.getStepZ())) {
				return false;
			}
		}
		return true;
	}

	// broken branches on the upper half, up and out; the crown's last leaves on them and on the tip
	private static void placeBranches(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, int x, int z, int[] base, Direction way, Direction side, int width, BlockState log, BlockState leaves) {
		int branches = 2 + random.nextInt(width + 1) + (leaves != null ? 1 : 0);
		int first = random.nextInt(3);
		for (int b = 0; b < branches; b++) {
			int i = base.length - 1 - Math.round((b + random.nextFloat()) / branches * base.length * 0.55F);
			if (i < 3) {
				continue;
			}
			int thick = thick(i, base.length, width);
			// to one side, to the other, upwards
			int turn = (first + b) % 3 - 1;
			int w = turn < 0 ? -1 : turn > 0 ? thick : random.nextInt(thick);
			int bx = x + way.getStepX() * i + side.getStepX() * w, bz = z + way.getStepZ() * i + side.getStepZ() * w;
			int by = base[i] + (turn == 0 ? thick + 1 : thick);
			int length = 1 + random.nextInt(2 + Math.min(2, width));
			// what it grows from: the upper edges of a thick trunk may be missing
			int in = Math.max(0, Math.min(thick - 1, w));
			put(level, pos, x + way.getStepX() * i + side.getStepX() * in, base[i] + thick, z + way.getStepZ() * i + side.getStepZ() * in, log.setValue(RotatedPillarBlock.AXIS, way.getAxis()));
			for (int n = 0; n < length; n++) {
				Direction.Axis axis = turn == 0 ? Direction.Axis.Y : side.getAxis();
				if (n > 0) {
					// on a block at a time, so that each touches the last
					int step = random.nextInt(turn == 0 ? 3 : 4);
					if (step == 0) {
						bx += way.getStepX();
						bz += way.getStepZ();
						axis = way.getAxis();
					} else if (turn == 0 || step == 1) {
						by++;
						axis = Direction.Axis.Y;
					} else {
						bx += side.getStepX() * turn;
						bz += side.getStepZ() * turn;
					}
				}
				BlockState there = level.getBlockState(pos.set(bx, by, bz));
				if (!GroundUtils.isFree(there) && !isLog(there)) {
					// into a slope: the rest would hang in the air behind it
					break;
				}
				put(level, pos, bx, by, bz, log.setValue(RotatedPillarBlock.AXIS, axis));
				if (BRANCHES != null) {
					BRANCHES.add(new BlockPos(bx, by, bz));
				}
			}
			if (leaves != null) {
				placeLeaves(level, random, pos, bx, by, bz, leaves);
			}
		}
		if (leaves != null) {
			int i = base.length - 1;
			placeLeaves(level, random, pos, x + way.getStepX() * i, base[i] + 1, z + way.getStepZ() * i, leaves);
		}
	}

	private static void placeLeaves(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, int x, int y, int z, BlockState leaves) {
		for (int dx = -2; dx <= 2; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dz = -2; dz <= 2; dz++) {
					int distance = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
					if (distance == 0 || distance > 2 || distance == 2 && random.nextInt(5) < 3 || distance == 1 && random.nextInt(5) == 0) {
						continue;
					}
					if (level.getBlockState(pos.set(x + dx, y + dy, z + dz)).isAir()) {
						level.setBlock(pos, leaves, 2);
					}
				}
			}
		}
	}

	private static BlockState leaves(WorldGenLevel level, BlockPos.MutableBlockPos pos, int treeX, int treeTop, int treeZ) {
		for (int y = 1; y <= 3; y++) {
			BlockState state = level.getBlockState(pos.set(treeX, treeTop + y, treeZ));
			if (state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT)) {
				return state.getBlock().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
			}
		}
		return null;
	}

	private static void cover(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, int x, int y, int z, float age) {
		// moss in patches, not here and there
		Block block = random.nextInt(14) == 0 ? random.nextInt(3) == 0 ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM : SeaStack.value(5103, x / 2.5F, y / 2.5F, z / 2.5F) < age * 0.62F ? Blocks.MOSS_CARPET : null;
		if (block != null && level.getBlockState(pos.set(x, y, z)).isAir() && level.getBlockState(pos.set(x, y - 1, z)).is(BlockTags.BLOCKS_MOTION)) {
			level.setBlock(pos.set(x, y, z), block.defaultBlockState(), 2);
		}
	}

	private static void put(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z, BlockState state) {
		if (GroundUtils.isFree(level.getBlockState(pos.set(x, y, z)))) {
			GroundUtils.set(level, pos, x, y, z, state);
		}
	}

	/** base: the ground under each block of the way, the log lies on it from the block "from" on. */
	public record Placed(BlockPos pos, Direction way, int from, int width, int[] base) {
	}

	public record Config(float amount) {
		public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.FLOAT.fieldOf("amount").forGetter(Config::amount)
		).apply(instance, Config::new));
	}
}
