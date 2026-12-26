package raccoonman.reterraforged.server;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RegistryLayer;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.client.gui.screen.presetconfig.RenderMode;
import raccoonman.reterraforged.concurrent.cache.CacheManager;
import raccoonman.reterraforged.config.PerformanceConfig;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.Presets;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.server.stress.RTFStressTest;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;

/**
 * "rtf previewmap &lt;name&gt; &lt;blocks per pixel&gt; &lt;default|set:...&gt;": the terrain of a preset as the preset screen
 * makes it (no world needed), 768 x 768 pixels around 0, 0, written to rtf-previewmap-&lt;name&gt;.png. Land is shaded
 * by height (mountain terrains in red), water by depth; the line says the share of mountain cells, the land height
 * and the depth of the sea floor below sea level (blocks). rtf-previewmap-&lt;name&gt;-screen.png has the colours of the
 * preset screen's preview (RenderMode.BIOME_TYPE, the screen's default), rtf-previewmap-&lt;name&gt;-points.png its Transition Points mode.
 */
public final class RTFPreviewMap {
	private static final int TILES = 3;

	private RTFPreviewMap() {
	}

	public static String run(MinecraftServer server, String name, int zoom, String spec) {
		try {
			CacheManager.clear();
		} catch (Exception e) {
			RTFCommon.LOGGER.warn("[RTF previewmap] cache clear failed", e);
		}
		// "@x,z <spec>": the map around that block instead of 0 0
		float centreX = 0.0F, centreZ = 0.0F;
		if (spec.startsWith("@")) {
			int space = spec.indexOf(' ');
			String[] at = spec.substring(1, space).split(",");
			centreX = Float.parseFloat(at[0]);
			centreZ = Float.parseFloat(at[1]);
			spec = spec.substring(space + 1).trim();
		}
		Preset preset = spec.equals("default") ? Presets.makeDefault() : RTFStressTest.makePreset(spec);
		HolderLookup.Provider patch = preset.buildPatch(server.registries().getAccessForLoading(RegistryLayer.DIMENSIONS));
		Preset patched = patch.lookupOrThrow(RTFRegistries.PRESET).getOrThrow(Preset.KEY).value();
		GeneratorContext ctx = GeneratorContext.makeUncached(patched, patch.lookupOrThrow(RTFRegistries.NOISE), GeneratorContext.terrainSeed(server.overworld().getSeed(), patched), 4, 0, PerformanceConfig.makeDefault().batchCount());
		Levels levels = ctx.levels;
		int worldHeight = levels.worldHeight;
		int tile = 256, size = tile * TILES;
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
		BufferedImage screen = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
		BufferedImage points = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
		long mountains = 0, land = 0, ocean = 0;
		java.util.Set<Long> continents = new java.util.HashSet<>();
		double landSum = 0, depthSum = 0, depthMax = 0, landMax = 0;
		for (int tz = 0; tz < TILES; tz++) for (int tx = 0; tx < TILES; tx++) {
			float cx = centreX + (tx - (TILES - 1) / 2.0F) * tile * zoom, cz = centreZ + (tz - (TILES - 1) / 2.0F) * tile * zoom;
			{
				Tile t = ctx.generator.generateZoomed(cx, cz, zoom, false).join();
				int width = t.getBlockSize().size();
				Cell[] cells = t.getBacking();
				for (int z = 0; z < tile; z++) for (int x = 0; x < tile; x++) {
					Cell cell = cells[z * width + x];
					continents.add(raccoonman.reterraforged.world.worldgen.util.PosUtil.pack(cell.continentX, cell.continentZ));
					float blocks = (cell.height - levels.water) * worldHeight;
					int rgb;
					if (blocks <= 0) {
						ocean++;
						depthSum -= blocks;
						depthMax = Math.max(depthMax, -blocks);
						int b = (int) Math.max(40, 255 + blocks * 2.5F);
						rgb = (b / 4) << 8 | b;
					} else {
						land++;
						landSum += blocks;
						landMax = Math.max(landMax, blocks);
						int g = (int) Math.min(255, 60 + blocks * 1.3F);
						if (cell.terrain.isMountain()) {
							mountains++;
							rgb = g << 16 | (g / 2) << 8 | (g / 2);
						} else {
							rgb = (g / 2) << 16 | g << 8 | (g / 2);
						}
					}
					image.setRGB(tx * tile + x, tz * tile + z, rgb);
					// the screen's colours are ABGR (NativeImage)
					int abgr = RenderMode.BIOME_TYPE.getColor(cell, levels, patched.world().properties.worldHeight - 1);
					screen.setRGB(tx * tile + x, tz * tile + z, (abgr & 0xFF) << 16 | (abgr & 0xFF00) | (abgr >> 16 & 0xFF));
					abgr = RenderMode.TRANSITION_POINTS.getColor(cell, levels, patched.world().properties.worldHeight - 1);
					points.setRGB(tx * tile + x, tz * tile + z, (abgr & 0xFF) << 16 | (abgr & 0xFF00) | (abgr >> 16 & 0xFF));
				}
			}
		}
		Path out = server.getServerDirectory().resolve("rtf-previewmap-" + name + ".png").toAbsolutePath();
		try {
			ImageIO.write(image, "png", out.toFile());
			ImageIO.write(screen, "png", server.getServerDirectory().resolve("rtf-previewmap-" + name + "-screen.png").toFile());
			ImageIO.write(points, "png", server.getServerDirectory().resolve("rtf-previewmap-" + name + "-points.png").toFile());
		} catch (IOException e) {
			return "[RTF previewmap] FAIL writing " + out + ": " + e;
		}
		long total = (long) size * size;
		String r = String.format(Locale.ROOT, "[RTF previewmap] %s (%s, %d blocks/px): mountains %.1f%% of land, land %.1f%% mean %.1f max %.0f, water %.1f%% mean depth %.1f max %.0f -> %s",
			name, spec, zoom, 100.0 * mountains / Math.max(1, land), 100.0 * land / total, landSum / Math.max(1, land), landMax, 100.0 * ocean / total, depthSum / Math.max(1, ocean), depthMax, out);
		r += " | " + riverStats(ctx, patched, continents);
		drawRivers(server, name, ctx, continents, image, centreX, centreZ, zoom);
		RTFCommon.LOGGER.info(r);
		return r;
	}

