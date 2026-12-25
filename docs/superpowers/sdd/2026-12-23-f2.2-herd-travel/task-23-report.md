# Task 23 report: two herds at one gap

STATUS: done with tree15b, which `port.sh` carries. Nothing is in the worktree yet. Four scenes, three copies each, are green in two runs: fast/t23c1 (200 for `WAY_OUT_TICKS`) and fast/t23c2 (300, the final value). The four other tests are green with the final value (fast/t23co). The review has no MUST FIX left; it asked for one full run with 300, and t23c2 is that run. The test of two herds of six is red at 1,200 ticks: measured 1,772 to 2,139 in the 26 runs up to tree15b that ended, and one of 27 did not end (see "Limits"). The lead decides the number.

**In game:** two herds that meet at a gap go through one after the other. The other herd stands 3 blocks outside and beside the way, and goes when the last one of the first herd is out.

## What changed

- New `S/GapTurns.java`: the gaps of a level, whose turn it is, and the three questions "does this animal stand now": for a leader on a journey, for a member that steers, for a member on a path of its own.
- `S/HerdLeading.java`: `standsAtGap` before the tests of `travel` (a leg is given up and asked again, a walk to food or water stays); `waitsAtGap` (public, for `Dinosaur`); 4 lines in `tick` for a member on a path; no trail points while the leader waits; no wait for stragglers while the herd passes a gap.
- `S/HerdSteering.java`: 3 lines in `steerToTarget`: the member waits (speed 0) while its next 3 blocks enter a gap in which another herd has its turn.
- `S/TurnGate.java`, `S/ReverseMove.java` (the controller said yes): the rule from the review of Task 11.
- Tests: `GapTurnsTest` (20), `ReverseMoveTest.onlyAMateThatFacesTheSameWayBacksAway`, `GapGameTests` (9). No test is gone.

## Lines for others

**Task 25, `Dinosaur.isStandingOnPurpose()`** (a held animal is not stuck):
```java
                || HerdNeeds.isDown(this) || HerdLeading.waitsAtGap(this);
```

**Task 27, `GameTestInit`:**
```java
        TEST_FUNCTIONS.register("twoherdsofsixtriceratopspassagaptwowideinoppositedirectionswithin1200ticksandneverbothinthegap",
                () -> GapGameTests::twoHerdsOfSixTriceratopsPassAGapTwoWideInOppositeDirectionsWithin1200TicksAndNeverBothInTheGap);
        TEST_FUNCTIONS.register("whenthefirstherdisheldinthegapfor200tickstheorderchanges",
                () -> GapGameTests::whenTheFirstHerdIsHeldInTheGapFor200TicksTheOrderChanges);
        TEST_FUNCTIONS.register("atriceratopsherdgoesbeforeagallimimusherd",
                () -> GapGameTests::aTriceratopsHerdGoesBeforeAGallimimusHerd);
        TEST_FUNCTIONS.register("amemberofagrazingherdisnotheldbyaherdthatisgone",
                () -> GapGameTests::aMemberOfAGrazingHerdIsNotHeldByAHerdThatIsGone);
        TEST_FUNCTIONS.register("ananimalthatfightsdoesnotstopbeforethegapofanotherherd",
                () -> GapGameTests::anAnimalThatFightsDoesNotStopBeforeTheGapOfAnotherHerd);
        TEST_FUNCTIONS.register("aleaderwhosewalktoaneedendswhileitwaitsgoesonwhenitsturncomes",
                () -> GapGameTests::aLeaderWhoseWalkToANeedEndsWhileItWaitsGoesOnWhenItsTurnComes);
        TEST_FUNCTIONS.register("thefrontoneoftwothatbackoutofalanewaitsfortheonebehinditanddoesnotturninthelane",
                () -> GapGameTests::theFrontOneOfTwoThatBackOutOfALaneWaitsForTheOneBehindItAndDoesNotTurnInTheLane);
```
New since the joint tree of group 5, for `GameTestInit`:
```java
        TEST_FUNCTIONS.register("bothherdscomethroughwhenoneisheldinthegapfor450ticks",
                () -> GapGameTests::bothHerdsComeThroughWhenOneIsHeldInTheGapFor450Ticks);
        TEST_FUNCTIONS.register("amemberwiththeturnwaitswhenanotheronestandsinthegapfor200ticks",
                () -> GapGameTests::aMemberWithTheTurnWaitsWhenAnotherOneStandsInTheGapFor200Ticks);
```
and for `ModGameTestProvider` (both keys also go into `SCALE_SCENE_ENVIRONMENTS`):
```java
            new TestEntry("bothherdscomethroughwhenoneisheldinthegapfor450ticks", HerdScenes.FIELD, 2600,
                    environment("bothherdscomethroughwhenoneisheldinthegapfor450ticks"), true, true, 0),
            new TestEntry("amemberwiththeturnwaitswhenanotheronestandsinthegapfor200ticks", HerdScenes.FIELD, 1400,
                    environment("amemberwiththeturnwaitswhenanotheronestandsinthegapfor200ticks"), true, true, 0),
```

