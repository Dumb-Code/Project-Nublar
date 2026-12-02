# Assumption audit: every verdict in the dinosaur AI and pathfinding notes (2026-12-01)

Scope: the reasoning behind each DO, DEFER, REJECT and CONFIRMS call in the four research notes, the earlier-report rejections that the inventory lists, and 16 statements made in chat. Source checks belong to the fact-checker; `verification.md` did not exist when this audit was written, so no source check is reused here. Nothing was built, run or measured. No art, model or animation file was opened (the brief forbids it), so every "clip check" below is still open.

Checkout: `m1/fossil-to-egg`, HEAD c0716fc. Abbreviations as in `plan_and_code_inventory.md`: BL = `docs/plan/engineering-backlog.md`, HM = `docs/dinosaur-hitboxes-and-movement-design.md`, HS = `docs/superpowers/specs/2026-10-08-herd-movement-redesign.md`, PB = `docs/performance-baseline.md`, SOC = `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/`. Note ids: P = pathfinding note, R = steering note, A = creature-AI note, W/N = platform note "works with a small fix" / "needs replacement", E = earlier report, S = chat statement.

Premise classes: FACT (checked; source named), SCALE, ASSET, PLATFORM, COST, PRIOR (earlier verdict), LEAD (D-number or spec line).

---

## 0. Facts checked for this audit (the stress tests below use them)

Code (read at HEAD c0716fc):
- **Evaluation cap.** `DinoGroup.MAX_EVALUATIONS_PER_TICK = 10` is a `static final` (SOC/DinoGroup.java:57), per herd (`tryEvaluate` resets per herd per tick, :886-896), not a config key, with no server-wide cap. `HerdMoveControl.cadence(n) = max(2, ceil(n / 10))` (SOC/HerdMoveControl.java:771-774). Cadence: 2 ticks at 20, 5 at 50, 10 at 100. Between evaluations a member keeps its last 30-degree heading (javadoc :33).
- **Every-tick work is not capped.** Each member, every tick: `bodies.indexOf(uuid)` (a linear UUID scan, HerdBodies.java:113), the guard's `blockerAt`, the unstack test `crowdedBy`, and in `moveToward` `nearestAhead` and `freeTo` (HerdMoveControl.java:704-705, 860-861). Each is one pass over all members (HerdBodies.java loops at :176, :197, :213, :278, :294, :311). Arithmetic: about 4 passes × n members × n mates = about 1,600 pair checks per herd per tick at 20, 10,000 at 50, 40,000 at 100. Each evaluation adds 12 headings × 2 to 3 passes (`crowder`, `maskedSpeed` → `nearestAhead`, `anyWithin`), so 10 evaluations add about 7,000 at 20, 18,000 at 50, 36,000 at 100. Time per check: not measured.
- **Fallback paths.** `FallbackBudget.PER_TICK = 2`, `COOLDOWN_TICKS = 60`, per herd (SOC/FallbackBudget.java:15-16). Each waiting member asks every tick; `queue.contains` plus a position walk make one request O(queue), so a jam of q members costs about q² UUID compares per tick. Followers farther than `JOIN_PATH_DISTANCE = 12` from the trail, stuck followers and some graze moves use it (FollowFormation.java:70, 280, 307, 350, 514, 603).
- **Per-member searches that exist today.** `SetWalkTargetToWaterSource`, `WalkToNearestFeeder`, `SetWalkTargetToFoodItem` (each member), SBL `FollowParent`, `SoloHuntRoamBehaviour`, plus the fallback paths. SmartBrainLib 2.0.3 `MoveToWalkTarget` (read from the 2.0.3 jar): `createPath` in `checkExtraStartConditions`; if null, a second search to a `DefaultRandomPos` point; a re-path when the target moves over 2 blocks; on a vanilla stuck stop it clears `WALK_TARGET` and keeps a 0-39-tick cooldown, so the behaviour that set the target sets it again and the same search runs again.
- **Snapshot.** `GroupManager.bodiesOf` refills the herd snapshot once per tick (HerdBodies javadoc line 11).
- **Debug draw cap.** `HerdDebugVisuals` draws at most 600 particles per draw (inventory, SOC/HerdDebugVisuals.java:54-58).
- **Turn.** `Dinosaur.MAX_TURN_PER_TICK = 10F`, one global constant; `Dinosaur.setYRot` → `TurnEasing.yawStep(delta, previousRate)` (Dinosaur.java:1095-1108). It takes no speed input.
- **Play rate.** `MovementGait.MIN_ANIMATION_SPEED = 0.2`, `MAX_ANIMATION_SPEED = 2.0` (MovementGait.java:57-58). Its javadoc says the Velociraptor walk plays at about 0.25 when it grazes.
- **Restart.** Groups are not saved (`GroupManager` weak map). `JoinGroup` reach is `24 + 2 × width` (Gallimimus 0.80 box: about 25.6 blocks), cooldown 40 ticks groupless, 200 in a group (JoinGroup.java:39-43, 71).
- **Herd size in data.** `group_size_max`: Gallimimus 20 ("the herd GameTest value"; F2.5 returns it to 6-12, BL:4894), Triceratops 6, Velociraptor 6, Brachiosaurus 5, Dilophosaurus 3, T. rex 2. BL:3211: herd size = `group_size_max × (1 + gene %)`. D106: a group above its maximum splits.
- **Measurement tools that exist.** Vanilla profiler sections `pathfind` (PathNavigation.createPath, line 153) and `push` (LivingEntity.aiStep, line 3144); mod section `herdMove` (HerdMoveControl.java:689); `HerdTimings` average and worst ms over 600 ticks, shown by the Debug Stick; `FallbackBudget.mostGrantedInOneTick()`; `HerdGameTests.countPathStarts` (HerdGameTests.java:1338); spark (D417) and JFR (D415) per the plan. Every herd GameTest runs 20 or fewer animals. No test, load profile or fps gate has one herd of 50 or 100.

Minecraft 26.2 classes (read through the lookup server):
- `LivingEntity.pushEntities` queries only the entity's own bounding box (`getPushableEntities(this, getBoundingBox())`). Cramming: when more than `maxEntityCramming − 1` non-passenger pushables overlap the box, a 1-in-4 roll per tick deals 6 damage. `EntitySectionStorage.forEachAccessibleNonEmptySection` visits the 16-block sections that the box, grown by 2 blocks, touches. So one push lookup costs the number of entities in 1 to 8 sections around the body.
- `PathNavigation.doStuckDetection` uses `mob.getSpeed()`; when the herd guard sets speed 0 the threshold is 0 and vanilla never reports stuck (also HM:579).
- `PalettedContainer.copy()` exists (line 299).

