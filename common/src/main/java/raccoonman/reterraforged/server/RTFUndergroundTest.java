package raccoonman.reterraforged.server;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import javax.imageio.ImageIO;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.underground.Caverns;
import raccoonman.reterraforged.world.worldgen.underground.ChunkVoids;
import raccoonman.reterraforged.world.worldgen.underground.Column;

/**
 * "rtf places underground_river|great_cavern|lava_tunnel": the chunks around the nearest one built: whether its water or lava lies
 * still (nothing beside or under it is empty), whether rock or other water is left in it, and two cuts through it
 * (rtf-place-<kind>.png: from above and from the side).
 */
final class RTFUndergroundTest {
	private static final int CHUNKS = 7, SCALE = 4;
	private static final int[][] SIDES = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 0, 1 }, { 0, 0, -1 }, { 0, -1, 0 } };

	private RTFUndergroundTest() {
	}

	static String run(MinecraftServer server, ServerLevel level, GeneratorContext ctx, String kind, PlaceFinder.Place place) throws java.io.IOException {
		int cx0 = (place.x() >> 4) - CHUNKS / 2, cz0 = (place.z() >> 4) - CHUNKS / 2;
		for (int i = -1; i <= CHUNKS; i++) for (int j = -1; j <= CHUNKS; j++) level.getChunk(cx0 + i, cz0 + j, ChunkStatus.FULL, true);
		// what was poured may flow for a while, were it open
		int fluids = 0, leaks = 0, rock = 0, foreign = 0, air = 0, flowing = 0, lights = 0, columns = 0, opens = 0;
		Map<String, Integer> walls = new TreeMap<>(), inside = new TreeMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < CHUNKS; i++) for (int j = 0; j < CHUNKS; j++) {
			ChunkAccess chunk = level.getChunk(cx0 + i, cz0 + j);
			ChunkVoids voids = ctx.underground.at(ctx, cx0 + i, cz0 + j);
			for (ChunkVoids.Layer layer : voids.layers) for (int k = 0; k < 256; k++) {
				int a = k & 15, b = k >> 4, x = (cx0 + i << 4) + a, z = (cz0 + j << 4) + b, at = ChunkVoids.index(a, b);
				if (layer.high[at] < layer.low[at]) continue;
				columns++;
				if (layer.open[at]) opens++;
				walls.merge(name(chunk.getBlockState(pos.set(x, layer.low[at] - 1, z))), 1, Integer::sum);
				for (int y = layer.low[at]; y <= layer.high[at]; y++) {
					BlockState state = chunk.getBlockState(pos.set(x, y, z));
					FluidState fluid = state.getFluidState();
					if (state.getLightEmission() > 0) lights++;
					if (y > layer.level[at]) {
						if (!fluid.isEmpty()) foreign++;
						else if (state.isAir()) air++;
						else inside.merge(name(state), 1, Integer::sum);
						if (state.canOcclude()) rock++;
						continue;
					}
					if (fluid.isEmpty()) {
						rock++;
						inside.merge(name(state), 1, Integer::sum);
						continue;
					}
					fluids++;
					if (!fluid.isSource()) flowing++;
					for (int[] side : SIDES) {
						if (!level.getBlockState(pos.set(x + side[0], y + side[1], z + side[2])).isAir()) continue;
						if (++leaks < 8) RTFCommon.LOGGER.info("[RTF places] open side of {} at {} {} {}, to {}", name(state), x, y, z, pos.toShortString());
					}
				}
			}
		}
		image(server, level, kind, place, cx0 << 4, cz0 << 4);
		// a structure's rock may stand in it
		boolean bad = leaks > 0 || flowing > 0 || rock * 20 > fluids + air || foreign * 50 > air;
		return String.format(Locale.ROOT, "[RTF places] %s %s at %d %d %d: %d columns (%d open to the sky), %d fluid, %d flowing, %d open sides, %d air, %d rock in it, %d foreign fluid, %d lights; floor %s; in it %s", kind, bad ? "FAIL" : "ok", place.x(), place.y(), place.z(), columns, opens, fluids, flowing, leaks, air, rock, foreign, lights, walls, inside);
	}

	/** "rtf places underground": a map of them all around the spawn, and what the caves near the ground are like there */
	static String survey(MinecraftServer server, ServerLevel level, GeneratorContext ctx) throws java.io.IOException {
		int size = 1024, step = 6, land = 0, river = 0, lava = 0, halls = 0;
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
		Cell cell = new Cell();
		Column column = new Column();
		for (int a = 0; a < size; a++) for (int b = 0; b < size; b++) {
			int x = (a - size / 2) * step, z = (b - size / 2) * step;
			ctx.generator.getHeightmap().applyGroundColumn(cell.reset(), x, z);
			boolean wet = cell.height <= ctx.levels.water;
			int color = wet ? 0x203050 : 0x303030 + 0x010101 * Math.min(150, (int) ((cell.height - ctx.levels.water) / ctx.levels.unit));
			if (!wet) land++;
			if (ctx.underground != null) {
				if (ctx.underground.lavaTunnels != null && ctx.underground.lavaTunnels.column(column, cell, x, z)) {
					lava++;
					color = 0xFF6000;
				}
				if (ctx.underground.rivers != null && ctx.underground.rivers.column(column, cell, x, z)) {
					river++;
					color = column.open ? 0x60FFFF : 0x3080FF;
				}
			}
			image.setRGB(a, b, color);
		}
		if (ctx.underground != null && ctx.underground.caverns != null) {
			List<Caverns.Cavern> found = new ArrayList<>();
			int far = size / 2 * step;
			ctx.underground.caverns.around(ctx.generator.getHeightmap(), -far, -far, far, far, found);
			halls = found.size();
			for (Caverns.Cavern hall : found) for (int i = 0; i < 60; i++) {
				int a = Math.round((hall.x() + hall.radius() * (float) Math.cos(i * Math.PI / 30)) / step) + size / 2, b = Math.round((hall.z() + hall.radius() * (float) Math.sin(i * Math.PI / 30)) / step) + size / 2;
				if (a >= 0 && b >= 0 && a < size && b < size) image.setRGB(a, b, 0xFF60FF);
			}
		}
		ImageIO.write(image, "png", RTFSurfaceMap.outputFile(server, "rtf-place-", "underground", ".png").toFile());
		// chunks in several lands: the holes in the ground and what the caves under it are of
		int holes = 0, columns = 0, caves = 0;
		Map<String, Integer> rock = new TreeMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < 100; i++) {
			int cx = (i % 10 - 5) * 41, cz = (i / 10 - 5) * 41;
			ctx.generator.getHeightmap().applyGroundColumn(cell.reset(), (cx << 4) + 8, (cz << 4) + 8);
			if (cell.height <= ctx.levels.water(4)) continue;
			ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.FULL, true);
			for (int k = 0; k < 256; k++) {
				int x = (cx << 4) + (k & 15), z = (cz << 4) + (k >> 4);
				ctx.lookup.applyCell(cell.reset(), x, z, true, false);
				int ground = ctx.levels.scale(cell.height);
				columns++;
				boolean hole = false;
				for (int y = ground - 1; y > ground - 60; y--) {
					boolean empty = chunk.getBlockState(pos.set(x, y, z)).isAir();
					hole |= empty && y > ground - 9;
					if (empty && y < ground - 6) {
						caves++;
						BlockState under = chunk.getBlockState(pos.set(x, y - 1, z));
						if (!under.isAir()) rock.merge(name(under), 1, Integer::sum);
					}
				}
				if (hole) holes++;
			}
		}
		return String.format(Locale.ROOT, "[RTF places] underground ok %d km2 of land: %.2f%% over a river, %.2f%% of all over lava, %d halls; of %d columns of land %d have a cave in the 8 blocks under the ground, %d blocks of caves down to 60, their floors %s", Math.round(land * step * step * 1.0E-6), 100.0 * river / Math.max(1, land), 100.0 * lava / size / size, halls, columns, holes, caves, rock);
	}

	private static String name(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	// left: the level a block over the floor, right: from the side through the place
	private static void image(MinecraftServer server, ServerLevel level, String kind, PlaceFinder.Place place, int minX, int minZ) throws java.io.IOException {
		int size = CHUNKS * 16, height = 128, bottom = Math.max(place.y() - 56, level.dimensionType().minY());
		BufferedImage image = new BufferedImage((size * 3 + 8) * SCALE, height * SCALE, BufferedImage.TYPE_INT_RGB);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int view = 0; view < 3; view++) for (int a = 0; a < size; a++) for (int b = 0; b < (view == 0 ? size : height); b++) {
			if (view == 0) pos.set(minX + a, place.y(), minZ + b);
			else if (view == 1) pos.set(minX + a, bottom + height - 1 - b, place.z());
			else pos.set(place.x(), bottom + height - 1 - b, minZ + a);
			BlockState state = level.getBlockState(pos);
			int color = state.isAir() ? 0xE8F0FF : state.is(Blocks.LAVA) ? 0xFF7000 : !state.getFluidState().isEmpty() ? 0x3060E0 : state.getBlock().defaultMapColor().col;
			for (int i = 0; i < SCALE * SCALE; i++) image.setRGB((view * (size + 4) + a) * SCALE + i % SCALE, b * SCALE + i / SCALE, color);
		}
		ImageIO.write(image, "png", RTFSurfaceMap.outputFile(server, "rtf-place-", kind, ".png").toFile());
	}
}
