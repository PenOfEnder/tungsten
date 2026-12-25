package com.tungsten.mixin;

import com.tungsten.config.TungstenConfig;
import com.tungsten.metrics.TungstenStats;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecartContainer;
import net.minecraft.world.entity.vehicle.minecart.MinecartHopper;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecartHopper.class)
public abstract class MinecartHopperMixin extends AbstractMinecartContainer {
	@Shadow
	private boolean consumedItemThisFrame;

	@Shadow
	public abstract boolean isEnabled();

	@Unique
	private int tungsten$idleScans = 0;

	protected MinecartHopperMixin(EntityType<?> entityType, Level level) {
		super(entityType, level);
	}

	@Inject(method = "tryConsumeItems", at = @At("HEAD"), cancellable = true)
	private void tungsten$throttleStationaryMinecartHopper(CallbackInfo ci) {
		TungstenConfig cfg = TungstenConfig.get();
		if (!cfg.enableMinecartHopperOptimization || cfg.minecartHopperIdleInterval <= 1) {
			return;
		}
		if (this.level().isClientSide() || !this.isAlive() || !this.isEnabled() || this.consumedItemThisFrame) {
			return;
		}
		if (this.tungsten$idleScans > 0 && this.getDeltaMovement().lengthSqr() < 1.0E-5D) {
			if (((this.level().getGameTime() + this.getId()) % cfg.minecartHopperIdleInterval) != 0L) {
				TungstenStats.MINECART_SCANS_SKIPPED.increment();
				ci.cancel();
			}
		}
	}

	@Inject(method = "suckInItems", at = @At("RETURN"))
	private void tungsten$trackSuckResult(CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			this.tungsten$idleScans = 0;
		} else if (this.tungsten$idleScans < 100) {
			this.tungsten$idleScans++;
		}
	}
}
