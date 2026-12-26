package raccoonman.reterraforged.world.worldgen.feature;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluids;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.feature.OceanFormationsFeature.Config;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import raccoonman.reterraforged.world.worldgen.feature.util.PlaceContext;

/**
 * Sea stacks off the coasts and split ice sheets on the cold seas (#51): a chunk's part of them, once for each chunk.
 * Only the chunk itself is written: the stacks before the structures and the plants, the ice after them, so that what other
 * features put on the sea floor stays there.
 */
public record OceanFormationsFeature(Config config) implements Feature {
	public static final MapCodec<OceanFormationsFeature> CODEC = Config.CODEC.fieldOf("config").xmap(OceanFormationsFeature::new, OceanFormationsFeature::config);

	// for each rock of a stack: its wet foot, its lower, middle and upper part, the dark layers and the fallen rock
	private static final BlockState[][] ROCKS = {
		states(Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLED_DEEPSLATE, Blocks.COBBLESTONE),
		states(Blocks.BLACKSTONE, Blocks.COBBLED_DEEPSLATE, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.BLACKSTONE, Blocks.COBBLED_DEEPSLATE),
		states(Blocks.PACKED_MUD, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.TERRACOTTA, Blocks.SANDSTONE)
	};

	@Override
	public MapCodec<OceanFormationsFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		return this.place(new PlaceContext<>(this.config, level, chunkGenerator, random, origin));
	}

	private boolean place(PlaceContext<Config> placeContext) {
		RandomState randomState = placeContext.level().getLevel().getChunkSource().randomState();
		// the feature is in every biome's list: nothing to do in the nether, the end and other generators' worlds
		if (!((Object) randomState instanceof RTFRandomState rtfRandomState) || rtfRandomState.generatorContext() == null) {
			return false;
		}
		GeneratorContext ctx = rtfRandomState.generatorContext();
		Config config = placeContext.config();
		ChunkAccess chunk = placeContext.level().getChunk(placeContext.origin());
		int waterY = placeContext.chunkGenerator().getSeaLevel() - 1;
		// inland chunks stop here: no column with its ground below the sea's surface
		boolean sea = false;
		for (int i = 0; i < 256 && !sea; i++) {
			sea = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, i & 15, i >> 4) < waterY;
		}
		if (!sea) {
			return false;
		}
		boolean placed = false;
		if (config.iceSheets() > 0.0F) {
			placed = placeIce(ctx, config, chunk, waterY);
		}
		if (config.seaStacks() > 0.0F) {
			placed |= placeStacks(ctx, config, chunk, waterY);
		}
		return placed;
	}

	private static BlockState[] states(Block... blocks) {
		BlockState[] states = new BlockState[blocks.length];
		for (int i = 0; i < blocks.length; i++) {
			states[i] = blocks[i].defaultBlockState();
		}
		return states;
	}

	private static boolean placeStacks(GeneratorContext ctx, Config config, ChunkAccess chunk, int waterY) {
		ChunkPos chunkPos = chunk.getPos();
		int minX = chunkPos.getMinBlockX(), minZ = chunkPos.getMinBlockZ();
		List<SeaStack> stacks = new ArrayList<>(4);
		OceanFormations.stacks(ctx, config.seaStacks(), config.seaStackHeight(), minX, minZ, minX + 15, minZ + 15, stacks);
		if (stacks.isEmpty()) {
			return false;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int top = chunk.getMaxY() - waterY;
		boolean placed = false;
		for (SeaStack stack : stacks) {
			int stackX = (int) stack.x, stackZ = (int) stack.z, reach = SeaStack.REACH;
			for (int x = Math.max(minX, stackX - reach); x <= Math.min(minX + 15, stackX + reach); x++) {
				for (int z = Math.max(minZ, stackZ - reach); z <= Math.min(minZ + 15, stackZ + reach); z++) {
					if (!stack.reaches(x, z)) {
						continue;
					}
					int floor = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15) - waterY;
					// blocks of the stack over the next one down: 0 under air
					int depth = 0;
					boolean green = false;
					for (int above = Math.min(top, stack.height); above > floor; above--) {
						int part = stack.at(x, above, z);
						if (part == SeaStack.AIR) {
							depth = 0;
							continue;
						}
						if (depth == 0) {
							green = part != SeaStack.RUBBLE && stack.rock != SeaStack.SANDSTONE && stack.green(x, above, z);
						}
						BlockState material = ROCKS[stack.rock][part - 1];
						if (green && depth < 2) {
							// soil on the flat tops, moss on the ledges
							boolean soil = stack.kind == SeaStack.TABLE && above > stack.height * 0.75F;
							if (soil) {
								material = (depth == 0 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState();
							} else if (depth == 0) {
								material = Blocks.MOSS_BLOCK.defaultBlockState();
							}
						}
						depth++;
						pos.set(x, waterY + above, z);
						BlockState state = chunk.getBlockState(pos);
						if (state.isAir() || state.getFluidState().is(Fluids.WATER)) {
							chunk.setBlockState(pos, material);
							placed = true;
						}
					}
				}
			}
		}
		return placed;
	}

	private static boolean placeIce(GeneratorContext ctx, Config config, ChunkAccess chunk, int waterY) {
		ChunkPos chunkPos = chunk.getPos();
		int minX = chunkPos.getMinBlockX(), minZ = chunkPos.getMinBlockZ();
		OceanFormations.Sheet sheet = new OceanFormations.Sheet(ctx, config.iceSheets(), config.iceSheetSize(), minX, minZ, minX + 15, minZ + 15);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		boolean placed = false;
		for (int x = minX; x < minX + 16; x++) {
			for (int z = minZ; z < minZ + 16; z++) {
				int floor = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
				// not on land and not on the shore's shallows; an iceberg of the biome's surface stays as it is
				if (floor >= waterY - 1 || !chunk.getBlockState(pos.set(x, waterY, z)).getFluidState().is(Fluids.WATER)) {
					continue;
				}
				OceanFormations.Floe floe = sheet.at(x, z);
				if (floe == null) {
					continue;
				}
				float inside = sheet.inside(floe);
				// thinner below towards the edge
				int below = Math.min(floe.below(), 1 + (int) inside);
				for (int above = floe.above(); above >= -below; above--) {
					int y = waterY + above;
					if (y <= floor) {
						break;
					}
					if (!isOpen(chunk.getBlockState(pos.set(x, y, z)))) {
						// a wreck's mast, a rock: the ice closes around it
						if (above > 0) {
							continue;
						}
						break;
					}
					BlockState state = above == floe.above() ? Blocks.SNOW_BLOCK.defaultBlockState()
						: above > 0 ? (inside < 1.5F && above == 1 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState()
						: above > -2 ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.BLUE_ICE.defaultBlockState();
					chunk.setBlockState(pos.set(x, y, z), state);
				}
				placed = true;
			}
		}
		return placed;
	}

	// air, or water with at most a plant in it
	private static boolean isOpen(BlockState state) {
		return state.isAir() || state.getFluidState().is(Fluids.WATER) && !state.hasProperty(BlockStateProperties.WATERLOGGED);
	}

	public record Config(float seaStacks, int seaStackHeight, float iceSheets, int iceSheetSize) {
		public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.FLOAT.fieldOf("sea_stacks").forGetter(Config::seaStacks),
			Codec.intRange(4, 512).fieldOf("sea_stack_height").forGetter(Config::seaStackHeight),
			Codec.FLOAT.fieldOf("ice_sheets").forGetter(Config::iceSheets),
			Codec.intRange(8, 512).fieldOf("ice_sheet_size").forGetter(Config::iceSheetSize)
		).apply(instance, Config::new));
	}
}
