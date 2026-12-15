package com.natamus.collective.config.screen;

import com.mojang.blaze3d.platform.NativeImage;
import com.natamus.collective.services.Services;
import com.natamus.collective.util.CollectiveReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;

public class DuskConfigModIcons {
	private static final HashMap<String, DuskConfigModIcons> icons = new HashMap<>();

	public final ResourceLocation texture;
	public final int width;
	public final int height;

	private DuskConfigModIcons(ResourceLocation texture, int width, int height) {
		this.texture = texture;
		this.width = width;
		this.height = height;
	}

	public static DuskConfigModIcons getIcon(String modId) {
		if (icons.containsKey(modId)) {
			return icons.get(modId);
		}

		DuskConfigModIcons icon = loadIcon(modId);
		icons.put(modId, icon);
		return icon;
	}

	private static DuskConfigModIcons loadIcon(String modId) {
		byte[] iconBytes = Services.MODLOADER.getModIcon(modId);
		if (iconBytes == null) {
			return null;
		}

		NativeImage image;
		try {
			image = NativeImage.read(new ByteArrayInputStream(iconBytes));
		}
		catch (IOException ignored) {
			return null;
		}

		ResourceLocation texture = ResourceLocation.tryBuild(CollectiveReference.MOD_ID, "modicon/" + modId);
		if (texture == null) {
			image.close();
			return null;
		}

		DuskConfigModIcons icon = new DuskConfigModIcons(texture, image.getWidth(), image.getHeight());
		Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(image));
		return icon;
	}
}