**`ModGameTestProvider`** (the first six keys also go into `SCALE_SCENE_ENVIRONMENTS`: path budget 4, clock):
```java
            new TestEntry("twoherdsofsixtriceratopspassagaptwowideinoppositedirectionswithin1200ticksandneverbothinthegap", HerdScenes.FIELD, 1500,
                    environment("twoherdsofsixtriceratopspassagaptwowideinoppositedirectionswithin1200ticksandneverbothinthegap"), true, true, 0),
            new TestEntry("whenthefirstherdisheldinthegapfor200tickstheorderchanges", HerdScenes.FIELD, 2600,
                    environment("whenthefirstherdisheldinthegapfor200tickstheorderchanges"), true, true, 0),
            new TestEntry("atriceratopsherdgoesbeforeagallimimusherd", HerdScenes.FIELD, 1800,
                    environment("atriceratopsherdgoesbeforeagallimimusherd"), true, true, 0),
            new TestEntry("amemberofagrazingherdisnotheldbyaherdthatisgone", HerdScenes.FIELD, 900,
                    environment("amemberofagrazingherdisnotheldbyaherdthatisgone"), true, true, 0),
            new TestEntry("ananimalthatfightsdoesnotstopbeforethegapofanotherherd", HerdScenes.FIELD, 400,
                    environment("ananimalthatfightsdoesnotstopbeforethegapofanotherherd"), true, true, 0),
            new TestEntry("aleaderwhosewalktoaneedendswhileitwaitsgoesonwhenitsturncomes", HerdScenes.FIELD, 1400,
                    environment("aleaderwhosewalktoaneedendswhileitwaitsgoesonwhenitsturncomes"), true, true, 0),
            ownGrowthTest("thefrontoneoftwothatbackoutofalanewaitsfortheonebehinditanddoesnotturninthelane", 1500),
```

## Differences from the plan

1. `TurnGate` and `ReverseMove` are not in the file list of the task. The rule for two that back out lies there. An animal waits for a mate right behind it that backs out or turns on the spot, and that faces the same way. Two that back toward each other do not wait for each other, and each wait ends after 200 ticks.
2. "One lane": two animals of the leader's size cannot pass beside each other: the room of both sides together is under its width + 0.5. The rule of the trail (the tighter side alone) would call each walk along a wall a gap.
3. "3 blocks outside" counts from the chest. A Triceratops with its middle 3 blocks out has its chest 1 block before the opening, and nobody could come out. "6 blocks ahead" counts from the chest too.
4. Once a gap is found, all of its places to the end of the path are noted (up to about 35 places in one look, not 8), so the herd at the other end finds the same one. The name of a gap is its places, not only the narrowest block.
5. "No member passed for 200 ticks": a walk in the gap and a leader that comes nearer count as progress too. A Triceratops needs more than 200 ticks for a long gap.
6. The next herd waits until the last animal of the first one is out and past it, also after the order changed. An animal that has made no step for 100 ticks (`LEAVE_TICKS`) holds nobody any more. While somebody comes out, a leader stands where it is, 3 to 6 blocks before the gap; else it comes up to 3 blocks.
7. A herd keeps its turn while members within 16 blocks before the gap still come behind their leader. One that is farther off loses it.
8. The rule holds every member that steers or walks on a path, also of a herd that grazes or rests. Of the leaders it holds only one on a journey. It holds no animal in a fight.
9. A walk to food or water that ended while the leader stood is given back to it when its turn comes.
10. A member reads the map up to 3 + 6 times per tick near a gap, not once.
11. With three herds the turn goes, after the 200 ticks, to the herd that has waited longest, not to the heaviest.
12. New: the herd that waits steps off the line on which the other one comes out (from the gap to the goal of that herd), up to 20 blocks before the gap. Only a member on that line steps aside, and one beside it only makes room for such a mate. Reason: a Triceratops steps aside about 1 block per ask and answers once in 60 ticks, so the first leader would stand in the exit until its 200 ticks are over. A leader that keeps its walk to food or water steps aside too, once in 60 ticks, because a path ends each other side step. It cannot stand still in another animal's way for a wall, a drop or deep water: there it stays.
13. A young in the gap counts as an animal of its herd (ruling of the controller). A young is not held before a gap itself: it follows its adult.
14. The leader does not slow down for stragglers when a gap is right ahead or while it is in it, also when no other herd is near. In a long corridor or a narrow forest it never slows down, about 4 blocks per journey. The corridor and forest scenes of Task 19 have to run on this code.

## Values that are a guess (all in `GapTurns` but the last two)

| Value | Name | What it does |
| --- | --- | --- |
| 6 / 3 blocks, 5 / 200 / 200 ticks | `LOOK_BLOCKS`, `WAIT_BLOCKS`, `LOOK_TICKS`, `PATIENCE_TICKS`, `IDLE_TICKS` | start values of the plan |
| 16 blocks | `COMING_BLOCKS` | see 7 |
| 20 blocks | `LANE_BLOCKS` | the lane of the waiting herd is this long |
| 100 ticks | `LEAVE_TICKS` | see 6: longer than a step aside (up to 60 ticks), shorter than a turn |
| 100 ticks | `NEW_PATH_TICKS` | a leader that was let go keeps its turn for so long without a path; while its search for a leg is open there is no limit |
| 300 ticks | `WAY_OUT_TICKS` | for so long after a herd got the turn its 200 ticks do not run while the last one of the other herd is still on its way out |
| hip + half width of the other + 1.0 + 0.5 blocks | in `laneBefore` | how far beside the middle of the lane an animal stands: 3.6 for two Triceratops, because one that has stepped aside looks away from the lane |
| 0.5 blocks | `NEARER_BLOCKS` | a leader that came this much nearer gets on |
| 0.5 blocks | `ReverseMove.MATE_BLOCKS` | a mate this near behind holds the way back |
| 200 / 40 ticks | `TurnGate.MATE_WAIT_TICKS`, `MATE_PAUSE_TICKS` | the longest wait for that mate, and the pause between two walks that does not end it |

