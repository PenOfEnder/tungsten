# Tungsten

Mod de optimización de servidor (y un jugador) para **Fabric** en **Minecraft Java 26.4.1+**, diseñado directamente sobre cuellos de botella reales medidos con **Spark**: IA `Brain` (aldeanos, wardens y otros mobs), tolvas (`HopperBlockEntity`), vagonetas con tolva (`MinecartHopper`) y colisiones densas entre entidades.

Diseñado para convivir **sin conflictos** con **Sodium**, **Iris**, **C2ME**, **FerriteCore**, **ModernFix**, **Carpet**, **Carpet-Extra**, **Tweakeroo** y **Fabric Transfer API** (no usa `@Overwrite` ni `@Redirect`).

## Módulos de optimización

1. **Brain AI — Caché plana (`brain_cache`)**
   - Sustituye las iteraciones anidadas de mapas/sets y la creación de listas temporales (`getRunningBehaviors()`) en `Brain.startEachNonRunningBehavior()` y `Brain.tickEachRunningBehavior()` por un arreglo plano cacheado en orden de prioridad.
   - 100% seguro y fiel a vanilla; reduce uso de CPU y basura en GC.
2. **Brain AI — Throttling inteligente + aldeanos confinados (`brain_throttle`)**
   - Espacia la evaluación de sensores y arranque de nuevos comportamientos en mobs inactivos/lejanos, manteniendo siempre activos `forgetOutdatedMemories()` y los comportamientos que ya están corriendo.
   - **Aldeanos confinados (`villagerStationaryTicks` / `villagerStationaryInterval`):** si un aldeano lleva tiempo sin cambiar de bloque (p. ej. trading hall), se regula incluso si hay un jugador pasando cerca o tiene navegación trabada, despertando al instante al comerciar, dormir, recibir daño o moverse.
   - **Nunca** frena a un aldeano que está comerciando, durmiendo o herido, ni a un warden enfadado, con objetivo, herido o con un jugador cerca (`wardenWakeRadius`).
3. **Tolvas (`hopper`)**
   - Cuando una tolva termina un intento sin mover ni absorber ningún ítem, entra en un reposo corto (`hopperIdleCooldown` ticks) en lugar de re-escanear contenedores y entidades en cada tick.
   - Si un ítem cae encima (`entityInside`), la tolva **despierta al instante (0 ticks de retraso)**. Cuando mueve ítems, usa el cooldown vanilla de 8 ticks.
4. **Vagonetas con tolva (`minecart_hopper`)**
   - Las vagonetas con tolva detenidas y vacías de actividad espacian su escaneo `suckInItems()` según `minecartHopperIdleInterval`.
   - En cuanto se mueven o recogen un ítem, vuelven a escanear en cada tick.
5. **Colisiones densas (`entity_push`)**
   - Limita el número de llamadas `doPush()` por entidad y tick (`maxEntityCollisionsPerTick`) para evitar el costo $O(n^2)$ en corrales o granjas muy densas, manteniendo intacto el daño vanilla por `maxEntityCramming`.
   - Espacia `pushEntities()` en entidades quietas y no congestionadas (`stationaryPushCheckInterval`).
6. **Física estacionaria de mobs y vagonetas (`stationary_physics`)**
   - En `LivingEntity.travelInAir()`, evita recalcular fricción/colisión completa en mobs inmóviles sobre suelo sólido (sin input de movimiento, en tierra, sin agua/lava/levitación/caída lenta/slime/miel).
   - En `OldMinecartBehavior.tick()`, espacia la física de vagonetas detenidas **fuera de rieles** sobre suelo sólido; la recolección de ítems en `MinecartHopper` sigue corriendo normalmente.

- **Índice de colisiones sólidas (`hard_collisions`, incluido en `vanilla_safe`):** mantiene por `EntitySection` solo las entidades sólidas (barcos, shulkers, etc.) para eliminar el escaneo $O(n^2)$ de `getEntityCollisions()` y `ItemEntity.noEntityCollision()` en granjas densas (silverfish, slimes, armadillos, ítems).
- **Aborto temprano en empuje (`early_abort_push`):** detiene el escaneo de `getPushableEntities()` en cuanto junta suficientes entidades para `maxEntityCramming`.
- **Mobs Brain confinados (`genericStationaryTicks` / `genericStationaryInterval`):** regula mobs Brain quietos en cámaras de granja (armadillos, allays) igual que a los aldeanos.
- **Fast-path de ítems quietos en suelo seco (`ItemEntityMixin`):** evita `Level.noCollision()` redundantes en ítems inmóviles fuera de agua/lava (sin tocar `mergeWithNeighbours` ni `tweakeroo`).
- **GoalSelector Fast-Path (`goal_cache`, incluido en `vanilla_safe`):** salta `GoalSelector` vacíos (mobs que solo usan `Brain` como aldeanos y wardens) y cachea las metas activas en un arreglo plano.
- **Throttling de IA clásica (`goal_throttle`):** espacia evaluaciones `GoalSelector` en mobs calmados y lejanos (ovejas, zombies, caballos, murciélagos, etc.), despertando al instante al recibir daño, tener objetivo, navegar o con jugadores cerca.
- **Empuje calmado en agua (`water_mob_push`):** espacia `pushEntities()` en mobs calmados flotando en agua (p. ej. mob switches) sin jugadores cerca, manteniendo `maxEntityCramming`.
- **Fast-check de tolva vacía (`hopper_empty_fast`, incluido en `vanilla_safe`):** bucle indexado en `HopperBlockEntity.inventoryFull()` sin iterador cuando hay algún hueco libre (100% compatible con Tweakeroo/Carpet cuando está llena).

