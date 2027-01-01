package raccoonman.reterraforged.server;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.MinecraftServer;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;

/**
 * "/reterraforged info": the world's block of the log in the chat, for an operator writing a bug report. Not "rtf", the
 * self tests' command (registered only with -Drtf.selftest=true). Shows the seed: level 2 has /seed anyway.
 * A player gets a button that copies the report with every setting that differs, not only the first of them.
 */
public final class RTFInfoCommand {

	private static final int MAX_COPIED = 20000;
	private static final int DEFAULT_RADIUS = 10000, MAX_RADIUS = 50000, MAX_SECONDS = 30;
	private static final AtomicBoolean SEARCHING = new AtomicBoolean();

	private RTFInfoCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal(RTFCommon.MOD_ID).requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(Commands.literal("info").executes((ctx) -> {
			WorldInfo info = WorldInfo.current();
			if (info == null) {
				ctx.getSource().sendFailure(Component.literal(WorldInfo.LOG_PREFIX + "no details: the overworld has not loaded"));
				return 0;
			}
			// one message: the lines stay together in the chat and in the server's log
			if (ctx.getSource().isPlayer()) {
				ctx.getSource().sendSuccess(() -> Component.literal(String.join("\n", info.chatLines()) + "\n").append(copyButton(String.join("\n", info.report()))), false);
			} else {
				// nothing to click in a console: all of it
				ctx.getSource().sendSuccess(() -> Component.literal(String.join("\n", info.report())), false);
			}
			return 1;
		})).then(Commands.literal("locate").then(Commands.argument("place", StringArgument.word()).suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> {
			for (PlaceFinder.Kind kind : PlaceFinder.Kind.values()) {
				if (kind.id.startsWith(builder.getRemainingLowerCase())) {
					builder.suggest(kind.id);
				}
			}
			return builder.buildFuture();
		})).executes((ctx) -> locate(ctx.getSource(), StringArgument.getString(ctx, "place"), DEFAULT_RADIUS)).then(Commands.argument("radius", IntegerArgument.integer(100, MAX_RADIUS)).executes((ctx) -> locate(ctx.getSource(), StringArgument.getString(ctx, "place"), IntegerArgument.getInteger(ctx, "radius")))))));
	}

	// "/reterraforged locate <place> [radius]": the nearest of the mod's own landmarks (PlaceFinder). On a thread of its own, one
	// search at a time: the server goes on, and no chunk is made
	private static int locate(CommandSourceStack source, String name, int radius) {
		PlaceFinder.Kind kind = PlaceFinder.Kind.of(name);
		if (kind == null) {
			source.sendFailure(Component.literal("No such place: " + name + ". Known: " + Arrays.stream(PlaceFinder.Kind.values()).map((k) -> k.id).collect(Collectors.joining(", "))));
			return 0;
		}
		if (!((Object) source.getLevel().getChunkSource().randomState() instanceof RTFRandomState state) || state.generatorContext() == null) {
			source.sendFailure(Component.literal("This dimension is not a ReTerraForged world"));
			return 0;
		}
		GeneratorContext context = state.generatorContext();
		if (!PlaceFinder.exists(context, kind)) {
			source.sendFailure(Component.literal("This world has none: its preset's " + kind.setting + " is 0"));
			return 0;
		}
		if (!SEARCHING.compareAndSet(false, true)) {
			source.sendFailure(Component.literal("Still searching for the last place"));
			return 0;
		}
		MinecraftServer server = source.getServer();
		BlockPos from = BlockPos.containing(source.getPosition());
		long end = System.nanoTime() + MAX_SECONDS * 1_000_000_000L;
		Thread thread = new Thread(() -> {
			Component answer = null;
			boolean found = false;
			try {
				PlaceFinder.Place place = PlaceFinder.find(context, kind, from.getX(), from.getZ(), radius, () -> server.isStopped() || !server.isRunning() || System.nanoTime() > end);
				found = place != null;
				answer = found ? Component.literal("The nearest " + kind.title + " is at ").append(teleportButton(place)).append(" (" + Math.round(place.distance(from.getX(), from.getZ())) + " blocks away)")
					: Component.literal("No " + kind.title + " within " + radius + " blocks" + (System.nanoTime() > end ? " (stopped after " + MAX_SECONDS + " seconds)" : ""));
			} catch (RuntimeException | LinkageError e) {
				RTFCommon.LOGGER.error("The search for a {} stopped", kind.title, e);
				answer = Component.literal("The search stopped, see the log");
			} finally {
				SEARCHING.set(false);
			}
			Component message = answer;
			boolean success = found;
			if (server.isRunning()) {
				server.execute(() -> {
					if (success) {
						source.sendSuccess(() -> message, false);
					} else {
						source.sendFailure(message);
					}
				});
			}
		}, "ReTerraForged place finder");
		thread.setDaemon(true);
		thread.setPriority(Thread.MIN_PRIORITY);
		thread.start();
		return 1;
	}

	// as /locate shows it
	private static Component teleportButton(PlaceFinder.Place place) {
		String at = place.x() + " " + place.y() + " " + place.z();
		return ComponentUtils.wrapInSquareBrackets(Component.translatable("chat.coordinates", place.x(), place.y(), place.z())).withStyle((style) -> style.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent.SuggestCommand("/tp @s " + at)));
	}

	// the game's own words, in the player's language also without the mod's language files
	private static Component copyButton(String report) {
		// a text in a packet has 65535 bytes at most
		String text = report.length() > MAX_COPIED ? report.substring(0, MAX_COPIED) + "\n..." : report;
		return ComponentUtils.wrapInSquareBrackets(Component.translatable("chat.copy.click")).withStyle((style) -> style.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent.CopyToClipboard(text)));
	}
}
