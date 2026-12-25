# Review of Task 23 (two herds at one gap)

Judged: `/tmp/claude-0/s/710832795560/scratchpad/t23/tree1` against `t19/treeHd`. Line numbers are those of tree1. The report was there, unfinished (status: first runs queued).

Run by me: `GapTurnsTest`, `ReverseMoveTest`, `TurnGateTest` on the builder's classes of tree1 (`t23/out3`): 25 of 25 pass. One program of mine on the same classes (`/tmp/claude-0/s/710832795560/scratchpad/r23/src/.../R23.java`, output `r23/run.log`): findings 1, 2 and 4. No game run: no log of t23tree1 existed when I wrote this (07:00 UTC). What I say about a GameTest is a forecast from reading.

## Findings

### 1. MUST FIX: a turn that nobody ends: the late part of a herd waits for ever

`S/GapTurns.java` `holdsSteering` (189, 190), `holdsWalk` (217 to 222), `look` (243), `waitAhead` (270, 290), `Gap.mayEnter` (547).

Only the look of a leader settles a turn, and only when that leader is in the gap or has it within 6 blocks on its path. When the leader of the herd with the turn is through, and no other leader comes, `first` stays that herd for ever. Every animal of another herd is then refused. The refused animal itself writes `gap.lastUse` in each tick, so `forgetIdle` never drops the gap, also when another leader of the level looks.

Program: a member of herd 2 stands before the gap 150 ticks after herd 1 has gone, and some leader looks every 5 ticks. It is held in 200,000 of 200,000 ticks.

When it happens:
- After each change of the order (the case of the task). W goes first, its leader is through, a follower is held, E gets the turn and goes through. Nobody gives the turn back, so the rest of W stands before the gap for ever. It counts as standing on purpose, so no stuck rule helps it. I expect `whenTheFirstHerdIsHeldInTheGapFor200TicksTheOrderChanges` to end at its last wait (`first::assertAllThrough`).
- A late member of W, more than 16 blocks behind when the others are through, and E went meanwhile.
- The herd with the turn dies, unloads, leaves or ends its journey while no leader of another herd is at the gap.
- With one travelling herd too: A walks through a gap, all journeys end, and no leader looks any more, so the gap is never forgotten. Hours later a member of a grazing herd B (graze spot, rest spot, need walk: `holdsSteering` and `holdsWalk` have no test of the state) is held there for ever. The leader of B is not held (only `travel` asks), so it goes on alone.
- `isLeft` stays old in the same way: false at the last look of the leader holds the leader's own followers.

Fix: a refused member settles the gap itself when its last settle is older than 5 ticks (one per gap, not one per member). With no claim left the turn is null and everybody may go. A refusal must not keep a gap alive. Tests that fail today: a late member whose leader is through, after the other herd has gone; a member of a grazing herd at a gap which a herd used whose journey has ended.

### 2. MUST FIX: the lighter herd takes the turn from the heavier one by coming to the line first

`S/GapTurns.java` 288 to 290 (`ask` before `settle` and `mayEnter`), `Visit.ask` (`isPastLine = !isWaiting && blocks <= WAIT_BLOCKS`), `settle` (`isInside` of the claim).

Unmet line: "With nobody in the gap the herd with the heavier leader goes first".

`isPastLine` means "it did not wait at the line, so it is on its way in". But it is set before anybody has looked whether the leader may enter. So each leader that comes to the 3-block line for the first time counts as inside, also when the other herd has the turn. While the heavier leader is still between 6 and 3 blocks away its turn is not fixed, and `settle` gives the turn to the lighter one, fixed.

Program (heavy 5.2 blocks away, light 5.5 and twice as fast, the numbers of the GameTest): the turn is "heavy" for 5 looks, then the light one is at 3.0 blocks, counts as inside, and gets it. So I expect `aTriceratopsHerdGoesBeforeAGallimimusHerd` to fail. `GapTurnsTest` cannot see it: it writes the flag into the claim by hand.

Fix: a leader is past the line only when it had the turn at that look (or the turn was free). Add a unit test over `Visit` and `Turn` together.

### 3. MUST FIX: an animal that fights is stopped before a gap

`S/HerdLeading.java` 83 to 85.

`holdsWalk` runs for every member that is not the leader, with no `HerdSpacing.applies`. All other herd work is off for an animal with an attack target: the steering, the guard, and the leader itself (`travel` 200 returns before `standsAtGap`). A Velociraptor that chases, or a Triceratops that attacks, has a path, so it gets `setWait` in each tick 3 blocks before a gap where another herd has its turn, while its leader and its target go through. With finding 1 it stands there for the rest of the fight. By reading, not run.

