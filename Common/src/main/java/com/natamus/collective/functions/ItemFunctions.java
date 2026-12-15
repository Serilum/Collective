package com.natamus.collective.functions;

import com.mojang.serialization.Dynamic;
import com.natamus.collective.data.GlobalVariables;
import com.natamus.collective.fakeplayer.FakePlayer;
import com.natamus.collective.fakeplayer.FakePlayerFactory;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Prediction;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;
import java.lang.ref.WeakReference;
import java.util.*;
import java.util.Map.Entry;

public class ItemFunctions {
	private static final int minecraft1201DataVersion = 3465;
	private static WeakReference<MinecraftServer> entityDropsServer = new WeakReference<>(null);

	public static void generateEntityDropsFromLootTable(Level level) {
		MinecraftServer server = level.getServer();
		if (server == null) {
			return;
		}

		GlobalVariables.entitydrops = new HashMap<>();
		GlobalVariables.entityDropStacks = new HashMap<>();
		GlobalVariables.entityPlayerKillDropStacks = new HashMap<>();

		FakePlayer fakePlayer = getLootingFakePlayer((ServerLevel)level);
		for (EntityType<?> type : getEntityTypes(level)) {
			generateEntityTypeDrops((ServerLevel)level, fakePlayer, type);
		}
	}

	public static void generateEntityDropsFromLootTableOverTime(ServerLevel serverLevel) {
		MinecraftServer server = serverLevel.getServer();
		if (server.equals(entityDropsServer.get())) {
			return;
		}
		entityDropsServer = new WeakReference<>(server);

		GlobalVariables.entitydrops = new HashMap<>();
		GlobalVariables.entityDropStacks = new HashMap<>();
		GlobalVariables.entityPlayerKillDropStacks = new HashMap<>();

		List<EntityType<?>> entityTypesToScan = getEntityTypes(serverLevel);
		TaskFunctions.enqueueCollectiveServerTask(server, () -> generateNextEntityTypeDrops(serverLevel, entityTypesToScan), 1);
	}

	private static void generateNextEntityTypeDrops(ServerLevel serverLevel, List<EntityType<?>> entityTypesToScan) {
		MinecraftServer server = serverLevel.getServer();
		if (!server.equals(entityDropsServer.get())) {
			return;
		}

		generateEntityTypeDrops(serverLevel, getLootingFakePlayer(serverLevel), entityTypesToScan.remove(0));

		if (!entityTypesToScan.isEmpty()) {
			TaskFunctions.enqueueCollectiveServerTask(server, () -> generateNextEntityTypeDrops(serverLevel, entityTypesToScan), 1);
		}
	}

	private static List<EntityType<?>> getEntityTypes(Level level) {
		List<EntityType<?>> entityTypes = new ArrayList<>();
		for (Entry<ResourceKey<EntityType<?>>, EntityType<?>> entry : level.registryAccess().lookupOrThrow(Registries.ENTITY_TYPE).entrySet()) {
			if (entry.getValue() != null) {
				entityTypes.add(entry.getValue());
			}
		}
		return entityTypes;
	}

