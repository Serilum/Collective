package com.serilum.collective.neoforge.services;

import com.mojang.serialization.MapCodec;
import com.serilum.collective.services.helpers.RegisterItemModelPropertyHelper;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class NeoForgeRegisterItemModelPropertyHelper implements RegisterItemModelPropertyHelper {
	private static final Map<Identifier, MapCodec<? extends ConditionalItemModelProperty>> conditionalItemModelPropertiesToRegister = new ConcurrentHashMap<>();

	@Override
	public void registerConditionalItemModelProperty(Identifier identifier, MapCodec<? extends ConditionalItemModelProperty> mapCodec) {
		conditionalItemModelPropertiesToRegister.put(identifier, mapCodec);
	}

	public static void registerConditionalItemModelProperties(final RegisterEvent e) {
		e.register(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, registerHelper -> {
			for (Identifier identifier : conditionalItemModelPropertiesToRegister.keySet()) {
				registerHelper.register(identifier, conditionalItemModelPropertiesToRegister.get(identifier));
			}
		});
	}
}
