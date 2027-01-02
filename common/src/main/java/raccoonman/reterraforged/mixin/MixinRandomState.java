package raccoonman.reterraforged.mixin;

import java.util.function.BiPredicate;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.biome.Climate;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Implements;
import org.spongepowered.asm.mixin.Interface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.concurrent.ThreadPools;
import raccoonman.reterraforged.config.PerformanceConfig;
import raccoonman.reterraforged.config.WorldTileSize;
import raccoonman.reterraforged.data.worldgen.compat.terrablender.TBNoiseRouterData;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.tags.RTFDensityFunctionTags;
import raccoonman.reterraforged.world.worldgen.DeepOres;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.OverworldRegistries;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.densityfunction.CellSampler;
import raccoonman.reterraforged.world.worldgen.densityfunction.RTFCompileContext;
import raccoonman.reterraforged.world.worldgen.densityfunction.SharedFunction;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;
import raccoonman.reterraforged.world.worldgen.terrablender.TBClimateSampler;
import raccoonman.reterraforged.world.worldgen.terrablender.TBCompat;

@Mixin(RandomState.class)
@Implements(@Interface(iface = RTFRandomState.class, prefix = "reterraforged$RTFRandomState$"))
class MixinRandomState {
	@Shadow
	@Final
	private long seed;
	@Shadow
	@Final
	private NoiseRouter router;

	// volatile: generation threads read these while the lazy initialization below sets them
	@Unique
	@Nullable
	private volatile GeneratorContext generatorContext;
	@Unique
	@Nullable
	private volatile Preset preset;
	@Unique
	@Nullable
	private volatile BlockPos spawnSearchCenter;
	@Unique
	@Nullable
	private volatile BiPredicate<Integer, Integer> spawnWater;
	@Unique
	@Nullable
	private volatile DeepOres deepOres;
	// TerraBlender's region choice from the preset's biome regions (MixinParameterList)
	@Unique
	@Nullable
	private volatile DensityFunction tbUniqueness;
	@Unique
	@Nullable
	private volatile Boolean presetGround;
	// initialize started (also while it runs: a call back into it from the same thread gets no context, not a loop)
	@Unique
	private volatile boolean initialized;
	// initialize finished: only then may a missing context be taken for "no context". With the flag above alone, a thread
	// that came while another one built the context got none, and its chunks were made with a height of 0 (a sea)
	@Unique
	private volatile boolean ready;

