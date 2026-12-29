package com.natamus.collective.fabric.callbacks;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;

import java.util.List;

public final class CollectiveEntityEvents {
	private CollectiveEntityEvents() { }

	public static final Event<CollectiveEntityEvents.Living_Tick> LIVING_TICK = EventFactory.createArrayBacked(CollectiveEntityEvents.Living_Tick.class, callbacks -> (level, entity) -> {
		for (CollectiveEntityEvents.Living_Tick callback : callbacks) {
			callback.onTick(level, entity);
		}
	});

	public static final Event<CollectiveEntityEvents.Living_Entity_Death> LIVING_ENTITY_DEATH = EventFactory.createArrayBacked(CollectiveEntityEvents.Living_Entity_Death.class, callbacks -> (level, entity, source) -> {
		for (CollectiveEntityEvents.Living_Entity_Death callback : callbacks) {
			if (!callback.onDeath(level, entity, source)) {
				return false;
			}
		}
		return true;
	});

	public static final Event<CollectiveEntityEvents.Pre_Entity_Join_World> PRE_ENTITY_JOIN_WORLD = EventFactory.createArrayBacked(CollectiveEntityEvents.Pre_Entity_Join_World.class, callbacks -> (level, entity) -> {
		for (CollectiveEntityEvents.Pre_Entity_Join_World callback : callbacks) {
			if (!callback.onPreSpawn(level, entity)) {
				return false;
			}
		}
		return true;
	});

	public static final Event<CollectiveEntityEvents.Entity_Fall_Damage_Calc> ON_FALL_DAMAGE_CALC = EventFactory.createArrayBacked(CollectiveEntityEvents.Entity_Fall_Damage_Calc.class, callbacks -> (level, entity, f, g) -> {
		for (CollectiveEntityEvents.Entity_Fall_Damage_Calc callback : callbacks) {
			if (callback.onFallDamageCalc(level, entity, f, g) == 0) {
				return 0;
			}
		}
		return 1;
	});

	public static final Event<CollectiveEntityEvents.Entity_Living_Damage> ON_LIVING_DAMAGE_CALC = EventFactory.createArrayBacked(CollectiveEntityEvents.Entity_Living_Damage.class, callbacks -> (level, entity, damageSource, damageAmount) -> {
		float damage = damageAmount;

		for (CollectiveEntityEvents.Entity_Living_Damage callback : callbacks) {
			damage = callback.onLivingDamageCalc(level, entity, damageSource, damage);
			if (damage == 0 && damageAmount != 0) {
				return 0;
			}
		}

		if (damage == damageAmount) {
			return -1;
		}

		return damage;
	});

	public static final Event<CollectiveEntityEvents.Entity_Living_Attack> ON_LIVING_ATTACK = EventFactory.createArrayBacked(CollectiveEntityEvents.Entity_Living_Attack.class, callbacks -> (level, entity, damageSource, damageAmount) -> {
		for (CollectiveEntityEvents.Entity_Living_Attack callback : callbacks) {
			if (!callback.onLivingAttack(level, entity, damageSource, damageAmount)) {
				return false;
			}
		}

		return true;
	});

	public static final Event<CollectiveEntityEvents.Entity_Is_Dropping_Loot> ON_ENTITY_IS_DROPPING_LOOT = EventFactory.createArrayBacked(CollectiveEntityEvents.Entity_Is_Dropping_Loot.class, callbacks -> (level, entity, damageSource) -> {
		for (CollectiveEntityEvents.Entity_Is_Dropping_Loot callback : callbacks) {
			callback.onDroppingLoot(level, entity, damageSource);
		}
	});

	public static final Event<CollectiveEntityEvents.Living_Entity_Drops> ON_LIVING_ENTITY_DROPS = EventFactory.createArrayBacked(CollectiveEntityEvents.Living_Entity_Drops.class, callbacks -> (level, entity, damageSource, drops) -> {
		for (CollectiveEntityEvents.Living_Entity_Drops callback : callbacks) {
			callback.onLivingDrops(level, entity, damageSource, drops);
		}
	});

	public static final Event<CollectiveEntityEvents.Entity_Is_Jumping> ON_ENTITY_IS_JUMPING = EventFactory.createArrayBacked(CollectiveEntityEvents.Entity_Is_Jumping.class, callbacks -> (level, entity) -> {
		for (CollectiveEntityEvents.Entity_Is_Jumping callback : callbacks) {
			callback.onLivingJump(level, entity);
		}
	});

	public static final Event<CollectiveEntityEvents.Entity_On_Teleport_Command> ON_ENTITY_TELEPORT_COMMAND = EventFactory.createArrayBacked(CollectiveEntityEvents.Entity_On_Teleport_Command.class, callbacks -> (level, entity, targetX, targetY, targetZ) -> {
		for (CollectiveEntityEvents.Entity_On_Teleport_Command callback : callbacks) {
			if (!callback.onTeleportCommand(level, entity, targetX, targetY, targetZ)) {
				return false;
			}
		}
		return true;
	});

	public static final Event<Entity_On_Lightning_Strike> ON_ENTITY_LIGHTNING_STRIKE = EventFactory.createArrayBacked(Entity_On_Lightning_Strike.class, callbacks -> (level, entity, lightningBolt) -> {
		for (Entity_On_Lightning_Strike callback : callbacks) {
			if (!callback.onLightningStrike(level, entity, lightningBolt)) {
				return false;
			}
		}
		return true;
	});

	@FunctionalInterface
	public interface Living_Tick {
		 void onTick(Level level, Entity entity);
	}

	@FunctionalInterface
	public interface Living_Entity_Death {
		 boolean onDeath(Level level, Entity entity, DamageSource source);
	}
	
	@FunctionalInterface
	public interface Pre_Entity_Join_World {
		 boolean onPreSpawn(Level level, Entity entity);
	}
	
	@FunctionalInterface
	public interface Entity_Fall_Damage_Calc {
		 int onFallDamageCalc(Level level, Entity entity, float f, float g);
	}
	
	@FunctionalInterface
	public interface Entity_Living_Damage {
		 float onLivingDamageCalc(Level level, Entity entity, DamageSource damageSource, float damageAmount);
	}
	
	@FunctionalInterface
	public interface Entity_Living_Attack {
		 boolean onLivingAttack(Level level, Entity entity, DamageSource damageSource, float damageAmount);
	}
	
	@FunctionalInterface
	public interface Entity_Is_Dropping_Loot {
		 void onDroppingLoot(Level level, Entity entity, DamageSource damageSource);
	}
	
	@FunctionalInterface
	public interface Living_Entity_Drops {
		 void onLivingDrops(Level level, Entity entity, DamageSource damageSource, List<ItemEntity> drops);
	}

	@FunctionalInterface
	public interface Entity_Is_Jumping {
		 void onLivingJump(Level level, Entity entity);
	}

	@FunctionalInterface
	public interface Entity_On_Teleport_Command {
		boolean onTeleportCommand(Level level, Entity entity, double targetX, double targetY, double targetZ);
	}

	@FunctionalInterface
	public interface Entity_On_Lightning_Strike {
		boolean onLightningStrike(Level level, Entity entity, LightningBolt bolt);
	}
}
