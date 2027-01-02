package raccoonman.reterraforged.world.worldgen.underground;

import java.util.Map;

import com.mojang.serialization.Codec;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;
import net.minecraft.world.level.material.Fluids;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;

/**
 * A chunk's part of the underground rivers, the lava tunnels and the great caverns, once for each chunk before everything else:
 * their water and lava, which lie still, rock where a cave would let them out, and what grows there. Only the chunk itself is
 * written.
 */
public class UndergroundFeature extends Feature<NoneFeatureConfiguration> {
	private static final int SIDE = ChunkVoids.SIDE;
	private static final int[] BESIDE = { -1, 1, -SIDE, SIDE };
	private static final Direction[] FACES = { Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH };
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	private enum Style {
		RIVER, COLD_RIVER, LAVA, STONE, GREEN, CRYSTAL
	}

	public UndergroundFeature(Codec<NoneFeatureConfiguration> codec) {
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
		if (ctx.underground == null) {
			return false;
		}
		int chunkX = placeContext.origin().getX() >> 4, chunkZ = placeContext.origin().getZ() >> 4;
		ChunkVoids voids = ctx.underground.at(ctx, chunkX, chunkZ);
		if (voids.isEmpty()) {
			return false;
		}
		ChunkAccess chunk = level.getChunk(placeContext.origin());
		// the ground a structure brings along into a tunnel stays
		boolean built = hasStructures(level, chunk, voids);
		for (ChunkVoids.Layer layer : voids.layers) {
			Style style = style(ctx, layer, chunkX, chunkZ);
			fill(chunk, layer, style, built);
			if (!built) {
				dress(chunk, layer, style, seed(layer));
			}
		}
		return true;
	}

	private static int seed(ChunkVoids.Layer layer) {
		return layer.owner instanceof Caverns.Cavern cavern ? cavern.seed() : layer.owner instanceof Tunnels tunnels && tunnels.lava ? 9_311 : 4_177;
	}

	private static Style style(GeneratorContext ctx, ChunkVoids.Layer layer, int chunkX, int chunkZ) {
		if (layer.owner instanceof Caverns.Cavern cavern) {
			return switch (cavern.look()) {
				case STONE -> Style.STONE;
				case GREEN -> Style.GREEN;
				case CRYSTAL -> Style.CRYSTAL;
			};
		}
		if (((Tunnels) layer.owner).lava) {
			return Style.LAVA;
		}
		Cell cell = new Cell();
		ctx.lookup.applyCell(cell, (chunkX << 4) + 8, (chunkZ << 4) + 8, true, false);
		return cell.temperature < Temperature.LEVEL_1.min() ? Style.COLD_RIVER : Style.RIVER;
	}

