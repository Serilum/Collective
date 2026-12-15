package com.natamus.collective.functions;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class RayTraceFunctions {
	public static HitResult rayTrace(Level level, Player player, boolean stopOnLiquid) {
		Fluid fluidMode;
		if (stopOnLiquid) {
			fluidMode = Fluid.ANY;
		}
		else {
			fluidMode = Fluid.NONE;
		}
			
		float pitch = player.getXRot();
		float yaw = player.getYRot();
		Vec3 eyePosition = player.getEyePosition(1.0F);
		float yawCos = Mth.cos(-yaw * ((float)Math.PI / 180F) - (float)Math.PI);
		float yawSin = Mth.sin(-yaw * ((float)Math.PI / 180F) - (float)Math.PI);
		float horizontalScale = -Mth.cos(-pitch * ((float)Math.PI / 180F));
		float directionY = Mth.sin(-pitch * ((float)Math.PI / 180F));
		float directionX = yawSin * horizontalScale;
		float directionZ = yawCos * horizontalScale;
		double reach = 8192;
		Vec3 endPosition = eyePosition.add((double)directionX * reach, (double)directionY * reach, (double)directionZ * reach);
		return level.clip(new ClipContext(eyePosition, endPosition, ClipContext.Block.OUTLINE, fluidMode, player));
	}
}