	// #55: the river maps of the continents on the map: main rivers, joined pairs (roots past River Count), branches,
	// lakes and how many of them lie away from their river, and how long a river map takes to make (a fresh generator)
	private static String riverStats(GeneratorContext ctx, Preset preset, java.util.Set<Long> continents) {
		raccoonman.reterraforged.world.worldgen.cell.continent.Continent continent = ctx.generator.getHeightmap().continent();
		int maps = 0, roots = 0, joins = 0;
		int[] counts = new int[3]; // branches, lakes, lakes away from the river
		long nanos = 0;
		int timed = 0;
		for (long id : continents) {
			int cx = raccoonman.reterraforged.world.worldgen.util.PosUtil.unpackLeft(id), cz = raccoonman.reterraforged.world.worldgen.util.PosUtil.unpackRight(id);
			raccoonman.reterraforged.world.worldgen.cell.rivermap.Rivermap map = continent.getRivermap(cx, cz);
			if (map == null || map.networks().length == 0) {
				continue;
			}
			maps++;
			roots += map.networks().length;
			for (raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network network : map.networks()) {
				if (isJoin(network, map.networks())) joins++;
			}
			for (raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network network : map.networks()) {
				count(network, counts, true);
			}
			if (continent instanceof raccoonman.reterraforged.world.worldgen.cell.continent.SimpleContinent simple) {
				long start = System.nanoTime();
				new raccoonman.reterraforged.world.worldgen.cell.continent.simple.SimpleRiverGenerator(simple, ctx).generateRivers(cx, cz, id);
				nanos += System.nanoTime() - start;
				timed++;
			}
		}
		// #73: the ground the rivers go through, before they are carved
		double[] ground = new double[6]; // points, height above the sea, over 40 blocks, plateaus; the main rivers' points, plateaus
		StringBuilder plateaus = new StringBuilder(); // some places where a main river runs through one
		for (long id : continents) {
			raccoonman.reterraforged.world.worldgen.cell.rivermap.Rivermap map = continent.getRivermap(raccoonman.reterraforged.world.worldgen.util.PosUtil.unpackLeft(id), raccoonman.reterraforged.world.worldgen.util.PosUtil.unpackRight(id));
			if (map != null) {
				for (raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network network : map.networks()) {
					ground(ctx, network, List.of(), ground, plateaus);
				}
			}
		}
		double points = Math.max(1.0, ground[0]);
		return String.format(Locale.ROOT, "rivers: %d maps, %d main, %d joins, %d branches, %d lakes (%d away from the river), %.1f ms a map, ground on their way %.1f blocks above the sea, %.1f%% over 40, %.1f%% plateau (main rivers %.1f%%), %.0f points, plateaus at%s",
			maps, roots - joins, joins, counts[0], counts[1], counts[2], timed == 0 ? 0.0 : nanos / 1.0E6 / timed, ground[1] / points, 100.0 * ground[2] / points, 100.0 * ground[3] / points, 100.0 * ground[5] / Math.max(1.0, ground[4]), ground[0], plateaus);
	}

