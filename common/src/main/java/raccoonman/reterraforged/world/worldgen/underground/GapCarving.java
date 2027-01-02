package raccoonman.reterraforged.world.worldgen.underground;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.CarverOutput;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;

/** What the carvers cut out of a chunk, but for the blocks right under its ground (CaveSettings.caveSurfaceGap) */
public record GapCarving(CarverOutput output, GeneratorContext context, Tile.Chunk tile, int gap) implements CarverOutput {

	public static CarverOutput of(RTFRandomState randomState, ChunkPos pos, CarverOutput output) {
		Preset preset = randomState.preset();
		GeneratorContext context = randomState.generatorContext();
		if (preset == null || context == null || preset.caves().caveSurfaceGap <= 0) {
			return output;
		}
		return new GapCarving(output, context, context.cache.provideAtChunk(pos.x(), pos.z()).getChunkReader(pos.x(), pos.z()), preset.caves().caveSurfaceGap);
	}

	@Override
	public void carve(int x, int y, int z) {
		if (y <= this.context.levels.scale(this.tile.getCell(x & 15, z & 15).height) - this.gap) {
			this.output.carve(x, y, z);
		}
	}

	@Override
	public int minY() {
		return this.output.minY();
	}

	@Override
	public int maxY() {
		return this.output.maxY();
	}
}
