# F2.3 task plan review

**Verdict — return the plan for corrections before the lead approves it.**

I reviewed the [task plan](docs/superpowers/plans/2026-12-31-f2.3-behaviour-model.md) against the lead’s answers, rulings, corrections, backlog and current source at `c8758ba01`. I also checked the locally installed SmartBrainLib 2.0.3 and Minecraft 26.2 classes.

The most serious faults concern activity interruption, exhaustion, hunting, search timing and the order of implementation. Several acceptance tests would either fail against correct behaviour or pass without proving their rule.

All line numbers below refer to the present draft. The correction paragraphs are written for insertion into the plan.

## 1. Blocking findings

### 1. L1–L2 — The ledger cannot guarantee ownership of every shared slot

**Plan lines 203–211, 683–694, 700–705. Backlog 4942.**

The list of participating behaviours is incomplete. FIGHT and several CORE writers remain outside it. The proposed test for stopping navigation also establishes that two path references agree, without establishing which walk owns them.

**Evidence**

- `Dinosaur.java:3161–3169` — attack behaviour and its pose callbacks.
- `SetWalkTargetToAttackTarget.java:215–221` in SBL — writes or clears walk and look targets.
- `BreakFenceBehaviour.java:63,87–88` and `ThreatDisplay.java:42–49` — additional shared state writers.
- `ChaseWalk.java:137–147` and SBL `MoveToWalkTarget.java:252–266` — the superclass stop stops navigation and clears the path and walk target.
- `FenceAwareNavigation.java:378–390,559–563` — navigation can replace or stop a path independently.
- `WaterSpots.java:33–45` and `NeedLook.java:25–29` — cleanup by position can erase another writer’s value at the same position.

A replacement walk can survive the ledger release in tick N and then be erased by the old behaviour’s stop in N+1.

**Correction**

> Register every writer of a shared slot, including FIGHT and CORE behaviours and their callbacks. Record the owner, the particular run of that owner, and the identity of the value written. Associate navigation, replans and pending movement with the walk order that requested them. An interruption releases only the left activity’s surviving writes and cancels only that order’s navigation and movement. Every subsequent stop, including the stop inherited by ChaseWalk, must preserve a replacement order and its path. Test replacement before release and between release and the delayed stop, including a replacement at the same block.

Add FIGHT → AVOID and FEED → FIGHT tests with real writers. The current tests cover only part of the ownership problem.

### 2. L2 — Releasing the drinking pose loses the partial sip

**Plan lines 688–692, 700–704.**

The promised partial sip cannot survive the specified interruption order.

**Evidence**

`Drink.java:193–212` clears `IS_DRINKING`, checks `entity.isDrinking()` and returns early if the pose is already false. The proposed release turns that pose off one brain tick before `stop` runs. `RoundMeal.java:181–199` has the corresponding dependency on its eating state.

There are also distinct brain memories and animation flags. Clearing only the pose leaves behavioural state behind.

**Correction**

> Drink and RoundMeal keep per-run state independent of the current animation flags. Record whether consumption began and the game time at which it was interrupted. Release the owned consuming memories and poses before movement. On the delayed stop, settle consumption through the recorded interruption time exactly once. Clear a variant, remembered source or held place only when the ending run still owns it. An interruption before consumption awards nothing.

Test the actual thirst increase against an expected partial amount. Include a cut before the first sip and a replacement action started before the old stop.

### 3. L4–L5 — The intermediate build can leave a dinosaur permanently getting up

**Plan lines 775–785, 796–799, 822–829, 848.**

L4 allows FEED to interrupt sleeping. The behaviour that completes the get-up remains in IDLE until L5. FEED can therefore win the ladder while its own movement is blocked by `Rest.isDown`.

A cut during the initial sit has a second problem. The sitting memory is cleared only by the delayed action.

**Evidence**

- `Dinosaur.java:3090–3093,3119–3138` — the current placement of get-up, rest and hunting.
- `Rest.java:186–196,210–216` — `start` sets `IS_SITTING`. `stop` leaves it behind and sets `GETTING_UP`.
- `Rest.java:159–175` — the old wake rule still waits for an empty bar.

**Correction**

> Move GettingUpFromRestBehaviour to CORE in L4, together with the urgent wake rule and the movement and action guards needed by FEED. A cut during either the sit or the rest clears IS_SITTING, IS_RESTING and their poses and starts one complete get-up. No rest restarts while getting up. No behaviour starts or continues movement, pursuit or consumption until the get-up ends. An incoming walk may remain queued, with no navigation or body movement until then.

Alternatively, make the FEED, REST and HUNT cutover one playable task. Do not promise the L4 sleep tests before the corresponding implementation exists.

### 4. L4–L5 — The proposed exhaustion exception reverses the ruling

**Plan lines 780, 825–835, 1464. Lead 05:48. Ruling 08:31.**

Departure 4 explicitly lets a standing, exhausted, urgent animal go straight to known food or water. The ruling requires it to rest first.

The proposed gates also mix the latched `IS_TIRED` memory with the live stamina threshold. An animal can remain gated out of FEED after it has recovered sufficiently.

