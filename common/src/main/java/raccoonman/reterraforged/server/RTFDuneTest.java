package raccoonman.reterraforged.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.server.MinecraftServer;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.DesertGround;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.DuneField;

/**
 * "rtf dunes &lt;tiles&gt;" (DUNES=&lt;tiles&gt; tools/servertest.sh): whether the dunes and the dry rivers lie on their own land. Tiles
 * with the edge of a desert are made with and without them, both on everywhere; counted are the columns they changed whose
 * place is no desert (dry rivers) or no land for dunes, before generation version 7 (moved by the tile's border) and with it.
 */
public final class RTFDuneTest {

	private RTFDuneTest() {
	}

	public static String run(MinecraftServer server, int tiles) {
		String result;
		try {
			var random = server.overworld().getChunkSource().randomState();
			GeneratorContext context = (Object) random instanceof RTFRandomState s ? s.generatorContext() : null;
			result = context == null ? "[RTF dunes] FAIL not a ReTerraForged world" : test(context, tiles);
			if (context != null) {
				String wind = wind(server, context);
				RTFCommon.LOGGER.info(wind);
				result = wind.contains("FAIL") ? wind : result;
			}
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF dunes] exception", t);
			return "[RTF dunes] FAIL exception: " + t;
		}
		RTFCommon.LOGGER.info(result);
		return result;
	}

	private static String test(GeneratorContext world, int tiles) {
		GeneratorContext bare = context(world, WorldSettings.Properties.CURRENT_GENERATION_VERSION, 0.0F);
		List<Tile> without = new ArrayList<>();
		Cell cell = new Cell();
		int size = bare.generator.generate(0, 0).join().getBlockSize().size();
		// every fifth tile around the middle, ring by ring (many deserts, not one), with both desert and other land at 9 places
		for (int ring = 0; ring < 400 && without.size() < tiles; ring++) {
			for (int i = 0; i < Math.max(1, ring * 8) && without.size() < tiles; i++) {
				int side = i / Math.max(1, ring * 2), along = i % Math.max(1, ring * 2) - ring;
				int tileX = side == 0 ? along : side == 1 ? ring : side == 2 ? -along : -ring, tileZ = side == 0 ? -ring : side == 1 ? along : side == 2 ? ring : -along;
				tileX *= 5;
				tileZ *= 5;
				int desert = 0;
				for (int k = 0; k < 9; k++) {
					bare.generator.getHeightmap().applyColumn(cell.reset(), (tileX * 2 + k % 3) * size / 2, (tileZ * 2 + k / 3) * size / 2, true);
					if (cell.biome == BiomeType.DESERT && cell.height > world.levels.water) desert++;
				}
				if (desert > 1 && desert < 9) without.add(bare.generator.generate(tileX, tileZ).join());
			}
		}
		String before = count(world, context(world, WorldSettings.Properties.DESERT_GROUND_VERSION - 1, 1.0F), bare, without);
		String after = count(world, context(world, WorldSettings.Properties.DESERT_GROUND_VERSION, 1.0F), bare, without);
		return String.format(Locale.ROOT, "[RTF dunes] %d tiles of %d blocks at the edges of deserts: before %s; now %s", without.size(), size, before, after);
	}

	// Dune Wind: a map of 4 x 4 km of dunes with one wind and with one that turns (rtf-dunefield-0.png, -1.png), which ways the
	// slopes face, and no slopes steeper than with one wind
	private static String wind(MinecraftServer server, GeneratorContext world) throws java.io.IOException {
		float[] steepest = new float[2], oneWay = new float[2];
		for (int k = 0; k < 2; k++) {
			DuneField field = new DuneField(world.seed.offset(6571), 120.0F, k);
			int[] ways = new int[4];
			float[] slopes = new float[1000 * 1000];
			var image = new java.awt.image.BufferedImage(1000, 1000, java.awt.image.BufferedImage.TYPE_BYTE_GRAY);
			for (int i = 0; i < slopes.length; i++) {
				int x = i % 1000 * 4, z = i / 1000 * 4;
				float here = field.at(x, z), east = (field.at(x + 2, z) - here) * 0.5F, south = (field.at(x, z + 2) - here) * 0.5F;
				slopes[i] = (float) Math.hypot(east, south);
				if (slopes[i] > 0.003F) {
					ways[(int) ((Math.atan2(south, east) / Math.PI + 1.0) * 4.0) & 3]++;
				}
				image.getRaster().setSample(i % 1000, i / 1000, 0, Math.max(0, Math.min(255, Math.round(128 - 4000 * (east + south)))));
			}
			java.util.Arrays.sort(slopes);
			steepest[k] = slopes[slopes.length * 999 / 1000];
			oneWay[k] = java.util.Arrays.stream(ways).max().getAsInt() / (float) java.util.Arrays.stream(ways).sum();
			javax.imageio.ImageIO.write(image, "png", RTFSurfaceMap.outputFile(server, "rtf-dunefield-", String.valueOf(k), ".png").toFile());
		}
		return String.format(Locale.ROOT, "[RTF dunes] wind %s: slopes of one way %.0f%%, with Dune Wind %.0f%%; the steepest %.4f and %.4f", oneWay[1] < oneWay[0] && steepest[1] < steepest[0] * 1.25F ? "ok" : "FAIL", oneWay[0] * 100.0F, oneWay[1] * 100.0F, steepest[0], steepest[1]);
	}

	private static GeneratorContext context(GeneratorContext world, int version, float amount) {
		Preset preset = world.preset.copy();
		preset.world().properties.generationFixes = true;
		preset.world().properties.generationVersion = version;
		preset.miscellaneous().dunes = amount;
		preset.miscellaneous().dryRivers = amount;
		var blocks = world.generator.generate(0, 0).join().getBlockSize();
		return GeneratorContext.makeUncached(preset, world.noiseLookup, world.seed.root(), Integer.numberOfTrailingZeros(blocks.size() >> 4), blocks.border() >> 4, 4);
	}

	private static String count(GeneratorContext world, GeneratorContext with, GeneratorContext bare, List<Tile> without) {
		long dunes = 0, dunesOff = 0, beds = 0, bedsOff = 0;
		Cell place = new Cell();
		for (Tile a : without) {
			Tile b = with.generator.generate(a.getX(), a.getZ()).join();
			int border = a.getBlockSize().border(), size = a.getBlockSize().size();
			for (int i = 0; i < size * size; i++) {
				int x = i % size, z = i / size;
				Cell old = a.getCellRaw(border + x, border + z), now = b.getCellRaw(border + x, border + z);
				boolean river = old.terrain.isRiver() && old.height < world.levels.water(1);
				if (now.height - old.height < 0.5F * world.levels.unit) continue;
				bare.generator.getHeightmap().applyColumn(place.reset(), a.getBlockX() + x, a.getBlockZ() + z, true);
				boolean desert = place.biome == BiomeType.DESERT;
				if (river) {
					beds++;
					if (!desert) bedsOff++;
				} else {
					dunes++;
					if (!desert || !DesertGround.isDuneLand(place)) dunesOff++;
				}
			}
		}
		return String.format(Locale.ROOT, "dunes on %d columns, %.1f%% of them off their land; dry beds on %d, %.1f%% outside the desert", dunes, 100.0 * dunesOff / Math.max(1, dunes), beds, 100.0 * bedsOff / Math.max(1, beds));
	}
}
