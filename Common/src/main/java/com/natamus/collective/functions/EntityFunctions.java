package com.natamus.collective.functions;

import com.natamus.collective.data.GlobalVariables;
import com.natamus.collective.util.CollectiveReference;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.*;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

public class EntityFunctions {
	// START: CHECK functions
	public static Boolean isHorse(Entity entity) {
		return entity instanceof AbstractHorse;
	}

	public static boolean isModdedVillager(String entityString) {
		String type = entityString.split("\\[")[0];

		for (String moddedVillager : GlobalVariables.moddedVillagers) {
			if (type.equalsIgnoreCase(moddedVillager)) {
				return true;
			}
		}
		return false;
	}
	public static boolean isModdedVillager(Entity entity) {
		if (entity instanceof AbstractVillager || entity instanceof Merchant) {
			return true;
		}

		ResourceLocation resourceLocation = EntityType.getKey(entity.getType());
		if (resourceLocation != null && GlobalVariables.moddedVillagerIds.contains(resourceLocation.toString())) {
			return true;
		}

		String entityString = getEntityString(entity);
		return isModdedVillager(entityString);
	}

	public static boolean isMilkable(Entity entity) {
		if (entity instanceof Sheep || entity instanceof Llama || entity instanceof Pig || entity instanceof Donkey || entity instanceof Horse || entity instanceof Mule) {
			if (!(entity instanceof Animal)) {
				return false;
			}

			Animal animal = (Animal)entity;
			return !animal.isBaby();
		}
		return false;
	}
	// END: CHECK functions


	// START: GET functions
	public static String getEntityString(Entity entity) {
		String entityString = "";

		ResourceLocation resourceLocation = EntityType.getKey(entity.getType());
		if (resourceLocation != null && resourceLocation.getPath() != null) {
			entityString = resourceLocation.toString();
			if (entityString.contains(":")) {
				entityString = entityString.split(":")[1];
			}

			entityString = StringFunctions.capitalizeEveryWord(entityString.replace("_", " ")).replace(" ", "").replace("Entity", "");
		}

		return entityString;
	}

	public static String getReadableEntityString(Entity entity) {
		String entityTypeId = getEntityTypeId(entity.level(), entity.getType());
		String entityTypePath = entityTypeId.substring(entityTypeId.indexOf(":") + 1);
		String readableName = StringFunctions.capitalizeEveryWord(entityTypePath.replace("_", " "));

		return readableName.replace("Entity", "").strip();
	}

	public static String getEntityTypeId(Level level, EntityType<?> entityType) {
		return level.registryAccess().registryOrThrow(Registries.ENTITY_TYPE).getKey(entityType).toString();
	}
	// END: GET functions


	// Do functions
	public static void nameEntity(Entity entity, String name) {
		if (!name.equals("")) {
			entity.setCustomName(Component.literal(name));
		}
	}

	public static void addPotionEffect(Entity entity, MobEffect effect, Integer milliseconds) {
		addPotionEffect(entity, entity.level().registryAccess().registryOrThrow(Registries.MOB_EFFECT).wrapAsHolder(effect), milliseconds);
	}
	public static void addPotionEffect(Entity entity, Holder<MobEffect> mobEffectHolder, Integer milliseconds) {
		MobEffectInstance effectInstance = new MobEffectInstance(mobEffectHolder, milliseconds/50);
		LivingEntity livingEntity = (LivingEntity)entity;
		livingEntity.addEffect(effectInstance);
	}
	public static void removePotionEffect(Entity entity, MobEffect effect) {
		removePotionEffect(entity, entity.level().registryAccess().registryOrThrow(Registries.MOB_EFFECT).wrapAsHolder(effect));
	}
	public static void removePotionEffect(Entity entity, Holder<MobEffect> mobEffectHolder) {
		LivingEntity livingEntity = (LivingEntity)entity;
		livingEntity.removeEffect(mobEffectHolder);
	}

	public static void chargeEntity(Entity entity) {
		if (entity instanceof Creeper) {
			entity.getEntityData().set(Creeper.DATA_IS_POWERED, true);
		}
		else if (entity instanceof MushroomCow) {
			((MushroomCow)entity).setVariant(MushroomCow.MushroomType.BROWN);
		}
	}

