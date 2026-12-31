package raccoonman.reterraforged.server;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import javax.imageio.ImageIO;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RegistryLayer;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.server.stress.RTFStressTest;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;

/**
 * "rtf seafloor <radius> <preset>" (with -Drtf.selftest=true): the sea of a preset, from the generator's cells without the
 * erosion, no chunk is built. How much of the world is sea and how much of the sea is deep, how far from the shore the
 * deep sea starts, how deep the floor is, and a map of it (seafloor-<preset>-<seed>.png in the server's folder).
 */
public final class RTFSeaFloorTest {
	private static final long[] SEEDS = {8622861337197072531L, 20261013L, 1L};
	private static final int SIZE = 1000;

	private RTFSeaFloorTest() {
	}

	public static String run(MinecraftServer server, int radius, String spec) {
		Preset preset = RTFStressTest.makePreset(spec);
		HolderLookup.Provider patch = preset.buildPatch(server.registries().getAccessForLoading(RegistryLayer.DIMENSIONS));
		Preset patched = patch.lookupOrThrow(RTFRegistries.PRESET).getOrThrow(Preset.KEY).value();
		float step = 2.0F * radius / SIZE;
		long all = 0, sea = 0, deep = 0;
		int[] depths = new int[9];
		int[] edges = new int[6];
		List<Integer> widths = new ArrayList<>();
		long time = 0;
		for (long seed : SEEDS) {
			GeneratorContext ctx = GeneratorContext.makeUncached(patched, patch.lookupOrThrow(RTFRegistries.NOISE), GeneratorContext.terrainSeed(seed, patched), 4, 0, 1);
			Levels levels = ctx.levels;
			int seaY = levels.scale(levels.water);
			short[][] y = new short[SIZE][SIZE];
			byte[][] kind = new byte[SIZE][SIZE];
			float[][] edge = new float[SIZE][SIZE];
			long start = System.nanoTime();
			IntStream.range(0, SIZE).parallel().forEach((a) -> {
				Cell cell = new Cell();
				for (int b = 0; b < SIZE; b++) {
					ctx.lookup.applyCell(cell.reset(), Math.round((a - SIZE / 2) * step), Math.round((b - SIZE / 2) * step), true);
					y[a][b] = (short) levels.scale(cell.height);
					kind[a][b] = (byte) (cell.terrain.isDeepOcean() ? 2 : cell.terrain.isShallowOcean() ? 1 : 0);
					edge[a][b] = cell.continentEdge;
				}
			});
			time += System.nanoTime() - start;
			BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
			for (int a = 0; a < SIZE; a++) for (int b = 0; b < SIZE; b++) {
				all++;
				int depth = seaY - y[a][b];
				float light = a > 0 && b > 0 ? Math.max(-0.35F, Math.min(0.35F, (y[a][b] - y[a - 1][b - 1]) / step * 0.6F)) : 0.0F;
				image.setRGB(a, b, color(depth, kind[a][b], light));
				if (kind[a][b] == 0) continue;
				sea++;
				if (kind[a][b] == 2) deep++;
				depths[Math.max(0, Math.min(8, depth / 10))]++;
				edges[edge[a][b] <= 0.0F ? 0 : edge[a][b] < 0.025F ? 1 : edge[a][b] < 0.05F ? 2 : edge[a][b] < 0.075F ? 3 : edge[a][b] < 0.1F ? 4 : 5]++;
			}
			// along the rows and columns: from land out to the first deep sea
			for (int a = 0; a < SIZE; a++) {
				int row = -1, column = -1;
				for (int b = 0; b < SIZE; b++) {
					row = shelf(kind[a][b], b, row, widths, step);
					column = shelf(kind[b][a], b, column, widths, step);
				}
			}
			try {
				ImageIO.write(image, "png", new File(server.getServerDirectory().toAbsolutePath().toFile(), "seafloor-" + spec.replaceAll("\\+set:.*", "-set").replace("preset:", "").replace(' ', '_') + "-" + radius + "-" + seed + ".png"));
			} catch (java.io.IOException e) {
				RTFCommon.LOGGER.error("[RTF seafloor] picture", e);
			}
		}
		Collections.sort(widths);
		StringBuilder floor = new StringBuilder(), by = new StringBuilder();
		for (int i = 0; i < 9; i++) floor.append(String.format(Locale.ROOT, " %d+:%.1f", i * 10, 100.0 * depths[i] / Math.max(1, sea)));
		String[] names = {"0", "<.025", "<.05", "<.075", "<.1", ".1+"};
		for (int i = 0; i < 6; i++) by.append(String.format(Locale.ROOT, " %s:%.1f", names[i], 100.0 * edges[i] / Math.max(1, sea)));
		String r = String.format(Locale.ROOT, "[RTF seafloor] %s radius %d: sea %.1f %% of the world, deep %.1f %% of the sea; shelf from the shore out to the deep sea: median %d p10 %d p90 %d blocks; %% of the sea by depth%s; by continent edge%s; %.2f us a column", spec, radius,
			100.0 * sea / all, 100.0 * deep / Math.max(1, sea), at(widths, 0.5), at(widths, 0.1), at(widths, 0.9), floor, by, time / 1000.0 / all * Runtime.getRuntime().availableProcessors());
		RTFCommon.LOGGER.info(r);
		return r;
	}

	private static int at(List<Integer> sorted, double part) {
		return sorted.isEmpty() ? 0 : sorted.get((int) ((sorted.size() - 1) * part));
	}

	// from: the last column of land, -1 before any and once the deep sea is reached
	private static int shelf(byte kind, int at, int from, List<Integer> widths, float step) {
		if (kind == 0) return at;
		if (kind == 2 && from >= 0) {
			widths.add(Math.round((at - from) * step));
			return -1;
		}
		return from;
	}

	private static int color(int depth, byte kind, float light) {
		float r, g, b;
		if (depth <= 0) {
			float t = Math.min(1.0F, -depth / 120.0F);
			r = 0.45F + 0.45F * t;
			g = 0.65F + 0.25F * t;
			b = 0.35F + 0.5F * t;
		} else {
			float t = Math.min(1.0F, depth / 70.0F);
			r = 0.55F * (1.0F - t);
			g = 0.85F - 0.7F * t;
			b = 0.9F - 0.5F * t;
			if (kind == 2) r += 0.06F;
		}
		return part(r + light) << 16 | part(g + light) << 8 | part(b + light);
	}

	private static int part(float value) {
		return Math.max(0, Math.min(255, Math.round(value * 255.0F)));
	}
}
