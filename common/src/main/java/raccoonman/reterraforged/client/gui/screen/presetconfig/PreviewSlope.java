package raccoonman.reterraforged.client.gui.screen.presetconfig;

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

	private final Tile east, south;
	private final Levels levels;
	private final SurfaceSettings.Erosion erosion;

	PreviewSlope(Tile east, Tile south, Levels levels, SurfaceSettings.Erosion erosion) {
		this.east = east;
		this.south = south;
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
		return (Math.max(to.height, this.levels.water) - Math.max(from.height, this.levels.water)) * this.levels.worldHeight / STEP;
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

	private boolean isRock(Cell cell, float gradient, float worldX, float worldZ) {
		if(cell.terrain.isRiver() || cell.terrain.isWetland()) {
			return false;
		}
		return gradient > this.erosion.rockSteepness || (this.erosion.rockLineSteepness <= 0.0F || gradient > this.erosion.rockLineSteepness) && cell.height > ColumnDecorator.sampleNoise(worldX, worldZ, this.erosion.rockVariance, this.erosion.rockMin);
	}
}
