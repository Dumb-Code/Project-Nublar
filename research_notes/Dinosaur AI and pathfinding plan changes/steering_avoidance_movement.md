# Local movement for game agents: steering, path following, avoidance, formations, stuck recovery, budget, testing

Research date 2026-12-01. Public sources only. Confidence tags: HIGH = primary text read in full or in the relevant part; MEDIUM = primary but only part read, or a third-party copy of a primary talk; LOW = reasoning or thin evidence; UNVERIFIED = only a search snippet or secondary summary. Every number below comes from a cited source unless it is marked "mod value" (read from the repo). I chose no numbers.

Local copies of the Game AI Pro chapters (converted to text) are in the scratchpad: `C:\Users\kgumm\AppData\Local\Temp\claude\f7662c80793aaf73\a891190a-744a-476b-a414-ceac3275c5f1\scratchpad\` (folders `pdf1` Fray, `pdf2` anticipatory, `gap2_20` group navigation, `gap1_21`, `gap1_24`, `gap1_25`, `gap1_39`, `gap1_14`, `flow`, `gap2_17`, `gap3_15`, `gap21_01`, `coulter`).

Already covered by earlier notes and NOT repeated here: Pottinger priorities, ORCA and RRVO basics, Annotated A* and Hybrid A*, the Citadel stuck tiers, Detour per-size navmeshes (`research_notes/Multipart hitbox hybrid design/game_ai_large_agents.md` sections 1 to 6, `sources_movement.md`); stride tied to distance, play rate within about 20 %, Horizon turn-response lag, second-order dynamics (`research_notes/Agent quality rules beyond Minecraft/professional_creature_animation.md`).

## Existing code and settled decisions (read first)

What the mod already does, so proposals build on it (graphify located the files; lines read from source):

1. Context steering: `ContextSteering.java:16` has 12 headings of 30 degrees (`HEADINGS`, `STEP_DEGREES`). Interest is cosine to the wanted direction minus 0.002 per degree of turn beyond one tick's turn (`:21`, `interest` at about `:123`). `pick` (about `:141`) takes the best unmasked heading above a stop score of -0.3 (`:39`), and keeps the previous heading unless the new one wins by 0.05 (`HYSTERESIS`, `:34`). There is no sub-slot interpolation: the animal walks the slot heading. `HerdMoveControl.evaluate` (`:910`) builds the masks and dangers per slot from block probes at 1, 2 and 3 blocks (`PROBE_NEAR/MID/FAR`, `:106`), a member mask (a mate's hard minimum within 10 ticks of predicted motion, `maskedSpeed` `:789`), and a "near member" danger of 0.3 in the graze state only (`:942`). It runs every 2 ticks (`EVALUATE_EVERY_TICKS` `:116`), staggered by entity id and capped per herd (`cadence` `:771`, `DinoGroup.MAX_EVALUATIONS_PER_TICK`). `moveToward` (`:800`) sets a wanted position 2 blocks along the picked heading (`:895`) and vanilla `MoveControl` turns the body: max 10 degrees per tick (`Dinosaur.java:279`, one global constant), eased by `TurnEasing` (2, 4, 6, 8 degrees per tick ramp). Arrival and gap slow-down are in `ContextSteering.speedFactor` (`SLOW_RADIUS` 3.0, `:45`) and `matchedSpeed` (`:52`).
2. Formation: `FollowFormation.travel` (`:231`) steers each follower to a look-ahead point on the leader's trail (`LeaderTrail`, 128 points at 1.0 block spacing, `LeaderTrail.java:14`), offset by a lane, with speed from the arc gap. The wedge goes from 1 to 3 abreast to single file by `TravelOrder` and spacing rules (`engineering-backlog.md` about line 4793). Yielding: a walker stopped only by mates is "waiting", not stuck (`ContextSteering.yielding`); `HerdMoveControl.makeWay` (`:1264`) lets the higher rank ask the lower rank to side step, one answer per cooldown. Gait: `RunGait.java` walk or run with hysteresis (enter 1.05, exit 0.95 of a speed setting).
3. Stuck: `ProgressMonitor.java:11` (mod value: 40-tick window, 0.5 block of progress, waiting restarts the window), plus `blockedTicks >= 10` (`FollowFormation.java:76`); a stuck member asks for a fallback path 8 blocks ahead on the trail (`:74`), budgeted by `FallbackBudget` (2 per herd per tick). `unstack` (`HerdMoveControl.java:1170`) and side steps (`:608`) handle overlap. Debug: `HerdDebugVisuals.steering` (`:160`) draws target, heading and state colour only, not masks or dangers.

Plan state: part A items for turning (no turn on the spot D346; hard gate, soft gate, anti-orbit), stuck ladder, capsule spacing, corner clearance, view cones, cross-herd step-aside, `FallbackBudget` are listed in `engineering-backlog.md` 4848 to 4927 and are mostly unchecked. Plan text for stuck (60 counted ticks, trying at least a third, 2-block reset, lines 4919 to 4923) differs from the code (40 ticks, 0.5 block): see proposal R7.

Settled decisions that proposals must not reopen: D346 (no turning on the spot, turn rate falls with ground speed, a standing animal turns only while its legs step), D337 (turn lean deferred), D381 and D393 (ground sampler, IK weight follows gait, IK bands), D383 (wading slowdown start 90 %, cheaper path), D387 (stuck rung 8 directions, wide-body start node, hazard escape), D388 (nudge test item), D298 (short path repair, decision pending), D326 (distance switch gaps, pending), D273 and D478 (water trip, close up on arrival), 24-block loaded legs, at most 3 abreast.

## 1. Steering behaviours and context steering

### Takeaway
Reynolds' behaviours are the vocabulary, but his own text lists the failure modes of blending (cancelling sums, momentum, zero-speed turning). Fray's context steering fixes the cancelling problem by merging maps with max, masking by lowest danger, then picking interest; the mod already matches this design closely. The chapter gives no slot count, only "many fewer than you think", so 12 slots is the mod's own choice. The one Fray technique the mod lacks is sub-slot interpolation.

### Cited Findings
- Reynolds lists seek, flee, pursuit, evasion, offset pursuit, arrival, obstacle avoidance, wander, path following, wall following, containment, flow-field following, unaligned collision avoidance, separation, cohesion, alignment, flocking and leader following. Arrival: ramped speed = max speed x distance / slowing distance. Path following: predict a future position, project onto the spine, seek the projected point only if outside the radius. Leader following: arrive at a point behind the leader, step aside if in front, use separation. HIGH, primary page. [Reynolds, Steering Behaviors for Autonomous Characters](https://www.red3d.com/cwr/steer/gdc99/) (the fetched page did not describe a queuing behaviour; I found no queuing text there).
- Combination methods listed by Reynolds: switching, weighted sum truncated to max force (components "can cancel out"), momentum filtering, strict priority, prioritized dithering, prioritized acceleration allocation. His vehicle model "lets the vehicle turn at zero speed, which real non-holonomic vehicles cannot do"; seek overshoots like "a moth"; constant-T pursuit is poor up close. HIGH. Same URL.
- Fray: averaging chase and avoid gives a near-zero vector; weights and priorities only move the equilibrium; making chase obstacle-aware couples behaviours. Context maps: each behaviour writes an interest map and a danger map (arrays, one slot per heading); maps merge by slot-wise maximum, not sum; take the lowest danger, mask every slot with higher danger, pick the highest remaining interest; speed is proportional to the interest in the slot. F1 2011 code shrank by 4000 lines. HIGH. [Game AI Pro 2 ch.18](https://www.gameaipro.com/GameAIPro2/GameAIPro2_Chapter18_Context_Steering_Behavior-Driven_Steering_at_the_Macro_Scale.pdf)
- Fray, resolution: "you need many less than you think"; the chapter states no slot count. Cost is linear in slot count; map resolution can be lowered for distant entities as a fine-grained LOD. HIGH (and a gap: no recommended number).
- Fray, sub-slot: find the best slot, estimate where the gradients of the neighbouring slots would meet, back-project to a continuous direction. HIGH. Same chapter.
- Fray, flicker: blur the map after behaviours act; blend the previous update's map into the current one so high values "emerge over time" (a global hysteresis, no per-behaviour state). HIGH. Same chapter.
- Fray, adding behaviours: a target writes a lobe of interest over a range of slots with falloff, so "passing the target but just missing it" still scores; a racing line writes small interest everywhere with a peak at the line, so a differential always exists; an obstacle writes danger with intensity from distance plus a decreasing "skirt" at its edges to keep lateral separation (F1 skirt widths came from driver personality); a car ahead at racing speed is ignored, a slow or alongside car writes danger; braking is requested from the highest danger on the way from the current slot to the chosen slot, above a threshold, in proportion. HIGH. Same chapter.
- Group avoidance models differ: Fieldrunners 2 sums five behaviours greedily by priority under a force budget (flow field, obstacle avoidance, separation, alignment, cohesion). HIGH. [Game AI Pro 1 ch.24](https://www.gameaipro.com/GameAIPro/GameAIPro_Chapter24_Efficient_Crowd_Simulation_for_Mobile_Games.pdf)

### Inferences
- The mod's `pick` is Fray's "mask, then best interest" with a turn cost and hysteresis; the 0.05 hysteresis comment (`ContextSteering.java:25`) records a bug (adjacent heading could never win, P8a) that comes from the 30-degree quantisation. Sub-slot interpolation addresses that cause rather than the symptom. It is cheap (three scores already computed) but only safe if both neighbouring slots are unmasked. Needs a measured heading error before it is worth doing.
- Path following in context steering = an interest lobe around the direction to the look-ahead point. The mod already does this through `wanted` direction and cosine; it needs no new behaviour.
- Fray's "skirt of danger" is the simplest form of a soft separation margin; the mod uses it only in graze (0.3) and uses a hard mask in travel.
- 20-tick mapping: all of this is arithmetic on a 12-element array, evaluated every 2 ticks. Where it does not transfer: Fray's maps were evaluated every frame at 30 to 60 Hz for continuous 2D space; in Minecraft a heading is valid only if the box fits on the block grid, so masks need block probes (the mod's `BodyFit`), which cost more than the map arithmetic (not measured; the BH.1 profile section `herdMove` exists, `HerdMoveControl.java:689`).

### Gaps
- No published recommended slot count found in the chapter; Fray's own blog was not found by search.
- Fray gives no numeric hysteresis values; none are transferable.

## 2. Path following for bodies with inertia and a turning limit

### Takeaway
Look-ahead is the single tuning parameter of pure pursuit and works like damping; too long cuts corners (racing chapter says tie it to curvature or speed, by trial and error). Detour limits acceleration and slows on arrival by agent radius. Horizon's one documented fix for large bodies is a per-character maximum curvature, but its curvature-constrained path follower did not ship. Everything about turn-in-place, stops and starts that is "animation driven" needs transition clips and is out for this mod.

### Cited Findings
- Pure pursuit has one parameter, the look-ahead distance; longer look-ahead converges to the path "more gradually and with less oscillation" and acts as a damping factor, but the longer it is, the less curvy a path can be followed; for a given curvature many look-aheads (0 to 2r) fit equally. HIGH, primary. [Coulter, CMU-RI-TR-92-01](https://www.enseignement.polytechnique.fr/profs/informatique/Eric.Goubault/MRIS/coulter_r_craig_1992_1.pdf)
- Racing chapter: aim at a point ahead to smooth steering; on a sharp corner a larger look-ahead "will make the AI cut across the inside"; relate look-ahead to curvature and/or speed; "exact formulation tends to be a matter of trial and error"; a "runner/rabbit" object advanced along the line by current speed. Corner speed is a function of curvature radius; predict speed under full braking and compare to the maximum speed at future nodes, or bake speed hints. HIGH. [Game AI Pro 1 ch.39](https://www.gameaipro.com/GameAIPro/GameAIPro_Chapter39_Representing_and_Driving_a_Race_Track_for_AI_Controlled_Vehicles.pdf)
- Detour crowd: steer direction from the first two path corners (`dir = dir0 - dir1*len0*0.5`), at most 4 corners looked ahead, "actual number of useful corners will be one less"; arrival `slowDownRadius = radius*2`, speed scale = distance to goal / slowDownRadius; velocity change clamped by `maxAcceleration * dt`; position moves only if speed above 0.0001. HIGH, primary source code. [DetourCrowd.cpp](https://raw.githubusercontent.com/recastnavigation/recastnavigation/main/DetourCrowd/Source/DetourCrowd.cpp), [DetourCrowd.h](https://github.com/recastnavigation/recastnavigation/blob/main/DetourCrowd/Include/DetourCrowd.h)
- Horizon Zero Dawn (Berteling, GDC 2018, slides via a SlideShare copy): Bezier path smoothing was used and worked for all characters; it "deviated a lot from the original straightened path" and made max curvature hard to respect. A clothoid (curvature-constrained) follower with a default turn circle from desired speed, max curvature and sharpness was presented "did not ship". Separate navmeshes for small, medium and large robots. Animation motion tables give stop prediction and animation warping. MEDIUM (third-party slide copy, talk not watched). [Slides](https://www.slideshare.net/slideshow/beyond-killzone-creating-new-ai-systems-for-horizon-zero-dawn-slide-78/101298355)
- Animation-driven locomotion (Bulletstorm): needs start, stop and sharp-turn clips; plan at most two or three path segments ahead; keep path points a minimum length apart; fail-safe is stop at the turn point, step, then go. HIGH, but needs animation assets. [Game AI Pro 1 ch.25](https://www.gameaipro.com/GameAIPro/GameAIPro_Chapter25_Animation-Driven_Locomotion_with_Locomotion_Planning.pdf)
- Formation turning: steering circles of the formation's turn radius give a path to an end pose that never needs a sharper turn than the formation can make. HIGH. [Game AI Pro 1 ch.21](https://www.gameaipro.com/GameAIPro/GameAIPro_Chapter21_Techniques_for_Formation_Movement_Using_Steering_Circles.pdf)
- Unreal Stride Warping changes the animated stride to match capsule speed and works only with animation root motion; Orientation Warping aligns leg IK to the movement direction. MEDIUM (docs via search snippets). [Pose warping](https://dev.epicgames.com/documentation/unreal-engine/pose-warping-in-unreal-engine)

### Inferences
- Simplest code-only form for D346: turn rate = ground speed x species max curvature, capped by a species max rate, with a floor while the legs step. This gives a turn circle (radius = 1 / max curvature) that scales with body size and falls with speed by itself. The mod has one global 10 degrees per tick for every species (`Dinosaur.java:279`; check whether a species override exists before building). The Horizon "default turn circle from desired speed and max curvature" is the published precedent; the follower itself did not ship, so only the parameter idea transfers.
- The mod's `SLOW_RADIUS` 3.0 (`ContextSteering.java:45`) is fixed; Detour scales it with agent radius. For big bodies the arrival radius should follow the turn circle. Not needed until an arrival overshoot is measured.
- Turn-in-place clips, start and stop clips, stride warping need animation data: not allowed unless a clip exists (project rule). The mod's existing answer (play rate within about 20 %, `MovementGait`) is code only.
- 20-tick mapping: curvature-limited turning is one multiply per tick on top of vanilla `MoveControl`'s yaw limit. Where it does not transfer: Minecraft's `MoveControl` turns toward the wanted position with its own limit, so the rule must live in the wanted-yaw step (the mod already owns `TurnEasing`).

### Gaps
- No public GDC source found for Monster Hunter, ARK, JWE or similar large-creature turning (same as the earlier note). Horizon talk video not watched; slides are third-party.
- Backing out of dead ends: no new published design beyond the staged ladders in the earlier note.

## 3. Local avoidance among agents of different sizes

### Takeaway
Engines ship small, bounded avoidance (Detour: 6 neighbours, sampled velocities, then a push-apart pass), not a guarantee. For different sizes the published simple answers are priority numbers (Unity), mass-or-energy-weighted separation (Fieldrunners) and one avoidance shape per body (a hull, not several circles). ORCA, RVO and time-to-collision force models solve crowds of hundreds of disc agents and are overkill for herds of up to 20 whose bodies the mod already masks by predicted motion.

### Cited Findings
- Time-to-collision model: solve the quadratic for contact time of two discs at constant velocity; force direction = predicted positions at contact pushed apart; magnitude (tH - tau)/tau, capped (cap 20 in the chapter's units); goal force k(vg - v), k = 2; time horizon is the key parameter: 0.1 s lets agents collide, 4 s gives "high-quality anticipatory motions", 20 s separates agents unnaturally (walkers at 1.5 m/s). Neighbours by grid or k-d tree, fixed maximum neighbours, "thousands of agents per frame on modest hardware" (no number given). HIGH. [Game AI Pro 2 ch.19](https://www.gameaipro.com/GameAIPro2/GameAIPro2_Chapter19_Guide_to_Anticipatory_Collision_Avoidance.pdf)
- Same chapter: a personal-space model (field of view about 100 degrees each side, distance-to-collision between dmin and dmax, random perturbation to break symmetry); ORCA adds reciprocity and linear constraints and drops constraints from far agents when overconstrained (minor fleeting collisions); Herd'Em! feeds boids forces to ORCA as the goal velocity with a small time horizon. HIGH.
- Detour: `DT_CROWDAGENT_MAX_NEIGHBOURS` 6, `MAX_CORNERS` 4, 8 shared avoidance configurations; `collisionQueryRange` suggested radius*8; separation weight `w*(1-(dist/range)^2)`; after avoidance a push-apart pass of 4 iterations at factor 0.7; header comment says crowds are meant to be "between 20 and 30" agents. HIGH (code), the "20 to 30" line MEDIUM (read through a fetch summary of the header). Same Detour URLs.
- Unity: `avoidancePriority` 0 to 99, 0 most important, default 50; agents with lower priority (larger number) are ignored while an agent avoids. MEDIUM (search snippet of the scripting API). [NavMeshAgent.avoidancePriority](https://docs.unity3d.com/ScriptReference/AI.NavMeshAgent-avoidancePriority.html)
- Unreal: two systems, RVO (in the Character movement component, "does not use the navigation mesh", agents can leave the navigable area, has a priority system) and Detour crowd (configurable, fixed max agents and a project-wide max agent radius); "should be used exclusively". HIGH. [Epic docs](https://dev.epicgames.com/documentation/unreal-engine/using-avoidance-with-the-navigation-system-in-unreal-engine)
- Different sizes: Fieldrunners 2 scales each separation force by the ratio of the neighbour's kinetic energy to the unit's, so lighter and slower units "more readily yield to larger, less maneuverable units"; obstacle avoidance is a side-step force perpendicular to velocity. HIGH. Game AI Pro 1 ch.24 (URL above).
- Elongated bodies: Assassin's Creed Syndicate tried circles (agents walked far from the vehicle), ellipses (still wide) and several ellipses (a nook between horse and carriage where an agent "oscillate[s] between both parts and then get[s] stuck"); it shipped a convex hull of the parts, grown by the agent radius so the agent is a point. HIGH. [Game AI Pro 3 ch.15](https://www.gameaipro.com/GameAIPro3/GameAIPro3_Chapter15_Steering_against_Complex_Vehicles_in_Assassin%E2%80%99s_Creed_Syndicate.pdf)
- RVO-like methods enforce safe distances that "might forbid close formations"; group members should differentiate peers or react only to imminent collisions; a disc for a whole group is very conservative, use an oriented box. HIGH. [Game AI Pro 2 ch.20](https://www.gameaipro.com/GameAIPro2/GameAIPro2_Chapter20_Hierarchical_Architecture_for_Group_Navigation_Behaviors.pdf)
- ORCA with non-discs: "may deadlock when polygonal shapes are used"; in a corridor two groups crossing get stuck in the middle (UMN C-Nav paper). UNVERIFIED (search snippets of RRVO and C-Nav papers, not the originals). [RRVO page](https://parasollab.web.illinois.edu/research/rrvo/)
- A "choreographer" virtual entity is named as the pattern for "traffic management around a door". HIGH (Game AI Pro 2 ch.20).

### Inferences
- The mod's member mask (hard minimum against a mate's predicted position, 10 ticks, `HerdMoveControl.evaluate`) is a short-horizon time-to-collision test. The chapter's horizon numbers (0.1 s bad, 4 s good) are for humans at 1.5 m/s and are not transferable; the mod's 10 ticks is 0.5 s. Whether it is short enough to cause late swerves is a playtest question, not a source finding.
- Small yields to large: the cleanest form for the mod is one comparator (body width, then id) used by the existing ask protocol across herds and species, not a new force.
- ORCA, RVO, TTC forces: overkill here. Cost scales with neighbours, the mod needs a result for at most about 20 bodies that already have rank, side-step and unstack rules; they would also fight the formation (Game AI Pro 2 ch.20) and add continuous velocity state that vanilla `MoveControl` does not take.
- Overlap and push: Detour lets agents overlap and then pushes apart; the plan already decided "vanilla pushing keeps bodies apart" and members pass through mates only on fallback paths. CONFIRMS.
- 20-tick mapping: a unit-test-friendly pure function. Not transferable: Detour's navmesh clamping of positions (no navmesh in the mod; the block-grid probes play that role).

### Gaps
- No documented per-body-size limits for Unity avoidance found beyond the priority number; Unreal RVO radius is per movement component.
- ORCA failure modes with non-discs rest on secondary sources.

## 4. Formations and group travel

### Takeaway
The published group recipe is one path per group, per-member steering to slots, group speed capped below the slowest member, group turn rate that accounts for width, single-file reconfiguration when clearance drops, and extrapolated slot targets to avoid jolts. The mod's trail-based wedge already does this. Flow fields are for hundreds or thousands of agents.

### Cited Findings
- Taxonomy: flocks, formations, small social groups; social groups use abreast formation in free space, compact to a V when constrained and a lane at high density (survey results cited by the authors), and "are able to split and merge back". HIGH (as a report of surveys). Game AI Pro 2 ch.20 (URL above).
- A virtual group entity is preferred over a leader-as-anchor; group position is the barycentre, orientation tied to velocity, group max speed below the smallest member max speed, group max rotation rate must consider member speed and group width. HIGH. Same chapter.
- One path query per group; a group may use narrower passages by reconfiguring, so the path cost of a narrower shape must be "comparable to the cost of taking a longer path". HIGH. Same chapter.
- Slot assignment: greedy nearest slot makes members cross and circle; optimal is O(n!); a good no-role solution is to sort slots spatially, sort members the same way and assign the i-th to the i-th. HIGH. Same chapter.
- Blind following: members set to slot positions; better, steer to the slot extrapolated by group velocity over a time longer than one frame (avoids jolts); the extrapolation time sets how tight or loose the formation is. Autonomous following adds collision avoidance so members can break formation through gaps. HIGH. Same chapter.
- Formation adaptation: five formations, three interpolated candidates each, 15 evaluated per step, with an RVO-like cost. HIGH. Same chapter. Deep hierarchies add one update of delay per level. HIGH.
- Steering-circle formations: column style moves each unit toward the unit ahead until touching; band style keeps rows. HIGH. Game AI Pro 1 ch.21.
- Flow fields: Supreme Commander style flow field tiles target "hundreds to thousands" of agents on massive maps; three field types (8-bit cost, integration, flow), a line-of-sight flag where an agent ignores the field and steers to the goal. HIGH. [Game AI Pro 1 ch.23](https://www.gameaipro.com/GameAIPro/GameAIPro_Chapter23_Crowd_Pathfinding_and_Steering_Using_Flow_Field_Tiles.pdf) Congestion maps target "tens or hundreds of thousands". HIGH. [Game AI Pro 2 ch.17](https://www.gameaipro.com/GameAIPro2/GameAIPro2_Chapter17_Advanced_Techniques_for_Robust_Efficient_Crowds.pdf)

### Inferences
- CONFIRMS: trail following (one path, per-member steering), at most 3 abreast to single file, the leader waiting for followers (group speed bounded by slowest), look-ahead slot targets (the mod's look-ahead on the trail is the "extrapolated slot").
- Not yet in the mod (unchecked): sorted slot assignment. The mod orders followers by arc on the trail (`group.travelOrder`), which is the same idea along one axis; I did not check re-assignment when a member joins, which the plan lists as handled by the leader rebuilding the order.
- Flow fields, congestion maps, steering-circle end poses, 15-candidate formation search: overkill for herds of up to 20 over 24-block legs. A trail is already a one-dimensional flow field.
- Where it does not transfer: the sources assume a navmesh with continuous space; the mod's single-file case is decided by block-grid clearance.

### Gaps
- No published source found for stragglers and catch-up speed rules (the mod's 1.2 catch-up is its own). RTS talks (StarCraft II, Company of Heroes) not found as text; only Game AI Pro and an existing Pottinger note were used.
- Herd or wildlife movement talks: none found.

## 5. Terrain handling for big bodies

### Takeaway
I found no professional source that adds to what the plan already decides (D380 to D393: block-top ground sampler, body lean, wading to 0.55 of height, IK bands). Do not propose anything here.

### Cited Findings
- Reynolds: vehicles that hug a surface take their roll from the surface normal; Detour zeroes the vertical component in steering and constrains the position to the navmesh. HIGH for both facts, but neither is about slope pitch of large bodies. Reynolds URL and DetourCrowd.cpp above.
- Search for GDC quadruped slope pitch and foot placement returned only robotics papers and student write-ups. UNVERIFIED, not used.

### Inferences
- Pitch and roll belong to the client layers already planned (leg IK, body pose); movement only needs to guarantee that the box fits on the block grid (`BodyFit`, already there).

### Gaps
- Drops and water entry, shallow versus deep speed: no source found beyond the plan's own D383.

## 6. Stuck detection and recovery

### Takeaway
Detour has no stuck detection at all; the stuck design is the mod's own. The only published structure is the staged ladder in the earlier notes. The most useful new finding is for testing: repeat a scenario until it fails and keep a record. The mod's plan and code disagree on thresholds.

### Cited Findings
- `DetourCrowd.cpp` has no stuck detection or recovery timer; it replans after `TARGET_REPLAN_DELAY` 1.0 s when fewer than 10 path polygons remain and the target is not reached, quick search limit 20 iterations, path queue of 8 agents with 100 iterations per update, topology optimisation 1 agent per 0.5 s. HIGH. URL above.
- Failures in shipped engines show as agents that stay stuck at a navmesh spot "forever" (forum threads). LOW (anecdotes). [Unity forum](https://discussions.unity.com/t/agent-stuck-on-cursed-navmesh-position-generating-0-corner-paths/856631)
- EA SEED built sandboxes where some areas trap agents and the goal is to find them all; The Division used server and client bots first to test navmesh coverage. MEDIUM (search summaries). [arXiv 2103.15819](https://arxiv.org/pdf/2103.15819.pdf), [Gamasutra](https://www.gamasutra.com/design/the-secret-ai-testers-inside-tom-clancy-s-the-division)
- AC Syndicate: several ellipses on one body create a nook where an agent oscillates and sticks (see Q3). HIGH.

### Inferences
- Code against plan: `ProgressMonitor` (40 ticks, 0.5 block) versus plan text (60 counted ticks, a third trying, 2-block reset). One of them is stale. They would give different stuck rates, so a test written against the plan text could fail on correct code.
- Corner trapping and oscillation: both appear as low displacement, so the displacement window already catches them; a separate flip counter is a diagnostic, not a trigger.
- Teleport as a last resort: no studio policy found; the mod has a snap rung (D387 area) and that choice is already the lead's.

### Gaps
- No published thresholds for stuck windows from studios (Detour has none). No published recovery-loop guard.

## 7. Speed, acceleration and gait

### Takeaway
Engines clamp the velocity change per step (Detour `maxAcceleration`), slow on arrival by body size, and brake before corners by predicting speed. The mod already has gait hysteresis (`RunGait`), arrival and gap slow-down, and speed matching; I found no external source for gait hysteresis values.

### Cited Findings
- Detour `integrate`: `dv` clamped to `maxAcceleration*dt`. HIGH.
- Goal force k(vg - v): "if k is too low, agents lag behind changes in their goal velocity"; too high overwhelms avoidance (k = 2 used). HIGH (Game AI Pro 2 ch.19).
- Racing: brake by comparing predicted braking speed with the maximum speed at upcoming nodes, or bake speed hints at nodes; recalc "every few frames". HIGH (Game AI Pro 1 ch.39).
- Group max speed below the slowest member; group rotation rate depends on width (Game AI Pro 2 ch.20). HIGH.
- Fieldrunners: agility = max force / mass, so heavy units accelerate slowly; separation weighted so light units yield. HIGH (Game AI Pro 1 ch.24).

### Inferences
- Mass can read through a per-species acceleration cap on ground speed (one clamp per tick). The mod's `TurnEasing` already ramps turn rate; a matching speed ramp would need a check of how `GroundSpeed` and vanilla speed handle acceleration. Not read.
- Gait hysteresis: no external source; the mod's own band is 0.95 to 1.05 of one speed setting.

### Gaps
- Stamina or sprint rules for chases: no source in scope found. Slowing in turns: only the racing-chapter braking rule.

## 8. Budgeting and scheduling

### Takeaway
Published budgets are small fixed caps per step (neighbours, corners, queue iterations, optimisation agents) plus time slicing. The mod already staggers and caps evaluations per herd. Distance LOD alone is "only marginally acceptable" in the one study that measured it; do not add LOD without a profile.

### Cited Findings
- Navigation is updated in partial steps so costly parts (decision, pathfinding) run at lower rate than cheap ones (steering, locomotion). HIGH (Game AI Pro 2 ch.20).
- Detour budgets: path queue 100 iterations per update, topology optimisation 1 agent per 0.5 s, 6 neighbours, 4 corners. HIGH (source).
- Context map resolution can be lowered for far entities as a fine LOD; cost is linear in slots. HIGH (Fray).
- LOD Trader: distance-based LOD picking was "only marginally acceptable" and needed conservative thresholds to hold the frame rate; the trader solves LOD per frame in 57 microseconds (0.17 % of the target frame time). MEDIUM (read by grep of the chapter, not in full). [Game AI Pro 1 ch.14](https://www.gameaipro.com/GameAIPro/GameAIPro_Chapter14_Phenomenal_AI_Level-of-Detail_Control_with_the_LOD_Trader.pdf)
- Anticipatory model: prune neighbours with a grid and a fixed maximum, making cost near linear. HIGH.
- Graham Pentheny's mobile crowd chapter and Treyarch scrubbing chapter give no per-agent numbers I could use.

### Inferences
- The mod already has the capped, staggered form (`cadence`, `tryEvaluate`) and a profiler push (`HerdMoveControl.java:689`). The unmeasured cost is the block probes; the plan puts that in BH.1.
- The LOD Trader is overkill for this mod.

### Gaps
- No measured per-agent cost from a published steering system in ms (Detour and the chapters give none). The mod's cost per tick per animal is not measured in this note.

## 9. Testing movement

### Takeaway
The best published guidance is cheap and specific: write tests with a timeout, start from two characters, add pause, cancel, restart and repeat-until-fail, and test pure maths as unit tests. Add metrics and invariants as per-scenario log lines. Visual debugging of context maps is the biggest tool the mod lacks.

### Cited Findings
- "Most AI bugs are reproducible with two characters" (the author's claim, by analogy to studies in other fields: 96 % of concurrency bugs with two threads, 84 % of distributed bugs with two computers, 98 % with three). Tests wait for a condition with a time-out and a message; a test over 10 ms is rewritten or deleted for unit tests; tests can be paused, cancelled, restarted and repeated until a rare failure shows; tests set up their level in content and assert on specific causes, not "side with ten wins". HIGH. [Game AI Pro Online 2021 ch.1](https://www.gameaipro.com/GameAIProOnlineEdition2021/GameAIProOnlineEdition2021_Chapter01_Automated_AI_Testing_Simple_tests_will_save_you_time.pdf)
- An in-game recorder that records per-frame state so the simulation can be scrubbed backwards without determinism. HIGH (title and intro read). [Game AI Pro 3 ch.6](https://www.gameaipro.com/GameAIPro3/GameAIPro3_Chapter06_Debugging_AI_with_Instant_In-Game_Scrubbing.pdf)
- Bot-based navigation testing (stuck areas, coverage): see Q6 sources. MEDIUM.
- Footskate: Kovar, Gleicher and Schreiner treat foot sliding as a defect to clean in the animation; I found no numeric slide metric in the abstract. UNVERIFIED. [Footskate cleanup](https://research.cs.wisc.edu/graphics/Gallery/kovar.vol/Cleanup)

### Inferences
- The metrics the lead listed (time to goal, path deviation, collision count, stuck count, heading flips per second) are not defined by any source; they are the mod's own definitions. State thresholds only after the first run gives a baseline (do not guess N).
- Existing: `ContextSteeringTest` (unit tests) and `HerdGameTests` (world tests) exist; I did not check which metrics they log.
- The mod's debug draw (`HerdDebugVisuals.steering`) shows heading and target only. Drawing the 12 mask and danger values is the equivalent of Fray's map picture.

### Gaps
- No public numeric foot-slide metric. No published soak-test durations for AI movement.

## Candidate proposals

Fields: simplest form | cost per tick per animal | new state | verdict. Cost "not measured" means no source and no mod profile; the profiler section `herdMove` exists for the first measurement. Tag = relation to the plan decision.

| # | Proposal | Problem it solves | Evidence | Simplest form | Cost per tick per animal | New state | How a test proves it | Tag | Code or clips | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|
| R1 | Movement metrics and invariants harness: log per scenario time to goal, path length over straight line, heading changes per second, min separation, yaw change per tick, stuck episodes; fail on body in solid, yaw step above the cap, speed above ceiling | Regressions in movement have no number; the thresholds come from the first baseline | Skarupke ch.1 (time-outs, specific tests); metric definitions are the mod's own | A small pure class that a GameTest feeds each tick; log one line per scenario end | None at runtime (test only) | None in saves | Run the existing herd scenarios; the harness must pass today's good runs and fail a deliberately broken run (heading hysteresis set to 0) | ADDS | code only | DO |
| R2 | Two-agent and gate scenarios first: gate pass, corridor turn of a given width, head-on big versus small in a corridor, herd passes a gap and re-forms, repeat each N times with different seeds and report failures | Rare jams and flip-flops | Skarupke (two-character repro, repeat until failure) | Parametrised GameTest over body width and corridor width; the result is a pass count | None at runtime | None | Failure rate stays 0 over the repeat count | ADDS | code only | DO |
| R3 | Reconcile the stuck rule: plan text (60 counted ticks, a third trying, 2-block reset) and `ProgressMonitor` (40 ticks, 0.5 block) must say one thing; add one log line per stuck episode (tick, position, rung, blocks or members) | Test written to the plan text fails on correct code, or the reverse | Code `ProgressMonitor.java:11` against plan lines 4919 to 4923; Detour has no stuck logic to copy | Edit the plan text or the constants, whichever the lead chooses; log line in the existing report path | One compare per tick (existing); not measured | None | Unit test on `ProgressMonitor` with a walker that moves 0.4 and 0.6 blocks in 40 ticks | CONFIRMS D387 (stuck rungs) | code only | DO |
| R4 | Per-species max curvature: ground turn rate = speed x curvature, capped by a species rate, with the D346 floor while legs step; arrival radius follows the turn circle | One global 10 degrees per tick makes a Brachiosaurus turn like a Gallimimus; D346 has no formula yet | Horizon slides (max curvature, turn circle; follower did not ship); Coulter; Reynolds zero-speed turn; Game AI Pro 2 ch.20 (rotation rate depends on width) | Two new species config values; one `min` in the existing `TurnEasing` target rate | One multiply; not measured | Two numbers per species in data; none in saves | Unit: radius of a circle walk at speed v is at least 1 / curvature; GameTest: the largest species U-turns in an open arena without a stuck report and does not enter a corridor narrower than its turn needs | CONFIRMS D346 (gives it a formula) and ADDS per-species values | turn-in-place at slow speed needs a check against existing clips (D346) | DO |
| R5 | Draw masks and dangers per slot in the herd debug view (12 short coloured ticks round the animal) | Wrong picks are hard to explain from heading and target alone | Fray (maps are the thing to look at); mod `HerdDebugVisuals.java:160` | Extend layer 1 by one loop over the 12 stored arrays | Debug only | None | A screenshot of a wall and a mate shows masked slots in the expected places | ADDS | code only | DO |
| R6 | One comparator for who yields across herds and species: body width, then id, feeding the existing ask and yield protocol | Cross-herd and mixed-size meetings have no rule except within-herd rank | Fieldrunners (light yields to heavy); Unity priority number; plan item "members of different herds step aside" | Replace the rank test for non-members with this comparator | Only when two bodies conflict; not measured | None | Two-agent scenario (R2): small and large meet head-on in a corridor; the small one always yields, no deadlock over repeats | ADDS (to an existing plan item) | code only | DO |
| R7 | Sub-slot interpolation: refine the picked yaw by the neighbouring scores, only if both neighbours are unmasked | 30 degree quantisation (P8a symptom; zig-zag) | Fray 18.4.4; code comment `ContextSteering.java:25` | Parabola through three scores, clamp to plus or minus 15 degrees | Three reads; not measured | None | R1 heading-error metric in open ground above half a slot; after the change the median error drops | ADDS | code only | DEFER until R1 shows a median heading error above half a slot (15 degrees) in an open-ground run, or a wall-hugging playtest finding |
| R8 | Member danger skirt in travel (partial danger on slots next to a member-masked slot) | Followers pass mates at the hard minimum | Fray skirt (F1 lateral separation) | Add 0.3-style danger to neighbours of a member-masked slot in TRAVEL | 12 writes; not measured | None | Cross-herd pass test: min separation above the hard minimum | ADDS | code only | DEFER until the cross-herd scenario shows touching at the hard minimum |
| R9 | Look-ahead tied to speed and curvature on the trail | Corner cutting at look-ahead | Coulter; Game AI Pro 1 ch.39 ("trial and error") | Look-ahead = fixed minimum plus speed times a seconds value | One multiply | None | R1 path deviation on a trail with a right-angle bend | ADDS | code only | DEFER until R1 shows inside-corner clipping |
| R10 | Lower evaluation rate or slot count for herds far from the player | Cost of many herds | Fray (resolution LOD); Game AI Pro 1 ch.14 (distance LOD only marginal) | Reuse `cadence`, add a distance term (value from profile) | Saves cost; not measured | None | BH.1 profile with many herds | CONFIRMS D326 area (distance switch gaps) | code only | DEFER until BH.1 shows `herdMove` over its budget |
| R11 | Group speed cap below slowest member; slot target extrapolated by group velocity | Followers jolt or leave behind | Game AI Pro 2 ch.20 | Already present (leader waits, slot on look-ahead) | existing | existing | Existing herd tests | CONFIRMS | code only | DO nothing (already built) |
| R12 | One avoidance envelope per body (capsule or hull), never several circles | Nook oscillation | AC Syndicate | Plan item "capsule herd spacing" | existing | existing | R2 head-on test with long bodies | CONFIRMS | code only | DO nothing (already planned) |
| R13 | Stride warping, motion tables, transition clips | Foot slide at speed changes | Unreal pose warping; Horizon; Game AI Pro 1 ch.25 | needs animation data | n/a | n/a | n/a | n/a | needs clips | REJECT: needs assets that do not exist; the mod's play-rate rule is enough |
| R14 | ORCA, RVO, time-to-collision force model | Many-agent avoidance | Game AI Pro 2 ch.19; Detour | a simple rule is enough: the mask plus rank asks | per agent neighbours; not measured | velocity per agent | n/a | n/a | code only | REJECT: built for hundreds of discs, conflicts with formations, overkill for up to 20 bodies |
| R15 | Hybrid A*, steering-circle end poses, clothoid followers, convex-optimised smooth paths, flow fields, congestion maps, LOD Trader | Large-scale or end-pose problems | Game AI Pro 1 ch.21, 23, 14; Game AI Pro 2 ch.17; Game AI Pro 3 ch.20 | a simple rule is enough: trail following and R4 | n/a | n/a | n/a | n/a | code only | REJECT: scale or complexity far above need; Horizon's clothoid follower did not ship |
| R16 | Group formation adaptation by evaluating 15 candidate formations | Squeezing through gaps | Game AI Pro 2 ch.20 | the mod's wedge to single file by clearance | n/a | n/a | n/a | n/a | code only | REJECT: the plan already has one deterministic switch |

### DO list ranked by benefit against cost
1. R1 metrics and invariants harness (test only, no runtime cost, makes every later change measurable).
2. R2 two-agent, gate and corridor scenarios with repeat counts.
3. R3 reconcile the stuck rule and log each episode (an edit and one log line).
4. R4 per-species curvature turn (small code, needs playtested values; closes D346's missing formula).
5. R5 mask and danger debug draw.
6. R6 size-based yield comparator (needed only when the cross-herd step-aside item is built).

### DEFER list and the finding that would wake each
R7 median heading error above half a slot in an open-ground run or a wall-hugging finding; R8 min separation at the hard minimum in the cross-herd scenario; R9 inside-corner clipping on a trail bend; R10 BH.1 `herdMove` over budget.

### Plainly overkill here
ORCA, RVO, time-to-collision force models, Hybrid A*, flow fields, congestion maps, steering circles, clothoids, LOD Trader, motion tables and stride warping. A mask, a yield rule, a trail and a curvature limit are enough for herds of up to 20 on a 20-tick server with vanilla `MoveControl`.

### Limits of this research
Read in full: Fray, anticipatory chapter, group navigation chapter, Detour crowd source, Coulter section 4, Skarupke. Partly read (headings and grep): flow field tiles, congestion maps, LOD Trader, animation-driven locomotion, racing chapter 39, scrubbing chapter, Assassin's Creed chapter (to the obstacle section). Not read: Game AI Pro 1 ch.22 and Game AI Pro 3 ch.18 beyond their openings, Pottinger primary text (earlier note), the Horizon talk video (slides only), StarCraft II and Company of Heroes talks (none found as text). I did not open, measure or judge any animation or art file.
