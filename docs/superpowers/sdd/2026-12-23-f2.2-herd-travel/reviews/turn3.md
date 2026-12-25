# Review: Task 11 "Turning 3" (g8b -> t11turn/tree6) and node_number.patch

Verdict: turning NOT ready (1 MUST FIX, 5 SHOULD). node_number.patch: approved.

Basis: code read, and a plain Java simulation with the real classes of `out6` (the walk of `TurnWalkTest`; `S/rev3/src/RevSim.java`). No GameTest, no game. Paths below `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/`.

## MUST FIX

**M1. A Brachiosaurus that catches up with its herd does not walk the wide curve.** `Dinosaur.java:2597` (effort), `TurnCircle.java:95-97`.
`effort` counts every speed above the walk, not only a hunt. A follower that catches up asks for modifier 1.2 (`TravelOrder.CATCH_UP_SPEED`; travel and graze). For a Brachiosaurus that is effort 0.36, so its rate at the walk rises from 1.2 to 4.4 degrees per tick.
Scene: the herd turns back, or a follower lags and its place is behind it. Simulated from 175 to 15 degrees left, in open ground:

| Modifier | Ticks | Width | Radius at the walk |
| --- | --- | --- | --- |
| 1.0 | 159 | 6.2 blocks | 3.1 |
| 1.2 | 45 | 2.0 blocks | 0.86 |

That breaks "wide for brach" in ordinary herd play. `TurnWalkTest` and `atWalkingPaceNoSpeciesSpinsOnTheSpot` test the curve at modifier 1 only.
Cure: give effort only to an animal with an attack target, or count it from the catch-up pace up. Add a catch-up case to a test.

## SHOULD

**S1. After a run an animal still spins on the spot at up to 10 degrees per tick.** `Dinosaur.java:2567-2568`.
For 20 ticks after its speed was above its walk, the rate is that of the walk, also when the body stands. With effort 1 that is the top rate. Scene: a Tyrannosaurus runs in a pen (tight ground) or towards an edge, and its prey doubles back: STEP_TURN. Simulated, 170 degrees: 23 ticks, 10 of them below the slowest walk, and 88 degrees turned there. A Brachiosaurus with effort 1: 25 ticks, 69 degrees in 8 such ticks. This is what the lead forbade, but it also keeps hunts strong. Cure for non-hunters: M1. For hunters the lead should decide, together with S2.

**S2. A standing hunter in tight ground turns much slower than before.** `TurnCircle.java:80-84`, `TurnGate.java:239-262`.
Scene: a Tyrannosaurus has bitten and stands in a pen, and the prey runs behind it. 170 degrees on the spot: 73 ticks, before 20. The report's "up to 8 ticks more" is for open ground. "Slow small steps" and "hunts may not get weaker" collide here. Ask the lead, or rule it and write it down.

**S3. At the walk, with 90 degrees or less left, no wall ahead counts.** `PathFollow.java:690-693`.
The old reason ("at its walk an animal turns so tightly") is gone. Scene: a Brachiosaurus walks towards a fence 2 blocks ahead with open sides (`TightGround` measures the sides only), and its next straight way leads off at 89 degrees. It goes 3.3 blocks along its old heading (1.5 from a stand; a Tyrannosaurus 2.9 and 1.8), so it walks into the fence, or round its end. The builder met this: `aBrachiosaurusDoesNotStepOntoAFenceThatEndsAtAStoneWall` now starts with another heading, because the curve led it round the end of the wall. An animal with no path has no wall test at all (`rollsOffLand`); whether `BodyGuard` holds it I did not check.
Cure: count walls from `TURN_DEGREES` on when the curve is wide, for example when the radius at its speed is over 1 block.

**S4. A species of a data pack can circle a place without end.** `BendBrake.java:379`.
`speedOnCircle` first asks whether the radius fits at the RUN, and then sets no limit. With `turn_radius_blocks` 0 (the default) the circle at the run (top rate) can be narrower than that at the walk. Then an animal at its walk gets no limit and orbits. Simulated, 7,296 starts each, not there after 4,000 ticks:

| Pack species | Circles |
| --- | --- |
| Brachiosaurus body, no keys | 12 |
| 16 blocks long, no keys | 52 |
| 25 blocks long, no keys | 332 |
| Brachiosaurus with walk radius 3.1 and no run radius | 304 |

Example: a place 2 blocks right beside it. The six shipped species all have a run radius and are safe. The clocks end such a walk late, and the next one can circle again.
Cure, simulated, 0 circles in all rows: `if (radius >= at(walkSpeed) && radius >= at(runSpeed)) return NO_LIMIT;`. Add such a species to `TurnWalkTest`.

