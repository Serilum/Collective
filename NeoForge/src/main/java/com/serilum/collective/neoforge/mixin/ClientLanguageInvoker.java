package com.serilum.collective.neoforge.mixin;

import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

@Mixin(value = ClientLanguage.class, priority = 1001)
public interface ClientLanguageInvoker {
	@Invoker("<init>")
	static ClientLanguage collective$create(Map<String, String> storage, boolean defaultRightToLeft, Map<String, Component> componentStorage) {
		throw new AssertionError();
	}
}
