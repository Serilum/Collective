package com.natamus.collective.functions;

import com.mojang.datafixers.util.Pair;
import com.natamus.collective.data.GlobalVariables;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

public class BlockPosFunctions {
	// START: GET functions
	public static List<BlockPos> getBlocksAround(BlockPos pos, boolean down) {
		List<BlockPos> around = new ArrayList<BlockPos>();
		around.add(pos.north());
		around.add(pos.east());
		around.add(pos.south());
		around.add(pos.west());
		around.add(pos.above());
		if (down) {
			around.add(pos.below());
		}
		return around;
	}

	// START: RECURSIVE GET BLOCKS
	private static final HashMap<BlockPos, Integer> blockSearchSteps = new HashMap<BlockPos, Integer>();

	public static List<BlockPos> getBlocksNextToEachOther(Level level, BlockPos startPos, List<Block> possibleBlocks) {
		return getBlocksNextToEachOther(level, startPos, possibleBlocks, 50);
	}
	public static List<BlockPos> getBlocksNextToEachOther(Level level, BlockPos startPos, List<Block> possibleBlocks, int maxDistance) {
		List<BlockPos> checkedBlocks = new ArrayList<BlockPos>();
		List<BlockPos> blocksAround = new ArrayList<BlockPos>();
		if (possibleBlocks.contains(level.getBlockState(startPos).getBlock())) {
			blocksAround.add(startPos);
			checkedBlocks.add(startPos);
		}

		blockSearchSteps.put(startPos.immutable(), 0);
		recursiveGetNextBlocks(level, startPos, startPos, possibleBlocks, blocksAround, checkedBlocks, maxDistance);
		return blocksAround;
	}
	private static void recursiveGetNextBlocks(Level level, BlockPos startPos, BlockPos pos, List<Block> possibleBlocks, List<BlockPos> blocksAround, List<BlockPos> checkedBlocks, int maxDistance) {
		int searchSteps = blockSearchSteps.get(startPos);
		if (searchSteps > 100) {
			return;
		}
		blockSearchSteps.put(startPos, searchSteps + 1);

		List<BlockPos> possibleBlocksAround = getBlocksAround(pos, true);
		for (BlockPos blockAround : possibleBlocksAround) {
			if (checkedBlocks.contains(blockAround)) {
				continue;
			}
			checkedBlocks.add(blockAround);

			if (possibleBlocks.contains(level.getBlockState(blockAround).getBlock())) {
				if (!blocksAround.contains(blockAround)) {
					blocksAround.add(blockAround);
					if (BlockPosFunctions.withinDistance(startPos, blockAround, maxDistance)) {
						recursiveGetNextBlocks(level, startPos, blockAround, possibleBlocks, blocksAround, checkedBlocks, maxDistance);
					}
				}
			}
		}
	}


	private static final HashMap<BlockPos, Integer> tagSearchSteps = new HashMap<BlockPos, Integer>();

	public static List<BlockPos> getBlocksNextToEachOtherTag(Level level, BlockPos startPos, List<TagKey<Block>> possibleBlockTags) {
		return getBlocksNextToEachOtherTag(level, startPos, possibleBlockTags, 50);
	}
	public static List<BlockPos> getBlocksNextToEachOtherTag(Level level, BlockPos startPos, List<TagKey<Block>> possibleBlockTags, int maxDistance) {
		List<BlockPos> checkedBlocks = new ArrayList<BlockPos>();
		List<BlockPos> blocksAround = new ArrayList<BlockPos>();

		BlockState startBlockState = level.getBlockState(startPos);
		for (TagKey<Block> blockTagKey : possibleBlockTags) {
			if (startBlockState.is(blockTagKey)) {
				blocksAround.add(startPos);
				checkedBlocks.add(startPos);
				break;
			}
		}

		tagSearchSteps.put(startPos.immutable(), 0);
		recursiveGetNextBlocksTag(level, startPos, startPos, possibleBlockTags, blocksAround, checkedBlocks, maxDistance);
		return blocksAround;
	}
	private static void recursiveGetNextBlocksTag(Level level, BlockPos startPos, BlockPos pos, List<TagKey<Block>> possibleBlockTags, List<BlockPos> blocksAround, List<BlockPos> checkedBlocks, int maxDistance) {
		int searchSteps = tagSearchSteps.get(startPos);
		if (searchSteps > 100) {
			return;
		}
		tagSearchSteps.put(startPos, searchSteps + 1);

		List<BlockPos> possibleBlocksAround = getBlocksAround(pos, true);
		for (BlockPos blockAround : possibleBlocksAround) {
			if (checkedBlocks.contains(blockAround)) {
				continue;
			}
			checkedBlocks.add(blockAround);

			BlockState blockAroundState = level.getBlockState(blockAround);
			for (TagKey<Block> blockTagKey : possibleBlockTags) {
				if (blockAroundState.is(blockTagKey)) {
					if (!blocksAround.contains(blockAround)) {
						blocksAround.add(blockAround);
						if (BlockPosFunctions.withinDistance(startPos, blockAround, maxDistance)) {
							recursiveGetNextBlocksTag(level, startPos, blockAround, possibleBlockTags, blocksAround, checkedBlocks, maxDistance);
						}
					}
					break;
				}
			}
		}
	}


