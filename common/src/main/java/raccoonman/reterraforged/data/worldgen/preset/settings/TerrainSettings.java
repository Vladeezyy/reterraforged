package raccoonman.reterraforged.data.worldgen.preset.settings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class TerrainSettings {
	public static final Codec<TerrainSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		General.CODEC.fieldOf("general").forGetter((o) -> o.general),
		Terrain.CODEC.fieldOf("steppe").forGetter((o) -> o.steppe),
		Terrain.CODEC.fieldOf("plains").forGetter((o) -> o.plains),
		Terrain.CODEC.fieldOf("hills").forGetter((o) -> o.hills),
		Terrain.CODEC.fieldOf("dales").forGetter((o) -> o.dales),
		Terrain.CODEC.fieldOf("plateau").forGetter((o) -> o.plateau),
		Terrain.CODEC.fieldOf("badlands").forGetter((o) -> o.badlands),
		Terrain.CODEC.fieldOf("torridonian").forGetter((o) -> o.torridonian),
		Terrain.CODEC.fieldOf("mountains").forGetter((o) -> o.mountains),
		Terrain.CODEC.fieldOf("volcano").forGetter((o) -> o.volcano)		
	).apply(instance, TerrainSettings::new));
	
    public final General general;
    public final Terrain steppe;
    public final Terrain plains;
    public final Terrain hills;
    public final Terrain dales;
    public final Terrain plateau;
    public final Terrain badlands;
    public final Terrain torridonian;
    public final Terrain mountains;
    public final Terrain volcano;
    
    public TerrainSettings(General general, Terrain steppe, Terrain plains, Terrain hills, Terrain dales, Terrain plateau, Terrain badlands, Terrain torridonian, Terrain mountains, Terrain volcano) {
    	this.general = general;
    	this.steppe = steppe;
    	this.plains = plains;
    	this.hills = hills;
    	this.dales = dales;
    	this.plateau = plateau;
    	this.badlands = badlands;
    	this.torridonian = torridonian;
    	this.mountains = mountains;
    	this.volcano = volcano;
    }
    
    public TerrainSettings copy() {
    	return new TerrainSettings(this.general.copy(), this.steppe.copy(), this.plains.copy(), this.hills.copy(), this.dales.copy(), this.plateau.copy(), this.badlands.copy(), this.torridonian.copy(), this.mountains.copy(), this.volcano.copy());
    }
    
    public static class General {
    	public static final Codec<General> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    		Codec.INT.fieldOf("terrainSeedOffset").forGetter((o) -> o.terrainSeedOffset),
    		Codec.INT.fieldOf("terrainRegionSize").forGetter((o) -> o.terrainRegionSize),
    		Codec.FLOAT.fieldOf("globalVerticalScale").forGetter((o) -> o.globalVerticalScale),
    		Codec.FLOAT.fieldOf("globalHorizontalScale").forGetter((o) -> o.globalHorizontalScale),
    		Codec.BOOL.fieldOf("fancyMountains").forGetter((o) -> o.fancyMountains),
    		Codec.BOOL.optionalFieldOf("legacyMountainScaling", true).forGetter((o) -> o.legacyMountainScaling),
    		// added in 0.0.40 (#49): presets saved before have the terrain as it was
    		Codec.floatRange(0.25F, 4.0F).optionalFieldOf("terrainSize", 1.0F).forGetter((o) -> o.terrainSize),
    		// added in 0.0.50, 0 (each region on its own) for presets saved before
    		Codec.FLOAT.optionalFieldOf("terrainRegions", 0.0F).forGetter((o) -> o.terrainRegions)
    	).apply(instance, (terrainSeedOffset, terrainRegionSize, globalVerticalScale, globalHorizontalScale, fancyMountains, legacyMountainScaling, terrainSize, terrainRegions) -> {
    		General general = new General(terrainSeedOffset, terrainRegionSize, globalVerticalScale, globalHorizontalScale, fancyMountains, legacyMountainScaling);
    		general.terrainSize = terrainSize;
    		general.terrainRegions = terrainRegions;
    		return general;
    	}));
    	
        public int terrainSeedOffset;
        public int terrainRegionSize;
        public float globalVerticalScale;
        public float globalHorizontalScale;
        public boolean fancyMountains;
        public boolean legacyMountainScaling;
        // the shapes of the land (hills, plateaus, mountains) this many times wider and taller, in proportion; where the
        // terrains are (their regions, the mountain chains) stays: the global horizontal scale moves them apart too (#49)
        public float terrainSize = 1.0F;
        // how much terrains of one kind keep together in countries several regions wide (RegionSelector), 0: not at all
        public float terrainRegions = 0.0F;
        
        public General(int terrainSeedOffset, int terrainRegionSize, float globalVerticalScale, float globalHorizontalScale, boolean fancyMountains, boolean legacyMountainScaling) {
        	this.terrainSeedOffset = terrainSeedOffset;
        	this.terrainRegionSize = terrainRegionSize;
        	this.globalVerticalScale = globalVerticalScale;
        	this.globalHorizontalScale = globalHorizontalScale;
        	this.fancyMountains = fancyMountains;
        	this.legacyMountainScaling = legacyMountainScaling;
        }
        
        public General copy() {
        	General copy = new General(this.terrainSeedOffset, this.terrainRegionSize, this.globalVerticalScale, this.globalHorizontalScale, this.fancyMountains, this.legacyMountainScaling);
        	copy.terrainSize = this.terrainSize;
        	copy.terrainRegions = this.terrainRegions;
        	return copy;
        }
    }
    
    public static class Terrain {
    	public static final float MIN_SIZE = 0.25F;
    	public static final float MAX_SIZE = 4.0F;
    	public static final Codec<Terrain> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    		Codec.FLOAT.fieldOf("weight").forGetter((o) -> o.weight),
    		Codec.FLOAT.fieldOf("baseScale").forGetter((o) -> o.baseScale),
    		Codec.FLOAT.fieldOf("verticalScale").forGetter((o) -> o.verticalScale),
    		Codec.FLOAT.fieldOf("horizontalScale").forGetter((o) -> o.horizontalScale),
    		Codec.floatRange(MIN_SIZE, MAX_SIZE).optionalFieldOf("size", 1.0F).forGetter((o) -> o.size)
    	).apply(instance, (weight, baseScale, verticalScale, horizontalScale, size) -> {
    		Terrain terrain = new Terrain(weight, baseScale, verticalScale, horizontalScale);
    		terrain.size = size;
    		return terrain;
    	}));
    	
        public float weight;
        public float baseScale;
        public float verticalScale;
        public float horizontalScale;
        // this terrain wider and taller together, keeping its shape (#52), times the general terrain size
        public float size = 1.0F;
        
        public Terrain(float weight, float baseScale, float verticalScale, float horizontalScale) {
            this.weight = weight;
            this.baseScale = baseScale;
            this.verticalScale = verticalScale;
            this.horizontalScale = horizontalScale;
        }
        
        public Terrain copy() {
        	Terrain copy = new Terrain(this.weight, this.baseScale, this.verticalScale, this.horizontalScale);
        	copy.size = this.size;
        	return copy;
        }
    }
}
