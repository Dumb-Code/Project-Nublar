# F2.3 second plan review

**Verdict — return the plan for corrections before dispatching builders.**

I read the [2,072-line plan](docs/superpowers/plans/2026-12-31-f2.3-behaviour-model.md) in order, then checked it against the lead’s answers, the first review, its rulings, the backlog, the mod at `c8758ba01`, and the installed SmartBrainLib 2.0.3 and Minecraft 26.2 classes.

The rewrite resolves several substantial problems from the first review. The remaining problems include compile failures, instructions that would trigger `NEEDS_CONTEXT`, and gameplay rules that contradict their own acceptance tests.

All line numbers below refer to the current plan. The correction paragraphs are proposed replacement text.

## 1. Blocking findings

### 1. L2 — The ledger still cannot identify every writer

**Lines 796–810, 848, 2027, 2036, 2071.**

Step 1 requires the builder to stop upon finding an unlisted writer. There are already such writers.

- `JD/WayBack.java:26–28` writes `WALK_TARGET`. `YoungGuard.java:383` and `LabHatchling.java:214` use it.
- `JI/util/LargeCarnivoreFight.java:76,134` writes and erases a walk target. Its remaining use in `PreyGameTests.java:1133` needs an explicit test-only disposition.

There is also a problem with line 801. SmartBrainLib's `ExtendedBehaviour` invokes `whenStarting` **before** the behaviour's `start` implementation. The stock random walk and attack-target setter make their writes afterward. The attack-target setter can also return without writing a new target.

A callback at the specified point cannot reliably record what was written.

**Correction**

> Add `WayBack` and its callers to the writer inventory. Give the homeward walk an owner. Identify the remaining test-only writers explicitly. For an SBL setter, begin its run before the setter runs and record the actual values immediately after its writes, using a local override where necessary. A setter that wrote nothing must not claim an existing value. Apply the same rule to erasure and delayed stops.

### 2. L3 — Stopping navigation does not cancel the movement already requested

**Lines 835, 844–846, 855–858, 1782, 2071.**

The rejection of finding 1 assumes that `OrderProgress.owner()` identifies all movement belonging to a walk. The code does less than that.

- `OrderProgress.begin:184–201` can replace the owner while continuing the same logical order for a nearby goal.
- `DinoMoveControl.drive:204–209` stores a pending movement request.
- `DinoMoveControl.tick:724–749` consumes that request separately from the navigation path.
- `FenceAwareNavigation.stop:559–563` stops navigation and its replan. It does not itself cancel the pending drive.
- Minecraft's `Mob.serverAiStep` runs navigation before the custom AI and movement control.

An old walk can therefore supply a step before the brain changes activities. The proposed release may remove the memory and path while leaving that step to execute.

`ChaseWalk.stop:137–147` also has order-ending work that needs the same replacement protection as its memory cleanup.

**Correction**

> At release, identify the order and pending movement that belong to the released walk. End that order, withdraw its path request and halt its pending drive before movement. Preserve a replacement walk, its order, path and drive, including a replacement at the same block. Guard all order-ending work in `ChaseWalk.stop`. Test movement in the interruption tick as well as the memory and path.

This can use the existing movement mechanisms. The first review's request for a separate record for every mechanism need not be reinstated.

### 3. L2–L3 — The partial-drink test requires settlement one tick before the specified settlement

**Lines 805, 844, 855, 1782, 2071.**

Line 805 settles consumption in `stop`. Line 844 explicitly leaves that stop to SBL in N+1. Line 855 requires the thirst increase to have happened already in N.

There is a second fault in the implementation instructions. `Drink.java:193–229` checks whether the animal can still drink, resets `ACTION_VARIANT`, and forgets water during its stop. By N+1 the animal may have moved or another action may have begun.

`RoundMeal.java:182–198`, `Eat`, `EatFromMeatFeeder`, `WalkToNearestFeeder` and `EatCarcass` also perform cleanup beyond the six named ledger values. Some consuming memories are set before the corresponding pose begins.

**Correction**

> Record consumption state independently of the pose, beginning when each consuming memory is written. On interruption, settle the earned amount through tick N exactly once, while the interrupted run's source and position are still known. Release its consuming memories and pose before movement. A delayed stop must preserve a newer action, variant, held place and remembered source. A run interrupted before consumption began earns nothing. Test a replacement action that begins before the delayed stop.

This retains line 855's stronger timing requirement.

### 4. L4–L5 — Two shared Java signatures cannot be used as written

**Lines 242–248, 887–888, 930–946.**

The installed SBL 2.0.3 `ActivityBuilder<T>` accepts the following list overload.

```java
behaviours(List<BehaviorControl<? super T>> behaviours)
```

The proposed `List<? extends BehaviorControl<?>>` is not assignable to that parameter. Java's generic list types are invariant.

