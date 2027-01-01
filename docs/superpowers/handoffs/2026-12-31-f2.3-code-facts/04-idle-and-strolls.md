# F2.3 code facts 04: idle pool, strolls, idle config, idle art, idle acceptance

Read on 2026-12-31, branch m1/f2.3 (c8758ba01). No Gradle, no game run. All "in game" effects are read from code.
Paths: `J` = `common/src/main/java/net/dumbcode/projectnublar`, `ED` = `J/entity/dinosaur`, `T` = `common/src/test/java/net/dumbcode/projectnublar`, `BL` = `docs/plan/engineering-backlog.md`.

## 1. How idle works today

| Piece | Fact |
| --- | --- |
| Species data | `behaviour.idle` = `calm_ticks` [min,max] + `acts` (weight by clip name; no entry = 1, 0 = never). `J/api/animation/IdleHabits.java`. Calm max 600, 24 weights |
| Candidate acts | Fixed list in `AnimationChoice.IDLE` (`ED/animation/AnimationChoice.java:42`): idle2, sniffair, sniffground, lookleft, lookright, lookaround, shakehead, headshake, head_shake, shakebody, scratch, scratch_2, sneeze, yawn, sniffair_2, curious, snort, head_tilt, peek_left, peek_right, claw_tap, quadruped_to_stand |
| Pick | Each CLIENT: `IdleRhythm.next` (`IdleRhythm.java:84`), `pickIdle` (`AnimationChoice.java:225`), `ModelClips.idle` (`:451`), `DinoAnimator.idle` (`:872`). Never the last 2 acts while a 3rd is free |
| Length | blend (5 ticks, sniffground 10) + one clip cycle; hold clips at least 40 ticks (`ModelClips.ticksOfAct`, `:181`) |
| Missing clip | Dropped: `DinoAnimationAvailability.inFile` (no clip, or 0 bones) |
| Main idle only | Floating, get-up with no get-up clip, animal on a screen |
| Server idle brain | `Dinosaur.getIdleBehaviours` (`ED/Dinosaur.java:3096`): one `FirstApplicableBehaviour`; last entry `SetRandomWalkTarget().setRadius(10, 4)`, speed `strollModifier()` |
| Pause | `Linger.mayStroll`: 200 to 600 ticks, marked "F2.3 removes it". `Linger.stayFor` (stay after a drink or meal, `Drink.java:202`, `RoundMeal.java:190`) is NOT the temporary part |
| Server one-shot | STARTLED only: `DinoOneShots.checkStartle` (`:65`) + `StartleWatch` (6 blocks, approach, cooldown 400). Threat = survival player, hostile mob, any carnivore dinosaur (also a pack mate) |
| Dead code | `IdleAnimationBehaviour` (empty, not wired) |

## 2. Scope lines: "Idle pool per species" (BL:4990-4996)

| Line | Verdict | Facts and simplest way |
| --- | --- | --- |
| IDLE runs one SBL `OneRandomBehaviour` over `idle_pool` | OPEN | SBL 2.0.3 has `OneRandomBehaviour` with weights. It goes where `SetRandomWalkTarget` stands now (`Dinosaur.java:3139`); short wander becomes one entry. No key `idle_pool`: the data is `behaviour.idle` (STALE) |
| Each act runs for clip length or duration, then pick again | PARTLY | Client only. F1.15 adds a calm time between two acts |
| Rare acts have cooldowns | OPEN | None anywhere. Would go in the new pure `IdlePool` |
| Never the same clip variant twice in a row (D411) | BUILT on client | `pickIdle` (stricter: last 2). Server pick can reuse the same pure method |
| The server picks, "as before" | OPEN, "as before" is STALE | Today the client picks. F1.15 D8 left the server pick to F2.3 |
| Missing clips drop out | BUILT on client | Server needs the same list: `DinoAnimationLengths.clipNames` gives names and seconds only, not bone count or loop type |
| Never play another species' clip | PARTLY | Each model reads only its own file. But Gallimimus `startled` is a copy of the Velociraptor clip (art-list, Gallimimus "Startled": Placeholder) and plays today |
| Start weights (proposal, lead decides) | STALE | F1.15 shipped per-species weights and `calm_ticks` in `data/projectnublar/species/*.json` |

## 3. Act table (BL:4996-5005)

