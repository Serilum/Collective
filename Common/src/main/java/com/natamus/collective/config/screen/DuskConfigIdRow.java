package com.natamus.collective.config.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class DuskConfigIdRow extends ContainerObjectSelectionList.Entry<DuskConfigIdRow> {
	private final ItemStack icon;
	private final DuskConfigModIcons modIcon;
	private final Identifier effectSprite;
	private final String name;
	private final String id;
	private final int colour;
	private final Button button;
	private final AbstractWidget amountBox;
	private final Button resetButton;
	private List<String> detailLines = new ArrayList<>();

	public DuskConfigIdRow(ItemStack icon, DuskConfigModIcons modIcon, Identifier effectSprite, String name, String id, int colour, Component buttonLabel, Button.OnPress onPress) {
		this(icon, modIcon, effectSprite, name, id, colour, buttonLabel, onPress, null, null);
	}
	public DuskConfigIdRow(ItemStack icon, DuskConfigModIcons modIcon, Identifier effectSprite, String name, String id, int colour, Component buttonLabel, Button.OnPress onPress, EditBox amountBox) {
		this(icon, modIcon, effectSprite, name, id, colour, buttonLabel, onPress, amountBox, null);
	}
	public DuskConfigIdRow(ItemStack icon, DuskConfigModIcons modIcon, Identifier effectSprite, String name, String id, int colour, Component buttonLabel, Button.OnPress onPress, AbstractWidget amountBox, Button resetButton) {
		this.icon = icon;
		this.modIcon = modIcon;
		this.effectSprite = effectSprite;
		this.name = name;
		this.id = id;
		this.colour = colour;
		this.button = Button.builder(buttonLabel, onPress).size(20, 20).build();
		this.amountBox = amountBox;
		this.resetButton = resetButton;
	}
	public DuskConfigIdRow(ItemStack icon, DuskConfigModIcons modIcon, Identifier effectSprite, String name, String id, int colour, AbstractWidget amountBox, Button resetButton) {
		this.icon = icon;
		this.modIcon = modIcon;
		this.effectSprite = effectSprite;
		this.name = name;
		this.id = id;
		this.colour = colour;
		this.button = null;
		this.amountBox = amountBox;
		this.resetButton = resetButton;
	}

	public DuskConfigIdRow setDetailLines(List<String> detailLines) {
		this.detailLines = detailLines;
		return this;
	}

	private String getFirstLine() {
		if (name.isEmpty()) {
			return id;
		}

		return name;
	}

	private List<String> getSmallLines() {
		if (!detailLines.isEmpty()) {
			return detailLines;
		}

		return List.of(id);
	}

	private boolean hasSmallLines() {
		return !detailLines.isEmpty() || !name.isEmpty();
	}

	@Override
	public void extractContent(@NotNull GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
		int x = this.getContentX();
		int y = this.getContentY();
		int right = this.getContentRight();
		int widgetY = y + (this.getContentHeight() - 20) / 2;

		if (!icon.isEmpty()) {
			guiGraphics.item(icon, x - 2, widgetY + 2);
		}
		else if (modIcon != null) {
			guiGraphics.blit(RenderPipelines.GUI_TEXTURED, modIcon.texture, x - 2, widgetY + 2, 0, 0, 16, 16, modIcon.width, modIcon.height, modIcon.width, modIcon.height);
		}
		else if (effectSprite != null) {
			guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, effectSprite, x - 2, widgetY + 2, 16, 16);
		}

		Font font = Minecraft.getInstance().font;
		int labelWidth = right - x - 24;
		if (button != null) {
			labelWidth -= 24;
		}
		if (amountBox != null) {
			labelWidth -= amountBox.getWidth() + 4;
		}
		if (resetButton != null) {
			labelWidth -= resetButton.getWidth() + 4;
		}
		if (!hasSmallLines()) {
			guiGraphics.text(font, DuskConfigRow.fitLabel(font, id, labelWidth), x + 20, widgetY + 6, colour);
		}
		else {
			guiGraphics.text(font, DuskConfigRow.fitLabel(font, getFirstLine(), labelWidth), x + 20, y + 1, colour);

			List<String> smallLines = getSmallLines();
			for (int i = 0; i < smallLines.size(); i++) {
				guiGraphics.pose().pushMatrix();
				guiGraphics.pose().translate(x + 23, y + 12 + i * 8);
				guiGraphics.pose().scale(0.75F, 0.75F);
				guiGraphics.text(font, DuskConfigRow.fitLabel(font, smallLines.get(i), (int) (labelWidth / 0.75F)), 0, 0, 0xFF909090);
				guiGraphics.pose().popMatrix();
			}
		}

		boolean isMouseOverLabel = hovered && mouseX >= x + 20 && mouseX < x + 20 + labelWidth;
		if (isMouseOverLabel && isLabelShortened(font, labelWidth)) {
			guiGraphics.setTooltipForNextFrame(getFullLabelLines(), mouseX, mouseY);
		}

		int amountBoxRight = right;
		if (button != null) {
			button.setX(right - 24);
			button.setY(widgetY);
			button.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
			amountBoxRight = right - 24;
		}

		int resetButtonRight = amountBoxRight;
		if (amountBox != null) {
			amountBox.setX(amountBoxRight - 4 - amountBox.getWidth());
			amountBox.setY(widgetY);
			amountBox.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
			resetButtonRight = amountBox.getX();
		}

		if (resetButton != null) {
			resetButton.setX(resetButtonRight - 4 - resetButton.getWidth());
			resetButton.setY(widgetY);
			resetButton.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
		}
	}

	private List<AbstractWidget> getWidgets() {
		List<AbstractWidget> widgets = new ArrayList<>();
		if (resetButton != null) {
			widgets.add(resetButton);
		}
		if (amountBox != null) {
			widgets.add(amountBox);
		}
		if (button != null) {
			widgets.add(button);
		}
		return widgets;
	}

	private boolean isLabelShortened(Font font, int labelWidth) {
		if (!hasSmallLines()) {
			return font.width(id) > labelWidth;
		}
		if (font.width(getFirstLine()) > labelWidth) {
			return true;
		}

		for (String smallLine : getSmallLines()) {
			if (font.width(smallLine) * 0.75F > labelWidth) {
				return true;
			}
		}

		return false;
	}

	private List<FormattedCharSequence> getFullLabelLines() {
		List<FormattedCharSequence> fullLabelLines = new ArrayList<>();
		if (!name.isEmpty()) {
			fullLabelLines.add(Component.literal(name).getVisualOrderText());
		}
		fullLabelLines.add(Component.literal(id).withStyle(ChatFormatting.GRAY).getVisualOrderText());
		for (String detailLine : detailLines) {
			fullLabelLines.add(Component.literal(detailLine).getVisualOrderText());
		}

		return fullLabelLines;
	}

	@Override
	public @NotNull List<? extends GuiEventListener> children() {
		return getWidgets();
	}

	@Override
	public @NotNull List<? extends NarratableEntry> narratables() {
		return getWidgets();
	}
}
