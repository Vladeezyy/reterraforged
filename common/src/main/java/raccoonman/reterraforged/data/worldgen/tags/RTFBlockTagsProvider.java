package raccoonman.reterraforged.data.worldgen.tags;

import net.minecraft.tags.TagKey;
import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.tags.RTFBlockTags;

public class RTFBlockTagsProvider extends TagsProvider<Block> {
	private final Preset preset;
	
	public RTFBlockTagsProvider(Preset preset, PackOutput packOutput, CompletableFuture<Provider> completableFuture) {
		super(packOutput, Registries.BLOCK, completableFuture);

		this.preset = preset;
	}

	@Override
	protected void addTags(HolderLookup.Provider provider) {
		this.tag(RTFBlockTags.SOIL).add(key(Blocks.DIRT), key(Blocks.COARSE_DIRT));
		this.tag(RTFBlockTags.CLAY).add(key(Blocks.CLAY));
		this.tag(RTFBlockTags.SEDIMENT).add(key(Blocks.SAND), key(Blocks.GRAVEL));
		// the vanilla blocks of the substrate_overworld tag by name (#40): other mods put their own surface blocks in it,
		// and the erosion turned them to the strata's rock on slopes, Regions Unexplored's chalk grass on its Chalk Cliffs.
		// A datapack may add a mod's block to this tag. Regions Unexplored's peat and
		// silt are soil like vanilla's (#74): rock on steep slopes
		this.tag(RTFBlockTags.ERODIBLE).add(key(Blocks.SNOW_BLOCK)).add(key(Blocks.POWDER_SNOW)).add(key(Blocks.GRAVEL)).add(key(Blocks.DIRT), key(Blocks.COARSE_DIRT), key(Blocks.ROOTED_DIRT), key(Blocks.MUD), key(Blocks.MUDDY_MANGROVE_ROOTS), key(Blocks.MOSS_BLOCK), key(Blocks.PALE_MOSS_BLOCK), key(Blocks.GRASS_BLOCK), key(Blocks.PODZOL), key(Blocks.MYCELIUM))
			.addOptionalTag(TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("regions_unexplored", "peat/substrate")))
			.addOptionalTag(TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("regions_unexplored", "silt/substrate")));
		
		// the rock of the strata: vanilla's ore-bearing stones, and the overworld stones of other mods as optional entries
		// (nothing changes without them); "Ore Compatible Stone Only" keeps those ores generate in (StrataRule.Strata)
		this.tag(RTFBlockTags.ROCK).add(key(Blocks.GRANITE), key(Blocks.ANDESITE), key(Blocks.STONE), key(Blocks.DIORITE))
			.addOptional(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("quark", "jasper")))
			.addOptional(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("quark", "limestone")))
			.addOptional(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("quark", "shale")));
		this.tag(RTFBlockTags.ORE_COMPATIBLE).addOptionalTag(BlockTags.STONE_ORE_REPLACEABLES).addOptionalTag(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
	}

	// 26.2: tag appenders take registry keys
	private static ResourceKey<Block> key(Block block) {
		return block.builtInRegistryHolder().key();
	}
}
