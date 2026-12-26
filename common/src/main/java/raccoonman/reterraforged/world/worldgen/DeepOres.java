package raccoonman.reterraforged.world.worldgen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.feature.AbstractOreFeature;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;

/**
 * "Ores Follow World Depth" (#72). Many ores, most of those of mods, have a fixed height range from about y -64 up, so
 * a world with its bottom below that had none of them there. Such an ore is placed again in the blocks between the
 * bottom and y -64 (or the start of its own range, if that is deeper), as many times as makes it as dense there as it is
 * on average in its own range. That happens after its own placement, and vanilla seeds every feature apart, so nothing
 * above changes. An ore whose range already goes down with the bottom (diamonds) is left alone, and so is one that
 * starts higher up (copper): it is not a deep ore.
 */
public final class DeepOres {
	/** The bottom ores are made for, vanilla's */
	private static final int VANILLA_BOTTOM = -64;
	/** A range starting up to this high is one from the bottom up */
	private static final int HIGHEST_START = VANILLA_BOTTOM + 16;
	// a height provider can be any mod's: its range is what it gives, not what its fields say
	private static final int SAMPLES = 8192;
	private static final DeepOres NONE = new DeepOres(Map.of());

	private final Map<PlacedFeature, Deep> ores;

	private DeepOres(Map<PlacedFeature, Deep> ores) {
		this.ores = ores;
	}

	/** The ore's placement with its heights moved into the new depth, and how many times it is repeated */
	private record Deep(List<PlacementModifier> placement, float times) {
	}

	/** After a feature's own placement (MixinFeaturePlacer) */
	public static void place(PlacedFeature feature, WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		// no server level: a mod that generates on the client of a server (Seedgen)
		if(level.getMinY() >= VANILLA_BOTTOM || level.getLevel() == null || !((Object) level.getLevel().getChunkSource().randomState() instanceof RTFRandomState state)) {
			return;
		}
		Preset preset = state.preset();
		if(preset == null || !preset.world().properties.oresFollowDepth) {
			return;
		}
		Deep deep = state.deepOres(level.getLevel(), generator).ores.get(feature);
		if(deep == null) {
			return;
		}
		int times = (int) deep.times + (random.nextFloat() < deep.times - (int) deep.times ? 1 : 0);
		if(times == 0) {
			return;
		}
		// the feature itself, for the biome filter
		PlacementContext context = new PlacementContext(level, generator, Optional.of(feature));
		for(int i = 0; i < times; i++) {
			place(feature, deep.placement, 0, context, random, origin);
		}
	}

	private static void place(PlacedFeature feature, List<PlacementModifier> placement, int index, PlacementContext context, RandomSource random, BlockPos pos) {
		if(index == placement.size()) {
			feature.feature().value().place(context.getLevel(), context.generator(), random, pos);
			return;
		}
		placement.get(index).modify(context, random, pos, (next) -> place(feature, placement, index + 1, context, random, next));
	}

	/** The ores of all biomes (with what mods added to them) that stop above this level's bottom */
	public static DeepOres find(ServerLevel level, ChunkGenerator generator) {
		int bottom = Math.max(level.getMinY(), generator.getMinY());
		if(bottom >= VANILLA_BOTTOM) {
			return NONE;
		}
		int top = bottom + Math.min(level.getHeight(), generator.getGenDepth());
		WorldGenerationContext here = new WorldGenerationContext(generator, level);
		WorldGenerationContext vanilla = new WorldGenerationContext(generator, LevelHeightAccessor.create(VANILLA_BOTTOM, top - VANILLA_BOTTOM));
		Map<PlacedFeature, Deep> ores = new IdentityHashMap<>();
		Map<PlacedFeature, Boolean> seen = new IdentityHashMap<>();
		for(Holder<Biome> biome : level.registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList()) {
			List<HolderSet<PlacedFeature>> steps = generator.getBiomeGenerationSettings(biome).features();
			for(int step = 0; step < steps.size(); step++) {
				// ore features of a mod's own kind are known by their step
				boolean oreStep = step == GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
				for(Holder<PlacedFeature> holder : steps.get(step)) {
					PlacedFeature feature = holder.value();
					if((oreStep || feature.feature().value() instanceof AbstractOreFeature) && seen.put(feature, true) == null) {
						Deep deep = deep(feature, here, vanilla, bottom);
						if(deep != null) {
							ores.put(feature, deep);
						}
					}
				}
			}
		}
		return new DeepOres(ores);
	}

	@Nullable
	private static Deep deep(PlacedFeature feature, WorldGenerationContext here, WorldGenerationContext vanilla, int bottom) {
		List<PlacementModifier> placement = new ArrayList<>(feature.placement());
		int at = -1;
		for(int i = 0; i < placement.size(); i++) {
			if(placement.get(i) instanceof HeightRangePlacement) {
				if(at != -1) {
					return null;
				}
				at = i;
			}
		}
		if(at == -1) {
			return null;
		}
		HeightProvider height = ((HeightRangePlacement) placement.get(at)).height();
		int[] heights = sample(height, vanilla);
		int min = Arrays.stream(heights).min().getAsInt(), max = Arrays.stream(heights).max().getAsInt();
		// other heights over another bottom: the range goes down with it
		if(min > HIGHEST_START || !Arrays.equals(heights, sample(height, here))) {
			return null;
		}
		// some mods' ranges start below y -64 (-80, -128): in a deeper world the ore is there already
		int start = Math.min(VANILLA_BOTTOM, min);
		if(start <= bottom) {
			return null;
		}
		placement.set(at, HeightRangePlacement.uniform(VerticalAnchor.absolute(bottom), VerticalAnchor.absolute(start - 1)));
		return new Deep(List.copyOf(placement), (start - bottom) / (float) (max - min + 1));
	}

	private static int[] sample(HeightProvider height, WorldGenerationContext context) {
		RandomSource random = RandomSource.create(0L);
		int[] heights = new int[SAMPLES];
		for(int i = 0; i < SAMPLES; i++) {
			heights[i] = height.sample(random, context);
		}
		return heights;
	}

	/** For the tests: the ores placed deeper and how many times */
	public Map<PlacedFeature, Float> times() {
		Map<PlacedFeature, Float> times = new IdentityHashMap<>();
		this.ores.forEach((feature, deep) -> times.put(feature, deep.times));
		return times;
	}
}
