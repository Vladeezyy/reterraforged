package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import raccoonman.reterraforged.world.worldgen.DeepOres;

@Mixin(PlacedFeature.class)
class MixinPlacedFeature {

	// only the biomes' features go through here, not /place nor the features inside others
	@Inject(method = "placeWithBiomeCheck", at = @At("RETURN"))
	private void placeWithBiomeCheck(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin, CallbackInfoReturnable<Boolean> callback) {
		DeepOres.place((PlacedFeature) (Object) this, level, generator, random, origin);
	}
}
