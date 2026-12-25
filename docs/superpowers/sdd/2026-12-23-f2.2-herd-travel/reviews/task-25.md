# Review of Task 25: the companion of a young animal

Read: `t25/tree1` against `t19/treeB` (only the difference), the broken copy `t25/tree1m`, the report as of 05:48 UTC. The builder's live tree `t25/tree` differs from `tree1` in line breaks only. No game run by me, and the results of the queued runs were not there. I ran `CompanionTest`, `CalfDistanceTest` and `DinosaurFieldsTest` on the builder's classes: 18 of 19 pass; the other one (`theScanStartsAtEverySpecies`) only misses a `settings.gradle` above the scratch folder. On `tree1m` `theLeastGrowthGapWins` fails as it should.

`Companion.java`, `CalfFollow.java` lie in `S`. Line numbers are those of `tree1`.

## Findings

### 1. MUST FIX: three young of one link group can stop the server in an endless loop

- `Companion.isBesideThisOne` (445-453) walks from companion to companion with no limit. Its comment says "No row has a ring in it". A ring can form.
- Why: a young that sleeps, eats, drinks or walks for a need asks for no side, so `CalfFollow` returns at line 100 before `isYoungBeside`, and its old `side` stays set. `find()` (299-321) puts a newly loaded object into `companion` (313) and does not end that old side. `besideOf()` (400) then gives a link that no ring test has seen.
- How it fails, with the young of the acceptance scene (0.10 and 0.12 have each other, 0.30 has 0.12):
  1. 0.12 walks beside 0.10. Night: both lie down. The side of 0.12 stays set.
  2. The chunk of 0.10 unloads and loads again while 0.12 stays loaded (a chunk border between them; a trip through a portal and back does the same).
  3. In its first tick 0.10 runs `CalfFollow` before `Rest`. 0.12 counts as beside nobody now, so 0.10 takes a side of 0.12, unless 0.10 is the nearer one to the adult (`leadsPair`). Then it sleeps, and its side stays set too.
  4. Within 20 ticks the check of 0.12 finds the new 0.10. Now each is beside the other, for the whole night.
  5. When 0.30 asks for its side before one of the two asks again (in the morning, or in its own first tick after a later load), the loop never ends.
- I ran steps 1 to 5 in a small model of the four methods (`scratchpad/r25/Ring.java`: "30: endless loop"), not in the game. It is seldom, but it hangs the whole server.
- Proposal: in `find()`, before line 313: `if (other != this.companion) { leaveSide(); }`. Also end the side when the young is not free to follow (`CalfFollow` line 100 and at the stop of a run): today the old side of a sleeping or eating young also keeps that side taken for a third one (`isSideTaken`, 510). A limit on the loop is a cheap second guard. Test: 0.12 beside 0.10, 0.12 asleep, 0.10 saved, `setRemoved(UNLOADED_TO_CHUNK)` and loaded again, then 0.30 calls `takesSide`.

### 2. MUST FIX (the limit may need a ruling): a young loses its mother because of its companion

- Line of the task: "two calves of one mother walk side by side at her side"; "while the young is within 16 blocks of the adult that it follows".
- The walk at the side ends at 16 blocks from the adult (`CalfFollow` 115, 280; `Companion` 493). The follow rule gives the adult up at the same 16 blocks (`CalfFollow` 200-207, 275). So nothing takes over: when the side walk ends, the adult is out of reach, or it is less than 2 blocks inside the limit and walks faster than the calf.
- No line asks whether the companion goes with that adult. `takesSide` (419-442) looks only at distance and room.
- How it fails:
  - **The companion stands.** It lies down tired by day, or it sees no adult that it can follow. The other calf is at its side, so `isAwayFromSide()` is false and it does not start to walk. The mother walks off. At 16 blocks both calves are left behind; before this task the fresh one followed her.
  - **The link points one way, to a young of another herd.** The pick asks for no family and no herd before the growth gap, so this is a normal case. The calf goes along with the other herd. Past 16 blocks from its mother, `nearestAdultInSight` (207) gives the other herd's adult and `HerdYoung.take` (192) makes it the calf's adult. It belongs to the other herd until its mother comes within 16 blocks again.
- F2.1 holds the opposite rule by a test (`aHatchlingDoesNotLoseAParentThatWalksFaster`), but with one calf only.
- Proposal: no side while the companion is down (`HerdNeeds.isDown`), and end the side walk well before the follow limit (for example at 12 blocks, back at 10; my guess, the plan has no value), so that the calf turns back to its adult in time. Two GameTests: the companion sleeps by day and the mother walks 25 blocks; the companion follows another adult away.

### 3. MUST FIX (small): the one that starts its rest second does not go to where the first one goes

