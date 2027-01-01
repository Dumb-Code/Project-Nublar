# F2.3 code facts, part 1: the activity ladder

Read at `c8758ba01`. Nothing was compiled or run.

Paths: `D` = `common/src/main/java/net/dumbcode/projectnublar`, `DINO` = `D/entity/dinosaur`, `GT` = `D/gametest`, `Dinosaur` = `DINO/Dinosaur.java`.

Sources: SmartBrainLib (SBL) 2.0.3 common jar (decompiled with the minecraft-modding tools; 3 sensor classes and `FollowEntity` by `javap`). Vanilla 26.2: the same tools for `Brain` and `Activity`, then the NeoForm decompile jar in the Gradle cache (the MCP server disconnected during the work).

## 0. Read these first

| # | Finding |
| --- | --- |
| F1 | The ladder ranks HUNT above FEED and REST. Today food, carcass and rest are above the hunt. `HUNTING` stays set for the whole hungry time (`Dinosaur:3233`), so a HUNT activity on that memory would block drink, carcass meal and rest. |
| F2 | A hunt chase today IS the FIGHT activity: `ATTACK_TARGET` is set only by `SoloHuntingBehaviour` (and the unwired `LargeCarnivoreFight`). |
| F3 | `IS_STARVING`, `IS_DEHYDRATED`, `IS_EXHAUSTED` are read (`Rest.java:151-152`, `SetHunting.java:22`) but **set nowhere**. Those branches are dead. |
| F4 | `WANTS_TO_BREAK_FENCE` is set only by GameTests, so `BreakFenceBehaviour` never runs. `IS_ROARING` is set only by unwired code and tests, so `ThreatDisplay` never runs. |
| F5 | SBL stops the behaviours of a left activity on the **next** brain tick, not in the tick of the switch. |
| F6 | An SBL schedule overrides the priority ladder for every activity that is not in `getScheduleIgnoringActivities()`. |
| F7 | Activity requirements test only memory present / absent, joined by AND. |

## 1. SmartBrainLib 2.0.3 and vanilla 26.2

### Registration

- `SmartBrainBuilder.compileActivities`: CORE, IDLE, FIGHT always (`getCoreBehaviourGroup`, `getIdleBehaviourGroup`, `getFightingBehaviourGroup`), then `getAdditionalActivities(owner, getActivityActivationPriority())`.
- Extra activity: override `getActivityGroupFor(Activity)` and return `ActivityBuilder.create(a).behaviourPriorityBase(..).behaviours(..).addMemoryRequirement(..)`.
- An **empty** extra group is not added. Its requirements are then absent, `activityRequirementsAreMet` is false, and the next rung runs. "A missing behaviour leaves the activity empty" comes free. CORE, IDLE, FIGHT are added even when empty.
- Do not return a group for FIGHT or IDLE from `getActivityGroupFor`: the priority array holds them too and they would be added twice.
- `ActivityBuilder` has base priority 0. CORE uses 0, IDLE and FIGHT 50. **A new activity must set 50**, or its behaviours sit between the CORE ones.
- The brain is built inside the `LivingEntity` constructor and again on load (vanilla `LivingEntity` calls `makeBrain`; SBL `LivingEntityMixin` takes it over). `Dinosaur` fields are not set yet; only `getType()` is safe outside a lambda.
- Memory types are cached per entity type (`usesCachedBehaviours`, `COMPUTED_MEMORIES`). Missing memory slots are made on first use (`SmartBrain.getMemorySlotIfPresent`).

### Priority, start, stop

- Order of activities: override `getActivityActivationPriority()`. Default `{FIGHT, IDLE}`. Not overridden today.
- Each brain tick `SmartBrain.updateCurrentActivity` takes the first activity in that array whose memory requirements hold. There is no separate stop condition: an activity stays while it is that first one.
- `ActivityBuilder.clearMemoriesWhenFinished` erases memories on the switch. FIGHT has `requireAndClearMemoriesOnUse(ATTACK_TARGET)`. Vanilla erases for every activity that was active, **CORE too**: a clear-on-finish on CORE would fire at every switch.
- Schedule: `getSchedule()` returns a `SmartBrainSchedule`. If the first valid activity is in `getScheduleIgnoringActivities()` (default `{FIGHT}`) it wins; else the scheduled activity wins when its requirements hold; else the first valid one. `byDaytime()` uses the dimension's default clock % 24000 and has no per-animal offset (`createCustom` can).

