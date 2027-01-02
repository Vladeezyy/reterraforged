package raccoonman.reterraforged.world.worldgen.sky;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.densityfunction.CellSampler;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * The land of a world without a sea or anything below (WorldSettings.Properties.floatingIslands): in pieces that float in the
 * air, apart where the sea, a river or one of the gaps through the land would be, thin at their edges and deep in their middle.
 * Where there is nothing a cell has the height VOID.
 */
public final class FloatingLand {
	/** The height of a cell with no land: below every other */
	public static final float VOID = -1.0F;
	// the deepest rock under the ground, in blocks
	private static final float DEEPEST = 118.0F;
	private static final int THINNEST = 5;
	// blocks between the middles of two pieces; how much higher than the land would be a piece may float
	private static final float PIECE = 760.0F, RAISE = 52.0F;

	private final Levels levels;
	private final int seed, lowest;
	private final float shore, inland;
	private final Noise warpX, warpZ, wide;

	private FloatingLand(Levels levels, int seed, WorldSettings world) {
		this.levels = levels;
		this.seed = seed;
		// clear of the bedrock
		this.lowest = -world.properties.worldDepth + 10;
		this.shore = NoiseUtil.lerp(world.controlPoints.beach, world.controlPoints.coast, 0.5F);
		this.inland = Math.max(this.shore + 0.08F, world.controlPoints.inland + 0.12F);
		this.warpX = Noises.perlin(seed + 1, 340, 3);
		this.warpZ = Noises.perlin(seed + 2, 340, 3);
		this.wide = Noises.perlin(seed + 5, 520, 2);
	}

	/** Null: an ordinary world */
	@Nullable
	public static FloatingLand make(Levels levels, int seed, WorldSettings world) {
		return world.properties.floatingIslands ? new FloatingLand(levels, seed + 71_347, world) : null;
	}

	public static boolean isVoid(Cell cell) {
		// past 2^24 blocks a column may be half of it (FarColumns); all land is above the sea
		return cell.height < 0.0F;
	}

	// the pieces: the nearest of points about PIECE apart. Blocks to the middle of the gap beside it, above it the piece's number (id)
	private float toGap(float x, float z, int[] id) {
		float px = (x + (this.warpX.compute(x, z, 0) - 0.5F) * 460.0F) / PIECE, pz = (z + (this.warpZ.compute(x, z, 0) - 0.5F) * 460.0F) / PIECE;
		int cellX = NoiseUtil.floor(px), cellZ = NoiseUtil.floor(pz);
		float first = Float.MAX_VALUE, second = Float.MAX_VALUE;
		for (int i = 0; i < 9; i++) {
			int nx = cellX + i % 3 - 1, nz = cellZ + i / 3 - 1, hash = SeaStack.hash(this.seed + 6, nx, nz);
			float dx = nx + 0.1F + 0.8F * (hash >>> 8 & 255) / 255.0F - px, dz = nz + 0.1F + 0.8F * (hash >>> 16 & 255) / 255.0F - pz, distance = NoiseUtil.sqrt(dx * dx + dz * dz);
			if (distance < first) {
				second = first;
				first = distance;
				id[0] = hash;
			} else if (distance < second) {
				second = distance;
			}
		}
		return (second - first) * 0.5F * PIECE;
	}

	// 1 far from every edge, 0 and less where there is nothing
	private float inside(Cell cell, float x, float z, int[] id) {
		if (cell.height <= this.levels.water) {
			return 0.0F;
		}
		float coast = (cell.continentEdge - this.shore) / (this.inland - this.shore), river = (cell.riverMask - 0.1F) / 0.6F;
		float in = Math.min(coast, river);
		if (in <= 0.0F) {
			return in;
		}
		// the gaps: narrow here, wide there
		float wide = NoiseUtil.clamp((this.wide.compute(x, z, 0) - 0.3F) / 0.4F, 0.0F, 1.0F), gap = 10.0F + 95.0F * wide * wide;
		return Math.min(1.0F, Math.min(in, (this.toGap(x, z, id) - gap) / 130.0F));
	}

	/** After everything else that changes a height */
	public void apply(Cell cell, float x, float z) {
		if (isVoid(cell)) {
			return;
		}
		int[] id = new int[1];
		if (this.inside(cell, x, z, id) > 0.0F) {
			// each at a level of its own; less for high ground, so the peaks stay under the top of the world
			float free = NoiseUtil.clamp((1.0F - cell.height) / (1.0F - this.levels.water), 0.0F, 1.0F);
			cell.height += SeaStack.unit(SeaStack.hash(this.seed + 7, id[0], 0)) * RAISE / this.levels.worldHeight * free;
		} else {
			cell.height = VOID;
			cell.terrain = TerrainType.NONE;
			cell.gradient = 0.0F;
		}
	}

	/** x, z: the place of the tile's first cell; zoom: blocks between two cells */
	public void apply(Tile tile, float x, float z, float zoom) {
		int size = tile.getBlockSize().total();
		for (int j = 0; j < size; j++) {
			for (int i = 0; i < size; i++) {
				this.apply(tile.getCellRaw(i, j), x + i * zoom, z + j * zoom);
			}
		}
	}

	/** The lowest block of the land in a column, above every block of the world: there is none */
	public int bottom(Cell cell, int x, int z) {
		if (isVoid(cell)) {
			return Integer.MAX_VALUE;
		}
		float in = Math.max(0.0F, this.inside(cell, x, z, new int[1]));
		float wide = SeaStack.value(this.seed + 3, x / 37.0F, 0.0F, z / 37.0F), fine = SeaStack.value(this.seed + 4, x / 6.0F, 0.0F, z / 6.0F);
		float deep = THINNEST + DEEPEST * (float) Math.pow(in, 0.8D) * (0.45F + 0.4F * wide + 0.15F * fine) + 3.0F * fine;
		return Math.max(this.lowest + Math.round(4.0F * wide), this.levels.scale(cell.height) - Math.round(deep));
	}

	/** Whether a structure at the place has ground to stand on or rock around it; one that brings its own rock needs none */
	public boolean holds(GeneratorContext ctx, BlockPos pos, GenerationStep.Decoration step, TerrainAdjustment adjustment) {
		if (adjustment == TerrainAdjustment.BURY || adjustment == TerrainAdjustment.BEARD_BOX || adjustment == TerrainAdjustment.ENCAPSULATE) {
			return true;
		}
		// a village is wide
		int reach = adjustment == TerrainAdjustment.BEARD_THIN ? 48 : 12;
		for (int ring = reach; ring > 0; ring -= 24) {
			for (int i = 0; i < 8; i++) {
				float way = i * NoiseUtil.PI2 / 8.0F;
				if (isVoid(CellSampler.cell(ctx.lookup, pos.getX() + Math.round(NoiseUtil.cos(way) * ring), pos.getZ() + Math.round(NoiseUtil.sin(way) * ring)))) {
					return false;
				}
			}
		}
		Cell cell = CellSampler.cell(ctx.lookup, pos.getX(), pos.getZ());
		return !isVoid(cell) && (step == GenerationStep.Decoration.SURFACE_STRUCTURES || pos.getY() - 4 >= this.bottom(cell, pos.getX(), pos.getZ()));
	}
}
