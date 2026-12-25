# Review of Task 21 (journeys)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t21/w2` (it compiles), copied to `/tmp/claude-0/s/710832795560/scratchpad/r21/w2`. Compared with `HEAD` (a231f6c9). At 05:35 UTC the worktree differed from w2 in Task 21's code only by `HerdLeading.wayOut`, `bankAhead`, `leavesWaterAlone` and one `stopIf` in `Dinosaur`; every finding below is still in the worktree.

Run by me: `JourneyPolicyTest`, `HerdNeedsTest`, `JourneyStateTest`, `YoungGuardTest`, `DinoGroupTest` (127 of 127 pass), and one small program on the compiled classes (`/tmp/claude-0/s/710832795560/scratchpad/r21/prog`). No GameTest. The runs t21a (w1), t21b (w2) and t21d (w2 with trace lines) are the builder's; I read their logs. t21b: one required test fails (the pack at the edge). Its green for the three bands is false: see finding 2.

## Findings

### 1. MUST FIX: a journey that ends on the far bank stops the leader before the herd has room on land

`S/HerdLeading.java` 306 to 312 (`arriveOnLand`), 492 to 496 (`waitForHerd`), 523 to 524 (`goOn`); `S/JourneyState.java` `goOn` (sets `closesRanks` false).

Unmet line (lead, 2026-12-24): after a swim the leader walks on until the whole herd has room on land, at least 2 body lengths.

- `crossWater` keeps the rule, but `arriveOnLand` does not ask `isFarEnoughInland`. With water behind, any arrival (within 3 blocks of the target, no progress, no leg, a pack that found what it lacked) begins the wait where the leader stands. The last leg is at most 24 blocks long, so a last leg over a river nearly always ends too near the bank.
- The target 6 blocks from the bank, last slot measured from the bank (below 0 = in the river): herd of 5: 0.4, of 9: -2.4, of 12: -5.2, of 20: -13.6, of 24: -16.4. Those members have no place on land to go to, so the gather can run its 1,200 ticks and end as `GATHER_TIME_OVER`.
- Also when the wait was at the right place: if the journey ends there, `goOn` opens the ranks again (tight to open pitch over 270 ticks) while the leader stands and settles. The last slot is then at -2.2 (9 animals), -4.5 (12), -8.7 (20), -10.0 (24). The close-up then takes 400 ticks and logs members as late, and the late members go for a slot in the water.

Fix: with water behind and not far enough inland, the leader takes one more leg away from the water, and waits where it is only when there is no such leg. Keep `closesRanks` when the journey ends at the place of the gather. No test has a target near the far bank.

### 2. MUST FIX: the test of the three bands passes while its rule is broken

`G/JourneyGameTests.java`, `withNoDryWayAHerdOfThreeBandsSwimsBehindTheLeaderAndTheLeaderWalksOnOnlyWhenEveryBandAndYoungIsAcross`.

In t21b (log1, 05:36:48) the journey of this test ended `GATHER_TIME_OVER` after 2,013 ticks, 2.6 blocks from its target, with two members still behind the water. So the leader did not lead on. The test is green all the same; the same tree failed it in t21d.

Why: after GATHERING the test looks only at the place of the leader (`x > gatherX + 4`) and never at the phase. When the journey is over and the late animals have come across, any later stroll of the grazing leader of 4 blocks to the east ends the test. It depends on the direction of a random walk.

Fix: after GATHERING fail on `SETTLING` and `NONE`, and ask that the wait began near the river (an upper limit for `inland`, about 20). The goal must lie farther from the river than that: today the leader waits at the goal itself, so it cannot walk on 4 blocks on its journey. `whenTheRearBandIsHeld...` has no upper limit either, and it also waited at the goal (2.6 blocks from it).

### 3. MUST FIX: with an island between two waters, animals on the island count as across

`S/JourneyState.java` `isAcross` (`arc > (waterArc + landArc) / 2`) with `leaderSwims`, which keeps the first `waterArc` when the leader swims again before the gather.

Unmet line: the leader goes on only when every loaded member and every young is "on the far side".

Leader swims 20 to 30, island 30 to 40, swims 40 to 46: the middle is 33, so an animal that stands on the island at 35 or 39 is "across", with 6 blocks of deep water still before it. The leader walks on without it. This happens when the island is shorter than the room that the herd needs, which is when the leader does not gather on it.

`JourneyStateTest.aSecondSwimBeforeTheGatherCountsAsOneCrossing` passes only because of its numbers (island 30 to 33, second water 12 wide, tested at 31). Fix: measure against the last water (keep the start of the last swim for `isAcross`).

### 4. MUST FIX (narrow case): the search for a place inland can load a chunk

`S/LedgeSearch.java` 215 to 245 (`findPlaceInland`): `BodyFit.reachY` reads the blocks of the level itself (`BlockReads.touchesBlock`, `level.getBlockState`), with no test whether the chunk is loaded. The ledges come from a `PathNavigationRegion`, which loads nothing.

An animal that ticks has full chunks for 2 chunks round its own, so 32 blocks are sure. A ledge lies up to 12 blocks out, and 2 body lengths are 21.9 blocks (Brachiosaurus) or 21.6 (Tyrannosaurus): with the half width the reads go to 34.6 and 33.9 blocks. At the edge of the simulated land that is a chunk load on the server thread. The other species stay inside 32. Unmet line: "No chunk load". Found by reading and arithmetic, not run. Fix: stop at a place whose chunk is not loaded.

### 5. MUST FIX (one line, small effect): the limits stay when a journey ends with no leg

`S/LeaderJourney.java`, `LegSearch.open` sets `goal` to null and does not clear the limits. When `choose` then finds no point, `leave` sees `goal == null` and does not call `clearJourneyLimits`. Unmet line: the leader calls `clearJourneyLimits` "when the leg is done or given up, when the journey ends".

