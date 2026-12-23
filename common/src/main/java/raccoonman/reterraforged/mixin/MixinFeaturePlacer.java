package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.FeaturePlacer;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import raccoonman.reterraforged.world.worldgen.DeepOres;

@Mixin(FeaturePlacer.class)
class MixinFeaturePlacer {
	@Shadow
	@Final
	private WorldGenLevel level;
	@Shadow
	@Final
	private ChunkGenerator generator;

	// only the biomes' features go through here, not /place nor the features inside others
	@Inject(method = "placeWithBiomeCheck", at = @At("RETURN"))
	private void placeWithBiomeCheck(PlacedFeature feature, RandomSource random, BlockPos origin, CallbackInfoReturnable<Boolean> callback) {
		DeepOres.place(feature, this.level, this.generator, random, origin);
	}
}
