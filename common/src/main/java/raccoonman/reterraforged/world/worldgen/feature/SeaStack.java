package raccoonman.reterraforged.world.worldgen.feature;

/**
 * The shape of one sea stack (#51), from its seed alone. It is a few blades of rock grown into each other: each has flat
 * faces that meet in sharp edges, narrows to a point and bends the way the whole stack leans. The rock's layers dip to one
 * side and break off in ragged ledges, gullies cut into the faces, the sea has cut a notch at its surface, and fallen rock
 * and small teeth lie around the foot. Heights are in blocks above the sea's surface, below it negative.
 */
public final class SeaStack {
	/** What a block is: air, the rock from the wet foot (WET) up to the pale top (HIGH), a dark layer, fallen rock. */
	public static final int AIR = 0, WET = 1, LOW = 2, MIDDLE = 3, HIGH = 4, LAYER = 5, RUBBLE = 6;
	/** What a stack is made of. */
	public static final int STONE = 0, BASALT = 1, SANDSTONE = 2;
	/** The kinds: a bent tooth, a ring of peaks, a tooth with a leaning one against it, a blunt one with soil on top, and a
	 * slim needle of upright columns, plain and alone in the water. */
	public static final int FANG = 0, CROWN = 1, ARCH = 2, TABLE = 3, NEEDLE = 4;
	// how far a stack reaches from its middle
	public static final int REACH = 30;
	private static final int DEPTH = 50;
	private static final int MAX_BLADES = 11;
	// deeper inside than this no ledge or gully reaches
	private static final float DEEP = -4.2F;

	public final float x, z, radius;
	public final int height, kind, rock;
	private final int seed;
	private int blades;
	private final Blade[] blade = new Blade[MAX_BLADES];
	// the way the layers dip, and their thickness
	private final float dipX, dipZ, layerHeight;

	/** One blade: its middle and its radius at every height, and its faces. */
	private static final class Blade {
		float[] x, z, r;
		int height;
		float[] faceX, faceZ;
		boolean flat;
		float slopeX, slopeZ, baseX, baseZ;
	}

