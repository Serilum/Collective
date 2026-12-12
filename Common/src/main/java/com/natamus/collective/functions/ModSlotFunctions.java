package com.natamus.collective.functions;

import com.natamus.collective.services.Services;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

public class ModSlotFunctions {
	private static final String curiosSlotPrefix = "curios:";
	private static final String curiosCosmeticSlotPrefix = "curios_cosmetic:";
	private static final String trinketsSlotPrefix = "trinkets:";
	private static final String trinketsCosmeticSlotPrefix = "trinkets_cosmetic:";
	private static final List<String> modSlotPrefixes = List.of(curiosSlotPrefix, curiosCosmeticSlotPrefix, trinketsSlotPrefix, trinketsCosmeticSlotPrefix);
	private static final List<String> modSlotModIds = List.of("curios", "trinkets", "trinkets_updated");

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

		Level level = player.level();

		TagValueOutput playerOutput = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		player.saveWithoutId(playerOutput);

		return getModSlotGearStringFromPlayerTag(level, playerOutput.buildResult());
	}

	public static String getModSlotGearStringFromPlayerTag(Level level, CompoundTag playerTag) {
		List<String> modSlotLines = new ArrayList<>();
		modSlotLines.addAll(getCuriosLines(level, playerTag));
		modSlotLines.addAll(getTrinketsLines(level, playerTag));
		modSlotLines.addAll(getCardinalComponentsTrinketsLines(level, playerTag));

		return String.join("\n", modSlotLines);
	}

	private static List<String> getCuriosLines(Level level, CompoundTag playerTag) {
		List<String> curiosLines = new ArrayList<>();

		ListTag curiosEntries = playerTag.getCompoundOrEmpty("neoforge:attachments").getCompoundOrEmpty("curios:inventory").getListOrEmpty("Curios");
		for (int i = 0; i < curiosEntries.size(); i++) {
			CompoundTag curiosEntry = curiosEntries.getCompoundOrEmpty(i);
			for (String curioSlot : curiosEntry.keySet()) {
				CompoundTag curioStacksHandler = curiosEntry.getCompoundOrEmpty(curioSlot);
				curiosLines.addAll(getSlottedItemLines(level, curiosSlotPrefix + curioSlot, curioStacksHandler.getCompoundOrEmpty("Stacks").getListOrEmpty("Items")));
				curiosLines.addAll(getSlottedItemLines(level, curiosCosmeticSlotPrefix + curioSlot, curioStacksHandler.getCompoundOrEmpty("Cosmetics").getListOrEmpty("Items")));
			}
		}

		return curiosLines;
	}

	private static List<String> getTrinketsLines(Level level, CompoundTag playerTag) {
		List<String> trinketsLines = new ArrayList<>();

		CompoundTag trinketInventories = playerTag.getCompoundOrEmpty("trinkets");
		for (String trinketSlot : trinketInventories.keySet()) {
			CompoundTag trinketInventory = trinketInventories.getCompoundOrEmpty(trinketSlot);
			trinketsLines.addAll(getSlottedItemLines(level, trinketsSlotPrefix + trinketSlot, trinketInventory.getListOrEmpty("Items")));
			trinketsLines.addAll(getSlottedItemLines(level, trinketsCosmeticSlotPrefix + trinketSlot, trinketInventory.getListOrEmpty("cosmetic")));
		}

		return trinketsLines;
	}

	private static List<String> getCardinalComponentsTrinketsLines(Level level, CompoundTag playerTag) {
		List<String> trinketsLines = new ArrayList<>();

		CompoundTag trinketGroups = playerTag.getCompoundOrEmpty("cardinal_components").getCompoundOrEmpty("trinkets:trinkets");
		for (String trinketGroup : trinketGroups.keySet()) {
			CompoundTag trinketSlots = trinketGroups.getCompoundOrEmpty(trinketGroup);
			for (String trinketSlot : trinketSlots.keySet()) {
				ListTag trinketItems = trinketSlots.getCompoundOrEmpty(trinketSlot).getListOrEmpty("Items");
				trinketsLines.addAll(getIndexedItemLines(level, trinketsSlotPrefix + trinketGroup + "/" + trinketSlot, trinketItems));
			}
		}

		return trinketsLines;
	}

	private static List<String> getIndexedItemLines(Level level, String slotName, ListTag itemTags) {
		List<String> itemLines = new ArrayList<>();

		for (int slotIndex = 0; slotIndex < itemTags.size(); slotIndex++) {
			ItemStack itemStack = parseItemStack(level, itemTags.getCompoundOrEmpty(slotIndex));
			if (!itemStack.isEmpty()) {
				itemLines.add(getModSlotLine(level, slotName + ":" + slotIndex, itemStack));
			}
		}

		return itemLines;
	}

	private static List<String> getSlottedItemLines(Level level, String slotName, ListTag itemTags) {
		List<String> itemLines = new ArrayList<>();

		for (int i = 0; i < itemTags.size(); i++) {
			CompoundTag itemTag = itemTags.getCompoundOrEmpty(i);
			int slotIndex = itemTag.getIntOr("Slot", -1);

			ItemStack itemStack = parseItemStack(level, itemTag);
			if (slotIndex >= 0 && !itemStack.isEmpty()) {
				itemLines.add(getModSlotLine(level, slotName + ":" + slotIndex, itemStack));
			}
		}

		return itemLines;
	}

	private static ItemStack parseItemStack(Level level, CompoundTag itemTag) {
		if (itemTag.isEmpty()) {
			return ItemStack.EMPTY;
		}

		Optional<ItemStack> itemStack = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), itemTag).result();
		if (itemStack.isEmpty()) {
			return ItemStack.EMPTY;
		}

		return itemStack.get();
	}

	public static String getModSlotLine(Level level, String slotKey, ItemStack itemStack) {
		String itemData = ItemFunctions.getNBTStringFromItemStack(level, itemStack).replaceAll("[\\r\\n]", "|n").replace("'", "‵");
		return "'" + slotKey + "' : '" + itemData + "',";
	}

	public static List<ItemStack> getModSlotItems(Level level, String modSlotGearString) {
		List<ItemStack> modSlotItems = new ArrayList<>();

		for (ItemStack itemStack : getModSlotItemMap(level, modSlotGearString).values()) {
			if (!itemStack.isEmpty()) {
				modSlotItems.add(itemStack);
			}
		}

		return modSlotItems;
	}

	private static HashMap<String, ItemStack> getModSlotItemMap(Level level, String modSlotGearString) {
		if (modSlotGearString.isEmpty()) {
			return new HashMap<>();
		}

		return GearFunctions.getHashMapFromGearString(level, modSlotGearString);
	}

	public static List<String> getModSlotCommands(Level level, String modSlotGearString) {
		List<String> modSlotCommands = new ArrayList<>();

		HashMap<String, ItemStack> modSlotItems = getModSlotItemMap(level, modSlotGearString);
		for (String slotKey : modSlotItems.keySet()) {
			ItemStack itemStack = modSlotItems.get(slotKey);
			if (itemStack.isEmpty()) {
				continue;
			}

			String modSlotCommand = getModSlotCommand(slotKey, getItemArgument(level, itemStack), itemStack.getCount());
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
			String trinketSlot = slotKey.substring(trinketsSlotPrefix.length(), indexSeparator);
			return getTrinketsCommand(trinketSlot, slotIndex, itemArgument, count);
		}

		return "";
	}

	private static String getTrinketsCommand(String trinketSlot, String slotIndex, String itemArgument, int count) {
		if (Services.MODLOADER.isModLoaded("trinkets_updated")) {
			return "trinkets @s " + trinketSlot + " set " + slotIndex + " " + itemArgument + " " + count;
		}

		String[] groupAndSlot = trinketSlot.split("/");
		if (groupAndSlot.length != 2) {
			return "";
		}

		return "trinkets set " + groupAndSlot[0] + " " + groupAndSlot[1] + " " + slotIndex + " " + itemArgument; // Trinkets' own count argument throws, so a trinket is always placed as one item.
	}

	public static String getItemArgument(Level level, ItemStack itemStack) {
		StringBuilder itemArgument = new StringBuilder(level.registryAccess().lookupOrThrow(Registries.ITEM).getKey(itemStack.getItem()).toString());

		RegistryOps<Tag> registryOps = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		DataComponentPatch.SplitResult componentChanges = itemStack.getComponentsPatch().split();

		List<String> componentArguments = new ArrayList<>();
		for (TypedDataComponent<?> component : componentChanges.added()) {
			Identifier componentKey = level.registryAccess().lookupOrThrow(Registries.DATA_COMPONENT_TYPE).getKey(component.type());
			Optional<Tag> encodedComponent = component.encodeValue(registryOps).result();
			if (componentKey == null || encodedComponent.isEmpty()) {
				continue;
			}

			componentArguments.add(componentKey + "=" + encodedComponent.get());
		}

		for (DataComponentType<?> removedComponentType : componentChanges.removed()) {
			Identifier componentKey = level.registryAccess().lookupOrThrow(Registries.DATA_COMPONENT_TYPE).getKey(removedComponentType);
			if (componentKey != null) {
				componentArguments.add("!" + componentKey);
			}
		}

		if (!componentArguments.isEmpty()) {
			itemArgument.append("[").append(String.join(",", componentArguments)).append("]");
		}

		return itemArgument.toString();
	}

	public static void setPlayerModSlotGearFromString(ServerPlayer serverPlayer, String modSlotGearString) {
		if (modSlotGearString.isEmpty()) {
			return;
		}

		ServerLevel serverLevel = serverPlayer.level();
		MinecraftServer minecraftServer = serverLevel.getServer();
		CommandSourceStack commandSource = minecraftServer.createCommandSourceStack().withEntity(serverPlayer).withPosition(serverPlayer.position()).withRotation(serverPlayer.getRotationVector()).withLevel(serverLevel).withSuppressedOutput();

		for (String modSlotCommand : getModSlotCommands(serverLevel, modSlotGearString)) {
			minecraftServer.getCommands().performPrefixedCommand(commandSource, modSlotCommand);
		}

		TaskFunctions.enqueueCollectiveServerTask(minecraftServer, () -> giveModSlotItemsNotPlaced(serverPlayer, modSlotGearString), 0);
	}

	private static void giveModSlotItemsNotPlaced(ServerPlayer serverPlayer, String modSlotGearString) {
		ServerLevel serverLevel = serverPlayer.level();
		HashMap<String, ItemStack> backupItems = getModSlotItemMap(serverLevel, modSlotGearString);
		HashMap<String, ItemStack> placedItems = getModSlotItemMap(serverLevel, getModSlotGearStringFromPlayer(serverPlayer));

		for (String slotKey : backupItems.keySet()) {
			ItemStack itemStackNotPlaced = getItemStackNotPlaced(backupItems.get(slotKey), placedItems.get(slotKey));
			if (!itemStackNotPlaced.isEmpty()) {
				ItemFunctions.giveOrDropItemStack(serverPlayer, itemStackNotPlaced);
			}
		}
	}

	private static ItemStack getItemStackNotPlaced(ItemStack backupItemStack, ItemStack placedItemStack) {
		if (placedItemStack == null || !ItemStack.isSameItemSameComponents(backupItemStack, placedItemStack)) {
			return backupItemStack.copy();
		}

		return backupItemStack.copyWithCount(backupItemStack.getCount() - placedItemStack.getCount());
	}
}
