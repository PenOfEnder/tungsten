package com.tungsten.mixin;

import com.tungsten.access.TungstenEntitySectionAccess;
import com.tungsten.util.TungstenCollisionIndex;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntitySection.class)
public abstract class EntitySectionMixin<T extends EntityAccess> implements TungstenEntitySectionAccess {
	@Unique
	private @Nullable ArrayList<Entity> tungsten$hardCollidables;

	@Override
	public @Nullable List<Entity> tungsten$getHardCollidables() {
		return this.tungsten$hardCollidables;
	}

	@Inject(method = "add", at = @At("TAIL"))
	private void tungsten$onAdd(T entity, CallbackInfo ci) {
		if (entity instanceof Entity realEntity && TungstenCollisionIndex.overridesCanBeCollidedWith(realEntity.getClass())) {
			if (this.tungsten$hardCollidables == null) {
				this.tungsten$hardCollidables = new ArrayList<>(2);
			}
			this.tungsten$hardCollidables.add(realEntity);
		}
	}

	@Inject(method = "remove", at = @At("RETURN"))
	private void tungsten$onRemove(T entity, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && this.tungsten$hardCollidables != null && entity instanceof Entity realEntity) {
			this.tungsten$hardCollidables.remove(realEntity);
		}
	}
}
