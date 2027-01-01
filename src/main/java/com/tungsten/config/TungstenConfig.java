package com.tungsten.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.tungsten.TungstenMod;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public class TungstenConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("tungsten.json");

	private static TungstenConfig instance = new TungstenConfig();

	public TungstenPreset preset = TungstenPreset.BALANCED;

	// Brain AI
	public boolean optimizeBrainIteration = true;
	public boolean enableBrainThrottling = true;
	public int villagerBrainInterval = 4;
	public int villagerWakeRadius = 6;
	public int villagerStationaryTicks = 60;
	public int villagerStationaryInterval = 8;
	public int wardenBrainInterval = 6;
	public int wardenWakeRadius = 24;
	public int genericBrainInterval = 2;
	public int genericWakeRadius = 24;
	public int genericStationaryTicks = 60;
	public int genericStationaryInterval = 6;

	// GoalSelector AI (classic mobs)
	public boolean optimizeGoalSelector = true;
	public boolean enableGoalAiThrottling = true;
	public int goalAiInterval = 4;
	public int goalAiWakeRadius = 16;

	// Hoppers
	public boolean enableHopperOptimization = true;
	public boolean optimizeHopperEmptyCheck = true;
	public int hopperIdleCooldown = 4;

	// Hopper Minecarts
	public boolean enableMinecartHopperOptimization = true;
	public int minecartHopperIdleInterval = 3;

	// Entity Collisions / Push
	public boolean optimizeHardEntityCollisions = true;
	public boolean enableEntityPushOptimization = true;
	public boolean enableEarlyAbortPushLookup = true;
	public boolean enableWaterMobPushThrottling = true;
	public int maxEntityCollisionsPerTick = 8;
	public int stationaryPushCheckInterval = 2;

	// Stationary Entity Physics
	public boolean enableStationaryPhysicsOptimization = true;
	public int stationaryMobPhysicsInterval = 4;
	public int stationaryMinecartPhysicsInterval = 6;

	public static TungstenConfig get() {
		return instance;
	}

	public static TungstenConfig load() {
		if (Files.exists(CONFIG_PATH)) {
			try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
				TungstenConfig loaded = GSON.fromJson(reader, TungstenConfig.class);
				if (loaded != null) {
					loaded.sanitize();
					instance = loaded;
					return instance;
				}
			} catch (Exception e) {
				TungstenMod.LOGGER.warn("Failed to read tungsten.json; using defaults.", e);
			}
		}

		instance = new TungstenConfig();
		instance.applyPreset(TungstenPreset.BALANCED);
		instance.save();
		return instance;
	}

	public void save() {
		this.sanitize();
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			TungstenMod.LOGGER.error("Failed to save tungsten.json", e);
		}
	}

	public void sanitize() {
		if (this.preset == null) {
			this.preset = TungstenPreset.BALANCED;
		}
		this.villagerBrainInterval = Math.max(1, this.villagerBrainInterval);
		this.villagerWakeRadius = Math.max(0, this.villagerWakeRadius);
		if (this.villagerStationaryTicks <= 0) {
			this.villagerStationaryTicks = 60;
		}
		this.villagerStationaryInterval = Math.max(1, this.villagerStationaryInterval);
		this.wardenBrainInterval = Math.max(1, this.wardenBrainInterval);
		this.wardenWakeRadius = Math.max(0, this.wardenWakeRadius);
		this.genericBrainInterval = Math.max(1, this.genericBrainInterval);
		this.genericWakeRadius = Math.max(0, this.genericWakeRadius);
		if (this.genericStationaryTicks <= 0) {
			this.genericStationaryTicks = 60;
		}
		this.genericStationaryInterval = Math.max(1, this.genericStationaryInterval);
		this.goalAiInterval = Math.max(1, this.goalAiInterval);
		this.goalAiWakeRadius = Math.max(0, this.goalAiWakeRadius);
		this.hopperIdleCooldown = Math.max(1, this.hopperIdleCooldown);
		this.minecartHopperIdleInterval = Math.max(1, this.minecartHopperIdleInterval);
		this.maxEntityCollisionsPerTick = Math.max(0, this.maxEntityCollisionsPerTick);
		this.stationaryPushCheckInterval = Math.max(1, this.stationaryPushCheckInterval);
		this.stationaryMobPhysicsInterval = Math.max(1, this.stationaryMobPhysicsInterval);
		this.stationaryMinecartPhysicsInterval = Math.max(1, this.stationaryMinecartPhysicsInterval);
	}

	public void applyPreset(TungstenPreset targetPreset) {
		this.preset = targetPreset;
		switch (targetPreset) {
			case VANILLA_SAFE -> {
				this.optimizeBrainIteration = true;
				this.enableBrainThrottling = false;
				this.villagerBrainInterval = 1;
				this.villagerWakeRadius = 8;
				this.villagerStationaryTicks = 60;
				this.villagerStationaryInterval = 1;
				this.wardenBrainInterval = 1;
				this.wardenWakeRadius = 24;
				this.genericBrainInterval = 1;
				this.genericWakeRadius = 24;
				this.genericStationaryTicks = 60;
				this.genericStationaryInterval = 1;
				this.optimizeGoalSelector = true;
				this.enableGoalAiThrottling = false;
				this.goalAiInterval = 1;
				this.goalAiWakeRadius = 16;
				this.enableHopperOptimization = false;
				this.optimizeHopperEmptyCheck = true;
				this.hopperIdleCooldown = 1;
				this.enableMinecartHopperOptimization = false;
				this.minecartHopperIdleInterval = 1;
				this.optimizeHardEntityCollisions = true;
				this.enableEntityPushOptimization = false;
				this.enableEarlyAbortPushLookup = false;
				this.enableWaterMobPushThrottling = false;
				this.maxEntityCollisionsPerTick = 0;
				this.stationaryPushCheckInterval = 1;
				this.enableStationaryPhysicsOptimization = false;
				this.stationaryMobPhysicsInterval = 1;
				this.stationaryMinecartPhysicsInterval = 1;
			}
			case BALANCED -> {
				this.optimizeBrainIteration = true;
				this.enableBrainThrottling = true;
				this.villagerBrainInterval = 4;
				this.villagerWakeRadius = 6;
				this.villagerStationaryTicks = 60;
				this.villagerStationaryInterval = 8;
				this.wardenBrainInterval = 6;
				this.wardenWakeRadius = 24;
				this.genericBrainInterval = 2;
				this.genericWakeRadius = 24;
				this.genericStationaryTicks = 60;
				this.genericStationaryInterval = 6;
				this.optimizeGoalSelector = true;
				this.enableGoalAiThrottling = true;
				this.goalAiInterval = 4;
				this.goalAiWakeRadius = 16;
				this.enableHopperOptimization = true;
				this.optimizeHopperEmptyCheck = true;
				this.hopperIdleCooldown = 4;
				this.enableMinecartHopperOptimization = true;
				this.minecartHopperIdleInterval = 3;
				this.optimizeHardEntityCollisions = true;
				this.enableEntityPushOptimization = true;
				this.enableEarlyAbortPushLookup = true;
				this.enableWaterMobPushThrottling = true;
				this.maxEntityCollisionsPerTick = 8;
				this.stationaryPushCheckInterval = 2;
				this.enableStationaryPhysicsOptimization = true;
				this.stationaryMobPhysicsInterval = 4;
				this.stationaryMinecartPhysicsInterval = 6;
			}
			case AGGRESSIVE -> {
				this.optimizeBrainIteration = true;
				this.enableBrainThrottling = true;
				this.villagerBrainInterval = 8;
				this.villagerWakeRadius = 6;
				this.villagerStationaryTicks = 40;
				this.villagerStationaryInterval = 16;
				this.wardenBrainInterval = 12;
				this.wardenWakeRadius = 24;
				this.genericBrainInterval = 4;
				this.genericWakeRadius = 24;
				this.genericStationaryTicks = 40;
				this.genericStationaryInterval = 12;
				this.optimizeGoalSelector = true;
				this.enableGoalAiThrottling = true;
				this.goalAiInterval = 8;
				this.goalAiWakeRadius = 16;
				this.enableHopperOptimization = true;
				this.optimizeHopperEmptyCheck = true;
				this.hopperIdleCooldown = 8;
				this.enableMinecartHopperOptimization = true;
				this.minecartHopperIdleInterval = 6;
				this.optimizeHardEntityCollisions = true;
				this.enableEntityPushOptimization = true;
				this.enableEarlyAbortPushLookup = true;
				this.enableWaterMobPushThrottling = true;
				this.maxEntityCollisionsPerTick = 4;
				this.stationaryPushCheckInterval = 4;
				this.enableStationaryPhysicsOptimization = true;
				this.stationaryMobPhysicsInterval = 8;
				this.stationaryMinecartPhysicsInterval = 12;
			}
		}
		this.sanitize();
	}
}
