package com.natamus.collective.neoforge.mixin;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = I18n.class, priority = 1001)
public interface I18nInvoker {
	@Invoker("setLanguage")
	static void collective$setLanguage(Language language) {
		throw new AssertionError();
	}
}
