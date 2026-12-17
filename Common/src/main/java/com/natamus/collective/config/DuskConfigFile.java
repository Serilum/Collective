package com.natamus.collective.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.natamus.collective.data.Constants;
import com.natamus.collective.functions.ColourFunctions;
import com.natamus.collective.functions.ConfigFunctions;
import com.natamus.collective.functions.DataFunctions;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class DuskConfigFile {
	private static final Gson gson = new GsonBuilder().disableHtmlEscaping().create();

	public static void load(DuskConfigMod configMod) {
		if (configMod.isListOnly) {
			configMod.enableEntry.setValue(!DuskConfigModToggles.isDisabledInList(DataFunctions.getGameConfigDirectoryPath(), configMod.modId));
			return;
		}
		if (configMod.isDisabled) {
			loadEnableValue(configMod);
			return;
		}

		boolean rewrite = DuskConfigMigration.importOldConfigFiles(configMod);

		if (!Files.exists(configMod.path)) {
			for (DuskConfigEntry entry : configMod.entries) {
				configMod.entriesNewInFile.add(entry.getName());
			}
			resetValues(configMod);
			write(configMod);
			return;
		}

		JsonObject json;
		try {
			json = ConfigFunctions.readConfigJson(configMod.path);
		}
		catch (Exception ex) {
			resetValues(configMod);

			Path unreadablePath = configMod.path.resolveSibling(configMod.modId + ".json.unreadable");
			try {
				Files.move(configMod.path, unreadablePath, StandardCopyOption.REPLACE_EXISTING);
			}
			catch (IOException moveException) {
				Constants.LOG.warn("[" + configMod.name + "] Unable to read " + configMod.path.getFileName() + " (" + ex.getMessage() + ") and unable to keep a copy of it, so it was left untouched. The default settings are used until it is fixed.");
				return;
			}

			Constants.LOG.warn("[" + configMod.name + "] Unable to read " + configMod.path.getFileName() + " (" + ex.getMessage() + "). It was kept as " + unreadablePath.getFileName() + " and a default config was written.");
			write(configMod);
			return;
		}

		if (DuskConfigMigration.addMergedOldSettings(configMod, json)) {
			rewrite = true;
		}

		int settingCount = json.size();
		if (json.has("//")) {
			settingCount -= 1;
			if (!getFileHeader(configMod).equals(ConfigFunctions.getValueString(json.get("//")))) {
				rewrite = true;
			}
		}
		else {
			rewrite = true;
		}

		int found = 0;
		for (DuskConfigEntry entry : configMod.entries) {
			JsonElement jsonEntry = json.get(entry.getName());
			if (jsonEntry == null) {
				configMod.entriesNewInFile.add(entry.getName());
				entry.resetValueForExistingConfig();
				rewrite = true;
				continue;
			}

			found += 1;
			if (!readValue(entry, ConfigFunctions.getEntryValue(jsonEntry))) {
				entry.resetValue();
				rewrite = true;
			}
			else if (!ConfigFunctions.isNestedEntry(jsonEntry)) {
				rewrite = true;
			}
		}

		if (rewrite || found != settingCount) {
			write(configMod);
		}
	}

	public static void write(DuskConfigMod configMod) {
		if (configMod.isListOnly) {
			return;
		}
		if (configMod.isDisabled) {
			writeValue(configMod, configMod.enableEntry);
			return;
		}

		DuskConfigSync.keepEditedValuesAsOwn(configMod);

		JsonObject json = new JsonObject();
		json.addProperty("//", getFileHeader(configMod));

		for (DuskConfigEntry entry : configMod.entries) {
			json.add(entry.getName(), getJsonEntry(entry));
		}

		writeJson(configMod, json);
	}

	private static void loadEnableValue(DuskConfigMod configMod) {
		try {
			JsonElement jsonEntry = ConfigFunctions.readConfigJson(configMod.path).get(configMod.enableEntry.getName());
			if (jsonEntry != null) {
				readValue(configMod.enableEntry, ConfigFunctions.getEntryValue(jsonEntry));
			}
		}
		catch (Exception ignored) { }
	}

	public static void writeValue(DuskConfigMod configMod, DuskConfigEntry entry) {
		if (configMod.isListOnly) {
			return;
		}

		JsonObject json;
		try {
			json = ConfigFunctions.readConfigJson(configMod.path);
		}
		catch (Exception ex) {
			Constants.LOG.warn("[" + configMod.name + "] Unable to read " + configMod.path.getFileName() + " (" + ex.getMessage() + "), so " + entry.getName() + " was not saved.");
			return;
		}

		json.add(entry.getName(), getJsonEntry(entry));
		writeJson(configMod, json);
	}

	public static boolean reload(DuskConfigMod configMod) {
		if (Files.exists(configMod.path)) {
			try {
				ConfigFunctions.readConfigJson(configMod.path);
			}
			catch (Exception ignored) {
				return false;
			}
		}

		DuskConfigSync.restoreOwnValues(configMod);
		load(configMod);
		DuskConfigSync.applyServerValues(configMod);
		return true;
	}

	private static JsonObject getJsonEntry(DuskConfigEntry entry) {
		JsonObject jsonEntry = new JsonObject();

		String comment = entry.getComment();
		if (!comment.isEmpty()) {
			jsonEntry.addProperty("//", comment);
		}

		jsonEntry.add("value", gson.toJsonTree(DuskConfigSync.getValueToSave(entry)));
		return jsonEntry;
	}

	private static void writeJson(DuskConfigMod configMod, JsonObject json) {
		try {
			StringWriter stringWriter = new StringWriter();
			JsonWriter jsonWriter = new JsonWriter(stringWriter);
			jsonWriter.setIndent("\t");
			gson.toJson(json, jsonWriter);

			Files.createDirectories(configMod.path.getParent());
			Files.writeString(configMod.path, stringWriter.toString());
		}
		catch (IOException ex) {
			Constants.LOG.warn("[" + configMod.name + "] Unable to save " + configMod.path.getFileName() + " (" + ex.getMessage() + ").");
		}
	}

	private static String getFileHeader(DuskConfigMod configMod) {
		return "These settings are easier to change in-game! Mod List -> " + configMod.name + " -> Config";
	}

	private static void resetValues(DuskConfigMod configMod) {
		for (DuskConfigEntry entry : configMod.entries) {
			entry.resetValue();
		}
	}

	static boolean readValue(DuskConfigEntry entry, JsonElement value) {
		if (entry.hasOptions()) {
			String option = entry.findOption(ConfigFunctions.getValueString(value));
			if (option == null) {
				return false;
			}

			entry.setOption(option);
			return true;
		}

		Object readValue;
		try {
			readValue = gson.fromJson(value, entry.getGenericType());
		}
		catch (Exception ignored) {
			return false;
		}

		if (readValue == null) {
			return false;
		}
		if (readValue instanceof Number number && !entry.isValidNumber(number)) {
			return false;
		}

		if (entry.isRgb()) {
			int colour = ColourFunctions.getRgbColour(String.valueOf(readValue));
			if (colour == -1) {
				return false;
			}
			readValue = ColourFunctions.getRgbString(colour);
		}

		boolean isPositionEntry = entry.isBounds() || entry.isCoordinates();
		if (isPositionEntry && !entry.isValidPositionText(String.valueOf(readValue))) {
			return false;
		}

		entry.setValue(readValue);
		if (entry.hasRegistry()) {
			entry.setIdList(entry.getIdList());
		}
		if (entry.hasOrder()) {
			entry.setOrderList(entry.getOrderList());
		}
		return true;
	}
}