	private static void ground(GeneratorContext ctx, raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network network, List<raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River> parents, double[] ground, StringBuilder plateaus) {
		List<raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River> chain = chain(network, parents);
		raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River river = chain.get(0);
		Cell cell = new Cell();
		for (float d = 0.0F; d <= river.length; d += 32.0F) {
			float[] at = inWorld(chain, river.x1 + river.dx * d / river.length, river.z1 + river.dz * d / river.length);
			ctx.generator.getHeightmap().applyTerrain(cell.reset(), at[0], at[1]);
			float above = (cell.height - ctx.levels.water) * ctx.levels.worldHeight;
			ground[0]++;
			if (parents.isEmpty()) ground[4]++;
			ground[1] += Math.max(0.0F, above);
			if (above > 40.0F) ground[2]++;
			if (raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverRouter.isPlateau(cell.terrain)) {
				ground[3]++;
				if (parents.isEmpty()) ground[5]++;
				if (parents.isEmpty() && above > 25.0F && d % 512.0F == 0.0F && plateaus.length() < 120) {
					plateaus.append(' ').append(Math.round(at[0])).append(',').append(Math.round(at[1]));
				}
			}
		}
		for (raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network child : network.children()) {
			ground(ctx, child, chain, ground, plateaus);
		}
	}

	// a river and the ones it flows into, whose bends its line lies in
	private static List<raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River> chain(raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network network, List<raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River> parents) {
		List<raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River> chain = new java.util.ArrayList<>();
		chain.add(network.riverCarver().river);
		chain.addAll(parents);
		return chain;
	}

	private static float[] inWorld(List<raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River> chain, float x, float z) {
		for (raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River river : chain) {
			float bend = river.bendAt(raccoonman.reterraforged.world.worldgen.noise.module.Line.distanceOnLine(x, z, river.x1, river.z1, river.x2, river.z2));
			x += river.normX * bend;
			z += river.normZ * bend;
		}
		return new float[] { x, z };
	}

	// #55: rtf-previewmap-<name>-rivers.png, the map with the river lines on it: main rivers white, joins red, branches
	// yellow, lakes as circles (on a river cyan, away from it magenta), to see what the river settings made
	private static void drawRivers(MinecraftServer server, String name, GeneratorContext ctx, java.util.Set<Long> continents, BufferedImage map, float centreX, float centreZ, int zoom) {
		BufferedImage image = new BufferedImage(map.getWidth(), map.getHeight(), BufferedImage.TYPE_INT_RGB);
		java.awt.Graphics2D g = image.createGraphics();
		g.drawImage(map, 0, 0, null);
		float half = map.getWidth() / 2.0F;
		java.util.function.Function<Float, Integer> px = (v) -> Math.round((v - centreX) / zoom + half);
		java.util.function.Function<Float, Integer> pz = (v) -> Math.round((v - centreZ) / zoom + half);
		raccoonman.reterraforged.world.worldgen.cell.continent.Continent continent = ctx.generator.getHeightmap().continent();
		for (long id : continents) {
			raccoonman.reterraforged.world.worldgen.cell.rivermap.Rivermap rivermap = continent.getRivermap(raccoonman.reterraforged.world.worldgen.util.PosUtil.unpackLeft(id), raccoonman.reterraforged.world.worldgen.util.PosUtil.unpackRight(id));
			if (rivermap == null) {
				continue;
			}
			raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network[] networks = rivermap.networks();
			for (int i = 0; i < networks.length; i++) {
				drawNetwork(g, networks[i], List.of(), 0, isJoin(networks[i], networks), px, pz, zoom);
			}
		}
		g.dispose();
		try {
			ImageIO.write(image, "png", server.getServerDirectory().resolve("rtf-previewmap-" + name + "-rivers.png").toFile());
		} catch (IOException e) {
			RTFCommon.LOGGER.warn("[RTF previewmap] writing the river map failed", e);
		}
	}

