package com.natamus.collective.neoforge.mixin;

import com.natamus.collective.functions.RecipeFunctions;
import net.minecraft.advancements.criterion.InventoryChangeTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = InventoryChangeTrigger.class, priority = 1001)
public class InventoryChangeTriggerMixin {
	@Inject(method = "trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/ItemStack;)V", at = @At(value = "HEAD"))
	public void trigger(ServerPlayer serverPlayer, Inventory inventory, ItemStack changedItem, CallbackInfo ci) {
		RecipeFunctions.unlockSerilumRecipesWithIngredient(serverPlayer, changedItem);
	}
}
