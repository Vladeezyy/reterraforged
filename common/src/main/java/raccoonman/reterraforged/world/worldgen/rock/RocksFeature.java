package raccoonman.reterraforged.world.worldgen.rock;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.feature.BouldersFeature;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;

/**
 * A chunk's part of the rocks and cliffs, once for each chunk before all its other features: the bare beds of the tilted strata,
 * the notches and grottoes at the foot of the sea cliffs, the streaks and steps of weathered slopes, then the formations that
 * stand on the ground. Only the chunk itself is written.
 */
public class RocksFeature extends Feature<NoneFeatureConfiguration> {
	// how many chunks around a formation a village's start is looked for; a formation is at most 3 chunks away
	private static final int VILLAGE_CHUNKS = 5;
	// a wall this high is a cliff for the streaks
	private static final int CLIFF = 4, LONGEST = 40;

	private static final Block[][] BEDS = {
		{ Blocks.STONE, Blocks.ANDESITE, Blocks.STONE, Blocks.TUFF, Blocks.STONE, Blocks.ANDESITE, Blocks.TUFF },
		{ Blocks.GRANITE, Blocks.STONE, Blocks.GRANITE, Blocks.ANDESITE, Blocks.STONE, Blocks.GRANITE, Blocks.PACKED_MUD },
		{ Blocks.TUFF, Blocks.ANDESITE, Blocks.TUFF, Blocks.STONE, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.ANDESITE },
		{ Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.TERRACOTTA, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE }
	};
	private static final int SAND_BEDS = 3;

	public RocksFeature(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> placeContext) {
		WorldGenLevel level = placeContext.level();
		RandomState randomState = level.getLevel().getChunkSource().randomState();
		// the feature is in every biome's list: nothing to do in the nether, the end and other generators' worlds
		if (!((Object) randomState instanceof RTFRandomState rtfRandomState) || rtfRandomState.generatorContext() == null) {
			return false;
		}
		GeneratorContext ctx = rtfRandomState.generatorContext();
		MiscellaneousSettings settings = ctx.preset.miscellaneous();
		Rocks rocks = ctx.generator.getHeightmap().rocks();
		ChunkAccess chunk = level.getChunk(placeContext.origin());
		int chunkX = placeContext.origin().getX() >> 4, chunkZ = placeContext.origin().getZ() >> 4;
		boolean placed = false;
		if (rocks != null && rocks.tiltedStrata() != null) {
			placed = this.beds(ctx, rocks.tiltedStrata(), chunk, chunkX, chunkZ);
		}
		if (rocks != null && rocks.undercutCliffs() != null) {
			UndercutCliffs.Cut cut = rocks.undercutCliffs().cut(ctx, chunkX, chunkZ);
			if (cut != null) {
				undercut(ctx, cut, chunk, chunkX << 4, chunkZ << 4);
				placed = true;
			}
		}
		if (settings.weathering > 0.0F || settings.rockSteps) {
			placed |= weather(ctx, settings, level, chunk, chunkX, chunkZ);
		}
		if (rocks != null && rocks.formations() != null) {
			List<RockFormations.Site> sites = new ArrayList<>(2);
			int minX = chunkX << 4, minZ = chunkZ << 4;
			rocks.formations().around(ctx.generator.getHeightmap(), minX, minZ, minX + 15, minZ + 15, sites);
			for (RockFormations.Site site : sites) {
				if (!hasBuildings(level, site.x, site.z, RockShape.REACH + 3, chunkX, chunkZ)) {
					this.formation(ctx, level, randomState, site, chunk, minX, minZ);
					placed = true;
				}
			}
		}
		return placed;
	}

	private static void set(ChunkAccess chunk, BlockPos pos, BlockState state) {
		chunk.setBlockState(pos, state, false);
	}

	private static int lowest(ChunkAccess chunk) {
		return chunk.getMinBuildHeight();
	}

	private static int highest(ChunkAccess chunk) {
		return chunk.getMaxBuildHeight() - 1;
	}

