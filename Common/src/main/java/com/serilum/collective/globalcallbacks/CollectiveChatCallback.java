package com.serilum.collective.globalcallbacks;

import com.serilum.collective.implementations.event.Event;
import com.serilum.collective.implementations.event.EventFactory;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;

import java.util.UUID;

public class CollectiveChatCallback {
	private CollectiveChatCallback() { }

	public static final Event<On_Client_Chat> CLIENT_CHAT_RECEIVED = EventFactory.createArrayBacked(On_Client_Chat.class, callbacks -> (chatType, message, senderUUID) -> {
		for (On_Client_Chat callback : callbacks) {
			Component newMessage = callback.onClientChat(chatType, message, senderUUID);
			if (newMessage != message) {
				return newMessage;
			}
		}

		return message;
	});

	@FunctionalInterface
	public interface On_Client_Chat {
		 Component onClientChat(ChatType chatType, Component message, UUID senderUUID);
	}
}
