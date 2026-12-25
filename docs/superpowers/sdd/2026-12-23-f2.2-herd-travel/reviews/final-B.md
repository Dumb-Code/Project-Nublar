# F2.2 final review B: the herd as a whole (Tasks 19 to 26, 28, 31)

Read in `/tmp/claude-0/s/710832795560/scratchpad/g6v`. `S` = `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social`, `E` = `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur`.

**Result: 2 MUST FIX, 2 SHOULD, 2 LATER.** All six were found by reading the code. No game, GameTest or Gradle was run, so none has been seen in a running game. "Library" is the bytecode of SmartBrainLib 2.0.3, read with javap. Two small models back the numbers of B1 and B3: `/tmp/claude-0/s/710832795560/scratchpad/final_B/entry.py` and `rooms.py`.

The fact behind B1 and B4: the library's `MoveToWalkTarget` (`ChaseWalk` does not change this) does not start when the animal already stands in reach of its walk target, and then it does not clear `WALK_TARGET` either. Only the `stop()` of a walk that started clears it. `S/PathAsk.java` 150-178 (`dropEndedWalk`) exists for this trap. B1 and B4 are two places that do not call it.

## MUST FIX

### B1. A young that walks to its companion to sleep can keep a dead walk target, and stands still after it wakes

- Where: `S/Companion.java` 827 (`isWithin(restPlace, 0.75)`), 843 (`setRestWalk` again), 744-748 (the end, which clears nothing).
- Scenario: two lab hatchlings in a pen with no adult, in their sleep window.
  1. The second one walks to the side of the first. The walk target has a close-enough of 0, so the library ends the walk as soon as the young enters the goal block. In that block it can be up to 1.41 blocks from the exact point.
  2. When it is more than 0.75 away, `isStillWalkingToRest` finds no walk target and writes the same one again. The young is in that block already, so the walk never starts and never ends.
  3. It stands awake for the rest of the 200 ticks. Then line 747 forgets the place, and the young lies down. The walk target stays. `Rest` and the get-up do not clear it.
  4. After it wakes, `SetRandomWalkTarget` does not start, because it needs no `WALK_TARGET` (library). The young stands still until thirst or hunger with water or food in reach gives it another walk, or something pushes it out of its block.
- A young with an adult in reach gets free: `CalfFollow` writes over the target when it starts. It only has the wait of step 3.
- How often: 27 % of the walks if the body slides 0.1 blocks after the walk ends, 38 % with no slide, 7 % with 0.3. This is a geometric model with a straight way through the middle of the block. The slide is my guess.
- How sure: the chain is read end to end, in the mod and in the library. The share is calculated.
- Why the tests miss it: `CompanionGameTests` waits for the rest and the distance, and never asks for the walk target after the rest.
- Smallest fix: (1) count the goal block as arrived, beside the 0.75 blocks; (2) when the rest walk ends (`isReadyToRest`, 747), clear `WALK_TARGET` if its target is a `RestTracker`. Part 2 alone cures the standing still. Test: put the young into the goal block 1 block from the point, let it sleep and wake, and ask that no `RestTracker` target is left.

### B2. The rest and need rules of a journey do not hold for the young of the herd, so a tired calf lies down and the herd leaves it behind

- Where: `S/HerdNeeds.java` 133 (`mayLeaveFor`), 217 (`needsAllowRest`), 95 with 237 (`sleepsNow`, `travels`). All three ask `GroupManager.groupOf`. It is null for a young, which is no member since Task 31. So a young counts as an animal whose herd is on no journey.
- Scenario: a Gallimimus herd with a calf of 40 % growth on open ground, on a roaming journey. The leader starts at 75 % stamina or more (`S/JourneyPolicy.java` 557); nobody asks for the stamina of the calf. Say it has 50 %.
  1. A walk drains 1.5 per second, so from 50 % to 40 % of 203 the calf needs about 14 seconds.
  2. At 40 % it is tired and lies down. A member in the same place goes on down to 20 %.
  3. The leader still has about 47 seconds before it rests itself. The herd walks on.
  4. The calf gets up at full stamina. That is about 12 seconds of rest, plus sitting down and getting up. If its adult is more than 16 blocks away by then, `CalfFollow` (`GIVE_UP_BLOCKS`, 61) does not start any more.
- Nobody comes back: `HerdLeading.gather` counts members only (1054-1065). `YoungGuard.look` ends at once when the trail has no jump (`S/YoungGuard.java` 108-115). `HerdLeading` asks for the young only for the jump limit (633) and at deep water (751).
- The same hole for needs: a thirsty calf leaves the herd for water as soon as it is thirsty, where a member goes only below 25 %.
- Against the plan: Task 31 says "So the herd can wait for a young that fell behind, and an adult can come back for it (A9, A10)". That is built for fences and for deep water, not for this case. Part of it is older: in F2.1 a baby had the same rule. F2.2 widens it to all animals up to half grown and to lab hatchlings.
- How sure: the rules and the missing wait are read. The times are calculated from the species file. How far the herd is after the rest was not run.
- Smallest fix: in these three rules (not in `travels` itself, which `E/Dinosaur.java` 2716 also sends to the client) take `HerdYoung.herdOf(animal)` when `groupOf` is null, as `RoomRecords.ownerOf` does. Then a calf rests on the way only below 20 % or while the leader rests, and leaves for a need only below 25 %. This makes the loss rarer. It does not close it: a calf below 20 % still stays behind. Whether the herd then waits is a question for the lead.

## SHOULD

### B3. A closed pen that needs more than 4 room records is measured again without end (R2 of the Task 22 review came back)

