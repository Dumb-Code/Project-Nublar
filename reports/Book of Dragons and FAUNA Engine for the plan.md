# Book of Dragons and FAUNA Engine: proposal for the plan

Date: 2026-12-09. Status: every decision in this paper is answered, and so is every question in the designs. The lead answered 26 decisions and 2 backlog rows (section 3.1) and 36 decisions from the full ledger with 3 design questions (section 3.2) on 2026-12-08. On 2026-12-09 he answered 84 further design questions and the 38 decisions that a block-by-block check of the catalogue brought out (N37 to N74). Every answer that needs a design has one (D1 to D32), and the improvements that need no decision are in D33 to D39. It is in the plan since 2026-12-09: the decisions are plan rows D700 to D803 (register section "D700 and later" of `docs/plan/engineering-backlog.md`), and the plan cites the designs as BD-1 to BD-39. Plan numbers by row: P1 = D700, P1a = D701, P1b = D702, P2 = D703, P3 = D704, P4 = D705, P27 = D706, P5 = D707, P6 = D708, P7 = D709, P8 = D710, P9 = D711, P10 = D712, P11 = D713, P12 = D714, P13 = D715, P14 = D716, P15 = D717, P16 = D718, P17 = D719, P18 = D720, P19 = D721, P21 = D722, P22 = D723, P24 = D724, P25 = D725, P26 = D726, B1 = D727, B2 = D728, N1 = D729, N2 = D730, N3 = D731, N4 = D732, N5 = D733, N6 = D734, N7 = D735, N8 = D736, N9 = D737, N10 = D738, N11 = D739, N12 = D740, N13 = D741, N14 = D742, N15 = D743, N16 = D744, N17 = D745, N18 = D746, N19 = D747, N20 = D748, N21 = D749, N22 = D750, N23 = D751, N24 = D752, N25 = D753, N26 = D754, N27 = D755, N28 = D756, N29 = D757, N30 = D758, N31 = D759, N32 = D760, N33 = D761, N34 = D762, N35 = D763, N36 = D764, N37 = D765, N38 = D766, N39 = D767, N40 = D768, N41 = D769, N42 = D770, N43 = D771, N44 = D772, N45 = D773, N46 = D774, N47 = D775, N48 = D776, N49 = D777, N50 = D778, N51 = D779, N52 = D780, N53 = D781, N54 = D782, N55 = D783, N56 = D784, N57 = D785, N58 = D786, N59 = D787, N60 = D788, N61 = D789, N62 = D790, N63 = D791, N64 = D792, N65 = D793, N66 = D794, N67 = D795, N68 = D796, N69 = D797, N70 = D798, N71 = D799, N72 = D800, N73 = D801, N74 = D802, P20 = D803.

Studied: FAUNA Engine 1.3 and Book of Dragons 1.4.2 for Minecraft 1.21.1 (both jars decompiled, 165,000 lines, and all data files), the wiki (26 pages), both mod pages, and the changelogs of Book of Dragons 1.4 to 1.4.2 and FAUNA 1.0, 1.2 and 1.3. Earlier changelog text was not recovered. Nobody ran the mods: every cost figure is arithmetic from code, not a measurement.

Not read: the dragon models, rigs and animation clips, which are encrypted (`bookofdragons.core`, and the `.fmdl` and `.frig` files inside it). From the unpacked copy the lead supplied, this report uses file names and the one plain player animation file only; such facts carry ◆.

Companion files, each the single source for its content:
- `reports/Book of Dragons and FAUNA Engine systems.md`: the complete catalogue. All 5,092 mechanics in 496 systems, each with a verdict on merit and typed proposals.
- `reports/Book of Dragons and FAUNA Engine designs.md`: thirty-nine implementation-ready designs, D1 to D39. Codex checked D1 to D13 against the lead's answers (54 findings, all fixed; the fix round is not re-checked). Codex checked every design at least once: D14 to D22 (122 findings), a re-check of D1 to D22 after the lead's answers of 2026-12-09 (110 findings), D23 to D32 (135 findings) and the improvement designs D33 to D39 (178 findings). Every finding was verified and applied, in full or in part. The last three fix rounds are not re-checked.
- `research_notes/Book of Dragons and FAUNA Engine/08_digest_by_topic.md`: how the two mods work, 25 topics, with every number.
- `research_notes/Book of Dragons and FAUNA Engine/`: notes 00 to 07 (baseline, source audits, traces); 09 to 12, 16, 17a, 17b and 18a (eight Codex reviews of the paper and designs; 16b, 17c, 17d and 18b are the fix logs for the last four); 13a to 13c (the ledger, one row per mechanic with its source line); 14a to 14c (the system blocks before merging); 15a to 15c (the check of every block; 15d is the log of what was applied). The ledger corrects 84 claims in notes 01 to 07; where they differ, the ledger is right.

## 1. Summary

- **The engine's strength is the mind.** An animal sees and hears, keeps feelings about each individual it has met, and picks what to do by a score contest between drives whose thresholds follow six personality traits. Nublar already keeps trust per player, credits the keeper who filled a feeder, spreads alarms and remembers the place where a mate died. What it lacked was narrower: lasting fear of one identified player, a memory of who was seen to hurt a mate, and a test for "no way out". All three are now decided (P1, P2, I1).
- **Its body stack is strong.** The own animation runtime, own shaders, GPU skinning and client-placed hit parts do not carry over; Nublar's GeckoLib layers, server body pose and leg IK do that job under rules the lead already set. But of 186 body systems, 147 are rated theirs better or a gap. Most are jobs Nublar has not planned yet: body mass, buoyancy, water and flight movement, carrying, riding, camera. For the six land species the take is body mass and weight classes (N13, N30), water and ground movement (N14, N15, N25 to N29), body contact (N34 to N36), phased solves and a resting tail chain (I5), and 58 smaller improvements; the rest is carried to the later packages by name (3.5).
- **It is not built for herds.** A contact in view is never dropped from an animal's live memory, so the species caps of 6 to 20 fail in a crowd and work grows with the square of the group (`Knowledge.java:2037`). Finished path searches are delivered with no cap per tick (`AsyncSolver.java:66-73`). Every design here is written per player or per group, not per pair of animals.
- **Behaviour that the player cannot read looks like a bug.** Version 1.4 shipped with a note asking players not to report AI quirks. Versions 1.4.1 and 1.4.2 then added on-screen requests, memory pages and reason lines, capped memory, and fixed entity duplication and relation desync. The effect on bug reports is unknown; the direction is clear. Design D6 ships the reason with the behaviour.
- **Its loop is find, befriend, ride.** The offspring factory returns nothing and every animal reports adult (`DragonBase.java:306-309`, `FaunaBase.java:4640-4645`); 1.4.1 removed eggs and growth. "Nesting" is roosts that animals claim and sleep in. Taming is far deeper than Nublar's, and it is their whole game.
- **On merit, most of their systems do more than Nublar's plan.** Of 496 systems, 290 rate theirs better and 94 are gaps; Nublar is better or equal in 90. In most "theirs better" cases Nublar's rule exists but is narrower, later or has no numbers yet. A verdict is not a proposal: what Nublar takes is in the typed items (section 2).
- **No dependency, no copied code.** Each item is an idea for Nublar's own code.

