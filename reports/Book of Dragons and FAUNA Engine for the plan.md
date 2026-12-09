# Book of Dragons and FAUNA Engine: proposal for the plan

Date: 2026-12-09. Status: the lead answered 26 decisions and 2 backlog rows (section 3.1), and 36 decisions from the full ledger with 3 design questions (section 3.2), on 2026-12-08, and 16 further design questions on 2026-12-09. Every answer that needs a design has one (D1 to D22). The catalogue behind this paper was checked block by block on 2026-12-09; the check brought out 38 more decisions, which are open (N37 to N74). Nothing is in the plan yet: no D-number is assigned and no plan document is changed.

Studied: FAUNA Engine 1.3 and Book of Dragons 1.4.2 for Minecraft 1.21.1 (both jars decompiled, 165,000 lines, and all data files), the wiki (26 pages), both mod pages, and the changelogs of Book of Dragons 1.4 to 1.4.2 and FAUNA 1.0, 1.2 and 1.3. Earlier changelog text was not recovered. Nobody ran the mods: every cost figure is arithmetic from code, not a measurement.

Not read: the dragon models, rigs and animation clips, which are encrypted (`bookofdragons.core`, and the `.fmdl` and `.frig` files inside it). From the unpacked copy the lead supplied, this report uses file names and the one plain player animation file only; such facts carry ◆.

Companion files, each the single source for its content:
- `reports/Book of Dragons and FAUNA Engine systems.md`: the complete catalogue. All 5,092 mechanics in 496 systems, each with a verdict on merit and typed proposals.
- `reports/Book of Dragons and FAUNA Engine designs.md`: twenty-two implementation-ready designs, D1 to D22. Codex checked D1 to D13 against the lead's answers (54 findings, all fixed; the fix round is not re-checked). Codex checked D14 to D22 on 2026-12-09 (122 findings, 23 blockers; 110 applied in full and 12 in part after each was verified; this fix round is not re-checked either).
- `research_notes/Book of Dragons and FAUNA Engine/08_digest_by_topic.md`: how the two mods work, 25 topics, with every number.
- `research_notes/Book of Dragons and FAUNA Engine/`: notes 00 to 07 (baseline, source audits, traces); 09 to 12 and 16 (five Codex reviews of the paper and designs; 16b is the fix log for the last); 13a to 13c (the ledger, one row per mechanic with its source line); 14a to 14c (the system blocks before merging); 15a to 15c (the check of every block; 15d is the log of what was applied). The ledger corrects 84 claims in notes 01 to 07; where they differ, the ledger is right.

## 1. Summary

- **The engine's strength is the mind.** An animal sees and hears, keeps feelings about each individual it has met, and picks what to do by a score contest between drives whose thresholds follow six personality traits. Nublar already keeps trust per player, credits the keeper who filled a feeder, spreads alarms and remembers the place where a mate died. What it lacked was narrower: lasting fear of one identified player, a memory of who was seen to hurt a mate, and a test for "no way out". All three are now decided (P1, P2, I1).
- **Its body stack is strong.** The own animation runtime, own shaders, GPU skinning and client-placed hit parts do not carry over; Nublar's GeckoLib layers, server body pose and leg IK do that job under rules the lead already set. But of 186 body systems, 147 are rated theirs better or a gap. Most are jobs Nublar has not planned yet: body mass, buoyancy, water and flight movement, carrying, riding, camera. For the six land species the take is body mass and weight classes (N13, N30), water and ground movement (N14, N15, N25 to N29), body contact (N34 to N36), phased solves and a resting tail chain (I5), and 58 smaller improvements; the rest is carried to the later packages by name (3.5).
- **It is not built for herds.** A contact in view is never dropped from an animal's live memory, so the species caps of 6 to 20 fail in a crowd and work grows with the square of the group (`Knowledge.java:2037`). Finished path searches are delivered with no cap per tick (`AsyncSolver.java:66-73`). Every design here is written per player or per group, not per pair of animals.
- **Behaviour that the player cannot read looks like a bug.** Version 1.4 shipped with a note asking players not to report AI quirks. Versions 1.4.1 and 1.4.2 then added on-screen requests, memory pages and reason lines, capped memory, and fixed entity duplication and relation desync. The effect on bug reports is unknown; the direction is clear. Design D6 ships the reason with the behaviour.
- **Its loop is find, befriend, ride.** The offspring factory returns nothing and every animal reports adult (`DragonBase.java:306-309`, `FaunaBase.java:4640-4645`); 1.4.1 removed eggs and growth. "Nesting" is roosts that animals claim and sleep in. Taming is far deeper than Nublar's, and it is their whole game.
- **On merit, most of their systems do more than Nublar's plan.** Of 496 systems, 290 rate theirs better and 94 are gaps; Nublar is better or equal in 90. In most "theirs better" cases Nublar's rule exists but is narrower, later or has no numbers yet. A verdict is not a proposal: what Nublar takes is in the typed items (section 2).
- **No dependency, no copied code.** Each item is an idea for Nublar's own code.

