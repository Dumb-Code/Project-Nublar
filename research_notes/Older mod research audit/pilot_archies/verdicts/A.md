# Verdicts, group A: entity core, AI goals, control and pathfinding, components, projectiles

Plan read: `docs/plan/engineering-backlog.md` on `m1/fossil-to-egg` (line numbers below), `docs/plan/feature-specs.md`, `docs/codebase-analysis.md` 12.8 and the old report `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md`. Vanilla 26.2 checked through the minecraft-modding tools where a row says so.

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| A-001 | in plan | D744; backlog 4342 | F2.1 part B (M2) | Nublar's synced pose state already carries a logical action id per lower-case action name; the fantasy ids (bury, emerge, climb, sonic boom) have no Nublar use. |
| A-002 | in plan | backlog 3758 (activity ladder) | F2.0 (M2) | Chase, scream and flee map to HUNT, FIGHT and AVOID on Nublar's SmartBrainLib ladder. |
| A-003 | in plan | D102; backlog 3791, 6714 | F2.0, F2.6 (M2) | An enraged state is the D102 aggressive mood, and the avoid and walk targets are ladder memories already. |
| A-004 | plumbing | — | — | Sensor type registration only. |
| A-005 | later | D728; backlog 9032 (tablet park list) | Unassigned backlog (tablet) | A synced list of a player's owned animals (UUID, name, position, dimension) is the tablet park list's server roster record. |
| A-006 | in plan | M0.B00 backlog 592; 4228, 4600 | F2.1 part A (M2) | Nublar sets a tracking range per species already; its boxes come from the movement box, and the update interval stays vanilla's. |
| A-007 | improves plan | backlog 6754-6774 (Dilophosaurus spit) | F2.6 (M2) | Archie's spit tracks out to 150; Nublar's spit blob should copy vanilla `LLAMA_SPIT` (clientTrackingRange 4, updateInterval 10, no delta tracking, checked in 26.2 `EntityTypes`), which the plan does not set. |
| A-008 | not a fit | backlog 59 | — | Dinosaurs never spawn naturally in Nublar; cloning is the only source. |
| A-009 | in plan | backlog 4181 | F2.1 part A (M2) | Attributes come from `SpeciesData` at spawn and on `/reload`. |
| A-010 | in plan | backlog 4342, 4450, 6621 | F2.1 part B, F2.6 (M2) | A server-started action with a synced clip that ends with the clip is the plan's pose state plus the one-track threat display. |
| A-011 | in plan | BD-33 backlog 5725; 6125; D496 backlog 8836 | F2.4, F2.5 part A (M2); R04 (Release 1) | Failed-goal waits, re-path on a moved target and the player move order (go there) are planned; the go-there order is R04. |
| A-012 | in plan | D757 backlog 4185; D346 backlog 6042; 5065 | F2.1 part A, F2.5 part A, F2.3 (M2) | Body catch-up to the head (max 15°, 1.5 × top turn) and no spin on the spot are planned; the head spring covers the recentre. |
| A-013 | in plan | backlog 5065-5073 | F2.3 (M2) | Head look sets vanilla head yaw with per-species turn speed, eased by a critically damped spring. |
| A-014 | in plan | backlog 4239 (wading and swimming); 3780 table | F2.1 part A (M2) | Nublar walks and swims; flight and climbing are out of Beta. |
| A-015 | later | backlog 8722 (R02e flight) | R02e (Release 1) | 3D flyer approach and slow-down numbers are reference for the Pteranodon flight design, which waits for its clips (D392). |
| A-016 | in plan | D742 backlog 4246 | F2.1 part A (M2) | The waterline spring and the ±0.8 vertical cap already set how a swimmer moves. |
| A-017 | not a fit | — | — | No Nublar species climbs walls. |
| A-018 | in plan | backlog 4229, 6113; D387, D754 | F2.1 part A, F2.5 part A (M2) | Step height, the jumper-only jump edge and fence-like step blocks already decide when a dinosaur climbs. |
| A-019 | later | D487 backlog 8948 | R04 (Release 1) | Rider strafe is riding input. |
| A-020 | in plan | D757 backlog 4185 | F2.1 part A (M2) | Turn per tick is a species value (2 to 30, default 10) that the turn easing reads. |
| A-021 | in plan | backlog 4229-4258 | F2.1 part A (M2) | Ground and swim strategies are planned in `FenceAwareNodeEvaluator`; flight and climb are out. |
| A-022 | improves plan | D496 backlog 8836; D734 | R04 (Release 1), F2.5 part A (M2) | The plan never snaps a picked target to standing ground; a go-there block, a flee point or a graze spot in air or inside a block should first pass vanilla `LandRandomPos.movePosUpOutOfSolid` / `RandomPos.moveUpOutOfSolid` (checked in 26.2). |
| A-023 | in plan | backlog 6034 | F2.5 part A (M2) | The box-sweep shortcut tests the body along the segment. |
| A-024 | in plan | — (vanilla `GroundPathNavigation`) | F2.1 part A (M2) | `FenceAwareNavigation` keeps vanilla's path-update gate. |
| A-025 | not a fit | — | — | Wall-climb nodes; no climbing species. |
| A-026 | in plan | backlog 6102 | F2.5 part A (M2) | The 1.5 heuristic weight is vanilla's own `PathFinder.FUDGING` (26.2), and multi-target search is vanilla too. |
| A-027 | in plan | backlog 6102 | F2.5 part A (M2) | The plan's node multiplier `min(1, cap ÷ (max(follow range, 16) × 16))` is a stricter cap than Archie's 2048. |
| A-028 | not a fit | — | — | Pathless climb moves; no climbing species. |
| A-029 | improves plan | backlog 5632; 6029 | F2.5 part A (M2) | It answers the plan's open check with a start value: arrival height allowance 0.5 × body height for animals taller than 2 blocks, 1 block otherwise. |
| A-030 | in plan | backlog 4239-4246 | F2.1 part A (M2) | Vanilla `getSurfaceY` does the same scan; the plan's own depth test sets wading. |
| A-031 | in plan | backlog 4232 | F2.1 part A (M2) | Nublar's swim-node and shore-cell rules are stricter than this stable-position check. |
| A-032 | in plan | D387 backlog 6117 | F2.5 part A (M2) | No search below the world floor is planned; path reuse is vanilla. |
| A-033 | in plan | backlog 6714-6716; BD-38 6601 | F2.6 (M2) | Flee to a point 16 blocks off, sprint inside 7, ignore creative players; Archie's compares 7 with a squared distance (2.65 blocks), a trap the plan's block distances avoid. |
| A-034 | in plan | backlog 6267-6283 | F2.5 part B (M2) | The egg-carrier flow, the partner search and the cooldown are planned with Nublar's own gates and 16-block range. |
| A-035 | in plan | backlog 6283 | F2.5 part B (M2) | SBL `BreedWithPartner` is the planned mating step. |
| A-036 | improves plan | backlog 8834; D384 backlog 4251 | R04 (Release 1) | A following tame should get the D384 lower water cost, as the follow pathing has no water rule today. |
| A-037 | not a fit | — | — | Flyer landing beside its owner; no flying tame is planned. |
| A-038 | in plan | backlog 4296 | F2.1 part A (M2) | Same box 8 × 4 × 8 and 16-block give-up; Nublar keeps babies out of deep water (4236), so the zero water cost is not copied. |
| A-039 | in plan | backlog 3826 (temperament table) | F2.0, F2.6 (M2) | Neutral and aggressive species fight back when hurt. |
| A-040 | in plan | backlog 6298-6300 | F2.5 part B (M2) | The female walks to the nest, builds and lays; with `mobGriefing` off she lays on the ground. |
| A-041 | in plan | backlog 6579-6592 | F2.6 (M2) | Sight sensor every 20 ticks with a species view cone and roll; close range is covered by the 20-tick roll inside twice the personal space. |
| A-042 | in plan | backlog 8837 | R04 (Release 1) | Defend mode copies the owner's last attacker (vanilla tamable pattern). |
| A-043 | in plan | backlog 8837 | R04 (Release 1) | Defend mode copies the owner's last victim. |
| A-044 | in plan | backlog 3859 (short wander), 5983 (graze) | F2.0, F2.5 part A (M2) | Idle wander and graze spots are planned; the air half is flight (R02e). |
| A-045 | decision | D730 backlog 6730 | F2.6 (M2) | Should a scared species (Gallimimus) stop its food approach when the player moves or turns sharply within 6 blocks, as vanilla `TemptGoal` does with `canScare` (ocelot, cat)? |
| A-046 | in plan | BD-33 backlog 5725 | F2.4 (M2) | The repath schedule is vanilla `MeleeAttackGoal`'s; Nublar's walk to food uses its own path budget. |
| A-047 | in plan | backlog 6257, 6675 | F2.5 part B, F2.6 (M2) | The fight approach closes by "Closing in" under the path budget. |
| A-048 | improves plan | backlog 4369, 6627-6628 | F2.6 (M2) | The plan names two or more attack clips per species but no rule picks one; pick by the target's range and side with weights (ram at range, tail whip behind). |
| A-049 | in plan | backlog 6627 | F2.6 (M2) | The charge details came from this goal in the first Archie's research. |
| A-050 | later | backlog 8722 | R02e (Release 1) | Hit-and-run air strikes are reference for Pteranodon flight, once its clips exist. |
| A-051 | in plan | backlog 3848 | F2.0 (M2) | The idle pool runs weighted acts with cooldowns. |
| A-052 | in plan | backlog 3848-3862 | F2.0 (M2) | Weights, cooldowns and per-act conditions are in the idle pool table. |
| A-053 | plumbing | — | — | Base class with components and flag bytes. |
| A-054 | in plan | backlog 6621, 6628 | F2.6 (M2) | The animal stops to warn and does not turn during a sweep or stomp. |
| A-055 | not a fit | BD-38 backlog 6738; 8826 | — | Taming with the debug stick is a debug path; R04 replaces Nublar's own stick path with trust. |
| A-056 | in plan | backlog 8833 | R04 (Release 1) | The stay order uses the sit clip. |
| A-057 | decision | backlog 8774, 8800 | R04 (Release 1) | R04 stops a tame from targeting its owner, but should tames of one owner also never hurt each other, and a mount never hurt by its rider? |
| A-058 | in plan | D488 | M0.B00, F2.6 (M2); R04 | The two server targeting switches are answered. |
| A-059 | in plan | D488 | F2.6 (M2) | `targeting.wild_target_players`. |
| A-060 | in plan | D335 backlog 4369 | F2.1 part B (M2) | Reach counts from the striking bone at the hit tick, not a box distance. |
| A-061 | not a fit | old report section 3 | — | Push out of walls was left out: Nublar keeps in-wall damage on purpose, and the push direction is unreliable. |
| A-062 | not a fit | — | — | Snapping the body to a 90° grid serves Archie's burrowing; no Nublar behaviour needs it. |
| A-063 | later | backlog 8787 (R04 Open) | R04 (Release 1) | Whether young of a tame inherit the owner is R04's open "owner on a hatch" item; roam-free young are wild (D735). |
| A-064 | in plan | backlog 4226 | F2.1 part A (M2) | The culling box comes from the posed body, not a fixed 2-block inflate. |
| A-065 | in plan | backlog 4329 | F2.1 part A (M2) | Voice and step volume and pitch scale with growth plus a small jitter. |
| A-066 | not a fit | — | — | A boss-style XP reward of 10 to 19 does not fit park animals bred in a lab. |
| A-067 | later | D487, D761 backlog 8948 | R04 (Release 1) | Saddle slot, saddled flag and death drops belong to riding and mount storage. |
| A-068 | later | D487 backlog 8948 | R04 (Release 1) | A ridden animal floats up in water: a riding-design start value. |
| A-069 | later | D487; D742 | R04 (Release 1) | The AI waterline is planned (D742); the ridden swim height joins the riding design. |
| A-070 | later | backlog 8949 | R04 (Release 1) | Camera position from the animation is the R04 riding reference (seat locator, third-person camera). |
| A-071 | in plan | backlog 6052-6056 | F2.5 part A (M2) | Block breaking obeys `mobGriefing`. |
| A-072 | in plan | backlog 4369 | F2.1 part B (M2) | Hits come from the hit tick's arc and the striking bone. |
| A-073 | in plan | BD-33 backlog 3792 | F2.0 (M2) | A Java capability set per entity type decides which behaviours a brain gets. |
| A-074 | in plan | backlog 4353 | F2.1 part B (M2) | Parts forward use and attack to the parent once. |
| A-075 | in plan | backlog 4353, 4348 | F2.1 part B (M2) | IDs `parentId + i + 1` from a reserved block; sizes from the render-scaled pose. |
| A-076 | later | D487, D761 | R04 (Release 1) | Mount contract, camera distance, rider attacks and the mount inventory are riding design. |
| A-077 | in plan | D775 backlog 8811; D286 backlog 6722 | F2.6 (M2), R04 | Hand-feeding and the meal heal are planned; feeding a baby to adult size at once would break the growth clock. |
| A-078 | not a fit | D286 | — | A 1-in-5 taming chance is replaced by Nublar's trust (100 trust tames). |
| A-079 | plumbing | — | — | Component holder. |
| A-080 | later | D487 backlog 8948 | R04 (Release 1) | Strafe 0.3, back 0.25, inertia 0.05, friction 0.3 are start values for the riding design. |
| A-081 | not a fit | — | — | Ridden wall climbing; no climbing species. |
| A-082 | later | D487 | R04 (Release 1) | Head lerp 0.03, body 0.01, pitch 0 to 30° are riding start values. |
| A-083 | later | D487, D761 | R04 (Release 1) | Saddling, boarding and the 20-tick cooldown after boarding are riding design. |
| A-084 | later | backlog 8949 | R04 (Release 1) | The R04 reference already names one seat point per species as a model locator. |
| A-085 | in plan | D485 backlog 4193 | F2.1 part A (M2) | Young health is the square-root growth curve; a tame health bonus is not planned (no stat bonus rule in R04). |
| A-086 | not a fit | D286 | — | Chance taming and a sit toggle on crouch are replaced by trust and the R04 order cycle. |
| A-087 | decision | backlog 6759 | F2.6 (M2) | Nublar's spit does a flat 4; should it scale with the attack attribute (strength gene, growth) as Archie's does (1/6 of attack)? Levitation is fantasy and stays out. |
| A-088 | not a fit | D499 | — | A pus arrow that calls sculk mobs is fantasy; its venom set (blindness, nausea, poison) is already D499. |
| A-089 | not a fit | D714 backlog 6883 | — | A 3-tick poison is a seconds-for-ticks bug in Archie's; the plan's tick-exact spit tests already guard this trap. |
| A-090 | not a fit | backlog 9084 (candidates) | — | A thrown dirt block is not a dinosaur attack; parts that pass hits to the parent are already F2.1 part B. |
| A-091 | in plan | backlog 6257, 4380 | F2.5 part B, F2.1 part B (M2) | Box-gap approach and range tests to the nearest part are planned. |
| A-092 | in plan | backlog 4194 | F2.1 part A (M2) | Young attack grows from 0.08 of the adult value, not a flat one third. |
| A-093 | in plan | backlog 4369; D741 4210 | F2.1 part A and B (M2) | Hit test plus mass-based knockback resistance. |
| A-094 | in plan | backlog 4369 | F2.1 part B (M2) | Arc test from the body yaw, start 90° per species. |
| A-095 | improves plan | backlog 6052-6056; D536 | F2.5 part A (M2) | When a large animal breaks leaves or logs, batch the breaks: one merged drop, at most 8 break effects, one game event, and neighbour updates only on the edge of the broken area. |
| A-096 | improves plan | backlog 4369 | F2.1 part B (M2) | Archie's mixes squared and plain distances in one range test; add a unit test that the hit and reach tests compare blocks with blocks (hit at reach − 0.01, miss at reach + 0.01). |

