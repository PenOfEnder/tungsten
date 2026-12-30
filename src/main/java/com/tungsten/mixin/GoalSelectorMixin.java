package com.tungsten.mixin;

import com.tungsten.config.TungstenConfig;
import com.tungsten.metrics.TungstenStats;
import java.util.Set;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GoalSelector.class)
public abstract class GoalSelectorMixin {
	@Shadow
	@Final
	private Set<WrappedGoal> availableGoals;

	@Unique
	private WrappedGoal[] tungsten$cachedGoals;

	@Unique
	private boolean tungsten$goalsDirty = true;

	@Inject(method = "addGoal", at = @At("TAIL"))
	private void tungsten$onAddGoal(CallbackInfo ci) {
		this.tungsten$goalsDirty = true;
	}

	@Inject(method = "removeGoal", at = @At("TAIL"))
	private void tungsten$onRemoveGoal(CallbackInfo ci) {
		this.tungsten$goalsDirty = true;
	}

	@Inject(method = "removeAllGoals", at = @At("TAIL"))
	private void tungsten$onRemoveAllGoals(CallbackInfo ci) {
		this.tungsten$goalsDirty = true;
	}

	@Unique
	private WrappedGoal[] tungsten$getCachedGoals() {
		if (this.tungsten$goalsDirty || this.tungsten$cachedGoals == null) {
			this.tungsten$cachedGoals = this.availableGoals.toArray(new WrappedGoal[0]);
			this.tungsten$goalsDirty = false;
		}
		return this.tungsten$cachedGoals;
	}

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void tungsten$fastEmptyTick(CallbackInfo ci) {
		if (TungstenConfig.get().optimizeGoalSelector && this.availableGoals.isEmpty()) {
			TungstenStats.GOAL_EMPTY_FAST_EXITS.increment();
			ci.cancel();
		}
	}

	@Inject(method = "tickRunningGoals", at = @At("HEAD"), cancellable = true)
	private void tungsten$fastTickRunningGoals(boolean tickAll, CallbackInfo ci) {
		if (!TungstenConfig.get().optimizeGoalSelector) {
			return;
		}
		if (this.availableGoals.isEmpty()) {
			TungstenStats.GOAL_EMPTY_FAST_EXITS.increment();
			ci.cancel();
			return;
		}
		WrappedGoal[] goals = this.tungsten$getCachedGoals();
		for (int i = 0, len = goals.length; i < len; i++) {
			WrappedGoal goal = goals[i];
			if (goal.isRunning() && (tickAll || goal.requiresUpdateEveryTick())) {
				goal.tick();
			}
		}
		ci.cancel();
	}
}
