package com.serilum.collective.fabric.mixin;

import com.mojang.brigadier.ParseResults;
import com.serilum.collective.fabric.callbacks.CollectiveCommandEvents;
import com.serilum.collective.functions.CommandFunctions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.ParseContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Commands.class, priority = 1001)
public class CommandsMixin {
	@Inject(method = "performCommand(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/commands/ParseBox$Result;Ljava/lang/String;)V", at = @At(value = "HEAD"))
	private static void Commands_performCommand(CommandSourceStack commandSourceStack, ParseBox.Result command, String commandString, CallbackInfo ci) {
		ParseResults<ParseContext> parseResults = ((ParseBoxResultAccessor)command).collective$getParseResults();
		CollectiveCommandEvents.ON_COMMAND_PARSE.invoker().onCommandParse(commandString, CommandFunctions.getParseResultsWithSource(parseResults, commandSourceStack));
	}
}
