package raccoonman.reterraforged.world.worldgen.feature.placement.poisson;

import net.minecraft.core.SectionPos;
import net.minecraft.util.InclusiveRange;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Random;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

public class FastPoissonModifier implements PlacementModifier {
	public static final MapCodec<FastPoissonModifier> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
		Codec.FLOAT.fieldOf("radius").forGetter((p) -> p.radius),
		Codec.FLOAT.fieldOf("scale").forGetter((p) -> p.scale),
		Codec.FLOAT.fieldOf("jitter").forGetter((p) -> p.jitter),
		Codec.FLOAT.fieldOf("biome_fade").forGetter((p) -> p.biomeFade),
		Codec.INT.fieldOf("density_variance_scale").forGetter((p) -> p.densityVariationScale),
		Codec.FLOAT.fieldOf("density_variation").forGetter((p) -> p.densityVariation)
	).apply(instance, FastPoissonModifier::new));
	
	protected final float radius;
	protected final float scale;
	protected final float jitter;
	protected final float biomeFade;
	protected final int densityVariationScale;
	protected final float densityVariation;
	
	public FastPoissonModifier(
		float radius,
		float scale,
		float jitter,
		float biomeFade,
		int densityVariationScale,
		float densityVariation
	) {
		this.radius = radius;
		this.scale = scale;
		this.jitter = jitter;
		this.biomeFade = biomeFade;
		this.densityVariationScale = densityVariationScale;
		this.densityVariation = densityVariation;
	}
	
	@Override
	public void modify(PlacementContext ctx, RandomSource random, BlockPos pos, Consumer<BlockPos> output) {
		this.getPositions(ctx, random, pos).forEach(output);
	}

	private Stream<BlockPos> getPositions(PlacementContext ctx, RandomSource random, BlockPos pos) {
		WorldGenLevel level = ctx.level();
		long levelSeed = level.getSeed();
		int seed = (int) levelSeed + 234523;
		// not the level's chunk's: a level of another mod may have one empty chunk for all places (Distant Horizons 3.5's
		// far trees all landed in the first chunk asked for)
		ChunkPos chunkPos = ChunkPos.containing(pos);
        int chunkX = chunkPos.x();
        int chunkZ = chunkPos.z();
        FastPoisson poisson = FastPoisson.LOCAL_POISSON.get();
        DensityNoise density = this.getDensityNoise(seed, chunkPos, level);
        FastPoissonContext poissonConfig = new FastPoissonContext(this.radius, this.jitter, this.scale, density);
        Stream.Builder<BlockPos> builder = Stream.builder();
        // another order for each chunk: with one order for all (0.0.6) the same places in the chunks came first, a pattern
        // that repeats every 16 blocks
        poisson.visit(seed, chunkX, chunkZ, new Random(levelSeed + chunkX * 341873128712L + chunkZ * 132897987541L), poissonConfig, builder, (x, z, b) -> {
        	b.accept(new BlockPos(x, 0, z));
        });
        return builder.build();
    }

	// 26.4: the points are anywhere in the chunk of the place they are made for (FastPoisson keeps them inside it)
	@Override
	public InclusiveRange<Integer> modifyXzDomain(InclusiveRange<Integer> inputDomain) {
		int min = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(inputDomain.minInclusive()));
		int max = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(inputDomain.maxInclusive())) + 15;
		return new InclusiveRange<>(min, max);
	}

	@Override
	public MapCodec<FastPoissonModifier> codec() {
		return CODEC;
	}

	private DensityNoise getDensityNoise(int seed, ChunkPos chunkPos, WorldGenLevel level) {
		RandomState randomState = level.getLevel().getChunkSource().randomState();
		BiomeVariance biomeVariance = BiomeVariance.NONE;
		
		if (this.biomeFade > BiomeVariance.MIN_FADE) {
			if((Object) randomState instanceof RTFRandomState rtfRandomState) {
				GeneratorContext generatorContext = rtfRandomState.generatorContext();
				if(generatorContext != null && !(level instanceof WorldGenRegion)) {
					// no chunk is being generated (far trees): the cells alone, not a whole tile with its erosion
					biomeVariance = new BiomeVariance(generatorContext.lookup, this.biomeFade);
				} else if(generatorContext != null && generatorContext.cache != null) {
					Tile.Chunk reader = generatorContext.cache.provideAtChunk(chunkPos.x(), chunkPos.z()).getChunkReader(chunkPos.x(), chunkPos.z());
					if (reader != null) {
						biomeVariance = new BiomeVariance(reader, this.biomeFade);
					}
				}
			}
		}

		Noise densityVariance = Noises.one();
		if (this.densityVariation > 0) {
			densityVariance = Noises.simplex(seed + 1, this.densityVariationScale, 1);
			densityVariance = Noises.mul(densityVariance, this.densityVariation);
			densityVariance = Noises.add(densityVariance, 1.0F - this.densityVariation);
		}

		return new DensityNoise(biomeVariance, densityVariance);
	}
}
