package com.serilum.collective.functions;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.serilum.collective.data.Constants;
import com.serilum.collective.util.CollectiveReference;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayer.RespawnConfig;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Predicate;

public class PlayerFunctions {
	public static boolean respawnPlayer(Level level, Player player) {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return false;
		}

		MinecraftServer server = level.getServer();

		if (serverPlayer.wonGame) {
			serverPlayer.wonGame = false;
			serverPlayer = server.getPlayerList().respawn(serverPlayer, true, Entity.RemovalReason.CHANGED_DIMENSION);
			attachRespawnedPlayerToConnection(serverPlayer);
			CriteriaTriggers.CHANGED_DIMENSION.trigger(serverPlayer, Level.END, Level.OVERWORLD);
		}
		else if (serverPlayer.getHealth() <= 0.0F || serverPlayer.isSpectator()) {
			attachRespawnedPlayerToConnection(server.getPlayerList().respawn(serverPlayer, false, Entity.RemovalReason.KILLED));
		}

		return true;
	}

	private static void attachRespawnedPlayerToConnection(ServerPlayer respawnedPlayer) {
		respawnedPlayer.connection.player = respawnedPlayer;
		respawnedPlayer.connection.resetPosition();
	}

	public static Player matchPlayer(Player player, String other) {
		return matchPlayer(player.level(), other);
	}
	public static Player matchPlayer(Level level, String other) {
		List<? extends Player> players = level.players();

		for (Player onlinePlayer : players) {
			if (onlinePlayer.getName().getString().toLowerCase().equals(other)) {
				return onlinePlayer;
			}
		}
		return null;
	}

	public static boolean isHoldingWater(Player player) {
		return player.getItemInHand(InteractionHand.OFF_HAND).getItem().equals(Items.WATER_BUCKET) || player.getItemInHand(InteractionHand.MAIN_HAND).getItem().equals(Items.WATER_BUCKET);
	}

	public static boolean hasItemInInventory(Player player, Item item) {
		return hasItemInInventory(player, itemStack -> itemStack.is(item));
	}
	public static boolean hasItemInInventory(Player player, Predicate<ItemStack> isWantedItem) {
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack itemStack = inventory.getItem(slot);
			if (isWantedItem.test(itemStack) || isInBundle(itemStack, isWantedItem)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isInBundle(ItemStack bundleStack, Predicate<ItemStack> isWantedItem) {
		BundleContents bundleContents = bundleStack.get(DataComponents.BUNDLE_CONTENTS);
		if (bundleContents == null) {
			return false;
		}

		for (ItemStackTemplate bundledItem : bundleContents.items()) {
			ItemStack bundledStack = bundledItem.create();
			if (isWantedItem.test(bundledStack) || isInBundle(bundledStack, isWantedItem)) {
				return true;
			}
		}
		return false;
	}

	public static boolean isJoiningWorldForTheFirstTime(Player player, String modId) {
		return isJoiningWorldForTheFirstTime(player, modId, false);
	}
	public static boolean isJoiningWorldForTheFirstTime(Player player, String modId, boolean mustHaveEmptyInventory) {
		return isJoiningWorldForTheFirstTime(player, modId, mustHaveEmptyInventory, true);
	}
	public static boolean isJoiningWorldForTheFirstTime(Player player, String modId, boolean mustHaveEmptyInventory, boolean mustBeCloseToSpawn) {
		String firstJoinTag = CollectiveReference.MOD_ID + ".firstJoin." + modId;
		String playerName = player.getName().getString();

		Set<String> tags = player.entityTags();
		if (tags.contains(firstJoinTag)) {
			return false;
		}

		player.addTag(firstJoinTag);

		if (mustHaveEmptyInventory) {
			Inventory inventory = player.getInventory();
			boolean isEmpty = true;
			for (int i = 0; i < 36; i++) {
				if (!inventory.getItem(i).isEmpty()) {
					isEmpty = false;
					break;
				}
			}

			if (!isEmpty) {
				Constants.LOG.debug("[{}] Inventory of {} is not empty, first join is false.", modId, playerName);
				return false;
			}
		}

		if (mustBeCloseToSpawn) {
			Level level = player.level();
			ServerLevel serverLevel = (ServerLevel) level;
			ServerPlayer serverPlayer = (ServerPlayer) player;

			LevelData.RespawnData respawnData = serverLevel.getRespawnData();
			GlobalPos globalSpawnPos = respawnData.globalPos();

			ResourceKey<Level> spawnDimension = globalSpawnPos.dimension();
			BlockPos spawnPos = globalSpawnPos.pos();

			ServerPlayer.RespawnConfig respawnConfig = serverPlayer.getRespawnConfig();
			if (respawnConfig != null) {
				LevelData.RespawnData respawnConfigRespawnData = respawnConfig.respawnData();

				spawnDimension = respawnConfigRespawnData.dimension();
				spawnPos = respawnConfigRespawnData.pos();
			}

			Constants.LOG.debug("[{}] Checking for first join of {} with spawn position: {}", modId, playerName, spawnPos.toShortString());

			if (!spawnDimension.equals(player.level().dimension())) {
				return false;
			}

			BlockPos playerPos = player.blockPosition();
			BlockPos checkPos = new BlockPos(playerPos.getX(), spawnPos.getY(), playerPos.getZ());

			int spawnRadius = serverLevel.getGameRules().get(GameRules.RESPAWN_RADIUS);
			Constants.LOG.debug("[{}] Checking for first join of {} with spawn radius: {}", modId, playerName, spawnRadius);

			int checkRadius = Math.max(spawnRadius * 2, 1);
			return checkPos.closerThan(spawnPos, checkRadius);
		}

		return true;
	}

	public static BlockPos getSpawnPoint(Level level, Player player) {
		Vec3 spawnVec = getSpawnVec(level, player);
		return BlockPos.containing(spawnVec.x, spawnVec.y, spawnVec.z);
	}
	public static Vec3 getSpawnVec(Level level, Player player) {
		ServerPlayer serverPlayer = (ServerPlayer)player;
		ServerLevel serverLevel = (ServerLevel)level;

		LevelData.RespawnData respawnData = serverLevel.getRespawnData();
		GlobalPos globalRespawnPos = respawnData.globalPos();

		BlockPos respawnLocation = globalRespawnPos.pos();
		Vec3 respawnVec = new Vec3(respawnLocation.getX(), respawnLocation.getY(), respawnLocation.getZ());

		RespawnConfig respawnConfig = serverPlayer.getRespawnConfig();
		if (respawnConfig != null) {
			BlockPos bedPos = respawnConfig.respawnData().pos();
			if (bedPos != null) {
				TeleportTransition bedTransition = ((ServerPlayer) player).findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);

				Vec3 bedVec = bedTransition.position();
				BlockPos bedVecPos = BlockPos.containing(bedVec);
				Iterator<BlockPos> nearbyPositions = BlockPos.betweenClosedStream(bedVecPos.getX() - 1, bedVecPos.getY() - 1, bedVecPos.getZ() - 1, bedVecPos.getX() + 1, bedVecPos.getY() + 1, bedVecPos.getZ() + 1).iterator();
				while (nearbyPositions.hasNext()) {
					BlockPos nearbyPos = nearbyPositions.next();
					BlockState state = level.getBlockState(nearbyPos);
					Block block = state.getBlock();
					if (block instanceof BedBlock) { // Found bed
						respawnVec = bedVec;
						break;
					}
				}
			}
		}

		return respawnVec;
	}

	public static InteractionHand getOtherHand(InteractionHand hand) {
		if (hand.equals(InteractionHand.MAIN_HAND)) {
			return InteractionHand.OFF_HAND;
		}
		return InteractionHand.MAIN_HAND;
	}

	public static InteractionHand getHandHolding(Player player, ItemStack itemStack) {
		if (itemStack == player.getOffhandItem()) {
			return InteractionHand.OFF_HAND;
		}
		return InteractionHand.MAIN_HAND;
	}

	// Player Gear Functions
	public static String getPlayerGearString(Player player) {
		Level level = player.level();
		StringBuilder gearConfig = new StringBuilder();

		ItemStack offhand = player.getItemBySlot(EquipmentSlot.OFFHAND);
		if (!offhand.isEmpty()) {
			String nbtString = ItemFunctions.getNBTStringFromItemStack(level, offhand);
			gearConfig.append("'offhand'" + " : " + "'").append(nbtString).append("',");
		}
		else {
			gearConfig.append("'offhand'" + " : " + "'',");
		}

		ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
		if (!head.isEmpty()) {
			String nbtString = ItemFunctions.getNBTStringFromItemStack(level, head);
			gearConfig.append("\n" + "'head'" + " : " + "'").append(nbtString).append("',");
		}
		else {
			gearConfig.append("\n" + "'head'" + " : " + "'',");
		}

		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		if (!chest.isEmpty()) {
			String nbtString = ItemFunctions.getNBTStringFromItemStack(level, chest);
			gearConfig.append("\n" + "'chest'" + " : " + "'").append(nbtString).append("',");
		}
		else {
			gearConfig.append("\n" + "'chest'" + " : " + "'',");
		}

		ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
		if (!legs.isEmpty()) {
			String nbtString = ItemFunctions.getNBTStringFromItemStack(level, legs);
			gearConfig.append("\n" + "'legs'" + " : " + "'").append(nbtString).append("',");
		}
		else {
			gearConfig.append("\n" + "'legs'" + " : " + "'',");
		}

		ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
		if (!feet.isEmpty()) {
			String nbtString = ItemFunctions.getNBTStringFromItemStack(level, feet);
			gearConfig.append("\n" + "'feet'" + " : " + "'").append(nbtString).append("',");
		}
		else {
			gearConfig.append("\n" + "'feet'" + " : " + "'',");
		}

		Inventory inventory = player.getInventory();
		for (int i=0; i < 36; i++) {
			ItemStack slot = inventory.getItem(i);
			if (!slot.isEmpty()) {
				String nbtString = ItemFunctions.getNBTStringFromItemStack(level, slot);
				gearConfig.append("\n").append(i).append(" : ").append("'").append(nbtString).append("',");
			}
			else {
				gearConfig.append("\n").append(i).append(" : '',");
			}
		}

		return gearConfig.toString();
	}

	public static String getPlayerGearStringFromHashMap(Level level, HashMap<String, ItemStack> gear) {
		StringBuilder gearString = new StringBuilder();

		List<String> specialSlots = new ArrayList<>(Arrays.asList("offhand", "head", "chest", "legs", "feet"));
		for (String specialSlot : specialSlots) {
			String specialSlotString = "";
			if (gear.containsKey(specialSlot)) {
				specialSlotString = ItemFunctions.getNBTStringFromItemStack(level, gear.get(specialSlot));
			}
			if (!gearString.toString().isEmpty()) {
				gearString.append("\n");
			}
			gearString.append("'").append(specialSlot).append("'").append(" : ").append("'").append(specialSlotString).append("',");
		}

		List<ItemStack> emptyInventory = NonNullList.withSize(36, ItemStack.EMPTY);
		for (int i = 0; i < emptyInventory.size(); i++) {
			String itemString = "";
			if (gear.containsKey("" + i)) {
				itemString = ItemFunctions.getNBTStringFromItemStack(level, gear.get("" + i));
			}
			gearString.append("\n").append(i).append(" : '").append(itemString).append("',");
		}

		return gearString.toString();
	}

	public static void setPlayerGearFromString(Player player, String gearConfig) {
		Level level = player.level();
		String[] gearSplit = gearConfig.split("',[\\r\\n]+");
		int newLineCount = gearSplit.length;

		if (newLineCount < 40) {
			Constants.LOG.info("[Error] (Collective) setPlayerGearFromString: The gear config does not contain 40 lines and is invalid.");
			return;
		}

		boolean cleared = false;
		for (String line : gearSplit) {
			line = line.trim();
			if (line.endsWith(",")) {
				line = line.substring(0, line.length() - 1);
			}
			if (!line.endsWith("'")) {
				line = line + "'";
			}

			String[] lineSplit = line.split(" : ");
			if (lineSplit.length != 2) {
				Constants.LOG.info("[Error] (Collective) setPlayerGearFromString: The line {} is invalid.", line);
				return;
			}

			String slotString = lineSplit[0].replace("'", "");
			String data = lineSplit[1];
			if (data.startsWith("'")) {
				data = data.substring(1);
			}
			if (data.endsWith("'")) {
				data = data.substring(0, data.length() - 1);
			}

			if (data.length() < 2) {
				continue;
			}

			data = data.replaceAll("\r", "");

			ItemStack itemStack = ItemStack.EMPTY;
			try {
				CompoundTag compoundTag = TagParser.parseCompoundFully(data);
				itemStack = ItemFunctions.getItemStackFromCompoundTag(level, compoundTag);
			} catch (CommandSyntaxException ignored) { }

			if (itemStack.isEmpty()) {
				try {
					data = data.replace("\",\"", "|||,|||").replace(" \"", " '").replace("\" ", "' ").replace("|||,|||", "\",\"");

					CompoundTag compoundTag = TagParser.parseCompoundFully(data);
					itemStack = ItemFunctions.getItemStackFromCompoundTag(level, compoundTag);
				} catch (CommandSyntaxException ex) {
					ex.printStackTrace();
				}
			}

			if (itemStack.isEmpty()) {
				Constants.LOG.info("[Error] (Collective) setPlayerGearFromString: Unable to get the correct itemstack data from data {}", data);
				return;
			}

			if (!cleared) {
				cleared = true;
				player.getInventory().clearContent();
			}

			if (NumberFunctions.isNumeric(slotString)) {
				int slot = Integer.parseInt(slotString);
				player.getInventory().setItem(slot, itemStack);
				continue;
			}

			EquipmentSlot type;
			switch (slotString) {
				case "offhand" -> type = EquipmentSlot.OFFHAND;
				case "head" -> type = EquipmentSlot.HEAD;
				case "chest" -> type = EquipmentSlot.CHEST;
				case "legs" -> type = EquipmentSlot.LEGS;
				case "feet" -> type = EquipmentSlot.FEET;
				default -> {
					continue;
				}
			}

			player.setItemSlot(type, itemStack);
		}
	}
}
