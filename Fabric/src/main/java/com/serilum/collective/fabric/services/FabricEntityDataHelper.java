package com.serilum.collective.fabric.services;

import com.serilum.collective.data.EntityDataHolder;
import com.serilum.collective.services.helpers.EntityDataHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public class FabricEntityDataHelper implements EntityDataHelper {
	@Override
	public void init() {
	}

	@Override
	public CompoundTag getStored(Entity entity) {
		if (entity instanceof EntityDataHolder holder) {
			return holder.collective$getStored();
		}
		return new CompoundTag();
	}

	@Override
	public void setStored(Entity entity, CompoundTag data) {
		if (entity instanceof EntityDataHolder holder) {
			holder.collective$setStored(data);
		}
	}
}
