# F2.2 final review A: how a body moves (Tasks 1 to 4, 7 to 12, 14, 16, 18)

Code read: `/tmp/claude-0/s/710832795560/scratchpad/g6v` (2026-12-24, 14:15 to 14:35 UTC). `S/` = `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/`.
No game, GameTest or Gradle ran. Two small programs ran against the compiled g6v classes (last section).

**Result: no MUST FIX. One SHOULD, four small LATER.**

## MUST FIX

None found.

## SHOULD

### A1. A Triceratops, Brachiosaurus or T. rex that its herd steers gets no help from the stuck ladder

**Where:** `S/StuckLadder.java:341` (`near = width + TARGET_BLOCKS`, used for the steering point at the end of `isTrying`), against `S/TravelOrder.java:61` (`LOOK_AHEAD = 3`).

**The fault lies between two tasks.** Task 16 says that an animal tries to get somewhere while its target is farther away than its width + 2. The target of a steered follower is no goal: it is a point 3 blocks ahead on the trail (`TravelOrder.follow`). For the three wide species width + 2 is more than 3.

| Species | Width | Width + 2 | Follower in its lane |
| --- | --- | --- | --- |
| Velociraptor, Gallimimus, Dilophosaurus | 0.67, 0.80, 0.94 | 2.67, 2.80, 2.94 | tries |
| Triceratops | 1.45 | 3.45 | rests, also up to 1.70 blocks beside its lane |
| Tyrannosaurus | 1.56 | 3.56 | rests, also up to 1.92 blocks beside it |
| Brachiosaurus | 2.37 | 4.37 | rests, also up to 3.18 blocks beside it |

In a bend the point is nearer (2.80 at 45 degrees), so there a Gallimimus or a Dilophosaurus in the middle lane rests too.

**What happens.** Blocks hold a Triceratops follower on the way of a journey. `doing()` says RESTS, `hasGoal()` is true because it is steered, so `isAtRest` is true and `look` calls `forget()`: the count starts again every second tick. No rung ever begins. What is left is the herd fallback path (`Headway`), which is rung 1 only. When no path leads out of the place (a hole of 1.5 blocks, a corner that the body does not fit through), it stands there, and the free way and the snap never come. A lone animal of the same species, or the leader, does get them, because it has a walk target or a path.

**A second rule depends on it.** `HerdLeading.isOnLastRung` and `JourneyState.followLate` (785): a late member gives up its slot only after 60 ticks on the last rung. Without a rung it stays late until it is there, or until the next journey starts (2,400 ticks or more later). Until then it takes no graze spot.

**When it ends:** when the end of the trail has passed the animal, when it is far enough beside its lane, when hunger or thirst gives it a walk target, or when a fallback path is found whose end is more than a block away. So it is not "for good", and it needs a place with no herd path. That is why it is no MUST FIX.

**How sure:**
- Run: the real `StuckLadder.isTrying` and `hasGoal` for the six species with the point from the real `TravelOrder.follow`: false / true for the three wide ones in the lane, true / true for the others.
- Run: the real `JourneyState`: still late after 100,000 looks with no rung, not late after 12 looks on the last rung.
- Read: the chain `look` -> `isAtRest` -> `forget`. Not seen in a game. How often a wide follower gets into such a place is not measured.
- Why no test shows it: the animals of `StuckGameTests` have a walk target or a path (its class comment), except the steered Gallimimus behind a mate.

**Smallest fix:** in `isTrying` measure the steering point with `Math.min(near, TARGET_BLOCKS)`, so 2 blocks, and leave walk targets as they are. By calculation all six species then try in their lane, also in the bend. A follower that is held back on purpose has speed 0, so `isWaiting()` still makes it WAITS.

**Risk of the fix:** the ladder then starts for the first time in herds of Triceratops and Brachiosaurus. Run the wide herd set again with it, and look for new `[herd debug] ... is stuck` lines in scenes where nobody is stuck. If that is too much before the merge, put A1 into the hand-back as a known limit.
**Tests:** a unit test of the limit with the six widths, and a GameTest of a steered Triceratops in a cage whose leader walks on.
**Not cured by it:** a member that blocks hold between 1 and 2 blocks from its slot. It is not "arrived" (1 block), and no species gets a rung there. It stays late until the next journey.

## LATER

