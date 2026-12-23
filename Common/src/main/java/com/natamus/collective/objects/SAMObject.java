package com.natamus.collective.objects;

import com.natamus.collective.data.GlobalVariables;
import com.natamus.collective.functions.ConfigFunctions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.Optional;

public class SAMObject {
	public EntityType<?> fromEntityType;
	public EntityType<?> toEntityType;
	public Item itemToHold;

	public double changeChance;
	public boolean onlyFromSpawner;
	public boolean rideNotReplace;
	public boolean onlyOnSurface;
	public boolean onlyBelowSurface;
	public boolean onlyBelowSpecificY;
	public int specificY;

	public String dimensionIds = "";
	public String biomeIds = "";
	public int noToEntityWithinRadius = 0;
	public boolean alsoFromSpawner = false;

	public SAMObject(EntityType<?> fromEntityTypeIn, EntityType<?> toEntityTypeIn, Item itemToHoldIn, double changeChanceIn, boolean onlyFromSpawnerIn, boolean rideNotReplaceIn, boolean onlyOnSurfaceIn) {
		new SAMObject(fromEntityTypeIn, toEntityTypeIn, itemToHoldIn, changeChanceIn, onlyFromSpawnerIn, rideNotReplaceIn, onlyOnSurfaceIn, false);
	}
	public SAMObject(EntityType<?> fromEntityTypeIn, EntityType<?> toEntityTypeIn, Item itemToHoldIn, double changeChanceIn, boolean onlyFromSpawnerIn, boolean rideNotReplaceIn, boolean onlyOnSurfaceIn, boolean onlyBelowSurfaceIn) {
		new SAMObject(fromEntityTypeIn, toEntityTypeIn, itemToHoldIn, changeChanceIn, onlyFromSpawnerIn, rideNotReplaceIn, onlyOnSurfaceIn, onlyBelowSurfaceIn, false, Integer.MAX_VALUE);
	}
	public SAMObject(EntityType<?> fromEntityTypeIn, EntityType<?> toEntityTypeIn, Item itemToHoldIn, double changeChanceIn, boolean onlyFromSpawnerIn, boolean rideNotReplaceIn, boolean onlyOnSurfaceIn, boolean onlyBelowSurfaceIn, boolean onlyBelowSpecificYIn, int specificYIn) {
		fromEntityType = fromEntityTypeIn;
		toEntityType = toEntityTypeIn;
		itemToHold = itemToHoldIn;

		changeChance = changeChanceIn;
		onlyFromSpawner = onlyFromSpawnerIn;
		rideNotReplace = rideNotReplaceIn;
		onlyOnSurface = onlyOnSurfaceIn;
		onlyBelowSurface = onlyBelowSurfaceIn;
		onlyBelowSpecificY = onlyBelowSpecificYIn;
		specificY = specificYIn;

		GlobalVariables.globalSAMs.add(this);
		if (!GlobalVariables.activeSAMEntityTypes.contains(fromEntityType)) {
			GlobalVariables.activeSAMEntityTypes.add(fromEntityType);
		}
	}

	public boolean isAllowedSpawnSource(boolean isFromSpawner) {
		if (onlyFromSpawner) {
			return isFromSpawner;
		}
		if (isFromSpawner) {
			return alsoFromSpawner;
		}

		return true;
	}

	public boolean canReplaceSpawnerMob(EntityType<?> spawnerMobType, Level level, BlockPos spawnerPos) {
		if (!spawnerMobType.equals(fromEntityType) || rideNotReplace || changeChance <= 0) {
			return false;
		}

		return isAllowedSpawnSource(true) && isInAllowedDimension(level) && isInAllowedBiome(level, spawnerPos);
	}

	public boolean isInAllowedDimension(Level level) {
		if (dimensionIds.isBlank()) {
			return true;
		}
		return ConfigFunctions.isInIdList(dimensionIds, level.dimension().location().toString());
	}

	public boolean isInAllowedBiome(Level level, BlockPos pos) {
		if (biomeIds.isBlank()) {
			return true;
		}

		Holder<Biome> biome = level.getBiome(pos);
		for (String rawEntry : biomeIds.split(",")) {
			String entry = rawEntry.strip().toLowerCase(Locale.ROOT);
			if (!entry.startsWith("#")) {
				continue;
			}

			ResourceLocation tagLocation = ResourceLocation.tryParse(entry.substring(1));
			if (tagLocation != null && biome.is(TagKey.create(Registries.BIOME, tagLocation))) {
				return true;
			}
		}

		Optional<ResourceKey<Biome>> biomeKey = biome.unwrapKey();
		if (!biomeKey.isPresent()) {
			return false;
		}
		return ConfigFunctions.isInIdList(biomeIds, biomeKey.get().location().toString());
	}

	public boolean hasToEntityNearby(Level level, Vec3 pos) {
		if (noToEntityWithinRadius <= 0) {
			return false;
		}

		AABB area = new AABB(pos.x - noToEntityWithinRadius, pos.y - noToEntityWithinRadius, pos.z - noToEntityWithinRadius, pos.x + noToEntityWithinRadius, pos.y + noToEntityWithinRadius, pos.z + noToEntityWithinRadius);
		return !level.getEntitiesOfClass(Entity.class, area, entity -> entity.isAlive() && entity.getType().equals(toEntityType)).isEmpty();
	}
}
