package raccoonman.reterraforged.mixin.cooling;

import java.util.Set;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import raccoonman.reterraforged.world.worldgen.AltitudeCooling;

@Mixin(NoiseBasedChunkGenerator.class)
class MixinNoiseBasedChunkGenerator {

	// a chunk's surface (the material rules' temperature condition, frozen ocean icebergs) on a generation thread: the
	// scale of the random state it is built with (AltitudeCooling). 26.3: the surface was a private step of buildTerrain;
	// 26.4: noise, surface and carvers are one pass in this private step (ChunkTerrainBuilder.fillChunk), with the random
	// state and no level
	@WrapMethod(method = "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;")
	private ChunkAccess reterraforged$coolingTerrain(ChunkAccess chunk, Blender blender, RandomState randomState, StructureManager structureManager, @Nullable WorldGenRegion carverBiomeRegion, Set<Holder<Biome>> possibleBiomes, NoiseSettings noiseSettings, Operation<ChunkAccess> original) {
		float previous = AltitudeCooling.enter(AltitudeCooling.of(randomState));
		try {
			return original.call(chunk, blender, randomState, structureManager, carverBiomeRegion, possibleBiomes, noiseSettings);
		} finally {
			AltitudeCooling.exit(previous);
		}
	}
}
