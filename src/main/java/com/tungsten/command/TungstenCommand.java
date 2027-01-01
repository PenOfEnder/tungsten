package com.tungsten.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tungsten.config.TungstenConfig;
import com.tungsten.config.TungstenPreset;
import com.tungsten.metrics.TungstenStats;
import java.util.Locale;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class TungstenCommand {
	private static final String[] MODULES = {
		"brain_cache",
		"brain_throttle",
		"goal_cache",
		"goal_throttle",
		"hopper",
		"hopper_empty_fast",
		"minecart_hopper",
		"hard_collisions",
		"entity_push",
		"early_abort_push",
		"water_mob_push",
		"stationary_physics"
	};

	private TungstenCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> presetNode = Commands.literal("preset");
		for (TungstenPreset preset : TungstenPreset.values()) {
			presetNode.then(Commands.literal(preset.id())
				.executes(ctx -> setPreset(ctx.getSource(), preset)));
		}

		LiteralArgumentBuilder<CommandSourceStack> toggleNode = Commands.literal("toggle");
		for (String module : MODULES) {
			toggleNode.then(Commands.literal(module)
				.executes(ctx -> toggleModule(ctx.getSource(), module)));
		}

		dispatcher.register(Commands.literal("tungsten")
			.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.then(Commands.literal("status")
				.executes(ctx -> showStatus(ctx.getSource())))
			.then(presetNode)
			.then(toggleNode)
			.then(Commands.literal("stats")
				.executes(ctx -> showStats(ctx.getSource()))
				.then(Commands.literal("reset")
					.executes(ctx -> resetStats(ctx.getSource()))))
			.then(Commands.literal("reload")
				.executes(ctx -> reloadConfig(ctx.getSource())))
		);
	}

	private static int showStatus(CommandSourceStack source) {
		TungstenConfig cfg = TungstenConfig.get();
		String msg = String.format(
			Locale.ROOT,
			"[Tungsten] Preset: %s%n"
				+ "  brain_cache: %s | brain_throttle: %s (villager=%dt/r%d/confined=%dt@%dt, warden=%dt/r%d, generic=%dt/r%d/confined=%dt@%dt)%n"
				+ "  goal_cache: %s | goal_throttle: %s (interval=%dt, wakeRadius=%d)%n"
				+ "  hopper: %s (idleCooldown=%dt) | hopper_empty_fast: %s%n"
				+ "  minecart_hopper: %s (idleInterval=%dt)%n"
				+ "  hard_collisions: %s | entity_push: %s (maxPerTick=%d, stationaryInterval=%dt, earlyAbort=%s) | water_mob_push: %s%n"
				+ "  stationary_physics: %s (mobInterval=%dt, minecartInterval=%dt)",
			cfg.preset.id(),
			onOff(cfg.optimizeBrainIteration),
			onOff(cfg.enableBrainThrottling),
			cfg.villagerBrainInterval, cfg.villagerWakeRadius, cfg.villagerStationaryInterval, cfg.villagerStationaryTicks,
			cfg.wardenBrainInterval, cfg.wardenWakeRadius,
			cfg.genericBrainInterval, cfg.genericWakeRadius, cfg.genericStationaryInterval, cfg.genericStationaryTicks,
			onOff(cfg.optimizeGoalSelector),
			onOff(cfg.enableGoalAiThrottling), cfg.goalAiInterval, cfg.goalAiWakeRadius,
			onOff(cfg.enableHopperOptimization), cfg.hopperIdleCooldown, onOff(cfg.optimizeHopperEmptyCheck),
			onOff(cfg.enableMinecartHopperOptimization), cfg.minecartHopperIdleInterval,
			onOff(cfg.optimizeHardEntityCollisions),
			onOff(cfg.enableEntityPushOptimization), cfg.maxEntityCollisionsPerTick, cfg.stationaryPushCheckInterval,
			onOff(cfg.enableEarlyAbortPushLookup),
			onOff(cfg.enableWaterMobPushThrottling),
			onOff(cfg.enableStationaryPhysicsOptimization), cfg.stationaryMobPhysicsInterval, cfg.stationaryMinecartPhysicsInterval
		);
		source.sendSuccess(() -> Component.literal(msg), false);
		return 1;
	}

	private static int setPreset(CommandSourceStack source, TungstenPreset preset) {
		TungstenConfig cfg = TungstenConfig.get();
		cfg.applyPreset(preset);
		cfg.save();
		source.sendSuccess(() -> Component.literal("[Tungsten] Applied preset '" + preset.id() + "' and saved config/tungsten.json."), true);
		return showStatus(source);
	}

	private static int toggleModule(CommandSourceStack source, String module) {
		TungstenConfig cfg = TungstenConfig.get();
		boolean newValue;
		switch (module) {
			case "brain_cache" -> {
				cfg.optimizeBrainIteration = !cfg.optimizeBrainIteration;
				newValue = cfg.optimizeBrainIteration;
			}
			case "brain_throttle" -> {
				cfg.enableBrainThrottling = !cfg.enableBrainThrottling;
				newValue = cfg.enableBrainThrottling;
			}
			case "goal_cache" -> {
				cfg.optimizeGoalSelector = !cfg.optimizeGoalSelector;
				newValue = cfg.optimizeGoalSelector;
			}
			case "goal_throttle" -> {
				cfg.enableGoalAiThrottling = !cfg.enableGoalAiThrottling;
				newValue = cfg.enableGoalAiThrottling;
			}
			case "hopper" -> {
				cfg.enableHopperOptimization = !cfg.enableHopperOptimization;
				newValue = cfg.enableHopperOptimization;
			}
			case "hopper_empty_fast" -> {
				cfg.optimizeHopperEmptyCheck = !cfg.optimizeHopperEmptyCheck;
				newValue = cfg.optimizeHopperEmptyCheck;
			}
			case "minecart_hopper" -> {
				cfg.enableMinecartHopperOptimization = !cfg.enableMinecartHopperOptimization;
				newValue = cfg.enableMinecartHopperOptimization;
			}
			case "hard_collisions" -> {
				cfg.optimizeHardEntityCollisions = !cfg.optimizeHardEntityCollisions;
				newValue = cfg.optimizeHardEntityCollisions;
			}
			case "entity_push" -> {
				cfg.enableEntityPushOptimization = !cfg.enableEntityPushOptimization;
				newValue = cfg.enableEntityPushOptimization;
			}
			case "early_abort_push" -> {
				cfg.enableEarlyAbortPushLookup = !cfg.enableEarlyAbortPushLookup;
				newValue = cfg.enableEarlyAbortPushLookup;
			}
			case "water_mob_push" -> {
				cfg.enableWaterMobPushThrottling = !cfg.enableWaterMobPushThrottling;
				newValue = cfg.enableWaterMobPushThrottling;
			}
			case "stationary_physics" -> {
				cfg.enableStationaryPhysicsOptimization = !cfg.enableStationaryPhysicsOptimization;
				newValue = cfg.enableStationaryPhysicsOptimization;
			}
			default -> {
				source.sendFailure(Component.literal("[Tungsten] Unknown module '" + module + "'."));
				return 0;
			}
		}
		cfg.save();
		source.sendSuccess(() -> Component.literal("[Tungsten] Module '" + module + "' is now " + onOff(newValue) + "."), true);
		return 1;
	}

	private static int showStats(CommandSourceStack source) {
		double seconds = TungstenStats.elapsedMillis() / 1000.0D;
		long brainSkipped = TungstenStats.BRAIN_IDLE_TICKS_SKIPPED.sum();
		long brainCached = TungstenStats.BRAIN_CACHED_ITERATIONS.sum();
		long villagerConfined = TungstenStats.VILLAGER_CONFINED_TICKS_SKIPPED.sum();
		long goalEmptyExits = TungstenStats.GOAL_EMPTY_FAST_EXITS.sum();
		long goalSkipped = TungstenStats.GOAL_AI_TICKS_SKIPPED.sum();
		long hopperSleeps = TungstenStats.HOPPER_IDLE_SLEEPS.sum();
		long hopperWakes = TungstenStats.HOPPER_INSTANT_WAKES.sum();
		long hopperEmptyFast = TungstenStats.HOPPER_EMPTY_FAST_CHECKS.sum();
		long cartSkipped = TungstenStats.MINECART_SCANS_SKIPPED.sum();
		long pushSkipped = TungstenStats.ENTITY_PUSH_CHECKS_SKIPPED.sum();
		long pushCapped = TungstenStats.ENTITY_DO_PUSH_CAPPED.sum();
		long hardFast = TungstenStats.HARD_COLLISION_FAST_LOOKUPS.sum();
		long pushAborts = TungstenStats.PUSH_LOOKUP_EARLY_ABORTS.sum();
		long mobTravelSkipped = TungstenStats.STATIONARY_MOB_TRAVEL_SKIPPED.sum();
		long cartPhysicsSkipped = TungstenStats.STATIONARY_MINECART_PHYSICS_SKIPPED.sum();
		long itemChecksSkipped = TungstenStats.STATIONARY_ITEM_CHECKS_SKIPPED.sum();

		String msg = String.format(
			Locale.ROOT,
			"[Tungsten] Stats (elapsed: %.1fs)%n"
				+ "  brain_cached_iters: %,d (%,.1f/s) | brain_idle_skipped: %,d (%,.1f/s) | villager_confined: %,d (%,.1f/s)%n"
				+ "  goal_empty_exits: %,d (%,.1f/s) | goal_ai_skipped: %,d (%,.1f/s)%n"
				+ "  hopper_idle_sleeps: %,d (%,.1f/s) | instant_wakes: %,d | empty_fast: %,d (%,.1f/s)%n"
				+ "  minecart_scans_skipped: %,d (%,.1f/s)%n"
				+ "  hard_collision_fast: %,d (%,.1f/s) | push_early_aborts: %,d (%,.1f/s)%n"
				+ "  entity_push_skipped: %,d (%,.1f/s) | doPush_capped: %,d (%,.1f/s)%n"
				+ "  stationary_mob_travel: %,d (%,.1f/s) | minecart_physics: %,d (%,.1f/s) | item_checks: %,d (%,.1f/s)",
			seconds,
			brainCached, brainCached / seconds,
			brainSkipped, brainSkipped / seconds,
			villagerConfined, villagerConfined / seconds,
			goalEmptyExits, goalEmptyExits / seconds,
			goalSkipped, goalSkipped / seconds,
			hopperSleeps, hopperSleeps / seconds, hopperWakes,
			hopperEmptyFast, hopperEmptyFast / seconds,
			cartSkipped, cartSkipped / seconds,
			hardFast, hardFast / seconds,
			pushAborts, pushAborts / seconds,
			pushSkipped, pushSkipped / seconds,
			pushCapped, pushCapped / seconds,
			mobTravelSkipped, mobTravelSkipped / seconds,
			cartPhysicsSkipped, cartPhysicsSkipped / seconds,
			itemChecksSkipped, itemChecksSkipped / seconds
		);
		source.sendSuccess(() -> Component.literal(msg), false);
		return 1;
	}

	private static int resetStats(CommandSourceStack source) {
		TungstenStats.reset();
		source.sendSuccess(() -> Component.literal("[Tungsten] Stats reset."), true);
		return 1;
	}

	private static int reloadConfig(CommandSourceStack source) {
		TungstenConfig cfg = TungstenConfig.load();
		source.sendSuccess(() -> Component.literal("[Tungsten] Reloaded config/tungsten.json (preset: " + cfg.preset.id() + ")."), true);
		return showStatus(source);
	}

	private static String onOff(boolean value) {
		return value ? "ON" : "OFF";
	}
}
