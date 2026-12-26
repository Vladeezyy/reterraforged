package raccoonman.reterraforged.world.worldgen.cell.rivermap.river;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.RiverSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.continent.Continent;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.RiverGenerator;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.Rivermap;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.gen.GenWarp;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.lake.Lake;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.lake.LakeConfig;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.wetland.Wetland;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.wetland.WetlandConfig;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Line;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil.Vec2f;
import raccoonman.reterraforged.world.worldgen.util.PosUtil;
import raccoonman.reterraforged.world.worldgen.util.Variance;

public abstract class BaseRiverGenerator<T extends Continent> implements RiverGenerator {
    protected final int count;
    protected final int continentScale;
    protected final float minEdgeValue;
    protected final int seed;
    protected final LakeConfig lake;
    protected final RiverConfig main;
    protected final RiverConfig fork;
    protected final WetlandConfig wetland;
    // false: the branch rivers that leave a main river have the sizes of the branch river sliders (their own branches
    // narrow down from them); true: the size of the main river where they meet it, as in TerraForged
    protected final boolean branchSizeFromMain;
    // the percent of valleys that are gorges (RiverSettings.gorgeChance)
    protected final int gorgeChance;
    // #55: times as many branch rivers; how much the main river systems differ in width; the share of the lakes away
    // from the rivers; pairs of main rivers joined across the continent (SimpleRiverGenerator)
    protected final float branchAmount;
    protected final float sizeVariance;
    protected final float separateLakeChance;
    protected final int connectedRivers;
    // #68: the arms of the rivers at the sea; where the shore is
    protected final RiverSettings.Delta deltas;
    private final float shore;
    private final RiverSettings riverSettings;
    private final GeneratorContext context;
    protected final T continent;
    protected final Levels levels;
    
    public BaseRiverGenerator(T continent, GeneratorContext context) {
        this.continent = continent;
        this.context = context;
        this.riverSettings = context.preset.rivers();
        this.levels = context.levels;
        this.continentScale = context.preset.world().continent.continentScale;
        this.minEdgeValue = context.preset.world().controlPoints.inland;
        this.seed = context.seed.root() + context.preset.rivers().seedOffset;
        this.count = context.preset.rivers().riverCount;
        RiverSettings rivers = context.preset.rivers();
        float valleySlope = rivers.valleySlopeGradient() * context.levels.unit;
        this.main = RiverConfig.builder(context.levels).bankHeight(context.preset.rivers().mainRivers.minBankHeight, context.preset.rivers().mainRivers.maxBankHeight).bankWidth(context.preset.rivers().mainRivers.bankWidth).bedWidth(context.preset.rivers().mainRivers.bedWidth).bedDepth(context.preset.rivers().mainRivers.bedDepth).fade(context.preset.rivers().mainRivers.fade).length(5000).main(true).order(0).valley(rivers.valleyWidth, valleySlope, rivers.valleyFollowsMeanders).build();
        this.fork = RiverConfig.builder(context.levels).bankHeight(context.preset.rivers().branchRivers.minBankHeight, context.preset.rivers().branchRivers.maxBankHeight).bankWidth(context.preset.rivers().branchRivers.bankWidth).bedWidth(context.preset.rivers().branchRivers.bedWidth).bedDepth(context.preset.rivers().branchRivers.bedDepth).fade(context.preset.rivers().branchRivers.fade).length(4500).order(1).valley(rivers.valleyWidth, valleySlope, rivers.valleyFollowsMeanders).build();
        this.wetland = new WetlandConfig(context.preset.rivers().wetlands);
        this.branchSizeFromMain = context.preset.rivers().branchSizeFromMain;
        this.gorgeChance = Math.round(NoiseUtil.clamp(rivers.gorgeChance, 0.0F, 0.95F) * 100.0F);
        this.lake = LakeConfig.of(context.preset.rivers().lakes, context.levels);
        this.lake.valleyWidth = rivers.valleyWidth;
        this.lake.valleySlope = valleySlope;
        this.branchAmount = Math.max(0.0F, rivers.branchAmount);
        this.sizeVariance = NoiseUtil.clamp(rivers.sizeVariance, 0.0F, 1.0F);
        this.separateLakeChance = NoiseUtil.clamp(rivers.lakes.separateChance, 0.0F, 1.0F);
        this.deltas = rivers.deltas;
        this.shore = context.preset.world().controlPoints.beach;
        this.connectedRivers = Math.max(0, Math.min(RiverSettings.MAX_CONNECTED_RIVERS, rivers.connectedRivers));
    }
    
