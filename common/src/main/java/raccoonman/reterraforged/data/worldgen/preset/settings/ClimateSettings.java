package raccoonman.reterraforged.data.worldgen.preset.settings;

import java.util.function.BiFunction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.StringRepresentable;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

public class ClimateSettings {
	public static final int MAX_LOWLAND_SWAMPS = 16, MAX_SWAMP_HEIGHT = 64;
	// Forests as in ReTerraForged 0.0.6: a quarter of the temperate forest regions and a tenth of the temperate
	// rainforest regions are forests, the others plains (BiomeType's five extra plains pairs)
	public static final float LEGACY_FORESTS = 0.25F;
	// Snowy Tundra as in ReTerraForged 0.0.6: all of the tundra climate is snowy
	public static final float LEGACY_SNOWY_TUNDRA = 1.0F;
	// the warmest region temperature of the tundra biome type (BiomeType's map, any moisture)
	public static final float TUNDRA_MAX_TEMPERATURE = 0.21F;
	// Plateau Biomes: the plateaus' weirdness reaches down to -0.42 at 0 (0.0.6) and to -0.62 at 1 (vanilla's high slice
	// starts at -0.4, the plateau biomes need it)
	public static final float PLATEAU_WEIRDNESS = -0.42F, PLATEAU_WEIRDNESS_RANGE = 0.2F;
	public static final int MIN_LATITUDE_SIZE = 1000, MAX_LATITUDE_SIZE = 50000, DEFAULT_LATITUDE_SIZE = 10000;
	public static final float DEFAULT_LATITUDE_STRENGTH = 0.75F;
	public static final int MAX_ALTITUDE_BIOMES = 256;

