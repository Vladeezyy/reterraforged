package raccoonman.reterraforged.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import raccoonman.reterraforged.network.RiverCurrentPayload;
import raccoonman.reterraforged.world.current.RiverCurrentClient;

/** On the client thread: a chunk's river current from the server; a chunk already drawn is drawn again with it */
public final class RiverCurrentReceiver {

	private RiverCurrentReceiver() {
	}

	public static void receive(RiverCurrentPayload payload) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}
		int seaLevel = payload.seaLevel();
		RiverCurrentClient.receive(level, seaLevel, payload.chunkX(), payload.chunkZ(), payload.data());
		if (level.getChunkSource().hasChunk(payload.chunkX(), payload.chunkZ())) {
			// the sections of the river's water (section coordinates, min then max)
			level.setSectionRangeDirty(payload.chunkX(), (seaLevel - 17) >> 4, payload.chunkZ(), payload.chunkX(), seaLevel >> 4, payload.chunkZ());
		}
	}
}
