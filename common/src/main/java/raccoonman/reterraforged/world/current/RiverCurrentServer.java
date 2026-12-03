package raccoonman.reterraforged.world.current;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.network.RiverCurrentPayload;
import raccoonman.reterraforged.platform.NetworkUtil;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.continent.Continent;

/**
 * The river current of a server's ReTerraForged levels (RiverCurrent): a chunk's is computed once, on its own thread
 * (never on the server thread: about 0.02 ms for a chunk on a river), when the chunk is sent to a player or water there
 * first pushes an entity, and kept. A chunk is sent its current before the chunk itself when it is known, else as soon
 * as it is.
 */
public final class RiverCurrentServer {
	private static final byte[] NONE = new byte[0];
	// a world has as many chunks on rivers as a player visits: past this many, start again (about 4 MB)
	private static final int MAX_CHUNKS = 65536;
	private static final Map<ResourceKey<Level>, RiverCurrentServer> LEVELS = new ConcurrentHashMap<>();
	private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
		Thread thread = new Thread(r, "RTF river current");
		thread.setDaemon(true);
		thread.setPriority(Thread.MIN_PRIORITY);
		return thread;
	});
	private static volatile boolean failed;

	private final ServerLevel level;
	// null: not a ReTerraForged level
	private final Continent continent;
	public final int seaLevel;
	private final Map<Long, byte[]> chunks = new ConcurrentHashMap<>();
	private final Set<Long> pending = ConcurrentHashMap.newKeySet();

	private RiverCurrentServer(ServerLevel level, Continent continent, int seaLevel) {
		this.level = level;
		this.continent = continent;
		this.seaLevel = seaLevel;
	}

	/** The level's river current, or null: not a ReTerraForged level, or the current is off (RiverCurrentConfig) */
	public static RiverCurrentServer of(ServerLevel level) {
		RiverCurrentServer current = LEVELS.get(level.dimension());
		if (current == null || current.level != level) {
			current = create(level);
			LEVELS.put(level.dimension(), current);
		}
		return current.continent == null ? null : current;
	}

	private static RiverCurrentServer create(ServerLevel level) {
		// the generator's: on 1.21.1 Level.getSeaLevel is always 63
		int seaLevel = level.getChunkSource().getGenerator().getSeaLevel();
		if (!RiverCurrentConfig.enabled() || !((Object) level.getChunkSource().randomState() instanceof RTFRandomState state)) {
			return new RiverCurrentServer(level, null, seaLevel);
		}
		GeneratorContext context = state.generatorContext();
		return new RiverCurrentServer(level, context == null ? null : context.generator.getHeightmap().continent(), seaLevel);
	}

	public static void clear() {
		LEVELS.clear();
	}

	/** A chunk's current: null not known yet (now asked for), length zero not on a river */
	public byte[] get(int chunkX, int chunkZ) {
		long key = RiverCurrent.key(chunkX, chunkZ);
		byte[] data = this.chunks.get(key);
		if (data == null) {
			this.request(chunkX, chunkZ, key);
		}
		return data;
	}

	/** On the server thread, as a chunk is sent to a player: its current first, now or when it is known */
	public void onChunkSent(ServerPlayer player, int chunkX, int chunkZ) {
		long key = RiverCurrent.key(chunkX, chunkZ);
		byte[] data = this.chunks.get(key);
		if (data == null) {
			this.request(chunkX, chunkZ, key);
		} else if (data.length != 0) {
			NetworkUtil.sendToPlayer(player, new RiverCurrentPayload(this.seaLevel, chunkX, chunkZ, data));
		}
	}

	// once a chunk's current is known, the players watching the chunk get it
	private void request(int chunkX, int chunkZ, long key) {
		if (!this.pending.add(key)) {
			return;
		}
		EXECUTOR.execute(() -> {
			byte[] data;
			try {
				data = RiverCurrent.chunk(this.continent, chunkX, chunkZ);
			} catch (Throwable t) {
				// once: when it fails, it fails for most chunks
				if (!failed) {
					failed = true;
					RTFCommon.LOGGER.error("River current of chunk {}, {} (the chunks it fails for stay still)", chunkX, chunkZ, t);
				}
				data = null;
			}
			if (this.chunks.size() >= MAX_CHUNKS) {
				this.chunks.clear();
			}
			byte[] result = data == null ? NONE : data;
			this.chunks.put(key, result);
			this.pending.remove(key);
			if (result.length != 0) {
				// the players already sent the chunk: on the server thread, those still watching it
				this.level.getServer().execute(() -> {
					for (ServerPlayer player : this.level.getChunkSource().chunkMap.getPlayers(new ChunkPos(chunkX, chunkZ), false)) {
						NetworkUtil.sendToPlayer(player, new RiverCurrentPayload(this.seaLevel, chunkX, chunkZ, result));
					}
				});
			}
		});
	}
}