**Evidence**

- `Dinosaur.java:3301–3322` — tired-state handling.
- `DinoNeedsUtils.java:221–223` — current stamina threshold.
- `Rest.java:210–216` — the existing tired-memory cleanup.
- `SwimEffort.java:49–60` and `SpeciesCoreConfig.java:585–589` — water fatigue has a separate recovery condition.

**Correction**

> An urgent animal below the live tired threshold, or one that is water-tired, rests first whether standing or already down. A drink or meal already in progress retains its existing completion rule. Test the live stamina threshold when deciding whether recovery is sufficient, and honour the separate water-fatigue recovery rule. Once recovered, complete the get-up and serve the urgent need. Suppress new FEED and HUNT starts during the required recovery.

Add standing cases at known water, a stocked feeder and a carcass. Test recovery across the exact threshold and with the tired memory still set.

Delete departure 4.

### 5. L5 — Nearby prey cannot reliably wake a hungry sleeper

**Plan lines 831–836, 843–845. Lead 05:47. Ruling 08:29.**

`HUNT_DUE` requires `HUNTING`. The current hunting setter cannot establish that memory in all the sleeping cases the plan promises.

The nearby-prey test also differs from the actual target selection. A nearby qualifying animal can enable HUNT, after which the hunter chooses a more distant animal or begins roaming.

**Evidence**

- `SetHunting.java:39–51` and `Dinosaur.java:2602–2606` — hunting can be blocked while resting.
- `SoloHuntingBehaviour.java:65–86,94–113` — actual prey selection and failed-target handling.
- `Dinosaur.java:3233–3235` — hunting cleanup when hunger or feeder knowledge changes.

Checking only the nearest twelve living entities can miss the first suitable prey behind twelve unsuitable ones.

**Correction**

> During the sleep window, determine the close-prey opportunity independently of an existing HUNTING memory. Use the actual hunt eligibility and failed-target checks. For nonurgent hunger, constrain target selection to qualifying close prey. If that opportunity disappears before pursuit begins, return to rest without roaming. Apply the candidate bound after eligibility filtering. Recheck hunting capability and diet when species data changes.

Test a sleeper that becomes hungry after lying down, with no `HUNTING` memory. Add failed close prey, twelve intervening non-prey animals, a better distant target and prey disappearing during get-up.

### 6. L4–L5 and A1–A5 — A searching hunter misses the lead’s search behaviour

**Plan lines 781, 831–834, 954, 1014–1016, 1047–1054, 1139. Lead 05:42,73–75.**

A hungry hunter with no known source qualifies for HUNT. A3 excludes `HUNT_DUE` from SEARCHING, A2 places the act picker in IDLE, and A3 leaves the existing hunt roam unchanged.

That animal can spend its day roaming without the brisk pace, shorter stops or real need looks. A thirsty, hungry hunter can consequently fail to discover distant water.

**Evidence**

`SoloHuntRoamBehaviour.java:38–39,95–113` and `Dinosaur.java:3130–3138` establish the existing separate roam path.

**Correction**

> A hunter searching without a selected prey uses the same need-search walk, stand, sniff and look rules as another hungry or thirsty animal with no usable source. Share that implementation between the eligible activities. An actual prey opportunity may interrupt the search. A discovered source for a present need ends the search and gives FEED its opportunity. Keep the sleep-window restriction on prey roaming.

Test a hungry and thirsty hunter with no visible prey and water visible only through a completed look. Require the walk to water and the ensuing drink.

### 7. A1–A3 and A6 — The prescribed clips cannot fit the prescribed stops

**Plan lines 954, 1011–1016, 1047–1051, 1182–1188. Lead 05:42,76.**

This is an unresolved requirement conflict.

An urgent stop lasts 40–100 ticks. The plan requires sniffing and looking both ways, while forbidding a stroll from interrupting an act.

**Evidence**

| Existing animation | Duration |
|---|---:|
| `brachiosaurus.animation.json:263842–263843`, `sniffair` | 88 ticks |
| `brachiosaurus.animation.json:347331–347332`, `lookleft` | 193 ticks |
| `triceratops.animation.json:31310–31311`, `sniffair` | 100 ticks |
| `triceratops.animation.json:22506–22508,22684–22686`, directional looks | 64 ticks each |

`IdleRhythm.java:117–118` also accounts for blending.

One complete Brachiosaurus look exceeds the maximum urgent stop. The Triceratops sequence exceeds it before any additional act.

**Correction**

> Define the stop deadline before choosing acts. Never begin an optional act that cannot finish in the available time. Give the lead an explicit choice for urgent searches whose required look cannot fit the deadline. Record whether the completed look may extend that stop or whether the search is deferred to another stop. No invisible search, shortened clip or interrupted look may produce a result. Test elapsed stand time including all clips and blends.

The lead must settle the long-clip exception. The builder cannot satisfy all three existing instructions simultaneously.

Also specify `noTimeout()` for the long-running act and stroll behaviours where required by SBL. Otherwise its default timeout can terminate them early. See `docs/java-best-practices.md:322`.

