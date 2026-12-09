package com.natamus.collective.config.screen;

import com.natamus.collective.config.DuskConfigEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DuskConfigOrderScreen extends DuskConfigBaseScreen {
	private final Screen parent;
	private final DuskConfigEntry entry;
	private final List<String> orderList;
	private List<FormattedCharSequence> descriptionLines = new ArrayList<>();
	private DuskConfigList list;

	public DuskConfigOrderScreen(Screen parent, DuskConfigEntry entry) {
		super(Component.literal(entry.getDisplayName()));
		this.parent = parent;
		this.entry = entry;
		this.orderList = entry.getOrderList();
	}

	@Override
	protected void init() {
		super.init();

		descriptionLines = this.font.split(FormattedText.of(String.join(" ", entry.description)), this.width - 24);
		int listTop = 34 + descriptionLines.size() * 10;

		list = new DuskConfigList(this.minecraft, this.width, this.height - listTop - 40, listTop, 25);
		this.addWidget(list);
		refreshRows();

		addCancelButton(this.width / 2 - 154, this.height - 28);
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
			entry.setOrderList(orderList);
			onClose();
		}).pos(this.width / 2 + 4, this.height - 28).size(150, 20).build());
	}

	private void refreshRows() {
		List<DuskConfigRow> rows = new ArrayList<>();

		for (int i = 0; i < orderList.size(); i++) {
			rows.add(getOrderRow(i));
		}

		list.setRows(rows);
	}

	private DuskConfigRow getOrderRow(int index) {
		String orderPart = orderList.get(index);
		List<AbstractWidget> widgets = new ArrayList<>();

		widgets.add(new DuskConfigButton(this.width - 150, 0, 60, 20, getToggleLabel(orderPart), button -> toggle(index)));

		Button upButton = Button.builder(Component.literal("▲"), button -> move(index, index - 1)).pos(this.width - 85, 0).size(20, 20).build();
		upButton.active = index > 0;
		widgets.add(upButton);

		Button downButton = Button.builder(Component.literal("▼"), button -> move(index, index + 1)).pos(this.width - 60, 0).size(20, 20).build();
		downButton.active = index < orderList.size() - 1;
		widgets.add(downButton);

		String label = (index + 1) + ". " + DuskConfigEntry.getOrderKeyLabel(DuskConfigEntry.getOrderKey(orderPart));
		return new DuskConfigRow(label, widgets);
	}

	private Component getToggleLabel(String orderPart) {
		if (DuskConfigEntry.isOrderPartEnabled(orderPart)) {
			return CommonComponents.OPTION_ON.copy().withStyle(ChatFormatting.GREEN);
		}

		return CommonComponents.OPTION_OFF.copy().withStyle(ChatFormatting.RED);
	}

	private void toggle(int index) {
		String orderPart = orderList.get(index);
		String key = DuskConfigEntry.getOrderKey(orderPart);

		orderList.set(index, DuskConfigEntry.getOrderPart(key, !DuskConfigEntry.isOrderPartEnabled(orderPart)));
		refreshRows();
	}

	private void move(int fromIndex, int toIndex) {
		Collections.swap(orderList, fromIndex, toIndex);
		refreshRows();
	}

	@Override
	protected boolean hasUnsavedChanges() {
		return !orderList.equals(entry.getOrderList());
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

		list.render(guiGraphics, mouseX, mouseY, partialTick);
		guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);

		int y = 30;
		for (FormattedCharSequence line : descriptionLines) {
			guiGraphics.drawString(this.font, line, 12, y, 0xFFA0A0A0);
			y += 10;
		}
	}
}
