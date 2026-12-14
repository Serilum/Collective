package com.natamus.collective.compat;

import com.natamus.collective.functions.TaskFunctions;
import com.natamus.collective.implementations.networking.api.Dispatcher;
import com.natamus.collective.networking.packets.MapWaypointPacket;
import com.natamus.collective.services.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.Level;

import java.util.concurrent.atomic.AtomicBoolean;

public class MapModCompatibility {
	public static boolean isXaerosMinimapLoaded() {
		return Services.MODLOADER.isModLoaded("xaerominimap");
	}

	public static boolean isJourneyMapLoaded() {
		return Services.MODLOADER.isModLoaded("journeymap");
	}

	public static boolean isMapModLoaded() {
		return isXaerosMinimapLoaded() || isJourneyMapLoaded();
	}

	public static void addWaypoint(ServerPlayer player, String name, BlockPos pos, ResourceKey<Level> dimension, ChatFormatting colour) {
		if (name.isEmpty()) {
			return;
		}

		MinecraftServer server = player.level().getServer();
		TaskFunctions.enqueueCollectiveServerTask(server, () -> sendWaypoint(player, name, pos, dimension, colour), 1);
	}

	private static void sendWaypoint(ServerPlayer player, String name, BlockPos pos, ResourceKey<Level> dimension, ChatFormatting colour) {
		boolean addedToJourneyMap = false;
		if (isJourneyMapLoaded()) {
			addedToJourneyMap = addJourneyMapWaypoint(player, name, pos, dimension, colour);
		}

		if (Dispatcher.isRegisteredOnClient(MapWaypointPacket.class, player)) {
			Dispatcher.sendToClient(new MapWaypointPacket(name, pos, dimension.identifier(), colour, addedToJourneyMap), player);
		}
	}

	private static boolean addJourneyMapWaypoint(ServerPlayer player, String name, BlockPos pos, ResourceKey<Level> dimension, ChatFormatting colour) {
		AtomicBoolean added = new AtomicBoolean(false);
		CommandSourceStack playerSource = player.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
		CommandSourceStack source = playerSource.withCallback((success, result) -> added.set(success));
		String command = getJourneyMapCreateCommand(name, pos, dimension, colour, "@s");

		player.level().getServer().getCommands().performPrefixedCommand(source, command);
		return added.get();
	}

	public static String getJourneyMapCreateCommand(String name, BlockPos pos, ResourceKey<Level> dimension, ChatFormatting colour, String target) {
		String quotedName = "\"" + name.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
		return "jm waypoint create " + quotedName + " " + dimension.identifier() + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + getJourneyMapColour(colour) + " " + target + " false";
	}

	public static String getJourneyMapShareText(String name, BlockPos pos, ResourceKey<Level> dimension) {
		return "[name:\"" + name.replace("\"", "'") + "\", x:" + pos.getX() + ", y:" + pos.getY() + ", z:" + pos.getZ() + ", dim:" + dimension.identifier() + "]";
	}

	public static String getXaerosShareArguments(String name, BlockPos pos, ResourceKey<Level> dimension, ChatFormatting colour) {
		return getXaerosArguments(toXaerosFormat(getXaerosName(name)), toXaerosFormat(getXaerosInitial(name)), pos, dimension, colour);
	}

	public static String getXaerosAddArguments(String name, BlockPos pos, ResourceKey<Level> dimension, ChatFormatting colour) {
		return getXaerosArguments(getXaerosName(name), getXaerosInitial(name), pos, dimension, colour);
	}

	private static String getXaerosArguments(String waypointName, String initial, BlockPos pos, ResourceKey<Level> dimension, ChatFormatting colour) {
		String dimensionNode = toXaerosFormat(getXaerosDimensionNode(dimension));
		return waypointName + ":" + initial + ":" + pos.getX() + ":" + pos.getY() + ":" + pos.getZ() + ":" + colour.ordinal() + ":false:0:Internal-" + dimensionNode + "-waypoints";
	}

	private static String getXaerosName(String name) {
		String shortenedName = name;
		if (name.length() > 32) {
			shortenedName = name.substring(0, 32);
		}

		return shortenedName.replace(":", "^col^");
	}

	private static String getXaerosInitial(String name) {
		return name.substring(0, 1).toUpperCase().replace(":", "^col^");
	}

	private static String getJourneyMapColour(ChatFormatting colour) {
		TextColor textColour = TextColor.fromLegacyFormat(colour);
		if (textColour == null) {
			return "FFFFFF";
		}

		return String.format("%06X", textColour.getValue() & 0xFFFFFF);
	}

	private static String getXaerosDimensionNode(ResourceKey<Level> dimension) {
		if (dimension.identifier().getNamespace().equals("minecraft")) {
			return dimension.identifier().getPath();
		}

		return "dim%" + dimension.identifier().getNamespace() + "$" + dimension.identifier().getPath();
	}

	private static String toXaerosFormat(String text) {
		return text.replace("-", "^min^").replace("_", "-").replace("*", "^ast^");
	}
}
