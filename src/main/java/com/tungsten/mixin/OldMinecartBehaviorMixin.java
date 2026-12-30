package com.tungsten.mixin;

import com.tungsten.config.TungstenConfig;
import com.tungsten.metrics.TungstenStats;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.OldMinecartBehavior;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OldMinecartBehavior.class)
public abstract class OldMinecartBehaviorMixin extends MinecartBehavior {
	@Unique
	private double tungsten$lastX = Double.NaN;

	@Unique
	private double tungsten$lastY;

	@Unique
	private double tungsten$lastZ;

	@Unique
	private int tungsten$staticTicks = 0;

	protected OldMinecartBehaviorMixin(AbstractMinecart minecart) {
		super(minecart);
	}

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void tungsten$skipStationaryOffRailPhysics(CallbackInfo ci) {
		TungstenConfig cfg = TungstenConfig.get();
		if (!cfg.enableStationaryPhysicsOptimization || cfg.stationaryMinecartPhysicsInterval <= 1) {
			return;
		}
		if (!(this.level() instanceof ServerLevel serverLevel)) {
			return;
		}

		double x = this.minecart.getX();
		double y = this.minecart.getY();
		double z = this.minecart.getZ();
		if (x == this.tungsten$lastX && y == this.tungsten$lastY && z == this.tungsten$lastZ) {
			if (this.tungsten$staticTicks < 100) {
				this.tungsten$staticTicks++;
			}
		} else {
			this.tungsten$lastX = x;
			this.tungsten$lastY = y;
			this.tungsten$lastZ = z;
			this.tungsten$staticTicks = 0;
			return;
		}

		if (this.tungsten$staticTicks < 20
			|| this.minecart.hasPassenger(entity -> entity instanceof Player)
			|| this.minecart.isPassenger()
			|| !this.minecart.onGround()
			|| this.minecart.isInWater()
			|| this.minecart.isInLava()
			|| this.minecart.isOnFire()) {
			return;
		}

		Vec3 vel = this.minecart.getDeltaMovement();
		if (Math.abs(vel.x) >= 1.0E-5D || Math.abs(vel.z) >= 1.0E-5D || vel.y > 0.0D || vel.y < -0.08D) {
			return;
		}

		if (((serverLevel.getGameTime() + this.minecart.getId()) % cfg.stationaryMinecartPhysicsInterval) == 0L) {
			return;
		}

		BlockPos cartPos = this.minecart.blockPosition();
		BlockPos belowPos = BlockPos.containing(x, y - 0.1D, z);
		if (BaseRailBlock.isRail(serverLevel.getBlockState(cartPos))
			|| BaseRailBlock.isRail(serverLevel.getBlockState(belowPos))
			|| serverLevel.getBlockState(belowPos).getCollisionShape(serverLevel, belowPos).isEmpty()) {
			return;
		}

		TungstenStats.STATIONARY_MINECART_PHYSICS_SKIPPED.increment();
		ci.cancel();
	}
}
