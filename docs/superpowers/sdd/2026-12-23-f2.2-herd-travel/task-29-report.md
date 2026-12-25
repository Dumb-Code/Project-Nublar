# Report of Task 29: the tests that span tasks, and the large scale scenes

STATE: all tests are written. **Two scale scenes do not hold the plan's lines:** the crowded start of 100 (red in 16 of 19 runs) and the calm 100 (45 in one lane held in 6 of 27 runs). No line was made easier; the lead decides on both. All other tests are green in their last run but one: the 20 was red once in the wide run g6V, by the jam below.
**The jam in the corridor is found:** a rule of `CrowdRelief`; its owner (Task 18) made the cure, and no run with it has jammed. The give-up 128 blocks before the goal is found too (last section).
Not done: the run of the scale scenes alone on the machine (times), `runData`, the NeoForge build. They are the controller's.

Everything lies in `/tmp/claude-0/s/710832795560/scratchpad/t29/` (called T below); nothing was changed in the worktree but this report. Not done by me, by the split of the task: the five old herd scenes of `HerdGameTests` and the small-pen measure (Task 19's builder).

## What to take over
| File | What | State |
| --- | --- | --- |
| `T/t29.patch` (`patch -p1` on g5b + `t19/t29c.patch`; gives the tree `T/final6`) | new `G/FitWalkGameTests`, `G/EdgeOfLandGameTests`; `G/HuntWayGameTests` (one test); `G/HerdScaleGameTests`; `GameTestInit`, `ModGameTestProvider` and the JSON of the 12 new tests; the small-pen measure of Task 19 taken out | open |
| `heading2.patch` | `S/HerdSteering`, new unit test `HeadingAgeTest` | in g5b |
| `gate.patch` | `S/StuckLadder`, one line | in g5b |

The last two change game code. The task says "test code only"; the controller ordered the first and accepted the second, each for a fault that a pass line of this task showed.

The lists are in the patch, so nobody copies lines by hand. In the provider: 12 entries; the edge and the hunt test in `CLOCK_ENVIRONMENTS`; 50, 100 and the five herds in `SCALE_SCENE_ENVIRONMENTS`; `CROWDED_SCENE`, an environment of its own with four parts (species records, `path_budget_per_tick` 4, growth clock, game rule `max_entity_cramming` 0); `scaleScene` has the padding as a parameter. My lines are the same as in a provider that compiled against NeoForge 26.2.0.93, but the file in `final6` itself I could not compile (my class path takes Fabric's Minecraft first), and `runData` has not run: the controller's NeoForge build has to show both.

**The small-pen measure** (`eightGallimimusInASmallPenLogTheirClosePairs`) is no registered test any more. Its numbers, 8 animals in 121 blocks of floor for 2,400 ticks: one run with no pair too near for over 20 ticks; one run with one pair too near for 2,208 ticks, 0.62 blocks deep at most.

## The tests
| Test | What it asks | Broken copy, and its words |
| --- | --- | --- |
| `eachSpeciesWalksThroughAWoodUnderItsCanopy` | all six species, trunks with 3 free blocks between, leaves 3 blocks up | search takes the body 1 wider: "brachiosaurus finds no way" |
| `aBranchThreeBlocksHighLetsOnlyTheFourLowerSpeciesThrough` | the Tyrannosaurus and the Brachiosaurus get no path and stay before it | search tests no body: "tyrannosaurus_rex finds a way" |
| `eachSpeciesUpToTwoWideWalksThroughACorridorTwoWideAndTheBrachiosaurusStaysOut` | five walk through, one stays out | the same: "brachiosaurus finds a way" |
| `eachSpeciesWalksThroughADoorwayThreeWideAndSixHigh` | all six | 1 wider: "brachiosaurus finds no way" |
| `eachSpeciesWalksUpAPathOfSlabs` | all six, six half steps | step of 0.4: "velociraptor finds no way" |
| `noSpeciesEntersAGapNarrowerThanItsBodyAndEachWalksThroughAWiderOne` | no path and no step into the narrow gap; then one block wider (or without the chain) the same species walks through | "triceratops finds a way" |
| `aHerdThatWalksToTheEdgeOfTheLandLoadsNoChunk` | 12 Gallimimus, 2,400 ticks to and along the last row that ticks, at least 2 journeys and 75 blocks; the leader ticks in each tick and stays on land that ticks; no chunk by the mod, none by anything else | the room fill asks no loaded land: "the mod loaded 1 chunks ... RoomFills$BodyGround.isFullGround:427" |
| `aVelociraptorWithAGroupMateStillHunts` | first the leader and then the follower is hungry and bites; the fed mate does not hunt | hunt only with no group: "the leader has not bitten the prey" |

In the fit tests each walk has `WalkVerdict` on every tick and a time limit from the walk speed of its species (1.5 times the straight way and 60 ticks). The sizes and speeds are written in the test.

**The search tests a body twice**: by vanilla's footprint and by the box probe (`FenceAwareNodeEvaluator.hasRoomAt`). With one of the two broken the answers are still right, so my first broken copy (badA1) stayed green. The copy that turns red breaks both.

**The floor of the edge test is lower than at first: at least 2 journeys, where the runs up to t29rC2 asked 3.** The 75 blocks are the same. Reason: the count hangs on where the journeys end, and correct runs made 3 to 4 (t29W: 4 and 4, g6b: 3), so a floor of 3 would go red by chance. It was changed three times, each time by a ruling: 3 journeys and 75 blocks; after t29rC2 one journey and 50 blocks; after the review 3 and 75; after g6b 2 and 75. What holds the test up in place of the third journey: the leader's `tickCount` must go on in each tick, the leader must stay on land that ticks, and the 75 blocks (the run with the frozen leader made 61.7 with 2 journeys). The scene itself is steadier too: it loads its land at once, and the next journey starts as soon as one is over.

The candidate tree g6x has my last versions of all four test classes (its `EdgeOfLandGameTests` holds two more tests of the fix pass).

**The animals that stay out** must also come within 2 blocks of the wall with their front (a guess; green in g6b). Without that, an animal that never tried would pass.

**The hunt test has no chunk watch.** See finding 3.

## The scale scenes
Starts: 3.0 blocks between two neighbours (2.4 in `scale-baseline.md`), and 2.7 for the 100: at 3.0 they would reach into the corridor, which begins 48 blocks from the start (least distance 2.63). `PassLines` is gone: every scene judges its numbers after it wrote them. First of all it asks whether the leader reached its goal ("the leader gave up N blocks before the goal").

**The slots are read one tick later than before**, also in the first tick after the journey. The herd ends its journey in a tick in which it finds all members at their slots; the test read them last in the tick before that. So four crowded runs ended with "never" at 1.01, 1.02, 1.04 and 1.09 blocks (two of them were red by this line), although the last members were still walking up to their slots. The limit of 1.0 block is as it was. The message lists the late members with id and distance.

**What the line of the searches does not cover.** It counts the searches of the followers of one herd in one tick (at most 2) and of all animals (at most 4). It does not ask that one member waits 60 ticks between two; the unit tests of `FallbackBudget` hold that. It judges only when all lines before it passed: in a red run the numbers stand only in the table.

**Side by side** counts the members in the lane. One on a fallback path may walk through its mates, so it is in no lane; the table and the message give a second number with those, and no line judges it.

Last runs of each scene. "Evaluations", "body tests" and the heading are those of the phase before the corridor.

| Scene | Run | Crossed | In one lane, asked | Column formed, tick | Last crossing | Slots restored | Evaluations per tick | Body tests per tick | Oldest heading |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 12 | g6b | 12 of 12 | 12, 12 | 964 | 2,499 | 5,372 | 5.0 | 1,140 | 1 |
| 20 | g6b | 20 of 20 | 20, 20 | 1,191 | 2,663 | 5,359 | 8.5 | 2,443 | 2 |
| 50 | g6c | 50 of 50 | 50, 50 | 2,008 | 3,391 | 5,168 | 20.8 | 4,786 | 1 |
| 100 | g6c | 100 of 100 | **43, 45** | never | 4,751 | 5,043 | 32.4 | 8,048 | 1 |
| 5 x 20 | g6c | no corridor | - | - | - | 1,330 to 1,455 | 32.9 | 11,404 | 2 |

(The heading of 20 is 3 inside the corridor.) Baseline before the package: 3 of 12 and 3 of 20 crossed, nobody got back to its slot. So the work grows with the number of animals: 95, 122, 96 and 80 body tests per animal and tick.

**The calm 100: 27 runs.**

| Tree | Runs | Most in one lane |
| --- | --- | --- |
| g5b of the day (t29l, t29W) | 2 | 46, 46 |
| `final6`, no ring rule (t29Coff) | 3 | 38, 37, jam |
| g6, with the ring rule (g6c, t29Con) | 4 | 43, 48, 49, jam |
| g6 and the turn rule inside one herd (t29J1 to J3) | 12 | 41, 43, 37, 41, 34, 42, 38, 31, 39, 34; 49 with a jam; 37 and the leader gave up |
| the candidate with the cure of the jam (t29cure100c; 6 of its 8 copies were done at the hand-back) | 6 | 34, 40, 39, 46, 44, 36 |

In the runs with no jam and no give-up all 100 come across, the last crossing is at 4,714 to 4,784, the slots are restored at 5,040 to 5,191, and nobody walks side by side in the lane. Only the 45 fails.

What a player sees: half of the gaps in the file are under 2.8 to 3.3 blocks in each run (measured in t29J1). The difference between 45 and 38 is a few holes of some body lengths. 45 in 140 blocks are 3.1 blocks per animal, 40 are 3.5.

Where the holes come from (the 12 runs with a log; a hole is more than 90 ticks between two animals at the mouth, 20 to 24 is usual): the next one in the order was still far back and came on a fallback path, 280 ticks per run; the first follower behind the leader, 213; one that stood at the mouth, 159; one that walked slowly or round, 145; one that stood there after a side step, 72. So the make-way of the jam is a tenth of it.

**The jam: cause and proof.** t29Con x3, t29Coff x3 and t29J2 x4 of the 100; the 20 in g6V is the small form. The log of t29J2 x4:
1. At tick 2,680 the file stops for about 100 ticks. An animal in the middle of it stands, and the one right behind asks it to make way.
2. In a corridor 2 wide the side step leads 1.1 blocks forward. After it the animal stands for the asker until that one has passed, 60 ticks at most (`CrowdRelief.standsAside`). Nobody can pass there.
3. The way ahead is free by now, but it stands, so it is asked again: 26 times in 1,650 ticks, 1.1 blocks each time. All behind it crawl.
4. The leader arrives, the herd ends its close-up, and some 19 members at once change to fallback paths. The refused searches and the paths beside each other are the end of the jam and not its cause.

Proof by a poke: in a file of 20 one animal is asked once, at tick 1,500 (`T/pokeA`). In 2 of 3 runs the last crossing came at 3,077 and 3,120 and not at 2,648; 12 runs with no poke had 2,634 to 2,689. The two first jams have no log. I called them "likely the same"; that was wrong, see "The full jam of the 100" at the end. Cure, by the owner of `CrowdRelief`: a mate stands aside only where the asker has room to pass (`HerdSpacing.roomToPass`). With it: the poke costs nothing (t18pokeC: 2,681, 2,693, 2,655), 16 of 16 runs of the 20 are green (t18jamroom), and 6 of 6 runs of the 100 have no jam (t29cure100c). Before the cure the 100 jammed in 3 of 21 runs, so 6 clean runs alone would be no proof (they come by chance in about 4 of 10 cases); the poke is the proof.

**The crowded 100: 19 whole runs** with both cures and the hold limit of 1,200 ticks (t29X 4, t29Y1 4, t29Y2 4, t29Z2 6, g6c 1):

| Line | Holds in |
| --- | --- |
| The leader reaches its goal | 16 of 19 |
| All 100 across | 16 of 19 (the same) |
| 45 in one lane | 4 of 19; the others with a column had 29 to 42 |
| Slots restored | 8 of 19; 3 of the 7 with the new reading |
| All of them together | 3 of 19 |

What happens: the 100 stand inside each other, and the pile opens slowly. In most runs the first animal is in the corridor after 500 to 1,150 ticks, in one after 2,945. While it does, the animals come out one by one with gaps between them, so the column is long and loose. The last ones start so late that they are still up to 100 blocks behind when the leader arrives. They walk to their slots at full speed, but the herd waits only 400 ticks for them (`CLOSE_UP_TICKS`). Nobody is stuck at the end. The new code is no worse here than the base before it, as far as 1 to 3 runs of each can tell.

The number 45 for this scene came from a ruling of this package; the plan has only "100 animals that start on 5 x 5 blocks" and "turn the pass lines on for every size".

**Question for the lead:** may a pile of 100 animals in 25 square blocks, which no play makes, be a measure and no required test (the numbers go into the log)? If not, the herd needs a faster way out of a pile and a longer wait at the goal, which is work of its own. Until the answer the scene is red.

| Pass line | Red when broken |
| --- | --- |
| Nobody side by side | room for 3 lanes everywhere and no gap between mates (badS5): "members walked side by side in the corridor for 405 ticks". With the room alone (badS1) the walls still keep them in one lane: green |
| So many in one lane | 50 with a trail of 128 points and no close-up (badS4): "50, 49, 1; in one lane it must be 50"; 12 that stop 3 blocks before their slots (badS6): "9, 7, 6; ... it must be 12" |
| Slots restored | red for real: t29Ic "a member stands 1.09 blocks from its slot", t29Y 1.02, both before the reading moved. **No red proof with the new reading**, and none from a broken copy: badS6 fell at the line before it |
| No heading older than 3 ticks | red for real without heading2: 20 animals 4 of 4 (t29d: 5 to 19 ticks), five herds (t29l: 7 ticks) |
| Searches inside the gates | red for real without gate.patch: t29s (3 and 4 followers in one tick), t29F (3) |
| All across | **no red proof of its own**: the lane line comes first in each broken copy. For real 65 of 100 in t29X |
| The leader reaches its goal | new, **no red proof**. It would have been red for t29X x3 (128 blocks) and t29W x2 (447 blocks) |
| The trail holds the column; nobody stood | **no red proof** |

## Two faults of the package that these lines found, both cured
1. **Old headings.** In game: a member that had waited set off for one tick in the direction from before its wait. It asked for a new heading in the tick in which it went on; when its herd had used its 10 evaluations of that tick, it walked by the old one (41 of 41 logged cases). Now it stands until it has a new one: in a simulation at most 1 tick for 12, 20 and 100 animals, 0 for 50, 2 for 24. The oldest heading in the game since then is 3 ticks (20 animals, t29W), so the limit of 3 is reached and not passed. For a band of more than 30, which only a data pack can have, the limit is its cadence. `HeadingAgeTest` runs its own loop and does not hold the branch in the steering; the strip scene of 20 does.
2. **Paths of the stuck ladder passed no herd gate.** A steered member that blocks hold gets a new path from the ladder, which is a herd fallback path, but the ladder named it only after the search. So neither "2 per tick and herd" nor the 60 ticks between two held for it. Now it asks first. Proof: t29s and t29F were red by this line, t29H, t29W and g6b are not, and all 12 stuck scenes are green with it (t29K).

## Findings that stay as limits (for the fix pass or the lead)
1. **A leader gives up its journey in a pile.** Held by its own herd, it goes on as long as it gets half a block nearer within 1,200 ticks. In 2 of the 19 runs it did not (t29Y2: after 3,069 ticks, t29Z2: after 1,470). The trace of t29Z2: 7 walks, each held when its time was over, the leader at the same place for 1,231 ticks.
2. **A leader gave up 128 blocks before its goal: cause found.** See "The give-up at 128 blocks" at the end.
3. **A hunter near the end of the loaded land loads chunks.** `SoloHuntRoamBehaviour.getTargetPos` picks a place up to 40 blocks away with vanilla's `DefaultRandomPos`, which reads a block there. Older than this package. Smallest cure: before the pick, use 31 in place of 40 when the 40 blocks round the hunter are not all loaded (`hasChunksAt`). An animal that ticks always has 32 loaded blocks round it, and the pick also reads the blocks beside its place.
4. **A herd leader can freeze at the end of the simulated land.** `LeaderJourney.grazeMove` takes a spot in land that does not tick; the leader walks over the line and gets no more ticks (seen in 3 of 8 runs of a scene that put the herd there on purpose). Vanilla does that with each animal, but here the whole herd then makes no journey until a player comes nearer. Smallest cure: skip a spot that is not entity-ticking, as the journeys do. I did not check the spots of the followers (`GrazeFollow`).
5. **The leader searches twice for each leg in these scenes, and that is no fault.** The first search asks for a dry way that reaches the goal (A10); their goal lies up to 465 blocks away and has a height, so it can never be reached, and the second one takes a part of the way. In play a far target has no height and a leg is 24 blocks: one search is enough there (read in `LegSearch.choose`).

## Changes to the plan text (for the controller)
- **Task 28, "Three results", the 50:** the sum of 137 blocks for the column is too short. The slots of a band count from the place where its lead animal really is, and a member walks 1.06 to 1.5 blocks behind its slot. So the step behind each band lead is 4.2 to 4.5 blocks and not 2.8: about 1.4 more for each of the 5 bands, and 2 to 4 for the last animals. In all 146 to 148 blocks; the corridor has 140 (seen: 48 and 47 of 50). Steps inside a band are 2.7 to 3.1, those from band to band 2.8 to 3.0. By the controller's ruling the 50 and the crowded 100 walk through 152 blocks (the scene builds 12 more behind the corridor), with 50 of 50 and at least 45. The calm 100 stays at 140 with 45; the sum gives 47 or 48 as the most that fits there, 49 were seen.
- **Lines for the heading:** 3 ticks hold for bands of up to 30 animals; a larger band, which only a data pack makes, has the ticks of its cadence.
- "Edge of the loaded land": the herd walks on free ground south of a small arena that the test forces, because vanilla's walls keep a herd of an arena 32 blocks and more from land that is not loaded.
- Acceptance lines 4594 of the backlog say "4-wide doorway"; the test uses 3, as the plan restates it.

## End state of the eight optional tests
| Test | End state |
| --- | --- |
| `herdSkirtsWater` | removed in Task 7. Rules: `JourneyWaterGameTests.aHerdTakesTheDryWayRoundAPond` and `aFollowerWadesThroughWaterOneBlockDeepToItsSlot` (its second rule, "never in water", is gone on purpose) |
| `memberNeverEntersLowGap` | removed in Task 10; rule: `BodyFitGameTests.aHerdMemberNeverEntersAGapLowerThanItsBox` |
| `herdPassesCorridor` (was required, failed now and then) | removed in Task 19; rule: `HerdTravelGameTests.aTwentyAnimalHerdPassesATwoWideCorridorInSingleFileAndRegroups` |
| `stackedMembersSeparate` | removed in Task 18; rule: `HerdBodyGameTests.threeMembersOnOneBlockSeparateWithinOneHundredTicks` |
| `herdTravelsAlongTrail`, `herdCrossesForest`, `grazingHerdHoldsHardMinimum`, `grazingMembersStayPut`, `smallLeaderMovesKeepGraze` | with Task 19's builder. `t19/t29c.patch` makes four of them required; `herdtravelsalongtrail` stays optional there, and the controller rules on it |

## Values that are a guess
2.7 blocks (start of the 100); 12 blocks more corridor; 15 blocks east and west for the journeys along the edge; 80 x 80 blocks of land; 1.5 and 60 ticks in the time limits; resistance IV on the cow (more health would make it prey that a hunter leaves alone).

## Cost
In play: heading2 is one comparison for a member that steers; gate.patch is none. Both are linear in the animals and allocate nothing. The herd times in the logs are from a machine under load and count for nothing, so none stands here; the scenes must run once more alone beside `scale-baseline.md`.

## No unit test was removed. New: `HeadingAgeTest` (8 cases).

## The give-up at 128 blocks (2026-12-24, second assignment)
**Cause: a fault of vanilla's path search, not of the herd.** A search keeps its places by a number (`Node.createHash`), and far places share that number:

| The world place | Same number |
| --- | --- |
| z is negative | 128 blocks to the east or west, for half of all x |
| x is negative | 128 blocks to the north or south, for half of all z |
| anywhere | 256 blocks to the north or south |

`NodeEvaluator.getTargetNodeAt` looks the goal up among the places of the search. When the leader asks for its next leg exactly 128 blocks before the goal, it gets the start for the goal. The search ends at once: one node, "reached". The leader takes that path, its walk is over within a tick or two, that is the second end in one place, and `JourneyPolicy` ends the journey with NO_PROGRESS. No other rule plays a part: no stuck ladder, no refused search, no time limit, no gathering.

**Why so seldom, and why several scenes in one run.** The leader ends a leg every 13 to 22 blocks, so it stops inside that one block in about 1 of 18 journeys, and only where the scene lies at such a place in the world. The GameTest server picks that place anew for each run, for all scenes together. That is what the run has in common; chunk borders, tickets and the loader play no part.

| Run | Goal x, z | Blocks before the goal with the same number | Gave up at |
| --- | --- | --- | --- |
| t29X, crowd | 5,184,900, -14,650,575 | 128 | 127.7 |
| t29J2, 100 | -9,663,040, -14,838,504 | 128 | 128.1 |
| g7e NeoForge, 50 | -9,976,138, -5,241,538 | 128 | 127.9 |
| g7e NeoForge, 100 | -9,976,353, -5,238,039 | 128 | 127.8 |
| t29leg128 (no give-up in 35 legs) | 7,928,274, 184,893 | none | - |

The Fabric run of g7e lay at positive x and z, where 128 blocks never share a number. My probe leg128 lay there too, so its "128 is no special place" was wrong.

**Proof without the game:** vanilla's own `PathFinder` on endless flat ground with these four starts (`T/proof/P.java`). At 127 and 129 blocks: 43 nodes, goal not reached. At 128 blocks: 1 node, "reached", in the three places above that I put in, and 43 nodes at the place of leg128. With the cure: 43 nodes everywhere.

**Cure:** `T/node_number.patch`, one override in `FenceAwareNodeEvaluator`: the goal is made from its own coordinates and not looked up. It is the same patch for g7f and g9a. The nodes of one search lie within some 43 blocks of the start, so they do not share numbers with each other. It costs nothing.

**Test:** `PathSearchGameTests.aSearchToAGoalWithTheNodeNumberOfItsStartDoesNotEndAtTheStart`, required, 40 ticks. Its goal lies 256 blocks north or south, so it does not hang on where the scene lies. Red tree: `T/num_red` (the override asks vanilla again); expected words "the path reaches a goal far away". Neither tree has run in the game yet.

**In play:** a leg of a journey is 24 blocks, so it does not meet this. Any walk of a dinosaur with a goal exactly 128 or 256 blocks away would have. I did not look for such walks.

**The crowded 100 of the same gate run is another case.** It gave up 446.6 blocks before the goal, at its start: 2.0 blocks walked in 1,492 ticks. That is the leader held in the pile for the limit of 1,200 ticks (finding 1; before that t29Y2 and t29Z2, at other places in the world). The cure does not change it.

## The full jam of the 100 (2026-12-24, third assignment; reading and logs only)
**Answer: leave it. It is older than the last cures, it does not hang on the place in the world, and no herd in play is that large. Its first cause is not found.**

| Run | Tree | Across | Most inside, in one lane, on paths | Late at the end | Refused searches |
| --- | --- | --- | --- | --- | --- |
| t29Con x3 | g6 | 55 | 77, 24, 70 | 88 of 99 | 1,243 |
| t29Coff x3 | `final6` | 51 | 73, 21, 66 | 88 of 99 | 864 |
| rest10 | g10a | 54 | 75, 25, 70 | 88 of 99 | 1,098 |

- **The first 107 ticks are normal.** The row JOURNEY holds the ticks before the corridor and those after the last crossing. A good run has about 107 + 302 = 409. A jam has no last crossing, so only the first part is left (105, 106, 107). Nothing began early.
- **Not the last cures.** The trees of the first two jams have no `PassingMates`, no `ChaseWalk.timedOut` and no `roomToPass`; one has no `HoldRing` either. The picture is the same.
- **Not the crawl of t29J2.** That jam had 20 on paths, and its cure (`roomToPass`) is in g10a. So this is a second kind of jam.
- **Not the place.** All three lie beyond 8,388,608 in z, but so do many runs with no jam, one of them (t29Coff, 38 in one lane) at the same z in the same server run, 617 blocks beside the jam. I found no cast of a world coordinate to float in the dinosaur code.
- **Rate:** 3 of 44 runs of 100; none in the 16 runs of 50, and none in the runs of 20 and 12 since the new herd travel.
- **In play:** the largest `group_size_max` of a species is 12 (Gallimimus). Only a data pack makes a herd of 100.

What is known of it: most of the herd walks on fallback paths instead of steering, for a large part of the run (9 steering evaluations per tick and not 30). Who began it no log tells. `T/jamfull` (g10b + log lines, 8 copies, each stops at tick 3,400) would, at about one jam in 15 runs.
