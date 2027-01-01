# F2.3 code facts: needs, species data, temperament, sleep, look, config

Read on branch m1/f2.3 (c8758ba01). Nothing was built or run.

Short paths: `J/` = `common/src/main/java/net/dumbcode/projectnublar/`, `T/` = `common/src/test/java/net/dumbcode/projectnublar/`, `GT/` = `J/gametest/`, `BL` = `docs/plan/engineering-backlog.md`.
Verdicts: BUILT, PARTLY, OPEN, STALE, BLOCKED.

## 1. Need lines today

| Need | Line in code | Cleared | Where |
| --- | --- | --- | --- |
| Hunger, wants | below 0.75 sets `IS_HUNGRY` | above 0.90 | `DinoNeedsUtils.java:47,53` (constants), `wantsFood:172`, `updateHungryFlag:187` |
| Thirst, wants | below `carried_over.uncomfortable_threshold` (0.75 in all 7 files) sets `IS_THIRSTY` | only a full bar (`sip:539`) | `isThirsty:201`, `updateThirstyFlag:211` |
| Stamina, tired | below `carried_over.rage_threshold` (0.40) sets `IS_TIRED` | `Rest.stop` | `isTired:221`, `Dinosaur.tickStaminaDrain`, `restoreTiredFlag:1359` |
| Stamina, sprint | no sprint below a third, unless in a chase | - | `DinoMoveControl.followTheStamina` (~:325), `RunGait` |
| Stamina, swim | swimmer below a third heads out | - | `SwimEffort.java:142` |
| Hunger or thirst, harmful | bar 0: 1 health per 80 ticks (hunger), per 40 (thirst) | food or water | `tickEmptyBars`, `HUNGER_DAMAGE_TICKS`, `THIRST_DAMAGE_TICKS` |
| Urgent (25 %) | no line in code | - | - |
| Company, stress | `NeedState.social` unused, `tickSocial()` empty, no stress meter | - | `NeedState.java` |

Readers:
- `IS_HUNGRY`: `SetWalkTargetToFoodItem`, `WalkToNearestFeeder`, `SetHunting:30`, `EatCarcass:258`, `GrazePlant:164`, `RoundMeal:170`, `Eat:131`, `Dinosaur.tick` (ends a hunt), `DinoStatus.needOf`.
- `IS_THIRSTY`: `SetWalkTargetToWaterSource`, `Drink:40,100`, `DinoStatus.needOf`.
- `IS_TIRED`: `Rest.isDue:144`, `DinoStatus.needOf`.
- Bar 0: `Rest.sleepsNow`/`tick`, `CarnivoreDinosaur.canTarget`, `PreyRules:66`.
- `IS_STARVING`, `IS_DEHYDRATED`, `IS_EXHAUSTED` are registered and read (`Rest.isDue:151`, `SetHunting:22`) but **never set**. That branch of `Rest.isDue` is dead.

### What the plan bands would change in the game

- If `NeedBands` only adds events, the stick readout and the "no REST when urgent" gate: the one new behaviour is that an animal below 25 % hunger or thirst does not lie down (today it lies down down to 0 %).
- If the bands **replace** the flags: meals end at 75 % instead of 90 % (breaks audit 867, `BL:6071`, `BL:6358`), drinking ends at 75 % instead of full, and rest starts at 75 % or 33 % instead of 40 %. So the flags and their hysteresis must stay.

### Numbers, plan against code

| Line | Plan | Code | Ids |
| --- | --- | --- | --- |
| Hunger wants | 0.75 | 0.75 (equal) | plan: D258, audit 867. Code: lead 2026-10-27, commit d8c090e0b |
| Hunger stop | not in the F2.3 bands | 0.90 | audit 867 (`BL:6071`), same commit |
| Hunger/thirst urgent | 0.25 | none | D36, D104, D771 |
| Thirst wants | 0.75 | 0.75 (equal), but a species key, not config | D104; F1.15 D10b |
| Stamina wants | 0.75 | none | D260 names a "75 % journey-start rule" |
| Stamina urgent | 0.33 | third built for sprint and swim only | D969 |
| Stamina tired (lie down) | no line | 0.40 | 1.20.1 value; no decision id found |

