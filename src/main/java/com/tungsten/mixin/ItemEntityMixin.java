package com.tungsten.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tungsten.config.TungstenConfig;
import com.tungsten.metrics.TungstenStats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
	@Unique
	private double tungsten$lastX = Double.NaN;

	@Unique
	private double tungsten$lastY;

	@Unique
	private double tungsten$lastZ;

	@Unique
	private int tungsten$stillTicks = 0;

	@WrapOperation(
		method = "tick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z")
	)
	private boolean tungsten$skipStationaryItemNoCollision(Level level, Entity entity, AABB box, Operation<Boolean> original) {
		ItemEntity item = (ItemEntity) (Object) this;
		double x = item.getX();
		double y = item.getY();
		double z = item.getZ();
		if (x == this.tungsten$lastX && y == this.tungsten$lastY && z == this.tungsten$lastZ) {
			if (this.tungsten$stillTicks < 100) {
				this.tungsten$stillTicks++;
			}
		} else {
			this.tungsten$lastX = x;
			this.tungsten$lastY = y;
			this.tungsten$lastZ = z;
			this.tungsten$stillTicks = 0;
			return original.call(level, entity, box);
		}

		TungstenConfig cfg = TungstenConfig.get();
		if (cfg.enableStationaryPhysicsOptimization
			&& cfg.stationaryMobPhysicsInterval > 1
			&& !level.isClientSide()
			&& this.tungsten$stillTicks >= 10
			&& item.onGround()
			&& !item.isInWater()
			&& !item.isInLava()
			&& !item.noPhysics
			&& item.getDeltaMovement().lengthSqr() < 1.0E-6D) {
			if (((level.getGameTime() + item.getId()) % cfg.stationaryMobPhysicsInterval) != 0L) {
				TungstenStats.STATIONARY_ITEM_CHECKS_SKIPPED.increment();
				return true;
			}
		}

		return original.call(level, entity, box);
	}
}
