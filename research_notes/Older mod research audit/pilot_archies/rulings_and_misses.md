# Archie's pilot: old rulings re-judged, and what the old research missed

Date: 2026-12-18. Inputs: the decisions register (`docs/plan/engineering-backlog.md`, D487-D499 with their amendments D727, D761, D804, D807), the new ledger of Archie's Dinosaurs 1.0.9 (`ledger/A.md`-`I.md`, 1,853 rows), the verdicts (`verdicts/A.md`-`I.md`, all complete), and the old research on 1.0.8: `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md` (called PLAN below), `reports/Archies Dinosaurs reference guide for agents and artists.md` (GUIDE), `docs/codebase-analysis.md` 12.8, and the notes in `research_notes/Archies Dinosaurs and Astemir Re-Lib/` (cited by file number, for example N03 = `03_archies_ai_territory_gameplay_code.md`).

One limit: the new ledger catalogues Archie's only, not Astemir Re-Lib (the pilot brief says "do not catalogue it"). Where an old ruling rested on a library class (D489 ground check, D491 light pass), I checked that one call in the decompiled Re-Lib 1.5.3 in the scratchpad.

## Job 1: D487-D499 re-judged

Result: **13 stand, 0 change, 0 need a closer look.** No old ruling rested on a wrong claim about Archie's. Four side claims in the old notes are wrong or changed in 1.0.9 (listed after the table); none carried a ruling.

