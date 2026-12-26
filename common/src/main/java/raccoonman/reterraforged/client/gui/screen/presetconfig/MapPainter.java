package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.Map;

/**
 * Draws land as the map mods show it: every point has the colour of its top block (grass and leaves in the biome's tint,
 * sand, snow, rock, water), lit by the rise of the ground. The colours were measured on the maps the two mods made of
 * the same places. Trees are a pattern: the preview's points lie up to 150 blocks apart. Plain arrays in and out, no
 * Minecraft classes, so that it runs on any thread.
 */
final class MapPainter {

	/** A palette and a light. Colours RGB */
	enum Style {
		/** Full colours, dark trees, strong light from the north-west, clear water */
		JOURNEYMAP(0.585F, 0.49F, 0x163416, 0x2A4614, 0xDCD3AD, 0xBC6522, 0x985E45, 0xFCFCFF, 0x717178, 0x7899D4, 0x453014, 0x332F37),
		/** Softer: lighter woods, light from the north, the sea floor shows through the water, high land is brighter */
		XAERO(0.615F, 0.525F, 0x2C442F, 0x394F2A, 0xDDD6B3, 0xBB6828, 0x9C654A, 0xF3F5FA, 0x6C7178, 0x82A0DA, 0x4C4224, 0x373D32);

		final float grass, leaves;
		final int spruce, birch, sand, redSand, terracotta, snow, stone, ice, podzol, mud;

		Style(float grass, float leaves, int spruce, int birch, int sand, int redSand, int terracotta, int snow, int stone, int ice, int podzol, int mud) {
			this.grass = grass;
			this.leaves = leaves;
			this.spruce = spruce;
			this.birch = birch;
			this.sand = sand;
			this.redSand = redSand;
			this.terracotta = terracotta;
			this.snow = snow;
			this.stone = stone;
			this.ice = ice;
			this.podzol = podzol;
			this.mud = mud;
		}
	}

	private enum Ground { GRASS, SAND, RED_SAND, TERRACOTTA, SNOW, STONE, PODZOL, MUD, MYCELIUM, ICE }

	private enum Trees { LEAVES, SPRUCE, BIRCH, CHERRY, PALE, POPLAR }

	/** What a biome is covered with: the ground, a second one in patches and its share, the trees and their share */
	private record Cover(Ground ground, Ground patch, float patches, Trees trees, float cover) {
	}

	private static final Cover GRASSY = new Cover(Ground.GRASS, Ground.GRASS, 0.0F, Trees.LEAVES, 0.02F);

