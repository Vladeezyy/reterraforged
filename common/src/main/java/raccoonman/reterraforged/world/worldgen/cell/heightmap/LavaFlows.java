package raccoonman.reterraforged.world.worldgen.cell.heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.filter.Filterable;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

/**
 * Lava flows from a volcano's rim down to its foot: tongues of cooled rock a few blocks high, the younger ones with a channel of
 * live lava between two banks in their upper part. A flow follows the steepest way down, found once with the volcano
 * (Volcanoes); its bed and banks are in the ground (a tile's filter, after the erosion), so nothing of the lava can run out.
 */
public final class LavaFlows {
	static final Flow[] NONE = new Flow[0];
	// blocks between the points of a flow
	private static final float STEP = 4.0F;
	// how far a flow's edge goes over into the slope beside it
	private static final float FADE = 4.0F;
	// the rock on each side of the channel: nothing that burns is nearer to the lava
	private static final float BANK = 5.0F;
	private static final float MAX_ZOOM = 6.0F;

	/**
	 * points: x, z, the height of its middle in blocks, half its width; live: the points from the first on with lava in them;
	 * channel: half the channel's width; age: 0 (black) to 1 (weathered)
	 */
	public record Flow(float[] points, int live, float channel, float age, float minX, float minZ, float maxX, float maxZ, int seed) {
		int count() {
			return this.points.length / 4;
		}
	}

	/** The places of an area: how far each is from the nearest flow's middle and from live lava, the flow's height and width there */
	public static final class Area {
		public final float[] distance, channel, height, width, along;
		public final Flow[] flow;

		Area(int size) {
			this.distance = new float[size];
			this.channel = new float[size];
			this.height = new float[size];
			this.width = new float[size];
			this.along = new float[size];
			this.flow = new Flow[size];
			java.util.Arrays.fill(this.distance, Float.MAX_VALUE);
			java.util.Arrays.fill(this.channel, Float.MAX_VALUE);
		}

		/** The blocks from the channel's edge, negative in the lava */
		public float fromLava(int i) {
			return this.flow[i] == null ? Float.MAX_VALUE : this.channel[i] - this.flow[i].channel;
		}
	}

	private LavaFlows() {
	}

	static Flow[] trace(Heightmap heightmap, Levels levels, float[][] heights, float raysStep, float x, float z, float reach, Random random) {
		int rays = heights.length, wanted = 2 + random.nextInt(3);
		float turn = random.nextFloat() * NoiseUtil.PI2;
		List<Flow> flows = new ArrayList<>();
		int[] crests = new int[rays];
		float top = 0.0F;
		for (int ray = 0; ray < rays; ray++) {
			crests[ray] = Volcanoes.crest(heights[ray], levels.waterLevel);
			top = Math.max(top, heights[ray][crests[ray]]);
		}
		for (int i = 0; i < wanted; i++) {
			float angle = turn + (i + random.nextFloat() * 0.6F) * NoiseUtil.PI2 / wanted;
			int first = Math.round(angle / NoiseUtil.PI2 * rays);
			for (int attempt = 0; attempt < 3; attempt++) {
				int ray = Math.floorMod(first + attempt * 2, rays), crest = crests[ray];
				// from the rim, not from a low side of the volcano
				if (heights[ray][crest] < top - 12.0F) {
					continue;
				}
				Flow flow = trace(heightmap, levels, x, z, ray * NoiseUtil.PI2 / rays, (crest + 0.5F) * raysStep, reach, random);
				if (flow != null) {
					flows.add(flow);
					break;
				}
			}
		}
		return flows.toArray(NONE);
	}

