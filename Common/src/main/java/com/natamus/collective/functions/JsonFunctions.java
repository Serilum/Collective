package com.natamus.collective.functions;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.natamus.collective.data.Constants;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class JsonFunctions {
	public static HashMap<String, String> JsonStringToHashMap(String jsonString) {
		return new Gson().fromJson(jsonString, new TypeToken<HashMap<String, String>>(){}.getType());
	}
	
	public static String HashMapToJsonString(HashMap<String, String> map) {
		return new Gson().toJson(map); 
	}

	public static List<String> getStringListFromJsonFile(String folder, String fileName, String key) {
		folder = folder.replace("/", File.separator).replace("\\", File.separator).strip();
		if (!folder.endsWith(File.separator)) {
			folder = folder + File.separator;
		}

		List<String> stringList = new ArrayList<String>();

		File file = new File(folder + fileName);
		if (!file.isFile()) {
			return stringList;
		}

		JsonElement jsonElement = null;
		try {
			jsonElement = getJsonElementFromFile(folder, fileName);
		}
		catch (IOException ignored) {
			Constants.LOG.warn("IOException while trying to parse JSON file: " + folder + fileName);
			return stringList;
		}

		if (jsonElement == null) {
			return stringList;
		}

		if (!jsonElement.isJsonObject()) {
			return stringList;
		}

		JsonObject jsonObject = jsonElement.getAsJsonObject();

		JsonArray jsonArray = jsonObject.getAsJsonArray(key);
		if (jsonArray == null) {
			Constants.LOG.warn("Unable to find JSON member with key: " + key);
			return stringList;
		}

		for (JsonElement arrayElement : jsonArray.asList()) {
			try {
				String stringElement = arrayElement.getAsString();
				stringList.add(stringElement);
			}
			catch (Exception ignored) {
				Constants.LOG.warn("Unable to parse '" + arrayElement.toString() + "' as a String Element.");
			}
		}

		return stringList;
	}
	public static JsonElement getJsonElementFromFile(String folder, String fileName) throws IOException {
		return JsonParser.parseString(Files.readString(Path.of(folder + fileName)));
	}

	public static List<JsonElement> jsonArrayToList(JsonArray jsonArray) {
		List<JsonElement> jsonElementList = new ArrayList<JsonElement>();
		if (jsonArray != null) {
			for (int i=0; i < jsonArray.size(); i++){
				jsonElementList.add(jsonArray.get(i));
			}
		}
		return jsonElementList;
	}
}
