package com.natamus.collective.functions;

import com.mojang.datafixers.util.Pair;
import com.natamus.collective.events.CollectiveClientEvents;
import com.natamus.collective.events.CollectiveEvents;
import com.natamus.collective.services.Services;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public class TaskFunctions {
	@Deprecated
	public static void enqueueCollectiveTask(MinecraftServer minecraftServer, Runnable runnable, int delay) {
		enqueueCollectiveServerTask(minecraftServer, runnable, delay);
	}
	public static void enqueueCollectiveServerTask(MinecraftServer minecraftServer, Runnable runnable, int delay) {
		CollectiveEvents.scheduledServerRunnables.add(new Pair<>(minecraftServer.getTickCount() + delay, runnable));
	}

	public static void enqueueCollectiveClientTask(Runnable runnable, int delay) {
		if (Services.MODLOADER.isClientSide()) {
			CollectiveClientEvents.scheduledClientRunnables.add(new Pair<>(CollectiveClientEvents.clientTickCount + delay, runnable));
		}
	}

	public static void enqueueImmediateTask(Level level, Runnable task, boolean allowClient) {
		if (level.isClientSide() && allowClient) {
			task.run();
		}
		else {
			enqueueTask(level, task, 0);
		}
	}

	public static void enqueueTask(Level level, Runnable task, int delay) {
		if (!(level instanceof ServerLevel)) {
			return;
		}

		MinecraftServer server = ((ServerLevel)level).getServer();
		server.submit(new TickTask(server.getTickCount() + delay, task));
	}
}
