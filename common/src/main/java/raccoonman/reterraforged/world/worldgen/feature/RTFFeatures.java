package raccoonman.reterraforged.world.worldgen.feature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.Feature;
import raccoonman.reterraforged.platform.RegistryUtil;
import raccoonman.reterraforged.world.worldgen.feature.chance.ChanceFeature;
import raccoonman.reterraforged.world.worldgen.feature.template.TemplateTreeFeature;

// 26.3: a feature is its own configuration, these are the feature types
public class RTFFeatures {
	
	public static void bootstrap() {
		register("template", TemplateTreeFeature.CODEC);
		register("bush", BushFeature.CODEC);
		register("disk", DiskFeature.CODEC);
		register("chance", ChanceFeature.CODEC);
		register("erode", ErodeFeature.CODEC);
		register("decorate_snow", DecorateSnowFeature.CODEC);
		register("swamp_surface", SwampSurfaceFeature.CODEC);
		register("ocean_formations", OceanFormationsFeature.CODEC);
		register("windfall", WindfallFeature.CODEC);
		register("boulders", BouldersFeature.CODEC);
		register("atoll_reef", AtollReefFeature.CODEC);
		register("oasis", OasisFeature.CODEC);
		register("volcano", VolcanoFeature.CODEC);
		register("rocks", raccoonman.reterraforged.world.worldgen.rock.RocksFeature.CODEC);
		register("waters", raccoonman.reterraforged.world.worldgen.water.WatersFeature.CODEC);
		register("sky_islands", raccoonman.reterraforged.world.worldgen.sky.SkyIslandsFeature.CODEC);
		register("loose_blocks", LooseBlocksFeature.CODEC);
		register("underground", raccoonman.reterraforged.world.worldgen.underground.UndergroundFeature.CODEC);
		register("cave_themes", raccoonman.reterraforged.world.worldgen.underground.CaveThemesFeature.CODEC);
		register("plateau_gardens", PlateauGardensFeature.CODEC);
		register("beaches", BeachesFeature.CODEC);
	}
	
	private static void register(String name, MapCodec<? extends Feature> type) {
		RegistryUtil.register(BuiltInRegistries.FEATURE_TYPE, name, type);
	}
}
