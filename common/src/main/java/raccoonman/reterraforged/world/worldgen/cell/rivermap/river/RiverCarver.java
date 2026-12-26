package raccoonman.reterraforged.world.worldgen.cell.rivermap.river;

import java.util.Random;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.function.CurveFunction;
import raccoonman.reterraforged.world.worldgen.noise.function.CurveFunctions;
import raccoonman.reterraforged.world.worldgen.noise.module.Line;

public class RiverCarver implements Comparable<RiverCarver> {
    public final boolean main;
    private final float fade;
    private final float valleySize;
    private final float fadeInv;
    private final Range bedWidth;
    private final Range banksWidth;
    private final Range valleyWidth;
    private final Range bedDepth;
    private final Range banksDepth;
    private final float waterLine;
    // RiverConfig: the steepest valley side (height per block, 0: no limit), the squared distance it reaches, and a
    // valley along the meandering river only
    private final float valleySlope;
    private final float valleyReach2;
    private final boolean valleyFollowsMeanders;
    public final River river;
    public final RiverWarp warp;
    public final RiverConfig config;
    public CurveFunction valleyCurve;
    // #73: through a plateau, its valley is a canyon (RiverRouter)
    private boolean canyon;
    private final float canyonDepth;
    // false: as wide at the sea as inland, in a delta (#68)
    public final boolean estuary;
    
    public RiverCarver(River river, RiverWarp warp, RiverConfig config, Settings settings, Levels levels) {
        this.fade = settings.fadeIn;
        this.valleySize = settings.valleySize;
        this.fadeInv = 1.0F / settings.fadeIn;
        this.bedWidth = new Range(0.25F, (float)(config.bedWidth * config.bedWidth));
        this.banksWidth = new Range(1.5625F, (float)(config.bankWidth * config.bankWidth));
        // the valley is at least as wide as the banks (#55: banks up to 200 blocks; the narrowest valley of 0.0.6,
        // 55 blocks, held the widest banks before, 50)
        float valleySize = Math.max(settings.valleySize * config.valleyWidth, config.bankWidth * 1.1F);
        this.valleyWidth = new Range(valleySize * valleySize, valleySize * valleySize);
        // the slope limit reaches twice as far as the valley, so the tall ground beside it is cut back too
        float valleyReach = 2.0F * valleySize;
        this.valleySlope = config.valleySlope;
        this.valleyReach2 = valleyReach * valleyReach;
        this.valleyFollowsMeanders = config.valleyFollowsMeanders;
        this.canyonDepth = levels.scale(24);
        this.river = river;
        this.warp = warp;
        this.config = config;
        this.main = config.main;
        this.waterLine = levels.water;
        this.bedDepth = new Range(levels.water, config.bedHeight);
        this.banksDepth = new Range(config.minBankHeight, config.maxBankHeight);
        this.valleyCurve = settings.valleyCurve;
        this.estuary = settings.estuary;
    }

    @Override
    public int compareTo(RiverCarver o) {
        return Integer.compare(this.config.order, o.config.order);
    }
    