Effect: a later walk to a goal within 1 block of the old leg point has no swim and the low jump. Fix: `leave` always clears. No test can catch it: limits hold for one goal only, so `aLeaderThatLeavesARoamingLegForWaterFindsItsWayWithNoJourneyLimits` passes also when nothing is ever cleared.

### 6. NOTE: three places where the code does less than the text; each needs a ruling

- `JourneyState.followLate`: a late member within 4 blocks of its slot gives up after 100 ticks with no progress. The text: it "keeps walking to it before it takes a graze spot".
- `JourneyPolicy.hasArrived(NaN)`: a member whose slot lies behind the start of the trail counts as arrived wherever it stands. On a trip shorter than the herd (a walk to water 15 blocks away, a herd of 12) the rear rows are never late.
- `YoungGuard.look` leaves the leader out. A young whose parent is the leader gets another adult, and with no other adult in the herd nobody goes back. The text: "the parent if it is a loaded adult of the herd".

### 7. NOTE: one edit in `Dinosaur` that the task does not name

`ClimbOutOfWater` has a new start condition (`!HerdLeading.swimsWithHerd`). It holds on urgent trips and for late members too, not only on a roaming leg. It is one half of cause B below.

## The known failures: my view of the cause (not counted as new)

**Three bands with no dry way: two faults in the code (and the test can pass with them, finding 2).**

- **A. The leader does not stop for late bands. Still in the worktree.** `HerdLeading.herdDepth` takes the lowest `targetArcOf`. For a later band `TravelOrder.layBand` lays the rows behind the real place of its lead animal, so a band that is still before the river makes the herd "deeper" by just as much as the leader walks on. `isFarEnoughInland` can then never be true. On the classes, three bands of three with two bands before the water: inland 20, depth 37.8; inland 60, depth 77.8; inland 140, depth 157.8. With the bands at their slots it stops at 16. The run t21d shows the same: the leader is 9, 14 and 23 blocks inland at ticks 600, 700 and 800 while five animals are still before or in the river, and it waits only at the end of the track. On a real journey it walks on without them, which the plan forbids. Fix: the length of the closed column, without the real places (`TravelOrder.refresh` has it as `column`; one read for Task 19).
- **B. A follower in the river gets no way out.** Only a path starts the climb (`BodyOperations.climbOnPath`). While the leader stands (`leaderStands` counts GATHERING and SETTLING) `TravelFollow` asks for no path, and `swimsWithHerd` stops `ClimbOutOfWater` for 600 ticks. In t21d five of the eight followers leave the water about 600 to 650 ticks after they went in, so 1,200 ticks are not enough. The worktree has a fix in work (`wayOut`); I did not review it.

**The tests that began too early** (the fed pack 1.1e7 blocks off, the pack at the edge on tick 0, the hunt roam on tick 42): the first two began before the first tick of the leader gave the herd its area (centre 0, 0); the third asked for the wish to hunt before the brain had it. The new checks in `Scene.join` and the new wait are the right cure.

**The three refusal tests:** in t21a the journeys ran to their end in the normal time (ARRIVED, 556 ticks), so the leader was never held back: the crowd took no places in the tick of the leader. The crowd of w2 asks for the next tick, and all three pass in t21b.

**The pack at the edge still fails in w2** ("does not look on tick 47", the second look). Not proven: I think that the follower takes the lead while the leader stands in land that is being unloaded. Log `GroupManager.isLeader` and whether the leader is still in the level.

## Lines of the task that I checked

- One state: `Phase` with its 7 values; the journey methods of `DinoGroup` pass on. Built.
- Night: `afterSunset` 12,000 to 24,000 for diurnal species only; `restHours` unchanged. Built.
- Need detours: all seven places ask their own need; the rule for no herd, follower, leader, urgent and dragged leader. The need is set at the start of an urgent trip and when a drag takes a walk over; feeder (one block beside), item, carcass, prey and hunt roam read right. Built.
- Packs: two looks 40 ticks apart, not loaded is not missing, normal interval after each check, early end every 20 ticks and the whole check at each leg, hunt roam closed on a journey and while one is due, an attack target ends the journey. Built.
- Close-up: 100 to 400 ticks, 1.0 block, the log with the count, late members before a graze spot. Built, but for finding 6.
- Young at a fence: jump limit from members and young, one method for both readers; groups of 16 blocks, parent first, within 4 blocks; the jump is measured from its launch. Built, but for finding 6.
- Lone parent: limits on strolls only, the way back, needs first, ends with another adult. Built. It keeps no list of its own, because the bond of Task 31 lasts; that is the same rule.
- Limits: set before the ask, cleared for a need, a pause, an arrival, a cancel. Built, but for finding 5.
- Deep water: dry first with "must reach", next headings, then the first one with swimming; a pending leg counts no end. Built. Gather: findings 1 and 3, causes A and B.
- Walk on from the edge: 2, 1.5, 1 body length, else the ledge; the ledge kept for each goal; one search for the set. Built, but for finding 4.
- Hook: `spacingWidth()` is the movement box width.
- Tests: all 17 unit tests and all 32 GameTests of the list exist, and each GameTest is registered and has an entry. `aRoamingJourneyStartsOnlyInTheDayWithThreeQuartersStamina` keeps its name and its stamina lines; `restHoursAreTheSpeciesSleepWindow` is as it was. `ClimbOutGameTests` is changed for the throttle of Task 14, with no check dropped.
- No line in the archunit store, no new package pair found by reading the imports.

