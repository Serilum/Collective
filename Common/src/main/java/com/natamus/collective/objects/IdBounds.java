package com.natamus.collective.objects;

import java.util.ArrayList;
import java.util.List;

public class IdBounds {
	public static final String noLimit = "*";
	public static final String separator = "|";

	public final String id;
	public final Integer minX;
	public final Integer minZ;
	public final Integer maxX;
	public final Integer maxZ;

	public IdBounds(String entry) {
		String strippedEntry = entry.strip();
		String boundsText = strippedEntry;

		int separatorIndex = strippedEntry.lastIndexOf('=');
		if (separatorIndex == -1) {
			this.id = "";
		}
		else {
			this.id = strippedEntry.substring(0, separatorIndex).strip();
			boundsText = strippedEntry.substring(separatorIndex + 1).strip();
		}

		List<Integer> edges = parseEdges(boundsText);
		this.minX = getLowest(edges.get(0), edges.get(2));
		this.minZ = getLowest(edges.get(1), edges.get(3));
		this.maxX = getHighest(edges.get(0), edges.get(2));
		this.maxZ = getHighest(edges.get(1), edges.get(3));
	}

	public static String getId(String entry) {
		return new IdBounds(entry).id;
	}

	public static boolean isValidBoundsText(String boundsText) {
		String[] parts = splitParts(boundsText);
		if (parts.length != 4) {
			return false;
		}

		for (String part : parts) {
			if (!isValidEdgeText(part)) {
				return false;
			}
		}

		return true;
	}

	public static String[] splitParts(String positionText) {
		return positionText.strip().split("\\s*\\|\\s*", -1);
	}

	public static String joinParts(List<String> parts) {
		return String.join(separator, parts);
	}

	public static boolean isValidEdgeText(String edgeText) {
		String strippedText = edgeText.strip();
		return strippedText.equals(noLimit) || strippedText.matches("-?\\d{1,9}");
	}

	public boolean hasLimitOnX() {
		return minX != null || maxX != null;
	}

	public boolean hasLimitOnZ() {
		return minZ != null || maxZ != null;
	}

	public boolean contains(int x, int z) {
		if (minX != null && x < minX) {
			return false;
		}
		if (maxX != null && x > maxX) {
			return false;
		}
		if (minZ != null && z < minZ) {
			return false;
		}

		return maxZ == null || z <= maxZ;
	}

	public String getBoundsText() {
		return joinParts(List.of(getEdgeText(minX), getEdgeText(minZ), getEdgeText(maxX), getEdgeText(maxZ)));
	}

	public String toEntry() {
		if (id.isEmpty()) {
			return getBoundsText();
		}

		return id + "=" + getBoundsText();
	}

	public static String getEdgeText(Integer edge) {
		if (edge == null) {
			return noLimit;
		}

		return String.valueOf(edge);
	}

	private static List<Integer> parseEdges(String boundsText) {
		List<Integer> edges = new ArrayList<>();
		String[] parts = splitParts(boundsText);

		for (int i = 0; i < 4; i++) {
			if (i < parts.length && parts[i].strip().matches("-?\\d{1,9}")) {
				edges.add(Integer.parseInt(parts[i].strip()));
			}
			else {
				edges.add(null);
			}
		}

		return edges;
	}

	private static Integer getLowest(Integer first, Integer second) {
		if (first == null || second == null) {
			return first;
		}

		return Math.min(first, second);
	}

	private static Integer getHighest(Integer first, Integer second) {
		if (first == null || second == null) {
			return second;
		}

		return Math.max(first, second);
	}
}
