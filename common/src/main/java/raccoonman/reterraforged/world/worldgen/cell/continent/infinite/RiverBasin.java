package raccoonman.reterraforged.world.worldgen.cell.continent.infinite;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.continent.SimpleContinent;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.Rivermap;
import raccoonman.reterraforged.world.worldgen.util.PosUtil;

/**
 * The basins the land without a sea is divided into (#70): a point in each square of a grid, moved by chance, and the
 * land nearest to it. The rivers of a basin flow to a lake at its point.
 */
final class RiverBasin implements SimpleContinent {
	// how far a point is moved from the middle of its square at most, in squares: two points stay 0.4 squares apart, and
	// the nearest point of a place is in one of the nine squares around it
	private static final float JITTER = 0.3F;

	private final Grid grid;
	private final int centerX, centerZ;
	private final int[] neighbours;
	private final float margin;

	/** margin: what lies this close to the next basin is not inside for the rivers, in blocks */
	RiverBasin(Grid grid, int centerX, int centerZ, float margin) {
		this.grid = grid;
		this.centerX = centerX;
		this.centerZ = centerZ;
		this.margin = margin;
		int gx = Math.floorDiv(centerX, grid.size()), gz = Math.floorDiv(centerZ, grid.size());
		this.neighbours = new int[48];
		int n = 0;
		for(int dz = -2; dz <= 2; dz++) {
			for(int dx = -2; dx <= 2; dx++) {
				if(dx != 0 || dz != 0) {
					this.neighbours[n++] = grid.x(gx + dx, gz + dz);
					this.neighbours[n++] = grid.z(gx + dx, gz + dz);
				}
			}
		}
	}

	// blocks from the point to the nearest border of this basin, negative outside of it
	float distanceToBorder(float x, float z) {
		float nearest = Float.MAX_VALUE;
		for(int i = 0; i < this.neighbours.length; i += 2) {
			float dx = this.neighbours[i] - this.centerX, dz = this.neighbours[i + 1] - this.centerZ;
			float length = (float) Math.sqrt(dx * dx + dz * dz);
			float along = ((x - this.centerX) * dx + (z - this.centerZ) * dz) / length;
			nearest = Math.min(nearest, length / 2.0F - along);
		}
		return nearest;
	}

	// from the point in the middle to where the rivers' land ends in a direction
	@Override
	public float getDistanceToEdge(int cx, int cz, float dirX, float dirZ) {
		float nearest = Float.MAX_VALUE;
		for(int i = 0; i < this.neighbours.length; i += 2) {
			float dx = this.neighbours[i] - this.centerX, dz = this.neighbours[i + 1] - this.centerZ;
			float length = (float) Math.sqrt(dx * dx + dz * dz);
			float facing = (dx * dirX + dz * dirZ) / length;
			if(facing > 1.0E-3F) {
				nearest = Math.min(nearest, (length / 2.0F - this.margin) / facing);
			}
		}
		return Math.max(0.0F, nearest);
	}

	@Override
	public float getEdgeValue(float x, float z) {
		return this.distanceToBorder(x, z) >= this.margin ? 1.0F : 0.0F;
	}

	@Override
	public long getNearestCenter(float x, float z) {
		return PosUtil.pack(this.centerX, this.centerZ);
	}

	@Override
	public Rivermap getRivermap(int x, int z) {
		throw new UnsupportedOperationException("a basin only lays out its rivers");
	}

	@Override
	public void apply(Cell cell, float x, float z) {
		throw new UnsupportedOperationException("a basin only lays out its rivers");
	}

	/** The points of the basins of a world */
	record Grid(int seed, int size) {

		int x(int gridX, int gridZ) {
			return this.at(gridX, hash(this.seed, gridX, gridZ));
		}

		int z(int gridX, int gridZ) {
			return this.at(gridZ, hash(this.seed + 7919, gridX, gridZ));
		}

		private int at(int grid, int hash) {
			float offset = ((hash >>> 8) / (float) (1 << 24) * 2.0F - 1.0F) * JITTER;
			return grid * this.size + Math.round((0.5F + offset) * this.size);
		}

		/** The basin a place is in, by its point */
		long nearest(float x, float z) {
			int gx = (int) Math.floor(x / this.size), gz = (int) Math.floor(z / this.size);
			int nearestX = 0, nearestZ = 0;
			float nearest = Float.MAX_VALUE;
			for(int dz = -1; dz <= 1; dz++) {
				for(int dx = -1; dx <= 1; dx++) {
					int px = this.x(gx + dx, gz + dz), pz = this.z(gx + dx, gz + dz);
					float ox = px - x, oz = pz - z;
					float distance = ox * ox + oz * oz;
					if(distance < nearest) {
						nearest = distance;
						nearestX = px;
						nearestZ = pz;
					}
				}
			}
			return PosUtil.pack(nearestX, nearestZ);
		}

		private static int hash(int seed, int x, int z) {
			int hash = seed * 1274126177 ^ x * 501125321 ^ z * 1136930381;
			hash = (hash ^ hash >>> 15) * 0x27D4EB2D;
			hash = (hash ^ hash >>> 13) * 0x165667B1;
			return hash ^ hash >>> 16;
		}
	}
}
