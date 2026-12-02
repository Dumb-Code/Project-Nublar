# Dinosaur AI and pathfinding: proposed plan edits

**Status: draft. Nothing is edited, built, run or measured. A second vendor reviewed the first draft. This version keeps only what was checked again against the cited plan and code lines on 2026-12-02 (HEAD c0716fc).**

**Summary.**
- Section 2: 7 table rows correct 6 wrong facts in the plan.
- Section 3: 6 additions (5 tests, 1 plan text) and 1 one-line note. None costs anything at run time.
- Section 4: 8 confirmed facts about herd size and 1 proposal: measure the present design at 20, 50 and 100.
- Sections 5 and 6: 14 deferred items, 13 rejected items.
- Section 7: 3 game-facing questions. The lead gave a lean on each on 2026-12-02. Each lean is confirmed or changed after the S-1 measurement or a playtest. None is final.

Notes: `research_notes/Dinosaur AI and pathfinding plan changes/`. BL = `docs/plan/engineering-backlog.md`, FS = `docs/plan/feature-specs.md`, HM = `docs/dinosaur-hitboxes-and-movement-design.md`, HS = `docs/superpowers/specs/2026-10-08-herd-movement-redesign.md`, SOC = `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/`, SBL = SmartBrainLib 2.0.3. Numbers: a number with a source beside it is **P** (read from that file, class or plan line). **O** marks own arithmetic or a chosen value.

## 2. Corrections to the plan

| File and line | Says now | What is wrong | Proposed text | Evidence |
|---|---|---|---|---|
| BL:4853; HM:950 | "The arrival-test defect is a 1.20.1 fact only." | 26.2 has the defect. It depends on body width only. | "26.2 has the arrival defect too. Above width 0.75 the margin is (w − floor(w)) ÷ 2. At or below 0.75 it is 0.75 − w ÷ 2 (table at HM:413-424). At a whole-number width the aim point lies on the +x and +z edges of a strict window, and both axes must be inside it." BL:5099 stays. | P: 26.2 `PathNavigation.followThePath` 241-256; `Path.getEntityPosAtNode` 72-77. Read from code, not tested in game. |
| BL:4577 | "offset every sensor start by entity id, for example `scanRate(e -> base + (e.getId() & 15))`" | `scanRate` sets the period, not the start. Every sensor is due on its first tick, so animals that load together scan together. | "Phase each sensor's first due time by entity id, counted from the game time of its first tick. After that it keeps its normal period and its scan predicate. Do not gate with `onlyScanIf` on a time modulo: the library moves the next scan time before it tests the predicate, so a sensor that misses its slot never scans. Test: animals loaded on one tick do not all scan on one tick, and every animal scans within two periods." | P: SBL `ExtendedSensor`: `nextTickTime = 0L`; `tick` sets `nextTickTime` before it tests `scanCondition`. |
| BL:6639 | "Sensors use `scanRate(e -> base + band × base + (id & 15))`" | Same error. The id term changes the period, not the start. | "Sensors use the period `base + band × base`. The first due time is phased by entity id (F2.4 sensor offset)." The band term and the overrides of BL:6638 stay. | Same. |
| FS:1846 | "14.4 blocks across for 5 animals" | 14.4 is a radius, and it is for the 1.2-wide body. | "radius 14.4 blocks for 5 animals (1.2-wide body)" | P: SOC `HerdArea.java:37-42`; BL:4807. |
| BL:4882; BL:4580 | "Its node volume is 144 cell reads, about 5 ms per path (estimate)." BL:4580 gives 5 ms and 1 to 2 ms with no mark. | 144 is the footprint positions of one uncached node classification. It is not a count of world reads and not per path. No search time is measured (BL:6606). | BL:4882: "Its footprint is 4 × 9 × 4 = 144 positions for each uncached node classification. About 5 ms per path (estimate; BH.1 measures it)." BL:4580: add "(estimate)". | P: 26.2 `NodeEvaluator.prepare` 26-33; `WalkNodeEvaluator.getPathTypeWithinMobBB` 412, cached by `getCachedPathType`; HM:618-619. |
| HS:151 | "vanilla `GroundPathNavigation` sizes nodes to 3 x 3 x 4. Keep it. Do not write a pathfinder." | 3 x 3 x 4 was the old 2 × 3 body (HS:7). The rule stays. | "…sizes nodes from the body box: floor(w + 1) wide and deep, floor(h + 1) high. Adult Gallimimus, size gene 0, as x × y × z: 1 × 4 × 1 for the default 0.80 × 3.30 box; 2 × 3 × 2 for the 1.2 × 2.6 box with `use_scale_attribute` off; 1 × 3 × 1 for the planned 0.80 × 2.39 movement box. Keep it. Do not write a pathfinder." | P: `NodeEvaluator.prepare`; `GallimimusEntity.java:17-22, 44-45`; `EntityInit.java:66`; `NublarConfig.java:531-536`; BL:4826. |
| BL:17, 4749; HM:396, 430, 472, 491, 590, 1030; HS:162 | "`J/entity/ai/behaviour/social/*`" | The package moved. | "`J/entity/dinosaur/ai/behavior/social/*`". `FenceAwareNavigation` and `FenceAwareNodeEvaluator` are in `J/entity/dinosaur/ai/util/`. | P: file paths at HEAD. |

