package raccoonman.reterraforged.world.worldgen.underground;

import java.util.Random;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.water.Sites;

/** Halls as wide as a valley deep under the land, with pillars, a lake on the lowest ground and a vault that is out of sight. */
public final class Caverns extends Sites<Caverns.Cavern> {
	private static final int CELL = 448;
	/** All of a hall is at most this far from its middle */
	public static final int REACH = 92;
	private static final int LOWEST = 28, HIGHEST = 56, TRIES = 3;
	// squares with one pillar each
	private static final int PILLARS = 29;
	// how far below the middle level of the floor its hollows go
	private static final int HOLLOW = 7;

	private final Levels levels;
	private final int seed;
	private final float amount;
	// the lowest floor and how much rock has to be over the vault
	private final int bottom, roof;

	private Caverns(Levels levels, int seed, float amount, int bottom, int roof) {
		super(CELL, REACH);
		this.levels = levels;
		this.seed = seed;
		this.amount = amount;
		this.bottom = bottom;
		this.roof = roof;
	}

	/** Null: none, or the world is too shallow for them */
	@Nullable
	static Caverns make(Levels levels, int seed, float amount, int bottom, int roof) {
		return amount > 0.0F && levels.waterY - 24 - bottom >= LOWEST ? new Caverns(levels, seed, Math.min(1.0F, amount), bottom, roof) : null;
	}

	/** floor: the middle level of the ground in it; lake: the y of the water's top block */
	public record Cavern(int x, int z, float radius, int floor, int height, int seed, Look look) implements Site {
		public int lake() {
			return this.floor - 2;
		}

		boolean isNear(int blockX, int y, int blockZ, int reach) {
			return y > this.floor - HOLLOW - reach && y < this.floor + this.height + reach && Math.hypot(blockX - this.x, blockZ - this.z) < this.radius * 1.2F + reach;
		}

		boolean column(Column column, int blockX, int blockZ) {
			float dx = blockX - this.x, dz = blockZ - this.z;
			float away = NoiseUtil.sqrt(dx * dx + dz * dz) / (this.radius * (0.74F + 0.46F * SeaStack.value(this.seed, blockX / 38.0F, 0.0F, blockZ / 38.0F)));
			if (away >= 1.0F) {
				return false;
			}
			float vault = NoiseUtil.sqrt(1.0F - away * away * away);
			float high = this.height * vault * (0.78F + 0.32F * SeaStack.value(this.seed + 1, blockX / 21.0F, 0.0F, blockZ / 21.0F));
			float low = (SeaStack.value(this.seed + 2, blockX / 27.0F, 0.0F, blockZ / 27.0F) - 0.5F) * 2.0F * HOLLOW * (1.0F - away * away) + 0.35F * this.height * away * away * away * away;
			// stone that hangs from the vault and stands on the floor
			float drip = SeaStack.value(this.seed + 3, blockX / 3.3F, 0.0F, blockZ / 3.3F), stump = SeaStack.value(this.seed + 4, blockX / 3.6F, 0.0F, blockZ / 3.6F);
			high -= drip > 0.72F ? (drip - 0.72F) * (drip - 0.72F) * 7.0F * this.height : 0.0F;
			low += stump > 0.76F ? (stump - 0.76F) * (stump - 0.76F) * 4.0F * this.height : 0.0F;
			float pillar = this.pillar(blockX, blockZ);
			if (pillar <= 0.0F) {
				return false;
			}
			float foot = Math.max(0.0F, 9.0F / (pillar + 0.8F) - 1.1F);
			return column.set(this.floor + Math.round(low + foot), this.floor + Math.round(high - foot * 1.3F), this.lake(), false);
		}

		/** A place to stand near the middle, out of the lake */
		public int[] place() {
			Column column = new Column();
			for (int i = 0; i < 400; i++) {
				float way = i * 2.4F, far = NoiseUtil.sqrt(i) * 2.5F;
				int px = this.x + Math.round(NoiseUtil.cos(way) * far), pz = this.z + Math.round(NoiseUtil.sin(way) * far);
				if (this.column(column, px, pz) && column.low > this.lake() && column.high > column.low + 6) {
					return new int[] { px, column.low, pz };
				}
			}
			return new int[] { this.x, this.floor, this.z };
		}

		// the blocks to the nearest pillar; not above 0: in it
		private float pillar(int blockX, int blockZ) {
			int cellX = Math.floorDiv(blockX, PILLARS), cellZ = Math.floorDiv(blockZ, PILLARS);
			float nearest = PILLARS;
			for (int i = 0; i < 9; i++) {
				int px = cellX + i % 3 - 1, pz = cellZ + i / 3 - 1, hash = SeaStack.hash(this.seed + 5, px, pz);
				if ((hash & 7) > 4) {
					continue;
				}
				float dx = blockX - (px + 0.15F + 0.7F * (hash >>> 3 & 255) / 255.0F) * PILLARS, dz = blockZ - (pz + 0.15F + 0.7F * (hash >>> 11 & 255) / 255.0F) * PILLARS;
				nearest = Math.min(nearest, NoiseUtil.sqrt(dx * dx + dz * dz) - 1.8F - 3.0F * (hash >>> 19 & 255) / 255.0F);
			}
			return nearest;
		}
	}

	public enum Look {
		STONE, GREEN, CRYSTAL
	}

	@Override
	@Nullable
	protected Cavern find(Heightmap heightmap, int cellX, int cellZ) {
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + this.seed);
		random.nextInt();
		if (random.nextFloat() >= this.amount) {
			return null;
		}
		Cell cell = new Cell();
		for (int i = 0; i < TRIES; i++) {
			int x = cellX * CELL + random.nextInt(CELL), z = cellZ * CELL + random.nextInt(CELL);
			float radius = 42.0F + random.nextFloat() * 33.0F;
			float ground = Float.MAX_VALUE;
			for (int j = 0; j < 17 && ground > this.levels.water(3); j++) {
				float way = j * NoiseUtil.PI2 / 8.0F, far = j == 16 ? 0.0F : j < 8 ? radius : radius + 52.0F;
				heightmap.applyGroundColumn(cell.reset(), x + Math.round(NoiseUtil.cos(way) * far), z + Math.round(NoiseUtil.sin(way) * far));
				// a river's water would come in through the ground
				ground = cell.terrain.isLake() || cell.terrain.isSubmerged() ? 0.0F : Math.min(ground, cell.height);
			}
			if (ground <= this.levels.water(3)) {
				continue;
			}
			int top = Math.min(this.levels.scale(ground) - this.roof, this.levels.waterY - 24), room = top - this.bottom - HOLLOW;
			if (room < LOWEST) {
				continue;
			}
			int height = Math.min(room, LOWEST + random.nextInt(HIGHEST - LOWEST + 1));
			return new Cavern(x, z, radius, this.bottom + HOLLOW + random.nextInt(room - height + 1), height, random.nextInt(), Look.values()[random.nextInt(3)]);
		}
		return null;
	}
}
