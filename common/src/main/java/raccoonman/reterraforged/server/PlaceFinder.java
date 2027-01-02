package raccoonman.reterraforged.server;

import java.util.Locale;
import java.util.function.BooleanSupplier;

import org.jetbrains.annotations.Nullable;

import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.rock.RockFormations;
import raccoonman.reterraforged.world.worldgen.rock.RockShape;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Oases;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.RiverRouter;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;

/**
 * Where the nearest of the mod's own landmarks is, from the generator alone: no chunk is made or read, so it may run on any
 * thread ("/reterraforged locate").
 */
public final class PlaceFinder {
	public enum Kind {
		VOLCANO("volcano", "volcano", "Volcano weight"),
		CALDERA_LAKE("caldera_lake", "caldera lake", "Caldera Lakes"),
		LAVA_FLOW("lava_flow", "lava flow", "Lava Flows"),
		BASALT_COLUMNS("basalt_columns", "field of basalt columns", "Basalt Columns"),
		PLATEAU("plateau", "plateau", "Plateau weight"),
		CANYON("canyon", "canyon", "River Canyons"),
		DELTA("delta", "river delta", "Delta Chance"),
		FJORD("fjord", "fjord", "Fjords"),
		ATOLL("atoll", "atoll", "Atolls"),
		OASIS("oasis", "oasis", "Oases"),
		LAND_ARCH("land_arch", "land arch", "Land Arches"),
		JUNGLE_PILLARS("jungle_pillars", "group of jungle pillars", "Jungle Pillars"),
		ROCK_SPIRES("rock_spires", "group of rock spires", "Rock Spires"),
		MUSHROOM_ROCKS("mushroom_rocks", "group of mushroom rocks", "Mushroom Rocks"),
		TILTED_STRATA("tilted_strata", "field of tilted strata", "Tilted Strata"),
		UNDERCUT_CLIFF("undercut_cliff", "undercut cliff", "Undercut Cliffs"),
		WATERFALL("waterfall", "canyon waterfall", "Canyon Waterfalls"),
		HOT_SPRINGS("hot_springs", "field of hot springs", "Hot Springs"),
		LARGE_LAKE("large_lake", "large lake", "Large Lakes"),
		ICE_SPIRES("ice_spires", "group of ice spires", "Ice Spires"),
		FAR_ISLAND("far_island", "far island", "Far Islands"),
		UNDERGROUND_RIVER("underground_river", "underground river", "Underground Rivers"),
		GREAT_CAVERN("great_cavern", "great cavern", "Great Caverns"),
		LAVA_TUNNEL("lava_tunnel", "lava tunnel", "Lava Tunnels"),
		SKY_ISLAND("sky_island", "sky island", "Sky Islands");

		public final String id;
		public final String title;
		// the setting that is at 0 when there are none
		public final String setting;

		Kind(String id, String title, String setting) {
			this.id = id;
			this.title = title;
			this.setting = setting;
		}

		@Nullable
		public static Kind of(String id) {
			for (Kind kind : values()) {
				if (kind.id.equals(id.toLowerCase(Locale.ROOT))) {
					return kind;
				}
			}
			return null;
		}
	}

	/** y: the first free block above the ground or the water */
	public record Place(int x, int y, int z) {
		public double distance(int fromX, int fromZ) {
			return Math.hypot(this.x - fromX, this.z - fromZ);
		}
	}

	private interface Test {
		boolean at(Cell cell, int x, int z);
	}

	private PlaceFinder() {
	}

