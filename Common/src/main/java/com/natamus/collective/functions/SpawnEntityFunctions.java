package com.natamus.collective.functions;

import com.natamus.collective.data.GlobalVariables;
import com.natamus.collective.events.CollectiveEvents;
import com.natamus.collective.objects.SAMObject;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

public class SpawnEntityFunctions {
	public static void spawnEntityOnNextTick(ServerLevel serverLevel, Entity entity) {
		CollectiveEvents.entitiesToSpawn.computeIfAbsent(serverLevel, k -> new ArrayList<Entity>()).add(entity);
	}

	public static void startRidingEntityOnNextTick(ServerLevel serverLevel, Entity ridden, Entity rider) {
		CollectiveEvents.entitiesToRide.computeIfAbsent(serverLevel, k -> new WeakHashMap<Entity, Entity>()).put(ridden, rider);
	}

	public static boolean isSpawnerAreaFullWithReplacements(ServerLevel serverLevel, BaseSpawner spawner, BlockPos spawnerPos, Mob spawnerMob) {
		List<EntityType<?>> replacementTypes = getSpawnerReplacementTypes(serverLevel, spawnerPos, spawnerMob.getType());
		if (replacementTypes.isEmpty()) {
			return false;
		}

		AABB spawnerArea = new AABB(spawnerPos).inflate(spawner.spawnRange);
		int nearbyMobCount = serverLevel.getEntitiesOfClass(Entity.class, spawnerArea, entity -> entity.getClass().equals(spawnerMob.getClass()) || replacementTypes.contains(entity.getType())).size();

		for (Entity entityToSpawn : CollectiveEvents.entitiesToSpawn.getOrDefault(serverLevel, new ArrayList<>())) {
			if (replacementTypes.contains(entityToSpawn.getType()) && spawnerArea.intersects(entityToSpawn.getBoundingBox())) {
				nearbyMobCount++;
			}
		}

		return nearbyMobCount >= spawner.maxNearbyEntities;
	}

	public static List<EntityType<?>> getSpawnerReplacementTypes(ServerLevel serverLevel, BlockPos spawnerPos, EntityType<?> spawnerMobType) {
		List<EntityType<?>> replacementTypes = new ArrayList<>();

		for (SAMObject sam : GlobalVariables.globalSAMs) {
			if (sam != null && sam.canReplaceSpawnerMob(spawnerMobType, serverLevel, spawnerPos)) {
				replacementTypes.add(sam.toEntityType);
			}
		}

		return replacementTypes;
	}
}
