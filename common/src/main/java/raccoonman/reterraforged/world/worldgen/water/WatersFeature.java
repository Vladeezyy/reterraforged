package raccoonman.reterraforged.world.worldgen.water;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.rock.RocksFeature;

/** A chunk's part of the waterfalls and the hot springs, once for each chunk before the plants. Only the chunk itself is written. */
public class WatersFeature extends Feature<NoneFeatureConfiguration> {
	// the columns beside the chunk that are looked at, and the chunk with them
	private static final int EDGE = 2, SIDE = 16 + 2 * EDGE;
	// how far a bank is raised to hold the stream
	private static final int BANK = 3;

	public WatersFeature(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> placeContext) {
		WorldGenLevel level = placeContext.level();
		RandomState randomState = level.getLevel().getChunkSource().randomState();
		// the feature is in every biome's list: nothing to do in the nether, the end and other generators' worlds
		if (!((Object) randomState instanceof RTFRandomState rtfRandomState) || rtfRandomState.generatorContext() == null) {
			return false;
		}
		GeneratorContext ctx = rtfRandomState.generatorContext();
		Heightmap heightmap = ctx.generator.getHeightmap();
		Waters waters = heightmap.waters();
		if (waters == null) {
			return false;
		}
		int chunkX = placeContext.origin().getX() >> 4, chunkZ = placeContext.origin().getZ() >> 4, minX = chunkX << 4, minZ = chunkZ << 4;
		ChunkAccess chunk = null;
		if (waters.hotSprings() != null) {
			List<HotSprings.Field> fields = new ArrayList<>(2);
			waters.hotSprings().around(heightmap, minX, minZ, minX + 15, minZ + 15, fields);
			for (HotSprings.Field field : fields) {
				if (field.pools(ctx).length > 0 && !RocksFeature.hasBuildings(level, field.x(), field.z(), HotSprings.REACH, chunkX, chunkZ)) {
					chunk = level.getChunk(placeContext.origin());
					springs(ctx, level, chunk, field, minX, minZ);
				}
			}
		}
		if (waters.waterfalls() != null) {
			List<Waterfalls.Fall> falls = new ArrayList<>(2);
			waters.waterfalls().around(heightmap, minX, minZ, minX + 15, minZ + 15, falls);
			for (Waterfalls.Fall fall : falls) {
				if (!fall.stream(ctx).isEmpty() && !RocksFeature.hasBuildings(level, fall.x(), fall.z(), Waterfalls.REACH, chunkX, chunkZ)) {
					chunk = level.getChunk(placeContext.origin());
					waterfall(ctx, chunk, fall, minX, minZ);
				}
			}
		}
		return chunk != null;
	}

