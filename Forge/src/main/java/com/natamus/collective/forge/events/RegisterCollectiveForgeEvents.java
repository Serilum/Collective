package com.natamus.collective.forge.events;

import com.natamus.collective.cmds.CommandCollective;
import com.natamus.collective.config.DuskConfigSync;
import com.natamus.collective.config.GenerateJSONFiles;
import com.natamus.collective.data.BlockEntityData;
import com.natamus.collective.events.CollectiveEvents;
import com.natamus.collective.events.CollectiveSpawnCheckEvents;
import com.natamus.collective.functions.ConfigFunctions;
import com.natamus.collective.functions.SpawnEntityFunctions;
import com.natamus.collective.functions.WorldFunctions;
import com.natamus.collective.translations.ServerTranslationPack;
import com.natamus.collective.util.CollectiveReference;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;

import java.lang.invoke.MethodHandles;

public class RegisterCollectiveForgeEvents {
	public static void registerEventsInBus() {
		BusGroup.DEFAULT.register(MethodHandles.lookup(), RegisterCollectiveForgeEvents.class);
	}

	@SubscribeEvent
	public static void onServerStarted(ServerAboutToStartEvent e) {
		GenerateJSONFiles.initGeneration(e.getServer());
		ServerTranslationPack.onServerStarting(e.getServer());
		ConfigFunctions.saveWorldCreationValues(e.getServer());
		BlockEntityData.addModdedCampfiresToCache(e.getServer());
	}

	@SubscribeEvent
	public static void onWorldLoad(LevelEvent.Load e) {
		Level level = WorldFunctions.getWorldIfInstanceOfAndNotRemote(e.getLevel());
		if (level == null) {
			return;
		}

		CollectiveEvents.onWorldLoad(level);
	}

	@SubscribeEvent
	public static void onWorldUnload(LevelEvent.Unload e) {
		Level level = WorldFunctions.getWorldIfInstanceOfAndNotRemote(e.getLevel());
		if (level == null) {
			return;
		}

		CollectiveEvents.onWorldUnload(level);
	}

	@SubscribeEvent
	public static void onBlockBreak(BlockEvent.BreakEvent e) {
		Level level = WorldFunctions.getWorldIfInstanceOfAndNotRemote(e.getLevel());
		if (level == null) {
			return;
		}

		CollectiveEvents.onBlockBreak(level, e.getPos());
	}

	@SubscribeEvent
	public static void onWorldTick(TickEvent.LevelTickEvent.Pre e) {
		Level level = e.level();
		if (level.isClientSide()) {
			return;
		}

		CollectiveEvents.onWorldTick((ServerLevel)level);
	}

	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent.Post e) {
		CollectiveEvents.onServerTick(e.server());
	}

	@SubscribeEvent(priority = Priority.HIGHEST)
	public static void onMobSpawnerSpecialSpawn(MobSpawnEvent.FinalizeSpawn e) {
		Level Level = WorldFunctions.getWorldIfInstanceOfAndNotRemote(e.getLevel());
		if (Level == null) {
			return;
		}

		if (!e.isSpawnCancelled()) {
			if (e.getSpawner() != null) {
				e.getEntity().addTag(CollectiveReference.MOD_ID + ".fromspawner");
			}
		}
	}

	@SubscribeEvent
	public static void onMobPositionCheck(MobSpawnEvent.PositionCheck e) {
		Level level = WorldFunctions.getWorldIfInstanceOfAndNotRemote(e.getLevel());
		if (level == null) {
			return;
		}

		EntitySpawnReason spawnReason = e.getSpawnReason();
		boolean isSpawnerSpawn = spawnReason.equals(EntitySpawnReason.SPAWNER);
		if (!isSpawnerSpawn && !spawnReason.equals(EntitySpawnReason.NATURAL)) {
			return;
		}

		Mob mob = e.getEntity();
		if (isSpawnerSpawn) {
			mob.addTag(CollectiveReference.MOD_ID + ".fromspawner");
		}

		if (!CollectiveSpawnCheckEvents.onMobCheckSpawn(mob, (ServerLevel)level, null, spawnReason)) {
			e.setResult(Result.DENY);
		}
	}

	@SubscribeEvent
	public static void onSpawnerMobFinalizeSpawn(MobSpawnEvent.FinalizeSpawn e) {
		Level level = WorldFunctions.getWorldIfInstanceOfAndNotRemote(e.getLevel());
		if (level == null) {
			return;
		}

		BaseSpawner spawner = e.getSpawner();
		if (spawner == null) {
			return;
		}

		BlockPos spawnerPos;
		if (spawner.getSpawnerBlockEntity() != null) {
			spawnerPos = spawner.getSpawnerBlockEntity().getBlockPos();
		}
		else if (spawner.getSpawnerEntity() != null) {
			spawnerPos = spawner.getSpawnerEntity().blockPosition();
		}
		else {
			return;
		}

		if (SpawnEntityFunctions.isSpawnerAreaFullWithReplacements((ServerLevel)level, spawner, spawnerPos, e.getEntity())) {
			e.setSpawnCancelled(true);
		}
	}

	@SubscribeEvent
	public static boolean onEntityJoinLevel(EntityJoinLevelEvent e) {
		return !CollectiveEvents.onEntityJoinLevel(e.getLevel(), e.getEntity());
	}

	@SubscribeEvent
	public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent e) {
		if (e.getEntity() instanceof ServerPlayer player) {
			ServerTranslationPack.onPlayerJoin(player);
			DuskConfigSync.sendServerValues(player);
		}
	}

	@SubscribeEvent
	public static void registerCommands(RegisterCommandsEvent e) {
		CommandCollective.register(e.getDispatcher());
	}
}