### Each brain tick (`SmartBrain.tick`, after `customServerAiStep`, via `MobMixin`)

1. Sort, forget expired memories.
2. Sensors (each only when its time is due).
3. For each STOPPED behaviour of an active activity: `tryStart` = cooldown, memory requirements, `startCondition`, `checkExtraStartConditions`.
4. For each RUNNING behaviour: if its activity is not active and it is an `ExtendedBehaviour`, `tryExpire` (default: `doStop`). Else `tickOrStop` = time limit, then `shouldKeepRunning && !stopCondition`. Memory requirements and `startCondition` are **not** checked again.
5. Choose the activity.

So a switch at step 5 of tick N: new behaviours start in step 3 of N+1; old ones stop in step 4 of N+1, after the new ones started. `tryExpire` can be overridden to return false (the behaviour then runs on).

### CORE and the others

- Active set = `Set.of(CORE)` (`getAlwaysRunningActivities`) plus exactly one other activity. CORE behaviours run beside it.
- A `GroupBehaviour` (`FirstApplicableBehaviour`, `OneRandomBehaviour`) runs one child. Its `getStatus` is the child's. Its stop stops the child.

### Activity constants and own activities

- Vanilla 26.2 (26): core, idle, work, play, rest, meet, panic, raid, pre_raid, hide, fight, celebrate, admire_item, avoid, ride, play_dead, long_jump, ram, tongue, swim, lay_spawn, sniff, investigate, roar, emerge, dig. Ladder names that exist: CORE, AVOID, FIGHT, REST, IDLE. Missing: HUNT, FEED, HERD_TRAVEL, BREED, SOCIAL.
- `Activity(String)` is private in vanilla. NeoForge's own access transformer opens it (universal jar, line 201), but `common` compiles against vanilla with our files. Add it to `common/src/main/resources/META-INF/accesstransformer.cfg` and `common/src/main/resources/projectnublar.accesswidener` (Fabric).
- `Activity.equals` compares the **name**. Use a namespaced name, so another mod's "hunt" is not equal.
- The mod registers no `Activity` today (searched `Registries.ACTIVITY`, `schedule.Activity`). The same pattern exists for memories: `D/registry/MemoryModuleTypeInit.java` (architectury `DeferredRegister`). `DeferredRegister.create(MODID, Registries.ACTIVITY)` should work on both loaders (not compiled). SBL itself only needs the object.

## 2. Every behaviour that runs today

Lists: `Dinosaur:3068-3083` (CORE), `3096-3146` (IDLE), `3161-3171` (FIGHT). All species share them; lambdas filter.
The whole IDLE list is **one** `FirstApplicableBehaviour` (`3099`): only one child runs at a time, earlier wins.

"Mem" = brain memory. "Flag" = synced pose boolean.