# Re-review

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t21/w6`, compared with w2; changed lines only. No GameTest by me. I read the builder's logs (t21g on w5: 65 of 65, and no `GATHER_TIME_OVER` in the three-bands test any more) and ran one small program on the compiled classes of w5 (`/tmp/claude-0/s/710832795560/scratchpad/r21/prog2`).

## Closed

- **Finding 1.** Every arrival through `arriveOnLand` now walks on (`makeRoom`) and ends at the place of the gather with the ranks closed. One arrival does not go through it: see "Open".
- **Finding 2.** The three-bands test fails on SETTLING and NONE from the gather on, and the wait must begin 14 to 20 blocks from the river. The rear-band test has the same limits.
- **Finding 3.** `leaderSwims` begins anew behind an island; the unit test now has the numbers that failed.
- **Finding 4.** `LedgeSearch.isLoaded` before each piece of the way.
- **Finding 5.** `LegSearch.leave` always clears the limits.
- **Cause A.** `columnBlocks` holds no real place of a late band. With later bands held before or in the river the leader now stops: 9 animals in threes at 18 blocks inland, 36 Gallimimus at 43 to 52, 18 Triceratops at 42 to 46. A band in the river counts as single file there, so a large herd waits somewhat farther inland than it needs; it is bounded.
- **Cause B.** `wayOut`, `leaveWater`, `leavesWaterAlone` and the `stopIf` of `ClimbOutOfWater`: a swimmer near the bank asks at once, also while the leader stands, and only one asker has the animal at a time. A swimmer whose asks all fail goes to another bank after 600 ticks, with a test.
- **Ruling b.** `hasArrived` with the head of the trail, and the way to the start of the trail. Built.
- **Ruling c.** The nearest other adult; with none, `tickLeader` after the journey, and `LeaderJourney` starts nothing until then. Built.
- **Ruling a.** No give-up by time. Built, with two ends of the way that the ruling does not name: see the note.

## Open

### R1. MUST FIX (one word): a pack that finds a carcass at a new leg still ends its journey at the river

`S/HerdLeading.java`, `roam`, the whole check at each new leg ("with its look for a carcass"): it calls `arrive`, not `arriveOnLand`. When the leg of the leader ends on the far bank before the pack has room, and only a carcass is in reach, the journey ends there with no gather: members can still be in the river or before it, and the last slots can lie in the water. The look every 20 ticks (`endsPackJourney`) has the rule, but it does not see carcasses. This line was already so in w2; I missed it in the first review. Fix: `arriveOnLand`.

### R2. NOTE: ruling a has two exceptions in the code

`HerdLeading.followLate`: a late member that leaves for food or water is late no more, so it then takes a graze spot without going to its slot; and one that stays on the last rung of the stuck ladder for 60 ticks gives up. The report names both. The second is needed when no way leads there. The first needs the controller's yes.

### R3. NOTE: the report in the ledger is old

`task-21-report.md` is still the version of 05:11 ("in work", all tests in one class). The newer text is `/tmp/claude-0/s/710832795560/scratchpad/t21/report_full.md`.

# Re-review (w14)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t21/w14`, compared with w9; changed lines, and the two paths that the controller asked about. No GameTest by me. One small program on the compiled classes of the builder's run t21p1: `/tmp/claude-0/s/710832795560/scratchpad/r21/prog3/T21Column3.java`. Of the queued runs I saw only t21p1 (6 of 6 green) and the fault tree t21nJ (the narrow-bank scene is red, as it must be).

## Closed

- **R1** (carcass at a new leg): `roam` calls `arriveOnLand`.
- **R2** (ruling a): a late member that eats or drinks stays late (`followLate`). The exception for the last rung stays, as agreed.
- **Rear band:** `columnBlocks` lays the whole herd again as it will stand, by the ground there. At the end each band has its own slots (`AtTheirSlots`), and the ranks stay closed when the trail has a swim (`arrive`).
- **Without end: no.** The walk inland is bounded by the herd in single file. Program, blocks inland with a river of 6: 9 Gallimimus in threes 17 in the open and 24 in single file; 20: 23 and 55; 36: 43 and 99; 18 Triceratops: 39 and 77. The same with the later bands late. At the end of a journey `makeRoom` asks dry legs only and else waits where it is.

## Open

### W1. MUST FIX: in the middle of a journey the leader swims the next water before the herd is across the first

`S/HerdLeading.java:269` (`roam`) and `S/LeaderJourney.java:389` (`LegSearch.choose`). While water is behind and the room is not enough, `crossWater` lets the leader go on, and `roam` opens an ordinary leg. When no heading is dry, `choose` takes the first one again with swimming, and the leader enters the next water. `leaderSwims` then starts the count anew. The swimming leg of the first river can also lead over a short strip into the second one. So on land between two waters that is shorter than the herd needs, the leader never waits there, and over several such strips it waits only behind the last one. The brief (line 72) wants the gather after the water, and the lead's rule is that the leader then waits.

It was so in w9 too, but w14 makes it more likely: in a wood 20 Gallimimus need 55 blocks instead of 23, so a strip of 30 blocks where the herd fits in rows no longer stops the leader once the ground is narrow. Found by reading; no scene has two waters. `JourneyStateTest.anAnimalOnAnIslandIsNotAcross` holds "an island: it swims on" for a strip too short for the herd, so the controller must say which rule wins.

Fix idea: with water behind, ask dry legs only, also when the leader lands on a swimming leg; with no dry leg call `waitForHerd` there. After the gather it may swim on.

### W2. MUST FIX: on a bank with no room the herd goes back into the river when the journey ends

`S/TravelFollow.java:446` (`closeUp`) and `S/HerdLeading.java:698` (`hasArrived`). The wait itself is right: members ahead of their slot stand, and the gather completes. Then the phase is SETTLING, and `closeUp` steers each member that is more than 1 block from its slot straight to it, also back along the trail. It does not ask whether the member has arrived. Within 3 blocks of the water `setSwimAllowed` is true, so the member walks into the river; there `leaveWater` turns it round, and it starts again.

- A slot in the water: `hasArrived` is true on the bank, but the member is steered in all the same, for up to 400 ticks.
- A slot on the near bank: `hasArrived` does not know this case. On the far bank the member never counts as arrived, so it stays late after the 400 ticks and gets no graze spot, until the next journey or the last rung of the stuck ladder.

Program, leader 6 blocks inland: 9 animals, river of 6: 2 slots in the water and 3 on the near bank; 20 animals, river of 12: 4 and 12. The slots and the two conditions come from the program, the walk into the water from reading the steering; I ran no game.