	public SeaStack(float x, float z, float radius, int height, int kind, int rock, int seed) {
		this.x = x;
		this.z = z;
		this.radius = radius;
		this.height = height;
		this.kind = kind;
		this.rock = rock;
		this.seed = seed;
		// one direction for all of it: the stack leans against the dip of its layers
		double way = random(1) * Math.PI * 2.0D;
		float wayX = (float) Math.cos(way), wayZ = (float) Math.sin(way);
		boolean table = kind == TABLE;
		float dip = table ? 0.06F + random(2) * 0.14F : 0.35F + random(2) * 0.45F;
		this.dipX = wayX * dip;
		this.dipZ = wayZ * dip;
		this.layerHeight = table ? 2.6F + random(3) * 1.6F : 4.0F + random(3) * 3.5F;
		float lean = Math.min(height * 0.22F, 7.0F) * (0.35F + random(4) * 0.65F);

		switch (kind) {
			case NEEDLE -> {
			}
			case FANG -> {
				this.add(0.0F, 0.0F, radius, height, wayX * lean, wayZ * lean, 1.7F, 0.8F + random(5) * 0.25F, false);
				// lower ones on its back and sides
				int count = 2 + (int) (random(6) * 3.0F);
				for (int i = 0; i < count; i++) {
					double angle = way + Math.PI + (random(10 + i) - 0.5F) * 3.6F;
					float share = 0.72F - 0.16F * i + (random(20 + i) - 0.5F) * 0.12F;
					float away = radius * (0.65F + random(30 + i) * 0.35F);
					this.add((float) Math.cos(angle) * away, (float) Math.sin(angle) * away, radius * (0.42F + share * 0.3F), Math.round(height * share), wayX * lean * share * 0.7F, wayZ * lean * share * 0.7F, 1.5F, 0.75F + random(40 + i) * 0.3F, false);
				}
			}
			case CROWN -> {
				int count = 4 + (int) (random(6) * 2.99F);
				int tallest = (int) (random(7) * count);
				for (int i = 0; i < count; i++) {
					double angle = way + (i + (random(10 + i) - 0.5F) * 0.7F) * Math.PI * 2.0D / count;
					float share = i == tallest ? 1.0F : 0.42F + random(20 + i) * 0.42F;
					float away = radius * (0.5F + random(30 + i) * 0.3F);
					float ox = (float) Math.cos(angle), oz = (float) Math.sin(angle);
					this.add(ox * away, oz * away, radius * (0.5F + share * 0.22F), Math.round(height * share), ox * 1.5F + wayX * lean * share * 0.6F, oz * 1.5F + wayZ * lean * share * 0.6F, 1.4F, 0.72F + random(40 + i) * 0.28F, false);
				}
				// what holds them together
				this.add(0.0F, 0.0F, radius * 0.85F, Math.round(height * 0.36F), 0.0F, 0.0F, 1.0F, 0.5F, false);
			}
			case ARCH -> {
				this.add(0.0F, 0.0F, radius * 0.85F, height, -wayX * lean * 0.4F, -wayZ * lean * 0.4F, 1.6F, 0.75F + random(5) * 0.25F, false);
				// the leaning one stands off in the water and meets the first at about half its height
				float away = Math.min(17.0F, radius * 1.45F + 4.0F);
				int meets = Math.max(9, Math.round(height * (0.5F + random(6) * 0.14F)));
				this.add(wayX * away, wayZ * away, Math.max(3.4F, radius * 0.62F), meets, -wayX * away * 0.95F, -wayZ * away * 0.95F, 1.9F, 0.25F, false);
				this.add(wayX * away * 1.12F, wayZ * away * 1.12F, radius * 0.45F, Math.round(meets * 0.62F), wayX * 1.5F, wayZ * 1.5F, 1.2F, 0.9F, false);
				this.add(-wayX * radius * 0.7F, -wayZ * radius * 0.7F, radius * 0.6F, Math.round(height * 0.5F), 0.0F, 0.0F, 1.3F, 1.0F, false);
			}
			default -> {
				this.add(0.0F, 0.0F, radius, height, wayX * lean * 0.3F, wayZ * lean * 0.3F, 1.4F, 0.0F, true);
				int count = 2 + (int) (random(6) * 2.99F);
				for (int i = 0; i < count; i++) {
					double angle = way + (i + random(10 + i) * 0.7F) * Math.PI * 2.0D / count;
					float share = 0.35F + random(20 + i) * 0.4F;
					float away = radius * (0.8F + random(30 + i) * 0.3F);
					this.add((float) Math.cos(angle) * away, (float) Math.sin(angle) * away, radius * (0.3F + share * 0.35F), Math.round(height * share), wayX * lean * share * 0.5F, wayZ * lean * share * 0.5F, 1.3F, 0.95F, false);
				}
			}
		}
		// teeth of the reef around it
		int teeth = kind == NEEDLE ? 0 : 1 + (int) (random(8) * 2.99F);
		for (int i = 0; i < teeth && this.blades < MAX_BLADES; i++) {
			double angle = random(50 + i) * Math.PI * 2.0D;
			float away = Math.min(REACH - 7.0F, radius * 1.5F + 3.0F + random(60 + i) * 6.0F);
			this.add((float) Math.cos(angle) * away, (float) Math.sin(angle) * away, 1.8F + random(70 + i) * 1.4F, 2 + (int) (random(80 + i) * Math.min(9.0F, height * 0.22F)), wayX * 1.5F, wayZ * 1.5F, 1.2F, 0.9F, false);
		}
	}

