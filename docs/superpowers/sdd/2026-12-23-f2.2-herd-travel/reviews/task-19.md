# Review of Task 19 (trail, slots, bands, the three followers, `PathAsk`)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t19/treeCd` (the newest one that was sent; treeB plus the "easing in" fix and log lines). First read on treeB. Compared with `git show HEAD:`. The lines `waitsInFile` / `isSingleFile` that are in the worktree since then are not judged.
Own runs: two small Java programs on the compiled classes (`/tmp/claude-0/s/710832795560/scratchpad/r19/`). No game run by the reviewer. The game logs are the controller's: `/tmp/claude-0/s/710832795560/scratchpad/fast/t19c` and `/tmp/claude-0/s/710832795560/scratchpad/fast/t19d`.

## Findings

### 1. MUST FIX: a member that is missing in the first travel order gets no slot for the whole journey

`S/TravelOrder.java`, `set` (185 to 197): it takes the followers that the caller gives and then writes `comparedVersion = roster.version()`. So the order counts as compared with the roster, also when the list lacks members. `takeInMembers` (266) looks only when the version changes, so nobody adds them later.

How the list gets too short: `HerdLeading.followersByDistance` reads the body snapshot of the tick (`GroupManager.bodiesOf`). The first question of the tick builds it. An animal that joins or loads after that, and before the journey starts in the same tick, is not in it. `resume` after a rest uses the same list.

Seen in the game (t19d, a herd of 20 in both scenes, 19 followers):
- `herdtravelsalongtrail`: only 2 followers ever log a slot (rank 1 and 2).
- `herdcrossesforest`: only 2 (rank 1 and 2).
- `atwentyanimalherdpasses...`: all 19, because there nobody asked for the snapshot in that tick before the start.

The others stand at the start. The log line of the journey still names no late member, because `blocksFromSlot` is NaN and NaN counts as arrived.

Seen in a unit run: a herd of 20, `startJourney` with 2 of the 19 followers, then 600 ticks of `noteLoaded` + `refreshLayout`: "members with a slot after 600 ticks: 2 of 19, dirty false".

Unmet lines: "Each tick the order is compared with the loaded roster by its version ... A member that is not in it is added at the end in that tick"; "No member is left standing because its place is behind the trail".
`aMemberThatJoinsInTheTickTheJourneyStartsGetsASlot` does not see it: there the animal joins after the start, so the version rises.

Smallest fix: `set` leaves the order as not compared (a flag, or a version that never matches), so the next `refresh` takes in who is missing and takes out who is not loaded. That also closes the one way to the `IllegalStateException` of `DinoGroup.LoadedMembers.animal` (a member with no size yet that is gone in the tick of the start).
Tests: in `BandTest`, start a journey with two of four followers, lay out, and all four have a slot. In the GameTest, a second animal that joins right before the start, after the snapshot.
The verdicts of the two old scenes so far say nothing about the herd: both ran with 2 followers. Run them, and all scenes that start a journey in the tick in which the herd forms, again after the fix.

### 2. MUST FIX (report): the report lacks what the task and "Global constraints" ask

`task-19-report.md` has no list of the unit tests that moved or changed their name, with the successor of each ("List each in the report": `ringBufferKeepsTheNewest128`, the three that moved to `BandTest`, `joinDuringTravelMarksTheOrderDirty`), no list of guessed values (`Band.OPENING_TICKS` 270, `LEAD_STUCK_TICKS` 100, `BESIDE_TRAIL` 12, `CLOSE_UP_RANGE` 4) and no cost at 12, 20, 50 and 100 animals.

### 3. NOTE: the file test looks at no animal on a fallback path, and it has no limit for them

`HerdTravelGameTests.assertSingleFile` leaves out each member that ghosts or did so in the last 20 ticks. The lead allows such passing, so the exemption is right. But in the run t19d 8 of the 19 followers ended a fallback path inside the corridor, and the pair of tick 2210 (below) overlapped unseen. A herd that does not file at all could pass. A limit makes it a proof: for example, at most a few followers come through on a path.

### 4. NOTE: near the tail a pending ask stays open

`TravelFollow.walkToTail` (399 to 415): within 4 blocks of the tail (`isFar` false) it asks no more, but it does not give the ask up. Its place in the line holds others back for up to 20 ticks, and a later ask takes the old goal. The task: a pending ask is cancelled when the member has its progress again. One line: `giveUpAsk()` when it is not far.

