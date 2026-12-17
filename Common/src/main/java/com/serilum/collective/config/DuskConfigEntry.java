package com.serilum.collective.config;

import com.serilum.collective.functions.ColourFunctions;
import com.serilum.collective.functions.StringFunctions;
import com.serilum.collective.objects.IdBounds;
import com.serilum.collective.objects.IdCoordinates;

import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class DuskConfigEntry {
	public final Field field;
	public final List<String> description;
	public final List<String> options = new ArrayList<>();
	public final List<String> orderKeys = new ArrayList<>();
	public final String registry;
	public final String filter;
	public final boolean single;
	public final boolean amounts;
	public final boolean weights;
	public final boolean sync;
	public final boolean idValues;
	public final boolean multiline;
	public final boolean bounds;
	public final boolean coordinates;
	public final boolean slider;
	public final boolean percent;
	public final String updateDefault;
	private final String name;
	private final String displayName;
	private final Class<?> type;
	private final Type genericType;
	private final boolean rgb;
	private final Object defaultValue;
	private final double min;
	private final double max;
	private final double step;
	private Object value;

	public DuskConfigEntry(Field field, List<String> description) {
		DuskConfig.Entry entry = field.getAnnotation(DuskConfig.Entry.class);

		this.field = field;
		this.description = description;
		this.name = field.getName();
		this.displayName = getFieldDisplayName(field.getName());
		this.type = field.getType();
		this.genericType = field.getGenericType();
		this.defaultValue = copyValue(getValue());
		this.min = entry.min();
		this.max = entry.max();
		this.registry = entry.registry();
		this.filter = entry.filter();
		this.single = entry.single();
		this.amounts = entry.amounts();
		this.weights = entry.weights();
		this.sync = entry.sync();
		this.idValues = false;
		this.multiline = false;
		this.bounds = entry.bounds();
		this.coordinates = entry.coordinates();
		this.rgb = entry.rgb();
		this.slider = entry.slider();
		this.percent = entry.percent();
		this.step = entry.step();
		this.updateDefault = entry.updateDefault();

		if (type.isEnum()) {
			for (Object enumConstant : type.getEnumConstants()) {
				options.add(((Enum<?>) enumConstant).name());
			}
		}
		else {
			options.addAll(List.of(entry.options()));
		}

		orderKeys.addAll(List.of(entry.order()));
	}

	public DuskConfigEntry(String name, List<String> description, boolean defaultValue) {
		this.field = null;
		this.description = description;
		this.name = name;
		this.displayName = name;
		this.type = boolean.class;
		this.genericType = boolean.class;
		this.value = defaultValue;
		this.defaultValue = defaultValue;
		this.min = Double.MIN_NORMAL;
		this.max = Double.MAX_VALUE;
		this.registry = "";
		this.filter = "";
		this.single = false;
		this.amounts = false;
		this.weights = false;
		this.sync = false;
		this.idValues = false;
		this.multiline = false;
		this.bounds = false;
		this.coordinates = false;
		this.rgb = false;
		this.slider = false;
		this.percent = false;
		this.step = 0;
		this.updateDefault = "";
	}

	public DuskConfigEntry(String displayName, String registry, boolean weights, String value) {
		this(displayName, registry, "", false, weights, false, value);
	}

	public DuskConfigEntry(String displayName, String registry, String filter, boolean single, boolean weights, boolean idValues, String value) {
		this.field = null;
		this.description = new ArrayList<>();
		this.name = displayName;
		this.displayName = displayName;
		this.type = String.class;
		this.genericType = String.class;
		this.value = value;
		this.defaultValue = value;
		this.min = Double.MIN_NORMAL;
		this.max = Double.MAX_VALUE;
		this.registry = registry;
		this.filter = filter;
		this.single = single;
		this.amounts = false;
		this.weights = weights;
		this.sync = false;
		this.idValues = idValues;
		this.multiline = false;
		this.bounds = false;
		this.coordinates = false;
		this.rgb = false;
		this.slider = false;
		this.percent = false;
		this.step = 0;
		this.updateDefault = "";
	}

	public DuskConfigEntry(String displayName, List<String> description, String registry, String filter, boolean idValues, boolean multiline, String value) {
		String cleanValue = getCleanValue(registry, value);

		this.field = null;
		this.description = description;
		this.name = displayName;
		this.displayName = displayName;
		this.type = String.class;
		this.genericType = String.class;
		this.value = cleanValue;
		this.defaultValue = cleanValue;
		this.min = Double.MIN_NORMAL;
		this.max = Double.MAX_VALUE;
		this.registry = registry;
		this.filter = filter;
		this.single = false;
		this.amounts = false;
		this.weights = false;
		this.sync = false;
		this.idValues = idValues;
		this.multiline = multiline;
		this.bounds = false;
		this.coordinates = false;
		this.rgb = false;
		this.slider = false;
		this.percent = false;
		this.step = 0;
		this.updateDefault = "";
	}

	public boolean hasIdNumbers() {
		return amounts || weights || idValues;
	}

	public boolean hasIdPositions() {
		return (bounds || coordinates) && hasRegistry();
	}

	public boolean hasIdColours() {
		return rgb && hasRegistry();
	}

	public boolean hasIdPartValues() {
		return hasIdPositions() || hasIdColours();
	}

	public boolean isValidIdPartText(String partText) {
		if (hasIdColours()) {
			return ColourFunctions.getRgbColourFromParts(partText) != -1;
		}

		return isValidPositionText(partText);
	}

	public boolean isBounds() {
		return bounds && type == String.class && registry.isEmpty();
	}

	public boolean isCoordinates() {
		return coordinates && type == String.class && registry.isEmpty();
	}

	public boolean isValidPositionText(String positionText) {
		if (bounds) {
			return IdBounds.isValidBoundsText(positionText);
		}

		return IdCoordinates.isValidCoordinatesText(positionText);
	}

	public String getDefaultPositionText() {
		if (bounds) {
			return "*|*|*|*";
		}

		return "0|0|0";
	}

	public static String getPositionEntryId(String listEntry) {
		return StringFunctions.getTextBefore(listEntry, "=").strip();
	}

	public static String getPositionText(String listEntry) {
		if (!listEntry.contains("=")) {
			return listEntry.strip();
		}

		return StringFunctions.getTextAfterLast(listEntry, "=").strip();
	}

	public boolean hasChatColourValues() {
		return false;
	}

	public boolean hasLevelDurationValues() {
		return false;
	}

	public boolean isIdMap() {
		return false;
	}

	public boolean isFixedList() {
		if (field == null) {
			return false;
		}
		return field.getAnnotation(DuskConfig.Entry.class).fixed();
	}

	public List<String> getVariantIds() {
		return new ArrayList<>();
	}

	public String getName() {
		return name;
	}

	public String getDisplayName() {
		return displayName;
	}

	public Type getGenericType() {
		return genericType;
	}

	public String getComment() {
		List<String> comment = new ArrayList<>(description);
		if (hasRange()) {
			comment.add("min: " + getMinText() + ", max: " + getMaxText());
		}
		if (hasOptions()) {
			comment.add("options: " + String.join(", ", options));
		}
		if (hasOrder()) {
			comment.add("order of: " + String.join(", ", orderKeys) + ", a '-' in front turns one off");
		}
		if (bounds) {
			comment.add("format: lowestX|lowestZ|highestX|highestZ, '*' for no limit");
		}
		else if (coordinates) {
			comment.add("format: x|y|z");
		}
		else if (hasIdColours()) {
			comment.add("format: red|green|blue, 0 to 255");
		}
		return String.join(" ", comment);
	}

	public Object getValue() {
		if (field == null) {
			return value;
		}

		try {
			return field.get(null);
		}
		catch (IllegalAccessException ignored) { }
		return defaultValue;
	}

	public void setValue(Object value) {
		if (field == null) {
			this.value = value;
			return;
		}

		try {
			field.set(null, value);
		}
		catch (IllegalAccessException ignored) { }
	}

	public void resetValue() {
		setValue(copyValue(defaultValue));
	}

	public void resetValueForExistingConfig() {
		if (updateDefault.isEmpty() || !setValueFromText(updateDefault)) {
			resetValue();
		}
	}

	public boolean hasReadableUpdateDefault() {
		if (updateDefault.isEmpty()) {
			return true;
		}

		Object currentValue = copyValue(getValue());
		boolean isReadable = setValueFromText(updateDefault);
		setValue(currentValue);
		return isReadable;
	}

	public boolean isDefault() {
		return Objects.equals(getValue(), defaultValue);
	}

	public boolean isBoolean() {
		return type == boolean.class;
	}

	public boolean isNumber() {
		return type == int.class || type == float.class || type == double.class;
	}

	public boolean isText() {
		return type == String.class && !hasOptions() && !hasOrder() && !hasRegistry() && !isRgb() && !multiline && !bounds && !coordinates;
	}

	public boolean isList() {
		return type == List.class;
	}

	public boolean isChatColour() {
		return type == int.class && getName().toLowerCase(Locale.ROOT).contains("colour") && min == 0 && max == 15;
	}

	public boolean isRgb() {
		return rgb && type == String.class && registry.isEmpty();
	}

	public boolean hasRegistry() {
		return !registry.isEmpty() && type == String.class;
	}

	public boolean hasRange() {
		return isNumber() && min != Double.MIN_NORMAL;
	}

	public boolean isSlider() {
		return slider && hasRange() && max != Double.MAX_VALUE;
	}

	public double getSliderPosition() {
		double number = ((Number) getValue()).doubleValue();
		double position = (number - min) / (max - min);
		return Math.min(1.0, Math.max(0.0, position));
	}

	public void setSliderPosition(double position) {
		double number = getSteppedNumber(min + position * (max - min));
		if (type == int.class) {
			setValue((int) Math.round(number));
		}
		else if (type == float.class) {
			setValue((float) number);
		}
		else {
			setValue(number);
		}
	}

	public String getSliderText() {
		BigDecimal number = new BigDecimal(String.valueOf(getValue()));
		if (percent) {
			return getNumberText(number.movePointRight(2)) + "%";
		}

		return getNumberText(number);
	}

	public double getSliderStep() {
		if (step > 0) {
			return step;
		}
		if (type == int.class) {
			return 1;
		}

		return 0.01;
	}

	private double getSteppedNumber(double number) {
		BigDecimal stepSize = BigDecimal.valueOf(getSliderStep());
		BigDecimal stepsFromMin = BigDecimal.valueOf(number - min).divide(stepSize, 0, RoundingMode.HALF_UP);
		double steppedNumber = BigDecimal.valueOf(min).add(stepsFromMin.multiply(stepSize)).doubleValue();
		return Math.min(max, Math.max(min, steppedNumber));
	}

	public boolean hasOptions() {
		return !options.isEmpty();
	}

	public boolean hasOrder() {
		return !orderKeys.isEmpty() && type == String.class;
	}

	public List<String> getOrderList() {
		List<String> orderList = new ArrayList<>();
		List<String> placedKeys = new ArrayList<>();

		for (String part : splitList(String.valueOf(getValue()))) {
			String key = getOrderKey(part);
			if (orderKeys.contains(key) && !placedKeys.contains(key)) {
				placedKeys.add(key);
				orderList.add(getOrderPart(key, isOrderPartEnabled(part)));
			}
		}

		for (String key : orderKeys) {
			if (!placedKeys.contains(key)) {
				orderList.add(key);
			}
		}

		return orderList;
	}

	public void setOrderList(List<String> orderList) {
		setValue(String.join(",", orderList));
	}

	public static String getOrderKey(String orderPart) {
		return orderPart.strip().replaceFirst("^-", "").strip().toLowerCase(Locale.ROOT);
	}

	public static boolean isOrderPartEnabled(String orderPart) {
		return !orderPart.strip().startsWith("-");
	}

	public static String getOrderPart(String key, boolean enabled) {
		if (enabled) {
			return key;
		}

		return "-" + key;
	}

	public static String getOrderKeyLabel(String key) {
		return StringFunctions.capitalizeEveryWord(key.replace("_", " "));
	}

	public String getMinText() {
		return formatNumber(min);
	}

	public String getMaxText() {
		return formatNumber(max);
	}

	public int getRgbColour() {
		return ColourFunctions.getRgbColour(getText());
	}

	public String getOption() {
		if (getValue() instanceof Enum<?> enumValue) {
			return enumValue.name();
		}
		return String.valueOf(getValue());
	}

	public String getNextOption() {
		int index = options.indexOf(getOption()) + 1;
		if (index >= options.size()) {
			index = 0;
		}
		return options.get(index);
	}

	public String getPreviousOption() {
		int index = options.indexOf(getOption()) - 1;
		if (index < 0) {
			index = options.size() - 1;
		}
		return options.get(index);
	}

	public String getOptionLabel(String option) {
		if (type.isEnum()) {
			return StringFunctions.capitalizeEveryWord(option.replace("_", " "));
		}
		return option;
	}

	public String findOption(String rawOption) {
		for (String option : options) {
			if (option.equalsIgnoreCase(rawOption.strip())) {
				return option;
			}
		}
		return null;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public void setOption(String option) {
		if (type.isEnum()) {
			setValue(Enum.valueOf((Class<Enum>) type, option));
		}
		else {
			setValue(option);
		}
	}

	public List<String> getIdList() {
		return splitList(String.valueOf(getValue()));
	}

	public void setIdList(List<String> idList) {
		setValue(String.join(",", idList));
	}

	public List<String> getDefaultIdList() {
		if (field == null) {
			return new ArrayList<>();
		}
		return splitList(String.valueOf(defaultValue));
	}

	public String getText() {
		return getValueText(getValue());
	}

	public String getListLines() {
		List<String> lines = new ArrayList<>();
		if (getValue() instanceof List<?> list) {
			for (Object line : list) {
				lines.add(String.valueOf(line));
			}
		}
		return String.join("\n", lines);
	}

	public void setListFromLines(String text) {
		List<String> list = new ArrayList<>();
		for (String line : text.split("\\R")) {
			if (!line.isBlank()) {
				list.add(line.strip());
			}
		}
		setValue(list);
	}

	public String getDefaultText() {
		return getValueText(defaultValue);
	}

	public boolean setValueFromText(String text) {
		if (isBoolean()) {
			if (!text.equalsIgnoreCase("true") && !text.equalsIgnoreCase("false")) {
				return false;
			}

			setValue(Boolean.parseBoolean(text));
			return true;
		}

		if (hasOptions()) {
			String option = findOption(text);
			if (option == null) {
				return false;
			}

			setOption(option);
			return true;
		}

		if (isRgb()) {
			int colour = ColourFunctions.getRgbColour(text);
			if (colour == -1) {
				return false;
			}

			setValue(ColourFunctions.getRgbString(colour));
			return true;
		}

		if (hasOrder()) {
			setValue(text);
			setOrderList(getOrderList());
			return true;
		}

		if (isBounds() || isCoordinates()) {
			if (!isValidPositionText(text)) {
				return false;
			}

			setValue(text.strip().replaceAll("\\s*\\|\\s*", IdBounds.separator));
			return true;
		}

		Object value = getValueFromText(text);
		if (value == null) {
			return false;
		}

		setValue(value);
		return true;
	}

	public Object getValueFromText(String text) {
		try {
			if (type == int.class) {
				return getIfValid(Integer.parseInt(text.strip()));
			}
			if (type == float.class) {
				return getIfValid(Float.parseFloat(text.strip()));
			}
			if (type == double.class) {
				return getIfValid(Double.parseDouble(text.strip()));
			}
		}
		catch (NumberFormatException ignored) {
			return null;
		}

		if (type == List.class) {
			return splitList(text);
		}
		return text;
	}

	public boolean isValidNumber(Number value) {
		double number = value.doubleValue();
		if (!Double.isFinite(number)) {
			return false;
		}
		if (!hasRange()) {
			return true;
		}

		if (type == float.class) {
			float floatNumber = value.floatValue();
			return floatNumber >= (float) min && floatNumber <= (float) max;
		}
		return number >= min && number <= max;
	}

	private Number getIfValid(Number value) {
		if (!isValidNumber(value)) {
			return null;
		}
		return value;
	}

	private String formatNumber(double number) {
		if (type == int.class || number == Math.rint(number)) {
			return NumberFormat.getIntegerInstance(Locale.US).format((long) number);
		}
		return BigDecimal.valueOf(number).stripTrailingZeros().toPlainString();
	}

	private static String getNumberText(BigDecimal number) {
		BigDecimal strippedNumber = number.stripTrailingZeros();
		if (strippedNumber.scale() <= 0) {
			return NumberFormat.getIntegerInstance(Locale.US).format(strippedNumber.longValue());
		}

		return strippedNumber.toPlainString();
	}

	private static String getCleanValue(String registry, String value) {
		if (registry.isEmpty()) {
			return value;
		}
		return String.join(",", splitList(value));
	}

	protected static List<String> splitList(String text) {
		List<String> list = new ArrayList<>();
		for (String part : text.split(",")) {
			if (!part.isBlank()) {
				list.add(part.strip());
			}
		}
		return list;
	}

	private static String getValueText(Object value) {
		if (value instanceof List<?> list) {
			List<String> parts = new ArrayList<>();
			for (Object part : list) {
				parts.add(String.valueOf(part));
			}
			return String.join(", ", parts);
		}
		return String.valueOf(value);
	}

	private static String getFieldDisplayName(String fieldName) {
		return StringFunctions.capitalizeFirst(StringFunctions.splitCamelCase(fieldName.replace("_", " ")));
	}

	private static Object copyValue(Object value) {
		if (value instanceof List<?> list) {
			return new ArrayList<>(list);
		}
		return value;
	}
}
