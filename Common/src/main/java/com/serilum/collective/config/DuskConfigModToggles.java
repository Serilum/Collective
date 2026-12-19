package com.serilum.collective.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.serilum.collective.data.GlobalCaches;
import com.serilum.collective.functions.ConfigFunctions;
import com.serilum.collective.functions.DataFunctions;
import com.serilum.collective.services.Services;
import com.serilum.collective.util.CollectiveReference;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class DuskConfigModToggles {
	public static final String modRegistry = "mod";
	public static final String disabledSerilumModsKey = "disabledSerilumMods";

	public static final String collectiveListSwitch = "collective_list";
	public static final String modConfigSwitch = "mod_config";
	public static final String bundleConfigSwitch = "bundle_config";

	private static final Gson gson = new GsonBuilder().disableHtmlEscaping().create();
	private static final Set<String> knownModIds = ConcurrentHashMap.newKeySet();
	private static volatile boolean collectiveConfigLoaded = false;

	public static void initCollectiveConfig() {
		CollectiveConfigHandler.initConfig();
		collectiveConfigLoaded = true;
	}

	public static void addKnownMod(String modId) {
		if (!DuskConfigMod.isAlwaysEnabled(modId)) {
			knownModIds.add(modId);
		}
	}

	public static boolean isKnownMod(String modId) {
		return knownModIds.contains(modId);
	}

	public static List<String> getKnownModIds() {
		List<String> modIds = new ArrayList<>(knownModIds);
		Collections.sort(modIds);
		return modIds;
	}

	public static List<String> getListableModIds() {
		List<String> modIds = new ArrayList<>();

		for (String modId : getKnownModIds()) {
			if (!DuskConfigMod.hasRegisteredContent(modId)) {
				modIds.add(modId);
			}
		}

		return modIds;
	}

	public static boolean hasConfigScreen(String modId) {
		if (DuskConfigMod.configMods.containsKey(modId)) {
			return true;
		}

		return knownModIds.contains(modId) && !DuskConfigMod.hasRegisteredContent(modId);
	}

	public static void addListOnlyMods() {
		for (String modId : getKnownModIds()) {
			if (hasConfigScreen(modId)) {
				DuskConfigMod.addListOnlyMod(modId);
			}
		}
	}

	public static boolean isDisabledInList(Path gameConfigDirectory, String modId) {
		return ConfigFunctions.isInIdList(getDisabledMods(gameConfigDirectory), modId);
	}

	public static boolean isDisabledSerilumMod(String modId) {
		if (!knownModIds.contains(modId)) {
			return false;
		}

		return isDisabledInList(DataFunctions.getGameConfigDirectoryPath(), modId);
	}

	public static synchronized boolean syncModSwitches(Path gameConfigDirectory, String modId, boolean isBundled) {
		if (DuskConfigMod.isAlwaysEnabled(modId)) {
			return true;
		}

		Map<String, Boolean> modSwitches = getModSwitches(gameConfigDirectory, modId, isBundled);
		Map<String, Boolean> lastSyncedSwitches = DuskConfigToggleCache.getLastSyncedSwitches(gameConfigDirectory, modId);

		boolean enabled = getSyncedValue(modSwitches, lastSyncedSwitches);
		setModSwitches(gameConfigDirectory, modId, modSwitches, enabled);
		return enabled;
	}

	public static void disableEverywhere(Path gameConfigDirectory, String modId) {
		setEnabledEverywhere(gameConfigDirectory, modId, Services.MODLOADER.isJarJard(modId), false);
	}

	public static void onConfigChanged(String modId) {
		Path gameConfigDirectory = DataFunctions.getGameConfigDirectoryPath();
		if (modId.equals(CollectiveReference.MOD_ID)) {
			for (String switchableModId : getSwitchableModIds()) {
				boolean enabled = !isDisabledInList(gameConfigDirectory, switchableModId);
				setEnabledEverywhere(gameConfigDirectory, switchableModId, Services.MODLOADER.isJarJard(switchableModId), enabled);
			}
			return;
		}

		DuskConfigMod configMod = DuskConfigMod.configMods.get(modId);
		if (configMod == null) {
			return;
		}

		if (ConfigFunctions.isBundleModId(modId)) {
			for (DuskConfigEntry entry : configMod.entries) {
				String bundledModId = ConfigFunctions.getBundledModId(entry.getName());
				if (bundledModId != null) {
					setEnabledEverywhere(gameConfigDirectory, bundledModId, true, Boolean.TRUE.equals(entry.getValue()));
				}
			}
			return;
		}

		if (configMod.enableEntry != null) {
			setEnabledEverywhere(gameConfigDirectory, modId, Services.MODLOADER.isJarJard(modId), Boolean.TRUE.equals(configMod.enableEntry.getValue()));
		}
	}

	private static Set<String> getSwitchableModIds() {
		Set<String> modIds = new HashSet<>(knownModIds);
		for (DuskConfigMod configMod : DuskConfigMod.configMods.values()) {
			if (configMod.enableEntry != null) {
				modIds.add(configMod.modId);
			}
		}

		return modIds;
	}

	private static void setEnabledEverywhere(Path gameConfigDirectory, String modId, boolean isBundled, boolean enabled) {
		Map<String, Boolean> modSwitches = getModSwitches(gameConfigDirectory, modId, isBundled);
		setModSwitches(gameConfigDirectory, modId, modSwitches, enabled);
	}

	private static Map<String, Boolean> getModSwitches(Path gameConfigDirectory, String modId, boolean isBundled) {
		Map<String, Boolean> modSwitches = new LinkedHashMap<>();
		modSwitches.put(collectiveListSwitch, !isDisabledInList(gameConfigDirectory, modId));

		Boolean enabledInModConfig = getModConfigValue(gameConfigDirectory, modId);
		if (enabledInModConfig != null) {
			modSwitches.put(modConfigSwitch, enabledInModConfig);
		}

		if (isBundled) {
			Boolean enabledInBundleConfig = getBundleConfigValue(gameConfigDirectory, modId);
			if (enabledInBundleConfig != null) {
				modSwitches.put(bundleConfigSwitch, enabledInBundleConfig);
			}
		}

		return modSwitches;
	}

	private static Boolean getModConfigValue(Path gameConfigDirectory, String modId) {
		if (collectiveConfigLoaded) {
			DuskConfigMod configMod = DuskConfigMod.configMods.get(modId);
			if (configMod != null && configMod.enableEntry != null) {
				return Boolean.TRUE.equals(configMod.enableEntry.getValue());
			}
		}

		return ConfigFunctions.getModEnableValue(getSerilumConfigDirectory(gameConfigDirectory), modId);
	}

	private static boolean getSyncedValue(Map<String, Boolean> modSwitches, Map<String, Boolean> lastSyncedSwitches) {
		List<Boolean> changedValues = new ArrayList<>();
		List<Boolean> unchangedValues = new ArrayList<>();

		for (Map.Entry<String, Boolean> modSwitch : modSwitches.entrySet()) {
			Boolean lastSyncedValue = lastSyncedSwitches.get(modSwitch.getKey());
			if (lastSyncedValue == null) {
				continue;
			}

			if (lastSyncedValue.equals(modSwitch.getValue())) {
				unchangedValues.add(modSwitch.getValue());
			}
			else {
				changedValues.add(modSwitch.getValue());
			}
		}

		if (!changedValues.isEmpty()) {
			return areAllEnabled(changedValues);
		}
		if (!unchangedValues.isEmpty()) {
			return areAllEnabled(unchangedValues);
		}
		return areAllEnabled(modSwitches.values());
	}

	private static boolean areAllEnabled(Collection<Boolean> switchValues) {
		return !switchValues.contains(false);
	}

	private static void setModSwitches(Path gameConfigDirectory, String modId, Map<String, Boolean> modSwitches, boolean enabled) {
		for (Map.Entry<String, Boolean> modSwitch : modSwitches.entrySet()) {
			if (modSwitch.getValue().equals(enabled)) {
				continue;
			}

			switch (modSwitch.getKey()) {
				case collectiveListSwitch -> setListed(gameConfigDirectory, modId, !enabled);
				case modConfigSwitch -> setModEnableValue(gameConfigDirectory, modId, enabled);
				case bundleConfigSwitch -> setBundleConfigValue(gameConfigDirectory, modId, enabled);
			}
		}

		DuskConfigToggleCache.setLastSyncedSwitches(gameConfigDirectory, modId, modSwitches.keySet(), enabled);
	}

	private static String getDisabledMods(Path gameConfigDirectory) {
		if (collectiveConfigLoaded) {
			return CollectiveConfigHandler.disabledSerilumMods;
		}

		DuskConfigMigration.moveToSerilumConfigDirectory(gameConfigDirectory, CollectiveReference.MOD_ID);
		String disabledMods = ConfigFunctions.getConfigValues(getSerilumConfigDirectory(gameConfigDirectory), CollectiveReference.MOD_ID).get(disabledSerilumModsKey);
		if (disabledMods == null) {
			return "";
		}
		return disabledMods;
	}

	private static void setListed(Path gameConfigDirectory, String modId, boolean disabled) {
		if (isDisabledInList(gameConfigDirectory, modId) == disabled) {
			return;
		}

		List<String> disabledIds = new ArrayList<>();
		for (String rawId : getDisabledMods(gameConfigDirectory).split(",")) {
			String id = rawId.strip();
			if (!id.isEmpty() && !id.equalsIgnoreCase(modId)) {
				disabledIds.add(id);
			}
		}
		if (disabled) {
			disabledIds.add(modId.toLowerCase(Locale.ROOT));
		}
		String disabledMods = String.join(",", disabledIds);

		if (collectiveConfigLoaded) {
			DuskConfigMod collectiveConfig = DuskConfigMod.configMods.get(CollectiveReference.MOD_ID);
			CollectiveConfigHandler.disabledSerilumMods = disabledMods;
			DuskConfigFile.writeValue(collectiveConfig, collectiveConfig.getEntry(disabledSerilumModsKey));
			return;
		}

		patchConfigFile(gameConfigDirectory, CollectiveReference.MOD_ID, disabledSerilumModsKey, disabledMods);
	}

	private static void setModEnableValue(Path gameConfigDirectory, String modId, boolean enabled) {
		if (collectiveConfigLoaded) {
			DuskConfigMod configMod = DuskConfigMod.configMods.get(modId);
			if (configMod != null) {
				if (configMod.enableEntry != null && !Boolean.valueOf(enabled).equals(configMod.enableEntry.getValue())) {
					configMod.enableEntry.setValue(enabled);
					DuskConfigFile.writeValue(configMod, configMod.enableEntry);
				}
				return;
			}
		}

		String enableKey = ConfigFunctions.getModEnableKey(getSerilumConfigDirectory(gameConfigDirectory), modId);
		if (enableKey != null) {
			patchConfigFile(gameConfigDirectory, modId, enableKey, enabled);
		}
	}

	private static Boolean getBundleConfigValue(Path gameConfigDirectory, String modId) {
		if (!GlobalCaches.bundleConfigCache.containsKey(modId)) {
			GlobalCaches.bundleConfigCache.putAll(ConfigFunctions.getBundleModToggles(gameConfigDirectory));
		}

		return GlobalCaches.bundleConfigCache.get(modId);
	}

	private static void setBundleConfigValue(Path gameConfigDirectory, String modId, boolean enabled) {
		for (File bundleConfigFile : ConfigFunctions.getBundleConfigFiles(gameConfigDirectory)) {
			String enableKey = getBundleEnableKey(bundleConfigFile, modId);
			if (enableKey != null) {
				setBundleEnableValue(gameConfigDirectory, getBundleModId(bundleConfigFile), enableKey, enabled);
			}
		}

		GlobalCaches.bundleConfigCache.put(modId, enabled);
	}

	private static void setBundleEnableValue(Path gameConfigDirectory, String bundleModId, String enableKey, boolean enabled) {
		if (collectiveConfigLoaded) {
			DuskConfigMod bundleConfig = DuskConfigMod.configMods.get(bundleModId);
			if (bundleConfig != null) {
				DuskConfigEntry enableEntry = bundleConfig.getEntry(enableKey);
				if (enableEntry != null) {
					enableEntry.setValue(enabled);
					DuskConfigFile.writeValue(bundleConfig, enableEntry);
					return;
				}
			}
		}

		patchConfigFile(gameConfigDirectory, bundleModId, enableKey, enabled);
	}

	private static String getBundleEnableKey(File bundleConfigFile, String modId) {
		try {
			for (String key : ConfigFunctions.readConfigJson(bundleConfigFile.toPath()).keySet()) {
				if (modId.equals(ConfigFunctions.getBundledModId(key))) {
					return key;
				}
			}
		}
		catch (Exception ignored) { }
		return null;
	}

	private static String getBundleModId(File bundleConfigFile) {
		return bundleConfigFile.getName().replace(".json5", "").replace(".json", "");
	}

	private static void patchConfigFile(Path gameConfigDirectory, String modId, String key, Object value) {
		Path configPath = getConfigFilePath(gameConfigDirectory, modId);
		JsonObject json = new JsonObject();
		if (Files.isRegularFile(configPath)) {
			try {
				json = ConfigFunctions.readConfigJson(configPath);
			}
			catch (Exception ignored) {
				return;
			}
		}

		JsonElement jsonValue = gson.toJsonTree(value);
		JsonElement existing = json.get(key);
		if (existing != null && ConfigFunctions.isNestedEntry(existing)) {
			existing.getAsJsonObject().add("value", jsonValue);
		}
		else {
			JsonObject nested = new JsonObject();
			nested.add("value", jsonValue);
			json.add(key, nested);
		}

		try {
			StringWriter stringWriter = new StringWriter();
			JsonWriter jsonWriter = new JsonWriter(stringWriter);
			jsonWriter.setIndent("\t");
			gson.toJson(json, jsonWriter);

			Files.createDirectories(configPath.getParent());
			Files.writeString(configPath, stringWriter.toString());
		}
		catch (IOException ignored) { }
	}

	private static Path getConfigFilePath(Path gameConfigDirectory, String modId) {
		Path json5Path = getSerilumConfigDirectory(gameConfigDirectory).resolve(modId + ".json5");
		if (Files.isRegularFile(json5Path)) {
			return json5Path;
		}

		return getSerilumConfigDirectory(gameConfigDirectory).resolve(modId + ".json");
	}

	private static Path getSerilumConfigDirectory(Path gameConfigDirectory) {
		return gameConfigDirectory.resolve(ConfigFunctions.serilumConfigFolderName);
	}
}
