package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;

// A shipwreck's map leads to a buried treasure within 50 chunks, else the map is empty. The treasure is on beaches, and the
// preset's oceans are wider than vanilla's: only 9 of 25 shipwrecks had one that near (vanilla 21, with 150 chunks 22). Only
// in a world of the preset and only for treasure maps; the search goes outwards and stops at the first treasure, and
// MixinBuriedTreasure keeps the far ones cheap
@Mixin(ServerLevel.class)
class MixinTreasureMapSearch {
	private static final int TREASURE_SEARCH_RADIUS = 150;

	@ModifyVariable(method = "findNearestMapStructure", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int searchTreasureFurther(int radius, TagKey<Structure> tag, BlockPos pos, int originalRadius, boolean skipKnown) {
		if(radius < TREASURE_SEARCH_RADIUS && tag == StructureTags.ON_TREASURE_MAPS
			&& (Object) ((ServerLevel) (Object) this).getChunkSource().randomState() instanceof RTFRandomState rtf && rtf.generatorContext() != null) {
			return TREASURE_SEARCH_RADIUS;
		}
		return radius;
	}
}
