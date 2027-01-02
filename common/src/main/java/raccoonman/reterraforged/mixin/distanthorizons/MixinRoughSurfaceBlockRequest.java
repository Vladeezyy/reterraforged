package raccoonman.reterraforged.mixin.distanthorizons;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import raccoonman.reterraforged.compat.distanthorizons.FarLand;

// Distant Horizons 3.5+, optional (require = 0): the ground of one far column, right after Minecraft's surface rules
@Pseudo
@Mixin(targets = {
	"com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.blockFinder.DhRoughSurfaceBlockFinder$Request",
	"com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.blockFinder.DhRoughSurfaceBlockFinder$Request_neoforge"
}, remap = false)
class MixinRoughSurfaceBlockRequest {
	@Shadow(remap = false)
	private SurfaceRules.Context ruleContext;
	@Shadow(remap = false)
	public BlockState blockState;

	@Inject(method = "calculateSurfaceBlock", at = @At("HEAD"), require = 0)
	private void reterraforged$column(Holder<Biome> biome, int blockX, int blockZ, int yAboveSurface, int yAboveWater, int gradientX, int gradientZ, CallbackInfo callback) {
		if (this.ruleContext != null) FarLand.column(this.ruleContext.randomState, blockX, blockZ);
	}

	@Inject(method = "runSurfaceRules", at = @At("RETURN"), require = 0)
	private void reterraforged$erode(Holder<Biome> biome, int blockX, int blockZ, int yAboveSurface, int yAboveWater, int gradientX, int gradientZ, CallbackInfo callback) {
		if (this.blockState != null) {
			this.blockState = FarLand.ground(this.ruleContext.randomState, biome, blockX, blockZ, yAboveSurface, gradientX, gradientZ, this.blockState);
		}
	}
}
