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

/**
 * "rtf places atoll|oasis" (with -Drtf.selftest=true): the nearest one built: its blocks and biomes, a map from above with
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

	private static String build(MinecraftServer server, String kind) throws java.io.IOException {
		ServerLevel level = server.overworld();
		if (!((Object) level.getChunkSource().randomState() instanceof RTFRandomState s) || s.generatorContext() == null) {
			return "[RTF places] " + kind + " FAIL not a ReTerraForged world";
		}
		var heightmap = s.generatorContext().generator.getHeightmap();
		int x = 0, z = 0, reach = 0;
		if (kind.equals("atoll")) {
			float[] atoll = heightmap.atolls() == null ? null : heightmap.atolls().nearest(0, 0, 40);
			if (atoll != null) {
				x = Math.round(atoll[0]);
				z = Math.round(atoll[1]);
				reach = Math.round(atoll[2] * 1.2F) + 40;
			}
		} else {
			var oasis = heightmap.oases() == null ? null : heightmap.oases().nearest(heightmap, 0, 0, 25);
			if (oasis != null) {
				x = oasis.x();
				z = oasis.z();
				reach = 56;
			}
		}
		if (reach == 0) {
			return "[RTF places] " + kind + " FAIL none near 0 0";
		}
		int cx0 = x - reach >> 4, cz0 = z - reach >> 4, chunks = (x + reach >> 4) - cx0 + 1, size = chunks * 16;
		int sea = level.getSeaLevel(), leaks = 0, water = 0, land = 0, bare = 0, notBeach = 0, wetBiome = 0;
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
			int col = top.getBlock().defaultMapColor().col;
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
		return String.format(Locale.ROOT, "[RTF places] %s %s at %d %d: ground %s biomes %s plants%s; islets %d columns, %d without sand, %d no beach %s, %d the sea's biome; oases %d: water %d, open sides %d, no open water in %d of %d columns", kind, (bare + notBeach + wetBiome) * 20 > land ? "FAIL islets (" + bare + " columns without sand, " + notBeach + " no beach, of " + land + ")" : leaks > 0 ? "FAIL leaks" : dry > 0 ? "FAIL dry" : "ok", x, z, tops, biomes, plants, land, bare, notBeach, other, wetBiome, oases, water, leaks, dry, pond);
	}
}