Fix: `HerdSpacing.applies(dinosaur) &&` before the question.

### 4. MUST FIX (narrow case): with three herds the lightest can be left out

`S/GapTurns.java` 763, 764 (`give(bestOther, ...)`, the heaviest other claim).

When two heavier herds do not get on (each has a member that rests, eats or guards a young within 16 blocks behind its leader, so it is "coming"), the turn goes between these two for as long as their journeys last, nights too, and the third herd, which could go, never gets it. Program: 4,000 looks, turns 2000, 2000, 0. It is not for ever, but a journey lasts thousands of ticks.

Fix: after 200 ticks the turn goes to the herd that has waited longest (or was refused longest), not to the heaviest. One unit test.

### 5. NOTE: an old wait of a leader is used again

`waits` keeps the entry when `travel` returns before `standsAtGap` (a fight, a lead) or the journey ends. A leader that waited, fought and comes back to `travel` with no path stands where the fight ended, and its leg is dropped in each tick, as long as the old gap belongs to the other herd. The builder's own `t23/work` has a fix (`Wait.isOf`, a wait is valid for 5 ticks). Take it over.

### 6. NOTE: a member is held for a gap that is not on its way

`holdsSteering` looks chest + 3 blocks along the line, also past the target. A grazing animal whose spot lies 1 block ahead and 2 blocks before the gap does not get to it. The end of a wait (finding 1) bounds this. One line: `last = Math.min(waitReach(self), length + chest)`.
Along a plain wall nobody waits, but the cells of a gap reach about 1 block out of its opening. An animal that walks right along the wall past the opening takes its turn too, also a leader (`narrowPlace` takes a place in a known gap with any room). That is bounded, and the others come out there.

### 7. NOTE: young animals are not seen in the gap

`countInside` reads `LevelBodies`, which holds members only. A calf that follows the last adult is still in the gap when the turn goes, and the other herd walks into it. The task says "member", so this is a ruling for the controller. `HerdYoung.forEachYoung` would give them.

### 8. NOTE: before the commit

- `GapTurns.debug` (public, no Javadoc), the `LOG.info("[t23] ...")` in `Turn.give` and the log block in `GapGameTests.Herd` must go, and `GapTurns` is package-private again. `t23/work` has none of them.
- `Place.room` is never read.
- The report names `ReverseMoveTest.onlyAMateThatFacesTheSameWayBacksAway`. It is not in tree1, only in `t23/work`.

## Differences from the plan that the report must still name

Named already: `TurnGate` and `ReverseMove`, "one lane", the chest, all places of a gap and its name, what counts as progress, waiting for an animal that walks out. Still missing:
- A herd keeps its turn while members within 16 blocks before the gap still come (`COMING_BLOCKS`), and one farther off loses it. The plan only has "a member in the gap".
- The rule holds every member that steers or walks on a path, also of a herd that grazes or rests; of leaders only one on a journey.
- A walk to food or water that ended while the leader stood is given back to it (`NeedWalk.giveBack`). The ruling was "keeps its walk". No test covers it.
- The look of a leader in a narrow place goes to the end of the path, not 6 blocks: up to about 35 places instead of 8.
- A member reads the map up to 3 + 6 times per tick, not once.

## Checked, no finding

- Both herds wait: with both leaders at the line one always has the turn, and it goes over after 200 ticks. The first herd dies, leaves or unloads while the other leader waits: its claim goes at the next look (`leaderOf` null, or nobody asks, is inside or comes). It sleeps or stands in the gap: the order changes after 200 ticks. It turns round in the gap: an animal in the gap is never held, and its `coming` ends with the 200 ticks or its journey. A herd on both sides: right while a leader looks, else finding 1.
- Two that each back out for the other: back to back, none waits (`isSameWay`). Two side by side with nearly the same heading can each take the other for the mate behind; the limit of 200 ticks ends that, then the gate goes on as before the change. One wait has one limit, and a mate that stops for more than 40 ticks ends it.
- The leader's wait: before the tests of `travel`, no path end, no arrival, no straggler wait; the leg is dropped and opened again; a need walk stays. The wait works after `setWait`, because `HerdLeading.tick` runs after the navigation and before the move control.
- Open ground and plain walls make no gap: the second side is measured when the first is too tight. Deep water beside a path in water is none.
- No chunk load: `standY` and `sideRoom` read loaded columns only. No growth per tick with the number of herds for members; a look costs the herds at that one gap.
- State: weak level keys, no entity and no level in the values (ids, places, herds, as in `LevelBodies`), not saved. What stays too long is finding 1.
- Allowed edits: `TurnGate` one method and three calls, `ReverseMove` one question and one shared private method, one line in `Dinosaur`. No frozen store line, no new package pair, no test removed or weakened.
- Tests: all names of step 1 are there, the scene takes an `Opening`. The two broken trees change the patience, the mass rule, the mate wait and `mayEnter`; each of the four GameTests has a break that should turn it red.

