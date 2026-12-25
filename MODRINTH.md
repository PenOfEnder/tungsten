# Modrinth Listing — Tungsten

## Basic Info

- **Project Name:** `Tungsten`
- **Slug (suggested):** `tungsten-opt`
- **Summary (short description):**
  `Cuts server MSPT in half for Minecraft 26.4.1+ — optimizes Brain AI, Hoppers, Minecarts & dense collisions with native Sodium UI.`
- **License:** `MIT`
- **Categories:** `Optimization` *(Featured)*, `Game Mechanics`, `Utility`
- **Side Support:**
  - **Client:** Optional (needed only for Singleplayer / optional config GUI)
  - **Server:** Required
- **Game Version:** `26.4.1`
- **Loader:** `Fabric`
- **Dependencies:**
  - `Fabric API` *(Required)*
  - `Sodium` *(Optional — native settings pages)*
  - `Mod Menu` *(Optional — config screen)*
- **Links:**
  - **Source code:** `https://github.com/PenOfEnder/tungsten`
  - **Issue tracker:** `https://github.com/PenOfEnder/tungsten/issues`
- **Upload File:** `build/libs/tungsten-1.2.0.jar`
- **Icon:** `src/main/resources/assets/tungsten/icon.png`

---

## Project Description (copy & paste into Modrinth)

**Tungsten** is a surgical, measurable server-side optimization mod for **Minecraft Java `26.4.1+` (Fabric)** designed around real bottlenecks captured with **Spark**: `Brain` AI (villagers, wardens, trading halls, mob switches), hoppers, hopper minecarts, dense entity collisions, and stationary entity physics.

No `@Overwrite`, no `@Redirect`, no placebo tweaks — engineered to stack cleanly alongside **Sodium**, **Iris**, **C2ME**, **FerriteCore**, **ModernFix**, **Carpet**, **Carpet-Extra**, **Tweakeroo**, and **Fabric Transfer API**.

---

### Real Spark Benchmarks (`26.4.1`, ~690–750 Entities)

Measured on the exact same singleplayer world containing **92 wool-farm hopper minecarts**, **83 wardens**, **21–49 villagers**, and dense farms on a Ryzen 7 7435HS (202 mods, `balanced` preset, G1GC):

| Metric | Vanilla ([OR0o7I25id](https://spark.lucko.me/OR0o7I25id)) | Tungsten `1.0.0` ([zWcgHIfR4s](https://spark.lucko.me/zWcgHIfR4s)) | **Tungsten `1.1.0`** ([Z8OQaK7E8u](https://spark.lucko.me/Z8OQaK7E8u)) | **Total Improvement** |
| --- | :---: | :---: | :---: | :---: |
| **Median MSPT** | `28.4 ms` | `18.6 ms` | **`14.2 ms`** | **−50.0%** (`−14.2 ms`) |
| **95th Percentile MSPT** | `53.3 ms` *(lag <20 TPS)* | `36.4 ms` | **`29.3 ms`** | **−45.0%** (`−24.0 ms`) |
| **Minimum MSPT** | `14.9 ms` | `10.9 ms` | **`9.76 ms`** | **−34.5%** |
| **Server Idle Headroom** | `39.15%` | `58.98%` | **`67.92%`** | **+73.5%** |
| **Active `ServerLevel.tick()`** | `56.81%` | `39.10%` | **`30.83%`** | **−45.7%** |
| **Process CPU (1m)** | `35.32%` | `24.97%` | **`24.08%`** | **−31.8%** |
| **`HopperBlockEntity.pushItemsTick()`** | `7.52%` | `1.39%` | **`1.51%`** | **−79.9%** |
| **`MinecartHopper.tick()`** | `3.44%` | `1.98%` | **`1.34%`** | **−61.0%** |
| **`Villager.tick()` total** | `12.38%` | `12.05%` | **`6.40%`** | **−48.3%** |
| **`Warden.tick()` (83 wardens)** | `6.08%` | `3.72%` | **`3.35%`** | **−44.9%** |
| **`Entity.move()` / `BlockCollisions`** | `8.31%` / `4.61%` | — | **`3.78%` / `2.14%`** | **−54.5% / −53.6%** |

---

### Optimization Modules

- **Brain Behavior Cache (`brain_cache`)** — Replaces nested map/set iteration and temporary `ArrayList` allocations inside `Brain.startEachNonRunningBehavior()` and `Brain.tickEachRunningBehavior()` with a cached flat array in priority order. 100% vanilla-safe.
- **Smart Brain Throttling (`brain_throttle`)** — Reduces sensor and new-behavior evaluation frequency on idle mobs while keeping memory expirations and already-running behaviors active every tick.
  - Detects confined/stationary villagers (e.g., trading halls) and throttles them gently while waking immediately on trade, sleep, or damage.
  - Keeps calm wardens (e.g., mob switches) lightweight and wakes immediately on anger, target, damage, or nearby players.
- **Hopper Idle Sleep (`hopper`)** — Gives idle hoppers a short configurable sleep cooldown when they neither moved nor sucked an item, waking **instantaneously (0-tick delay)** when an item lands inside via `entityInside`. Active item transfers still use the vanilla 8-tick cooldown.
- **Hopper Minecart Idle Throttle (`minecart_hopper`)** — Spaces out `suckInItems()` checks on stationary hopper minecarts with no recent pickups. Moving or actively collecting carts scan every tick.
- **Dense Entity Push Cap (`entity_push`)** — Caps per-tick `doPush()` calls in crowded farms to avoid $O(n^2)$ spikes while preserving vanilla `maxEntityCramming` damage, and spaces push checks on calm stationary mobs.
- **Stationary Physics Fast-Path (`stationary_physics`)** — Skips redundant `travelInAir()` and off-rail `OldMinecartBehavior.tick()` updates for completely stationary mobs and off-rail minecarts resting on solid blocks. Item pickup stays active.

---

### Presets (`config/tungsten.json`)

| Preset | Villager / Confined / Warden / Generic | Hopper | Minecart | Push (`max`/`stat`) | Stationary Physics (`mob`/`cart`) |
| --- | :---: | :---: | :---: | :---: | :---: |
| `vanilla_safe` | OFF (`1/1/1/1`) | OFF (`1`) | OFF (`1`) | OFF (`0`/`1`) | OFF (`1`/`1`) |
| **`balanced`** *(default)* | `4t / 8t@60t / 6t / 2t` (`r6`) | `4t` | `3t` | `8` / `2t` | `4t` / `6t` |
| `aggressive` | `8t / 16t@40t / 12t / 4t` (`r6`) | `8t` | `6t` | `4` / `4t` | `8t` / `12t` |

---

### Native UI & Commands

- **Sodium Integration (optional):** Full **Brain AI** and **Farms & Physics** pages directly inside Sodium's Video Settings when Sodium `0.9.4+` is installed.
- **Mod Menu Integration (optional):** Dedicated config screen with instant **Vanilla Safe / Balanced / Aggressive** preset buttons and live module toggles.
- **Commands (OP / GM):**
  - `/tungsten status` — active preset and module states
  - `/tungsten preset <vanilla_safe|balanced|aggressive>` — switch preset live and save
  - `/tungsten toggle <module>` — toggle any individual module live
  - `/tungsten stats [reset]` — view saved operations per second for Spark A/B testing
  - `/tungsten reload` — reload `config/tungsten.json`

### Requirements

- Minecraft Java `>=26.4.1`
- Fabric Loader `>=0.20.1`
- Fabric API *(required)*
- Java `25`
- Sodium `>=0.9.4` & Mod Menu *(optional, for in-game GUI)*
