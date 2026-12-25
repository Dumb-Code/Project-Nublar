# Check A: Tasks 1, 2, 3, 4, 5, 28 and the tables of "The body: boxes, trunk and reach"

Checked at 57332ee5. The graph was not used: there is no `graphify-out/` in this worktree or in the main checkout, and building one would write into the repository. All facts below are read in the files. No 26.2 sources jar existed yet; vanilla facts are from the bytecode of the merged 26.2 jar (`~/.gradle/caches/fabric-loom/minecraftMaven/.../minecraft-merged-deobf-26.2.jar`).

## 1. Corrections

@@ 70
OLD: Task 28 in group 1 (three count lines)
NEW: Task 28 in group 1 (six count lines)

@@ 77
OLD: `BodyFit.boxClear` (500 to 505) asks vanilla's
NEW: `BodyFit.boxClear` (518 to 524) asks vanilla's

@@ 77
OLD: `HerdMoveControl` (766, 1100, 1457)
NEW: `HerdMoveControl` (767, 1101, 1458)

@@ 77
OLD: (`P/FenceAwareNodeEvaluator.java:111`, 113).
NEW: (`P/FenceAwareNodeEvaluator.java:114`, 116).

@@ 89
OLD: `HerdMoveControl` 868 to 901
NEW: `HerdMoveControl` 869 to 902

@@ 95
OLD: 46 packages of the mod lie on such a circle (259 pairs in the store)
NEW: 45 packages of the mod lie on such a circle (235 pairs in the store)

@@ 104
OLD: | `HerdMoveControl` (1,531 lines, 11 jobs) |
NEW: | `HerdMoveControl` (1,532 lines, 11 jobs) |

@@ 113
OLD: | `BodyFit` (674) |
NEW: | `BodyFit` (696) |

@@ 353
OLD: OptionalDouble movement().adultStepHeightBlocks();
NEW: Optional<Double> movement().adultStepHeightBlocks();   // Optional<Double>, as every optional key of these records: a record accessor has the type of its codec field

@@ 359
OLD: OptionalDouble group().pitchOpenBlocks();  OptionalDouble group().pitchTightBlocks();
NEW: Optional<Double> group().pitchOpenBlocks();  Optional<Double> group().pitchTightBlocks();

@@ 558
OLD:  Correct the page: `departure_clear_blocks` is 2.
NEW:  The page has `movement.reverse.departure_clear_blocks` 2.0 already: no correction is needed.

@@ 572
OLD: The class keeps its name: nine classes call it, and a new name gives nothing in play.
NEW: The class keeps its name: twelve main classes and six GameTest classes call it, and a new name gives nothing in play.

@@ 576
OLD: (`getBbWidth()` at 1112, 1459 and 1520 before the split
NEW: (`getBbWidth()` at 1113, 1460 and 1521 before the split

@@ 576
OLD: the second argument of the tight threshold at 1459 (`box.width()`)
NEW: the second argument of the tight threshold at 1460 (`box.width()`)

## 2. Text the task needs

@@ 70
OLD: Species files, `A/SpeciesData.java`, `A/SpeciesValidation.java`, `docs/species-data-reference.md`: Task 1 only.
NEW: Species files, `A/SpeciesData.java`, `A/SpeciesValidation.java`, `docs/species-data-reference.md`, `docs/samples/species/example_species.json`, the pages `docs/species/*.md`: Task 1 only.

@@ 346
OLD:     public double chestRulePitch(BodySpine ahead);   // ahead.tailReach + this.chestReach
NEW:     public double chestRulePitch(BodySpine ahead);   public static BodySpine ofBox(double width, double height);   // ahead.tailReach + this.chestReach; ofBox: the spine of a species with none: both trunk boxes are one square of the box width round the origin, from 0 to the box height, half width = width / 2, all four reaches 0

@@ 351
OLD: BodySpine body().spine();                       // a species with none: built from its movement box (one trunk square, no reach)
NEW: Optional<BodySpine> spine() of the record Body;  // SpeciesData.body() is an Optional<Body>, and a class of A does not know the box of the species class: Dinosaur.bodySpine() (Task 8) takes BodySpine.ofBox of the movement box when the file has no body block or no spine

@@ 358
OLD: OptionalInt group().bandLimit();  int group().bandSize();  double group().bandGapBlocks();
NEW: Optional<Integer> group().bandLimit();  int group().bandSize();  double group().bandGapBlocks();   // no limit = never bands, and then nobody reads the other two; a limit with no size: the size is the limit; no gap key: 12

@@ 378
OLD: // Task 8: the species' spine; the one reader of trunk and reach
NEW: // Task 8: the species' spine, or BodySpine.ofBox of the adult movement box when its file has none; the one reader of trunk and reach

@@ 533
OLD: - Modify: `A/SpeciesData.java`, `A/SpeciesValidation.java`, the six `SP/*.json`, `docs/species-data-reference.md`, the species data unit tests that list the known keys.
NEW: - Modify: `A/SpeciesData.java`, `A/SpeciesValidation.java`, the six `SP/*.json`, `docs/species-data-reference.md` (`SpeciesKeyTableTest` wants one row per key with a reader: a class or "planned: F2.2"), `docs/samples/species/example_species.json` (`SpeciesSampleTest.everyKnownKeyIsInTheSample` wants every new key and a note `_<key>` for it, nested keys too), the pages `docs/species/*.md` (`SpeciesPagesTest`), the unit tests `SpeciesDataCodecTest` (`full()` sets every key; the known key paths), `SpeciesValidationTest`, `ShippedSpeciesFilesTest` (line 67: the Gallimimus row has 20) and `GroupCapacityTest` (its constant 20 "The Gallimimus group_size_max" becomes 12, the expected capacity 19).

@@ 535
OLD: the six built-in files write all that the tables of "The body" and "Decisions" give):
NEW: the six built-in files write all that the tables of "The body" and "Decisions" give, and each changed block gets its source into its `_basis` note):