### 8. L3 — The activity implementation and ladder tests assume the wrong SBL lifecycle

**Plan lines 50, 719–746, 750–751.**

The instruction to return “no group” for IDLE and FIGHT is unsafe. A null group will fail brain construction.

The adjacent-rung test assumes the newly selected activity owns the whole selection tick. SBL can start behaviours of the previously active activity before updating the selection.

**Evidence from SmartBrainLib 2.0.3**

- `SmartBrainBuilder.java:137,145–157` — calls `isEmpty()` on the returned builder.
- `SmartBrainOwner.java:40–63` — `getCurrentRelevantActivity` returns `Optional<Activity>`.
- `SmartBrain.java:410–425,470–492` and `SmartBrain$Behaviours:260–294` — behaviour processing and activity selection order.
- `ExtendedBehaviour.java:219–221` — start processing.

**Correction**

> Return a non-null empty ActivityBuilder for each automatically supplied activity encountered by getAdditionalActivities. Preserve the SBL Optional<Activity> method signature and cache the available results. For every adjacent pair, establish that the lower behaviour can run alone, make both eligible, assert the selected higher activity after selection, then assert that the higher behaviour actually starts and ticks and the lower produces no further effects. Use ATTACK_TARGET for FIGHT and unconditional eligibility for IDLE.

Add actual AVOID and FIGHT interruption of REST, together with an IDLE noise-check stand-in below the specified higher rungs, as required by backlog 4937–4941.

### 9. D1 and A1–A2 — The shared API creates a prohibited package cycle and forward dependencies

**Plan lines 51–55, 189–200, 247–266, 623, 937–940, 1005–1015, 1131.**

`api.animation.IdleHabits.chanceOf(JB.Act)` imports the new behaviour package. `JB.ActRules` and `JB.StrollRules` import `IdleHabits`. That creates the exact package cycle the plan forbids.

A1 also needs animation candidate names added in A2. A2 names a search type introduced in A5.

**Evidence**

- `PackageCycleCondition.java:19–24,41–56` — the package dependency check.
- `IdleHabits.java:29` — existing API location.
- `AnimationChoice.java:42–45` — current idle candidates.

**Correction**

> Keep the dependency from behaviour to api.animation one-way. IdleHabits accepts an act key, or Act lives in api.animation. Add the required candidate names before A1 resolves candidates, without enabling the old picker to choose greetings. A2 uses start(pick, owner). A5 adds the search argument and search completion. Each task compiles and runs against the preceding task alone.

### 10. A2 — The migration omits live callers and a client-test registration

**Plan lines 59, 1006–1008, 1023–1026, 1443–1452.**

Removing the idle projection, old constructors and client test requires more changes than the listed files permit.

**Evidence**

- `SpeciesRegistry.java:361–370` — constructs the species projection.
- `TestSpecies.java:38,53,63–64,112–121` — test species and idle data.
- `CutBlendClientGameTest.java:76–77,233` — existing fixture dependency.
- Fabric `fabric.mod.json:142` — registration of the client test being deleted.
- `MissingClipPoseTest.java:133`, `ParasaurolophusClipsTest.java:100–103`.
- `SpeciesDataCodecTest.java:120,670–696` is under `T/api/dinosaur`, contrary to line 59.

Two existing test names at 1024 are also inaccurate. The actual methods are `DinoAnimatorTest.anAnimalOnAScreenPlaysItsMainIdleAlone` at line 240 and `ParasaurolophusClipsTest.anAnimalThatStopsOnTwoLegsComesDownBeforeItsMainIdle` at line 100.

**Correction**

> Add all projection constructors, species fixtures, old idle-data callers and client-test registrations to A2. Migrate them in the commit that removes the old API. Preserve the cut-blend and missing-clip assertions using the server-selected act. Remove the deleted test’s loader registration in that commit. Correct the codec-test path and the existing method names.

## 2. High-severity gameplay and search findings

### 11. L2 — The walk setters do not all have the same lifetime

**Plan lines 687–693, 705.**

`WalkToNearestFeeder` runs during the approach. The water and food-item setters finish immediately. A common one-tick handover rule gives the wrong ownership lifetime.

The current random stroll is also outside the proposed ownership list until A3.

**Evidence**

- `WalkToNearestFeeder.java:100–155`.
- `SetWalkTargetToWaterSource.java:94–103`.
- `SetWalkTargetToFoodItem.java:85–96`.
- `WalkTry.java:59–73`.
- `Dinosaur.java:3133–3147` — existing stock random walk.
- `Linger.java:63–75` — the temporary 200–600 tick pause.

**Correction**

> Hand over the one-shot water and item orders, including their owned look targets. Retain the feeder owner through its running approach. Give the existing random stroll an owner in L2 or move the real stroll recovery acceptance to A3. Expose an ownership query that distinguishes stroll, prey roam, need walk and held meal. Bypass the normal pause only for recovery from an already-reached order.

A zero stand in the test currently masks the temporary pause that the intermediate build still uses.

### 12. L4 — The FEED opportunity cannot safely be extracted as specified

