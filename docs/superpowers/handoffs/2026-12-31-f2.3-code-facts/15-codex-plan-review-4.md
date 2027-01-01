# F2.3 — review of the third correction

**The plan needs another correction before dispatch.** I checked only the changes covered by [review 3](docs/superpowers/handoffs/2026-12-31-f2.3-code-facts/13-codex-plan-review-3.md) and [its rulings](docs/superpowers/handoffs/2026-12-31-f2.3-code-facts/14-rulings-on-review-3.md), including the final addendum.

All plan lines below refer to the [current F2.3 plan](docs/superpowers/plans/2026-12-31-f2.3-behaviour-model.md).

## 1. Findings, worst first

### 1. A4 reuses a method that already controls swimming

**Plan lines 321, 1377, 1384–1386, 1400, 1919. Finding 6.**

`Dinosaur.java:1646–1648` already declares exactly the proposed method.

```java
public boolean isClimbingOut() {
    return this.moveOperation() == MoveOperation.CLIMB_OUT;
}
```

Adding that declaration again fails compilation. Changing its meaning breaks existing callers.

- `SwimTravel.java:84–86` skips its water-mode update during the physical climb.
- `SwimEffort.java:145–149` suppresses the exhausted swimmer’s search for a bank during that operation.
- `SeekBank.java:175–177` suspends its work during the operation.

The proposed meaning includes swimming without a path after 20 ticks. That would suppress the bank search precisely when an exhausted swimmer may need it.

There is a second fault. The proposed guard compares the identical path object. `ClimbOutOfWater.java:106–109` already explains why it identifies its path by the goal. `PathReplan.java:365–390` can replace the path object while continuing toward the same ledge.

**Corrected text**

> Keep `Dinosaur.isClimbingOut()` and its existing meaning unchanged. Add `Dinosaur.climbOutPending()` for A4. It is true when the climb is due, during the physical climb, or while navigation continues the climb toward its recorded ledge, including a replan to that ledge. A genuine replacement walk ends that association. The hunt start, `IdleAct` and `Stroll` ask `climbOutPending()`. The delayed walker stop preserves a continuing climb.

Change the shared declaration and all A4 references together. Add a replan during the IDLE-to-HUNT test at line 1413.

The ruling to retain a climb across the activity change stands.

### 2. L2 explicitly requires a stop on a branch that exists in SmartBrainLib

**Plan lines 819, 835, 850. Finding 2.**

Line 835 describes two branches and requires `NEEDS_CONTEXT` if the jar contains another.

SmartBrainLib 2.0.3’s `SetWalkTargetToAttackTarget.start` has three outcomes. I checked its bytecode.

| Bytecode offsets | Actual behaviour |
|---|---|
| 10–14 | A null attack target returns without writing anything. |
| 15–42 | A visible target within `BehaviorUtils.isWithinAttackRange(animal, target, 1)` causes the walk memory to be erased. |
| 45–116 | The setter writes a look and a walk. |

The new ownership guard for the second branch is correct. The explicit stop condition would nevertheless halt L2.

**Corrected text**

> Read the target through `BrainUtil.getTargetOfEntity`. With no target, return without writing or erasing anything. With a target in sight and within `BehaviorUtils.isWithinAttackRange(animal, target, 1)`, erase only the attack walk’s own target. Otherwise call `super.start` and record each changed, nonempty memory. These are the three outcomes in SmartBrainLib 2.0.3.

The bite correction at lines 836 and 861 is sound. The superclass supplies the overridable start and stop methods, and retaining the superclass calls preserves the existing attack lifecycle.

### 3. L3 still mistakes the contents of walk memory for ownership of pending movement

**Plan lines 880–894, 907–909, 1030, 2297. Finding 1.**

The corrected rule handles a refreshed target that is still in memory when release runs. It does not cover a target erased earlier in the same tick.

A concrete sequence is possible.

1. Navigation requests a driven step before the brain runs, as line 881 establishes.
2. The water sensor discovers that the water disappeared. `NearestWaterSourceSensor.java:60` calls `WaterSpots.keepIfWater`, which clears the matching walk at `WaterSpots.java:40–45`.
3. The animal changes activity in that brain tick.
4. L3 finds no walk object to erase. Line 892 makes cancelling the pending movement conditional on that erasure.

Stopping navigation does not retract the step already requested. `DinoMoveControl.java:728–749` can still consume it.

The opposite assumption at line 893 also goes too far. Another object in memory proves that a writer replaced the memory. It does not establish that the replacement already supplied the pending movement.

**Corrected text**

> Release the departing walk’s outstanding movement even when its target was refreshed or already erased in this tick. Preserve the order, path request and drive of a replacement that has taken over. The absence of a walk memory is not proof that the old drive has ended. Test water disappearing in the same tick as the activity change, after navigation requested its step.