	// the shares were counted on generated chunks where there were some
	private static final Map<String, Cover> COVERS = Map.ofEntries(
		woods("forest", Trees.LEAVES, 0.65F),
		woods("flower_forest", Trees.BIRCH, 0.5F),
		woods("birch_forest", Trees.BIRCH, 0.62F),
		woods("old_growth_birch_forest", Trees.BIRCH, 0.68F),
		woods("dark_forest", Trees.LEAVES, 0.78F),
		woods("pale_garden", Trees.PALE, 0.72F),
		woods("dappled_forest", Trees.POPLAR, 0.56F),
		woods("taiga", Trees.SPRUCE, 0.68F),
		cover("old_growth_pine_taiga", Ground.GRASS, Ground.PODZOL, 0.45F, Trees.SPRUCE, 0.56F),
		cover("old_growth_spruce_taiga", Ground.GRASS, Ground.PODZOL, 0.45F, Trees.SPRUCE, 0.62F),
		cover("snowy_taiga", Ground.SNOW, Ground.SNOW, 0.0F, Trees.SPRUCE, 0.42F),
		cover("grove", Ground.SNOW, Ground.SNOW, 0.0F, Trees.SPRUCE, 0.12F),
		woods("jungle", Trees.LEAVES, 0.8F),
		cover("bamboo_jungle", Ground.GRASS, Ground.PODZOL, 0.35F, Trees.LEAVES, 0.45F),
		woods("sparse_jungle", Trees.LEAVES, 0.3F),
		woods("savanna", Trees.LEAVES, 0.17F),
		woods("savanna_plateau", Trees.LEAVES, 0.14F),
		cover("windswept_savanna", Ground.GRASS, Ground.STONE, 0.3F, Trees.LEAVES, 0.08F),
		cover("windswept_hills", Ground.GRASS, Ground.STONE, 0.3F, Trees.SPRUCE, 0.06F),
		cover("windswept_gravelly_hills", Ground.STONE, Ground.GRASS, 0.2F, Trees.SPRUCE, 0.02F),
		cover("windswept_forest", Ground.GRASS, Ground.STONE, 0.15F, Trees.SPRUCE, 0.4F),
		woods("swamp", Trees.LEAVES, 0.55F),
		cover("mangrove_swamp", Ground.MUD, Ground.MUD, 0.0F, Trees.LEAVES, 0.8F),
		woods("cherry_grove", Trees.CHERRY, 0.4F),
		cover("desert", Ground.SAND, Ground.SAND, 0.0F, Trees.LEAVES, 0.0F),
		cover("beach", Ground.SAND, Ground.SAND, 0.0F, Trees.LEAVES, 0.0F),
		cover("snowy_beach", Ground.SNOW, Ground.SAND, 0.2F, Trees.LEAVES, 0.0F),
		cover("stony_shore", Ground.STONE, Ground.STONE, 0.0F, Trees.LEAVES, 0.0F),
		cover("badlands", Ground.TERRACOTTA, Ground.RED_SAND, 0.08F, Trees.LEAVES, 0.0F),
		cover("eroded_badlands", Ground.RED_SAND, Ground.TERRACOTTA, 0.4F, Trees.LEAVES, 0.0F),
		cover("wooded_badlands", Ground.TERRACOTTA, Ground.GRASS, 0.5F, Trees.LEAVES, 0.3F),
		cover("snowy_plains", Ground.SNOW, Ground.SNOW, 0.0F, Trees.SPRUCE, 0.01F),
		cover("ice_spikes", Ground.SNOW, Ground.ICE, 0.12F, Trees.SPRUCE, 0.0F),
		cover("snowy_slopes", Ground.SNOW, Ground.SNOW, 0.0F, Trees.SPRUCE, 0.0F),
		cover("jagged_peaks", Ground.SNOW, Ground.STONE, 0.06F, Trees.SPRUCE, 0.0F),
		cover("frozen_peaks", Ground.SNOW, Ground.ICE, 0.3F, Trees.SPRUCE, 0.0F),
		cover("stony_peaks", Ground.STONE, Ground.STONE, 0.0F, Trees.SPRUCE, 0.0F),
		cover("mushroom_fields", Ground.MYCELIUM, Ground.MYCELIUM, 0.0F, Trees.LEAVES, 0.0F)
	);

	private static Map.Entry<String, Cover> woods(String biome, Trees trees, float share) {
		return cover(biome, Ground.GRASS, Ground.GRASS, 0.0F, trees, share);
	}

	private static Map.Entry<String, Cover> cover(String biome, Ground ground, Ground patch, float patches, Trees trees, float share) {
		return Map.entry(biome, new Cover(ground, patch, patches, trees, share));
	}

	private static final int CHERRY = 0xDFA9BE, PALE = 0x73766F, POPLAR = 0xB05020, MYCELIUM = 0x6F6365;
	// the clays of the badlands by height
	private static final int[] CLAYS = { 0x985E45, 0x985E45, 0x8C3C2F, 0x985E45, 0x985E45, 0xB88424, 0x985E45, 0x985E45, 0x9A5226, 0x985E45, 0xC8A898, 0x985E45 };

	/** A biome as the map shows it: its name, the colours it tints grass, leaves and water with (RGB) */
	static final class Look {
		private final Cover cover;
		private final int grass, foliage, water;
		private final boolean frozenRiver, frozenSea;
		// deserts and badlands keep their sand and clay on any slope
		private final boolean sandy;

		Look(String biome, int grass, int foliage, int water) {
			this.cover = COVERS.getOrDefault(biome, GRASSY);
			this.grass = grass;
			this.foliage = foliage;
			this.water = water;
			this.sandy = biome.equals("desert") || biome.endsWith("badlands");
			this.frozenRiver = biome.equals("frozen_river");
			this.frozenSea = biome.endsWith("frozen_ocean");
		}
	}

