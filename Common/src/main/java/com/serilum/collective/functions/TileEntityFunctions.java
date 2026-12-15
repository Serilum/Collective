package com.serilum.collective.functions;

import com.serilum.collective.data.GlobalVariables;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TileEntityFunctions {
	public static void updateTileEntity(Level level, BlockPos pos) {
		BlockEntity blockEntity = level.getBlockEntity(pos);
		updateTileEntity(level, pos, blockEntity);
	}
	public static void updateTileEntity(Level level, BlockPos pos, BlockEntity blockEntity) {
		BlockState state = level.getBlockState(pos);
		updateTileEntity(level, pos, state, blockEntity);
	}
	public static void updateTileEntity(Level level, BlockPos pos, BlockState state, BlockEntity blockEntity) {
		level.setBlocksDirty(pos, state, state);
		level.sendBlockUpdated(pos, state, state, 3);
		blockEntity.setChanged();
	}

	public static void setMobSpawnerDelay(BaseSpawner spawner, int delay) {
		spawner.spawnDelay = delay;
	}
	public static void resetMobSpawnerDelay(BaseSpawner spawner, int min, int max) {
		setMobSpawnerDelay(spawner, min + GlobalVariables.random.nextInt(max - min));
	}
	public static void resetMobSpawnerDelay(BaseSpawner spawner) {
		resetMobSpawnerDelay(spawner, 200, 800);
	}
}
