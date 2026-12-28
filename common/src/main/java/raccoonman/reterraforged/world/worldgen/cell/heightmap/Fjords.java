package raccoonman.reterraforged.world.worldgen.cell.heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.biome.Erosion;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.climate.Climate;
import raccoonman.reterraforged.world.worldgen.cell.continent.Continent;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

/**
 * Fjords (#69): deep, narrow arms of the sea between steep mountains on the cold coasts, before the rivers, which may end
 * in one. The world is a grid with at most one fjord to a cell: from the cell's place down or up the continent's edge
 * value to the shore, and from there inland. What reaches an area of 256 blocks is worked out once and kept.
 */
public final class Fjords {
	private static final int CELL = 640, AREA_BITS = 8, AREA = 1 << AREA_BITS;
	private static final float STEP = 24.0F;
	private static final int MIN_LENGTH = 320, MAX_LENGTH = 1150;
	// how far a fjord goes on out in the sea, the width of its sides and of the land that slopes down behind them
	private static final float OUT = 150.0F, SIDE = 105.0F, BACK = 190.0F;
	// how far out the water before a fjord still counts as its own (near)
	private static final float MOUTH = 60.0F;
	private static final float WIDEST = 40.0F, BEND = 95.0F;
	private static final int REACH = (int) (MAX_LENGTH + OUT + SIDE + BACK + BEND) / CELL + 1;

	// a server that runs for long: the maps are emptied when full (an area is 256 blocks), what is needed again is worked out
	// again, the same
	private static final int MAX_SITES = 1 << 13, MAX_AREAS = 1 << 14;

	private final Continent continent;
	private final Climate climate;
	private final int seed;
	private final float amount, shore;
	private final float water, unit;
	private final Noise ridges, crags, ragged;
	private final ConcurrentHashMap<Long, Optional<Fjord[]>> sites = new ConcurrentHashMap<>();
	private final ConcurrentHashMap<Long, Fjord[]> areas = new ConcurrentHashMap<>();
	private static final Fjord[] NONE = new Fjord[0];

	private Fjords(Continent continent, Climate climate, Levels levels, int seed, float amount, float shore) {
		this.continent = continent;
		this.climate = climate;
		this.seed = seed;
		this.amount = amount;
		this.shore = shore;
		this.water = levels.water;
		this.unit = levels.unit;
		this.ridges = Noises.simplex(seed + 1, 220, 2);
		this.crags = Noises.simplex(seed + 2, 130, 3);
		this.ragged = Noises.simplex(seed + 3, 48, 2);
	}

	@Nullable
	public static Fjords make(Continent continent, Climate climate, Levels levels, int seed, float amount, float shore) {
		return amount > 0.0F ? new Fjords(continent, climate, levels, seed + 6931, Math.min(amount, 1.0F), shore) : null;
	}

