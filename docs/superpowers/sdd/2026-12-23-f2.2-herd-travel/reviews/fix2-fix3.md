# F2.2: review of fix2.patch and fix3.patch, judged in g6x

Paths: `S` = `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social`, `E` = `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur`. Line numbers are those of `g6x` at 15:15.

**Verdict: no MUST FIX. 2 SHOULD, 9 NOTE.** Ten of the eleven findings are cured at the root in the code. L2 is cured for blocks and leaves only in part, and not for the step height (SHOULD 2). I found no clash between the two patches.

All of this comes from reading. I ran no game, no Gradle and no unit test.

## Per finding

| # | Cured? | Does the test fail without the cure, for its own reason? |
| --- | --- | --- |
| S1 | Yes for journeys, strolls and urgent trips. The search, a path in use and the trail mark all have the limit | Unit tests: yes, by reading. The three GameTests and their broken copies had no result yet |
| S2 | Yes. `watch` uses `PresetCommand.dinosaurOf` | By reading yes. No result yet |
| S3 | Yes. The generated file in `g6x` is required too (seen at 15:17, after a rebuild) | - |
| L1 | Yes, and only for the route command | By reading yes. No result yet |
| L2 | In part, see SHOULD 2 | The test proves "stale and measured again". It changes no rule, so it cannot see SHOULD 2 |
| B1 | Yes | Yes. `fix3badB1` was red with "it sleeps with the walk target of its way to the rest" |
| B2 | Yes, with SHOULD 1 as a side effect | Yes. `fix3badB2` was red with "it lies down on the journey" and "it walks to the water", both at tick 4 |
| B3 | Yes, both halves | The number 12: yes. `isInPen` has no test |
| B4 | Yes. `arrive` calls `legSearch().leave`, which does not forget `PathAsk.walk`, so `dropEndedWalk` still knows the target | No test |
| B5 | Yes | By reading yes |
| B6 | Yes | By reading yes |

## SHOULD

### 1. A young that lost its herd keeps the journey rules for as long as that herd stands frozen in unloaded land

- Where: `S/HerdNeeds.java:259` (`herdOf`) and 264 (`isOnJourney`). New with fix3.
- Story:
  1. A calf falls below 20 % stamina on a roaming journey and lies down. The herd walks on (the known open question).
  2. The player stays with the calf. A journey is 156 to 314 blocks long, so the herd can walk out of the land that ticks. Nobody ticks the leader there, and the journey stays in TRAVEL.
  3. The bond stays: `HerdYoung.meet` (152) keeps an adult or young that is not loaded, and an unload does not call `GroupManager.leave`.
  4. So the calf counts as "on a journey" until the player goes after the herd or the calf meets another adult. It does not sleep in its sleep window, it drinks and eats only below 25 %, and it rests only below 20 % stamina.
- What a player sees: a lone calf that stands awake all night beside water it does not drink. It does not starve, because below 25 % it may go. Before fix3 it slept and drank as any lone animal.
- The same holds, for a shorter time, while the herd still walks far away in loaded land.
- Smallest cure: a young has the herd's rules only while it can follow. In `herdOf`, for a young, take `HerdYoung.herdOf(animal)` only when `HerdYoung.adultOf(animal)` is not null and `CalfFollow.isInReach(animal, adult)` (`S/CalfFollow.java:272`, now private) is true. Beyond those 16 blocks `CalfFollow` does not start, so the rules keep it for nothing. B2 stays cured: there the calf is in reach.

### 2. After a reload the pen can be measured with the old step height, and then nobody measures it again

- Where: `S/RoomRecords.java:486` (`followRules`) and 441 (`groundChanged`), `S/RoomFills.java:202` (the fill takes `body.maxUpStep()`), `E/GrowthPass.java:135`.
- Story:
  1. `/reload` brings another `adult_step_height_blocks`. An animal writes its new step only in its next growth pass, and that comes every 8 ticks (`GrowthCurve.PASS_TICKS`).
  2. At the end of the first level tick `followRules` marks the record stale. Its last measure is usually older than 200 ticks, so the new one may begin at once, and `fills.tick` begins it in the same call.
  3. In 7 of 8 cases the measuring animal still has the old step. The fill keeps that step to its end. The record then reads fresh, and the count is not compared again.
- What happens: with one or a few herds, the usual case, L2 is as it was before: the pen keeps its old "closed" or "open". Later jobs in the queue are right, because they begin later.
- The filter for leaves has a cache too (`BlockFilter.OfAnimal.now`), but it takes new species data at once.
- Smallest cure: let the measure after a reload wait for one growth pass. In `followRules`, queue with a time of at least `now + GrowthCurve.PASS_TICKS` (a parameter of `groundChanged`, or `Math.max` there). Test: change the step of the species, call `changed()`, and ask that the new result has the new step.

## NOTE

