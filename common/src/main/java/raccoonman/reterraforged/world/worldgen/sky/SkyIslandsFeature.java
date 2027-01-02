package raccoonman.reterraforged.world.worldgen.sky;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;

/**
 * A chunk's part of the ponds of the sky islands and the water that falls from them into the sea, as the game's own rules would
 * leave it, so nothing flows when a chunk is loaded. Only the chunk itself is written.
 */
public class SkyIslandsFeature extends Feature<NoneFeatureConfiguration> {

	public SkyIslandsFeature(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> placeContext) {
		WorldGenLevel level = placeContext.level();
		// the feature is in every biome's list: nothing to do in the nether, the end and other generators' worlds
		if (!((Object) level.getLevel().getChunkSource().randomState() instanceof RTFRandomState rtfRandomState) || rtfRandomState.generatorContext() == null) {
			return false;
		}
		GeneratorContext ctx = rtfRandomState.generatorContext();
		if (ctx.skyIslands == null) {
			return false;
		}
		int chunkX = placeContext.origin().getX() >> 4, chunkZ = placeContext.origin().getZ() >> 4;
		SkyIslands.SkyChunk sky = ctx.skyIslands.at(ctx.generator.getHeightmap(), chunkX, chunkZ);
		if (sky.group == null) {
			return false;
		}
		ChunkAccess chunk = level.getChunk(placeContext.origin());
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockState source = Blocks.WATER.defaultBlockState(), over = source.setValue(LiquidBlock.LEVEL, 1), falling = source.setValue(LiquidBlock.LEVEL, 8);
		boolean placed = false;
		for (int at = 0; at < 256; at++) {
			int x = (chunkX << 4) + (at & 15), z = (chunkZ << 4) + (at >> 4);
			int water = sky.water[at], fall = sky.fall[at];
			if (SkyIslands.SkyChunk.is(water)) {
				int bed = sky.high[at], grain = SeaStack.hash(7_919, x, z) & 7;
				chunk.setBlockState(pos.set(x, bed, z), (grain < 2 ? Blocks.CLAY : grain < 4 ? Blocks.MOSS_BLOCK : Blocks.DIRT).defaultBlockState(), false);
				for (int y = bed + 1; y <= water; y++) {
					chunk.setBlockState(pos.set(x, y, z), source, false);
				}
				placed = true;
			} else if (SkyIslands.SkyChunk.is(fall)) {
				chunk.setBlockState(pos.set(x, fall, z), over, false);
				for (int y = fall - 1; y > ctx.levels.waterY && chunk.getBlockState(pos.set(x, y, z)).isAir(); y--) {
					chunk.setBlockState(pos, falling, false);
				}
				placed = true;
			}
		}
		return placed;
	}
}
