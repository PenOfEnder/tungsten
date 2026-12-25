package com.tungsten;

import com.tungsten.command.TungstenCommand;
import com.tungsten.config.TungstenConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TungstenMod implements ModInitializer {
	public static final String MOD_ID = "tungsten";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		TungstenConfig config = TungstenConfig.load();
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			TungstenCommand.register(dispatcher)
		);
		LOGGER.info("Tungsten initialized with preset '{}' (brainCache={}, brainThrottle={}, hopper={}, minecart={}, entityPush={}, stationaryPhysics={})",
			config.preset.id(),
			config.optimizeBrainIteration,
			config.enableBrainThrottling,
			config.enableHopperOptimization,
			config.enableMinecartHopperOptimization,
			config.enableEntityPushOptimization,
			config.enableStationaryPhysicsOptimization
		);
	}
}
