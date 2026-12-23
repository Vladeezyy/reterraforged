package raccoonman.reterraforged.world.worldgen.feature;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;

/** The ground under trees and plants, for what lies on it (WindfallFeature, BouldersFeature). */
public final class GroundUtils {
	/** No ground to lie on: water, a tree's trunk, something built. */
	static final int NONE = Integer.MIN_VALUE;

	/** Every block put, for the self tests; null in the game. */
	private static final Set<BlockPos> WRITTEN = Boolean.getBoolean("rtf.selftest") ? ConcurrentHashMap.newKeySet() : null;

	private GroundUtils() {
	}

	/** The blocks put since the last call (self tests only). */
	public static List<BlockPos> takeWritten() {
		List<BlockPos> list = new ArrayList<>(WRITTEN);
		WRITTEN.clear();
		return list;
	}

	/** Whether the preset builds this world: the features are on every biome's list, in other dimensions too. */
	static boolean isPresetWorld(WorldGenLevel level) {
		return (Object) level.getLevel().getChunkSource().randomState() instanceof RTFRandomState state && state.generatorContext() != null;
	}

	/** Whether a village or the like stands in the chunk or next to it: a boulder and a tree reach into the next chunk. */
	static boolean hasBuildings(WorldGenLevel level, int chunkX, int chunkZ) {
		for (int x = chunkX - 1; x <= chunkX + 1; x++) {
			for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
				ChunkAccess chunk = level.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES);
				for (Structure structure : chunk.getAllReferences().keySet()) {
					if (structure.step() == GenerationStep.Decoration.SURFACE_STRUCTURES && !chunk.getReferencesForStructure(structure).isEmpty()) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** The highest block of natural ground in the column, or NONE. */
	static int ground(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
		boolean trunk = false;
		for (int i = 0; i < 48 && y > level.getMinY(); i++, y--) {
			BlockState state = level.getBlockState(pos.set(x, y, z));
			if (state.is(BlockTags.LOGS)) {
				trunk = true;
			} else if (state.isAir() || state.is(BlockTags.LEAVES)) {
				trunk = false;
			} else if (state.getFluidState().isEmpty() && (isPlant(state) || !state.blocksMotion())) {
				// under a trunk these are its roots or vines
				continue;
			} else {
				// well above the ground the terrain had: a boulder, ours or of another mod
				return trunk || !isNatural(state) || y > level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) ? NONE : y;
			}
		}
		return NONE;
	}

	static boolean isNatural(BlockState state) {
		return state.is(BlockTags.SUBSTRATE_OVERWORLD) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.SAND) || state.is(BlockTags.TERRACOTTA)
			|| state.is(Blocks.GRAVEL) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE) || state.is(Blocks.CLAY);
	}

	private static boolean isPlant(BlockState state) {
		return state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.FLOWERS) || state.getBlock() instanceof SaplingBlock || state.is(Blocks.SNOW);
	}

	/** Air and what gives way: leaves, grass, flowers, snow layers; not water. */
	static boolean isFree(BlockState state) {
		return state.isAir() || state.is(BlockTags.LEAVES) || state.getFluidState().isEmpty() && isPlant(state);
	}

	/** Puts the block and takes away the upper half of a plant that stood there. */
	static void set(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z, BlockState state) {
		level.setBlock(pos.set(x, y, z), state, 2);
		if (WRITTEN != null) {
			WRITTEN.add(pos.immutable());
		}
		if (level.getBlockState(pos.set(x, y + 1, z)).getBlock() instanceof DoublePlantBlock) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
		}
	}
}