	// 26.3: density functions are compiled with this context; the mod's functions reach this RandomState through it
	@ModifyArg(
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/densityfunction/DensityFunctionCompiler;<init>(Lnet/minecraft/world/level/levelgen/densityfunction/DensityFunction$CompileContext;)V"
		),
		method = "<init>",
		require = 1
	)
	private DensityFunction.CompileContext wrapCompileContext(DensityFunction.CompileContext context) {
		return new RTFCompileContext(context, (RandomState) (Object) this);
	}

	public synchronized void reterraforged$RTFRandomState$initialize(ServerLevel level) {
		RegistryAccess registries = level.registryAccess();
		this.initialized = true;
		try {
			boolean cells;
			if(level.dimension().equals(Level.OVERWORLD)) {
				OverworldRegistries.set(registries);
				cells = this.usesCellSamplers(registries, true);
			} else {
				// by this dimension's own noise router only, as in 26.2: the tagged functions are the preset datapack's and
				// are seen from every dimension, so with them the Nether and the End got the overworld's context: its
				// structure rule took their structures away where the overworld has rivers, lakes or mountains (6 % of the
				// nether fossils, a fortress gave way to a bastion), and overworld tiles were made for each of their chunks
				cells = this.usesCellSamplers(registries, false);
				if(!cells || !generationFixes(registries)) {
					this.clearGeneratorContext();
					return;
				}
			}
			// also another dimension on the overworld's noise settings (a mod's mining dimension, a datapack's): our functions
			// are in its noise router, and without a context they gave a sea over a flat floor everywhere. Not in a world with a
			// preset saved before: what was explored of such a dimension stays as it is
			this.initialize(registries, level, cells);
		} finally {
			this.ready = true;
		}
	}

	@Unique
	private static boolean generationFixes(RegistryAccess registries) {
		return registries.lookupOrThrow(RTFRegistries.PRESET).get(Preset.KEY).map((preset) -> preset.value().world().properties.generationFixes).orElse(false);
	}

	// no lock while there are no overworld registries to initialize from (a random state made before a server, or after
	// it stopped): it stays without a context, and every sample went through the lock below for nothing.
	// initialize(ServerLevel) sets initialized before it makes the context, so a thread that comes while it runs still
	// waits on the lock and gets the context
	@Unique
	@Nullable
	private GeneratorContext lazyContext() {
		if(!this.initialized && OverworldRegistries.get() == null) {
			return null;
		}
		return this.initializeLazily();
	}

	// a random state no ChunkMap set up: if its router has our cells, they are the overworld's preset's. Synchronized:
	// the other threads wait here until the context is made, and get it
	@Unique
	@Nullable
	private synchronized GeneratorContext initializeLazily() {
		RegistryAccess registries = OverworldRegistries.get();
		if(!this.initialized && registries != null) {
			this.initialized = true;
			try {
				// by its own router too: a random state of another dimension's noise settings has nothing of the preset
				this.initialize(registries, null, this.usesCellSamplers(registries, false));
			} finally {
				this.ready = true;
			}
			if(this.generatorContext != null) {
				RTFCommon.LOGGER.info("[RTF] a ReTerraForged random state made outside a ChunkMap (another mod's generator) takes the overworld's preset");
			}
		}
		return this.generatorContext;
	}

	@Unique
	private void initialize(RegistryAccess registries, @Nullable ServerLevel level, boolean cells) {
		// 只在主世界应用RTF地形
		RegistryLookup<Preset> presets = registries.lookupOrThrow(RTFRegistries.PRESET);
		RegistryLookup<Noise> noises = registries.lookupOrThrow(RTFRegistries.NOISE);

		if(TBCompat.isEnabled()) {
			registries.lookupOrThrow(Registries.DENSITY_FUNCTION).get(TBNoiseRouterData.UNIQUENESS).ifPresent((uniqueness) -> {
				this.tbUniqueness = uniqueness.value();
			});
		}

		presets.get(Preset.KEY).ifPresent((presetHolder) -> {
			this.preset = presetHolder.value();

			if(cells) {
				PerformanceConfig config = PerformanceConfig.read(PerformanceConfig.defaultFile())
					.resultOrPartial(RTFCommon.LOGGER::error)
					.orElseGet(PerformanceConfig::makeDefault);
				// the size the world was made with (WorldTileSize): erosion runs per tile, another size put seams
				int tileSize = level != null ? WorldTileSize.of(level, config.tileSize()) : WorldTileSize.current(config.tileSize());
				this.generatorContext = GeneratorContext.makeCached(this.preset, noises, GeneratorContext.terrainSeed(this.seed, this.preset), tileSize, config.batchCount(), ThreadPools.availableProcessors() > 4);
				// where the world spawn is searched from (MixinNoiseBasedChunkGenerator)
				this.spawnSearchCenter = this.preset.world().properties.spawnType.getSearchCenter(this.generatorContext);
				// the climate takes rivers and lakes for land: without this the spawn could be in a lake too wide for
				// the spawn chunk search (a player in the water)
				GeneratorContext spawnContext = this.generatorContext;
				this.spawnWater = (x, z) -> {
					Cell cell = new Cell();
					spawnContext.generator.getHeightmap().apply(cell, x, z, false);
					return cell.height <= spawnContext.levels.water;
				};
			}
		});
	}

	@Inject(
		at = @At("RETURN"),
		method = "createClimateSampler"
	)
	private void createClimateSampler(SamplerContext context, CallbackInfoReturnable<Climate.Sampler> callback) {
		if(this.tbUniqueness != null && this.generatorContext != null && (Object) callback.getReturnValue() instanceof TBClimateSampler tbClimateSampler) {
			tbClimateSampler.setUniqueness(((RandomState) (Object) this).samplersWithContext(context).get(this.tbUniqueness));
		}
	}

	// the generator context is only made when the noise router (in the overworld also the functions tagged as additional
	// router functions) samples the preset's cells
	@Unique
	private boolean usesCellSamplers(RegistryAccess registries, boolean additionalFunctions) {
		Set<DensityFunction> visited = Collections.newSetFromMap(new IdentityHashMap<>());
		boolean[] found = new boolean[1];
		DfRewriteRule finder = new DfRewriteRule() {

			@Override
			public DensityFunction rewrite(DensityFunction function) {
				if(function instanceof CellSampler.Marker) {
					found[0] = true;
				} else if(!found[0] && visited.add(function)) {
					function.rewriteChildren(this);
				}
				return function;
			}
		};
		NoiseRouter router = this.router;
		for(DensityFunction function : new DensityFunction[] { router.temperature(), router.vegetation(), router.continents(), router.erosion(), router.depth(), router.ridges(), router.chunkSurfaceLevel(), router.finalDensity() }) {
			finder.rewrite(SharedFunction.resolve(function, !((RTFRandomState) (Object) this).hasPresetGround()));
		}
		if(additionalFunctions && !found[0]) {
			registries.lookupOrThrow(Registries.DENSITY_FUNCTION).get(RTFDensityFunctionTags.ADDITIONAL_NOISE_ROUTER_FUNCTIONS).ifPresent((set) -> {
				set.forEach((function) -> finder.rewrite(function.value()));
			});
		}
		return found[0];
	}

	@Nullable
	public Preset reterraforged$RTFRandomState$preset() {
		return this.preset;
	}

	@Nullable
	public GeneratorContext reterraforged$RTFRandomState$generatorContext() {
		GeneratorContext context = this.generatorContext;
		if(context == null && !this.ready) {
			context = this.lazyContext();
		}
		return context;
	}

	public boolean reterraforged$RTFRandomState$hasPresetGround() {
		Boolean ground = this.presetGround;
		if(ground == null) {
			this.presetGround = ground = SharedFunction.isPresetGround(this.router.finalDensity());
		}
		return ground;
	}

	@Nullable
	public BlockPos reterraforged$RTFRandomState$spawnSearchCenter() {
		return this.spawnSearchCenter;
	}

	@Nullable
	public BiPredicate<Integer, Integer> reterraforged$RTFRandomState$spawnWater() {
		return this.spawnWater;
	}

	// the strata's selector: the terrain's seed (a random state without a preset has no strata rule that asks)
	public Noise reterraforged$RTFRandomState$seed(Noise noise) {
		Preset preset = this.preset;
		return Noises.shiftSeed(noise, preset != null ? GeneratorContext.terrainSeed(this.seed, preset) : (int) this.seed);
	}

	@Unique
	private void clearGeneratorContext() {
		this.generatorContext = null;
		this.preset = null;
		this.spawnSearchCenter = null;
		this.spawnWater = null;
		this.tbUniqueness = null;
	}

	public DeepOres reterraforged$RTFRandomState$deepOres(ServerLevel level, ChunkGenerator generator) {
		DeepOres ores = this.deepOres;
		if(ores == null) {
			synchronized(this) {
				ores = this.deepOres;
				if(ores == null) {
					this.deepOres = ores = DeepOres.find(level, generator);
				}
			}
		}
		return ores;
	}
}