Plan (by line):
- BL:4578-4580 already plans a **per-level path counter** `ai.path_budget_per_tick` (default 4, estimate) for need walks, with a queue to the next tick. Herd paths use the hitbox design's split (2 fallbacks per herd per tick, 1 large-species path per herd per tick).
- BL:4597-4600 already plans a **per-level change map**: last change time per chunk for block place, block break, item join and feeder slot change. It sets early retries only.
- BL:5279-5282 (F2.6): a flee species writes `AVOID_TARGET` for 100-200 ticks, walks to a point 16 blocks away, and picks a new point on arrival or every 20 ticks. This is per animal. BL:4936: "A startle on a flee species writes the herd alarm, so one startled animal moves the herd."
- BL:4807 herd area: by the formula (6 × graze-square area per animal, graze spacing 4.2), 27.4 for 20 is a radius (my arithmetic gives about 26; inventory contradiction 12 is open). Radius scales with √n: about 43 at 50 and about 61 at 100. Area: about 2,400, 5,900 and 11,800 blocks².
- HM:554-557: the trail grows with the column, never below 128. The leader's gather rule ignores followers past 48 blocks. BL:4793: at most 3 abreast. BL:4795: loaded legs of at most 24 blocks.
- PB: fps gates exist only for 20 Gallimimus and a Dilophosaurus herd of 10. Load A = 20 in one herd. Load B = 100 in five herds (BL:6604-6605). HM:815 scales herd AI linearly: under 1 ms for 20, about 5 ms for 100.

---

## A. Verdict table

Survives = does the verdict hold at herd sizes 50 and 100, with several herds near one player, for the largest and the smallest body, in a pen and in open world, on client and on server, and in a reduced form.

### A.1 Pathfinding note (P1-P25 and its fit table)

| id | verdict as given | key premise and its class | survives the stress test? | corrected verdict | one-line reason |
|---|---|---|---|---|---|
| P1 | DO (centred on-demand clearance, column cache; already planned) | On-demand test, no stored state (FACT: vanilla evaluator per node). Cost w×w×h per node (COST) | Yes. Herd size does not change the leader's one search. Largest body costs most per node; the column cache is the planned answer | STANDS | Correct; cost per species is measured by the BH.1 item (BL:6611-6614). |
| P2 | DO (node cap, partial path; vanilla) | Vanilla caps and returns best-so-far (FACT, platform §1) | Yes. A cap of 200 can cut a 24-block Brachiosaurus leg short; BL:4906 already orders that check | STANDS | Already vanilla and planned. |
| P3 | DO (one search per herd; soft cost for narrow passages) | "Followers trail, so search load is constant in herd size" (SCALE, partly false) | Only for steady travel. Fallbacks (2 per herd per tick), need walks, flee and graze fallbacks are per member (§0) | STANDS BUT REWORD | One leader search per herd is right for travel; it does not make total search load constant (see S1). |
| P4 | DO (finite wall malus scaled by width) | "Extra reads: the ring the footprint scan already touches" (COST, wrong for wide bodies) | The ring lies outside the footprint: for a 4-wide body, 20 more columns per node; adjacent nodes' cached footprints cover part of it | STANDS BUT REWORD, NEEDS A MEASUREMENT | Keep it finite and small, but its cost for the Brachiosaurus is new reads, partly cached; measure nodes and ms per search with and without (BH.1 `pathfind`). |
| P5 | DO (path-traversable property test) | Test only (FACT) | Yes | STANDS | No runtime cost. |
| P6 | DO (bucketed scenario set) "in the unit-test tier" | Evaluator runs without a live server (PLATFORM, unverified) | `WalkNodeEvaluator` needs a `Mob` and a `PathfindingContext`, so it needs a bootstrapped game | STANDS BUT REWORD | Run it as GameTests (server tier, offline), not unit tests; the evaluator needs a mob and a level. |
| P7 | DO (soak test) | Test only (FACT) | Yes, but "mixed herds" at today's 20 hides the herd-size cases | STANDS, extend | Add one herd of 50 and one of 100 to the soak. |
| P8 | DEFER (global search budget, short/long queue) | "Vanilla has no global budget" (FACT) and "the only missing piece" (wrong: plan) | BL:4578 already plans a per-level counter for need walks; herd fallback, leader and flee paths are outside it. With 5 herds, up to 10 fallbacks per tick; at 100 flee is unbounded | STANDS BUT REWORD | Do not build a new queue; the open question is whether herd and flee paths share the planned counter (D297, pending, lead). |
| P9 | DEFER (short repair path) | LEAD D298 pending | Unchanged by herd size: followers do not use it (BL:4584) | LEAD DECISION — DO NOT REOPEN | Default "keep the full re-path" stands until BH.1. |
| P10 | DEFER (tie-break larger g, octile) | Gain unmeasured (COST); needs own `PathFinder` loop (PLATFORM, FACT: `findPath` private) | Yes | STANDS | Only the leader's search, so herd size does not change it. |
| P11 | DEFER (node pool) | Allocation per search (COST) | Yes. The JBP checklist also says not to pool small objects without a measurement | STANDS | JFR allocation profile first. |
| P12 | REJECT (hierarchy) "needs dirty regions per block edit" | "Rebuild after every block edit" (PLATFORM, overstated) | The plan already pays for a per-chunk change map (BL:4597). The real limits: journeys are 24-block loaded legs, so long searches do not occur; fast "no path" is covered by the failed-target ring and the 6,000-block fill. Herd size does not change any of this | STANDS BUT REWORD | Reject because legs bound every search and unreachable goals are already cached, not because invalidation is impossible. |
| P13 | DEFER (flow field / Dijkstra map for flee) | "If each member searches" (SCALE) | The plan does make each member search (BL:5279-5282). A flow field is not the cheapest fix; one herd flee path is (flip B1) | STANDS (as DEFER), simpler item added | Keep the field deferred; fix flee load with the herd move first. |
| P14 | DEFER (neighbour cap per member); measure "herd tick ms at 20 members" | Measured at 20 (SCALE, wrong size) | The code is all-pairs (§0): about 25 times the pair work of 20 at 100, not 5 times | NEEDS A MEASUREMENT (at 50 and 100) | Measure `herdMove` and `HerdTimings` with one herd of 50 and of 100; the measurement at 20 cannot show the problem. |
| P15 | DO "do not cache paths or clearance" (rule) | "Stale data after edits"; "too many unique paths" (PRIOR: Rabin, general) | Staleness is solvable: vanilla re-paths active paths on block updates, and a cached path can be checked node by node before use. In a pen, goals repeat (feeders, water edge, gate) but starts do not, so whole-path keys rarely hit | STANDS BUT REWORD; add a DEFER | No whole-path cache, because (start, goal) keys rarely repeat. A goal-keyed distance field for a fixed pen goal is the form that would hit; DEFER it until a meal or drink trip of 50-100 members shows over budget. |
| P16 | DO (gates as live reads) | Vanilla `PathType` FENCE for closed gates (FACT, platform §4) | Yes | STANDS | Exists. |
| P17 | DEFER (path-ahead revalidation) | "A block on the path is found by collision and stuck" (PLATFORM, wrong) | Vanilla `ServerLevel.sendBlockUpdated` already re-paths every navigating mob whose active path is near a collision change (platform §1(a)); steering followers have no path and their probes and guard read blocks each tick | FLIP TO REJECT | Redundant with vanilla for path walkers and with the guard for steerers. |
| P18 | DEFER (turn-radius cost in A*) | Stops at hard gates unmeasured (COST) | Yes | STANDS | Needs playtest stall counts. |
| P19 | REJECT (Hybrid A*, Reeds-Shepp, lattices) | 50-300 ms per replan at 72 headings (COST, 2008 PC) | The reduced form (8 headings, 16×16 window, sharp corners, sauropods only) is already the adopted design (Multipart report, lines 270-275) | STANDS | The cheap form is already in; the full form is far over a 50 ms tick at any herd size. |
| P20 | REJECT (JPS, JPS+, goal bounding) | Uniform cost, static map (FACT: Minecraft nodes have per-type malus, steps, edits) | Yes | STANDS | Precondition fails. |
| P21 | REJECT (D* Lite) | Replans rare and bounded (SCALE) | At 100, fallback replans are frequent but each has a new start and goal, which D* Lite does not help | STANDS BUT REWORD | Reject because the replans have different goals, not because they are rare. |
| P22 | REJECT (per-size navmesh, tile cache) | "Bake and rebuild per edit" (PLATFORM) | On-demand test needs no stored data; a voxel bake per width class is a large new subsystem. The plan's change map weakens "rebuild" as the reason | STANDS BUT REWORD | Reject because the on-demand test already gives the result with no state, not because edits cannot be tracked. |
| P23 | REJECT now (thread pool) | Off-thread unsafe without a copy (PLATFORM, FACT) | A copy is cheap (`PalettedContainer.copy()` exists; not measured). The binding limits: an off-thread search needs its own evaluator (against HS:151 "Do not write a pathfinder", lead), mob state read in the search (`getMaxFallDistance` reads target and health), results a tick late | STANDS BUT REWORD | See S13. |
| P24 | REJECT (sliced searches) | Node cap bounds cost (FACT) | Yes; a sliced search must survive edits | STANDS | Correct. |
| P25 | REJECT (Theta*, funnel) "vanilla box-sweep shortcut already shortens" | "Vanilla already does it" (PLATFORM, false) | 26.2 `GroundPathNavigation.canMoveDirectly` returns false: ground mobs have no line-of-sight shortcut (platform §1). The box sweep is a planned item (BL:4858) | STANDS BUT REWORD | Reject because the planned sweep covers it; vanilla does not. |
| P-table "Pure pursuit: aim point accepted only after box sweep (vanilla)" | Yes, small | Vanilla sweep (PLATFORM, false) | Same as P25 | STANDS BUT REWORD | The sweep is the plan's, not vanilla's. |
| P-table "Sliced or threaded: not now"; "One path per herd: yes, already" | as P23, P3 | as above | as above | as P23, P3 | — |

