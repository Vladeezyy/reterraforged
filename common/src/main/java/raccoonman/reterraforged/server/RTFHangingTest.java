package raccoonman.reterraforged.server;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;

/**
 * "rtf hanging <biome>" (with -Drtf.selftest=true): blocks that hang in the air over the ground, touching nothing: squares of
 * chunks where the biome is, every solid block there that no way of solid blocks joins to the ground below. Trees and what
 * hangs on them are left out, what hangs in caves is only counted.
 */
public final class RTFHangingTest {
	private static final int CHUNKS = 12, AREAS = 4, BELOW = 24, HEIGHT = 384;

	private RTFHangingTest() {
	}

	// as in RTFFloatingTest: the same on every version
	private static boolean solid(BlockState state) {
		return state.getFluidState().isEmpty() && Heightmap.Types.MOTION_BLOCKING.isOpaque().test(state);
	}

	public static String run(MinecraftServer server, String biome) {
		try {
			String r = search(server.overworld(), biome);
			RTFCommon.LOGGER.info(r);
			return r;
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF hanging] exception", t);
			return "[RTF hanging] " + biome + " FAIL exception: " + t;
		}
	}

	private static String search(ServerLevel level, String biome) {
		ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, ResourceLocation.parse(biome));
		List<BlockPos> areas = new ArrayList<>();
		for (int i = 0; i < 24 && areas.size() < AREAS; i++) {
			BlockPos near = new BlockPos(i == 0 ? 0 : (i % 5 - 2) * 2600, 64, i == 0 ? 0 : (i / 5 - 2) * 2600);
			var found = level.findClosestBiome3d((holder) -> holder.is(key), near, 2000, 64, 64);
			if (found != null && areas.stream().allMatch((other) -> other.distManhattan(found.getFirst()) > CHUNKS * 24)) {
				areas.add(found.getFirst());
			}
		}
		if (areas.isEmpty()) {
			return "[RTF hanging] " + biome + " FAIL not found";
		}
		int pieces = 0, blocks = 0, columns = 0, caves = 0;
		Map<String, Integer> kinds = new TreeMap<>();
		for (BlockPos area : areas) {
			int cx0 = (area.getX() >> 4) - CHUNKS / 2, cz0 = (area.getZ() >> 4) - CHUNKS / 2, size = CHUNKS * 16;
			ChunkAccess[] chunks = new ChunkAccess[CHUNKS * CHUNKS];
			for (int i = 0; i < chunks.length; i++) {
				chunks[i] = level.getChunk(cx0 + i % CHUNKS, cz0 + i / CHUNKS, ChunkStatus.FULL, true);
			}
			int bottom = Integer.MAX_VALUE;
			for (int i = 0; i < size * size; i++) {
				bottom = Math.min(bottom, chunks[(i / size >> 4) * CHUNKS + (i % size >> 4)].getHeight(Heightmap.Types.OCEAN_FLOOR, i % size & 15, i / size & 15));
			}
			bottom -= BELOW;
			// 0: nothing, 1: solid, 2: joined to the ground
			byte[] state = new byte[size * size * HEIGHT];
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			ArrayDeque<Integer> open = new ArrayDeque<>();
			for (int i = 0; i < size * size; i++) {
				int a = i % size, b = i / size, x = (cx0 << 4) + a, z = (cz0 << 4) + b;
				ChunkAccess chunk = chunks[(b >> 4) * CHUNKS + (a >> 4)];
				columns++;
				int top = Math.min(HEIGHT - 1, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, a & 15, b & 15) - bottom);
				for (int y = 0; y <= top; y++) {
					BlockState here = chunk.getBlockState(pos.set(x, bottom + y, z));
					if (solid(here)) {
						// what reaches out of the square may be held there
						boolean held = y == 0 || a == 0 || b == 0 || a == size - 1 || b == size - 1;
						state[y * size * size + i] = (byte) (held ? 2 : 1);
						if (held) {
							open.add(y * size * size + i);
						}
					}
				}
			}
			flood(state, open, size, null);
			for (int at = 0; at < state.length; at++) {
				if (state[at] != 1) {
					continue;
				}
				List<Integer> piece = new ArrayList<>();
				state[at] = 2;
				open.add(at);
				flood(state, open, size, piece);
				Map<String, Integer> of = new TreeMap<>();
				boolean tree = false;
				for (int block : piece) {
					BlockState here = level.getBlockState(pos.set((cx0 << 4) + block % size, bottom + block / size / size, (cz0 << 4) + block / size % size));
					tree |= here.is(BlockTags.LEAVES) || here.is(BlockTags.LOGS);
					of.merge(BuiltInRegistries.BLOCK.getKey(here.getBlock()).getPath(), 1, Integer::sum);
				}
				if (tree) {
					continue;
				}
				int first = piece.get(0), x = (cx0 << 4) + first % size, y = bottom + first / size / size, z = (cz0 << 4) + first / size % size;
				int ground = y;
				while (ground > bottom && (ground == y || !solid(level.getBlockState(pos.set(x, ground, z))))) ground--;
				int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
				// in the caves the carvers leave such pieces in vanilla too
				if (y < top - 3) {
					caves++;
					continue;
				}
				pieces++;
				blocks += piece.size();
				of.forEach((name, n) -> kinds.merge(name, n, Integer::sum));
				if (pieces <= 25) {
					RTFCommon.LOGGER.info("[RTF hanging] {} blocks at {} {} {}, {} over the ground, top of the column {}, biome {}: {}", piece.size(), x, y, z, y - ground - 1,
						top, level.getBiome(pos.set(x, y, z)).unwrapKey().get().location().getPath(), of);
				}
			}
		}
		return String.format(Locale.ROOT, "[RTF hanging] %s %s: %d pieces of %d blocks hang in the air over the ground (and %d in caves) in %d areas, %d columns: %s", biome, pieces > 0 ? "FAIL" : "ok", pieces, blocks, caves, areas.size(), columns, kinds);
	}

	private static void flood(byte[] state, ArrayDeque<Integer> open, int size, List<Integer> piece) {
		int layer = size * size;
		while (!open.isEmpty()) {
			int at = open.poll(), a = at % size, b = at / size % size, y = at / layer;
			if (piece != null) {
				piece.add(at);
			}
			for (Direction side : Direction.values()) {
				int na = a + side.getStepX(), nb = b + side.getStepZ(), ny = y + side.getStepY();
				if (na < 0 || nb < 0 || ny < 0 || na >= size || nb >= size || ny >= HEIGHT) {
					continue;
				}
				int next = ny * layer + nb * size + na;
				if (state[next] == 1) {
					state[next] = 2;
					open.add(next);
				}
			}
		}
	}
}
