package com.serilum.collective.forge.services;

import com.mojang.serialization.MapCodec;
import com.serilum.collective.forge.mixin.MappedRegistryAccessor;
import com.serilum.collective.services.helpers.RegisterItemModelPropertyHelper;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraftforge.registries.RegisterEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ForgeRegisterItemModelPropertyHelper implements RegisterItemModelPropertyHelper {
	private static final Map<Identifier, MapCodec<? extends ConditionalItemModelProperty>> conditionalItemModelPropertiesToRegister = new ConcurrentHashMap<>();

	@Override
	public void registerConditionalItemModelProperty(Identifier identifier, MapCodec<? extends ConditionalItemModelProperty> mapCodec) {
		conditionalItemModelPropertiesToRegister.put(identifier, mapCodec);
	}

	@SuppressWarnings("deprecation")
	public static void registerConditionalItemModelProperties(final RegisterEvent e) {
		if (!e.getRegistryKey().equals(Registries.ITEM) || conditionalItemModelPropertiesToRegister.isEmpty()) {
			return;
		}

		MappedRegistry<MapCodec<? extends ConditionalItemModelProperty>> registry = (MappedRegistry<MapCodec<? extends ConditionalItemModelProperty>>)BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE;
		boolean wasFrozen = ((MappedRegistryAccessor)registry).collective$isFrozen();

		if (wasFrozen) {
			registry.unfreeze(); // Forge 26.4 fires no register event for client registries, frozen before mods load.
		}

		for (Identifier identifier : conditionalItemModelPropertiesToRegister.keySet()) {
			if (!registry.containsKey(identifier)) {
				Registry.register(registry, identifier, conditionalItemModelPropertiesToRegister.get(identifier));
			}
		}

		if (wasFrozen) {
			registry.freeze();
		}
	}
}
