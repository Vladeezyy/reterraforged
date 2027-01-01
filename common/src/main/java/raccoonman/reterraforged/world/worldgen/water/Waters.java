package raccoonman.reterraforged.world.worldgen.water;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.level.WorldGenLevel;
import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;

/** The waterfalls and the hot springs of a world: what the preset has on, null what it has off. */
public record Waters(@Nullable Waterfalls waterfalls, @Nullable HotSprings hotSprings) {

	/** Null: none of them */
	@Nullable
	public static Waters make(Levels levels, int seed, MiscellaneousSettings settings) {
		Waters waters = new Waters(Waterfalls.make(levels, seed, settings.canyonWaterfalls), HotSprings.make(levels, seed, settings.hotSprings));
		return waters.waterfalls == null && waters.hotSprings == null ? null : waters;
	}

	/** Whether a column has or will get water of a waterfall or a hot spring */
	public static boolean isWater(WorldGenLevel level, int x, int z) {
		GeneratorContext ctx = (Object) level.getLevel().getChunkSource().randomState() instanceof RTFRandomState random ? random.generatorContext() : null;
		Waters waters = ctx == null ? null : ctx.generator.getHeightmap().waters();
		return waters != null && waters.isWater(ctx, x, z);
	}

	public boolean isWater(GeneratorContext ctx, int x, int z) {
		List<Waterfalls.Fall> falls = new ArrayList<>();
		List<HotSprings.Field> fields = new ArrayList<>();
		if (this.waterfalls != null) {
			this.waterfalls.around(ctx.generator.getHeightmap(), x, z, x, z, falls);
		}
		if (this.hotSprings != null) {
			this.hotSprings.around(ctx.generator.getHeightmap(), x, z, x, z, fields);
		}
		return falls.stream().anyMatch((fall) -> !fall.stream(ctx).isEmpty() && fall.stream(ctx).at(x, z) != Waterfalls.NONE)
			|| fields.stream().anyMatch((field) -> Arrays.stream(field.pools(ctx)).anyMatch((pool) -> pool.fromWater(x, z) < 0.0F));
	}
}
