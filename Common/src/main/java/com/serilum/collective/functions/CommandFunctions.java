package com.serilum.collective.functions;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.BaseCommandBlock;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;

public class CommandFunctions {
	public static String getRawCommandOutput(ServerLevel serverLevel, @Nullable Vec3 vec, String command) {
		BaseCommandBlock commandBlock = new BaseCommandBlock() {
			public @NotNull Vec3 getPosition() {
				return Objects.requireNonNullElseGet(vec, () -> new Vec3(0, 0, 0));
			}

			@Override
			public void onUpdated(@NotNull ServerLevel serverLevel) {

			}

			@Override
			public @NotNull CommandSourceStack createCommandSourceStack(@NotNull ServerLevel serverLevel, @NotNull CommandSource commandSource) {
				return new CommandSourceStack(commandSource, getPosition(), Vec2.ZERO, serverLevel, PermissionSet.ALL_PERMISSIONS, Component.literal("dev"), serverLevel.getServer());
			}

			@Override
			public boolean isValid() {
				return true;
			}

			@Override
			public boolean performCommand(@NotNull ServerLevel serverLevel) {
				if ("Searge".equalsIgnoreCase(this.getCommand())) {
					this.setLastOutput(Component.literal("#itzlipofutzli"));
					this.setSuccessCount(1);
				}
				else {
					this.setSuccessCount(0);
					MinecraftServer minecraftServer = serverLevel.getServer();
					if (!StringUtil.isNullOrEmpty(this.getCommand())) {
						try {
							this.setLastOutput(null);

							try (CloseableCommandBlockSource closedCommandBlockSource = new CloseableCommandBlockSource(serverLevel)) {
								CommandSource commandSource = Objects.requireNonNullElse(closedCommandBlockSource, CommandSource.NULL);
								CommandSourceStack commandSourceStack = this.createCommandSourceStack(serverLevel, commandSource).withCallback((success, result) -> {
									if (success) {
										this.setSuccessCount(this.getSuccessCount() + 1);
									}

								});
								minecraftServer.getCommands().performPrefixedCommand(commandSourceStack, this.getCommand());
							}
						}
						catch (Throwable throwable) {
							CrashReport crashReport = CrashReport.forThrowable(throwable, "Executing command block");
							CrashReportCategory crashReportCategory = crashReport.addCategory("Command to be executed");
							crashReportCategory.setDetail("Command", this::getCommand);
							crashReportCategory.setDetail("Name", () -> this.getName().getString());
							throw new ReportedException(crashReport);
						}
					}
				}
				return true;
			}
		};

		commandBlock.setCommand(command);
		commandBlock.setTrackOutput(true);
		commandBlock.performCommand(serverLevel);

		return commandBlock.getLastOutput().getString();
	}

	@SuppressWarnings("unchecked")
	public static ParseResults<CommandSourceStack> getParseResultsWithSource(ParseResults<ParseContext> parseResults, CommandSourceStack commandSourceStack) {
		CommandContextBuilder<CommandSourceStack> context = (CommandContextBuilder<CommandSourceStack>)(Object)parseResults.getContext().copy();
		Map<CommandNode<CommandSourceStack>, CommandSyntaxException> exceptions = (Map<CommandNode<CommandSourceStack>, CommandSyntaxException>)(Object)parseResults.getExceptions();
		return new ParseResults<>(context.withSource(commandSourceStack), parseResults.getReader(), exceptions);
	}
}