	// taper: the power the radius falls with towards the point; bend: the one the lean grows with
	private void add(float offX, float offZ, float radius, int height, float leanX, float leanZ, float bend, float taper, boolean flat) {
		int id = 100 * (this.blades + 1);
		// all of it, leaning, within REACH
		float far = (float) Math.sqrt(offX * offX + offZ * offZ);
		float room = Math.max(0.0F, REACH - 4.0F - radius * 1.15F);
		if (far > room) {
			offX *= room / far;
			offZ *= room / far;
		}
		Blade b = new Blade();
		b.height = height = Math.max(2, Math.min(this.height, height));
		b.flat = flat;
		b.x = new float[DEPTH + height + 1];
		b.z = new float[b.x.length];
		b.r = new float[b.x.length];
		b.baseX = this.x + offX;
		b.baseZ = this.z + offZ;
		for (int i = 0; i < b.x.length; i++) {
			int above = i - DEPTH;
			float t = Math.max(0, above) / (float) height;
			float bent = (float) Math.pow(t, bend);
			b.x[i] = b.baseX + leanX * bent;
			b.z[i] = b.baseZ + leanZ * bent;
			float r;
			if (flat) {
				// a waist, and a head that stands over it
				float s = t - 0.42F;
				r = radius * (0.84F + (s > 0.0F ? 0.5F : 0.9F) * s * s);
			} else {
				r = radius * (float) Math.pow(1.0F - t * 0.94F, taper);
			}
			if (above < 0) {
				r += Math.min(5.0F, -above * 0.28F);
			}
			b.r[i] = r;
		}
		// four or five faces, uneven, longer across the lean than along it
		int faces = 4 + (int) (random(id) * 1.99F);
		b.faceX = new float[faces];
		b.faceZ = new float[faces];
		double turn = random(id + 1) * Math.PI * 2.0D;
		for (int i = 0; i < faces; i++) {
			double angle = turn + (i + (random(id + 10 + i) - 0.5F) * 0.6F) * Math.PI * 2.0D / faces;
			float near = 0.95F + random(id + 20 + i) * 0.45F;
			b.faceX[i] = (float) Math.cos(angle) * near;
			b.faceZ[i] = (float) Math.sin(angle) * near;
		}
		double fall = random(id + 2) * Math.PI * 2.0D;
		b.slopeX = (float) Math.cos(fall) * 0.16F;
		b.slopeZ = (float) Math.sin(fall) * 0.16F;
		this.blade[this.blades++] = b;
	}

	private float random(int salt) {
		return unit(hash(this.seed, salt, 7));
	}

	/** Whether the column can hold any of the stack. */
	public boolean reaches(int blockX, int blockZ) {
		float dx = blockX + 0.5F - this.x, dz = blockZ + 0.5F - this.z;
		return dx * dx + dz * dz <= (REACH - 1.0F) * (REACH - 1.0F);
	}

	/** What the block is. */
	public int at(int blockX, int above, int blockZ) {
		if (above > this.height || above < -DEPTH || !this.reaches(blockX, blockZ)) {
			return AIR;
		}
		if (this.kind == NEEDLE) {
			return above <= this.needle(blockX, blockZ) ? this.needleRock(blockX, above, blockZ) : AIR;
		}
		float nearest = 1000.0F;
		float relief = Float.NaN;
		boolean solid = false;
		for (int i = 0; i < this.blades && !solid; i++) {
			Blade b = this.blade[i];
			if (above > b.height) {
				continue;
			}
			float out = outside(b, blockX, above, blockZ);
			nearest = Math.min(nearest, out);
			if (out > 4.0F) {
				continue;
			}
			if (out < DEEP) {
				solid = true;
			} else {
				if (relief != relief) {
					relief = this.relief(blockX, above, blockZ);
				}
				solid = holds(b, out, relief, blockX, above, blockZ) && this.supported(b, blockX, above, blockZ);
			}
		}
		if (solid) {
			return this.rock(blockX, above, blockZ);
		}
		// fallen rock, heaped against the foot
		if (above < 6 && nearest < 6.0F) {
			float heap = value(this.seed + 5, blockX / 3.4F, 0.0F, blockZ / 3.4F);
			if (above <= (heap - 0.5F) * 12.0F - Math.max(0.0F, nearest) * 0.8F + (above < 0 ? 1.0F : 0.0F)) {
				return RUBBLE;
			}
		}
		return AIR;
	}

