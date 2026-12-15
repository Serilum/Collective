package com.serilum.collective.config.screen;

import com.mojang.blaze3d.platform.NativeImage;
import com.serilum.collective.services.Services;
import com.serilum.collective.util.CollectiveReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;

public class DuskConfigModIcons {
	private static final HashMap<String, DuskConfigModIcons> icons = new HashMap<>();

	public final Identifier texture;
	public final int width;
	public final int height;

	private DuskConfigModIcons(Identifier texture, int width, int height) {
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

		Identifier texture = Identifier.fromNamespaceAndPath(CollectiveReference.MOD_ID, "modicon/" + modId);
		DuskConfigModIcons icon = new DuskConfigModIcons(texture, image.getWidth(), image.getHeight());
		TextureResources textureResources = TextureResources.from2dImage(() -> "Collective mod icon " + modId, image);
		image.close();

		Minecraft.getInstance().getTextureManager().registerProvider(texture, new ExternalTextureProvider(textureResources));
		return icon;
	}
}
