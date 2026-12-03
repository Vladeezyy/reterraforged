package raccoonman.reterraforged.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import raccoonman.reterraforged.RTFCommon;

/** A chunk's river current (raccoonman.reterraforged.world.current.RiverCurrent), sent before the chunk or once it is known */
// seaLevel: the level's (its generator's: on 1.21.1 Level.getSeaLevel is always 63), where the rivers' water is
public record RiverCurrentPayload(int seaLevel, int chunkX, int chunkZ, byte[] data) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<RiverCurrentPayload> TYPE = new CustomPacketPayload.Type<>(RTFCommon.location("river_current"));
	public static final StreamCodec<FriendlyByteBuf, RiverCurrentPayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, RiverCurrentPayload::seaLevel,
		ByteBufCodecs.VAR_INT, RiverCurrentPayload::chunkX,
		ByteBufCodecs.VAR_INT, RiverCurrentPayload::chunkZ,
		ByteBufCodecs.byteArray(64), RiverCurrentPayload::data,
		RiverCurrentPayload::new);

	@Override
	public CustomPacketPayload.Type<RiverCurrentPayload> type() {
		return TYPE;
	}
}
