package raccoonman.reterraforged.world.worldgen.underground;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReferenceArray;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.CaveSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;

/**
 * The underground rivers, the lava tunnels and the great caverns of a world. The noise step leaves their room out of the rock
 * (ShapeFunction), UndergroundFeature pours the water and the lava in, closes what would let them out and dresses the walls.
 */
public final class Underground {
	// a chunk is asked about by the noise step, the aquifers, the feature and the themes
	private static final int CACHE = 1 << 9;
	// an aquifer's fluid reaches so far
	private static final int WET = 26;
	private static final int BEDROCK = 5;

	@Nullable
	public final Tunnels rivers, lavaTunnels;
	@Nullable
	public final Caverns caverns;
	private final AtomicReferenceArray<ChunkVoids> chunks = new AtomicReferenceArray<>(CACHE);

	private Underground(@Nullable Tunnels rivers, @Nullable Tunnels lavaTunnels, @Nullable Caverns caverns) {
		this.rivers = rivers;
		this.lavaTunnels = lavaTunnels;
		this.caverns = caverns;
	}

	/** Null: none of them */
	@Nullable
	public static Underground make(Preset preset, Levels levels, int seed) {
		CaveSettings caves = preset.caves();
		if (!caves.hasVoids()) {
			return null;
		}
		WorldSettings.Properties properties = preset.world().properties;
		int bottom = -properties.worldDepth;
		// the game's lava goes up to right below the lava level; a world without it there has the tunnels' own
		int lava = Math.max(Math.min(properties.lavaLevel, levels.waterY - 40) - 1, bottom + BEDROCK + 4);
		int deep = lava + 20;
		Underground underground = new Underground(
			// the sea has to be above the lava
			levels.waterY - 8 > bottom + BEDROCK && properties.lavaLevel < levels.waterY - 8 ? Tunnels.make(levels, seed + 51_151, false, levels.waterY, caves.undergroundRivers) : null,
			deep < levels.waterY - 12 ? Tunnels.make(levels, seed + 52_177, true, lava, caves.lavaTunnels) : null,
			Caverns.make(levels, seed + 53_197, caves.greatCaverns, deep, Math.max(20, caves.caveSurfaceGap + 6)));
		return underground.rivers == null && underground.lavaTunnels == null && underground.caverns == null ? null : underground;
	}

	public ChunkVoids at(GeneratorContext ctx, int chunkX, int chunkZ) {
		int slot = (chunkX * 31 + chunkZ) & CACHE - 1;
		ChunkVoids voids = this.chunks.get(slot);
		if (voids == null || voids.chunkX != chunkX || voids.chunkZ != chunkZ) {
			voids = this.find(ctx, chunkX, chunkZ);
			this.chunks.set(slot, voids);
		}
		return voids;
	}

	private ChunkVoids find(GeneratorContext ctx, int chunkX, int chunkZ) {
		int minX = chunkX << 4, minZ = chunkZ << 4;
		List<Object> places = null;
		for (int i = 0; i < 2; i++) {
			Tunnels tunnels = i == 0 ? this.rivers : this.lavaTunnels;
			if (tunnels != null && !tunnels.isFar(minX + 8, minZ + 8, 14.0F)) {
				(places = places == null ? new ArrayList<>(3) : places).add(tunnels);
			}
		}
		if (this.caverns != null) {
			this.caverns.around(ctx.generator.getHeightmap(), minX - 1, minZ - 1, minX + 16, minZ + 16, places = places == null ? new ArrayList<>(3) : places);
		}
		if (places == null || places.isEmpty()) {
			return new ChunkVoids(chunkX, chunkZ, null);
		}
		List<ChunkVoids.Layer> layers = null;
		Column column = new Column();
		Cell cell = new Cell();
		for (Object place : places) {
			ChunkVoids.Layer layer = null;
			for (int at = 0; at < ChunkVoids.SIDE * ChunkVoids.SIDE; at++) {
				int x = minX + at % ChunkVoids.SIDE - 1, z = minZ + at / ChunkVoids.SIDE - 1;
				boolean any;
				if (place instanceof Tunnels tunnels) {
					if (tunnels.share(x, z) > 1.5F) {
						continue;
					}
					ctx.lookup.applyCell(cell.reset(), x, z, true, false);
					any = tunnels.column(column, cell, x, z);
				} else {
					any = ((Caverns.Cavern) place).column(column, x, z);
				}
				if (any) {
					(layer = layer == null ? new ChunkVoids.Layer(place) : layer).add(at, column);
				}
			}
			if (layer != null) {
				(layers = layers == null ? new ArrayList<>(3) : layers).add(layer);
			}
		}
		return new ChunkVoids(chunkX, chunkZ, layers);
	}

	/** Whether an aquifer at the place would put its water into one of them */
	public boolean isDry(GeneratorContext ctx, int x, int y, int z) {
		if (this.rivers != null && this.rivers.isNear(x, y, z, WET) || this.lavaTunnels != null && this.lavaTunnels.isNear(x, y, z, WET)) {
			return true;
		}
		if (this.caverns != null) {
			List<Caverns.Cavern> near = new ArrayList<>(2);
			this.caverns.around(ctx.generator.getHeightmap(), x - WET, z - WET, x + WET, z + WET, near);
			for (Caverns.Cavern cavern : near) {
				if (cavern.isNear(x, y, z, WET)) {
					return true;
				}
			}
		}
		return false;
	}
}
