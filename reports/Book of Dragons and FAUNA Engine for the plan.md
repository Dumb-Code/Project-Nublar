# Book of Dragons and FAUNA Engine: proposal for the plan

Date: 2026-12-08. Status: the lead answered the first 26 decisions and 2 backlog rows on 2026-12-08 (section 3.1); each has a design (D1 to D13). A full ledger of both mods then showed that the first version of this paper had judged 3 % of their mechanics. This version is rebuilt from that ledger: every system has a verdict (section 2), and the lead answered 36 further decisions from it the same day (section 3.2); 28 of those still need a design. Nothing is in the plan yet: no D-number is assigned and no plan document is changed.

Studied: FAUNA Engine 1.3 and Book of Dragons 1.4.2 for Minecraft 1.21.1 (both jars decompiled, 165,000 lines, and all data files), the wiki (26 pages), both mod pages, and the changelogs of Book of Dragons 1.4 to 1.4.2 and FAUNA 1.0, 1.2 and 1.3. Earlier changelog text was not recovered. Nobody ran the mods: every cost figure is arithmetic from code, not a measurement.

Not read: the dragon models, rigs and animation clips, which are encrypted (`bookofdragons.core`, and the `.fmdl` and `.frig` files inside it). From the unpacked copy the lead supplied, this report uses file names and the one plain player animation file only; such facts carry ◆.

Companion files, each the single source for its content:
- `reports/Book of Dragons and FAUNA Engine systems.md`: the complete catalogue. All 5,092 mechanics in 496 systems, each with a verdict on merit and typed proposals.
- `reports/Book of Dragons and FAUNA Engine designs.md`: thirteen implementation-ready designs, D1 to D13, updated to the lead's answers and checked by Codex against them (54 findings, all fixed; the fix round is not re-checked).
- `research_notes/Book of Dragons and FAUNA Engine/08_digest_by_topic.md`: how the two mods work, 25 topics, with every number.
- `research_notes/Book of Dragons and FAUNA Engine/`: notes 00 to 07 (baseline, source audits, traces); 09 to 12 (four Codex reviews of the paper and designs); 13a to 13c (the ledger, one row per mechanic with its source line); 14a to 14c (the system blocks before merging). The ledger corrects 84 claims in notes 01 to 07; where they differ, the ledger is right.

## 1. Summary

- **The engine's strength is the mind.** An animal sees and hears, keeps feelings about each individual it has met, and picks what to do by a score contest between drives whose thresholds follow six personality traits. Nublar already keeps trust per player, credits the keeper who filled a feeder, spreads alarms and remembers the place where a mate died. What it lacks is narrower: lasting fear of one identified player, a memory of who was seen to hurt a mate, and a test for "no way out".
- **Its body stack is stronger than the first version of this paper said.** The own animation runtime, own shaders, GPU skinning and client-placed hit parts do not carry over; Nublar's GeckoLib layers, server body pose and leg IK do that job under rules the lead already set. But of 186 body systems, 97 are rated theirs better or a gap. Most are jobs Nublar has not planned yet: body mass, buoyancy, water and flight movement, carrying, riding, camera. For the six land species the take is body mass and weight classes (N13, N30), water and ground movement (N14, N15, N25 to N29), body contact (N34 to N36), phased solves and a resting tail chain (I5), and 40 smaller improvements; the rest is carried to the later packages by name (3.5).
- **It is not built for herds.** A contact in view is never dropped from an animal's live memory, so the species caps of 6 to 20 fail in a crowd and work grows with the square of the group (`Knowledge.java:2037`). Finished path searches are delivered with no cap per tick (`AsyncSolver.java:66-73`). Every design here is written per player or per group, not per pair of animals.
- **Behaviour that the player cannot read looks like a bug.** Version 1.4 shipped with a note asking players not to report AI quirks. Versions 1.4.1 and 1.4.2 then added on-screen requests, memory pages and reason lines, capped memory, and fixed entity duplication and relation desync. The effect on bug reports is unknown; the direction is clear. Design D6 ships the reason with the behaviour.
- **Its loop is find, befriend, ride.** The offspring factory returns nothing and every animal reports adult (`DragonBase.java:306-309`, `FaunaBase.java:4640-4645`); 1.4.1 removed eggs and growth. "Nesting" is roosts that animals claim and sleep in. Taming is far deeper than Nublar's, and it is their whole game.
- **The first version left most of the mods out.** It judged 175 of 5,092 mechanics. The ledger and the systems catalogue now cover all of them; 102 systems rated theirs better or a gap had been absent.
- **No dependency, no copied code.** Each item is an idea for Nublar's own code.

