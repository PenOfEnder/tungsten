package com.tungsten.mixin;

import com.tungsten.config.TungstenConfig;
import com.tungsten.metrics.TungstenStats;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Brain.class)
public abstract class BrainMixin<E extends LivingEntity> {
	@Shadow
	@Final
	private Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> availableBehaviorsByPriority;

	@Shadow
	@Final
	private Set<Activity> activeActivities;

	@Shadow
	protected abstract void forgetOutdatedMemories();

	@Shadow
	protected abstract void tickEachRunningBehavior(ServerLevel level, E body);

	@Unique
	private BehaviorControl<? super E>[] tungsten$activeBehaviors;

	@Unique
	private boolean tungsten$cacheDirty = true;

	@Unique
	private long tungsten$playerNearCacheTick = -100L;

	@Unique
	private boolean tungsten$playerNearCached = true;

	@Unique
	private int tungsten$lastCheckedRadius = -1;

	@Unique
	private int tungsten$lastBlockX = Integer.MIN_VALUE;

	@Unique
	private int tungsten$lastBlockY;

	@Unique
	private int tungsten$lastBlockZ;

	@Unique
	private int tungsten$stationaryTicks = 0;

	@Inject(method = "<init>(Ljava/util/Collection;Ljava/util/Collection;Ljava/util/List;Lnet/minecraft/world/entity/ai/memory/MemoryMap;Lnet/minecraft/util/RandomSource;)V", at = @At("TAIL"))
	private void tungsten$onInit(CallbackInfo ci) {
		this.tungsten$cacheDirty = true;
	}

	@Inject(method = "setCoreActivities", at = @At("TAIL"))
	private void tungsten$onSetCoreActivities(Set<Activity> activities, CallbackInfo ci) {
		this.tungsten$cacheDirty = true;
	}

	@Inject(method = "setActiveActivity", at = @At("TAIL"))
	private void tungsten$onSetActiveActivity(Activity activity, CallbackInfo ci) {
		this.tungsten$cacheDirty = true;
	}

	@Inject(method = "addActivity(Lnet/minecraft/world/entity/schedule/Activity;Lcom/google/common/collect/ImmutableList;Ljava/util/Set;Ljava/util/Set;)V", at = @At("TAIL"))
	private void tungsten$onAddActivity(CallbackInfo ci) {
		this.tungsten$cacheDirty = true;
	}

	@Inject(method = "removeAllBehaviors", at = @At("TAIL"))
	private void tungsten$onRemoveAllBehaviors(CallbackInfo ci) {
		this.tungsten$cacheDirty = true;
	}

	@SuppressWarnings("unchecked")
	@Unique
	private BehaviorControl<? super E>[] tungsten$getActiveBehaviors() {
		if (!this.tungsten$cacheDirty && this.tungsten$activeBehaviors != null) {
			return this.tungsten$activeBehaviors;
		}
		List<BehaviorControl<? super E>> flat = new ArrayList<>();
		for (Map<Activity, Set<BehaviorControl<? super E>>> byActivity : this.availableBehaviorsByPriority.values()) {
			for (Map.Entry<Activity, Set<BehaviorControl<? super E>>> entry : byActivity.entrySet()) {
				if (this.activeActivities.contains(entry.getKey())) {
					flat.addAll(entry.getValue());
				}
			}
		}
		this.tungsten$activeBehaviors = flat.toArray(new BehaviorControl[0]);
		this.tungsten$cacheDirty = false;
		return this.tungsten$activeBehaviors;
	}

	@Inject(method = "startEachNonRunningBehavior", at = @At("HEAD"), cancellable = true)
	private void tungsten$fastStartBehaviors(ServerLevel level, E body, CallbackInfo ci) {
		if (!TungstenConfig.get().optimizeBrainIteration) {
			return;
		}
		long gameTime = level.getGameTime();
		BehaviorControl<? super E>[] behaviors = this.tungsten$getActiveBehaviors();
		for (int i = 0, len = behaviors.length; i < len; i++) {
			BehaviorControl<? super E> behavior = behaviors[i];
			if (behavior.getStatus() == Behavior.Status.STOPPED) {
				behavior.tryStart(level, body, gameTime);
			}
		}
		TungstenStats.BRAIN_CACHED_ITERATIONS.increment();
		ci.cancel();
	}

