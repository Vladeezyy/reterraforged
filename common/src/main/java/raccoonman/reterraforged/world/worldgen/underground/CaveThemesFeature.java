package raccoonman.reterraforged.world.worldgen.underground;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;

/**
 * The walls of the caves under the ground in the blocks of the climate above: sandstone under a desert, ice under the snow, moss
 * under a jungle. In patches, fewer the deeper, and none in the caves' own biomes. Once for each chunk, after the ores; only the
 * chunk itself is written.
 */
public class CaveThemesFeature extends Feature<NoneFeatureConfiguration> {
	// so far under the ground there are none left
	private static final int DEPTH = 72;
	// the rock right under the ground is the surface's
	private static final int COVER = 5;

	private enum Theme {
		DESERT(Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, null, null),
		SAVANNA(Blocks.PACKED_MUD, Blocks.GRANITE, Blocks.TERRACOTTA, null, null),
		JUNGLE(Blocks.MOSS_BLOCK, Blocks.MOSSY_COBBLESTONE, Blocks.MOSS_BLOCK, Blocks.MOSS_CARPET, Blocks.HANGING_ROOTS),
		TEMPERATE(Blocks.TUFF, Blocks.CALCITE, Blocks.COARSE_DIRT, null, Blocks.HANGING_ROOTS),
		WET(Blocks.CLAY, Blocks.MOSSY_COBBLESTONE, Blocks.MUD, Blocks.MOSS_CARPET, Blocks.HANGING_ROOTS),
		COLD(Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.SNOW_BLOCK, null, null);

		final BlockState most, some, floor;
		// on the floor and on the roof
		final BlockState plant, root;

		Theme(Block most, Block some, Block floor, Block plant, Block root) {
			this.most = most.defaultBlockState();
			this.some = some.defaultBlockState();
			this.floor = floor.defaultBlockState();
			this.plant = plant == null ? null : plant.defaultBlockState();
			this.root = root == null ? null : root.defaultBlockState();
		}

		static Theme of(Cell cell) {
			if (cell.temperature < Temperature.LEVEL_1.min()) {
				return COLD;
			}
			if (cell.temperature >= Temperature.LEVEL_4.min()) {
				return DESERT;
			}
			if (cell.temperature >= Temperature.LEVEL_3.min()) {
				return cell.moisture > 0.1F ? JUNGLE : SAVANNA;
			}
			return cell.moisture > 0.3F ? WET : TEMPERATE;
		}
	}

	public CaveThemesFeature(Codec<NoneFeatureConfiguration> codec) {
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
		float amount = Math.min(1.0F, ctx.preset.caves().caveThemes);
		if (amount <= 0.0F) {
			return false;
		}
		ChunkAccess chunk = level.getChunk(placeContext.origin());
		int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ(), bottom = chunk.getMinBuildHeight();
		int[] ground = new int[256];
		int highest = Integer.MIN_VALUE;
		Theme[] themes = new Theme[256];
		Cell cell = new Cell();
		for (int i = 0; i < 256; i++) {
			ctx.lookup.applyCell(cell.reset(), minX + (i & 15), minZ + (i >> 4), true, false);
			ground[i] = ctx.levels.scale(cell.height) - COVER;
			highest = Math.max(highest, ground[i]);
			themes[i] = Theme.of(cell);
		}
		int lowest = Math.max(Math.max(0, bottom + 1), highest - DEPTH), seed = 7_451;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(), side = new BlockPos.MutableBlockPos();
		for (int index = chunk.getSectionsCount() - 1; index >= 0; index--) {
			int base = bottom + (index << 4);
			if (base > highest || base + 15 < lowest) {
				continue;
			}
			LevelChunkSection section = chunk.getSection(index);
			if (section.hasOnlyAir() || !section.maybeHas(BlockBehaviour.BlockStateBase::isAir)) {
				continue;
			}
			for (int y = 15; y >= 0; y--) {
				int blockY = base + y;
				if (blockY > highest || blockY < lowest) {
					continue;
				}
				for (int i = 0; i < 256; i++) {
					if (blockY > ground[i] || blockY < ground[i] - DEPTH || !section.getBlockState(i & 15, y, i >> 4).isAir()) {
						continue;
					}
					int x = minX + (i & 15), z = minZ + (i >> 4);
					// patches of 20 blocks or so; near the ground with the setting at 1 nearly all of it
					float patch = SeaStack.value(seed, x / 19.0F, blockY / 15.0F, z / 19.0F) - 0.45F * (ground[i] - blockY) / DEPTH;
					if (patch < 0.78F - 0.62F * amount || !isOwnRock(chunk, x, blockY, z, ground[i])) {
						continue;
					}
					Theme theme = themes[i];
					int grain = SeaStack.hash(seed + blockY, x, z) >>> 7 & 127;
					if (paint(chunk, side.set(x, blockY - 1, z), theme.floor) && theme.plant != null && grain < 20) {
						chunk.setBlockState(pos.set(x, blockY, z), theme.plant, false);
					}
					BlockState wall = SeaStack.value(seed + 1, x / 4.0F, blockY / 3.0F, z / 4.0F) > 0.62F ? theme.some : theme.most;
					if (paint(chunk, side.set(x, blockY + 1, z), wall) && theme.root != null && grain > 118 && chunk.getBlockState(pos.set(x, blockY, z)).isAir()) {
						chunk.setBlockState(pos, theme.root, false);
					}
					if ((x & 15) > 0) {
						paint(chunk, side.set(x - 1, blockY, z), wall);
					}
					if ((x & 15) < 15) {
						paint(chunk, side.set(x + 1, blockY, z), wall);
					}
					if ((z & 15) > 0) {
						paint(chunk, side.set(x, blockY, z - 1), wall);
					}
					if ((z & 15) < 15) {
						paint(chunk, side.set(x, blockY, z + 1), wall);
					}
				}
			}
		}
		return true;
	}

	// a lush cave, a dripstone cave, the deep dark and other mods' caves have their own look: there the biome is not the one above
	private static boolean isOwnRock(ChunkAccess chunk, int x, int y, int z, int ground) {
		return chunk.getNoiseBiome(x >> 2, y >> 2, z >> 2).equals(chunk.getNoiseBiome(x >> 2, ground + COVER >> 2, z >> 2));
	}

	private static boolean paint(ChunkAccess chunk, BlockPos pos, BlockState state) {
		if (!chunk.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)) {
			return false;
		}
		chunk.setBlockState(pos, state, false);
		return true;
	}
}
