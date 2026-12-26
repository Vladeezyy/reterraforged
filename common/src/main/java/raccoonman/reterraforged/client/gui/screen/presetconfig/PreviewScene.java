package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import raccoonman.reterraforged.client.gui.screen.presetconfig.PresetMaps.Job;
import raccoonman.reterraforged.config.PerformanceConfig;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.SurfaceSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.generation.TileGenerator;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;

/**
 * A preset and seed ready to be drawn in one of the preview's modes, off the render thread. coarse: the same land in tiles of
 * half as many points a side
 */
record PreviewScene(GeneratorContext context, TileGenerator coarse, Preset preset, Levels levels, int topY, @Nullable PreviewBiomes biomes, RenderMode mode) {
	/** A saved map is this many preview tiles wide */
	private static final int SAVED_TILES = 4;

	/** colors: ABGR, as the texture takes them */
	record Picture(Tile tile, int[] colors, @Nullable PreviewSlope slope) {
	}

	static PreviewScene of(Job job, Preset edited, RegistryAccess.Frozen registries, int seed, int factor, RenderMode mode) {
		job.check();
		HolderLookup.Provider provider = edited.buildPatch(registries);
		HolderGetter<Preset> presets = provider.lookupOrThrow(RTFRegistries.PRESET);
		HolderGetter<Noise> noises = provider.lookupOrThrow(RTFRegistries.NOISE);
		Preset preset = presets.getOrThrow(Preset.KEY).value();
		job.check();
		GeneratorContext context = GeneratorContext.makeUncached(preset, noises, seed, factor, 0, PerformanceConfig.makeDefault().batchCount());
		return of(context, preset, registries, mode);
	}

	/** Of a generator made already; preset: the one it was made from */
	static PreviewScene of(GeneratorContext context, Preset preset, RegistryAccess registries, RenderMode mode) {
		WorldSettings.Properties properties = preset.world().properties;
		PreviewBiomes biomes = mode.showsBiomes() ? PreviewBiomes.of(context.generator.getHeightmap(), registries) : null;
		return new PreviewScene(context, context.halfGenerator(), preset, new Levels(properties.terrainScaler(), properties.seaLevel), properties.worldHeight - 1, biomes, mode);
	}

	/** One tile around a place, a point every "zoom" blocks */
	Picture draw(Job job, float centerX, float centerZ, float zoom) {
		return this.draw(job, this.tile(job, centerX, centerZ, zoom), centerX, centerZ, zoom);
	}

	/** As above, of a tile made for that place already */
	Picture draw(Job job, Tile tile, float centerX, float centerZ, float zoom) {
		int width = tile.getBlockSize().size();
		if(this.mode.isWhole()) {
			MapSketch sketch = new MapSketch(this, width, centerX, centerZ, zoom);
			sketch.add(tile, this.slope(job, centerX, centerZ, zoom), 0, 0);
			job.check();
			return new Picture(tile, sketch.paint(), null);
		}
		PreviewSlope slope = this.slope(job, centerX, centerZ, zoom);
		int[] colors = new int[width * width];
		tile.iterate((cell, x, z) -> {
			colors[z * width + x] = slope != null && cell.height >= this.levels.water && this.levels.scale(cell.height) <= this.topY
				? slope.color(cell, x, z, centerX + (x - width / 2) * zoom, centerZ + (z - width / 2) * zoom)
				: this.mode.getColor(cell, this.levels, this.topY, this.biomes);
		});
		return new Picture(tile, colors, slope);
	}

	// null for the modes that do not show how steep the ground is. Two more tiles where the points lie too far apart to tell
	@Nullable
	private PreviewSlope slope(Job job, float centerX, float centerZ, float zoom) {
		SurfaceSettings.Erosion erosion = this.preset.surface().erosion();
		if(this.mode == RenderMode.SLOPE) {
			return new PreviewSlope(this.tile(job, centerX + PreviewSlope.STEP, centerZ, zoom), this.tile(job, centerX, centerZ + PreviewSlope.STEP, zoom), 1, this.levels, erosion);
		}
		if(this.mode != RenderMode.JOURNEYMAP && this.mode != RenderMode.XAERO) {
			return null;
		}
		if(zoom <= PreviewSlope.STEP) {
			return new PreviewSlope(zoom, this.levels, erosion);
		}
		// only for the bare rock: a quarter of the points, or these maps take three times as long as the others
		job.check();
		Tile east = job.join(this.coarse.generateZoomed(centerX + PreviewSlope.STEP, centerZ, 2.0F * zoom, false));
		job.check();
		Tile south = job.join(this.coarse.generateZoomed(centerX, centerZ + PreviewSlope.STEP, 2.0F * zoom, false));
		return new PreviewSlope(east, south, 2, this.levels, erosion);
	}

	private Tile tile(Job job, float centerX, float centerZ, float zoom) {
		job.check();
		return job.join(this.context.generator.generateZoomed(centerX, centerZ, zoom, false));
	}

	/** The area of the preview with more points, in a new PNG file */
	Path save(Path folder, String name, int centerX, int centerZ, int zoom) throws IOException {
		Job job = new Job();
		float step = zoom / (float) SAVED_TILES;
		int width = PresetEditorPage.Preview.SIZE, size = width * SAVED_TILES;
		float offset = width * step;
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
		MapSketch sketch = this.mode.isWhole() ? new MapSketch(this, size, centerX, centerZ, step) : null;
		for(int tileZ = 0; tileZ < SAVED_TILES; tileZ++) {
			for(int tileX = 0; tileX < SAVED_TILES; tileX++) {
				float x = centerX + (tileX - (SAVED_TILES - 1) / 2.0F) * offset, z = centerZ + (tileZ - (SAVED_TILES - 1) / 2.0F) * offset;
				if(sketch != null) {
					sketch.add(this.tile(job, x, z, step), this.slope(job, x, z, step), tileX * width, tileZ * width);
				} else {
					image.setRGB(tileX * width, tileZ * width, width, width, rgb(this.draw(job, x, z, step).colors()), 0, width);
				}
			}
		}
		if(sketch != null) {
			image.setRGB(0, 0, size, size, rgb(sketch.paint()), 0, size);
		}
		Files.createDirectories(folder);
		Path file = folder.resolve(name + ".png");
		for(int i = 1; Files.exists(file); i++) {
			file = folder.resolve(name + "-" + i + ".png");
		}
		ImageIO.write(image, "png", file.toFile());
		return file;
	}

	private static int[] rgb(int[] colors) {
		for(int i = 0; i < colors.length; i++) {
			int abgr = colors[i];
			colors[i] = (abgr & 0xFF) << 16 | abgr & 0xFF00 | abgr >> 16 & 0xFF;
		}
		return colors;
	}
}