**Plan lines 225–227, 777–785, 795.**

Plant discovery is entangled with permission to walk. A sleeping animal can be unable to discover the plant needed to wake it.

A plant position alone also loses the food information required by the meal. Asking the gate to search only while FEED is inactive risks removing an opportunity during the approach.

**Evidence**

- `WalkToPlant.java:40–45,98–150,164–179`.
- `WalkTry.java:32–39` — rejects walking while down.
- `GrazePlant.java:57–76,92–106` — consumes the selected `PlantFood`.
- `GrazeReads.java:50` and `GrazeScan.java:26–34,71,126` — existing scan state and limits.
- `NearestFeederSensor.java:56–77` and `SetHunting.java:61–66` — a remembered feeder and a usable feeder differ.

**Correction**

> Separate bounded discovery from permission to move. Discovery may update opportunity state while the animal is down and must never write a walk or look. Retain the plant position and PlantFood together. Revalidate the active opportunity while FEED runs. Use a common usable-source predicate that checks diet, loaded land, failure state and feeder availability. An unusable nearer feeder must not suppress a valid plant or farther usable feeder.

Count discovery calls while inactive, while approaching and after losing the selected source.

### 13. L4 — Moving climb-out to CORE removes its previous exclusivity

**Plan lines 785, 798.**

Checking whether a new walk may start does not stop an already running follow, bank-seeking walk, pursuit or meal approach from competing with a climb.

**Evidence**

`ClimbOutOfWater.java:62–92`, `CalfFollow.java:141–148,249–250`, `SeekBank.java:149–158,247–252` and `Dinosaur.java:3112` show the independent movement paths.

**Correction**

> Define one movement owner during climb-out. Prevent competing behaviours from starting or continuing an incompatible order while the climb runs. Preserve the incoming order only when it is still valid after climbing. Test an already-running approach, follow, bank search and chase when climb-out becomes necessary.

### 14. L4–L5 — Gate invalidation misses real writers and can observe stale sensor results

**Plan lines 783–784, 825–836.**

The plan locates all three need-memory writers in `DinoNeedsUtils`. They are distributed across the dinosaur tick and rest lifecycle.

**Evidence**

- `Dinosaur.java:1359–1362,3009–3026,3231–3235,3304–3306`.
- `Rest.java:210–216`.
- `SensorSpread.java:18–26`.

**Correction**

> Mark the gates from every actual need-state transition, fatigue change, opportunity change and relevant reload. Arrange the gate refresh after the current sensor changes and before the activity decision that consumes them. Preserve the first bounded carcass search before starting a new hunt or voluntary sleep. Test the sensor phase immediately before and immediately after an activity decision.

Include water already within drinking reach in the common opportunity test. `Drink.java:99–116,124–133` accepts it without a water memory.

### 15. A5 — The smell boundary and preserved memories have bypasses

**Plan lines 1136–1148, 1152–1161. Lead 05:75. Rulings 08:50–54.**

A ten-block box admits a source at offsets 9 and 9, approximately 12.7 blocks away, through a wall.

Changing the shared food-item range also changes searches that the plan says must retain their present range. An unchanged hunting food check can still detect distant items outside the new smell rule.

**Evidence**

- `Dinosaur.java:254,3048–3053` — shared range and sensor setup.
- `SoloHuntingBehaviour.java:115–124` — independent ground-food check.
- `EatCarcass.java:400–407` — existing carcass range dependency.
- SBL `NearestItemSensor.java:122` onward — writes or clears the item memory during its scan.
- `WalkToNearestFeeder.java:86` — block entity lookup requiring a loaded-land guard.

**Correction**

> Give item smell, carcass search and plant discovery separate ranges. Apply one horizontal smell-distance test to sensors and every independent opportunity check. Retain the explicitly approved carcass and plant smell exceptions. Preserve a valid far item before the SBL scan can erase it. Revalidate remembered targets for loaded land, current position, diet, home limits, usability and failed goals. Preserve a drinking animal’s valid source lock.

For the look itself, reject invalid candidates **before** selecting the nearest three. Exclude the target block’s own shape from a ray to a feeder where appropriate. Revalidate moving items and changed blocks at completion.

Add a positive far-item test, a diagonal smell-boundary test, a failed nearer candidate with a valid farther candidate, and an unloaded target during the look.

### 16. A6 — Arrival looks are weakened and the chosen destination can change the approved walk

**Plan lines 1182–1188, 1194, 1462–1463. Lead 05:76–77.**

The lead requires both sides at a new place. The plan skips the search for short walks and extends the Brachiosaurus blocked-way exception to arrivals.

Clamping the chosen destination to 10–32 blocks also changes approved walks, including the Brachiosaurus tree-to-tree distance of up to 45 blocks.

**Evidence**

- `YoungGuard.java:209–223` — `mayStrollTo` installs journey limits. It is unsuitable as a pure rejection test for every candidate.
- `LabHatchling.java:174` — the home restriction has its own check.
- `brachiosaurus.animation.json:347331–347332` and the Sorna animation file at `43249–43251,43377–43379` — the models have substantially different look durations.

