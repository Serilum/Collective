package com.serilum.collective.fabric.config;

import com.serilum.collective.config.DuskConfig;
import com.serilum.collective.config.DuskConfigModToggles;
import com.serilum.collective.util.CollectiveReference;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

import java.util.HashMap;
import java.util.Map;

public class FabricCollectiveConfigScreen implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> DuskConfig.DuskConfigScreen.getScreen(parent, CollectiveReference.MOD_ID);
	}

	@Override
	public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
		Map<String, ConfigScreenFactory<?>> factories = new HashMap<>();

		for (String modId : DuskConfigModToggles.getKnownModIds()) {
			if (DuskConfigModToggles.hasConfigScreen(modId)) {
				factories.put(modId, parent -> DuskConfig.DuskConfigScreen.getScreen(parent, modId));
			}
		}
		return factories;
	}
}