The shared declarations also make `LadderGates.refresh` and `mark` package-private, although `JC/RefreshGates` and writers in other packages must call them.

**Correction**

> Use the following declarations consistently in the shared names, production implementation and test overrides.

```java
protected List<BehaviorControl<? super Dinosaur>>
        rungBehaviours(Activity activity);

public void mark();
public void refresh(ServerLevel level, long now);
```

Alternatively, route the two gate calls through public methods of `Dinosaur`, as permitted by the package rule.

### 5. L4 — The task requires a real REST activity before it exists

**Lines 888, 892, 907, 993, 1739–1741.**

L4 deliberately leaves all seven additional activity groups empty. The production REST group first exists in L6.

Nevertheless, L4 requires real REST activity in `DebugToolGameTests.aThirstyRestingAnimalShowsThirstAndRest` and `BodyRuleGameTests.theStatusBytesChangeOnlyWhenTheStatusChanges`.

The existing tests at `DebugToolGameTests.java:217–242` and `BodyRuleGameTests.java:625–645` rely on the old activity calculation. A real resting animal will still report IDLE under L4's new calculation.

The same migration has a second dependency. `TestSwimmer.java:62–65` selects `all.getFirst()` for its seeking-only mode. L5 makes `RefreshGates` the first CORE behaviour.

**Correction**

> L4 tests the nine activity ids with `TestRungs` and real available activities. Move the production REST assertions and their corresponding old-test rows to L6, and production FEED assertions to L5. State the temporary expected activity before each group exists. In L5, select `SeekBank` explicitly in the seeking-only `TestSwimmer`, independently of its list position.

### 6. D1–A2 — The intermediate idle-data migration breaks its wire test and its own stop rule

**Lines 732–747, 1199–1201, 1217, 1644.**

D1 extends the `IdleHabits` record but retains the old wire format.

`SpeciesProjectionBudgetTest.java:242–249` compares the shipped idle data with the decoded projection. Equality of the expanded record includes the new server-only fields, which the old codec cannot transmit. Its fixture at lines 409–414 also uses the old two-argument constructor.

The test is listed in A2, too late for D1.

A2 then orders a stop for *any* use of `IdleHabits` in an unlisted file. `SpeciesData.java` already has legitimate uses, as will A1's new act rules and tests.

**Correction**

> In D1 retain the legacy constructor until A2, and change `SpeciesProjectionBudgetTest` to compare the two fields carried by the old stream codec. Verify separately that the new server data is absent from the projection. In A2 inventory and migrate uses of the removed fields, codec and client picker. Unchanged server uses of `IdleHabits` are permitted. Remove the legacy constructor when its last old caller is migrated.

### 7. A4 — Deleting the roam leaves a test referring to the deleted class

**Lines 1247, 1283–1285, 1298–1308, 1751.**

`T/entity/dinosaur/ai/behavior/need/SoloHuntRoamBehaviourTest.java:13,20,27` reads three constants from the class A4 deletes.

The existing edge-of-land test is named `EdgeOfLandGameTests.aHunterAtTheEdgeOfTheLandLoadsNoChunk` at line 135. Its call to `Dinosaur.lookForPrey()` is at line 332.

There is also a loaded-land regression in the replacement. The current roam guards the whole area vanilla may read. In `SoloHuntRoamBehaviour.java:131–139`, a home enlarges that area by `ceil(reach / 2)` plus the adjacent-block allowance. The new rule guards only distances over 31 blocks. A shorter search with a home can already exceed the safe reach.

**Correction**

> Move the loaded-land calculation and its three unit tests into the stroll implementation in A3 or A4. Apply the guard before each vanilla position search, including its home adjustment and adjacent-block reads. Migrate `SoloHuntRoamBehaviourTest` in the commit that deletes the class. Retain `EdgeOfLandGameTests.aHunterAtTheEdgeOfTheLandLoadsNoChunk` on the new implementation.

### 8. A6 — Removing `FOOD_ITEM_RANGE` leaves three unlisted references and one obsolete assertion

**Lines 1378–1384, 1412, 1753.**

The following references remain outside A6's file list.

| Existing reference | Required treatment |
|---|---|
| `JN/EatCarcass.java:401` | Use the retained carcass range of 20 |
| `GT/BodyHitGameTests.java:686` | Change the meat-detection boundary fixture |
| `GT/SwimLake.java:222` | Give the cleanup search its intended explicit range |

`BodyHitGameTests.java:674–714` currently puts meat about 21.8 blocks above the animal's feet and expects hunting to be suppressed. The new vertical smell limit is 10 blocks. Merely replacing the constant defeats that test's existing geometry.

**Correction**

> Add `EatCarcass`, `BodyHitGameTests` and `SwimLake` to A6. Preserve the carcass and cleanup search extents independently. In the hunting test, prove that meat outside the new vertical limit does not suppress hunting and that otherwise identical meat inside the limit does.

