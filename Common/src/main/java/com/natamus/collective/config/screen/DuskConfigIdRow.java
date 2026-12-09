package com.natamus.collective.config.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class DuskConfigIdRow extends ContainerObjectSelectionList.Entry<DuskConfigIdRow> {
	private final ItemStack icon;
	private final DuskConfigModIcons modIcon;
	private final TextureAtlasSprite effectSprite;
	private final String name;
	private final String id;
	private final int colour;
	private final Button button;
	private final AbstractWidget amountBox;
	private final Button resetButton;
	private List<String> detailLines = new ArrayList<>();

	public DuskConfigIdRow(ItemStack icon, DuskConfigModIcons modIcon, TextureAtlasSprite effectSprite, String name, String id, int colour, Component buttonLabel, Button.OnPress onPress) {
		this(icon, modIcon, effectSprite, name, id, colour, buttonLabel, onPress, null, null);
	}
	public DuskConfigIdRow(ItemStack icon, DuskConfigModIcons modIcon, TextureAtlasSprite effectSprite, String name, String id, int colour, Component buttonLabel, Button.OnPress onPress, EditBox amountBox) {
		this(icon, modIcon, effectSprite, name, id, colour, buttonLabel, onPress, amountBox, null);
	}
	public DuskConfigIdRow(ItemStack icon, DuskConfigModIcons modIcon, TextureAtlasSprite effectSprite, String name, String id, int colour, Component buttonLabel, Button.OnPress onPress, AbstractWidget amountBox, Button resetButton) {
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
	public DuskConfigIdRow(ItemStack icon, DuskConfigModIcons modIcon, TextureAtlasSprite effectSprite, String name, String id, int colour, AbstractWidget amountBox, Button resetButton) {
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
	public void render(@NotNull GuiGraphics guiGraphics, int index, int y, int x, int width, int height, int mouseX, int mouseY, boolean hovered, float partialTick) {
		int right = x + width - 4;
		int widgetY = y + (height - 20) / 2;

		if (!icon.isEmpty()) {
			guiGraphics.renderItem(icon, x - 2, widgetY + 2);
		}
		else if (modIcon != null) {
			RenderSystem.enableBlend();
			guiGraphics.blit(modIcon.texture, x - 2, widgetY + 2, 16, 16, 0, 0, modIcon.width, modIcon.height, modIcon.width, modIcon.height);
			RenderSystem.disableBlend();
		}
		else if (effectSprite != null) {
			guiGraphics.blit(x - 2, widgetY + 2, 0, 16, 16, effectSprite);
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
			guiGraphics.drawString(font, DuskConfigRow.fitLabel(font, id, labelWidth), x + 20, widgetY + 6, colour);
		}
		else {
			guiGraphics.drawString(font, DuskConfigRow.fitLabel(font, getFirstLine(), labelWidth), x + 20, y + 1, colour);

			List<String> smallLines = getSmallLines();
			for (int i = 0; i < smallLines.size(); i++) {
				guiGraphics.pose().pushPose();
				guiGraphics.pose().translate(x + 23, y + 12 + i * 8, 0);
				guiGraphics.pose().scale(0.75F, 0.75F, 1F);
				guiGraphics.drawString(font, DuskConfigRow.fitLabel(font, smallLines.get(i), (int) (labelWidth / 0.75F)), 0, 0, 0xFF909090);
				guiGraphics.pose().popPose();
			}
		}

		boolean isMouseOverLabel = hovered && mouseX >= x + 20 && mouseX < x + 20 + labelWidth;
		Screen screen = Minecraft.getInstance().screen;
		if (isMouseOverLabel && screen != null && isLabelShortened(font, labelWidth)) {
			screen.setTooltipForNextRenderPass(getFullLabelLines());
		}

		int amountBoxRight = right;
		if (button != null) {
			button.setX(right - 24);
			button.setY(widgetY);
			button.render(guiGraphics, mouseX, mouseY, partialTick);
			amountBoxRight = right - 24;
		}

		int resetButtonRight = amountBoxRight;
		if (amountBox != null) {
			amountBox.setX(amountBoxRight - 4 - amountBox.getWidth());
			amountBox.setY(widgetY);
			amountBox.render(guiGraphics, mouseX, mouseY, partialTick);
			resetButtonRight = amountBox.getX();
		}

		if (resetButton != null) {
			resetButton.setX(resetButtonRight - 4 - resetButton.getWidth());
			resetButton.setY(widgetY);
			resetButton.render(guiGraphics, mouseX, mouseY, partialTick);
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
