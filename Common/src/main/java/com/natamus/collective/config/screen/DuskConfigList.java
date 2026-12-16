package com.natamus.collective.config.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class DuskConfigList extends ContainerObjectSelectionList<DuskConfigRow> {
	public DuskConfigList(Minecraft minecraft, int width, int height, int y, int rowHeight) {
		super(minecraft, width, height, y, rowHeight);
		this.centerListVertically = false;
	}

	public void setRows(List<DuskConfigRow> rows) {
		double scroll = this.scrollAmount();
		this.replaceEntries(rows);
		this.setScrollAmount(scroll);
	}

	@Override
	protected void extractItem(@NotNull GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick, @NotNull DuskConfigRow row) {
		boolean isOddRow = this.children().indexOf(row) % 2 == 1;
		if (isOddRow) {
			guiGraphics.fill(this.getX(), row.getY() - 2, this.getRight(), row.getY() + row.getHeight() - 2, 0x0AFFFFFF);
		}

		super.extractItem(guiGraphics, mouseX, mouseY, partialTick, row);
	}

	@Override
	public int getRowWidth() {
		return 10000;
	}

	@Override
	protected int scrollBarX() {
		return this.width - 7;
	}
}
