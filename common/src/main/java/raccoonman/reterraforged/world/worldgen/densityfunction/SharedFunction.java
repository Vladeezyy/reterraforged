package raccoonman.reterraforged.world.worldgen.densityfunction;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;

/**
 * One of the overworld's functions that the preset replaces under Minecraft's own name, together with Minecraft's own. Mods
 * build the climate and the caves of their dimensions from these names (the Undergarden, Ad Astra, Ratlantis): over the
 * overworld's map half of the Undergarden's biomes came up ten times too often or not at all. A dimension with a ground of
 * its own gets Minecraft's function, everything else the preset's. Chosen when the random state compiles a function
 * (MixinDensityFunctionCompiler): nothing of it is left in the samplers.
 */
public record SharedFunction(DensityFunction preset, DensityFunction vanilla) implements DensityFunction {
	public static final MapCodec<SharedFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
		DensityFunction.CODEC.fieldOf("preset").forGetter(SharedFunction::preset),
		DensityFunction.CODEC.fieldOf("vanilla").forGetter(SharedFunction::vanilla)
	).apply(instance, SharedFunction::new));

	/** The function with one of the two sides in place of every shared one */
	public static DensityFunction resolve(DensityFunction function, boolean vanilla) {
		Search search = new Search();
		search.rewrite(function);
		return search.shared ? new Choice(vanilla, new IdentityHashMap<>()).rewrite(function) : function;
	}

	/** Whether the ground of a router's final density is the preset's */
	public static boolean isPresetGround(DensityFunction finalDensity) {
		Search search = new Search();
		search.rewrite(finalDensity);
		return search.ground;
	}

	@Override
	public DensitySampler compileSampler(CompileContext context) {
		return this.preset.compileSampler(context);
	}

	@Override
	public DensityFunction rewriteChildren(DfRewriteRule rule) {
		return rule.rewrite(this.preset);
	}

	@Override
	public Interval range() {
		return this.preset.range();
	}

	@Override
	public int domainAxes() {
		return this.preset.domainAxes();
	}

	@Override
	public MapCodec<SharedFunction> codec() {
		return CODEC;
	}

	private static final class Search implements DfRewriteRule {
		private final Set<DensityFunction> visited = Collections.newSetFromMap(new IdentityHashMap<>());
		private boolean shared, ground;

		@Override
		public DensityFunction rewrite(DensityFunction function) {
			if(this.visited.add(function)) {
				this.shared |= function instanceof SharedFunction;
				this.ground |= function instanceof ShapeFunction || function instanceof CellSampler.Marker marker && marker.field() == CellSampler.Field.HEIGHT;
				function.rewriteChildren(this);
			}
			return function;
		}
	}

	private record Choice(boolean vanilla, Map<DensityFunction, DensityFunction> done) implements DfRewriteRule {

		@Override
		public DensityFunction rewrite(DensityFunction function) {
			DensityFunction result = this.done.get(function);
			if(result == null) {
				result = function instanceof SharedFunction shared ? this.rewrite(this.vanilla ? shared.vanilla : shared.preset) : function.rewriteChildren(this);
				this.done.put(function, result);
			}
			return result;
		}
	}
}
