package com.natamus.collective.neoforge.mixin.compat;

import com.natamus.collective.compat.LootViewerCompatibility;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

public class LootViewerCompatibilityMixins {
	// Advanced Loot Info
	@Pseudo
	@Mixin(targets = "com.yanny.ali.network.AbstractServer", priority = 1001, remap = false)
	public static class AbstractServerMixin {
		@Inject(method = "collectLootTables", at = @At(value = "RETURN"))
		private static void collectLootTables(ReloadableServerRegistries.Holder lootRegistries, CallbackInfoReturnable<Map<ResourceLocation, LootTable>> cir) {
			LootViewerCompatibility.addExtraMobDropsToLootTables(cir.getReturnValue(), lootRegistries);
		}
	}

	// Just Enough Resources
	@Pseudo
	@Mixin(targets = "jeresources.util.LootTableHelper", priority = 1001, remap = false)
	public static class LootTableHelperMixin {
		@ModifyVariable(method = "getPools", at = @At(value = "HEAD"), argsOnly = true)
		private static LootTable getPools(LootTable lootTable) {
			IntegratedServer integratedServer = Minecraft.getInstance().getSingleplayerServer();
			if (integratedServer == null) {
				return lootTable;
			}

			return LootViewerCompatibility.getLootTableWithExtraMobDrops(lootTable, integratedServer.reloadableRegistries());
		}
	}
}
