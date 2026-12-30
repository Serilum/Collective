package com.serilum.collective.neoforge.mixin.compat;

import com.serilum.collective.compat.SplashCompatibility;
import com.serilum.collective.services.Services;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class SplashCompatibilityMixins {
	// FancyMenu
	@Pseudo
	@Mixin(targets = "de.keksuccino.fancymenu.util.rendering.ui.widget.MinecraftSplashRenderer", priority = 1001, remap = false)
	public static class MinecraftSplashRendererMixin {
		@Shadow private @Final @Mutable Component splash;

		@Inject(method = "renderAt", at = @At(value = "HEAD"))
		public void renderAt(CallbackInfo ci) {
			if (Services.MODLOADER.isModLoaded("cycletitlescreensplash") && SplashCompatibility.shownSplash != null) {
				this.splash = SplashCompatibility.shownSplash;
			}
		}
	}
}