	public void apply(Cell cell, float x, float z) {
		Fjord[] fjords = this.around(NoiseUtil.floor(x) >> AREA_BITS, NoiseUtil.floor(z) >> AREA_BITS);
		if (fjords.length == 0) {
			return;
		}
		// the mountains of all of them first: an arm is not filled up by the sides of the next one
		float before = cell.height, land = 0.0F, weights = 0.0F, floor = Float.MAX_VALUE;
		float sides = 0.0F, mouth = Float.MAX_VALUE, open = 0.0F;
		float width = 0.85F + this.ragged.compute(x, z, 0) * 0.3F;
		float top = -1.0F;
		for (Fjord fjord : fjords) {
			float dx = x - fjord.x, dz = z - fjord.z;
			float along = dx * fjord.dirX + dz * fjord.dirZ;
			if (along < -fjord.out || along > fjord.length + SIDE + BACK) {
				continue;
			}
			float across = fjord.across(along, dz * fjord.dirX - dx * fjord.dirZ);
			if (across > WIDEST * 2.5F + SIDE + BACK) {
				continue;
			}
			// narrower and narrower to its head; wider and shallower out in the sea
			float half = fjord.half * width * (1.0F - 0.35F * NoiseUtil.clamp(along / fjord.length, 0.0F, 1.0F)) * fade((fjord.length - along) / 110.0F);
			if (along < 0.0F) {
				half *= 1.0F - along / fjord.out;
			}
			float beside = along > fjord.length ? NoiseUtil.sqrt(across * across + (along - fjord.length) * (along - fjord.length)) : across - half;
			if (beside < 0.0F) {
				float u = across / half;
				u *= u;
				// steep below the water too, a flat floor; less deep at the mouth (the sill) and at the head
				float depth = fjord.depth * (0.55F + 0.45F * fade(along / (fjord.length * 0.35F))) * (1.0F - 0.6F * fade((along - fjord.length * 0.7F) / (fjord.length * 0.3F)));
				if (along < 0.0F) {
					depth *= 1.0F - fade(-along / fjord.out);
				}
				float bottom = this.water - (2.0F + depth * (1.0F - u * u)) * this.unit;
				if (along >= 0.0F) {
					floor = Math.min(floor, bottom);
				} else if (bottom < mouth) {
					mouth = bottom;
					open = fade(-along / fjord.out);
				}
				// the land it is cut into, for the ground around the other fjords
				beside = 0.0F;
			}
			float here = fade((along + 30.0F) / 170.0F);
			if (here <= 0.0F || beside >= SIDE + BACK) {
				continue;
			}
			if (top < 0.0F) {
				top = (0.55F + this.ridges.compute(x, z, 0) * 0.55F + (1.0F - Math.abs(this.crags.compute(x, z, 0) * 2.0F - 1.0F)) * 0.45F) * this.unit;
			}
			// a cliff at the water, then less and less steep up to the ridge
			float t = Math.min(1.0F, beside / SIDE);
			float rise = 1.0F - (1.0F - t) * (1.0F - t);
			float height = this.water + 1.5F * this.unit + fjord.height * top * rise;
			float high = Math.max(before, height);
			float mask = beside < SIDE ? here : here * (1.0F - fade((beside - SIDE) / BACK));
			float side = NoiseUtil.lerp(before, beside < SIDE ? NoiseUtil.lerp(height, high, fade(t)) : high, mask);
			// between two of them the nearer water counts more
			float weight = mask / (beside + 6.0F);
			land += side * weight;
			weights += weight;
			sides = Math.max(sides, mask);
		}
		float ground = weights > 0.0F ? land / weights : before;
		if (mouth < Float.MAX_VALUE) {
			// out of the mouth the sea floor, or the land where the shore is not there after all, comes up slowly
			floor = Math.min(floor, ground > mouth ? NoiseUtil.lerp(mouth, ground, open) : ground);
		}
		if (floor < ground) {
			cell.height = floor;
			if (floor < this.water && !cell.terrain.isShallowOcean() && !cell.terrain.isDeepOcean()) {
				// the biomes of the sea (CellSampler.CONTINENT)
				cell.terrain = TerrainType.SHALLOW_OCEAN;
			}
			if (floor < this.water) {
				return;
			}
			ground = floor;
		}
		if (weights <= 0.0F) {
			return;
		}
		cell.height = ground;
		if (sides > 0.35F && ground > this.water + 4.0F * this.unit && !cell.terrain.isVolcano()) {
			cell.terrain = TerrainType.MOUNTAINS_1;
			cell.erosion = Erosion.LEVEL_1.mid();
		}
	}

	/** Whether the place is in a fjord, from the sea before its mouth to its head, or closer than this to its water: no open sea (#75) */
	public boolean near(float x, float z, float distance) {
		for (Fjord fjord : this.around(NoiseUtil.floor(x) >> AREA_BITS, NoiseUtil.floor(z) >> AREA_BITS)) {
			float dx = x - fjord.x, dz = z - fjord.z;
			float along = dx * fjord.dirX + dz * fjord.dirZ;
			if (along > -MOUTH - distance && along < fjord.length + distance && fjord.across(along, dz * fjord.dirX - dx * fjord.dirZ) < fjord.half * 1.15F + distance) {
				return true;
			}
		}
		return false;
	}

