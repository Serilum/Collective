package com.serilum.collective.check;

import com.serilum.collective.config.DuskConfigMod;
import com.serilum.collective.config.DuskConfigModToggles;
import com.serilum.collective.functions.ConfigFunctions;
import com.serilum.collective.services.Services;

public class ShouldLoadCheck {
	public static boolean shouldLoad(String modId) {
		DuskConfigModToggles.addKnownMod(modId);
		Services.MODLOADER.registerConfigScreen(modId);

		if (!ConfigFunctions.isModEnabled(modId)) {
			DuskConfigMod.addDisabledMod(modId);
			return false;
		}
		return true;
	}
}