Counts: 26 answered decisions, 2 technical start values and 2 answered backlog rows (3.1); 74 answered decisions and 87 answered design questions (3.2); 8 improvements with a design or row plus 138 from the ledger (3.3); 5 checks (3.4); 5 pointers plus 163 later items (3.5); 134 items not taken, each with its reason (3.6).

## 2. Coverage

The two mods hold 5,092 mechanics, grouped into 496 systems. The first version of this paper judged 175 of those mechanics (3 %) and left the rest lumped or out. Every system now has a block in `reports/Book of Dragons and FAUNA Engine systems.md` with what it is, what Nublar has for the same job, a verdict on merit, the ruling in the way (kept apart from the verdict) and typed proposals.

| Area | Mechanics | Systems | Theirs better | Gap | Same | Nublar better | No dinosaur use |
|---|---:|---:|---:|---:|---:|---:|---:|
| M: mind and behaviour | 525 | 135 | 84 | 25 | 1 | 25 | 0 |
| B: body, movement, riding, animation, rendering | 774 | 186 | 102 | 45 | 16 | 14 | 9 |
| G: genetics, taming, combat, items, world, data | 3,793 | 175 | 104 | 24 | 16 | 18 | 13 |
| **All** | **5,092** | **496** | **290** | **94** | **33** | **57** | **22** |

Area G counts each data file and tag as a mechanic, which is why it is large.

How to read a verdict: it compares their shipped system with Nublar's rule as if no earlier ruling existed. "Nublar better" and "Same" are given only where Nublar's side is built, or planned with its numbers set.

What comes out of the 496 systems:

| Item type | Count | Where it goes |
|---|---:|---|
| Already in the plan, or in an answer of the lead | 241 | Cited in its block; no new work |
| Improve (adds to a planned feature, changes no decided rule) | 138 | Section 3.3 |
| Decision | 98 | 97 answered (3.1, 3.2); 1 left to the Mosasaurus package (G121a) |
| Later (a later package) | 163 | Section 3.5 |
| Needs art that does not exist | 34 | Systems file, section 6 |
| Not for Nublar, with the reason in game terms | 134 | Section 3.6 |

111 systems rated Theirs better or Gap were absent from the first version; the systems file lists them in its index (column "In the paper before the ledger" = nothing).

Where each requested topic is covered:

| Topic | Systems |
|---|---|
| AI engine, think schedule, personality | M1 to M14, M110 |
| Senses, memory, relations with players and animals | M15 to M49, G111, G112, G115, G165 |
| Drives and behaviours (food, play, sleep, rank, hunt, flee, territory, confinement) | M50 to M90, G22, G23, G116, G144 |
| Taming, care, orders, ownership | M91 to M109, G18 to G33 |
| Genetics, colours, heredity | G1 to G8, G161 to G163 |
| Stats, stamina, health | G9 to G16, B5 to B7, B13 to B19 |
| Physics sheet, weight classes, mass | B1 to B4, B14, G10, G17 |
| Grabbing and carrying | B9, B10, B68 to B76, G11, G12, G59 to G63, G171 |
| Ground movement and steering | B20 to B24, M119 to M122, G130 |
| Swimming and diving | B8, B41 to B48, B54, B55, G118 to G121 |
| Flight | B4, B11, B12, B30 to B40, B56, B60, M116, M117, M123, M124, G122 to G125, G159 |
| Pathfinding | B50 to B67, M125 to M128, G131, G132, G172 |
| Riding, camera, HUD, screens | B77 to B107, M106, M107, G86 to G88, G126 to G129, G155 |
| Animation runtime and clips | B108 to B130, G98 |
| Inverse kinematics and procedural motion | B131 to B142 |
| Rendering, level of detail, optimization, performance | B143 to B151, B186, M2, M3, M5, M126, M134, G103, G133 |
| Effects and sound | B152 to B164, B171 to B181, G89, G90, G93 to G96, G167 |
| Hit parts, wounds, attacks | B165 to B170, G40 to G58, G175 |
| Roosts, nesting, bedding, wild spawning | M83 to M85, G34 to G39, G160 |
| Progression: items, recipes, structures, traders, advancements, guide | G64 to G81, G166, G168 |
| Data, packs, saving, network, compatibility, config | M6, M7, M32, G91, G92, G97 to G106, G134, G148, G149, G152 to G154 |
| Debug and authoring tools | M127, M131 to M135, B86, B95, B184, B185, G83, G135, G173 |

Review state: three Codex runs (Astra, xhigh) built the ledger and the systems from the notes and the mod source, and found 84 wrong claims in the notes. Three fresh Codex runs then checked every block against the plan, the lead's answers and the mod source: 416 findings. Six Claude Opus checkers opened the evidence for each finding; 383 were applied in full, 32 in part, 1 needed no change, and none was rejected whole. 232 verdicts changed; 172 of them moved from "Nublar better" or "Same" to "Theirs better" or "Gap". The corrected blocks have not been checked again. Nobody ran the mods.

## 3. Proposals

### 3.1 Decisions (lead, 2026-12-08)

The lead answered every row below on 2026-12-08. "Changes" names the decided rule that the answer replaces or extends. Every number is a config start value for playtest.