	/** Whether the world's preset can have any */
	public static boolean exists(GeneratorContext ctx, Kind kind) {
		var preset = ctx.preset;
		var misc = preset.miscellaneous();
		return switch (kind) {
			case VOLCANO -> preset.terrain().volcano.weight > 0.0F;
			case CALDERA_LAKE -> misc.calderaLakes > 0.0F && preset.terrain().volcano.weight > 0.0F;
			case LAVA_FLOW -> misc.lavaFlows > 0.0F && preset.terrain().volcano.weight > 0.0F;
			case BASALT_COLUMNS -> misc.basaltColumns > 0.0F;
			case PLATEAU -> preset.terrain().plateau.weight > 0.0F;
			case CANYON -> preset.rivers().course.canyons > 0.0F;
			case DELTA -> preset.rivers().deltas.chance > 0.0F;
			case FJORD -> misc.fjords > 0.0F;
			case ATOLL -> misc.atolls > 0.0F;
			case OASIS -> misc.oases > 0.0F;
			case LAND_ARCH -> misc.landArches > 0.0F;
			case JUNGLE_PILLARS -> misc.junglePillars > 0.0F;
			case ROCK_SPIRES -> misc.rockSpires > 0.0F;
			case MUSHROOM_ROCKS -> misc.mushroomRocks > 0.0F;
			case TILTED_STRATA -> misc.tiltedStrata > 0.0F;
			case UNDERCUT_CLIFF -> misc.undercutCliffs > 0.0F;
			case WATERFALL -> misc.canyonWaterfalls > 0.0F;
			case HOT_SPRINGS -> misc.hotSprings > 0.0F && preset.terrain().volcano.weight > 0.0F;
			case LARGE_LAKE -> misc.largeLakes > 0.0F;
			case ICE_SPIRES -> misc.iceSpires > 0.0F;
			case FAR_ISLAND -> misc.farIslands > 0.0F;
			case UNDERGROUND_RIVER -> ctx.underground != null && ctx.underground.rivers != null;
			case GREAT_CAVERN -> ctx.underground != null && ctx.underground.caverns != null;
			case SKY_ISLAND -> ctx.skyIslands != null;
			case LAVA_TUNNEL -> ctx.underground != null && ctx.underground.lavaTunnels != null;
		};
	}

