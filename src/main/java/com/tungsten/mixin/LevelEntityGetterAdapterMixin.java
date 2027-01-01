package com.tungsten.mixin;

import com.tungsten.access.TungstenSectionStorageAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LevelEntityGetterAdapter.class)
public abstract class LevelEntityGetterAdapterMixin<T extends EntityAccess> implements TungstenSectionStorageAccess {
	@Shadow
	@Final
	private EntitySectionStorage<T> sectionStorage;

	@SuppressWarnings("unchecked")
	@Override
	public EntitySectionStorage<Entity> tungsten$getSectionStorage() {
		return (EntitySectionStorage<Entity>) this.sectionStorage;
	}
}