| D | The ruling now (with amendments) | Ledger rows that bear on it | Verdict | Why |
|---|---|---|---|---|
| D487 | Riding for the Triceratops, Gallimimus and Brachiosaurus; moved into R04 in Release 1 with mount storage (D807, D761). | A-019, A-067-A-070, A-076, A-080, A-082-A-084, B-059, B-061, C-021-C-023, C-057, C-075, D-002, D-003, D-051-D-055, D-067, D-069, D-073-D-075, D-104, D-106, E-300-E-382 (rider clips), E-383, E-384, E-568, E-713, F-043-F-045, F-070, G-086-G-090, I-015, I-033, I-036, I-046, I-071, I-075 | Stands | The ledger confirms the old claim: an owned, adult, saddled mount; the saddle gives steering (A-067: controlling passenger only when saddled); left and right mouse are two mounted attacks (D-002, D-003). It adds start values (strafe 0.3, back 0.25, inertia 0.05, friction 0.3) for R04, not a better rule. One point for R04, not for D487: Archie's riding leans on 85 player rider clips (E-384); Nublar's plan has no player animation (12.8 §3), so R04 must say how a rider sits without them. |
| D488 | Two server switches, on by default: `targeting.wild_target_players`, `targeting.tamed_attack_other_players` (the second comes with R04, D804). | A-057, A-058, A-059, B-128 | Stands | Exact match: Archie's has `untamed_can_target_players`, `tamed_can_target_other_players` and, for monsters, `can_target_players` (A-058, A-059, B-128). A-057 adds a separate open question (tames of one owner never hurt each other; a mount never hurt by its rider). That is an addition beside D488, not a change to it. |
| D489 | Footstep and stomp shake only for a player on the ground or on a grounded mount; roars shake everyone in range. | D-123, D-124, D-125, D-130, D-131, D-134, D-137, D-140, D-144, D-149, D-153, D-154 | Stands | Confirmed in code. `shakeStep` and `shakeTailSlam` call `groundOnly()`; `shakeRoar` and `shakeUltrasonicScreech` do not. In Re-Lib 1.5.3 `groundOnly` tests `camera.getFocusedEntity().getRootVehicle().isOnGround()`, which is the "or whose mount does" clause. Archie's also checks that the emitting animal stands on a solid block, which the plan's footstep event already implies. |
| D490 | One short downward dip per footstep, stronger for a heavier animal; roars keep the noise. Changes D324 for footsteps. | D-123, D-132, D-134, D-137, D-144, D-153 | Stands | Confirmed: a footstep is a pure spring kick `-2 × intensity` on pitch, with no noise (intensity 0, spring 1.7/0.57). D-123 (improves plan) gives the missing curve: reach `min(18, 5 + 2√mass)`, strength `clamp(0.4 + log10(1 + 0.2 × mass), 0.4, 3)`. Only adults shake (D-134, D-137, D-153), which matches the old check "adults only". |
| D491 | No coloured light flash now; an Unassigned row holds it (D355 rules out own shaders). | D-147, E-711 | Stands | Still used once, at the Sculksaur blast, behind a post-processing switch with a particle fallback when it is off (E-711). Nothing in the ledger needs it for a park. The old numbers for the light are wrong for 1.0.9 (see below); the ruling did not depend on them. |
| D492 | A hungry animal is short-tempered: it warns a player in its space sooner and attacks if the player stays. | C-067; related C-072, D-087 | Stands | C-067 confirms the source: on LOW it targets any living thing within 10 blocks after 200 goal checks in a row, on EMPTY at once within 16, and it plays its warn clip when it starts. Archie's has no warning phase before the attack; D492's "warns sooner" is Nublar's own and better for a park. C-072 and D-087 (decision) ask whether a hungry animal should also look worse, which would add a visible cue beside D492. |
| D493 | Advancements per species: first hatched, first raised to adult (Beta); first tamed (R04, D804); a complete field-guide page (D727). No defeat step. | F-035, F-072, H-108-H-121, H-184-H-196, I-024, I-094 | Stands | Archie's stamps are spot, kill, tame, master (F-035); the kill and mastery rows are not a fit for a park (H-108-H-121). The "spotted" trigger (H-184-H-190, I-024: a scan every 40 ticks within 25 blocks) is reference for D727's field guide, already planned. |
| D494 | Animated in-hand models decided per item; the tablet has one (D727). | D-014, D-037-D-042, E-235-E-267, E-286-E-297, E-676, E-704-E-709, E-712, G-073-G-085 | Stands | All of Archie's animated hand models are weapons; Nublar plans none. E-676 (a horn raised to the mouth) points to vanilla `TOOT_HORN` for the Keeper Whistle, which is a per-item choice as D494 says. |
| D495 | A feeder gives a little trust to the last player who filled it by hand; a hopper fill gives none. Moved to R04 (D804). | none (C-091 nearest) | Stands | Not from Archie's (the old report said so). The ledger has no feeder. Its food pile (C-091: tame roll after 2 pile blocks) gives no trust to whoever built the pile, as N09 line 42 already confirmed. |
| D496 | A "go there" order (R04, D804): the owner points at a block; the tame walks there and stays. Group orders stay in the Unassigned backlog (D746, D807). | A-011, A-022, G-055 | Stands | G-055: Archie's talon orders every owned raptor in the level at once (speed 1.0, close enough 1, 600-tick cooldown). A-011: the order never ends until cleared, and with no path it walks to a random spot toward the target. Nublar's per-animal order is fine, and the group form is already parked as D746. A-022 (improves plan) adds one edge case: lift a target block that is in air or inside a block to standing ground first (vanilla `LandRandomPos.movePosUpOutOfSolid`). |
| D497 | A stressed animal refuses offered food, plays its warning and gains a little stress; a stressed carnivore may snap. | B-064 | Stands | B-064 confirms the source: a 50% tame roll; on failure the Chorusoatl targets the feeder and screams. Nublar's rule keeps the warning and drops the coin flip, which suits trust taming. |
| D498 | Stress rises when the player breaks a feeder, nest block or feeding tree inside the animal's space; parents defend a broken nest or egg at once. | B-090, B-118, C-091, I-008 | Stands | Confirmed: breaking a block in `THERIMOSS_PROTECTED_BLOCKS` within 16 blocks gives a 25% chance that the nearest Therimoss targets the breaker (C-091, I-008); a nest trip adds 200 anger (B-090, B-118). Archie's uses a block tag for "what it guards"; Nublar can do the same in data, but that is a build detail, not a change. |
| D499 | A big stomp and a close T. rex roar slow the player about 2 s; venom uses blindness, nausea and poison; the Dilophosaurus spit keeps 600 ticks of blindness plus a short nausea, and water washes it off; one server switch per effect. | A-087, A-088, B-105, C-040, E-575, E-695, F-073, G-046-G-050, G-115 | Stands | Confirmed: Dazed is applied for 60 ticks and adds nausea, slowness and blindness for 100 ticks each, hidden (G-048); the stomp hits all round (`attackForward` with cosine -1.0, reach 6) (C-040); the pack screech also dazes (B-105); the venom arrow gives blindness, nausea and poison 200 ticks each (A-088). Nublar's milder stomp (slow only) is a fair choice for a park where the player is a keeper. E-575 and G-115 (decision) ask whether to add Archie's ear-ringing sound to the stomp and roar slow. |

### Old claims that the new ledger contradicts (none carried a ruling)

1. **The teal light (D491 background).** Old N02 line 164 and PLAN D491: "lights 20 blocks teal for 2 s", radius 20, 40 ticks, shockwave force 0.8. In 1.0.9 (D-147, E-711): light intensity 20 and radius 10, fade 10 ticks in and 10 out; the shockwave grows to radius 20 over 40 ticks with force 2.8. Either 1.0.9 changed the values or the old note merged the light and the shockwave. D491 does not depend on the size.
2. **Owner checks with `==` (PLAN §4 "faults", GUIDE 4f, N10 lines 22 and 224).** In 1.0.9 every owner test uses `UUID.equals` (`RaptorTalonItem.useOnBlock`, `AbstractComplexMob` lines 262, 294, 328). Fixed in 1.0.9, or the old decompile was misread. No ruling used it; it was only "a fault worth a test".
3. **Rider head yaw (N04 line 155).** Old: "a clamp of ±85° to the mount body; above 50° it adds 20%". In 1.0.9 (D-055): unchanged up to 75°, held at 75° from 75° to 135°, then a smoothstep back toward 0 from 135° to 180°. A 1.0.9 change or a misread; it fed no ruling.
4. **Hungry Obsidiceratops "warns after 200 checks" (GUIDE 4d).** In the ledger (C-067) the 200 checks are a delay before it targets; the warn clip plays when the attack starts, not as an earlier warning. D492 is Nublar's own design, so it stands.

