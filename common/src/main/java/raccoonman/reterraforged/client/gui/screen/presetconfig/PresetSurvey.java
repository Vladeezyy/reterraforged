package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

import javax.imageio.ImageIO;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import raccoonman.reterraforged.config.PerformanceConfig;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;

/**
 * "rtf presetsurvey &lt;file&gt; &lt;seeds&gt;": how well worlds of presets play, without making them. The file has a preset a
 * line, "&lt;name&gt; &lt;spec&gt;" (RTFStressTest.makePreset). For each, over the 8 x 8 km around the spawn of a few seeds: how much
 * land there is, how much of it is flat enough to build on or too steep to walk, how far the first building ground is,
 * whether the mountains fit under the top of the world, how many biomes are near and how far the water is. One line a preset
 * in rtf-presetsurvey.txt, its biomes in rtf-presetsurvey-biomes.txt, a map of the first seed in rtf-presetsurvey/&lt;name&gt;.png.
 * The heights are those before the erosion of a tile.
 */
public final class PresetSurvey {
	// 1024 points of 8 blocks a side
	private static final int FACTOR = 6, SIZE = 16 << FACTOR;
	private static final float STEP = 8.0F;
	private static final int[] SEEDS = {20261013, 777, -966699198, 42, 123456789, 5};

	private PresetSurvey() {
	}

	/** what the seeds of one preset add up to */
	private static final class Sums {
		double land, flat, walk, steep, mountain, build, water, rows;
		double topMargin = Double.MAX_VALUE, near, all, buildDistance, worstBuildDistance;
		int seeds, spawnsInSea;
		float[] heights = new float[0];
		Map<String, Double> biomes = new TreeMap<>();
	}

	public static String run(RegistryAccess.Frozen registries, Path folder, Path file, int seeds, Function<String, Preset> presets) throws IOException {
		List<String> lines = new ArrayList<>(), biomes = new ArrayList<>();
		lines.add(String.format(Locale.ROOT, "%-22s %5s %5s %5s %5s %5s %6s %5s %5s %5s %5s %6s %6s %5s %5s %5s", "preset", "land%", "flat%", "walk%", "steep%", "mount%", "build%", "p50", "p90", "p99", "max", "margin", "bld m", "worst", "near", "all") + "  water%");
		Path maps = folder.resolve("rtf-presetsurvey");
		Files.createDirectories(maps);
		for (String line : Files.readAllLines(file)) {
			if (line.isBlank() || line.startsWith("#")) {
				continue;
			}
			String[] parts = line.trim().split("\\s+", 2);
			Sums sums = new Sums();
			for (int i = 0; i < Math.min(seeds, SEEDS.length); i++) {
				survey(presets.apply(parts[1]), registries, SEEDS[i], sums, i == 0 ? maps.resolve(parts[0] + ".png") : null);
			}
			Arrays.sort(sums.heights);
			double n = sums.seeds;
			lines.add(String.format(Locale.ROOT, "%-22s %5.1f %5.1f %5.1f %5.1f %5.1f %6.1f %5.0f %5.0f %5.0f %5.0f %6.0f %6.0f %5.0f %5.1f %5.1f", parts[0],
				sums.land / n, sums.flat / n, sums.walk / n, sums.steep / n, sums.mountain / n, sums.build / n,
				at(sums.heights, 0.5F), at(sums.heights, 0.9F), at(sums.heights, 0.99F), at(sums.heights, 1.0F), sums.topMargin,
				sums.buildDistance / n, sums.worstBuildDistance, sums.near / n, sums.all / n) + String.format(Locale.ROOT, "  %5.1f%s", sums.water / n, sums.spawnsInSea > 0 ? "  center in the sea: " + sums.spawnsInSea : ""));
			StringBuilder shares = new StringBuilder(String.format(Locale.ROOT, "%-22s", parts[0]));
			sums.biomes.entrySet().stream().sorted((a, b) -> Double.compare(b.getValue(), a.getValue())).filter((e) -> e.getValue() / n >= 0.2D)
				.forEach((e) -> shares.append(String.format(Locale.ROOT, " %s %.1f,", e.getKey(), e.getValue() / n)));
			biomes.add(shares.toString());
		}
		Files.write(folder.resolve("rtf-presetsurvey.txt"), lines);
		Files.write(folder.resolve("rtf-presetsurvey-biomes.txt"), biomes);
		return "[RTF presetsurvey] done, " + (lines.size() - 1) + " presets";
	}

