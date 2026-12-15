package com.serilum.collective.functions;

import com.serilum.collective.translations.ServerTranslationPack;
import com.serilum.collective.translations.TranslationResolver;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.net.URI;
import java.net.URISyntaxException;

public class MessageFunctions {
	public static void sendMessage(CommandSourceStack source, MutableComponent message) {
		sendMessage(source, message, false);
	}
	public static void sendMessage(Player player, MutableComponent message) {
		sendMessage(player, message, false);
	}

	public static void sendMessage(CommandSourceStack source, String message, ChatFormatting colour) {
		sendMessage(source, message, colour, false);
	}
	public static void sendMessage(Player player, String message, ChatFormatting colour) {
		sendMessage(player, message, colour, false);
	}

	public static void sendMessage(CommandSourceStack source, String message, ChatFormatting colour, boolean emptyLine) {
		sendMessage(source, message, colour, emptyLine, "");
	}
	public static void sendMessage(Player player, String message, ChatFormatting colour, boolean emptyLine) {
		sendMessage(player, message, colour, emptyLine, "");
	}

	public static void sendMessage(CommandSourceStack source, String message, ChatFormatting colour, String url) {
		sendMessage(source, message, colour, false, url);
	}
	public static void sendMessage(Player player, String message, ChatFormatting colour, String url) {
		sendMessage(player, message, colour, false, url);
	}

	public static void sendMessage(CommandSourceStack source, String message, ChatFormatting colour, boolean emptyLine, String url) {
		if (message.isEmpty()) {
			return;
		}

		sendMessage(source, buildMessage(message, colour, url), emptyLine);
	}
	public static void sendMessage(CommandSourceStack source, MutableComponent message, boolean emptyLine) {
		if (emptyLine) {
			source.sendSuccess(() -> Component.literal(""), false);
		}

		source.sendSuccess(() -> message, false);
	}

	public static void sendMessage(Player player, String message, ChatFormatting colour, boolean emptyLine, String url) {
		if (message.isEmpty()) {
			return;
		}

		sendMessage(player, buildMessage(message, colour, url), emptyLine);
	}
	public static void sendMessage(Player player, MutableComponent message, boolean emptyLine) {
		if (player.level().isClientSide()) {
			return;
		}

		ServerPlayer serverPlayer = (ServerPlayer)player;
		if (emptyLine) {
			serverPlayer.sendSystemMessage(Component.literal(""));
		}

		serverPlayer.sendSystemMessage(message);
	}

	public static void sendClientMessage(Player player, MutableComponent message) {
		player.sendSystemMessage(message);
	}

	public static void sendClientTranslatableMessage(Player player, String key, ChatFormatting colour, Object... args) {
		sendClientMessage(player, withColour(translatableComponent(player, key, args), colour));
	}

	public static void sendClientTranslatableMessage(Player player, String indent, String key, ChatFormatting colour, Object... args) {
		sendClientMessage(player, withColour(Component.literal(indent).append(translatableComponent(player, key, args)), colour));
	}

	public static void sendTranslatableMessage(CommandSourceStack source, String key, ChatFormatting colour, Object... args) {
		sendMessage(source, withColour(translatableComponent(source, key, args), colour));
	}
	public static void sendTranslatableMessage(Player player, String key, ChatFormatting colour, Object... args) {
		sendMessage(player, withColour(translatableComponent(player, key, args), colour));
	}

	public static void sendTranslatableMessage(CommandSourceStack source, String key, boolean emptyLine, ChatFormatting colour, Object... args) {
		sendMessage(source, withColour(translatableComponent(source, key, args), colour), emptyLine);
	}
	public static void sendTranslatableMessage(Player player, String key, boolean emptyLine, ChatFormatting colour, Object... args) {
		sendMessage(player, withColour(translatableComponent(player, key, args), colour), emptyLine);
	}

	public static void sendTranslatableMessage(CommandSourceStack source, String indent, String key, ChatFormatting colour, Object... args) {
		sendMessage(source, withColour(Component.literal(indent).append(translatableComponent(source, key, args)), colour));
	}
	public static void sendTranslatableMessage(Player player, String indent, String key, ChatFormatting colour, Object... args) {
		sendMessage(player, withColour(Component.literal(indent).append(translatableComponent(player, key, args)), colour));
	}

	public static void sendTranslatableMessage(CommandSourceStack source, String indent, String key, boolean emptyLine, ChatFormatting colour, Object... args) {
		sendMessage(source, withColour(Component.literal(indent).append(translatableComponent(source, key, args)), colour), emptyLine);
	}
	public static void sendTranslatableMessage(Player player, String indent, String key, boolean emptyLine, ChatFormatting colour, Object... args) {
		sendMessage(player, withColour(Component.literal(indent).append(translatableComponent(player, key, args)), colour), emptyLine);
	}

	public static void sendCommandUsageHeader(CommandSourceStack source, String modName) {
		sendTranslatableMessage(source, "collective.shared.message.usage", true, ChatFormatting.DARK_GREEN, modName);
	}
	public static void sendCommandUsageLine(CommandSourceStack source, String command, String descriptionKey, Object... args) {
		sendMessage(source, " /" + command, ChatFormatting.DARK_GREEN);
		sendTranslatableMessage(source, "  ", descriptionKey, ChatFormatting.GRAY, args);
	}

