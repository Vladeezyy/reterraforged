package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseChunk;

@Mixin(ChunkAccess.class)
public interface ChunkAccessAccessor {

	@Accessor("noiseChunk")
	void reterraforged$setNoiseChunk(NoiseChunk noiseChunk);
}
