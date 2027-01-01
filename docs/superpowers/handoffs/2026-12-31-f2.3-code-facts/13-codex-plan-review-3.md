# F2.3 final plan review

**The plan needs corrections before dispatch.** Of the 28 findings in review 2, 19 are resolved and 9 remain open in whole or in part. The new mood and chance rules also introduce acceptance tests that a correct implementation could fail.

I checked the plan against the lead’s answers, both earlier rulings, review 2, the current Java sources, SmartBrainLib 2.0.3 and the shipped animation files. All line numbers below refer to the [current F2.3 plan](docs/superpowers/plans/2026-12-31-f2.3-behaviour-model.md).

## 1. Findings, worst first

### 1. L3 can leave the previous activity driving the animal

**Lines 785–791, 829, 881–886, 1581–1583, 2225. Review 2 finding 2.**

The ledger keeps only the latest object written into a slot. L3 cancels movement only when the released walk target is the identical object held by `OrderProgress.owner()`.

That identity can already be lost before the activity changes.

- `SetWalkTargetToWaterSource.java:93–97` and `SetWalkTargetToFoodItem.java:84–90` can issue fresh walk targets for an existing destination.
- `ChaseWalk.java:118–129` need not replace the current path for such a refresh.
- `StuckLadder.java:341–347` updates the order’s owner after `DinoMoveControl.java:748–749` chooses its step.
- `OrderProgress.java:184–201` can retain the order number across a replacement.

Consequently, the ledger can hold W2 while the pending movement still belongs to W1. Releasing W2 misses that movement. A genuine replacement at the same destination presents the opposite risk.

**Corrected text**

> Keep the issuing activity and writer identifiable on the live order, its path request and its pending movement until another order takes over. A refresh by the same writer for the same goal keeps that association. On release, cancel the departing activity’s live order, request, path and pending movement even if its walk memory was refreshed or replaced. Preserve movement already issued by a replacement owner. Apply this distinction to a held WAY route too. Test a refreshed water walk and a genuine replacement at the same block in the switch tick.

The additional records proposed in the earlier review are optional. The missing distinction is essential.

### 2. L2’s attack-walk wrapper can erase a foreign walk

**Lines 816, 828–835, 843, 853. Review 2 finding 1.**

The proposed wrapper reads both memories, calls `super.start`, then compares the new values.

SmartBrainLib’s `SetWalkTargetToAttackTarget.start` explicitly clears `WALK_TARGET` when its visible target is within attack range. That erasure has already happened by the time the wrapper compares objects. It can also mistake the resulting null for a newly written walk.

There is a related ordering problem in `Dinosaur.java:3167–3169`. The bite sets the attack pose in `whenStarting`, before the proposed `owner.begin()` in `start`, and clears it in an unconditional stopping callback.

**Corrected text**

> Guard the attack walk’s in-range erasure before it happens. Erase only its own walk and never record null as a newly written walk. Begin the bite’s owner before the attack pose is set, and guard the stopping pose write by ownership. Preserve the bite cooldown. Test an in-range attack target with a foreign walk already present.

### 3. L5 can retain a vanished food or water walk and eat from a shut feeder

**Lines 979, 983–988, 1014–1015. Review 2 finding 10.**

The plan says that the water and item setters repeat their start tests every tick and therefore clean up unusable sources.

`SetWalkTargetToFoodItem.java:26–28` and `SetWalkTargetToWaterSource.java:26–28,46–50` require source memories. SmartBrainLib’s `ExtendedBehaviour.canStart` checks required memories and cooldowns before the extra start conditions. When a sensor removes the source memory, the proposed cleanup may never execute.

FEED can remain active for a different opportunity, leaving the old walk and look in place.

The same task excludes shut feeders from walking but leaves `EatFromMeatFeeder` unchanged. Its meal check reaches `holdsFoodFor`, which checks diet at `DinosaurFeederBlockEntity.java:154–166`. The feeder sensor can retain a shut feeder. An animal in FEED for another source can therefore eat from that feeder.

**Corrected text**

