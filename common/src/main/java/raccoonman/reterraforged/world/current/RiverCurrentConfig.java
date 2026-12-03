package raccoonman.reterraforged.world.current;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.platform.ConfigUtil;
import raccoonman.reterraforged.platform.ModLoaderUtil;

/**
 * config/reterraforged/rivers.conf: riverCurrent=auto|on|off. auto (the default): the rivers flow only with Streams
 * Reflowing installed, which makes the streams flow but leaves ReTerraForged's rivers still (#47); without it rivers
 * stay still water as in vanilla. Read once, on the first world the server opens.
 */
public final class RiverCurrentConfig {
	private static final String STREAMS = "streamsreflowing";
	private static volatile Boolean enabled;

	private RiverCurrentConfig() {
	}

	public static boolean enabled() {
		Boolean value = enabled;
		if (value == null) {
			enabled = value = read(ConfigUtil.rtf("rivers.conf"));
		}
		return value;
	}

	private static boolean read(Path path) {
		String mode = "auto";
		if (Files.exists(path)) {
			try (BufferedReader reader = Files.newBufferedReader(path)) {
				Properties props = new Properties();
				props.load(reader);
				mode = props.getProperty("riverCurrent", mode).trim().toLowerCase(Locale.ROOT);
			} catch (IOException | IllegalArgumentException e) {
				RTFCommon.LOGGER.error("Could not read {}, the river current is on auto", path, e);
			}
		} else {
			try {
				Files.createDirectories(path.getParent());
				Files.writeString(path, """
					# ReTerraForged rivers
					# riverCurrent: auto, on or off. With a current, the water of ReTerraForged's rivers pushes items, boats,
					#   mobs and players downstream towards the river's mouth, and is drawn as flowing water. auto (the
					#   default): only with Streams Reflowing installed, which makes its own streams flow. A server's own
					#   setting decides it for everyone on it.
					riverCurrent=auto
					""");
			} catch (IOException e) {
				RTFCommon.LOGGER.error("Could not write {}", path, e);
			}
		}
		boolean on = switch (mode) {
			case "on", "true" -> true;
			case "off", "false" -> false;
			default -> ModLoaderUtil.isLoaded(STREAMS);
		};
		RTFCommon.LOGGER.info("River current: {} ({})", on ? "on" : "off", mode);
		return on;
	}
}
