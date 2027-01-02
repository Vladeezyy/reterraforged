package raccoonman.reterraforged.world.worldgen.water;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;

/**
 * A grid over the world with at most one place to a square, from the seed and the terrain alone, found once. A place belongs to
 * the square its middle is in and may reach out of it.
 */
public abstract class Sites<T extends Sites.Site> {
	private static final int MAX_SITES = 1 << 14;

	public interface Site {
		int x();

		int z();
	}

	private final int cell, reach;
	private final ConcurrentHashMap<Long, Optional<T>> sites = new ConcurrentHashMap<>();

	protected Sites(int cell, int reach) {
		this.cell = cell;
		this.reach = reach;
	}

	/** The one with its middle in the square, null: none */
	@Nullable
	protected abstract T find(Heightmap heightmap, int cellX, int cellZ);

	@Nullable
	private T at(Heightmap heightmap, int cellX, int cellZ) {
		long key = (long) cellX << 32 | cellZ & 0xFFFFFFFFL;
		Optional<T> site = this.sites.get(key);
		if (site == null) {
			site = Optional.ofNullable(this.find(heightmap, cellX, cellZ));
			// a server that runs for long: emptied when full, what is needed again is worked out again, the same
			if (this.sites.size() >= MAX_SITES) {
				this.sites.clear();
			}
			Optional<T> other = this.sites.putIfAbsent(key, site);
			site = other == null ? site : other;
		}
		return site.orElse(null);
	}

	/** Adds those that can reach into the square of blocks */
	public void around(Heightmap heightmap, int minX, int minZ, int maxX, int maxZ, List<? super T> found) {
		for (int cellX = Math.floorDiv(minX - this.reach, this.cell); cellX <= Math.floorDiv(maxX + this.reach, this.cell); cellX++) {
			for (int cellZ = Math.floorDiv(minZ - this.reach, this.cell); cellZ <= Math.floorDiv(maxZ + this.reach, this.cell); cellZ++) {
				T site = this.at(heightmap, cellX, cellZ);
				if (site != null && site.x() + this.reach >= minX && site.x() - this.reach <= maxX && site.z() + this.reach >= minZ && site.z() - this.reach <= maxZ) {
					found.add(site);
				}
			}
		}
	}

	/** The nearest one within the radius that passes the test */
	@Nullable
	public T nearest(Heightmap heightmap, int x, int z, int radius, BooleanSupplier stopped, java.util.function.Predicate<T> test) {
		T best = null;
		double nearest = radius;
		int cellX = Math.floorDiv(x, this.cell), cellZ = Math.floorDiv(z, this.cell);
		for (int ring = 0; (ring - 1) * this.cell <= nearest && !stopped.getAsBoolean(); ring++) {
			for (int j = -ring; j <= ring; j++) for (int i = -ring; i <= ring; i += Math.abs(j) == ring ? 1 : Math.max(1, 2 * ring)) {
				T site = this.at(heightmap, cellX + i, cellZ + j);
				double distance = site == null ? Double.MAX_VALUE : Math.hypot(site.x() - x, site.z() - z);
				if (distance < nearest && test.test(site)) {
					nearest = distance;
					best = site;
				}
			}
		}
		return best;
	}
}