> Revalidate an outstanding water or item walk from a running check that also runs when its source memory is absent or its setter is on cooldown. End only that writer’s walk and look when the source disappears or becomes unusable. Add `JT/EatFromMeatFeeder.java` to L5 and require `FoodFinds.usableFeeder` before the meal reads or uses the feeder. Test removal of an item memory while FEED continues, and a shut feeder in eating reach beside another usable food source.

### 4. A4 cannot reliably shorten or end a stand when the mood changes

**Lines 1311, 1317, 1323–1325, 1356, 1362, 1367–1369, 1388, 1523–1533. New finding.**

`Linger.stayFor` at `Linger.java:37–39` retains the longer stay. A3 adds `ticksLeft`, but A4 neither lists `Linger.java` nor supplies an operation to shorten the existing stay. The explicit operation to end it arrives in A9, at line 1622.

There is also an execution-order problem. A4 puts the comparison inside `Stroll`, the child after `IdleAct`. `FirstApplicableBehaviour` does not ask `Stroll` while the earlier child is running. The new mood can therefore reach act selection before the stand is updated.

A7 subsequently draws the next walk at the beginning of the stand. That leaves a calm destination, pace or last look pending when the animal becomes urgent.

**Corrected text**

> Add `JD/Linger.java` to A4 and provide the operation to shorten or end this stand. Update the stand’s mood once per tick before either child of the idle group is asked, including while an act plays. Remember the mood already applied. On CALM → SEARCHING halve the remaining stand once. On entry into SEARCHING_URGENT end the remaining stand and discard pending calm picks. Let the current act finish, then give exactly one urgent NEED look and start the search walk. A7 also discards the superseded calm walk choice and its last look. A calmer mood takes effect at the next stand.

Keep the test at line 1388. Add its nonurgent counterpart with 1,700 ticks remaining becoming 850 once, including a case where an act is playing during the change.

### 5. A8 can start an old back-out after a fight takes over

**Lines 1573–1583, 1600–1604. Review 2 findings 20 and 21.**

Line 1583 says the planner’s way out ends when navigation stops.

`FenceAwareNavigation.stop:559–563` reaches `AnimalWalk.stop:514–522`. That clears the path and planner, but does not stop the separate `BackOut` started at `AnimalWalk.java:1088`.

`AnimalWalk.java:465–468,1167–1206` can continue that back-out while a replacement path waits.

There is also a timeout error. `EatCarcass.shouldKeepRunning:189–199` reads the approach deadline before its `tick` can add the elapsed WAY time. A deadline can consequently expire during the look.

**Corrected text**

> When a held corner way out loses its order or eligibility, explicitly cancel its pending `BackOut` before any reverse step. Preserve unrelated back-outs. Test a fight and a replacement walk during the corner looks. For approach deadlines, include the uncommitted WAY time in the pure continuation check, then commit it once in `tick`. Pause the retry clock as well. Test a look beginning one tick before an approach deadline.

### 6. Departure 12 leaves a climb running across an activity change

**Lines 1362–1364, 1386–1387, 1886, 2232. Review 2 finding 14.**

The rejection correctly describes ordinary climb completion. `ClimbOutOfWater.java:96–104` deliberately preserves a path.

It does not establish exclusivity across an activity change.

After IDLE → HUNT, the HUNT climb is a different instance. It is neither running nor due while the previous instance’s navigation path exists. Its guard therefore permits the hunt start. `ChaseWalk.attemptNewPath:155–169` also cannot guarantee immediate replacement.

The two existing tests exercise prey and attack arrival during a climb, but do not cover this change of climb instance.

**Corrected text**

> Preserve the climb path on ordinary completion. When its activity leaves, cancel its direct navigation and pending movement if they still belong to that climb. Preserve an already installed replacement. Test IDLE → HUNT with a climb path already in progress and prey in sight.

Remove departure 12 and its rejection.

### 7. Departure 13 permits forbidden search acts and can postpone the required looks

**Lines 1191–1203, 1224, 1367, 1887, 2233. Review 2 finding 16.**

The adopted table does give somebody priority. The [lead’s answers](docs/superpowers/handoffs/2026-12-31-f2.3-code-facts/05-lead-answers.md), line 42, also expressly limit a searching animal to sniffs and looks.