### 5. NOTE: a cancel can take the turn of a need walk

`PathAsk.cancel` calls `withdrawRequest`, which gives up whatever request the animal has open. When the walk behaviour asks for a need walk before the follower stops in that tick, the request in the line is already that of the need, and the follower's stop removes it. The need walk asks again in the next tick at the end of the line, once. Read from the code, not run.

## Causes of the known failures

**Two members side by side in the corridor.** A fallback path ends in the middle of the corridor, among the file. All numbers are from t19d, tick by tick:
- The goal is always 8 blocks ahead on the trail (`FALLBACK_AHEAD`), whatever the member's slot is. From the mouth, 8 blocks ahead lies inside a corridor of 10. Of the 10 fallback paths of the herd of 20, 8 ended inside it.
- Example: rank 7 asks at tick 2140 from (11.5, 15.1). Its slot is only 1.1 blocks ahead. It passes through rank 6 and at 2210 its path ends at (20.3, 12.3), beside rank 5 at (21.0, 11.4): 0.74 along, 0.92 across.
- On the path it may pass through mates. 20 ticks after the path (`GHOST_GRACE_TICKS`) the pair counts again. In t19d rank 5 walked on in time. When the file stands, the two are still beside each other: that is the failure. In a gap 2 wide nobody can step aside, and the masks let such a pair go on, because it comes no closer.
- The 36 animals show the same: ranks 16 and 22 right behind the gap after two paths at 3620 (0.38 along, 1.21 across), and ranks 27, 28, 30, 31 and 33 before the gap from 3750 on. In t19c the failure of the bands scene came about 78 ticks after the close-up ended, when the late members may ask again. That fits, but t19c has no positions for it.

Two things to change:
1. The goal: never past the member's own slot by more than the slot moves on meanwhile, and never in a place with room for one lane only. If arc + 8 lies in such a place, take the first point behind it where two fit (`lanes(...) >= 2`).
2. The false stall that asked: rank 7 was not stuck. It walked sideways to the file (from z 15.7 to 15.1 in 20 ticks). `walkToSlot` measures the arc only, so 40 ticks with less than 0.5 of arc count as stuck. Count the way toward the lane too.

