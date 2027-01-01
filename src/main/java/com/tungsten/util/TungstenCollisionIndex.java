package com.tungsten.util;

import net.minecraft.world.entity.Entity;

public final class TungstenCollisionIndex {
	private static final ClassValue<Boolean> OVERRIDES_CAN_BE_COLLIDED_WITH = new ClassValue<>() {
		@Override
		protected Boolean computeValue(Class<?> type) {
			try {
				return type.getMethod("canBeCollidedWith", Entity.class).getDeclaringClass() != Entity.class;
			} catch (NoSuchMethodException e) {
				return Boolean.TRUE;
			}
		}
	};

	private static final ClassValue<Boolean> OVERRIDES_CAN_COLLIDE_WITH = new ClassValue<>() {
		@Override
		protected Boolean computeValue(Class<?> type) {
			try {
				return type.getMethod("canCollideWith", Entity.class).getDeclaringClass() != Entity.class;
			} catch (NoSuchMethodException e) {
				return Boolean.TRUE;
			}
		}
	};

	private TungstenCollisionIndex() {
	}

	public static boolean overridesCanBeCollidedWith(Class<?> entityClass) {
		return OVERRIDES_CAN_BE_COLLIDED_WITH.get(entityClass);
	}

	public static boolean overridesCanCollideWith(Class<?> entityClass) {
		return OVERRIDES_CAN_COLLIDE_WITH.get(entityClass);
	}
}
