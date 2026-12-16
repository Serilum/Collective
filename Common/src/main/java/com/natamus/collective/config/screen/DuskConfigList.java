package com.natamus.collective.config.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class DuskConfigList extends ContainerObjectSelectionList<DuskConfigRow> {
	public DuskConfigList(Minecraft minecraft, int width, int height, int y, int rowHeight) {
		super(minecraft, width, height, y, rowHeight);
		this.centerListVertically = false;
	}

	public void setRows(List<DuskConfigRow> rows) {
		double scroll = this.getScrollAmount();
		this.replaceEntries(rows);
		this.setScrollAmount(scroll);
	}

	@Override
	protected boolean isValidMouseClick(int button) {
		return button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT;
	}

	@Override
	protected void renderItem(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, int index, int left, int top, int width, int height) {
		boolean isOddRow = index % 2 == 1;
		if (isOddRow) {
			guiGraphics.fill(this.getX(), top - 2, this.getRight(), top + height + 2, 0x0AFFFFFF);
		}

		super.renderItem(guiGraphics, mouseX, mouseY, partialTick, index, left, top, width, height);
	}

	@Override
	public int getRowWidth() {
		return 10000;
	}

	@Override
	protected int getScrollbarPosition() {
		return this.width - 7;
	}
}
