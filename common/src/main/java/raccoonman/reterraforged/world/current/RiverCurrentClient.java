package raccoonman.reterraforged.world.current;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The river current the server sent for the client's level (RiverCurrentServer), read by the water's flow (what pushes
 * the player and draws flowing water, MixinFlowingFluid). Kept for the client's level only: checked every client tick
 * (another dimension or world starts again, and the old level is not kept), a chunk's dropped as it unloads.
 * No client classes here: the server loads this class too.
 */
public final class RiverCurrentClient {
	// only the loaded chunks on rivers are kept; past this many something kept others: start again
	private static final int MAX_CHUNKS = 16384;
	private static final Map<Long, byte[]> CHUNKS = new ConcurrentHashMap<>();
	private static volatile Object level;
	public static volatile int seaLevel;

	private RiverCurrentClient() {
	}

	/** On the client thread: a chunk's current for the level the client is in now, and that level's sea level */
	public static void receive(Object currentLevel, int levelSeaLevel, int chunkX, int chunkZ, byte[] data) {
		tick(currentLevel);
		seaLevel = levelSeaLevel;
		if (data.length != RiverCurrent.BYTES) {
			return;
		}
		if (CHUNKS.size() >= MAX_CHUNKS) {
			CHUNKS.clear();
		}
		CHUNKS.put(RiverCurrent.key(chunkX, chunkZ), data);
	}

	/** On the client thread, every tick: the client's level now (null: none) */
	public static void tick(Object currentLevel) {
		if (currentLevel != level) {
			CHUNKS.clear();
			level = currentLevel;
		}
	}

	/** On the client thread: a chunk of the client's level unloaded */
	public static void unload(Object chunkLevel, int chunkX, int chunkZ) {
		if (chunkLevel == level && !CHUNKS.isEmpty()) {
			CHUNKS.remove(RiverCurrent.key(chunkX, chunkZ));
		}
	}

	public static boolean isEmpty() {
		return CHUNKS.isEmpty();
	}

	/** The current of the client's level at a chunk, or null; from any thread (chunk meshes are built off the client thread) */
	public static byte[] get(Object currentLevel, int chunkX, int chunkZ) {
		if (currentLevel != null && currentLevel != level) {
			return null;
		}
		return CHUNKS.get(RiverCurrent.key(chunkX, chunkZ));
	}

	public static void clear() {
		CHUNKS.clear();
		level = null;
	}
}
