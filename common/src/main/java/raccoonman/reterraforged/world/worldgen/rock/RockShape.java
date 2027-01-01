package raccoonman.reterraforged.world.worldgen.rock;

import java.util.Random;

import raccoonman.reterraforged.world.worldgen.feature.SeaStack;

/**
 * The shape of a rock formation that stands on land, from its seed and the ground under it alone: round bodies that taper and
 * bend, grown into each other, with hard and soft beds that stand out and lie back. Arches, pillars, spires and mushroom rocks.
 */
public final class RockShape {
	/** All of a shape is at most this far from its middle */
	public static final int REACH = 34;
	private static final int UNDER = 14;
	// farther from the skin than this the relief does not reach
	private static final float SKIN = 3.0F;
	// how softly two bodies go over into each other
	private static final float SOFT = 1.6F;

	/** The height of the ground: the Y of the first free block */
	public interface Ground {
		float at(float x, float z);
	}

	public final float x, z;
	private final int seed;
	// the thickness of the beds, how far they stand out, how rough the skin is
	private final float bed, ledge, rough, dipX, dipZ;
	// a body: from a to b, a radius at both ends, and how much flatter than round it is
	private float[][] parts = new float[16][];
	private int count;
	private float lowest = Float.MAX_VALUE, highest = -Float.MAX_VALUE;

	private RockShape(float x, float z, int seed, float bed, float ledge, float rough, float dip) {
		this.x = x;
		this.z = z;
		this.seed = seed;
		this.bed = bed;
		this.ledge = ledge;
		this.rough = rough;
		float way = SeaStack.unit(SeaStack.hash(seed, 3, 3)) * 6.2831855F;
		this.dipX = (float) Math.cos(way) * dip;
		this.dipZ = (float) Math.sin(way) * dip;
	}

	private void add(float ax, float ay, float az, float ar, float bx, float by, float bz, float br, float flat) {
		if (this.count == this.parts.length) {
			this.parts = java.util.Arrays.copyOf(this.parts, this.count * 2);
		}
		this.parts[this.count++] = new float[] { ax, ay, az, ar, bx - ax, (by - ay) * flat, bz - az, br, flat, 0.0F };
		float[] p = this.parts[this.count - 1];
		p[9] = Math.max(0.0001F, p[4] * p[4] + p[5] * p[5] + p[6] * p[6]);
		this.lowest = Math.min(this.lowest, Math.min(ay - ar / flat, by - br / flat));
		this.highest = Math.max(this.highest, Math.max(ay + ar / flat, by + br / flat));
	}

	public int lowest() {
		return (int) Math.floor(this.lowest - SKIN);
	}

	public int highest() {
		return (int) Math.ceil(this.highest + SKIN);
	}

	/** One column of it: what can be there is worked out once for all its blocks */
	public final class Column {
		private final float[][] near;
		private final int size;
		private final float x, z;

		private Column(float x, float z) {
			this.x = x;
			this.z = z;
			float[][] near = new float[RockShape.this.count][];
			int size = 0;
			for (int i = 0; i < RockShape.this.count; i++) {
				float[] p = RockShape.this.parts[i];
				float dx = x - p[0], dz = z - p[2], flat = p[4] * p[4] + p[6] * p[6];
				float t = flat < 0.0001F ? 0.0F : clamp((dx * p[4] + dz * p[6]) / flat);
				dx -= p[4] * t;
				dz -= p[6] * t;
				float reach = Math.max(p[3], p[7]) + SKIN;
				if (dx * dx + dz * dz < reach * reach) {
					near[size++] = p;
				}
			}
			this.near = near;
			this.size = size;
		}

		public boolean isEmpty() {
			return this.size == 0;
		}

