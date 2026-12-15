package com.serilum.collective.functions;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;

public class CompareItemFunctions {
	@SuppressWarnings("deprecation")
	public static boolean itemIsInRegistryHolder(Item item, TagKey<Item> tagKey) {
		return item.builtInRegistryHolder().is(tagKey);
	}

	public static boolean isSapling(Item item) {
		return itemIsInRegistryHolder(item, ItemTags.SAPLINGS) || Block.byItem(item) instanceof SaplingBlock;
	}
	public static boolean isSapling(ItemStack itemStack) {
		return isSapling(itemStack.getItem());
	}
	
	public static boolean isLog(Item item) {
		return itemIsInRegistryHolder(item, ItemTags.LOGS);
	}
	public static boolean isLog(ItemStack itemStack) {
		return isLog(itemStack.getItem());
	}
	
	public static boolean isPlank(Item item) {
		return itemIsInRegistryHolder(item, ItemTags.PLANKS);
	}
	public static boolean isPlank(ItemStack itemStack) {
		return isPlank(itemStack.getItem());
	}
	
	public static boolean isChest(Item item) {
		Block block = Block.byItem(item);
		return block.equals(Blocks.CHEST) || block.equals(Blocks.TRAPPED_CHEST);
	}
	public static boolean isChest(ItemStack itemStack) {
		return isChest(itemStack.getItem());
	}
	
	public static boolean isStone(Item item) {
		return itemIsInRegistryHolder(item, ItemTags.STONE_CRAFTING_MATERIALS);
	}
	public static boolean isStone(ItemStack itemStack) {
		return isStone(itemStack.getItem());
	}
	
	public static boolean isSlab(Item item) {
		return CompareBlockFunctions.blockIsInRegistryHolder(Block.byItem(item), BlockTags.SLABS);
	}
	public static boolean isSlab(ItemStack itemStack) {
		return isSlab(itemStack.getItem());
	}
}
