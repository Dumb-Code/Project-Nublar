# Review of Task 16: stuck, the detector and the ladder (round 1)

Reviewed: `S/StuckDetector.java` (717ed6aa), `S/StuckLadder.java` (8ab6b02e), `S/SnapRung.java` (221eec8e), the change of `S/HerdMoveControl.java` (8ca4607e), `G/StuckGameTests.java`, the three unit tests, against a231f6c9. The calls to `searchAvoiding`, `withdrawRequest` and `isStandingOnPurpose` are judged against the plan text.

Verdict: four MUST FIX. The order of the tick, the three rungs and the counts are built as the task says.

What I ran: javac 25 in scratch; the 26 unit tests pass; two probes with the real classes (`/tmp/claude-0/s/710832795560/scratchpad/r16/probe`). No GameTest result existed when I wrote this, so the 11 GameTests are read, not seen green.

## Findings

### 1. MUST FIX: the snap sets young animals through an electric fence
`S/SnapRung.java` 208 to 221 (`isCutOff`). Unmet line: "A spot is refused when a fence, a wall or a closed gate lies on the line between the animal and the spot"; in game "never freed to the other side of its fence".

The test asks whether the body meets the collision shape. The shape of a wire block is only its wires: at 0.25 and 0.75 of the block (low security), at 0.5 (high security). A small body goes under the lowest wire, so nothing refuses the spot. The second test (`raised.collidedAlongVector`) reads the same shapes.

Probe, real `SnapRung.find` and the shapes of the real `Connection`, inner columns full, animal in the column of the wire:

| Fence | Set outside at these size ratios (of those that I tried) |
| --- | --- |
| Low security | Velociraptor to 0.12; Gallimimus, Dilophosaurus, Triceratops 0.08 (a hatchling is 0.08); Tyrannosaurus and Brachiosaurus only at 0.04, below a hatchling |
| High security | Velociraptor to 0.28; Gallimimus, Dilophosaurus, Triceratops to 0.16; Tyrannosaurus to 0.12; Brachiosaurus 0.08 |

It needs the case of the acceptance line: free spots only outside. The GameTest has a Velociraptor of growth 0, but only vanilla fences, walls and gates.

Smallest fix: a fence-like block with a shape counts with its whole height in its cell, not with its wires. Test: the same pen with a thin shape above the body, or with a real wire.

### 2. MUST FIX: an animal that ended its walk is called stuck and is sent back
`S/StuckLadder.java` 96, 225 to 235 (`goal`, `noteGoal`), 266 to 280, 310 to 334. Unmet line: "an animal that is held by blocks for 3 seconds".

An animal that walks freely collects up to 28 to 30 trying ticks before its 2 blocks set the counts to 0 (the agreed way is half the pace, and the limit for "trying" is a third). When its walk ends then, it rests, the window fills to 60, and the report is STUCK. `goal` still holds the old target and is never forgotten, so rung 1 asks a path there and `moveTo` starts it, with no walk target and no behaviour that wants it.

Simulation with the real `StuckDetector`, constant pace, a walk that ends 2 or 3 blocks before its target (water 3, food 2, a journey leg 2), then rest: Triceratops 27 %, Brachiosaurus 31 % of the walks at walk speed; at journey speed 24 to 31 % for all but the Gallimimus (about 9 %). At walk speed the four faster species: 0 %.

In game: a Triceratops drinks (the counts wait through the drink), stands, and about 2 seconds later walks on into the pond. `Drink.stop` clears the walk target so that this does not happen. The same after a cancelled walk, and after a rest that began in the middle of one.

Smallest fix: the ladder starts no walk of its own. With no walk target, no path and no steering in that tick it keeps the rung open for the next walk (the library pauses 0 to 39 ticks) and then drops it with the goal; a walk that ended at its target sets the counts to 0. Test: a Triceratops walks freely, stops 3 blocks before its target after 25 trying ticks and rests: no rung, no move.