	private static <T> void put(ConcurrentHashMap<Long, T> map, int max, long key, T value) {
		if (map.size() >= max) {
			map.clear();
		}
		map.put(key, value);
	}

	private Fjord[] around(int areaX, int areaZ) {
		long key = key(areaX, areaZ);
		Fjord[] fjords = this.areas.get(key);
		if (fjords == null) {
			// not computeIfAbsent: the sites below are asked of the same thread's continent caches; twice is harmless
			fjords = this.find(areaX, areaZ);
			put(this.areas, MAX_AREAS, key, fjords);
		}
		return fjords;
	}

	private Fjord[] find(int areaX, int areaZ) {
		float minX = (float) areaX * AREA, minZ = (float) areaZ * AREA;
		int cellX = NoiseUtil.floor((minX + AREA / 2) / CELL), cellZ = NoiseUtil.floor((minZ + AREA / 2) / CELL);
		List<Fjord> found = null;
		for (int cz = cellZ - REACH; cz <= cellZ + REACH; cz++) {
			for (int cx = cellX - REACH; cx <= cellX + REACH; cx++) {
				Fjord[] site = this.site(cx, cz);
				for (Fjord fjord : site) {
					if (fjord.reaches(minX, minZ)) {
						if (found == null) {
							found = new ArrayList<>();
						}
						found.add(fjord);
					}
				}
			}
		}
		return found == null ? NONE : found.toArray(Fjord[]::new);
	}

	private Fjord[] site(int cellX, int cellZ) {
		long key = key(cellX, cellZ);
		Optional<Fjord[]> site = this.sites.get(key);
		if (site == null) {
			site = Optional.ofNullable(this.make(cellX, cellZ));
			put(this.sites, MAX_SITES, key, site);
		}
		return site.orElse(NONE);
	}

