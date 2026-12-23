package raccoonman.reterraforged.world.worldgen.feature;

import java.util.List;

import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;

/**
 * Where the sea stacks and the ice floes are (#51), from the seed and the place alone: every chunk works out the same
 * formations and builds its own part of them (OceanFormationsFeature), so they may be wider than a chunk and do not
 * depend on the order the chunks are generated in. The ground and the climate are asked without the tile (WorldLookup).
 */
public final class OceanFormations {
	// sea stacks: at most one group of up to four in each square of this size
	private static final int GROUP_GRID = 144;
	private static final int GROUP_RADIUS = 30;
	private static final int MAX_STACKS = 4;
	private static final float NEEDLES = 0.5F;
	// the share of the squares with a group at an amount of 1, before the coast is looked at
	private static final float GROUP_CHANCE = 0.33F;
	private static final float SANDSTONE_FROM = 0.55F;
	private static final int MIN_WATER = 3, MAX_WATER = 45;
	// the land a group stands off: one of eight directions has it at one of these distances
	private static final int[] LAND_DISTANCES = { 56, 104 };
	// ice: all of the sheet up to vanilla's frozen climate, none from COLD_END on (within the cold oceans)
	private static final float FROZEN_END = -0.45F, COLD_END = -0.28F;
	private static final int FIELD_SCALE = 420;
	private static final int ICE_MIN_WATER = 5;

	private OceanFormations() {
	}

	/** An ice floe: how far its edge lies back from the crack's middle, its thickness above and below the water. */
	public record Floe(float x, float z, float inset, int above, int below) {
	}

	// adds the stacks that may reach into the square of blocks
	public static void stacks(GeneratorContext ctx, float amount, int maxHeight, int minX, int minZ, int maxX, int maxZ, List<SeaStack> stacks) {
		if (amount <= 0.0F) {
			return;
		}
		int seed = ctx.seed.root() + 51_001;
		int reach = GROUP_RADIUS + SeaStack.REACH;
		Cell cell = null;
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
				if (cell == null) {
					cell = new Cell();
				}
				if (!nearLand(ctx, cell, middleX, middleZ)) {
					continue;
				}
				// half of the places have a needle, alone or with a lower one beside it
				boolean needles = unit(hash(h, 5, 0)) < NEEDLES;
				int count = needles ? unit(hash(h, 3, 0)) < 0.75F ? 1 : 2 : 1 + (int) (unit(hash(h, 3, 0)) * MAX_STACKS);
				for (int i = 0; i < count; i++) {
					SeaStack stack = stack(ctx, cell, hash(h, 4, i), middleX, middleZ, i, maxHeight, needles);
					if (stack != null && stack.x + SeaStack.REACH >= minX && stack.x - SeaStack.REACH <= maxX && stack.z + SeaStack.REACH >= minZ && stack.z - SeaStack.REACH <= maxZ) {
						stacks.add(stack);
					}
				}
			}
		}
	}

	private static SeaStack stack(GeneratorContext ctx, Cell cell, int h, int middleX, int middleZ, int index, int maxHeight, boolean needle) {
		double angle = unit(hash(h, 1, 0)) * Math.PI * 2.0D;
		float distance = index == 0 ? 0.0F : 12.0F + unit(hash(h, 2, 0)) * (GROUP_RADIUS - 12.0F);
		float x = middleX + (float) Math.cos(angle) * distance;
		float z = middleZ + (float) Math.sin(angle) * distance;
		int water = waterDepth(ctx, cell, (int) Math.floor(x), (int) Math.floor(z));
		if (water < MIN_WATER || water > MAX_WATER) {
			return null;
		}
		float size = unit(hash(h, 4, 0));
		// the first of a group is the tallest
		float share = (index == 0 ? 0.65F : 0.28F) + unit(hash(h, 5, 0)) * 0.35F;
		int height = Math.max(5, Math.round(maxHeight * share));
		// low ones are plain teeth: there is no room for an arch or a flat top
		float pick = unit(hash(h, 3, 0));
		int kind = needle ? SeaStack.NEEDLE : height < 14 || pick < 0.34F ? SeaStack.FANG : pick < 0.6F ? SeaStack.CROWN : pick < 0.78F ? SeaStack.ARCH : SeaStack.TABLE;
		float radius = switch (kind) {
			case SeaStack.CROWN -> 7.5F + size * 3.5F;
			case SeaStack.TABLE -> 7.0F + size * 4.0F;
			default -> 5.5F + size * 3.5F;
		} * Math.min(1.25F, 0.5F + height / 70.0F);
		if (needle) {
			radius = 1.0F + height * (0.08F + size * 0.025F);
		}
		// a group is of one rock: sandstone off the hot coasts, else grey stone or a dark one
		int rock = cell.temperature > SANDSTONE_FROM ? SeaStack.SANDSTONE : unit(hash(middleX, middleZ, 5)) < 0.6F ? SeaStack.STONE : SeaStack.BASALT;
		return new SeaStack(x, z, radius, height, kind, rock, h);
	}

	private static boolean nearLand(GeneratorContext ctx, Cell cell, int x, int z) {
		if (waterDepth(ctx, cell, x, z) < MIN_WATER) {
			return false;
		}
		for (int distance : LAND_DISTANCES) {
			for (int i = 0; i < 8; i++) {
				double angle = i * Math.PI / 4.0D;
				ctx.lookup.applyCell(cell.reset(), x + (int) (Math.cos(angle) * distance), z + (int) (Math.sin(angle) * distance), false);
				if (cell.height > ctx.levels.water) {
					return true;
				}
			}
		}
		return false;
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
			// fields of ice and open water between them, ragged at their borders
			float field = field(this.fieldSeed, x / FIELD_SCALE, z / FIELD_SCALE) + (unit(hash(h, 1, 0)) - 0.5F) * 0.24F;
			float share = this.coverage * 1.24F - 0.12F;
			if (field >= share) {
				return NONE;
			}
			if (waterDepth(this.ctx, this.cell, (int) Math.floor(x), (int) Math.floor(z)) < ICE_MIN_WATER) {
				return NONE;
			}
			float cold = Math.min(1.0F, (COLD_END - this.cell.temperature) / (COLD_END - FROZEN_END));
			if (cold <= 0.0F || field >= share * cold) {
				return NONE;
			}
			// smaller floes farther from the frozen sea and at the border of a field
			float room = Math.min(1.0F, (share * cold - field) * 4.0F);
			float inset = 0.8F + unit(hash(h, 2, 0)) * 1.4F + (1.0F - room) * this.size * 0.16F;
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