# Re-review (tree2)

Judged: `/tmp/claude-0/s/710832795560/scratchpad/t23/tree2`, against `t19/treeK` and `t23/workOld` (tree1 itself is no longer on the disk, so "changed lines" is by `workOld` and by my notes above). Run by me on the classes of tree2 (`t23/out3`): the three unit test classes, and my program again (`r23/src2/.../R23b.java`, output `r23/run2.log`). No game run, and none of t23a or t23tree2B1 to B4 had a log yet. The line numbers are those of `GapTurns.java` in tree2.

## The four findings

1. **Closed.** `refuses`: a member that is refused settles the gap when nobody did so for 5 ticks. Program: held 4 ticks of 200,000 (before: all), both when the herd with the turn is gone and when the late part's own leader is far away. A refusal does not write `lastUse`. A settle always leaves the turn with a herd that asked, so no gap is open to two herds at once.
2. **Closed.** `passLine` comes after the settle and asks for the turn. Program: the light leader stands at 3.0 blocks, and gets the turn in 0 of 25 looks while the heavy one comes.
3. **Closed.** `HerdSpacing.applies` stands before `holdsWalk` (`HerdLeading` 84), with a GameTest and a broken tree (B3).
4. **Closed.** The turn goes to the herd that has waited longest. Program: 1360, 1320, 1320 looks (before: 2000, 2000, 0).

The old wait (note 5) and the look past the target (note 6) are fixed too.

**The ruling on calves: built, with one hole (NOTE).** `countInside` (758 to 766) goes through the young of the herds that have a visit at this gap. An adult of any herd in the gap makes such a visit, a calf does not. So a calf of a grazing herd that stands in the gap alone is not counted. A herd that travels through is right: its visit stays until the calf is out.

## New: the step aside

### 6b. MUST FIX: it pushes animals that are in nobody's way, and they walk back and are pushed again

`openLane` 403 to 421. The distance that a member needs is taken from the member nearer to the lane (`nearer.wanted + nearer.length`), also when that one stays where it is. So any two members of the waiting herd on one side of the lane, up to 20 blocks before the gap and however far beside it, are told to be 4.35 blocks apart (Triceratops: trunk 3.35 + 1), measured across the lane.

- A herd that comes along the wall and turns to the gap at its corner has its rows beside the lane, two and three abreast. Animals of one row have nearly the same distance from the lane. Program, on the real `InLane`: six Triceratops 6 to 18 blocks beside the lane, nobody in it, places 0.3 off: in 836 of 1,000 layouts somebody is pushed, 1.7 of 6 on average.
- There the step leads back along the herd's own trail, up to 4 blocks. The follower is then behind its slot, so `TravelFollow` sends it forward again at the catch-up speed, and the next look, at most 5 ticks later, pushes it back. The animal shuffles as long as its herd waits (about 500 ticks for a herd of six). This part is by reading, not run.

Fix: count a nearer member only when it has to step itself (`nearer.wanted > nearer.blocks`). One test: a herd beside the lane stands still.

### The questions of the controller

- **For ever:** no. Only the look of a waiting leader pushes, so it ends with the wait, and a turn with no progress ends after 200 ticks. A herd that stands on the line itself steps out once and stays: a step across the trail does not change its place in the order.
- **Wall, water, fire:** no. The step goes at most as far as `BodyFit.sideRoom` finds room to stand (no wall, no drop, no fire, no deep water; shallow water counts as ground, as in every side step), and the steering and the guard test each step again. With no room the animal stands, and is asked again without moving.
- **Not stepping aside (NOTE):** a leader that keeps its walk to food or water has a path, and a path cancels a side step (`HerdMoveControl.walk`). It stands before the exit until that path ends or the other herd asks it to make way. The class comment "so nobody stands before the exit" is too strong.

## Before the commit

- The report is still the one of tree1 (06:53). Missing: the step aside, the three new GameTests and their lines for Task 27, calves, "waited longest", and the differences listed in my first review.
- `GapTurns.debug`, the `[t23]` lines in `Turn.give` and in `GapGameTests.Herd` are in tree2 again.
- No broken tree takes the step aside away, so no run shows that a test needs it.

