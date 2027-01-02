package raccoonman.reterraforged.server;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.WorldLookup;

/**
 * "rtf modcompat live <radius>" and then "rtf modcompat next 8" again and again: a player without a client visits a place of
 * every surface biome, and what really spawned around it is counted (mods with a spawner of their own, Cobblemon).
 * "rtf modcompat dims <radius>": the biomes and the ground of every other dimension, which a mod may build from the
 * overworld's functions that the preset replaces.
 * "rtf modcompat structures|mobs|blocks <radius in chunks>" (with -Drtf.selftest=true): the structures and the natural spawns of all
 * mods in this world, to compare with a vanilla world of the same seed (NOPRESET=1, tools/comparemods.py). Structures: every
 * place of every set around 0 0 is tried as the game does, no chunk is built, then the nearest of each is built. Mobs: in
 * a few places of every biome the game's own checks (light, height, block, collision) for every mob of the biome's list,
 * at the surface and at random heights, by day and at night. Writes rtf-modcompat-<what>.txt.
 */
public final class RTFModCompatTest {
	// places tried of one set
	private static final int MAX_PLACES = 250;
	// structures of mods built to look at them (each holds its chunks until the command ends)
	private static final int MAX_BEACH_PLACES = 3000;
	private static final int MAX_BUILT = 60;
	// over a wider place (more biomes) none is built, only the places are counted
	private static final int WIDE = 400;

	private RTFModCompatTest() {
	}

