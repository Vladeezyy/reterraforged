package raccoonman.reterraforged.world.worldgen.feature;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.AquaticFeatures;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.terrain.populator.Atolls;

/** The corals of the atolls' reefs (Atolls): the warm ocean's own, which it has only here and there */
public record AtollReefFeature() implements Feature {
	public static final MapCodec<AtollReefFeature> CODEC = MapCodec.unit(AtollReefFeature::new);
	private static final int CORALS = 7;

	@Override
	public MapCodec<AtollReefFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		RandomState randomState = level.getLevel().getChunkSource().randomState();
		// the feature is in every biome's list: nothing to do in the nether, the end and other generators' worlds
		if (!((Object) randomState instanceof RTFRandomState rtfRandomState) || rtfRandomState.generatorContext() == null) {
			return false;
		}
		Atolls atolls = rtfRandomState.generatorContext().generator.getHeightmap().atolls();
		if (atolls == null) {
			return false;
		}
		int minX = origin.getX() & ~15, minZ = origin.getZ() & ~15;
		boolean placed = false;
		var corals = level.registryAccess().lookupOrThrow(Registries.FEATURE).getValue(AquaticFeatures.WARM_OCEAN_VEGETATION);
		if (corals == null) {
			return false;
		}
		for (int i = 0; i < CORALS; i++) {
			int x = minX + random.nextInt(16), z = minZ + random.nextInt(16);
			if (!atolls.isReef(x, z)) {
				continue;
			}
			BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
			placed |= corals.place(level, chunkGenerator, random, pos);
		}
		return placed;
	}
}
