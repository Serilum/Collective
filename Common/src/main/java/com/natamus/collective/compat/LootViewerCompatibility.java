package com.natamus.collective.compat;

import com.natamus.collective.data.Constants;
import com.natamus.collective.objects.ExtraMobDrop;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootDataManager;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SetNbtFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

public class LootViewerCompatibility {
	private static final List<Function<EntityType<?>, List<ExtraMobDrop>>> extraMobDropProviders = new CopyOnWriteArrayList<>();

	public static void registerExtraMobDrops(Function<EntityType<?>, List<ExtraMobDrop>> extraMobDropProvider) {
		extraMobDropProviders.add(extraMobDropProvider);
	}

	@SuppressWarnings("unchecked")
	public static void addExtraMobDropsToLootTables(Map<?, ?> lootTables) {
		if (extraMobDropProviders.isEmpty()) {
			return;
		}

		if (!hasOnlyLootTablesById(lootTables)) {
			Constants.LOG.warn("Unable to show the extra mob drops in Advanced Loot Info, as this version of it stores its loot tables differently.");
			return;
		}

		try {
			putLootTablesWithExtraMobDrops((Map<ResourceLocation, LootTable>)lootTables);
		}
		catch (RuntimeException ex) {
			Constants.LOG.warn("Unable to show the extra mob drops in Advanced Loot Info.", ex);
		}
	}

	private static boolean hasOnlyLootTablesById(Map<?, ?> lootTables) {
		for (Map.Entry<?, ?> entry : lootTables.entrySet()) {
			if (!(entry.getKey() instanceof ResourceLocation) || !(entry.getValue() instanceof LootTable)) {
				return false;
			}
		}

		return true;
	}

	@SuppressWarnings("deprecation")
	private static void putLootTablesWithExtraMobDrops(Map<ResourceLocation, LootTable> lootTables) {
		for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
			List<ExtraMobDrop> extraMobDrops = getExtraMobDrops(entityType);
			if (extraMobDrops.isEmpty()) {
				continue;
			}

			ResourceLocation lootTableId = entityType.getDefaultLootTable();
			LootTable lootTable = lootTables.get(lootTableId);
			if (lootTable == null) {
				lootTable = LootTable.lootTable().setParamSet(LootContextParamSets.ENTITY).build();
			}

			lootTables.put(lootTableId, getLootTableWithExtraMobDrops(lootTable, extraMobDrops));
		}
	}

	public static LootTable getLootTableWithExtraMobDrops(LootTable lootTable, LootDataManager lootDataManager) {
		if (extraMobDropProviders.isEmpty() || lootTable == LootTable.EMPTY) {
			return lootTable;
		}

		try {
			List<ExtraMobDrop> extraMobDrops = getExtraMobDropsOfLootTable(lootTable, lootDataManager);
			if (extraMobDrops.isEmpty()) {
				return lootTable;
			}

			return getLootTableWithExtraMobDrops(lootTable, extraMobDrops);
		}
		catch (RuntimeException ex) {
			Constants.LOG.warn("Unable to show the extra mob drops in Just Enough Resources.", ex);
			return lootTable;
		}
	}

	@SuppressWarnings("deprecation")
	private static List<ExtraMobDrop> getExtraMobDropsOfLootTable(LootTable lootTable, LootDataManager lootDataManager) {
		List<ExtraMobDrop> extraMobDrops = new ArrayList<>();

		for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
			if (lootDataManager.getLootTable(entityType.getDefaultLootTable()) == lootTable) {
				extraMobDrops.addAll(getExtraMobDrops(entityType));
			}
		}

		return extraMobDrops;
	}

	private static List<ExtraMobDrop> getExtraMobDrops(EntityType<?> entityType) {
		List<ExtraMobDrop> extraMobDrops = new ArrayList<>();

		for (Function<EntityType<?>, List<ExtraMobDrop>> extraMobDropProvider : extraMobDropProviders) {
			extraMobDrops.addAll(extraMobDropProvider.apply(entityType));
		}

		return extraMobDrops;
	}

	private static LootTable getLootTableWithExtraMobDrops(LootTable lootTable, List<ExtraMobDrop> extraMobDrops) {
		List<LootPool> pools = new ArrayList<>();

		// Forge keeps the pools in a list instead of an array, a loop works for both.
		for (LootPool pool : lootTable.pools) {
			pools.add(pool);
		}

		pools.addAll(getExtraPools(extraMobDrops));
		return new LootTable(lootTable.getParamSet(), lootTable.randomSequence, pools.toArray(new LootPool[0]), lootTable.functions);
	}

	private static List<LootPool> getExtraPools(List<ExtraMobDrop> extraMobDrops) {
		List<LootPool> extraPools = new ArrayList<>();

		for (ExtraMobDrop extraMobDrop : extraMobDrops) {
			extraPools.add(getExtraPool(extraMobDrop));
		}

		return extraPools;
	}

	private static LootPool getExtraPool(ExtraMobDrop extraMobDrop) {
		LootPoolSingletonContainer.Builder<?> lootItem = LootItem.lootTableItem(extraMobDrop.itemStack.getItem());

		CompoundTag itemTag = extraMobDrop.itemStack.getTag();
		if (itemTag != null) {
			lootItem.apply(getTagFunction(itemTag));
		}

		if (extraMobDrop.minAmount != 1 || extraMobDrop.maxAmount != 1) {
			lootItem.apply(getAmountFunction(extraMobDrop));
		}

		if (extraMobDrop.enchantLevel > 0) {
			lootItem.apply(EnchantWithLevelsFunction.enchantWithLevels(ConstantValue.exactly(extraMobDrop.enchantLevel)));
		}

		LootPool.Builder extraPool = LootPool.lootPool().add(lootItem);
		if (extraMobDrop.dropChance < 1.0) {
			extraPool.when(LootItemRandomChanceCondition.randomChance((float)extraMobDrop.dropChance));
		}

		return extraPool.build();
	}

	private static LootItemFunction.Builder getAmountFunction(ExtraMobDrop extraMobDrop) {
		if (extraMobDrop.minAmount == extraMobDrop.maxAmount) {
			return SetItemCountFunction.setCount(ConstantValue.exactly(extraMobDrop.minAmount));
		}

		return SetItemCountFunction.setCount(UniformGenerator.between(extraMobDrop.minAmount, extraMobDrop.maxAmount));
	}

	@SuppressWarnings("deprecation")
	private static LootItemFunction.Builder getTagFunction(CompoundTag itemTag) {
		return SetNbtFunction.setTag(itemTag);
	}
}
