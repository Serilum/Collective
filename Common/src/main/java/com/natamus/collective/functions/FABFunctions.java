package com.natamus.collective.functions;

import com.natamus.collective.config.CollectiveConfigHandler;
import com.natamus.collective.data.GlobalVariables;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.*;

public class FABFunctions {
	private static final Map<Block, WeakHashMap<Level, List<BlockPos>>> getMapFromBlock = new HashMap<Block, WeakHashMap<Level, List<BlockPos>>>();
	private static final WeakHashMap<Level, Map<Date, BlockPos>> timeoutPositions = new WeakHashMap<Level, Map<Date, BlockPos>>();

	public static List<BlockEntity> getBlockEntitiesAroundPosition(Level level, BlockPos pos, Integer radius) {
		List<BlockEntity> blockEntities = new ArrayList<BlockEntity>();

		int chunkRadius = (int)Math.ceil(radius/16.0);
		int chunkPosX = pos.getX() >> 4;
		int chunkPosZ = pos.getZ() >> 4;

		for (int x = chunkPosX - chunkRadius; x <= chunkPosX + chunkRadius; x++) {
			for (int z = chunkPosZ - chunkRadius; z <= chunkPosZ + chunkRadius; z++) {
				if (!level.hasChunk(x, z)) {
					continue;
				}

				LevelChunk levelChunk = level.getChunk(x, z);
				for (BlockEntity blockEntity : levelChunk.getBlockEntities().values()) {
					if (!blockEntities.contains(blockEntity)) {
						blockEntities.add(blockEntity);
					}
				}
			}
		}

		return blockEntities;
	}

	public static List<BlockPos> getAllTaggedTileEntityPositionsNearbyEntity(TagKey<Block> blockTag, Integer radius, Level level, Entity entity) {
		return getAllTaggedTileEntityPositionsNearbyPosition(blockTag, radius, level, entity.blockPosition());
	}

	public static List<BlockPos> getAllTaggedTileEntityPositionsNearbyPosition(TagKey<Block> blockTag, Integer radius, Level level, BlockPos pos) {
		List<BlockPos> nearbyPositions = new ArrayList<BlockPos>();
		List<BlockEntity> blockEntities = getBlockEntitiesAroundPosition(level, pos, radius);

		for (BlockEntity loadedBlockEntity : blockEntities) {
			BlockState loadedBlockState = loadedBlockEntity.getBlockState();
			if (loadedBlockState == null) {
				continue;
			}

			if (loadedBlockState.is(blockTag)) {
				BlockPos loadedBlockEntityPos = loadedBlockEntity.getBlockPos();
				if (loadedBlockEntityPos.closerThan(new Vec3i(pos.getX(), pos.getY(), pos.getZ()), radius)) {
					nearbyPositions.add(loadedBlockEntity.getBlockPos());
				}
			}
		}

		return nearbyPositions;
	}

	public static List<BlockPos> getAllTileEntityPositionsNearbyEntity(BlockEntityType<?> blockEntityType, Integer radius, Level level, Entity entity) {
		return getAllTileEntityPositionsNearbyPosition(blockEntityType, radius, level, entity.blockPosition());
	}

	public static List<BlockPos> getAllTileEntityPositionsNearbyPosition(BlockEntityType<?> blockEntityType, Integer radius, Level level, BlockPos pos) {
		List<BlockPos> nearbyPositions = new ArrayList<BlockPos>();
		List<BlockEntity> blockEntities = getBlockEntitiesAroundPosition(level, pos, radius);

		for (BlockEntity loadedBlockEntity : blockEntities) {
			BlockEntityType<?> loadedBlockEntityType = loadedBlockEntity.getType();
			if (loadedBlockEntityType == null) {
				continue;
			}

			if (loadedBlockEntityType.equals(blockEntityType)) {
				BlockPos loadedBlockEntityPos = loadedBlockEntity.getBlockPos();
				if (loadedBlockEntityPos.closerThan(new Vec3i(pos.getX(), pos.getY(), pos.getZ()), radius)) {
					nearbyPositions.add(loadedBlockEntity.getBlockPos());
				}
			}
		}

		return nearbyPositions;
	}