## 2. "Need bands" lines

| Line | Verdict | Facts / place |
| --- | --- | --- |
| Pure function to SATISFIED, WANTS, URGENT, HARMFUL, lines from config | OPEN | New `J/entity/dinosaur/behaviour/NeedBands`. Strict "below" gives the acceptance values and matches `wantsFood` |
| Hunger 0.75, 0.25, 0. Thirst the same. Stamina 0.75, 0.33, 0 | PARTLY | Only 0.75 hunger (constant), 0.75 thirst (species key), 0 (damage) exist |
| Company is no need band; "alone" cause, urgent at uneasy | BLOCKED | Meter is F2.5, groups are F2.10. Also clashes with D106 (see Needs an answer) |
| Young do not count toward group size | BLOCKED | F2.10 |
| A band change is an event, writes or clears memories once | OPEN | Simplest: compare with the last band where the bars change: `tickHunger`, `tickThirst`, `tickStamina`, `feed`/`graze`, `sip`, rest recovery, plus one check per server tick as `updateHungryFlag` has (commands, load) |
| Band and stress band reach the client only on change, in the F2.1 status bytes | PARTLY | `Dinosaur.URGENT_NEED` and `ACTIVITY` (set at `Dinosaur.java:3025-3026`; synced data sends only a changed value). `UrgentNeed` ids 0 to 3 are frozen. A band needs new bits or a third byte. Note: today's "urgent need" byte means "flag set" (the WANTS level), not the URGENT band |

## 3. Species keys (block `behaviour`)

`J/api/dinosaur/SpeciesData.java:710` (`Behaviour`), `:796` (`Senses`).

| Key | Read by | Note |
| --- | --- | --- |
| `activity_window` | `inSleepWindow:338`, `Dinosaur.rollNeedTimes:3390` (only NOCTURNAL differs) | BUILT |
| `sleep_windows` | `inSleepWindow` | BUILT |
| `tracking_range_chunks` | `SpeciesTracking` | BUILT |
| `idle` (`calm_ticks`, `acts`) | client: `SpeciesProjection` to `IdleRhythm`, `AnimationChoice.pickIdle` | BUILT by F1.15 D8 |
| `default_special_gene` | `ReferenceReport` only | |
| `shifted_sleep_windows` | **nothing** | reader planned F2.5 |
| `call_interval_ticks` | **nothing** | planned F2.18 |
| `stress_threshold` | **nothing** | planned F2.5 |
| `flee_or_stand` | **nothing** (validation and codec only) | F2.3 temperament is its first reader |
| `personal_space_radius`, `intelligence_rating_min`/`max` | **nothing** | F2.21, F2.3 `BehaviourGenes` |
| `follow_range`, `view_cone_degrees`, `attack_reach` | **nothing**; no file sets them | |
| `hearing`, `blind_spot_degrees`, `cornered_defence`, `lead_snap_distance` | **nothing** (validation only) | |

### "Species behaviour profile in species data"

| Line | Verdict | Facts |
| --- | --- | --- |
| "M0.B00 adds the record. F2.3 adds these keys" | STALE | 3 of the 5 named keys exist already (`activity_window`, `sleep_windows`, `call_interval_ticks`), and the idle pool exists as `idle` |
| "each with a `_basis` note" | BUILT for existing keys | one `_basis` per block |
| `activity_window`: rex, raptor, dilo cathemeral; trike, brachio, galli diurnal | BUILT | all 6 files match (D97) |
| "Today each species config sets it (M0.P2). Only cathemeral ones set `sleep_windows`" | BUILT, wording stale | the values are species files now |
| Diurnal built-in window 16,000 to 24,000 | BUILT | `SleepWindow.DIURNAL` |
| `sleep_windows`, two per cathemeral species | BUILT | all three files equal the table (D98). Table says "config defaults": they are species data |
| `call_interval_ticks` table: rex 6,000; raptor 1,200; dilo 3,000; trike 3,000; brachio 3,000; galli 1,200 | BUILT, no reader | all six equal |
| Babies use half the interval | OPEN | belongs where calls are scheduled (F2.18) |
| `idle_pool` with weights | STALE / PARTLY | exists as `behaviour.idle` (F1.15 D8, D411). Do not add a second key. Missing: server pick, non-clip acts, cooldowns |
| `look_at_player`: herbivores true, carnivores false until F2.21 | OPEN | **`Behaviour`'s codec already has 16 fields, the `RecordCodecBuilder` limit.** Put the key in `Senses` or a new flat sub-record |