### 9. A6 — The fair-share rule exceeds its own hard budget

**Lines 1388, 1410–1411, 1639–1640, 2072.**

The arithmetic is conclusive.

- 100 active looks at a minimum of eight columns require 800 columns per tick.
- The reduced-budget test permits 512.
- Dividing by the previous tick's request count also fails when 100 looks begin together after a tick with no looks.

The usual calculation of approximately 97,000 columns over a 45-tick clip is reasonable for 100 single-side looks. It does not establish that the proposed allocator observes either budget.

**Correction**

> Allocate the current tick's available columns among the current active looks, including new starts. Divide the remaining budget fairly and rotate the remainder. Never spend more than the level budget. At 512 columns and 100 active looks, each receives five or six columns. Report actual coverage and unfinished work. No look writes a result for unread ground.

## 2. Gameplay and lifecycle findings

### 10. L5 — `FoodFinds` cannot use the specified helpers, and the old start conditions defeat it

**Lines 64, 930–938, 953–963.**

The new `JD/FoodFinds` is in a different package from these helpers.

- `Drink.waterAround:124` is private.
- `GrazeScan`'s constructor and `foodsOf`, `randomColumns` at lines 63, 71 and 126 are package-private.

Neither class is authorised for change in L5.

More importantly, keeping the existing start conditions contradicts the usable-source rule.

- `WalkToPlant.java:40–45` refuses any feeder or item memory.
- `WalkToNearestFeeder.java:82–88` checks the food held but does not check the lid.
- The water and item setters end in one tick. They have no subsequent running approach in which line 938's `shouldKeepRunning` can revalidate the opportunity.
- `WalkToPlant.shouldKeepRunning:188–202` itself performs mutations, contrary to line 64.

**Correction**

> Authorise the required changes to `Drink` and `GrazeScan`, or keep their bounded readers in `JT` behind an accessible entry point. Use the common usable-source predicates for discovery, start and continued approach. Replace raw feeder and item memory exclusions where they suppress a usable alternative. Revalidate one-shot orders from the gate or walker while their approach continues. Keep discovery, retries and memory writes out of `shouldKeepRunning`.

### 11. L5–L6 — The REST gate can immediately reselect a recovered urgent animal

**Lines 943–944, 965–966, 994–1001, 1026–1027, 1842.**

Line 995 makes `IS_TIRED` independently sufficient for REST. Line 998 requires urgent recovery to be decided by live stamina and water fatigue only.

An urgent animal with no known source, recovered stamina and a latched `IS_TIRED` still satisfies branch (a). Branch (b)'s urgency exclusion cannot prevent that.

This is precisely the distinction made in ruling 10.

**Correction**

> An animal that swims or is getting up is not due for REST. Otherwise REST is due while `isWornOut()` is true, or, when neither need is urgent or harmful, while the tired memory or the voluntary sleep condition holds. A standing animal with a usable source retains FEED precedence. For urgent needs the latched tired memory alone never begins or prolongs recovery. Nonurgent recovery retains its existing full-stamina rule.

Change the coverage row at 1842 to include the live-exhaustion exception.

### 12. R6 and L6 — Diet loss and a changing prey list can leave the wrong hunt active

**Lines 704, 711–716, 1001–1007, 1016–1025.**

`SetHunting.java:20–23` requires `HUNTING` to be absent before it starts. Adding a diet condition there cannot remove an existing hunting flag. `Dinosaur.java:3233–3235` currently clears that flag for other reasons.

The new close-prey gate has two other problems.

- SBL's nearby sensor sorts its snapshot when scanning. The animals can move before the next gate refresh. Stopping at the first currently distant entry can hide qualifying prey farther down that snapshot.
- `SoloHuntingBehaviour.java:65–86` caches its last judged visible list. The new close-prey branch must explicitly handle that cache and the existing start restrictions.

The sleep-window branch also omits the express exclusion of an animal already eating or drinking.

**Correction**

> Clear the existing hunting flag and pending prey when capability or diet no longer permits hunting. Apply the common live eligibility checks in both hunting branches, including the consumption exclusion. Select the nearest currently qualifying close prey from the sensor snapshot without relying on its old distance ordering. Recheck the selected prey before beginning pursuit, independently of the ordinary hunt's last-judged cache. If it fails, cancel the opportunity and return to rest.

Line 1016 should require eventual pursuit only in the positive pursuit cases. Several listed cases expressly forbid it.

### 13. L5 — The five-tick refresh and exact search phases need a common due rule

**Lines 67, 937, 945–947, 1642, 2039.**

`SensorSpread.java:35` calculates a scan phase using `gameTime + entityId + 1`. `WalkToPlant.java:102–104` latches its due state using `gameTime + entityId` modulo 40.

