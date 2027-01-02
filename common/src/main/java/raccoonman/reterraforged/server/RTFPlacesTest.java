package raccoonman.reterraforged.server;

import java.awt.image.BufferedImage;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import javax.imageio.ImageIO;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Oases;
import raccoonman.reterraforged.world.worldgen.sky.SkyIslands;

/**
 * "rtf places atoll|oasis|..." (with -Drtf.selftest=true, also what "/reterraforged locate" knows): the nearest one built: its blocks and biomes, a map from above with
 * the water's depth (rtf-place-<kind>.png in the server's folder), and whether an oasis holds its water: a source block with
 * nothing solid or wet beside or under it would run out.
 */
public final class RTFPlacesTest {
	private static final int SCALE = 4, OASES = 6;
	private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}};

	private RTFPlacesTest() {
	}

	public static String run(MinecraftServer server, String kind) {
		try {
			String r = build(server, kind);
			RTFCommon.LOGGER.info(r);
			return r;
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF places] exception", t);
			return "[RTF places] " + kind + " FAIL exception: " + t;
		}
	}

	// what is around an open side: the ground of the generator and the blocks of the column
	private static String columns(RTFRandomState s, ServerLevel level, BlockPos at) {
		StringBuilder blocks = new StringBuilder();
		for (int y = 3; y >= -4; y--) {
			blocks.append(BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.above(y)).getBlock()).getPath()).append(' ');
		}
		var cell = new raccoonman.reterraforged.world.worldgen.cell.Cell();
		s.generatorContext().lookup.applyCell(cell, at.getX(), at.getZ(), true, false);
		return "ground " + s.generatorContext().levels.scale(cell.height) + ", from 3 above down: " + blocks;
	}

	private static String build(MinecraftServer server, String kind) throws java.io.IOException {
		ServerLevel level = server.overworld();
		if (!((Object) level.getChunkSource().randomState() instanceof RTFRandomState s) || s.generatorContext() == null) {
			return "[RTF places] " + kind + " FAIL not a ReTerraForged world";
		}
		var heightmap = s.generatorContext().generator.getHeightmap();
		int x = 0, z = 0, reach = 0;
		if (kind.equals("caldera_lake") && heightmap.volcanoes() != null) {
			int[] count = heightmap.volcanoes().census(heightmap, 16000);
			RTFCommon.LOGGER.info("[RTF places] volcanoes within 16000 blocks: {}, with a caldera {}, with flows {}, with lava {}", count[0], count[1], count[2], count[3]);
		}
		if (kind.equals("atoll")) {
			float[] atoll = heightmap.atolls() == null ? null : heightmap.atolls().nearest(0, 0, 40);
			if (atoll != null) {
				x = Math.round(atoll[0]);
				z = Math.round(atoll[1]);
				reach = Math.round(atoll[2] * 1.2F) + 40;
			}
		} else if (kind.equals("oasis")) {
			var oasis = heightmap.oases() == null ? null : heightmap.oases().nearest(heightmap, 0, 0, 25);
			if (oasis != null) {
				x = oasis.x();
				z = oasis.z();
				reach = 56;
			}
		}
		if (kind.equals("floating")) {
			return RTFSkyTest.run(server, level, s.generatorContext(), kind, level.getSharedSpawnPos().getX(), level.getSharedSpawnPos().getZ(), 24);
		}
		if (kind.equals("underground")) {
			return RTFUndergroundTest.survey(server, level, s.generatorContext());
		}
		var landmark = PlaceFinder.Kind.of(kind);
		if (reach == 0 && landmark != null) {
			long start = System.nanoTime();
			var place = PlaceFinder.find(s.generatorContext(), landmark, 0, 0, 20000, () -> false);
			RTFCommon.LOGGER.info("[RTF places] search for {}: {} in {} ms", kind, place, (System.nanoTime() - start) / 1000000L);
			// others to look at
			for (int i = 0; i < 6; i++) {
				var other = PlaceFinder.find(s.generatorContext(), landmark, i % 3 * 5000 - 5000, i / 3 * 8000 - 4000, 9000, () -> false);
				RTFCommon.LOGGER.info("[RTF places] one more {}: {}", kind, other == null ? "none" : other.x() + " " + other.y() + " " + other.z());
			}
			if (landmark == PlaceFinder.Kind.WATERFALL && heightmap.waters() != null && heightmap.waters().waterfalls() != null) {
				// where to look at them from: x,y,z,yaw,pitch over the river
				java.util.List<raccoonman.reterraforged.world.worldgen.water.Waterfalls.Fall> falls = new java.util.ArrayList<>();
				heightmap.waters().waterfalls().around(heightmap, x - 4000, z - 4000, x + 4000, z + 4000, falls);
				StringBuilder views = new StringBuilder();
				int good = 0;
				for (var fall : falls) {
					var stream = fall.stream(s.generatorContext());
					if (stream.isEmpty() || good++ >= 24) continue;
					int[] foot = stream.place(Math.min(stream.step + 30.0F, 100.0F), 4.0F), top = stream.place(stream.step, 0.0F);
					views.append(String.format(Locale.ROOT, "%d,%d,%d,%d,18/%d ", foot[0], s.generatorContext().levels.waterY + 8 + stream.drop, foot[1], Math.round(Math.toDegrees(Math.atan2(foot[0] - top[0], top[1] - foot[1]))), stream.drop));
				}
				// whether the water of all of these holds
				int open = 0, blocks = 0;
				BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
				for (var fall : falls.subList(0, Math.min(falls.size(), 24))) {
					if (fall.stream(s.generatorContext()).isEmpty()) continue;
					int far = raccoonman.reterraforged.world.worldgen.water.Waterfalls.REACH;
					for (int px = fall.x() - far; px <= fall.x() + far; px++) for (int pz = fall.z() - far; pz <= fall.z() + far; pz++) {
						if (!heightmap.waters().isWater(s.generatorContext(), px, pz)) continue;
						ChunkAccess c = level.getChunk(px >> 4, pz >> 4);
						for (int y = c.getHeight(Heightmap.Types.WORLD_SURFACE, px & 15, pz & 15); y > level.getSeaLevel(); y--) {
							var fluid = c.getFluidState(at.set(px, y, pz));
							// roots of a tree in the water hold it
							if (!fluid.is(Fluids.WATER) && !fluid.is(Fluids.FLOWING_WATER) || c.getBlockState(at).is(net.minecraft.world.level.block.Blocks.MANGROVE_ROOTS)) continue;
							blocks++;
							for (int[] side : SIDES) {
								if ((side[1] != 0 || fluid.isSource()) && level.getBlockState(at.set(px + side[0], y + side[1], pz + side[2])).isAir() && open++ < 12) RTFCommon.LOGGER.info("[RTF places] open side of {} at {} {} {} to {}: {}", c.getBlockState(new BlockPos(px, y, pz)), px, y, pz, at.toShortString(), columns(s, level, at));
							}
						}
					}
				}
				RTFCommon.LOGGER.info("[RTF places] {} the first waterfalls: {} blocks of water, {} open sides", open > 0 ? "FAIL" : "ok", blocks, open);
				RTFCommon.LOGGER.info("[RTF places] {} waterfalls of {} places on 64 km2: {}", good, falls.size(), views);
			}
			if (heightmap.farIslands() != null && landmark == PlaceFinder.Kind.FAR_ISLAND) {
				for (var each : raccoonman.reterraforged.world.worldgen.cell.terrain.populator.FarIslands.Kind.values()) {
					RTFCommon.LOGGER.info("[RTF places] {}", heightmap.farIslands().nearest(0, 0, 30000, each, () -> false));
				}
			}
			if (landmark == PlaceFinder.Kind.PLATEAU) {
				// one with a second step, where it is not cold
				var cell = new raccoonman.reterraforged.world.worldgen.cell.Cell();
				float wall = 14.0F * s.generatorContext().levels.unit;
				search:
				for (int ring = 0; ring < 160; ring++) for (int i = -ring; i <= ring; i++) for (int side = 0; side < 4; side++) {
					int px = (side < 2 ? i : side == 2 ? ring : -ring) * 64, pz = (side < 2 ? side == 0 ? ring : -ring : i) * 64;
					heightmap.applyColumn(cell.reset(), px, pz, true);
					if (cell.terrain != raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType.PLATEAU || cell.temperature < 0.0F || cell.altitudeBiome != 0 || cell.biome == raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType.DESERT || cell.riverMask < 0.8F || cell.height < s.generatorContext().levels.water(25)) continue;
					float here = cell.height;
					int high = 0, flat = 0;
					for (int j = 0; j < 8; j++) {
						heightmap.applyGround(cell.reset(), px + (int) (Math.cos(j * Math.PI / 4) * 24), pz + (int) (Math.sin(j * Math.PI / 4) * 24));
						if (cell.height > here + wall) high++; else if (Math.abs(cell.height - here) < 0.3F * wall) flat++;
					}
					if (high >= 2 && flat >= 3) {
						place = new PlaceFinder.Place(px, s.generatorContext().levels.scale(here) + 1, pz);
						RTFCommon.LOGGER.info("[RTF places] plateau step at {}", place);
						break search;
					}
				}
			}
			if (place != null && landmark == PlaceFinder.Kind.SKY_ISLAND) {
				// one with a pond: its water has the most to go wrong
				var wet = s.generatorContext().skyIslands.nearest(s.generatorContext().generator.getHeightmap(), 0, 0, 12_000, () -> false, SkyIslands.Group::hasWater);
				int[] at = wet == null ? new int[] { place.x(), place.y(), place.z() } : wet.place();
				return RTFSkyTest.run(server, level, s.generatorContext(), kind, at[0], at[2], 20);
			}
			if (place != null && (landmark == PlaceFinder.Kind.UNDERGROUND_RIVER || landmark == PlaceFinder.Kind.GREAT_CAVERN || landmark == PlaceFinder.Kind.LAVA_TUNNEL)) {
				return RTFUndergroundTest.run(server, level, s.generatorContext(), kind, place);
			}
			if (place != null) {
				x = place.x();
				z = place.z();
				reach = switch (landmark) {
					case BASALT_COLUMNS, LAND_ARCH, JUNGLE_PILLARS, ROCK_SPIRES, MUSHROOM_ROCKS, ICE_SPIRES -> 48;
					case UNDERCUT_CLIFF, WATERFALL, HOT_SPRINGS -> 64;
					case LARGE_LAKE, FAR_ISLAND -> 220;
					default -> 150;
				};
				if (reach == 48 && landmark != PlaceFinder.Kind.BASALT_COLUMNS) {
					// the answer is a place beside it
					x -= raccoonman.reterraforged.world.worldgen.rock.RockShape.REACH;
				}
			}
		}
		if (reach == 0) {
			return "[RTF places] " + kind + " FAIL none near 0 0";
		}
		int cx0 = x - reach >> 4, cz0 = z - reach >> 4, chunks = (x + reach >> 4) - cx0 + 1, size = chunks * 16;
		int sea = level.getSeaLevel(), leaks = 0, water = 0, land = 0, bare = 0, notBeach = 0, wetBiome = 0, lavas = 0, burns = 0;
		int[][] ground = new int[size][size];
		Map<String, Integer> tops = new TreeMap<>(), biomes = new TreeMap<>(), all = new TreeMap<>(), other = new TreeMap<>();
		BufferedImage image = new BufferedImage(size * SCALE, size * SCALE, BufferedImage.TYPE_INT_RGB);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int cx = 0; cx < chunks; cx++) for (int cz = 0; cz < chunks; cz++) level.getChunk(cx0 + cx, cz0 + cz, ChunkStatus.FULL, true);
		for (int a = 0; a < size; a++) for (int b = 0; b < size; b++) {
			int px = (cx0 << 4) + a, pz = (cz0 << 4) + b;
			ChunkAccess c = level.getChunk(px >> 4, pz >> 4);
			int surface = c.getHeight(Heightmap.Types.WORLD_SURFACE, px & 15, pz & 15), floor = c.getHeight(Heightmap.Types.OCEAN_FLOOR, px & 15, pz & 15);
			ground[a][b] = floor;
			BlockState top = c.getBlockState(pos.set(px, floor, pz));
			String name = BuiltInRegistries.BLOCK.getKey(top.getBlock()).getPath();
			tops.merge(name, 1, Integer::sum);
			biomes.merge(level.getBiome(pos.set(px, Math.max(floor, sea), pz)).unwrapKey().get().location().getPath(), 1, Integer::sum);
			for (int y = floor; y <= surface; y++) {
				BlockState state = c.getBlockState(pos.set(px, y, pz));
				all.merge(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), 1, Integer::sum);
			}
			if (kind.equals("atoll") && floor >= sea - 1 && Math.hypot(px - x, pz - z) < reach - 40 && !name.contains("coral")) {
				land++;
				if (!name.equals("sand")) bare++;
				// the sea's biomes reach a few blocks up the shore: the game's soft biome borders
				var biome = level.getBiome(pos.set(px, floor, pz));
				if (biome.is(net.minecraft.tags.BiomeTags.IS_OCEAN)) {
					wetBiome++;
				} else if (!biome.is(net.minecraft.world.level.biome.Biomes.BEACH)) {
					notBeach++;
					var tile = s.generatorContext().cache.provideAtChunk(px >> 4, pz >> 4).getChunkReader(px >> 4, pz >> 4).getCell(px & 15, pz & 15);
					other.merge(biome.unwrapKey().get().location().getPath() + "/" + tile.terrain.getName() + "/y" + (floor - sea) + "/" + (tile.temperature > 0.55F ? "hot" : "warm"), 1, Integer::sum);
				}
			}
			int wet = 0;
			for (int y = floor + 1; y <= surface + 1 && y < floor + 90; y++) {
				if (c.getFluidState(pos.set(px, y, pz)).is(Fluids.WATER)) wet++;
			}
			boolean lava = false;
			if (landmark == PlaceFinder.Kind.CALDERA_LAKE || landmark == PlaceFinder.Kind.LAVA_FLOW) {
				// the lava and the lake hold: nothing beside or under a source is empty but what lies over more of the same
				for (int y = surface + 1; y > surface - 24; y--) {
					int fy = y;
					var fluid = c.getFluidState(pos.set(px, y, pz));
					if (fluid.isEmpty() || !fluid.isSource() || y <= sea) continue;
					boolean hot = fluid.is(Fluids.LAVA);
					// the game's own springs and ponds are elsewhere
					var volcanoes = heightmap.volcanoes().around(heightmap, px, pz, px, pz);
					if (!hot && volcanoes.stream().noneMatch((v) -> v.caldera() != null && fy <= v.caldera().level() && heightmap.volcanoes().fromWater(v.caldera(), px, pz) < 0.0F)) continue;
					if (hot && volcanoes.stream().noneMatch((v) -> {
						var area = raccoonman.reterraforged.world.worldgen.cell.heightmap.LavaFlows.area(v.flows(), px, pz, 1, 1.0F);
						return area != null && area.fromLava(0) < 1.0F;
					})) continue;
					lava |= hot;
					if (hot) lavas++; else water++;
					if (a == 0 || b == 0 || a == size - 1 || b == size - 1) continue;
					for (int[] side : SIDES) {
						pos.set(px + side[0], y + side[1], pz + side[2]);
						if (!level.getBlockState(pos).isAir()) continue;
						// a fall in the channel: more lava below
						if (hot) while (level.getBlockState(pos).isAir() && pos.getY() > y - 16) pos.move(0, -1, 0);
						if (!hot || !level.getFluidState(pos).is(Fluids.LAVA)) {
							leaks++;
							if (leaks < 6) RTFCommon.LOGGER.info("[RTF places] open side of {} at {}", hot ? "lava" : "water", pos);
						}
					}
					if (hot) for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 0; dy <= 3; dy++) {
						if (level.hasChunkAt(pos.set(px + dx, y + dy, pz + dz)) && level.getBlockState(pos).ignitedByLava()) { burns++; other.merge("burns " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath() + (dy < 2 ? " low" : " high"), 1, Integer::sum); }
					}
				}
			}
			if ((landmark == PlaceFinder.Kind.WATERFALL || landmark == PlaceFinder.Kind.HOT_SPRINGS) && a > 0 && b > 0 && a < size - 1 && b < size - 1 && heightmap.waters().isWater(s.generatorContext(), px, pz)) {
				// the water stands: nothing beside or under it is empty, but beside water that falls
				for (int y = surface; y > Math.max(sea, surface - 60); y--) {
					var fluid = c.getFluidState(pos.set(px, y, pz));
					if (!fluid.is(Fluids.WATER) && !fluid.is(Fluids.FLOWING_WATER)) continue;
					water++;
					for (int[] side : SIDES) {
						if (side[1] == 0 && !fluid.isSource()) continue;
						if (level.getBlockState(pos.set(px + side[0], y + side[1], pz + side[2])).isAir()) {
							leaks++;
							if (leaks < 12) RTFCommon.LOGGER.info("[RTF places] open side of water at {}, the water at {} {} {}", pos, px, y, pz);
						}
					}
				}
			}
			if (landmark == PlaceFinder.Kind.UNDERCUT_CLIFF && a > 0 && b > 0 && a < size - 1 && b < size - 1) {
				// under the overhangs: the sea does not run into a cave
				int roof = 0;
				for (int y = sea - 5; y < floor; y++) {
					boolean open = c.getBlockState(pos.set(px, y, pz)).isAir(), source = c.getFluidState(pos).is(Fluids.WATER);
					if (open && y >= sea) roof++;
					// above the sea there are springs
					if (!source || y > sea) continue;
					water++;
					for (int[] side : SIDES) {
						if (level.getBlockState(pos.set(px + side[0], y + side[1], pz + side[2])).isAir()) {
							leaks++;
							if (leaks < 6) RTFCommon.LOGGER.info("[RTF places] open side of water at {}", pos);
						}
					}
				}
				if (roof > 0) tops.merge("(under a roof)", 1, Integer::sum);
			}
			int col = lava ? 0xFF7000 : top.getBlock().defaultMapColor().col;
			int slope = b > 0 ? ground[a][b] - ground[a][b - 1] : 0;
			float light = slope > 0 ? 1.12F : slope < 0 ? 0.82F : 1.0F, deep = Math.min(0.85F, wet == 0 ? 0.0F : 0.25F + wet * 0.02F);
			int rgb = 0;
			for (int i = 16; i >= 0; i -= 8) rgb |= Math.min(255, Math.round((col >> i & 255) * light * (1.0F - deep) + (0x2050C0 >> i & 255) * deep)) << i;
			for (int i = 0; i < SCALE * SCALE; i++) image.setRGB(a * SCALE + i % SCALE, b * SCALE + i / SCALE, rgb);
		}
		ImageIO.write(image, "png", RTFSurfaceMap.outputFile(server, "rtf-place-", kind, ".png").toFile());
		// the oases around: all of each pond has open water up to its level, and nothing beside or under it is empty
		int dry = 0, pond = 0, oases = 0;
		if (kind.equals("oasis")) {
			Set<Oases.Oasis> near = new LinkedHashSet<>();
			for (int ring = 0; ring <= 12 && near.size() < OASES; ring++) for (int a = -ring; a <= ring; a++) for (int b = -ring; b <= ring; b++) {
				Oases.Oasis oasis = Math.max(Math.abs(a), Math.abs(b)) != ring || near.size() >= OASES ? null : heightmap.oases().at(heightmap, x + a * Oases.CELL, z + b * Oases.CELL);
				if (oasis != null) near.add(oasis);
			}
			// how many there are on the deserts of 40 x 40 km
			int found = 0, desert = 0, squares = 32;
			var cell = new raccoonman.reterraforged.world.worldgen.cell.Cell();
			for (int a = -squares; a < squares; a++) for (int b = -squares; b < squares; b++) {
				if (heightmap.oases().at(heightmap, a * Oases.CELL, b * Oases.CELL) != null) found++;
				for (int i = 0; i < 16; i++) {
					heightmap.applyColumn(cell.reset(), a * Oases.CELL + (i & 3) * 160 + 80, b * Oases.CELL + (i >> 2) * 160 + 80, true);
					if (cell.biome == raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType.DESERT && cell.height > s.generatorContext().levels.water) desert++;
				}
			}
			RTFCommon.LOGGER.info("[RTF places] {} oases on {} km2 of desert land, {} for 1 km2", found, Math.round(desert * 0.0256F), String.format(Locale.ROOT, "%.2f", found / Math.max(1.0F, desert * 0.0256F)));
			oases = near.size();
			for (Oases.Oasis oasis : near) {
				int radius = (int) Oases.REACH, dryHere = 0;
				for (int a = -radius; a <= radius; a++) for (int b = -radius; b <= radius; b++) {
					int px = oasis.x() + a, pz = oasis.z() + b;
					float from = heightmap.oases().fromWater(oasis, px, pz);
					if (from >= 0.0F) continue;
					pond++;
					level.getChunk(px >> 4, pz >> 4);
					if (!level.getFluidState(pos.set(px, oasis.level(), pz)).is(Fluids.WATER) || !level.getFluidState(pos.above()).isEmpty() || level.getBlockState(pos.above()).isSolidRender(level, pos.above())) dryHere++;
					for (int y = oasis.level(); y > heightmap.oases().bed(oasis, from); y--) {
						water++;
						for (int[] side : SIDES) {
							if (level.getBlockState(pos.set(px + side[0], y + side[1], pz + side[2])).isAir()) leaks++;
						}
					}
				}
				dry += dryHere;
				RTFCommon.LOGGER.info("[RTF places] {} columns without open water: {}", oasis, dryHere);
			}
		}
		StringBuilder plants = new StringBuilder();
		all.forEach((name, n) -> {
			if (name.contains("coral") || name.contains("palm") || name.contains("log") || name.contains("leaves") || name.contains("sugar") || name.contains("grass") || name.contains("pickle")) plants.append(' ').append(name).append('=').append(n);
		});
		return String.format(Locale.ROOT, "[RTF places] %s %s at %d %d: ground %s biomes %s plants%s; islets %d columns, %d without sand, %d no beach %s, %d the sea's biome; lava %d, %d that burn near it; oases %d: water %d, open sides %d, no open water in %d of %d columns", kind, (bare + notBeach + wetBiome) * 20 > land ? "FAIL islets (" + bare + " columns without sand, " + notBeach + " no beach, of " + land + ")" : leaks > 0 ? "FAIL leaks" : dry > 0 ? "FAIL dry" : "ok", x, z, tops, biomes, plants, land, bare, notBeach, other, wetBiome, lavas, burns, oases, water, leaks, dry, pond);
	}
}
