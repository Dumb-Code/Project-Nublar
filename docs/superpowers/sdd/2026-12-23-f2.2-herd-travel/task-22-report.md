# Task 22 report: the measured pen

STATUS: done; R6 hangs on Task 18 (see Open). All of it is in `scratchpad/g5b`, the tree of group 5 on the final group 4, with `pen.patch` to `pen4.patch`. It is committed with group 5 (c94d6194). `t22/lead2.patch` (tests only) goes in with group 6.

**In game:** a fenced herd makes its journeys inside its paddock and grazes there. It never jumps out on a roaming journey, also not before its pen is measured and also not from a pen that is too large to measure. While the ground is not known (a new herd, a pen half in land that does not tick, a gap that was closed a moment ago) the herd makes only short trips, to places that the leader finds a whole way to. A wild herd near a fence walks round it. A trip for food or water still jumps.

## What changed

| File | Change |
| --- | --- |
| `S/RoomRules.java` (new, pure) | What a herd may do for each result (`targets`, `jumpLimit`), the near places, the sizes and cells, and the flood itself (`Fill`) over an interface for the blocks |
| `S/RoomRecord.java` (new, public) | One measured ground: result, cells, boundary, version, stale, time. It keeps its identity over later measures |
| `S/RoomRecords.java` (new, public) | The records by herd or lone animal; `peek`, `recordFor`, `onChange`; at most 4 per herd, 1 per lone animal; the look once per 20 ticks. For tests: `setForTest`, `isMeasureQueued`, `cellsOfLastTick` |
| `S/RoomFills.java` (new) | The runner of a level and the blocks of a level for one body |
| `S/AreaWatch.java` (new, public) | Chunk to records; hears of blocks (`blockChanged`, for the mixins) and of fences |
| `FB/mixin/ServerLevelBlockChangeMixin`, `NF/mixin/ServerLevelBlockChangeMixin` (new), the two mixin JSON files | `@At("HEAD")` of `updatePOIOnBlockStateChange`; one name more in each `mixins` list |
| `S/HerdLeading.java` | `followJumpLimit(leader, group)`, because the limit depends on the goal now. `graze`: a leader out of its pen starts no drag and no urgent trip, and the area does not follow it. `beginGrazing`: the area stays in the pen when the journey ends outside. The close-up, the gathering behind water and the late list leave out cut-off members |
| `S/TravelFollow.java` | `askPathOnTrail` sets the limits before each ask, not only before the first one; the limit is that of the member (`RoomRecords.memberJumpLimit`) |
| `S/LeaderJourney.java` | `journeyTarget` picks by what is known (pen, far, near); `penTarget`, `farTarget` (the old code); `roamJumpLimit(herd, goal)` (Task 21 had it without the goal); `endJumps`, the listener; `LegSearch`: legs on the floor of the pen, `stayNear`, "must reach" also with swimming unless the ground reads open; legs to a far target of known height (point 16); `limitOwnPath`; `goesHome`, `isOutOfPen`, `isAwayFromHome`, `leadsHome` (point 21); the graze move of the leader |
| `S/GrazeFollow.java` | `pickSpot`, `isInPen`: spots in the pen, or in the pen of the herd for a member outside; `areaOf`: a cut-off member has its own pen as its area; `standWithoutSpot`: a member outside walks to the middle; `limitOwnPath` before both asks |
| `G/RoomGameTests.java` (new) | 27 GameTests: the 17 of the plan, 7 for the findings of the two reviews, 3 for gates, doors and deep water |
| `G/PenPathGameTests.java` (new, not in the task's list) | 13 GameTests: members at the fence, animals outside of their pen, and members that are cut off |
| `S/StuckLadder.java`, `S/RestFollow.java`, `S/FollowFormation.java` (not in the task's list) | One call of `LeaderJourney.limitOwnPath` before an ask; `FollowFormation.start` ends the limit when the walk is over, and `wayOf` gives a cut-off member `GrazeFollow` |
| `S/HerdNeeds.java`, `S/DinoGroup.java`, `S/TravelOrder.java`, `S/JourneyState.java`, `S/JourneyPolicy.java`, `E/Dinosaur.java` (not in the task's list) | `travels(animal)`; no slot for a cut-off member, and `compareAgain`; `isOnUrgentTrip`; `homecomingStart`; the client flag for the travel pose |
| `E/ai/util/PathSearch.java` (not in the task's list) | One field: the path in use keeps its limits when another goal gets limits |
| `G/PathSearchGameTests.java` | One step more in `aSearchWithJourneyLimits...` for that field |
| `G/RoomScenes.java` (new, not in the task's list) | The pens, herds and checks of these tests: one file would pass 1,000 lines |
| `G/JourneyScenes.java` | `openGround`, and `Scene.join` calls it |
| `G/JumpGameTests.java`, `HerdTravelGameTests`, `HerdBodyGameTests`, `HerdScaleGameTests`, `LivingSwimmerGameTests`, `SpeciesSpeedGameTests`, `WaterPathGameTests` | One line each: `JourneyScenes.openGround` before a journey that is begun by hand |
| `G/HerdGameTests.java` | The same line; the three graze tests stand in the middle of `HerdScenes.FIELD` |
| `T/.../RoomRulesTest.java` (new), `JourneyPolicyTest.java` | 21 unit tests; one more for the way home of a leader |

Not needed: `S/HerdArea.java` and `S/GrazeSpots.java`. The test `usable` and the pick are in `GrazeFollow` since Task 19, and they ask the record there. No unit test was removed or renamed. No language, tag, registry or config line.

## Differences from the plan, and what I decided

1. **A change while a measure runs** (ruling of the controller). The measure ends, its result counts at once as stale, and the next one waits for the gap. BD-25 begins again up to three times and then gives UNKNOWN. So there is one measure per `room.refill_gap_ticks`, whatever changes. A first measure follows the same rule: a new herd beside a piston clock makes short trips only.
2. **An open gate is a way** (BD-25: "open the gate and the line goes away"). `BodyFit.standY` calls an open gate a hazard, so the fill asks once more. Test: `anOpenGateIsAWayOutOfAPenAndAClosedOneIsNot`.
3. **The body of a fill is the animal that asked, at its real size**, not a box rounded up. The rounding decides only who shares a record. `BodyFit.standY` tests the box of an animal. In a pen of whole blocks both give the same.
4. **A cell is the block in which the middle of the body stands.** A body of 1.45 blocks stands with its middle on a corner, as the path search has it, so a gap of 2 blocks is a way for it.
5. **Near places.** The leader asks up to 16 places round it, 24, 17, 11 and 6 blocks away, first with dry ways and then with swimming, one search per tick. When it finds none, it tries again after 200 ticks (not a pack). The four distances are a guess.
6. **"Must reach" in a measured pen** holds for the dry headings, as in open ground. With swimming a part of the way is enough there: each leg point is a place of the pen, and a search of 200 places does not find the whole way over a ford. In ground that is not known the whole way counts for both. When a gap is closed on the way, the target can lie outside the pen: then the leader looks for legs inside, and the journey ends when it finds none.
7. **"A fence or a wall"** is a block that the mod calls a fence (`BlockReads.isFenceLike`): fence, wall, gate, electric post or wire; I count iron bars and glass panes too. A wall of full blocks looks like natural ground. So a pack in a pen of planks two blocks high with more than 16,384 cells can still jump out. The fill cannot tell such a wall from a ledge. **For the lead, if this matters.**
8. **Fence columns in the first chunk that does not tick.** The fill reads nothing there, so a pen whose fence lies exactly there reads UNKNOWN until a player comes closer.
9. **A swimmer is placed at the surface**, with the height of its movement box over it. Under a bridge that is lower than that, the fill does not go on.
10. **A walk that ends outside the measured ground has no jump** (finding 1 of the review). The plan's line "Jumps" gives the full limit in open ground with no fence. But the measure ends about 90 blocks from its start, and a fence right behind it is not seen. In game a wild herd jumps no ledge on the last leg before its ground is measured again; it walks round.
11. **A herd that does not jump is measured on its way too** (finding 2). Its legs need it: only in open ground a leg over water may end halfway.
12. **A closed door is an edge for every body.** Its panel lies on the side of the block, and a body narrower than 0.62 blocks has room beside it. Without the rule a pen with a door reads open for half-grown Gallimimus and raptors.
13. **The world border is an edge.** Vanilla's box test sees it only from close by, so the fill asks the border itself. A border that moves tells nobody: the pen is measured again only when a block in it changes.
14. **A spot can be older than the pen.** The task says that with a closed record a spot must be a cell of it. A member that took its spot through a gap which is closed later, or before the first measure, picks a new one within a second.

15. **A first measure waits for no refill.** A herd that comes into a second part of its ground gets that part measured at once, also while the first part waits for its gap.
16. **A far target with a known height is walked in legs** in ground that is not known. In play this is a leader that left its last leg for water and is more than 24 blocks away from the target. One search does not reach so far, and there only a whole way counts, so the journey would end at once.
17. **The budget counts work, not only cells** (agreed with the controller). The plan says 1,024 cells per tick. A new cell on free ground counts 1, and each question that needs the full stand test counts 8: at a wall, a step, a slab, a tree or water. 1,024 stays the upper limit. The bound of `aBlockThatMovesAllTheTime...` changed with the unit: it is 1,751 now (20 below), and it was 676.
18. **A path that a member asks for on its own does not leave the pen** (asked by the controller after the first report). That is the way to its graze or rest spot, and the new path of a stuck member. The limit comes from the ground of the member. On an urgent trip there is none, and a walk to food or water, a hunt or a fight sets none.
19. **The pen of a herd** (findings R7 to R10) is closed ground of one of its animals that holds the middle of the herd area. It counts also while a block in it has just changed. An animal of the herd is outside when its own ground is measured, is not closed and does not hold that middle. Only such an animal may jump in, and nobody jumps out of closed ground behind a leader. A member outside takes no spot there and goes home.
20. **The bound of `aBlockThatMovesAllTheTime...` is 1,751** (finding R8): three of the smallest measures less one. With 1,946 three measures passed.
21. **A leader outside of its pen** (asked by the controller; findings R14, R16, R17). The herd area stays in the pen, also when a roaming journey ends outside. The leader goes home before it grazes or roams. A way counts when it ends in the pen, or at least 8 blocks nearer to the middle. With no such way, or after 1,200 ticks, the area moves to it. Out there it eats and drinks alone, and a push starts no drag. On a lead all is as before: the herd follows. One in a neighbour paddock stays there; the area goes along at the end of its next roaming journey.
22. **A member that is cut off** (findings R11 to R13) is in closed ground that does not hold the middle of the area, or that the leader has left before it roams. `RoomRecords.isCutOff` is the one place that says so. An answer holds for 20 ticks. It is never true for the leader, on an urgent trip, or for a member that the ground of the leader holds. Who asks:
    - `FollowFormation.wayOf` and `GrazeFollow`: it grazes in its own pen, also on a roaming journey and when late.
    - `HerdNeeds`: it eats, drinks, rests and sleeps as at home.
    - `DinoGroup`, `TravelOrder`: it has no slot and is in no band, so the leader does not slow down for it. When it comes free, it gets a slot within a second.
    - `HerdLeading`: the close-up and the gathering behind water do not wait for it, and it is late no more.
    - Not asked: the jump limit of the herd (a hatchling left behind keeps it at 0, the safe side), `YoungGuard`, `ApartRule` (72,000 ticks and 32 blocks as before), and `GapTurns.countComing` (one that stands near a gap can make another herd wait longer).

**What a player sees of the change in the graze spots.** An oak fence stopped the straight-way test before too (`BodyFit.feetHazard` takes the whole block of a fence). A glass pane and iron bars did not: `BodyFit.reachY` goes in steps of one block, and a body up to 0.87 blocks wide (Gallimimus 0.80, Velociraptor 0.67) steps over them. So a herd behind the glass of a visitor window took spots on the other side and pressed against the glass. Now it does not, in a measured pen. In ground that is not measured closed the old fault stays; the place is `REACH_STEP` in `BodyFit` (not my file). And in a pen that is small against its herd area each random point outside gives its try to a place inside.

## Tests that say "open ground"

Vanilla closes each arena with barriers, so no arena reads OPEN: it reads COMPLETE or, when its barriers stand in a chunk that does not tick, UNKNOWN. Roaming journeys that a GameTest begins by hand are meant for open ground, and most go to a far target of known height, which play does not have. So each class says before such a journey that the ground is open, with one line: `JourneyScenes.openGround(leader)` (it calls `RoomRecords.setForTest(leader, OPEN)`). The classes: `JourneyScenes.Scene.join` (it covers the A9 test), `JumpGameTests`, `HerdTravelGameTests`, `HerdBodyGameTests`, `HerdGameTests`, `HerdScaleGameTests`, `LivingSwimmerGameTests`, `SpeciesSpeedGameTests`, `WaterPathGameTests`. No check changed, and none asks less than before: the line gives the leader the same rules that it had before this task (a far target, jumps allowed), and nothing else reads it. In the strips of Tasks 28 and 29 it stands before the counters and the metrics start, in the same tick. **This is a difference from the plan**, which names only the first two; without the line others were red (run2 and run3).

## Costs

| Cost | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| Budget per tick and level, all herds together: a cell on free ground counts 1, a full stand test 8 | at most 1,024 | same | same | same | constant (`room.fill_cells_per_tick`) |
| Measures of one herd | at most one per body size, part of the ground and 200 ticks | same | same | same | with the number of body sizes (up to 3 for most species, up to 6 for Brachiosaurus), not with the animals |
| Longest measure (16,384 cells) | about 20 ticks on flat ground, about 220 in rough land (calculated) | same | same | same | with the ground; the next herd in the line waits so long |
| Looks of the members for a spot outside the pen, per tick | 0.6 | 1 | 2.5 | 5 | linear; one per member and 20 ticks, about 10 look-ups each |
| Is a member cut off or outside | one answer per member and 20 ticks for "cut off"; a member with no spot asks each tick whether it is outside | same | same | same | linear, a few look-ups each |
| A pick of a graze spot | up to 25 look-ups more for each of 8 points | same | same | same | constant per pick |
| The jump limit of a journey | one look per 20 ticks, a few look-ups; and one per tick for each follower that waits for a path | same | same | same | linear in the waiting followers |
| A changed block, no pen near | one look-up by level and one by chunk | same | same | same | constant |
| A changed block in the chunk of a pen | at most 4 records per herd, each at most 25 columns of about 5 rows | same | same | same | with the herds in that pen |
| Memory of a record | about 400 KB for 16,384 cells, 5 KB for a pen of 13 by 13 | same | same | same | at most 4 per herd |

**One measure of the field (112 by 112 blocks), before and after.** "After": each block column is read once per measure, whatever the width of the body. Reads are block reads of the quick test for free ground; the tests at walls and fences come on top. Logs: `fast/t22run3t/log1`, `fast/t22run4t/log1`.

| Species (columns x rows) | Cells | Reads per measure | Most reads in a tick | Time per measure | Worst tick |
| --- | --- | --- | --- | --- | --- |
| Velociraptor (1 x 2) | 12,544 | 39,421, after 38,525 | 3,252, after 3,111 | 73 ms, after 92 ms | 26 ms, after 22 ms |
| Gallimimus (1 x 3) | 12,544 | 51,964, after 51,068 | 4,236, after 4,172 | 244 ms, after 294 ms | 35 ms, after 49 ms |
| Dilophosaurus (1 x 3) | not measured; counts like Gallimimus | | | | |
| Triceratops (2 x 3) | 12,321 | 201,782, after 52,713 | 16,710, after 4,572 | 268 ms, after 127 ms | 34 ms, after 34 ms |
| Tyrannosaurus (2 x 4) | 12,321 | 251,395, after 65,253 | 20,718, after 5,375 | 328 ms, after 93 ms | 51 ms, after 30 ms |
| Brachiosaurus (3 x 6) | 12,100 | 774,117, after 93,465 | 65,753, after 8,017 | 432 ms, after 390 ms | 88 ms, after 113 ms |

These times say little. They are wall-clock times of the first measure of a fresh server, on 4 cores with a load of about 30. The same measure of a Gallimimus took 13 ms in run2B on a server that had run for a while, against 244 ms here. The reads are exact: for a Brachiosaurus they fell to an eighth. Its time did not follow: either most of its time is not in these reads, or the load hides it. 

**CPU time of a measure on a warm server** (`fast/t22kt/log1` flat, `fast/t22kr/log1` rough; the last of 40 measures in a row, time of the server thread alone, field of 112 by 112 blocks). Rough land has steps of 0 to 2 blocks each 4 blocks and a slab on each third block. It is harder than most land, so read it as the bad case. "Before" counts each cell as 1 (`fast/t22g5d/log1`, `fast/t22hd/log1`), "now" counts a full stand test as 8.

| Species | Flat, mean / worst tick, before | Flat now | Rough, mean / worst tick, before | Rough now | Rough: length before, now |
| --- | --- | --- | --- | --- | --- |
| Gallimimus | 0.5 / 0.8 ms | 0.4 / 0.6 ms | 4.7 / 5.3 ms | 0.4 / 0.7 ms | 12, 138 ticks |
| Velociraptor | 0.6 / 0.9 ms | 0.4 / 0.5 ms | 4.7 / 5.2 ms | 0.3 / 0.6 ms | 9, 108 ticks |
| Triceratops | 0.9 / 1.6 ms | 0.7 / 0.9 ms | 8.4 / 9.8 ms | 0.8 / 1.0 ms | 13, 165 ticks |
| Tyrannosaurus | 0.9 / 1.5 ms | 0.7 / 0.8 ms | 8.9 / 10.1 ms | 0.7 / 0.9 ms | 13, 165 ticks |
| Brachiosaurus | 1.8 / 4.4 ms | 1.5 / 2.1 ms | 22 / 25 ms | 1.5 / 1.9 ms | 12, 155 ticks |

A measure on flat land takes 16 ticks now. The goal of the controller (at most about 4 ms per tick warm, the worst tick under 8) is reached for each species with 8. **The price: a measure in rough land takes up to 165 ticks, 8.3 seconds**, and one measure runs at a time per level, so the next herd waits so long. With 4 instead of 8 it would be about half of that, with about 3 ms per tick for a Brachiosaurus (calculated, not run). The number is `RoomRules.FULL_TEST_CELLS`.

**The strips of Tasks 28 and 29:** the test says there that the ground is open, and then no measure runs. So their numbers leave out the cost of this task.


## Values that are a guess

- The near places: 24, 17, 11 and 6 blocks, 4 directions each.
- A full stand test counts as 8 cells (`FULL_TEST_CELLS`); measured, see Costs.
- A leader tries for 1,200 ticks to get home, and the count begins anew after 400 ticks with no try. A way must bring it 8 blocks nearer.
- A cut-off member takes spots up to 24 blocks away: that is the reach of a graze walk (`FALLBACK_RANGE`), not a new number.
- 200 ticks until a herd that found no near place tries again.
- At most 4 records per herd. It counts body sizes too: five Brachiosaurus of five sizes push each other's record out and measure again at each pick of a spot. A higher number costs memory only.
- 20 ticks between two looks for land that ticks now is the plan's; I use the same step for owners that are gone and for spots outside the pen.

## The three graze tests

`grazingMembersStayPut` is green in each run. `grazingHerdHoldsHardMinimum` (tick 322) and `smallLeaderMovesKeepGraze` (tick 336 to 456) are red in run1, run2 and run3. The cause is known (`scratchpad/diag-graze/report.md`): fallback paths of members end in mates that stand. All three stay optional in group 5, on `HerdScenes.FIELD`, and go to Task 29 with the causes that Task 19 found. `t19/graze.py` does not go in now. The two were not run again after run3.

## Runs

- run1 (treeB): 21 of 24. run1A, run1B: red.
- run2 (treeKp): half 2 had 9 red of 59, seven of them because of the ground of the arena; half 1 crashed because my world-border test left the border small.
- run2A, run3A (nobody hears of changes): 3 of 3 red. run2B (each ground open): 5 of 5 red.
- run3 (treeLp): 131 tests ran, 7 red: the two graze tests, and three tests and two optional ones that begin a journey by hand in an arena. All 26 of mine were green.
- run3C (the code before the reviews): 7 of 7 red, each for its own reason. The border test says "was 441": its time was over and the border was back when the message was written.
- run4: mine green but for one: a leader that does not get away (NO_PROGRESS). The new helper `openGround` broke six tests; repaired.
- run4t ended UNKNOWN for four species and run3t COMPLETE: in run4t the field began at a multiple of 16, so the barriers round it stood in chunks that do not tick. A Brachiosaurus never asks there. Read and calculated.
- run5E (faults for the older tests: land that does not tick is read, 16 times the budget, gates, doors, wires and deep water wrong, far targets and jumps with no measure, no jump on urgent trips): 9 of 9 red. In some the message is from the end of the time and does not name the fault. `aPenHalfOutside...` and `whenTheRestLoads...` said "it is not measured": the test removes its animal one tick before its time is over, and the last check comes after that. The pen keeps its last record now.
- run6 (worktree of 08:08): 130 required tests green, 128 names; one optional red, `herdtravelsalongtrail` (two members too near for over 20 ticks), of Tasks 19 and 29. The two graze tests are not in it.
- run5d: 24 of 24 journeys arrived. run6d: 46 of 47 (one test of 12 red). run7d: one test of 12 red.
- run6F (a measure that runs is not stopped by `setForTest`, finding R5): red, "Expected the pen to be OPEN: was COMPLETE".
- run8 (with the budget step): my 27 tests green, 28 of 28 required. run8X (run8 with the old restarts): `aBlockThatMovesAllTheTime...` red, 2,522 over the new bound of 1,946.
- run8D (no fault, the two edge-pen tests 6 times each): 12 of 12 green. run8Y (only the fault "land that does not tick is read"): 4 of 4 red; the log shows COMPLETE with 210 cells instead of UNKNOWN with 98.
- run9 (with the repaired message): both green. run9Y (the fault again): both red with "Expected the pen to be UNKNOWN: was COMPLETE".
- runJ (paths that a member asks for itself): both new tests green. runJ1 (no limit in `GrazeFollow`): only `aGrazingMember...` red, it left the pen on tick 91. runJ2 (no limit in `StuckLadder`): only `aMemberThatItsHerdSteers...` red, on tick 122.
- runK (with R7, R8 and the late member): 7 of 7 green, twice. runK1 (without the lines of R7): `aMemberOutside...` red, "it is still outside" after 1,400 ticks. run8X was at 2,522, over the new bound of R8 too; it was not run again.
- runL (R9, R10): 12 of 13 green. The red one was the leader's way home: my scene put it 0.3 blocks outside the herd area, and the area moved to it (runM12, runM13). runL1 (R9), runL2 (R10): red. runL2 not with the message that I expected: a member jumped into the next paddock.
- runQ (the area stays in the pen): 16 of 16 green. runQ1, runQ2 (three faults), runQ3: red, each for its own reason.
- runR (R11): 20 of 22. Both reds came from my scene: I made the herd area so small that the graze move of the leader counted as a drag, and that is an urgent trip. runD shows it: "journey URGENT ... (dragged)". The scene has the true area now.
- runT (pen3, 38 names): 36 green. One red is `onAnUrgentTripAHerdOfThirtySix...`, a known fault of group 4. The other is `aFollowerWhoseFallbackSearchIsRefused...`, see runV.
- runT1 (three faults), runT2 (two), runT3 and runT4 (one each): each test red, each by its own fault. In runT1 the message for R11 was "a member has the spot null" at the end, not the one that I had named. **runT5 was green:** two places keep the close-up from waiting for a cut-off member, and I had taken out one. runW5 has both out: red with "close-up not complete: 4 of 4 members are not at their slots".
- runU (pen4, 15 names): 15 of 15 green. runU1 2 of 2 red ("the phase of the journey is WALKING", "it is still outside"), runU2 red ("an animal is at x 65.5"), runU3 red ("it is still outside").
- runV, runV0 (`aFollowerWhoseFallbackSearchIsRefused...` 12 times, with and without pen2 to pen4): 6 and 10 of 12 red. So it is not from this task. runX shows the cause: before the journey the leader turns its body to a newcomer (`NewcomerLook`, D732). In 6 copies its first step then went north, away from the follower. By that step the follower counted as 9.4 to 9.9 blocks behind the trail, and it asked a path at once: red. In the other 6 the step went toward it, and it waited. runX was stopped after that, and runX0 (no body turns) did not run. The scene is Task 19's, and so is its cure (`t19/far3.patch`; the state before it, with the hold from slot -1.1, is green 12 of 12 in `fast/t19FF2`).
- Group 4 (`asmJ`) with my files and the patches g5n, g5c, g5d, heading2 and gate compiles. 228 unit tests of 8 classes and the architecture test are green there. I know of no game run on g5b as it is since 11:53.
- **After the full check of group 5: `theHerdAreaMovesToALeaderOnALead` red in some runs, about tick 590** (3 of 37 copies in `fast/t22V`, `t22Z`, `t22Z2` and the full check). The cause is the scene, not the game: the check `watchLifeOnTheJourney` counted two normal things as faults. It tells a fault only when the journey ends, so the tick is always about the same.
  1. "No spot for 200 ticks": the start of a journey clears the graze spots. A member that is on a path to its spot just then goes on along it at the graze speed, and picks a new spot at the end.
  2. "Counted as a traveller": `mayRest` is false also while a member steps aside for a mate, up to 40 ticks.
- The cure is `lead.patch` (in the commit of this task) and `lead2.patch` (for group 6, tests only): the walk that a member was on when the journey began does not count as "no spot", and a side step does not count as travelling. The bound of 200 ticks stays. `HerdMoveControl.sideStepping` is public for it.
- Runs: leadA and leadA2 27 of 27 green. leadP (old check, both causes forced) 2 of 2 red with the two messages; leadQ and leadQ2 (cure, the same force) green. leadB4 (`HerdNeeds` does not ask the cut-off rule) 2 of 2 red, "counted as a traveller".
- **leadB3 and leadC3 (`GrazeFollow.areaOf` does not ask the cut-off rule) are red, but only at the end of the test: "a member has the spot null".** The check on the way does not see this fault, and by the code it never could: during the journey the middle of the area is still 13 blocks from the middle of the pen, with a radius of 12.7. So the east of the pen lies in the area, and members find spots there. Only after the journey the area is far away.
- The line "no spot for 200 ticks" has one red proof by a fault of the game code: runT3 (`FollowFormation.wayOf` does not ask the cut-off rule), with the check as it was then. **With `lead2.patch` that proof was not run again.** The tree for it is `t22/leadD3` (one test); it compiles.
- **A fault of mine in put.py, repaired:** between 10:33 and 11:47 it took a fix of group 4 out again with no conflict message (`mayLeadIntoWater`, a unit test, a GameTest). No tree was built with it in that time. `scratchpad/t22/lostcheck.py` finds such losses; it gives 0 lines now.
- The edge pen (`aPenHalfOutside...`) failed once in run2. I gave it a floor of its own over the land. By the places in the log of run8D the arena and the pen share about 8 rows, so an arena in the way fits as the cause. The log of run2 does not show it.

## Plan and backlog changes that the work needs

- Task 22, "Jumps": the limit is also 0 for a walk that ends outside the measured ground (10 above), and `roamJumpLimit(DinoGroup, BlockPos)` in the list of shared names.
- Task 22, "Records": one measure per gap, also when a block changes during a measure (1 above).
- Backlog, BD-25 part B: a closed door is an edge, an open gate is a way, the world border is an edge, glass panes and iron bars count as a fence.
- Backlog, a new row: `BodyFit.reachY` steps over a glass pane or iron bars with a body up to 0.87 blocks wide.
- For the lead: a pen of full blocks with more than 16,384 cells (7 above).
- Backlog, "an unplanned walk out of the herd area is an urgent journey": not for a leader that is out of its pen on its own (21 above). It eats and drinks there alone.
- Task 22, a new line: the pen of a herd, the way home, and the member that is cut off (19, 21 and 22 above).

## Open

- **R6 is open: a journey in a pen can end with NO_PROGRESS.** Seen three times: in run4, and in 1 of 12 tests in run6d and in run7d. The cause of the last one is in the log (`fast/t22id/log1`): a mate stands on a path that is in progress but has no walk target and no fallback goal. So it does not go through its mates, one of them holds it, and nothing ends the path; the leader does not get by. Lines: 08:41:06, mate 54 at the start of the journey (moves 0.039, path 10/11, walk null, fallback null, ghost false); 08:41:09, leader 51 "still 660"; the same tick, mate 54 (moves 0.0, the same path, heldByAnimal true). 78 of the 82 lines with a path in progress have both at null. Not known: what takes the walk target away. The fix is with Task 18's builder (`BodyGuard`). The first run of 12 on Task 18's tree is green (`fast/t18path1`, 48 journeys arrived). It needs more runs of 12, because 11 of 12 were green without the fix.
- **For the lead, a hollow in a pen:** a Gallimimus or Velociraptor that grazes into a hollow 2 to 3 blocks deep with no ramp gets no path out until its next trip for food or water. The same holds in open land with a fence in the measured ground. The goal of a path does not tell this jump from the way over the fence and in again, so the path search would have to test each landing place. Not built.
- **For the lead, a far trip for water:** water outside the herd area (radius 12.7 blocks for 5 Gallimimus) is an urgent trip. The whole herd jumps out, the area moves to where the leader arrives, and the paddock is not its pen any more. Nothing brings the herd back. The plan has the trip and says nothing of the way back.
- **For the lead, other closed ground:** an animal that stands in closed ground outside its pen stays there: a neighbour paddock, or a larger fenced area round the pen. A leader there takes the area along on its next roaming journey, and its herd stays behind in the old pen. Closed ground needs no fence: a hollow or a plateau in the wild counts too.
- **For the lead:** a pack can still jump out of a pen of full blocks with more than 16,384 cells (point 7).
- **A change for a player:** a herd does not jump after a leader that a push or a fight brought over the fence. On a lead it still follows.
- **A gate on the far side** can be too far for the search of a leader outside (200 places). Then the area moves to it after 1,200 ticks.
- **No test of their own:** the late member that jumps back in (`TravelFollow.setLimits`), and a push over the fence. `noMemberJumpsOutOfThePen...` does not test the limit in `TravelFollow` any more: since R12 a cut-off member does not follow the trail at all.
- **When `graze.py` goes in later** it needs a merge with `GrazeFollow` (5 places of mine). A merge that compiles and never ran is `scratchpad/t22/kg`. Two points of Task 19's builder: in a small pen mates can stand on all places of `placeInside`, so a member outside goes to the middle then (it is in the merge, with no test); and `HerdArea.firstInward` divides by 0 for a member exactly at the middle (not repaired).
- **Task 21's turned legs:** a turned leg point is tested like each other one, so in a measured pen it lies on the floor of the pen. Read, not run. Tasks 21 and 22 both change the call of `chooseLeg` in `LeaderJourney`; the merged file is in `scratchpad/t22/w2`.

## GameTest lines for the owner of the two lists

`GameTestInit`:
```java
        // F2.2: the measured ground of a herd.
        TEST_FUNCTIONS.register("afencedgallimimusherdmakesfourjourneysinsideitspenandnoneendswithnoprogress",
                () -> RoomGameTests::aFencedGallimimusHerdMakesFourJourneysInsideItsPenAndNoneEndsWithNoProgress);
        TEST_FUNCTIONS.register("anewherdofadultgallimimusinanoakfencepenwhosejourneyisduebeforethefirstfilltakesatargetinsideandnomemberjumpsout",
                () -> RoomGameTests::aNewHerdOfAdultGallimimusInAnOakFencePenWhoseJourneyIsDueBeforeTheFirstFillTakesATargetInsideAndNoMemberJumpsOut);
        TEST_FUNCTIONS.register("aherdofadultgallimimusinameasuredoakfencepenneverjumpsoutonitsroamingjourneysin2400ticks",
                () -> RoomGameTests::aHerdOfAdultGallimimusInAMeasuredOakFencePenNeverJumpsOutOnItsRoamingJourneysIn2400Ticks);
        TEST_FUNCTIONS.register("onanurgenttripthesameherdjumpstheoakfence",
                () -> RoomGameTests::onAnUrgentTripTheSameHerdJumpsTheOakFence);
        TEST_FUNCTIONS.register("araptorpackinaclosedpenwithnowatermakesonejourneyperintervalinsideitspenandnomemberleaves",
                () -> RoomGameTests::aRaptorPackInAClosedPenWithNoWaterMakesOneJourneyPerIntervalInsideItsPenAndNoMemberLeaves);
        TEST_FUNCTIONS.register("whenthelastgapofanoakfencepenisclosedduringaroaminglegtheleadergivesupitspathwithajumpandnomemberjumpsout",
                () -> RoomGameTests::whenTheLastGapOfAnOakFencePenIsClosedDuringARoamingLegTheLeaderGivesUpItsPathWithAJumpAndNoMemberJumpsOut);
        TEST_FUNCTIONS.register("afencerightbehindthemeasuredgroundisnotjumpedonaroamingjourney",
                () -> RoomGameTests::aFenceRightBehindTheMeasuredGroundIsNotJumpedOnARoamingJourney);
        TEST_FUNCTIONS.register("aherdthatdoesnotjumpmeasuresthegroundthatitsleaderwalksinto",
                () -> RoomGameTests::aHerdThatDoesNotJumpMeasuresTheGroundThatItsLeaderWalksInto);
        TEST_FUNCTIONS.register("afollowerthatwaitsforitspathgetsnojumpwhenthegroundhaschanged",
                () -> RoomGameTests::aFollowerThatWaitsForItsPathGetsNoJumpWhenTheGroundHasChanged);
        TEST_FUNCTIONS.register("aneartargetofanunmeasuredpenacrosswateristakenonlywhenitspathreachesit",
                () -> RoomGameTests::aNearTargetOfAnUnmeasuredPenAcrossWaterIsTakenOnlyWhenItsPathReachesIt);
        TEST_FUNCTIONS.register("whileapenreadsunknownitsherdtakesonlyneartargetsandjumpsnofence",
                () -> RoomGameTests::whileAPenReadsUnknownItsHerdTakesOnlyNearTargetsAndJumpsNoFence);
        TEST_FUNCTIONS.register("rightafteragapinthepenisclosedtheherdtakesonlyneartargetsuntiltherefill",
                () -> RoomGameTests::rightAfterAGapInThePenIsClosedTheHerdTakesOnlyNearTargetsUntilTheRefill);
        TEST_FUNCTIONS.register("apenhalfoutsidetheloadedareareadsunknownandnochunkloads",
                () -> RoomGameTests::aPenHalfOutsideTheLoadedAreaReadsUnknownAndNoChunkLoads);
        TEST_FUNCTIONS.register("whentherestloadsanewfillwaitswithintwentyticksandthepenreadsclosedwithintwohundredforty",
                () -> RoomGameTests::whenTheRestLoadsANewFillWaitsWithinTwentyTicksAndThePenReadsClosedWithinTwoHundredForty);
        TEST_FUNCTIONS.register("awirestrungacrossapengapmakesthepenreadclosedafteritsnextfill",
                () -> RoomGameTests::aWireStrungAcrossAPenGapMakesThePenReadClosedAfterItsNextFill);
        TEST_FUNCTIONS.register("anopengateisawayoutofapenandaclosedoneisnot",
                () -> RoomGameTests::anOpenGateIsAWayOutOfAPenAndAClosedOneIsNot);
        TEST_FUNCTIONS.register("deepwaterinapeniscrossedbutisnofloor",
                () -> RoomGameTests::deepWaterInAPenIsCrossedButIsNoFloor);
        TEST_FUNCTIONS.register("acloseddoorclosesapenalsoforasmallanimal",
                () -> RoomGameTests::aClosedDoorClosesAPenAlsoForASmallAnimal);
        TEST_FUNCTIONS.register("apenthatendsattheworldborderreadsclosed",
                () -> RoomGameTests::aPenThatEndsAtTheWorldBorderReadsClosed);
        TEST_FUNCTIONS.register("withthepoweroffanintactfencestillclosesthepen",
                () -> RoomGameTests::withThePowerOffAnIntactFenceStillClosesThePen);
        TEST_FUNCTIONS.register("apowerchangemarkstherecordstaleandtherefillreadsclosedagain",
                () -> RoomGameTests::aPowerChangeMarksTheRecordStaleAndTheRefillReadsClosedAgain);
        TEST_FUNCTIONS.register("ablocksetinthepenwallmarkstherecordstaleandonerefillrunspertwohundredticks",
                () -> RoomGameTests::aBlockSetInThePenWallMarksTheRecordStaleAndOneRefillRunsPerTwoHundredTicks);
        TEST_FUNCTIONS.register("asecondpartofapenismeasuredwhilethefirstpartwaitsforitsnewmeasure",
                () -> RoomGameTests::aSecondPartOfAPenIsMeasuredWhileTheFirstPartWaitsForItsNewMeasure);
        TEST_FUNCTIONS.register("ablockthatmovesallthetimecausesonemeasurepertwohundredticks",
                () -> RoomGameTests::aBlockThatMovesAllTheTimeCausesOneMeasurePerTwoHundredTicks);
        TEST_FUNCTIONS.register("ameasurethatrunsdoesnotreplacethegroundthatatestsets",
                () -> RoomGameTests::aMeasureThatRunsDoesNotReplaceTheGroundThatATestSets);
        TEST_FUNCTIONS.register("notickfillsmorethanonethousandtwentyfourcells",
                () -> RoomGameTests::noTickFillsMoreThanOneThousandTwentyFourCells);
        TEST_FUNCTIONS.register("everymemberofafencedherdfindsagrazespotinthepen",
                () -> RoomGameTests::everyMemberOfAFencedHerdFindsAGrazeSpotInThePen);
        TEST_FUNCTIONS.register("amemberoutsidethepenofitsherdwithnospotcomeshome",
                () -> PenPathGameTests::aMemberOutsideThePenOfItsHerdWithNoSpotComesHome);
        TEST_FUNCTIONS.register("agrazingmemberthatisstuckatthefenceofitspenneverleavesit",
                () -> PenPathGameTests::aGrazingMemberThatIsStuckAtTheFenceOfItsPenNeverLeavesIt);
        TEST_FUNCTIONS.register("amemberthatitsherdsteersatthefencegetsnonewpathoverit",
                () -> PenPathGameTests::aMemberThatItsHerdSteersAtTheFenceGetsNoNewPathOverIt);
        TEST_FUNCTIONS.register("theherdareamovestoaleaderthatdoesnotgethome",
                () -> PenPathGameTests::theHerdAreaMovesToALeaderThatDoesNotGetHome);
        TEST_FUNCTIONS.register("aleaderwhosejourneyendsoutsidethepencomeshome",
                () -> PenPathGameTests::aLeaderWhoseJourneyEndsOutsideThePenComesHome);
        TEST_FUNCTIONS.register("agapinthefenceletsthemembersfollowonthesamejourney",
                () -> PenPathGameTests::aGapInTheFenceLetsTheMembersFollowOnTheSameJourney);
        TEST_FUNCTIONS.register("aleaderinthenextpaddockwalkstofoodtherealone",
                () -> PenPathGameTests::aLeaderInTheNextPaddockWalksToFoodThereAlone);
        TEST_FUNCTIONS.register("aleaderfarfromthemiddleofalargepencomeshome",
                () -> PenPathGameTests::aLeaderFarFromTheMiddleOfALargePenComesHome);
        TEST_FUNCTIONS.register("theherdareamovestoaleaderthathasnowayhome",
                () -> PenPathGameTests::theHerdAreaMovesToALeaderThatHasNoWayHome);
        TEST_FUNCTIONS.register("theherdareamovestoaleaderonalead",
                () -> PenPathGameTests::theHerdAreaMovesToALeaderOnALead);
        TEST_FUNCTIONS.register("aleaderoutsidethepenofitsherdcomeshome",
                () -> PenPathGameTests::aLeaderOutsideThePenOfItsHerdComesHome);
        TEST_FUNCTIONS.register("nomemberjumpsoutofthepenbehindaleaderthatroamsoutside",
                () -> PenPathGameTests::noMemberJumpsOutOfThePenBehindALeaderThatRoamsOutside);
        TEST_FUNCTIONS.register("theherdkeepsitsspotswhileitsleaderisinthenextpaddock",
                () -> PenPathGameTests::theHerdKeepsItsSpotsWhileItsLeaderIsInTheNextPaddock);
```

`ModGameTestProvider`, `TESTS`:
```java
            // The measured ground of a herd (F2.2), registered by GameTestInit.
            new TestEntry("afencedgallimimusherdmakesfourjourneysinsideitspenandnoneendswithnoprogress", HerdScenes.FIELD, 8000, environment("afencedgallimimusherdmakesfourjourneysinsideitspenandnoneendswithnoprogress"), true, true),
            new TestEntry("anewherdofadultgallimimusinanoakfencepenwhosejourneyisduebeforethefirstfilltakesatargetinsideandnomemberjumpsout", HerdScenes.FIELD, 2000, environment("anewherdofadultgallimimusinanoakfencepenwhosejourneyisduebeforethefirstfilltakesatargetinsideandnomemberjumpsout"), true, true),
            new TestEntry("aherdofadultgallimimusinameasuredoakfencepenneverjumpsoutonitsroamingjourneysin2400ticks", HerdScenes.FIELD, 3000, environment("aherdofadultgallimimusinameasuredoakfencepenneverjumpsoutonitsroamingjourneysin2400ticks"), true, true),
            new TestEntry("onanurgenttripthesameherdjumpstheoakfence", HerdScenes.FIELD, 1200, environment("onanurgenttripthesameherdjumpstheoakfence"), true, true),
            new TestEntry("araptorpackinaclosedpenwithnowatermakesonejourneyperintervalinsideitspenandnomemberleaves", HerdScenes.FIELD, 3200, environment("araptorpackinaclosedpenwithnowatermakesonejourneyperintervalinsideitspenandnomemberleaves"), true, true),
            new TestEntry("whenthelastgapofanoakfencepenisclosedduringaroaminglegtheleadergivesupitspathwithajumpandnomemberjumpsout", HerdScenes.FIELD, 1400, environment("whenthelastgapofanoakfencepenisclosedduringaroaminglegtheleadergivesupitspathwithajumpandnomemberjumpsout"), true, true),
            new TestEntry("afencerightbehindthemeasuredgroundisnotjumpedonaroamingjourney", HerdScenes.FIELD, 1600, environment("afencerightbehindthemeasuredgroundisnotjumpedonaroamingjourney"), true, true),
            new TestEntry("aherdthatdoesnotjumpmeasuresthegroundthatitsleaderwalksinto", HerdScenes.FIELD, 600, environment("aherdthatdoesnotjumpmeasuresthegroundthatitsleaderwalksinto"), true, true),
            new TestEntry("afollowerthatwaitsforitspathgetsnojumpwhenthegroundhaschanged", HerdScenes.FIELD, 600, environment("afollowerthatwaitsforitspathgetsnojumpwhenthegroundhaschanged"), true, true),
            new TestEntry("aneartargetofanunmeasuredpenacrosswateristakenonlywhenitspathreachesit", HerdScenes.FIELD, 2000, environment("aneartargetofanunmeasuredpenacrosswateristakenonlywhenitspathreachesit"), true, true),
            new TestEntry("whileapenreadsunknownitsherdtakesonlyneartargetsandjumpsnofence", HerdScenes.FIELD, 5000, environment("whileapenreadsunknownitsherdtakesonlyneartargetsandjumpsnofence"), true, true),
            new TestEntry("rightafteragapinthepenisclosedtheherdtakesonlyneartargetsuntiltherefill", HerdScenes.FIELD, 3000, environment("rightafteragapinthepenisclosedtheherdtakesonlyneartargetsuntiltherefill"), true, true),
            ownGrowthTest("apenhalfoutsidetheloadedareareadsunknownandnochunkloads", 300),
            ownGrowthTest("whentherestloadsanewfillwaitswithintwentyticksandthepenreadsclosedwithintwohundredforty", 800),
            ownGrowthTest("awirestrungacrossapengapmakesthepenreadclosedafteritsnextfill", 1000),
            ownGrowthTest("anopengateisawayoutofapenandaclosedoneisnot", 500),
            ownGrowthTest("deepwaterinapeniscrossedbutisnofloor", 200),
            ownGrowthTest("acloseddoorclosesapenalsoforasmallanimal", 200),
            ownGrowthTest("apenthatendsattheworldborderreadsclosed", 200),
            ownGrowthTest("withthepoweroffanintactfencestillclosesthepen", 200),
            ownGrowthTest("apowerchangemarkstherecordstaleandtherefillreadsclosedagain", 600),
            ownGrowthTest("ablocksetinthepenwallmarkstherecordstaleandonerefillrunspertwohundredticks", 1300),
            ownGrowthTest("asecondpartofapenismeasuredwhilethefirstpartwaitsforitsnewmeasure", 400),
            ownGrowthTest("ablockthatmovesallthetimecausesonemeasurepertwohundredticks", 700),
            ownGrowthTest("ameasurethatrunsdoesnotreplacethegroundthatatestsets", 200),
            new TestEntry("notickfillsmorethanonethousandtwentyfourcells", HerdScenes.FIELD, 400, environment("notickfillsmorethanonethousandtwentyfourcells"), true, true),
            new TestEntry("everymemberofafencedherdfindsagrazespotinthepen", HerdScenes.FIELD, 2000, environment("everymemberofafencedherdfindsagrazespotinthepen"), true, true),
            new TestEntry("amemberoutsidethepenofitsherdwithnospotcomeshome", HerdScenes.FIELD, 1400, environment("amemberoutsidethepenofitsherdwithnospotcomeshome"), true, true),
            new TestEntry("agrazingmemberthatisstuckatthefenceofitspenneverleavesit", HerdScenes.FIELD, 1600, environment("agrazingmemberthatisstuckatthefenceofitspenneverleavesit"), true, true),
            new TestEntry("amemberthatitsherdsteersatthefencegetsnonewpathoverit", HerdScenes.FIELD, 1200, environment("amemberthatitsherdsteersatthefencegetsnonewpathoverit"), true, true),
            new TestEntry("theherdareamovestoaleaderthatdoesnotgethome", HerdScenes.FIELD, 5000, environment("theherdareamovestoaleaderthatdoesnotgethome"), true, true),
            new TestEntry("aleaderwhosejourneyendsoutsidethepencomeshome", HerdScenes.FIELD, 4000, environment("aleaderwhosejourneyendsoutsidethepencomeshome"), true, true),
            new TestEntry("agapinthefenceletsthemembersfollowonthesamejourney", HerdScenes.FIELD, 1200, environment("agapinthefenceletsthemembersfollowonthesamejourney"), true, true),
            new TestEntry("aleaderinthenextpaddockwalkstofoodtherealone", HerdScenes.FIELD, 1500, environment("aleaderinthenextpaddockwalkstofoodtherealone"), true, true),
            new TestEntry("aleaderfarfromthemiddleofalargepencomeshome", HerdScenes.FIELD, 3000, environment("aleaderfarfromthemiddleofalargepencomeshome"), true, true),
            new TestEntry("theherdareamovestoaleaderthathasnowayhome", HerdScenes.FIELD, 4000, environment("theherdareamovestoaleaderthathasnowayhome"), true, true),
            new TestEntry("theherdareamovestoaleaderonalead", HerdScenes.FIELD, 3000, environment("theherdareamovestoaleaderonalead"), true, true),
            new TestEntry("aleaderoutsidethepenofitsherdcomeshome", HerdScenes.FIELD, 2400, environment("aleaderoutsidethepenofitsherdcomeshome"), true, true),
            new TestEntry("nomemberjumpsoutofthepenbehindaleaderthatroamsoutside", HerdScenes.FIELD, 1200, environment("nomemberjumpsoutofthepenbehindaleaderthatroamsoutside"), true, true),
            new TestEntry("theherdkeepsitsspotswhileitsleaderisinthenextpaddock", HerdScenes.FIELD, 6000, environment("theherdkeepsitsspotswhileitsleaderisinthenextpaddock"), true, true),
```

`CLOCK_ENVIRONMENTS`:
```java
                    environment("araptorpackinaclosedpenwithnowatermakesonejourneyperintervalinsideitspenandnomemberleaves"),
```

`SERVER_CONFIG_ENVIRONMENTS`:
```java
                    Map.entry(environment("anewherdofadultgallimimusinanoakfencepenwhosejourneyisduebeforethefirstfilltakesatargetinsideandnomemberjumpsout"),
                            new ServerConfigTestEnvironment("room.fill_cells_per_tick", "16")),
                    Map.entry(environment("ablockthatmovesallthetimecausesonemeasurepertwohundredticks"),
                            new ServerConfigTestEnvironment("room.fill_cells_per_tick", "16")),
                    Map.entry(environment("ameasurethatrunsdoesnotreplacethegroundthatatestsets"),
                            new ServerConfigTestEnvironment("room.fill_cells_per_tick", "16")),
                    Map.entry(environment("afollowerthatwaitsforitspathgetsnojumpwhenthegroundhaschanged"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
```

The three graze tests get the arena `HerdScenes.FIELD` and stay optional; they go to Task 29:
```java
            optionalHerdTest("grazingherdholdshardminimum", HerdScenes.FIELD, 3000),
            optionalHerdTest("grazingmembersstayput", HerdScenes.FIELD, 3400),
            optionalHerdTest("smallleadermoveskeepgraze", HerdScenes.FIELD, 2400),
```
in place of their three old lines. Their JSON keeps `"required": false`.
