package raccoonman.reterraforged.world.worldgen.densityfunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

class RepeatedInputTest {
	// the shape of sloped_cheese: a gradient over y plus a column's value
	private static DensityFunction CHEESE;
	private static DensityFunction CAVES;

	@BeforeAll
	static void bootstrapMinecraft() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		CHEESE = DensityFunctions.add(DensityFunctions.yClampedGradient(-64, 320, 1.5, -1.5), DensityFunctions.constant(0.25));
		CAVES = DensityFunctions.interpolated(DensityFunctions.constant(-0.5));
	}

	@Test
	void readsTheBranchThatIsTheInputOnce() {
		DensityFunction choice = DensityFunctions.rangeChoice(CHEESE, -1000000.0, 1.5625, CHEESE, CAVES);
		DensityFunctions.RangeChoice rewritten = (DensityFunctions.RangeChoice) RepeatedInput.cacheRepeatedInput(choice);
		assertEquals(DensityFunctions.cacheOnce(CHEESE), rewritten.input());
		assertSame(rewritten.input(), rewritten.whenInRange());
		assertSame(CAVES, rewritten.whenOutOfRange());
		assertEquals(-1000000.0, rewritten.minInclusive());
		assertEquals(1.5625, rewritten.maxExclusive());
	}

	@Test
	void readsTheInputOfTheEntrancesMinOnce() {
		DensityFunction entrances = DensityFunctions.mul(DensityFunctions.constant(5.0), DensityFunctions.interpolated(DensityFunctions.constant(0.1)));
		DensityFunction choice = DensityFunctions.rangeChoice(CHEESE, -1000000.0, 1.5625, DensityFunctions.min(CHEESE, entrances), CAVES);
		DensityFunctions.RangeChoice rewritten = (DensityFunctions.RangeChoice) RepeatedInput.cacheRepeatedInput(choice);
		DensityFunctions.TwoArgumentSimpleFunction min = (DensityFunctions.TwoArgumentSimpleFunction) rewritten.whenInRange();
		assertEquals(DensityFunctions.cacheOnce(CHEESE), rewritten.input());
		assertSame(rewritten.input(), min.argument1());
		assertEquals(entrances, min.argument2());
	}

	@Test
	void givesTheSameValues() {
		DensityFunction entrances = DensityFunctions.constant(0.3);
		DensityFunction[] choices = {
			DensityFunctions.rangeChoice(CHEESE, -1000000.0, 1.5625, CHEESE, entrances),
			DensityFunctions.rangeChoice(CHEESE, -1000000.0, 1.5625, DensityFunctions.min(CHEESE, entrances), entrances)
		};
		for(DensityFunction choice : choices) {
			DensityFunction rewritten = RepeatedInput.cacheRepeatedInput(choice);
			assertNotSame(choice, rewritten);
			for(int y = -64; y < 320; y += 3) {
				DensityFunction.SinglePointContext ctx = new DensityFunction.SinglePointContext(5, y, -9);
				assertEquals(Double.doubleToRawLongBits(choice.compute(ctx)), Double.doubleToRawLongBits(rewritten.compute(ctx)));
			}
			assertEquals(choice.minValue(), rewritten.minValue());
			assertEquals(choice.maxValue(), rewritten.maxValue());
		}
	}

	@Test
	void leavesOtherFunctionsAndCachedInputsAlone() {
		DensityFunction other = DensityFunctions.rangeChoice(CHEESE, -1000000.0, 1.5625, CAVES, CHEESE);
		assertSame(other, RepeatedInput.cacheRepeatedInput(other));
		DensityFunction max = DensityFunctions.rangeChoice(CHEESE, -1000000.0, 1.5625, DensityFunctions.max(CHEESE, CAVES), CAVES);
		assertSame(max, RepeatedInput.cacheRepeatedInput(max));
		assertSame(CHEESE, RepeatedInput.cacheRepeatedInput(CHEESE));
		// Terralith's sloped_cheese is a cache_once already, behind the holder of its reference
		DensityFunction cached = new DensityFunctions.HolderHolder(Holder.direct(DensityFunctions.cacheOnce(CHEESE)));
		DensityFunction choice = DensityFunctions.rangeChoice(cached, -1000000.0, 1.5625, cached, CAVES);
		assertSame(choice, RepeatedInput.cacheRepeatedInput(choice));
	}

	@Test
	void equalCopiesOfTheInputCount() {
		// the router's two references to sloped_cheese are mapped separately: equal, not the same object
		DensityFunction copy = DensityFunctions.add(DensityFunctions.yClampedGradient(-64, 320, 1.5, -1.5), DensityFunctions.constant(0.25));
		assertNotSame(CHEESE, copy);
		DensityFunction choice = DensityFunctions.rangeChoice(new DensityFunctions.HolderHolder(Holder.direct(CHEESE)), -1000000.0, 1.5625, new DensityFunctions.HolderHolder(Holder.direct(copy)), CAVES);
		assertTrue(RepeatedInput.cacheRepeatedInput(choice) instanceof DensityFunctions.RangeChoice rewritten && rewritten.input() == rewritten.whenInRange());
	}
}