	// the top of the needle's column here: upright columns, each broken off at its own height, lower farther out
	private int needle(int blockX, int blockZ) {
		float dx = blockX + 0.5F - this.x, dz = blockZ + 0.5F - this.z;
		// a little longer one way, not quite round
		float along = dx * this.dipX + dz * this.dipZ;
		float dip = (float) Math.sqrt(this.dipX * this.dipX + this.dipZ * this.dipZ);
		float far = (float) Math.sqrt(dx * dx + dz * dz - 0.22F * along * along / (dip * dip));
		float out = far / this.radius + (value(this.seed + 45, blockX / 3.0F, 0.0F, blockZ / 3.0F) - 0.5F) * 0.16F;
		if (out >= 1.0F) {
			// steep down to the sea floor
			return -1 - Math.round((out - 1.0F) * this.radius * 5.0F + unit(hash(this.seed + 47, blockX, blockZ)) * 4.0F);
		}
		// columns one or two blocks wide
		float broken = unit(hash(this.seed + 46, floor((blockX + blockZ * 0.5F) / 2.0F), blockZ)) * 0.6F + unit(hash(this.seed + 47, blockX, blockZ)) * 0.4F;
		float top = 1.0F - (float) Math.pow(Math.max(0.0F, out), 1.3F);
		return Math.max(1, Math.round(this.height * Math.min(1.0F, top + (broken - 0.62F) * 0.34F * Math.min(1.0F, out * 3.0F))));
	}

	// one rock, a shade darker in patches near the water
	private int needleRock(int blockX, int above, int blockZ) {
		float patch = value(this.seed + 48, blockX / 3.0F, above / 8.0F, blockZ / 3.0F);
		return above <= 0 ? LOW : patch < 0.3F - above / (float) this.height * 0.3F ? LOW : patch > 0.72F ? HIGH : MIDDLE;
	}

	// blocks from the blade's faces, negative inside
	private static float outside(Blade b, int blockX, int above, int blockZ) {
		int i = above + DEPTH;
		float dx = blockX + 0.5F - b.x[i], dz = blockZ + 0.5F - b.z[i];
		float r = b.r[i];
		if (dx * dx + dz * dz > (r + 6.0F) * (r + 6.0F) * 2.2F) {
			return 100.0F;
		}
		float out = -100.0F;
		for (int f = 0; f < b.faceX.length; f++) {
			out = Math.max(out, dx * b.faceX[f] + dz * b.faceZ[f]);
		}
		out -= r;
		if (b.flat) {
			float top = b.height - 1.5F + (blockX + 0.5F - b.baseX) * b.slopeX + (blockZ + 0.5F - b.baseZ) * b.slopeZ;
			out = Math.max(out, above - top);
		}
		return out;
	}

	private static boolean holds(Blade b, float out, float relief, int blockX, int above, int blockZ) {
		int i = above + DEPTH;
		float dx = blockX + 0.5F - b.x[i], dz = blockZ + 0.5F - b.z[i];
		// the core is whole up to the point
		if (dx * dx + dz * dz < 0.6F && (!b.flat || above <= b.height - 2)) {
			return true;
		}
		// less relief where the blade is thin
		return out <= relief * Math.max(0.0F, Math.min(1.0F, (b.r[i] - 1.2F) / 4.5F));
	}

	// each block leans on its neighbour towards the blade's core, that one on the next: nothing hangs in the air
	private boolean supported(Blade b, int blockX, int above, int blockZ) {
		if (b.flat) {
			above = Math.min(above, b.height - 3);
		}
		int coreX = floor(b.x[above + DEPTH]), coreZ = floor(b.z[above + DEPTH]);
		while (blockX != coreX || blockZ != coreZ) {
			if (Math.abs(coreX - blockX) >= Math.abs(coreZ - blockZ)) {
				blockX += coreX > blockX ? 1 : -1;
			} else {
				blockZ += coreZ > blockZ ? 1 : -1;
			}
			float out = outside(b, blockX, above, blockZ);
			if (out < DEEP) {
				return true;
			}
			if (!holds(b, out, this.relief(blockX, above, blockZ), blockX, above, blockZ)) {
				return false;
			}
		}
		return true;
	}

