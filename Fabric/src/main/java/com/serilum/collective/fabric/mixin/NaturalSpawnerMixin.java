package com.serilum.collective.fabric.mixin;

import com.serilum.collective.events.CollectiveSpawnCheckEvents;
import com.serilum.collective.fabric.callbacks.CollectiveSpawnEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NaturalSpawner.class, priority = 1001)
public class NaturalSpawnerMixin {
	@Inject(method = "isValidPositionForMob(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;D)Z", at = @At(value = "RETURN"), cancellable = true)
	private static void NaturalSpawner_isValidPositionForMob(ServerLevel serverLevel, Mob mob, double nearestPlayerDistanceSqr, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValue()) {
			return;
		}

		if (!CollectiveSpawnEvents.MOB_CHECK_SPAWN.invoker().onMobCheckSpawn(mob, serverLevel, null, EntitySpawnReason.NATURAL)) {
			cir.setReturnValue(false);
		}
		else if (!CollectiveSpawnCheckEvents.onMobCheckSpawn(mob, serverLevel, null, EntitySpawnReason.NATURAL)) {
			cir.setReturnValue(false);
		}
	}
}
