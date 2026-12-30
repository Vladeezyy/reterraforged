package raccoonman.reterraforged.mixin.distanthorizons;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.RandomState;
import raccoonman.reterraforged.compat.distanthorizons.FarLand;

// Distant Horizons 3.5+, optional (require = 0): its jar has a class for each loader, the one for NeoForge with a suffix
@Pseudo
@Mixin(targets = {
	"com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.height.DhRoughSurfaceHeightFinder",
	"com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.height.DhRoughSurfaceHeightFinder_neoforge"
}, remap = false)
class MixinRoughSurfaceHeightFinder {
	@Unique
	private RandomState reterraforged$randomState;

	@Inject(method = "<init>", at = @At("TAIL"), require = 0)
	private void reterraforged$init(ServerLevel level, RandomState randomState, int minY, int maxY, CallbackInfo callback) {
		this.reterraforged$randomState = randomState;
	}

	@ModifyReturnValue(method = "findYAboveSurface(II)I", at = @At("RETURN"), require = 0)
	private int reterraforged$findYAboveSurface(int y, int blockX, int blockZ) {
		return FarLand.yAboveSurface(this.reterraforged$randomState, blockX, blockZ, y);
	}
}
