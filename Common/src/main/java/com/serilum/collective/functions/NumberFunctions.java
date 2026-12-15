package com.serilum.collective.functions;

import java.util.concurrent.ThreadLocalRandom;

public class NumberFunctions {
	public static int getEnchantingTableLevel(int tableRow, int bookshelfCount) {
		if (bookshelfCount > 15) {
			bookshelfCount = 15;
		}
		
		double base = (ThreadLocalRandom.current().nextInt(1, 8 + 1) + Math.floor(bookshelfCount / 2F) + ThreadLocalRandom.current().nextInt(0, bookshelfCount + 1));
		if (tableRow == 0) {
			return (int) Math.max(base/3, 1);
		}
		else if (tableRow == 1) {
			return (int) ((base*2) / 3 + 1);
		}
		else if (tableRow == 2) {
			return (int) Math.max(base, bookshelfCount * 2);
		}
		
		return -1;
	}
	
	public static int moveToZero(int number) {
		if (number > 0) {
			return -1;
		}
		return +1;
	}
	
	public static boolean isNumeric(String string) {
		if (string == null) {
			return false;
		}

		return string.matches("-?\\d+(\\.\\d+)?");
	}
}