| Behaviour (list, line) | Starts when | Stops when | Writes, and who clears | Rung |
| --- | --- | --- | --- | --- |
| `SeekBank` (core 3071) | every 20th tick, `SwimEffort.needsBank`, search slot free | no way and no search, or bank not needed; 2400 ticks | `WALK_TARGET` (own; cleared in stop if still swimming); clears an old walk when it finds a way; `seeksBank`, `waterTired` | CORE |
| `DinosaurLookAtTarget` (core 3072) | `LOOK_TARGET`, not down | no look; drinking; dying | only turns the head | CORE |
| `ChaseWalk` (core 3074; `MoveToWalkTarget`) | `WALK_TARGET`, not reached, path found; not drinking/eating | order ends; resting, drinking, eating, dying | `PATH`, `CANT_REACH_..`; stop clears **any** `WALK_TARGET` and stops the path | CORE |
| `SetHunting` (core 3076) | adult carnivore, `IS_HUNGRY`, no `HUNTING`, `!isHuntingBlocked`, no known feeder with food | one tick | `HUNTING` (cleared by `Dinosaur:3233-3235`: not hungry, or a feeder is known and no target) | CORE |
| `SetWalkTargetToWaterSource` (core 3077) | `HAS_FOUND_WATER`, `IS_THIRSTY`, not in reach, `WalkTry.mayWalk` | one tick | `WALK_TARGET`, `LOOK_TARGET` (stay) | FEED |
| `WalkToNearestFeeder` (core 3078) | `IS_HUNGRY`, no `HUNTING`, `HAS_FOUND_FEEDER` with food | walk replaced, full, at the feeder, held in reach | `WALK_TARGET` (own, cleared), `LOOK_TARGET` and feeder mem (cleared only if not in reach) | FEED |
| `SetWalkTargetToFoodItem` (core 3079) | wanted item, `IS_HUNGRY`, not in reach | one tick | `WALK_TARGET`, `LOOK_TARGET` (stay) | FEED |
| `CalfFollow` (core 3080) | young, idle, not down, not on a need walk, adult near | too near, out of reach, not free | `WALK_TARGET`, `LOOK_TARGET` (SBL `FollowEntity.stop` clears its own) | CORE (card "Baby") |
| `ThreatDisplay` (core 3081) | `IS_ROARING` mem (never, F4) | after 34 ticks | roar flag, mem; no `stop` | FIGHT / SOCIAL |
| `ClimbOutOfWater` (idle 3101) | swims 20 ticks, no path | out, gave up (600 ticks), another path | navigation path only (stop leaves it) | CORE or IDLE, see below |
| `Drink` (idle 3105) | `IS_THIRSTY`, water in reach, not interrupted | full, water gone, pushed, flinch, bank | `IS_DRINKING`, drink flag (own stop); held `WALK_TARGET`; after a clip stop clears water mem, look, **any** walk (`Drink.java:228-229`) | FEED |
| `EatFromMeatFeeder` (idle 3107) | `HAS_FOUND_FEEDER`, `IS_HUNGRY`, in reach | round over, food gone, flinch, bank | `IS_EATING`, eat flag; stop clears **any** walk (`:145`); feeder mem | FEED |
| `Eat` (idle 3108) | wanted item, `IS_HUNGRY`, in reach | as above | `IS_EATING`, eat flag, held walk; still hungry: walk kept 40 ticks (`Eat.java:146`) | FEED |
| `EatCarcass` (idle 3112) | `IS_HUNGRY`, carcass found by its own search (20 ticks) | no meat, full, walk failed, flinch, bank | own walk and look (both cleared if still own), `IS_EATING`, eat flag | FEED |
| `GrazePlant` (idle 3115) | a plant aimed by `WalkToPlant`, in reach | as other meals | `IS_EATING`, eat flag, look; stop clears **any** walk (`:214`) | FEED |
| `WalkToPlant` (idle 3117) | `IS_HUNGRY`, no `HUNTING`/item/feeder mem, own scan (40 ticks) finds a plant | in reach, plant gone, 3 tries | own walk (cleared), look (via `forgetPlant`) | FEED |
| `Rest` (idle 3119) | stood 3 ticks and `Rest.isDue` (tired, water tired or sleep window), not interrupted | `IS_RESTING` gone (rested, swim, empty bar) | `IS_RESTING`, `IS_SITTING`, sit and rest flags; stop clears `IS_TIRED`, sets `GETTING_UP`; **not** `IS_SITTING` | REST |
| `GettingUpFromRest` (idle 3127) | `GETTING_UP` | after get-up ticks | rising flag; stop clears `GETTING_UP` | REST (see below) |
| `SoloHuntingBehaviour` (idle 3130) | `HUNTING`, `IS_HUNGRY`, no target, not interrupted, rest not due, prey seen, no meat item | one tick | `ATTACK_TARGET`, `huntTarget`; ended by `forgetEndedHunt` (`Dinosaur:2503`) | HUNT |
| `SoloHuntRoamBehaviour` (idle 3133) | `HUNTING`, no walk, rest not due | one tick | `WALK_TARGET` (stays) | HUNT |
| `SetRandomWalkTarget` (idle 3139) | idle, no walk, rest not due, `youngGuard`, `linger` | one tick | `WALK_TARGET` (stays) | IDLE |
| `InvalidateAttackTarget` (fight 3163) | `ATTACK_TARGET` | one tick | clears an invalid target | FIGHT |
| `SetWalkTargetToAttackTarget` (fight 3165) | `ATTACK_TARGET` | one tick | walk, look (EntityTracker on the prey) | FIGHT |
| `BreakFenceBehaviour` (fight 3166) | `WANTS_TO_BREAK_FENCE` (never, F4) | 20 ticks | **attack** flag (own stop) | FIGHT |
| `BiteAttack` (fight 3167) | `ATTACK_TARGET`, no cooldown, `canBite` | 20 ticks | **attack** flag, look; `ATTACK_COOLING_DOWN` | FIGHT |

