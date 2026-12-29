package raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Filter.Visitor;

// as in ReTerraForged 0.0.6: the gradient is 1 at most
public record Steepness(int radius, float scaler, float waterLevel) implements Filter, Visitor {
	public static final float SCALER = 10.0F;

	@Override
	public void apply(Filterable cellMap, int seedX, int seedZ, int iterations) {
		this.iterate(cellMap, this);
	}

	@Override
	public void visit(Filterable cellMap, Cell cell, int cx, int cz) {
		float totalHeightDif = 0.0F;
		for (int dz = -1; dz <= 2; ++dz) {
			for (int dx = -1; dx <= 2; ++dx) {
				if (dx != 0 || dz != 0) {
					int x = cx + dx * this.radius;
					int z = cz + dz * this.radius;
					Cell neighbour = cellMap.getCellRaw(x, z);
					if (!neighbour.isAbsent()) {
						float height = Math.max(neighbour.height, this.waterLevel);
						totalHeightDif += Math.abs(cell.height - height) / this.radius;
					}
				}
			}
		}
		cell.gradient = Math.min(1.0F, totalHeightDif * this.scaler);
	}
	
	/**
	 * The gradient apply gives (radius 1, WorldFilters' scale) on an even slope through a place and its neighbours at x + 1
	 * and z + 1, for land without a tile.
	 */
	public static float ofSlope(float height, float east, float south, Levels levels) {
		float dx = Math.max(east, levels.water) - height;
		float dz = Math.max(south, levels.water) - height;
		float total = 0.0F;
		for (int z = -1; z <= 2; ++z) {
			for (int x = -1; x <= 2; ++x) {
				total += Math.abs(dx * x + dz * z);
			}
		}
		return Math.min(1.0F, total * SCALER);
	}

	public static Steepness make(int radius, float scaler, Levels levels) {
		return new Steepness(radius, scaler, levels.water);
	}
}
