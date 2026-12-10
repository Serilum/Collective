package com.serilum.collective.functions;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class DateFunctions {
	public static String ymdhisToReadable(String ymdhis) {
		DateFormat ymdhisformat = new SimpleDateFormat("yyyyMMddHHmmss");
		DateFormat readableformat = new SimpleDateFormat("yyyy/MM/dd, HH:mm:ss");
		
		try {
			return readableformat.format(ymdhisformat.parse(ymdhis));
		} catch (ParseException e) {
			return ymdhis;
		}
	}
	
	public static String getNowInYmdhis() {
		Date now = new Date();
		return new SimpleDateFormat("yyyyMMddHHmmss").format(now);
	}
}
