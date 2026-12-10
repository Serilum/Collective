package com.serilum.collective.objects;

import net.minecraft.core.BlockPos;

import java.util.List;

public class IdCoordinates {
	public final String id;
	public final BlockPos pos;

	public IdCoordinates(String entry) {
		String strippedEntry = entry.strip();
		String coordinatesText = strippedEntry;

		int separatorIndex = strippedEntry.lastIndexOf('=');
		if (separatorIndex == -1) {
			this.id = "";
		}
		else {
			this.id = strippedEntry.substring(0, separatorIndex).strip();
			coordinatesText = strippedEntry.substring(separatorIndex + 1).strip();
		}

		this.pos = parsePos(coordinatesText);
	}

	public static String getId(String entry) {
		return new IdCoordinates(entry).id;
	}

	public static boolean isValidCoordinatesText(String coordinatesText) {
		return coordinatesText.strip().matches("-?\\d{1,9}\\s*\\|\\s*-?\\d{1,9}\\s*\\|\\s*-?\\d{1,9}");
	}

	public static String getCoordinatesText(BlockPos pos) {
		return IdBounds.joinParts(List.of(String.valueOf(pos.getX()), String.valueOf(pos.getY()), String.valueOf(pos.getZ())));
	}

	public String toEntry() {
		if (id.isEmpty()) {
			return getCoordinatesText(pos);
		}

		return id + "=" + getCoordinatesText(pos);
	}

	private static BlockPos parsePos(String coordinatesText) {
		if (!isValidCoordinatesText(coordinatesText)) {
			return BlockPos.ZERO;
		}

		String[] parts = IdBounds.splitParts(coordinatesText);
		return new BlockPos(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
	}
}
