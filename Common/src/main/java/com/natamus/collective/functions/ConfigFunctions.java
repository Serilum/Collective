package com.natamus.collective.functions;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.natamus.collective.config.DuskConfigEntry;
import com.natamus.collective.config.DuskConfigMigration;
import com.natamus.collective.config.DuskConfigMod;
import com.natamus.collective.config.DuskConfigModToggles;
import com.natamus.collective.objects.IdAmount;
import com.natamus.collective.objects.IdBounds;
import com.natamus.collective.objects.IdCoordinates;
import com.natamus.collective.services.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class ConfigFunctions {
	public static final String serilumConfigFolderName = "serilum";
	public static final String tveConfigFolderName = "TVE";
	private static final Map<String, Map<String, JsonPrimitive>> worldCreationValues = new ConcurrentHashMap<>();

	public static String getConfigValue(String modId, String key) {
		return getConfigValues(modId).get(key);
	}

	public static HashMap<String, String> getConfigValues(String modId) {
		DuskConfigMigration.moveToSerilumConfigDirectory(modId);
		return getConfigValues(DataFunctions.getConfigDirectoryPath(), modId);
	}

	public static String getConfigString(String modId, String key, String fallback) {
		if (getLoadedConfigValue(modId, key) instanceof String value) {
			return value;
		}
		return fallback;
	}
	public static String getConfigString(MinecraftServer server, String modId, String key, String fallback) {
		JsonElement worldValue = getWorldConfigValue(server, modId, key);
		if (worldValue != null && worldValue.isJsonPrimitive()) {
			return worldValue.getAsString();
		}

		return getConfigString(modId, key, fallback);
	}

	public static boolean getConfigBoolean(String modId, String key, boolean fallback) {
		if (getLoadedConfigValue(modId, key) instanceof Boolean value) {
			return value;
		}
		return fallback;
	}
	public static boolean getConfigBoolean(MinecraftServer server, String modId, String key, boolean fallback) {
		JsonElement worldValue = getWorldConfigValue(server, modId, key);
		if (worldValue != null && worldValue.isJsonPrimitive() && worldValue.getAsJsonPrimitive().isBoolean()) {
			return worldValue.getAsBoolean();
		}

		return getConfigBoolean(modId, key, fallback);
	}

	public static int getConfigInt(String modId, String key, int fallback) {
		if (getLoadedConfigValue(modId, key) instanceof Integer value) {
			return value;
		}
		return fallback;
	}
	public static int getConfigInt(MinecraftServer server, String modId, String key, int fallback) {
		JsonElement worldValue = getWorldConfigValue(server, modId, key);
		if (worldValue != null && worldValue.isJsonPrimitive() && worldValue.getAsJsonPrimitive().isNumber()) {
			return worldValue.getAsInt();
		}

		return getConfigInt(modId, key, fallback);
	}

	public static void setWorldConfigValue(MinecraftServer server, String modId, String key, String value) {
		writeWorldConfigValue(server, modId, key, new JsonPrimitive(value));
	}
	public static void setWorldConfigValue(MinecraftServer server, String modId, String key, boolean value) {
		writeWorldConfigValue(server, modId, key, new JsonPrimitive(value));
	}
	public static void setWorldConfigValue(MinecraftServer server, String modId, String key, int value) {
		writeWorldConfigValue(server, modId, key, new JsonPrimitive(value));
	}

	public static void setWorldCreationValue(String modId, String key, String value) {
		putWorldCreationValue(modId, key, new JsonPrimitive(value));
	}
	public static void setWorldCreationValue(String modId, String key, boolean value) {
		putWorldCreationValue(modId, key, new JsonPrimitive(value));
	}
	public static void setWorldCreationValue(String modId, String key, int value) {
		putWorldCreationValue(modId, key, new JsonPrimitive(value));
	}

	public static void saveWorldCreationValues(MinecraftServer server) {
		if (server.getWorldData().overworldData().isInitialized()) {
			return;
		}

		for (Map.Entry<String, Map<String, JsonPrimitive>> modValues : worldCreationValues.entrySet()) {
			for (Map.Entry<String, JsonPrimitive> value : modValues.getValue().entrySet()) {
				writeWorldConfigValue(server, modValues.getKey(), value.getKey(), value.getValue());
			}
		}
	}

	private static void putWorldCreationValue(String modId, String key, JsonPrimitive value) {
		Map<String, JsonPrimitive> modValues = worldCreationValues.get(modId);
		if (modValues == null) {
			modValues = new ConcurrentHashMap<>();
			worldCreationValues.put(modId, modValues);
		}
		modValues.put(key, value);
	}

	private static Object getLoadedConfigValue(String modId, String key) {
		DuskConfigMod configMod = getEnabledConfigMod(modId);
		if (configMod == null) {
			return null;
		}

		for (DuskConfigEntry entry : configMod.entries) {
			if (entry.getName().equals(key)) {
				return entry.getValue();
			}
		}
		return null;
	}

	private static JsonElement getWorldConfigValue(MinecraftServer server, String modId, String key) {
		if (getEnabledConfigMod(modId) == null) {
			return null;
		}

		return getWorldConfigJson(server, modId).get(key);
	}

	private static DuskConfigMod getEnabledConfigMod(String modId) {
		DuskConfigMod configMod = DuskConfigMod.configMods.get(modId);
		if (configMod == null || configMod.isDisabled || DuskConfigModToggles.isDisabledSerilumMod(modId)) {
			return null;
		}
		return configMod;
	}

	private static JsonObject getWorldConfigJson(MinecraftServer server, String modId) {
		Path worldConfigPath = getWorldConfigPath(server, modId);
		if (!Files.isRegularFile(worldConfigPath)) {
			return new JsonObject();
		}

		try {
			return readConfigJson(worldConfigPath);
		}
		catch (Exception ignored) { }
		return new JsonObject();
	}

	private static void writeWorldConfigValue(MinecraftServer server, String modId, String key, JsonPrimitive value) {
		JsonObject worldConfigJson = getWorldConfigJson(server, modId);
		worldConfigJson.add(key, value);

		File worldConfigFile = getWorldConfigPath(server, modId).toFile();
		boolean ignored = worldConfigFile.getParentFile().mkdirs();
		writeJsonFile(worldConfigFile, worldConfigJson);
	}

	private static void writeJsonFile(File file, JsonObject json) {
		try {
			PrintWriter writer = new PrintWriter(file, StandardCharsets.UTF_8);
			writer.println(new GsonBuilder().setPrettyPrinting().create().toJson(json));
			writer.close();
		}
		catch (IOException ignored) { }
	}

	private static Path getWorldConfigPath(MinecraftServer server, String modId) {
		return Path.of(WorldFunctions.getWorldPath(server), "data", modId, "config.json");
	}

	public static List<String> getRawConfigValues(String modId) {
		return getRawConfigValues(modId, false);
	}

	public static List<String> getRawConfigValues(String modId, boolean inTveFolder) {
		DuskConfigMigration.moveToSerilumConfigDirectory(modId);

		List<String> values = new ArrayList<>();
		for (Map.Entry<String, JsonElement> entry : getConfigJson(getConfigDirectoryPath(inTveFolder), modId).entrySet()) {
			if (entry.getKey().equals("//")) {
				continue;
			}

			JsonElement value = getEntryValue(entry.getValue());

			String rawValue = getValueString(value);
			if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
				rawValue = "\"" + rawValue + "\"";
			}

			values.add("\"" + entry.getKey() + "\": " + rawValue);
		}
		return values;
	}

	public static HashMap<String, String> getDictValues(String modId) {
		return getDictValues(modId, false);
	}

	public static HashMap<String, String> getDictValues(String modId, boolean inTveFolder) {
		DuskConfigMigration.moveToSerilumConfigDirectory(modId);
		return getConfigValues(getConfigDirectoryPath(inTveFolder), modId);
	}

	public static boolean isModEnabled(String modId) {
		return isModEnabled(DataFunctions.getGameConfigDirectoryPath(), modId);
	}

	public static boolean isModEnabled(Path gameConfigDirectory, String modId) {
		return isModEnabled(gameConfigDirectory, modId, Services.MODLOADER.isJarJard(modId));
	}

	public static boolean isModEnabled(Path gameConfigDirectory, String modId, boolean isBundled) {
		DuskConfigMigration.moveToSerilumConfigDirectory(gameConfigDirectory, modId);
		return DuskConfigModToggles.syncModSwitches(gameConfigDirectory, modId, isBundled);
	}

	public static Boolean getModEnableValue(Path configDirectory, String modId) {
		JsonObject json = getConfigJson(configDirectory, modId);
		String enableKey = getModEnableKey(json);
		if (enableKey == null) {
			return null;
		}
		return !getValueString(getEntryValue(json.get(enableKey))).equalsIgnoreCase("false");
	}

	public static String getModEnableKey(String modId) {
		return getModEnableKey(DataFunctions.getConfigDirectoryPath(), modId);
	}

	public static String getModEnableKey(Path configDirectory, String modId) {
		return getModEnableKey(getConfigJson(configDirectory, modId));
	}

	public static boolean isInIdList(String idList, String id) {
		String idPath = id.substring(id.indexOf(':') + 1);

		for (String rawEntry : idList.split(",")) {
			String entry = rawEntry.strip().toLowerCase(Locale.ROOT);
			if (entry.isEmpty()) {
				continue;
			}

			String comparedId = idPath;
			if (entry.contains(":")) {
				comparedId = id;
			}

			if (comparedId.matches(Pattern.quote(entry).replace("*", "\\E.*\\Q"))) {
				return true;
			}
		}
		return false;
	}

	public static List<IdAmount> getIdAmounts(String idList) {
		List<IdAmount> idAmounts = new ArrayList<>();
		for (String rawEntry : idList.split(",")) {
			IdAmount idAmount = new IdAmount(rawEntry);
			if (!idAmount.id.isEmpty()) {
				idAmounts.add(idAmount);
			}
		}
		return idAmounts;
	}

	public static IdBounds getBounds(String boundsValue) {
		return new IdBounds(boundsValue);
	}

	public static HashMap<String, IdBounds> getIdBounds(String idList) {
		HashMap<String, IdBounds> boundsPerId = new HashMap<>();

		for (String rawEntry : idList.split(",")) {
			if (!IdBounds.isValidBoundsText(DuskConfigEntry.getPositionText(rawEntry))) {
				continue;
			}

			IdBounds idBounds = new IdBounds(rawEntry);
			if (!idBounds.id.isEmpty()) {
				boundsPerId.put(idBounds.id, idBounds);
			}
		}

		return boundsPerId;
	}

	public static HashMap<String, Integer> getIdColours(String idList) {
		HashMap<String, Integer> coloursPerId = new HashMap<>();

		for (String rawEntry : idList.split(",")) {
			if (!rawEntry.contains("=")) {
				continue;
			}

			String id = DuskConfigEntry.getPositionEntryId(rawEntry);
			int colour = ColourFunctions.getRgbColourFromParts(DuskConfigEntry.getPositionText(rawEntry));
			if (!id.isEmpty() && colour != -1) {
				coloursPerId.put(id, colour);
			}
		}

		return coloursPerId;
	}

	public static BlockPos getCoordinates(String coordinatesValue) {
		return new IdCoordinates(coordinatesValue).pos;
	}

	public static HashMap<String, BlockPos> getIdCoordinates(String idList) {
		HashMap<String, BlockPos> coordinatesPerId = new HashMap<>();

		for (String rawEntry : idList.split(",")) {
			IdCoordinates idCoordinates = new IdCoordinates(rawEntry);
			if (!idCoordinates.id.isEmpty()) {
				coordinatesPerId.put(idCoordinates.id, idCoordinates.pos);
			}
		}

		return coordinatesPerId;
	}

	public static List<String> getEnabledOrderKeys(String orderValue) {
		List<String> enabledKeys = new ArrayList<>();

		for (String rawKey : orderValue.split(",")) {
			String key = rawKey.strip().toLowerCase(Locale.ROOT);
			if (!key.isEmpty() && !key.startsWith("-")) {
				enabledKeys.add(key);
			}
		}

		return enabledKeys;
	}

	public static HashMap<String, Boolean> getBundleModToggles(Path gameConfigDirectory) {
		HashMap<String, Boolean> toggles = new HashMap<>();

		for (File bundleConfigFile : getBundleConfigFiles(gameConfigDirectory)) {
			try {
				for (Map.Entry<String, JsonElement> entry : readConfigJson(bundleConfigFile.toPath()).entrySet()) {
					String bundledModId = getBundledModId(entry.getKey());
					if (bundledModId != null) {
						toggles.put(bundledModId, getValueString(getEntryValue(entry.getValue())).equals("true"));
					}
				}
			}
			catch (Exception ignored) { }
		}

		return toggles;
	}

	public static List<File> getBundleConfigFiles(Path gameConfigDirectory) {
		List<File> bundleConfigFiles = new ArrayList<>();

		DuskConfigMigration.moveBundleConfigFiles(gameConfigDirectory);

		File[] configFiles = gameConfigDirectory.resolve(serilumConfigFolderName).toFile().listFiles();
		if (configFiles == null) {
			return bundleConfigFiles;
		}

		for (File configFile : configFiles) {
			String fileName = configFile.getName();
			if (!isBundleConfigFile(fileName)) {
				continue;
			}
			if (fileName.endsWith(".json") && new File(configFile.getPath() + "5").isFile()) {
				continue;
			}

			bundleConfigFiles.add(configFile);
		}

		return bundleConfigFiles;
	}

	public static String getBundledModId(String bundleConfigKey) {
		String key = bundleConfigKey.replace(" ", "").toLowerCase(Locale.ROOT);
		if (!key.startsWith("enable")) {
			return null;
		}
		return key.replaceFirst("enable", "");
	}

	public static boolean isBundleModId(String modId) {
		return modId.startsWith("serilum") && modId.contains("bundle");
	}

	public static JsonObject readConfigJson(Path configPath) throws IOException {
		String content;
		try {
			content = Files.readString(configPath);
		}
		catch (MalformedInputException ignored) {
			content = Files.readString(configPath, StandardCharsets.ISO_8859_1);
		}
		String contentWithoutTrailingCommas = content.replaceAll(",(\\s*[}\\]])", "$1");
		return JsonParser.parseString(contentWithoutTrailingCommas).getAsJsonObject();
	}

	public static boolean isNestedEntry(JsonElement entry) {
		return entry.isJsonObject() && entry.getAsJsonObject().has("value");
	}

	public static JsonElement getEntryValue(JsonElement entry) {
		if (isNestedEntry(entry)) {
			return entry.getAsJsonObject().get("value");
		}
		return entry;
	}

	public static String getValueString(JsonElement value) {
		if (value.isJsonNull()) {
			return "";
		}
		if (value.isJsonPrimitive()) {
			return value.getAsString();
		}
		return value.toString();
	}

	public static HashMap<String, String> getConfigValues(Path configDirectory, String modId) {
		HashMap<String, String> values = new HashMap<>();

		for (Map.Entry<String, JsonElement> entry : getConfigJson(configDirectory, modId).entrySet()) {
			if (entry.getKey().equals("//")) {
				continue;
			}

			values.put(entry.getKey(), getValueString(getEntryValue(entry.getValue())));
		}
		return values;
	}

	private static JsonObject getConfigJson(Path configDirectory, String modId) {
		Path configPath = configDirectory.resolve(modId + ".json5");
		if (!Files.isRegularFile(configPath)) {
			configPath = configDirectory.resolve(modId + ".json");
		}

		try {
			return readConfigJson(configPath);
		}
		catch (Exception ignored) { }
		return new JsonObject();
	}

	private static String getModEnableKey(JsonObject json) {
		for (String key : json.keySet()) {
			if (key.startsWith(DuskConfigMod.enableKeyPrefix)) {
				return key;
			}
		}
		return null;
	}

	private static Path getConfigDirectoryPath(boolean inTveFolder) {
		if (inTveFolder) {
			return DataFunctions.getConfigDirectoryPath().resolve(tveConfigFolderName);
		}
		return DataFunctions.getConfigDirectoryPath();
	}

	public static boolean isBundleConfigFile(String fileName) {
		if (!fileName.startsWith("serilum") || !fileName.contains("bundle")) {
			return false;
		}
		return fileName.endsWith(".json") || fileName.endsWith(".json5");
	}
}