**Correction**

> At a new arrival inspect both sides regardless of the next walk’s length. Use the observed direction to choose a short destination or the first leg of a longer walk while preserving the drawn distance or duration. Apply pure home and fit checks to candidates. Install journey limits once for the chosen order. The one-side Brachiosaurus exception belongs to blocked ways. When the winning side was inspected first, finish facing that side by the applicable look clip.

Replace the tests that require a three-block walk to skip the look and a normal Brachiosaurus arrival to inspect one side.

### 17. A3 — One extra leg cannot deliver long patrols

**Plan lines 1046–1054, 1060–1065. Ruling 08:39.**

At the lead’s middle stroll speed, a Tyrannosaurus walking for 1,200 ticks covers about 228 blocks. Two 48-block legs provide only 96 blocks of destinations.

The test can therefore fail on an unobstructed patrol or pass by measuring a running behaviour that is barely moving.

**Evidence**

`ChaseWalk.java:118–129,155–169` and `OrderProgress.java:184–215` govern partial paths, remaining distance and order termination.

**Correction**

> A timed walk may request successive forward legs until its deadline when earlier legs end too soon. Limit active destinations and path requests through the existing F2.2 budget. Preserve forward heading, order progress, home limits and loaded-land checks. Do not advance the walk deadline while deliberately paused for a blocked-way look. Apply the Energy effect to distance-based walks as well as timed walks, with the approved bounds stated explicitly.

Use a controlled route long enough for the drawn patrol. Assert travelled distance, successive leg handovers, speed, elapsed walking time and absence of unintended stops.

### 18. A7 — The blocked-way proposal changes F2.2’s recovery algorithm

**Plan lines 1213–1223, 1226–1232, 1461. Ruling 08:56.**

Departure 1 changes the order of the path retry and free run. The ruling specifically retains the existing steps.

Taking the path away before the current retry logic also loses information the ladder uses to decide how to recover.

**Evidence**

- `StuckLadder.java:244,303–305,494–516` — busy handling, path removal and retry decisions.
- `StuckLadder.java:90,675–681` — `LEAST_RUN_STEPS` is 2, and two steps satisfy the existing minimum.
- `WalkToPlant.java:57,188–225` and `EatCarcass.java:78,177,265–274` — independent approach and timeout clocks.
- The existing no-way test is `PathSearchGameTests.java:1952`.

The proposed test rejecting a two-step run is wrong. The number of world directions in a body-relative sector also varies with heading.

**Correction**

> Preserve the current retry order, number of tries, free run, snap, step back and no-way outcome. Retain the information needed for the pending retry before leaving the path. The completed look supplies an ordered side preference to that retry. Pause the order and all associated approach deadlines while the animal deliberately looks. Keep one pending look per logical order even when its walk target is refreshed. Resume the existing retry after a cut or an unsuccessful look.

Test headings between the eight world directions, the actual two-step boundary, a required back-out, exhausted tries, a long Brachiosaurus look and the excluded hunt, flight, swim and follow cases.

## 3. Other unmet rules and incorrect tests

### 19. R3 — Audit 246 still permits missed meal bites

**Plan lines 494–513, 1471. Backlog 5050, 5098.**

The existing meal timing can miss every bite when the tick stride and bite phase never coincide. F2.9 repeating this acceptance does not discharge the F2.3 requirement.

**Evidence**

`MealRounds.java:45–58,97–98`, `RoundMeal.java:138–148` and SBL `DelayedBehaviour.java:156–168,193–199`.

**Correction**

> Replace exact-tick meal bite checks with a next-due time and a once-per-due-action guard. Verify the real drink and meal paths on skipped ticks in F2.3. F2.9 repeats those checks after its feeding changes. Ensure the zero-delay path cannot execute once at start and again in tick.

Use deliberately incompatible stride and phase combinations. Assert the number and amount of actual effects.

### 20. L3 — The test-animal description and capability migration are incorrect

**Plan lines 722–735, 743–751, 1445.**

`RecordingRaptor` currently records behaviour. Giving it empty new rungs disables real behaviours its existing tests need.

The existing two species lists also represent different capabilities. The proposed new set lacks `JUMP`.

**Evidence**

- `RecordingRaptor.java:18–25,71–77`.
- `BodyRuleGameTests.java:625–645` — waits for real rest.
- `DebugToolGameTests.java:217–242` — uses the old activity derivation.
- `SpeciesValidation.java:155–159,1007–1012` — `JUMPERS` and `CORNERED_DEFENDERS`.

**Correction**

> Keep RecordingRaptor’s production rungs. Use TestRungs for synthetic activity tests and only disable rungs on animals deliberately isolated from production behaviour. Keep JUMPERS unchanged. Migrate cornered defence alone unless JUMP is explicitly added. Connect omission logging to the real species load and reload callback. Change the activity-byte fixtures to exercise real brain activity when the byte source changes.

For R1, also separate pure mapping checks from checks that require registered activities. `ProjectNublar.java:39–58` initiates registration, while `DinoActivityTest.java:22–48` currently fixes the old table.

