package raccoonman.reterraforged.world.worldgen.cell.continent.infinite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import raccoonman.reterraforged.world.worldgen.util.PosUtil;

class RiverBasinTest {
	private final RiverBasin.Grid grid = new RiverBasin.Grid(1234, 4800);

	// the basin a place is given is the nearest of all points around, and its own border says the same
	@Test
	void aPlaceIsInTheBasinOfTheNearestPoint() {
		Random random = new Random(1L);
		for (int i = 0; i < 5000; i++) {
			float x = (random.nextFloat() - 0.5F) * 200000.0F, z = (random.nextFloat() - 0.5F) * 200000.0F;
			long point = this.grid.nearest(x, z);
			int px = PosUtil.unpackLeft(point), pz = PosUtil.unpackRight(point);
			int gx = (int) Math.floor(x / 4800.0F), gz = (int) Math.floor(z / 4800.0F);
			double best = Double.MAX_VALUE;
			for (int dz = -3; dz <= 3; dz++) {
				for (int dx = -3; dx <= 3; dx++) {
					best = Math.min(best, Math.hypot(this.grid.x(gx + dx, gz + dz) - x, this.grid.z(gx + dx, gz + dz) - z));
				}
			}
			assertEquals(best, Math.hypot(px - x, pz - z), 0.01);
			assertTrue(new RiverBasin(this.grid, px, pz, 500.0F).distanceToBorder(x, z) >= -0.5F);
		}
	}

	// a river's source lies inside its basin, the margin away from the border
	@Test
	void theRiversLandEndsBeforeTheBorder() {
		for (int gz = -5; gz < 5; gz++) {
			for (int gx = -5; gx < 5; gx++) {
				int px = this.grid.x(gx, gz), pz = this.grid.z(gx, gz);
				RiverBasin basin = new RiverBasin(this.grid, px, pz, 500.0F);
				for (double angle = 0.0; angle < Math.PI * 2.0; angle += 0.1) {
					float dx = (float) Math.sin(angle), dz = (float) Math.cos(angle);
					float length = basin.getDistanceToEdge(px, pz, dx, dz);
					assertTrue(length > 600.0F && length < 6000.0F, "length " + length);
					float x = px + dx * length, z = pz + dz * length;
					assertEquals(500.0F, basin.distanceToBorder(x, z), 2.0F);
					assertEquals(PosUtil.pack(px, pz), this.grid.nearest(x, z));
				}
			}
		}
	}
}
