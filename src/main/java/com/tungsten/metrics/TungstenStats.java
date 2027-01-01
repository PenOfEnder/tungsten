package com.tungsten.metrics;

import java.util.concurrent.atomic.LongAdder;

public final class TungstenStats {
	private static volatile long startTimeMillis = System.currentTimeMillis();

	public static final LongAdder BRAIN_IDLE_TICKS_SKIPPED = new LongAdder();
	public static final LongAdder BRAIN_CACHED_ITERATIONS = new LongAdder();
	public static final LongAdder VILLAGER_CONFINED_TICKS_SKIPPED = new LongAdder();
	public static final LongAdder GOAL_EMPTY_FAST_EXITS = new LongAdder();
	public static final LongAdder GOAL_AI_TICKS_SKIPPED = new LongAdder();
	public static final LongAdder HOPPER_IDLE_SLEEPS = new LongAdder();
	public static final LongAdder HOPPER_INSTANT_WAKES = new LongAdder();
	public static final LongAdder HOPPER_EMPTY_FAST_CHECKS = new LongAdder();
	public static final LongAdder MINECART_SCANS_SKIPPED = new LongAdder();
	public static final LongAdder ENTITY_PUSH_CHECKS_SKIPPED = new LongAdder();
	public static final LongAdder ENTITY_DO_PUSH_CAPPED = new LongAdder();
	public static final LongAdder HARD_COLLISION_FAST_LOOKUPS = new LongAdder();
	public static final LongAdder PUSH_LOOKUP_EARLY_ABORTS = new LongAdder();
	public static final LongAdder STATIONARY_MOB_TRAVEL_SKIPPED = new LongAdder();
	public static final LongAdder STATIONARY_MINECART_PHYSICS_SKIPPED = new LongAdder();
	public static final LongAdder STATIONARY_ITEM_CHECKS_SKIPPED = new LongAdder();

	private TungstenStats() {
	}

	public static long elapsedMillis() {
		return Math.max(1L, System.currentTimeMillis() - startTimeMillis);
	}

	public static void reset() {
		BRAIN_IDLE_TICKS_SKIPPED.reset();
		BRAIN_CACHED_ITERATIONS.reset();
		VILLAGER_CONFINED_TICKS_SKIPPED.reset();
		GOAL_EMPTY_FAST_EXITS.reset();
		GOAL_AI_TICKS_SKIPPED.reset();
		HOPPER_IDLE_SLEEPS.reset();
		HOPPER_INSTANT_WAKES.reset();
		HOPPER_EMPTY_FAST_CHECKS.reset();
		MINECART_SCANS_SKIPPED.reset();
		ENTITY_PUSH_CHECKS_SKIPPED.reset();
		ENTITY_DO_PUSH_CAPPED.reset();
		HARD_COLLISION_FAST_LOOKUPS.reset();
		PUSH_LOOKUP_EARLY_ABORTS.reset();
		STATIONARY_MOB_TRAVEL_SKIPPED.reset();
		STATIONARY_MINECART_PHYSICS_SKIPPED.reset();
		STATIONARY_ITEM_CHECKS_SKIPPED.reset();
		startTimeMillis = System.currentTimeMillis();
	}
}
