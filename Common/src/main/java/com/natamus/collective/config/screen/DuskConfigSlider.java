package com.natamus.collective.config.screen;

import com.natamus.collective.config.DuskConfigEntry;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

public class DuskConfigSlider extends AbstractSliderButton {
	private final DuskConfigEntry entry;
	private final Runnable onChanged;

	public DuskConfigSlider(int x, int y, int width, int height, DuskConfigEntry entry, Runnable onChanged) {
		super(x, y, width, height, Component.empty(), entry.getSliderPosition());
		this.entry = entry;
		this.onChanged = onChanged;
		updateMessage();
	}

	public void moveToEntryValue() {
		this.value = entry.getSliderPosition();
		updateMessage();
	}

	@Override
	protected void updateMessage() {
		setMessage(Component.literal(entry.getSliderText()));
	}

	@Override
	protected void applyValue() {
		entry.setSliderPosition(this.value);
		onChanged.run();
	}
}
