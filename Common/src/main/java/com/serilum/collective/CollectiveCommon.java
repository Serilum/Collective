package com.serilum.collective;

import com.serilum.collective.check.RegisterMod;
import com.serilum.collective.config.DuskConfigModToggles;
import com.serilum.collective.config.LoadJSONFiles;
import com.serilum.collective.globalcallbacks.ConfigCallback;
import com.serilum.collective.data.Constants;
import com.serilum.collective.data.GlobalVariables;
import com.serilum.collective.networking.PacketRegistration;
import com.serilum.collective.services.Services;
import com.serilum.collective.util.CollectiveReference;

public class CollectiveCommon {
	public static void init() {
		Constants.LOG.info("Loading Collective version " + CollectiveReference.VERSION + ".");

		DuskConfigModToggles.initCollectiveConfig();
		ConfigCallback.CONFIG_CHANGED.register(DuskConfigModToggles::onConfigChanged);

		RegisterMod.onCollectiveConfigLoaded();
		GlobalVariables.generateHashMaps();
		LoadJSONFiles.startListening();
		LoadJSONFiles.addCustomFiles();

		registerPackets();
		loadEvents();
	}

	public static void registerPackets() {
		new PacketRegistration().init();
	}

	public static void loadEvents() {
		Services.ENTITYDATA.init();
	}
}