The somebody group includes SNORT, CLAW_TAP, HEAD_TILT, TWO_LEGS and GREET. Line 1203 contradicts that unrestricted priority. Repeated visitor reasons can also keep winning before the two NEED looks.

The urgent stop itself is now specified correctly, including alternation by completed looks.

**Corrected text**

> In a nonurgent search, only a permitted somebody look or sniff may precede the NEED looks. Once that visitor opportunity has been decided, complete the two NEED looks before another visitor opportunity. No other somebody act is eligible during a search. An urgent stop keeps its single NEED look and nothing else.

Apply the same wording to departure 13, its explanation and the A1 control test.

### 8. The periodic check look still has no chance

**Lines 33, 355–356, 755, 1189, 1213, 1245, 1248, 1338, 1444, 1994, 2086. New finding.**

The lead’s last answer exempts search looks. The periodic check look has purpose SOMEBODY. Line 1213 gives it an interval and alternating sides, with no draw. Line 1248 explicitly expects it every interval.

D1 also admits a chance of 1. A5 uses precisely that value in its positive greeting test.

**Corrected text**

> When a check interval becomes due, make one draw using `looks.chance`. Advance the interval after that decision, including a failure. Alternate the sides of completed check looks. Validate `looks.chance` and the small-act entries of `act_chances` in `[0,1)`. Test the check opportunity at 600 and 300 ticks with both outcomes and no immediate retry. Give the greeting test a nonzero chance below 1 and steer its successful draw.

Using the existing `looks.chance` is my proposed resolution. The lead did not supply a separate check-look probability.

### 9. Several acceptance tests can fail on legal draws

**Lines 1292–1295, 1330, 1338, 1379, 1383, 1644–1648, 1916–1917, 2056–2058. New finding.**

| Test | Failure permitted by the plan | Corrected text |
|---|---|---|
| A2, 1292–1295 | Three lone Rex acts, 50 starts and per-model minimums depend on enough eligible opportunities. A7 later adds NEXT_WALK looks outside the Rex whitelist. | Supply controlled opportunities, durations and successful draws. Distinguish NEXT_WALK looks from the optional acts under test. |
| A3, 1330, 1338 | An uncontrolled sample of 1,000 can fall outside 450–550. A due check may fail its draw. | Use a fixed or steered source. Steer the successful fit control and include a failed draw. |
| A4, 1379 | A Dilophosaurus can draw the 800-tick stand and 800-tick walk at line 378. Its search stand becomes 400 ticks. Two NEED looks and a failed sniff are legal in the 600-tick observation. | Force sufficient stops or assert the required two looks per completed stop. Steer the optional sniff separately. Give the scratch control 600 ticks plus its clip length. |
| A4, 1383 | A legal long patrol can consume the observation period before two stands occur. | Fix the walk and stand draws so two qualifying stops occur. |
| A9, 1644–1647 | `WetShake.tick` schedules an opportunity. A second swim supplies another chance, and the Triceratops may fail its draw. | Test the due event at 20–60 ticks and one opportunity per swim. Steer both the successful and failed playback cases. |
| Coverage, 1916–1917, 2056–2058 | The rewritten backlog still says the relaxed act plays once. | At most one relaxed act per stand. Exactly one in the controlled successful case and none when all draws fail. State that positive act counts use controlled opportunities and draws. |

A1’s positive and negative relaxed-act tests already have the required steering at lines 1222 and 1246–1247. V1 likewise explicitly steers its scenes at line 1697.

### 10. A6’s fair shares are arithmetically correct but cannot be assigned as specified

**Lines 1476–1477, 1500–1501, 1751. Review 2 finding 9.**

The quotient and rotating remainder fit the budget.

The problem is when they are calculated. `IdleActs.serverTick` advances individual animals. The first animal cannot know how many later animals will start looks in that tick. Line 1477 requires all those starts to count immediately.

The 4,096-column test also requires every look to read 40 or 41 columns every tick. A 69-tick look with only 970 columns finishes reading well before its clip ends.

**Corrected text**