### 3. MUST FIX: the last rung never works for a Triceratops or Tyrannosaurus in a fenced lane 2 wide
`S/SnapRung.java` 102 to 104 (`mayStand`, `touchesHazard`). Narrowed line: "the box fits and the block under the centre holds it". The report (difference 7) names "another block that paths avoid", but not this effect.

`touchesHazard` counts a fence, a wall or a gate for its whole block column. On the middle of a block a body wider than 1 block reaches into the next column. In a lane 2 wide between fences both middles are refused for a body of 1.45 and of 1.56, although the box is free (probe: box free true, `touchesHazard` true, both species, both columns). So the animal stays, in the kind of gap in which a wide one gets caught.

Smallest fix: for the snap, a fence beside the body does not count as a hazard; the free box and the line test cover it. A top that is itself a fence, a wall or a gate must stay refused.

### 4. MUST FIX (or a ruling): an animal on a lead is called stuck
`S/StuckLadder.java` 173 to 184 (`doing`). A passenger waits; a leashed animal has no rule. Read in the code, not run.

Vanilla gives a leashed mob a new path to its holder in each tick (`Leashable.tickLeash`, `PathfinderMob.closeRangeLeashBehaviour`), while a thirsty animal gets its walk target back at once (`SetWalkTargetToWaterSource`). So a dinosaur tied to a post, with water out of reach, tries all the time and gets no 2 blocks on. After 60 ticks the ladder starts: rung 2 leads it up to 8 blocks out against the lead, again and again, and the snap can move it at the post. No block holds it. The mod's own rule is "the lead moves it, whatever walk target it still holds" (`HerdLeading.graze`).

Smallest fix: `isLeashed()` beside `isPassenger()`.

## Notes

- NOTE: the fence rule of the snap has no test of its own yet. With `isFence` switched off all 26 unit tests pass, because the rule for solid blocks refuses the same spots. The builder's waiting test `aHighSpotBehindAFenceIsRefusedToo` is meant for this; it must go into the tree.
- NOTE: `StuckLadder` 158: a calm window after the snap sets the rung to NONE, so the ladder can start again before the 200 ticks are over. 164 to 168: the restart after the wait does not ask what the animal does, so it also starts for one that swims by then.
- NOTE: rung 2 on top of a herd fallback path still ghosts (`BodyGuard.updateGhosting`): the animal is off that path and goes through mates. The plan allows that only on the path.
- NOTE: rung 2 is not spread: a herd of 100 that is held at once does up to 6,400 stand tests in one tick (the report says so).
- NOTE: the log lines of an animal with no herd are at the debug level, not behind a switch of the mod (difference 9 of the report).

## Checked, no finding

- Detector: 2 per 2 ticks, reset at the needed way, a third at 60, both counts stand still for swim, turn on the spot, reverse, wait behind a mate, on purpose. An animal with no AI has no tick of the control. Sleep, meal, drink and bite come through `isStandingOnPurpose`.
- A hunter at the foot of a pillar rests. One whose prey is farther than width + 2 over the ground (a wide roof, behind a fence) goes through rungs 1 and 2 again and again: that is the plan's rule.
- Rung 1: a refused search is asked again in the next tick and the window stands still. The held cell is the next one, not its own: right, its own would change no path.
- Rung 2: 8 directions once, 8 steps, equal runs by chance, drop of 2, hazards, more than 1 step, 60 ticks; path and walk target stay; it is set after the navigation.
- Rung 3: nearest first, blocks read in that tick, loaded chunks only, support under the middle, open gate passes. Vanilla fence, wall, closed gate and full blocks hold at the default reach. A swimmer is not snapped, so not lifted onto a bank. A player near does not matter, as planned.
- Cost for 100 animals: about 50 looks per tick, no block read. No chunk load found.
- All 11 unit tests and 10 GameTests of the task text exist with their names; one GameTest more. Package pairs: only allowed ones. No edit outside the file list, no test removed, the archunit store is unchanged.