	// A village or the like where the formation stands: then there is none. Asked around the formation, not around the chunk, so
	// all its chunks give the same answer
	public static boolean hasBuildings(WorldGenLevel level, int siteX, int siteZ, int reach, int chunkX, int chunkZ) {
		BoundingBox box = new BoundingBox(siteX - reach, Integer.MIN_VALUE, siteZ - reach, siteX + reach, Integer.MAX_VALUE, siteZ + reach);
		int middleX = siteX >> 4, middleZ = siteZ >> 4;
		for (int x = middleX - VILLAGE_CHUNKS; x <= middleX + VILLAGE_CHUNKS; x++) {
			for (int z = middleZ - VILLAGE_CHUNKS; z <= middleZ + VILLAGE_CHUNKS; z++) {
				if (Math.max(Math.abs(x - chunkX), Math.abs(z - chunkZ)) > 8) {
					continue;
				}
				for (var start : level.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet()) {
					if (start.getKey().step() == GenerationStep.Decoration.SURFACE_STRUCTURES && start.getValue().isValid() && start.getValue().getBoundingBox().intersects(box)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private void formation(GeneratorContext ctx, WorldGenLevel level, RandomState randomState, RockFormations.Site site, ChunkAccess chunk, int minX, int minZ) {
		RockShape shape = site.shape(ctx);
		// the columns beside the chunk as well, for what is a ledge and what a level top
		RockShape.Column[] columns = new RockShape.Column[18 * 18];
		boolean any = false;
		for (int i = 0; i < columns.length; i++) {
			columns[i] = shape.column(minX + i % 18 - 1, minZ + i / 18 - 1);
			any |= columns[i] != null;
		}
		if (!any) {
			return;
		}
		boolean red = site.kind != RockFormations.Kind.PILLARS && site.kind != RockFormations.Kind.SPIRES && site.kind != RockFormations.Kind.ICE
			&& level.getUncachedNoiseBiome(site.x >> 2, ctx.levels.waterY + 24 >> 2, site.z >> 2).is(BiomeTags.IS_BADLANDS);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < 256; i++) {
			int x = minX + (i & 15), z = minZ + (i >> 4), at = ((i >> 4) + 1) * 18 + (i & 15) + 1;
			RockShape.Column column = columns[at];
			if (column == null) {
				continue;
			}
			int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, i & 15, i >> 4);
			// blocks of rock over the next one down
			int depth = 0;
			boolean grass = false;
			for (int y = Math.min(highest(chunk), shape.highest()), end = Math.max(lowest(chunk) + 1, Math.max(shape.lowest(), ground - 1)); y >= end; y--) {
				if (!column.solid(y)) {
					depth = 0;
					continue;
				}
				BlockState old = chunk.getBlockState(pos.set(x, y, z));
				if (y <= ground && (old.isAir() || !old.getFluidState().isEmpty())) {
					break;
				}
				BlockState rock = rock(randomState, site, red, x, y, z);
				if (site.kind == RockFormations.Kind.PILLARS) {
					if (depth == 0) {
						int level4 = solid(columns[at - 1], y) + solid(columns[at + 1], y) + solid(columns[at - 18], y) + solid(columns[at + 18], y);
						grass = level4 >= 3 && y > ground + 6;
						if (grass) {
							rock = Blocks.GRASS_BLOCK.defaultBlockState();
						} else if (SeaStack.value(site.seed + 5, x / 4.0F, y / 4.0F, z / 4.0F) > 0.5F) {
							rock = Blocks.MOSS_BLOCK.defaultBlockState();
						}
					} else if (grass && depth < 3) {
						rock = Blocks.DIRT.defaultBlockState();
					}
				} else if (site.kind == RockFormations.Kind.ICE && depth == 0 && solid(columns[at - 1], y) + solid(columns[at + 1], y) + solid(columns[at - 18], y) + solid(columns[at + 18], y) >= 3) {
					// snow on what is level
					rock = Blocks.SNOW_BLOCK.defaultBlockState();
				}
				set(chunk, pos, rock);
				if (depth++ == 0) {
					clearPlants(chunk, pos, x, y, z);
				}
			}
		}
	}

	private static int solid(@Nullable RockShape.Column column, int y) {
		return column != null && column.solid(y) ? 1 : 0;
	}

	private static BlockState rock(RandomState randomState, RockFormations.Site site, boolean red, int x, int y, int z) {
		if (red) {
			// the bands of the badlands around it go on in it
			return randomState.surfaceSystem().getBand(x, y, z);
		}
		float patch = SeaStack.value(site.seed + 6, x / 4.5F, y / 3.0F, z / 4.5F) + (SeaStack.unit(SeaStack.hash(site.seed + y * 31, x, z)) - 0.5F) * 0.2F;
		int bed = (int) (SeaStack.unit(SeaStack.hash(site.seed + 7, Math.floorDiv(y, 2), 0)) * 20.0F);
		Block block = switch (site.kind) {
			case ARCH, MUSHROOMS -> bed < 2 ? Blocks.TERRACOTTA : bed < 8 ? Blocks.SMOOTH_SANDSTONE : patch > 0.7F ? Blocks.CUT_SANDSTONE : Blocks.SANDSTONE;
			case PILLARS -> patch > 0.64F ? Blocks.MOSSY_COBBLESTONE : patch > 0.57F ? Blocks.COBBLESTONE : bed < 5 ? Blocks.ANDESITE : bed < 7 ? Blocks.TUFF : Blocks.STONE;
			case SPIRES -> site.warm ? patch > 0.68F ? Blocks.COARSE_DIRT : bed < 11 ? Blocks.GRANITE : bed < 15 ? Blocks.TERRACOTTA : Blocks.STONE
				: patch > 0.66F ? Blocks.COBBLESTONE : bed < 6 ? Blocks.ANDESITE : bed < 9 ? Blocks.TUFF : Blocks.STONE;
			// veins of old clear ice that run up the spires
			case ICE -> SeaStack.value(site.seed + 9, x / 2.6F, y / 17.0F, z / 2.6F) > 0.5F || bed < 2 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE;
		};
		return block.defaultBlockState();
	}

	// the bare rock of the tilted strata: on the cliffs and the upper part of the slopes, in beds that dip as the slopes do
	private boolean beds(GeneratorContext ctx, TiltedStrata strata, ChunkAccess chunk, int chunkX, int chunkZ) {
		int minX = chunkX << 4, minZ = chunkZ << 4;
		TiltedStrata.Field last = null;
		TiltedStrata.Ridge ridge = new TiltedStrata.Ridge();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		boolean placed = false;
		Tile.Chunk tile = null;
		// a field is in one square of the grid: at most four of them meet in a chunk
		for (int corner = 0; corner < 4; corner++) {
			TiltedStrata.Field field = strata.at(ctx.generator.getHeightmap(), minX + (corner & 1) * 15, minZ + (corner >> 1) * 15);
			if (field == null || field == last || !TiltedStrata.reaches(field, minX, minZ, minX + 15, minZ + 15)) {
				continue;
			}
			last = field;
			tile = tile == null ? ctx.cache.provideAtChunk(chunkX, chunkZ).getChunkReader(chunkX, chunkZ) : tile;
			Block[] beds = BEDS[(SeaStack.hash(field.seed(), 9, 9) >>> 8) % SAND_BEDS];
			for (int i = 0; i < 256; i++) {
				int x = minX + (i & 15), z = minZ + (i >> 4);
				Cell cell = tile.getCell(i & 15, i >> 4);
				if (!TiltedStrata.isLand(cell, ctx.levels) || !TiltedStrata.ridge(field, x, z, cell.riverMask, ridge) || ridge.rise < 2.0F) {
					continue;
				}
				float ragged = SeaStack.value(field.seed() + 6, x / 7.0F, 0.0F, z / 7.0F) - 0.5F + (SeaStack.unit(SeaStack.hash(field.seed() + 7, x, z)) - 0.5F) * 0.3F;
				if (!ridge.cliff() && ridge.place + ragged * 0.7F < 0.52F) {
					continue;
				}
				int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, i & 15, i >> 4);
				BlockState surface = chunk.getBlockState(pos.set(x, top, z));
				// the badlands have their own bands
				if (top < ctx.levels.waterY + 1 || surface.is(BlockTags.TERRACOTTA) || surface.is(Blocks.RED_SAND)) {
					continue;
				}
				Block[] here = surface.is(BlockTags.SAND) || surface.is(Blocks.SANDSTONE) ? BEDS[SAND_BEDS] : beds;
				// the cliff's place is on beside its crest: its beds are those of the slope behind it, deeper down
				float back = (ridge.place < 0.84F ? ridge.place : 0.84F - (1.0F - ridge.place) * 0.01F) * field.spacing() * ridge.slope;
				for (int y = top, end = top - Math.round(ridge.rise) - 3; y > end && y > lowest(chunk); y--) {
					BlockState state = chunk.getBlockState(pos.set(x, y, z));
					if (state.isAir() || !state.getFluidState().isEmpty()) {
						break;
					}
					int bed = (int) Math.floor((y - back + SeaStack.value(field.seed() + 8, x / 19.0F, 0.0F, z / 19.0F) * 2.5F) / 2.3F);
					set(chunk, pos, here[Math.floorMod(SeaStack.hash(field.seed() + 5, bed, ridge.index) >>> 4, here.length)].defaultBlockState());
				}
				clearPlants(chunk, pos, x, top, z);
				placed = true;
			}
		}
		return placed;
	}

	private static void undercut(GeneratorContext ctx, UndercutCliffs.Cut cut, ChunkAccess chunk, int minX, int minZ) {
		int sea = ctx.levels.waterY;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState(), stone = Blocks.STONE.defaultBlockState();
		for (int i = 0; i < 256; i++) {
			int a = i & 15, b = i >> 4, x = minX + a, z = minZ + b;
			boolean open = cut.open(a, b);
			int bottom = open ? cut.bottom(a, b) : sea, top = open ? cut.top(a, b) : Integer.MIN_VALUE;
			if (open) {
				int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, a, b);
				for (int y = Math.min(top, highest(chunk)); y > bottom; y--) {
					set(chunk, pos.set(x, y, z), y > sea ? air : water);
				}
				if (top >= ground) {
					// what a neighbour planted on the ground that is gone
					clearPlants(chunk, pos, x, top, z);
				} else {
					// a roof that stays where it is
					for (int y = top + 1; y <= ground; y++) {
						BlockState state = chunk.getBlockState(pos.set(x, y, z));
						if (!(state.getBlock() instanceof FallingBlock)) {
							break;
						}
						set(chunk, pos, stone);
					}
				}
				float grain = SeaStack.unit(SeaStack.hash(28_411, x, z));
				Block floor = bottom >= sea ? grain < 0.5F ? Blocks.GRAVEL : grain < 0.8F ? Blocks.STONE : Blocks.COBBLESTONE : grain < 0.6F ? Blocks.STONE : grain < 0.8F ? Blocks.COBBLESTONE : Blocks.GRAVEL;
				set(chunk, pos.set(x, bottom, z), floor.defaultBlockState());
				if (chunk.getBlockState(pos.set(x, bottom - 1, z)).isAir() || !chunk.getBlockState(pos).getFluidState().isEmpty()) {
					set(chunk, pos, stone);
				}
			}
			// a cave beside it would drain the sea
			int low = Math.min(Math.min(side(cut, a - 1, b, sea), side(cut, a + 1, b, sea)), Math.min(side(cut, a, b - 1, sea), side(cut, a, b + 1, sea)));
			for (int y = low + 1; y <= sea; y++) {
				if (!(open && y > bottom && y <= top) && chunk.getBlockState(pos.set(x, y, z)).isAir()) {
					set(chunk, pos, stone);
				}
			}
		}
	}

	private static int side(UndercutCliffs.Cut cut, int a, int b, int sea) {
		return cut.open(a, b) ? cut.bottom(a, b) : sea;
	}

	// streaks of water and lime down the faces of the cliffs, moss and rubble at their feet; slabs where a slope of rock steps up
	private static boolean weather(GeneratorContext ctx, MiscellaneousSettings settings, WorldGenLevel level, ChunkAccess chunk, int chunkX, int chunkZ) {
		int minX = chunkX << 4, minZ = chunkZ << 4, seed = ctx.seed.root() + 28_211;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		Tile.Chunk tile = null;
		boolean placed = false;
		for (int i = 0; i < 256; i++) {
			int a = i & 15, b = i >> 4, x = minX + a, z = minZ + b;
			int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, a, b);
			if (top <= ctx.levels.waterY) {
				continue;
			}
			int west = height(level, chunk, minX, minZ, x - 1, z), east = height(level, chunk, minX, minZ, x + 1, z), north = height(level, chunk, minX, minZ, x, z - 1), south = height(level, chunk, minX, minZ, x, z + 1);
			int low = Math.min(Math.min(west, east), Math.min(north, south)), high = Math.max(Math.max(west, east), Math.max(north, south));
			if (settings.weathering > 0.0F && top - low >= CLIFF) {
				placed |= streak(settings.weathering, seed, chunk, pos, x, z, top, Math.max(low, top - LONGEST));
			}
			if (settings.rockSteps && high == top + 1 && low >= top - 2) {
				BlockState slab = BouldersFeature.slab(chunk.getBlockState(pos.set(x, top, z)).getBlock());
				if (slab == null || !chunk.getBlockState(pos.set(x, top + 1, z)).isAir()) {
					continue;
				}
				tile = tile == null ? ctx.cache.provideAtChunk(chunkX, chunkZ).getChunkReader(chunkX, chunkZ) : tile;
				float height = tile.getCell(a, b).height * ctx.levels.worldHeight;
				// the ground's real height is in the upper half of the block; no snow lies on a slab
				if ((int) height == top && height - top >= 0.45F && !isSnowy(settings, level, pos, top)) {
					set(chunk, pos.set(x, top + 1, z), slab);
					placed = true;
				}
			}
		}
		return placed;
	}

