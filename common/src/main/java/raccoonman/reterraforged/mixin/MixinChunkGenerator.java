package raccoonman.reterraforged.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.WorldLookup;

@Mixin(ChunkGenerator.class)
class MixinChunkGenerator {

	// the structure starts of a chunk being generated read the tiles (WorldLookup.inStructureGeneration). 26.4:
	// createStructures only picks the structure sets on the calling thread and generates their starts in this method
	// on a background thread, so the mark goes here (around createStructures it was on the wrong thread)
	@WrapMethod(method = "createStructuresForSets")
	private ChunkAccess createStructuresForSets(List<Holder<StructureSet>> structureSets, HolderGetter.Provider registryAccess, ChunkGeneratorStructureState structureState, StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager templateManager, ResourceKey<Level> levelKey, Operation<ChunkAccess> original) {
		WorldLookup.beginStructureGeneration();
		try {
			return original.call(structureSets, registryAccess, structureState, structureManager, chunk, templateManager, levelKey);
		} finally {
			WorldLookup.endStructureGeneration();
		}
	}
}
