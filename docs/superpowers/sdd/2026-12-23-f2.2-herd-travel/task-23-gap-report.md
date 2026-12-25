# Task 23: "not all are through" in the 450-tick scene

Status (2026-12-24 17:18): the red is a late herd, not a stuck animal. One needless wait found; cure and red unit test written. **The cure has not run in the game yet.**

S = /tmp/claude-0/s/710832795560/scratchpad

## Numbers without the cure

32 copies (fast/gaplog_1, gaplog_2; limit 4,000 for the diagnosis): all come through. Median 2,410 ticks, worst 2,840, 5 of 32 over the scene's limit of 2,600 (2,640, 2,640, 2,680, 2,780, 2,840). The older logs of tree14 and tree15 (9 copies): median 2,160, worst 2,380. Not looked for what made it slower since.

## The needless wait

A leader that waits steps aside and then goes back to the gap, so its trail makes a hairpin before the opening. A follower steers to the trail point 3 blocks ahead of its own place on the trail. Beside the hairpin that point can lie less than 1 block (`HerdSteering.ARRIVED`) from the animal. The steering then stands as "arrived", with the slot 5 to 50 blocks farther on. It ends when the stuck window of a Triceratops (80 ticks) runs out and the member asks for a path.

- 95 such stands in 32 copies, 210 ticks per copy, mostly 80 each (S/t23gap/onspot.py). Counted only at x 50 to 61, so there can be more.
- Example: copy x4, E2 at 60.1 58.8 from 2,640 to 2,700, its point 0.92 blocks away.

## The animal that "stood 220 ticks in the wall"

A fault of my read.py: it took x up to 58.4 for the wall and did not look at z. E1 of copy x4 stood beside the opening, at x 58.4 z 60.5 (the wall ends at 57). From 2,184 to about 2,345 it yielded to its mate E2 before the opening while E2 stepped aside; from 2,460 to 2,520 again, and then E2 had its own steering point 0.9 to 1.1 blocks away.

## The other waits

After tick 800, per copy of run 1, in 20-tick steps; the classes are mine and rough. Gap empty with a member or the leader of the herd with the turn within 8 blocks: about 800 ticks.

| What the nearest one does | Ticks |
| --- | --- |
| walks | 376 |
| stands with no reason in the log; mostly the needless wait above | 129 |
| the leader is held by the gap rule | 71 |
| yields to a mate | 41 |
| a member is held by the gap rule | 2 |

So the gap rule (patience 200, way out 300, the lane) holds the front animal for about 73 of some 800 ticks: no reason to change it. I did not measure NEW_PATH_TICKS or each of these numbers alone.

## The cure

S/t23gap/gap.patch on g6z: new `PassedPoint` (pure, one per follower), three small changes in `TravelFollow`, new `PassedPointTest`. A follower that has come to its steering point while its slot lies farther on looks ahead from that point; it forgets the point when it is past it or more than 3 blocks away. No limit and no test changed.

- Unit tests of the package `behavior.social`: 802 of 802 with the cure.
- Red proof: S/t23gap/broken (the rule switched off) fails `aFollowerBesideAHairpinOfTheTrailWalksOnThroughTheGap`. The trail in it is redrawn from the positions in the log, without walls and mates.
- The whole unit run gave 238 failures in this scratch tree; those I saw come from the missing settings.gradle. Not compared with g6z one by one.
- Formatter, ArchitectureTest and the other travel scenes: not run.

## The herd that never came through (17:30): gap2.patch replaces gap.patch

Runs with gap.patch: fast/gapcure_1, gapcure_2, 32 copies: median 2,250, 4 over 2,600, copy x4 of gapcure_2 not through at 4,002.

**What happened in x4.** W3, the last of the west herd, stood in the gap at x 56.2 from tick 1,880, because E2 of the other herd stood before the exit. At 1,940 the gap was gone from the turn table, with W3 still in it. From then on no rule held the east herd or made it leave the way out free. E1 and E2 walked to the opening (at 2,060 to 2,080 they stood at x 59.9 and 59.4) and W3 and they yielded to each other. W3 came out only at about 3,460. By then the journey of the east herd had ended (state GRAZE by 2,700), and at about 3,300 its leader began a new one, back toward the wall. Its followers stood with speed 0 from then on: they were ahead of their slots. So at tick 4,002 nothing blocked them any more, but they had no reason to go through.

