package com.natamus.collective.functions;

import com.natamus.collective.services.Services;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class ModSlotFunctions {
	private static final String curiosSlotPrefix = "curios:";
	private static final String curiosCosmeticSlotPrefix = "curios_cosmetic:";
	private static final String trinketsSlotPrefix = "trinkets:";
	private static final String accessoriesSlotPrefix = "accessories:";
	private static final String accessoriesCosmeticSlotPrefix = "accessories_cosmetic:";
	private static final List<String> modSlotPrefixes = List.of(curiosSlotPrefix, curiosCosmeticSlotPrefix, trinketsSlotPrefix, accessoriesSlotPrefix, accessoriesCosmeticSlotPrefix);
	private static final List<String> modSlotModIds = List.of("curios", "trinkets", "accessories");

	public static boolean isModSlotLine(String line) {
		String strippedLine = line.strip();

		for (String modSlotPrefix : modSlotPrefixes) {
			if (strippedLine.startsWith("'" + modSlotPrefix)) {
				return true;
			}
		}

		return false;
	}

	private static boolean isModSlotModLoaded() {
		for (String modId : modSlotModIds) {
			if (Services.MODLOADER.isModLoaded(modId)) {
				return true;
			}
		}

		return false;
	}

	public static String getGearStringWithoutModSlots(String gearString) {
		return joinGearStringLines(gearString, false);
	}

	public static String getModSlotGearString(String gearString) {
		return joinGearStringLines(gearString, true);
	}

	private static String joinGearStringLines(String gearString, boolean modSlotLines) {
		StringBuilder joinedGearString = new StringBuilder();

		for (String line : gearString.split("\\R")) {
			if (isModSlotLine(line) != modSlotLines) {
				continue;
			}

			if (!joinedGearString.isEmpty()) {
				joinedGearString.append("\n");
			}
			joinedGearString.append(line);
		}

		return joinedGearString.toString();
	}

	public static String getModSlotGearStringFromPlayer(Player player) {
		if (!isModSlotModLoaded()) {
			return "";
		}

		return getModSlotGearStringFromPlayerTag(player.saveWithoutId(new CompoundTag()));
	}

	public static String getModSlotGearStringFromPlayerTag(CompoundTag playerTag) {
		List<String> modSlotLines = new ArrayList<>();
		modSlotLines.addAll(getCuriosLines(playerTag));
		modSlotLines.addAll(getTrinketsLines(playerTag));
		modSlotLines.addAll(getAccessoriesLines(playerTag));

		return String.join("\n", modSlotLines);
	}

	private static List<String> getCuriosLines(CompoundTag playerTag) {
		List<String> curiosLines = new ArrayList<>();

		ListTag curiosEntries = playerTag.getCompound("ForgeCaps").getCompound("curios:inventory").getList("Curios", Tag.TAG_COMPOUND);
		for (int i = 0; i < curiosEntries.size(); i++) {
			CompoundTag curiosEntry = curiosEntries.getCompound(i);
			String curioSlot = curiosEntry.getString("Identifier");
			if (curioSlot.isEmpty()) {
				continue;
			}

			CompoundTag curioStacksHandler = curiosEntry.getCompound("StacksHandler");
			curiosLines.addAll(getSlottedItemLines(curiosSlotPrefix + curioSlot, curioStacksHandler.getCompound("Stacks").getList("Items", Tag.TAG_COMPOUND)));
			curiosLines.addAll(getSlottedItemLines(curiosCosmeticSlotPrefix + curioSlot, curioStacksHandler.getCompound("Cosmetics").getList("Items", Tag.TAG_COMPOUND)));
		}

		return curiosLines;
	}

	private static List<String> getTrinketsLines(CompoundTag playerTag) {
		List<String> trinketsLines = new ArrayList<>();

		CompoundTag trinketGroups = playerTag.getCompound("cardinal_components").getCompound("trinkets:trinkets");
		for (String trinketGroup : trinketGroups.getAllKeys()) {
			CompoundTag trinketSlots = trinketGroups.getCompound(trinketGroup);
			for (String trinketSlot : trinketSlots.getAllKeys()) {
				ListTag trinketItems = trinketSlots.getCompound(trinketSlot).getList("Items", Tag.TAG_COMPOUND);
				trinketsLines.addAll(getIndexedItemLines(trinketsSlotPrefix + trinketGroup + "/" + trinketSlot, trinketItems));
			}
		}

		return trinketsLines;
	}

	private static List<String> getAccessoriesLines(CompoundTag playerTag) {
		List<String> accessoriesLines = new ArrayList<>();

		CompoundTag accessoriesContainers = playerTag.getCompound("fabric:attachments").getCompound("accessories:inventory_holder").getCompound("AccessoriesContainers");
		for (String accessorySlot : accessoriesContainers.getAllKeys()) {
			CompoundTag accessoriesContainer = accessoriesContainers.getCompound(accessorySlot);
			accessoriesLines.addAll(getSlottedItemLines(accessoriesSlotPrefix + accessorySlot, accessoriesContainer.getList("Items", Tag.TAG_COMPOUND)));
			accessoriesLines.addAll(getSlottedItemLines(accessoriesCosmeticSlotPrefix + accessorySlot, accessoriesContainer.getList("Cosmetics", Tag.TAG_COMPOUND)));
		}

		return accessoriesLines;
	}

	private static List<String> getIndexedItemLines(String slotName, ListTag itemTags) {
		List<String> itemLines = new ArrayList<>();

		for (int slotIndex = 0; slotIndex < itemTags.size(); slotIndex++) {
			ItemStack itemStack = ItemStack.of(itemTags.getCompound(slotIndex));
			if (!itemStack.isEmpty()) {
				itemLines.add(getModSlotLine(slotName + ":" + slotIndex, itemStack));
			}
		}

		return itemLines;
	}

	private static List<String> getSlottedItemLines(String slotName, ListTag itemTags) {
		List<String> itemLines = new ArrayList<>();

		for (int i = 0; i < itemTags.size(); i++) {
			CompoundTag itemTag = itemTags.getCompound(i);

			ItemStack itemStack = ItemStack.of(itemTag);
			if (!itemStack.isEmpty()) {
				itemLines.add(getModSlotLine(slotName + ":" + itemTag.getInt("Slot"), itemStack));
			}
		}

		return itemLines;
	}

	public static String getModSlotLine(String slotKey, ItemStack itemStack) {
		String itemData = ItemFunctions.getNBTStringFromItemStack(itemStack).replaceAll("[\\r\\n]", "|n").replace("'", "‵");
		return "'" + slotKey + "' : '" + itemData + "',";
	}

	public static List<ItemStack> getModSlotItems(String modSlotGearString) {
		List<ItemStack> modSlotItems = new ArrayList<>();

		for (ItemStack itemStack : getModSlotItemMap(modSlotGearString).values()) {
			if (!itemStack.isEmpty()) {
				modSlotItems.add(itemStack);
			}
		}

		return modSlotItems;
	}

	private static HashMap<String, ItemStack> getModSlotItemMap(String modSlotGearString) {
		if (modSlotGearString.isEmpty()) {
			return new HashMap<>();
		}

		return GearFunctions.getHashMapFromGearString(modSlotGearString);
	}

	public static List<String> getModSlotCommands(String modSlotGearString) {
		List<String> modSlotCommands = new ArrayList<>();

		HashMap<String, ItemStack> modSlotItems = getModSlotItemMap(modSlotGearString);
		for (String slotKey : modSlotItems.keySet()) {
			ItemStack itemStack = modSlotItems.get(slotKey);
			if (itemStack.isEmpty()) {
				continue;
			}

			String modSlotCommand = getModSlotCommand(slotKey, getItemArgument(itemStack), itemStack.getCount());
			if (!modSlotCommand.isEmpty()) {
				modSlotCommands.add(modSlotCommand);
			}
		}

		return modSlotCommands;
	}

	private static String getModSlotCommand(String slotKey, String itemArgument, int count) {
		int indexSeparator = slotKey.lastIndexOf(":");
		if (indexSeparator < 0) {
			return "";
		}

		String slotIndex = slotKey.substring(indexSeparator + 1);
		if (!NumberFunctions.isNumeric(slotIndex)) {
			return "";
		}

		if (slotKey.startsWith(curiosSlotPrefix)) {
			String curioSlot = slotKey.substring(curiosSlotPrefix.length(), indexSeparator);
			return "curios replace " + curioSlot + " " + slotIndex + " @s with " + itemArgument + " " + count;
		}

		if (slotKey.startsWith(trinketsSlotPrefix)) {
			String[] groupAndSlot = slotKey.substring(trinketsSlotPrefix.length(), indexSeparator).split("/");
			if (groupAndSlot.length != 2) {
				return "";
			}

			return "trinkets set " + groupAndSlot[0] + " " + groupAndSlot[1] + " " + slotIndex + " " + itemArgument; // Trinkets' own count argument throws, so a trinket is always placed as one item.
		}

		return "";
	}

	public static String getItemArgument(ItemStack itemStack) {
		return new ItemInput(itemStack.getItemHolder(), itemStack.getTag()).serialize();
	}

	public static void setPlayerModSlotGearFromString(ServerPlayer serverPlayer, String modSlotGearString) {
		if (modSlotGearString.isEmpty()) {
			return;
		}

		ServerLevel serverLevel = serverPlayer.serverLevel();
		MinecraftServer minecraftServer = serverLevel.getServer();
		CommandSourceStack commandSource = minecraftServer.createCommandSourceStack().withEntity(serverPlayer).withPosition(serverPlayer.position()).withRotation(serverPlayer.getRotationVector()).withLevel(serverLevel).withSuppressedOutput();

		for (String modSlotCommand : getModSlotCommands(modSlotGearString)) {
			minecraftServer.getCommands().performPrefixedCommand(commandSource, modSlotCommand);
		}

		giveModSlotItemsNotPlaced(serverPlayer, modSlotGearString);
	}

	private static void giveModSlotItemsNotPlaced(ServerPlayer serverPlayer, String modSlotGearString) {
		HashMap<String, ItemStack> backupItems = getModSlotItemMap(modSlotGearString);
		HashMap<String, ItemStack> placedItems = getModSlotItemMap(getModSlotGearStringFromPlayer(serverPlayer));

		for (String slotKey : backupItems.keySet()) {
			ItemStack itemStackNotPlaced = getItemStackNotPlaced(backupItems.get(slotKey), placedItems.get(slotKey));
			if (!itemStackNotPlaced.isEmpty()) {
				ItemFunctions.giveOrDropItemStack(serverPlayer, itemStackNotPlaced);
			}
		}
	}

	private static ItemStack getItemStackNotPlaced(ItemStack backupItemStack, ItemStack placedItemStack) {
		if (placedItemStack == null || !ItemStack.isSameItemSameTags(backupItemStack, placedItemStack)) {
			return backupItemStack.copy();
		}

		return backupItemStack.copyWithCount(backupItemStack.getCount() - placedItemStack.getCount());
	}
}