The old notes said vanilla names were translated to Mojang names by hand (N03 line 10), and a few intermediary fields stayed unresolved (`field_5927`, `field_5911` in N10; the brain memories in N16). None of these fed D487-D499. No ruling rests on a mechanic misread from a guessed vanilla name.

## Job 2: what the old research missed

### Scope and method

Rows in scope: every row with verdict "improves plan", "decision" or "later", plus the "in plan" rows whose plan link is one of D487-D499. That is **374 rows** (304 later, 34 improves plan, 15 decision, 21 in plan) on 171 verdict lines. Rows that share a verdict line share a coverage result.

For each line I grepped the old notes, PLAN and GUIDE for the mechanic's key words and numbers (class names, constants, synonyms) before calling it missed. Classes:

- **covered:** the old research recorded the mechanic and gave a verdict on it: taken into the plan, left out with a reason (PLAN §3, or a TAKE / LEAVE / COVERED row in the Ideas tables of N01-N04), or put in GUIDE as a pattern or a check. A verdict on the whole category counts when the old notes also recorded this mechanic (for example flight was left out as a whole, and N16 records the flight numbers).
- **mentioned:** the mechanic or its numbers are in the old notes, but no verdict was given on the point the new row raises.
- **missed:** no trace after the search.

### Counts

| Old research | Rows | Verdict lines |
|---|---:|---:|
| Covered | 229 | 110 |
| Mentioned, not judged | 129 | 46 |
| Missed | 16 | 15 |
| **Total** | **374** | **171** |

By new verdict:

| New verdict | Covered | Mentioned | Missed |
|---|---:|---:|---:|
| improves plan (34) | 11 | 12 | 11 |
| decision (15) | 2 | 10 | 3 |
| later (304) | 195 | 107 | 2 |
| in plan, D487-D499 (21) | 21 | 0 | 0 |

The old research was thorough on what Archie's does (the two Codex source audits, N09 and N10, and the guide sources N14-N17 record most mechanics with numbers). What it missed is mostly small engineering edge cases and asset-hygiene checks. Most of the "later" rows it already had (riding, flight, guidebook). The weak spot is the "improves plan" rows: only 11 of 34 were covered. Two reasons: the old work did not look for vanilla 26.2 equivalents (A-007 `LLAMA_SPIT`, B-144 `canTriggerAvoidVibration`, I-033 `camera_distance`), and it did not run whole-asset audits (E-496, E-642, E-700, E-703).

### Missed rows, best first

1. **A-022** (improves plan): lift a picked target that is in air or inside a block up to standing ground before walking there (vanilla `LandRandomPos.movePosUpOutOfSolid`). Affects go there (D496), flee points and graze spots for every herd.
2. **B-164** (improves plan): when a new path's node 1 is nearer than node 0 at the same height, start at node 1, so an animal does not step back before it walks off. This shows on every path start in a herd of 50-100.
3. **A-036** (improves plan): a following tame should get the D384 lower water cost. Today the follow pathing has no water rule.
4. **B-165** (decision): should a heavy strike (T. rex bite, Triceratops ram, Brachiosaurus stomp) knock down a raised shield, as an axe does?
5. **A-063** (later, R04): offspring of a tame take the owner and the tame flag from the tamed parent. This is an input to R04's open item "owner on a hatch".
6. **H-259, H-260** (decision): Archie's puts its ore and storage blocks in `c:` convention tags. Should Nublar's amber and fossil ores join `c:ores`, so ore-finding mods see them?
7. **A-007** (improves plan): the Dilophosaurus spit blob should copy vanilla `LLAMA_SPIT` tracking (range 4, interval 10). Archie's 150-block range shows the cost of leaving it unset.
8. **B-144** (improves plan): Nublar's hearing listener should return true from `canTriggerAvoidVibration`, so sneaking past a dinosaur counts for vanilla's sneak advancement.
9. **E-496** (improves plan): a unit test that every sprite named by a Nublar particle definition exists. Archie's has 19 particle files pointing at missing textures.
10. **E-642** (improves plan): a unit test that every ogg is named in `sounds.json` and every named file exists.
11. **E-703** (improves plan): an art check for left/right bone names that clash with the parent's side.
12. **I-053** (improves plan): a melee hit on a part should wear the held weapon as a hit on the body would. Nublar's part rules cover damage and sweeps only.
13. **F-084** (improves plan): Esc and the inventory key close an open pop-up first, then the screen.
14. **F-042** (improves plan): Nublar's dialogue should close when its own villager is gone or out of range, not when no villager at all is loaded.
15. **B-063** (later, R02e): a shorter hitbox while flying. Flight was left out as a whole, and this detail was not recorded.

