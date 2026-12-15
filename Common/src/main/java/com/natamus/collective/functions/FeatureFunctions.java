package com.natamus.collective.functions;

import com.natamus.collective.data.GlobalVariables;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class FeatureFunctions {
	public static boolean placeBonusChest(Level level, BlockPos blockPos) {
		ChunkPos chunkPos = new ChunkPos(blockPos);
		List<Integer> shuffledXs = IntStream.rangeClosed(chunkPos.getMinBlockX(), chunkPos.getMaxBlockX()).boxed().collect(Collectors.toList());
		Collections.shuffle(shuffledXs, GlobalVariables.random);
		List<Integer> shuffledZs = IntStream.rangeClosed(chunkPos.getMinBlockZ(), chunkPos.getMaxBlockZ()).boxed().collect(Collectors.toList());
		Collections.shuffle(shuffledZs, GlobalVariables.random);
		BlockPos.MutableBlockPos mutableBlockPos = new BlockPos.MutableBlockPos();

		for(Integer x : shuffledXs) {
			for(Integer z : shuffledZs) {
				mutableBlockPos.set(x, 0, z);
				BlockPos heightMapPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, mutableBlockPos);
				if (level.isEmptyBlock(heightMapPos) || level.getBlockState(heightMapPos).getCollisionShape(level, heightMapPos).isEmpty()) {
					level.setBlock(heightMapPos, Blocks.CHEST.defaultBlockState(), 2);
					RandomizableContainerBlockEntity.setLootTable(level, GlobalVariables.randomSource, heightMapPos, BuiltInLootTables.SPAWN_BONUS_CHEST);
					BlockState blockState = Blocks.TORCH.defaultBlockState();

					for(Direction direction : Direction.Plane.HORIZONTAL) {
						BlockPos torchPos = heightMapPos.relative(direction);
						if (blockState.canSurvive(level, torchPos)) {
							level.setBlock(torchPos, blockState, 2);
						}
					}
					
					return true;
				}
			}
		}
		
		return false;
	}
}
