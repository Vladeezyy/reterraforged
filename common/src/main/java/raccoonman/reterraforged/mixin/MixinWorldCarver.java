package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.level.chunk.CarverOutput;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.underground.GapCarving;

@Mixin(NoiseBasedChunkGenerator.class)
class MixinWorldCarver {

	// the caves and the ravines keep away from the ground (CaveSettings.caveSurfaceGap); the noise caves do so in the noise router
	@ModifyArg(method = "generateCarvingMask", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/carver/WorldCarver;carve(Lnet/minecraft/world/level/levelgen/VerticalAnchor$Context;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/level/chunk/CarverOutput;)Z"), index = 4)
	private CarverOutput carve(CarverOutput output, @Local(argsOnly = true) ChunkAccess chunk, @Local(argsOnly = true) RandomState randomState) {
		return (Object) randomState instanceof RTFRandomState rtfRandomState ? GapCarving.of(rtfRandomState, chunk.getPos(), output) : output;
	}
}
