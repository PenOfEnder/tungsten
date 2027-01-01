package com.tungsten.access;

import java.util.List;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public interface TungstenEntitySectionAccess {
	@Nullable List<Entity> tungsten$getHardCollidables();
}
