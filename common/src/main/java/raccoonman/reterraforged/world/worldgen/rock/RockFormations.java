package raccoonman.reterraforged.world.worldgen.rock;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Oases;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

/**
 * Where the rock formations stand that are blocks on the ground, not ground (RockShape): land arches, jungle pillars, rock
 * spires, mushroom rocks, spires of ice. Each kind has a grid of its own with at most one formation to a square, which has all of it, from the
 * seed and the terrain alone: every chunk builds its own part of the same formation (RocksFeature).
 */
public final class RockFormations {
	public enum Kind {
		// cell: blocks a side of a square; fields: the share of the blocks of 4 x 4 squares that have any at an amount of 1;
		// share: of the squares in those; slope: the most blocks between the lowest and the highest ground under one
		ARCH(300, 1.0F, 0.85F, 14),
		PILLARS(84, 0.6F, 0.9F, 20),
		SPIRES(150, 0.5F, 0.75F, 26),
		MUSHROOMS(110, 0.45F, 0.75F, 9),
		ICE(130, 0.4F, 0.7F, 16);

		public final int cell;
		private final float fields, share;
		private final int slope;

		Kind(int cell, float fields, float share, int slope) {
			this.cell = cell;
			this.fields = fields;
			this.share = share;
			this.slope = slope;
		}
	}

	private static final int TRIES = 6, MAX_SITES = 1 << 14;
	// the wind turns slowly over the land
	private static final float WIND = 1800.0F;

	/** One formation: its place; the shape is made when its first chunk is */
	public static final class Site {
		public final Kind kind;
		public final int x, z, seed;
		// the climate's temperature, for the rock
		public final boolean warm;
		private final float wind;
		private volatile RockShape shape;

		private Site(Kind kind, int x, int z, int seed, boolean warm, float wind) {
			this.kind = kind;
			this.x = x;
			this.z = z;
			this.seed = seed;
			this.warm = warm;
			this.wind = wind;
		}

		/** On the ground as the tiles have it, after the erosion and the dunes: the same in every chunk */
		public RockShape shape(GeneratorContext ctx) {
			RockShape shape = this.shape;
			if (shape == null) {
				Cell cell = new Cell();
				RockShape.Ground ground = (x, z) -> {
					ctx.lookup.applyCell(cell.reset(), NoiseUtil.floor(x), NoiseUtil.floor(z), true, false);
					return ctx.levels.scale(cell.height) + 1;
				};
				this.shape = shape = switch (this.kind) {
					case ARCH -> RockShape.arch(this.x, this.z, this.seed, ground);
					case PILLARS -> RockShape.pillars(this.x, this.z, this.seed, ground);
					case SPIRES -> RockShape.spires(this.x, this.z, this.seed, this.wind, ground);
					case MUSHROOMS -> RockShape.mushrooms(this.x, this.z, this.seed, ground);
					case ICE -> RockShape.ice(this.x, this.z, this.seed, ground);
				};
			}
			return shape;
		}
	}

	private final Levels levels;
	private final int seed;
	private final float[] amounts;
	private final ConcurrentHashMap<Long, Optional<Site>>[] sites;

	@SuppressWarnings("unchecked")
	private RockFormations(Levels levels, int seed, float... amounts) {
		this.levels = levels;
		this.seed = seed;
		this.amounts = amounts;
		this.sites = new ConcurrentHashMap[amounts.length];
		for (int i = 0; i < amounts.length; i++) {
			this.sites[i] = new ConcurrentHashMap<>();
		}
	}

	/** Null: none */
	@Nullable
	static RockFormations make(Levels levels, int seed, MiscellaneousSettings settings) {
		return settings.landArches > 0.0F || settings.junglePillars > 0.0F || settings.rockSpires > 0.0F || settings.mushroomRocks > 0.0F || settings.iceSpires > 0.0F
			? new RockFormations(levels, seed + 27_011, settings.landArches, settings.junglePillars, settings.rockSpires, settings.mushroomRocks, settings.iceSpires) : null;
	}

	/** Adds the formations that can reach into the square of blocks */
	public void around(Heightmap heightmap, int minX, int minZ, int maxX, int maxZ, List<Site> found) {
		for (Kind kind : Kind.values()) {
			if (this.amounts[kind.ordinal()] <= 0.0F) {
				continue;
			}
			// a formation is all in its square
			for (int cellX = Math.floorDiv(minX, kind.cell); cellX <= Math.floorDiv(maxX, kind.cell); cellX++) {
				for (int cellZ = Math.floorDiv(minZ, kind.cell); cellZ <= Math.floorDiv(maxZ, kind.cell); cellZ++) {
					Site site = this.at(heightmap, kind, cellX, cellZ);
					if (site != null && site.x + RockShape.REACH >= minX && site.x - RockShape.REACH <= maxX && site.z + RockShape.REACH >= minZ && site.z - RockShape.REACH <= maxZ) {
						found.add(site);
					}
				}
			}
		}
	}

	/** The one of a square, null: none */
	@Nullable
	private Site at(Heightmap heightmap, Kind kind, int cellX, int cellZ) {
		ConcurrentHashMap<Long, Optional<Site>> sites = this.sites[kind.ordinal()];
		long key = (long) cellX << 32 | cellZ & 0xFFFFFFFFL;
		Optional<Site> site = sites.get(key);
		if (site == null) {
			site = Optional.ofNullable(this.find(heightmap, kind, cellX, cellZ));
			// a server that runs for long: emptied when full, what is needed again is worked out again, the same
			if (sites.size() >= MAX_SITES) {
				sites.clear();
			}
			Optional<Site> other = sites.putIfAbsent(key, site);
			site = other == null ? site : other;
		}
		return site.orElse(null);
	}

