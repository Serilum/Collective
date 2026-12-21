package com.serilum.collective.fabric.services;

import com.serilum.collective.functions.ItemFunctions;
import com.serilum.collective.services.helpers.ToolFunctionsHelper;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.BlockTransformers;

public class FabricToolFunctionsHelper implements ToolFunctionsHelper {
	@Override
	public boolean isTool(ItemStack itemStack) {
		return isPickaxe(itemStack) || isAxe(itemStack) || isShovel(itemStack) || isHoe(itemStack) || isShears(itemStack);
	}

	@Override
	public boolean isSword(ItemStack itemStack) {
		return itemStack.is(ItemTags.SWORDS);
	}

	@Override
	public boolean isShield(ItemStack itemStack) {
		return itemStack.getItem() instanceof ShieldItem || itemStack.has(DataComponents.BLOCKS_ATTACKS) || itemStack.is(ConventionalItemTags.SHIELD_TOOLS);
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
		return itemStack.getItem() instanceof ShearsItem || itemStack.is(ConventionalItemTags.SHEAR_TOOLS);
	}

	@Override
	public boolean isFlintAndSteel(ItemStack itemStack) {
		return itemStack.getItem() instanceof FlintAndSteelItem;
	}

	@Override
	public boolean isSpear(ItemStack itemStack) {
		return itemStack.is(ItemTags.SPEARS);
	}

	@Override
	public boolean isMace(ItemStack itemStack) {
		return itemStack.getItem() instanceof MaceItem || itemStack.is(ConventionalItemTags.MACE_TOOLS);
	}
}