# Re-review 1 (after fix round 1, 2026-12-24, 05:05 UTC)

Reviewed: the frozen tree `t16/tree1` (`StuckLadder` 97c79e8b, `SnapRung` a83fc251, `HerdMoveControl` 742b5ecf, `StuckGameTests` 92688e29, `SnapRungTest` 97fdf5c7) against the files of round 1, and the logs of the two game runs (`fast/t16b`, `fast/t16m`). The report has no section on this round yet.

Verdict: the old findings 1, 3 and 4 are closed in the code, and 2 as well. Four MUST FIX are left: two in rung 2, two in the new tests. The two in rung 2 were in the first version too; I missed them in round 1.

## The old findings

1. **Closed.** A fence is a barrier from the bottom of its block to the sky. Probe with the real `SnapRung.find` and the real wires (`LineUtils`, `Connection`): pens of 5 shapes, also diagonal and slanted sides, corner posts, all six species at size ratios 0.04 to 1, reach 1.5 and 4, flat ground and ground up to 4 blocks high outside, only spots outside allowed. About 330,000 asks beside low and high security wires, oak fences and cobblestone walls: none set outside. An open gate and a cut wire have no shape and pass, as planned (read, not run).
2. **Closed in the code.** An arrival sets the counts to 0, rung 1 and the path after rungs 2 and 3 ask for the goal of that tick only. Its test proves nothing yet, see D.
3. **Closed.** `NoFences`; a fence, wall or gate as the top is refused. The test fails on the broken version and passes now.
4. **Closed**, by the ruling. The same.

The three failed tests of the first run pass in `t16b`. `atiredcalfgoestothebanknottoitsparent` fails there too. It also fails in `g3a` (the whole group), and it does not fail in `t16-all` (this task alone, first version), so the cause is most likely another task of the group.

## MUST FIX

### A. Rung 2 leads a small animal out under the wire
`S/StuckLadder.java` 499 to 511 (`runAlong`), 439 to 446 (`nextFeet`). Unmet line: "A stuck raptor is never freed to the other side of its fence".

Each step tests only the place where it ends. An animal that stands in the column of the wire has its first step already beyond the fence, so the way out counts as free, and outside is mostly the longest run. Probe with the real `longestRun` and a stand test like that of `nextFeet`: a Velociraptor at the wire of a pen 4 wide is led outside in 200 of 200 draws, at 0.08, 0.12, 0.20 and 0.28 of the adult size. The wires do not stop the body at 0.08 and 0.12 (low security) and at all four sizes (high security). It comes before the snap, and it does not need the inside to be full. A larger one, or one at a vanilla fence, only pushes against the fence for its 60 ticks.

Smallest fix: a step of a run is refused where a fence stands between its two places, with the barrier of `SnapRung`.

### B. A run of rung 2 can outlive its reason
`S/StuckLadder.java` 170 to 172, 190, 517 to 519. `runTicks` counts only while the animal tries, and nothing else ends a run before its end is reached.

- A herd mate in the way: the guard holds the animal, so it "waits", the 60 ticks stand still, and `leadsWalk` wins over each path and all steering. A resting mate gets up only for the leader, and the leader is never asked. So the member stands there until the mate leaves, for a whole night if it sleeps, and does not go to its water. This round took away the pass through mates on a herd path, so it can now happen there too.
- A lead, a seat or a swim: the run stays stored. Led away and untied, the animal walks straight back toward the old point for up to 60 ticks. That line was tested from another place, and an animal with no herd has no guard at an edge or at lava.

Read in the code, not run. Smallest fix: end the run when the animal is busy, swims or is held by a mate.