### A.2 Steering and movement note (R1-R16, plus in-text calls)

| id | verdict as given | key premise and its class | survives the stress test? | corrected verdict | one-line reason |
|---|---|---|---|---|---|
| R1 | DO (metrics harness) | Test only (FACT) | Yes, but scenarios at 20 only | STANDS, extend | Add 50 and 100 member runs; log guard stops per member per 100 ticks (the cadence effect, S2). |
| R2 | DO (two-agent, gate, corridor scenarios) | Skarupke "two characters" (PRIOR, sourced) | Yes for jams; herd-size failures need the large runs too | STANDS | Pair with R1's herd-size runs. |
| R3 | DO (reconcile stuck rule; log episodes) | Plan and code disagree (FACT, contradiction 3) | Yes | STANDS | — |
| R4 | DO (turn rate = ground speed × per-species curvature, floor while legs step) | D346 (LEAD); "one multiply" (COST); ground speed input (PLATFORM) | Fits D346 only with the floor: at speed 0 the product is 0. The guard sets speed 0 on blocked ticks, so without the floor an animal could not turn away from a wall. `yawStep` takes no speed today; BL:3517 (hit turn 30°/tick) and BL:4537 (drink 15°/tick) are standing turns that need the floor too | STANDS BUT REWORD | Formula: rate = min(species cap, measured ground speed × curvature), with a floor that applies only while a stepping gait plays; values not set (per species, playtest). See S16. |
| R5 | DO (draw 12 mask and danger ticks per member) | Debug only (FACT) | At 50 members, 12 ticks each is 600 particles: the whole per-draw cap of `HerdDebugVisuals` | STANDS BUT REWORD | Draw it for the Debug-Stick-selected animal only. |
| R6 | DO (yield comparator: width, then id) | Plan rank rule exists within a herd (FACT, HM:515) | Yes at any size; cost only on conflict | STANDS | Extends a planned item. |
| R7 | DEFER (sub-slot interpolation) | Heading error unmeasured (COST) | At cadence 10 (100 members) the quantised heading is held 10 ticks | STANDS | Measure heading error with R1, at 20 and 100. |
| R8 | DEFER (member danger skirt in travel) | Unmeasured | Yes | STANDS | — |
| R9 | DEFER (look-ahead from speed) | Unmeasured | Yes | STANDS | — |
| R10 | DEFER (lower evaluation rate for far herds) | Far herds cost (SCALE) | It does nothing for one herd of 100 near one player | STANDS | Its trigger is right; it is not the fix for a big near herd. |
| R11 | CONFIRMS (group speed below slowest) | Built (FACT) | Yes | STANDS | — |
| R12 | CONFIRMS (one capsule per body) | Planned (FACT) | Yes | STANDS | — |
| R13 | REJECT (stride warping, motion tables, transition clips) "needs assets that do not exist; play-rate rule is enough" | Stride warping needs clips (ASSET, false) | Stride warping changes an existing clip's leg pose in code (lead's catch; Unreal's own description). Motion tables and transition clips do need new clips | FLIP TO DEFER WITH A STATED TRIGGER (stride warping only); REJECT stands for motion tables and transition clips | See B4. |
| R14 | REJECT (ORCA, RVO, TTC) "built for hundreds of discs, overkill for up to 20" | Herd size (SCALE, wrong reason); discs (FACT); velocity control (PLATFORM) | At 100 the cost of ORCA with a neighbour cap is linear, so size is not the reason. It still assumes discs, sets velocities that vanilla `MoveControl` does not take, and fights formations | STANDS BUT REWORD; LEAD DECISION (HM:519) | Reject for disc shape and velocity control, at any herd size. |
| R15 | REJECT (Hybrid A*, circles, clothoids, convex smoothing, flow fields, congestion maps, LOD Trader) "scale far above need" | Scale (SCALE) | Flow fields: the "many agents, one goal" case does arise at 50-100 (flee, a pen feeder). The trail already serves travel; one herd flee path serves flee (B1). Others: complexity, not size | STANDS BUT REWORD | Reject flow fields because the trail and a herd flee path cover the cases, not because herds are small. |
| R16 | REJECT (15-candidate formation search) | Plan has one switch (LEAD, BL:4793) | Yes | STANDS | — |
| R-text "arrival radius should follow the turn circle; not needed until overshoot measured" | DEFER | Unmeasured | Yes | STANDS | — |
| R-text "LOD Trader is overkill" | REJECT | Complexity (COST) | Yes | STANDS | — |
| R-text "distance LOD alone only marginally acceptable; do not add LOD without a profile" | rule | LOD Trader study (PRIOR) | Yes | STANDS | — |