	private static float at(float[] sorted, float share) {
		return sorted.length == 0 ? 0.0F : sorted[Math.min(sorted.length - 1, (int) (share * sorted.length))];
	}

	private static void survey(Preset edited, RegistryAccess.Frozen registries, int worldSeed, Sums sums, Path map) throws IOException {
		var patch = edited.buildPatch(registries);
		Preset preset = patch.lookupOrThrow(RTFRegistries.PRESET).getOrThrow(Preset.KEY).value();
		WorldSettings.Properties properties = preset.world().properties;
		GeneratorContext context = GeneratorContext.makeUncached(preset, patch.lookupOrThrow(RTFRegistries.NOISE), GeneratorContext.terrainSeed(worldSeed, preset), FACTOR, 0, PerformanceConfig.makeDefault().batchCount());
		BlockPos spawn = properties.spawnType.getSearchCenter(context);
		Tile tile = context.generator.generateZoomed(spawn.getX(), spawn.getZ(), STEP, false).join();
		Levels levels = new Levels(properties.terrainScaler(), properties.seaLevel);
		PreviewBiomes table = PreviewBiomes.of(context.generator.getHeightmap(), registries);
		float[] height = new float[SIZE * SIZE];
		boolean[] wet = new boolean[SIZE * SIZE], mountain = new boolean[SIZE * SIZE];
		String[] biome = new String[SIZE * SIZE];
		tile.iterate((cell, x, z) -> {
			int i = z * SIZE + x;
			height[i] = (cell.height - levels.water) * levels.worldHeight;
			wet[i] = height[i] <= 0.0F || cell.terrain.isRiver() || cell.terrain.isLake();
			mountain[i] = cell.terrain.isMountain();
			if (!wet[i]) {
				biome[i] = PreviewBiomes.path(table.biome(cell));
			}
		});
		// the game looks for dry land around the search center: the nearest here
		int home = SIZE / 2 * SIZE + SIZE / 2;
		double homeDistance = wet[home] ? Double.MAX_VALUE : 0.0D;
		for (int i = 0; i < wet.length && homeDistance > 0.0D; i++) {
			double distance = Math.hypot(i % SIZE - SIZE / 2, i / SIZE - SIZE / 2);
			if (!wet[i] && distance < homeDistance) {
				homeDistance = distance;
				home = i;
			}
		}
		int homeX = home % SIZE, homeZ = home / SIZE;
		int land = 0, flat = 0, walk = 0, steep = 0, mountains = 0;
		float top = 0.0F;
		float[] heights = new float[SIZE * SIZE];
		Map<String, Integer> all = new TreeMap<>(), near = new TreeMap<>();
		int nearLand = 0;
		for (int z = 0; z < SIZE - 1; z++) for (int x = 0; x < SIZE - 1; x++) {
			int i = z * SIZE + x;
			if (wet[i]) {
				continue;
			}
			heights[land++] = height[i];
			top = Math.max(top, height[i]);
			float slope = (float) Math.hypot(height[i + 1] - height[i], height[i + SIZE] - height[i]) / STEP;
			if (slope <= 0.12F) flat++;
			if (slope <= 0.5F) walk++;
			if (slope > 1.0F) steep++;
			if (mountain[i]) mountains++;
			all.merge(biome[i], 1, Integer::sum);
			if (Math.hypot(x - homeX, z - homeZ) * STEP <= 1500.0D) {
				near.merge(biome[i], 1, Integer::sum);
				nearLand++;
			}
		}
		// building ground: 64 x 64 blocks without water, at most 5 blocks from the lowest to the highest
		int side = 8, plots = 0, ground = 0;
		double nearest = SIZE * STEP;
		for (int z = 0; z + side <= SIZE; z += side) for (int x = 0; x + side <= SIZE; x += side) {
			float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
			int dry = 0;
			for (int dz = 0; dz < side; dz++) for (int dx = 0; dx < side; dx++) {
				int i = (z + dz) * SIZE + x + dx;
				if (!wet[i]) dry++;
				low = Math.min(low, height[i]);
				high = Math.max(high, height[i]);
			}
			if (dry < side * side) {
				continue;
			}
			plots++;
			if (high - low <= 5.0F) {
				ground++;
				nearest = Math.min(nearest, Math.hypot(x + side / 2 - homeX, z + side / 2 - homeZ) * STEP);
			}
		}
		int count = Math.max(1, land);
		sums.seeds++;
		sums.land += 100.0D * land / (SIZE * SIZE);
		sums.flat += 100.0D * flat / count;
		sums.walk += 100.0D * walk / count;
		sums.steep += 100.0D * steep / count;
		sums.mountain += 100.0D * mountains / count;
		sums.build += 100.0D * ground / Math.max(1, plots);
		sums.water += 100.0D * nearWater(wet, 25) / count;
		sums.topMargin = Math.min(sums.topMargin, properties.worldHeight - properties.seaLevel - top);
		sums.buildDistance += nearest;
		sums.worstBuildDistance = Math.max(sums.worstBuildDistance, nearest);
		if (height[SIZE / 2 * SIZE + SIZE / 2] <= 0.0F) sums.spawnsInSea++;
		int minNear = nearLand / 200, minAll = land / 1000;
		sums.near += near.values().stream().filter((c) -> c > minNear).count();
		sums.all += all.values().stream().filter((c) -> c > minAll).count();
		all.forEach((name, c) -> sums.biomes.merge(name, 100.0D * c / count, Double::sum));
		float[] merged = Arrays.copyOf(sums.heights, sums.heights.length + land / 16);
		for (int i = 0; i < land / 16; i++) {
			merged[sums.heights.length + i] = heights[i * 16];
		}
		sums.heights = merged;
		if (map != null) {
			int[] colors = PreviewScene.of(context, preset, registries, RenderMode.RELIEF).draw(new PresetMaps.Job(), tile, spawn.getX(), spawn.getZ(), STEP).colors();
			BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
			for (int i = 0; i < colors.length; i++) {
				image.setRGB(i % SIZE, i / SIZE, (colors[i] & 0xFF) << 16 | colors[i] & 0xFF00 | colors[i] >> 16 & 0xFF);
			}
			ImageIO.write(image, "png", map.toFile());
		}
	}

	// the land at most this many points from water, along the rows and columns
	private static int nearWater(boolean[] wet, int reach) {
		int[] distance = new int[wet.length];
		for (int i = 0; i < wet.length; i++) {
			distance[i] = wet[i] ? 0 : Integer.MAX_VALUE / 2;
			if (i % SIZE > 0) distance[i] = Math.min(distance[i], distance[i - 1] + 1);
			if (i >= SIZE) distance[i] = Math.min(distance[i], distance[i - SIZE] + 1);
		}
		int found = 0;
		for (int i = wet.length - 1; i >= 0; i--) {
			if (i % SIZE < SIZE - 1) distance[i] = Math.min(distance[i], distance[i + 1] + 1);
			if (i < wet.length - SIZE) distance[i] = Math.min(distance[i], distance[i + SIZE] + 1);
			if (!wet[i] && distance[i] <= reach) found++;
		}
		return found;
	}
}
