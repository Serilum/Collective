package com.serilum.collective.neoforge.services;

import com.serilum.collective.functions.ItemFunctions;
import com.serilum.collective.services.helpers.ToolFunctionsHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.BlockTransformers;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.Tags;

import java.util.Set;

public class NeoForgeToolFunctionsHelper implements ToolFunctionsHelper {
	@Override
	public boolean isTool(ItemStack itemStack) {
		return isPickaxe(itemStack) || isAxe(itemStack) || isShovel(itemStack) || isHoe(itemStack) || isShears(itemStack);
	}

	@Override
	public boolean isSword(ItemStack itemStack) {
		return itemStack.is(ItemTags.SWORDS) || itemStack.canPerformAction(ItemAbilities.SWORD_SWEEP);
	}

	@Override
	public boolean isShield(ItemStack itemStack) {
		return itemStack.getItem() instanceof ShieldItem || itemStack.has(DataComponents.BLOCKS_ATTACKS) || itemStack.is(Tags.Items.TOOLS_SHIELD);
	}

	@Override
	public boolean isPickaxe(ItemStack itemStack) {
		return itemStack.is(ItemTags.PICKAXES);
	}

	@Override
	public boolean isAxe(ItemStack itemStack) {
		return ItemFunctions.hasBlockTransformer(itemStack, BlockTransformers.AXE) || itemStack.is(ItemTags.AXES);
	}

	@Override
	public boolean isShovel(ItemStack itemStack) {
		return ItemFunctions.hasBlockTransformer(itemStack, BlockTransformers.SHOVEL) || itemStack.is(ItemTags.SHOVELS);
	}

	@Override
	public boolean isHoe(ItemStack itemStack) {
		return ItemFunctions.hasBlockTransformer(itemStack, BlockTransformers.HOE) || itemStack.is(ItemTags.HOES);
	}

	@Override
	public boolean isShears(ItemStack itemStack) {
		return itemStack.getItem() instanceof ShearsItem || canPerformOneOfActions(itemStack, ItemAbilities.DEFAULT_SHEARS_ACTIONS);
	}

	public static final ItemAbility LIGHT_CAMPFIRE = ItemAbility.get("light_campfire");
	@Override public boolean isFlintAndSteel(ItemStack itemStack) {
		return itemStack.getItem() instanceof FlintAndSteelItem || itemStack.canPerformAction(LIGHT_CAMPFIRE);
	}

	@Override
	public boolean isSpear(ItemStack itemStack) {
		return itemStack.is(ItemTags.SPEARS);
	}

	@Override
	public boolean isMace(ItemStack itemStack) {
		return itemStack.getItem() instanceof MaceItem || itemStack.is(Tags.Items.TOOLS_MACE);
	}

	private static boolean canPerformOneOfActions(ItemStack itemStack, Set<ItemAbility> itemAbilities) {
		for (ItemAbility itemAbility : itemAbilities) {
			if (itemStack.canPerformAction(itemAbility)) {
				return true;
			}
		}
		return false;
	}
}