## Benchmarks reales con Spark (`26.4.1`, ~690–750 entidades)

Medidos en el mismo mundo (92 vagonetas con tolva en granja de lana, 83 wardens, 21–49 aldeanos, 202 mods, perfil `balanced`, G1GC):

| Métrica | Vanilla ([OR0o7I25id](https://spark.lucko.me/OR0o7I25id)) | Tungsten `1.0.0` ([zWcgHIfR4s](https://spark.lucko.me/zWcgHIfR4s)) | **Tungsten `1.1.0`** ([Z8OQaK7E8u](https://spark.lucko.me/Z8OQaK7E8u)) | Mejora total |
| --- | :---: | :---: | :---: | :---: |
| **MSPT mediana** | `28.4 ms` | `18.6 ms` | **`14.2 ms`** | **−50.0%** |
| **MSPT p95** | `53.3 ms` | `36.4 ms` | **`29.3 ms`** | **−45.0%** |
| **MSPT mínimo** | `14.9 ms` | `10.9 ms` | **`9.76 ms`** | **−34.5%** |
| **Tolvas (`pushItemsTick`)** | `7.52%` | `1.39%` | **`1.51%`** | **−79.9%** |
| **Vagonetas (`MinecartHopper.tick`)** | `3.44%` | `1.98%` | **`1.34%`** | **−61.0%** |
| **Aldeanos (`Villager.tick`)** | `12.38%` | `12.05%` | **`6.40%`** | **−48.3%** |
| **Wardens (`Warden.tick`)** | `6.08%` | `3.72%` | **`3.35%`** | **−44.9%** |

## Interfaz visual (opcional)

- **Sodium (`>=0.9.4`):** añade las páginas **Brain AI** y **Farms & Physics** directamente dentro de los ajustes de vídeo de Sodium.
- **Mod Menu:** añade la pantalla de **Tungsten Settings** con botones instantáneos de perfiles (`Vanilla Safe`, `Balanced`, `Aggressive`) y toggles para cada módulo.
- Traducciones incluidas: `en_us`, `es_mx`, `es_es`.

Ninguno de los dos mods es obligatorio: en servidores dedicados nunca se cargan las clases cliente.

## Perfiles incluidos

| Perfil | Aldeano / Confinado / Warden / Genérico | Tolva | Vagoneta | Colisiones (`max`/`stat`) | Física est. (Mob / Cart) |
| --- | :---: | :---: | :---: | :---: | :---: |
| `vanilla_safe` | OFF (`1/1/1/1`) | OFF (`1`) | OFF (`1`) | OFF (`0` / `1`) | OFF (`1` / `1`) |
| **`balanced`** *(defecto)* | `4t / 8t@60t / 6t / 2t` (`r6` aldeano) | `4t` | `3t` | `8` / `2t` | `4t` / `6t` |
| `aggressive` | `8t / 16t@40t / 12t / 4t` (`r6` aldeano) | `8t` | `6t` | `4` / `4t` | `8t` / `12t` |

Configuración persistida en `config/tungsten.json`.

## Comandos en el juego (nivel GM / OP)

- `/tungsten status` — muestra el perfil activo y estado de cada módulo.
- `/tungsten preset <vanilla_safe|balanced|aggressive>` — cambia de perfil en vivo y guarda `config/tungsten.json`.
- `/tungsten toggle <brain_cache|brain_throttle|hopper|minecart_hopper|entity_push|stationary_physics>` — activa/desactiva un módulo al vuelo.
- `/tungsten stats` — muestra cuánto trabajo se ha ahorrado en total y por segundo.
- `/tungsten stats reset` — reinicia los contadores (ideal para pruebas A/B con Spark).
- `/tungsten reload` — recarga `config/tungsten.json` desde disco.

## Cómo medir el ahorro real con Spark

1. Entra a tu zona más pesada (trading hall, mob switch o granja de lana).
2. `/tungsten stats reset`
3. `/spark profiler start` → juega 60 segundos → `/spark profiler stop`
4. `/tungsten stats` para ver exactamente cuántas evaluaciones se ahorraron.
5. Para comparar contra vanilla puro: `/tungsten preset vanilla_safe` y repite el paso 3.

## Tip adicional para Java 25 (PrismLauncher)

En JVM args para 4 GB de RAM en Java 25:

```text
-Xms4G -Xmx4G -XX:+UseZGC -XX:+UseCompactObjectHeaders
```

## Compilar

```bash
./gradlew build
```

Salida: `build/libs/tungsten-1.4.0.jar`.

## Requisitos

- Minecraft Java `>=26.4.1`
- Java `25`
- Fabric Loader `>=0.20.1`
- Fabric API
