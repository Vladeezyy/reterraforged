package raccoonman.reterraforged.world.worldgen.feature;

import com.mojang.serialization.Codec;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;

/**
 * Where a cave comes out of the ground, single blocks of its thin roof are left hanging in the air (generation version 8). Once
 * for each chunk before all its features: a few blocks at the top of a column that touch nothing but air are taken away. Only
 * the chunk itself is written; what reaches into the next one is found again by that one.
 */
public class LooseBlocksFeature extends Feature<NoneFeatureConfiguration> {
	// a roof thicker than this is not looked at; a piece of more blocks stays
	private static final int THICKEST = 5, LARGEST = 24;
	private static final Direction[] SIDES = Direction.values();

	public LooseBlocksFeature(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> placeContext) {
		WorldGenLevel level = placeContext.level();
		// the feature is in every biome's list: nothing to do in the nether, the end and other generators' worlds
		if (!((Object) level.getLevel().getChunkSource().randomState() instanceof RTFRandomState rtfRandomState) || rtfRandomState.generatorContext() == null) {
			return false;
		}
		ChunkAccess chunk = level.getChunk(placeContext.origin());
		int chunkX = placeContext.origin().getX() >> 4, chunkZ = placeContext.origin().getZ() >> 4;
		int sea = rtfRandomState.generatorContext().levels.waterY;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		LongArrayList piece = null;
		boolean removed = false;
		for (int i = 0; i < 256; i++) {
			int x = (chunkX << 4) + (i & 15), z = (chunkZ << 4) + (i >> 4);
			// two pieces may hang over each other
			for (int again = 0; again < 3; again++) {
				int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, i & 15, i >> 4);
				if (top < sea || !isThin(chunk, pos, x, top, z)) {
					break;
				}
				piece = piece == null ? new LongArrayList(LARGEST) : piece;
				if (!isLoose(level, pos, x, top, z, chunkX, chunkZ, piece)) {
					break;
				}
				for (int k = 0; k < piece.size(); k++) {
					pos.set(piece.getLong(k));
					if (pos.getX() >> 4 == chunkX && pos.getZ() >> 4 == chunkZ) {
						chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
					}
				}
				removed = true;
			}
		}
		return removed;
	}

	private static boolean isSolid(BlockState state) {
		return state.getFluidState().isEmpty() && Heightmap.Types.OCEAN_FLOOR_WG.isOpaque().test(state);
	}

	private static boolean isThin(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int top, int z) {
		for (int y = top - 1; y >= top - THICKEST; y--) {
			if (chunk.getBlockState(pos.set(x, y, z)).isAir()) {
				return true;
			}
		}
		return false;
	}

	// the blocks joined to this one, if there are few of them and no water holds them (an iceberg)
	private static boolean isLoose(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z, int chunkX, int chunkZ, LongArrayList piece) {
		piece.clear();
		piece.add(BlockPos.asLong(x, y, z));
		for (int k = 0; k < piece.size(); k++) {
			long at = piece.getLong(k);
			for (Direction side : SIDES) {
				pos.set(at).move(side);
				if (piece.contains(pos.asLong())) {
					continue;
				}
				// the chunks beside this one are as far as a feature sees
				if (Math.abs((pos.getX() >> 4) - chunkX) > 1 || Math.abs((pos.getZ() >> 4) - chunkZ) > 1) {
					return false;
				}
				BlockState state = level.getBlockState(pos);
				if (!state.getFluidState().isEmpty()) {
					return false;
				}
				if (isSolid(state)) {
					if (piece.size() == LARGEST) {
						return false;
					}
					piece.add(pos.asLong());
				}
			}
		}
		return true;
	}
}