Counts: 26 answered decisions, 2 technical start values and 2 answered backlog rows (3.1); 36 answered decisions from the ledger and 3 answered design questions (3.2); 8 improvements with a design or row plus 94 from the ledger (3.3); 5 checks (3.4); 5 pointers plus 112 later items (3.5); 139 items not taken, each with its reason (3.6).

## 2. Coverage

The two mods hold 5,092 mechanics, grouped into 496 systems. The first version of this paper judged 175 of those mechanics (3 %) and left the rest lumped or out. Every system now has a block in `reports/Book of Dragons and FAUNA Engine systems.md` with what it is, what Nublar has for the same job, a verdict on merit, the ruling in the way (kept apart from the verdict) and typed proposals.

| Area | Mechanics | Systems | Theirs better | Gap | Same | Nublar better | No dinosaur use |
|---|---:|---:|---:|---:|---:|---:|---:|
| M: mind and behaviour | 525 | 135 | 20 | 22 | 21 | 70 | 2 |
| B: body, movement, riding, animation, rendering | 774 | 186 | 50 | 47 | 25 | 50 | 14 |
| G: genetics, taming, combat, items, world, data | 3,793 | 175 | 46 | 22 | 19 | 71 | 17 |
| **All** | **5,092** | **496** | **116** | **91** | **65** | **191** | **33** |

Area G counts each data file and tag as a mechanic, which is why it is large.

What comes out of the 496 systems:

| Item type | Count | Where it goes |
|---|---:|---|
| Already in the plan | 210 | Cited in its block; no new work |
| Improve (adds to a planned feature, changes no decided rule) | 94 | Section 3.3 |
| Decision | 55 | Answered rows of 3.1 where they match; the rest merged into 3.2 |
| Later (a later package) | 112 | Section 3.5 |
| Needs art that does not exist | 31 | Systems file, section 6 |
| Not for Nublar, with the reason in game terms | 139 | Section 3.6 |

102 systems rated Theirs better or Gap were absent from the first version; the systems file lists them in its index (column "In the paper before the ledger" = nothing).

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

Review state: three Codex runs (Astra, xhigh) built the ledger and the systems from the notes and the mod source, and found 84 wrong claims in the notes. Claude read every verdict line. The system blocks have had no second review. Nobody ran the mods.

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
| P27 | **Yes.** Fear also applies to non-player attackers. A row is made only when the animal is hurt by another animal or a hostile mob, or sees one hurt a mate or its young. It is keyed by the attacker's pack or herd, else its species; at most 8 rows per animal. A flee species flees that pack sooner (1.0 to 1.5 times the distance), and a predator first seen inside 6 blocks startles it. A row that drops out leaves wariness of that species, capped at 20. Prey that survived an ambush is harder to ambush again; one config factor scales the effect. Open: whether a standing species plays its warning display at a remembered attacker (until answered it only faces it). | Adds to the prey, flee and alarm rules (D63, D438, D521). Changes D60 and the 12-block stalker line of F2.5: a seen, waiting ambusher or stalker of a remembered pack counts as a threat inside 12 blocks times the fear factor | F2.5, F2.6 | D1 |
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
| P22 | **All terms; light replaces the night factor.** Sight score = 1 − distance ÷ sight range − angle penalty − up to 0.3 for a small target − 0.35 in water − 0.8 × (1 − light ÷ 15) at the player's position. Notice chance = activity level (D162) × score. The light term replaces the fixed night range factor: an animal with the Nocturnal gene ignores it, a cathemeral animal (the three carnivores) takes half of it, a day animal all of it. The separate sneak range factor (× 0.8) is dropped; the 25 % sneak level and the small-target term stay. (`SightSense.java:12-59`, `SenseTuning.java:9-19`) | Fills the unset distance scale; replaces the night range factor (D262) and the sneak range factor. Keeps D112 (+ intelligence points) and hyper intelligence (+15 points), added once to the base chance. The Nocturnal exemption reads the gene, not the activity window; sleep windows (D49, D97) are unchanged | F2.6 | D10 |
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

### 3.2 Decisions from the full ledger (lead, 2026-12-08)

Each row merges the catalogue items in its last column. "To write" means the design is not written yet.