A new species key also needs: `BLOCK_CODECS`/`NESTED_CODECS` (if a new record), `FALLBACK:224`, `docs/samples/species/example_species.json` (with `_` note), `docs/species-data-reference.md`, `T/.../SpeciesDataCodecTest.full()`, `GT/EntitySetupGameTests` (builds `Behaviour` by position), and `SpeciesProjection` only if a client needs it.

## 4. "Temperament"

| Line | Verdict | Facts / place |
| --- | --- | --- |
| Computed from `flee_or_stand`, diet, aggression gene | OPEN | new pure class in `behaviour/`. Diet: `CarcassEntity.MeatDiet.hasMeat(animal)` (~:690, diet holds a `minecraft:meat` item) already answers "diet includes meat" from data. Species kind today: `CarnivoreDinosaur` (rex, raptor, dilo) / `HerbivoreDinosaur` (the other four, galli too) |
| No new key unless needed | holds | `flee_or_stand` values: `flees` (galli, para), `stands` (trike), `defends` (brachio), `stands_or_retreats` (three carnivores) |
| Galli scared, brachio neutral, trike neutral | OPEN | follows from `flees`, `defends`, `stands` |
| Carnivores aggressive when hungry or by gene, else neutral | OPEN | "hungry" = `DinoNeedsUtils.isHungry` |
| Gene +50 % makes a fed neutral species aggressive | OPEN | aggression today only scales the attribute `DINO_AGGRESSION` (`DinoNeedsUtils.applySpeciesAttributes`). `GeneFactors.factor(AGGRESSION)` includes clone variation; read the gene percent without it |
| Table row aggressive / neutral / scared | OPEN | no reader: hunt, fight and flee come with F2.19, F2.21 |
| Table row passive | STALE (dead row) | no `flee_or_stand` value maps to it, and it equals the scared row |
| Only meat diets hunt (D390) | BUILT in effect | `SetHunting` and `SoloHuntingBehaviour` ask `instanceof CarnivoreDinosaur` |
| "A herbivore with any temperament or aggression gene fights back, defends and alerts" | STALE against the table | the scared and passive rows say no fight, panic |

No acceptance line in F2.3 tests temperament. The task plan should add a unit test.

## 5. "Species examples in the data tests" (row M7b)

| Line | Verdict | Facts |
| --- | --- | --- |
| Full file with every optional key and nested record | BUILT | `docs/samples/species/example_species.json`; `T/data/SpeciesSampleTest.theSampleDecodesWithNoProblems:50` |
| A test fails when a codec reads a key that the full file lacks | BUILT | `SpeciesSampleTest.everyKnownKeyIsInTheSample:78` against `SpeciesValidation.knownKeyPaths()`. Also `SpeciesDataCodecTest.theBlockListNamesEveryRootBlock:387`, `theNestedListNamesEveryNestedRecord:405` |
| Minimal file with required keys only | OPEN | not found (searched "minimal", "requiredKeys"). Only `aMissingRequiredKeyFails` removes one key. Place: a test resource plus one test in `SpeciesSampleTest` |

## 6. How an animal rests today