    // as in ReTerraForged 0.0.6: the river carves its valley, banks and bed the same everywhere; the valley settings
    // (width, steepest side, along the meanders only) are off by default
    public void carve(Cell cell, float px, float pz, float pt, float x, float z, float t) {
        float d2 = this.getDistance2(x, z, t);
        float pd2 = this.getDistance2(px, pz, pt);
        // 0.0.6: the valley follows both the meandering river (x, z) and the straight line it meanders around (px, pz),
        // so where the river meanders away a dry valley floor stays beside it
        // a canyon has the river's own walls only
        float valleyD2 = this.valleyFollowsMeanders || this.canyon ? d2 : Math.min(d2, pd2);
        if (this.valleySlope > 0.0F && !this.canyon) {
            this.limitSlope(cell, t, valleyD2);
        }
        float valleyAlpha = this.getDistanceAlpha(pt, valleyD2, this.valleyWidth);
        if (valleyAlpha == 0.0F) {
            return;
        }
        float bankHeight = this.getScaledSize(t, this.banksDepth);
        if (this.canyon) {
            // a canyon where the ground is high, the usual valley where it is low
            float high = NoiseUtil.clamp((cell.height - bankHeight) / this.canyonDepth - 0.5F, 0.0F, 1.0F);
            valleyAlpha = NoiseUtil.lerp(this.valleyCurve.apply(valleyAlpha), canyon(valleyAlpha), high * high * (3.0F - 2.0F * high));
        } else {
            valleyAlpha = this.valleyCurve.apply(valleyAlpha);
        }
        cell.riverMask = Math.min(cell.riverMask, 1.0F - valleyAlpha);
        cell.height = Math.min(NoiseUtil.lerp(cell.height, bankHeight, valleyAlpha), cell.height);
        float mouthModifier = this.estuary ? getMouthModifier(cell) : 1.0F;
        float bedHeight = this.getScaledSize(t, this.bedDepth);
        float banksAlpha = this.getDistanceAlpha(t, d2 * mouthModifier, this.banksWidth);
        if (banksAlpha == 0.0F) {
            return;
        }
        if (cell.height > bedHeight) {
            cell.height = Math.min(NoiseUtil.lerp(cell.height, bedHeight, banksAlpha), cell.height);
            this.tag(cell, bedHeight);
        }
        float bedAlpha = this.getDistanceAlpha(t, d2, this.bedWidth);
        if (bedAlpha != 0.0F && cell.height > bedHeight) {
            cell.height = NoiseUtil.lerp(cell.height, bedHeight, bedAlpha);
            this.tag(cell, bedHeight);
        }
    }
    
    // the ground above a cone around the river, rising from the banks at the steepest slope, is cut down to it; from
    // half the reach on the cut fades out, gone twice as far as the valley reaches (a cone that rose faster towards its
    // end left a new wall there in tall terrain); lower ground is left as it is
    private void limitSlope(Cell cell, float t, float dist2) {
        if (dist2 >= this.valleyReach2) {
            return;
        }
        float dist = (float) Math.sqrt(dist2);
        float above = cell.height - (this.getScaledSize(t, this.banksDepth) + this.valleySlope * dist);
        if (above > 0.0F) {
            cell.height -= above * slopeLimitWeight(dist2 / this.valleyReach2);
        }
    }

    // 1 up to half the reach, then down to 0 at the reach in an s-curve; x2: the squared share of the reach
    public static float slopeLimitWeight(float x2) {
        float fade = NoiseUtil.clamp(((float) Math.sqrt(x2) - 0.5F) * 2.0F, 0.0F, 1.0F);
        return 1.0F - fade * fade * (3.0F - 2.0F * fade);
    }
    
    // how much farther than the river's bounds (River pads them by twice 275 blocks, room for 0.0.6's widest valley of
    // 412.5 blocks and the river's warp) the carving reaches with a wider valley or the slope limit
    // the half width of the valley and of the banks where they are widest (#55: separate lakes and joined rivers keep
    // clear of the banks)
    public float valleyRadius() {
        return (float) Math.sqrt(this.valleyWidth.max());
    }

    /** The same river without an estuary (#68) */
    public RiverCarver withoutEstuary(Levels levels) {
        Settings settings = new Settings();
        settings.fadeIn = this.fade;
        settings.valleySize = this.valleySize;
        settings.valleyCurve = this.valleyCurve;
        settings.estuary = false;
        RiverCarver carver = new RiverCarver(this.river, this.warp, this.config, settings, levels);
        carver.canyon = this.canyon;
        return carver;
    }

    // before the river map is in use
    void makeCanyon() {
        this.canyon = true;
    }

    // a canyon's side: three walls with ledges between them. The curve gets 1 at the river and 0 at the rim, falling with
    // the squared distance, and gives how much of the ground above the banks is gone
    private static float canyon(float alpha) {
        float out = NoiseUtil.sqrt(Math.max(0.0F, 1.0F - alpha));
        float height = 0.38F * wall(out, 0.13F) + 0.34F * wall(out, 0.24F) + 0.28F * wall(out, 0.37F);
        return (1.0F - height) * (1.0F - 0.1F * out);
    }

