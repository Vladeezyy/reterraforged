package raccoonman.reterraforged.client.gui.screen.presetconfig;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.SurfaceSettings;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.feature.ColumnDecorator;

/**
 * The Slope mode of the preview: how steep the ground is where each of its points is. The points lie up to 150 blocks
 * apart, and the height between two of them says little about the ground at one, so the heights a few blocks beside each
 * point are generated too (two more tiles). Rock where the erosion would make it (ErodeFeature.getMaterial, without its
 * small noises).
 */
final class PreviewSlope {
	/** How far beside the points the other two tiles lie, in blocks */
	static final int STEP = 4;
	private static final float[] AT = { 0.0F, 10.0F, 25.0F, 40.0F, 60.0F };
	private static final int[] COLORS = { 0x4E8C46, 0x9AB454, 0xE2C04A, 0xD27832, 0xA02828 };
	private static final int ROCK = 0x8C8C90;

	/** Null: the map's own points lie close enough together (isRock only) */
	@Nullable
	private final Tile east, south;
	// the points of the map from one of these tiles' points to the next
	private final int spread;
	// how far the neighbour is that a point is compared with: in points of the map, and in blocks
	private final int reach;
	private final float distance;
	private final Levels levels;
	private final SurfaceSettings.Erosion erosion;

	PreviewSlope(Tile east, Tile south, int spread, Levels levels, SurfaceSettings.Erosion erosion) {
		this.east = east;
		this.south = south;
		this.spread = spread;
		this.reach = 0;
		this.distance = STEP;
		this.levels = levels;
		this.erosion = erosion;
	}

	/** Of a map whose points lie at most STEP blocks apart, from its own heights */
	PreviewSlope(float zoom, Levels levels, SurfaceSettings.Erosion erosion) {
		this.east = null;
		this.south = null;
		this.spread = 1;
		this.reach = Math.max(1, Math.round(STEP / zoom));
		this.distance = this.reach * zoom;
		this.levels = levels;
		this.erosion = erosion;
	}

	/** The slope at point x, z of the tile in degrees */
	float degrees(Cell cell, int x, int z) {
		float dx = this.rise(cell, this.east.lookup(x, z)), dz = this.rise(cell, this.south.lookup(x, z));
		return (float) Math.toDegrees(Math.atan(Math.sqrt(dx * dx + dz * dz)));
	}

	int color(Cell cell, int x, int z, float worldX, float worldZ) {
		float dx = this.rise(cell, this.east.lookup(x, z)), dz = this.rise(cell, this.south.lookup(x, z));
		float degrees = this.degrees(cell, x, z);
		int r, g, b;
		if(this.isRock(cell, gradient(dx, dz, this.levels.worldHeight), worldX, worldZ)) {
			// darker the steeper
			float light = 1.0F - Math.min(0.45F, degrees / 150.0F);
			r = (int) ((ROCK >> 16 & 0xFF) * light);
			g = (int) ((ROCK >> 8 & 0xFF) * light);
			b = (int) ((ROCK & 0xFF) * light);
		} else {
			r = Math.round(PresetMapDrawer.ramp(AT, COLORS, degrees, 0));
			g = Math.round(PresetMapDrawer.ramp(AT, COLORS, degrees, 1));
			b = Math.round(PresetMapDrawer.ramp(AT, COLORS, degrees, 2));
		}
		return 0xFF000000 | b << 16 | g << 8 | r;
	}

	// blocks up per block to the side; the sea is flat
	private float rise(Cell from, Cell to) {
		return (Math.max(to.height, this.levels.water) - Math.max(from.height, this.levels.water)) * this.levels.worldHeight / this.distance;
	}

	// what the Steepness filter gives a cell of an even slope: the height differences to the cells from -1 to 2 around it
	static float gradient(float dx, float dz, float worldHeight) {
		float sum = 0.0F;
		for(int z = -1; z <= 2; z++) {
			for(int x = -1; x <= 2; x++) {
				sum += Math.abs(dx * x + dz * z);
			}
		}
		return Math.min(1.0F, sum / worldHeight * 10.0F);
	}

	/** Bare rock at point x, z of the map's tile */
	boolean isRock(Tile map, int x, int z, float worldX, float worldZ) {
		int px = x - x % this.spread, pz = z - z % this.spread;
		Cell cell = map.lookup(px, pz);
		float dx, dz;
		if(this.east != null) {
			dx = this.rise(cell, this.east.lookup(px / this.spread, pz / this.spread));
			dz = this.rise(cell, this.south.lookup(px / this.spread, pz / this.spread));
		} else {
			int width = map.getBlockSize().size();
			dx = x + this.reach < width ? this.rise(cell, map.lookup(x + this.reach, z)) : this.rise(map.lookup(x - this.reach, z), cell);
			dz = z + this.reach < width ? this.rise(cell, map.lookup(x, z + this.reach)) : this.rise(map.lookup(x, z - this.reach), cell);
		}
		return this.isRock(cell, gradient(dx, dz, this.levels.worldHeight), worldX, worldZ);
	}

	private boolean isRock(Cell cell, float gradient, float worldX, float worldZ) {
		if(cell.terrain.isRiver() || cell.terrain.isWetland()) {
			return false;
		}
		return gradient > this.erosion.rockSteepness || (this.erosion.rockLineSteepness <= 0.0F || gradient > this.erosion.rockLineSteepness) && cell.height > ColumnDecorator.sampleNoise(worldX, worldZ, this.erosion.rockVariance, this.erosion.rockMin);
	}
}