Fix idea: a slot at or before the last swim of the trail counts as reached when the member is out of the water on the leader's side; and `closeUp` returns `false` for a member that has arrived, so it stands. A scene with a wall some blocks behind the bank would hold it.

### W3. The fed raptor pack: a path in the code (no fault of the pack check)

`DinoNeedsUtils.tickThirst` sets `IS_THIRSTY` at each thirst time, whatever the bar says. `SetWalkTargetToWaterSource` asks only for that signal and a known pool, and `HerdNeeds.mayLeaveFor` is always true outside a journey. When the pool lies outside the herd area, `HerdLeading.graze` (line 930) starts an URGENT trip with need WATER. The area of 3 raptors has a radius of 9.6 blocks and the pool is 8 blocks from the middle of the scene, so it is outside once the centre has moved about 2 blocks. The pack check A15 takes no part, which fits "water: true, food: true". The old message did not name the kind of the journey, so this is not proven; the new one does.

In w14 the scene is safe from it: `fill` clears the signal each tick, after the brain and before the next one (the thirst tick runs after the brain in `Dinosaur.tick`, the GameTest tick after the level tick). In play it stays: a raptor leader with an almost full bar takes the pack along to a pool outside its area at each thirst time. That is the rule for urgent trips (brief, lines 56 and 67), so it is no finding.

A second path fits less: after a drink the leader backs away with no walk of its own, and outside the area plus 2 blocks that counts as a drag. But the end of the drink clears the known water.

### W4. NOTE: the report is behind the code

`task-21-report.md`: line 25 and difference 4 (line 286) still say that a late member that leaves for a need is late no more; "`column` in `TravelOrder.refresh`" is now `settledRows`; "Runs" and "Open" speak of w5 to w10.

# Re-review (w15)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t21/w15`, compared with w14; changed lines of Task 21, and its lines in `TravelFollow`. I started no game, and none of the runs t21nL, nM, r1, r2, s1, s2 had a result at 07:45 UTC. One small program on the compiled classes of w15: `/tmp/claude-0/s/710832795560/scratchpad/r21/prog4/T21Gather.java`.

## Closed

- **W1, the leader's part.** With water behind it, it opens dry legs only (`openLeg`, `LegSearch.isDryOnly`), also right after a swimming leg brought it on land (`crossWater`). With no dry leg it makes what room there is and waits. The halving ends: a leg under 2 blocks is not asked, and one with no progress ends the walk. `goOn` clears the state, so it may swim after the gather. The herd's part is open, see X1.
- **W2, the end of the journey.** In SETTLING, and for a late member, a slot in or behind the last water gives a place one body length up the far bank (`shoreFor`), and `hasArrived` asks only that the member is out of the water on that side. Nobody is steered back, and a member on the near bank comes across.
- **W4.** The report is up to the code.

## Open

### X1. MUST FIX (one condition): on land that is too short, the rear of the herd does not cross while the leader waits

`S/TravelFollow.java:204`: `shoreFor` is asked only when `closesUp` is true, that is in SETTLING or for a late member. While the leader waits the phase is GATHERING. A member whose slot lies on the near bank then stands at that slot (`walkToSlot`, speed 0) and never enters the water, so `lookForHerd` always finds it behind. After 1,200 ticks the journey ends with `GATHER_TIME_OVER` on that land. So in just the case of the ruling the leader does not swim on, and at a bank with no room the herd stands divided for a minute.

My review of w14 said that "the gather completes" there. That was wrong: I looked only at the members that were across already.

Program, river of 6, not across after 1,200 ticks:

| Animals | Leader waits, blocks inland | w15 | with `shoreFor` also in GATHERING |
| --- | --- | --- | --- |
| 5 | 5.5 | 1 of 4 | 0 |
| 9 in threes | 5 | 5 of 8 | 0 |
| 20 | 12 | 8 of 19 | 0 |
| 36 | 20 | 18 of 35 | 0 |
| 20, enough room | 24 | 0 of 19 | 0 |

It is a model along one line with the real layout, slots and `follow`; a swimmer goes to the bank, as in `leaveWater`. By it I expect `onABankWithNoRoomNobodyGoesBackIntoTheWaterWhenTheJourneyEnds` to be red: it wants all nine across in the first tick of SETTLING. `onTheLandBetweenTwoWaters...` has five animals, just at the limit, so it can be green and not show the fault; a herd of nine there would show it.

Fix: ask `shoreFor` also while the phase is GATHERING. With enough room it gives NaN, so nothing else changes.

### X2. NOTE: trace lines of Task 19 in the tree

w15 holds the `TEMP` lines of tree L (`TravelFollow` 193, `HerdMoveControl` 661 and 703, `BodyGuard` 222 and 419). The worktree has none in these three files; take care that a copy of w15 does not bring them in.

# Re-review (w16)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t21/w16`, compared with w15; changed lines of Task 21 only. I started no game, and none of the runs t21u1 to u3, nN and v had a result at 07:59 UTC. Two small programs on the classes of w16: `/tmp/claude-0/s/710832795560/scratchpad/r21/prog5/T21Held.java` and `prog6/T21Gather.java`.

## Closed

- **X1.** `JourneyState.goesAshore` is true while GATHERING, at the end and for a late member, and `TravelFollow` asks it. The model of w15 with this rule: 0 animals not across in all ten cases (5 to 36 animals), before up to 16 of 19. The scene with two waters has nine animals in threes now.
- **X2.** No `TEMP` line in the main sources of w16.

## The held leader