	// how far the rock stands out of the faces here: ledges of the dipping layers, lumps, gullies, the sea's notch
	private float relief(int blockX, int above, int blockZ) {
		float layer = this.layer(blockX, above, blockZ);
		int index = floor(layer);
		float within = layer - index;
		// each layer comes out towards its upper edge and breaks off there
		float relief = (within - 0.55F) * (1.2F + 1.8F * unit(hash(this.seed + 21, index, 0))) * (this.kind == TABLE ? 0.6F : 1.0F);
		relief += (value(this.seed + 9, blockX / 6.0F, above / 7.0F, blockZ / 6.0F) - 0.5F) * (this.kind == TABLE ? 3.2F : 4.4F);
		float gully = Math.abs(value(this.seed + 13, blockX / 8.0F, above / 26.0F, blockZ / 8.0F) - 0.5F);
		if (gully < 0.07F) {
			relief -= (1.0F - gully / 0.07F) * 2.8F;
		}
		if (above >= 0 && above <= 2) {
			relief -= 1.3F;
		}
		return relief;
	}

	private float layer(int blockX, int above, int blockZ) {
		return (above + (blockX - this.x) * this.dipX + (blockZ - this.z) * this.dipZ + value(this.seed + 25, blockX / 9.0F, above / 9.0F, blockZ / 9.0F) * 2.0F) / this.layerHeight;
	}

	// dark and wet at the foot, paler upwards, the borders blurred; some layers are dark
	private int rock(int blockX, int above, int blockZ) {
		float shade = above / (float) Math.max(16, this.height) + (value(this.seed + 29, blockX / 5.0F, above / 5.0F, blockZ / 5.0F) - 0.5F) * 0.4F + (unit(hash(this.seed + above * 31, blockX, blockZ)) - 0.5F) * 0.12F;
		if (above <= 1 || shade < 0.02F) {
			return WET;
		}
		float layer = this.layer(blockX, above, blockZ);
		int index = floor(layer);
		if (layer - index < 0.3F && unit(hash(this.seed + 33, index, 1)) < 0.4F) {
			return LAYER;
		}
		return shade < 0.26F ? LOW : shade < 0.6F ? MIDDLE : HIGH;
	}

	/** Whether moss or soil takes hold here, for a block with nothing above it. */
	public boolean green(int blockX, int above, int blockZ) {
		return this.kind != NEEDLE && above > 5 && value(this.seed + 41, blockX / 6.0F, above / 6.0F, blockZ / 6.0F) > (this.kind == TABLE && above > this.height * 0.75F ? 0.1F : 0.58F);
	}

	// smooth noise in 0 to 1
	static float value(int seed, float x, float y, float z) {
		int x0 = floor(x), y0 = floor(y), z0 = floor(z);
		float fx = smooth(x - x0), fy = smooth(y - y0), fz = smooth(z - z0);
		int low = seed + y0 * 7919, high = low + 7919;
		return lerp(fy, plane(low, x0, z0, fx, fz), plane(high, x0, z0, fx, fz));
	}

	private static float plane(int seed, int x, int z, float fx, float fz) {
		return lerp(fz, lerp(fx, unit(hash(seed, x, z)), unit(hash(seed, x + 1, z))), lerp(fx, unit(hash(seed, x, z + 1)), unit(hash(seed, x + 1, z + 1))));
	}

	private static float lerp(float t, float a, float b) {
		return a + (b - a) * t;
	}

	private static float smooth(float t) {
		return t * t * (3.0F - 2.0F * t);
	}

	private static int floor(float f) {
		int i = (int) f;
		return f < i ? i - 1 : i;
	}

	static int hash(int seed, int x, int z) {
		int h = seed * 0x9E3779B9 ^ x * 0x85EBCA6B ^ z * 0xC2B2AE35;
		h = (h ^ (h >>> 16)) * 0x7FEB352D;
		h = (h ^ (h >>> 15)) * 0x846CA68B;
		return h ^ (h >>> 16);
	}

	static float unit(int hash) {
		return (hash >>> 8) / (float) (1 << 24);
	}
}
