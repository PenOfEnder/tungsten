package com.tungsten.access;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntitySectionStorage;
import org.jspecify.annotations.Nullable;

public interface TungstenLevelEntityAccess {
	@Nullable EntitySectionStorage<Entity> tungsten$getEntitySectionStorage();
}