    @Override
    public Rivermap generateRivers(int x, int z, long id) {
        Random random = new Random(id + this.seed);
        GenWarp warp = GenWarp.make((int) id, this.continentScale);
        List<Network.Builder> rivers = this.generateRoots(x, z, random, warp);
        Collections.shuffle(rivers, random);
        RiverRouter router = this.router();
        if (router != null) {
            router.routeRoots(rivers);
        }
        for (Network.Builder root : rivers) {
            this.generateForks(root, River.MAIN_SPACING, this.fork, random, warp, rivers, 0, router);
        }
        this.placeSeparateLakes(rivers, router);
        for (Network.Builder river : rivers) {
            this.generateWetlands(river, random);
        }
        if (this.deltas.chance > 0.0F) {
            for (Network.Builder river : rivers) {
                this.addDelta(river, rivers);
            }
        }
        Network[] networks = rivers.stream().map(Network.Builder::build).toArray(Network[]::new);
        return new Rivermap(x, z, networks, warp);
    }
    
    // #73: finds the rivers' ways for one river map; null: they run straight
    @Nullable
    protected final RiverRouter router() {
        return RiverRouter.make(this.context, this.riverSettings, this.seed, this.shore, this.minEdgeValue);
    }
    
    public List<Network.Builder> generateRoots(int x, int z, Random random, GenWarp warp) {
        return Collections.emptyList();
    }
    
    public void generateForks(Network.Builder parent, Variance spacing, RiverConfig config, Random random, GenWarp warp, List<Network.Builder> rivers, int depth, @Nullable RiverRouter router) {
        if (depth > 2) {
            return;
        }
        float length = 0.44F * parent.carver.river.length;
        if (length < 300.0f) {
            return;
        }
        int direction = random.nextBoolean() ? 1 : -1;
        // #55: closer together for more branches (1: as before, 0: none)
        float amount = this.branchAmount;
        for (float offset = 0.25F; amount > 0.0F && offset < 0.9f; offset += spacing.next(random) / amount) {
            for (boolean attempt = true; attempt; attempt = false) {
                direction = -direction;
                float parentAngle = parent.carver.river.getAngle();
                float forkAngle = direction * 6.2831855F * River.FORK_ANGLE.next(random);
                float angle = parentAngle + forkAngle;
                float dx = NoiseUtil.sin(angle);
                float dz = NoiseUtil.cos(angle);
                long v1 = parent.carver.river.pos(offset);
                float x1 = PosUtil.unpackLeftf(v1);
                float z1 = PosUtil.unpackRightf(v1);
                if (this.edgeValue(parent, x1, z1) >= this.minEdgeValue) {
                    float x2 = x1 - dx * length;
                    float z2 = z1 - dz * length;
                    if (this.edgeValue(parent, x2, z2) >= this.minEdgeValue) {
                        RiverConfig forkConfig = depth == 0 && !this.branchSizeFromMain ? config.scaled(parent.sizeScale) : parent.carver.createForkConfig(offset, this.levels);
                        River river = new River(x2, z2, x1, z1);
                        if (router == null ? !this.riverOverlaps(river, parent, rivers) : !parent.overlaps(river, parent, 250.0F) && !router.crosses(river, parent)) {
                            float valleyWidth = 275.0f * River.FORK_VALLEY.next(random);
                            RiverCarver.Settings settings = this.valleySettings(random);
                            settings.connecting = true;
                            settings.fadeIn = config.fade;
                            settings.valleySize = valleyWidth;
                            RiverWarp forkWarp = parent.carver.warp.createChild(0.15f, 0.75f, 0.65f, random);
                            RiverCarver fork = new RiverCarver(river, forkWarp, forkConfig, settings, this.levels);
                            Network.Builder builder = Network.builder(fork);
                            builder.sizeScale = parent.sizeScale;
                            builder.parent = parent;
                            parent.children.add(builder);
                            if (router != null) {
                                router.routeBranch(builder);
                            }
                            this.generateForks(builder, River.FORK_SPACING, config, random, warp, rivers, depth + 1, router);
                        }
                    }
                }
            }
        }
        this.addLake(parent, random, warp);
    }
    
    // the continent's edge value beside a river, with the rivers' bends
    private float edgeValue(Network.Builder river, float x, float z) {
        long world = RiverRouter.toWorld(river, x, z);
        return this.continent.getEdgeValue(PosUtil.unpackLeftf(world), PosUtil.unpackRightf(world));
    }
    