Checking an exact search phase only from a separately phased five-tick refresh can miss that phase indefinitely. Moving the search into a gate must preserve the existing due latch and budget retry.

SBL's `ExtendedSensor.afterScanning` also holds a callback. Installing a later callback replaces the earlier one. A5's somebody pass must preserve L5's gate mark and any instrumentation.

**Correction**

> Discovery retains its own per-animal due time or latched due state. A due search remains due until its bounded attempt can be made. A gate refresh cannot lose a search by missing its exact phase. Compose the existing scan actions into one callback per sensor. Test both sides of the activity decision and a due search delayed by the work budget.

### 14. A4 — The rewritten HUNT list removes climb-out exclusivity again

**Lines 935, 993, 1289–1290, 1762, 2070.**

L6 puts climb-out, hunt start and roam into one `FirstApplicableBehaviour`. A4 moves the hunt start outside that group.

The proposed guard refuses hunting only while the dinosaur swims **without a path**. `ClimbOutOfWater.java:62–76` obtains a path while the climb is still running. The separate hunt start can then run alongside it.

The climb also starts navigation directly. Its stop at lines 88–104 deliberately preserves that path. It has no ordinary owned walk target for L3's release rule.

**Correction**

> Keep climb-out as a group child. While it owns the active climb, no separate hunt start or incompatible movement may begin. On departure from its activity, cancel its direct navigation only if it still belongs to that climb. Preserve the existing ordinary completion behaviour. Test prey appearing after the climb has obtained a path and a higher activity replacing that path.

Keeping climb-out outside CORE is a valid simplification. The present A4 arrangement still needs this protection.

### 15. A1–A2 — The act key, fallback and clip tests disagree

**Lines 206, 343, 389, 737, 1119–1122, 1146, 1158–1159, 1204–1206.**

There are three independently reproducible conflicts.

1. `Act.key()` and D1 say that all three looks have no key. The chance table assigns `look_around` a chance of 0.5. The keyless rule gives it zero.
2. A1 requires a left-then-right fallback for LOOK_AROUND. The Gallimimus test expects exactly three playable acts, while the new fallback would make LOOK_AROUND available too. A2 describes only a single selected clip.
3. The shipped Parasaurolophus `stood_idle` is a looping clip with bones and no declared length. `DinoAnimationLengths.java:101` cannot supply an ordinary finite length for it. `TwoLegs.java:37–55` already handles its timed middle hold.

The instruction to report every difference from the species table as `NEEDS_CONTEXT` also confuses species-level availability with the clips of individual skin models.

**Correction**

> Only LOOK_LEFT and LOOK_RIGHT have an empty key. LOOK_AROUND has `look_around`. Distinguish direct clips from playable composite acts. A missing direct LOOK_AROUND uses one decision followed by its two side clips, with the combined duration used for fitting. The Gallimimus has three direct acts and the applicable composite fallback. TWO_LEGS checks both transitions and the presence of a usable looping `stood_idle`, whose hold is 100 ticks. Compare each species table entry with the union of its models, and test each actual model separately.

### 16. A1, A4 and A7 — The urgent search has three different stop rules

**Lines 1129–1141, 1162, 1207, 1276, 1292–1293, 1299–1305, 1434–1441, 1990.**

This is the first of the lead's three latest rulings.

The plan currently allows all of the following.

- A somebody reason wins over the required need look.
- An urgent search may add a sniff.
- A new arrival always gives both sides and possibly a repeat.
- A4 draws 40–100 ticks, while its introduction says the stop lasts as long as its one look.
- The ten-tick act phase can delay the start of that look.

The lead's last answer specifies one side per urgent stop, alternating between stops, with the stop lasting until the look finishes.

**Correction**

> A search stand uses the search rules before the calm and somebody rules. An urgent stand begins its one NEED look immediately. The first side is drawn once, and successive completed urgent stands alternate sides. Its stop lasts through that whole look, including the blend. No other look, repeat, arrival substitution or optional act is added to that stand. A7 scores the same observed side for the next walk. A nonurgent search uses its two NEED looks for the same purpose. The ordinary two-sided arrival rule applies to calm arrivals.

Use the same elapsed-time rule in lines 1299, 1304 and 1305. I read the lead's wording as making the completed look the end of the urgent stop.

The fed Triceratops control at line 1303 must also change. The table at line 396 and its shipped clips give that species **no scratch**. Use a supported calm act for the fed Triceratops, or a scratch-capable species for that control.

### 17. A1 and A5 — Several adopted act conditions are missing from the executable rules

**Lines 1125, 1134, 1146, 1152, 1160–1179, 1330–1336, 1965.**

The lead retained rows 2–9 of `06-acts-with-a-reason.html`.