## 3. Additions that hold

Each is new to the plan, costs nothing at small herd sizes, and its test fails when the feature is broken.

**A-1. A path fits the body, proved by the walk.** Attaches to BL:5097-5109, with BL:3624 and HM:917-919.
- Proposed text: "In the canopy, 2-wide corridor, 4-wide doorway and slab-path fixtures, the animal reaches the goal inside the time limit. In a gap narrower than the species' movement box (as BL:3624), the search gives no path through the gap and the animal does not enter it. On every tick of every walk, the test compares the animal's bounding box with the fixture's known solid blocks and fails on an overlap. The verdict never calls `BodyFit` or the node evaluator. The slab fixture counts as the step case, where a straight line between node centres is not the real movement." Cost: none at run time (common GameTests, both loaders). New state: none.

**A-2. Corner cost: two cases.** Attaches to BL:4878.
- Proposed text: "GameTest with a species whose spine reach is above 2 blocks (HM:482). Case 1: two routes to one goal; the shorter one has the tighter turn; the leader takes the roomier turn. Case 2: one route only, with a legal tight turn; the leader takes it and arrives (HM:478-486)." Cost: none at run time. New state: none.

**A-3. Count real path searches in the tests.** Attaches to BL:4578 and BL:5122.
- Why: `countPathStarts` (`HerdGameTests.java:1334-1348`) counts followers whose navigation went from idle to in progress. It misses the leader, failed searches, a new path over an active one, and two attempts in one tick. A fallback grant only writes a walk target (SOC `FollowFormation.java:663-671`). SBL `MoveToWalkTarget.attemptNewPath` searches later, and searches a second time after a null path.
- Proposed text: "The herd and need-walk GameTests count every search attempt per tick: the leader's, failed ones and second attempts. The counter is off outside tests (BL:4990). Assert three things. Attempts per tick stay at or under the budget. A request that the budget refuses stays queued and gets its search later. A search that fails because the target is unreachable is reported apart from a budget refusal." The D297 and D298 defaults stay. Cost: one flag test per search while off. New state: none.

**A-4. Say which stuck detector owns which change.** Attaches to BL:4919-4923 and HS:155-156.
- Proposed text: "Two detectors exist. `ProgressMonitor` (HS:156) owns one change: a steering follower asks for a herd fallback path. The detector of this item owns the other: an animal starts the first ladder rung. Episode logs for both are test-only or debug-gated (BL:4990)."
- Why: the windows differ. `ProgressMonitor` uses 40 ticks and 0.5 block (SOC `ProgressMonitor.java:13-14`; `FollowFormation.java:305-309`). BL:4920-4922 uses 60 counted ticks and 2 blocks. A test written from one text can fail correct code. Cost: none (plan text). New state: none.

**A-5. Foot-drift speed sweep.** Attaches to the D344 clip check, BL:3999-4001. Its planted-foot rule and D345 stay as they are.
- Proposed text: "Speed sweep, report only. For each species' walk and run clip, step the ground speed over the species' range. Pose the clip at the play rate that `MovementGait` gives for that speed. Report the drift per tick of each planted foot against the ground. No pass line until the lead has seen the numbers."
- A steady-speed sweep cannot show: turns, speed changes, client interpolation, the start from a stand (the rate jumps to its target, `MovementGait.java:187-189`) or a gait switch (the rate can leave the 0.2 to 2.0 target clamp, `:57-58, 190-193`). Cost: unit test only. New state: none. It needs no new clip.

