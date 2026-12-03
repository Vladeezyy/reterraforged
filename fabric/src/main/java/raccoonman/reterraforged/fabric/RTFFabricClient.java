package raccoonman.reterraforged.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import raccoonman.reterraforged.network.AltitudeCoolingPayload;
import raccoonman.reterraforged.world.worldgen.AltitudeCooling;

public class RTFFabricClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		// the altitude cooling scale of the player's dimension, on the client's thread only (in single player the
		// integrated server keeps its own); another server must not keep it
		ClientPlayNetworking.registerGlobalReceiver(AltitudeCoolingPayload.TYPE, (payload, context) -> context.client().execute(() -> AltitudeCooling.setClient(payload.scale())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(AltitudeCooling::clearClient));
		// a chunk's river current (raccoonman.reterraforged.world.current.RiverCurrentServer)
		ClientPlayNetworking.registerGlobalReceiver(raccoonman.reterraforged.network.RiverCurrentPayload.TYPE, (payload, context) -> context.client().execute(() -> raccoonman.reterraforged.client.RiverCurrentReceiver.receive(payload)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(raccoonman.reterraforged.world.current.RiverCurrentClient::clear));
		// the river current is kept for the client's level only, and its loaded chunks (RiverCurrentClient)
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> raccoonman.reterraforged.world.current.RiverCurrentClient.tick(client.level));
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> raccoonman.reterraforged.world.current.RiverCurrentClient.unload(level, chunk.getPos().x(), chunk.getPos().z()));
	}
}