**S5. Run before the merge.** By the report the cures of the gate, the take-off, the rim and the fence at the stone wall, and the new shore scene (also its red run), have not run in a game.

## Tests that changed

| Test | Judgement |
| --- | --- |
| `noSpeciesTurnsWithStillLegs` 60 -> 60/75/90 | Right. The Triceratops needs 54 ticks, so 75 is enough, not 90 |
| `aTriceratopsWithAWallRightBehindIt...` 60 -> 70 | Right |
| `atWalkingPaceBothTurnAtTheirTopRates` replaced | Right by the ruling; misses the catch-up pace (M1) |
| Stall check of `PathWalkGameTests` | Needed. The limit of 85 is for each turn, so a body that turns to and fro is not caught; add a total |
| `aBrachiosaurusDoesNotStepOntoAFence...` heading | Its own proof stays, but the change hides S3. Keep the old heading as a scene of its own |
| `HerdBodiesTest` 62 -> 125 | Follows from the slow turn |
| `PassingMatesTest`, a walking mate counts | Behaviour change with a fair reason |
| `DoorAimTest` 1.3 -> 1.0 | Fair; the gate has not run |

## Notes

- `Dinosaur.java:2599`: the walk radius also counts for a swimmer, against its Javadoc. `BendBrake` then brakes a swimming Brachiosaurus for a circle of 3.1 while it really turns at 10 degrees (0.37). Use 0 in SWIM.
- `PathFollow.java:338`: the take-off clock has no total limit for turns (85 ticks for each). It ends, because each new turn needs a counted tick.
- Clocks: a walk lasts at most 449 ticks (249 + 200); the follower window and the unstack hold 85 in all; the path clocks hold 85 for each turn. `StuckDetector` counts no turn on the spot, as before. I found no endless one for a body that can turn.
- State: `turnTicks`, `sideTurnTicks`, `ChaseWalk.turnTicks` and the goal reset properly. `lastRunTick` needs no reset.
- Young animals: length and both radii scale with the size. `TurnWalkTest` covers a third and a tenth.
- Radius 32 for both keys: no circle in the simulation, only very wide turns.
- Server cost: `turnCircle()` is one small record a few times per animal and tick; the search is at most 20 steps per place, 4 places. New block reads: `meetsWall` at the walk above 90 degrees, and the look at the ground for each follower in a turn. By reading, not measured.
- `TestToolGameTests` in `g8b` is newer than in `tree6`. It is in neither patch, so apply the patches and do not copy the tree.

## node_number.patch

Correct. Checked in the 26.2 sources: `Node.createHash` keeps 8 bits of z, and the sign bits fall on bits of x and z, so the three distances in the Javadoc are right. `PathFinder` uses a `Target` only for its coordinates, its best node and "reached"; `getBestNode` comes from the search, so the target need not be in the node map. `WalkNodeEvaluator.getTarget` is the only caller. The cost is one object less in the map. It makes no new collision. The old one between two nodes of one search stays possible only when one search spans 128 blocks.

# Second section: rounds five and six (turn3h-delta, turn3i-delta; tree9, g11)

Verdict: NOT ready, 1 new MUST FIX (M2). M1, S1, S3, S4 and the two notes are cured. S2 is ruled.

Basis: code read; plain Java simulations with the classes of `out9` (`S/rev3/src/RevWall.java`, `RevBack.java`). The simulated turns copy the rules of `hasNoCurve`, `TurnRoom` and the reverse; they are no game run. The turning code of tree9 and g11 is the same.

## MUST FIX

**M2. Beside a wall an animal with its goal behind it walks backward the whole way.** `ai/util/PathFollow.java` (`aimIntoBend`, `hasNoCurve` passed as `isDangerAhead`), `TurnGate.java` (`decide`).
A closed curve goes to the gate as a danger ahead. A danger asks for room (`TurnRoom`), and with no room and more than 120 degrees left the answer is REVERSE. In a lane that leads out. Beside one long wall it does not: the animal stands parallel to the wall, each reverse leads along it, the trunk still has no room, and `skipReverseWait` starts the next reverse at once.
Scene: a wall or a pen fence on one side, open ground on the other (so not tight), a straight way to a goal 12 blocks behind, and the short way round leads toward the wall.

| Animal | Room to the wall | Walks backward |
| --- | --- | --- |
| Brachiosaurus | up to 1.5 blocks | 12.7 blocks, about 780 ticks |
| Tyrannosaurus | up to 1.0 | 13.2 blocks, about 480 ticks |
| Dilophosaurus | up to 1.0 | 12.1 blocks, about 420 ticks |