### A2. The ladder goes on asking for its path after the animal got free
`S/StuckLadder.java:165-171`. While the ask is refused, `tick` returns before `look`, so progress cannot end it. A herd fallback path has 60 ticks between two searches, so the wait can be that long. An animal that got free meanwhile then gets a path round the old cell (`heldAt`), and a follower that steers well is put on a fallback path for a few blocks. Cost: one needless search and a short detour. Read only.
Smallest fix: note the place at `startNewPath`, and drop the ask when the animal is `StuckDetector.progressBlocks` away from it.

### A3. `askPath` with no goal takes back any open request of the animal
`S/StuckLadder.java:426`, `search.withdrawRequest()`. The open request can be that of another asker, such as the next leg of a leader whose walk just ended. That one loses its place in the line once and asks again in the next tick. Read only.
Smallest fix: keep the goal that was asked and call `withdrawRequestTo` with it.

### A4. The guard keeps its last answer while a move operation has the body
`S/HerdMoveControl.java:631-634` and `693-698` return before `BodyGuard.guard`, so `guardBlocker` stays from the last guarded tick: for a whole reverse, and for up to 200 ticks while `TurnGate` waits for a mate. The one reader outside the tick is `HerdLeading.java:207`. So a leader that an animal held and that then backs out counts as held all the time, and when its walk ends the next leg begins with another heading (`JourneyPolicy.nextTurn`). It costs a small detour, no stop. Read only.
Smallest fix: `isHeldByAnimal()` is false while `moveOperation() != NONE` or the gate's verdict is REVERSE.

### A5. `HerdMoveControl.cadence(int)` has no caller
`S/HerdMoveControl.java:846`. It only passes on to `HerdSteering.cadence`, which the test calls directly. Delete it. (`SpeedStep.setExempt` has no caller in play either, but the plan keeps it for the later charge, pounce and startle. No finding.)

## The border with TravelFollow, HerdLeading and PathFollow

One owner per tick, in this order: move operation, run of the ladder (rung 2), path in use (but not over a step aside for another herd), side step, unstack, steering of the follower. I found no tick with two owners. The brain sets the wish before the move control reads it, and `PathSearch.waitsForOther` keeps two askers of one animal from taking each other's place in the line.

Each wait for another animal that I followed has an end:

| Wait | Ends after |
| --- | --- |
| Yield of the steering to mates | 160 ticks |
| Standing aside for another animal | 60 ticks |
| `TurnGate` for a mate that backs out | 200 ticks |
| Ring of holders, up to 8 animals | about 100 to 120 ticks, then one goes back |
| Turn at a gap (`GapTurns`) | 200 (patience), 300 (way out) |
| Leader held by others | 1,200 ticks |

The ring rule needs one animal of the ring with room behind it. Its own comment says that with none all stay.

Looked at with no finding: the 12-bit height in `ProbeGrid.probeKey` (enough for the vanilla heights), level or entity references in `RoomFills` and `DinoGroup`, `isInFile` / `isSwimAllowed` when a follower becomes leader, the two leaf mixins (the same text on both loaders), and the first tick of a ring reverse.

## Not read

- `HerdNeeds`, `GroupManager`, `HerdYoung`, `Companion`, `YoungGuard`, `WaterProbe`, `CornerCost`, `CalfDistance`, `PathReplan`, `AnimationChoice`, `DinoOneShots`, `IdleSway`.
- Only in parts: `DinoGroup`, `JourneyState`, `JourneyPolicy`, `TravelOrder`, `LeaderTrail`, `LeaderJourney`, `RoomRecords`, `RoomFills`, the end of `GapTurns` and of `CalfFollow`, and `Dinosaur` (its diff and the move code).
- Most task texts and task reports; of the reviews only those of Tasks 11 and 16 and a part of 18. A point above can already stand in one that I did not read.
- GameTests (only the outline of `StuckGameTests`), and nearly all unit tests.
- I ran `graphify query` only late, after my first searches, against the rule of the brief.

## Programs

In `/tmp/claude-0/s/710832795560/scratchpad/final_A/`: `TryingProbe` (the real `isTrying`, `hasGoal` and `JourneyState`; the animals are made without their constructor, with width, place, an empty brain and a navigation with no path) and `LadderProbe` (the real `StuckDetector` in a copy of the loop of `look`: first rung after 58 ticks for the three narrow species, none in 2,400 ticks for the three wide ones). `out/` holds the compiled g6v classes. Nothing in the repository changed but this file.

## Plan changes (for the controller)

- Task 16, detector rule "the target is farther than width + 2": add that a steering point counts from 2 blocks on (if A1 is fixed), or name the limit in the hand-back (if not).
- Task 21, ruling a (a late member gives up on the last rung): true for the three wide species only with A1.