	public static MutableComponent getTranslatableComponent(String key, Object... args) {
		if (ServerTranslationPack.useTranslatableForNames()) {
			return Component.translatable(key, args);
		}
		return Component.literal(TranslationResolver.resolve(key, args));
	}

	public static MutableComponent getTranslatableMessageComponent(Player player, String key, Object... args) {
		return translatableComponent(player, key, args);
	}
	public static MutableComponent getTranslatableMessageComponent(CommandSourceStack source, String key, Object... args) {
		return translatableComponent(source, key, args);
	}

	private static MutableComponent translatableComponent(Player player, String key, Object... args) {
		if (player.level().isClientSide()) {
			return Component.translatable(key, args);
		}
		if (player instanceof ServerPlayer serverPlayer && ServerTranslationPack.useTranslatableForMessage(serverPlayer)) {
			return Component.translatable(key, args);
		}
		return Component.literal(TranslationResolver.resolve(key, args));
	}
	private static MutableComponent translatableComponent(CommandSourceStack source, String key, Object... args) {
		Entity sourceEntity = source.getEntity();
		if (sourceEntity != null && sourceEntity.level().isClientSide()) {
			return Component.translatable(key, args);
		}
		ServerPlayer player = source.getPlayer();
		if (player != null && ServerTranslationPack.useTranslatableForMessage(player)) {
			return Component.translatable(key, args);
		}
		return Component.literal(TranslationResolver.resolve(key, args));
	}

	private static MutableComponent withColour(MutableComponent message, ChatFormatting colour) {
		if (colour != null) {
			message.withStyle(colour);
		}
		return message;
	}

	private static MutableComponent buildMessage(String message, ChatFormatting colour, String url) {
		if (!url.isEmpty()) {
			return withColour(withLink(Component.literal(message), url), colour);
		}
		if (!message.contains("http") && !message.contains("www.")) {
			return withColour(Component.literal(message), colour);
		}

		return withColour(withClickableLinks(message), colour);
	}

	private static MutableComponent withClickableLinks(String text) {
		MutableComponent message = Component.literal("");
		StringBuilder plainText = new StringBuilder();
		String wordSeparator = "";

		for (String word : text.split(" ", -1)) {
			plainText.append(wordSeparator);
			wordSeparator = " ";

			String link = getLinkInWord(word);
			if (link.isEmpty()) {
				plainText.append(word);
				continue;
			}

			plainText.append(StringFunctions.getTextBefore(word, link));
			message.append(plainText.toString());
			message.append(withLink(Component.literal(link), link));
			plainText = new StringBuilder(StringFunctions.getTextAfter(word, link));
		}

		message.append(plainText.toString());
		return message;
	}

	private static String getLinkInWord(String word) {
		String link = word;
		while (!link.isEmpty() && !link.startsWith("http") && !link.startsWith("www.")) {
			link = link.substring(1);
		}
		while (!link.isEmpty() && ".,;:!?)]}>'\"".indexOf(link.charAt(link.length() - 1)) >= 0) {
			link = link.substring(0, link.length() - 1);
		}
		return link;
	}

	private static MutableComponent withLink(MutableComponent component, String link) {
		String fullLink = link;
		if (link.startsWith("www.")) {
			fullLink = "https://" + link;
		}

		try {
			URI uri = Util.parseAndValidateUntrustedUri(fullLink);
			component.withStyle(component.getStyle().withClickEvent(new ClickEvent.OpenUrl(uri)));
		}
		catch (URISyntaxException ignored) { }
		return component;
	}

	public static void broadcastMessage(Level level, String message, ChatFormatting colour) {
		if (message.isEmpty()) {
			return;
		}

		broadcastMessage(level, withColour(Component.literal(message), colour));
	}
	public static void broadcastMessage(Level level, MutableComponent message) {
		MinecraftServer server = level.getServer();
		if (server == null) {
			return;
		}

		for (Player player : server.getPlayerList().getPlayers()) {
			sendMessage(player, message);
		}
	}

	public static void broadcastTranslatableMessage(Level level, String key, ChatFormatting colour, Object... args) {
		MinecraftServer server = level.getServer();
		if (server == null) {
			return;
		}

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			sendMessage(player, withColour(translatableComponent(player, key, args), colour));
		}
	}

	public static void sendMessageToPlayersAround(Level level, BlockPos pos, int radius, String message, ChatFormatting colour) {
		if (message.isEmpty()) {
			return;
		}

		for (Entity around : level.getEntities(null, new AABB(pos.getX() - radius, pos.getY() - radius, pos.getZ() - radius, pos.getX() + radius, pos.getY() + radius, pos.getZ() + radius))) {
			if (around instanceof Player) {
				sendMessage((Player) around, message, colour);
			}
		}
	}
	public static void sendMessageToPlayersAround(Level level, BlockPos pos, int radius, MutableComponent message) {
		for (Entity around : level.getEntities(null, new AABB(pos.getX() - radius, pos.getY() - radius, pos.getZ() - radius, pos.getX() + radius, pos.getY() + radius, pos.getZ() + radius))) {
			if (around instanceof Player) {
				sendMessage((Player) around, message);
			}
		}
	}
}