	private static final HashMap<BlockPos, Integer> materialSearchSteps = new HashMap<BlockPos, Integer>();

	public static List<BlockPos> getBlocksNextToEachOtherMaterial(Level level, BlockPos startPos, List<MapColor> possibleMaterials) {
		return getBlocksNextToEachOtherMaterial(level, startPos, possibleMaterials, 50);
	}
	public static List<BlockPos> getBlocksNextToEachOtherMaterial(Level level, BlockPos startPos, List<MapColor> possibleMaterials, int maxDistance) {
		List<BlockPos> checkedBlocks = new ArrayList<BlockPos>();
		List<BlockPos> blocksAround = new ArrayList<BlockPos>();
		if (possibleMaterials.contains(level.getBlockState(startPos).getMapColor(level, startPos))) {
			blocksAround.add(startPos);
			checkedBlocks.add(startPos);
		}

		materialSearchSteps.put(startPos.immutable(), 0);
		recursiveGetNextBlocksMaterial(level, startPos, startPos, possibleMaterials, blocksAround, checkedBlocks, maxDistance);
		return blocksAround;
	}
	private static void recursiveGetNextBlocksMaterial(Level level, BlockPos startPos, BlockPos pos, List<MapColor> possibleMaterials, List<BlockPos> blocksAround, List<BlockPos> checkedBlocks, int maxDistance) {
		int searchSteps = materialSearchSteps.get(startPos);
		if (searchSteps > 100) {
			return;
		}
		materialSearchSteps.put(startPos, searchSteps + 1);

		List<BlockPos> possibleBlocksAround = getBlocksAround(pos, true);
		for (BlockPos blockAround : possibleBlocksAround) {
			if (checkedBlocks.contains(blockAround)) {
				continue;
			}
			checkedBlocks.add(blockAround);

			if (possibleMaterials.contains(level.getBlockState(blockAround).getMapColor(level, blockAround))) {
				if (!blocksAround.contains(blockAround)) {
					blocksAround.add(blockAround);
					if (BlockPosFunctions.withinDistance(startPos, blockAround, maxDistance)) {
						recursiveGetNextBlocksMaterial(level, startPos, blockAround, possibleMaterials, blocksAround, checkedBlocks, maxDistance);
					}
				}
			}
		}
	}
	// END RECURSIVE GET BLOCKS

	public static BlockPos getSurfaceBlockPos(ServerLevel serverLevel, int x, int z) {
		return getSurfaceBlockPos(serverLevel, x, z, false);
	}
	public static BlockPos getSurfaceBlockPos(ServerLevel serverLevel, int x, int z, boolean ignoreTrees) {
		int height = serverLevel.getHeight();
		int lowestY = serverLevel.getMinBuildHeight();

		BlockPos returnPos = new BlockPos(x, height-1, z);
		if (!WorldFunctions.isNether(serverLevel)) {
			BlockPos pos = new BlockPos(x, height, z);
			for (int y = height; y > lowestY; y--) {
				boolean continueCycle = false;

				BlockState blockState = serverLevel.getBlockState(pos);
				if (ignoreTrees) {
					Block block = blockState.getBlock();
					if (CompareBlockFunctions.isTreeLeaf(block) || CompareBlockFunctions.isTreeLog(block)) {
						continueCycle = true;
					}
				}

				if (!continueCycle) {
					MapColor material = blockState.getMapColor(serverLevel, pos);
					if (blockState.getLightBlock(serverLevel, pos) >= 15 || GlobalVariables.surfacematerials.contains(material)) {
						returnPos = pos.above().immutable();
						break;
					}
				}

				pos = pos.below();
			}
		}
		else {
			int maxHeight = 128;
			BlockPos pos = new BlockPos(x, lowestY, z);
			for (int y = lowestY; y < maxHeight; y++) {
				BlockState blockState = serverLevel.getBlockState(pos);
				if (blockState.getBlock().equals(Blocks.AIR)) {
					BlockState upState = serverLevel.getBlockState(pos.above());
					if (upState.getBlock().equals(Blocks.AIR)) {
						returnPos = pos.immutable();
						break;
					}
				}

				pos = pos.above();
			}
		}

		return returnPos;
	}