# Re-review 2 (tree4)

Judged: `/tmp/claude-0/s/710832795560/scratchpad/t23/tree4` against `t19/treeL`. tree2 is no longer on the disk, so "changed" is by my notes of the last round. Run by me on the classes of tree4 (`t23/out3`): the three unit test classes (32 of 32 pass) and a new program (`r23/src3/.../R23c.java`, output `r23/run3.log`). No game run; t23c had no result yet. The time of the scene of two herds of six is not judged. Line numbers are those of `GapTurns.java`.

**No new MUST FIX.**

## Closed

- **Step aside.** `settleLane` counts a mate only when that one steps itself, and only one right beside it. Program: a herd beside an empty lane, somebody pushed in 0 of 1,000 layouts (before: 836). A member whose next point lies in the lane stands (`Wait.closes`), so nobody walks back in. B5 takes the lane away.
- **The calf alone in the gap.** `countInside` looks for young animals in the box of the gap itself (903 to 910).
- **The leader that keeps its need walk.** It steps aside by `askToMakeWay`, which leaves the path in place.
- **The straight way.** `nearestNode` begins at the place of the path nearest to the animal. The way to the gap can come out up to about 1.4 blocks too long when that place lies behind the animal, so it stops that much later at most.

## The two questions of the controller

**Is a straggler left on the wrong side because the leader no longer waits?** Not by this change. The wait for stragglers is a slow walk of at most 200 ticks per journey, about 4 blocks for a Triceratops. In the gap it is not used up, so the leader has all of it afterwards. A straggler that comes late gets the turn again by itself (finding 1).
What can leave one behind is the wait for other herds: the leader of the straggler walks on meanwhile. Its trail holds 128 blocks, that is about 1,450 ticks for a Gallimimus and 2,800 for a Triceratops. One herd of six Triceratops takes 600 to 900. So it needs two or more large herds in a row. Then the straggler has no place on the trail and follows the general catch-up rules of Task 19. NOTE for the hand-back.

**Does the turn change while a straggler still comes?** Not by the new exit place. Program, three species, walls 1 and 3 thick, journey speeds 0.045 to 0.198: a straggler 9 blocks before the gap is counted in 360 of 360 cases, and nobody counts as out before the exit but for 0.2 blocks in a wall 1 thick, where the claim of the member itself holds the turn (by reading). It does change in these cases:
- more than 16 blocks back (named, difference 7), or 200 ticks with no progress: a last one that comes alone at 0.045 from more than about 9 blocks before the gap is still walking then. That is the text of the task.
- NOTE: the leader has turned along the far side of a wall 1 thick, and the last one stands 8 blocks beside the gap and 3 before the wall: the trail behind the wall is nearer to it than its own way, so it counts as through. It waits for the other herd and then goes.
- NOTE: a leader at 0.4 blocks per tick can cross a wall 1 thick between two looks (Gallimimus and Velociraptor, 10 of 20). Then nobody behind it counts as coming. No journey is that fast.

## Notes

- `isPassing` is true for a herd that is alone too, so in a long corridor or a narrow forest the leader never slows down for stragglers, with no other herd near. The effect is the same 4 blocks. The report names it only in a table: it belongs under "Differences". The corridor and forest scenes of Task 19 have to run on this code.
- `holdsSteering` 207 to 211: the test of the lane comes before "an animal in the gap is never held". A member in the gap that walks out into its own herd's lane is stopped in the gap, for at most the 200 ticks. It needs a herd on both sides whose leader waits. Fix: put the test of `gapOf` first.
- Before the commit: the limit of 2,400 and the TIME line in the scene of two herds of six (102 to 110) go back to 1,200, and `GapTurns.debug` and the other `[t23]` lines go.

# Re-review 3 (tree10)

Verdict: **not closed, 2 MUST FIX.** Two herds can still block each other for good.

How checked: the diff of `GapTurns`, `GapTurnsTest` and `GapGameTests` (`patchc/old1` to tree10), the game log `fast/t23x1`, and a program on the real `GapTurns`, `DinoGroup` and `GroupManager` (`r23/src4`, logs `run4.log` to `run6.log`). Limits of the program: the animals and the walking are my own simple model, so "blocked" there means "the rules offer no way out", not a game result. The leader's `waitAhead` needs a real path, so the program does not run it: it has my copy of its rule. The rules for followers, the turn and the lane are the real code. Lines are those of `patchc/mine/GapTurns.java` (tree11). The program ran on tree10 and on a copy of tree11: the same rows with two herds are blocked in both. `t23x2`, `t23xP` and `t23xB` do not exist; tree10 was replaced by tree11 while I worked.

