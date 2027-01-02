package raccoonman.reterraforged.world.worldgen.sky;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReferenceArray;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.biome.Humidity;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.water.Sites;

/**
 * Groups of islands that float high above the open sea: a large one and a few small ones around it, grass and trees on top, rock
 * that runs to points below. On some there is a pond that falls over the edge into the sea. The noise step adds their rock and
 * the climate of their biome (ShapeFunction), SkyIslandsFeature pours the water.
 */
public final class SkyIslands extends Sites<SkyIslands.Group> {
	private static final int CELL = 900;
	/** All of a group is at most this far from its middle */
	public static final int REACH = 150;
	/** The climate of an island begins so many blocks above the sea: the sea's own biome is under it */
	public static final int CLIMATE = 44;
	private static final int TRIES = 4, CACHE = 1 << 8, NONE = Integer.MIN_VALUE;
	private static final float SMALLEST = 30.0F, LARGEST = 62.0F;
	// the lowest point of an island and the blocks an island may have over its middle level, trees too
	private static final int CLEAR = 52, HEADROOM = 46;

	private final Levels levels;
	private final int seed, top;
	private final float amount;
	private final AtomicReferenceArray<SkyChunk> chunks = new AtomicReferenceArray<>(CACHE);

	private SkyIslands(Levels levels, int seed, float amount, int top) {
		super(CELL, REACH);
		this.levels = levels;
		this.seed = seed;
		this.amount = amount;
		this.top = top;
	}

	/** top: of the world. Null: none, or the world is too low for them */
	@Nullable
	public static SkyIslands make(Levels levels, int seed, float amount, int top) {
		return amount > 0.0F && levels.waterY + CLEAR + LARGEST + HEADROOM < top ? new SkyIslands(levels, seed + 61_441, Math.min(1.0F, amount), top) : null;
	}

	/** What grows there, by the climate vanilla's table has for it */
	public enum Look {
		FLOWERS(Temperature.LEVEL_2, Humidity.LEVEL_0),
		BIRCHES(Temperature.LEVEL_2, Humidity.LEVEL_3),
		FOREST(Temperature.LEVEL_2, Humidity.LEVEL_2),
		JUNGLE(Temperature.LEVEL_3, Humidity.LEVEL_4),
		SNOW(Temperature.LEVEL_0, Humidity.LEVEL_3);

		public final float temperature, moisture;

		Look(Temperature temperature, Humidity moisture) {
			this.temperature = temperature.mid();
			this.moisture = moisture.mid();
		}
	}

	/** One island. way: 0 to 3, where its pond runs over the edge, -1: no pond; end: how far out its last block of water is */
	public static final class Island {
		final int x, z, y, seed, way, pond, end;
		final float radius;

		Island(int x, int z, int y, float radius, int seed, int way) {
			this.x = x;
			this.z = z;
			this.y = y;
			this.radius = radius;
			this.seed = seed;
			int pond = 0, end = 0;
			if (way >= 0) {
				pond = Math.round(radius * 0.5F);
				// where the first of the channel and its banks has no ground any more
				end = NONE;
				for (int out = pond; out < radius * 1.3F && end == NONE; out++) {
					for (int side = -2; side <= 2; side++) {
						if (this.away(this.x + along(way, out, side), this.z + along(way + 1, out, side)) >= 1.0F) {
							end = out - 1;
							break;
						}
					}
				}
				way = end - pond < 9 ? -1 : way;
			}
			this.way = way;
			this.pond = pond;
			this.end = end;
		}

		// x for the way, z for the way + 1: 0 is +x, 1 is -z, 2 is -x, 3 is +z; side is across it
		private static int along(int way, int out, int side) {
			return switch (way & 3) {
				case 0 -> out;
				case 1 -> side;
				case 2 -> -out;
				default -> -side;
			};
		}

		// 0 in the middle, 1 at the edge
		float away(int blockX, int blockZ) {
			float dx = blockX - this.x, dz = blockZ - this.z, distance = NoiseUtil.sqrt(dx * dx + dz * dz);
			if (distance > this.radius * 1.25F) {
				return 1.0F;
			}
			float wide = SeaStack.value(this.seed, blockX / 31.0F, 0.0F, blockZ / 31.0F), fine = SeaStack.value(this.seed + 1, blockX / 9.0F, 0.0F, blockZ / 9.0F);
			return distance / (this.radius * (0.66F + 0.46F * wide + 0.12F * fine));
		}