	public static String run(MinecraftServer server, String what, int radius) {
		try {
			if (what.equals("live") || what.equals("next")) {
				String r = "[RTF modcompat] " + what + " done, " + (what.equals("live") ? join(server, radius) : next(server.overworld()));
				RTFCommon.LOGGER.info(r);
				return r;
			}
			STEPS.clear();
			List<String> lines = what.equals("dims") ? dims(server, radius) : what.equals("mobs") ? mobs(server.overworld(), radius) : what.equals("blocks") ? blocks(server.overworld(), radius) : structures(server.overworld(), radius, what.equals("beaches"));
			STEPS.add(() -> {
				Files.write(server.getServerDirectory().toAbsolutePath().resolve("rtf-modcompat-" + what + ".txt"), lines);
				RTFCommon.LOGGER.info("[RTF modcompat] {} done, {} lines", what, lines.size());
			});
			step(server, what);
			return "[RTF modcompat] " + what + " started, " + STEPS.size() + " steps";
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF modcompat] exception", t);
			return "[RTF modcompat] " + what + " FAIL exception: " + t;
		}
	}

	private interface Step {
		void run() throws java.io.IOException;
	}

	// the parts that build chunks, a few seconds of them a tick: in one command no chunk would be unloaded before its end
	private static final java.util.ArrayDeque<Step> STEPS = new java.util.ArrayDeque<>();

	private static void step(MinecraftServer server, String what) {
		server.tell(new TickTask(server.getTickCount(), () -> {
			try {
				long end = System.nanoTime() + 2_000_000_000L;
				while (!STEPS.isEmpty() && System.nanoTime() < end) STEPS.poll().run();
				if (!STEPS.isEmpty()) step(server, what);
			} catch (Throwable t) {
				RTFCommon.LOGGER.error("[RTF modcompat] " + what + " FAIL exception", t);
			}
		}));
	}

	private static final class Found {
		int places, errors;
		final List<StructureStart> starts = new ArrayList<>();
		String error = "-";
		// places with the right biome that ReTerraForged's structure rule refuses, by terrain
		int blocked;
		final Map<String, Integer> terrains = new TreeMap<>();
	}

	// the biome fits and the structure does not come: refused by the structure rule (findGenerationPoint is protected; by
	// reflection, so on NeoForge only)
	private static void blocked(ServerLevel level, GeneratorContext ctx, Structure structure, ChunkPos pos, Found result) throws ReflectiveOperationException {
		ChunkGenerator generator = level.getChunkSource().getGenerator();
		var random = level.getChunkSource().randomState();
		java.lang.reflect.Method method = null;
		for (Class<?> c = structure.getClass(); method == null && c != null; c = c.getSuperclass()) try {
			method = c.getDeclaredMethod("findGenerationPoint", Structure.GenerationContext.class);
		} catch (NoSuchMethodException e) {
		}
		if (method == null) return;
		method.setAccessible(true);
		var context = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(), random, level.getStructureManager(), level.getSeed(), pos, level, structure.biomes()::contains);
		if (!(((java.util.Optional<?>) method.invoke(structure, context)).orElse(null) instanceof Structure.GenerationStub stub)) return;
		BlockPos at = stub.position();
		if (!structure.biomes().contains(generator.getBiomeSource().getNoiseBiome(at.getX() >> 2, at.getY() >> 2, at.getZ() >> 2, random.sampler()))) return;
		Cell cell = new Cell();
		ctx.lookup.applyCell(cell.reset(), at.getX(), at.getZ(), WorldLookup.inStructureGeneration(), false);
		String terrain = cell.terrain.getName() + (cell.riverMask < 0.225F ? "+river" : "");
		synchronized (result) {
			result.blocked++;
			result.terrains.merge(terrain, 1, Integer::sum);
		}
	}

	private static List<String> structures(ServerLevel level, int radius, boolean beaches) throws java.io.IOException {
		ChunkGenerator generator = level.getChunkSource().getGenerator();
		var state = level.getChunkSource().getGeneratorState();
		var random = level.getChunkSource().randomState();
		long seed = level.getSeed();
		state.ensureStructuresGenerated();
		GeneratorContext ctx = (Object) random instanceof RTFRandomState rtf ? rtf.generatorContext() : null;
		Map<Holder<Structure>, Found> found = new ConcurrentHashMap<>();
		for (Holder<StructureSet> holder : state.possibleStructureSets()) {
			StructureSet set = holder.value();
			// what lives on a beach alone (lighthouses, beach villages, buried treasure)
			if (beaches && set.structures().stream().noneMatch((e) -> onBeach(e.structure().value()))) continue;
			List<ChunkPos> places = java.util.stream.IntStream.rangeClosed(-radius, radius).parallel().boxed().flatMap((x) -> java.util.stream.IntStream.rangeClosed(-radius, radius)
				.filter((z) -> set.placement().isStructureChunk(state, x, z)).mapToObj((z) -> new ChunkPos(x, z))).toList();
			set.structures().forEach((entry) -> found.computeIfAbsent(entry.structure(), (k) -> new Found()).places += places.size());
			int stride = Math.max(1, places.size() / (beaches ? MAX_BEACH_PLACES : MAX_PLACES));
			java.util.stream.IntStream.range(0, places.size() / stride).parallel().forEach((i) -> {
				ChunkPos pos = places.get(i * stride);
				if (beaches && ctx != null && !nearSea(ctx, pos)) return;
				// ChunkGenerator.createStructures: by weight, the next one where one does not fit
				List<StructureSet.StructureSelectionEntry> entries = new ArrayList<>(set.structures());
				WorldgenRandom pick = new WorldgenRandom(new LegacyRandomSource(0L));
				pick.setLargeFeatureSeed(seed, pos.x, pos.z);
				while (!entries.isEmpty()) {
					int total = entries.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum(), at = 0;
					for (int left = pick.nextInt(total); at < entries.size() - 1 && (left -= entries.get(at).weight()) >= 0; at++) {
					}
					Holder<Structure> structure = entries.remove(at).structure();
					Found result = found.get(structure);
					// beaches: as in the chunks being generated; else as /locate sees them, without the tiles (100 times faster, but
					// it knows few of the beaches)
					if (beaches) WorldLookup.beginStructureGeneration();
					try {
						StructureStart start = structure.value().generate(level.registryAccess(), generator, generator.getBiomeSource(), random, level.getStructureManager(), seed, pos, 0, level, structure.value().biomes()::contains);
						if (start.isValid()) {
							synchronized (result) {
								result.starts.add(start);
							}
							return;
						}
						if (ctx != null) blocked(level, ctx, structure.value(), pos, result);
					} catch (Throwable t) {
						synchronized (result) {
							result.errors++;
							result.error = t.toString().replace(' ', '_');
						}
					} finally {
						if (beaches) WorldLookup.endStructureGeneration();
					}
				}
			});
		}
		Set<Holder<Biome>> biomes = new HashSet<>(generator.getBiomeSource().possibleBiomes());
		List<String> lines = new ArrayList<>();
		long surface = found.entrySet().stream().filter((e) -> buildable(e.getKey(), e.getValue())).count();
		int[] seen = {0, 0};
		List<String> placed = new ArrayList<>();
		found.entrySet().stream().sorted(java.util.Comparator.comparing((e) -> name(e.getKey()))).forEach((entry) -> {
			Found result = entry.getValue();
			Structure structure = entry.getKey().value();
			result.starts.sort(java.util.Comparator.comparingLong((s) -> (long) s.getChunkPos().x * s.getChunkPos().x + (long) s.getChunkPos().z * s.getChunkPos().z));
			// how far the lowest piece is above the ground in the middle
			List<Integer> above = new ArrayList<>();
			for (int i = 0; i < Math.min(40, result.starts.size()); i++) {
				var box = result.starts.get(i).getBoundingBox();
				above.add(box.minY() - generator.getFirstFreeHeight(box.getCenter().getX(), box.getCenter().getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, random));
			}
			Collections.sort(above);
			boolean build = !beaches && radius <= WIDE && buildable(entry.getKey(), result) && seen[0]++ * (long) MAX_BUILT / Math.max(MAX_BUILT, surface) >= seen[1];
			if (build) seen[1]++;
			String about = String.format(Locale.ROOT, "%s places=%d found=%d step=%s biomes=%d/%d above=%s blocked=%d%s errors=%d %s", name(entry.getKey()), result.places, result.starts.size(), structure.step().getName(),
				structure.biomes().stream().filter(biomes::contains).count(), structure.biomes().size(), above.isEmpty() ? "-" : above.getFirst() + "," + above.get(above.size() / 2) + "," + above.getLast(), result.blocked, result.terrains.toString().replace(" ", ""), result.errors, result.error);
			StructureStart start = build ? result.starts.getFirst() : null;
			placed.add(about + " floating/buried/pieces=-");
			if (start == null) {
				lines.add(placed.getLast());
				return;
			}
			STEPS.add(() -> {
				String built = "-";
				try {
					int[] pieces = RTFStructureTest.measure(level, start);
					built = pieces[0] + "/" + pieces[1] + "/" + start.getPieces().size() + "@" + start.getBoundingBox().getCenter().toShortString().replace(" ", "");
				} catch (Throwable t) {
					built = "ERROR:" + t.toString().replace(' ', '_');
				}
				lines.add(about + " floating/buried/pieces=" + built);
			});
		});
		lines.add("# " + (ctx != null ? "rtf" : "vanilla") + " radius " + radius + " seed " + seed);
		// already without the ones that are built, which takes minutes
		Files.write(level.getServer().getServerDirectory().toAbsolutePath().resolve("rtf-modcompat-placed.txt"), placed);
		return lines;
	}

	private static boolean onBeach(Structure structure) {
		return structure.biomes().size() > 0 && structure.biomes().stream().allMatch((b) -> b.unwrapKey().map((k) -> k.location().getPath().contains("beach")).orElse(false));
	}

	// cheap: no beach is far from the sea's level
	private static boolean nearSea(GeneratorContext ctx, ChunkPos pos) {
		Cell cell = new Cell();
		ctx.lookup.applyCell(cell, pos.getMiddleBlockX(), pos.getMiddleBlockZ(), false);
		return Math.abs(ctx.levels.scale(cell.height) - ctx.levels.waterY) <= 12;
	}

	private static boolean buildable(Holder<Structure> structure, Found found) {
		if (found.starts.isEmpty() || name(structure).startsWith("minecraft:") || structure.value().step() != GenerationStep.Decoration.SURFACE_STRUCTURES) {
			return false;
		}
		var box = found.starts.getFirst().getBoundingBox();
		return box.getXSpan() <= 192 && box.getZSpan() <= 192;
	}

	private static String name(Holder<Structure> structure) {
		return structure.unwrapKey().map((key) -> key.location().toString()).orElse("?");
	}

	private static final class Spawns {
		final Set<String> biomes = new HashSet<>();
		final Set<String> sites = new HashSet<>();
		long tries, surface, below;
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		String error = "-";
	}

	// up to so many places of each biome, not beside each other
	private static Map<String, List<BlockPos>> findSites(ServerLevel level, int radius, boolean surface, int most) {
		GeneratorContext ctx = (Object) level.getChunkSource().randomState() instanceof RTFRandomState rtf ? rtf.generatorContext() : null;
		Map<String, List<BlockPos>> sites = new TreeMap<>();
		Cell cell = new Cell();
		int step = 6 * 16;
		for (int ring = 0; ring <= radius * 16 / step; ring++) for (int a = -ring; a <= ring; a++) for (int b = -ring; b <= ring; b++) {
			if (Math.max(Math.abs(a), Math.abs(b)) != ring) continue;
			int x = a * step + 8, z = b * step + 8, y = level.getSeaLevel() + 8;
			if (ctx != null) {
				ctx.lookup.applyCell(cell, x, z, false);
				y = Math.max(level.getSeaLevel(), ctx.levels.scale(cell.height));
			}
			for (int at : surface ? new int[] {y} : new int[] {y, 0, -44}) {
				String biome = level.getUncachedNoiseBiome(x >> 2, at >> 2, z >> 2).unwrapKey().get().location().toString();
				List<BlockPos> list = sites.computeIfAbsent(biome, (k) -> new ArrayList<>());
				BlockPos pos = new BlockPos(x, at, z);
				if (list.size() < most && list.stream().allMatch((p) -> p.distSqr(pos) > 400 * 400)) list.add(pos);
			}
		}
		return sites;
	}

	private static final class Placed {
		final Set<String> biomes = new HashSet<>();
		long surface, below, loose, hanging, sum;
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
	}

	// the blocks of mods (ores, plants, trees, stones) in nine chunks at up to three places of every biome: how many, how high,
	// how many cannot stay where they are (loose) and how many touch nothing (hanging)
	private static List<String> blocks(ServerLevel level, int radius) {
		Map<String, List<BlockPos>> sites = findSites(level, radius, true, 3);
		Map<String, Placed> placed = new TreeMap<>();
		int[] chunks = new int[1];
		sites.forEach((biome, list) -> list.forEach((site) -> STEPS.add(() -> {
			int cx = site.getX() >> 4, cz = site.getZ() >> 4;
			for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.getChunk(cx + x, cz + z, ChunkStatus.FULL, true);
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int i = cx - 1; i <= cx + 1; i++) for (int j = cz - 1; j <= cz + 1; j++) {
				chunks[0]++;
				var chunk = level.getChunk(i, j);
				for (int k = 0; k < chunk.getSectionsCount(); k++) {
					var section = chunk.getSection(k);
					if (section.hasOnlyAir() || !section.maybeHas((state) -> !name(state).startsWith("minecraft:"))) continue;
					int bottom = net.minecraft.core.SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(k));
					for (int n = 0; n < 4096; n++) {
						BlockState state = section.getBlockState(n & 15, n >> 8, n >> 4 & 15);
						String name = name(state);
						if (name.startsWith("minecraft:")) continue;
						pos.set((i << 4) + (n & 15), bottom + (n >> 8), (j << 4) + (n >> 4 & 15));
						Placed p = placed.computeIfAbsent(name, (key) -> new Placed());
						p.biomes.add(biome);
						p.low = Math.min(p.low, pos.getY());
						p.high = Math.max(p.high, pos.getY());
						p.sum += pos.getY();
						if (pos.getY() >= level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) - 1) p.surface++;
						else p.below++;
						if (!state.canSurvive(level, pos)) p.loose++;
						boolean touches = false;
						for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) touches |= !level.getBlockState(pos.relative(side)).isAir();
						if (!touches) p.hanging++;
					}
				}
			}
		})));
		List<String> lines = new ArrayList<>();
		STEPS.add(() -> {
			placed.forEach((name, p) -> lines.add(String.format(Locale.ROOT, "%s biomes=%d surface=%d below=%d y=%d..%d..%d loose=%d hanging=%d", name, p.biomes.size(), p.surface, p.below, p.low, p.sum / (p.surface + p.below), p.high, p.loose, p.hanging)));
			lines.add("# radius " + radius + ", " + chunks[0] + " chunks, biomes found " + sites.keySet());
		});
		return lines;
	}

	private static String name(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
	}

	// no chunk is built: the biomes of a grid of places at four heights, and the height of the ground
	private static List<String> dims(MinecraftServer server, int radius) {
		List<String> lines = new ArrayList<>();
		for (ServerLevel level : server.getAllLevels()) {
			if (level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) continue;
			ChunkGenerator generator = level.getChunkSource().getGenerator();
			var random = level.getChunkSource().randomState();
			Map<String, Integer> biomes = new java.util.concurrent.ConcurrentHashMap<>();
			int blocks = radius * 16;
			java.util.stream.IntStream.range(0, 64).parallel().forEach((i) -> {
				for (int j = 0; j < 64; j++) for (int k = 0; k < 4; k++) {
					int x = -blocks + i * blocks / 32, z = -blocks + j * blocks / 32, y = level.getMinBuildHeight() + (2 * k + 1) * level.getHeight() / 8;
					biomes.merge(generator.getBiomeSource().getNoiseBiome(x >> 2, y >> 2, z >> 2, random.sampler()).unwrapKey().get().location().toString(), 1, Integer::sum);
				}
			});
			int[] ground = java.util.stream.IntStream.range(0, 400).parallel().map((i) -> generator.getFirstFreeHeight(-blocks + i % 20 * blocks / 10, -blocks + i / 20 * blocks / 10, Heightmap.Types.OCEAN_FLOOR_WG, level, random)).sorted().toArray();
			double mean = Arrays.stream(ground).average().orElse(0), step = Math.sqrt(Arrays.stream(ground).mapToDouble((h) -> (h - mean) * (h - mean)).average().orElse(0));
			lines.add(String.format(Locale.ROOT, "%s ground=%d..%.1f..%d spread=%.1f biomes=%s", level.dimension().location(), ground[0], mean, ground[399], step, new TreeMap<>(biomes)));
		}
		lines.add("# radius " + radius + " seed " + server.overworld().getSeed());
		return lines;
	}

	private static List<String> mobs(ServerLevel level, int radius) {
		ChunkGenerator generator = level.getChunkSource().getGenerator();
		GeneratorContext ctx = (Object) level.getChunkSource().randomState() instanceof RTFRandomState rtf ? rtf.generatorContext() : null;
		Map<String, List<BlockPos>> sites = findSites(level, radius, false, 2);
		Map<EntityType<?>, Spawns> spawns = new java.util.HashMap<>();
		for (Holder<Biome> biome : generator.getBiomeSource().possibleBiomes()) {
			for (MobCategory category : MobCategory.values()) for (SpawnerData data : biome.value().getMobSettings().getMobs(category).unwrap()) {
				spawns.computeIfAbsent(data.type, (k) -> new Spawns()).biomes.add(biome.unwrapKey().get().location().toString());
			}
		}
		RandomSource random = RandomSource.create(20261231L);
		long time = level.getDayTime();
		sites.forEach((biome, list) -> list.forEach((site) -> STEPS.add(() -> {
			int cx = site.getX() >> 4, cz = site.getZ() >> 4;
			level.getChunkSource().addRegionTicket(TicketType.UNKNOWN, new ChunkPos(cx, cz), 2, new ChunkPos(cx, cz));
			for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.getChunk(cx + x, cz + z, ChunkStatus.FULL, true);
			for (int night = 0; night < 2; night++) {
				level.setDayTime(night == 0 ? 6000L : 18000L);
				level.updateSkyBrightness();
				for (int i = 0; i < 200; i++) {
					int x = ((cx - 1) << 4) + random.nextInt(48), z = ((cz - 1) << 4) + random.nextInt(48);
					int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
					for (int j = 0; j < 8; j++) {
						int y = j == 0 ? top : j == 1 ? floor : level.getMinBuildHeight() + random.nextInt(top - level.getMinBuildHeight() + 1);
						tryAll(level, generator, new BlockPos(x, y, z), y >= Math.min(top, floor), spawns, random, biome);
					}
				}
			}
		})));
		List<String> lines = new ArrayList<>();
		STEPS.add(() -> {
		level.setDayTime(time);
		level.updateSkyBrightness();
		spawns.entrySet().stream().sorted(java.util.Comparator.comparing((e) -> BuiltInRegistries.ENTITY_TYPE.getKey(e.getKey()).toString())).forEach((entry) -> {
			Spawns s = entry.getValue();
			lines.add(String.format(Locale.ROOT, "%s biomes=%d sites=%d tries=%d surface=%d below=%d y=%s error=%s", BuiltInRegistries.ENTITY_TYPE.getKey(entry.getKey()), s.biomes.size(), s.sites.size(), s.tries, s.surface, s.below, s.low > s.high ? "-" : s.low + ".." + s.high, s.error));
		});
		lines.add("# " + (ctx != null ? "rtf" : "vanilla") + " radius " + radius + " biomes found " + sites.keySet());
		});
		return lines;
	}

	private static ServerPlayer player;
	private static EmbeddedChannel channel;
	private static final List<Map.Entry<String, BlockPos>> LIVE = new ArrayList<>();
	private static final List<String> SEEN = new ArrayList<>();
	private static int live;

	// a player without a client, as GameTestHelper.makeMockServerPlayerInLevel: the game and the mods spawn around it
	private static String join(MinecraftServer server, int radius) {
		ServerLevel level = server.overworld();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.nameUUIDFromBytes("rtf-test".getBytes()), "rtf-test"), false);
		player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		channel = new EmbeddedChannel(connection);
		try {
			// NeoForge refuses the mods' packets to a client that never named their channels; this is its own way for game tests
			Class.forName("net.neoforged.neoforge.network.registration.NetworkRegistry").getMethod("configureMockConnection", Connection.class).invoke(null, connection);
		} catch (ReflectiveOperationException e) {
			RTFCommon.LOGGER.info("[RTF modcompat] no mock connection of NeoForge: {}", e.toString());
		}
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.CREATIVE);
		player.setNoGravity(true);
		LIVE.clear();
		SEEN.clear();
		live = -1;
		findSites(level, radius, true, 2).forEach((biome, list) -> LIVE.add(Map.entry(biome, list.getFirst())));
		return LIVE.size() + " places";
	}

	// what spawned at this place, then on to the next one
	private static String next(ServerLevel level) throws java.io.IOException {
		if (live >= 0) {
			Map<String, int[]> seen = new TreeMap<>();
			for (Entity entity : level.getAllEntities()) {
				if (!(entity instanceof Mob) || entity.distanceToSqr(player.getX(), entity.getY(), player.getZ()) > 160 * 160) continue;
				String type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
				if (type.equals("cobblemon:pokemon")) type += "/" + entity.saveWithoutId(new CompoundTag()).getCompound("Pokemon").getString("Species");
				int[] n = seen.computeIfAbsent(type, (k) -> new int[] {0, Integer.MAX_VALUE, Integer.MIN_VALUE});
				n[0]++;
				n[1] = Math.min(n[1], entity.getBlockY());
				n[2] = Math.max(n[2], entity.getBlockY());
			}
			StringBuilder line = new StringBuilder(LIVE.get(live).getKey()).append(" y=").append(player.getBlockY());
			seen.forEach((type, n) -> line.append(' ').append(type).append('=').append(n[0]).append('@').append(n[1]).append("..").append(n[2]));
			SEEN.add(line.toString());
			Files.write(level.getServer().getServerDirectory().toAbsolutePath().resolve("rtf-modcompat-live.txt"), SEEN);
		}
		if (++live >= LIVE.size()) return "end";
		BlockPos pos = LIVE.get(live).getValue();
		// the land first: the game's minute passes in two seconds
		ChunkPos middle = new ChunkPos(pos);
		level.getChunkSource().addRegionTicket(TicketType.UNKNOWN, middle, 6, middle);
		for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) level.getChunk(middle.x + x, middle.z + z, ChunkStatus.FULL, true);
		player.teleportTo(level, pos.getX() + 0.5D, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) + 1, pos.getZ() + 0.5D, 0.0F, 0.0F);
		level.getChunkSource().move(player);
		channel.releaseOutbound();
		level.setDayTime(live % 2 == 0 ? 1000L : 14000L);
		return "at " + LIVE.get(live).getKey() + " " + player.blockPosition().toShortString();
	}

	// NaturalSpawner's checks but the players' distance and the mob cap
	private static void tryAll(ServerLevel level, ChunkGenerator generator, BlockPos pos, boolean surface, Map<EntityType<?>, Spawns> spawns, RandomSource random, String site) {
		if (level.getBlockState(pos).isRedstoneConductor(level, pos)) {
			return;
		}
		Holder<Biome> biome = level.getBiome(pos);
		for (MobCategory category : MobCategory.values()) {
			for (SpawnerData data : generator.getMobsAt(biome, level.structureManager(), category, pos).unwrap()) {
				Spawns s = spawns.computeIfAbsent(data.type, (k) -> new Spawns());
				s.tries++;
				try {
					if (!SpawnPlacements.isSpawnPositionOk(data.type, level, pos) || !SpawnPlacements.checkSpawnRules(data.type, level, MobSpawnType.NATURAL, pos, random) || !level.noCollision(data.type.getSpawnAABB(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D))) {
						continue;
					}
					if (!(data.type.create(level) instanceof Mob mob)) {
						continue;
					}
					mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
					boolean ok = mob.checkSpawnRules(level, MobSpawnType.NATURAL) && mob.checkSpawnObstruction(level);
					mob.discard();
					if (!ok) {
						continue;
					}
				} catch (Throwable t) {
					s.error = t.toString().replace(' ', '_');
					continue;
				}
				if (surface) s.surface++; else s.below++;
				s.sites.add(site);
				s.low = Math.min(s.low, pos.getY());
				s.high = Math.max(s.high, pos.getY());
			}
		}
	}
}