## 1. MUST FIX: an animal held for more than about 250 ticks in the gap, and the other herd outranks it

Two herds of 4, gap 3 long, T18's ask on, the second herd heavier. One follower of the first herd held in the gap 60, 120 or 215 ticks: all through. Held 260 or 700, or asleep 700: nobody through for the rest of 6,000 ticks, while the order changes 29 times. All followers held 260: the same. With the first herd the heavier one, or with the gap rules alone, all these cases end.

Why: the order changes at 200 ticks (`PATIENCE_TICKS`), and after 100 ticks (`LEAVE_TICKS`, 70) the held one no longer counts as leaving. So the leader of the new herd walks on until its chest is in the gap cells (its middle is still 1.5 blocks outside). `gapOf` counts the chest, and `holdsSteering` (200), `holdsWalk` (234) and `waitAhead` (334) never hold an animal with `gapOf != null`. When the order comes back, that leader is not refused, so it does not clear the lane, and T18 lets only the higher rank ask.

Repair: these three places test the middle of the animal (`gapAt(x, y, z)`), not chest or hip; `countInside` stays. Tried on a copy of the class for the first two, and in my copy of the rule for `waitAhead`. All rows above then end in 1,140 to 1,520 ticks. Not tried in the game.

## 2. MUST FIX: no lane is kept for a herd whose journey has ended

`laneBefore` (`!other.journeyActive()` returns null). `DinoGroup.onLeaderChange` ends the journey, so when the leader leaves the world in or behind the gap, nobody clears the way for its followers inside. Program: blocked with the gap rules alone, and with T18's ask when the other herd is heavier. (My model lets the followers walk on to the other side; in the game they graze or follow the new leader.)

In the game log of tree10 (`whenthefirst...`, no copy number) something like it is seen: W1 stands at 60.5/54.9, just behind the gap, with E1 at 63.7/57.3 before it, both without a step from tick 1300 to 2000. The first herd was SETTLING from 1400 and NONE from 1800. I did not prove that this is the cause there.

Repair, tried on a copy: with no journey the lane goes straight out of the gap. With repairs 1 and 2 together every case with two herds and a short gap ends.

## 3. The runs

tree10 is red: `t23x1` 3 of 6. `twoherdsofsix` copy three (over 1,200, the question for the lead), `whenthefirst` copy two (the first herd did not wait) and `whenthefirst` (the second herd is not through on tick 2602). tree11 changes only `waitAhead` (a leader whose turn has come stands also farther than 3 blocks away). That is right, but it repairs neither 1 nor 2.

## 4. The cases asked

| Case | tree10, program |
|---|---|
| Leader through or not, nobody held | through |
| One or all followers held up to 215 ticks | through |
| Held or asleep longer | finding 1 |
| One dies in the gap after 300 ticks | through |
| A calf stands in the gap for good | through |
| Leader leaves the world in the gap | finding 2 |
| Journey ends behind the gap | through |
| Three herds, nobody held | blocked in 1 of 3 settings; with both repairs also in 1 of 3, another one |
| Three herds, the third behind the first, one held 300 | blocked in 2 of 3 settings, also with both repairs |
| Gap 15 long, one asleep 700 | blocked, also with both repairs: both herds are inside |

The last three rows are NOTES. With three herds the jam is one of room: two herds wait on the same side and the ones in the lane have no place to step to; how much room there is comes from my model. The long gap ends when the new herd does not enter while a grown animal of the other herd is inside, but that rule blocked three herds in the program, so I do not propose it. Name both as limits in the report, or give them a scene.

## 5. Is the order fair

Yes. The turn goes on every 200 ticks to the one that has waited longest, also while nobody moves (27 to 40 changes in the blocked runs). No herd is left out by the order, only by a block.

## 6. The scenes

- `whenTheFirst...`: still asks the plan's rule. Start in a tick with a look and 200 to 220 is exact, not easier: the look comes every 5 ticks. **Easier in one point:** all followers are held, and all are freed in the very tick of the change. So the held one is never still inside when the new herd comes, which is finding 1. MUST with the repair: a scene with one follower held 300 ticks, the others free, the second herd heavier.
- `aMemberOfAGrazingHerd...`: not easier for the gap rule, it must have waited at the gap before. It no longer covers a member behind its own leader. That is the open fault of T18: name it in the report.
- `GapTurnsTest`: the three new tests ask what they say. None has an animal with only its chest in the gap.

