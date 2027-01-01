package com.tungsten.mixin;

import com.tungsten.access.TungstenEntitySectionAccess;
import com.tungsten.access.TungstenLevelEntityAccess;
import com.tungsten.config.TungstenConfig;
import com.tungsten.metrics.TungstenStats;
import com.tungsten.util.TungstenCollisionIndex;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.Continuation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityGetter.class)
public interface EntityGetterMixin {
	@Inject(method = "getEntityCollisions", at = @At("HEAD"), cancellable = true)
	private void tungsten$fastHardEntityCollisions(@Nullable Entity mover, AABB box, CallbackInfoReturnable<List<VoxelShape>> cir) {
		if (!TungstenConfig.get().optimizeHardEntityCollisions) {
			return;
		}
		if (!(this instanceof Level level) || !(this instanceof TungstenLevelEntityAccess access)) {
			return;
		}
		if (mover != null && TungstenCollisionIndex.overridesCanCollideWith(mover.getClass())) {
			return;
		}
		if (box.getSize() < 1.0E-7D) {
			cir.setReturnValue(List.of());
			return;
		}
		EntitySectionStorage<Entity> storage = access.tungsten$getEntitySectionStorage();
		if (storage == null) {
			return;
		}

		AABB searchBox = box.inflate(1.0E-7D);
		Predicate<Entity> predicate = mover == null
			? EntitySelector.CAN_BE_COLLIDED_WITH
			: EntitySelector.NO_SPECTATORS.and(mover::canCollideWith);

		@SuppressWarnings("unchecked")
		ArrayList<VoxelShape>[] shapesHolder = new ArrayList[1];

		storage.forEachAccessibleNonEmptySection(searchBox, section -> {
			List<Entity> hard = ((TungstenEntitySectionAccess) section).tungsten$getHardCollidables();
			if (hard == null || hard.isEmpty()) {
				return Continuation.CONTINUE;
			}
			for (int i = 0, len = hard.size(); i < len; i++) {
				Entity other = hard.get(i);
				if (other != mover && predicate.test(other) && other.getBoundingBox().intersects(searchBox)) {
					if (shapesHolder[0] == null) {
						shapesHolder[0] = new ArrayList<>(2);
					}
					shapesHolder[0].add(Shapes.create(other.getBoundingBox()));
				}
			}
			return Continuation.CONTINUE;
		});

		Collection<EnderDragonPart> dragonParts = level.dragonParts();
		if (!dragonParts.isEmpty()) {
			for (EnderDragonPart part : dragonParts) {
				if (part != mover && predicate.test(part) && part.getBoundingBox().intersects(searchBox)) {
					if (shapesHolder[0] == null) {
						shapesHolder[0] = new ArrayList<>(2);
					}
					shapesHolder[0].add(Shapes.create(part.getBoundingBox()));
				}
			}
		}

		TungstenStats.HARD_COLLISION_FAST_LOOKUPS.increment();
		cir.setReturnValue(shapesHolder[0] == null ? List.of() : shapesHolder[0]);
	}
}
