package raccoonman.reterraforged.world.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.level.chunk.ChunkGenerator;
import com.mojang.serialization.MapCodec;
import raccoonman.reterraforged.world.worldgen.feature.util.PlaceContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.DesertGround;
import raccoonman.reterraforged.world.worldgen.feature.BeachesFeature.Config;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * Shingle on cold coasts and under rocky ones, black sand on the coasts by volcanoes (#67): once for each chunk, before
 * the structures and the plants, the sand of its beaches and of the shallow sea in front of them becomes gravel or black.
 * What a coast is like is asked at the chunk's corners only and is the same from both sides of a chunk border; chunks
 * without a beach stop at their heightmap or their biomes. Only the chunk itself is written.
 */
public record BeachesFeature(Config config) implements Feature {
	public static final MapCodec<BeachesFeature> CODEC = Config.CODEC.fieldOf("config").xmap(BeachesFeature::new, BeachesFeature::config);
	// blocks below and above the sea's surface
	private static final int DEEPEST = 7, HIGHEST = 7;
	private static final int DEPTH = 5;
	// what lies behind a beach is looked at in this many steps to each side: 32 blocks for rock, 192 for volcanoes
	private static final int ROCK_STEP = 16, ROCK_STEPS = 2, VOLCANO_STEP = 64, VOLCANO_STEPS = 3;
	// a rocky coast: this many of the 25 places rise this many blocks above the sea
	private static final int ROCK_HEIGHT = 14, ROCK_PLACES = 5;

	@Override
	public MapCodec<BeachesFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		return this.place(new PlaceContext<>(this.config, level, chunkGenerator, random, origin));
	}

	private boolean place(PlaceContext<Config> placeContext) {
		WorldGenLevel level = placeContext.level();
		RandomState randomState = level.getLevel().getChunkSource().randomState();
		// the feature is in every biome's list: nothing to do in the nether, the end and other generators' worlds
		if (!((Object) randomState instanceof RTFRandomState rtfRandomState) || rtfRandomState.generatorContext() == null) {
			return false;
		}
		ChunkAccess chunk = level.getChunk(placeContext.origin());
		int waterY = placeContext.chunkGenerator().getSeaLevel() - 1;
		if (!hasBeach(chunk, waterY)) {
			return false;
		}
		Config config = placeContext.config();
		GeneratorContext ctx = rtfRandomState.generatorContext();
		int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ();
		float[] black = config.black() > 0.0F ? corners(minX, minZ, volcanoes(ctx, minX, minZ), Noises.simplex(ctx.seed.root() + 6711, 900, 1), config.black()) : null;
		float[] shingle = config.shingle() > 0.0F ? corners(minX, minZ, shingle(ctx, minX, minZ), Noises.simplex(ctx.seed.root() + 6712, 900, 1), config.shingle()) : null;
		if (black == null && shingle == null) {
			return false;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		RandomSource random = placeContext.random();
		boolean placed = false;
		for (int i = 0; i < 256; i++) {
			int x = minX + (i & 15), z = minZ + (i >> 4);
			int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
			if (top < waterY - DEEPEST || top > waterY + HIGHEST) {
				continue;
			}
			// ragged edges: patches of a few blocks, single ones between them; less of it out in the water
			float edge = 0.5F + (SeaStack.value(6713, x / 5.0F, 0.0F, z / 5.0F) - 0.5F) * 0.5F + (random.nextFloat() - 0.5F) * 0.15F + Math.max(0, waterY - 3 - top) * 0.12F;
			boolean isBlack = black != null && between(black, i) > edge;
			if (!isBlack && (shingle == null || between(shingle, i) <= edge)) {
				continue;
			}
			Holder<Biome> biome = level.getBiome(pos.set(x, top, z));
			// also the sand at the water where the forest behind reaches the shore; not a desert's
			if (!biome.is(BiomeTags.HAS_DESERT_PYRAMID) && !biome.is(BiomeTags.IS_BADLANDS)) {
				placed |= column(chunk, pos, random, x, top, z, waterY, isBlack);
			}
		}
		return placed;
	}

	private static boolean hasBeach(ChunkAccess chunk, int waterY) {
		for (int x = 2; x < 16; x += 4) {
			for (int z = 2; z < 16; z += 4) {
				int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
				if (top < waterY - DEEPEST || top > waterY + HIGHEST) {
					continue;
				}
				Holder<Biome> biome = chunk.getNoiseBiome((chunk.getPos().getMinBlockX() + x) >> 2, top >> 2, (chunk.getPos().getMinBlockZ() + z) >> 2);
				if (biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_OCEAN) || biome.is(Biomes.STONY_SHORE)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean column(ChunkAccess chunk, BlockPos.MutableBlockPos pos, RandomSource random, int x, int top, int z, int waterY, boolean black) {
		boolean placed = false;
		for (int depth = 0; depth < DEPTH; depth++) {
			int y = top - depth;
			BlockState state = chunk.getBlockState(pos.set(x, y, z));
			boolean loose = state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL);
			if (!loose && !state.is(Blocks.SANDSTONE)) {
				break;
			}
			Block block = black ? black(random, x, z, depth, y > waterY && loose) : loose ? shingle(random, x, z, depth) : Blocks.STONE;
			if (!state.is(block)) {
				chunk.setBlockState(pos, block.defaultBlockState());
				placed = true;
			}
		}
		return placed;
	}

	// gravel with patches of bigger stones
	private static Block shingle(RandomSource random, int x, int z, int depth) {
		if (depth > 0) {
			return Blocks.GRAVEL;
		}
		float patch = SeaStack.value(6714, x / 3.0F, 0.0F, z / 3.0F) + (random.nextFloat() - 0.5F) * 0.3F;
		return patch > 0.86F ? Blocks.COBBLESTONE : patch > 0.78F ? Blocks.ANDESITE : patch < 0.12F ? Blocks.STONE : Blocks.GRAVEL;
	}

	// the powders are the only black sand of the game. Water makes them concrete: only above the sea, rock in and under it
	private static Block black(RandomSource random, int x, int z, int depth, boolean dry) {
		float patch = SeaStack.value(6715, x / 4.0F, 0.0F, z / 4.0F) + (random.nextFloat() - 0.5F) * 0.3F;
		if (dry && depth < 2) {
			return patch > 0.75F ? Blocks.CONCRETE_POWDER.gray() : Blocks.CONCRETE_POWDER.black();
		}
		return patch > 0.75F ? Blocks.GRAVEL : patch < 0.25F ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE;
	}

	// the values at the four corners of a chunk, on the share of the coasts asked for; null: nothing anywhere in it
	private static float[] corners(int minX, int minZ, float[] values, Noise places, float share) {
		float sum = 0.0F;
		for (int i = 0; i < 4; i++) {
			if (values[i] > 0.0F) {
				values[i] *= DesertGround.part(places.compute(minX + (i & 1) * 16, minZ + (i >> 1) * 16, 0), share);
				sum += values[i];
			}
		}
		return sum > 0.0F ? values : null;
	}

	/** For the self test: 1 where every coast around the chunk is black (or shingle), 0 where none is, whatever the settings */
	public static float at(GeneratorContext ctx, int chunkX, int chunkZ, boolean black) {
		float[] values = black ? volcanoes(ctx, chunkX << 4, chunkZ << 4) : shingle(ctx, chunkX << 4, chunkZ << 4);
		return Math.min(Math.min(values[0], values[1]), Math.min(values[2], values[3]));
	}

	static float between(float[] corners, int column) {
		float x = (column & 15) / 16.0F, z = (column >> 4) / 16.0F;
		return Mth.lerp(z, Mth.lerp(x, corners[0], corners[1]), Mth.lerp(x, corners[2], corners[3]));
	}

	// 1 where it is cold around, and where the land behind the beach is high
	private static float[] shingle(GeneratorContext ctx, int minX, int minZ) {
		int n = 2 * ROCK_STEPS + 2;
		boolean[] cold = new boolean[n * n], high = new boolean[n * n];
		float height = ctx.levels.water(ROCK_HEIGHT);
		Cell cell = new Cell();
		for (int i = 0; i < n * n; i++) {
			cell.reset();
			ctx.generator.getHeightmap().applyColumn(cell, minX + (i % n - ROCK_STEPS) * ROCK_STEP, minZ + (i / n - ROCK_STEPS) * ROCK_STEP, true);
			cold[i] = cell.temperature < Temperature.LEVEL_1.max();
			high[i] = cell.height > height;
		}
		int places = 2 * ROCK_STEPS + 1;
		float[] values = new float[4];
		for (int corner = 0; corner < 4; corner++) {
			int colds = 0, highs = 0;
			for (int i = 0; i < places * places; i++) {
				int at = (corner >> 1) * n + (corner & 1) + i / places * n + i % places;
				colds += cold[at] ? 1 : 0;
				highs += high[at] ? 1 : 0;
			}
			values[corner] = Math.min(1.0F, Math.max(colds / (float) (places * places), highs / (float) ROCK_PLACES));
		}
		return values;
	}

	// 1 within 64 blocks of a volcano's land, 0 from 192 on; the same places are asked for every chunk
	private static float[] volcanoes(GeneratorContext ctx, int minX, int minZ) {
		int firstX = Math.floorDiv(minX, VOLCANO_STEP) - VOLCANO_STEPS, firstZ = Math.floorDiv(minZ, VOLCANO_STEP) - VOLCANO_STEPS;
		int n = 2 * VOLCANO_STEPS + 2;
		float far = VOLCANO_STEP * VOLCANO_STEPS;
		float[] values = new float[4];
		Cell cell = new Cell();
		for (int i = 0; i < n * n; i++) {
			int x = (firstX + i % n) * VOLCANO_STEP, z = (firstZ + i / n) * VOLCANO_STEP;
			cell.reset();
			ctx.generator.getHeightmap().applyGroundColumn(cell, x, z);
			if (!cell.terrain.isVolcano()) {
				continue;
			}
			for (int corner = 0; corner < 4; corner++) {
				float dx = minX + (corner & 1) * 16 - x, dz = minZ + (corner >> 1) * 16 - z;
				values[corner] = Math.max(values[corner], Math.min(1.0F, (far - Mth.sqrt(dx * dx + dz * dz)) / (far - VOLCANO_STEP)));
			}
		}
		return values;
	}

	public record Config(float shingle, float black) {
		public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.FLOAT.fieldOf("shingle").forGetter(Config::shingle),
			Codec.FLOAT.fieldOf("black").forGetter(Config::black)
		).apply(instance, Config::new));
	}
}