	public static BlockPos getCenterNearbyVillage(ServerLevel serverLevel) {
		return getNearbyVillage(serverLevel, new BlockPos(0, 0, 0));
	}
	public static BlockPos getNearbyVillage(ServerLevel serverLevel, BlockPos nearPos) {
		return getNearbyVillage(serverLevel, nearPos, "#minecraft:village");
	}
	public static BlockPos getNearbyVillage(ServerLevel serverLevel, BlockPos nearPos, String villageTag) {
		if (!serverLevel.getServer().getWorldData().worldGenOptions().generateStructures()) {
			return null;
		}

		HolderSet<Structure> villageStructures = getStructureHolderSet(serverLevel, villageTag);
		if (villageStructures == null) {
			return null;
		}

		return getSurfacePosOfNearestStructure(serverLevel, villageStructures, nearPos, Long.MAX_VALUE);
	}

	public static BlockPos getNearbyVillageInSameBiome(ServerLevel serverLevel, BlockPos nearPos) {
		return getNearbyVillageInSameBiome(serverLevel, nearPos, "#minecraft:village");
	}
	public static BlockPos getNearbyVillageInSameBiome(ServerLevel serverLevel, BlockPos nearPos, String villageTag) {
		if (!serverLevel.getServer().getWorldData().worldGenOptions().generateStructures()) {
			return null;
		}

		HolderSet<Structure> villageStructures = getStructureHolderSet(serverLevel, villageTag);
		if (villageStructures == null) {
			return null;
		}

		Holder<Biome> biome = serverLevel.getBiome(nearPos);
		List<Holder<Structure>> villagesInBiome = new ArrayList<>();
		for (Holder<Structure> village : villageStructures) {
			if (village.value().biomes().contains(biome)) {
				villagesInBiome.add(village);
			}
		}

		if (villagesInBiome.isEmpty()) {
			return null;
		}

		return getSurfacePosOfNearestStructure(serverLevel, HolderSet.direct(villagesInBiome), nearPos, Long.MAX_VALUE);
	}

	private static BlockPos getSurfacePosOfNearestStructure(ServerLevel serverLevel, HolderSet<Structure> structures, BlockPos nearPos, long searchDeadline) {
		StructureStart nearestStructureStart = getNearestStructureStart(serverLevel, structures, nearPos, 100, searchDeadline);
		if (nearestStructureStart == null) {
			return null;
		}

		BlockPos structureCenter = getStructureStartCenter(nearestStructureStart);
		return getSurfaceBlockPos(serverLevel, structureCenter.getX(), structureCenter.getZ());
	}

	public static StructureStart getNearestStructureStart(ServerLevel serverLevel, HolderSet<Structure> structures, BlockPos nearPos, int maxSearchRadius, long searchDeadline) {
		ChunkGeneratorStructureState generatorState = serverLevel.getChunkSource().getGeneratorState();
		Map<StructurePlacement, Set<Holder<Structure>>> structuresPerPlacement = new HashMap<>();
		for (Holder<Structure> structure : structures) {
			for (StructurePlacement placement : generatorState.getPlacementsForStructure(structure)) {
				structuresPerPlacement.computeIfAbsent(placement, ignored -> new HashSet<>()).add(structure);
			}
		}

		StructureStart nearestStructureStart = null;
		for (Map.Entry<StructurePlacement, Set<Holder<Structure>>> entry : structuresPerPlacement.entrySet()) {
			if (entry.getKey() instanceof ConcentricRingsStructurePlacement concentricPlacement) {
				StructureStart concentricStructureStart = getNearestConcentricStructureStart(serverLevel, entry.getValue(), concentricPlacement, nearPos, searchDeadline);
				nearestStructureStart = getCloserStructureStart(nearPos, nearestStructureStart, concentricStructureStart);
			}
		}

		int chunkOriginX = SectionPos.blockToSectionCoord(nearPos.getX());
		int chunkOriginZ = SectionPos.blockToSectionCoord(nearPos.getZ());
		long levelSeed = generatorState.getLevelSeed();

		for (int radius = 0; radius <= maxSearchRadius; radius++) {
			if (System.currentTimeMillis() > searchDeadline) {
				break;
			}

			boolean foundInRing = false;
			for (Map.Entry<StructurePlacement, Set<Holder<Structure>>> entry : structuresPerPlacement.entrySet()) {
				if (!(entry.getKey() instanceof RandomSpreadStructurePlacement randomSpreadPlacement)) {
					continue;
				}

				StructureStart ringStructureStart = getStructureStartInRing(serverLevel, entry.getValue(), randomSpreadPlacement, chunkOriginX, chunkOriginZ, radius, levelSeed);
				if (ringStructureStart != null) {
					foundInRing = true;
					nearestStructureStart = getCloserStructureStart(nearPos, nearestStructureStart, ringStructureStart);
				}
			}

			if (foundInRing) {
				break;
			}
		}

		return nearestStructureStart;
	}

