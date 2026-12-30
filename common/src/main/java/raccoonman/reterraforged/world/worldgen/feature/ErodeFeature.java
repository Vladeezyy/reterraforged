package raccoonman.reterraforged.world.worldgen.feature;

import java.util.function.Function;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import org.jetbrains.annotations.Nullable;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.SurfaceSettings;
import raccoonman.reterraforged.tags.RTFBlockTags;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.densityfunction.CellSampler;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Steepness;
import raccoonman.reterraforged.world.worldgen.feature.ErodeFeature.Config;
import raccoonman.reterraforged.world.worldgen.feature.util.PlaceContext;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

public record ErodeFeature(Config config) implements Feature {
	// the conventional tag of the biomes whose surface is sand (deserts, badlands, beaches; on NeoForge and Fabric)
	private static final TagKey<Biome> SANDY = TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("c", "is_sandy"));
	public static final MapCodec<ErodeFeature> CODEC = Config.CODEC.fieldOf("config").xmap(ErodeFeature::new, ErodeFeature::config);


	@Override
	public MapCodec<ErodeFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		return this.place(new PlaceContext<>(this.config, level, chunkGenerator, random, origin));
	}

	private boolean place(PlaceContext<Config> placeContext) {
		WorldGenLevel level = placeContext.level();
		ChunkAccess chunk = level.getChunk(placeContext.origin());
		RandomState randomState = level.getLevel().getChunkSource().randomState();
		// chunks are eroded when their surface is built (MixinNoiseBasedChunkGenerator, ERODED marks them): eroding
		// here, at the start of the chunk's own features, overwrote what the features of neighbour chunks generated
		// earlier had already placed in it (issue #2: William Wythers' Overhauled Overworld's blackstone and tuff cut
		// off along chunk borders on cliffs). Only a chunk whose surface an older version built is eroded here.
		if(chunk.getInhabitedTime() >= ERODED || !((Object) randomState instanceof RTFRandomState rtfRandomState) || rtfRandomState.generatorContext() == null) {
			// not a ReTerraForged generator (nether, end, other dimensions get the feature through biome modifiers
			// without a filter): nothing to do; throwing here left the chunk unfinished and froze the server
			return false;
		}
		BlockPos.MutableBlockPos above = new MutableBlockPos();
		erodeChunk(placeContext.config(), rtfRandomState.generatorContext(), placeContext.chunkGenerator(), chunk, level::getBiome, (x, surfaceY, z) -> {
			//remove any foliage that may have generated above
			above.set(x, surfaceY, z);
			while(!level.getBlockState(above.setY(above.getY() + 1)).canSurvive(level, above)) {
				level.setBlock(above, Blocks.AIR.defaultBlockState(), 3);
			}
		});
		return true;
	}

	public interface ErodedColumn {
		void accept(int x, int surfaceY, int z);
	}

	/**
	 * The blocks of one column as the erosion reads and changes them. replaceSolid leaves air alone (ColumnDecorator); the
	 * column of a chunk being built (TerrainErosion) also leaves the carvers' air and fluids alone.
	 */
	public interface Column {
		BlockState get(int y);

		void replaceSolid(int y, BlockState state);
	}

	/**
	 * Marks a chunk eroded as its surface was built: its inhabited time (saved with chunks that are not finished yet
	 * too, and carried over to the finished chunk) is at least 1 tick. Regional difficulty counts up to 3600000 ticks.
	 */
	public static final long ERODED = 1L;

	/**
	 * The chunk has its features: place() does not need the mark any more. Left behind, every generated chunk had an inhabited
	 * time, and tools that trim worlds by "InhabitedTime = 0" (MCA Selector) took all of them for visited.
	 */
	public static void clearMark(ChunkAccess chunk) {
		if(chunk.getInhabitedTime() == ERODED) {
			chunk.setInhabitedTime(0L);
		}
	}

	/**
	 * Erodes a finished chunk whose surface an older version built without the erosion (place()): the surface from the
	 * world surface heightmap. 26.4: a chunk being generated is eroded column by column as its terrain is built
	 * (TerrainErosion, MixinChunkTerrainBuilder).
	 */
	public static void erodeChunk(Config config, GeneratorContext generatorContext, ChunkGenerator generator, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomes, @Nullable ErodedColumn eroded) {
		ChunkPos chunkPos = chunk.getPos();
		int chunkX = chunkPos.x();
		int chunkZ = chunkPos.z();
		Tile.Chunk tileChunk = generatorContext.cache.provideAtChunk(chunkX, chunkZ).getChunkReader(chunkX, chunkZ);
		raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap heightmap = generatorContext.generator.getHeightmap();
		Levels levels = heightmap.levels();
		Noise rand = rand(generatorContext);
		BlockPos.MutableBlockPos pos = new MutableBlockPos();
		BlockPos.MutableBlockPos columnPos = new MutableBlockPos();
		Column column = new Column() {

			@Override
			public BlockState get(int y) {
				return chunk.getBlockState(columnPos.setY(y));
			}

			@Override
			public void replaceSolid(int y, BlockState state) {
				ColumnDecorator.replaceSolid(chunk, columnPos.setY(y), state);
			}
		};
		int seaLevel = generator.getSeaLevel();
		for(int x = 0; x < 16; x++) {
			for(int z = 0; z < 16; z++) {
				int worldX = chunkPos.getBlockX(x);
				int worldZ = chunkPos.getBlockZ(z);
				
				Cell cell = tileChunk.getCell(x, z);
				int surfaceY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
				Holder<Biome> biome = biomes.apply(pos.set(worldX, surfaceY, worldZ));
				columnPos.set(worldX, surfaceY, worldZ);
				if(erodeColumn(config, rand, levels, seaLevel, cell, worldX, worldZ, surfaceY, biome, column) && eroded != null) {
					eroded.accept(worldX, surfaceY, worldZ);
				}
			}
		}
	}

	// the noise of the erosion's variation, from the climate's seed
	static Noise rand(GeneratorContext generatorContext) {
		return Noises.white(generatorContext.generator.getHeightmap().climate().randomSeed(), 1);
	}

	/**
	 * Erodes one column whose top block is at surfaceY: land between the sea and the cell's height, not the badlands.
	 * Returns whether it is such a column.
	 */
	static boolean erodeColumn(Config config, Noise rand, Levels levels, int seaLevel, Cell cell, int x, int z, int surfaceY, Holder<Biome> biome, Column column) {
		int scaledY = levels.scale(cell.height);
		if(surfaceY <= scaledY && surfaceY >= seaLevel - 1 && !biome.is(Biomes.WOODED_BADLANDS) && !biome.is(Biomes.BADLANDS)) {
			erodeColumn(config, rand, cell, x, z, surfaceY, biome, column);
			return true;
		}
		return false;
	}
	
	private static void erodeColumn(Config config, Noise rand, Cell cell, int x, int z, int surfaceY, Holder<Biome> biome, Column column) {
        if (cell.terrain.isRiver() || cell.terrain.isWetland()) {
            return;
        }

        boolean volcanic = isActiveVolcano(config, cell);
        if (cell.terrain == TerrainType.VOLCANO_PIPE) {
            if (volcanic) {
                volcanicCrater(column, x, z, surfaceY);
            }
            return;
        }
        if (volcanic && cell.terrain == TerrainType.VOLCANO_CRATER) {
            crater(column, cell, x, z, surfaceY);
            return;
        }
		
        BlockState top = column.get(surfaceY);
        if (volcanic && (cell.terrain == TerrainType.VOLCANO_CONE || cell.terrain == TerrainType.VOLCANO_SLOPE) && top.is(RTFBlockTags.ROCK)) {
            // the bare rock of the mountain biomes on the high part of the cone, and at its edge on the slope below
            erodeRock(config, true, column, surfaceY);
            return;
        }
        if(top.is(RTFBlockTags.ERODIBLE)) {
            // the noise settings' default block before 26.4, stone in the preset (26.4: no default block)
            BlockState material = getMaterial(config, rand, cell, x, z, top, Blocks.STONE.defaultBlockState());
            if (material != top) {
                if (material.is(RTFBlockTags.ROCK)) {
                	erodeRock(config, volcanic, column, surfaceY);
                    return;
                } else {
                    fillDownSolid(column, surfaceY, surfaceY - 4, material);
                }
            }
            placeScree(config, rand, column, cell, x, z, surfaceY);
        } else if(top.is(BlockTags.SAND) && steepness(config, rand, cell, x, z) > config.rockSteepness() && (!biome.is(SANDY) || biome.is(BiomeTags.IS_BEACH))) {
            // sand on a slope steep enough for rock (#38): rock as the grass and dirt around it. Where vanilla's surface rules
            // leave a cliff's top block stone, the strata's sediment layer (sand, gravel) comes to the surface, and a beach
            // biome reaches a few blocks up a cliff; the gravel and dirt eroded and the sand stayed on the rock. Only at the
            // rock's steepness (not the dirt's, not by height); the deserts and badlands keep their sand on any slope, as in 0.0.6
            erodeRock(config, volcanic, column, surfaceY);
        }
	}

    private static void fillDownSolid(Column column, int from, int to, BlockState state) {
        for (int y = from; y > to; y--) {
            column.replaceSolid(y, state);
        }
    }

    /**
     * The top block of a column known only by its cell (far land, no chunk and no tile): what erodeColumn makes of top.
     * The slope comes from two more cells, on ground that is not flat; the tile's sediment is not known, taken as none.
     */
    public static BlockState farGround(Config config, GeneratorContext context, Cell column, Holder<Biome> biome, int x, int z, BlockState top, boolean flat) {
        if (column.terrain.isRiver() || column.terrain.isWetland() || biome.is(Biomes.WOODED_BADLANDS) || biome.is(Biomes.BADLANDS)) {
            return top;
        }
        boolean volcanic = isActiveVolcano(config, column);
        if (volcanic && (column.terrain == TerrainType.VOLCANO_PIPE || column.terrain == TerrainType.VOLCANO_CRATER)) {
            return Blocks.BLACKSTONE.defaultBlockState();
        }
        BlockState rock = volcanic ? Blocks.BASALT.defaultBlockState() : Blocks.STONE.defaultBlockState();
        if (volcanic && top.is(RTFBlockTags.ROCK)) {
            return rock;
        }
        boolean sand = top.is(BlockTags.SAND) && (!biome.is(SANDY) || biome.is(BiomeTags.IS_BEACH));
        if (!sand && !top.is(RTFBlockTags.ERODIBLE)) {
            return top;
        }
        // a copy: the thread's cell is another place's after the next one
        Cell cell = new Cell();
        cell.copyFrom(column);
        cell.gradient = flat ? 0.0F : Steepness.ofSlope(cell.height, CellSampler.cell(context.lookup, x + 1, z).height, CellSampler.cell(context.lookup, x, z + 1).height, context.levels);
        Noise rand = rand(context);
        if (sand) {
            return steepness(config, rand, cell, x, z) > config.rockSteepness() ? rock : top;
        }
        BlockState material = getMaterial(config, rand, cell, x, z, top, Blocks.STONE.defaultBlockState());
        return material != top && material.is(RTFBlockTags.ROCK) ? rock : material;
    }

    private static float steepness(Config config, Noise rand, Cell cell, int x, int z) {
        return cell.gradient + rand.compute(x, z, 1) * config.slopeModifier();
    }

    // Volcano Biome Usage: this share of the volcanoes (by their terrain region) has a volcanic surface, basalt on
    // the rock of its cone and magma and blackstone in its crater. 0 (presets saved before 0.0.20, when the setting did
    // nothing): none
    private static boolean isActiveVolcano(Config config, Cell cell) {
        if (config.volcanoSurface() <= 0.0F || !cell.terrain.isVolcano()) {
            return false;
        }
        long hash = (long) Math.floor(cell.terrainRegionCenterX) * 73856093L ^ (long) Math.floor(cell.terrainRegionCenterZ) * 19349663L;
        hash = (hash ^ (hash >>> 29)) * 0x9E3779B97F4A7C15L;
        return Math.floorMod(hash >>> 11, 10000L) / 10000.0F < config.volcanoSurface();
    }

    // the whole bowl (generation version 6): blackstone and basalt, and magma in patches, most of it on the floor
    private static void crater(Column column, Cell cell, int x, int z, int y) {
        float patch = ColumnDecorator.sampleNoise(x * 9.0F, z * 9.0F, 1.0F, 0.0F);
        BlockState rock = ColumnDecorator.sampleNoise(z * 7.0F, x * 7.0F, 1.0F, 0.0F) > 0.55F ? Blocks.BASALT.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
        column.replaceSolid(y, patch > 0.5F + 0.25F * Math.min(1.0F, cell.gradient) ? Blocks.MAGMA_BLOCK.defaultBlockState() : rock);
        for (int dy = 1; dy < 4; dy++) {
            column.replaceSolid(y - dy, rock);
        }
    }

    private static void volcanicCrater(Column column, int x, int z, int y) {
        // magma in patches on blackstone
        BlockState top = ((x * 31 + z * 17) & 3) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
        column.replaceSolid(y, top);
        for (int dy = 1; dy < 4; dy++) {
            column.replaceSolid(y - dy, Blocks.BLACKSTONE.defaultBlockState());
        }
    }

    private static void erodeRock(Config config, boolean volcanic, Column column, int y) {
        int depth = 32;
        BlockState material = Blocks.GRAVEL.defaultBlockState();
        // find the uppermost layer of rock & record it's depth
        for (int dy = 3; dy < 32; dy++) {
            BlockState state = column.get(y - dy);
            if (state.is(RTFBlockTags.ROCK)) {
                material = volcanic ? Blocks.BASALT.defaultBlockState() : config.plainStone() ? Blocks.STONE.defaultBlockState() : state;
                depth = dy + 1;
                break;
            }
        }

        // fill downwards to the first rock layer
        for (int dy = 0; dy < depth; dy++) {
            column.replaceSolid(y - dy, material);
        }
    }
	
	private static void placeScree(Config config, Noise rand, Column column, Cell cell, int x, int z, int surfaceY) {
    	float steepness = cell.gradient + rand.compute(x, z, 1) * config.slopeModifier();
        if (steepness < config.screeSteepness()) {
            return;
        }

        float sediment = cell.sediment * config.sedimentNoise();
        float noise = rand.compute(x, z, 2) * config.sedimentNoise();
        if (sediment + noise > config.screeValue()) {
            fillDownSolid(column, surfaceY, surfaceY - 2, Blocks.GRAVEL.defaultBlockState());
        }
	}
	
    private static BlockState getMaterial(Config config, Noise rand, Cell cell, int x, int z, BlockState top, BlockState middle) {
        float height = cell.height + rand.compute(x, z, 0) * config.heightModifier();
        float steepness = cell.gradient + rand.compute(x, z, 1) * config.slopeModifier();

        // above the rock line: rock where it is steep enough for it (rockLineSteepness, #52; 0: everywhere, as in 0.0.6)
        if (steepness > config.rockSteepness() || (config.rockLineSteepness() <= 0.0F || steepness > config.rockLineSteepness()) && height > ColumnDecorator.sampleNoise(x, z, config.rockVar(), config.rockMin())) {
            return rock(middle);
        }

        if (steepness > config.dirtSteepness() && height > ColumnDecorator.sampleNoise(x, z, config.dirtVar(), config.dirtMin())) {
            return ground(top);
        }

        return top;
    }
    
    private static BlockState rock(BlockState state) {
        if (state.is(RTFBlockTags.ROCK)) {
            return state;
        }
        return Blocks.STONE.defaultBlockState();
    }

    private static BlockState ground(BlockState state) {
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.MYCELIUM)) {
        	return Blocks.COARSE_DIRT.defaultBlockState();
        }
        if (state.is(BlockTags.BASE_STONE_OVERWORLD)) {
            return Blocks.GRAVEL.defaultBlockState();
        }
        if (state.is(BlockTags.SUBSTRATE_OVERWORLD)) {
            return state;
        }
        if (state.is(Blocks.SAND)) {
        	return Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        }
        if (state.is(Blocks.RED_SAND)) {
        	return Blocks.SMOOTH_RED_SANDSTONE.defaultBlockState();
        }
        return Blocks.COARSE_DIRT.defaultBlockState();
    }

    // plainStone (Plain Stone Erosion): eroded rock slopes of plain stone; off, of the rock layer found below them (the
    // strata), as before 0.0.20 when the setting did nothing
    // volcanoSurface (Volcano Biome Usage): the share of volcanoes with a volcanic surface (isActiveVolcano)
    // rockLineSteepness (Rock Line Steepness, #52): above the rock line only ground at least this steep is rock; 0: all of it
    public record Config(int rockVar, int rockMin, int dirtVar, int dirtMin, float rockSteepness, float dirtSteepness, float screeSteepness, float heightModifier, float slopeModifier, float sedimentModifier, float sedimentNoise, float screeValue, boolean plainStone, float volcanoSurface, float rockLineSteepness) {
		// the preset's erosion settings (PresetConfiguredFeatures registers the feature with them)
		public static Config of(Preset preset) {
			SurfaceSettings.Erosion erosion = preset.surface().erosion();
			return new Config(erosion.rockVariance, erosion.rockMin, erosion.dirtVariance, erosion.dirtMin, erosion.rockSteepness, erosion.dirtSteepness, erosion.screeSteepness, 6F / 255F, 3F / 255F, 256, 3F / 255F, 0.55F, preset.miscellaneous().plainStoneErosion, preset.miscellaneous().volcanoBiomeUsage, erosion.rockLineSteepness);
		}

		public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.fieldOf("rock_var").forGetter(Config::rockVar),
			Codec.INT.fieldOf("rock_min").forGetter(Config::rockMin),
			Codec.INT.fieldOf("dirt_var").forGetter(Config::dirtVar),
			Codec.INT.fieldOf("dirt_min").forGetter(Config::dirtMin),
			Codec.FLOAT.fieldOf("rock_steepness").forGetter(Config::rockSteepness),
			Codec.FLOAT.fieldOf("dirt_steepness").forGetter(Config::dirtSteepness),
			Codec.FLOAT.fieldOf("scree_steepness").forGetter(Config::screeSteepness),
			Codec.FLOAT.fieldOf("height_modifier").forGetter(Config::heightModifier),
			Codec.FLOAT.fieldOf("slope_modifier").forGetter(Config::slopeModifier),
			Codec.FLOAT.fieldOf("sediment_modifier").forGetter(Config::sedimentModifier),
			Codec.FLOAT.fieldOf("sediment_noise").forGetter(Config::sedimentNoise),
			Codec.FLOAT.fieldOf("screeValue").forGetter(Config::screeValue),
			Codec.BOOL.optionalFieldOf("plain_stone", false).forGetter(Config::plainStone),
			Codec.FLOAT.optionalFieldOf("volcano_surface", 0.0F).forGetter(Config::volcanoSurface),
			Codec.FLOAT.optionalFieldOf("rock_line_steepness", 0.0F).forGetter(Config::rockLineSteepness)
		).apply(instance, Config::new));
	}
}
