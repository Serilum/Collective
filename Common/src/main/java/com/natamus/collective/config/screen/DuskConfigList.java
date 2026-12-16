package com.natamus.collective.config.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class DuskConfigList extends ContainerObjectSelectionList<DuskConfigRow> {
	public DuskConfigList(Minecraft minecraft, int width, int height, int top, int bottom, int rowHeight) {
		super(minecraft, width, height, top, bottom, rowHeight);
		this.centerListVertically = false;

		if (minecraft.level != null) {
			this.setRenderBackground(false);
		}
	}

	public void setRows(List<DuskConfigRow> rows) {
		double scroll = this.getScrollAmount();
		this.replaceEntries(rows);
		this.setScrollAmount(scroll);
	}

	@Override
	protected void renderItem(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, int index, int left, int top, int width, int height) {
		boolean isOddRow = index % 2 == 1;
		if (isOddRow) {
			guiGraphics.fill(this.x0, top - 2, this.x1, top + height + 2, 0x0AFFFFFF);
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