    // 0 below the wall, 1 above it
    private static float wall(float out, float at) {
        float t = NoiseUtil.clamp((out - at) / 0.045F, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    public float bankRadius() {
        return (float) Math.sqrt(this.banksWidth.max());
    }

    /** How far from its line it carves at most, its sway included */
    float reach() {
        return 275.0F * 1.5F + this.extraBounds() + RiverWarp.MAX_SWAY;
    }

    public float extraBounds() {
        float reach2 = this.valleySlope > 0.0F ? this.valleyReach2 : this.valleyWidth.max();
        return Math.max(0.0F, (float) Math.sqrt(reach2) - 275.0F * 1.5F);
    }
    
    public RiverConfig createForkConfig(float t, Levels levels) {
        int bedHeight = levels.scale(this.getScaledSize(t, this.bedDepth));
        int bedWidth = (int)Math.round(Math.sqrt(this.getScaledSize(t, this.bedWidth)) * 0.75);
        int bankWidth = (int)Math.round(Math.sqrt(this.getScaledSize(t, this.banksWidth)) * 0.75);
        bedWidth = Math.max(1, bedWidth);
        bankWidth = Math.max(bedWidth + 1, bankWidth);
        return this.config.createFork(bedHeight, bedWidth, bankWidth, levels);
    }
    
    // how far (squared, in the river's warped space) its banks reach from its line at t (the river's current, RiverCurrent)
    public float bankWidth2(float t) {
        return this.getScaledSize(t, this.banksWidth);
    }

    private float getDistance2(float x, float y, float t) {
        if (t <= 0.0F) {
            return Line.distSq(x, y, this.river.x1, this.river.z1);
        }
        if (t >= 1.0F) {
            return Line.distSq(x, y, this.river.x2, this.river.z2);
        }
        float px = this.river.x1 + t * this.river.dx;
        float py = this.river.z1 + t * this.river.dz;
        return Line.distSq(x, y, px, py);
    }
    
    private float getDistanceAlpha(float t, float dist2, Range range) {
        float size2 = this.getScaledSize(t, range);
        if (dist2 >= size2) {
            return 0.0F;
        }
        return 1.0F - dist2 / size2;
    }
    
    private float getScaledSize(float t, Range range) {
        if (t < 0.0F) {
            return range.min();
        }
        if (t > 1.0F) {
            return range.max();
        }
        if (range.min() == range.max()) {
            return range.min();
        }
        if (t >= this.fade) {
            return range.max();
        }
        return NoiseUtil.lerp(range.min(), range.max(), t * this.fadeInv);
    }
    
    private void tag(Cell cell, float bedHeight) {
        if (cell.terrain.overridesRiver() && (cell.height < bedHeight || cell.height > this.waterLine)) {
            return;
        }
        cell.erosionMask = true;
        if (cell.height <= this.waterLine) {
            cell.terrain = TerrainType.RIVER;
        }
    }
    
    // below 1 towards the coast: the banks widen into an estuary (also the river's current, RiverCurrent)
    public static float getMouthModifier(Cell cell) {
        float modifier = NoiseUtil.map(cell.continentEdge, 0.0F, 0.5F, 0.5F);
        modifier *= modifier;
        return modifier;
    }
    
    // gorgeChance: the percent of valleys that are gorges (25 in ReTerraForged 0.0.6); the flat-floored ones keep their
    // 5 %, the V-shaped and the usual ones share the rest 2 : 5 as in 0.0.6, so 25 picks exactly as before
    public static CurveFunction getValleyType(Random random, int gorgeChance) {
        int value = random.nextInt(100);
        if (value < 5) {
            return CurveFunctions.scurve(0.4F, 1.0F);
        }
        int gorges = 5 + gorgeChance;
        if (value < gorges) {
            return CurveFunctions.scurve(4.0F, 5.0F);
        }
        if (value < gorges + Math.round((95 - gorgeChance) * 20.0F / 70.0F)) {
            return CurveFunctions.scurve(3.0F, 0.25F);
        }
        return CurveFunctions.scurve(2.0F, -0.5F);
    }
    
    
    
    public static class Settings {
        public float valleySize;
        public float fadeIn;
        public boolean connecting;
        public boolean estuary = true;
        public CurveFunction valleyCurve;
        
        public Settings() {
            this.valleySize = 275.0F;
            this.fadeIn = 0.7F;
            this.connecting = false;
            this.valleyCurve = CurveFunctions.scurve(2.0F, -0.5F);
        }
    }
}
