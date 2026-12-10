package com.serilum.collective.neoforge.config;

import com.serilum.collective.config.DuskConfig;
import com.serilum.collective.config.DuskConfigModToggles;
import com.serilum.collective.util.CollectiveReference;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.jetbrains.annotations.NotNull;

public class NeoForgeCollectiveConfigScreen {
	public static void registerScreen(ModLoadingContext modLoadingContext) {
		registerScreen(modLoadingContext, CollectiveReference.MOD_ID);
	}

	public static void registerScreen(ModLoadingContext modLoadingContext, String modId) {
		modLoadingContext.registerExtensionPoint(IConfigScreenFactory.class, () -> {
			if (!DuskConfigModToggles.hasConfigScreen(modId)) {
				return null;
			}

			return new IConfigScreenFactory() {
				@Override
				public @NotNull Screen createScreen(@NotNull ModContainer modContainer, @NotNull Screen screen) {
					return DuskConfig.DuskConfigScreen.getScreen(screen, modId);
				}
			};
		});
	}
}
