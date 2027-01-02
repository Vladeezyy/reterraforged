package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.IdentityHashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import raccoonman.reterraforged.client.gui.screen.presetconfig.MapPainter.Land;
import raccoonman.reterraforged.client.gui.screen.presetconfig.MapPainter.Look;
import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.world.worldgen.AltitudeCooling;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.sky.FloatingLand;

/**
 * The land of one tile, or of several side by side, for the modes that draw it as a whole (RenderMode.isWhole): their
 * light and their patterns go on from tile to tile.
 */
final class MapSketch {
	// as RenderMode: land above the world's top, cut flat there
	private static final int TOO_HIGH = 0xFFC81EE6;
	private static final Look PLAINS = new Look("plains", 0x91BD59, 0x77AB2F, 0x3F76E4);
	// vanilla: from this height on a biome is colder by 0.05 in 40 blocks, and below 0.15 it snows
	private static final int COOLING_START = 80;
	private static final float COOLING = 0.05F / 40.0F, SNOW = 0.15F;

	private final PreviewScene scene;
	private final Land land;
	private final float cooling;
	private final Map<Holder<Biome>, Look> looks = new IdentityHashMap<>();
	private final boolean[] tooHigh, empty;
	// the relief map's
	private final int[] climate;
	private final boolean[] mountain;

	/** width points a side, zoom blocks apart, around a place */
	MapSketch(PreviewScene scene, int width, float centerX, float centerZ, float zoom) {
		MiscellaneousSettings miscellaneous = scene.preset().miscellaneous();
		this.scene = scene;
		this.land = new Land(width, zoom, centerX - width / 2 * zoom, centerZ - width / 2 * zoom, miscellaneous.iceSheets, miscellaneous.iceSheetSize);
		this.cooling = COOLING * AltitudeCooling.of(scene.preset());
		this.tooHigh = new boolean[width * width];
		this.empty = new boolean[width * width];
		this.climate = new int[width * width];
		this.mountain = new boolean[width * width];
	}

	/** A tile whose first point is left, top of the picture; slope: null for a map without bare rock */
	void add(Tile tile, @Nullable PreviewSlope slope, int left, int top) {
		Land land = this.land;
		Levels levels = this.scene.levels();
		PreviewBiomes biomes = this.scene.biomes();
		tile.iterate((cell, x, z) -> {
			int i = (top + z) * land.width + left + x;
			int y = levels.scale(cell.height);
			land.height[i] = (cell.height - levels.water) * levels.worldHeight;
			land.fresh[i] = cell.terrain.isRiver() || cell.terrain.isLake();
			this.tooHigh[i] = y > this.scene.topY();
			this.empty[i] = FloatingLand.isVoid(cell);
			if(slope == null) {
				this.climate[i] = PresetMapDrawer.climateColor(cell);
				this.mountain[i] = cell.terrain.isMountain();
				return;
			}
			land.rock[i] = land.height[i] > 0.0F && slope.isRock(tile, x, z, land.minX + (left + x) * land.step, land.minZ + (top + z) * land.step);
			if(biomes == null) {
				land.look[i] = PLAINS;
				return;
			}
			Holder<Biome> biome = biomes.holder(cell);
			land.look[i] = this.looks.computeIfAbsent(biome, MapSketch::look);
			land.snow[i] = biome.value().getBaseTemperature() - Math.max(0, y - COOLING_START) * this.cooling < SNOW;
		});
	}

	private static Look look(Holder<Biome> holder) {
		Biome biome = holder.value();
		return new Look(PreviewBiomes.path(holder.unwrapKey().orElse(Biomes.PLAINS)), biome.getGrassColor(0.0, 0.0), biome.getFoliageColor(), biome.getWaterColor());
	}

	/** ABGR, row by row */
	int[] paint() {
		Land land = this.land;
		int[] colors = switch(this.scene.mode()) {
			case JOURNEYMAP -> MapPainter.paint(MapPainter.Style.JOURNEYMAP, land);
			case XAERO -> MapPainter.paint(MapPainter.Style.XAERO, land);
			default -> PresetMapDrawer.relief(land.width, land.step, land.height, this.climate, this.mountain, land.fresh);
		};
		for(int i = 0; i < colors.length; i++) {
			if(this.tooHigh[i]) {
				colors[i] = TOO_HIGH;
			} else if(this.empty[i]) {
				colors[i] = RenderMode.VOID;
			}
		}
		return colors;
	}
}