**The fault.** `GapTurns.forgetIdle` drops a gap that nobody asked for in 200 ticks. An animal that stands in the gap asks nothing (`holdsSteering` and `holdsWalk` return before the look), and the east members did not ask either: they stood, or steered beside the gap. So the 200 ticks ran out with a body in the gap.

**Is it PassedPoint?** No sign of it. E2's place on the trail grew without a jump up to 2,020; the first jump of 3 blocks is at 2,040, 100 ticks after the gap was forgotten. The rule fault is in g6z too: the gap was forgotten before all were through in 6 of 32 copies without the cure and in 5 of 32 with it (forgot.py). Only in x4 an animal stood in the gap at that moment, so 1 of 64. Not proven: that x4 would have jammed in the same way without PassedPoint.

**The other three over 2,600** (gapcure_1 x9 2,640, x12 2,700; gapcure_2 x8 2,760): all come through. The gap was forgotten in each of them too (2,220, 2,160, 1,920), with nobody in it. The time went to mates that hold each other: x9 beside the opening (E2 and E3, about 1,980 to 2,300), x12 and x8 at x 69 to 73, where the west herd had just come out. No member stood there for a rule of the gap.

**The cure**, S/t23gap/gap2.patch on g6z: before `GapTurns` forgets an idle gap it settles it once more. If one stands in it or comes behind its leader, the gap stays, for another 200 ticks each time. No new number. PassedPoint is out: it only saves time (median 2,410 to 2,250).

**Red proof:** new GameTest `aMemberWaitsWhenOneHasStoodInTheGapFor250Ticks`. The leader is through and walks on, its mate is held in the gap for 250 ticks, then a member of another herd comes: it has to wait, and then both come through. S/t23gap/broken2 is the scene with the old rule. Neither has run yet.

`behavior.social` unit tests: 799 of 799 (without the 3 of PassedPointTest). The NeoForge provider (data generation) is edited and not compiled; the two JSON files are copies by hand in the same form.

## S4, S5 and N17 of the review (18:03): gap3.patch on g7d

Status: written, unit tests green and red without the two rules. **Not run in the game yet.**

**S4, the follower that paces before its free gap** (fast/gap2_1 x3, E2). It stands beside the wall face at x 58, and its steering point lies in the gap (54.3 to 56.6, 57.1), so more than 1 block away: PassedPoint would not act there. It walks along the wall past the opening and back; why it does not turn in, I did not look for (the steering belongs to T11 now). It asks for no path because each yield starts the stuck window again.
Cure: `FileWait` (pure, one per follower) and one more condition in `TravelFollow.walkToSlot`. In single file, a follower that gets no 0.5 blocks farther along the trail in 160 ticks asks for a path, also when it yielded in between. 160 is the existing limit of one yield (`ContextSteering.MAX_WAIT_TICKS`). Held by another herd's turn, or waiting for its turn in the file, does not count.
Replay of the rule on the logs of gap2_1 and gap2_2, in 20-tick steps and only at x 50 to 61 (S/t23gap/replay.py): it fires 32 times in 38 scene runs (32 of the 450-tick scene), 30 times in the herd's own turn, and 31 times with nobody in the gap. For E2 of x3 the first time is 2,120; it went in at 2,660.

**S5, late members lose the turn.** `countComing` asks for an active journey. Now a member that is noted as late (`JourneyState.isLate`) counts also after the journey. The end: it is at its slot, it is cut off, the stuck ladder has no way, or the next journey begins. Another herd waits at most for the 200 ticks of patience, as before. Young with no journey do not count, as before.

**N17:** `lanes` and `heldTicks` are cleaned at each look of a leader.

**Red proof:** S/t23gap/broken3 (both rules off) fails `FileWaitTest.aFollowerThatPacesBeforeTheGapWaitsTooLong` (places from the log) and `GapTurnsTest.aLateMemberComesAlsoAfterTheJourneyUntilItIsThroughOrTheNextOneBegins`. They hold the rules, not the calls in `TravelFollow` and `countComing`. With them 803 of 803 in `behavior.social`.

