package raccoonman.reterraforged.world.worldgen.cell.continent.infinite;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.gen.GenWarp;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.lake.Lake;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.BaseRiverGenerator;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.River;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverCarver;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverWarp;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil.Vec2f;

/** The rivers of one basin of the endless continent: from near its borders to the lake in its middle (#70) */
final class BasinRiverGenerator extends BaseRiverGenerator<RiverBasin> {
	// more would run side by side into the lake
	private static final int MAX_RIVERS = 7;

	BasinRiverGenerator(RiverBasin basin, GeneratorContext context) {
		super(basin, context);
	}

	@Override
	public List<Network.Builder> generateRoots(int x, int z, Random random, GenWarp warp) {
		int rivers = Math.min(MAX_RIVERS, (this.count + 1) / 2);
		List<Network.Builder> roots = new ArrayList<>(rivers);
		float start = random.nextFloat() * NoiseUtil.PI2;
		float spacing = NoiseUtil.PI2 / Math.max(1, rivers);
		float lakeRadius = Math.max(60.0F, this.lake.sizeMax * (0.8F + 0.6F * random.nextFloat()));
		for(int i = 0; i < rivers; i++) {
			float angle = start + spacing * (i + (random.nextFloat() - 0.5F) * 0.8F);
			float dx = NoiseUtil.sin(angle), dz = NoiseUtil.cos(angle);
			float source = this.continent.getDistanceToEdge(x, z, dx, dz) * (0.55F + 0.45F * random.nextFloat());
			float mouth = lakeRadius * 0.4F;
			if(source < mouth + 300.0F) {
				continue;
			}
			River river = new River((int) (x + dx * source), (int) (z + dz * source), (int) (x + dx * mouth), (int) (z + dz * mouth));
			RiverCarver.Settings settings = this.valleySettings(random);
			settings.fadeIn = this.main.fade;
			settings.valleySize = 275.0F * River.MAIN_VALLEY.next(random);
			float sizeScale = this.sizeScale(river.x1, river.z1);
			Network.Builder root = Network.builder(new RiverCarver(river, RiverWarp.create(0.1F, 0.85F, random), this.main.scaled(sizeScale), settings, this.levels));
			root.sizeScale = sizeScale;
			if(roots.isEmpty()) {
				root.lakes.add(new Lake(new Vec2f(x, z), lakeRadius, 1.0F, this.lake));
			}
			roots.add(root);
			this.addLake(root, random, warp);
		}
		return roots;
	}
}
