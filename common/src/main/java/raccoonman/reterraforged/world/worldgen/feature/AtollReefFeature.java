package raccoonman.reterraforged.world.worldgen.feature;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.terrain.populator.Atolls;

/** The corals of the atolls' reefs (Atolls): vanilla's, which the warm oceans have only here and there */
public class AtollReefFeature extends Feature<NoneFeatureConfiguration> {
	private static final int CORALS = 7;

	public AtollReefFeature(Codec<NoneFeatureConfiguration> codec) {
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
		Atolls atolls = rtfRandomState.generatorContext().generator.getHeightmap().atolls();
		if (atolls == null) {
			return false;
		}
		RandomSource random = placeContext.random();
		int minX = placeContext.origin().getX() & ~15, minZ = placeContext.origin().getZ() & ~15;
		boolean placed = false;
		for (int i = 0; i < CORALS; i++) {
			int x = minX + random.nextInt(16), z = minZ + random.nextInt(16), kind = random.nextInt(3);
			if (!atolls.isReef(x, z)) {
				continue;
			}
			BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
			Feature<NoneFeatureConfiguration> coral = kind == 0 ? Feature.CORAL_TREE : kind == 1 ? Feature.CORAL_CLAW : Feature.CORAL_MUSHROOM;
			placed |= coral.place(FeatureConfiguration.NONE, level, placeContext.chunkGenerator(), random, pos);
		}
		return placed;
	}
}
