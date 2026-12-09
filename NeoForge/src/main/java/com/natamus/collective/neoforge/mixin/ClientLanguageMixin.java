package com.natamus.collective.neoforge.mixin;

import com.natamus.collective.translations.TranslationLoader;
import com.natamus.collective.translations.TranslationStorage;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

@Mixin(value = ClientLanguage.class, priority = 1001)
public class ClientLanguageMixin implements TranslationStorage {
	@Shadow @Final @Mutable private Map<String, String> storage;
	@Shadow @Final private boolean defaultRightToLeft;
	@Shadow @Final private Map<String, Component> componentStorage;

	@Inject(method = "getOrDefault(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At(value = "HEAD"))
	public void getOrDefault(String key, String defaultValue, CallbackInfoReturnable<String> cir) {
		if (key.startsWith("collective.") && !this.storage.containsKey(key)) {
			TranslationLoader.onMissingCollectiveKey();
		}
	}

	@Override
	public void collective$mergeTranslations(Map<String, String> translations) {
		Map<String, String> merged = new HashMap<>(this.storage);

		merged.putAll(translations);

		this.storage = merged;
	}

	@Override
	public void collective$addMissingTranslations(Map<String, String> translations) {
		Map<String, String> merged = new HashMap<>(translations);

		merged.putAll(this.storage);

		Language refreshedLanguage = ClientLanguageInvoker.collective$create(merged, this.defaultRightToLeft, this.componentStorage);

		I18nInvoker.collective$setLanguage(refreshedLanguage);
		Language.inject(refreshedLanguage);
	}
}
