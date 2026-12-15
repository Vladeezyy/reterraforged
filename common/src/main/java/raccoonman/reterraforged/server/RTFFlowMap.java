package raccoonman.reterraforged.server;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.current.RiverCurrent;
import raccoonman.reterraforged.world.current.RiverCurrentClient;
import raccoonman.reterraforged.world.current.RiverCurrentServer;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.continent.Continent;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.Rivermap;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network;

/**
 * "rtf flowmap &lt;radius&gt;" (with -Drtf.selftest=true, tools/servertest.sh FLOWMAP=&lt;radius&gt;, #47): the river current
 * (RiverCurrent) of this world around the spawn, one pixel per cell of the current (4 x 4 blocks). A river cell is
 * coloured by its direction (the hue: east red, south green-yellow, west cyan, north blue-violet); a cell whose
 * downstream neighbour flows the other way (a head-on meeting of the water) is white. Writes rtf-flowmap.png and
 * rtf-flowmap.txt (the count, the meetings: on one river, at a river joining its parent, between unrelated rivers, and
 * the first ones with their rivers) in the server folder, prints "[RTF flowmap] ...". Nothing of the world is loaded.
 */
public final class RTFFlowMap {
	private static final int SIZE = RiverCurrent.CELL_SIZE;

	private RTFFlowMap() {
	}

	public static String start(MinecraftServer server, int radius) {
		ServerLevel level = server.overworld();
		if (!((Object) level.getChunkSource().randomState() instanceof RTFRandomState state) || state.generatorContext() == null) {
			return "[RTF flowmap] FAIL not a ReTerraForged world";
		}
		GeneratorContext context = state.generatorContext();
		BlockPos spawn = level.getSharedSpawnPos();
		Thread thread = new Thread(() -> {
			try {
				RTFCommon.LOGGER.info("[RTF flowmap] " + run(server.getServerDirectory(), context.generator.getHeightmap().continent(), spawn.getX(), spawn.getZ(), radius));
			} catch (Throwable t) {
				RTFCommon.LOGGER.error("[RTF flowmap] FAIL " + t, t);
			}
		}, "RTF flowmap");
		thread.setDaemon(true);
		thread.start();
		return "[RTF flowmap] started";
	}

	/**
	 * "rtf flowcheck": in the loaded chunks around the players (else the spawn), at each cell of the river current, the
	 * water's flow as the game and other mods make it (raw) and with the current, against the current's direction.
	 * Prints "[RTF flowcheck] ..." with the blocks that are not plain water source blocks.
	 */
	public static String check(MinecraftServer server) {
		ServerLevel level = server.overworld();
		RiverCurrentServer current = RiverCurrentServer.of(level);
		if (current == null) {
			return "[RTF flowcheck] FAIL no river current (not a ReTerraForged world, or riverCurrent=off)";
		}
		List<BlockPos> centers = new ArrayList<>();
		level.players().forEach(p -> centers.add(p.blockPosition()));
		if (centers.isEmpty()) centers.add(level.getSharedSpawnPos());
		String result = count(level, centers, level.players().size(), current.seaLevel, current::get);
		RTFCommon.LOGGER.info("[RTF flowcheck] " + result);
		return "[RTF flowcheck] " + result;
	}

	/**
	 * The same in the client's level around its player (RTFClientTest with -Drtf.clientflow): the current the server sent
	 * (RiverCurrentClient) and the flow the client draws and pushes the player with. Prints "[RTF flowcheck client] ...".
	 */
	public static String checkClient(Level level, BlockPos center) {
		if (RiverCurrentClient.isEmpty()) {
			RTFCommon.LOGGER.info("[RTF flowcheck client] FAIL the client has no river current from the server");
			return "FAIL";
		}
		String result = count(level, List.of(center), 1, RiverCurrentClient.seaLevel, (cx, cz) -> RiverCurrentClient.get(level, cx, cz));
		RTFCommon.LOGGER.info("[RTF flowcheck client] " + result);
		return result;
	}

	private interface Current {
		byte[] get(int chunkX, int chunkZ);
	}