	private static FakePlayer getLootingFakePlayer(ServerLevel serverLevel) {
		FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(serverLevel);

		ItemStack lootingSword = new ItemStack(Items.DIAMOND_SWORD, 1);
		lootingSword.enchant(serverLevel.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), 10);
		fakePlayer.setItemSlot(EquipmentSlot.MAINHAND, lootingSword);
		return fakePlayer;
	}

	private static void generateEntityTypeDrops(ServerLevel level, FakePlayer fakePlayer, EntityType<?> type) {
		try {
			Entity entity = type.create(level, EntitySpawnReason.COMMAND);
			if (!(entity instanceof LivingEntity livingEntity)) {
				return;
			}

			Optional<ResourceKey<LootTable>> optionalLootTableResourceKey = livingEntity.getType().getDefaultLootTable();
			if (optionalLootTableResourceKey.isEmpty()) {
				return;
			}

			ResourceKey<LootTable> lootLocation = optionalLootTableResourceKey.get();
			Vec3 vec = new Vec3(0, 0, 0);

			LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(lootLocation);
			LootParams lootParams = new LootParams.Builder(level)
					.withParameter(LootContextParams.THIS_ENTITY, entity)
					.withParameter(LootContextParams.ORIGIN, vec)
					.withParameter(LootContextParams.ATTACKING_ENTITY, fakePlayer)
					.withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(fakePlayer))
					.create(LootContextParamSets.ENTITY);

			LootParams playerKillLootParams = new LootParams.Builder(level)
					.withParameter(LootContextParams.THIS_ENTITY, entity)
					.withParameter(LootContextParams.ORIGIN, vec)
					.withParameter(LootContextParams.ATTACKING_ENTITY, fakePlayer)
					.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, fakePlayer)
					.withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(fakePlayer))
					.create(LootContextParamSets.ENTITY);

			List<ItemStack> dropStacks = getAllLootTableDropStacks(lootTable, lootParams);

			List<Item> allDrops = new ArrayList<>();
			for (ItemStack dropStack : dropStacks) {
				allDrops.add(dropStack.getItem());
			}

			List<ItemStack> playerKillDropStacks = new ArrayList<>();
			for (ItemStack playerKillDropStack : getAllLootTableDropStacks(lootTable, playerKillLootParams)) {
				if (!allDrops.contains(playerKillDropStack.getItem())) {
					playerKillDropStacks.add(playerKillDropStack);
				}
			}

			GlobalVariables.entitydrops.put(type, allDrops);
			GlobalVariables.entityDropStacks.put(type, dropStacks);
			GlobalVariables.entityPlayerKillDropStacks.put(type, playerKillDropStacks);
		}
		catch (Exception | LinkageError ignored) { }
	}

	private static List<ItemStack> getAllLootTableDropStacks(LootTable lootTable, LootParams lootParams) {
		List<Item> dropItems = new ArrayList<>();
		List<ItemStack> dropStacks = new ArrayList<>();
		int rollsWithoutNewDrops = 0;
		for (int roll = 0; roll < 2000 && rollsWithoutNewDrops < 200; roll++) {
			rollsWithoutNewDrops += 1;
			for (ItemStack newDrop : lootTable.getRandomItems(lootParams)) {
				Item newItem = newDrop.getItem();
				if (!dropItems.contains(newItem) && !newItem.equals(Items.AIR)) {
					dropItems.add(newItem);
					dropStacks.add(newDrop.copyWithCount(1));
					rollsWithoutNewDrops = 0;
				}
			}
		}
		return dropStacks;
	}
	
	public static void shrinkGiveOrDropItemStack(Player player, InteractionHand hand, ItemStack used, ItemStack give) {
		used.shrink(1);
		
		if (used.isEmpty()) {
			Item giveItem = give.getItem();
			int maxStackSize = give.getMaxStackSize();
			List<ItemStack> inventory = player.getInventory().getNonEquipmentItems();

			boolean increased = false;
			for (ItemStack slot : inventory) {
				if (slot.getItem().equals(giveItem)) {
					int slotCount = slot.getCount();
					if (slotCount < maxStackSize) {
						slot.setCount(slotCount + 1);
						increased = true;
						break;
					}
				}
			}
			
			if (!increased) {
				player.setItemInHand(hand, give);
			}
		}
		else if (!player.getInventory().add(give)) {
			player.drop(give, false, Prediction.SERVER_ONLY);
		}
	}

	public static void giveOrDropItemStack(Player player, ItemStack give) {
		if (!player.getInventory().add(give)) {
			player.drop(give, false, Prediction.SERVER_ONLY);
		}
	}

	public static void itemHurtBreakAndEvent(ItemStack itemStack, ServerPlayer player, InteractionHand hand, int damage) {
		ServerLevel level = player.level();
		if (level.isClientSide()) {
			return;
		}

		if (!(player.getAbilities().instabuild)) {
			if (itemStack.isDamageableItem()) {
				itemStack.hurtAndBreak(damage, level, player, (ItemStack brokenStack) -> {
					//CollectiveItemEvents.ON_ITEM_DESTROYED.invoker().onItemDestroyed(player, itemStack, hand); // TODO

					itemStack.shrink(1);
					itemStack.setDamageValue(0);

					player.awardStat(Stats.ITEM_BROKEN.get(brokenStack.getItem()));
				});
			}
		}
	}
	
	public static boolean isStoneTypeItem(Item item) {
		return GlobalVariables.stoneBlockItems.contains(item);
	}

	public static boolean hasBlockTransformer(ItemStack itemStack, ResourceKey<BlockTransformer> blockTransformerKey) {
		Holder<BlockTransformer> blockTransformer = itemStack.get(DataComponents.BLOCK_TRANSFORMER);
		return blockTransformer != null && blockTransformer.is(blockTransformerKey);
	}
	
	public static String itemToReadableString(Item item, int amount) {
		String itemString;
		String translationKey = item.getDescriptionId();
		if (translationKey.contains("block.")) {
			return BlockFunctions.blockToReadableString(Block.byItem(item), amount);
		}

		String[] itemSplit = translationKey.replace("item.", "").split("\\.");
		if (itemSplit.length > 1) {
			itemString = itemSplit[1];
		}
		else {
			itemString = itemSplit[0];
		}

		itemString = itemString.replace("_", " ");
		if (amount > 1) {
			itemString = itemString + "s";
		}

		return itemString;
	}
	public static String itemToReadableString(Item item) {
		return itemToReadableString(item, 1);
	}

	public static String getItemId(Level level, Item item) {
		return level.registryAccess().lookupOrThrow(Registries.ITEM).getKey(item).toString();
	}

	public static String getNBTStringFromItemStack(Level level, ItemStack itemStack) {
		return getNBTStringFromItemStack(level, itemStack, true);
	}
	public static String getNBTStringFromItemStack(Level level, ItemStack itemStack, boolean shouldSanitize) {
		Tag nbt = (Tag)ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), itemStack).getOrThrow();

		String nbtString = nbt.toString();
		if (shouldSanitize) {
			nbtString = nbtString.replace(" : ", ": ");
		}

		return nbtString;
	}

	public static ItemStack getItemStackFromCompoundTag(Level level, CompoundTag compoundTag) {
		CompoundTag itemTag = compoundTag;
		if (isLegacyItemTag(compoundTag)) {
			itemTag = getUpdatedLegacyItemTag(compoundTag);
		}

		return ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), itemTag).result().orElse(ItemStack.EMPTY);
	}

	private static boolean isLegacyItemTag(CompoundTag compoundTag) {
		return compoundTag.contains("Count") && !compoundTag.contains("count");
	}

	private static CompoundTag getUpdatedLegacyItemTag(CompoundTag compoundTag) {
		int currentDataVersion = SharedConstants.getCurrentVersion().dataVersion().version();
		Dynamic<Tag> updatedItemData = DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, compoundTag), minecraft1201DataVersion, currentDataVersion);
		if (updatedItemData.getValue() instanceof CompoundTag updatedItemTag) {
			return updatedItemTag;
		}

		return compoundTag;
	}

	public static void setItemCategory(Item item, CreativeModeTab category) { }

	// UseOnContext
	public static UseOnContext getUseOnContext(Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {
		return getUseOnContext(player.level(), player, interactionHand, player.getItemInHand(interactionHand), blockHitResult);
	}
	public static UseOnContext getUseOnContext(Player player, InteractionHand interactionHand, BlockPos blockPos, Direction direction) {
		return getUseOnContext(player.level(), player, interactionHand, player.getItemInHand(interactionHand), blockPos, direction);
	}
	public static UseOnContext getUseOnContext(Level level, @Nullable Player player, InteractionHand interactionHand, ItemStack itemStack, BlockPos blockPos, Direction direction) {
		return getUseOnContext(level, player, interactionHand, itemStack, new BlockHitResult(Vec3.atCenterOf(blockPos), direction, blockPos, false));
	}
	public static UseOnContext getUseOnContext(Level level, @Nullable Player player, InteractionHand interactionHand, ItemStack itemStack, BlockHitResult blockHitResult) {
		return new UseOnContext(level, player, interactionHand, itemStack, blockHitResult);
	}
}