- Row 2 requires the danger to be gone after a startle. Merely ending the startle clip does not establish that.
- Row 4 accepts grass **or adjacent plants**. `ActFacts` carries both, but line 1152 uses grass alone.
- Row 9 requires 30 seconds of stillness for a scratch. The common 400–600-tick opportunity can select it at 400.
- HEAD_TILT requires a stationary visitor. The supplied somebody facts omit its movement state, although A5 records it.

There is also a remaining familiarity fault. The eight protected entries can include an animal that moves from twelfth to thirteenth nearest while staying in range. A pass that reads only the nearest twelve can treat it as absent, defeating the claimed continuous-presence guarantee.

**Correction**

> Require departure of the danger for the post-startle look. Accept grass or adjacent diet plants for a plant eater's ground sniff. Apply the 600-tick minimum to scratch within the relaxed-act decision. Supply the visitor's movement state to HEAD_TILT. Refresh the presence of existing familiarity entries before applying the twelve-candidate limit to new visitors. Preserve a failed decision and an unfinished follow-up across passes.

### 18. A5 — The named run-gait references do not answer the startle question

**Lines 1321, 1325, 1341, 1347, 1360, 1991.**

**The existing server threshold method is `FootSteps.leastRunBlocksPerTick(double strollModifier, double runModifier, double attribute)`, at `JD/FootSteps.java:172–180`.**

The actual comparison is in `FootSteps.chooseLegs:143–153`.

```java
way > this.leastRunBlocksPerTick()
```

`FootSteps.ownWay:195–200` obtains the animal's own movement and excludes dead, no-AI and swimming animals.

There is no existing general public boolean method that answers this question for an arbitrary dinosaur.

- `Dinosaur.sprints():746` explicitly documents that leg speed does not decide its result.
- `DinoMoveControl.isSprint():274` reports the sprint state.
- `RunGait` decides sprint permission and chase persistence.
- `GaitMix` calculates a continuous animation blend.

The other half of the change concerns `DinoOneShots.isThreat:83–88`. It presently lacks the observing dinosaur needed for the same-species comparison.

**Correction**

> Expose the existing `FootSteps` run-speed comparison through a server method on `Dinosaur`, using the other animal's own forward movement, fastest stroll modifier, run modifier and movement-speed attribute. Reuse the existing threshold. Pass the observer to the threat test. Check the same-species case before the general carnivore case. Only a running approach by its own species counts. Preserve the existing other-species, hostile-mob and player rules.

The approach check should continue to mean entry into the startle distance. Filtering a walking neighbour out of `StartleWatch` and then treating it as a new arrival when it accelerates inside the radius would change that meaning.

### 19. A6 — The far-memory rule still lets an unusable near source displace a useful one

**Lines 936, 962, 1382–1390, 1401–1409.**

`NearestFeederSensor.java:56–61,74–77` can remember a nearer feeder that holds food without establishing the new open-lid requirement.

Line 1384 writes a near result before considering the far memory. A shut near feeder can therefore replace an open far one.

For items, `Dinosaur.canTargetFoodItem:2634` does not itself establish the lab-home check. The existing sensor adds it separately at `Dinosaur.java:3049–3051`. Line 1390 checks only life and displacement for the item at completion.

**Correction**

> Prefer a nearer usable source. A shut, empty, failed or otherwise unusable near source cannot displace a usable remembered one. At each preservation and completion check, apply the current loaded-land, diet, home, failed-goal and usability tests to the actual current position. Preserve the drinking source lock. For the surface column use the block below the WORLD_SURFACE height, as the existing plant reader does.

### 20. A8 — The blocked-way rule can restart a route belonging to a departed activity

**Lines 1475–1484, 1492–1502, 1992, 2069.**

The central route-first decision is correct. Three surrounding rules defeat it.

- SEARCH is permitted at line 1476. A4 uses SEARCH in HUNT. Ruling 10 expressly excludes hunting even before there is an attack target.
- `StuckLadder.askPath:585–596` serves both an ordinary retry and the last search. Line 1477 catches both, while line 1478 excludes the last search.
- Line 1484 starts the retained way after any cut. A cut caused by FIGHT, AVOID or an order replacement must discard the old way under L3.

**Correction**

> Apply WAY looks only to eligible surviving orders outside HUNT, FIGHT, flight, swimming and following. Intercept ordinary retry paths only when `isLastAsk` is false. A transient interruption resumes the retained path or run only while its original order and owner remain current and eligible. A replacement order or departure from its activity discards the retained result. The route search alone decides the side and route.

Add the corresponding excluded HUNT and flight cases to line 1498. Its current chase case covers only part of the exclusion.

### 21. A8 — The dead-end back-out and the plant approach clock are in different code from the proposed hooks

**Lines 1471–1472, 1478, 1481–1482, 1496–1499.**

The existing dead-end reversal is not confined to `StuckLadder.startRun`.

