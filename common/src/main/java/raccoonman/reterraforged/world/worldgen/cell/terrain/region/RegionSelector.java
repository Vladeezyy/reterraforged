package raccoonman.reterraforged.world.worldgen.cell.terrain.region;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.CellPopulator;
import raccoonman.reterraforged.world.worldgen.cell.terrain.populator.WeightedPopulator;
import raccoonman.reterraforged.world.worldgen.cell.terrain.populator.TerrainPopulator;
import raccoonman.reterraforged.world.worldgen.feature.SeaStack;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

public class RegionSelector implements CellPopulator {
	// how many terrain regions a country is wide, about
	private static final float COUNTRY = 5.0F;

	private final int maxIndex;
	private final CellPopulator[] nodes;
	// terrains of one kind together in countries of several regions: the share of the regions that follow their country, 0: none
	private final float together;
	private final float frequency;
	private final int seed;
	// open land, hills, high plains, mountains: the terrains of each, and up to which value of a country's id it has them
	private CellPopulator[][] kinds;
	private float[] kindTops;

	public RegionSelector(List<CellPopulator> populators) {
		this(populators, 0.0F, 1, 0);
	}

	/** regionSize: the blocks from one region to the next */
	public RegionSelector(List<CellPopulator> populators, float together, int regionSize, int seed) {
		this.nodes = getWeightedArray(populators);
		this.maxIndex = this.nodes.length - 1;
		this.frequency = 1.0F / (COUNTRY * regionSize);
		this.seed = seed + 81_223;
		this.together = together > 0.0F && this.makeKinds() ? Math.min(1.0F, together) : 0.0F;
	}

	// a mixed terrain is in both its kinds, half in each: over many countries every terrain keeps its share of the land
	private boolean makeKinds() {
		List<List<CellPopulator>> lists = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
		for (CellPopulator node : this.nodes) {
			String[] names = node instanceof TerrainPopulator terrain ? terrain.type().getName().split("-") : new String[] { "volcano" };
			for (int i = 0; i < 2; i++) {
				lists.get(kind(names[i % names.length])).add(node);
			}
		}
		this.kinds = lists.stream().filter((list) -> !list.isEmpty()).map((list) -> list.toArray(CellPopulator[]::new)).toArray(CellPopulator[][]::new);
		this.kindTops = new float[this.kinds.length];
		float top = 0.0F;
		for (int i = 0; i < this.kinds.length; i++) {
			this.kindTops[i] = top += this.kinds[i].length / (2.0F * this.nodes.length);
		}
		return this.kinds.length > 1;
	}

	private static int kind(String terrain) {
		return switch (terrain) {
			case "steppe", "flats" -> 0;
			case "hills" -> 1;
			case "plateau", "badlands" -> 2;
			default -> 3;
		};
	}

	private CellPopulator get(Cell cell) {
		int region = Float.floatToIntBits(cell.terrainRegionId);
		if (SeaStack.unit(SeaStack.hash(this.seed, region, 1)) >= this.together) {
			return this.get(cell.terrainRegionId);
		}
		// the country: the nearest of points a country apart, as the regions themselves are
		float x = cell.terrainRegionCenterX * this.frequency, z = cell.terrainRegionCenterZ * this.frequency, nearest = Float.MAX_VALUE, id = 0.0F;
		int cellX = NoiseUtil.floor(x), cellZ = NoiseUtil.floor(z);
		for (int i = 0; i < 9; i++) {
			int px = cellX + i % 3 - 1, pz = cellZ + i / 3 - 1, hash = SeaStack.hash(this.seed + 1, px, pz);
			float dx = px + 0.15F + 0.7F * (hash >>> 8 & 255) / 255.0F - x, dz = pz + 0.15F + 0.7F * (hash >>> 16 & 255) / 255.0F - z, distance = dx * dx + dz * dz;
			if (distance < nearest) {
				nearest = distance;
				id = SeaStack.unit(SeaStack.hash(this.seed + 2, px, pz));
			}
		}
		int kind = 0;
		while (kind < this.kinds.length - 1 && id >= this.kindTops[kind]) {
			kind++;
		}
		CellPopulator[] terrains = this.kinds[kind];
		return terrains[Math.min(terrains.length - 1, (int) (SeaStack.unit(SeaStack.hash(this.seed + 3, region, 2)) * terrains.length))];
	}

	@Override
	public void apply(Cell cell, float x, float y) {
		(this.together > 0.0F ? this.get(cell) : this.get(cell.terrainRegionId)).apply(cell, x, y);
	}

	public CellPopulator get(float identity) {
		int index = NoiseUtil.round(identity * this.maxIndex);
		return this.nodes[index];
	}

	private static CellPopulator[] getWeightedArray(List<CellPopulator> modules) {
		float smallest = Float.MAX_VALUE;
		for (CellPopulator p : modules) {
			if (p instanceof WeightedPopulator tp) {
				if (tp.weight() == 0.0F) {
					continue;
				}
				smallest = Math.min(smallest, tp.weight());
			} else {
				smallest = Math.min(smallest, 1.0F);
			}
		}
		if (smallest == Float.MAX_VALUE) {
			return modules.toArray(CellPopulator[]::new);
		}
		List<CellPopulator> result = new LinkedList<>();
		for (CellPopulator p2 : modules) {
			int count;
			if (p2 instanceof WeightedPopulator tp2) {
				if (tp2.weight() == 0.0F) {
					continue;
				}
				count = Math.round(tp2.weight() / smallest);
			} else {
				count = Math.round(1.0F / smallest);
			}
			while (count-- > 0) {
				result.add(p2);
			}
		}
		if (result.isEmpty()) {
			return modules.toArray(CellPopulator[]::new);
		}
		return result.toArray(CellPopulator[]::new);
	}
}
