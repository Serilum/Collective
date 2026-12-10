package com.serilum.collective.forge.mixin;

import net.minecraft.core.MappedRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = MappedRegistry.class, priority = 1001)
public interface MappedRegistryAccessor {
	@Accessor("frozen")
	boolean collective$isFrozen();
}
