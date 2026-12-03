package raccoonman.reterraforged.server;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.current.RiverCurrent;
import raccoonman.reterraforged.world.current.RiverCurrentServer;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.Rivermap;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River;
import raccoonman.reterraforged.world.worldgen.util.PosUtil;

/**
 * "rtf streamsflow" (with -Drtf.selftest=true, tools/servertest.sh STREAMSFLOW=1, #47): which way the water of this
 * world's rivers flows against the way the river runs. Every river of ReTerraForged runs from its source (River x1, z1)
 * to its mouth (x2, z2: the coast, or where it joins its parent river); along its meanders that is the direction in which
 * the position along the river (t, 0 at the source, 1 at the mouth) grows. Near the spawn, points on the middle of a river
 * bed with water on top; in each real chunk the water's flow (FluidState.getFlow, what pushes entities) and the speed an
 * item dropped on the water has after PUSH_TICKS of its own ticks (the test ticks it: a server with no one on it ticks no
 * entities), and where the first few items are on the way. Both against the river's downstream direction: with
 * another mod that makes rivers flow (Streams Reflowing) they should go the same way. Writes rtf-streamsflow.txt in the
 * server folder and prints "[RTF streamsflow] ...".
 */
public final class RTFStreamsFlowTest {
	private static final int RADIUS = 2048, STEP = 24, SAMPLES = 40, SPACING = 160, PUSH_TICKS = 20, DRIFT_TICKS = 300;
	// the middle of the bed: this close to the river's line (in blocks), and away from its two ends
	private static final float CENTER = 3.0F, T_MIN = 0.03F, T_MAX = 0.97F;

	private RTFStreamsFlowTest() {
	}

	// a ring around a point (bedCos): its radius in blocks and how many points on it
	private static final float RING = 6.0F;
	private static final int RING_STEPS = 64;
	// within 25 degrees of the bed's direction
	private static final float BED_COS = 0.906F;

	// axisCos: the downstream direction against the river's straight source-to-mouth line (below 1 on its meanders);
	// bedCos: against where its bed goes (bedCos)
	private record Sample(int x, int z, float t, float axisCos, float bedCos, float downX, float downZ) {
	}

	public static String start(MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (!((Object) level.getChunkSource().randomState() instanceof RTFRandomState state) || state.generatorContext() == null) {
			return "[RTF streamsflow] FAIL not a ReTerraForged world";
		}
		GeneratorContext context = state.generatorContext();
		BlockPos spawn = level.getRespawnData().pos();
		Thread thread = new Thread(() -> {
			try {
				run(server, level, context, spawn);
			} catch (Throwable t) {
				RTFCommon.LOGGER.error("[RTF streamsflow] FAIL " + t, t);
			}
		}, "RTF streamsflow");
		thread.setDaemon(true);
		thread.start();
		return "[RTF streamsflow] started";
	}