	// the three settings of Latitude Climate, one object in the preset file
	public record Latitude(LatitudeMode mode, int size, float strength) {
		public static final Latitude OFF = new Latitude(LatitudeMode.OFF, DEFAULT_LATITUDE_SIZE, DEFAULT_LATITUDE_STRENGTH);
		public static final Codec<Latitude> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			LatitudeMode.CODEC.optionalFieldOf("mode", LatitudeMode.OFF).forGetter(Latitude::mode),
			Codec.INT.optionalFieldOf("size", DEFAULT_LATITUDE_SIZE).forGetter(Latitude::size),
			Codec.FLOAT.optionalFieldOf("strength", DEFAULT_LATITUDE_STRENGTH).forGetter(Latitude::strength)
		).apply(instance, Latitude::new));
	}
	public static final Codec<ClimateSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		RangeValue.CODEC.fieldOf("temperature").forGetter((o) -> o.temperature),
		RangeValue.CODEC.fieldOf("moisture").forGetter((o) -> o.moisture),
		BiomeShape.CODEC.fieldOf("biomeShape").forGetter((o) -> o.biomeShape),
		BiomeNoise.CODEC.fieldOf("biomeEdgeShape").forGetter((o) -> o.biomeEdgeShape),
		// added in 0.0.28 (#35), off: the oceans' temperature as in ReTerraForged 0.0.6
		Codec.BOOL.optionalFieldOf("warmRainforestOceans", false).forGetter((o) -> o.warmRainforestOceans),
		// added in 0.0.29 (#28), 0 (off) for presets saved before: their worlds keep their swamps
		Codec.INT.optionalFieldOf("lowlandSwamps", 0).forGetter((o) -> o.lowlandSwamps),
		Codec.INT.optionalFieldOf("swampMaxHeight", 0).forGetter((o) -> o.swampMaxHeight),
		// 0 (off) for presets saved before: their worlds keep their terrain
		Codec.FLOAT.optionalFieldOf("swampBasins", 0.0F).forGetter((o) -> o.swampBasins),
		// the share of ReTerraForged 0.0.6 for presets saved before: their worlds keep their biomes
		Codec.FLOAT.optionalFieldOf("forests", LEGACY_FORESTS).forGetter((o) -> o.forests),
		// added in 0.0.39, as in 0.0.6 for presets saved before: their worlds keep their biomes
		Codec.FLOAT.optionalFieldOf("snowyTundra", LEGACY_SNOWY_TUNDRA).forGetter((o) -> o.snowyTundra),
		Codec.FLOAT.optionalFieldOf("badlands", 0.0F).forGetter((o) -> o.badlands),
		Codec.FLOAT.optionalFieldOf("plateauBiomes", 0.0F).forGetter((o) -> o.plateauBiomes),
		// added in 0.0.40, 0 (off) for presets saved before: their worlds keep their biomes
		Codec.FLOAT.optionalFieldOf("lowlandGroves", 0.0F).forGetter((o) -> o.lowlandGroves),
		// added in 0.0.40, off for presets saved before and new ones: the temperature noise alone
		Latitude.CODEC.optionalFieldOf("latitude", Latitude.OFF).forGetter((o) -> new Latitude(o.latitude, o.latitudeSize, o.latitudeStrength)),
		// added in 0.0.41 (#52), 0 (off) for presets saved before: their worlds keep their biomes
		Codec.INT.optionalFieldOf("altitudeBiomes", 0).forGetter((o) -> o.altitudeBiomes)
	).apply(instance, (temperature, moisture, biomeShape, biomeEdgeShape, warmRainforestOceans, lowlandSwamps, swampMaxHeight, swampBasins, forests, snowyTundra, badlands, plateauBiomes, lowlandGroves, latitude, altitudeBiomes) -> {
		ClimateSettings settings = new ClimateSettings(temperature, moisture, biomeShape, biomeEdgeShape);
		settings.warmRainforestOceans = warmRainforestOceans;
		settings.lowlandSwamps = lowlandSwamps;
		settings.swampMaxHeight = swampMaxHeight;
		settings.swampBasins = swampBasins;
		settings.forests = forests;
		settings.snowyTundra = snowyTundra;
		settings.badlands = badlands;
		settings.plateauBiomes = plateauBiomes;
		settings.lowlandGroves = lowlandGroves;
		settings.latitude = latitude.mode();
		settings.latitudeSize = latitude.size();
		settings.latitudeStrength = latitude.strength();
		settings.altitudeBiomes = altitudeBiomes;
		return settings;
	}));
	
	public final RangeValue temperature;
    public final RangeValue moisture;
    public final BiomeShape biomeShape;
    public final BiomeNoise biomeEdgeShape;
    // the oceans of the tropical rainforest regions are warm oceans, as those of the deserts are (their climate is one
    // step cooler: lukewarm oceans)
    public boolean warmRainforestOceans = false;
    // Lowland Swamps: wet, warm land up to this many blocks above the sea gets the swamps' climate, as vanilla's flat
    // lowlands have it; 0 (off, as in ReTerraForged 0.0.6): only the wetlands of the river networks have it, and the
    // swamps are narrow strips along the rivers, too narrow for big swamp structures
    public int lowlandSwamps = 0;
    // Highest Swamps: a swamp biome more than this many blocks above the sea is replaced by the biome a less eroded
    // place there would have (biome mods such as Terralith put their swamps on erosion that ReTerraForged's hills have);
    // 0: no limit
    public int swampMaxHeight = 0;
    // Swamp Basins: this share of the terrain regions with a wet, not cold climate at their center are flat land just
    // above the sea, one swamp each (SwampBasins); 0: off, no such regions, the terrain as without the setting
    public float swampBasins = 0.0F;
    // Forests: this share of the temperate forest regions (a forest climate, not cold, not dry) are forests, the others
    // plains; the temperate rainforest regions follow it (a tenth at 0.25, all at 1). LEGACY_FORESTS: as in 0.0.6
    public float forests = LEGACY_FORESTS;
    // Snowy Tundra: the tundra regions colder than this share of the tundra's temperatures are snowy (vanilla's coldest
    // temperature), the warmer ones only cold (vanilla's temperature 1: plains, forests, taigas without snow). 1: all
    // of them snowy, as in 0.0.6, where a quarter of the land was snowy against 7.5 % in vanilla
    public float snowyTundra = LEGACY_SNOWY_TUNDRA;
    // Badlands: this share of the desert regions are badlands regions, their flat and rolling land vanilla's erosion of
    // badlands (3); 0: none, as in 0.0.6, where every terrain but the mountains had an erosion that never picks badlands
    public float badlands = 0.0F;
    // Plateau Biomes: how far the plateaus' weirdness reaches into the slice of vanilla's plateau biomes (meadows,
    // cherry groves, savanna plateaus); 0: as in 0.0.6, which stopped just short of it
    public float plateauBiomes = 0.0F;
    // Lowland Groves: this share of the regions with the climate of vanilla's cherry groves (cool and dry, temperate and
    // dry or a little dry) has the climate of vanilla's plateaus on its flat and rolling land too, so cherry groves (and
    // the groves biome mods put there) grow on low ground as vanilla's do; 0: only on the plateaus, as in 0.0.39
    public float lowlandGroves = 0.0F;
    // Latitude Climate: the warm and the cold regions follow the Z coordinate (LatitudeMode, LatitudeTemperature);
    // OFF: the temperature noise alone. Latitude Size: blocks from the warmest to the coldest; Latitude Strength: how
    // much of a region's temperature is the latitude's, the rest the noise's (its own warm and cold patches)
    public LatitudeMode latitude = LatitudeMode.OFF;
    public int latitudeSize = DEFAULT_LATITUDE_SIZE;
    public float latitudeStrength = DEFAULT_LATITUDE_STRENGTH;
    // Altitude Biomes (#52): land this many blocks above the sea and higher gets the climate of vanilla's mountains, by
    // its height before the tile's filters: upland (vanilla's plateau biomes: meadows, savanna plateaus, the forests and
    // taigas of the plateau table), from 1.3 times as high slopes (snowy slopes, groves), from 1.7 times as high peaks
    // (jagged, frozen, stony peaks); the region's temperature and moisture pick which, as vanilla's table does
    // (AltitudeBiomes). 0: off, the erosion and weirdness of the terrain types alone, as before 0.0.41
    public int altitudeBiomes = 0;

    public ClimateSettings(RangeValue temperature, RangeValue moisture, BiomeShape biomeShape, BiomeNoise biomeEdgeShape) {
    	this.temperature = temperature;
    	this.moisture = moisture;
    	this.biomeShape = biomeShape;
    	this.biomeEdgeShape = biomeEdgeShape;
    }
    
    public ClimateSettings copy() {
    	ClimateSettings copy = new ClimateSettings(this.temperature.copy(), this.moisture.copy(), this.biomeShape.copy(), this.biomeEdgeShape.copy());
    	copy.warmRainforestOceans = this.warmRainforestOceans;
    	copy.lowlandSwamps = this.lowlandSwamps;
    	copy.swampMaxHeight = this.swampMaxHeight;
    	copy.swampBasins = this.swampBasins;
    	copy.forests = this.forests;
    	copy.snowyTundra = this.snowyTundra;
    	copy.badlands = this.badlands;
    	copy.plateauBiomes = this.plateauBiomes;
    	copy.lowlandGroves = this.lowlandGroves;
    	copy.latitude = this.latitude;
    	copy.latitudeSize = this.latitudeSize;
    	copy.latitudeStrength = this.latitudeStrength;
    	copy.altitudeBiomes = this.altitudeBiomes;
    	return copy;
    }
    
    public static class RangeValue {
    	public static final Codec<RangeValue> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    		Codec.INT.fieldOf("seedOffset").forGetter((o) -> o.seedOffset),
    		Codec.INT.fieldOf("scale").forGetter((o) -> o.scale),
    		Codec.INT.fieldOf("falloff").forGetter((o) -> o.falloff),
    		Codec.FLOAT.fieldOf("min").forGetter((o) -> o.min),
    		Codec.FLOAT.fieldOf("max").forGetter((o) -> o.max),
    		Codec.FLOAT.fieldOf("bias").forGetter((o) -> o.bias)
    	).apply(instance, RangeValue::new));
    	
        public int seedOffset;
        public int scale;
        public int falloff;
        public float min;
        public float max;
        public float bias;
        
        public RangeValue(int seedOffset, int scale, int falloff, float min, float max, float bias) {
            this.seedOffset = seedOffset;
            this.min = min;
            this.max = max;
            this.bias = bias;
            this.scale = scale;
            this.falloff = falloff;
        }
        
        public float getMin() {
            return NoiseUtil.clamp(Math.min(this.min, this.max), 0.0F, 1.0F);
        }
        
        public float getMax() {
            return NoiseUtil.clamp(Math.max(this.min, this.max), this.getMin(), 1.0F);
        }
        
        public float getBias() {
            return NoiseUtil.clamp(this.bias, -1.0F, 1.0F);
        }
        
        public Noise apply(Noise module) {
            float min = this.getMin();
            float max = this.getMax();
            float bias = this.getBias() / 2.0F;
            module = Noises.add(module, bias);
            module = Noises.clamp(module, min, max);
            return module;
        }
        
        public RangeValue copy() {
        	return new RangeValue(this.seedOffset, this.scale, this.falloff, this.min, this.max, this.bias);
        }
    }
    
    public static class BiomeShape {
    	public static final Codec<BiomeShape> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    		Codec.INT.fieldOf("biomeSize").forGetter((o) -> o.biomeSize),
    		Codec.INT.fieldOf("macroNoiseSize").forGetter((o) -> o.macroNoiseSize),
    		Codec.INT.fieldOf("biomeWarpScale").forGetter((o) -> o.biomeWarpScale),
    		Codec.INT.fieldOf("biomeWarpStrength").forGetter((o) -> o.biomeWarpStrength)    		
    	).apply(instance, BiomeShape::new));
    	
        public int biomeSize;
        public int macroNoiseSize;
        public int biomeWarpScale;
        public int biomeWarpStrength;
        
        public BiomeShape(int biomeSize, int macroNoiseSize, int biomeWarpScale, int biomeWarpStrength) {
        	this.biomeSize = biomeSize;
        	this.macroNoiseSize = macroNoiseSize;
        	this.biomeWarpScale = biomeWarpScale;
        	this.biomeWarpStrength = biomeWarpStrength;
        }
        
        public BiomeShape copy() {
        	return new BiomeShape(this.biomeSize, this.macroNoiseSize, this.biomeWarpScale, this.biomeWarpStrength);
        }
    }
    
    public static class BiomeNoise {
    	public static final Codec<BiomeNoise> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    		EdgeType.CODEC.fieldOf("type").forGetter((o) -> o.type),
    		Codec.INT.fieldOf("scale").forGetter((o) -> o.scale),
    		Codec.INT.fieldOf("octaves").forGetter((o) -> o.octaves),
    		Codec.FLOAT.fieldOf("gain").forGetter((o) -> o.gain),
    		Codec.FLOAT.fieldOf("lacunarity").forGetter((o) -> o.lacunarity),
    		Codec.INT.fieldOf("strength").forGetter((o) -> o.strength)
    	).apply(instance, BiomeNoise::new));
    	
        public EdgeType type;
        public int scale;
        public int octaves;
        public float gain;
        public float lacunarity;
        public int strength;

        public BiomeNoise(EdgeType type, int scale, int octaves, float gain, float lacunarity, int strength) {
            this.type = type;
            this.scale = scale;
            this.octaves = octaves;
            this.gain = gain;
            this.lacunarity = lacunarity;
            this.strength = strength;
        }
        
        public Noise build(int seed) {
            return Noises.add(this.type.factory.apply(seed, this), Noises.constant(-0.5F));
        }
        
        public BiomeNoise copy() {
        	return new BiomeNoise(this.type, this.scale, this.octaves, this.gain, this.lacunarity, this.strength);
        }
        
        public enum EdgeType implements StringRepresentable {
        	BILLOW("BILLOW", (seed, settings) -> Noises.billow(seed, settings.scale, settings.octaves, settings.lacunarity, settings.gain)),
        	VORONOI("CELL", (seed, settings) -> Noises.worley(seed, settings.scale)),
        	VORONOI_EDGE("CELL_EDGE", (seed, settings) -> Noises.worleyEdge(seed, settings.scale)),
        	CONSTANT("CONST", (seed, settings) -> Noises.one()),
        	CUBIC("CUBIC", (seed, settings) -> Noises.cubic(seed, settings.scale, settings.octaves, settings.lacunarity, settings.gain)),
        	PERLIN("PERLIN", (seed, settings) -> Noises.perlin(seed, settings.scale, settings.octaves, settings.lacunarity, settings.gain)),
        	PERLIN2("PERLIN2", (seed, settings) -> Noises.perlin2(seed, settings.scale, settings.octaves, settings.lacunarity, settings.gain)),
        	PERLIN_RIDGE("RIDGE", (seed, settings) -> Noises.perlinRidge(seed, settings.scale, settings.octaves, settings.lacunarity, settings.gain)),
        	SIMPLEX("SIMPLEX", (seed, settings) -> Noises.simplex(seed, settings.scale, settings.octaves, settings.lacunarity, settings.gain)),
        	SIMPLEX2("SIMPLEX2", (seed, settings) -> Noises.simplex2(seed, settings.scale, settings.octaves, settings.lacunarity, settings.gain)),
        	
        	// calling simplex2 isn't a mistake, this is for backwards compatibility
        	SIMPLEX_RIDGE("SIMPLEX_RIDGE", (seed, settings) -> Noises.simplex2(seed, settings.scale, settings.octaves, settings.lacunarity, settings.gain)),
        	SIN("SIN", (seed, settings) -> Noises.sin(seed, 1.0F, Noises.zero())),
        	WHITE("RAND", (seed, settings) -> Noises.white(seed, 1));

        	public static final Codec<EdgeType> CODEC = StringRepresentable.fromEnum(EdgeType::values);
        	
        	private final String name;
        	private final BiFunction<Integer, BiomeNoise, Noise> factory;
        	
        	private EdgeType(String name, BiFunction<Integer, BiomeNoise, Noise> factory) {
        		this.name = name;
        		this.factory = factory;
        	}

			@Override
			public String getSerializedName() {
				return this.name;
			}
        	
        }
    }
}