| N | Decision | Changes | Package | Design | Systems |
|---|---|---|---|---|---|
| N1 | **Yes.** An animal sees a player through fence blocks on a see-through list; it still cannot walk through them. | Adds to the sight rule (P22) | F2.6, F3.1 | To write (D10) | M18a |
| N2 | **Look and approach.** A hungry, calm animal turns its head to food a nearby player holds and walks up to be fed. | Adds to D287 | F2.6 | To write | M19a, M50a |
| N3 | **Yes.** One unexplained noise makes an awake animal glance toward it; two make it walk over (P11). | Adds to P11 | F2.6, F2.3 | To write (D10) | M24a |
| N4 | **Yes.** Herd members near a newcomer look at it once when it joins. Nothing is saved. | New | F2.5 | To write | M26a |
| N5 | **No.** Peaceful difficulty changes nothing; the target switches (D488) stay the only control. | None | | | M37a |
| N6 | **Up to 8 places, also witnessed harm.** An animal remembers up to 8 dangerous places, merged within 3 blocks, each for a day; a place where it saw a mate hurt counts. Routes cost more near them; a feeder and an exit stay reachable. | D61 (one place) | F2.4, F2.5 | To write | M48b, B57a |
| N7 | **Yes.** A fifth order, "roam free": the animal lives with its herd and keeps its owner. | D496 (four orders) | F2.6 | To write (D11) | M54a |
| N8 | **Trial for juveniles.** Each juvenile has one preferred companion it rests, walks and plays beside. | Adds to F2.5 herd data | F2.5 | To write | M58a |
| N9 | **Later, when art exists.** A ball for a lone juvenile is wanted; the ball model and sprite go on the art list as a need. | None now | F2.5 | | M65a, B182a, G64a |
| N10 | **Yes, and remember the bed.** At rest time an animal checks reachable spots once, prefers a covered one, and returns to it each night while it stays reachable. | Herd decision 28 (sleep where they stop) | F2.4, F2.5 | To write | M83a, G37a |
| N11 | **Yes.** A cornered animal in a closed pen first runs to the farthest point it can reach; only then does a failed escape count. | Adds to P9, D2 | F2.5, F2.6 | To write (D2) | M88a, B66a |
| N12 | **A calm look.** An empty-hand touch on a calm animal that knows the player makes it turn and look, at most once per 40 ticks. No trust. | New | F2.6 | To write | M101a, B82b, G25a |
| N13 | **Yes, with knockback now.** Each species has an adult mass, scaled with growth. A hit moves a light animal more than a heavy one. Carrying capacity and load slowing use it later. | New species value | F2.1, D532 | To write | B3a, B14a, G10a, G11a, G12a |
| N14 | **Yes, per species.** A swimming animal settles at a set waterline (start: half the body under water), tuned per species. | Adds to D382 | F2.1 | To write | B8b, G118a |
| N15 | **Trial.** A route pays a small toll each time it changes between land and water. | Adds to D384 | F2.1 | To write | B51c |
| N16 | **Yes.** A species file may point a named action at another existing clip of that species; a bad name fails the file. | Adds to F2.3 clip selection | F2.3 | To write | B110a |
| N17 | **Blink where layers exist; pupils later.** Awake animals near the player blink on rigs that have closed-eye layers. Moving pupils wait for a movable pupil. | New | F2.3 | To write | B141a, B142a |
| N18 | **With the tablet.** Group move orders are given from the tablet's animal list. | None now | Tablet | | G32a |
| N19 | **Yes, plan it now.** An owner can put a washable mark on an animal that does not touch its DNA and wears off. The mark overlay and applicator are new art. | New; art list need | F2.6 | To write | G65a |
| N20 | **Yes, per animal and per species.** The tablet holds private notes of up to 512 characters. | Adds to B1, B2 | Tablet | To write (D9) | B105a, G80a |
| N21 | **Keep.** Warning distance does not depend on approach direction or a held weapon. | None | | | M39b |
| N22 | **Same-species introduction.** Once per day a well-known keeper feeding two animals of one species lets the newcomer join that herd calmly. Never changes predator and prey. | Adds to herd joining (F2.5), D286 | F2.5, F2.6 | To write | M41a |
| N23 | **Faster near an adult or its owner.** A young animal's stress falls twice as fast for about a minute after it rejoins an adult of its herd, or its owner; never with a predator in sight. | Adds to D271 | F2.4, F2.5 | To write | M45a |
| N24 | **5-second lock.** For 100 ticks after hitting an animal, that player's care gives no trust. | Adds to P1a | F2.6 | To write (D1) | M94b |
| N25 | **Yes.** An AI animal may back up a few blocks at one third speed before it turns. | Adds to D346, D525 | F2.1 | To write | B22b |
| N26 | **Velociraptor and Gallimimus.** Both can jump a two-block rise of terrain or solid blocks, never a fence or wall block. | The one-block step rule (F2.1) for these two species | F2.1 | To write | B23b |
| N27 | **Yes.** An animal that flees or hunts across water swims up to 1.5 times faster, at the sprint stamina cost. | Adds to D383 | F2.1 | To write | B44a |
| N28 | **Yes.** Sleep debt slows stamina recovery, down to 30 % at full debt. | D525 (two lines only) | F2.4 | To write | B19c |
| N29 | **Yes, an agility gene.** A new editable, inherited gene scales turn rate inside a species range. | Adds a gene to F1.5 and F2.0 | F1.5, F2.0, F2.1 | To write | B16b |
| N30 | **Weight classes in one file.** A shared file defines weight classes (inertia, mass, waterline and the like); a species names its class and may override single values. | The per-species movement values of M0.B00 | M0.B00, F2.1 | To write | B1c, B20c |
| N31 | **With buildings and fences.** Whether a Velociraptor opens doors is decided there. | None now | F3.1 | | B52a |
| N32 | **Yes, and parents feed young.** An animal that gets no place at the food takes one piece and eats it nearby; a carnivore parent carries a piece to its young. | F2.4 (eat at the source) | F2.4, F2.5 | To write | B76a |
| N33 | **With riding.** Mount storage is decided there. | None now | D487 | | B79a |
| N34 | **Yes.** A player can stand on the back of a large animal while it stands still. | F2.1 hit parts (target only) | F2.1 | To write | B166a |
| N35 | **Yes.** Each body section gently pushes players and small animals aside, once per creature. | F2.1 collision (main box only) | F2.1 | To write | B167a |
| N36 | **Up to 24.** Arrows stay stuck where they hit, move with the body and drop off over time. | Adds to D7, D485 | F2.2 | To write | B169a |