		public boolean solid(int blockY) {
			float y = blockY + 0.5F, depth = -1000.0F, best = -1000.0F, radius = 0.0F;
			for (int i = 0; i < this.size; i++) {
				float[] p = this.near[i];
				float dx = this.x - p[0], dy = (y - p[1]) * p[8], dz = this.z - p[2];
				float t = clamp((dx * p[4] + dy * p[5] + dz * p[6]) / p[9]);
				dx -= p[4] * t;
				dy -= p[5] * t;
				dz -= p[6] * t;
				float r = p[3] + (p[7] - p[3]) * t, d = r - (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
				if (d > best) {
					best = d;
					radius = r;
				}
				// a smooth maximum
				float mix = Math.max(SOFT - Math.abs(depth - d), 0.0F) / SOFT;
				depth = Math.max(depth, d) + mix * mix * SOFT * 0.25F;
			}
			if (depth > SKIN || depth < -SKIN) {
				return depth > 0.0F;
			}
			return depth + RockShape.this.relief(this.x, y, this.z) * clamp((radius - 0.9F) / 3.6F) > 0.0F;
		}
	}

	/** Null where nothing of it is */
	public Column column(int blockX, int blockZ) {
		Column column = new Column(blockX + 0.5F, blockZ + 0.5F);
		return column.isEmpty() ? null : column;
	}

	private float relief(float x, float y, float z) {
		float layer = (y + (x - this.x) * this.dipX + (z - this.z) * this.dipZ + SeaStack.value(this.seed + 1, x / 11.0F, y / 11.0F, z / 11.0F) * 2.0F) / this.bed;
		int index = (int) Math.floor(layer);
		float low = SeaStack.unit(SeaStack.hash(this.seed + 2, index, 0)), high = SeaStack.unit(SeaStack.hash(this.seed + 2, index + 1, 0));
		// a bed keeps its width and breaks off near its upper edge
		float within = layer - index, out = within < 0.7F ? low : low + (high - low) * (within - 0.7F) / 0.3F;
		return (out - 0.5F) * 2.0F * this.ledge + (SeaStack.value(this.seed + 4, x / 5.0F, y / 6.0F, z / 5.0F) - 0.5F) * this.rough;
	}