## Costs

| Work | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| Leader on a journey, once per 5 ticks: places of the path measured, open ground | 8, each 4 stand tests at most, cached for 20 ticks | the same | the same | the same | constant per leader |
| The same in a narrow place | up to 35 places, 2 to 4 stand tests each | the same | the same | the same | constant per leader |
| Member, per tick, no gap in use in the level | one map read | one | one | one | constant |
| Member, per tick, a gap in use somewhere | 3 + up to 6 map reads | the same | the same | the same | constant |
| A look at the turn, at most one per leader before the gap and 5 ticks: places compared with the trail (24 segments each) | 12 | 20 | 50 | 100 | linear in the herds at this gap |
| The lane of a waiting herd, once per 5 ticks: pairs compared | about 60 | about 100 | about 450 | about 450 | the members within 20 blocks before the gap, squared; about 30 fit there |

## The first game run (tree2, log fast/t23a): the cause per test

One fault explains the three tests of the rule: **no leader saw the gap.** `PathFollow` sends an animal straight to the farthest place of its path (the straight way of Task 13), so the next place of the path lay beyond the gap, and `GapTurns` looked only from the next place on. The gap was found when a leader came to a place of its path in it. Tree3 begins at the place of the path that is nearest to the animal.

The tables count from the start of the test (the journeys start at tick 5). T = through, I = in the gap, B = before it.

**twoHerdsOfSixTriceratops...** (all of W came through, and one of E)

| Tick | W: T / I / B | E: T / I / B | Turn | Who stands, and why |
| --- | --- | --- | --- | --- |
| 120 | 0 / 0 / 6 | 0 / 0 / 6 | nobody, the gap is not known | both leaders walk to the gap |
| 180 to 270 | 0 / 0 / 6 | 0 / 0 / 6 | nobody | the two leaders stand face to face, 4.2 blocks from the exit: guard, an animal ahead |
| 270 | 0 / 1 / 5 | 0 / 0 / 6 | W (its leader is in) | E steps off the way and stands 1.3 blocks from the wall, not 5 |
| 480 | 1 / 0 / 5 | 0 / 0 / 6 | W | |
| 600 | 2 / 1 / 3 | 0 / 0 / 6 | W | W1 stands at the exit for 60 ticks beside the leader of E |
| 780 | 3 / 1 / 2 | 0 / 0 / 6 | W | |
| 1020 | 6 / 0 / 0 | 0 / 0 / 6 | W, then E at 1040 | |
| 1260 | 6 / 0 / 0 | 1 / 0 / 5 | E | |

The best possible time, with no stop (0.045 blocks per tick at the pace of a leader, 0.1 to catch up; an animal is through 1.4 blocks behind the wall):

| Part | Ticks |
| --- | --- |
| The first leader, 11.9 blocks to its place behind the gap, and 15 to gather speed | 280 |
| Its herd: the last slot is 11.8 blocks behind the leader and 2 behind the exit, 13.8 blocks at the leader's pace. In file at the catch-up pace: 5 x 4.45 blocks = 225, so the slots are the limit | 305 |
| The second leader from the line, 9.4 blocks, its new leg and 15 to gather speed | 225 |
| Its herd | 305 |
| **All** | **1,115** |

With the file rule of tree L (17 to 24 ticks per Gallimimus where 14 are possible, so 1.2 to 1.7 times) a Triceratops takes 54 to 76 ticks and a herd 270 to 380: 1,115 to 1,265 in all. So 1,200 ticks can be reached, with 85 ticks to spare at best. The test is not changed.

**aTriceratopsHerdGoesBeforeAGallimimusHerd**

| Tick | Triceratops: T / I / B | Gallimimus: T / I / B | Turn | Who stands, and why |
| --- | --- | --- | --- | --- |
| 80 | 0 / 0 / 4 | 0 / 1 / 3 | nobody, the gap is not known | the faster leader walks in |
| 120 to 200 | 0 / 0 / 4 | 0 / 1 / 3 | nobody | both leaders stand face to face at the mouth: guard, an animal ahead |
| 200 to 400 | 0 / 0 / 4 | 0 / 1 / 3 | Triceratops (its chest is in the mouth) | the same, for the 200 ticks |
| 405 to 583 | 0 / 0 / 4 | 0 / 2 / 2 | Gallimimus | the Triceratops makes way; the first Gallimimus comes through |

Best possible time: 280 + 200 (last slot of four) for the Triceratops, 95 + 85 for the Gallimimus after that: 660 of 1,800.

**aLeaderWhoseWalkToANeedEndsWhileItWaits...**: the same picture. The Gallimimus leader is in the gap at tick 100, the leader of the Triceratops stands before it (guard, an animal ahead) until its journey ends with no progress at 480. Best possible time: 480 for the Triceratops and 95 for the leader: 575 of 1,400.

The other two were faults of the scenes: the hunter had no way within 200 places of its search (its goal is nearer now), and two herds of four became one (the test gives a herd room for four). The followers of all scenes now start at their own slots: before, the order in a row hung on random ids, and two of six crossed over first.

## The second game run (tree3, log fast/t23b): 6 of 7 pass, twoHerdsOfSix... needs more time

The other six tests are green. The turn works: E stands from tick 80 on, 3 blocks before the gap (chest) and 3.8 beside the way, W comes through alone, then E goes.

