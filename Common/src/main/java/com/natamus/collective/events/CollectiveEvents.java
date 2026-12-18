package com.natamus.collective.events;

import com.mojang.datafixers.util.Pair;
import com.natamus.collective.config.CollectiveConfigHandler;
import com.natamus.collective.data.GlobalVariables;
import com.natamus.collective.features.PlayerHeadCacheFeature;
import com.natamus.collective.features.PlayerPlacedBlocksFeature;
import com.natamus.collective.functions.BlockPosFunctions;
import com.natamus.collective.functions.EntityFunctions;
import com.natamus.collective.functions.HeadFunctions;
import com.natamus.collective.functions.SpawnEntityFunctions;
import com.natamus.collective.objects.SAMObject;
import com.natamus.collective.services.Services;
import com.natamus.collective.util.CollectiveReference;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlayerHeadItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class CollectiveEvents {
	public static WeakHashMap<ServerLevel, List<Entity>> entitiesToSpawn = new WeakHashMap<>();
	public static WeakHashMap<ServerLevel, WeakHashMap<Entity, Entity>> entitiesToRide = new WeakHashMap<>();

	public static CopyOnWriteArrayList<Pair<Integer, Runnable>> scheduledServerRunnables = new CopyOnWriteArrayList<>();

	public static void onWorldUnload(Level level) {
		PlayerPlacedBlocksFeature.onWorldUnload(level);
	}

	public static void onBlockBreak(Level level, BlockPos pos) {
		PlayerPlacedBlocksFeature.onBlockBroken(level, pos);
	}

	public static void onWorldTick(ServerLevel serverLevel) {
		PlayerPlacedBlocksFeature.onWorldTick(serverLevel);

		if (!entitiesToSpawn.computeIfAbsent(serverLevel, k -> new ArrayList<>()).isEmpty()) {
			Entity entityToSpawn = entitiesToSpawn.get(serverLevel).get(0);

			serverLevel.addFreshEntityWithPassengers(entityToSpawn);

			if (entitiesToRide.computeIfAbsent(serverLevel, k -> new WeakHashMap<>()).containsKey(entityToSpawn)) {
				Entity rider = entitiesToRide.get(serverLevel).get(entityToSpawn);

				rider.startRiding(entityToSpawn);

				entitiesToRide.get(serverLevel).remove(entityToSpawn);
			}

			entitiesToSpawn.get(serverLevel).remove(0);
		}
	}

	public static void onServerTick(MinecraftServer minecraftServer) {
		int serverTickCount = minecraftServer.getTickCount();
		for (Pair<Integer, Runnable> pair : scheduledServerRunnables) {
			if (pair.getFirst() <= serverTickCount) {
				minecraftServer.execute(new TickTask(serverTickCount, pair.getSecond()));
				scheduledServerRunnables.remove(pair);
			}
		}
	}

	public static boolean onEntityJoinLevel(Level level, Entity entity) {
		if (!(entity instanceof LivingEntity)) {
			return true;
		}

		if (entity instanceof Player player) {
			if (PlayerHeadCacheFeature.isHeadCachingEnabled()) {
				PlayerHeadCacheFeature.cachePlayer(player);
			}
		}

		if (entity.isRemoved()) {
			return true;
		}

		if (GlobalVariables.globalSAMs.isEmpty()) {
			return true;
		}

		EntityType<?> entityType = entity.getType();
		if (!GlobalVariables.activeSAMEntityTypes.contains(entityType)) {
			return true;
		}

		Set<String> tags = entity.getTags();
		if (tags.contains(CollectiveReference.MOD_ID + ".checked")) {
			return true;
		}
		entity.addTag(CollectiveReference.MOD_ID + ".checked");

		boolean isFromSpawner = tags.contains(CollectiveReference.MOD_ID + ".fromspawner");

		List<SAMObject> candidates = new ArrayList<>();
		for (SAMObject sam : GlobalVariables.globalSAMs) {
			if (sam == null) {
				continue;
			}

			if (sam.fromEntityType == null) {
				continue;
			}
			if (sam.fromEntityType.equals(entityType)) {
				if (!sam.isAllowedSpawnSource(isFromSpawner)) {
					continue;
				}
				candidates.add(sam);
			}
		}

		int size = candidates.size();
		if (size == 0) {
			return true;
		}

		Vec3 eVec = entity.position();
		boolean isAgeable = entity instanceof AgeableMob;
		boolean isOnSurface = BlockPosFunctions.isOnSurface(level, eVec);
		boolean isBabyZombie = entity instanceof Zombie zombie && zombie.isBaby();

		for (SAMObject sam : candidates) {
			double roll = GlobalVariables.random.nextDouble();
			if (roll > sam.changeChance) {
				continue;
			}

			if (sam.onlyOnSurface) {
				if (!isOnSurface) {
					continue;
				}
			}
			else if (sam.onlyBelowSurface) {
				if (isOnSurface) {
					continue;
				}
			}

			if (sam.onlyBelowSpecificY) {
				if (eVec.y >= sam.specificY) {
					continue;
				}
			}

			if (!sam.isInAllowedDimension(level)) {
				continue;
			}
			if (!sam.isInAllowedBiome(level, entity.blockPosition())) {
				continue;
			}
			if (sam.hasToEntityNearby(level, eVec)) {
				continue;
			}

			Entity to = sam.toEntityType.create(level);
			if (to == null) {
				return true;
			}

			if (isBabyZombie && !sam.rideNotReplace && !(to instanceof Zombie)) {
				continue;
			}

			to.setPos(eVec.x, eVec.y, eVec.z);

			if (isAgeable && to instanceof AgeableMob ageableMob) {
				ageableMob.setAge(((AgeableMob)entity).getAge());
				to = ageableMob;
			}

			if (isBabyZombie && to instanceof Zombie toZombie) {
				toZombie.setBaby(true);
			}

			boolean ignoreMainhand = false;
			if (sam.itemToHold != null) {
				if (to instanceof LivingEntity livingEntity) {
					if (!livingEntity.getMainHandItem().getItem().equals(sam.itemToHold)) {
						livingEntity.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(sam.itemToHold, 1));
						ignoreMainhand = true;
					}
				}
			}

			boolean ride = false;
			if (EntityFunctions.isHorse(to) && sam.rideNotReplace) {
				AbstractHorse abstractHorse = (AbstractHorse)to;
				abstractHorse.setTamed(true);

				ride = true;
			}
			else {
				if (CollectiveConfigHandler.transferItemsBetweenReplacedEntities) {
					EntityFunctions.transferItemsBetweenEntities(entity, to, ignoreMainhand);
				}
				EntityFunctions.transferSpawnStateBetweenEntities(entity, to);
			}

			if (!(level instanceof ServerLevel serverLevel)) {
				return true;
			}

			if (to instanceof ZombieVillager zombieVillager) {
				zombieVillager.setVillagerData(zombieVillager.getVillagerData().setType(VillagerType.byBiome(serverLevel.getBiome(zombieVillager.blockPosition()))));
			}

			if (ride) {
				SpawnEntityFunctions.startRidingEntityOnNextTick(serverLevel, to, entity);
			}
			else {
				entity.remove(RemovalReason.DISCARDED);

				if (to instanceof LivingEntity livingTo) {
					Services.EVENTTRIGGER.triggerLivingConversionEvent((LivingEntity)entity, livingTo);
				}
			}

			to.addTag(CollectiveReference.MOD_ID + ".checked");
			SpawnEntityFunctions.spawnEntityOnNextTick(serverLevel, to);

			return ride;
		}

		return true;
	}

	public static boolean onEntityBlockPlace(Level level, BlockPos pos, BlockState state, LivingEntity entity, ItemStack itemStack) {
		if (level.isClientSide) {
			return true;
		}

		if (!(entity instanceof Player)) {
			return true;
		}

		if (!(itemStack.getItem() instanceof PlayerHeadItem)) {
			return true;
		}
		String itemName = itemStack.getHoverName().getString();
		if (!itemName.contains("'s Head")) {
			return true;
		}

		CompoundTag skullOwner = itemStack.getTagElement("SkullOwner");
		if (skullOwner == null) {
			return true;
		}

		int[] idIntArray = skullOwner.getIntArray("Id");
		if (idIntArray.length == 0 || idIntArray[0] != -1) {
			return true;
		}

		String headName = itemName.replace("'s Head", "");

		CompoundTag skullOwnerCompoundTag = HeadFunctions.getSkullOwnerCompoundTag((ServerLevel)level, headName);
		if (skullOwnerCompoundTag == null) {
			return true;
		}

		itemStack.addTagElement("SkullOwner", skullOwnerCompoundTag);
		return false;
	}
}