	/**
	 * A square of width x width points, "step" blocks apart, the first at minX, minZ. height: blocks above the water, at
	 * most 0 is under it
	 */
	static final class Land {
		final int width;
		final float step, minX, minZ;
		/** The preset's Ice Sheets: the share of the frozen seas under snowy floes, and how wide a floe is */
		final float iceSheets, floeSize;
		final float[] height;
		final Look[] look;
		/** Rivers and lakes, also where the point is on their bank: at a distance they are narrower than the points */
		final boolean[] fresh;
		/** Bare rock on a slope */
		final boolean[] rock;
		/** Cold enough for snow at its height */
		final boolean[] snow;

		Land(int width, float step, float minX, float minZ, float iceSheets, float floeSize) {
			int size = width * width;
			this.width = width;
			this.step = step;
			this.minX = minX;
			this.minZ = minZ;
			this.iceSheets = iceSheets;
			this.floeSize = floeSize;
			this.height = new float[size];
			this.look = new Look[size];
			this.fresh = new boolean[size];
			this.rock = new boolean[size];
			this.snow = new boolean[size];
		}
	}

	// from here on the points lie further apart than trees are wide: a wood is one colour with a grain
	private static final float FAR = 5.0F;
	// the distance of trees in a wood, blocks
	private static final float TREE = 6.5F;

	private MapPainter() {
	}

	/** ABGR, row by row */
	static int[] paint(Style style, Land land) {
		int n = land.width;
		float step = land.step;
		boolean far = step >= FAR;
		float[] rgb = new float[3], other = new float[3];
		// the ground and what stands on it, as the light meets it
		float[] top = new float[n * n];
		float[] trees = new float[n * n];
		// a grain of at least two points: a finer one flickers when the map is moved
		float grain = 2.0F * step;
		float treeHeight = far ? 1.6F * (float) Math.sqrt(step) : 5.0F;
		for(int z = 0; z < n; z++) {
			for(int x = 0; x < n; x++) {
				int i = z * n + x;
				float h = land.height[i];
				if(isWater(land, i, far)) {
					continue;
				}
				Cover cover = land.look[i].cover;
				if(cover.cover > 0.0F && !isRock(land, i)) {
					float worldX = land.minX + x * step, worldZ = land.minZ + z * step;
					trees[i] = far ? clamp((cover.cover - noise(worldX / grain, worldZ / grain, 1)) / 1.1F + 0.5F) : crown(worldX, worldZ, cover.cover);
				}
				top[i] = (far ? h : (float) Math.ceil(h)) + trees[i] * treeHeight;
			}
		}
		int[] colors = new int[n * n];
		for(int z = 0; z < n; z++) {
			for(int x = 0; x < n; x++) {
				int i = z * n + x;
				float worldX = land.minX + x * step, worldZ = land.minZ + z * step;
				Look look = land.look[i];
				float shade;
				if(isWater(land, i, far)) {
					water(style, land, i, look, worldX, worldZ, rgb);
					shade = 1.0F;
				} else {
					ground(style, land, i, look, worldX, worldZ, rgb);
					if(trees[i] > 0.0F) {
						trees(style, look, worldX, worldZ, Math.max(TREE, grain), other);
						mix(rgb, other, far ? trees[i] : Math.min(1.0F, 2.5F * trees[i]));
					}
					shade = light(style, top, n, x, z, step);
					// the leaves and blades of the blocks' pictures
					shade *= 1.0F + (hash(Math.round(worldX / step), Math.round(worldZ / step), 7) - 0.5F) * (0.05F + 0.13F * trees[i]);
					if(style == Style.XAERO) {
						shade *= 0.97F + 0.16F * clamp(land.height[i] / 220.0F);
					}
				}
				colors[i] = 0xFF000000 | channel(rgb[2] * shade) << 16 | channel(rgb[1] * shade) << 8 | channel(rgb[0] * shade);
			}
		}
		return colors;
	}

	private static boolean isWater(Land land, int i, boolean far) {
		return land.height[i] <= 0.0F || far && land.fresh[i];
	}

	private static boolean isRock(Land land, int i) {
		return land.rock[i] && !land.look[i].sandy;
	}