- `AnimalWalk.beginsWayOut:1074–1094` initiates a separate back-out.
- `FenceAwareNavigation.tick:458–476` and `WalkPlanner` advance that mechanism.
- `StuckLadder.tick:243–267` recognises navigation already backing out.
- `DinoMoveControl.tick:748–749` chooses a step before running the stuck ladder.

The existing `BackOutGameTests` fixture at lines 1069–1072 also uses a direct target and path. It does not itself establish the ledger ownership A8 demands.

Finally, `WalkToPlant.java:188–225,237–239` uses an idle-tick counter for part of its retry logic. Adding ticks to a deadline does not pause that counter.

**Correction**

> Add the actual dead-end reversal entry point and its owning navigation files to A8. Hold the reversal before its first movement and resume the retained reversal after the required looks. In the acceptance fixture, establish an eligible owned walk. Pause the plant approach's idle and retry counters as well as the carcass and stroll deadlines. Apply elapsed look time once, using the difference since the preceding update.

### 22. A7–A9 — A shallows exit can be displaced by the ordinary next-walk rule

**Lines 1433–1439, 1533–1537, 1543–1550.**

A7 draws and scores the next walk whenever a stand begins. A9 requires the next walk after the wade stand to be a dry exit.

An arrival look can therefore choose a different destination or extend a wade beyond its stand. The immediate interruption rules also need to terminate any act that would prevent the wade from ending.

The first review expressly required an interrupted-exit test. The listed displacement test interrupts the stand, and the lost-walk test interrupts entry. Neither interrupts the dry exit after it has started.

**Correction**

> A wade stand permits fitting calm acts. Its next walk is reserved for the dry exit and cannot be replaced or prolonged by NEXT_WALK selection. End the wade and its blocking act immediately on the specified interruption conditions. Test interruption after dry-exit movement has begun, including release of the journey limits and survival of the replacement order.

## 3. Other unmet lines and incorrect acceptance tests

### 23. R3 — The bite timing change must preserve the mod's target test and stop a batch when consumption ends

**Lines 595–604, 611–618.**

`BiteAttack.java:28–34` uses the mod's `canBite` and follow-through distance. Calling its target test SBL's risks replacing an existing gameplay rule.

`RoundMeal.bite:168–179` can finish the meal after any piece. A late tick's batch must observe that result before landing the next due bite.

**Correction**

> Retain `BiteAttack`'s current target and follow-through test and its existing cooldown. Apply the once-due rule to timing only. In a catch-up batch, stop immediately when a bite finishes the meal or the next piece cannot be consumed. Test a late tick whose first due piece exhausts the source.

### 24. L7 — The remaining nap acceptance from review 1 is missing

**Lines 1054, 1065–1067, 2047.**

The adult-first calculation and the worked examples now agree. Review 1 additionally required a multi-window schedule whose longest window changes. The listed equal-window, wrapped-window and fixed Tyrannosaurus examples do not exercise that change.

The fixed `4,500–7,500` interval also bypasses the configurable `baby_nap_ticks` when its value changes.

**Correction**

> For the exact diurnal adult schedule, centre the configured nap at tick 6,000. Its default interval is 4,500–7,500. Add a multi-window fixture in which the longest window changes and assert both the selected adult gap and the extension of the selected sleep.

### 25. T1 and V1 — The reroll count lacks an observation point, and the client scene misses one changed value

**Lines 1565–1573, 1662, 2051.**

T1 authorises only `GrowthReloadGameTests.java`. The relevant `CloneRoll` entry points at lines 115–136 are static and expose no call counter. The test cannot establish that the number of calls was zero merely by comparing the resulting values.

V1 now correctly uses one Velociraptor throughout. It verifies changed health and speed, but does not require its changed effective idle data to be demonstrated before checking persistence.

**Correction**

> Authorise a scoped test observation point at the actual `CloneRoll` entry used by the animal. Prove the observation point with a positive control, then require zero rolls throughout reload, save and load. In the integrated client scene, demonstrate a stroll or look selected from the changed idle data on the same Velociraptor, alongside its changed effective health and speed.

### 26. M1 and P1 — The measured decision time omits work added by the package

**Lines 233, 490–498, 1471, 1608, 1632–1646.**

The brain timing ends at the start of `DinoMoveControl.tick`. L3 runs `afterBrainTick` at that very point. A8 adds work deeper inside movement control and navigation.

The statement that everything added runs inside the three measured spans is therefore false. In particular, an implementation can make activity release or blocked-way handling expensive without that cost entering the decision-work comparison.

There is a separate acceptance discrepancy. M1 line 506 requires every hungry animal to eat and drink. P1 line 1608 says it retains that proof and introduces a 90% drinking threshold for the same scene.

**Correction**

> Include the added release, movement-control and blocked-way decision work in non-overlapping measured spans. Use corresponding measurement boundaries for the baseline and final builds. Report the components and their sum. Retain the hungry scene's requirement that every animal eats and drinks. Apply the 90% drinking threshold to the search scene, and state the required share of look discoveries separately for each scene.

