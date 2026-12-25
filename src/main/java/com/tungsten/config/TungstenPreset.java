package com.tungsten.config;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

public enum TungstenPreset {
	VANILLA_SAFE("vanilla_safe"),
	BALANCED("balanced"),
	AGGRESSIVE("aggressive");

	private final String id;

	TungstenPreset(String id) {
		this.id = id;
	}

	public String id() {
		return this.id;
	}

	public static @Nullable TungstenPreset fromName(String raw) {
		String normalized = raw.trim().toLowerCase(Locale.ROOT);
		for (TungstenPreset preset : values()) {
			if (preset.id.equals(normalized) || preset.name().toLowerCase(Locale.ROOT).equals(normalized)) {
				return preset;
			}
		}
		return null;
	}
}