- **Blocked for good, and it stands: the journey ends.** `placeTick` stays at the first walk end of a place, and 600 ticks later the next end counts, whoever holds the leader. Program, a walk end every 100 ticks: it ends after 7 walks, also when the body rocks by 0.3 blocks. A leg with no way at all ends the journey at once, as before. The hold is read freshly: the guard clears it in each tick in which the animal does not want to walk.
- **No search in each tick (by reading).** `PathAsk` takes no path that is already at its end, so a taken leg is always a walk. For a body that stands, vanilla ends it 100 ticks after `moveTo`, or earlier by the time limit for one node; that limit starts again after it struck. So there is a new leg some 6 to 10 times in the 600 ticks. Each costs 1 search with a dry way, and at most 6 with none. The dearest case is a held leader that makes room on short land (`makeRoom` halves the leg, 5 headings each): some 25 searches after each walk end, one per tick, then a walk again.

## Open

### Y1. NOTE: the 600 ticks begin again with each shift of half a block

`S/JourneyState.java:466` (`pathEnded`): an end 0.5 blocks or more from the noted place is a new place, with a new clock. That is right for a leader that gets on, but it also holds for one that is pushed aside or back. Program: a leader held for good whose walk ends change between two places 0.6 apart never ends its journey (200,000 ticks), also when it changes only every 500 ticks. In w15 the second case ended at the second walk; only a shift at every end went on there too. I know of no trace that shows such a shift: the guard stops the body, and the stuck ladder does not climb while an animal holds it. So this is no must-fix. If a run shows a held leader with no end, start the clock again only when the leader is nearer to the target of the journey than at the noted place.

# Re-review (w17)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t21/w17`, compared with w16; only the four points asked. I started no game. Small programs on the compiled classes of w17: `/tmp/claude-0/s/710832795560/scratchpad/r21/prog7` to `prog10`. Runs read at 08:36 UTC: t21w1 green (8 of 8), t21nO1 red, t21nO2 green (2 of 2); the others had no result.

## Point 1, `JourneyPolicy.leadsOutOfArea`: closed

- **The case is the one of the log.** `fast/asm3n/log1`, tick 4552: trip to (51.5, 65.5) and centre (56, 57) in the coordinates of the test, which is 9.618 blocks; the radius of 3 Velociraptors is 9.605. The unit test has the same four numbers. No pool and no pig of the scene is there, and the leader stood 6.9 blocks away, inside the 3 to 8 blocks of a graze move. That it was a graze move is still read from the numbers, not from a trace.
- **The rate fits.** Program, 1.2 million graze moves of 3 Velociraptors: the old rule took 1.7 % for a trip, the new one none. With a graze move every 400 to 800 ticks that is about one red run in six for the 6,000 ticks of the scene.
- **No need walk is missed.** Only a goal in the very block column of the leader's reserved spot is left out. Water cannot be there (a graze spot is dry). A feeder place or a food item can, and then the leader still walks there and eats; only the trip of the herd does not start, and the area follows it after 100 ticks outside.

## Point 2, `shoreArc` and the 0.9 blocks

- **No herd loses a place that it needs.** The leader makes room for one block behind the last slot, so with enough land no slot is nearer than 1.0. Program, 5 species, whole and half size, 3 to 20 animals, open and narrow ground (60 cases): 0 slots lost, also during the wait.
- **On land that is too short** the 0.9 blocks cost at most one row. Average over 160 banks: Velociraptor 0.36 of 3.3 places, Gallimimus 0.30 of 3.1, Brachiosaurus 0.13 of 0.75. So small animals do not lose more of their places than large ones.

### Z1. MUST FIX (one line, rare): after a drag the noted shore can be the wrong one

`S/JourneyState.java`, `turnIntoDrag`: it does not clear `shoreArc`, and `crossWater` runs only on a roaming journey. A roaming herd crosses a river, the player puts a lead on its leader and leads it through a second water. `shoreArc` still names the first bank, so `HerdLeading.shoreBehind` says for a slot in or behind the second water that it has a place, and `closeUp` sends members into it: the fault W2 again. Program: for a slot at 47 in a water from 45 to 50, w17 gives "has a place", w16 gave the bank at 51. Fix: set `shoreArc` to NaN there; the marks of the trail then tell it, as on every urgent trip.

## Point 3, `onABankWithNoRoom...`

- **The bound does not hide W2.** With that fault every follower with a slot in or behind the water is late or goes in. By the program that is 7 or 8 of the 8.
- **The check in every tick stands.** From the first tick of SETTLING until 200 ticks after the end, for all nine: x over 29 and not in water. An animal on the edge at 29.6 to 30 passes, which is right.

### Z2. MUST FIX: the animal in the water is not explained by the 0.9 blocks, so the scene can still go red

The red of t21nO1 is no proof of the new rule. The animal in the water (x 29.56, tick 1430) was 13.49 blocks from its slot. The strip is 22 blocks wide with the trail in its middle, so that slot lay at x 20 or less, on the near bank, not at the edge. For such a member w17 does the same as nO: program over 1,200 places of the trail and the leader, the goal differs by 0.00 blocks. The two trees judge a slot differently in 4 % of the cases, and the scene was red for an animal in the water in 2 of 4 runs on the older code (t21u3, asm3n) and in 1 of 2 on nO. So another cause makes most of the reds, and one green run of w17 (t21w1) does not exclude it.

What I see in the code, not proven:
- All members with no place get the same goal: `shoreArc` plus one body length, at most the leader's place. On this bank that is the leader itself, and by the program 5 of the 7 have lane 0 (single file). So they press toward one point, and the last ones stand on the edge.
- `TravelFollow.tick` allows swimming within 3 blocks behind the water also for a member that is out of it, so the steering and a side step may take it over the edge again.

Next step: one run with a trace of that animal over its last 100 ticks (heading, side step, push). Likely fix: no swimming for a member that is out of the water on the leader's side and has no place there, and an own lane along the bank for each.

### Z3. NOTE: two late animals are one more than the bank explains

By the program one follower has a place on this bank in 87 % of the cases and none in the others; the report says two. The one late member of t21u2 fits a bound of 1. With 2, a fault that hits only the two slots in the water passes the count, and only the check in each tick can catch it.

## Point 4, Y1 in its final form

