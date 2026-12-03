package raccoonman.reterraforged.mixin.current;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.chunk.LevelChunk;
import raccoonman.reterraforged.world.current.RiverCurrentServer;

/** A chunk's river current goes to the player just before the chunk, so its water is drawn flowing at once (RiverCurrentServer) */
@Mixin(PlayerChunkSender.class)
public class MixinPlayerChunkSender {

	@Inject(method = "sendChunk", at = @At("HEAD"))
	private static void reterraforged$sendRiverCurrent(ServerGamePacketListenerImpl listener, ServerLevel level, LevelChunk chunk, CallbackInfo callback) {
		RiverCurrentServer current = RiverCurrentServer.of(level);
		if (current != null) {
			current.onChunkSent(listener.player, chunk.getPos().x(), chunk.getPos().z());
		}
	}
}
