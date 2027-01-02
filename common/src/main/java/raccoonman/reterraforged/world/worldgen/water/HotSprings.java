package raccoonman.reterraforged.world.worldgen.water;

import java.util.Random;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.biome.Temperature;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

/**
 * Thermal fields on the land around the volcanoes: a few pools with rings of colour around them, sinter between them and now and
 * then a vent that smokes. RocksFeature's way: every chunk builds its own part of the same field.
 */
public final class HotSprings extends Sites<HotSprings.Field> {
	private static final int CELL = 230;
	/** All of a field is at most this far from its middle */
	public static final int REACH = 34;
	// how far from the water its crust goes, and the flat rim that holds the water
	static final float CRUST = 8.0F, RIM = 2.5F;
	private static final int TRIES = 3;
	// the blocks between the lowest and the highest ground under a pool
	private static final int SLOPE = 5;
	private static final int[] NEAR = { 110, 210, 330 };

	private final Levels levels;
	private final int seed;
	private final float amount;

	private HotSprings(Levels levels, int seed, float amount) {
		super(CELL, REACH);
		this.levels = levels;
		this.seed = seed;
		this.amount = amount;
	}

	/** Null: none */
	@Nullable
	static HotSprings make(Levels levels, int seed, float amount) {
		return amount > 0.0F ? new HotSprings(levels, seed + 37_619, Math.min(1.0F, amount)) : null;
	}

	/** level: the Y of the water's top block */
	public record Pool(int x, int z, float radius, int level, int seed) {
		/** The blocks from the water's edge: negative in the pool */
		public float fromWater(int blockX, int blockZ) {
			float dx = blockX - this.x, dz = blockZ - this.z;
			return NoiseUtil.sqrt(dx * dx + dz * dz) * (0.82F + 0.36F * SeaStack.value(this.seed, blockX / 6.5F, 0.0F, blockZ / 6.5F)) - this.radius;
		}

		int bed(float fromWater) {
			return this.level - 1 - Math.round((1.0F + this.radius * 0.5F) * NoiseUtil.clamp((-fromWater - 1.5F) / this.radius * 1.5F, 0.0F, 1.0F));
		}
	}

	public static final class Field implements Site {
		private final int x, z;
		public final int seed;
		private volatile Pool[] pools;

		private Field(int x, int z, int seed) {
			this.x = x;
			this.z = z;
			this.seed = seed;
		}

		@Override
		public int x() {
			return this.x;
		}

		@Override
		public int z() {
			return this.z;
		}

		/** On the ground as the tiles have it, after the erosion: the same in every chunk */
		public Pool[] pools(GeneratorContext ctx) {
			Pool[] pools = this.pools;
			if (pools == null) {
				this.pools = pools = this.find(ctx);
			}
			return pools;
		}

		private Pool[] find(GeneratorContext ctx) {
			Random random = new Random(this.seed * 31L + 19);
			Pool[] pools = new Pool[3 + random.nextInt(4)];
			Cell cell = new Cell();
			int made = 0;
			for (int i = 0; i < 40 && made < pools.length; i++) {
				float radius = made == 0 ? 6.5F + random.nextFloat() * 4.5F : 2.2F + random.nextFloat() * random.nextFloat() * 5.0F;
				float angle = random.nextFloat() * NoiseUtil.PI2, away = made == 0 ? random.nextFloat() * 5.0F : 6.0F + random.nextFloat() * 17.0F;
				int px = Math.round(this.x + NoiseUtil.cos(angle) * away), pz = Math.round(this.z + NoiseUtil.sin(angle) * away);
				boolean free = away + radius * 1.22F + CRUST < REACH + 2.0F;
				for (int j = 0; j < made && free; j++) {
					free = Math.hypot(px - pools[j].x, pz - pools[j].z) > (radius + pools[j].radius) * 1.22F + 2.0F * RIM + 1.0F;
				}
				if (!free) {
					continue;
				}
				int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
				for (int j = 0; j < 13; j++) {
					float reach = j == 0 ? 0.0F : j < 5 ? radius * 0.6F : radius * 1.15F + RIM, way = j * NoiseUtil.PI2 / (j < 5 ? 4.0F : 8.0F);
					int ground = Waterfalls.ground(ctx, cell, px + NoiseUtil.cos(way) * reach, pz + NoiseUtil.sin(way) * reach);
					low = Math.min(low, ground);
					high = Math.max(high, ground);
				}
				if (high - low <= SLOPE && low > ctx.levels.waterY + 1) {
					pools[made++] = new Pool(px, pz, radius, low, random.nextInt());
				}
			}
			return java.util.Arrays.copyOf(pools, made);
		}
	}

	@Override
	@Nullable
	protected Field find(Heightmap heightmap, int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount) {
			return null;
		}
		Cell cell = new Cell();
		for (int i = 0; i < TRIES; i++) {
			int x = cellX * CELL + random.nextInt(CELL), z = cellZ * CELL + random.nextInt(CELL);
			if (!this.isLand(heightmap, cell, x, z) || !this.isNearVolcano(heightmap, cell, x, z)) {
				continue;
			}
			float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
			boolean fits = true;
			for (int j = 0; j < 8 && fits; j++) {
				fits = this.isLand(heightmap, cell, x + Math.round(NoiseUtil.cos(j * NoiseUtil.PI2 / 8.0F) * 24.0F), z + Math.round(NoiseUtil.sin(j * NoiseUtil.PI2 / 8.0F) * 24.0F));
				low = Math.min(low, cell.height);
				high = Math.max(high, cell.height);
			}
			if (!fits || high - low > 16.0F * this.levels.unit) {
				continue;
			}
			heightmap.applyColumn(cell.reset(), x, z, true);
			// they would freeze
			if (cell.temperature >= Temperature.LEVEL_1.min()) {
				return new Field(x, z, random.nextInt());
			}
		}
		return null;
	}

	private boolean isLand(Heightmap heightmap, Cell cell, int x, int z) {
		heightmap.applyGroundColumn(cell.reset(), x, z);
		return cell.height > this.levels.water(3) && !cell.terrain.isRiver() && !cell.terrain.isLake() && !cell.terrain.isWetland() && cell.riverMask > 0.3F
			&& (!cell.terrain.isVolcano() || cell.height < this.levels.water(40));
	}

	private boolean isNearVolcano(Heightmap heightmap, Cell cell, int x, int z) {
		for (int far : NEAR) {
			for (int i = 0; i < 8; i++) {
				float angle = (i + far * 0.01F) * NoiseUtil.PI2 / 8.0F;
				heightmap.applyGroundColumn(cell.reset(), x + Math.round(NoiseUtil.cos(angle) * far), z + Math.round(NoiseUtil.sin(angle) * far));
				if (cell.terrain.isVolcano() && cell.height > this.levels.water(20)) {
					return true;
				}
			}
		}
		return false;
	}
}