	private static StructureStart getNearestConcentricStructureStart(ServerLevel serverLevel, Set<Holder<Structure>> structures, ConcentricRingsStructurePlacement placement, BlockPos nearPos, long searchDeadline) {
		List<ChunkPos> ringPositions = serverLevel.getChunkSource().getGeneratorState().getRingPositionsFor(placement);
		if (ringPositions == null) {
			return null;
		}

		StructureStart nearestStructureStart = null;
		long nearestDistanceSqr = Long.MAX_VALUE;

		for (ChunkPos ringPosition : ringPositions) {
			if (System.currentTimeMillis() > searchDeadline) {
				break;
			}

			long distanceSqr = getHorizontalDistanceSqr(nearPos, placement.getLocatePos(ringPosition));
			if (distanceSqr >= nearestDistanceSqr) {
				continue;
			}

			StructureStart structureStart = getStructureStartAt(serverLevel, structures, placement, ringPosition);
			if (structureStart != null) {
				nearestStructureStart = structureStart;
				nearestDistanceSqr = distanceSqr;
			}
		}

		return nearestStructureStart;
	}

	private static StructureStart getStructureStartInRing(ServerLevel serverLevel, Set<Holder<Structure>> structures, RandomSpreadStructurePlacement placement, int chunkOriginX, int chunkOriginZ, int radius, long levelSeed) {
		int spacing = placement.spacing();
		for (int x = -radius; x <= radius; x++) {
			boolean onRingEdgeX = x == -radius || x == radius;
			for (int z = -radius; z <= radius; z++) {
				boolean onRingEdgeZ = z == -radius || z == radius;
				if (!onRingEdgeX && !onRingEdgeZ) {
					continue;
				}

				ChunkPos potentialChunk = placement.getPotentialStructureChunk(levelSeed, chunkOriginX + spacing * x, chunkOriginZ + spacing * z);
				StructureStart structureStart = getStructureStartAt(serverLevel, structures, placement, potentialChunk);
				if (structureStart != null) {
					return structureStart;
				}
			}
		}

		return null;
	}

	private static StructureStart getStructureStartAt(ServerLevel serverLevel, Set<Holder<Structure>> structures, StructurePlacement placement, ChunkPos chunkPos) {
		StructureManager structureManager = serverLevel.structureManager();
		for (Holder<Structure> structure : structures) {
			if (structureManager.checkStructurePresence(chunkPos, structure.value(), placement, false) == StructureCheckResult.START_NOT_PRESENT) {
				continue;
			}

			ChunkAccess chunk = serverLevel.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.STRUCTURE_STARTS);
			StructureStart structureStart = structureManager.getStartForStructure(SectionPos.bottomOf(chunk), structure.value(), chunk);
			if (structureStart != null && structureStart.isValid()) {
				return structureStart;
			}
		}

