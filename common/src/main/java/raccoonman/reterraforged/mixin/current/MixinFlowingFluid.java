package raccoonman.reterraforged.mixin.current;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import raccoonman.reterraforged.world.current.RiverCurrent;
import raccoonman.reterraforged.world.current.RiverCurrentClient;
import raccoonman.reterraforged.world.current.RiverCurrentConfig;
import raccoonman.reterraforged.world.current.RiverCurrentServer;

/**
 * The river current (#47, RiverCurrent): still water in a river's bed flows downstream. Water's flow is what pushes
 * entities in it (Entity.updateFluidHeightAndDoFluidPushing) and which way flowing water is drawn; where vanilla finds
 * a flow (water running down a slope) it is kept. On the server the current of a level (RiverCurrentServer), on the
 * client what the server sent (RiverCurrentClient); a chunk mesh being built reads the client's level. With no current
 * (the default without Streams Reflowing, RiverCurrentConfig) it costs a check of a flag.
 */
@Mixin(FlowingFluid.class)
public class MixinFlowingFluid {
	// a river's water from its surface (just below the sea level) down to its deepest bed
	private static final int DEPTH = 16;

	@Inject(method = "getFlow", at = @At("RETURN"), cancellable = true)
	private void reterraforged$riverCurrent(BlockGetter getter, BlockPos pos, FluidState fluid, CallbackInfoReturnable<Vec3> callback) {
		Vec3 flow = callback.getReturnValue();
		if (flow.x != 0.0D || flow.z != 0.0D) {
			return;
		}
		int y = pos.getY(), chunkX = pos.getX() >> 4, chunkZ = pos.getZ() >> 4;
		int seaLevel;
		byte[] data;
		if (getter instanceof Level level) {
			if (level.isClientSide()) {
				if (RiverCurrentClient.isEmpty()) {
					return;
				}
				seaLevel = RiverCurrentClient.seaLevel;
				if (y >= seaLevel || y < seaLevel - DEPTH || !fluid.is(FluidTags.WATER)) {
					return;
				}
				data = RiverCurrentClient.get(level, chunkX, chunkZ);
			} else if (level instanceof ServerLevel serverLevel && RiverCurrentConfig.enabled()) {
				RiverCurrentServer current = RiverCurrentServer.of(serverLevel);
				if (current == null) {
					return;
				}
				seaLevel = current.seaLevel;
				if (y >= seaLevel || y < seaLevel - DEPTH || !fluid.is(FluidTags.WATER)) {
					return;
				}
				data = current.get(chunkX, chunkZ);
			} else {
				return;
			}
		} else {
			// a chunk section being meshed on the client
			if (getter instanceof WorldGenRegion || RiverCurrentClient.isEmpty()) {
				return;
			}
			seaLevel = RiverCurrentClient.seaLevel;
			if (y >= seaLevel || y < seaLevel - DEPTH || !fluid.is(FluidTags.WATER)) {
				return;
			}
			data = RiverCurrentClient.get(null, chunkX, chunkZ);
		}
		if (data == null || data.length == 0) {
			return;
		}
		int index = RiverCurrent.index(pos.getX(), pos.getZ());
		byte dx = data[index], dz = data[index + 1];
		if (dx != 0 || dz != 0) {
			callback.setReturnValue(new Vec3(dx / 127.0D, 0.0D, dz / 127.0D));
		}
	}
}
