package raccoonman.reterraforged.world.worldgen.cell.rivermap.river;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.RiverSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.terrain.ITerrain;
import raccoonman.reterraforged.world.worldgen.cell.terrain.Terrain;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Line;
import raccoonman.reterraforged.world.worldgen.util.PosUtil;

/**
 * Finds the ways of the rivers (#73): around the mountains, in wide curves, or through a plateau. The strip of land beside a
 * river's straight line is a grid of points along and across it; the way is the cheapest one through it from end to end,
 * where high ground, the sea and the other rivers cost. Worked out once for a continent's river map, from the terrain
 * without rivers. Off (null) with all of its settings at 0: the rivers are the straight ones they were.
 */
public final class RiverRouter {
	private static final float ALONG = 112.0F, ACROSS = 45.0F;
	// how far a river may go aside, main ones and branches
	private static final float MAIN_REACH = 1000.0F, BRANCH_REACH = 360.0F;
	// a way moves this many points across from one along to the next at most
	private static final int TURN = 2;
	private static final float RIVER_GAP = 340.0F;
	private static final float SHORTEST = 420.0F;

	private final GeneratorContext context;
	private final RiverSettings.Course settings;
	private final int seed;
	private final float shore, inland, straightMouth;
	// the rivers of the map that have their way already, in the world
	private final List<float[]> lines = new ArrayList<>();

	private RiverRouter(GeneratorContext context, RiverSettings settings, int seed, float shore, float inland) {
		this.context = context;
		this.settings = settings.course;
		this.seed = seed;
		this.shore = shore;
		this.inland = inland;
		// the fan of a delta lies along the straight line
		this.straightMouth = settings.deltas.chance > 0.0F ? settings.deltas.size * 1.7F : 0.0F;
	}

	/** One for each river map */
	@Nullable
	static RiverRouter make(GeneratorContext context, RiverSettings settings, int seed, float shore, float inland) {
		return settings.course.isStraight() ? null : new RiverRouter(context, settings, seed, shore, inland);
	}

	/** The main rivers: each keeps away from the ways of the ones before it and the straight lines of the ones after it */
	public void routeRoots(List<Network.Builder> roots) {
		int first = this.lines.size();
		for (Network.Builder root : roots) {
			this.lines.add(line(root));
		}
		for (int i = 0; i < roots.size(); i++) {
			this.route(roots.get(i), true, first + i);
		}
	}

	/** A branch, once its place is taken */
	void routeBranch(Network.Builder branch) {
		this.lines.add(line(branch));
		this.route(branch, false, this.lines.size() - 1);
	}

	/** Whether a branch from its source to its mouth would cross another river than the one it leaves */
	public boolean crosses(River river, @Nullable Network.Builder parent) {
		float[] line = line(river, parent);
		float[] own = parent == null ? null : parent.line;
		for (float[] other : this.lines) {
			if (other != own && crosses(line, other)) {
				return true;
			}
		}
		return false;
	}

	/** Whether a river other than the lake's own is nearer to a place in the world than the gap */
	boolean isNear(float x, float z, float gap, Network.Builder own) {
		for (float[] line : this.lines) {
			if (line != own.line && distance2(line, x, z) < gap * gap) {
				return true;
			}
		}
		return false;
	}