**A-6. Two herds pass each other both ways.** Attaches to BL:5120, the test for BL:4889.
- Proposed text: "Add: two herds walk through one gap in opposite directions, and every member of both herds arrives. Run it once with two herds of one species, so the bodies have equal width." No new yield rule is proposed. Cost: none at run time. New state: none.

**Note for BL:4865 (no formula proposed).** Drive a turn from the server's turn intent, not from the stepping gait. `MovementGait.tick` picks idle below moving speed (`MovementGait.java:159-160`), so an animal held at a wall has no stepping gait to wait for. It must still be able to turn.

## 4. Herd size

Herd size is a variable. 20 is a test value (`species/gallimimus.json:15-17`; BL:4894 returns it to 6 to 12). Some species may get 50 or 100. No species file has such a value today. Body sizes, adult Gallimimus, size gene 0: 0.80 × 3.30 with `use_scale_attribute` on (the default), 1.2 × 2.6 with it off, 0.80 × 2.39 planned (BL:4826). The first draft mixed them, so this section prints no radius and no column length.

Confirmed in the code:
1. **Steering.** At most 10 evaluations per herd per tick (SOC `DinoGroup.java:57, 886-896`). A member is due after max(2, ceil(size ÷ 10)) ticks (`HerdMoveControl.java:116, 771-774`). So the earliest normal re-evaluation is every 2, 5 and 10 ticks at 20, 50 and 100 (O). A refused member stays due (`:835-838`). Between evaluations a member keeps its heading or its stop. Each tick it still updates the free distance to the member ahead and its speed (`:858-870`), and the guard still tests its move direction (`:1040-1056`).
2. **Trail.** 128 points, one per block walked (`LeaderTrail.java:14-16, 49-57`). A follower whose slot is behind the tail gets speed 0 (`TravelOrder.java:160`). Its progress window resets and its fallback ask is cleared (`FollowFormation.java:267-273`), so it is never counted as stuck. The plan already has the cure: the trail grows, and a member past the tail follows the animal ahead (BL:4877, HM:552-557). It is not built.
3. **Fallback paths.** 2 grants per herd per tick and a 60-tick cooldown per member (`FallbackBudget.java:15-16`). Grants bound admissions. They do not bound CPU or the wait of the last member: the search runs later (A-3), each ask scans the queue (`:37-50`), and a member that misses one tick leaves the queue (`:30`). The budget is per herd, so five herds can grant 10 in one tick (O).
4. **Member loops.** Each call below loops over the herd, so its cost per member grows with herd size. No total is printed: the two earlier totals were upper estimates for different cases.
   - Snapshot, once per herd per tick: one rank lookup per member, a linear search of the travel order (`GroupManager.java:99-105`; `DinoGroup.java:830-835`).
   - Every member, every tick: own index lookup (`HerdMoveControl.java:705`) and the unstack check (`:1142`). While steering and not stopped: the member ahead (`:860`). While moving forward and not on a fallback path: the guard's blocker test (`:1053`).
   - Every follower in travel: target arc and lane offset, two linear searches (`FollowFormation.java:253, 262`). The trail projection searches 12 blocks around a hint, else the whole trail (`:72, 260`; `LeaderTrail.java:130-139`).
   - Leader gather: two linear searches per member (`HerdLeading.java:396-403`). BL:4886 already plans an index for this one.
   - Per evaluation (capped, fact 1): 12 headings, each with up to 2 member loops in travel and 3 in graze (`HerdMoveControl.java:927-942`).
5. **Sensors.** Five per animal (`Dinosaur.java:1159-1184`). The water, feeder and fence block scans cost the same per animal at any herd size. The living-entity sensor reads the entities inside the follow range, so its cost per animal grows with the animals near it. All five are due on the first tick (section 2).
6. **Tests and profile.** Every herd GameTest hatches 20 and forces area scale 1 for a 64 × 24 arena (`HerdGameTests.java:1081-1110`). BH.1 profiles 20 in one herd and 100 in five herds (BL:6603-6605). No test and no profile has a herd above 20.
7. **Capacity.** The species maximum times the size gene, −100 % to +100 % (`JoinGroup.java:126-134`). Above its maximum a group splits into two herds, each with its own leader (D106, BL:4959). The split gives no shared destination.
8. **Membership.** An unloaded member keeps its place but is left out of the herd snapshot (`GroupManager.java:18-21, 99-101`). A restart drops all membership, and the groups form again (`:21-23`).