		boolean add(SkyChunk chunk, int at, int blockX, int blockZ) {
			int out = 0, side = 0;
			if (this.way >= 0) {
				int dx = blockX - this.x, dz = blockZ - this.z;
				out = switch (this.way) {
					case 0 -> dx;
					case 1 -> -dz;
					case 2 -> -dx;
					default -> dz;
				};
				side = (this.way & 1) == 0 ? dz : dx;
			}
			boolean channel = this.way >= 0 && out >= this.pond && Math.abs(side) <= 1;
			if (channel && out > this.end) {
				if (out == this.end + 1) {
					// over the edge
					chunk.fall[at] = this.y;
				}
				return false;
			}
			float away = this.away(blockX, blockZ);
			if (away >= 1.0F) {
				return false;
			}
			float in = 1.0F - away;
			// a round rim, then level ground with low hills
			float flat = Math.min(1.0F, in * 2.6F), rim = flat * (2.0F - flat);
			int high = this.y + Math.round(rim * (1.0F + 3.0F * SeaStack.value(this.seed + 2, blockX / 15.0F, 0.0F, blockZ / 15.0F) + (this.radius > 24.0F ? 9.0F : 2.0F) * SeaStack.value(this.seed + 3, blockX / 27.0F, 0.0F, blockZ / 27.0F)));
			float drip = SeaStack.value(this.seed + 4, blockX / 4.5F, 0.0F, blockZ / 4.5F), root = SeaStack.value(this.seed + 5, blockX / 14.0F, 0.0F, blockZ / 14.0F);
			int low = this.y - 2 - Math.round(this.radius * 0.8F * (float) Math.pow(in, 0.6D) * (0.12F + 0.85F * root * root + 0.22F * drip));
			int water = NONE;
			if (this.way >= 0 && out > 0) {
				float fromPond = NoiseUtil.sqrt((out - this.pond) * (out - this.pond) + side * side) + (drip - 0.5F) * 1.6F;
				boolean bank = out >= this.pond && Math.abs(side) == 2;
				if (fromPond < 7.5F || channel || bank) {
					boolean wet = fromPond < 5.5F || channel;
					// level ground around it, hollow under the water
					high = wet ? this.y - (fromPond < 3.5F ? 3 : fromPond < 5.0F ? 2 : 1) : this.y;
					low = Math.min(low, high - 4);
					water = wet ? this.y : NONE;
				} else if (fromPond < 11.0F) {
					high = Math.min(high, this.y + Math.round((fromPond - 7.5F) * 1.3F));
				}
			}
			chunk.low[at] = low;
			chunk.high[at] = high;
			chunk.water[at] = water;
			return true;
		}
	}

	public record Group(int x, int z, Look look, List<Island> islands) implements Site {
		/** The main island's middle and a level over its ground */
		public int[] place() {
			Island main = this.islands.get(0);
			return new int[] { main.x, main.y, main.z };
		}

		/** Whether water falls from it */
		public boolean hasWater() {
			return this.islands.get(0).way >= 0;
		}

		boolean isNear(int blockX, int blockZ, float reach) {
			for (Island island : this.islands) {
				if (Math.hypot(blockX - island.x, blockZ - island.z) < island.radius * 1.25F + reach) {
					return true;
				}
			}
			return false;
		}
	}

	/** What a chunk has of them: for each column the rock's lowest and highest block, the water's top block, where water falls */
	public static final class SkyChunk {
		private static final int[] EMPTY = new int[0];
		final int chunkX, chunkZ;
		/** Null: none near */
		@Nullable
		public final Group group;
		public final int[] low, high, water, fall;
		public int lowest = Integer.MAX_VALUE, highest = NONE;

		SkyChunk(int chunkX, int chunkZ, @Nullable Group group) {
			this.chunkX = chunkX;
			this.chunkZ = chunkZ;
			this.group = group;
			this.low = group == null ? EMPTY : new int[256];
			this.high = group == null ? EMPTY : new int[256];
			this.water = group == null ? EMPTY : new int[256];
			this.fall = group == null ? EMPTY : new int[256];
			java.util.Arrays.fill(this.high, NONE);
			java.util.Arrays.fill(this.water, NONE);
			java.util.Arrays.fill(this.fall, NONE);
		}

		public boolean isRock(int x, int y, int z) {
			if (y < this.lowest || y > this.highest) {
				return false;
			}
			int at = (z & 15) << 4 | x & 15;
			return y <= this.high[at] && y >= this.low[at];
		}

		/** Whether water or a fall is in the column */
		public static boolean is(int level) {
			return level != NONE;
		}
	}

	public SkyChunk at(Heightmap heightmap, int chunkX, int chunkZ) {
		int slot = (chunkX * 31 + chunkZ) & CACHE - 1;
		SkyChunk chunk = this.chunks.get(slot);
		if (chunk == null || chunk.chunkX != chunkX || chunk.chunkZ != chunkZ) {
			chunk = this.build(heightmap, chunkX, chunkZ);
			this.chunks.set(slot, chunk);
		}
		return chunk;
	}