	private static void water(Style style, Land land, int i, Look look, float worldX, float worldZ, float[] rgb) {
		if(look.frozenRiver) {
			color(rgb, style.ice, 1.0F);
			return;
		}
		float depth = clamp(-land.height[i] / 60.0F);
		if(style == Style.JOURNEYMAP) {
			color(rgb, look.water, 0.78F - 0.14F * depth);
			for(int c = 0; c < 3; c++) {
				rgb[c] += 6.0F * (1.0F - depth);
			}
		} else {
			color(rgb, look.water, 0.52F - 0.1F * depth);
			float floor = 34.0F - 18.0F * depth + 14.0F * (noise(worldX / Math.max(7.0F, 2.0F * land.step), worldZ / Math.max(7.0F, 2.0F * land.step), 6) - 0.5F);
			rgb[0] += floor;
			rgb[1] += floor * 0.9F;
			rgb[2] += floor * 0.7F;
		}
		if(look.frozenSea) {
			ice(style, land, worldX, worldZ, rgb);
		}
	}

	// a frozen sea: patches of ice on the water, or the floes of the preset's Ice Sheets with the water between them
	private static void ice(Style style, Land land, float worldX, float worldZ, float[] rgb) {
		float[] ice = new float[3];
		color(ice, style.ice, 1.0F);
		float size = Math.max(40.0F, 3.0F * land.step);
		mix(rgb, ice, clamp((0.55F - noise(worldX / size, worldZ / size, 5)) / (land.step >= FAR ? 0.8F : 0.05F) + 0.5F));
		if(land.iceSheets > 0.0F) {
			color(ice, style.snow, 1.0F);
			float sheets = 260.0F;
			float share = clamp((land.iceSheets - noise(worldX / Math.max(sheets, size), worldZ / Math.max(sheets, size), 8)) / 0.1F + 0.5F);
			mix(rgb, ice, share * (land.step * 3.0F >= land.floeSize ? 0.88F : crack(worldX / land.floeSize, worldZ / land.floeSize) * land.floeSize > 1.5F ? 1.0F : 0.0F));
		}
	}

	// how far a point is from the line between its floe and the next (the units of x and z)
	private static float crack(float x, float z) {
		int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
		float first = 9.0F, second = 9.0F;
		for(int cz = z0 - 1; cz <= z0 + 1; cz++) {
			for(int cx = x0 - 1; cx <= x0 + 1; cx++) {
				float dx = cx + 0.15F + 0.7F * hash(cx, cz, 9) - x, dz = cz + 0.15F + 0.7F * hash(cx, cz, 10) - z;
				float distance = (float) Math.sqrt(dx * dx + dz * dz);
				if(distance < first) {
					second = first;
					first = distance;
				} else if(distance < second) {
					second = distance;
				}
			}
		}
		return (second - first) / 2.0F;
	}

	private static void ground(Style style, Land land, int i, Look look, float worldX, float worldZ, float[] rgb) {
		Cover cover = look.cover;
		Ground ground = cover.ground;
		if(isRock(land, i)) {
			ground = Ground.STONE;
		} else if(cover.patches > 0.0F) {
			float size = Math.max(14.0F, 2.5F * land.step);
			if(noise(worldX / size, worldZ / size, 2) < cover.patches) {
				ground = cover.patch;
			}
		}
		if(land.snow[i] && ground != Ground.ICE && !isRock(land, i)) {
			ground = Ground.SNOW;
		}
		switch(ground) {
			case GRASS -> color(rgb, look.grass, style.grass);
			case SAND -> color(rgb, style.sand, 1.0F);
			case RED_SAND -> color(rgb, style.redSand, 1.0F);
			case TERRACOTTA -> {
				float band = land.height[i] / 5.0F + 2.0F * noise(worldX / 90.0F, worldZ / 90.0F, 3);
				color(rgb, CLAYS[Math.floorMod((int) Math.floor(band), CLAYS.length)], style == Style.XAERO ? 1.05F : 1.0F);
			}
			case SNOW -> color(rgb, style.snow, 1.0F);
			case STONE -> color(rgb, style.stone, 1.0F);
			case PODZOL -> color(rgb, style.podzol, 1.0F);
			case MUD -> color(rgb, style.mud, 1.0F);
			case MYCELIUM -> color(rgb, MYCELIUM, 1.0F);
			case ICE -> color(rgb, style.ice, 1.0F);
		}
	}