- Line of the task: "the one that starts second walks to where the first one goes (BD-20 part C, `restDest`)".
- `startRestWalk` (681): when the first one is on its way to this young, the young lies down where it is. It does not compare its own place with the place to which the first one goes. The first one took that place from where the second stood at that time, and it chooses again only when the companion starts a rest walk of its own (727), not when it lies down somewhere else.
- How it fails: the second one is not ready to sleep yet and moves on (an empty bar sends it to food or water, it flees). It lies down within the 200 ticks, some blocks away. The first one lies down at the old place. They sleep apart for the whole night. With a one-way link the same comes when the companion rests later: a companion that lies down does not come back to it. When both start in the same tick, which is the normal case, all is right.
- Proposal: in 727 also `|| HerdNeeds.isDown(other)`; and when it arrives and the companion is not beside the place and not down, choose once more inside the same 200 ticks.

### 4. MUST FIX before the task closes: the hook lines of the task are not in this tree

- The task text gives this task the lines of Tasks 23, 24 and 26 in `Dinosaur.java`, `RoundTripCases.java` and `DinosaurFieldsTest.java`. `tree1` has none. The report says that they wait for the other tasks.
- `t25/dino_patch2.py` applies to `tree1` without a conflict (tried on a copy). `26`: `returnToHerd`, `restoreFrom`, three `note(...)` cases, the rows. The `onRemoval` part exists already (`Dinosaur.java` 3514).
- Missing in any script: the stop rule of the look behaviour (`Dinosaur.java` 2746), the rows of `NewcomerLook` in `DinosaurFieldsTest`, and the line of Task 23 in `isStandingOnPurpose()`.

### 5. NOTE: "on the side nearer to the adult" holds only from 1 block of difference, and no test holds it

- `chooseSide` (465-483). The margin is right for a young that has a side (the rule on hysteresis), and the report names it. But a young with no side yet also takes the side nearer to itself when the difference is below 1 block. There the task's rule can hold as written.
- No test fails when the sides are swapped: in both walk tests the mother walks straight ahead of the calves.

### 6. NOTE: tests of other tasks now have companions in them

- Every scene with two young of one species links them within 200 ticks. `twoCalvesOfOneParentPart`, the scenes of `LabHatchlingGameTests` with several young and those of `HerdYoungGameTests` need a run on the final tree. The section "Runs" of the report is empty.
- The broken copy: the pick order, the dead companion, the 8 entries and the rest walk each break a named test by their logic. For `takesSide` = false I cannot say it from the code: two calves that both follow the mother could also end side by side. The run of `tree1m` must show both walk tests red.

### 7. NOTE: a bar that runs empty during the walk to the rest waits

- `mayWalkToWater`, `mayWalkToFood` (`Dinosaur.java` 2765-2772) refuse while `walksToRest()` holds. A young whose bar reaches 0 during that walk goes to food or water only at the end of the 200 ticks. The report's "one with an empty bar still eats or drinks first" is true only when the bar was empty before. At most 10 seconds.

## Checked, no finding

- **Saved data.** An old save with no key gives no link. A broken value reads as none. Both keys change only in `set`, straight in the container, so a save at any time is right. `load` drops the old object and side. The time apart is game time and counts on while either is not loaded.
- **A companion that is gone.** Dead or discarded while the young is loaded: the link ends within 20 ticks, also when the body is removed between two checks. Dead while the young was not loaded, never loaded again, or in another dimension: `getEntity` finds nothing, the time apart runs, and the link ends after `companion.apart_ticks` (24,000 ticks). A young that changes the dimension keeps its link through `restoreFrom` and ends it the same way. While the young ticks, no removed animal is held longer than one check.
- **End by growth.** Either one past 0.5, also when it grew while it was not loaded. 0.5 itself is young.
- **Cost of the pick.** At most 8 entries per 200 ticks for each young with no link, no entity query; the list is sorted by distance (read in `NearbyLivingEntitySensor`), so the break at the radius is right. With many animals the price stays and the time grows: with 50 animals within 16 blocks 7 picks (1,400 ticks), with 100 13 picks (2,600 ticks). BD-20 part A wants it so. A link costs one distance and two growth tests per 20 ticks. Nothing grows with the square of the herd.
- **No chunk load.** `canReach` goes through `BodyFit.reachY`, which tests `isColumnLoaded`.
- **Walk.** Left and right, the lead ahead, the hard minimum + 0.5 and the 200 ticks are right. The library's `FollowParent.stop` takes away only its own walk target, so it leaves the rest walk alone. An animal that sits is held by `HerdMoveControl.lyingDown`, so a walk that is not over does not push it. The stroll and `CalfFollow` write no target during the rest walk.
- **Tests.** All seven tests that the task names are there under their names, and four more. The reload test fails without `load` and without the save. No test was removed or weakened.
- **Files.** Only the listed files, plus `GameTestInit` and generated JSON for the run (Task 27 owns them). `t25/store` equals the store of the worktree. No new package pair.

