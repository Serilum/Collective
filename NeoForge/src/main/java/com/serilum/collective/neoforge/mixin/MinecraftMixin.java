package com.serilum.collective.neoforge.mixin;

import com.mojang.authlib.services.signaling.MinecraftServicesSignalingService;
import com.serilum.collective.config.CollectiveConfigHandler;
import com.serilum.collective.data.BlockEntityData;
import com.serilum.collective.services.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Minecraft.class, priority = 1001)
public class MinecraftMixin {
	@Shadow public ClientLevel level;

	@Inject(method = "setLevel(Lnet/minecraft/client/multiplayer/ClientLevel;)V", at = @At(value = "HEAD"))
	public void Minecraft_setLevel(ClientLevel clientLevel, CallbackInfo ci) {
		BlockEntityData.removeLevelFromCache(level);
	}

	@Redirect(method = "<init>(Lnet/minecraft/client/main/GameConfig;)V", at = @At(value = "INVOKE", target = "Lcom/mojang/authlib/services/signaling/MinecraftServicesSignalingService;start()V"))
	public void Minecraft_init_startSignalingClient(MinecraftServicesSignalingService signalingClient) {
		if (!Services.MODLOADER.isDevelopmentEnvironment()) {
			signalingClient.start();
		}
	}

	@Inject(method = "createTitle", at = @At("RETURN"), cancellable = true)
	private void Minecraft_createTitle(CallbackInfoReturnable<String> cir) {
		if (CollectiveConfigHandler.updateMinecraftWindowTitleInDevMode && Services.MODLOADER.isDevelopmentEnvironment()) {
			cir.setReturnValue("Minecraft · Dev mode · " + Services.MODLOADER.getModLoaderName());
		}
	}
}