| P | Decision | Changes | Package | Design |
|---|---|---|---|---|
| P1 | **Yes.** Each animal keeps fear and familiarity for each player, beside trust. Fear fades while the player is away. Fear does not slow trust: trust gains stay as decided. | Adds to the trust rules (D163, D286, D495) | F2.6 | D1 |
| P1a | **Yes.** Harm costs trust: −20 when that player hits the animal, −5 when that player breaks its feeder or a tree it eats inside its space. | D286 and D498 had no trust loss | F2.6 | D1 |
| P1b | **Yes, both ways.** The warning and flee distance follows the player: 0.5 to 1.5 times personal space. A keeper it knows well and does not fear gets closer or gets no warning; a feared player is warned or fled from sooner. | D165, D218, D287, D492 | F2.6 | D1 |
| P2 | **Yes.** Every group member that sees a player hurt a mate or its young fears that player (about a quarter of a direct hit; doubled for its young). The witness test is the same sight result as detection. No group attack. | Adds to the herd alarm (D63) | F2.5, F2.6 | D1 |
| P3 | **Yes.** The 6-block startle depends on surprise: an unnoticed player startles unless trust is above 70 % of the taming threshold; one noticed earlier but out of sight, unless above 40 %; one in view never. | The "startled at 6" rule for players | F2.6 | D1 |
| P4 | **Yes, capped.** An animal keeps a small wariness of people from players it has forgotten. It sets a stranger's starting fear, at most 20 of 100, and never makes a stranger start friendlier. (The recommendation was no.) | New | F2.6 | D1 |
| P27 | **Yes.** Fear also applies to non-player attackers. A row is made only when the animal is hurt by another animal or a hostile mob, or sees one hurt a mate or its young. It is keyed by the attacker's pack or herd, else its species; at most 8 rows per animal. A flee species flees that pack sooner (1.0 to 1.5 times the distance), and a predator first seen inside 6 blocks startles it. A row that drops out leaves wariness of that species, capped at 20. Prey that survived an ambush is harder to ambush again; one config factor scales the effect. A standing species plays its warning display at a remembered attacker (design question D1 in 3.2). | Adds to the prey, flee and alarm rules (D63, D438, D521). Changes D60 and the 12-block stalker line of F2.5: a seen, waiting ambusher or stalker of a remembered pack counts as a threat inside 12 blocks times the fear factor | F2.5, F2.6 | D1 |
| P5 | **Yes, all four.** A leg wound slows the animal by 30 % for about 2,400 ticks; a head, leg or tail wound cuts strikes from that section to 60 %; a leg-wounded animal counts as hurt prey (the 1.5 factor, once); an active wound ranks the hurt icon as if health were 50 %. Never for hatchlings and juveniles. | Adds to D92, D485, D520, D149 | F2.1, F2.3, F2.6 | D7 |
| P6 | **Yes.** A favourite food gives 1.5 times the hand-feed trust (15), a treat 2 times (20). Carnivores: the species' own meat raw is the favourite and the same meat cooked is the treat: Tyrannosaurus beef, Velociraptor chicken, Dilophosaurus porkchop. No carnivore refuses a food. Herbivores get their picks when their plant diets exist. The refused-food rule is kept for later species: skipped in feeders and from the hand, eaten once hunger is urgent. | D286's flat +10; D195 (the feeder gauge also keeps which food it holds) | F2.4, F2.6 | D6 |
| P7 | **Yes, approach and timing.** Genes move the sprint distance (6 to 14 blocks), allow a very aggressive edited animal to run at once, and let a careful one come from behind. Genes bias the ambush wait inside 600 to 1,200 ticks and move the pack leader's deadline (30 to 120 ticks). An unedited animal behaves as decided. | D53, D59, D60; the 60-tick pack deadline | F2.5 | D4 |
| P8 | **Shared heading from the start.** A fleeing herd runs on its mates' heading by default; each animal's own escape is the fallback when the shared path is blocked. The four test scenes still run. | Settles the open question on herd flight | F2.5 | D2 |
| P9 | **Adult Gallimimus only.** After 3 failed escape paths in a row a cornered adult Gallimimus may kick or bite a threat inside reaction range, behind the existing target switches. Young never do. | D218 for the adult Gallimimus; reads both D488 target switches and never targets the owner; "in a row" has no time window (D523 keeps its 200-tick window) | F2.6 | D2 |
| P10 | **Yes.** A lone hunter that loses sight first checks where its prey was heading (up to 40 ticks of movement), then searches the last seen spot. Packs do not change. | D16 for lone hunters | F2.0, F2.6 | D3 |
| P11 | **Yes, all species.** After more than one unexplained noise from one place, a calm animal walks there and looks around, then returns. It never overrides fleeing, fighting, hunting or sleeping. | New | F2.6 | D10 |
| P12 | **Yes.** After a full 600-tick spit blindness, no new spit blindness for 1,200 ticks; after an early wash, for twice the time the player was blind. Damage, the bite, nausea and poison do not change. | Adds to D499 | F2.6 | D13 |
| P13 | **Yes, beside the breeding line.** The hover box shows one reason line in plain words with no numbers. | D149 (icons only) | F2.0, F2.6 | D6 |
| P14, P23 | **Yes.** Hearing range by sound type, in blocks: eating 6; footsteps and swimming 12; placing and breaking blocks 18; a voice sound 20; fighting 24; a roar 64; a long call 128; times the species' hearing value. A moving animal hears less far, down to 40 % at a run. Alarm calls are never reduced. Sounds that arrive as vanilla game events reach 16 blocks at most, so block and fighting sounds are heard at 16 (set without a question). (`SenseTuning.java:21-38`, `HearingSense.java:12-18`) | Fills the unset hearing radius | F2.6 | D10 |
| P15 | **Add the value, unused.** Species data gets an optional blind spot ahead of the snout, 0 for all six species. | New species key | F2.6, F2.1 | D10 |
| P16 | **Yes.** A new lab clone's unset colour layers may draw from the body's colour family. Edited, inherited and existing colours never change. | The independent palette draw | F1.5, F2.2 | D13 |
| P17 | **Both.** An owner can give a tamed animal to a nearby player, or release it. Input: sneak and use an empty hand on the animal to arm, a plain use switches between give and release, a second sneak-use within 100 ticks confirms. The "go there" order needs a different input. | New. Reserves owner sneak-use on the animal; D496's "go there" must get a separate block-target input | F2.6 | D11 |
| P18 | **Yes, off by default.** A server switch makes a tamed animal collapse and recover instead of dying. (The recommendation was no.) | Extends D29 with an off-by-default tamed-collapse switch. An eligible collapse pre-empts a D535 killing hit. Actual deaths still use D535 | F2.6 | D12 |
| P19 | **Yes.** One paleontologist visits a player once after that player's first fossil and sells the existing digsite maps. | New. The visitor's maps-only offers are an exception to D215; D210 stays (a map is offered only if its site exists) | F4.1, F1.12 | D13 |
| P21 | **Both new effects.** Stress Tolerance also moves drowsiness (1 in 40 to 1 in 24 per second around 1 in 30) and the retreat ratio (1.5 to 2.5 around 2). | Extends D13 and D112's retreat ratio and D173's gene directions. D523's 20-tick recheck uses the new ratio; its low-health override and three fight-on exceptions stay. F2.4's drowsy roll uses the same gene | F2.0, F2.4, F2.6 | D5 |
| P22 | **All terms; light replaces the night factor.** Sight score = 1 − distance ÷ sight range − angle penalty − up to 0.3 for a small target − 0.35 in water − 0.8 × (1 − light ÷ 15) at the player's position. Notice chance = activity level (D162) × score. The light term replaces the fixed night range factor: the Nocturnal gene shrinks it (+50 % halves it, +100 % removes it), a cathemeral animal (the three carnivores) takes half of it, a day animal all of it. The separate sneak range factor (× 0.8) is dropped; the 25 % sneak level and the small-target term stay. (`SightSense.java:12-59`, `SenseTuning.java:9-19`) | Fills the unset distance scale; replaces the night range factor (D262) and the sneak range factor. Keeps D112 (+ intelligence points) and hyper intelligence (+15 points), added once to the base chance. The Nocturnal exemption reads the gene, not the activity window; sleep windows (D49, D97) are unchanged | F2.6 | D10 |
| P24 | **Approved as start values.** Aggression gene on the warning cooldown (× 0.67 at +100 % to × 1.33 at −100 %) and on notice range (+15 % to −15 %); Stress Tolerance on the stress threshold (+15 to −15 points). | Sizes for directions already decided (D173) | F2.0, F2.6 | D5 |
| P25 | **Clone variation is ± 8 %.** (The lead raised it from 5 % in the plan review of 2026-12-09.) Two unedited clones of one species are nearly alike; visible differences come from edits, donor genes and breeding. | Sets `editing.variation_percent`, which the plan left to the task plan | F1.5, F1.9 | D5 |
| P26 | **Intelligence is the midpoint of the species range, moved by the gene.** No random roll at hatch: an individual's intelligence is fully explained by its genes. | Fills a gap: the plan gave a range and no rule. One rating reader for every D112 user, including detection (D10) | F2.0 | D4, D5, D10 |

