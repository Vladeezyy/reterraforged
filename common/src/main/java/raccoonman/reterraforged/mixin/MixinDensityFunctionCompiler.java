package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctionCompiler;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.densityfunction.RTFCompileContext;
import raccoonman.reterraforged.world.worldgen.densityfunction.SharedFunction;

// once for every function a random state is asked for, before the game optimizes it
@Mixin(DensityFunctionCompiler.class)
class MixinDensityFunctionCompiler {
	@Shadow
	@Final
	private DensityFunction.CompileContext context;

	@ModifyVariable(
		at = @At("HEAD"),
		method = "optimizeAndCompile",
		argsOnly = true,
		require = 1
	)
	private DensityFunction reterraforged$chooseShared(DensityFunction function) {
		RTFRandomState randomState = RTFCompileContext.randomState(this.context);
		return SharedFunction.resolve(function, randomState != null && !randomState.hasPresetGround());
	}
}
