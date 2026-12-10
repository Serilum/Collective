package com.serilum.collective.fabric.data;

import net.fabricmc.loader.api.FabricLoader;

public class GlobalFabricObjects {
	public static final FabricLoader fabricLoader = FabricLoader.getInstance();
	public static boolean collectiveInitialized = false;
}