### 21. R5 — The proposed percentage reader does not prove exclusion of random gene effects

**Plan lines 564–578, 1594–1596. Backlog 5041–5044.**

`GeneValues.percent` requires a closer definition than the plan gives. The value can include randomly supplied gene percentages. The hunt shifts are restricted to edits and heredity.

**Evidence**

`GeneValues.java:136–155,207,246` includes `RandomPart` and the gene contribution calculation. `Dinosaur.java:2858–2862` reads turn-rate inputs independently. `GenomeEffects.java:113–120` already supplies a refresh mechanism.

**Correction**

> Define separately the variation-free behaviour percentage and the edit-and-heredity-only hunt percentage. Exclude random contributions and their dependent trade-offs from the latter. Test an animal with a nonzero random gene contribution and no edit. Route agility through the same refresh check as the other behaviour readers. Specify failed-target duration × (1 + 0.05 × I) and the application of the search and retry factor. Name F2.5 as owner of the remaining need-maximum changes.

The existing ±8% stat-draw tests do not expose the random-gene case.

### 22. L6 — The nap examples disagree with the window algorithm

**Plan lines 872–883. Ruling 08:34.**

A diurnal adult sleeping from 16,000 to 24,000 has its longest waking midpoint at 8,000. The prescribed midday nap is centred on 6,000.

For the example Tyrannosaurus, extending the longest sleep before calculating the waking gap also changes the midpoint used by the expected test.

**Evidence**

`SleepWindow.java:48–55` rejects a reversed window. `Dinosaur.java:3373–3441` handles the existing daily need hours and rollover.

**Correction**

> Calculate the baby nap from the adult schedule before extending its longest sleep. Apply the explicit diurnal nap of 4,500–7,500 as the lead-approved exception. Represent wrapped windows without passing reversed bounds to SleepWindow. Define tie handling and wraparound ordering. Apply the individual offset to the actual daily need schedule as well as sleep. Initialise and persist the offset before the first possible save.

Add a save before the first normal tick, a wrapped schedule and a multi-window schedule whose longest window changes.

### 23. A1 and A4 — Familiarity can repeatedly recreate the same new visitor

**Plan lines 943–968, 1087–1097. Lead 05:58–69.**

Eight entries cannot accept twelve continuously present candidates on every scan using unconditional oldest-entry eviction. Entries can churn indefinitely. Continuous visitors then receive repeated first-visit behaviours and fail to become familiar.

The pass also stops updating during walks. The lead includes other animals, while the plan excludes all non-dinosaur animals.

**Evidence**

- `StartleWatch.java:35–60` — existing threat detection.
- `LeafShapes.java:155–172` — sight through cover.
- Minecraft `EntityTracker.java:37–46` — visibility handling.

Loss of visibility alone does not establish that a wall, leaves or a tree caused it.

**Correction**

> Maintain bounded, stable visitor entries. Preserve continuously present entries and prioritise relevant players. Update presence and absence across walks and other activities, while restricting calm act selection to suitable stands. Include eligible non-dinosaur animals and occupied vehicles. Apply the own-group restrictions to every applicable response. Distinguish an actual completed watch from mere visibility. Permit PEEK only after a previously observed visitor becomes obstructed by cover.

Add sustained crowds, a stationary visitor across successive walks, disappearance without cover, a vehicle and riders, and a non-dinosaur animal.

### 24. A1–A4 — Chance rolls and event lifetimes can defeat the approved odds

**Plan lines 943–966, 1014, 1088–1095.**

An act picker called every ten ticks can repeat a failed chance roll until it succeeds. Conversely, a visitor can lose its newness during a preceding look, so a later sniff never receives its opportunity.

The same issue applies to a sneeze after sniffing and the relaxed act during a long stop.

**Evidence**

`IdleRhythm.java:117–118` establishes clip timing. Existing Tyrannosaurus look timing in `tyrannosaurus.animation.json:11613` exceeds the proposed sensor interval.

**Correction**

> Give each event or eligible interval one chance decision, including a failed roll. Keep a pending follow-up until its preceding act ends or its reason becomes invalid. Consume a relaxed opportunity at most once per stop. While searching, limit optional calm acts to sniffs and looks as the lead specified. Apply the accepted scratch cooldown, plant eligibility, bedtime and waking conditions from the act table. Exclude an already sleeping animal from the pre-bedtime yawn.

Test with a random source that fails once and succeeds on its next call. Assert the exact number of calls and resulting acts.

### 25. A8 — The shallows behaviour has no guaranteed exit

**Plan lines 1259–1265, 1276. Lead 05:52.**

The plan specifies how to enter and stand in shallow water, then assumes the animal walks out.

`FEED_DUE` also does not mean that an animal has no need. A thirsty animal with no paired opportunity can remain in the shallows routine.

**Evidence**

`Dinosaur.java:3119–3147` establishes the existing idle group structure. `YoungGuard.java:209–223` installs movement limits. Under A2’s proposed arrangement, an ongoing `Stroll` also occupies the group needed by `IdleAct`.

