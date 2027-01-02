package raccoonman.reterraforged.mixin.distanthorizons;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import raccoonman.reterraforged.compat.distanthorizons.FarLand;
import raccoonman.reterraforged.mixin.MaterialRuleContextAccessor;

// Distant Horizons 3.5+, optional (require = 0): the ground of one far column, right after Minecraft's surface rules
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.blockFinder.DhRoughSurfaceBlockFinder$Request", remap = false)
class MixinRoughSurfaceBlockRequest {
	@Shadow(remap = false)
	private MaterialRuleContext ruleContext;
	@Shadow(remap = false)
	public BlockState blockState;

	// the strata rule (StrataRule) gives nothing outside of a chunk's terrain otherwise
	@WrapMethod(method = "compileSurfaceRules", require = 0)
	private void reterraforged$compileRules(Operation<Void> original) {
		FarLand.compileRules(original::call);
	}

	@Inject(method = "calculateSurfaceBlock", at = @At("HEAD"), require = 0)
	private void reterraforged$column(Holder<Biome> biome, int blockX, int blockZ, int yAboveSurface, int yAboveWater, int gradientX, int gradientZ, CallbackInfo callback) {
		if (this.ruleContext != null) FarLand.column(((MaterialRuleContextAccessor) (Object) this.ruleContext).reterraforged$randomState(), blockX, blockZ);
	}

	@Inject(method = "runSurfaceRules", at = @At("RETURN"), require = 0)
	private void reterraforged$erode(Holder<Biome> biome, int blockX, int blockZ, int yAboveSurface, int yAboveWater, int gradientX, int gradientZ, CallbackInfo callback) {
		if (this.blockState != null) {
			this.blockState = FarLand.ground(((MaterialRuleContextAccessor) (Object) this.ruleContext).reterraforged$randomState(), biome, blockX, blockZ, yAboveSurface, gradientX, gradientZ, this.blockState);
		}
	}
}
