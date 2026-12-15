package com.serilum.collective.neoforge.services;

import com.serilum.collective.data.EntityDataHolder;
import com.serilum.collective.networking.packets.EntityDataSyncPacket;
import com.serilum.collective.services.helpers.EntityDataHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public class NeoForgeEntityDataHelper implements EntityDataHelper {
	@Override
	public void init() {
		NeoForge.EVENT_BUS.addListener(NeoForgeEntityDataHelper::onStartTracking);
	}

	private static void onStartTracking(PlayerEvent.StartTracking event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			EntityDataSyncPacket.syncToPlayer(event.getTarget(), player);
		}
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
