package com.natamus.collective.data;

import net.minecraft.nbt.CompoundTag;

public interface EntityDataHolder {
	CompoundTag collective$getStored();

	void collective$setStored(CompoundTag data);
}
