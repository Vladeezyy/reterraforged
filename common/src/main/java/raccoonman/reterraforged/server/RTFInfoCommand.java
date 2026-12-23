package raccoonman.reterraforged.server;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import raccoonman.reterraforged.RTFCommon;

/**
 * "/reterraforged info": the world's block of the log in the chat, for an operator writing a bug report. Not "rtf", the
 * self tests' command (registered only with -Drtf.selftest=true). Shows the seed: level 2 has /seed anyway.
 * A player gets a button that copies the report with every setting that differs, not only the first of them.
 */
public final class RTFInfoCommand {

	private static final int MAX_COPIED = 20000;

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
		})));
	}

	// the game's own words, in the player's language also without the mod's language files
	private static Component copyButton(String report) {
		// a text in a packet has 65535 bytes at most
		String text = report.length() > MAX_COPIED ? report.substring(0, MAX_COPIED) + "\n..." : report;
		return ComponentUtils.wrapInSquareBrackets(Component.translatable("chat.copy.click")).withStyle((style) -> style.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent.CopyToClipboard(text)));
	}
}
