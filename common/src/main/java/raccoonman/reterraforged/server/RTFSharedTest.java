package raccoonman.reterraforged.server;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/**
 * For the self test: a dimension with a ground of its own, built from the overworld's functions by their names as mods do,
 * has Minecraft's climate and caves, not the preset's (SharedFunction).
 */
public final class RTFSharedTest {
	private static final List<String> NAMES = List.of("continents", "erosion", "ridges", "base_3d_noise", "caves/noodle", "caves/entrances", "caves/spaghetti_2d", "temperature", "vegetation");

	private RTFSharedTest() {
	}

	/** The names of the functions that differ from Minecraft's own, empty when all are right */
	public static List<String> wrong(ServerLevel level) {
		HolderLookup.RegistryLookup<DensityFunction> functions = level.registryAccess().lookupOrThrow(Registries.DENSITY_FUNCTION);
		HolderLookup.RegistryLookup<DensityFunction> vanilla = VanillaRegistries.createWorldLookup().lookupOrThrow(Registries.DENSITY_FUNCTION);
		List<String> wrong = new ArrayList<>();
		for(String name : NAMES) {
			ResourceKey<DensityFunction> key = ResourceKey.create(Registries.DENSITY_FUNCTION, Identifier.withDefaultNamespace("overworld/" + name));
			DensitySampler ours = sampler(level, functions, key), theirs = sampler(level, vanilla, key);
			double low = Double.POSITIVE_INFINITY, high = Double.NEGATIVE_INFINITY;
			boolean same = true;
			for(int i = 0; i < 400; i++) {
				int x = i * 977 - 190000, y = i * 31 % 300 - 40, z = 150000 - i * 1409;
				double value = ours.sampleValue(SamplerContext.EMPTY_UNCACHED, x, y, z), wanted = theirs.sampleValue(SamplerContext.EMPTY_UNCACHED, x, y, z);
				same &= Math.abs(value - wanted) < 1.0E-5D;
				low = Math.min(low, value);
				high = Math.max(high, value);
			}
			if(!same || low == high) {
				wrong.add(name);
			}
		}
		return wrong;
	}

	private static DensitySampler sampler(ServerLevel level, HolderLookup.RegistryLookup<DensityFunction> functions, ResourceKey<DensityFunction> key) {
		return level.getServer().getLevel(Level.NETHER).getChunkSource().randomState().getSampler(new DensityFunctions.HolderHolder(functions.getOrThrow(key)));
	}
}