The best "mentioned, not judged" rows (the old work saw them but never asked the question): B-088 and B-143 (contact is a sure notice), C-084 and C-115 (6-tick airborne threshold before fall and land clips), C-085 (several hit ticks in a combo clip), A-057 (tames of one owner never hurt each other), A-045 (tempt stops on a sudden move), A-095 (batched block breaks), A-087 (spit damage scaled by attack), E-575 and G-115 (ear ringing with the daze), E-388 and G-036 (amber ore glint and XP), E-566 (turtle lay-egg stand-in).

### Where the new audit judges differently from the old research (same facts, different call)

- **Attack choice (A-048, B-071, B-149, C-069).** Old N03: "Weighted attack menu ... COVERED by SBL `OneRandomBehaviour`". New: the plan names two or more attack clips per species, but no rule picks one, so add a weighted pick by range and side.
- **Footstep shake curve (D-123).** Old N02: "Shake mass formula ... LEAVE, range per species (D395)". New: use Archie's curve as the start for D490's "stronger for a heavier animal".
- **Hunger look (C-072, D-087).** Old N04: "Crossfade texture when a state changes ... LEAVE, no planned texture state". New: a decision on a starving-animal tint, like the carcass age tint (D526).
- **Grab and drag (C-008, C-009, E-062, E-329).** Old: a fantasy sea-serpent move, left out. New: reference for the prey-handling candidate (D532), which did not exist then.
- **Spotted advancement (H-184-H-190, I-024).** Old: left out, because the animals are lab-bred. New: reference for the field guide (D727), which did not exist then.
- **Punchy rules (E-697).** Old: out of scope. New: add player-animation mods to the BH.3 compatibility check.

### Old claims that the new ledger contradicts

The four listed under Job 1: the teal light's size and time (N02 l.164), owner checks with `==` (GUIDE 4f, N10 l.22 and l.224), the rider head-yaw limit (N04 l.155), and "warns after 200 checks" (GUIDE 4d). One more is a matter of scope, not a contradiction: GUIDE 2g found 2 flipbooks that ask for more frames than their sheet has (`stars`, `sculk_raptor`); E-701 finds 11.

### What changed between 1.0.8 and 1.0.9 (where the old notes give enough detail)

Changed, or misread in 1.0.8 (I cannot tell which without the 1.0.8 jar):
- Sculksaur blast light and shockwave: radius 20, 40 ticks, force 0.8 became light radius 10 with a 10 + 10 tick fade, and shockwave force 2.8 (D-147, E-711).
- Owner checks: `==` became `UUID.equals` (G-055, A-057; `AbstractComplexMob`).
- Rider head yaw: ±85° with +20% over 50° became pass to 75°, hold to 135°, then a smoothstep back (D-055).

Unchanged (old value equals new ledger): Lushsaur taming, 5 feeds then 1 in 5 (C-054); Obsidiceratops taming, 14 feeds then 1 in 10 (C-071); Chorusoatl taming, 50% (B-064); Therimoss feast taming 14% and the 25% guard chance within 16 (C-091); nest trip at 4 blocks, repeat after more than 12,000 ticks (B-118); Lushsaur charge 2.5 speed, 6 blocks, 46-tick warn, 140 ticks, 100 cooldown (C-050); Obsidiceratops charge 81-tick warn, 180 ticks (C-068); talon cooldown 600 (G-055); footstep shake formula (D-123); Dazed 60 ticks adding 100-tick effects (G-048); tail stomp all round, reach 6, Dazed 60 (C-040); tempt goal registered with the scare option off (B-068, N16 l.27).

### Full table (one line per verdict line)

N-numbers are the old note files; "l." is a line in that file. PLAN and GUIDE are the two old reports.