@@ 539
OLD: - Gallimimus `group_size_max`: 12.
NEW: - Gallimimus `group_size_max`: 12, in the file, in its `_basis` note (it says 20 and why) and on its page `docs/species/gallimimus.md` ("6 to 12 animals"). For Task 8 this task also writes on the pages: the Brachiosaurus steps up a bank of 2.5 blocks and needs a fence "above 2.5 blocks" (both say 3.5 today), the source of that row is the movement box height or `movement.adult_step_height_blocks`, and the source of the hitbox row is the F2.1 box (`BOX_WIDTH`, `BOX_HEIGHT`) and no longer `correctedBaseBox`. Task 8 changes `SpeciesPagesTest.theFenceRowsFollowD536` to 2.5 (it computes 3.5 from `BOX_HEIGHT` today). **The old constructors stay:** `Movement` with its six values of today, `Group` with three and `Body` with five, each with the defaults for the new values. `G/GrowthGameTests.java:2118` calls the first, and that file belongs to Task 8 in this group.

@@ 544
OLD: - [ ] **Step 2:** write the records, the codec fields, the checks, the six files and the reference page.
NEW: - [ ] **Step 2:** write the records, the codec fields, the checks (`body.spine`, `body.spine.trunk` and `movement.leaves` are nested records: each needs its line in `NESTED_CODECS`), the six files, the sample, the species pages and the reference page.

@@ 554
OLD: modify `J/config/SpeciesCoreConfig.java`, its unit test, `docs/config-reference.md`.
NEW: modify `J/config/SpeciesCoreConfig.java`, its unit test `T/config/SpeciesCoreConfigTest.java`, `docs/config-reference.md` (a row per key, with "F2.2" as "Added by", and a line per key group in the list below the table; `NublarConfigTest.everyKeyHasARowInTheConfigReference` checks the rows).

@@ 561
OLD: - [ ] **Step 1: test.** `everyKeyOfF22HasItsDefaultBeforeTheFileLoads`, `aValueOutsideItsRangeTakesTheNearestLimit`.
NEW: - [ ] **Step 1: test.** `everyKeyOfF22HasItsDefaultBeforeTheFileLoads`, `aValueOutsideItsRangeTakesTheNearestLimit`. The new keys also go into the existing tests of the class, which keep their names: `theLoadedValuesReachTheirGetters` (a value of its own per key) and `everyKeyWithARangeHasTheRangeOfThePlan`.

@@ 572
OLD: `holdInput`, `stopAtHomeEdge`, `isSelfPropelled`, `box()` and every public method, which now pass the call on.
NEW: `holdInput`, `stopAtHomeEdge`, `isSelfPropelled`, `box()` and every public and package-private method, which now pass the call on (herd classes and the debug visuals call the package-private ones). It also keeps the enum `DebugState` and the constants that unchanged tests name on it (`GUARD_AHEAD`, `GUARD_TURN_LIMIT_DEGREES`, `GUARD_VELOCITY_FACTOR`), and it stays the `LedgeSwimmer`. `MoveControl.Operation` and the field `operation` are protected in vanilla: a new class cannot name them, so it sets or reads them through a package-private method of `HerdMoveControl`.

