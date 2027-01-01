package raccoonman.reterraforged.world.worldgen.feature;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import raccoonman.reterraforged.world.worldgen.feature.BouldersFeature.Config;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.chunk.ChunkGenerator;
import raccoonman.reterraforged.world.worldgen.feature.util.PlaceContext;

/**
 * Boulders and scree, once for each chunk before its plants: rocks that came down lie at the foot of steep slopes, big near
 * the wall and small farther out with gravel between them, and now and then a group of boulders lies in open land. They are
 * of the rock under the ground there, lopsided with flat faces, stairs and slabs along the edges, and sunk into the ground.
 */
public record BouldersFeature(Config config) implements Feature {
	public static final MapCodec<BouldersFeature> CODEC = Config.CODEC.fieldOf("config").xmap(BouldersFeature::new, BouldersFeature::config);
	/** The places of the last big ones, for the self test's commands. */
	public static final List<BlockPos> PLACED = Boolean.getBoolean("rtf.selftest") ? Collections.synchronizedList(new ArrayList<>()) : null;
	public static final List<BlockPos> SCREE = PLACED != null ? Collections.synchronizedList(new ArrayList<>()) : null;
	// the share of chunks with a group in open land at an amount of 1
	private static final float GROUP_CHANCE = 0.03F;
	private static final int SCREE_TRIES = 5;
	// a chunk may write into its neighbours only: 15 + the way to a small rock beside a big one + this
	private static final int MAX_REACH = 7;
	// a foot of a slope: the ground this far away is this much higher on one side
	private static final int LOOK = 7, RISE = 8;
	private static final int[][] SIDES = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