The comment of the scene of six now names the red run. No limit changed. HerdSteering, HerdMoveControl, TurnGate, PathFollow and Dinosaur are not touched.

## Copy x7 of gap3 log2: E3 comes through at 3,980 (18:15)

**Not caused by gap3. No cure in the game code; recommendation: leave it, and pin the scene to its one journey.**

| Tick | E3 |
| --- | --- |
| 2,600 to 2,660 | stands before its free gap at 59.4 59.3, its steering point 0.9 blocks away (the known wait of up to 80 ticks) |
| about 2,662 | the journey of its herd ended, and the next one was due and began at once (CALLING at 2,680). That clears the late members |
| 2,680 to 3,900 | stands on purpose, speed 0: it is ahead of its slot. The herd walks from x 8.6 to 43, on the other side of the wall, and the nearest place of the new trail is its head for a long time |
| about 3,900 | its slot has come to that place (arc 37.4), and E3 asks for a path at once |
| 3,960 | walks through the gap on its path; the copy ends at 3,980 |

So it comes home by itself, after about 1,240 ticks (a minute). Not cut off, no path refused. The gap was forgotten at about 2,760, which was right: the new journey has no exit there, and nobody else wanted through.

A new journey with a member still before the gap: 2 of 112 copies in the eight logs (gapcure_2 x4, which had the knot in the gap too, and this one). A roaming journey is due 2,400 to 6,000 ticks after the last start (`JourneyPolicy.JOURNEY_MIN_TICKS`), so a journey that takes longer than 2,400 ticks can be followed by the next one at once.

A small cure exists: no new roaming journey while the herd has late members. I do not propose it now. A late member that sleeps, eats or is in land that is not loaded stays late, so the herd could wait without an end; that needs a limit, and it changes when every herd leaves. For the backlog.

The scene: with the limit of 3,600 this copy would have been red. S/t23gap/scenepin.patch (on g7e + gap3) pins the herds of the gap scenes after their journey began (`pinGraze`, as other scenes do), so by chance no second one begins. It changes only the test. Compiled, not run.

## S6, N22 and N23 of the review (18:25): gap5.patch on g8a

Status: written, unit tests green, red without the rules. **Not run in the game yet.** It replaces my "leave it" above: the reviewer showed that the next journey is mostly due when a long one ends, so the case is not rare in play.

- **S6.** `LeaderJourney.isRoamDue`: a due roaming journey waits while the herd has late members, for at most `GUARD_WAY_TICKS` (600) after the end of the last journey (`JourneyState.waitsForLate`). It stays due, so it begins as soon as the last one is there. A dead member and one in land that is not loaded hold nobody; a cut off one leaves the list within 5 ticks. Meanwhile the leader grazes as usual. The rule sits only where the herd starts its own roaming journey: an urgent trip, a drag and `beginRoam` of the GameTests do not ask it. The guards of fix11 are never late members (`beginGrazing` takes them out), so nothing changes for them.
- **For a pack:** its check of the home area waits the same time, and while it waits its leader does not roam for prey alone (`mayRoamForPrey` asks whether the journey is due).
- **N22.** After the journey a late member that sleeps does not hold the claim of its herd.
- **N23.** The review's cure (ask `mayAsk` first) would have begun the 160 ticks anew, because `FileWait` begins again after a tick without a look. So `FileWait` gets `mayAsk` and keeps its answer until the follower may ask, or until it gets on.
- **The scene:** `scenepin.patch` is taken out again, comment included. A herd whose member is not through when its journey ends has 600 ticks more. Not shown yet by a run.

Red proof: S/t23gap/broken5 (all three rules off) fails `JourneyStateTest.theNextRoamingJourneyWaitsForTheLateMembersButNotForEver`, `GapTurnsTest.aLateMember...` ("it sleeps") and `FileWaitTest.theAnswerWaitsUntilTheFollowerMayAskButNotWhenItGetsOnBefore`. They do not hold the call in `LeaderJourney`. With the rules 805 of 805.