	/** The nearest one within the radius */
	@Nullable
	public Site nearest(Heightmap heightmap, Kind kind, int x, int z, int radius, BooleanSupplier stopped) {
		Site best = null;
		double nearest = radius;
		int cellX = Math.floorDiv(x, kind.cell), cellZ = Math.floorDiv(z, kind.cell);
		for (int ring = 0; ring <= radius / kind.cell + 1 && (ring - 1) * kind.cell <= nearest && !stopped.getAsBoolean(); ring++) {
			for (int j = -ring; j <= ring; j++) for (int i = -ring; i <= ring; i += Math.abs(j) == ring ? 1 : Math.max(1, 2 * ring)) {
				Site site = this.at(heightmap, kind, cellX + i, cellZ + j);
				double distance = site == null ? Double.MAX_VALUE : Math.hypot(site.x - x, site.z - z);
				if (distance < nearest) {
					nearest = distance;
					best = site;
				}
			}
		}
		return best;
	}

	@Nullable
	private Site find(Heightmap heightmap, Kind kind, int cellX, int cellZ) {
		int own = this.seed + kind.ordinal() * 101;
		// most of them come in fields
		if (SeaStack.unit(SeaStack.hash(own, cellX >> 2, cellZ >> 2)) >= kind.fields * (kind.fields < 1.0F ? Math.min(1.0F, this.amounts[kind.ordinal()]) : 1.0F)) {
			return null;
		}
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + own);
		random.nextInt();
		if (random.nextFloat() >= kind.share * (kind.fields < 1.0F ? 1.0F : Math.min(1.0F, this.amounts[kind.ordinal()]))) {
			return null;
		}
		float free = kind.cell - 2.0F * RockShape.REACH - 2.0F;
		Cell cell = new Cell();
		for (int i = 0; i < TRIES; i++) {
			int x = Math.round(cellX * kind.cell + RockShape.REACH + 1.0F + random.nextFloat() * free), z = Math.round(cellZ * kind.cell + RockShape.REACH + 1.0F + random.nextFloat() * free);
			heightmap.applyColumn(cell.reset(), x, z, true);
			if (!fits(kind, cell)) {
				// a small square has one climate
				if (kind.cell < 120 && i > 0) {
					return null;
				}
				continue;
			}
			boolean warm = cell.temperature >= Temperature.LEVEL_3.min();
			if (this.stands(heightmap, kind, cell, x, z)) {
				float wind = SeaStack.value(this.seed + 9, x / WIND, 0.0F, z / WIND) * 2.0F * NoiseUtil.PI2;
				return new Site(kind, x, z, random.nextInt(), warm, wind);
			}
		}
		return null;
	}

	private static boolean fits(Kind kind, Cell cell) {
		BiomeType biome = cell.biome;
		return switch (kind) {
			case ARCH, MUSHROOMS -> biome == BiomeType.DESERT && cell.temperature >= Temperature.LEVEL_4.min();
			case PILLARS -> biome == BiomeType.TROPICAL_RAINFOREST;
			case SPIRES -> biome == BiomeType.SAVANNA || biome == BiomeType.STEPPE || biome == BiomeType.COLD_STEPPE || biome == BiomeType.TUNDRA;
			// where it snows: the cold of the tundra, not its warmer part
			case ICE -> biome == BiomeType.TUNDRA && cell.temperature < Temperature.LEVEL_0.max();
		};
	}

	// dry ground that is not too steep, all around the place
	private boolean stands(Heightmap heightmap, Kind kind, Cell cell, int x, int z) {
		float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
		for (int i = 0; i < 13; i++) {
			float angle = i * NoiseUtil.PI2 / 6.0F, reach = i == 0 ? 0.0F : i < 7 ? RockShape.REACH * 0.45F : RockShape.REACH * 0.9F;
			heightmap.applyGroundColumn(cell.reset(), x + Math.round(NoiseUtil.cos(angle) * reach), z + Math.round(NoiseUtil.sin(angle) * reach));
			if (cell.height < this.levels.water(3) || cell.terrain.isRiver() || cell.terrain.isLake() || cell.terrain.isWetland() || cell.terrain.isVolcano() || cell.riverMask < 0.45F) {
				return false;
			}
			low = Math.min(low, cell.height);
			high = Math.max(high, cell.height);
			if (high - low > kind.slope * this.levels.unit) {
				return false;
			}
		}
		return !nearOasis(heightmap, x, z, RockShape.REACH);
	}

	static boolean nearOasis(Heightmap heightmap, int x, int z, float reach) {
		if (heightmap.oases() == null) {
			return false;
		}
		reach += Oases.REACH;
		for (int i = 0; i < 4; i++) {
			Oases.Oasis oasis = heightmap.oases().at(heightmap, x + ((i & 1) * 2 - 1) * reach, z + ((i >> 1) * 2 - 1) * reach);
			if (oasis != null && Math.hypot(oasis.x() - x, oasis.z() - z) < reach) {
				return true;
			}
		}
		return false;
	}
}