	private static void trees(Style style, Look look, float worldX, float worldZ, float treeSize, float[] rgb) {
		switch(look.cover.trees) {
			case LEAVES -> color(rgb, look.foliage, style.leaves);
			case SPRUCE -> color(rgb, style.spruce, 1.0F);
			case BIRCH -> color(rgb, style.birch, 1.0F);
			case CHERRY -> color(rgb, CHERRY, 1.0F);
			case PALE -> color(rgb, PALE, 1.0F);
			case POPLAR -> color(rgb, POPLAR, 0.8F + 0.5F * noise(worldX / treeSize / 1.7F, worldZ / treeSize / 1.7F, 4));
		}
	}

	// how high a crown is above a point, 0 between the trees to 1 at a tree: trees a few blocks apart, not in rows, that
	// cover this share of the ground
	private static float crown(float worldX, float worldZ, float cover) {
		float x = worldX / TREE, z = worldZ / TREE;
		int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
		float trees = Math.min(1.0F, 1.6F * cover);
		float radius2 = (float) (-Math.log(1.0F - Math.min(0.9F, cover)) / (Math.PI * trees));
		float height = 0.0F;
		for(int cz = z0 - 1; cz <= z0 + 1; cz++) {
			for(int cx = x0 - 1; cx <= x0 + 1; cx++) {
				if(hash(cx, cz, 11) >= trees) {
					continue;
				}
				float dx = cx + hash(cx, cz, 12) - x, dz = cz + hash(cx, cz, 13) - z;
				float distance = (dx * dx + dz * dz) / radius2;
				if(distance < 1.0F) {
					height = Math.max(height, (1.0F - 0.65F * distance) * (0.7F + 0.3F * hash(cx, cz, 14)));
				}
			}
		}
		return height;
	}

	// how bright the ground is by its rise from the neighbours: up to the light, down away from it
	private static float light(Style style, float[] top, int n, int x, int z, float step) {
		int i = z * n + x;
		int west = x > 0 ? i - 1 : i, north = z > 0 ? i - n : i, both = x > 0 && z > 0 ? i - n - 1 : i;
		float h = top[i];
		// further apart the same mountain rises less from point to point for its distance: raised, or the map is flat
		float raise = (float) Math.pow(step, 0.42F) / step;
		if(style == Style.JOURNEYMAP) {
			float rise = ((h - top[west]) + (h - top[north]) + 0.8F * (h - top[both])) / 2.8F * raise;
			return rise >= 0.0F ? 1.0F + 0.3F * soft(rise) : 1.0F + 0.5F * soft(rise);
		}
		float rise = (0.7F * (h - top[north]) + 0.3F * (h - top[west])) * raise;
		return rise >= 0.0F ? 1.0F + 0.14F * soft(rise) : 1.0F + 0.36F * soft(rise);
	}

	// -1..1
	private static float soft(float value) {
		return value / (0.7F + Math.abs(value));
	}

	// 0..1, about evenly spread, smooth over one unit
	private static float noise(float x, float z, int salt) {
		int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
		float fx = x - x0, fz = z - z0;
		fx = fx * fx * (3.0F - 2.0F * fx);
		fz = fz * fz * (3.0F - 2.0F * fz);
		float a = hash(x0, z0, salt), b = hash(x0 + 1, z0, salt), c = hash(x0, z0 + 1, salt), d = hash(x0 + 1, z0 + 1, salt);
		float value = (a + (b - a) * fx) * (1.0F - fz) + (c + (d - c) * fx) * fz;
		// the mean of four values lies near the middle: spread it again
		return clamp(0.5F + (value - 0.5F) * 1.45F);
	}

	private static float hash(int x, int z, int salt) {
		int h = x * 0x1F1F1F1F ^ z * 0x5F356495 ^ salt * 0x27D4EB2F;
		h = (h ^ h >>> 15) * 0x2C1B3C6D;
		h = (h ^ h >>> 12) * 0x297A2D39;
		return ((h ^ h >>> 15) >>> 8) / (float) (1 << 24);
	}

	private static void color(float[] rgb, int color, float scale) {
		rgb[0] = (color >> 16 & 0xFF) * scale;
		rgb[1] = (color >> 8 & 0xFF) * scale;
		rgb[2] = (color & 0xFF) * scale;
	}

	private static void mix(float[] rgb, float[] other, float share) {
		for(int c = 0; c < 3; c++) {
			rgb[c] += (other[c] - rgb[c]) * share;
		}
	}

	private static float clamp(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	private static int channel(float value) {
		return Math.max(0, Math.min(255, Math.round(value)));
	}
}