	@Inject(method = "tickEachRunningBehavior", at = @At("HEAD"), cancellable = true)
	private void tungsten$fastTickRunningBehaviors(ServerLevel level, E body, CallbackInfo ci) {
		if (!TungstenConfig.get().optimizeBrainIteration) {
			return;
		}
		long gameTime = level.getGameTime();
		BehaviorControl<? super E>[] behaviors = this.tungsten$getActiveBehaviors();
		for (int i = 0, len = behaviors.length; i < len; i++) {
			BehaviorControl<? super E> behavior = behaviors[i];
			if (behavior.getStatus() == Behavior.Status.RUNNING) {
				behavior.tickOrStop(level, body, gameTime);
			}
		}
		ci.cancel();
	}

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void tungsten$throttleIdleBrain(ServerLevel level, E body, CallbackInfo ci) {
		TungstenConfig cfg = TungstenConfig.get();
		if (!cfg.enableBrainThrottling) {
			return;
		}

		long gameTime = level.getGameTime();
		int interval = this.tungsten$resolveThrottleInterval(level, body, gameTime, cfg);
		if (interval <= 1) {
			return;
		}

		if (((gameTime + body.getId()) % interval) != 0L) {
			this.forgetOutdatedMemories();
			this.tickEachRunningBehavior(level, body);
			TungstenStats.BRAIN_IDLE_TICKS_SKIPPED.increment();
			if (body instanceof Villager && this.tungsten$stationaryTicks >= cfg.villagerStationaryTicks) {
				TungstenStats.VILLAGER_CONFINED_TICKS_SKIPPED.increment();
			}
			ci.cancel();
		}
	}

	@Unique
	private int tungsten$resolveThrottleInterval(ServerLevel level, E body, long gameTime, TungstenConfig cfg) {
		if (body instanceof Villager villager) {
			int bx = villager.getBlockX();
			int by = villager.getBlockY();
			int bz = villager.getBlockZ();
			if (bx == this.tungsten$lastBlockX && by == this.tungsten$lastBlockY && bz == this.tungsten$lastBlockZ) {
				if (this.tungsten$stationaryTicks < 1000) {
					this.tungsten$stationaryTicks++;
				}
			} else {
				this.tungsten$lastBlockX = bx;
				this.tungsten$lastBlockY = by;
				this.tungsten$lastBlockZ = bz;
				this.tungsten$stationaryTicks = 0;
			}

			if (villager.isTrading()
				|| villager.isSleeping()
				|| villager.hurtTime > 0
				|| villager.getLastHurtByMob() != null) {
				return 1;
			}

			if (cfg.villagerStationaryInterval > 1 && this.tungsten$stationaryTicks >= cfg.villagerStationaryTicks) {
				return cfg.villagerStationaryInterval;
			}

			if (cfg.villagerBrainInterval <= 1) {
				return 1;
			}
			if (villager.getNavigation().isInProgress()
				|| this.tungsten$isPlayerNearby(level, villager, gameTime, cfg.villagerWakeRadius)) {
				return 1;
			}
			return cfg.villagerBrainInterval;
		}

		if (body instanceof Warden warden) {
			if (cfg.wardenBrainInterval <= 1) {
				return 1;
			}
			if (warden.getClientAngerLevel() > 0
				|| warden.getTarget() != null
				|| warden.hurtTime > 0
				|| warden.getNavigation().isInProgress()
				|| this.tungsten$isPlayerNearby(level, warden, gameTime, cfg.wardenWakeRadius)) {
				return 1;
			}
			return cfg.wardenBrainInterval;
		}

		if (body instanceof Mob mob) {
			int bx = mob.getBlockX();
			int by = mob.getBlockY();
			int bz = mob.getBlockZ();
			if (bx == this.tungsten$lastBlockX && by == this.tungsten$lastBlockY && bz == this.tungsten$lastBlockZ) {
				if (this.tungsten$stationaryTicks < 1000) {
					this.tungsten$stationaryTicks++;
				}
			} else {
				this.tungsten$lastBlockX = bx;
				this.tungsten$lastBlockY = by;
				this.tungsten$lastBlockZ = bz;
				this.tungsten$stationaryTicks = 0;
			}

			if (mob.hurtTime > 0
				|| mob.getTarget() != null
				|| mob.getNavigation().isInProgress()) {
				return 1;
			}
			if (cfg.genericStationaryInterval > 1 && this.tungsten$stationaryTicks >= cfg.genericStationaryTicks) {
				return cfg.genericStationaryInterval;
			}
			if (cfg.genericBrainInterval <= 1) {
				return 1;
			}
			if (this.tungsten$isPlayerNearby(level, mob, gameTime, cfg.genericWakeRadius)) {
				return 1;
			}
			return cfg.genericBrainInterval;
		}

		return 1;
	}

	@Unique
	private boolean tungsten$isPlayerNearby(ServerLevel level, LivingEntity entity, long gameTime, int radius) {
		if (radius <= 0) {
			return false;
		}
		if (this.tungsten$lastCheckedRadius != radius || (gameTime - this.tungsten$playerNearCacheTick) >= 10L) {
			this.tungsten$lastCheckedRadius = radius;
			this.tungsten$playerNearCacheTick = gameTime;
			this.tungsten$playerNearCached = level.hasNearbyAlivePlayer(entity.getX(), entity.getY(), entity.getZ(), radius);
		}
		return this.tungsten$playerNearCached;
	}
}
