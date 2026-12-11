package com.natamus.collective.fabric.mixin;

import com.mojang.brigadier.ParseResults;
import com.natamus.collective.fabric.callbacks.CollectiveCommandEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Commands.class, priority = 1001)
public class CommandsMixin {
	@Inject(method = "performCommand(Lcom/mojang/brigadier/ParseResults;Ljava/lang/String;)V", at = @At(value = "HEAD"))
	private void Commands_performCommand(ParseResults<CommandSourceStack> parseResults, String string, CallbackInfo ci) {
		CollectiveCommandEvents.ON_COMMAND_PARSE.invoker().onCommandParse(string, parseResults);
	}
}
