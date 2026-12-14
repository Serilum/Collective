package com.natamus.collective.compat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public class MapModClientCompatibility {
	public static void shareWaypoint(String name, BlockPos pos, ResourceKey<Level> dimension, ChatFormatting colour) {
		if (name.isEmpty()) {
			return;
		}

		if (MapModCompatibility.isXaerosMinimapLoaded()) {
			showSystemMessage("xaero-waypoint:" + MapModCompatibility.getXaerosShareArguments(name, pos, dimension, colour));
		}
		else if (MapModCompatibility.isJourneyMapLoaded()) {
			showSystemMessage(MapModCompatibility.getJourneyMapShareText(name, pos, dimension));
		}
	}

	public static void addWaypoint(String name, BlockPos pos, ResourceKey<Level> dimension, ChatFormatting colour) {
		if (name.isEmpty()) {
			return;
		}

		if (MapModCompatibility.isXaerosMinimapLoaded()) {
			sendCommand("xaero_waypoint_add:" + MapModCompatibility.getXaerosAddArguments(name, pos, dimension, colour));
		}

		if (!MapModCompatibility.isJourneyMapLoaded()) {
			return;
		}

		if (Minecraft.getInstance().hasSingleplayerServer()) {
			sendCommand(MapModCompatibility.getJourneyMapCreateCommand(name, pos, dimension, colour, "@s"));
		}
		else {
			showSystemMessage(MapModCompatibility.getJourneyMapShareText(name, pos, dimension));
		}
	}

	public static void addServerWaypoint(String name, BlockPos pos, ResourceKey<Level> dimension, ChatFormatting colour, boolean addedToJourneyMap) {
		if (MapModCompatibility.isXaerosMinimapLoaded()) {
			showSystemMessage("xaero-waypoint:" + MapModCompatibility.getXaerosShareArguments(name, pos, dimension, colour));
		}
		else if (MapModCompatibility.isJourneyMapLoaded() && !addedToJourneyMap) {
			showSystemMessage(MapModCompatibility.getJourneyMapShareText(name, pos, dimension));
		}
	}

	private static void sendCommand(String command) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection != null) {
			connection.sendCommand(command);
		}
	}

	private static void showSystemMessage(String text) {
		Minecraft.getInstance().gui.chatListener().handleSystemMessage(Component.literal(text), true);
	}
}