	public static void setEntityFlag(Entity entity, int flag, boolean set) {
		entity.setSharedFlag(flag, set);
	}

	public static boolean getAbstractHorseEntityFlagResult(AbstractHorse abstractHorse, int flag) {
		return abstractHorse.getFlag(flag);
	}

	public static void resetMerchantOffers(Villager villager) {
		for (MerchantOffer offer : villager.getOffers()) {
			resetMerchantOffer(offer);
		}
	}
	public static void resetMerchantOffers(WanderingTrader wanderingTrader) {
		for (MerchantOffer offer : wanderingTrader.getOffers()) {
			resetMerchantOffer(offer);
		}
	}
	public static void resetMerchantOffer(MerchantOffer offer) {
		offer.uses = 0;
		offer.maxUses = Integer.MAX_VALUE;
		offer.demand = 0;
	}
	public static void resetMerchantOfferUses(MerchantOffer offer) {
		offer.uses = 0;
	}
	public static void resetMerchantOfferDemand(MerchantOffer offer) {
		offer.demand = 0;
	}

	public static void forceSetHealth(LivingEntity livingEntity, float health) {
		livingEntity.getEntityData().set(LivingEntity.DATA_HEALTH_ID, health);
	}

	public static boolean fishingHookHasCatch(FishingHook fishingHook) {
		return fishingHook.biting;
	}

	public static void transferItemsBetweenEntities(Entity from, Entity to, boolean ignoreMainhand) {
		if (!(from instanceof Mob)) {
			return;
		}
		Mob mobFrom = (Mob)from;

		for(EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
			if (ignoreMainhand) {
				if (equipmentSlot.equals(EquipmentSlot.MAINHAND)) {
					continue;
				}
			}

			ItemStack itemStack = mobFrom.getItemBySlot(equipmentSlot);
			if (!itemStack.isEmpty()) {
				((LivingEntity)to).setItemSlot(equipmentSlot, itemStack.copy());
			}
		}
	}
	public static void transferItemsBetweenEntities(Entity from, Entity to) {
		transferItemsBetweenEntities(from, to, false);
	}

	public static void transferSpawnStateBetweenEntities(Entity from, Entity to) {
		if (from instanceof LivingEntity livingFrom && to instanceof LivingEntity livingTo) {
			for (MobEffectInstance effect : livingFrom.getActiveEffects()) {
				livingTo.addEffect(new MobEffectInstance(effect));
			}
		}

		if (from instanceof Mob mobFrom && mobFrom.isPersistenceRequired() && to instanceof Mob mobTo) {
			mobTo.setPersistenceRequired();
		}

		if (from.hasCustomName()) {
			to.setCustomName(from.getCustomName());
			to.setCustomNameVisible(from.isCustomNameVisible());
		}
	}

	public static Boolean doesEntitySurviveThisDamage(Player player, int halfHeartDamage) {
		return doesEntitySurviveThisDamage((LivingEntity)player, halfHeartDamage);
	}
	public static Boolean doesEntitySurviveThisDamage(LivingEntity entity, int halfHeartDamage) {
		Level level = entity.level();
		float newHealth = entity.getHealth() - (float)halfHeartDamage;
		if (newHealth > 0f) {
			entity.hurt(level.damageSources().magic(), 0.1F);
			entity.setHealth(newHealth);
		}
		else {
			entity.hurt(level.damageSources().magic(), Float.MAX_VALUE);
			return false;
		}
		return true;
	}

	public static Boolean isEntityFromSpawner(Entity entity) {
		if (entity == null) {
			return false;
		}
		return entity.getTags().contains(CollectiveReference.MOD_ID + ".fromspawner");
	}

	public static void setEntitySize(Entity entity, EntityDimensions entityDimensions, float eyeHight) {
		entity.dimensions = entityDimensions;
		entity.eyeHeight = eyeHight;
	}

	public static GoalSelector getGoalSelector(Mob mob) {
		return mob.goalSelector;
	}
	public static GoalSelector getTargetSelector(Mob mob) {
		return mob.targetSelector;
	}

	// SkullBlock
	public static void setSkullBlockOwner(SkullBlockEntity skullBlockEntity, ResolvableProfile resolvableProfile) {
		skullBlockEntity.setOwner(resolvableProfile);
	}
}
