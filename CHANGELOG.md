# Changelog

## 1.3.0

- Added `GoalSelectorMixin` (`goal_cache`, enabled in all presets including `vanilla_safe`): skips empty `GoalSelector` updates on Brain-only mobs (villagers, wardens) and caches active goals in a flat array for allocation-free iteration.
- Added `MobGoalAiMixin` (`goal_throttle`): spaces out `GoalSelector.tick()` evaluations on calm distant classic mobs (sheep, zombies, horses, bats, etc.) while keeping active goals running (`tickRunningGoals(false)`). Wakes immediately on damage, target, navigation, water, aggression, vehicle, or nearby players.
- Added calm water-mob push throttling (`water_mob_push`) in `LivingEntityMixin`: spaces out `pushEntities()` checks on calm mobs floating in water (e.g., mob switches) when no players are within 24 blocks, while keeping `maxEntityCramming` and combat instant.
- Updated `OldMinecartBehaviorMixin` so stationary off-rail minecarts carrying non-player mobs (e.g., villagers) also benefit from `stationaryMinecartPhysicsInterval`.
- Added Tweakeroo-safe `HopperBlockEntity.inventoryFull()` empty-slot fast-check (`hopper_empty_fast`, enabled in all presets including `vanilla_safe`): uses an indexed loop to exit early when any slot is empty, falling through to vanilla when full so shulker stack-size hooks stay untouched.
- Exposed new options in Sodium config pages, Mod Menu screen, translations (`en_us`, `es_mx`, `es_es`), `/tungsten status`, `/tungsten toggle`, and `/tungsten stats`.

## 1.2.0

- Added native **Sodium** (`0.9.4+mc26.4`) config screen integration (`Brain AI` and `Farms & Physics` pages with full tooltips and impact badges).
- Added optional **Mod Menu** config screen (`TungstenConfigScreen`) with instant preset buttons (`Vanilla Safe`, `Balanced`, `Aggressive`) and module toggles.
- Added English (`en_us`) and Spanish (`es_mx`, `es_es`) translations.
- Added official **Tungsten** mod icon (`assets/tungsten/icon.png`).
- Added optional `sodium` and `modmenu` `compileOnly` dependencies — neither is required at runtime, and dedicated servers never load client UI classes.

## 1.1.0

- Added confined/stationary villager detection in `BrainMixin` (`villagerStationaryTicks=60`, `villagerStationaryInterval=8` in `balanced`), waking immediately on trade, sleep, or damage.
- Added stationary mob physics fast-path (`LivingEntityMixin.travelInAir`) for calm mobs resting on solid ground.
- Added stationary off-rail minecart physics fast-path (`OldMinecartBehaviorMixin.tick`), keeping hopper minecart item pickup unaffected.
- Added `/tungsten toggle stationary_physics` and new stats (`villager_confined`, `stationary_mob_travel_skipped`, `minecart_physics_skipped`).

## 1.0.0

- Initial release for Minecraft Java `26.4.1+` (Fabric Loader `>=0.20.1`, Java `25`, Fabric API required).
- Flat cached `Brain` behavior array (`brain_cache`) eliminating nested map/set iteration and `ArrayList` allocations.
- Smart `Brain` throttling (`brain_throttle`) for idle villagers, wardens, and generic Brain mobs.
- Idle hopper sleep (`hopper`) with 0-tick instant wake on `entityInside`.
- Stationary idle hopper minecart scan throttling (`minecart_hopper`).
- Dense entity push cap and stationary push interval (`entity_push`), preserving vanilla `maxEntityCramming`.
- JSON configuration (`config/tungsten.json`), 3 presets (`vanilla_safe`, `balanced`, `aggressive`), live `/tungsten` commands, and Spark-friendly counters.