		return null;
	}

	private static StructureStart getCloserStructureStart(BlockPos nearPos, StructureStart currentStructureStart, StructureStart otherStructureStart) {
		if (otherStructureStart == null) {
			return currentStructureStart;
		}
		if (currentStructureStart == null) {
			return otherStructureStart;
		}

		if (getHorizontalDistanceSqr(nearPos, getStructureStartCenter(otherStructureStart)) < getHorizontalDistanceSqr(nearPos, getStructureStartCenter(currentStructureStart))) {
			return otherStructureStart;
		}
		return currentStructureStart;
	}

	private static long getHorizontalDistanceSqr(BlockPos firstPos, BlockPos secondPos) {
		long distanceX = firstPos.getX() - secondPos.getX();
		long distanceZ = firstPos.getZ() - secondPos.getZ();
		return distanceX * distanceX + distanceZ * distanceZ;
	}

	public static BlockPos getStructureStartCenter(StructureStart structureStart) {
		return structureStart.getPieces().get(0).getBoundingBox().getCenter();
	}

	public static HolderSet<Structure> getStructureHolderSet(ServerLevel serverLevel, String structure) {
		String strippedStructure = structure.strip();
		ResourceLocation structureIdentifier = ResourceLocation.tryParse(strippedStructure.replace("#", ""));
		if (structureIdentifier == null) {
			return null;
		}

		Registry<Structure> structureRegistry = serverLevel.registryAccess().registryOrThrow(Registries.STRUCTURE);
		if (strippedStructure.startsWith("#")) {
			Optional<HolderSet.Named<Structure>> optionalStructureTag = structureRegistry.getTag(TagKey.create(Registries.STRUCTURE, structureIdentifier));
			if (optionalStructureTag.isPresent()) {
				return optionalStructureTag.get();
			}
			return null;
		}

		Optional<Holder.Reference<Structure>> optionalStructure = structureRegistry.getHolder(ResourceKey.create(Registries.STRUCTURE, structureIdentifier));
		if (optionalStructure.isPresent()) {
			return HolderSet.direct(optionalStructure.get());
		}
		return null;
	}

	public static BlockPos getCenterNearbyBiome(ServerLevel serverLevel, String biome) {
		return getCenterNearbyBiome(serverLevel, biome, 6400, 16, false);
	}
	public static BlockPos getCenterNearbyBiome(ServerLevel serverLevel, String biome, int searchRadius, int minimumDistanceFromBiomeEdge, boolean preferLand) {
		return getNearbyBiome(serverLevel, new BlockPos(0, 0, 0), biome, searchRadius, minimumDistanceFromBiomeEdge, preferLand);
	}
	public static BlockPos getNearbyBiome(ServerLevel serverLevel, BlockPos nearPos, String biome) {
		return getNearbyBiome(serverLevel, nearPos, biome, 6400, 16, false);
	}
	public static BlockPos getNearbyBiome(ServerLevel serverLevel, BlockPos nearPos, String biome, int searchRadius, int minimumDistanceFromBiomeEdge, boolean preferLand) {
		Predicate<Holder<Biome>> biomePredicate = getBiomePredicate(biome);
		if (biomePredicate == null) {
			return null;
		}

		ServerChunkCache chunkSource = serverLevel.getChunkSource();
		ChunkGenerator chunkGenerator = chunkSource.getGenerator();
		BiomeSource biomeSource = chunkGenerator.getBiomeSource();
		if (!canBiomeSourceGenerate(biomeSource, biomePredicate)) {
			return null;
		}

		generateChunkSoModdedBiomeSourcesKnowTheSeed(serverLevel, nearPos);

		RandomState randomState = chunkSource.randomState();
		Climate.Sampler climateSampler = randomState.sampler();

		BlockPos firstColumnWithBiome = null;
		BlockPos firstLandColumnNearEdge = null;
		BlockPos firstWaterColumnAwayFromEdge = null;
		BlockPos firstWaterColumnNearEdge = null;
		BlockPos firstCaveFloorNearEdge = null;
		int surfaceChecks = 0;

		for (BlockPos.MutableBlockPos sampleColumn : BlockPos.spiralAround(BlockPos.ZERO, searchRadius / 32, Direction.EAST, Direction.SOUTH)) {
			int x = nearPos.getX() + sampleColumn.getX() * 32;
			int z = nearPos.getZ() + sampleColumn.getZ() * 32;
			if (!isBiomeInColumn(serverLevel, biomeSource, climateSampler, biomePredicate, x, z)) {
				continue;
			}

			surfaceChecks += 1;
			if (surfaceChecks > 512) {
				break;
			}

			int surfaceY = getStandingY(serverLevel, chunkGenerator, randomState, x, z);
			if (surfaceY <= serverLevel.getMinBuildHeight()) {
				continue;
			}

			if (firstColumnWithBiome == null) {
				firstColumnWithBiome = new BlockPos(x, surfaceY, z);
			}

			if (isBiomeAt(biomeSource, climateSampler, biomePredicate, x, surfaceY, z)) {
				boolean isAwayFromEdge = isBiomeAround(biomeSource, climateSampler, biomePredicate, x, surfaceY, z, minimumDistanceFromBiomeEdge);
				boolean isOnLand = !preferLand || isLandColumn(serverLevel, chunkGenerator, randomState, x, surfaceY, z);
				if (isAwayFromEdge && isOnLand) {
					BlockPos standingPos = getStandingBlockPos(serverLevel, x, surfaceY, z);
					if (standingPos != null) {
						return standingPos;
					}
					continue;
				}

				BlockPos column = new BlockPos(x, surfaceY, z);
				if (isOnLand && firstLandColumnNearEdge == null) {
					firstLandColumnNearEdge = column;
				}
				else if (!isOnLand && isAwayFromEdge && firstWaterColumnAwayFromEdge == null) {
					firstWaterColumnAwayFromEdge = column;
				}
				else if (!isOnLand && !isAwayFromEdge && firstWaterColumnNearEdge == null) {
					firstWaterColumnNearEdge = column;
				}
				continue;
			}

			NoiseColumn noiseColumn = chunkGenerator.getBaseColumn(x, z, serverLevel, randomState);
			BlockPos caveFloorAwayFromEdge = getCaveFloorInBiome(serverLevel, noiseColumn, biomeSource, climateSampler, biomePredicate, new BlockPos(x, surfaceY, z), minimumDistanceFromBiomeEdge);
			if (caveFloorAwayFromEdge != null) {
				BlockPos standingPos = getStandingBlockPosNear(serverLevel, caveFloorAwayFromEdge);
				if (standingPos != null) {
					return standingPos;
				}
				continue;
			}

			if (firstCaveFloorNearEdge == null) {
				firstCaveFloorNearEdge = getCaveFloorInBiome(serverLevel, noiseColumn, biomeSource, climateSampler, biomePredicate, new BlockPos(x, surfaceY, z), 0);
			}
		}

		BlockPos bestSurfaceColumn = getFirstFoundColumn(firstLandColumnNearEdge, firstWaterColumnAwayFromEdge, firstWaterColumnNearEdge);
		if (bestSurfaceColumn != null) {
			return getStandingBlockPos(serverLevel, bestSurfaceColumn.getX(), bestSurfaceColumn.getY(), bestSurfaceColumn.getZ());
		}

		if (firstCaveFloorNearEdge != null) {
			BlockPos standingPos = getStandingBlockPosNear(serverLevel, firstCaveFloorNearEdge);
			if (standingPos != null) {
				return standingPos;
			}
		}

		if (firstColumnWithBiome == null) {
			return null;
		}

		return getStandingBlockPos(serverLevel, firstColumnWithBiome.getX(), firstColumnWithBiome.getY(), firstColumnWithBiome.getZ());
	}

	private static void generateChunkSoModdedBiomeSourcesKnowTheSeed(ServerLevel serverLevel, BlockPos pos) {
		serverLevel.getChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), ChunkStatus.STRUCTURE_STARTS);
	}

	private static BlockPos getCaveFloorInBiome(ServerLevel serverLevel, NoiseColumn noiseColumn, BiomeSource biomeSource, Climate.Sampler climateSampler, Predicate<Holder<Biome>> biomePredicate, BlockPos surfacePos, int edgeDistance) {
		for (int y = surfacePos.getY() - 1; y > serverLevel.getMinBuildHeight(); y--) {
			if (!isStandingSpot(noiseColumn.getBlock(y - 1), noiseColumn.getBlock(y), noiseColumn.getBlock(y + 1))) {
				continue;
			}

			if (isBiomeAt(biomeSource, climateSampler, biomePredicate, surfacePos.getX(), y, surfacePos.getZ()) && isBiomeAround(biomeSource, climateSampler, biomePredicate, surfacePos.getX(), y, surfacePos.getZ(), edgeDistance)) {
				return surfacePos.atY(y);
			}
		}

		return null;
	}

	private static int getStandingY(ServerLevel serverLevel, ChunkGenerator chunkGenerator, RandomState randomState, int x, int z) {
		if (serverLevel.dimensionType().hasCeiling()) {
			return getCaveFloorY(serverLevel, chunkGenerator, randomState, x, z);
		}
		return chunkGenerator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, serverLevel, randomState);
	}

	private static int getCaveFloorY(ServerLevel serverLevel, ChunkGenerator chunkGenerator, RandomState randomState, int x, int z) {
		NoiseColumn noiseColumn = chunkGenerator.getBaseColumn(x, z, serverLevel, randomState);
		int ceilingY = serverLevel.getMinBuildHeight() + serverLevel.dimensionType().logicalHeight() - 1;

		for (int y = ceilingY - 1; y > serverLevel.getMinBuildHeight(); y--) {
			if (isStandingSpot(noiseColumn.getBlock(y - 1), noiseColumn.getBlock(y), noiseColumn.getBlock(y + 1))) {
				return y;
			}
		}

		return serverLevel.getMinBuildHeight();
	}

	private static boolean isStandingSpot(BlockState floorState, BlockState feetState, BlockState headState) {
		return feetState.isAir() && headState.isAir() && !floorState.isAir() && floorState.getFluidState().isEmpty();
	}

	private static BlockPos getStandingBlockPos(ServerLevel serverLevel, int x, int standingY, int z) {
		if (!serverLevel.dimensionType().hasCeiling()) {
			return getSurfaceBlockPos(serverLevel, x, z);
		}

		return getStandingBlockPosNear(serverLevel, new BlockPos(x, standingY, z));
	}

	private static BlockPos getStandingBlockPosNear(ServerLevel serverLevel, BlockPos noisePos) {
		if (isStandingSpot(serverLevel, noisePos)) {
			return noisePos;
		}

		for (int distance = 1; distance <= 8; distance++) {
			BlockPos abovePos = noisePos.above(distance);
			if (isStandingSpot(serverLevel, abovePos)) {
				return abovePos;
			}

			BlockPos belowPos = noisePos.below(distance);
			if (isStandingSpot(serverLevel, belowPos)) {
				return belowPos;
			}
		}

		return null;
	}

	private static boolean isStandingSpot(ServerLevel serverLevel, BlockPos pos) {
		BlockPos floorPos = pos.below();
		BlockState floorState = serverLevel.getBlockState(floorPos);
		BlockState feetState = serverLevel.getBlockState(pos);
		BlockState headState = serverLevel.getBlockState(pos.above());
		if (!isStandingSpot(floorState, feetState, headState)) {
			return false;
		}
		return floorState.isFaceSturdy(serverLevel, floorPos, Direction.UP);
	}

	private static boolean isLandColumn(ServerLevel serverLevel, ChunkGenerator chunkGenerator, RandomState randomState, int x, int surfaceY, int z) {
		return chunkGenerator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, serverLevel, randomState) >= surfaceY;
	}

	private static BlockPos getFirstFoundColumn(BlockPos... columnsInOrderOfPreference) {
		for (BlockPos column : columnsInOrderOfPreference) {
			if (column != null) {
				return column;
			}
		}
		return null;
	}

	private static Predicate<Holder<Biome>> getBiomePredicate(String biome) {
		String strippedBiome = biome.strip();
		ResourceLocation biomeIdentifier = ResourceLocation.tryParse(strippedBiome.replace("#", ""));
		if (biomeIdentifier == null) {
			return null;
		}

		if (strippedBiome.startsWith("#")) {
			TagKey<Biome> biomeTag = TagKey.create(Registries.BIOME, biomeIdentifier);
			return biomeHolder -> biomeHolder.is(biomeTag);
		}

		ResourceKey<Biome> biomeKey = ResourceKey.create(Registries.BIOME, biomeIdentifier);
		return biomeHolder -> biomeHolder.is(biomeKey);
	}

	private static boolean canBiomeSourceGenerate(BiomeSource biomeSource, Predicate<Holder<Biome>> biomePredicate) {
		for (Holder<Biome> possibleBiome : biomeSource.possibleBiomes()) {
			if (biomePredicate.test(possibleBiome)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isBiomeInColumn(ServerLevel serverLevel, BiomeSource biomeSource, Climate.Sampler climateSampler, Predicate<Holder<Biome>> biomePredicate, int x, int z) {
		for (int y = serverLevel.getMinBuildHeight(); y < serverLevel.getMaxBuildHeight(); y += 64) {
			if (isBiomeAt(biomeSource, climateSampler, biomePredicate, x, y, z)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isBiomeAround(BiomeSource biomeSource, Climate.Sampler climateSampler, Predicate<Holder<Biome>> biomePredicate, int x, int y, int z, int distance) {
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			int aroundX = x + direction.getStepX() * distance;
			int aroundZ = z + direction.getStepZ() * distance;
			if (!isBiomeAt(biomeSource, climateSampler, biomePredicate, aroundX, y, aroundZ)) {
				return false;
			}
		}
		return true;
	}

	private static boolean isBiomeAt(BiomeSource biomeSource, Climate.Sampler climateSampler, Predicate<Holder<Biome>> biomePredicate, int x, int y, int z) {
		return biomePredicate.test(biomeSource.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), climateSampler));
	}

	public static BlockPos getCenterNearbyStructure(ServerLevel serverLevel, HolderSet<Structure> structure) {
		return getNearbyStructure(serverLevel, structure, new BlockPos(0, 0, 0));
	}
	public static BlockPos getNearbyStructure(ServerLevel serverLevel, HolderSet<Structure> structure, BlockPos nearPos) {
		return getNearbyStructure(serverLevel, structure, nearPos, 9999);
	}
	public static BlockPos getNearbyStructure(ServerLevel serverLevel, HolderSet<Structure> structure, BlockPos nearPos, int radius) {
		Pair<BlockPos, Holder<Structure>> pair = serverLevel.getChunkSource().getGenerator().findNearestMapStructure(serverLevel, structure, nearPos, radius, false);
		if (pair == null) {
			return null;
		}

		BlockPos villagePos = pair.getFirst();
		if (villagePos == null) {
			return null;
		}

		BlockPos spawnPos = null;
		for (int y = serverLevel.getMaxBuildHeight()-1; y >= serverLevel.getMinBuildHeight(); y--) {
			BlockPos checkPos = new BlockPos(villagePos.getX(), y, villagePos.getZ());
			if (serverLevel.getBlockState(checkPos).isAir()) {
				continue;
			}
			spawnPos = checkPos.above().immutable();
			break;
		}

		return spawnPos;
	}

	public static BlockPos getBlockPlayerIsLookingAt(Level level, Player player, boolean stopOnLiquid) {
		HitResult rayTraceResult = RayTraceFunctions.rayTrace(level, player, stopOnLiquid);
		double posX = rayTraceResult.getLocation().x;
		double posY = Math.floor(rayTraceResult.getLocation().y);
		double posZ = rayTraceResult.getLocation().z;

		return BlockPos.containing(posX, posY, posZ);
	}

	public static BlockPos getRandomCoordinatesInNearestUngeneratedChunk(ServerLevel serverLevel, BlockPos aroundPosition) {
		List<String> regionList = new ArrayList<String>();

		try {
			File regionFolder = new File(WorldFunctions.getWorldPath(serverLevel) + File.separator + "region");
			File[] listOfRegionFiles = regionFolder.listFiles();

			for (File regionFile : listOfRegionFiles) {
				if (regionFile.isFile()) {
					regionList.add(regionFile.getName().replaceAll("r.", "").replaceAll(".mca", ""));
				}
			}
		}
		catch(NullPointerException ignored) {
			return null;
		}

		ChunkPos chunkPos = serverLevel.getChunkAt(aroundPosition).getPos();
		int curRegionX = chunkPos.getRegionX();
		int curRegionZ = chunkPos.getRegionZ();

		int currentRange = 1;
		int loops = 0;

		String closestUngeneratedRegionString = "";
		while (closestUngeneratedRegionString.equals("")) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					int regionX = curRegionX + (x*currentRange);
					int regionZ = curRegionZ + (z*currentRange);

					String regionString = regionX + "." + regionZ;
					if (!regionList.contains(regionString)) {
						closestUngeneratedRegionString = regionString;
						break;
					}
				}
				if (!closestUngeneratedRegionString.equals("")) {
					break;
				}
			}

			currentRange += 1;
			loops += 1;

			if (loops > 50) {
				return null;
			}
		}

		int outputRegionX, outputRegionZ;

		String[] regionSplit = closestUngeneratedRegionString.split("\\.");
		try {
			outputRegionX = Integer.parseInt(regionSplit[0]);
			outputRegionZ = Integer.parseInt(regionSplit[1]);
		}
		catch (NumberFormatException ignored) {
			return null;
		}

		int minXRange = (outputRegionX * 512) - 256;
		int maxXRange = (outputRegionX * 512) + 256;
		int minZRange = (outputRegionZ * 512) - 256;
		int maxZRange = (outputRegionZ * 512) + 256;

		int randomXCoord = ThreadLocalRandom.current().nextInt(minXRange, maxXRange + 1);
		int randomZCoord = ThreadLocalRandom.current().nextInt(minZRange, maxZRange + 1);
		int randomYCoord = BlockPosFunctions.getSurfaceBlockPos(serverLevel, randomXCoord, randomZCoord).getY();

		return new BlockPos(randomXCoord, randomYCoord, randomZCoord);
	}
	// END: GET functions


	// START: CHECK functions
	public static Boolean isOnSurface(Level level, BlockPos pos) {
		return level.canSeeSky(pos);
	}
	public static Boolean isOnSurface(Level level, Vec3 vecPos) {
		return isOnSurface(level, BlockPos.containing(vecPos.x, vecPos.y, vecPos.z));
	}


	public static Boolean withinDistance(BlockPos start, BlockPos end, int distance) {
		return withinDistance(start, end, (double) distance);
	}
	public static Boolean withinDistance(BlockPos start, BlockPos end, double distance) {
		return start.closerThan(end, distance);
	}
	public static Boolean withinDistance(Entity entity, BlockPos pos, double distance) {
		return getDistance(entity, pos) < distance;
	}

	public static double getDistance(Entity entity, BlockPos pos) {
		// Sable corrects Entity.distanceToSqr for blocks on its ships.
		return Math.sqrt(entity.distanceToSqr(Vec3.atCenterOf(pos)));
	}
	// END: CHECK functions

	public static BlockPos getBlockPosFromHitResult(HitResult hitResult) {
		Vec3 vec = hitResult.getLocation();
		return BlockPos.containing(vec.x, vec.y, vec.z);
	}
}