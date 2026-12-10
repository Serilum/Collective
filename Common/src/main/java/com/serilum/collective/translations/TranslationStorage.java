package com.serilum.collective.translations;

import java.util.Map;

public interface TranslationStorage {
	void collective$mergeTranslations(Map<String, String> translations);
	void collective$addMissingTranslations(Map<String, String> translations);
}
