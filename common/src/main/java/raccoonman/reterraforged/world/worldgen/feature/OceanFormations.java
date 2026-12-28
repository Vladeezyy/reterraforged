package raccoonman.reterraforged.world.worldgen.feature;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Fjords;
import raccoonman.reterraforged.world.worldgen.util.PosUtil;

/**
 * Where the sea stacks and the ice floes are (#51), from the seed and the place alone: every chunk works out the same
 * formations and builds its own part of them (OceanFormationsFeature), so they may be wider than a chunk and do not
 * depend on the order the chunks are generated in. The ground and the climate are asked without the tile (WorldLookup).
 */
public final class OceanFormations {
	// sea stacks: at most one group of up to four in each square of this size
	private static final int GROUP_GRID = 112;
	private static final int GROUP_RADIUS = 26;
	private static final int MAX_STACKS = 4;
	// the share of the groups that are slim spires, and of the other high stacks with a flat top: right in front of a cliff
	// flat ones, as high as the land they were cut off from; further out the sea has left only pointed ones (#75)
	private static final float NEAR_SPIRES = 0.2F, SPIRES = 0.45F, FAR_SPIRES = 0.65F;
	private static final float NEAR_TABLES = 0.65F, TABLES = 0.08F;
	// the share of the squares with a group at an amount of 1 where the coast is steep, before it is looked at; off a low
	// coast only this share of those, and only stumps
	private static final float GROUP_CHANCE = 0.6F, LOW_COAST = 0.12F;
	private static final float SANDSTONE_FROM = 0.55F;
	private static final int MIN_WATER = 3, MAX_WATER = 45;
	// how far off the land a group may stand, asked in eight directions, and how far behind the shore the cliff is asked for
	private static final int[] LAND_DISTANCES = { 18, 30, 44, 60, 78, 105, 135 };
	// up to here a group stands right in front of the cliff; from FAR on only this share of the groups is left
	private static final int NEAR = 44, FAR = 100;
	private static final float FAR_COAST = 0.3F;
	// no stack closer than this to a fjord's water: its walls are cliffs, but it is no open sea (#75)
	private static final float FJORD_DISTANCE = 12.0F;
	private static final int[] CLIFF_DISTANCES = { 6, 14, 24, 38 };
	private static final int MIN_CLIFF = 9;
	// ice: the climate of the snowy land, and the end of the cold one next to it
	private static final float FROZEN_END = -0.45F, COLD_END = -0.28F;
	// no floe in a sea warmer than this, however near the snow
	private static final float WARM_SEA = 0.0F;
	// the sheet along the snowy coasts reaches this far out, from the smallest amount to 1
	private static final float MIN_REACH = 180.0F, MAX_REACH = 760.0F;
	// the squares the land is asked in, and the ones the nearness of the snow is worked out for
	private static final int LAND_GRID = 96, NEAR_GRID = 48;
	// the packs that drift out in the cold seas
	private static final int FIELD_SCALE = 260;
	private static final float PACKS = 0.34F;
	private static final int ICE_MIN_WATER = 2;

	private OceanFormations() {
	}

	/** An ice floe: how far its edge lies back from the crack's middle, its thickness above and below the water. */
	public record Floe(float x, float z, float inset, int above, int below) {
	}

	/** What several chunks ask for: the groups of stacks, the snowy land and how near it is. One for each world (GeneratorContext). */
	public static final class Cache {
		private static final int MAX_GROUPS = 512, MAX_POINTS = 1 << 16;
		private final ConcurrentHashMap<Long, SeaStack[]> groups = new ConcurrentHashMap<>();
		private final ConcurrentHashMap<Long, Float> land = new ConcurrentHashMap<>(), near = new ConcurrentHashMap<>();

		// emptied when full: what is needed again is worked out again, the same
		private static <T> T put(ConcurrentHashMap<Long, T> map, int max, long key, T value) {
			if (map.size() >= max) {
				map.clear();
			}
			map.put(key, value);
			return value;
		}
	}