    public void generateWetlands(Network.Builder builder, Random random) {
        int skip = random.nextInt(this.wetland.skipSize);
        if (skip == 0) {
            float width = this.wetland.width.next(random);
            float length = this.wetland.length.next(random);
            float riverLength = builder.carver.river.length();
            float startPos = random.nextFloat() * 0.75f;
            float endPos = startPos + random.nextFloat() * (length / riverLength);
            long start = builder.carver.river.pos(startPos);
            long end = builder.carver.river.pos(endPos);
            float x1 = PosUtil.unpackLeftf(start);
            float z1 = PosUtil.unpackRightf(start);
            float x2 = PosUtil.unpackLeftf(end);
            float z2 = PosUtil.unpackRightf(end);
            builder.wetlands.add(new Wetland(random.nextInt(), new Vec2f(x1, z1), new Vec2f(x2, z2), width, this.levels));
        }
        for (Network.Builder child : builder.children) {
            this.generateWetlands(child, random);
        }
    }
    
    public void addLake(Network.Builder branch, Random random, GenWarp warp) {
        if (random.nextFloat() <= this.lake.chance) {
            float lakeSize = this.lake.sizeMin + random.nextFloat() * this.lake.sizeRange;
            // along the river from its source (0) to where it joins (1), between the lake start distances; at 0
            // (presets saved before 0.0.20) exactly the source, without a random number, as before
            float t = this.lake.distanceMax > this.lake.distanceMin ? this.lake.distanceMin + random.nextFloat() * (this.lake.distanceMax - this.lake.distanceMin) : this.lake.distanceMin;
            float cx = t == 0.0F ? branch.carver.river.x1 : PosUtil.unpackLeftf(branch.carver.river.pos(t));
            float cz = t == 0.0F ? branch.carver.river.z1 : PosUtil.unpackRightf(branch.carver.river.pos(t));
            if (this.lakeOverlapsOther(cx, cz, lakeSize, branch.lakes)) {
                return;
            }
            // #55: a share of the lakes goes away from the river, once all rivers are known (placeSeparateLakes); a
            // hash and not the random numbers, so the rest of the map stays as it was
            if (this.separateLakeChance > 0.0F && hash(Float.floatToIntBits(cx) ^ this.seed, Float.floatToIntBits(cz)) < this.separateLakeChance) {
                branch.separateLakes.add(new Network.PendingLake(cx, cz, lakeSize));
                return;
            }
            branch.lakes.add(new Lake(new Vec2f(cx, cz), lakeSize, 1.0f, this.lake));
        }
    }
    
    // #55: the lakes picked to be away from the rivers go beside their river, as far from it as the lake and the banks
    // are wide and a gap more, on a side picked by a hash; where neither side is clear of the other rivers and lakes, or
    // is in the sea, the lake stays on the river
    public void placeSeparateLakes(List<Network.Builder> roots, @Nullable RiverRouter router) {
        if (this.separateLakeChance <= 0.0F) {
            return;
        }
        List<Network.Builder> all = new ArrayList<>();
        for (Network.Builder root : roots) {
            collect(root, all);
        }
        for (Network.Builder builder : all) {
            for (Network.PendingLake pending : builder.separateLakes) {
                Lake lake = this.separateLake(builder, pending, all, router);
                if (lake == null && !this.lakeOverlapsOther(pending.x(), pending.z(), pending.size(), builder.lakes)) {
                    lake = new Lake(new Vec2f(pending.x(), pending.z()), pending.size(), 1.0F, this.lake);
                }
                if (lake != null) {
                    builder.lakes.add(lake);
                }
            }
            builder.separateLakes.clear();
        }
    }
    
    // the gap between a separate lake's shore and the banks: of its own river, which the lake follows when it meanders
    // (Network.carveLakes), and of the other rivers, which meander up to 220 blocks away from their lines (RiverWarp)
    private static final float SEPARATE_LAKE_GAP = 96.0F;
    private static final float OTHER_RIVER_GAP = 240.0F;
    private static final float[] SEPARATE_LAKE_ATTEMPTS = { 1.0F, 1.5F, 2.0F, 3.0F };
    
