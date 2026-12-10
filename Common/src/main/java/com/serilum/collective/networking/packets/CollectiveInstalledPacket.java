package com.serilum.collective.networking.packets;

import com.serilum.collective.implementations.networking.data.PacketContext;
import com.serilum.collective.util.CollectiveReference;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;

public class CollectiveInstalledPacket {
	public static final Identifier CHANNEL = Identifier.fromNamespaceAndPath(CollectiveReference.MOD_ID, "collective_installed_packet");

	public CollectiveInstalledPacket() {
	}

	public static CollectiveInstalledPacket decode(FriendlyByteBuf buf) {
		return new CollectiveInstalledPacket();
	}

	public void encode(FriendlyByteBuf buf) {
	}

	public static void handle(PacketContext<CollectiveInstalledPacket> ctx) {
	}
}
