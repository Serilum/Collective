package com.natamus.collective.schematic;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class ParseSchematicFile {
	public static ParsedSchematicObject getParsedSchematicObject(InputStream schematicInputStream, Level level, BlockPos centerPos, int extraYOffset, boolean skipAir) {
		return getParsedSchematicObject(schematicInputStream, level, centerPos, extraYOffset, skipAir, true);
	}
	public static @Nullable ParsedSchematicObject getParsedSchematicObject(InputStream schematicInputStream, Level level, BlockPos centerPos, int extraYOffset, boolean skipAir, boolean automaticCenter) {
		Schematic schematic = new Schematic(schematicInputStream, level);
		if (!schematic.wasParsedCorrectly()) {
			return null;
		}

		int maxBuildHeight = level.getMaxY();
		int length = schematic.getLength();
		int width = schematic.getWidth();
		int height = schematic.getHeight();

		int xOffset = schematic.getOffsetX();
		int yOffset = centerPos.getY() + extraYOffset;
		int zOffset = schematic.getOffsetZ();
		if (automaticCenter) {
			xOffset = -(width/2);

			if (yOffset + height > maxBuildHeight) {
				yOffset = maxBuildHeight - height;
			}

			zOffset = -(length/2);
		}
		else {
			yOffset += schematic.getOffsetY();
		}

		List<Pair<BlockPos, BlockState>> blocks = new ArrayList<>();
		for (SchematicBlockObject blockObject : schematic.getBlocks()) {
			if (blockObject == null) {
				continue;
			}

			BlockState blockState = blockObject.getState();
			if (skipAir && blockState.getBlock().equals(Blocks.AIR)) {
				continue;
			}

			blocks.add(new Pair<>(blockObject.getPosition().offset(centerPos.getX() + xOffset, yOffset, centerPos.getZ() + zOffset).immutable(), blockState));
		}

		List<Pair<BlockPos, Entity>> entities = new ArrayList<>();
		for (Pair<BlockPos, CompoundTag> rawEntityPair : schematic.getEntityRelativePosPairs()) {
			CompoundTag entityCompound = rawEntityPair.getSecond();
			BlockPos actualEntityPosition = rawEntityPair.getFirst().offset(centerPos.getX() + xOffset, yOffset, centerPos.getZ() + zOffset).immutable();
			Vec3 actualEntityExactPosition = SchematicFunctions.getPosition(entityCompound.getListOrEmpty("Pos")).add(centerPos.getX() + xOffset, yOffset, centerPos.getZ() + zOffset);

			Entity newEntity = EntityType.loadEntityRecursive(entityCompound, level, new EntitySpawnRequest(EntitySpawnReason.STRUCTURE, true), entity -> {
				entity.setPos(actualEntityExactPosition);
				return entity;
			});
			if (newEntity != null) {
				entities.add(new Pair<>(actualEntityPosition, newEntity));
			}
		}

		List<BlockPos> blockEntityPositions = new ArrayList<>();
		for (CompoundTag blockEntityCompoundTag : schematic.getBlockEntities()) {
			blockEntityPositions.add(schematic.getBlockPosFromCompoundTag(blockEntityCompoundTag).offset(centerPos.getX() + xOffset, yOffset, centerPos.getZ() + zOffset));
		}

		return new ParsedSchematicObject(schematic, blocks, entities, blockEntityPositions, "Parsed successfully.", true);
	}
}