	// adds the stacks that may reach into the square of blocks
	public static void stacks(GeneratorContext ctx, float amount, int maxHeight, int minX, int minZ, int maxX, int maxZ, List<SeaStack> stacks) {
		if (amount <= 0.0F) {
			return;
		}
		int seed = ctx.seed.root() + 51_001;
		int reach = GROUP_RADIUS + SeaStack.REACH;
		for (int gx = Math.floorDiv(minX - reach, GROUP_GRID); gx <= Math.floorDiv(maxX + reach, GROUP_GRID); gx++) {
			for (int gz = Math.floorDiv(minZ - reach, GROUP_GRID); gz <= Math.floorDiv(maxZ + reach, GROUP_GRID); gz++) {
				int h = hash(seed, gx, gz);
				if (unit(h) >= GROUP_CHANCE * amount) {
					continue;
				}
				int middleX = gx * GROUP_GRID + (int) (unit(hash(h, 1, 0)) * GROUP_GRID);
				int middleZ = gz * GROUP_GRID + (int) (unit(hash(h, 2, 0)) * GROUP_GRID);
				if (middleX + reach < minX || middleX - reach > maxX || middleZ + reach < minZ || middleZ - reach > maxZ) {
					continue;
				}
				long key = PosUtil.pack(gx, gz);
				SeaStack[] group = ctx.oceanFormations.groups.get(key);
				if (group == null) {
					group = Cache.put(ctx.oceanFormations.groups, Cache.MAX_GROUPS, key, group(ctx, h, middleX, middleZ, maxHeight));
				}
				for (SeaStack stack : group) {
					if (stack.x + SeaStack.REACH >= minX && stack.x - SeaStack.REACH <= maxX && stack.z + SeaStack.REACH >= minZ && stack.z - SeaStack.REACH <= maxZ) {
						stacks.add(stack);
					}
				}
			}
		}
	}