Set without a question, as a technical start value in config:
- **P20:** a 4-block margin on each side of every distance line. It settles D326 and adds the margin to D393's 32, 48 and 64-block leg lines, the F2.3 layer hold, the F2.2 frame-skip lines and the 32-block bend cadence. D299 stays gated; D328 stays pending.
- **P14, P23:** hearing of sounds that arrive as vanilla game events is cut to 16 blocks after scaling, because vanilla delivers them no farther.

Backlog, decided for when the tablet is built (lead, 2026-12-08). Nothing here is built in Beta:

| B | Decision | Design |
|---|---|---|
| B1 | **Yes, with the tablet.** The tablet holds a field guide that fills in per player from watching: a species page gains a fact when that player sees it happen. Completing a species page is a fourth advancement per species, beside the three of D493. The tablet gets an animated in-hand model (settles D494 for the tablet; new art for an artist), and is accepted only with that approved model. | D9 |
| B2 | **Yes, all park animals.** The tablet lists the animals in the player's park with mood, worst needs, wound state and place. What counts as "the player's park" is designed with the tablet. | With the tablet |

### 3.2 Decisions from the full ledger

Each row merges the catalogue items in its last column. The lead answered N1 to N36 on 2026-12-08 and N37 to N74 on 2026-12-09.

#### Answered on 2026-12-08

| N | Decision | Changes | Package | Design | Systems |
|---|---|---|---|---|---|
| N1 | **Yes.** An animal sees a player through fence blocks on a see-through list; it still cannot walk through them. | Adds to the sight rule (P22) | F2.6, F3.1 | D10 | M18a |
| N2 | **Look and approach.** A hungry, calm animal turns its head to food a nearby player holds and walks up to be fed. | Adds to D287 | F2.6 | D18 | M19a, M50a |
| N3 | **Yes.** One unexplained noise makes an awake animal glance toward it; two make it walk over (P11). | Adds to P11 | F2.6, F2.3 | D10 | M24a |
| N4 | **Yes.** Herd members near a newcomer look at it once when it joins. Nothing is saved. | New | F2.5 | D18 | M26a |
| N5 | **No.** Peaceful difficulty changes nothing; the target switches (D488) stay the only control. | None | | | M37a |
| N6 | **Up to 8 places, also witnessed harm.** An animal remembers up to 8 dangerous places, merged within 3 blocks, each for a day; a place where it saw a mate hurt counts. Routes cost more near them; a feeder and an exit stay reachable. | D61 (one place) | F2.4, F2.5 | D19 | M48b, B57a |
| N7 | **Yes.** A fifth order, "roam free": the animal lives with its herd and keeps its owner. | D496 (four orders); the F2.5 rule that tamed animals stay out of groups | F2.6 | D11 | M54a |
| N8 | **Trial for juveniles.** Each juvenile has one preferred companion it rests, walks and plays beside. | Adds to F2.5 herd data and the D107 partner pick | F2.5 | D20 | M58a |
| N9 | **Later, when art exists.** A ball for a lone juvenile is wanted; the ball model and sprite go on the art list as a need. | None now | F2.5 | | M65a, B182a, G64a |
| N10 | **Yes, and remember the bed.** At rest time an animal checks reachable spots once, prefers a covered one, and returns to it each night while it stays reachable. | Herd decision 28 (sleep where they stop) | F2.4, F2.5 | D19 | M83a, B24b, G37a |
| N11 | **Yes.** A cornered animal in a closed pen first runs to the farthest point it can reach; only then does a failed escape count. | Adds to P9 and the D523 count | F2.5, F2.6 | D2 | M88a, B66a |
| N12 | **A calm look.** An empty-hand touch on a calm animal that knows the player makes it turn and look, at most once per 40 ticks. No trust. | New | F2.6 | D18 | M101a, B82b, G25a |
| N13 | **Yes, with knockback now.** Each species has an adult mass, scaled with growth. A hit moves a light animal more than a heavy one. Carrying capacity and load slowing use it later. | New species value | F2.1, D532 | D14 | B3a, B14a, G10a, G11a, G12a |
| N14 | **Yes, per species.** A swimming animal settles at a waterline set for its species from its model; half the body under water is only the value a species starts with until its own is set in a playtest. | Adds to D382 | F2.1 | D15 | B8b, G118a |
| N15 | **Trial.** A route pays a small toll each time it changes between land and water. | Adds to D384 | F2.1 | D15 | B51c |
| N16 | **Yes.** A species file may point a named action at another existing clip of that species; a bad name fails the file. | Adds to F2.3 clip selection | F2.3 | D22 | B110a |
| N17 | **Blink where layers exist; pupils later.** Awake animals near the player blink on rigs that have closed-eye layers. Moving pupils wait for a movable pupil. | New | F2.3 | D22 | B141a, B142a |
| N18 | **With the tablet.** Group move orders are given from the tablet's animal list. | None now | Tablet | | G32a |
| N19 | **Yes, plan it now.** An owner can put a washable mark on an animal that does not touch its DNA and wears off. The mark overlay and applicator are new art. | New; art list need | F2.6 | D22 | G65a |
| N20 | **Yes, per animal and per species.** The tablet holds private notes of up to 512 characters. | Adds to B1, B2 | Tablet | D9 | B105a, G80a |
| N21 | **Keep.** Warning distance does not depend on approach direction or a held weapon. | None | | | M39b |
| N22 | **Same-species introduction.** Once per day a well-known keeper feeding two animals of one species lets the newcomer join that herd calmly. Never changes predator and prey. | Adds to herd joining (F2.5), D286 | F2.5, F2.6 | D20 | M41a |
| N23 | **Faster near an adult or its owner.** A young animal's stress falls twice as fast for about a minute after it rejoins an adult of its herd, or its owner; never with a predator in sight. | Adds to D271 | F2.4, F2.5 | D20 | M45a |
| N24 | **5-second lock.** For 100 ticks after hitting an animal, that player's care gives no trust. | Adds to P1a | F2.6 | D1 | M94b |
| N25 | **Yes.** An AI animal may back up a few blocks at one third speed before it turns. | Adds to D346, D525 | F2.1 | D16 | B22b |
| N26 | **Velociraptor and Gallimimus.** Both can jump a two-block rise of terrain or solid blocks. They also jump onto or over a fence, wall or gate when its top is within their jump height and, for an electric fence, it has no power. A powered fence is never jumped. | The one-block step rule (F2.1) for these two species | F2.1 | D16 | B23b |
| N27 | **Yes.** An animal that flees or hunts across water swims up to 1.5 times faster, at the sprint stamina cost. | Adds to D383 | F2.1 | D15 | B44a |
| N28 | **Yes.** Sleep debt slows stamina recovery, down to 30 % at full debt. | D105 (its halving becomes the first step of the debt); D525's two lines stay | F2.4 | D16 | B19c |
| N29 | **Yes, an agility gene.** A new editable, inherited gene scales turn rate inside a species range. | Adds a gene to F1.5 and F2.0 | F1.5, F2.0, F2.1 | D16 | B16b |
| N30 | **Weight classes in one file.** A shared file defines weight classes (inertia, mass, waterline and the like); a species names its class and may override single values. | The per-species movement values of M0.B00: the D525 speed-up time and the D382 wade share move to the class | M0.B00, F2.1 | D14 | B1c, B20c |
| N31 | **With buildings and fences.** Whether a Velociraptor opens doors is decided there. | None now | F3.1 | | B52a |
| N32 | **Yes, and parents feed young.** An animal that gets no place at the food takes one piece and eats it nearby; a carnivore parent carries a piece to its young. | F2.4 (eat at the source; head contact is needed only for the take) | F2.4, F2.5 | D21 | B76a |
| N33 | **With riding.** Mount storage is decided there. | None now | D487 | | B79a |
| N34 | **Yes.** A player can stand on the back of a large animal while it stands still. | F2.1 hit parts (target only) | F2.1 | D17 | B166a |
| N35 | **Yes.** Each body section gently pushes players and small animals aside, once per creature. The push has no safety guard: it can push into a fence, fire or lava, or off a ledge; that risk is part of the game. | F2.1 collision (main box only) | F2.1 | D17 | B167a |
| N36 | **Up to 24.** Arrows stay stuck where they hit, move with the body and drop off over time. | Adds to D7, D485 | F2.2 | D17 | B169a |