	private static void run(MinecraftServer server, ServerLevel level, GeneratorContext context, BlockPos spawn) throws Exception {
		Heightmap heightmap = context.generator.getHeightmap();
		List<Sample> samples = new ArrayList<>();
		Cell cell = new Cell();
		// a spiral of rings, so the nearest rivers come first
		for (int r = 0; r <= RADIUS && samples.size() < SAMPLES; r += STEP) {
			for (int i = -r; i <= r && samples.size() < SAMPLES; i += STEP) {
				for (int[] p : new int[][] { { i, -r }, { i, r }, { -r, i }, { r, i } }) {
					if (samples.size() >= SAMPLES) break;
					int x = spawn.getX() + p[0], z = spawn.getZ() + p[1];
					Sample sample = sample(heightmap, cell, x, z);
					if (sample != null && samples.stream().allMatch(s -> Math.abs(s.x - x) + Math.abs(s.z - z) >= SPACING)) {
						samples.add(sample);
					}
					if (r == 0) break;
				}
			}
		}
		// what a chunk's current costs (RiverCurrent.chunk, off the server thread): the chunks of the points (on a river),
		// then as many chunks a little away from them (mostly not)
		long[] onRiver = time(heightmap, samples, 0), offRiver = time(heightmap, samples, 5);
		int seaY = level.getChunkSource().getGenerator().getSeaLevel() - 1;
		List<String> lines = new ArrayList<>();
		List<double[]> flows = new ArrayList<>();
		List<ItemEntity> items = new ArrayList<>();
		// the chunks' current first, as a player's chunks get it when they are sent (here none is): the first water to
		// push an item asks for it, but a server with no one on it may stop ticking entities before that
		RiverCurrentServer current = server.submit(() -> RiverCurrentServer.of(level)).join();
		if (current != null) {
			long until = System.currentTimeMillis() + 10_000L;
			while (samples.stream().anyMatch(s -> current.get(s.x >> 4, s.z >> 4) == null) && System.currentTimeMillis() < until) {
				Thread.sleep(20);
			}
		}
		server.submit(() -> {
			for (Sample s : samples) {
				level.setChunkForced(s.x >> 4, s.z >> 4, true);
				level.getChunk(s.x >> 4, s.z >> 4, ChunkStatus.FULL, true);
				BlockPos top = null;
				for (int y = seaY + 8; y >= seaY - 16; y--) {
					BlockPos pos = new BlockPos(s.x, y, s.z);
					if (level.getFluidState(pos).is(FluidTags.WATER)) {
						top = pos;
						break;
					}
				}
				if (top == null) {
					flows.add(null);
					items.add(null);
					continue;
				}
				flows.add(new double[] { top.getX(), top.getY(), top.getZ() });
				ItemEntity item = new ItemEntity(level, s.x + 0.5, top.getY() + 0.9, s.z + 0.5, new ItemStack(Items.OAK_BOAT));
				item.setDeltaMovement(Vec3.ZERO);
				item.setNeverPickUp();
				item.setUnlimitedLifetime();
				// not added to the level: only this test ticks it
				items.add(item);
			}
		}).join();
		// the items tick here, once a server tick (a server with no one on it ticks no entities, from 1.21.2 on not even in
		// forced chunks); where they are on the way (the first few rows of the table): x, y, z, in water, on the ground
		List<String> track = new ArrayList<>();
		// the push on an item: its speed after PUSH_TICKS, still beside the point (later it drifts on, into bends, lakes,
		// onto the banks)
		double[][] pushes = new double[items.size()][];
		for (int at = 1; at <= DRIFT_TICKS; at++) {
			int tick = at;
			server.submit(() -> {
				for (int n = 0; n < items.size(); n++) {
					ItemEntity item = items.get(n);
					if (item == null || !item.isAlive()) continue;
					item.tick();
					if (tick == PUSH_TICKS) pushes[n] = new double[] { item.getDeltaMovement().x, item.getDeltaMovement().z };
				}
				if (tick != 20 && tick != 60 && tick != 140 && tick != DRIFT_TICKS) return;
				StringBuilder line = new StringBuilder("tick " + tick + ":");
				for (int n = 0; n < Math.min(6, items.size()); n++) {
					ItemEntity item = items.get(n);
					if (item != null) line.append(String.format(Locale.ROOT, " [%.2f %.2f %.2f %s %s %.3f]", item.getX() - (samples.get(n).x + 0.5), item.getY(), item.getZ() - (samples.get(n).z + 0.5), item.isInWater() ? "w" : "-", item.onGround() ? "g" : "-", item.getDeltaMovement().horizontalDistance()));
				}
				track.add(line.toString());
			}).join();
		}
		List<double[]> drifts = new ArrayList<>();
		server.submit(() -> {
			for (int n = 0; n < samples.size(); n++) {
				ItemEntity item = items.get(n);
				Sample s = samples.get(n);
				// the push, where the item ended, its speed there and the flow of the water it is in (it may have drifted out
				// of the river's current, into other water)
				Vec3 water = item == null ? Vec3.ZERO : level.getFluidState(item.blockPosition()).getFlow(level, item.blockPosition());
				double[] push = pushes[n] == null ? new double[2] : pushes[n];
				drifts.add(item == null ? null : new double[] { push[0], push[1], water.x, water.z, item.getX() - s.x - 0.5, item.getZ() - s.z - 0.5, item.getDeltaMovement().x, item.getDeltaMovement().z });
				double[] at = flows.get(n);
				if (at != null) {
					// the water's flow now, its chunk's current known by now
					BlockPos top = new BlockPos((int) at[0], (int) at[1], (int) at[2]);
					FluidState fluid = level.getFluidState(top);
					Vec3 flow = fluid.getFlow(level, top);
					boolean river = level.getBiome(top).is(BiomeTags.IS_RIVER);
					flows.set(n, new double[] { flow.x, flow.z, top.getY(), river ? 1 : 0, fluid.isSource() ? 1 : 0 });
				}
				if (item != null) item.discard();
				level.setChunkForced(s.x >> 4, s.z >> 4, false);
			}
		}).join();

		int noWater = 0, flowSame = 0, flowAgainst = 0, flowSide = 0, flowNone = 0, driftSame = 0, driftAgainst = 0, driftSide = 0, driftNone = 0;
		int localSame = 0, localAgainst = 0, localOther = 0;
		lines.add("x z axisCos bedCos t downX downZ waterY riverBiome source flowX flowZ flowCos pushX pushZ pushCos itemDX itemDZ itemWaterX itemWaterZ endWaterCos");
		for (int n = 0; n < samples.size(); n++) {
			Sample s = samples.get(n);
			double[] f = flows.get(n), d = drifts.get(n);
			if (f == null) {
				noWater++;
				lines.add(String.format(Locale.ROOT, "%d %d %.2f %.2f %.3f %.2f %.2f no-water", s.x, s.z, s.axisCos, s.bedCos, s.t, s.downX, s.downZ));
				continue;
			}
			double flowLen = Math.hypot(f[0], f[1]), driftLen = Math.hypot(d[0], d[1]);
			double flowCos = flowLen < 1.0E-4 ? Double.NaN : (f[0] * s.downX + f[1] * s.downZ) / flowLen;
			double driftCos = driftLen < 0.01 ? Double.NaN : (d[0] * s.downX + d[1] * s.downZ) / driftLen;
			if (Double.isNaN(flowCos)) flowNone++; else if (flowCos > 0.5) flowSame++; else if (flowCos < -0.5) flowAgainst++; else flowSide++;
			if (Double.isNaN(driftCos)) driftNone++; else if (driftCos > 0.5) driftSame++; else if (driftCos < -0.5) driftAgainst++; else driftSide++;
			// where the item ended: its speed against the flow of the water it is in
			double waterLen = Math.hypot(d[2], d[3]), endLen = Math.hypot(d[6], d[7]);
			double localCos = endLen < 0.01 || waterLen < 1.0E-4 ? Double.NaN : (d[6] * d[2] + d[7] * d[3]) / endLen / waterLen;
			if (Double.isNaN(localCos)) localOther++; else if (localCos > 0.5) localSame++; else if (localCos < -0.5) localAgainst++; else localOther++;
			lines.add(String.format(Locale.ROOT, "%d %d %.2f %.2f %.3f %.2f %.2f %d %d %d %.3f %.3f %.2f %.2f %.2f %.2f %.1f %.1f %.3f %.3f %.2f", s.x, s.z, s.axisCos, s.bedCos, s.t, s.downX, s.downZ,
					(int) f[2], (int) f[3], (int) f[4], f[0], f[1], flowCos, d[0], d[1], driftCos, d[4], d[5], d[2], d[3], localCos));
		}
		long axis = samples.stream().filter(s -> s.axisCos > 0.0F).count();
		long bed = samples.stream().filter(s -> s.bedCos >= BED_COS).count(), bedUnclear = samples.stream().filter(s -> Float.isNaN(s.bedCos)).count();
		float bedMin = (float) samples.stream().filter(s -> !Float.isNaN(s.bedCos)).mapToDouble(Sample::bedCos).min().orElse(Double.NaN);
		float axisMin = (float) samples.stream().mapToDouble(Sample::axisCos).min().orElse(Double.NaN);
		String result = String.format(Locale.ROOT, "%d points (%d without water; downstream along the bed within 25 degrees %d, unclear %d, least cos %.2f; towards the mouth %d, least cos to the river's straight line %.2f); flow: downstream %d, upstream %d, sideways %d, none %d; push on an item after 20 ticks: downstream %d, upstream %d, sideways %d, none %d (after 300, the water it drifted to: with its flow %d, against it %d, other %d); a chunk's current on a river %.2f ms (max %.2f), off %.2f ms (max %.2f)",
				samples.size(), noWater, bed, bedUnclear, bedMin, axis, axisMin, flowSame, flowAgainst, flowSide, flowNone, driftSame, driftAgainst, driftSide, driftNone,
				localSame, localAgainst, localOther, onRiver[0] / 1.0E6 / Math.max(1, samples.size()), onRiver[1] / 1.0E6, offRiver[0] / 1.0E6 / Math.max(1, samples.size()), offRiver[1] / 1.0E6);
		lines.add(0, result);
		lines.addAll(1, track);
		try {
			Files.write(server.getServerDirectory().resolve("rtf-streamsflow.txt"), lines);
		} catch (IOException e) {
			RTFCommon.LOGGER.error("[RTF streamsflow] could not write the table", e);
		}
		RTFCommon.LOGGER.info("[RTF streamsflow] " + result);
	}