| What | Tick in the run | Best possible |
| --- | --- | --- |
| The leader of W has its chest in the gap | 190 | 145 |
| The leader of W is through | 360 | 280 |
| W: 2nd, 3rd, 4th, 5th, 6th through | 555, 655, 727, 845, 920 | the last at 585 |
| The turn changes | 980 | 585 |
| The leader of E has its chest in the gap | 1,200 | 720 |
| The leader of E is through | 1,318 | 810 |
| E: 2nd through | 1,465 | |
| E: the last through | not seen; 1,318 + 560 as in W = about 1,880 | 1,115 |

| Pause | Ticks lost | Who is held, and by which rule | Can it go? |
| --- | --- | --- | --- |
| Leader of W, 155 to 350 | 80 | its wait for stragglers: it walks 0.028 in place of 0.045 blocks per tick, in the gap too | yes: no wait for stragglers right before and in a gap (`HerdLeading`) |
| W2, 300 to 372, at 2 blocks before the opening | 75 | its slot: it is the 2nd in the order, and the 1st is still behind it (W1 waits in the file for three mates that are nearer). They are 10 blocks apart, and they change places only within 8.9 | no: order and file rule (Task 19) |
| Between W2, W3 | 100 | slot at the pace of the leader: 4.45 blocks at 0.045 | no |
| W4, 755 to 805, in the gap | 40 | a mate ahead: W1 and W3 turn to their lanes right behind the exit (hard minimum) | no |
| W5 through to the change of the turn, 920 to 980 | 60 | my rule: a member counts as through 2.4 blocks behind the wall, and W5 walked to its lane at 1.6 | yes: 1.4 blocks |
| Leader of E, 1,040 to 1,205 | 110 | its wait for stragglers, as for W | yes |
| Followers of E, from 980 | about 100 to 200 | the step aside pushed two of them to 8 and 11 blocks beside the way: it counts the spacing of animals in a line, also from row to row | yes: only one that stands beside the stepping mate makes room |

## The third game run (tree4, log fast/t23c): 6 of 7 pass, the scene of six measured three times

| Copy | All twelve through after | The first herd: leader to last | The turn changes | The second herd: leader to last |
| --- | --- | --- | --- | --- |
| 1 | 1,859 | 253 to 938 | 960 | 1,244 to 1,849 |
| 2 | 1,789 | 253 to 825 | 840 | 1,111 to 1,778 |
| 3 | 1,862 | 253 to 845 | 880 | 1,133 to 1,851 |

The ticks are those in which the middle of an animal passes the exit, from a log line each 20 ticks. The three copies are not independent: the first herd of copies 2 and 3 does the same until tick 780. The failure text of this tree ("not all are through after 1200 ticks", on tick 2902) comes from the time limit that was raised for the measurement; in all three copies all twelve were through at the tick in the table, and the check "never both in the gap", which runs in each tick, did not fail.

My estimates before this run (1,430 to 1,530, and 1,800 as a new number) were too low.

### Where 640 ticks per herd go, by reading the log only

A Triceratops needs 44.5 ticks per place in the file (4.45 blocks at 0.1), so five followers need 222. The mean of the six herds is 640:

| Part | Mean per herd | From to | Rule |
| --- | --- | --- | --- |
| The file itself | 222 | | step in the file, catch-up pace |
| The next one is too far away when the one before it is out | 120 | 51 to 162 | the order: the 1st in it is not the one nearest to the gap |
| The first follower walks at the pace of its leader | 105 | 62 to 133 | its slot is 4.45 blocks behind a leader that walks 0.045 |
| A mate right behind the exit is slow or turns to its lane | 128 | 12 to 308 | lanes open 2 blocks behind the exit; hard minimum |
| Not explained | 64 | 4 to 138 | |

How I split it: a loss counts for a mate when one is less than 6.5 blocks ahead and 3 beside, and slower than 0.08. This rule is mine, so the parts are rough. A Gallimimus in Task 19's scene loses less because that number is the steady flow in the middle of 35 animals; here the start is a large part: the first follower alone takes 204 ticks, each other one 109 (2.4 times the least).

### What one change could give (upper limits, calculated and not measured)

| Change | At most, both herds | Then |
| --- | --- | --- |
| The leader of the herd with the turn walks through the gap at the catch-up pace (0.1). One line in `HerdLeading` | 435: 115 and 110 for the two leaders, 210 for the two first followers | about 1,400 |
| A lane opens only one body length behind the exit (`TravelOrder`) | 256 | about 1,580 |
| Before a gap the nearest one goes first (`TravelFollow`, `TravelOrder`) | 240 | about 1,600 |

The first row was tried, see "The hurry patch" below.

From the mean of 1,837 to 1,200 are 637 ticks. That is two thirds of what all three changes give at most, so no single one is enough.

### Correction

I wrote that the wait for stragglers is gone. That is true for the first herd only. When the last one of the first herd is out, nobody waits any more, and the leader of the second herd walks slowly for its stragglers again as soon as it is out of the gap: 0.028 in place of 0.045 for 160 to 240 ticks, 60 to 78 ticks of way. This is the general rule of the lead (ruling 3a) and no other herd waits then, so I left it.

## After the re-review of tree4

- `GapTurns.holdsSteering` tests first whether the member is in the gap: it is never stopped there. No game run since; the unit tests pass.
- The leader does not slow down in a gap: see difference 14.
- Known limit: when two or more large herds pass before a straggler, its leader walks on meanwhile. The trail holds 128 blocks (about 2,800 ticks for a Triceratops, 1,450 for a Gallimimus). After that the straggler has no place on the trail and follows the catch-up rules of Task 19.
- Known limits from the review: in a wall 1 thick a last one that stands beside the gap can count as through, and a leader faster than 0.4 blocks per tick can cross it between two looks.

