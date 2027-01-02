package raccoonman.reterraforged.mixin;

import java.util.Optional;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationStub;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.sky.FloatingLand;

// beside MixinStructure, which is on GenerationContext since 26.3
@Mixin(Structure.class)
public class MixinStructureFloating {
	// a floating world: no village half over the edge, no mineshaft in the open air
	@ModifyReturnValue(
		at = @At("RETURN"),
		method = "findValidGenerationPoint"
	)
	private Optional<GenerationStub> onFloatingLand(Optional<GenerationStub> point, GenerationContext generationContext) {
		if(point.isPresent() && (Object) generationContext.randomState() instanceof RTFRandomState rtfRandomState && rtfRandomState.generatorContext() != null) {
			FloatingLand land = rtfRandomState.generatorContext().generator.getHeightmap().floatingLand();
			Structure structure = (Structure) (Object) this;
			if(land != null && !land.holds(rtfRandomState.generatorContext(), point.get().position(), structure.step(), structure.terrainAdaptation())) {
				return Optional.empty();
			}
		}
		return point;
	}
}