| Act, plan weight | Verdict | Facts |
| --- | --- | --- |
| Stand, main idle + sway, 6, 40-120 ticks | STALE | BUILT another way: calm 100 to 560 ticks per species (`IdleRhythm`). Sway: `IdleSway`, always on. No `misc.idle`: Velociraptor Sorna (no clip), Triceratops (empty clip): they stand still |
| One clip variant each, 1, clip length | PARTLY | Client; species weights, not all 1 |
| Look at mate / still player in 8, 2, 45-90, "It faces it" | OPEN; "faces it" STALE | No body may turn on the spot (lead 2026-12-27, D346). See section 8 |
| Short wander, 2, until arrival | PARTLY | The stroll exists, outside any weighted pool |
| Sit briefly, 1, 200-400, cooldown 3,600 | BLOCKED (art) | No model file has a `sit` clip. BL row: off with no own sit clip (D176). So off for all seven species today. See section 7 |
| Greet, 1, clip length, cooldown 1,200, speak clip | OPEN | `speak` exists (section 4), nothing plays it, no sound. Needs partner: server |
| Sentry, none until F2.10 | OPEN, correct to leave | Only Gallimimus has `sentry` (4.74 s); nothing plays it |
| Idle graze, 2, off until F2.9 | OPEN, correct to leave | `GrazePlant`/`WalkToPlant` graze when HUNGRY only |

## 4. Acts per model: clip seconds and weight today

Cell: `seconds (xW)`; no `(x)` = weight 1. "-" = no clip in the file. "idle" = the client pool plays it. **n/p** = clip exists, nothing plays it.
Rex = female file; male differs only where "f/m". Sorna = JP3 model files.

| Plan act / clip | Rex f/m | Raptor | Raptor Sorna | Dilo | Trike | Brachio | Brachio Sorna | Galli | Para |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| calm_ticks | 240-440 | 120-240 | 120-240 | 320-560 | 240-440 | 240-400 | 240-400 | 100-200 | 160-320 |
| main idle `misc.idle` | 3.54 | 3.71 (note a) | - | 3.54 | empty | 8 | 8 | formula | 8 |
| idle 2 `idle2` | - | 7 | - | - | - | 5.04 | - | - | - |
| curious | - | - | - | 4.92 (x3) | - | - | - | - | - |
| ground peck | - | - | - | - | - | - | - | - | - |
| look `lookleft`/`lookright` | 2.5 (x2) | 2.2 (x3) | 0.54 / 4.33, hold (x3) | 0.46, hold (x2) | 3.2 (x2) | 9.63 (x2) | 1, hold (x2) | 2.38 (x3) | 3 (x2) |
| sniff air `sniffair` | 6 (x3) | 5.79 (x2) | 5.79 (x2) | 4.54 | 5 | 4.4 (x2) | 10.04 (x2) | 7.88 | 5.42 |
| sniff ground `sniffground` | 7.58 (x3) | 4.4 (x2) | 5.5 (x2) | 6.29 | 6 (x3) | 12.54 | 14.71 | - | 4.6 (x3) |
| `shakehead` | 3.33/3.79 | 4.33 | 4.33 | - | - | 2.2 | 4 | - | 2.2 |
| `headshake` / `head_shake` | - | 3.79 | 3.33 | 2.04 | 3 | - | - | - | - |
| `shakebody` | 2.5 | 1.92 | 1.92 | 1.92 | - | 3.96 | - | - | 3.51 |
| `scratch` | 5.63/6.67 | 1.75 | 1.75 | 4.63 | - | 12.38 | - | - | - |
| `scratch_2` | 4.58 | - | - | - | - | - | - | - | - |
| yawn | 4.6 | 2.7 | - | 3 | - | 4.6 | - | - | 3.6 |
| sneeze | 4.71 | 4.62 | 4.66 | 2.24 | - | 6.61 | - | - | 2.89 |
| `sniffair_2` | - | 3.8 | - | 3.8 | - | 6.63 | - | - | - |
| `snort` | 1.5 | - | - | - | - | - | - | - | - |
| `lookaround` (x3) | - | 4.6 | 5.46 | - | - | - | - | - | - |
| `head_tilt`, `peek_left`, `peek_right`, `claw_tap` | - | 2.8, 3.2, 3.2, 4 | - | - | - | - | - | - | - |
| `quadruped_to_stand` (x4), with `stood_idle` + `drop_to_quadruped` | - | - | - | - | - | - | - | - | up 1.67 + 100 ticks + down 1.6 |
| startled (one-shot, not idle) | - | 3.71 | 3.71 | - | - | - | - | 3.71 (copy) | - |
| speak | 2.96 n/p | 2.96, `speak_2` 1.13 n/p | 1.13 n/p | 1.86, `speak2` 1.5 n/p | 2.79 n/p | 2 n/p | 2 n/p | - | 2.08 n/p |
| call 2 | `call_2` 2.88 n/p | - | - | `call2` 1.75 n/p | - | `call_1` 5.5 n/p | - | - | `call_2` 4.79 n/p |
| sentry | - | - | - | - | - | - | - | 4.74 n/p | - |