	// the stacks of a group: what the sea has left of the cliff beside them, about as high as it
	private static SeaStack[] group(GeneratorContext ctx, int h, int middleX, int middleZ, int maxHeight) {
		Cell cell = new Cell();
		Coast coast = coast(ctx, cell, middleX, middleZ);
		if (coast == null) {
			return NO_STACKS;
		}
		int cliff = coast.cliff;
		boolean steep = cliff >= MIN_CLIFF, near = coast.distance <= NEAR, far = coast.distance >= FAR;
		if (unit(hash(h, 6, 0)) >= (steep ? 1.0F : LOW_COAST) * (far ? FAR_COAST : 1.0F)) {
			return NO_STACKS;
		}
		// some places have a slim spire, alone or with a lower one beside it
		boolean spires = unit(hash(h, 5, 0)) < (near ? NEAR_SPIRES : far ? FAR_SPIRES : SPIRES);
		float tables = near ? NEAR_TABLES : far ? 0.0F : TABLES;
		int count = !steep ? 1 + (int) (unit(hash(h, 3, 0)) * 2.0F) : spires ? unit(hash(h, 3, 0)) < 0.6F ? 1 : 2 : 1 + (int) (unit(hash(h, 3, 0)) * MAX_STACKS);
		List<SeaStack> stacks = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			SeaStack stack = stack(ctx, cell, hash(h, 4, i), middleX, middleZ, i, Math.min(maxHeight, steep ? cliff : 9), spires, tables);
			// one in the place of another would be a lump
			if (stack != null && stacks.stream().noneMatch((other) -> Math.hypot(stack.x - other.x, stack.z - other.z) < stack.radius + other.radius)) {
				stacks.add(stack);
			}
		}
		return stacks.toArray(SeaStack[]::new);
	}

	private static final SeaStack[] NO_STACKS = new SeaStack[0];

	private static SeaStack stack(GeneratorContext ctx, Cell cell, int h, int middleX, int middleZ, int index, int top, boolean spire, float tables) {
		double angle = unit(hash(h, 1, 0)) * Math.PI * 2.0D;
		float distance = index == 0 ? 0.0F : 12.0F + unit(hash(h, 2, 0)) * (GROUP_RADIUS - 12.0F);
		float x = middleX + (float) Math.cos(angle) * distance;
		float z = middleZ + (float) Math.sin(angle) * distance;
		int water = openSea(ctx, cell, (int) Math.floor(x), (int) Math.floor(z));
		if (water < MIN_WATER || water > MAX_WATER) {
			return null;
		}
		float size = unit(hash(h, 4, 0));
		// the first of a group is as high as the cliff, give or take a little, the others are worn down further
		float share = (index == 0 ? 0.85F : 0.4F) + unit(hash(h, 5, 0)) * (index == 0 ? 0.3F : 0.5F);
		int height = Math.max(5, Math.round(top * share));
		// low ones are plain teeth: there is no room for an arch or a flat top
		float pick = unit(hash(h, 3, 0)), pointed = (pick - tables) / (1.0F - tables);
		int kind = spire || height < 12 ? SeaStack.FANG : pick < tables ? SeaStack.TABLE : pointed < 0.45F ? SeaStack.FANG : pointed < 0.78F ? SeaStack.CROWN : SeaStack.ARCH;
		float radius = spire ? 2.6F + height * (0.055F + size * 0.02F) : switch (kind) {
			case SeaStack.CROWN -> 7.5F + size * 3.5F;
			case SeaStack.TABLE -> 7.0F + size * 4.0F;
			default -> 5.5F + size * 3.5F;
		} * Math.min(1.25F, 0.5F + height / 70.0F);
		// a group is of one rock: sandstone off the hot coasts, else grey stone or a dark one
		int rock = cell.temperature > SANDSTONE_FROM ? SeaStack.SANDSTONE : unit(hash(middleX, middleZ, 5)) < 0.6F ? SeaStack.STONE : SeaStack.BASALT;
		return new SeaStack(x, z, Math.min(radius, 13.0F), height, kind, rock, h);
	}

	// how far the shore nearest to a place is, and how high, in blocks above the sea, the land behind it stands
	private record Coast(int distance, int cliff) {
	}

	// null where the place is not in the open sea or no shore is near
	private static Coast coast(GeneratorContext ctx, Cell cell, int x, int z) {
		int water = openSea(ctx, cell, x, z);
		// too deep out there for the shore to be asked for
		if (water < MIN_WATER || water > MAX_WATER) {
			return null;
		}
		for (int distance : LAND_DISTANCES) {
			int highest = -1;
			for (int i = 0; i < 8; i++) {
				double angle = i * Math.PI / 4.0D;
				float dirX = (float) Math.cos(angle), dirZ = (float) Math.sin(angle);
				if (above(ctx, cell, x + dirX * distance, z + dirZ * distance) <= 0) {
					continue;
				}
				for (int behind : CLIFF_DISTANCES) {
					highest = Math.max(highest, above(ctx, cell, x + dirX * (distance + behind), z + dirZ * (distance + behind)));
				}
			}
			if (highest >= 0) {
				return new Coast(distance, highest);
			}
		}
		return null;
	}

	private static int above(GeneratorContext ctx, Cell cell, float x, float z) {
		ctx.lookup.applyCell(cell.reset(), (int) Math.floor(x), (int) Math.floor(z), false);
		return ctx.levels.scale(cell.height) - ctx.levels.waterY;
	}

	// how near the snowy land is: 1 at its shore, down to 0 at the reach, the same between the chunks
	private static float snowNear(GeneratorContext ctx, float x, float z, float reach) {
		float gx = x / NEAR_GRID, gz = z / NEAR_GRID;
		int x0 = (int) Math.floor(gx), z0 = (int) Math.floor(gz);
		float fx = gx - x0, fz = gz - z0;
		float north = snowNearPoint(ctx, x0, z0, reach) * (1.0F - fx) + snowNearPoint(ctx, x0 + 1, z0, reach) * fx;
		float south = snowNearPoint(ctx, x0, z0 + 1, reach) * (1.0F - fx) + snowNearPoint(ctx, x0 + 1, z0 + 1, reach) * fx;
		return north * (1.0F - fz) + south * fz;
	}

	private static float snowNearPoint(GeneratorContext ctx, int gx, int gz, float reach) {
		long key = PosUtil.pack(gx, gz);
		Float known = ctx.oceanFormations.near.get(key);
		if (known != null) {
			return known;
		}
		float x = gx * NEAR_GRID, z = gz * NEAR_GRID, nearest = 0.0F;
		for (int lx = (int) Math.floor((x - reach) / LAND_GRID); lx <= (int) Math.floor((x + reach) / LAND_GRID); lx++) {
			for (int lz = (int) Math.floor((z - reach) / LAND_GRID); lz <= (int) Math.floor((z + reach) / LAND_GRID); lz++) {
				float dx = (lx + 0.5F) * LAND_GRID - x, dz = (lz + 0.5F) * LAND_GRID - z;
				float near = 1.0F - Math.max(0.0F, (float) Math.sqrt(dx * dx + dz * dz) - LAND_GRID * 0.7F) / reach;
				if (near > nearest) {
					nearest = Math.max(nearest, near * snow(ctx, lx, lz));
				}
			}
		}
		return Cache.put(ctx.oceanFormations.near, Cache.MAX_POINTS, key, nearest);
	}

	// 1 for a square of snowy land, less where it is only cold, 0 for the sea and warmer land
	private static float snow(GeneratorContext ctx, int lx, int lz) {
		long key = PosUtil.pack(lx, lz);
		Float known = ctx.oceanFormations.land.get(key);
		if (known != null) {
			return known;
		}
		Cell cell = new Cell();
		ctx.lookup.applyCell(cell, lx * LAND_GRID + LAND_GRID / 2, lz * LAND_GRID + LAND_GRID / 2, true);
		float snow = cell.height <= ctx.levels.water ? 0.0F : cold(cell.temperature);
		return Cache.put(ctx.oceanFormations.land, Cache.MAX_POINTS, key, snow);
	}

	private static float cold(float temperature) {
		return Math.max(0.0F, Math.min(1.0F, (COLD_END - temperature) / (COLD_END - FROZEN_END)));
	}

	// waterDepth, 0 in the fjords too
	private static int openSea(GeneratorContext ctx, Cell cell, int x, int z) {
		Fjords fjords = ctx.lookup.getHeightmap().fjords();
		return fjords != null && fjords.near(x, z, FJORD_DISTANCE) ? 0 : waterDepth(ctx, cell, x, z);
	}

	// blocks of sea water over the ground, 0 on land and in rivers, lakes and wetlands
	private static int waterDepth(GeneratorContext ctx, Cell cell, int x, int z) {
		ctx.lookup.applyCell(cell.reset(), x, z, true);
		if (cell.terrain.isRiver() || cell.terrain.isLake() || cell.terrain.isWetland()) {
			return 0;
		}
		return Math.max(0, ctx.levels.waterY - ctx.levels.scale(cell.height));
	}

	/**
	 * The floes around a square of blocks: Voronoi cells of a jittered grid. Which cells hold ice is asked once for each
	 * cell a column falls into, so a chunk samples the generator for a few places only.
	 */
	public static final class Sheet {
		private static final Floe NONE = new Floe(0.0F, 0.0F, 0.0F, 0, 0);
		private final GeneratorContext ctx;
		private final float coverage;
		private final int size, seed, fieldSeed;
		private final int minX, minZ, width;
		private final float[] xs, zs;
		private final Floe[] floes;
		private final Cell cell = new Cell();
		// the last column's distance to the crack beside its floe
		private float edge;

		public Sheet(GeneratorContext ctx, float coverage, int size, int minX, int minZ, int maxX, int maxZ) {
			this.ctx = ctx;
			this.coverage = coverage;
			this.size = size;
			this.seed = ctx.seed.root() + 51_002;
			this.fieldSeed = ctx.seed.root() + 51_003;
			this.minX = Math.floorDiv(minX, size) - 1;
			this.minZ = Math.floorDiv(minZ, size) - 1;
			this.width = Math.max(Math.floorDiv(maxX, size) - this.minX, Math.floorDiv(maxZ, size) - this.minZ) + 2;
			this.xs = new float[this.width * this.width];
			this.zs = new float[this.xs.length];
			this.floes = new Floe[this.xs.length];
			for (int i = 0; i < this.xs.length; i++) {
				int cx = this.minX + i % this.width, cz = this.minZ + i / this.width;
				int h = hash(this.seed, cx, cz);
				// jitter within 0.8 of the square: the two nearest middles are always among the 3 x 3 squares around
				this.xs[i] = (cx + 0.1F + 0.8F * unit(hash(h, 1, 0))) * size;
				this.zs[i] = (cz + 0.1F + 0.8F * unit(hash(h, 2, 0))) * size;
			}
		}

		// the floe over the column, null for open water
		public Floe at(int x, int z) {
			int gx = Math.floorDiv(x, this.size) - this.minX, gz = Math.floorDiv(z, this.size) - this.minZ;
			// uneven edges
			float px = x + 0.5F + (unit(hash(this.seed + 5, Math.floorDiv(x, 3), Math.floorDiv(z, 3))) - 0.5F) * 1.6F;
			float pz = z + 0.5F + (unit(hash(this.seed + 6, Math.floorDiv(x, 3), Math.floorDiv(z, 3))) - 0.5F) * 1.6F;
			int nearest = -1, second = -1;
			float d1 = Float.MAX_VALUE, d2 = Float.MAX_VALUE;
			for (int i = Math.max(0, gx - 1); i <= Math.min(this.width - 1, gx + 1); i++) {
				for (int j = Math.max(0, gz - 1); j <= Math.min(this.width - 1, gz + 1); j++) {
					int index = i + j * this.width;
					float dx = this.xs[index] - px, dz = this.zs[index] - pz;
					float d = dx * dx + dz * dz;
					if (d < d1) {
						d2 = d1;
						second = nearest;
						d1 = d;
						nearest = index;
					} else if (d < d2) {
						d2 = d;
						second = index;
					}
				}
			}
			float bx = this.xs[second] - this.xs[nearest], bz = this.zs[second] - this.zs[nearest];
			this.edge = (d2 - d1) / (2.0F * (float) Math.sqrt(bx * bx + bz * bz));
			Floe floe = this.floes[nearest];
			if (floe == null) {
				floe = this.floes[nearest] = this.make(nearest);
			}
			return floe == NONE || this.edge < floe.inset ? null : floe;
		}

		// blocks from the edge of the floe that at() found
		public float inside(Floe floe) {
			return this.edge - floe.inset;
		}

		private Floe make(int index) {
			float x = this.xs[index], z = this.zs[index];
			int h = hash(this.seed + 7, this.minX + index % this.width, this.minZ + index / this.width);
			float sheet = snowNear(this.ctx, x, z, MIN_REACH + (MAX_REACH - MIN_REACH) * Math.min(1.0F, this.coverage));
			// packs of ice and open water between them, ragged at their borders
			float pack = this.coverage * PACKS - field(this.fieldSeed, x / FIELD_SCALE, z / FIELD_SCALE) + (unit(hash(h, 1, 0)) - 0.5F) * 0.1F;
			if (sheet <= 0.0F && pack <= 0.0F || waterDepth(this.ctx, this.cell, (int) Math.floor(x), (int) Math.floor(z)) < ICE_MIN_WATER) {
				return NONE;
			}
			float temperature = this.cell.temperature;
			// closed at the snowy shore, then the cracks widen and more and more floes are missing
			float room = temperature < WARM_SEA ? sheet * 1.7F : 0.0F;
			if (unit(hash(h, 4, 0)) >= room * 1.6F) {
				room = 0.0F;
			}
			// the packs only on the seas that are cold themselves
			room = Math.min(1.0F, Math.max(room, pack * 5.0F * cold(temperature)));
			if (room <= 0.06F) {
				return NONE;
			}
			float inset = 0.6F + unit(hash(h, 2, 0)) * 1.2F + (1.0F - room) * this.size * 0.27F;
			int above = 1 + Math.round(unit(hash(h, 3, 0)) * Math.min(4.0F, 1.0F + this.size / 20.0F));
			return new Floe(x, z, inset, above, 2 + above);
		}
	}

	// value noise, two octaves, spread over 0 to 1
	private static float field(int seed, float x, float z) {
		float n = value(seed, x, z) * 0.7F + value(seed + 1, x * 2.7F, z * 2.7F) * 0.3F;
		return Math.max(0.0F, Math.min(1.0F, (n - 0.5F) * 1.5F + 0.5F));
	}

	private static float value(int seed, float x, float z) {
		int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
		float fx = x - x0, fz = z - z0;
		fx = fx * fx * (3.0F - 2.0F * fx);
		fz = fz * fz * (3.0F - 2.0F * fz);
		float a = unit(hash(seed, x0, z0)), b = unit(hash(seed, x0 + 1, z0));
		float c = unit(hash(seed, x0, z0 + 1)), d = unit(hash(seed, x0 + 1, z0 + 1));
		return (a + (b - a) * fx) * (1.0F - fz) + (c + (d - c) * fx) * fz;
	}

	private static int hash(int seed, int x, int z) {
		return SeaStack.hash(seed, x, z);
	}

	private static float unit(int hash) {
		return SeaStack.unit(hash);
	}
}