Design questions answered the same day:
- **D1:** a standing species plays its warning display at an animal it remembers as an attacker, with no attack unless the fight rules start one.
- **D10:** the darkness penalty shrinks with the Nocturnal gene: +50 % halves it, +100 % removes it; a negative value adds nothing.
- **D13:** milk ends spit blindness like a wash (rest of twice the time blind); death clears the blindness and the rest period.

Design questions answered on 2026-12-09:
- **D9 (N20):** the note of an animal that died or left the park list stays readable under "Former animals" until the player deletes it.
- **D10 (N1):** the see-through list holds the electric fence wires, all vanilla fences and fence gates, iron bars and glass panes. Electric fence posts and glass blocks were not chosen and stay off it.
- **D11 (N7):** being alone can stress a roaming tame and break its bond, as for any tame. The young of a roaming tame are wild.
- **D14 (N13, N30):** the proposed classes stand; each adult mass is the franchise mass scaled to the in-game body size (Tyrannosaurus 3,820 kg, Velociraptor 425 kg, Triceratops 6,940 kg, Gallimimus 600 kg, Brachiosaurus 56,400 kg). Dilophosaurus keeps 400 kg, confirmed by the lead: its figure is already a real-animal mass. Mass also resists the push of an explosion. The largest adults are not moved by a hit at all.
- **D15 (N15, N27):** the bank toll applies at every change between land and water, shallow fords included. Calm swimming drains stamina slowly, more than walking and less than running (start: half the running drain). Below a third of its stamina, a calm swimmer that is not fleeing or hunting heads for the nearest bank.
- **D16 (N25, N26, N29):** the two-block jump grows with the animal's size. Agility donors are ocelot +30 %, cat +20 %, rabbit +20 % and turtle −30 %. An animal backs up when it leaves a feeder or drinking spot, when it has no room for a tight turn, and when it flees into a dead end.
- **D17 (N34):** an animal of 2,400 kg or more can be stood on: adult Tyrannosaurus, Triceratops and Brachiosaurus, and their young from 86 %, 70 % and 35 % of adult height. A player who slides off takes normal fall damage, and a back beside a fence can still be stood on. (N35) Any small animal is pushed, the pusher's own young and herd mates included. (N36) A stuck arrow falls off visibly; a Piercing arrow leaves none; a carcass shows none.
- **D18 (N2):** more than one animal, but not the whole herd, walks up to one player who holds food: a cap of 3 per player, which the lead confirmed as the start value. Held food ranks after feeders and before plants among an animal's food sources.
- **D19 (N6, N10):** leaves count as cover for a bed. An animal does not sleep within range of a remembered danger place, and a herd also avoids such places when it picks grazing spots and travel targets. Starvation and thirst do not mark a place, for the animal itself or for the herd of a mate that died that way. A juvenile rests at its companion's side first and uses its own bed on nights apart.
- **D20 (N22):** an introduction moves only an animal that has no herd. A herdless animal that a keeper has just hand-fed waits 200 ticks before it joins a herd by itself, so the keeper can choose the herd. "Once per day" counts per introduced animal, and the newcomer makes no leader challenge on its first day. (N8) Any juvenile of the species can be a companion; the closest in age is preferred. (N23) A reunion counts after at least 600 ticks apart.
- **D21 (N32):** young animals take and carry a piece of food like any animal.
- **D22 (N19):** a mark lasts 3 in-game days, comes in the 16 dye colours and is put on with an Animal Marker of 16 uses. It comes off in water, by the owner's hand, or when a new mark replaces it. Rain was not chosen and does not wash it off. (N17) An animal lying down awake has its eyes open and blinks; only sleep closes them.

Set without a question (technical): food trust is given only for an item with positive nutrition for that species (G21a); a reload never changes a wounded animal's missing health (B13b). Breath reserve and surfacing for marine animals is decided with Mosasaurus (G121a).

#### Answered on 2026-12-09

The check of the catalogue brought these out. Every number is a start value for playtest. The four "Keep" rows need no design.

