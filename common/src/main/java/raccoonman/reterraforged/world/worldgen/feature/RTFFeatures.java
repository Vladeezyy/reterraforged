package raccoonman.reterraforged.world.worldgen.feature;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import raccoonman.reterraforged.platform.RegistryUtil;
import raccoonman.reterraforged.world.worldgen.feature.chance.ChanceFeature;
import raccoonman.reterraforged.world.worldgen.feature.template.TemplateTreeFeature;

public class RTFFeatures {
	public static final Feature<TemplateTreeFeature.Config<?>> TEMPLATE = register("template", new TemplateTreeFeature(TemplateTreeFeature.Config.CODEC));
	public static final Feature<BushFeature.Config> BUSH = register("bush", new BushFeature(BushFeature.Config.CODEC));
	public static final Feature<DiskConfiguration> DISK = register("disk", new DiskFeature(DiskConfiguration.CODEC));
	public static final Feature<ChanceFeature.Config> CHANCE = register("chance", new ChanceFeature(ChanceFeature.Config.CODEC));
	public static final Feature<ErodeFeature.Config> ERODE = register("erode", new ErodeFeature(ErodeFeature.Config.CODEC));
	public static final Feature<DecorateSnowFeature.Config> DECORATE_SNOW = register("decorate_snow", new DecorateSnowFeature(DecorateSnowFeature.Config.CODEC));
	public static final Feature<SwampSurfaceFeature.Config> SWAMP_SURFACE = register("swamp_surface", new SwampSurfaceFeature(SwampSurfaceFeature.Config.CODEC));
	public static final Feature<OceanFormationsFeature.Config> OCEAN_FORMATIONS = register("ocean_formations", new OceanFormationsFeature(OceanFormationsFeature.Config.CODEC));
	public static final Feature<WindfallFeature.Config> WINDFALL = register("windfall", new WindfallFeature(WindfallFeature.Config.CODEC));
	public static final Feature<BouldersFeature.Config> BOULDERS = register("boulders", new BouldersFeature(BouldersFeature.Config.CODEC));
	public static final Feature<NoneFeatureConfiguration> ATOLL_REEF = register("atoll_reef", new AtollReefFeature(NoneFeatureConfiguration.CODEC));
	public static final Feature<OasisFeature.Config> OASIS = register("oasis", new OasisFeature(OasisFeature.Config.CODEC));
	public static final Feature<NoneFeatureConfiguration> VOLCANO = register("volcano", new VolcanoFeature(NoneFeatureConfiguration.CODEC));
	public static final Feature<NoneFeatureConfiguration> ROCKS = register("rocks", new raccoonman.reterraforged.world.worldgen.rock.RocksFeature(NoneFeatureConfiguration.CODEC));
	public static final Feature<NoneFeatureConfiguration> WATERS = register("waters", new raccoonman.reterraforged.world.worldgen.water.WatersFeature(NoneFeatureConfiguration.CODEC));
	public static final Feature<NoneFeatureConfiguration> SKY_ISLANDS = register("sky_islands", new raccoonman.reterraforged.world.worldgen.sky.SkyIslandsFeature(NoneFeatureConfiguration.CODEC));
	public static final Feature<NoneFeatureConfiguration> LOOSE_BLOCKS = register("loose_blocks", new LooseBlocksFeature(NoneFeatureConfiguration.CODEC));
	public static final Feature<NoneFeatureConfiguration> UNDERGROUND = register("underground", new raccoonman.reterraforged.world.worldgen.underground.UndergroundFeature(NoneFeatureConfiguration.CODEC));
	public static final Feature<NoneFeatureConfiguration> CAVE_THEMES = register("cave_themes", new raccoonman.reterraforged.world.worldgen.underground.CaveThemesFeature(NoneFeatureConfiguration.CODEC));
	public static final Feature<NoneFeatureConfiguration> PLATEAU_GARDENS = register("plateau_gardens", new PlateauGardensFeature(NoneFeatureConfiguration.CODEC));
	public static final Feature<BeachesFeature.Config> BEACHES = register("beaches", new BeachesFeature(BeachesFeature.Config.CODEC));
	
	public static void bootstrap() {
	}
	
	private static <T extends FeatureConfiguration> Feature<T> register(String name, Feature<T> feature) {
		RegistryUtil.register(BuiltInRegistries.FEATURE, name, feature);
		return feature;
	}
}
