package com.tungsten.mixin;

import com.tungsten.access.TungstenLevelEntityAccess;
import com.tungsten.access.TungstenSectionStorageAccess;
import com.tungsten.config.TungstenConfig;
import com.tungsten.metrics.TungstenStats;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Continuation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelMixin implements TungstenLevelEntityAccess {
	@Shadow
	protected abstract LevelEntityGetter<Entity> getEntities();

	@Shadow
	public abstract Collection<EnderDragonPart> dragonParts();

	@Override
	public @Nullable EntitySectionStorage<Entity> tungsten$getEntitySectionStorage() {
		LevelEntityGetter<Entity> getter = this.getEntities();
		if (getter instanceof TungstenSectionStorageAccess access) {
			return access.tungsten$getSectionStorage();
		}
		return null;
	}

	@Inject(method = "getPushableEntities", at = @At("HEAD"), cancellable = true)
	private void tungsten$earlyAbortPushableEntities(Entity entity, AABB box, CallbackInfoReturnable<List<Entity>> cir) {
		TungstenConfig cfg = TungstenConfig.get();
		if (!cfg.enableEntityPushOptimization || !cfg.enableEarlyAbortPushLookup || cfg.maxEntityCollisionsPerTick <= 0) {
			return;
		}
		if (!((Object) this instanceof ServerLevel serverLevel)) {
			return;
		}
		EntitySectionStorage<Entity> storage = this.tungsten$getEntitySectionStorage();
		if (storage == null) {
			return;
		}

		int maxCramming = serverLevel.getGameRules().get(GameRules.MAX_ENTITY_CRAMMING);
		int nonPassengerLimit = Math.max(maxCramming, cfg.maxEntityCollisionsPerTick);
		Predicate<Entity> pushable = EntitySelector.pushableBy(entity);

		List<Entity> result = new ArrayList<>();
		int[] nonPassengerCount = {0};

		storage.getEntities(box, other -> {
			if (other != entity && pushable.test(other) && other.getBoundingBox().intersects(box)) {
				result.add(other);
				if (!other.isPassenger()) {
					nonPassengerCount[0]++;
					if (nonPassengerCount[0] >= nonPassengerLimit) {
						TungstenStats.PUSH_LOOKUP_EARLY_ABORTS.increment();
						return Continuation.ABORT;
					}
				}
			}
			return Continuation.CONTINUE;
		});

		if (nonPassengerCount[0] < nonPassengerLimit) {
			Collection<EnderDragonPart> dragonParts = this.dragonParts();
			if (!dragonParts.isEmpty()) {
				for (EnderDragonPart part : dragonParts) {
					if (part != entity && part.parentMob != entity && pushable.test(part) && part.getBoundingBox().intersects(box)) {
						result.add(part);
					}
				}
			}
		}

		cir.setReturnValue(result);
	}
}
