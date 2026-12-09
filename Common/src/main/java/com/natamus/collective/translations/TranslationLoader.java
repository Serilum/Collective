package com.natamus.collective.translations;

import com.natamus.collective.config.CollectiveConfigHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class TranslationLoader {
	private static String lastLocale = null;
	private static final AtomicBoolean missingEnglishRequested = new AtomicBoolean(false);

	public static void onLanguageChanged(String locale) {
		if (!CollectiveConfigHandler.downloadNonEnglishTranslations) {
			return;
		}

		if (locale == null || locale.equals(lastLocale)) {
			return;
		}

		lastLocale = locale;

		if (locale.equalsIgnoreCase("en_us")) {
			return;
		}

		new Thread(() -> {
			if (TranslationDownloader.download(locale)) {
				Minecraft.getInstance().execute(() -> inject(locale));
			}
		}, "Serilum-Translations").start();
	}

	public static void onMissingCollectiveKey() {
		if (!CollectiveConfigHandler.downloadMissingEnglishTranslations || !missingEnglishRequested.compareAndSet(false, true)) {
			return;
		}

		new Thread(() -> {
			TranslationDownloader.download("en_us");
			Minecraft.getInstance().execute(TranslationLoader::injectMissingEnglish);
		}, "Serilum-Translations").start();
	}

	private static void inject(String locale) {
		Map<String, String> translations = readDownloadedTranslations(locale);
		if (translations.isEmpty()) {
			return;
		}

		if (Language.getInstance() instanceof TranslationStorage storage) {
			storage.collective$mergeTranslations(translations);
		}
	}

	private static void injectMissingEnglish() {
		Map<String, String> englishTranslations = readDownloadedTranslations("en_us");
		if (englishTranslations.isEmpty()) {
			return;
		}

		if (Language.getInstance() instanceof TranslationStorage storage) {
			storage.collective$addMissingTranslations(englishTranslations);
			Minecraft.getInstance().gui.hud.getChat().rescaleChat();
		}
	}

	private static Map<String, String> readDownloadedTranslations(String locale) {
		Map<String, String> translations = new HashMap<>();
		Path langFile = TranslationPack.getPackDir().resolve("assets").resolve("collective").resolve("lang").resolve(locale + ".json");
		if (!Files.isRegularFile(langFile)) {
			return translations;
		}

		try (InputStream in = Files.newInputStream(langFile)) {
			Language.loadFromJson(in, translations::put);
		}
		catch (Exception ignored) { }

		return translations;
	}
}