### 27. The dispatch rule still omits instructions needed by individual builders

**Lines 7, 62, 1147, 1283–1285, 1428, 1644, 2053.**

The builder receives only the named portions of the plan.

- A2's projection-size measurement appears in Performance and size, which A2 does not receive.
- A4 gives `StrollRules.draw` its searching behaviour and tests that method, but omits `JB/StrollRules.java` from the change list.
- A1 explicitly makes arrival events pick nothing until A7. A7 omits `JB/ActRules.java` and its corresponding tests.
- The L5 helper access, A4 deletion and A6 range migrations above create further file-list stops.

**Correction**

> Include every applicable performance row and every prerequisite rule needed by a task in its brief. Add `StrollRules.java` to A4 and `ActRules.java` and its tests to A7. Apply the file-list corrections identified in this review before dispatch. Treat an unlisted use of an API being removed as a stop, rather than an unchanged legitimate use of a surviving API.

### 28. The coverage tables contain stale task assignments

These are the rows where the stated coverage would cause the wrong task to be checked or an acceptance to be missed.

| Plan line | Problem | Corrected text |
|---|---|---|
| 1739–1740 | Production REST byte asserted before its rung exists | L4 for synthetic activity and FIGHT, L5 for FEED, L6 for REST, L8 for the final status presentation |
| 1751 | Omits the unit test of the deleted roam | A4 migrates both `EdgeOfLandGameTests` and `SoloHuntRoamBehaviourTest` |
| 1752 | `StartleWatchTest` marked entirely unchanged despite the new approach classification | A5 retains its approach tests and adds the same-species running-entry cases |
| 1830 | Scavenging attributed to L6's HUNT rung | L5 for the carcass opportunity and meal, L6 for hunting |
| 1842 | Urgent REST exclusion omits the exhaustion exception | L5–L6, with the live-exhaustion and standing-known-source exceptions |
| 1965 | All adopted act rows attributed only to A1 and A2 | A1–A2 for selection and playback, A5 for visitor facts, A7 for arrival looks, A9 for wet shake |
| 1990 | Urgent search attributed only to A1 and A4 | A1, A4, A6 and A7, including the single observed side used for search and walk selection |
| 2038 | Climb-out coverage ends at L5 | L5, L6 and A4, including the final HUNT list |
| 2053 | Claims complete builder briefs | Add the task-specific performance and migration instructions identified above |

## 4. The three latest lead answers

| Lead answer | Right in the plan? | Result |
|---|---|---|
| One alternating side per urgent stop | **No** | A1 and A4 state the main rule, but somebody priority, the additional sniff, A7's arrival and repeat rules, and the competing stop durations can override it. |
| Own species startles only at a run | **No** | The intended classification is written correctly. The named references do not supply the required gait decision. Use the `FootSteps` comparison described in finding 18. |
| The route search decides and the look follows the found way | **No** | The principal decision is correct. The current implementation instructions still admit HUNT, include the last search, and can restart a discarded route. The separate dead-end reversal also lacks its hook. |

## 5. Check of the six rejected findings

| Plan line | Rejection | Assessment |
|---|---|---|
| 2067 | 28 — rerunning baseline failures | **Consistent with line 46.** This is a stated lead procedure, not a claim that can be established from Java. Retain the exclusion and affected-test reporting. |
| 2068 | 4 — standing exhaustion with a known source | **Correct.** Ruling 10 supersedes the first review. `Dinosaur.java:3105–3119` also puts the consumption opportunities before rest. |
| 2069 | 18 — giving the retry a preferred side | **Correct.** The lead expressly reversed the earlier rule. Keep the search responsible for route selection. |
| 2070 | 13 — climb-out in CORE | **Partly correct.** Keeping the grouped implementation avoids the proposed CORE problem. A4 subsequently removes the exclusivity on which the rejection relies. |
| 2071 | 1 — additional ownership records | **Partly correct.** A separate ledger slot for every sensor memory is unnecessary. The existing order owner does not identify all pending movement, and existing stop methods can erase sensor memories. The required protection remains. |
| 2072 | 27 — the old 8,192-cell calculation | **Correct for the superseded search algorithm.** The column search changes the arithmetic. The replacement allocator still violates its own reduced-budget acceptance. |

## 6. All 28 findings of review 1

A **Yes** means that the accepted requirement, including its ruling in `10`, is now adequately specified. A **No** includes a partial correction that still permits the original fault or omits an expressly accepted acceptance condition.