	@Override
	public MapCodec<BouldersFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		return this.place(new PlaceContext<>(this.config, level, chunkGenerator, random, origin));
	}

	private boolean place(PlaceContext<Config> ctx) {
		WorldGenLevel level = ctx.level();
		if (!GroundUtils.isPresetWorld(level)) {
			return false;
		}
		RandomSource random = ctx.random();
		ChunkAccess chunk = level.getChunk(ctx.origin());
		int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		float amount = ctx.config().amount();
		boolean placed = false;
		// steepness is looked at in heightmaps only: most chunks end here
		int buildings = -1;
		int tries = count(random, SCREE_TRIES * amount);
		for (int i = 0; i < tries; i++) {
			int x = minX + random.nextInt(16), z = minZ + random.nextInt(16);
			int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
			int rise = 0, side = 0, fall = 0;
			for (int s = 0; s < 4; s++) {
				int there = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x + SIDES[s][0] * LOOK, z + SIDES[s][1] * LOOK) - y;
				fall = Math.max(fall, -there);
				if (there > rise) {
					rise = there;
					side = s;
				}
			}
			// not on the slope itself: rocks do not stay there
			if (rise < RISE || fall > RISE - 2) {
				continue;
			}
			if (buildings < 0) {
				buildings = GroundUtils.hasBuildings(level, minX >> 4, minZ >> 4) ? 1 : 0;
			}
			if (buildings == 1) {
				return placed;
			}
			float size = random.nextFloat();
			float radius = 0.9F + size * size * size * Math.min(3.2F, rise * 0.2F);
			if (this.boulder(level, random, pos, x, z, radius)) {
				placed = true;
				if (SCREE != null && radius > 1.8F) {
					SCREE.add(new BlockPos(x, pos.getY(), z));
				}
			}
			this.scree(level, random, pos, x, z, SIDES[side], 2 + random.nextInt(3));
		}
		if (random.nextFloat() < GROUP_CHANCE * amount) {
			if (buildings < 0 ? GroundUtils.hasBuildings(level, minX >> 4, minZ >> 4) : buildings == 1) {
				return placed;
			}
			int x = minX + random.nextInt(16), z = minZ + random.nextInt(16);
			float radius = 2.4F + random.nextFloat() * random.nextFloat() * 2.6F;
			if (this.boulder(level, random, pos, x, z, radius)) {
				placed = true;
				if (PLACED != null) {
					PLACED.add(new BlockPos(x, pos.getY(), z));
				}
				int others = random.nextInt(5);
				for (int i = 0; i < others; i++) {
					double angle = random.nextFloat() * Math.PI * 2.0D;
					float away = radius + 1.0F + random.nextFloat() * 4.5F;
					this.boulder(level, random, pos, x + (int) Math.round(Math.cos(angle) * away), z + (int) Math.round(Math.sin(angle) * away), 1.0F + random.nextFloat() * radius * 0.4F);
				}
			}
		}
		return placed;
	}

	private static int count(RandomSource random, float expected) {
		return (int) expected + (random.nextFloat() < expected - (int) expected ? 1 : 0);
	}

	// small stones and gravel, thinner away from the slope
	private void scree(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, int x, int z, int[] side, int radius) {
		BlockState rock = null;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				float distance = (float) Math.sqrt(dx * dx + dz * dz) / (radius + 0.5F) - (dx * side[0] + dz * side[1]) * 0.1F;
				if (random.nextFloat() < distance + 0.25F) {
					continue;
				}
				int ground = GroundUtils.ground(level, pos, x + dx, z + dz);
				if (ground == GroundUtils.NONE) {
					continue;
				}
				if (rock == null) {
					rock = rock(level, pos, x, ground, z);
				}
				boolean sand = level.getBlockState(pos.set(x + dx, ground, z + dz)).is(BlockTags.SAND);
				if (!level.getBlockState(pos.set(x + dx, ground + 1, z + dz)).getFluidState().isEmpty()) {
					continue;
				}
				if (random.nextInt(9) == 0) {
					GroundUtils.set(level, pos, x + dx, ground + 1, z + dz, mix(random, rock, x + dx, ground + 1, z + dz, 0.0F, false));
				}
				// gravel only on solid ground: it would fall into a cave
				if (!sand && level.getBlockState(pos.set(x + dx, ground - 1, z + dz)).is(BlockTags.BLOCKS_MOTION)) {
					GroundUtils.set(level, pos, x + dx, ground, z + dz, random.nextInt(3) == 0 ? mix(random, rock, x + dx, ground, z + dz, 0.0F, false) : Blocks.GRAVEL.defaultBlockState());
				}
			}
		}
	}

	private boolean boulder(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, int x, int z, float radius) {
		int ground = GroundUtils.ground(level, pos, x, z);
		if (ground == GroundUtils.NONE || !level.getBlockState(pos.set(x, ground + 1, z)).getFluidState().isEmpty()) {
			return false;
		}
		BlockState rock = rock(level, pos, x, ground, z);
		Biome biome = level.getBiome(pos.set(x, ground + 1, z)).value();
		boolean moss = biome.hasPrecipitation() && !biome.coldEnoughToSnow(pos, level.getSeaLevel()) && !rock.is(BlockTags.TERRACOTTA) && !rock.is(Blocks.SANDSTONE);
		Lump lump = new Lump(random, radius, ground + 1.0F);
		int reach = Math.min(MAX_REACH, (int) Math.ceil(radius * 1.5F));
		int highest = (int) Math.ceil(ground + 1 + radius * 2.4F), lowest = ground - (int) Math.ceil(radius * 0.6F);
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				boolean above = false;
				for (int y = highest; y >= lowest - 3; y--) {
					int parts = y < lowest ? 0 : lump.parts(dx, y, dz);
					if (parts == 0 && !above) {
						continue;
					}
					BlockState state = level.getBlockState(pos.set(x + dx, y, z + dz));
					boolean free = GroundUtils.isFree(state);
					// what is under it goes on down to the ground: on a slope nothing hangs in the air
					if (!free && !(y > ground - 2 && parts != 0 && GroundUtils.isNatural(state))) {
						break;
					}
					BlockState block = mix(random, rock, x + dx, y, z + dz, (y - ground) / (radius * 1.6F), moss);
					if (!above) {
						// the edge of the rock: steps and slabs where a whole block is too much
						block = free ? shaped(block, parts) : block;
						if (block == null) {
							continue;
						}
						if (moss && free) {
							float green = SeaStack.value(5102, (x + dx) / 3.0F, y / 3.0F, (z + dz) / 3.0F);
							if (Integer.bitCount(parts) >= FULL && green > 0.58F) {
								if (green > 0.72F) {
									block = Blocks.MOSS_BLOCK.defaultBlockState();
								} else if (level.getBlockState(pos.set(x + dx, y + 1, z + dz)).isAir()) {
									level.setBlock(pos, Blocks.MOSS_CARPET.defaultBlockState(), 2);
								}
							}
						}
					}
					if (free) {
						GroundUtils.set(level, pos, x + dx, y, z + dz, block);
					} else {
						// sunk into the ground, no strip of grass across it
						level.setBlock(pos.set(x + dx, y, z + dz), block, 2);
					}
					above = true;
				}
			}
		}
		pos.setY(ground);
		return true;
	}

	// eighths of a block that are rock, as bits: 1 for x, 2 for z, 4 for the upper half. From this many on it is whole
	private static final int FULL = 7;

	/** The shape: a lump with flat faces and a rough skin, its top to one side, with a lower shoulder on the other. */
	private static final class Lump {
		private final float[] nx, ny, nz, distance;
		private final float radius, topX, topZ, topY, sideX, sideZ, sideY, sideRadius;
		private final int seed;

		Lump(RandomSource random, float radius, float ground) {
			this.radius = radius;
			this.seed = random.nextInt();
			float angle = random.nextFloat() * 6.2832F;
			float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
			this.topX = cos * radius * 0.22F;
			this.topZ = sin * radius * 0.22F;
			this.topY = ground + radius * (0.35F + random.nextFloat() * 0.4F);
			this.sideX = -cos * radius * 0.6F;
			this.sideZ = -sin * radius * 0.6F;
			this.sideRadius = radius * (0.6F + random.nextFloat() * 0.2F);
			this.sideY = ground + this.sideRadius * 0.15F;
			int faces = 7 + random.nextInt(3);
			this.nx = new float[faces];
			this.ny = new float[faces];
			this.nz = new float[faces];
			this.distance = new float[faces];
			for (int i = 0; i < faces; i++) {
				// round the sides and slanting on the top, none level: a level one is a table
				float up = i < 2 ? 0.75F + random.nextFloat() * 0.15F : random.nextFloat() * 0.6F - 0.05F;
				float flat = (float) Math.sqrt(1.0F - up * up);
				float way = angle + i * 2.39996F + random.nextFloat() * 0.6F;
				this.nx[i] = (float) Math.cos(way) * flat;
				this.ny[i] = up;
				this.nz[i] = (float) Math.sin(way) * flat;
				this.distance[i] = radius * (0.74F + random.nextFloat() * 0.24F);
			}
		}

		int parts(int dx, int y, int dz) {
			// far inside or outside: no need of the eighths
			float middle = this.depth(dx, y + 0.5F, dz);
			if (middle > 0.9F) {
				return 255;
			}
			if (middle < -0.9F) {
				return 0;
			}
			int parts = 0;
			for (int i = 0; i < 8; i++) {
				if (this.depth(dx + ((i & 1) == 0 ? -0.25F : 0.25F), y + ((i & 4) == 0 ? 0.25F : 0.75F), dz + ((i & 2) == 0 ? -0.25F : 0.25F)) > 0.0F) {
					parts |= 1 << i;
				}
			}
			return parts;
		}

		// blocks from the skin, positive inside
		private float depth(float x, float y, float z) {
			float px = x - this.topX, py = y - this.topY, pz = z - this.topZ;
			float main = this.radius - (float) Math.sqrt(px * px + py * py * 0.8F + pz * pz);
			for (int i = 0; i < this.nx.length; i++) {
				main = Math.min(main, this.distance[i] - px * this.nx[i] - py * this.ny[i] - pz * this.nz[i]);
			}
			px = x - this.sideX;
			py = y - this.sideY;
			pz = z - this.sideZ;
			float side = this.sideRadius - (float) Math.sqrt(px * px + py * py * 1.2F + pz * pz);
			return Math.max(main, side) + (SeaStack.value(this.seed, x / 1.8F, y / 1.8F, z / 1.8F) - 0.5F) * Math.min(1.3F, this.radius * 0.4F);
		}
	}

	// the block for these eighths: whole, a stair, a slab, or none
	private static BlockState shaped(BlockState rock, int parts) {
		int count = Integer.bitCount(parts);
		if (count >= FULL) {
			return rock;
		}
		int low = parts & 15, high = parts >> 4;
		Block[] shapes = SHAPES.get().get(rock.getBlock());
		if (shapes == null) {
			return count >= 5 ? rock : null;
		}
		if (Integer.bitCount(low) < 3) {
			return null;
		}
		if (Integer.bitCount(high) >= 2) {
			// the way to the side that is higher
			int east = Integer.bitCount(high & 10) - Integer.bitCount(high & 5), south = Integer.bitCount(high & 12) - Integer.bitCount(high & 3);
			Direction facing = Math.abs(east) >= Math.abs(south) ? east >= 0 ? Direction.EAST : Direction.WEST : south >= 0 ? Direction.SOUTH : Direction.NORTH;
			return shapes[0].defaultBlockState().setValue(StairBlock.FACING, facing);
		}
		return shapes[1].defaultBlockState();
	}

	private static final Supplier<Map<Block, Block[]>> SHAPES = Suppliers.memoize(() -> Map.of(
		Blocks.STONE, new Block[] { Blocks.STONE_STAIRS, Blocks.STONE_SLAB },
		Blocks.COBBLESTONE, new Block[] { Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB },
		Blocks.MOSSY_COBBLESTONE, new Block[] { Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.MOSSY_COBBLESTONE_SLAB },
		Blocks.ANDESITE, new Block[] { Blocks.ANDESITE_STAIRS, Blocks.ANDESITE_SLAB },
		Blocks.DIORITE, new Block[] { Blocks.DIORITE_STAIRS, Blocks.DIORITE_SLAB },
		Blocks.GRANITE, new Block[] { Blocks.GRANITE_STAIRS, Blocks.GRANITE_SLAB },
		Blocks.TUFF, new Block[] { Blocks.TUFF_STAIRS, Blocks.TUFF_SLAB },
		Blocks.SANDSTONE, new Block[] { Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE_SLAB },
		Blocks.RED_SANDSTONE, new Block[] { Blocks.RED_SANDSTONE_STAIRS, Blocks.RED_SANDSTONE_SLAB }
	));

	/** The slab of a rock, null: it has none */
	public static BlockState slab(Block rock) {
		Block[] shapes = SHAPES.get().get(rock);
		return shapes == null ? null : shapes[1].defaultBlockState();
	}

	// the first rock below the soil: strata, sandstone under a desert, terracotta in badlands
	private static BlockState rock(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int ground, int z) {
		for (int y = ground; y > ground - 14 && y > level.getMinY(); y--) {
			BlockState state = level.getBlockState(pos.set(x, y, z));
			if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE) || state.is(Blocks.CALCITE)) {
				return state;
			}
		}
		return Blocks.STONE.defaultBlockState();
	}

	// patches of one rock, not a different block each: rubble and moss mostly low down (height 0 to 1), andesite in some
	private static BlockState mix(RandomSource random, BlockState rock, int x, int y, int z, float height, boolean moss) {
		if (!rock.is(Blocks.STONE)) {
			return rock;
		}
		float patch = SeaStack.value(5101, x / 2.5F, y / 2.5F, z / 2.5F) + (random.nextFloat() - 0.5F) * 0.16F;
		if (patch > 0.52F + Math.max(0.0F, height) * 0.25F) {
			return (moss && patch > 0.62F ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState();
		}
		return (patch < 0.36F ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
	}

	public record Config(float amount) {
		public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.FLOAT.fieldOf("amount").forGetter(Config::amount)
		).apply(instance, Config::new));
	}
}