Counts: 26 answered decisions, 2 technical start values and 2 answered backlog rows (3.1); 36 answered and 38 open decisions and 19 answered design questions (3.2); 8 improvements with a design or row plus 138 from the ledger (3.3); 5 checks (3.4); 5 pointers plus 163 later items (3.5); 134 items not taken, each with its reason (3.6).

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
| Decision | 98 | 54 answered (3.1, 3.2); 43 open, merged into the 38 rows N37 to N74; 1 left to the Mosasaurus package (G121a) |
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
| P25 | **Clone variation is ± 5 %.** Two unedited clones of one species are nearly alike; visible differences come from edits, donor genes and breeding. | Sets `editing.variation_percent`, which the plan left to the task plan | F1.5, F1.9 | D5 |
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

Each row merges the catalogue items in its last column. N1 to N36 are answered (lead, 2026-12-08). N37 to N74 came out of the check of the catalogue and are open.

#### Answered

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
| N14 | **Yes, per species.** A swimming animal settles at a set waterline (start: half the body under water), tuned per species. | Adds to D382 | F2.1 | D15 | B8b, G118a |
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
| N26 | **Velociraptor and Gallimimus.** Both can jump a two-block rise of terrain or solid blocks, never a fence or wall block. | The one-block step rule (F2.1) for these two species | F2.1 | D16 | B23b |
| N27 | **Yes.** An animal that flees or hunts across water swims up to 1.5 times faster, at the sprint stamina cost. | Adds to D383 | F2.1 | D15 | B44a |
| N28 | **Yes.** Sleep debt slows stamina recovery, down to 30 % at full debt. | D105 (its halving becomes the first step of the debt); D525's two lines stay | F2.4 | D16 | B19c |
| N29 | **Yes, an agility gene.** A new editable, inherited gene scales turn rate inside a species range. | Adds a gene to F1.5 and F2.0 | F1.5, F2.0, F2.1 | D16 | B16b |
| N30 | **Weight classes in one file.** A shared file defines weight classes (inertia, mass, waterline and the like); a species names its class and may override single values. | The per-species movement values of M0.B00: the D525 speed-up time and the D382 wade share move to the class | M0.B00, F2.1 | D14 | B1c, B20c |
| N31 | **With buildings and fences.** Whether a Velociraptor opens doors is decided there. | None now | F3.1 | | B52a |
| N32 | **Yes, and parents feed young.** An animal that gets no place at the food takes one piece and eats it nearby; a carnivore parent carries a piece to its young. | F2.4 (eat at the source; head contact is needed only for the take) | F2.4, F2.5 | D21 | B76a |
| N33 | **With riding.** Mount storage is decided there. | None now | D487 | | B79a |
| N34 | **Yes.** A player can stand on the back of a large animal while it stands still. | F2.1 hit parts (target only) | F2.1 | D17 | B166a |
| N35 | **Yes.** Each body section gently pushes players and small animals aside, once per creature. | F2.1 collision (main box only) | F2.1 | D17 | B167a |
| N36 | **Up to 24.** Arrows stay stuck where they hit, move with the body and drop off over time. | Adds to D7, D485 | F2.2 | D17 | B169a |

Design questions answered the same day:
- **D1:** a standing species plays its warning display at an animal it remembers as an attacker, with no attack unless the fight rules start one.
- **D10:** the darkness penalty shrinks with the Nocturnal gene: +50 % halves it, +100 % removes it; a negative value adds nothing.
- **D13:** milk ends spit blindness like a wash (rest of twice the time blind); death clears the blindness and the rest period.