Writers that are not behaviours (the ledger must know them): `forgetEndedHunt` (walk, fence wish); `StuckLadder.endWithNoWay` (clears walk, `:975-993`); `WayBack.walk` from `LabHatchling:214` and `YoungGuard:383` (walk); `SwimEffort.tick` (clears `IS_RESTING`); `tickStaminaDrain` / `restoreTiredFlag` (`IS_TIRED`); `DinoNeedsUtils` (`IS_HUNGRY`, `IS_THIRSTY`); flinch and one-shots. `StandingGraze` writes no slot.
Unwired: `StartTurfWar`, `SetMateFromNearbyDinosaurs`, `LargeCarnivoreFight`, `IdleAnimationBehaviour`, `NearbyDinosaurSensor`.

### What moving to real activities changes

| Case | Today | With the ladder | Simplest way |
| --- | --- | --- | --- |
| Water, feeder, item walks | CORE: run beside the idle list | FEED only: run only while FEED is active | Move them in; FEED's requirement must hold before they can start |
| FEED requirement | none | `IS_THIRSTY` / `IS_HUNGRY` alone keeps FEED active with nothing found: **no stroll** (`SetRandomWalkTarget` is IDLE), the animal stands and never finds food | require a "has a food or water source" memory |
| Carcass, plant | found inside their own start conditions | FEED cannot start: no memory says "carcass" or "plant" before it | move the two searches to a sensor or CORE step that writes a memory |
| Meals vs drink vs carcass | one list, one at a time | same, only if FEED keeps a `FirstApplicableBehaviour` | keep the group inside FEED |
| `ClimbOutOfWater` | first of the idle list: exclusive with meals and rest | CORE: runs beside a meal. IDLE: a hungry swimmer in FEED cannot climb out | CORE with a start condition "no other act" |
| `Rest` then get up | same list | if REST ends (AVOID, swim, window), `GettingUp` in REST never runs; `GETTING_UP` stays and `Rest.isDown` stays true | `GettingUp` in CORE, or keep REST valid while `GETTING_UP` is set |
| `SetHunting` | CORE | must stay CORE: it makes the memory HUNT needs | keep |
| `SoloHunting` to chase | idle list to FIGHT | HUNT to FIGHT (FIGHT is higher) | see F2 |
| `CalfFollow` | CORE | stays CORE, then writes walk targets during AVOID and FIGHT too | start condition on the active activity |
| Stroll | idle | IDLE | keep |

## 3. What stays set after an interruption today

Interrupts that exist: flinch or one-shot (`isInterrupted`, `Dinosaur:769`), `seeksBank`, `stopIf` conditions, IDLE/FIGHT switch, death (`stopAll`, `Dinosaur:657`).

| Left over | Case and lines |
| --- | --- |
| `LOOK_TARGET` on water, item or feeder | `SetWalkTarget*` set it and never clear it. `SeekBank.endOldWalk` (`SeekBank.java:150`) clears only the walk. `Rest` leaves it; the head turns to it after getting up (`DinosaurLookAtTarget` Javadoc). |
| `WALK_TARGET` for 40 ticks | `Eat` stopped mid-meal while hungry: `leaveFood` then `waitForNextBite` (`Eat.java:132-147`). |
| `LOOK_TARGET` on the old prey | After a fight only `ATTACK_TARGET` is erased. `forgetEndedHunt` clears the walk and the fence wish, not the look (`Dinosaur:2503-2518`). |
| Navigation path | `ClimbOutOfWater.stop` (`:101`) does not stop the navigation. |
| `IS_SITTING` memory | `Rest` stopped while it sits down (`Rest.java:188`, stop at `:210`). Nothing reads it: no effect. |
| `IS_TIRED` lost | `Rest.stop` clears it (`:212`) also when the rest was cut short, e.g. by swimming. The animal does not rest again until its stamina drains further. |
| Roar flag | `ThreatDisplay` has no `stop`. Dead code (F4). |
| Attack flag shared | `BreakFence.stop` and the bite's `whenStopping` both write it; either can end the other's pose. |
| Claims | No claim system exists (searched `claim`). F2.9 brings it. |
| Food and water targets | `HAS_FOUND_WATER`, `HAS_FOUND_FEEDER`, wanted item are sensor memories, not behaviour writes. |

