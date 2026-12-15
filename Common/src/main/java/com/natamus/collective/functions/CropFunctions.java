package com.natamus.collective.functions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Collections;

public class CropFunctions {
	public static boolean applyBonemeal(ItemStack itemStack, Level level, BlockPos pos, Player player) {
		BlockState blockState = level.getBlockState(pos);

		if (blockState.getBlock() instanceof BonemealableBlock bonemealableBlock) {
			if (bonemealableBlock.isValidBonemealTarget(level, pos, blockState, BonemealSource.INTERACTION)) {
				if (level instanceof ServerLevel serverLevel) {
					if (bonemealableBlock.isBonemealSuccess(level, level.getRandom(), pos, blockState, BonemealSource.INTERACTION)) {
						bonemealableBlock.performBonemeal(serverLevel, level.getRandom(), pos, blockState, BonemealSource.INTERACTION);
					}

					if (!player.isCreative()) {
						itemStack.shrink(1);
					}
				}
				
				return true;
			}
		}
		
		return false;
	}

	public static boolean growCrop(Level level, Player player, BlockState blockState, BlockPos blockPos) {
		return growCrop(level, player, blockState, blockPos, player.getItemInHand(InteractionHand.MAIN_HAND));
	}
	public static boolean growCrop(Level level, Player player, BlockState blockState, BlockPos blockPos, InteractionHand interactionHand) {
		return growCrop(level, player, blockState, blockPos, player.getItemInHand(interactionHand));
	}
	public static boolean growCrop(Level level, Player player, BlockState blockState, BlockPos blockPos, ItemStack itemStack) {
		if (level.isClientSide()) {
			return false;
		}

		Block block = blockState.getBlock();

		if (block instanceof BonemealableBlock bonemealableBlock) {
			while (bonemealableBlock.isValidBonemealTarget(level, blockPos, blockState, BonemealSource.INTERACTION)) {
				if (!bonemealableBlock.isBonemealSuccess(level, level.getRandom(), blockPos, blockState, BonemealSource.INTERACTION)) {
					break;
				}
				bonemealableBlock.performBonemeal((ServerLevel)level, level.getRandom(), blockPos, blockState, BonemealSource.INTERACTION);
				blockState = level.getBlockState(blockPos);
				itemStack.shrink(1);
				if (itemStack.getCount() == 0) {
					break;
				}
			}
		}
		else {
			for (Property.Value<?> propertyValue : blockState.getValues().toList()) {
				Property<?> property = propertyValue.property();
				if (property instanceof IntegerProperty integerProperty) {
					String name = integerProperty.getName();
					if (name.equals("age")) {
						int value = blockState.getValue(integerProperty);
						int max = Collections.max(integerProperty.getPossibleValues());
						if (value == max) {
							return false;
						}

						while (value < max) {
							level.setBlockAndUpdate(blockPos, level.getBlockState(blockPos).cycle(property));
							if (!player.isCreative()) {
								itemStack.shrink(1);
								if (itemStack.getCount() == 0) {
									break;
								}
							}
							value += 1;

							if (!player.isCrouching()) {
								break;
							}
						}
					}
				}
			}
		}
		
		showGrowthEffects(level, blockPos);
		return true;
	}

	public static void showGrowthEffects(Level level, BlockPos pos) {
		level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);

		if (level.getBlockState(pos).getBlock() instanceof BonemealableBlock) {
			return;
		}

		if (level instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 15, 0.25, 0.25, 0.25, 0.0);
		}
	}
	
	public static boolean growCactus(Level level, BlockPos pos) {
		int height = level.getHeight();
		for (int y = pos.getY(); y <= height; y++) {
			BlockPos upPos = new BlockPos(pos.getX(), y, pos.getZ());
			Block block = level.getBlockState(upPos).getBlock();
			if (block != Blocks.CACTUS) {
				if (block.equals(Blocks.AIR)) {
					level.setBlockAndUpdate(upPos, Blocks.CACTUS.defaultBlockState());
					showGrowthEffects(level, upPos);
					return true;
				}
				break;
			}
		}
		return false;
	}

	public static boolean growSugarcane(Level level, BlockPos pos) {
		int height = level.getHeight();
		for (int y = pos.getY(); y <= height; y++) {
			BlockPos upPos = new BlockPos(pos.getX(), y, pos.getZ());
			Block block = level.getBlockState(upPos).getBlock();
			if (block != Blocks.SUGAR_CANE) {
				if (block.equals(Blocks.AIR)) {
					level.setBlockAndUpdate(upPos, Blocks.SUGAR_CANE.defaultBlockState());
					showGrowthEffects(level, upPos);
					return true;
				}
				break;
			}
		}
		return false;
	}

	public static boolean growVine(Level level, BlockPos pos) {
		for (int y = pos.getY(); y > 0; y--) {
			BlockPos downPos = new BlockPos(pos.getX(), y, pos.getZ());
			Block block = level.getBlockState(downPos).getBlock();
			if (block != Blocks.VINE) {
				if (block.equals(Blocks.AIR)) {
					level.setBlockAndUpdate(downPos, level.getBlockState(pos));
					showGrowthEffects(level, downPos);
					return true;
				}
				break;
			}
		}
		return false;
	}
}