Design questions answered on 2026-12-09:
- **D9 (N20):** the note of an animal that died or left the park list stays readable under "Former animals" until the player deletes it.
- **D10 (N1):** the see-through list holds the electric fence wires, all vanilla fences and fence gates, iron bars and glass panes. Electric fence posts and glass blocks were not chosen and stay off it.
- **D11 (N7):** being alone can stress a roaming tame and break its bond, as for any tame. The young of a roaming tame are wild.
- **D14 (N13, N30):** the proposed classes stand; each adult mass is the franchise mass scaled to the in-game body size (Tyrannosaurus 3,820 kg, Velociraptor 425 kg, Triceratops 6,940 kg, Gallimimus 600 kg, Brachiosaurus 56,400 kg). Dilophosaurus keeps 400 kg: its figure is already a real-animal mass and the notes give no source height to scale it by.
- **D16 (N26, N29):** the two-block jump grows with the animal's size. Agility donors are ocelot +30 %, cat +20 %, rabbit +20 % and turtle −30 %.
- **D17 (N34):** an animal of 2,400 kg or more can be stood on: adult Tyrannosaurus, Triceratops and Brachiosaurus, and their young from 86 %, 70 % and 35 % of adult height.
- **D18 (N2):** more than one animal, but not the whole herd, walks up to one player who holds food: a cap per player, start value 3.
- **D19 (N10):** leaves count as cover for a bed.
- **D20 (N22):** an introduction moves only an animal that has no herd.
- **D21 (N32):** young animals take and carry a piece of food like any animal.
- **D22 (N19):** a mark lasts 3 in-game days, comes in the 16 dye colours and is put on with an Animal Marker of 16 uses. It comes off in water, by the owner's hand, or when a new mark replaces it. Rain was not chosen and does not wash it off.

Set without a question (technical): food trust is given only for an item with positive nutrition for that species (G21a); a reload never changes a wounded animal's missing health (B13b). Breath reserve and surfacing for marine animals is decided with Mosasaurus (G121a).

#### Open

Each row gives today's rule, one bounded option and a recommendation. Every number is a start value for playtest. "Keep" is recommended only where the row names a concrete cost.

