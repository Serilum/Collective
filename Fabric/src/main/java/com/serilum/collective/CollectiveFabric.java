package com.serilum.collective;

import com.serilum.collective.check.RegisterMod;
import com.serilum.collective.cmds.CommandCollective;
import com.serilum.collective.config.DuskConfigSync;
import com.serilum.collective.config.GenerateJSONFiles;
import com.serilum.collective.data.BlockEntityData;
import com.serilum.collective.events.CollectiveEvents;
import com.serilum.collective.fabric.callbacks.CollectiveEntityEvents;
import com.serilum.collective.fabric.callbacks.CollectivePlayerEvents;
import com.serilum.collective.fabric.data.GlobalFabricObjects;
import com.serilum.collective.fabric.networking.FabricNetworkHandler;
import com.serilum.collective.functions.ConfigFunctions;
import com.serilum.collective.implementations.networking.NetworkSetup;
import com.serilum.collective.implementations.networking.data.Side;
import com.serilum.collective.translations.ServerTranslationPack;
import com.serilum.collective.util.CollectiveReference;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class CollectiveFabric implements ModInitializer { 
	@Override
	public void onInitialize() {
		new NetworkSetup(new FabricNetworkHandler(Side.SERVER));

		setGlobalConstants();
		CollectiveCommon.init();

		ServerLifecycleEvents.SERVER_STARTING.register((minecraftServer) -> {
			GenerateJSONFiles.initGeneration(minecraftServer);
			ServerTranslationPack.onServerStarting(minecraftServer);
			ConfigFunctions.saveWorldCreationValues(minecraftServer);
			BlockEntityData.addModdedCampfiresToCache(minecraftServer);
		});

		ServerLevelEvents.LOAD.register((MinecraftServer server, ServerLevel level) -> {
			CollectiveEvents.onWorldLoad(level);
		});

		ServerLevelEvents.UNLOAD.register((MinecraftServer server, ServerLevel level) -> {
			CollectiveEvents.onWorldUnload(level);
		});

		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			CollectiveEvents.onBlockBreak(level, pos);
		});

		ServerTickEvents.START_LEVEL_TICK.register((serverLevel) -> {
			CollectiveEvents.onWorldTick(serverLevel);
		});

		ServerTickEvents.START_SERVER_TICK.register((minecraftServer) -> {
			CollectiveEvents.onServerTick(minecraftServer);
		});
		
		CollectiveEntityEvents.PRE_ENTITY_JOIN_WORLD.register((level, entity) -> {
			return CollectiveEvents.onEntityJoinLevel(level, entity);
		});

		ServerEntityEvents.ENTITY_LOAD.register((entity, serverLevel) -> {
			CollectiveEvents.onEntityJoinLevel(serverLevel, entity);
		});

		CollectivePlayerEvents.PLAYER_LOGGED_IN.register((world, player) -> {
			if (player instanceof ServerPlayer serverPlayer) {
				ServerTranslationPack.onPlayerJoin(serverPlayer);
				DuskConfigSync.sendServerValues(serverPlayer);
			}
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			CommandCollective.register(dispatcher);
		});

		RegisterMod.register(CollectiveReference.NAME, CollectiveReference.MOD_ID, CollectiveReference.VERSION, CollectiveReference.ACCEPTED_VERSIONS);
	}

	private static void setGlobalConstants() {
		GlobalFabricObjects.collectiveInitialized = true;
	}
}
