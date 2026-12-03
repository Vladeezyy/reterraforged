package raccoonman.reterraforged.platform;

import dev.architectury.injectables.annotations.ExpectPlatform;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public class NetworkUtil {

	/** Sends a payload to a player whose client has ReTerraForged (a player without it is sent nothing) */
	@ExpectPlatform
	public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
		throw new IllegalStateException();
	}
}
