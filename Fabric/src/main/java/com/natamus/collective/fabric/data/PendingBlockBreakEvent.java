package com.natamus.collective.fabric.data;

import net.minecraft.core.BlockPos;

public interface PendingBlockBreakEvent {
	BlockPos collective$getPendingBlockBreakEventPos();

	void collective$setPendingBlockBreakEventPos(BlockPos blockPos);
}