Keep the same-block replacement test at line 909. The ruling leaves the implementation free.

### 4. L5 can leave the look at vanished water behind

**Plan lines 840–842, 999, 1027–1028. Finding 3.**

The new `canStart` override is valid. SmartBrainLib calls it before the cooldown and required-memory checks, so moving the cleanup there resolves the earlier problem.

However, line 999 conditions the cleanup on the setter still owning the current walk target. The water sensor can already have erased that walk through `WaterSpots.keepIfWater`. It does not erase the corresponding `LOOK_TARGET`.

The setter can consequently retain its look while FEED continues for another source. The new test erases the source memory directly and misses the real sensor sequence.

**Corrected text**

> When the outstanding source disappears or becomes unusable, check the setter’s walk and look independently. Erase each value that the setter still owns, including an owned look whose walk the sensor has already erased. Preserve both values of another owner. Test water drying during a real sensor scan while FEED continues for another source.

The shut-feeder correction at lines 989, 1000 and 1029 is correct. `RoundMeal.canBegin` and `canGoOn` both call `isFoodThere`, so the new lid check reaches starting and continuing meals.

### 5. The Tyrannosaurus patrol test does not control whether its next legs stay on the road

**Plan lines 1327, 1338–1340, 1353–1355. Finding 9.**

A 48-block leg **can** be walked on that ring road. The specified test cannot rely on the random-position search choosing suitable legs.

Assuming the intended road is circular with a 400-block centreline, its radius is approximately 63.66 blocks.

| Straight leg between centreline points | Maximum inward displacement | Remaining room to the inner edge |
|---|---:|---:|
| 48 blocks | 4.70 blocks | 1.30 blocks |
| 36 blocks | 2.60 blocks | 3.40 blocks |
| 32 blocks | 2.04 blocks | 3.96 blocks |

The 48-block chord leaves little room for the scaled movement box, block rounding and steering. More importantly, a 48-block sample straight ahead along the tangent ends about **16 blocks outside** the centreline.

`DefaultRandomPos.getPosTowards` receives a forward direction. The plan supplies no road constraint on its sampled destinations. `YoungGuard` and the hatchling home check do not establish that the destination lies between the two fences. A fixed seed makes a failure repeatable.

Line 1327 also correctly gives roughly 43 weighted blocks for a typical search, so the test must allow a longer leg to use a partial path.

**Corrected text**

> In the ring-road patrol test, fix the animal’s size, neutral genes, initial heading and middle stroll wish. Steer the place samples of successive legs to positions on the road ahead, about 32 to 36 blocks apart along its centreline. Keep the real pathfinder, planner, leg handover and deadline. Check the duration, distance, speed and direction as specified. Exercise the 48-block maximum separately on open loaded ground and in the edge-of-land test.

The production maximum of 48 blocks can stay.

### 6. A8 omits the carcass retry clock and places a shared method under the wrong class

**Plan lines 318–324, 1594, 1597, 1611, 1636–1637. Finding 5.**

The new continuation check correctly accounts for elapsed look time before committing it in `tick`. The explicit `backOut.stop()` at line 1617 is also a valid way to cancel the waiting corner reversal.

Two parts remain.

- `EatCarcass.java:112–113,218–220,279` has both `walkEndTime` and `nextWalkTime`. Line 1611 moves the former alone. The 20-tick retry wait can expire during a 69- or 198-tick look.
- In Shared names, line 324 places `wayLookTicks()` under the `JD/Linger.java` heading introduced at line 322. A8 requires `Dinosaur.wayLookTicks()`. A builder following the shared declaration gets the wrong receiver.

**Corrected text**

> In `EatCarcass`, pause both `walkEndTime` and `nextWalkTime` by the elapsed WAY ticks. Test an outstanding retry with fewer ticks remaining than the look lasts. Put `public long wayLookTicks()` under `JD/Dinosaur.java` in Shared names, before the heading for `JD/Linger.java`.

### 7. A6’s last reading tick can fail the revised 100-look test

**Plan lines 1505–1506, 1514, 1529–1530. Finding 10.**

The new allocation mechanism works without a level-tick hook. A look starting this tick waits until the next tick, and the allocated shares are frozen before spending.

The remaining problem is the test’s demand for 40 or 41 **reads** whenever all 100 looks still have columns.

For example, a 970-column sector with 943 columns already read has 27 remaining. All 100 animals can still have work at the start of that tick. The production rule correctly limits this animal to 27 reads. The test also demands at least 40.

**Corrected text**

> While all 100 looks participate, each allocation is 40 or 41 columns. Each look reads exactly the lesser of its allocation and its unread column count. A finished look reads zero. All 100 sectors finish within 25 reading ticks, with no tick exceeding 4,096 reads.

