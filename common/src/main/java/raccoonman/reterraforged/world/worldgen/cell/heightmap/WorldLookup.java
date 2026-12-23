package raccoonman.reterraforged.world.worldgen.cell.heightmap;

import java.util.concurrent.atomic.AtomicInteger;

import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.TileCache;

public class WorldLookup {
	// the structure starts of chunks being generated (ChunkGenerator.createStructures, MixinChunkGenerator): there the
	// lookups read the tiles, as the chunks' own terrain does; elsewhere (/locate, explorer maps, dolphins, the
	// strongholds' biome search) they compute the cell without the tile's erosion and beach detection. They used to take
	// the tile when it happened to be cached: structures and their heights depended on the order chunks were generated in
	private static final ThreadLocal<int[]> STRUCTURE_GENERATION = ThreadLocal.withInitial(() -> new int[1]);
	// 26.3: a base height or base column query (NoiseBasedChunkGenerator.iterateNoiseColumn, MixinNoiseBasedChunkGenerator):
	// the place's volumes are a single column like the aquifers' surface estimates in a chunk, so the query is marked;
	// so is a structure's biome check of a column (Structure.GenerationContext, MixinStructureGenerationContext, #56)
	private static final ThreadLocal<int[]> BASE_COLUMN = ThreadLocal.withInitial(() -> new int[1]);
	private static final AtomicInteger NEXT_ID = new AtomicInteger();
	// the neighbours of a shore (steepShore)
	private static final ThreadLocal<Cell> NEIGHBOUR = ThreadLocal.withInitial(Cell::new);
	// tells the lookups apart without keeping them (a thread's cached cell, CellSampler.Cache2d)
	public final int id = NEXT_ID.incrementAndGet();
	private final float waterLevel;
	private final float beachLevel;
	private final TileCache cache;
	private final Heightmap heightmap;
	private final Levels levels;
	
	public WorldLookup(GeneratorContext context) {
		this.cache = context.cache;
		this.heightmap = context.generator.getHeightmap();
		this.waterLevel = context.levels.water;
		this.beachLevel = context.levels.water(5);
		this.levels = context.levels;
	}
	
	public static void beginStructureGeneration() {
		STRUCTURE_GENERATION.get()[0]++;
	}

	public static void endStructureGeneration() {
		STRUCTURE_GENERATION.get()[0]--;
	}

	public static void beginBaseColumn() {
		BASE_COLUMN.get()[0]++;
	}

	public static void endBaseColumn() {
		BASE_COLUMN.get()[0]--;
	}

	// the cells of a base height or base column query come from the tiles only during structure generation
	public static boolean baseColumnReadsTiles() {
		return BASE_COLUMN.get()[0] == 0 || inStructureGeneration();
	}

	public static boolean inStructureGeneration() {
		return STRUCTURE_GENERATION.get()[0] > 0;
	}

	public Heightmap getHeightmap() {
		return this.heightmap;
	}

	public boolean applyCell(Cell cell, int x, int z, boolean applyClimate) {
		return this.applyCell(cell, x, z, false, applyClimate);
	}

	public boolean applyCell(Cell cell, int x, int z, boolean load, boolean applyClimate) {
		if (load && this.computeAccurate(cell, x, z)) {
			return true;
		}
		return this.compute(cell, x, z, applyClimate);
	}

	private boolean computeAccurate(Cell cell, int x, int z) {
		int rx = this.cache.chunkToTile(x >> 4);
		int rz = this.cache.chunkToTile(z >> 4);
		Tile tile = this.cache.provide(rx, rz);
		Cell c = tile.lookup(x, z);
		if (c != null) {
			cell.copyFrom(c);
		}
		if (cell.terrain != null && cell.terrain == TerrainType.ISLAND_BEACH && cell.height > this.waterLevel && cell.height <= this.beachLevel) {
			cell.terrain = TerrainType.BEACH;
		}
		return cell.terrain != null;
	}

	private boolean compute(Cell cell, int x, int z, boolean applyClimate) {
		this.heightmap.applyBlock(cell, x, z, applyClimate);
		if (cell.terrain == TerrainType.COAST && cell.height > this.waterLevel && cell.height <= this.beachLevel) {
			cell.terrain = TerrainType.BEACH;
		}
		if (cell.terrain == TerrainType.ISLAND_BEACH && cell.height > this.waterLevel && cell.height <= this.beachLevel) {
			cell.terrain = TerrainType.BEACH;
		}
		this.steepShore(cell, x, z);
		return false;
	}

	// a stony shore where the ground rises steeply (Shores), as the tile's filter (SteepShores) decides it, from the
	// neighbours' heights before the tile's erosion; only a shore computes its neighbours
	private void steepShore(Cell cell, int x, int z) {
		if (!Shores.isShore(cell, this.levels)) {
			return;
		}
		float limit = Shores.limit(cell, this.levels);
		Cell neighbour = NEIGHBOUR.get();
		if (this.height(neighbour, x + Shores.NEAR, z) >= limit || this.height(neighbour, x - Shores.NEAR, z) >= limit
			|| this.height(neighbour, x, z + Shores.NEAR) >= limit || this.height(neighbour, x, z - Shores.NEAR) >= limit) {
			Shores.makeStony(cell);
		}
	}

	private float height(Cell cell, int x, int z) {
		this.heightmap.applyGroundColumn(cell.reset(), x, z);
		return cell.height;
	}
}