**S-1. Measure the present design before any change.** Attaches to BL:5103 and BL:6603-6614.
- Proposed text: "Run the existing design as one herd at a natural size (6 to 12, BL:4894), at 20, at 50 and at 100. Run one matched control: five herds of 20. Every run has the same species, players, ground and background load, enough ticking ground for the whole herd at the default area scale, and confirmed membership before the clock starts. Record: the animals that actually ticked; the arrival tick of the last member; the longest fallback wait; failed and successful path searches; and the BH.1 timing measures (BL:6602-6614). The first run is a baseline. It sets no pass line. The gates of BL:5111-5114 stay."
- Where it runs: movement and counts in common GameTests on both loaders. Cadence, queue and membership rules in unit tests. Visible stepping and interpolation in the Fabric client GameTest. Client frame time at 100 is already asked for (BL:6614). Timing in the BH.1 profile with spark (D417) and JFR (D415).
- Prerequisites that do not exist yet: a test-only capacity override; an arena for 50 and 100 at the default area scale; the search counter of A-3; a counter for the longest fallback wait; a counter of members that ticked; a long-corridor fixture that puts the rear slots behind the trail tail and checks that the last member resumes and crosses; a restart fixture that keeps entity UUIDs. Cost: test and profile time only. New state: none.

## 5. Deferred until measured

Nothing here is needed today.

| Item | What would start it | What is needed to measure it |
|---|---|---|
| Spatial grid for neighbour tests | The S-1 profile shows the member loops as a main share of herd time at 50 or 100 | spark call stacks (D417). `HerdTimings` is one JVM-wide timer (`HerdTimings.java:3-22`) and cannot split out the loops |
| Index for the lookups beyond the gather index of BL:4886 (rank, target arc, lane, own index) | The same profile shows those lookups | spark, JFR allocation samples (D415). Compare time and garbage at a small herd first. Snapshot order and travel order differ, so one map does not serve both |
| Shared or leader-level scans (water, feeder, living entities) | After the Risk 6 fixes (BL:156-158), sensors are still a main cost at 50 or more | spark. The mod has no per-sensor counter. Per-animal notice (D15, D218) stays |
| Stride-warp layer on existing clips (no new clip) | The A-5 sweep shows drift at speeds inside the play-rate clamp. The mod already matches play rate to ground speed there (`MovementGait.java:177-178`) | The A-5 sweep: not built. Share of ticks at the clamp: no counter exists |
| Coordinated flight | Question 3, then a playtest | Avoid is not built (`Dinosaur.java:1214`). Fixtures: threat at the front and at the rear, blocked escape, leader loss, growing distance from danger, an end. None exists |
| Travel-together coordination between groups | Questions 1 and 2 give a player-visible need | Fixtures: opposing arrivals at a gap, leader death and succession, a split at the ticking edge and the reunion. None exists |
| Persist group membership across a restart | Question 1 defines "back together", and a restart test shows herds form differently | The restart fixture of S-1: does not exist |
| A steering cap that scales with herd size | S-1 shows more guard stops or visibly old headings at 50 or 100 | Guard-stop counter: does not exist. HS:119-121 sets the cap as the budget |
| Node pooling | Allocation per search is a real cost | JFR (D415) |
| Heading-change cost in the search | Stalls at the hard turn gate | The gate is not built. No stall counter exists |
| Cap on animals in the nearest distance band | BH.1 Load B is over budget | BH.1 Load B, with the band-0 overrides of BL:6638 intact |
| Goal field for a fixed pen goal (feeder, water edge) | Repeated feeder and water trips show searches as a main cost | BH.1. No trip scenario at 50 or 100 exists |
| All 12 heading slots drawn for the selected animal | A wrong heading that the drawn target and heading (`HerdDebugVisuals.java:160-179`) cannot explain | Playtest |
| Departure stagger; per-player hunted cooldown; roles at a noise | A playtest report | Playtest. `countPathStarts` cannot tie a search to a noise |

## 6. Rejected