- One behaviour, `J/entity/dinosaur/ai/task/Rest`, in the IDLE activity's `FirstApplicableBehaviour` after all meals (`Dinosaur.java:3119`). Only CORE, IDLE and FIGHT exist. No schedule.
- Start: body still 3 ticks, not swimming, and (tired, or water-tired, or `sleepsNow`). `sleepsNow`: species window has the clock, not getting up, on dry ground, hunger and thirst above 0.
- Day time: `level.getOverworldClockTime()` in `Rest.java:50` and `:159` (tick). No per-animal offset: a whole species lies down on the same tick.
- Down: sit state (`rest` clip), then rest state (`restidle`). The `sleep` clips (raptor, dilo) are not used. Vanilla sleeping pose is never set.
- Stamina +10 each 20 ticks (`tickRestRecovery:3311`).
- End: stamina full **outside** the window; or a bar at 0 (unless tired or water-tired). Then `getup`.
- Hunting waits for sleep: `SoloHuntingBehaviour` and the strolls have `!Rest.isDue`.
- Day time also places the daily hunger and thirst steps (`rollNeedTimes`): 0 to 12,000, or 12,000 to 23,999 for nocturnal. Cathemeral eats by day.

### `SmartBrainSchedule` in SmartBrainLib 2.0.3 (read with `javap`; minecraft-modding MCP was disconnected)

- `byDaytime()`: value = the dimension's default clock % 24,000. `activityAt(time, activity)` adds entries; the result is the last entry at or before now, or null before the first entry. Also `byEntityAge`, `byHealthThreshold`, `createCustom(Type.ascending(fn))`.
- The brain holds one schedule, returned by `SmartBrainOwner.getSchedule()` at `makeBrain`. A custom value function could apply an offset, but the windows are fixed per brain: not good for reloaded species data or gene-shifted windows.
- `SmartBrain.updateCurrentActivity`: an activity in `getScheduleIgnoringActivities()` (default FIGHT) wins; else **the scheduled activity wins over the priority list** if its memory needs are met; else the priority list (`getActivityActivationPriority()`, default FIGHT, IDLE).
- So a scheduled REST beats HUNT and FEED, which the ladder puts above REST. It would need AVOID, FIGHT, HUNT and FEED in the ignoring set, or no schedule.

### Where a saved offset goes

- `Dinosaur` `addAdditionalSaveData`/read, beside `HUNGER_TIMES_KEY` (~:2102, :2152), drawn at first tick like `startFirstDay`. Or derived from the UUID (no save; `ScientificNames` already picks by UUID).
- Apply as `inSleepWindow(clock - offset)` (`floorMod` handles the wrap over 24,000). Give it one getter so F2.10 can return the leader's offset (D150).

## 7. "Sleep windows"

| Line | Verdict | Facts |
| --- | --- | --- |
| REST switches by `SmartBrainSchedule.byDaytime` | OPEN, conflicts with the ladder | see above. Simplest: a REST start test on `inSleepWindow`, as `Rest` does now |
| F2.5 sleep reads the window from here | BUILT | `SpeciesData.inSleepWindow` |
| Diurnal 16,000-24,000; nocturnal 4,000-12,000; cathemeral own | BUILT | `SleepWindow.java`, `inSleepWindow`; `SpeciesValidation.checkBehaviour` demands windows for cathemeral |
| Offset up to ±500, fixed at hatch, saved | OPEN | D150 |
| Baby: one extra nap, longer night | OPEN | no values anywhere |
| Shifted windows (trike 18,000-22,000 and 5,000-7,000; brachio 19,000-22,000 and 9,000-10,000; galli 17,000-21,000 and 3,500-5,000) | PARTLY | codec and files hold exactly these; nothing reads them. The mover is the nocturnal gene (F2.5). Note: the code has no nocturnal-gene reader, and `RiskBehaviour.FLIPPED_DAY_NIGHT` has none either |
| An animal with a shifted window keeps its own; F2.10 tests it | BLOCKED | F2.10 |

## 8. Audit 77 (stops staring)

