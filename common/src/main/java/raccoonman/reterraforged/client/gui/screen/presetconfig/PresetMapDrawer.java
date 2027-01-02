package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.Arrays;

import net.minecraft.core.RegistryAccess;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.biome.Humidity;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.sky.FloatingLand;

/**
 * A whole preset as a small picture for the preset list: 512 points of 25 blocks around the origin (the area the settings
 * pages' preview shows at its default zoom), in the look picked for the maps (MapStyles). Also the relief map: the land has
 * the colour of its climate (the biome type: snow, forest, steppe, desert), from 70 blocks above the sea the colour of its
 * height (rock, then snow), and is lit from the north-west, which is what shows the mountains and valleys the presets
 * differ in; the sea is darker with its depth, rivers and lakes are drawn, sea shores are sand.
 * Under it the land nearest to the origin from the air, seen at a slant: most presets have the same coasts and climates for a
 * seed, and differ in the shape of the land, which the map is too coarse for.
 */
public final class PresetMapDrawer {
	// 16 << 5 = 512 points a side
	private static final int TILE_CHUNKS = 5;
	public static final int SIZE = 16 << TILE_CHUNKS;
	// blocks per point: 12800 blocks a side, as the preview's default (256 points of 50)
	private static final float ZOOM = 25.0F;
	/** The rows of the view from the air, below the map's */
	public static final int VIEW = 288;
	// its blocks per point, the pixels a point further back lies higher, and how many times higher than wide the land is drawn
	private static final float VIEW_ZOOM = 4.5F, SLANT = 0.46F, RAISE = 1.5F;
	private static final float VOID = Float.NEGATIVE_INFINITY;
	// the floating land in the view: how many pixels of rock show under its edge, and their colour
	private static final int THICK = 11, ROCK = 0xFF5E6266;
	private static final int SKY = 0xFFE8BE96, HORIZON = 0xFFF6E6D2;

	private PresetMapDrawer() {
	}

	/** What a picture is made of, taken on the render thread: a copy of the preset, the screen's frozen registries */
	public record Input(Preset preset, RegistryAccess.Frozen registries, long seed, RenderMode style) {
	}

	/** The picture's pixels, ABGR as NativeImage takes them, row by row */
	public static int[] draw(Input input, PresetMaps.Job job) {
		int seed = GeneratorContext.terrainSeed(input.seed(), input.preset());
		PreviewScene scene = PreviewScene.of(job, input.preset(), input.registries(), seed, TILE_CHUNKS, input.style());
		PreviewScene.Picture map = scene.draw(job, 0.0F, 0.0F, ZOOM);
		int[] picture = Arrays.copyOf(map.colors(), SIZE * (SIZE + VIEW));
		int width = Math.round(SIZE * VIEW_ZOOM / ZOOM);
		int corner = nearestLand(SIZE, heights(map.tile(), scene.levels()), width);
		int left = corner % SIZE, top = corner / SIZE;
		PreviewScene.Picture land = scene.draw(job, (left + width / 2.0F - SIZE / 2.0F) * ZOOM, (top + width / 2.0F - SIZE / 2.0F) * ZOOM, VIEW_ZOOM);
		view(SIZE, VIEW, heights(land.tile(), scene.levels()), land.colors(), picture, SIZE * SIZE);
		frame(picture, left, top, width);
		return picture;
	}

	// blocks above the sea; VOID where a floating world has no land
	private static float[] heights(Tile tile, Levels levels) {
		int width = tile.getBlockSize().size();
		float[] heights = new float[width * width];
		tile.iterate((cell, x, z) -> heights[z * width + x] = FloatingLand.isVoid(cell) ? VOID : (cell.height - levels.water) * levels.worldHeight);
		return heights;
	}

