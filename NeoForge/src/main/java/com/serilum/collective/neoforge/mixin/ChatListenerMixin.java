package com.serilum.collective.neoforge.mixin;

import com.mojang.authlib.GameProfile;
import com.serilum.collective.globalcallbacks.CollectiveChatCallback;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.time.Instant;
import java.util.UUID;

@Mixin(value = ChatListener.class, priority = 1001)
public class ChatListenerMixin {
	@Unique private ChatType collective$chatType;
	@Unique private UUID collective$senderUUID;

	@Inject(method = "showMessageToPlayer", at = @At(value = "HEAD"))
	private void showMessageToPlayer(ChatType.Bound boundChatType, PlayerChatMessage message, Component displayedContent, GameProfile sender, boolean onlyShowSecure, Instant received, CallbackInfoReturnable<Boolean> cir) {
		collective$chatType = boundChatType.chatType().value();
		collective$senderUUID = sender.id();
	}

	@Inject(method = "lambda$handleDisguisedChatMessage$0", at = @At(value = "HEAD"))
	private void handleDisguisedChatMessage(ChatType.Bound boundChatType, Component message, Instant received, CallbackInfoReturnable<Boolean> cir) {
		collective$chatType = boundChatType.chatType().value();
		collective$senderUUID = null;
	}

	@ModifyArg(method = {"showMessageToPlayer", "lambda$handleDisguisedChatMessage$0"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;addPlayerMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V"), index = 0)
	private Component addPlayerMessage(Component decoratedMessage) {
		return CollectiveChatCallback.CLIENT_CHAT_RECEIVED.invoker().onClientChat(collective$chatType, decoratedMessage, collective$senderUUID);
	}
}
