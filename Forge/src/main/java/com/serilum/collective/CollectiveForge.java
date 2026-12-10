package com.serilum.collective;

import com.serilum.collective.check.RegisterMod;
import com.serilum.collective.forge.config.ForgeCollectiveConfigScreen;
import com.serilum.collective.forge.events.RegisterCollectiveForgeClientEvents;
import com.serilum.collective.forge.events.RegisterCollectiveForgeEvents;
import com.serilum.collective.forge.networking.ForgeNetworkHandler;
import com.serilum.collective.forge.services.ForgeRegisterItemHelper;
import com.serilum.collective.forge.services.ForgeRegisterItemModelPropertyHelper;
import com.serilum.collective.forge.services.ForgeRegisterKeyMappingHelper;
import com.serilum.collective.forge.translations.ForgePackFinders;
import com.serilum.collective.implementations.networking.NetworkSetup;
import com.serilum.collective.implementations.networking.data.Side;
import com.serilum.collective.util.CollectiveReference;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.registries.RegisterEvent;

@Mod(CollectiveReference.MOD_ID)
public class CollectiveForge {
	public static CollectiveForge instance;
	
	public CollectiveForge(FMLJavaModLoadingContext modLoadingContext) {
		instance = this;

		setGlobalConstants();
		CollectiveCommon.init();
		ForgeCollectiveConfigScreen.registerScreen(modLoadingContext);

		BusGroup busGroup = modLoadingContext.getModBusGroup();

		FMLCommonSetupEvent.getBus(busGroup).addListener(this::commonSetupEvent);
		FMLLoadCompleteEvent.getBus(busGroup).addListener(this::loadComplete);
		BuildCreativeModeTabContentsEvent.BUS.addListener(ForgeRegisterItemHelper::addItemsToCreativeInventory);
		RegisterKeyMappingsEvent.BUS.addListener(ForgeRegisterKeyMappingHelper::registerKeyMappings);
		AddPackFindersEvent.BUS.addListener(ForgePackFinders::registerTranslationPack);

		if (FMLEnvironment.dist.equals(Dist.CLIENT)) {
			RegisterEvent.getBus(busGroup).addListener(ForgeRegisterItemModelPropertyHelper::registerConditionalItemModelProperties);
		}

		RegisterMod.register(CollectiveReference.NAME, CollectiveReference.MOD_ID, CollectiveReference.VERSION, CollectiveReference.ACCEPTED_VERSIONS);
	}

	private void commonSetupEvent(FMLCommonSetupEvent event) {
		new NetworkSetup(new ForgeNetworkHandler(FMLLoader.getDist().isClient() ? Side.CLIENT : Side.SERVER));
	}
	
	private void loadComplete(final FMLLoadCompleteEvent event) {
		RegisterCollectiveForgeEvents.registerEventsInBus();

		if (FMLEnvironment.dist.equals(Dist.CLIENT)) {
			RegisterCollectiveForgeClientEvents.registerEventsInBus();
		}
	}

	private static void setGlobalConstants() {

	}
}