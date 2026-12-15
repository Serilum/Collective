package com.serilum.collective.fabric.callbacks;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.item.ItemStack;

public class CollectiveFurnaceEvents {
	private CollectiveFurnaceEvents() { }
	 
	public static final Event<Calculate_Furnace_Burn_Time> CALCULATE_FURNACE_BURN_TIME = EventFactory.createArrayBacked(Calculate_Furnace_Burn_Time.class, callbacks -> (itemStack, burnTime) -> {
		for (Calculate_Furnace_Burn_Time callback : callbacks) {
			int newBurnTime = callback.getFurnaceBurnTime(itemStack, burnTime);
			if (burnTime != newBurnTime) {
				return newBurnTime;
			}
		}
        
		return burnTime;
	});
    
	@FunctionalInterface
	public interface Calculate_Furnace_Burn_Time {
		 int getFurnaceBurnTime(ItemStack itemStack, int burnTime);
	}
}
