package com.serilum.collective.fabric.mixin;

import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.ParseContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ParseBox.Result.class, priority = 1001)
public interface ParseBoxResultAccessor {
	@Accessor("parseResults")
	ParseResults<ParseContext> collective$getParseResults();
}
