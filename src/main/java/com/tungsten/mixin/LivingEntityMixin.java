package com.tungsten.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.tungsten.config.TungstenConfig;
import com.tungsten.metrics.TungstenStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Unique
	private int tungsten$pushesThisTick = 0;

	@Unique
	private int tungsten$lastPushCount = 0;

	@Unique
	private double tungsten$lastStillX = Double.NaN;

	@Unique
	private double tungsten$lastStillY;

	@Unique
	private double tungsten$lastStillZ;

	@Unique
	private int tungsten$stillTicks = 0;

	@Unique
	private long tungsten$pushPlayerCheckTick = -100L;

	@Unique
	private boolean tungsten$pushPlayerNear = true;

	@Inject(method = "travelInAir", at = @At("HEAD"), cancellable = true)
	private void tungsten$skipStationaryTravel(Vec3 travelVector, CallbackInfo ci) {
		TungstenConfig cfg = TungstenConfig.get();
		if (!cfg.enableStationaryPhysicsOptimization || cfg.stationaryMobPhysicsInterval <= 1) {
			return;
		}
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.level().isClientSide() || self instanceof Player || self.isVehicle() || self.isPassenger()) {
			return;
		}

		double x = self.getX();
		double y = self.getY();
		double z = self.getZ();
		if (x == this.tungsten$lastStillX && y == this.tungsten$lastStillY && z == this.tungsten$lastStillZ) {
			if (this.tungsten$stillTicks < 100) {
				this.tungsten$stillTicks++;
			}
		} else {
			this.tungsten$lastStillX = x;
			this.tungsten$lastStillY = y;
			this.tungsten$lastStillZ = z;
			this.tungsten$stillTicks = 0;
			return;
		}

		if (this.tungsten$stillTicks < 10
			|| !self.onGround()
			|| self.isInWater()
			|| self.isInLava()
			|| self.isNoGravity()
			|| self.hurtTime > 0
			|| self.hasEffect(MobEffects.LEVITATION)
			|| self.hasEffect(MobEffects.SLOW_FALLING)
			|| travelVector.lengthSqr() >= 1.0E-6D) {
			return;
		}

		Vec3 vel = self.getDeltaMovement();
		if (Math.abs(vel.x) >= 1.0E-5D || Math.abs(vel.z) >= 1.0E-5D || vel.y > 0.0D || vel.y < -0.1D) {
			return;
		}

		if (((self.level().getGameTime() + self.getId()) % cfg.stationaryMobPhysicsInterval) == 0L) {
			return;
		}

		BlockPos belowPos = BlockPos.containing(x, y - 0.1D, z);
		BlockState belowState = self.level().getBlockState(belowPos);
		if (!belowState.isFaceSturdy(self.level(), belowPos, Direction.UP)
			|| belowState.is(Blocks.SLIME_BLOCK)
			|| belowState.is(Blocks.HONEY_BLOCK)) {
			return;
		}

		self.setDeltaMovement(0.0D, -0.0784000015258789D, 0.0D);
		TungstenStats.STATIONARY_MOB_TRAVEL_SKIPPED.increment();
		ci.cancel();
	}

	@Inject(method = "pushEntities", at = @At("HEAD"), cancellable = true)
	private void tungsten$throttleStationaryPush(CallbackInfo ci) {
		this.tungsten$pushesThisTick = 0;
		TungstenConfig cfg = TungstenConfig.get();
		if (!cfg.enableEntityPushOptimization || cfg.stationaryPushCheckInterval <= 1) {
			return;
		}
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.level().isClientSide() || self instanceof Player || self.isVehicle() || self.hurtTime > 0) {
			return;
		}
		long gameTime = self.level().getGameTime();
		if (((gameTime + self.getId()) % cfg.stationaryPushCheckInterval) == 0L) {
			return;
		}
		Vec3 vel = self.getDeltaMovement();
		boolean calmOnLand = this.tungsten$lastPushCount < 16 && vel.lengthSqr() < 1.0E-5D;
		boolean calmInWater = cfg.enableWaterMobPushThrottling
			&& self.isInWater()
			&& Math.abs(vel.x) < 0.03D
			&& Math.abs(vel.z) < 0.03D
			&& Math.abs(vel.y) < 0.08D
			&& !this.tungsten$isPushPlayerNearby(self, gameTime, 24);
		if (calmOnLand || calmInWater) {
			TungstenStats.ENTITY_PUSH_CHECKS_SKIPPED.increment();
			ci.cancel();
		}
	}

	@Unique
	private boolean tungsten$isPushPlayerNearby(LivingEntity self, long gameTime, int radius) {
		if ((gameTime - this.tungsten$pushPlayerCheckTick) >= 10L) {
			this.tungsten$pushPlayerCheckTick = gameTime;
			this.tungsten$pushPlayerNear = self.level().hasNearbyAlivePlayer(self.getX(), self.getY(), self.getZ(), radius);
		}
		return this.tungsten$pushPlayerNear;
	}

	@WrapWithCondition(
		method = "pushEntities",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;doPush(Lnet/minecraft/world/entity/Entity;)V")
	)
	private boolean tungsten$capDenseEntityPush(LivingEntity instance, Entity other) {
		this.tungsten$pushesThisTick++;
		TungstenConfig cfg = TungstenConfig.get();
		if (cfg.enableEntityPushOptimization && cfg.maxEntityCollisionsPerTick > 0 && this.tungsten$pushesThisTick > cfg.maxEntityCollisionsPerTick) {
			TungstenStats.ENTITY_DO_PUSH_CAPPED.increment();
			return false;
		}
		return true;
	}

	@Inject(method = "pushEntities", at = @At("RETURN"))
	private void tungsten$recordPushCount(CallbackInfo ci) {
		this.tungsten$lastPushCount = this.tungsten$pushesThisTick;
	}
}
