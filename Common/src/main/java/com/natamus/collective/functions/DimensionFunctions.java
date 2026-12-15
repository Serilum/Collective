package com.natamus.collective.functions;

import net.minecraft.world.level.Level;

public class DimensionFunctions {
	public static String getSimpleDimensionString(Level level) {
		String dimensionFolder = WorldFunctions.getWorldDimensionName(level).toLowerCase();
		if (dimensionFolder.contains(":")) {
			dimensionFolder = dimensionFolder.split(":")[1];
		}

		return dimensionFolder;
	}
}