> Collect the level’s starts, ends and cuts before allocating that tick’s reading budget. Freeze the participating set for the allocation and advance its searches together. Add the required level-tick integration file to A6. Each search reads the lesser of its allocation and its unread columns. At 4,096, assert allocations of 40 or 41 while work remains, completion within 25 ticks and zero further reads. Retain the 512-column partial-search control.

The old objection about the number of cells is correctly rejected. This is a scheduling and test issue.

### 11. L5 does not guarantee its first available retry tick

**Lines 986, 995–996, 1012–1013. Review 2 finding 13.**

The new due-time rule fixes the missed phase. It does not ensure that a scan delayed by `GrazeReads` runs in the **first** tick with room, as its test requires.

An unmarked animal may wait five ticks for its next gate refresh. Remaining due alone does not cause an intervening call.

**Corrected text**

> A plant scan refused by `GrazeReads` stays due and is asked again each tick until its bounded attempt runs. This retry does not wait for the five-tick gate phase. Its next due time remains the previous due time plus 40 ticks.

The revised sensor instrumentation and gate marking otherwise fit together.

### 12. Three build-order instructions still need to be explicit

**Lines 7, 63–76, 825, 854, 901, 1105–1108, 1128, 1176, 1311–1313, 2174. Review 2 finding 27.**

Under the plan’s file restrictions these can cause a stop or a broken intermediate commit.

| Task | Evidence | Corrected text |
|---|---|---|
| L7 | The fixed-offset rule requires changes to spawn helpers. `WalkScenes.java:163,201,217` and `GrowthGameTests.java:2134,2140` are outside L7’s list. | List the affected spawning helpers in L7. Give newly spawned test animals offset zero unless explicitly supplied. Preserve offsets restored from saves. |
| A1 | `ModelClips.java:50` assigns the last IDLE candidate to `RISING_ACT`. `AnimationChoice.java:42–45` currently ends with `RISE`. Appending the greeting names changes that index. | Insert `speak`, `speak_2` and `speak2` immediately before `AnimationChoice.RISE`. Keep `RISE` last. |
| A3 | A3 deletes `OwnedRandomWalk` and the pause. L2 and L3 introduce tests of that stock stroll and pause. | Name the files containing those earlier tests in A3. Migrate the ownership assertion to `Stroll` and the recovery controls to the new stand rule when deleting their predecessors. |

## 2. All 28 findings from review 2

“Yes” means the corrected plan resolves the original finding as ruled. “No” includes incomplete corrections.

| # | Review 2 finding | Right now? | Plan lines |
|---:|---|:---:|---|
| 1 | Identify and protect every shared-slot writer | **No** | 816, 828–835, 843, 853 |
| 2 | Cancel pending movement on release | **No** | 881–899 |
| 3 | Settle interrupted drinking in the switch tick | Yes | 832, 836–838, 856, 882–883, 894 |
| 4 | Shared method signatures | Yes | 250–254, 929, 995 |
| 5 | REST test before REST exists | Yes | 933, 948–951, 1001, 1016, 1091 |
| 6 | Intermediate idle-data and wire migration | Yes | 751–752, 759–761, 1282–1287, 1862 |
| 7 | Deleted roam and its unit tests | Yes | 1311–1312, 1319, 1330, 1357, 1385, 1866 |
| 8 | Food-item range callers and obsolete assertion | Yes | 1464–1470, 1502, 1870 |
| 9 | Fair search budget | **No** | 1476–1477, 1500–1501 |
| 10 | FoodFinds access, eligibility and cleanup | **No** | 979, 984–988, 1014–1015 |
| 11 | Recovered urgent animal reselecting REST | Yes | 993–994, 1048–1055, 1085, 1962 |
| 12 | Diet loss and changing prey lists | Yes | 730, 932, 1057–1064, 1073, 1086–1088 |
| 13 | Search phases and budget retry | **No** | 986, 995–996, 1012–1013 |
| 14 | Climb-out exclusivity across activity changes | **No** | 1362–1364, 1386–1387, 1886, 2232 |
| 15 | Act keys, fallback clips and timed standing | Yes | 210, 756, 1180–1184, 1220–1221, 1273 |
| 16 | Search-stop priority and completed urgent looks | **No** | 1191–1203, 1224, 1367–1369, 1526, 1533, 1887 |
| 17 | Missing adopted act conditions and familiarity | Yes | 1187, 1196, 1208, 1214, 1236–1239, 1411–1413 |
| 18 | Same-species running entry | Yes | 1405, 1422–1426, 1433, 1445 |
| 19 | Useful far source surviving unusable near sources | Yes | 1471–1479, 1490–1499 |
| 20 | Held route belonging to a departed activity | **No** | 1571–1572, 1582–1583, 1600–1604 |
| 21 | Back-out and approach clocks | **No** | 1573–1580, 1595, 1601 |
| 22 | Shallows exit precedence | Yes | 1526, 1637–1640, 1652–1654 |
| 23 | Bite target check and ending a consumption batch | Yes | 616–619, 635–636 |
| 24 | Midday nap centred on 6,000 | Yes | 1115–1117, 1126 |
| 25 | Reroll observation and changed client value | Yes | 1675–1677, 1773 |
| 26 | Matching M1 and P1 measurement spans | Yes | 507–513, 521, 1716–1719, 1743 |
| 27 | Complete individual builder briefs | **No** | 7, 1105–1108, 1128, 1176, 1311–1313, 1356, 1518–1519 |
| 28 | Coverage table task assignments | Yes | 1852–1854, 1865–1867, 1950, 1962, 2085, 2111, 2159, 2174 |