## 7. Before the commit

The report has nothing yet on the deadlock, `LEAVE_TICKS`, the kept lane and the changed scenes. The `[t23]` lines are only in the tree copies, not in `patchc/mine`.

# Re-review 4 (tree12)

Verdict: **not closed, 2 MUST FIX.** Both findings of re-review 3 are repaired as asked (`isIn`, `Gap.outward`), and with them no case of two herds and a short gap blocks by the geometry any more. What is left are two faults in who asks for the turn.

How checked: `patchc/mine` of 10:17 (tree12), the diffs, the logs `fast/t23y1` (tree11) and `fast/t23z1` (tree12, not finished when I wrote this), and the state table on the real `GapTurns` (`r23/src13`, `st10` to `st15`). In my copy of the walking model I changed two things: one that has stepped aside lies across, and a leader that is let go has no path for some ticks (`-Dleg`).

## 1. MUST FIX: the herd that gets the turn loses it again while its leader waits for a path

A leader that waits has given up its leg. When its turn comes, `look` returns null, `standsAtGap` opens a new leg search, and until the path is there `waitAhead` finds no gap: `hasPath` is false and `before` is null. So nobody asks. After 10 ticks (`isRecent`) `wantsThrough` is false, `settleTurn` drops the herd, and the turn goes back to the herd that is held in the gap (`own == null`, so `isFixed` does not help).

In the game, tree12, every copy with a held animal that had run:

| Scene | Turn to the second herd | Back to the first |
|---|---|---|
| `whenTheFirst...` | 1808 | 1848 |
| copy two | 4412 | 4427 |
| `bothHerds...450Ticks` copy three | 4141 | 4183 |
| the same scene | 6995 | 7037 |
| copy two | 7879 | 7921 |

All five are red for this reason: "the first herd did not wait", "the other leader did not come up to the gap". In tree11 the same pause started the 200 ticks again, because `claims.size() < 2` counts as a new wait: held for 300 ticks, the order did not change in 3 of 3 copies.

In the program, with a pause of 15 ticks, 57 of 5,496 states block for good: both leaders stand and the turn goes back and forth 289 times in 4,000 ticks. With no pause, or 30 ticks, these states end, so it depends on the timing.

Repair: a leader that was let go keeps asking with its last distance until it has a path (with an upper limit, for a leg that finds none). Tried in the program at 15 and 30 ticks, together with 2: 0 of 5,496 block.

## 2. MUST FIX: the turn is not settled any more when the herd that has it may enter but cannot

`refuses`: `if (!isSettled && isDue)`. A member with the turn never settles. When both leaders are through, and the other herd has nobody left who is refused (its last one is in the gap or just out of it), nobody settles. The turn stays where it is, also after 200 ticks without a step, and nobody clears the lane. State runs 3439 and 3527 (tree12, with no pause and with 30 ticks): "settled 3,291 ticks ago", one member is left behind for good. In your first table the same can be seen in 3518 and 4010. So those are not only the walking model.

Repair: `if (isDue)`. It costs one look per gap in 5 ticks. With it: 0 of 5,496, with and without the pause (with 1 repaired).

## 3. The questions

- **`Sim4.look` against `waitAhead`:** the same rule but for two things. It has no pause for a new path, and that hid finding 1. And it measures the way anew when the leader has stepped aside, where `waitAhead` keeps `before.blocks()` for a leader with no path. The second makes no difference now that a leader stays until its turn.
- **A leader that keeps its walk to food or water:** right for all species but Brachiosaurus. `ASIDE_BLOCKS` is 4, but a Brachiosaurus steps 5.2 blocks aside for another one (hip 2.47, half the width, `GAP`, margin). If it stopped more than 4.8 blocks before the opening, it no longer finds the gap, walks back into the way and is sent aside again. NOTE; take the width of the lane in place of the 4. By reading, not run.
- **Can "past it" hold a herd too long?** No. The way is at most about 9 blocks, so some 200 ticks behind one that walks at 0.045. A herd that ends its journey right behind the gap and grazes there (moves every 400 to 800 ticks, 25 runs each, herds of 3 and 6) stops the next leader for 233 ticks at most, mostly 0 to 100.
- **`hasComeOut` with no exit:** counts one that only had its chest in the opening on its own side and stepped back as "on its way out". That holds the other herd for up to 100 ticks. NOTE: not while its leader asks. Slowest state 729 ticks in place of 856.
- **The 10 blocked runs:** half right. With bodies that lie across, 8 of 10 end. The other 2 are finding 2, and it ends them.
- **Your two changes to the model:** both fair. The other side after 10 ticks is `SIDE_STEP_STUCK_TICKS`, but the game forgets the closed side after 60 ticks and the model after 200. Going round each other from 4 blocks is right on open ground. Neither would have shown finding 1.
- **Can tree12C stay green in the 450 scene?** At present it is red for the wrong reason, as tree12 is. After repair 1 it could be green in one way: when the turn goes back, a follower of the second herd within 5 blocks of the opening is refused, and its `keepLane` sends all of the herd aside, the leader too. So look at why it is red, not only that it is. If it is green, put the followers of the second herd farther back.

