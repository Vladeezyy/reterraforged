package raccoonman.reterraforged.world.worldgen.feature;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.BasaltColumns;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.LavaFlows;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Volcanoes;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;

/**
 * A chunk's part of the basalt columns, the lava flows and the lakes in the calderas, before all other features: the ground has
 * their shapes already (BasaltColumns, LavaFlows, Volcanoes), this puts the rock, the lava and the water. Only the chunk itself
 * is written.
 */
public class VolcanoFeature extends Feature<NoneFeatureConfiguration> {
	// how deep the rock of a flow and of the columns goes
	private static final int FLOW_DEPTH = 5, COLUMN_DEPTH = 18;

	public VolcanoFeature(Codec<NoneFeatureConfiguration> codec) {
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
		var heightmap = ctx.generator.getHeightmap();
		int minX = placeContext.origin().getX() & ~15, minZ = placeContext.origin().getZ() & ~15;
		ChunkAccess chunk = null;
		if (heightmap.basaltColumns() != null) {
			BasaltColumns.Field last = null;
			// a field is in one square of the grid: at most four of them meet in a chunk
			for (int i = 0; i < 4; i++) {
				BasaltColumns.Field field = heightmap.basaltColumns().at(heightmap, minX + (i & 1) * 15, minZ + (i >> 1) * 15);
				if (field != null && field != last && BasaltColumns.reaches(field, minX, minZ, minX + 15, minZ + 15)) {
					chunk = level.getChunk(placeContext.origin());
					columns(chunk, field, minX, minZ);
				}
				last = field;
			}
		}
		if (heightmap.volcanoes() != null) {
			for (Volcanoes.Volcano volcano : heightmap.volcanoes().around(heightmap, minX, minZ, minX + 15, minZ + 15)) {
				LavaFlows.Area area = LavaFlows.area(volcano.flows(), minX, minZ, 16, 1.0F);
				if (area != null) {
					chunk = level.getChunk(placeContext.origin());
					flows(ctx, chunk, area, minX, minZ);
				}
				if (volcano.caldera() != null) {
					chunk = level.getChunk(placeContext.origin());
					lake(chunk, heightmap.volcanoes(), volcano.caldera(), minX, minZ);
				}
			}
		}
		return chunk != null;
	}

