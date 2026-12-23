package raccoonman.reterraforged.world.worldgen.cell.continent.infinite;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.continent.SimpleContinent;
import raccoonman.reterraforged.world.worldgen.cell.continent.simple.SimpleRiverGenerator;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.LegacyRiverCache;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.RiverCache;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.Rivermap;
import raccoonman.reterraforged.world.worldgen.util.PosUtil;

public class InfiniteContinentGenerator implements SimpleContinent {
	// #70: before, all rivers of the world were stubs of 400 blocks around 0, 0
	public static final int BASINS_VERSION = 4;
	private static final int MIN_BASIN = 2400;
	private final RiverCache riverCache;
	// null: one "basin", 0, 0
	@Nullable
	private final RiverBasin.Grid basins;
	// land with the fixes; 0, the open ocean, made a world without any land
	private final float edge;
	
	public InfiniteContinentGenerator(GeneratorContext context) {
		this.edge = context.preset.world().properties.generationFixes ? 1.0F : 0.0F;
		WorldSettings world = context.preset.world();
		if(world.properties.fixes(BASINS_VERSION)) {
			this.basins = new RiverBasin.Grid(context.seed.root() + context.preset.rivers().seedOffset, Math.max(MIN_BASIN, Math.round(world.continent.continentScale * 1.4F)));
			// as wide as a valley beside the widest meander, so that no valley is cut off where two basins meet
			float margin = Math.min(this.basins.size() / 5.0F, 420.0F * context.preset.rivers().valleyWidth + 100.0F);
			this.riverCache = new LegacyRiverCache((x, z, id) -> new BasinRiverGenerator(new RiverBasin(this.basins, x, z, margin), context).generateRivers(x, z, id));
		} else {
			this.basins = null;
			this.riverCache = new LegacyRiverCache(new SimpleRiverGenerator(this, context));
		}
	}
	
	@Override
	public void apply(Cell cell, float x, float z) {
		cell.continentId = 0.0F;
		cell.continentEdge = this.edge;
		if(this.basins != null) {
			long basin = this.basins.nearest(x, z);
			cell.continentX = PosUtil.unpackLeft(basin);
			cell.continentZ = PosUtil.unpackRight(basin);
		} else {
			cell.continentX = 0;
			cell.continentZ = 0;
		}
	}

	@Override
	public Rivermap getRivermap(int x, int z) {
		return this.riverCache.getRivers(x, z);
	}

	@Override
	public long getNearestCenter(float x, float z) {
		return 0;
	}

	@Override
	public float getEdgeValue(float x, float z) {
		return 1.0F;
	}
}
