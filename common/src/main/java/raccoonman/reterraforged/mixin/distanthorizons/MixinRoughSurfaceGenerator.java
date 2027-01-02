package raccoonman.reterraforged.mixin.distanthorizons;

import java.util.ArrayList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;

import raccoonman.reterraforged.compat.distanthorizons.FarLand;

// the columns of a floating world end where its land does
@Pseudo
@Mixin(targets = {
	"com.seibel.distanthorizons.common.wrappers.worldGeneration.DhRoughSurfaceGenerator",
	"com.seibel.distanthorizons.common.wrappers.worldGeneration.DhRoughSurfaceGenerator_neoforge"
}, remap = false)
class MixinRoughSurfaceGenerator {
	@Inject(method = "populateSurfaceWaterAir", at = @At("RETURN"), require = 0)
	private void reterraforged$cutColumn(CallbackInfo callback, @Local(argsOnly = true) ArrayList<?> points) {
		FarLand.cutColumn(points);
	}
}