@@ 590
OLD: - Modify: `S/DinoGroup.java`: it keeps every public method and passes the call on.
NEW: - Modify: `S/DinoGroup.java`: it keeps every public and package-private method and passes the call on. It keeps the interface `Roster` and the constants `UNSET`, `MAX_EVALUATIONS_PER_TICK` and `STRAGGLER_LOG_MIN_TICKS` (tests and herd classes name them), the trail, the area centre and its scale, the `BodyFit` and `HerdBodies` caches, the next-journey and next-graze ticks, the debug switch and the log text. `startJourney`, `endJourney`, `remove` and `onLeaderChange` reset fields of several new classes: they stay here and keep the order of their steps (`recordEnd` reads the trail and the last leader tick before both go).

@@ 602
OLD: `cells`, `fullSupport`, `touchesHazard`, `isAvoidedByPaths`, `isFenceLike`, `hasGround`, both `isFree`, `hitsOnlyCovers`, `isBrokenCover`, `isHazard`)
NEW: `cells`, `fullSupport`, `touchesHazard`, `touchesHazardInWater`, `touchesBlock`, `isAvoidedByPaths`, `isAvoidedBlock`, `isFenceLike`, `hasGround`, both `isFree`, `hitsOnlyCovers`, `isBrokenCover`, `isHazard`, `isHazardBlock`)

@@ 603
OLD: (`standY`, `canStand`, `fits`, `boxClear`, `scanColumn`, `shapeTop`, `feetAt`, `groundBelow`, `feetHazard`, `sideRoom`), and keeps static methods that pass on to `BlockReads`.
NEW: (`standY`, `canStand`, `surfaceStandY`, `fits`, `reachY`, `boxClear`, `scanColumn`, `shapeTop`, `feetAt`, `boxCellsEmpty`, `groundBelow`, `feetHazard`, `sideRoom`), its factories `boxOf`, `pathProbe` and `nodeSupport`, and its constants (`JumpEdge`, `Dinosaur`, `ReverseMove` and herd classes name them), and keeps static methods that pass on to `BlockReads`. `PathProbe` calls `feetAt`, `boxCellsEmpty` and `fits` of `BodyFit`: the two private ones become package-private, no wider.

@@ 603
OLD: only the two field types and the imports at 111 and 113.
NEW: only the two field types at 114 and 116, the two imports, and the Javadoc links that name the nested types (49, 57, 96, 779).

@@ 1220
OLD: **Files:** create `S/HerdCounters.java`, `G/HerdCounterLog.java`, `G/HerdScaleGameTests.java`. Modify `S/HerdTimings.java` (it gives the time of each herd tick to `HerdCounters.herdTick`)
NEW: **Files:** create `S/HerdCounters.java`, `G/HerdCounterLog.java`, `G/HerdScaleGameTests.java`, the arena `R/data/projectnublar/structure/herd_strip.nbt`, written by `tools/gametest-templates/make_templates.py` (modify; the other arenas do not change). Modify `S/HerdTimings.java` (its `record` is called several times in a tick, by the move control, `HerdLeading` and `FollowFormation` of each animal: it adds these up for each game tick and gives the sum to `HerdCounters.herdTick` once, at the first call of a later tick; `TickTimer` and its test do not change)

@@ 1226
OLD: If the GameTest framework cannot give this ground, stop and report.
NEW: The 26.2 framework gives this ground: it places a template of its own size with no limit of 48, forces every chunk of the template and starts the test when they are loaded (`TestInstanceBlockEntity.forceLoadChunks`, `GameTestInfo.tick`). The test is an open-sky entry. The goal has a height, as `HerdGameTests.startJourney` gives it, so the leader walks straight to it: with no height it walks legs of 24 blocks, a leg point in front of a 2-wide corridor lies in the wall unless the leader stands exactly in line with it, and a journey with no leg ends at once. The clock is set to the morning of the test, and the time limit follows 0.088 blocks per tick. If this ground cannot be built, stop and report.

@@ 1230
OLD: Slots restored: after the journey every member stands within 1.0 block of its slot.
NEW: Slots restored: after the journey every member stands within 1.0 block of its slot, read in the last tick in which the herd is in TRAVEL (after it the members walk to graze spots).

@@ 1233
OLD: Only these two are registered in group 1:
NEW: Each scene has an environment key of its own, so it runs alone in its batch: the sink of `HerdCounters` and the herd timer are one per server, and tests with one key run at the same time. Only these two are registered in group 1:

## 3. Rule differences

