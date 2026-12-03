package raccoonman.reterraforged.platform.neoforge;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public class NetworkUtilImpl {

	public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
		if (player.connection.hasChannel(payload.type())) {
			PacketDistributor.sendToPlayer(player, payload);
		}
	}
}