The 512-column case is consistent with the available clip time.

### 8. Some corrected tests still count the wrong draws or looks

**Plan lines 1231, 1240–1241, 1267–1268, 1466, 1552, 1576, 1684. Finding 9.**

| Lines | Remaining problem | Corrected text |
|---|---|---|
| 1231, 1241 | The first ask draws the next check time. The no-reason test expects zero draws over its first 300 ticks. | Set the first check time beyond the observation before counting, or count only act-chance draws. |
| 1231, 1267 | A quiet 1,000-tick observation can include check looks and their new interval draws. | Set check times outside the observation or count only the three relaxed-act draws. |
| 1466 | Familiarity reduces visitor attention to zero. The independent periodic check look remains available. | Assert no further look **at that visitor**. Identify the reason and visitor rather than counting every look clip. |
| 1552, 1576 | The known-ground test sets four stands. A stand supplied by the test is explicitly excluded from arrival looks. | Complete four `Stroll` walks on known ground and steer their resulting stands to 300 ticks. Then apply the four share draws. |
| 1684 | The Gallimimus makes no wet-shake draw, but its first check interval can be 150 ticks in the 200-tick stand. | Count zero wet-shake draws and zero shake clips. Set its check time beyond the stand when the test requires no act of any kind. |

The revised A2 Rex stand, A4 Dilophosaurus and hunter counts, and the positive and negative wet-shake draws otherwise resolve the previous chance failures.

## 2. All 12 findings from review 3

A “Yes” means the correction meets the ruling, including the final addendum. A “No” includes a correction that is only partly complete.

| # | Review 3 finding | Right now? | Plan lines |
|---:|---|---|---|
| 1 | Release a walk whose target was set again | **No** | 880–894, 907–909, 1030, 2297 |
| 2 | OwnedAttackWalk and bite ownership | **No** | 819, 835–836, 850, 860–861 |
| 3 | Outstanding need walks and shut feeders | **No** | 989, 999–1000, 1027–1029 |
| 4 | Shorten a stand and apply its new mood once | **Yes** | 320–323, 1377, 1382, 1391–1395, 1401, 1416–1417, 1552–1553, 1580 |
| 5 | Cancel waiting BackOut and pause approach clocks | **No** | 318–324, 1606, 1611–1618, 1636–1640 |
| 6 | Retain a climb across activity changes, as ruled | **No** | 321, 1377, 1384–1386, 1413–1415 |
| 7 | Limit visitor acts during search, including the accepted claw tap | **Yes** | 1207–1221, 1243–1244, 1389, 1468, 1926, 2299 |
| 8 | Draw the check interval and reject chances of 1 | **Yes** | 33, 360, 401, 770, 1231, 1265–1268, 1473 |
| 9 | Remove chance-dependent acceptance tests | **No** | 75, 1241, 1267, 1312–1315, 1353–1355, 1466, 1576, 1684 |
| 10 | Fair shares without a level-tick hook | **No** | 1505–1506, 1529–1530 |
| 11 | Retry a refused plant scan in the first available tick | **Yes** | 996, 1007, 1025 |
| 12 | Offset zero, RISE position and migration of stock stroll tests | **Yes** | 77, 830, 1122, 1138, 1144, 1192, 1239, 1332–1333, 1346 |

## 3. Checks that passed

- **L7 offset zero.** `GameTestInit.onServerStarted:4667–4672` already follows this pattern. Both loaders register it. `ServerConfigTestEnvironment` supports integer settings and restores the previous value. The separate environment for the offset tests and T1 is consistent.
- **A4 and A7 mood changes.** `Linger.shorten` can be implemented against the existing `until` field. Applying the change in the first CORE behaviour avoids waiting for `Stroll` to be selected. The remembered stand mood prevents repeated halving, and A7 explicitly discards the superseded choices.
- **A1 check look.** The drawn interval implements ruling 14. The validation limits, greeting test and wet-shake configuration explanation at line 1823 agree.
- **A8 waiting reversal.** `BackOut.stop()` exists, leaves the body in place and is accessible from `AnimalWalk`. The new cancellation point is appropriate.
- **L5 plant retry.** The outstanding-scan exception to the five-tick refresh reaches the first tick with available budget.
- **The final addendum.** The hungry Velociraptor’s claw tap, arrival events restricted to completed strolls, and the GameTest server offset approach are all incorporated.

## 4. Verification report

I read the four supplied documents, checked the affected Java sources and shipped clip metadata, inspected SmartBrainLib 2.0.3 bytecode, and calculated the ring-road geometry. No files were edited or created. No Gradle or client was run.

The patrol assessment is geometric and source-based. Its runtime speed and braking thresholds remain unverified.

**May this plan be built? Yes after these corrections.**