package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.random.RandomGenerator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.client.gui.screen.presetconfig.PresetMaps.Job;
import raccoonman.reterraforged.config.PerformanceConfig;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.SpawnType;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;

/**
 * Tries seeds one after another on one background thread, each on a map of 128 x 128 points around the spawn, until
 * enough of them have what is looked for, the time is over or it is stopped.
 */
final class SeedSearch implements Runnable {
	static final int WANTED = 6;
	static final long TIME_MS = 60_000L;
	// 16 << 3 = 128 points a side, 40 blocks apart
	private static final int FACTOR = 3;
	static final int SIZE = 16 << FACTOR;
	static final float STEP = 40.0F;
	// ABGR
	private static final int RIVER = 0xFFD2963C;

	/** colors: the map around centerX, centerZ, ABGR; spawnX, spawnZ: the spawn's point on it */
	record Found(int seed, int[] colors, int centerX, int centerZ, int spawnX, int spawnZ) {
	}

	private final Preset edited;
	private final RegistryAccess.Frozen registries;
	private final SeedGoal goal;
	private final RandomGenerator random;
	private final RenderMode style;
	private final Job job = new Job();
	private final List<Found> found = new CopyOnWriteArrayList<>();
	private final AtomicInteger tried = new AtomicInteger();
	private volatile boolean finished;
	private volatile boolean failed;

	SeedSearch(Preset edited, RegistryAccess.Frozen registries, SeedGoal goal, RandomGenerator random, RenderMode style) {
		this.edited = edited;
		this.registries = registries;
		this.goal = goal;
		this.random = random;
		this.style = style;
	}

	List<Found> found() {
		return this.found;
	}

	int tried() {
		return this.tried.get();
	}

	boolean finished() {
		return this.finished;
	}

	boolean failed() {
		return this.failed;
	}

	void stop() {
		this.job.cancel();
	}

	@Override
	public void run() {
		try {
			long end = System.nanoTime() + TIME_MS * 1_000_000L;
			this.job.check();
			HolderLookup.Provider provider = this.edited.buildPatch(this.registries);
			Preset preset = provider.lookupOrThrow(RTFRegistries.PRESET).getOrThrow(Preset.KEY).value();
			HolderGetter<Noise> noises = provider.lookupOrThrow(RTFRegistries.NOISE);
			while (this.found.size() < WANTED && System.nanoTime() < end) {
				this.job.check();
				this.look(preset, noises, this.random.nextInt());
				this.tried.incrementAndGet();
			}
		} catch (CancellationException e) {
			// stopped: what was found stays
		} catch (RuntimeException | LinkageError e) {
			this.failed = true;
			RTFCommon.LOGGER.error("The seed finder stopped", e);
		} finally {
			this.finished = true;
		}
	}

	private void look(Preset preset, HolderGetter<Noise> noises, int seed) {
		WorldSettings.Properties properties = preset.world().properties;
		GeneratorContext context = GeneratorContext.makeUncached(preset, noises, GeneratorContext.terrainSeed(seed, preset), FACTOR, 0, PerformanceConfig.makeDefault().batchCount());
		BlockPos spawn = properties.spawnType.getSearchCenter(context);
		Tile tile = this.job.join(context.generator.generateZoomed(spawn.getX(), spawn.getZ(), STEP, false));
		Levels levels = new Levels(properties.terrainScaler(), properties.seaLevel);
		SeedGoal.Land land = new SeedGoal.Land(SIZE, STEP);
		float coast = preset.world().controlPoints.coast;
		tile.iterate((cell, x, z) -> {
			int i = z * SIZE + x;
			// the beds of the rivers go on under the sea: there they are neither rivers nor land
			boolean inland = cell.height > levels.water || cell.continentEdge > coast;
			boolean river = inland && (cell.terrain.isRiver() || cell.terrain.isLake() || cell.terrain.isWetland());
			land.sea[i] = !river && cell.height <= levels.water;
			land.mountain[i] = cell.terrain.isMountain() && cell.height > levels.water;
			land.river[i] = inland && isRiver(cell, levels);
			land.desert[i] = !river && cell.biome == BiomeType.DESERT && cell.height > levels.water;
			land.volcano[i] = cell.terrain.isVolcano() && cell.height > levels.water;
		});
		if (properties.spawnType == SpawnType.ISLANDS) {
			land.spawnOnLand();
		}
		if (!this.goal.matches(land)) {
			return;
		}
		int[] colors = PreviewScene.of(context, preset, this.registries, this.style).draw(this.job, tile, spawn.getX(), spawn.getZ(), STEP).colors();
		// the rivers too: narrower than a point, they would not show
		for (int i = 0; i < colors.length; i++) {
			if (land.river[i]) {
				colors[i] = RIVER;
			}
		}
		this.found.add(new Found(seed, colors, spawn.getX(), spawn.getZ(), land.spawnX, land.spawnZ));
	}

	// a river is narrower than the points are apart: the bottom of its valley counts too
	private static boolean isRiver(Cell cell, Levels levels) {
		return cell.terrain.isRiver() || cell.riverMask < 0.1F && !cell.terrain.isLake() && !cell.terrain.isWetland() && cell.height > levels.water;
	}
}
