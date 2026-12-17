package com.natamus.collective.config;

import com.google.gson.JsonObject;
import com.natamus.collective.config.screen.DuskConfigEditScreen;
import com.natamus.collective.globalcallbacks.ConfigCallback;
import net.minecraft.client.gui.screens.Screen;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.function.Predicate;

// Originally based on MidnightLib's config by TeamMidnightDust and Motschen (MIT): https://github.com/TeamMidnightDust/MidnightLib
public abstract class DuskConfig {
	@Retention(RetentionPolicy.RUNTIME)
	@Target(ElementType.FIELD)
	public @interface Entry {
		double min() default Double.MIN_NORMAL;
		double max() default Double.MAX_VALUE;
		String[] options() default {};
		String[] order() default {};
		String registry() default "";
		String filter() default "";
		boolean single() default false;
		boolean rgb() default false;
		boolean amounts() default false;
		boolean weights() default false;
		boolean sync() default false;
		boolean fixed() default false;
		boolean bounds() default false;
		boolean coordinates() default false;
		boolean slider() default false;
		boolean percent() default false;
		double step() default 0;
		String updateDefault() default "";
	}

	public static void addOldSettingsMerger(String modId, Predicate<JsonObject> merger) {
		DuskConfigMigration.addOldSettingsMerger(modId, merger);
	}

	public static void init(String name, String modId, Class<?> configClass) {
		DuskConfigMigration.moveToSerilumConfigDirectory(modId);

		DuskConfigMod configMod = new DuskConfigMod(name, modId, configClass);
		DuskConfigMod.configMods.put(modId, configMod);

		DuskConfigFile.load(configMod);
	}

	public static boolean setInitialValue(String modId, String entryName, Object value) {
		DuskConfigMod configMod = DuskConfigMod.configMods.get(modId);
		if (configMod == null || !configMod.entriesNewInFile.contains(entryName)) {
			return false;
		}

		for (DuskConfigEntry entry : configMod.entries) {
			if (configMod.entriesNewInFile.contains(entry.getName())) {
				continue;
			}

			if (!entry.isDefault()) {
				return false;
			}
		}

		configMod.getEntry(entryName).setValue(value);
		DuskConfigFile.write(configMod);
		return true;
	}

	public static void write(String modId) {
		DuskConfigMod configMod = DuskConfigMod.configMods.get(modId);
		if (configMod == null) {
			return;
		}

		DuskConfigFile.write(configMod);
		ConfigCallback.CONFIG_CHANGED.invoker().onConfigChanged(modId);
	}

	public static class DuskConfigScreen {
		public static Screen getScreen(Screen parent, String modId) {
			return DuskConfigEditScreen.getScreen(parent, modId);
		}
	}
}
