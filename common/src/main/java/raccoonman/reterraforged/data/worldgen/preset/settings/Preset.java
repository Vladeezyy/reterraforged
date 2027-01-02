package raccoonman.reterraforged.data.worldgen.preset.settings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Cloner;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.RegistryDataLoader;
import raccoonman.reterraforged.data.worldgen.compat.terrablender.TBNoiseRouterData;
import raccoonman.reterraforged.data.worldgen.preset.PresetBiomeData;
import raccoonman.reterraforged.data.worldgen.preset.PresetBiomeModifierData;
import raccoonman.reterraforged.data.worldgen.preset.PresetConfiguredCarvers;
import raccoonman.reterraforged.data.worldgen.preset.PresetConfiguredFeatures;
import raccoonman.reterraforged.data.worldgen.preset.PresetDimensionTypes;
import raccoonman.reterraforged.data.worldgen.preset.PresetNoiseData;
import raccoonman.reterraforged.data.worldgen.preset.PresetNoiseGeneratorSettings;
import raccoonman.reterraforged.data.worldgen.preset.PresetSurfaceRuleData;
import raccoonman.reterraforged.data.worldgen.preset.PresetNoiseRouterData;
import raccoonman.reterraforged.data.worldgen.preset.PresetPlacedFeatures;
import raccoonman.reterraforged.data.worldgen.preset.PresetStructureRuleData;
import raccoonman.reterraforged.data.worldgen.preset.PresetStructureSets;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.world.worldgen.biome.modifier.BiomeModifier;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.structure.rule.StructureRule;

public record Preset(WorldSettings world, SurfaceSettings surface, CaveSettings caves, ClimateSettings climate, TerrainSettings terrain, IslandSettings island, FakeWaterBiomeSettings fakeWaterBiomes, RiverSettings rivers, FilterSettings filters, StructureSettings structures, MiscellaneousSettings miscellaneous) {
	private static final Codec<Preset> RECORD_CODEC = RecordCodecBuilder.create(instance -> instance.group(
		WorldSettings.CODEC.fieldOf("world").forGetter(Preset::world),
		SurfaceSettings.CODEC.optionalFieldOf("surface", new SurfaceSettings(new SurfaceSettings.Erosion(30, 140, 40, 95, 0.65F, 0.475F, 0.4F))).forGetter(Preset::surface),
		CaveSettings.CODEC.optionalFieldOf("caves", new CaveSettings(0.0F, 1.5625F, 1.0F, 1.0F, 1.0F, 0.14285715F, 0.07F, 0.02F, true, false)).forGetter(Preset::caves),
		ClimateSettings.CODEC.fieldOf("climate").forGetter(Preset::climate),
		TerrainSettings.CODEC.fieldOf("terrain").forGetter(Preset::terrain),
		IslandSettings.CODEC.optionalFieldOf("island", IslandSettings.makeDefault()).forGetter(Preset::island),
		FakeWaterBiomeSettings.CODEC.optionalFieldOf("fakeWaterBiomes", FakeWaterBiomeSettings.makeDefault()).forGetter(Preset::fakeWaterBiomes),
		RiverSettings.CODEC.fieldOf("rivers").forGetter(Preset::rivers),
		FilterSettings.CODEC.fieldOf("filters").forGetter(Preset::filters),
		StructureSettings.CODEC.fieldOf("structures").forGetter(Preset::structures),
		MiscellaneousSettings.CODEC.fieldOf("miscellaneous").forGetter(Preset::miscellaneous)
	).apply(instance, Preset::new));
	// a preset read from a file is held to the preset screen's ranges (PresetLimits)
	public static final Codec<Preset> DIRECT_CODEC = RECORD_CODEC.xmap((preset) -> PresetLimits.clamp(PresetMigration.migrate(preset)), (preset) -> preset);
	
	public static final ResourceKey<Preset> KEY = RTFRegistries.createKey(RTFRegistries.PRESET, "preset");
	
	public Preset copy() {
		return new Preset(this.world.copy(), this.surface.copy(), this.caves.copy(), this.climate.copy(), this.terrain.copy(), this.island.copy(), this.fakeWaterBiomes.copy(), this.rivers.copy(), this.filters.copy(), this.structures.copy(), this.miscellaneous.copy());
	}

