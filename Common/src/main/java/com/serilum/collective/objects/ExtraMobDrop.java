package com.serilum.collective.objects;

import net.minecraft.world.item.ItemStack;

public class ExtraMobDrop {
	public final ItemStack itemStack;
	public final double dropChance;
	public final int minAmount;
	public final int maxAmount;
	public final int enchantLevel;

	public ExtraMobDrop(ItemStack itemStack, double dropChance) {
		this(itemStack, dropChance, itemStack.getCount(), itemStack.getCount());
	}

	public ExtraMobDrop(ItemStack itemStack, double dropChance, int minAmount, int maxAmount) {
		this(itemStack, dropChance, minAmount, maxAmount, 0);
	}

	public ExtraMobDrop(ItemStack itemStack, double dropChance, int minAmount, int maxAmount, int enchantLevel) {
		this.itemStack = itemStack;
		this.dropChance = dropChance;
		this.minAmount = minAmount;
		this.maxAmount = Math.max(minAmount, maxAmount);
		this.enchantLevel = enchantLevel;
	}
}