## Re-review (`t25/tree3` against `tree1`, changed lines only)

All four MUST FIX are closed in the code. No new MUST FIX. The runs of `tree3` and `tree3m` (t25c, t25p) had no result yet, so no game proof of the final tree is judged here. `CompanionTest` passes on the builder's classes (`out3`).

1. **Endless loop: closed.** `find()` ends the side when the object changes, a young that eats or sleeps keeps no side, and `leadsBack` ends after 8 steps and then counts as a ring. The unit test holds a ring of three with a fourth young outside it.
2. **The mother comes first: closed, as ruled.** The side starts within 10 blocks of the adult and ends at 12. No side beside a companion that lies, sits or gets up, or that follows neither the same adult nor one of its herd. In the broken copy `tree2m` both new tests are red (34 blocks from the mother; 6.08 blocks from the own mother).
3. **The second one goes to the place of the first one: closed.** The first one also goes after a companion that moved, at most 3 times inside the same 200 ticks. Red in `tree2m` (7.58 blocks apart).
4. **Hooks: closed but for Task 23**, which is not built; script and report say so. I ran `hooks.py` on a copy of `tree3`: the three files come out as in `treeAll`, and they hold the same lines as `t24/tree5` and `t26/run6`.
- The notes are closed too: the nearer side with no margin at the first choice, with a unit test and a GameTest; an empty bar ends the walk to the rest.

**The changed scenes: none makes a test weaker.**

- `threeYoung...`: stronger. In `tree1` the loaded young had new ids, so nobody found its companion again, and the test passed all the same (I missed that). Now they keep their ids, and the test asks that no time apart runs.
- `twoYoungOfOneCompanion...`: the same measure (80 % of 400 ticks). The last calf starts 9.5 blocks behind the mother, not 12, because the ruling lets it follow the mother first when it is more than 10 away. What no scene shows any more: a young from farther away needs longer to come to the side. `tree2` had 254 of 400 ticks with the old start. That the start is the whole reason is likely, not proven, until t25c is green.
- `atNight...`: the check "does not follow the mother" begins for each calf when it starts its walk to the rest or sits down, which is the time that the task names. A calf that goes on after its mother still fails, by the 300 ticks and by the distance. `tree2n`, the copy with no walk before the sleep, is red (7.0 blocks apart).
- `aCalfWalksToTheSide...`, `aCompanionThatLoadsAgain...`: new since `tree1`. Both failed in `tree2` and in `tree2m` for the same faults of the scene, so only t25c (green) and t25p (red) prove them.

**NOTE (one line each):** `theCalfThatRestsSecondGoesToThePlaceOfTheFirstOne` and `aCompanionThatLoadsAgainIsAtNoOldSide` walk with a path and do not arm `ChunkLoadWatch.guard(helper)`. "Global constraints", point "No chunk load", asks for it in each GameTest of travel. Both have an environment of their own already.

**NOTE:** the report's "Runs" still has the mark `RUNS2`, and its STATUS names `tree2`.

## Short look at `t25/tree5` (scene changes against the trace `fast/t25q/log1`)

`Companion.java` and `CalfFollow.java` are the same as in `tree3`. Both reasons of the builder hold in the log, and in both cases only the scene was wrong, not the rule. No run of `tree5` or of its broken copy had a result when I looked.

- **`aCalfWalksToTheSide...`: true.** The companion goes from 4.60 to 2.87 blocks from the mother (still 3.08 at tick 40, there at tick 50) and then stands with yaw -181, so it faces north and its sides are west and east. By my sum from the logged places the west side is 3.5 blocks from the mother and the east side 3.6. The calf went to the west side, the nearer one: the rule chose right, but the test asked for "north". In `tree5` the companion stands 3.8 blocks away, below its start distance of 4, faces east and stays: north is 1.8 blocks from the mother, south 5.8. That asks for the plan's line "on the side nearer to the adult", and clearer than before.
- **`twoYoungOfOneCompanion...`: true.** The third calf is 12.00 behind at tick 0, passes 10 between 150 and 160, has no side at 180 and has one at 190. That fits a follow run of 60 ticks, which looks for a side only at its end. The last tick out of line is 345 and 254 ticks count, so it is in line without a break from 346 to the end. The ruling (a side only within 10 blocks) makes the way longer; nothing flickers. In `tree5` it starts 9.5 behind and the measure is the same (80 % of 400 ticks), so the test still asks for one young on each side of the companion. No scene shows the slow way from beyond 10 blocks (about 17 s here). That is a result of the ruling, not a fault.
- **`ChunkLoadWatch`: closed.** Both tests arm it after the set-up and before the first step.
