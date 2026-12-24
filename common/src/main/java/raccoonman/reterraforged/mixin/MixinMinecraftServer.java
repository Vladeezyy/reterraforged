package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.MinecraftServer;
import raccoonman.reterraforged.world.worldgen.CopiedNoiseSettings;

@Mixin(MinecraftServer.class)
class MixinMinecraftServer {

	// before the levels: each makes its random state from its generator's settings
	@Inject(method = "createLevels", at = @At("HEAD"))
	private void createLevels(CallbackInfo callback) {
		CopiedNoiseSettings.repair(((MinecraftServer) (Object) this).registryAccess());
	}
}
