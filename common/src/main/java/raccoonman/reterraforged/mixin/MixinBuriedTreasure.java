package raccoonman.reterraforged.mixin;

import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationStub;
import net.minecraft.world.level.levelgen.structure.structures.BuriedTreasureStructure;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.WorldLookup;

// The search for a treasure (maps, /locate) asks every candidate chunk for its ground height, the whole noise column, and
// then finds no beach there. The preset's own height tells at once that a place far above or below the sea has none.
// Chunks being generated are not touched: the treasures of the world stay where they were
@Mixin(BuriedTreasureStructure.class)
class MixinBuriedTreasure {
	private static final int FAR_FROM_THE_SEA = 32;

	@Inject(method = "findGenerationPoint", at = @At("HEAD"), cancellable = true)
	private void skipPlacesWithoutBeach(GenerationContext context, CallbackInfoReturnable<Optional<GenerationStub>> callback) {
		if(WorldLookup.inStructureGeneration() || !((Object) context.randomState() instanceof RTFRandomState rtf)) {
			return;
		}
		GeneratorContext generator = rtf.generatorContext();
		if(generator == null) {
			return;
		}
		Cell cell = new Cell();
		generator.lookup.applyCell(cell.reset(), context.chunkPos().getMiddleBlockX(), context.chunkPos().getMiddleBlockZ(), false);
		if(Math.abs(generator.levels.scale(cell.height) - generator.levels.waterY) > FAR_FROM_THE_SEA) {
			callback.setReturnValue(Optional.empty());
		}
	}
}