**The stall before the gap** (the builder has begun on it): the mouth jams like an arch. From t19c, with the real classes: ranks 18, 19, 20, 25, 29, 31 and 33 stand with 1.09 to 1.10 blocks between their trunks, and nearly every heading is masked by the next one. They keep the open gap of 1.0 because `tight` is false: `TightGround` measures across the body, and before a wall one side is open. In a mouth 2 wide only the tight gap of 0.5 lets one pass. If the file rule is not enough: a follower whose trail ahead has room for one lane counts as tight (Task 18's class, the trail knows it).

**A short stop of the whole file at the exit** (t19d, 2120 to 2160): when the first row opens, the slot of rank 1 goes back from 2.8 to 4.18 at once. It slows to 0.02 blocks per tick right behind the exit, and ranks 2 to 6 stand in the corridor. `Band.settleOpenness` eases this only for a herd of more than one band (`closes` is never true with one band).

**"The herd does not close up: NONE":** the close-up lasts 400 ticks at most, then the phase is NONE and the test cannot pass any more. It follows from the jams above, not from a fault of its own.

**The refused search: "it moved only 0.27 blocks":** the first refusal comes in the tick in which the follower begins to walk. In its first 10 ticks it still turns and gathers speed (Task 12). The new `holdPlaces` can hold for any time, so wait until there are 10 refusals and it has moved more than 0.5 blocks toward the trail, with `assertNoPathYet` in each tick. A follower that stands while it waits still fails, by the time limit.

## Lines of the task that I checked

- Trail: capacity (128, or column + 16; it only grows), marks and rises, the window of 12 with the whole trail after it, `before(index)`. Built. An index does not outlive `holdColumn`; `recordTrail` uses it before that.
- Layout: once per tick, each member's own size, pitch and lane gap as two values, rows of 1, 2, 3, 3, tight rows. Built. Bands, gap, urgent trip, the place of the band lead as reference: built.
- Order: a join, a leave, a load and an unload after the start are taken in. Before the start: finding 1.
- Fallback goal in the lane and inside the side room, journey limits before each new ask: built. `PathAsk`: goal named before each ask, at most one ask per tick, path and walk target in one tick, FAILED writes nothing, one pure step. Built.
- No slot: mates within 16 blocks, weights 1 and 0.35, catch-up pace, path to the tail. Built. `FollowFormation` only picks; the three followers share no private state.
- The "easing in" fix of treeCd: right. A member more than 4 blocks behind a standing leader can be stuck again, and its goal does not pass its slot.
- Every named test of Step 1 exists. Expected numbers are written in the tests. The three tests moved to `BandTest`; `leaveDropsSpotAndOrderPlace` and `rankIsLeaderThenTravelOrder` stay. `SLOT_DISTANCE` is 6.29. `HerdCounters.trailCapacity` reads the trail.
- `herdPassesCorridor` and `stackedMembersSeparate` are gone, as the task says. No new package pair found in the imports of the task's files (`ArchitectureTest` not run).
- `PathSearch` of this tree does not call `FallbackBudget.gatesOf` yet (Task 17's hook), so the herd's limit of 2 per tick and 60 ticks per member was not on in these runs. With it there will be fewer fallback paths. Judge the corridor again then.

# Re-review of Task 19: treeO (24 December, 08:36 UTC)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t19/treeO`. The ten main files and the five unit test files of Task 19 and `HerdTravelGameTests` in the worktree are the same, less the `// TEMP` lines of `TravelFollow`. Line numbers are those of the worktree. Not judged: the grazing change (M2).
Own runs: two small Java programs on the classes of t19o1 (`TurnLoop`, `Scan`) and scripts on the logs, in `/tmp/claude-0/s/710832795560/scratchpad/r19/`. No game run by the reviewer.

**Verdict: 2 MUST FIX, both in the right of way. The rest of the new code holds.**

**treeO is not green.** t19o1: 9 of 9. t19o2 ended at 08:34: 8 of 9. `atwentyanimalherdpassesatwowidecorridorinsinglefileandregroups` failed with "at the end of the close-up: 203 is 2.42 blocks from its slot". The cause is finding R1.

## MUST FIX

### R1. The animal behind waits for the one in front, and the one in front is held by the animal behind

`S/TravelFollow.java` 436, `lookInFile`: `if (this.front == null && matePlace <= place && isHeldBy(animal, mate))`. The two change places only when the held mate is at or behind the animal's own place. When the mate is up to about 3 blocks ahead and held by this same animal, no rule applies: the animal waits for the mate (`waitsInFile`), the mate's steering is closed by the animal, and both stand until the 160 ticks are over. The file behind them stands too.

Seen in t19o2, in 2 of the 6 corridor runs of o1 and o2 ("ahead" = place of the held mate less place of the one that waits, from the logged positions, with the trail at the middle of the corridor):

| Run | Held | Waits for it, and holds it | Ahead | Both stand |
| --- | --- | --- | --- | --- |
| `...regroups`, the failed one | id 198, rank 13, at (13.33, 10.62) | id 199, rank 14, at (11.41, 11.51) | 1.03 | about 160 ticks, from +580 |
| `...regroups2`, passed | id 5, rank 7, at (12.68, 9.09) | id 6, rank 8, at (10.78, 10.23) | 0.76 | about 140 ticks, from +340 |

In the failed run the last animal (203) stands from +580 to +850 in two waits, starts through the corridor only at about +920, and is 2.4 blocks short when the 400 ticks of the close-up end.

Unmet line: "a herd of 20 files through a 2-wide corridor and forms its wedge again".

Fix: the mate that this animal holds changes places with it wherever it stands, so drop `matePlace <= place`. One guard is needed: when the two hold each other, they would change in each tick, and `Turn` would never count to 160. So change only while the waiting animal has an open heading itself, or once per pair until `Turn.clear()`. I have not run this fix. Put the choice into a pure method of `TravelOrder`; today no unit test covers `isHeldBy` or the choice of `front`. Test with the two pairs of the table. Then run the corridor scene at least 6 times: the fault shows in about 1 run of 3 and fails a test in about 1 of 6.

### R2. With two mates that stand, the wait never ends

`S/TravelOrder.java` 725 to 777, `Turn`: one field `givenUp`. After 160 ticks for the first mate and 160 for the second, `givenUp` is the second, so the first counts again, and so on.

Measured with the real class, 20,000 ticks, `waits(160)`:

| Mates that stand | First free tick | Free ticks |
| --- | --- | --- |
| 1 | 160 | 19,840 |
| 2 | never | 0 |
| 3 | never | 0 |

Nothing else frees the animal: `walkToSlot` calls `headway.rest` in each tick of the wait, so it never counts as stuck. The unit test `aMateThatStandsForTheLongestWaitIsWaitedForNoMoreButTheNextOneIs` (190) ends after 160 + 159 ticks, one tick before the fault, and then takes the second mate away.

Two that stand are a normal case: two that the animal itself holds (R1), or a young that cannot jump and the adult that stays with it (`YoungGuard`): both keep their place in the order and their slot. Not seen in the runs of treeO; there the longest wait was 158 ticks. Read from the code and shown on the class alone.

Unmet lines: the yield limit of 160 ticks, and "no member is left standing".

Fix: a set of given-up mates, emptied by `clear()`. Test: two mates in each tick for 2,000 ticks, free from tick 320 on.

## NOTE

- **R3. No path past a mate that lies in a long corridor.** `TravelOrder.fallbackArc` (659) gives NaN while the slot + 4 lies in the same single-file part (own run: a corridor of 100, slot 40 ahead: NaN), and a timed-out yield is left out of the exception for block stops (`TravelFollow` 329 to 335). So those behind a lying mate stand until their slots are out of the corridor. It ends by itself while the leader walks. Read from the code, not seen. Tasks 28 and 29 (a corridor of 140) should look at it.
- **R4. A look with no goal comes again in each tick.** `askPathOnTrail` (745) returns on NaN and sets no `nextAskTick`. With a mate at each place that is 41 searches of the bodies, 0.11 ms per stuck animal and tick (own run, 36 bodies); in a corridor 0.008 ms. Wait the stuck window after a look with no goal, as after a failed ask.
- **R5. The report is older than the tree.** STATUS still names tree L and the urgent trip as open. It needs treeO and t19o1/t19o2 with the failure.
- **R6. A name.** `aFollowerWhoseFallbackSearchIsRefusedForTenTicks...` now holds for 40 ticks (`HELD_TICKS`). Harder than the plan, not easier; the name is the plan's.

## The six points

1. **Bands close up about 20 blocks before a narrow place: right in code.** `mostOpen` looks 24.08 blocks ahead (1.8 x 13.38), the openness follows the way that is left, and each slot moves on at the catch-up pace at most. It eases both ways, so the jump of the slot at the exit (first review) is gone. All gap runs of o1 and o2 pass.
2. **`followMates` and the exit rule: right.** Only mates in view count, and with none it goes to the tail. Rest in company cannot hold two for ever: a slot lies behind the tail only until the leader has walked the length of the column. The exit rule (no wait for a mate whose trail ahead is wide) is right.
3. **Right of way.** The order itself cannot go round: each change by "1 block ahead" puts the order nearer to the places in the file, and an animal waits only for earlier ranks, so no ring of waits. But it can stall for 160 ticks (R1), and one can starve (R2).
4. **The pace line** (`HerdSteering.crowderOn` 365 to 368, Task 18's file): right. It looks at least 0.6 ahead, as the guard does, and has a unit test with numbers. With a mate ahead that walks, the matched pace still counts, as P12b wants. The urgent trip passed in both runs, with no wait in file.
5. **Tests: none is easier than the plan's text.** The plan gives no start spacing; 3.0 leaves about 0.6 between trunks. `assertFewPassers` and the 41 refusals are stricter than before. The failed run shows that the corridor scene does its work. `HerdScaleGameTests` still starts at 2.4 (Tasks 28 and 29).
6. **`docs/java-best-practices.md`:** no break that counts, apart from the repeated work of R4. **Traces:** no `// TEMP` and no `[t18]`, `[t19]`, `[t21]` line in the worktree's Java.

## Old findings

1 (first order lacks members) closed: `set` leaves the order as not compared, with a unit test and the `early` member in the GameTest. 2 (report) closed. 3 (limit for passers) and 4 (pending ask near the tail) closed. 5 (cancel takes the turn of a need walk) is with Task 17.

# Re-review of the fix for R1, R2 and R4: fix9.patch (24 December, 08:55 UTC)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t19/treeP`. For Task 19's ten main files it is the worktree plus the patch plus the `// TEMP` lines. Line numbers are those of treeP.
Own runs: small Java programs on the classes of t19p1 (`Back`, `YawBack`, `TurnSet`) and scripts on the logs, in `/tmp/claude-0/s/710832795560/scratchpad/r19/`. No game run by the reviewer.

**Verdict: no MUST FIX. R1, R2 and R4 are closed.** t19p1 is green, 13 of 13: six corridor copies, the gap scenes and two urgent trips. t19p2 was still running when I wrote this.

**Two corrections to my R1.** (1) The table said "10 / 8 headings open". That was the number of the last heading in the log, not a count; I took it out. (2) The swap that I proposed is no general fix. On the straight way into the gap, 199 would pass 198 with -0.28 between the trunks (0.50 is the least), so the builder is right there. For the pair 6 and 5 it would have worked (0.56). Stepping back is the better rule.

## 1. The step back (`TravelFollow` 297 to 309 and 448 to 456, `TravelOrder.stepBack`)

- **It ends.** For both logged pairs the way opens after 0.15 and 0.20 blocks straight back, and after a turn of 30 degrees on the spot also with no step at all. So the unit test, which moves the animal without a turn, asks more than the game needs. In t19p1 four such holds came up, and the held animal was held for at most about 30 ticks (before: 140 and 160). Over the six corridor copies the longest wait for one mate was 86 ticks (t19o2: 158), and the close-up took 220 ticks at most (t19o2: 390; the limit is 400).
- **The limit** is still the 160 ticks for each mate: the step is taken only while `Turn.waits` is true.
- **Into the mate behind: no.** The step goes through the steering and the guard, which keep the gap to every mate. In my model of the logged herds the least gap on the way was 0.57 (0.50 is the least). When the straight way back is closed, it steps to the side.
- **A chain.** A later one behind that waits for it and closes its way steps back too. In the model of the failed run, with the others frozen the held animal had no way in 200 ticks; with the chain it had one after 26. The chain stops at once when the first one has room, because that one then stands and names no blocker. Only the later one in the order gives way, so no two step back from each other, and there is no ring.
- **A wall behind.** Those headings are masked, so it goes to the side. With no side free it stands until the 160 ticks are over, as before the patch. The same holds with a mate of an earlier rank right behind it. Read from the code; the runs do not show it.

## 2. The set of given-up mates (`TravelOrder.Turn`)

Right. Measured on the real class over 20,000 ticks: with 1, 2, 3 and 6 standing mates it is free from tick 160, 320, 480 and 960, and stays free. It is emptied when the animal is no longer in single file and when it enters travel. Both are right: at the next gap a mate counts again.

## 3. The look with no goal (`FollowFormation.Headway.findsNoGoal`)

Right: the same wait as after a failed ask, and a change of aim clears it (`aimAt`, `restart`), so a way out of the water is not held back. **No test of its own is needed**: it changes the cost only, and the path scenes show that an ask still comes.

## 4. The rest of the patch

Nothing else changes, and it has no trace. treeP has four more test copies in `common/src/generated` (corridor 4 to 6, urgent trip 2). They are not in the patch and must stay out of the commit.

## NOTE

- **R7. The older cause is still there, in Task 18's file.** The held animal already asks the one in its way to step aside (`CrowdRelief.makeWay`). `requestSideStepOutOf` (338 to 341) refuses when the other's centre is 1.8 or more beside the line (width 0.8, gap 0.5, margin 0.5). Both logged animals stood 1.9 beside it, so the answer was "already clear", while their trunks closed the way. The patch helps only in single file. In the open the same refusal can still cost up to 160 ticks. Read from the code and worked out from the log, not run. For Task 18.
- **R8. The count of 160 begins again when the mate is out of the look for one tick** (`Turn.waits`, `first == null`). With a mate that drops out in 1 tick of 100, the real class never gives up in 20,000 ticks. An animal that steps back moves itself, so it can cross the limit of the look (2.3 blocks). Not seen in t19p1. If a long wait shows up in Tasks 28 and 29, look here first.

# Review of fix10.patch: a late member at the end of an urgent trip (24 December, 11:02 UTC)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t19/tree_10x`. Logs: `fast/g4u2` (before the fix) and the first part of `fast/g4v2` (with the fix).
Own runs: small Java programs on the classes of `t19/o10x` (`Late`, `EndIn`) and scripts on the logs, in `/tmp/claude-0/s/710832795560/scratchpad/r19/`. No game run by the reviewer.

**Verdict: no MUST FIX.** Before the commit, wait for the end of `fast/g4v2` and for `fast/g4x1`, above all its water and corridor scenes. At 11:01, 11 of the 16 urgent copies of g4v2 were through with no failure, and g4x1 had just started. In those 11 the new goal came up once, so the green copies alone say little about the cure.

## The cause: yes, in all three copies

| Copy | Late member | What the log shows | Places it may take |
| --- | --- | --- | --- |
| first | id 16, rank 15, 5.5 behind its slot | stands, every way closed by a mate, blocked for over 200 ticks, never a path | none free; 0.17 to 0.27 to the next trunk at its slot |
| x7 | id 162, rank 28, 7.5 to 8.5 behind | paces across the lane behind the column, never a path | none free; 0.67 to 0.87 at its slot |
| x5 | id 233, rank 28, 7.6 to 8.8 behind | the same | none free; 0.67 to 0.93 at its slot |

- 1.0 is needed. No trunk is in any of the three slots, so the cure gives each of them a path.
- The first copy is certain. For the two that pace I worked it out. The progress rule on their logged places gives 7 and 6 asks, so they do count as stuck. The mates behind and beside are not logged after they arrive. The result needs the mate behind to have walked on to its own slot, which the code does (`AHEAD_GAP`, -0.5). Had it stopped where it arrived, one place would have been free.

## The questions

- **Only for the close-up: yes.** `closesUp` is true while the herd settles, and for a member that is still late after that. On the way `fallbackArc` is as before.
- **Inside a mate for good: possible at the edge, not normal.** Model: one lane, mates ahead and behind from 1.0 short of their slots to 0.5 past them, path end 0 to 2 before the slot. Of 441 cases 385 come within 1.0 of the slot, and 32 end with the trunks inside each other (Brachiosaurus: 385 and 50). It needs a front mate that stopped short and a rear mate that went past its slot. The model has no unstack, which starts after the 20 ticks of grace. The path that `closeUp` asks for within 4 blocks has the same risk today, with no look at mates at all. See R9.
- **Two that swap for ever: no.** The patch adds no change of slots. The old one needs a gain of 1 block each time, so it ends. In g4v2 a member changed its slot while it was on such a path (id 21, rank 6 to 12) and arrived about 80 ticks after the ask.
- **Narrow place:** no path to a slot where only one fits; it stays as before.
- **Bank:** see R10.
- **Brachiosaurus:** the cure works there too. The tight pitch is 6.65 and the trunk 5.55 long, so a mate that is 1.0 off its slot leaves 0.1, and the slot counts as clear.
- **Unit tests: red for their own reason.** Without the new rule the first call gives NaN in place of 25.5. The case with a mate in the slot and the case with no room for two each guard one condition. In `MateViewTest` the mate 1.8 away tells `standsIn` from `isTaken`. That only a closing member uses the rule is covered by the GameTest alone.

## NOTE

- **R9.** The Javadoc of `MateView.standsIn` says "the steering then makes the room". Between two mates it does not always. If a scene ever shows two trunks inside each other after the close-up, look here first.
- **R10.** `arcAtTheEnd` says that nobody else goes to the slot. At a bank that is not so: there `slot` is the shore place of `HerdLeading.shoreFor`, the same arc for each member that is still in the water. Two in the same lane can get a path to one spot, because a mate that walks does not count. `fallbackArc` has the same gap today. Read from the code, not seen. Correct the sentence, and look at the water scenes of g4x1.

# Review of fix12.patch (24 December, 11:27 UTC)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t19/tree_12`. Run seen: `fast/g4f1` (tree12x, over at 11:25): 4 of its tests red. `g4f1r` and `g4f2` had no result yet.
Own runs: small Java programs on the classes of `t19/o_tree_12` (`Scene12`, `Round`) and scripts on the logs, in `/tmp/claude-0/s/710832795560/scratchpad/r19/`. No game run by the reviewer.

**Verdict: 2 MUST FIX. Neither is in the two cures: one is the new scene, one is the red leader scene.**

## MUST FIX

### S1. The forced scene is red with the fix: 3 of 6 copies in g4f1

`G/HerdTravelGameTests.java` 485 to 640, `aMemberBehindAClosedColumn...`. Two reasons, and neither is the fault that it is meant to show:

- **"38 is 1.71 blocks from its slot"** (1 copy). `chooseLate` (572) takes the last member with a mate ahead and behind, so it can be one of an outer lane. In my model with the real masks such a member walks round the column by steering alone and stops 1.5 to 1.8 beside its slot, in 120 of 120 cases. There `closeUp` (`TravelFollow` 546) rests, because it is within 2.0 (`FALLBACK_CLOSE_ENOUGH`), so no path is asked. The limit of the test is 1.5. The game log does not name the lane, so that this copy went that way is my reading of it.
- **"the eleven have not arrived"** (2 copies). `haveOthersArrived` (605) wants all eleven within 1.0 in one tick of the 400 of the close-up. One that rests between 1.0 and 2.0 is enough to miss it. Then the scene never begins.

Fix: when SETTLING begins, put all eleven on their places and freeze them, and take the late one from the middle lane. In my model it cannot go round there: 0 of 60 came nearer than 5 blocks. Then run it at least 10 times with the fix and at least 5 times on tree12red.

**Is it red on the old code for this reason?** By the rule, yes. With the front mate 0.9 short, the old `fallbackArc` finds nothing and the new rule gives the slot, in all three lanes. With the front mate on its slot the old code would find the slot too, so the 0.9 is what makes the scene. In an outer lane, though, the old code can be red for the first reason above, and that proves nothing. The scene shows the goal rule only; the 40 ticks are covered by the unit test of `waitsOnPurpose` alone.

### S2. `aleaderwithnootheradultgoesbacktoitsyoungafteritstrip` is red with fix12 too: 1 of 6 in g4f1 (x5)

So "fix10 reached the late members" does not explain it. After the close-up, fix12 is the same as the code without the patch. During the close-up it can hardly act there: the herd has two members, the only mate is the leader, and the slot is normally a free place. The counts do not show a link either: about 3 of 25 against 0 of 13 is what one fault of 12 percent gives by chance in 1 of 5 tries. It is probably older than the patch. I have not found its cause.
Before the commit: at least 25 copies on asmH without the patch. If it is red there too, it belongs to the task that owns the scene, and it must be listed as open.

## The questions

- **Only in the close-up: true.** `closesUpNow` needs a standing leader (PAUSED, GATHERING, SETTLING) and `closesUp` (SETTLING, or late). `late` is emptied at the start of each journey, so in PAUSED and GATHERING it is empty. What is left is SETTLING. For all others `waitsOnPurpose` gives what `isWaiting` gave.
- **Many paths at once: no pile seen.** In the 24 logged urgent copies at most 4 of 36 were held for 40 ticks and more than 2 blocks from their slot at one time. The gate lets 2 per tick through and each member once per 60 ticks, so even 35 at once are served in about 18 ticks. Each has a slot of its own. The stuck ladder does not start sooner: it reads the steering, not this rule.
- **A mate that is walked through.** `LevelBodies.crowdedBy` (608) counts a body on a herd path too, so a standing mate of a later rank steps away after 10 ticks. In the 3 logged paths of g4v2 that was one mate: 1.36 from its slot, back after 45 ticks. No lasting disorder.
- **The 40 ticks are needed.** With fix10, copy x13 failed because a member with a slot in another lane yielded to mates that had arrived until the end.
- **Brachiosaurus:** the rules hold (0.1 is left between trunks). But its window is up to 120 ticks, it walks at 1.3 blocks per second, and a mate is walked through for much longer than 10 ticks. No scene covers it. See R11.

## NOTE

- **R11.** A close-up of a tight Brachiosaurus column has no game run. From code only.
- **R12.** A member that rests between 1.5 and 2.0 from its slot also threatens the urgent scene, whose limit is 1.5. In g4v2 six members stood between 1.4 and 2.0 for 80 to 120 ticks before they came in. If that scene is red again with "is 1.6 blocks from its slot", this is why. A path for one that stands there for the stuck window would end it.
