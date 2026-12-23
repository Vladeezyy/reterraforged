package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.stream.IntStream;

import raccoonman.reterraforged.RTFCommon;

/** What the seed finder can look for, decided on a coarse map with the spawn in its middle */
enum SeedGoal {
	/** Land as far as the map shows, no more than a few inlets */
	BIG_CONTINENT("bigContinent") {
		@Override
		boolean matches(Land map) {
			return map.share(map.sea) < 0.04F;
		}
	},
	/** Many islands, none of them large, and the spawn on or next to one */
	ARCHIPELAGO("archipelago") {
		@Override
		boolean needsIslands() {
			return true;
		}

		@Override
		boolean matches(Land map) {
			float sea = map.share(map.sea);
			if (sea < 0.45F || sea > 0.95F || map.distance(map.dry(), 200.0F) == Float.MAX_VALUE) {
				return false;
			}
			int[] islands = map.islands();
			int count = 0, largest = 0;
			for (int size : islands) {
				// smaller than about 100 blocks across: a rock
				if (size * map.step * map.step >= 8000.0F) {
					count++;
				}
				largest = Math.max(largest, size);
			}
			return count >= 6 && largest < map.sea.length * 0.2F;
		}
	},
	/** Mountains that rise from the sea, not far from the spawn */
	MOUNTAINS_BY_SEA("mountainsBySea") {
		@Override
		boolean matches(Land map) {
			return map.count(map.near(map.mountain, map.sea, 130.0F), 1300.0F) * map.step * map.step >= 60000.0F;
		}
	},
	/** A river with desert on its banks */
	DESERT_RIVER("desertRiver") {
		@Override
		boolean matches(Land map) {
			return map.count(map.near(map.river, map.desert, map.step), 1500.0F) >= 14;
		}
	},
	/** The spawn on an island with the sea all around */
	LONE_ISLAND("loneIsland") {
		@Override
		boolean needsIslands() {
			return true;
		}

		@Override
		boolean matches(Land map) {
			int size = map.islandAtSpawn();
			float area = size * map.step * map.step;
			return size > 0 && area >= 20000.0F && area <= 1000000.0F;
		}
	},
	/** A volcano within a short walk */
	VOLCANO("volcano") {
		@Override
		boolean matches(Land map) {
			return map.distance(map.volcano, 1000.0F) <= 700.0F && map.distance(map.dry(), 200.0F) != Float.MAX_VALUE;
		}
	};

	private static final String KEY = RTFCommon.MOD_ID + ".gui.seedFinder.";
	private final String name;

	SeedGoal(String name) {
		this.name = name;
	}

	String key() {
		return KEY + this.name;
	}

	abstract boolean matches(Land map);

	/** Found only in a world with the archipelago and the spawn on its islands */
	boolean needsIslands() {
		return false;
	}

	/** n x n points of "step" blocks with the spawn in the middle or near it, row by row */
	static final class Land {
		final int n;
		final float step;
		final boolean[] sea, mountain, river, desert, volcano;
		int spawnX, spawnZ;

		Land(int n, float step) {
			this.n = n;
			this.step = step;
			this.spawnX = this.spawnZ = n / 2;
			this.sea = new boolean[n * n];
			this.mountain = new boolean[n * n];
			this.river = new boolean[n * n];
			this.desert = new boolean[n * n];
			this.volcano = new boolean[n * n];
		}

		// the spawn on the dry land nearest the middle, as with the spawn type Islands
		void spawnOnLand() {
			float nearest = Float.MAX_VALUE;
			int spawn = this.spawnZ * this.n + this.spawnX;
			for (int i = 0; i < this.sea.length; i++) {
				if (!this.sea[i] && this.fromSpawn(i % this.n, i / this.n) < nearest) {
					nearest = this.fromSpawn(i % this.n, i / this.n);
					spawn = i;
				}
			}
			this.spawnX = spawn % this.n;
			this.spawnZ = spawn / this.n;
		}

		boolean[] dry() {
			boolean[] dry = new boolean[this.sea.length];
			for (int i = 0; i < dry.length; i++) {
				dry[i] = !this.sea[i];
			}
			return dry;
		}

