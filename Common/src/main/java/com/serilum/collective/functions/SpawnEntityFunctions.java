package com.serilum.collective.functions;

import com.serilum.collective.events.CollectiveEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.WeakHashMap;

public class SpawnEntityFunctions {
	public static void spawnEntityOnNextTick(ServerLevel serverLevel, Entity entity) {
		CollectiveEvents.entitiesToSpawn.computeIfAbsent(serverLevel, k -> new ArrayList<>()).add(entity);
	}

	public static void startRidingEntityOnNextTick(ServerLevel serverLevel, Entity ridden, Entity rider) {
		CollectiveEvents.entitiesToRide.computeIfAbsent(serverLevel, k -> new WeakHashMap<>()).put(ridden, rider);
	}
}