### A.3 Creature-AI note (A1-A21 and in-text calls)

| id | verdict as given | key premise and its class | survives the stress test? | corrected verdict | one-line reason |
|---|---|---|---|---|---|
| A1 | DO (alarm and reaction stagger by distance + UUID jitter) | `startled` clip listed for all six species (ASSET, unchecked); one int of state (COST) | Better at 100: it also spreads the path starts of a herd reaction over ticks. The 8×4×8 panic box reaches few members of a 61-block-radius herd; the herd alarm through the group covers the rest | STANDS | Clip check still open. |
| A2 | DO (flee end condition, hysteresis) | Run clip (ASSET, unchecked) | Yes per animal; but the plan's flee is a per-member path every 20 ticks (B1) | STANDS, pair with B1 | End condition per animal; path per herd. |
| A3 | DO (distance-band gap, D326) | LEAD D326 pending | Yes | LEAD DECISION — DO NOT REOPEN, BUT NOTE THIS | Evidence supports the gap; the lead decides. |
| A4 | DO (scenario invariants) | Bounds from first stable run (FACT, no invented numbers) | Yes; add herd sizes 50 and 100 | STANDS, extend | — |
| A5 | DO (watched-animal decision ring) | Zero cost when off (FACT) | Yes | STANDS | — |
| A6 | DO after check (departure stagger) | "Journey may start all members at once" (unchecked) | Trail following already starts front rows before rear rows (`TravelOrder` targets by arc); activity-end stagger is not there | STANDS (check first) | The condition was correct; the check is still open. |
| A7 | CONFIRMS (last seen spot, no occupancy map) | D16 (LEAD) | Yes | STANDS | — |
| A8 | DEFER (awareness meter) | D15, D162 (LEAD) | Memory is one short per animal-player pair: 300 at 100 animals and 3 players | LEAD DECISION — DO NOT REOPEN | — |
| A9 | DEFER (per-player hunted cooldown) | Playtest trigger | Yes | STANDS | — |
| A10 | DEFER (offscreen hearing) | Playtest trigger; D162 (LEAD) | Yes | STANDS | — |
| A11 | CONFIRMS (one interest memory) | Plan has it (FACT) | Yes | STANDS | — |
| A12 | CONFIRMS D431 ring | LEAD | Yes | STANDS | — |
| A13 | REJECT (full utility system) "about 10 activities ... harder to predict and tune" | Few drives (FACT for the plan); tuning cost (PRIOR, sourced) | Cost is per animal either way, so herd size does not change it. Genes enter the ladder as thresholds (D102, D112), not as new options | STANDS BUT REWORD | Reject for tuning and predictability, not cost; note the ladder is not built (code has SBL's 3 groups, S14). |
| A14 | REJECT (GOAP, HTN) | No multi-step plans (FACT) | Yes | STANDS | — |
| A15 | REJECT (offline simulation) | Unloaded entities do not tick (FACT, platform §6) | Yes | STANDS | — |
| A16 | REJECT (director) | A9 is the cheap form | Yes | STANDS | — |
| A17 | DEFER (role assignment at a noise) | Playtest trigger | At 100, a whole herd walking to a noise is also up to 100 path starts | STANDS, trigger widened | Wake it on the behaviour finding or on a path-start spike (`countPathStarts`). |
| A18 | REJECT (trait pool) | Genes are the personality (LEAD: genes) | Yes | STANDS | — |
| A19 | DEFER (cap on band-0 animals) | Profile trigger | A cap on a herd of 100 near one player would only stand animals still: it hides cost by making behaviour worse | STANDS | Keep deferred; prefer cheaper per-member work over a count cap. |
| A20 | REJECT (world recorder, database logging) | Needs determinism (PLATFORM) | Yes | STANDS | — |
| A21 | REJECT (interest-source framework, occupancy maps) | Vanilla vibration + last-seen memory cover it (FACT) | Yes | STANDS | — |
| A-text: formal herd formation slots | REJECT | Plan uses trail + lanes (LEAD) | Yes | STANDS | — |
| A-text: panic relay (re-write a smaller box) | DEFER "herd larger than the box freezes" | Box 8×4×8 (LEAD spec) | At 100 the box covers a small part of the herd; the herd alarm via the group covers the rest if A1's delay is used | STANDS | Trigger is the right one. |
| A-text: boids with full flock weights | overkill | O(n²) naive (PRIOR) | The code already pays O(n²) (§0) without boids | STANDS | — |
| A-text: curves, slider tool | DOES NOT TRANSFER | No curves (FACT) | Yes | STANDS | — |
| A-text: Alien director, unlockable trees, Rain World off-screen, Black & White learning | DOES NOT TRANSFER | as stated | Yes | STANDS | — |
| A-text: "plan ladder = rank bucket, the cheap form" | CONFIRMS | Ladder planned (LEAD) | See S14 | STANDS BUT REWORD | "Planned", not "built". |

### A.4 Platform note: "works with a small fix" (W) and "needs replacement" (N)

| id | verdict as given | key premise and its class | survives? | corrected verdict | one-line reason |
|---|---|---|---|---|---|
| W1 | footprint via `prepare` | protected fields (FACT) | Yes; symmetric footprint also needs start and aim mapping (stated) | STANDS | — |
| W2 | arrival via overridable window | FACT | Yes | STANDS | — |
| W3 | step via `STEP_HEIGHT` | FACT | Yes | STANDS | — |
| W4 | search budget via public API | FACT | Yes | STANDS | — |
| W5 | stuck: vanilla detects and stops; project adds rungs | FACT | The herd guard sets speed 0, so vanilla never reports stuck on a held path (`mob.getSpeed()` in `doStuckDetection`) | STANDS BUT REWORD | Vanilla detection is blind under the guard; the mod's own detector is the trigger, not an add-on. |
| W6 | hazards via `PathType` | FACT | Yes | STANDS | — |
| W7 | block-change invalidation built in | FACT for active vanilla paths | Steering followers have no vanilla path (their probes cover it) | STANDS | — |
| W8 | "large mobs on stock navigation exist" | vanilla precedent (PLATFORM) | The widest vanilla ground mob is about 2 blocks (size UNVERIFIED in the note); a 3.68 box on stock code is untested | STANDS BUT REWORD | Vanilla shows wide bodies up to about 2 blocks, not sauropod width. |
| N1 | long bodies need own spine | FACT | Yes | STANDS | — |
| N2 | entity-aware planning needs own steering | FACT | Yes | STANDS | — |
| N3 | per-level search budget needs own counter | FACT | Already planned (BL:4578) | STANDS | — |
| N4 | turn rate needs own `MoveControl` | FACT | Built | STANDS | — |
| N5 | wading rule needs own code | FACT | Yes | STANDS | — |
| N6 | off-thread search needs own data and code | FACT | See S13 | STANDS | — |
| N7 | unreachable memory | FACT | Planned (failed-target ring BL:4598, B26.3) | STANDS | — |
| N8 | box-sweep shortcut | FACT (vanilla ray only) | Yes | STANDS | Note this contradicts P25's "vanilla sweep". |

### A.5 Earlier-report verdicts listed by the inventory (E)

| id | verdict as given | key premise and its class | survives? | corrected verdict | one-line reason |
|---|---|---|---|---|---|
| E1 | Hybrid A* REJECTED; corner-only heading test | 50-300 ms per replan (COST, sourced, 2008 PC) | Yes; the reduced form is adopted | STANDS | As P19. |
| E2 | HAA* REJECTED "static maps; terrain changes" | (PLATFORM, overstated) | See P12 | STANDS BUT REWORD | Legs bound searches; edits are trackable (change map) but nothing needs a hierarchy. |
| E3 | ORCA/RVO2 REJECTED by default "assumes discs, conflicts with pushing" | FACT + LEAD (HM:519) | Yes at any size | LEAD DECISION — DO NOT REOPEN | — |
| E4 | navmesh per size class "already native" | FACT | Yes | STANDS | — |
| E5 | thread pool DEFERRED "measure first" (B25.10) | COST | See S13 | STANDS BUT REWORD | — |
| E6 | brain dormancy REJECTED (C19); keep distance band (T9) | "Dormancy freezes needs and breeding" (premise about the full form) | The reduced form (slower idle work far away, needs on game time) is the T9/S25 band already planned | STANDS | Reason correct; game-time timers (BL:117) make the band safe. |
| E7 | velocity flocking DROPPED (B26.4) "fights navigation" | PLATFORM (velocity vs `MoveControl`) | Yes at any size | STANDS | — |
| E8 | followers copy leader target DROPPED (B26.5) | LEAD (formation travel) | Yes | LEAD DECISION — DO NOT REOPEN | — |
| E9 | JC3 herd goal 3/8/16 DROPPED | replaced by B26 design (LEAD) | Yes | STANDS | — |
| E10 | straight-line climber walk DROPPED | fence parity (LEAD) | Yes | STANDS | — |
| E11 | JC3 vanilla-goal architecture: do not take | LEAD (SBL, BL:107-112) | Yes | LEAD DECISION — DO NOT REOPEN | — |
| E12 | morale flee DEFERRED (B18.9) | playtest | Yes | STANDS | — |
| E13 | path budget 4 per tick, queue (S8) | estimate (COST) | At 100, a herd need event (water trip) queues 100 walks at 4 per tick: 25 ticks of start delay, which also staggers starts | NEEDS A MEASUREMENT | BH.1 with herds of 50 and 100 at a water trip; count queue length per tick. |
| E14 | node cap 200, one failed search per tick, column cache, step height, 60-tick progress (J16, J17) | sourced from JC3 (PRIOR) | Cap 200 vs 24-block Brachiosaurus legs: BL:4906 checks it | STANDS | — |
| E15 | R8: short and long path queues; "do not cache paths" | PRIOR (Rabin) | See P8, P15 | STANDS BUT REWORD | — |
| E16 | R8: utility scores with commitment bonus | Not a rejection; A13 rejects full utility | — | STANDS (A13) | Hysteresis part is in JBP already. |
| E17 | R8: AI LOD by ms budget | "guess until profiled" | A ms budget that widens intervals would, for one herd of 100 near a player, lower behaviour quality to hide cost | NEEDS A MEASUREMENT | Only after BH.1 shows over budget at 50/100; prefer cutting the O(n²) work first. |
| E18 | determinism as a goal REJECTED | host-controlled order and randomness (FACT, platform §10) | Yes | STANDS | — |
| E19 | R8: seeded replay, save-reload identity, ms-per-tick with N animals, queue-cap test | test recommendations | "N animals" should include 50 and 100 in one herd | STANDS, extend | — |
| E20 | Ice and Fire flight stamina deferred | out of scope | — | STANDS | — |
| E21 | groups not saved: "re-form after a restart" | Rejoin works (SCALE: tested at 20 only) | At 50 and 100 the herd-area radius (about 43 and 61) exceeds the `JoinGroup` reach (about 25.6). A reloaded herd can come back as several herds, which then merge only when leaders come within reach (every 200 ticks) | FLIP TO NEEDS A MEASUREMENT, then DO if it fails | See B3. |
| E22 | oriented or compound movement box rejected | breaks vanilla collision, paths, sync (PLATFORM) | Yes | STANDS | — |
| E23 | colliding parts (CustomHitboxLib) rejected | planner sends mob where it cannot turn (PRIOR) | Yes | STANDS | — |
| E24 | compound box as entity box rejected | needs `AABB` mixins (PLATFORM) | Yes | STANDS | — |

### A.6 Chat statements (S)

| id | statement | key premise and its class | survives? | corrected verdict | one-line reason |
|---|---|---|---|---|---|
| S1 | "Path searches are constant in herd size because the leader searches and followers trail it." | Followers never search (SCALE, false) | No. Stragglers more than 12 blocks off the trail, stuck followers, graze fallbacks (≤ 2 per herd per tick, 60-tick cooldown each), need walks (each member; SBL can run 2 searches per request), babies following parents, and the planned per-member flee all search | WRONG AS STATED | True only for steady travel in open ground; elsewhere searches grow with members, and the herd budget turns growth into waiting (a 100-member jam drains at 2 per tick). |
| S2 | "Steering updates are capped at 10 per herd per tick, so at 100 members each member updates about every 10 ticks." | Cap per herd (FACT) | Partly. Cap is per herd, a `static final`, not configurable, not scaled by size; no server-wide cap (5 herds = 50 evaluations per tick). Only the heading choice waits: the guard, snapshot lookup, speed matching, unstack and make-way run every tick for every member | TRUE FOR HEADINGS, WRONG FOR COST | The cap bounds block probes, not the all-pairs work; at catch-up speed (0.19-0.20 blocks per tick) a member walks about 2 blocks on a 10-tick-old heading, and the guard turns that into stop-and-go (not measured). |
| S3 | "Herd-mate checks are likely every member against every member." | (now FACT) | Confirmed in code (§0): about 4 full passes per member per tick plus about 36 per evaluation. The planned "circle broad phase" (BL:4874, HM:513) is a cheap reject per pair, still all-pairs. The planned index map (BL:4886) removes only `indexOf` | CONFIRMED | About 1,600 pair checks per herd per tick at 20, 10,000 at 50, 40,000 at 100, plus evaluations; ms not measured. |
| S4 | "Fleeing may start one path search per member." | (now FACT for the plan) | Confirmed for the plan (BL:5279-5282: point 16 blocks away, new point every 20 ticks). Not built (Panic commented out, Dinosaur.java:1214) | CONFIRMED | 20, 50 or 100 searches on the alarm tick, then 1, 2.5 or 5 per tick while fleeing, unless A1 staggers and a budget queues them. See B1. |
| S5 | "A big herd should split into sub-groups with sub-leaders." | Cost and behaviour at 100 (SCALE) | Mixed. Cost: a spatial bucket in the per-tick snapshot cuts the pair work without a new hierarchy. Behaviour: at 100 the 3-abreast column is about 33 rows (about 140 blocks at the 4.19 chest pitch), longer than the 128 base trail, the 48-block gather rule and five 24-block legs, and may reach chunks outside simulation distance, where entities do not tick | NEEDS A MEASUREMENT, and a LEAD question | Whether a herd of 100 is one group or several groups that travel together is a game-facing choice; D106 (split above maximum) already gives several groups if `group_size_max` stays small. |
| S6 | "A few sentries could sense for the herd." | Shared sensing fits the brain (PLATFORM) | Feasible: SBL sensors are per brain and can be gated (`onlyScanIf`, per BL:109); a sentry writes a group memory that members read. But D15 (one notice roll per player per animal) and D218 (flee when a player enters that animal's personal space) are per-animal rules; sentry-only sensing changes them. Cost case is weak: the entity sensor runs every 20 ticks, the herd loops every tick | NEEDS A MEASUREMENT; LEAD DECISION for any change to D15/D218 | If done, keep the per-animal personal-space check and share only long-range notice. |
| S7 | "Vanilla pushing and entity lookups grow faster than linear in a crowd." | Density (SCALE) | Per entity, cost follows the entities in nearby 16-block sections (§0). In open ground the herd area grows with n, so density and total cost stay about linear. In a fixed pen, density grows with n and the total grows about with n². Cramming needs more than 23 overlapping bodies, which the hard minimum prevents outside a crush | PARTLY TRUE | Superlinear only at rising density (pens, crushes); the mod's own herd loops are superlinear at any density. Today's multipart T. rex parts each do their own lookup (PartEntity.java:217), which multiplies lookups per animal. |
| S8 | "Drawing 100 large animated models on the client and vanilla's ticking and sync will bite before AI does." | (COST, untested) | PB has fps gates only for 20 Gallimimus and 10 Dilophosaurus; no measurement for 50 or 100. HM's client table is an estimate (leg IK 5.5 ms at Load B if all visible). Server-side the herd loops grow with n² while vanilla per-entity work grows with n | UNTESTED ASSUMPTION | Measure both (D list); do not rank them before. |
| S9 | "Play rate alone covers only about ±20 % of a clip's natural speed." | One talk, one walk (PRIOR, weak) | The claim is not in the cited note (`professional_creature_animation.md`, searched). The mod already plays leg clips from 0.2 to 2.0 times their authored rate, and its javadoc reports the Velociraptor walk at about 0.25 while grazing | WRONG AS A GENERAL RULE | What range looks right is a by-eye question per species; no source here sets it. |
| S10 | "Stride warping is achievable as a code layer ... it helps animals of one species moving at different speeds." | Layer runner and leg IK planned (FACT, BL:4045-4064, F2.1 part B) | Yes: a client layer can scale leg-bone offsets from the rest pose (or move IK foot targets) with no new clip. Same-species speed range is real: graze 0.05, journey 0.088, catch-up 0.20 blocks per tick (HS table), a factor of 4 inside one walk clip | TRUE | See B4 for the trigger and form. |
| S11 | "Vanilla's stuck handling only stops the mob and never asks for a new path, so the plan's own stuck rule is needed." | Nothing re-requests (PLATFORM, half true) | `PathNavigation.stop()` asks nothing, but SBL 2.0.3 `MoveToWalkTarget` ends, keeps a 0-39-tick cooldown, and the behaviour that set the walk target sets it again: the same search to the same target runs again. And the herd guard blinds vanilla detection | CONCLUSION STANDS, REASON WRONG | The rule is needed because the re-request repeats the failing path, vanilla cannot see guard-held stops, and steering followers have no vanilla path. |
| S12 | "A Brachiosaurus-sized box costs about 20 times a Gallimimus per search step." | Uncached reads per new position (COST, derived) | Per newly evaluated position with no cache hits: about 672 against 30 reads. Adjacent 4-wide footprints share 3 of 4 columns, the level `PathTypeCache` (4,096 entries) and the per-search cache absorb part, and the planned column cache more. Per search, node counts differ too | NEEDS A MEASUREMENT | "Up to about 20 times the uncached reads per node"; per-search time is not known. BH.1 measures it (BL:6611-6614, `pathfind`). |
| S13 | "Off-thread pathfinding is unsafe without copying blocks first, so keeping it out of scope is right." | Copy cost (PLATFORM) | A copy of the touched 16³ sections is cheap in principle (`PalettedContainer.copy()` exists; block states are immutable; not measured). The binding limits are elsewhere: a second evaluator off-thread (against HS:151), mob state read inside the search, a result at least a tick late that must be checked again. At 100 members it would matter only if searches per member grow, which B1 and the budgets prevent | CONCLUSION STANDS, REASON INCOMPLETE | Out of scope because it means writing a pathfinder and no measurement shows search time over budget; not because a snapshot is impossible. |
| S14 | "The plan's activity ladder is the cheap form professional sources recommend; full utility scoring is overkill." | Few drives (FACT for the plan); ladder exists (false for code) | The code has only SBL's three default groups and one `FirstApplicableBehaviour` idle (Dinosaur.java:1190-1268). At 100 animals both designs cost about the same per animal; SBL polls start conditions of every behaviour each tick either way. Many genes enter as thresholds, not as options | STANDS BUT REWORD | Choose the ladder for readability and tuning, not cost; it is planned, not built. |
| S15 | "Do not cache paths." | Rabin's general advice (PRIOR) | See P15: in a pen, goals repeat; staleness can be checked | STANDS BUT REWORD | Whole-path caching rarely hits; a goal-keyed distance field is the pen case, DEFER with a trigger. |
| S16 | "Turn rate should be ground speed times a per-species curvature limit." | Fits D346 (LEAD) | Fits D346's "turn rate falls with ground speed" only with a floor while a stepping gait plays ("never spins with still legs"). At speed 0 the product is 0; a guard-held animal at a wall would then never turn away. `TurnEasing.yawStep` has no speed input today; standing turns at BL:3517 and BL:4537 need the floor | STANDS BUT REWORD | Use measured ground speed, a per-species cap, and a floor only while legs step; the client can show the stepping from the yaw change without a new synced flag (inference). |

---

## B. FLIPS, most important first

### B1. Herd flee as one herd move (from: per-member flee paths in F2.6)

- **What flips:** the plan's flee (BL:5279-5282) makes each fleeing animal pick and path to its own point every 20 ticks. The notes confirmed this as normal (A2, P13 deferred a flow field for it). For a herd, one flee path is enough.
- **Simplest form that fits Minecraft:** the herd alarm (BL:4936, D63) starts an urgent journey (BL:4801; urgent trips never wait, BL:4794) away from the threat. The leader, or the alarmed animal if it leads, picks one point and runs one search. Members trail and steer at flee speed as on any journey, with A1's distance and jitter delay. Groupless animals and animals off the herd keep the per-animal flee. A2's end condition decides when the herd stops.
- **Cost:** per-member today (plan): 20, 50 or 100 searches on the alarm tick, then about 1, 2.5 or 5 per tick per herd. Herd form: 1 search per re-pick plus fallbacks (≤ 2 per herd per tick). Milliseconds: not measured.
- **New state:** one flee point and start tick on `DinoGroup`; nothing saved or synced.
- **Test:** GameTest with 20, 50 and 100 Gallimimus and a threat placed at the herd edge. Assert with `countPathStarts` that path starts per alarm are at most a small bound, `FallbackBudget.mostGrantedInOneTick() ≤ 2`, all members end beyond the stop distance, and no member enters the threat's personal space.
- **Lead check:** this reads BL:4936 ("one startled animal moves the herd") as a herd move. If the lead meant each animal flees on its own, it is a game-facing choice.

### B2. Test and gate the herd sizes the lead names (from: every "measure at 20" trigger)

- **What flips:** P14 ("measure at 20"), R1, R2, A4, P7 and the perf budgets (HS "Herd AI, 20 animals"; HM:815 linear scaling to 100) all size the measurement at 20 or at five herds of 20. The code's per-herd work is O(n²) (S3), so 100 in one herd is about 25 times the pair work of 20, not 5 times.
- **Simplest form:** a test-only species data or config override of `group_size_max` (it is data-driven, BL:569) and two more cases in the existing herd GameTests and in BH.1: one herd of 50 and one of 100 Gallimimus, open ground and a pen.
- **Cost:** test time only.
- **New state:** none.
- **Test:** `HerdTimings` average and worst ms, `herdMove` and `push` profiler sections, guard stops per member per 100 ticks, `countPathStarts`, at 20, 50 and 100. If 100 is over budget, the cheapest fix is a grid bucket built once per tick in `GroupManager.bodiesOf` plus the planned index map (BL:4886); a new hierarchy is not needed for cost.

### B3. Herd rejoin after a restart (from: E21 "groups re-form after a restart")

- **What flips:** "groups are not saved, they re-form" holds at 20 (the herd-area radius, about 27, is close to the `JoinGroup` reach, about 25.6). At 50 and 100 the radius is about 43 and 61, so a reload can leave several herds.
- **Simplest form:** first measure. If it fails, save each member's group leader UUID in a brain memory with a codec (the plan already uses memory codecs, BL:4465) and let `JoinGroup` join that leader's group first.
- **Cost:** one saved UUID per animal; one lookup on load. Per tick: none.
- **New state:** one UUID per animal, saved.
- **Test:** GameTest: spawn 50 and 100 groupless Gallimimus spread over their herd area; assert one herd within a tick limit taken from the first run. A save-reload GameTest (the plan has `DinosaurSaveGameTests`) asserts the same herd after reload.

### B4. Stride warping (from: R13 REJECT "needs assets that do not exist")

- **What flips:** stride warping changes the existing walk or run clip's leg pose in code. It needs no new clip. R13's reason was wrong. Motion tables and transition clips do need new clips and stay rejected.
- **Simplest form:** one client layer in the planned layer runner (BL:4058-4064, D403), applied only when `MovementGait`'s play rate sits at its clamp (0.2 or 2.0) or above a per-species play-rate band: scale the leg bones' offsets from the rest pose by the remaining speed ratio. A second form moves the planned leg-IK foot targets (F2.1 part B) instead. Server: no change.
- **Cost:** client only, a few multiplies per leg bone per visible animal per frame; not measured. At 20, 50 or 100 animals it scales with animals on screen, under the same leg-IK distance bands (D393).
- **New state:** none (derived per frame from speed and the authored stride that `MovementGait` already holds).
- **Trigger (DEFER):** a playtest note that legs look like slow motion at graze speed or blur at catch-up speed, or a counter showing a species at the play-rate clamp for a large share of moving ticks. No such counter exists.
- **Test:** unit test of the scale function at the clamp edges; a by-eye check by the lead.
- **Lead notes:** D14 (speed by body size) is Blocked and D292 (per-species speeds) is pending; this does not decide either.

### B5. Path-ahead revalidation (from: P17 DEFER to REJECT)

- Vanilla 26.2 already re-paths every navigating mob whose active path is near a block change that alters collision (`ServerLevel.sendBlockUpdated` → `shouldRecomputePath` → `recomputePath`, throttled to 20 ticks; platform note §1). Steering followers have no path; their probes and the guard read blocks every tick. Building P17 would repeat both. No cost, no state, no test.

---

## C. Verdicts that stand, with the wrong reason replaced

| id | stated reason | right reason |
|---|---|---|
| P3 | One search per herd keeps search load constant | One leader search is right for travel; fallbacks, need walks and flee still scale with members (S1). |
| P4 | Ring reads are already touched by the footprint scan | For wide bodies the ring is new reads, partly cached by neighbouring nodes; measure it. |
| P6 | Run the scenario set in the unit-test tier | It needs a game bootstrap (mob, level): run it as offline GameTests. |
| P8 | A global queue is the missing piece | The plan already has a per-level counter for need walks; the open part is herd and flee paths (D297). |
| P12, E2 | Hierarchy needs dirty regions per block edit; terrain changes | 24-block loaded legs bound every search and the failed-target ring and 6,000-block fill give fast "no path"; the plan's change map shows edits can be tracked. |
| P15, S15 | Caching gives stale data; too many unique paths | Whole-path keys rarely repeat; staleness can be checked node by node. A goal-keyed field for a pen goal is the only form that would hit. |
| P21 | Replans are rare | Replans at 100 are frequent but have different starts and goals, which D* Lite does not reuse. |
| P22 | Needs a rebuild per block edit | The on-demand test gives the same result with no stored data and no new subsystem. |
| P23, E5, S13 | Off-thread is unsafe without a block copy | A copy is cheap in principle; out of scope because it needs a second evaluator (against HS:151), mob state is read inside the search, results come late, and nothing measured shows a need. |
| P25, P-table | Vanilla's box-sweep shortcut already shortens paths | Vanilla ground navigation has no shortcut (`canMoveDirectly` returns false); the planned sweep (BL:4858) covers it. |
| R4, S16 | Ground speed × curvature, floor while legs step | Same formula, but the floor is required for D346 and for guard-held animals; use measured ground speed; standing turn values at BL:3517 and BL:4537 need the same floor. |
| R5 | Draw for each member | Draw for the selected animal: at 50 members the 12 marks each fill the 600-particle cap. |
| R14 | Built for hundreds of discs, overkill for 20 | Disc shape and velocity control that vanilla `MoveControl` does not take; size is not the reason. |
| R15 | Scale far above need (flow fields) | The trail and a herd flee path cover the many-agents-one-goal cases. |
| A13, S14 | Utility is costlier and overkill | Same cost per animal; rejected for tuning and predictability. The ladder is planned, not built. |
| W5, S11 | Vanilla only stops, never asks again | SBL asks again with the same target and repeats the failing search; the guard hides vanilla's stuck test; steering followers have no vanilla path. |
| W8 | Large mobs run on stock navigation in vanilla | Only up to about 2 blocks wide; sauropod width on stock code is untested. |
| S2 | 10 updates per herd per tick bound the work | They bound block probes only; the all-pairs work runs every tick for every member. |
| S9 | Play rate covers only about ±20 % | Not supported by the cited note; the mod already uses 0.2 to 2.0; the right range is a by-eye call. |

---

## D. Items that need a measurement

| item | measurement | existing tool |
|---|---|---|
| Herd cost at 50 and 100 (S2, S3, P14, B2) | ms per tick of one herd of 20, 50, 100, open ground and pen | `HerdTimings` (Debug Stick), `herdMove` profiler section, spark (D417). No 50/100 scenario exists: needs a test override of `group_size_max`. |
| Cadence effect at 100 (S2) | guard stops per member per 100 ticks; heading error (R7) | No counter exists (guard stop count is internal); add a GameTest counter. |
| Search load per herd event (S1, S4, B1, A17) | path starts per alarm, per water trip, per forest crossing | `HerdGameTests.countPathStarts`; `FallbackBudget.mostGrantedInOneTick()`. |
| Fallback queue at 100 (S1) | longest wait per member; queue length per tick | No counter exists. |
| Path budget queue (E13) | queue length and start delay at a herd water trip of 50/100 | Not built (BL:4578 planned). |
| Search cost per species (S12, P4, D297) | ms and nodes per search, Gallimimus vs Brachiosaurus | Vanilla `pathfind` profiler section; BH.1 item BL:6611-6614; JFR (D415). |
| Pushing and lookups in a pen (S7) | ms of `push` at 20/50/100 in a pen and in open ground | Vanilla `push` profiler section, spark. |
| Client cost of 50/100 animals (S8) | fps on Mojang minimum and recommended PCs | PB method (F3 fps, median of three); no 50/100 scenario. |
| Server tracking and sync of 100 animals (S8) | ms in entity tracking, bytes per second per player | spark; no project tool. |
| Rejoin after restart (B3, E21) | herds formed after reload at 50/100 | `DinosaurSaveGameTests` pattern; no 50/100 case. |
| Stride warping trigger (B4) | share of moving ticks at the play-rate clamp per species | No tool exists. |
| Sentry value (S6) | ms of the entity sensors at 50/100 | spark; no per-sensor counter in the mod. |
| Off-thread need (S13, P23) | worst tick from searches after B1 and the budgets | `pathfind` section; BH.1. |
| AI LOD by ms (E17), band-0 cap (A19) | only if the above show over budget | BH.1 Load B. |

---

## E. New evidence that bears on lead decisions (information only)

- **BL:4793 "At most 3 abreast" and the trail guard (HM:554-557):** at 100 members the column is about 33 rows, about 140 blocks at the chest pitch (arithmetic from HM:533). That is longer than the 128 base trail, the 48-block gather limit and five 24-block legs, and part of it can sit outside simulation distance, where entities do not tick (platform §6).
- **D40 (bounded fill of 6,000 blocks for fenced herds):** by the BL:4807 formula, the herd area is about 2,400 blocks² at 20, about 5,900 at 50 and about 11,800 at 100. At 100 the herd area is larger than the cap on the reachable area.
- **D106 (a group above its maximum splits):** it already gives several herds instead of one herd of 100, if `group_size_max` stays small. The lead's "50 or 100 for some species" is not in species data yet (Gallimimus 20 as a test value; F2.5 sets 6-12).
- **D15 and D218 (per-animal notice and flee):** sentry-only sensing (S6) would change them.
- **D297 and D298 (pending):** at 50 and 100 the herd fallback budget is per herd and outside the per-level counter; five herds can start up to 10 fallbacks in one tick.
- **D326 (pending):** A3's evidence supports a gap; unchanged.
- **D346:** a curvature formula needs a stepping floor to keep a guard-held animal able to turn (S16).
- **D14 (Blocked) and D292 (pending):** stride warping (B4) is a code layer that works with either outcome; it does not decide them.
- **HM:519 (no ORCA by default):** herd size is not a reason either way.
- **HS:151 (do not write a pathfinder):** this is the real reason an off-thread search is out of scope.

---

## F. Assumptions this audit could not test

- No timing of any kind: every ms figure in the notes and the plan is an estimate. The pair-check counts in §0 are arithmetic from the code, not time.
- Whether `ai.path_budget_per_tick` and the change map (BL:4597) will see pistons, explosions, fluids and commands. The plan does not say which hook feeds the change map; loader block events cover player and entity actions only (not checked in 26.2).
- Whether a stale heading for 10 ticks (cadence at 100) looks wrong in game, or only costs more guard stops.
- Whether `startled`, `sentry`, run and turn clips exist per species: the brief forbids opening animation files, so A1, A2, D346 floors and B1 still need the clip check.
- Whether the herd-area value 27.4 is a radius or a diameter (inventory contradiction 12); §0 uses the radius reading, which matches the formula by my arithmetic.
- SmartBrainLib 2.0.3 was read only for `MoveToWalkTarget`; the `NearbyLivingEntitySensor` default radius and sort were not read.
- Whether a `PalettedContainer` copy of the sections a search touches costs less than the search: not measured.
- How the lead defines a "herd of 100": one group with one leader, or several groups travelling together. B1, B3 and S5 depend on it.
- Client-side cost of 100 animated models and vanilla entity tracking: no data in the repo (S8).