## 4. The scenes

- The 450 scene is a good one: it asserts that the other leader has come up, and that assertion found finding 1. The old scene of 300 ticks was green without the order ever changing.
- `whenTheFirst...` is right as it is, now that a leader stays until its turn. In tree11 it was red after 101 ticks because `waitsAtGap` also ended when the leader walked up to the line.
- Still open as limits: three herds (1 of 3 settings) and a sleeper in a gap 15 long. Name them in the report.
- `twoHerdsOfSix...`: 1,783 to 1,973 ticks in tree11, 1,814 to 1,842 in tree10. The question for the lead, not judged.

# Re-review 5 (tree13)

Verdict: **not closed.** Read: the difference to tree12, the log `fast/t23a1` (first run), and a program on the real classes of tree13 (`r23/src16`, `src18`, my walking model). The two causes that the coordinator names for tree14 were known when I wrote this; I found the second one on my own, the first one not.

1. **MUST FIX (cause 2 of tree14): the 200 ticks of the herd with the turn run while it may not go in yet.** `whenTheFirst...` copy two: turn to E at 3294, W1 stands 4 blocks behind the gap from tick 620 to 740, E's leader is 7 blocks away and waits for it, and at 3494 the turn goes back. In the program a stop of 60 ticks there is enough. **My answer in re-review 4, that "past it" cannot hold a herd too long, was wrong:** the wait is about as long as the patience. Repair tried on a copy: no patience while the herd with the turn is held back by the last one of the other herd, for at most 200 ticks after it got the turn. The second herd then goes first with stops of 60 to 300 ticks; the state table was not finished with it. The limit is needed: `isWalking` reads the speed, and one that pushes on the spot "walks" for good.
2. **MUST FIX: the new scene `matesWithTheTurn...` does not test its rule.** `leavesWayFree` asks for 1.5 blocks beside the middle, and the mates come to rest at 1.3 to 1.8 by themselves. Copy three was green and the turn never changed (one line "the turn goes", at 69). Copy two was red because a mate stood at 1.8 before the change. So tree13E can be green as well. Repair: assert that the turn changed or that the mates are refused, or ask for about 2.5 blocks (after a real change they stood at 2.1 to 3.5), and with a time limit of about 200 + 65 ticks.
3. **SHOULD: the 450 scene can hide the chest fault again.** The mates of the second leader are freed in the same tick as the held one. They reach the gap some 150 ticks later, are refused and send the leader aside, and the scene has 2,600 ticks. Free them when the held one is through.
4. **Can a leader ask for ever?** Not in a way that holds the other herd. Turned back, fights or journey ended: the turn is gone after 42 ticks. No path ever, or a path and no step: 200 ticks at most, by the patience. With a path there is no limit of its own, but the patience holds there too. The repair of 1 must keep its limit for this reason.
5. **Are 100 ticks safe?** Up to a pause of 95 ticks 0 of 5,496 states block. With every search taking 110 or 150 ticks, 3 block for good (such as 1623 and 1655): the turn is lost before each path. The line for searches is first come, first served, so this needs a very full server. NOTE: name it as a limit, or let the leader ask as long as its search is open.

# Re-review 6 (tree14)

Verdict: **not closed, 2 MUST FIX**: one in the rule, one in the 9th scene. The three changes to `GapTurns` do what they say. Read: the difference to tree13 and the first run `fast/t23b1` (15 tests). Program: my cases and the state table on the tree14 class, with the builder's model.

