package raccoonman.reterraforged.server;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeChunk;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;

/**
 * The noise biome at quart coordinates, as the tests asked it before 26.4. 26.4: ServerLevel.getUncachedBiome takes block
 * coordinates and zooms them (BiomeManager), and a chunk keeps the biome of each block, its noise biomes only until the
 * features step.
 */
final class NoiseBiomes {
	private static final Map<ServerLevel, NoiseBiomeResolver> UNCACHED = Collections.synchronizedMap(new WeakHashMap<>());

	private NoiseBiomes() {
	}

	/** The biome source's own biome (getUncachedNoiseBiome before 26.4) */
	static Holder<Biome> at(ServerLevel level, int quartX, int quartY, int quartZ) {
		return UNCACHED.computeIfAbsent(level, (l) -> l.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(l.getChunkSource().randomState())).getNoiseBiome(quartX, quartY, quartZ);
	}

	/** The chunk's noise biome (ChunkAccess.getNoiseBiome before 26.4); after the features step the biome of the quart's corner block */
	static Holder<Biome> ofChunk(ChunkAccess chunk, int quartX, int quartY, int quartZ) {
		if(chunk instanceof ProtoChunk protoChunk) {
			NoiseBiomeChunk noiseBiomes = protoChunk.getNoiseBiomeChunk();
			if(noiseBiomes != null) {
				return noiseBiomes.getNoiseBiome(quartX, quartY, quartZ);
			}
		}
		return chunk.getBiome(QuartPos.toBlock(quartX), QuartPos.toBlock(quartY), QuartPos.toBlock(quartZ));
	}
}