	/** The corner (z * n + x) of the square of "width" points nearest to the middle that is land but for a tenth, or has the most */
	static int nearestLand(int n, float[] height, int width) {
		int[] land = new int[(n + 1) * (n + 1)];
		for (int z = 0; z < n; z++) {
			for (int x = 0; x < n; x++) {
				land[(z + 1) * (n + 1) + x + 1] = land[z * (n + 1) + x + 1] + land[(z + 1) * (n + 1) + x] - land[z * (n + 1) + x] + (height[z * n + x] > 0.0F ? 1 : 0);
			}
		}
		int enough = width * width * 9 / 10, best = 0, most = -1, nearest = Integer.MAX_VALUE;
		for (int z = 0; z + width <= n; z += 8) {
			for (int x = 0; x + width <= n; x += 8) {
				int count = Math.min(enough, land[(z + width) * (n + 1) + x + width] - land[z * (n + 1) + x + width] - land[(z + width) * (n + 1) + x] + land[z * (n + 1) + x]);
				int dx = 2 * x + width - n, dz = 2 * z + width - n, distance = dx * dx + dz * dz;
				if (count > most || count == most && distance < nearest) {
					most = count;
					nearest = distance;
					best = z * n + x;
				}
			}
		}
		return best;
	}

	/** The n x n points from the south and above into the rows of "picture" from "start" on: near land hides what is behind it */
	static void view(int n, int rows, float[] height, int[] colors, int[] picture, int start) {
		float raise = RAISE / VIEW_ZOOM, front = 0.0F;
		// the highest ground in front touches the lower edge: what stands higher would be seen from below the land
		for (int x = 0; x < n; x++) {
			front = Math.max(front, height[(n - 1) * n + x] * raise);
		}
		for (int y = 0; y < rows; y++) {
			Arrays.fill(picture, start + y * n, start + (y + 1) * n, y < rows / 8 ? blend(SKY, HORIZON, 8.0F * y / rows) : HORIZON);
		}
		boolean[] seen = new boolean[rows];
		for (int x = 0; x < n; x++) {
			if (hasVoid(n, height, x)) {
				floating(n, rows, height, colors, picture, start, x, front, seen);
				continue;
			}
			int drawn = rows;
			for (int z = n - 1; z >= 0 && drawn > 0; z--) {
				int y = Math.max(0, Math.round(rows - 1 + front - (n - 1 - z) * SLANT - Math.max(0.0F, height[z * n + x]) * raise));
				// far land fades into the sky
				int color = blend(colors[z * n + x], HORIZON, 0.3F * (n - 1 - z) / n);
				for (; drawn > y; drawn--) {
					picture[start + (drawn - 1) * n + x] = color;
				}
			}
		}
	}

	private static boolean hasVoid(int n, float[] height, int x) {
		for (int z = 0; z < n; z++) {
			if (height[z * n + x] == VOID) return true;
		}
		return false;
	}

	// a column of the view with air in it: the land is a slab, and what lies further off shows under it
	private static void floating(int n, int rows, float[] height, int[] colors, int[] picture, int start, int x, float front, boolean[] seen) {
		Arrays.fill(seen, false);
		for (int z = n - 1; z >= 0; z--) {
			float h = height[z * n + x];
			if (h == VOID) continue;
			int y = Math.max(0, Math.round(rows - 1 + front - (n - 1 - z) * SLANT - Math.max(0.0F, h) * RAISE / VIEW_ZOOM));
			for (int row = y; row < Math.min(rows, y + THICK); row++) {
				if (seen[row]) continue;
				seen[row] = true;
				picture[start + row * n + x] = blend(row < y + 2 ? colors[z * n + x] : ROCK, HORIZON, 0.3F * (n - 1 - z) / n);
			}
		}
	}

	// where the view is, on the map
	private static void frame(int[] picture, int left, int top, int width) {
		for (int i = 0; i < width; i++) {
			for (int line = 0; line < 2; line++) {
				picture[(top + line) * SIZE + left + i] = -1;
				picture[(top + width - 1 - line) * SIZE + left + i] = -1;
				picture[(top + i) * SIZE + left + line] = -1;
				picture[(top + i) * SIZE + left + width - 1 - line] = -1;
			}
		}
	}

