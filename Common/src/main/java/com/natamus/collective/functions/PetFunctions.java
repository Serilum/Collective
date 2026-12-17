package com.natamus.collective.functions;

import com.natamus.collective.objects.pets.PetAction;
import com.natamus.collective.objects.pets.PetActionSource;
import com.natamus.collective.objects.pets.PetOwnerSource;
import com.natamus.collective.services.Services;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.TagValueOutput;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PetFunctions {
	private static final Map<PetActionSource, Boolean> enabledActionSources = new ConcurrentHashMap<>();

	public static boolean isPetOf(Mob mob, Player player) {
		if (mob instanceof OwnableEntity ownableEntity) {
			EntityReference<LivingEntity> ownerReference = ownableEntity.getOwnerReference();
			return ownerReference != null && ownerReference.matches(player);
		}

		for (PetOwnerSource petOwnerSource : PetOwnerSource.values()) {
			if (usesOwnerSource(mob, petOwnerSource) && isSavedOwner(getSaveData(mob), petOwnerSource, player)) {
				return true;
			}
		}

		return false;
	}

	public static boolean isFollowingOwner(Mob mob) {
		return getAllowedAction(mob).equals(PetAction.FOLLOW);
	}

	public static PetAction getAllowedAction(Mob mob) {
		if (isOrderedToSit(mob)) {
			return PetAction.SIT;
		}

		for (PetActionSource petActionSource : PetActionSource.values()) {
			if (usesActionSource(mob, petActionSource)) {
				return getSavedAction(getSaveData(mob), petActionSource);
			}
		}

		if (mob instanceof AbstractHorse) {
			return PetAction.WANDER;
		}

		return PetAction.FOLLOW;
	}

	private static boolean isOrderedToSit(Mob mob) {
		if (!(mob instanceof TamableAnimal tamableAnimal)) {
			return false;
		}

		return tamableAnimal.isInSittingPose() || tamableAnimal.isOrderedToSit();
	}

	private static boolean usesOwnerSource(Mob mob, PetOwnerSource petOwnerSource) {
		if (!Services.MODLOADER.isModLoaded(petOwnerSource.modId)) {
			return false;
		}

		return isInEntityFilter(mob, petOwnerSource.entityFilter);
	}

	private static boolean usesActionSource(Mob mob, PetActionSource petActionSource) {
		if (!Services.MODLOADER.isModLoaded(petActionSource.modId)) {
			return false;
		}

		if (!isInEntityFilter(mob, petActionSource.entityFilter)) {
			return false;
		}

		return isActionSourceEnabled(petActionSource);
	}

	private static boolean isInEntityFilter(Mob mob, String entityFilter) {
		if (entityFilter.startsWith("#")) {
			TagKey<EntityType<?>> entityTag = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse(entityFilter.substring(1)));
			return mob.is(entityTag);
		}

		String entityTypeId = EntityFunctions.getEntityTypeId(mob.level(), mob.getType());
		return ConfigFunctions.isInIdList(entityFilter, entityTypeId);
	}

	private static boolean isActionSourceEnabled(PetActionSource petActionSource) {
		if (petActionSource.configFile.isEmpty()) {
			return true;
		}

		Boolean isEnabled = enabledActionSources.get(petActionSource);
		if (isEnabled == null) {
			Path configPath = Path.of(DataFunctions.getGameConfigDirectory(), petActionSource.configFile);
			if (!Files.isRegularFile(configPath)) {
				return true;
			}

			isEnabled = !isTurnedOffInConfig(configPath, petActionSource.configToggleKey);
			enabledActionSources.put(petActionSource, isEnabled);
		}

		return isEnabled;
	}

	private static boolean isTurnedOffInConfig(Path configPath, String configToggleKey) {
		List<String> configLines;
		try {
			configLines = Files.readAllLines(configPath);
		}
		catch (IOException ignored) {
			return false;
		}

		for (String configLine : configLines) {
			String setting = configLine.strip().replace("\"", "");
			if (setting.startsWith(configToggleKey) && setting.contains("false")) {
				return true;
			}
		}

		return false;
	}

	private static boolean isSavedOwner(CompoundTag saveData, PetOwnerSource petOwnerSource, Player player) {
		String playerUUID = player.getUUID().toString();

		for (String savedOwnerPath : petOwnerSource.savedOwnerPaths) {
			if (getSavedValue(saveData, savedOwnerPath).equals(playerUUID)) {
				return true;
			}
		}

		return false;
	}

	private static PetAction getSavedAction(CompoundTag saveData, PetActionSource petActionSource) {
		if (hasSittingFlag(saveData)) {
			return PetAction.SIT;
		}

		for (String savedActionPath : petActionSource.savedActionPaths) {
			String savedValue = getSavedValue(saveData, savedActionPath);
			if (petActionSource.savedActionValues.containsKey(savedValue)) {
				return petActionSource.savedActionValues.get(savedValue);
			}
		}

		return petActionSource.fallbackAction;
	}

	private static boolean hasSittingFlag(CompoundTag saveData) {
		for (String key : saveData.keySet()) {
			if (key.endsWith("Sitting") && saveData.getBooleanOr(key, false)) {
				return true;
			}
		}

		return false;
	}

	private static String getSavedValue(CompoundTag saveData, String savedPath) {
		CompoundTag compound = saveData;

		for (String key : savedPath.split("/")) {
			Tag savedTag = compound.get(key);
			if (savedTag instanceof CompoundTag childCompound) {
				compound = childCompound;
				continue;
			}

			return getTagValue(savedTag);
		}

		return "";
	}

	private static String getTagValue(Tag tag) {
		if (tag instanceof NumericTag numericTag) {
			return String.valueOf(numericTag.intValue());
		}
		if (tag instanceof StringTag stringTag) {
			return stringTag.value();
		}
		if (tag instanceof IntArrayTag uuidTag && uuidTag.getAsIntArray().length == 4) {
			return UUIDUtil.uuidFromIntArray(uuidTag.getAsIntArray()).toString();
		}
		if (tag instanceof ListTag listTag && !listTag.isEmpty()) {
			return getTagValue(listTag.get(0));
		}

		return "";
	}

	private static CompoundTag getSaveData(Mob mob) {
		TagValueOutput saveOutput = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, mob.registryAccess());
		mob.saveWithoutId(saveOutput);
		return saveOutput.buildResult();
	}
}