## Broken copies

| Copy | What is broken | Red |
| --- | --- | --- |
| tree3B1 | a refused member does not settle the gap | whenTheFirstHerdIsHeld..., aMemberOfAGrazingHerd... |
| tree3B2 | a leader passes the line without the turn; no wait for a mate that backs out | aTriceratopsHerdGoesBefore..., theFrontOneOfTwo... |
| tree3B3 | a fighting animal is held; no walk is given back; no change after 200 ticks | anAnimalThatFights..., aLeaderWhoseWalkToANeed..., whenTheFirstHerdIsHeld... |
| tree4B4 | nobody waits | twoHerdsOfSix... (three copies), aTriceratopsHerdGoesBefore... |
| tree4B5 | the waiting herd does not step aside | twoHerdsOfSix... (three copies) |

The last set, with three copies of each scene (the log is in fast/, the reason in the text of the test or in the log):

| Copy | What is broken | Red |
| --- | --- | --- |
| tree14P (t23bP) | the order changes after 195 ticks | whenTheFirstHerdIsHeld... 3 of 3, "after 196 ticks" |
| tree14B (t23bB) | a member does not settle the turn | aMemberOfAGrazingHerd... 3 of 3, "the member still waits" |
| tree14C (t23bC) | the chest counts as in the gap | bothHerdsComeThrough... 3 of 3, "not all are through" |
| tree14F (t23bF) | the 200 ticks run while the way out is taken | whenTheFirstHerdIsHeld... 3 of 3 |
| tree15E (t23cE) | a member does not look in its own turn | aMemberWithTheTurnWaits... 3 of 3, "the mate does not wait" |
| tree15G (t23cG) | a passed place of the path counts as ahead | whenTheFirstHerdIsHeld... 1 of 3; the unit test holds the rule |
| tree14D | a leader that was let go asks no more | no finished run that I know of; tree12, which has this fault, was red in both scenes, 3 of 3 (t23z1) |

## How it goes into the worktree

`/tmp/claude-0/s/710832795560/scratchpad/t23/port.sh <worktree>` writes 8 files or none: `GapTurns`, `GapTurnsTest`, `GapGameTests` (new), and by a three-way merge my lines in `HerdLeading`, `HerdSteering`, `TurnGate`, `ReverseMove`, `ReverseMoveTest`. A conflict stops it. It cannot see a change that merges but does not compile, so compile after it. A second start writes nothing.

## The step aside: tree4 beside tree4B5

| Copy | With it: all through after | Without it |
| --- | --- | --- |
| 1 | 1,859 | not within 2,400; the first herd is out at 1,500, the last of the second at 2,460 |
| 2 | 1,789 | not within 2,400; the order changes after 200 ticks, 2 of the first herd and 4 of the second come through |
| 3 | 1,862 | not within 2,400; the first herd is out at 1,780, nobody of the second comes through |

## The hurry patch: tried and dropped

A leader with the turn walked at 0.1 from 6 blocks before the gap to 6 blocks behind it, where herds took turns. Log: fast/t23H.

| | Copy 1 | Copy 2 | Copy 3 |
| --- | --- | --- | --- |
| Without it | 1,859 | 1,789 | 1,862 |
| With it | 1,679 | 1,486 | 1,931 |

The first herd was faster (its last one out at 660 to 680 in place of 825 to 938), the second was not. Two other tests turned red:

- `aLeaderWhoseWalkToANeed...`: the leader of the first herd stood 4.3 blocks behind the gap from tick 180 on, and its journey ended there at about 420. Without the patch it walks on. I did not look for the reason.
- `whenTheFirstHerdIsHeld...`: the next follower came up behind the held one 35 ticks after the hold began. Its chest was in the gap, so this counted as progress, and the 200 ticks began again; the test lets the held one go after 215.

Neither comes from the change in `holdsSteering`. By reading, that change acts only on a member in the gap whose own leader waits, and in both logs (a line each 20 ticks) no herd was in that state.

The second case showed that `whenTheFirstHerdIsHeld...` had only a few ticks of room, so it has a new form (asked by the controller). All followers of the first herd are held, not only the one in the gap, so nobody gets on; they are free when the order has changed, and not after a fixed 215 ticks. The test now also checks that the change comes 200 to 220 ticks after the hold: before it could come at any time up to 215. The broken copy tree6P waits 240 ticks and is red.

## The package cycle

The `ArchitectureTest` on the merged copy found that `GapGameTests` named `entity.dinosaur.animation` (it cancelled the call of the leader). The leaders call now as in the game, and the scenes wait until they have set off. In `aTriceratopsHerdGoesBefore...` the Gallimimus calls 8 ticks earlier, because its call is longer (53 and 45 ticks), and the test checks that it does not set off after the other one. The 1,200 ticks count from the set-off, as before.

## The scene of six on the newest code (tree5, log fast/t23t5)

| Run | All twelve through after | The first herd out | The second leader through |
| --- | --- | --- | --- |
| tree4, three copies | 1,859, 1,789, 1,862 | 825 to 938 | 1,111 to 1,244 |
| tree5, three copies | 1,772, 1,790, 1,995 | 895 to 915 | 1,155 |

The ticks of tree5 in the two right columns are less the 45 of the call and to about 20 ticks. The six numbers go from 1,772 to 1,995 (89 to 100 seconds), mean 1,845. The slowest one came with the second set of three, so the range can still grow. 2,200 would be 10 % above it, 2,400 would be 20 %. In no tick of the six runs were both herds in the gap.