- a: Raptor `misc.idle` is bone-for-bone its `startled` clip.
- Other clips nothing calm plays: `roar_2` (rex), `bark_signal` (raptor), `sleep` (dilo, raptor), `sleep_down` (para), `fold_frill` (dilo), `lookleft_hold`/`lookright_hold`, `left_claw_down`/`right_claw_down`, `tailwhip`, `Stomp`, `rest2` (brachio Sorna), `sniffground_old` (para).
- `claw_tap`, `peek_*`, `head_tilt`, `snort` DO play today. `startled` plays only as a reaction.
- Scope table BL:5009-5016 vs files:
  - No Parasaurolophus row (STALE: seventh species).
  - Named but not in the file: Rex startled; Dilo idle 2, startled; Trike idle 2, shake body, scratch, startled, yawn, sneeze (has sniffair, sniffground, look, headshake, speak); Brachio startled; Galli idle 2, ground peck, sniff ground, head shake, shake body, scratch, speak, yawn, sneeze.
  - Gallimimus pool today = 3 acts (sniffair, lookleft, lookright).
  - In the files and playing, but not in the plan table: lookaround, sniffair_2, scratch_2, snort, head_tilt, peek, claw_tap, quadruped_to_stand.

## 5. Client pick against server pick

What the server knows today: walk target, activity byte, eat/drink/sit/rest/rise flags, `ONE_SHOT`, `ACTION_VARIANT` (server picks the meal and drink clip), species `behaviour.idle`, clip seconds (`DinoAnimationLengths`). It knows nothing of the idle act now playing.

| Act | Must the server know? | Why |
| --- | --- | --- |
| Calm time + main idle + sway | No | No effect outside the picture |
| Clip variants (sniff, look, shake, scratch, yawn, sneeze...) | Yes | Stroll cuts them (D8); BL says server picks (D411); spec `feature-specs.md:1952` "no two herd mates the same act on the same tick" (proposal); two players see the same |
| `quadruped_to_stand` | Yes | An act of about 8 s on two legs; a stroll breaks it off |
| Look at animal / still player, greet | Yes | Partner, side, cooldown, later sound |
| Sit | Yes | Pose flag, holds back walks, cooldown |
| Short wander, sentry, idle graze | Yes (server already) | |
| Startled | Already server | |

**D8: how often a stroll cuts an act** (my simulation: 100,000 stands, file values, pause 200-600, clip lengths; ignores brake ticks and startles):

| Model | Started acts cut | Stands with no act | Whole acts per stand |
| --- | --- | --- | --- |
| Rex | 36 % | 35 % | 0.41 |
| Raptor / Sorna | 23 % / 26 % | 2 % | 1.07 / 1.00 |
| Dilophosaurus | 42 % | 60 % | 0.23 |
| Triceratops | 34 % | 35 % | 0.43 |
| Brachio / Sorna | 52 % / 44 % | 30 % | 0.33 / 0.39 |
| Gallimimus | 23 % | 0 % | 1.22 |
| Parasaurolophus | 32 % | 11 % | 0.69 |

**Smallest fix:** move the pick to the server, as F2.3 asks anyway. A client-only fix cannot work.
- Server: the pure `IdleRhythm` + `pickIdle` (no GeckoLib in them); lengths from `DinoAnimationLengths` (add loop type for the 40-tick hold).
- One new synced byte (act index), appended after the last accessor `STEP_STATE` (`Dinosaur.java:401`). Same pattern as `ACTION_VARIANT` and `ONE_SHOT` (`OneShotState`).
- Stroll start condition: "no act runs". Put it before `linger().mayStroll` while that exists.
- Client keeps: main idle, floats, screen, come-down from two legs; plays the synced act.