| N | Question | Today's rule | Bounded option and recommendation | Package | Systems |
|---|---|---|---|---|---|
| N37 | Should a warning display aimed at one animal make that animal give way? | A herd alarm (D63) and a warning display that only faces its target | **Yes.** The addressed animal gives way for up to 80 ticks, longer the closer it was. No fight. A large animal can clear a smaller one off a feeder | F2.5, F2.6 | M22b |
| N38 | Should an animal crowded by an animal of another herd or species step away, then warn? | Personal space (D165, D166) is answered only toward a player | **Yes.** It steps back for up to 40 ticks, warns for up to 80 and stops when the other leaves. No attack, no grudge. Herd mates keep the feeding queue | F2.5, F2.6 | M40b |
| N39 | Should a hungry animal hold back from a dropped piece of food while a larger animal stands over it? | A dropped item has no claim and no queue | **Yes.** It skips that piece and picks another or waits. Hunger keeps rising; feeders do not change | F2.4 | M57b |
| N40 | Should an adult remember its last rival for a while after a fight? | A fight moves dominance for one day (D524); nothing else is remembered | **Yes.** For one in-game day it keeps its personal-space distance from that rival. The memory never starts a fight | F2.5 | G82c |
| N41 | Should an animal break off a fight that makes no progress? | It retreats on health only (D523), so a fight against something it cannot reach goes on | **Yes.** A fight that is not a hunt ends after 200 ticks with no hit landed and no ground gained. The never-retreat cases of D523 stay | F2.6 | M109b |
| N42 | Should an animal that spent much stamina get drowsy sooner? | Every animal rolls drowsiness at the same rate in its rest window | **Yes.** The roll rises up to 2 times with stamina spent that day. Never sleep outside the window | F2.4 | M68c |
| N43 | Should natural healing depend on food? | Healing is free; it halves only in distress (D109) | **Stop while starving.** No natural healing while hunger is urgent (below 25 %). Richer option: each heart healed also costs a set amount of hunger | F2.4 | M69c, G14a |
| N44 | Should a meal fill a short reserve that running and fighting use before hunger drops? | Hunger, thirst and five food tiers; no buffer | **Yes.** A hidden reserve equal to the food's tier value, spent first by sprinting and fighting. No new bar | F2.4 | G15b |
| N45 | Should an adult with no bed lie down close to its herd? | Members lie down where the herd stops, with only the resting gap (herd decision 28) | **Yes.** A member farther than 3 body widths from its nearest mate walks closer before it lies down | F2.5 | M85b |
| N46 | Should a pen too small for its animal show, or cost anything? | Enclosure space is not a stress input in Beta, and crowding causes no stress | **Show it and add a small cost.** Below a species minimum of reachable area the hover box says "Needs more room" and the animal gains one stress step per in-game day. No blame on players, no fence breaking. Smaller option: the line only. This changes the Beta rule that space is not a stress input | F2.4, F2.5 | M89b, B67b, G22c |
| N47 | Should hand-feeding a wounded tame heal it? | The built hand-feed heals by the food's full value with no wait; the D6 feed rule gives the meal to hunger only | **Half, inside the feed wait.** A hand-fed meal heals up to half its food value, once per 2,400 ticks, so a stack of meat cannot heal a tame through a fight | F2.6 | M70a |
| N48 | Should food a keeper throws or drops earn trust when the animal eats it? | Only hand feeding earns trust (D286, P6) | **Half.** The thrower gets half the hand value (5, favourite 7.5, treat 10) under the same wait and hunger gate, so a keeper can feed a dangerous animal over a fence | F2.6 | M97c, G21b |
| N49 | Should an animal with an urgent need tell a keeper it knows? | Needs show only in the hover box (D6) | **Once.** When a trusted keeper comes back within 16 blocks, an animal with an urgent need faces them once, calls, and shows its reason line until it is met or 1,200 ticks pass. No extra trust | F2.6, F2.0 | M93b, G18b |
| N50 | Should proximity trust count only while the keeper is quiet? | +1 trust per minute within 16 blocks of a calm animal (D286) | **Yes.** A minute does not count if the keeper sprinted nearby or held a weapon | F2.6 | G19b |
| N51 | Should a keeper who fights off an attacker of a tame gain its trust? | Trust comes from calm closeness, hand feeds and feeder fills | **Yes, once per attack.** +5, only against an attacker of that animal, never for hitting its prey | F2.6 | G164b |
| N52 | Should walking on after a warning make the animal fear that player a little? | Only harm, seen harm, startles and broken feeders teach fear (D1) | **Yes, a little.** Pressing on after a warning adds a small fear, well below a light hit. Crowding alone adds nothing | F2.6 | G165b |
| N53 | Should an owner be able to set a sleeping place for a tame? | A tame on "stay" sleeps on its spot and stays there all day; N10 lets an animal pick its own bed | **Yes.** An owner-set sleep point: the tame walks there at sleep time, uses it as its bed while it can reach it, and roams by day | F2.6, F2.4 | M84a |
| N54 | Should the owner pick an order from a wheel? | Each use cycles the order; roam free makes five (N7) | **Both.** Keep the cycle; a held use opens a five-slot wheel. One new GUI art item | F2.6 | G30b |
| N55 | Should a keeper be able to call off all its animals' attacks at once? | No command stops several animals | **Yes.** One owner-only call-off clears the attack target of every owned animal within 16 blocks. It starts no attack | F2.6 | G32b |
| N56 | Should an owner be able to call one tame from a distance? | An order needs a use on the animal itself | **Yes, a whistle.** Bound to one owned animal; within 32 blocks the animal walks over on a normal path. Never a teleport. The whistle item is new art | F2.6 | G33b |
| N57 | Should a tame juvenile invite its keeper to a chase game? | The chase game (D107) is between two young | **Trial.** One invitation per in-game day, 2 to 4 catches or 240 ticks, no trust | F2.5 | G23b |
| N58 | Should a tame with the Item carrying gene bring back an item its owner dropped? | The gene only gives it a carried inventory (F2.7) | **Yes, as a keeper game.** Only the owner's dropped item, within 16 blocks, one at a time, with the walk clips | F2.7 | G140a |
| N59 | Should a tame stay weakened after it stands up from a collapse (P18)? | It stands at 15 % health with a one-day collapse wait | **Yes.** No sprint for one in-game day or until full health, shown in the hover box | F2.6 | G50b |
| N60 | Should the distance at which a lead snaps differ by species? | Vanilla's 12 blocks to the animal's centre, for every species | **A species value.** Start at 12 for all; tune for Brachiosaurus and Tyrannosaurus, whose bodies are several blocks long | F2.6 | G109b |
| N61 | Should a Dilophosaurus spit cost stamina? | A 40-tick wait and no cost | **Yes.** A fixed price per spit; no spit below it, so a long chase leaves less for spitting | F2.6 | B26b |
| N62 | Should a Dilophosaurus hold its spit when its owner or a herd mate is in the line of fire? | Nothing protects the owner or a bystander | **Yes.** It cancels the release; the clip ends with no blob and the wait starts | F2.6 | G42c |
| N63 | What does a spit blob do when it hits water? | Nothing is set; water washes the effect off a player (D499) | **It stops at the surface with a splash,** so water is a refuge from spit | F2.6 | G94b |
| N64 | Which attack does a Dilophosaurus use when? | Its approach ends in "bite or spit" (D4) | **Spit at a player or a threat it warns or defends against; bite on a hunt** | F2.6 | G151b |
| N65 | Should a large species ignore a small vanilla hazard? | Every species takes all vanilla hazard damage | **Sweet berry bushes only,** for adult Tyrannosaurus, Triceratops and Brachiosaurus. No fire or lava immunity | F2.1 | G113b |
| N66 | Should the kind of wound mark follow what caused it? | A wound mark is placed where the hit lands and sized by the attacker (D485) | **Yes, three groups.** A shot leaves a puncture or a stuck arrow, a strike a bite or scratch, a spike a scratch. A data pack can extend the groups | F2.3, F2.1 | G147b |
| N67 | Should a skin variant be able to change size or movement, not only the look? | Variants are cosmetic (F2.2) | **Yes, bounded.** Checked overrides of size and movement values only; a broken override falls back to the species values | F2.2 | B2c |
| N68 | Should two marking layers of one species be able to share one inherited colour? | Each layer has its own colour and inherits alone | **Allow it in species data,** set on none of the six species until an artist asks | F2.2 | G1b |
| N69 | Should a species have more than one colour family? | A lab clone's unset layers follow the body's colour family (P16) | **Up to two families,** each with its own anchor layer, on lab clones only | F2.2 | G3b |
| N70 | Should a clone's matching colours also follow the body's lightness? | P16 matches hue only | **Yes.** A matching colour must also be within one lightness step of the body | F1.5, F2.2 | G163b |
| N71 | Should an animal carry a hidden second colour that can show in its young? | Each colour layer comes from one parent; an animal carries only what it shows | **Yes, colour layers only.** The hidden colour is readable in the Sequencer; no blending | F2.5, F1.5 | G161b |
| N72 | Should a species file define named variants with a look and a temperament? | Named raptors are not in Beta; a donor variant changes colour only | **Yes, bounded.** One skin set plus at most the four behaviour traits, chosen only in the Sequencer at 100 % DNA, never rolled | F1.5 | G4c |
| N73 | Should a lab recipe work before the player has unlocked it? | The recipe book shows the recipe at the first fossil or amber; crafting works regardless | **Keep.** Blocking needs a crafting hook and a crafter hook on both loaders, and lab parts are already gated by their materials (D78) | F1.12 | G70b |
| N74 | Should the tablet guide have a variant page per species? | One fact page per species (D9) | **Yes.** One page listing the skin sets and morphs the player has seen. No separate nature page | Tablet | G78b |

