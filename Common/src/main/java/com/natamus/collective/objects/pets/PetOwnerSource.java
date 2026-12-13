package com.natamus.collective.objects.pets;

import java.util.Arrays;
import java.util.List;

public enum PetOwnerSource {
	REDOMESTICATE("redomesticate", "*",
		Arrays.asList("neoforge:attachments/redomesticate:pet_state/owner", "fabric:attachments/redomesticate:pet_state/owner", "RedomesticateOwner")),
	DOMESTICATION_INNOVATION("domesticationinnovation", "minecraft:fox,minecraft:axolotl,minecraft:frog,minecraft:rabbit",
		Arrays.asList("Owner", "Trusted"));

	public final String modId;
	public final String entityFilter;
	public final List<String> savedOwnerPaths;

	PetOwnerSource(String modId, String entityFilter, List<String> savedOwnerPaths) {
		this.modId = modId;
		this.entityFilter = entityFilter;
		this.savedOwnerPaths = savedOwnerPaths;
	}
}