| Line | Verdict | Facts |
| --- | --- | --- |
| "stops staring at a player who walked away" | OPEN, the setter does not exist | **No calm dinosaur looks at a player today.** `LOOK_TARGET` is set for water, feeder, food item, plant (`BlockPosTracker`), carcass, and the attack target (SmartBrainLib `SetWalkTargetToAttackTarget`), which can be a player |
| A look ends when the animal no longer sees it | OPEN | `DinosaurLookAtTarget` runs while the memory exists, with no sight test. Vanilla does the job: `LookAtTargetSink.canStillUse` = `PositionTracker.isVisibleBy`; `EntityTracker` asks `NEAREST_VISIBLE_LIVING_ENTITIES`. Add the same test there and clear the memory; leave the attack target out |
| A behaviour with a set look time keeps it | BUILT in effect | a `BlockPosTracker` is always "visible" |

For the new look-at-player: `NearbyLivingEntitySensor` (every 20 ticks) already fills the visible list, which includes players, so 40 ticks is met. SmartBrainLib's `SetPlayerLookTarget` needs `NEAREST_PLAYERS`, and `getSensors` has no players sensor. Radius: `behaviour.look_at_player_radius`.

## 9. Config table

Pattern for a new number: `J/config/SpeciesCoreConfig` (server file): `define...` with a comment, a getter through `read(...)` (default while unloaded) -> row and a sentence in `docs/config-reference.md` (`NublarConfigTest.everyKeyHasARowInTheConfigReference`) -> names in `en_us.json` by the NeoForge `ModLangProvider` datagen -> default and range in `T/config/SpeciesCoreConfigTest`. `ConfigDefaultsGuardTest` checks only stored keys.

**Species numbers go in the species file, not config**, where F1.15 built them: `behaviour.idle`, `carried_over.hunger_drain_days` (the plan lists it as `needs.hunger_drain_days`), `uncomfortable_threshold`, drink and stay times.

| Key | Verdict | Facts |
| --- | --- | --- |
| `needs.band.hunger.wants`, `.urgent` | PARTLY | 0.75 is `WANTS_FOOD_BELOW`; no key |
| `needs.band.thirst.wants`, `.urgent` | PARTLY, double source | wants = species `uncomfortable_threshold` |
| `needs.band.stamina.wants`, `.urgent` | OPEN | beside `rage_threshold` 0.4 and the built third |
| `behaviour.idle.weight.<act>` | STALE | per species in `behaviour.idle.acts`; the "6" for the main idle was replaced by `calm_ticks` |
| `behaviour.idle.sit_cooldown_ticks` | OPEN | no sit act: `SIT` is the lie-down clip `rest` |
| `behaviour.idle.greet_cooldown_ticks` | OPEN | `speak` is not in `AnimationChoice.IDLE` |
| `behaviour.look_at_player_radius` | OPEN | |
| Species `sleep_windows` | BUILT | |
| `sleep.offset_max_ticks` | OPEN | |
| Species `activity_window`, `call_interval_ticks` | BUILT | |
| Species `idle_pool` / `look_at_player` | STALE (`idle`) / OPEN | section 3 |
| `genes.aggression.temperament_line` | OPEN | |
| `genes.nocturnal.edge_shift_hours_max` | OPEN | reader is F2.5 |
| `genes.agility.turn_rate_spread` | BUILT | `SpeciesCoreConfig.java:46-51`, getter `:195`, read in `Dinosaur.java:2862` |

## 10. "Produces"

| Item | Verdict |
| --- | --- |
| Registered activity ladder with start and stop conditions | OPEN (only CORE, IDLE, FIGHT) |
| `NeedBands`, stress band edges | OPEN |
| `IdlePool` with per-species data | PARTLY: `IdleHabits`, `IdleRhythm` (pure), `pickIdle`, clip filter. Pick is on the client |
| `BehaviourGenes` | OPEN |
| Extended debug-status bytes | PARTLY: `URGENT_NEED`, `ACTIVITY` |

## 11. Acceptance lines of this part