	private static Flow trace(Heightmap heightmap, Levels levels, float middleX, float middleZ, float angle, float start, float reach, Random random) {
		float dirX = NoiseUtil.cos(angle), dirZ = NoiseUtil.sin(angle);
		float x = middleX + dirX * start, z = middleZ + dirZ * start;
		float length = 150.0F + random.nextFloat() * 260.0F, age = random.nextFloat();
		float half = 6.5F + random.nextFloat() * 2.5F, channel = 1.1F + random.nextFloat() * 0.9F;
		float liveLength = age < 0.6F ? length * (0.3F + random.nextFloat() * 0.35F) : 0.0F;
		if (liveLength > 0.0F) {
			// the leaves of the trees beside it stay away from the lava too
			half = channel + BANK + 3.5F;
		}
		int seed = random.nextInt(), flat = 0;
		List<float[]> points = new ArrayList<>();
		Cell cell = new Cell();
		float y = Float.MAX_VALUE;
		for (float along = 0.0F; along < length; along += STEP) {
			float here = ground(heightmap, levels, cell, x, z);
			// into water, a valley or off the volcano: it ends
			if (!cell.terrain.isVolcano() || cell.riverMask < 0.7F || here < levels.waterLevel + 2 || Math.abs(x - middleX) > reach || Math.abs(z - middleZ) > reach) {
				break;
			}
			// the rock is only put on the volcano: no grass beside the lava
			if (!isVolcano(heightmap, cell, x - dirZ * half, z + dirX * half) || !isVolcano(heightmap, cell, x + dirZ * half, z - dirX * half)) {
				break;
			}
			flat = y - here < 0.35F ? flat + 1 : 0;
			// level ground: it piles up and stops
			if (flat > 7) {
				break;
			}
			y = Math.min(y - 0.02F, here);
			points.add(new float[] {x, z, y});
			float downX = ground(heightmap, levels, cell, x - 5.0F, z) - ground(heightmap, levels, cell, x + 5.0F, z);
			float downZ = ground(heightmap, levels, cell, x, z - 5.0F) - ground(heightmap, levels, cell, x, z + 5.0F);
			float slope = NoiseUtil.sqrt(downX * downX + downZ * downZ);
			if (slope > 0.01F) {
				// it keeps some of its direction
				float pull = Math.min(0.5F, slope * 0.08F);
				dirX += (downX / slope - dirX) * pull;
				dirZ += (downZ / slope - dirZ) * pull;
			}
			float bend = (random.nextFloat() - 0.5F) * 0.5F, turnedX = dirX - dirZ * bend, turnedZ = dirZ + dirX * bend;
			float size = Math.max(0.01F, NoiseUtil.sqrt(turnedX * turnedX + turnedZ * turnedZ));
			dirX = turnedX / size;
			dirZ = turnedZ / size;
			x += dirX * STEP;
			z += dirZ * STEP;
		}
		int count = points.size();
		if (count < 14) {
			return null;
		}
		float[] line = new float[count * 4];
		float minX = Float.MAX_VALUE, minZ = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
		for (int i = 0; i < count; i++) {
			float[] point = points.get(i);
			float t = i / (float) (count - 1);
			// wider down the slope, a round lobe at its end
			float width = half * (0.85F + 0.75F * t) * NoiseUtil.sqrt(Math.min(1.0F, (1.0F - t) * 9.0F + 0.15F));
			// the mean of the points beside: an even slope
			float height = 0.0F;
			int from = Math.max(0, i - 2), to = Math.min(count - 1, i + 2);
			for (int j = from; j <= to; j++) {
				height += points.get(j)[2];
			}
			line[i * 4] = point[0];
			line[i * 4 + 1] = point[1];
			line[i * 4 + 2] = height / (to - from + 1) + 1.5F;
			line[i * 4 + 3] = width;
			minX = Math.min(minX, point[0]);
			minZ = Math.min(minZ, point[1]);
			maxX = Math.max(maxX, point[0]);
			maxZ = Math.max(maxZ, point[1]);
		}
		float far = half * 1.6F + FADE + 2.0F;
		int live = Math.min(Math.round(liveLength / STEP), count - 8);
		return new Flow(line, Math.max(0, live), channel, age, minX - far, minZ - far, maxX + far, maxZ + far, seed);
	}

	private static boolean isVolcano(Heightmap heightmap, Cell cell, float x, float z) {
		heightmap.applyPlainGround(cell.reset(), x, z);
		return cell.terrain.isVolcano();
	}

	private static float ground(Heightmap heightmap, Levels levels, Cell cell, float x, float z) {
		heightmap.applyPlainGround(cell.reset(), x, z);
		return cell.height / levels.unit;
	}