	private static void waterfall(GeneratorContext ctx, ChunkAccess chunk, Waterfalls.Fall fall, int minX, int minZ) {
		Waterfalls.Stream stream = fall.stream(ctx);
		int[] plan = new int[SIDE * SIDE];
		boolean any = false;
		for (int i = 0; i < plan.length; i++) {
			plan[i] = stream.at(minX + i % SIDE - EDGE, minZ + i / SIDE - EDGE);
			any |= plan[i] != Waterfalls.NONE;
		}
		if (!any) {
			return;
		}
		Cell cell = new Cell();
		int sea = ctx.levels.waterY, top = chunk.getMaxY(), bottom = chunk.getMinY() + 1;
		// the lip of a wall where the ground beside it is gone: rock instead of water that would run over
		int[] water = plan.clone();
		for (int i = 0; i < 18 * 18; i++) {
			int a = i % 18 + EDGE - 1, b = i / 18 + EDGE - 1, at = b * SIDE + a;
			if (plan[at] > sea && isOpen(ctx, cell, plan, at, minX + a - EDGE, minZ + b - EDGE)) {
				water[at] = Waterfalls.NONE;
			}
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockState source = fall.frozen ? Blocks.ICE.defaultBlockState() : Blocks.WATER.defaultBlockState();
		for (int i = 0; i < 256; i++) {
			int a = i & 15, b = i >> 4, at = (b + EDGE) * SIDE + a + EDGE, x = minX + a, z = minZ + b, here = water[at];
			int west = water[at - 1], east = water[at + 1], north = water[at - SIDE], south = water[at + SIDE];
			int above = Math.max(Math.max(west, east), Math.max(north, south));
			if (plan[at] == Waterfalls.NONE && above == Waterfalls.NONE) {
				continue;
			}
			int ground = Waterfalls.ground(ctx, cell, x, z), grain = SeaStack.hash(fall.seed + 4, x, z) >>> 8 & 127;
			BlockState own = chunk.getBlockState(pos.set(x, Math.max(bottom, Math.min(ground, here == Waterfalls.NONE ? ground : here) - 5), z));
			if (here == Waterfalls.NONE) {
				// a bank: no gap beside the water, moss where it is wet
				int lip = plan[at], from = Math.max(lip, above), to = Math.min(ground, Math.min(least(west, east, north, south), lip == Waterfalls.NONE ? ground : lip)) - 1;
				// whole from the ground up, and as high as all of the water beside it where it is a lip
				int bank = lip != Waterfalls.NONE ? from : highest(ground + BANK, west, east, north, south);
				for (int y = from; y >= Math.max(bottom, to); y--) {
					BlockState state = chunk.getBlockState(pos.set(x, y, z));
					boolean empty = state.isAir() || !state.getFluidState().isEmpty();
					if (y > sea && empty && y <= bank || y <= ground && (state.isAir() || state.getBlock() instanceof FallingBlock)) {
						set(chunk, pos, rock(own, fall, x, y, z));
					} else if (!fall.frozen && y <= ground && state.is(Blocks.STONE) && grain < 60) {
						set(chunk, pos, grain < 26 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE);
					}
				}
				continue;
			}
			if (here <= sea && ground < sea) {
				// the river has its own water
				here = sea;
			} else {
				set(chunk, pos.set(x, here, z), source);
				// its bed, and the wall behind what falls in front of it: no caves
				int lowest = Math.min(here, least(west, east, north, south));
				for (int y = here - 1, end = Math.max(bottom, lowest - 2); y >= end; y--) {
					BlockState state = chunk.getBlockState(pos.set(x, y, z));
					if (y == here - 1 && above > here && !fall.frozen) {
						// stones no seagrass takes root on: the upper half of a tall one in water that falls would be a source
						set(chunk, pos, Blocks.MOSSY_COBBLESTONE_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
					} else if (isLoose(state) || y == here - 1 && !state.is(Blocks.STONE)) {
						set(chunk, pos, rock(own, fall, x, y, z));
					}
				}
			}
			for (int y = Math.min(top, Math.max(ground, above) + 2); y > here; y--) {
				BlockState state = y > above ? Blocks.AIR.defaultBlockState()
					: fall.frozen ? (grain < 40 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState()
					// as the game leaves it: beside a source one step lower, falling under that
					: Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, y == above ? 1 : 8);
				if (!chunk.getBlockState(pos.set(x, y, z)).equals(state)) {
					set(chunk, pos, state);
				}
			}
		}
	}

	// whether the ground beside a column of the stream, where there is no stream, is too low for a bank
	private static boolean isOpen(GeneratorContext ctx, Cell cell, int[] plan, int at, int x, int z) {
		for (int side = 0; side < 4; side++) {
			int dx = side == 0 ? -1 : side == 1 ? 1 : 0, dz = side == 2 ? -1 : side == 3 ? 1 : 0;
			if (plan[at + dx + dz * SIDE] == Waterfalls.NONE && Waterfalls.ground(ctx, cell, x + dx, z + dz) < plan[at] - BANK) {
				return true;
			}
		}
		return false;
	}

	// the highest that is not above the limit
	private static int highest(int limit, int... levels) {
		int highest = Waterfalls.NONE;
		for (int level : levels) {
			highest = level > limit ? highest : Math.max(highest, level);
		}
		return highest;
	}

	private static int least(int... levels) {
		int least = Integer.MAX_VALUE;
		for (int level : levels) {
			if (level != Waterfalls.NONE) {
				least = Math.min(least, level);
			}
		}
		return least;
	}

	private static boolean isLoose(BlockState state) {
		return state.isAir() || !state.getFluidState().isEmpty() || state.getBlock() instanceof FallingBlock;
	}

	// own: the rock under the place, for the lands where it is not grey
	private static BlockState rock(BlockState own, Waterfalls.Fall fall, int x, int y, int z) {
		if (own.is(BlockTags.TERRACOTTA) || own.is(Blocks.SANDSTONE) || own.is(Blocks.RED_SANDSTONE)) {
			return own;
		}
		float patch = SeaStack.value(fall.seed + 3, x / 3.5F, y / 3.5F, z / 3.5F);
		return (patch > 0.62F ? fall.frozen ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE : patch < 0.36F ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
	}

	private static void springs(GeneratorContext ctx, WorldGenLevel level, ChunkAccess chunk, HotSprings.Field field, int minX, int minZ) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		HotSprings.Pool[] pools = field.pools(ctx);
		for (int i = 0; i < 256; i++) {
			int a = i & 15, b = i >> 4, x = minX + a, z = minZ + b;
			HotSprings.Pool pool = null;
			float from = HotSprings.CRUST;
			for (HotSprings.Pool each : pools) {
				float here = Math.abs(each.x() - x) > 24 || Math.abs(each.z() - z) > 24 ? HotSprings.CRUST : each.fromWater(x, z);
				if (here < from) {
					from = here;
					pool = each;
				}
			}
			int ground = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, a, b);
			float speck = SeaStack.unit(SeaStack.hash(field.seed + 2, x, z));
			if (pool == null) {
				// sinter and ash between the pools, less of it further out
				float away = (float) Math.hypot(x - field.x(), z - field.z()) / HotSprings.REACH, patch = SeaStack.value(field.seed + 3, x / 6.0F, 0.0F, z / 6.0F);
				if (patch + (speck - 0.5F) * 0.3F > 0.42F + 0.6F * away && ground > ctx.levels.waterY && chunk.getBlockState(pos.set(x, ground, z)).getFluidState().isEmpty()) {
					set(chunk, pos, speck < 0.4F ? Blocks.TUFF : speck < 0.7F ? Blocks.GRAVEL : speck < 0.9F ? Blocks.CALCITE : Blocks.COARSE_DIRT);
					support(chunk, pos.set(x, ground - 1, z));
					clear(chunk, pos, x, ground + 1, ground + 2, z);
				}
				continue;
			}
			int sea = pool.level();
			if (from < 0.0F) {
				int bed = pool.bed(from);
				clear(chunk, pos, x, sea + 1, Math.max(sea, ground) + 2, z);
				for (int y = sea; y > bed; y--) {
					set(chunk, pos.set(x, y, z), Blocks.WATER);
				}
				set(chunk, pos.set(x, bed, z), bed(pool, from, speck));
				for (int y = bed - 1; y > bed - 4; y--) {
					support(chunk, pos.set(x, y, z));
				}
				continue;
			}
			// the rim is level and whole; further out the ground comes up to what it was
			int surface = from < HotSprings.RIM ? sea : Math.min(ground, sea + Math.round((from - HotSprings.RIM) * 0.9F));
			for (int y = Math.min(surface - 1, ground), end = from < HotSprings.RIM ? sea - 4 - Math.round(pool.radius() * 0.5F) : surface - 2; y >= end; y--) {
				support(chunk, pos.set(x, y, z));
			}
			if (from < HotSprings.RIM) {
				for (int y = ground + 1; y < sea; y++) {
					set(chunk, pos.set(x, y, z), Blocks.TUFF);
				}
			}
			clear(chunk, pos, x, surface + 1, Math.max(surface, ground) + 2, z);
			Block crust = crust(from, speck, SeaStack.value(pool.seed() + 5, x / 3.0F, 0.0F, z / 3.0F));
			if (crust != null) {
				set(chunk, pos.set(x, surface, z), crust);
			} else if (surface < ground) {
				set(chunk, pos.set(x, surface, z), Blocks.COARSE_DIRT);
			}
		}
		vents(level, chunk, field, pools, minX, minZ);
	}

	// deep teal in the middle, then green, yellow and orange where the water is shallow and cools
	private static Block bed(HotSprings.Pool pool, float from, float speck) {
		float deep = -from / pool.radius() + (speck - 0.5F) * 0.14F;
		return deep > 0.62F ? Blocks.DARK_PRISMARINE : deep > 0.44F ? Blocks.PRISMARINE : deep > 0.3F ? Blocks.DYED_TERRACOTTA.lime() : deep > 0.14F ? Blocks.DYED_TERRACOTTA.yellow() : Blocks.DYED_TERRACOTTA.orange();
	}

	@Nullable
	private static Block crust(float from, float speck, float patch) {
		// ragged rings with tongues that run out
		float ring = from - (patch - 0.5F) * 3.0F + (speck - 0.5F) * 0.8F;
		if (ring < 0.7F) {
			return Blocks.DYED_TERRACOTTA.orange();
		}
		if (ring < 1.9F) {
			return Blocks.DYED_TERRACOTTA.red();
		}
		if (ring < 3.0F) {
			return speck < 0.7F ? Blocks.DYED_TERRACOTTA.brown() : Blocks.TUFF;
		}
		return speck > (ring - 2.0F) / (HotSprings.CRUST - 2.0F) ? speck < 0.75F ? Blocks.CALCITE : Blocks.DIORITE : null;
	}

	// a campfire sunk into the ground is the vent: its smoke is the game's own, a block or two to a field
	private static void vents(WorldGenLevel level, ChunkAccess chunk, HotSprings.Field field, HotSprings.Pool[] pools, int minX, int minZ) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < 2; i++) {
			int hash = SeaStack.hash(field.seed + 7, i, i);
			if (i > 0 && (hash >>> 20 & 3) != 0) {
				continue;
			}
			int x = field.x() + (hash >>> 4 & 31) - 16, z = field.z() + (hash >>> 12 & 31) - 16;
			if (x < minX || z < minZ || x > minX + 15 || z > minZ + 15) {
				continue;
			}
			boolean free = true;
			for (HotSprings.Pool pool : pools) {
				free &= pool.fromWater(x, z) > HotSprings.RIM + 1.5F;
			}
			int ground = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
			if (!free || !chunk.getBlockState(pos.set(x, ground, z)).getFluidState().isEmpty()) {
				continue;
			}
			support(chunk, pos.set(x, ground - 1, z));
			clear(chunk, pos, x, ground + 1, ground + 3, z);
			// with its block entity
			level.setBlock(new BlockPos(x, ground, z), Blocks.CAMPFIRE.defaultBlockState(), 2);
		}
	}

	// rock for what is no floor: a cave would drain it
	private static void support(ChunkAccess chunk, BlockPos pos) {
		if (isLoose(chunk.getBlockState(pos))) {
			set(chunk, pos, Blocks.TUFF);
		}
	}

	private static void clear(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int from, int to, int z) {
		for (int y = from; y <= to; y++) {
			if (!chunk.getBlockState(pos.set(x, y, z)).isAir()) {
				set(chunk, pos, Blocks.AIR);
			}
		}
	}

	private static void set(ChunkAccess chunk, BlockPos pos, Block block) {
		set(chunk, pos, block.defaultBlockState());
	}

	private static void set(ChunkAccess chunk, BlockPos pos, BlockState state) {
		chunk.setBlockState(pos, state);
	}
}