## aMemberOfAGrazingHerd...: red once in four runs

On treeM (log fast/t23M) the test ran into its time limit of 900 ticks. That run has no log lines; its text says that it was in the fixed wait of 300 ticks after the first herd was removed, so the removal came after tick 602. Three runs of the same code with log lines were green (fast/t23gr1 to 3).

| Run | Leader of the first herd in the gap | The member then | The member at the gap, first herd removed |
| --- | --- | --- | --- |
| t23c | 140 | walks to the gap | 220 |
| t23b | 140 | goes on with its grazing walk (0.03 per tick) until 290 | 360 |
| t23gr1 | 180 | walks to the gap | 260 |
| t23gr2 | 180 | is on a grazing walk away from the gap, 24.7 blocks before the exit | 380 |
| t23gr3 | 180 | walks to the gap | 240 |

In two of the five runs the member was on its own grazing walk when the scene wanted it to go. I first took that for the whole cause, and `patch23.sh` ends that walk. It was not the whole cause: run 1 of tree7 (fast/t23v1) was red again, and its log shows this:

| Tick | The member (E1) | Its own leader (E0) |
| --- | --- | --- |
| 200 to 230 | sets off for the gap, from behind its leader | grazes, stands 5.8 blocks before the wall |
| 240 to 500 | stands 2.9 blocks behind its leader, with its path kept | stands |
| 500 to 600 | stands | steps 2.5 blocks aside, into the way of the member again |
| 640 to 880 | short steps and long stands | |
| 902 | 14.2 blocks before the exit | |

It never came near the gap, and the gap rule did not touch it. By reading, two rules of Task 18 meet: a follower never asks its own leader to make way (`HerdSpacing.asksToMakeWay`; it "goes round or waits, or walks a fallback path"), and an animal on a path of its own (a walk to food or water) does not steer, so it cannot go round. `BodyGuard.holdPath` gives up only a fallback path. **In the game a member that wants to drink can stand 13 seconds and more behind its own leader that grazes.** That is open and not mine to change.

The scene does not depend on it any more (`patch23b.sh`): the member begins between its leader and the gap and stands there until its walk begins. The first herd is removed when the member stands at the gap because of that herd (`HerdLeading.waitsAtGap`), and no longer when it is 5.5 blocks from the wall. So the test also checks that it was held before. The limit stays at 900.

## whenTheFirstHerdIsHeld...: 199 ticks in the joint run

The rule counts from the last look that saw a step; the leader that waits looks each 5 ticks. A step between that look and the next one is not seen. So the order changes 200 ticks after that look, and that can be up to 4 ticks less than 200 after the real last step. In the joint run the hold began just after a look. The hold in the scene now begins in a tick with a look, so both count from the same moment; the bound of 200 stays (`patch23b.sh`).

## The deadlock (found with tree9 and tree10)

`whenTheFirstHerdIsHeld...` was red in 6 of these 9 runs (tree6 1 of 3, tree9 2 of 3, tree10 3 of 3), and each time two herds stood face to face until the end. The causes, and what tree15 does:

| Cause | Repair in `GapTurns` |
| --- | --- |
| The next herd was held only while an animal in the gap walked. One short stop let it in, and it stood in the way out | `Visit.countOut`: the last one on its way out holds the next herd until it is past, animal by animal; a stop ends that only after 100 ticks |
| The members that waited without their leader left no lane free | `refuses` keeps the lane too (`keepLane`) |
| A leader beside the way was farther than 3 blocks from the gap, so it did not wait and kept no lane | `Gap.stopsLeader`; it looks farther by the distance to where it stopped |
| One held in the gap for more than 250 ticks: the next leader came up until its chest was in the gap, and nothing held it or sent it aside then (review) | the middle of the animal counts, not its chest (`isIn`) |
| No lane was kept for a herd whose journey had ended (review) | then the lane goes straight out of the gap |
| With nobody's turn, members of both herds went in at once, one from each side (state table) | `refuses` settles the turn first |
| tree11 only: the leader that waited beside the way walked back into it after 100 ticks, before its turn (`whenTheFirst...` red 3 of 3) | one that waits does so until its turn (`hasToStand`) |
| tree12: the herd that got the turn lost it 15 to 42 ticks later, in all 5 copies with a held animal. Its leader was let go, but it had stepped aside: on its new path the gap was farther than the 6 blocks it looks, so nobody asked, and after 10 ticks the claim was gone (review, and the log t23z1) | a leader that was let go asks with its last distance, and looks farther, until it is in the gap (`Wait`) |
| tree13: that leader stopped asking 0.75 blocks before the normal look found the gap (log t23a1, two copies) | the same: no second distance any more |
| tree13 and before: the 200 ticks of the herd with the turn ran while it had to wait for the last one of the other herd. That one needed 180 ticks and more, and then the turn went back (log t23a1, two copies) | `Visit.waitsForWay`: the time does not run meanwhile, for at most 300 ticks |
| tree14 and before, for a herd that walks to the west: the leader that had just come out asked for the gap again, because the nearest place of its path was still the edge of the gap. So the gap forgot that it was through, its mates no longer counted as coming, and the turn went back (review, and the log t23b1, two copies) | `GapTurns.placeAhead` and `isPast`: a place that the animal has passed does not count. It holds for a member on a path too |
| A member that may enter did not look whose turn it is. With both leaders through, the turn stayed where it was for good (review, runs 3439 and 3527 of its table) | `Gap.memberComes`: it looks in its own turn too |
| An animal that had only its chest in the opening on its own side held the other herd for up to 100 ticks (review) | `Visit.hasComeOut`: not while its leader asks |

