package com.serilum.collective;

import com.serilum.collective.check.RegisterMod;
import com.serilum.collective.implementations.networking.NetworkSetup;
import com.serilum.collective.implementations.networking.PacketRegistrationHandler;
import com.serilum.collective.implementations.networking.data.Side;
import com.serilum.collective.neoforge.config.NeoForgeCollectiveConfigScreen;
import com.serilum.collective.neoforge.events.RegisterCollectiveNeoForgeClientEvents;
import com.serilum.collective.neoforge.events.RegisterCollectiveNeoForgeEvents;
import com.serilum.collective.neoforge.networking.NeoForgeNetworkHandler;
import com.serilum.collective.neoforge.services.NeoForgeRegisterItemHelper;
import com.serilum.collective.neoforge.services.NeoForgeRegisterItemModelPropertyHelper;
import com.serilum.collective.neoforge.services.NeoForgeRegisterKeyMappingHelper;
import com.serilum.collective.neoforge.translations.NeoForgePackFinders;
import com.serilum.collective.util.CollectiveReference;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

@Mod(CollectiveReference.MOD_ID)
public class CollectiveNeoForge {
	public static CollectiveNeoForge instance;

	private final PacketRegistrationHandler handler;

	public CollectiveNeoForge(IEventBus modEventBus) {
		instance = this;

		setGlobalConstants();
		CollectiveCommon.init();
		NeoForgeCollectiveConfigScreen.registerScreen(ModLoadingContext.get());

		modEventBus.addListener(this::commonSetupEvent);
		modEventBus.addListener(this::loadComplete);
		modEventBus.addListener(NeoForgeRegisterItemHelper::addItemsToCreativeInventory);
		modEventBus.addListener(NeoForgeRegisterKeyMappingHelper::registerKeyMappings);
		modEventBus.addListener(NeoForgePackFinders::registerTranslationPack);

		if (FMLEnvironment.getDist().isClient()) {
			modEventBus.addListener(NeoForgeRegisterItemModelPropertyHelper::registerConditionalItemModelProperties);
		}

		handler = new NeoForgeNetworkHandler(FMLEnvironment.getDist().isClient() ? Side.CLIENT : Side.SERVER);
		modEventBus.register(handler);

		RegisterMod.register(CollectiveReference.NAME, CollectiveReference.MOD_ID, CollectiveReference.VERSION, CollectiveReference.ACCEPTED_VERSIONS);
	}

	public void commonSetupEvent(FMLCommonSetupEvent event) {
		new NetworkSetup(handler);
	}

	private void loadComplete(final FMLLoadCompleteEvent event) {
		NeoForge.EVENT_BUS.register(RegisterCollectiveNeoForgeEvents.class);

		if (FMLEnvironment.getDist().equals(Dist.CLIENT)) {
			NeoForge.EVENT_BUS.register(RegisterCollectiveNeoForgeClientEvents.class);
		}
	}

	private static void setGlobalConstants() {

	}
}