Closed: the time starts again only when the held leader is 0.5 blocks nearer to its target, so one that is pushed to and fro ends its journey after 600 ticks.

### Z4. NOTE: one short hold can now end a journey that gets on

`S/JourneyState.java`, `pathEnded`: when the leader was held in any one tick since the last walk end, only `goesOnAfterHold` counts, and a new place counts no more. `heldSince` and `heldDistance` stay from the first hold, also when the leader walked free in between. Program: held at tick 1,000, 100 blocks from the target; free on a detour, with walk ends at 96, 103 and 110 blocks; touched once before the end at tick 1,750, at 112 blocks: the journey ends. In w16 it went on. It needs a detour of more than 600 ticks, so it is rare, and the herd only grazes earlier. Fix: forget `heldDistance` at a walk end at a new place with no hold since the last one.

# Re-review (w18)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t21/w18`, compared with w17; only the four points asked. The single-file rules in `TravelFollow` and `TravelOrder` that changed too (`Turn`, `waitsInFile`) are Task 19's and not judged here. I started no game. Runs read at 08:51 UTC: t21x1 green (2 of 2), t21y1 green (8 of 8); x2 to x5, y2 and yall had no result. `JourneyStateTest` (24) and `JourneyPolicyTest` (60) are green when I run them on the classes of w18; on the classes of w17 the three new tests of `JourneyStateTest` are red (one of them because its method does not exist there).

**No must-fix.** What is left open is the evidence: the bank scene was red in two of the three finished runs of w17 (t21w2 and the traced t21w17d1 red, t21w1 green), so two green runs of w18 are a good sign and not a proof. Read x2 to x5 before the commit.

## Z2: the cause is confirmed

The trace of t21w17d1 shows it: in 14 ticks the animal goes from x 30.6 to 29.45 at the edge of the bank, with no side step, no unstack, no hold and no path. Its slot is 9.8 to 15.4 blocks behind the landing point.

## Point 1, the closed water: it holds nobody that has to go in

`HerdLeading.mayEnterWater` is asked only in `TravelFollow.tick`, so it touches only a follower that steers on a journey or comes late.

- **Second water:** `shoreArc` is NaN from the first tick in which the leader swims. Then the marks of the trail open the water ahead, and after the landing every place before the new shore is open.
- **Need, fight, calf, guard of a young:** `TravelFollow` does not run for them, and `FollowFormation` sets the switch to false when it stops, as before w18. They walk on paths, and a path may swim. The mod has no flight to water and no panic behaviour, also not for an animal on fire.
- **Tiny island:** before the landing point the water stays open. On one beside or past it the steering stands, and the stuck member asks for a path; `TravelFollow.setLimits` still uses `maySwim`, so that path may swim.
- **Leader that falls back in:** on the way the new swim clears `shoreArc`. While it waits (GATHERING) nobody notes a swim, so the old shore stays. If it then climbs out on the near bank, its members on the far bank have only the path. Rare, and not worse than a delay.

### V1. NOTE: a deep stream one block wide is closed on the near bank too

`S/HerdLeading.java`, `hasWaterAhead`: "behind the water" is everything less than one block before `shoreArc`, and `shoreArc` is itself up to one block before the real landing. Program, 180 cases per width: with 1 block of water the last part of the near bank is closed in 81 % of the cases, with 2 blocks in 5 %, from 3 blocks on never. A follower then stands there until its stuck window (40 to 120 ticks) is over and it gets a path; that is read from the code, not run. `isOnLeadersSide` has the same line, so such a member can also count as arrived on the wrong side. Only water in which the animal swims counts, so it needs a trench of one block that is deep. Fix when somebody is at this code: keep the place where the leader went in as well, and use the middle, as `isAcross` does (32 % and 0 % in the same program).

## Point 2, a member with no slot that stands in the way: solved by the present rules

- A member that stands has speed 0, so `wantsToMove` is false, and a held mate asks it to step aside whatever the ranks are (`HerdSpacing.asksToMakeWay`). It does not go back afterwards, because its place is where it stands. The water is closed for the side step.
- Every 10 ticks a member with a slot looks for a mate with which the two ways together get shorter by a block (`TravelFollow.changeSlots`). A mate with no place that stands near the slot takes it over, and the other one stands. The sum gets less each time, so this ends.
- In single file nobody waits for it: its slot is behind it, so it does not count as going.
- One late member stays possible on a bank with no free side; the scene allows one (t21y1: 1 of 8).

### V2. NOTE: "when all are across" is not what the code asks

`S/HerdLeading.java`, `shoreFor`: the condition is "not GATHERING". When the gather ends by its time on a bank with no room, animals still come over, and each one stops at the edge where it climbs out, in the way of the next. The time of the close-up bounds it (400 ticks); after that those that are out count as arrived and take graze spots. Fix: keep the goal one body length up the bank while a member is still behind the water.

## Point 3, the line in `TravelFollow`

`control.setSwimAllowed(HerdLeading.mayEnterWater(animal, trail, arc));` is right, and it stands in the right place: before `leaveWater` and for each way of the follower. A swimmer or a wading animal keeps the old rule. It costs one group look-up per follower and tick; `group` is there already, so it could be passed in.

## Point 4, Z1 and Z4: closed

- **Z1:** `turnIntoDrag` clears `shoreArc`; from then on the marks tell the shore, as on each urgent trip.
- **Z4:** a walk end at a new place with no hold since the last one forgets the old hold. One that the others push to and fro is held between its walk ends, so Y1 stays closed (`aLeaderThatIsPushedToAndFroEndsItsJourneyToo` is green).
- **Z3:** the scene allows one late member.

# Re-review (w19)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t21/w19`, compared with w18; only V1. I started no game and read no run of w19. Program on the compiled classes of w19: `/tmp/claude-0/s/710832795560/scratchpad/r21/prog14/T21Side.java`. `JourneyStateTest`: 25 green, run by me on these classes. Bank and water runs of w18 read at 08:59 UTC: t21x1 to x3 (2 of 2 each) and t21y1, y2 (8 of 8 each) green; x4, x5 and yall had no result.

