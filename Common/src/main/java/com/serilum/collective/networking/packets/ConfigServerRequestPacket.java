package com.serilum.collective.networking.packets;

import com.serilum.collective.config.DuskConfigServerConfig;
import com.serilum.collective.implementations.networking.api.Dispatcher;
import com.serilum.collective.implementations.networking.data.PacketContext;
import com.serilum.collective.implementations.networking.data.Side;
import com.serilum.collective.util.CollectiveReference;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public class ConfigServerRequestPacket {
	public static final Identifier CHANNEL = Identifier.fromNamespaceAndPath(CollectiveReference.MOD_ID, "config_server_request");

	public final String modId;

	public ConfigServerRequestPacket(String modId) {
		this.modId = modId;
	}

	public static ConfigServerRequestPacket decode(FriendlyByteBuf buf) {
		return new ConfigServerRequestPacket(buf.readUtf());
	}

	public void encode(FriendlyByteBuf buf) {
		buf.writeUtf(modId);
	}

	public static void handle(PacketContext<ConfigServerRequestPacket> ctx) {
		if (!Side.SERVER.equals(ctx.side()) || !(ctx.sender() instanceof ServerPlayer player)) {
			return;
		}

		String modId = ctx.message().modId;
		List<String> parts = PacketParts.split(DuskConfigServerConfig.getServerConfig(player, modId), ConfigServerValuesPacket.partLength);
		for (int i = 0; i < parts.size(); i++) {
			boolean isLastPart = i == parts.size() - 1;
			Dispatcher.sendToClient(new ConfigServerValuesPacket(modId, parts.get(i), isLastPart), player);
		}
	}
}