    private Lake separateLake(Network.Builder builder, Network.PendingLake pending, List<Network.Builder> all, @Nullable RiverRouter router) {
        River river = builder.carver.river;
        float distance = pending.size() + builder.carver.bankRadius() + SEPARATE_LAKE_GAP;
        float side = hash(Float.floatToIntBits(pending.x()), Float.floatToIntBits(pending.z()) ^ this.seed) < 0.5F ? 1.0F : -1.0F;
        // both sides, then farther out where the near ground is taken
        for (int attempt = 0; attempt < SEPARATE_LAKE_ATTEMPTS.length * 2; attempt++, side = -side) {
            float reach = distance * SEPARATE_LAKE_ATTEMPTS[attempt / 2];
            float x = pending.x() + river.normX * side * reach;
            float z = pending.z() + river.normZ * side * reach;
            if (this.edgeValue(builder, x, z) < this.minEdgeValue || this.nearRiver(x, z, pending.size(), builder, all, router)) {
                continue;
            }
            return new Lake(new Vec2f(x, z), pending.size(), 1.0F, this.lake);
        }
        return null;
    }
    
    private boolean nearRiver(float x, float z, float size, Network.Builder own, List<Network.Builder> all, @Nullable RiverRouter router) {
        if (router != null) {
            long world = RiverRouter.toWorld(own, x, z);
            float gap = size + SEPARATE_LAKE_GAP;
            return router.isNear(PosUtil.unpackLeftf(world), PosUtil.unpackRightf(world), size + own.carver.bankRadius() + OTHER_RIVER_GAP, own) || this.lakeOverlapsOther(x, z, gap, own.lakes);
        }
        for (Network.Builder other : all) {
            float gap = size + other.carver.bankRadius() + (other == own ? SEPARATE_LAKE_GAP : OTHER_RIVER_GAP);
            if (distanceToRiver2(x, z, other.carver.river) < gap * gap * 0.999F) {
                return true;
            }
            // the lakes the river has already, with the gap between the shores
            float lakeGap = size + SEPARATE_LAKE_GAP;
            if (this.lakeOverlapsOther(x, z, lakeGap, other.lakes)) {
                return true;
            }
        }
        return false;
    }
    
    // the squared distance from a point to the river's straight line between its ends
    public static float distanceToRiver2(float x, float z, River river) {
        float t = NoiseUtil.clamp(Line.distanceOnLine(x, z, river.x1, river.z1, river.x2, river.z2), 0.0F, 1.0F);
        return Line.distSq(x, z, river.x1 + river.dx * t, river.z1 + river.dz * t);
    }
    
    private static void collect(Network.Builder builder, List<Network.Builder> all) {
        all.add(builder);
        for (Network.Builder child : builder.children) {
            collect(child, all);
        }
    }
    