	@Nullable
	private Fjord[] make(int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount) {
			return null;
		}
		float x = (cellX + 0.15F + random.nextFloat() * 0.7F) * CELL, z = (cellZ + 0.15F + random.nextFloat() * 0.7F) * CELL;
		boolean sea = this.isSea(x, z);
		float[] inland = new float[2];
		boolean found = false;
		for (int i = 0; i < 28 && !found; i++) {
			if (!this.inland(x, z, inland)) {
				return null;
			}
			float step = sea ? STEP : -STEP;
			x += inland[0] * step;
			z += inland[1] * step;
			found = this.isSea(x, z) != sea;
		}
		if (!found || !this.inland(x, z, inland) || !this.isCold(x, z)) {
			return null;
		}
		float angle = (float) Math.atan2(inland[1], inland[0]) + (random.nextFloat() - 0.5F) * 1.1F;
		float dirX = NoiseUtil.cos(angle), dirZ = NoiseUtil.sin(angle);
		float wanted = MIN_LENGTH + random.nextFloat() * (MAX_LENGTH - MIN_LENGTH), length = 60.0F;
		// to the middle of the land at most: another may come from the other side
		while (length < wanted * 2.0F && !this.isSea(x + dirX * length, z + dirZ * length)) {
			length += STEP * 2.0F;
		}
		length = Math.min(wanted, length * 0.5F);
		if (length < MIN_LENGTH || !this.isCold(x + dirX * length * 0.6F, z + dirZ * length * 0.6F)) {
			return null;
		}
		Fjord main = new Fjord(x, z, dirX, dirZ, length, 20.0F + random.nextFloat() * 14.0F, 24.0F + random.nextFloat() * 22.0F, 62.0F + random.nextFloat() * 50.0F, OUT, random);
		if (length < 600.0F || random.nextFloat() < 0.4F) {
			return new Fjord[] { main };
		}
		// an arm to one side
		float from = length * (0.35F + random.nextFloat() * 0.25F), off = main.offset(from);
		float turn = angle + (random.nextBoolean() ? 1.0F : -1.0F) * (0.7F + random.nextFloat() * 0.4F);
		Fjord arm = new Fjord(x + dirX * from - dirZ * off, z + dirZ * from + dirX * off, NoiseUtil.cos(turn), NoiseUtil.sin(turn), length * (0.35F + random.nextFloat() * 0.2F), main.half * 0.75F, main.depth * 0.7F, main.height * 0.9F, main.half * 0.5F, random);
		if (this.isSea(arm.x + arm.dirX * (arm.length + 150.0F), arm.z + arm.dirZ * (arm.length + 150.0F))) {
			return new Fjord[] { main };
		}
		return new Fjord[] { main, arm };
	}

	private boolean isSea(float x, float z) {
		return this.continent.getEdgeValue(x, z) < this.shore;
	}

	private boolean isCold(float x, float z) {
		Cell cell = new Cell();
		this.continent.apply(cell, x, z);
		this.climate.biomeNoise().apply(cell, x, z, x, z);
		return cell.temperature < Temperature.LEVEL_1.max();
	}

	// the way the land rises out of the sea, over 100 blocks to each side; false out at sea, where it is the same all around
	private boolean inland(float x, float z, float[] out) {
		float dx = this.continent.getEdgeValue(x + 100.0F, z) - this.continent.getEdgeValue(x - 100.0F, z);
		float dz = this.continent.getEdgeValue(x, z + 100.0F) - this.continent.getEdgeValue(x, z - 100.0F);
		float length = NoiseUtil.sqrt(dx * dx + dz * dz);
		if (!(length > 1.0E-4F)) {
			return false;
		}
		out[0] = dx / length;
		out[1] = dz / length;
		return true;
	}

	private static float fade(float value) {
		float t = NoiseUtil.clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	private static final class Fjord {
		private final float x, z, dirX, dirZ, length, half, depth, height, out;
		private final float bend, wave, phase, bend2, wave2, phase2;

		private Fjord(float x, float z, float dirX, float dirZ, float length, float half, float depth, float height, float out, Random random) {
			this.x = x;
			this.z = z;
			this.dirX = dirX;
			this.dirZ = dirZ;
			this.length = length;
			this.half = half;
			this.depth = depth;
			this.height = height;
			this.out = out;
			this.bend = 30.0F + random.nextFloat() * 35.0F;
			this.wave = 1.0F / (95.0F + random.nextFloat() * 60.0F);
			this.phase = random.nextFloat() * NoiseUtil.PI2;
			this.bend2 = 8.0F + random.nextFloat() * 10.0F;
			this.wave2 = 1.0F / (36.0F + random.nextFloat() * 16.0F);
			this.phase2 = random.nextFloat() * NoiseUtil.PI2;
		}

		// how far its middle is from the straight line; 0 at the mouth, so an arm starts where it leaves the fjord
		private float offset(float along) {
			float start = fade(along / 160.0F);
			return start == 0.0F ? 0.0F : start * (this.bend * NoiseUtil.sin(along * this.wave + this.phase) + this.bend2 * NoiseUtil.sin(along * this.wave2 + this.phase2));
		}

		// the distance to its middle, about: across the way it runs there
		private float across(float along, float beside) {
			float offset = this.offset(along), slope = (this.offset(along + 4.0F) - offset) / 4.0F;
			return Math.abs(beside - offset) / NoiseUtil.sqrt(1.0F + slope * slope);
		}

		private boolean reaches(float minX, float minZ) {
			float middleX = minX + AREA / 2 - this.x, middleZ = minZ + AREA / 2 - this.z;
			float along = middleX * this.dirX + middleZ * this.dirZ, across = Math.abs(middleZ * this.dirX - middleX * this.dirZ);
			float half = AREA * 0.7072F;
			return along > -this.out - half && along < this.length + SIDE + BACK + half && across < (WIDEST + SIDE + BACK) * 1.5F + BEND + half;
		}
	}
}