	private void route(Network.Builder builder, boolean main, int index) {
		River river = builder.carver.river;
		builder.line = this.lines.get(index);
		if (river.length < SHORTEST) {
			return;
		}
		int h = Float.floatToIntBits(river.x1) ^ (this.seed * 47), h2 = Float.floatToIntBits(river.z1);
		boolean around = BaseRiverGenerator.hash(h, h2) < this.settings.aroundMountains;
		boolean canyon = main && BaseRiverGenerator.hash(h + 1, h2) < this.settings.canyons;
		if (!around && !canyon && this.settings.curves <= 0.0F) {
			return;
		}
		int along = Math.max(5, Math.min(48, Math.round(river.length / ALONG)));
		float step = river.length / along;
		float reach = Math.min(main ? MAIN_REACH : BRANCH_REACH, river.length * (main ? 0.38F : 0.28F));
		float across = Math.min(ACROSS, step * 0.4F);
		int side = Math.max(2, Math.round(reach / across)), width = side * 2 + 1;
		int free = along - Math.max(1, NoiseUtil.floor(Math.min(this.straightMouth, river.length * 0.5F) / step));
		float[] wanted = this.curve(h, h2, along, step, reach);
		List<float[]> near = this.near(builder, index, reach + RIVER_GAP * 1.5F);

		float[][] cost = new float[along + 1][width];
		int[][] from = new int[along + 1][width];
		Cell cell = new Cell();
		Heightmap heightmap = this.context.generator.getHeightmap();
		float[] ground = new float[width];
		for (int i = 0; i <= along; i++) {
			float t = i / (float) along;
			int most = i == 0 || i >= free ? 0 : side;
			float px = river.x1 + river.dx * t, pz = river.z1 + river.dz * t;
			// the river itself sways around its line
			long sway = builder.carver.warp.getOffset(px, pz, t, river);
			px -= PosUtil.unpackLeftf(sway);
			pz -= PosUtil.unpackRightf(sway);
			boolean ends = most == 0;
			float middle = 0.0F, straightGap = Float.MAX_VALUE;
			if (!ends) {
				long world = toWorld(builder.parent, px, pz);
				straightGap = distance(near, PosUtil.unpackLeftf(world), PosUtil.unpackRightf(world));
				middle = this.context.generator.getHeightmap().continent().getEdgeValue(PosUtil.unpackLeftf(world), PosUtil.unpackRightf(world));
			}
			for (int k = side - most; k <= side + most; k++) {
				if (ends) {
					ground[k] = 0.0F;
					continue;
				}
				float off = (k - side) * across;
				long world = toWorld(builder.parent, px + river.normX * off, pz + river.normZ * off);
				float x = PosUtil.unpackLeftf(world), z = PosUtil.unpackRightf(world);
				heightmap.applyTerrain(cell.reset(), x, z);
				float above = Math.max(0.0F, (cell.height - heightmap.levels().water) / heightmap.levels().unit);
				float price = 0.0F;
				if (canyon && above > 12.0F && isPlateau(cell.terrain)) {
					price -= 220.0F;
				} else if (around) {
					price += above + above * above / 60.0F;
				}
				// not out into the sea or along the shore, where its straight line is inland
				if (cell.continentEdge < this.shore && middle >= this.shore) {
					price += 900.0F;
				} else if (cell.continentEdge < this.inland && middle >= this.inland) {
					price += 300.0F;
				}
				float gap = Math.min(RIVER_GAP, straightGap * 0.9F), distance = distance(near, x, z);
				if (distance < gap) {
					price += 500.0F * (1.0F - distance / gap) + 40.0F;
				}
				ground[k] = price;
			}
			for (int k = 0; k < width; k++) {
				if (Math.abs(k - side) > most) {
					cost[i][k] = Float.MAX_VALUE;
					continue;
				}
				// the valley is wider than a step across
				float here = ends ? 0.0F : ground[k] * 0.5F + ground[Math.max(side - most, k - 1)] * 0.25F + ground[Math.min(side + most, k + 1)] * 0.25F;
				float off = ((k - side) * across - wanted[i]) / reach;
				here += off * off * (around || canyon ? 60.0F : 400.0F);
				if (i == 0) {
					cost[i][k] = here;
					continue;
				}
				float best = Float.MAX_VALUE;
				for (int turn = -TURN; turn <= TURN; turn++) {
					int k0 = k + turn;
					if (k0 >= 0 && k0 < width && cost[i - 1][k0] < Float.MAX_VALUE && cost[i - 1][k0] + turn * turn * 4.0F < best) {
						best = cost[i - 1][k0] + turn * turn * 4.0F;
						from[i][k] = k0;
					}
				}
				cost[i][k] = best == Float.MAX_VALUE ? best : best + here;
			}
		}
		if (cost[along][side] == Float.MAX_VALUE) {
			return;
		}
		float[] points = new float[along + 1];
		int at = side;
		for (int i = along; i > 0; i--) {
			points[i] = (at - side) * across;
			at = from[i][at];
		}
		for (int round = 0; round < 2; round++) {
			float before = points[0];
			for (int i = 1; i < free; i++) {
				float point = points[i];
				points[i] = (before + 2.0F * point + points[i + 1]) / 4.0F;
				before = point;
			}
		}
		points[0] = points[along] = 0.0F;
		RiverBend bend = new RiverBend(points);
		if (bend.reach >= 4.0F) {
			river.bend = bend;
		}
		if (canyon) {
			builder.carver.makeCanyon();
		}
		this.lines.set(index, builder.line = line(builder));
	}

	// the wide curves a river would take on flat land: two waves, no steeper than a river can turn
	private float[] curve(int h, int h2, int along, float step, float reach) {
		float[] points = new float[along + 1];
		float curves = Math.min(1.0F, this.settings.curves);
		if (curves <= 0.0F) {
			return points;
		}
		float wave = 1300.0F + 1300.0F * BaseRiverGenerator.hash(h + 2, h2), wave2 = wave * (0.4F + 0.15F * BaseRiverGenerator.hash(h + 3, h2));
		float phase = NoiseUtil.PI2 * BaseRiverGenerator.hash(h + 4, h2), phase2 = NoiseUtil.PI2 * BaseRiverGenerator.hash(h + 5, h2);
		for (int i = 1; i < along; i++) {
			float distance = i * step, end = Math.min(distance, (along - i) * step);
			float fade = Math.min(1.0F, end / 450.0F);
			float point = wave * 0.125F * NoiseUtil.sin(distance / wave * NoiseUtil.PI2 + phase) + wave2 * 0.06F * NoiseUtil.sin(distance / wave2 * NoiseUtil.PI2 + phase2);
			points[i] = NoiseUtil.clamp(point * fade * (3.0F - 2.0F * fade) * fade * curves, -reach, reach);
		}
		return points;
	}

