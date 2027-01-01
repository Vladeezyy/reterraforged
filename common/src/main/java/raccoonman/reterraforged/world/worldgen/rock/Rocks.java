package raccoonman.reterraforged.world.worldgen.rock;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;

/** The rocks and cliffs of a world: what the preset has on, null what it has off. */
public record Rocks(@Nullable RockFormations formations, @Nullable TiltedStrata tiltedStrata, @Nullable UndercutCliffs undercutCliffs) {

	/** Null: none of them */
	@Nullable
	public static Rocks make(Levels levels, int seed, MiscellaneousSettings settings, float inland) {
		Rocks rocks = new Rocks(RockFormations.make(levels, seed, settings), TiltedStrata.make(levels, seed, settings.tiltedStrata), UndercutCliffs.make(seed, settings.undercutCliffs, inland));
		return rocks.formations == null && rocks.tiltedStrata == null && rocks.undercutCliffs == null ? null : rocks;
	}
}