	/** Null: none within the radius, or it was stopped before it found one */
	@Nullable
	public static Place find(GeneratorContext ctx, Kind kind, int x, int z, int radius, BooleanSupplier stopped) {
		Heightmap heightmap = ctx.generator.getHeightmap();
		switch (kind) {
			case VOLCANO:
				return scan(ctx, x, z, radius, 96, stopped, (cell, px, pz) -> {
					heightmap.applyGround(cell.reset(), px, pz);
					return cell.terrain == TerrainType.VOLCANO_CONE || cell.terrain == TerrainType.VOLCANO_CRATER || cell.terrain == TerrainType.VOLCANO_PIPE || cell.terrain == TerrainType.VOLCANO_SHORE;
				});
			case CALDERA_LAKE:
			case LAVA_FLOW: {
				var volcano = heightmap.volcanoes() == null ? null : heightmap.volcanoes().nearest(heightmap, x, z, radius, kind == Kind.CALDERA_LAKE, stopped);
				if (volcano == null) {
					return null;
				}
				if (volcano.caldera() != null) {
					return new Place(Math.round(volcano.x()), volcano.caldera().level() + 1, Math.round(volcano.z()));
				}
				// beside the flow, not in the lava
				float[] points = volcano.flows()[0].points();
				int at = points.length / 4 / 4 * 4;
				float dx = points[at + 4] - points[at], dz = points[at + 5] - points[at + 1], length = Math.max(0.01F, (float) Math.hypot(dx, dz)), off = points[at + 3] + 5.0F;
				return at(ctx, Math.round(points[at] - dz / length * off), Math.round(points[at + 1] + dx / length * off));
			}
			case BASALT_COLUMNS: {
				var field = heightmap.basaltColumns() == null ? null : heightmap.basaltColumns().nearest(heightmap, x, z, radius, stopped);
				return field == null ? null : new Place(field.x(), at(ctx, field.x(), field.z()).y + Math.round(field.lift()) + 2, field.z());
			}
			case PLATEAU:
				return scan(ctx, x, z, radius, 96, stopped, (cell, px, pz) -> {
					heightmap.applyGround(cell.reset(), px, pz);
					return cell.terrain == TerrainType.PLATEAU && cell.height > ctx.levels.water(45);
				});
			case CANYON: {
				float wall = 20.0F * ctx.levels.unit;
				Cell beside = new Cell();
				return scan(ctx, x, z, radius, 96, stopped, (cell, px, pz) -> {
					heightmap.applyGround(cell.reset(), px, pz);
					return RiverRouter.isPlateau(cell.terrain) && cell.height > ctx.levels.water(18);
				}, 12, 4, (cell, px, pz) -> {
					heightmap.applyGround(cell.reset(), px, pz);
					if (!cell.terrain.isRiver()) {
						return false;
					}
					// walls on two sides across it
					float height = cell.height + wall;
					for (int i = 0; i < 4; i++) {
						int dx = i == 1 ? 0 : 26, dz = i == 0 ? 0 : i == 3 ? -26 : 26;
						heightmap.applyGround(beside.reset(), px + dx, pz + dz);
						if (beside.height > height) {
							heightmap.applyGround(beside.reset(), px - dx, pz - dz);
							if (beside.height > height) {
								return true;
							}
						}
					}
					return false;
				});
			}
			case DELTA:
				return scan(ctx, x, z, radius, 64, stopped, (cell, px, pz) -> {
					heightmap.applyGround(cell.reset(), px, pz);
					return cell.terrain == TerrainType.DELTA;
				});
			case FJORD:
				return heightmap.fjords() == null ? null : scan(ctx, x, z, radius, 48, stopped, (cell, px, pz) -> {
					if (!heightmap.fjords().near(px, pz, 0.0F)) {
						return false;
					}
					heightmap.applyGround(cell.reset(), px, pz);
					return cell.height < ctx.levels.water;
				});
			case ATOLL: {
				float[] atoll = heightmap.atolls() == null ? null : heightmap.atolls().nearestWithin(x, z, radius, stopped);
				return atoll == null ? null : at(ctx, Math.round(atoll[0]), Math.round(atoll[1]));
			}
			case LAND_ARCH:
				return formation(ctx, RockFormations.Kind.ARCH, x, z, radius, stopped);
			case JUNGLE_PILLARS:
				return formation(ctx, RockFormations.Kind.PILLARS, x, z, radius, stopped);
			case ROCK_SPIRES:
				return formation(ctx, RockFormations.Kind.SPIRES, x, z, radius, stopped);
			case MUSHROOM_ROCKS:
				return formation(ctx, RockFormations.Kind.MUSHROOMS, x, z, radius, stopped);
			case ICE_SPIRES:
				return formation(ctx, RockFormations.Kind.ICE, x, z, radius, stopped);
			case WATERFALL: {
				var falls = heightmap.waters() == null ? null : heightmap.waters().waterfalls();
				var fall = falls == null ? null : falls.nearest(heightmap, x, z, radius, stopped, (each) -> !each.stream(ctx).isEmpty());
				if (fall == null) {
					return null;
				}
				// on the wall beside the top of the highest step
				int[] place = fall.stream(ctx).place(Math.max(0, fall.stream(ctx).step - 6), 7.0F);
				return at(ctx, place[0], place[1]);
			}
			case HOT_SPRINGS: {
				var springs = heightmap.waters() == null ? null : heightmap.waters().hotSprings();
				var field = springs == null ? null : springs.nearest(heightmap, x, z, radius, stopped, (each) -> each.pools(ctx).length > 0);
				if (field == null) {
					return null;
				}
				var pool = field.pools(ctx)[0];
				return at(ctx, pool.x() + Math.round(pool.radius()) + 5, pool.z());
			}
			case LARGE_LAKE: {
				var lake = heightmap.largeLakes() == null ? null : heightmap.largeLakes().nearest(heightmap, x, z, radius, stopped);
				return lake == null ? null : at(ctx, Math.round(lake.x()), Math.round(lake.z()));
			}
			case FAR_ISLAND: {
				var island = heightmap.farIslands() == null ? null : heightmap.farIslands().nearest(x, z, radius, null, stopped);
				return island == null ? null : at(ctx, Math.round(island.x()), Math.round(island.z()));
			}
			case UNDERGROUND_RIVER:
			case LAVA_TUNNEL: {
				var tunnels = ctx.underground == null ? null : kind == Kind.LAVA_TUNNEL ? ctx.underground.lavaTunnels : ctx.underground.rivers;
				int[] place = tunnels == null ? null : tunnels.nearest(ctx, x, z, radius, stopped);
				return place == null ? null : new Place(place[0], place[1], place[2]);
			}
			case SKY_ISLAND: {
				var group = ctx.skyIslands == null ? null : ctx.skyIslands.nearest(heightmap, x, z, radius, stopped, (each) -> true);
				if (group == null) {
					return null;
				}
				int[] place = group.place();
				return new Place(place[0], place[1], place[2]);
			}
			case GREAT_CAVERN: {
				var caverns = ctx.underground == null ? null : ctx.underground.caverns;
				var cavern = caverns == null ? null : caverns.nearest(heightmap, x, z, radius, stopped, (each) -> true);
				if (cavern == null) {
					return null;
				}
				int[] place = cavern.place();
				return new Place(place[0], place[1], place[2]);
			}
			case TILTED_STRATA: {
				var strata = heightmap.rocks() == null ? null : heightmap.rocks().tiltedStrata();
				var field = strata == null ? null : strata.nearest(heightmap, x, z, radius, stopped);
				if (field == null) {
					return null;
				}
				Place place = at(ctx, field.x(), field.z());
				return new Place(place.x, place.y + Math.round(field.height()) + 1, place.z);
			}
			case UNDERCUT_CLIFF: {
				var cliffs = heightmap.rocks() == null ? null : heightmap.rocks().undercutCliffs();
				return cliffs == null ? null : scan(ctx, x, z, radius, 48, stopped, (cell, px, pz) -> {
					heightmap.applyGround(cell.reset(), px, pz);
					return Math.abs(cell.height - ctx.levels.water) < 14.0F * ctx.levels.unit && cell.continentEdge < ctx.preset.world().controlPoints.inland && cliffs.strength(px, pz) > 0.8F;
				}, 6, 4, (cell, px, pz) -> {
					heightmap.applyGround(cell.reset(), px, pz);
					if (cell.height >= ctx.levels.water || cell.terrain.isRiver() || cell.terrain.isLake()) {
						return false;
					}
					// in the water right at the foot of a high wall
					for (int i = 0; i < 4; i++) {
						heightmap.applyGround(cell.reset(), px + (i < 2 ? i * 16 - 8 : 0), pz + (i < 2 ? 0 : i * 16 - 40));
						if (cell.height > ctx.levels.water(16) && !cell.terrain.isRiver()) {
							return true;
						}
					}
					return false;
				});
			}
			default: {
				if (heightmap.oases() == null) {
					return null;
				}
				// ring by ring: each square looks for its oasis once
				Oases.Oasis best = null;
				double nearest = radius;
				for (int ring = 0; ring <= radius / Oases.CELL + 1 && (ring - 1) * Oases.CELL <= nearest && !stopped.getAsBoolean(); ring++) {
					for (int j = -ring; j <= ring; j++) for (int i = -ring; i <= ring; i += Math.abs(j) == ring ? 1 : Math.max(1, 2 * ring)) {
						Oases.Oasis oasis = heightmap.oases().at(heightmap, x + i * Oases.CELL, z + j * Oases.CELL);
						if (oasis != null && Math.hypot(oasis.x() - x, oasis.z() - z) < nearest) {
							nearest = Math.hypot(oasis.x() - x, oasis.z() - z);
							best = oasis;
						}
					}
				}
				return best == null ? null : new Place(best.x(), best.level() + 1, best.z());
			}
		}
	}