With 1.9 blocks of room or more they turn on the spot. When the short way leads away from the wall they walk their curve. Before round six the animal began its curve, met the wall at a slant, and a reverse then led it away from the wall.
Cure: a closed curve alone means STEP_TURN, never REVERSE; keep REVERSE for tight ground and for a real danger. The trunk then swings into the wall for a moment, as it did before F2.2 round three. Test: a Brachiosaurus parallel to a long wall 0.5 blocks beside it, goal 10 blocks behind and slightly on the wall side; it may not walk backward more than one reverse.

## SHOULD

None.

## The cures

- M1: cured. Effort only with an attack target; the catch-up pace keeps the calm curve, and unit and game tests cover it.
- S1: cured. The rate falls with the real speed; a Tyrannosaurus turns 2.4 degrees on the spot and 4.3 at the slowest walk.
- S3: cured for a path. A follower with no path: `BodyGuard.guard` tests the box ahead along the real yaw in each tick, also in a turn. The builder's reading is right.
- S4: cured, and `TurnWalkTest` has two pack species with no run radius.
- Notes: no walk radius in SWIM; the stall check has a total of 200 ticks.

## Stutter and standing for good

4,000 random turns per species and scene, with and without the rule (forest with 3 and 6 percent trunks, one wall, corridors 3 and 5 blocks wider than the body).
- Every turn ends. The longest took 230 ticks, as without the rule.
- Most turns have no or one stop and new start. Two or more: Brachiosaurus at most 3.9 percent (forest) and 0.8 percent (corridors); Tyrannosaurus 4.7 and 1.8; Dilophosaurus 1.5 and 0.2. The most was 5, in a forest.
- Turns that touch a wall, Brachiosaurus: from 1,321 to 2,429 of 4,000 down to 107 to 342.
- The mean turn is not longer.
- Standing for good between two walls: not found. A turn on the spot always ends, and a blocked reverse becomes one. M2 is the one long case.

## Cost

By reading, not measured. A half turn of a Brachiosaurus: up to 1,700 blocks for the area (as the Javadoc says), and, with a wall in it, about 7 places of up to 608: up to about 6,000 reads in a look, 1,200 per tick on average. The Javadoc leaves the second part out. Only animals on a path look; followers that steer do not. So a herd of 50 has one or a few. The worst case, all 50 on paths and in a turn that began in the same tick, is about 300,000 reads in one tick, because nothing spreads the looks. Spread them by the entity id.

## Changed tests

- `noSpeciesCirclesAPlaceOfItsPathRoundTheEndOfAWall`, now with prey: fair, it is a scene of a chase. The runner with no prey at a wall end now has no scene; its half turn takes 57 of the 60 ticks allowed. Add one with 90 ticks.
- `anAnimalWithAWideCurveTurnsOffBeforeAWall...`: right; a fence was already a hazard. It is red without the wall rules (`S/fast/red9`: the Tyrannosaurus runs against a block) and green with them (`S/fast/h9`).
- `aBrachiosaurusThatTurnsAtTheEndOfAWall...`: right, the old heading is back as a scene. But it is green on `red9` too, so it does not prove the rule of round six.
- `atWalkingPaceNoSpeciesSpinsOnTheSpot` at 1.2, `TurnWalkTest`, `TurnCircleTest`, `DinosaurFieldsTest`: right.
- Stall check, 200 ticks in all: right.

## Notes

- `WIDE_CURVE_BLOCKS` 1.5 leaves out the Triceratops and the Gallimimus: they go about 1.1 blocks on toward a wall. Acceptable.
- Data packs: with a walk radius up to 32 the look reaches 64 blocks. The block sweep loads no chunk, but the look under a step higher than 1.5 (`stopsStep`) reads with `getBlockState` and can load some. Ask `isLoaded` first, or cap the curve at 16 blocks. The shipped species reach at most 9 blocks.
- `isCurveClosed` can be up to 5 ticks old at the start of a new turn. Harmless.

# Third section: round seven (turn3j-delta; tree10, g12)

Verdict: NOT ready, 1 MUST FIX: one of the two new scenes is red in the game. M2 is cured; the limited M1 is right. 2 SHOULD.

Basis: code read and plain Java simulation (`S/rev3/src/RevTen.java`, classes of `out10`). The simulation of the wall uses a crude lag of the body. The turning classes of tree10 and g12 are the same.

## MUST FIX

