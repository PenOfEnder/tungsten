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
		LOGGER.info("Tungsten initialized with preset '{}' (brainCache={}, brainThrottle={}, goalCache={}, goalThrottle={}, hardCollisions={}, earlyAbortPush={}, hopper={}, hopperEmptyFast={}, minecart={}, entityPush={}, waterMobPush={}, stationaryPhysics={})",
			config.preset.id(),
			config.optimizeBrainIteration,
			config.enableBrainThrottling,
			config.optimizeGoalSelector,
			config.enableGoalAiThrottling,
			config.optimizeHardEntityCollisions,
			config.enableEarlyAbortPushLookup,
			config.enableHopperOptimization,
			config.optimizeHopperEmptyCheck,
			config.enableMinecartHopperOptimization,
			config.enableEntityPushOptimization,
			config.enableWaterMobPushThrottling,
			config.enableStationaryPhysicsOptimization
		);
	}
}