	/** What the generator uses: this, in a world of floating islands without all that needs the sea, rivers or deep rock */
	public Preset withoutSea() {
		if (!this.world.properties.floatingIslands) {
			return this;
		}
		Preset preset = this.copy();
		MiscellaneousSettings miscellaneous = preset.miscellaneous();
		miscellaneous.seaStacks = miscellaneous.iceSheets = miscellaneous.atolls = miscellaneous.oceanRidges = miscellaneous.shallowSeas = 0.0F;
		miscellaneous.farIslands = miscellaneous.skyIslands = miscellaneous.fjords = miscellaneous.coastalCliffs = miscellaneous.beachWidth = 0.0F;
		miscellaneous.undercutCliffs = miscellaneous.canyonWaterfalls = miscellaneous.largeLakes = miscellaneous.calderaLakes = 0.0F;
		preset.caves().undergroundRivers = preset.caves().greatCaverns = preset.caves().lavaTunnels = 0.0F;
		preset.island().enableArchipelago = false;
		preset.rivers().lakes.chance = preset.rivers().wetlands.chance = preset.rivers().deltas.chance = 0.0F;
		// none: it would hang in the air
		preset.world().properties.lavaLevel = -preset.world().properties.worldDepth;
		return preset;
	}

	@SuppressWarnings("unchecked")
	public HolderLookup.Provider buildPatch(RegistryAccess registries) {
		RegistrySetBuilder builder = new RegistrySetBuilder();
		this.addPatch(builder, RTFRegistries.PRESET, (preset, ctx) -> ctx.register(KEY, preset));
		this.addPatch(builder, RTFRegistries.NOISE, PresetNoiseData::bootstrap);
		this.addPatch(builder, RTFRegistries.BIOME_MODIFIER, PresetBiomeModifierData::bootstrap);
		this.addPatch(builder, RTFRegistries.STRUCTURE_RULE, PresetStructureRuleData::bootstrap);
		this.addPatch(builder, Registries.CONFIGURED_FEATURE, (preset, ctx) -> {
			PresetConfiguredFeatures.bootstrap(preset, ctx);
		});
		this.addPatch(builder, Registries.CONFIGURED_CARVER, (preset, ctx) -> {
			PresetConfiguredCarvers.bootstrap(preset, ctx);
		});
		this.addPatch(builder, Registries.PLACED_FEATURE, PresetPlacedFeatures::bootstrap);
		this.addPatch(builder, Registries.BIOME, PresetBiomeData::bootstrap);
		this.addPatch(builder, Registries.DIMENSION_TYPE, PresetDimensionTypes::bootstrap);
		this.addPatch(builder, Registries.DENSITY_FUNCTION, (preset, ctx) -> {
			PresetNoiseRouterData.bootstrap(preset, ctx);
			TBNoiseRouterData.bootstrap(ctx);
		});
		// the surface rules the overworld had before the preset (a datapack biome mod's, Terralith's) stay (#28)
		this.addPatch(builder, Registries.NOISE_SETTINGS, (preset, ctx) -> PresetNoiseGeneratorSettings.bootstrap(preset, ctx, PresetSurfaceRuleData.rebind(PresetSurfaceRuleData.base(registries), registries, ctx)));
		this.addPatch(builder, Registries.STRUCTURE_SET, (preset, ctx) -> PresetStructureSets.bootstrap(preset, ctx, registries));

		Cloner.Factory factory = new Cloner.Factory();
		RegistryDataLoader.WORLDGEN_REGISTRIES.forEach(registryData -> registryData.runWithArguments(factory::addCodec));
		// 添加其他已加载的注册表，确保所有注册表都有克隆器
		registries.registries().forEach(entry -> {
			ResourceKey<? extends Registry<?>> key = entry.key();
			Registry<?> registry = entry.value();
			try {
				Codec<?> codec = registry.byNameCodec();
				// 未经检查的转换，但这是安全的，因为编解码器与注册表类型匹配
				factory.addCodec((ResourceKey) key, (Codec) codec);
			} catch (UnsupportedOperationException e) {
				// 某些注册表可能没有byNameCodec，忽略
			}
		});
		factory.addCodec(RTFRegistries.NOISE, Noise.DIRECT_CODEC);
		factory.addCodec(RTFRegistries.BIOME_MODIFIER, BiomeModifier.CODEC);
		factory.addCodec(RTFRegistries.STRUCTURE_RULE, StructureRule.DIRECT_CODEC);
		factory.addCodec(RTFRegistries.PRESET, Preset.DIRECT_CODEC);
		return builder.buildPatch(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY), registries, factory).patches();
	}
	
	private <T> void addPatch(RegistrySetBuilder builder, ResourceKey<? extends Registry<T>> key, Patch<T> patch) {
    	Preset preset = key.equals(RTFRegistries.PRESET) ? this : this.withoutSea();
    	builder.add(key, (ctx) -> {
    		patch.apply(preset, ctx);
    	});
    }
    
	private interface Patch<T> {
        void apply(Preset preset, BootstrapContext<T> ctx);
	}
}
