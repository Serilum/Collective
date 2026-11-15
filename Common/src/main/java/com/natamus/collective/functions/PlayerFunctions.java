package com.natamus.collective.functions;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.natamus.collective.data.Constants;
import com.natamus.collective.util.CollectiveReference;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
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
		if (!(player instanceof ServerPlayer serverplayer)) {
			return false;
		}

		MinecraftServer server = level.getServer();

		if (serverplayer.wonGame) {
			serverplayer.wonGame = false;
			serverplayer = server.getPlayerList().respawn(serverplayer, true, Entity.RemovalReason.CHANGED_DIMENSION);
			attachRespawnedPlayerToConnection(serverplayer);
			CriteriaTriggers.CHANGED_DIMENSION.trigger(serverplayer, Level.END, Level.OVERWORLD);
		}
		else if (serverplayer.getHealth() <= 0.0F || serverplayer.isSpectator()) {
			attachRespawnedPlayerToConnection(server.getPlayerList().respawn(serverplayer, false, Entity.RemovalReason.KILLED));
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

		for (Player onlineplayer : players) {
			if (onlineplayer.getName().getString().toLowerCase().equals(other)) {
				return onlineplayer;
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

	public static boolean isJoiningWorldForTheFirstTime(Player player, String modid) {
		return isJoiningWorldForTheFirstTime(player, modid, false);
	}
	public static boolean isJoiningWorldForTheFirstTime(Player player, String modid, boolean mustHaveEmptyInventory) {
		return isJoiningWorldForTheFirstTime(player, modid, mustHaveEmptyInventory, true);
	}
	public static boolean isJoiningWorldForTheFirstTime(Player player, String modid, boolean mustHaveEmptyInventory, boolean mustBeCloseToSpawn) {
		String firstjointag = CollectiveReference.MOD_ID + ".firstJoin." + modid;
		String playerName = player.getName().getString();

		Set<String> tags = player.entityTags();
		if (tags.contains(firstjointag)) {
			return false;
		}

		player.addTag(firstjointag);

		if (mustHaveEmptyInventory) {
			Inventory inv = player.getInventory();
			boolean isempty = true;
			for (int i = 0; i < 36; i++) {
				if (!inv.getItem(i).isEmpty()) {
					isempty = false;
					break;
				}
			}

			if (!isempty) {
				Constants.LOG.debug("[{}] Inventory of {} is not empty, first join is false.", modid, playerName);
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

			Constants.LOG.debug("[{}] Checking for first join of {} with spawn position: {}", modid, playerName, spawnPos.toShortString());

			if (!spawnDimension.equals(player.level().dimension())) {
				return false;
			}

			BlockPos playerPos = player.blockPosition();
			BlockPos checkPos = new BlockPos(playerPos.getX(), spawnPos.getY(), playerPos.getZ());

			int spawnRadius = serverLevel.getGameRules().get(GameRules.RESPAWN_RADIUS);
			Constants.LOG.debug("[{}] Checking for first join of {} with spawn radius: {}", modid, playerName, spawnRadius);

			int checkRadius = Math.max(spawnRadius * 2, 1);
			return checkPos.closerThan(spawnPos, checkRadius);
		}

		return true;
	}

	public static BlockPos getSpawnPoint(Level level, Player player) {
		Vec3 spawnvec = getSpawnVec(level, player);
		return BlockPos.containing(spawnvec.x, spawnvec.y, spawnvec.z);
	}
	public static Vec3 getSpawnVec(Level level, Player player) {
		ServerPlayer serverplayer = (ServerPlayer)player;
		ServerLevel serverLevel = (ServerLevel)level;

		LevelData.RespawnData respawnData = serverLevel.getRespawnData();
		GlobalPos globalRespawnPos = respawnData.globalPos();

		BlockPos respawnlocation = globalRespawnPos.pos(); // get spawn point
		Vec3 respawnvec = new Vec3(respawnlocation.getX(), respawnlocation.getY(), respawnlocation.getZ());

		RespawnConfig respawnConfig = serverplayer.getRespawnConfig();
		if (respawnConfig != null) {
			BlockPos bedpos = respawnConfig.respawnData().pos();
			if (bedpos != null) {
				TeleportTransition optionalbed = ((ServerPlayer) player).findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);

				Vec3 bedvec = optionalbed.position();
				BlockPos bp = BlockPos.containing(bedvec);
				Iterator<BlockPos> it = BlockPos.betweenClosedStream(bp.getX() - 1, bp.getY() - 1, bp.getZ() - 1, bp.getX() + 1, bp.getY() + 1, bp.getZ() + 1).iterator();
				while (it.hasNext()) {
					BlockPos np = it.next();
					BlockState state = level.getBlockState(np);
					Block block = state.getBlock();
					if (block instanceof BedBlock) { // Found bed
						respawnvec = bedvec;
						break;
					}
				}
			}
		}

		return respawnvec;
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
		StringBuilder skconfig = new StringBuilder();

		ItemStack offhand = player.getItemBySlot(EquipmentSlot.OFFHAND);
		if (!offhand.isEmpty()) {
			String nbtstring = ItemFunctions.getNBTStringFromItemStack(level, offhand);
			skconfig.append("'offhand'" + " : " + "'").append(nbtstring).append("',");
		}
		else {
			skconfig.append("'offhand'" + " : " + "'',");
		}

		ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
		if (!head.isEmpty()) {
			String nbtstring = ItemFunctions.getNBTStringFromItemStack(level, head);
			skconfig.append("\n" + "'head'" + " : " + "'").append(nbtstring).append("',");
		}
		else {
			skconfig.append("\n" + "'head'" + " : " + "'',");
		}

		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		if (!chest.isEmpty()) {
			String nbtstring = ItemFunctions.getNBTStringFromItemStack(level, chest);
			skconfig.append("\n" + "'chest'" + " : " + "'").append(nbtstring).append("',");
		}
		else {
			skconfig.append("\n" + "'chest'" + " : " + "'',");
		}

		ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
		if (!legs.isEmpty()) {
			String nbtstring = ItemFunctions.getNBTStringFromItemStack(level, legs);
			skconfig.append("\n" + "'legs'" + " : " + "'").append(nbtstring).append("',");
		}
		else {
			skconfig.append("\n" + "'legs'" + " : " + "'',");
		}

		ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
		if (!feet.isEmpty()) {
			String nbtstring = ItemFunctions.getNBTStringFromItemStack(level, feet);
			skconfig.append("\n" + "'feet'" + " : " + "'").append(nbtstring).append("',");
		}
		else {
			skconfig.append("\n" + "'feet'" + " : " + "'',");
		}

		Inventory inv = player.getInventory();
		for (int i=0; i < 36; i++) {
			ItemStack slot = inv.getItem(i);
			if (!slot.isEmpty()) {
				String nbtstring = ItemFunctions.getNBTStringFromItemStack(level, slot);
				skconfig.append("\n").append(i).append(" : ").append("'").append(nbtstring).append("',");
			}
			else {
				skconfig.append("\n").append(i).append(" : '',");
			}
		}

		return skconfig.toString();
	}

	public static String getPlayerGearStringFromHashMap(Level level, HashMap<String, ItemStack> gear) {
		StringBuilder gearstring = new StringBuilder();

		List<String> specialslots = new ArrayList<>(Arrays.asList("offhand", "head", "chest", "legs", "feet"));
		for (String specialslot : specialslots) {
			String specialslotstring = "";
			if (gear.containsKey(specialslot)) {
				specialslotstring = ItemFunctions.getNBTStringFromItemStack(level, gear.get(specialslot));
			}
			if (!gearstring.toString().isEmpty()) {
				gearstring.append("\n");
			}
			gearstring.append("'").append(specialslot).append("'").append(" : ").append("'").append(specialslotstring).append("',");
		}

		List<ItemStack> emptyinventory = NonNullList.withSize(36, ItemStack.EMPTY);
		for (int i = 0; i < emptyinventory.size(); i++) {
			String itemstring = "";
			if (gear.containsKey("" + i)) {
				itemstring = ItemFunctions.getNBTStringFromItemStack(level, gear.get("" + i));
			}
			gearstring.append("\n").append(i).append(" : '").append(itemstring).append("',");
		}

		return gearstring.toString();
	}

	public static void setPlayerGearFromString(Player player, String gearconfig) {
		Level level = player.level();
		String[] gearspl = gearconfig.split("',[\\r\\n]+");
		int newlinecount = gearspl.length;

		if (newlinecount < 40) {
			Constants.LOG.info("[Error] (Collective) setPlayerGearFromString: The gear config does not contain 40 lines and is invalid.");
			return;
		}

		boolean cleared = false;
		for (String line : gearspl) {
			line = line.trim();
			if (line.endsWith(",")) {
				line = line.substring(0, line.length() - 1);
			}
			if (!line.endsWith("'")) {
				line = line + "'";
			}

			String[] lspl = line.split(" : ");
			if (lspl.length != 2) {
				Constants.LOG.info("[Error] (Collective) setPlayerGearFromString: The line {} is invalid.", line);
				return;
			}

			String slotstring = lspl[0].replace("'", "");
			String data = lspl[1];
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
				itemStack = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), compoundTag).result().orElse(ItemStack.EMPTY);
			} catch (CommandSyntaxException ignored) { }

			if (itemStack.isEmpty()) {
				try {
					data = data.replace("\",\"", "|||,|||").replace(" \"", " '").replace("\" ", "' ").replace("|||,|||", "\",\"");

					CompoundTag compoundTag = TagParser.parseCompoundFully(data);
					itemStack = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), compoundTag).result().orElse(ItemStack.EMPTY);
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

			if (NumberFunctions.isNumeric(slotstring)) {
				int slot = Integer.parseInt(slotstring);
				player.getInventory().setItem(slot, itemStack);
				continue;
			}

			EquipmentSlot type;
			switch (slotstring) {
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