**Correction**

> Finish the approach behaviour on arrival and permit the stand’s calm acts. End the stand immediately for a new need, a higher activity, displacement or swimming. On ordinary completion select a valid dry exit through the existing walk system, honouring home and journey limits. Clear the wade-specific limits on every exit path. Start wet-shake eligibility from the actual return to land.

Test entry, at least one eligible act, exit, one shake, interrupted exit and absence of a valid dry exit.

### 26. T1 and V1 — The no-reroll acceptance is split across different animals

**Plan lines 1294–1297, 1369–1373. Backlog 5092. 07:226.**

T1 changes a Velociraptor’s data. V1 reloads client resources on a Tyrannosaurus. Those tests cannot demonstrate preservation across the complete sequence on the same animal.

**Evidence**

`SpeciesRecordSwap.java:28–41` supplies the existing server-side fixture. `GenomeEffects.java:208–230` supplies the derived-state handling.

**Correction**

> Preserve the dedicated-server reload and persistence test. Add an integrated client fixture using the same logical Velociraptor through changed species data, save and load, and resource reload. Assert genome, visible and hidden colours, nontrivial variation draws, skin, offset and missing health throughout. Assert the changed effective speed, health and idle data before checking preservation.

The adult yawning in V1 line 1373 must also identify a species with a shipped yawn clip. The preceding Triceratops scene does not provide one.

### 27. M1, A5 and P1 — The cost gates permit incomplete work and omit the 50-animal requirement

**Plan lines 34, 411–417, 1140–1145, 1160, 1353–1362. Ruling 08:54.**

The proposed budget is a ceiling on attempted work. The test permits every look to return nothing.

Using the plan’s own sector estimate, 100 simultaneous looks over 45 ticks require the following capacity for one fully populated search kind.

| Measure | Cells |
|---|---:|
| Requested by 100 animals | 1,260,000 |
| Available at 8,192 per tick | 368,640 |
| Available share | 29.3% |

Section skipping helps in ordinary terrain. It does not establish fairness or useful discovery under contention.

The measured brain span also excludes portions of the proposed gate, act and search work. The acceptance comparisons are principally for 100 animals despite line 34.

**Evidence**

- `NearestBlock.java:66–77,93–116` — actual section skipping and block search.
- `Dinosaur.java:3009–3026,3231–3235` — additional work outside the proposed measurement interval.
- `WalkCostGameTests.java:46–47` — existing measurement infrastructure.

**Correction**

> Measure the complete added server work, including gate refresh, act selection, look advancement, candidate checks, rays and item queries. Compare before and after at both 50 and 100 animals. Retain the 20-animal comparison for scaling. Allocate bounded search work fairly across active looks. Require positive progress and known visible finds under phased and simultaneous load. Record completed coverage, deferred work and failed discoveries alongside time and maximum cells per tick.

Use a sparse scene with guaranteed reachable sources and a dense scene that exercises the cap. Require the animals actually to perform the intended activity throughout the measurement interval.

The present figures do not establish that the package meets either crowd target.

### 28. Global constraints — The builder does not receive the complete specification

**Plan lines 5–7, 59–70, 283–393, 627, 1310, 1333, 1341–1373, 1436–1457.**

The dispatch rule supplies each task with Global constraints and Shared names. It omits the numbers, data tables, migration instructions, performance conditions and client scenes that several tasks require.

The source order also promotes handoffs 01–04 above the backlog, contrary to the requested authority order.

**Evidence**

D1 explicitly relies on the shared species tables. Existing `SpeciesDataCodecTest.java:670–696` requires the complete data fixture. The client and migration dependencies in finding 10 illustrate the consequence of distributing incomplete briefs.

**Correction**

> Authority is 05, 08, 07, then the F2.3 backlog. Use 06 where 05 adopts its rows. Treat 01–04 as supporting evidence. Every dispatch includes the applicable paths, shared names, data tables, task dependencies, old-test entries, acceptance scenes, performance conditions and approved corrections. A test animal receives a fixed sleep offset once L6 supplies it. Record baseline failures and rerun affected tests after relevant changes.

Leaving every baseline failure out of every subsequent run can conceal a regression in code this package changes.

## 4. Tests that still need stronger failure conditions

These are additional acceptance corrections beyond the tests attached to the findings above.

