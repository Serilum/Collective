package com.serilum.collective.fabric.mixin;

import com.serilum.collective.fabric.callbacks.CollectiveEntityEvents;
import com.serilum.collective.fabric.callbacks.CollectiveItemEvents;
import com.serilum.collective.fabric.events.CollectiveFabricEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = LivingEntity.class, priority = 1001)
public abstract class LivingEntityMixin {
	@Shadow protected ItemStack useItem;

	@Shadow public abstract InteractionHand getUsedItemHand();

	@Unique private ItemStack collective$finishingStack = ItemStack.EMPTY;

	@Inject(method = "tick()V", at = @At(value = "HEAD"))
	public void LivingEntity_tick(CallbackInfo ci) {
		Entity entity = (Entity)(Object)this;
		Level level = entity.level();

		CollectiveEntityEvents.LIVING_TICK.invoker().onTick(level, entity);
	}
	
	@Inject(method = "die(Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At(value = "HEAD"), cancellable = true)
	public void LivingEntity_die(DamageSource damageSource, CallbackInfo ci) {
		Entity entity = (Entity)(Object)this;
		if (!CollectiveEntityEvents.LIVING_ENTITY_DEATH.invoker().onDeath(entity.level(), entity, damageSource)) {
			ci.cancel();
		}
	}
	
	@Inject(method = "calculateFallDamage(DF)I", at = @At(value = "RETURN"), cancellable = true)
	protected void LivingEntity_calculateFallDamage(double fallDistance, float damageMultiplier, CallbackInfoReturnable<Integer> cir) {
		LivingEntity livingEntity = (LivingEntity)(Object)this;
		if (livingEntity.is(EntityTypeTags.FALL_DAMAGE_IMMUNE)) {
			return;
		}

		if (CollectiveEntityEvents.ON_FALL_DAMAGE_CALC.invoker().onFallDamageCalc(livingEntity.level(), livingEntity, fallDistance, damageMultiplier) == 0) {
			cir.setReturnValue(0);
		}
	}
	
	@ModifyVariable(method = "actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V", at = @At(value= "INVOKE_ASSIGN", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"), argsOnly = true)
	private float LivingEntity_actuallyHurt(float g, ServerLevel serverLevel, DamageSource damageSource, float damage) {
		LivingEntity livingEntity = (LivingEntity)(Object)this;
		Level level = livingEntity.level();

		float newDamage = CollectiveEntityEvents.ON_LIVING_DAMAGE_CALC.invoker().onLivingDamageCalc(level, livingEntity, damageSource, g);
		if (newDamage != -1 && newDamage != g) {
			return newDamage;
		}
		
		return g;
	}

	@Inject(method = "hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z", at = @At(value = "HEAD"), cancellable = true)
	public void LivingEntity_hurt(ServerLevel serverLevel, DamageSource damageSource, float f, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity livingEntity = (LivingEntity)(Object)this;
		Level level = livingEntity.level();

		if (!CollectiveEntityEvents.ON_LIVING_ATTACK.invoker().onLivingAttack(level, livingEntity, damageSource, f)) {
			cir.setReturnValue(false);
		}
	}
	
	@Inject(method = "dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At(value = "HEAD"))
	protected void dropAllDeathLootHead(ServerLevel serverLevel, DamageSource damageSource, CallbackInfo ci) {
		CollectiveFabricEvents.onLivingEntityStartsDroppingLoot((LivingEntity)(Object)this);
	}

	@Inject(method = "dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At(value = "TAIL"))
	protected void dropAllDeathLoot(ServerLevel serverLevel, DamageSource damageSource, CallbackInfo ci) {
		LivingEntity livingEntity = (LivingEntity)(Object)this;
		Level level = livingEntity.level();

		CollectiveEntityEvents.ON_ENTITY_IS_DROPPING_LOOT.invoker().onDroppingLoot(level, livingEntity, damageSource);

		List<ItemEntity> drops = CollectiveFabricEvents.onLivingEntityStopsDroppingLoot(livingEntity);
		CollectiveEntityEvents.ON_LIVING_ENTITY_DROPS.invoker().onLivingDrops(level, livingEntity, damageSource, drops);
	}

	@Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At(value = "RETURN"))
	private void LivingEntity_drop(ItemStack itemStack, boolean thrownFromHand, Prediction prediction, CallbackInfoReturnable<ItemEntity> cir) {
		if (cir.getReturnValue() == null) {
			return;
		}

		LivingEntity livingEntity = (LivingEntity)(Object)this;
		if (livingEntity instanceof Player player) {
			CollectiveItemEvents.ON_ITEM_TOSSED.invoker().onItemTossed(player, itemStack);
		}
	}
	
	@Inject(method = "jumpFromGround", at = @At(value = "TAIL"))
	protected void LivingEntity_jumpFromGround(CallbackInfo ci) {
		LivingEntity livingEntity = (LivingEntity)(Object)this;
		Level level = livingEntity.level();

		CollectiveEntityEvents.ON_ENTITY_IS_JUMPING.invoker().onLivingJump(level, livingEntity);
	}

	@Inject(method = "completeUsingItem()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
	protected void LivingEntity_completeUsingItem(CallbackInfo ci) {
		collective$finishingStack = useItem.copy();
	}

	@ModifyVariable(method = "completeUsingItem()V", at = @At(value = "INVOKE_ASSIGN", target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"), ordinal = 0)
	private ItemStack LivingEntity_completeUsingItem_result(ItemStack resultStack) {
		LivingEntity livingEntity = (LivingEntity)(Object)this;
		if (!(livingEntity instanceof Player player)) {
			return resultStack;
		}

		ItemStack changedStack = CollectiveItemEvents.ON_ITEM_USE_FINISHED.invoker().onItemUsedFinished(player, collective$finishingStack, resultStack, getUsedItemHand());
		if (changedStack != null) {
			return changedStack;
		}

		return resultStack;
	}
}
