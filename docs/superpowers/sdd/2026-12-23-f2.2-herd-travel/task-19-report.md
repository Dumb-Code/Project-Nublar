# Task 19 report: trail, slots and bands

STATUS: done. All code and tests are in the worktree (08:57 UTC, 444 of 444 unit tests of the herd package pass), the review and both re-reviews are answered. The last tree with this code (P, runs t19p1 and t19p2) passed 22 of 22 scenes: twelve corridors, six gaps, four urgent trips. What is open is listed under "Open points". The names below are fixed. The gate of group 4 found one fault of this task; its cure is fix13, see "The end of the close-up". At 12:40 UTC fix13 was in the group 4 tree (`scratchpad/asmJ`) and in `scratchpad/g5b`, but not yet in the worktree. For groups 5 and 6 there are test patches (`far3.patch`, `t29c.patch`) and, for `smallLeaderMovesKeepGraze`, `small.patch` to `small3.patch` with one line of game code in GrazeFollow. Measured and rejected: `graze.py`, `side.py`, `unstack.patch`, `r12.patch`, `scene14.patch`.

## Names for Task 21 (journeys)

`S/PathAsk.java` (one per asker; keep it with the animal, never in a `DinoGroup`: it holds the animal's navigation while an ask is pending):

```text
enum State { IDLE, PENDING, TAKEN, FAILED }
State ask(Dinosaur animal, BlockPos goal, float speed, int closeEnough, boolean mustReach);
State state();
void cancel();                               // gives up a pending ask and leaves the line of the search; IDLE after it
boolean dropEndedWalk(Dinosaur animal);      // see below
```
- `ask` at most once per tick (a second call in the tick gives the same answer). PENDING: refused, nothing changed, ask again next tick with the same goal. TAKEN: the navigation has the path, the walk target (goal, speed, closeEnough) is written in the same tick, and the walk behaviour runs no second search. FAILED: nothing is written (no path, a path that leads nowhere, or `mustReach` and the path ends before the goal).
- **Trap:** the library's walk pauses 0 to 39 ticks after a stuck stop. The animal walks on the path at once, so it can be at the goal before the walk behaviour starts. The behaviour then never starts, and nobody takes the walk target away. `dropEndedWalk` does it: call it in each leader tick before "the walk ended" is read. It touches only the walk target that this ask wrote.
- Name the goal, set the limits, then ask.

`S/LeaderTrail.java`:
```text
enum Mark { NONE, JUMP, SWIM }
int record(double x, double y, double z);                              // Mark.NONE
int record(double x, double y, double z, Mark mark, double jumpRise);  // call it each tick; a mark given between two points goes to the next point
int before(int index);                                                 // the index of the point before the one that record gave; in place of floorMod(index - 1, CAPACITY)
Mark markAt(double arc);   double jumpRiseAt(double arc);              // of the first point at or past the arc: how the leader came through that place
double highestJump(double fromArc, double toArc);                      // 0 with none
boolean hasSwim(double fromArc, double toArc);
int capacity();
```
An index is good until the next `record`.

`S/DinoGroup.java`: `journey()`, `journeyPhase()`, `remove` with `journey.forget(member)`, `closesRanks()` in the formation rule and the lines for the followers are built as your report has them. More for `HerdLeading.java`:
- `travel`: the lines `if (group.orderDirty()) group.setTravelOrder(followersByDistance(...))` go. A member that joins or loads is added at the end by the layout itself; a new sort would give each member another slot. In their place: `group.refreshLayout(level);` (once per tick, any caller).
- `gather`: count only the leader's own band: `if (!group.inLeadersBand(id)) continue;` ("the leader waits for its own band").

## Names for Task 18 (bodies)

- `DinoGroup.pitchOf(UUID)`: as you asked.
- `MateView.sees(headingX, headingZ, offsetX, offsetZ)`: as "Shared names" has it.
- `HerdSteering`: `cadence(group.size())` becomes `cadence(group.membersPerBand(this.dinosaur))`, and `group.tryEvaluate(now)` becomes `group.tryEvaluate(this.dinosaur, now)` (10 evaluations per band and tick).
- `DinoGroup.isSameBand(UUID, UUID)`.

## Names for Task 20 (rosters)

- `Band` and the travel order read `HerdRoster.version()` once per tick and take in the loaded members when it changed. So it has to rise with each join, leave, load and unload.
- `DinoGroup` holds `new FallbackBudget()` (one per herd) and gives it with `fallbacks()`. The followers call neither `tryAcquire` nor another method of it: only `HerdMoveControl.fallbackRequested(goal)` right before each ask.

## Lines for the lists (Task 20)

Gone: the functions, entries, environments and JSON of `stackedmembersseparate` (its rule: `HerdBodyGameTests.threeMembersOnOneBlockSeparateWithinOneHundredTicks`, Task 18) and `herdpassescorridor` (its rule: `HerdTravelGameTests.aTwentyAnimalHerdPassesATwoWideCorridorInSingleFileAndRegroups`), and `herdpassescorridor` in `SPECIES_RECORD_ENVIRONMENTS`. The constant `HerdGameTests.CORRIDOR` stays (a test of Task 14 uses the template).

`GameTestInit`:
```java
        TEST_FUNCTIONS.register("afollowerwhosefallbacksearchisrefusedfortentickskeepssteeringandmovesandthenwalksitspath",
                () -> HerdTravelGameTests::aFollowerWhoseFallbackSearchIsRefusedForTenTicksKeepsSteeringAndMovesAndThenWalksItsPath);
        TEST_FUNCTIONS.register("atakenfallbackpathissearchedonce",
                () -> HerdTravelGameTests::aTakenFallbackPathIsSearchedOnce);
        TEST_FUNCTIONS.register("aneedwalkthatstartswhileafallbackispendingcancelsit",
                () -> HerdTravelGameTests::aNeedWalkThatStartsWhileAFallbackIsPendingCancelsIt);
        TEST_FUNCTIONS.register("acancelledfallbackdelaysnootheranimal",
                () -> HerdTravelGameTests::aCancelledFallbackDelaysNoOtherAnimal);
        TEST_FUNCTIONS.register("atwentyanimalherdpassesatwowidecorridorinsinglefileandregroups",
                () -> HerdTravelGameTests::aTwentyAnimalHerdPassesATwoWideCorridorInSingleFileAndRegroups);
        TEST_FUNCTIONS.register("aherdofthirtysixwalksasthreebandsononeroute",
                () -> HerdTravelGameTests::aHerdOfThirtySixWalksAsThreeBandsOnOneRoute);
        TEST_FUNCTIONS.register("inagapthebandscloseuptoonefileandopenagainbehindit",
                () -> HerdTravelGameTests::inAGapTheBandsCloseUpToOneFileAndOpenAgainBehindIt);
        TEST_FUNCTIONS.register("onanurgenttripaherdofthirtysixisoneformation",
                () -> HerdTravelGameTests::onAnUrgentTripAHerdOfThirtySixIsOneFormation);
        TEST_FUNCTIONS.register("amemberthatjoinsinthetickthejourneystartsgetsaslot",
                () -> HerdTravelGameTests::aMemberThatJoinsInTheTickTheJourneyStartsGetsASlot);
        TEST_FUNCTIONS.register("amemberthatloadsduringajourneygetsaslot",
                () -> HerdTravelGameTests::aMemberThatLoadsDuringAJourneyGetsASlot);
        TEST_FUNCTIONS.register("aslowherddoesnotbunchupwhenamemberjoinsfromtheside",
                () -> HerdTravelGameTests::aSlowHerdDoesNotBunchUpWhenAMemberJoinsFromTheSide);
        TEST_FUNCTIONS.register("inaherdoffiftyinalongcorridorthelastmembercrosses",
                () -> HerdTravelGameTests::inAHerdOfFiftyInALongCorridorTheLastMemberCrosses);
        TEST_FUNCTIONS.register("amemberaheadofitsslotattheendgoesbacktoit",
                () -> HerdTravelGameTests::aMemberAheadOfItsSlotAtTheEndGoesBackToIt);
```
`ModGameTestProvider`, the entries (all thirteen keys also go into `SCALE_SCENE_ENVIRONMENTS`: species records, path budget 4, clock):
```java
            new TestEntry("afollowerwhosefallbacksearchisrefusedfortentickskeepssteeringandmovesandthenwalksitspath", HerdScenes.FIELD, 1200,
                    environment("afollowerwhosefallbacksearchisrefusedfortentickskeepssteeringandmovesandthenwalksitspath"), true, true, 0),
            new TestEntry("atakenfallbackpathissearchedonce", HerdScenes.FIELD, 900,
                    environment("atakenfallbackpathissearchedonce"), true, true, 0),
            new TestEntry("aneedwalkthatstartswhileafallbackispendingcancelsit", HerdScenes.FIELD, 900,
                    environment("aneedwalkthatstartswhileafallbackispendingcancelsit"), true, true, 0),
            new TestEntry("acancelledfallbackdelaysnootheranimal", HerdScenes.FIELD, 600,
                    environment("acancelledfallbackdelaysnootheranimal"), true, true, 0),
            new TestEntry("atwentyanimalherdpassesatwowidecorridorinsinglefileandregroups", HerdGameTests.TRACK, 3000,
                    environment("atwentyanimalherdpassesatwowidecorridorinsinglefileandregroups"), true, true, HerdScaleGameTests.SMALL_PADDING),
            new TestEntry("aherdofthirtysixwalksasthreebandsononeroute", HerdScenes.FIELD, 2800,
                    environment("aherdofthirtysixwalksasthreebandsononeroute"), true, true, 0),
            new TestEntry("inagapthebandscloseuptoonefileandopenagainbehindit", HerdScenes.FIELD, 3400,
                    environment("inagapthebandscloseuptoonefileandopenagainbehindit"), true, true, 0),
            new TestEntry("onanurgenttripaherdofthirtysixisoneformation", HerdScenes.FIELD, 2200,
                    environment("onanurgenttripaherdofthirtysixisoneformation"), true, true, 0),
            new TestEntry("amemberthatjoinsinthetickthejourneystartsgetsaslot", HerdScenes.FIELD, 1600,
                    environment("amemberthatjoinsinthetickthejourneystartsgetsaslot"), true, true, 0),
            new TestEntry("amemberthatloadsduringajourneygetsaslot", HerdScenes.FIELD, 1800,
                    environment("amemberthatloadsduringajourneygetsaslot"), true, true, 0),
            new TestEntry("aslowherddoesnotbunchupwhenamemberjoinsfromtheside", HerdScenes.FIELD, 2800,
                    environment("aslowherddoesnotbunchupwhenamemberjoinsfromtheside"), true, true, 0),
            new TestEntry("inaherdoffiftyinalongcorridorthelastmembercrosses", HerdScaleGameTests.STRIP, 7000,
                    environment("inaherdoffiftyinalongcorridorthelastmembercrosses"), true, true, HerdScaleGameTests.LARGE_PADDING),
            new TestEntry("amemberaheadofitsslotattheendgoesbacktoit", HerdScenes.FIELD, 1200,
                    environment("amemberaheadofitsslotattheendgoesbacktoit"), true, true, 0),
```

## More lines for others

- **Task 17:** note 5 of the review: `PathAsk.cancel` calls `withdrawRequest`, which gives up whatever request the animal has open. When a need walk asks in the same tick before the follower stops, it loses its turn once. Proposal: `withdrawRequest(BlockPos goal)` that only gives up a request for that goal.
- **Task 18:** `setInFile`, `isInFile` and `yieldBlocker` are in the worktree and used. The line in `HerdSteering.crowderOn` (the steering looks as far as the guard) is in too.
- **Task 20, `GroupManager`:** its Javadoc says that an unloaded member keeps its place in the travel order. It leaves the order and comes back at the end.
- **Task 21:** its lines in my files are read and in the worktree: `tf.py` (`leaveWater`, a member behind a short trail), `tf2.py` (`columnBlocks` lays the settled herd on a call; while the herd settles each band goes to its own slot), `tf3.py` with `goesAshore` (the shore in place of a slot in the water). The shore lines are not in tree L.
- **Task 22:** nothing now. My later change to grazing (`t19/graze.py`, for Task 29) has the place for its pen test: `GrazeFollow.mayGoTo`.

## Unit tests that moved or changed their name

| Before | Now |
| --- | --- |
| `LeaderTrailTest.ringBufferKeepsTheNewest128` | `LeaderTrailTest.theTrailKeepsTheColumnLengthPlusSixteenAndAtLeast128` |
| `DinoGroupTest.layoutGivesEachFollowerItsOwnTarget` | `BandTest`, same name |
| `DinoGroupTest.slotDistanceComesFromTheLatestLayout` | `BandTest`, same name |
| `DinoGroupTest.tenEvaluationsPerTickAtMost` | `BandTest`, same name |
| `DinoGroupTest.joinDuringTravelMarksTheOrderDirty` | `BandTest.aMemberThatJoinsDuringTravelIsAtTheEndOfTheOrderInThatTick` |

`DinoGroupTest.leaveDropsSpotAndOrderPlace` and `rankIsLeaderThenTravelOrder` stay. The layout tests of `TravelOrderTest` keep their names and have the two pitches now. No other test is gone.

New since the review, each one red on the rule before it:

| Test | On the old rule |
| --- | --- |
| `BandTest.aBandClosesUpWithTheWayThatItHasLeftToANarrowPlace`, `whileABandClosesItsLeadNeedsTheCatchUpPaceAtMost`, `noSlotJumpsWhenABandCloses` | their first form: the slot stayed at 167.1 where 180.5 is right |
| `MateViewTest.aMemberThatWalksAsFastAsItsMateIsNotStuck` (with three more on standing, swaying and a mate that comes nearer) | stuck at tick 40 |
| `MateViewTest.aPlaceOnWhichAMateStandsIsTaken`, `TravelOrderTest.aFallbackPathDoesNotEndWhereAMateStands`, `aPathToTheTailEndsAtTheFirstPlaceWhereNoMateStands` | the first was red; the two others test a new parameter and a new method |

## Values that are a guess

| Value | Where | What it does |
| --- | --- | --- |
| 270 ticks | `Band.OPENING_TICKS` | a band that closed up is open again after this time |
| 100 ticks | `TravelFollow.LEAD_STUCK_TICKS` | a band's first animal with no progress for this long does not hold its band |
| 12 blocks | `TravelOrder.BESIDE_TRAIL` | a band's first animal farther beside the trail does not hold its band |
| 4 blocks | `TravelOrder.CLOSE_UP_RANGE` | at most this far behind its slot a member goes straight to it, and eases in behind a standing leader |
| row step + 0.5 blocks | `TravelFollow.followMates` | as near as this to a mate, a member with no slot has nothing to catch up |
| 1 block | `TravelFollow.CLEARLY_AHEAD` | in single file, two members nearer to each other than this along the way keep their places in the order |
| 1 block, each 10 ticks | `TravelOrder.CHANGE_GAIN`, `TravelFollow.CHANGE_LOOK_TICKS` | at the close-up two members change slots when their ways get shorter together by this much; a member looks this often |
| 160 ticks | `ContextSteering.MAX_WAIT_TICKS` (it exists) | also the longest wait for one mate in single file |

Not a guess: 122 ticks for `Band.CLOSING_TICKS` (13.4 blocks at the 0.110 blocks per tick that the catch-up pace is faster than the leader), and the way over which a band closes (`TravelOrder.catchUpWay`, from the two speeds: 1.8 times the blocks to gain). 4 blocks for `SLOT_MOVES_ON` (8 blocks of path at 0.198 blocks per tick, the leader at 0.088: 3.6).
In the GameTests: a member is at its slot within 1.5 blocks; the gap between bands may be 3 blocks off; at most one member in four may pass a corridor on a path; the follower of the refused search must come 2 of about 4 blocks nearer in 40 ticks.

## Costs

Counted from the code, for one Gallimimus herd and one tick; not measured in time (Tasks 28 and 29 do that).

| Work per tick | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| Slots laid (once per herd and tick) | 11 | 19 | 49 | 99 | linear |
| Trail segments read to find the followers' places, average (12 blocks each side of the last place) | 275 | 475 | 1,225 | 2,475 | linear |
| The same, worst case: each follower more than 12 blocks beside the trail reads all of it (128, 128, 154, 294 points) | 1,400 | 2,400 | 7,500 | 29,000 | n x the trail; only while they are that far off |
| Steering evaluations at most | 10 | 10 | 50 | 90 | 10 per band |
| Queue before a gap, average | 0 | 0 | 0 | 0 | only where the trail ahead has room for one |
| Queue, worst case: the whole herd stands in a crowd before the gap, mates compared | 130 | 380 | 2,450 | about 6,000 | each looks 7.6 blocks far, where about 60 bodies fit: linear from there on. Each comparison reads 15 trail segments |
| Ground looked at ahead of each band but the first, for a narrow place: at most 24 places | 0 | 0 | 96 | 192 | per band, linear |
| The free end of a fallback path: at most 9 places, each against the mates within 16 blocks | only when a path is asked for the first time | | | | not per tick |
| Fallback paths granted | 2 | 2 | 2 | 2 | constant per herd |

## Changes to the plan text (for the controller)

- The gap between bands (A7, A13): the plan says that the gap closes "at the band's place on the trail". Its own "In game" line and its test ask that the bands close up at a short gap. Both cannot be: closed only when it is at the gap, a band comes through 13.2 blocks behind the one ahead (trees K, twice). I follow the second. A band now closes with the way that it has left to the narrow place, over 1.8 times the blocks that it has to gain (24.1 blocks for a Gallimimus), and opens again when its last row is behind it. Where narrow places lie less than about 20 blocks apart, the bands stay closed.
- Point 7, a member with no slot: "its progress is its distance to the nearest mate that it sees" gets: or its own way toward its mates. Reason: when both walk at one pace, that distance does not change. A Brachiosaurus that walked freely counted as stuck, got a path and ended inside a mate (Task 18's trace, tick 230).
- Point 5: a fallback path does not end where a mate stands. Its end moves on along the trail, or the path is not taken. Not covered: a mate that stops there while the walk is under way.

- Point 5, the fallback path: "to a fixed trail point in the member's own lane" gets: at most 4 blocks past its slot, and where two animals fit beside each other, with 2 such blocks before it (a path ends up to 2 blocks early); with no such place it asks for none, unless blocks stop it. Reason: a path that ended in a corridor left the member beside a mate (review, side by side).
- Point 4, new lines: in a place with room for one, and 7 blocks before it, the travel order says who goes first, and the next one goes when that is a tight row step ahead. The order follows the file: a member that is 1 block or more behind a mate whose place comes later changes places with it, and so do two of which the one behind cannot get on because of the one in front. A member waits for one mate at most 160 ticks. One that closes every way for the mate it waits for steps back until that one has a way. So a member can change its band in a gap. Reason: nobody can overtake in a gap, and a wedge that becomes a file has rear ranks ahead of front ranks.
- Point 4, the end of a journey: two members near each other change their slots when that makes their ways shorter together by 1 block or more. Reason: each stood in the lane of the other and waited for it.
- Point 4: the bands close up on an urgent trip only in a herd above its limit. A herd of one band keeps its open rows then.

## Optional herd scenes (state at the commit of group 4; for today see "Task 29's scenes on g5b")

- `herdtravelsalongtrail` and `grazingherdholdshardminimum` fail at the baseline too (ledger, step 3) and in the runs of this task: two grazing animals stand too near. In `herdtravelsalongtrail` (run t19f) that was about 540 ticks after the arrival. No rule of grazing changed here. Task 29 makes them required, so the spacing in grazing needs an owner before that.
- `smallleadermoveskeepgraze` fails at the baseline too.
- `herdcrossesforest` passed on Fabric at the baseline and failed on NeoForge. In trees K and L it fails by its pass condition and not by speed: in K the leader is there before tick 801, the herd grazes from tick 1201, and all 20 are round it at 1601. The test then waits until 2400 for two that stand still at 10.3 and 10.6 blocks from the centre, where 10.0 is allowed. A spot may lie at the edge of the area, and a body stops up to 1.5 blocks before it.
- The grazing scenes have their own report (`diag-graze/report.md`). The change that came out of it (`t19/graze.py` with `t19/side.py`) is measured and rejected.

## The two scenes with a narrow place: what the logs say (treeGd = t19f, treeHd = t19h)

Ticks count from the call of the leader. A member is through when it is past the exit.

### Corridor of 20 (10 blocks long, exit at x 24)

| Tick | G through / in / before | H through / in / before | Who holds whom |
| --- | --- | --- | --- |
| 300 | 1 / 3 / 15 | 1 / 3 / 15 | the file moves with the leader |
| 400 | 3 / 3 / 13 | 3 / 3 / 13 | r4 stands at the exit (G 23.1, H 22.4 to 23.6), nobody ahead of it in the corridor; r2 and r3 are 2 to 8 blocks behind the exit. r5 to r8 stand behind r4 |
| 500 | 5 / 2 / 12 | 3 / 3 / 12 | G: r4 is out after a pause of 100 ticks; H: after 130 |
| 600 | 7 / 3 / 9 | 7 / 2 / 10 | steady from here: 35 ticks per animal in G, 36 in H |
| 700 | 10 / 2 / 7 | 10 / 2 / 7 | the leader arrived at 690 |
| 800 | 13 / 2 / 4 | 13 / 2 / 4 | |
| 900 | 15 / 3 / 1 | 15 / 3 / 1 | r16 stands at the exit behind r15 for a short time in both |
| 1000 | 18 / 1 / 0 | 18 / 1 / 0 | only r19 is left |
| 1020 | 19 | 18 | G: r19 comes out at z 0.0. H: r19 comes at z -0.5 and stands at 23.6 from 1040 to 1060 behind r18, which eases into its slot at 0.015 to 0.03 blocks per tick, 3 blocks ahead |
| 1070 | | 19 | r19 is 1.62 blocks from its slot when the close-up ends at 1080 to 1090; the test asks for 1.5 |

Which change makes the difference: **none that the log shows.** Until r18 the two runs are 0 to 50 ticks apart. H fails by 0.12 blocks, because r19 lost 50 ticks behind r18 at the exit. H differs from G in the tight gap in file, in the rest near the slot, and in newer files of Tasks 17, 18 and 21, and there is one run of each. So G passed with about 30 ticks to spare, and that is luck as much as a fix.

### Gap of 36 (3 blocks long, exit at x 20)

- G: 32 of 35 through when the close-up ends (1560). Steady flow of 30 to 35 ticks per animal, and three pauses of 170, 140 and 150 ticks (460 in all) before the wall: r8, r32 and r33 stand first, every heading closed, the nearest mates 3.0 to 4.0 blocks off.
- H says nothing about the gap: **the leader did not get away.** The journey ended NO_PROGRESS after 487 ticks, 1.1 blocks from the start. The log lines of tree J name the rule that stops a leader at the start: "guard, a mate ahead" (the least distance to a mate). My first candidate, `BodyGuard.holdTurn`, was wrong. The cause was my scene, see the repair below.

### The best possible times

| | Corridor of 20 | Gap of 36 |
| --- | --- | --- |
| First follower through | 290 | 180 |
| The others in one file at the leader's pace (2.8 blocks / 0.088 = 32 ticks each) | 18 x 32 = 576: last one at 866 | 34 x 32 = 1,088: last one at 1,268 |
| Faster is possible at the catch-up pace (2.8 / 0.198 = 14 ticks each), but nobody passes before its slot does | last slot is out at about 650 | last slot is out at about 1,145 |
| From the exit to the last slot | 4 blocks, about 40 ticks | 2.4 blocks, about 30 ticks |
| Best possible end | 690 to 910 | 1,175 to 1,300 |
| The close-up ends (arrival + 400) | 1,090 | 1,570 |
| Spare | 180 to 400 | 270 to 395 |
| Seen | 1,040 in G, not in H | not in G: r33 at 1,640, r34 and r35 later |

So the time is enough for a queue with no stop, also at the leader's pace. The limit is the 400 ticks after the arrival (`JourneyPolicy.CLOSE_UP_TICKS`) and not the 3,400 ticks of the test: after the close-up the test cannot pass any more. In G the three pauses (460 ticks) are more than the spare time (270 to 395).

### What the second diagnosis found, and what is built (trees J and K)

A second agent read the same logs without my explanation (`diag-gap/report.md` in the scratch folder). It agrees on the times and on "G passed by luck". It found the cause of the stop at the exit, which I had described and not explained.

| Cause | Proof | Change |
| --- | --- | --- |
| Before the gap the waiting animals kept the open distance of 1.0, so the first could not turn in | G: pauses of 170, 150 and 140 ticks. J, with the tight distance: the longest is 140, the others 70 to 90 (one run) | A follower with room for one ahead keeps the tight distance (`HerdMoveControl.setInFile`, Task 18; `TravelFollow`, `FollowFormation`) |
| At the exit an animal waited for a mate that was out already and walked sideways to its lane: its place in the file does not get on then | H: 10 of 19 animals stopped so. J: r34 stood 105 ticks in the gap for r33, and the two last members came too late | Nobody waits for a mate that is out of the narrow part (`TravelFollow.lookInFile`) |
| Two before the gap held each other: one had no free way because of the other, and the other waited for it in the file | G: 46 and 52 for 130 ticks. Computed: 46 has no open heading, also at a slow pace; 52 has one | Nobody waits for a mate that stands because of oneself (`TravelFollow.isHeldBy`; needs `HerdMoveControl.yieldBlocker()`, Task 18) |

**The last rule was wrong, and so was my reason for it.** I wrote that two animals cannot change the right of way in each tick. They did, in tree L (r11 and r12, ticks 490 to 520): each was let go because of the other, both went, and they closed the opening for each other. It is replaced, see "The right of way" below.

**Repair of the scenes, no easier test:** my scenes set the animals 2.4 blocks apart in line. That is a gap of 0.77 between two trunks, and 1.0 is the least, so all of them moved apart at once in the first ticks, in an order that hangs on random ids. The plan gives no number. Now 3.0 blocks, in 9 rows for the 36 and 5 rows for the 50, and `Travel.assertKeepsDistance` checks it at the start of each scene. `HerdScaleGameTests.START_STEP` has the same 2.4; the baseline of the package was measured with it, so Tasks 28 and 29 decide.

No time limit changed: not the 400 ticks of the close-up, not the ticks of a test.
Two members at the close-up that stand in the lanes of each other change their slots (`TravelOrder.shouldChangeSlots`, seen in the urgent trip of t19g: r21 and r22 for 300 ticks). Two that join in one tick come in the order in which they joined.

## The right of way before a narrow place (trees O and P)

| What the log showed | Ticks lost | Change |
| --- | --- | --- |
| L, second run, and N: the right of way went by place and by "stands because of me". Both change while two walk, so both went | 240 and 350 | Only the travel order counts (tree O) |
| N: r13 went although it was not its turn, because its 160 ticks were over. The count ran over the whole queue, and the last of 20 waits for 600 | in the 350 above | The 160 ticks count for each mate |
| O, second run, 198/199 and 5/6: the one that waits stands so near that the one ahead cannot turn in | 240 and 190 | The one that waits steps back. With the logged places and the real classes a quarter of a block opens the way |
| Review R2: with two mates that stand, the wait never ended | none seen | The given-up mates are a set; tested over 2,000 ticks |

The review proposed that the two change places (R1). For 198/199 that does not fit: 199 would have 0.13 blocks to pass 198, and 0.50 is the least. For 5/6 it would (0.86).
The longest time in which a waiting animal closed every way of the one ahead: 140 ticks in O (two of three corridors), 40 at most in P (twelve of twelve corridors are green).

## Runs, with the spare time of the 400 close-up ticks

| Tree | Corridor of 20 | Gap of 36 | Urgent trip of 36 |
| --- | --- | --- | --- |
| K | 250 and 190 | red: the bands came through 13.2 blocks behind each other, 5.6 is the most | 170 |
| L | 230 and 30 | 310 and 310 | red: 3 of 35 not in their places |
| N (pace line) | red (10): one not through | 300 | 330 and 340 |
| O, run 1 | 150, 220, 190 | 300 to 310 | 180 |
| O, run 2 | red (10), 130, 190 | 300 to 310 | 250 |
| P, run 1 | 180, 200, 240, 190, 230, 200 | 290, 300, 300 | 250, 320 |
| P, run 2 | 120, 190, 200, 190, 230, 190 | 300, 310, 310 | 130, 240 |

**The urgent trip in L:** "151 is 1.5006 blocks from its slot" looks like a stop at the wrong distance and is none: a member has arrived at 1.0, and its walk ends at 0.5. The unstack had moved it 1.6 blocks aside, and on its way back it stood for 210 ticks. At its pace the steering looked 0.57 blocks ahead and took heading 1 as open, the guard looked 0.60 ahead and held it in each tick. `HerdSteering.crowderOn` looks as far as the guard now (Task 18).

## Broken copies: each test is red for its own reason

| Copy | Tests that failed |
| --- | --- |
| L1 (a cancelled ask keeps its place, missing members get no slot, the bands never close, a member ahead stands) | `acancelledfallback...`, `amemberthatjoins...`, `amemberthatloads...`, `aslowherd...`, `inagapthebands...` ("band 1 came through 15.39 behind the one ahead"), `amemberaheadofitsslot...`. `onanurgenttrip...` was red there for a missing slot, so it has a copy of its own |
| L2 | `afollowerwhose...`, `atakenfallbackpath...`, `aherdofthirtysixwalks...`, `atwentyanimalherdpasses...`, `inaherdoffifty...`. `aneedwalk...` passed there: seven faults at once, and one hid the other |
| On (the follower goes on asking during a need walk) | `aneedwalk...`: "it is 69.3 blocks from its need" |
| L3b (the bands never close) | `onanurgenttrip...`: "the column is 77.8 blocks long". For that the scene checks the column and the gaps before the slots |

## Open points

- **R3, for Tasks 28 and 29:** no fallback path leads past a mate that lies in a long corridor, until the slot of the member is out of it. It ends by itself while the leader walks. Read from the code, not seen.
- **R4:** a look with no goal waits as long as a failed ask. Read only; no test and no run shows it.
- **R6:** `aFollowerWhoseFallbackSearchIsRefusedForTenTicks...` holds the searches back for 40 ticks. The name is the plan's, so it stays.
- **R7, for Task 18:** an animal that is held already asks the one in its way to step aside, but `requestSideStepOutOf` only looks whether the middle of the other body is off the line. Both logged animals stood 1.9 blocks beside it (1.8 is asked), so the answer was "already clear" while their trunks closed the way. My step back helps in single file only; in the open this can still cost up to 160 ticks.
- **R8, for Tasks 28 and 29:** the count of 160 ticks begins again when the mate is out of view for one tick. Not seen in the runs. When a long wait shows up, look here first (`TravelOrder.Turn.waits`).
- **A mate that stops at the goal of a fallback path while the walk is under way** is not covered.
- **A leader in the middle of its herd** (Task 29, `herdtravelsalongtrail`): the followers on its line step aside too little. A side step has 40 ticks, its turn takes 22, so it comes 0.9 of 2.3 blocks far; the leader needed 1,041 and 1,085 ticks for 46 blocks in place of 645. A longer side step (`t19/side.py`) was measured and rejected, so this stays open.
- **The spots of a grazing herd in the old scenes** (settled: Task 29's scenes now stand on the field with the game's own area): how many of 19 followers find a spot hangs on where the leader stands in the start grid, by simulation with the walls of the arena, after 300 ticks:

| Leader in the start grid | Followers with a spot, old rule |
| --- | --- |
| in a corner | 7.0 (5 to 9) |
| at an edge | 10.1 (7 to 14) |
| in the middle | 13.9 (12 to 16) |

The scenes ask for 9.5. So with the leader in a corner no rule can pass. Proposal: the leader starts in the middle or at an edge, or the arena is larger. No number of a scene is changed.

## The grazing change, state after tree M3 (rejected, not in the worktree)

Two scripts in the scratch folder, for the state after the commit of group 4: `t19/graze.py <tree>` and `t19/side.py <tree>`. Unit tests are in them; each was red on the old rule. `GrazeFollow.mayGoTo` is the place for Task 22's pen test; `side.py` also writes one line into `CrowdRelief.askToMakeWay` (agreed with Task 18).

What they do: a path into the herd area ends at the first free place inside its edge and not in its centre; a spot clear of standing mates goes before one that is not; before a path to its spot a member looks whether a mate stands there, and the second such look gives the spot up; a body has arrived at its spot only inside the area; a side step has the time for its turn and its whole way (for another herd 40 ticks as before).

M3 ran on the old arena with walls inside the herd's area, three copies of each scene, one start (t19m3):

| Scene | Green | What is left |
| --- | --- | --- |
| `grazingherdholdshardminimum` | **not proved** | It counts as green only because the pair log does not fail a scene. Pairs too near for over 20 ticks: up to 137, 50 and 120 ticks. The same is true of its "3 of 3" in M2 (up to 220) |
| `grazingmembersstayput` | 1 of 3 | 7 and 8 of 19 with a spot, 9.5 asked: the walls. On the field it is green in every copy, also without the change |
| `smallleadermoveskeepgraze` | 0 of 3 | 6 and 8 of 19 for the same reason; in the third a follower changed its spot at tick 390, and the log does not say by which rule |
| `herdtravelsalongtrail` | 0 of 3 | The leader loses 17, 22 and 7 seconds at the start behind followers on its line (M2: 25, 5 and 23). At tick 1,700 one, six and three members are still outside the area |
| `herdcrossesforest` | 2 of 3 | r11 stood outside for more than 489 ticks with no open heading. The path into the area looks for a free place only on the straight line to the centre, and that line was full |

### On the field, away from walls (after M3)

All trees stand on `g5` with the present files of the worktree. F0, D0: without both scripts. F1, D1, F1b: with `graze.py`. F2: with both. Three copies of each scene per run. In the D trees the three graze scenes use the game's own herd area; in all others, and for the two travel tests everywhere, the area has scale 1 (9.99 blocks for 20).

| Measure | Without both | With `graze.py` | With both |
| --- | --- | --- | --- |
| `herdtravelsalongtrail`, together at the goal | 1 of 6 | 8 of 9 | 5 of 6 |
| The same, and no pair too near for over 20 ticks (the scene's own rule) | 0 of 6 | 2 of 9 | 1 of 6 |
| `herdcrossesforest` green | 0 of 3 | 1 of 3 | not run |
| Leader's lost time in the journey scene | 4 to 7 s (6 copies) | 2 to 11 s (9 copies) | 1, 5, 4, 1, 5, 8 s |
| Hard minimum, pairs too near over 20 ticks, scale 1 (longest) | 10 (89) | 5 (98) | 11 (87) |
| The same, game's area | 0 | 1 (38) | not run |
| `grazingmembersstayput`, spots given up before 600 ticks, scale 1 | 2 | 14 | 15 |
| The same, game's area | 1 | 1 | not run |

- **Neither script goes in** (agreed with the coordinator). In the game's area `graze.py` brings nothing in the graze scenes. The gain of `side.py` is about 2 seconds at best (six copies), and with it pairs began 0.54 to 0.72 blocks too near during TRAVEL.
- **Red travel tests:** in all nine red copies one or two members stand up to 1.2 blocks outside an area of 9.99 blocks. The leader arrived each time.
- **Hard minimum:** 15 of 26 pairs were already inside each other when their exemption ended (a fallback path leads through mates, lead decision P8b, and 20 ticks after it do not count). 8 come from a turn on the spot, 3 from a step or push. For a small pen see "Task 29's scenes on g5b".
- **Leader's small moves:** in one of six copies in the game's area a mate stepped aside and came back into the leader's line before the leader had passed.
- **`herdCrossesForest`:** `aHerdInAForestCountsEverySearchAndStaysInsideItsBudget` does not hold its rule; it counts searches, and no herd crosses a wood in it.

## The end of the close-up: fix13 (after the gate of group 4)

`onAnUrgentTripAHerdOfThirtySixIsOneFormation` was red in the gate, "the column is 41.916 blocks long". Without a cure 3 of 16 copies were red. Two causes, both of this task:

1. A member behind a closed column got no path. "A path never ends in a standing mate" finds no free place there: rows are 2.8 apart, two in line need 2.63, and a mate counts as arrived up to 1.0 beside its slot.
2. A member held by mates that had arrived waited 160 ticks before it counted as stuck, and after a change of slots its neighbour waited again from zero.

Cure (`fix13.patch`), only while the herd closes up behind its standing leader: with no free place the member gets a path to its own slot, unless the trunk of a standing mate is in it or only one animal fits; and a mate that has arrived is no reason to wait, so the usual 40 ticks count. The bound of the scene and the 400 ticks are as before.

| Proof | Without | With |
| --- | --- | --- |
| Herd of 36 | 3 red of 16 | 16 green of 16; the path to the own slot taken 6 times, all six arrived |
| Forced scene (closed column of twelve), copies that were built right | 3 red of 3, 5.55 to 5.63 blocks from the slot | 4 green of 4 |

The forced scene stays out for good. In its first form 6 of 10 copies were built wrong (a slot 0.158 blocks from where the scene took it to be). With a repaired start (`scene14.patch`) it is green in 10 of 10 copies on g5b, but also in 5 of 5 with the old close-up code (t19s14, t19s14r), so it shows nothing of the cure. Why the old code is green there is not known. So no scene of its own guards the two cures: only the trip of 36, which was red in 3 of 16 copies without them, and the unit tests.

**Open (R12).** A member can stand up to about 2.9 blocks beside its slot for the rest of the close-up: up to 2.0 it asks for no path, and between 2.0 and about 2.9 a path brings nothing, because it may end 2 cells early. In g4f2 no follower rested between 1.0 and 2.0 (73 of 560 were in that range in the last sample, all still coming nearer), but the scene ends at 1.5 and the plan says 1.0. One case at 2.26 in the forest (t29L, on g5b without fix13).

**`r12.patch` (one path into the slot for each stuck member) is measured and stays out.** On g5b with fix13, 8 copies of each scene, first close-up of each copy (t19R0 without, t19R12 with):

| | 36, without | 36, with | Forest, without | Forest, with |
| --- | --- | --- | --- | --- |
| Paths in the close-up | 3 | 160 | 8 | 22 |
| Ticks inside a mate | 13 | 103 | 128 (79 in one copy) | 51 |
| Over 1.0 off at the last sample | 29 | 25 | 9 | 8 |
| Over 2.0 off at the last sample | 0 | 4 | 1 | 0 |
| Standing still, over 1.0 off | 1 | 0 | 1 | 0 |

161 of the 182 paths went to members at most 2 blocks off that were still easing in: 40 ticks with little progress look like being stuck. **Limit that stays:** with fix13 one member in 16 copies stood 2.15 blocks off for over 70 ticks before it got its path, and two stood still at 1.28 and 1.33. A smaller variant, a path into the slot only from 2 to 3 blocks off, would have had two cases in 16 copies; it is not built.

## Task 29's scenes on g5b

`t29c.patch` (it replaces `t29.patch` and `t29b.patch`): the five old scenes on the game's herd area, and the small pen as a measure. t29h1 to h3: the three graze scenes green 3 of 3. **Easier than before:** both travel tests, because the area is 24.5 blocks and not 10 (rule 10); after the pass they go on and log the old limit and the near pairs. The forest allows 1.5 blocks more than the area: a member is at its spot from 1.5 blocks on (`GrazeFollow.SPOT_TOLERANCE`), so one with a spot at the edge can stop just outside, and the plan calls it back only at 1.2 times the area. The three graze scenes are required now, in the provider and in hand-written JSON files.

- **`herdTravelsAlongTrail`** stays optional. In about one of three copies (9 of 28 with t29L) a pair is too near for over 20 ticks during the journey, mostly while the herd sorts itself into its column. No path is involved: a step or a turn on the spot, then both stand with no open heading.
- **`herdCrossesForest`** is required now: with the new limit 8 of 8 copies are green (t19fo), passed 981 to 1,450 ticks after the start. At the end the farthest animal stood 24.5 to 25.5 blocks out in 7 of the 8. With the old limit 3 of 4 (t29L) and 3 of 8 (t19R0) were red. The other red of t29L, "no progress for 100 ticks" at 2.26 blocks, has not come again in 24 copies with fix13. After the pass the scene only logs: 12 pairs were too near for over 20 ticks in the 8 copies, at most 114 ticks and 1.42 blocks.
- **Small pen** (8 animals, 121 blocks of floor): 10 copies without a change of the rules, 9 near pairs over 20 ticks, at most 2,208 ticks, the next longest 262. The cause of the 2,208 is not known. In t29L no animal of a near pair sat or lay down.
- **`unstack.patch`** (unstack at once after a path that ended inside a mate) is dropped: small pen 3 near pairs without it and 5 with it, journey 0 and 3, three copies each.

## The follower scene on g5b (`far2.patch`, `far3.patch`)

`aFollowerWhoseFallbackSearchIsRefusedForTenTicksKeepsSteeringAndMovesAndThenWalksItsPath` was red in 6 to 10 of 12 copies on the joint tree of group 5. Two faults, both in the scene and not in the game code:

1. While the leader calls, it now turns to the newcomers of its herd (Task 24). In half of the copies its trail then began with a step away from the follower, which counted as 9.4 blocks behind the trail and asked for its path at tick 84. The scene now keeps the leader facing its way while it calls. This cure alone was red in 12 of 12 copies, because of the second fault.
2. The scene held the searches from slot -0.5 on, but the follower asks from -0.5 on (`AHEAD_GAP`), and the slot moves in steps of about 1.07 blocks. So it had its path in the same tick. The hold now begins one whole step before, at -1.6.

With a hold from -1.1 on (`far2.patch`): 12 of 12 copies green, and the three other scenes of the same herd. `far3.patch` (-1.6) compiles and has had no game run. The checks of the scene are the same as before.

## `smallLeaderMovesKeepGraze` after it became required (`t19/small.patch`, `small2.patch`, `small3.patch`; in g6x)

Red in about 1 of 7 copies, for three causes. All numbers are from trees with log lines (t19s14_1, t19s14_2, t19smallM0, M1 and S, two runs of 14 copies each).

1. **The follower, a fault of the game (proven).** One that gets stuck close to its spot takes its own place as the new spot (`GrazeFollow.settleHere`), but its minimum stay went on from the pick of the old one. Two red copies changed the spot on the very tick for which the old schedule was due (125 and 465 ticks after settling). Cure: the new spot starts a stay of its own (one line).
2. **The follower, a fault of the scene (read from the code, seen once).** `SpotWatch` measured "stuck" in another way than the herd: since when the best place so far was beaten, and not how much nearer the follower is than 40 ticks ago. It now uses the herd's measure.
3. **The leader, a fault of the scene.** It gave an order every 100 ticks and asked for 3 blocks each time. The scene took the herd for settled at tick 300, but the area is larger now and the graze walk slower: 97 of 106 mates near the leader still walked then, 8.8 blocks from their spot in the median. One that crosses the leader's line holds it for 60 to 80 ticks (walking mates are not asked to make way, on purpose), and vanilla can end a walk that has made almost no way for 100 ticks. The next order of the scene could also be erased by the end of the walk before it.

The scene now gives the next order when the game has ended the walk (`LeaderOrders`) and asks for four moves of 3 blocks or more, as before. One order may be lost: ended by the game, or not 3 blocks far after 200 ticks. At least two of the four moves must come 3 blocks far within 90 ticks. **This is easier than before:** a single slow order no longer fails. The limits come from 334 measured orders in 84 copies: median 51 ticks, 9 over 90, 154 at most, 2 ended by the game; all 83 complete copies had two or more within 90. The slowest walk in the game needs 103 ticks or more each time. My first form had no limit in time, and a leader at that pace passed it; the coordinator's run found that.

| Tree | Result |
| --- | --- |
| The patch (t19smallP_1, P_2 without the time limit; t19small2P_2 with it) | 14, 14 and 14 of 14 green |
| Leader at the slowest pace (t19small2slow_2) | 3 of 3 red, 102 to 127 ticks for each move |
| Leader that never walks (t19small2stop_2) | 3 of 3 red, orders lost |
| The old game in the new scene (t19smallPred_1) | 0 of 14 red; t19smallPred_2 had not run at 15:40 UTC |

**The proof for cause 1 is the log, not this last run:** in the log trees the fault turned 2 of 28 copies red, on the exact tick. The scene catches it only rarely, and there is no unit test or forced scene for that line.

Waiting until the herd stands (700 ticks) was no way: all spots would be older than 600 ticks, and the scene could not catch cause 1 any more.

**What a player sees:** a leader waits 3 to 4 seconds for a mate that grazes across its way. In one of the copies (x7 of t19s14_1) a mate that was asked stood behind another one, still in the leader's line, and refused each ask; the leader made no way for 100 ticks. Two changes in `CrowdRelief` for that are with its owner (Task 18). In this scene they show no gain: 5 of 110 orders over 100 ticks with them, 3 of 224 without.

## `herdtravelsalongtrail`: herd paths and mates (`t19/pathend.patch`, `t19/trailarea.patch`, on g6x)

**"Not together at the goal" is cured (`trailarea.patch`).** In t19peL, copy x2, the spot of a member lay inside the area (23.65 of 24.47), and the member stood 1.44 blocks from it, at 25.07, until the end. That is the case of the forest, so the trail scene allows the same 1.5 blocks now. This makes the test wider. I had written before that the trail never fails for this; that was wrong.

**A member on a herd path does not end inside a mate, and pushes none (`pathend.patch`).** On such a path it walks through its mates (P8b). Two faults: the walk was over 2 blocks before its goal, and only the goal was free of mates; and vanilla's push shoved a standing mate along in front of the walker or into the next mate. Now the walk goes on to the end of its path while a mate is too near (`ChaseWalk`), and two mates of which one walks through the other do not push each other (`BodyPush`). Every other push stays. Forced scenes:

| Tree | A path that would end in a mate | A path through two mates at the least gap |
| --- | --- | --- |
| The patch (t19peF3) | 12 of 12 green | 12 of 12 green |
| Old game (t19peF2red) | 3 of 3 red, 0.23 to 0.92 too near | 3 of 3 red, 0.09 to 0.32 |
| The end rule alone, with the push (t19peF2b) | 3 of 3 red, 0.20 to 0.86 | 3 of 3 red, 0.09 to 0.42 |
| Old game, final scene (t19peF3red) | 3 of 4 red, 0.06 to 0.85 | 4 of 4 red, 0.09 to 0.10 |
| The end rule alone, final scene (t19peF3b) | 1 of 4 red | 4 of 4 red |

In the first two broken trees (F2) the mate stood 4.0 blocks before the goal, in the final scene 4.3, because the patch itself was red there in 2 of 9 copies by 0.11 and 0.15 (the path was over, see the limit below). So the first scene is not a sure guard: one of four copies of the old game passes it. The second one is.

**Bodies are not in each other longer without the push.** 24 trail copies each, with the same start places:

| | With the push (t19pe0) | Without (t19peN) |
| --- | --- | --- |
| A passer overlaps a mate, median / 9 of 10 / most | 10 / 17 / 39 ticks | 12 / 15 / 37 ticks |
| Overlaps over 20 ticks | 3 of 64 | 2 of 47 |
| The mate slides, median / 9 of 10 (some of them walk) | 0.33 / 1.69 blocks | 0.06 / 0.41 blocks |

**The rate of the trail scene did not get better for certain, and it stays optional.** Red copies of 24, each copy with other start places: t19peL 7 (old game, other places, one of them "not together"), t19pe0 2 (old game), t19peB 2, t19peAB 5 (an older form), t19peN 2 (the patch). The spread between runs is larger than any gain.

**What is left are several small causes.** Of the nine pairs in peAB, peB and peN two are ends of herd paths and one began with a push; in the others an animal turned beside a mate or stopped a little too near, 0.02 to 0.34 too near at the end. "Too near" counts from a gap of 1 block between the trunks, so in these the bodies did not touch. Of all eleven logged pairs, with the two of pe0, only three came nearer than half of that gap. The limit is the plan's (T4). If the scene is to be required, the lead has to decide whether a small depth is allowed for longer than 20 ticks.

**Limit:** a path can end up to 1.5 blocks before its goal, because a Gallimimus covers two block columns. Beside a mate that stands near the goal it can still end that much too near.

**Not checked:** the wider herd scenes (trip of 36, forest, corridor, small pen) with `pathend.patch`.

### After the review `reviews/late-patches.md`: `t19/pathend2.patch` on g6y (g6x + `pathend.patch`)

- **S1, water:** two mates push each other as before when either of them swims (`PassingMates.mayOverlap`).
- **S2, a mate near the goal:** the walker goes on only when the end of its path has more room than its present place, else it stops as before. A walk can end up to 1 block before the last place of its path, so that place is tested too. `wouldStopInMate` is now `shouldGoOn`.
- **N1, N3:** the comments in `BodyGuard`, `HerdMoveControl` and `StuckDetector` say what the code does. The 60 ticks in `progressBlocks` stay: a slow animal then rather counts as getting on than as stuck.
- **Tests:** `PassingMatesTest`, 5 unit tests for S1 and S2. New forced scene `aHerdPathToAGoalOnWhichAMateStandsEndsBeforeIt`. All 791 unit tests of the package `social` pass.
- **S1 has no game scene.** Its unit test covers only the rule about the water modes, not the push itself: that needs a herd in a level.
- **Not run in the game when this was written:** t19peF4 (three forced scenes, 8 copies each) and t19peF4red (4 copies each, S2 switched off). The overlap numbers above are from the first patch.

