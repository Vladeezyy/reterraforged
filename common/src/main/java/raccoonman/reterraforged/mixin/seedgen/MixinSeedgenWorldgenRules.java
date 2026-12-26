package raccoonman.reterraforged.mixin.seedgen;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import raccoonman.reterraforged.compat.SeedgenVoxygenCompat;

/**
 * Seedgen (Voxygen) fills map and distant terrain mods from the seed. For that it leaves the caves out of the overworld by
 * building the density again the vanilla way: worked out every 4 x 8 blocks, ended at y 256. Our heights came out 1 to 3
 * blocks too high and mountains above that were cut off; here it gets the preset's own density without the caves. Only
 * applied with Seedgen installed (MixinPlugin); require = 0: a later Seedgen without this method is left as it is.
 */
@Pseudo
@Mixin(targets = "com.example.seedgen.core.SeedgenWorldgenRules", remap = false)
abstract class MixinSeedgenWorldgenRules {

	@Inject(method = "withoutNoiseCaves", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private static void reterraforged$ownDensity(Holder<NoiseGeneratorSettings> settings, RegistryAccess registries, NoiseRouter original, CallbackInfoReturnable<NoiseRouter> callback) {
		NoiseRouter router = SeedgenVoxygenCompat.withoutCaves(settings, registries, original);
		if(router != null) {
			callback.setReturnValue(router);
		}
	}
}
