package raccoonman.reterraforged.world.worldgen.densityfunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;

class SharedFunctionTest {
	private static final DensityFunction CONTINENTS = new DensityFunctions.HolderHolder(Holder.direct(new SharedFunction(RTFDensityFunctions.cell(CellSampler.Field.CONTINENT), DensityFunctions.constant(0.25D))));

	@BeforeAll
	static void bootstrapMinecraft() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void aDimensionWithItsOwnGroundGetsMinecraftsFunction() {
		NoiseRouter router = SharedFunction.choose(router(DensityFunctions.yClampedGradient(0, 128, 1.0D, -1.0D)));
		assertEquals(0.25D, router.continents().compute(new DensityFunction.SinglePointContext(0, 0, 0)));
	}

	@Test
	void thePresetsGroundKeepsThePresetsFunction() {
		NoiseRouter router = router(DensityFunctions.add(RTFDensityFunctions.cell(CellSampler.Field.HEIGHT), CONTINENTS));
		assertSame(router, SharedFunction.choose(router));
		DensityFunction[] found = new DensityFunction[1];
		router.continents().mapAll((function) -> {
			if(function instanceof CellSampler.Marker) {
				found[0] = function;
			}
			return function;
		});
		assertEquals(RTFDensityFunctions.cell(CellSampler.Field.CONTINENT), found[0]);
	}

	@Test
	void aRouterWithoutTheSharedFunctionsStaysAsItIs() {
		NoiseRouter router = new NoiseRouter(zero(), zero(), zero(), zero(), zero(), zero(), zero(), zero(), zero(), zero(), zero(), zero(), zero(), zero(), zero());
		assertSame(router, SharedFunction.choose(router));
	}

	private static NoiseRouter router(DensityFunction finalDensity) {
		return new NoiseRouter(zero(), zero(), zero(), zero(), zero(), zero(), CONTINENTS, zero(), zero(), zero(), zero(), finalDensity, zero(), zero(), zero());
	}

	private static DensityFunction zero() {
		return DensityFunctions.zero();
	}
}