The designs leave 22 questions of their own open, each with options, a recommendation and the default the builder uses until it is answered; the head of the designs file lists them.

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

The ledger adds 138 more improvements of the same kind (M 33, B 58, G 47). Each has its rule, package and cost in section 4 of the systems file. Each is checked against the plan before it goes in.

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
| Request ladder, bucking trial, bond levels | Taming is their whole game; in Nublar it would outweigh the lab loop. One plain request is open (N49) | None | M91b, M92a, M103a, G27a, G29a |
| Graded obedience | A side system; D6 shows the order state | None | G31a |
| Blaming passers-by for a pen, trust for freeing an animal, breaking out of a sound pen | A sound, powered paddock must hold, and release must not farm trust. Whether a pen that is too small shows is open (N46) | D536 | M89a, M90b, B67a, G22a |
| Home territory, exile | Herd areas let a keeper rotate paddocks with no trespass fights | D165, D166. Judged to hold for herds; a territory for solitary carnivores stays a candidate for a later look | M81a, M82a, G116a |
| Wild adult spawning, roosts as homes, whistle storage | Wild adults skip the cloned-founder loop; a stored Tyrannosaurus breaks the park. A whistle that only calls is open (N56), and so is an owner-set sleeping place (N53) | None | G33a, G34a, G38a, G39a |
| Own animation expressions, GPU skinning and instancing | GeckoLib and ordinary materials work on both loaders | D69, D355. Worth re-opening only if the 100-skin test shows draw calls as the bottleneck (B147) | B116a, B147a, G103b |
| Grabbing players, shoulder perching, stealing, fetching a gift, owner rescue | Each judged by its dinosaur equivalent in its block; prey carrying is kept for D532. Fetching an owner's dropped item is open (N58) | None | B70a, B71a, B72a, B80a, M51a, M61a, M62a, M67a, G61a, G62a, G63a, G108b, G108c |
| Breath weapons beyond the spit | No planned species has the organ; the spit keeps its mouth origin, range and cover checks (G42, G45) | None | G43a, G52a to G57a, B172a, B174a to B178a, B180a |

Rulings the catalogue says are worth re-opening, each in a narrow form: slat sight (M18), roam free (M54), one companion (M58), a play object (M65), a bounded bed search (M83), carrying own food (B76), clip aliases (B110) and group move (G32) were put to the lead and are answered in 3.2. Two stay candidates: route search across land and water if a later species needs it (B50), and instanced drawing (B147).
