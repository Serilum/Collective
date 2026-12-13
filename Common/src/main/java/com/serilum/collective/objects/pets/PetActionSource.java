package com.serilum.collective.objects.pets;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public enum PetActionSource {
	ALEXS_MOBS("alexsmobs", "alexsmobs:*", "", "",
		Arrays.asList("Command", "BearCommand", "CaimanCommand", "EagleCommand", "FlutterCommand", "KomodoCommand", "MudskipperCommand", "OctoCommand", "RacCommand", "SugarGliderCommand"),
		Map.of("0", PetAction.WANDER, "1", PetAction.FOLLOW, "2", PetAction.SIT),
		PetAction.FOLLOW),
	ALEXS_CAVES("alexscaves", "alexscaves:*", "", "",
		Arrays.asList("Command"),
		Map.of("0", PetAction.WANDER, "1", PetAction.SIT, "2", PetAction.FOLLOW),
		PetAction.FOLLOW),
	REDOMESTICATE("redomesticate", "#redomesticate:command_whitelist", "redomesticate.json", "trinaryCommandSystem",
		Arrays.asList("neoforge:attachments/redomesticate:pet_state/command", "fabric:attachments/redomesticate:pet_state/command", "RedomesticateCommand"),
		Map.of("0", PetAction.WANDER, "1", PetAction.SIT, "2", PetAction.FOLLOW),
		PetAction.WANDER),
	DOMESTICATION_INNOVATION("domesticationinnovation", "minecraft:wolf,minecraft:cat,minecraft:parrot,minecraft:fox,minecraft:axolotl,minecraft:frog,minecraft:rabbit", "domestication-innovation.toml", "trinary_command_system",
		Arrays.asList("DICommand"),
		Map.of("0", PetAction.WANDER, "1", PetAction.SIT, "2", PetAction.FOLLOW),
		PetAction.FOLLOW),
	DOGGY_TALENTS_NEXT("doggytalents", "doggytalents:*", "", "",
		Arrays.asList("mode"),
		Map.of("incapacitated", PetAction.SIT, "wandering", PetAction.WANDER, "patrol", PetAction.WANDER),
		PetAction.FOLLOW);

	public final String modId;
	public final String entityFilter;
	public final String configFile;
	public final String configToggleKey;
	public final List<String> savedActionPaths;
	public final Map<String, PetAction> savedActionValues;
	public final PetAction fallbackAction;

	PetActionSource(String modId, String entityFilter, String configFile, String configToggleKey, List<String> savedActionPaths, Map<String, PetAction> savedActionValues, PetAction fallbackAction) {
		this.modId = modId;
		this.entityFilter = entityFilter;
		this.configFile = configFile;
		this.configToggleKey = configToggleKey;
		this.savedActionPaths = savedActionPaths;
		this.savedActionValues = savedActionValues;
		this.fallbackAction = fallbackAction;
	}
}
