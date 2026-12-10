package com.serilum.collective.fabric.services;

import com.serilum.collective.data.ClientConstants;
import com.serilum.collective.services.helpers.RegisterKeyMappingHelper;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.jetbrains.annotations.Nullable;

public class FabricRegisterKeyMappingHelper implements RegisterKeyMappingHelper {
	public @Nullable KeyMapping registerKeyMapping(String description, int key, String category) {
		if (!ClientConstants.keyMappingCategories.containsKey(category)) {
			return null;
		}

		return registerKeyMapping(description, key, ClientConstants.keyMappingCategories.get(category));
	}
	public KeyMapping registerKeyMapping(String description, int key, KeyMapping.Category keyMappingCategory) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(description, key, keyMappingCategory));
	}
}