**Correction to the count above — 18 yes and 10 no.** The table is the controlling count.

## 3. Rejections and numbered departures

| Plan line | Verdict | Evidence |
|---|---|---|
| 2221 | Accept | The existing rule against rerunning known failures is consistent with line 47. |
| 2222 | Accept | `Dinosaur.java:3105–3119` places meals before rest. The standing animal with a known source retains that behaviour. |
| 2223 | Accept | The lead’s revised blocked-way answer explicitly gives the route search the decision. |
| 2224 | Accept in part | Keeping the climb grouped avoids a CORE movement conflict. Exclusivity still fails across activity changes. |
| 2225 | Reject in part | Sensor memories need no ledger slots. Existing order identity alone cannot cover refreshed walks and pending movement. |
| 2226 | Accept | The old cell calculation is obsolete. The new column count fits the aggregate budget. |
| 2232, departure 12 | Reject | Ordinary navigation preservation does not establish ownership after a rung change. |
| 2233, departure 13 | Reject as written | Visitor priority has evidence. Unrestricted visitor acts and indefinite postponement of NEED looks do not. |
| 2234 | Accept | The out-of-range variation values and distinct hidden colours provide the observation required by ruling 25. No production counter is needed. |

## 4. New chance rules and F2.6 compatibility

The revised species tables, yawn moments, swim shake, visit snort, passing-player probabilities and failed-draw consumption agree with the latest lead answer, apart from findings 8 and 9.

The remaining documentation error is line **1786**. It says every chance is in the species file, while line 1205 places the swim chance in `ActRules.WET_SHAKE_CHANCE`. Replace that sentence with “The species files hold the species chances. `ActRules.WET_SHAKE_CHANCE` holds the swim chance.”

**D1246 is not blocked.** The [engineering backlog](docs/plan/engineering-backlog.md), lines 5691, 5734 and 13978, requires UUID-derived playback variation, matching end ticks and unchanged attack timing.

F2.3’s model lengths at lines 285–290 can remain base lengths. The `ActLengths` argument at lines 295–296 allows a later per-animal effective length. The synchronized start time at line 1275 supplies the timing reference.

F2.6 will have to replace the receipt-based playback behaviour at line 1279 when implementing matching end ticks. Its client catch-up work already covers that change. The 69- and 198-tick assertions are valid F2.3 base-speed tests. No speed implementation needs to move into this package.

## 5. Build order and verification

The 29 task IDs and their dependency order fit together. The shared signatures, transitional idle-data migration, roam-test relocation, range migration, synthetic REST stage and final activity coverage are consistent. The remaining dispatch problems are identified above.

I performed a read-only review of the supplied documents, relevant code, dependency bytecode and animation metadata. I edited nothing, created no files and ran neither Gradle nor a client. Runtime behaviour remains unverified, as requested.

**May this plan be built? Yes after these corrections.**