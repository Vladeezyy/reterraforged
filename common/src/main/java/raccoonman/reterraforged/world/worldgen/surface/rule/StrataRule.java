package raccoonman.reterraforged.world.worldgen.surface.rule;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;
import org.jetbrains.annotations.Nullable;
import raccoonman.reterraforged.mixin.MaterialRuleContextAccessor;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.compat.distanthorizons.FarLand;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;
import raccoonman.reterraforged.world.worldgen.surface.RTFSurfaceSystem;

public record StrataRule(Identifier name, Holder<Noise> selector, List<Strata> strata, int iterations) implements MaterialRule {
	// generation version 2: under level ground with soil on top, the top SOIL_OVER_STRATA_DEPTH blocks stay plain stone.
	// Tree features that refuse a spot with granite, andesite or diorite a few blocks down (William Wythers' Overhauled
	// Overworld: 3 to 6 blocks under the tree) left a quarter of its forests bare on top of the strata (WWOO 2.6.7, forest:
	// 4.15 trees per 256 columns, 27 % of 16x16 areas bare; 8 blocks gave 5.4 and 12 %, 12 blocks 7.0 and 0 %, as with no
	// strata at all). Cliffs and bare rock keep their layers up to the surface
	public static final int SOIL_OVER_STRATA_VERSION = 2;
	private static final int SOIL_OVER_STRATA_DEPTH = 12;
	private static final int STEEP = 4;