| Item | Reason |
|---|---|
| Crowd solvers (ORCA, RVO) | They assume disc bodies (HM:519, HM:994). HM:519 keeps one case open: head-on oscillation of capsule spacing. No measured need. |
| Pathfinding off the game thread | BL:6688: out of scope, "Measure first". Nothing is measured yet. |
| A second pathfinder in any form (JPS, hierarchy, navmesh, D* Lite, hybrid A*, sliced search, heuristic rewrite, whole-path cache) | HS:151: "Keep it. Do not write a pathfinder." No measured need. Short searches are not the reason: a 24-block leg limits target distance, not detours, need walks, flee or failed searches. |
| Nearest-k neighbour cap | The guard, masks and unstack loop over every member (SOC `HerdBodies.java:176-311`). A cap lets a member walk into a mate that is not on its list. |
| Lower guard rate far from players | The guard stops a body at walls and mates on the tick it happens (`HerdMoveControl.java:1040-1056`). |
| GOAP, HTN, full utility scoring | The plan has a fixed activity ladder (BL:2996). No measured need, and no cost comparison exists. |
| Offline simulation of unloaded herds | No plan line asks for it. D467 covers missed dawns only. Question 1 covers what the player sees. |
| Motion tables that need transition clips | Those clips do not exist. Reuse of existing clips is not rejected (stride warp, section 5). |
| Alarm delay by distance | Thin evidence. Its id jitter can reverse the distance order. It needs more state than the first draft claimed. |
| Path budget charged when the walk target is set | A walk target is not a search. SBL searches later and can search twice (A-3). |
| Turn-rate formula | D346 is answered. The formula and its values belong to implementation and playtest. |
| Width priority between herds | Unproven. The narrower animal needs room to retreat. BL:4889 and BL:5120 already cover cross-herd yielding. |
| Activity-history recorder | No need shown. The Debug Stick already shows activity and need (BL:3118, BL:3476-3477). |

## 7. Questions for the lead

**1. The tail of a large herd is in chunks that have stopped ticking, and the head keeps moving. What should the player see? What counts as "back together" when the player returns?**
- Today: the unloaded animals stay members (fact 8). The leader slows for at most 200 ticks, then walks on (BL:4794). Whether the tail catches up over a long distance is not measured.
- If the herd must stay one herd: it needs a rule for the leader at the ticking edge, and perhaps saved membership (section 5).
- If the tail may become its own herd: the existing split and join rules cover it. Nothing new is built.
- This answer decides whether a large herd needs one social identity at all.
- **Lead, 2026-12-02: lean "the tail becomes its own herd". Decide after the S-1 measurement.** Until then nothing new is built for this.
- Note: this lean and the lean on question 2 pull in different directions. A tail that drops off as its own herd leaves one social herd. S-1 must show how often the tail separates before both can be settled.

**2. Is a herd of 50 or 100 one social herd to the player (one group to breed within, feed and own), several independent herds, or one social herd with movement sub-groups?**
- One social herd, one moving body: needs the planned trail growth and a good S-1 result.
- Independent herds: the existing split rule (D106) gives this. They do not travel together. Breeding and feeding order stay inside each group (BL:4994, BL:4954).
- One social herd with movement sub-groups: a new coordination layer (section 5).
- The evidence is thin. No source gives a size at which one formation fails, and no timing exists. S-1 comes first; this answer can wait for it.
- **Lead, 2026-12-02: lean "one social herd with movement sub-groups". Decide after the S-1 measurement.** The coordination layer stays in section 5 until then.

**3. Should a threatened herd share one escape direction, while each animal keeps its own immediate escape?**
- Either way, these stay: individual flight (D218, BL:5280-5282), the herd alarm and the cross-species alert (BL:4937-4941, D63).
- Yes: the herd runs off as one body. An animal whose shared route is unsafe escapes on its own. It becomes the coordinated-flight item of section 5, with its tests.
- No: each animal runs by its own rule, and the herd gathers again by the existing herd rules.
- No playtest evidence exists for either answer.
- **Lead, 2026-12-02: lean "shared escape direction". Decide after a playtest.** Individual flight is built first, as planned. Coordinated flight stays in section 5 until the playtest.

## 8. Not verified

- No timing and no player-visible outcome is measured. Every millisecond figure in the plan and the notes is an estimate.
- Whether each proposed test passes on today's code.
- The 1.20.1 vanilla source was not re-read. The arrival row rests on the 26.2 code.
- No animation, model or texture file was opened. Clip existence per species is not checked here.
- The scan body of SBL `NearbyLivingEntitySensor` was not read; fact 5 rests on its default radius only.