1. **MUST FIX: the leader wipes the exit when it has just come out, and its herd loses the turn.** `whenTheFirst...` copy two: E's leader is in the gap at tick 960 ("coming 3"), and at 980 its middle is at 52.7, 0.3 blocks out of the cells. The log then says "nearest -2.0, exit NaN, coming 0". `nearestNode` goes back to the node at 53.0, which is still a place of the gap, so `findAhead` gives the gap as ahead with 0 blocks, and `Visit.ask` sets `exitArc` to NaN. From then on nobody counts as coming. No mate is near enough to ask, so the claim is gone and the turn goes back at 13441. Copy three is red with the same pattern.
   - It happens in all 17 copies of `t23a1` and `t23b1` in which a second herd goes through, always to the herd that walks west: a node on the edge of a cell belongs to the cell on its east side. It costs the turn only when the mates are more than about 5 blocks from the gap.
   - **It came with my repair 1 of re-review 3** (`isIn`: only the middle counts). Before, a leader with its hip in the gap counted as inside.
   - Repair (by reading, not run): a place that lies behind the leader is not ahead of it. In `findAhead`, skip a place whose direction from the leader points against the step; or do not ask while the leader is behind its own exit (`hasExit` and `isBehindExit`).
   - No program can show it at present: the path and `findAhead` are a copy in the model, and there the mates follow closely. A unit test needs a leader 0.3 blocks behind the last place.
2. **MUST FIX: the 9th scene is red 3 of 3 because the gap is forgotten, not because of the rule.** The mate stands 15 blocks from the opening until the leader is through. Nobody settles meanwhile, `forgetIdle` drops the gap after `IDLE_TICKS` = 200 (gone in the log at tick 560), and the mate comes at about 700. A member never finds a gap by itself, so it is never refused. Let it stand 6 to 8 blocks before the opening. Hold the Gallimimus with `Herd.hold`, not `setNoAi`: a speed that is left over can count as walking.
3. **The program agrees:** 0 of 5,496 blocked and 0 turns lost with pauses of 15 and 110 ticks at a pace of 0.045, and with 15 at 0.08. A leader that fights, turned back or ended its journey loses the turn after 42 ticks; one with no path ever, or one that does not step, after 395.
4. **NOTE:** when the way comes free late, little of the 200 ticks is left. With a stop of 120 ticks behind the gap and a pace of 0.045 the second herd lost its turn after 395 ticks. It gets the next one, so nothing blocks. Better: the look in which the way comes free counts as getting on, once per turn.
5. The 450-tick scene is green 3 of 3, `whenTheFirst...` 1 of 3, the grazing scene 3 of 3. `twoHerdsOfSix...` is over 1,200 in 3 of 3, the question for the lead.

# Re-review 7 (tree15)

Verdict: **closed, no MUST FIX left.** Read: the difference to tree14, and the first run `fast/t23c1`. Program: the state table and my own cases on the class of 12:12.

- **The wiped exit:** `placeAhead` and `isPast` repair it. In `t23c1` no leader loses its exit any more (in `t23a1` and `t23b1` all 17 did). `holdsWalk` needs the same rule, so it is right that it uses it too.
- **The runs:** 12 of 15 green. `whenTheFirst...`, the 450-tick scene, the grazing scene and the 9th scene are 3 of 3 each. By the log for the right reason: in the first two the turn goes to the second herd and stays there until it is through or, in the 450-tick scene, until its next patience is over; in the 9th scene it changes once, about 470 ticks after the first turn. `twoHerdsOfSix...` is over 1,200 in 3 of 3 (1,921 and 1,977 in the two copies whose time I read), the question for the lead.
- **`WAY_OUT_TICKS` is 300 in the files since 12:12; the message of the builder still said 200.** The program agrees with 300: 0 of 5,496 blocked, 0 turns lost, and the stop of 120 ticks from my last note no longer costs the turn. The price: a herd that has the turn and does not get on can hold the other one for 480 to 500 ticks, before 395. I could not see which value `t23c1` had; its class files are gone. So the version that goes into the worktree needs one run with 300.
- **NOTE:** `isPast` can miss when the path turns by 45 degrees exactly at the edge of the gap and the leader walks beside its path on the outer side: 19 % of the passages at 0.1 blocks beside, 79 % at 0.3, 0 % when it cuts the corner as walkers do (calculated, not run). It costs a turn at most, no block. Safer, if it is ever seen: do not ask while the leader is behind its own exit.
- **Broken copies:** 15G was green in the one copy that was through when I wrote this. tree14 had the same fault and was green 1 of 3, so judge 15G by all its copies, and by "exit NaN" in the log. 15E had not run.
- `twoHerdsOfSix...`: near the end of the first herd the turn goes back and forth for some 50 ticks, because a late member of the older herd asks again. It is the rule for equal leaders, and it costs little.
