# Herd search: F2.13's block scans, built early

Suggested session title: "F2.13 block scans early: no server lag from walking herds"

The lead, 2026-12-24: "ensure that latency, tick rate, and lag are also under control", then "Build it now" for the water and feeder search of F2.13.
This plan takes only the block scans and the sensor offset out of F2.13. The feeder claims, queue, path budget, backoff and change map stay in F2.13.

## The fault

100 to 140 Gallimimus that walk in a regular world give server ticks of 430 to 700 ms at 95 %. A tick may take 50 ms. The flight recording (`docs/performance-baseline.md`, `.cache/codex-launch/f24-walk2.last.md`) shows for the server thread:

| Part | Share of the samples |
| --- | --- |
| Water search (`NearestWaterSourceSensor`) | 34 % |
| Feeder search (`NearestFeederSensor`) | 30 % |
| Fence scan (`NearbyBlocksSensor` of SmartBrainLib) | 8 % |
| Collision | 8 % |
| All behaviours | 3 % |
| Paths | 3 % |

1. Each search reads 41 x 41 x 41 = 68,921 blocks through `Level.getBlockState`, which looks up the chunk for each block.
2. The fence scan reads about 9,000 blocks and makes a `Pair` for each, also for an animal that is not starving, where the answer is always "none".
3. Every sensor is due on an animal's first tick and then every 20 ticks. A herd that loads or wakes together scans in the same tick for ever.

## What vanilla has

- `LevelChunkSection.maybeHas(Predicate<BlockState>)` asks the palette of a 16 x 16 x 16 section. `PoiManager.checkConsistencyWithBlocks` uses it for the same purpose. It can say yes for a state that is gone, never no for one that is there.
- `LevelChunkSection.getBlockState(x, y, z)` reads a block with no chunk look-up.
- `ServerChunkCache.getChunkNow(x, z)` gives a loaded chunk or null, and loads nothing.
- `Sensor.randomlyDelayStart` spreads vanilla sensors. SmartBrainLib's `ExtendedSensor.tick` is final and does not use it.
- A point of interest for the feeder was considered and not chosen: it needs a registered type on both loaders and saved data, and the palette test already makes a feeder search cost next to nothing.

## Design

### 1. `NearestBlock` (new, `entity/dinosaur/ai/`, `public final`, because the GameTests call it)

```java
/** Returns the nearest loaded block in the box whose state and place pass, or null. */
static @Nullable BlockPos find(
        ServerLevel level, Vec3 from, BoundingBox box, Predicate<LevelChunkSection> sections,
        Predicate<BlockState> states, Predicate<BlockPos> places)
```

- It goes through the chunks of the box with `getChunkNow` and leaves out a chunk that is not loaded.
- It keeps each section in the box that passes `sections` and that `maybeHas(states)`. For water, `sections` is `LevelChunkSection::hasFluid`, a live count, so a section that was wet once costs nothing. It keeps the section with the squared distance from `from` to the nearest block centre of the part of the section inside the box.
- It reads the kept sections from near to far, and stops at the first one that is farther than the best block found. A section at the same distance is read, for the tie rule.
- In a section it reads only the part inside the box, with `LevelChunkSection.getBlockState`. For a block whose state passes and whose centre is nearer than the best, it asks `places`.
- The result is a new immutable `BlockPos`. Distance is from `from` to the block centre, as today in both sensors.
- Two blocks at exactly the same distance: the lower Z, then Y, then X wins. That is the order of `BlockPos.betweenClosed`, so the answer is the one of today. It matters: of two equally near feeders one can hold food that the animal does not eat, and then it hunts.

### 2. The two sensors

- `NearestWaterSourceSensor.doTick`: `WaterSpots.keepIfWater` first, as today. Then `NearestBlock.find` with the predicate and `LabHatchling.mayGoTo`. Then set or clear `HAS_FOUND_WATER`.
- `NearestFeederSensor.doTick`: the same, and `places` also asks that the block entity is a feeder that is not empty. It no longer loads chunks at the edge of the loaded land. `m1/f2.2` makes the same change with an `isLoaded` test; at the merge this version wins.
- Radius, predicates, memories and scan period stay. An animal finds what it finds today.

### 3. The fence sensor

- `detectionRadius` becomes a function: 10 blocks for a starving animal, 0 for any other. The scan of an animal that is not starving reads only the blocks of its own body, finds none and still clears the memory.
- No `onlyScanIf`: it would keep an old list of fences after the animal has eaten.

### 4. The spread

`SensorSpread` (new, same package):

```java
/** The ticks to the next scan, so that animals with different ids scan in different ticks. */
static int ticksToNextScan(long gameTime, int entityId, int periodTicks) {
    return periodTicks - Math.floorMod(gameTime + entityId + 1, periodTicks);
}
```

- Each of the five sensors of `Dinosaur.getSensors` gets it as its `scanRate` function: 20 ticks, and `fenceSensorScanIntervalTicks` for the fence.
- The first scan stays on the first tick. A hungry carnivore must know its feeder before `SetHunting` runs (D979), and `HAS_FOUND_FEEDER` is not saved. The second scan comes 1 to 20 ticks later, and from then on each animal keeps its own tick of the period.
- The scan comes one tick before `(gameTime + id) % 20 == 0`. In F2.2 a pack leader looks at that tick, before its brain runs, whether it has found what it misses. So it reads a scan of the tick before, not one of 20 ticks ago.
- A missed tick is no loss: `ExtendedSensor.tick` scans at the first tick at or after the due time. The library calls `scanRate` at each due time, so after a gap a herd scans together once and then spreads again.
- This is less than the F2.13 line asks ("after a gap … a new due time … before it scans"). With cheap scans the one shared scan costs little. The measurement below decides whether F2.13 still needs the rest.

