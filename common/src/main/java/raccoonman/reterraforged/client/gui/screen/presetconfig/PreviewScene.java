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
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;

/** A preset and seed ready to be drawn in one of the preview's modes, off the render thread */
record PreviewScene(GeneratorContext context, Preset preset, Levels levels, int topY, @Nullable PreviewBiomes biomes, RenderMode mode) {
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
		WorldSettings.Properties properties = preset.world().properties;
		job.check();
		GeneratorContext context = GeneratorContext.makeUncached(preset, noises, seed, factor, 0, PerformanceConfig.makeDefault().batchCount());
		PreviewBiomes biomes = mode == RenderMode.BIOMES ? PreviewBiomes.of(context.generator.getHeightmap(), registries) : null;
		return new PreviewScene(context, preset, new Levels(properties.terrainScaler(), properties.seaLevel), properties.worldHeight - 1, biomes, mode);
	}

	/** One tile around a place, a point every "zoom" blocks */
	Picture draw(Job job, float centerX, float centerZ, float zoom) {
		Tile tile = this.tile(job, centerX, centerZ, zoom);
		PreviewSlope slope = this.mode == RenderMode.SLOPE
			? new PreviewSlope(this.tile(job, centerX + PreviewSlope.STEP, centerZ, zoom), this.tile(job, centerX, centerZ + PreviewSlope.STEP, zoom), this.levels, this.preset.surface().erosion())
			: null;
		int width = tile.getBlockSize().size();
		int[] colors = new int[width * width];
		tile.iterate((cell, x, z) -> {
			colors[z * width + x] = slope != null && cell.height >= this.levels.water && this.levels.scale(cell.height) <= this.topY
				? slope.color(cell, x, z, centerX + (x - width / 2) * zoom, centerZ + (z - width / 2) * zoom)
				: this.mode.getColor(cell, this.levels, this.topY, this.biomes);
		});
		return new Picture(tile, colors, slope);
	}

	private Tile tile(Job job, float centerX, float centerZ, float zoom) {
		job.check();
		return job.join(this.context.generator.generateZoomed(centerX, centerZ, zoom, false));
	}

	/** The area of the preview with more points, in a new PNG file */
	Path save(Path folder, String name, int centerX, int centerZ, int zoom) throws IOException {
		Job job = new Job();
		float step = zoom / (float) SAVED_TILES;
		BufferedImage image = null;
		for(int tileZ = 0; tileZ < SAVED_TILES; tileZ++) {
			for(int tileX = 0; tileX < SAVED_TILES; tileX++) {
				int width = PresetEditorPage.Preview.SIZE;
				float offset = width * step;
				int[] colors = this.draw(job, centerX + (tileX - (SAVED_TILES - 1) / 2.0F) * offset, centerZ + (tileZ - (SAVED_TILES - 1) / 2.0F) * offset, step).colors();
				if(image == null) {
					image = new BufferedImage(width * SAVED_TILES, width * SAVED_TILES, BufferedImage.TYPE_INT_RGB);
				}
				for(int i = 0; i < colors.length; i++) {
					int abgr = colors[i];
					colors[i] = (abgr & 0xFF) << 16 | abgr & 0xFF00 | abgr >> 16 & 0xFF;
				}
				image.setRGB(tileX * width, tileZ * width, width, width, colors, 0, width);
			}
		}
		Files.createDirectories(folder);
		Path file = folder.resolve(name + ".png");
		for(int i = 1; Files.exists(file); i++) {
			file = folder.resolve(name + "-" + i + ".png");
		}
		ImageIO.write(image, "png", file.toFile());
		return file;
	}
}