	// the total and longest time (ns) of RiverCurrent.chunk over the points' chunks, offset by this many chunks
	private static long[] time(Heightmap heightmap, List<Sample> samples, int offset) {
		long total = 0, max = 0;
		for (Sample s : samples) {
			long start = System.nanoTime();
			RiverCurrent.chunk(heightmap.continent(), (s.x >> 4) + offset, (s.z >> 4) + offset);
			long time = System.nanoTime() - start;
			total += time;
			max = Math.max(max, time);
		}
		return new long[] { total, max };
	}

	// a point on the middle of a river bed: the river and its downstream direction (RiverCurrent), else null
	private static Sample sample(Heightmap heightmap, Cell cell, int x, int z) {
		heightmap.continent().apply(cell.reset(), x, z);
		Rivermap rivermap = heightmap.continent().getRivermap(cell);
		RiverCurrent.Hit hit = new RiverCurrent.Hit();
		float[] down = new float[2];
		if (!RiverCurrent.downstream(rivermap, cell, x, z, down, hit) || hit.d2 > CENTER * CENTER || hit.t < T_MIN || hit.t > T_MAX) {
			return null;
		}
		River river = hit.river().riverCarver().river;
		return new Sample(x, z, hit.t, river.ndx * down[0] + river.ndz * down[1], bedCos(rivermap, hit.chain(), x, z, down), down[0], down[1]);
	}