**V1 is closed. No must-fix.**

- **Straight across, streams of 1, 2, 3 and 6 blocks:** the near bank is open up to the edge and the far bank is closed, in all phases of the trail and up to 3 blocks beside the way. In w18 the 1-block stream was wrong in 16 % of these places.
- **A bend, 10 blocks along the stream, or out on the side where it went in:** right for each member on the way of the leader, at the entry and at the exit (0 % wrong).
- **Set anew and cleared:** each swim after a landing has its own start, also with no `goOn` between (21.5, then 42.5, then 50 in the program). `waterMiddle` is NaN whenever `shoreArc` is: while the leader swims, after a drag (Z1) and in a new journey.
- **Reload:** it is not saved, and that is right. `GroupManager` saves no herd at all: after a restart there is no journey and no trail either, and the place is a place on that trail.

### U1. NOTE: beside a slanted way the answer can still be wrong

The side is read from the nearest place on the trail, so it is not the side of the river. Wrong are members well beside the way where the leader crosses at a slant. At 45 degrees up to half a block beside it: none. 2 blocks beside it: 30 % of the places at a stream of 1 block, 14 % at 2, none at 3 or more. 3 blocks beside it: 50, 39 and 21 %. After a way along the stream it is so on the bank opposite the exit and opposite the entry. On the near bank such a member waits for a path, as in V1. On the far bank its steering may take it back into the water. For rivers of 3 blocks and more the far bank is better than in w18 (45 degrees, 2 blocks beside: 0 % instead of 21 %). Near water the lanes close up to the way of the leader, so few members stand so far beside it. No change needed now.

### U2. NOTE: `JourneyState.isAcross` still uses the old middle

It takes the middle of `waterArc` and `landArc`, the points of the trail and not the exact places. At a stream one block wide a member at the edge of the near bank can count as across (32 % of the cases in the program for w18, 0 % from 2 blocks on), so the wait of the leader can end too early for it. One line: `arc > waterMiddle()`.

# Re-review (w21)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t21/w21`; only `t21/p21.py` (the turned headings) is judged. I started no game. `JourneyStateTest` (27) and `JourneyPolicyTest` (63) are green when I run them on the classes of w21. Runs read at 09:24 UTC: t21b1 green (2 of 2), t21a1 red; the others had no result. Programs: `/tmp/claude-0/s/710832795560/scratchpad/r21/prog16` to `prog18`. They use the real `chooseLeg`, `turn` and `pathEnded`, and a simple search of my own on a flat plan (it ignores animals, 200 places and 35 blocks at most, as the limits of the mod). The one animal that never moves is a circle there, so the numbers show the shape of the way and not real rates.

## T1. MUST FIX (test only): the new GameTest is red at once, and so nP proves nothing

`G/JourneyGameTests.java`, `aLeaderHeldByAMemberThatNeverMovesTakesAnotherHeadingAndGoesOn`: `herd.always(() -> herd.assertPhase(Phase.WALKING))` starts in the tick of `roamTo`, and the journey begins with CALLING. t21a1: "the phase of the journey is CALLING on tick 3". The tree nP differs from w21 in one line that acts only after a hold, so it must fail with the same message, for the wrong reason. WAITING is a normal phase here too: the member that never moves is one of two followers, so the leader can slow down for it. Fix: the journey must not be over, so fail on SETTLING and NONE only (or allow CALLING, WALKING and WAITING). Then nP has to be red with SETTLING, some 600 ticks after the first hold; read that message.

## The code: no must-fix

- **Round in a circle:** a finished turned leg always ends nearer to the target: at 40 degrees a target 24 blocks away is 16 blocks away afterwards. Without walls there is no circle.
- **Past the 600 ticks:** with nothing free it still ends with NO_PROGRESS: 600 ticks after the first hold, as before (open ground with a closed row of animals, a blocked gap in a fence, a pen). Program, 2,800 random plans with walls and one animal on the way: no journey without an end, the longest ended after 1,873 ticks; the leader arrives in 224 plans, straight on in 70. Corridors 2 wide, 1,536 runs: none without an end, the longest 4,647 ticks. See T2.
- **Off a corridor or a gap:** the search does not see animals, so behind a blocked gap all five points lead through the same gap, and the journey ends there. In a corridor the leader can back out and go round outside: in 79 of the 1,536 runs it went back more than 4 blocks. The longest path of 35 blocks keeps that short.
- **Into water:** no new way. All five headings are asked dry first, and with water behind it nothing else. Only the swimming leg after that goes along the turned heading, which is what the strip needs.
- **Out of a pen:** the jump limit is set for each leg (`setLimits` in `choose`), also a turned one, and the point must be reached. A target of known height had one heading before and has five after a hold, so a point can lie outside the pen when a way leads there (an open gate, or a fence that the whole herd may jump). The target stays, so the next leg leads back. Task 22 must keep its test "legs on the floor of the pen" for the turned points; I did not check its merge.

### T2. NOTE: a free walk end starts the 600 ticks again

This is my own Z4, together with the turn: held, a turned leg out of the corridor, a free walk end (turn 0, old hold forgotten), straight back in, held again. With 200 places per search no run did it for ever. With 400 places 30 of the 1,536 runs had no end in 60,000 ticks (corridors of 30 and 45 blocks, the target 9 to 11 blocks past the animal). `path_node_cap` is a value of the species file, so it can come back with another value. Safe rule, when somebody is at this code: count the walk ends by a hold since the leader was last nearer to its target than at any hold before, and end the journey at a fixed number (for example 10), whatever free walks lie between.

# Re-review (w27)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t21/w27`, compared with w21; only the four points. I started no game. On the classes of w27 `JourneyStateTest` (28) and `JourneyPolicyTest` (63) are green, run by me. Runs read at 09:56 UTC: t21f1 (w25) and t21e1 (w24) green, 5 of 5 each; t21nP5 and t21climbnQ red as wanted; t21climbw27, g1, g2 and gw had no result.

