package com.serilum.collective.functions;

import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public class ExperienceFunctions {
	public static boolean canConsumeXp(final Player player, final int xp) {
		if (player.isCreative()) {
			return true;
		}

		return xp <= 0 || getPlayerXP(player) >= xp;
	}

	public static void consumeXp(final Player player, final int xp) {
		if (xp <= 0) {
			return;
		}

		final int playerXP = getPlayerXP(player);
		if (playerXP >= xp) {
			addPlayerXP(player, -xp);
		}

		if (player instanceof ServerPlayer) {
			((ServerPlayer) player).connection.send(new ClientboundEntityEventPacket(player, (byte) 9));
		}
	}

	public static int getPlayerXP(final Player player) {
		return (int) (getExperienceForLevel(player, player.experienceLevel) + player.experienceProgress * player.getXpNeededForNextLevel());
	}

	public static void addPlayerXP(final Player player, final int amount) {
		final int experience = getPlayerXP(player) + amount;
		player.totalExperience = experience;
		player.experienceLevel = getLevelForExperience(player, experience);
		final int expForLevel = getExperienceForLevel(player, player.experienceLevel);
		player.experienceProgress = (float) (experience - expForLevel) / (float) player.getXpNeededForNextLevel();
	}

	public static int getLevelForExperience(Player player, int targetXp) {
		int level = 0;
		while (true) {
			int xpToNextLevel = xpBarCap(player, level);
			if (xpToNextLevel <= 0 || targetXp < xpToNextLevel) {
				return level;
			}
			level++;
			targetXp -= xpToNextLevel;
		}
	}

	public static int getExperienceForLevel(Player player, int level) {
		int experience = 0;
		for (int i = 0; i < level; i++) {
			experience += xpBarCap(player, i);
		}
		return experience;
	}

	// Asks the player itself, so mods that change the level curve through getXpNeededForNextLevel are respected.
	public static int xpBarCap(Player player, int level) {
		int currentLevel = player.experienceLevel;
		player.experienceLevel = level;
		int xpNeeded = player.getXpNeededForNextLevel();
		player.experienceLevel = currentLevel;
		return xpNeeded;
	}

	private static int sum(final int n, final int a0, final int d) {
		return n * (2 * a0 + (n - 1) * d) / 2;
	}

	public static int getLevelForExperience(int targetXp) {
		int level = 0;
		while (true) {
			final int xpToNextLevel = xpBarCap(level);
			if (targetXp < xpToNextLevel) {
				return level;
			}
			level++;
			targetXp -= xpToNextLevel;
		}
	}

	public static int xpBarCap(final int level) {
		if (level >= 30) {
			return 112 + (level - 30) * 9;
		}

		if (level >= 15) {
			return 37 + (level - 15) * 5;
		}

		return 7 + level * 2;
	}

	public static int getExperienceForLevel(final int level) {
		if (level == 0) {
			return 0;
		}
		if (level <= 15) {
			return sum(level, 7, 2);
		}
		if (level <= 30) {
			return 315 + sum(level - 15, 37, 5);
		}
		return 1395 + sum(level - 30, 112, 9);
	}
}