package raccoonman.reterraforged.server;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Fjords;
import raccoonman.reterraforged.world.worldgen.feature.OceanFormations;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;

/**
 * "rtf oceanforms [radius]" (with -Drtf.selftest=true, #51): the sea stacks and ice floes within radius blocks of 0, 0,
 * and the chunks around some of them built: every block of a stack must be there (a chunk that left its part out is a
 * cut along the chunk's border), every floe's top too. Also the time the formations take for a chunk of sea. Maps go to
 * rtf-oceanforms-stacks.png and rtf-oceanforms-ice.png.
 */
public final class RTFOceanFormationsTest {
	private static final int CHUNKS = 12;
	private static final String[] KINDS = { "fang", "crown", "arch", "table" };

	private RTFOceanFormationsTest() {
	}

	public static String run(MinecraftServer server, int radius) {
		String r;
		try {
			r = test(server, radius);
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF oceanforms] exception", t);
			r = "[RTF oceanforms] FAIL exception: " + t;
		}
		RTFCommon.LOGGER.info(r);
		return r;
	}

	private static String test(MinecraftServer server, int radius) throws Exception {
		ServerLevel level = server.overworld();
		GeneratorContext ctx = ((RTFRandomState) (Object) level.getChunkSource().randomState()).generatorContext();
		MiscellaneousSettings settings = ctx.preset.miscellaneous();
		List<String> failures = new ArrayList<>();
		StringBuilder out = new StringBuilder();
		int waterY = level.getSeaLevel() - 1;
		if (settings.seaStacks > 0.0F) {
			List<SeaStack> stacks = new ArrayList<>();
			OceanFormations.stacks(ctx, settings.seaStacks, settings.seaStackHeight, -radius, -radius, radius, radius, stacks);
			int tallest = stacks.stream().mapToInt(s -> s.height).max().orElse(0);
			out.append(String.format(Locale.ROOT, " stacks=%d (%.2f per km2, %d with a flat top, tallest %d)", stacks.size(), stacks.size() * 1.0e6 / (4.0 * radius * radius), stacks.stream().filter(s -> s.kind == SeaStack.TABLE).count(), tallest));
			for (int kind = 0; kind < KINDS.length; kind++) {
				int wanted = kind;
				out.append(String.format(Locale.ROOT, " %ss=%d", KINDS[kind], stacks.stream().filter(s -> s.kind == wanted).count()));
			}
			// the walls of a fjord are cliffs, but it is no open sea (#75)
			Fjords fjords = ctx.lookup.getHeightmap().fjords();
			long inFjords = fjords == null ? 0 : stacks.stream().filter(s -> fjords.near(s.x, s.z, 0.0F)).count();
			if (inFjords > 0) {
				failures.add(inFjords + " stacks in fjords");
			}
			if (stacks.isEmpty()) {
				failures.add("no stacks");
			} else {
				// around the place with the most stacks
				SeaStack middle = stacks.get(0);
				int most = 0;
				for (SeaStack s : stacks) {
					int n = (int) stacks.stream().filter(o -> Math.abs(o.x - s.x) < 90 && Math.abs(o.z - s.z) < 90).count();
					if (n > most) {
						most = n;
						middle = s;
					}
				}
				int cx0 = ((int) middle.x >> 4) - CHUNKS / 2, cz0 = ((int) middle.z >> 4) - CHUNKS / 2;
				map(server, level, cx0, cz0, "stacks");
				// the tallest of each kind, for screenshots
				for (int kind = 0; kind < KINDS.length; kind++) {
					int wanted = kind;
					stacks.stream().filter(s -> s.kind == wanted).max(java.util.Comparator.comparingInt(s -> s.height)).ifPresent(s ->
						out.append(String.format(Locale.ROOT, " %s=%d,%d", KINDS[s.kind], (int) s.x, (int) s.z)));
				}
				long shape = System.nanoTime();
				int shaped = Math.min(100, stacks.size()), solid = 0;
				for (SeaStack s : stacks.subList(0, shaped)) {
					for (int x = (int) s.x - SeaStack.REACH; x <= s.x + SeaStack.REACH; x++) for (int z = (int) s.z - SeaStack.REACH; z <= s.z + SeaStack.REACH; z++) {
						for (int y = -20; y <= s.height; y++) if (s.at(x, y, z) != SeaStack.AIR) solid++;
					}
				}
				out.append(String.format(Locale.ROOT, " shape=%.2f ms a stack of %d blocks", (System.nanoTime() - shape) / 1.0e6 / shaped, solid / shaped));
				int checked = 0, blocks = 0, missing = 0;
				BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
				for (SeaStack s : stacks) {
					int sx = (int) s.x, sz = (int) s.z;
					if (sx >> 4 <= cx0 + 1 || sx >> 4 >= cx0 + CHUNKS - 2 || sz >> 4 <= cz0 + 1 || sz >> 4 >= cz0 + CHUNKS - 2) {
						continue;
					}
					checked++;
					out.append(String.format(Locale.ROOT, " [%d,%d h%d r%.0f%s]", sx, sz, s.height, s.radius, " " + KINDS[s.kind]));
					for (int x = sx - SeaStack.REACH; x <= sx + SeaStack.REACH; x++) for (int z = sz - SeaStack.REACH; z <= sz + SeaStack.REACH; z++) for (int y = 1; y <= s.height; y++) {
						if (s.at(x, y, z) != SeaStack.AIR) {
							blocks++;
							BlockState state = level.getBlockState(pos.set(x, waterY + y, z));
							if (state.isAir() || !state.getFluidState().isEmpty()) {
								missing++;
								if (missing <= 4) out.append(String.format(Locale.ROOT, " {%d,%d,%d %s}", x, waterY + y, z, state));
							}
						}
					}
				}
				out.append(String.format(Locale.ROOT, " checked=%d blocks=%d missing=%d", checked, blocks, missing));
				// a few are ground of the shore that a cave or a decorator took; a cut along a chunk is hundreds
				if (missing > blocks / 200 || blocks == 0) failures.add("stack blocks missing: " + missing + " of " + blocks);
			}
		}
		if (settings.iceSheets > 0.0F) {
			// the frozen sea nearest to the middle whose chunks hold the most ice, and the ice's share of the frozen sea
			Cell cell = new Cell();
			long frozen = 0, frozenIce = 0, cold = 0, coldIce = 0, warm = 0, warmIce = 0;
			int bestX = 0, bestZ = 0, best = 0;
			for (int x = -radius; x < radius; x += 192) for (int z = -radius; z < radius; z += 192) {
				ctx.lookup.applyCell(cell.reset(), x, z, true);
				if (!cell.terrain.isDeepOcean() && !cell.terrain.isShallowOcean()) {
					continue;
				}
				float temperature = cell.temperature;
				OceanFormations.Sheet sheet = new OceanFormations.Sheet(ctx, settings.iceSheets, settings.iceSheetSize, x, z, x + 63, z + 63);
				int ice = 0;
				for (int i = 0; i < 64; i += 4) for (int j = 0; j < 64; j += 4) if (sheet.at(x + i, z + j) != null) ice++;
				if (temperature < -0.45F) { frozen += 256; frozenIce += ice; }
				else if (temperature < -0.15F) { cold += 256; coldIce += ice; }
				else { warm += 256; warmIce += ice; }
				// another mod's sea with ice first: its features on the sea floor must stay there
				if (ice >= 64 && !level.getUncachedNoiseBiome(x + 32 >> 2, waterY - 20 >> 2, z + 32 >> 2).is((key) -> key.identifier().getNamespace().equals("minecraft"))) {
					ice += 10000;
				}
				if (ice > best) {
					best = ice;
					bestX = x + 32;
					bestZ = z + 32;
				}
			}
			out.append(String.format(Locale.ROOT, " ice: frozen sea %.0f%%, cold sea %.0f%%, warmer sea %.1f%%", 100.0 * frozenIce / Math.max(1, frozen), 100.0 * coldIce / Math.max(1, cold), 100.0 * warmIce / Math.max(1, warm)));
			if (best == 0) {
				failures.add("no ice");
			} else {
				int cx0 = (bestX >> 4) - CHUNKS / 2, cz0 = (bestZ >> 4) - CHUNKS / 2;
				map(server, level, cx0, cz0, "ice");
				int minX = cx0 << 4, minZ = cz0 << 4, size = CHUNKS * 16;
				OceanFormations.Sheet sheet = new OceanFormations.Sheet(ctx, settings.iceSheets, settings.iceSheetSize, minX, minZ, minX + size - 1, minZ + size - 1);
				int columns = 0, missing = 0, onIce = 0;
				java.util.Map<String, Integer> onTop = new java.util.TreeMap<>();
				BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
				for (int x = minX; x < minX + size; x++) for (int z = minZ; z < minZ + size; z++) {
					OceanFormations.Floe floe = sheet.at(x, z);
					if (floe == null || level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) <= waterY - 1 && level.getBlockState(pos.set(x, waterY, z)).is(Blocks.ICE)) {
						if (floe == null) continue;
					}
					columns++;
					BlockState state = level.getBlockState(pos.set(x, waterY + floe.above(), z));
					if (state.isAir() || !state.getFluidState().isEmpty()) missing++;
					else {
						BlockState top = level.getBlockState(pos.set(x, waterY + floe.above() + 1, z));
						if (!top.isAir() && !top.is(Blocks.SNOW) && !top.is(net.minecraft.tags.BlockTags.ICE) && !top.is(Blocks.SNOW_BLOCK)) {
							onIce++;
							onTop.merge(top.getBlock().toString(), 1, Integer::sum);
						}
					}
				}
				out.append(String.format(Locale.ROOT, " at %d,%d %s columns=%d missing=%d on the ice=%d %s", bestX, bestZ, level.getBiome(pos.set(bestX, waterY - 20, bestZ)).unwrapKey().map((key) -> key.identifier().toString()).orElse("?"), columns, missing, onIce, onTop));
				// land, shallows and an iceberg's own columns are left out of the sheet
				if (columns == 0 || missing > columns / 20) failures.add("floe columns missing: " + missing + " of " + columns);
			}
		}
		// the price for a chunk with sea: the search for stacks and the sheet's columns (a second round, the code is warm)
		long time = 0;
		int chunks = 0;
		for (int round = 0; round < 2; round++) {
			time = 0;
			chunks = 0;
			for (int x = -radius; x < radius; x += Math.max(16, radius / 24)) for (int z = -radius; z < radius; z += Math.max(16, radius / 24)) {
				Cell cell = new Cell();
				ctx.lookup.applyCell(cell, x, z, false);
				if (cell.height >= ctx.levels.water) continue;
				chunks++;
				long t = System.nanoTime();
				OceanFormations.stacks(ctx, settings.seaStacks, settings.seaStackHeight, x, z, x + 15, z + 15, new ArrayList<>(4));
				if (settings.iceSheets > 0.0F) {
					OceanFormations.Sheet sheet = new OceanFormations.Sheet(ctx, settings.iceSheets, settings.iceSheetSize, x, z, x + 15, z + 15);
					for (int i = 0; i < 256; i++) sheet.at(x + (i & 15), z + (i >> 4));
				}
				time += System.nanoTime() - t;
			}
		}
		out.append(String.format(Locale.ROOT, " cost=%.3f ms a sea chunk (%d chunks)", time / 1.0e6 / Math.max(1, chunks), chunks));
		return "[RTF oceanforms] " + (failures.isEmpty() ? "PASS" : "FAIL " + failures) + out;
	}

	private static void map(MinecraftServer server, ServerLevel level, int cx0, int cz0, String name) throws Exception {
		int size = CHUNKS * 16;
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
		for (int cx = 0; cx < CHUNKS; cx++) for (int cz = 0; cz < CHUNKS; cz++) {
			ChunkAccess chunk = level.getChunk(cx0 + cx, cz0 + cz, ChunkStatus.FULL, true);
			for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
				int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
				BlockPos pos = new BlockPos(chunk.getPos().getBlockX(x), y, chunk.getPos().getBlockZ(z));
				int color = chunk.getBlockState(pos).getMapColor(level, pos).col;
				float light = Math.min(1.0F, 0.6F + Math.max(0, y - level.getSeaLevel()) * 0.012F);
				image.setRGB(cx * 16 + x, cz * 16 + z, (int) ((color >> 16 & 255) * light) << 16 | (int) ((color >> 8 & 255) * light) << 8 | (int) ((color & 255) * light));
			}
		}
		ImageIO.write(image, "png", server.getServerDirectory().resolve("rtf-oceanforms-" + name + ".png").toFile());
	}
}
