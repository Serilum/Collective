package com.natamus.collective.config.screen;

import com.natamus.collective.objects.IdBounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class DuskConfigPositionScreen extends DuskConfigBaseScreen {
	private static final int fieldWidth = 100;
	private static final int[] boundsFieldOrder = {0, 2, 1, 3};

	private final Screen parent;
	private final boolean bounds;
	private final String initialText;
	private final Consumer<String> onDone;
	private final List<Component> labels = new ArrayList<>();
	private final List<String> values = new ArrayList<>();
	private final List<EditBox> fields = new ArrayList<>();
	private Button doneButton;

	public DuskConfigPositionScreen(Screen parent, Component title, boolean bounds, String positionText, Consumer<String> onDone) {
		super(title);
		this.parent = parent;
		this.bounds = bounds;
		this.onDone = onDone;

		if (bounds) {
			labels.add(getBoundsLabel("X", "collective.collective.gui.min"));
			labels.add(getBoundsLabel("X", "collective.collective.gui.max"));
			labels.add(getBoundsLabel("Z", "collective.collective.gui.min"));
			labels.add(getBoundsLabel("Z", "collective.collective.gui.max"));
		}
		else {
			labels.add(Component.literal("X"));
			labels.add(Component.literal("Y"));
			labels.add(Component.literal("Z"));
		}

		values.addAll(getFieldValues(positionText));
		this.initialText = getPositionText();
	}

	public static Component getPositionLabel(boolean bounds, String positionText) {
		return Component.literal(String.join(", ", getPositionLines(bounds, positionText)));
	}

	public static List<String> getPositionLines(boolean bounds, String positionText) {
		if (!bounds) {
			return List.of(String.join(", ", IdBounds.splitParts(positionText)));
		}

		IdBounds idBounds = new IdBounds(positionText);
		return List.of("X " + getRangeText(idBounds.minX, idBounds.maxX), "Z " + getRangeText(idBounds.minZ, idBounds.maxZ));
	}

	private static String getRangeText(Integer lowest, Integer highest) {
		if (lowest == null && highest == null) {
			return Component.translatable("collective.collective.gui.nolimit").getString();
		}

		return IdBounds.getEdgeText(lowest) + ".." + IdBounds.getEdgeText(highest);
	}

	private static Component getBoundsLabel(String axis, String edgeKey) {
		return Component.literal(axis + " ").append(Component.translatable(edgeKey));
	}

	private List<String> getFieldValues(String positionText) {
		String[] parts = IdBounds.splitParts(positionText);
		List<String> fieldValues = new ArrayList<>();

		for (int i = 0; i < labels.size(); i++) {
			int partIndex = getPartIndex(i);
			String part = "";
			if (partIndex < parts.length) {
				part = parts[partIndex].strip();
			}
			if (part.equals(IdBounds.noLimit)) {
				part = "";
			}
			fieldValues.add(part);
		}

		return fieldValues;
	}

	private int getPartIndex(int fieldIndex) {
		if (bounds) {
			return boundsFieldOrder[fieldIndex];
		}

		return fieldIndex;
	}

	private String getPositionText() {
		List<String> parts = new ArrayList<>();

		for (int i = 0; i < values.size(); i++) {
			String value = values.get(getPartIndex(i)).strip();
			if (bounds && value.isEmpty()) {
				value = IdBounds.noLimit;
			}
			parts.add(value);
		}

		return IdBounds.joinParts(parts);
	}

	@Override
	protected void init() {
		super.init();
		fields.clear();

		int fieldX = this.width / 2 + 5;
		for (int i = 0; i < labels.size(); i++) {
			int fieldIndex = i;
			EditBox field = this.addRenderableWidget(new EditBox(this.font, fieldX, getRowY(i), fieldWidth, 20, labels.get(i)));
			field.setValue(values.get(i));
			if (bounds) {
				field.setHint(Component.translatable("collective.collective.gui.nolimit").withStyle(ChatFormatting.DARK_GRAY));
			}
			field.setResponder(text -> onFieldChanged(fieldIndex, text));
			fields.add(field);
		}

		if (!bounds) {
			Button useMyPositionButton = this.addRenderableWidget(Button.builder(Component.translatable("collective.collective.gui.usemyposition"), button -> useMyPosition()).pos(fieldX, getRowY(labels.size())).size(fieldWidth, 20).build());
			useMyPositionButton.active = this.minecraft.player != null;
		}

		addCancelButton(this.width / 2 - 154, this.height - 28);
		doneButton = this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
			onDone.accept(getPositionText());
			onClose();
		}).pos(this.width / 2 + 4, this.height - 28).size(150, 20).build());
		updateFields();
	}

	private int getRowY(int row) {
		return 40 + row * 24;
	}

	private void onFieldChanged(int fieldIndex, String text) {
		values.set(fieldIndex, text.strip());
		updateFields();
	}

	private void updateFields() {
		boolean allValid = true;

		for (int i = 0; i < fields.size(); i++) {
			if (isValidFieldText(values.get(i))) {
				fields.get(i).setTextColor(0xFFE0E0E0);
			}
			else {
				fields.get(i).setTextColor(0xFFFF0000);
				allValid = false;
			}
		}

		doneButton.active = allValid;
	}

	private boolean isValidFieldText(String text) {
		if (bounds && text.isEmpty()) {
			return true;
		}

		return text.matches("-?\\d{1,9}");
	}

	private void useMyPosition() {
		if (this.minecraft.player == null) {
			return;
		}

		BlockPos playerPos = this.minecraft.player.blockPosition();
		fields.get(0).setValue(String.valueOf(playerPos.getX()));
		fields.get(1).setValue(String.valueOf(playerPos.getY()));
		fields.get(2).setValue(String.valueOf(playerPos.getZ()));
	}

	@Override
	protected boolean hasUnsavedChanges() {
		return !getPositionText().equals(initialText);
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(parent);
	}

	@Override
	public void renderBackground(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		if (this.minecraft.level == null) {
			this.renderPanorama(guiGraphics, partialTick);
		}

		this.renderBlurredBackground(partialTick);
	}

	@Override
	public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		super.render(guiGraphics, mouseX, mouseY, partialTick);

		guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);

		for (int i = 0; i < labels.size(); i++) {
			Component label = labels.get(i);
			guiGraphics.drawString(this.font, label, this.width / 2 - 5 - this.font.width(label), getRowY(i) + 6, 0xFFA0A0A0);
		}
	}
}
