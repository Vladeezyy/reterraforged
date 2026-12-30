package raccoonman.reterraforged.world.worldgen.feature.template;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.server.RTFMinecraftServer;
import raccoonman.reterraforged.world.worldgen.feature.template.TemplateTreeFeature.Config;
import raccoonman.reterraforged.world.worldgen.feature.template.decorator.DecoratorConfig;
import raccoonman.reterraforged.world.worldgen.feature.template.decorator.TemplateDecorator;
import raccoonman.reterraforged.world.worldgen.feature.template.decorator.TemplateDecorators;
import raccoonman.reterraforged.world.worldgen.feature.template.decorator.TreeContext;
import raccoonman.reterraforged.world.worldgen.feature.template.paste.PasteConfig;
import raccoonman.reterraforged.world.worldgen.feature.template.paste.PasteType;
import raccoonman.reterraforged.world.worldgen.feature.template.placement.TemplatePlacement;
import raccoonman.reterraforged.world.worldgen.feature.template.template.Dimensions;
import raccoonman.reterraforged.world.worldgen.feature.template.template.FeatureTemplate;
import raccoonman.reterraforged.world.worldgen.feature.template.template.TemplateContext;
import raccoonman.reterraforged.world.worldgen.feature.util.PlaceContext;

/**
 * Trees and huge mushrooms from templates (the registry name stays "template"). "Tree" in the class name matters: Distant
 * Horizons 3.5+ grows its far trees from the biomes' features and knows another mod's tree only by the word in the name of
 * its Feature class; as TemplateFeature none of ours was there, and every forest of the preset was bare in the distance.
 */
public record TemplateTreeFeature(Config<?> config) implements Feature {
	public static final MapCodec<TemplateTreeFeature> CODEC = Config.CODEC.fieldOf("config").xmap(TemplateTreeFeature::new, TemplateTreeFeature::config);


