package raccoonman.reterraforged.world.worldgen.surface;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomState;
import raccoonman.reterraforged.world.worldgen.feature.TerrainErosion;

/**
 * 26.4: the chunk whose terrain NoiseBasedChunkGenerator.buildTerrain builds on this thread (MixinNoiseBasedChunkGenerator).
 * Noise, surface and carvers are one pass of ChunkTerrainBuilder.fillColumn per column; the material rules have no
 * chunk, and the world surface heightmap is only made after the pass. The strata (StrataRule) read the top of the
 * column being filled here, the erosion (TerrainErosion) runs after each column (MixinChunkTerrainBuilder).
 */
public final class TerrainBuild {
	private static final ThreadLocal<TerrainBuild> CURRENT = new ThreadLocal<>();

	public final ChunkAccess chunk;
	@Nullable
	public final TerrainErosion erosion;
	// the top block of the column being filled, before the carvers: the world surface heightmap of the noise the strata
	// read before 26.4 (the eroded badlands' pillars included)
	public int columnTop;

	private TerrainBuild(ChunkAccess chunk, @Nullable TerrainErosion erosion) {
		this.chunk = chunk;
		this.erosion = erosion;
	}

	@Nullable
	public static TerrainBuild current() {
		return CURRENT.get();
	}

	/** Starts the chunk's terrain on this thread; end(the returned value) when it is built */
	@Nullable
	public static TerrainBuild begin(ChunkAccess chunk, RandomState randomState) {
		TerrainBuild previous = CURRENT.get();
		CURRENT.set(new TerrainBuild(chunk, TerrainErosion.of(randomState, chunk)));
		return previous;
	}

	public static void end(@Nullable TerrainBuild previous) {
		if(previous != null) {
			CURRENT.set(previous);
		} else {
			CURRENT.remove();
		}
	}
}
