package raccoonman.reterraforged.world.worldgen.feature;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.LavaFlows;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverRouter;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;

/**
 * Gardens on the plateaus' steps (Plateau Tiers): moss, azaleas and flowers on the level ground at the foot of the next step's
 * wall, in patches. Not in deserts and not where it is cold.
 */
public class PlateauGardensFeature extends Feature<NoneFeatureConfiguration> {
	// a wall: this much higher at one of these distances
	private static final int[] FAR = {6, 11};
	private static final int WALL = 8;
	private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
	private static final Block[] FLOWERS = {Blocks.ALLIUM, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.AZURE_BLUET, Blocks.POPPY, Blocks.LILY_OF_THE_VALLEY};
	private static final Block[] TALL = {Blocks.PEONY, Blocks.ROSE_BUSH, Blocks.LILAC, Blocks.LARGE_FERN};

	public PlateauGardensFeature(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> placeContext) {
		WorldGenLevel level = placeContext.level();
		RandomState randomState = level.getLevel().getChunkSource().randomState();
		if (!((Object) randomState instanceof RTFRandomState rtfRandomState) || rtfRandomState.generatorContext() == null) {
			return false;
		}
		GeneratorContext ctx = rtfRandomState.generatorContext();
		int minX = placeContext.origin().getX() & ~15, minZ = placeContext.origin().getZ() & ~15;
		Tile tile = ctx.cache.provideAtChunk(minX >> 4, minZ >> 4);
		// the chunk's first column in the tile, whose border reaches over the chunk's neighbours
		int border = tile.getBlockSize().border(), offX = border + minX - tile.getBlockX(), offZ = border + minZ - tile.getBlockZ();
		float wall = WALL * ctx.levels.unit;
		int seed = ctx.seed.root() + 20563;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		boolean placed = false;
		for (int i = 0; i < 256; i++) {
			int dx = i & 15, dz = i >> 4;
			Cell cell = tile.getCellRaw(offX + dx, offZ + dz);
			if (!RiverRouter.isPlateau(cell.terrain) || cell.gradient > 0.35F || cell.biome == BiomeType.DESERT || cell.temperature < Temperature.LEVEL_1.min() || cell.riverMask < 0.3F) {
				continue;
			}
			int x = minX + dx, z = minZ + dz;
			if ((LavaFlows.hash(seed, x >> 3, z >> 3) >>> 9 & 127) > 84 || !atWall(tile, offX + dx, offZ + dz, cell.height + wall)) {
				continue;
			}
			placed |= plant(level, pos, x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z, LavaFlows.hash(seed + 1, x, z), LavaFlows.hash(seed + 2, x >> 1, z >> 1));
		}
		return placed;
	}

	private static boolean atWall(Tile tile, int x, int z, float height) {
		for (int far : FAR) {
			for (int[] side : SIDES) {
				int px = x + side[0] * far, pz = z + side[1] * far;
				if (px >= 0 && pz >= 0 && px < tile.getBlockSize().total() && pz < tile.getBlockSize().total() && tile.getCellRaw(px, pz).height > height) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean plant(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z, int hash, int lump) {
		BlockState ground = level.getBlockState(pos.set(x, y - 1, z));
		if (!ground.is(Blocks.GRASS_BLOCK) || !level.isEmptyBlock(pos.set(x, y, z)) || !level.isEmptyBlock(pos.set(x, y + 1, z))) {
			return false;
		}
		int kind = hash >>> 8 & 255, which = hash >>> 17 & 63;
		boolean moss = (lump >>> 9 & 7) < 3;
		if (moss) {
			level.setBlock(pos.set(x, y - 1, z), Blocks.MOSS_BLOCK.defaultBlockState(), 2);
		}
		pos.set(x, y, z);
		if (kind < 14) {
			level.setBlock(pos, (which % 3 == 0 ? Blocks.AZALEA : Blocks.FLOWERING_AZALEA).defaultBlockState(), 2);
		} else if (kind < 34) {
			DoublePlantBlock.placeAt(level, TALL[which % TALL.length].defaultBlockState(), pos.immutable(), 2);
		} else if (kind < 92) {
			level.setBlock(pos, FLOWERS[(lump >>> 15 & 63) % FLOWERS.length].defaultBlockState(), 2);
		} else if (moss && kind < 130) {
			level.setBlock(pos, Blocks.MOSS_CARPET.defaultBlockState(), 2);
		}
		return true;
	}
}
