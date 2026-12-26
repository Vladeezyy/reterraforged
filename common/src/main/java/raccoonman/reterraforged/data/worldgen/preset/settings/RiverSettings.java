package raccoonman.reterraforged.data.worldgen.preset.settings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class RiverSettings {
	// the steepest valley side in degrees; 90: no limit (the valley's own shape, which can be a cliff)
	public static final int NO_SLOPE_LIMIT = 90;
	// the share of rivers whose valley is a gorge, as in ReTerraForged 0.0.6
	public static final float DEFAULT_GORGE_CHANCE = 0.25F;
	// #55: up to three times the branch rivers, up to three pairs of main rivers joined across the continent
	public static final float MAX_BRANCH_AMOUNT = 3.0F;
	public static final int MAX_CONNECTED_RIVERS = 3;
	// #55: wider and deeper rivers, larger wetlands (were 10, 20, 50 and 500)
	public static final int MAX_BED_DEPTH = 20;
	public static final int MAX_BED_WIDTH = 80;
	public static final int MAX_BANK_WIDTH = 200;
	public static final int MAX_WETLAND_SIZE = 2000;
	public static final Codec<RiverSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Codec.INT.fieldOf("seedOffset").forGetter((o) -> o.seedOffset),
		Codec.INT.fieldOf("riverCount").forGetter((o) -> o.riverCount),
		River.CODEC.fieldOf("mainRivers").forGetter((o) -> o.mainRivers),
		River.CODEC.fieldOf("branchRivers").forGetter((o) -> o.branchRivers),
		Lake.CODEC.fieldOf("lakes").forGetter((o) -> o.lakes),
		Wetland.CODEC.fieldOf("wetlands").forGetter((o) -> o.wetlands),
		// added in 0.0.20: off, the branch rivers take the sizes of their own sliders; on (presets saved before), the
		// size of the river they branch from where they meet it, as in TerraForged (the branch sliders did nothing)
		Codec.BOOL.optionalFieldOf("branchSizeFromMain", true).forGetter((o) -> o.branchSizeFromMain),
		// added in 0.0.27 (#29), the defaults keep the valleys of ReTerraForged 0.0.6
		Codec.FLOAT.optionalFieldOf("valleyWidth", 1.0F).forGetter((o) -> o.valleyWidth),
		Codec.INT.optionalFieldOf("valleySlope", NO_SLOPE_LIMIT).forGetter((o) -> o.valleySlope),
		Codec.BOOL.optionalFieldOf("valleyFollowsMeanders", false).forGetter((o) -> o.valleyFollowsMeanders),
		Codec.FLOAT.optionalFieldOf("gorgeChance", DEFAULT_GORGE_CHANCE).forGetter((o) -> o.gorgeChance),
		// added in 0.0.42 (#55), the defaults keep the rivers as before
		Codec.FLOAT.optionalFieldOf("branchAmount", 1.0F).forGetter((o) -> o.branchAmount),
		Codec.FLOAT.optionalFieldOf("sizeVariance", 0.0F).forGetter((o) -> o.sizeVariance),
		Codec.INT.optionalFieldOf("connectedRivers", 0).forGetter((o) -> o.connectedRivers),
		// added in 0.0.43 (#68): none before
		Delta.CODEC.optionalFieldOf("deltas").forGetter((o) -> java.util.Optional.of(o.deltas)),
		// added in 0.0.45 (#73): straight rivers before
		Course.CODEC.optionalFieldOf("course").forGetter((o) -> java.util.Optional.of(o.course))
	).apply(instance, (seedOffset, riverCount, mainRivers, branchRivers, lakes, wetlands, branchSizeFromMain, valleyWidth, valleySlope, valleyFollowsMeanders, gorgeChance, branchAmount, sizeVariance, connectedRivers, deltas, course) -> {
		RiverSettings settings = new RiverSettings(seedOffset, riverCount, mainRivers, branchRivers, lakes, wetlands);
		settings.branchSizeFromMain = branchSizeFromMain;
		settings.valleyWidth = valleyWidth;
		settings.valleySlope = valleySlope;
		settings.valleyFollowsMeanders = valleyFollowsMeanders;
		settings.gorgeChance = gorgeChance;
		settings.branchAmount = branchAmount;
		settings.sizeVariance = sizeVariance;
		settings.connectedRivers = connectedRivers;
		deltas.ifPresent((d) -> settings.deltas = d);
		course.ifPresent((c) -> settings.course = c);
		return settings;
	}));
	
    public int seedOffset;
    public int riverCount;
    public final River mainRivers;
    public final River branchRivers;
    public final Lake lakes;
    public final Wetland wetlands;
    public boolean branchSizeFromMain = true;
    // how wide the valleys of the rivers and lakes are, times their width in 0.0.6
    public float valleyWidth = 1.0F;
    // the steepest side of a valley in degrees (NO_SLOPE_LIMIT: as steep as its shape makes it)
    public int valleySlope = NO_SLOPE_LIMIT;
    // true: the valley follows the meandering river only; false: also the straight line the river meanders around,
    // which leaves a dry valley floor beside the river where it meanders away (as in 0.0.6)
    public boolean valleyFollowsMeanders = false;
    // the share of rivers (and branches) whose valley is a gorge: steep sides close to the water (RiverCarver.getValleyType)
    public float gorgeChance = DEFAULT_GORGE_CHANCE;
    // how many branch rivers leave a river, times as many as before (0: none)
    public float branchAmount = 1.0F;
    // how much the main rivers differ in width: each river system is up to 2^variance times wider or narrower
    public float sizeVariance = 0.0F;
    // how many pairs of main rivers are joined into one river across the continent (not with the Fancy continent)
    public int connectedRivers = 0;
    public Delta deltas = new Delta(0.0F, Delta.DEFAULT_SIZE, Delta.DEFAULT_ARMS);
    public Course course = new Course(0.0F, 0.0F, 0.0F);
    
    public RiverSettings(int seedOffset, int riverCount, River mainRivers, River branchRivers, Lake lakes, Wetland wetlands) {
        this.seedOffset = seedOffset;
        this.riverCount = riverCount;
        this.mainRivers = mainRivers;
        this.branchRivers = branchRivers;
        this.lakes = lakes;
        this.wetlands = wetlands;
    }
    
    // the steepest valley side as height per horizontal block, 0 for no limit
    public float valleySlopeGradient() {
    	if (this.valleySlope >= NO_SLOPE_LIMIT) {
    		return 0.0F;
    	}
    	return (float) Math.tan(Math.toRadians(Math.max(1, this.valleySlope)));
    }
    
    public RiverSettings copy() {
    	RiverSettings copy = new RiverSettings(this.seedOffset, this.riverCount, this.mainRivers.copy(), this.branchRivers.copy(), this.lakes.copy(), this.wetlands.copy());
    	copy.branchSizeFromMain = this.branchSizeFromMain;
    	copy.valleyWidth = this.valleyWidth;
    	copy.valleySlope = this.valleySlope;
    	copy.valleyFollowsMeanders = this.valleyFollowsMeanders;
    	copy.gorgeChance = this.gorgeChance;
    	copy.branchAmount = this.branchAmount;
    	copy.sizeVariance = this.sizeVariance;
    	copy.connectedRivers = this.connectedRivers;
    	copy.deltas = this.deltas.copy();
    	copy.course = this.course.copy();
    	return copy;
    }

    // the share of the main rivers that split into arms before the sea (#68), how far from the sea they split, in blocks,
    // and into how many arms
    public static class Delta {
    	public static final int MIN_SIZE = 100, MAX_SIZE = 800, DEFAULT_SIZE = 400;
    	public static final int MIN_ARMS = 2, MAX_ARMS = 7, DEFAULT_ARMS = 5;
    	public static final Codec<Delta> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    		Codec.FLOAT.fieldOf("chance").forGetter((o) -> o.chance),
    		Codec.INT.fieldOf("size").forGetter((o) -> o.size),
    		Codec.INT.fieldOf("arms").forGetter((o) -> o.arms)
    	).apply(instance, Delta::new));

        public float chance;
        public int size;
        public int arms;

        public Delta(float chance, int size, int arms) {
        	this.chance = chance;
        	this.size = size;
        	this.arms = arms;
        }

        public Delta copy() {
        	return new Delta(this.chance, this.size, this.arms);
        }
    }

    // the way the rivers take (#73, RiverRouter): the share of them that go around mountains, how wide the curves of all of
    // them are, and the share of the main rivers that run through the plateaus near them, in a canyon
    public static class Course {
    	public static final Codec<Course> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    		Codec.FLOAT.fieldOf("aroundMountains").forGetter((o) -> o.aroundMountains),
    		Codec.FLOAT.fieldOf("curves").forGetter((o) -> o.curves),
    		Codec.FLOAT.fieldOf("canyons").forGetter((o) -> o.canyons)
    	).apply(instance, Course::new));

        public float aroundMountains;
        public float curves;
        public float canyons;

        public Course(float aroundMountains, float curves, float canyons) {
        	this.aroundMountains = aroundMountains;
        	this.curves = curves;
        	this.canyons = canyons;
        }

        public boolean isStraight() {
        	return this.aroundMountains <= 0.0F && this.curves <= 0.0F && this.canyons <= 0.0F;
        }

        public Course copy() {
        	return new Course(this.aroundMountains, this.curves, this.canyons);
        }
    }

    public static class River {
    	public static final Codec<River> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    		Codec.INT.fieldOf("bedDepth").forGetter((o) -> o.bedDepth),
    		Codec.INT.fieldOf("minBankHeight").forGetter((o) -> o.minBankHeight),
    		Codec.INT.fieldOf("maxBankHeight").forGetter((o) -> o.maxBankHeight),
    		Codec.INT.fieldOf("bankWidth").forGetter((o) -> o.bankWidth),
    		Codec.INT.fieldOf("bedWidth").forGetter((o) -> o.bedWidth),
    		Codec.FLOAT.fieldOf("fade").forGetter((o) -> o.fade)
    	).apply(instance, River::new));
    	
        public int bedDepth;
        public int minBankHeight;
        public int maxBankHeight;
        public int bedWidth;
        public int bankWidth;
        public float fade;
        
        public River(int bedDepth, int minBankHeight, int maxBankHeight, int bankWidth, int bedWidth, float fade) {
            this.bedDepth = bedDepth;
            this.minBankHeight = minBankHeight;
            this.maxBankHeight = maxBankHeight;
            this.bankWidth = bankWidth;
            this.bedWidth = bedWidth;
            this.fade = fade;
        }
        
        public River copy() {
        	return new River(this.bedDepth, this.minBankHeight, this.maxBankHeight, this.bankWidth, this.bedWidth, this.fade);
        }
    }
    
    public static class Lake {
    	public static final Codec<Lake> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    		Codec.FLOAT.fieldOf("chance").forGetter((o) -> o.chance),
    		Codec.FLOAT.fieldOf("minStartDistance").forGetter((o) -> o.minStartDistance),
    		Codec.FLOAT.fieldOf("maxStartDistance").forGetter((o) -> o.maxStartDistance),
    		Codec.INT.fieldOf("depth").forGetter((o) -> o.depth),
    		Codec.INT.fieldOf("sizeMin").forGetter((o) -> o.sizeMin),
    		Codec.INT.fieldOf("sizeMax").forGetter((o) -> o.sizeMax),
    		Codec.INT.fieldOf("minBankHeight").forGetter((o) -> o.minBankHeight),
    		Codec.INT.fieldOf("maxBankHeight").forGetter((o) -> o.maxBankHeight),
    		// added in 0.0.42 (#55): the share of the lakes away from the rivers
    		Codec.FLOAT.optionalFieldOf("separateChance", 0.0F).forGetter((o) -> o.separateChance)
    	).apply(instance, (chance, minStartDistance, maxStartDistance, depth, sizeMin, sizeMax, minBankHeight, maxBankHeight, separateChance) -> {
    		Lake lake = new Lake(chance, minStartDistance, maxStartDistance, depth, sizeMin, sizeMax, minBankHeight, maxBankHeight);
    		lake.separateChance = separateChance;
    		return lake;
    	}));

        public float chance;
        public float minStartDistance;
        public float maxStartDistance;
        public int depth;
        public int sizeMin;
        public int sizeMax;
        public int minBankHeight;
        public int maxBankHeight;
        public float separateChance = 0.0F;
        
        public Lake(float chance, float minStartDistance, float maxStartDistance, int depth, int sizeMin, int sizeMax, int minBankHeight, int maxBankHeight) {
        	this.chance = chance;
        	this.minStartDistance = minStartDistance;
        	this.maxStartDistance = maxStartDistance;
        	this.depth = depth;
        	this.sizeMin= sizeMin;
        	this.sizeMax = sizeMax;
        	this.minBankHeight = minBankHeight;
        	this.maxBankHeight = maxBankHeight;
        }
        
        public Lake copy() {
        	Lake copy = new Lake(this.chance, this.minStartDistance, this.maxStartDistance, this.depth, this.sizeMin, this.sizeMax, this.minBankHeight, this.maxBankHeight);
        	copy.separateChance = this.separateChance;
        	return copy;
        }
    }
    
    public static class Wetland {
    	public static final Codec<Wetland> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    		Codec.FLOAT.fieldOf("chance").forGetter((o) -> o.chance),
    		Codec.INT.fieldOf("sizeMin").forGetter((o) -> o.sizeMin),
    		Codec.INT.fieldOf("sizeMax").forGetter((o) -> o.sizeMax)
    	).apply(instance, Wetland::new));
    	
        public float chance;
        public int sizeMin;
        public int sizeMax;
        
        public Wetland(float chance, int sizeMin, int sizeMax) {
        	this.chance = chance;
        	this.sizeMin = sizeMin;
        	this.sizeMax = sizeMax;
        }
        
        public Wetland copy() {
        	return new Wetland(this.chance, this.sizeMin, this.sizeMax);
        }
    }
}