## 6. Walk and stand times; one long stroll

Lead's picks (seconds, walks / stands, mixed): Rex 10-20/10-25, 40-90/15-30. Trike 1-2/30-90, 2-4/15-45, 15-30/30-60. Brachio 5-10/15-45, 20-60/30-90, 3.5/15-45. Galli, Raptor, Dilo, Para: not asked. OPEN: nothing holds them; no data key exists.

**Today's stroll:** `SetRandomWalkTarget` radius 10 xz, 4 y. That is about 14 blocks at most: under 10 s for any species. It does NOT fit a 40-90 s walk.

| Walk | Calm speed (F2.2 design, line 33) | Way needed |
| --- | --- | --- |
| Rex 40-90 s | 3.8 blocks/s | 150-340 blocks |
| Rex 10-20 s | 3.8 | 40-75 |
| Brachio 20-60 s | 1.5 | 30-90 |
| Trike 15-30 s | 1.6 | 25-50 |
| Trike 1-2 s | 1.6 | 1.5-3 (turning radius is 4; see Needs an answer) |

**What limits one walk:**

| Limit | Value | Where |
| --- | --- | --- |
| Path length of one search | `FOLLOW_RANGE` 35 blocks (vanilla `PathNavigation.getMaxPathLength`) | `Dinosaur.java:3497`; no species overrides |
| Places a search looks at | species `path_node_cap` 200 | `PathSearch.visitedShare` |
| Order clock (`OrderProgress`) | No total time limit. 100 ticks with no block of progress = a try; 3 tries = NO_WAY | `OrderProgress.java:23-40` |
| Library walk timeout | Switched off: `ChaseWalk.timedOut` false. Cooldown after a walk 0-39 ticks (SBL `MoveToWalkTarget`) | `ChaseWalk.java` |
| Closed ways | Only after a failed corner, per order | `ClosedWays`, `OrderProgress.Closure` |
| `WalkPlan` / `WalkPlanner` | Curve look-ahead and braking to the path end; no limit on the whole walk | |
| Loaded land | A radius over 31 must use the loaded-chunk guard | `SoloHuntRoamBehaviour.reachInLoadedLand` (radius 40) |

So a bigger radius alone tops out near 35 blocks (about 9 s for a rex).

**One long stroll from what exists:** chain legs.
- Hold "walk until game time T" per animal. While it runs, set the next `WALK_TARGET` before the walk brakes, with `DefaultRandomPos.getPosTowards(..., heading, Math.PI / 2)` (vanilla; already used in `ChaseWalk.findDetour`), so no U-turn.
- SBL replans mid-walk when the target moves more than 2 blocks (`MoveToWalkTarget.tick`); each new goal is a new order (`ChaseWalk.attemptNewPath` -> `beginOrder`).
- Keep one `strollModifier()` for all legs. Call `YoungGuard.mayStrollTo` per leg. Lab hatchling home and fences still apply.
- Not tried: whether speed carries smoothly over the replan. Test it first.
- T replaces `Linger`'s pause; the stand time after T can use `Linger.stayFor`.