1. **Memory of 12 records** (`S/RoomRecords.java:47`). "Memory only" is right, but it is not small. A record of open ground holds 16,384 cells: about 0.13 MB for the list and 0.26 MB for the set, so about 0.4 MB, more with deep water. That is about 5 MB per herd at the limit, against 1.7 MB. A roaming herd gets there, because it leaves records of old ground behind it. Only loaded herds count. The time cost is small: at most 12 short tests per question. Cure if wanted: in `look`, drop a record that nobody read for 1,200 ticks.
2. **A young or member that is cut off by a fence still lowers the limits** (`S/HerdLeading.java:631`). A Brachiosaurus young shut in a pen of its own keeps the herd outside at 1-block steps until it has grown or takes another adult. The jump limit had the same rule before. Cure: skip animals for which `RoomRecords.isCutOff` is true.
3. **A herd with a young in a hollow with a 2-block rim and no ramp** makes no roaming journey out of it until the young steps 2 blocks (growth 0.80). It tries once per normal interval, so there is no busy loop. An urgent trip leads out. The builder names this; it belongs in the hand-back under "Limits".
4. **After an urgent trip over a bank the guard ends with the journey**, by the plan's own rule for fences. The young then stays below, and the next roaming journey can leave it there. Not new, but it now also holds for banks.
5. **`Companion.isReadyToRest` does not run at every end of the rest walk**, as the report says. `E/ai/task/Rest.java:46` returns before it for a dehydrated or starving young, and it is not asked when `sleepsNow` turns false. The dead target can be left only if that happens in the tick of the arrival. A young with an adult gets free by `CalfFollow`.
6. **A young that sleeps does not wake when the leader gets up early** (thirst at zero in the window). `Rest` holds it until the window ends. It was so before fix3, and members have the same rule, but the herd waits only for members.
7. **`PathSearch.searchAside` Javadoc** says "no animal searches meanwhile". Vanilla still ticks an animal that a player rides while the game is frozen (`TickRateManager.isEntityFrozen`). It is harmless: that animal goes through the normal gate.
8. **`DebugToolGameTests`, about line 1118:** the new `watchTakesAPartOfTheBodyForItsAnimal` stands between the Javadoc of `withPresetScene` and that method. Move it up.
9. **`herdtravelsalongtrail` is required now.** Its old Javadoc said about one red in three runs. The ledger has 12 of 12 green with the turn rule, and 2 reds in `t18crowd_run` with changes that are out again. Run it many times on the final tree before the gate.

## The questions of the brief

- **Who computes HerdReach, and when:** `LeaderJourney.begin` for a roaming journey, then `HerdLeading.roam` once per 20 ticks. Each time it is built new from the loaded animals, so an old value cannot stay while the herd roams. While the herd pauses or crosses water it can be old, and the next look corrects it. An urgent trip does not read it.
- **A momentary step of 0:** `Dinosaur.maxUpStep` is 0 or lower only inside a move of the body (`BodyGuard.beginMove` and `endMove`, `SwimTravel.swim`). The leader's look does not run inside one, so a young that leans on a fence does not set the limit to 0.
- **A young on top of a bank, or in a pit:** the herd is not stuck. A way down has no limit, so a young on top can come down. For a young in a pit the herd can leave, or an adult goes down to it. Only a herd that stands in the pit with it is held (note 3).
- **A herd with no young:** no change when all members step equally high. With half-grown members (0.50 to 0.79) the limit is theirs. That is A9 for members and is wanted.
- **The lone parent:** right. The limit is set only when a young climbs less than the parent. The way back ends when no young is on the lower side. The cost is a few compares per tick, and a look at the young only at a high step.
- **Can a young starve:** no. Below 25 % it may leave, as a member may. **Never sleep:** only in SHOULD 1. The addition `sleepsWithLeader` is needed and right; without it a young would stand awake beside a leader that sleeps on a journey.
- **The gate while frozen:** `searchAside` is reached only with `isInspecting`, which only `inspect` sets, and only `DebugRouteCommand` calls `inspect`. The command needs the game master level. During `/tick step` the gate works as always.
- **`followRules`, thread:** right. The count is an `AtomicInteger`, and the records are touched only in the level tick.
- **`followRules`, a storm:** bounded. One runner per level with 1,024 cells per tick, and at most one new measure per record per 200 ticks. With many herds the last pens can wait for minutes by my estimate. Meanwhile the jump limit is 0 and journeys go to near places, so no herd jumps out. Each save of the server config file causes it, whatever value changed.
- **HerdReach against the need rules:** no clash. Both ask `HerdYoung` for the same young. `RoomRecords` has both changes in full.

## Not checked

- Fix2's GameTests and broken copies, and `fix3a` (the fixed tree), had no result when I looked (15:17). The places and time limits of the two Brachiosaurus scenes are guesses of the builder; I did not check them.
- I did not run the unit tests again. The red proofs of the unit tests are the builder's word and my reading.
- `g6x` was rebuilt while I read, so its generated files were gone for a moment. At 15:17 they were there again. The Java files of both patches were in it at 15:15.
- The behaviour of SmartBrainLib's walk is taken from final-B. Of vanilla I read only `TickRateManager`.
- Memory and time figures are calculated, not measured.
