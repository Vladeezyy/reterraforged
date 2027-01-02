package raccoonman.reterraforged.mixin;

import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SpawnTargetPoint;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.biome.spawn.SpawnFinderFix;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.WorldLookup;
import raccoonman.reterraforged.world.worldgen.feature.ErodeFeature;
import raccoonman.reterraforged.world.worldgen.surface.TerrainBuild;
import raccoonman.reterraforged.world.worldgen.surface.rule.StrataLast;

@Mixin(NoiseBasedChunkGenerator.class)
class MixinNoiseBasedChunkGenerator {
	@Shadow
	@Final
	private Holder<NoiseGeneratorSettings> settings;

	// base height and base column queries: their cells are computed, not read from the tiles, except during structure
	// generation (WorldLookup.baseColumnReadsTiles). 26.4: getFirstFreeHeight (getBaseHeight before) goes through
	// getBaseColumn, which takes the place of iterateNoiseColumn
	@WrapMethod(method = "getBaseColumn")
	private NoiseColumn getBaseColumn(int blockX, int blockZ, LevelHeightAccessor heightAccessor, RandomState randomState, Operation<NoiseColumn> original) {
		WorldLookup.beginBaseColumn();
		try {
			return original.call(blockX, blockZ, heightAccessor, randomState);
		} finally {
			WorldLookup.endBaseColumn();
		}
	}

	// the world spawn is searched around the preset's spawn search center (vanilla: around 0, 0)
	@Inject(at = @At("HEAD"), method = "getOrigin", cancellable = true)
	private void getOrigin(RandomState randomState, CallbackInfoReturnable<ChunkPos> callback) {
		List<SpawnTargetPoint> spawnTarget = this.settings.value().spawnTarget();
		if((Object) randomState instanceof RTFRandomState rtfRandomState && !spawnTarget.isEmpty()) {
			BlockPos center = rtfRandomState.spawnSearchCenter();
			if(center != null) {
				SamplerContext samplerContext = SamplerContext.builder().enableCaches().build();
				callback.setReturnValue(ChunkPos.containing(new SpawnFinderFix(spawnTarget, randomState.samplersWithContext(samplerContext), center, rtfRandomState.spawnWater()).result.location()));
			}
		}
	}

	// 26.4: noise, surface and carvers of a chunk are one pass (ChunkTerrainBuilder.fillChunk) in this private step of
	// buildTerrain, on a generation thread. TerrainBuild tells the strata and the erosion the chunk and its columns
	// (MixinChunkTerrainBuilder); the erosion marks the chunk eroded as the surface hook did before 26.4 (ErodeFeature.ERODED)
	@WrapMethod(method = "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;")
	private ChunkAccess reterraforged$buildTerrain(ChunkAccess chunk, Blender blender, RandomState randomState, StructureManager structureManager, @Nullable WorldGenRegion carverBiomeRegion, Set<Holder<Biome>> possibleBiomes, NoiseSettings noiseSettings, Operation<ChunkAccess> original) {
		TerrainBuild previous = TerrainBuild.begin(chunk, randomState);
		try {
			boolean eroded = TerrainBuild.current().erosion != null;
			ChunkAccess result = original.call(chunk, blender, randomState, structureManager, carverBiomeRegion, possibleBiomes, noiseSettings);
			if(eroded) {
				chunk.setInhabitedTime(Math.max(chunk.getInhabitedTime(), ErodeFeature.ERODED));
			}
			return result;
		} finally {
			TerrainBuild.end(previous);
		}
	}

	// rules another mod appends to the noise settings' rule (Citadel on 1.21.1, for Alex's Caves) go before our strata, which
	// otherwise covered its cave biomes' rock (StrataLast); the rule is unchanged in a world without the preset. A mixin:
	// no event or API gives the rule a chunk's surface is built with. 26.4: the rule is compiled where the chunk's
	// ChunkTerrainBuilder is made, and serves the carvers' top blocks too (topMaterial before)
	@ModifyArg(
		method = "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/ChunkTerrainBuilder;<init>(Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/levelgen/densityfunction/DensitySamplerSet;Lnet/minecraft/world/level/levelgen/densityfunction/DensityVolume;Lnet/minecraft/world/level/levelgen/material/rule/MaterialRule;Lnet/minecraft/world/level/biome/BiomeResolver;Ljava/util/Set;)V"),
		index = 3
	)
	private MaterialRule modRulesBeforeStrata(MaterialRule rule) {
		return StrataLast.apply(rule);
	}

	// lava below the preset's lava level, the default fluid below sea level. 26.3 changed the picker as NoiseChunk was
	// made; 26.4's NoiseChunk has no noise settings, they are here
	@ModifyArg(
		method = "createNoiseChunk",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseChunk;<init>(Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/levelgen/densityfunction/DensityVolume;Lnet/minecraft/util/context/ContextMap;Lnet/minecraft/world/level/levelgen/densityfunction/DensityFunction;Lnet/minecraft/world/level/levelgen/Aquifer$Config;Lnet/minecraft/world/level/levelgen/Aquifer$FluidPicker;)V"),
		index = 5
	)
	private Aquifer.FluidPicker modifyFluidPicker(RandomState randomState, DensityVolume volume, ContextMap samplerFields, DensityFunction finalDensity, @Nullable Aquifer.Config aquifers, Aquifer.FluidPicker fluidPicker) {
		if(!((Object) randomState instanceof RTFRandomState rtfRandomState)) {
			return fluidPicker;
		}
		Preset preset = rtfRandomState.preset();
		if(preset == null || rtfRandomState.generatorContext() == null) {
			return fluidPicker;
		}
		NoiseGeneratorSettings noiseGeneratorSettings = this.settings.value();
		WorldSettings.Properties props = preset.world().properties;
		if(noiseGeneratorSettings.seaLevel() != props.seaLevel) {
			return fluidPicker;
		}
		// the noise settings' height is the whole world, depth + height (PresetNoiseGeneratorSettings): compared
		// with the height alone it never matched, the lava level stayed vanilla's -54 whatever the slider (#13)
		if(noiseGeneratorSettings.noiseSettings().minY() != -props.worldDepth || noiseGeneratorSettings.noiseSettings().height() != props.worldDepth + props.worldHeight) {
			return fluidPicker;
		}
		// in the floating world nothing lies open
		int lavaLevel = props.floatingIslands ? -props.worldDepth : props.lavaLevel;
		Aquifer.FluidStatus lava = new Aquifer.FluidStatus(lavaLevel, Blocks.LAVA.defaultBlockState());
		int seaLevel = noiseGeneratorSettings.seaLevel();
		Aquifer.FluidStatus defaultFluid = new Aquifer.FluidStatus(seaLevel, noiseGeneratorSettings.defaultFluid());
		int lavaBelow = Math.min(lavaLevel, seaLevel);
		return (x, y, z) -> y < lavaBelow ? lava : defaultFluid;
	}
}
