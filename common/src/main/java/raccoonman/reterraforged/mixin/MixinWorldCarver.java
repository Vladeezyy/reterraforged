package raccoonman.reterraforged.mixin;

import java.util.function.Function;

import org.apache.commons.lang3.mutable.MutableBoolean;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;

@Mixin(WorldCarver.class)
class MixinWorldCarver {

	// the caves and the ravines keep away from the ground (CaveSettings.caveSurfaceGap); the noise caves do so in the noise router
	@Inject(method = "carveBlock", at = @At("HEAD"), cancellable = true)
	private void carveBlock(CarvingContext context, CarverConfiguration config, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomes, CarvingMask mask, BlockPos.MutableBlockPos pos, BlockPos.MutableBlockPos checkPos, Aquifer aquifer, MutableBoolean reachedSurface, CallbackInfoReturnable<Boolean> callback) {
		if((Object) context.randomState() instanceof RTFRandomState randomState) {
			Preset preset = randomState.preset();
			if(preset != null && preset.caves().caveSurfaceGap > 0 && pos.getY() > chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, pos.getX() & 15, pos.getZ() & 15) - preset.caves().caveSurfaceGap) {
				callback.setReturnValue(false);
			}
		}
	}
}
