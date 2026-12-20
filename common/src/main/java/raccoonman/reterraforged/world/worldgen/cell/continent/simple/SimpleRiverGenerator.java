package raccoonman.reterraforged.world.worldgen.cell.continent.simple;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.continent.SimpleContinent;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.gen.GenWarp;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.lake.Lake;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.BaseRiverGenerator;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverCarver;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverConfig;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverWarp;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Line;

public class SimpleRiverGenerator extends BaseRiverGenerator<SimpleContinent> {
	// #55: joined rivers keep this far (plus both banks) from the other rivers and lakes
	private static final float CONNECTION_GAP = 64.0F;
	// and are at least this far apart in angle around the continent's center (120 degrees)
	private static final float MIN_CONNECTION_ANGLE = 6.2831855F / 3.0F;
	private static final int INLAND_SAMPLES = 16;
	
	public SimpleRiverGenerator(SimpleContinent continent, GeneratorContext context) {
		super(continent, context);
	}

	@Override
	public List<Network.Builder> generateRoots(int x, int z, Random random, GenWarp warp) {
		float start = random.nextFloat();
		float spacing = 6.2831855F / this.count;
		float spaceVar = spacing * 0.75F;
		float spaceBias = -spaceVar / 2.0F;
		List<Network.Builder> roots = new ArrayList<>(this.count);
		float[] angles = new float[this.count];
		RiverCarver.Settings[] rootSettings = new RiverCarver.Settings[this.count];
		for (int i = 0; i < this.count; ++i) {
			float variance = random.nextFloat() * spaceVar + spaceBias;
			float angle = start + spacing * i + variance;
			float dx = NoiseUtil.sin(angle);
			float dz = NoiseUtil.cos(angle);
			float startMod = 0.05F + random.nextFloat() * 0.45F;
			float length = this.continent.getDistanceToOcean(x, z, dx, dz);
			float startDist = Math.max(400.0F, startMod * length);
			float x2 = x + dx * startDist;
			float z2 = z + dz * startDist;
			float x3 = x + dx * length;
			float z3 = z + dz * length;
			float valleyWidth = 275.0F * River.MAIN_VALLEY.next(random);
			River river = new River((float) (int) x2, (float) (int) z2, (float) (int) x3, (float) (int) z3);
			RiverCarver.Settings settings = this.valleySettings(random);
			settings.fadeIn = this.main.fade;
			settings.valleySize = valleyWidth;
			RiverWarp riverWarp = RiverWarp.create(0.1F, 0.85F, random);
			float sizeScale = this.sizeScale(river.x1, river.z1);
			RiverCarver carver = new RiverCarver(river, riverWarp, this.main.scaled(sizeScale), settings, this.levels);
			Network.Builder branch = Network.builder(carver);
			branch.sizeScale = sizeScale;
			roots.add(branch);
			angles[i] = angle;
			rootSettings[i] = settings;
			this.addLake(branch, random, warp);
		}
		if (this.connectedRivers > 0) {
			this.connectRivers(x, z, roots, angles, rootSettings);
		}
		return roots;
	}
	