## Summary

| Verdict | Count |
|---|---|
| in plan | 54 |
| improves plan | 7 |
| decision | 3 |
| later | 14 |
| waits for art | 0 |
| not a fit | 15 |
| plumbing | 3 |
| **Total** | **96** |

**Decision rows, best first**

1. A-057: should tames of one owner never hurt each other, and a mount never be hurt by its rider (R04)?
2. A-045: should a scared species stop its food approach when the player moves or turns sharply nearby (vanilla `TemptGoal` scare rule; F2.6, D730)?
3. A-087: should the Dilophosaurus spit damage follow the attack attribute (strength gene, growth) rather than a flat 4 (F2.6)?

**Improves plan rows, best first**

1. A-095: batch block breaking by large animals: merged drops, at most 8 break effects, edge-only neighbour updates (F2.5 part A).
2. A-007: the spit blob copies vanilla `LLAMA_SPIT` tracking: range 4, interval 10, no delta tracking (F2.6).
3. A-048: a rule that picks the attack clip by range and side with weights (F2.6).
4. A-022: snap a go-there, flee or graze target to standing ground with vanilla `LandRandomPos.movePosUpOutOfSolid` (R04, F2.5).
5. A-029: start value for the backlog 5632 check: arrival height allowance 0.5 × height above 2 blocks (F2.5 part A).
6. A-036: a following tame gets the D384 lower water cost (R04).
7. A-096: a unit test that reach tests compare blocks with blocks (F2.1 part B).