**M3. The new scene `aBrachiosaurusWithNoPreyCirclesNoPlaceRoundTheEndOfAWall` is red, 4 of 4** (`S/fast/h10`, which ended while I reviewed: 95 scenes, only these 4 red): "circles place 14 of its path". It is always the same place, so it is no chance.
Cause not known; the message has no position. My simulation makes the limit the likely cause: `ticksAtPlace` counts the whole way to a place, and on a straight way that is a turn and up to some 10 blocks of walk. For a Brachiosaurus with no prey that takes, with no circle:

| Place | 45 degrees aside | 90 | 120 |
| --- | --- | --- | --- |
| 6 blocks, on the curve | 57 ticks | 138 | 181 |
| 6 blocks, turn on the spot | 68 | 91 | 105 |
| 10 blocks, on the curve | 72 | 119 | 155 |
| 10 blocks, turn on the spot | 94 | 118 | 132 |

So 100 ticks are too few for a turn of 90 degrees or more. But a stand or a real circle there is not ruled out. Trace it first (position, yaw, verdict at each tick at place 14), then change the scene. A better measure than ticks is the sum of the turned degrees at a place (540, as in `TurnGameTests`).

## SHOULD

**S6. An animal that touches a wall can still walk backward more than once.** `PathFollow.java` (`rollsIntoDanger` with walls), `TurnGate.decide`.
A wall right ahead (S3) still counts as a danger, so it can still give REVERSE beside one long wall. With 0.15 blocks of room or more: at most 1 reverse. With 0.05: 0 to 2. At 0.01, so in contact: Brachiosaurus 2 to 11 reverses (2 to 10.7 blocks), Tyrannosaurus 1 to 6, Dilophosaurus 1 to 2. The high numbers come from a stand, where the body has hardly turned when the reverse starts, so it leads along the wall again. Paths keep about 0.3 blocks for a Brachiosaurus and a straight way 0.15, so this needs an animal that was pushed to the wall or stopped at it. The builder's "can back once" is too low there.
Cure: let `rollsInto` tell a wall from an edge or a hazard; a wall alone, in ground that is not tight, gives STEP_TURN. Does not have to hold the merge.

**S7. Tell the lead about the gap.** The scene of the two herds of six Triceratops went from 2,400 to 3,000 ticks, and it takes 1,956 to 2,631 now (up to 2 minutes 12 seconds). The lead accepted "about a minute and a half". The new limit is honest, but it goes past what the lead said yes to.

## M2

- A closed curve is no danger any more, and it only changes WALK_SLOWER to STEP_TURN. It starts no reverse. REVERSE in tight ground is as before (D1115).
- From 0.315 blocks beside the wall on there is no reverse, and the turn ends after about 70 to 76 ticks (Brachiosaurus).
- No new way to stand for good: a turn on the spot always ends, and the flag is cleared with each wanted position.

## M1, limited

From 175 to 15 degrees left in open ground, no prey, already at the pace:

| Species | At 1.0: ticks, degrees per tick, radius | At 1.2 |
| --- | --- | --- |
| Tyrannosaurus | 78, 2.4, 2.6 | 45, 4.1, 1.5 |
| Velociraptor | 19, 10, 0.6 | 19, 10, 0.6 |
| Dilophosaurus | 52, 3.5, 1.9 | 35, 5.6, 1.3 |
| Gallimimus | 26, 7.3, 1.1 | 24, 8.2, 1.0 |
| Triceratops | 50, 3.5, 1.1 | 36, 5.1, 0.8 |
| Brachiosaurus | 156, 1.2, 3.1 | 156, 1.3, 3.1 |

None spins: each keeps about its full walking speed on the curve. The tightest big one is the Triceratops (0.8 blocks, 1.7 wide, 1.8 seconds). From a stand it turns for 6 ticks faster than 2.5 degrees while it is still slower than the slowest walk; the same at 1.0. The Velociraptor is as before F2.2, as the lead accepted.
At its full run with no prey a Tyrannosaurus would turn at 10 degrees on 0.6 blocks, and a Triceratops on 0.4. I found no walk in the code that asks for that without an attack target. The report of round five speaks of "a stroll at a run"; when a flight comes, this needs a look.

## New scenes

- `aBrachiosaurusBesideALongWall...`: right, it tests M2 at 0.5 blocks. Green 4 of 4 in `S/fast/h10`. It needs its red run on `red10`. It allows one reverse; the simulation gives 0, so 0 would be sharper.
- `aBrachiosaurusWithNoPreyCirclesNoPlace...`: a good idea, but red (M3).

## Notes

- Spread looks, `isLoaded` and the Javadoc of the cost: done and right. Land that is not loaded counts as an open curve; fine.
- `TurnWalkTest` now uses 1.44 times the walk for a follower; right.
- A young Brachiosaurus stays "wide" at all sizes, by its numbers.
- I found no run of `red10`.
