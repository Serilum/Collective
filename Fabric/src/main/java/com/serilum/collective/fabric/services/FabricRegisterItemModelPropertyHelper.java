package com.serilum.collective.fabric.services;

import com.mojang.serialization.MapCodec;
import com.serilum.collective.services.helpers.RegisterItemModelPropertyHelper;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

public class FabricRegisterItemModelPropertyHelper implements RegisterItemModelPropertyHelper {
	@Override
	public void registerConditionalItemModelProperty(Identifier identifier, MapCodec<? extends ConditionalItemModelProperty> mapCodec) {
		Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, identifier, mapCodec);
	}
}
