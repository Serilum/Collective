package com.serilum.collective.forge.config;

import com.serilum.collective.config.DuskConfig;
import com.serilum.collective.config.DuskConfigModToggles;
import com.serilum.collective.util.CollectiveReference;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;

public class ForgeCollectiveConfigScreen {
	public static void registerScreen(ModLoadingContext modLoadingContext) {
		registerScreen(modLoadingContext, CollectiveReference.MOD_ID);
	}

	public static void registerScreen(ModLoadingContext modLoadingContext, String modId) {
		registerScreen(modLoadingContext.getContainer(), modId);
	}

	public static void registerScreen(ModContainer modContainer, String modId) {
		modContainer.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () -> {
			if (!DuskConfigModToggles.hasConfigScreen(modId)) {
				return null;
			}

			return new ConfigScreenHandler.ConfigScreenFactory((mc, screen) -> {
				return DuskConfig.DuskConfigScreen.getScreen(screen, modId);
			});
		});
	}
}
