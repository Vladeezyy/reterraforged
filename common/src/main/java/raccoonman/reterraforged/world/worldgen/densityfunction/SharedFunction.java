package raccoonman.reterraforged.world.worldgen.densityfunction;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseRouter;

/**
 * One of the overworld's functions that the preset replaces under Minecraft's own name, together with Minecraft's own. Mods
 * build the climate and the caves of their dimensions from these names (the Undergarden, Ad Astra, Ratlantis): over the
 * overworld's map half of the Undergarden's biomes came up ten times too often or not at all. A dimension with a ground of
 * its own gets Minecraft's function, everything else the preset's. Only while a router is built: nothing of it is left in
 * the mapped functions.
 */
public record SharedFunction(DensityFunction preset, DensityFunction vanilla) implements DensityFunction {
	public static final MapCodec<SharedFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
		DensityFunction.CODEC.fieldOf("preset").forGetter(SharedFunction::preset),
		DensityFunction.CODEC.fieldOf("vanilla").forGetter(SharedFunction::vanilla)
	).apply(instance, SharedFunction::new));

	/** The router of a random state, with Minecraft's functions if its ground is not the preset's */
	public static NoiseRouter choose(NoiseRouter router) {
		Search ground = new Search(), all = new Search();
		router.finalDensity().mapAll(ground);
		router.mapAll(all);
		return all.shared ? router.mapAll((function) -> function instanceof SharedFunction shared ? ground.ground ? shared.preset : shared.vanilla : function) : router;
	}

	@Override
	public DensityFunction mapChildren(Visitor visitor) {
		return new SharedFunction(visitor.apply(this.preset), visitor.apply(this.vanilla));
	}

	@Override
	public double compute(FunctionContext ctx) {
		return this.preset.compute(ctx);
	}

	@Override
	public void fillArray(double[] values, ContextProvider provider) {
		this.preset.fillArray(values, provider);
	}

	@Override
	public double minValue() {
		return this.preset.minValue();
	}

	@Override
	public double maxValue() {
		return this.preset.maxValue();
	}

	@Override
	public KeyDispatchDataCodec<SharedFunction> codec() {
		return new KeyDispatchDataCodec<>(CODEC);
	}

	private static final class Search implements Visitor {
		private boolean shared, ground;

		@Override
		public DensityFunction apply(DensityFunction function) {
			this.shared |= function instanceof SharedFunction;
			this.ground |= function instanceof ShapeFunction.Marker || function instanceof CellSampler.Marker marker && marker.field() == CellSampler.Field.HEIGHT;
			return function;
		}
	}
}