		float share(boolean[] what) {
			int count = 0;
			for (boolean there : what) {
				count += there ? 1 : 0;
			}
			return count / (float) what.length;
		}

		private float fromSpawn(int x, int z) {
			float dx = (x - this.spawnX) * this.step, dz = (z - this.spawnZ) * this.step;
			return (float) Math.sqrt(dx * dx + dz * dz);
		}

		// the points of it within "radius" blocks of the spawn
		int count(boolean[] what, float radius) {
			int count = 0;
			for (int z = 0; z < this.n; z++) {
				for (int x = 0; x < this.n; x++) {
					count += what[z * this.n + x] && this.fromSpawn(x, z) <= radius ? 1 : 0;
				}
			}
			return count;
		}

		// blocks from the spawn to the nearest of it, MAX_VALUE past "limit"
		float distance(boolean[] what, float limit) {
			float nearest = Float.MAX_VALUE;
			for (int z = 0; z < this.n; z++) {
				for (int x = 0; x < this.n; x++) {
					if (what[z * this.n + x]) {
						nearest = Math.min(nearest, this.fromSpawn(x, z));
					}
				}
			}
			return nearest <= limit ? nearest : Float.MAX_VALUE;
		}

		// the points of "what" with one of "other" within "blocks" (a square)
		boolean[] near(boolean[] what, boolean[] other, float blocks) {
			int radius = Math.max(1, Math.round(blocks / this.step));
			boolean[] near = new boolean[what.length];
			for (int z = 0; z < this.n; z++) {
				for (int x = 0; x < this.n; x++) {
					if (!what[z * this.n + x]) {
						continue;
					}
					search:
					for (int dz = Math.max(0, z - radius); dz <= Math.min(this.n - 1, z + radius); dz++) {
						for (int dx = Math.max(0, x - radius); dx <= Math.min(this.n - 1, x + radius); dx++) {
							if (other[dz * this.n + dx]) {
								near[z * this.n + x] = true;
								break search;
							}
						}
					}
				}
			}
			return near;
		}

		// the sizes of the pieces of land, in points
		int[] islands() {
			boolean[] seen = this.sea.clone();
			IntStream.Builder sizes = IntStream.builder();
			for (int i = 0; i < seen.length; i++) {
				if (!seen[i]) {
					sizes.add(this.fill(seen, i, null));
				}
			}
			return sizes.build().toArray();
		}

		// the size of the island nearest the spawn (within 200 blocks), 0 if there is none or it leaves the map
		int islandAtSpawn() {
			int start = -1;
			float nearest = 200.0F;
			for (int z = 0; z < this.n; z++) {
				for (int x = 0; x < this.n; x++) {
					if (!this.sea[z * this.n + x] && this.fromSpawn(x, z) <= nearest) {
						nearest = this.fromSpawn(x, z);
						start = z * this.n + x;
					}
				}
			}
			if (start < 0) {
				return 0;
			}
			boolean[] edge = new boolean[1];
			int size = this.fill(this.sea.clone(), start, edge);
			return edge[0] ? 0 : size;
		}

		private int fill(boolean[] seen, int start, boolean[] edge) {
			int[] queue = new int[seen.length];
			int head = 0, tail = 0;
			queue[tail++] = start;
			seen[start] = true;
			while (head < tail) {
				int i = queue[head++];
				int x = i % this.n, z = i / this.n;
				if (edge != null && (x == 0 || z == 0 || x == this.n - 1 || z == this.n - 1)) {
					edge[0] = true;
				}
				if (x > 0 && !seen[i - 1]) {
					seen[queue[tail++] = i - 1] = true;
				}
				if (x < this.n - 1 && !seen[i + 1]) {
					seen[queue[tail++] = i + 1] = true;
				}
				if (z > 0 && !seen[i - this.n]) {
					seen[queue[tail++] = i - this.n] = true;
				}
				if (z < this.n - 1 && !seen[i + this.n]) {
					seen[queue[tail++] = i + this.n] = true;
				}
			}
			return tail;
		}
	}
}
