package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.Map;

import com.google.common.collect.ImmutableMap;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.densityfunction.CellSampler;

/**
 * The preview's Biomes mode: the vanilla overworld biome that a cell's climate picks in vanilla's biome table, as the
 * world's biome source gets that climate (CellSampler's fields). Biome mods and ReTerraForged's own swaps after the table
 * (the highest swamps, the fake water biomes' beaches) are not shown: it shows what the climate sliders do.
 */
record PreviewBiomes(Heightmap heightmap, Climate.ParameterList<Holder<Biome>> table) {

	// the overworld's biome table of the world being made (its registries), null without one
	static PreviewBiomes of(Heightmap heightmap, RegistryAccess registries) {
		return registries.lookup(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
			.flatMap(lookup -> lookup.get(MultiNoiseBiomeSourceParameterLists.OVERWORLD))
			.map(holder -> new PreviewBiomes(heightmap, holder.value().parameters()))
			.orElse(null);
	}

	// the biome at the surface (depth 0) of the cell's column
	ResourceKey<Biome> biome(Cell cell) {
		return this.holder(cell).unwrapKey().orElse(Biomes.PLAINS);
	}

	Holder<Biome> holder(Cell cell) {
		Climate.TargetPoint target = Climate.target(
			cell.temperature,
			cell.moisture,
			CellSampler.Field.CONTINENT.read(cell, this.heightmap),
			CellSampler.Field.EROSION.read(cell, this.heightmap),
			0.0F,
			CellSampler.Field.WEIRDNESS.read(cell, this.heightmap)
		);
		return this.table.findValue(target);
	}

	// the colour of a biome on the map, RGB: close to its look in the game (grass, sand, snow, terracotta)
	static int color(ResourceKey<Biome> biome) {
		String name = path(biome);
		Integer color = COLORS.get(name);
		return color != null ? color : 0x808080 ^ (name.hashCode() & 0x3F3F3F);
	}

	static String path(ResourceKey<Biome> biome) {
		return biome.identifier().getPath();
	}

	private static final Map<String, Integer> COLORS = ImmutableMap.<String, Integer>builder()
		.put("plains", 0x8DB360)
		.put("sunflower_plains", 0xB5DB88)
		.put("snowy_plains", 0xF0F4F8)
		.put("ice_spikes", 0xB4DCDC)
		.put("desert", 0xFA9418)
		.put("swamp", 0x07F9B2)
		.put("mangrove_swamp", 0x2CCC8E)
		.put("forest", 0x056621)
		.put("flower_forest", 0x2D8E49)
		.put("birch_forest", 0x307444)
		.put("dark_forest", 0x40511A)
		.put("old_growth_birch_forest", 0x589C6C)
		.put("old_growth_pine_taiga", 0x596651)
		.put("old_growth_spruce_taiga", 0x818E79)
		.put("taiga", 0x0B6659)
		.put("snowy_taiga", 0x31554A)
		.put("savanna", 0xBDB25F)
		.put("savanna_plateau", 0xA79D64)
		.put("windswept_hills", 0x606060)
		.put("windswept_gravelly_hills", 0x888888)
		.put("windswept_forest", 0x507050)
		.put("windswept_savanna", 0xE5DA87)
		.put("jungle", 0x537B09)
		.put("sparse_jungle", 0x628B17)
		.put("bamboo_jungle", 0x768E14)
		.put("badlands", 0xD94515)
		.put("eroded_badlands", 0xFF6D3D)
		.put("wooded_badlands", 0xB09765)
		.put("meadow", 0x60A445)
		.put("cherry_grove", 0xFFB7D5)
		.put("grove", 0x47726C)
		.put("snowy_slopes", 0xC4C4C4)
		.put("frozen_peaks", 0xA0A0FF)
		.put("jagged_peaks", 0xDCDCC8)
		.put("stony_peaks", 0x7B8F74)
		.put("stony_shore", 0xA2A284)
		.put("beach", 0xFADE55)
		.put("snowy_beach", 0xFAF0C0)
		.put("mushroom_fields", 0xFF00FF)
		.put("river", 0x0000FF)
		.put("frozen_river", 0xA0A0FF)
		.put("ocean", 0x000070)
		.put("deep_ocean", 0x000030)
		.put("warm_ocean", 0x0000AC)
		.put("lukewarm_ocean", 0x000090)
		.put("deep_lukewarm_ocean", 0x000040)
		.put("cold_ocean", 0x202070)
		.put("deep_cold_ocean", 0x202038)
		.put("frozen_ocean", 0x7070D6)
		.put("deep_frozen_ocean", 0x404090)
		.build();
}
