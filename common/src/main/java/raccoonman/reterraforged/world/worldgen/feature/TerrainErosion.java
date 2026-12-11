package raccoonman.reterraforged.world.worldgen.feature;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;

/**
 * The erosion decorator of a chunk being generated (the preset's Erosion Decorator), column by column as
 * ChunkTerrainBuilder fills it (MixinChunkTerrainBuilder); ErodeFeature.place only erodes chunks an older version built.
 * <p>
 * 26.4 fills a column's noise, surface and carvers in one pass. Before 26.4 the erosion ran after the surface and before
 * the carvers, so it runs after the column with what it saw then: where a carver cut, it reads the block the material
 * rule gave before the cut (Uncarved) and leaves the carvers' air, water and lava as they are. A cave or ravine that
 * opens to the surface is not filled in, and the rest of the column is eroded as before.
 * <p>
 * The writes go to the sections directly: ChunkTerrainBuilder holds their locks while it fills the chunk.
 */
public final class TerrainErosion {
	private final ErodeFeature.Config config;
	private final Noise rand;
	private final Levels levels;
	private final int seaLevel;
	private final Tile.Chunk tileChunk;
	private final SectionColumn column = new SectionColumn();

	private TerrainErosion(ErodeFeature.Config config, GeneratorContext generatorContext, int seaLevel, ChunkPos chunkPos) {
		this.config = config;
		this.rand = ErodeFeature.rand(generatorContext);
		this.levels = generatorContext.generator.getHeightmap().levels();
		this.seaLevel = seaLevel;
		this.tileChunk = generatorContext.cache.provideAtChunk(chunkPos.x(), chunkPos.z()).getChunkReader(chunkPos.x(), chunkPos.z());
	}

	/** The chunk's erosion, or null without one: not a ReTerraForged generator, or the preset's decorator is off */
	@Nullable
	public static TerrainErosion of(RandomState randomState, ChunkAccess chunk) {
		GeneratorContext generatorContext;
		Preset preset;
		if(!((Object) randomState instanceof RTFRandomState rtfRandomState) || (generatorContext = rtfRandomState.generatorContext()) == null || (preset = rtfRandomState.preset()) == null) {
			return null;
		}
		// the preset's erosion decorator (no registry access here: the same settings PresetConfiguredFeatures registers)
		if(!preset.miscellaneous().erosionDecorator) {
			return null;
		}
		return new TerrainErosion(ErodeFeature.Config.of(preset), generatorContext, randomState.materialSystem().getSeaLevel(), chunk.getPos());
	}

	/** What the material rule gave a carved block of the column before the carvers (null: what is there now) */
	public interface Uncarved {
		@Nullable
		BlockState get(int blockY);
	}

	/** Erodes the column ChunkTerrainBuilder.fillColumn has just filled; noise is its column (the noise and the extensions) */
	public void erode(ChunkAccess chunk, NoiseColumn noise, int blockX, int blockZ, @Nullable CarvingMask.Column carving, Uncarved uncarved) {
		if(noise.topIndexY() < 0) {
			return;
		}
		// the top of the column before the carvers: the world surface heightmap the erosion read before 26.4
		int surfaceY = noise.topBlockY();
		Cell cell = this.tileChunk.getCell(blockX, blockZ);
		// the height test of ErodeFeature.erodeColumn first: the biome only for the columns it lets through
		if(surfaceY > this.levels.scale(cell.height) || surfaceY < this.seaLevel - 1) {
			return;
		}
		Holder<Biome> biome = chunk.getBiome(blockX, surfaceY, blockZ);
		this.column.set(chunk, blockX, blockZ, carving, uncarved);
		ErodeFeature.erodeColumn(this.config, this.rand, this.levels, this.seaLevel, cell, blockX, blockZ, surfaceY, biome, this.column);
	}

	private static final class SectionColumn implements ErodeFeature.Column {
		private ChunkAccess chunk;
		private int localX, localZ;
		@Nullable
		private CarvingMask.Column carving;
		private Uncarved uncarved;

		void set(ChunkAccess chunk, int blockX, int blockZ, @Nullable CarvingMask.Column carving, Uncarved uncarved) {
			this.chunk = chunk;
			this.localX = SectionPos.sectionRelative(blockX);
			this.localZ = SectionPos.sectionRelative(blockZ);
			this.carving = carving;
			this.uncarved = uncarved;
		}

		private boolean carved(int y) {
			return this.carving != null && this.carving.isCarved(y);
		}

		@Override
		public BlockState get(int y) {
			if(this.chunk.isOutsideBuildHeight(y)) {
				return Blocks.VOID_AIR.defaultBlockState();
			}
			if(this.carved(y)) {
				BlockState state = this.uncarved.get(y);
				if(state != null) {
					return state;
				}
			}
			return this.section(y).getBlockState(this.localX, SectionPos.sectionRelative(y), this.localZ);
		}

		@Override
		public void replaceSolid(int y, BlockState state) {
			if(this.chunk.isOutsideBuildHeight(y)) {
				return;
			}
			LevelChunkSection section = this.section(y);
			BlockState current = section.getBlockState(this.localX, SectionPos.sectionRelative(y), this.localZ);
			// air as ColumnDecorator.replaceSolid; a carver's water and lava too (it ran after the erosion before 26.4)
			if(current.isAir() || (!current.getFluidState().isEmpty() && this.carved(y))) {
				return;
			}
			section.setBlockState(this.localX, SectionPos.sectionRelative(y), this.localZ, state, false);
		}

		private LevelChunkSection section(int y) {
			return this.chunk.getSection(this.chunk.getSectionIndex(y));
		}
	}
}