| Line | Verdict | Facts |
| --- | --- | --- |
| `NeedBands` at 0.751, 0.749, 0.251, 0.249, 0 | OPEN | `T/entity/dinosaur/behaviour/NeedBandsTest` |
| Stress band edges with hysteresis | OPEN | pure function on (stress, threshold, margin, hysteresis). Needs `needs.stress_uneasy_margin` 20 and `.stress_hysteresis` 10, listed only in F2.5's table |
| 3 idle acts in 2,400 ticks, no other species' clip | PARTLY | `IdleRhythmTest.everyTwoMinutesHoldThreeDifferentActs:316`; no GameTest, client pick. Clips are read per model, so no foreign clip can play |
| Pool never repeats a variant (D411) | BUILT on the client | `IdleRhythmTest.threeActsInARowAreDifferent:260`; must move with a server pick. "The server picks, as before" is wrong: the client picks today |
| B114b: rare act, cooldown 3,600; no sit act in the Gallimimus pool | OPEN | no act cooldowns. No pool has a sit act |
| B13c: no reroll GameTest | OPEN, parts exist | `GT/SpeciesRecordSwap`; `GrowthGameTests.aReloadThatChangesMaxHealthKeepsTheWound:1107` (missing health stays); skin is a saved variant id resolved by `SkinSets.resolve`; genome, colours, variation are in saved `DinoData`. `stats.speed` sets no speed: change `movement.walk_speed`. "Client resource reload" needs a client GameTest |
| Audit 77: trike, wall, 40 ticks, looks again, timed look | OPEN | section 8 |

## 12. Parasaurolophus, Sorna Velociraptor, Sorna Brachiosaurus

| F2.3 table or list | Parasaurolophus |
| --- | --- |
| `activity_window` sentence | missing; file: diurnal (guess) |
| Sleep and call table | missing; file: call 1,800 (guess) |
| Shifted windows line | missing; file: 17,500-21,500 and 4,000-6,000 (guess) |
| Temperament list | missing; file: `flees`, `cornered_defence` true (D1238), so "scared" by the mapping |
| Idle clip table | missing; file `idle`: calm 160-320, `quadruped_to_stand` 4, `sniffground` 3, looks 2. Its clips also hold `shakebody`, `shakehead`, `sneeze`, `yawn`, `speak`, `call`, `call_2`; no `startled`, `idle2`, `scratch` |

The two Sorna animals are skin sets inside `velociraptor.json` and `brachiosaurus.json`, not species. They share the one `behaviour` block; only the clip filter differs by model. No F2.3 table names them.
- Sorna raptor: no `misc.idle`, `idle2`, `yawn`, `sniffair_2`, `restidle`.
- Sorna brachiosaurus: no `idle2`, `shakebody`, `scratch`, `yawn`, `sneeze`.

Clips the idle table promises that the files do not have: rex `startled`; dilo `idle2`, `startled`; trike `idle2`, `shakebody`, `scratch`, `startled`, `yawn`, `sneeze`; brachio `startled`; galli all but the looks, `sniffair`, `startled`. `startled` and `speak` are not idle acts in code (`AnimationChoice.java:35,42`).

## 13. F2.3 and F2.5 border

| Item | F2.3 builds | F2.5 builds |
| --- | --- | --- |
| Sleep window | **both name it**: REST switch on the window | sleep in it, drowsy and rouse rolls, `sleep.full_share` |
| Offset ±500 | roll, save, apply | tests it in acceptance |
| No REST when hunger or thirst urgent | **both**: ladder rule | "Starving stays awake" below 25 % |
| Need bands | function, keys, events | heal stop below urgent (D771), band idle weights |
| Stress bands | **both**: pure edges with hysteresis | the meter, `IS_STRESSED`, idle scaling |
| Band byte and stick | **both**: the byte | adds stress and need band to the readout; "only on change" test |
| AVOID and FIGHT ignore REST | the rule | wake on hit (audit 84), hunter near |
| `shifted_sleep_windows`, nocturnal gene | data and `BehaviourGenes` mapping | first reader |
| Baby nap | F2.3 only | - |
| Memories with end times, `SLEEP_COOLDOWN`, `WAKE_LOCK` (audits 74, 75) | - | F2.5 |