	private static boolean isSnowy(MiscellaneousSettings settings, WorldGenLevel level, BlockPos pos, int top) {
		return settings.snowLine.enabled && top > settings.snowLine.height - settings.snowLine.variation || level.getBiome(pos).value().coldEnoughToSnow(pos);
	}

	private static int height(WorldGenLevel level, ChunkAccess chunk, int minX, int minZ, int x, int z) {
		return x >= minX && z >= minZ && x < minX + 16 && z < minZ + 16 ? chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15) : level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
	}

	private static boolean streak(float amount, int seed, ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, int top, int low) {
		// the same down the whole face, a little to the side here and there
		float run = SeaStack.value(seed, x / 1.9F, top / 60.0F, z / 1.9F), lime = SeaStack.value(seed + 1, x / 2.3F, top / 60.0F, z / 2.3F);
		float patch = SeaStack.value(seed + 2, x / 26.0F, top / 26.0F, z / 26.0F);
		boolean dark = run > 0.78F - 0.26F * amount - 0.2F * (patch - 0.5F), pale = !dark && lime > 0.96F - 0.11F * amount;
		int length = 3 + Math.round((5.0F + 26.0F * SeaStack.value(seed + 3, x / 3.1F, 0.0F, z / 3.1F)) * (0.4F + 0.6F * amount));
		boolean placed = false;
		for (int y = top; y > low; y--) {
			BlockState state = chunk.getBlockState(pos.set(x, y, z));
			float grain = SeaStack.unit(SeaStack.hash(seed + y * 31, x, z));
			Block block = null;
			if ((dark || pale) && top - y < length && grain < 1.35F - (top - y) / (float) length) {
				block = dark ? stained(state) : limed(state);
			} else if (y <= low + 3 && grain < 0.5F * amount * (low + 4 - y) / 3.0F && state.is(Blocks.STONE)) {
				block = Blocks.COBBLESTONE;
			}
			if (block != null) {
				set(chunk, pos, block.defaultBlockState());
				placed = true;
			}
		}
		return placed;
	}

	@Nullable
	private static Block stained(BlockState state) {
		if (state.is(Blocks.STONE) || state.is(Blocks.ANDESITE) || state.is(Blocks.DIORITE) || state.is(Blocks.CALCITE)) {
			return Blocks.TUFF;
		}
		if (state.is(Blocks.TUFF)) {
			return Blocks.COBBLED_DEEPSLATE;
		}
		if (state.is(Blocks.GRANITE)) {
			return Blocks.PACKED_MUD;
		}
		if (state.is(Blocks.SANDSTONE) || state.is(Blocks.SMOOTH_SANDSTONE)) {
			return Blocks.TERRACOTTA;
		}
		return state.is(BlockTags.TERRACOTTA) ? Blocks.BROWN_TERRACOTTA : null;
	}

	@Nullable
	private static Block limed(BlockState state) {
		if (state.is(Blocks.STONE) || state.is(Blocks.ANDESITE) || state.is(Blocks.GRANITE)) {
			return Blocks.DIORITE;
		}
		return state.is(Blocks.TUFF) ? Blocks.ANDESITE : state.is(Blocks.SANDSTONE) ? Blocks.SMOOTH_SANDSTONE : null;
	}

	// a neighbour that was made first has put its grass over the border, on the ground that is now rock
	private static void clearPlants(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int top, int z) {
		for (int y = top + 1; y <= top + 2; y++) {
			BlockState state = chunk.getBlockState(pos.set(x, y, z));
			if (!state.isAir() && state.getFluidState().isEmpty() && state.getCollisionShape(chunk, pos).isEmpty()) {
				set(chunk, pos, Blocks.AIR.defaultBlockState());
			}
		}
	}
}