## The state table of `GapTurns`

A program puts two herds of 3 Triceratops into each state and lets the real `GapTurns` (tree14), `DinoGroup` and `LevelBodies` decide who waits, whose turn it is and who steps aside. The leader's rule is the real one too (`hasToStand`); only its path and how far it looks are a copy. The walking is the simple model of the reviewer at 0.045 blocks per tick, with three rules that were not in it at first: an animal that finds no room for its step aside tries the other side after 10 ticks, as `CrowdRelief` does; 4 blocks and more from the wall two animals can go round each other; and one that has stepped aside lies across (the reviewer's rule). So "blocked" means that the rules offer no way out in the model; it is no game result. Each cell has up to 96 runs: the turn of herd 1, of herd 2 or of nobody; all in line or beside the way; which herd is heavier; with and without the ask of Task 18; and nobody stops, or one in the gap stops for 60, 250 or 700 ticks. A leader that is let go has no path for 15 ticks.

5496 runs, 0 blocked, 0 with a lost turn; 5568 combinations cannot be (two bodies in each other, or both herds in the gap at the start). A number is the longest time until all are through, in ticks after the stop ended. All animals stood at the same time for 204 ticks at most.

A lost turn: a herd got the turn from the other one, and it went back although nobody of the herd had gone in, the way had been free for less than 195 ticks, and less than 395 ticks had passed.

| Herd 1 \ herd 2 | A | B | C | D | E | F | G | H | I | J | K | L |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| A: before, far | 1228 | 1176 | 1228 | 1174 | 1213 | 1246 | 1039 | 1043 | 1039 | 1089 | 1124 | 506 |
| B: at the line | 1174 | 1120 | 1163 | 1104 | 1160 | 1086 | 925 | 1051 | 1048 | 979 | 1014 | 452 |
| C: 5 blocks before, past nobody | 1228 | 1163 | 1206 | 1151 | 1211 | 1182 | 1021 | 1101 | 1099 | 1075 | 1110 | 484 |
| D: chest in the mouth | 1174 | 1102 | 1147 | 1107 |  |  |  | 994 |  |  | 992 | 374 |
| E: in the gap | 1219 | 1165 | 1212 |  |  |  |  | 933 |  |  |  | 351 |
| F: just out | 1246 | 1086 | 1182 |  |  | 834 |  | 834 |  | 732 |  | 351 |
| G: just out, one in the gap | 1039 | 925 | 1021 |  |  |  |  | 684 |  |  |  | 246 |
| H: through | 1044 | 1056 | 1098 | 988 | 932 | 834 | 684 | 806 | 819 | 727 | 881 | 351 |
| I: through, one in the gap | 1043 | 1055 | 1100 |  |  |  |  | 820 |  |  |  | 246 |
| J: through, one just out | 1089 | 979 | 1075 |  |  | 732 |  | 727 |  | 625 |  | 246 |
| K: through, one with its chest in | 1124 | 1014 | 1110 | 993 |  |  |  | 876 |  |  | 893 | 271 |
| L: all through | 506 | 452 | 484 | 374 | 351 | 351 | 246 | 351 | 246 | 246 | 271 |  |

| Rules | Pause without a path | Blocked | Lost turns |
| --- | --- | --- | --- |
| tree14 | 0, 15, 30 and 150 | 0 | 0 |
| tree14, all bodies lie along the way | 15 | 0 | 12 (those looked at after 383 ticks) |
| tree14, but it stops asking 0.75 blocks too early | 15 | 0 | 6 |
| tree13 | 15 | 0 | 225 |

The program did not show the lost turns before tree14, because it did not count them. It cannot show the wiped exit: the path of the leader is only a copy in it. The reviewer's own program on the classes of tree13: 0 blocked with a pause of 0, 15 and 30; without the repair in `memberComes` its runs 3439 and 3527 block.

The reviewer's 51 cases on tree14: 47 end without a pause, 48 with 15 ticks.

## Limits

- **A ring of four on open ground (1 of 27 runs of the six):** in fast/t23c1/log2 four animals stand from about tick 1,160 to the end at 2,900: W1 at 71.8 49.5, W2 at 72.9 55.4, E2 at 71.2 53.2 and E4 at 75.7 52.5, so 14 to 19 blocks behind the gap. The turn is right, and `GapTurns` holds none of them. Each one's chest is 1.8 to 1.9 blocks from the next, and nothing frees them. W2 had walked into the waiting herd on the way to its place beside the middle, because the lane is 3.6 blocks wide on each side and the rows of the herd that comes out reach 4.45. The ring goes to a new rule of Task 18 (in a closed circle of holds one goes back a block). A wider lane was tried and is worse, see "The wide lane".
- **A path that turns by 45 degrees right at the edge of the gap:** `isPast` can still miss when the leader walks beside its path on the outer side (calculated in the review, not run). It costs a turn at most.
- **A slow way out:** the 200 ticks of the herd with the turn begin when the way out is free, or 300 ticks after it got the turn. So a turn without a step ends after 500 ticks at the latest. When the way comes free later than 300 ticks, less than 200 are left; then the turn can go back once more, the herd gets the next one, and nothing blocks. The number was 200 up to tree15. In t23b1 the leader of the green copy could go only about 280 ticks after the change, and it had about 45 ticks left when it made its first step.
- **A member that comes more than 200 ticks after the last look at the gap** finds no gap: only a leader finds one, and an unused gap is forgotten after `IDLE_TICKS`. It walks in without a turn.
- **Three herds at one gap, two on one side:** 1 of 6 cases stays blocked in the program without a pause, none with 15 ticks.
- **Three mates side by side before the opening**, one of them in the way out with no room on either side: 2 to 8 runs of the table blocked by this with the rules of tree13 when all bodies lie along the way. None with tree14.
- What ends these two in play, by reading and not shown by a run: Task 21 ends the journey of a leader that others have held for 600 ticks. Its herd then grazes where the leader stands, so it asks for no turn any more and its members go to their own places. That helps only when the held leader stands outside the gap. When only members are stuck and both leaders are through, that rule does nothing.
- **A gap 15 blocks long with a sleeper in it:** both herds are inside when it wakes up, and they stay face to face (3 of 3 cases). Task 21 ends the journey of a held leader after 600 ticks. By reading, that does not free the gap: the herd area is set where the leader stands, which is in the gap, and the herd grazes there.
- The grazing scene does not cover a member behind its own leader. That fault is open and with Task 18.

