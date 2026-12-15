package com.natamus.collective.functions;

import com.natamus.collective.data.Constants;
import com.natamus.collective.data.GlobalVariables;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

public class BlockFunctions {
	public static List<ItemStack> getBlockDrops(Level level, BlockState blockState, boolean silkTouched) {
		Constants.initConstantData();
		return getBlockDrops(level, blockState, silkTouched ? Constants.silkPickaxeStack : Constants.normalPickaxeStack, null, new Vec3(0, 0, 0));
	}
	public static List<ItemStack> getBlockDrops(Level level, BlockState blockState, ItemStack itemStack, Player player) {
		return getBlockDrops(level, blockState, itemStack, player, player.position());
	}
	public static List<ItemStack> getBlockDrops(Level level, BlockState blockState, ItemStack itemStack, Player player, Vec3 vec) {
		LootParams.Builder lootParamsBuilder = (new LootParams.Builder((ServerLevel)level)).withParameter(LootContextParams.BLOCK_STATE, blockState).withParameter(LootContextParams.TOOL, itemStack).withParameter(LootContextParams.ORIGIN, vec).withOptionalParameter(LootContextParams.THIS_ENTITY, player);

		return blockState.getDrops(lootParamsBuilder);
	}

	// START: Checks whether specificblock equals tocheckblock
	public static Boolean isSpecificBlock(Block specificBlock, Block blockToCheck) {
		if (specificBlock == null || blockToCheck == null) {
			return false;
		}

		return specificBlock.equals(blockToCheck);
	}
	public static Boolean isSpecificBlock(Block specificBlock, ItemStack itemStackToCheck) {
		if (itemStackToCheck == null) {
			return false;
		}
		Item itemToCheck = itemStackToCheck.getItem();
		if (itemToCheck == null) {
			return false;
		}
		
		Block blockToCheck = Block.byItem(itemToCheck);
		return isSpecificBlock(specificBlock, blockToCheck);
	}
	public static Boolean isSpecificBlock(Block specificBlock, Level level, BlockPos pos) {
		Block blockToCheck = level.getBlockState(pos).getBlock();
		return isSpecificBlock(specificBlock, blockToCheck);
	}
	// END: Checks whether specificblock equals tocheckblock
	
	public static void dropBlock(Level level, BlockPos pos) {
		BlockState blockState = level.getBlockState(pos);
		BlockEntity blockEntity = level.getBlockEntity(pos);

		Block.dropResources(blockState, level, pos, blockEntity);
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
	}
	public static void dropBlock(Level level, BlockPos pos, @Nullable Entity entity, ItemStack itemStack) {
		BlockState blockState = level.getBlockState(pos);
		BlockEntity blockEntity = level.getBlockEntity(pos);

		Block.dropResources(blockState, level, pos, blockEntity, entity, itemStack);
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
	}
	
	// START: Check whether the block to check is one of the blocks in the array.
	public static Boolean isOneOfBlocks(List<Block> blocks, Block blockToCheck) {
		if (blocks.size() < 1) {
			return false;
		}
		
		for (Block specificBlock : blocks) {
			if (isSpecificBlock(specificBlock, blockToCheck)) {
				return true;
			}
		}
		
		return false;
	}
	public static Boolean isOneOfBlocks(List<Block> blocks, ItemStack itemStackToCheck) {
		if (itemStackToCheck == null) {
			return false;
		}
		Item itemToCheck = itemStackToCheck.getItem();
		if (itemToCheck == null) {
			return false;
		}
		
		Block blockToCheck = Block.byItem(itemToCheck);
		return isOneOfBlocks(blocks, blockToCheck);
	}
	public static Boolean isOneOfBlocks(List<Block> blocks, Level level, BlockPos pos) {
		Block blockToCheck = level.getBlockState(pos).getBlock();
		return isOneOfBlocks(blocks, blockToCheck);
	}
	// END: Check whether the block to check is one of the blocks in the array.
	
	// For bamboo
	public static boolean isGrowBlock(Block block) {
		return GlobalVariables.growBlocks.contains(block);
	}
	
	public static boolean isStoneTypeBlock(Block block) {
		return GlobalVariables.stoneBlocks.contains(block);
	}
	
	public static Boolean isFilledPortalFrame(BlockState blockState) {
		Block block = blockState.getBlock();
		if (!block.equals(Blocks.END_PORTAL_FRAME)) {
			return false;
		}
		
		return blockState.getValue(EndPortalFrameBlock.HAS_EYE);
	}

	public static boolean canOpenByHand(BlockState blockState) {
		return canOpenByHand(blockState, true);
	}
	public static boolean canOpenByHand(BlockState blockState, boolean defaultReturn) {
		Block block = blockState.getBlock();
		if (block instanceof DoorBlock) {
			DoorBlock doorBlock = (DoorBlock)block;
			return doorBlock.type().canOpenByHand();
		}
		else if (block instanceof TrapDoorBlock){
			TrapDoorBlock trapDoorBlock = (TrapDoorBlock)block;
			return trapDoorBlock.type.canOpenByHand();
		}

		return defaultReturn;
	}
	
	public static String blockToReadableString(Block block, int amount) {
		String blockString;
		String[] blockSplit = block.getDescriptionId().replace("block.", "").split("\\.");
		if (blockSplit.length > 1) {
			blockString = blockSplit[1];
		}
		else {
			blockString = blockSplit[0];
		}
		
		blockString = blockString.replace("_", " ");
		if (amount > 1) {
			blockString = blockString + "s";
		}
		
		return blockString;
	}
	public static String blockToReadableString(Block block) {
		return blockToReadableString(block, 1);
	}

	public static String getBlockId(Level level, Block block) {
		return level.registryAccess().registryOrThrow(Registries.BLOCK).getKey(block).toString();
	}

	public static BlockState withSharedPropertiesOf(BlockState state, BlockState source) {
		BlockState sharedState = state;
		for (Property<?> property : source.getProperties()) {
			if (sharedState.hasProperty(property)) {
				sharedState = withPropertyOf(sharedState, source, property);
			}
		}

		return sharedState;
	}

	public static <T extends Comparable<T>> BlockState withPropertyOf(BlockState state, BlockState source, Property<T> property) {
		return state.setValue(property, source.getValue(property));
	}
}