| N | Decision | Changes | Package | Design | Systems |
|---|---|---|---|---|---|
| N37 | **Yes.** An animal at which a warning display is aimed gives way for up to 80 ticks, longer the closer it stood. No fight. | The warning display (F2.6) only faced its target | F2.5, F2.6 | D23 | M22b |
| N38 | **Yes.** An animal crowded inside its personal space by an animal of another herd or species steps back for up to 40 ticks, warns for up to 80 and stops when the other leaves. No attack, no grudge. Herd mates keep the feeding queue. | Personal space (D165, D166) was answered only toward players | F2.5, F2.6 | D23 | M40b |
| N39 | **Yes.** A hungry animal skips a dropped piece of food while a larger animal stands over it, and picks another or waits. Hunger keeps rising; feeders do not change. | A dropped item had no claim | F2.4 | D23 | M57b |
| N40 | **Yes, for one day.** An adult keeps its personal-space distance from its last rival for one in-game day. The memory never starts a fight. | Adds to D524 | F2.5 | D23 | G82c |
| N41 | **Yes, after 10 seconds.** A fight that is not a hunt ends after 200 ticks with no hit landed and no ground gained. The never-retreat cases stay. | Adds to D523 (retreat on health only) | F2.6 | D24 | M109b |
| N42 | **Yes.** The drowsy roll rises up to 2 times with the stamina spent that day. Never sleep outside the rest window. | The flat drowsy roll of F2.4 | F2.4 | D24 | M68c |
| N43 | **Stops while starving.** No natural healing while hunger is urgent (below 25 %). Healing does not cost hunger. | Adds to D109 | F2.4 | D24 | M69c, G14a |
| N44 | **Yes.** A meal fills a hidden reserve equal to the food's tier value; sprinting and fighting spend it before hunger drops. No new bar. | Adds to the F2.4 hunger rule | F2.4 | D24 | G15b |
| N45 | **Yes.** An adult with no bed that is farther than 3 body widths from its nearest herd mate walks closer before it lies down. | Herd decision 28 | F2.5 | D25 | M85b |
| N46 | **Show it and add stress.** Below a species minimum of reachable area the hover box says "Needs more room" and the animal gains one stress step per in-game day. No blame on players, no fence breaking. | The Beta rule that enclosure space is not a stress input | F2.4, F2.5 | D25 | M89b, B67b, G22c |
| N47 | **Half, inside the feed wait.** A hand-fed meal heals a wounded tame by up to half its food value, once per 2,400 ticks. | The built full heal with no wait; adds to the D6 feed rule | F2.6 | D26 | M70a |
| N48 | **Half the hand value.** The player who threw or dropped food gets 5 trust (favourite 7.5, treat 10) when the animal eats it, under the same wait and hunger gate. | D286, P6 (hand only) | F2.6 | D26 | M97c, G21b |
| N49 | **Yes, once per return.** When a trusted keeper comes back within 16 blocks, an animal with an urgent need faces them once, calls, and shows its reason line until the need is met or 1,200 ticks pass. No extra trust. | Adds to D6 (hover only) | F2.6, F2.0 | D26 | M93b, G18b |
| N50 | **Keep.** Every minute near a calm animal counts for trust, whatever the keeper does. | None | |  | G19b |
| N51 | **Yes, +5 once per attack.** A keeper who hits an attacker of a tame animal gains its trust. Never for hitting its prey. | Adds to D286, D495 | F2.6 | D26 | G164b |
| N52 | **Keep.** Walking on after a warning teaches the animal nothing; the warn-then-attack rule applies. | None | |  | G165b |
| N53 | **Yes.** An owner can set a sleeping place for a tame: it walks there at sleep time, uses it as its bed while it can reach it, and roams by day. | Adds to N10, D496 | F2.6, F2.4 | D27 | M84a |
| N54 | **Cycle and wheel.** A plain use still cycles the order; a held use opens a five-slot order wheel. One new GUI art item. | Adds to D496 | F2.6 | D27 | G30b |
| N55 | **Yes.** One owner-only call-off clears the attack target of every owned animal within 16 blocks. It starts no attack. | Adds to D496 | F2.6 | D27 | G32b |
| N56 | **Yes, a whistle.** Bound to one owned animal; within 32 blocks the animal walks over on a normal path. Never a teleport, never storage. The whistle item is new art. | Adds to D496 | F2.6 | D27 | G33b |
| N57 | **Yes, as a trial.** A tame juvenile invites its owner to the chase game once per in-game day; 2 to 4 catches or 240 ticks; no trust. | Adds to D107 | F2.5 | D28 | G23b |
| N58 | **Yes, as a keeper game.** A tame with the Item carrying gene brings back an item its owner dropped: within 16 blocks, one at a time, with the walk clips. | Adds to the F2.7 gene | F2.7 | D28 | G140a |
| N59 | **Yes.** A tame that stands up from a collapse (P18) cannot sprint for one in-game day or until full health; the hover box shows it. | Adds to P18 | F2.6 | D28 | G50b |
| N60 | **A value per species.** The distance at which a lead snaps starts at vanilla's 12 blocks for all and is tuned for Brachiosaurus and Tyrannosaurus. | Vanilla's fixed 12 blocks | F2.6 | D28 | G109b |
| N61 | **Keep.** A Dilophosaurus spit costs no stamina; the 40-tick wait stays the only limit. | None | |  | B26b |
| N62 | **Yes.** A Dilophosaurus holds its spit when its owner or a herd mate is in the line of fire: the clip ends with no blob and the wait starts. | Adds to the F2.6 spit | F2.6 | D29 | G42c |
| N63 | **It stops at the surface.** A spit blob that hits water ends there with a splash. | Adds to D499 | F2.6 | D29 | G94b |
| N64 | **Spit on hunts too.** A Dilophosaurus may open a hunt with a spit and then bite; it also spits at a player or a threat it warns or defends against. (The recommendation was to bite only on a hunt.) | Settles "bite or spit" in D4 | F2.6 | D29 | G151b |
| N65 | **All of them.** No dinosaur of any age takes damage from sweet berry bushes, and the bushes do not slow it. No fire or lava immunity. (The recommendation was the three large adults only.) | Vanilla hazard damage for every species | F2.1 | D30 | G113b |
| N66 | **Yes, three groups.** A shot leaves a puncture or a stuck arrow, a strike a bite or scratch, a spike a scratch. A data pack can extend the groups. | Adds to D485, N36 | F2.3, F2.1 | D30 | G147b |
| N67 | **Yes, size and movement only.** A skin variant may override size and movement values, each checked; a broken override falls back to the species values. | F2.2 (variants were cosmetic) | F2.2 | D30 | B2c |
| N68 | **Allowed in species data, never an exact match.** Two marking layers may be linked so that their colours are related, but they never get the same colour: any two layers of an animal must differ at least slightly, never the same shade. Set on none of the six species until an artist asks. | F2.2 (each layer alone) | F2.2 | D31 | G1b |
| N69 | **Any number of families.** A species file may sort its colour layers into families, each with its own lead layer and at least two layers. Only a new lab clone's unset layers follow a family; a species that names none behaves as P16 says. | Extends P16 (one family from the body) | F2.2 | D31 | G3b |
| N70 | **Yes, hue and lightness.** A matching colour must also lie within one lightness step of the layer it follows. | Extends P16 (hue only) | F1.5, F2.2 | D31 | G163b |
| N71 | **Yes, colour layers only.** An animal can carry a hidden second colour that can show in its young. The Sequencer shows it; colours never blend. | F2.5 (each layer from one parent) | F2.5, F1.5 | D31 | G161b |
| N72 | **Yes.** A species file may define named variants: one skin set plus any of the seven behaviour genes (aggression, intelligence, herd or pack size, tamability, nocturnal, stress tolerance, agility), with no limit on how many one variant sets. Chosen only in the Sequencer at 100 % DNA, never rolled. (The question offered at most four traits; the lead took all seven.) | Named variants were not in Beta | F1.5 | D32 | G4c |
| N73 | **Keep.** A lab recipe works whenever its materials are there; the recipe book only shows it later. | None | |  | G70b |
| N74 | **Yes.** The tablet guide gets one variant page per species, listing the skin sets and morphs the player has seen. No separate nature page. | Adds to B1 | Tablet | D32 | G78b |