**No must-fix. The green run of the new scene on w27 (t21climbw27) and the strip runs g1 and g2 are still to be read before the commit.**

## 1. The held leader: closed (T1)

The scene fails on SETTLING and NONE only, and it asks first that the leader really stood for 60 ticks. nP5 differs from w25 in one line (no turn) and is red with "the phase of the journey is SETTLING on tick 932": the right reason.

## 2. The narrow bank: the bound of one hides no known fault

A herd length that forgets the narrow place is caught before that: the leader must wait 19 to 26 blocks inland, and it would wait at about 15. A late band or a member steered to a slot in the water leaves two or more without a slot. The one that is left must be on the far bank and out of the water, and all of it must be true while the herd closes up.

**R1. NOTE:** what it no longer shows is a room that is one block too short. By the text of the test this happens now: the file grows by a block while the leader waits, and the last slot comes to lie at the edge. The animal stands on land, so the lead's rule holds for where it stands, but not for its slot. If that is unwanted, add one more block in `HerdLeading.blocksToWalkInland`.

## 3. The search that was open at the landing: closed for every order

`crossWater` runs before `roam` in the same tick, and `leaderIsOnLand` is true once for each landing. By reading, every state that the search can have in that tick:

| Walk or search at the landing | What happens |
| --- | --- |
| walks a leg that may swim | dropped, dry search (as before) |
| search open, no heading asked yet, or a dry heading asked, or the swimming one | dropped, dry search (new) |
| walks a dry leg | goes on; its limits allow no swimming, also for a new path on the way |
| nothing open, the walk ended in that tick | `openLeg` sees the water behind and opens a dry search |
| dry search open already | goes on |
| on a walk to a need, or it rests | the leg is given up there; the next one is dry |

Two orders beside it are right too. On the edge the leader can stand on the ground while its mode is still SWIM; a leg taken then may swim, and the next tick on land drops it. In the air no path can be asked, so the search waits for the landing, which is the fault that is cured.

- **No leg on the far bank:** cannot hang. With no dry leg the search ends in `makeRoom`, then the wait, then `goOn` or the end by time.
- **Never over the second river:** no. `goOn` forgets the water, and the next `open()` clears `isDryOnly`, so the last try swims again.
- **The scene is red for its own reason:** nQ differs in the one condition, and its message is "one is still in the first river, at x 26.3" while the leader is in the second one.

**R2. NOTE (older, rare):** when the leader stands on the edge with its mode still SWIM and its one swimming search finds no path at all, `askLeg` sees no water behind it yet, and the journey ends there with no wait for the herd. The members still come over, as late ones. Read from the code, not seen in a run.

## 4. The checks on every tick: right

They stop when the first animal of the scene, which leads, is removed, so the end of a failed test no longer hides its message. No scene removes its leader before its last step. A leader that dies in a test would stop the checks too, but `group()` is null then, and the next step that asks for the phase fails.

# Review of p28 (the young that leans on the fence)

`/tmp/claude-0/s/710832795560/scratchpad/t21/p28.patch`, tree `t21/w28r`, fault tree `t21/nR`. I started no game; g4p1 and g4p2 had no result at 11:31 UTC. Program with the real block shapes: `/tmp/claude-0/s/710832795560/scratchpad/r21/prog28/T21Beside.java`.

**No must-fix.** What is still open is the evidence: g4p1 green, and g4p2 red with the leader at x 13.5.

- **The cause is the one in the log.** `fast/g4y2/log2`, x5: the young stands at x 13.07, the fence block is 13 to 14. The leader jumps from x 15.09 to 13.50 and 1.5 blocks up, so onto the fence. At tick 5887: "way back over: no young before the jump, has young true", and then it stays at 13.50. x7 is the same with the young at 13.04, 13.00 and the landing at 13.50, 13.50. The new middle of the jump lies outside the fence, so the young counts as on the leader's side.
- **Shapes (program):** right at a fence on both sides, at the inner and the outer corner, at a closed gate and at a wall post. An open gate, a slab, a carpet and snow under the feet are no obstacle. Beside a fence on carpet or snow the feet stand on the carpet or snow, because the body reaches over it, and the goal is the block on the side of the young. In an open door the goal is the block next to the doorway on the side of the young, near enough for the 4 blocks.
- **A young that moves:** the goal is read anew each time. The walk plans again only when it moved more than 2 blocks (`distSqr` over 4), so the change between the fence block and the block beside it starts no search. The look every 20 ticks uses the same block, so the walk and the look agree.
- **Cost:** a few calls per tick for an adult on its way back, each 1 block state and shape, 4 at most at a fence. It does not grow with the herd.
- **Tests:** nR gives the old block back in one line, and the scene puts the young at the place of the log, so it should be red with the leader on top of the fence. The two unit tests ask the two pure functions and are green on w28r.

## P1. NOTE: a small young behind a closed door gets the wrong side

`S/YoungGuard.java`, `besideObstacle`: the side is told by the middle of the block. That is right for a fence, whose post stands in the middle. The panel of a closed door or an open trapdoor lies at the edge of its block, and a young with its middle less than half a block from that edge stands inside the block. Program: door panel at the west edge, young at 13.35 east of it, goal block 12, on the other side of the door. The adult then takes the young for one on its own side, or goes to the wrong one. Only a young under about 0.6 blocks wide can stand so. Fix: compare with the middle of the shape (`shape.bounds().getCenter()`) and not with 0.5.

## P2. NOTE: the goal reads blocks of a young that can be gone

`blockOf` reads the level at the place of the young in each tick of the walk. `EntityTracker` keeps the young also after it was unloaded or removed, and `getBlockState` loads a missing chunk. The walk is short (35 blocks at most), so the chunk is nearly always there. Cheap guard: with a removed young, or where `level.isLoaded(block)` is false, return the block of the young as before.