## Not in this change

Cost of drawing, walking, collision and `NearbyLivingEntitySensor`; claims, queue, backoff, budgets.

## Tests

- Unit: `ticksToNextScan` gives 1 to the period; from the second scan on an animal scans once in each period; 100 ids in a row give 5 scans in each tick of 20; negative and large game times.
- Server GameTests, both loaders:
  - `NearestBlock.find` gives the same distance as a plain scan of the whole box, for many seeded sets of water, waterlogged blocks, lava and nothing, across section and chunk borders and below zero.
  - A `places` test that refuses the nearest block gives the next one.
  - A box that reaches over the build height, and one over a chunk that is not loaded: no error, and the chunk stays unloaded.
  - Fed after starving: the fence list is empty after one period.
  - The drink, feeder, hatchling and fence tests that exist stay green.
- Timed (Codex, hidden desktop): `CrowdCostClientGameTest` also lets the herds walk on the flat floor, not only in the regular world. Each walk reports the frame rate, slow frames, server tick median / 95 % / longest, ticks per second and round-trip time. Flat and regular world, Fancy and every setting at its most.

## Gate

100 and 140 walking Gallimimus, flat and regular world, 1440p. Each line is reported for Fancy and for every setting at its most.

| Measure | Fancy | Every setting at its most |
| --- | --- | --- |
| Frames, the wait of the test for the server left out: in the game the server runs beside the drawing | at least 100 fps | reported: this change does not touch the drawing |
| Server ticks at the pace of the game, from the length of every tick | 20 per second | 20 per second |
| Server tick, all ticks of the walk | 95 % under 50 ms, none over 100 ms after the warm-up | the same |
| Longest wait of an action until the server has dealt with it, worked out from the tick lengths (50 ms and one tick at best) | 95 % under 100 ms (start value) | the same |
| First tick of the herd, and the first after a stop of 200 ticks | under 100 ms | reported |

## Files

- New: `NearestBlock.java`, `SensorSpread.java`, `SensorSpreadTest.java`, `NearestBlockGameTests.java` with its registration.
- Changed: `NearestWaterSourceSensor.java`, `NearestFeederSensor.java`, `Dinosaur.getSensors`, `CrowdCostClientGameTest.java`, `docs/performance-baseline.md`, plan files.

## Review of the design (Codex, GPT-6.3 Astra, high, 2026-12-24): "Build it with changes"

Report: `.cache/codex-launch/herd-design-review.last.md`.

| Finding | Ruling |
| --- | --- |
| 1. The first scan, and the first after a gap, still come together | Kept, and measured on its own (Gate, last line). The first scan must be immediate for D979. The F2.13 line "Sensor offset" stays open |
| 2. An F2.2 pack leader would read a scan of 20 ticks ago | Taken: the scan comes one tick before the leader's look |
| 3. No upper limit for the cost of a search | Partly taken: the fluid count sorts out dry sections. The budget, the shared cache and the read limit of F2.13 stay open; the timed run shows if they are needed. Feeders are not looked up through the block entities of a chunk: each electric fence block is one, so a park has thousands |
| 4. Another block of two equally near ones | Taken: the order of today |
| 5. The gate can pass while the player sees lag | Taken for the server: every tick of a walk is written down and played back at 20 ticks a second (`ServerPace`), which gives the real rate and the longest wait of an action. Not taken for the frames: only a client test waits for the server in a frame, the game does not |
| 6. Remembered feeders can load a chunk | Not in this change: older code, and F2.2 brings the test |
| 7. A fed animal can act on an old fence list for up to one scan | Not in this change: it is so today. The scan still clears the list |

## Review of the code (Codex, GPT-6.3 Astra, high, 2026-12-24, commit 478e4dde2): "Fix first"

Report: `.cache/codex-launch/herd-code-review.last.md`. It found no fault in the search or the spread.

| Finding | Ruling |
| --- | --- |
| 1. The fence test expects an empty list, but the brain keeps none | Fixed |
| 2. The hunter test changes the clock and clears animals in a shared environment | Fixed: an environment of its own |
| 3. The answer time is too short: an action can wait through two ticks | Fixed: from the start of one tick to the end of the next |
| 4. No test sees whether the sensors use the spread | Fixed: `eachAnimalKeepsATickOfItsOwnToScan` ticks the real sensors, with a stop |
| 5. Search tests miss edges | Fixed: all three axes, all six sides, both height limits, a refused nearest block, the feeder in the first tick |
| 6. Wet or much edited land can still cost much | Open until measured. The constant objects are made once |

## Result (2026-12-24)

- Unit tests: 6,045 of 6,045. Required GameTests: 2,158 of 2,158 on Fabric, 2,159 of 2,159 on NeoForge.
- Numbers: `docs/performance-baseline.md`, "The server while they walk". Report of the timed runs: `.cache/codex-launch/herd-timing.last.md`.
- The gate for 100 walking animals on Fancy is met in both worlds. With 140, the server keeps 20 ticks per second and 22 ms at 95 %, but the frame rate is 71 (regular) and 93 (flat), one tick took 149 ms, and the tick after a stop took 123 ms.
- The lead, 2026-12-24: 140 animals in one small view are rare, a park has them in several paddocks, and a fix that gives a real gain may go in. So the change is accepted with these numbers.
- Left for F2.13: the path budget (path searches of a herd that wakes together), the first scan after a gap, claims, queue and feeder registry.