	// #55: up to connectedRivers pairs of opposite main rivers (at least 120 degrees apart) become one river across the
	// continent: a river between their sources joins them, and the three are as wide from end to end as the pair's
	// first river at its mouth. The joins keep clear of each other (two joins through the middle would cross, so with
	// more than one the pairs are picked to lie side by side), of the other rivers and lakes, and of the sea; the most
	// opposite pairs that fit win. Random numbers of their own: the rest of the map is the same as without the joins.
	private void connectRivers(int x, int z, List<Network.Builder> roots, float[] angles, RiverCarver.Settings[] rootSettings) {
		int count = roots.size();
		List<Join> joins = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			for (int j = i + 1; j < count; j++) {
				float angle = angleBetween(angles[i], angles[j]);
				if (angle < MIN_CONNECTION_ANGLE) {
					continue;
				}
				Network.Builder first = roots.get(i);
				Network.Builder second = roots.get(j);
				River join = new River(first.carver.river.x1, first.carver.river.z1, second.carver.river.x1, second.carver.river.z1);
				float bank = Math.max(first.carver.bankRadius(), second.carver.bankRadius());
				if (this.isInland(join) && this.isClear(join, bank, first, second, roots)) {
					joins.add(new Join(i, j, join, bank, (float) Math.PI - angle));
				}
			}
		}
		joins.sort(Comparator.comparingDouble(Join::skew));
		List<Join> chosen = new ArrayList<>();
		for (int target = Math.min(this.connectedRivers, count / 2); target > 0; target--) {
			if (pick(joins, 0, target, chosen)) {
				break;
			}
		}
		Random random = new Random(this.seed * 341873128712L + x * 132897987541L + z);
		for (Join join : chosen) {
			Network.Builder first = roots.get(join.first());
			Network.Builder second = roots.get(join.second());
			RiverConfig config = this.main.scaled(first.sizeScale);
			// the pair starts at full width, where the joining river meets it
			rootSettings[join.first()].fadeIn = 0.0F;
			rootSettings[join.second()].fadeIn = 0.0F;
			first.carver = new RiverCarver(first.carver.river, first.carver.warp, config, rootSettings[join.first()], this.levels);
			second.carver = new RiverCarver(second.carver.river, second.carver.warp, config, rootSettings[join.second()], this.levels);
			second.sizeScale = first.sizeScale;
			RiverCarver.Settings settings = this.valleySettings(random);
			settings.fadeIn = 0.0F;
			settings.valleySize = 275.0F * River.MAIN_VALLEY.next(random);
			Network.Builder joined = Network.builder(new RiverCarver(join.river(), RiverWarp.create(0.1F, 0.85F, random), config, settings, this.levels));
			joined.sizeScale = first.sizeScale;
			roots.add(joined);
		}
	}
	
	private record Join(int first, int second, River river, float bank, float skew) {
	}
	
	// the first set of target joins (in the order of the list, most opposite first) with no river shared and no two close
	private static boolean pick(List<Join> joins, int from, int target, List<Join> chosen) {
		for (int k = from; k < joins.size(); k++) {
			Join join = joins.get(k);
			if (!fits(join, chosen)) {
				continue;
			}
			chosen.add(join);
			if (chosen.size() == target || pick(joins, k + 1, target, chosen)) {
				return true;
			}
			chosen.remove(chosen.size() - 1);
		}
		return false;
	}
	
	private static boolean fits(Join join, List<Join> chosen) {
		for (Join other : chosen) {
			if (other.first() == join.first() || other.first() == join.second() || other.second() == join.first() || other.second() == join.second()) {
				return false;
			}
			float gap = join.bank() + other.bank() + CONNECTION_GAP;
			if (distance2(join.river(), other.river()) < gap * gap) {
				return false;
			}
		}
		return true;
	}
	
	private boolean isInland(River river) {
		for (int i = 1; i < INLAND_SAMPLES; i++) {
			float t = (float) i / INLAND_SAMPLES;
			if (this.continent.getEdgeValue(river.x1 + river.dx * t, river.z1 + river.dz * t) < this.minEdgeValue) {
				return false;
			}
		}
		return true;
	}
	
	// clear of the other rivers (their lines) and lakes, beside the two rivers it joins
	private boolean isClear(River join, float bank, Network.Builder first, Network.Builder second, List<Network.Builder> roots) {
		for (Network.Builder other : roots) {
			if (other == first || other == second) {
				continue;
			}
			float gap = bank + other.carver.bankRadius() + CONNECTION_GAP;
			if (distance2(join, other.carver.river) < gap * gap) {
				return false;
			}
			for (Lake lake : other.lakes) {
				float lakeGap = bank + lake.radius() + CONNECTION_GAP;
				if (distanceToRiver2(lake.center().x(), lake.center().y(), join) < lakeGap * lakeGap) {
					return false;
				}
			}
		}
		return true;
	}
	
	// the squared distance between two rivers' lines, 0 where they cross
	private static float distance2(River a, River b) {
		if (Line.intersect(a.x1, a.z1, a.x2, a.z2, b.x1, b.z1, b.x2, b.z2)) {
			return 0.0F;
		}
		return Math.min(Math.min(distanceToRiver2(a.x1, a.z1, b), distanceToRiver2(a.x2, a.z2, b)), Math.min(distanceToRiver2(b.x1, b.z1, a), distanceToRiver2(b.x2, b.z2, a)));
	}
	
	// the angle between two directions, 0 to pi
	private static float angleBetween(float a, float b) {
		float d = Math.abs(a - b) % 6.2831855F;
		return d > (float) Math.PI ? 6.2831855F - d : d;
	}
}