	// beside it: its middle may be solid rock
	@Nullable
	private static Place formation(GeneratorContext ctx, RockFormations.Kind kind, int x, int z, int radius, BooleanSupplier stopped) {
		Heightmap heightmap = ctx.generator.getHeightmap();
		var formations = heightmap.rocks() == null ? null : heightmap.rocks().formations();
		RockFormations.Site site = formations == null ? null : formations.nearest(heightmap, kind, x, z, radius, stopped);
		return site == null ? null : at(ctx, site.x + RockShape.REACH, site.z);
	}

	private static Place at(GeneratorContext ctx, int x, int z) {
		Cell cell = new Cell();
		ctx.generator.getHeightmap().applyGroundColumn(cell, x, z);
		return new Place(x, Math.max(ctx.levels.scale(cell.height), ctx.levels.waterY) + 1, z);
	}

	@Nullable
	private static Place scan(GeneratorContext ctx, int x, int z, int radius, int step, BooleanSupplier stopped, Test test) {
		return scan(ctx, x, z, radius, step, stopped, test, 0, 0, null);
	}

	// squares around the place, one ring after another; around a place that passes, closer ones are tried with the second test
	@Nullable
	private static Place scan(GeneratorContext ctx, int x, int z, int radius, int step, BooleanSupplier stopped, Test test, int closeStep, int close, @Nullable Test second) {
		Cell cell = new Cell();
		int[] best = null;
		double nearest = radius;
		for (int ring = 0; ring * step <= nearest; ring++) {
			for (int j = -ring; j <= ring; j++) {
				if (stopped.getAsBoolean()) {
					return null;
				}
				for (int i = -ring; i <= ring; i += Math.abs(j) == ring ? 1 : Math.max(1, 2 * ring)) {
					int px = x + i * step, pz = z + j * step;
					double distance = Math.hypot(px - x, pz - z);
					if (distance - (second == null ? 0 : step) >= nearest || !test.at(cell, px, pz)) {
						continue;
					}
					if (second == null) {
						nearest = distance;
						best = new int[] {px, pz};
						continue;
					}
					for (int b = -close; b < close; b++) for (int a = -close; a < close; a++) {
						double here = Math.hypot(px + a * closeStep - x, pz + b * closeStep - z);
						if (here < nearest && second.at(cell, px + a * closeStep, pz + b * closeStep)) {
							nearest = here;
							best = new int[] {px + a * closeStep, pz + b * closeStep};
						}
					}
				}
			}
		}
		return best == null ? null : at(ctx, best[0], best[1]);
	}
}