N68 and N70 pull in opposite directions (never the same shade, yet close in lightness). Design D31 gives both a measure: any two layers differ by a small colour difference (start: 3.5, CIEDE2000; the lead placed it between 2 and 5 after renders on the Tyrannosaurus), and a matching layer lies within 4 lightness points of the one it follows. A colour that comes out too close is not refused: its tint is shifted just enough.

The designs leave no question open.

Questions from designs D23 to D32, answered on 2026-12-09:
- **D23 (N38, N39):** at a feeder or carcass the feeding queue wins: an animal that holds a spot or a queue place there is not shooed. A predator and its prey never crowd each other; only the hunt and flee rules answer them. A parent never blocks the piece it dropped for its own young.
- **D24 (N44):** a second meal tops the reserve up to that food's value; meals do not add up.
- **D25 (N45, N46):** the walk-closer rule runs at night and in rests longer than 400 ticks, not in short journey pauses. Minimum reachable area for one adult: Tyrannosaurus 3,200 blocks, Brachiosaurus 3,200, Triceratops 2,048, Velociraptor 1,152, Dilophosaurus 1,152, Gallimimus 800 (the lead doubled the proposed values). Herd size raises it: each further adult of the herd adds a quarter of the species value, up to 4 times the species value; young do not count. This changes D106 (no crowding stress) for pen size only. An area closed only by natural ground counts too.
- **D26 (N48, N49, N51):** thrown food credits its thrower whenever the animal eats it, for the item's whole life on the ground. The need cue goes to the owner and to any player the animal has trust in. The defender credit has no daily limit.
- **D27 (N53 to N56):** a roaming tame uses its owner's sleeping place only when the place lies inside its herd's resting area that night. Setting a sleeping place does not change the animal's order. A tame juvenile with a sleeping place and a companion goes to the sleeping place, and the companion lies beside it there. After a call-off an animal leaves that target alone for 1,200 ticks, unless the target hurts it, its owner or its young. A whistled animal takes the follow order when it arrives, and the whistle wakes a sleeping animal. The Keeper Whistle is crafted from 1 bone and 1 iron nugget and can be dyed.
- **D28 (N57, N58):** a tame on stay may play keeper tag and fetch near its spot, then walks back to it. A fetcher that is not hungry brings back food of its own diet like any item; a hungry one eats it.
- **D29 (N62, N64):** a dinosaur hit by spit sees nothing while its blindness lasts (600 ticks); it still hears and still gets herd alarms. A blob already in flight hits an owner who steps into its path, like any player.
- **D31 (N68, N71):** of two inherited colours the one from the more common palette shows and the rarer one hides; equal rarity is a coin flip at laying. Where inherited colours would come out too close, the young shows its other inherited colour on that layer; a fresh colour is rolled only when no mix of the parents' colours fits.
- **D32 (N72):** picking a named variant counts as one skin pick; its behaviour genes use no edit slots and add no risk. Each behaviour gene the variant sets must be isolated in the drive first, like a hand edit.

Questions from the improvement designs D33 to D39, answered on 2026-12-09:
- **D33 (sleep):** being moved wakes a sleeping or resting animal, scaled on its size: it rouses when something other than its own walk moves it more than a share of its body length within 20 ticks (start: a quarter). A large animal sleeps through small movements.
- **D34 (foot planting):** a planted foot is pinned fully while the animal walks; the run keeps the decided 30 %. A switch returns the walk to the decided blend if a playtest shows the full pin breaks a walk.
- **D36 (calls):** a young animal makes a soft contact call when it invites another to play. An animal that sets out to check a noise sometimes calls and sometimes goes silently (start: half the time).

Answers given during the plan review on 2026-12-09:
- **D25 (N46):** herd size raises the minimum pen size (see the D25 line above).
- **D17 (N35):** the body push has no safety guard; it can push a player or a small animal into anything.
- **D15 (N14):** the waterline is set per species from its model; half the body is only the starting value.
- **D16 (N26):** the two jumpers may jump onto or over a fence, wall or gate of the right height when it is not powered.
- **D30 (N65):** sweet berry bushes neither hurt nor slow a dinosaur.
- **D31 (N68):** two colours of one animal only have to differ slightly: not the same shade. A colour that comes out too close to another layer is not refused; the game shifts its tint just enough, in the Sequencer result and in a hatchling.
- **D5 (P25):** clone variation is 8 %, not 5 %.
- **Texture cache (F2.2):** only unedited animals may fall back to the untinted skin when the cache is full; an animal with edited colours always shows them.
- **D2 (P8):** a fleeing herd keeps one shared direction only loosely: each animal runs within a spread around the herd's heading (start: 30 degrees to either side).
- **D1 (P27):** the distance at which a predator startles an animal depends on size: 6 blocks for a predator as tall as the animal, more for a larger predator and less for a smaller one (start: between 3 and 12 blocks).
- **D10 (P22):** the sight score also decides when an animal first notices another animal, not only a player: distance, angle, size, water and darkness all count. Once noticed, a target stays noticed while there is a line of sight.
- **D10 (N1):** animals also see other animals through the see-through blocks. Through such a block an animal watches and may display; it starts a hunt only when a path to the target exists. Bites and spit still need a clear line.

### 3.3 Improvements that touch no decision

| I | What changes | Package | From the mods | Design |
|---|---|---|---|---|
| I1 | **D523's "no way out" gets a test:** a set number of failed flee paths inside a time window. It feeds only the decided retreat rule. | F2.6 | Each route failure adds 0.20 pressure, 0.50 counts as cornered (`FaunaMind.java:1413-1432`); the fight line then drops from 0.5 to 0.4 (`Bend.java:11-14`) | D2 |
| I2 | **A hunter keeps its prey unless another scores 2 times better.** For places, only where one animal picks an unclaimed spot before a claim; herd destinations, claims, the feeding queue and the nearest-remembered-spot trek (D385, D386) stay. | F2.0, F2.4 | `Election.java:13-18` | D3 |
| I3 | **An approved gene effect keeps its low and high end as config numbers.** The gene it reads and its curve stay in the Java registry (D30). | F2.0 | Values written as low end, high end, trait (`MindSheet.java:101-126`) | D5 |
| I4 | **The Debug Stick shows the latest recorded detection attempt on the holder:** channel, result, when, how far. The log is bounded; an evicted entry reads "no recent record". | F2.1, F2.6 | An unused snapshot builder (`FaunaDebug.java:113-135`) | D6 |
| I5 | **A herd's reduced-rate pose work is spread over ticks.** Leg and chain solves are phased by entity id, which spreads a balanced group but is not a hard limit; a settled tail chain stops solving until something moves. A server shortcut is allowed only where the hit parts come out identical. | F2.1, F2.3, BH.1 | `RigLod.java:74-99`; rest after 10 still updates per link (`AxialChain.java:489-495, 1069-1083`) | D8 |
| I6 | **No gait flicker at a river bank.** An animal starts to swim at the approved depth and returns to wading at a lower one, and only when grounded. | F2.1 | Systems B41, B47 | Row |
| I7 | **Young take turns in their chase game (D107).** A touch swaps chaser and chased, and the pair must part before the next catch counts. | F2.5 | `Play.java:185-198, 322-325` | Row |
| I8 | **Four regression cases** from their faults: a reload in mid-attack cannot repeat a hit (`OmniMeleeAttackHandler.java:528-548`); a config value read before the config loads is the safe one (`ModCommonConfig.java:102-115`); a data or art update never rerolls a living animal's genome or stats (`FaunaBase.java:4004`); a per-player memory caps the entries in view too. | F2.1, F2.6, M0.B00 | As cited | D1 for the last |

