package com.natamus.collective.neoforge.mixin;

import com.natamus.collective.data.EntityDataHolder;
import com.natamus.collective.services.helpers.EntityDataHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Entity.class, priority = 1001)
public class EntityMixin implements EntityDataHolder {
	@Unique private CompoundTag collective$stored = new CompoundTag();

	@Override
	public CompoundTag collective$getStored() {
		return collective$stored;
	}

	@Override
	public void collective$setStored(CompoundTag data) {
		collective$stored = data;
	}

	@Inject(method = "saveWithoutId(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;", at = @At(value = "TAIL"))
	public void Entity_saveWithoutId(CompoundTag compound, CallbackInfoReturnable<CompoundTag> cir) {
		if (!collective$stored.isEmpty()) {
			compound.put(EntityDataHelper.KEY, collective$stored.copy());
		}
	}

	@Inject(method = "load(Lnet/minecraft/nbt/CompoundTag;)V", at = @At(value = "TAIL"))
	public void Entity_load(CompoundTag compound, CallbackInfo ci) {
		collective$stored = compound.getCompound(EntityDataHelper.KEY);
	}
}