	public static boolean isPlateau(Terrain terrain) {
		ITerrain kind = terrain.getDelegate();
		return terrain == TerrainType.PLATEAU || terrain == TerrainType.BADLANDS || kind == TerrainType.PLATEAU || kind == TerrainType.BADLANDS;
	}

	// the lines of the other rivers that come near a river's strip
	private List<float[]> near(Network.Builder builder, int index, float reach) {
		float[] own = this.lines.get(index);
		float minX = Float.MAX_VALUE, minZ = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
		for (int i = 0; i < own.length; i += 2) {
			minX = Math.min(minX, own[i]);
			maxX = Math.max(maxX, own[i]);
			minZ = Math.min(minZ, own[i + 1]);
			maxZ = Math.max(maxZ, own[i + 1]);
		}
		List<float[]> near = new ArrayList<>();
		for (float[] line : this.lines) {
			if (line == own) {
				continue;
			}
			for (int i = 0; i + 3 < line.length; i += 2) {
				if (Math.max(line[i], line[i + 2]) > minX - reach && Math.min(line[i], line[i + 2]) < maxX + reach && Math.max(line[i + 1], line[i + 3]) > minZ - reach && Math.min(line[i + 1], line[i + 3]) < maxZ + reach) {
					near.add(line);
					break;
				}
			}
		}
		return near;
	}

	/** A place beside a river, with the bends of that river and of the ones it flows into, in the world (as Network.carve, back) */
	static long toWorld(@Nullable Network.Builder builder, float x, float z) {
		for (; builder != null; builder = builder.parent) {
			River river = builder.carver.river;
			if (river.bend != null) {
				float bend = river.bend.at(Line.distanceOnLine(x, z, river.x1, river.z1, river.x2, river.z2));
				x += river.normX * bend;
				z += river.normZ * bend;
			}
		}
		return PosUtil.packf(x, z);
	}

	private static float[] line(Network.Builder builder) {
		return line(builder.carver.river, builder);
	}

	// points along a river in the world, x and z in turn; inside: the river whose bends its line lies in, itself for one
	// that has its way
	private static float[] line(River river, @Nullable Network.Builder inside) {
		int parts = Math.max(2, Math.min(32, Math.round(river.length / 160.0F)));
		float[] line = new float[(parts + 1) * 2];
		for (int i = 0; i <= parts; i++) {
			float t = i / (float) parts;
			long world = toWorld(inside, river.x1 + river.dx * t, river.z1 + river.dz * t);
			line[i * 2] = PosUtil.unpackLeftf(world);
			line[i * 2 + 1] = PosUtil.unpackRightf(world);
		}
		return line;
	}

	private static boolean crosses(float[] a, float[] b) {
		for (int i = 0; i + 3 < a.length; i += 2) {
			for (int j = 0; j + 3 < b.length; j += 2) {
				if (Line.intersect(a[i], a[i + 1], a[i + 2], a[i + 3], b[j], b[j + 1], b[j + 2], b[j + 3])) {
					return true;
				}
			}
		}
		// its source close beside another river
		return distance2(b, a[0], a[1]) < 200.0F * 200.0F;
	}

	private static float distance(List<float[]> lines, float x, float z) {
		float nearest = Float.MAX_VALUE;
		for (float[] line : lines) {
			nearest = Math.min(nearest, distance2(line, x, z));
		}
		return nearest == Float.MAX_VALUE ? nearest : NoiseUtil.sqrt(nearest);
	}

	private static float distance2(float[] line, float x, float z) {
		float nearest = Float.MAX_VALUE;
		for (int i = 0; i + 3 < line.length; i += 2) {
			float dx = line[i + 2] - line[i], dz = line[i + 3] - line[i + 1], length2 = dx * dx + dz * dz;
			float t = length2 == 0.0F ? 0.0F : NoiseUtil.clamp(((x - line[i]) * dx + (z - line[i + 1]) * dz) / length2, 0.0F, 1.0F);
			nearest = Math.min(nearest, Line.distSq(x, z, line[i] + dx * t, line[i + 1] + dz * t));
		}
		return nearest;
	}
}
