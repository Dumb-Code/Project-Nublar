# Review: g13 -> g15 (end of a path on a step, new scene, edge of the land)

Verdict: NOT ready. 1 MUST, 2 SHOULD. The rule cures the hunter, but it also ends each path whose last step leads DOWN. The edge scene is still red in the builder's own runs with goal 4.

Basis: code read, the logs in `S/fast`, and a small Java calculation (`S/rev3/src/StepEnd.java`: reach, box, `SpeedStep`, friction). No Gradle, no game.

## MUST

**1. `aHerdThatWalksToTheEdgeOfTheLandLoadsNoChunk` is still red with goal 4.** `gametest/EdgeOfLandGameTests.java:62`
Both runs of `bisect/edge14` (the tree with `WALK_GOAL_BLOCKS = 4`) have one red of 8: `edge14a` "the leader left the land that ticks by 0.044 blocks on tick 865", `edge14b` by 0.026 on tick 2310. With goal 3 `edge_new` had one red too; the old tree (`edge_old`) had none of 7. So the change is not shown to help. The reason in the Javadoc does not fit either: a leader that goes over the edge from a goal 4 blocks before it went 4 blocks on, and a curve at the walk takes about 1 to 3. Trace the leader in the ticks before (goal, path, verdict, side step, unstack, who leads), then choose the cure.

## SHOULD

**2. A path that ends one step down ends on the ledge above it.** `ai/util/PathFollow.java:272, 299-302`
`isOnStairAbove` does not ask from where the animal came. On the way down its box still lies on the ledge when its middle is within reach of the last place. There it is on the ground and exactly one block above, so the path is done. Before, it walked on until it fell to its goal. Where the last places are level or lead up, nothing changes.

| Species | Counts as there from | Box leaves the ledge at | Rests at, from the slowest walk |
| --- | --- | --- | --- |
| Velociraptor | 0.42 blocks | 0.17 | 0.34: stays on the ledge |
| Gallimimus | 0.40 | 0.10 | 0.33: stays |
| Dilophosaurus | 0.47 | 0.03 | 0.38: stays |
| Triceratops | 0.50 | 0.28 | 0.30: stays |
| Tyrannosaurus | 0.50 | 0.22 | 0.30: stays |
| Brachiosaurus | 0.50 | 0.32 | 0.20: falls |

A path brakes to the slowest walk at its goal. An animal that is still at its walk rolls over the edge (not the Dilophosaurus).
It can also stay there: a walk with close enough 0 has not reached its goal (one block too high counts as one step). A new path to the same goal is then done in its first tick, with no move.

- **Water, Brachiosaurus:** its step is 2.5 (3 with big genes), so it also counts from 2 blocks above water. At a corner of the bank the water is then up to 2.6 blocks from its feet, and a drink reaches 2.24. It ends its walk thirsty and can do so again and again. Rare: only with the water 2 below and the body diagonal to it. With water 1 below each species can drink.
- **Rest beside a companion:** no harm; `isAtRestPlace` has no height, or three tries end it.
- **Step values:** 1 for each species whose box is up to 4 blocks high (so all but the Brachiosaurus at average genes), 1.5 above that (a big Tyrannosaurus), Brachiosaurus 1 / 2 / 2.5 / 3 at a size of 0.5 / 0.8 / 1 / 1.2.

Cure: do not use the rule when the last step leads down, for example only when the place before the last one is not higher than the last one, or when there is none. That keeps the cure of the hunter: in `nw13` the place before its last one is one block lower (y 3, then 4). Add the opposite scene: a Velociraptor walks from a ledge to a goal at its foot and must stand on the ground there.

**3. The new scene has no walk in it.** `gametest/PathTurnGameTests.java`, `aPathThatEndsAtTheFootOfAStep...`
It is a true proof of the rule: red 4 of 4 without it (`S/fast/r14`, "it walks on"), and it checks its start place first, so `isDone` cannot come from a refused path. But it uses a path of one place and an animal that is set on the step, so it stays green with the fault of point 2. The scene under point 2 closes that.

## Your cases, one by one

- **Drop of 2 or more:** only the Brachiosaurus and a Tyrannosaurus with a step of 1.5 or more count from higher than 1; else no change.
- **Fence top (1.5):** a step of 1 does not reach it. For a step of 1.5 or more an animal that stands on a fence over its goal counts as there. It is not led onto one, so rare.
- **Wall top, 1 block:** as point 2.
- **Gate:** its places are level, no change.
- **Goal under a step for food:** point 2, but eating has its own reach: item 3 blocks, carcass 2, feeder 2 to 3 blocks, all from the body box.
- **Nest:** I found no walk to a nest.
- **Follower:** steering has no path; on its herd path point 2 holds, and it then steers on.
- **Jump (`Landing`) as the last place:** in the air nothing counts, because the rule asks for ground. A jumper that comes down on a block 1 above its landing now counts as arrived; before, `isOver` kept it going until it came down.
- **Swimmer:** `maxUpStep` is limited in water and the animal is not on the ground; no change.

## Callers with their own check

Bite (own reach), `Eat`, `EatCarcass`, `EatFromMeatFeeder`, `Drink`: yes, each tests its distance. Rest: yes, level distance only. Lab hatchling: yes, by its distance from home. `StuckLadder.hasEndedItsWalk` takes a done path as "came to its goal", so an animal that stays on a ledge by point 2 does not count as stuck.

## Edge scene: what it guards

- **No chunk loaded:** still guarded, by the same watch.
- **`AT_EDGE_BLOCKS` 7:** still reached in all green runs, but with no room left: goal 4 and an arrival within 3 blocks give exactly 7. A search from 7 still reads 44 blocks past the edge, more than the 32 that are loaded, so the scene still means something. 8 would hold too (43).
- 3 or 4 journeys and 95 to 137 blocks in the runs, over the least of 2 and 75.

## NOTE

- A last place on a slab or a path block: the ground there is higher than the row of the place, so the next stair is up to 1.5 above it. The rule misses that for a step of 1.
- `docs/java-best-practices.md`: names, Javadoc and size are fine. The rule costs nothing before the last place.
- `HerdBandsClientGameTest` allows a hole of 12 blocks (`GAP_BLOCKS`) and not of 8.1 (half a `GAP_STEP`) now. That is a looser test, not named in your question; I did not judge it.

## Not checked

Any run of my own; `S/fast/x15`, which had no result yet.