	@Override
	public MapCodec<TemplateTreeFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		return this.place(new PlaceContext<>(this.config, level, chunkGenerator, random, origin));
	}

	private boolean place(PlaceContext<Config<?>> ctx) {
		RandomSource random = ctx.random();
		Config<?> config = ctx.config();
		
		Mirror mirror = nextMirror(random);
		Rotation rotation = nextRotation(random);
        return paste(ctx.level(), random, ctx.origin(), mirror, rotation, config, FeatureTemplate.WORLD_GEN);
	}

    public static <T extends TemplateContext> boolean paste(WorldGenLevel world, RandomSource rand, BlockPos pos, Mirror mirror, Rotation rotation, Config<T> config, PasteType pasteType) {
        return paste(world, rand, pos, mirror, rotation, config, pasteType, false);
    }

    public static <T extends TemplateContext> boolean paste(WorldGenLevel world, RandomSource rand, BlockPos pos, Mirror mirror, Rotation rotation, Config<T> config, PasteType pasteType, boolean modified) {
        if (config.templates().isEmpty()) {
            RTFCommon.LOGGER.warn("Empty template list for config");
            return false;
        }
        
        if(world.getServer() instanceof RTFMinecraftServer rtfMinecraftServer) {
	        DecoratorConfig<T> decoratorConfig = config.decorator();
	        
	        Identifier templateName = nextTemplate(config.templates, rand);
	        FeatureTemplate template = rtfMinecraftServer.getFeatureTemplateManager().load(templateName);
	        
	        // Tree Variety: drawn only when it is on, so a preset without it uses the random as before (same trees)
	        FeatureTemplate.Variant variant = config.variety() > 0.0F && pasteType == FeatureTemplate.WORLD_GEN ? vary(template, mirror, rotation, config.variety(), rand) : null;
	        Dimensions dimensions = variant != null ? variant.dimensions() : template.getDimensions(mirror, rotation);
	        TemplatePlacement<T> placement = config.placement();
	        if (!placement.canPlaceAt(world, pos, dimensions)) {
	            return false;
	        }
	
	        T buffer = placement.createContext();
	        if (variant != null ? template.pasteWorldGen(world, buffer, pos, variant, placement, config.paste()) : pasteType.get(template).apply(world, buffer, pos, mirror, rotation, placement, config.paste())) {
	            Identifier biome = world.getBiome(pos).unwrapKey().map(ResourceKey::identifier).orElse(null);
	            for (TemplateDecorator<T> decorator : decoratorConfig.getDecorators(biome)) {
	                decorator.apply(world, buffer, rand, modified);
	            }
	            return true;
	        }
	
	        return false;
        } else {
        	throw new IllegalStateException();
        }
    }

    // a tree grown from a sapling (#41), as the tree is pasted in generation: a 2 x 2 one with its trunk on the four
    // saplings whose north-west one is at pos, and a bee nest with the given chance, as Minecraft's tree grown next to
    // flowers has
    public static <T extends TemplateContext> boolean growSapling(ServerLevel level, RandomSource rand, BlockPos pos, Config<T> config, boolean twoByTwo, float beeNest) {
        if (config.templates().isEmpty() || !(level.getServer() instanceof RTFMinecraftServer rtfMinecraftServer)) {
            return false;
        }
        Mirror mirror = nextMirror(rand);
        Rotation rotation = nextRotation(rand);
        FeatureTemplate template = rtfMinecraftServer.getFeatureTemplateManager().load(nextTemplate(config.templates, rand));
        if (twoByTwo) {
            BlockPos corner = template.trunkCorner(mirror, rotation);
            if (corner != null) {
                pos = pos.subtract(corner);
            }
        }

        TemplatePlacement<T> placement = saplingPlacement(config.placement());
        FeatureTemplate.Variant variant = config.variety() > 0.0F ? vary(template, mirror, rotation, config.variety(), rand) : null;
        if (!placement.canPlaceAt(level, pos, variant != null ? variant.dimensions() : template.getDimensions(mirror, rotation))) {
            return false;
        }
        T buffer = placement.createContext();
        if (!(variant != null ? template.pasteWorldGen(level, buffer, pos, variant, placement, config.paste()) : FeatureTemplate.WORLD_GEN.get(template).apply(level, buffer, pos, mirror, rotation, placement, config.paste()))) {
            return false;
        }
        Identifier biome = level.getBiome(pos).unwrapKey().map(ResourceKey::identifier).orElse(null);
        for (TemplateDecorator<T> decorator : config.decorator().getDecorators(biome)) {
            decorator.apply(level, buffer, rand, true);
        }
        if (beeNest > 0.0F && buffer instanceof TreeContext tree) {
            TemplateDecorators.beeNest(beeNest).apply(level, tree, rand, true);
        }
        return true;
    }

    // Tree Variety (0 to 1): a trunk up to 4 blocks taller at 1, and up to 40 % of the crown's outer leaves gone in
    // clumps, each tree its own
    public static final int MAX_STRETCH = 4;
    public static final float MAX_TRIM = 0.4F;

    private static FeatureTemplate.Variant vary(FeatureTemplate template, Mirror mirror, Rotation rotation, float variety, RandomSource rand) {
        int stretch = rand.nextInt(Math.round(MAX_STRETCH * variety) + 1);
        float trim = rand.nextFloat() * MAX_TRIM * variety;
        return template.vary(mirror, rotation, stretch, trim, rand.nextLong());
    }

	private static Identifier nextTemplate(List<Identifier> templates, RandomSource random) {
        return templates.get(random.nextInt(templates.size()));
    }

    private static Mirror nextMirror(RandomSource random) {
        return Mirror.values()[random.nextInt(Mirror.values().length)];
    }

    private static Rotation nextRotation(RandomSource random) {
        return Rotation.values()[random.nextInt(Rotation.values().length)];
    }
    
	// variety: Tree Variety of the preset; 0 (and absent in the data of presets saved before) is the template as it is
	public record Config<T extends TemplateContext>(List<Identifier> templates, TemplatePlacement<T> placement, PasteConfig paste, DecoratorConfig<T> decorator, float variety) {
		@SuppressWarnings({ "unchecked", "rawtypes" })
		public static final Codec<Config<?>> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Identifier.CODEC.listOf().fieldOf("templates").forGetter(Config::templates),
			TemplatePlacement.CODEC.fieldOf("placement").forGetter(Config::placement),
			PasteConfig.CODEC.fieldOf("paste").forGetter(Config::paste),
			DecoratorConfig.CODEC.fieldOf("decorator").forGetter(Config::decorator),
			Codec.floatRange(0.0F, 1.0F).optionalFieldOf("variety", 0.0F).forGetter(Config::variety)
		).apply(instance, (templates, placement, paste, decorator, variety) -> new Config(templates, placement, paste, decorator, variety)));

		public Config(List<Identifier> templates, TemplatePlacement<T> placement, PasteConfig paste, DecoratorConfig<T> decorator) {
			this(templates, placement, paste, decorator, 0.0F);
		}
	}

    // the placement of a tree grown from a sapling (public for the self test)
    public static <T extends TemplateContext> TemplatePlacement<T> saplingPlacement(TemplatePlacement<T> placement) {
        return new SaplingPlacement<>(placement);
    }

    // the placement of a tree grown from a sapling: what it may replace is vanilla's (the player's saplings and flowers stay)
    private record SaplingPlacement<T extends TemplateContext>(TemplatePlacement<T> placement) implements TemplatePlacement<T> {

        @Override
        public boolean canPlaceAt(LevelAccessor world, BlockPos pos, Dimensions dimensions) {
            return this.placement.canPlaceAt(world, pos, dimensions);
        }

        @Override
        public boolean canReplaceAt(LevelAccessor world, BlockPos pos) {
            return this.placement.canReplaceAt(world, pos) && BlockUtils.canSaplingTreeReplace(world, pos);
        }

        // the base below the roots too: it took glass, water, rails and flowers under the tree
        @Override
        public boolean canExtendBase(LevelAccessor world, BlockPos pos) {
            return this.placement.canExtendBase(world, pos) && this.canReplaceAt(world, pos);
        }

        @Override
        public T createContext() {
            return this.placement.createContext();
        }

        @Override
        public MapCodec<? extends TemplatePlacement<T>> codec() {
            throw new UnsupportedOperationException();
        }
    }
}