	// a join starts at one root's source and ends at another's (the roots are shuffled, so it is found by its ends)
	private static boolean isJoin(raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network network, raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network[] networks) {
		raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River river = network.riverCarver().river;
		boolean startsAtSource = false, endsAtSource = false;
		for (raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network other : networks) {
			if (other == network) continue;
			raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River o = other.riverCarver().river;
			startsAtSource |= o.x1 == river.x1 && o.z1 == river.z1;
			endsAtSource |= o.x1 == river.x2 && o.z1 == river.z2;
		}
		return startsAtSource && endsAtSource;
	}

	private static void drawNetwork(java.awt.Graphics2D g, raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network network, List<raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River> parents, int depth, boolean join, java.util.function.Function<Float, Integer> px, java.util.function.Function<Float, Integer> pz, int zoom) {
		raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverCarver carver = network.riverCarver();
		raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River river = carver.river;
		g.setColor(join ? java.awt.Color.RED : depth == 0 ? java.awt.Color.WHITE : java.awt.Color.YELLOW);
		g.setStroke(new java.awt.BasicStroke(depth == 0 ? 2.0F : 1.0F));
		List<raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River> chain = chain(network, parents);
		int parts = Math.max(1, Math.round(river.length / 64.0F));
		int[] xs = new int[parts + 1], zs = new int[parts + 1];
		for (int i = 0; i <= parts; i++) {
			float[] at = inWorld(chain, river.x1 + river.dx * i / parts, river.z1 + river.dz * i / parts);
			xs[i] = px.apply(at[0]);
			zs[i] = pz.apply(at[1]);
		}
		g.drawPolyline(xs, zs, parts + 1);
		for (raccoonman.reterraforged.world.worldgen.cell.rivermap.lake.Lake lake : network.lakes()) {
			float gap = lake.radius() + carver.bankRadius();
			boolean away = raccoonman.reterraforged.world.worldgen.cell.rivermap.river.BaseRiverGenerator.distanceToRiver2(lake.center().x(), lake.center().y(), river) > gap * gap;
			g.setColor(away ? java.awt.Color.MAGENTA : java.awt.Color.CYAN);
			int r = Math.max(2, Math.round(lake.radius() / zoom));
			float[] at = inWorld(chain, lake.center().x(), lake.center().y());
			g.drawOval(px.apply(at[0]) - r, pz.apply(at[1]) - r, r * 2, r * 2);
		}
		for (raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network child : network.children()) {
			drawNetwork(g, child, chain, depth + 1, false, px, pz, zoom);
		}
	}

	private static void count(raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network network, int[] counts, boolean root) {
		if (!root) {
			counts[0]++;
		}
		raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverCarver carver = network.riverCarver();
		for (raccoonman.reterraforged.world.worldgen.cell.rivermap.lake.Lake lake : network.lakes()) {
			counts[1]++;
			float gap = lake.radius() + carver.bankRadius();
			if (raccoonman.reterraforged.world.worldgen.cell.rivermap.river.BaseRiverGenerator.distanceToRiver2(lake.center().x(), lake.center().y(), carver.river) > gap * gap) {
				counts[2]++;
			}
		}
		for (raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network child : network.children()) {
			count(child, counts, false);
		}
	}
}