So that F2.5 can go on, F2.3 must give it: the REST activity, `inSleepWindow` with offset, `NeedBands` with events, the pure stress edges, the byte, and `BehaviourGenes`.
Stale in F2.5: "Today in the code: `tickHunger` kills at zero hunger" (it does not).

## 14. Tests that pin present behaviour

| Test | Changes when |
| --- | --- |
| `T/util/DinoNeedsUtilsTest` (`wantsFood` lines at 74.9, 75, 90, 90.1) | only if bands replace the flag |
| `T/entity/dinosaur/ai/task/RestTest` (`sleepsNow`, `isDown`, `StillTicks`) | REST rework or urgent gate |
| `SpeciesDataCodecTest.inSleepWindowFollowsTheActivityWindow:370` | if `inSleepWindow` takes the offset |
| `GT/LivingSwimmerGameTests.aStarvingAnimalThatIsTiredFromASwimRestsAndThenGoesToItsFood:264` | urgent gate without the water-tired exception |
| `GT/BodyRuleGameTests.aRestEndsExactlyAtTheMaximumOfTheStamina:1193`, `GT/SwimEffortGameTests:383,409`, `GT/PreyGameTests.aHunterThatGaveUpStartsNoHuntUntilItsRestEnds`, `GT/CarcassChoiceGameTests.aHitTiredHunterGoesBackToItsCarcassBeforeItRests`, `GT/FailedGoalGameTests.aHungryRaptorEatsAtItsFeederAfterItsSleep` | ladder order, offset, or stamina line |
| `GT/DebugToolGameTests.aThirstyRestingAnimalShowsThirstAndRest:217` | new status byte format |
| `GT/DinosaurNeedGameTests.thirstyFollowsTheBar:634` | only if the thirst line moves |
| `T/.../animation/IdleRhythmTest`, `AnimationChoiceTest`, `ModelClipsTest` | pick moves to the server |

## Needs an answer (player sees it)

1. Which stamina share makes an animal lie down: 40 % (today), the new "urgent" 33 %, or "wants" 75 %?
2. Does a scared Gallimimus or Parasaurolophus with a high aggression gene fight back (line under the table), or only when cornered (table, D711, D1238)?
3. "REST does not start while hunger is urgent": does an exhausted or water-tired starving animal still rest? Today it does, or it never gets stamina back.
4. Does a **fed** carnivore with +50 % aggression start hunts ("when hungry, or by the aggression gene")?
5. Ladder puts HUNT and FEED above REST: a hungry animal stays up in its sleep window. Today a carnivore sleeps instead of hunting. Confirm the change (the schedule line would do the opposite).
6. "Alone" turns urgent: when stress reaches uneasy (F2.3 line, about 15 minutes) or after 3 in-game days (D106)? Can wait for F2.5.
7. Baby nap and longer night: no numbers.
8. Parasaurolophus: confirm temperament, window, call and shifted numbers (all guesses in the file).

## Technical choices (recommendation)

- `NeedBands` has no hysteresis; keep `IS_HUNGRY`/`IS_THIRSTY` as they are.
- Thirst WANTS: pass the species `uncomfortable_threshold`; add no second `needs.band.thirst.wants` source without a rule for which wins.
- Keep `behaviour.idle` as the pool; no `idle_pool` key, no config weights.
- No `SmartBrainSchedule`; a start test on the window.
- Offset: derive from the UUID unless the lead wants it saved.
- `look_at_player` in a new flat sub-record.
- Temperament: meat test by `MeatDiet`; drop the passive row or merge it with scared.
- Fix in passing: `docs/species-data-reference.md` names `HerdNeeds` and `JourneyPolicy` (classes not found), and the `inSleepWindow` Javadoc speaks of a herd.