	private static void columns(ChunkAccess chunk, BasaltColumns.Field field, int minX, int minZ) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BasaltColumns.Column column = new BasaltColumns.Column();
		for (int i = 0; i < 256; i++) {
			int x = minX + (i & 15), z = minZ + (i >> 4);
			BasaltColumns.column(field, x, z, column);
			if (column.out) {
				continue;
			}
			int kind = (column.hash >>> 8 & 255) % 10;
			BlockState rock = (kind < 6 ? Blocks.BASALT : kind < 9 ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE).defaultBlockState();
			int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, i & 15, i >> 4);
			for (int y = top; y > top - COLUMN_DEPTH && y > chunk.getMinBuildHeight(); y--) {
				BlockState state = chunk.getBlockState(pos.set(x, y, z));
				if (state.isAir() || !state.getFluidState().isEmpty()) {
					break;
				}
				chunk.setBlockState(pos, rock, false);
			}
			clearPlants(chunk, pos, x, top, z);
		}
	}

	private static void flows(GeneratorContext ctx, ChunkAccess chunk, LavaFlows.Area area, int minX, int minZ) {
		Tile.Chunk tile = ctx.cache.provideAtChunk(minX >> 4, minZ >> 4).getChunkReader(minX >> 4, minZ >> 4);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < 256; i++) {
			LavaFlows.Flow flow = area.flow[i];
			if (flow == null) {
				continue;
			}
			int x = minX + (i & 15), z = minZ + (i >> 4);
			int hash = LavaFlows.hash(flow.seed(), x, z);
			// ragged at its edge
			float edge = area.distance[i] - area.width[i] + (hash & 255) / 255.0F * 2.0F;
			var cell = tile.getCell(i & 15, i >> 4);
			if (edge >= 1.6F || !cell.terrain.isVolcano()) {
				continue;
			}
			int top = ctx.levels.scale(cell.height);
			float lava = area.fromLava(i);
			Block surface = lava < 0.0F ? Blocks.LAVA : crust(flow, lava, area.along[i], LavaFlows.hash(flow.seed() + 1, x >> 1, z >> 1), hash);
			// whole also over a cave, which would drain it
			for (int y = top; y > top - FLOW_DEPTH; y--) {
				Block block = y == top ? surface : lava < 1.0F && y == top - 1 ? Blocks.MAGMA_BLOCK : Blocks.BASALT;
				chunk.setBlockState(pos.set(x, y, z), block.defaultBlockState(), false);
			}
			clearPlants(chunk, pos, x, top, z);
		}
	}

	// a neighbour that was made first has put its grass over the border, on the ground that is now rock or lava
	private static void clearPlants(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int top, int z) {
		for (int y = top + 1; y <= top + 2; y++) {
			BlockState state = chunk.getBlockState(pos.set(x, y, z));
			if (!state.isAir() && state.getFluidState().isEmpty() && state.getCollisionShape(chunk, pos).isEmpty()) {
				chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
			}
		}
	}

	// black and cracked beside the lava and below its end, grey and crumbling when it is old
	private static Block crust(LavaFlows.Flow flow, float lava, float along, int lump, int hash) {
		int kind = lump >>> 7 & 127, grain = hash >>> 9 & 127;
		if (flow.live() > 0) {
			float heat = lava < 2.5F ? 0.3F : 0.16F - Math.max(0.0F, along - flow.live() * 4.0F) * 0.0014F;
			if (grain < heat * 127.0F) {
				return Blocks.MAGMA_BLOCK;
			}
		}
		if (flow.age() > 0.6F) {
			return kind < 38 ? Blocks.SMOOTH_BASALT : kind < 74 ? Blocks.BASALT : kind < 108 ? Blocks.TUFF : Blocks.GRAVEL;
		}
		return kind < 50 ? Blocks.BLACKSTONE : kind < 96 ? Blocks.BASALT : Blocks.SMOOTH_BASALT;
	}

	private static void lake(ChunkAccess chunk, Volcanoes volcanoes, Volcanoes.Caldera caldera, int minX, int minZ) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int seed = (int) caldera.seed(), lowest = caldera.level() - caldera.depth() - 3;
		for (int i = 0; i < 256; i++) {
			int x = minX + (i & 15), z = minZ + (i >> 4);
			float from = volcanoes.fromWater(caldera, x, z);
			if (from >= 4.0F) {
				continue;
			}
			int grain = LavaFlows.hash(seed, x, z) >>> 9 & 127, lump = LavaFlows.hash(seed + 1, x >> 2, z >> 2) >>> 9 & 127;
			int bed = from < 0.0F ? volcanoes.bed(caldera, from, x, z) : caldera.level() + 1;
			if (from < 0.0F && bed < caldera.level()) {
				for (int y = caldera.level(); y > bed; y--) {
					chunk.setBlockState(pos.set(x, y, z), Blocks.WATER.defaultBlockState(), false);
				}
				Block ground = lump < 30 ? Blocks.CLAY : lump < 75 ? Blocks.GRAVEL : lump < 105 ? Blocks.TUFF : Blocks.SMOOTH_BASALT;
				chunk.setBlockState(pos.set(x, bed, z), ground.defaultBlockState(), false);
			} else if (from < 0.0F && bed > caldera.level()) {
				// the island: cinders, and embers in the hollow on its top
				float dx = x - caldera.islandX(), dz = z - caldera.islandZ();
				boolean hot = dx * dx + dz * dz < caldera.islandRadius() * caldera.islandRadius() * 0.035F;
				Block ground = hot && grain < 60 ? Blocks.MAGMA_BLOCK : lump < 50 ? Blocks.BASALT : lump < 90 ? Blocks.TUFF : Blocks.BLACKSTONE;
				for (int y = bed; y > bed - 4; y--) {
					chunk.setBlockState(pos.set(x, y, z), ground.defaultBlockState(), false);
				}
			} else if (from < 3.0F && grain < 127.0F * (1.0F - Math.max(0.0F, from) / 3.5F)) {
				int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, i & 15, i >> 4);
				if (top <= caldera.level() + 2 && top >= caldera.level() - 1) {
					chunk.setBlockState(pos.set(x, top, z), (lump < 60 ? Blocks.GRAVEL : lump < 95 ? Blocks.SAND : Blocks.TUFF).defaultBlockState(), false);
				}
			}
			// caves beside and under it would drain it
			for (int y = Math.min(bed, caldera.level() + 1) - 1, end = from < 0.0F ? bed - 3 : lowest; y >= end; y--) {
				BlockState state = chunk.getBlockState(pos.set(x, y, z));
				if (state.isAir() || !state.getFluidState().isEmpty()) {
					chunk.setBlockState(pos, Blocks.TUFF.defaultBlockState(), false);
				}
			}
		}
	}
}