	public static final MapCodec<StrataRule> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
		Identifier.CODEC.fieldOf("name").forGetter(StrataRule::name),
		Noise.CODEC.fieldOf("selector").forGetter(StrataRule::selector),
		Strata.CODEC.listOf().fieldOf("strata").forGetter(StrataRule::strata),
		Codec.INT.fieldOf("iterations").forGetter(StrataRule::iterations)
	).apply(instance, StrataRule::new));
	
	public StrataRule {
		strata = ImmutableList.copyOf(strata);
	}
	
	@Override
	public RuleEvaluator compile(MaterialRuleContext ctx) {
		MaterialRuleContextAccessor accessor = (MaterialRuleContextAccessor) (Object) ctx;
		ChunkAccess chunk = RTFSurfaceSystem.BUILDING_CHUNK.get();
		// and one column at a time from the seed for Distant Horizons 3.5+, without a chunk
		if((chunk != null || FarLand.compilingRules()) && accessor.reterraforged$system() instanceof RTFSurfaceSystem rtfSurfaceSystem && (Object) accessor.reterraforged$randomState() instanceof RTFRandomState rtfRandomState && rtfRandomState.generatorContext() != null) {
			boolean soilOverStrata = rtfRandomState.generatorContext().preset.world().properties.fixes(SOIL_OVER_STRATA_VERSION);
			return new Source(chunk, rtfRandomState.seed(this.selector.value()), rtfSurfaceSystem.getOrCreateStrata(this.name, this::generateStrata), soilOverStrata);
		} else {
			return (x, y, z) -> null;
		}
	}

	@Override
	public MapCodec<StrataRule> codec() {
		return CODEC;
	}
	
	private List<List<Layer>> generateStrata(RandomSource random) {
        List<List<Layer>> layers = new ArrayList<>();
        List<List<Holder<Block>>> materials = new ArrayList<>();
        for(Strata strata : this.strata) {
        	materials.add(strata.materialList());
        }
		for(int i = 0; i < this.iterations; i++) {
			List<Layer> layer = new ArrayList<>();
			for(int j = 0; j < this.strata.size(); j++) {
				layer.addAll(this.strata.get(j).generateLayers(random, materials.get(j)));
			}
			layers.add(layer);
		}
        return layers;
	}
	
	// required: only the materials also in this tag ("Ore Compatible Stone Only": the stones ores generate in)
	public record Strata(TagKey<Block> materials, Holder<Noise> noise, int attempts, int minLayers, int maxLayers, float minDepth, float maxDepth, Optional<TagKey<Block>> required) {
		public static final Codec<Strata> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			TagKey.hashedCodec(Registries.BLOCK).fieldOf("materials").forGetter(Strata::materials),
			Noise.CODEC.fieldOf("noise").forGetter(Strata::noise),
			Codec.INT.fieldOf("attempts").forGetter(Strata::attempts),
			Codec.INT.fieldOf("min_layers").forGetter(Strata::minLayers),
			Codec.INT.fieldOf("max_layers").forGetter(Strata::maxLayers),
			Codec.FLOAT.fieldOf("min_depth").forGetter(Strata::minDepth),
			Codec.FLOAT.fieldOf("max_depth").forGetter(Strata::maxDepth),
			TagKey.hashedCodec(Registries.BLOCK).optionalFieldOf("required").forGetter(Strata::required)
		).apply(instance, Strata::new));
		
		public Strata(TagKey<Block> materials, Holder<Noise> noise, int attempts, int minLayers, int maxLayers, float minDepth, float maxDepth) {
			this(materials, noise, attempts, minLayers, maxLayers, minDepth, maxDepth, Optional.empty());
		}
		
		// the blocks of the tag, without those missing from the required tag (logged, as TerraForged did)
		public List<Holder<Block>> materialList() {
			List<Holder<Block>> materials = new ArrayList<>();
			for(Holder<Block> block : BuiltInRegistries.BLOCK.getTagOrEmpty(this.materials)) {
				if(this.required.isPresent() && !block.is(this.required.get())) {
					RTFCommon.LOGGER.info("Block {} is in tag {} but not in tag {}: left out of the strata", block.getRegisteredName(), this.materials.location(), this.required.get().location());
					continue;
				}
				materials.add(block);
			}
			return materials;
		}
		
		public List<Layer> generateLayers(RandomSource random, List<Holder<Block>> materials) {
			int lastIndex = -1;
	        int layers = this.minLayers + NoiseUtil.round(random.nextFloat() * (this.maxLayers - this.minLayers));
	        List<Layer> result = new ArrayList<>();
	        if(materials.isEmpty()) {
	        	return result;
	        }
	        
	        int seed = random.nextInt();
	        for (int i = 0; i < layers; i++) {
	            int attempts = this.attempts;
	            int index = random.nextInt(materials.size());
	            while (--attempts >= 0 && index == lastIndex) {
	                index = random.nextInt(materials.size());
	            }
	            if (index != lastIndex) {
	                lastIndex = index;
	                BlockState material = materials.get(index).value().defaultBlockState();
	                float depth = this.minDepth + random.nextFloat() * (this.maxDepth - this.minDepth);
	                result.add(new Layer(material, Noises.shiftSeed(Noises.mul(this.noise.value(), depth), random.nextInt()), seed));
	            }
	        }
	        return result;
		}
	}
	
	// this has to be public so that SurfaceSystemExtension can access it
	// should be private otherwise
	public record Layer(BlockState material, Noise depth, int seed) {
	
		public float computeDepth(float x, float z) {
			return this.depth.compute(x, z, this.seed);
		}
	}
	
	private class Source implements RuleEvaluator {
		@Nullable
		private ChunkAccess chunk;
		private Noise selector;
		private List<List<Layer>> strata;
		private List<Layer> layers;
		private float[] depthBuffer;
		private int lastX, lastZ;
		// the column's top without a chunk (Distant Horizons' far land)
		private int farTop;
		private boolean initialized;
		private final boolean soilOverStrata;
		// no strata above this y in the column (soilOverStrata)
		private int plainAbove;
		private final BlockPos.MutableBlockPos top = new BlockPos.MutableBlockPos();
		
		public Source(@Nullable ChunkAccess chunk, Noise selector, List<List<Layer>> strata, boolean soilOverStrata) {
			this.chunk = chunk;
			this.selector = selector;
			this.strata = strata;
			this.soilOverStrata = soilOverStrata;
		}
		
        @Nullable
		@Override
		public BlockState tryApply(int x, int y, int z) {
        	// without a chunk y is the column's top the first time it is asked about, then goes down
        	if(!this.initialized || this.lastX != x || this.lastZ != z || this.chunk == null && y >= this.farTop) {
        		this.initBuffer(x, y, z);
        		this.lastX = x;
        		this.lastZ = z;
        		this.initialized = true;
        	}
        	
        	if(y > this.plainAbove) {
        		return null;
        	}
        	
        	Layer last = null;
        	for(int i = 0; i < this.layers.size(); i++) {
        		Layer layer = last = this.layers.get(i);
        		if(y > this.depthBuffer[i]) {
        			return layer.material();
        		}
        	}
        	
        	return last != null ? last.material() : null;
		}
		
		private void initBuffer(int x, int topY, int z) {
        	this.farTop = topY;
        	this.layers = this.selectLayers(x, z);
			int layerCount = this.layers.size();
			
	        if (this.depthBuffer == null || this.depthBuffer.length < layerCount) {
	            this.depthBuffer = new float[layerCount];
	        }
	        
            int localX = x & 0xF;
            int localZ = z & 0xF;
            int height = this.chunk != null ? this.chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, localX, localZ) : topY;
            this.plainAbove = this.chunk != null && this.soilOverStrata && this.underLevelSoil(x, z, localX, localZ, height) ? height - SOIL_OVER_STRATA_DEPTH : Integer.MAX_VALUE;

            float sum = 0.0F;
            for(int i = 0; i < layerCount; i++) {
            	Layer layer = this.layers.get(i);
            	float depth = layer.computeDepth(x, z);
            	sum += depth;
            	this.depthBuffer[i] = depth;
            }
            
            int y = height;
            for(int i = 0; i < layerCount; i++) {
            	this.depthBuffer[i] = y -= Math.round((this.depthBuffer[i] / sum) * height);
            }
		}
		
		// the surface rules already put the column's top block (they go down from the top, the strata come after the
		// overworld's rules); the slope test is vanilla's steep check, a cliff face shows its layers
		private boolean underLevelSoil(int x, int z, int localX, int localZ, int height) {
			if(!this.chunk.getBlockState(this.top.set(x, height - 1, z)).is(BlockTags.SUBSTRATE_OVERWORLD)) {
				return false;
			}
			int north = this.chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, localX, Math.max(localZ - 1, 0));
			int south = this.chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, localX, Math.min(localZ + 1, 15));
			int west = this.chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, Math.max(localX - 1, 0), localZ);
			int east = this.chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, Math.min(localX + 1, 15), localZ);
			return Math.abs(north - south) < STEEP && Math.abs(west - east) < STEEP;
		}
		
		private List<Layer> selectLayers(int x, int z) {
			int size = this.strata.size();
			// no strata (an empty list or no iterations in the datapack): no layers, the rule gives nothing
			if(size == 0) {
				return List.of();
			}
			float selector = this.selector.compute(x, z, 0);
	        int index = (int) (selector * size);
	        // a selector below 0 gave a negative index
	        index = Math.max(0, Math.min(size - 1, index));
	        return this.strata.get(index);
	    }
	}
}
