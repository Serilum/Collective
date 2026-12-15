package com.natamus.collective.functions;

import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.BaseCommandBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class CommandFunctions {
	public static String getRawCommandOutput(ServerLevel serverLevel, @Nullable Vec3 vec, String command) {
		BaseCommandBlock commandBlock = new BaseCommandBlock() {
			@Override
			public @NotNull ServerLevel getLevel() {
				return serverLevel;
			}

			@Override
			public void onUpdated() { }

			@Override
			public @NotNull Vec3 getPosition() {
				return Objects.requireNonNullElseGet(vec, () -> new Vec3(0, 0, 0));
			}

			@Override
			public @NotNull CommandSourceStack createCommandSourceStack() {
				return new CommandSourceStack(this, getPosition(), Vec2.ZERO, serverLevel, 2, "dev", Component.literal("dev"), serverLevel.getServer(), null);
			}

			@Override
			public boolean isValid() {
				return true;
			}

			@Override
			public boolean performCommand(Level pLevel) {
				if (!pLevel.isClientSide) {
					if ("Searge".equalsIgnoreCase(this.getCommand())) {
						this.setLastOutput(Component.literal("#itzlipofutzli"));
						this.setSuccessCount(1);
					}
					else {
						this.setSuccessCount(0);
						MinecraftServer minecraftServer = this.getLevel().getServer();
						if (!StringUtil.isNullOrEmpty(this.getCommand())) {
							try {
								this.setLastOutput(null);
								CommandSourceStack commandSourceStack = this.createCommandSourceStack().withCallback((context, success, result) -> {
									if (success) {
										this.setSuccessCount(this.getSuccessCount()+1);
									}

								});
								minecraftServer.getCommands().performPrefixedCommand(commandSourceStack, this.getCommand());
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
				else {
					return false;
				}
			}
		};

		commandBlock.setCommand(command);
		commandBlock.setTrackOutput(true);
		commandBlock.performCommand(serverLevel);

		return commandBlock.getLastOutput().getString();
	}
}