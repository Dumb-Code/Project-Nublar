# Review: slots-delta (a herd closes a hole on the way)

**Verdict: no MUST. The gate on `S/g24` can go on. Two SHOULD, both small.** Read: `S/t11turn/slots-delta.patch` as it stands in `S/g24`, and the logs `fast/wedgecure3_d`, `redslots3_d`, `slotcure3_d`, `hole24`. No Gradle, no game. Paths are under `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/`.

## MUST

None.

## SHOULD

### S1. A change of slots also ends a step aside for another herd or for the leader
- Where: `CrowdRelief.java:224` (`endMakingWay`), called for the mate in `TravelFollow.changeSlots`.
- It ends each side step of the mate, whoever asked for it. A step for another herd has no `passer` (`askToMakeWay`), and neither has a step out of the lane of a gap (`requestSideStepOutOf`). Both go too. On the way only the gap rule is a guard against this, and in the close-up there is none.
- Story 1: two herds cross in open ground. Member M steps out of the way of the other leader. At that moment a mate behind M, kept away for 100 ticks, changes slots with it. M stops its step and walks on in the line of the other leader. That one may ask M again only 60 ticks after its last ask (`MAKE_WAY_COOLDOWN_TICKS`), so it stands for up to 3 seconds more.
- Story 2: the same with the own leader when it turns back through its herd.
- Smallest cure: `endMakingWay` returns at once when `passer` is null, and `changeSlots` does not call it when the mate makes way for the leader. A step for a follower of its own herd still ends, and that is what the patch wants.

### S2. The seven new unit tests are not in the list of required tests
- `common/src/test/required-tests.txt` in `S/g24` has none of `HoleWatchTest` (5) nor the two new ones of `TravelOrderTest`. The build stays green ("new test(s) not in the list"), so nobody notices when one of them is lost later.
- Cure: `:common:updateRequiredTests`, and commit the list with the patch.

## NOTE

- N1 `HoleWatch.java`: it keeps the nearest distance and the ticks while nobody calls it: on a walk to water, on a herd path, while the follower stands ahead of its slot. One that was 90 ticks from a change and comes back from the water far behind counts as "kept away" after 10 ticks, although it gets nearer all the time. The harm is an early change. Cure: begin again after a tick without a look, as `FileWait` does.
- N2 `TravelFollow.closeHole` runs before `steerTo` and before the ask for a path, but `slot`, `arc` and `target` are those of the old slot. So for one tick it steers to the old one, and a path asked in that tick has the old arc with the new lane. Cure: change the slots last.
- N3 The words of `mayGoAhead` ("it walks freely in its band") say more than the test does: a mate that drinks, eats, sits down or stays with a young passes too. The hole is then as large as before, so nothing gets worse. `FollowFormation.canFollow` is there for it.
- N4 The side step of the animal that begins the change does not end, only that of the mate. "Nobody steps aside after a change" holds for one of the two.
- N5 `closesHole` says that the squares get less with each change, so it comes to an end. That holds only while nobody moves. What really holds a flutter down is the 100 ticks, which begin again with the new rank. Say so in the comment.
- N6 `changeSlots` takes the first mate that passes, in the order of the grid, not the best one. It works, with some more changes.
- N7 `TravelOrder.leadsBand` works out the first place of the band as end minus count; `Band.first()` gives it. No unit test holds `leadsBand`, and none the limits "same band" and "no lead".
- N8 The rule for the last 200 ticks of the close-up is off in a drag and for the late members after a journey: there is no start of the settling then, and `settledTicks` gives a negative number. It is as before the patch, but the comment should say it.
- N9 The scene is only a guard, as its comment says. The proof is `slots18_d` and `redslots3_d` (8 of 8 red without the rule, with the stricter check) and the 40 herds.
- N10 `WEDGE_BLOCKS` 2 to 2.5 follows from the patch: under 2 blocks it does nothing, and 5 of the 40 herds ended at 2.26 to 2.33. The comment says it.

## The questions

- **Flutter:** none found. In the 40 herds of twelve I count 0.4 changes per herd, 2.5 at most, no animal back in the place that it had just left, and no change after 76 blocks (`S/r12feet/swaps_review.py`, one look per 20 ticks). That is straight, open ground with one species.
- **One member per rank:** yes, at all times. `changePlaces` swaps the list and the map together, and does nothing when one of the two has no place.
- **The next gap:** the order stays right. In a line the change puts the one that is ahead first, which is what `waitsInFile` wants too, so the two rules do not work against each other. In the file, before it and in the turn of the herd nothing changes.
- **A member that leaves, dies or unloads:** the others move up, their rank changes, and their 100 ticks begin again. For the rest of that tick nobody has a slot, and NaN passes no test. One that joins comes last.
- **Restart:** the order, the slots and the watch are not saved, as before. A new journey resets the watch.
- **Bands:** no change between two bands and none with the lead of a band, on the way. In the close-up both can happen, as before the patch.
- **Two herds that meet:** at a gap it is off. In open ground see S1.
- **Herds of 100:** per follower and tick a few reads of maps and one look at the gaps in use. The search of the grid comes only after 100 ticks, once per 10 ticks.
- **Do the tests prove something?** The unit tests do: each one would be red without the line that it is for (rank, step, limit, NaN). They hold the rules, not their calls.

## Not checked

- Bands (36, 100), slow and wide species, bends and forest: `wedgecure3_d` has none of them. The gate and the scale runs have to show them.
- The whole gate on `S/g24`.

## After the cures (`S/g25.diff`, g24 against g25, 22:41)

Right, no new fault found by reading: S1 and N1 are cured (`requestSideStep` always clears `passer` first, so no old one can end a step for another herd). One thing to measure again: the 100 ticks must now come without a break, and each herd path of a follower breaks them, so g25 changes slots later or less often than the tree that gave 0 of 40 herds with a hole.