	private static float clamp(float value) {
		return value < 0.0F ? 0.0F : Math.min(value, 1.0F);
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	/** An arch of rock, often with a stump beside it and the blocks that came down under it */
	public static RockShape arch(float x, float z, int seed, Ground ground) {
		Random random = new Random(seed * 31L + 7);
		RockShape shape = new RockShape(x, z, seed, 2.2F + random.nextFloat() * 2.0F, 0.85F, 2.2F, 0.05F);
		float angle = random.nextFloat() * 6.2831855F, cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
		float half = 11.0F + random.nextFloat() * 13.0F, height = half * (0.95F + random.nextFloat() * 0.5F);
		float foot = 3.4F + half * 0.13F, crown = 2.1F + half * 0.075F;
		float power = 2.1F + random.nextFloat() * 1.3F, skew = (random.nextFloat() - 0.5F) * half * 0.55F, bow = (random.nextFloat() - 0.5F) * half * 0.4F;
		float from = ground.at(x - cos * half, z - sin * half), to = ground.at(x + cos * half, z + sin * half);
		arc(shape, x, z, cos, sin, half, height, foot, crown, power, skew, bow, from, to);
		if (random.nextFloat() < 0.65F) {
			// the wall it was cut out of goes on at one of its feet
			float side = random.nextBoolean() ? 1.0F : -1.0F, out = Math.min(foot * 0.8F, REACH - 4.0F - half - foot);
			float px = x + cos * side * (half + out), pz = z + sin * side * (half + out), at = ground.at(px, pz), up = height * (0.45F + random.nextFloat() * 0.5F);
			shape.add(px, at - UNDER, pz, foot * 1.15F, px, at + up * 0.5F, pz, foot * 0.95F, 1.0F);
			shape.add(px, at + up * 0.5F, pz, foot * 0.95F, px - cos * side * foot * 0.4F, at + up, pz - sin * side * foot * 0.4F, foot * 0.45F, 1.0F);
		}
		if (half < 17.0F && random.nextFloat() < 0.45F) {
			// a smaller one off its other foot
			float side = random.nextBoolean() ? 1.0F : -1.0F, turn = angle + side * (0.9F + random.nextFloat() * 0.7F);
			float c = (float) Math.cos(turn), s = (float) Math.sin(turn), small = half * (0.4F + random.nextFloat() * 0.15F);
			float mx = x + cos * half + c * small, mz = z + sin * half + s * small;
			float far = (float) Math.hypot(mx + c * small - x, mz + s * small - z) + foot;
			if (far < REACH - 3.0F) {
				arc(shape, mx, mz, c, s, small, small * (1.0F + random.nextFloat() * 0.3F), foot * 0.72F, crown * 0.75F, power, 0.0F, 0.0F, to, ground.at(mx + c * small, mz + s * small));
			}
		}
		fallen(shape, random, ground, 3 + random.nextInt(5), half);
		return shape;
	}

	private static void arc(RockShape shape, float x, float z, float cos, float sin, float half, float height, float foot, float crown, float power, float skew, float bow, float from, float to) {
		int steps = 14;
		float lx = 0.0F, ly = 0.0F, lz = 0.0F, lr = 0.0F;
		for (int i = 0; i <= steps; i++) {
			float t = -1.0F + 2.0F * i / steps, side = Math.abs(t), up = 1.0F - (float) Math.pow(side, power);
			float along = half * t + skew * up, off = bow * up, r = lerp(crown, foot, side * side * side);
			float px = x + cos * along - sin * off, pz = z + sin * along + cos * off, py = lerp(from, to, (t + 1.0F) * 0.5F) + (height - crown) * up;
			if (i > 0) {
				shape.add(lx, ly, lz, lr, px, py, pz, r, 1.0F);
			}
			if (side == 1.0F) {
				shape.add(px, py - UNDER, pz, foot * 1.25F, px, py, pz, foot, 1.0F);
			}
			lx = px;
			ly = py;
			lz = pz;
			lr = r;
		}
	}

	private static void fallen(RockShape shape, Random random, Ground ground, int count, float around) {
		for (int i = 0; i < count; i++) {
			float angle = random.nextFloat() * 6.2831855F, away = around * (0.2F + 0.9F * random.nextFloat()), r = 1.0F + random.nextFloat() * random.nextFloat() * 1.9F;
			float px = shape.x + (float) Math.cos(angle) * away, pz = shape.z + (float) Math.sin(angle) * away, at = ground.at(px, pz);
			// sunk into the ground
			shape.add(px, at - 1.5F, pz, r, px + random.nextFloat() * r, at + r * 0.25F, pz + random.nextFloat() * r, r * 0.9F, 1.15F);
		}
	}

	/** Pillars side by side, steep and waisted, with a round top for a wood */
	public static RockShape pillars(float x, float z, int seed, Ground ground) {
		Random random = new Random(seed * 31L + 11);
		RockShape shape = new RockShape(x, z, seed, 3.0F + random.nextFloat() * 2.0F, 0.75F, 2.6F, 0.04F);
		int wanted = 4 + random.nextInt(6), made = 0;
		float[][] places = new float[wanted][];
		for (int i = 0; i < 40 && made < wanted; i++) {
			float angle = random.nextFloat() * 6.2831855F, away = made == 0 ? random.nextFloat() * 6.0F : (float) Math.sqrt(random.nextFloat()) * 24.0F;
			float size = made == 0 ? 0.7F + random.nextFloat() * 0.3F : random.nextFloat(), r = 3.6F + size * 3.8F;
			float px = x + (float) Math.cos(angle) * away, pz = z + (float) Math.sin(angle) * away;
			boolean free = away + r * 1.2F + 2.5F < REACH - 2.0F;
			for (int j = 0; j < made && free; j++) {
				free = Math.hypot(px - places[j][0], pz - places[j][1]) > (r + places[j][2]) * 1.02F + 1.5F;
			}
			if (!free) {
				continue;
			}
			places[made++] = new float[] { px, pz, r };
			float at = ground.at(px, pz), height = (15.0F + 31.0F * size) * (0.8F + random.nextFloat() * 0.4F);
			float[] up = { 0.0F, 0.25F, 0.58F, 0.84F, 1.0F };
			float[] wide = { 1.12F, 0.78F + random.nextFloat() * 0.14F, 0.98F + random.nextFloat() * 0.14F, 0.95F, 0.7F };
			float lx = px, lz = pz, ly = at - UNDER, lr = r * 1.2F;
			for (int k = 0; k < up.length; k++) {
				float nx = k == 0 ? px : lx + (random.nextFloat() - 0.5F) * 2.2F, nz = k == 0 ? pz : lz + (random.nextFloat() - 0.5F) * 2.2F;
				float nr = r * wide[k], ny = at + height * up[k] - (k == up.length - 1 ? nr * 0.6F : 0.0F);
				shape.add(lx, ly, lz, lr, nx, ny, nz, nr, k == up.length - 1 ? 1.5F : 1.0F);
				lx = nx;
				ly = ny;
				lz = nz;
				lr = nr;
			}
		}
		return shape;
	}

	/** Spires that lean with the wind, the highest in the middle; wind: the way they lean, in radians */
	public static RockShape spires(float x, float z, int seed, float wind, Ground ground) {
		Random random = new Random(seed * 31L + 13);
		RockShape shape = new RockShape(x, z, seed, 2.6F + random.nextFloat() * 2.2F, 0.7F, 2.4F, 0.35F);
		int count = 3 + random.nextInt(6);
		float tallest = 17.0F + random.nextFloat() * 17.0F;
		for (int i = 0; i < count; i++) {
			float share = i == 0 ? 1.0F : 0.25F + random.nextFloat() * 0.55F, height = tallest * share;
			float way = wind + (random.nextFloat() - 0.5F) * 0.5F, lean = height * (0.26F + random.nextFloat() * 0.14F);
			float angle = random.nextFloat() * 6.2831855F, away = i == 0 ? 0.0F : 5.0F + random.nextFloat() * 13.0F;
			float px = x + (float) Math.cos(angle) * away - (float) Math.cos(wind) * 5.0F, pz = z + (float) Math.sin(angle) * away - (float) Math.sin(wind) * 5.0F, at = ground.at(px, pz);
			float r = 1.7F + height * 0.1F;
			shape.add(px, at - UNDER, pz, r * 1.5F, px, at, pz, r * 1.1F, 1.0F);
			float lx = px, ly = at, lz = pz, lr = r * 1.1F;
			for (int k = 1; k <= 6; k++) {
				float t = k / 6.0F, bent = (float) Math.pow(t, 1.45F) * lean;
				float nx = px + (float) Math.cos(way) * bent, nz = pz + (float) Math.sin(way) * bent, ny = at + height * t, nr = 0.8F + r * (float) Math.pow(1.0F - t, 0.8F);
				shape.add(lx, ly, lz, lr, nx, ny, nz, nr, 1.0F);
				lx = nx;
				ly = ny;
				lz = nz;
				lr = nr;
			}
		}
		fallen(shape, random, ground, 2 + random.nextInt(4), 15.0F);
		return shape;
	}

	/** Mushroom rocks: a broad cap of hard rock on a stem the sand has worn thin */
	public static RockShape mushrooms(float x, float z, int seed, Ground ground) {
		Random random = new Random(seed * 31L + 17);
		RockShape shape = new RockShape(x, z, seed, 1.7F + random.nextFloat(), 0.55F, 1.3F, 0.06F);
		int wanted = 2 + random.nextInt(4), made = 0;
		float[][] places = new float[wanted][];
		for (int i = 0; i < 30 && made < wanted; i++) {
			float size = made == 0 ? 1.7F + random.nextFloat() * 1.1F : 0.9F + random.nextFloat() * random.nextFloat() * 1.3F, cap = 2.7F * size;
			float angle = random.nextFloat() * 6.2831855F, away = made == 0 ? 0.0F : 6.0F + random.nextFloat() * 17.0F;
			float px = x + (float) Math.cos(angle) * away, pz = z + (float) Math.sin(angle) * away;
			boolean free = away + cap + 2.0F < REACH - 2.0F;
			for (int j = 0; j < made && free; j++) {
				free = Math.hypot(px - places[j][0], pz - places[j][1]) > cap + places[j][2] + 1.5F;
			}
			if (!free) {
				continue;
			}
			places[made++] = new float[] { px, pz, cap };
			float at = ground.at(px, pz), stem = 2.0F + size * (2.2F + random.nextFloat() * 1.2F), thin = 0.75F + size * (0.42F + random.nextFloat() * 0.16F);
			float tx = px + (random.nextFloat() - 0.5F) * size, tz = pz + (random.nextFloat() - 0.5F) * size;
			shape.add(px, at - 6.0F, pz, thin * 2.1F, px, at, pz, thin * 1.6F, 1.0F);
			shape.add(px, at, pz, thin * 1.6F, px, at + stem * 0.45F, pz, thin, 1.0F);
			shape.add(px, at + stem * 0.45F, pz, thin, tx, at + stem, tz, thin * 1.25F, 1.0F);
			float ox = (random.nextFloat() - 0.5F) * cap * 0.45F, oz = (random.nextFloat() - 0.5F) * cap * 0.45F, y = at + stem + cap * 0.26F;
			shape.add(tx - ox, y, tz - oz, cap * 0.9F, tx + ox, y + 0.3F * size, tz + oz, cap * 0.85F, 2.3F);
			shape.add(tx, y + cap * 0.28F, tz, cap * 0.6F, tx - ox * 0.5F, y + cap * 0.36F, tz - oz * 0.5F, cap * 0.5F, 1.9F);
		}
		return shape;
	}

	/** Spires of ice, straight and sharp, that lean out from the highest in the middle, with shards at their feet */
	public static RockShape ice(float x, float z, int seed, Ground ground) {
		Random random = new Random(seed * 31L + 23);
		RockShape shape = new RockShape(x, z, seed, 9.0F, 0.15F, 1.1F, 0.2F);
		int count = 3 + random.nextInt(5), shards = 4 + random.nextInt(7);
		float tallest = 22.0F + random.nextFloat() * 24.0F, turn = random.nextFloat() * 6.2831855F;
		for (int i = 0; i < count + shards; i++) {
			boolean shard = i >= count;
			float height = shard ? 3.0F + random.nextFloat() * 6.0F : tallest * (i == 0 ? 1.0F : 0.35F + random.nextFloat() * 0.45F);
			float angle = turn + i * 2.4F + random.nextFloat() * 0.5F, away = i == 0 ? random.nextFloat() * 2.0F : shard ? 7.0F + random.nextFloat() * 15.0F : 5.0F + random.nextFloat() * 10.0F;
			float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle), lean = height * (i == 0 ? 0.05F : shard ? 0.35F : 0.1F + random.nextFloat() * 0.14F);
			float px = x + cos * away, pz = z + sin * away, at = ground.at(px, pz), r = shard ? 1.1F + height * 0.09F : 1.9F + height * 0.085F;
			shape.add(px, at - 9.0F, pz, r * 1.2F, px, at, pz, r, 1.0F);
			// a shoulder, then the point
			float mid = 0.5F + random.nextFloat() * 0.15F, mx = px + cos * lean * mid, mz = pz + sin * lean * mid, my = at + height * mid;
			shape.add(px, at, pz, r, mx, my, mz, r * 0.72F, 1.0F);
			shape.add(mx, my, mz, r * 0.72F, px + cos * lean, at + height, pz + sin * lean, 0.35F, 1.0F);
		}
		return shape;
	}
}