	private static boolean hasStructures(WorldGenLevel level, ChunkAccess chunk, ChunkVoids voids) {
		ChunkPos pos = chunk.getPos();
		BoundingBox box = new BoundingBox(pos.getMinBlockX() - 4, voids.lowest() - 4, pos.getMinBlockZ() - 4, pos.getMaxBlockX() + 4, voids.highest() + 4, pos.getMaxBlockZ() + 4);
		for (Map.Entry<Structure, LongSet> entry : chunk.getAllReferences().entrySet()) {
			if (entry.getKey() instanceof MineshaftStructure) {
				continue;
			}
			for (LongIterator starts = entry.getValue().iterator(); starts.hasNext();) {
				long start = starts.nextLong();
				StructureStart found = level.getChunk(ChunkPos.getX(start), ChunkPos.getZ(start), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(entry.getKey());
				if (found == null || !found.isValid() || !found.getBoundingBox().intersects(box)) {
					continue;
				}
				for (StructurePiece piece : found.getPieces()) {
					if (piece.getBoundingBox().intersects(box)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private static void fill(ChunkAccess chunk, ChunkVoids.Layer layer, Style style, boolean built) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ();
		BlockState fluid = (style == Style.LAVA ? Blocks.LAVA : Blocks.WATER).defaultBlockState();
		for (int i = 0; i < 256; i++) {
			int a = i & 15, b = i >> 4, x = minX + a, z = minZ + b, at = ChunkVoids.index(a, b);
			int low = layer.low[at], high = layer.high[at], level = layer.level[at];
			// what stands beside water or an open hall
			for (int side = 0; side < 4; side++) {
				int next = at + BESIDE[side];
				for (int y = layer.low[next], top = layer.high[next]; y <= top; y++) {
					if (y >= low && y <= high) {
						y = high;
						continue;
					}
					BlockState state = chunk.getBlockState(pos.set(x, y, z));
					boolean wet = !state.getFluidState().isEmpty();
					if (y <= layer.level[next] ? isLoose(state) && !(wet && state.getFluidState().is(style == Style.LAVA ? Fluids.LAVA : Fluids.WATER)) : wet && !layer.open[next]) {
						chunk.setBlockState(pos, rock(style, y), false);
					}
				}
			}
			if (high < low) {
				continue;
			}
			for (int y = low; y <= high; y++) {
				BlockState state = chunk.getBlockState(pos.set(x, y, z)), here = y <= level ? fluid : AIR;
				if (state != here && !(state.isAir() && here.isAir()) && (!built || isLoose(state))) {
					chunk.setBlockState(pos, here, false);
				}
			}
			if (isLoose(chunk.getBlockState(pos.set(x, low - 1, z)))) {
				chunk.setBlockState(pos, rock(style, low - 1), false);
			}
			if (!layer.open[at]) {
				BlockState roof = chunk.getBlockState(pos.set(x, high + 1, z));
				if (!roof.getFluidState().isEmpty() || roof.getBlock() instanceof FallingBlock) {
					chunk.setBlockState(pos, rock(style, high + 1), false);
				}
			}
		}
	}

	private static boolean isLoose(BlockState state) {
		return state.isAir() || !state.getFluidState().isEmpty() || state.getBlock() instanceof FallingBlock;
	}

	private static BlockState rock(Style style, int y) {
		return (style == Style.LAVA ? Blocks.BLACKSTONE : y < 0 ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState();
	}

	// the walls, the floor and the roof, and what hangs and grows on them
	private static void dress(ChunkAccess chunk, ChunkVoids.Layer layer, Style style, int seed) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ();
		for (int i = 0; i < 256; i++) {
			int a = i & 15, b = i >> 4, x = minX + a, z = minZ + b, at = ChunkVoids.index(a, b);
			int low = layer.low[at], high = layer.high[at], level = layer.level[at];
			for (int side = 0; side < 4; side++) {
				int next = at + BESIDE[side];
				for (int y = layer.low[next], top = layer.open[next] ? Math.min(layer.high[next], layer.level[next]) : layer.high[next]; y <= top; y++) {
					if (y >= low && y <= high) {
						y = high;
						continue;
					}
					paint(chunk, pos.set(x, y, z), wall(style, seed, x, y, z));
				}
			}
			if (high < low) {
				continue;
			}
			float speck = SeaStack.unit(SeaStack.hash(seed + 11, x, z)), patch = SeaStack.value(seed + 12, x / 7.0F, 0.0F, z / 7.0F);
			boolean wet = level >= low;
			paint(chunk, pos.set(x, low - 1, z), floor(style, wet, level - low, speck, patch));
			if (layer.open[at]) {
				continue;
			}
			paint(chunk, pos.set(x, high + 1, z), wall(style, seed, x, high + 1, z));
			if (style == Style.LAVA) {
				continue;
			}
			if (wet) {
				if (style != Style.COLD_RIVER && speck < 0.05F && level - low < 6) {
					chunk.setBlockState(pos.set(x, low, z), Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + (int) (speck * 79.0F)), false);
				} else if (speck > 0.9F && style != Style.CRYSTAL && style != Style.COLD_RIVER) {
					chunk.setBlockState(pos.set(x, low, z), Blocks.SEAGRASS.defaultBlockState(), false);
				}
			} else if (high - low > 2) {
				BlockState plant = plant(style, speck, patch);
				if (plant != null && !isLoose(chunk.getBlockState(pos.set(x, low - 1, z)))) {
					chunk.setBlockState(pos.set(x, low, z), plant, false);
				}
			}
			hang(chunk, pos, style, seed, x, z, Math.max(low, level + 1), high, speck);
			lichen(chunk, pos, layer, style, seed, x, z, at, Math.max(low, level + 1), high);
		}
	}

	private static void paint(ChunkAccess chunk, BlockPos pos, Block block) {
		if (block != null && chunk.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)) {
			chunk.setBlockState(pos, block.defaultBlockState(), false);
		}
	}

	private static Block wall(Style style, int seed, int x, int y, int z) {
		float vein = SeaStack.value(seed + 13, x / 5.5F, y / 4.0F, z / 5.5F);
		return switch (style) {
			case RIVER -> vein > 0.72F ? Blocks.MOSS_BLOCK : vein > 0.6F ? Blocks.MOSSY_COBBLESTONE : vein < 0.26F ? Blocks.ANDESITE : null;
			case COLD_RIVER -> vein > 0.6F ? Blocks.PACKED_ICE : vein > 0.52F ? Blocks.BLUE_ICE : vein < 0.26F ? Blocks.DIORITE : null;
			case LAVA -> vein > 0.68F ? Blocks.MAGMA_BLOCK : vein > 0.45F ? Blocks.BASALT : vein > 0.3F ? Blocks.BLACKSTONE : Blocks.SMOOTH_BASALT;
			case STONE -> vein > 0.68F ? Blocks.TUFF : vein < 0.3F ? Blocks.CALCITE : null;
			case GREEN -> vein > 0.52F ? Blocks.MOSS_BLOCK : vein < 0.28F ? Blocks.CLAY : null;
			case CRYSTAL -> vein > 0.62F ? Blocks.AMETHYST_BLOCK : vein > 0.5F ? Blocks.CALCITE : vein < 0.34F ? Blocks.SMOOTH_BASALT : null;
		};
	}

	private static Block floor(Style style, boolean wet, int deep, float speck, float patch) {
		return switch (style) {
			case RIVER -> wet ? patch > 0.62F ? Blocks.CLAY : patch < 0.36F ? Blocks.MUD : speck < 0.3F ? Blocks.STONE : Blocks.GRAVEL : patch > 0.5F ? Blocks.MOSS_BLOCK : speck < 0.3F ? Blocks.MOSSY_COBBLESTONE : null;
			case COLD_RIVER -> wet ? patch > 0.5F ? Blocks.GRAVEL : Blocks.PACKED_ICE : patch > 0.45F ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE;
			case LAVA -> speck < 0.3F ? Blocks.MAGMA_BLOCK : patch > 0.5F ? Blocks.BASALT : Blocks.BLACKSTONE;
			case STONE -> wet ? Blocks.GRAVEL : patch > 0.66F ? Blocks.TUFF : patch < 0.3F ? Blocks.GRAVEL : null;
			case GREEN -> wet ? patch > 0.5F ? Blocks.CLAY : Blocks.MUD : Blocks.MOSS_BLOCK;
			case CRYSTAL -> wet ? Blocks.CALCITE : patch > 0.6F ? Blocks.AMETHYST_BLOCK : patch > 0.42F ? Blocks.CALCITE : patch < 0.25F ? Blocks.SMOOTH_BASALT : null;
		};
	}

	private static BlockState plant(Style style, float speck, float patch) {
		return switch (style) {
			case RIVER -> patch > 0.5F ? speck < 0.3F ? Blocks.MOSS_CARPET.defaultBlockState() : speck > 0.93F ? Blocks.FERN.defaultBlockState() : null : null;
			case GREEN -> speck < 0.2F ? Blocks.MOSS_CARPET.defaultBlockState() : speck < 0.34F ? Blocks.SHORT_GRASS.defaultBlockState() : speck > 0.97F ? Blocks.FLOWERING_AZALEA.defaultBlockState() : speck > 0.93F ? Blocks.AZALEA.defaultBlockState() : null;
			case CRYSTAL -> patch > 0.6F && speck < 0.28F ? Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP) : null;
			default -> null;
		};
	}

	private static void hang(ChunkAccess chunk, BlockPos.MutableBlockPos pos, Style style, int seed, int x, int z, int low, int high, float speck) {
		if (high - low < 4) {
			return;
		}
		float grove = SeaStack.value(seed + 14, x / 11.0F, 0.0F, z / 11.0F);
		if (style == Style.CRYSTAL) {
			if (speck > 0.9F && chunk.getBlockState(pos.set(x, high + 1, z)).is(Blocks.AMETHYST_BLOCK)) {
				chunk.setBlockState(pos.set(x, high, z), Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.DOWN), false);
			}
			return;
		}
		// cave vines at their last age: they give light and never grow
		if (style == Style.COLD_RIVER || speck < 1.0F - (style == Style.GREEN ? 0.16F : 0.1F) * Math.max(0.0F, grove - 0.35F) * 2.6F || isLoose(chunk.getBlockState(pos.set(x, high + 1, z)))) {
			return;
		}
		int length = 1 + (SeaStack.hash(seed + 15, x, z) >>> 9) % Math.min(style == Style.GREEN ? 11 : 7, high - low - 1);
		for (int i = 0; i < length; i++) {
			boolean berries = (SeaStack.hash(seed + 16 + i, x, z) >>> 7 & 3) == 0;
			BlockState vine = i == length - 1 ? Blocks.CAVE_VINES.defaultBlockState().setValue(GrowingPlantHeadBlock.AGE, GrowingPlantHeadBlock.MAX_AGE) : Blocks.CAVE_VINES_PLANT.defaultBlockState();
			chunk.setBlockState(pos.set(x, high - i, z), vine.setValue(CaveVines.BERRIES, berries), false);
		}
	}

	// on the walls that are in the chunk
	private static void lichen(ChunkAccess chunk, BlockPos.MutableBlockPos pos, ChunkVoids.Layer layer, Style style, int seed, int x, int z, int at, int low, int high) {
		for (int side = 0; side < 4; side++) {
			int next = at + BESIDE[side], wallX = x + FACES[side].getStepX(), wallZ = z + FACES[side].getStepZ();
			if (wallX >> 4 != x >> 4 || wallZ >> 4 != z >> 4) {
				continue;
			}
			for (int y = low; y <= high; y++) {
				if (layer.is(next, y)) {
					y = layer.high[next];
					continue;
				}
				if ((SeaStack.hash(seed + 17 + y, x, z) >>> 6 & 31) > (style == Style.COLD_RIVER ? 1 : 3) || !chunk.getBlockState(pos.set(x, y, z)).isAir()) {
					continue;
				}
				if (!isLoose(chunk.getBlockState(pos.set(wallX, y, wallZ)))) {
					chunk.setBlockState(pos.set(x, y, z), Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(FACES[side]), true), false);
				}
			}
		}
	}
}