	public static BlockPos getRequestedBlockAroundEntitySpawn(Block rawQueryBlock, Integer radius, Double radiusModifier, Level level, Entity entity) {
		Block requestedBlock = processCommonBlock(rawQueryBlock);
		WeakHashMap<Level, List<BlockPos>> levelBlocks = getMap(requestedBlock);

		BlockPos entityPos = entity.blockPosition();

		List<BlockPos> currentBlocks;
		BlockPos removeBlockPos = null;

		if (levelBlocks.containsKey(level)) {
			currentBlocks = levelBlocks.get(level);

			List<BlockPos> currentBlocksToRemove = new ArrayList<BlockPos>();
			for (BlockPos currentBlock : currentBlocks) {
				if (!level.getChunkSource().hasChunk(currentBlock.getX() >> 4, currentBlock.getZ() >> 4)) {
					currentBlocksToRemove.add(currentBlock);
					continue;
				}
				if (!level.getBlockState(currentBlock).getBlock().equals(requestedBlock)) {
					currentBlocksToRemove.add(currentBlock);
					continue;
				}

				if (currentBlock.closerThan(entityPos, radius*radiusModifier)) {
					return currentBlock.immutable();
				}
			}

			if (currentBlocksToRemove.size() > 0) {
				for (BlockPos blockToRemove : currentBlocksToRemove) {
					currentBlocks.remove(blockToRemove);
				}
			}
		}
		else {
			currentBlocks = new ArrayList<BlockPos>();
		}

		// Timeout function which prevents too many of the loop through blocks.
		Map<Date, BlockPos> timeouts;
		if (timeoutPositions.containsKey(level)) {
			timeouts = timeoutPositions.get(level);

			List<Date> timeoutsToRemove = new ArrayList<Date>();
			if (timeouts.size() > 0) {
				Date now = new Date();
				for (Date timeoutDate : timeouts.keySet()) {
					BlockPos timeoutPos = timeouts.get(timeoutDate);
					if (removeBlockPos != null) {
						if (timeoutPos.closerThan(removeBlockPos, 64)) {
							timeoutsToRemove.add(timeoutDate);
						}
					}
					long millisecondsPassed = (now.getTime()-timeoutDate.getTime());
					if (millisecondsPassed > CollectiveConfigHandler.findABlockCheckAroundEntitiesDelayMs) {
						timeoutsToRemove.add(timeoutDate);
						continue;
					}
					if (timeoutPos.closerThan(entityPos, radius*radiusModifier)) {
						return null;
					}
				}
			}

			if (timeoutsToRemove.size() > 0) {
				for (Date timeoutToRemove : timeoutsToRemove) {
					timeouts.remove(timeoutToRemove);
				}
			}
		}
		else {
			timeouts = new HashMap<Date, BlockPos>();
		}

		if (GlobalVariables.blocksWithTileEntity.containsKey(requestedBlock)) {
			List<BlockEntity> blockEntities = getBlockEntitiesAroundPosition(level, entityPos, radius);
			BlockEntityType<?> blockEntityTypeToFind = GlobalVariables.blocksWithTileEntity.get(requestedBlock);

			for (BlockEntity loadedBlockEntity : blockEntities) {
				BlockEntityType<?> loadedBlockEntityType = loadedBlockEntity.getType();
				if (loadedBlockEntityType == null) {
					continue;
				}

				if (loadedBlockEntityType.equals(blockEntityTypeToFind)) {
					BlockPos loadedBlockEntityPos = loadedBlockEntity.getBlockPos();

					if (loadedBlockEntityPos.closerThan(entityPos, radius*radiusModifier)) {
						currentBlocks.add(loadedBlockEntityPos.immutable());
						levelBlocks.put(level, currentBlocks);
						getMapFromBlock.put(requestedBlock, levelBlocks);

						return loadedBlockEntityPos.immutable();
					}
				}
			}
		}
		else {
			int r = radius;
			for (int x = -r; x < r; x++) {
				for (int y = -r; y < r; y++) {
					for (int z = -r; z < r; z++) {
						BlockPos checkPos = entityPos.east(x).north(y).above(z);
						BlockState state = level.getBlockState(checkPos);
						if (state.getBlock().equals(requestedBlock)) {
							currentBlocks.add(checkPos.immutable());
							levelBlocks.put(level, currentBlocks);
							getMapFromBlock.put(requestedBlock, levelBlocks);

							return checkPos.immutable();
						}
					}
				}
			}
		}

		timeouts.put(new Date(), entityPos.immutable());
		timeoutPositions.put(level, timeouts);
		return null;
	}

	public static BlockPos updatePlacedBlock(Block requestedBlock, BlockPos blockPos, Level level) {
		BlockState state = level.getBlockState(blockPos);
		if (state.getBlock().equals(requestedBlock)) {
			WeakHashMap<Level, List<BlockPos>> levelBlocks = getMap(requestedBlock);

			List<BlockPos> currentBlocks;
			if (levelBlocks.containsKey(level)) {
				currentBlocks = levelBlocks.get(level);
			}
			else {
				currentBlocks = new ArrayList<BlockPos>();
			}

			if (!currentBlocks.contains(blockPos)) {
				currentBlocks.add(blockPos);
				levelBlocks.put(level, currentBlocks);
				getMapFromBlock.put(requestedBlock, levelBlocks);
			}
			return blockPos;
		}

		return null;
	}

	// Internal util functions
	private static WeakHashMap<Level,List<BlockPos>> getMap(Block requestedBlock) {
		WeakHashMap<Level, List<BlockPos>> levelBlocks;
		if (getMapFromBlock.containsKey(requestedBlock)) {
			levelBlocks = getMapFromBlock.get(requestedBlock);
		}
		else {
			levelBlocks = new WeakHashMap<Level, List<BlockPos>>();
		}

		return levelBlocks;
	}

	private static Block processCommonBlock(Block requestedBlock) {
		Block blockToReturn = requestedBlock;
		if (requestedBlock instanceof StandingSignBlock || requestedBlock instanceof WallSignBlock) {
			blockToReturn = Blocks.OAK_SIGN;
		}

		return blockToReturn;
	}
}