1. **Config ranges are missing (Task 2, line 558).** The plan gives a range for two of the seventeen keys. Every number key of `SpeciesCoreConfig` has a range, and the page and the test `everyKeyWithARangeHasTheRangeOfThePlan` need them. A server owner notices: a value outside is set to the nearest limit. My proposal, all of them guesses to be approved: `attention.newcomer_radius` 0 to 48, `.newcomer_scan_max` 0 to 64 (0 = off); `companion.pick_radius` 4 to 48, `.together_radius` 4 to 48, `.pick_candidates` 1 to 64, `.pick_interval_ticks` 20 to 2,400, `.apart_ticks` 0 to 2,400,000; `ai.path.gate_lookahead_nodes` 0 to 16, `.gate_align_blocks` 0.5 to 8, `.gate_lateral_blocks` 0.1 to 4; `ai.stuck.snap_reach_blocks` 0 to 4; `room.fill_cells_per_tick` 16 to 16,384, `.refill_gap_ticks` 20 to 2,400, `.share_per_adult` 0 to 4, `.herd_cap_factor` 1 to 16. The two given ranges stay.

2. **A pack file with half of the band keys (Task 1, line 538).** The plan says "every key is optional" and also "limit at or above size", but not what a limit with no size, a size with no limit, or a limit with no gap means. Only the author of a data pack would notice. My proposal is in the correction of line 358: no limit = no bands; a limit with no size takes the limit as the size; no gap key = 12 blocks (a guess, the A14 value of two species).

3. **The fence and bank numbers on the public Brachiosaurus page (Tasks 1 and 8).** The page says that it steps up 3.5 blocks and that a fence must be above 3.5 blocks. With the ruling of 2.5 both become 2.5. This is no new rule, but no task owned the page or `SpeciesPagesTest`, and the unit test would fail. A player and a server owner notice the number, and it follows the lead's ruling. Proposal: as in the corrections of lines 70 and 539. The checker of Task 8 must name `SpeciesPagesTest` in the files of Task 8.

4. **Tight ground of the Gallimimus after group 1 (Task 3 hook, Task 8 text).** The threshold stays 3.45, as the plan says. But the side room is measured with the clearance box (`HerdMoveControl.java:1465` to 1468, `FollowFormation.java:563` to 571, `HerdLeading.java:492` to 495), and that box gets 1.0 wide where it is 1.25 today. So a wall counts as 1/8 block farther away, and a member with a wall between about 4.0 and 4.1 blocks from its middle reads open instead of tight until Task 18. "No tight-ground answer changes in this group" (line 674) is so not exactly true. No player or server owner would notice it, and the planned test (3.0 tight, 3.5 open) still holds. Proposal: keep the plan; no extra code.

## 4. Checked and right

- **The body tables** (about 90 values): the six F2.1 boxes, the eye heights (0.85 × height), the render scales, the footprint cells and the step formula fit the species classes and `MassRules.stepHeight`. I measured the seven model files again in the rest pose: nose, chest, hip and tail reach, torso tops and trunk bottoms agree within about 0.01 (the male Tyrannosaurus gives the values). Clear width, chest-rule pitch, half width and the 6.5 s follow from them. The one thing that I could not repeat is the note "measured again: 1.58, 0.67, 0.92, 1.45, 2.35" and 0.77: all vertices of the models span 1.48, 0.59, 0.80, 1.40 (legs), 2.22 and 0.70. No value rests on that note (the widths are F2.1's and the lead's), so I propose no change.
- **Task 1:** about 50 references. The projection holds none of the three blocks' new keys, so its bytes stay. No name of the task exists yet. No species number changed since 46ebfd02 except Tyrannosaurus colours and the readers in the reference page.
- **Task 2:** about 30 references. `SpeciesCoreConfig` did not change; `PathKeys` is at 581. No key or section of the task exists yet. `S`, `P` → `E` and `E` → `config` are stored pairs.
- **Task 3:** about 43 references. All methods exist under their names. The last fixes changed only `climbOnPath` (it hands the ledge to `ClimbOut.tryKick`) and Javadoc: one line more from line 54 on.
- **Task 4:** about 8 references, and every field and method of the class against the four new classes. `DinoGroup.java` did not change (1,052 lines); `DinoGroupTest` has 45 tests.
- **Task 5:** about 30 references. `touchesHazardInWater`, `touchesBlock`, `isAvoidedBlock` and `isHazardBlock` are new since the plan. New caller of a static method: `E/FoodWay.java:67`.
- **Task 28:** about 25 references. The six passes start at 176, 197, 213, 278, 294 and 311; `HerdBodies`, `HerdTimings` and `TickTimer` did not change. The column lengths 31, 53, 137 and 277 are right for the pitch 2.8.
- **Store of the cycle rule:** 24 pairs went, none of them is in the list of "Technical choices". Every pair that my tasks use is stored.
- **Group 1 owners:** with the corrections above, none of my six tasks edits a file of another task of the group. Line 117 (`FenceAwareNavigation` 612, now 623) and the `Dinosaur.java` numbers of lines 76, 81, 84, 89 and 91 are left to the checkers of Tasks 6 and 8.
