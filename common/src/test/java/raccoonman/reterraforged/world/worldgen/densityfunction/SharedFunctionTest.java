package raccoonman.reterraforged.world.worldgen.densityfunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;

class SharedFunctionTest {
	private static DensityFunction cell, vanilla, shared;

	@BeforeAll
	static void bootstrapMinecraft() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		cell = RTFDensityFunctions.cell(CellSampler.Field.CONTINENT);
		vanilla = DensityFunctions.yClampedGradient(0, 64, 0.0F, 1.0F);
		shared = new DensityFunctions.HolderHolder(Holder.direct(new SharedFunction(cell, vanilla)));
	}

	@Test
	void everySharedFunctionIsReplacedByTheSideAskedFor() {
		DensityFunction gradient = DensityFunctions.yClampedGradient(-64, 320, 1.0F, -1.0F);
		DensityFunction function = DensityFunctions.add(gradient, shared);
		assertEquals(DensityFunctions.add(gradient, holder(vanilla)).range(), SharedFunction.resolve(function, true).range());
		assertTrue(contains(SharedFunction.resolve(function, true), vanilla));
		assertFalse(contains(SharedFunction.resolve(function, true), cell));
		assertTrue(contains(SharedFunction.resolve(function, false), cell));
		assertFalse(contains(SharedFunction.resolve(function, false), vanilla));
	}

	@Test
	void aFunctionWithoutSharedOnesStaysAsItIs() {
		DensityFunction function = DensityFunctions.add(vanilla, cell);
		assertSame(function, SharedFunction.resolve(function, true));
	}

	@Test
	void onlyTheHeightMakesItThePresetsGround() {
		assertFalse(SharedFunction.isPresetGround(DensityFunctions.add(vanilla, shared)));
		assertTrue(SharedFunction.isPresetGround(DensityFunctions.add(vanilla, holder(RTFDensityFunctions.cell(CellSampler.Field.HEIGHT)))));
	}

	private static DensityFunction holder(DensityFunction function) {
		return new DensityFunctions.HolderHolder(Holder.direct(function));
	}

	private static boolean contains(DensityFunction function, DensityFunction wanted) {
		boolean[] found = new boolean[1];
		new net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule() {

			@Override
			public DensityFunction rewrite(DensityFunction child) {
				found[0] |= child.equals(wanted);
				child.rewriteChildren(this);
				return child;
			}
		}.rewrite(function);
		return found[0];
	}
}
