package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.level.levelgen.structure.Structure;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.WorldLookup;

@Mixin(Structure.GenerationContext.class)
class MixinStructureGenerationContext {

	// 26.3: whether a structure's biome is anywhere in the column. An explorer map asks this for thousands of places on
	// the server thread: like a base column query it computes the cells, except during structure generation. It read the
	// tiles, a whole tile with its erosion generated for nearly every place, and opening a chest hung the server (#56)
	@WrapMethod(method = "couldStructureExistInColumn")
	private boolean couldStructureExistInColumn(int blockX, int blockZ, int minBlockY, int maxBlockY, Operation<Boolean> original) {
		WorldLookup.beginBaseColumn();
		try {
			return original.call(blockX, blockZ, minBlockY, maxBlockY);
		} finally {
			WorldLookup.endBaseColumn();
		}
	}
}