The ledger adds 138 more improvements of the same kind (M 33, B 58, G 47). Each has its rule, package and cost in section 4 of the systems file, and each is worked out in designs D33 to D39, grouped by package: D33 behaviour and needs, D34 species core and movement, D35 appearance, gene editing and eggs, D36 animation, sound and effects, D37 groups, D38 the player and taming, D39 config, data, world and later packages. Each design starts with a table that says, row by row, whether the row needed a design, was already covered by D1 to D32, or is already in the plan or the code.

### 3.4 Checks added to existing tasks

| C | Check | Their fault it mirrors | Package |
|---|---|---|---|
| C1 | An animal saved to NBT and added again has one set of hit parts | Entities duplicated when another mod stored them (1.4.1) | F2.1 |
| C2 | The per-player row survives a relog and a server restart | Dragon-to-dragon relations reverted in multiplayer (1.4.1) | F2.6 |
| C3 | 100 animals with 100 different skins stay inside the baked-texture cache limit | Their cache aims at 64 and keeps every entry in use (`GeneticsTextureCache.java:26-55`) | F2.2 |
| C4 | Per-player rows hold with 100 animals and 5 players in one paddock | A crowd flushed their memory and broke taming (1.4.2) | F2.6 |
| C5 | A clip interrupted mid-blend, and a sound marker at a frame boundary after a long frame | A last sound marker can be lost on a time jump (`ClipPlayer.java:253-286`) | F2.3 |

### 3.5 Pointers for later packages

| L | For | Idea to reuse |
|---|---|---|
| L1 | Riding of the three later mounts (D487; no design now) | One seat point per species as a model locator. Third-person zoom shortened by walls. The player's own camera view saved on mount and restored on dismount (`RideClientEvents.java:589`). Comfort switches from the first version. Their fault: lean is applied before and after the wall test, so the view can enter a wall (`CameraPositionMixin.java:167-194`). ◆ Their player animation file holds four clips: riding idle, lean left, lean right, staff use |
| L2 | Pteranodon flight (R02e, Release 1; flight design and tasks wait for the clips under D392 and D484) | Keep one reference for that later design: AI flight holds a height band over terrain, descends on a glide line and flares before touch-down (`Roam.java:76`, `Glide.java:12`, `LandTransition.java:67`). Their fault: the take-off cost is paid before the headroom check (`FaunaBase.java:4564`) |
| L3 | Prey handling (D532 candidate) | Both contact points must reach the prey, and a mass limit decides what can be carried (`GripReach.java:37`, `GripComponent.java:411`) |
| L4 | Tracking beacon (backlog) | Pinned animals as a compass row with distance; six entries on the wire (`PinnedPlacesMessage.java:138`, `PinnedHud.java:71-81`) |
| L5 | Tablet (backlog) | Guide text generated from species data, so a new species needs no guide code (`SpeciesFacts.java:153-1010`) |

The ledger adds 163 items for later packages; the systems file lists them in section 5:

| Later package | Items |
|---|---:|
| Pteranodon and flight (R02e) | 49 |
| Riding (D487) | 28 |
| Tablet and tracking beacon | 26 |
| Other | 25 |
| Prey handling (D532) | 18 |
| Mosasaurus and water (R02d) | 17 |

### 3.6 Not taken

134 items in 132 systems are typed "Not for Nublar", and 22 systems have no dinosaur use. Each has its own reason in its block. The main groups:

| What | Why not, on merit | Ruling, kept apart | Items |
|---|---|---|---|
| Score contest for the whole brain | The ladder guarantees that a parent guards and a juvenile flees | Full scoring was rejected before | M12a, M13a |
| Personality from the animal's ID | Not heritable, not editable; it would hide what a gene edit did | None | M9b |
| Request ladder, bucking trial, bond levels | Taming is their whole game; in Nublar it would outweigh the lab loop. One plain request is decided (N49) | None | M91b, M92a, M103a, G27a, G29a |
| Graded obedience | A side system; D6 shows the order state | None | G31a |
| Blaming passers-by for a pen, trust for freeing an animal, breaking out of a sound pen | A sound, powered paddock must hold, and release must not farm trust. A pen that is too small now shows and costs stress (N46) | D536 | M89a, M90b, B67a, G22a |
| Home territory, exile | Herd areas let a keeper rotate paddocks with no trespass fights | D165, D166. Judged to hold for herds; a territory for solitary carnivores stays a candidate for a later look | M81a, M82a, G116a |
| Wild adult spawning, roosts as homes, whistle storage | Wild adults skip the cloned-founder loop; a stored Tyrannosaurus breaks the park. A whistle that only calls (N56) and an owner-set sleeping place (N53) are decided | None | G33a, G34a, G38a, G39a |
| Own animation expressions, GPU skinning and instancing | GeckoLib and ordinary materials work on both loaders | D69, D355. Worth re-opening only if the 100-skin test shows draw calls as the bottleneck (B147) | B116a, B147a, G103b |
| Grabbing players, shoulder perching, stealing, fetching a gift, owner rescue | Each judged by its dinosaur equivalent in its block; prey carrying is kept for D532. Fetching an owner's dropped item is decided as a keeper game (N58) | None | B70a, B71a, B72a, B80a, M51a, M61a, M62a, M67a, G61a, G62a, G63a, G108b, G108c |
| Breath weapons beyond the spit | No planned species has the organ; the spit keeps its mouth origin, range and cover checks (G42, G45) | None | G43a, G52a to G57a, B172a, B174a to B178a, B180a |

Rulings the catalogue says are worth re-opening, each in a narrow form: slat sight (M18), roam free (M54), one companion (M58), a play object (M65), a bounded bed search (M83), carrying own food (B76), clip aliases (B110) and group move (G32) were put to the lead and are answered in 3.2. Two stay candidates: route search across land and water if a later species needs it (B50), and instanced drawing (B147).
