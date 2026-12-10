package com.serilum.collective.cmds;

import com.mojang.brigadier.CommandDispatcher;
import com.serilum.collective.features.PlayerHeadCacheFeature;
import com.serilum.collective.functions.MessageFunctions;
import com.serilum.collective.util.CollectiveReference;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Player;

public class CommandCollective {
	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("collective")
			.executes((command) -> {
				return showCommandHelp(command.getSource());
			})
			.then(Commands.literal("help")
			.executes((command) -> {
				return showCommandHelp(command.getSource());
			}))

			.then(CommandCollectiveConfig.getCommand())

			.then(Commands.literal("reset")
			.then(Commands.literal("headcache")
			.executes((command) -> {
				CommandSourceStack source = command.getSource();
				Player player = source.getPlayer();
				if (player == null) {
					MessageFunctions.sendTranslatableMessage(source, "collective.shared.message.playeronly", ChatFormatting.RED);
					return 0;
				}

				if (PlayerHeadCacheFeature.resetPlayerHeadCache()) {
					MessageFunctions.sendTranslatableMessage(player, "collective.collective.message.headcachereset", ChatFormatting.DARK_GREEN);
				}

				return 1;
			})))
		);
	}

	private static int showCommandHelp(CommandSourceStack source) {
		if (source.permissions().hasPermission(Permissions.COMMANDS_ADMIN)) {
			MessageFunctions.sendTranslatableMessage(source, "collective.shared.message.adminusage", true, ChatFormatting.GOLD, CollectiveReference.NAME);
			MessageFunctions.sendMessage(source, " /collective reset headcache", ChatFormatting.DARK_GREEN);
			MessageFunctions.sendTranslatableMessage(source, "     ", "collective.collective.message.headcachehelp", ChatFormatting.GRAY);
			MessageFunctions.sendMessage(source, " /collective config <modid>", ChatFormatting.DARK_GREEN);
			MessageFunctions.sendTranslatableMessage(source, "     ", "collective.collective.message.confighelp", ChatFormatting.GRAY);
		}
		return 1;
	}
}
