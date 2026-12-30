package com.tungsten.mixin;

import com.tungsten.access.TungstenHopperAccess;
import com.tungsten.config.TungstenConfig;
import com.tungsten.metrics.TungstenStats;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin implements TungstenHopperAccess {
	@Shadow
	private int cooldownTime;

	@Shadow
	private NonNullList<ItemStack> items;

	@Shadow
	protected abstract boolean isOnCooldown();

	@Unique
	private boolean tungsten$idleSleeping = false;

	@Override
	public void tungsten$setIdleSleepCooldown(int cooldown) {
		this.cooldownTime = cooldown;
		this.tungsten$idleSleeping = true;
	}

	@Override
	public void tungsten$wakeFromIdleSleep() {
		if (this.tungsten$idleSleeping) {
			this.cooldownTime = 0;
			this.tungsten$idleSleeping = false;
			TungstenStats.HOPPER_INSTANT_WAKES.increment();
		}
	}

	@Inject(method = "inventoryFull", at = @At("HEAD"), cancellable = true)
	private void tungsten$fastEmptySlotCheck(CallbackInfoReturnable<Boolean> cir) {
		if (!TungstenConfig.get().optimizeHopperEmptyCheck) {
			return;
		}
		NonNullList<ItemStack> slots = this.items;
		for (int i = 0, len = slots.size(); i < len; i++) {
			if (slots.get(i).isEmpty()) {
				TungstenStats.HOPPER_EMPTY_FAST_CHECKS.increment();
				cir.setReturnValue(false);
				return;
			}
		}
	}

	@Inject(method = "setCooldown", at = @At("HEAD"))
	private void tungsten$clearIdleFlagOnVanillaCooldown(int cooldown, CallbackInfo ci) {
		this.tungsten$idleSleeping = false;
	}

	@Inject(method = "tryMoveItems", at = @At("RETURN"))
	private static void tungsten$sleepWhenIdle(
		Level level,
		BlockPos pos,
		BlockState state,
		HopperBlockEntity hopper,
		BooleanSupplier suckSupplier,
		CallbackInfoReturnable<Boolean> cir
	) {
		if (cir.getReturnValueZ() || level.isClientSide()) {
			return;
		}
		TungstenConfig cfg = TungstenConfig.get();
		if (!cfg.enableHopperOptimization || cfg.hopperIdleCooldown <= 1) {
			return;
		}
		if (!state.getValue(HopperBlock.ENABLED)) {
			return;
		}
		HopperBlockEntityMixin self = (HopperBlockEntityMixin) (Object) hopper;
		if (!self.isOnCooldown()) {
			((TungstenHopperAccess) hopper).tungsten$setIdleSleepCooldown(cfg.hopperIdleCooldown);
			TungstenStats.HOPPER_IDLE_SLEEPS.increment();
		}
	}

	@Inject(method = "entityInside", at = @At("HEAD"))
	private static void tungsten$wakeOnItemInside(
		Level level,
		BlockPos pos,
		BlockState state,
		Entity entity,
		HopperBlockEntity hopper,
		CallbackInfo ci
	) {
		if (entity instanceof ItemEntity) {
			((TungstenHopperAccess) hopper).tungsten$wakeFromIdleSleep();
		}
	}
}
