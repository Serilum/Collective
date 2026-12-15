package com.serilum.collective.functions;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class DateFunctions {
	public static String ymdhisToReadable(String timestamp) {
		DateFormat ymdhisFormat = new SimpleDateFormat("yyyyMMddHHmmss");
		DateFormat readableFormat = new SimpleDateFormat("yyyy/MM/dd, HH:mm:ss");

		try {
			return readableFormat.format(ymdhisFormat.parse(timestamp));
		} catch (ParseException ignored) {
			return timestamp;
		}
	}
	
	public static String getNowInYmdhis() {
		Date now = new Date();
		return new SimpleDateFormat("yyyyMMddHHmmss").format(now);
	}
}