| # | First-review finding | Right now? | Evidence in the revised plan |
|---:|---|:---:|---|
| 1 | Ownership of shared writes and movement | **No** | 796–810, 844–846, 2071. Missing writers, callback timing and pending movement. |
| 2 | Partial drink on interruption | **No** | 805, 844, 855. Settlement timing and replacement cleanup disagree. |
| 3 | Getting up after an activity cut | **Yes** | 948–950, 964–968. CORE get-up and the FEED guards move together. |
| 4 | Exhaustion as amended by ruling 10 | **No** | 943–944 are correct. Branch 995 still permits the stale tired memory to decide urgent recovery. |
| 5 | Nearby prey waking a hungry sleeper | **No** | 1001–1007. The principal branch exists, but live eligibility, stale ordering and cancellation remain incomplete. |
| 6 | Shared need search for a hunter | **Yes** | 1288–1295, 1408. Shared implementation and the water-discovery acceptance are present. |
| 7 | Clip durations and urgent stops | **No** | 1126, 1140, 1276, 1293, 1304, 1434–1441 conflict. |
| 8 | SBL activity lifecycle and ladder tests | **No** | 885–906 correct the lifecycle and pair tests. The shared list signature at 242 remains incompatible with the builder. |
| 9 | Package cycle and forward API dependencies | **Yes** | 204–215, 286–295, 737. `Act` is in `api.animation`, and the search overload is introduced later. |
| 10 | Old idle-data callers and registration | **No** | 1195–1201 identify the original callers and registration. The intermediate wire test and line 1217's stop condition remain defective. |
| 11 | Different walk-setter lifetimes | **No** | 801–804, 817, 848. Ownership is described, but the stock callback and terminal look cleanup remain unreliable. |
| 12 | FEED discovery and usable opportunity | **No** | 935–938. Existing start requirements and one-shot lifetimes defeat the common predicate. |
| 13 | Climb-out exclusivity | **No** | 935 and 993 preserve grouping. A4 at 1289 removes the relevant exclusivity. |
| 14 | Gate invalidation and sensor timing | **No** | 937, 945–947. Due-state preservation and composed scan callbacks remain unresolved. |
| 15 | Smell boundaries and preserved memories | **No** | 1378–1390. Unusable near sources and incomplete revalidation remain. |
| 16 | Two arrival sides and preserved walk length | **Yes** | 1433–1441. The ordinary arrival and long-clip exceptions follow ruling 10. The urgent override is covered by finding 7. |
| 17 | Successive walk legs and energy | **No** | 1245–1250, 1261. Successive legs and the energy factor are present. The moved loaded-land guard is insufficient. |
| 18 | Blocked-way recovery as amended | **No** | 1475–1484. Exclusions, cancellation, approach clocks and actual back-out remain incomplete. |
| 19 | Skipped meal and drink ticks | **Yes** | 599–618. The next-due mechanism, zero-delay protection and real skipped-tick tests are present. Preserve the existing bite termination rule. |
| 20 | Test animals, capabilities and activity bytes | **No** | 889–907. `RecordingRaptor`, `JUMPERS` and omission logging are corrected. Real REST assertions are scheduled too early. |
| 21 | Random gene exclusion and tuning | **Yes** | 170–177, R5. Separate percentages, dependent trade-offs, common refresh and the specified factors are supplied. |
| 22 | Baby naps and sleep windows | **No** | 1054–1067. The calculation is corrected, but the accepted changing-longest-window test is missing. |
| 23 | Stable familiarity | **No** | 1330–1333. A continuously present tracked visitor can fall outside the twelve-candidate pass. |
| 24 | One draw, reason lifetime and act eligibility | **No** | 1125–1152. The draw bookkeeping is improved. Search precedence and several adopted eligibility conditions remain wrong. |
| 25 | Shallows exit | **No** | 1533–1550. The normal exit exists, but the interrupted-exit acceptance and next-walk precedence are missing. |
| 26 | One animal throughout no-reroll acceptance | **No** | 1565–1573, 1662. The same animal is specified, but the roll count lacks an observation point and the integrated scene misses changed idle behaviour. |
| 27 | Complete cost measurement and fair work | **No** | 494–498, 1388, 1608, 1632–1640. Both crowd sizes are present. The allocator and timing boundaries remain wrong. |
| 28 | Complete specification for each builder | **No** | 7, 1217, 1283–1285, 1428, 1644. Applicable instructions and required file changes are still outside some briefs. |

**Result — 6 Yes, 22 No.** Several of the No entries have most of their original correction in place. The remaining defects are specific enough to correct in the existing document without another design round.

## 7. Verification report

- Read the complete plan in order and checked the supplied handoff documents, relevant backlog entries and Java rules.
- Checked the production and test sources, shipped animation metadata, SmartBrainLib 2.0.3 and Minecraft 26.2 using read-only searches, source reads and class inspection.
- Checked the six rejection rows individually.
- Changed no files. Ran no Gradle tasks and no client. The compile and gameplay findings are based on source and signature inspection, without an executed build.

**May this plan be built? Yes after these corrections.**