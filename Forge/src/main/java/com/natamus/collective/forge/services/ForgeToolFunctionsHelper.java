package com.natamus.collective.forge.services;

import com.natamus.collective.services.helpers.ToolFunctionsHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

import java.util.Set;

public class ForgeToolFunctionsHelper implements ToolFunctionsHelper {
	@Override
	public boolean isTool(ItemStack itemStack) {
		return isPickaxe(itemStack) || isAxe(itemStack) || isShovel(itemStack) || isHoe(itemStack) || isShears(itemStack);
	}

	@Override
	public boolean isSword(ItemStack itemStack) {
		return itemStack.is(ItemTags.SWORDS) || itemStack.canPerformAction(ToolActions.SWORD_SWEEP);
	}

	@Override
	public boolean isShield(ItemStack itemStack) {
		return itemStack.getItem() instanceof ShieldItem || itemStack.has(DataComponents.BLOCKS_ATTACKS) || itemStack.is(Tags.Items.TOOLS_SHIELD);
	}

	@Override
	public boolean isPickaxe(ItemStack itemStack) {
		return itemStack.is(ItemTags.PICKAXES) || itemStack.canPerformAction(ToolActions.PICKAXE_DIG);
	}

	@Override
	public boolean isAxe(ItemStack itemStack) {
		return itemStack.getItem() instanceof AxeItem || itemStack.is(ItemTags.AXES) || canPerformOneOfActions(itemStack, ToolActions.DEFAULT_AXE_ACTIONS);
	}

	@Override
	public boolean isShovel(ItemStack itemStack) {
		return itemStack.getItem() instanceof ShovelItem || itemStack.is(ItemTags.SHOVELS) || canPerformOneOfActions(itemStack, ToolActions.DEFAULT_SHOVEL_ACTIONS);
	}

	@Override
	public boolean isHoe(ItemStack itemStack) {
		return itemStack.getItem() instanceof HoeItem || itemStack.is(ItemTags.HOES) || canPerformOneOfActions(itemStack, ToolActions.DEFAULT_HOE_ACTIONS);
	}

	@Override
	public boolean isShears(ItemStack itemStack) {
		return itemStack.getItem() instanceof ShearsItem || canPerformOneOfActions(itemStack, ToolActions.DEFAULT_SHEARS_ACTIONS);
	}

	public static final ToolAction LIGHT_CAMPFIRE = ToolAction.get("light_campfire");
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

	private static boolean canPerformOneOfActions(ItemStack itemStack, Set<ToolAction> toolActions) {
		for (ToolAction toolAction : toolActions) {
			if (itemStack.canPerformAction(toolAction)) {
				return true;
			}
		}
		return false;
	}
}