## The scenes for the faults of the reviews

- **The chest (tree14C):** `bothHerdsComeThroughWhenOneIsHeldInTheGapFor450Ticks`. The first form (a light herd first, one held for 300 ticks) did not catch the fault: tree11C was green 3 of 3 (fast/t23yC). By its log the mates walked past the held Gallimimus in the gap 2 wide, so the order did not change before the hold was over. Now both herds are Triceratops, the second one goes first (lower entity ids), the held one stands in the near end of the gap, and for 450 ticks. The test checks that the other leader stands less than 2 blocks from the opening, so with its chest in it, before the held one walks again. The mates of that leader stand still for that time, so none of them can send it aside.
- **The leader that was let go (tree14D):** the same scene and `whenTheFirstHerdIsHeld...`. Both were red on tree12, which has this fault.
- **The time that ran while the herd waited (tree14F):** `whenTheFirstHerdIsHeld...`, red 3 of 3 (fast/t23bF). By the log each time for this reason: the turn goes back exactly 200 ticks after the change, before anybody of the second herd has gone in.
- **The exit that was wiped (tree15G):** the same scene, red 2 of 3 on tree14, which has this fault, and red 1 of 3 on tree15G (fast/t23cG). By the log the exit was wiped in all three copies of tree15G; the turn goes back only when no mate is near the gap in that moment. So the scene shows this fault by chance, and the unit test of `isPast` holds the rule.
- **The turn that stays for good (tree15E):** `aMemberWithTheTurnWaitsWhenAnotherOneStandsInTheGapFor200Ticks`. The leader is through, its one mate has the turn and a walk of its own, and one of a grazing herd stands in the gap. After 200 ticks or more the mate has to be refused. The first form of this scene measured how far the mates stood beside the way. They come to rest there by themselves, so it proved nothing (review). The second form was red 3 of 3 on tree14: the mate came more than 200 ticks after its leader, and by then the gap was forgotten. Now the mate is held 6 blocks before the gap until the leader is through.
- On tree13C the 450-tick scene was red once for its own reason, red once because the other leader did not come up to the gap, and green once. The mates of the second leader now stand until the held one is through.
- Unit tests: `aMemberLooksWhoseTurnItIsAlsoWhenItsOwnHerdHasIt`, `whoStepsBackFromTheOpeningDoesNotComeOutWhileItsLeaderAsks`, `theTimeOfAHerdBeginsWhenTheWayOutIsFreeOrAfterThreeHundredTicks` and `theEdgeOfTheGapIsNotAheadOfALeaderThatHasComeOut`. They hold the rules in `Gap` and `Visit`, not the call in `refuses`; that one needs the scene.

## One of the six took 2,139 ticks (tree13)

The turn changed once, at 900, as it should. From 1,680 to 1,880 E3 and E5, both of the herd with the turn, stood side by side at the opening and neither went in. That is a jam of two mates, not a rule of the turn, and `GapTurns` does not see it. 
What also costs time, seen in t23a1: the last one of the first herd goes to its place beside the way as soon as it is out, about 2 blocks off the middle, and there it meets the leader that waits 3.7 blocks beside the way. It stood there for up to 100 ticks. A wider lane was tried, see below.

## The wide lane: tried and dropped (tree16)

The lane was as wide as the rows of the herd that comes out: 4.45 blocks more on each side for six Triceratops, 2.2 more for four. Two runs, three copies of each scene (fast/t23d1, t23d2):

| | tree15b (t23c2) | tree16 |
| --- | --- | --- |
| Two herds of six, all through after | 1,808, 1,814, 1,848 | 1,950, 1,901, 1,907, 1,866, 1,947, 2,115 |
| bothHerdsComeThrough... | 3 of 3 | 4 of 6, "not all are through" |
| The other three scenes | 3 of 3 | 6 of 6 |

The waiting leader walks farther aside and needs longer to come back: the first one of the second herd is in the gap at 1,200 to 1,240 in place of 1,120 to 1,180. I did not look for the cause of the two red copies of the 450-tick scene.

## For the plan (I change no plan file)

- Task 23: two rules that the plan does not have. The 200 ticks do not run while the way out is taken, for at most 300 ticks. The waiting herd leaves a lane free for the one that comes out.
- The 1,200 ticks for two herds of six: the lead's number is open. Measured 1,772 to 2,139; my proposal is 2,400.
- The ring of four on open ground (1 of 27 runs of the six) and a member behind its own grazing leader: Task 18.
- The corridor and forest scenes of Task 19 have to run on this code (difference 14).