Design questions answered the same day:
- **D1:** a standing species plays its warning display at an animal it remembers as an attacker, with no attack unless the fight rules start one.
- **D10:** the darkness penalty shrinks with the Nocturnal gene: +50 % halves it, +100 % removes it; a negative value adds nothing.
- **D13:** milk ends spit blindness like a wash (rest of twice the time blind); death clears the blindness and the rest period.

Set without a question (technical): food trust is given only for an item with positive nutrition for that species (G21a); a reload never changes a wounded animal's missing health (B13b). Breath reserve and surfacing for marine animals is decided with Mosasaurus (G121a).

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

The ledger adds 94 more improvements of the same kind (M 20, B 40, G 34). Each has its rule, package and cost in section 4 of the systems file. They have not been reviewed a second time, so each is checked against the plan before it goes in.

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

The ledger adds 112 items for later packages; the systems file lists them in section 5:

| Later package | Items |
|---|---:|
| Pteranodon and flight (R02e) | 39 |
| Riding (D487) | 23 |
| Prey handling (D532) | 14 |
| Tablet and tracking beacon | 13 |
| Mosasaurus and water (R02d) | 12 |
| Other | 11 |

### 3.6 Not taken

139 items are typed "Not for Nublar", and 33 systems have no dinosaur use. Each has its own reason in its block. The main groups:

| What | Why not, on merit | Ruling, kept apart | Systems |
|---|---|---|---|
| Score contest for the whole brain | The ladder guarantees that a parent guards and a juvenile flees | Full scoring was rejected before | M1, M12, M13 |
| Personality from the animal's ID | Not heritable, not editable; it would hide what a gene edit did | None | M9, G110 |
| Request ladder, bucking trial, bond levels | Taming is their whole game; in Nublar it would outweigh the lab loop | None | M91 to M93, M103, G18, G27, G29 |
| Graded obedience | A side system; D6 shows the order state | None | M53, G31 |
| Confinement fear and breaking out of a pen | A sound, powered paddock must hold | D536 | M89, M90, B67, G22 |
| Home territory, exile | Herd areas let a keeper rotate paddocks with no trespass fights | D165, D166. Judged to hold for herds; a territory for solitary carnivores stays a candidate for a later look | M81, M82, G116 |
| Wild adult spawning, roosts as homes, whistle storage | Wild adults skip the cloned-founder loop; a stored Tyrannosaurus breaks the park | None | G33, G34, G38, G39, M84 |
| Own animation runtime, GPU skinning and instancing | GeckoLib and ordinary materials work on both loaders | D69, D355. Worth re-opening only if the 100-skin test shows draw calls as the bottleneck (B147) | B108, B112, B116, B147, B148, G103 |
| Hit parts placed from a client's pose | The server must own hit locations | D403 | B168, G92 |
| Path search on worker threads | The herd budget bounds a mass departure better | The game-thread rule | B62, M126, G131 |
| Grabbing players, shoulder perching, stealing, fetch, owner rescue | Each judged by its dinosaur equivalent in its block; prey carrying is kept for D532 | None | B70 to B72, B80, M51, M61, M62, M67, G61 to G63, G107, G108, G140 |
| Breath weapons beyond the spit | No planned species has the organ; the spit keeps its mouth origin, range and cover checks (G42, G45) | None | G43, G52 to G57, B172 to B180 |

Rulings the catalogue says are worth re-opening, each in a narrow form: slat sight (M18), roam free (M54), one companion (M58), a play object (M65), a bounded bed search (M83), route search across land and water if a later species needs it (B50), carrying own food (B76), clip aliases (B110), instanced drawing (B147), group move (G32). All but B50 and B147 were put to the lead in 3.2.