- Where: `S/GrazeFollow.java` 216 calls `RoomRecords.homeOf`, which calls `recordFor` (`S/RoomRecords.java` 216). That queues a measure. R2 was cured with `peek` in line 220, but `homeOf` in line 216 asks first.
- Scenario: a herd keeps 4 records, one per body size and part of the ground (`MOST_OF_A_HERD`, `RoomRecords` 41). It needs more
  - when a closed gate cuts the pen in two and each part holds animals of 3 sizes: 6 records (Gallimimus, Triceratops, Velociraptor and Dilophosaurus have 3 sizes from half grown to adult), or
  - with five Brachiosaurus of five sizes (that species has 6).
- What happens: each new record pushes one out, and its reader asks again within 20 ticks, because each member with a spot looks once per second.
- Calculated (`rooms.py`, 1,024 cells per tick, 20 minutes): 4 records needed: 4 measures. 5 needed: 3,000 measures with 6,000 cells each, the runner busy 75 % of the time. 6 needed: 3,899 measures, 96 %. By the CPU times in the Task 22 report that is about 0.4 to 1.5 ms per tick for as long as the herd is loaded. There is one runner per level, so every other herd also waits longer for its ground.
- Each record that is pushed out also tells the listeners that it is stale, so jump limits drop to 0 and come back.
- How sure: the calls are read; the numbers come from a model of the queue, not from the game.
- Smallest fix: in `isInPen`, read `peek(animal)` first and return true when it is null, then ask `homeOf`. The answer is the same as today, without the measure. Also raise `MOST_OF_A_HERD` to 12 (6 sizes in 2 parts); it costs memory only. `standWithoutSpot` (242) has the same call in each tick for a member with no spot, and the higher number covers it.

### B4. A herd leader can keep the walk target of its last leg, and then makes no graze move and no journey

- Where: `S/HerdLeading.java` 458 (`arrive`). `legs.dropEndedWalk` is called only in `roam` (331) and `makeRoom` (417), never while the herd settles (204, `closeUp`) or grazes (1106). `LeaderJourney` needs no `WALK_TARGET` (53).
- Scenario:
  1. The leader's walk ends because it was stuck. The library then keeps its cooldown of 0 to 39 ticks.
  2. `roam` takes the next leg. `PathAsk` writes the walk target and starts the path itself.
  3. The leader comes within 3 blocks of the journey's target: `arrive`, the herd settles.
  4. It reaches the leg point before the cooldown is over. The walk behaviour never starts, and the target stays.
- What happens: the leader stands, and the herd grazes round one place with no more journeys, until the leader is thirsty or hungry with a goal in reach, is pushed out of reach, or the lead changes. `graze` (1106) does not help: the target lies inside the new herd area.
- How sure: each step is read. It is rare, because the stuck stop must come in the last seconds of a journey. That a stuck stop keeps the cooldown is read in the library; vanilla's `isStuck` I know from memory only.
- Smallest fix: call `leader.legSearch().dropEndedWalk(leader)` in each leader tick with no open leg, so in `closeUp` and at the start of `graze`.

## LATER

### B5. A leash on a leader in mid-journey stops the members that are cut off by a fence

- Where: `S/DinoGroup.java` 290 (`becomeDrag`).
- Scenario: a herd is on a roaming journey and one member is shut in behind a fence, so it is not in the travel order. A player puts a lead on the leader. The journey becomes urgent, and `RoomRecords.isCutOff` (233) answers false early, before it reports the change to the travel order. `FollowFormation.wayOf` (174) now gives "travel", but the member has no slot. It stands for the whole drag, where it grazed before.
- Read only. Fix: `this.order.compareAgain()` in `becomeDrag`.

### B6. Two gaps that become one can leave cells that point to the old gap

- Where: `S/GapTurns.java` 846-869 (`gapWith`), 871 (`addPlaces`), 900 (`forgetIdle`).
- `addPlaces` skips a place whose own cell belongs to the joined gap already. The other cells of that place keep the removed gap, with a turn of its own, until `forgetIdle` drops some gap. In that time two herds can each have "the turn" at one place.
- Read; I did not build a case where it hurts, and the 200 ticks of patience limit it. Fix: at a join, point all cells of the removed gap to the joined one.

## The corridor jam (open finding of others)

I saw no cause. One thing by the way: `TravelOrder.placeOfLead` (437) gives no place for the lead of a band that has a walk target but does not walk on its path yet, or that made no progress for 100 ticks. All slots of that band then jump to the band's own slot. In front of a corridor, where many go to fallback paths, that moves many targets at once.

## Read and found right

A leader that dies or changes in each phase of a journey; the end of PAUSED, GATHERING and SETTLING; join, leave, merge, split and restart (roster, reserve, alias); late members after an arrival; turns at a gap with a dead or unloaded leader; walk targets of followers (`dropEndedWalk` is there); static maps (weak keys, no entity or level in the values); no change of a collection while it is read in `GroupManager`, `RoomRecords`, `HerdYoung` and `GapTurns`.

## Not read

- `HerdSpacing`, `ContextSteering`, `GrazeSchedule` only in part; `GrazeSpots`, `ProgressMonitor`, `LedgeSearch`, `ReverseMove`, `BodyOperations`, `HerdDebugVisuals`, `HerdCounters` and `HerdTimings` not at all.
- `HerdSteering`, `CrowdRelief`, `BodyGuard`, `HerdMoveControl`, `BodyFit` and `PathSearch` in part (they belong to A and C).
- The bodies of `Eat`, `WalkToNearestFeeder`, `SeekBank` and `ClimbOutOfWater`; nearly all unit tests and GameTests; most of the task reviews only in part.
- Cost at a herd of 100 was judged by reading only, not measured.

## Plan changes for the controller

None made. If B2 is fixed, the plan text of Task 21 (needs on a journey) should say that the rules hold for the young of the herd too. "What does the herd do when a young stays behind on open ground?" is a question for the lead.
