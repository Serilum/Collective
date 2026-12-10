package com.serilum.collective.neoforge.bundle;

import com.serilum.collective.data.GlobalCaches;
import com.serilum.collective.functions.ConfigFunctions;
import net.neoforged.fml.loading.FMLPaths;

public class NeoForgeBundleConfigCheck {
	public static boolean isBundleModEnabled(String modId) {
		if (GlobalCaches.bundleConfigCache.containsKey(modId)) {
			return GlobalCaches.bundleConfigCache.get(modId);
		}

		GlobalCaches.bundleConfigCache.putAll(ConfigFunctions.getBundleModToggles(FMLPaths.GAMEDIR.get().resolve("config")));

		if (GlobalCaches.bundleConfigCache.containsKey(modId)) {
			return GlobalCaches.bundleConfigCache.get(modId);
		}

		return true;
	}

	public static boolean isModEnabled(String modId) {
		if (!GlobalCaches.modEnabledCache.containsKey(modId)) {
			GlobalCaches.modEnabledCache.put(modId, ConfigFunctions.isModEnabled(FMLPaths.GAMEDIR.get().resolve("config"), modId, NeoForgeBundleJarJarCheck.isModJarJard(modId)));
		}
		return GlobalCaches.modEnabledCache.get(modId);
	}
}
