package com.tungsten.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.tungsten.config.TungstenConfig;
import com.tungsten.metrics.TungstenStats;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Mob.class)
public abstract class MobGoalAiMixin {
	@Unique
	private long tungsten$goalPlayerCheckTick = -100L;

	@Unique
	private boolean tungsten$goalPlayerNear = true;

	@Unique
	private int tungsten$goalCheckedRadius = -1;

	@WrapWithCondition(
		method = "serverAiStep",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;tick()V")
	)
	private boolean tungsten$throttleIdleGoalSelector(GoalSelector selector) {
		TungstenConfig cfg = TungstenConfig.get();
		if (!cfg.enableGoalAiThrottling || cfg.goalAiInterval <= 1) {
			return true;
		}
		Mob mob = (Mob) (Object) this;
		if (mob.level().isClientSide()
			|| mob.hurtTime > 0
			|| mob.getTarget() != null
			|| mob.isVehicle()
			|| mob.isInWater()
			|| mob.isAggressive()
			|| mob.getNavigation().isInProgress()) {
			return true;
		}

		long gameTime = mob.level().getGameTime();
		if (this.tungsten$isPlayerNearby(mob, gameTime, cfg.goalAiWakeRadius)) {
			return true;
		}

		if (((gameTime + mob.getId()) % cfg.goalAiInterval) != 0L) {
			selector.tickRunningGoals(false);
			TungstenStats.GOAL_AI_TICKS_SKIPPED.increment();
			return false;
		}
		return true;
	}

	@Unique
	private boolean tungsten$isPlayerNearby(Mob mob, long gameTime, int radius) {
		if (radius <= 0) {
			return false;
		}
		if (this.tungsten$goalCheckedRadius != radius || (gameTime - this.tungsten$goalPlayerCheckTick) >= 10L) {
			this.tungsten$goalCheckedRadius = radius;
			this.tungsten$goalPlayerCheckTick = gameTime;
			this.tungsten$goalPlayerNear = mob.level().hasNearbyAlivePlayer(mob.getX(), mob.getY(), mob.getZ(), radius);
		}
		return this.tungsten$goalPlayerNear;
	}
}