**Acceptance audit 73** ("target it stands on is gone in the same tick, new one within 200 ticks"): OPEN.
- SBL 2.0.3 `MoveToWalkTarget.checkExtraStartConditions` returns false for a reached target and does NOT clear it (bytecode; vanilla's `MoveToTargetSink` does). `SetRandomMoveTarget` needs `noMemory(WALK_TARGET)`. So a target set on the animal's own block stays and it never strolls again (inferred, not reproduced). `ChaseWalk` is the place to fix it.
- "New one within 200 ticks": fails with today's pause (200-600) and contradicts the Triceratops stands of 15-90 s (300-1,800 ticks).
- "A target another behaviour set stays": needs the BD-33 ownership ledger (not my part).

## 7. Sit briefly

| Model | `rest` (lie down) | `restidle` | `getup` |
| --- | --- | --- | --- |
| Rex f/m | 3.96 | yes | 3.38 |
| Raptor | 1.38 | yes | none |
| Raptor Sorna | 1.38 | none (holds last frame) | none |
| Dilo | 2.88 | none (holds) | 2.93 |
| Triceratops | 2.29 | empty (holds) | empty |
| Brachio / Sorna | 4.54 / 8.25 | none (holds) | 4.54 / 7 |
| Gallimimus | static copy of the stand | static copy | none |
| Parasaurolophus | 2.96 | yes | 2.92 |

- `Rest` cannot give a short sit as it is: it starts only when `Rest.isDue` (tired or sleep window), and `Rest.tick` clears `IS_RESTING` on the first tick outside the window at full stamina. A short sit needs its own reason and end time.
- Full lie-down + get-up costs about 8 s (rex) on top of the 10-20 s sit.
- It lies down, it does not sit. D176 and art-list say the rest clip does not serve as sit for Triceratops and Brachiosaurus. Artist sit sources exist outside the mod: rex `resting/sit` (art-list: Needs export), raptor `..._sitting.dca` (Needs conversion).

## 8. Greet and "look at an animal or a still player"

- Nothing greets. Nothing looks at a player or an animal.
- `LOOK_TARGET` writers: walks to water, feeder, item, plant and carcass only. `DinosaurLookAtTarget` turns it into `LookControl`.
- Head limit: `getMaxHeadYRot()` = 2 degrees, `getHeadRotSpeed()` = 2 (`Dinosaur.java:2666`). `DinoBodyRotationControl.turnBody` holds the head to it.
- The model draws no head turn at all: `DinosaurGeoModel` passes no head tracking and no code writes a head bone from yaw or pitch (only `IdleSway`). Read from code, not checked in game.
- SBL `SetPlayerLookTarget`, `SetRandomLookTarget` exist and are unused. F2.13 owns the head and neck turn.
- Standing animal before F2.13: only a clip. `lookleft`/`lookright` picked by the side of the other animal is possible on every model; the angle is the clip's, not the target's. Body turn is forbidden.
- Line "`look_at_player` true for herbivores": no key exists (BL:4958).

## 9. Sounds of idle acts

| Sound | Plays today |
| --- | --- |
| Ambient: T. rex breath (`TyrannosaurusRexEntity.java:195`, 5 files), Parasaurolophus ambient (3 files) | Vanilla `Mob` ambient timer, not tied to any act |
| Other five species | No ambient sound |
| speak, call 2, yawn, sneeze, snort, startled | No sound event, no file. Art-list: Missing (F2.15) |
| Clip keyframe sounds | No clip file has any; `DinoAnimator.reportKeyframes` only logs |
| Roar (`ThreatDisplay`), journey call (Para) | Not idle acts |

`call_interval_ticks` is read by validation and data code only; no behaviour calls.

## 10. Newer clips in the assets repo

Local clone `../ProjectNublar-Assets` beside the repo; HEAD 65bf185 = remote master. Mod's last clip imports: 60912ad65 / 472a6343f / dfa7a0283 (2026-12-29). None of the clips below is in the mod. Rigs and export not checked.

| Asset commit | File | New or changed clips |
| --- | --- | --- |
| e5fb4ac (12-31, Omar) | rex `tyrannosaurus_adult` | new `look_up`, `look_down`, `look_behind_left`, `look_behind_right` (3.4-3.6 s) |
| e5fb4ac | rex ember (male) | changed `run`, `shake_head`; new unnamed `animation` |
| e5fb4ac | dilo v2 | new `frill_wave`, `frill_rattle_loop`, `frill_flash`, `venom_drool`, `venom_charge` |
| e5fb4ac | raptor jptlw | new `snort`, `look_up`, `look_down`, `look_behind_left/right`, `warning_snap`, `track_flyer`, `skid_turn_left/right`; changed `bark_signal` |
| 3610f17 (12-29, later than the import) | gallimimus | new `yawn` 2.8, `sneeze` 1.5, `speak` 1.2, `sniffair_new` 3.4, `call`, `call_1`, `flock_call`; changed `walk`, `run`, `lookleft`, `lookright`, `flinch` |
| f67455f (12-29, later than the import) | brachio V2 | new real `drink` 12.29 (mod has a stand-in) |

Also older, not in the mod: `triceratops_adult_V2.bbmodel` (another model than the mod's) has idle, yawn, sneeze, shakebody, shakehead, snort, speak_1/2, call_1/2, bellow.

## 11. Config keys (BL:5053-5069, idle rows)

| Key | Verdict | Facts |
| --- | --- | --- |
| `behaviour.idle.weight.<act>` 6,1,2,2,1,1,2 | STALE | Weights are species data `behaviour.idle.acts`, per clip name. A server config key would be a second place |
| `behaviour.idle.sit_cooldown_ticks` 3,600 | OPEN (moot while sit is off) | Not found in code or `docs/config-reference.md` |
| `behaviour.idle.greet_cooldown_ticks` 1,200 | OPEN | Not found |
| `behaviour.look_at_player_radius` 8 | OPEN | Not found |
| Species `idle_pool` | STALE | `behaviour.idle` does this job (`SpeciesData`, `SpeciesValidation.checkIdle`, `SpeciesProjection`) |
| Species `look_at_player` | OPEN | Not found |
| Species `call_interval_ticks` | BUILT (data only) | In every species file |
| Walk / stand times | OPEN, no row in the plan | Natural place: species `behaviour.idle` |

## 12. Art part (BL:5078-5083)

| Clip | Models that lack it (of 9 columns in section 4) |
| --- | --- |
| idle 1 (`misc.idle`) | Raptor Sorna; Trike (empty); Galli's is a formula |
| idle 2 | all but Raptor and Brachio |
| yawn | Raptor Sorna, Trike, Brachio Sorna, Galli (asset has one) |
| sneeze | Trike (V2 asset has one), Brachio Sorna, Galli (asset has one) |
| sit | all |
| curious | all but Dilo |
| ground peck | all (Galli is the one that needs it) |
| sentry | all but Galli (nothing plays it) |
| startled | all but Raptor, Sorna, Galli (copy) |
| shake body | Trike, Brachio Sorna, Galli |
| scratch | Trike, Brachio Sorna, Galli, Para |
| speak | Galli (asset has one) |

"A species with missing clips plays a shorter pool": BUILT on client. "Rows are a gate of F2.12, not of this package": no code. STALE in part: art-list calls Trike Sniff/Look done and lists no yawn, but the V2 asset clips exist.

## 13. Idle acceptance (BL:5089-5092, 5096)

| Line | Verdict | Facts |
| --- | --- | --- |
| 2,400 ticks, at least 3 different acts, no clip of another species (log) | PARTLY | Holds for a PINNED animal: `IdleRhythmTest#everyTwoMinutesHoldThreeDifferentActs`, `fabric/.../clientgametest/IdleRhythmClientGameTest` (2,400 ticks, on its place). A strolling one does 1 to 2 (F1.15 hand-back D8). No GameTest on the server, no act log. With the lead's long walks, an animal can walk 40-90 s of the 120 |
| Pool never returns the same variant twice in a row (D411) | BUILT for `pickIdle`; test `IdleRhythmTest#threeActsInARowAreDifferent` | `IdlePool` can call it |
| B114b: 1,200 ticks, rare act cooldown 3,600, two fillers; Galli pool holds no sit | OPEN | No cooldowns. Pure test beside `IdleRhythmTest`. Sit line is true today (no sit act exists) |
| Audit 73 | OPEN | Section 6 |
| B13c: reload changes health, speed, skin, idle pool; genome and looks stay | OPEN | No test (searched "reroll", "B13c"). Idle part works on the client now: `Dinosaur.idleHabits()` (`:1892`) reads the synced projection at each pick. A server pick must read species data at each pick too |

## 14. Tests that pin today's behaviour

| Test | Changes when |
| --- | --- |
| `T/entity/dinosaur/LingerTest`: theFirstAskAfterAStrollStartsOnePause, thePauseIsDrawnOnce, afterAYesTheNextAskDrawsANewPause, aStrollThatFoundNoPlaceTriesAgainInTheNextTick, aStayAndAPauseGiveTheLongerOfTheTwo; also `common/src/test/required-tests.txt:4749-4754` | Pause removed (aShorterSecondStayDoesNotCutALongerOne stays) |
| `J/gametest/LingerGameTests#aLoneAnimalStandsBetweenTwoStrolls` (`GameTestInit.java:3137`) | Pause or stand times change |
| GameTests using `linger().stayFor` (`ActReachGameTests:842`, `FailedGoalGameTests:484,613`, `GrazeGameTests:694`) | Only if `stayFor` goes or acts can still start a walk |
| `T/.../animation/IdleRhythmTest` (all) | Server pick, cooldowns, new pool |
| `ModelClipsTest`: anActPlaysItsWholeCycleAfterItsBlend, theEntryOfAnIdleIsThatOfTheClipThatPlays, aChangeToAModelThatLacksThePresentIdlePicksAnIdleOfTheNewFile, aModelWithNoMainIdle* (2), aCalmTimeAfterAWalkIsAWholeOne | Client no longer picks |
| `DinoAnimatorTest`: anAnimalOnAScreen* (2), eachActHasTheBlendOfItsPose, anAnimalThatComesBackIntoViewIsCalmFirst, aShortLookAwayDoesNotPutOffTheNextAct, theIdleAfterAWalk..., anIdleThatPlaysOnceEndsWithoutATwitch, aReloadStartsTheIdle..., theIdleEdgeFires..., aRestWithNoClipCounts... | Same |
| `StandingAnimalTest` (2 methods), `ParasaurolophusClipsTest` (goes up and down) | Same |
| `AnimationChoiceTest`: anActComesOnlyFromAvailableNamesAndIsNeverTheMainIdle, aFloatingAnimal..., aGetUp... | Only if `pickIdle` moves or changes |
| `SpeciesDataCodecTest#theIdleHabitsReadTheirKeys`, anActOfTheWeightOneIsLeftOut; `SpeciesProjectionTest#theIdleHabitsReadBackAsWritten` + refusals; `SpeciesProjectionBudgetTest#theSyncCarriesTheIdleHabitsOfTheShippedSpecies` | New data keys, or idle leaves the projection |
| `IdleRhythmClientGameTest` | Server pick |

`StrollPaceTest` and `StartleWatchTest` stay. `RestTest` changes only with a short sit.

## Needs an answer (player sees it)

1. Walk and stand times for Gallimimus, Velociraptor, Dilophosaurus, Parasaurolophus. Not asked yet.
2. Rex walks of 40-90 s are 150-340 blocks. Its room need is 3,200 blocks (about 57 x 57), so it would circle its paddock. Keep the seconds, or cap by distance?
3. Triceratops "1-2 s walk": 1.5-3 blocks, under its 4-block turning radius and about its speed-up time. Meant as a few steps straight on?
4. Do idle acts run inside the lead's stand times (today's calm_ticks then decide how many acts fit)? With 10-25 s stands and 12-22 s calm, many rex stands show no act. Keep calm_ticks, or shorten them?
5. "3 different acts in 2 minutes" while strolling: does it count for a free animal or only a standing one?
6. Sit: stay off (D176), or let "rest" serve as a short lie-down on models with a get-up clip (rex, dilo, brachio, para)?
7. Look at a mate or player before F2.13: the head cannot turn visibly and the body may not. Use lookleft/lookright by side, or leave the act to F2.13?
8. Greet: the speak clip is silent until F2.15. Ship it now or with the sounds? Gallimimus has no speak clip in the mod (the asset now has one).
9. `startled` in the idle pool (BL table): a fright for no reason now and then, or only the reaction it is today?
10. Import the newer asset clips (section 10) in this package, or in F2.12? Gallimimus would get yawn, sneeze, speak; rex and raptor get look up/down/behind.
11. Audit 73's "new target within 200 ticks" against stands up to 90 s: which number holds?

## Technical choices

- Server pick: reuse `IdleRhythm` + `pickIdle`, or wrap each act as an SBL behaviour under `OneRandomBehaviour` (BL wording). One pure class is simpler to unit-test (B114b).
- After the move, drop `IdleHabits` from `SpeciesProjection` (client needs no weights) or keep it for screens.
- `DinoAnimationLengths` must also read loop type; it does not see empty clips (matters for main idle and restidle only).
- A player who joins in mid-act: play from the start, or skip to calm.
- Fix the reached-target case in `ChaseWalk` (clear the target when `isThere`), not in a new behaviour.
- `StartleWatch` counts a pack mate as a threat (`DinoOneShots.isThreat`): a startle will cut server idle acts in a pack.
