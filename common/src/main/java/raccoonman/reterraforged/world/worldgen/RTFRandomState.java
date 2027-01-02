package raccoonman.reterraforged.world.worldgen;

import java.util.function.BiPredicate;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;

public interface RTFRandomState {
	void initialize(ServerLevel level);
	
	@Nullable
	Preset preset();

	@Nullable
	GeneratorContext generatorContext();

	// whether this state's router has the preset's ground: a dimension with one of its own gets Minecraft's climate and caves
	boolean hasPresetGround();

	// where the world spawn is searched from, null without a generator context
	@Nullable
	BlockPos spawnSearchCenter();

	// where the generator has water, kept out of the spawn search
	@Nullable
	BiPredicate<Integer, Integer> spawnWater();

	Noise seed(Noise noise);

	// the ores of the level this state is of that are placed below y -64 too (made on first use)
	DeepOres deepOres(ServerLevel level, ChunkGenerator generator);
}