Future hazard: `Drink.stop` clears any `WALK_TARGET`. Once another source can set a fight or flee while it drinks, step order (section 1) makes it erase the new activity's walk for one tick. The same for `EatFromMeatFeeder` and `GrazePlant`.

## 4. Line and clip callers of the dinosaurs

Vanilla `Level.getBlockState` calls `getChunk`, which loads a missing chunk.

| Caller | Loads a chunk? |
| --- | --- |
| `Dinosaur:1687` `hasLineOfSight` to `LeafShapes.hasLineOfSight` (`LeafShapes.java:98-126`) | No. It returns false unless `hasChunksAt` covers the whole rectangle of the line. |
| Vanilla `Sensing`, SBL `SensoryUtil.hasLineOfSight`, SBL `SetWalkTargetToAttackTarget`, `BiteAttack` via `BrainUtil.canSee` | No: all end in the override above. |
| `DinoNeedsUtils.isTargetInsideEnclosure` (`:116-141`), from `CarnivoreDinosaur:60` | **Can.** `traverseBlocks` + `level.getBlockState` from hunter to prey, no check. |
| `ActReach.isLineFree` (`ActReach.java:252-266`; also `canActFrom` from the walk planner) | Can in theory. Short lines (nose and food reach), no check. |
| `SwimEffort.findBanks` rays | No: `isPositionEntityTicking` (`SwimEffort.java:218-220`). |
| `BodyBreaks.meets` (`AABB.clip`) | No: geometry only. |
| `PlacedEggEntity.leaveEdge` (`level.clip`) | Egg, not a dinosaur; half an egg width. |

Other `traverseBlocks` / `clip` hits are client (`HeadlightField`, `VehicleView`) or player (`DyeTarget`).

## 5. Delayed acts that need an exact tick

| Act | Code | What a skipped tick does |
| --- | --- | --- |
| Every SBL `DelayedBehaviour`: bite (20), fence break (20), roar end (34) | `shouldKeepRunning` = `delayFinishedAt >= now`, checked before `tick` | the behaviour stops with **no act** |
| `GettingUp` (same base) | its `stop` clears `GETTING_UP` | effect still happens |
| `Rest` sit to rest (same base) | overrides `shouldKeepRunning`; acts on every tick after the delay | late but safe; acts many times |
| Meal bite | `MealRounds.isBiteDue`: `(now - clipStart) % 60 == 0` (`MealRounds.java:98`), used by `RoundMeal` | that bite is lost; a fixed skip can lose all |
| Rest start | `Rest.StillTicks`: `now == lastTime + 1` (`Rest.java:81`) | brain every 2nd tick: **never lies down** |
| Stroll pause | `Linger.mayStroll`: `now == lastYes + 1` (`Linger.java:65`) | a retry draws a new pause |
| Searches | `SeekBank` `% 20`, `ClimbOut` `% 100`, `WalkToPlant` `% 40`, `StandingGraze` `% 600` | late by a period; with a bad phase `SeekBank` never starts |

Safe already (`>=`): `DrinkRounds`, `MealRounds.isOver`, `EatCarcass` bite and round, `SensorSpread`, sensors. Empty-bar damage (`DinoNeedsUtils:337`, `clock % n`) runs in the entity tick and is periodic, not a delayed act.

Simplest base for audit 246: one subclass of `DelayedBehaviour` whose `shouldKeepRunning` is "not yet acted" and which sets the flag in the act. SBL's `tick` already acts when `delayFinishedAt <= gameTime`. `stop` before that = no act. `RoundMeal` needs "next bite time", as `EatCarcass` does.

## 6. Debug Stick and synced bytes

