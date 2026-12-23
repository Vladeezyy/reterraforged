package raccoonman.reterraforged.world.worldgen.cell.rivermap.river;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;
import raccoonman.reterraforged.world.worldgen.util.Boundsf;

/**
 * The ground of a river's delta (#68): a fan of flat land, pools and mud flats from where the river splits to a little way
 * out in the sea. Its arms are rivers of their own (BaseRiverGenerator.addDelta), carved into it afterwards.
 * angles, shores: for each arm, in the order of their angles to the river, how far the sea is from the tip.
 */
public final class Delta {
	// blocks over which the fan goes over into the ground beside it and into the sea floor
	private static final float SIDE = 48.0F, FRONT = 40.0F;
	private final float x, z, dirX, dirZ;
	private final float[] angles, shores;
	private final float out, reach;
	private final float water, unit;
	private final Noise broad, fine, edge;

	public Delta(int seed, float x, float z, float dirX, float dirZ, float[] angles, float[] shores, float out, Levels levels) {
		this.x = x;
		this.z = z;
		this.dirX = dirX;
		this.dirZ = dirZ;
		this.angles = angles;
		this.shores = shores;
		this.out = out;
		float far = 0.0F;
		for (float shore : shores) {
			far = Math.max(far, shore);
		}
		this.reach = far + out * 1.5F + FRONT;
		this.water = levels.water;
		this.unit = levels.unit;
		this.broad = Noises.simplex(seed, 46, 1);
		this.fine = Noises.perlin2(seed + 1, 15, 1);
		this.edge = Noises.simplex(seed + 2, 60, 1);
	}

	/** x, z: the position in the river's own warped space, as its children get it */
	public void apply(Cell cell, float px, float pz) {
		float dx = px - this.x, dz = pz - this.z;
		float r2 = dx * dx + dz * dz;
		if (r2 >= this.reach * this.reach) {
			return;
		}
		float r = NoiseUtil.sqrt(r2);
		float angle = (float) Math.atan2(dx * -this.dirZ + dz * this.dirX, dx * this.dirX + dz * this.dirZ);
		int last = this.angles.length - 1;
		float aside = Math.max(this.angles[0] - angle, angle - this.angles[last]);
		float ragged = this.edge.compute(px, pz, 0);
		// 20 blocks of ground beside the outer arms
		float side = 1.0F - fade((Math.max(0.0F, aside) * r - 20.0F) / SIDE);
		if (side <= 0.0F || Math.abs(angle) > 2.6F && r > SIDE) {
			return;
		}
		float shore = this.shore(angle);
		float mask = side * (1.0F - fade((r - shore - this.out * (0.5F + ragged)) / FRONT));
		if (mask <= 0.0F) {
			return;
		}
		// land near the tip, more and more pools and mud at the level of the water towards the sea
		float t = Math.min(1.0F, r / shore);
		float height = 1.9F - 1.5F * t * t + (this.broad.compute(px, pz, 0) - 0.5F) * 2.6F + (this.fine.compute(px, pz, 0) - 0.5F) * 2.4F;
		// little of it right at the level of the water: SwampSurfaceFeature lays bare mud and gravel there
		float off = Math.abs(height);
		off = Math.min(off * 4.0F, 1.0F + (off - 0.25F) * 0.7F);
		height = this.water + NoiseUtil.clamp(height < 0.0F ? -off : off, -2.0F, 3.0F) * this.unit;
		cell.height = NoiseUtil.lerp(cell.height, height, mask);
		if (mask > 0.4F) {
			cell.terrain = TerrainType.DELTA;
			cell.erosionMask = true;
		}
		cell.riverMask = Math.min(cell.riverMask, 1.0F - mask);
	}

	private float shore(float angle) {
		int last = this.angles.length - 1;
		if (angle <= this.angles[0]) {
			return this.shores[0];
		}
		for (int i = 1; i <= last; i++) {
			if (angle < this.angles[i]) {
				return NoiseUtil.lerp(this.shores[i - 1], this.shores[i], fade((angle - this.angles[i - 1]) / (this.angles[i] - this.angles[i - 1])));
			}
		}
		return this.shores[last];
	}

	private static float fade(float value) {
		float t = NoiseUtil.clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}

	public void recordBounds(Boundsf.Builder builder) {
		builder.record(this.x - this.reach, this.z - this.reach);
		builder.record(this.x + this.reach, this.z + this.reach);
	}
}