	private static int blend(int a, int b, float share) {
		return abgr((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * share, (a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * share, (a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * share);
	}

	private static final int SNOWY = 0xE6ECF2;

	// the colour of a cell's climate on the map, RGB: a forest climate that the Forests slider made plains (the driest
	// humidity of its pairs) has the grassland's colour, so the slider shows on the map
	static int climateColor(Cell cell) {
		if ((cell.biome == BiomeType.TEMPERATE_FOREST || cell.biome == BiomeType.TEMPERATE_RAINFOREST) && cell.moisture == Humidity.LEVEL_1.mid()) {
			return climateColor(BiomeType.GRASSLAND);
		}
		return climateColor(cell.biome);
	}

	// the colour a biome type has on the map, RGB
	static int climateColor(BiomeType type) {
		if (type == null) {
			return 0x548C42;
		}
		return switch (type) {
			case TROPICAL_RAINFOREST -> 0x2E7036;
			case SAVANNA -> 0xACA654;
			case DESERT -> 0xD8BE80;
			case TEMPERATE_RAINFOREST -> 0x3A7842;
			case TEMPERATE_FOREST -> 0x548C42;
			case GRASSLAND -> 0x7EA652;
			case COLD_STEPPE -> 0xA4A88C;
			case STEPPE -> 0xB2B06C;
			case TAIGA -> 0x48765C;
			case TUNDRA -> SNOWY;
			case ALPINE -> 0xA8A0AC;
		};
	}

	// the colours of the heights where they take over from the climate (blocks above the sea), and of the sea's depths
	private static final float[] HIGH_AT = {110.0F, 150.0F, 190.0F, 230.0F};
	private static final int[] HIGH = {0xAA9668, 0x967C60, 0x96908C, 0xECEEF2};
	private static final float[] SEA_AT = {-110.0F, -60.0F, -25.0F, -8.0F, 0.0F};
	private static final int[] SEA = {0x0E1C54, 0x163484, 0x265CB2, 0x4084D0, 0x68A8E2};
	private static final int SAND = 0xD8CC96;
	private static final int FRESH_WATER = 0x4E8CD6;

	/**
	 * The relief map of n x n cells of "step" blocks: heights in blocks above the sea (the sea 0 and below), the
	 * climate's colour (RGB), mountain terrain, rivers and lakes. ABGR
	 */
	static int[] relief(int n, float step, float[] height, int[] climate, boolean[] mountain, boolean[] river) {
		// the climates run into each other over a few cells: their borders in the world are not lines either
		float[][] tint = new float[3][];
		for (int c = 0; c < 3; c++) {
			float[] channel = new float[n * n];
			int shift = 16 - 8 * c;
			for (int i = 0; i < channel.length; i++) {
				channel[i] = climate[i] >> shift & 0xFF;
			}
			tint[c] = blur(n, channel, 2);
		}
		boolean[] nearSea = nearSea(n, height, 2);
		int[] colors = new int[n * n];
		float[] rgb = new float[3];
		for (int z = 0; z < n; z++) {
			for (int x = 0; x < n; x++) {
				int i = z * n + x;
				float h = height[i];
				if (h <= 0.0F) {
					colors[i] = abgr(ramp(SEA_AT, SEA, h, 0), ramp(SEA_AT, SEA, h, 1), ramp(SEA_AT, SEA, h, 2));
					continue;
				}
				if (river[i]) {
					color(rgb, FRESH_WATER);
				} else if (h < 3.0F && nearSea[i] && !mountain[i] && climate[i] != SNOWY) {
					color(rgb, SAND);
				} else {
					// lowlands a little brighter with their height; from 70 blocks the colour of the height comes in,
					// but snowy land stays white on its mountains
					float low = 0.9F + 0.2F * clamp(h / 70.0F);
					float brightness = (tint[0][i] + tint[1][i] + tint[2][i]) / 3.0F;
					float high = clamp((h - 70.0F) / 50.0F) * (1.0F - clamp((brightness - 200.0F) / 30.0F));
					for (int c = 0; c < 3; c++) {
						rgb[c] = tint[c][i] * low * (1.0F - high) + ramp(HIGH_AT, HIGH, h, c) * high;
					}
				}
				// lit from the north-west; the sea is flat
				float west = Math.max(0.0F, height[z * n + Math.max(x - 1, 0)]), east = Math.max(0.0F, height[z * n + Math.min(x + 1, n - 1)]);
				float north = Math.max(0.0F, height[Math.max(z - 1, 0) * n + x]), south = Math.max(0.0F, height[Math.min(z + 1, n - 1) * n + x]);
				float nx = -(east - west) / (2.0F * step) * 2.2F, nz = -(south - north) / (2.0F * step) * 2.2F;
				float light = (nx * -0.5F + nz * -0.5F + 0.7071F) / (float) Math.sqrt(nx * nx + nz * nz + 1.0F);
				float shade = Math.max(0.45F, Math.min(1.35F, 1.0F + (light - 0.7071F) * 1.9F));
				colors[i] = abgr(rgb[0] * shade, rgb[1] * shade, rgb[2] * shade);
			}
		}
		return colors;
	}

	private static void color(float[] rgb, int color) {
		rgb[0] = color >> 16 & 0xFF;
		rgb[1] = color >> 8 & 0xFF;
		rgb[2] = color & 0xFF;
	}

	private static float clamp(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	private static int abgr(float r, float g, float b) {
		return 0xFF000000 | channel(b) << 16 | channel(g) << 8 | channel(r);
	}

	private static int channel(float value) {
		return Math.max(0, Math.min(255, Math.round(value)));
	}

	// channel c (0 red, 1 green, 2 blue) of the colour at "value" on a scale of colours at rising values
	static float ramp(float[] at, int[] colors, float value, int c) {
		int shift = 16 - 8 * c;
		if (value <= at[0]) {
			return colors[0] >> shift & 0xFF;
		}
		for (int i = 1; i < at.length; i++) {
			if (value <= at[i]) {
				float t = (value - at[i - 1]) / (at[i] - at[i - 1]);
				return (colors[i - 1] >> shift & 0xFF) * (1.0F - t) + (colors[i] >> shift & 0xFF) * t;
			}
		}
		return colors[colors.length - 1] >> shift & 0xFF;
	}

	// the mean of the (2 * radius + 1) cells around each, along the rows and then the columns; the edge cells repeat
	static float[] blur(int n, float[] values, int radius) {
		float[] rows = new float[n * n];
		float[] out = new float[n * n];
		int count = 2 * radius + 1;
		for (int z = 0; z < n; z++) {
			for (int x = 0; x < n; x++) {
				float sum = 0.0F;
				for (int d = -radius; d <= radius; d++) {
					sum += values[z * n + Math.max(0, Math.min(n - 1, x + d))];
				}
				rows[z * n + x] = sum / count;
			}
		}
		for (int z = 0; z < n; z++) {
			for (int x = 0; x < n; x++) {
				float sum = 0.0F;
				for (int d = -radius; d <= radius; d++) {
					sum += rows[Math.max(0, Math.min(n - 1, z + d)) * n + x];
				}
				out[z * n + x] = sum / count;
			}
		}
		return out;
	}

	// the cells with the sea within "radius" cells (a square)
	static boolean[] nearSea(int n, float[] height, int radius) {
		boolean[] rows = new boolean[n * n];
		boolean[] out = new boolean[n * n];
		for (int z = 0; z < n; z++) {
			for (int x = 0; x < n; x++) {
				for (int d = -radius; d <= radius && !rows[z * n + x]; d++) {
					rows[z * n + x] = height[z * n + Math.max(0, Math.min(n - 1, x + d))] <= 0.0F;
				}
			}
		}
		for (int z = 0; z < n; z++) {
			for (int x = 0; x < n; x++) {
				for (int d = -radius; d <= radius && !out[z * n + x]; d++) {
					out[z * n + x] = rows[Math.max(0, Math.min(n - 1, z + d)) * n + x];
				}
			}
		}
		return out;
	}
}