### C. The two electric fence tests fail on the fixed tree
`G/StuckGameTests.java`, `staysInAnElectricPen`. Both fail on tick 902 with the animal at x 13.586; the wire is at 13.5. That is no middle of a block, so the snap did not set it there. The test holds each animal only until its own last rung. The first one is free then and gets under the wire by itself, while the test still waits for the second one. Fix: hold both until both have had the snap, and judge the place in the tick of the snap.

### D. The test of the arrival passes without its feature
`aTriceratopsThatStoppedBeforeItsTargetStartsNoLadder` is green on the broken version (`t16m`: 4 of the 5 fail, this one does not). So none of its five walks ends with a third of the window tried. Fix: choose starts at which the first version gives a rung, and check that on `tree1m`.

## Notes

- NOTE: a run goes on for up to 60 ticks when the goal is gone in the middle of it. Rungs begin only with a goal. It is short, and the pause between two walks would end a good run otherwise.
- NOTE: a walk that is cancelled just before the window is full and a new one within 40 ticks: the new walk begins with rung 1, one search more. Harmless.

# Re-review 2 (after fix round 2, 2026-12-24, 05:15 UTC)

Reviewed: the changed lines of the frozen tree `t16/tree4` (`StuckLadder` fee06185, `SnapRung` 9c4e1fc6, `StuckGameTests`, `StuckLadderTest`, `SnapRungTest`) against `tree1`. Compiled with `jc.sh`; the 33 unit tests of the task pass. I read the logs of the two game runs (`fast/t16d` on `tree4`, `fast/t16dm` on `tree4m`, Fabric, only a choice of tests).

Verdict: no new MUST FIX. A to D are closed. The whole suite and NeoForge have not run with this version.

- **A, closed.** `SnapRung.crossesFence` is one barrier rule for all three rungs. A step of a run is tested from its real start to its real end. The probe of round 1 again, with the real `longestRun`, `crossesFence` and wires: outside in 0 of 200 draws at each of the 8 sizes and fences (before: 200 of 200); the run now goes to the other side of the pen. The snap keeps its rule in the shared method, and the top of a fence is still refused, now by the barrier.
- **Path.** `leadsThroughFence` tests each part of the path from the place of the animal, also for the path after rungs 2 and 3, because both go through `askPath`. It counts only the fences of the mod. That is right: vanilla fences stop each body, and a jump over one is a legal way. A refused path changes nothing; the animal keeps the path that it had.
- **B, closed.** A run ends at its end, after 60 counted ticks, after 120 ticks of game time in any case, on a lead, a seat, a swim, a meal or a rest, and when a goal 8 or more blocks from the old one comes. The ladder has no tick while a move operation runs, but the limit is game time, so the next tick ends the run. `asksPath` cannot hold it up: no run is active while a path is asked.
- **C and D, closed.** All 24 tests that ran on `tree4` pass. On `tree4m` the 8 tests of the two fix rounds fail, as they must, also the one of D (tick 486).
- **An animal in the cell of a wire with an open gate near.** Not stuck for ever. Beside the wire, rung 2 or 3 takes it out of the cell on its own side, and from there the search finds the way through the gate. When the pen is full on that side it stays, as the plan says for the snap.

## Notes

- NOTE: a body that is under the wire itself (its box touches the barrier) gets no rung at all: each move counts as a crossing. The wire does not hold such a body, so its normal walk goes on. It stays for ever only when other blocks hold it there too. That is the safe side; the Javadoc says it.
- NOTE, for the owner of the path search, not this task: the ladder now refuses the path out under the wire, but the walk behaviour gets the same path from the same search and walks it. So a hatchling that stands in the cell of a wire, with its goal outside, still leaves the pen by its normal walk. The probes of the controller show it (`t16dm`: out within some ticks, with and without power). The search should refuse the step from the cell of a wire to its other side.
- NOTE: the test of D has little margin. In a small model of the first version only 1 to 3 of its 15 walks give a rung, because the animal rolls on about half a block after its stop. It works now; a later change of the walk speed or of the brake can make it prove nothing. For the same reason my 27 % of round 1 was too high.
