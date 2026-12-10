package com.serilum.collective.neoforge.mixin;

import com.serilum.collective.worldcreation.WorldCreationRows;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CreateWorldScreen.class, priority = 1001)
public class CreateWorldScreenMixin {
	@Inject(method = "init", at = @At(value = "HEAD"))
	private void init(CallbackInfo ci) {
		WorldCreationRows.prepareCreateWorldScreen((CreateWorldScreen)(Object)this);
	}

	@ModifyArg(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/tabs/MenuTabBar$Builder;addTab(Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/components/tabs/Tab;)Lnet/minecraft/client/gui/components/tabs/MenuTabBar$Builder;"), index = 1)
	private Tab init_addTab(Component tabTitle, Tab tab) {
		WorldCreationRows.addRowsToTab((CreateWorldScreen)(Object)this, tabTitle, tab);
		return tab;
	}

	@Inject(method = "popScreen", at = @At(value = "HEAD"))
	private void popScreen(CallbackInfo ci) {
		WorldCreationRows.forgetCreateWorldScreen();
	}
}