| Task and plan line | How the proposed test can pass without proving its rule | Required assertion |
|---|---|---|
| L2, 700–705 | The old target was never installed or the replacement was never walked | Establish both orders and path identities before interruption. Observe movement under the surviving order. |
| L3, 746–750 | The selected activity changes while its behaviour never runs | Count actual starts and ticks for each rung and its lower-rung control. |
| L4, 795 | The opportunity is injected or cached without running the real search | Begin with empty memories and assert scan counts, selected source and consumption. |
| L5, 845–848 | A pre-existing hunting memory or absent movement makes the result appear correct | Establish real sleep, fresh hunger, a qualifying prey and eventual pursuit or movement. |
| A1, 973–989 | An unavailable clip or untriggered reason makes a prohibition pass | Establish playable candidates and a positive control for each restricted act. |
| A2, 1026 | An empty act log satisfies “every started act” | Require a positive number of relevant acts on each tested model and verify their actual clip names. |
| A3, 1061–1062 | Elapsed behaviour time is mistaken for walking | Measure displacement, speed and completed handovers over the controlled route. |
| A5, 1155–1160 | Neither a completed nor a cut look finds anything | Use the identical successful uncut scene as the control. Verify no write before completion. |
| A6, 1194 | A random walk happens to end near the pond | Steer distinct candidates, capture their scores and verify the winning order and final look. |
| A7, 1223–1232 | An ordinary F2.2 retry succeeds without using the look | Record the look, side preference, ordered retry sequence, paused clocks and resulting route. |
| T1, 1297 | A reroll happens to reproduce a default value | Use distinct non-default values and count prohibited draw calls across reload. |
| M1/P1, 417, 1353–1358 | A positive timer measures an inactive crowd | Assert live animal count, actual activity, sensor counts and completed search work per scene. |

## 5. Review of the twelve named departures

| # | Plan line | Decision |
|---|---:|---|
| 1. Blocked-way step order | 1461 | **Reject.** Preserve ruling 20 and the F2.2 retry sequence. |
| 2. One-side looks | 1462 | **Reject.** The lead’s exception concerns a blocked Brachiosaurus. Extending it to ordinary arrivals loses a required side. |
| 3. Repeat the winning side | 1463 | **Accept with timing correction.** A final look is a reasonable way to implement the lead’s last-look requirement. |
| 4. Standing exhaustion | 1464 | **Reject.** Directly conflicts with ruling 3. |
| 5. Body-shake fallback | 1465 | **Accept.** Use the available clip of the drawn model and retain the approved fallback. |
| 6. Snort once per visit | 1466 | **Accept.** The lead’s subsequent answer supersedes the earlier probability. |
| 7. Pack mates never startle | 1467 | **Reject without approval.** This changes threat behaviour beyond the accepted familiarity rule. Keep existing threat detection and address repeated interruptions through the applicable event rules. |
| 8. Behaviour package as a leaf | 1468 | **Accept after fixing the cycle.** The architectural reason is sound. The proposed `IdleHabits` signature defeats it. |
| 9. Five gene spread keys now | 1469 | **Accept.** Ruling 9 and the reload acceptance justify them. |
| 10. Audit 77 split | 1470 | **Accept with controls.** Seed and prove the existing look memory, prove the separate return clip and retain the timed-look test. |
| 11. Deferring meal timing | 1471 | **Reject.** Audit 246 covers present meals. F2.9 repeats the check. |
| 12. Gallimimus pecking distance | 1472 | **Accept with measurement.** The distance is compatible with the supplied speed. Retain the time as an observed acceptance range. |

## 6. Proposals larger than the job needs

| Proposal | Simpler way |
|---|---|
| Reordering the stuck ladder to make the selected side immediately apparent | Pass a side preference into the existing retry. This preserves the tested recovery algorithm. |
| Maintaining a separate roaming implementation for searching hunters | Share the need-search movement and act implementation. Keep prey acquisition and pursuit separate. |
| Moving both species-validation capability lists | Keep `JUMPERS` where it is. Move only the capabilities F2.3 actually consumes. |
| Maintaining a second source of gene refresh and percentage state | Reuse `GenomeEffects.apply` and its existing change detection. Cache only the additional behaviour inputs and derived outputs. |
| A separately maintained list for capability-omission logging | Use the same behaviour eligibility descriptions for construction and the once-per-load report. |
| Additional arrival exceptions based on clip duration | Keep the lead’s species-specific blocked-way exception and settle the timing conflict explicitly. |
| Building another destination and retry system for look-based walks | Submit one ordinary destination at a time to F2.2. Retain small candidate and visited-place records. |
| Changing same-species threat classification to protect calm acts | Leave combat and threat classification intact. Correct repeated event generation and interruption handling first. |

I would retain the server-owned act channel, bounded familiarity, visited-place ring, per-animal sleep calculation, shared loaded-line check and ownership ledger. Each serves a present player requirement or a named dependency of a later package.

## 7. Coverage and verification report

The replacements of weighted idle selection, the generic stand timer, the passive temperament, schedule-driven REST and plant-eater-only player looks are supported by the rulings. The existing deferrals for real herd coordination, company needs, feeding claims, greeting sound, wet-shake drops, head tracking and the Gallimimus import have named owners.

The outstanding coverage failures are concentrated in interrupted ownership, actual delayed meals, exhaustion, hunting opportunity, search behaviour, arrival looks, familiarity, the complete reload fixture and meaningful crowd acceptance.

I read the requested documents, inspected the relevant production and test sources, and checked the dependency classes using read-only commands. I made **no edits**, created no files, ran no Gradle tasks and launched no client. Runtime performance and GameTest results remain unverified. The urgent-stop and long-clip conflict requires an explicit lead decision before dispatch.

**May this plan be built once the corrections and the lead’s timing decision are incorporated? Yes.**