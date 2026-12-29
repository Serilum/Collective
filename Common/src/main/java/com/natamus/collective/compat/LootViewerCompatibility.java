package com.natamus.collective.compat;

import com.natamus.collective.data.Constants;
import com.natamus.collective.objects.ExtraMobDrop;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

public class LootViewerCompatibility {
	private static final List<Function<EntityType<?>, List<ExtraMobDrop>>> extraMobDropProviders = new CopyOnWriteArrayList<>();

	public static void registerExtraMobDrops(Function<EntityType<?>, List<ExtraMobDrop>> extraMobDropProvider) {
		extraMobDropProviders.add(extraMobDropProvider);
	}

	@SuppressWarnings("unchecked")
	public static void addExtraMobDropsToLootTables(Map<?, ?> lootTables, ReloadableServerRegistries.Holder lootRegistries) {
		if (extraMobDropProviders.isEmpty()) {
			return;
		}

		if (!hasOnlyLootTablesById(lootTables)) {
			Constants.LOG.warn("Unable to show the extra mob drops in Advanced Loot Info, as this version of it stores its loot tables differently.");
			return;
		}

		try {
			putLootTablesWithExtraMobDrops((Map<Identifier, LootTable>)lootTables, lootRegistries);
		}
		catch (RuntimeException ex) {
			Constants.LOG.warn("Unable to show the extra mob drops in Advanced Loot Info.", ex);
		}
	}

	private static boolean hasOnlyLootTablesById(Map<?, ?> lootTables) {
		for (Map.Entry<?, ?> entry : lootTables.entrySet()) {
			if (!(entry.getKey() instanceof Identifier) || !(entry.getValue() instanceof LootTable)) {
				return false;
			}
		}

		return true;
	}

	private static void putLootTablesWithExtraMobDrops(Map<Identifier, LootTable> lootTables, ReloadableServerRegistries.Holder lootRegistries) {
		for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
			Optional<ResourceKey<LootTable>> optionalLootTableKey = entityType.getDefaultLootTable();
			List<ExtraMobDrop> extraMobDrops = getExtraMobDrops(entityType);
			if (optionalLootTableKey.isEmpty() || extraMobDrops.isEmpty()) {
				continue;
			}

			Identifier lootTableId = optionalLootTableKey.get().identifier();
			LootTable lootTable = lootTables.get(lootTableId);
			if (lootTable == null) {
				lootTable = LootTable.lootTable().setParamSet(LootContextParamSets.ENTITY).build();
			}

			lootTables.put(lootTableId, getLootTableWithExtraMobDrops(lootTable, extraMobDrops, lootRegistries));
		}
	}

	public static LootTable getLootTableWithExtraMobDrops(LootTable lootTable, ReloadableServerRegistries.Holder lootRegistries) {
		if (extraMobDropProviders.isEmpty() || lootTable == LootTable.EMPTY) {
			return lootTable;
		}

		try {
			List<ExtraMobDrop> extraMobDrops = getExtraMobDropsOfLootTable(lootTable, lootRegistries);
			if (extraMobDrops.isEmpty()) {
				return lootTable;
			}

			return getLootTableWithExtraMobDrops(lootTable, extraMobDrops, lootRegistries);
		}
		catch (RuntimeException ex) {
			Constants.LOG.warn("Unable to show the extra mob drops in Just Enough Resources.", ex);
			return lootTable;
		}
	}

	private static List<ExtraMobDrop> getExtraMobDropsOfLootTable(LootTable lootTable, ReloadableServerRegistries.Holder lootRegistries) {
		List<ExtraMobDrop> extraMobDrops = new ArrayList<>();

		for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
			if (isLootTableOfEntityType(entityType, lootTable, lootRegistries)) {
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

	private static boolean isLootTableOfEntityType(EntityType<?> entityType, LootTable lootTable, ReloadableServerRegistries.Holder lootRegistries) {
		if (entityType.equals(EntityType.SHEEP)) {
			// Just Enough Resources only has a page per wool colour, not for the sheep's own loot table.
			return isColouredSheepLootTable(lootTable, lootRegistries);
		}

		Optional<ResourceKey<LootTable>> optionalLootTableKey = entityType.getDefaultLootTable();
		return optionalLootTableKey.isPresent() && lootRegistries.getLootTable(optionalLootTableKey.get()) == lootTable;
	}

	private static boolean isColouredSheepLootTable(LootTable lootTable, ReloadableServerRegistries.Holder lootRegistries) {
		for (DyeColor dyeColour : DyeColor.values()) {
			if (lootRegistries.getLootTable(BuiltInLootTables.SHEEP_BY_DYE.get(dyeColour)) == lootTable) {
				return true;
			}
		}

		return false;
	}

	private static LootTable getLootTableWithExtraMobDrops(LootTable lootTable, List<ExtraMobDrop> extraMobDrops, ReloadableServerRegistries.Holder lootRegistries) {
		List<LootPool> pools = new ArrayList<>(lootTable.pools);
		pools.addAll(getExtraPools(extraMobDrops, lootRegistries));
		return new LootTable(lootTable.getParamSet(), lootTable.randomSequence, pools, lootTable.functions);
	}

	private static List<LootPool> getExtraPools(List<ExtraMobDrop> extraMobDrops, ReloadableServerRegistries.Holder lootRegistries) {
		List<LootPool> extraPools = new ArrayList<>();

		for (ExtraMobDrop extraMobDrop : extraMobDrops) {
			extraPools.add(getExtraPool(extraMobDrop, lootRegistries.lookup()));
		}

		return extraPools;
	}

	private static LootPool getExtraPool(ExtraMobDrop extraMobDrop, HolderLookup.Provider registries) {
		LootPoolSingletonContainer.Builder<?> lootItem = LootItem.lootTableItem(extraMobDrop.itemStack.getItem());

		for (TypedDataComponent<?> component : extraMobDrop.itemStack.getComponentsPatch().split().added()) {
			lootItem.apply(getComponentFunction(component));
		}

		if (extraMobDrop.minAmount != 1 || extraMobDrop.maxAmount != 1) {
			lootItem.apply(getAmountFunction(extraMobDrop));
		}

		if (extraMobDrop.enchantLevel > 0) {
			lootItem.apply(new EnchantWithLevelsFunction.Builder(ConstantValue.exactly(extraMobDrop.enchantLevel))
				.withOptions(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(EnchantmentTags.IN_ENCHANTING_TABLE)));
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

	private static <T> LootItemFunction.Builder getComponentFunction(TypedDataComponent<T> component) {
		return SetComponentsFunction.setComponent(component.type(), component.value());
	}
}
