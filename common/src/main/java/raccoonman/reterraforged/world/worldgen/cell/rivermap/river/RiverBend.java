package raccoonman.reterraforged.world.worldgen.cell.rivermap.river;

/**
 * The way a river takes beside the straight line between its ends (#73): how far across the line it is, at points evenly
 * spaced along it. 0 at both ends and past them. Network.carve moves a column back by it, across the line, before anything
 * of the river is carved, so its valley, lakes and branches follow it; the position along the line stays the same.
 */
public final class RiverBend {
	private final float[] points;
	/** The farthest it is from the line */
	public final float reach;

	RiverBend(float[] points) {
		this.points = points;
		float reach = 0.0F;
		for (float point : points) {
			reach = Math.max(reach, Math.abs(point));
		}
		this.reach = reach;
	}

	/** t: along the line, 0 at the source, 1 at the mouth */
	public float at(float t) {
		if (!(t > 0.0F && t < 1.0F)) {
			return 0.0F;
		}
		int last = this.points.length - 1;
		float at = t * last;
		int i = Math.min((int) at, last - 1);
		float f = at - i;
		// a cubic B-spline: smooth, and never farther out than its points
		float f2 = f * f, f3 = f2 * f;
		float a = 1.0F - f;
		return (a * a * a * this.point(i - 1) + (3.0F * f3 - 6.0F * f2 + 4.0F) * this.point(i) + (-3.0F * f3 + 3.0F * f2 + 3.0F * f + 1.0F) * this.point(i + 1) + f3 * this.point(i + 2)) / 6.0F;
	}

	// past the ends the points go on mirrored, so that it is 0 at the ends
	private float point(int i) {
		int last = this.points.length - 1;
		return i < 0 ? -this.points[-i] : i > last ? -this.points[2 * last - i] : this.points[i];
	}
}
