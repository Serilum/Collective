package com.natamus.collective.functions;

import com.natamus.collective.data.GlobalVariables;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class StringFunctions {
	// START: DO functions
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
		MessageFunctions.sendMessage(source, message, colour, emptyLine, url);
	}

	public static void sendMessage(Player player, String message, ChatFormatting colour, boolean emptyLine, String url) {
		if (message.isEmpty()) {
			return;
		}

		if (emptyLine) {
			player.sendSystemMessage(Component.literal(""));
		}

		player.sendSystemMessage(MessageFunctions.buildMessage(message, colour, url));
	}

	public static void broadcastMessage(Level level, String message, ChatFormatting colour) {
		if (message.isEmpty()) {
			return;
		}

		MutableComponent component = Component.literal(message);
		component.withStyle(colour);
		MinecraftServer server = level.getServer();
		if (server == null) {
			return;
		}

		for (Player player : server.getPlayerList().getPlayers()) {
			sendMessage(player, message, colour);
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

	public static String capitalizeFirst(String string) {
		StringBuilder sb = new StringBuilder(string);
		for(int i=0; i < sb.length(); i++) {
			if(i == 0 || sb.charAt(i-1) == ' ') {
				sb.setCharAt(i, Character.toUpperCase(sb.charAt(i)));
			}
		}
		return sb.toString();
	}

	public static String splitCamelCase(String text) {
		return text.replaceAll("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])", " ");
	}

	public static String capitalizeEveryWord(String text) {
		if (text.length() == 0) {
			return text;
		}

		char[] chars = text.toLowerCase().toCharArray();
		boolean found = false;
		for (int i = 0; i < chars.length; i++) {
			if (!found && Character.isLetter(chars[i])) {
				chars[i] = Character.toUpperCase(chars[i]);
				found = true;
			}
			else if (!(Character.isDigit(chars[i]) || Character.isLetter(chars[i]))) {
				found = false;
			}
		}
		return String.valueOf(chars);
	}

	public static String escapeSpecialRegexChars(String str) {
		return Pattern.compile("[{}()\\[\\].+*?^$\\\\|]").matcher(str).replaceAll("\\\\$0");
	}
	// END: DO functions


	// START: GET functions
	public static String getRandomName(boolean useFemaleNames, boolean useMaleNames) {
		List<String> allNames;
		if (useFemaleNames && useMaleNames) {
			allNames = Stream.concat(GlobalVariables.femaleNames.stream(), GlobalVariables.maleNames.stream()).collect(Collectors.toList());
		}
		else if (useFemaleNames) {
			allNames = GlobalVariables.femaleNames;
		}
		else if (useMaleNames) {
			allNames = GlobalVariables.maleNames;
		}
		else {
			return "";
		}

		String name = allNames.get(GlobalVariables.random.nextInt(allNames.size())).toLowerCase();
		return capitalizeEveryWord(name);
	}

	public static String getPCLocalTime(boolean twentyFour, boolean showSeconds) {
		String time;
		LocalDateTime now = LocalDateTime.now();
		if (showSeconds) {
			if (twentyFour) {
				time = now.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
			}
			else {
				time = now.format(DateTimeFormatter.ofPattern("hh:mm:ss a")).replace("&nbsp;","");
			}
		}
		else {
			if (twentyFour) {
				time = now.format(DateTimeFormatter.ofPattern("HH:mm"));
			}
			else {
				time = now.format(DateTimeFormatter.ofPattern("hh:mm a")).replace("&nbsp;","");
			}
		}
		return time;
	}
	// END: GET functions
	
	// Util
	public static int sequenceCount(String text, String sequence) {
		Pattern pattern = Pattern.compile(sequence);
		Matcher matcher = pattern.matcher(text);

		int count = 0;
		while (matcher.find()) {
			count++;
		}
		return count;
	}

	public static String getTextBefore(String text, String part) {
		int partStart = text.indexOf(part);
		if (partStart < 0) {
			return text;
		}
		return text.substring(0, partStart);
	}

	public static String getTextAfter(String text, String part) {
		int partStart = text.indexOf(part);
		if (partStart < 0) {
			return "";
		}
		return text.substring(partStart + part.length());
	}

	public static String getTextBeforeLast(String text, String part) {
		int partStart = text.lastIndexOf(part);
		if (partStart < 0) {
			return text;
		}
		return text.substring(0, partStart);
	}

	public static String getTextAfterLast(String text, String part) {
		int partStart = text.lastIndexOf(part);
		if (partStart < 0) {
			return "";
		}
		return text.substring(partStart + part.length());
	}
	
	public static String joinListWithCommaAnd(List<String> inputList) {
		if (inputList.size() == 0) {
			return "";
		}
		if (inputList.size() == 1) {
			return inputList.get(0);
		}
		
		List<String> list = new ArrayList<String>(inputList);
		String lastElement = list.get(list.size()-1);
		list.remove(list.size()-1);
		
		String initial = String.join(", ", list);
		return initial + " and " + lastElement;
	}
}