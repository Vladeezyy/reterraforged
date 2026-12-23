package raccoonman.reterraforged.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.DeepOres;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;

/**
 * "rtf ores" (with -Drtf.selftest=true; tools/servertest.sh ORES=1 with a preset deeper than 64 and
 * world().properties.oresFollowDepth=true): the ores DeepOres places below y -64, counted in 12 x 12 chunks there and
 * from y -64 to 0, in blocks per chunk and 64 blocks of height. One that has none below fails the test.
 */
public final class RTFOreTest {
	private static final int CHUNKS = 12, FIRST = 700;

	private RTFOreTest() {
	}

	public static String run(MinecraftServer server) {
		ServerLevel level = server.overworld();
		int bottom = level.getMinBuildHeight();
		if (bottom >= -64 || !((Object) level.getChunkSource().randomState() instanceof RTFRandomState state) || state.preset() == null) {
			return log("[RTF ores] FAIL the world has a preset and a bottom below -64");
		}
		Map<Block, int[]> counts = new TreeMap<>((a, b) -> BuiltInRegistries.BLOCK.getKey(a).compareTo(BuiltInRegistries.BLOCK.getKey(b)));
		List<String> features = new ArrayList<>();
		DeepOres ores = state.deepOres(level, level.getChunkSource().getGenerator());
		ores.times().forEach((feature, times) -> {
			String name = String.valueOf(feature.feature().unwrapKey().map((key) -> key.location().toString()).orElse("?"));
			features.add(String.format(Locale.ROOT, "%s x%.2f", name, times));
			if (feature.feature().value().config() instanceof OreConfiguration ore) {
				ore.targetStates.forEach((target) -> counts.put(target.state.getBlock(), new int[2]));
			}
		});
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int cx = FIRST; cx < FIRST + CHUNKS; cx++) for (int cz = FIRST; cz < FIRST + CHUNKS; cz++) {
			ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.FULL, true);
			for (int y = bottom; y < 0; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
				int[] count = counts.get(chunk.getBlockState(pos.set(x, y, z)).getBlock());
				if (count != null) {
					count[y < -64 ? 0 : 1]++;
				}
			}
		}
		features.sort(null);
		log("[RTF ores] placed below -64: " + String.join(", ", features));
		boolean on = state.preset().world().properties.oresFollowDepth;
		List<String> none = new ArrayList<>();
		counts.forEach((block, count) -> {
			String name = BuiltInRegistries.BLOCK.getKey(block).toString();
			log(String.format(Locale.ROOT, "[RTF ores] %s: %.2f below -64, %.2f from -64 to 0", name, count[0] * 64.0 / (-64 - bottom) / (CHUNKS * CHUNKS), count[1] / (double) (CHUNKS * CHUNKS)));
			// an ore's stone kind has nothing below the deepslate level
			if (count[0] == 0 && count[1] > 200) {
				none.add(name);
			}
		});
		return log("[RTF ores] " + (!on ? "OFF " : none.isEmpty() && !counts.isEmpty() ? "PASS " : "FAIL ") + features.size() + " ores, none below -64: " + none);
	}

	private static String log(String line) {
		RTFCommon.LOGGER.info(line);
		return line;
	}
}