	// the downstream direction against the way the bed's middle goes: on a ring of RING blocks around the point, where
	// the distance across the river (RiverCurrent.channel) changes sign, from the crossing nearer the source (smaller t)
	// to the other. Found without RiverCurrent's gradients; NaN: the ring does not cross the bed's middle exactly twice
	private static float bedCos(Rivermap rivermap, Network[] chain, int x, int z, float[] down) {
		float[] t = new float[RING_STEPS], d = new float[RING_STEPS];
		for (int k = 0; k < RING_STEPS; k++) {
			double angle = Math.PI * 2.0D * k / RING_STEPS;
			long channel = RiverCurrent.channel(rivermap, chain, x + RING * (float) Math.cos(angle), z + RING * (float) Math.sin(angle));
			t[k] = PosUtil.unpackLeftf(channel);
			d[k] = PosUtil.unpackRightf(channel);
		}
		int crossings = 0;
		double[] crossT = new double[2], crossAngle = new double[2];
		for (int k = 0; k < RING_STEPS; k++) {
			int next = (k + 1) % RING_STEPS;
			if ((d[k] < 0.0F) != (d[next] < 0.0F)) {
				if (crossings == 2) {
					return Float.NaN;
				}
				double f = d[k] / (double) (d[k] - d[next]);
				crossT[crossings] = t[k] + f * (t[next] - t[k]);
				crossAngle[crossings++] = Math.PI * 2.0D * (k + f) / RING_STEPS;
			}
		}
		if (crossings != 2) {
			return Float.NaN;
		}
		// the chord from the upstream crossing to the downstream one: the bed's direction wherever the point is across it
		int up = crossT[0] < crossT[1] ? 0 : 1, downstream = 1 - up;
		double cx = Math.cos(crossAngle[downstream]) - Math.cos(crossAngle[up]), cz = Math.sin(crossAngle[downstream]) - Math.sin(crossAngle[up]);
		double length = Math.hypot(cx, cz);
		return length < 1.0E-6 ? Float.NaN : (float) ((cx * down[0] + cz * down[1]) / length);
	}
}