| Rows | New verdict | Old research | Where (old) | Note |
|---|---|---|---|---|
| A-005 | later | mentioned | N04 l.392, N17 l.158, N07 l.92 | Pet list with teleport recorded (layout measured); no verdict for a park list. |
| A-007 | improves plan | missed | - | Spit tracking range 150 / interval 20 not recorded; nobody compared projectile tracking with vanilla LLAMA_SPIT. |
| A-011 | in plan | covered | GUIDE 4a ("a player order wins over wandering"), N16 l.61; D496 |  |
| A-015 | later | covered | N16 l.129, GUIDE 4c (flight braking); N03 Ideas "Flight ... LEAVE" | Left out as flight; now reference for R02e. |
| A-019 | later | covered | N03 Riding l.304; N03 Ideas "Riding ... LEAVE for now" | Riding values recorded; riding later ruled by D487. |
| A-022 | improves plan | missed | - | No note on lifting a picked target out of a solid block or air. |
| A-029 | improves plan | covered | PLAN 2.3 (path arrival height), N09 l.33 |  |
| A-036 | improves plan | missed | - | Follow pathing and water cost never paired. |
| A-045 | decision | mentioned | N16 l.27 | Old note says all four registrations turn the scare option off; the stop-on-sudden-move rule itself was not judged for Nublar. |
| A-048 | improves plan | covered | N03 Ideas "Weighted attack menu ... COVERED"; GUIDE 4b | Old verdict: already covered by SBL OneRandomBehaviour. New audit finds no plan rule that picks among a species' attack clips. |
| A-050 | later | covered | N16 l.79, GUIDE 4a (retreat 40-80 ticks); flight LEAVE |  |
| A-057 | decision | mentioned | N16 l.171, N10 l.22, l.136 | Same-owner pet filter recorded (and the == fault); no verdict on tames never hurting each other or a mount never hurt by its rider. |
| A-058 | in plan | covered | N03 Ideas "Server switches ... TAKE"; PLAN D488 |  |
| A-059 | in plan | covered | N03 l.67, N09 l.36; PLAN D488 |  |
| A-063 | later | missed | - | Offspring of a tame inherits the owner: not found (old notes cover only the egg-placer owner). |
| A-067 | later | covered | N03 Riding l.303, N10 l.24; riding LEAVE |  |
| A-068 | later | mentioned | N10 l.65 (Coralosaur rise when submerged, boats) | Ridden float-up in water not recorded for the base mount. |
| A-069 | later | mentioned | N16 l.130 (swim steering) | Ridden swim height not recorded. |
| A-070 | later | covered | N04 l.157, l.436 (CameraMixin LEAVE) |  |
| A-076 | later | covered | N03 l.306, N04 l.436 |  |
| A-080 | later | covered | N03 Riding l.304, N10 l.25 |  |
| A-082 | later | mentioned | N03 l.304 (rider steering) | Mount head lerp 0.03, body 0.01, pitch 0-30 not recorded. |
| A-083 | later | covered | N03 l.306, N10 l.25 (20-tick input delay) |  |
| A-084 | later | covered | N04 l.159 (seat offsets per species), l.436 |  |
| A-087 | decision | mentioned | N16 l.99, N10 l.142 | Spit damage 1/6 of attack and Levitation recorded; scaling Nublar's spit with attack never judged. |
| A-095 | improves plan | mentioned | N03 l.61, l.218; N09 l.299 | Block-break sweep recorded; the batching (merged drop, at most 8 break effects, one game event, no neighbour updates) not recorded. |
| A-096 | improves plan | covered | GUIDE 4f (double square root; nest range compares squared distance) | Recorded as traps; the new row turns them into a unit test. |
| B-038 | improves plan | mentioned | N03 l.281 (Archie teleports over 12) | The teleport spot checks (10 tries, +-3/+-1, walkable, not on leaves, empty box) not recorded. |
| B-050 | later | covered | N16 l.100 (flying bite); flight LEAVE |  |
| B-051 | later | covered | N04 l.144, l.297 (up, land clips); flight LEAVE |  |
| B-052 | later | covered | N04 l.144, N05 l.240 (death_air clips); flight LEAVE |  |
| B-055 | later | mentioned | N09 l.132, N16 l.156 (rider pitch +-60) | Unridden flight pitch from velocity and roll from yaw rate not recorded. |
| B-056 | later | covered | N16 l.154 (downward half-height ray before landing) |  |
| B-057 | later | covered | N16 l.129 (flight enables no gravity) |  |
| B-058 | later | covered | N16 l.156 (takeoff impulse) |  |
| B-059 | later | covered | N16 l.156, N10 l.87 |  |
| B-060 | later | covered | N16 l.156 (dry 0.95, water 0.8) |  |
| B-061 | later | mentioned | N10 l.86-87 (owner-only flyer riding) | Camera distance 6 baby / 12 adult not recorded. |
| B-063 | later | missed | - | Shorter box in flight not found (flight was left out as a whole). |
| B-064 | in plan | covered | N03 l.250, N10 l.86; PLAN D497 |  |
| B-071 | improves plan | covered | N03 l.246, N16 l.99 (spit band 12-45); N03 Ideas weighted menu COVERED | Same disagreement as A-048. |
| B-072 | later | covered | N16 l.79, l.100, N10 l.85 |  |
| B-073 | later | covered | N16 l.154 (take off for a target beyond 20) |  |
| B-075 | later | covered | N03 l.247, N16 l.155 (25 above ground, 15 clearance) |  |
| B-088 | improves plan | mentioned | GUIDE 4d anger table (touch +35), N16 l.183 | Touch anger numbers recorded; "contact is a sure notice" never drawn for Nublar's detection. |
| B-090 | in plan | covered | N03 Ideas "Nest that alarms the pack ... COVERED"; D498 |  |
| B-105 | in plan | covered | GUIDE 4d, N03 l.268, N10 l.98; D499 (Dazed) |  |
| B-128 | in plan | covered | N03 l.67; D488 |  |
| B-143 | improves plan | mentioned | GUIDE 4d anger table | Same as B-088. |
| B-144 | improves plan | missed | - | canTriggerAvoidVibration (vanilla sneak-past advancement) not found; old notes list the listener only (N16 l.174). |
| B-149 | improves plan | covered | GUIDE 4b (Sculksaur tail "roll above 0.5"), N10 l.115 | Same disagreement as A-048. |
| B-163 | improves plan | mentioned | N03 l.281 | Same as B-038. |
| B-164 | improves plan | missed | - | Skip a backward first path node: not found. |
| B-165 | decision | missed | - | Shield-disabling hits: not found. |
| C-008 | later | covered | N03 Ideas "Grab prey as a passenger, drag and bury ... LEAVE" | Old: fantasy, left out. New: reference for the prey-handling candidate (D532). |
| C-009 | later | covered | N03 l.255, N04 l.145; grab LEAVE | As C-008. |
| C-021 | later | covered | N10 l.65 (8 chests x 54), N03 l.342 (menus LEAVE), N04 l.280 |  |
| C-022 | later | covered | N10 l.65 (x4 input), N03 Riding |  |
| C-023 | later | covered | N03 l.306, N10 l.65 |  |
| C-024 | later | covered | N10 l.65 (0.25, drag 0.7, flops on land), N16 l.130 |  |
| C-040 | in plan | covered | N03 l.221, N16 l.91; PLAN D499 |  |
| C-057 | later | covered | N03 Riding; riding LEAVE |  |
| C-067 | in plan | covered | N03 Ideas "Hunger-graded aggression ... COVERED"; PLAN D492 |  |
| C-069 | improves plan | covered | N03 l.239; weighted menu COVERED | Same disagreement as A-048. |
| C-072 | decision | covered | N04 Ideas "Crossfade texture when a state changes ... LEAVE" | Old: no planned texture state. New: a decision on a hunger look. |
| C-075 | later | covered | N03 Riding; riding LEAVE |  |
| C-084 | improves plan | mentioned | N15 l.33 ("fewer than 6 air ticks"), GUIDE 4c (landing after 8 air ticks) | Thresholds recorded; never offered as a rule for Nublar's fall and land clips. |
| C-085 | decision | mentioned | N03 l.239 (claw combo hits at 11, 20, 27), GUIDE 4f | Multi-hit combo recorded (and its sweep fault); one hit tick per clip (D335) never questioned. |
| C-091 | in plan | covered | N10 l.48, N16 l.170; PLAN D498 |  |
| C-098 | later | mentioned | N10 l.65 (removing the saddle releases chests) | Death drop of carried items: not recorded as such. |
| C-106 | later | covered | N16 l.104; grab LEAVE |  |
| C-115 | improves plan | mentioned | N15 l.33 | Same as C-084. |
| D-002 | later | covered | N03 l.306, N10 l.25; PLAN D487 |  |
| D-003 | later | covered | N03 l.306; PLAN D487 |  |
| D-008 | later | covered | N03 l.342 (menus LEAVE), N04 Ideas (mount inventory preview COVERED) |  |
| D-011 | later | mentioned | N04 l.155 | Mount render state recorded only through the rider yaw rule. |
| D-051 | later | covered | N04 l.157, l.436 |  |
| D-053 | later | mentioned | N04 l.120 (MultiPassengerLayer named) | Several passengers on indexed seats not described. |
| D-054 | later | covered | N04 l.154, l.436 |  |
| D-055 | later | covered | N04 l.155 | Recorded, but the numbers differ in 1.0.9 (see the contradictions list). |
| D-065 | later | mentioned | N09 l.132, N07b l.29 | Flight body pitch and roll not recorded as rules. |
| D-067 | later | covered | N04 Ideas "Tack, chests, gear as hidden bones ... COVERED" |  |
| D-069 | later | covered | N04 l.159-l.165 (seat offsets, saddled and unsaddled points) |  |
| D-073 | later | covered | N04 l.280, Ideas tack bones COVERED |  |
| D-074 | later | covered | N04 l.149, l.159 (victim seat; seats by saddle state) |  |
| D-075 | later | covered | N04 l.157 |  |
| D-079 | later | covered | N04 Ideas "Turn lean ... TAKE"; PLAN 5 |  |
| D-087 | decision | covered | N04 Ideas crossfade LEAVE | As C-072. |
| D-089 | later | covered | N04 l.238 (Obsidiceratops roll 20, x1.3, 0.3) |  |
| D-092 | later | covered | N04 l.241 |  |
| D-098 | later | covered | N04 l.236-l.242 (roll values); PLAN 5 |  |
| D-104 | later | covered | N04 l.190 (rider drawn by mount layer, camera follows) |  |
| D-106 | later | covered | N04 Ideas "Rider body roll ... LEAVE" |  |
| D-111 | later | covered | N14 l.18 (Chorusoatl takeoff chips) |  |
| D-115 | later | covered | N05 l.240 (flap, glide sounds) |  |
| D-123 | improves plan | covered | N02 Ideas "Shake mass formula ... LEAVE"; PLAN 5 table | Old left the curve out (range per species, D395). New: use it as the start curve for D490. |
| D-147 | later | covered | N02 l.164, Ideas "Coloured dynamic lights ... LEAVE"; PLAN D491 |  |
| D-152 | decision | mentioned | N02 l.130, l.290, N11 l.9 (flies sprite) | Flies effect recorded; a carcass fly effect never judged. |
| E-022, E-026 | later | covered | N04 l.237, N14 l.18; flight LEAVE |  |
| E-023 to E-025 | later | covered | N04 l.237 (air blend of fly_idle, fly1, fly2) |  |
| E-027 | later | covered | N04 l.144 (fly_attack); flight LEAVE |  |
| E-029 to E-031 | later | covered | N04 l.297, N09 l.358 (death_air_fall_idle) |  |
| E-062, E-063, E-076, E-077 | later | covered | grab LEAVE (N03 Ideas), N04 l.145 |  |
| E-300 to E-302 ... E-382 (65 rows) | later | covered | N04 Ideas "Rider clips read the mount's action clock ... LEAVE", N04 l.138 |  |
| E-329 to E-331 | later | covered | N04 l.145, l.149 (victim clips); grab LEAVE |  |
| E-383 | later | mentioned | N04 l.188 | Rider clips said never to drift; the length mismatch (up to 0.37 s) not seen. |
| E-384 | later | mentioned | N04 l.138 | Which mobs lack rider clips not recorded. |
| E-388 | decision | mentioned | N02 l.131, l.227 (amber ore glow) | Recorded as an effect; no verdict. |
| E-393 | later | covered | N14 l.18 |  |
| E-412 to E-424 | later | mentioned | N02 l.129, l.224, l.69 | Swim and wake effects recorded; never judged for the aquatic breach and dive row. |
| E-488 | decision | mentioned | N02 l.130, N11 l.9 | As D-152. |
| E-496 | improves plan | missed | - | Particle files pointing at textures not in the mod: not found. |
| E-498 | improves plan | mentioned | GUIDE 2g (missing locator drops the emitter; baby moss locator) | Baby emitter faults recorded; no check proposed for Nublar's particle keyframes. |
| E-539 to E-545, E-548 | later | covered | N05 l.240 |  |
| E-554 | later | mentioned | N05 l.240 (chorusoatl tame 2 variants) | Listed; no verdict. |
| E-566 | improves plan | mentioned | N05 l.230, N17 l.102 (egg sounds reuse turtle events) | Recorded; never offered as a stand-in for Nublar's laying. |
| E-568 | later | mentioned | N17 l.102 (saddle equip uses horse armour) | Recorded; no verdict. |
| E-575 | decision | mentioned | N03 l.328 (Dazed ear-ringing) | Recorded; D499 took the slow but did not judge the sound. |
| E-642 | improves plan | missed | - | Unreferenced ogg files: not found. |
| E-652 to E-657, E-679 | later | mentioned | N05 l.119-l.122, l.257 | Amber building set described; never judged as decoration. |
| E-676 | later | mentioned | N04 l.176 (scorching horn blow clip), N05 l.266 | Horn use pose recorded; never linked to a Nublar item. |
| E-697 | improves plan | covered | N04 Ideas "Rules file telling a first-person mod ... LEAVE" | Old: out of scope. New: add player-animation mods to the BH.3 check. |
| E-698 | improves plan | mentioned | N04 l.191, l.307 (clips never referenced) | Dead clips noted; no check proposed. |
| E-699 | improves plan | covered | GUIDE 2g (camouflage key on a down clip that does not exist), N04 l.307 |  |
| E-700 | improves plan | mentioned | GUIDE 2g (ripple child never spawns), N02 l.69 | Two cases noted; the unregistered and never-fired particle files not counted. |
| E-701 | improves plan | covered | GUIDE 2g (strips ask more frames than cells: stars, sculk_raptor) | Old found 2; new finds 11. |
| E-703 | improves plan | missed | - | Bones whose side name clashes with the parent: not found. |
| E-711 | in plan | covered | N02 Ideas "Fallback to a particle when an effect is off ... COVERED"; PLAN 2.3 (BH.1) |  |
| E-713 | later | covered | N04 Ideas tack bones COVERED |  |
| F-001 | later | covered | N04 Ideas "Guidebook ... LEAVE"; PLAN 3 |  |
| F-005 | later | covered | N04 l.362-l.363, l.382 (pop-ups) |  |
| F-007 to F-014, F-108, F-109 | later | covered | N04 5.1 Guidebook; guidebook LEAVE |  |
| F-033 | improves plan | covered | GUIDE 7b (help text shows the live key binding) |  |
| F-034, F-089, F-090, F-105 | later | covered | N04 l.380 (recipe widget cycles tags) |  |
| F-035, F-110, F-111 | later | covered | N04 l.379; PLAN D493 |  |
| F-042 | improves plan | missed | - | Dialogue screen closes only when no Archie at all is loaded: not found. |
| F-043 to F-045, F-087, F-091 to F-093 | later | covered | N03 l.342 (menus LEAVE), N04 l.388-l.389 |  |
| F-046, F-047, F-094 to F-097 | later | mentioned | N04 l.392, N17 l.158 | As A-005. |
| F-070 | later | covered | N17 l.138, N10 l.25 |  |
| F-072 | in plan | covered | N03 l.347; PLAN D493 |  |
| F-081 | later | covered | PLAN 3 (guidebook kept as reference) |  |
| F-084 | improves plan | missed | - | Esc and the inventory key close a pop-up first: not found. |
| G-018 | later | covered | N03 Ideas "hatchling tamed to the placer ... LEAVE" (D17) |  |
| G-020 | later | covered | PLAN 3 ("parents that help a hatch"), PLAN 4 (eggs) |  |
| G-027 | later | covered | N03 Ideas hatchling LEAVE |  |
| G-036 | decision | mentioned | N10 l.248 (light 10, XP 3-7), N02 l.227 | Recorded; no verdict. |
| G-037 to G-039 | later | mentioned | N05 l.119-l.122 | As E-652. |
| G-048 | in plan | covered | N03 l.328; PLAN D499 |  |
| G-054 | later | covered | PLAN 3 |  |
| G-055 | in plan | covered | PLAN D496, N10 l.224 |  |
| G-086 to G-090, G-119 | later | covered | N03 l.342, N10 l.53 |  |
| G-115 | decision | mentioned | N03 l.328 | As E-575. |
| H-001 to H-009 ... H-101 to H-107 (24 rows) | later | mentioned | N05 l.276 | Amber recipes listed; no verdict. |
| H-065 | later | covered | PLAN 3 (guidebook) |  |
| H-122 to H-135, H-170, H-171, H-180, H-197 to H-203 | later | mentioned | N05 l.311 (61 recipe-unlock advancements) | Counted; no verdict. |
| H-181 | later | covered | PLAN 3 (guidebook) |  |
| H-184 to H-190 | later | covered | N03 Ideas "Spot a species advancement ... LEAVE" | Old: left out (lab-bred animals). New: reference for D727's field guide. |
| H-191 to H-196 | in plan | covered | N03 l.347; PLAN D493 |  |
| H-204 to H-209, H-212, H-214, H-220 to H-224 | later | mentioned | N05 5.2 loot tables | Block loot not judged. |
| H-240 | later | mentioned | N05 l.357, N10 l.247, N08 l.94 | Ribcage fossil structure recorded; N08 calls fossil sites a fit for F1.1/F4.1 in one line; nothing reached the plan. |
| H-259, H-260 | decision | missed | - | c: convention tags on ore and storage blocks: not found. |
| H-265 | improves plan | mentioned | N05 l.366 | The Alex's Caves tag is recorded; the misplaced data/data copy is not. |
| I-008 | in plan | covered | N16 l.170, N10 l.48; PLAN D498 |  |
| I-015 | later | covered | N17 l.138 (bindings active only while riding) |  |
| I-024, I-094 | later | covered | N03 Ideas spot advancement LEAVE | As H-184. |
| I-033 | later | covered | N04 l.157, l.436 | New point: vanilla 26.2 camera_distance attribute. |
| I-036, I-046 | later | covered | N04 l.154, l.190, l.436 |  |
| I-053 | improves plan | missed | - | Weapon wear on multipart hits: not found (N03 l.398 covers only the part lookup cost). |
| I-071 | later | covered | N10 l.65, N03 l.342 |  |
| I-075 | later | covered | N03 l.355 (no rider or distance check) |  |
| I-090 | later | mentioned | N10 l.247 | Ribcage processor partly recorded; raw amber in the fossil not judged. |
