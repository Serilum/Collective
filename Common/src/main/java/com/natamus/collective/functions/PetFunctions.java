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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PetFunctions {
	private static final Map<PetActionSource, Boolean> enabledActionSources = new ConcurrentHashMap<>();

	public static boolean isPetOf(Mob mob, Player player) {
		if (mob instanceof OwnableEntity ownableEntity) {
			UUID ownerUUID = ownableEntity.getOwnerUUID();
			return ownerUUID != null && ownerUUID.equals(player.getUUID());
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
			TagKey<EntityType<?>> entityTag = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(entityFilter.substring(1)));
			return mob.getType().is(entityTag);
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
		for (String key : saveData.getAllKeys()) {
			if (key.endsWith("Sitting") && saveData.getBoolean(key)) {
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
			return String.valueOf(numericTag.getAsInt());
		}
		if (tag instanceof StringTag stringTag) {
			return stringTag.getAsString();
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
		return mob.saveWithoutId(new CompoundTag());
	}
}