    // #68: some main rivers split into arms before the sea, over a fan of low land (Delta). Random numbers of its own, so
    // the rest of the map stays as it was. Not where another river is near, or the sea is not found
    private void addDelta(Network.Builder builder, List<Network.Builder> rivers) {
        River river = builder.carver.river;
        float size = this.deltas.size;
        if (river.length < size * 2.0F || hash(Float.floatToIntBits(river.x2) ^ (this.seed * 17), Float.floatToIntBits(river.z2)) >= this.deltas.chance) {
            return;
        }
        float end = river.length + SHORE_STEP;
        while (end > size && this.isSea(river.x1 + river.ndx * end, river.z1 + river.ndz * end)) {
            end -= SHORE_STEP;
        }
        // on land to its last block: a river to a lake or into another river
        if (end > river.length || end <= size * 1.5F) {
            return;
        }
        Random random = new Random(Float.floatToIntBits(river.x2) * 341873128712L + Float.floatToIntBits(river.z2) * 132897987541L + this.seed);
        size *= 0.8F + random.nextFloat() * 0.4F;
        float tip = end - size;
        float x = river.x1 + river.ndx * tip, z = river.z1 + river.ndz * tip;
        for (Network.Builder other : rivers) {
            float gap = size * 1.3F + other.carver.bankRadius();
            if (other != builder && distanceToRiver2(x + river.ndx * size * 0.6F, z + river.ndz * size * 0.6F, other.carver.river) < gap * gap) {
                return;
            }
        }
        int arms = Math.max(1, this.deltas.arms - 1);
        float step = Math.min(0.42F, 2.3F / (arms + 1));
        List<float[]> shores = new ArrayList<>();
        shores.add(new float[] { 0.0F, size });
        List<River> lines = new ArrayList<>();
        for (int i = 0; i < arms; i++) {
            // left and right in turn, the outer ones leave the river first
            int from = i / 2 + 1, outermost = (arms - 1) / 2 + 1;
            float angle = ((i & 1) == 0 ? 1 : -1) * step * (from + (random.nextFloat() - 0.5F) * 0.45F);
            float start = tip + size * 0.4F * (outermost - from) / outermost + size * 0.08F * random.nextFloat();
            float cos = NoiseUtil.cos(angle), sin = NoiseUtil.sin(angle);
            float dirX = river.ndx * cos - river.ndz * sin, dirZ = river.ndz * cos + river.ndx * sin;
            float startX = river.x1 + river.ndx * start, startZ = river.z1 + river.ndz * start;
            float length = size * 0.4F;
            while (length < size * 2.0F && !this.isSea(startX + dirX * length, startZ + dirZ * length)) {
                length += SHORE_STEP;
            }
            if (length >= size * 2.0F) {
                continue;
            }
            float toX = startX + dirX * length - x, toZ = startZ + dirZ * length - z;
            shores.add(new float[] { (float) Math.atan2(toX * -river.ndz + toZ * river.ndx, toX * river.ndx + toZ * river.ndz), NoiseUtil.sqrt(toX * toX + toZ * toZ) });
            // on through the mud flats in front of the land
            length += size * 0.4F;
            lines.add(new River(startX, startZ, startX + dirX * length, startZ + dirZ * length));
        }
        if (lines.isEmpty()) {
            return;
        }
        shores.sort((a, b) -> Float.compare(a[0], b[0]));
        float[] angles = new float[shores.size()], distances = new float[shores.size()];
        for (int i = 0; i < angles.length; i++) {
            angles[i] = shores.get(i)[0];
            distances[i] = shores.get(i)[1];
        }
        builder.delta = new Delta(random.nextInt(), x, z, river.ndx, river.ndz, angles, distances, size * 0.25F, this.levels);
        builder.carver = builder.carver.withoutEstuary(this.levels);
        for (River line : lines) {
            RiverCarver.Settings settings = new RiverCarver.Settings();
            settings.fadeIn = 0.0F;
            settings.valleySize = 60.0F;
            settings.estuary = false;
            RiverWarp warp = new RiverWarp(random.nextInt(), 0.2F, 0.8F, 0.006F, 14.0F + random.nextFloat() * 14.0F);
            RiverConfig config = this.main.scaled(builder.sizeScale * (0.45F + random.nextFloat() * 0.3F));
            Network.Builder arm = Network.builder(new RiverCarver(line, warp, config, settings, this.levels));
            arm.sizeScale = builder.sizeScale;
            builder.children.add(arm);
        }
    }

    private static final float SHORE_STEP = 8.0F;

    private boolean isSea(float x, float z) {
        return this.continent.getEdgeValue(x, z) < this.shore;
    }
    
    // #55 (river size variance): how much wider a main river system is, from 2^-variance to 2^variance, by a hash of
    // where it starts (the same river on every run, without taking a random number from the rest of the map)
    public float sizeScale(float x, float z) {
        if (this.sizeVariance <= 0.0F) {
            return 1.0F;
        }
        float r = hash(Float.floatToIntBits(x) ^ (this.seed * 31), Float.floatToIntBits(z));
        return (float) Math.pow(2.0, this.sizeVariance * (2.0F * r - 1.0F));
    }
    
    // a number in [0, 1) from two ints (SplitMix64)
    public static float hash(int a, int b) {
        long h = ((long) a << 32) ^ (b & 0xFFFFFFFFL);
        h += 0x9E3779B97F4A7C15L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 40) * 0x1.0p-24F;
    }
    
    public boolean riverOverlaps(River river, Network.Builder parent, List<Network.Builder> rivers) {
        for (Network.Builder other : rivers) {
            if (other.overlaps(river, parent, 250.0f)) {
                return true;
            }
        }
        return false;
    }
    
    public boolean lakeOverlapsOther(float x, float z, float size, List<Lake> lakes) {
        float dist2 = size * size;
        for (Lake other : lakes) {
            if (other.overlaps(x, z, dist2)) {
                return true;
            }
        }
        return false;
    }
    
    
    

    // a valley curve with the preset's share of gorges
    public RiverCarver.Settings valleySettings(Random random) {
        RiverCarver.Settings settings = new RiverCarver.Settings();
        settings.valleyCurve = RiverCarver.getValleyType(random, this.gorgeChance);
        return settings;
    }
}
