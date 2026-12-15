package com.serilum.collective.neoforge.mixin;

import com.serilum.collective.data.EntityDataHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerPlayer.class, priority = 1001)
public class ServerPlayerMixin {
	@Inject(method = "restoreFrom(Lnet/minecraft/server/level/ServerPlayer;Z)V", at = @At(value = "TAIL"))
	public void ServerPlayer_restoreFrom(ServerPlayer oldPlayer, boolean restoreAll, CallbackInfo ci) {
		CompoundTag stored = ((EntityDataHolder)oldPlayer).collective$getStored();
		((EntityDataHolder)this).collective$setStored(stored);
	}
}
