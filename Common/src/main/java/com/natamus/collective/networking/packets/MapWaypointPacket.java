package com.natamus.collective.networking.packets;

import com.natamus.collective.compat.MapModClientCompatibility;
import com.natamus.collective.implementations.networking.data.PacketContext;
import com.natamus.collective.implementations.networking.data.Side;
import com.natamus.collective.util.CollectiveReference;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

public class MapWaypointPacket {
	public static final ResourceLocation CHANNEL = ResourceLocation.fromNamespaceAndPath(CollectiveReference.MOD_ID, "map_waypoint");

	public final String name;
	public final BlockPos pos;
	public final ResourceLocation dimension;
	public final ChatFormatting colour;
	public final boolean addedToJourneyMap;

	public MapWaypointPacket(String name, BlockPos pos, ResourceLocation dimension, ChatFormatting colour, boolean addedToJourneyMap) {
		this.name = name;
		this.pos = pos;
		this.dimension = dimension;
		this.colour = colour;
		this.addedToJourneyMap = addedToJourneyMap;
	}

	public static MapWaypointPacket decode(FriendlyByteBuf buf) {
		return new MapWaypointPacket(buf.readUtf(), buf.readBlockPos(), buf.readResourceLocation(), ChatFormatting.values()[buf.readVarInt()], buf.readBoolean());
	}

	public void encode(FriendlyByteBuf buf) {
		buf.writeUtf(name);
		buf.writeBlockPos(pos);
		buf.writeResourceLocation(dimension);
		buf.writeVarInt(colour.ordinal());
		buf.writeBoolean(addedToJourneyMap);
	}

	public static void handle(PacketContext<MapWaypointPacket> ctx) {
		if (!Side.CLIENT.equals(ctx.side())) {
			return;
		}

		MapWaypointPacket packet = ctx.message();
		MapModClientCompatibility.addServerWaypoint(packet.name, packet.pos, ResourceKey.create(Registries.DIMENSION, packet.dimension), packet.colour, packet.addedToJourneyMap);
	}
}
