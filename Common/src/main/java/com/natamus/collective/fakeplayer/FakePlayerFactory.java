package com.natamus.collective.fakeplayer;

import com.google.common.collect.Maps;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.UUID;

public class FakePlayerFactory {
	private static final GameProfile MINECRAFT = new GameProfile(UUID.fromString("41C82C87-7AfB-4024-BA57-13D2C99CAE77"), "[Minecraft]");
	private static final Map<GameProfile, FakePlayer> fakePlayers = Maps.newHashMap();
	private static WeakReference<FakePlayer> MINECRAFT_PLAYER = null;

	public static FakePlayer getMinecraft(ServerLevel serverLevel) {
		FakePlayer minecraftPlayer = null;
		if (MINECRAFT_PLAYER != null) {
			minecraftPlayer = MINECRAFT_PLAYER.get();
		}

		if (minecraftPlayer == null) {
			minecraftPlayer = FakePlayerFactory.get(serverLevel,  MINECRAFT);
			MINECRAFT_PLAYER = new WeakReference<>(minecraftPlayer);
		}

		return minecraftPlayer;
	}

	public static FakePlayer get(ServerLevel serverLevel, GameProfile gameProfile) {
		if (!fakePlayers.containsKey(gameProfile)) {
			FakePlayer fakePlayer = new FakePlayer(serverLevel.getServer(), serverLevel, gameProfile, null);
			fakePlayers.put(gameProfile, fakePlayer);
		}

		return fakePlayers.get(gameProfile);
	}

	public static void unloadWorld(ServerLevel serverLevel) {
		fakePlayers.entrySet().removeIf(entry -> entry.getValue().level() == serverLevel);
		if (MINECRAFT_PLAYER != null && MINECRAFT_PLAYER.get() != null && MINECRAFT_PLAYER.get().level() == serverLevel) {
			FakePlayer minecraftPlayer = MINECRAFT_PLAYER.get();
			if (minecraftPlayer != null && minecraftPlayer.level() == serverLevel) {
				MINECRAFT_PLAYER = null;
			}
		}
	}
}