- `D/item/DebugStick.java`. `interactLivingEntity` (`:91`), server side, creative or gamemaster.
- Action bar: `statusLine` (`:133`) reads synced `URGENT_NEED` and `ACTIVITY`.
- Chat and log: id and position; leash; `addMovementDebug` (`:182`: running behaviours, walk target, path, cut corner, can't-reach time, idle flags, room); health and needs; hungry, hunting, next hunger tick; risk behaviour; look.
- "Running:" prints the class name, so the idle group shows as `FirstApplicableBehaviour`, not the child. `GroupBehaviour.toString()` / `debugString()` name the child.
- Synced bytes: `ONE_SHOT` (`Dinosaur:274`), `URGENT_NEED` (`:380`), `ACTIVITY` (`:382`), `ACTION_VARIANT` (`:394`). Plus the pose booleans (`:345-358`).
- `DinoStatus.activityOf` (`DinoStatus.java:28`) derives the byte from memories and flags: FIGHT (target), HUNT, FEED, REST, IDLE. Written at `Dinosaur:3026`, before the brain tick.

## 7. Cost per tick

- Today per animal: 5 sensors (mostly one time compare); 9 CORE behaviours; 1 idle group that tries up to 12 children; 4 fight behaviours skipped; 2 activity tests; two status bytes (`Dinosaur:3025-3026`).
- A ladder adds: up to 9 requirement tests (map lookups). Very small. More behaviour lists cost nothing while inactive beyond the `contains` test.
- Avoidable garbage: the default `getActivityActivationPriority()` makes a new array and `getScheduleIgnoringActivities()` a new set on **each** tick. Return constants.
- Real extra cost can only come from moving the carcass and plant searches, or from polling predicates.
- `docs/performance/` (`0.0.37.json`, `f2.2-walk-*.json`) has tick times but **no brain figure**. Walking dominates (`walk_share_of_tick` 0.747 in `f2.2-walk-after-crowd-fix.json`). 100 walking Gallimimus: median tick 13.2 ms against 6.1 ms empty (0.0.37, FANCY, regular world).

## 8. Verdicts

### Activity ladder

| Line | Verdict |
| --- | --- |
| Register 10 activities in the order | OPEN. Only CORE, IDLE, FIGHT (`Dinosaur:3068-3171`). Place: `Dinosaur` overrides `getActivityActivationPriority`, `getActivityGroupFor`. |
| Start and stop on memories, no per-tick polling | OPEN. SBL has presence tests only; it still tests them each tick. `Rest.isDue`, sleep window, water tired are code predicates and need a memory written by an event. |
| Missing behaviour leaves the rung empty | OPEN, but SBL does it (section 1). |
| AI card: Idles, Neutral mapping | PARTLY: stroll only. Temperament is another part. |
| AI card: Movement | BUILT in CORE (`ChaseWalk`, `SeekBank`); `ClimbOutOfWater` is in IDLE. |
| AI card: Baby | BUILT: `CalfFollow` (CORE). |
| AI card: Hunting, Foraging | PARTLY: behaviours exist in other lists (section 2). |
| AI card: Herding, Calls, Sleeping, Combat other than the bite, Breeding, Taming | BLOCKED: owner packages (F2.5, F2.10, F2.18, F2.21, F2.22, R03). |
| Socialising in; loneliness is a stress cause | OPEN; no code to change here (stress is F2.5/F2.10). |
| Play: young chase each other | OPEN. No behaviour (searched). Table names F2.22 as owner of play. |

### Rules across the ladder

| Rule | Verdict |
| --- | --- |
| REST not while hunger or thirst urgent | OPEN. Only the sleep-window start excludes an **empty** bar (`Rest.java:51-55`, `:88-91`); the tired path does not (F3). |
| HUNT not with a known stocked feeder; FEED eats there (D979) | BUILT: `SetHunting.knowsFeederWithFood` (`SetHunting.java:48-55`), `Dinosaur:3233`, `3250`; `WalkToNearestFeeder`. "Can reach" = not in `FailedGoals`, learned after a failed walk. |
| IDLE holds `InvestigateNoise` below flee, fight, hunt, sleep (D713) | BLOCKED: F2.21; class not found. |
| AVOID and FIGHT ignore the REST schedule | OPEN: override `getScheduleIgnoringActivities` (no schedule today). |
| Each rule has its own GameTest, with a test behaviour | OPEN. Seam: a test animal that overrides `getActivityGroupFor`, like `GT/TestSwimmer`, `GT/RecordingRaptor`. |

### Interrupted behaviour, species, ids, lines, spin log, audits

| Line | Verdict |
| --- | --- |
| One ledger per animal; clear owned slots; path stops | OPEN. The ownership pattern exists: "clear only if the memory is still my object" (`HeldPlace.leave`, `SeekBank.holdsWalk`, `EatCarcass.clearWalk`, `WalkToPlant.stop`). Pose flags all pass `DinoAnimationUtils.setAnimationState`. A ledger on `Dinosaur` with those two choke points is the simplest build. |
| ... "in that tick" | OPEN and not free: F5. Detect the switch after the brain tick (e.g. end of `aiStep`) and `doStop` the owners there. |
| Normal end clears nothing | OPEN. Several stops clear **any** walk today (section 2); they must become "own only". |
| Walk target within reach cleared at once (audit 73) | OPEN. `ChaseWalk` does not start on a reached target, so it stays, and `SetRandomWalkTarget` (needs no walk target) never strolls again. Place: `ChaseWalk.checkExtraStartConditions`, `isThere`. |
| Ladder per species: capability set, data only narrows | PARTLY. Hunt = `instanceof CarnivoreDinosaur` in lambdas (`Dinosaur:3131`, `SetHunting:30`, `SoloHuntRoamBehaviour:97`). `behaviour.cornered_defence` with a Java allow list exists (`SpeciesValidation.java:157-159`, `trueOnlyFor`); same for jumpers. No "hunt styles", no spit capability (only `mouth.spit_opening`). |
| Gallimimus brain holds no hunt behaviour | OPEN: today its brain holds them and filters. Diet `diet/gallimimus.json` has no meat. |
| Each left-out behaviour logged once per species load | OPEN. Brains are built per animal: needs a per-type "logged" set reset on species reload. |
| Fixed id and name per activity | PARTLY: `D/api/dinosaur/DinoActivity.java` has 0-5, 7, 8, 9. **HERD_TRAVEL 6 is missing.** |
| Debug byte is this id | BUILT for the byte; its source is `DinoStatus`, not the brain. |
| Check at start: duplicate id, blank name, activity with no entry | OPEN. Only unit tests check ids and names. No map from SBL `Activity` to `DinoActivity`. |
| Client shows `unknown (n)` | BUILT: `DinoActivity.textOf`. |
| New lang key | `debug.projectnublar.activity.herd_travel`: `ModLangProvider:925` loops the enum; regenerate the lang file. |
| Line tests never load a chunk | PARTLY. Sight override BUILT (stricter than the text: it blocks when any chunk of the rectangle is missing). `isTargetInsideEnclosure` and `ActReach.isLineFree` are not covered. One walk on `BlockGetter.traverseBlocks` can serve all three. |
| Spin log (720 degrees in 100 ticks, under 1.5 blocks, wait 600, not in release) | OPEN. Searched "spin". Place: `Dinosaur.customServerAiStep`; release test `Services.PLATFORM.isDevelopmentEnvironment()` (both loaders have it). GameTests run as development. |
| Audit 246 delayed acts | OPEN (section 5). |
| Audit 872 last change on the stick | OPEN. Nothing records changes. Place: where `ACTIVITY` is written; keep old id, cause, game time on the server; the stick runs on the server, so no new sync. SBL gives no stop reason: the cause must be the memory that made the new activity valid. |

### Acceptance lines

| Line | Verdict |
| --- | --- |
| Higher rung runs, each adjacent pair (9 pairs) | OPEN |
| Lone Triceratops, walk target it stands on (73) | OPEN |
| Brain every 2nd, 3rd, 7th, 20th tick: one act once; interrupted zero (246) | OPEN. Needs a way to skip brain ticks in a test; none exists. |
| FEED ends: stick shows both names, cause, time (872) | OPEN |
| Interrupted eater: at end of tick N in AVOID, pose off, walk and path gone (written in F2.21, `engineering-backlog.md:8532`) | BLOCKED on AVOID; needs the same-tick clear (F5). |
| Ladder per species, activity ids, line test, spin log | No acceptance line in F2.3. |

## 9. Existing tests that pin today's behaviour

| Test | Why it changes |
| --- | --- |
| `common/src/test/.../api/dinosaur/DinoActivityTest`: `theIdsAndNamesAreUnique` (9), `theTableEqualsTheFixtureRowByRow` (+ `common/src/test/resources/activity_ids.txt`) | HERD_TRAVEL 6 |
| `.../ai/task/MealRoundsTest` (bite ticks, e.g. `bitesGoOnAcrossTheRoundsOfALongClip`) | audit 246 |
| `.../ai/task/RestTest`: `itHasStoppedInTheThirdTickInARowInWhichItDidNotMove`, `aMoveAndATickWithNoCallBeginTheCountAgain`, `theWindowStartsNoSleepWhileItGetsUpIsInWaterOrStarves` | audit 246; urgent rule |
| `GT/DebugToolGameTests`: `theStickShowsNeedAndActivityToItsHolderOnly`, `aSurvivalPlayerWithNoPermissionGetsNothing`, `aThirstyRestingAnimalShowsThirstAndRest` | status source, new stick line |
| `GT/BodyRuleGameTests`: `theStatusBytesChangeOnlyWhenTheStatusChanges`, `aDyingAnimalHasNoPathAndNoRunningBehaviourInTheNextTick`, `aRestingDinosaurIsNeverInVanillasSleepingPose`, `aRestEndsExactlyAtTheMaximumOfTheStamina` | REST byte, stops |
| `GT/FailedGoalGameTests`: `aFightGoesOnBesideAFeeder`, `aHungryRaptorEatsAtItsFeederAfterItsSleep`, `aHunterGoesToAFeederFilledLater` | hunt / feed / rest order |
| `GT/CarcassChoiceGameTests.aHitTiredHunterGoesBackToItsCarcassBeforeItRests` | rung order |
| `GT/ClimbOutGameTests` (`Climber`, near `:970`) and `GT/PathSearchGameTests` (near `:2350`) cast `getIdleBehaviours(..).getFirst()` to `GroupBehaviour`; `GT/TestSwimmer:61-70` overrides CORE and IDLE (used by LivingSwimmer, Meal, PathSearch, SwimEffort, Water tests) | they must also empty the new activities |
| `GT/EdgeOfLandGameTests` uses `Dinosaur.lookForPrey()`; `GT/BabyGameTests.stopStrolls` sets `BRAIN_OVERRIDE` | keep or replace the seams |
| `GT/LeafGameTests.aLookOverLandThatIsNotLoadedLoadsNoChunk`, `GT/TargetGameTests.aPostBetweenHunterAndPreyIsSeenAtEachDistance` | shared line test |

`Linger` (with `LingerTest`, `GT/LingerGameTests`) says "F2.3 removes it": the idle-pool part.

## Needs an answer

1. **Hunt against food and rest (F1).** May a hungry hunter still drink, eat a carcass and sleep, as today? Proposal: HUNT is active only while the animal has a prey or is on a prey search that nothing else needs; else FEED and REST rank above it.
2. **Chasing prey: "hunt" or "fight"?** This is what the Debug Stick and the rules "AVOID and FIGHT ignore rest" see (F2).
3. **Urgent hunger or thirst and sleep.** Today only an empty bar stops the sleep window. With "urgent" (25 %) an exhausted animal with no food in reach would never lie down and never regain stamina (the reason in `Rest.tick`). Does exhaustion win? Does a sleeper wake at 25 % or at zero?
4. **Sleep time against a meal.** The ladder says FEED above REST; the SBL schedule would put REST on top. Does a hungry, not urgent animal eat first or sleep first?
5. **Play (young chasing):** F2.3 or F2.22?

## Technical choices

- Choose activities by the priority array and a "wants rest" memory, not by `SmartBrainSchedule.byDaytime` (F6, no per-animal offset). This departs from the scope line "Sleep windows".
- FEED and REST need derived memories (source known, wants rest); HUNT needs a narrow one (question 1). The other way, overriding `getCurrentRelevantActivity` with code predicates, is polling.
- Add `Activity(String)` to both access files; namespaced names; base priority 50; constant priority array and ignore set.
- Ledger keyed by the written object; hook after the brain tick for the same-tick clear.
- Shared `DelayedBehaviour` subclass for audit 246; next-time compare for bites; fix `StillTicks` for gaps.
- Delete or use the dead memories of F3 when the urgent bands are written.
- The plan's species tables list 6 species; `parasaurolophus` exists too and needs a capability entry (no hunt, cornered defence).