	private static String count(Level level, List<BlockPos> centers, int players, int seaLevel, Current current) {
		java.util.Set<Long> seen = new java.util.HashSet<>();
		int unknown = 0, cells = 0, noWater = 0, source = 0, notSource = 0;
		int rawZero = 0, rawSame = 0, rawAgainst = 0, rawSide = 0, zero = 0, same = 0, against = 0, side = 0;
		Map<String, Integer> blocks = new HashMap<>();
		for (BlockPos center : centers) {
			for (int cz = (center.getZ() >> 4) - 12; cz <= (center.getZ() >> 4) + 12; cz++) {
				for (int cx = (center.getX() >> 4) - 12; cx <= (center.getX() >> 4) + 12; cx++) {
					if (!seen.add(RiverCurrent.key(cx, cz)) || !level.hasChunk(cx, cz)) continue;
					byte[] data = current.get(cx, cz);
					if (data == null) { unknown++; continue; }
					if (data.length == 0) continue;
					for (int i = 0; i < RiverCurrent.CELLS; i++) for (int j = 0; j < RiverCurrent.CELLS; j++) {
						int x = (cx << 4) + i * SIZE + SIZE / 2, z = (cz << 4) + j * SIZE + SIZE / 2;
						int index = RiverCurrent.index(x, z);
						float dx = data[index] / 127.0F, dz = data[index + 1] / 127.0F;
						if (dx == 0 && dz == 0) continue;
						cells++;
						BlockPos top = null;
						for (int y = seaLevel - 1; y >= seaLevel - 16; y--) {
							BlockPos pos = new BlockPos(x, y, z);
							if (level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) { top = pos; break; }
						}
						if (top == null) { noWater++; continue; }
						net.minecraft.world.level.material.FluidState fluid = level.getFluidState(top);
						if (fluid.isSource()) source++; else notSource++;
						String block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(top).getBlock()) + (fluid.isSource() ? "" : " amount " + fluid.getAmount());
						if (!block.equals("minecraft:water")) blocks.merge(block, 1, Integer::sum);
						boolean bypass = RiverCurrent.bypass;
						RiverCurrent.bypass = true;
						net.minecraft.world.phys.Vec3 raw;
						try {
							raw = fluid.getFlow(level, top);
						} finally {
							RiverCurrent.bypass = bypass;
						}
						net.minecraft.world.phys.Vec3 flow = fluid.getFlow(level, top);
						int r = compare(raw, dx, dz), f = compare(flow, dx, dz);
						if (r == 0) rawZero++; else if (r == 1) rawSame++; else if (r == 2) rawAgainst++; else rawSide++;
						if (f == 0) zero++; else if (f == 1) same++; else if (f == 2) against++; else side++;
					}
				}
			}
		}
		StringBuilder other = new StringBuilder();
		blocks.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(8).forEach(e -> other.append(' ').append(e.getKey()).append(" x").append(e.getValue()));
		return String.format(Locale.ROOT, "%d players, %d chunks (%d not known yet): %d river cells, %d without water; water source %d, not source %d; raw flow: none %d, downstream %d, upstream %d, sideways %d; with the current: none %d, downstream %d, upstream %d, sideways %d; not plain water:%s",
				players, seen.size(), unknown, cells, noWater, source, notSource, rawZero, rawSame, rawAgainst, rawSide, zero, same, against, side, other.length() == 0 ? " none" : other.toString());
	}

	// 0 no horizontal flow, 1 along (dx, dz), 2 against it, 3 sideways
	private static int compare(net.minecraft.world.phys.Vec3 flow, float dx, float dz) {
		double length = Math.hypot(flow.x, flow.z);
		if (length < 1.0E-4) return 0;
		double cos = (flow.x * dx + flow.z * dz) / length / Math.hypot(dx, dz);
		return cos > 0.5 ? 1 : cos < -0.5 ? 2 : 3;
	}

	private static String run(Path folder, Continent continent, int centerX, int centerZ, int radius) throws IOException {
		int cells = radius * 2 / SIZE;
		int x0 = centerX - radius, z0 = centerZ - radius;
		float[] dirX = new float[cells * cells], dirZ = new float[cells * cells];
		Network[] river = new Network[cells * cells];
		Network[] parent = new Network[cells * cells];
		float[] tOf = new float[cells * cells];
		Cell cell = new Cell();
		RiverCurrent.Hit hit = new RiverCurrent.Hit();
		float[] down = new float[2];
		Rivermap rivermap = null;
		long start = System.nanoTime();
		for (int j = 0; j < cells; j++) {
			for (int i = 0; i < cells; i++) {
				int x = x0 + i * SIZE + SIZE / 2, z = z0 + j * SIZE + SIZE / 2;
				continent.apply(cell.reset(), x, z);
				if (rivermap == null || rivermap.getX() != cell.continentX || rivermap.getZ() != cell.continentZ) {
					rivermap = continent.getRivermap(cell);
				}
				if (RiverCurrent.downstream(rivermap, cell, x, z, down, hit)) {
					int n = j * cells + i;
					dirX[n] = down[0];
					dirZ[n] = down[1];
					Network[] chain = hit.chain();
					river[n] = chain[chain.length - 1];
					parent[n] = chain.length > 1 ? chain[chain.length - 2] : null;
					tOf[n] = hit.t;
				}
			}
		}
		long time = System.nanoTime() - start;
		BufferedImage image = new BufferedImage(cells, cells, BufferedImage.TYPE_INT_RGB);
		int onRiver = 0, meetSame = 0, meetJoin = 0, meetOther = 0;
		Map<Network, Integer> ids = new HashMap<>();
		List<String> examples = new ArrayList<>();
		for (int j = 0; j < cells; j++) {
			for (int i = 0; i < cells; i++) {
				int n = j * cells + i;
				if (river[n] == null) {
					continue;
				}
				onRiver++;
				float angle = (float) Math.atan2(dirZ[n], dirX[n]);
				int rgb = java.awt.Color.HSBtoRGB((float) (angle / (Math.PI * 2.0D)) + 1.0F, 0.85F, 0.95F) & 0xFFFFFF;
				// the next cell downstream: its water meets this cell's head-on
				int ni = i + Math.round(dirX[n] * 1.0F), nj = j + Math.round(dirZ[n] * 1.0F);
				if (ni >= 0 && nj >= 0 && ni < cells && nj < cells && (ni != i || nj != j)) {
					int m = nj * cells + ni;
					if (river[m] != null && dirX[n] * dirX[m] + dirZ[n] * dirZ[m] < -0.5F) {
						rgb = 0xFFFFFF;
						String kind;
						if (river[m] == river[n]) {
							meetSame++;
							kind = "same river";
						} else if (parent[n] == river[m] || parent[m] == river[n]) {
							meetJoin++;
							kind = "joins its parent";
						} else {
							meetOther++;
							kind = "other rivers";
						}
						if (examples.size() < 60) {
							examples.add(String.format(Locale.ROOT, "%d %d %s: river %d t %.3f dir %.2f %.2f / river %d t %.3f dir %.2f %.2f", x0 + i * SIZE, z0 + j * SIZE, kind,
									ids.computeIfAbsent(river[n], k -> ids.size()), tOf[n], dirX[n], dirZ[n], ids.computeIfAbsent(river[m], k -> ids.size()), tOf[m], dirX[m], dirZ[m]));
						}
					}
				}
				image.setRGB(i, j, rgb);
			}
		}
		ImageIO.write(image, "png", folder.resolve("rtf-flowmap.png").toFile());
		String result = String.format(Locale.ROOT, "%d x %d blocks around %d %d: %d river cells, head-on meetings %d (on one river %d, a river joining its parent %d, other rivers %d); %.2f ms per chunk",
				radius * 2, radius * 2, centerX, centerZ, onRiver, meetSame + meetJoin + meetOther, meetSame, meetJoin, meetOther, time / 1.0E6 / Math.max(1, (cells / 4) * (cells / 4)));
		List<String> lines = new ArrayList<>();
		lines.add(result);
		lines.add("x z kind: river t direction / the downstream cell's river t direction");
		lines.addAll(examples);
		Files.write(folder.resolve("rtf-flowmap.txt"), lines);
		return result;
	}
}