	/** Null: no flow there. size: places a side, from x0, z0 on, step blocks apart */
	public static Area area(Flow[] flows, float x0, float z0, int size, float step) {
		Area area = null;
		for (Flow flow : flows) {
			if (flow.maxX < x0 || flow.maxZ < z0 || flow.minX > x0 + size * step || flow.minZ > z0 + size * step) {
				continue;
			}
			for (int i = 0; i + 1 < flow.count(); i++) {
				float ax = flow.points[i * 4], az = flow.points[i * 4 + 1], bx = flow.points[i * 4 + 4], bz = flow.points[i * 4 + 5];
				float far = Math.max(flow.points[i * 4 + 3], flow.points[i * 4 + 7]) + FADE + 1.0F;
				int minX = Math.max(0, (int) Math.ceil((Math.min(ax, bx) - far - x0) / step)), maxX = Math.min(size - 1, NoiseUtil.floor((Math.max(ax, bx) + far - x0) / step));
				int minZ = Math.max(0, (int) Math.ceil((Math.min(az, bz) - far - z0) / step)), maxZ = Math.min(size - 1, NoiseUtil.floor((Math.max(az, bz) + far - z0) / step));
				if (minX > maxX || minZ > maxZ) {
					continue;
				}
				if (area == null) {
					area = new Area(size * size);
				}
				float lengthX = bx - ax, lengthZ = bz - az, length = Math.max(0.01F, lengthX * lengthX + lengthZ * lengthZ);
				for (int pz = minZ; pz <= maxZ; pz++) {
					for (int px = minX; px <= maxX; px++) {
						float dx = x0 + px * step - ax, dz = z0 + pz * step - az;
						float t = NoiseUtil.clamp((dx * lengthX + dz * lengthZ) / length, 0.0F, 1.0F);
						dx -= lengthX * t;
						dz -= lengthZ * t;
						float distance = NoiseUtil.sqrt(dx * dx + dz * dz);
						int at = pz * size + px;
						// where two meet, the one that reached the place first
						if (area.flow[at] != null && area.flow[at] != flow && area.distance[at] < area.width[at] + BANK) {
							continue;
						}
						if (i + 1 < flow.live) {
							area.channel[at] = Math.min(area.channel[at], distance);
						}
						if (distance < area.distance[at]) {
							area.distance[at] = distance;
							area.height[at] = NoiseUtil.lerp(flow.points[i * 4 + 2], flow.points[i * 4 + 6], t);
							area.width[at] = NoiseUtil.lerp(flow.points[i * 4 + 3], flow.points[i * 4 + 7], t);
							area.along[at] = (i + t) * STEP;
							area.flow[at] = flow;
						}
					}
				}
			}
		}
		return area;
	}

	static void apply(Flow[] flows, Levels levels, Filterable map, int total, float x0, float z0, float zoom) {
		if (flows.length == 0 || zoom > MAX_ZOOM) {
			return;
		}
		Area area = area(flows, x0, z0, total, zoom);
		if (area == null) {
			return;
		}
		for (int i = 0; i < area.flow.length; i++) {
			if (area.flow[i] == null) {
				continue;
			}
			float edge = area.distance[i] - area.width[i];
			if (edge >= FADE) {
				continue;
			}
			Cell cell = map.getCellRaw(i % total, i / total);
			if (!cell.terrain.isVolcano()) {
				continue;
			}
			float y = area.height[i], lava = area.fromLava(i);
			if (lava >= 0.0F) {
				// the banks, one to two blocks above the lava, then the uneven back of the flow
				float bank = 1.0F - Volcanoes.fade((lava - 1.6F) / 3.0F);
				y += bank * 1.9F + (1.0F - bank) * (rough(area.flow[i].seed, x0 + i % total * zoom, z0 + i / total * zoom) * 1.5F);
				// its steep edge
				y -= Volcanoes.fade((edge + 2.5F) / 2.5F) * 1.2F * (1.0F - bank);
			}
			float height = y * levels.unit;
			cell.height = edge <= 0.0F ? height : NoiseUtil.lerp(height, cell.height, Volcanoes.fade(edge / FADE));
		}
	}

	// 0 to 1, lumps of three blocks
	private static float rough(int seed, float x, float z) {
		float px = x / 3.0F, pz = z / 3.0F;
		int ix = NoiseUtil.floor(px), iz = NoiseUtil.floor(pz);
		float u = Volcanoes.fade(px - ix), v = Volcanoes.fade(pz - iz);
		return NoiseUtil.lerp(NoiseUtil.lerp(value(seed, ix, iz), value(seed, ix + 1, iz), u), NoiseUtil.lerp(value(seed, ix, iz + 1), value(seed, ix + 1, iz + 1), u), v);
	}

	private static float value(int seed, int x, int z) {
		return (hash(seed, x, z) >>> 8) / (float) (1 << 24);
	}

	public static int hash(int seed, int x, int z) {
		int h = seed ^ x * 0x27d4eb2d ^ z * 0x165667b1;
		h ^= h >>> 15;
		h *= 0x85ebca6b;
		h ^= h >>> 13;
		h *= 0xc2b2ae35;
		return h ^ h >>> 16;
	}
}