	private SkyChunk build(Heightmap heightmap, int chunkX, int chunkZ) {
		int minX = chunkX << 4, minZ = chunkZ << 4;
		List<Group> groups = new ArrayList<>(1);
		this.around(heightmap, minX, minZ, minX + 15, minZ + 15, groups);
		// two of them do not meet: a group stays this far inside its square (find)
		groups.removeIf((group) -> !group.isNear(minX + 8, minZ + 8, 22.0F));
		if (groups.isEmpty()) {
			return new SkyChunk(chunkX, chunkZ, null);
		}
		Group group = groups.get(0);
		SkyChunk chunk = new SkyChunk(chunkX, chunkZ, group);
		for (int at = 0; at < 256; at++) {
			for (Island island : group.islands) {
				if (island.add(chunk, at, minX + (at & 15), minZ + (at >> 4))) {
					chunk.lowest = Math.min(chunk.lowest, chunk.low[at]);
					chunk.highest = Math.max(chunk.highest, chunk.high[at]);
					break;
				}
			}
		}
		return chunk;
	}

	/** The climate at a place in the air, null: the land's or the sea's own */
	@Nullable
	public Look look(Heightmap heightmap, int x, int y, int z) {
		return y < this.levels.waterY + CLIMATE ? null : this.look(heightmap, x >> 4, z >> 4);
	}

	@Nullable
	public Look look(Heightmap heightmap, int chunkX, int chunkZ) {
		Group group = this.at(heightmap, chunkX, chunkZ).group;
		return group == null ? null : group.look;
	}

	public int climateFrom() {
		return this.levels.waterY + CLIMATE;
	}

	@Override
	@Nullable
	protected Group find(Heightmap heightmap, int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount) {
			return null;
		}
		Cell cell = new Cell();
		float deep = this.levels.water(-12);
		for (int i = 0; i < TRIES; i++) {
			int margin = REACH + 24, x = cellX * CELL + margin + random.nextInt(CELL - 2 * margin), z = cellZ * CELL + margin + random.nextInt(CELL - 2 * margin);
			boolean open = true;
			for (int j = 0; j < 17 && open; j++) {
				float way = j * NoiseUtil.PI2 / 8.0F, far = j == 16 ? 0.0F : j < 8 ? 90.0F : 190.0F;
				heightmap.applyGroundColumn(cell.reset(), x + Math.round(NoiseUtil.cos(way) * far), z + Math.round(NoiseUtil.sin(way) * far));
				open = cell.terrain.isSubmerged() && cell.height < deep;
			}
			if (!open) {
				continue;
			}
			heightmap.apply(cell.reset(), x, z, true);
			Look look = cell.temperature < Temperature.LEVEL_0.max() ? Look.SNOW : cell.temperature >= Temperature.LEVEL_3.min() && random.nextInt(3) > 0 ? Look.JUNGLE : Look.values()[random.nextInt(3)];
			float radius = SMALLEST + random.nextFloat() * (LARGEST - SMALLEST);
			int y = this.levels.waterY + CLEAR + Math.round(radius * 0.8F);
			y += random.nextInt(Math.max(1, Math.min(34, this.top - HEADROOM - y)));
			List<Island> islands = new ArrayList<>(5);
			islands.add(new Island(x, z, y, radius, random.nextInt(), look != Look.SNOW && random.nextInt(5) < 3 ? random.nextInt(4) : -1));
			int wanted = 3 + random.nextInt(3);
			for (int j = 0; j < 16 && islands.size() < wanted; j++) {
				float small = 9.0F + random.nextFloat() * 12.0F, way = random.nextFloat() * NoiseUtil.PI2, far = (radius + small) * 1.28F + 5.0F + random.nextFloat() * 14.0F;
				int px = x + Math.round(NoiseUtil.cos(way) * far), pz = z + Math.round(NoiseUtil.sin(way) * far);
				// beside the others, and not under the water that falls
				boolean clear = far + small * 1.25F < REACH;
				for (Island other : islands) {
					clear &= Math.hypot(px - other.x, pz - other.z) > (small + other.radius) * 1.26F + 4.0F;
				}
				if (clear) {
					int level = Math.max(this.levels.waterY + CLEAR + Math.round(small * 0.8F), y - 26 + random.nextInt(44));
					islands.add(new Island(px, pz, Math.min(level, this.top - HEADROOM), small, random.nextInt(), -1));
				}
			}
			return new Group(x, z, look, islands);
		}
		return null;
	}
}
