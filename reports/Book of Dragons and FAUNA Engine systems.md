# Book of Dragons and FAUNA Engine: every system, with a verdict

Date: 2026-12-08. This file is the complete catalogue behind `reports/Book of Dragons and FAUNA Engine for the plan.md`. It groups all 5,092 mechanics of the ledger into 496 systems. Every ledger row is in exactly one system; nothing is left out for being dragon content or for a ruling.

How it was made: three Codex runs (Astra, xhigh) built the ledger from research notes 01 to 07 and the mod source, then grouped it into systems and judged each one against Nublar's plan. Claude read every verdict line. The detailed blocks have not had a second review. Nobody ran the mods.

The ledger itself (one row per mechanic, with source lines) is in `research_notes/Book of Dragons and FAUNA Engine/`: `13a_ledger_mind.md`, `13b_ledger_body.md`, `13c_ledger_game.md`. System ids: **M** mind and behaviour, **B** body, movement, riding, animation and rendering, **G** genetics, taming, combat, items, world and data. Some systems appear in two areas because two research notes covered them (for example mass in B3 and G10, the float line in B8 and G118); the paper merges those into one decision.

How to read a verdict: it is judged on merit, as if no earlier ruling existed. **Theirs better**: their shipped system does the job better than Nublar's rule. **Gap**: Nublar has nothing for the job. **Same**, **Nublar better**: as named. **No dinosaur use**: the block says what was checked as the dinosaur equivalent. A ruling that stands in the way is named separately in each block, with a view on whether it still holds.

## 1. Tally

| Area | Ledger rows | Systems | Theirs better | Gap | Same | Nublar better | No dinosaur use |
|---|---:|---:|---:|---:|---:|---:|---:|
| M: Mind and behaviour | 525 | 135 | 20 | 22 | 21 | 70 | 2 |
| B: Body, movement, riding, animation and rendering | 774 | 186 | 50 | 47 | 25 | 50 | 14 |
| G: Genetics, taming, combat, items, world and data | 3,793 | 175 | 46 | 22 | 19 | 71 | 17 |
| **All** | **5,092** | **496** | **116** | **91** | **65** | **191** | **33** |

| Area | Already in the plan | Improve | Decision | Later | Needs art | Not for Nublar |
|---|---:|---:|---:|---:|---:|---:|
| M | 79 | 20 | 17 | 8 | 5 | 50 |
| B | 70 | 40 | 26 | 60 | 19 | 38 |
| G | 61 | 34 | 12 | 44 | 7 | 51 |
| **All** | **210** | **94** | **55** | **112** | **31** | **139** |

Item types: **Already in the plan** (cited, no new work), **Improve** (adds to a planned feature, changes no decided rule), **Decision** (the lead decides), **Later** (carried to a later package), **Needs art** (waits for a model, clip or sound that does not exist), **Not for Nublar** (with the reason in game terms).

## 2. Index of systems

| ID | System | Rows | Verdict | In the paper before the ledger | Items |
|---|---|---:|---|---|---|
| M1 | Brain phases and action lifecycle | 5 | Nublar better | §2 verdict “Does a fixed order decide between activities that can both run (a threatened animal flees before it eats)?” · design D1 · I8 · d | Already in the plan a |
| M2 | Elapsed animal time | 2 | Nublar better | §2 verdict “Optimization. Is work spread over ticks and by distance?” · design D8 · design D3. | Already in the plan a |
| M3 | Staggered thinking and distance tiers | 2 | Same | P20 · I5 · design D8 · §2 verdict “Optimization. Is work spread over ticks and by distance?”. | Already in the plan a |
| M4 | Collapsed animals | 1 | Same | P18 · design D12. | Already in the plan a |
| M5 | Stimulus inboxes | 1 | Theirs better | design D1 · design D10. | Improve a |
| M6 | Species repertoires and optional brain faculties | 10 | Nublar better | §2 verdict “Entity code. Can a pack add a new creature with species data alone?” · §2 verdict “Data. Can a pack tune AI curves and animation | Not for Nublar a |
| M7 | Species profile files and authoring examples | 3 | Nublar better | §2 verdict “What happens to a bad species file?” · §2 verdict “Entity code. Can a pack add a new creature with species data alone?” · §2 ver | Already in the plan a; Improve b |
| M8 | Gene-scaled behaviour values | 3 | Same | I3 · P21 · P24 · P25 · P26 · design D5. | Already in the plan a |
| M9 | Individual temperament | 6 | Nublar better | P21 · P24 · P25 · P26 · design D4 · design D5 · §2 verdict “Individuality. Can inherited, editable genes change temper or rank?” · §3.5 “Per | Already in the plan a; Not for Nublar b |
| M10 | Activity names and diagnostic IDs | 2 | Theirs better | nothing. | Improve a |
| M11 | Replicating visible mind state | 1 | Same | P13 · design D6. | Already in the plan a |
| M12 | Activity bidding and preemption | 4 | Nublar better | §2 verdict “Behaviour choice. Do an animal's traits change which activity wins?” · §2 verdict “Does a fixed order decide between activities  | Not for Nublar a |
| M13 | Need-to-urgency curves | 5 | Nublar better | §2 verdict “Behaviour choice. Do an animal's traits change which activity wins?” · I3 · design D5. | Not for Nublar a |
| M14 | Keeping and releasing a target | 2 | Same | I2 · design D3. | Already in the plan a |
| M15 | Visual detection | 9 | Nublar better | P2 · P3 · P15 · P22 · P26 · design D1 · design D10 · §2 verdict “Senses. Is sight fully specified?”. | Already in the plan a; Improve b |
| M16 | Blind spot immediately ahead of the snout | 1 | Same | P15 · design D10. | Already in the plan a |
| M17 | Sight-ray clearance and chunk bounds | 1 | Theirs better | P22 · design D10 · §2 verdict “Senses. Is sight fully specified?”. | Improve a |
| M18 | Seeing through enclosure slats | 1 | Theirs better | nothing. | Decision a |
| M19 | Food and hand-offer perception | 5 | Theirs better | P6 · design D6 · P1b · design D1. | Decision a |
| M20 | Event hearing | 7 | Nublar better | P14 · P23 · design D10 · §2 verdict “Is hearing fully specified?”. | Already in the plan a |
| M21 | Filtering ordinary herd sounds | 1 | Nublar better | P11 · P14 · P23 · design D10. | Already in the plan a |
| M22 | Calls and directed challenges | 4 | Nublar better | P14 · P23 · design D10. | Already in the plan a; Not for Nublar b |
| M23 | Walking out to investigate repeated noises | 5 | Nublar better | P11 · P13 · design D6 · design D10. | Already in the plan a |
| M24 | Orienting to one sound | 1 | Gap | nothing. | Decision a |
| M25 | Direct contact and injury attribution | 4 | Same | P1 · P1a · P27 · design D1 · P2. | Already in the plan a |
| M26 | Inspecting an unfamiliar individual | 2 | Gap | nothing. | Decision a |
| M27 | Olfaction and scent trails | 1 | Same | §2 verdict “Is there scent?” · P10 · design D3. | Not for Nublar a |
| M28 | Species and clade relations | 11 | Nublar better | P27 · design D1 · §3.5 “Reaction multiplier for other mods' creatures” · §2 verdict “Hunting. Do pack members coordinate?”. | Already in the plan a; Not for Nublar b |
| M29 | Maintaining an individual position estimate | 3 | Same | P10 · design D3 · §2 verdict “Does an animal know other animals as individuals, with a graded relation?”. | Already in the plan a |
| M30 | Predicting and searching for lost prey | 3 | Nublar better | P10 · design D3. | Already in the plan a |
| M31 | Memory of an individual keeper | 11 | Nublar better | P1 · P1a · P1b · P4 · P27 · C2 · C4 · I8 · design D1 · §2 verdict “Memory. Can harm leave fear of one player after the alarm ends?”. | Already in the plan a |
| M32 | Loading older keeper records | 1 | Theirs better | nothing. | Improve a |
| M33 | Working memory and archive | 4 | Nublar better | P1 · P4 · P27 · I8 · C4 · design D1 · §2 verdict “Does an animal know other animals as individuals, with a graded relation?”. | Already in the plan a; Not for Nublar b |
| M34 | Expiring and evicting live contacts | 3 | Nublar better | P1 · P27 · I8 · C2 · C4 · design D1 · §2 verdict “Performance. Can one dense group still cost work that grows with the square of its size?”  | Already in the plan a |
| M35 | Learning about an unfamiliar kind | 3 | Nublar better | P4 · P27 · design D1. | Already in the plan a |
| M36 | Tolerance bands for familiar individuals | 3 | Nublar better | P1b · design D1 · §2 verdict “Does an animal know other animals as individuals, with a graded relation?”. | Already in the plan a; Not for Nublar b |
| M37 | Peaceful difficulty and player aggression | 1 | Gap | nothing. | Decision a |
| M38 | Owner’s relationship page | 4 | Theirs better | B1 · B2 · design D9 · §3.5 “Relationship history page for an owned animal”. | Later a; Needs art b |
| M39 | Reading a keeper’s approach | 8 | Nublar better | P1b · P22 · design D1 · design D10. | Already in the plan a; Decision b |
| M40 | Personal space and shooing | 7 | Nublar better | P1b · design D1. | Already in the plan a; Not for Nublar b |
| M41 | Reassurance and introductions | 6 | Gap | nothing. | Decision a |
| M42 | Alarm and anger over time | 6 | Nublar better | P1 · P27 · design D1 · §2 verdict “Memory. Can harm leave fear of one player after the alarm ends?” · P8 · P1b · design D2. | Already in the plan a; Not for Nublar b |
| M43 | Surprise and startle | 3 | Nublar better | P3 · P27 · design D1. | Already in the plan a |
| M44 | Herd panic and shared escape heading | 4 | Nublar better | P8 · design D2 · §2 verdict “Emergent AI. Does a herd's flight pull each member along?”. | Already in the plan a |
| M45 | Courage in company | 4 | Gap | nothing. | Decision a |
| M46 | Fighting back after injury | 5 | Nublar better | P1a · P9 · P27 · design D1 · design D2 · I1 · P1. | Already in the plan a |
| M47 | Witnesses to harm | 5 | Nublar better | P2 · P27 · design D1 · §3.5 “A standing herd attacking a player together after a witnessed hit” · §2 verdict “Witnessed events. Does a bysta | Already in the plan a |
| M48 | Remembering injuries and other danger sites | 4 | Same | §2 verdict “Does an animal remember places after an encounter?” · design D1. | Already in the plan a; Decision b |
| M49 | Routing around remembered danger | 1 | Same | §2 verdict “Does an animal remember places after an encounter?” · design D1. | Already in the plan a |
| M50 | Begging for food | 4 | Gap | P6 · P13 · design D6. | Decision a |
| M51 | Fetching a gift | 3 | Gap | §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”. | Not for Nublar a |
| M52 | Riding and bucking | 4 | Nublar better | L1 · §2 verdict “Taming. Does winning trust go through stages with species requests?” · §3.5 “Request ladder, bucking minigame, bond levels” | Later a; Not for Nublar b |
| M53 | Order compliance and urgent interruptions | 12 | Nublar better | P13 · P17 · design D6 · design D11 · §2 verdict “Does an order pass or fail against the animal's current compliance?” · §3.5 “Graded obedien | Already in the plan a |
| M54 | Free roaming while keeping ownership | 1 | Gap | nothing. | Decision a |
| M55 | Exploration and wandering | 6 | Nublar better | §2 verdict “Social life. Does a ranked leader take the herd on journeys?”. | Already in the plan a; Not for Nublar b |
| M56 | Scavenging dropped food | 8 | Theirs better | I2 · design D3 · P6 · design D6. | Already in the plan a; Improve b |
| M57 | A body blocking food | 3 | Nublar better | nothing. | Already in the plan a; Not for Nublar b |
| M58 | Preferred companions | 7 | Gap | §2 verdict “Does an animal know other animals as individuals, with a graded relation?” · §2 verdict “Social life. Does a ranked leader take  | Decision a |
| M59 | Chest memory and loafing | 4 | Gap | nothing. | Not for Nublar a |
| M60 | Pack cohesion and rejoining | 2 | Nublar better | §2 verdict “Social life. Does a ranked leader take the herd on journeys?”. | Already in the plan a |
| M61 | Shoulder perching | 4 | No dinosaur use | §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”. | Not for Nublar a |
| M62 | Stealing food from a hand | 3 | Gap | §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”. | Not for Nublar a |
| M63 | Juvenile play and tag | 10 | Same | I7 · §2 verdict “Does the young animals' tag game say when roles swap and when the next catch counts?”. | Already in the plan a |
| M64 | Shared pair sessions and expiry | 2 | Theirs better | nothing. | Improve a |
| M65 | Enrichment toys | 1 | Gap | nothing. | Decision a; Needs art b |
| M66 | Hunting and choosing prey | 8 | Nublar better | I2 · P7 · P10 · design D3 · design D4 · §2 verdict “Hunting. Do pack members coordinate?” · §2 verdict “Does a lone hunter's approach vary b | Already in the plan a |
| M67 | Catching a falling keeper | 4 | No dinosaur use | §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”. | Not for Nublar a |
| M68 | Sleep pressure and daily timing | 9 | Nublar better | P21 · design D5 · §2 verdict “Needs. Do needs include thirst and a stress meter?”. | Already in the plan a; Improve b |
| M69 | Nutrition-dependent recovery | 1 | Nublar better | §2 verdict “Needs. Do needs include thirst and a stress meter?”. | Already in the plan a; Not for Nublar b |
| M70 | Turning a meal into health | 1 | Nublar better | nothing. | Not for Nublar a |
| M71 | Meal-healing particles | 1 | Nublar better | nothing. | Not for Nublar a |
| M72 | Rank contests and surrender | 13 | Nublar better | §2 verdict “Social life. Does a ranked leader take the herd on journeys?”. | Already in the plan a; Improve b |
| M73 | Sparring with a keeper | 4 | Gap | §3.5 “Request ladder, bucking minigame, bond levels”. | Not for Nublar a |
| M74 | Keeper tag | 2 | Gap | §3.5 “Request ladder, bucking minigame, bond levels”. | Not for Nublar a |
| M75 | Route failure and recovery | 5 | Nublar better | I1 · P9 · design D2 · §2 verdict “Is there a per-herd cap on new fallback paths each tick?”. | Already in the plan a |
| M76 | Warning displays | 3 | Nublar better | P1b · P24 · P27 · design D1 · design D5. | Already in the plan a |
| M77 | Hunger and movement costs | 7 | Nublar better | §2 verdict “Needs. Do needs include thirst and a stress meter?” · P21 · design D5. | Already in the plan a; Not for Nublar b |
| M78 | Carcass yield and satiation | 2 | Nublar better | nothing. | Already in the plan a |
| M79 | Household relations and pecking order | 6 | Gap | §2 verdict “Does an animal know other animals as individuals, with a graded relation?”. | Not for Nublar a |
| M80 | Play directed at living prey | 1 | Nublar better | nothing. | Not for Nublar a |
| M81 | Home territory | 3 | Nublar better | §3.5 “Home territory, exile, turf wars”. | Not for Nublar a |
| M82 | Exile after a contest | 2 | Nublar better | §3.5 “Home territory, exile, turf wars”. | Not for Nublar a |
| M83 | Finding and remembering a bed | 7 | Theirs better | nothing. | Decision a |
| M84 | Roost as a home | 1 | Nublar better | §3.5 “Wild adult spawning, roosts as homes, whistle storage” · §2 verdict “Nesting. Do animals build nests and lay eggs?”. | Not for Nublar a |
| M85 | Resting near the herd | 1 | Nublar better | §3.5 “A second sleep-spacing rule”. | Already in the plan a |
| M86 | Cornered fight or flight | 1 | Nublar better | P9 · I1 · design D2. | Already in the plan a |
| M87 | Measuring an enclosure | 8 | Nublar better | I1 · design D2 · §3.5 “Confinement fear and breaking out of a pen”. | Already in the plan a; Improve b |
| M88 | Finding space to escape inside a pen | 1 | Theirs better | design D2. | Decision a |
| M89 | Confinement distress, blame and release | 4 | Nublar better | §3.5 “Confinement fear and breaking out of a pen”. | Not for Nublar a |
| M90 | Breaking a paddock boundary | 1 | Nublar better | §3.5 “Confinement fear and breaking out of a pen” · design D2. | Already in the plan a; Not for Nublar b |
| M91 | Taming stages and ownership completion | 6 | Nublar better | P6 · P13 · design D6 · §2 verdict “Taming. Does winning trust go through stages with species requests?” · §3.5 “Request ladder, bucking mini | Already in the plan a; Not for Nublar b |
| M92 | Choosing and expiring species requests | 7 | Nublar better | §3.5 “Request ladder, bucking minigame, bond levels” · §2 verdict “Taming. Does winning trust go through stages with species requests?”. | Not for Nublar a |
| M93 | Telling a keeper what an animal wants | 3 | Nublar better | P13 · design D6 · §2 verdict “Readable behaviour. Can a player see what a wild animal wants, or why to wait?”. | Already in the plan a |
| M94 | Credit for repeated care | 10 | Nublar better | P1a · P6 · design D1 · design D6 · §2 verdict “Taming. Does winning trust go through stages with species requests?”. | Already in the plan a; Decision b |
| M95 | Respecting a warning | 2 | Nublar better | P1b · design D1 · §3.5 “Request ladder, bucking minigame, bond levels”. | Already in the plan a; Not for Nublar b |
| M96 | Hand feeding and favourite foods | 2 | Same | P6 · design D6 · §2 verdict “Taming. Does winning trust go through stages with species requests?”. | Already in the plan a |
| M97 | Recognizing a food or prey provider | 5 | Nublar better | P6 · design D6. | Already in the plan a; Not for Nublar b |
| M98 | Giving a trinket | 1 | Gap | §3.5 “Request ladder, bucking minigame, bond levels”. | Not for Nublar a |
| M99 | Quiet time, rest and walks with a keeper | 4 | Nublar better | §2 verdict “Taming. Does winning trust go through stages with species requests?” · §3.5 “Request ladder, bucking minigame, bond levels”. | Already in the plan a; Not for Nublar b |
| M100 | First physical contact | 1 | Gap | §3.5 “Request ladder, bucking minigame, bond levels”. | Not for Nublar a |
| M101 | Petting familiar animals | 2 | Gap | §3.5 “Request ladder, bucking minigame, bond levels”. | Decision a |
| M102 | Recognizing help in a fight or hunt | 3 | Nublar better | §3.5 “Trust credit for a player seen defending a mate” · P2 · design D1. | Not for Nublar a |
| M103 | Bond levels and unlocks | 2 | Nublar better | §3.5 “Request ladder, bucking minigame, bond levels” · §2 verdict “Taming. Does winning trust go through stages with species requests?”. | Not for Nublar a |
| M104 | Stay, follow and movement orders | 10 | Nublar better | P13 · P17 · design D6 · design D11 · §2 verdict “Does an order pass or fail against the animal's current compliance?”. | Already in the plan a; Improve b |
| M105 | Directing a tame in combat | 4 | Nublar better | P13 · design D6 · §2 verdict “Does an order pass or fail against the animal's current compliance?”. | Already in the plan a; Not for Nublar b |
| M106 | Rider-selected target lock | 1 | Gap | nothing. | Later a |
| M107 | Mounted automatic defence | 1 | Gap | nothing. | Not for Nublar a |
| M108 | Weapon selection and attack commitment | 6 | Nublar better | P5 · P7 · design D4 · design D7. | Already in the plan a; Not for Nublar b |
| M109 | Breaking off a fight | 5 | Nublar better | P9 · P21 · design D2 · design D5. | Already in the plan a |
| M110 | Movement-style selection | 10 | Nublar better | P7 · design D4 · §2 verdict “Does a lone hunter's approach vary by individual?”. | Already in the plan a; Not for Nublar b |
| M111 | Closing to body-sized striking distance | 2 | Same | P7 · design D4 · §2 verdict “Movement. Does a walking animal check that its body fits the next space?”. | Improve a |
| M112 | Ground circling | 1 | Same | P7 · design D4. | Already in the plan a |
| M113 | Rear flanking | 1 | Same | P7 · design D4. | Already in the plan a |
| M114 | Retreat footwork | 4 | Nublar better | P9 · P21 · design D2 · design D5. | Already in the plan a |
| M115 | Hiding, creeping and holding position | 5 | Theirs better | P7 · design D4 · §2 verdict “Does a lone hunter's approach vary by individual?”. | Already in the plan a; Improve b; Needs art c |
| M116 | Air combat footwork | 8 | Gap | L2 · §2 verdict “Do any species fly?”. | Later a; Not for Nublar b |
| M117 | Choosing ground travel or flight | 3 | Theirs better | L2 · §2 verdict “Do any species fly?”. | Later a |
| M118 | Water entry and exit thresholds | 1 | Nublar better | I6 · §2 verdict “Can a species travel under water?”. | Already in the plan a; Later b |
| M119 | Local steering and directional danger | 4 | Same | §2 verdict “Movement. Does a walking animal check that its body fits the next space?” · §2 verdict “Performance. Can one dense group still c | Already in the plan a |
| M120 | Body-sized obstacle and cliff probes | 1 | Same | §2 verdict “Movement. Does a walking animal check that its body fits the next space?”. | Already in the plan a |
| M121 | Flocking and neighbour weighting | 4 | Nublar better | §2 verdict “Social life. Does a ranked leader take the herd on journeys?” · §2 verdict “Performance. Can one dense group still cost work tha | Already in the plan a; Improve b |
| M122 | Pace, turning and stopping | 4 | Nublar better | nothing. | Already in the plan a |
| M123 | Cruise altitude and smooth flight routes | 8 | Theirs better | L2 · §2 verdict “Do any species fly?”. | Later a; Needs art b |
| M124 | Landing approaches | 2 | Theirs better | L2 · §2 verdict “Do any species fly?”. | Later a; Needs art b |
| M125 | Route search across movement modes | 5 | Nublar better | §2 verdict “Pathfinding. Does one route search cover ground, air and water?” · §2 verdict “Movement. Does a walking animal check that its bo | Already in the plan a; Not for Nublar b |
| M126 | Path solver scheduling | 2 | Nublar better | §2 verdict “Is there a per-herd cap on new fallback paths each tick?” · §3.5 “Path search on worker threads”. | Already in the plan a |
| M127 | Path queue diagnostics | 2 | Theirs better | §2 verdict “Is there a per-herd cap on new fallback paths each tick?”. | Improve a |
| M128 | Replanning around gates and blocks | 3 | Theirs better | nothing. | Improve a; Not for Nublar b |
| M129 | Head gaze and social attention | 3 | Same | nothing. | Already in the plan a |
| M130 | Expression and one-shot animation signals | 4 | Same | §2 verdict “Animation. Are masked layers and blends from the current pose specified?” · C5 · design D6 · P13. | Already in the plan a |
| M131 | Debug pose preview and pause | 2 | Theirs better | nothing. | Improve a; Not for Nublar b |
| M132 | Debug taming shortcut | 1 | Gap | nothing. | Not for Nublar a |
| M133 | Mind diagnostics and event history | 6 | Theirs better | I4 · P13 · design D6. | Already in the plan a; Improve b |
| M134 | Per-phase performance counters | 1 | Same | nothing. | Already in the plan a |
| M135 | Route inspection and repeatable paths | 4 | Theirs better | nothing. | Already in the plan a; Improve b |
| B1 | Shared physics coefficients, validation and distribution | 4 | Nublar better | verdict rows: Data · What happens to a bad species file? | Already in the plan a; Improve b; Decision c |
| B2 | Species variants and safe profile fallback | 2 | Theirs better | verdict row: What happens to a bad species file? | Already in the plan a; Improve b |
| B3 | Weight classes and reference mass | 2 | Gap | verdict row: Stats (weight as a stat input) · L3 (mass limit only). | Decision a |
| B4 | Gravity in unpowered flight | 1 | Gap | nothing. | Later a |
| B5 | Heading and velocity inertia | 1 | Nublar better | nothing. | Already in the plan a |
| B6 | Maximum health and defensive attributes | 4 | Nublar better | verdict row: Stats · I3 · design D5. | Already in the plan a; Not for Nublar b |
| B7 | Weight-scaled travel speed | 1 | Nublar better | nothing. | Not for Nublar a |
| B8 | Float line and buoyancy | 4 | Theirs better | nothing. | Already in the plan a; Decision b |
| B9 | Carrying capacity and target mass | 6 | Theirs better | L3. | Later a |
| B10 | Encumbrance during travel | 10 | Gap | nothing. | Later a |
| B11 | Physical wind, drift and energy | 8 | Gap | nothing. | Later a |
| B12 | Species flight forms | 9 | Gap | nothing. | Later a |
| B13 | Deriving individual statistics from inherited aptitudes | 7 | Nublar better | verdict rows: Stats · Data · I3 · I8 · P25 · P26 · designs D4, D5, D10. | Already in the plan a; Decision b |
| B14 | Mass-based knockback resistance | 1 | Gap | nothing. | Decision a |
| B15 | Constitution, healing and metabolism | 2 | Nublar better | verdict row: Stats (stat source only). | Not for Nublar a |
| B16 | Speed, acceleration and turning by aptitude | 6 | Nublar better | verdict row: Stats · I3 · design D5. | Already in the plan a; Decision b |
| B17 | Species melee damage | 1 | Nublar better | verdict row: Stats · design D5. | Already in the plan a |
| B18 | Inherited breath potency and fuel efficiency | 2 | Nublar better | 3.5 Not taken: breath weapons · P12 · design D13. | Not for Nublar a |
| B19 | Stamina, regeneration and persistence | 7 | Nublar better | verdict row: Needs · P21 · design D5. | Already in the plan a; Improve b; Decision c |
| B20 | Movement capabilities, transitions and persistence | 9 | Theirs better | verdict rows: Movement · Entity code · I6. | Already in the plan a; Improve b; Decision c |
| B21 | Hand-off between pilot and AI | 3 | Gap | nothing. | Later a |
| B22 | Walking, coasting, braking and turning | 10 | Nublar better | verdict row: Movement. | Already in the plan a; Decision b |
| B23 | Ground support, steps, drops and hops | 6 | Theirs better | verdict row: Movement. | Improve a; Decision b |
| B24 | Seeking rest, settling and waking | 5 | Nublar better | verdict row: Needs. | Improve a |
| B25 | Ridden manoeuvre expenditure | 4 | No dinosaur use | nothing. | Not for Nublar a |
| B26 | Action-specific attack expenditure | 3 | Nublar better | 3.5 Not taken: breath weapons. | Not for Nublar a |
| B27 | Paralysis and input suppression | 1 | Gap | nothing. | Not for Nublar a |
| B28 | Wounded body sections disable abilities | 2 | Same | P5 · design D7 · verdict row: Can damage to one body section disable one ability, apart from health? | Already in the plan a |
| B29 | Protecting a tamed animal from a lethal attack | 2 | Nublar better | P18 · design D12. | Already in the plan a |
| B30 | Takeoff and fall recovery | 5 | Theirs better | L2 · verdict row: Do any species fly? | Later a |
| B31 | Terrain cruise, glide approach and landing flare | 5 | Theirs better | L2 · verdict row: Do any species fly? | Later a |
| B32 | Powered flight, cruise and glide energy | 10 | Theirs better | nothing. | Later a |
| B33 | Autonomous aerial steering and motion signals | 10 | Theirs better | L2 · verdict row: Do any species fly? | Later a |
| B34 | Predictive aerial obstacle braking | 1 | Gap | nothing. | Later a |
| B35 | Pilot pitch, bank, stall and ballistic wing folding | 11 | No dinosaur use | nothing. | Not for Nublar a |
| B36 | Recovering after hitting an aviary wall | 4 | Gap | nothing. | Later a |
| B37 | Double-tap aerial dodge | 2 | No dinosaur use | nothing. | Not for Nublar a |
| B38 | Terrain-generated ridge lift | 1 | Gap | nothing. | Later a |
| B39 | Visible wind on the body and wings | 4 | Gap | nothing. | Later a |
| B40 | Wind compatibility and player controls | 2 | Gap | nothing. | Not for Nublar a |
| B41 | Wading, entering water and returning to land | 5 | Same | I6 · I8 (safe pre-load config) · verdict row: Can a species travel under water? | Already in the plan a; Improve b |
| B42 | Settling a slow wet flyer | 2 | Gap | nothing. | Later a |
| B43 | Skimming and plunging from flight | 2 | Gap | nothing. | Later a; Needs art b |
| B44 | Swimming propulsion, turns and body banking | 6 | Theirs better | verdict row: Can a species travel under water? | Decision a; Later b |
| B45 | Ducking, diving and surfacing for air | 4 | Theirs better | verdict row: Can a species travel under water? | Later a |
| B46 | Breaching at the water surface | 3 | Same | nothing. | Later a; Needs art b |
| B47 | Finding and climbing a bank | 2 | Same | verdict row: Can a species travel under water? · I6. | Already in the plan a |
| B48 | Stranded aquatic animal | 2 | Gap | nothing. | Later a |
| B49 | Wall climbing and ceiling traversal | 9 | No dinosaur use | nothing. | Not for Nublar a |
| B50 | Searching across land, air and water in one route | 6 | Theirs better | verdict row: Pathfinding · 3.5 Not taken: Path search on worker threads. | Later a |
| B51 | Species route costs, hazards and medium tolls | 12 | Theirs better | verdict row: Pathfinding. | Already in the plan a; Improve b; Decision c |
| B52 | Doors and narrow openings | 3 | Gap | nothing. | Decision a |
| B53 | Body fit at path start, goal and intervening cells | 4 | Same | verdict row: Movement. | Already in the plan a; Improve b |
| B54 | Surface-swimmer path lattice | 1 | Theirs better | verdict rows: Movement · Pathfinding · Can a species travel under water? | Already in the plan a |
| B55 | Volumetric diver paths | 1 | Theirs better | verdict row: Pathfinding (one search spans water) · verdict row: Can a species travel under water? | Later a |
| B56 | Air corridors, launch and landing edges | 7 | Theirs better | verdict row: Pathfinding · L2. | Later a |
| B57 | Remembered dangerous places and route avoidance | 2 | Theirs better | verdict row: Does an animal remember places after an encounter? · design D1. | Decision a |
| B58 | Choosing a lone hunter's ground approach | 12 | Nublar better | P7 · P26 · design D4 · verdict row: Does a lone hunter's approach vary by individual? | Already in the plan a; Improve b |
| B59 | Hearing, sound travel and event classification | 6 | Nublar better | P11 · P14 · P23 · I4 · design D10 · verdict row: Is hearing fully specified? | Already in the plan a; Not for Nublar b |
| B60 | Aerial hunting approaches | 4 | Gap | nothing. | Later a |
| B61 | Reusing routes and invalidating them after edits | 2 | Theirs better | nothing. | Improve a |
| B62 | Path workers, cancellation and stale results | 5 | Nublar better | 3.5 Not taken: Path search on worker threads · verdict row: Is there a per-herd cap on new fallback paths each tick? | Improve a |
| B63 | Search limits, partial paths and closed-goal diagnosis | 6 | Theirs better | verdict row: Pathfinding · I1 · design D2 (failed flee routes only). | Already in the plan a; Improve b |
| B64 | Stuck detection and escape retries | 6 | Nublar better | I1 · P9 · design D2 · verdict row: Is there a per-herd cap on new fallback paths each tick? | Already in the plan a; Improve b |
| B65 | Scheduling herd steering and navigation | 2 | Nublar better | P8 · P20 · I5 · design D2 · design D8 · verdict rows: Optimization · Pathfinding. | Already in the plan a |
| B66 | Measuring confinement and choosing a refuge | 4 | Nublar better | 3.5 Not taken: Confinement fear and breaking out of a pen · I1 · design D2. | Decision a |
| B67 | Pen fear and deliberate wall breaking | 4 | Nublar better | 3.5 Not taken: Confinement fear and breaking out of a pen. | Not for Nublar a |
| B68 | Grasp reach and catch selection | 13 | Theirs better | L3. | Later a; Needs art b |
| B69 | Grip ownership, save and release on invalidation | 4 | Gap | nothing. | Later a |
| B70 | Grabbing players and escaping a hold | 6 | Nublar better | 3.5 Not taken: grabbing players · 3.5 Not taken: bucking minigame. | Not for Nublar a |
| B71 | Rescuing a falling owner | 4 | No dinosaur use | 3.5 Not taken: owner rescue. | Not for Nublar a |
| B72 | Grabbing movable structures | 4 | No dinosaur use | nothing. | Not for Nublar a |
| B73 | Physical suspension of a carried body | 4 | Gap | nothing. | Later a |
| B74 | Throwing prey and setting it down | 3 | Theirs better | L3 (prey-handling candidate · the throw impulse is unspecified). | Later a; Needs art b |
| B75 | Rendering the grip, held pose and digits | 10 | Gap | nothing. | Later a; Needs art b |
| B76 | Holding and stashing items in the mouth | 2 | Gap | 3.5 Not taken: Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players. | Decision a |
| B77 | Saddling, boarding, seats and safe dismount | 11 | Theirs better | L1 · verdict row: Server authority. | Later a; Needs art b |
| B78 | Wild boarding and bucking | 5 | Nublar better | 3.5 Not taken: Request ladder, bucking minigame, bond levels. | Not for Nublar a |
| B79 | Mounted storage and inventory access | 2 | Gap | verdict row: Server authority. | Decision a; Needs art b |
| B80 | Shoulder perching | 7 | Gap | 3.5 Not taken: shoulder perching. | Not for Nublar a |
| B81 | Settling a body on safe support | 1 | Theirs better | nothing. | Already in the plan a; Improve b |
| B82 | On-foot animal touch and response | 9 | Nublar better | P13 · design D6 · verdict row: Readable behaviour. | Already in the plan a; Decision b |
| B83 | Mounted controls and binding-aware instructions | 8 | Theirs better | L1 (ground riding). | Later a |
| B84 | Free look while mounted | 1 | Theirs better | nothing. | Later a |
| B85 | Target lock, reticle and aim validation | 8 | Gap | nothing. | Not for Nublar a |
| B86 | Development flight readout | 1 | Gap | nothing. | Later a |
| B87 | Stance cycling and command wheel | 2 | Nublar better | P17 · design D11 · 3.5 Not taken: Graded obedience. | Not for Nublar a |
| B88 | Flight charging whistle | 2 | No dinosaur use | 3.5 Not taken: breath weapons (charged attack context only). | Not for Nublar a |
| B89 | Seat camera, perspective and wall clearance | 9 | Theirs better | L1 · verdict row: Camera. | Later a |
| B90 | Mounted follow springs and comfort | 7 | Theirs better | L1 · verdict row: Camera. | Later a |
| B91 | Mounted field of view | 2 | Theirs better | L1 (comfort switches only). | Later a |
| B92 | Aerial buffet and camera rattle | 2 | No dinosaur use | L1 (comfort only). | Not for Nublar a |
| B93 | Rider speed-line overlay | 2 | Gap | nothing. | Not for Nublar a |
| B94 | On-foot roar shake | 1 | Same | verdict row: Does a nearby roar shake the camera of a player on foot? | Already in the plan a |
| B95 | Live rider pose authoring | 2 | Gap | nothing. | Later a |
| B96 | Animal portraits and inventory previews | 2 | Theirs better | B1 · B2 · design D9 · L5. | Later a |
| B97 | Passenger pose, head limits and handholds | 10 | Theirs better | L1. | Later a; Needs art b |
| B98 | Passenger inertial response | 8 | Theirs better | L1 (lean reference only). | Later a |
| B99 | Mounted health, hunger, stamina and attack HUD | 6 | Gap | nothing. | Later a |
| B100 | Movable HUD layout and timed messages | 2 | Nublar better | 3.5 Not taken: Movable screen anchors for the hover box. | Later a |
| B101 | Compass pins and tracking range | 1 | Same | L4. | Later a |
| B102 | Renaming an individual from its record | 1 | Gap | B2 (roster only). | Later a |
| B103 | Data-driven field guide reader | 1 | Nublar better | B1 · B2 · L5 · design D9 · 3.5 Not taken: Relationship history page for an owned animal. | Later a |
| B104 | Authoring field-guide page layouts | 1 | Gap | nothing. | Not for Nublar a |
| B105 | Keeper's free-text species notes | 2 | Gap | nothing. | Decision a |
| B106 | Individual relationship history page | 1 | Nublar better | B2 · 3.5 Not taken: Relationship history page for an owned animal · design D6. | Later a |
| B107 | Previewing alternate species appearances | 1 | Gap | nothing. | Later a |
| B108 | Rig formats, conversion and retained sockets | 5 | Nublar better | 3.5 Not taken: Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves. | Improve a |
| B109 | Standalone compiler and rig inspector | 1 | Nublar better | 3.5 Not taken: Own animation runtime. | Already in the plan a |
| B110 | Species animation bindings and inheritance | 6 | Theirs better | verdict row: Can a pack rebind animation states to clips? · verdict row: Data. | Decision a |
| B111 | Rig and binding validation | 4 | Theirs better | verdict row: Can a pack rebind animation states to clips? | Already in the plan a; Improve b |
| B112 | Clip sampling, keyframes and return to rest | 6 | Nublar better | 3.5 Not taken: Own animation runtime · verdict row: Animation. | Already in the plan a |
| B113 | Masked animation layers and interruption | 7 | Same | verdict row: Animation · C5 · 3.5 Not taken: Own animation runtime. | Already in the plan a; Improve b |
| B114 | Controller predicates, dwell and idle selection | 6 | Same | verdict rows: Animation · Can a pack rebind animation states to clips? · C5. | Already in the plan a; Improve b |
| B115 | Synchronizing layer clocks and smoothing playback | 3 | Theirs better | verdict row: Animation · C5. | Already in the plan a; Improve b |
| B116 | Molang expression evaluation | 4 | Nublar better | 3.5 Not taken: Own animation runtime · verdict row: Data. | Not for Nublar a |
| B117 | Timed sound and marker delivery | 2 | Same | C5 · verdict row: Animation. | Already in the plan a |
| B118 | Gameplay event presentation and expiry | 3 | Theirs better | nothing. | Already in the plan a; Improve b |
| B119 | Attack animation phases and overrides | 10 | Nublar better | verdict row: Animation · P12 · I8 · design D13. | Already in the plan a |
| B120 | Landing and impact presentation | 2 | Theirs better | L2 (landing only). | Later a |
| B121 | Celebrating trust milestones | 2 | Nublar better | 3.5 Not taken: Request ladder, bucking minigame, bond levels. | Not for Nublar a |
| B122 | Social, alarm and investigation calls | 11 | Nublar better | P3 · P7 · P11 · I7 · designs D2, D4, D6, D10. | Already in the plan a; Improve b |
| B123 | Distance-paced gait blending | 7 | Theirs better | verdict row: Animation · C5. | Already in the plan a; Improve b |
| B124 | Wingbeat phase and airborne poses | 11 | Theirs better | L2 (glide and flare) · verdict row: Do any species fly? | Later a; Needs art b |
| B125 | Reverse, turning and support steps | 6 | Theirs better | verdict row: Inverse kinematics. | Already in the plan a; Improve b |
| B126 | Stationary stances and clip fallbacks | 8 | Same | P18 · design D12 · verdict row: Animation. | Already in the plan a |
| B127 | Moving approaches, begging, stalking and display | 6 | Theirs better | P7 · design D4. | Already in the plan a; Improve b |
| B128 | Swimming poses and species stroke presets | 12 | Theirs better | verdict row: Can a species travel under water? | Already in the plan a; Later b |
| B129 | Species-specific call and pounce layers | 1 | Same | verdict row: Can a pack rebind animation states to clips? | Already in the plan a |
| B130 | Replicating pose state and sampling it for observers | 5 | Same | P20 · I5 · design D8 · verdict row: Does the server work out body tilt on slopes itself? | Already in the plan a; Improve b |
| B131 | Procedural pass order and attachment transforms | 6 | Same | verdict row: Does the server work out body tilt on slopes itself? | Already in the plan a; Improve b |
| B132 | Leg recipes and joint geometry | 6 | Theirs better | verdict row: Inverse kinematics. | Already in the plan a; Improve b |
| B133 | Foot pinning, support changes and moving platforms | 5 | Same | verdict row: Inverse kinematics · I5 · design D8. | Already in the plan a; Later b |
| B134 | Alternating feet and retargeting a step | 6 | Theirs better | verdict row: Inverse kinematics. | Already in the plan a; Improve b |
| B135 | Authoritative slope attitude and idle probe caching | 5 | Nublar better | verdict row: Does the server work out body tilt on slopes itself? · I5 · design D8. | Already in the plan a |
| B136 | Torso springs and turn banking | 2 | Theirs better | nothing. | Already in the plan a; Later b |
| B137 | Neck gaze, clearance and head stabilization | 6 | Same | verdict row: Does a tail or neck chain react to contact? · I5 · design D8. | Already in the plan a; Improve b |
| B138 | Tail and wing chain dynamics, contact and sleep | 7 | Same | verdict row: Does a tail or neck chain react to contact? · I5 · design D8. | Already in the plan a |
| B139 | Wing root counter-rotation | 1 | Gap | nothing. | Later a |
| B140 | Multi-point floating-body attitude | 1 | Gap | nothing. | Later a |
| B141 | Pupil travel, mood and saccades | 3 | Gap | §3.1 after B2: eye darts between head turns. | Decision a; Needs art b |
| B142 | Blink timing and eyelids | 1 | Gap | nothing. | Decision a; Needs art b |
| B143 | Selecting a species model and its heritable appearance | 2 | Same | verdict row: Genetics · verdict row: Rendering · P16 · design D13. | Already in the plan a |
| B144 | Compositing and restoring genetic skins | 8 | Nublar better | verdict rows: Rendering · Can one colour layer's draw follow another's? · P16 · C3 · design D13 · I8 (asset updates preserve existing geneti | Already in the plan a; Not for Nublar b |
| B145 | Name-triggered appearance overrides | 1 | Gap | nothing. | Not for Nublar a |
| B146 | Skin cache identity, eviction and cleanup | 2 | Same | C3 · verdict row: Rendering. | Already in the plan a; Improve b |
| B147 | GPU skinning and instanced herd draws | 7 | Theirs better | verdict row: Rendering · 3.5 Not taken: Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves. | Not for Nublar a |
| B148 | Shader compatibility and conventional draw fallback | 3 | Nublar better | verdict row: Do creatures draw with no own shader? · 3.5 Not taken: GPU skinning and instancing. | Already in the plan a |
| B149 | Muzzle charge glow | 1 | No dinosaur use | 3.5 Not taken: breath weapons. | Not for Nublar a |
| B150 | Frustum bounds and exceptional visibility | 3 | Theirs better | verdict row: Optimization · design D8 (D328 remains open). | Already in the plan a; Improve b |
| B151 | Distance tiers and pose work admission | 3 | Nublar better | P20 · I5 · design D8 · verdict row: Optimization. | Already in the plan a |
| B152 | Wing membrane folding and ripple | 4 | Gap | nothing. | Later a; Needs art b |
| B153 | Per-species ambient effect switches | 1 | Same | nothing. | Already in the plan a |
| B154 | Footfall placement, rate and substrate | 5 | Same | nothing. | Already in the plan a |
| B155 | Wing downwash over land and water | 2 | Gap | nothing. | Later a |
| B156 | Visible exhalation in cold air | 3 | Nublar better | nothing. | Already in the plan a; Improve b; Needs art c |
| B157 | Sleeping nose bubbles and sleep cues | 2 | Same | nothing. | Already in the plan a; Needs art b |
| B158 | Underwater exhalation bubbles | 1 | Gap | nothing. | Later a |
| B159 | Visible breathing and panting | 1 | Nublar better | nothing. | Already in the plan a |
| B160 | Hull wakes and entry/exit ripples | 6 | Same | nothing. | Already in the plan a; Improve b; Needs art c |
| B161 | Low-flight surface disturbance | 3 | Gap | nothing. | Later a |
| B162 | Wingtip trails | 2 | Gap | nothing. | Later a; Needs art b |
| B163 | Simulated waves, wet masks and shared budgets | 8 | Nublar better | 3.5 Not taken: simulated water waves. | Improve a |
| B164 | Particle batching and world cleanup | 2 | Nublar better | 3.5 Not taken: GPU particles. | Improve a |
| B165 | Multipart hit geometry, routing and ownership | 6 | Nublar better | verdict row: Combat · P5 · C1 · design D7. | Already in the plan a |
| B166 | Standing on an animal’s back | 1 | Gap | nothing. | Decision a |
| B167 | Physical shove from overlapping parts | 1 | Gap | nothing. | Decision a |
| B168 | Hit-part authority, reporter election and fallback | 5 | Nublar better | verdict row: Combat · 3.5 Not taken: Hit parts placed from a client's rendered pose · C1. | Already in the plan a; Improve b |
| B169 | Stuck arrows attached to the hit bone | 3 | Theirs better | verdict row: Are wounds shown on the body? | Decision a |
| B170 | Visible wounds and the keeper's injury readout | 2 | Nublar better | P5 · P13 · B2 · designs D6, D7 · verdict row: Are wounds shown on the body? | Already in the plan a; Needs art b |
| B171 | Projectile materials, billboards and effect curves | 7 | Nublar better | 3.5 Not taken: breath weapons (attack context) · P12 · design D13. | Already in the plan a; Needs art b |
| B172 | Branching lightning beam | 2 | No dinosaur use | 3.5 Not taken: breath weapons. | Not for Nublar a |
| B173 | Replicating attack phases, projectiles and local impact effects | 3 | Theirs better | P12 · I8 · design D13. | Already in the plan a; Improve b |
| B174 | Flame, ring and unplayed particle assets | 5 | No dinosaur use | 3.5 Not taken: breath weapons. | Not for Nublar a |
| B175 | Rolling magma projectile | 1 | No dinosaur use | 3.5 Not taken: breath weapons. | Not for Nublar a |
| B176 | Persistent gas and ignition | 1 | Nublar better | 3.5 Not taken: breath weapons · P12 · design D13. | Not for Nublar a |
| B177 | Drool and disc projectile | 1 | Nublar better | 3.5 Not taken: breath weapons · P12. | Not for Nublar a |
| B178 | Charged plasma burst and shockwave | 1 | No dinosaur use | 3.5 Not taken: breath weapons. | Not for Nublar a |
| B179 | Melee-only species omit ranged attacks | 1 | Same | P12 · design D13 (spitter only). | Already in the plan a |
| B180 | Immolation coat and animated surface fire | 3 | No dinosaur use | nothing. | Not for Nublar a |
| B181 | Unwired Bedrock particle descriptions | 1 | Nublar better | 3.5 Not taken: Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves. | Not for Nublar a |
| B182 | Dyed plush animals and play objects | 2 | Gap | §3.1 after B2: toys for young animals. | Decision a; Needs art b |
| B183 | Visiting trader's appearance | 1 | Same | P19 · design D13. | Already in the plan a |
| B184 | Inspecting one animal's pose and diagnostics | 9 | Theirs better | I4 · design D6 (Debug Stick channel only). | Improve a |
| B185 | Offline joint reach inspector | 1 | Gap | nothing. | Later a |
| B186 | Render refusal reporting and per-pass counts | 2 | Theirs better | C3 (skin stress test only) · verdict row: Rendering. | Improve a |
| G1 | Anatomical appearance loci, masks and layer suppression | 273 | Nublar better | verdict row: “Can a survival player edit one animal's genes at a workstation?” (workstation access) · P16, design D13 (editable colour layer | Already in the plan a |
| G2 | Palette rarity pools and asset selection | 120 | Theirs better | P16, design D13 · verdict row: “Can one colour layer's draw follow another's?” | Improve a |
| G3 | Correlation between layers | 32 | Same | P16, design D13 · verdict row: “Can one colour layer's draw follow another's?” | Already in the plan a |
| G4 | Species presets and behavioural variants | 10 | Nublar better | verdict row: “Individuality. Can inherited, editable genes change temper or rank?” | Improve a; Already in the plan b |
| G5 | Parental crossover and missing-locus fallback | 6 | Nublar better | verdict row: “Genetics. Does a baby inherit from both parents?” · verdict row: “Can a survival player edit one animal's genes at a workstati | Improve a |
| G6 | Eggs, juveniles and maturity | 4 | Nublar better | verdict row: “Growth. Do animals grow up?” · verdict row: “Nesting. Do animals build nests and lay eggs?” | Already in the plan a |
| G7 | Stable animal genome and appearance storage | 22 | Same | I8, P16, design D13. | Improve a,b; Already in the plan c |
| G8 | Individual skin composition and cache | 7 | Nublar better | verdict row: “Do creatures draw with no own shader?” | Already in the plan a |
| G9 | Combat aptitudes and conversion to physical stats | 66 | Nublar better | verdict row: “Stats. Does species data set an animal's combat stats?” | Improve a; Already in the plan b |
| G10 | Weight classes and body mass | 77 | Gap | L3 (prey mass limit only). | Decision a; Later b |
| G11 | Carrying capacity from mass and body plan | 3 | Theirs better | L3 (mass cutoff only). | Decision a |
| G12 | Handling a moving load | 12 | Theirs better | nothing. | Decision a |
| G13 | Species and individual letter grades | 3 | Nublar better | verdict row: “Can a survival player edit one animal's genes at a workstation?” (species grade) · verdict row: “Stats. Does species data set  | Already in the plan a |
| G14 | Healing paid for from food | 4 | Nublar better | verdict row: “Needs. Do needs include thirst and a stress meter?” | Not for Nublar a |
| G15 | Appetite, nutrition and exhaustion | 10 | Nublar better | verdict row: “Needs. Do needs include thirst and a stress meter?” | Already in the plan a |
| G16 | Stamina, fatigue and action spending | 9 | Theirs better | verdict row: “Needs. Do needs include thirst and a stress meter?” | Later a |
| G17 | Host physics sheet and safe reload | 3 | Theirs better | nothing. | Improve a |
| G18 | Wild requests and readable prompts | 24 | Nublar better | 3.5 Request ladder, bucking minigame, bond levels · P13, design D6 · verdict row: “Taming. Does winning trust go through stages with species | Already in the plan a |
| G19 | Quiet approach, company and care credit | 13 | Nublar better | 3.5 Request ladder, bucking minigame, bond levels · verdict row: “Taming. Does winning trust go through stages with species requests?” | Already in the plan a |
| G20 | Hoard gifts and giver credit | 8 | Nublar better | 3.5 Request ladder, bucking minigame, bond levels (gift as a request). | Not for Nublar a |
| G21 | Hand feeding, favourites, treats and dropped food | 45 | Same | P6, P13, design D6 · verdict row: “Taming. Does winning trust go through stages with species requests?” | Decision a |
| G22 | Fear of confinement | 1 | Nublar better | 3.5 Confinement fear and breaking out of a pen. | Not for Nublar a |
| G23 | Invitation tag and exchanging the chase | 5 | Nublar better | I7 · verdict row: “Does the young animals' tag game say when roles swap and when the next catch counts?” | Already in the plan a |
| G24 | Friendly sparring with a keeper | 6 | Gap | nothing. | Not for Nublar a |
| G25 | Held touch, brushing and gesture feedback | 29 | Gap | 3.5 Request ladder, bucking minigame, bond levels (touch as a request only). | Decision a; Needs art b |
| G26 | Shearing, regrowth and scale drops | 19 | Gap | nothing. | Not for Nublar a |
| G27 | Mount trial, struggle inputs and assistance | 48 | Nublar better | 3.5 Request ladder, bucking minigame, bond levels. | Not for Nublar a |
| G28 | Adoption, giving and release | 5 | Nublar better | P17, design D11 · verdict row: “Server authority. Does a command to a tamed animal check its owner?” | Already in the plan a |
| G29 | Bond ranks and gated perks | 10 | Nublar better | 3.5 Request ladder, bucking minigame, bond levels. | Not for Nublar a |
| G30 | Owner commands, modifiers and order wheel | 13 | Nublar better | P13, design D6 · verdict row: “Does an order pass or fail against the animal's current compliance?” | Already in the plan a |
| G31 | Graded obedience and refusal | 9 | Nublar better | 3.5 Graded obedience · P13, design D6 · verdict row: “Does an order pass or fail against the animal's current compliance?” | Not for Nublar a |
| G32 | Selecting animals and issuing group staff orders | 17 | Gap | P17, design D11 (separate input needed for a point order · group selection is open). | Decision a |
| G33 | Binding, recalling and storing one animal | 6 | Nublar better | 3.5 Wild adult spawning, roosts as homes, whistle storage. | Not for Nublar a |
| G34 | Claiming a multi-block roost and tracking tenants | 21 | Nublar better | 3.5 Wild adult spawning, roosts as homes, whistle storage · verdict row: “Nesting. Do animals build nests and lay eggs?” | Not for Nublar a |
| G35 | Roost module API and effective capacity | 5 | Gap | nothing. | Later a |
| G36 | Animal-made scale piles and occupancy decoration | 24 | Gap | nothing. | Later a; Needs art b |
| G37 | Finding shelter and remembering a bed | 10 | Theirs better | nothing. | Decision a; Already in the plan b |
| G38 | Wild encounter selection and habitat filters | 147 | Nublar better | 3.5 Wild adult spawning, roosts as homes, whistle storage · verdict row: “Gameplay loop. Is there a survival route to a first animal?” | Not for Nublar a |
| G39 | Regional population, dwell and despawn | 51 | Nublar better | 3.5 Wild adult spawning, roosts as homes, whistle storage (wild population only). | Not for Nublar a |
| G40 | Melee move catalogue, timing and energy | 47 | Theirs better | I8 · verdict row: “Combat. Does the server place hit parts without a client's rendered pose?” | Already in the plan a; Not for Nublar b |
| G41 | Melee origins, arc and victim selection | 13 | Theirs better | verdict row: “Combat. Does the server place hit parts without a client's rendered pose?” | Improve a; Already in the plan b |
| G42 | Mouth origin, range and ally-safe aim | 11 | Theirs better | nothing. | Improve a; Already in the plan b |
| G43 | Instant, charged, burst and stream delivery | 33 | Nublar better | 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players. | Not for Nublar a |
| G44 | Fuel, charges, regeneration and phase restore | 13 | Gap | nothing. | Improve a; Not for Nublar b |
| G45 | Projectile sweep, friendly filters and impact | 38 | Theirs better | P5, design D7 (wound factor carried from launch) · P12, design D13 (impact effects). | Improve a,b |
| G46 | Attack fire, broken blocks and safe defaults | 6 | Nublar better | I8. | Improve a |
| G47 | Local wound threshold and grounded recovery | 8 | Nublar better | P5, design D7 · verdict row: “Can damage to one body section disable one ability, apart from health?” | Already in the plan a |
| G48 | Visible arrows and wound evidence | 2 | Nublar better | verdict row: “Are wounds shown on the body?” · P5, design D7. | Already in the plan a |
| G49 | Collapse, protection and natural revival | 10 | Same | P18, design D12. | Already in the plan a |
| G50 | Accumulated impairments after recovery | 6 | Nublar better | P18, design D12 (recovery consequences). | Not for Nublar a |
| G51 | Paralysis, action suppression and reapplication | 8 | Nublar better | P12, design D13 (repeat protection only). | Not for Nublar a |
| G52 | Defensive volleys of spines | 2 | No dinosaur use | nothing. | Not for Nublar a |
| G53 | Burning coat and rain extinction | 2 | No dinosaur use | nothing. | Not for Nublar a |
| G54 | Two-actor flammable gas ignition | 1 | No dinosaur use | 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players (breath only). | Not for Nublar a |
| G55 | Flash blast and emergency retreat | 2 | No dinosaur use | nothing. | Not for Nublar a |
| G56 | Lightning shield and conductive beam | 4 | No dinosaur use | nothing. | Not for Nublar a |
| G57 | Digesting stone into a trade material | 2 | No dinosaur use | nothing. | Not for Nublar a |
| G58 | Delayed pack alarm | 1 | Nublar better | nothing. | Already in the plan a |
| G59 | Grabbing prey, grip stance and load attachment | 62 | Theirs better | L3. | Later a; Needs art b |
| G60 | Restoring an interrupted carry | 1 | Theirs better | nothing. | Improve a |
| G61 | Capturing players and escape QTE | 10 | No dinosaur use | 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players. | Not for Nublar a |
| G62 | Catching a falling owner | 3 | No dinosaur use | 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players. | Not for Nublar a |
| G63 | Grabbing moving structures and optional Sable physics | 6 | No dinosaur use | nothing. | Not for Nublar a |
| G64 | Plush enrichment toys, recipes and play physics | 37 | Gap | §3.1 unnumbered art deferral: “toys for young animals”. | Decision a; Needs art b |
| G65 | Applying, washing and fading animal paint | 44 | Gap | nothing. | Decision a; Needs art b |
| G66 | Painter-owned tracking records | 5 | Theirs better | L4 (pin display only). | Later a |
| G67 | Six map pins and distance strip | 8 | Same | L4. | Later a |
| G68 | Saddle, chest and mounted inventory | 10 | Gap | L1 (mounts only) · verdict row: “Server authority. Does a command to a tamed animal check its owner?” | Later a |
| G69 | Advancements and event criteria | 31 | Nublar better | B1, design D9 (observation) · P19/design D13 (first fossil). | Already in the plan a |
| G70 | Recipe discovery and locked-crafting enforcement | 15 | Nublar better | nothing. | Already in the plan a |
| G71 | Viking anvil workstation | 3 | Nublar better | nothing. | Not for Nublar a |
| G72 | Generated chest contents and animal loot tables | 17 | Nublar better | nothing. | Already in the plan a |
| G73 | Roost structures, pool pieces and processors | 27 | Nublar better | 3.5 Wild adult spawning, roosts as homes, whistle storage (homes only). | Already in the plan a |
| G74 | Explorer maps and destination tags | 9 | Same | P19, design D13. | Already in the plan a |
| G75 | First milestone visit and wandering trader stock | 19 | Nublar better | P19, design D13. | Already in the plan a |
| G76 | Resident villager profession and levelled trades | 10 | Nublar better | P19, design D13 (visitor trade subset). | Already in the plan a |
| G77 | Observer-specific field discovery and completion | 22 | Same | B1, design D9 · verdict row: “Progression. Does a player unlock species facts by watching?” | Later a; Needs art b |
| G78 | Guide index and species-page types | 13 | Same | B1, design D9, L5. | Later a |
| G79 | Individual profiles and park roster | 12 | Nublar better | B2 · 3.5 Relationship history page for an owned animal. | Later a |
| G80 | Private species, variant and individual notes | 4 | Gap | nothing. | Decision a; Later b |
| G81 | Guide presentation and readable font | 17 | Theirs better | B1, design D9, L5. | Improve a; Later b |
| G82 | Persistent animal-to-animal relationships | 49 | Nublar better | verdict row: “Does an animal know other animals as individuals, with a graded relation?” · 3.5 Relationship history page for an owned animal | Already in the plan a; Not for Nublar b |
| G83 | Creative spawn eggs, tab and operator tools | 16 | Theirs better | nothing. | Improve a |
| G84 | Name-triggered skins and alternate art packs | 14 | Nublar better | nothing. | Not for Nublar a |
| G85 | Wind sampling and response | 15 | Theirs better | nothing. | Later a |
| G86 | Seat camera, perspective, springs and wall clearance | 28 | Same | L1 · verdict row: “Camera. Is a mount camera specified?” | Later a |
| G87 | Mounted instruments and configurable reticle | 14 | Theirs better | L1 (comfort switches only). | Later a |
| G88 | Rider seating and model-layer poses | 7 | Theirs better | L1. | Later a |
| G89 | Species voice banks, range and subtitles | 238 | Nublar better | C5 (sound-marker timing only). | Already in the plan a |
| G90 | Per-animal voice gates | 2 | Theirs better | C5 (duplicate at clip boundary). | Improve a |
| G91 | Network routing, login projections and payload bounds | 9 | Theirs better | nothing. | Improve a; Later b |
| G92 | Multipart restore and reported hit geometry | 9 | Nublar better | C1 · 3.5 Hit parts placed from a client’s rendered pose · verdict row: “Combat. Does the server place hit parts without a client's rendered  | Already in the plan a |
| G93 | Visual emitter shape, colour, geometry and seeded playback | 74 | Nublar better | 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves. | Not for Nublar a |
| G94 | Projectile motion and impact responses | 39 | Theirs better | nothing. | Later a |
| G95 | Muzzle socket and flash overlay | 16 | Theirs better | nothing. | Later a |
| G96 | Temporary world lighting from attacks | 22 | No dinosaur use | nothing. | Not for Nublar a |
| G97 | Resource-pack models, localization and atlases | 12 | Same | nothing. | Already in the plan a |
| G98 | Clip slots, layered pose and expression signals | 16 | Theirs better | verdict row: “Animation. Are masked layers and blends from the current pose specified?” · verdict row: “Can a pack rebind animation states t | Improve a |
| G99 | Species assembly and pack registration | 16 | Nublar better | verdict row: “Data. Can a pack tune AI curves and animation bindings, not only species values?” · verdict row: “What happens to a bad specie | Already in the plan a |
| G100 | Pack validation and last usable data | 13 | Theirs better | verdict row: “What happens to a bad species file?” | Improve a,b,c,d,e; Already in the plan f |
| G101 | Genetic pack discovery and priority | 6 | Same | verdict row: “Data. Can a pack tune AI curves and animation bindings, not only species values?” | Improve a; Already in the plan b |
| G102 | Migrations and stable resource identifiers | 8 | Same | I8 (living animals) · C1 (entity restore). | Improve a,b; Already in the plan c |
| G103 | GPU renderer and third-party display adapters | 17 | Nublar better | 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves · verdict row: “Rendering. Are like models draw | Not for Nublar a |
| G104 | Optional minimap species icons | 3 | Gap | nothing. | Later a; Needs art b |
| G105 | Loader services and version adapters | 19 | Same | nothing. | Already in the plan a |
| G106 | Optional-mod creature, item and biome tags | 9 | Same | 3.5 Reaction multiplier for other mods’ creatures (targeting scope only). | Already in the plan a |
| G107 | Shoulder perching | 3 | No dinosaur use | 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players. | Not for Nublar a |
| G108 | Stealing inventory and blocking chest lids | 4 | No dinosaur use | 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players. | Not for Nublar a |
| G109 | Leash range and breaking | 1 | Gap | nothing. | Not for Nublar a |
| G110 | Individual temperament and behaviour thresholds | 62 | Nublar better | P7, P21, P24, P25, P26, I3, designs D4 and D5 · 3.5 Personality from the animal’s ID · verdict row: “Behaviour choice. Do an animal's traits | Already in the plan a |
| G111 | Sight, blind spots and observer geometry | 31 | Nublar better | P3, P15, P22, I4, designs D1, D6 and D10 · verdict row: “Senses. Is sight fully specified?” | Already in the plan a |
| G112 | Remembering keepers, harms and crowd eviction | 4 | Nublar better | P1, P1a, P1b, P2, P3, P4, P27, I8, C2, C4, design D1 · verdict row: “Memory. Can harm leave fear of one player after the alarm ends?” · verd | Already in the plan a |
| G113 | Species elemental and status immunity | 30 | Nublar better | P12, design D13 (post-spit protection). | Already in the plan a |
| G114 | Species daily activity windows | 10 | Same | verdict row: “Data. Can a pack tune AI curves and animation bindings, not only species values?” (species sleep data). | Already in the plan a |
| G115 | Hearing event tags, ranges and investigation | 12 | Nublar better | P11, P14, P23, design D10 · verdict row: “Is hearing fully specified?” | Already in the plan a |
| G116 | Territory radius, exclusion and homebound roaming | 20 | Nublar better | 3.5 Home territory, exile, turf wars. | Not for Nublar a |
| G117 | Fear multiplier for unfamiliar modded creatures | 1 | Nublar better | 3.5 Reaction multiplier for other mods’ creatures. | Not for Nublar a |
| G118 | Weight-class float line and buoyant restoring force | 9 | Theirs better | nothing. | Decision a; Later b |
| G119 | Submerged steering, stroke and glide | 13 | Theirs better | verdict row: “Can a species travel under water?” | Later a |
| G120 | Surface entry, breach and skimming | 11 | Theirs better | I6 · verdict row: “Can a species travel under water?” | Later a |
| G121 | Breath reserve and surfacing | 3 | Theirs better | verdict row: “Can a species travel under water?” | Decision a |
| G122 | Air steering, attitude and automatic banking | 55 | Theirs better | L2 (glide and flare only) · verdict row: “Do any species fly?” | Later a |
| G123 | Airspeed, altitude exchange, glide and stall | 10 | Theirs better | L2 · verdict row: “Do any species fly?” | Later a |
| G124 | Takeoff clearance and landing flare | 17 | Theirs better | L2. | Later a |
| G125 | Dive braking, impact warning and dive whistle | 10 | Theirs better | nothing. | Later a |
| G126 | Mount entry, dismount, steering and server input | 47 | Theirs better | L1. | Later a |
| G127 | Throttle, braking and reserve boost | 18 | Theirs better | nothing. | Later a |
| G128 | Mounted evasive roll and dodge | 16 | Nublar better | nothing. | Not for Nublar a |
| G129 | Unshipped rider fins and vestigial controls | 6 | No dinosaur use | nothing. | Not for Nublar a |
| G130 | Ground acceleration, turn and gait response | 4 | Same | nothing. | Already in the plan a |
| G131 | Multi-medium route search and completion budgets | 23 | Nublar better | 3.5 Path search on worker threads · verdict row: “Pathfinding. Does one route search cover ground, air and water?” · verdict row: “Is there  | Already in the plan a |
| G132 | Chunk-safe sight and navigation queries | 3 | Theirs better | nothing. | Improve a |
| G133 | Phase timings, workload staggering and flight diagnostics | 7 | Theirs better | P20, I5, I8, C4, design D8 · verdict row: “Performance. Can one dense group still cost work that grows with the square of its size?” · verdi | Improve a; Already in the plan b |
| G134 | Animal component lifecycle and saved state | 6 | Theirs better | nothing. | Improve a |
| G135 | Keeper diagnostics and developer overlays | 2 | Nublar better | P13, I4, design D6 · verdict row: “Readable behaviour. Can a player see what a wild animal wants, or why to wait?” | Already in the plan a |
| G136 | Climbing capability and missing traversal implementation | 1 | Nublar better | nothing. | Not for Nublar a |
| G137 | Dormant species entries and empty guide class | 1 | Nublar better | nothing. | Not for Nublar a |
| G138 | Optional wakes and water-surface rendering | 2 | Nublar better | 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves. | Not for Nublar a |
| G139 | Flight turbulence, streaks and procedural motion controls | 5 | Theirs better | L1 (comfort). | Later a |
| G140 | Fetching or scavenging for an owner | 1 | No dinosaur use | 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players. | Not for Nublar a |
| G141 | Fireproof scalemail item and missing armour effect | 2 | No dinosaur use | nothing. | Not for Nublar a |
| G142 | Optional first-person hand gesture integration | 2 | Gap | nothing. | Later a |
| G143 | Animal death drops | 11 | Nublar better | nothing. | Already in the plan a |
| G144 | Species-specific prey and the native food web | 10 | Nublar better | design D3, P10, I2 · verdict row: “Hunting. Do pack members coordinate?” | Already in the plan a |
| G145 | Projectile render geometry and colour over lifetime | 103 | Nublar better | 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves. | Not for Nublar a |
| G146 | Particle cooling, lifetime and movement | 221 | Nublar better | 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves. | Not for Nublar a |
| G147 | Authoritative damage tags and status attribution | 4 | Same | P2, P5, P27, designs D1 and D7 · verdict row: “Combat. Does the server place hit parts without a client's rendered pose?” | Already in the plan a |
| G148 | World-level ledgers and offline record ownership | 1 | Gap | nothing. | Improve a |
| G149 | Entity tracking fields and update precision | 1 | Theirs better | nothing. | Improve a |
| G150 | Alternative model replacement, arms and rider-layer compatibility | 2 | Gap | L1 (seat and rider animations only). | Later a |
| G151 | Species-specific attacks and hunt approach | 4 | Nublar better | P7, P10, P26, I2, designs D3 and D4 · verdict row: “Does a lone hunter's approach vary by individual?” | Already in the plan a |
| G152 | In-game settings and accessibility | 3 | Same | L1 (mount comfort), B1/design D9 (readable guide). | Already in the plan a |
| G153 | Releasing a stored animal atomically | 4 | Gap | 3.5 Wild adult spawning, roosts as homes, whistle storage (storage rejected). | Improve a; Not for Nublar b |
| G154 | Egg-item save upgrades | 1 | Theirs better | nothing. | Improve a; Later b |
| G155 | Rider HUD layout editor | 1 | Gap | nothing. | Later a |
| G156 | Alternate species model selection | 2 | Gap | nothing. | Later a |
| G157 | Despawn and persistence for unloaded wildlife | 3 | Nublar better | 3.5 Wild adult spawning, roosts as homes, whistle storage. | Already in the plan a |
| G158 | Template pool weights and block processors | 30 | Same | nothing. | Already in the plan a |
| G159 | Airframe tuning by body shape | 8 | Theirs better | nothing. | Later a |
| G160 | Roost habitat mutations, claim footprint and saved module upgrade | 3 | Gap | nothing. | Later a |
| G161 | Allele dominance and colour blending | 6 | Nublar better | verdict row: “Genetics. Does a baby inherit from both parents?” (parental inheritance). | Already in the plan a |
| G162 | Offspring mutation and new structural alleles | 12 | Nublar better | verdict row: “Genetics. Does a baby inherit from both parents?” (parental inheritance). | Not for Nublar a |
| G163 | Colour taxonomy and distance calculations | 342 | Theirs better | P16, design D13 (family choice only). | Already in the plan a |
| G164 | Keeper cooperation with hunting and live prey | 13 | Nublar better | 3.5 Trust credit for a player seen defending a mate. | Not for Nublar a |
| G165 | Learning from keeper actions and witnessed harm | 15 | Nublar better | P1, P1a, P1b, P2, P3, P4, P27, C2, C4, design D1. | Already in the plan a |
| G166 | Illustrated controls manual | 9 | Theirs better | nothing. | Later a |
| G167 | Moving sound loops and crossfades | 3 | Theirs better | nothing. | Later a |
| G168 | Village smithy and job-site injection | 11 | Nublar better | P19, design D13 (paleontologist only). | Already in the plan a |
| G169 | Wind-driven lean, chains and membranes | 26 | Nublar better | nothing. | Later a |
| G170 | Energy charges for specific actions | 9 | Theirs better | L2 (takeoff cost paid before checking headroom). | Later a |
| G171 | Putting down, dropping and throwing prey | 1 | Theirs better | nothing. | Later a |
| G172 | Route following, missed arrivals and retries | 19 | Nublar better | I1, design D2 · verdict row: “Is there a per-herd cap on new fallback paths each tick?” | Already in the plan a |
| G173 | Live editor for rider poses | 9 | Gap | nothing. | Later a |
| G174 | Unreachable crucible screen | 1 | No dinosaur use | nothing. | Not for Nublar a |
| G175 | Damage, explosions and airbursts | 11 | No dinosaur use | 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players (breath arsenal only). | Not for Nublar a |

## 3. Every decision item

The paper merges duplicates and puts these to the lead in section 3.2.

| ID | Question | Today's rule | Recommendation | Package |
|---|---|---|---|---|
| M18a | Should a keeper be visible through a slatted fence while the same animal cannot walk through it? | D10 requires clear sight and F3.1 defines collision, with no explicit slat sight rule. | Use tagged slats with the eight-intersection cap so a viewing fence can contain an animal and still permit a warning. | F2.6/F3.1 |
| M19a | Should displaying edible food attract a hungry dinosaur before the keeper feeds it? | D287 already recognises held food on a sneaking player, and D286/P6 award credit only on delivery. No feeding-specific head turn is prescribed. | Allow facing only, so the keeper can identify an interested animal without drawing the entire herd. | F2.6 |
| M24a | Should an awake animal glance toward one audible event before a second noise can make it investigate? | P11/D10 requires two unexplained sounds for a walk and specifies looking at the destination. | Add the glance so the keeper can tell the first sound registered without starting a path. | F2.6/F2.3 |
| M26a | Should a calm dinosaur inspect a newcomer once on joining a herd? | F2.0 offers general idle looks, with no encounter-specific inspection. | Try one look with no path, saved friendship or trust change so arrivals are visible at low cost. | F2.5 |
| M37a | On Peaceful, should a dinosaur that would attack a player flee from them instead? | D488 exposes target switches and D13 defines flight or standing, with no approved Peaceful rewrite. | Use avoidance on Peaceful while keeping the species' warning, so visitors see a response without a lethal attack. | F2.6 |
| M39b | Should approaching a dinosaur head-on at speed make it warn sooner than moving past at the same speed? | D162/D10 use the player's activity level and D1 uses remembered fear, without a radial speed term. | Keep the current rule for Beta so the existing sneak and familiarity signals remain learnable. | F2.6 |
| M41a | Should a familiar keeper be able to introduce two animals safely at a feeder? | D286 awards keeper trust and D438 sets species relations, with no positive introduction. | Keep species rules for Beta because a feeder visit should not conceal an unsafe species combination. | F2.5/F2.6 |
| M45a | Should a youngster calm faster when an adult of its herd returns? | D271 already makes isolation a stress cause and D63 spreads alarm, without a separate courage bonus. | Keep the ordinary recovery until playtests show youngsters staying frightened after isolation ends. A defender should not neutralise an active predator. | F2.4/F2.5 |
| M48b | How many distinct recently harmful places should one dinosaur retain? | D61 sets a soft cost within 6 blocks for 24,000 ticks after injury or a mate's death, without a distinct-site capacity or merge distance. | Cap at eight and merge within 3 blocks so one hazard cannot fill the record and a second electric gate remains memorable. | F2.4 |
| M50a | Should a hungry dinosaur solicit a hand meal beyond looking at the food? | P6/D286 reward actual feeding and P13 explains it. There is no separate begging approach. | Keep the approach out of Beta because a large animal moving into a service aisle can look like an attack. The facing-only choice is M19a. | F2.6 |
| M54a | Should an owner be able to clear a stay order and leave a tame roaming with its herd without relinquishing ownership? | D496 offers four orders and P17/D11 releases ownership after confirmation. | Add free roam on the order control, so a keeper can return an animal to normal herd life without making it wild. | F2.6 |
| M58a | Should an animal have one preferred herd companion that it rests or walks beside? | F2.5 stores family, group and leader. The paper declined a general per-animal relationship ledger. | Trial one companion for juveniles only: 100 animals need at most 100 links and keepers can see a familiar pair without a quadratic relation table. | F2.5 |
| M65a | Should a juvenile be able to play with one movable enrichment object when no playmate is nearby? | D107 enables only harmless same-species social chase, with no toy or toy ownership. | Trial the ball with one juvenile and one claim so a lone young animal has an observable enrichment activity. | F2.5 |
| M83a | Should a sleepy dinosaur favour a reachable sheltered bed before sleeping where it stands? | Herd decision 28/F2.4 explicitly makes animals sleep where they stop, with a posting exception for stay. | Try one site for an unposted adult. The deadline protects welfare when its preferred shelter is blocked. | F2.4/F2.5 |
| M88a | Should a fleeing animal try a safer reachable cell inside a closed pen before it counts an escape failure? | P9/D2 counts actual attempts and D40 measures reachable herd area for journeys. | Try one cached candidate, retaining every D2 success and failure test, so an animal can retreat along the fence without an artificial extra failure. | F2.5/F2.6 |
| M94b | Should hitting an animal lock that keeper out of positive care for 100 ticks? | P1a removes 20 trust and D163 gates gain on stress below 20, with no separate 100-tick lock. | Keep the existing gates because the loss already exceeds an ordinary hand meal and an additional invisible timer would need another explanation. | F2.6 |
| M101a | Should a familiar dinosaur accept a keeper's touch without awarding additional trust? | D286/D495 award trust for specified care acts only. There is no separate non-paying touch acknowledgment. | Limit this to an optional calm acknowledgment using its existing look so contact is a reward without becoming a grind. | F2.6 |
| B1c | Should terrain movement, buoyancy and load read a separate physics sheet shared by every species? | M0.B00 supplies a validated record per species. There is no namespace-wide physics file. | Keep validated species fields and common defaults until two hosts need genuinely different physics. One pack error should not change every animal in the park. | M0.B00/F2.1 |
| B3a | Should each species have a reference adult mass? | F2.1 records adult height and size ratios. | Use the species mass, with explicit game units, so a hatchling and an adult can share one rule. | F2.1 |
| B8b | Should each surface swimmer have its own resting waterline? | D382 selects wading by body-relative depth, with a long-neck exception for Brachiosaurus, and prohibits vanilla bobbing. | Use a 0.50 default, tune within 0.40–0.65 and damp toward it so snouts remain clear. | F2.1 |
| B13b | After a stat-changing reload, should a wounded animal keep its missing HP or its percentage health? | The F2.1 growth acceptance case adds the increase in maximum HP to current HP. I8 bars rerolling or free healing on a data update. | Keep the growth rule for growth and keep current HP capped for a pure reload. Repeated reloads must never heal a wound. | M0.B00/F2.1 |
| B14a | Should a grown dinosaur resist shove according to mass? | F2.1 defines size and defence with no mass-to-knockback curve. | Trial the capped log curve on hatchlings and adults so large bodies feel heavy without changing damage. | F2.1 |
| B16b | Should a gene change turn speed separately from top running speed? | D346 ties slow turns to stepping and D525 scales acceleration by size. There is no separate agility edit for turn rate. | Keep species turns for Beta so a visible speed edit is not confounded with turning and flight agility. | F1.5/F2.5 |
| B19c | Should awake fatigue reduce stamina recovery continuously? | D525 gates behaviour at one-third and zero. | Keep the bands until exhausted herd journeys show prolonged sprinting. A second curve is hard to read. | F2.4 |
| B20c | Should permitted travel and skill in that medium be independent? | The Beta land species wade and surface-swim under D382. | Keep a speed per permitted medium. It describes exactly what a keeper sees. | F2.1 |
| B22b | Should a ground dinosaur be able to walk backwards at a fixed fraction of forward speed? | D525 provides species acceleration and braking, and D346 specifies a stepping turn in a confined space. Neither sets reverse speed. | Use the existing stepping turn for AI. Test capped reverse when a rider needs to back out of a gate. | D487 riding |
| B23b | Should any Beta species jump a two-block obstacle while routing? | F2.5 already has a Brachiosaurus climb a two-block bank without stepping onto a wall or fence. D536 protects enclosures. | Keep the existing species-specific step and bank limits, and omit route-triggered jumps over two-block obstacles so fence heights stay predictable. | F2.1 |
| B44a | Should surface swimmers sprint at a higher pace than ordinary swimming? | D383 gives wading 90% of land speed. It sets no generic surface-swim sprint multiplier. | Use one surface pace for Beta. Evaluate a sprint separately for an aquatic hunter. | F2.1/R02d |
| B51c | Should changing medium itself carry a route cost? | D384 changes water cost for a failed food or hunt route. | Trial a four-unit water transition toll to discourage repeated bank crossings. Keep explicit hazard vetoes absolute. | F2.1 |
| B52a | Can a small dinosaur open a keeper door? | D536 defines fence breaches. F2.1 requires the body to fit. | Keep closed doors solid and route around the actual panel of an already open door. | F2.1/F3.1 fences |
| B57a | Should a dinosaur temporarily route around the spot where it heard fighting? | One danger place lasts one day. P1/P27/design D1 track individual attackers, with no graded edge surcharge. | Trial a mark only after witnessed harm, with a reachable feeder and exit always available. | F2.0/F2.5 |
| B66a | When a frightened dinosaur cannot escape, should it move to the farthest reachable place in the pen? | I1/P9/design D2 define the no-way-out response. D536 protects fences. | Use the reachable far point only while escape remains active, before any decided stand/guard response. Allocate zero extra flood-fill cells. | F2.6/F2.5 |
| B76a | Should a dinosaur carry a piece of its own food away from the feeder? | F2.4 supports eating at food sources and §3.5 excludes stealing and fetch. | Keep feeding in place for Beta. Add a single visible mouth item only if crowding at feeders needs it. | F2.4 |
| B79a | Should a mounted park dinosaur carry keeper supplies? | D487 names the mounts and has no inventory rule. | Keep storage on the keeper initially. Add panniers only with an owner-only access rule and a clear carrying job. | D487 riding |
| B82b | Should a keeper have to hold use to stroke an animal? | F2.6 grants trust for named acts and P13 gives a reason line. There is no ten-tick touch gesture. | Keep the tap for routine care. Trial hold-to-brush only for a distinct grooming interaction. | F2.6 |
| B105a | Should the tablet include written keeper notes? | B1/design D9 unlock observations and B2 lists park animals. | Offer one private note per observed species only if the tablet has room. Cap it at 512 characters and keep it off shared animal records. | Tablet |
| B110a | May a species map a named action to another existing clip? | F2.3 has data-driven idle pools and code chooses other clips. | Permit one validated alias per action with no recursive template language, so species can reuse existing clips. | F2.3 |
| B141a | Should near-view dinosaur pupils follow the keeper or change with mood? | F2.2 provides head look and eye appearance without a pupil motion rule. | Trial gaze alone on a compatible rig within 16 blocks. Reserve mood for existing body signals. | F2.2 |
| B142a | Should a dinosaur blink while awake? | The art list uses closed-eye layers for sleep/rest, with no general awake blink rule. | Trial the local timer near the viewer. Do not request a blink on a rig without the layers. | F2.3 |
| B166a | May a keeper stand on a stationary dinosaur's back? | F2.1 provides server hit parts, not walkable moving platforms. | Keep target-only parts outside D487. Seats give a predictable way to ride without a collision pass over 100 bodies. | F2.1 / D487 riding |
| B167a | Should individual body sections physically push keepers aside? | F2.1 specifies targetable parts without a per-part shove. | Keep ordinary collision until a tested paddock case needs deduplicated shoves. Do not apply a separate impulse for each leg. | F2.1 |
| B169a | Should arrows remain visible on the dinosaur that was hit? | Design D7 and F2.2/D485 show wounds and scars. No bone-attached projectile marks are specified. | Keep wounds alone for Beta. If tracking hits proves difficult, trial four local marks per animal before adopting a 24-arrow cap. | F2.2 |
| B182a | Should a juvenile dinosaur be able to play with a keeper-placed toy? | F2.5/D107 and I7 give young animals tag; §3.1 withheld toy play because the model is missing. | Keep tag for Beta and test one washable toy only if solitary juveniles need enrichment. Dye and collectible variants can wait. | F2.5 park enrichment |
| G10a | Should predators and prey have comparable body masses before an animal can carry another? | D532/L3 names a mass cutoff but gives no common mass calculation. | Use species adult mass and cubic growth scaling on grip attempts so a juvenile and adult can differ without two prey lists. | D532 prey handling |
| G11a | Should two dinosaurs of the same mass be allowed to carry different loads? | L3 names a maximum mass without assigning a lift factor. | Use mass times lift for active aerial carriers only, since wing loading should limit flight separately from a ground jaw hold. | D532 with R02e Pteranodon |
| G12a | Should a carried animal slow its carrier after passing the pickup check? | L3 has a pickup cutoff and no loaded movement rule. | Scale air and water speed by (1 + prey mass/capacity) to the power of minus drag — retain ground movement until ground drag is studied. | D532 prey handling |
| G21a | Can a keeper earn food trust from an item that has no nutritional value? | P6 multiplies a qualifying hand feed — F2.6 gates feeding on hunger and cooldown. | Require positive species-defined nutrition for food trust so an inert pack item cannot farm hearts or bond. | F2.6 taming |
| G25a | Should calm tames respond to a brush between feedings? | F2.6 grants trust for proximity and eligible food — there is no grooming action. | Allow one cosmetic acknowledgement per 40 ticks, with no trust or food gained, to give keepers a quiet hands-on interaction. | F2.6 taming |
| G32a | Should one keeper order several selected animals to move together? | D496 offers three owner orders per animal — B2 is a roster, without a mass command. | Trial one owner-only group move with at most eight animals and no attack target so moving a small group does not become a combat shortcut. | F2.6 handling |
| G37a | Should roof cover affect where a tired dinosaur lies down? | F2.4 defines fatigue and sleep and F2.5 defines rest spacing — there is no scored shelter choice. | Prefer cover only among already reachable resting spots at a scheduled rest, with no additional path search for every sleepy herd member. | F2.4 needs |
| G64a | Should an enrichment ball give small dinosaurs something to push? | F2.5 includes social play — there is no physical keeper-placed toy. | Try one recoverable ball with no hunger, trust or stress payout, so the benefit is a behaviour visitors can watch. | F2.5 social play |
| G65a | Can a keeper temporarily mark a dinosaur so another visitor can identify it? | The tracking beacon is parked at L4 — F2.2 colours are inherited or edited. | Try one owner-applied washable mark, independent of DNA and with a single expiry per animal, for identifying individuals during a transfer. | Tracking beacon backlog |
| G80a | May a keeper write private tablet notes about an individual animal? | B1 records observed facts and B2 lists park animals — neither grants editable notes. | Start with one private note of at most 512 characters per animal, saved on edit, for treatment and breeding records. | Tablet backlog |
| G118a | Should a marine species use body-specific float lines when at rest? | I6 fixes separate swim/wade crossings but does not assign buoyant rest height. | Specify a normalized line per body profile and tune it on Mosasaurus at rest — use 0.5 as a starting test, not a universal waterline. | R02d Mosasaurus |
| G121a | Must an aquatic reptile periodically surface to breathe? | R02d reserves aquatic travel — the plan gives no submerged reserve here. | Plan a species reserve with a return-to-surface threshold and test 600 ticks in a covered pool before settling the value. | R02d Mosasaurus |

## 4. Every improvement item

Each adds to a planned or built feature and changes no decided rule.

| ID | Rule | Package | Cost |
|---|---|---|---|
| M5a | Use a 16-entry FIFO per transient sensory channel, coalescing repeat events on overflow and routing mandatory harm and witness updates through their existing lossless handling. | F2.0/F2.6 | At most 1,600 transient entries per channel for 100 animals, allocated only on use. |
| M7b | Use one validated minimal and one full species example in the F2.0 data tests, including one intentionally invalid key that must give a named error. | F2.0 | Two load-time fixtures and zero runtime work per herd. |
| M10a | At registry load, check that each visible activity has exactly one stable diagnostic name and round-trips once through its display encoding. | F2.0/F2.1 | One pass over activity IDs at load, no entity tick or new packet. |
| M15b | Before a visual ray, reject self, dead or removed candidates and creative or spectator players for survival threat detection, using the existing eligible-player set. | F2.6 | At most one cheap eligibility test per existing candidate and fewer rays, no second scan at 100 animals. |
| M17a | Terminate the existing eye ray at an unloaded section and never cast beyond the D10 sight range. Sight must issue zero chunk-load requests. | F2.6 | One loaded-section test per crossed section only on an existing ray. |
| M32a | Read an older save with trust but no fear or familiarity as one existing trust row with the new fields at zero, and verify two save/load cycles leave its trust unchanged. | F2.6 | One pass over existing keeper records on first load, zero work on later ticks. |
| M56b | For a claimed ground morsel, enter the bite at the existing reachable head-contact boundary and retain arrival through one bite until outside that boundary by 0.5 block. | F2.4 | One distance comparison for each active eater, at most 100 per bite update, no extra path or packet. |
| M64a | Keep one canonical active tag pair, settle a touch once per tick, and clear the pair when either partner unloads, dies or leaves play. Expire an abandoned record within 200 ticks. | F2.5 | At most 50 active disjoint pairs and 50 expiry comparisons per sweep for 100 animals. |
| M68b | Persist the current window's completed sleep ticks and missed-sleep flag once per save. On reload resume the existing D272 60% test without counting unloaded time as sleep. | F2.4 | One counter and one flag per animal, 100 small records, no new client sync. |
| M72b | Cancel one active rank challenge when either participant unloads or leaves the group. Settle zero wins and zero losses in that case. | F2.5 | One check per active pair on departure, at most 50 disjoint contests, no extra save writes on cancellation. |
| M87b | Expose the existing reachable-fill result as open, enclosed or cap reached, plus the number of cells visited, on one clicked herd. Issue zero extra fills for inspection. | F2.5 | One cached summary per herd and one on-demand read, even with 100 animals. |
| M104b | After one genuinely failed follow path while the owner is hidden, hold that failed destination for up to 200 ticks. Clear on renewed sight or a changed destination and retain the approved beyond-18 teleport check. | F2.6 | One transient position and expiry for each blocked follower, at most 100, with fewer paths. |
| M111a | For closing, derive the inner ring from the existing reach between the two scaled bodies and keep the outer approach boundary at least one mover width beyond it, without extending hit reach. | F2.5/F2.6 | Two widths and one boundary calculation per target change, at most 100 active hunters. |
| M115b | When choosing the approved ambush site, test the sight line from up to four existing candidates once at start. Prefer a concealed legal candidate and retain the present fallback when none qualifies. | F2.5 | At most four rays per choosing hunter, 400 if 100 lone hunters choose together; paths remain budgeted. |
| M121b | Extend D2's translation check to ordinary follower cohesion: compare the same 100-member formation at the origin and 10,000 blocks away, and normalize weighted relative offsets by the sum of weights. | F2.5 | One existing neighbour pass, zero extra candidate queries or packets. The translation comparison runs only in tests. |
| M127a | Expose a level counter for waiting, admitted and deferred requests when profiling. Sample once per tick without building a second queue of completed routes. | BH.1/F2.5 | Three counters per level, no per-animal allocation or client packets at 100 animals. |
| M128a | Mark a route dirty once when a changed collision block intersects its next segment within 8 blocks, then request the replacement through the normal budget. Coalesce repeated edits in the same tick. | F2.5 | Up to 100 nearby active segments checked per edit burst, at most one dirty bit per route, no immediate solve. |
| M131a | Let an operator preview one existing pose on one selected test animal for at most 200 ticks, with explicit release, no effect on AI, no persistence and no new clips. | F2.1/F2.3 | One short-lived override for the watched animal, zero extra checks on the other 99. |
| M133b | For one operator-watched animal retain up to 12 sensory events for 40 ticks, with channel, source category and actual result. Stop collecting as soon as inspection ends. | F2.1/F2.6 | Twelve short records per watched animal, none for the unobserved herd. Send only on inspection. |
| M135b | For one operator-selected animal, pin one destination and add the next three accepted nodes and any corner cut to the existing cursor display. Clear the pin on unload. | F2.5/BH.1 | One watched route and at most four diagnostic positions per request, no herd scan or saved pin. |
| B1b | Use one generation for each species-data reload and replace derived movement lookups once before clients receive the resolved values. | M0.B00 | One replacement per changed species, zero per-animal polling. |
| B2b | Cache each resolved cosmetic variant for one reload generation and fall back to the validated base appearance with a named error if the override is broken. | M0.B00 | One lookup per variant load and zero per-animal polling. |
| B19b | Keep the existing species energy maximum authoritative on the server, and retain the remaining regeneration pause and energy across reload, and a rejected action spends zero and cannot restart the pause. | F2.4 | Two small values per active dinosaur, at most 100 restorations on load. |
| B20b | Use one active transport transition per animal, and resolve an unavailable request to a supported transport before entry, sample contacts after motion and rebuild transient latches on load. | F2.1 | One enum, one ownership test per active body and at most 100 resets on load. |
| B23a | Allow a node step only when its collision-top rise passes the motor's actual step limit (one block on the reference walker), and reject an unsupported centre when no valid foot support remains. | F2.1 | Bound the checks to the cells already visited by each budgeted node. No second search. |
| B24a | End a failed bed approach after at most 300 behaviour updates and clear incompatible requests on motion, injury or boarding so a settled animal stops and an interrupted animal wakes. | F2.4/F2.5 | A counter and predicate on each existing rest update, at most 100 checks. |
| B41b | Before species data resolves, use the normal water-contact test for one tick and then reevaluate with the animal's height. | F2.1 | At most one deferred comparison per newly loaded animal, or 100 on a herd load. |
| B51b | Validate every enabled medium price as finite and positive, cache the water-to-ground cost difference per profile, treat a closed medium as impassable and keep demo profiles out of runtime species lookups. | F2.1/M0.B00 | One check per configured edge type on reload. Up to one cached cost read per visited node. |
| B53b | Try the nearest valid start and use half the current footprint as goal tolerance, and cache wet and dry fit separately for one search. | F2.1 | One bounded start check and two cache kinds per budgeted search, independent of total herd population. |
| B58b | Mark impossible approaches ineligible before ranking, and keep a stationary hold distinct from cover, and a zero weight must never win. | F2.5 part B | At most eight eligibility checks per lone hunter decision, with no pack member scan. |
| B61a | Reuse an unchanged goal, and flag its remaining path when an edit intersects an eight-block corridor, and consume the flag inside the existing path quota. | F2.5 | At most two new fallback starts per herd per tick. Index remaining sections to avoid 100 full path scans on each edit. |
| B62a | Give each active path request one generation and discard a completion after the goal, world or owner changes. | F2.5 | One integer per requesting dinosaur, at most 100 comparisons on a herd-wide reset. |
| B63b | Record each failure’s expansion count, distance limit and termination reason, charging any 256-node diagnostic to the existing allowance and caching a certified closed non-food goal for 40 ticks alongside the 600-tick food exclusion. | F2.5 | At most two admitted herd fallbacks per tick. No additional flood fill for each of 100 animals. |
| B64b | Use the existing progress watchdog and live-only path state, clear it on reload and reset the failure timestamp on a resubmit, and show decaying diagnostic pressure separately from D2's failure count. | F2.5 | One timestamp and pressure value per active follower and no saved route. |
| B81b | For that snap, check the full movement box and centre support on the same tick, and if either fails, keep the old position and retry within the existing quota. | F2.5 | One bounded fit check per admitted snap, up to 100 only if every member reaches the final rung together. |
| B108a | Compare each declared attachment's transform before and after hierarchy collapse, failing the asset check if any required socket is lost. | F2.3 asset import | One comparison per socket during conversion. Zero runtime cost for 100 dinosaurs. |
| B111b | Extend the asset audit to reject a misspelled state/signal name once per asset generation, and clear the report when a corrected pack reloads. | F2.3 | One validation pass per changed rig and zero per-animal checks. |
| B113b | Give an active authored strike first claim on its named limb for the clip duration, releasing the claim on interruption or normal exit. | F2.3 | One ownership bit per active chain. No extra pose pass for a 100-animal herd. |
| B114b | Apply the existing species idle cooldown before drawing another long-interval flourish, and test one quiet animal over a 1,200-tick window. | F2.0/F2.3 | One existing idle timer per animal, no new scan for a group of 100. |
| B115b | Let dependent layers reuse one gait phase and restart edge per tick, easing requested playback speed by 0.2 of the error on each update. | F2.3 | One phase per visible animal and one scalar blend per dependent layer. No new server work. |
| B118b | For each repeated effect use one start, one stop and a stale expiry, and cancel immediately on removal, and make a one-shot emit only once at its resolved socket. | F2.3 | At most one small timer per active effect, with zero work after removal or expiry. |
| B122b | Admit at most one invitation call per animal per 40 ticks and one investigation call per 100 ticks, and phase invitation eligibility by animal ID without dropping an admitted species call (D349). | F2.3/F2.5 | One timestamp per active caller and one check on an existing play event, no extra neighbour scans. |
| B123b | Within D397’s existing 16-block reset, smooth medium changes, cap catch-up at four ticks and bound per-species gait playback above a small movement dead zone. | F2.3 | One comparison and clamp per visible gait update, at most 100 with all animals visible. |
| B125b | Use signed travel for the existing walk when backing steadily, and let the support-step solver win at weight 0.5 and use a turn dead zone around ±1.5°/tick. | F2.2/F2.3 | One dot product and two comparisons per visible animal, with no reverse clip requirement. |
| B127b | Keep the existing warning pose on the upper body during a slow walk above 0.015 blocks/tick, fading it out at the species run threshold. | F2.3 | One gate per visible warning animal and the existing blend, no new server evaluation. |
| B130b | Send one changed stance or activity value per tracking update, and initialize a new observer with current stance without replaying the previous transition. | F2.1/F2.3 | At most one changed-state record per animal per update. No per-bone broadcast for 100 tracked animals. |
| B131b | On the selected diagnostic animal only, record the last pass to write each watched bone channel and report the first conflicting write. | F2.3 | One selected animal and one bounded watch, with zero extra work on the other 99. |
| B132b | Allow one optional folding hock and a per-limb reach envelope or disabled reach, keeping the two-link default and the authored sole angle. | F2.2 | One extra joint solve only for eligible visible three-link legs inside D393's bands. |
| B134b | Allow one limb of a support pair to start a turn step at once and retarget a landing by at most half the remaining error per solve, and scale lift down for short steps. | F2.2 | One extra interpolation per swinging foot inside the active leg band, zero for distant legs. |
| B137b | Clamp off-axis pitch to the available neck range, choose the nearest equivalent yaw across ±180° and stabilize the head against one sample of body bob. | F2.2 | One angular clamp per visible neck link within the chain tier. No new collision scan. |
| B146b | Invalidate one species' cached textures and dependent pose data on asset reload, and release per-entity references on removal or level change. | F2.2 | At most 100 released references for a 100-animal unload. No per-frame rebuild. |
| B150b | On an invalid optional-part bound use the last valid posed-body bound for one frame and rebuild before the next cull, retaining the 204,800-block³ limit. | F2.2 | A fallback lookup on invalid input only. Reuse the same tick’s bound for all passes. |
| B156b | Phase the first cold exhalation by entity ID, and compare 56 calm and 34 active ticks without changing D500's between-jaws location. | F2.3 | A local deadline per nearby animal. No server particles or synchronized herd-wide burst. |
| B160b | Suppress repeat reports of the same bone crossing in one client tick, and preserve distinct crossings by different body parts. | F2.3 | One last-contact bit and tick per watched bone, read only for visible animals in water. |
| B163a | Reject ripple centres on dry or covered cells, share a 16-spray-per-tick client budget nearby, and expire idle effect records after 100 ticks. | F2.3 | At most 16 new spray particles per client tick for 100 swimmers. No per-chunk simulation grids. |
| B164a | Expire idle records for the standard particle path after 100 ticks and clear all tracked emitters on client level change. | F2.3 | One expiry per active emitter, zero retained records after leaving a 100-animal enclosure. |
| B168b | Resolve a missing optional hit locator to its nearest valid ancestor or the parent centre and record one warning per rig generation. | F2.1 | One precomputed fallback per part, no pose reports from 100 viewing clients or animals. |
| B173b | Deduplicate impact presentation by projectile identity and one impact sequence within the existing tracking event, and use the real projectile for damage. | F2.6/F2.3 | One local seen flag per visible projectile, zero additional packets per droplet. |
| B184a | Select one animal and one pass, record at most 1,500 ms of target and solved positions, and show the input, pin and resulting joint only for the selected limb. | F2.1/F2.3 debug tools | One short opt-in client buffer regardless of whether one or 100 animals are present. |
| B186a | Count camera and shadow submissions separately and log each distinct refusal once per asset reload, then clear both counters between captures. | F2.2 diagnostics | Two aggregate client counters and a set of distinct reasons, never 100 identical warnings. |
| G2a | Read repeated entries as explicit weights in eligible palette pools and pick 1 entry once when creating the appearance. Report an empty pool before accepting the pack. | F2.2 appearance | 100 fresh clones require 100 selections per affected pool — existing adults do no work. |
| G4a | Check a preset at both gene-range endpoints and report the actual resulting value for each clamped or quantized input before publishing the profile. | F1.5 gene editing | Pack reload only, zero extra ticks or packets for 100 adults. |
| G5a | If one parent lacks a previously introduced optional locus, use the species default for that parental contribution exactly once when writing the offspring genome. | F2.5 breeding | At most one lookup per missing locus at conception among 100 adults — store only the offspring result. |
| G7a | Version the expression map, check indexes 15 and 16 explicitly, and key saved colour draws by stable layer ID when repacking would change a live animal. | F2.2 appearance | One pass per affected genome on upgrade — zero steady-state work for 100 animals. |
| G7b | Build a generation trace only when diagnostics are enabled — at the normal setting allocate zero trace records per hatch. | F1.9 hatching | 100 hatches allocate zero traces — existing adults are untouched. |
| G9a | On an accepted maximum-health change preserve the current health fraction once, with zero health remaining zero. | M0.B00 species data | At most 100 recalculations on reload — no new ticking or packets beyond changed health. |
| G17a | Parse all sections of a movement profile before replacing the last valid profile, and retain that profile on one malformed field. | R02d/R02e movement data | One extra temporary table on pack reload and no extra animal ticks. |
| G41a | Check the intended victim first and deduplicate by parent UUID before applying the existing one-hit-per-clip rule — reject any path to the nearest part that crosses a solid obstruction. | F2.1 species core | One dedup set per active strike and at most two short loaded-only clearance rays per candidate — no idle animal scans. |
| G42a | Use the species spit reach as a strictly positive maximum — if the server cannot resolve the mouth position or a clear path, cancel that attempt. | F2.6 Dilophosaurus | One range check and up to one loaded-only ray per attempted spit among 100 animals. |
| G44a | Save one authoritative remaining cooldown end time for a committed spit, and derive the view from that value after load without firing again. | F2.6 Dilophosaurus | One timestamp per cooling-down animal and an update on change only, with zero idle projectile traffic. |
| G45a | Sweep from the previous position to the proposed position, truncate at the first solid block, then accept the nearest valid victim before that point. | F2.6 Dilophosaurus | One bounded segment query per live shot per server tick — idle animals cost zero. |
| G45b | If an impact depends on launch speed, save that speed once and compare the damage before and after one chunk unload — use fixed damage for ordinary spit. | F2.6 projectile persistence | One scalar per applicable live shot, zero work for a paddock with no shots. |
| G46a | Use I8 for safe config startup — add a combined case that sets both fire and block damage off, then loads an active attack and asserts zero world edits. | F2.6 Dilophosaurus | Two checks per attempted impact only — 100 animals without a live shot perform none. |
| G60a | Restore one captive by UUID only when both living entities have loaded in reach — otherwise clear the pending attachment without forcing either chunk to load. | D532 prey handling | One local rebind per restored pair, at most 50 disjoint pairs in 100 animals, with no periodic world search. |
| G81a | Give the tablet a readable-font option and show an unread mark only when at least one previously unknown fact is recorded. | Tablet backlog | Local font selection and one changed observer entry per new fact — no park-wide updates. |
| G83a | Add one operator-only preset inspection action that displays the actual species-clamped result and leaves the selected animal and survival inventory unchanged. | F1.5 Sequencer diagnostics | One calculation per operator request and no scanning of the other 99 animals. |
| G90a | Deduplicate the same animal, sound slot and action occurrence within 20 ticks while allowing a distinct deliberate call and calls by other animals. | F2.3 species audio | One lookup per attempted repeat — at most one bounded stamp per active slot and animal, with no periodic broadcast. |
| G91a | Set a measured upper bound for a login projection, split it into chunks of at most 64 KiB, and reject an over-length declared chunk before allocation. | M0.B00 cross-loader sync | No periodic traffic for 100 existing animals — at most 64 KiB temporary payload per chunk per joining client. |
| G98a | For F2.3’s existing data-defined idle pool, resolve each listed clip at resource reload, name a missing clip once per species and send zero per-tick animation strings. | F2.3 animation bindings | One shared table per species on reload and one lookup per action transition at 100 animals. |
| G100a | At reload, detect two resources claiming one logical species, log both IDs once and reject the conflict before publishing a map. | M0.B00 species data | One map pass per reload and zero extra work per tick at 100 animals. |
| G100b | Keep one documented sample outside the loadable species set and test that it contributes zero registered species. | M0.B00 pack format | One reload assertion — zero animal or network work. |
| G100c | Validate referenced items and attack IDs together before publishing a species or variant, and report its ID and offending reference. | F2.1 species data | A lookup per reference on reload — zero extra per-animal work. |
| G100d | Apply an ordered genetic pack as one validated result — one failed layer leaves the previous published set intact and emits one diagnostic. | Post-Beta data-pack genetics, D30 | One staging copy per reload — zero per-tick cost for 100 adults. |
| G100e | Isolate a rejected optional appearance variant from its valid base species — omit that variant, name it once, and verify the base can still hatch. | F2.2 appearance | One validation pass on reload and no extra tick work for 100 animals. |
| G101a | Reject an unsupported gene-pack version before merging it and show the pack ID once — ordinary species data and existing genomes stay readable. | Post-Beta data-pack genetics, D30 | One check per opened pack and zero work per ticking animal. |
| G102a | Round-trip one DNA item, one saved animal and one stored egg after a component-format change — require each to retain its species, quantity and private state. | F1.9 save compatibility | Three upgrade fixtures and one conversion per old record, with no repeated herd work. |
| G102b | Put new private component fields under one namespaced container and round-trip an unknown neighbouring field unchanged. | M0.B00 save compatibility | One container lookup at load/save — 100 loaded adults do no ongoing work. |
| G132a | Stop a look or clearance ray at the first unavailable chunk and return unknown — assert zero requested chunk loads for 100 animals facing the simulation boundary. | F2.0 sensors and F2.1 combat | One loadedness check per crossed chunk — zero forced loads and no saved data. |
| G133a | Record separate server phase and navigation timings with smoothing coefficient 0.025, updated once per measured phase, and expose readings only in diagnostics. | BH.1 performance | One multiply and add per timed phase, independent of the number of idle animals — measure overhead in the 100-animal run. |
| G134a | Round-trip each registered persistent component once on entity unload/load and verify metadata publication does not recreate an already attached component. | F2.1 entity lifecycle | Linear only in saved components on those 100 saves, with zero extra idle updates. |
| G148a | Key roster records by dimension and animal UUID and update at spawn, transfer, unload or death — opening the roster must load zero animal chunks. | Tablet B2 backlog | At most one entry per park animal, 100 entries for 100 animals, and no idle polling. |
| G149a | Quantize presentation-only motion to 0.005, rotation to 0.1 degree and stamina to 0.5 before dirty comparison — retain full server precision. | BH.1 entity sync | At most one comparison per field already sampled — 100 still animals send no changed-field packets. |
| G153a | For any later stored-animal release, admit one UUID only after the destination accepts it — if that fails, retain exactly one stored record. | D532 prey handling, only if a transport stores an animal | One transaction per attempted release, no recurring cost for 100 active animals. |
| G154a | When an egg ID or format changes, migrate its species, genome and incubation progress once — verify a nearly hatched egg yields exactly one original offspring. | F1.9 eggs and hatching | One migration per old egg, zero adult tick or sync cost. |

## 5. Later items, by package

- **Mosasaurus and water (R02d)** (12): M118b, B44b, B45a, B46a, B48a, B55a, B128b, B140a, B158a, G118b, G119a, G120a
- **Pteranodon and flight (R02e)** (39): M116a, M117a, M123a, M124a, B4a, B11a, B12a, B30a, B31a, B32a, B33a, B34a, B36a, B38a, B39a, B42a, B43a, B50a, B56a, B60a, B83a, B86a, B120a, B124a, B139a, B152a, B155a, B161a, B162a, G85a, G122a, G123a, G124a, G125a, G139a, G159a, G167a, G169a, G170a
- **Riding (D487)** (23): M52a, M106a, B21a, B77a, B84a, B89a, B90a, B91a, B95a, B97a, B98a, B99a, B100a, G68a, G86a, G87a, G88a, G126a, G127a, G150a, G155a, G166a, G173a
- **Prey handling (D532)** (14): M38a, B9a, B10a, B68a, B69a, B73a, B74a, B75a, G10b, G35a, G59a, G81b, G160a, G171a
- **Tablet and tracking beacon** (13): B96a, B101a, B102a, B103a, B106a, B107a, G66a, G67a, G77a, G78a, G79a, G80b, G104a
- **Other later packages** (11): B133b, B136b, B185a, G16a, G36a, G91b, G94a, G95a, G142a, G154b, G156a

## 6. Items that wait for art

| ID | System | Art, clip or sound that does not exist |
|---|---|---|
| M38b | Owner’s relationship page | The animated in-hand tablet model required by B1/design D9. Art list line 2209 records tablet sprites, and does not list that completed model. The proposed relationship page waits with the tablet. |
| M65b | Enrichment toys | A pushable, dinosaur-scale paddock enrichment ball model and texture. The Art list has no entry or supplied asset for that object. Toy play waits for the asset and M65a. |
| M115c | Hiding, creeping and holding position | A stealth crouch/hold for the raptor or Dilophosaurus to sustain a freeze in cover. Design D4 records that the required concealment/still poses do not exist. The Art list's missing raptor crouch-then-leap (line 515) is a separate transition. The extra styles wait. |
| M123b | Cruise altitude and smooth flight routes | Pteranodon takeoff and sustained flight clips with readable wing clearance. The Art list R02/D484 row groups the species' assets as “check per species” and supplies no verified ready clips for these states. L2 waits for them. |
| M124b | Landing approaches | Pteranodon landing flare and ground-contact clip. The Art list R02/D484 row supplies no confirmed ready clip for that transition. L2 makes touchdown design contingent on it. |
| B43b | Skimming and plunging from flight | Pteranodon dive splash at the crossing point. The R02e backlog identifies missing splash art. Use the F2.3 ring and splash family. |
| B46b | Breaching at the water surface | Large aquatic breach splash and ring. R02d backlog, “Breach splash” identifies missing splash art and a candidate jumping clip to check. |
| B68b | Grasp reach and catch selection | Predator grab-contact clip with both participating bodies visible. D516/D532 reserve contact animation for the artist, and the backlog records that no species has the clip. |
| B74b | Throwing prey and setting it down | Predator throw-contact clip, with a distinct release frame. D516/D532 and the unassigned prey-handling backlog record that no species has one. |
| B75b | Rendering the grip, held pose and digits | A predator-specific sustained jaw hold and matching suspended prey pose. D516/D532 say no species has an artist-made prey-contact clip. |
| B77b | Saddling, boarding, seats and safe dismount | Second passenger locator and fitted passenger pose, if a two-seat species is approved. The art list has no second-seat rig. |
| B79b | Mounted storage and inventory access | Saddle chest or pannier attachment for the selected mount, if storage is approved. The art list has no mount chest fit. |
| B97b | Passenger pose, head limits and handholds | Fitted keeper riding idle and left/right lean poses for the three D487 saddles, distinct from the species locomotion clips. |
| B124b | Wingbeat phase and airborne poses | Pteranodon flight clip set required by D392: idle, walk, takeoff, flap, soar, land, dive, fall and air death. The R02e backlog confirms the model, skins and sounds exist. The package waits for the clips. |
| B141b | Pupil travel, mood and saccades | A movable, separately addressable pupil on the trial dinosaur. The paper explicitly records that this art is missing. |
| B142b | Blink timing and eyelids | JP Tyrannosaurus female and male closed-eye texture layers (art list lines 245–246). The JP blink waits for them. |
| B152b | Wing membrane folding and ripple | A Pteranodon membrane with named spar and fold supports. The R02 art row requests its model but does not specify these anchors. |
| B156c | Visible exhalation in cold air | Foggy breath puff, art list line 1438. The planned effect waits for its sprite. |
| B157b | Sleeping nose bubbles and sleep cues | Zzz and sleeping-bubble sprites, art list F2.3 sleep-effect rows. |
| B160c | Hull wakes and entry/exit ripples | Water ripples and splash ring, art list F2.3 lines 1468–1469. |
| B162b | Wingtip trails | Wingtip trail ribbon for Pteranodon, if flight testing warrants it. Art list line 1454 covers arm and tail swipe trails only. |
| B170b | Visible wounds and the keeper's injury readout | Body wound and scar decals. Art list lines 1443–1444 mark the bite, bruise and scratch wounds and healed bite/scratch marks missing. |
| B171b | Projectile materials, billboards and effect curves | Dilophosaurus spit projectile blob and hit splash, art list lines 820–821. |
| B182b | Dyed plush animals and play objects | One dinosaur-safe play-toy model. The paper after B2 explicitly records the missing model. The plan has no species plush model. |
| G25b | Held touch, brushing and gesture feedback | A keeper brush-contact response clip for the chosen pilot dinosaur — the Art list has no species grooming-response clip. Gate the visible response on that clip. |
| G36b | Animal-made scale piles and occupancy decoration | One to four piled shed-scute stages for the chosen dinosaur, if the nesting team selects shed material. The Art list has no shed-scute pile — visible occupancy dressing waits for that asset. |
| G59b | Grabbing prey, grip stance and load attachment | A prey-hold pose and jaw or foot grip locators for the first approved carrier — these have no D532 asset entry in the Art list. Physical prey attachment waits for them. |
| G64b | Plush enrichment toys, recipes and play physics | A recoverable paddock enrichment ball, with a placed entity model and item sprite — the Art list contains no enrichment-ball entry. Gate the toy trial on these assets. |
| G65b | Applying, washing and fading animal paint | A removable animal paint-mark overlay and applicator item sprite for the pilot species. Neither is an animal-paint asset on the Art list — the marking trial waits for both. |
| G77b | Observer-specific field discovery and completion | The animated in-hand tablet model required by B1/design D9. The Art list names tablet parts at F1.12, but contains no approved animated guide model — the guide waits for the artist’s model. |
| G104b | Optional minimap species icons | A dinosaur species marker sprite set sized for the selected minimap provider. The Art list has no provider-specific map icons — the integration waits for them. |

## 7. The systems

## Mind and behaviour

### M1. Brain phases and action lifecycle

- **Rows:** 1, 5, 7, 26, 464 (5 rows).
- **What it is:** The server orders stimulus integration, action selection, movement and cleanup so an interrupted action can release its resources. The server runs an eleven-phase mind in the entity AI step with an empty vanilla brain. Each think integrates sight, sound and faculties, hurt, kindness, hand contact, bucks, witnesses and urges before search, per-contact response, settlement and eviction. The winner starts, receives a target briefing, ticks and reports results until replacement stops it and clears its poses and movement. (FaunaBase.java:632,647 · Phase.java:3 · Knowledge.java:617,1058,1493 · KnowledgePass.java:15 · Drive.java:7 · Behavior.java:5)
- **In the paper today:** §2 verdict “Does a fixed order decide between activities that can both run (a threatened animal flees before it eats)?” · design D1 · I8 · design D3.
- **What Nublar has for the same job:** Planned, F2.0 (BL 3195–3213): CORE runs throughout and the highest eligible of nine activities takes control. Each activity has memory-based start and stop conditions.
- **Verdict on merit:** **Nublar better**. Keeper-visible priorities and timers that survive a reload matter more than replacing a working activity stack with eleven phases.
- **Ruling in the way:** Pathfinding report §6 and AI comparison C2 retain the activity ladder and Java behaviour. Keep the ordering because a fleeing juvenile must reliably yield its meal.
- **Proposals:**

  - a. **Already in the plan** — F2.0 starts and stops activities from memories. F2.5 keeps steering between decisions, design D1 processes player events in arrival order, and I8 prevents a replayed hit after reload. (Take now 5, 7, 26, 464.)

- **Cost and risk:** At 100 active animals full-rate movement can run 100 times per tick while sensors remain staggered. Keep decisions server-side, clear the interrupted target and pose, and never replay a pending hit after a reload.

### M2. Elapsed animal time

- **Rows:** 2, 434 (2 rows).
- **What it is:** Some timers advance from world time across unloading, while others advance only when the animal thinks. A saved age and last world tick advance timers across unloading without replaying unseen events. At the 2-to-8-tick distance boundary an evaluation-counted dwell or smoothing rise takes four times as long in world time while tick-based decay and absolute deadlines keep their rate. (MindClock.java:9 · FaunaMind.java:1595 · FaunaTicker.java:95 · Arbiter.java:54)
- **In the paper today:** §2 verdict “Optimization. Is work spread over ticks and by distance?” · design D8 · design D3.
- **What Nublar has for the same job:** Planned, F2.4 BL 4838 and BH.1 BL 7004: use elapsed game time with capped catch-up, and keep distant needs, growth and breeding at normal speed.
- **Verdict on merit:** **Nublar better**. The same animal should not need four times longer to settle because the nearest player crossed a distance threshold.
- **Ruling in the way:** none. Use the elapsed game clock so resting duration is consistent across the player-distance boundary.
- **Proposals:**

  - a. **Already in the plan** — F2.4 BL 4838 and BH.1 BL 7004 explicitly keep biological timers on game time, with bounded catch-up and normal distant needs. (Take now 2, 434.)

- **Cost and risk:** One saved elapsed-time anchor per animal, 100 for a full herd. Server arithmetic on load does not replay unseen events. Moving between distance tiers or relogging must not reset sleep or path deadlines.

### M3. Staggered thinking and distance tiers

- **Rows:** 3–4 (2 rows).
- **What it is:** Nearby animals make decisions more often, while expensive sensor and needs work is distributed across ticks. Identity runs each active tick and a UUID offset modulo 20 spreads sight and needs refreshes across a second. Knowledge through route following run every 2 ticks near players and every 8 beyond max(48 blocks, half simulation range). (FaunaTicker.java:92 · FaunaTuning.java:4 · FaunaTicker.java:97)
- **In the paper today:** P20 · I5 · design D8 · §2 verdict “Optimization. Is work spread over ticks and by distance?”.
- **What Nublar has for the same job:** Built: HerdMoveControl staggers herd steering by entity ID. Planned, F2.0/F2.6 and design D10: phase the first awareness roll, then roll every 200 ticks or every 20 inside twice personal space.
- **Verdict on merit:** **Same**. Spreading a second of sensor work helps both designs, but halving a distant animal's apparent memory speed would change the exhibit.
- **Ruling in the way:** none. Keep biological deadlines independent of the chosen sensor phase.
- **Proposals:**

  - a. **Already in the plan** — F2.6/design D10 phases first detection by ID. BH.1 preserves normal needs, growth and breeding at a distance. P20 already supplies the distance margin. (Take now 3.)

- **Cost and risk:** With 100 evenly phased animals, a 20-tick refresh averages five per tick; identical phases still bunch. No extra client or save fields. Use elapsed biological time so moving the player over a boundary cannot alter hunger or sleep.

### M4. Collapsed animals

- **Rows:** 6 (1 row).
- **What it is:** An incapacitated animal stops acting immediately and its brain remains suspended until recovery. Entering the downed state collapses the action once and suspends all mind phases until recovery. (FaunaTicker.java:109 · FaunaMind.java:613)
- **In the paper today:** P18 · design D12.
- **What Nublar has for the same job:** Planned, F2.6, P18/design D12: an off-by-default switch lets an eligible tame collapse ahead of the killing hit. Actual deaths follow D535.
- **Verdict on merit:** **Same**. An optional recovery window protects a prized tame without preventing ordinary park deaths.
- **Ruling in the way:** none. Keep P18's optional recovery because a keeper can choose the park's death rules.
- **Proposals:**

  - a. **Already in the plan** — P18/design D12 is the approved optional tame collapse in F2.6.

- **Cost and risk:** At most 100 animals can react to one keeper's input. Validate actor, range and cooldown on the server, persist only earned or ordered state and send feedback only to its intended recipient.

### M5. Stimulus inboxes

- **Rows:** 8 (1 row).
- **What it is:** Separate bounded event queues bridge the gap between a stimulus arriving and the mind's next update. Each gameplay event queue holds 16 entries and drops its oldest entry when another event of that type arrives. (Perception.java:25,198 · SenseTuning.java:47)
- **In the paper today:** design D1 · design D10.
- **What Nublar has for the same job:** Planned, F2.6: design D1 keeps a lossless witness incident queue and D10 keeps one pending noise slot per animal. Neither sets a general bounded inbox for other disposable stimuli.
- **Verdict on merit:** **Theirs better**. A bounded event inbox keeps a crowded feeder or a rapid burst of block changes from monopolising the next animal update.
- **Ruling in the way:** none. Reserve the stricter lossless path for compulsory harm so a burst of low-value events cannot erase an injury.
- **Proposals:**

  - a. **Improve** — Use a 16-entry FIFO per transient sensory channel, coalescing repeat events on overflow and routing mandatory harm and witness updates through their existing lossless handling. Package: F2.0/F2.6. Cost at 100: At most 1,600 transient entries per channel for 100 animals, allocated only on use. (Take now 8.)

- **Cost and risk:** At 100 animals × 16 slots, each transient channel holds at most 1,600 pending records. No client or save payload. Preserve authoritative harm under a flood of disposable footfalls.

### M6. Species repertoires and optional brain faculties

- **Rows:** 9–14, 458–460, 462 (10 rows).
- **What it is:** Each animal class composes the drives and social faculties it can actually run, including ground-only, flying and social variants. Construction creates one drive, behaviour and handoff for each enabled recipe after species additions, removals and capability filters. Hobgobbler adds chests and beckons for Loaf and Perch, Terror adds beckons and Pilfer, and Speed Stinger uses the unrideable base. Dead in the ten shipped species, a separate grazer nature builds a reduced repertoire. Unused in the shipped hosts: faculty inventory accessor (#458), grazer factory accessor (#459), catalogue inspection accessor (#460), nature replacement hook (#462). (Nature.java:93 · Pursuit.java:7 · DragonNatures.java:24 · Natures.java:144 · Natures.java:108 · DragonNatures.java:54)
- **In the paper today:** §2 verdict “Entity code. Can a pack add a new creature with species data alone?” · §2 verdict “Data. Can a pack tune AI curves and animation bindings, not only species values?”.
- **What Nublar has for the same job:** Built: SpeciesData and SpeciesReloadListener resolve registered species from checked data. Unknown keys or invalid values fail validation (species reference, “Keys”). Planned, F2.0: share one activity ladder and read species behaviour values.
- **Verdict on merit:** **Nublar better**. Excluding irrelevant hunting or flying behaviours is valuable, but six Beta dinosaurs can share a ladder without a second plug-in runtime.
- **Ruling in the way:** Pathfinding report §6 and AI comparison C2 retain the activity ladder and Java behaviour. Keep the ordering because a fleeing juvenile must reliably yield its meal.
- **Proposals:**

  - a. **Not for Nublar** — A second plug-in brain and its unused repertoire accessors would duplicate the common dinosaur ladder for every new species.

- **Cost and risk:** Validate per species on load, then read one resolved value per user of it. A herd shares its species records. No per-animal packets or player-written config during play.

### M7. Species profile files and authoring examples

- **Rows:** 15, 416–417 (3 rows).
- **What it is:** A species resolves a named profile with explicit defaults and can use a template as an authoring aid. An entity supplies its species or variant profile, reloaded by ID with defaults on a miss and underscore templates excluded. Dead at runtime, the underscored template demonstrates six full trait bands, eight neutral movement styles, one zero-intensity relation and example courtship checks. Each of ten body types selects a mind profile and repertoire so that a night-active animal can lack night vision and a ground hunter can lack every air option. (SpeciesProfiles.java:32,67 · SpeciesProfile.java:22 · SpeciesProfiles.java:69 · species/_template.json:traits, movement.styles, relations, taming · DragonNatures.java:54 · SpeciesProfiles.java:32)
- **In the paper today:** §2 verdict “What happens to a bad species file?” · §2 verdict “Entity code. Can a pack add a new creature with species data alone?” · §2 verdict “Data. Can a pack tune AI curves and animation bindings, not only species values?”.
- **What Nublar has for the same job:** Built: SpeciesData and SpeciesReloadListener resolve registered species from checked data. Unknown keys or invalid values fail validation (species reference, “Keys”). Planned, F2.0: share one activity ladder and read species behaviour values.
- **Verdict on merit:** **Nublar better**. Named validation failures and a stable, registered species record let a pack author diagnose the wrong dinosaur behaviour before stocking the park.
- **Ruling in the way:** AI comparison C2 keeps behaviour in Java, and D30 fixes the gene-to-effect mapping. Keep both: a checked species example can still show every supported data field.
- **Proposals:**

  - a. **Already in the plan** — M0.B00 species validation and the species reference bind a registered entity type to one checked profile. BL 3213–3256 adds behaviour values to that record. The species reference and six shipped Beta records already give working authoring examples; the following test fixtures are an additional validation measure. (Take now 15, 416–417.)
  - b. **Improve** — Use one validated minimal and one full species example in the F2.0 data tests, including one intentionally invalid key that must give a named error. Package: F2.0. Cost at 100: Two load-time fixtures and zero runtime work per herd.

- **Cost and risk:** Validate per species on load, then read one resolved value per user of it. A herd shares its species records. No per-animal packets or player-written config during play.

### M8. Gene-scaled behaviour values

- **Rows:** 16–18 (3 rows).
- **What it is:** A sheet converts gene or trait inputs to behaviour values, with derived inputs and fallback defaults. A scalar or low/high line resolves against a bound trait with species override before the shared sheet and finally the Java default. Caller-supplied readings such as guardedness use clamped input, missing inputs use 0.5 and integer results round. The mind can scale a line with one of six normalized genome stats, but no shipped mind line uses that input. (MindSheet.java:101,117,135 · MindValue.java:69 · MindValue.java:69,82 · MindSheet.java:203 · MindSheet.java:203,225)
- **In the paper today:** I3 · P21 · P24 · P25 · P26 · design D5.
- **What Nublar has for the same job:** Planned, F2.0, D30/D173 and P21/P24–P26 (design D5): the Java effect chooses its gene and curve, config supplies the endpoints, clone variation is ±5%, and intelligence starts at the species midpoint.
- **Verdict on merit:** **Same**. Editable endpoints give species distinct reactions while a known gene still predicts the behaviour of its offspring.
- **Ruling in the way:** D30 keeps gene effects in Java with data endpoints. Keep it so the Sequencer can explain the effect of each edit.
- **Proposals:**

  - a. **Already in the plan** — I3/design D5 already specifies low/high config values, fixed gene readers and rebuild after a config change. (Take now 16.)

- **Cost and risk:** Validate per species on load, then read one resolved value per user of it. A herd shares its species records. No per-animal packets or player-written config during play.

### M9. Individual temperament

- **Rows:** 19–24 (6 rows).
- **What it is:** Six correlated temperament traits distinguish individuals and influence how strongly they pursue different activities. Six stable 0–1 personality draws regenerate from UUID and profile identity, independently of parents. Bravery, energy and sympathy start from independent salted draws and midpoint shaping uses exponent 0.6 for extremes or 1.667 for central dominance. Aggression mixes 40% independent draw with 60% of mean energy and bravery times one minus sympathy. (Temper.java:15 · Seeds.java:26 · Temper.java:15,57 · TemperTuning.java:10)
- **In the paper today:** P21 · P24 · P25 · P26 · design D4 · design D5 · §2 verdict “Individuality. Can inherited, editable genes change temper or rank?” · §3.5 “Personality from the animal's ID”.
- **What Nublar has for the same job:** Planned, F2.0, D30/D173 and P21/P24–P26 (design D5): the Java effect chooses its gene and curve, config supplies the endpoints, clone variation is ±5%, and intelligence starts at the species midpoint.
- **Verdict on merit:** **Nublar better**. Inherited aggression and stress tolerance make selective breeding legible to a keeper comparing two offspring.
- **Ruling in the way:** D173 and P25/P26 make behavioural variation depend on inspectable genes. Keep that link so offspring can resemble their parents.
- **Proposals:**

  - a. **Already in the plan** — D173 and P24–P26/design D5 settle inherited aggression, clone spread and the intelligence baseline.
  - b. **Not for Nublar** — A second hidden, UUID-seeded temperament would make editing or breeding for the same stat produce unexplained results.

- **Cost and risk:** Validate per species on load, then read one resolved value per user of it. A herd shares its species records. No per-animal packets or player-written config during play.

### M10. Activity names and diagnostic IDs

- **Rows:** 25, 461 (2 rows).
- **What it is:** A named activity catalogue translates internal pursuit selection into an identifier that diagnostics can display. The catalogue has 25 pursuits but only 24 built-in activity IDs, with extensions up to 255 and Sniff displaying as no activity. Dead in the shipped hosts, the extension hook admits new unique activity names up to 255 total, but no dragon registers the missing sniff ordinal. (Drives.java:8,34 · Natures.java:69 · Drives.java:40,63 · Natures.java:78)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0, BL 3195–3213 and 3265–3299: the active rung has a name for inspection. There is no complete activity-ID coverage check.
- **Verdict on merit:** **Theirs better**. A stable name can catch a working activity being shown as idle without exposing temperament or positions to players.
- **Ruling in the way:** none. A load-time naming check can catch a missing diagnostic without affecting survival behaviour.
- **Proposals:**

  - a. **Improve** — At registry load, check that each visible activity has exactly one stable diagnostic name and round-trips once through its display encoding. Package: F2.0/F2.1. Cost at 100: One pass over activity IDs at load, no entity tick or new packet. (Take now 25.)

- **Cost and risk:** One stable-name check per registered activity on startup. Zero herd tick, save or sync work beyond the existing display encoding; reject ambiguous IDs before a viewer can see a wrong activity.

### M11. Replicating visible mind state

- **Rows:** 394 (1 row).
- **What it is:** Clients receive the current visible mind state while detailed observations, scores and paths remain on the server. The server sends activity, pose bits, 5-bit values for each of six traits, 8-bit wariness, stance, signed regard and feeding/refusal flags, while raw bids, paths and per-UUID rows stay local. (FaunaBase.java:1838,1883 · AnimSignalSync.java:19)
- **In the paper today:** P13 · design D6.
- **What Nublar has for the same job:** Planned, F2.0/F2.1 (BL 3213–3230, 3380–3410): changes in need bands and visible activity reach tracking clients. Exact internal values go to an inspecting Debug Stick holder.
- **Verdict on merit:** **Same**. Sending observable change once is sufficient for a crowded public exhibit and leaves detailed keeper relationships private.
- **Ruling in the way:** none. Keep only visible transitions on the tracking channel and supply private data through authorised inspection.
- **Proposals:**

  - a. **Already in the plan** — F2.0 band-on-change sync and F2.1 debug-status bytes already restrict ordinary traffic to what a viewer can observe. (Take now 394.)

- **Cost and risk:** Up to 100 initial tracking snapshots for one viewer; subsequent packets follow visible state edges. Clients receive no raw bids or position estimates. A late join must see the current state without replaying an old one-shot.

### M12. Activity bidding and preemption

- **Rows:** 30–32, 36 (4 rows).
- **What it is:** Each installed drive competes for one active slot against a smoothed incumbent. Every installed drive scores and one wins from species weight × raw bid × unrestrained share, clamped to 0–1. A rising score closes half its gap per think by default while a falling score loses up to 0.005 per elapsed tick times settlement. The first highest bid above 0.02 can replace a holder at or above max(holder, min(1.3 × holder, 0.95)). Unused in the shipped hosts: unused switch bias (#36). (Arbiter.java:54,73 · DriveContext.java:16 · Arbiter.java:54,187 · species/deadly_nadder.json:drives.smoothing · Arbiter.java:73,131)
- **In the paper today:** §2 verdict “Behaviour choice. Do an animal's traits change which activity wins?” · §2 verdict “Does a fixed order decide between activities that can both run (a threatened animal flees before it eats)?” · §3.5 “Score contest for the whole brain” · I2 · I3 · design D3 · design D5.
- **What Nublar has for the same job:** Planned, F2.0 (BL 3195–3213): CORE runs throughout and the highest eligible of nine activities takes control. Each activity has memory-based start and stop conditions.
- **Verdict on merit:** **Nublar better**. A reliably fleeing hatchling or guarding parent is easier to protect than one whose defence loses a smoothed bid.
- **Ruling in the way:** Pathfinding report §6 and AI comparison C2 retain the activity ladder and Java behaviour. Keep the ordering because a fleeing juvenile must reliably yield its meal.
- **Proposals:**

  - a. **Not for Nublar** — Keep the fixed F2.0 priority for conflicting activities. A global score contest could make a frightened juvenile stay at the feeder.

- **Cost and risk:** A full 25-drive election at 100 animals can mean 2,500 bid evaluations per think. Keep the score vector server-local and transient. A client must never choose which urgent activity wins.

### M13. Need-to-urgency curves

- **Rows:** 27–29, 34, 37 (5 rows).
- **What it is:** A need, a cue and a species multiplier determine how urgently an animal starts or stops looking for a resource or companion. Felt urgency is ceiling × need⁴ divided by need⁴ plus threshold⁴, with threshold floored at 0.0001 and ceilings usually 0.70 or 1. An activity can use the greater of its sensory cue and need squared, so hunger alone can initiate searching. Hunt, Pack and Friend release at a seeded 35–75% of entry hunger or company debt above 0.001, with reseating possible and Rest exempt. (BidShape.java:9 · DriveTuning.java:4 · BidShape.java:33 · Arbiter.java:121,143,156 · RestDrive.java:25)
- **In the paper today:** §2 verdict “Behaviour choice. Do an animal's traits change which activity wins?” · I3 · design D5.
- **What Nublar has for the same job:** Planned, F2.0, BL 3213–3225: need bands change on threshold crossings with hysteresis. I3/design D5 configures endpoints for named effects only.
- **Verdict on merit:** **Nublar better**. Band crossings are easier for a keeper to read on a needs panel, and a juvenile continues fleeing even when its hunger spikes.
- **Ruling in the way:** Pathfinding report §6 and AI comparison C2 retain the activity ladder and Java behaviour. Keep the ordering because a fleeing juvenile must reliably yield its meal.
- **Proposals:**

  - a. **Not for Nublar** — Keep the band rules and their hysteresis. Separate fourth-power curves for every drive and species would make it hard to explain why an animal stopped eating.

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### M14. Keeping and releasing a target

- **Rows:** 33, 35 (2 rows).
- **What it is:** A hunter can ignore a slightly better alternative while immediately abandoning a subject that is no longer viable. An incumbent requiring a subject loses its remaining smoothed score when raw falls to 0.02 or less. A valid incumbent normally holds until a challenger scores twice as high, while an invalid incumbent loses protection. (Arbiter.java:80 · Election.java:13 · PreyDrive.java:79)
- **In the paper today:** I2 · design D3.
- **What Nublar has for the same job:** Planned, F2.0/F2.4, I2/design D3: a valid prey or individually chosen unclaimed spot keeps priority until a challenger scores twice as well. Invalid targets lose protection immediately.
- **Verdict on merit:** **Same**. Holding viable quarry avoids switches inside one herd while an invalid target still releases immediately.
- **Ruling in the way:** none. Keep the same twofold margin for valid quarry and release an invalid target immediately.
- **Proposals:**

  - a. **Already in the plan** — I2/design D3 drops an invalid incumbent and applies the 2× margin only while the old prey or unclaimed site is still eligible. (Take now 33, 35.)

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### M15. Visual detection

- **Rows:** 38–41, 43–46, 49 (9 rows).
- **What it is:** Sight combines range, head angle, posture, target size, muzzle shadow, water and light before exposing observed attributes. Visual evidence starts at 1 minus distance divided by radius and must stay strictly positive after penalties and clearance checks. The 3-D angle to the head incurs zero penalty through the perfect cone then rises linearly to 1 at max(peripheral angle, 1.25 × perfect angle). Body darkness subtracts up to 0.8 × (1 − light/15) using the brighter raw sky or block layer, unless the observer has night vision. (SightSense.java:12,53 · SightSense.java:77 · FaunaBase.java:1031 · SightSense.java:107 · WorldSense.java:448)
- **In the paper today:** P2 · P3 · P15 · P22 · P26 · design D1 · design D10 · §2 verdict “Senses. Is sight fully specified?”.
- **What Nublar has for the same job:** Planned, F2.6, P15/P22/design D10: a positive eye-to-target score, line of sight and D162 activity govern notice. Size costs up to 0.3, water costs 0.35, and darkness costs up to 0.8.
- **Verdict on merit:** **Nublar better**. Correct outdoor night light, a predictable nocturnal exception and one shared witness test matter to keepers approaching a paddock.
- **Ruling in the way:** none. Implement the approved visual score and keep the pending Nocturnal boundary with D10.
- **Proposals:**

  - a. **Already in the plan** — P22/design D10 already fixes range, cone, size, day/night and submerged terms. The separate optional muzzle field is M16. D10 keeps one existing lead question on the Nocturnal threshold, applying any positive value until answered. (Take now 40–41, 43–44.)
  - b. **Improve** — Before a visual ray, reject self, dead or removed candidates and creative or spectator players for survival threat detection, using the existing eligible-player set. Package: F2.6. Cost at 100: At most one cheap eligibility test per existing candidate and fewer rays, no second scan at 100 animals. (Take now 38.)

- **Cost and risk:** At 100 animals and five visitors, 500 pairs can be eligible; the vanilla cache permits at most one ray per new pair per tick. Share the visual result with witnesses. Hidden debug results go only to the authorised viewer.

### M16. Blind spot immediately ahead of the snout

- **Rows:** 42 (1 row).
- **What it is:** An optional narrow region on the head's forward axis reduces sight very close to the muzzle. The central blind cone, capped at 60% of the perfect cone, tapers from a 0.9 penalty on axis to zero at its edge, with an 18° Nadder example. (SightSense.java:94 · species/deadly_nadder.json:senses.blindSpot)
- **In the paper today:** P15 · design D10.
- **What Nublar has for the same job:** Planned, F2.1/F2.6, P15/design D10: the optional species field defaults to 0 for all six Beta species, and the Beta score does not read it.
- **Verdict on merit:** **Same**. Keeping the field dormant avoids an inexplicable blind patch during hand feeding while leaving a future anatomy-specific value possible.
- **Ruling in the way:** P15 adds the field unused. Keep it dormant until a species' head geometry gives a player a visible reason for the blind spot.
- **Proposals:**

  - a. **Already in the plan** — P15/design D10 already records the field unused, zero for all six species.

- **Cost and risk:** Validate per species on load, then read one resolved value per user of it. A herd shares its species records. No per-animal packets or player-written config during play.

### M17. Sight-ray clearance and chunk bounds

- **Rows:** 47 (1 row).
- **What it is:** The visual sample checks clearance at the head as well as the line from eye to eye. A positive candidate gets cached head clearance and a separate fluid-ignoring eye ray that rejects unloaded paths or distance over 128 blocks. (WorldSense.java:92,101,131)
- **In the paper today:** P22 · design D10 · §2 verdict “Senses. Is sight fully specified?”.
- **What Nublar has for the same job:** Planned, F2.6, P15/P22/design D10: a positive eye-to-target score, line of sight and D162 activity govern notice. Size costs up to 0.3, water costs 0.35, and darkness costs up to 0.8.
- **Verdict on merit:** **Theirs better**. The extra bounds on the ray are valuable at an unloaded park edge where a sight check should never bring new chunks into memory.
- **Ruling in the way:** none. An unloaded section should end a sight query without changing the detection formula.
- **Proposals:**

  - a. **Improve** — Terminate the existing eye ray at an unloaded section and never cast beyond the D10 sight range. Sight must issue zero chunk-load requests. Package: F2.6. Cost at 100: One loaded-section test per crossed section only on an existing ray. (Take now 47.)

- **Cost and risk:** One existing ray per new pair/tick in design D10; 100 animals viewing five people could present 500 pairs. Cache by pair, stop at an unloaded section and send only actual notice outcomes.

### M18. Seeing through enclosure slats

- **Rows:** 48 (1 row).
- **What it is:** The eye ray can continue beyond a fence or gate, allowing an observer to recognise a keeper outside a pen. The visual ray steps 0.001 past fences or gates and stops after eight casts, while head clearance uses collider geometry. (WorldSense.java:131,170 · WorldSense.java:131)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.6, P15/P22/design D10: a positive eye-to-target score, line of sight and D162 activity govern notice. Size costs up to 0.3, water costs 0.35, and darkness costs up to 0.8.
- **Verdict on merit:** **Theirs better**. A slatted viewing barrier should let visitors make eye contact without granting a path through the enclosure.
- **Ruling in the way:** P22/design D10 calls vanilla cached line of sight before the score. Reopen only its transparent-fence case: a viewing barrier can safely stop feet while admitting sight.
- **Proposals:**

  - a. **Decision** — Should a keeper be visible through a slatted fence while the same animal cannot walk through it? Today: D10 requires clear sight and F3.1 defines collision, with no explicit slat sight rule. Options: Use normal occlusion, or let sight pass tagged open slats up to eight intersections while opaque panels still block it. Recommendation: Use tagged slats with the eight-intersection cap so a viewing fence can contain an animal and still permit a warning. Package: F2.6/F3.1. (Take now 48.)

- **Cost and risk:** For 100 active sight pairs, eight fence intersections could mean 800 casts in one sample. Cache by pair and tick, reject unloaded sections and share only the resulting notice. Check that sight never enables a strike through a fence.

### M19. Food and hand-offer perception

- **Rows:** 50–52, 419, 502 (5 rows).
- **What it is:** An animal sees dropped food and hands, combines simultaneous offers and distinguishes an eligible meal from the item requested. Dry desirable drops outside the animal’s own hoard get an eye ray to y + 0.25 with visual area 0.25 and local raw light, retaining the nearest 16. The scan appends food offers and touch invitations from visible holders independently of the 16-drop cap. Per holder the highest craving wins, while either hand being edible sets the edible flag even if the higher-scoring offer was an inedible gift. (WorldSense.java:509,519 · Perception.java:59 · WorldSense.java:544,582 · SensedItem.java:7 · Larder.java:99,107)
- **In the paper today:** P6 · design D6 · P1b · design D1.
- **What Nublar has for the same job:** Planned, F2.6, D286/D495 and P6/design D6: a calm, eligible hand meal earns 10 trust, a favourite 15 and a treat 20. The last hand-filler earns 2 for a feeder meal and hopper fills earn zero. D287 also lets a sneaking player holding the right food enter a calm animal's personal space without warning.
- **Verdict on merit:** **Theirs better**. Showing a hungry animal the food before spending it makes feeding clearer, provided one offer cannot attract a whole pen into the same spot.
- **Ruling in the way:** D287 admits a calm, sneaking handler holding food, and D286/P6 reserve trust for feeding. Keep both; a glance can show interest without paying trust.
- **Proposals:**

  - a. **Decision** — Should displaying edible food attract a hungry dinosaur before the keeper feeds it? Today: D287 already recognises held food on a sneaking player, and D286/P6 award credit only on delivery. No feeding-specific head turn is prescribed. Options: Keep delivery only, or allow one calm hungry animal within 6 blocks to face the hand without a path or trust payment. Recommendation: Allow facing only, so the keeper can identify an interested animal without drawing the entire herd. Package: F2.6.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### M20. Event hearing

- **Rows:** 53–55, 57–58, 63–64 (7 rows).
- **What it is:** Hearing carries a server-side vibration over time, filters its source and estimates a position from the resulting strength. Base radii in blocks are 6 for forage, 12 locomotion, 18 building, 24 combat, 20 vocal, 64 roar and 128 direct call. Hearing radius multiplies by skill capped at 2 and by 1 − 0.6 × min(speed/0.25,1), with linear strength down to zero at the edge. Self, spectators, creative players, dampened sources and crouched steps are excluded, while a crouched block break can still be heard. (NoiseKind.java:10 · SenseTuning.java:21 · HearingSense.java:12,25 · HearingSense.java:12 · FaunaNoiseListener.java:140,165)
- **In the paper today:** P14 · P23 · design D10 · §2 verdict “Is hearing fully specified?”.
- **What Nublar has for the same job:** Planned, F2.6, P14/P23/design D10: apply sound-kind radii, species hearing up to 2 and motion down to ×0.4. Vanilla events stop at 16 blocks after scaling and an alarm keeps its range.
- **Verdict on merit:** **Nublar better**. An alarm audible at full range and silence for sneaking footsteps make more sense in a moving herd than applying one speed penalty to everything.
- **Ruling in the way:** none. Use the accepted range after motion scaling and leave the alarm exception intact.
- **Proposals:**

  - a. **Already in the plan** — P14/P23/design D10 already define server events, event radii, motion, quiet footsteps, the vanilla range cap and the alarm exception. (Take now 53–55, 57.)

- **Cost and risk:** 100 animals hearing one event means up to 100 range tests; 100 simultaneous calls can mean 10,000. A listener with a vibration in flight rejects another offer early. Keep validation on the server so muting client audio cannot suppress detection.

### M21. Filtering ordinary herd sounds

- **Rows:** 56 (1 row).
- **What it is:** Ordinary movement made by animals of the same kind is attenuated independently of explicit social calls. Ordinary same-species noise has 0.1 range, while vocal, call and roar retain their normal range. (HearingSense.java:12 · SenseTuning.java:47)
- **In the paper today:** P11 · P14 · P23 · design D10.
- **What Nublar has for the same job:** Planned, F2.6, P14/P23/design D10: apply sound-kind radii, species hearing up to 2 and motion down to ×0.4. Vanilla events stop at 16 blocks after scaling and an alarm keeps its range.
- **Verdict on merit:** **Nublar better**. Suppressing unexplained group footsteps at the investigation stage avoids drowning out a meaningful sound from an unrelated animal of the same species.
- **Ruling in the way:** Design D10 distinguishes a known group or parent from an unfamiliar member of the same species. Keep this filter so an unrelated animal remains audible.
- **Proposals:**

  - a. **Already in the plan** — Design D10's “Do not copy” explicitly replaces FAUNA's ×0.1 same-species sound reduction with group and parent filtering for unexplained noise. Ordinary herd traffic therefore cannot repeatedly launch investigations; P14/P23 preserve alarm range. (Take now 56.)

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### M22. Calls and directed challenges

- **Rows:** 59–62 (4 rows).
- **What it is:** A call can carry identity directly, announce an action, provoke a named opponent or simply make ambient company audible. Call and directed roar fan out immediately to nearby minds within 256 and 128 blocks respectively before each listener’s own hearing test. Warn, rival display and shoo can name a target in a roar, applying up to two-thirds pressure for round(80 × strength) ticks. An eligible idle, settled idle or roar voice emits a vocal game event including the fallback roar. (FaunaBase.java:1926,1945 · Warnings.java:13 · Representation.java:342 · FaunaSoundHelper.java:40,115)
- **In the paper today:** P14 · P23 · design D10.
- **What Nublar has for the same job:** Planned, F2.0/F2.5, BL 3230–3256 and D63: species call intervals, halved for babies, accompany herd behaviour. A herd alarm has its own propagation rule and alerts other herbivores within 8 blocks.
- **Verdict on merit:** **Nublar better**. Group alarm and species calls announce a herd event without making every noise an invitation to fight.
- **Ruling in the way:** D63 governs the alarm response and P14 preserves alarm range. Keep both so a directed call cannot turn routine social sounds into a group attack.
- **Proposals:**

  - a. **Already in the plan** — D63 and P14/P23/design D10 already carry the herd alarm and explicit long-call ranges.
  - b. **Not for Nublar** — A named voice challenge that automatically creates an enemy gives a visitor too little warning and duplicates the rank contest.

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### M23. Walking out to investigate repeated noises

- **Rows:** 147, 181–184 (5 rows).
- **What it is:** Repeated unexplained sounds build one destination that the animal can approach and observe before clearing it. More than one unexplained noise earns 0.20 × bravery × sqrt(clamp((effective count − 1)/19)), with meal noises weighted by hunger. After 100 quiet ticks mystery count falls by 0.025 per tick, reducing its meal portion proportionally. Investigate approaches within 3 blocks or within 9 with clear sight, then looks for round(150 × bravery) ticks and clears the point. (NoiseDrive.java:26 · InvestigateHandoff.java:11 · Noises.java:47,61 · Investigate.java:36 · InvestigateHandoff.java:29)
- **In the paper today:** P11 · P13 · design D6 · design D10.
- **What Nublar has for the same job:** Planned, F2.6, P11/design D10: two unexplained noises within 4 blocks and 200 ticks send one calm group member. It looks for 60 ticks, returns, and takes a 1,200-tick cooldown.
- **Verdict on merit:** **Nublar better**. A keeper can trace one animal's trip out and back, and a whole herd need not inspect the same noise.
- **Ruling in the way:** none. A single claimant and a cooldown give repeated noises a visible, bounded result.
- **Proposals:**

  - a. **Already in the plan** — P11/design D10 already defines the trigger, 200-tick stale slot, 3-block arrival, 60-tick look and cooldown on a failed route. (Take now 147, 182–184.)

- **Cost and risk:** One investigation claim per herd means two budgeted paths for a completed visit (out and back), even with 100 listeners. The slot, origin and route are transient, with no new packets; repeated gate noise encounters the cooldown.

### M24. Orienting to one sound

- **Rows:** 65 (1 row).
- **What it is:** A listener can point its head at a single event without walking over to investigate. An awake listener with a free head looks toward a noise for round(40 × strength) ticks if at least 6, except toward its vehicle. (FaunaBase.java:1234 · HeardSound.java:16)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0/F2.3, BL 3275: idle head look is available. P11/design D10 turns to look on reaching the investigation point, with no initial single-noise glance.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A short head turn would let a keeper see the moment one sound registered without committing an entire dinosaur to a path.
- **Ruling in the way:** none. One idle head turn is worth deciding independently of the already approved walk.
- **Proposals:**

  - a. **Decision** — Should an awake animal glance toward one audible event before a second noise can make it investigate? Today: P11/D10 requires two unexplained sounds for a walk and specifies looking at the destination. Options: Keep the current response, or let the idle head glance for 6–40 ticks after one strong unidentified sound without turning the body. Recommendation: Add the glance so the keeper can tell the first sound registered without starting a path. Package: F2.6/F2.3. (Take now 65.)

- **Cost and risk:** For 100 visible animals client work follows visible poses or one-shot events. Reuse the server action state and send on transitions. Reject duplicate events on reload or replay.

### M25. Direct contact and injury attribution

- **Rows:** 66–67, 126, 422 (4 rows).
- **What it is:** Direct contact identifies a rider or attacker even if the observer never acquired it by sight, and harm changes the resulting opinion. An unseen attacker gets a full position fix on contact and severity saturates at damage divided by one-quarter maximum HP. A meant hit or a hit without another intended mark takes full blame, while a stray retains (1 − goodwill to striker) × (1 − anger toward intended victim). A settled animal surprised by an unseen attacker uses the retained blame share as closeness even outside the 8-block sight-startle ring. (TouchSense.java:10 · Representation.java:598 · Hurt.java:16 · Knowledge.java:799 · Knowledge.java:774,813,432)
- **In the paper today:** P1 · P1a · P27 · design D1 · P2.
- **What Nublar has for the same job:** Planned, F2.6, P1/P1a/P1b/design D1: save fear and familiarity beside each player's trust, age fear during absence, deduct 20 trust for a hit and scale warning distance from ×0.5 to ×1.5.
- **Verdict on merit:** **Same**. Crediting the actual attacker makes fear comprehensible even when the first hit came from behind.
- **Ruling in the way:** none. Preserve identification on direct contact even when a sight roll never ran.
- **Proposals:**

  - a. **Already in the plan** — P1a/P27/design D1 identify the attacker on a direct hit and use damage divided by one quarter of max health, capped at 1, independently of seeing the attacker. (Take now 66.)

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### M26. Inspecting an unfamiliar individual

- **Rows:** 156, 313 (2 rows).
- **What it is:** An animal approaches an unfamiliar visible individual and examines it briefly before deciding how to react. Sniff bids 0.35 × bravery × unfamiliarity × emotional safety × nearness × unaroused share for the nearest visible calm responder, excluding prey and ineligible rivals. A curious animal can stalk if aggression exceeds nerves and record a look every 60 ticks at standoff, suppressing repeat inspection through familiarity. (SniffDrive.java:33 · SniffHandoff.java:14 · SniffHandoff.java:25 · Solicit.java:51)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0, BL 3265–3299: weighted idle acts include looking at a mate or a still player inside 8 blocks for 45–90 ticks. Animals resume travel for the herd or for needs.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A visible inspection of an unfamiliar animal could make a new herd introduction readable without giving every pair a permanent relationship.
- **Ruling in the way:** none. Try a single encounter cue before introducing any lasting individual record.
- **Proposals:**

  - a. **Decision** — Should a calm dinosaur inspect a newcomer once on joining a herd? Today: F2.0 offers general idle looks, with no encounter-specific inspection. Options: Keep general looks, or let one idle member face the newcomer for 40 ticks once per group entry. Recommendation: Try one look with no path, saved friendship or trust change so arrivals are visible at low cost. Package: F2.5.

- **Cost and risk:** One group-entry event can nominate one idle member, without 100 per-animal searches. Keep the 40-tick look transient and reuse head tracking; repeated joining must not yield trust.

### M27. Olfaction and scent trails

- **Rows:** 68 (1 row).
- **What it is:** The action named Sniff inspects a visible subject and has no world scent field to follow. Sniff inspects a visible individual and the senses expose no odour trail or smell source. (SniffDrive.java:33 · Perception.java:25)
- **In the paper today:** §2 verdict “Is there scent?” · P10 · design D3.
- **What Nublar has for the same job:** Planned exclusion, F2.0/F2.6, D16/D48: Beta uses last-seen and heard evidence, with P10's motion estimate. There is no scent channel in either release.
- **Verdict on merit:** **Same**. Neither game needs an invisible scent trail to explain how a lone hunter searches a recently occupied spot.
- **Ruling in the way:** D16/D48 exclude scent from Beta. Keep the exclusion until a track can tell the keeper something sight, sound and the last known position cannot.
- **Proposals:**

  - a. **Not for Nublar** — Keep visual and auditory tracking for Beta under D16/D48. Neither mod supplies a scent implementation for a dinosaur to inherit.

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### M28. Species and clade relations

- **Rows:** 69–70, 408–415, 507 (11 rows).
- **What it is:** Species data give initial directional roles, including packmate, predator, prey, rival, playmate, indifference and unease. The first matching exact type, tag or same-species selector sets one of eight directional relations at intensity 0–1, with unknown names skipped and no match meaning ignore at zero. Ninety-seven EATS entries qualify particular targets for hunting, with exact prey and tagged groups competing by first match, intensity, confidence and access. Forty-three live IGNORES entries and one inactive template entry suppress an initial social or predatory response to the matching target. Unused in the shipped hosts: unused sated relation (#70). (SpeciesProfile.java:197,234 · Kind.java:14 · SpeciesProfile.java:197 · PreyDrive.java:79 · Relation.java:6)
- **In the paper today:** P27 · design D1 · §3.5 “Reaction multiplier for other mods' creatures” · §2 verdict “Hunting. Do pack members coordinate?”.
- **What Nublar has for the same job:** Planned, F2.4/F2.5, D438/D520 and I2/design D3: clade and prey preferences govern eligibility, hurt prey gets ×1.5 once, and a valid quarry holds until another scores twice as high.
- **Verdict on merit:** **Nublar better**. Diet by clade, group membership and a bounded record of actual aggressors explain mixed-paddock behaviour with less work than eight standing opinions per pair.
- **Ruling in the way:** none. Keep explicit diet exceptions so safe and unsafe combinations can be understood from species data.
- **Proposals:**

  - a. **Already in the plan** — F2.5's same-species group membership and D438 prey, avoid and never-attack lists already select companions, eligible prey and explicit exceptions. (Take now 408, 412–413.)
  - b. **Not for Nublar** — A separate graded default toward every add-on mob would make mixed paddock compatibility depend on two overlapping targeting tables.

- **Cost and risk:** Validate per species on load, then read one resolved value per user of it. A herd shares its species records. No per-animal packets or player-written config during play.

### M29. Maintaining an individual position estimate

- **Rows:** 71–73 (3 rows).
- **What it is:** A live record starts with the subject's prior and stores where it was found, how it moved and how certain the animal is now. A new live UUID loads its opinion, applies its kind prior, seeds hostile fear or anger and reapplies an earned tolerance band. A new scan serial updates velocity, while intervening thinks refresh the visible fix and preserve peak salience. Visible confidence is 1 and a hidden fix decays as exp(−age/40) through tick 80 then as exp(−2) × 80/age times its last fix scale. (Knowledge.java:1556 · Representation.java:13 · Representation.java:520,562 · Perception.java:25 · Representation.java:462,598)
- **In the paper today:** P10 · design D3 · §2 verdict “Does an animal know other animals as individuals, with a graded relation?”.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, P10/design D3: a lone hunter checks up to 40 ticks of the lost quarry's last motion, then its last seen point. A pack retains its shared target.
- **Verdict on merit:** **Same**. One fresh fix for the current quarry is enough for a credible pursuit without tracking the velocity of every herd neighbour.
- **Ruling in the way:** none. Track the current quarry only, using distinct observation times to avoid a spurious zero velocity.
- **Proposals:**

  - a. **Already in the plan** — P10/design D3 samples the current quarry at distinct ticks, 10 ticks apart, before deriving horizontal velocity. (Take now 72.)

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### M30. Predicting and searching for lost prey

- **Rows:** 74–75, 329 (3 rows).
- **What it is:** A lone hunter alternates between pursuit and searching an estimate of where its quarry went. A missing target’s velocity projects its last fix forward at most 40 ticks and at most one base sight radius. After 80 unseen ticks an animal within 3 blocks of a clear estimate searches for round(150 × bravery) qualifying ticks, then zeroes fix and presence. Hunt switches between stalking known prey, hostile engagement and an ALERT search when contact has been absent about 80 ticks, stopping within 3 blocks of the estimate. (PositionEstimator.java:5 · DriftEstimator.java:12 · Knowledge.java:1067 · Representation.java:662,672 · Hunt.java:56,94 · FightHandoff.java:9)
- **In the paper today:** P10 · design D3.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, P10/design D3: a lone hunter checks up to 40 ticks of the lost quarry's last motion, then its last seen point. A pack retains its shared target.
- **Verdict on merit:** **Nublar better**. Searching the projected point and then the last confirmed point gives a lost lone hunter a believable second chance with a bounded number of paths.
- **Ruling in the way:** none. Keep the projection followed by the last confirmed point so a fast turn does not erase the trail.
- **Proposals:**

  - a. **Already in the plan** — P10/design D3 caps projected travel at 40 ticks, gives the prediction and last-seen searches explicit exits, and preserves D389's no-progress watchdog. This also matches the distinct-time sampling in M29. (Take now 74–75, 329.)

- **Cost and risk:** Up to one extra budgeted prediction path per loss for a lone hunter, and none per individual pack member. The two timed sightings and search phase are server-only and transient; an unloaded target must not be pursued as current.

### M31. Memory of an individual keeper

- **Rows:** 79–83, 87, 96–98, 476, 511 (11 rows).
- **What it is:** The animal remembers an individual's fear, familiarity, goodwill and past harm after the immediate reaction has ended. Remembered harm contributes persistent fear of an identified keeper independently of an immediate alarm. On archive recall positive fear and anger retain 0.85 per 24,000 elapsed ticks and unbanded dislike retains 0.95, while trust, familiarity, positive like and bond persist. Separate saved records hold UUID feelings, relation bands, bout decisions, kind lessons, last-seen stamps, archive and age cursor, while transient stirs and positions rebuild. (Knowledge.java:193,229 · SocialBook.java:170 · mind.json:memory.dislike_kept_per_day (0.95) · SocialBook.java:626,697 · FaunaMind.java:1595)
- **In the paper today:** P1 · P1a · P1b · P4 · P27 · C2 · C4 · I8 · design D1 · §2 verdict “Memory. Can harm leave fear of one player after the alarm ends?”.
- **What Nublar has for the same job:** Planned, F2.6, P1/P1a/P1b/design D1: save fear and familiarity beside each player's trust, age fear during absence, deduct 20 trust for a hit and scale warning distance from ×0.5 to ×1.5.
- **Verdict on merit:** **Nublar better**. A keeper can earn trust despite being feared, and returning to the same world should preserve both facts without a diary for every herd pair.
- **Ruling in the way:** D163/D286/D495 define trust acts, with the P1 series adding fear and harm costs. Keep earned care distinct from the distance at which an animal warns.
- **Proposals:**

  - a. **Already in the plan** — P1/design D1 saves player fear and familiarity, retains 0.85 of fear per day away, and C2/C4 cover restart and crowded parks. (Take now 80, 87, 98.)

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### M32. Loading older keeper records

- **Rows:** 99 (1 row).
- **What it is:** When the saved relationship format changes, earned standing can be converted on load instead of being discarded. Old Standings records migrate into fear, anger and the ritual marker on load. (SocialBook.java:753,848)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, BH.1 D391: custom save roots have versions and a round-trip check. C2/design D1 preserves new records over restart, without a specified migration from a trust-only record.
- **Verdict on merit:** **Theirs better**. An existing park should not lose months of care because a save update added two feelings to an existing keeper record.
- **Ruling in the way:** none. Preserving an existing keeper's earned trust warrants a versioned read on load.
- **Proposals:**

  - a. **Improve** — Read an older save with trust but no fear or familiarity as one existing trust row with the new fields at zero, and verify two save/load cycles leave its trust unchanged. Package: F2.6. Cost at 100: One pass over existing keeper records on first load, zero work on later ticks. (Take now 99.)

- **Cost and risk:** One migration per saved record on load, with no ongoing server or client work for 100 animals. Preserve the original trust and never grant it twice.

### M33. Working memory and archive

- **Rows:** 84–86, 88 (4 rows).
- **What it is:** Old contacts can leave working memory, survive in a longer-lived archive and be restored on meeting again. The working book targets 32 rows after protection for bonded and tracked individuals, evicting by familiarity, then positive like plus bond, then timestamp. Every 48,000 ticks eligible absent rows with familiarity at least 0.2 may enter a 100-row archive, where least familiarity then positive like plus bond lose first. A read can produce a worn copy while a sighting or mutation thaws it, retaining a live opinion at least as familiar. Unused in the shipped hosts: obsolete forget threshold (#88). (SocialBook.java:117,150,531 · MemorySheet.java:15 · SocialBook.java:184,220,531 · MemorySheet.java:8 · SocialBook.java:140,318)
- **In the paper today:** P1 · P4 · P27 · I8 · C4 · design D1 · §2 verdict “Does an animal know other animals as individuals, with a graded relation?”.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, P4/P27/design D1: forgotten harm seeds at most 20/100 fear for a stranger or attacker species. Up to eight non-player attacker rows use group identity or species.
- **Verdict on merit:** **Nublar better**. Remembering a few relevant attackers beats saving and thawing detailed encounter histories for largely interchangeable herd neighbours.
- **Ruling in the way:** Design D1/I8 cap optional and threat rows even in sight. Keep that constraint because an unbounded visible herd defeats the purpose of an archive.
- **Proposals:**

  - a. **Already in the plan** — P1/P27/design D1 and I8 already cap optional keeper and threat rows and fold forgotten harm into bounded wariness.
  - b. **Not for Nublar** — Do not add the second 100-contact archive: a crowded herd would accumulate mostly uninformative records.

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### M34. Expiring and evicting live contacts

- **Rows:** 76–78 (3 rows).
- **What it is:** Live contacts expire, can be evicted under pressure and are handled differently on temporary departure versus permanent death. Hidden nonowners expire after species forget time × (1 + 9 × familiarity²), extending familiar contacts up to tenfold. Above the species target of 6–20, hidden nonowners go first by salience × familiarity multiplier divided by age since first known, leaving all visible contacts and the owner protected. Every 20 ticks the host forgets a hidden offline, creative or spectator player as returnable, treating nearby player deaths as returnable and ordinary animal deaths as final. (Knowledge.java:2026 · Representation.java:480 · Knowledge.java:2037 · Representation.java:476 · FaunaBase.java:636 · FaunaWorldEvents.java:186)
- **In the paper today:** P1 · P27 · I8 · C2 · C4 · design D1 · §2 verdict “Performance. Can one dense group still cost work that grows with the square of its size?” · §2 verdict “Does an animal know other animals as individuals, with a graded relation?”.
- **What Nublar has for the same job:** Planned, F2.6, design D1/I8/C2: protect owners and positive trust across relog, bound optional player rows at 32 even in view, and keep at most eight non-player threat rows. Live presence is transient.
- **Verdict on merit:** **Nublar better**. An actual cap that applies even to visible entries prevents a busy paddock erasing important keeper history or retaining every animal in sight.
- **Ruling in the way:** none. Preserve earned players across departure and cap optional live contacts even when they are visible.
- **Proposals:**

  - a. **Already in the plan** — P1/P27/design D1, C2 and I8 retain earned keeper history across a relog, clear transient evidence, bound optional rows even in view and distinguish attacker groups from individual herd members. (Take now 78.)

- **Cost and risk:** At 100 animals and five visitors the test covers 500 animal–player relationships, plus up to 800 attacker keys. Optional caps still apply in view. Protect earned trust across relog and keep raw relations server-side.

### M35. Learning about an unfamiliar kind

- **Rows:** 89–91 (3 rows).
- **What it is:** The animal generalises from previous encounters with a kind before it knows a new individual. On meeting a non-prey stranger, other individuals and dropped lessons contribute warmth or hostility weighted by familiarity and divided by three acquaintances. For a stranger goodwill can soften hostility as far as ignore, without directly promoting the stranger to PACK. Learned hostility toward animals is associated with the encountered individual and kind, with negative like split between fear and anger or evenly when neither dominates. (SocialBook.java:58,101,253 · Bend.java:180 · SocialBook.java:58 · SocialBook.java:58,253 · Knowledge.java:1556)
- **In the paper today:** P4 · P27 · design D1.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, P4/P27/design D1: forgotten harm seeds at most 20/100 fear for a stranger or attacker species. Up to eight non-player attacker rows use group identity or species.
- **Verdict on merit:** **Nublar better**. A survivor can learn caution around a predator species without all strangers becoming tame after the keeper befriends one animal.
- **Ruling in the way:** none. Keep adverse generalisation capped because caution should transfer more readily than trust.
- **Proposals:**

  - a. **Already in the plan** — P4/P27/design D1 settle negative generalisation, the species fallback and the 20-point cap.

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### M36. Tolerance bands for familiar individuals

- **Rows:** 92–94 (3 rows).
- **What it is:** Perceived relations can cross thresholds in either direction as opinion changes, while different entry and exit lines prevent rapid flapping. Stored feeling plus temporary stir is clamped to ±1, with fear winning ties, anger selecting attack or ritual rivalry, and below 0.005 the species baseline resurfacing. For a hostile kind the first tolerance line is intensity clamped to 0.2–0.5, pack uses min(first + 0.5 × intensity,0.8) plus reserve × intensity and ignore lies between. A reached band gets 0.1 slack on the way down and nonhostile kinds can reach PACK at the simpler baseline threshold. (Knowledge.java:193,390 · RelationType.java:3 · Bend.java:48,68 · BendTuning.java:6 · Bend.java:68,136 · mind.json:bend.befriend_slack (0.1))
- **In the paper today:** P1b · design D1 · §2 verdict “Does an animal know other animals as individuals, with a graded relation?”.
- **What Nublar has for the same job:** Planned, F2.6, P1/P1a/P1b/design D1: save fear and familiarity beside each player's trust, age fear during absence, deduct 20 trust for a hit and scale warning distance from ×0.5 to ×1.5.
- **Verdict on merit:** **Nublar better**. Fear, familiarity and personal-space scaling already produce recognisable reactions without another complete set of tolerance bands for each animal pair.
- **Ruling in the way:** Design D1 makes familiarity and fear change a keeper's warning line. Keep that graded outcome without adding a second set of per-pair relation bands.
- **Proposals:**

  - a. **Already in the plan** — P1b/design D1 scales the keeper's warning and flee line ×0.5–1.5 and lets a familiar low-fear keeper closer.
  - b. **Not for Nublar** — Do not add graded relations between every pair. Five keepers need a manageable record, while 100 animals could produce 9,900 directed relations.

- **Cost and risk:** Keep the keeper-specific line as one lookup per relevant player. Full pairwise tolerance could require 9,900 directed relations per 100 animals, saved and updated when contacts change.

### M37. Peaceful difficulty and player aggression

- **Rows:** 95 (1 row).
- **What it is:** On Peaceful a player can remain a subject the animal avoids after predatory and rival responses are suppressed. On Peaceful, player-directed attack, rivalry and predation resolve to fear. (Bend.java:172 · Knowledge.java:1266)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing specifies a Peaceful-only response to a player. Planned, F2.6, D13/D488: choose an ordinary species response and respect the player-target switches.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. Converting hostile player responses to fear on Peaceful keeps dinosaurs reactive without turning a family paddock into a source of unavoidable attacks.
- **Ruling in the way:** D488 supplies independent server switches for wild and tame player targeting. Keep those switches authoritative if the lead adds a Peaceful-specific response.
- **Proposals:**

  - a. **Decision** — On Peaceful, should a dinosaur that would attack a player flee from them instead? Today: D488 exposes target switches and D13 defines flight or standing, with no approved Peaceful rewrite. Options: Keep the ordinary switches, disable player attacks silently, or turn player attack into avoidance on Peaceful only. Recommendation: Use avoidance on Peaceful while keeping the species' warning, so visitors see a response without a lethal attack. Package: F2.6. (Take now 95.)

- **Cost and risk:** One server difficulty check per considered player response and up to 100 responses to one visitor. No new save state or client input; difficulty and owner protections must apply before target creation.

### M38. Owner’s relationship page

- **Rows:** 100–103 (4 rows).
- **What it is:** An owner's page can distinguish a stored feeling from the animal's present reaction, including for an offline contact. An owner may request up to 256 acquaintances sorted by last sighting across tiers plus a separately assembled same-owner kin list. The relation page overlays current fear and anger on four saved feelings and identifies relation, intensity, tier and time since sighting. An owner can read the last cached animal page while it is absent, explicitly marked offline. (RequestDragonPageMessage.java:55,154,215 · DragonPageMessage.java:181 · DragonRelationsSpread.java:215 · RequestDragonPageMessage.java:250 · RequestDragonPageMessage.java:67,290)
- **In the paper today:** B1 · B2 · design D9 · §3.5 “Relationship history page for an owned animal”.
- **What Nublar has for the same job:** Planned, tablet, B1/B2/design D9: witnessed facts fill species pages per player, and the park list shows mood, needs, wounds and location. Individual relationship history is deferred.
- **Verdict on merit:** **Theirs better**. An owner unloading a park benefits from a short history of which keeper caused fear even when that player is offline.
- **Ruling in the way:** Paper §3.5 defers relationship history to the tablet and reserves exact values for the Debug Stick. Keep the timing, and use a short causal summary to make an old fear intelligible.
- **Proposals:**

  - a. **Later** — Tablet, with B1/B2: carry one owner-visible most recent cause of fear and its age per selected animal, including when the keeper responsible is offline. Keep precise values on the Debug Stick.
  - b. **Needs art** — The animated in-hand tablet model required by B1/design D9. Art list line 2209 records tablet sprites, and does not list that completed model. The proposed relationship page waits with the tablet.

- **Cost and risk:** One owner request can return 256 acquaintances in the mod, plus a kin list. For the tablet, query one authorised animal and return one summary; no 100-animal streaming and no disclosure of offline keepers to visitors.

### M39. Reading a keeper’s approach

- **Rows:** 104–108, 479, 491, 512 (8 rows).
- **What it is:** Approach speed, crouching, carried equipment and ignoring a warning contribute to an animal's judgement of a visitor. Radial approach above 0.05 blocks/tick is scaled by 0.36, squared into bearing from 0.15 to 1 and multiplied by 0.35 for crouching. The most menacing hand scores 0.5 for sword/axe/trident, 0.25 shield or 0.15 other item and armour adds up to 0.3 at 20 armour. Manner takes the largest of bearing, item and armour plus 0.4 times the other two, capped at 1. (Manner.java:12,30 · MannerTuning.java:7 · WorldSense.java:578,621 · Manner.java:40 · Manner.java:44 · mind.json:manner.soft_max_share (0.4))
- **In the paper today:** P1b · P22 · design D1 · design D10.
- **What Nublar has for the same job:** Planned, F2.6, P15/P22/design D10: a positive eye-to-target score, line of sight and D162 activity govern notice. Size costs up to 0.3, water costs 0.35, and darkness costs up to 0.8.
- **Verdict on merit:** **Nublar better**. Sneaking, held food and visible approach already teach a safe handler routine, while scoring every piece of equipment makes keeper mistakes hard to diagnose.
- **Ruling in the way:** F2.6 excludes movement-based vision while D162 already distinguishes sprinting and sneaking. Keep that separation: scoring the closing component again risks charging for the same approach twice.
- **Proposals:**

  - a. **Already in the plan** — D162/P22 and D287 already distinguish a sneaking approach and hand-feeding from conspicuous activity.
  - b. **Decision** — Should approaching a dinosaur head-on at speed make it warn sooner than moving past at the same speed? Today: D162/D10 use the player's activity level and D1 uses remembered fear, without a radial speed term. Options: Keep the existing rule, or add a single closing-speed gate above 0.05 block/tick for an already noticed player. Recommendation: Keep the current rule for Beta so the existing sneak and familiarity signals remain learnable. Package: F2.6. (Take now 104.)

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### M40. Personal space and shooing

- **Rows:** 109–110, 157, 198, 480, 489, 496 (7 rows).
- **What it is:** A dinosaur can face, warn, push away or step away from a persistent intruder inside its working space. Personal space is max(1,width) × 3–8 by guardedness, which is 0.6 × lack of sympathy + 0.4 × nervousness. Squared penetration into personal space multiplies perceived manner and confidence, and an active override can supply a higher floor. Shoo backs off for 40 ticks, then warns for 80 and may escalate if permitted, stepping down when pressure falls below 0.66 × tolerance. (Crowding.java:9,20 · CrowdingTuning.java:6 · Crowding.java:30 · Knowledge.java:1182 · Shoo.java:45,110 · ShooHandoff.java:12)
- **In the paper today:** P1b · design D1.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, D165/D166 and P1b: each species has personal space, adjusted ×0.5–1.5 toward a keeper. A herd uses its area and has no defended land claim.
- **Verdict on merit:** **Nublar better**. Body-scaled spacing lets a herd queue and disperse without introducing an individual grudge whenever a visitor squeezes by.
- **Ruling in the way:** D165/D166 use personal and group space without a defended territory. Keep the rule because a keeper must be able to reconfigure the paddock.
- **Proposals:**

  - a. **Already in the plan** — D165/D166, F2.5 body spacing and P1b/design D1 cover the standoff and keeper-specific warning distance.
  - b. **Not for Nublar** — An individual shooing debt for routine crowding makes a packed feeder look hostile even while the queue works.

- **Cost and risk:** One herd summary and at most 100 member reads per refresh avoid 9,900 directed checks. Ordinary movement needs no new packets. Expire stale participation when a member unloads.

### M41. Reassurance and introductions

- **Rows:** 111–113, 197, 428, 481 (6 rows).
- **What it is:** Reassurance can spread from feeding or a trusted owner to a negatively regarded animal or another person present. A tamed conspecific estimated within 6 blocks of a person can soften that person’s alarm according to sympathy regardless of ownership. A guest’s introduction multiplier is 1 + owner bond/1,000 when the animal sees its own owner within 16 blocks of itself. An owner feeding their tame warms that animal toward visible, negatively regarded housemates or vouched contacts other than the feeder, up to the pack or ignore line. (Vouch.java:12 · Knowledge.java:1392 · Knowledge.java:286,300 · Knowledge.java:901,1579 · SocialBookTuning.java:14)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A known keeper could ease the first meeting between selected animals, but unrestricted introductions would erase the consequences of a badly mixed paddock.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Decision** — Should a familiar keeper be able to introduce two animals safely at a feeder? Today: D286 awards keeper trust and D438 sets species relations, with no positive introduction. Options: Keep species rules, or allow one calm same-species introduction per day that cannot override prey or hostility. Recommendation: Keep species rules for Beta because a feeder visit should not conceal an unsafe species combination. Package: F2.5/F2.6.

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### M42. Alarm and anger over time

- **Rows:** 114–117, 160, 326 (6 rows).
- **What it is:** Alarm rises and subsides at different rates, while a separate anger value changes the immediate threat response. A negative relation spikes alarm by intensity × confidence^0.75 × reciprocal squared-distance falloff × manner gain × unshaded share, capped at 1. The current alarm retains the greater of its new spike and its decaying peak with a 240–560-tick half-life by nervousness. Temporary anger has a 720–1,680-tick half-life by aggression, separate from long-term archive wear. (Alarm.java:14,38 · Manner.java:90 · Alarm.java:38 · KnowTuning.java:75 · KnowTuning.java:85 · Knowledge.java:399)
- **In the paper today:** P1 · P27 · design D1 · §2 verdict “Memory. Can harm leave fear of one player after the alarm ends?” · P8 · P1b · design D2.
- **What Nublar has for the same job:** Planned, F2.6, P1/P1a/P1b/design D1: save fear and familiarity beside each player's trust, age fear during absence, deduct 20 trust for a hit and scale warning distance from ×0.5 to ×1.5.
- **Verdict on merit:** **Nublar better**. Persistent fear plus a brief herd alarm can explain a later warning without four independently cooling values on every neighbour.
- **Ruling in the way:** none. Keep a fast alarm separate from long-term fear so the whole herd can settle while remembering the aggressor.
- **Proposals:**

  - a. **Already in the plan** — D63 and P1/P27/design D1 carry immediate alarm and longer-term fear of identified attackers.
  - b. **Not for Nublar** — Independent anger gain, decay and amplification per neighbour would hide the cause of fear when many animals share one pen.

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### M43. Surprise and startle

- **Rows:** 118–120 (3 rows).
- **What it is:** An unexpected nearby contact can trigger a short startle signal and leave some learned caution after the surprise. After 100 elapsed ticks since the first integration, a newly visible player or negative kind can startle within 8 blocks beyond half-width according to misplaced expectation, proximity and trust. Owner or household status multiplies surprise by 0.2, fear rises only by the excess over existing fear, and 10% of the fear and anger increments is learned. A spike at least 0.5 or a recent surprise publishes STARTLED, with surprise lasting 20 ticks. (Knowledge.java:427,464,624 · mind.json:knowledge.settle_in_ticks (100) · Knowledge.java:432,442 · mind.json:knowledge.surprise_anger · FaunaMind.java:405 · PoseFlag.java:3)
- **In the paper today:** P3 · P27 · design D1.
- **What Nublar has for the same job:** Planned, F2.6, P3/design D1: within 6 blocks an unseen player can startle unless trust is above 70% of threshold, previously noticed players use 40%, and a player still in sight cannot startle.
- **Verdict on merit:** **Nublar better**. Recognising the keeper before the final 6 blocks makes a startle avoidable and keeps a familiar handler from frightening the herd repeatedly.
- **Ruling in the way:** none. Keep the noticed-versus-unnoticed distinction so a steady, visible approach does not cause a surprise.
- **Proposals:**

  - a. **Already in the plan** — P3/P27/design D1 define the startle episode and D63 feeds it into the herd alarm. F2.5 BL 5087–5091 assigns the startled reaction at 6 blocks. (Take now 118, 120.)

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### M44. Herd panic and shared escape heading

- **Rows:** 121–122, 327–328 (4 rows).
- **What it is:** A quorum of recently startled, moving packmates can trigger escape along their mean heading. At least 34% of known nonplayer PACK contacts must have startled in 30 ticks, counting only owned packmates for an owned observer, and their running group must supply a usable heading. Mean horizontal velocity of recently startled PACK contacts must reach 0.05 blocks/tick, then a virtual threat 24 blocks behind the heading makes the herd flee along it. A live escape route changes direction after at least 20 ticks and a 22.5° change, avoiding a new solve for every small threat movement. (FaunaMind.java:388 · ThreatDrive.java:66,134 · Herd.java:36 · ThreatDrive.java:121 · Flee.java:34 · SurvivalTuning.java:12)
- **In the paper today:** P8 · design D2 · §2 verdict “Emergent AI. Does a herd's flight pull each member along?”.
- **What Nublar has for the same job:** Planned, F2.5, D63 and P8/design D2: members use the herd's escape heading from the start, then use their own escape if the shared direction is blocked.
- **Verdict on merit:** **Nublar better**. Starting along the herd's heading avoids stragglers even before a third of the group has panicked, while a blocked animal still has an escape.
- **Ruling in the way:** none. Keep shared heading with a blocked-route fallback so the herd can split around a fence.
- **Proposals:**

  - a. **Already in the plan** — P8/design D2 sets shared heading, blocked-heading fallback and a 20-tick or arrival repick. This carries bounded reaiming, with Nublar's own thresholds. (Take now 122, 328.)

- **Cost and risk:** Design D2 reads at most 100 members per shared-heading step, about five reads/tick averaged over 20 ticks. Fallback remains two paths/herd/tick. No saved panic direction or client authority.

### M45. Courage in company

- **Rows:** 123–125, 506 (4 rows).
- **What it is:** Visible kin or an owner can steady a frightened animal and speed recovery after danger. Visible nonplayer PACK contacts within 16 blocks add 0.6 × sympathy × count/(count+2) of missing bravery. The kin lift speeds short-term fear decay by a factor of 1 + 1.6 × lift. A visible owner adds 0.6 × bond/1,000 of remaining courage after the kin contribution. (Courage.java:13 · Knowledge.java:365 · Courage.java:26 · Knowledge.java:1102)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built: DinoGroup records members and the leader, and HerdMoveControl follows the leader's journey. Planned, F2.5 (BL 5034–5085): a separated member returns to its spot at ×1.2 speed. Planned D271/F2.4 adds stress for isolation; group membership confers no instant courage bonus.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A nearby adult or keeper calming a frightened youngster could make reuniting the group valuable without making a herd immune to predators.
- **Ruling in the way:** D13/D485/D488/D523 and P9 constrain standing, protecting young and retaliating when cornered. Keep those exceptions because young, parents and owners need different outcomes.
- **Proposals:**

  - a. **Decision** — Should a youngster calm faster when an adult of its herd returns? Today: D271 already makes isolation a stress cause and D63 spreads alarm, without a separate courage bonus. Options: Let isolation end normally, or double calm recovery for one 1,200-tick stress step after reunion. Recommendation: Keep the ordinary recovery until playtests show youngsters staying frightened after isolation ends. A defender should not neutralise an active predator. Package: F2.4/F2.5.

- **Cost and risk:** For 100 animals, check the changed group on reunion or reuse the existing 1,200-tick stress step. No client signal beyond stress changes or new permanent family record. Splitting and rejoining must not clear panic.

### M46. Fighting back after injury

- **Rows:** 127–129, 142, 424 (5 rows).
- **What it is:** A blow can turn avoidance into hostility and change the victim's feeling about a previously trusted attacker. Fight share ramps across ±0.1 of mean courage and aggression around 0.5, or 0.4 when cornered, times 0.35 + 0.65 × health fraction. Like loss takes the larger of graded wound fraction and 0.25 × min(1,damage/8)², with a 0.03 courting floor before attribution. Enmity weighs hot anger immediately or cooler anger with pressure against a nonritual foe, attenuated by health, belief, 48-block nearness, offers, the owner’s word and 200-tick failed reach. (Bend.java:11,22 · Knowledge.java:410,817 · SocialBookTuning.java:46 · Knowledge.java:833 · EnmityDrive.java:35 · FightHandoff.java:9)
- **In the paper today:** P1a · P9 · P27 · design D1 · design D2 · I1 · P1.
- **What Nublar has for the same job:** Planned, F2.6, D13/D485/D488/D523: species response, young and family protection, owner/target switches and the retreat recheck every 20 ticks constrain retaliation.
- **Verdict on merit:** **Nublar better**. Park visitors need predictable protection from owners' tames, and a wounded or cornered animal must still respond according to its species.
- **Ruling in the way:** D13/D485/D488/D523 and P9 constrain standing, protecting young and retaliating when cornered. Keep those exceptions because young, parents and owners need different outcomes.
- **Proposals:**

  - a. **Already in the plan** — D13/D485/D488/D523 and P9/D2 already define who can stand, retreat or counterattack. P1a handles trust lost to a player hit.

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### M47. Witnesses to harm

- **Rows:** 130–133, 510 (5 rows).
- **What it is:** Nearby witnesses evaluate the attacker, victim, their relationship and whether a strike was intended, accidental or lethal before learning hostility. Hurt fans out to minds in the largest species radius, then checks head clearance, a clear ray and the observer’s base range without a cone or sleep adjustment. A caring witness of an unintended hit learns 25% of its attributed anger without imposing the deliberate-hit hostility floor. A caring witness with a clear incident ray reacts to a kill at severity 1 before the victim is forgotten, projecting RIVAL for same species or ATTACKS for other species. (FaunaWorldEvents.java:207,265 · Perception.java:130 · Knowledge.java:1026,1039 · mind.json:acts.witness.learned (0.25) · FaunaWorldEvents.java:186 · Knowledge.java:1805)
- **In the paper today:** P2 · P27 · design D1 · §3.5 “A standing herd attacking a player together after a witnessed hit” · §2 verdict “Witnessed events. Does a bystander remember who deliberately hurt a mate?”.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, P2/P27/design D1: a group member that can see harm to a mate records the attacker, at roughly a quarter of direct fear and twice that for young.
- **Verdict on merit:** **Nublar better**. Witnesses that actually saw a mate get hurt can recognise the culprit later without an entire exhibit piling onto the player.
- **Ruling in the way:** D63 and P2 spread alarm and attacker recognition without ordering a group attack. Keep that distinction so an incidental hit cannot mobilise the entire paddock.
- **Proposals:**

  - a. **Already in the plan** — P2/P27/design D1 reuse the awake sight result and identify group or parental witnesses. The main queue budgets 512 sight checks per level per tick and handles killing incidents specially. (Take now 130.)

- **Cost and risk:** Design D1 budgets 512 sight checks/level/tick for ordinary incidents. With 100 animals, 100 simultaneous victims can approach 20,000 tests; kills and unload flushes are urgent exceptions. Raw blame records stay off the wire.

### M48. Remembering injuries and other danger sites

- **Rows:** 134–136, 423 (4 rows).
- **What it is:** A local danger mark can come from an injury without a culprit, an alarming sound or a failed route. A fight sound adds 0.03–0.15 × strength by nerves, a source-less or excused injury marks its site and an unreachable route can add 0.5 danger. Nearby marks within 3 blocks merge up to 1 and at most eight survive, with the weakest displaced. Damage with no identifiable attacker writes a danger mark at the injury position without inventing an individual to blame. (Places.java:38,54 · Knowledge.java:774,799 · Places.java:54,85 · KnowTuning.java:36 · Knowledge.java:774 · Places.java:54)
- **In the paper today:** §2 verdict “Does an animal remember places after an encounter?” · design D1.
- **What Nublar has for the same job:** Planned, F2.4, D61 (BL 4831): damage to the animal or a group mate's death puts a soft route cost within 6 blocks for 24,000 ticks. The plan gives no eight-site capacity or 3-block merge rule.
- **Verdict on merit:** **Same**. Both animals remember a harmful place without knowing an attacker, although the shorter eight-mark memory and the one-day route penalty handle repeated hazards differently.
- **Ruling in the way:** D61 keeps an injury site relevant for one day. Keep that duration because an exhibit hazard can persist across several feeding trips.
- **Proposals:**

  - a. **Already in the plan** — D61, BL 4831: damage itself or a mate's death marks the place for 24,000 ticks, with a soft cost inside 6 blocks. Attacker identity is unnecessary. (Take now 423.)
  - b. **Decision** — How many distinct recently harmful places should one dinosaur retain? Today: D61 sets a soft cost within 6 blocks for 24,000 ticks after injury or a mate's death, without a distinct-site capacity or merge distance. Options: Track only the current place, or cap at eight, merging marks within 3 blocks and evicting the oldest on overflow. Recommendation: Cap at eight and merge within 3 blocks so one hazard cannot fill the record and a second electric gate remains memorable. Package: F2.4. (Take now 135.)

- **Cost and risk:** An eight-place cap would bound 100 animals at 800 marks. Use server-side proximity lookup and persist location/expiry only. Repeated injury at one gate should refresh one mark.

### M49. Routing around remembered danger

- **Rows:** 137 (1 row).
- **What it is:** A known danger site increases the cost of routing through nearby cells. Each affected route step pays up to 8 times its local danger value. (FaunaMind.java:321 · Places.java:125)
- **In the paper today:** §2 verdict “Does an animal remember places after an encounter?” · design D1.
- **What Nublar has for the same job:** Planned, F2.4, D61 (BL 4831): damage to the animal or a group mate's death puts a soft route cost within 6 blocks for 24,000 ticks. The plan gives no eight-site capacity or 3-block merge rule.
- **Verdict on merit:** **Same**. Both pathfinders make a hazardous route less attractive while still letting the animal pass when a pen offers only one way out.
- **Ruling in the way:** D61 sets a soft path cost for one day. Keep the soft cost because closing the only legal route would trap the herd.
- **Proposals:**

  - a. **Already in the plan** — D61 and F2.4 BL 4831 already apply a soft route cost inside 6 blocks of harm or a mate's death for 24,000 ticks. This is independent of the capacity choice in M48b.

- **Cost and risk:** At 100 animals each extra destination can become a path request. Use the existing level/herd budgets, discard stale results and keep routes server-local. Block spam must not force immediate solves.

### M50. Begging for food

- **Rows:** 138, 312, 485, 490 (4 rows).
- **What it is:** A hungry animal can pick a holder and wait at a solicitation distance, scaled to body and appetite. Beg selects a known holder by craving, safety, proximity, enthusiasm and like with a 0.15–0.35 ceiling and a 0.35 × safety floor for a requested nonfood offer. Solicit approaches at pace 0.3 in a band to twice standoff, starting at max(4,0.8 × personal space,0.3 × sight × guardedness) and converging to 4 blocks with trust. (BegDrive.java:34,82 · SolicitHandoff.java:14 · Solicit.java:51 · Crowding.java:40)
- **In the paper today:** P6 · P13 · design D6.
- **What Nublar has for the same job:** Planned, F2.6, D286/D495 and P6/design D6: a calm, eligible hand meal earns 10 trust, a favourite 15 and a treat 20. The last hand-filler earns 2 for a feeder meal and hopper fills earn zero. There is no solicitation distance or begging approach.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A short pause and glance at held food could show that a calm hungry dinosaur is ready to feed before a keeper uses an item.
- **Ruling in the way:** none. Keep the feeding hand stationary unless a separate approach proves readable in a crowded pen.
- **Proposals:**

  - a. **Decision** — Should a hungry dinosaur solicit a hand meal beyond looking at the food? Today: P6/D286 reward actual feeding and P13 explains it. There is no separate begging approach. Options: Keep feeding stationary, or permit one idle animal to approach within its own personal-space boundary, at most once per 1,200 ticks. Recommendation: Keep the approach out of Beta because a large animal moving into a service aisle can look like an attack. The facing-only choice is M19a. Package: F2.6.

- **Cost and risk:** Ten keepers at a fence could attract every one of 100 animals. At most one volunteer per offer keeps paths bounded; never pay trust on display or sync every keeper's held stack.

### M51. Fetching a gift

- **Rows:** 139, 322–323 (3 rows).
- **What it is:** A tame selects an object, collects it and travels back to present it to its owner. Bring activates for a Terror at bond 7 (600 points), bidding 0.30 for a visible gift or 0.55 when already carrying one. Bring approaches a visible gift at pace 0.8 and attempts pickup within body width + 1.5 blocks. A carrying animal tracks its owner, approaches at 0.8 pace and lays the gift down within width + 1.5 blocks. (BringDrive.java:12 · BringHandoff.java:6 · Bring.java:18 · Bring.java:21)
- **In the paper today:** §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A small dinosaur could retrieve dropped bait, but a general fetch command would compete with feeding queues and turn paddocks into item collectors.
- **Ruling in the way:** Paper §3.5 groups fetch with player rescue and perching. Keep fetch out on its own merits: park logistics should run through feeders and gates.
- **Proposals:**

  - a. **Not for Nublar** — A small scavenger could fetch bait, but carrying items across the feeder boundary enables an automated collection route that contributes little to park management.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### M52. Riding and bucking

- **Rows:** 140, 287, 290–291 (4 rows).
- **What it is:** A rideable animal can buck at intervals and judge a rider by whether they stay mounted through the trial. Buck uses rider unease on a wild animal and ignores tolerated, pack or play riders on a tame, using the greater of fear and anger for discomfort. An unwelcome rider triggers alternating rears and 10–20-block bolts, with 200–80-tick rear intervals by energy and an air leg only for an able body. At the mount rung only, 1–3 successes from mean aggression and dominance advance the individual courter to adoption, while failure can eject the rider. (BuckDrive.java:30 · BuckHandoff.java:7 · Buck.java:33,78 · Courtship.java:497,752 · Knowledge.java:981)
- **In the paper today:** L1 · §2 verdict “Taming. Does winning trust go through stages with species requests?” · §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Planned after Beta, D487/L1: three rideable species and a species seat locator. Riding controls and combat behaviour have no approved implementation here.
- **Verdict on merit:** **Nublar better**. A rideable dinosaur offers a transport goal, while a compulsory bucking trial would make a side activity gate ownership.
- **Ruling in the way:** D487 puts three rideable mounts after Beta. Keep it so a transport feature does not become a prerequisite for exhibit care.
- **Proposals:**

  - a. **Later** — D487 riding: carry the distinction between first mounting, seating and dismounting on the three later mounts. Compare a single interrupted mount attempt with ordinary control loss, independently of taming.
  - b. **Not for Nublar** — The repeated buck-and-remount ownership trial belongs to the rejected §3.5 ladder and would make transport a taming gate.

- **Cost and risk:** Only ridden animals need a passenger state, at most 100 for 100 animals. Validate seat and dismount on the server; a reconnect or aborted mount must not award another buck or ownership rung.

### M53. Order compliance and urgent interruptions

- **Rows:** 141, 292–297, 299–302, 477 (12 rows).
- **What it is:** Stay and Follow are admitted according to demand and retained while a stronger activity interrupts, with gates for refusal, absence and stand-down. Stay or Follow bids 0.70 × listening and Free bids zero, retaining the order during interruption. The temperament ceiling starts at 0.15 + 0.15 × (1 − nerves) + 0.10 × sympathy, interpolates toward 1 with bond/1,000 and falls with estrangement against 0.5. A settled mind obeys when max(0.30, compliance) meets the demand, and an unsettled mind initially accepts. (CommandDrive.java:24 · ObeyHandoff.java:14 · Compliance.java:10 · Knowledge.java:1530 · Obedience.java:57,101 · Demand.java:9)
- **In the paper today:** P13 · P17 · design D6 · design D11 · §2 verdict “Does an order pass or fail against the animal's current compliance?” · §3.5 “Graded obedience”.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, D496 and BL 3211: follow, stay, defend and go there remain set across urgent needs. A staying animal can eat or drink, returns to its saved post and sleeps there. Graded admission has no plan counterpart: P13/design D6 exposes why a command is paused.
- **Verdict on merit:** **Nublar better**. A persistent order that yields to thirst or danger is predictable enough for a keeper to find a missing animal again.
- **Ruling in the way:** D496 reserves four deliberate orders. Keep the owner's instruction legible while higher-priority needs interrupt it.
- **Proposals:**

  - a. **Already in the plan** — D496 and F2.0 BL 3211 explicitly keep a command through food, water and other urgent activities. P13/design D6 explains a paused order. (Take now 141.)

- **Cost and risk:** At most one current order and post per tame, or 100 in a full herd. Sync on change, validate owner/range, and keep a free-roam switch distinct from a confirmed transfer or release.

### M54. Free roaming while keeping ownership

- **Rows:** 298 (1 row).
- **What it is:** Free releases an animal from its current command so that its ordinary drives can win again. Free has zero demand, clears the command bid and can remove the obligation to remain with the owner. (Demand.java:9 · CommandDrive.java:24)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.6, D496: four orders (follow, stay, defend, go there). P17/design D11 requires confirmation to release ownership. The plan has no free-roam order that preserves ownership.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A keeper should be able to return a tame to normal herd life without ordering it to follow or making it wild.
- **Ruling in the way:** D496 names four orders. Reopen the list for free roaming because a tame released from a post should be able to rejoin its herd while keeping its owner.
- **Proposals:**

  - a. **Decision** — Should an owner be able to clear a stay order and leave a tame roaming with its herd without relinquishing ownership? Today: D496 offers four orders and P17/D11 releases ownership after confirmation. Options: Use follow or transfer/release as today, or add a fifth free-roam order that preserves the owner. Recommendation: Add free roam on the order control, so a keeper can return an animal to normal herd life without making it wild. Package: F2.6. (Take now 298.)

- **Cost and risk:** Add one possible value to the existing server-checked command. Up to 100 saved orders already exist; only a change syncs. A free order must never transfer or clear ownership.

### M55. Exploration and wandering

- **Rows:** 143, 161, 185–188 (6 rows).
- **What it is:** An animal chooses wander legs, pauses with its group or visits a sequence of new sites. Wander chooses reachable local legs of 6–20 blocks, pauses roughly 40–159 ticks and retries rejected destinations after 20 ticks. Wander shortens the waiting phase as the fraction of moving packmates grows, with a 0.75 synchronization share. Explore pauses 60 ticks on the ground, retries failed selection after 20 and can string three flight legs together before landing. (Wander.java:72 · WanderHandoff.java:9 · Herd.java:56 · Explore.java:65 · ComfortTuning.java:19)
- **In the paper today:** §2 verdict “Social life. Does a ranked leader take the herd on journeys?”.
- **What Nublar has for the same job:** Built: DinoGroup records members and the leader, and HerdMoveControl follows the leader's journey. Planned, F2.5 (BL 5034–5085): a separated member returns to its spot at ×1.2 speed.
- **Verdict on merit:** **Nublar better**. Leader-led journeys and grazing pauses move an exhibit coherently without a hundred individuals each choosing distant exploration legs.
- **Ruling in the way:** none. Keep journeys leader-led so one keeper can watch the group travel as a unit.
- **Proposals:**

  - a. **Already in the plan** — F2.5, BL 5034–5085 and 5150–5153, covers leader journeys with pauses, return to herd and a fenced reachable area. F2.0 BL 3276 limits short solo wanders to leaders or groupless animals.
  - b. **Not for Nublar** — An all-member exploration itinerary would scatter the exhibit and multiply destination searches.

- **Cost and risk:** One leader's 156–314-block journey uses bounded legs; separately choosing legs for all 100 would compete for path slots. Keep local wander targets transient; abort a stale destination when the herd moves.

### M56. Scavenging dropped food

- **Rows:** 144, 169, 171–174, 418, 420 (8 rows).
- **What it is:** A scavenger chooses a morsel, remembers a failed pickup, approaches the pile and stays put while eating. Each qualifying drop keeps its UUID and food value but acquires the count and mean position of all qualifying drops within one eating reach of itself. An unsuccessful morsel is remembered by item UUID for 6,000 ticks with an eight-item cap, and a sought item loses its active pin when snubbed. Forage enters an item pile at two body widths and retains arrival until 2.5 widths while chewing holds movement still. (Larder.java:99,149 · SensedItem.java:7 · Larder.java:66,82 · ForageHandoff.java:9 · Forage.java:55 · BehaviorTuning.java:75)
- **In the paper today:** I2 · design D3 · P6 · design D6.
- **What Nublar has for the same job:** Planned, F2.4, BL 4824–4876: hungry carnivores can seek dropped meat within 16 blocks, use the failed-target memory on a blocked hunt, and budget the paths. F2.0 separately assigns feeder approach spots.
- **Verdict on merit:** **Theirs better**. Remembering an unreachable pile and latching arrival would stop hungry scavengers from repeatedly pushing against a fence or stepping back between bites.
- **Ruling in the way:** none. Keep the existing failed-target ring and add stable arrival at the bite point.
- **Proposals:**

  - a. **Already in the plan** — F2.4 BL 4843–4851 already remembers up to 64 failed targets for 600 ticks and permits retry when the environment changes, covering unreachable food. Its 600 ticks replace the studied 6,000-tick item snub. (Take now 172.)
  - b. **Improve** — For a claimed ground morsel, enter the bite at the existing reachable head-contact boundary and retain arrival through one bite until outside that boundary by 0.5 block. Package: F2.4. Cost at 100: One distance comparison for each active eater, at most 100 per bite update, no extra path or packet. (Take now 173.)

- **Cost and risk:** A 64-entry failed-target ring costs at most 6,400 entries across 100 animals; feeder and drop claims remain server-local. Consume the morsel once even if two heads reach it together.

### M57. A body blocking food

- **Rows:** 168, 170, 508 (3 rows).
- **What it is:** A looming body or another claimant can make a hungry animal hesitate before it approaches a meal. The largest warning shadow suppresses appetite by up to 0.40–0.95 times arousal depending on mean bravery and aggression. Each drop uses the strongest nonexempt, nonprey body’s squared intrusion × regard × remembered presence, with presence weight 0.85–1 and guardedness heed 0.45–0.90. There is no drive to claim or defend a meal site in the 25-pursuit catalogue, so withdrawal near another feeder comes from perceived pressure and each item stays available. (Arousal.java:11,30 · ForageDrive.java:51 · Larder.java:188 · LarderTuning.java:8 · Natures.java:69,144 · Larder.java:150,188)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.4, BL 4824–4876: hungry carnivores can seek dropped meat within 16 blocks, use the failed-target memory on a blocked hunt, and budget the paths. F2.0 separately assigns feeder approach spots.
- **Verdict on merit:** **Nublar better**. A queue with body-sized feeding spaces keeps timid animals fed, whereas a large neighbour suppressing appetite can hide a serious welfare problem.
- **Ruling in the way:** none. Keep explicit feeding places because a timid animal still needs its share of the meal.
- **Proposals:**

  - a. **Already in the plan** — F2.0 feeding spots (BL 3318–3335) and F2.1 BL 3636 already prevent two bodies claiming one spot and give the next eligible eater a turn.
  - b. **Not for Nublar** — Suppressing hunger because a larger body looms over food would conceal actual need and allow deliberate starvation at a shared feeder.

- **Cost and risk:** One herd summary and at most 100 member reads per refresh avoid 9,900 directed checks. Ordinary movement needs no new packets. Expire stale participation when a member unloads.

### M58. Preferred companions

- **Rows:** 145, 189–191, 193, 473, 499 (7 rows).
- **What it is:** An animal can build a company deficit, select a friend and escort that individual instead of merely following its group. Friend seeks a specific individual with like above 0.5, an intact tie and company debt, with a requested visible walk floor of 0.35 × (1 − dominance). The clamped company store gains 1/300 every solitary 20-tick refresh and loses 1/60 near a cared-for individual inside cohesion range, resetting on reload. An estimate’s social tie fades with age over 24,000 ticks and can vanish beyond 48 blocks from home on a Free order. (FriendDrive.java:30 · EscortHandoff.java:7 · Reservoirs.java:15,34 · FaunaTicker.java:29 · Ties.java:12 · CompanyTuning.java:9)
- **In the paper today:** §2 verdict “Does an animal know other animals as individuals, with a graded relation?” · §2 verdict “Social life. Does a ranked leader take the herd on journeys?”.
- **What Nublar has for the same job:** Built: DinoGroup records members and the leader, and HerdMoveControl follows the leader's journey. Planned, F2.5 (BL 5034–5085): a separated member returns to its spot at ×1.2 speed. There is no preferred non-family companion slot.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A visible preference for one companion would distinguish a herd from a crowd, but it should survive separation without comparing every pair.
- **Ruling in the way:** The paper's §2 individual-relations verdict declines an all-neighbour ledger pending a cost study. Reopen the bounded single-companion case because one juvenile's preferred partner costs one link.
- **Proposals:**

  - a. **Decision** — Should an animal have one preferred herd companion that it rests or walks beside? Today: F2.5 stores family, group and leader. The paper declined a general per-animal relationship ledger. Options: Keep group-only ties, or give each animal one same-group companion ID, cleared when it leaves the group. Recommendation: Trial one companion for juveniles only: 100 animals need at most 100 links and keepers can see a familiar pair without a quadratic relation table. Package: F2.5.

- **Cost and risk:** One UUID per member would mean at most 100 stored links for a 100-animal herd rather than 9,900 directed ties. Clear departed members and keep companion IDs out of tracking packets.

### M59. Chest memory and loafing

- **Rows:** 146, 314–316 (4 rows).
- **What it is:** A small animal remembers food-bearing chests and can settle on one even after satisfying its hunger. Heard player openings of qualifying chest tops save up to four locations with opener and time, refreshing duplicates, halving appeal per 1,200 ticks and expiring after 24,000. Feeding by a remembered opener removes that opener’s cached food-chest association. Loaf seeks the top, lands if overhead and sits within 0.25 horizontal blocks while watching the opener, abandoning an inaccessible chest after a near failed approach. (Chests.java:20,44,68,95 · ContainerOpened.java:6 · Chests.java:20 · Kindness.java:6 · Loaf.java:40,74 · LoafHandoff.java:10)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. An animal sleeping on its keeper's food chest would be charming for a small scavenger but gives park storage an incidental husbandry role.
- **Ruling in the way:** none. Keep chests for storage because attracting loungers makes the keeper's service area harder to use.
- **Proposals:**

  - a. **Not for Nublar** — Keep household chests for players. A small scavenger loafing on remembered storage would reward placing containers instead of furnishing a suitable habitat.

- **Cost and risk:** A broad search issued by 100 animals can repeat the same block probes 100 times. Reuse a short-lived result per site, budget retries and keep probes off the wire. Invalidate it when relevant blocks change.

### M60. Pack cohesion and rejoining

- **Rows:** 148, 192 (2 rows).
- **What it is:** Pack attraction brings a separated member back toward familiar group contacts. Pack combines company debt, sympathy, separation beyond cohesion and mean tie-weighted pack intensity, excluding a current play partner and broken ties. Rejoin approaches an estimated centroid of eligible packmates, excluding a play partner, while their confidence-weighted velocities supply a travel heading. (PackDrive.java:33 · RejoinHandoff.java:6 · Rejoin.java:20 · Packmates.java:10)
- **In the paper today:** §2 verdict “Social life. Does a ranked leader take the herd on journeys?”.
- **What Nublar has for the same job:** Built: DinoGroup records members and the leader, and HerdMoveControl follows the leader's journey. Planned, F2.5 (BL 5034–5085): a separated member returns to its spot at ×1.2 speed.
- **Verdict on merit:** **Nublar better**. A leader, assigned place and explicit regrouping produce coherent journeys and make a separated dinosaur findable.
- **Ruling in the way:** none. Keep the assigned regrouping spot because it prevents all stragglers from walking into the leader.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5075–5078 already returns a member outside the area to its own place at ×1.2 and closes slots on arrival.

- **Cost and risk:** One herd summary and at most 100 member reads per refresh avoid 9,900 directed checks. Ordinary movement needs no new packets. Expire stale participation when a member unloads.

### M61. Shoulder perching

- **Rows:** 149, 317–319 (4 rows).
- **What it is:** An invited small animal approaches, lands on a player's shoulder and travels as a passenger. An owner’s beckon toggles an invitation, expiring after 200 ticks unperched or clearing when the animal dismounts or declines. Perch approaches the owner, alights before mounting, gives up after 40 failed close attempts and releases the perch on stop. Dead for Hobgobbler, the nature installs Perch and Beckons but its body profile disables the shoulder action that the Terrible Terror enables. (Beckons.java:20 · Beckoned.java:5 · Perch.java:38,72 · PerchHandoff.java:8 · DragonNatures.java:24 · HobgobblerEntity.java:25)
- **In the paper today:** §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **No dinosaur use**. A hatchling or Compsognathus could fit a shoulder, but portable uncontained exhibit animals bypass the park's handling and enclosure loop.
- **Ruling in the way:** Paper §3.5 declines shoulder perching. Keep that exclusion because portable uncontained young would bypass a safe transfer route.
- **Proposals:**

  - a. **Not for Nublar** — A hatchling riding on a shoulder would let its owner bypass gates and transport it without making a safe route.

- **Cost and risk:** At most 100 animals can react to one keeper's input. Validate actor, range and cooldown on the server, persist only earned or ordered state and send feedback only to its intended recipient.

### M62. Stealing food from a hand

- **Rows:** 150, 320–321 (3 rows).
- **What it is:** A pilferer selects a keeper, snatches the held food and escapes before eating it. A Terror scores edible player-held food by worth × keenness × (1 − like), with threshold 0.60–0.15 by mean bravery and aggression and carry bid 0.70 × keenness. A pilferer sidles at 0.45 pace, then attempts the held item within twice (width + 1), lunging at full pace on a miss. With stolen loot the animal flees until at least 12 blocks from the victim, then stops and eats. (PilferDrive.java:31,50 · PilferHandoff.java:10 · Pilfer.java:54 · Gullet.java:6 · Pilfer.java:39)
- **In the paper today:** §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A small opportunist could snatch a held morsel, but taking inventory without a feed action makes routine park work unreliable.
- **Ruling in the way:** Paper §3.5 declines stealing from the hand. Keep it out because a keeper holding a ration still needs to be able to choose the animal that gets it.
- **Proposals:**

  - a. **Not for Nublar** — Do not give Compsognathus or another small scavenger automatic access to the selected hand slot. Losing food while opening a gate would feel like a control error.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### M63. Juvenile play and tag

- **Rows:** 151, 210, 212–215, 218, 437, 503, 520 (10 rows).
- **What it is:** A juvenile initiates play, takes turns chasing and ends its romp after a time or round limit. Play combines rested, fed, calm and accompanied fractions, with a threshold of 1.5–0.3 from appetite (65% sympathy and 35% energy) and special bids for requested or active play. A successful catch at combined body clearance + 3.75 blocks swaps chaser and chased and can apply a playful shove. A new chaser must separate by 3.75 times catch distance before another contact can count. Unused in the shipped hosts: romp status query (#437). (PlayDrive.java:37,61,89 · PlayHandoff.java:11 · Play.java:185,322 · Play.java:179,187)
- **In the paper today:** I7 · §2 verdict “Does the young animals' tag game say when roles swap and when the next catch counts?”.
- **What Nublar has for the same job:** Planned, F2.5, D107/I7: content young of the same species chase during idle time without damage, touch to swap roles and separate before repeating a catch.
- **Verdict on merit:** **Same**. Sharing roles and requiring separation make two juveniles look as though they are playing the same game.
- **Ruling in the way:** D107 limits social chase to content young of one species with no damage. Keep it so an enrichment interaction cannot start a lethal fight.
- **Proposals:**

  - a. **Already in the plan** — D107/I7 already require a harmless contact, role swap and separation before the next catch. (Take now 213–214.)

- **Cost and risk:** At 100 young there can be at most 50 disjoint tag pairs. Resolve each catch once and reveal only the visible chase or shove. Clear transient roles when either animal leaves.

### M64. Shared pair sessions and expiry

- **Rows:** 200–201 (2 rows).
- **What it is:** A shared pair record makes two participants agree on roles, contact, timeout and outcome. One canonical unordered pair holds a live session with kind, roles, joins, rounds and progress, permitting one shared outcome even if both animals initiate. Stale sessions expire after 12,000 ticks and settlement entries after 48,008, swept once per world tick, with a strike grace of max(20,longest strike + 8). (PairKey.java:5 · PairSession.java:40 · PairSession.java:69,88 · FaunaTicker.java:217)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.5, D107/I7: touch swaps juvenile roles and separation rearms contact. The plan gives no active-pair ownership or stale-session lifetime.
- **Verdict on merit:** **Theirs better**. One session can prevent double outcomes after simultaneous contacts and release a juvenile immediately when its partner unloads.
- **Ruling in the way:** D107 limits social chase to content young of one species with no damage. Keep it so an enrichment interaction cannot start a lethal fight.
- **Proposals:**

  - a. **Improve** — Keep one canonical active tag pair, settle a touch once per tick, and clear the pair when either partner unloads, dies or leaves play. Expire an abandoned record within 200 ticks. Package: F2.5. Cost at 100: At most 50 active disjoint pairs and 50 expiry comparisons per sweep for 100 animals. (Take now 200–201.)

- **Cost and risk:** Store one record per active pair, at most 50 disjoint pairs among 100 participants. Release it on separation or unload. A simultaneous touch must pay or switch roles only once.

### M65. Enrichment toys

- **Rows:** 216 (1 row).
- **What it is:** A young animal can bat an inanimate plaything as a substitute for a responding partner. A nonresponding plaything can be joined on its behalf and batted instead of swapping roles with a living peer. (Play.java:100,177 · PlayDrive.java:186)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A movable enrichment object could make juvenile play visible in a quiet exhibit without needing two youngsters of compatible age.
- **Ruling in the way:** D107 specifies harmless play between content young. Reopen the choice of partner only because an object could offer enrichment to a single juvenile.
- **Proposals:**

  - a. **Decision** — Should a juvenile be able to play with one movable enrichment object when no playmate is nearby? Today: D107 enables only harmless same-species social chase, with no toy or toy ownership. Options: Keep paired play only, or add one claimable ball per session for a calm idle juvenile with no care or trust payout. Recommendation: Trial the ball with one juvenile and one claim so a lone young animal has an observable enrichment activity. Package: F2.5.
  - b. **Needs art** — A pushable, dinosaur-scale paddock enrichment ball model and texture. The Art list has no entry or supplied asset for that object. Toy play waits for the asset and M65a.

- **Cost and risk:** At most one claimed object per active animal. A single toy admits one claimant. The client draws the toy and normal movement. Save the object once and clear the session on unload to avoid duplication.

### M66. Hunting and choosing prey

- **Rows:** 152, 166, 176–178, 180, 436, 475 (8 rows).
- **What it is:** Hunger unlocks hunting, prey evidence picks a quarry, and failed or absent quarry can redirect the animal to patrol. The chassis begins hunting at food ≤60 and clears the flag only at 100 while the mind separately samples hunger as 1 − food/100 every 20 ticks. A target judged unreachable in the last 200 ticks retains only 25% of its ordinary attraction. Each hunter chooses its own target with no shared quarry or assigned flank slots. Unused in the shipped hosts: food-hunt status query (#436). (FaunaNeedsSystem.java:72 · FaunaBase.java:2479 · PreyDrive.java:91 · SurvivalTuning.java:17 · PreyDrive.java:79 · HuntHandoff.java:20)
- **In the paper today:** I2 · P7 · P10 · design D3 · design D4 · §2 verdict “Hunting. Do pack members coordinate?” · §2 verdict “Does a lone hunter's approach vary by individual?”.
- **What Nublar has for the same job:** Planned, F2.4/F2.5, D438/D520 and I2/design D3: clade and prey preferences govern eligibility, hurt prey gets ×1.5 once, and a valid quarry holds until another scores twice as high.
- **Verdict on merit:** **Nublar better**. The park needs both solitary pursuit and coordinated pack kills, with a clear end when quarry is unreachable.
- **Ruling in the way:** D53/D59/D60 with P7 keep species hunts and allow limited inherited approach variation. Keep their visible differences without making every prey choice an eight-style contest.
- **Proposals:**

  - a. **Already in the plan** — D389, F2.4 BL 4871–4876 and I2/D3 already skip failed quarry, use six reach candidates at most, and put a failed spot in the ring for 600 ticks. (Take now 177.)

- **Cost and risk:** F2.4 tests up to six candidates per eligibility scan; a 100-member pack uses one leader's selection. Budget paths, keep failed spots server-side and never treat a deferred path as evidence that a prey animal is unreachable.

### M67. Catching a falling keeper

- **Rows:** 153, 324–325, 404 (4 rows).
- **What it is:** A flying tame estimates its falling owner's future position, grabs them in flight and seeks a safe landing. A species with Rescue unlocked at bond 9 (800 points) immediately bids 1 when its owner is falling or it already holds its owner. Rescue estimates a moving owner up to 60 ticks ahead, keeps the intercept at least 3 blocks above ground, reaims after 2 blocks and can extend a pass 24 blocks beyond it. After catching the owner the animal stops surging, retries landing every 40 ticks, forces a 12-block descent after 300 ticks and sets the owner down on landing. Unused in the shipped hosts: dormant rescue log (#404). (RescueDrive.java:12 · RescueHandoff.java:5 · Rescue.java:28,109 · Halter.java:9 · Rescue.java:75)
- **In the paper today:** §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”.
- **What Nublar has for the same job:** Planned after Beta, D487/L1: three rideable species and a species seat locator. Riding controls and combat behaviour have no approved implementation here.
- **Verdict on merit:** **No dinosaur use**. A Pteranodon would be the interception candidate, but reliable mid-air human capture requires a passenger-bearing rescue animal rather than a convincing exhibit flyer.
- **Ruling in the way:** D392/D484 hold flight until the clips exist and D487 puts rideable mounts after Beta. Keep those limits because an exhibit flyer need not carry a human.
- **Proposals:**

  - a. **Not for Nublar** — An exhibit Pteranodon should land and forage safely. Intercepting a falling keeper also needs a reliable human catch and dismount and would turn fall damage into an ownership perk.

- **Cost and risk:** A hundred flyers can each request a route. Budget searches, keep flight geometry server-local and replicate movement through normal tracking. Validate clearance before committing stamina or a passenger.

### M68. Sleep pressure and daily timing

- **Rows:** 154, 226–230, 239, 463, 486 (9 rows).
- **What it is:** Fatigue grows and recovers with time, interacts with stamina and the daily cycle, and yields to an unsafe resting site. Every awake 20-tick refresh adds (1 + 2 × spent stamina fraction)/1,200 sleep debt, clamped to 1 and saved under Sleep. A species rests during its inactive half of 24,000 ticks with 2,000-tick transitions and a deterministic individual offset of roughly ±1,000 ticks independent of night vision. Rest safety clamps one minus threat, anger, alarm-weighted anger and the missing goodwill of too-close uneasy contacts, so a stronger drive can wake the animal. (Reservoirs.java:15,34 · ReservoirTuning.java:10 · DayCycle.java:15,43 · FaunaMind.java:1547 · RestDrive.java:35,60 · Rest.java:87)
- **In the paper today:** P21 · design D5 · §2 verdict “Needs. Do needs include thirst and a stress meter?”.
- **What Nublar has for the same job:** Built: SpeciesData and Dinosaur read species activity windows. Planned, F2.4, D49/D97/D272 and P21: drowsiness centres on 1/30 per second, threat or urgent needs bar sleep and sleep shortfall halves stamina recovery. F2.4 measures completed sleep against 60% of the window; D105/D272 distinguish missed sleep from stress.
- **Verdict on merit:** **Nublar better**. Circadian sleep, danger wakes and a stamina penalty for missed rest give keepers useful control over exhibit welfare.
- **Ruling in the way:** none. Keep missed sleep tied to the species window and make its progress survive a server restart.
- **Proposals:**

  - a. **Already in the plan** — D272 and F2.4 BL 4708–4724 already gate sleep on safety, needs and the ground, check nearby threats and wake an injured animal. (Take now 230.)
  - b. **Improve** — Persist the current window's completed sleep ticks and missed-sleep flag once per save. On reload resume the existing D272 60% test without counting unloaded time as sleep. Package: F2.4. Cost at 100: One counter and one flag per animal, 100 small records, no new client sync. (Take now 463.)

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### M69. Nutrition-dependent recovery

- **Rows:** 429 (1 row).
- **What it is:** Background regeneration draws on food reserves and changes when the animal is sleeping. With natural regeneration enabled, a wounded animal heals every 40 ticks by its regen stat × clamp((food − 10)/90) × 2 if asleep and accrues six exhaustion per HP restored. (FaunaNeedsSystem.java:91 · Vitals.java:14)
- **In the paper today:** §2 verdict “Needs. Do needs include thirst and a stress meter?”.
- **What Nublar has for the same job:** Planned, F2.0/F2.4, BL 3378–3382 and species reference, stats.health_regen_ticks_per_half_heart: contentment scales natural recovery ×1.25 or ×0.5 and species set the base interval.
- **Verdict on merit:** **Nublar better**. Linking natural recovery to overall welfare lets food, water, sleep and stress all matter after an injury.
- **Ruling in the way:** none. Keep health recovery tied to overall condition rather than spending food directly on every healed point.
- **Proposals:**

  - a. **Already in the plan** — F2.0 BL 3378–3382 and F2.4 already make recovery depend on welfare, including nutrition, and use the species healing interval.
  - b. **Not for Nublar** — Charging exhaustion per healed HP and doubling healing in sleep would add a second, less readable price to existing contentment-based recovery.

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### M70. Turning a meal into health

- **Rows:** 465 (1 row).
- **What it is:** A direct meal divides its nutritional value between immediate healing and replenishing food. A wounded body may spend up to half an item’s nutrition on immediate healing at one HP per nutrition before the remainder restores food at five points per unit. (FaunaNeedsSystem.java:167 · Vitals.java:20)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0/F2.4, BL 3378–3382 and species reference, stats.health_regen_ticks_per_half_heart: contentment scales natural recovery ×1.25 or ×0.5 and species set the base interval.
- **Verdict on merit:** **Nublar better**. A meal can restore condition over time without making hand-feeding an instant combat heal that bypasses the wound clock.
- **Ruling in the way:** D485/P5 give active wounds their own effects and duration, while F2.4 controls natural recovery. Keep the clocks independent of food delivery so stocked meat cannot end the consequences of combat.
- **Proposals:**

  - a. **Not for Nublar** — Do not spend up to half of a food item's nutrition on instant hit points. A stack of meat should not let a keeper heal through repeated combat.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### M71. Meal-healing particles

- **Rows:** 466 (1 row).
- **What it is:** A direct healing meal signals the health gained by emitting heart particles. A healing meal emits one to eight heart particles, rounded up at one particle per two HP healed. (FaunaNeedsSystem.java:192)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0/F2.1, D149 and P5: the hover panel reports condition and an active wound raises the hurt icon's priority. No healing-meal particle display is specified.
- **Verdict on merit:** **Nublar better**. A heart burst during feeding looks like breeding at the very moment the keeper needs to distinguish recovery from courtship.
- **Ruling in the way:** none. Use the wound and needs indicators because heart particles already suggest a social or breeding interaction.
- **Proposals:**

  - a. **Not for Nublar** — Feeding should change the existing welfare and wound displays. Extra hearts at the mouth could be mistaken for breeding or trust gain.

- **Cost and risk:** For 100 visible animals client work follows visible poses or one-shot events. Reuse the server action state and send on transitions. Reject duplicate events on reload or replay.

### M72. Rank contests and surrender

- **Rows:** 155, 202–208, 425, 438–439, 474, 495 (13 rows).
- **What it is:** Rivals size each other up, display, fight or concede, then remember the settlement and winner. A household bout with a visible owner within 32 blocks extends the display to 200 ticks and sends a single notification chosen by pair UUID order. At 6,000 ticks a disadvantaged rival concedes, at 6,040 the duel can lapse, and more than 30 unseen evaluations cancel pursuit. A non-household loser learns fear and loses half that amount in like, while a winner clears positive fear and may reset negative like. Unused in the shipped hosts: unused posture threshold (#438), unused display radius (#439). (ContestHandoff.java:33,57 · Contest.java:172 · Contest.java:186 · ContestHandoff.java:64 · Knowledge.java:1722,1735 · mind.json:acts.defeat.like_share (0.5))
- **In the paper today:** §2 verdict “Social life. Does a ranked leader take the herd on journeys?”.
- **What Nublar has for the same job:** Built: DinoGroup tracks rank leadership. Planned, F2.5, D486/D524: a no-damage challenge needs a 10% advantage, has a 1,200–2,400-tick cooldown, and a win/loss moves rank by 10% for one day.
- **Verdict on merit:** **Nublar better**. A short, non-injurious contest can settle leadership and feed a one-day rank memory without keeping opponents in combat for five minutes.
- **Ruling in the way:** none. Keep rank contests non-injurious and clear an interrupted result without rewarding either rival.
- **Proposals:**

  - a. **Already in the plan** — F2.5 D486/D524 already uses no-damage rank challenges, defined cooldowns and a one-day win/loss modifier.
  - b. **Improve** — Cancel one active rank challenge when either participant unloads or leaves the group. Settle zero wins and zero losses in that case. Package: F2.5. Cost at 100: One check per active pair on departure, at most 50 disjoint contests, no extra save writes on cancellation. (Take now 206.)

- **Cost and risk:** At most 50 disjoint contests for 100 rivals; settle each once on the server, save the one-day win/loss effect and invalidate interrupted bouts without granting two rank changes.

### M73. Sparring with a keeper

- **Rows:** 158, 219–220, 283 (4 rows).
- **What it is:** A keeper and a consenting animal can run a sparring bout with special injury and replay rules. A visible player with a spar request within 16 blocks earns 0.35 × nearness or 0.35 throughout an active bout. Only a requesting player opens Spar, displaying at 6–8 blocks for up to 200 ticks or first blow, using actual fight logic and stopping after 240 idle or 1,200 combat ticks. The pair waits 600 ticks before another spar and a recognized session excludes ordinary retaliation and bystander blame. (SparDrive.java:26 · SparHandoff.java:8 · Spar.java:47 · Spar.java:100 · Knowledge.java:790,1026)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. Practising against a predator without injury could teach its reach, but immunity during a keeper spar would undermine danger in a working paddock.
- **Ruling in the way:** Paper §3.5 declines the taming request ladder, which can include a spar. Keep a separate injury-free spar out because ordinary player combat must stay recognisable.
- **Proposals:**

  - a. **Not for Nublar** — A human practice duel would blur the difference between a safe handling interaction and a genuinely dangerous predator strike.

- **Cost and risk:** Store one record per active pair, at most 50 disjoint pairs among 100 participants. Release it on separation or unload. A simultaneous touch must pay or switch roles only once.

### M74. Keeper tag

- **Rows:** 217, 282 (2 rows).
- **What it is:** An animal can respond playfully to a keeper teasing a chase and count a successful interaction toward courtship. Player tag opens with two retreats and 20-tick looks, runs from the player, records hand catches and ends after 240 idle ticks. The FOLLOW check is a game with an interacting player counting 2–4 catches by mean energy and nerves, worth base 0.25 familiarity on completion. (Play.java:254,279 · Courtship.java:728 · DragonChecks.java:9 · Knowledge.java:971)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Planned, F2.5, D107/I7: content young of the same species chase during idle time without damage, touch to swap roles and separate before repeating a catch. The keeper cannot join this animal-only tag game.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A keeper joining a juvenile chase would be a new way to interact, but running from a carnivore is already a threat and hunting signal.
- **Ruling in the way:** D107 limits social chase to content young of one species with no damage. Keep it so an enrichment interaction cannot start a lethal fight.
- **Proposals:**

  - a. **Not for Nublar** — Keep hands-on tag between juveniles. A keeper running past a predator should not have to infer whether a chase is play, warning or predation.

- **Cost and risk:** Store one record per active pair, at most 50 disjoint pairs among 100 participants. Release it on separation or unload. A simultaneous touch must pay or switch roles only once.

### M75. Route failure and recovery

- **Rows:** 159, 240, 242, 385, 453 (5 rows).
- **What it is:** Movement failures accumulate pressure and can trigger local recovery, a new travel mode or a different route. Each failed route adds 0.20 pressure, otherwise it retains 97% per think and drops to zero below 0.001, with 0.50 marking a corner. Unstick tries locomotion recovery, then a mode change, then marks failure and seeks an 8–24-block alternative, advancing after 40 ticks or new failure. Less than 2.5 blocks displacement over 80 ticks triggers up to two replans before failure, and a failed closed goal is suppressed for 40 ticks near that position. Unused in the shipped hosts: route failure counter query (#453). (FaunaMind.java:1413,1432 · SurvivalTuning.java:39 · Unstick.java:35 · UnstickHandoff.java:6 · RouteFollower.java:21 · MoveTuning.java:6)
- **In the paper today:** I1 · P9 · design D2 · §2 verdict “Is there a per-herd cap on new fallback paths each tick?”.
- **What Nublar has for the same job:** Built: ProgressMonitor detects a blocked follower and HerdMoveControl requests fallback, capped at two paths per herd per tick with a 60-tick member cooldown. Planned, F2.4, BL 4824: need walks use a level budget.
- **Verdict on merit:** **Nublar better**. Separating a blocked path from waiting behind a herd mate prevents needless panic and protects the path budget at bottlenecks.
- **Ruling in the way:** D523/I1/design D2 distinguish real escape failure from deferred or cancelled work. Keep this boundary so a busy tick cannot make a cornered adult kick.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5080–5084, 5123–5124 and 5183 cover local stuck recovery and capped fallback. I1/P9/design D2 count real failed escapes and require the test to expose the count. (Take now 159, 240, 242, 385, 453.)

- **Cost and risk:** At 100 animals each extra destination can become a path request. Use the existing level/herd budgets, discard stale results and keep routes server-local. Block spam must not force immediate solves.

### M76. Warning displays

- **Rows:** 162, 199, 488 (3 rows).
- **What it is:** A warning faces the individual causing it and persists until that stimulus clears or an urgent activity takes over. Warn anticipates the strongest fear, enmity or rivalry shadow at 60% of its action threshold, capped at 0.20 before distance and up to 75% relief from like. Warn faces a selected subject’s estimated position and holds a warning display until the warning shadow disappears or a stronger action wins. A diagnostic exposes fear and hostility warning inputs, their thresholds, the 0.2 cap, the 0.6 onset ratio and which side leads. (WarnDrive.java:39 · WarnHandoff.java:7 · Warn.java:26 · FaunaMind.java:968,980)
- **In the paper today:** P1b · P24 · P27 · design D1 · design D5.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, D165/D166 and P1b: each species has personal space, adjusted ×0.5–1.5 toward a keeper. A herd uses its area and has no defended land claim.
- **Verdict on merit:** **Nublar better**. A warning directed at the actual intruder gives a keeper time to back off, and the distance already reflects remembered treatment.
- **Ruling in the way:** none. Keep the current personal-space warning while the paper's standing-species display question remains open.
- **Proposals:**

  - a. **Already in the plan** — D165/D492, BL 5459 and P1b/D1 already make a warning face the noticed visitor at the adjusted personal-space distance. P27/design D1 already records the open standing-species question: until the lead decides otherwise, the animal only faces a remembered non-player attacker. (Take now 199.)

- **Cost and risk:** Per noticed intruder use the existing distance check; at 100 animals an incident can start up to 100 visible displays. Sync only the warning edge. The client must not select whom the animal threatens.

### M77. Hunger and movement costs

- **Rows:** 163–165, 430–433 (7 rows).
- **What it is:** Food, saturation, exertion and movement costs determine an animal's hunger state, including after unloading. The body starts at 70/100 food, spends saturation first and drains 13 points per day only while food exceeds 30. Every four exhaustion spends one saturation or, above Peaceful, one food, with movement over 0.01 costing 0.005/block walking, 0.1 sprinting or 0.01 swimming. Food, saturation, fractional exhaustion, the regeneration timer and fractional passive drain survive reload under FaunaNeeds with a legacy dragonNeeds read path. (FaunaNeedsSystem.java:45,78 · mind.json:hunger.time_floor · FaunaNeedsSystem.java:111,139 · FaunaNeedsSystem.java:262,273)
- **In the paper today:** §2 verdict “Needs. Do needs include thirst and a stress meter?” · P21 · design D5.
- **What Nublar has for the same job:** Built: Dinosaur and DinoNeedsUtils supply the existing hunger, thirst and stamina state. Planned, F2.4 (BL 4628–4724): hunger lasts two days, thirst one, running stamina about 60 seconds.
- **Verdict on merit:** **Nublar better**. Separate food, water and stamina make a park animal's decline diagnosable and let the keeper fix the right facility.
- **Ruling in the way:** none. Keep thirst and stamina visible independently of hunger so a keeper knows which facility failed.
- **Proposals:**

  - a. **Already in the plan** — F2.1 BL 3658 and 3825, F2.4 BL 4838 and D466 cover persistence and avoiding a duplicate drain on reload. (Take now 432.)
  - b. **Not for Nublar** — Charging each turn, flight action and attack directly to food as well as stamina would double-charge movement and obscure which need the player must satisfy.

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### M78. Carcass yield and satiation

- **Rows:** 167, 467 (2 rows).
- **What it is:** A kill and a meal delivered directly each supply nutrition, with separate rules for how much the eater retains. Killing believed EATS prey gives round(100 × prey maximum HP / the predator’s configured meal health) food before capping, with 10 HP as the fallback denominator. Supplying food directly by amount also adds half that amount in saturation, with food capped at 100 and saturation capped at the resulting food level. (FaunaWorldEvents.java:173 · FaunaBase.java:2473 · FaunaNeedsSystem.java:201)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.4/F2.5, D535 and BL 4875–4884: a qualifying small kill is swallowed whole, otherwise feeding uses the carcass. Feeding supplies hunger through its own rules.
- **Verdict on merit:** **Nublar better**. A carcass that can feed more than one carnivore serves a pack or a keeper better than awarding the killing animal the whole meal automatically.
- **Ruling in the way:** none. Keep a shared food pool for larger carcasses because the pack needs to eat after the kill.
- **Proposals:**

  - a. **Already in the plan** — D535 and BL 3636 already separate a swallowed small kill from a shared carcass with feeding spots.

- **Cost and risk:** As many as 100 diners can seek a carcass, but every body must hold its own feeding spot. Consume portions on the server once per bite; syncing the carcass state suffices.

### M79. Household relations and pecking order

- **Rows:** 194–196, 209, 427, 509 (6 rows).
- **What it is:** Both animals having any owner establishes a household, even across different owners or parks, and the mind uses this relationship in warming, rivalry and walking. Both animals having any owner qualifies them as household, even if the owners and parks differ. Eligible peaceful same-species contacts gain 0.025 like per 1,200 ticks toward the pack line, subject to a species cap on qualifying established kin. One household judgement lasts 168,000 ticks, and deliberate contest blows during an active or remembered bout suppress normal learned harm and betrayal. (Knowledge.java:1597 · WorldSense.java:437 · Knowledge.java:1476,1672 · species/nightfury.json:social.bonds · Knowledge.java:820,1750,1778)
- **In the paper today:** §2 verdict “Does an animal know other animals as individuals, with a graded relation?”.
- **What Nublar has for the same job:** Built: DinoGroup records members and the leader, and HerdMoveControl follows the leader's journey. Planned, F2.5 (BL 5034–5085): a separated member returns to its spot at ×1.2 speed. There is no shared-owner household relation.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. Treating any two owned animals as housemates would make dangerous species mixes seem safe, even when their keepers and paddocks differ.
- **Ruling in the way:** none. Ownership alone should never make an animal safe to house with an unfamiliar predator.
- **Proposals:**

  - a. **Not for Nublar** — Treating two animals as housemates merely because each has an owner makes cross-park familiarity unreliable. Keep ownership out of dominance and species hostility.

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### M80. Play directed at living prey

- **Rows:** 211 (1 row).
- **What it is:** An animal eligible for rough play can treat a living prey contact as its play target. Roughness from mean dominance and aggression can turn EATS into PLAYS_WITH if play desire exceeds hunger. (Bend.java:121 · PlayDrive.java:89)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.5, D107/I7: content young of the same species chase during idle time without damage, touch to swap roles and separate before repeating a catch.
- **Verdict on merit:** **Nublar better**. A harmless juvenile chase remains recognisable as play in a mixed exhibit, whereas practising on live prey can resemble an unsignalled hunt.
- **Ruling in the way:** D107 limits social chase to content young of one species with no damage. Keep it so an enrichment interaction cannot start a lethal fight.
- **Proposals:**

  - a. **Not for Nublar** — Keep predation as hunting and juvenile chasing harmless under D107. A rough-play substitution against real prey makes the resulting injury hard to interpret.

- **Cost and risk:** Store one record per active pair, at most 50 disjoint pairs among 100 participants. Release it on separation or unload. A simultaneous touch must pay or switch roles only once.

### M81. Home territory

- **Rows:** 221–223 (3 rows).
- **What it is:** A claim has a home centre and a distance gradient that changes the owner's behaviour near the edge. A territorial animal acquires a centre and a 16–64-block dominance-scaled live radius, while owned animals use their roost, home or current position. Home advantage falls linearly to zero at the claim edge and biases roaming toward fresh ground or back inside from the outskirts. Dead on the normal faculty path, dwelling within a claim could move the home centre 5% toward the animal, but the caller passes no active behaviour. (Territory.java:41,62,89 · Territory.java:46 · ExploreHandoff.java:13 · Territory.java:37,54,99)
- **In the paper today:** §3.5 “Home territory, exile, turf wars”.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, D165/D166 and P1b: each species has personal space, adjusted ×0.5–1.5 toward a keeper. A herd uses its area and has no defended land claim.
- **Verdict on merit:** **Nublar better**. Flexible herd areas let keepers rotate paddocks without a former home causing trespass fights.
- **Ruling in the way:** D165/D166 use personal and group space without a defended territory. Keep the rule because a keeper must be able to reconfigure the paddock.
- **Proposals:**

  - a. **Not for Nublar** — A saved home claim and trespass disputes would penalise a keeper moving an established herd into a better enclosure.

- **Cost and risk:** A claimed site per animal can make a moving herd test 100 overlapping home radii. The park already saves group information; no private territorial overlay is required. Rotation between pens must remain possible.

### M82. Exile after a contest

- **Rows:** 224–225 (2 rows).
- **What it is:** A rank contest can banish the loser from a claimed place until its exile expires. A non-household loser withdraws toward 48 blocks and avoids the estimated winner’s location using its own species territory radius for 168,000–72,000 ticks by bravery. Natural territorial radius drops to zero during exile and a territorial wild animal can re-establish a centre at its location when exile expires. (ContestHandoff.java:84 · Territory.java:143 · Territory.java:75,143)
- **In the paper today:** §3.5 “Home territory, exile, turf wars”.
- **What Nublar has for the same job:** Built: DinoGroup tracks rank leadership. Planned, F2.5, D486/D524: a no-damage challenge needs a 10% advantage, has a 1,200–2,400-tick cooldown, and a win/loss moves rank by 10% for one day.
- **Verdict on merit:** **Nublar better**. A rank loss can change who leads while leaving the loser inside the safe fence, especially in a park with only one viable habitat.
- **Ruling in the way:** D165/D166 use personal and group space without a defended territory. Keep the rule because a keeper must be able to reconfigure the paddock.
- **Proposals:**

  - a. **Not for Nublar** — Making a loser leave could force it outside a well-stocked paddock. The loss of rank already gives a visible outcome.

- **Cost and risk:** One herd summary and at most 100 member reads per refresh avoid 9,900 directed checks. Ordinary movement needs no new packets. Expire stale participation when a member unloads.

### M83. Finding and remembering a bed

- **Rows:** 231–234, 236, 238, 487 (7 rows).
- **What it is:** The sleeper probes for a roof, grades possible shelters and confirms it can settle before abandoning a blocked destination. Every 100 ticks a local roof check can register the present ground as a bed or flag a fully enclosed sample for confinement measurement. When needed at most once per 400 ticks, scan every 2-block grid point in a disk of min(nav range,sight/2) around pack, home or self, then test every max(1,floor(roofed/24))th roofed site. After 300 Rest evaluations an animal gives up reaching its bed or pack and can sleep locally, landing if needed and stashing its held loot on ordinary settlement. (Bedding.java:46 · Terrain.java:6 · Bedding.java:72,97,113 · Rest.java:53,77)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0/F2.4, BL 3430 and 4617, herd decision 28: sleep where the herd stops, leaving slots to spread out. Searching for shelter before sleep is explicitly excluded.
- **Verdict on merit:** **Theirs better**. A sheltered bed and a bounded search would make shade and resting space matter without keeping an exhausted animal awake forever.
- **Ruling in the way:** Herd decision 28 and F2.4 BL 4617 exclude shelter search. Reopen only a single bounded attempt because an optional barn should matter without costing a full night of rest.
- **Proposals:**

  - a. **Decision** — Should a sleepy dinosaur favour a reachable sheltered bed before sleeping where it stands? Today: Herd decision 28/F2.4 explicitly makes animals sleep where they stop, with a posting exception for stay. Options: Keep local sleep, or try one nearby shelter site for up to 300 ticks, then settle locally if still safe. Recommendation: Try one site for an unposted adult. The deadline protects welfare when its preferred shelter is blocked. Package: F2.4/F2.5. (Take now 238.)

- **Cost and risk:** A single candidate for 100 sleepy adults still means up to 100 budgeted searches in a window. Keep a failed bed transient; no site packets. A blocked barn or repeated door toggles must not prevent sleep.

### M84. Roost as a home

- **Rows:** 235 (1 row).
- **What it is:** A claimed roost takes priority when a tired animal chooses its sleeping destination. A claimed roost supplies the bed and territory anchor and removing it clears that bed, independently of breeding and eggs. (Bedding.java:35,59 · Halter.java:9)
- **In the paper today:** §3.5 “Wild adult spawning, roosts as homes, whistle storage” · §2 verdict “Nesting. Do animals build nests and lay eggs?”.
- **What Nublar has for the same job:** Planned, F2.4/F2.5, D272 and BL 5069–5075: animals sleep in species windows, with a scaled gap by a resting neighbour. No scored roof-and-bedding search is specified.
- **Verdict on merit:** **Nublar better**. Ground nests and ordinary sleeping sites serve breeding and rest separately, so a single claimable structure need not own both jobs.
- **Ruling in the way:** none. Keep sleep sites separate from a nest's breeding and guarding state.
- **Proposals:**

  - a. **Not for Nublar** — Do not give a bed block exclusive ownership of a dinosaur. The keeper already provides enclosure space and separate breeding nests.

- **Cost and risk:** A broad search issued by 100 animals can repeat the same block probes 100 times. Reuse a short-lived result per site, budget retries and keep probes off the wire. Invalidate it when relevant blocks change.

### M85. Resting near the herd

- **Rows:** 237 (1 row).
- **What it is:** Sleeping animals arrange themselves near familiar packmates instead of all choosing the same point. Without a bed an animal moves within 1.25–2.75 × max(1,width) of its pack centre by guardedness. (Crowding.java:13 · RestHandoff.java:35)
- **In the paper today:** §3.5 “A second sleep-spacing rule”.
- **What Nublar has for the same job:** Planned, F2.5, BL 5069–5075: keep half a block beyond body width by a resting animal. A member also uses its leader's daily sleep offset in F2.0.
- **Verdict on merit:** **Nublar better**. Scaling the resting gap to visible body size prevents big herd members sleeping inside each other without a separate huddle radius.
- **Ruling in the way:** none. Keep one body-scaled resting gap so it also works for mixed ages.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5069–5075 and §3.5 “A second sleep-spacing rule” already give resting neighbours a 0.5-block gap beyond their scaled width.

- **Cost and risk:** One herd summary and at most 100 member reads per refresh avoid 9,900 directed checks. Ordinary movement needs no new packets. Expire stale participation when a member unloads.

### M86. Cornered fight or flight

- **Rows:** 241 (1 row).
- **What it is:** Accumulated evidence that escape is blocked can lower the point at which an animal turns to fight. Each think turns 5% of live fear of a nonowner into anger and lowers the fight line from 0.50 to 0.40. (Knowledge.java:399 · Bend.java:11)
- **In the paper today:** P9 · I1 · design D2.
- **What Nublar has for the same job:** Planned, F2.6, D523/I1 and P9/design D2: count genuine failed flee paths. Only an adult Gallimimus may strike after three consecutive failures, subject to target switches and owner protection.
- **Verdict on merit:** **Nublar better**. A reproducible path-failure count is easier to tune around a real enclosure than a hidden change to a courage score.
- **Ruling in the way:** D13/D485/D488/D523 and P9 constrain standing, protecting young and retaliating when cornered. Keep those exceptions because young, parents and owners need different outcomes.
- **Proposals:**

  - a. **Already in the plan** — I1/P9/design D2 defines the actual failed-path counter and three-failure adult Gallimimus exception. It retains D523's separate retreat test.

- **Cost and risk:** O(1) per terminal escape. Design D2 permits a cornered probe once per 60 ticks via the shared path budget. Count no delayed requests and never turn an owner into a target.

### M87. Measuring an enclosure

- **Rows:** 243–246, 248, 446–448 (8 rows).
- **What it is:** A suspected pocket queues a geometry search that records passable cells, boundaries and a possible opener before the mind decides it is confined. The fill explores allowed media, declaring freedom at the horizon or an axis span over twice species territoryRadius × confinementScale and retaining reachable cells if the search exhausts. One server-wide queue advances one fill in slices of 1,024 expansions, treating unfinished work at 16,384 as free and discarding invalid or dead requests. Pocket measurement skips carried, gripped or deck-mounted bodies and requires a valid start and terrain snapshot padded by 24 blocks. Unused in the shipped hosts: pocket fill counter (#446), pocket pending query (#447), pocket remeasurement hook (#448). (Pocket.java:67 · PocketFill.java:74,125,149 · PocketQueue.java:38,67 · PocketFill.java:54)
- **In the paper today:** I1 · design D2 · §3.5 “Confinement fear and breaking out of a pen”.
- **What Nublar has for the same job:** Planned, F2.5, D40 (BL 5150–5153): a bounded 6,000-block fill confines a fenced herd's journeys to reachable land. P9/I1/design D2 use failed flee attempts for cornering.
- **Verdict on merit:** **Nublar better**. Reusing one herd reachability result for journeys serves the whole paddock without triggering a second expensive flood fill for every frightened animal.
- **Ruling in the way:** Design D2 declines a second pocket fill for cornering and D536 controls fence damage. Keep both because F2.5 already computes a reachable herd area.
- **Proposals:**

  - a. **Already in the plan** — D40 and F2.5 BL 5150–5153 already measures a fenced herd's reachable area with a bounded fill of 6,000 blocks. I1/D2 separately tests actual failed escapes.
  - b. **Improve** — Expose the existing reachable-fill result as open, enclosed or cap reached, plus the number of cells visited, on one clicked herd. Issue zero extra fills for inspection. Package: F2.5. Cost at 100: One cached summary per herd and one on-demand read, even with 100 animals.

- **Cost and risk:** FAUNA's 16,384-cell bound can total 1,638,400 expansions for 100 animals, spread over its server-wide slices. The planned alternative reuses a 6,000-cell herd area and sends only a requested diagnostic.

### M88. Finding space to escape inside a pen

- **Rows:** 247 (1 row).
- **What it is:** A trapped animal can use the measured cells to select a place farther from the threat inside the same enclosure. Inside a trapped pocket the flee target maximizes distance from the threat plus distance from the animal among measured reachable cells. (Pocket.java:148 · Verbs.java:119)
- **In the paper today:** design D2.
- **What Nublar has for the same job:** Planned, F2.5, D40 (BL 5150–5153): a bounded 6,000-block fill confines a fenced herd's journeys to reachable land. P9/I1/design D2 use failed flee attempts for cornering. No flee destination picker reads that cached journey area today.
- **Verdict on merit:** **Theirs better**. One reachable cell can let an animal retreat inside a closed pen without making a second flood fill part of the cornered-fight rule.
- **Ruling in the way:** Design D2 excludes a fresh pocket flood fill for cornering, and P9 counts genuine failed escapes. Keep both: the proposal reads an existing herd area and never invents a failed attempt.
- **Proposals:**

  - a. **Decision** — Should a fleeing animal try a safer reachable cell inside a closed pen before it counts an escape failure? Today: P9/D2 counts actual attempts and D40 measures reachable herd area for journeys. Options: Keep the present candidate choice, or consider one cell from the existing area that increases threat distance, on the same attempt and budget. Recommendation: Try one cached candidate, retaining every D2 success and failure test, so an animal can retreat along the fence without an artificial extra failure. Package: F2.5/F2.6.

- **Cost and risk:** At 100 animals each extra destination can become a path request. Use the existing level/herd budgets, discard stale results and keep routes server-local. Block spam must not force immediate solves.

### M89. Confinement distress, blame and release

- **Rows:** 249–251, 286 (4 rows).
- **What it is:** Confinement can create fear of nearby people, suppress taming and reward the person who releases the animal. Trapped danger builds near the pen centre at about 0.000417 per tick times unspent energy, remaining appetite complement and unbonded share and adds a threat point. A trapped animal can lose up to 0.0000833 like per tick for each visible stranger, moderated by goodwill and owner bond, and wild animals can tell a player they are trapped. A trapped unowned animal blocks normal courtship payment, with a separate reward possible for freeing it. (FaunaMind.java:1444 · ThreatDrive.java:126 · Knowledge.java:1227 · KnowTuning.java:13 · Knowledge.java:253 · Courtship.java:593)
- **In the paper today:** §3.5 “Confinement fear and breaking out of a pen”.
- **What Nublar has for the same job:** Planned, F3.1, D536/F29: only older eligible species can break a qualifying unpowered fence. The raptor and Dilophosaurus break Low Security only, Gallimimus breaks none and no animal breaks live wire.
- **Verdict on merit:** **Nublar better**. A secure healthy exhibit should not blame every passing keeper for its walls, especially when releasing an animal could farm trust.
- **Ruling in the way:** D536 restricts breakage by fence power, security, age and species. Keep those physical constraints so installing a better fence matters.
- **Proposals:**

  - a. **Not for Nublar** — Do not blame passers-by for enclosure walls or pay trust for opening them. Both reward freeing a dangerous animal from a correctly operated paddock.

- **Cost and risk:** Counting passers-by for 100 penned animals would add repeated keeper checks and blame state to save. Omit the mechanic and its release-credit exploit; the existing stress band uses ordinary sync.

### M90. Breaking a paddock boundary

- **Rows:** 252 (1 row).
- **What it is:** A distressed animal can try to break a physical obstruction to escape its measured pocket. When cage danger × fight share reaches the rivalry threshold, a body allowed to grief tries to break nearby blocks within 1.5 every 40 ticks. (FaunaMind.java:1461 · FaunaTicker.java:246)
- **In the paper today:** §3.5 “Confinement fear and breaking out of a pen” · design D2.
- **What Nublar has for the same job:** Planned, F3.1, D536/F29: only older eligible species can break a qualifying unpowered fence. The raptor and Dilophosaurus break Low Security only, Gallimimus breaks none and no animal breaks live wire.
- **Verdict on merit:** **Nublar better**. Power, fence class and animal size give the keeper reliable containment choices, whereas distress alone can defeat a properly built park.
- **Ruling in the way:** D536 restricts breakage by fence power, security, age and species. Keep those physical constraints so installing a better fence matters.
- **Proposals:**

  - a. **Already in the plan** — F3.1 F29/D536 already governs which grown animals can break which unpowered fence, including the Gallimimus exception.
  - b. **Not for Nublar** — Generic cage damage from confinement would defeat an appropriate live fence and make safe park construction unpredictable.

- **Cost and risk:** A broad search issued by 100 animals can repeat the same block probes 100 times. Reuse a short-lived result per site, budget retries and keep probes off the wire. Invalidate it when relevant blocks change.

### M91. Taming stages and ownership completion

- **Rows:** 253–256, 483–484 (6 rows).
- **What it is:** Each keeper can advance independently from wild acquaintance through accepted and familiar stages before the animal becomes owned. Each player independently reaches Accepted when a tameable unowned animal regards that player as PACK. While PACK, familiarity must reach clamp(0.25 + 0.85 × comfort,0.30,0.95), where comfort averages dominance, nerves and lack of sympathy. A separate 16-player record trims a lowest rung other than the current writer and saves rung, ask, first touch and successful bucks, while transient repetitions and partial play progress rebuild. (Courtship.java:58,66 · Knowledge.java:119 · Courtship.java:66,714,724 · mind.json:taming.familiar_line (0.25 → 1.1 by comfort) · Courtship.java:757,775 · ActMemory.java:7)
- **In the paper today:** P6 · P13 · design D6 · §2 verdict “Taming. Does winning trust go through stages with species requests?” · §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D287/D495: care builds trust to a species-scaled base of 100. Calm presence inside 16 blocks earns 1/minute, with hunger, stress and feeding gates.
- **Verdict on merit:** **Nublar better**. A keeper can raise a dinosaur from the lab and earn trust during ordinary care without completing a second species-specific progression ladder.
- **Ruling in the way:** Paper §3.5 declines the request ladder, bucking minigame and bond levels. Keep basic trust attainable through ordinary care.
- **Proposals:**

  - a. **Already in the plan** — D286/D287/D495 plus P6/P13/design D6 carry calm care, diet rewards and feedback without species-specific quests.
  - b. **Not for Nublar** — A Wild–Accepted–Familiar quest chain and per-species ritual catalogue would make taming compete with fossil, DNA and egg progression.

- **Cost and risk:** Sixteen courtship records for each of 100 animals could add 1,600 saved player–animal records before request state. Keep ownership server-authoritative and do not let another keeper complete someone's saved ceremony.

### M92. Choosing and expiring species requests

- **Rows:** 257–260, 421, 501, 504 (7 rows).
- **What it is:** The species request catalogue chooses a permitted request from current wants and the player's current rung, then retires stale requests. The ordered species list supplies available checks, delivery modes, hand requirements and matching conditions, and hunger, loneliness, contentment and other wants select among eligible entries. The highest max(desire,0.3) × receptivity weight × 0.35^(recent acts plus missed asks) wins, with list order breaking ties and begging or heed capable of taking precedence. A selected request can time out after 1,200 ticks for a meal, supplied prey, gift or heed, unless the same check is still actively solicited. Unused in the shipped hosts: ritual defence eligibility (#504). (Checks.java:12 · Check.java:6 · Courtship.java:269,404 · ActMemory.java:7 · Courtship.java:277,324 · mind.json:taming.ask_patience_ticks)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels” · §2 verdict “Taming. Does winning trust go through stages with species requests?”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D287/D495: care builds trust to a species-scaled base of 100. Calm presence inside 16 blocks earns 1/minute, with hunger, stress and feeding gates.
- **Verdict on merit:** **Nublar better**. The keeper's next useful act already follows diet and stress; an eleven-request catalogue adds a training curriculum to each exhibit.
- **Ruling in the way:** Paper §3.5 declines the request ladder, bucking minigame and bond levels. Keep basic trust attainable through ordinary care.
- **Proposals:**

  - a. **Not for Nublar** — An election over eleven request types, with posture gates and a 1,200-tick timeout, would compete with meeting the animal's actual care needs.

- **Cost and risk:** Eleven request candidates per choosing subject can mean 1,100 eligibility checks for 100 animals, plus saved per-keeper progress. The simple care rule requires no request packets and no rerollable reward.

### M93. Telling a keeper what an animal wants

- **Rows:** 261, 515, 518 (3 rows).
- **What it is:** A keeper gets a cue when a request first becomes relevant and can inspect the current request and its outcome. The mind announces an untold request when its courter is present and publishes species ritual progress and outcomes for the book or display. A request created out of range can remain untold and its first later present evaluation sends the cue once, independently of choosing a new request. A wild animal sends a per-player hand gesture cue within 32 blocks and withdraws it from players who leave its eligible set. (Courtship.java:294,317 · DragonBase.java:95 · Courtship.java:289,294,317 · PettingComponent.java:124,140)
- **In the paper today:** P13 · design D6 · §2 verdict “Readable behaviour. Can a player see what a wild animal wants, or why to wait?”.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, P13/design D6: one plain reason with no number accompanies the breeding line, including the cause of a paused order or blocked taming gain.
- **Verdict on merit:** **Nublar better**. One readable reason tells a keeper what to change without filling the screen with hidden ritual requirements.
- **Ruling in the way:** D149 as amended by P13 allows one reason beside the breeding line. Keep that limit so hovering over a herd remains readable.
- **Proposals:**

  - a. **Already in the plan** — P13/design D6 already allocates one nonnumeric cause beside the breeding line and delivers it to the relevant viewer. (Take now 261.)

- **Cost and risk:** One reason for the relevant viewer on a state change. Do not broadcast 100 animals' private trust rows. Verify subject, range and expiry before displaying it.

### M94. Credit for repeated care

- **Rows:** 262–268, 276, 482, 517 (10 rows).
- **What it is:** The mind prices care by act, recency and appetite, with a sitting cap and a temporary loss of eligibility after harm. Per-player repeat counts halve every 1,200 ticks in courtship or 6,000 for keeping, with ordinary pay retained at 0.65 raised to the effective count. Food credit in one sitting is limited by a 0.12 value budget and 3.74 meal-count units, scaled down by previous food in the sitting. A blow credited to a keeper blocks ordinary paying interactions with that keeper for 100 ticks and can immediately reduce like. (ActMemory.java:17,39 · Courtship.java:678 · Courtship.java:600 · mind.json:taming.sated_clear (0.35) · Knowledge.java:241,324,833 · mind.json:taming.careful_ticks)
- **In the paper today:** P1a · P6 · design D1 · design D6 · §2 verdict “Taming. Does winning trust go through stages with species requests?”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D495 and P6/design D6: a calm, eligible hand meal earns 10 trust, a favourite 15 and a treat 20. The last hand-filler earns 2 for a feeder meal and hopper fills earn zero.
- **Verdict on merit:** **Nublar better**. A meal cooldown and explicit harm costs make repeated feeding understandable, while an invisible sliding payment scale makes honest care hard to read.
- **Ruling in the way:** D163/D286 and P1a set the stress gate and harm cost. Keep them as sufficient until play shows that caring immediately after a hit undoes the penalty too easily.
- **Proposals:**

  - a. **Already in the plan** — D286/P6 settle hand-meal limits and P1a sets the direct trust cost of a hit.
  - b. **Decision** — Should hitting an animal lock that keeper out of positive care for 100 ticks? Today: P1a removes 20 trust and D163 gates gain on stress below 20, with no separate 100-tick lock. Options: Keep existing harm and stress gates, or set a five-second keeper-specific no-credit timer. Recommendation: Keep the existing gates because the loss already exceeds an ordinary hand meal and an additional invisible timer would need another explanation. Package: F2.6. (Take now 268.)

- **Cost and risk:** At most 100 animals can react to one keeper's input. Validate actor, range and cooldown on the server, persist only earned or ordered state and send feedback only to its intended recipient.

### M95. Respecting a warning

- **Rows:** 269–270 (2 rows).
- **What it is:** An animal can recognise a player stopping at its warning or backing away, and credit that as a handling act. A visible, calm courter who remains still when warned or crouch-closes outside the respect line can earn HEED after 100 qualifying ticks, base 0.12 with units at least 0.3. When a warning or inspection settles, retreating without fresh pressure can earn a separate HEED payment if the species recognizes approach. (Knowledge.java:1163,1177 · Courtship.java:163 · Knowledge.java:1168)
- **In the paper today:** P1b · design D1 · §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, D165/D166 and P1b: each species has personal space, adjusted ×0.5–1.5 toward a keeper. A herd uses its area and has no defended land claim. Design D1 tests cancellation outside the adjusted distance.
- **Verdict on merit:** **Nublar better**. Ending the warning when the keeper backs out already teaches a safe handling distance without awarding trust for repeated provocation.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Already in the plan** — P1b/design D1 tests warning cancellation outside the keeper-specific line: one Triceratops test warns at 8.5 blocks and cancels at 8.9.
  - b. **Not for Nublar** — Let backing out of range end the warning under D165/P1b. Paying additional trust for warning and retreat would allow a keeper to farm the same provocation.

- **Cost and risk:** At most 100 animals can react to one keeper's input. Validate actor, range and cooldown on the server, persist only earned or ordered state and send feedback only to its intended recipient.

### M96. Hand feeding and favourite foods

- **Rows:** 271–272 (2 rows).
- **What it is:** A valid hand meal credits the person who delivered it, with a larger award for the right food. A direct meal credits its player at delivery share 1 and base 0.05, with appetite proportional to craving × (0.1 + 0.9 × hunger). For eligible courting meals the favourite multiplies food units by 1.5 and a special treat by 2. (Delivery.java:3 · Kindness.java:6 · DragonBase.java:348 · Knowledge.java:872)
- **In the paper today:** P6 · design D6 · §2 verdict “Taming. Does winning trust go through stages with species requests?”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D495 and P6/design D6: a calm, eligible hand meal earns 10 trust, a favourite 15 and a treat 20. The last hand-filler earns 2 for a feeder meal and hopper fills earn zero.
- **Verdict on merit:** **Same**. An eligible meal and a species favourite reward attentive feeding in ways the player can repeat intentionally.
- **Ruling in the way:** none. Keep the higher favourite-food rewards because species knowledge is useful during routine care.
- **Proposals:**

  - a. **Already in the plan** — D286 and P6/design D6 already pay 10/15/20 on eligible hand feeding, preserve the hunger and time gates, and credit the player who fed the animal. (Take now 271–272.)

- **Cost and risk:** Server accepts at most one eligible hand-feed per 2,400 ticks per animal, hence up to 100 paid hand-feeds per cooldown interval across 100 animals. Persist trust, debit the food once and tell only its provider.

### M97. Recognizing a food or prey provider

- **Rows:** 175, 273–274, 513–514 (5 rows).
- **What it is:** Food dropped, offered or presented as live prey can make the animal identify a person as its provider. A dropped meal can credit its original giver at half the hand-delivery share even if it is eaten later. A recognized kill of supplied prey credits the identified provider at twice hand delivery, with aggression weighting the prey act. A leashed or tethered EATS animal gets live-prey value × unguarded share, with holder manner considered separately and its provider credited at the kill. (Delivery.java:3 · FaunaBase.java:2306 · FaunaWorldEvents.java:169 · Knowledge.java:1974)
- **In the paper today:** P6 · design D6.
- **What Nublar has for the same job:** Planned, F2.6, D286/D495 and P6/design D6: a calm, eligible hand meal earns 10 trust, a favourite 15 and a treat 20. The last hand-filler earns 2 for a feeder meal and hopper fills earn zero.
- **Verdict on merit:** **Nublar better**. Credit for a real hand action or a filled feeder is easier to attribute than loose meat, a led animal or prey that wandered near a keeper.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Already in the plan** — D495's last hand-filler credit and P6's delivered hand feed already identify the player in the two approved food channels.
  - b. **Not for Nublar** — A led prey animal or a tossed item is weak evidence of who provided the meal and can be passed back and forth to farm credit.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### M98. Giving a trinket

- **Rows:** 275 (1 row).
- **What it is:** A proffered nonfood object can satisfy a species request and pay the giver in social credit. An eligible species can accept a gift at share 1 and base 0.16, weighted by mean energy and sympathy, with no new gift request when laden. (Knowledge.java:864 · Courtship.java:451,621)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A species-specific shiny gift might suit a small collector, but turning valuables into trust would detach taming from animal care.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Not for Nublar** — Trinkets would let a wealthy keeper buy affection without learning diet or managing stress.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### M99. Quiet time, rest and walks with a keeper

- **Rows:** 277–279, 426 (4 rows).
- **What it is:** A keeper can gain credit for remaining calmly present, resting beside the animal or accompanying it on a walk. Calm company pays for any visible courter or an unseen courter estimated within 16 blocks, with a 15–30-minute familiarity scale and up to 0.25 × familiarity like per minute. An accepted sleeping animal can credit a nearby keeper’s restful company within 8 blocks, with companionship evaluated on a 1,200-tick cadence. A requested walk credits movement together and energy weights the act, while a tame can credit both moving faster than 0.05 blocks/tick. (Knowledge.java:490,1416 · Courtship.java:686 · Knowledge.java:1449 · Courtship.java:425,618 · FriendDrive.java:30 · Knowledge.java:1455)
- **In the paper today:** §2 verdict “Taming. Does winning trust go through stages with species requests?” · §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D287/D495: care builds trust to a species-scaled base of 100. Calm presence inside 16 blocks earns 1/minute, with hunger, stress and feeding gates.
- **Verdict on merit:** **Nublar better**. Calm time in the paddock already rewards a keeper for being present without encouraging them to follow or wake a resting animal.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Already in the plan** — D286/design D1 gives one trust per 1,200 eligible nearby ticks within 16 blocks. It already pays a keeper for quiet proximity.
  - b. **Not for Nublar** — Separate rewards for accompanying sleep and walking would pay again for the same calm minute.

- **Cost and risk:** At most 100 animals can react to one keeper's input. Validate actor, range and cooldown on the server, persist only earned or ordered state and send feedback only to its intended recipient.

### M100. First physical contact

- **Rows:** 280 (1 row).
- **What it is:** A held-out hand can satisfy a species' first-contact test and count toward befriending an unfamiliar animal. A held-out hand must satisfy species item, posture and duration constraints before marking first touch, with a click unable to skip a required hold. (Touch.java:6 · Courtship.java:517)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D287/D495: care builds trust to a species-scaled base of 100. Calm presence inside 16 blocks earns 1/minute, with hunger, stress and feeding gates. There is no physical first-touch gate.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. An observable head or body contact could help a keeper judge approach distance, but reaching the hitbox must never substitute for safe handling.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Not for Nublar** — A mandatory first touch adds a taming gate and rewards reaching into a dangerous enclosure, while crouch and feeding already signal a safe approach.

- **Cost and risk:** Validate reach against the selected animal and keeper; no 100-animal scan. A persistent first-touch ritual would require per-keeper state and reject click spam. The existing food interaction needs neither extra packet nor gesture timer.

### M101. Petting familiar animals

- **Rows:** 281, 519 (2 rows).
- **What it is:** A familiar animal accepts or rejects touch according to contact reach and its present attitude. A tolerated stroke mainly earns familiarity at base 0.2, while hated grooming or an unwanted stroke can add one-third pressure and show a rebuff. A petting hold can continue when the player’s eye is within six blocks of the main body or any multipart hit box, provided the hand and player state remain eligible. (Courtship.java:529 · Knowledge.java:947 · PettingComponent.java:150,168)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D287/D495: care builds trust to a species-scaled base of 100. Calm presence inside 16 blocks earns 1/minute, with hunger, stress and feeding gates. There is no accepted-touch or rebuff interaction.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A familiar animal accepting a touch is a readable reward, provided reaching through the fence cannot become an unlimited source of trust.
- **Ruling in the way:** D286/D495 reserve trust gains for care and D287 handles safe approach. Keep both: an acknowledgment can be visible without changing trust.
- **Proposals:**

  - a. **Decision** — Should a familiar dinosaur accept a keeper's touch without awarding additional trust? Today: D286/D495 award trust for specified care acts only. There is no separate non-paying touch acknowledgment. Options: Keep care as today, or let an already calm familiar animal acknowledge one reachable touch per 1,200 ticks, with no trust payment. Recommendation: Limit this to an optional calm acknowledgment using its existing look so contact is a reward without becoming a grind. Package: F2.6.

- **Cost and risk:** At most 100 animals can react to one keeper's input. Validate actor, range and cooldown on the server, persist only earned or ordered state and send feedback only to its intended recipient.

### M102. Recognizing help in a fight or hunt

- **Rows:** 179, 284–285 (3 rows).
- **What it is:** A keeper who protects an animal or helps run down its quarry can receive credit for participating in the encounter. A player hitting a known enemy can earn a DEFEND act at base 0.15 × severity, weighted by low bravery, even though DEFEND is absent from the elective ask filters. A witnessed player blow on the animal’s actual quarry can pay base 0.15 hunt-together credit, weighted by aggression. A visible HUNT_TOGETHER requester within 16 blocks raises a prey bid to at least 0.35 × need when quarry is available. (Knowledge.java:1001 · Courtship.java:378,613 · Knowledge.java:469 · Courtship.java:620 · PreyDrive.java:35 · DragonChecks.java:15)
- **In the paper today:** §3.5 “Trust credit for a player seen defending a mate” · P2 · design D1.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, P2/P27/design D1: a group member that can see harm to a mate records the attacker, at roughly a quarter of direct fear and twice that for young.
- **Verdict on merit:** **Nublar better**. Preserving a record of who attacked the herd is valuable, while granting trust for a staged rescue would reward putting a tame in danger.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Not for Nublar** — Keep the §3.5 deferral of trust for defending a mate. A keeper could repeatedly bring a captive prey or hostile mob to the fence to stage a rescue.

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### M103. Bond levels and unlocks

- **Rows:** 288–289 (2 rows).
- **What it is:** After ownership, further care builds a bond whose successive levels unlock additional interactions. For a tolerated known player with positive like, a qualifying keeper act adds up to 105 × payment × prior familiarity to bond, capped at 1,000. The level is min(10,1 + floor(bond/100)), so level 6 starts at 500, level 7 at 600, level 9 at 800 and level 10 at 900. (Knowledge.java:324,342 · SocialBook.java:398 · SocialBookTuning.java:58 · MindContext.java:151)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels” · §2 verdict “Taming. Does winning trust go through stages with species requests?”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D287/D495: care builds trust to a species-scaled base of 100. Calm presence inside 16 blocks earns 1/minute, with hunger, stress and feeding gates.
- **Verdict on merit:** **Nublar better**. One attainable ownership threshold gives the keeper a complete tame without another ten levels of repetitive care.
- **Ruling in the way:** Paper §3.5 declines the request ladder, bucking minigame and bond levels. Keep basic trust attainable through ordinary care.
- **Proposals:**

  - a. **Not for Nublar** — Additional unlocks at ten bond levels would convert routine feeding into a grind for commands the park needs as soon as it has a tame.

- **Cost and risk:** A 1,000-point bond plus ten unlock bands per owned animal would add saved state for up to 100 tames. Current trust already persists; no extra level packets or repeatable unlock rewards are needed.

### M104. Stay, follow and movement orders

- **Rows:** 303–307, 521–525 (10 rows).
- **What it is:** Stay records a post and Follow pursues an owner, with handling for a hidden owner, reload, old commands and acknowledgements. Stay records a position, walks back when displaced and can doze after 1,200 safe ticks at the post. Command and home are saved by the body, the mind saves post and last owner evidence and recomputes compliance after reload. After over 200 ticks hidden nearby, Follow remembers the blocked position and suspends catch-up until sight or owner displacement changes it. (Obey.java:85,105 · ObeyHandoff.java:22 · CommandComponent.java:62 · Obedience.java:125 · Obey.java:126)
- **In the paper today:** P13 · P17 · design D6 · design D11 · §2 verdict “Does an order pass or fail against the animal's current compliance?”.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, D496 and BL 3211: follow, stay, defend and go there remain set across urgent needs. A staying animal can eat or drink, returns to its saved post and sleeps there.
- **Verdict on merit:** **Nublar better**. A saved stay post and explicit follow thresholds let a keeper bring an animal back without making a hidden barrier trigger 100 repeated path requests.
- **Ruling in the way:** D496 reserves four deliberate orders. Keep the owner's instruction legible while higher-priority needs interrupt it.
- **Proposals:**

  - a. **Already in the plan** — F2.0 BL 3211 and D496 specify the saved stay spot, return after urgent needs and sleeping on the spot. F2.6 BL 5605–5610 defines follow at 7, stop at 2 and checked teleport beyond 18 blocks. Preserve the saved station; the special FAUNA doze and compliance modifiers have no separate Nublar adoption. (Take now 303–304.)
  - b. **Improve** — After one genuinely failed follow path while the owner is hidden, hold that failed destination for up to 200 ticks. Clear on renewed sight or a changed destination and retain the approved beyond-18 teleport check. Package: F2.6. Cost at 100: One transient position and expiry for each blocked follower, at most 100, with fewer paths. (Take now 307.)

- **Cost and risk:** One order and saved station per tame. A hidden-owner backoff adds up to 100 transient position/expiry pairs and reduces requests; server still validates checked teleport beyond 18 and rate-limits owner packets.

### M105. Directing a tame in combat

- **Rows:** 308–310, 405 (4 rows).
- **What it is:** An owner can direct, cancel or prompt a tame's attack and the animal can take the owner's side in a fight. An owner urge creates a target contact even without prior sight and bends it toward attack at strength at least 0.6, retaining recent urging for 600 ticks. A stand-down urge calms a known target at the owner’s word strength or closes the pair session for a missing target. At bond level 6 an observing tame can join an owner attacking a known non-household victim unless ordered Stay, with word strength at least 0.6. Unused in the shipped hosts: unused urge probe (#405). (Urged.java:6 · Urges.java:16 · Urges.java:19 · Knowledge.java:1656 · Knowledge.java:1645 · mind.json:social.side_level)
- **In the paper today:** P13 · design D6 · §2 verdict “Does an order pass or fail against the animal's current compliance?”.
- **What Nublar has for the same job:** Planned, F2.6, D496, BL 5605–5611: a tame in defend mode follows and copies the owner's last attacker or victim, with owner, range and one-packet-per-tick validation.
- **Verdict on merit:** **Nublar better**. An explicit defend order with owner and target checks is safer around visitors than automatically joining every fight a keeper starts.
- **Ruling in the way:** D496 reserves four deliberate orders. Keep the owner's instruction legible while higher-priority needs interrupt it.
- **Proposals:**

  - a. **Already in the plan** — D496 and BL 5593–5611 already authorise defend: a following tame copies the owner's last victim or attacker, with owner, range and packet checks.
  - b. **Not for Nublar** — Do not also start uncommanded fights from a keeper's gestures. Changing out of defend should be sufficient to call off its owner-directed work.

- **Cost and risk:** At most 100 animals can react to one keeper's input. Validate actor, range and cooldown on the server, persist only earned or ordered state and send feedback only to its intended recipient.

### M106. Rider-selected target lock

- **Rows:** 311 (1 row).
- **What it is:** A rider can explicitly select and release a target independently of the mount's automatic reactions. At bond level 6 the controlling rider can explicitly lock a living target other than self or mount within 96 blocks, issue an attack urge, or clear the lock. (LockComponent.java:105,120 · mind.json:social.lock_level (6))
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned after Beta, D487/L1: three rideable species and a species seat locator. Riding controls and combat behaviour have no approved implementation here.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A rider choosing one marked quarry could give late-game mounts precise control in a crowded mixed paddock.
- **Ruling in the way:** D487 puts three rideable mounts after Beta. Keep it so a transport feature does not become a prerequisite for exhibit care.
- **Proposals:**

  - a. **Later** — D487 riding: retain one explicit rider-selected target until invalid or dismounted, with server owner and range checks. Compare against the standard defend order when the three mounts are designed.

- **Cost and risk:** One target per active rider, at most 100 locks for 100 animals. Resolve living target, owner, distance and dismount on the server; a client cannot retain an out-of-range lock.

### M107. Mounted automatic defence

- **Rows:** 516 (1 row).
- **What it is:** A mounted animal may defend its rider without the rider explicitly locking a target. At bond level 6 a ridden tame independently selects the nearest live enemy in strike range after subtracting half the target’s width, excludes the rider and strikes when ready. (LockComponent.java:135,145 · mind.json:social.guard_level (6))
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned after Beta, D487/L1: three rideable species and a species seat locator. Riding controls and combat behaviour have no approved implementation here.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A dinosaur ridden through a crowded gate should stay under the rider's control instead of choosing a stranger to attack automatically.
- **Ruling in the way:** D487 puts three rideable mounts after Beta. Keep it so a transport feature does not become a prerequisite for exhibit care.
- **Proposals:**

  - a. **Not for Nublar** — A mounted tame should not acquire victims on its own. Leave combat to a future deliberate rider action or the existing defend command when unmounted.

- **Cost and risk:** A mounted guard would check nearby candidates on the server for each ridden animal and retain only the chosen enemy. No independent persistent target or auto-attack sync is needed if the rider must choose.

### M108. Weapon selection and attack commitment

- **Rows:** 330–334, 492 (6 rows).
- **What it is:** Combat selects a usable weapon, holds its commitment, checks ranged opportunities and decides when to close. Prey hunting uses melee, while combat can choose a ready ranged option by reach, target speed and a pair draw biased by mean nerves and lack of bravery. An eligible ranged burst needs sight and aim, useful range (normally up to 20 blocks), enough fuel to start (25 ticks) and releases when spent at 4 or when its firing premise fails. Energy sets dwell from 30 to 10 ticks and a seeded leap wait from three to eight dwell rhythms. (Engage.java:45,91 · Armament.java:3 · Engage.java:99,125,259 · EngageTuning.java:3 · Engage.java:351,356)
- **In the paper today:** P5 · P7 · design D4 · design D7.
- **What Nublar has for the same job:** Planned, F2.5, D53/D59/D60 and P7/design D4: lone sprint distance ranges from 6 to 14 blocks with genes, a careful hunter can approach from behind, and pack roles remain set by the leader.
- **Verdict on merit:** **Nublar better**. An animal with known attack ranges, wound penalties and recovery is readable to the keeper, while a second weapon auction can hide why it never closes.
- **Ruling in the way:** D53/D59/D60 with P7 keep species hunts and allow limited inherited approach variation. Keep their visible differences without making every prey choice an eight-style contest.
- **Proposals:**

  - a. **Already in the plan** — P5/design D7 scales an affected strike to 60%, and D53/D59/P7 plus D529 specify when species stalk, close, strike and recover.
  - b. **Not for Nublar** — A generic utility contest between every weapon would make a dinosaur switch away from the species attack a keeper has learned to recognise.

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### M109. Breaking off a fight

- **Rows:** 335–337, 478, 494 (5 rows).
- **What it is:** Frustration, failure to close or the opponent pursuing can make a combatant disengage or turn again. Outside food hunts, unanswered hits add 0.02 frustration per think, own hits relieve 0.4 and quiet removes 0.005, prompting withdrawal at the patience line and recovery at 55% of it. A combatant hit after it begins backing away turns and commits to the attacker. An engagement compares distance every 30 evaluations and detects failure to gain roughly 0.75 blocks to distinguish an outrunning target. (Engage.java:313,360 · EngageTuning.java:3 · Engage.java:326 · Engage.java:295)
- **In the paper today:** P9 · P21 · design D2 · design D5.
- **What Nublar has for the same job:** Planned, F2.6, D13/D485/D488/D523: species response, young and family protection, owner/target switches and the retreat recheck every 20 ticks constrain retaliation.
- **Verdict on merit:** **Nublar better**. Species retreat, the low-health exception and a measured no-progress timeout are easier to reproduce than frustration accumulating toward an opaque break-off.
- **Ruling in the way:** D13/D485/D488/D523 and P9 constrain standing, protecting young and retaliating when cornered. Keep those exceptions because young, parents and owners need different outcomes.
- **Proposals:**

  - a. **Already in the plan** — D13/D523/P21 keep the retreat ratio and its exceptions. D389 ends a hunt after 200 ticks without progress, and D529 handles post-strike movement.

- **Cost and risk:** D389 needs a best gap, health and elapsed-time check per active hunter. D523 rechecks retreat every 20 ticks (about five per tick for 100 evenly phased fighters). No extra client model or writable combat state.

### M110. Movement-style selection

- **Rows:** 338–344, 493, 498, 500 (10 rows).
- **What it is:** Eight movement styles compete under a persistent brief that carries posture, allowed modes and the attacker's working distance. A situation, subject and rounded distance band identify the goal, with a 10-evaluation premise grace, cached pending waypoints and reselection on failure. Across legal styles, species aptitude × a clamped 0.6–1.4 trait prior × squared four-axis affinity decides, with ×1.08 for the incumbent and Close as a zero-score fallback. Hunt permits eight styles, Fight six, display three, Space two, court three and social five, with selector Flee options bypassed by normal direct escape. (Maneuver.java:45 · ManeuverRunner.java:20 · MoveStyles.java:109,156 · MoveStylesTuning.java:3 · MoveStyles.java:40,48,55 · Verbs.java:96,151)
- **In the paper today:** P7 · design D4 · §2 verdict “Does a lone hunter's approach vary by individual?”.
- **What Nublar has for the same job:** Planned, F2.5, D53/D59/D60 and P7/design D4: lone sprint distance ranges from 6 to 14 blocks with genes, a careful hunter can approach from behind, and pack roles remain set by the leader.
- **Verdict on merit:** **Nublar better**. A few inherited changes to a species' hunting style give the Sequencer visible effects while preserving the pack leader's tactics.
- **Ruling in the way:** D53/D59/D60 with P7 keep species hunts and allow limited inherited approach variation. Keep their visible differences without making every prey choice an eight-style contest.
- **Proposals:**

  - a. **Already in the plan** — P7/design D4 already bounds sprint, patient ambush and rear approaches without displacing fixed pack roles.
  - b. **Not for Nublar** — Retain D4's legal approach choice and required stalk fallback. Letting a hunter fall back to an excluded close attack or run eight style bids would undermine its species behaviour.

- **Cost and risk:** Design D4 checks at most three legal approaches on the 20-tick step. In a 100-member pack only the leader chooses; 100 lone hunters average five choices per tick when phased. No per-member waypoint packets.

### M111. Closing to body-sized striking distance

- **Rows:** 345, 505 (2 rows).
- **What it is:** A closing animal steers toward a ring around its opponent, allowing space for both bodies and the attack. Close leads a moving target by min(20 ticks,3 × gap in blocks), dwelling in contact below grip 0.5 or passing through beyond the band above it. A maneuver adds clearance for both bodies and sets the outer working radius to at least the inner bound plus the mover’s width. (CloseManeuver.java:48,96 · MoveStyles.java:240 · MoveStyles.java:211,251 · Subject.java:6)
- **In the paper today:** P7 · design D4 · §2 verdict “Movement. Does a walking animal check that its body fits the next space?”.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, BL 3400, D529: size sets reach and fit width, and the post-strike arc uses reach plus 2 blocks. No general outer approach ring one mover-width wide is specified.
- **Verdict on merit:** **Same**. Using both bodies' size prevents a hatchling or a large adult trying to occupy its target's centre.
- **Ruling in the way:** none. Clearance and strike reach should remain separate so large bodies can approach without gaining a longer attack.
- **Proposals:**

  - a. **Improve** — For closing, derive the inner ring from the existing reach between the two scaled bodies and keep the outer approach boundary at least one mover width beyond it, without extending hit reach. Package: F2.5/F2.6. Cost at 100: Two widths and one boundary calculation per target change, at most 100 active hunters. (Take now 505.)

- **Cost and risk:** At most 100 current-target ring calculations on a simultaneous target change. Use the existing size and movement sync; keep hit validation separate so a wider ring never grants longer attack reach.

### M112. Ground circling

- **Rows:** 346 (1 row).
- **What it is:** A fighter can arc sideways around its opponent while retaining striking distance. Arc advances 45–75° on one side and corrects radius fully inside the minimum or by 35% outside, aborting on excessive closure, opening or separation. (ArcManeuver.java:49,76 · ManeuverTuning.java:78)
- **In the paper today:** P7 · design D4.
- **What Nublar has for the same job:** Built: HerdMoveControl steers with a 10-degree-per-tick turn limit. Planned, F2.5/F2.6, D525/D529: combat braking and a 30–90° recovery arc at reach plus 2 blocks.
- **Verdict on merit:** **Same**. A defined recovery arc lets a predator reposition after a strike while giving the keeper a consistent side to evade.
- **Ruling in the way:** none. Keep a fixed recovery side during the encounter so the predator's next motion can be anticipated.
- **Proposals:**

  - a. **Already in the plan** — D529 and BL 5689 already give a predator a 30–90° recovery arc, fixed side through the encounter, at strike reach plus 2 blocks.

- **Cost and risk:** One side and arc target per fighter, at most 100 current arcs. Reuse the existing walk motion and server path budget, keep the choice through the fight and clear it when the encounter ends.

### M113. Rear flanking

- **Rows:** 347 (1 row).
- **What it is:** A flanking approach aims for the opponent's rear and can switch side as the approach develops. Flank samples four legal rearward points over a 60° fan, steps up to 45°, seeks facing dot below −0.15 and reaims if prey turns over 35°. (FlankManeuver.java:34,59 · Ground.java:12)
- **In the paper today:** P7 · design D4.
- **What Nublar has for the same job:** Planned, F2.5, D53/D59/D60 and P7/design D4: lone sprint distance ranges from 6 to 14 blocks with genes, a careful hunter can approach from behind, and pack roles remain set by the leader.
- **Verdict on merit:** **Same**. A careful hunter approaching from behind already gives a lone predator a legible advantage when its quarry looks away.
- **Ruling in the way:** D53/D59/D60 with P7 keep species hunts and allow limited inherited approach variation. Keep their visible differences without making every prey choice an eight-style contest.
- **Proposals:**

  - a. **Already in the plan** — P7/design D4 already permits a careful lone hunter to choose the rear approach, while coordinated packs retain the leader's reserved places.

- **Cost and risk:** At 100 animals each extra destination can become a path request. Use the existing level/herd budgets, discard stale results and keep routes server-local. Block spam must not force immediate solves.

### M114. Retreat footwork

- **Rows:** 348, 441–442, 497 (4 rows).
- **What it is:** Withdrawal chooses separation and possible hops and gives a fleeing animal a defensive posture. Withdraw samples four bearings over 30° for hops of 10–22 blocks by nerves, seeking 1.5 blocks of slack for ten updates, with fear adding up to 24 blocks of combat separation. Dead in the shipped hosts, an accessor exposes the separation requested by a withdrawal. The flee selector permits withdraw or cover and raises its concealment preference from 0.4 to 0.9 as health falls, although the normal Flee behaviour sends a direct escape destination. Unused in the shipped hosts: withdraw hop query (#442). (WithdrawManeuver.java:53,80 · MoveStyles.java:216 · WithdrawManeuver.java:34 · Posture.java:31 · MoveStyles.java:48)
- **In the paper today:** P9 · P21 · design D2 · design D5.
- **What Nublar has for the same job:** Planned, F2.6, D13/D485/D488/D523: species response, young and family protection, owner/target switches and the retreat recheck every 20 ticks constrain retaliation.
- **Verdict on merit:** **Nublar better**. A species-appropriate retreat is easier for a keeper to anticipate than a jump on every withdrawal from striking range.
- **Ruling in the way:** D13/D485/D488/D523 and P9 constrain standing, protecting young and retaliating when cornered. Keep those exceptions because young, parents and owners need different outcomes.
- **Proposals:**

  - a. **Already in the plan** — D13/D523 and P21 govern withdrawal. F2.5 D525 sets species braking rather than giving every animal a retreat hop.

- **Cost and risk:** Check D523 retreat at 20-tick intervals, about five evaluations/tick when 100 combatants are evenly phased. Reuse movement sync; discard the old withdrawal target on unload so it cannot drive a stale hop.

### M115. Hiding, creeping and holding position

- **Rows:** 349–352, 435 (5 rows).
- **What it is:** A stalker can seek cover, creep, hold still when observed or freeze until its situation changes. Cover scores eight positions out to twice spring distance for occlusion, taking the first concealed position or the least observed open alternative. Creep walks at 35% pace to 0.8 × spring range short of prey, refreshing a point after 2 blocks of motion. Freeze holds still for an energy-based dwell and loses its premise when the target enters spring range, even in open ground. (CoverManeuver.java:42,71 · ManeuverRunner.java:141 · CreepManeuver.java:22,46 · StillManeuver.java:26 · MoveStyles.java:119)
- **In the paper today:** P7 · design D4 · §2 verdict “Does a lone hunter's approach vary by individual?”.
- **What Nublar has for the same job:** Planned, F2.5, D60 and BL 5244–5253: a hungry raptor or Dilophosaurus hides near water or a feeder for 600–1,200 ticks, then springs on prey within 6 blocks. D4 rejects the extra concealed and still movement styles.
- **Verdict on merit:** **Theirs better**. Scoring a few genuine cover positions can make the already approved ambush legible to a keeper at a blind corner.
- **Ruling in the way:** D53 and design D4 defer distinct concealment and held poses because the clips are missing. Keep that gate: choosing actual cover can use the approved walk, while freeze and held postures must read correctly.
- **Proposals:**

  - a. **Already in the plan** — D60, P7/design D4 and F2.5 BL 5244–5253 already specify ambush near water or a feeder and an inherited wait within 600–1,200 ticks.
  - b. **Improve** — When choosing the approved ambush site, test the sight line from up to four existing candidates once at start. Prefer a concealed legal candidate and retain the present fallback when none qualifies. Package: F2.5. Cost at 100: At most four rays per choosing hunter, 400 if 100 lone hunters choose together; paths remain budgeted.
  - c. **Needs art** — A stealth crouch/hold for the raptor or Dilophosaurus to sustain a freeze in cover. Design D4 records that the required concealment/still poses do not exist. The Art list's missing raptor crouch-then-leap (line 515) is a separate transition. The extra styles wait.

- **Cost and risk:** A broad search issued by 100 animals can repeat the same block probes 100 times. Reuse a short-lived result per site, budget retries and keep probes off the wire. Invalidate it when relevant blocks change.

### M116. Air combat footwork

- **Rows:** 353–356, 449–452 (8 rows).
- **What it is:** A flyer can stoop, orbit, flank or break away and keep its intended turn or hover point between updates. Air Close predicts an intercept, flies through the prey line and selects a legal climb-out with at least 4 blocks of clearance. Air Arc follows a handed ring until it accumulates the required angular sweep. Air Withdraw opens space while climbing before a subsequent approach. Unused in the shipped hosts: hover target query (#449), orbit centre query (#450), orbit radius query (#451), orbit direction query (#452). (StoopManeuver.java:53 · MoveStyles.java:223 · OrbitManeuver.java:44 · BreakManeuver.java:38)
- **In the paper today:** L2 · §2 verdict “Do any species fly?”.
- **What Nublar has for the same job:** Planned, R02e, D392/D484 and L2: Pteranodon flight design waits for species clips. Terrain-relative cruising, glide and flare are recorded as references only. No flight-combat style is specified.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A stoop and a breakaway could give a pterosaur a plausible way to take fish, but aerial dogfighting has little exhibit value.
- **Ruling in the way:** D392/D484 defer Pteranodon flight design until its clips exist. Keep the gate because size, takeoff and touchdown determine which routes really fit.
- **Proposals:**

  - a. **Later** — R02e Pteranodon flight: carry one descending pass and one climb-out with prey lost as an exit. Evaluate against fishing behaviour before considering any of the four aerial combat styles.
  - b. **Not for Nublar** — A flying dinosaur equivalent for prolonged air duels would require frequent aerial enemies. A park pterosaur feeding or escaping has little reason to orbit one.

- **Cost and risk:** A hundred flyers can each request a route. Budget searches, keep flight geometry server-local and replicate movement through normal tracking. Validate clearance before committing stamina or a passenger.

### M117. Choosing ground travel or flight

- **Rows:** 357–358, 440 (3 rows).
- **What it is:** The mind selects ground or air from activity, quarry height, relative speed and how costly a mode switch would be. Ground-oriented activities prefer ground, while quarry flying over 4 blocks above terrain, standing over 16 blocks higher or outrunning ground speed by 1.3× beyond 20 blocks can favour flight. Ground or air preference biases air cost ×2 or ×0.5 and normally holds for two mode-change durations, with willingness from mean bravery and energy over air cost at threshold 0.5. Unused in the shipped hosts: medium bias query (#440). (Medium.java:97 · MediumTuning.java:3 · Medium.java:67,163 · MoveMode.java:3)
- **In the paper today:** L2 · §2 verdict “Do any species fly?”.
- **What Nublar has for the same job:** Planned, R02e, D392/D484 and L2: Pteranodon flight design waits for species clips. Terrain-relative cruising, glide and flare are recorded as references only.
- **Verdict on merit:** **Theirs better**. Separate enter and leave conditions stop a bank or a low perch repeatedly switching gait and consuming movement energy.
- **Ruling in the way:** D392/D484 defer Pteranodon flight design until its clips exist. Keep the gate because size, takeoff and touchdown determine which routes really fit.
- **Proposals:**

  - a. **Later** — R02e Pteranodon flight: use separate entry and exit gates when comparing walking with takeoff. Keep the 4-block airborne-quarry and 1.3× speed references for later evaluation.

- **Cost and risk:** A hundred flyers can each request a route. Budget searches, keep flight geometry server-local and replicate movement through normal tracking. Validate clearance before committing stamina or a passenger.

### M118. Water entry and exit thresholds

- **Rows:** 359 (1 row).
- **What it is:** A water check can override the preferred travel mode when a submerged approach would not work on foot. An afloat quarry or a swim-out choice can override medium dwell before the hold test, comparing water and air travel costs over a 24-block scale. (Medium.java:67,138)
- **In the paper today:** I6 · §2 verdict “Can a species travel under water?”.
- **What Nublar has for the same job:** Planned, F2.1, I6: enter surface swimming at the approved depth and exit at a lower depth only when grounded. R02d owns truly aquatic Mosasaurus travel.
- **Verdict on merit:** **Nublar better**. Separate bank thresholds are enough for the six land species, while deep-water movement belongs to the dedicated aquatic animal.
- **Ruling in the way:** none. Keep distinct bank thresholds and only return to wading on supported ground.
- **Proposals:**

  - a. **Already in the plan** — I6 already settles separate swim entry and exit depths with grounded exit. It applies to the Beta land species.
  - b. **Later** — R02d Mosasaurus water: carry two depth gates for entering and leaving the surface state, and check both at a bank before choosing diving thresholds.

- **Cost and risk:** The depth gate uses the existing immersion and ground samples: at most 100 comparisons per active tick for 100 animals. No new save or packet; repeated bank crossing must not grant extra movement or stamina.

### M119. Local steering and directional danger

- **Rows:** 360–361, 363, 368 (4 rows).
- **What it is:** A horizontal steering ring balances desired travel against danger sectors and nearby bodies before smoothing the direction. Each active tick 16 horizontal slots gather strongest overlapping interest or danger contributions, with goal interest 1 spread over a quarter ring and no goal yielding hold. The ring blurs adjacent slots at 0.25, blends interest 65% current and 35% previous and favours interest × (1 − danger), interpolating between slots or choosing least-dangerous wanted heading. Threat points within 12 blocks write up to 0.48 danger across a nervousness-dependent 1–3 slots of the 16-slot ring. (ContextRing.java:53,92 · Steering.java:74 · ContextRing.java:108,164,182,199 · Steering.java:146 · SteerTuning.java:71)
- **In the paper today:** §2 verdict “Movement. Does a walking animal check that its body fits the next space?” · §2 verdict “Performance. Can one dense group still cost work that grows with the square of its size?”.
- **What Nublar has for the same job:** Built: HerdMoveControl steers with a 10-degree-per-tick turn limit. Planned, F2.5/F2.6, D525/D529: combat braking and a 30–90° recovery arc at reach plus 2 blocks.
- **Verdict on merit:** **Same**. Local interest and obstacle directions let a large herd pass a bend without asking the pathfinder to steer every step.
- **Ruling in the way:** none. Keep local steering between path requests because a moving neighbour rarely requires a new route.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5034–5035 and 5135 describes built local context steering and planned spine danger. A direction can change without a new global route. (Take now 360.)

- **Cost and risk:** A sixteen-slot ring means up to 1,600 direction slots per full pass for 100 movers, before any neighbour work. Existing herd evaluations are staggered. Keep the ring server-side and never accept client headings.

### M120. Body-sized obstacle and cliff probes

- **Rows:** 362 (1 row).
- **What it is:** An animal samples obstacles and unsafe drops ahead of its moving body before committing to a direction. Each slot samples three points with body/speed-scaled reach, grading obstructions up to 1 and drops beyond three step heights at 0.8. (Steering.java:264 · SteerTuning.java:6)
- **In the paper today:** §2 verdict “Movement. Does a walking animal check that its body fits the next space?”.
- **What Nublar has for the same job:** Built: BodyFit and HerdMoveControl probe the moving body's clearance. Planned, F2.5, BL 5073–5085: grounded nodes use scaled body fit, headroom and support.
- **Verdict on merit:** **Same**. Checking support and clearance at body scale lets both a small juvenile and a heavy adult avoid a ledge without trusting a point-sized route.
- **Ruling in the way:** none. Probe at the animal's current size so a legal hatchling route is not automatically legal for an adult.
- **Proposals:**

  - a. **Already in the plan** — F2.1 BL 3609 and F2.5 BL 5073–5085 already use body-sized clearance and support probing. F2.5 BL 5090–5093 also specifies a 3-block drop limit. (Take now 362.)

- **Cost and risk:** FAUNA's 16 slots × 3 samples × 100 animals can mean 4,800 sample points in one full pass. Reuse Nublar's staggered body probes; keep geometry server-local and never load chunks or step off an unsupported edge for a client.

### M121. Flocking and neighbour weighting

- **Rows:** 364–367 (4 rows).
- **What it is:** Separation, alignment, cohesion and reduced attention behind the animal produce motion relative to its neighbours. Visible packmates inside 2.5 × max(width,1) add directional danger up to 0.9 according to crowding. Within ten body-width units FAUNA weights absolute companion positions by attention, divides by count and steers toward that centre at 0.3, making the result depend on world origin. Flock attention ranges from 0.35 directly behind to 1 directly ahead according to horizontal facing. (Flock.java:14,34,101 · Flock.java:49,61 · Flock.java:105)
- **In the paper today:** §2 verdict “Social life. Does a ranked leader take the herd on journeys?” · §2 verdict “Performance. Can one dense group still cost work that grows with the square of its size?” · P8 · design D2.
- **What Nublar has for the same job:** Built: DinoGroup records members and the leader, and HerdMoveControl follows the leader's journey. Planned, F2.5 (BL 5034–5085): a separated member returns to its spot at ×1.2 speed. F2.5 BL 5145–5148 specifies view cones and ignores rear neighbours for cohesion. P8/D2 already prevents origin bias for the panic heading.
- **Verdict on merit:** **Nublar better**. Following the leader in local coordinates gives the same herd formation at spawn and ten thousand blocks away.
- **Ruling in the way:** none. Use translation-invariant local offsets in ordinary flocking as well as in an alarm.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5145–5148 already limits cohesion by viewing direction and preserves spacing between crossing herds. P8/design D2 already uses relative vectors and a translated-coordinate test for the shared escape heading.
  - b. **Improve** — Extend D2's translation check to ordinary follower cohesion: compare the same 100-member formation at the origin and 10,000 blocks away, and normalize weighted relative offsets by the sum of weights. Package: F2.5. Cost at 100: One existing neighbour pass, zero extra candidate queries or packets. The translation comparison runs only in tests. (Take now 366.)

- **Cost and risk:** One herd summary and at most 100 member reads per refresh avoid 9,900 directed checks. Ordinary movement needs no new packets. Expire stale participation when a member unloads.

### M122. Pace, turning and stopping

- **Rows:** 369–371, 374 (4 rows).
- **What it is:** Energy and turn angle limit pace, and the animal slows as it approaches its destination. Movement urgency scales by individual energy around 0.85–1.15, subject to headroom, then multiplies steering confidence. Ground steering leaves a 25° dead band, reduces speed to 0.5 at 90° and 0.05 by 135°, with an airborne or aquatic 0.35 floor at 90°. Non-ground travel commits to a braking runway of roughly one second of movement with a 0.30 speed floor and releases the commitment when the destination moves sufficiently far. (SteerTuning.java:78 · Steering.java:99 · Steering.java:164 · SteerTuning.java:6 · Approach.java:7 · Steering.java:184)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built: HerdMoveControl limits turns to 10° per tick. Planned, F2.5, D346/D525, BL 5113–5122: acceleration takes 6–30 ticks by species, braking two thirds as long, with distinct attack exceptions.
- **Verdict on merit:** **Nublar better**. Predictable braking at a destination keeps a heavy dinosaur from skating into a visitor while preserving planned species speeds.
- **Ruling in the way:** none. Keep body-size braking because a large animal should need room to stop at a gate.
- **Proposals:**

  - a. **Already in the plan** — D346/D525, BL 5113–5122: turn speed follows motion and sprint acceleration lasts 6–30 ticks by species, with braking at two thirds of that time.

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### M123. Cruise altitude and smooth flight routes

- **Rows:** 372–373, 382–383, 443, 469, 471–472 (8 rows).
- **What it is:** A flyer follows the terrain, steers vertically, rounds route corners and can be placed in takeoff, loiter or patrol for inspection. Unplanned air steering lifts away from terrain within 8 blocks, eases the lift when descending and uses a terrain-relative cruise band when roaming. A follower projects its body onto a local segment window, prunes visible redundant nodes while preserving transitions and rounds corners with three arc samples and speed-dependent lookahead. A test hook requests air mode and briefly holds hover through the species’ medium dwell. Unused in the shipped hosts: vertical choice query (#443). (Steering.java:129 · Roam.java:76 · Ribbon.java:30,69,126,154 · RibbonTuning.java:3 · FaunaMind.java:807)
- **In the paper today:** L2 · §2 verdict “Do any species fly?”.
- **What Nublar has for the same job:** Planned, R02e, D392/D484 and L2: Pteranodon flight design waits for species clips. Terrain-relative cruising, glide and flare are recorded as references only.
- **Verdict on merit:** **Theirs better**. Terrain-relative cruise and smooth routes can keep a future pterosaur out of aviary roofs and remove sharp turns at grid corners.
- **Ruling in the way:** D392/D484 defer Pteranodon flight design until its clips exist. Keep the gate because size, takeoff and touchdown determine which routes really fit.
- **Proposals:**

  - a. **Later** — R02e Pteranodon flight: retain L2's terrain-relative cruise. At the flight design compare three-sample corner rounding and check takeoff headroom before charging stamina.
  - b. **Needs art** — Pteranodon takeoff and sustained flight clips with readable wing clearance. The Art list R02/D484 row groups the species' assets as “check per species” and supplies no verified ready clips for these states. L2 waits for them.

- **Cost and risk:** For 100 airborne animals, rounding a bend at three samples adds up to 300 samples when all turn together. Keep routes and lookahead transient and server-side; charge takeoff only after the body has clearance.

### M124. Landing approaches

- **Rows:** 384, 470 (2 rows).
- **What it is:** A flying animal plans its descent and flare, and a tester can ask it to alight on demand. A glide constructs approach, turn and flare geometry (about 20° glide, 50° dive, 3-block flare height) and the follower limits landing attempts to three. A test hook asks the flight verbs to alight at full urgency. (Glide.java:12,49 · MoveTuning.java:6 · FaunaMind.java:799)
- **In the paper today:** L2 · §2 verdict “Do any species fly?”.
- **What Nublar has for the same job:** Planned, R02e, D392/D484 and L2: Pteranodon flight design waits for species clips. Terrain-relative cruising, glide and flare are recorded as references only.
- **Verdict on merit:** **Theirs better**. A controlled flare and a checked landing footprint make arrival at an aviary perch credible and reduce the chance of clipping the enclosure.
- **Ruling in the way:** D392/D484 defer Pteranodon flight design until its clips exist. Keep the gate because size, takeoff and touchdown determine which routes really fit.
- **Proposals:**

  - a. **Later** — R02e Pteranodon flight: carry L2's glide line and flare into a single controlled landing test. Check the full landing footprint before descent and use one abort on newly blocked touchdown.
  - b. **Needs art** — Pteranodon landing flare and ground-contact clip. The Art list R02/D484 row supplies no confirmed ready clip for that transition. L2 makes touchdown design contingent on it.

- **Cost and risk:** Up to 100 descending animals could request a landing site. Budget approaches and test the landing body's clearance on the server; sync only ordinary flight/landing state and abort a blocked touchdown.

### M125. Route search across movement modes

- **Rows:** 375–379 (5 rows).
- **What it is:** One route can name different travel media, test the animal's body and divide a distant journey into bounded segments. A route consists of integer position-and-medium nodes with transition edges, full or partial outcomes and a span the follower can resume. One solver combines ground footing, surface water, diving and air neighbours with transition tolls of 8 for takeoff/land, 4 entering/leaving water and 6 for splash-down. Ground search accounts for footprint, headroom and support, with a 2.5 penalty for an unsupported centre and a roughly 1.25 multiplier for low air travel. Unused in the shipped hosts: dead climb and splash transitions (#377). (NavNode.java:7 · NavPath.java:6 · NavSolver.java:177 · MoveTuning.java:6)
- **In the paper today:** §2 verdict “Pathfinding. Does one route search cover ground, air and water?” · §2 verdict “Movement. Does a walking animal check that its body fits the next space?”.
- **What Nublar has for the same job:** Built: BodyFit and HerdMoveControl probe the moving body's clearance. Planned, F2.5, BL 5073–5085: grounded nodes use scaled body fit, headroom and support.
- **Verdict on merit:** **Nublar better**. Body-sized vanilla ground nodes solve the Beta park's main problem without maintaining a second navigation engine for every species.
- **Ruling in the way:** Pathfinding report §6 retains vanilla ground search, the game thread and shared budgets. Keep the cap because every blocked member can request a path in the same tick.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5073–5085 and F2.1 BL 3609 require the scaled footprint, support and headroom to fit, including along ground routes. (Take now 378.)
  - b. **Not for Nublar** — A second multimode path engine brings unsupported climb/splash edges and duplicates the budgeted ground planner before Beta has a flying species.

- **Cost and risk:** For a large dinosaur one uncached 4×9×4 footprint can require 144 classifications per node (F2.5 BL 5138–5140). Budget searches for the herd, keep paths unsaved and reject illegal medium transitions.

### M126. Path solver scheduling

- **Rows:** 380–381 (2 rows).
- **What it is:** An asynchronous solver computes paths and returns results to the game thread, where the delivery policy determines the burst size. Immutable solve requests use max(2,half the CPU cores) workers, one pending solve per animal and a generation check to discard stale results. Successful, failed and stale worker results are delivered from a queue that drains without a per-tick quota, with worker faults treated as no path. (SolveRequest.java:7 · AsyncSolver.java:13,33 · AsyncSolver.java:33,66 · RouteFollower.java:497)
- **In the paper today:** §2 verdict “Is there a per-herd cap on new fallback paths each tick?” · §3.5 “Path search on worker threads”.
- **What Nublar has for the same job:** Built: ProgressMonitor detects a blocked follower and HerdMoveControl requests fallback, capped at two paths per herd per tick with a 60-tick member cooldown. Planned, F2.4, BL 4824: need walks use a level budget.
- **Verdict on merit:** **Nublar better**. A hard allowance for path requests protects a herd at a blocked service gate without delivering a burst of completed worker searches in a single tick.
- **Ruling in the way:** Pathfinding report §6 retains vanilla ground search, the game thread and shared budgets. Keep the cap because every blocked member can request a path in the same tick.
- **Proposals:**

  - a. **Already in the plan** — The §2 fallback-quota verdict retains two new fallbacks per herd per tick and the 60-tick per-member cooldown.

- **Cost and risk:** One pending worker solve per animal could leave 100 results for one uncapped delivery tick. The built alternative admits two fallbacks per herd/tick; routes stay server-local and stale results cannot grant movement.

### M127. Path queue diagnostics

- **Rows:** 444–445 (2 rows).
- **What it is:** Two diagnostic accessors report the configured worker pool and the number of finished paths awaiting delivery. Dead in the shipped hosts, a query counts completed path results waiting for delivery, independently of active work. Dead in the shipped hosts, an accessor returns the solver’s configured worker count. (AsyncSolver.java:66,76 · AsyncSolver.java:80)
- **In the paper today:** §2 verdict “Is there a per-herd cap on new fallback paths each tick?”.
- **What Nublar has for the same job:** Planned, BH.1 D297 and BL 7029–7032: measure nodes, search time and re-path spikes. There is no worker pool or completed-worker backlog in Nublar's game-thread design.
- **Verdict on merit:** **Theirs better**. Knowing whether requests are waiting or being admitted explains an apparent failure at a gate without changing the game-thread search budget.
- **Ruling in the way:** Pathfinding report §6 retains vanilla ground search, the game thread and shared budgets. Keep the cap because every blocked member can request a path in the same tick.
- **Proposals:**

  - a. **Improve** — Expose a level counter for waiting, admitted and deferred requests when profiling. Sample once per tick without building a second queue of completed routes. Package: BH.1/F2.5. Cost at 100: Three counters per level, no per-animal allocation or client packets at 100 animals. (Take now 444.)

- **Cost and risk:** Off costs no per-animal sampling. A watched subject has bounded output for its authorised viewer. Keep diagnostics unsaved and reject player-supplied target or pose changes without permission.

### M128. Replanning around gates and blocks

- **Rows:** 386–387, 457 (3 rows).
- **What it is:** A change near an active path can invalidate it and make the animal adjust how it goes through a doorway. A block change within 8 blocks can invalidate the current route and cause a replan. The route follower can look four nodes ahead for a door and line up within a narrow passage, including a 3-block approach and 0.05 alignment tolerance. Dead in the shipped hosts, an accessor reports whether a world change invalidated the route. (RouteFollower.java:21 · MoveTuning.java:6 · RouteFollower.java:1298,1307)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built: ProgressMonitor detects a blocked follower and HerdMoveControl requests fallback, capped at two paths per herd per tick with a 60-tick member cooldown. Planned, F2.4, BL 4824: need walks use a level budget.
- **Verdict on merit:** **Theirs better**. Invalidating only a nearby route affected by a changed gate can stop animals following stale geometry without recalculating an entire herd.
- **Ruling in the way:** Pathfinding report §6 retains vanilla ground search, the game thread and shared budgets. Keep the cap because every blocked member can request a path in the same tick.
- **Proposals:**

  - a. **Improve** — Mark a route dirty once when a changed collision block intersects its next segment within 8 blocks, then request the replacement through the normal budget. Coalesce repeated edits in the same tick. Package: F2.5. Cost at 100: Up to 100 nearby active segments checked per edit burst, at most one dirty bit per route, no immediate solve. (Take now 386.)
  - b. **Not for Nublar** — A wide dinosaur should use clearance checks and normal gate state. A special door-threading move could make a visibly closed access point passable.

- **Cost and risk:** At 100 animals each extra destination can become a path request. Use the existing level/herd budgets, discard stale results and keep routes server-local. Block spam must not force immediate solves.

### M129. Head gaze and social attention

- **Rows:** 388–390 (3 rows).
- **What it is:** During idle movement an animal can hold its gaze on a selected contact or glance around with no target. An awake animal picks a UUID-staggered 100-tick gaze window, with a 70% creature-look chance when contacts are visible, and holds that subject while aim remains valid. A separate 50% draw can look aside up to ±120° at rest or ±25° moving, toward a point 8 blocks away dropped when passed within 2 horizontally. A signed expression readout compares play/like/kin (floors 0.8/0.5) against bristle/stalk/fear (0.7/0.8), with active engagement forced to −1. (Gaze.java:18,48,77 · GazeTuning.java:3 · Gaze.java:77,89 · GazeTuning.java:9 · Regard.java:18,61 · FaunaTuning.java:19)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0, BL 3265–3299: weighted idle acts include looking at a mate or a still player inside 8 blocks for 45–90 ticks. Animals resume travel for the herd or for needs.
- **Verdict on merit:** **Same**. A dinosaur looking at a nearby keeper or neighbour conveys attention without sending its complete contact list to the client.
- **Ruling in the way:** none. Keep head look local to a current subject so observing a herd does not expose private relationship data.
- **Proposals:**

  - a. **Already in the plan** — F2.0 BL 3275 already directs a 45–90-tick look at a mate or still player within 8 blocks, with F2.3 head and neck following the look target. (Take now 388.)

- **Cost and risk:** For 100 animals, one held target and expiry per animal avoids drawing 100 new gaze targets each tick. Clients animate existing head look; debug viewers cannot nominate gameplay targets.

### M130. Expression and one-shot animation signals

- **Rows:** 391–393, 395 (4 rows).
- **What it is:** A persistent stance and expression indicate the current action, while short events signal a rebuff, catch or other one-off result. Builder tools derive valid body, drive, rung, beat, mode and pose keys and suggest near-miss names. Contest, shoo, buck and pilfer register named internal rungs, letting expressions address a stage separately from its drive. Separate tracking-client messages deliver momentary events such as a rebuff or a successful catch independently of persistent pose flags. (ExpressionSpace.java:23,41 · ExpressionKey.java:5 · Laddered.java:3 · Ladders.java:17 · FaunaBase.java:1909 · AnimSignalSync.java:43)
- **In the paper today:** §2 verdict “Animation. Are masked layers and blends from the current pose specified?” · C5 · design D6 · P13.
- **What Nublar has for the same job:** Planned, F2.3, BL 4044 onward: GeckoLib locomotion and one-shot actions use available species clips, code-driven look and blends. C5 tests interrupted clips and crossed markers.
- **Verdict on merit:** **Same**. Separate durable poses and momentary gestures allow a keeper to distinguish a warning from incidental movement.
- **Ruling in the way:** none. Fire the gesture once on the state edge so an animal holding its pose does not replay a catch.
- **Proposals:**

  - a. **Already in the plan** — F2.3 explicitly plays a one-shot on the server state edge and C5 tests interruption and crossed markers. No second persistent flag is needed for one gesture. (Take now 395.)

- **Cost and risk:** 100 simultaneous one-shots can produce 100 tracking events per viewer, while held poses need change-only sync. Rebuild the held state on a late join and suppress stale catches or attacks.

### M131. Debug pose preview and pause

- **Rows:** 396, 399 (2 rows).
- **What it is:** Development controls can isolate a pose, suspend the mind or make a subject tame instantly. An operator at permission 2 can force a named pose on the nearest mind in a 96-block inflated box for 1,536 ticks or release the override. Dead in the supplied runtime, the debug pause setter can cause the ticker to collapse actions and skip subsequent mind work. (FaunaPoseCommand.java:29,55,81 · FaunaMind.java:493 · FaunaDebug.java:64,68 · FaunaTicker.java:101)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built: DebugStick selects a dinosaur and can toggle its group's diagnostics. Planned, F2.1/F2.3: the existing states and clips can be inspected, but there is no temporary operator-forced pose.
- **Verdict on merit:** **Theirs better**. A reversible pose override lets an operator inspect clearance and readability on one animal without waiting for the whole herd to enter the same state.
- **Ruling in the way:** none. Allow an operator to inspect an existing pose briefly without freezing its gameplay state.
- **Proposals:**

  - a. **Improve** — Let an operator preview one existing pose on one selected test animal for at most 200 ticks, with explicit release, no effect on AI, no persistence and no new clips. Package: F2.1/F2.3. Cost at 100: One short-lived override for the watched animal, zero extra checks on the other 99. (Take now 396.)
  - b. **Not for Nublar** — The unused global pause should stay out of normal park controls because it can leave animals inert during an unrelated test.

- **Cost and risk:** Off costs no per-animal sampling. A watched subject has bounded output for its authorised viewer. Keep diagnostics unsaved and reject player-supplied target or pose changes without permission.

### M132. Debug taming shortcut

- **Rows:** 407 (1 row).
- **What it is:** An operator can create a fully bonded test animal without performing the ordinary taming progression. The operator-only creative stick sets like to 1, completes/adopts, fills bond to 1,000, supplies an absent saddle and forces stay/rest. (DragonDebugTameStick.java:28,42 · ModItems.java:37)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built: DebugStick provides operator inspection and development controls. F2.6 defines survival trust and BH.1 D391 supplies an operator round-trip check; neither specifies a full-bond-and-saddle shortcut.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. An explicit test shortcut can save time reproducing an ownership fault, but automatically saddling every subject would hide the state the tester needs to inspect.
- **Ruling in the way:** D391 chose only save round-trip among the earlier JurassiCraft debug tools. Keep the present narrow test scope; a fixture can establish a precise ownership state without a full-bond wand.
- **Proposals:**

  - a. **Not for Nublar** — Keep this combined shortcut out of survival and avoid auto-adding tack in tests; setting the precise owner fixture better isolates an ownership failure.

- **Cost and risk:** Off costs no per-animal sampling. A watched subject has bounded output for its authorised viewer. Keep diagnostics unsaved and reject player-supplied target or pose changes without permission.

### M133. Mind diagnostics and event history

- **Rows:** 397–398, 400–403 (6 rows).
- **What it is:** An observer can inspect stimuli, changes of mind and courtship outcomes, with some diagnostics lacking a sender in the shipped hosts. Dead as a shipped overlay, the builder combines sorted contacts, fixes, estimates, confidence and current scan with the holder, scored alternatives, posture, route and stimuli, but has no snapshot sender. While watched, a separate log keeps up to 12 hearing or injury pings per animal for 40 ticks. With a watcher, DriveAutopsy explains Play, Rival, Enmity and Prey dropping from ≥0.1 to ≤0.02 when incumbent or previously ≥0.25, clearing its cache when unwatched. (FaunaDebug.java:90,115,165 · FaunaSnapshot.java:11 · StimulusLog.java:14,29 · Perception.java:97,111 · DriveAutopsy.java:24,33 · FaunaTicker.java:171)
- **In the paper today:** I4 · P13 · design D6.
- **What Nublar has for the same job:** Built: DebugStick and HerdDebugVisuals provide inspection tools. Planned, F2.1/F2.6, I4/design D6: a bounded server log reports the latest actual detection attempt on the holder.
- **Verdict on merit:** **Theirs better**. A short bounded history lets a tester trace a false alarm or missed warning without logging every animal continuously.
- **Ruling in the way:** none. Keep the sensory history short and opt-in so ordinary visitors cannot inspect everyone in a park.
- **Proposals:**

  - a. **Already in the plan** — I4/design D6 already shows the most recent actual detection attempt against the holder and handles eviction.
  - b. **Improve** — For one operator-watched animal retain up to 12 sensory events for 40 ticks, with channel, source category and actual result. Stop collecting as soon as inspection ends. Package: F2.1/F2.6. Cost at 100: Twelve short records per watched animal, none for the unobserved herd. Send only on inspection. (Take now 400.)

- **Cost and risk:** At 12 events × 100 watched animals the extreme is 1,200 short records, ordinarily 12 for one subject. Keep them transient, viewer-only and permission-gated.

### M134. Per-phase performance counters

- **Rows:** 406 (1 row).
- **What it is:** The engine records the time spent in each scheduled server phase, letting a builder separate simulation work from route and movement work. Each scheduled server phase has its own performance clock. (FaunaTicker.java:27,145 · Phase.java:3)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, BH.1, D415/D417 (BL 7019–7028): measure SBL sections and herd timings, use spark per system and JFR for slow calls, including a 100-animal load with five herds.
- **Verdict on merit:** **Same**. Both can attribute slow work, and the planned park profile can separate sensor cost from herd and machine work without adding a clock to every animal.
- **Ruling in the way:** D415/D417 use JFR and spark with the existing profiler sections. Keep those tools so comparing two herd captures does not add another timer to each animal.
- **Proposals:**

  - a. **Already in the plan** — BH.1 BL 7019–7028 and D415/D417 already profile by system with SmartBrainLib sections, herd timings, spark and thresholded JFR events. Do not install a parallel timer on each animal. (Take now 406.)

- **Cost and risk:** BH.1 profiles 100 dinosaurs in five herds, three players and 600 other entities. Sampling is server-side and operator-controlled. No gameplay state is saved or synced.

### M135. Route inspection and repeatable paths

- **Rows:** 454–456, 468 (4 rows).
- **What it is:** A tester can inspect a route, identify the current point or corner cut, and request the same destination again. Dead in the shipped hosts, a diagnostic returns the current smoothed path vertices or an empty list. Dead in the shipped hosts, a diagnostic exposes the follower’s current position along its smoothed path. A test hook replaces the destination, optionally fixes the medium for up to 1,536 ticks and clears on arrival or expiry, requesting alighting at an airborne arrival. Unused in the shipped hosts: route corner-cut query (#456). (RouteFollower.java:993 · RouteFollower.java:997 · FaunaMind.java:1175,1195)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built: DebugStick.java:144–147 displays next-node index, node count, reachability and endpoint. HerdDebugVisuals draws herd diagnostics. F2.5 BL 5086–5095 logs journey termination. No pinned replay or explicit corner-cut view is specified.
- **Verdict on merit:** **Theirs better**. Seeing the chosen route, cursor and cut corners on a repeatable path helps distinguish body-fit faults from steering faults.
- **Ruling in the way:** none. Show the chosen path and only a few upcoming nodes so the diagnostic remains readable in a herd.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5086–5095 and the built DebugStick path readout already identify the current path index and endpoint.
  - b. **Improve** — For one operator-selected animal, pin one destination and add the next three accepted nodes and any corner cut to the existing cursor display. Clear the pin on unload. Package: F2.5/BH.1. Cost at 100: One watched route and at most four diagnostic positions per request, no herd scan or saved pin.

- **Cost and risk:** One operator selects one of 100 animals. At most three upcoming nodes plus the existing cursor enter a viewer-only reply. Keep the path and pin transient and forbid survival control.

## Body, movement, riding, animation and rendering

### B1. Shared physics coefficients, validation and distribution

- Rows: 1, 2, 5, 6 (4 rows).
- What it is: A host supplies one physics sheet per namespace for all its species. An unknown non-comment key or missing mandatory coefficient rejects the sheet, and a failed reload retains the last valid version. Raw host physics and grip data are distributed for clients to reparse after reload. Omitted mass, lift, load drag and wind default to 0, 0, 1 and 1. Sources: `PhysicsSheet.java:155`, `SpeciesAssets.java:80`, `PhysicsSheetLoader.java:47`, `PhysicsSheet.java:746`, `LibraryDataSets.java:46`, `GripRules.java:116`.
- In the paper today: verdict rows: Data · What happens to a bad species file?
- What Nublar has for the same job: Built in SpeciesReloadListener:80 and SpeciesData:45 (M0.B00, species-data reference, Keys). A registered species gets one validated record, a named error and a checked built-in fallback.
- Verdict on merit: **Nublar better**. A named error and a validated fallback let a pack author locate the bad species file while the rest of the paddock stays usable.
- Ruling in the way: none. Keep species-level validation and fail a bad reload before exposing any partial update.
- Proposals:
  - a. **Already in the plan** — M0.B00 and the species-data reference reject invalid keys and values. Nublar falls back to a validated built-in file, while FAUNA retains its last valid sheet.
  - b. **Improve** — Use one generation for each species-data reload and replace derived movement lookups once before clients receive the resolved values. Package: M0.B00. At 100 animals: One replacement per changed species, zero per-animal polling.
  - c. **Decision** — Should terrain movement, buoyancy and load read a separate physics sheet shared by every species? Today: M0.B00 supplies a validated record per species. There is no namespace-wide physics file. Options: Keep species fields with common defaults, or introduce a separately required sheet and synchronize its revision. Recommendation: Keep validated species fields and common defaults until two hosts need genuinely different physics. One pack error should not change every animal in the park. Package: M0.B00/F2.1.
- Cost and risk: One scan of configured coefficients per reload, up to 100 cached profiles invalidated. Clients need resolved values once, no duplicate saved physics sheet or client-authored coefficients.

### B2. Species variants and safe profile fallback

- Rows: 3, 4 (2 rows).
- What it is: Species records reload into a lookup indexed by species, separately from the namespace physics sheet. Invalid variant data falls back to the base species profile, with successfully resolved overlays cached. Sources: `SpeciesGameplayLoader.java:28`, `SpeciesGameplayRegistry.java:16`, `VariantGameplay.java:23`, `VariantGameplay.java:44`.
- In the paper today: verdict row: What happens to a bad species file?
- What Nublar has for the same job: Built in SpeciesReloadListener:80 and SpeciesData:45 (M0.B00, species-data reference, Keys). A registered species gets one validated record, a named error and a checked built-in fallback.
- Verdict on merit: **Theirs better**. A broken variant should leave its species usable and tell a pack author which data to repair.
- Ruling in the way: none. Keep the base species usable when a cosmetic override has an error.
- Proposals:
  - a. **Already in the plan** — M0.B00 and the species-data reference already provide a validated species record indexed by registered type. The look.variants key is planned in F2.2. Caching failure of a variant is separate.
  - b. **Improve** — Cache each resolved cosmetic variant for one reload generation and fall back to the validated base appearance with a named error if the override is broken. Package: M0.B00. At 100 animals: One lookup per variant load and zero per-animal polling.
- Cost and risk: Cache by species and generation on reload. A herd of 100 can share one resolved variant. Clients receive appearance changes only and may never supply their own physical stats.

### B3. Weight classes and reference mass

- Rows: 7, 13 (2 rows).
- What it is: Five weight classes select independent coefficients in feather/light/medium/heavy/titanic order. Reference masses 10/60/900/2,400/8,000 give each class a load-bearing body mass in game units. Sources: `FaunaWeightClass.java:3`, `fauna/physics.json:weight_classes`, `GripRules.java:50`.
- In the paper today: verdict row: Stats (weight as a stat input) · L3 (mass limit only).
- What Nublar has for the same job: Nothing specified for this job. F2.1 records adult height and young size ratios; §2 Stats mentions FAUNA weight, but Nublar has no physical mass unit.
- Verdict on merit: **Gap (Nublar has nothing for it)**. One mass measured at adult size could serve knockback, buoyancy and prey handling across species.
- Ruling in the way: none. Decide the unit once, before knockback or carrying assigns a different mass to the same animal.
- Proposals:
  - a. **Decision** — Should each species have a reference adult mass? Today: F2.1 records adult height and size ratios. Options: Use height alone, five shared mass classes, or an optional positive adult mass per species. Recommendation: Use the species mass, with explicit game units, so a hatchling and an adult can share one rule. Package: F2.1.
- Cost and risk: One mass lookup per participant when a physical interaction occurs, at most 100 cached values per herd. Save species and growth, derive mass server-side, and send no independent client mass.

### B4. Gravity in unpowered flight

- Rows: 8 (1 row).
- What it is: Class gravity subtracts .03/.05/.08/.11/.14 blocks per tick of vertical speed during ballistic flight. The subtraction is per ballistic tick and depends on weight rather than the direction the body faces. Sources: `FlightEngine.java:371`, `fauna/physics.json:weight_classes`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. There is no pterosaur ballistic gravity value. Ground-body acceleration has its own D525 rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. An explicit ballistic gravity value lets the flight designer test a fall or failed takeoff at the animal’s actual size.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep this with the first unpowered fall and its clip.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test the class-gravity span of 0.03–0.14 per tick against the actual flyer before introducing a class field.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B5. Heading and velocity inertia

- Rows: 9 (1 row).
- What it is: Class inertia .6/.8/1/1.4/2 slows the response to a new velocity or heading. The class factor changes how quickly a body can respond to a new motor target. Sources: `FaunaStatSheet.java:99`, `fauna/physics.json:weight_classes`.
- In the paper today: nothing.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes. F2.5/D525 already scales the ramp by body size (6–30 ticks from rest) and D346 slows the turn at low speed.
- Verdict on merit: **Nublar better**. The keeper can see a bigger body take longer to accelerate without adding a second inertia multiplier to every species.
- Ruling in the way: D346/D525 tie turning and ground acceleration to gait and body size. Keep the species ramps. A second terrestrial inertia coefficient would obscure the tested stopping times.
- Proposals:
  - a. **Already in the plan** — D525/F2.5 part A already produces the terrestrial response to body size. Use the per-species acceleration time and the two-thirds braking time in backlog lines 5117–5121.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B6. Maximum health and defensive attributes

- Rows: 10, 34–36 (4 rows).
- What it is: Class health multipliers .25/.5/1.2/1.5/1.8 apply before rounding maximum health. CON scales maximum health from 70 to 130 before class scaling, rounded to even HP with minimum 2. CON scales armour from 1 to 18 points. Constitution also sets armour toughness from zero to eight. Sources: `FaunaStatSheet.java:99`, `fauna/physics.json:weight_classes`, `fauna/physics.json:stats.health`, `fauna/physics.json:stats.armor`, `fauna/physics.json:stats.toughness`.
- In the paper today: verdict row: Stats · I3 · design D5.
- What Nublar has for the same job: Built in DinoNeedsUtils:331–334 (species-data reference, stats). The species record supplies maximum health, armour, attack and energy. F2.1 plans growth-scaled health under D485.
- Verdict on merit: **Nublar better**. A species value and visible gene edit tell the keeper why a clone is durable without coupling armour to its food bill.
- Ruling in the way: D30 keeps gene effects in Java and exposes approved numeric endpoints. Keep the named effects because a keeper can trace the outcome of an edit.
- Proposals:
  - a. **Already in the plan** — F2.1 species cards and the stats reference specify maximum health and armour. D485 scales young health with growth.
  - b. **Not for Nublar** — Do not add a universal constitution multiplier for toughness and hit points above the species card. It obscures what each edited gene changed.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B7. Weight-scaled travel speed

- Rows: 11 (1 row).
- What it is: Class speed multipliers 1.15/1.05/1/.85/.7 affect all three travel speeds. The same class multiplier applies to ground, air and water after their independent base speeds are chosen. Sources: `FaunaStatSheet.java:99`, `fauna/physics.json:weight_classes`.
- In the paper today: nothing.
- What Nublar has for the same job: Built in DinoNeedsUtils:331–334 (species-data reference, stats). The species record supplies maximum health, armour, attack and energy. F2.1 plans growth-scaled health under D485. F2.1 has separate speed values on the species cards.
- Verdict on merit: **Nublar better**. A general weight penalty would slow a large marine hunter for the same reason as a heavy walker even when their gaits differ.
- Ruling in the way: none. Preserve independent species speeds for the media they actually use.
- Proposals:
  - a. **Not for Nublar** — Retain per-species speeds. Do not apply an extra multiplier across all three media.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B8. Float line and buoyancy

- Rows: 12, 170–172 (4 rows).
- What it is: Float lines .40/.45/.50/.60/.65 set equilibrium immersion as a share of body height. Immersion h below float line f gives lift .08h/f, above it .08 × [1 + lift × (h−f)/(1−f) × (1−duck suppression)], before subtracting .08 gravity. Vertical retention at equilibrium is exp(−2 × .8 × sqrt(.08/(max(.05,f) × max(.1,height)))), fades toward 1 at either extreme and output clamps to ±.8. The surface band extends another 0.15 body heights above the equilibrium threshold. Sources: `WaterEngine.java:150`, `fauna/physics.json:weight_classes`, `WaterEngine.java:300`, `WaterEngine.java:316`, `WaterEngine.java:67`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. The 0.55 transition depth decides when to swim. It does not set each body's equilibrium immersion.
- Verdict on merit: **Theirs better**. A tunable equilibrium and damped vertical velocity would keep a swimming dinosaur from bouncing at rest.
- Ruling in the way: none. Keep the approved bank thresholds and tune the equilibrium only after the animal is afloat.
- Proposals:
  - a. **Already in the plan** — D382/F2.0 already require a land dinosaur to float at the surface without the vanilla jump-bob. Neither a species waterline nor this damping formula is decided.
  - b. **Decision** — Should each surface swimmer have its own resting waterline? Today: D382 selects wading by body-relative depth, with a long-neck exception for Brachiosaurus, and prohibits vanilla bobbing. Options: Use one equilibrium for everyone or an optional species fraction with damping. Recommendation: Use a 0.50 default, tune within 0.40–0.65 and damp toward it so snouts remain clear. Package: F2.1.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B9. Carrying capacity and target mass

- Rows: 14, 303–307 (6 rows).
- What it is: Lift factors 0/0/1.2/1/1 distinguish carrying strength from body mass. Living FAUNA bodies with positive class mass scale it by (current height/registered height)³. Carrying capacity equals holder mass times class lift, giving 1,080 for medium and 2,400 for heavy at reference height, and zero for feather and light. Unlisted targets use width squared times height times density 150, after species and tag overrides. Sources: `GripRules.java:83`, `fauna/physics.json:weight_classes`, `GripRules.java:45`, `GripRules.java:50`, `GripComponent.java:411`.
- In the paper today: L3.
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate.
- Verdict on merit: **Theirs better**. A weighed size limit can stop an adult predator lifting an implausibly large animal while allowing the same species as a juvenile.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Keep this with predation so eligibility and the visible grasp can be tested together.
- Proposals:
  - a. **Later** — D532 prey handling. Use L3 for reach and the mass gate. Compare cubic juvenile scaling and density 150 as a fallback for unlisted bodies.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

### B10. Encumbrance during travel

- Rows: 15, 309–317 (10 rows).
- What it is: Load-drag exponents default to 1 and all five classes ship at 1. Air and water speed scale as (1+load) to the power −max(0,load drag), while this calculation leaves ground pace intact. The loaded stall-speed threshold rises by √(1 + load). The load ratio also changes agility, inertia, gravity, climb, dive and the stiffness of the hanging joint. Sources: `PhysicsSheet.java:705`, `fauna/physics.json:weight_classes`, `FaunaStatSheet.java:140`, `GripHang.java:68`, `PhysicsSheet.java:709`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. D532/L3 give prey a reach and mass gate. There is no rule for how that load changes the carrier’s motion.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A heavy catch should change how quickly a predator can turn or swim home.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Defer the load curve until players can see prey being carried.
- Proposals:
  - a. **Later** — D532 prey handling. Trial speed divided by 1 + load on swimmers and a matching turn penalty. Check zero, half and full capacity.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

### B11. Physical wind, drift and energy

- Rows: 16, 145–151 (8 rows).
- What it is: Wind exposure multipliers 1/.85/.7/.55/.4 make heavy animals drift less. Crosswind hold cancels .8 of lateral drift and the previous step’s carry is removed before adding the next. Tailwind scales acceleration expenditure by clamp(1 − .8 × along-wind,.4,2). Wind can also bleed throttle, affect launch speed and fall back to still air when the integration is unavailable. Sources: `FlightEngine.java:117`, `fauna/physics.json:weight_classes`, `FlightEngine.java:292`, `FlightEngine.java:184`, `TakeoffTransition.java:53`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e has no wind or ridge-lift rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A tailwind changing drift and energy makes a flyer choose different routes in the same enclosure.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep the clip gate and test wind only after still-air flight works.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test the 0.8 lateral cancellation and weight-dependent exposure on one independently flying species. Fall back to still air without an external provider.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B12. Species flight forms

- Rows: 17–25 (9 rows).
- What it is: Five flight forms select shared aerodynamics independently of weight, with neutral multipliers when no form is available. Form sets a stall-speed share of .35/.2/.25/.1/0, where zero disables the low-speed stall test. Form dive ceilings use the global 1.85 or an override of 2.1/2.1/2.2/2.2 times flight speed. Forms independently scale top speed, agility, climb and dive energy, self-levelling and bank-to-yaw coupling. Sources: `FaunaBodyPlan.java:3`, `PhysicsSheet.java:645`, `fauna/physics.json:body_plans`, `FlightEngine.java:261`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. No form table is specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A flight form makes several flyers feel different, but the first park flyer needs only one tested profile.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep the art gate and defer the multi-form table until a second flyer needs it.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Retain one form, measuring stall and dive speed against cruise. Compare the 0–0.35 stall fractions.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B13. Deriving individual statistics from inherited aptitudes

- Rows: 26–32 (7 rows).
- What it is: Two alleles per aptitude yield round(100 × (10 − mean dominance)/9), with missing ranks treated as 5. Each named derived stat linearly interpolates its low and high endpoints across a clamped aptitude. Recomputing stats preserves the animal’s current health fraction. The game clamps injured scores, validates stat names and rebuilds the result instead of saving a second set of statistics. Sources: `FaunaStatResolver.java:27`, `PrimaryAttribute.java:3`, `StatCurve.java:14`, `StatDerivationTable.java:20`, `FaunaStatSheet.java:182`, `StatsComponent.java:49`, `StatsComponent.java:37`.
- In the paper today: verdict rows: Stats · Data · I3 · I8 · P25 · P26 · designs D4, D5, D10.
- What Nublar has for the same job: Planned in F2.0 with calls from F1.5. Design D5 fixes each approved effect in Java and exposes its limits in configuration. P25 caps unedited clone variation at ±5%. F2.1 backlog lines 3584–3600 and 3811 recalculate from growth and call GenomeEffects when size changes by 0.01 blocks or a stat changes. The growth acceptance case preserves the absolute HP deficit.
- Verdict on merit: **Nublar better**. Explicit effects preserve the link between the chosen edit and the animal the player hatches.
- Ruling in the way: D485 keeps the square-root growth health curve, and I8 protects existing animals against rerolls. Keep both. Resolve what happens to current HP on pure configuration reload separately from growth.
- Proposals:
  - a. **Already in the plan** — Design D5/I3 supply bounded effects and F2.1 lines 3584–3600/3811 derive the sheet from species, genes and growth. I8 preserves a living genome/stat roll on asset updates.
  - b. **Decision** — After a stat-changing reload, should a wounded animal keep its missing HP or its percentage health? Today: The F2.1 growth acceptance case adds the increase in maximum HP to current HP. I8 bars rerolling or free healing on a data update. Options: Preserve missing HP, preserve the health fraction, or keep current HP capped at the new maximum on reload. Recommendation: Keep the growth rule for growth and keep current HP capped for a pure reload. Repeated reloads must never heal a wound. Package: M0.B00/F2.1.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B14. Mass-based knockback resistance

- Rows: 33 (1 row).
- What it is: A positive class mass gives knockback resistance clamp((log10(mass)−1)/2.5,0,1), otherwise zero. At mass 10 the resistance is zero and sufficiently heavy animals saturate at full resistance. Sources: `FaunaStatSheet.java:136`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.1 has size and armour. Neither defines this mass response.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A light hit should move a hatchling more than a full-grown Triceratops.
- Ruling in the way: none. Test both a juvenile and its adult before choosing a knockback curve.
- Proposals:
  - a. **Decision** — Should a grown dinosaur resist shove according to mass? Today: F2.1 defines size and defence with no mass-to-knockback curve. Options: Use vanilla response, per-species resistance, or a clamped mass curve. Recommendation: Trial the capped log curve on hatchlings and adults so large bodies feel heavy without changing damage. Package: F2.1.
- Cost and risk: One clamped scalar per knockback event, zero idle checks across 100 bodies. Clients see normal movement, with no mass packet or client-authored impulse.

### B15. Constitution, healing and metabolism

- Rows: 37, 38 (2 rows).
- What it is: CON sets healing per recovery application to .005–.02 of maximum HP. CON reduces the metabolic multiplier from 1 to .4. Sources: `fauna/physics.json:stats.regen`, `fauna/physics.json:stats.metabolism`.
- In the paper today: verdict row: Stats (stat source only).
- What Nublar has for the same job: Built in DinoNeedsUtils:331–334 (species-data reference, stats). The species record supplies maximum health, armour, attack and energy. F2.1 plans growth-scaled health under D485. The species reference defines ticks to heal half a heart, with hunger and thirst handled separately in F2.4.
- Verdict on merit: **Nublar better**. A keeper can tune food intake separately from healing without making a tough animal cheaper to feed.
- Ruling in the way: D30 keeps gene effects in Java and exposes approved numeric endpoints. Keep gene effects explicit so survival care remains legible.
- Proposals:
  - a. **Not for Nublar** — Keep healing cadence and feeding demand independent in the species data.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B16. Speed, acceleration and turning by aptitude

- Rows: 39–44 (6 rows).
- What it is: ATH sets base ground speed from .1 to .25 before gait and weight factors. ATH sets the acceleration coefficient from .02 to .12. AGI sets ground turning from 3.5 to 9.5 degrees/tick before modulation. Flight and swimming have separate speed endpoints and agility is divided by inertia. Sources: `fauna/physics.json:stats.ground_speed`, `fauna/physics.json:stats.acceleration`, `fauna/physics.json:stats.ground_turn`.
- In the paper today: verdict row: Stats · I3 · design D5.
- What Nublar has for the same job: Planned in F2.0 with calls from F1.5. Design D5 fixes each approved effect in Java and exposes its limits in configuration. P25 caps unedited clone variation at ±5%. F2.1 species cards and the species data reference specify stats.speed and movement.walk_speed/run_speed. F2.5/D525 already provides size-scaled acceleration and D346 controls a stepping turn.
- Verdict on merit: **Nublar better**. Independent species speed is legible to a breeder and avoids one athletic edit improving every kind of travel.
- Ruling in the way: D30 keeps gene effects in Java and exposes approved numeric endpoints. Keep approved gene effects fixed so one edit cannot silently add underwater performance.
- Proposals:
  - a. **Already in the plan** — F2.1 species speeds and D346/F2.5 turn gates already give distinct gaits and bounded ground turning. The donor’s 3.5–9.5° aptitude range is optional tuning.
  - b. **Decision** — Should a gene change turn speed separately from top running speed? Today: D346 ties slow turns to stepping and D525 scales acceleration by size. There is no separate agility edit for turn rate. Options: Keep species turns or add an independently editable turning aptitude. Recommendation: Keep species turns for Beta so a visible speed edit is not confounded with turning and flight agility. Package: F1.5/F2.5.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B17. Species melee damage

- Rows: 45 (1 row).
- What it is: PRW sets base melee damage from 4 to 20 points. The attacker's prowess aptitude selects the strike value before delivery to a target. Sources: `fauna/physics.json:stats.melee_damage`.
- In the paper today: verdict row: Stats · design D5.
- What Nublar has for the same job: Built in DinoNeedsUtils:331–334 (species-data reference, stats). The species record supplies maximum health, armour, attack and energy. F2.1 plans growth-scaled health under D485.
- Verdict on merit: **Nublar better**. Species strike values and a visible genetic modifier preserve a keeper's ability to compare two hatchlings.
- Ruling in the way: none. Keep one authoritative strike baseline per species before applying approved gene effects.
- Proposals:
  - a. **Already in the plan** — The species reference attack_damage and F2.1 species cards already set base strike strength. D335 places the hit.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B18. Inherited breath potency and fuel efficiency

- Rows: 46, 47 (2 rows).
- What it is: POT scales breath output by .6–1.4. POT scales breath expenditure inversely from 1.3 to .7. Sources: `fauna/physics.json:stats.breath_power`, `fauna/physics.json:stats.breath_cost`.
- In the paper today: 3.5 Not taken: breath weapons · P12 · design D13.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. An inherited breath fuel multiplier is unspecified.
- Verdict on merit: **Nublar better**. Dilophosaurus can telegraph a finite spit without a second genetic currency for every attack.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep breath weapons outside the park because the one natural ranged attack has its own recovery cue.
- Proposals:
  - a. **Not for Nublar** — Leave breath potency out of F1.5. The spitter already has an authored projectile and a readable recovery rule.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B19. Stamina, regeneration and persistence

- Rows: 48, 49, 80, 88–91 (7 rows).
- What it is: VIG sets maximum stamina from 40 to 140. Discrete actions require sufficient stamina and inhibit regeneration for 40 ticks after spending. Awake fatigue scales recovery continuously to .3 at full debt, while sleep restores full recovery rate. Spending the last remainder can delay recovery by 200 ticks. current energy and its remaining delay survive reload. Sources: `fauna/physics.json:stats.stamina`, `FaunaStaminaSystem.java:81`, `FaunaStaminaSystem.java:38`, `fauna/mind.json:fatigue.spent_regen`, `FaunaStaminaSystem.java:125`.
- In the paper today: verdict row: Needs · P21 · design D5.
- What Nublar has for the same job: Built in DinoNeedsUtils for the species stamina maximum. F2.4/F2.5 plan D525: below one-third stamina the animal avoids sprinting except to flee, and at zero it walks.
- Verdict on merit: **Nublar better**. The keeper can read one fatigue threshold and still distinguish an animal fleeing for its life from one hunting.
- Ruling in the way: none. Keep D525’s visible exhaustion bands when testing recovery and persistence.
- Proposals:
  - a. **Already in the plan** — F2.1 species stats.energy and D525/F2.4 already supply the maximum pool and its behavioural exhaustion gates.
  - b. **Improve** — Keep the existing species energy maximum authoritative on the server, and retain the remaining regeneration pause and energy across reload, and a rejected action spends zero and cannot restart the pause. Package: F2.4. At 100 animals: Two small values per active dinosaur, at most 100 restorations on load.
  - c. **Decision** — Should awake fatigue reduce stamina recovery continuously? Today: D525 gates behaviour at one-third and zero. Options: Keep the bands or also scale recovery down to 30% at maximum sleep debt. Recommendation: Keep the bands until exhausted herd journeys show prolonged sprinting. A second curve is hard to read. Package: F2.4.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B20. Movement capabilities, transitions and persistence

- Rows: 50–56, 58, 78 (9 rows).
- What it is: Species classes install drivers by capability before the first tick, and ten base species include nine flyers and seven rideable bodies. Five requested modes map to four saved transports, and both swim and dive encode aquatic and decode to swim, with diving supplied by a component. A transition starts only if its precondition passes and no other primitive owns the transition slot. A single transition owns the active change. movement cues run after travel and only transport survives ordinary reload. Sources: `DragonBase.java:232`, `FaunaProfile.java:125`, `LocomotionMode.java:12`, `DiveModule.java:6`, `LocomotionOrchestrator.java:99`, `LocomotionTransition.java:3`, `FaunaBase.java:3929`, `WallHitTransition.java:20`.
- In the paper today: verdict rows: Movement · Entity code · I6.
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. The F2.0 activity map (backlog line 3198) assigns walking, running, sprinting, swimming and jumping to the core. R02d/R02e supply their own locomotion. Transition ownership is unspecified.
- Verdict on merit: **Theirs better**. One owner prevents a bank exit, sleep or fall from issuing contradictory travel commands on the same tick.
- Ruling in the way: none. One owner should finish the change of medium before another can move the body.
- Proposals:
  - a. **Already in the plan** — F2.0 backlog line 3198 and F2.1/R02d/R02e assign travel capabilities only to supported species.
  - b. **Improve** — Use one active transport transition per animal, and resolve an unavailable request to a supported transport before entry, sample contacts after motion and rebuild transient latches on load. Package: F2.1. At 100 animals: One enum, one ownership test per active body and at most 100 resets on load.
  - c. **Decision** — Should permitted travel and skill in that medium be independent? Today: The Beta land species wade and surface-swim under D382. Options: Use medium-specific species speeds or multiply those speeds by another proficiency. Recommendation: Keep a speed per permitted medium. It describes exactly what a keeper sees. Package: F2.1.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B21. Hand-off between pilot and AI

- Rows: 57, 66, 79 (3 rows).
- What it is: The server steers an unattended body and local controlling riders predict travel, overriding AI steering requests. A change of driver projects current velocity onto the new facing and signed ground pace survives save/load. Brake and throttle are conditionally saved with flight state, so loading in flight can restore speed demand. Sources: `FaunaBase.java:3159`, `RiderSteeringSource.java:15`, `WalkEngine.java:65`, `WalkEngine.java:270`, `FaunaBase.java:3931`, `FaunaBase.java:3973`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. No prediction or driver hand-off contract exists.
- Verdict on merit: **Gap (Nublar has nothing for it)**. The animal should continue its stride when its rider steps down without accepting speed invented by a client.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep this with the first mount, where it can be checked by two players.
- Proposals:
  - a. **Later** — D487 riding. Project current velocity into the new facing once on hand-off. Persist only server-approved travel demand.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B22. Walking, coasting, braking and turning

- Rows: 59–65, 67, 68, 72 (10 rows).
- What it is: The walker uses .6 times ground speed at a walk and twice ground speed at a sprint, additionally scaled by nonnegative AI forward demand. Input of .05 or less coasts toward zero by .016 speed per tick. Yaw demand ignores errors below .5°, saturates at 60°, uses a square-root response with .4 floor and gains up to 1.4× at low speed. The bypassed GroundGait motor is dead in BoD. WalkEngine supplies the active walk, reverse and strafe behaviour. Sources: `WalkEngine.java:136`, `WalkEngine.java:151`, `WalkEngine.java:184`, `GroundGait.java:22`, `LocomotionOrchestrator.java:153`.
- In the paper today: verdict row: Movement.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes. F2.5 part A, backlog lines 5113–5121, already slows a tight turn and ramps speed by size (D346/D525). Start times are 6/8/20/30 ticks by species and braking takes two-thirds as long.
- Verdict on merit: **Nublar better**. Size-specific acceleration, slowing before a tight turn and a stepping turn give a long dinosaur weight while preserving the species gait.
- Ruling in the way: D525 already specifies size-dependent acceleration and braking. Keep the measured species ramps and reserve a new choice for reverse speed.
- Proposals:
  - a. **Already in the plan** — D525/F2.5 already ramp to target speed, brake, and preserve distinct gait speeds. D346/F2.5 stop, turn and step in tight quarters and use server turn intent. FAUNA’s 0.016 coast and yaw formula are comparison values.
  - b. **Decision** — Should a ground dinosaur be able to walk backwards at a fixed fraction of forward speed? Today: D525 provides species acceleration and braking, and D346 specifies a stepping turn in a confined space. Neither sets reverse speed. Options: Turn then walk forward, or allow a short reverse at no more than one-third forward speed. Recommendation: Use the existing stepping turn for AI. Test capped reverse when a rider needs to back out of a gate. Package: D487 riding.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B23. Ground support, steps, drops and hops

- Rows: 69–71, 206, 207, 258 (6 rows).
- What it is: Ordinary ground travel uses world collision and a one-block step height. A hop-capable AI may jump rises up to 2 blocks with .125 slack when the body fits. Ground expansion follows non-full collision tops, distinguishes a step from a hop and limits drops to 4 blocks. Missing centre support costs 2.5. the follower requests a permitted hop close to the obstacle. Sources: `FaunaBase.java:613`, `WalkEngine.java:117`, `FaunaWalkNodeEvaluator.java:73`, `FaunaBase.java:1451`, `FaunaWalkNodeEvaluator.java:53`, `RouteFollower.java:1285`.
- In the paper today: verdict row: Movement.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes. F2.1 plans passable body-sized nodes and actual collision-top support under D381.
- Verdict on merit: **Theirs better**. Distinguishing a step, a hop and an unsupported centre avoids routes a long animal cannot physically follow.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep the existing search and teach its ground evaluator the same moves the animal can perform.
- Proposals:
  - a. **Improve** — Allow a node step only when its collision-top rise passes the motor's actual step limit (one block on the reference walker), and reject an unsupported centre when no valid foot support remains. Package: F2.1. At 100 animals: Bound the checks to the cells already visited by each budgeted node. No second search.
  - b. **Decision** — Should any Beta species jump a two-block obstacle while routing? Today: F2.5 already has a Brachiosaurus climb a two-block bank without stepping onto a wall or fence. D536 protects enclosures. Options: Use ordinary steps for all, or permit a named species to hop up to two blocks after a full fit test. Recommendation: Keep the existing species-specific step and bank limits, and omit route-triggered jumps over two-block obstacles so fence heights stay predictable. Package: F2.1.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B24. Seeking rest, settling and waking

- Rows: 73–77 (5 rows).
- What it is: Positive sleep debt competes with safety, with thresholds around .9–1 awake, .2–.35 in sleep hours and zero while sleeping, and carrying suppresses rest. Rest seeks its bed or pack at pace 1 with tolerance at least 1 or .5, giving up at 300 behavior updates. Commanded sit needs speed at most .05, no passenger and no incapacity, and damage can wake a commanded rest. An exhausted flyer may sleep before landing. a settled animal stops, stashes food and clears its sleeping pose on interruption. Sources: `RestDrive.java:35`, `RestHandoff.java:23`, `Rest.java:24`, `Rest.java:53`, `BodyStance.java:11`, `CommandComponent.java:326`.
- In the paper today: verdict row: Needs.
- What Nublar has for the same job: Planned in F2.4/F2.5. Species sleep windows, fatigue, safety and herd rest decide when an animal lies down. SpeciesData and Dinosaur already read activity windows.
- Verdict on merit: **Nublar better**. The group rest schedule and clear interruption conditions make a resting paddock herd readable.
- Ruling in the way: none. Keep the herd sleep schedule and guarantee that damage or movement clears a commanded rest.
- Proposals:
  - a. **Improve** — End a failed bed approach after at most 300 behaviour updates and clear incompatible requests on motion, injury or boarding so a settled animal stops and an interrupted animal wakes. Package: F2.4/F2.5. At 100 animals: A counter and predicate on each existing rest update, at most 100 checks.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B25. Ridden manoeuvre expenditure

- Rows: 81–84 (4 rows).
- What it is: Boost drains .5 stamina per tick in three-dimensional travel. Braking drains .3 stamina per tick in three-dimensional travel. Server-side acceleration under rider control spends .1 stamina per tick times the wind factor in a 3D medium. Rolling with lateral input above 0.1 also costs 0.3 per tick. Sources: `FaunaStaminaSystem.java:16`, `FaunaBase.java:2885`, `FaunaStaminaSystem.java:17`, `FaunaBase.java:2904`, `FaunaStaminaSystem.java:20`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. There is no ridden flying species in D487.
- Verdict on merit: **No dinosaur use**. Aerial rolling and boosting have no rider on the three designated terrestrial dinosaurs.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep the three terrestrial mounts because an aerial energy HUD cannot help their keeper.
- Proposals:
  - a. **Not for Nublar** — No aerial roll or acceleration bill for the three ground mounts. Ordinary sprinting already draws from the animal's energy.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B26. Action-specific attack expenditure

- Rows: 85–87 (3 rows).
- What it is: A sustained attack stream costs 1.4 times the attack cost coefficient per active tick. A projectile costs 10 times its cost coefficient at release. A secondary ability costs 15 stamina on use. Sources: `FaunaStaminaSystem.java:21`, `FaunaStaminaSystem.java:22`, `FaunaStaminaSystem.java:23`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Built in DinoNeedsUtils for the species stamina maximum. F2.4/F2.5 plan D525: below one-third stamina the animal avoids sprinting except to flee, and at zero it walks. F2.4 gates hunting and sprinting by stamina. No generic continuous-beam budget is planned.
- Verdict on merit: **Nublar better**. A spit and a bite need meaningful recovery, but neither requires a sustainable beam with a per-tick fuel cost.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep the spitter's timing and the ordinary hunt energy rule.
- Proposals:
  - a. **Not for Nublar** — Do not introduce shared beam, projectile and secondary-weapon prices to terrestrial dinosaur stamina.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B27. Paralysis and input suppression

- Rows: 92 (1 row).
- What it is: Paralysis stops travel and suppresses player movement and jump input. The immobilised rider loses both jump and movement input. Sources: `FaunaBase.java:2885`, `ParalysisInput.java:11`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. P5 provides localized wounds and P12 provides venom blindness, neither immobilizes a keeper.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Complete loss of movement near a predator would remove a player's chance to retreat or wash off spit.
- Ruling in the way: none. Preserve player control during the existing venom and wound effects.
- Proposals:
  - a. **Not for Nublar** — Keep the keeper able to seek cover or water after a venom hit.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B28. Wounded body sections disable abilities

- Rows: 93, 94 (2 rows).
- What it is: Six accumulated damage to tail7 disables Night Fury flight for 2,400 ticks, with .01/tick repair before the threshold. Wound damage and timer persist, grounded status syncs and the rider or owner receives a notice. Sources: `DragonBase.java:472`, `fauna/wounds/nightfury.json:limit`, `DragonBase.java:509`, `DragonBase.java:523`.
- In the paper today: P5 · design D7 · verdict row: Can damage to one body section disable one ability, apart from health?
- What Nublar has for the same job: Planned in F2.6 with F2.1 parts and F2.3 limp clips. P5/design D7 slow a leg-wounded animal by 30% for about 2,400 ticks and cut the affected section’s strikes to 60%. Hatchlings and juveniles are exempt.
- Verdict on merit: **Same**. A damaged part visibly changing the associated action gives a keeper a reason to inspect the animal.
- Ruling in the way: none. Keep P5’s local consequences and the juvenile exemption.
- Proposals:
  - a. **Already in the plan** — P5/design D7 specify local wound effects and persistence. Use those species effects and their notifications.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B29. Protecting a tamed animal from a lethal attack

- Rows: 95, 96 (2 rows).
- What it is: Optional tame collapse starts at ≤15% health and recovery at ≥35%, reusing grounded sleep presentation. Recovery can disable running and flying independently of attacks. Sources: `IncapacitationComponent.java:47`, `animation_bindings/templates/dragon.json:rig.drive.ground.stance.clips.sleep`, `CrippledFeature.java:5`, `IncapacitationComponent.java:145`.
- In the paper today: P18 · design D12.
- What Nublar has for the same job: Planned in F2.6 under P18/design D12. An eligible lethal attack on a tame can leave it at one HP under the off-by-default option. Environmental and owner kills still count.
- Verdict on merit: **Nublar better**. A lethal-only rescue keeps ordinary health loss meaningful and avoids granting protection against neglect.
- Ruling in the way: none. Keep the D12 lethal-only trigger so ordinary injury and preventable environmental deaths retain their consequences.
- Proposals:
  - a. **Already in the plan** — P18/design D12 already take the opt-in collapse outcome. The source's 15%/35% triggers are not the adopted trigger.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B30. Takeoff and fall recovery

- Rows: 97–101 (5 rows).
- What it is: Takeoff checks four blocks of headroom before granting flight, with a 20-tick launch window and a walking fallback. Ridden takeoff charges 8 stamina before checking the transition, then seeds at least .2 throttle and a 45° nose-up attitude if accepted. Falling more than 6 blocks outside water or climbing can switch to flight with pitch and throttle matched to the fall. Sources: `TakeoffTransition.java:18`, `TakeoffTransition.java:35`, `FaunaBase.java:4564`, `FaunaBase.java:3104`.
- In the paper today: L2 · verdict row: Do any species fly?
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e backlog lines 7233–7236 already names takeoff tests, landing-spot scan and banking as references.
- Verdict on merit: **Theirs better**. Headroom and a falling recovery path prevent a flyer wasting stamina against its enclosure roof.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep flight gated on visible launch and recovery clips.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Use L2's headroom-before-cost correction. Retain the four-block check and compare six-block fall recovery against cliff launches.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B31. Terrain cruise, glide approach and landing flare

- Rows: 102–106 (5 rows).
- What it is: Landing scans down 36 blocks for dry support. A flare enters at most half flight speed, retains .78 horizontal speed each step and caps descent at .6 + .05 × body height. Roam targets 4–8 strides above ground and descends toward 6, with stride max(2,ceil(width)) and no actuator world-height ceiling. A glide planner uses up to 16 bisections. interruption gives airborne control back to the flyer. Sources: `LandTransition.java:19`, `LandTransition.java:52`, `MoveTuning.java:79`, `Roam.java:76`, `LandTransition.java:112`, `Glide.java:12`, `Verbs.java:222`.
- In the paper today: L2 · verdict row: Do any species fly?
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent.
- Verdict on merit: **Theirs better**. A visible descent line and flare let a keeper predict where a pterosaur will land.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep the sequence for the flight package with terrain-relative animation.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. L2 already carries this. Use the 36-block support scan and 4–8-stride terrain band as tuning references.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B32. Powered flight, cruise and glide energy

- Rows: 107–116 (10 rows).
- What it is: Powered flight approaches airspeed × throttle plus strafe/vertical correction, using response × agility × (1 − .1 × bounded throttle) and .97 vertical retention. Cruise holds a target of .8 after a 60-tick hold or a double-forward request. Climbing loses power at .075 and diving gains it at .4 before body modifiers. Excess speed decays, rolls cost throttle and the network quantizes throttle in 0.005 steps. Sources: `FlightEngine.java:292`, `FlightEngine.java:371`, `ThrottleComponent.java:118`, `RiderInputComponent.java:29`, `ThrottleComponent.java:184`, `fauna/physics.json:flight`, `FaunaBase.java:4506`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. Engineering backlog R02e, line 7235, already retains a higher cost for climbing, recovery on descent and full rest before a tired animal flies again. Cruise speed and thrust curves are unspecified.
- Verdict on merit: **Theirs better**. A defined cruise and drive response would make the existing climb and descent energy rule visible in flight.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Test the unridden energy model with the Pteranodon clips before adding manoeuvres.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare powered and gliding speed loss at 0.0028 and 0.0011, with a 0.8 steady cruise target.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B33. Autonomous aerial steering and motion signals

- Rows: 117–126 (10 rows).
- What it is: AI supplies no strafe and derives nose demand from vertical/forward demand above .1, capped at ±65°. AI banks opposite heading error ×2 up to 90°, approached at 1.2 × clamp(10 × agility,2,10). Hover is signalled below .05 vertical and .15 forward speed after subtracting wind carry. Rider and AI climb flags have separate entry and exit thresholds, and velocity is filtered for observers. Sources: `FlightGait.java:15`, `FlightEngine.java:244`, `fauna/physics.json:ai_bank`, `FlightTells.java:23`, `FlightGait.java:44`, `FaunaStateEvaluator.java:30`.
- In the paper today: L2 · verdict row: Do any species fly?
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. The AI terrain band exists as a reference. Bank and hover cues are unspecified.
- Verdict on merit: **Theirs better**. A bank that anticipates a turn is easier to follow from the viewing platform than a sideways-moving animal.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep the AI steering with the authored flyer.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Retain bounded bank and distinct climb entry/exit thresholds. Tune hover under 0.05 vertical and 0.15 forward speed.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B34. Predictive aerial obstacle braking

- Rows: 127 (1 row).
- What it is: Dive braking probes the velocity line every .5 block to 40 and cuts speed quadratically to .35 inside 25 blocks. The predictive brake looks along current velocity before the body reaches solid terrain. Sources: `DiveBreakComponent.java:35`, `DiveBreakComponent.java:60`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. No wall response is specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A pterosaur needs room to turn before it hits an aviary wall and a way out of a failed approach.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep recovery in flight planning because it needs the actual wingspan and turn radius.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Probe ahead along velocity in half-block intervals and test braking against the measured wingspan and stopping distance.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B35. Pilot pitch, bank, stall and ballistic wing folding

- Rows: 128–137, 144 (11 rows).
- What it is: Two-axis steering ignores idle look changes within 15° after 10 air ticks or 30° after 20 ground ticks. Bank causes yaw and pitch drop with gains 25 and 15 and aerodynamic righting returns the body toward level. A rider stalls with pitch ≤−80° below nonzero stall throttle and recovers at pitch ≥45°, and AI clears the stall latch. Folding wings switches to ballistic motion. the optional fin modifier is dead in BoD. Sources: `Attitude2D.java:26`, `FaunaRotationModifiers.java:69`, `fauna/physics.json:attitude`, `FlightEngine.java:222`, `FlightEngine.java:244`, `RollDeadzone.java:13`, `FinComponent.java:22`, `fauna/physics.json:flight.fin_mode`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. R02e plans autonomous flight only. There is no aerial mount specification.
- Verdict on merit: **No dinosaur use**. Pilot roll, stall recovery and folding the wings do not apply to Triceratops, Gallimimus or Brachiosaurus.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep the named ground roster. A pterosaur does not need mouse-flight physics to fly itself.
- Proposals:
  - a. **Not for Nublar** — Exclude mouse flight, ballistic pilot controls and dormant fins from ground riding.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B36. Recovering after hitting an aviary wall

- Rows: 138–141 (4 rows).
- What it is: A ridden horizontal speed loss ≥.15 tests up/down/both sides at four distances for a clear slip before declaring impact. A true wall hit zeroes throttle, cancels cruise and holds for 8 ticks, capping visual severity at 2.5 without injury or ejection. Strafe beyond ±.5 picks a ±45° outward rebound, back below −.5 chooses straight away and neutral stops. A deliberate push-off restores 0.8 throttle, with a bounded outward rotation. Sources: `FlightEngine.java:84`, `WallHit.java:11`, `WallHitTransition.java:87`, `ControlMessageWallHit.java:25`, `WallHit.java:23`, `WallHitTransition.java:108`, `RideTuning.java:16`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. There is no post-impact state in the L2 reference.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A flying animal needs a way to leave a corner when braking was too late.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for the actual aviary collision box and recovery pose.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test the 0.15 speed-loss impact threshold and ±45° outward departures with safe clearance before reapplying thrust.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B37. Double-tap aerial dodge

- Rows: 142, 143 (2 rows).
- What it is: A same-side double tap requests a server-validated 6-block dodge over 14 ticks at speed ≥.5, costing 12 stamina with a 10-tick wait. Dodge rolls use 4,500°/s, .35 approach fraction, 40° overshoot, .3 bounce and .5 drift, settling within .4°/3° per second in ≤1/120-s steps. Sources: `RollComponent.java:74`, `RollComponent.java:105`, `RollComponent.java:276`, `fauna/physics.json:ride`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. There is no aerial combat mount under D487.
- Verdict on merit: **No dinosaur use**. A ridden combat barrel roll has no analogue in the movement of a saddled ground dinosaur.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep aerial combat out of the ground-mount package.
- Proposals:
  - a. **Not for Nublar** — The three mounts need controllable turns on land. A six-block aerial sidestep offers none of them a usable move.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B38. Terrain-generated ridge lift

- Rows: 152 (1 row).
- What it is: Ridge lift compares loaded terrain 6 blocks apart, stays full within 4 blocks of the ridge and fades across 20 more. The flight motor samples loaded terrain on opposite sides of the animal and gains lift from the resulting gradient. Sources: `FlightEngine.java:139`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. L2 carries terrain-relative altitude but no windward ridge force.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A pterosaur gaining height along a ridge gives an observer a visible reason for its flight line.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep it behind a working still-air flight model, where the extra terrain reads can be measured.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare loaded terrain six blocks apart. Skip the lift entirely if either side would require loading a chunk.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B39. Visible wind on the body and wings

- Rows: 153–156 (4 rows).
- What it is: Cosmetic gust lean follows a .05 running mean with .35 pull/.85 damping and yaw/roll/pitch limits 25°/14°/8°. Wind deforms trailing chains with grip .7, swell .6, side .6, up .3, rate 4 and lag .7. Wind ripples membranes at amplitude .045, speed 1.2 and cap 2.5. Sources: `FaunaFlightRotationComponent.java:650`, `fauna/physics.json:wind.lean`, `fauna/physics.json:wind.chains`, `fauna/physics.json:wind.membranes`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. There is no gust deformation rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A small wind response makes ridge lift visible from outside an aviary.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Defer decorative wind until the pterosaur actually responds to gusts.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Try a 0.05 running gust mean on the wing/body pose before adding separate membrane ripple.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B40. Wind compatibility and player controls

- Rows: 157, 158 (2 rows).
- What it is: The wind compatibility screen enables wind and adjusts full strength from .1–3 and taper from 0–5. Flight, lean, body sway, membranes and attacks each get an independent 0–2 wind contribution. Sources: `WindCompatScreen.java:16`, `WindCompatScreen.java:23`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. R02e specifies no external wind provider.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Several sliders for an optional weather provider add setup before a keeper can observe any flight.
- Ruling in the way: none. Leave external weather optional until there is a working still-air flight case.
- Proposals:
  - a. **Not for Nublar** — Keep external wind setup out of the first aviary. One species should fly consistently in still air.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B41. Wading, entering water and returning to land

- Rows: 159–161, 163, 164 (5 rows).
- What it is: The central fluid column is sampled through ceil(height)+2 cells to derive immersed height as a fraction of the body. A swimmer enters at .8 × class float line and only returns to walking when grounded below .4 × float line. A one-step water-entry transition hands movement to the swim motor. The reverse transition hands control back to the ground motor and the pre-load path can use ordinary water contact. Sources: `WaterDepth.java:15`, `WaterDepth.java:37`, `FaunaBase.java:4305`, `FaunaBase.java:4340`, `WaterEnterTransition.java:8`, `WaterExitTransition.java:8`.
- In the paper today: I6 · I8 (safe pre-load config) · verdict row: Can a species travel under water?
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact.
- Verdict on merit: **Same**. Separate entry and exit depths stop a dinosaur changing gait every time it crosses one shoreline cell.
- Ruling in the way: D382–D384 specify surface swimming for Beta land animals. Keep the height-relative threshold because hatchlings need to swim where adults can wade.
- Proposals:
  - a. **Already in the plan** — D382/D383 use height-relative depth and D384 supplies exit travel. I6 already requires a lower, grounded return-to-wade threshold.
  - b. **Improve** — Before species data resolves, use the normal water-contact test for one tick and then reevaluate with the animal's height. Package: F2.1. At 100 animals: At most one deferred comparison per newly loaded animal, or 100 on a herd load.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B42. Settling a slow wet flyer

- Rows: 162, 165 (2 rows).
- What it is: Swimming settles a slow wet flyer using the depth under its feet as well as the body column. Dead on the ordinary ridden route: SplashDownTransition changes directly to aquatic in one step while the live rider path changes transport itself. Sources: `FaunaBase.java:4325`, `SplashDownTransition.java:8`, `FaunaBase.java:3218`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e has no flight-to-floating hand-off rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A tired pterosaur settling on water should not immediately relaunch or get stuck in a half-flying state.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Use the flight and water poses to decide whether the species can actually settle on the water.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test body-depth hand-off at low speed. The separate ridden splash transition is dead on its ordinary route.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B43. Skimming and plunging from flight

- Rows: 166, 167 (2 rows).
- What it is: A flyer moving at half airspeed can skim with .05 drag and .3 rebound, blended by immersion and horizontal speed fraction. A fast submerged flyer or server-side ridden body may plunge for up to 30 spent breath ticks with .05 drag and .04 lift defaults. Sources: `FlightEngine.java:292`, `FlightEngine.java:340`, `Plunge.java:10`, `PhysicsSheet.java:493`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e/D484 already calls for a dive splash, while D392 leaves its trigger for the clip-gated design. No skim or plunge rule is set.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A fish-eating pterosaur touching the water briefly can look distinct from a land dinosaur that fell in.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep this species-specific so an accidental wet wing does not trigger a hunting dive.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare a skim above half cruise with a plunge only when the body is already submerged.
  - b. **Needs art** — Pteranodon dive splash at the crossing point. The R02e backlog identifies missing splash art. Use the F2.3 ring and splash family.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B44. Swimming propulsion, turns and body banking

- Rows: 168, 169, 177–180 (6 rows).
- What it is: Swimming top speed is water stat times SWIM proficiency, with AI sprint demand ×1.5. Aquatic propulsion uses stroke ×2, cap 1.5 and glide bleed .025 with no wind, climb or dive gain. AI swim bank follows opposite yaw step ×3 up to 25°, scaled by speed share and eased .2. Sources: `WaterEngine.java:67`, `SwimSteer.java:9`, `PhysicsSheet.java:812`, `fauna/physics.json:water`, `WaterEngine.java:267`.
- In the paper today: verdict row: Can a species travel under water?
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. F2.1 requires surface travel, but specifies no stroke, drift or bank law.
- Verdict on merit: **Theirs better**. Momentum across the water makes a large swimmer's turn readable and prevents it sliding sideways like a walker.
- Ruling in the way: none. Keep the 90% wading rule and assess sprint pace only after the body actually swims.
- Proposals:
  - a. **Decision** — Should surface swimmers sprint at a higher pace than ordinary swimming? Today: D383 gives wading 90% of land speed. It sets no generic surface-swim sprint multiplier. Options: Use one species water pace, or allow a sprint up to 1.5 times that pace. Recommendation: Use one surface pace for Beta. Evaluate a sprint separately for an aquatic hunter. Package: F2.1/R02d.
  - b. **Later** — R02d Mosasaurus water. Compare a 1.5 stroke cap and a 25° AI bank with the chosen aquatic rig and turn radius.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B45. Ducking, diving and surfacing for air

- Rows: 173–176 (4 rows).
- What it is: An ordinary swimmer can duck for 60 submerged ticks per press, then must release sneak to reset. Below .3 of its air budget a diver aims up 70° at full thrust, and non-divers set level pitch and full thrust. A positive species breath budget overrides the host’s 600 ticks, with vanilla capacity before sheet load. Sources: `WaterEngine.java:85`, `WaterEngine.java:93`, `SpeciesGameplayProfile.java:122`, `FaunaBase.java:4354`.
- In the paper today: verdict row: Can a species travel under water?
- What Nublar has for the same job: Planned in R02d under D484/D532. Mosasaurus needs free depth travel around or above obstacles and open water overhead. R02d already specifies a high-speed breach splash. Beta land animals use surface swimming under D382. The land-species wade rule has no voluntary dive.
- Verdict on merit: **Theirs better**. An air-breathing marine reptile needs enough reserve to surface even after a chase.
- Ruling in the way: D382–D384 specify surface swimming for Beta land animals. Keep routine diving exclusive to a species that hunts underwater.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Reserve the last 30% of air for surfacing. Test a 70° ascent from the deepest habitat.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B46. Breaching at the water surface

- Rows: 181–183 (3 rows).
- What it is: Dead in BoD: an explicit leap-request latch triggers a surface breach but has no ordinary caller. An AI swimmer sprinting at or above .8 top for 80 surface ticks porpoises at sqrt(.16 × 4) × proficiency upward speed. Rising faster than .25 below the float line on the shallow side can trigger a speed-scaled breach kick, and air retains .98 horizontal speed. Sources: `WaterEngine.java:54`, `WaterEngine.java:121`, `WaterEngine.java:176`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02d under D484/D532. Mosasaurus needs free depth travel around or above obstacles and open water overhead. R02d already specifies a high-speed breach splash. Beta land animals use surface swimming under D382. R02d/D484 already specifies a large splash and ring where the body breaches at speed. The existing jumping clip is a candidate requiring verification, and the breach threshold is open.
- Verdict on merit: **Same**. A speed-gated breach gives park observers a distinct surface event and avoids a jump at every waterline crossing.
- Ruling in the way: D484 places Mosasaurus in R02d after Beta. Keep the breach with the marine species and verify its candidate jumping clip before commissioning animation.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Test 80 surface ticks at 0.8 top speed and the 0.25 upward threshold. The explicit leap latch is dead in BoD.
  - b. **Needs art** — Large aquatic breach splash and ring. R02d backlog, “Breach splash” identifies missing splash art and a candidate jumping clip to check.
- Cost and risk: Only surface-ready swimmers test breach conditions, at most 100 cheap speed/depth checks per tick. Clients interpolate the leap. The server validates the launch and never saves a queued breach.

### B47. Finding and climbing a bank

- Rows: 184, 218 (2 rows).
- What it is: On horizontal contact a swimming body tests clearance .5 block ahead, limits bank lift to its step height and cancels vertical momentum after hauling out. Water exits test the four cardinal banks one block above the swimmer. Sources: `WaterEngine.java:190`, `FaunaNeighborSource.java:527`.
- In the paper today: verdict row: Can a species travel under water? · I6.
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. D384 searches a 12 × 4 area with at most six path tests, kicks within 0.6 blocks and abandons an attempt after 600 ticks.
- Verdict on merit: **Same**. An animal that entered a pond needs a physically reachable route out, especially when following a feeder command.
- Ruling in the way: none. Keep the existing bounded climb-out search because it already serves deep paddock ponds.
- Proposals:
  - a. **Already in the plan** — F2.1/D384 already searches a 12 × 4 bank area, tests at most six paths, and kicks within 0.6 blocks of a clear ledge. Use those bounds.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B48. Stranded aquatic animal

- Rows: 185, 186 (2 rows).
- What it is: Unused in the ten base species: a stranded water-only animal retains .6 horizontal momentum and scans 17×17×4 for water every 20 ticks. Unused in BoD: a water-only body kicks .18 horizontally and .32 upward every 16 ticks while stranded and trying to move. Sources: `WaterEngine.java:205`, `WaterEngine.java:243`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02d under D484/D532. Mosasaurus needs free depth travel around or above obstacles and open water overhead. R02d already specifies a high-speed breach splash. Beta land animals use surface swimming under D382. There is no rescue or stranded-motion rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A stranded Mosasaurus is a husbandry problem and needs a visible distress signal and a credible return route.
- Ruling in the way: D484 places Mosasaurus in R02d after Beta. Decide the water-only animal's behaviour in its own package.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Test the dormant 0.18 horizontal kick against a shallow exit and a fully dry enclosure before using it.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B49. Wall climbing and ceiling traversal

- Rows: 187–194, 569 (9 rows).
- What it is: Dead: a species can declare climbing but needs all seven climb settings and a finite route cost, and BoD supplies neither and its AI adapter refuses climb edges. Dead: footing probes step .125 block and refine contact with eight bisections, following moving surfaces or crossing discontinuities. Dead in BoD, boost releases wall contact and springs the climber away from the surface. The wall motor, climbing pose and observer frame are unreachable in all ten shipped species. Sources: `PhysicsSheet.java:559`, `MonstrousnightmareEntity.java:40`, `LevelSpace.java:71`, `ClimbEngine.java:380`, `ClimbEngine.java:467`, `ClimbEngine.java:276`, `animation_bindings/monstrous_nightmare.json:rig.drive.ground`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. R02e takes flight and R02d swimming. Neither gives an animal wall adhesion.
- Verdict on merit: **No dinosaur use**. None of the scheduled dinosaurs or marine reptiles can support itself upside down on a wall or ceiling.
- Ruling in the way: none. A bank or step test covers the relevant dinosaur movement without ceiling adhesion.
- Proposals:
  - a. **Not for Nublar** — Exclude wall adhesion and spring-off. A terrestrial dinosaur scrambling over a ledge uses the ground step and bank tests.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B50. Searching across land, air and water in one route

- Rows: 195–197, 219–221 (6 rows).
- What it is: A per-body search indexes x/y/z plus medium, joining ground, air and water in one weighted route. Each query captures the mob and region in a cube of radius ceil(navRange)+24 with range at least 64. A completed ground-only search bounds a second mixed-mode search. A goal-aligned landing column and a cost-aware heuristic connect searches. movable decks have their own coordinate frame. Sources: `NavSolver.java:91`, `NavSolver.java:186`, `NavSnapshot.java:21`, `FaunaBase.java:1674`, `NavSolver.java:61`, `NavSolver.java:565`.
- In the paper today: verdict row: Pathfinding · 3.5 Not taken: Path search on worker threads.
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes.
- Verdict on merit: **Theirs better**. One connected route could solve the return from a cliff or island that ground-only navigation cannot reach.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Re-open multi-medium search only if an R02d or R02e trip fails with bounded hand-offs around an actual obstacle.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test a ground-to-cliff-to-ground trip and compare bounded hand-offs to a joint route before adding a second solver.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B51. Species route costs, hazards and medium tolls

- Rows: 198–201, 212, 213, 217, 222, 223, 228, 229, 231 (12 rows).
- What it is: Ground, air, water and climb have independent species prices, and defaults are 1/closed/4/closed and explicit null closes a medium. Fire, lava and spike immunities affect route prices before explicit hazard overrides, where negative prohibits entry. Medium changes add fixed tolls of 8 for takeoff/landing, 4 for water in/out, 6 for splash and 5 for unused climb attachment/detachment. Water urgency and species overrides can change the preferred path. the underscored example profile is not playable. Sources: `SpeciesProfile.java:321`, `NavSnapshot.java:76`, `NavSnapshot.java:61`, `SpeciesGameplayProfile.java:214`, `MoveTuning.java:7`, `NavSolver.java:324`, `fauna/species/_template.json:movement`, `SpeciesProfiles.java:28`.
- In the paper today: verdict row: Pathfinding.
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes. F2.1/D384 retries water routes with a lower water cost only if the new path reaches the goal. F2.7 Heat resistance lowers path costs near fire, lava and magma independently of the damage reduction.
- Verdict on merit: **Theirs better**. Distinct passability and cost keep an incapable animal out of lava while letting a capable swimmer cross for food.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Retain vanilla search and price its legal edges instead of starting another route engine.
- Proposals:
  - a. **Already in the plan** — D384/F2.1 already price poor water crossings and retry where a need cannot be reached. F2.7 provides heat-gene hazard pricing. The reference species cost table and inter-medium tolls are new.
  - b. **Improve** — Validate every enabled medium price as finite and positive, cache the water-to-ground cost difference per profile, treat a closed medium as impassable and keep demo profiles out of runtime species lookups. Package: F2.1/M0.B00. At 100 animals: One check per configured edge type on reload. Up to one cached cost read per visited node.
  - c. **Decision** — Should changing medium itself carry a route cost? Today: D384 changes water cost for a failed food or hunt route. Options: Use node prices alone or add a fixed entry/exit price. Recommendation: Trial a four-unit water transition toll to discourage repeated bank crossings. Keep explicit hazard vetoes absolute. Package: F2.1.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B52. Doors and narrow openings

- Rows: 202, 205, 257 (3 rows).
- What it is: A species can open doors only when its class admits it, as on Speed Stinger. A door allows width ≤.625 block and steering aims off the open panel. Door alignment looks four nodes ahead, begins within 3 blocks and releases 1 block beyond the door. Sources: `SpeedStingerEntity.java:35`, `FaunaWalkNodeEvaluator.java:53`, `BodyFit.java:199`, `FaunaWalkNodeEvaluator.java:142`, `RouteFollower.java:814`.
- In the paper today: nothing.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes. F2.1 requires a gap that fits the whole animal. D536 governs fence power and type. Neither rule lets a dinosaur operate a closed keeper door.
- Verdict on merit: **Gap (Nublar has nothing for it)**. An intelligent small dinosaur opening keeper doors changes what a safe enclosure means.
- Ruling in the way: D536 makes fence breaches depend on power, fence class and species. Keep enclosure security explicit. Any door opener must be a named species exception.
- Proposals:
  - a. **Decision** — Can a small dinosaur open a keeper door? Today: D536 defines fence breaches. F2.1 requires the body to fit. Options: Treat closed doors as solid, or allow tagged species to operate a door below a width limit. Recommendation: Keep closed doors solid and route around the actual panel of an already open door. Package: F2.1/F3.1 fences.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B53. Body fit at path start, goal and intervening cells

- Rows: 203, 204, 251, 252 (4 rows).
- What it is: Ground body-fit rounds width up after .001 slack and height up to at least one cell, centring odd and even footprints differently. Dry and wet clearance are cached separately across the whole footprint, including collision shapes intruding from below. Goal tolerance grows with half the footprint and adds one cell in non-ground modes. Sources: `BodyFit.java:38`, `BodyFit.java:62`, `BodyFit.java:129`, `FaunaNeighborSource.java:203`, `NavSolver.java:223`.
- In the paper today: verdict row: Movement.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes.
- Verdict on merit: **Same**. Growing bodies should be refused a passage as soon as their shoulders or head would collide.
- Ruling in the way: none. Keep the shared clearance test so every creature uses its current size.
- Proposals:
  - a. **Already in the plan** — F2.1 backlog lines 3604–3618 require full movement-box clearance and actual collision shapes, with different wet and dry admission. F2.5 applies the scaled torso width when routing.
  - b. **Improve** — Try the nearest valid start and use half the current footprint as goal tolerance, and cache wet and dry fit separately for one search. Package: F2.1. At 100 animals: One bounded start check and two cache kinds per budgeted search, independent of total herd population.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B54. Surface-swimmer path lattice

- Rows: 208 (1 row).
- What it is: Surface swimmers try four cardinal neighbours at elevations 0,+1,−1,+2,−2 with water below and dry headroom. The surface lattice requires the swimmer to fit with water below and air for its head. Sources: `SwimNodeEvaluator.java:41`, `SwimNodeEvaluator.java:84`.
- In the paper today: verdict rows: Movement · Pathfinding · Can a species travel under water?
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. F2.1 backlog lines 3610–3623 requires a traversable body-sized surface path and dry/wadeable shore neighbours. D384 bounds the bank search.
- Verdict on merit: **Theirs better**. Surface paths need dry headroom while an underwater hunter must fit along the entire diagonal segment.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep bank routing on vanilla nodes. Evaluate volumetric paths for the marine species separately.
- Proposals:
  - a. **Already in the plan** — D382–D384 and F2.1 already require traversable surface water and a clear bank exit. The four-neighbour lattice is a reference implementation.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B55. Volumetric diver paths

- Rows: 209 (1 row).
- What it is: Diver routes test 26 directions at body stride, sampling every largest-axis block for fit and central water. Intermediate samples must stay in water and leave room for the whole body. Sources: `WaterLattice.java:22`, `BodyFit.java:156`.
- In the paper today: verdict row: Pathfinding (one search spans water) · verdict row: Can a species travel under water?
- What Nublar has for the same job: Planned in R02d under D484/D532. Mosasaurus needs free depth travel around or above obstacles and open water overhead. R02d already specifies a high-speed breach splash. Beta land animals use surface swimming under D382. R02d/D532 already requires paths around or over obstacles with open water overhead and forbids going under arches, platforms and tunnels. Lattice and sampling stride are open.
- Verdict on merit: **Theirs better**. A diagonal shortcut should not take a marine reptile's head through the wall of its tank.
- Ruling in the way: D484 places Mosasaurus in R02d after Beta. Wait for the marine animal and fit checks at its real body stride.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Compare 26 candidate directions at body stride with intermediate samples, and reject covered columns even if the body fits, as D532 requires.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B56. Air corridors, launch and landing edges

- Rows: 210, 211, 214–216, 254, 256 (7 rows).
- What it is: Air routes take 26 directions at max(2,ceil(width)) stride, testing intermediate volumes, and the vanilla fly evaluator supplies a centred start. Takeoff edges require overhead clearance and ledge launches test a clear cardinal departure. A splash edge looks down up to eight blocks for reachable water. Clear air segments can skip search, while pruning retains crests, mode seams and underwater nodes. Sources: `AirLattice.java:39`, `Lattice.java:13`, `FaunaNeighborSource.java:405`, `FaunaNeighborSource.java:548`, `Ribbon.java:154`, `Ribbon.java:203`.
- In the paper today: verdict row: Pathfinding · L2.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent.
- Verdict on merit: **Theirs better**. A wingspan-sized corridor keeps an entire pterosaur clear of the aviary roof or landing ledge.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for a measured body size before choosing the grid stride.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Use 26 directions with stride at least two blocks, intermediate body checks and an eight-block splash search only where water entry is legal.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B57. Remembered dangerous places and route avoidance

- Rows: 224, 225 (2 rows).
- What it is: Up to eight danger locations merge within 3 blocks, fade over 6 blocks and expire across 6,000 ticks. Heard combat adds .03–.15 times heard strength by nervousness, and same-medium route edges pay eight times the strongest local severity. Sources: `Places.java:38`, `Places.java:85`, `Places.java:125`, `NavSolver.java:211`.
- In the paper today: verdict row: Does an animal remember places after an encounter? · design D1.
- What Nublar has for the same job: Planned in F2.0/F2.5. An animal remembers a danger place for one day and one to three meal/water locations by intelligence (paper §2, place-memory row). There is no severity-priced edge field.
- Verdict on merit: **Theirs better**. Avoiding one recently dangerous gate lets a herd respond to repeated attacks without turning its whole paddock into forbidden ground.
- Ruling in the way: none. Keep the one-day place memory separate from any new weighted path penalty.
- Proposals:
  - a. **Decision** — Should a dinosaur temporarily route around the spot where it heard fighting? Today: One danger place lasts one day. P1/P27/design D1 track individual attackers, with no graded edge surcharge. Options: Use the current memory only or keep up to eight fading marks for 6,000 ticks. Recommendation: Trial a mark only after witnessed harm, with a reachable feeder and exit always available. Package: F2.0/F2.5.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B58. Choosing a lone hunter's ground approach

- Rows: 226, 227, 230, 238–246 (12 rows).
- What it is: The movement style with highest trait, posture and species score wins, with ×1.08 incumbent bias and zero excluding a style. Cover chooses the best concealed of eight candidate positions. Inside spring range the selector excludes cover, creep and freeze, while airborne selection also excludes hold. Close, arc, flank, withdraw, cover, creep, freeze and hold have distinct targets, speeds and exit conditions. Sources: `MoveStyles.java:136`, `SpeciesProfile.java:375`, `MoveStyles.java:244`, `CoverManeuver.java:16`, `MoveStyles.java:131`.
- In the paper today: P7 · P26 · design D4 · verdict row: Does a lone hunter's approach vary by individual?
- What Nublar has for the same job: Planned in F2.5 part B under P7/design D4. F2.0 supplies the behaviour genes. Editable traits move the sprint distance within 6–14 blocks and bias rear approach and ambush timing. F2.5 part B retains the ambush wait and trait-dependent rear approach under P7/design D4.
- Verdict on merit: **Nublar better**. A visible gene influence on a short list of useful approaches matters more to breeding than eight invisible style weights.
- Ruling in the way: D30 keeps gene effects in Java and exposes approved numeric endpoints. Keep the approved genes and use posture as a condition on the approach.
- Proposals:
  - a. **Already in the plan** — P7/design D4 already take gene-biased close/rear approaches, a 6–14-block sprint threshold and a 600–1,200-tick ambush wait. Retain the approved species gates.
  - b. **Improve** — Mark impossible approaches ineligible before ranking, and keep a stationary hold distinct from cover, and a zero weight must never win. Package: F2.5 part B. At 100 animals: At most eight eligibility checks per lone hunter decision, with no pack member scan.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B59. Hearing, sound travel and event classification

- Rows: 232–237 (6 rows).
- What it is: An eye-centred vibration listener admits ordinary events within ceil(24 × hearing factor), with the factor from 1 to 2 before event-specific limits. Sound reaches the listener after max(1,ceil(distance/17)) ticks. The listener classifies combat, construction, movement, feeding and vocal events before handing them to the active mind. Self, dampened, creative and spectator events can be filtered, custom calls have a 40-block event range, and pending vibrations can survive a reload. Sources: `FaunaNoiseListener.java:120`, `SenseTuning.java:63`, `FaunaNoiseListener.java:129`, `NoiseKind.java:35`, `FaunaNoiseListener.java:165`, `FaunaNoiseListener.java:86`.
- In the paper today: P11 · P14 · P23 · I4 · design D10 · verdict row: Is hearing fully specified?
- What Nublar has for the same job: Planned in F2.6. P14/P23 and design D10 set hearing by event, e.g. eating 6 and footsteps 12 blocks. P11 investigates repeated unexplained noise. P11/design D10 require repeated unexplained noise from one place and suspend investigation during flight from a threat, combat, hunting or sleep.
- Verdict on merit: **Nublar better**. Event-specific distance and an identifiable source let a keeper quiet their approach or deliberately draw an animal's attention.
- Ruling in the way: none. Preserve the decided per-event hearing ranges rather than adding a second generic radius.
- Proposals:
  - a. **Already in the plan** — P14/P23/design D10 take per-event ranges, species hearing factors and the adopted source/motion filters. P11 covers the follow-up investigation.
  - b. **Not for Nublar** — Leave delayed sound propagation and saved in-flight sounds out of enclosure hearing. A relog should not restartle the herd.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

### B60. Aerial hunting approaches

- Rows: 247–250 (4 rows).
- What it is: In air a direct close becomes a stoop toward the target. In air an arc becomes an orbit around the subject. In air a withdrawal breaks away and climbs. The remaining flank manoeuvre chooses a lateral offset in the air. Sources: `MoveStyles.java:229`, `StoopManeuver.java:16`, `MoveStyles.java:231`, `OrbitManeuver.java:16`, `MoveStyles.java:235`, `BreakManeuver.java:12`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. L2 covers travel. It does not assign aerial prey manoeuvres.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A fish-eating flyer can circle before a stoop. All four air combat manoeuvres would add little to a park display.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for flight and a prey relationship before retaining a hunting manoeuvre.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Carry the orbit-to-stoop pair from the four behaviours. Test that the flyer can break away with height to recover.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B61. Reusing routes and invalidating them after edits

- Rows: 253, 255 (2 rows).
- What it is: Unchanged goals can reuse the remaining route, and deck-local goals within Manhattan distance 1 can reuse it too. Block edits within 8 blocks of remaining nodes or their segments invalidate the affected route. Sources: `RouteFollower.java:497`, `RouteFollower.java:838`.
- In the paper today: nothing.
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes. F2.4 backlog lines 4845–4850 already track chunk edits to wake a failed food/water search. They do not invalidate an active route when the remaining corridor changes.
- Verdict on merit: **Theirs better**. Replacing one fence should invalidate the routes that cross it without waking every animal in the paddock.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Retain route reuse on the game thread where the block edit and path ownership agree.
- Proposals:
  - a. **Improve** — Reuse an unchanged goal, and flag its remaining path when an edit intersects an eight-block corridor, and consume the flag inside the existing path quota. Package: F2.5. At 100 animals: At most two new fallback starts per herd per tick. Index remaining sections to avoid 100 full path scans on each edit.
- Cost and risk: At most two fallback starts per herd/tick. Section-index cost grows with path crossings of the edited area. No client work, saved path or client invalidation authority.

### B62. Path workers, cancellation and stale results

- Rows: 259–263 (5 rows).
- What it is: One pending job per follower uses a generation token to drop obsolete starts and reject stale completions. Worker pool size is max(2,floor(cores/2)) with one job per requesting animal. A worker exception yields a null route, indistinguishable from an ordinary failure at delivery. The game thread drains the whole completion queue and each worker has a 4,096-cell cache. Sources: `RouteFollower.java:531`, `AsyncSolver.java:33`, `AsyncSolver.java:13`, `AsyncSolver.java:44`, `WorkerPathTypeCache.java:25`.
- In the paper today: 3.5 Not taken: Path search on worker threads · verdict row: Is there a per-herd cap on new fallback paths each tick?
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes.
- Verdict on merit: **Nublar better**. A small herd quota prevents 100 completed searches from freezing one server tick.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep the game thread and still discard results belonging to old requests.
- Proposals:
  - a. **Improve** — Give each active path request one generation and discard a completion after the goal, world or owner changes. Package: F2.5. At 100 animals: One integer per requesting dinosaur, at most 100 comparisons on a herd-wide reset.
- Cost and risk: At most one live generation per requester, hence 100 integers for 100 animals. No new workers or client sync. Reject late results after a goal or level change.

### B63. Search limits, partial paths and closed-goal diagnosis

- Rows: 264–269 (6 rows).
- What it is: Each pass stops at its 5,000th loop entry before popping, hence at most 4,999 pops including stale entries, possibly across multiple passes per request. A capped ground search can spend 256 further nodes to diagnose whether the destination sits in a closed pocket. A certified closed goal is skipped for 40 ticks within Manhattan distance 4. The solver caps the horizon, distinguishes failure causes and rejects partials under five blocks or chains longer than six. Sources: `NavSolver.java:186`, `NavSolver.java:303`, `RouteFollower.java:1208`.
- In the paper today: verdict row: Pathfinding · I1 · design D2 (failed flee routes only).
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes. F2.4 backlog lines 4843–4848 and its search acceptance case suppress another test of an unreachable diet block for 600 ticks. A generic non-food closed-goal diagnostic is unspecified. Its failed-target ring holds 64 positions, with food/water backoff from 20/40 up to 600 ticks.
- Verdict on merit: **Theirs better**. A known unreachable feeder should stop consuming the herd's path budget until something changes.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep fallback quotas and diagnose failure only inside the shared work allowance.
- Proposals:
  - a. **Already in the plan** — F2.4 bounds reach tests and the search radius, and already caches an unreachable diet position for 600 ticks. That satisfies row 269 for food without shortening it to 40 ticks.
  - b. **Improve** — Record each failure’s expansion count, distance limit and termination reason, charging any 256-node diagnostic to the existing allowance and caching a certified closed non-food goal for 40 ticks alongside the 600-tick food exclusion. Package: F2.5. At 100 animals: At most two admitted herd fallbacks per tick. No additional flood fill for each of 100 animals.
- Cost and risk: At most two admitted fallbacks per herd/tick. A diagnostic pocket fill must draw on the same expansion budget. No client traffic or persisted search state. Reject stale results.

### B64. Stuck detection and escape retries

- Rows: 270–273, 284, 285 (6 rows).
- What it is: Less than 2.5 blocks of progress over 80 world ticks permits two replans before declaring failure. A failed landing approach may back up twice, and remaining grounded for 40 air-follower updates abandons the route (about 80–320 world ticks). Each failed route adds .20 to stuck pressure up to 1 and .50 qualifies as cornered. Pressure fades by 0.97 on clean updates. a reused timestamp can immediately re-time out, and pending paths are rebuilt on load. Sources: `RouteFollower.java:1208`, `RouteFollower.java:1248`, `RouteFollower.java:1311`, `FaunaMind.java:1413`, `FaunaMind.java:1431`, `RouteFollower.java:531`, `AsyncSolver.java:33`.
- In the paper today: I1 · P9 · design D2 · verdict row: Is there a per-herd cap on new fallback paths each tick?
- What Nublar has for the same job: Planned in F2.6 and F2.5. P8 uses the herd heading first. I1/P9/design D2 distinguish the D523 windowed failure test from three consecutive failures for the adult Gallimimus. F2.4/D389 abandons a hunt within 200 ticks of the last progress, and F2.5 has a stuck ladder. I1/P9 retain their own escape-failure tests.
- Verdict on merit: **Nublar better**. Counted failures make a cornered Gallimimus defend itself without letting every slow animal attack its keeper.
- Ruling in the way: none. Keep the adult Gallimimus test and the normal stuck recovery on separate counters.
- Proposals:
  - a. **Already in the plan** — P9/I1/design D2 define the failure evidence for a cornered animal. F2.4/D389 checks progress within 200 ticks. The donor’s 80-tick distance test is a comparison.
  - b. **Improve** — Use the existing progress watchdog and live-only path state, clear it on reload and reset the failure timestamp on a resubmit, and show decaying diagnostic pressure separately from D2's failure count. Package: F2.5. At 100 animals: One timestamp and pressure value per active follower and no saved route.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B65. Scheduling herd steering and navigation

- Rows: 274, 275 (2 rows).
- What it is: Each mind owns its route, and flock separation, alignment and cohesion alter steering independently of the solver. Thought and route updates run every 2 or 8 ticks beyond max(48,half simulation range), while steering continues every tick and UUID phases slow work. Sources: `FaunaMind.java:117`, `Flock.java:54`, `FaunaTicker.java:92`, `FaunaTicker.java:187`.
- In the paper today: P8 · P20 · I5 · design D2 · design D8 · verdict rows: Optimization · Pathfinding.
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes.
- Verdict on merit: **Nublar better**. Shared headings and two herd fallbacks per tick leave more room for 100 animals than one independent search per follower.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep the herd quota because distance staggering alone cannot cap simultaneous searches.
- Proposals:
  - a. **Already in the plan** — F2.5 and P20/I5/design D8 already phase herd work. P8/design D2 carry heading alignment.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B66. Measuring confinement and choosing a refuge

- Rows: 276–279 (4 rows).
- What it is: A separate single server worker fills a confinement volume in 1,024-cell slices up to 16,384 cells. Exhausting the pocket frontier certifies confinement, and reaching the cap can report free. A trapped animal selects the cell maximizing distance from the feared point plus distance from its current position. A cached pocket is remeasured after relevant edits. hitting the size limit need not mean the pocket was closed. Sources: `PocketQueue.java:12`, `PocketFill.java:37`, `PocketFill.java:74`, `PocketQueue.java:67`, `Pocket.java:148`.
- In the paper today: 3.5 Not taken: Confinement fear and breaking out of a pen · I1 · design D2.
- What Nublar has for the same job: Planned in F2.6 and F2.5. P8 uses the herd heading first. I1/P9/design D2 distinguish the D523 windowed failure test from three consecutive failures for the adult Gallimimus. There is no pen flood fill or scheduled pocket cache.
- Verdict on merit: **Nublar better**. Failed escape routes already identify a cornered animal without allocating a 16,384-cell volume per frightened dinosaur.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep the budget and the existing cornered response. Any far-point selection must reuse known reachable cells.
- Proposals:
  - a. **Decision** — When a frightened dinosaur cannot escape, should it move to the farthest reachable place in the pen? Today: I1/P9/design D2 define the no-way-out response. D536 protects fences. Options: Run the existing escape response, or compare already reached endpoints and choose the farthest from the threat. Recommendation: Use the reachable far point only while escape remains active, before any decided stand/guard response. Allocate zero extra flood-fill cells. Package: F2.6/F2.5.
- Cost and risk: One farthest-candidate comparison per already visited endpoint. A 100-animal pen must never start 100 independent fills. No client sync, persisted bitsets or player-set fear scores.

### B67. Pen fear and deliberate wall breaking

- Rows: 280–283 (4 rows).
- What it is: A trapped body marks its pocket centre with up to .0004167 danger per elapsed tick, scaled by remaining energy, freedom from hunger and, when owned, one minus bond share. A trapped animal turns on walls when local danger times its fight share reaches an aggression-dependent threshold. Breakout excludes block entities and hardness outside 0–3, then permits soft substrates at medium mass, axe materials above medium and pickaxe materials up to hardness 2 above heavy. Under griefing rules a raging animal can break eligible blocks once every 40 ticks. Sources: `FaunaMind.java:1444`, `Places.java:38`, `FaunaMind.java:1461`, `FaunaTicker.java:247`, `FaunaBase.java:3447`.
- In the paper today: 3.5 Not taken: Confinement fear and breaking out of a pen.
- What Nublar has for the same job: Planned in F2.0 under D536. Animals never attack fences. Species and fence power/type determine whether an animal can break through.
- Verdict on merit: **Nublar better**. An operable security fence lets the player solve park failures by repairing power rather than guessing when a wall will be eaten.
- Ruling in the way: D536 makes fence breaches depend on power, fence class and species. Keep the fence rule because power and fence class are observable park systems.
- Proposals:
  - a. **Not for Nublar** — Keep confinement distress separate from breaking ordinary walls or powered fences.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

### B68. Grasp reach and catch selection

- Rows: 286–297, 308 (13 rows).
- What it is: Six species define paired left/right catching limbs, with per-limb reach of 2.2/2/2/2.17/1.9/1.23 blocks for Nadder, Gronckle, Zippleback, Nightmare, Night Fury and Skrill respectively. A catch requires all grippers to reach the prey at the same instant. Maximum target width is (greatest origin separation + shortest reach) × holder scale. A swept test samples 1–8 instants and ranks legal candidates before detaching the selected animal from its old support. Sources: `GripSpec.java:99`, `animation_bindings/deadly_nadder.json:rig.grip`, `GripReach.java:37`, `GripSpec.java:87`, `GripComponent.java:387`, `GripComponent.java:438`.
- In the paper today: L3.
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate.
- Verdict on merit: **Theirs better**. Requiring both limbs to reach prevents a predator snatching prey across a fence with an invisible radius.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Keep the reach test with the first visible grasp.
- Proposals:
  - a. **Later** — D532 prey handling. L3 already carries paired reach. Retain the swept 1–8 samples for fast crossings and reject a target wider than the limb spread.
  - b. **Needs art** — Predator grab-contact clip with both participating bodies visible. D516/D532 reserve contact animation for the artist, and the backlog records that no species has the clip.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

### B69. Grip ownership, save and release on invalidation

- Rows: 298–300, 343 (4 rows).
- What it is: Refuse dead, removed, nonpickable or spectating bodies, multipart children, vehicles, own passengers, existing grips, other holders and incapacitated FAUNA bodies. An existing grip releases on removal, death, crossing levels, loss of holder ownership or incapacitation of a FAUNA captive. A saved target UUID and three pull coordinates can reattach a nearby living captive, and deck state and escape input are transient. Sources: `GripComponent.java:387`, `GripComponent.java:379`, `GripComponent.java:1181`, `GripComponent.java:197`.
- In the paper today: nothing.
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate. The candidate has no save or ownership contract.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A captive should never be duplicated, follow a vanished carrier or reappear across dimensions.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Keep the invariant when a real captive is introduced.
- Proposals:
  - a. **Later** — D532 prey handling. Retain one server holder per live target and one saved target UUID. Validate both bodies and world before restoring a link.
- Cost and risk: One eligible holder/link per captive, two checked IDs per restore. Validate the same level and living target before reconnecting. No client can grant a second holder.

### B70. Grabbing players and escaping a hold

- Rows: 301, 326–329, 341 (6 rows).
- What it is: Player capture requires the world switch and eligible server PvP, rejects invulnerable targets and normally excludes creative players. More than 20 consecutive out-of-tolerance ticks free the held player. A captured player escapes by a directional sequence of max(3,round((3+2 × class ordinal) × holder scale)) with at most eight queued inputs. A freed player gains 60 ticks of immunity from the same holder, and a held player retains independent head yaw. Sources: `GripComponent.java:387`, `GripComponent.java:411`, `GripComponent.java:525`, `GripComponent.java:477`, `GripComponent.java:503`, `CameraPositionMixin.java:143`, `Grip.java:71`.
- In the paper today: 3.5 Not taken: grabbing players · 3.5 Not taken: bucking minigame.
- What Nublar has for the same job: Nothing specified for this job. F2.6 has no PvP capture or escape game. The unassigned D532 backlog separately mentions a predator carrying a player in its jaws, gated on a D516 artist clip; §3.5 rejects the studied player-grabbing feature.
- Verdict on merit: **Nublar better**. A trapped keeper losing control to a directional minigame is hard to reconcile with a park built around safe observation.
- Ruling in the way: D532/D516 leave a player-in-jaws candidate behind missing contact art, and the paper §3.5 rejects grabbing players. Keep the player escape minigame out even if the lead later considers a scripted carry.
- Proposals:
  - a. **Not for Nublar** — Do not give a predator a player captive, forced camera or escape input sequence.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

### B71. Rescuing a falling owner

- Rows: 302, 330, 344, 345 (4 rows).
- What it is: A designated owner rescue checks a union of recent target boxes expanded 3.5 blocks and uses its own target-specific mass gate. A bond-9 rescue drive predicts the falling owner’s intercept from successive positions, catches them and seeks set-down, and the albino drive omits the gate. Rescue identifies a crouching owner within 256 blocks after a fall of 1.5 blocks if there are 12 blocks of air below, or after 6 blocks of falling, excluding gliding, riding and creative flight. Releasing crouch asks the rescuing carrier to let go. Sources: `GripComponent.java:295`, `GripComponent.java:411`, `RescueDrive.java:12`, `Rescue.java:31`, `FaunaBase.java:3533`.
- In the paper today: 3.5 Not taken: owner rescue.
- What Nublar has for the same job: Nothing specified for this job. The three proposed D487 mounts are terrestrial and F2.6 gives no tame animal a flying rescue duty.
- Verdict on merit: **No dinosaur use**. None of the riding dinosaurs can intercept a falling keeper in midair and carry them to a safe landing.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep falling rescue outside taming. A loyal ground animal cannot perform the manoeuvre.
- Proposals:
  - a. **Not for Nublar** — A keeper falling from a viewing tower needs a safe park structure, not a flying interception.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

### B72. Grabbing movable structures

- Rows: 318–321 (4 rows).
- What it is: Dead acquisition path: the moving-structure candidate finder returns null despite deck tether, structure mass and client box replay support. Dead on normal acquisition, an optional moving-platform hook excludes a held structure from passage collision. Dead on normal acquisition, clients replay the claimed structure’s bounding box while it is held. Acquiring a moving structure is dead in the studied game. Sources: `GripComponent.java:615`, `GripDeckReplay.java:13`, `GripComponent.java:150`, `SableHeldCollisionMixin.java:19`, `GripDeckReplay.java:14`, `GripComponent.java:1142`, `GripComponent.java:674`, `GripComponent.java:716`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F3 park construction has no prey-like movable structure grip.
- Verdict on merit: **No dinosaur use**. A dinosaur lifting a moving deck has no plausible equivalent in prey transport or handling a park animal.
- Ruling in the way: none. Leave movable structures under the building and vehicle systems.
- Proposals:
  - a. **Not for Nublar** — Do not extend a prey link into a mechanism for moving player-built structures.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

### B73. Physical suspension of a carried body

- Rows: 322–325 (4 rows).
- What it is: The holder reels initial separation in by .3 × body scale blocks per tick. A fixed-length hanging load integrates four quarter-tick steps with stiffness rate² and drag 2 × damping × rate, and the ordinary swing uses .26/.75. Held entities are pinned after server and client ticks, losing self-motion, walking animation, collision pushes and fall distance. Forward, backward and sideways swing have separate angle limits and do not depend on a viewing client. Sources: `GripComponent.java:269`, `fauna/physics.json:grip.pull`, `GripHang.java:68`, `GripHang.java:103`, `Grip.java:64`, `HeldEntityMixin.java:39`.
- In the paper today: nothing.
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate. The planned candidate has no suspended-body physics contract.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A caught animal should follow a turn without clipping through the carrier or stretching away from the jaw.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Develop the physical pin with the candidate animal before adding decorative grip smoothing.
- Proposals:
  - a. **Later** — D532 prey handling. Trial four quarter-tick steps and 20°/35°/50° swing bounds only on actual held pairs.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

### B74. Throwing prey and setting it down

- Rows: 331–333 (3 rows).
- What it is: Air release imparts hang velocity plus (hang velocity−carrier velocity) × (fling−1), with fling 2. An eligible thrown body retains .99 horizontal speed for at most 100 airborne ticks. A grounded set-down zeroes release velocity. Sources: `GripComponent.java:870`, `fauna/physics.json:grip.fling`, `Grip.java:19`, `Grip.java:64`.
- In the paper today: L3 (prey-handling candidate · the throw impulse is unspecified).
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate.
- Verdict on merit: **Theirs better**. Setting prey down safely should look and behave differently from flinging it during a kill.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Keep throw tuning with D532 because an impulse can carry a target across an enclosure.
- Proposals:
  - a. **Later** — D532 prey handling. Use zero speed on a supported set-down and test the 0.99 air-speed retention with a hard maximum release impulse.
  - b. **Needs art** — Predator throw-contact clip, with a distinct release frame. D516/D532 and the unassigned prey-handling backlog record that no species has one.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

### B75. Rendering the grip, held pose and digits

- Rows: 334–340, 342, 603, 628 (10 rows).
- What it is: Rendered hip samples expire after 2 ticks, with two .1 filters and spring integration steps at most .05 tick. A designated reporter may submit a finite stance offset within reach. A held target’s box drives the limb pose and digits curl individually, with grip hang/sweep/trail 60°/70°/30°, tuck .2, bite 1 and curl cap 100°. The displayed hold smooths hip movement, clears the ground and reserves the relevant IK chain. Sources: `DrawnHips.java:42`, `DrawnHips.java:95`, `GripComponent.java:812`, `GripPose.java:54`, `GripSolver.java:93`.
- In the paper today: nothing.
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate. There is no hanging-pose or attachment replication design.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A single visible hold point makes the difference between prey in a predator's grasp and prey floating beside it.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Keep the link authoritative and wait for a predator with usable holding limbs or jaws.
- Proposals:
  - a. **Later** — D532 prey handling. Compare two-tick render sample freshness. Publish one attachment and reserve just its limb chain.
  - b. **Needs art** — A predator-specific sustained jaw hold and matching suspended prey pose. D516/D532 say no species has an artist-made prey-contact clip.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

### B76. Holding and stashing items in the mouth

- Rows: 346, 665 (2 rows).
- What it is: An item in the mouth saves its stack and optional source UUID and can be stashed with a 20-tick pickup delay. A carried stack follows its carrying bone, per-item rotation and scale compensation, converting model pixel offsets to blocks at 16:1. Sources: `CarryComponent.java:51`, `CarryComponent.java:114`, `CarriedItemLayer.java:67`, `CarrySpec.java:8`.
- In the paper today: 3.5 Not taken: Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- What Nublar has for the same job: Nothing specified for this job. F2.4/F2.3 leave visible mouth debris after feeding, but no persisted stack can be carried away from the feeder.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A carried food item would let a keeper see a predator move food away from a crowded feeder.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Re-open carrying already acquired food only if observed feeder competition justifies it.
- Proposals:
  - a. **Decision** — Should a dinosaur carry a piece of its own food away from the feeder? Today: F2.4 supports eating at food sources and §3.5 excludes stealing and fetch. Options: Keep feeding in place or attach one food stack with a 20-tick pickup delay on release. Recommendation: Keep feeding in place for Beta. Add a single visible mouth item only if crowding at feeders needs it. Package: F2.4.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

### B77. Saddling, boarding, seats and safe dismount

- Rows: 347, 348, 350, 352–359 (11 rows).
- What it is: Ordinary boarding needs an empty used hand, no crouch and an empty mount, and consumes a repeat interaction within 20 ticks of courtship success. The chassis admits two players by count but ordinary boarding cannot fill an occupied mount. Dismounting uses smoothed observed pace for the former mount, rejecting displacement samples above 8 blocks. Only the first seat steers. incapacitation ejects passengers and the ordinary controlling-player timeout is unreachable. Sources: `RidingInteractionHandler.java:15`, `FaunaBase.java:5037`, `FaunaBase.java:4946`, `FaunaBase.java:4969`, `FaunaBase.java:2488`, `FaunaBase.java:3010`.
- In the paper today: L1 · verdict row: Server authority.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred.
- Verdict on merit: **Theirs better**. An explicit controlling seat, safe exit and owner checks make a mount usable on a multiplayer park path.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep ground mounting later and give only the authorized player control.
- Proposals:
  - a. **Later** — D487 riding. Use L1's seat locator. Define one controlling seat, verify permission on the server and test dismount on a moving mount.
  - b. **Needs art** — Second passenger locator and fitted passenger pose, if a two-seat species is approved. The art list has no second-seat rig.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B78. Wild boarding and bucking

- Rows: 349, 447, 537, 557, 575 (5 rows).
- What it is: Wild boarding requires a courtship offer and rejects an animal that is fighting or asleep. Wild-mount QTE overlays show a strain-dependent jiggle of .75 + 2.25 × strain and an assist option, and captive escape uses its own directional overlay. A separate airborne bucking request exists for a rodeo, with most species deleting it. The animal bucks on the ground or in flight, and Nightmare substitutes its own bucking clip. Sources: `FaunaBase.java:3344`, `BuckingQteSkin.java:80`, `BreakFreeQteSkin.java:15`, `animation_bindings/templates/dragon.json:rig.drive.air.flight.clips.air_bucking`, `animation_bindings/monstrous_nightmare.json:clips`.
- In the paper today: 3.5 Not taken: Request ladder, bucking minigame, bond levels.
- What Nublar has for the same job: Planned in F2.6. D286/D495 award trust for specified keeper actions. P13/design D6 explain a response on the world-anchored hover box.
- Verdict on merit: **Nublar better**. Repeated mounted challenges would make earning a side-system mount compete with hatching and raising dinosaurs.
- Ruling in the way: The decision paper §3.5 excludes the request ladder, bucking and bond levels from keeper trust. Keep familiar keeper actions as the taming loop.
- Proposals:
  - a. **Not for Nublar** — Leave out boarding an untamed animal, the bucking test and its ground and aerial stances.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B79. Mounted storage and inventory access

- Rows: 351, 372 (2 rows).
- What it is: At bond level 5 a separate chest fits in slot one and unlocks mount storage. G opens mounted inventory except during the taming QTE, and the server checks the sender rides the animal. Sources: `SaddleInteractionHandler.java:16`, `ClientForgeEvents.java:65`, `OpenDragonGUIMessage.java:23`.
- In the paper today: verdict row: Server authority.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. L1 has no pannier capacity or inventory-access rule. D487 leaves the riding design for later.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Shared equipment could help a park keeper carry supplies but makes unauthorized access consequential.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Decide storage alongside the first saddle with server ownership checks.
- Proposals:
  - a. **Decision** — Should a mounted park dinosaur carry keeper supplies? Today: D487 names the mounts and has no inventory rule. Options: Fit a separate store, expose existing equipment only, or leave all supplies on the keeper. Recommendation: Keep storage on the keeper initially. Add panniers only with an owner-only access rule and a clear carrying job. Package: D487 riding.
  - b. **Needs art** — Saddle chest or pannier attachment for the selected mount, if storage is approved. The art list has no mount chest fit.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B80. Shoulder perching

- Rows: 360–364, 415, 571 (7 rows).
- What it is: Only a beckoned, dry, grounded owned Terror can shoulder-board an eligible player within 3 + pet width with no passenger, and Hobgobbler disables it. Shoulder support is cached at .75 owner height, lateral offset half the widths’ sum and yaw aligned to the owner. The first perched passenger is backed up every 100 ticks, and login restores it near the owner only if its UUID is absent and logout clears the backup. The perch is hidden in first person and suppresses locomotion. Hobgobbler's matching stance is unused. Sources: `PerchInteractionHandler.java:10`, `TerribleTerrorEntity.java:24`, `ShoulderFooting.java:27`, `FaunaBase.java:1347`, `PerchMemory.java:18`, `PerchMemory.java:42`, `animation_bindings/terrible_terror.json:rig.drive.ground`, `HobgobblerEntity.java:24`.
- In the paper today: 3.5 Not taken: shoulder perching.
- What Nublar has for the same job: Nothing specified for this job. No planned small dinosaur perches on the keeper in F2.6.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A hatchling shoulder perch would be attractive but removes it from paddock care and complicates saving the passenger.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep hatchlings in the enclosure so their care and growth stay observable.
- Proposals:
  - a. **Not for Nublar** — Use hatchling following and proximity. Omit a saved shoulder passenger and first-person visibility exception. A juvenile shoulder-perch pose is absent from the art list and would be needed only if the lead reopens perching.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B81. Settling a body on safe support

- Rows: 365 (1 row).
- What it is: A settling helper centres a body on a clear collision top within 1.5 blocks vertically and horizontally. Settling is a placement operation with clearance and support checks, independent of the ride controls. Sources: `FaunaBase.java:1256`.
- In the paper today: nothing.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes. F2.5 part A, backlog line 5124, ends its stuck ladder by snapping to a clear spot even near players. D381 supplies collision-top support.
- Verdict on merit: **Theirs better**. A safe centre on a slab matters for displaced hatchlings as well as for later dismounts.
- Ruling in the way: none. Keep the recovery snap contingent on a still-clear destination.
- Proposals:
  - a. **Already in the plan** — F2.5 part A already requires safe placement as the final stuck-ladder step (backlog line 5124). D381 provides actual block support.
  - b. **Improve** — For that snap, check the full movement box and centre support on the same tick, and if either fails, keep the old position and retry within the existing quota. Package: F2.5. At 100 animals: One bounded fit check per admitted snap, up to 100 only if every member reaches the final rung together.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

### B82. On-foot animal touch and response

- Rows: 366, 381–385, 512–514 (9 rows).
- What it is: Holding use for 10 ticks begins touch, and releasing stops, while a short tap can replay ordinary interaction. Confirmed touch rotates the local view toward head or eye at rate 8/s. Accepted touch may play a pet sound and four hearts spread .6 blocks, at most once in 100 ticks. Target predicates, reach, stroke, brush and first-person presentation distinguish touch, acceptance and refusal. Sources: `HandHold.java:126`, `HoldMessage.java:28`, `MouseHandlerMixin.java:58`, `HandHold.java:211`, `animation_bindings/templates/dragon.json:events.body.touch.accept`, `animation_bindings/templates/dragon.json:events.body.touch.decline`.
- In the paper today: P13 · design D6 · verdict row: Readable behaviour.
- What Nublar has for the same job: Planned in F2.6. D286/D495 award trust for specified keeper actions. P13/design D6 explain a response on the world-anchored hover box.
- Verdict on merit: **Nublar better**. A keeper can already see refusal and warning feedback, and can keep looking for a safe escape route while interacting.
- Ruling in the way: none. Preserve the keeper’s view and the existing food and ownership interactions.
- Proposals:
  - a. **Already in the plan** — F2.6 specifies a visible warning before escalation. P13/design D6 explain the current response. These carry the warning job without requiring a new touch minigame.
  - b. **Decision** — Should a keeper have to hold use to stroke an animal? Today: F2.6 grants trust for named acts and P13 gives a reason line. There is no ten-tick touch gesture. Options: Use a tap or require ten ticks in reach without forced camera rotation. Recommendation: Keep the tap for routine care. Trial hold-to-brush only for a distinct grooming interaction. Package: F2.6.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B83. Mounted controls and binding-aware instructions

- Rows: 367–371, 373, 374, 386 (8 rows).
- What it is: Host-bound controls read current Minecraft mappings and context, consume relevant clicks and allow mouse sensitivity .1–10 with default 1. Ground jump charges a saddled controlled launch, while in 3D jump requests boost and sneak folds wings or sinks underwater. Ground dismount uses one R press while airborne needs a second within 10 ticks, and ordinary sneak dismount is suppressed and the hint uses the current binding. Primary attack and grip use separate controls. the manual resolves actual bindings on four pages. Sources: `RideKeys.java:33`, `KeyContext.java:11`, `FaunaBase.java:5069`, `RideClientEvents.java:230`, `RideClientEvents.java:212`, `MountMessageMixin.java:24`, `RiderManual.java:92`, `RiderManualSpread.java:40`.
- In the paper today: L1 (ground riding).
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred.
- Verdict on merit: **Theirs better**. A keeper needs discoverable controls and a dependable dismount more than a second suite of combat bindings.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep the controls scoped to the three ground mounts.
- Proposals:
  - a. **Later** — D487 riding. Show the mapped steer, sprint and dismount inputs. Test one-press ground dismount with remapped keys and suppress flight-only controls.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B84. Free look while mounted

- Rows: 375 (1 row).
- What it is: Held right mouse frees the view from steering, constrains pitch to ±89° and releases the requested lock when let go. Looking at an exhibit can leave the animal's steering demand alone. Sources: `MouseHandlerMixin.java:65`, `RideCamera.java:40`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. The seat camera is planned but free-look controls are unspecified.
- Verdict on merit: **Theirs better**. A keeper should be able to inspect a paddock on either side of a moving mount.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Include free look when the first ground mount can be steered and observed independently.
- Proposals:
  - a. **Later** — D487 riding. Hold one mapped free-look input to decouple camera and steering. Restore the prior heading on release without snapping the animal.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B85. Target lock, reticle and aim validation

- Rows: 376–380, 413, 445, 446 (8 rows).
- What it is: Z arms or disarms acquisition, selecting the closest aim-axis living target inside 30° and 64 blocks with no block raycast. The server requires the controlling rider, tame mount, bond 6 and range ≤96 to publish a target ID and urge the mount. An accepted target eases the camera to its midpoint over .25 s and levels roll. The server clears invalid targets. a reticle and projected brackets show the accepted aim. Sources: `RideCamera.java:176`, `ClientForgeEvents.java:75`, `LockComponent.java:51`, `fauna/mind.json:social.lock_level`, `RideCamera.java:99`, `RideCamera.java:215`, `RiderHud.java:105`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. No mounted attack lock or reticle is specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Free look lets a keeper inspect a paddock from a mount. A combat lock makes a peaceful ride feel like aiming a weapon.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep a camera-only free look with first riding tests and omit aim assistance.
- Proposals:
  - a. **Not for Nublar** — Keep target selection and per-tick aim packets out of terrestrial park riding. A keeper inspecting an exhibit does not need a combat lock.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B86. Development flight readout

- Rows: 387 (1 row).
- What it is: Development F4 shows flight/transition instrumentation and F6 shows roost lines. The diagnostic view exposes current transitions to a developer during flight. Sources: `FlightDebugHUD.java:22`, `KeyBindings.java:49`.
- In the paper today: nothing.
- What Nublar has for the same job: Built in DebugStick for inspecting an animal. F2.1 and I4 plan additional selected-animal readings. The normal player sees plain reasons under P13/design D6. The stick inspects server behaviour. It has no flight or transition readout.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Seeing why takeoff was refused is useful when a flyer stays grounded in an otherwise adequate aviary.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Bring flight diagnostics in with the bird and its actual state machine.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Show the selected animal's medium, transition and latest failed precondition once per state change.
- Cost and risk: One selected inspection or aggregate counters for 100 animals. Keep buffers capped and transient on the client, and require debug permission before exposing server readings.

### B87. Stance cycling and command wheel

- Rows: 388, 389 (2 rows).
- What it is: Sneak-use with the main hand while dismounted sends one stance-cycle request per press when aimed at an eligible owned animal or its part. Unused on the ordinary stance-cycle input, the separate command screen sends an explicit stance or changes its modifier and can close on mouse release. Sources: `CommandWheelInputHandler.java:25`, `CommandWheelScreen.java:218`, `CommandWheelScreen.java:243`.
- In the paper today: P17 · design D11 · 3.5 Not taken: Graded obedience.
- What Nublar has for the same job: Planned in F2.6. D286/D495 award trust for specified keeper actions. P13/design D6 explain a response on the world-anchored hover box. P17/design D11 arms give/release with empty-hand sneak-use. Plain use switches the choice, and a second sneak-use within 100 ticks confirms. F2.6 keeps order state visible.
- Verdict on merit: **Nublar better**. Conflicting sneak-use commands can make a keeper transfer or release an animal by mistake.
- Ruling in the way: none. Keep the transfer confirmation gesture unambiguous.
- Proposals:
  - a. **Not for Nublar** — Keep the ownership screen and decided orders. The unused stance wheel would duplicate the same input.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B88. Flight charging whistle

- Rows: 390, 391 (2 rows).
- What it is: Charging in flight above .8 throttle for 20 ticks starts the Night Fury’s whistle, without a requirement to descend. After the startup counter reaches 60 the whistle loops with pitch rising by .01 to a maximum of 1.8 and ends when the charge condition ceases. Sources: `DragonSoundClientHelper.java:10`, `DragonSoundClientHelper.java:35`.
- In the paper today: 3.5 Not taken: breath weapons (charged attack context only).
- What Nublar has for the same job: Nothing specified for this job. R02e has no mounted charge weapon or speed whistle.
- Verdict on merit: **No dinosaur use**. A charge-weapon whistle has no counterpart on a keeper's three ground mounts or an unridden fishing pterosaur.
- Ruling in the way: none. A speed-triggered weapon whistle has no job on a terrestrial mount.
- Proposals:
  - a. **Not for Nublar** — Use species flight calls for an aviary. Omit a looping weapon-ready tone.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

### B89. Seat camera, perspective and wall clearance

- Rows: 392–399, 416 (9 rows).
- What it is: Mounting saves pre-ride perspective, defaults to rear third person, optionally starts first person or remembers the previous ride preference in process memory, and restores the old view on dismount. Rear distance defaults to 8 blocks adjustable 4–100, scaled by weight 1/1/1/1.5/2 for a 12-block heavy view. Lean shifts the pivot and applies another final positional offset after the wall test, potentially entering solid terrain. First and front views use the seat pivot. all view history is local and the shipped double lean can move the camera through a wall. Sources: `RideClientEvents.java:589`, `ModClientConfig.java:108`, `CameraPositionMixin.java:194`, `fauna/physics.json:weight_classes`, `CameraPositionMixin.java:159`, `RideClientEvents.java:529`, `DragonConfigScreen.java:282`.
- In the paper today: L1 · verdict row: Camera.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred.
- Verdict on merit: **Theirs better**. A wall-safe, reversible view is essential on a large animal inside a narrow park gate.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep the camera work with the first seat so a wall test can use the final pivot.
- Proposals:
  - a. **Later** — D487 riding. L1 carries restoration and zoom. Test the final leaned position once, including first person, front view and the 4–100 zoom range.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B90. Mounted follow springs and comfort

- Rows: 400–406 (7 rows).
- What it is: Ordinary lean blends .03 per update, capping side/vertical/forward offset at 1/.8/1 block and tilt at ±12° from roll, pitch and turn rate. Full-orientation camera uses a stable quaternion for barrel-roll flight or climbing independently of the ordinary roll toggle. View changes ease .5 seconds per 90° (adjustable .1–3), minimum .15 s and skip front view. Pitch, lateral roll and loose follow have separate gains, and the optional compatibility path temporarily releases competing camera control. Sources: `CameraLeanData.java:25`, `CameraPositionMixin.java:57`, `FaunaCameraState.java:48`, `ViewSwing.java:31`, `ModClientConfig.java:126`, `ForeignCameras.java:34`, `ForeignCameras.java:132`.
- In the paper today: L1 · verdict row: Camera.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. L1 and the Camera verdict explicitly carry comfort switches. The choice of loose-follow and spring gains remains open.
- Verdict on merit: **Theirs better**. Comfort switches let a player ride a swaying Brachiosaurus without inheriting every movement of its body.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep an immediate stable-camera setting in the first riding package.
- Proposals:
  - a. **Later** — D487 riding. L1 carries comfort controls. Compare 0.5-second view easing per 90° against a zero-motion option.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B91. Mounted field of view

- Rows: 407, 408 (2 rows).
- What it is: First-person FOV can offset by −50° to +50°, initially zero. Above .8 throttle a 3D mount eases FOV outward by up to 20% times strength 0–10, normalized by forward/dive cap and clamped to 10°–135°. Sources: `ModClientConfig.java:75`, `RideClientEvents.java:529`.
- In the paper today: L1 (comfort switches only).
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. L1 names camera comfort but has no speed-effect rule.
- Verdict on merit: **Theirs better**. A mild optional speed cue can communicate gallop, while aircraft buffet on a ground animal obscures the paddock.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep motion effects optional and attached only to a relevant mounted gait.
- Proposals:
  - a. **Later** — D487 riding. Compare zero FOV kick against a small optional gallop cue. Leave the first-person offset under player control.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B92. Aerial buffet and camera rattle

- Rows: 409, 410 (2 rows).
- What it is: Air buffet builds across .9–1.85 reference speed and dive 15–60°, at 2.3/3.7 Hz with pitch/yaw/roll amplitudes 1.1/.6/1.4°, rise/fall .25/.5 s. An independent high-frequency rattle adds 11/17.3 Hz vibration with amplitudes .35/.25/.4° and a 0–3 strength control. Sources: `TurbulenceShake.java:19`, `TurbulenceShake.java:46`, `TurbulenceShake.java:69`, `ModClientConfig.java:171`.
- In the paper today: L1 (comfort only).
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. D487 includes no ridden flyer and L1 carries comfort switches.
- Verdict on merit: **No dinosaur use**. Ground mounts have gait movement, but none has a flight buffet driven by dive speed.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep comfort settings without importing high-frequency aircraft vibration.
- Proposals:
  - a. **Not for Nublar** — Exclude the 11/17.3 Hz rattle and speed-dependent dive buffet from the three ground mounts.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B93. Rider speed-line overlay

- Rows: 411, 412 (2 rows).
- What it is: World-space speed lines grow across .7–1.7 speed, rise/fall .3/.6 s, up to 70/s and 120 live for 1.5–1.9 s. Speed lines spawn .5–1.1 seconds of travel ahead and 1.4–7 blocks off axis, with half-width .025, alpha .32 and length clamp(.12 × speed/second,1.5,10) × .7–1.3. Sources: `SpeedLines.java:23`, `SpeedLines.java:59`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. L1 has no speed-line overlay rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Screen streaks could suggest speed, but a galloping keeper needs to see gates and animals near the path.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep the first riding camera clear because the three approved mounts stay on land.
- Proposals:
  - a. **Not for Nublar** — Leave world-space speed streaks out of ground riding.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B94. On-foot roar shake

- Rows: 414 (1 row).
- What it is: A synced roar within 16 blocks adds random yaw/pitch scaled by distance and class (.05/.1/.5/1/1.5), replacing the previous shake for two unpaused seconds. The effect decays with distance and ends within two seconds. Sources: `SoundClientHelper.java:104`, `CameraShakeUtil.java:15`.
- In the paper today: verdict row: Does a nearby roar shake the camera of a player on foot?
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. D324/D395/D489 distinguish roar shake from grounded footstep shake and give the player an off switch.
- Verdict on merit: **Same**. A local shake conveys size while the off switch lets a motion-sensitive keeper observe the same animal.
- Ruling in the way: none. Preserve both distance falloff and the player’s motion switch.
- Proposals:
  - a. **Already in the plan** — D324/D395/D489 already cover distance, grounded footstep eligibility and the player switch.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B95. Live rider pose authoring

- Rows: 417, 438 (2 rows).
- What it is: The non-pausing pose editor orbits at 3 blocks, yaw +90°, pitch 15°, zoom .8–16 and drag .5°/pixel up to ±89°, restoring perspective on close. The mounted /riderpose editor changes channels and springs live and only persists the profile on explicit save. Sources: `PoseView.java:17`, `RiderPoseScreen.java:369`, `RiderPoseCommand.java:31`, `RiderPoser.java:44`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.3 has an animation studio for eligible new clips. D487 has no tool for fitting the player to a mount.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A seat-fitting preview makes it easier to keep the keeper's hands and legs on three very different mounts.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Build the editor only if fitting the first mount actually needs repeated in-world iteration.
- Proposals:
  - a. **Later** — D487 riding. Carry the three-block orbit and live seat and spring controls as a fitting aid for the three seats.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B96. Animal portraits and inventory previews

- Rows: 418, 419 (2 rows).
- What it is: The field book renders an offscreen animal portrait then restores the previous projection. The inventory animal preview turns toward the mouse and restores the animal’s rotations after drawing. Sources: `DragonPortrait.java:70`, `DragonPortrait.java:229`, `DragonInventoryScreen.java:45`.
- In the paper today: B1 · B2 · design D9 · L5.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. The guide and roster are planned. Their portrait-render and cache method is open.
- Verdict on merit: **Theirs better**. A portrait helps identify an individual if opening the roster avoids rendering the whole park again.
- Ruling in the way: none. Price the selected preview before putting live portraits on every roster row.
- Proposals:
  - a. **Later** — Tablet. Cache one off-screen portrait for the selected animal. Render the interactive inventory preview only while its page is open.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B97. Passenger pose, head limits and handholds

- Rows: 420–425, 434–437 (10 rows).
- What it is: Per-species pose files map seats and bareback overrides to model bones with per-species xyz and rest angles, and nine files serve seven normally rideable species. Mounting blends in over 12 ticks in all nine profiles, with .25 head-follow and 1.5-tick load smoothing versus defaults 10/0/1.5. Named hand holds target species bones, and Nightmare uses head0 at mirrored (.4,.5,.7) offsets and weight 1. A spare non-rideable Stinger profile is unused. clothing inherits the torso pose and first-person hands have a separate grip. Sources: `RiderPoseLoader.java:23`, `RiderPoseProfile.java:30`, `RiderAnimator.java:104`, `rider_poses/nightfury.json:springs`, `rider_poses/monstrous_nightmare.json:hold`, `RiderPoseProfile.java:146`, `SpeedStingerEntity.java:35`, `DragonType.java:47`.
- In the paper today: L1.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred.
- Verdict on merit: **Theirs better**. A species-specific saddle locator and handholds keep the same keeper seated correctly on tall and low-backed mounts.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Leave these fits for the three named animals to avoid clips and locators for the entire roster.
- Proposals:
  - a. **Later** — D487 riding. L1 carries the four clip references. Try a 12-tick mount blend and ±85° head limit on each seat.
  - b. **Needs art** — Fitted keeper riding idle and left/right lean poses for the three D487 saddles, distinct from the species locomotion clips.
- Cost and risk: Only visible occupied seats need bone transforms, even in a 100-animal paddock. Cache rest fits locally. Synchronize seat identity only, and never let a rendered player transform steer the mount.

### B98. Passenger inertial response

- Rows: 426–433 (8 rows).
- What it is: Load projects gravity (.08 block/tick² per g) and acceleration into seat axes, filters offset .25 tick and averages bob over 20 ticks. The surge spring responds to forward acceleration ×−16 at 1.4 Hz, damping .45 and limit 18. The bank spring follows sideways gravity ×35 at 1.2 Hz, damping .8 and limit 35. Forward, sideways and vertical load, tuck, bank and grip use separate damped springs reset on stale frame samples. Sources: `RiderLoad.java:40`, `RiderTuning.java:4`, `rider_poses/nightfury.json:springs`.
- In the paper today: L1 (lean reference only).
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. L1 includes lean clips, not an inertial rider solve.
- Verdict on merit: **Theirs better**. Small passenger sway makes a heavy mount's stop visible without requiring a clip for each turn speed.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Evaluate the effect with a fitted saddle before adding six continuous springs.
- Proposals:
  - a. **Later** — D487 riding. Try fore/aft and side sway first using the 0.08 gravity reference. Add heave only if the rider loses seat contact.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B99. Mounted health, hunger, stamina and attack HUD

- Rows: 439–444 (6 rows).
- What it is: Riding replaces hearts, armour, food, mount health, XP/level and jump display with post-hotbar mount information. Mount health uses 10 points/icon, half icons, 10 per row, status hearts, 10-tick damage/heal feedback and motion at ≤20%. Stamina displays current/maximum, changes appearance at 50% and pulses at ≤20%. The replacement HUD also displays hunger, attack phase, ability charges and cooldown. Sources: `RiderHud.java:39`, `RideClientEvents.java:365`, `RiderHud.java:64`, `RiderHud.java:118`, `RiderHud.java:269`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. F2.4 has dinosaur needs. The mounted HUD is unspecified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A keeper needs mount stamina and health on a long journey, but six persistent bars hide the park behind the interface.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Design this for the first ride so the HUD can be tested while steering.
- Proposals:
  - a. **Later** — D487 riding. Show health and stamina when changed. Compare ten-point icons against the normal HUD before taking hunger or attack slots.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B100. Movable HUD layout and timed messages

- Rows: 448, 450 (2 rows).
- What it is: The HUD layout editor repositions the strip, pinned rows and rider displays, and settings support toggles, sliders, resets and saved values. A timed styled book strip displays messages and offers a layout preview. Sources: `HudPlacesScreen.java:82`, `ConfigList.java:90`, `BookStrip.java:52`, `StripText.java:34`.
- In the paper today: 3.5 Not taken: Movable screen anchors for the hover box.
- What Nublar has for the same job: Planned in F2.6. D286/D495 award trust for specified keeper actions. P13/design D6 explain a response on the world-anchored hover box. The hover box stays anchored in the world. The paper allows later vehicle HUD reconsideration.
- Verdict on merit: **Nublar better**. An animal's condition belongs beside the animal. Movable screen panels suit only a persistent vehicle display.
- Ruling in the way: The decision paper §3.5 keeps the hover box anchored in the world. Keep the world anchor for on-foot care and defer HUD positioning to vehicles.
- Proposals:
  - a. **Later** — D487 riding. Consider one movable mounted strip with a reset-to-default action. Keep the world hover box fixed.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B101. Compass pins and tracking range

- Rows: 449 (1 row).
- What it is: Pinned targets appear on a compass row with distance and up to six entries on the wire. The message accepts six entries with distances. Sources: `PinnedHud.java:56`, `PinnedPlacesMessage.java:138`.
- In the paper today: L4.
- What Nublar has for the same job: Planned in the tracking-beacon backlog. L4 retains a compass row with distance for the player’s pins. Six is the studied message limit, not a decided Nublar limit.
- Verdict on merit: **Same**. Pins make it practical to find a tagged animal without exposing every animal in the world.
- Ruling in the way: none. Keep the pin list private to the keeper who selected the animals.
- Proposals:
  - a. **Later** — Tracking beacon. Use L4's six-entry reference and show distance only for authorized pins.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B102. Renaming an individual from its record

- Rows: 451 (1 row).
- What it is: The individual animal page accepts a typed name with Enter, cancels on Escape and removes the last character on Backspace. The page edits the selected individual's name with confirm, cancel and character deletion. Sources: `DragonPageSpread.java:848`.
- In the paper today: B2 (roster only).
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. The park roster is approved, with no tablet rename operation specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Changing a name from the roster is convenient but could let a keeper rename someone else's animal remotely.
- Ruling in the way: none. Check ownership at confirmation before offering any remote edit.
- Proposals:
  - a. **Later** — Tablet. For one selected individual, require an explicit confirm and server ownership if remote renaming is added.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B103. Data-driven field guide reader

- Rows: 452 (1 row).
- What it is: The host book item opens a screen that routes mouse, text and key input to the active spread. The book sends keyboard and pointer input to its active spread instead of handling every species page independently. Sources: `BookOfDragonsClientHelper.java:8`, `BookOfDragonsScreen.java:216`.
- In the paper today: B1 · B2 · L5 · design D9 · 3.5 Not taken: Relationship history page for an owned animal.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds.
- Verdict on merit: **Nublar better**. Observation unlocks and a park roster serve many species, while numeric relationship histories distract from visible husbandry.
- Ruling in the way: none. Use the approved observation criteria wherever a species page is displayed.
- Proposals:
  - a. **Later** — Tablet. Use B1/design D9 and L5 for observed species facts, plus B2 for the separate park roster. Keep one selected page active.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B104. Authoring field-guide page layouts

- Rows: 453 (1 row).
- What it is: A gated page editor can drag, resize and scale page slots with a .9 lower scale on text. The tool edits page slots separately from the player's movable HUD anchors. Sources: `BookLayoutEditor.java:164`, `BookLayoutEditor.java:196`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. There is no planned page-layout editor.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A guide can use a fixed page template across species until designers need enough exceptions to justify an editor.
- Ruling in the way: none. Use one tablet template until named species require different layouts.
- Proposals:
  - a. **Not for Nublar** — Use reusable tablet page layouts. A live page-slot editor does not help a keeper identify an animal.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B105. Keeper's free-text species notes

- Rows: 454, 455 (2 rows).
- What it is: The notes page accepts editable free text across pages with a configured maximum bounded to 1–100. Species pages route typing into notes for the selected species. Sources: `NotesPad.java:29`, `NotesPad.java:78`, `SpeciesPagesSpread.java:271`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. Observation unlocks fixed facts. The tablet has no editable field notes rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A keeper might want to record a particular herd's behaviour without changing the official species facts.
- Ruling in the way: none. Keep any player-written note private and separate from an earned observation.
- Proposals:
  - a. **Decision** — Should the tablet include written keeper notes? Today: B1/design D9 unlock observations and B2 lists park animals. Options: Use facts only, one private note per observed species, or a multi-page notebook. Recommendation: Offer one private note per observed species only if the tablet has room. Cap it at 512 characters and keep it off shared animal records. Package: Tablet.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B106. Individual relationship history page

- Rows: 456 (1 row).
- What it is: The animal relationship page scrolls three lines per wheel step and distinguishes immediate readings from learned relations. The page separates currently observed readings from learned relationships. Sources: `DragonRelationsSpread.java:215`, `DragonRelationsSpread.java:390`.
- In the paper today: B2 · 3.5 Not taken: Relationship history page for an owned animal · design D6.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. §3.5 defers individual history and keeps exact values on the Debug Stick.
- Verdict on merit: **Nublar better**. Short condition and relationship descriptions help a keeper act without displaying every hidden affinity value.
- Ruling in the way: none. Keep exact affinities on the Debug Stick as the paper specifies.
- Proposals:
  - a. **Later** — Tablet. Use B2 and the §3.5 deferral. Show one current relationship description if the roster needs it and keep exact history off the player page.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B107. Previewing alternate species appearances

- Rows: 457 (1 row).
- What it is: A client can select an available alternate appearance for one species or all supported species together. The switch can affect one species or all supported species on the local client. Sources: `DragonStylesScreen.java:53`, `DragonStylesScreen.java:88`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. F2.2 uses individual genetic appearance. The guide unlocks facts through observation.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Comparing observed markings in a guide helps a breeder, but overriding every live animal would hide the result of gene edits.
- Ruling in the way: none. Preserve genetic appearance in the live paddock while previewing observed variants.
- Proposals:
  - a. **Later** — Tablet. Allow a comparison of two observed looks on a guide portrait only. Leave live animal skins tied to their genomes.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B108. Rig formats, conversion and retained sockets

- Rows: 458–461, 463 (5 rows).
- What it is: The compiled rig format represents indexed bones, helpers, sockets and embedded clip sources separately from drawable geometry. A fallback converter reads Bedrock bones, pivots, parents, cubes, box/per-face UVs and animation JSON, caching conversion hits and misses. A source rig can remove bones, collapse hierarchy and preserve helper or socket transforms for attachments. The runtime separates drawable mesh/material data from indexed bones and embedded animation sources. Sources: `RigFile.java:19`, `CompiledFiles.java:18`, `BedrockConverter.java:32`, `BedrockFiles.java:36`, `RigCompiler.java:23`, `RigSource.java:6`.
- In the paper today: 3.5 Not taken: Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- What Nublar has for the same job: Built in DinoAnimationAvailability for clip availability. F2.3 uses species clips, D335 times contact to the clip and D336 removes stationary keys. F2.2/F2.3 use the existing dinosaur rigs and GeckoLib assets. They do not require a second compiled rig format.
- Verdict on merit: **Nublar better**. Preserving existing muzzle and seat locators is useful on every species without making artists maintain two rigs.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep one editable asset route and validate its attachments at conversion time.
- Proposals:
  - a. **Improve** — Compare each declared attachment's transform before and after hierarchy collapse, failing the asset check if any required socket is lost. Package: F2.3 asset import. At 100 animals: One comparison per socket during conversion. Zero runtime cost for 100 dinosaurs.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B109. Standalone compiler and rig inspector

- Rows: 462 (1 row).
- What it is: Standalone tooling can inspect, convert and compile species sources, producing warnings and totals independently of gameplay. The tooling reports conversion failures and totals without spawning an animal. Sources: `EngineMain.java:63`, `FaunaCompiler.java:15`.
- In the paper today: 3.5 Not taken: Own animation runtime.
- What Nublar has for the same job: Built in DinoAnimationAvailability for clip availability. F2.3 uses species clips, D335 times contact to the clip and D336 removes stationary keys. F2.3 has an offline clip quality and speed-sweep check (backlog F2.3, clip quality checks).
- Verdict on merit: **Nublar better**. An offline validation report helps artists without forcing every dinosaur asset through a second binary format.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep checks on the project's editable model and clip sources.
- Proposals:
  - a. **Already in the plan** — F2.3 clip quality checks and D336 already cover offline validation of the supported assets.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B110. Species animation bindings and inheritance

- Rows: 464–469 (6 rows).
- What it is: Species binding data reassigns named animation states to clips, with a host-default fallback and reloadable cache. Bindings can inherit at most eight distinct ancestor templates. Clip aliases map a common request to species-specific names. Containers merge, null removes a binding, parameter substitution preserves types and swim presets derive bone roles from a rig. Sources: `AnimationBindingLoader.java:48`, `AnimationBindingTable.java:11`, `BindingSource.java:26`, `BindingSource.java:357`, `animation_bindings/monstrous_nightmare.json:clips`, `BindingSource.java:270`, `BindingSource.java:406`.
- In the paper today: verdict row: Can a pack rebind animation states to clips? · verdict row: Data.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools. F2.0 rejects a missing or cross-species clip. F2.3 already permits fixing a mismatched bone-channel name. A species action alias at runtime is a different rule.
- Verdict on merit: **Theirs better**. A species alias can reuse a fitting clip without copying the asset or hard-coding its file name in every caller.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Retain GeckoLib. Re-open a narrow alias layer if artists repeatedly need a second name for an existing clip.
- Proposals:
  - a. **Decision** — May a species map a named action to another existing clip? Today: F2.3 has data-driven idle pools and code chooses other clips. Options: Keep code selection, permit direct aliases only, or adopt inherited controller templates. Recommendation: Permit one validated alias per action with no recursive template language, so species can reuse existing clips. Package: F2.3.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B111. Rig and binding validation

- Rows: 470, 471, 771, 772 (4 rows).
- What it is: Validation checks states, layers, clips, expressions and rig names, but a missing compiled inventory can provisionally accept a clip name. Dead in the inspected game path: a separate schema audit checks wildcard field paths and signal types. A rig checker reports unresolved referenced bones and invalidates its list when assets reload. The optional model comparison checks converted coordinates. the stand-alone schema auditor has no verified game caller. Sources: `BindingValidator.java:22`, `BindingReport.java:6`, `BindingCheck.java:13`, `BindingSchema.java:12`, `RigReport.java:27`, `RigReport.java:74`, `ModelCheck.java:20`.
- In the paper today: verdict row: Can a pack rebind animation states to clips?
- What Nublar has for the same job: Built in DinoAnimationAvailability for clip availability. F2.3 uses species clips, D335 times contact to the clip and D336 removes stationary keys. F2.3 backlog lines 4107 and 4137–4138 reject empty, copied or cross-species placeholders and log a missing bone or clip once with its expected path.
- Verdict on merit: **Theirs better**. A missing jaw or invalid name is cheaper to diagnose on reload than during an attack in a full paddock.
- Ruling in the way: none. Keep validating the playable asset itself when a declaration names a clip.
- Proposals:
  - a. **Already in the plan** — F2.3 already distinguishes usable assets from placeholders and reports a missing clip or bone once per species (backlog lines 4107, 4137–4138).
  - b. **Improve** — Extend the asset audit to reject a misspelled state/signal name once per asset generation, and clear the report when a corrected pack reloads. Package: F2.3. At 100 animals: One validation pass per changed rig and zero per-animal checks.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B112. Clip sampling, keyframes and return to rest

- Rows: 472–477 (6 rows).
- What it is: Rotation, translation and scale each have three channels, and a scalar can fill all axes and a key can contain an expression and easing arguments. Clip import converts seconds at 20 ticks/s and degrees to radians with X/Y rotation signs reversed. Sampling binary-searches the key interval and applies linear, held-step, Catmull–Rom or named eased interpolation. Split keys can differ by 0.001 seconds, missing duration comes from the longest track, and unclaimed channels return over ten ticks. Sources: `ClipReader.java:44`, `ClipSource.java:6`, `ClipReader.java:164`, `ClipReader.java:225`, `Channel.java:41`, `Easing.java:78`, `BoneMemory.java:8`, `FaunaAnimator.java:116`.
- In the paper today: 3.5 Not taken: Own animation runtime · verdict row: Animation.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools.
- Verdict on merit: **Nublar better**. Using the existing sampler preserves authored gait timing while leaving only the return to rest and conversion conventions to verify.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep the existing player and test observable timing at its boundaries.
- Proposals:
  - a. **Already in the plan** — F2.2/F2.3 retain authored clip timing in GeckoLib and D403 fades abandoned channels to rest. The ten-tick source constant is a comparison value.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B113. Masked animation layers and interruption

- Rows: 478–481, 487, 491, 492 (7 rows).
- What it is: The grip layer blends only grip limbs over 4 ticks, followed by a 10-tick overlay excluding locomotor bones, a 2-tick overriding attack and zero-transition blink. Named masks accept or exclude bone-name globs and test ownership through the parent chain. On interruption the displayed transform is captured and blended to incoming frame zero before that clock starts, including interruptions mid-blend. Additive offsets preserve underlying movement. one-shots can reserve their limb chains, and reaching and holding use separate grip weights. Sources: `animation_bindings/templates/dragon.json:layers`, `anim/mask/BoneMask.java:13`, `anim/clip/BoneMask.java:7`, `ClipPlayer.java:164`, `ClipPlayer.java:189`, `animation_bindings/templates/dragon.json:controllers.grip`.
- In the paper today: verdict row: Animation · C5 · 3.5 Not taken: Own animation runtime.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools.
- Verdict on merit: **Same**. A jaw strike can replace the visible head pose while the animal's body finishes its step.
- Ruling in the way: D403 requires code layers to add weighted deltas to the clip pose and forbids absolute code-layer angles. Keep authored ownership on the attack clip and fade the leg correction out while the strike owns it.
- Proposals:
  - a. **Already in the plan** — F2.3/D341/D403 assign weighted bone lists to overlays, multiply scales, add rotation offsets and blend an interruption from the displayed pose. C5 covers the mid-fade case.
  - b. **Improve** — Give an active authored strike first claim on its named limb for the clip duration, releasing the claim on interruption or normal exit. Package: F2.3. At 100 animals: One ownership bit per active chain. No extra pose pass for a 100-animal herd.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B114. Controller predicates, dwell and idle selection

- Rows: 482–486, 493 (6 rows).
- What it is: Each controller enters an initial state only under its activation predicate, using boolean, enum, scalar limit and negated conditions. Inclusive random state dwell and per-entry cooldown limit repetitive actions. An awake overlay waits 160–360 ticks, and Night Fury adds an earlier fidget after 1,200–3,000 quiet ticks that suppresses the overlay. Global and local edges can interrupt a state, and entries choose weighted clips with once, loop or hold playback. Sources: `ControllerMachine.java:28`, `AnimationPredicate.java:33`, `ControllerMachine.java:101`, `StateSpec.java:123`, `animation_bindings/templates/dragon.json:controllers.overlay`, `animation_bindings/nightfury.json:controllers.fidget`.
- In the paper today: verdict rows: Animation · Can a pack rebind animation states to clips? · C5.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools.
- Verdict on merit: **Same**. A bounded idle pool with different dwell times makes a resting herd look alive without one AI decision per fidget.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep species pools and existing controllers. A new state-machine interpreter would duplicate both.
- Proposals:
  - a. **Already in the plan** — F2.2/F2.3 already select idles by state and weight, allow interruptions and hold or finish authored clips. C5 covers interrupted blends.
  - b. **Improve** — Apply the existing species idle cooldown before drawing another long-interval flourish, and test one quiet animal over a 1,200-tick window. Package: F2.0/F2.3. At 100 animals: One existing idle timer per animal, no new scan for a group of 100.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B115. Synchronizing layer clocks and smoothing playback

- Rows: 488–490 (3 rows).
- What it is: One layer can suppress another, borrow its playback speed or resynchronize when a leader restarts. Playback speed follows its requested rate by .2 of the remaining difference. Default weights rise by .1 of error and fall by .05/tick, zeroing below .005, and wake overrides can snap within 5 ticks. Sources: `LayerDriver.java:82`, `LayerDriver.java:175`, `LayerDriver.java:124`, `LayerDriver.java:213`, `LayerDriver.java:237`.
- In the paper today: verdict row: Animation · C5.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools. The plan requires smooth fades. It does not specify a shared restart edge for sibling layers.
- Verdict on merit: **Theirs better**. A chest layer and foot layer restarting on different frames can make a clean gait appear to slip.
- Ruling in the way: none. A shared clock can be introduced without changing which actions or gaits win.
- Proposals:
  - a. **Already in the plan** — F2.3/D403 already requires a fade with each weighted layer, including suppression and recovery. Its duration remains open rather than inheriting the source’s .1/.05 rates.
  - b. **Improve** — Let dependent layers reuse one gait phase and restart edge per tick, easing requested playback speed by 0.2 of the error on each update. Package: F2.3. At 100 animals: One phase per visible animal and one scalar blend per dependent layer. No new server work.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B116. Molang expression evaluation

- Rows: 494–497 (4 rows).
- What it is: Molang evaluates assignments, returns, arithmetic, comparisons, booleans and ternaries with constant folding, but no structured loops, strings or indexed arrays. Division by zero substitutes divisor 1, invalid clip expressions report an error and use zero, and unknown functions or too few arguments fail resolution. Trig takes degrees for sine/cosine but returns radians for inverse trig. Unbound variables evaluate to zero and enum choices can act as boolean signals. Sources: `Molang.java:103`, `Molang.java:219`, `Molang.java:358`, `Functions.java:70`, `Functions.java:110`, `Functions.java:121`.
- In the paper today: 3.5 Not taken: Own animation runtime · verdict row: Data.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools. The plan has no separately implemented pack expression interpreter.
- Verdict on merit: **Nublar better**. A second expression language adds silent failure modes to species animation without adding a new animal behaviour.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep the supported asset runtime and report bad expressions through its tools.
- Proposals:
  - a. **Not for Nublar** — Do not implement a second expression interpreter or copy its mixed angle units for dinosaur clips.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B117. Timed sound and marker delivery

- Rows: 498, 499 (2 rows).
- What it is: Timed sound markers fire once per layer cycle after their time, but a long frame can skip the final marker when the end check runs first. Sampling a locomotion clip through the drive has no timed-sound callback. Sources: `ClipPlayer.java:253`, `ClipPlayer.java:286`, `ClipBlend.java:228`.
- In the paper today: C5 · verdict row: Animation.
- What Nublar has for the same job: Built in DinoAnimationAvailability for clip availability. F2.3 uses species clips, D335 times contact to the clip and D336 removes stationary keys. D335 ties hits to authored clips, while C5 tests long-frame sound delivery.
- Verdict on merit: **Same**. A bite needs exactly one contact and a footstep needs exactly one sound even if the client draws a long frame.
- Ruling in the way: none. Keep one marker per cycle and cover the skipped-frame boundary under C5.
- Proposals:
  - a. **Already in the plan** — C5 already covers the boundary sound marker and interrupted blend. I8 carries the reload-in-attack safety case.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B118. Gameplay event presentation and expiry

- Rows: 500–502 (3 rows).
- What it is: Named gameplay events independently request an available clip, voice, particles or wash at a named bone with entity fallback. An event schedule supports cooldown, repeat, linger and paired opening/closing edges with 6,000-tick expiry. Default event particles use count 6, spread .35 and rise .02, separate from timed clip markers. Sources: `EventRow.java:28`, `ExpressionPlayer.java:14`, `ExpressionSchedule.java:41`, `ExpressionSchedule.java:110`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 backlog lines 4402–4411 already place local effects at the affected body point from synced state/clip events. Shared repeat/linger lifetime is unspecified.
- Verdict on merit: **Theirs better**. One event at a known body point can give every viewer the same start and stop without streaming emitters.
- Ruling in the way: none. Use the same action edge for all observers and expire interrupted local effects.
- Proposals:
  - a. **Already in the plan** — F2.1 clip markers and F2.3/D339/D500 already let a single contact place a local sound or visual on the correct body part.
  - b. **Improve** — For each repeated effect use one start, one stop and a stale expiry, and cancel immediately on removal, and make a one-shot emit only once at its resolved socket. Package: F2.3. At 100 animals: At most one small timer per active effect, with zero work after removal or expiry.
- Cost and risk: One active timer per repeating effect. Discard at stop, expiry or unload. Clients instantiate admitted effects, with no emitter save and no way for a cosmetic event to apply server damage.

### B119. Attack animation phases and overrides

- Rows: 503–509, 572, 573, 741 (10 rows).
- What it is: Charge start holds the first charge pose on its last frame and suppresses the quiet overlay. Windup plays its anticipation pose once and keeps idle overlays out of the action. An attack controller holds the opening charge’s last frame, loops sustained charge, plays projectile breath or windup once, loops a stream and plays bite once, suppressing the quiet overlay. The held, released, sustained and recovery poses suppress conflicting idles. ignition and drooling are species overrides. Sources: `animation_bindings/templates/dragon.json:controllers.attack.states.charge1_hold`, `animation_bindings/templates/dragon.json:controllers.attack.states.windup_once`, `animation_bindings/templates/dragon.json:controllers.attack`, `AttackMotion.java:20`.
- In the paper today: verdict row: Animation · P12 · I8 · design D13.
- What Nublar has for the same job: Planned in F2.1/F2.3. D335 ties a hit to the striking bone and authored frame. D403 gives the server the game-relevant pose and part positions.
- Verdict on merit: **Nublar better**. The tell and hit need to agree with the actual jaws or claws so the keeper has time to move.
- Ruling in the way: D335 ties actual hits to the striking part and clip frame. Keep the server's attack event authoritative while the head layer follows the clip.
- Proposals:
  - a. **Already in the plan** — F2.3/D335 carry windup, contact and recovery. For the Dilophosaurus use the actual spit release, with I8 covering duplicate hits.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

### B120. Landing and impact presentation

- Rows: 510, 511 (2 rows).
- What it is: A wall impact raises a fall sound and strength-10 wash with a ten-tick cooldown. An air-to-ground event requests strength-8 wash with a ten-tick cooldown. Sources: `animation_bindings/templates/dragon.json:events.pose.wall_hit.raise`, `animation_bindings/templates/dragon.json:events.mode.air.ground`.
- In the paper today: L2 (landing only).
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. L2 retains the flight landing flare. D404/F2.3 requires a body-impact burst for deaths, a ram or a stomp. It gives no aerial wall-impact effect.
- Verdict on merit: **Theirs better**. Separate sounds and wash distinguish a controlled arrival from a collision at the aviary wall.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for the flight package so impact strength can follow actual speed.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare wash strength 8 at landing and 10 on impact with a ten-tick repeat limit.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B121. Celebrating trust milestones

- Rows: 515, 516 (2 rows).
- What it is: Completing a courtship rung releases 14 happy particles with .8 spread and .05 rise plus an experience pickup sound. Completing taming emits 18 hearts over 1.1 blocks with .06 rise and a level-up sound. Sources: `animation_bindings/templates/dragon.json:events.body.courtship.rung`, `animation_bindings/templates/dragon.json:events.body.courtship.tamed`.
- In the paper today: 3.5 Not taken: Request ladder, bucking minigame, bond levels.
- What Nublar has for the same job: Planned in F2.6. D286/D495 award trust for specified keeper actions. P13/design D6 explain a response on the world-anchored hover box.
- Verdict on merit: **Nublar better**. A brief animal response tells the keeper about trust without turning cloning and paddock care into a level-up ladder.
- Ruling in the way: The decision paper §3.5 excludes the request ladder, bucking and bond levels from keeper trust. Keep the side-system scale of taming and the existing cause-and-effect feedback.
- Proposals:
  - a. **Not for Nublar** — Drop the 14/18-particle level celebrations and experience sounds. They suggest a progression currency the park does not use.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

### B122. Social, alarm and investigation calls

- Rows: 517–527 (11 rows).
- What it is: A play invitation may sound once per 40 ticks. The warning drive and the space-warning stage each bind a roar and angry particles with a 100-tick cooldown. Beginning a noise investigation may play a curious voice on a 100-tick cooldown. Hunt notice, tag, rivalry, flee, fight, escalation and social play each have their own voice, visual cue or cooldown. Sources: `animation_bindings/templates/dragon.json:events.body.play.invite`, `animation_bindings/templates/dragon.json:events.drive.warn.begin`, `animation_bindings/templates/dragon.json:events.behavior.space.rung.warn.enter`, `animation_bindings/templates/dragon.json:events.drive.noise.begin`, `animation_bindings/templates/dragon.json:events.drive.play.begin`.
- In the paper today: P3 · P7 · P11 · I7 · designs D2, D4, D6, D10.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3/F2.5/F2.6 specify species warnings, juvenile play and alarm calls. D10 defines noise investigation.
- Verdict on merit: **Nublar better**. Recognizable warnings and flight calls help a keeper step back while avoiding a cacophony from 100 animals.
- Ruling in the way: none. Preserve the admitted species calls and their subtitles when spacing optional play invitations.
- Proposals:
  - a. **Already in the plan** — F2.0/F2.3/F2.5 species call tables already distinguish warnings, escalating threat and flight alarms. D349–D352 keep recognized calls audible and subtitled.
  - b. **Improve** — Admit at most one invitation call per animal per 40 ticks and one investigation call per 100 ticks, and phase invitation eligibility by animal ID without dropping an admitted species call (D349). Package: F2.3/F2.5. At 100 animals: One timestamp per active caller and one check on an existing play event, no extra neighbour scans.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B123. Distance-paced gait blending

- Rows: 528–532, 554, 555 (7 rows).
- What it is: Ground rises/falls over 6/10 ticks with smoothing 2, motion rise 4 and stance fall 6, and air uses 5/8 with smoothing 3, water 10/10. Distance-paced clips play at horizontal speed divided by their authored walk/run speed, e.g. .0875/.375 for Nadder and .0325/.1275 for Gronckle. Local clocks advance at most four elapsed ticks per evaluation, with gait distance accumulated once per tick and displacements over 3 blocks discarded. Each species has playback caps, run-entry speed and a low walking dead zone. a large displacement cannot advance an entire string of strides. Sources: `animation_bindings/templates/dragon.json:rig.drive`, `DriveSpec.java:31`, `ClipBlend.java:191`, `animation_bindings/deadly_nadder.json:params`, `Drive.java:344`, `GaitPhase.java:19`, `animation_bindings/templates/dragon.json:rig.drive.ground.motion.clips.walk`, `animation_bindings/templates/dragon.json:rig.drive.ground.motion`.
- In the paper today: verdict row: Animation · C5.
- What Nublar has for the same job: Planned in F2.2/F2.3. D411 blends walk and run around the speed threshold. D403 keeps a clip-lifted foot clear of the ground. The species data reference defines walk_speed, run_speed and walk_to_run_switch_speed in blocks/second. D525 and the F2.3 speed-sweep test tie clip rate to real travel.
- Verdict on merit: **Theirs better**. Matching stride length to distance travelled helps a slowly turning sauropod keep its feet on the path.
- Ruling in the way: none. Keep the species-authored stride and D397’s reset after a discontinuity.
- Proposals:
  - a. **Already in the plan** — F2.3/D411 blends the gaits and `movement` stores the authored speed and switch point. D525 matches clip rate to ground speed. D397 also resets state after a teleport instead of catching up missed strides.
  - b. **Improve** — Within D397’s existing 16-block reset, smooth medium changes, cap catch-up at four ticks and bound per-species gait playback above a small movement dead zone. Package: F2.3. At 100 animals: One comparison and clamp per visible gait update, at most 100 with all animals visible.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B124. Wingbeat phase and airborne poses

- Rows: 533, 544, 558–565, 568 (11 rows).
- What it is: Dive pose weight rises from 5° pitch over 65° or 45° roll over 135°, also accepting dodge, gated against braking, boost and acceleration, with rise/fall 3/16. Climb or near-stationary ascent below .01 horizontal and above .08 vertical selects rising flight. Glide is the last airborne fallback after all higher-priority poses. Species share wingbeat clocks, may override clips or walk during launch preparation, and distinguish powered, braking and gliding flight. Sources: `animation_bindings/templates/dragon.json:rig.drive.air.flight.clips.dive`, `animation_bindings/templates/dragon.json:rig.drive.air.flight.clips.flyup`, `animation_bindings/templates/dragon.json:rig.drive.air.flight.clips.glide`, `animation_bindings/deadly_nadder.json:rig.drive.ground.motion`, `animation_bindings/skrill.json:rig.drive.ground.motion`.
- In the paper today: L2 (glide and flare) · verdict row: Do any species fly?
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent.
- Verdict on merit: **Theirs better**. A flyer visibly switching from flapping to gliding communicates speed without an instrument panel.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for the actual Pteranodon rig and its flight clips.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Keep one wingbeat phase and a minimum glide, powered-flight and landing set. Compare the 5° dive onset and 0.08 vertical ascent cue.
  - b. **Needs art** — Pteranodon flight clip set required by D392: idle, walk, takeoff, flap, soar, land, dive, fall and air death. The R02e backlog confirms the model, skins and sounds exist. The package waits for the clips.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B125. Reverse, turning and support steps

- Rows: 534–536, 552, 553, 556 (6 rows).
- What it is: Left/right turn signals require a wrapped body yaw change beyond ±1.5°/tick. Reverse travel changes direction above 60° by default or 120° on fallback and Whispering Death, with signed playback where configured. A stationary silent entry permits support steps when eating and bucking do not take ownership. A silent motion entry can enable procedural stepping at half weight and take priority over playing a reverse clip. Sources: `AnimSignals.java:170`, `AnimSignals.java:239`, `GaitSpec.java:31`, `animation_bindings/whispering_death.json:steps.gait`, `animation_bindings/templates/dragon.json:rig.drive.ground.motion.clips.still`.
- In the paper today: verdict row: Inverse kinematics.
- What Nublar has for the same job: Planned in F2.1/F2.2. D334 adapts the CHAOS leg solve, D381 samples actual collision tops and D393 reduces leg work beyond 32/48/64 blocks. F2.5/D346 calls for steps when turning and server turn intent even below gait speed. D403 preserves the planted foot and the authored lifted foot.
- Verdict on merit: **Theirs better**. A dinosaur backing out of a feeder bay should not moonwalk or pivot on fixed feet.
- Ruling in the way: none. Preserve standing turn steps. Test signed gait separately for a body actually backing up.
- Proposals:
  - a. **Already in the plan** — D346/F2.5 and the F2.1 step planner already permit a standing animal to reposition when it turns, even below gait speed. The threshold of ±1.5° is a reference.
  - b. **Improve** — Use signed travel for the existing walk when backing steadily, and let the support-step solver win at weight 0.5 and use a turn dead zone around ±1.5°/tick. Package: F2.2/F2.3. At 100 animals: One dot product and two comparisons per visible animal, with no reverse clip requirement.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B126. Stationary stances and clip fallbacks

- Rows: 538–543, 545, 574 (8 rows).
- What it is: Sleeping or incapacitated animals select the grounded sleep stance, and Stinger can draw from three requested sleeps. Stationary stalking selects a low prowl pose when the species retains that entry. Idle supplies the fallback stance when no higher ground entry claims weight. Invitation, sit, cautious and eating have separate requests. Whispering Death maps cautious to idle. Sources: `animation_bindings/templates/dragon.json:rig.drive.ground.stance.clips.sleep`, `animation_bindings/templates/dragon.json:rig.drive.ground.stance.clips.stalk`, `animation_bindings/templates/dragon.json:rig.drive.ground.stance.clips.idle`, `animation_bindings/whispering_death.json:clips`.
- In the paper today: P18 · design D12 · verdict row: Animation.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools. F2.3 lists species idle, sleep, feeding and warning clips. Design D12 reuses the sleep/rest presentation.
- Verdict on merit: **Same**. Species-specific stances communicate hunger, caution and rest without writing a new state machine for each animal.
- Ruling in the way: none. Use only the poses that the animal’s action and clip inventory support.
- Proposals:
  - a. **Already in the plan** — F2.3 species stance and action tables and D12 cover the rest, warning, crouch, feed and fallback jobs. Keep the approved clip per species.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B127. Moving approaches, begging, stalking and display

- Rows: 546–551 (6 rows).
- What it is: At ≥.015 horizontal speed a stalking animal approaching a hand can request the paced prowl walk. Posturing above .015 speed can request a cautious walk below a winning run entry. A stalking animal above .015 speed can request the species-paced prowl walk. The winning run or walk is distance-paced and can be cautious or directed toward food in a keeper's hand. Sources: `animation_bindings/templates/dragon.json:rig.drive.ground.motion.clips.hand_prowl`, `animation_bindings/templates/dragon.json:rig.drive.ground.motion.clips.walk_cautious`, `animation_bindings/templates/dragon.json:rig.drive.ground.motion.clips.walk_prowl`.
- In the paper today: P7 · design D4.
- What Nublar has for the same job: Planned in F2.5 part B under P7/design D4. F2.0 supplies the behaviour genes. Editable traits move the sprint distance within 6–14 blocks and bias rear approach and ambush timing. F2.3 specifies stalking and warning actions according to clip availability.
- Verdict on merit: **Theirs better**. A keeper who can see a predator creeping has a chance to react before the final sprint.
- Ruling in the way: none. Keep the gait in the legs while the upper body carries a warning display.
- Proposals:
  - a. **Already in the plan** — P7/design D4 and the F2.3 species action lists already support a visible stalking approach where the species has that action.
  - b. **Improve** — Keep the existing warning pose on the upper body during a slow walk above 0.015 blocks/tick, fading it out at the species run threshold. Package: F2.3. At 100 animals: One gate per visible warning animal and the existing blend, no new server evaluation.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B128. Swimming poses and species stroke presets

- Rows: 566, 567, 576, 625, 626, 633–639 (12 rows).
- What it is: The distinct fallback binding requests swim motion at total speed ≥.01, unlike the shared dragon water stance. Aquatic pose can fold or open wings and paddle or tuck legs, blended over 0–1.5 blocks depth, 8 ticks entering/exiting and 6 ticks for speed. Nightmare uses a croc preset with trunk yaw, hind-leg and wing roles at rate .3–.667 and amplitude .35–1. Seven aquatic presets vary trunk, neck, tail and paddling limbs. the separate fish preset is unused in all ten base bindings. Sources: `animation_bindings/default.json:rig.drive.water.motion.clips.swim`, `SwimStage.java:44`, `SwimStage.java:62`, `animation_bindings/templates/swim.json:croc`, `animation_bindings/monstrous_nightmare.json:rig.swim.preset`, `animation_bindings/templates/swim.json:fish`, `BindingSource.java:197`, `animation_bindings/templates/swim.json:wader`.
- In the paper today: verdict row: Can a species travel under water?
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. F2.3 plans the surface-swimming pose and R02d later supplies a fully aquatic body.
- Verdict on merit: **Theirs better**. Water entry should turn a terrestrial gait into a stroke, while a marine reptile needs propulsion from its trunk and tail.
- Ruling in the way: D382–D384 specify surface swimming for Beta land animals. Keep surface motion for land animals and use anatomical presets only where they fit the species.
- Proposals:
  - a. **Already in the plan** — F2.1/D382 and the F2.3 species movement table already switch land animals into their available swimming motion on entry. Marine propulsion is a later rig.
  - b. **Later** — R02d Mosasaurus water. Compare the croc-like trunk/hind-leg pattern with the axial preset at 0.01 minimum visible speed. Omit wing roles.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B129. Species-specific call and pounce layers

- Rows: 570 (1 row).
- What it is: Speed Stinger drops the air drive and adds event-only call and pounce layers. The ground-only species removes the entire air drive before installing its two event layers. Sources: `animation_bindings/speed_stinger.json:layers`, `animation_bindings/speed_stinger.json:rig.drive.air`.
- In the paper today: verdict row: Can a pack rebind animation states to clips?
- What Nublar has for the same job: Built in DinoAnimationAvailability for clip availability. F2.3 uses species clips, D335 times contact to the clip and D336 removes stationary keys. Species-specific clip selection is built. F2.3 chooses only actions supported by the animal's actual assets.
- Verdict on merit: **Same**. A land-only predator should incur no flight-layer work and should play a pounce only if its anatomy and clips support it.
- Ruling in the way: none. Gate the extra event layer on the actual species action.
- Proposals:
  - a. **Already in the plan** — F2.3 action lists and DinoAnimationAvailability already gate species actions by supported clips.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B130. Replicating pose state and sampling it for observers

- Rows: 577–581 (5 rows).
- What it is: Controllers read one entity-state snapshot per update while actual clip sampling happens on visible render, with a pause-aware render clock distinct from entity tick plus partial tick for locomotion. Six traits pack into 5 bits each, activity and wariness use bytes and signed regard accompanies stance for observer-side pose choices. A changed rider transport or dive-brake, pitch delta >1° or velocity step .005 sends a tell, and observers use replicated motion, with roll in .1° steps. Stance edges are sent separately from playback cursors and transient springs. full orientation updates are throttled. Sources: `FaunaStateContext.java:31`, `ClipAnimator.java:72`, `AnimSignalSync.java:28`, `FaunaMind.java:428`, `FaunaStateContext.java:100`, `RiderMotion.java:12`, `FaunaFlightRotationComponent.java:215`, `FaunaFlightRotationComponent.java:929`.
- In the paper today: P20 · I5 · design D8 · verdict row: Does the server work out body tilt on slopes itself?
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. F2.1/F2.2 separate game-relevant body state from client presentation. D8 phases updates.
- Verdict on merit: **Same**. Two observers need to see the same warning or charge without the server streaming every joint.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep gameplay state on the server and allow presentation-only interpolation on each observer.
- Proposals:
  - a. **Already in the plan** — F2.1 synchronized clip start ticks and F2.3/D403 tick state allow independent client sampling. A second draw never advances the action or repeats the prior event.
  - b. **Improve** — Send one changed stance or activity value per tracking update, and initialize a new observer with current stance without replaying the previous transition. Package: F2.1/F2.3. At 100 animals: At most one changed-state record per animal per update. No per-bone broadcast for 100 tracked animals.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B131. Procedural pass order and attachment transforms

- Rows: 582–585, 652, 664 (6 rows).
- What it is: Pass order is data: size, attitude, extraction, body bank, swim, input witness, leg turn, look, eyes, body, axial, wings, limbs, grip, output witness and hitbox. Tick mode runs body-relative passes, interpolates nine channels per bone, then applies world-anchored passes, and full frame mode and passenger draws can evaluate each render. Layers declare interested bones so item, arrow and extraction callbacks only visit their selected sites. A size pass scales the root, per-axis pose writes can be replayed, and forward kinematics supplies the final attachment transforms. Sources: `animation_bindings/templates/dragon.json:rig.passes`, `RigRunner.java:46`, `FaunaProceduralAnimator.java:142`, `PoseInterpolator.java:165`, `LayerAudience.java:14`, `BoneNames.java:12`.
- In the paper today: verdict row: Does the server work out body tilt on slopes itself?
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. F2.3 has ten ordered layers, one non-accumulating pose write, a reused listener per animal only while an effect can start, and partial-tick sampling. F2.1 scales the body with growth.
- Verdict on merit: **Same**. The snout, hit volume and spit origin must stay on the same growing animal even when it turns and looks down.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep game contacts authoritative and publish only the visual transforms an attachment consumes.
- Proposals:
  - a. **Already in the plan** — F2.3/D403, backlog lines 4241–4259 and 4403–4411, already fix pass order and read the final interested bones once for effects. F2.1 scales the body and parts together.
  - b. **Improve** — On the selected diagnostic animal only, record the last pass to write each watched bone channel and report the first conflicting write. Package: F2.3. At 100 animals: One selected animal and one bounded watch, with zero extra work on the other 99.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B132. Leg recipes and joint geometry

- Rows: 586, 598–602 (6 rows).
- What it is: A limb recipe maps root, mid, foot, optional extra joint, contact zone and high/low pose overrides, with default vertical reach +1/−1.5. A two-link hinge uses the cosine rule and remembered bend side, limiting extension to 98.5% of link length and collapse to a minimum 20° inner angle. A three-link Z leg solves an additional folding joint with an 80° limit. Joint correction preserves sole orientation, reach can be disabled per limb and probe envelopes are authored for each species. Sources: `LimbDef.java:6`, `LimbRig.java:81`, `HingeLeg.java:9`, `LegReach.java:960`, `ZLeg.java:8`, `LegReach.java:1022`, `animation_bindings/nightfury.json:steps.limbs`, `animation_bindings/monstrous_nightmare.json:steps.limbs`.
- In the paper today: verdict row: Inverse kinematics.
- What Nublar has for the same job: Planned in F2.1/F2.2. D334 adapts the CHAOS leg solve, D381 samples actual collision tops and D393 reduces leg work beyond 32/48/64 blocks. F2.1 backlog lines 3731–3742 retain FABRIK, clip-defined knee side, bend budgets and D426 soft reach. The donor uses an analytic hinge. A universal switch to that solver is unnecessary.
- Verdict on merit: **Theirs better**. A theropod hock and a sauropod pillar leg need different joint recipes despite sharing a floor sampler.
- Ruling in the way: D393/D403 keep the distance-tiered leg solve and the pose authored into a lifted foot. Keep the chosen leg solver and extend its anatomical input only when a species needs the extra joint.
- Proposals:
  - a. **Already in the plan** — D334/D381/D403/D426 specify the per-species bone map, knee side, bend limits, unreachable-target handling and a planted foot that preserves its clip orientation.
  - b. **Improve** — Allow one optional folding hock and a per-limb reach envelope or disabled reach, keeping the two-link default and the authored sole angle. Package: F2.2. At 100 animals: One extra joint solve only for eligible visible three-link legs inside D393's bands.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

### B133. Foot pinning, support changes and moving platforms

- Rows: 587–591 (5 rows).
- What it is: A foot pins on valid reachable support at stance ≥.5 and clip lift below .15 block. Lift, twist over 40°, lost support, excess reach, mode change or a gap over two ticks releases a planted foot. A moving support supplies its own local transform to the pin and motion history. Probes start at the animated limb and reject overhead obstructions or invalid support. Sources: `FootPlant.java:113`, `FootPlant.java:137`, `FootPlant.java:236`, `LegReach.java:332`, `Stand.java:6`, `MotionTrack.java:3`, `LegReach.java:310`, `LegReach.java:350`.
- In the paper today: verdict row: Inverse kinematics · I5 · design D8.
- What Nublar has for the same job: Planned in F2.1/F2.2. D334 adapts the CHAOS leg solve, D381 samples actual collision tops and D393 reduces leg work beyond 32/48/64 blocks.
- Verdict on merit: **Same**. A planted foot should stay on its slab and release immediately if the slab or supporting pose disappears.
- Ruling in the way: D393/D403 keep the distance-tiered leg solve and the pose authored into a lifted foot. Keep the clip-lift exemption and use a reachable support check before replanting.
- Proposals:
  - a. **Already in the plan** — F2.1 part B/D381/D403 samples the actual support, pins stopped feet and retains clip lift. It moves an unreachable foot target instead of stretching the leg.
  - b. **Later** — F4.2 vehicles. Keep the pin in the supporting platform's coordinate frame for one contact, if dinosaurs can stand on moving decks.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

### B134. Alternating feet and retargeting a step

- Rows: 592–597 (6 rows).
- What it is: Independent side turn offsets respond beyond .8° and decay per side, with strength/decay/cap 1.8/.55/25° or 1.5/.58/20° in the template. Standing steps trigger on pin displacement and use stride share .85, floor .4 and default 16-tick stride/8-tick step at .075 speed. Landing retargets as contact approaches at rate .5, and minimum swing defaults to 2 ticks standing and zero striding, while Night Fury uses 4. The solver pairs supporting limbs, eases the swing toward reachable ground and scales lift by stride. Sources: `LegTurn.java:50`, `LegTurnComponent.java:36`, `FootStep.java:203`, `GaitSpec.java:31`, `GaitSpec.java:66`, `LegReach.java:487`, `GaitSpec.java:74`, `animation_bindings/nightfury.json:steps`.
- In the paper today: verdict row: Inverse kinematics.
- What Nublar has for the same job: Planned in F2.1/F2.2. D334 adapts the CHAOS leg solve, D381 samples actual collision tops and D393 reduces leg work beyond 32/48/64 blocks. D346 requires turning steps. It does not prescribe all swing and retarget rates.
- Verdict on merit: **Theirs better**. Alternating the supports lets a heavy dinosaur turn in its pen without lifting all its feet at once.
- Ruling in the way: D393/D403 keep the distance-tiered leg solve and the pose authored into a lifted foot. Keep distance-tiered solves and preserve the planted limbs while testing the new swing.
- Proposals:
  - a. **Already in the plan** — F2.5/D346 already makes a stationary turn step with its legs. A specific alternation scheduler and a 0.5 landing-retarget fraction are additional details.
  - b. **Improve** — Allow one limb of a support pair to start a turn step at once and retarget a landing by at most half the remaining error per solve, and scale lift down for short steps. Package: F2.2. At 100 animals: One extra interpolation per swinging foot inside the active leg band, zero for distant legs.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

### B135. Authoritative slope attitude and idle probe caching

- Rows: 604–608 (5 rows).
- What it is: Five terrain samples at centre, front, back and sides extend the forward probe by four ticks of travel and distinguish a hole from a ledge. Torso tilt eases .35, turns at most 4°/tick and limits height correction to −1/+.2 block. A client-only slope solution drives the visible torso in FAUNA, separately from physical clearance. Per-species reach fits long and short bodies, while stationary probes can be reused for under ten ticks. Sources: `AttitudeSolver.java:184`, `AttitudeSolver.java:254`, `AttitudeSolver.java:339`, `AttitudePass.java:76`, `AttitudeSolver.java:122`, `RigAttitudeBody.java:16`.
- In the paper today: verdict row: Does the server work out body tilt on slopes itself? · I5 · design D8.
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. The server sends lift, pitch and roll in three changed bytes. D381 uses the highest of five points per foot, unlike the five total samples in the source (backlog lines 3719–3723, 3771).
- Verdict on merit: **Nublar better**. Server tilt keeps a dinosaur's visible back and selectable body sections on the same slope for all keepers.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep authority on the server because a viewing client can disappear mid-contact.
- Proposals:
  - a. **Already in the plan** — F2.1 part C/D380 already fits the posed body to its feet, caps tilt and reuses a still animal’s samples for ten ticks offset by animal. Design D8 explicitly retains that cache.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

### B136. Torso springs and turn banking

- Rows: 609, 610 (2 rows).
- What it is: Torso channels use .05-s springs for gait bob, nod and sway, interpolating between ticks and subtracting their last deltas before reapplication. Body banking adds a smoothed pitch/roll correction through a dedicated pass. Sources: `AttitudeSolver.java:478`, `SpringChannels.java:10`, `BodyBankPass.java:23`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. F2.3/D347 already gives a light footfall dip and D397 resets state. D337 defers the turn-rate × speed lean until after Beta.
- Verdict on merit: **Theirs better**. Small stable chest movement conveys mass without permanently leaning an animal after it stops.
- Ruling in the way: D337 defers dynamic turn lean to the unassigned post-Beta backlog. Keep that timing because the body and feet must first work through a level turn.
- Proposals:
  - a. **Already in the plan** — F2.3/D347/D397 already supply gait bob, a non-accumulating pose and a restart from rest. D337 separately defers turn lean.
  - b. **Later** — Post-Beta turn lean (D337 / F2.3). Evaluate the 0.05-second spring response near the viewer, returning offset to zero at rest.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B137. Neck gaze, clearance and head stabilization

- Rows: 611–616 (6 rows).
- What it is: Look distributes gaze over six default shares .25/.30/.35/.40/.45/.50 with residual motion on the head at reach factor 1. Head-led neck clearance predicts eight ticks ahead with .1 clearance, lift share .75, 90° cap, rise/fall .75/.30 and ease 5. Damped head stabilization compensates base movement separately from tracking the look target. Separate head branches can share a body. medium-specific turning filters avoid discontinuities at angle wrap. Sources: `LookStage.java:54`, `AxialSpec.java:390`, `AxialSpec.java:394`, `TargetLift.java:8`, `HeadSteady.java:7`, `AxialHead.java:13`, `AxialDrive.java:9`, `Drives.java:5`.
- In the paper today: verdict row: Does a tail or neck chain react to contact? · I5 · design D8.
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. F2.2 specifies distributed head look and neck clearance under D403.
- Verdict on merit: **Same**. A long-necked animal should follow a keeper with its head without passing its neck through a fence or shoulder.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep collision-relevant clearance server-side and add only bounded visual smoothing.
- Proposals:
  - a. **Already in the plan** — F2.3 backlog lines 4269–4277 distribute look with a weight curve summing to one. F2.1/D403 bend neck and tail away from terrain. Client head stabilization is a separate detail.
  - b. **Improve** — Clamp off-axis pitch to the available neck range, choose the nearest equivalent yaw across ±180° and stabilize the head against one sample of body bob. Package: F2.2. At 100 animals: One angular clamp per visible neck link within the chain tier. No new collision scan.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B138. Tail and wing chain dynamics, contact and sleep

- Rows: 617–623 (7 rows).
- What it is: Each tail/wing link follows damped prior positions under .08 gravity, water buoyancy and drag with speed cap .6. Directional collision search bounds its work at 16 azimuths, 12 rings and six bisections. Settled links sleep after 10 contact steps moving less than .002 block and wake when support or driving inputs change. Fixed link length, bend envelopes, contact and cached cells limit motion. a discontinuity over six blocks can reset the chain. Sources: `AxialStep.java:226`, `AxialChain.java:287`, `AxialChain.java:61`, `AxialChain.java:489`, `AxialChain.java:1069`, `GatherCache.java:53`, `BlockSampler.java:25`.
- In the paper today: verdict row: Does a tail or neck chain react to contact? · I5 · design D8.
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. Design D8 explicitly tests 10 settled client updates, 0.002 velocity/residual, the root, leg capsules and floor. The client rest switch stays off until its tests pass. D397 resets after a 16-block jump. Server rest requires identical inputs and a proven fixed point.
- Verdict on merit: **Same**. A trailing tail clearing the legs shows weight while sleep on settled links saves client work in a crowded pen.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep the server clearance shadow and bound the decorative chain solve by distance.
- Proposals:
  - a. **Already in the plan** — D397 already restarts the tail after a move over 16 blocks in one tick or first view. The donor uses six. D403 keeps it clear of legs and ground, and I5/design D8 already put a settled chain to sleep until it moves.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

### B139. Wing root counter-rotation

- Rows: 624 (1 row).
- What it is: Wing roots counter-rotate using .65 body roll and .75 bank, fading at 90°–140° inversion and during rolls/dives with 6/12-tick rise/fall and ≤4-tick steps. The root correction acts before the downstream wing chain pose. Sources: `WingsStage.java:23`, `WingsPass.java:32`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e has no defined counter-rotation factors.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Counter-rotation can keep a pterosaur's wings readable in a bank without making its chest look rigid.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Assess it on the full pterosaur model after the flight clips arrive.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare 0.65 roll and 0.75 pitch compensation against the authored wingbeat.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B140. Multi-point floating-body attitude

- Rows: 627 (1 row).
- What it is: Named float points sample the waterline and estimate rotation/translation of ancestors to bring endpoints to the surface. Fore/aft and lateral samples can tilt the visible hull separately from control input. Sources: `SwimStage.java:346`, `SwimStage.java:372`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. The plan sets wade depth and surface travel, not waterline sampling for body roll.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A long aquatic body should not tilt around a single nose sample when the tail is still over deeper water.
- Ruling in the way: none. Test the attitude with a long marine body before giving every land swimmer extra probes.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Try three non-collinear waterline points. Compare the resulting visual pitch and roll with a level surface baseline.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

### B141. Pupil travel, mood and saccades

- Rows: 629–631 (3 rows).
- What it is: Pupil travel stays within the eye geometry and respects authored translation/scale channels. Mood eases .15 per tick and narrows or dilates each pupil within the eye opening. Deterministic darts use 8-tick cells, probability .35, up to 18° yaw/10° pitch, two-tick snap and quarter amplitude when focused. Sources: `Eyes.java:90`, `Eyes.java:110`, `EyeState.java:13`, `Eyes.java:31`, `EyesPass.java:33`.
- In the paper today: §3.1 after B2: eye darts between head turns.
- What Nublar has for the same job: Nothing specified for this job. F2.2 has colours and head look. No pupil-size or darting rule is specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A near-view pupil could make a dinosaur visibly attentive while its head stays still, but requires a movable pupil and adds no benefit for distant animals.
- Ruling in the way: none. Check visibility on a compatible eye rig before asking for movable pupils across the roster.
- Proposals:
  - a. **Decision** — Should near-view dinosaur pupils follow the keeper or change with mood? Today: F2.2 provides head look and eye appearance without a pupil motion rule. Options: Keep the model eyes fixed, add gaze only, or add gaze plus mood dilation and darts. Recommendation: Trial gaze alone on a compatible rig within 16 blocks. Reserve mood for existing body signals. Package: F2.2.
  - b. **Needs art** — A movable, separately addressable pupil on the trial dinosaur. The paper explicitly records that this art is missing.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B142. Blink timing and eyelids

- Rows: 632 (1 row).
- What it is: An awake capable animal blinks on a server timer of 100–400 ticks, requesting a clip if available, and Nightmare, Stinger and Whispering Death delete the event. Only an awake animal with suitable eyelid geometry can perform the gesture. Sources: `FaunaBase.java:2931`, `FaunaDispatcher.java:56`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.3's art inventory distinguishes supported eyelids from missing JP Tyrannosaurus eyelids. There is no universal blink timer.
- Verdict on merit: **Gap (Nublar has nothing for it)**. An occasional blink helps a resting exhibit look alive at little cost when the eyelid is actually present.
- Ruling in the way: none. Begin with an existing closed-eye layer on a nearby awake animal.
- Proposals:
  - a. **Decision** — Should a dinosaur blink while awake? Today: The art list uses closed-eye layers for sleep/rest, with no general awake blink rule. Options: Limit eye closure to rest or add one local blink every 100–400 ticks on compatible rigs. Recommendation: Trial the local timer near the viewer. Do not request a blink on a rig without the layers. Package: F2.3.
  - b. **Needs art** — JP Tyrannosaurus female and male closed-eye texture layers (art list lines 245–246). The JP blink waits for them.
- Cost and risk: One local deadline per awake visible rig. A herd of 100 requires no extra server timer, saved blink or packet. A blink cannot affect line of sight.

### B143. Selecting a species model and its heritable appearance

- Rows: 640, 641 (2 rows).
- What it is: One species renderer selects a rig, model and texture, and alternate looks and per-entity replacements may override the default combination. Each species defines 10–12 colour loci and 10–11 structure loci, and multiple expressed structures can contribute markings in the same layer. Sources: `CompiledBodies.java:38`, `FaunaRenderer.java:728`, `GeneticsTextureCompositor.java:40`, `fauna/genetics/nightfury.json:structure_loci`.
- In the paper today: verdict row: Genetics · verdict row: Rendering · P16 · design D13.
- What Nublar has for the same job: Built in DinosaurRenderer using standard render types. F2.2/D69 plans one CPU-baked skin and a bounded cache. C3 tests 100 unique skins. F2.2 selects the dinosaur and genome appearance. F1.5 makes its colour genes editable.
- Verdict on merit: **Same**. A single species renderer can show genetically distinct animals without registering each colour as another creature.
- Ruling in the way: none. Keep individual models and inherited colour inputs linked to the same species record.
- Proposals:
  - a. **Already in the plan** — F2.1/F2.2 already select by species and genome. P16/design D13 cover linked colour draws for unset new-clone layers.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B144. Compositing and restoring genetic skins

- Rows: 642–649 (8 rows).
- What it is: The CPU composites base, gradient, body markings, dorsal, belly, membrane, wing gradient/bands, face, limbs, glow, eyes and saddle in order. A 6×1 palette maps shade bands 1–3, 50–52, 101–103, 152–154, 204–206 and 254–255, using the lower alpha and preserving unmatched pixels. Genotype and palette choices save and synchronize while composed textures remain client-local. Species can omit layers, mask pixels select palette bands, and changed art versions can invalidate a previous result. Sources: `GeneticsTextureCompositor.java:40`, `GeneticsLayer.java:6`, `PaletteRecolorer.java:94`, `PaletteRecolorer.java:136`, `GenotypeComponent.java:53`, `GenotypeComponent.java:101`, `FaunaBase.java:4004`.
- In the paper today: verdict rows: Rendering · Can one colour layer's draw follow another's? · P16 · C3 · design D13 · I8 (asset updates preserve existing genetics).
- What Nublar has for the same job: Built in DinosaurRenderer using standard render types. F2.2/D69 plans one CPU-baked skin and a bounded cache. C3 tests 100 unique skins.
- Verdict on merit: **Nublar better**. One baked skin shows inherited markings on a hundred distinct dinosaurs without an extra draw pass for every patch.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep the standard single-pass result. A custom shader adds compatibility cost to every exhibit.
- Proposals:
  - a. **Already in the plan** — F2.2/D69 carry CPU baking, optional species masks and saved appearance inputs. C3 checks 100 different skins.
  - b. **Not for Nublar** — Skip the donor four-channel intensity masks and six-shade palette strips, which the art list does not supply. D69 can bake the approved species textures without repainting all six animals.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

### B145. Name-triggered appearance overrides

- Rows: 650 (1 row).
- What it is: A custom name can select a preset genetic look or an entire replacement texture. A custom name can bypass the normal genetic appearance selection. Sources: `NametagSkinManager.java:66`, `NametagLooks.java:14`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F1.5 and F2.2 make inherited or edited layers determine visible appearance.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A name that hides inherited colour makes it harder for a keeper to judge the result of a breeding or sequencing decision.
- Ruling in the way: none. A keeper should be able to rename an animal without concealing its inherited appearance.
- Proposals:
  - a. **Not for Nublar** — Do not let renaming replace a dinosaur's genetic appearance.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

### B146. Skin cache identity, eviction and cleanup

- Rows: 651, 663 (2 rows).
- What it is: Texture cache keys include appearance and saddle, evict least-recently-used unreferenced entries at target 64 and can exceed it with 100 distinct live skins. Skin, topology and pose caches clean up on removal/reload, using weak mesh keys and per-body palette state. Sources: `GeneticsTextureCache.java:36`, `CacheEviction.java:18`, `DetachedBodies.java:9`, `FaunaRenderer.java:797`.
- In the paper today: C3 · verdict row: Rendering.
- What Nublar has for the same job: Built in DinosaurRenderer using standard render types. F2.2/D69 plans one CPU-baked skin and a bounded cache. C3 tests 100 unique skins.
- Verdict on merit: **Same**. A keeper moving between exhibits needs distinct skins without retaining every texture loaded during the entire visit.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep the bounded CPU-baked cache and test eviction under a mixed herd.
- Proposals:
  - a. **Already in the plan** — F2.2/D69 and C3 already require a bounded skin cache, including a 100-animal, 100-skin stress case.
  - b. **Improve** — Invalidate one species' cached textures and dependent pose data on asset reload, and release per-entity references on removal or level change. Package: F2.2. At 100 animals: At most 100 released references for a 100-animal unload. No per-frame rebuild.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

### B147. GPU skinning and instanced herd draws

- Rows: 653–659 (7 rows).
- What it is: Rigid GPU skinning stores one owning bone index per vertex and eight RGBA float texels (128 bytes) per bone on sampler 3. Instances pack two header rows per animal for transform, normal, light, overlay, tint, texture layer and bone offset. Compatible animals share one indexed mesh draw until a material, canonical mesh or hardware row limit splits the batch. Texture arrays, topology checks, cube lookup tables and a deferred stage group compatible instances. Sources: `SkinnedFormat.java:10`, `BonePaletteTexture.java:13`, `InstancedBatches.java:74`, `InstancedBatches.java:244`, `InstancedBatches.java:58`, `InstancedBatches.java:105`, `SpeciesBatches.java:42`, `ModelBatches.java:294`.
- In the paper today: verdict row: Rendering · 3.5 Not taken: Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- What Nublar has for the same job: Built in DinosaurRenderer using standard render types. F2.2/D69 plans one CPU-baked skin and a bounded cache. C3 tests 100 unique skins.
- Verdict on merit: **Theirs better**. Batching repeated bodies can cut draw submissions in a dense herd, with significant shader and driver compatibility cost.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Re-open D69 only if the planned single-pass 100-skin test still shows draw submission as the bottleneck on supported clients.
- Proposals:
  - a. **Not for Nublar** — Do not adopt the bespoke instanced renderer now, since its maintenance spans every creature and supported graphics setup.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

### B148. Shader compatibility and conventional draw fallback

- Rows: 660–662 (3 rows).
- What it is: Shader-pack transform feedback builds the external vertex layout, including tangent, normal and UV-centre data, in reusable buffers. An ordinary baked skeleton can draw immediately or fall back to recursive CPU cube submission when deferred/GPU drawing refuses. Compiled geometry uses its own direct/feedback route and can skip the draw on missing pose, mismatched rig or unavailable feedback without a recursive fallback. Sources: `SkinnedFeedback.java:141`, `IrisQuad.java:3`, `GpuSkin.java:256`, `SkeletonRenderer.java:204`, `FaunaRenderer.java:374`, `ModelSkin.java:136`.
- In the paper today: verdict row: Do creatures draw with no own shader? · 3.5 Not taken: GPU skinning and instancing.
- What Nublar has for the same job: Built in DinosaurRenderer using standard render types. F2.2/D69 plans one CPU-baked skin and a bounded cache. C3 tests 100 unique skins.
- Verdict on merit: **Nublar better**. A standard material keeps the animal visible to keepers on different renderers without depending on transform feedback.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep the conventional draw route since an invisible animal ruins the exhibit.
- Proposals:
  - a. **Already in the plan** — D69/D355 and DinosaurRenderer retain standard render types, including when an optional optimization is unavailable.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

### B149. Muzzle charge glow

- Rows: 666 (1 row).
- What it is: A fullbright muzzle mask can add concentric additive squares during charge. The fullbright effect can add concentric squares at the weapon's muzzle. Sources: `MuzzleGlowLayer.java:84`, `MuzzleGlowLayer.java:131`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. The actual dinosaur spits from its jaws. It has no energy-charge organ.
- Verdict on merit: **No dinosaur use**. A bright charging muzzle has no anatomical counterpart in the Dilophosaurus venom spit.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep ordinary material and jaw motion for the spitter.
- Proposals:
  - a. **Not for Nublar** — Use the jaw windup for a spit tell and omit luminous weapon charge.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

### B150. Frustum bounds and exceptional visibility

- Rows: 667–669 (3 rows).
- What it is: The render box unions body and hit parts and expands by three body widths plus 3 blocks before frustum tests. Distance rejects before frustum, and ordinary off-frustum bodies may still render once per three ticks by ID after .5-block bounds padding. A vehicle, positive displayed grip, invalid bounds or disabled culling exempts a body from ordinary offscreen reduction. Sources: `CullBox.java:13`, `FaunaRenderer.java:905`, `FaunaRenderer.java:886`, `FaunaRenderer.java:896`, `FaunaRenderer.java:913`.
- In the paper today: verdict row: Optimization · design D8 (D328 remains open).
- What Nublar has for the same job: Planned in F2.2. The render-distance tiers and P20/design D8 reduce work around the viewer. Off-screen throttling under D328 remains open. F2.1 backlog line 3607 requires a posed, scaled body culling box below 204,800 cubic blocks. F2.2 line 4003 reuses it.
- Verdict on merit: **Theirs better**. A visible tail or passenger should not pop out when the animal's centre passes behind the viewing window.
- Ruling in the way: none. Preserve the posed-body culling bound even when a secondary locator cannot be sampled.
- Proposals:
  - a. **Already in the plan** — The F2.1 posed-body culling box already keeps a visible extremity on screen, within the Sodium volume ceiling.
  - b. **Improve** — On an invalid optional-part bound use the last valid posed-body bound for one frame and rebuild before the next cull, retaining the 204,800-block³ limit. Package: F2.2. At 100 animals: A fallback lookup on invalid input only. Reuse the same tick’s bound for all passes.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

### B151. Distance tiers and pose work admission

- Rows: 670–672 (3 rows).
- What it is: Rig distance bands at 32/64/128 blocks use ±4-block hysteresis and memoize the result per frame. A local passenger gets full rig detail while enabled, and chains run every 1/2/4 updates or stop, phased by entity ID. Leg solve admission uses the first two rungs, without establishing half-rate leg solves, and the FAUNA-typed overload appears self-recursive in the decompile. Sources: `RigLod.java:39`, `RigLod.java:74`, `RigLod.java:63`, `RigLod.java:98`, `RigLod.java:35`, `RigLod.java:118`.
- In the paper today: P20 · I5 · design D8 · verdict row: Optimization.
- What Nublar has for the same job: Planned in F2.1/F2.2. D393 sets the 32/48/64-block leg bands. P20/I5/design D8 apply ±4-block margins and phase reduced-rate work by animal ID.
- Verdict on merit: **Nublar better**. Hysteresis and staggered updates reduce herd-wide spikes while preserving near-view detail.
- Ruling in the way: D393/D403 keep the distance-tiered leg solve and the pose authored into a lifted foot. Keep Nublar's 32/48/64 leg bands because they directly bound the most expensive solve.
- Proposals:
  - a. **Already in the plan** — P20/I5/design D8 carry the four-block margins and phasing. D393 carries the actual leg admission bands.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

### B152. Wing membrane folding and ripple

- Rows: 673–676 (4 rows).
- What it is: Compiled wing supports drive membrane profile positions while legacy canvas bones are hidden and their layer draw callbacks are empty. Fold span relative to shaft changes the crease height by .075 of shaft length, doubled in flight. A CPU mesher samples a 3×2 panel grid and tapers displacement at shared seams between four-corner patches. The optional glide ripple varies with speed and a 3×2 grid deforms between wing supports. Sources: `WingMembraneLayer.java:27`, `MembraneProfiles.java:36`, `MembraneFlex.java:14`, `MembraneFlex.java:35`, `MembraneMesher.java:13`, `MembraneSeams.java:8`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e has no dynamic membrane specification.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A folding membrane matters to a close-up pterosaur, though at paddock distance the wing silhouette does most of the work.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep the art gate and establish the real wing supports before writing a mesher.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare a 3×2 near-view panel and 0.035 glide ripple against the authored folded wing.
  - b. **Needs art** — A Pteranodon membrane with named spar and fold supports. The R02 art row requests its model but does not specify these anchors.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B153. Per-species ambient effect switches

- Rows: 677 (1 row).
- What it is: Six independent species switches default on for cold breath, flight wake, wing trails, sleep bubbles, swim bubbles and run dust. The six independent flags can prevent an irrelevant emitter from being entered at all. Sources: `VfxSpec.java:7`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 lists which effects each dinosaur can show.
- Verdict on merit: **Same**. A species effect table prevents 100 land animals paying for effects that none of them can display.
- Ruling in the way: none. Keep the existing species effect matrix as the admission test.
- Proposals:
  - a. **Already in the plan** — F2.3's species/effect matrix already gates effects by species. Use its actual rows.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B154. Footfall placement, rate and substrate

- Rows: 678–682 (5 rows).
- What it is: A solved foot crossing down share .5 emits at most one landing per foot/tick, using 8 ticks as the first stride interval. Run strength starts at .35 at speed .15 and reaches 1 at .30, with class budgets .5/1/2/3.2/4.5 per contact. Substrate chooses snow, pine, leaves, sand, grass, soil, stone or dust and adjusts dust/debris shares, and submerged or unsupported contacts do not emit dry dust. Stride spacing limits the budget, and the material under each contacting foot selects its debris. Sources: `Footfalls.java:25`, `Footfalls.java:45`, `FootDust.java:26`, `FootDust.java:34`, `WingWashGround.java:12`, `FootDust.java:55`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. D374/D406–D410 require light walking dust, speed scaling and loose/hard material factors.
- Verdict on merit: **Same**. A keeper can see where a heavy animal actually planted a foot and distinguish a sandy run from a stone path.
- Ruling in the way: none. Keep footfall cues attached to the planted foot and sampled ground.
- Proposals:
  - a. **Already in the plan** — F2.3/D374/D406–D410 already specify an actual foot contact, walking/run strengths and substrate choice.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B155. Wing downwash over land and water

- Rows: 683, 684 (2 rows).
- What it is: Left/right wingbeat peaks trigger separate ground wash, scaling a base count of 12 by 1.6, by 1.3 when grounded and by material and proximity within 16 blocks. Wing wash over source water within 8 blocks emits a ring and spray on each side offset by .45 body width. Sources: `ExtractPass.java:71`, `FaunaFlightParticleHelper.java:124`, `FaunaFlightParticleHelper.java:88`, `WaterSpray.java:45`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. The R02 art backlog assigns aquatic effects later, with no per-wing downwash rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Low wingbeats could reveal how close a pterosaur is to the water without hard-wiring a splash to every flap.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for wingbeat timing and water access to be known.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare paired beat events and an eight-block water height cutoff. Cap duplicates when both wings peak together.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B156. Visible exhalation in cold air

- Rows: 685–687 (3 rows).
- What it is: Cold breath requires snow-temperature conditions, a viewer within 48 blocks, no source fluid at the mouth and a body that is not underwater, and attack release/fire suppresses it. Breath cadence is 56 ticks calm, 34 sprinting/flying and 90 asleep, phase-offset by entity ID. Cold puffs emit once per resolved nose bone or twice at the fallback mouth, drift forward .045, start at alpha .32 and live 18–25 ticks. Sources: `ColdBreath.java:27`, `ColdBreath.java:29`, `ColdBreath.java:66`, `NoseRule.java:21`, `ColdBreath.java:48`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3/D500 puts foggy breath between the jaws. The art list names the foggy breath puff.
- Verdict on merit: **Nublar better**. Mouth-anchored cold breath makes the weather visible while preserving the dinosaur's actual muzzle shape.
- Ruling in the way: D500/D503 locate foggy breath at the opening between the jaws. D514 reserves the nostrils for a sneeze or snort. Keep the jaw origin for ordinary breath, since it matches the approved side view of the muzzle.
- Proposals:
  - a. **Already in the plan** — F2.3 plans cold breath for all six species. D500/D503 put it at the mouth opening. The donor nostril origin is not adopted.
  - b. **Improve** — Phase the first cold exhalation by entity ID, and compare 56 calm and 34 active ticks without changing D500's between-jaws location. Package: F2.3. At 100 animals: A local deadline per nearby animal. No server particles or synchronized herd-wide burst.
  - c. **Needs art** — Foggy breath puff, art list line 1438. The planned effect waits for its sprite.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B157. Sleeping nose bubbles and sleep cues

- Rows: 688, 689 (2 rows).
- What it is: Sleeping animals within 32 blocks schedule 1–3 nose emissions in the first 36 ticks of each ID-phased 90-tick cycle, switching the effect at a submerged nose. Sleep sprites swell, wobble and fade from 65% of their lifetime, with a separate submerged behavior. Sources: `SleepBubbles.java:32`, `SleepBubbles.java:79`, `SleepBubbleParticle.java:53`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 lists Zzz and sleep bubbles. Breathing underwater is a separate presentation choice.
- Verdict on merit: **Same**. A small intermittent sleep cue lets the keeper distinguish a resting animal from one stuck in its path.
- Ruling in the way: none. Keep the species sleep cues small enough to identify an individual in a group.
- Proposals:
  - a. **Already in the plan** — F2.3 already lists the localized Zzz and bubble effects. Use the species matrix.
  - b. **Needs art** — Zzz and sleeping-bubble sprites, art list F2.3 sleep-effect rows.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B158. Underwater exhalation bubbles

- Rows: 690 (1 row).
- What it is: Awake submerged noses emit 5–8 bubbles in the first 40% of the breath cycle within 32 blocks. This awake exhalation is separate from the sleeping bubble effect. Sources: `SwimBubbles.java:33`, `SwimBubbles.java:50`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02d under D484/D532. Mosasaurus needs free depth travel around or above obstacles and open water overhead. R02d already specifies a high-speed breach splash. Beta land animals use surface swimming under D382. F2.3's sleep sprites do not specify marine breath underwater.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A few bubbles can reveal the position of a submerged reptile without a marker visible through walls.
- Ruling in the way: D484 places Mosasaurus in R02d after Beta. Wait until a marine animal and its surfacing rhythm exist.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Compare 5–8 bubbles in the first 40% of the exhalation cycle to the actual surfacing schedule.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B159. Visible breathing and panting

- Rows: 691 (1 row).
- What it is: Resting chest motion can be authored into an idle clip, with no separate periodic breathing solver identified. One source of chest movement suffices when the authored idle already breathes. Sources: `BodyStyle.java:79`, `ColdBreath.java:27`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.2/F2.3 under D338/D342/D360. Breathing varies per animal, speeds up under one-third stamina and leaves planted feet still.
- Verdict on merit: **Nublar better**. Independent breathing reveals exhaustion without moving a planted foot or making an entire herd pant in unison.
- Ruling in the way: none. Keep the chest sway independent of the planted foot and each neighbour’s rhythm.
- Proposals:
  - a. **Already in the plan** — D338/D342/D360 already specify stamina-sensitive, independent breathing and prevent double movement.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

### B160. Hull wakes and entry/exit ripples

- Rows: 692–697 (6 rows).
- What it is: Within 96 blocks a moving hull cuts a wake for horizontal displacement strictly between .03 and 8 blocks, with width scaled to the body. Leaving the water can add one last radial impulse when the weighted motion exceeds .3. Water entry sprays when clamp(2.5 × absolute vertical speed + horizontal speed,0,2) exceeds .5, even with scalar speed below .5. Moving parts disturb the surface near their own contact and a slow first immersion still leaves a ring. Sources: `SwimWake.java:35`, `SwimWake.java:68`, `WaterSpray.java:45`, `SwimWake.java:79`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 backlog lines 4402–4405 and 4422–4424 specify water effects at crossing bones, sized by the speed of that bone, for legs, snout and tail.
- Verdict on merit: **Same**. Leg, snout and tail crossings already make speed-scaled ripples where the body meets the pond.
- Ruling in the way: none. Keep the existing per-bone crossings and remove only duplicate reports of the same contact.
- Proposals:
  - a. **Already in the plan** — F2.3 already specifies rings and ripples when a leg, snout or tail crosses the surface, with splash strength following bone speed. Use that rule for entry and exit.
  - b. **Improve** — Suppress repeat reports of the same bone crossing in one client tick, and preserve distinct crossings by different body parts. Package: F2.3. At 100 animals: One last-contact bit and tick per watched bone, read only for visible animals in water.
  - c. **Needs art** — Water ripples and splash ring, art list F2.3 lines 1468–1469.
- Cost and risk: At most one crossing event per animal/tick before the shared client limit, even when head, tail and feet enter together. No wave grid, persisted ripple or client-authoritative impact.

### B161. Low-flight surface disturbance

- Rows: 698–700 (3 rows).
- What it is: Low flight above .08 speed cuts successive surface points under 24 blocks apart, .9 body width across and up to .45 closeness-scaled depth. Hovering adds a radial disturbance every six ticks. Paired spray sheets begin at .45 reference speed, peak at 1.6 and add a central plume above 1, and wake spray caps at 24 and beat spray at 36. Sources: `FaunaFlightParticleHelper.java:45`, `FaunaFlightParticleHelper.java:66`, `WaterSpray.java:21`, `WaterSpray.java:45`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e has no hover-wash or paired spray-sheet thresholds.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Surface disturbance could show a flyer fishing just above a lake without confusing it with an animal actually swimming.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep this effect near actual over-water flight and outside ordinary paddock updates.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare low flight above 0.08 speed and hover impulses once per six ticks, with spray beginning at 0.45 reference speed.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B162. Wingtip trails

- Rows: 701, 702 (2 rows).
- What it is: Off the ground, with no acceleration, boost or dive braking, wingtips trail at ridden throttle or unridden speed ratio ≥.9, reaching full opacity at 1.3. Each wing stores at most 30 samples, one per tick, eases opacity .15 from a minimum .10 and draws a feathered .30-block ribbon with a draw-updated texture. Sources: `FaunaWingTrailManager.java:25`, `FaunaWingTrail.java:5`, `FaunaWingTrailManager.java:32`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. F2.3 uses air trails for strikes. No continuous pterosaur wingtip ribbons are specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A brief wingtip trace may clarify a high-speed turn, but permanent ribbons would hide the silhouette of a gliding animal.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Evaluate against the bird's profile and sky before authorizing another effect.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test a maximum thirty local samples per wing, clear on landing and compare with the unadorned glide.
  - b. **Needs art** — Wingtip trail ribbon for Pteranodon, if flight testing warrants it. Art list line 1454 covers arm and tail swipe trails only.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

### B163. Simulated waves, wet masks and shared budgets

- Rows: 703–710 (8 rows).
- What it is: Cosmetic wave tiles are keyed by chunk x/z and actual surface y on ordinary water, with 16-block tiles and 64×64 samples at quarter-block spacing. Three bordered 66×66 grids integrate eight-neighbour motion with damping .935 and speed .42, exchanging edge motion between neighbouring tiles. Quiet tiles sleep after 25 ticks, expire after 100 and clear on level unload. Wet exposure masks suppress covered surfaces and visible tiles share spray, upload and expiry budgets. Sources: `FaunaWaveManager.java:48`, `WaveConstants.java:4`, `WaveSimulationChunk.java:86`, `WaveSimulationChunk.java:151`, `FaunaWaveManager.java:60`, `LibraryClientEvents.java:100`.
- In the paper today: 3.5 Not taken: simulated water waves.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 plans sprites for local water motion and D69/D355 retain standard render types.
- Verdict on merit: **Nublar better**. A shared ripple budget and a wet-cell test keep a whole swimming herd affordable without a 66×66 simulation per active tile.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep the sprite policy, since a single pond can receive many contacts without needing a simulated surface grid.
- Proposals:
  - a. **Improve** — Reject ripple centres on dry or covered cells, share a 16-spray-per-tick client budget nearby, and expire idle effect records after 100 ticks. Package: F2.3. At 100 animals: At most 16 new spray particles per client tick for 100 swimmers. No per-chunk simulation grids.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B164. Particle batching and world cleanup

- Rows: 711, 712 (2 rows).
- What it is: The CPU simulates particle instances and the GPU draws quads using six texels/24 floats each, capped at 16,384 per batch with oldest-first eviction. Particle batches expire after 100 idle ticks and a lost anchor times out after 1,000 ms. Sources: `GpuParticles.java:245`, `GpuParticles.java:428`, `GpuParticles.java:52`, `GpuParticles.java:369`.
- In the paper today: 3.5 Not taken: GPU particles.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 uses standard particles. The paper excludes a custom GPU particle path.
- Verdict on merit: **Nublar better**. Vanilla particle batching preserves device support, and clearing stale emitters stops a deserted exhibit consuming client memory.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep standard particle materials and clear custom bookkeeping promptly.
- Proposals:
  - a. **Improve** — Expire idle records for the standard particle path after 100 ticks and clear all tracked emitters on client level change. Package: F2.3. At 100 animals: One expiry per active emitter, zero retained records after leaving a 100-animal enclosure.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B165. Multipart hit geometry, routing and ownership

- Rows: 713–718 (6 rows).
- What it is: A body binding declares named bones, tracked slots, rest offsets, stretch targets, dimensions, head flags, walkability and per-source damage multipliers. Hit damage goes to the parent through the struck bone, multiplied by base part damage and every matching damage-type resistance. A level index registers holders on entry/removal, tests their union before individual parts and can fall back to all parts on a count mismatch. Parts scale with the animal, forward interaction to one parent and are rebuilt exactly once on entity load. Sources: `BodyPlan.java:126`, `PartSpec.java:25`, `FaunaPartEntity.java:165`, `PartIndexed.java:3`, `PartIndex.java:38`.
- In the paper today: verdict row: Combat · P5 · C1 · design D7.
- What Nublar has for the same job: Planned in F2.1/F2.3. D335 ties a hit to the striking bone and authored frame. D403 gives the server the game-relevant pose and part positions. F2.1 part B defines 11–17 scaled parts per species, 1.5/1.25/1/1/0.5 damage for head/neck/torso/leg/tail, and a spatial part index with count reconciliation and owner cleanup (backlog lines 3685–3697, 3745–3753).
- Verdict on merit: **Nublar better**. A growing animal needs accurate body targets and one persistent health record whether struck on its head or tail.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep server parts on the body so attacks work even with no watching client.
- Proposals:
  - a. **Already in the plan** — F2.1 part B/D06/D434 and C1 carry scaled sections, interaction/damage forwarding, single ownership and indexed broad-phase lookup. The Nublar index uses section buckets rather than requiring a union test per parent.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

### B166. Standing on an animal’s back

- Rows: 719 (1 row).
- What it is: On grounded bodies a walkable part becomes collidable while a valid player is above it, with a 1-block lateral margin and 10-tick standing hold. The support is conditional on a player standing above a grounded walkable part. Sources: `FaunaMultipartComponent.java:173`, `FaunaPartEntity.java:132`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.1 hit parts accept hits and interaction, with no rule for standing on a dinosaur as a moving platform.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Standing on a broad back could make feeding platforms interesting, but trampling players with many overlapping pieces is unpredictable.
- Ruling in the way: none. Keep body sections targetable while evaluating whether a walkable back has a safe use.
- Proposals:
  - a. **Decision** — May a keeper stand on a stationary dinosaur's back? Today: F2.1 provides server hit parts, not walkable moving platforms. Options: Keep parts target-only, or admit a supported keeper with a short contact grace and limited push. Recommendation: Keep target-only parts outside D487. Seats give a predictable way to ride without a collision pass over 100 bodies. Package: F2.1 / D487 riding.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

### B167. Physical shove from overlapping parts

- Rows: 720 (1 row).
- What it is: Parts shove overlapping non-riders within a .2-block margin at up to .05 per horizontal component, once per nearby entity per pass. The system admits each nearby target at most once per pass even if it intersects several body sections. Sources: `FaunaMultipartComponent.java:231`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.1 has multipart damage routing, with no lateral shove law for each section.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A grazing sauropod pushing a keeper into a fence can be more frustrating than an ordinary collision with the body.
- Ruling in the way: none. Keep a multipart hit from turning one normal body collision into several pushes.
- Proposals:
  - a. **Decision** — Should individual body sections physically push keepers aside? Today: F2.1 specifies targetable parts without a per-part shove. Options: Use the normal body collision or one capped shove per target regardless of how many parts overlap. Recommendation: Keep ordinary collision until a tested paddock case needs deduplicated shoves. Do not apply a separate impulse for each leg. Package: F2.1.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

### B168. Hit-part authority, reporter election and fallback

- Rows: 721–725 (5 rows).
- What it is: A hitbox pass extracts final rendered slot positions, falling back from a missing bone to a preceding chain bone or the centre, with a separate muzzle fallback. Server elects the rider first, retains a reporter within 56 blocks, otherwise picks the nearest within 48 and discards old reports on handover. After more than 5 ticks without a current report the server uses rest offsets and weighted look along the chain, and clients also fall back after observation stops. The reporting client quantizes each slot to six bytes and can reposition server parts every entity tick. Sources: `HitboxPass.java:35`, `HitboxPass.java:84`, `ReporterElection.java:9`, `FaunaMultipartComponent.java:285`, `RestChain.java:13`, `PartReport.java:55`.
- In the paper today: verdict row: Combat · 3.5 Not taken: Hit parts placed from a client's rendered pose · C1.
- What Nublar has for the same job: Planned in F2.1/F2.3. D335 ties a hit to the striking bone and authored frame. D403 gives the server the game-relevant pose and part positions.
- Verdict on merit: **Nublar better**. A dinosaur behind a wall still needs correct hit locations, and trusting a viewer creates a multiplayer targeting exploit.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep the authoritative pose and supply a server fallback for a missing attachment.
- Proposals:
  - a. **Already in the plan** — D403 and F2.1 part B place hit parts on the server from baked body data even for unobserved animals and on load. No reporting client is required.
  - b. **Improve** — Resolve a missing optional hit locator to its nearest valid ancestor or the parent centre and record one warning per rig generation. Package: F2.1. At 100 animals: One precomputed fallback per part, no pose reports from 100 viewing clients or animals.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

### B169. Stuck arrows attached to the hit bone

- Rows: 726–728 (3 rows).
- What it is: A non-piercing arrow hit stores a bone and random seed, capped at 24 retained and excluding tridents. Each arrow is drawn on a repeatable area-weighted cube face, follows its normal and compensates for animal scale. Server arrow marks age out at intervals of 20 × max(1,30−count) ticks, with synced bone/seed independent of wounds. Sources: `StuckArrows.java:23`, `StuckArrows.java:70`, `StuckArrowLayer.java:61`, `StuckArrowLayer.java:126`, `StuckArrows.java:99`.
- In the paper today: verdict row: Are wounds shown on the body?
- What Nublar has for the same job: Planned in F2.6 with F2.1 parts and F2.3 limp clips. P5/design D7 slow a leg-wounded animal by 30% for about 2,400 ticks and cut the affected section’s strikes to 60%. Hatchlings and juveniles are exempt. The plan requires localized wounds and scars, with no retained arrow-on-bone list.
- Verdict on merit: **Theirs better**. A briefly retained arrow shows the keeper which body section was hit even before a lasting wound appears.
- Ruling in the way: none. Try the decided wound marks before adding separate arrow attachments.
- Proposals:
  - a. **Decision** — Should arrows remain visible on the dinosaur that was hit? Today: Design D7 and F2.2/D485 show wounds and scars. No bone-attached projectile marks are specified. Options: Use wounds alone or add bounded temporary arrow marks. Recommendation: Keep wounds alone for Beta. If tracking hits proves difficult, trial four local marks per animal before adopting a 24-arrow cap. Package: F2.2.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

### B170. Visible wounds and the keeper's injury readout

- Rows: 729, 730 (2 rows).
- What it is: The body renderer has no persistent blood or scar decal in the ten base species. Injury has a harmful status icon and the animal’s field-book page can display its weakened condition. Sources: `FaunaEffects.java:10`, `InjuryEffect.java:7`, `InjuryEffect.java:6`, `DragonPageSpread.java:445`.
- In the paper today: P5 · P13 · B2 · designs D6, D7 · verdict row: Are wounds shown on the body?
- What Nublar has for the same job: Planned in F2.6 with F2.1 parts and F2.3 limp clips. P5/design D7 slow a leg-wounded animal by 30% for about 2,400 ticks and cut the affected section’s strikes to 60%. Hatchlings and juveniles are exempt. F2.2 plans section-specific wound/scar markings. Design D6/B2 expose an animal's condition to its keeper. D485 caps fresh decals at eight and scars at eight per animal.
- Verdict on merit: **Nublar better**. A wound on the affected limb and a readable condition when it is out of view help the keeper decide which animal needs care.
- Ruling in the way: none. Preserve both the localized body mark and the readable condition on the park roster.
- Proposals:
  - a. **Already in the plan** — F2.2 and P5/design D7 already carry visible wounds, with P13/design D6 and B2 carrying the condition display.
  - b. **Needs art** — Body wound and scar decals. Art list lines 1443–1444 mark the bite, bruise and scratch wounds and healed bite/scratch marks missing.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

### B171. Projectile materials, billboards and effect curves

- Rows: 731, 733–737, 760 (7 rows).
- What it is: An attack definition selects a tagged render description and blend/material independently of damage delivery. A textured billboard faces the camera at configured size, texture and opacity. Per-emitter curves change size, tint, alpha or other declared visual values as particles age. The renderer can also draw cubes, rotated models and pixel quads. an independent arrow renderer chooses its texture. Sources: `RenderConfig.java:7`, `AttackRenderTypes.java:13`, `BillboardStrategy.java:16`, `BillboardRender.java:8`, `CurveSet.java:10`, `ProjectileRenderer.java:181`, `SimpleProjectileRenderer.java:9`.
- In the paper today: 3.5 Not taken: breath weapons (attack context) · P12 · design D13.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. F2.3/D504 specifies a ragged black glob, trailing flecks, radially scattered droplets and a spreading flat splat (backlog lines 4417–4421).
- Verdict on merit: **Nublar better**. A small readable blob and impact are enough to warn a keeper of venom, without a general-purpose projectile renderer.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Use a standard material so the spit remains visible on supported clients.
- Proposals:
  - a. **Already in the plan** — D504/F2.3 already specifies the glob, small trailing flecks and spreading impact using the standard particle system. A general render-strategy registry is unnecessary here.
  - b. **Needs art** — Dilophosaurus spit projectile blob and hit splash, art list lines 820–821.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B172. Branching lightning beam

- Rows: 732, 748 (2 rows).
- What it is: An electrical beam is built from seeded branching segments, reusing the strike through two ticks and drawing an outer glow and inner core. Skrill’s four-tick windup drives an electrical beam emitter every 5 ticks, distinct from its damage cadence. Sources: `BeamStrategy.java:8`, `LightningBoltRenderer.java:38`, `attacks/lightning_beam.json:emitters`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Nothing specified for this job. Dilophosaurus venom is a physical projectile, and no named dinosaur emits electricity.
- Verdict on merit: **No dinosaur use**. No park species has an electrical organ that produces a visible branching beam through the air.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Retain the exclusion because a natural venom projectile already meets the need for a ranged tell.
- Proposals:
  - a. **Not for Nublar** — Keep the electrical damage and branching beam out of the dinosaur attack roster.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B173. Replicating attack phases, projectiles and local impact effects

- Rows: 738–740 (3 rows).
- What it is: The server sends source ID, tick, attack phase, progress, mouth and direction for local effect replay, with attack definitions synchronized separately. Live projectiles synchronize attack/emitter/charge and save age, distance, bounce and alpha separately from the handler’s fuel and cooldown. Impact effects use a separate per-viewer network path, and one fully qualifying Fury impact requests 127 particles over nine emitters per viewer. Sources: `BreathEmitMessage.java:39`, `BreathReplay.java:15`, `AttackProjectileEntity.java:51`, `AttackProjectileEntity.java:473`, `AttackInvoker.java:139`, `attacks/fury_bolt.json:emitters`.
- In the paper today: P12 · I8 · design D13.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. F2.1 backlog lines 3754–3763 and F2.3 lines 4402–4411 replays ordinary cosmetics locally from synced state and clip events with no server packet per effect. I8 forbids a repeated hit after reload.
- Verdict on merit: **Theirs better**. Every keeper should see the same spit leave the jaws, and a reload should never cause another hit.
- Ruling in the way: none. Keep a confirmed server hit independent of the number of clients rendering the splash.
- Proposals:
  - a. **Already in the plan** — F2.3 already has observers replay local jaw effects from synchronized state and clip events. I8 covers reload safety on a live attack.
  - b. **Improve** — Deduplicate impact presentation by projectile identity and one impact sequence within the existing tracking event, and use the real projectile for damage. Package: F2.6/F2.3. At 100 animals: One local seen flag per visible projectile, zero additional packets per droplet.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

### B174. Flame, ring and unplayed particle assets

- Rows: 742, 746, 750, 751, 752 (5 rows).
- What it is: Nadder’s four-tick windup emits rapid spark billboards and small quads despite its primary’s beam name. Nightmare’s eight-tick windup emits a flame tongue, soot and embers. Unused as a shipped primary, a separate ring attack definition supplies its own emitters. Terror emits short flame sprites and Whispering Death uses charge/release rings. Sources: `attacks/precise_beam.json:emitters`, `attacks/standard_flame.json:emitters`, `attacks/wd_rings.json:emitters`, `fauna/species/whispering_death.json:identity.attack_id`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. The park's natural ranged equivalent is the Dilophosaurus spit.
- Verdict on merit: **No dinosaur use**. A dinosaur's warning display can be dramatic without inventing flame, charged plasma or rolling magma as anatomy.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Maintain the ruling for these attacks and use actual dinosaur displays for spectacle.
- Proposals:
  - a. **Not for Nublar** — Exclude flame jets and charge/release ring emitters from species attacks. The actual venom projectile already has its own timing.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B175. Rolling magma projectile

- Rows: 743 (1 row).
- What it is: Gronckle charges 40 ticks before a rolling magma model with ember trail and two burst sizes. Its ember trail and impact burst sizes accompany a physical rolling model. Sources: `attacks/magmaball.json:emitters`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. The natural dinosaur analogue is a short-lived venom glob, not a molten boulder.
- Verdict on merit: **No dinosaur use**. A rolling molten projectile cannot be produced by the jaws or digestive tract of a park dinosaur.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep this elemental weapon outside natural dinosaur combat.
- Proposals:
  - a. **Not for Nublar** — Omit rolling magma and its charging flare. Physical contact and spit already cover the applicable attacks.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B176. Persistent gas and ignition

- Rows: 744 (1 row).
- What it is: Zippleback’s gas sprites linger 300/400 ticks and its separate ignition state can clear a local cloud. The gas lifetime and ignition are independent of a direct projectile hit. Sources: `attacks/gas_breath.json:emitters`, `animation_bindings/hideous_zippleback.json:controllers.attack`.
- In the paper today: 3.5 Not taken: breath weapons · P12 · design D13.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. P12/design D13 cover a single animal's washable venom hit. There is no combustible cloud.
- Verdict on merit: **Nublar better**. A short venom splash leaves room to retreat or wash it off, whereas a 300–400-tick gas cloud can cover a whole feeder bay.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep the volatile cloud outside the park and the spitter's cue at its mouth.
- Proposals:
  - a. **Not for Nublar** — Do not transfer persistent ignitable gas, disc shots or drooling as a ranged attack. A normal mouth drip can use F2.3.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B177. Drool and disc projectile

- Rows: 745 (1 row).
- What it is: Hobgobbler’s eight-tick windup emits disc projectiles and source droplets, with a drool substitution in the attack binding. The source separates a drooling attack pose from the emitted disc. Sources: `attacks/flaming_drool.json:emitters`, `animation_bindings/hobgobbler.json:controllers.attack`.
- In the paper today: 3.5 Not taken: breath weapons · P12.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. F2.3 plans mouth drips and a single spitting species.
- Verdict on merit: **Nublar better**. Mouth droplets communicate feeding and venom without giving a second species a disc weapon.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep the natural spit and treat ordinary mouth drips as a local effect.
- Proposals:
  - a. **Not for Nublar** — Use the F2.3 drips when eating or drinking and omit the disc projectile.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B178. Charged plasma burst and shockwave

- Rows: 747 (1 row).
- What it is: Night Fury’s 40-tick charge launches a violet-white plasma projectile with burst, shockwave, sparks and smoke. The charged shot combines impact, sparks and smoke after its release. Sources: `attacks/fury_bolt.json:emitters`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. The closest game use is a visible windup for a venom shot.
- Verdict on merit: **No dinosaur use**. A natural dinosaur spit needs a visible windup, but has no source for a luminous plasma shockwave.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep the excluded plasma family and use the approved spit tell.
- Proposals:
  - a. **Not for Nublar** — Do not add plasma charge, shockwave and spark emitters to the natural spitter.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B179. Melee-only species omit ranged attacks

- Rows: 749 (1 row).
- What it is: Speed Stinger’s melee-only primary omits a ranged emitter. There is no obligatory projectile or emitter for a non-spitting animal. Sources: `fauna/species/speed_stinger.json:identity.attack_id`.
- In the paper today: P12 · design D13 (spitter only).
- What Nublar has for the same job: Planned in F2.1/F2.3. D335 ties a hit to the striking bone and authored frame. D403 gives the server the game-relevant pose and part positions. F2.3 lists the Dilophosaurus spit only for that species, with other animals using their own striking parts.
- Verdict on merit: **Same**. A grazing or biting animal should pay no bookkeeping cost for a weapon it cannot use.
- Ruling in the way: none. Keep emitter-free species completely outside the ranged attack path.
- Proposals:
  - a. **Already in the plan** — F2.3 species/effects table restricts the spit projectile to Dilophosaurus. D335 supplies ordinary strikes.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B180. Immolation coat and animated surface fire

- Rows: 753–755 (3 rows).
- What it is: Only Nightmare installs a default-off, synced immolation coat, and water extinguishes it, AI commitment lasts 60 ticks and cooldown 100. The fullbright coat mask and raised panels sample upward faces at 12% chance, catching up at most three missed ticks per draw. An eight-frame coat flame starts fullbright and returns to ordinary lighting after frame four, separate from server fire, damage and light. Sources: `MonstrousNightmareRenderer.java:11`, `SelfImmolationAbility.java:36`, `NightmareImmolationLayer.java:68`, `WornModels.java:14`, `JacketFlameParticle.java:39`, `ModParticles.java:12`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.2 has appearance layers and D355 supports glow, but no park species can ignite its own skin.
- Verdict on merit: **No dinosaur use**. Bioluminescent markings have a dinosaur-game use. A controlled flaming coat with contact damage does not.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep ordinary damage and cosmetic glow separate so a visible colour gene is safe to edit.
- Proposals:
  - a. **Not for Nublar** — Exclude self-ignition, contact damage and animated raised fire panels.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

### B181. Unwired Bedrock particle descriptions

- Rows: 756 (1 row).
- What it is: Fury charge/fire Bedrock particle descriptions exist as assets with no Java playback established in this trace. The charge and firing files exist, but no Java playback was established for this asset path. Sources: `particles/fury_charge.json:particle_effect.description`, `particles/fury_fire.json:particle_effect.description`.
- In the paper today: 3.5 Not taken: Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- What Nublar has for the same job: Nothing specified for this job. F2.3 has standard effects for named dinosaur actions, with no separate Bedrock particle player.
- Verdict on merit: **Nublar better**. Keeping a second particle format that no dinosaur action plays would add validation work without changing anything the keeper sees.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep usable particles in the supported presentation pipeline.
- Proposals:
  - a. **Not for Nublar** — Leave the unverified alternate asset path unused.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

### B182. Dyed plush animals and play objects

- Rows: 757, 758 (2 rows).
- What it is: Eight plush rigs use a lightweight axial-only body, and toys rotate and squash on render with width scaled by 1/√height scale. Plush skins cache dyed wool colours and a custom-named toy shows its name when targeted. Sources: `PlushKind.java:84`, `PlushRenderer.java:62`, `PlushTints.java:48`, `PlushRenderer.java:54`.
- In the paper today: §3.1 after B2: toys for young animals.
- What Nublar has for the same job: Nothing specified for this job. The decision paper §3.1 after B2 explicitly withheld toys for young animals because there is no toy model. F2.5/D107 already provides juvenile chase play.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A physical toy could give a juvenile a visible play object without requiring another playmate, at the cost of a model and an interaction.
- Ruling in the way: none. Assess one enrichment object against existing juvenile tag before commissioning a collectible series.
- Proposals:
  - a. **Decision** — Should a juvenile dinosaur be able to play with a keeper-placed toy? Today: F2.5/D107 and I7 give young animals tag; §3.1 withheld toy play because the model is missing. Options: Keep social tag alone, offer one simple toy, or add dyeable species plushes. Recommendation: Keep tag for Beta and test one washable toy only if solitary juveniles need enrichment. Dye and collectible variants can wait. Package: F2.5 park enrichment.
  - b. **Needs art** — One dinosaur-safe play-toy model. The paper after B2 explicitly records the missing model. The plan has no species plush model.
- Cost and risk: A toy costs no dinosaur AI tick in a herd of 100. Each visible toy would add one object draw and a bounded skin lookup. Save dye/name on the item and validate placement and pickup to avoid duplication.

### B183. Visiting trader's appearance

- Rows: 759 (1 row).
- What it is: The wandering Hooligan uses a custom trader skin. A separate skin identifies the travelling visitor. Sources: `HooliganDrifterRenderer.java:16`.
- In the paper today: P19 · design D13.
- What Nublar has for the same job: Planned in F4.1 with F1.12 under P19/design D13. The paleontologist makes one visit after a player’s first fossil to sell existing digsite maps.
- Verdict on merit: **Same**. A recognizably dressed paleontologist explains why the visitor sells maps to fossil sites.
- Ruling in the way: none. Use the paleontologist’s one-time visit and its existing map stock.
- Proposals:
  - a. **Already in the plan** — P19/design D13 carry the Nublar visitor. Use the approved paleontologist identity.
- Cost and risk: One visiting trader per qualifying player, independent of 100 park animals. One standard skin on the client. Save the visit flag server-side to prevent repeat map offers.

### B184. Inspecting one animal's pose and diagnostics

- Rows: 761–769 (9 rows).
- What it is: The client has a 1,500 ms snapshot window for a looked-at subject, but its mind-snapshot overlay lacks a regular sender in the studied release. A diagnostic renderer draws recorded foot targets and 12-segment wire spheres. An optional limb watch records the selected leg’s contact and joint readout. Watches can isolate torso, chain, grip or limb, compare pass inputs and outputs, and record only while active. the mind overlay lacks a regular sender. Sources: `FaunaDebugClient.java:13`, `LegReachDebugRenderer.java:42`, `LimbReadout.java:20`, `LimbWatch.java:26`, `WatchFiles.java:14`.
- In the paper today: I4 · design D6 (Debug Stick channel only).
- What Nublar has for the same job: Built in DebugStick for inspecting an animal. F2.1 and I4 plan additional selected-animal readings. The normal player sees plain reasons under P13/design D6. F2.1 already provides a selected behaviour readout. I4/design D6 specify the detection/reason diagnostics, not a limb witness recorder.
- Verdict on merit: **Theirs better**. A focused overlay helps a builder reproduce a sliding foot without recording a whole herd or exposing debug data to ordinary keepers.
- Ruling in the way: none. Keep the diagnostic recorder opt-in and limited to the selected animal.
- Proposals:
  - a. **Improve** — Select one animal and one pass, record at most 1,500 ms of target and solved positions, and show the input, pin and resulting joint only for the selected limb. Package: F2.1/F2.3 debug tools. At 100 animals: One short opt-in client buffer regardless of whether one or 100 animals are present.
- Cost and risk: One selected inspection or aggregate counters for 100 animals. Keep buffers capped and transient on the client, and require debug permission before exposing server readings.

### B185. Offline joint reach inspector

- Rows: 770 (1 row).
- What it is: Dead in the inspected Java path, a joint tool measures bind geometry, joint frames and reachable angular cones. This joint-cone and bind-frame measuring tool is dead in the inspected Java path. Sources: `JointMeasure.java:26`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.1/F2.2. D334 adapts the CHAOS leg solve, D381 samples actual collision tops and D393 reduces leg work beyond 32/48/64 blocks. The CHAOS port has a species leg recipe. There is no named offline joint-cone inspector.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A rig author can diagnose an impossible bend before tuning a live animal, but a new tool pays off only for repeated broken rigs.
- Ruling in the way: none. Do the reach check offline if more than one rig repeats the same defect.
- Proposals:
  - a. **Later** — F2.2 species rig authoring. Retain the one-joint bind-frame and reach-cone check for an offline rig test if a species repeatedly fails the standing pose.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

### B186. Render refusal reporting and per-pass counts

- Rows: 773, 774 (2 rows).
- What it is: Repeated draw refusals report a given reason once. The renderer counts camera- and shadow-pass submissions separately. Sources: `DrawRefusals.java:10`, `RenderPasses.java:3`.
- In the paper today: C3 (skin stress test only) · verdict row: Rendering.
- What Nublar has for the same job: Built in DebugStick for inspecting an animal. F2.1 and I4 plan additional selected-animal readings. The normal player sees plain reasons under P13/design D6. F2.3 already logs each missing bone or clip once (backlog lines 4137–4138). Other refusal reasons and separate shadow-pass counters are unspecified.
- Verdict on merit: **Theirs better**. Counting shadow and camera submissions separately exposes double work when a keeper looks across a crowded enclosure.
- Ruling in the way: none. Count shadow submissions separately so a standard-material fallback can be measured.
- Proposals:
  - a. **Improve** — Count camera and shadow submissions separately and log each distinct refusal once per asset reload, then clear both counters between captures. Package: F2.2 diagnostics. At 100 animals: Two aggregate client counters and a set of distinct reasons, never 100 identical warnings.
- Cost and risk: One selected inspection or aggregate counters for 100 animals. Keep buffers capped and transient on the client, and require debug permission before exposing server readings.

## Genetics, taming, combat, items, world and data

### G1. Anatomical appearance loci, masks and layer suppression

- **Rows:** 8–10, 598–620, 1984–2225, 2815–2819 (273).
- **What it is:** A species assigns mask and channel expression slots by body region and can suppress a layer entirely. Face and limb colours can share a locus without sharing the same mask. Mask count and channel count determine expression slots, with up to four colour channels per mask. The underscore template rows describe authoring examples and never create a live individual. [05 §2 Genome · SpeciesGeneticsConfig.java:109 · 05 §2 Genome · Locus.java:26 · 05 §2 Genome · fauna/genetics/whispering_death.json:disabled_layers]
- **In the paper today:** verdict row: “Can a survival player edit one animal's genes at a workstation?” (workstation access) · P16, design D13 (editable colour layers only).
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Nublar better. Editable layers and fixed anatomical colours give the breeder a predictable preview.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.2, feature-specs 2467–2479, gives Triceratops four horn sets and specifies fixed anatomy and species-specific editable layers — retain only layers the species actually has. (Take now row 10.)
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

### G2. Palette rarity pools and asset selection

- **Rows:** 1, 17–20, 1228–1342 (120).
- **What it is:** Biome pools choose a rarity tier, pick an asset within it and fall back when no eligible slot exists. Intentional duplicate entries can weight the outcome. A pool uses its first matching biome override, a facility unused by all ten shipped species. No shipped species uses the biome override. [05 §2 Genome · PalettePoolRegistry.java:57 · 05 §2 Genome · PalettePoolRegistry.java:97; SpeciesGeneticsConfigRegistry.java:6 · 05 §2 Genome · PalettePoolRegistry.java:97]
- **In the paper today:** P16, design D13 · verdict row: “Can one colour layer's draw follow another's?”
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Theirs better. A family and weighted pool can give fresh clones coherent colours while keeping each layer editable.
- **Ruling in the way:** P16/design D13 restricts correlated colours to unset layers on a new clone. Keep P16’s fresh-clone limit, since a new family draw must not erase an inherited or edited layer.
- **Proposals:**
  - **a. Improve** — Read repeated entries as explicit weights in eligible palette pools and pick 1 entry once when creating the appearance. Report an empty pool before accepting the pack. Package: F2.2 appearance. Cost at 100 animals: 100 fresh clones require 100 selections per affected pool — existing adults do no work.
- **Cost and risk:** One weighted draw per eligible pool at creation, zero rerolls for 100 adults. Clients receive the resolved appearance — duplicate asset entries can silently change odds.

### G3. Correlation between layers

- **Rows:** 11–14, 1343–1370 (32).
- **What it is:** A linkage group rolls its anchor once — each following layer reuses it, draws a related palette, or rolls independently. The first expressed member of a linkage group anchors later colour choices. [05 §2 Genome · GeneticsSpawner.java:300; LinkRule.java:11; LinkRuleRegistry.java:7; PaletteTaxonomyRegistry.java:10 · 05 §2 Genome · GeneticsSpawner.java:300]
- **In the paper today:** P16, design D13 · verdict row: “Can one colour layer's draw follow another's?”
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Same. Fresh-clone links already solve the colour clash without altering inherited edits.
- **Ruling in the way:** P16/design D13 restricts correlated colours to unset layers on a new clone. Keep P16’s fresh-clone limit, since a new family draw must not erase an inherited or edited layer.
- **Proposals:**
  - **a. Already in the plan** — F2.2 keeps existing layer edits and inherited colours — P16/design D13 is the separately approved fresh-clone extension.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

### G4. Species presets and behavioural variants

- **Rows:** 21–25, 1113, 1149, 1745, 1801–1802 (10).
- **What it is:** A named variant can replace both the appearance and gameplay profile. An ordinary animal can separately roll the same rare coat. Preset scores 100/90/85 for CON/PRW/VIG quantize to ranks 1/2/2 and resolve to 40/47.8/47.8 in this species. [05 §2 Genome · VariantGameplay.java:23; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Genome · fauna/genetics/nightfury.json:color_loci.b.pool.entries.VERY_RARE · 05 §2 Genome · GeneticsPreset.java:28]
- **In the paper today:** verdict row: “Individuality. Can inherited, editable genes change temper or rank?”
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Nublar better. Separating a coat from aggression keeps a rare-looking animal viable for peaceful exhibits.
- **Ruling in the way:** P25/design D5 limits unedited clone variation to ±5%. Keep the small clone spread, which preserves the usefulness of deliberately selecting and editing DNA.
- **Proposals:**
  - **a. Improve** — Check a preset at both gene-range endpoints and report the actual resulting value for each clamped or quantized input before publishing the profile. Package: F1.5 gene editing. Cost at 100 animals: Pack reload only, zero extra ticks or packets for 100 adults.
  - **b. Already in the plan** — F2.2, “Layers and colours,” defines albino/melanistic as tints, while F1.5 separately edits behaviour traits. A rare coat alone grants no aggression preset. (Take now row 22.)
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

### G5. Parental crossover and missing-locus fallback

- **Rows:** 26–28, 33, 1775, 3090 (6).
- **What it is:** The engine can take a maternal and paternal allele, honour a locked locus and substitute a fallback when a parent lacks an allele. The BoD offspring factory never makes a baby, so its crossover path is dead. Dead in BoD, crossover independently draws one allele per pair from each parent. [05 §2 Genome · GeneticsCrossover.java:31 · 05 §2 Genome · GeneticsCrossover.java:40 · 05 §2 Genome · DragonBase.java:307]
- **In the paper today:** verdict row: “Genetics. Does a baby inherit from both parents?” · verdict row: “Can a survival player edit one animal's genes at a workstation?”
- **What Nublar has for the same job:** Built Dinosaur.getBreedOffspring produces a live baby with the mother’s genes. F2.5 plans two-parent midpoint and spread for numerical traits and one-parent choice for categorical traits.
- **Verdict on merit:** Nublar better. Working lab and nest inheritance make selective breeding possible in survival.
- **Ruling in the way:** none. The implementation detail can be settled in F2.5 breeding within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — If one parent lacks a previously introduced optional locus, use the species default for that parental contribution exactly once when writing the offspring genome. Package: F2.5 breeding. Cost at 100 animals: At most one lookup per missing locus at conception among 100 adults — store only the offspring result.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

### G6. Eggs, juveniles and maturity

- **Rows:** 34, 236, 1776, 3106 (4).
- **What it is:** The final build treats its animals as adults — roost residence has no egg, nest-clutch or juvenile transition. Older egg text survives without a route to a hatchling. BoD 1.4.1 (7 November 2026): juvenile stages were removed. [05 §2 Genome · FaunaBase.java:4640 · 05 §2 Roosts, 06 §§2,4 · DragonBase.java:307 · 06 §9 history · FaunaBase.java:4640; 06 §9]
- **In the paper today:** verdict row: “Growth. Do animals grow up?” · verdict row: “Nesting. Do animals build nests and lay eggs?”
- **What Nublar has for the same job:** Built Dinosaur.getBreedOffspring and its growth stages produce a live stage-one baby from breeding — the current incubated egg yields an adult (paper verdict rows Growth/Nesting). F1.9/F2.5 plan hatchlings from eggs and guarded nests.
- **Verdict on merit:** Nublar better. Raising a hatchling makes guarding a nest and building a paddock meaningful.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F1.9 hatches a baby and F2.5 supplies breeding, guarded nests and growth — the studied build cannot produce those offspring.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

### G7. Stable animal genome and appearance storage

- **Rows:** 35–37, 862–863, 871, 881, 1764, 1834, 2795–2804, 3235–3237 (22).
- **What it is:** The saved record distinguishes allele pairs, the expression layout and the individual draws that selected a visible mask or colour. Packing an expression into four bits makes a large layout vulnerable to index aliasing. An appearance draw packs locus, four-bit expression index, side, dormancy and a 32-bit asset hash into eight bytes. [05 §2 Genome · PaletteDraws.java:171 · 05 §2 Genome · GenotypeRelayout.java:3 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · PaletteDraws.java:171; PaletteDraws.java:271]
- **In the paper today:** I8, P16, design D13.
- **What Nublar has for the same job:** Planned F1.5 and F2.2 (feature-specs, “Layers and colours”). The Sequencer edits traits and layer colours, and breeding passes parental looks to young.
- **Verdict on merit:** Same. An edited animal must retain the same expression after a resource update.
- **Ruling in the way:** none. The implementation detail can be settled in F2.2 appearance within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Version the expression map, check indexes 15 and 16 explicitly, and key saved colour draws by stable layer ID when repacking would change a live animal. Package: F2.2 appearance. Cost at 100 animals: One pass per affected genome on upgrade — zero steady-state work for 100 animals.
  - **b. Improve** — Build a generation trace only when diagnostics are enabled — at the normal setting allocate zero trace records per hatch. Package: F1.9 hatching. Cost at 100 animals: 100 hatches allocate zero traces — existing adults are untouched.
  - **c. Already in the plan** — F1.5, engineering-backlog 1557, requires validated edits to be saved in the genome — F2.2 shows that individual's genome. I8 separately extends this to changes of data and art. (Take now row 862.)
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

### G8. Individual skin composition and cache

- **Rows:** 38–39, 1163, 1759, 1815, 1960, 3107 (7).
- **What it is:** The client bakes a skin for an expressed genome, reuses it and invalidates the relevant cache on a resource reload. The skin cache aims for 64 and keeps entries still in use. [05 §2 Genome · GeneticsTextureCompositor.java:68 · 05 §2 Genome · GeneticsTextureCache.java:26; CacheEviction.java:9]
- **In the paper today:** verdict row: “Do creatures draw with no own shader?”
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Nublar better. A bounded skin cache serves 100 different individuals without requiring a custom graphics backend.
- **Ruling in the way:** D69/D355 retain ordinary rendering without a mod-specific shader. Keep the graphics rule, since the six-species park must remain usable on both loaders with ordinary rendering.
- **Proposals:**
  - **a. Already in the plan** — F2.2 and D69 use a CPU layer bake and per-entity skin cache. C3 adds the particular 100-distinct-skin stress case.
- **Cost and risk:** At 100 distinct skins the primary pressure is client cache or GPU memory — static resources need no animal tick or save. Bound client allocation and never accept appearance data as proof of a hit.

### G9. Combat aptitudes and conversion to physical stats

- **Rows:** 40–42, 44–45, 76–91, 621–630, 1432–1441, 1768–1770, 1959, 2775–2794, 3089 (66).
- **What it is:** Six paired aptitude ranks resolve into bounded species values. Curves translate them into health, protection, speeds, damage, stamina and regeneration — recalculation preserves the current health fraction. Aptitude is round(100 × (10 − mean rank)/9), using rank 5 when a rank is missing. [05 §2 Stat sheet · FaunaStatResolver.java:27 · 05 §2 Stat sheet · FaunaStatSheet.java:81 · 05 §2 Stat sheet · StatsComponent.java:49]
- **In the paper today:** verdict row: “Stats. Does species data set an animal's combat stats?”
- **What Nublar has for the same job:** Built SpeciesData (species-data-reference, stats) supplies maximum health and damage. Planned F1.5 bounds edits by DNA and species — P25/design D5 adds ±5% for unedited clones.
- **Verdict on merit:** Nublar better. Readable species baselines and small editable variation make lab outcomes easier to predict.
- **Ruling in the way:** P25/design D5 limits unedited clone variation to ±5%. Keep the small clone spread, which preserves the usefulness of deliberately selecting and editing DNA.
- **Proposals:**
  - **a. Improve** — On an accepted maximum-health change preserve the current health fraction once, with zero health remaining zero. Package: M0.B00 species data. Cost at 100 animals: At most 100 recalculations on reload — no new ticking or packets beyond changed health.
  - **b. Already in the plan** — F1.5, feature-specs 687, limits edits by DNA quality and species base (±10% at 70% DNA to ±30% at 100%) — P25 adds a distinct ±5% clone start range. (Take now row 42.)
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

### G10. Weight classes and body mass

- **Rows:** 46–47, 92–95, 345–346, 364, 3278–3345 (77).
- **What it is:** Five reference classes set starting masses — FAUNA scales an individual by size, while other entities use explicit species or tag records before a bounding-box fallback. Five weight classes assign masses of 10, 60, 900, 2400 and 8000. [05 §2 Stat sheet · fauna/physics.json:weight_classes · 05 §§1–2 Grip, 06 §5 · GripRules.java:47 · 05 §§1–2 Grip, 06 §5 · GripRules.java:63, fauna/grip.json:default_density]
- **In the paper today:** L3 (prey mass limit only).
- **What Nublar has for the same job:** Nothing in the species-data-reference defines body mass. Planned F2.1 has scaled body size — later L3/D532 mentions maximum prey mass without a species mass scale.
- **Verdict on merit:** Gap (Nublar has nothing for it). A common adult mass and growth scale would let different species interact without pair-specific tables.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep prey handling in D532 and specify mass before the first playable grab, since scale differences are central to the outcome.
- **Proposals:**
  - **a. Decision** — Should predators and prey have comparable body masses before an animal can carry another? Today: D532/L3 names a mass cutoff but gives no common mass calculation. Options: Use species-pair lists, five fixed masses, or per-species adult mass scaled by the cube of relative size. Recommendation: Use species adult mass and cubic growth scaling on grip attempts so a juvenile and adult can differ without two prey lists. Package: D532 prey handling.
  - **b. Later** — D532 prey handling. Compare the five reference masses (10, 60, 900, 2,400 and 8,000) against adult and juvenile envelopes before choosing any species mass.
- **Cost and risk:** Five class records or one shared lookup per species — at 100 animals evaluate only on growth or pickup. A client may display the result, but the server owns mass and eligibility.

### G11. Carrying capacity from mass and body plan

- **Rows:** 48–49, 99 (3).
- **What it is:** Carrying capacity is a comparison of payload mass with the carrier's own mass and lift factor. Passing the jaw-width test alone does not make a load flyable. Flight carrying capacity is mass times lift, giving 1080 for medium and 2400 for heavy carriers. [05 §2 Stat sheet · fauna/physics.json:body_plans · 05 §2 Stat sheet · GripComponent.java:411, GripRules.java:83]
- **In the paper today:** L3 (mass cutoff only).
- **What Nublar has for the same job:** L3/D532 is a later candidate with a prey-mass cutoff. There is no specified capacity formula or body-plan lift multiplier.
- **Verdict on merit:** Theirs better. Body-specific lift distinguishes a light flyer from a stocky land animal of the same mass.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep the D532 deferral and decide the lift calculation when the lead selects a real carrier.
- **Proposals:**
  - **a. Decision** — Should two dinosaurs of the same mass be allowed to carry different loads? Today: L3 names a maximum mass without assigning a lift factor. Options: Use mass alone, or mass times a body-plan lift factor. Recommendation: Use mass times lift for active aerial carriers only, since wing loading should limit flight separately from a ground jaw hold. Package: D532 with R02e Pteranodon.
- **Cost and risk:** Five class records or one shared lookup per species — at 100 animals evaluate only on growth or pickup. A client may display the result, but the server owns mass and eligibility.

### G12. Handling a moving load

- **Rows:** 50–58, 100, 362, 1848 (12).
- **What it is:** Payload divided by capacity feeds speed, turn authority, inertia, gravity, climb, dive and stall calculations. The source leaves ground speed unchanged. Loaded air and water speeds multiply by (1 + load) raised to minus nonnegative drag. [05 §2 Stat sheet · GripComponent.java:459 · 05 §2 Stat sheet · FaunaStatSheet.java:182]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later L3/D532 has an admission limit for carrying. There is no rule changing the carrier’s speed, climb, inertia or stall speed once loaded.
- **Verdict on merit:** Theirs better. A clearly slowing carrier gives the player a way to judge which prey it can transport safely.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep the D532 deferral and assess loaded movement separately from permission to grab.
- **Proposals:**
  - **a. Decision** — Should a carried animal slow its carrier after passing the pickup check? Today: L3 has a pickup cutoff and no loaded movement rule. Options: Keep unloaded movement, scale air and water speed only, or scale every gait and stall. Recommendation: Scale air and water speed by (1 + prey mass/capacity) to the power of minus drag — retain ground movement until ground drag is studied. Package: D532 prey handling.
- **Cost and risk:** At most 50 disjoint carrier/victim pairs among 100 animals. Recalculate the load ratio when mass or attachment changes — apply cached multipliers to normal motion and reject client-reported weights.

### G13. Species and individual letter grades

- **Rows:** 59–61 (3).
- **What it is:** The guide assigns the species a letter from its expected midrange and assigns an individual a letter from its current effective scores. Letter thresholds are S at 75, A at 60, B at 45, C at 30 and D below. [05 §2 Stat sheet · DragonStatGrader.java:11 · 05 §2 Stat sheet · DragonPageSpread.java:523]
- **In the paper today:** verdict row: “Can a survival player edit one animal's genes at a workstation?” (species grade) · verdict row: “Stats. Does species data set an animal's combat stats?”
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Nublar better. Gene values are actionable at a Sequencer, while a grade that also falls with injury obscures what offspring can inherit.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Already in the plan** — F1.5 exposes the edited gene value, and B1/design D9 carries the later observational account. An S-to-F grade is unnecessary for the Sequencer.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

### G14. Healing paid for from food

- **Rows:** 62–65 (4).
- **What it is:** Natural recovery adds exhaustion and food can go to recovery before it supplies ordinary nutrition, linking treatment to the feeding economy. Natural healing every 40 ticks scales with clamp((food−10)/90,0,1) and doubles in sleep. [05 §2 Stat sheet · FaunaNeedsSystem.java:167 · 05 §2 Stat sheet · FaunaNeedsSystem.java:111; Vitals.java:5]
- **In the paper today:** verdict row: “Needs. Do needs include thirst and a stress meter?”
- **What Nublar has for the same job:** Planned F2.4 and F3.3. Animals eat their species diet to meet hunger and use the paddock feeder. DinosaurFeederBlockEntity is the built feeder foundation.
- **Verdict on merit:** Nublar better. Feeder and hunger feedback are clearer when a meal and recovery can both be seen.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — Feeder and hunger feedback are clearer when a meal and recovery can both be seen.
- **Cost and risk:** At most 100 timed state updates per due interval, staggered by ID, with meters published on change. Save game-time deadlines and reject repeated feed or action credit.

### G15. Appetite, nutrition and exhaustion

- **Rows:** 66–69, 116, 859, 1479, 1771, 1814, 1932 (10).
- **What it is:** A fullness state, saturation, metabolism and exhaustion govern appetite and prey food yield — timers and the species diet control when the animal seeks another meal. Hunger starts at 70/100 and switches hunting on at 60 or below until full. [05 §2 Stat sheet · FaunaNeedsSystem.java:60 · 05 §2 Stat sheet · FaunaNeedsSystem.java:92 · 05 §2 Taming, 06 §§2,5 · FaunaBase.java:2469]
- **In the paper today:** verdict row: “Needs. Do needs include thirst and a stress meter?”
- **What Nublar has for the same job:** Built DinoNeedsUtils reads species needs, and DinosaurFeederBlockEntity is the feeder foundation. Planned F2.4/F3.3 adds the hunger, thirst, food selection and service rules for a paddock.
- **Verdict on merit:** Nublar better. Thirst and contentment as well as hunger give keepers several ways to diagnose a neglected paddock.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.4, feature-specs 2890–2939, accounts for hunger and thirst — F3.3 gives diet-specific feeders.
- **Cost and risk:** At most 100 timed state updates per due interval, staggered by ID, with meters published on change. Save game-time deadlines and reject repeated feed or action credit.

### G16. Stamina, fatigue and action spending

- **Rows:** 70–74, 860, 1478, 1839–1840 (9).
- **What it is:** Continuous exertion, a discrete action and awake fatigue draw on the same reserve. Recovery starts after a delay and clients see quantized values. A spend delays stamina recovery 40 ticks and continuous exhaustion extends the pause to 200. [05 §2 Stat sheet · FaunaStaminaSystem.java:38 · 05 §2 Stat sheet · FaunaStaminaSystem.java:81 · 05 §2 Stat sheet · FaunaStaminaSystem.java:125]
- **In the paper today:** verdict row: “Needs. Do needs include thirst and a stress meter?”
- **What Nublar has for the same job:** Built DinoNeedsUtils reads the nonnegative species energy maximum (species-data-reference line 27). F2.4 plans exertion and recharge by activity — the 40/200-tick recovery pause is not specified.
- **Verdict on merit:** Theirs better. A single authoritative reserve prevents an empty animal from immediately repeating an expensive move.
- **Ruling in the way:** none. Keep this with F2.4 needs so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F2.4 needs. Compare recovery at 40 and 200 ticks after an exhausting action against the species’ existing energy curve before authoring action costs.
- **Cost and risk:** At most 100 timed state updates per due interval, staggered by ID, with meters published on change. Save game-time deadlines and reject repeated feed or action credit.

### G17. Host physics sheet and safe reload

- **Rows:** 75, 1108, 1154 (3).
- **What it is:** A single host sheet defines movement, weight classes, body plans and stat curves. Species select profiles, and the loader retains the last valid physics table on malformed input. One host-wide physics sheet supplies shared movement coefficients, weight classes, body plans and aptitude curves, which individual species select by name. [05 §2 Stat sheet, pack authoring and shipped physics · PhysicsSheetLoader.java:41; PhysicsSheet.java:38; fauna/physics.json:weight_classes; fauna/physics.json:body_plans · 05 §2 Pack authoring, 06 §8 · PhysicsSheetLoader.java:65; SpecReader.java:9]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built SpeciesData and SpeciesReloadListener validate per-species values (M0.B00), with a built-in fallback. There is no host-wide movement sheet with last-good atomic reload.
- **Verdict on merit:** Theirs better. Testing shared movement coefficients once can keep ten species from acquiring incompatible movement rules.
- **Ruling in the way:** none. The implementation detail can be settled in R02d/R02e movement data within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Parse all sections of a movement profile before replacing the last valid profile, and retain that profile on one malformed field. Package: R02d/R02e movement data. Cost at 100 animals: One extra temporary table on pack reload and no extra animal ticks.
- **Cost and risk:** One validated table per loaded host, with one temporary table during reload. All 100 animals read shared values — no per-animal copies or mandatory save migration.

### G18. Wild requests and readable prompts

- **Rows:** 102–105, 126–128, 745–746, 1407–1408, 1411, 1413, 1416, 1419, 1421, 1424, 1427, 1430, 1476, 3091–3093, 3243 (24).
- **What it is:** A calm wild animal offers a species-appropriate request to a particular person, waits for a response and expires it — unrequested actions pay less. An unanswered request expires after 1200 ticks. [05 §2 Taming, 06 §§2,5 · Courtship.java:378; DragonChecks.java:8; 06 §9 BoD 1.4.1, 2026-11-07 · 05 §2 Taming, 06 §§2,5 · Courtship.java:403]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels · P13, design D6 · verdict row: “Taming. Does winning trust go through stages with species requests?” · verdict row: “Readable behaviour. Can a player see what a wild animal wants, or why to wait?”
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Nublar better. A visible care reason teaches a keeper what to do without making a request ladder the route into the park.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Already in the plan** — F2.6, feature-specs 3167–3193, uses calm proximity and hungry hand-feeding. P13/design D6 carries the separate one-line refusal reason.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G19. Quiet approach, company and care credit

- **Rows:** 106, 109–111, 129–133, 1475, 3094–3096 (13).
- **What it is:** Approaching quietly, staying, and walking together can pay familiarity. Saturation, temperament, harm and visible weapons change whether that time counts. Repetition saturates at .8, clears below .35 and decays with a 1200-tick half-life. [05 §2 Taming, 06 §§2,5 · CourtshipTuning.java:17 · 05 §2 Taming, 06 §§2,5 · Courtship.java:718]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels · verdict row: “Taming. Does winning trust go through stages with species requests?”
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Nublar better. Quiet proximity already rewards a keeper doing other work in the paddock.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Already in the plan** — F2.6, feature-specs 3188–3193, gives +1 trust per minute within 16 blocks for a calm animal.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G20. Hoard gifts and giver credit

- **Rows:** 112, 1377, 1387, 1391, 1395, 1402, 1406, 1449 (8).
- **What it is:** A pack can assign a species a hoard item and credit the giver according to the gift payoff. What counts as treasure varies between species. Gifting improves liking using like 0.16. [05 §2 Taming, 06 §§2,5 · Courtship.java:464 · 05 §2 Species phenotype, 06 §3 · fauna/species/nightfury.json:identity.hoard_item · 05 §2 Mind, acts · fauna/mind.json:acts.gift]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels (gift as a request).
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Nublar better. Regular care is a better park trust signal than accumulating minerals an animal wants to hoard.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Not for Nublar** — Leave hoarded minerals out of taming. An easy-to-mine favourite would replace ordinary enclosure care with bulk ore delivery.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G21. Hand feeding, favourites, treats and dropped food

- **Rows:** 108, 117–125, 861, 1371–1376, 1378–1386, 1388–1390, 1392–1394, 1396–1401, 1403–1405, 1447, 1878, 3097, 3245 (45).
- **What it is:** Animals distinguish disliked, staple, favourite and treat items, and recognize a thrower with reduced credit — a successful offer and actual nutrition are separate checks. A favourite gives 1.5 times the care reward. [05 §2 Taming, 06 §§2,5 · DragonBase.java:339, DragonBase.java:433; RefusalTelegraph.java:9 · 05 §2 Taming, 06 §§2,5 · CourtshipTuning.java:38]
- **In the paper today:** P6, P13, design D6 · verdict row: “Taming. Does winning trust go through stages with species requests?”
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Same. The favourite and treat multipliers give keepers a reason to learn individual diet preferences.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Decision** — Can a keeper earn food trust from an item that has no nutritional value? Today: P6 multiplies a qualifying hand feed — F2.6 gates feeding on hunger and cooldown. Options: Treat every accepted item as food, or require positive species nutrition before paying food trust. Recommendation: Require positive species-defined nutrition for food trust so an inert pack item cannot farm hearts or bond. Package: F2.6 taming.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G22. Fear of confinement

- **Rows:** 134 (1).
- **What it is:** Confinement can prevent a wild animal from accepting care even if the keeper offers a preferred interaction. Confining a wild animal can suppress care credit. [05 §2 Taming, 06 §§2,5 · Courtship.java:658; 06 §9 BoD 1.4.1, 2026-11-07]
- **In the paper today:** 3.5 Confinement fear and breaking out of a pen.
- **What Nublar has for the same job:** Planned F2.5. Ranked herds travel together, protect young and use group and species limits — D165/D166 exclude fixed home territories and turf wars.
- **Verdict on merit:** Nublar better. An adequate powered paddock should be a viable habitat for a large herd.
- **Ruling in the way:** D536 keeps fence behaviour under the park containment rules. Keep the containment rule, since a keeper should be able to predict whether an occupied paddock is secure.
- **Proposals:**
  - **a. Not for Nublar** — An adequate powered paddock should be a viable habitat for a large herd.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G23. Invitation tag and exchanging the chase

- **Rows:** 135–137, 1460, 1463 (5).
- **What it is:** An invitation turns following into a timed chase between one keeper and one animal, with catches and a defined end. Follow becomes a tag invitation with a retreat about 3.75 times reach and two 20-tick pauses. [05 §2 Taming, 06 §§2,5 · Play.java:145 · 05 §2 Taming, 06 §§2,5 · Courtship.java:728]
- **In the paper today:** I7 · verdict row: “Does the young animals' tag game say when roles swap and when the next catch counts?”
- **What Nublar has for the same job:** Planned F2.5. Ranked herds travel together, protect young and use group and species limits — D165/D166 exclude fixed home territories and turf wars.
- **Verdict on merit:** Nublar better. Young herd mates playing bring life to the enclosure without requiring repeated keeper chases.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D107/F2.5 already includes juvenile chase play. I7 supplies the role swap and catch interval, so no new keeper-tag minigame is needed.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G24. Friendly sparring with a keeper

- **Rows:** 138–141, 276, 1461 (6).
- **What it is:** A crouch signal starts a friendly duel — spacing, counted hits and a separate friendly damage path distinguish it from a real attack. Three crouches in 30 ticks accept an existing invitation. [05 §2 Taming, 06 §§2,5 · PlayBow.java:20 · 05 §2 Taming, 06 §§2,5 · Knowledge.java:908, Courtship.java:728]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** D163/F2.6 covers calm taming, and P1a/design D1 deducts 20 trust for a hit by the keeper. Nothing defines an agreed friendly bout or exempts a keeper’s sparring blow.
- **Verdict on merit:** Gap (Nublar has nothing for it). Friendly practice could animate a tame, but distinguishing a permitted blow from abuse would complicate fear and trust.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Not for Nublar** — Friendly practice could animate a tame, but distinguishing a permitted blow from abuse would complicate fear and trust.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G25. Held touch, brushing and gesture feedback

- **Rows:** 107, 142–146, 831–832, 837, 1185, 1409, 1412, 1414, 1418, 1422, 1426, 1428, 1464, 1877, 1944, 3199–3206, 3250 (29).
- **What it is:** A raised hand or brush performs a visible gesture checked against posture and mood — the brush repeats and submits a care event. A raised empty hand becomes visible within 32 blocks after ten held ticks. The brush hook pays a gift event — its configured 40-point value is unused. [05 §2 Taming, 06 §§2,5 · PettingComponent.java:40; HeldUse.java:12; HoldMark.java:3; PetTuning.java:3 · 05 §2 Taming, 06 §§2,5 · TamingInteractionHandler.java:115 · 05 §2 Taming, 06 §§2,5 · SpeciesChannelInteractionHandler.java:47]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels (touch as a request only).
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder. There is no planned held touch, brushing and gesture feedback system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A calm animal acknowledging a brush gives keepers a close-up interaction between feeds.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep D163/D286/D495 for trust, and consider a separate cosmetic grooming response with no payout.
- **Proposals:**
  - **a. Decision** — Should calm tames respond to a brush between feedings? Today: F2.6 grants trust for proximity and eligible food — there is no grooming action. Options: Add a cosmetic response, award trust, or keep feeding alone. Recommendation: Allow one cosmetic acknowledgement per 40 ticks, with no trust or food gained, to give keepers a quiet hands-on interaction. Package: F2.6 taming.
  - **b. Needs art** — A keeper brush-contact response clip for the chosen pilot dinosaur — the Art list has no species grooming-response clip. Gate the visible response on that clip.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G26. Shearing, regrowth and scale drops

- **Rows:** 147–151, 657–666, 875, 1861, 1879, 1982 (19).
- **What it is:** An owner consumes tool durability to collect species scales, then waits for regrowth. Drops can also serve as coloured decorative blocks. Each successful shearing costs 28–36 points of tool durability. [05 §2 Taming, 06 §§2,5 · ShearingComponent.java:39; ShearingInteractionHandler.java:12 · 05 §2 Taming, 06 §§2,5 · ShearingComponent.java:50]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** F2.1 plans meat, tissue, fresh bones and three named special drops on harvest. Nothing specifies keeper shearing, a renewable scale drop or regrowth.
- **Verdict on merit:** Gap (Nublar has nothing for it). Collecting renewable shed material gives an exhibit a product, but repeated shearing of intact scales lacks a good husbandry basis.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — Collecting renewable shed material gives an exhibit a product, but repeated shearing of intact scales lacks a good husbandry basis.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G27. Mount trial, struggle inputs and assistance

- **Rows:** 152–160, 163, 711, 767–770, 792, 835, 838, 876, 889, 1829, 1855–1856, 1860, 3207–3229, 3251 (48).
- **What it is:** A rideable adult tests the player's directional inputs against a drifting cursor and spirit meter. Fierceness adds timed presses — unrideable species use a different adoption route and the legacy ritual path is bypassed. The server drifts a cursor from radius .3 with outward bias .7 and directional taps of .13. [05 §2 Taming, 06 §5 · TameCircleQte.java:47 · 05 §2 Taming, 06 §5 · TameCircleQte.java:125]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels.
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Nublar better. Feeding and familiar presence suit a park better than breaking every adult through an action minigame.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Not for Nublar** — Feeding and familiar presence suit a park better than breaking every adult through an action minigame.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G28. Adoption, giving and release

- **Rows:** 161–162, 574–576 (5).
- **What it is:** Adoption records the owner, while estrangement can remove equipment — the book allows release, handover to a nearby player and renaming. An owner can release a tame in range of 12 blocks and drop its gear. [05 §2 Taming, 06 §5 · FaunaBase.java:4705 · 06 §§1,2,6 · ReleaseDragonMessage.java:29 · 06 §§1,2,6 · GiveDragonMessage.java:32]
- **In the paper today:** P17, design D11 · verdict row: “Server authority. Does a command to a tamed animal check its owner?”
- **What Nublar has for the same job:** Planned F2.6, P17/design D11. A tame has one owner who can give it to a nearby keeper or release it.
- **Verdict on merit:** Nublar better. Checking the owner at the server prevents a visitor taking another player’s animal.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.6 checks sender against owner UUID and range, with at most one command packet per player per tick (engineering-backlog 5611). P17/design D11 adds give and release. (Take now row 161.)
- **Cost and risk:** The server resolves the owner and the addressed animals per command — an uncapped group order could address all 100 at once. Save ownership or binding, and reject stale, remote and duplicate requests.

### G29. Bond ranks and gated perks

- **Rows:** 164–169, 172, 174, 176, 560 (10).
- **What it is:** Care accumulates across ten bond ranks. Orders, recall range, book disclosures, secondary attacks, cargo, targeting, assistance, scavenging and rescue unlock at different ranks — rank eight has no dedicated perk. Bond gains 105 times credited payment weighted by familiarity, capped at 1000. [05 §2 Taming, 06 §5 · Knowledge.java:346 · 05 §2 Taming, 06 §5 · SocialBookTuning.java:31; 06 §9 BoD 1.4.1, 2026-11-07 · 05 §2 Taming, 06 §5 · BondingThreshold.java:5]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels.
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Nublar better. Ten ranks would put too much of the park behind one animal’s care grind.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Not for Nublar** — Ten ranks would put too much of the park behind one animal’s care grind.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G30. Owner commands, modifiers and order wheel

- **Rows:** 177–182, 184–185, 830, 833, 854, 1809–1810 (13).
- **What it is:** The stance wheel selects Stay, Follow or Free — a remembered modifier distinguishes resting, guarding, trailing, heeling or roaming. Sneak-use cycles Stay, Follow and Free on an owned animal. [05 §2 Orders, 06 §§4–6 · CommandWheelInputHandler.java:36 · 05 §2 Orders, 06 §§4–6 · CommandComponent.java:62 · 05 §2 Orders, 06 §§4–6 · CommandWheelScreen.java:15; CardRenderer.java:6; Modifier.java:3]
- **In the paper today:** P13, design D6 · verdict row: “Does an order pass or fail against the animal's current compliance?”
- **What Nublar has for the same job:** Planned F2.0/F2.6, D496. A tame takes follow, stay or defend from the owner — D6 supplies a visible reason for the current order state.
- **Verdict on merit:** Nublar better. Three plain orders fit occasional animal handling and are easy to read in a busy enclosure.
- **Ruling in the way:** D496 retains three owner commands. Keep the three basic orders — an additional input mode needs a distinct handling job.
- **Proposals:**
  - **a. Already in the plan** — D496/F2.6 gives the owner follow, stay and defend — use P13/design D6 for the explanation when one cannot be performed.
- **Cost and risk:** The server resolves the owner and the addressed animals per command — an uncapped group order could address all 100 at once. Save ownership or binding, and reject stale, remote and duplicate requests.

### G31. Graded obedience and refusal

- **Rows:** 186–192, 867, 1477 (9).
- **What it is:** The demand of an order is weighed against individual compliance, needs, mood and absence, then a refusal delay blocks immediate retries. Steadiness and sympathy give compliance a base of .15+.15×steadiness+.1×sympathy. [05 §2 Orders, 06 §§4–6 · Compliance.java:10 · 05 §2 Orders, 06 §§4–6 · Obedience.java:101 · 05 §2 Orders, 06 §§4–6 · CommandComponent.java:252]
- **In the paper today:** 3.5 Graded obedience · P13, design D6 · verdict row: “Does an order pass or fail against the animal's current compliance?”
- **What Nublar has for the same job:** Planned F2.0/F2.6, D496. A tame takes follow, stay or defend from the owner — D6 supplies a visible reason for the current order state.
- **Verdict on merit:** Nublar better. An explainable blocked order helps a keeper correct the cause rather than reroll compliance.
- **Ruling in the way:** D496 retains three owner commands. Keep the three basic orders — an additional input mode needs a distinct handling job.
- **Proposals:**
  - **a. Not for Nublar** — An explainable blocked order helps a keeper correct the cause rather than reroll compliance.
- **Cost and risk:** The server resolves the owner and the addressed animals per command — an uncapped group order could address all 100 at once. Save ownership or binding, and reject stale, remote and duplicate requests.

### G32. Selecting animals and issuing group staff orders

- **Rows:** 193–205, 405, 1822, 1824, 1969 (17).
- **What it is:** Binding selects an owned group. Tap versus hold and aiming at empty space, a block, a mob or a roost determine whether it moves, stays, attacks or returns home. Staff clicks under ten ticks and holds of at least ten ticks issue different orders with a 20-tick cooldown. [05 §2 Orders, 06 §§4–6 · RattlestaffItem.java:345 · 05 §2 Orders, 06 §§4–6 · RattlestaffItem.java:100 · 05 §2 Orders, 06 §§4–6 · RattlestaffItem.java:300]
- **In the paper today:** P17, design D11 (separate input needed for a point order · group selection is open).
- **What Nublar has for the same job:** D496/F2.6 defines follow, stay and defend for an owned individual. P17/design D11 separates point input from giving/release. Nothing authorizes multiselect, remote group attacks or group destinations.
- **Verdict on merit:** Gap (Nublar has nothing for it). Choosing several animals would shorten moves between paddocks, although group attack orders create a combat incentive.
- **Ruling in the way:** D496 retains three owner commands. Re-open only group selection and movement, because it could reduce repeated handling during a paddock transfer.
- **Proposals:**
  - **a. Decision** — Should one keeper order several selected animals to move together? Today: D496 offers three owner orders per animal — B2 is a roster, without a mass command. Options: Keep individual orders, add a group move, or include group attack orders. Recommendation: Trial one owner-only group move with at most eight animals and no attack target so moving a small group does not become a combat shortcut. Package: F2.6 handling.
- **Cost and risk:** A proposed selection of eight bounds a click to eight owner checks and at most eight queued moves. No herd scan for idle keepers — reject other owners, stale UUIDs and repeated attack inputs.

### G33. Binding, recalling and storing one animal

- **Rows:** 206–209, 213, 368 (6).
- **What it is:** A dyed whistle remembers one owner-bound animal, checks sky and dimension, and calls a nearby animal into Follow — distant storage has its own release system below. A whistle works under open sky in the Overworld with a 100-tick cooldown. [05 §2 Orders, 06 §§4–6 · DragonWhistleItem.java:64, data/minecraft/tags/item/dyeable.json:values · 05 §2 Orders, 06 §§4–6 · DragonWhistleItem.java:117 · 05 §2 Orders, 06 §§4–6 · WhistleStable.java:120]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage.
- **What Nublar has for the same job:** Planned F2.6, P17/design D11. A tame has one owner who can give it to a nearby keeper or release it.
- **Verdict on merit:** Nublar better. Physical movement and a secure enclosure preserve the value of gates and park transport.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.5 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Not for Nublar** — Physical movement and a secure enclosure preserve the value of gates and park transport.
- **Cost and risk:** The server resolves the owner and the addressed animals per command — an uncapped group order could address all 100 at once. Save ownership or binding, and reject stale, remote and duplicate requests.

### G34. Claiming a multi-block roost and tracking tenants

- **Rows:** 214–217, 221–224, 238–239, 406, 873–874, 3191–3198 (21).
- **What it is:** A dragon checks eligible controllers, joins compatible residents and heartbeats its tenancy. The world controller and the resident each persist their side, with migration for old single-occupant saves. The animal checks at most four candidate POIs within eight blocks every 20 ticks staggered by animal. [05 §2 Roosts, 06 §§2,4 · RoostTenancyComponent.java:54; Roosts.java:14; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Roosts, 06 §§2,4 · RoostNetwork.java:21, RoostTuning.java:4; RoostBlock.java:22 · 05 §2 Roosts, 06 §§2,4 · RoostTuning.java:4]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage · verdict row: “Nesting. Do animals build nests and lay eggs?”
- **What Nublar has for the same job:** Planned F2.5 gives local-material nests, eggs and guarding. No controller claims residents or keeps a tenant list — D165/D166 exclude territorial homes.
- **Verdict on merit:** Nublar better. A breeding nest already gives the herd a place to protect while leaving its members free to travel.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.5 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Not for Nublar** — A breeding nest already gives the herd a place to protect while leaving its members free to travel.
- **Cost and risk:** A naive 100 residents checking four candidates costs 400 candidate checks per scheduled round. Cache claims and reconcile both saved sides before counting a resident twice.

### G35. Roost module API and effective capacity

- **Rows:** 218–220, 237, 3234 (5).
- **What it is:** A connected controller passes a capacity through ordered habitat modules — admission checks can reject a host or cap residents. Duplicate module IDs are rejected. Capacity starts at blocks plus one, so a nine-block site holds ten before modules modify it. [05 §2 Roosts, 06 §§2,4 · RoostBlockEntity.java:170; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Roosts, 06 §§2,4 · RoostBlockEntity.java:170; RoostModule.java:13 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · RoostBlockEntity.java:47]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** Gap (Nublar has nothing for it). Composable habitat limits would be useful for exhibit design only if the park later measures enclosure suitability.
- **Ruling in the way:** none. Keep this with Post-Beta F3.1 enclosure design so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — Post-Beta F3.1 enclosure design. Carry the nine-block example with base capacity ten as a stress case only if the park later has modular enclosure capacity — do not limit ordinary paddocks to ten adults.
- **Cost and risk:** At nine connected controller blocks the unmodified source site holds ten. Calculate admission on entry/module edit — 100 animals outside the site add zero module ticks.

### G36. Animal-made scale piles and occupancy decoration

- **Rows:** 227–228, 449–459, 667–676, 1115 (24).
- **What it is:** A successful claim decorates the site with species-coloured scale piles. Individual pile layers determine the visible depth and what the block can drop. A claim tries two to six scale piles, capped at six existing piles, in a ±15 horizontal and ±6 vertical box. [05 §2 Roosts, 06 §§2,4 · ScaleDecorationModule.java:27 · 05 §2 Roosts, 06 §§2,4 · ScaleDecorationModule.java:74]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.5 builds and guards nests from local blocks. Nothing supplies a species-coloured dropped material that a resident places near its sleeping site.
- **Verdict on merit:** Gap (Nublar has nothing for it). A visible sign of occupancy would help visitors recognise a used nesting ground.
- **Ruling in the way:** none. Keep this with F2.5 nesting so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F2.5 nesting. If a nest gains visible occupancy clues, trial one local sign per occupied site and clean it up when the last animal leaves — use the source pile range of one to four as a comparison.
  - **b. Needs art** — One to four piled shed-scute stages for the chosen dinosaur, if the nesting team selects shed material. The Art list has no shed-scute pile — visible occupancy dressing waits for that asset.
- **Cost and risk:** A claim, bed search or footprint can inspect many blocks — stagger work for 100 residents and cache the result. Save the controller and resident IDs — confirm occupancy on load before awarding capacity.

### G37. Finding shelter and remembering a bed

- **Rows:** 229–235, 1811, 3099–3100 (10).
- **What it is:** An animal tests local cover, occasionally searches a wider area for a better bed and remembers its source and quality — exhaustion or a stay command can override that choice. An animal samples overhead cover at its current position every 100 ticks. The bed codec has no live save caller, so the remembered shelter is not restored from disk. [05 §2 Roosts, 06 §§2,4 · Bedding.java:72 · 05 §2 Roosts, 06 §§2,4 · Bedding.java:97 · 05 §2 Genome, Stat sheet, Taming and Roosts; 06 §§2–6 · Bedding.java:97; ShelterProbe.java:132]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.5, “Breeding and nests.” Mates lay eggs in a nest and guard their young — the resting gap is 0.5 block on the scaled body.
- **Verdict on merit:** Theirs better. Shelter-aware bedding makes a roofed enclosure useful even outside breeding season.
- **Ruling in the way:** none. Resolve the open gameplay choice in F2.4 needs before assigning implementation.
- **Proposals:**
  - **a. Decision** — Should roof cover affect where a tired dinosaur lies down? Today: F2.4 defines fatigue and sleep and F2.5 defines rest spacing — there is no scored shelter choice. Options: Sleep at the current viable spot or prefer a nearby covered spot. Recommendation: Prefer cover only among already reachable resting spots at a scheduled rest, with no additional path search for every sleepy herd member. Package: F2.4 needs.
  - **b. Already in the plan** — F2.5 keeps the existing 0.5-block rest spacing, cited in §3.5. Shelter preference is the distinct decision in this block.
- **Cost and risk:** At the source’s 100-tick local check, 100 staggered residents average one cover sample per tick. Wider searches are more expensive — keep them on rest transitions and do not force chunk loads.

### G38. Wild encounter selection and habitat filters

- **Rows:** 240–244, 258–259, 890–981, 1104, 1121, 1124, 1160–1161, 1215, 1227, 1516, 1880–1887, 1893–1899, 1931, 1973–1974, 3244, 3253, 3346–3365 (147).
- **What it is:** A host pass chooses eligible loaded terrain and applies per-species biome, time, moon, weather, structure, group and nearby-block predicates — a lightning event is a separate entry. The engine runs host spawn passes on a hash-staggered 1200-tick interval while mob spawning is enabled. [05 §2 Wild population · FaunaSpawner.java:42 · 05 §2 Wild population · SpawnRule.java:149, FaunaSpawner.java:238; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Spawn; 06 §3 species Table B · spawn/deadly_nadder.json:special[0]]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage · verdict row: “Gameplay loop. Is there a survival route to a first animal?”
- **What Nublar has for the same job:** Planned F1.1–F1.9. A player obtains a species through fossil or amber, DNA, printed egg and incubation — F2.5 supplies further births.
- **Verdict on merit:** Nublar better. A free adult would remove the main reason to find DNA and incubate an egg.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.5 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Not for Nublar** — A free adult would remove the main reason to find DNA and incubate an egg.
- **Cost and risk:** One host pass every 1,200 ticks in BoD, plus loaded-region candidate checks — avoid per-player duplicate chunk scans. A newly created animal needs its normal save and tracking state.

### G39. Regional population, dwell and despawn

- **Rows:** 245–254, 1772, 3151–3190 (51).
- **What it is:** Regional budgets, local caps, species share and a fluctuating abundance determine how many adults can appear. Player dwell, homes and the visible approach area filter candidates. A 512-block regional budget allows 14 roostless animals and three more per extra player. [05 §2 Wild population · spawn_settings.json:roostless_cap; SpawnSpecies.java:15 · 05 §2 Wild population · spawn_settings.json:density_cap · 05 §2 Wild population · SpawnSettings.java:72]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage (wild population only).
- **What Nublar has for the same job:** Planned F1.1–F1.9. A player obtains a species through fossil or amber, DNA, printed egg and incubation — F2.5 supplies further births.
- **Verdict on merit:** Nublar better. Park animals need persistent ownership and location rather than removal when a visitor leaves.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.5 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Not for Nublar** — Park animals need persistent ownership and location rather than removal when a visitor leaves.
- **Cost and risk:** The reference checks local density in a 256-block radius and regional budgets on 512-block cells. Counting loaded records remains server-side — never remove a park animal merely because its keeper is offline.

### G40. Melee move catalogue, timing and energy

- **Rows:** 260, 262–263, 273–274, 277–279, 281, 310, 631–641, 853, 869, 1110, 1157, 1804, 1914, 1934, 3241, 3382–3383, 3510–3515, 3518–3527 (47).
- **What it is:** Species provide ordinary and reserved melee definitions. The controller walks through windup, active contact and recovery, then applies effect, charge, stamina and cooldown rules — reload discards transient strike state. Separate windup, active and recovery windows default to 8/4/10 ticks with a 40-tick cooldown. [05 §2 Melee · OmniMeleeAttackHandler.java:131; IPrimaryAttackHandler.java:5; IRangedAttackHandler.java:3; RiderPackets.java:7 · 05 §2 Melee · MeleeAttackDefinition.java:27 · 05 §2 Melee · OmniMeleeAttackHandler.java:373]
- **In the paper today:** I8 · verdict row: “Combat. Does the server place hit parts without a client's rendered pose?”
- **What Nublar has for the same job:** Planned D335/F2.1 (backlog 3698–3703, 5508) requires one baked hit marker, a tell and recovery. The hitter is the server and the accepted contact tick is singular.
- **Verdict on merit:** Theirs better. Authored windows make an attack readable and consistent with its animation.
- **Ruling in the way:** D335 and F2.1 require a baked clip marker and one hit tick, from the striking bone. Keep one clip-authored hit tick so the moment of contact matches what a visitor sees.
- **Proposals:**
  - **a. Already in the plan** — D335/F2.1, engineering-backlog 3698–3703 and 5508, bakes one hit marker, runs the tell and recovery and checks the cone on the server. (Take now row 263.)
  - **b. Not for Nublar** — Do not substitute the FAUNA four-tick active window for D335’s one baked hit tick — a keeper should see one contact when the jaw or horn reaches the target.
- **Cost and risk:** At 100 resting animals, zero active windows need a hit query. Run one server hit event per committed attack and send the action transition — reject a replay after unload.

### G41. Melee origins, arc and victim selection

- **Rows:** 264–272, 275, 1942, 3516–3517 (13).
- **What it is:** During an active strike, the server orders eligible targets, resolves multipart roots, checks reach and a 3D arc and accepts contact only through clear space. The hit arc is a three-dimensional cone about the tracked head using half the authored full angle (90° default, 180° all shipped bites). [05 §2 Melee · OmniMeleeAttackHandler.java:405 · 05 §2 Melee · CombatReach.java:38; IMeleeAttackHandler.java:7 · 05 §2 Melee · OmniMeleeAttackHandler.java:429]
- **In the paper today:** verdict row: “Combat. Does the server place hit parts without a client's rendered pose?”
- **What Nublar has for the same job:** Planned D335/F2.1 (engineering-backlog 3698–3705, 4469) measures striking-bone to nearest part on one server hit tick. It starts at a 90° arc, turns up to 30° per tick and applies damage once to each eligible candidate.
- **Verdict on merit:** Theirs better. A miss behind a wall and a single hit on a multipart victim are both legible to the keeper.
- **Ruling in the way:** D403 gives the server authority over body parts. Keep the server authoritative: two visitors looking from opposite sides of a fence must see the same damage outcome.
- **Proposals:**
  - **a. Improve** — Check the intended victim first and deduplicate by parent UUID before applying the existing one-hit-per-clip rule — reject any path to the nearest part that crosses a solid obstruction. Package: F2.1 species core. Cost at 100 animals: One dedup set per active strike and at most two short loaded-only clearance rays per candidate — no idle animal scans.
  - **b. Already in the plan** — D335/F2.1, engineering-backlog 3698–3705 and 4469, measures from the striking bone to the nearest part, filters by arc and applies damage once per candidate. (Take now rows 266, 268.)
- **Cost and risk:** One narrow-phase query per committed strike — all 100 attacking together can multiply part candidates. Exclude blocked paths, collapse parts to parent UUIDs, and replicate only accepted outcomes.

### G42. Mouth origin, range and ally-safe aim

- **Rows:** 282–287, 307, 309, 1063, 1821, 3389 (11).
- **What it is:** A valid mouth origin, reach, line to target and ally clearance gate an aimed attack. Rider assistance may lead a moving target and the AI can tolerate a short loss of aim. A submerged mouth cancels breath and a crippled breath feature blocks firing. [05 §2 Ranged · OmniAttackHandler.java:148 · 05 §2 Ranged · FaunaBase.java:2455 · 05 §2 Ranged · attacks/terror_flame.json:reach, FaunaBase.java:1723]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** F2.6 plans a 10-block limit, 20 consecutive ticks of sight, a tick-7 mouth-wide release at 1.5 blocks/tick and aim raised by 0.2 × horizontal distance (engineering-backlog 5626–5635). It ignores the shooter’s species except the target.
- **Verdict on merit:** Theirs better. A spit that originates at the mouth and stops at cover can be learned and avoided.
- **Ruling in the way:** none. The implementation detail can be settled in F2.6 Dilophosaurus within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Use the species spit reach as a strictly positive maximum — if the server cannot resolve the mouth position or a clear path, cancel that attempt. Package: F2.6 Dilophosaurus. Cost at 100 animals: One range check and up to one loaded-only ray per attempted spit among 100 animals.
  - **b. Already in the plan** — F2.6 specifies a 10-block Dilophosaurus range, 4 damage and blindness — the guarded mouth/range check above adds an implementation detail. (Take now row 287.)
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

### G43. Instant, charged, burst and stream delivery

- **Rows:** 288–291, 827, 848, 982, 990, 1009, 1014, 1025, 1030, 1043, 1052, 1062, 1070, 1075, 1107, 1921, 3375, 3394–3400, 3405–3410 (33).
- **What it is:** Definitions select instant, charged, burst or continuous delivery with separate start, firing and release phases. A standalone breath simulator also exists without a live call path. An instant attack fires on press and repeats after a default 20-tick cooldown. The WD rings attack recipe and the standalone breath simulator are unused. [05 §2 Ranged · InstantDelivery.java:8 · 05 §2 Ranged · BurstDelivery.java:9 · 05 §2 Ranged · StreamDelivery.java:9]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose.
- **Verdict on merit:** Nublar better. One telegraphed spit suffices for Dilophosaurus without a rechargeable weapon arsenal.
- **Ruling in the way:** P12/design D13 fixes the blindness interval and immunity window. Keep the timed protection because repeated exposure should leave a player an opportunity to retreat.
- **Proposals:**
  - **a. Not for Nublar** — One telegraphed spit suffices for Dilophosaurus without a rechargeable weapon arsenal.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

### G44. Fuel, charges, regeneration and phase restore

- **Rows:** 292–294, 868, 1812, 1816–1818, 3230, 3401–3404 (13).
- **What it is:** Fuel and charge counts gate actual emission, but restoring the displayed counters alone need not restore the authoritative ranged phase. Stream fuel defaults to 100, drains one per active tick, regenerates 20 per second while idle and waits 100 ticks if empty. [05 §2 Ranged · FuelConfig.java:7, AttackController.java:191 · 05 §2 Ranged · AttackController.java:157 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · OmniAttackHandler.java:596; OmniAttackHandler.java:611]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.6 uses a 40-tick attack cooldown — a blinded target gets a bite (engineering-backlog 5626–5635). There is no replenishing fuel meter. There is no planned fuel, charges, regeneration and phase restore system.
- **Verdict on merit:** Gap (Nublar has nothing for it). Finite volleys can make a dangerous animal easier to approach after it exhausts a defensive attack.
- **Ruling in the way:** none. The implementation detail can be settled in F2.6 Dilophosaurus within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Save one authoritative remaining cooldown end time for a committed spit, and derive the view from that value after load without firing again. Package: F2.6 Dilophosaurus. Cost at 100 animals: One timestamp per cooling-down animal and an update on change only, with zero idle projectile traffic.
  - **b. Not for Nublar** — A continuous 100-unit breath tank would give one biological spit the controls of a sustained weapon.
- **Cost and risk:** One saved end time per cooling-down animal, at most 100 for this herd. Derive HUD state after load — a stale display counter must never authorize another shot.

### G45. Projectile sweep, friendly filters and impact

- **Rows:** 295–297, 850–851, 983, 987, 991, 995, 1010, 1012, 1015, 1026, 1029, 1031, 1034, 1044, 1048, 1053, 1057, 1064, 1068, 1071, 1073, 1076, 1080, 1907, 1977, 3231–3232, 3384, 3386, 3390–3392, 3455–3457 (38).
- **What it is:** A server projectile inherits launch motion and tests each travelled segment for cover and victim contacts. Damage and ordered impact rules depend on the carrier — a saved shot can lose its initial speed. Projectile launch adds owner velocity to normalized aim times emitter speed. The unused WD rings projectile and its collision recipe have no live firing path. [05 §2 Ranged · AttackProjectileEntity.java:187 · 05 §2 Ranged · AttackProjectileEntity.java:320 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · AttackProjectileEntity.java:376; AttackProjectileEntity.java:473]
- **In the paper today:** P5, design D7 (wound factor carried from launch) · P12, design D13 (impact effects).
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose.
- **Verdict on merit:** Theirs better. Checking cover before a target prevents a fast shot from crossing paddock walls.
- **Ruling in the way:** none. The implementation detail can be settled in F2.6 Dilophosaurus within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Sweep from the previous position to the proposed position, truncate at the first solid block, then accept the nearest valid victim before that point. Package: F2.6 Dilophosaurus. Cost at 100 animals: One bounded segment query per live shot per server tick — idle animals cost zero.
  - **b. Improve** — If an impact depends on launch speed, save that speed once and compare the damage before and after one chunk unload — use fixed damage for ordinary spit. Package: F2.6 projectile persistence. Cost at 100 animals: One scalar per applicable live shot, zero work for a paddock with no shots.
- **Cost and risk:** One sweep per active projectile tick — a paddock with no shots has zero collision work. The server snapshots damage and validates the first contact before publishing impact.

### G46. Attack fire, broken blocks and safe defaults

- **Rows:** 302–304, 712–713, 3233 (6).
- **What it is:** The attack definition and server switches separately gate ignition and block destruction. The installed defaults are safe, but a pre-initialization lookup in the studied code can yield the opposite result. Attack fire needs definition permission, world permission and mob griefing. The authored pierce setting is dead in the sampled hit handler. [05 §2 Ranged · ExplosionEffect.java:36, ModCommonConfig.java:42 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · ModCommonConfig.java:102]
- **In the paper today:** I8.
- **What Nublar has for the same job:** Planned F3.1/D536 lets named species break particular fences according to power and fence rules. No biological projectile may acquire those permissions merely through its rendering configuration.
- **Verdict on merit:** Nublar better. World changes from an attack would undermine fences and nearby player builds.
- **Ruling in the way:** D536 keeps fence behaviour under the park containment rules. Keep the containment rule, since a keeper should be able to predict whether an occupied paddock is secure.
- **Proposals:**
  - **a. Improve** — Use I8 for safe config startup — add a combined case that sets both fire and block damage off, then loads an active attack and asserts zero world edits. Package: F2.6 Dilophosaurus. Cost at 100 animals: Two checks per attempted impact only — 100 animals without a live shot perform none.
- **Cost and risk:** Two server permission checks per relevant impact — the client draws the effect without editing terrain. Unsafe startup defaults or an improperly restored projectile could destroy a paddock.

### G47. Local wound threshold and grounded recovery

- **Rows:** 311–314, 856, 1114, 1159, 1857 (8).
- **What it is:** Strain on a particular tail section can ground a Night Fury — partial strain mends, the active injury expires, and hitting it again cannot keep the animal grounded indefinitely. Accepted hits on the Night Fury tail7 add strain until six damage grounds the animal for 2400 ticks. [05 §2 Injury, 06 §§3–5 · DragonBase.java:472, fauna/wounds/nightfury.json:part · 05 §2 Injury, 06 §§3–5 · DragonBase.java:493 · 05 §2 Injury, 06 §§3–5 · DragonBase.java:509]
- **In the paper today:** P5, design D7 · verdict row: “Can damage to one body section disable one ability, apart from health?”
- **What Nublar has for the same job:** Planned F2.1/F2.3, P5/design D7. Wounds have part-specific effects. D485 separately bounds the visible decals.
- **Verdict on merit:** Nublar better. Multiple meaningful injuries suit land animals better than a single tail-fin failure.
- **Ruling in the way:** P5/design D7 specifies four part-wound effects. Keep the part-specific rules because keepers can see the disability in the affected movement or attack.
- **Proposals:**
  - **a. Already in the plan** — D92/F2.3 already supplies a limp below 30% health and D485 saves a decal at the affected part — D7 supplies the separate non-extending wound timer.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

### G48. Visible arrows and wound evidence

- **Rows:** 315, 1835 (2).
- **What it is:** Stuck arrows are visible and tracked — the studied animals provide no general localized wound-decal display. Stuck arrows are visible while there are no blood decals on the BoD body. [05 §2 Injury, 06 §§3–5 · StuckArrows.java:23 · 05 §2 Saved state and tracked state · FaunaBase.java:390]
- **In the paper today:** verdict row: “Are wounds shown on the body?” · P5, design D7.
- **What Nublar has for the same job:** Planned F2.1/F2.3, P5/design D7. Wounds have part-specific effects. D485 separately bounds the visible decals.
- **Verdict on merit:** Nublar better. Part-local wound decals let a keeper recognise a harmful injury from outside the fence.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D485/F2.1/F2.3 puts marks on struck parts and bounds their number. Keep the anatomical hit record.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

### G49. Collapse, protection and natural revival

- **Rows:** 316–320, 716, 865, 1819–1820, 3246 (10).
- **What it is:** An owned animal below the source threshold can collapse, eject its rider and reject ordinary damage. It revives after sufficient natural healing and remembers the event. An owned animal at positive health of 15 percent or less can collapse without a lethal hit. [05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:47; companion design D12 · 05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:72 · 05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:50; companion design D12]
- **In the paper today:** P18, design D12.
- **What Nublar has for the same job:** Planned F2.6, P18/design D12. The default-off switch covers qualifying tames facing lethal damage and allows recovery.
- **Verdict on merit:** Same. An optional rescue interval makes the loss of a valued tame a server choice.
- **Ruling in the way:** P18/design D12 confines optional collapse to eligible tames and defaults it off. Keep the server switch off by default — parks can opt into rescuing valued tames without changing all deaths.
- **Proposals:**
  - **a. Already in the plan** — D29 and F2.4 define ordinary death — P18/design D12 separately approves the optional pre-lethal exception. Use the design for the new switch.
- **Cost and risk:** At most one saved downed record per eligible tame — only changes require client tracking. Natural healing can be scheduled with ordinary health updates and lethal-hit handling must be atomic.

### G50. Accumulated impairments after recovery

- **Rows:** 43, 321–324, 1841 (6).
- **What it is:** Recovery can roll several impairment stages — the lifetime collapse count and remaining stages weaken effective aptitudes until timed healing removes them. A first recovery rolls one or two impairments at 70/30 percent and the fifth or later always rolls three out of breath, special, running and flight. [05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:131, CrippledFeature.java:5 · 05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:103; companion design D12 · 05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:158]
- **In the paper today:** P18, design D12 (recovery consequences).
- **What Nublar has for the same job:** Planned F2.6, P18/design D12. The default-off switch covers qualifying tames facing lethal damage and allows recovery.
- **Verdict on merit:** Nublar better. An animal repeatedly saved from death should remain useful without a permanent stack of hidden penalties.
- **Ruling in the way:** P18/design D12 confines optional collapse to eligible tames and defaults it off. Keep the server switch off by default — parks can opt into rescuing valued tames without changing all deaths.
- **Proposals:**
  - **a. Not for Nublar** — An animal repeatedly saved from death should remain useful without a permanent stack of hidden penalties.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

### G51. Paralysis, action suppression and reapplication

- **Rows:** 325–330, 339, 1874 (8).
- **What it is:** Paralysis suppresses movement, attacks and interactions, including on eligible non-FAUNA entities. It has an immunity list, expiry protection and state restoration. Paralysis blocks movement, flight and jumping with −100 percent attribute modifiers. [05 §2 Injury, 06 §§3–5 · StillnessImpl.java:8 · 05 §2 Injury, 06 §§3–5 · Paralysis.java:37, Paralysis.java:70 · 05 §2 Injury, 06 §§3–5 · tags/entity_type/paralysis_immune.json:values]
- **In the paper today:** P12, design D13 (repeat protection only).
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose.
- **Verdict on merit:** Nublar better. Temporary blindness leaves a visitor able to retreat, whereas full paralysis also removes interaction.
- **Ruling in the way:** P12/design D13 fixes the blindness interval and immunity window. Keep the timed protection because repeated exposure should leave a player an opportunity to retreat.
- **Proposals:**
  - **a. Not for Nublar** — Temporary blindness leaves a visitor able to retreat, whereas full paralysis also removes interaction.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

### G52. Defensive volleys of spines

- **Rows:** 306, 331 (2).
- **What it is:** A species volleys separate physical spikes, each independently aimed or launched and then lost rather than recovered. Nadder emits five separate bolts each active tick at speed two for 30 ticks, five damage and five fire seconds each. [05 §2 Ranged · attacks/precise_beam.json:emitters · 05 §2 Injury, 06 §§3–5 · SpikeBarrageAbility.java:45, SpikeProjectile.java:17]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose.
- **Verdict on merit:** No dinosaur use. The spined herbivore analogue has contact defence, with no supported dinosaur that shoots detachable bolts.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — The spined herbivore analogue has contact defence, with no supported dinosaur that shoots detachable bolts.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

### G53. Burning coat and rain extinction

- **Rows:** 332–333 (2).
- **What it is:** A flaming skin attempts contact damage and goes out in water or rain independently of ordinary attack projectiles. Water or rain extinguishes the coat and ground contact gives a .2 chance to place permitted fire. [05 §2 Injury, 06 §§3–5 · SelfImmolationAbility.java:68; NightmareImmolationLayer.java:36; JacketFlameParticle.java:12; ModParticles.java:10 · 05 §2 Injury, 06 §§3–5 · SelfImmolationAbility.java:72]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A wet or dry skin can alter appearance, but none of the planned dinosaurs sets touching visitors alight.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A wet or dry skin can alter appearance, but none of the planned dinosaurs sets touching visitors alight.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

### G54. Two-actor flammable gas ignition

- **Rows:** 334 (1).
- **What it is:** One animal’s gas can be ignited by another source, allowing a two-step world interaction. Zippleback can ignite gas from any source within ±16 horizontal and ±8 vertical, bypassing the usual bond and charge gates. [05 §2 Injury, 06 §§3–5 · GasIgniteAbility.java:71]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players (breath only).
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A defensive secretion has a dinosaur analogue in spit, but no planned species creates combustible gas clouds.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A defensive secretion has a dinosaur analogue in spit, but no planned species creates combustible gas clouds.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

### G55. Flash blast and emergency retreat

- **Rows:** 335–336 (2).
- **What it is:** A Fury can deliver a flash strike as an escape response, distinct from normal directional projectile fire. Night Fury's flash strikes for eight within two blocks and hides self and rider for 100 ticks with a 6000-tick cooldown. [05 §2 Injury, 06 §§3–5 · LightningStrikeAbility.java:59 · 05 §2 Injury, 06 §§3–5 · LightningStrikeAbility.java:81, NightfuryEntity.java:79]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A startle display can buy escape time without giving a dinosaur an explosive flash.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A startle display can buy escape time without giving a dinosaur an explosive flash.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

### G56. Lightning shield and conductive beam

- **Rows:** 305, 337–338, 1746 (4).
- **What it is:** Skrill’s shield is a timed, weather-sensitive ability, with a separate beam presentation along a moving carrier. Skrill’s 200-tick lightning shield opens with eight area damage within eight blocks, reduces incoming damage to 15 percent, retaliates for four and has a 2400-tick cooldown. [05 §2 Injury, 06 §§3–5 · LightningShieldAbility.java:103]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A horn or plated body offers physical defence, but none can sustain an electric shield or aim a lightning beam.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A horn or plated body offers physical defence, but none can sustain an electric shield or aim a lightning beam.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

### G57. Digesting stone into a trade material

- **Rows:** 340, 696 (2).
- **What it is:** A tame Gronckle can digest a particular mineral input and produce an item. Its branded iron material has no further working use in the studied build. A tamed Gronckle digests six dripstone, four sandstone, two raw iron blocks and two magma blocks for 6000 ticks into 2–4 Gronckle Iron. [05 §2 Injury, 06 §§3–5 · GronckleEntity.java:82, GronckleIronRecipe.java:12 · 06 §§1–4 · ModItems.java:142, recipe/viking_anvil.json:result]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. Swallowing gastroliths is a feeding analogue, but it cannot supply a keeper with worked iron.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — Swallowing gastroliths is a feeding analogue, but it cannot supply a keeper with worked iron.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

### G58. Delayed pack alarm

- **Rows:** 341 (1).
- **What it is:** A jumping Speed Stinger delays a pending call until it lands. A Speed Stinger delays its call until landing from a hop. [05 §2 Injury, 06 §§3–5 · SpeedStingerEntity.java:35]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.5. Ranked herds travel together, protect young and use group and species limits — D165/D166 exclude fixed home territories and turf wars.
- **Verdict on merit:** Nublar better. Shared herd flight and a pack’s own call already communicate a coordinated response to danger.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.5 coordinates pack roles and F2.3 separates the raptor pack call from its threat screech. P8/design D2 covers a fleeing herd’s shared direction.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

### G59. Grabbing prey, grip stance and load attachment

- **Rows:** 342–344, 347, 349–350, 358–360, 365–366, 782, 841, 847, 852, 864, 888, 1169, 1175–1176, 1182, 1193, 1654–1666, 1823, 1851, 1854, 3254–3277 (62).
- **What it is:** Grip requires two contacts, a fitting victim and eligible controller state — held bodies follow the attachment instead of continuing ordinary motion. Both contact points must reach a target across the swept path between the previous and current grip origins. [05 §§1–2 Grip, 06 §5 · GripReach.java:37; LimbReachComponent.java:34; 06 §9 BoD 1.4, 2026-10-27 · 05 §§1–2 Grip, 06 §5 · GripComponent.java:208, GripState.java:4 · 05 §§1–2 Grip, 06 §5 · GripComponent.java:387]
- **In the paper today:** L3.
- **What Nublar has for the same job:** Later D532 candidate (feature-specs 1582), L3. Two contacts and a prey-mass cutoff are carried forward — the candidate has no scheduled implementation.
- **Verdict on merit:** Theirs better. Checking two contact points avoids prey visibly attaching through a jaw or across a gap.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep D532 parked — resolve this detail against the anatomy of a selected carrier before committing every species to it.
- **Proposals:**
  - **a. Later** — D532 prey handling. Use L3 for the two required contacts and mass cutoff — retain idle, reaching and holding as three separate states and release immediately when the attachment ceases to be valid.
  - **b. Needs art** — A prey-hold pose and jaw or foot grip locators for the first approved carrier — these have no D532 asset entry in the Art list. Physical prey attachment waits for them.
- **Cost and risk:** At most 50 disjoint pairs for 100 animals — evaluate the two contacts on acquisition and update only actual attachments. Send the change of holder, validate mass server-side and reject stale victims.

### G60. Restoring an interrupted carry

- **Rows:** 352 (1).
- **What it is:** The saved carry record can bind the original living target on reload when both entities are present and remain in reach. This determines whether an interrupted capture resumes without another pickup. An unloaded non-player captive can reconnect by UUID when both load alive and still within reach. [05 §§1–2 Grip, 06 §5 · GripComponent.java:208]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D532 candidate (feature-specs 1582), L3. Two contacts and a prey-mass cutoff are carried forward — the candidate has no scheduled implementation.
- **Verdict on merit:** Theirs better. A chunk boundary must not clone prey or leave a missing animal immobilized.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep D532 parked — resolve this detail against the anatomy of a selected carrier before committing every species to it.
- **Proposals:**
  - **a. Improve** — Restore one captive by UUID only when both living entities have loaded in reach — otherwise clear the pending attachment without forcing either chunk to load. Package: D532 prey handling. Cost at 100 animals: One local rebind per restored pair, at most 50 disjoint pairs in 100 animals, with no periodic world search.
- **Cost and risk:** One UUID match when both entities are available, at most 50 disjoint pairs for 100 animals. Clear broken references and avoid causing a missing chunk to load.

### G61. Capturing players and escape QTE

- **Rows:** 348, 353–355, 714, 793, 842, 1187, 1192, 1780 (10).
- **What it is:** An enabled server can allow a grabbed player to enter a directional escape sequence — mistakes reset progress and completion releases the captive. Escape generates max(3,round((3+2×holder weight ordinal)×size)) random directions and buffers at most eight inputs. [05 §§1–2 Grip, 06 §5 · GripComponent.java:411 · 05 §§1–2 Grip, 06 §5 · GripComponent.java:477 · 05 §§1–2 Grip, 06 §5 · ArrowSequenceQte.java:55, GripComponent.java:532]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A prey-hold can use an animal target without preventing visitors from steering their own character.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep D532 parked — resolve this detail against the anatomy of a selected carrier before committing every species to it.
- **Proposals:**
  - **a. Not for Nublar** — A prey-hold can use an animal target without preventing visitors from steering their own character.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

### G62. Catching a falling owner

- **Rows:** 175, 356, 361 (3).
- **What it is:** A sufficiently bonded animal can intercept its falling owner through a specialised catch that bypasses some ordinary acquisition rules. Level 9 permits a capable dragon to catch its falling owner. [05 §2 Taming, 06 §5 · fauna/species/nightfury.json:drives.gates · 05 §§1–2 Grip, 06 §5 · GripComponent.java:295]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A later riding mount might soften its landing, but automatic midair keeper rescue has no park requirement.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A later riding mount might soften its landing, but automatic midair keeper rescue has no park requirement.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

### G63. Grabbing moving structures and optional Sable physics

- **Rows:** 357, 363, 849, 1191, 1206–1207 (6).
- **What it is:** The optional moving-deck bridge has coordinate, mass and collision support but this build has no live path that acquires a deck as prey. The optional moving-deck grab has no live acquisition path in this build. [05 §§1–2 Grip, 06 §5 · GripComponent.java:615; Decks.java:10 · 05 §§1–2 Grip; 06 §5 escape · GripRules.java:79]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. Dinosaurs could step onto a transport deck, but lifting or seizing an entire moving vehicle is a different job.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — Dinosaurs could step onto a transport deck, but lifting or seizing an entire moving vehicle is a different job.
- **Cost and risk:** For 100 animals, at most 50 disjoint carrier/victim pairs need joint updates — unpaired animals need no solve. Sync attachment changes, validate both UUIDs and clear stale or duplicated holds.

### G64. Plush enrichment toys, recipes and play physics

- **Rows:** 367, 370–371, 388, 407–411, 642–656, 701–710, 751, 1119, 1876 (37).
- **What it is:** Placeable plushes have species skins and crafting recipes. Once placed they bounce, slide, squeak, can be dyed or retrieved, and can attract an animal as a play target. Collisions above .12 reflect velocity by toy restitution and above .4 can squeak. [06 §§1–4 · PlushItem.java:32; 06 §9 BoD 1.4, 2026-10-27 · 06 §§1–4 · PlushEntity.java:181 · 06 §§1–4 · PlushEntity.java:357; PlushRenderer.java:27; PlushTints.java:20; PlushSkins.java:21]
- **In the paper today:** §3.1 unnumbered art deferral: “toys for young animals”.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** Gap (Nublar has nothing for it). A durable push toy could make enrichment visible to visitors without adding another need meter.
- **Ruling in the way:** Paper §3.1 defers toys for young animals until a model exists. Keep the art gate and settle whether a recoverable ball provides worthwhile play before commissioning it.
- **Proposals:**
  - **a. Decision** — Should an enrichment ball give small dinosaurs something to push? Today: F2.5 includes social play — there is no physical keeper-placed toy. Options: Add a cosmetic ball, attach a need bonus, or keep social play alone. Recommendation: Try one recoverable ball with no hunger, trust or stress payout, so the benefit is a behaviour visitors can watch. Package: F2.5 social play.
  - **b. Needs art** — A recoverable paddock enrichment ball, with a placed entity model and item sprite — the Art list contains no enrichment-ball entry. Gate the toy trial on these assets.
- **Cost and risk:** Cost depends on active toy bodies and local play candidates. A single ball should not prompt 100 path searches — synchronize its motion, and remove its entity before returning the item.

### G65. Applying, washing and fading animal paint

- **Rows:** 372–387, 389–404, 578–583, 870, 1118, 1789, 1862, 1908, 1981 (44).
- **What it is:** Normal and luminous paintballs mark an individual without changing its inherited skin. Water, a sponge and expiry remove the marks through separate paths. Paintballs stack to 16 and launch at speed 1.5, marking an individual with dye colour distinct from the genotype. [06 §§4–6 · PaintballItem.java:33, PaintballEntity.java:36; 06 §9 BoD 1.4.2, 2026-11-18 · 05 §2 Other care, 06 §4 · PaintComponent.java:94, paint/paint.json:washes.ticks · 06 §§4–6 · WashingInteractionHandler.java:19; Washable.java:7]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** Gap (Nublar has nothing for it). A temporary mark could help two keepers pick out an individual among similar herd mates.
- **Ruling in the way:** none. Resolve the open gameplay choice in Tracking beacon backlog before assigning implementation.
- **Proposals:**
  - **a. Decision** — Can a keeper temporarily mark a dinosaur so another visitor can identify it? Today: The tracking beacon is parked at L4 — F2.2 colours are inherited or edited. Options: Keep inherited appearances alone, use world-space labels, or use a removable temporary mark. Recommendation: Try one owner-applied washable mark, independent of DNA and with a single expiry per animal, for identifying individuals during a transfer. Package: Tracking beacon backlog.
  - **b. Needs art** — A removable animal paint-mark overlay and applicator item sprite for the pilot species. Neither is an animal-paint asset on the Art list — the marking trial waits for both.
- **Cost and risk:** At most one active colour/expiry per marked animal, up to 100 records here. Send mark changes to observers and reject non-owner repainting under the proposed keeper rule.

### G66. Painter-owned tracking records

- **Rows:** 584–586, 1740–1741 (5).
- **What it is:** Each painter has a list of marked individuals and last sightings — expiry and repainting reconcile per-observer records with the shared mark. A painter can track up to 32 animals excluding their own tames, with one shared mark per animal and separate painter membership. [06 §§4–6 · PaintMarks.java:15, PaintComponent.java:72 · 06 §§4–6 · PaintMarks.java:23 · 06 §§4–6 · PaintMarks.java:68]
- **In the paper today:** L4 (pin display only).
- **What Nublar has for the same job:** Tracking beacon backlog L4. The planned compass row can show distance for up to six pinned animals.
- **Verdict on merit:** Theirs better. A dated last sighting is more useful than a magically current location when an animal leaves simulation.
- **Ruling in the way:** none. Keep this with Tracking beacon backlog so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — Tracking beacon backlog. Compare the reference 32 tracked animals per painter with L4’s six displayed pins — show an age for an unloaded last sighting.
- **Cost and risk:** The source permits 32 entries per painter. For five keepers that is at most 160 personal entries — send authorized last sightings and never load an absent animal to answer a page.

### G67. Six map pins and distance strip

- **Rows:** 587–588, 759–762, 1739, 3373 (8).
- **What it is:** Owners or painters can pin an animal to a compass strip — the server sends positions and the client chooses where to draw the strip. Pins cap at six owned or tracked animals and show compass direction and distance in 112×30 rows. [06 §§4–6 · PinnedHud.java:26, PinnedPlacesMessage.java:138; 06 §9 BoD 1.4.2, 2026-11-18 · 06 §§1,6 · PinnedPlacesMessage.java:37, PinnedPlacesMessage.java:48; ClientPins.java:17]
- **In the paper today:** L4.
- **What Nublar has for the same job:** Tracking beacon backlog L4. The planned compass row can show distance for up to six pinned animals.
- **Verdict on merit:** Same. Six visible destinations are enough to orient a keeper without filling the screen.
- **Ruling in the way:** none. Keep this with Tracking beacon backlog so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — Tracking beacon backlog. L4 carries six pins. Preserve one owner-scoped entry per target UUID and drop stale positions when a target changes dimension.
- **Cost and risk:** At most six positions per player per update — five pinning players receive up to 30. The server verifies list ownership and no full-herd snapshot is needed.

### G68. Saddle, chest and mounted inventory

- **Rows:** 170, 591–595, 783, 866, 1858–1859 (10).
- **What it is:** Hand-fitting a chest is owner- and bond-gated, while the mounted inventory path checks the rider and can bypass the hand route. A capable animal has equipment and an optional cargo inventory. Level 5 permits fitting a chest to a rideable tame by hand. [05 §2 Taming, 06 §5 · SaddleInteractionHandler.java:31 · 06 §§4–6 · OpenDragonGUIMessage.java:23 · 06 §§4–6 · DragonInventoryMenu.java:45]
- **In the paper today:** L1 (mounts only) · verdict row: “Server authority. Does a command to a tamed animal check its owner?”
- **What Nublar has for the same job:** Planned F2.6 has owner handling and D487 defers mounted gear. Beta has no animal backpack or its inventory menu. There is no planned saddle, chest and mounted inventory system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A carried inventory could serve expeditions, but giving every park animal cargo slots would replace ordinary park transport.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Check that only the current owner can change the single saddle slot — review the reference 17-slot screen only if animal cargo is proposed.
- **Cost and risk:** One 17-slot screen per actual viewer. Server-side ownership and rider checks are needed on every mutation to prevent a passenger or other client opening another keeper’s inventory.

### G69. Advancements and event criteria

- **Rows:** 413–437, 697, 1105, 1512–1514, 1920 (31).
- **What it is:** The advancement tree listens for meetings, kills, trust, chapter progress, diets and other milestones — criteria can restrict species, class or favourite foods. Earn kill on sight when you bring one species chapter to 75 percent. [06 §4 Advancements · advancement/bad_omen.json:criteria · 06 §4 Advancements · advancement/kill_on_sight.json:criteria · 06 §§1–4,8 · DragonTrigger.java:27; ModAdvancementTriggers.java:8]
- **In the paper today:** B1, design D9 (observation) · P19/design D13 (first fossil).
- **What Nublar has for the same job:** Planned D493 and F2.6. Species milestones and the fossil-to-hatch progression identify park achievements.
- **Verdict on merit:** Nublar better. Fossil and hatch milestones move the park forward — kill and bond milestones would reward different play.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D493 already specifies three milestones per species — B1/design D9 carries the approved fourth, completing the observed chapter.
- **Cost and risk:** At 100 animals dispatch observed events or a requested page, never a full animal-by-player poll every tick. The client draws the open page — store per-player records and validate ownership and text length.

### G70. Recipe discovery and locked-crafting enforcement

- **Rows:** 438–448, 1106, 1120, 1170–1171 (15).
- **What it is:** Recipe criteria unlock individual craftables — both the ordinary crafting screen and automated crafter have hooks to enforce restrictions. Unlock the ball plush recipe when you acquire leather. [06 §4 Recipe unlocks · advancement/recipes/ball_plush.json:criteria · 05 §1 Mixins · CrafterLockedRecipeMixin.java:16 · 05 §1 Mixins · CraftingLockedRecipeMixin.java:14]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** F1.1–F1.9 use fossil, DNA and machine inputs to gate the route to an animal. Nothing requires a second advancement lock on a normal crafting-table recipe.
- **Verdict on merit:** Nublar better. Gating lab outputs on DNA and machine inputs gives a clearer progression than hiding ordinary keeper recipes.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F1.1–F1.9 gate animal production on fossils, sequenced DNA, an egg and incubation. Do not gate ordinary crafting on keeper bond milestones.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

### G71. Viking anvil workstation

- **Rows:** 412, 460, 693 (3).
- **What it is:** The Viking anvil is a crafted, placeable job-site block and has a matching block drop. Its job-site role is separate from the resident’s stock. A strength-5, blast-resistance-1200 Viking Anvil acts as a job site for the Hooligan profession. [06 §§1–4 · VikingAnvilBlock.java:12, ModVillagers.java:17; Trades.java:7; TradesImpl.java:8 · 06 §4 Recipes · recipe/viking_anvil.json:pattern · 06 §4 Loot · loot_table/blocks/viking_anvil.json:pools]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils.
- **Verdict on merit:** Nublar better. The paleontologist can work at an existing lab machine without a second anvil block.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — The paleontologist can work at an existing lab machine without a second anvil block.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

### G72. Generated chest contents and animal loot tables

- **Rows:** 461–476, 1116 (17).
- **What it is:** Chest tables supply themed scale and food pools. A table needs a referencing chest to affect a player — the existence of a JSON table alone does not place loot. The boulder roost chest pool main rolls 1 time(s) for 4–8 gronckle scales if a chest references the table. [06 §4 Loot · loot_table/chests/boulder_roost.json:pools.0 · 06 §4 Loot · loot_table/chests/strike_roost.json:pools.1]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils.
- **Verdict on merit:** Nublar better. Digsite samples and the planned carcass economy make exploration pay without rewarding slaughter for dragon scales.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F4.1, “Digsites” and “Paleo-Illager sites,” supplies themed site loot, so the game has an exploration reward independent of harvesting scales.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

### G73. Roost structures, pool pieces and processors

- **Rows:** 487–501, 694, 1127, 1888–1892, 1901–1905 (27).
- **What it is:** Roost archetypes have biome filters and weighted placement — markers and dressed templates make the chosen site recognizable in the world. The roost barrens jigsaw structure uses size 1, start-height offset 0 with WORLD_SURFACE_WG, beard_thin terrain adaptation and maximum distance 80. [06 §4 Structures · worldgen/structure/roost_barrens.json:start_height · 06 §4 Structures · worldgen/template_pool/roost_cave.json:elements · 06 §§1–4 · DragonSpawnProcessor.java:37; ModStructureProcessors.java:9]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage (homes only).
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils.
- **Verdict on merit:** Nublar better. Fossil-bearing digsites give the player a reason to explore without putting live adults at the end of a map.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.5 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Already in the plan** — F4.1, feature-specs 3841–3876, plans digsites and village trader buildings. The applicable destination is a fossil deposit.
- **Cost and risk:** Cost follows loaded candidate chunks, structures and eligible players. Do not scan the whole herd or load remote regions — save counts and reject duplicate population registrations.

### G74. Explorer maps and destination tags

- **Rows:** 507–512, 1125, 1900, 1983 (9).
- **What it is:** An explorer map resolves a particular roost structure tag, letting a trader direct a visitor to a known destination. The cliff roost map is consumed on success to create a vanilla map with a red X using search radius 200. The Strike map has no matching destination tag, trader or creative entry and is unreachable. [06 §4 Items · ModItems.java:58, DragonRoostMapItem.java:63 · 06 §4 Items · ModItems.java:99, DragonRoostMapItem.java:63 · 05 §§1–2; 06 §1 implementation map · DragonRoostMapTrade.java:13; FixedTrade.java:11]
- **In the paper today:** P19, design D13.
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils.
- **Verdict on merit:** Same. A map to the next digsite extends the fossil hunt through familiar map mechanics.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F4.1, “Paleontologist trades,” already sells digsite maps — P19/design D13 uses the existing maps on the first-fossil visit.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

### G75. First milestone visit and wandering trader stock

- **Rows:** 513–525, 687–692 (19).
- **What it is:** A first iron milestone can introduce the Drifter — later attempts use a separate timed roll. He leaves after a limited stay and offers food, equipment and maps. First iron unlocks a Drifter attempt per player, sampling up to ten ground sites with independent offsets −48 to +47 in each horizontal axis. [06 §§1–4 · DrifterSpawnHandler.java:54, DrifterSpawnHandler.java:115; FixedTrade.java:11 · 06 §§1–4 · DrifterSpawnHandler.java:74 · 06 §§1–4 · DrifterSpawnHandler.java:139]
- **In the paper today:** P19, design D13.
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils.
- **Verdict on merit:** Nublar better. One reliable introduction to digsite maps fits the first fossil better than repeated wandering combat suppliers.
- **Ruling in the way:** P19/design D13 limits the first-fossil visit to one and to existing digsite maps. Keep the single visit — it teaches map trading without an unlimited source of travelling suppliers.
- **Proposals:**
  - **a. Already in the plan** — F4.1 plans the paleontologist and map stock. P19/design D13 already answers the one-time visit question.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

### G76. Resident villager profession and levelled trades

- **Rows:** 526–535 (10).
- **What it is:** A resident Hooligan unlocks different goods and increasingly specialized roost maps through five profession levels. A level 1 Hooligan sells a book for one iron. [06 §4 Trades · ModForgeEvents.java:26 · 06 §4 Trades · ModForgeEvents.java:32 · 06 §4 Trades · ModForgeEvents.java:56]
- **In the paper today:** P19, design D13 (visitor trade subset).
- **What Nublar has for the same job:** Planned F4.1 uses a paleontologist, a lab-machine workstation and mapped digsite offers. P19/design D13 approves a separate maps-only introductory visit after the first fossil.
- **Verdict on merit:** Nublar better. A resident paleontologist supports repeated fossil expeditions and can use the existing village economy.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F4.1, feature-specs 3877–3934, specifies the resident paleontologist, lab-machine workstation and digsite-map trades.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

### G77. Observer-specific field discovery and completion

- **Rows:** 538–549, 567–568, 744, 1515, 1732, 1735–1736, 1798, 3252, 3370 (22).
- **What it is:** Each observer learns separate facts from actual encounters and actions, with unknown rumours, completion percentages and unread markers. Variant discovery can progress separately from the base species. Meeting within 32 blocks grants an encounter even without a look test. [06 §§1,2,6 · EncounterDetectionSystem.java:11; companion design D9 · 06 §§1,2,6 · AskReading.java:139, DragonBase.java:144 · 06 §§1,2,6 · Lore.java:190; 06 §9 BoD 1.4, 2026-10-27]
- **In the paper today:** B1, design D9 · verdict row: “Progression. Does a player unlock species facts by watching?”
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Same. Seeing an animal do something is a better reason to unlock a fact than walking past a cage once.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Later** — Tablet backlog. Use B1/design D9 for player-specific evidence and the fourth advancement — do not issue a second design for the same discovery rules.
  - **b. Needs art** — The animated in-hand tablet model required by B1/design D9. The Art list names tablet parts at F1.12, but contains no approved animated guide model — the guide waits for the artist’s model.
- **Cost and risk:** Polling all 100 animals against five visitors would examine 500 pairs per pass. Deliver qualified observation events to actual observers — persist each newly discovered fact once.

### G78. Guide index and species-page types

- **Rows:** 536, 550, 552–556, 1088, 1092, 1521, 1758, 3371–3372 (13).
- **What it is:** The class index leads to identity, diet, habitat and nature spreads. Unknown sections use rumour text and pack data can supply the species account. The index links classes, owned animals, tracked marks and manual with a font switch. The Tidal chapter is empty in the shipped roster. [06 §§1,2,6 · IndexSpread.java:48 · 06 §§1,2,6 · SpeciesFacts.java:153, FoodIcon.java:8 · 05 §§1–2; 06 §§2–6 · SpeciesFacts.java:153; Lore.java:56]
- **In the paper today:** B1, design D9, L5.
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Same. Data-built species pages stay current when a pack changes a diet or habitat.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Later** — Tablet B1. Use L5’s shared species data to populate diet, habitat and behaviour on one species page before templating additional species.
- **Cost and risk:** At 100 animals dispatch observed events or a requested page, never a full animal-by-player poll every tick. The client draws the open page — store per-player records and validate ownership and text length.

### G79. Individual profiles and park roster

- **Rows:** 537, 557–559, 561–562, 596–597, 1737–1738, 1788, 3105 (12).
- **What it is:** The personal animal index opens individual condition, direction, bond and relationship details — an ownership check also gates the equipment query. The My Dragons index paginates owned animals ten per spread with bond word and pin. [06 §§1,2,6 · DragonListSpread.java:27; ClientDragonRegistry.java:7; DragonRegistryEntry.java:12; 06 §9 BoD 1.4, 2026-10-27 · 06 §§1,2,6 · DragonPageSpread.java:495, BookCompass.java:10; ClientDragonPages.java:13 · 06 §§4–6 · OpenDragonGUIFromBookMessage.java:30, RenameDragonMessage.java:40]
- **In the paper today:** B2 · 3.5 Relationship history page for an owned animal.
- **What Nublar has for the same job:** Approved tablet backlog B2. The tablet lists all park animals with reasons rather than requiring the player to tame every individual.
- **Verdict on merit:** Nublar better. A park-wide list finds animals regardless of who tamed them.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Later** — Tablet B2. B2 already carries the whole-park register. Test one park containing 100 animals, including two owners and at least one animal in an unloaded chunk.
- **Cost and risk:** At 100 animals dispatch observed events or a requested page, never a full animal-by-player poll every tick. The client draws the open page — store per-player records and validate ownership and text length.

### G80. Private species, variant and individual notes

- **Rows:** 563–566 (4).
- **What it is:** Free text is stored separately for species, variants and individual UUIDs. Editing transmits bounded text from the current observer. A notes message reads at most 100 pages of 1024 characters each. [06 §§1,2,6 · NotesSpread.java:10, SaveNotesMessage.java:13; 06 §9 BoD 1.4, 2026-10-27 · 06 §§1,2,6 · DragonNotesSpread.java:8, SaveNotesMessage.java:13; NotesPad.java:13 · 06 §§1,2,6 · SaveNotesMessage.java:13]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** B1/design D9 approves the later per-player observed-fact guide and B2 the park roster. Nothing specifies editable private prose attached to an animal.
- **Verdict on merit:** Gap (Nublar has nothing for it). Private observations can record a breeding or treatment history without exposing hidden values.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Decision** — May a keeper write private tablet notes about an individual animal? Today: B1 records observed facts and B2 lists park animals — neither grants editable notes. Options: Keep generated facts only, allow species notes, or add private UUID-keyed animal notes. Recommendation: Start with one private note of at most 512 characters per animal, saved on edit, for treatment and breeding records. Package: Tablet backlog.
  - **b. Later** — Tablet backlog. Prototype the decision with one 512-character individual note and two players editing their own notes about the same animal.
- **Cost and risk:** At 100 animals dispatch observed events or a requested page, never a full animal-by-player poll every tick. The client draws the open page — store per-player records and validate ownership and text length.

### G81. Guide presentation and readable font

- **Rows:** 569–573, 589–590, 743, 763–766, 1093, 1733–1734, 1765, 3102 (17).
- **What it is:** Page turns, layered paper, discovery strips and a first-use hint communicate progress — an optional readable typeface and development layout tools alter presentation. A page slides across the 384×256 book during navigation. [06 §§1,2,6 · BookOfDragonsScreen.java:19, PageTurnLesson.java:13; BookDepth.java:18; PageTurn.java:25; PageTurnGlow.java:23 · 05 §2 Genome, Stat sheet, Taming and Roosts; 06 §§2–6 · BookText.java:25]
- **In the paper today:** B1, design D9, L5.
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Theirs better. Readable type and unread markers help a keeper consult the guide in the field.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Improve** — Give the tablet a readable-font option and show an unread mark only when at least one previously unknown fact is recorded. Package: Tablet backlog. Cost at 100 animals: Local font selection and one changed observer entry per new fact — no park-wide updates.
  - **b. Later** — Tablet backlog. Carry B1/D9 and L5. Test the guide at two GUI scales and in readable type with every fact still undiscovered.
- **Cost and risk:** At 100 animals dispatch observed events or a requested page, never a full animal-by-player poll every tick. The client draws the open page — store per-player records and validate ownership and text length.

### G82. Persistent animal-to-animal relationships

- **Rows:** 577, 1451, 1781, 1790–1791, 2674–2675, 2678–2679, 2682–2683, 2686–2687, 2690–2691, 2694–2696, 2698–2700, 2703–2704, 2707–2708, 2711–2712, 2715–2734, 3103–3104 (49).
- **What it is:** Live, recent and long-term relation records have separate caps and forgetting rules. Conflicting copies and crowds have caused lost relationships in multiplayer. The release's memory settings keep 32 recent non-visible records and up to 100 long-term records from familiarity .2 after 48000 ticks away. [06 §§1,2,6 · assets/book/rider_manual.json:peace · 05 §2 Genome, Stat sheet, Taming and Roosts; 06 §§2–6 · MemorySheet.java:7; SocialBook.java:172; 06 §9 BoD 1.4.2, 2026-11-18; fauna/mind.json:memory · 05 §2 Genome, Stat sheet, Taming and Roosts; 06 §§2–6 · SocialBook.java:154]
- **In the paper today:** verdict row: “Does an animal know other animals as individuals, with a graded relation?” · 3.5 Relationship history page for an owned animal.
- **What Nublar has for the same job:** Built Dinosaur has family/group/leader state — planned F2.5 keeps a one-day fight record for rank. The verdict table explicitly declines a general animal-to-animal affinity ledger — design D1 is separate keeper and attacker memory.
- **Verdict on merit:** Nublar better. Herd membership and a few meaningful partners matter more than a full contact graph at park scale.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Already in the plan** — F2.5 already stores herd membership, ranked relationships and breeding partners. The ledger’s 32 recent plus 100 long-term acquaintances would add a separate relationship graph.
  - **b. Not for Nublar** — Do not store 32 recent plus 100 long-term social rows per animal or resolve duplicates by taking the higher affinity — preserve the authoritative keeper row and the bounded group record instead.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

### G83. Creative spawn eggs, tab and operator tools

- **Rows:** 677–686, 698–700, 834, 1517, 1950 (16).
- **What it is:** Registered creative eggs, an operator tame stick, gene shuffle and book commands expose testing routes outside ordinary survival. An operator-level-two creative stick instantly tames, fills bond to 1000, equips a saddle and sets Stay. The debug-toggle message has no live sender in this release. [06 §§2,4 · ModItems.java:144 · 06 §§1–4 · DragonDebugTameStick.java:22 · 06 §§1–4 · GeneShuffle.java:31]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built DebugStick. F2.6 I4/design D6 plans a keeper-facing explanation of the last detection result.
- **Verdict on merit:** Theirs better. Producing a known specimen or genotype speeds park testing without changing survival.
- **Ruling in the way:** none. The implementation detail can be settled in F1.5 Sequencer diagnostics within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Add one operator-only preset inspection action that displays the actual species-clamped result and leaves the selected animal and survival inventory unchanged. Package: F1.5 Sequencer diagnostics. Cost at 100 animals: One calculation per operator request and no scanning of the other 99 animals.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

### G84. Name-triggered skins and alternate art packs

- **Rows:** 1098, 1164, 1767, 3783–3793 (14).
- **What it is:** A matching custom name selects a predefined appearance — nicknames can therefore change what a visitor sees without a genetic edit. A custom name can select a predefined species skin. [05 §2 Pack authoring, 06 §8 · assets/bookofdragons/nametags/_template.json:stormfly; DragonNames.java:8; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Pack folders; 06 §§8–9 · assets/bookofdragons/nametags/deadly_nadder.json:Stormfly]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Nublar better. Inherited appearances are useful in a breeding record — changing coats by renaming obscures them.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — Inherited appearances are useful in a breeding record — changing coats by renaming obscures them.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

### G85. Wind sampling and response

- **Rows:** 101, 717–720, 724, 1144, 1208–1209, 1564–1569 (15).
- **What it is:** An optional wind provider and shared tuning control flight drift, lean, sway, membranes, attack particles and ridge lift. fullStrength sets the wind strength treated as full (default 1.15, range 0.1–3.0). [06 §7 · ModCommonConfig.java:75 · 06 §7 · ModCommonConfig.java:86 · 05 §§1–2 Physics sheet · fauna/physics.json:flight.ridge_lift]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. Crosswinds give a later flyer a learnable response to weather.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Sample one wind vector per active local flight group and compare a calm run with a crosswind run before enabling drift or ridge lift.
- **Cost and risk:** Cache a local sample for nearby airborne animals with the same environment. Work follows active flight rather than 100 residents — the server owns drift, the client may add visual lean.

### G86. Seat camera, perspective, springs and wall clearance

- **Rows:** 96–97, 726–742, 752, 777, 1197–1198, 1203–1204, 1752, 1766, 1945 (28).
- **What it is:** A species seat supplies the viewpoint — camera distance, saved perspective, FOV, spring behaviour and collision determine how a ride feels to the player. thirdPersonDistance sets chase distance in blocks (default 8.0, range 4.0–100.0). [06 §7 · ModClientConfig.java:72 · 06 §7 · ModClientConfig.java:116 · 06 §7 · ModClientConfig.java:138]
- **In the paper today:** L1 · verdict row: “Camera. Is a mount camera specified?”
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** Same. The saved perspective and wall-safe seat camera remove common sources of discomfort.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. L1 carries the seat, wall test and restored view. Evaluate optional camera springs in both first and third person after wall clearance.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G87. Mounted instruments and configurable reticle

- **Rows:** 754–758, 784–791, 1965 (14).
- **What it is:** The mounted display replaces or suppresses vanilla bars, displays resources and abilities, and points a configurable reticle toward a potential target. A third-person reticle places a 20-pixel marker on the locked target. [06 §§2,5–7 · RiderHud.java:26]
- **In the paper today:** L1 (comfort switches only).
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** Theirs better. A rider can read stamina and aim while keeping nearby obstructions in view.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Start with one stamina gauge for the ridden individual and a target indicator only when that animal can use an aimed action.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

### G88. Rider seating and model-layer poses

- **Rows:** 1100, 1166, 1172–1174, 1188–1189 (7).
- **What it is:** Seat profiles and the renderer transform rider, cape and equipment layers on different body shapes. L1 identifies the rider animation assets needed for later mounts. Pack authors edit seat and mounted pose offsets, timing and blending in bod/assets/bookofdragons/rider_poses (9 shipped files). [05 §2 Pack folder index · assets/bookofdragons/rider_poses/deadly_nadder.json:seat · 05 §1 Mixins · CapeLayerRiderMixin.java:17 · 05 §1 Mixins · PlayerModelRiderPoseMixin.java:18]
- **In the paper today:** L1.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** Theirs better. Mirrored lean and species seat offsets keep the rider attached to different body shapes.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. L1 already lists the seat and four rider poses. Check the rider, cape and equipment mesh at the same draw transform on the three D487 species.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

### G89. Species voice banks, range and subtitles

- **Rows:** 803–807, 810, 814–815, 1111, 1518, 3528–3755 (238).
- **What it is:** Species map named actions to sound events, pitch, variation and audible range. Silence is an authored option, and registered samples have their own attenuation and subtitles. Authored audible distances are 20 ordinary, 48 call/roar/dive, 80 Fury dive, 24/30/36 flap and 64 whistle, independent of AI hearing radius. [05 §2 Sound · FaunaSoundHelper.java:66 · 05 §2 Sound · SoundRanges.java:27; SoundRange.java:3 · 06 §§1–4,8 · ModSounds.java:10, assets/bookofdragons/sounds.json:nightfury_idle]
- **In the paper today:** C5 (sound-marker timing only).
- **What Nublar has for the same job:** Planned F2.3, D349–352/D405. Species calls play with subtitles, varied pitch and volume — nearest four per species supply the audible herd footsteps.
- **Verdict on merit:** Nublar better. Distinct calls, subtitles and hatchling recordings make exhibits recognisable from out of view.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D349–352 and D405/F2.3 specify per-species recordings, independent calls, subtitles, pitch variation and the four-nearest footstep pool.
- **Cost and risk:** 100 distinct calls can coincide. D349 retains real calls while D405 pools footfalls per listener — audio decoding and mixing are client costs, without any reason to serialize a playhead.

### G90. Per-animal voice gates

- **Rows:** 808–809 (2).
- **What it is:** Each animal spaces repetitions of the same call — locally generated flap sounds bypass the ordinary gate. Two animals have independent gates. A per-animal voice gate spaces repeated plays of the same voice by 20 ticks. [05 §2 Sound · VoiceGate.java:7 · 05 §2 Sound · FaunaSoundHelper.java:83]
- **In the paper today:** C5 (duplicate at clip boundary).
- **What Nublar has for the same job:** Planned F2.3, D349–352/D405. Species calls play with subtitles, varied pitch and volume — nearest four per species supply the audible herd footsteps.
- **Verdict on merit:** Theirs better. Rejecting duplicate starts preserves calls without silencing another animal calling nearby.
- **Ruling in the way:** D349 requires every distinct call to play. Keep distinct calls audible and deduplicate only a repeated playback of the same occurrence.
- **Proposals:**
  - **a. Improve** — Deduplicate the same animal, sound slot and action occurrence within 20 ticks while allowing a distinct deliberate call and calls by other animals. Package: F2.3 species audio. Cost at 100 animals: One lookup per attempted repeat — at most one bounded stamp per active slot and animal, with no periodic broadcast.
- **Cost and risk:** At most one bounded occurrence stamp per active sound slot per animal. A duplicate trigger sends zero new playback, but a simultaneous call from another UUID must still sound.

### G91. Network routing, login projections and payload bounds

- **Rows:** 829, 877–880, 882, 1906, 1952, 3242 (9).
- **What it is:** The engine routes server messages by recipient and sends static datasets on join. Oversize serialized data warns but still travels as a whole. FAUNA requires protocol 9 and Book of Dragons separately requires protocol 7 with direction-specific codecs. [05 §2 Network · FaunaNetwork.java:115, ControlNetwork.java:34 · 05 §2 Network · NeoForgeNetwork.java:107; Channel.java:10; NetworkFactory.java:5; PacketContext.java:6; ClientPacketHandler.java:19 · 05 §2 Network · DataSync.java:40, SyncDataPacket.java:20]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built cross-loader species loading in SpeciesReloadListener (M0.P2/M0.B00). Exact transport and adapter guarantees beyond the species projection need a separate check.
- **Verdict on merit:** Theirs better. A bounded login snapshot and targeted updates let a busy park load without broadcasting all animals to all players.
- **Ruling in the way:** none. The implementation detail can be settled in M0.B00 cross-loader sync within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Set a measured upper bound for a login projection, split it into chunks of at most 64 KiB, and reject an over-length declared chunk before allocation. Package: M0.B00 cross-loader sync. Cost at 100 animals: No periodic traffic for 100 existing animals — at most 64 KiB temporary payload per chunk per joining client.
  - **b. Later** — BH.1 performance. Measure one initial login and a simultaneous five-player rejoin at 100 animals before committing to payload sizes.
- **Cost and risk:** Login cost follows players times the static payload, not 100 ordinary entity ticks. Chunk oversized datasets and bound declared lengths before allocation — keep ownership-sensitive deltas private.

### G92. Multipart restore and reported hit geometry

- **Rows:** 824, 884–887, 1181, 1216, 1777, 1813 (9).
- **What it is:** An elected renderer reports posed hit parts to the server — there are validation, stale-report and no-renderer cases. Storing and restoring an entity also tests whether a single hit-part set survives. The server elects a rider or spectator-excluding part reporter within 48 blocks and retains it to 56. [05 §2 Network · FaunaMultipartComponent.java:159, ReporterElection.java:9 · 05 §2 Network · PartReport.java:7 · 05 §§1,2 Platform boundary, 06 §§1,8–9 · DragonBase.java:389, FaunaMultipartComponent.java:36]
- **In the paper today:** C1 · 3.5 Hit parts placed from a client’s rendered pose · verdict row: “Combat. Does the server place hit parts without a client's rendered pose?”
- **What Nublar has for the same job:** Built Dinosaur as the entity foundation. F2.1/D403 plans server-located body parts — C1 carries the one-set restore test and I8 carries protection against a repeated strike.
- **Verdict on merit:** Nublar better. Server geometry keeps collision independent of which visitor is watching the animal.
- **Ruling in the way:** D403 gives the server authority over body parts. Keep the server authoritative: two visitors looking from opposite sides of a fence must see the same damage outcome.
- **Proposals:**
  - **a. Already in the plan** — D403/F2.1 uses server-side section geometry, with the parent returned once for sweeps. C1 adds save-and-restore as a regression case.
- **Cost and risk:** 100 multipart residents can multiply the broad-phase array by the part count. Use server section buckets, reconstruct each set once on load and reject client pose as damage authority.

### G93. Visual emitter shape, colour, geometry and seeded playback

- **Rows:** 843, 988–989, 996–1008, 1013, 1018–1024, 1035–1042, 1049–1051, 1058–1061, 1069, 1074, 1081–1087, 1481–1485, 1511, 1978–1979, 3381, 3385, 3411–3418, 3492–3499 (74).
- **What it is:** A recipe decides where, when and how many visual particles to emit. The client can reconstruct bursts from a seed and phase rather than synchronizing each particle. A visual emitter can attach to the source, the projectile or the impact point. The WD rings visual emitter is unused. [05 §2 Attack field defaults · VisualEmitter.java:15 · 05 §2 Attack field defaults · EmissionConfig.java:19 · 05 §2 Attack field defaults · BreathReplay.java:11, BreathRandom.java:7]
- **In the paper today:** 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Nublar better. A bounded set of ordinary effects can communicate a spit or warning at park scale.
- **Ruling in the way:** D69/D355 retain ordinary rendering without a mod-specific shader. Keep the graphics rule, since the six-species park must remain usable on both loaders with ordinary rendering.
- **Proposals:**
  - **a. Not for Nublar** — A bounded set of ordinary effects can communicate a spit or warning at park scale.
- **Cost and risk:** Cost scales with visible particle count, affected light positions and viewers. Keep gameplay collision server-side and cap client emitters or temporary lights — do not persist cosmetic particles.

### G94. Projectile motion and impact responses

- **Rows:** 984, 992, 1011, 1016, 1027, 1032, 1045, 1054, 1065, 1072, 1077, 1480, 1500–1510, 3434–3439, 3500–3509 (39).
- **What it is:** A projectile can extinguish in water, slide with friction or follow an ordered list of gravity, buoyancy, drag, ring and wind modifiers. Slide impact reflects a carrier with default bounciness .35, friction .88 and at most three bounces. The WD rings impact recipe is unreachable in shipped combat. [05 §2 Attack field defaults · ExtinguishEffect.java:16, ExtinguishImpact.java:6 · 05 §2 Attack field defaults · SlideEffect.java:16, SlideImpact.java:10 · 05 §2 Attack field defaults · GravityMod.java:11]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned D504/F2.3 draws a ragged glob in an arc. F2.6/D505 sets 1.5 blocks/tick and a 0.2 × horizontal-distance aim rise. No general modifier chain is defined.
- **Verdict on merit:** Theirs better. Predictable drop and an explicit water impact let a keeper learn how a small spit travels.
- **Ruling in the way:** none. Keep this with F2.6 Dilophosaurus so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F2.6 Dilophosaurus. Test one submerged shot and one wall impact on an identical launch, using the fixed spit damage — defer general modifier chains unless a second projectile needs them.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

### G95. Muzzle socket and flash overlay

- **Rows:** 986, 994, 1047, 1056, 1067, 1079, 1495–1496, 3378, 3387, 3449–3454 (16).
- **What it is:** A muzzle definition names a bone and local offset and can draw a charge-dependent glow or texture at the mouth. A muzzle overlay can fade a texture or vary palette glow size from .2 to .8. [05 §2 Attack field defaults · MuzzleConfig.java:15, MuzzleAnchor.java:9 · 05 §2 Attack field defaults · MuzzleConfig.java:47]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** F2.6/D505 plans release on tick 7 of the 1.92-second spit clip when the mouth is widest, and F2.3/D504 supplies the visual glob. There is no pack-authored muzzle-offset table.
- **Verdict on merit:** Theirs better. An authored mouth socket makes the warning and the visible shot agree on their origin.
- **Ruling in the way:** D403 gives the server authority over body parts. Keep the server authoritative: two visitors looking from opposite sides of a fence must see the same damage outcome.
- **Proposals:**
  - **a. Later** — F2.6 Dilophosaurus. D505 already specifies the tick-7 release. Check one mouth locator at two growth sizes so a displayed glob leaves the point used by the server.
- **Cost and risk:** One socket transform per active shot among 100 animals — use the existing pose, render the effect locally and let the server choose the origin so clients cannot shoot around walls.

### G96. Temporary world lighting from attacks

- **Rows:** 985, 993, 1017, 1028, 1033, 1046, 1055, 1066, 1078, 1497–1499, 3388, 3440–3448 (22).
- **What it is:** Source lights, moving projectile lights and brief impact lights place temporary light in the world. A per-level ledger limits and removes them. Dynamic light can follow source and projectile at level 15 every two ticks for four ticks, spaced two blocks with up to eight points by default. [05 §2 Attack field defaults · LightConfig.java:11 · 05 §2 Attack field defaults · LightScribe.java:27, LightLedger.java:9; LightScribeData.java:14; LightScribeEvents.java:10]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. None of the planned dinosaurs has luminous spit or a light-producing defensive display.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — None of the planned dinosaurs has luminous spit or a light-producing defensive display.
- **Cost and risk:** Cost scales with visible particle count, affected light positions and viewers. Keep gameplay collision server-side and cap client emitters or temporary lights — do not persist cosmetic particles.

### G97. Resource-pack models, localization and atlases

- **Rows:** 1091, 1094–1097, 1099, 1102, 1138–1139, 1747, 1784, 3101 (12).
- **What it is:** Resource folders supply block states, model parents, textures, languages and atlas sources — the host resolves a namespaced visual resource before drawing. Pack authors edit block state alternatives and multipart selection in bod/assets/bookofdragons/blockstates (12 shipped files). [05 §2 Pack folder index · assets/bookofdragons/blockstates/placeable_gronckle_scales.json:multipart · 05 §2 Pack folder index · assets/bookofdragons/lang/de_de.json:advancements.bookofdragons.dragon_hunter.description · 05 §2 Pack folder index · assets/minecraft/atlases/blocks.json:sources]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Same. Ordinary resource packs can supply names and art without changing animal saves.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.2/F2.3 uses species textures and named assets in ordinary resource packs — D69 retains the vanilla-compatible render path.
- **Cost and risk:** At 100 distinct skins the primary pressure is client cache or GPU memory — static resources need no animal tick or save. Bound client allocation and never accept appearance data as proof of a hit.

### G98. Clip slots, layered pose and expression signals

- **Rows:** 836, 1089–1090, 1101, 1787, 1806–1808, 1828, 1837–1838, 1910, 1961–1964 (16).
- **What it is:** Shared or species-specific bindings connect an action to a clip, expression or procedural look target independently of the gameplay data. Pack authors edit bindings that associate named controller states, animation layers and events with species in bod/assets/bookofdragons/animation_bindings (11 shipped files). [05 §2 Pack folder index · assets/bookofdragons/animation_bindings/deadly_nadder.json:extends · 05 §§1–2; 06 §1 implementation map · FaunaAnimator.java:21; FaunaDispatcher.java:11 · 05 §§1–2; 06 §1 implementation map · HeadGazes.java:15; FaunaHeadTrackingSystem.java:18; HeadLookSolver.java:6; FaunaLookControl.java:6]
- **In the paper today:** verdict row: “Animation. Are masked layers and blends from the current pose specified?” · verdict row: “Can a pack rebind animation states to clips?”
- **What Nublar has for the same job:** Planned F2.3. Species clips drive footfalls and body actions, with reduced distant pose work under P20/I5/design D8.
- **Verdict on merit:** Theirs better. Named slots allow species with different clips to share the same behaviour.
- **Ruling in the way:** none. The implementation detail can be settled in F2.3 animation bindings within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — For F2.3’s existing data-defined idle pool, resolve each listed clip at resource reload, name a missing clip once per species and send zero per-tick animation strings. Package: F2.3 animation bindings. Cost at 100 animals: One shared table per species on reload and one lookup per action transition at 100 animals.
- **Cost and risk:** For 100 visible animals client cost follows active clips and distance — bind slots on reload and publish transitions rather than per-frame poses. Reject missing required slots at data load.

### G99. Species assembly and pack registration

- **Rows:** 1112, 1145, 1918, 1953, 1956, 1958, 2805–2814 (16).
- **What it is:** The host installs known entity types and species readers in code, then supplies profiles and species-specific resources — adding data alone does not register a new dragon entity. A host is registered in Java, with a species class, component profile, renderer wrapper and cross-registry identifiers before packs can tune it. [05 §2 Pack authoring, 06 §8 · DeadlynadderEntity.java:25, ModEntities.java:28 · 05 §1 Entity and world routes; 06 §1 · BookOfDragons.java:60; ModEntities.java:28; ModBlocks.java:17; ModItems.java:30 · 06 §§1,3,8; 05 §1 entity route · DeadlynadderEntity.java:16; DeadlyNadderRenderer.java:8; fauna/species/deadly_nadder.json:identity]
- **In the paper today:** verdict row: “Data. Can a pack tune AI curves and animation bindings, not only species values?” · verdict row: “What happens to a bad species file?” · verdict row: “Entity code. Can a pack add a new creature with species data alone?”
- **What Nublar has for the same job:** Built SpeciesReloadListener and SpeciesData, M0.B00 (engineering-backlog 557–580 — species-data-reference). A common reload reads species JSON and login projects size, name and variants.
- **Verdict on merit:** Nublar better. A shared dinosaur entity reading species data lowers the cost of adding a new exhibit species.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — M0.B00, engineering-backlog 557–580 and species-data-reference lines 5–15, loads validated data records on both loaders through one common listener.
- **Cost and risk:** A pack or loader creates shared records once — 100 animals reuse them. Client projection changes on reload or join — partial publication or malformed external data is the main risk.

### G100. Pack validation and last usable data

- **Rows:** 1146–1148, 1150–1153, 1155–1156, 1158, 1760–1761, 3240 (13).
- **What it is:** Different readers handle collisions, bad references and malformed overlays differently. A template may be skipped and some earlier pack layers may survive rejection of a later one. Two resource IDs resolving to the same species candidate produce a collision warning. The source parser ignores allow_downgrade and the nested pool-level link_group. [05 §2 Pack authoring, 06 §8 · SpeciesAssets.java:100 · 05 §2 Pack authoring, 06 §8 · VariantGameplay.java:39 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · SpeciesGeneticsJsonLoader.java:49; SpeciesGeneticsJsonLoader.java:93]
- **In the paper today:** verdict row: “What happens to a bad species file?”
- **What Nublar has for the same job:** Built SpeciesReloadListener names the file and invalid field, then uses the matching built-in or fallback record (M0.B00, engineering-backlog 638–645). There is no specified transaction across multiple genotype layers.
- **Verdict on merit:** Theirs better. Errors should identify the offending species and leave valid animals usable.
- **Ruling in the way:** none. The implementation detail can be settled in M0.B00 species data within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — At reload, detect two resources claiming one logical species, log both IDs once and reject the conflict before publishing a map. Package: M0.B00 species data. Cost at 100 animals: One map pass per reload and zero extra work per tick at 100 animals.
  - **b. Improve** — Keep one documented sample outside the loadable species set and test that it contributes zero registered species. Package: M0.B00 pack format. Cost at 100 animals: One reload assertion — zero animal or network work.
  - **c. Improve** — Validate referenced items and attack IDs together before publishing a species or variant, and report its ID and offending reference. Package: F2.1 species data. Cost at 100 animals: A lookup per reference on reload — zero extra per-animal work.
  - **d. Improve** — Apply an ordered genetic pack as one validated result — one failed layer leaves the previous published set intact and emits one diagnostic. Package: Post-Beta data-pack genetics, D30. Cost at 100 animals: One staging copy per reload — zero per-tick cost for 100 adults.
  - **e. Improve** — Isolate a rejected optional appearance variant from its valid base species — omit that variant, name it once, and verify the base can still hatch. Package: F2.2 appearance. Cost at 100 animals: One validation pass on reload and no extra tick work for 100 animals.
  - **f. Already in the plan** — M0.B00 already rejects a bad species file with a named error and uses a validated built-in or fallback record (engineering-backlog 638–645, 685–691). (Take now row 1760.)
- **Cost and risk:** A pack or loader creates shared records once — 100 animals reuse them. Client projection changes on reload or join — partial publication or malformed external data is the main risk.

### G101. Genetic pack discovery and priority

- **Rows:** 1109, 1162, 1754–1756, 1936 (6).
- **What it is:** The host can discover additional species genetics in an external pack folder and install them in priority order. Data-defined appearance pools and Java-defined gene effects have different compatibility costs. Pack authors edit species genome and pool definitions in bod/data/bookofdragons/fauna/genetics (11 shipped files). [05 §2 Pack folder index · data/bookofdragons/fauna/genetics/_template.json:attributes · 05 §2 Pack authoring, 06 §8 · ModEvents.java:59 · 06 §9 history · SpeciesGeneticsJsonLoader.java:49]
- **In the paper today:** verdict row: “Data. Can a pack tune AI curves and animation bindings, not only species values?”
- **What Nublar has for the same job:** Built GeneTable is the Java registry foundation. D30/F1.5 keeps gene effects in code during Beta and explicitly parks pack-authored gene definitions until after Beta.
- **Verdict on merit:** Same. A pack can extend a gene pool without republishing every species or changing a living animal.
- **Ruling in the way:** D30 keeps gene effects in a Java registry during Beta — editable pack definitions are post-Beta. Keep the Beta boundary so a changing registry cannot invalidate the first generation of edited animals.
- **Proposals:**
  - **a. Improve** — Reject an unsupported gene-pack version before merging it and show the pack ID once — ordinary species data and existing genomes stay readable. Package: Post-Beta data-pack genetics, D30. Cost at 100 animals: One check per opened pack and zero work per ticking animal.
  - **b. Already in the plan** — F1.5/D30 already assigns data-pack-editable gene definitions to the post-Beta backlog and uses a Java registry during Beta. (Take now row 1754.)
- **Cost and risk:** Shared gene packs load once, not per animal. On update 100 existing genomes keep their saved values — restrict inputs to validated pack resources.

### G102. Migrations and stable resource identifiers

- **Rows:** 1177–1180, 1742, 1744, 1940–1941 (8).
- **What it is:** Compatibility adapters upgrade identifiers, entity and item records and keep host and engine keys separate on disk. Per-player discovery attachments migrate legacy discovery data, while world saved data stores owner entries, whistle bodies, painted marks and snapshots. [06 §1 Network, §§5–6 · DragonDiscoveryAttachment.java:33, DragonRegistryData.java:22 · 06 §1 Network, §§5–6 · RenamedIds.java:7 · 05 §§1–2; 06 §1 implementation map · SaveKeys.java:5]
- **In the paper today:** I8 (living animals) · C1 (entity restore).
- **What Nublar has for the same job:** Built SpeciesReloadListener and SpeciesData, M0.B00 (engineering-backlog 557–580 — species-data-reference). A common reload reads species JSON and login projects size, name and variants.
- **Verdict on merit:** Same. Redirected identifiers let a keeper open the same DNA sample and find the same animal after an upgrade.
- **Ruling in the way:** none. The implementation detail can be settled in F1.9 save compatibility within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Round-trip one DNA item, one saved animal and one stored egg after a component-format change — require each to retain its species, quantity and private state. Package: F1.9 save compatibility. Cost at 100 animals: Three upgrade fixtures and one conversion per old record, with no repeated herd work.
  - **b. Improve** — Put new private component fields under one namespaced container and round-trip an unknown neighbouring field unchanged. Package: M0.B00 save compatibility. Cost at 100 animals: One container lookup at load/save — 100 loaded adults do no ongoing work.
  - **c. Already in the plan** — M0.B00, engineering-backlog 559–563, redirects renamed species and genes in DNA items and living animals. (Take now row 1744.)
- **Cost and risk:** A batch of 100 loads or saves performs at most one pass per record. Clients receive the relevant projected fields — UUID deduplication and atomic writes protect against duplicate bodies or lost items.

### G103. GPU renderer and third-party display adapters

- **Rows:** 1140, 1165, 1184, 1194–1196, 1757, 1773, 1778, 1792–1793, 1926–1929, 1946–1947 (17).
- **What it is:** A dedicated rendering backend needs buffer and shader accessors and compatibility work for third-party graphics and hardware. Historical fixes include invisible entities and vertex bursts. FAUNA 1.2 (12 November 2026): a Polytone incompatibility could hide entities and was fixed. [05 §1 Mixins · ShaderInstanceAccessor.java:8 · 06 §9 history · 06 §9, MRF]
- **In the paper today:** 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves · verdict row: “Rendering. Are like models drawn in one GPU batch?” · verdict row: “Do creatures draw with no own shader?”
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Nublar better. Ordinary rendering is easier to support on the two loaders and on visitors’ different graphics cards.
- **Ruling in the way:** D69/D355 retain ordinary rendering without a mod-specific shader. Keep the graphics rule, since the six-species park must remain usable on both loaders with ordinary rendering.
- **Proposals:**
  - **a. Not for Nublar** — Ordinary rendering is easier to support on the two loaders and on visitors’ different graphics cards.
- **Cost and risk:** At 100 distinct skins the primary pressure is client cache or GPU memory — static resources need no animal tick or save. Bound client allocation and never accept appearance data as proof of a hit.

### G104. Optional minimap species icons

- **Rows:** 1103, 1199–1200 (3).
- **What it is:** Two optional map integrations identify animals using species-specific radar imagery without changing server-side senses or tracking rules. An optional JourneyMap radar hook supplies species icons by reflection. [05 §§1,2 Platform boundary, 06 §§1,8–9 · JourneyMapIcons.java:15 · 05 §§1,2 Platform boundary, 06 §§1,8–9 · assets/xaerominimap/entity/icon/definition/bookofdragons/deadlynadder.json:variants]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** Gap (Nublar has nothing for it). Minimap users could recognise different paddock species without inspecting every marker.
- **Ruling in the way:** none. Keep this with Tracking beacon backlog so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — Tracking beacon backlog. Try one optional minimap provider and one species marker at a time — ask its API only about animals already tracked by that client.
  - **b. Needs art** — A dinosaur species marker sprite set sized for the selected minimap provider. The Art list has no provider-specific map icons — the integration waits for them.
- **Cost and risk:** Project only animals already tracked by the viewer. Up to 100 visible icons cost client draws — no new entity tracking, saves or hidden-position disclosures.

### G105. Loader services and version adapters

- **Rows:** 1210–1214, 1748, 1762–1763, 1795–1796, 1930, 1933, 1935, 1943, 1948–1949, 1951, 1955, 1957 (19).
- **What it is:** Common services adapt registries, events, menus and attributes to the loader. FAUNA 1.1 has no recovered changelog, and several early release claims are historical hints. BoD 1.4 (27 October 2026): the host gained a NeoForge 1.21.1 port. The legacy camera access-transformer entries are commented out. [05 §§1,2 Platform boundary, 06 §§1,8–9 · Services.java:20, NeoForgeServices.java:15 · 05 §§1,2 Platform boundary, 06 §§1,8–9 · Services.java:20, StackIOImpl.java:12 · 06 §9 history · 06 §9, MR 1.4; BookOfDragonsNeoForge.java:34]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built cross-loader species loading in SpeciesReloadListener (M0.P2/M0.B00). Exact transport and adapter guarantees beyond the species projection need a separate check.
- **Verdict on merit:** Same. Identical animal and item behaviour on both loaders avoids separate rules for multiplayer parks.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — M0.P2/M0.B00, engineering-backlog 36 and 557, share logic across the Fabric and NeoForge services on 26.2.
- **Cost and risk:** A pack or loader creates shared records once — 100 animals reuse them. Client projection changes on reload or join — partial publication or malformed external data is the main risk.

### G106. Optional-mod creature, item and biome tags

- **Rows:** 1122–1123, 1130–1131, 1225–1226, 1799, 1873, 1875 (9).
- **What it is:** Optional entity, item and biome tag entries let an installed pack participate without requiring every outside mod to load. Pack authors edit entity membership tags in bod/data/bookofdragons/tags/entity_type (6 shipped files). [05 §2 Pack folder index · data/bookofdragons/tags/entity_type/aquatic.json:replace · 06 §§3,4,8; 05 §2 Pack folder index · tags/item/dragon_food.json:values · 06 §9 and 08 topic 24 · 06 §9 MR 1.4.1; tags/item/dragon_food.json:values; tags/worldgen/biome/has_roost_cliff.json:values]
- **In the paper today:** 3.5 Reaction multiplier for other mods’ creatures (targeting scope only).
- **What Nublar has for the same job:** Built SpeciesReloadListener and SpeciesData, M0.B00 (engineering-backlog 557–580 — species-data-reference). A common reload reads species JSON and login projects size, name and variants.
- **Verdict on merit:** Same. Pack tags can add eligible food or a biome without introducing bespoke AI for another mod.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — M0.B00 and F2.4 reference item/biome diet tags and the species prey/avoid lists — optional tags need not install another mod.
- **Cost and risk:** A pack or loader creates shared records once — 100 animals reuse them. Client projection changes on reload or join — partial publication or malformed external data is the main risk.

### G107. Shoulder perching

- **Rows:** 1525–1526, 1836 (3).
- **What it is:** Terrible Terror can sit on its owner’s shoulder and remembers its footing — Hobgobbler’s drive lacks the working perch connection. The Hobgobbler includes a perch drive but has no usable shoulder perch unlike the tame Terror. [06 §§1–4,8 · DragonNatures.java:24, PerchInteractionHandler.java:8 · 06 §§1–4,8 · PerchMemory.java:11, ShoulderFooting.java:17]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A tiny dinosaur could ride a shoulder, but a second passenger attachment adds little to caring for groups.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A tiny dinosaur could ride a shoulder, but a second passenger attachment adds little to caring for groups.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

### G108. Stealing inventory and blocking chest lids

- **Rows:** 1167, 1527–1528, 1976 (4).
- **What it is:** A Terror can steal from a hand, while a Hobgobbler can sit on a chest and prevent its lid opening — the theft record can identify a victim. A Terrible Terror can pilfer a held item. [06 §§1–4,8 · DragonNatures.java:24, ChestBlockMixin.java:15]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. Investigating a keeper’s hand is plausible, but stealing lab inventory makes ordinary park work frustrating.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — Investigating a keeper’s hand is plausible, but stealing lab inventory makes ordinary park work frustrating.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

### G109. Leash range and breaking

- **Rows:** 1529 (1).
- **What it is:** The source checks distance from the holder and breaks an ordinary leash with an audible cue when the animal goes out of reach. An ordinary leash breaks with its sound once the holder is more than six blocks away. [06 §§1–4,8 · LeadComponent.java:17]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.0/F2.6, D496. A tame takes follow, stay or defend from the owner — D6 supplies a visible reason for the current order state. There is no planned leash range and breaking system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A lead could guide a juvenile, but a short rope on a full-grown adult undermines gates and herding.
- **Ruling in the way:** D496 retains three owner commands. Keep the three basic orders — an additional input mode needs a distinct handling job.
- **Proposals:**
  - **a. Not for Nublar** — A lead could guide a juvenile, but a short rope on a full-grown adult undermines gates and herding.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

### G110. Individual temperament and behaviour thresholds

- **Rows:** 1805, 2573–2632, 3088 (62).
- **What it is:** Species define six temperament ranges — an animal UUID seeds the draws and the values influence drive and care thresholds. deadly nadder draws aggression within 0.1–0.45 for its UUID-derived character. [05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:traits.aggression · 05 §2 Genome, Stat sheet, Taming and Roosts; 06 §§2–6 · Temper.java:15; Temper.java:30; 06 §9 BoD 1.4, 2026-10-27]
- **In the paper today:** P7, P21, P24, P25, P26, I3, designs D4 and D5 · 3.5 Personality from the animal’s ID · verdict row: “Behaviour choice. Do an animal's traits change which activity wins?” · verdict row: “Individuality. Can inherited, editable genes change temper or rank?” · verdict row: “Can one trait change more than one behaviour?”
- **What Nublar has for the same job:** Planned F2.0. CORE and ordered activity priorities arbitrate behaviour — data and genes vary thresholds inside eligible activities.
- **Verdict on merit:** Nublar better. Heritable behaviour gives a breeder control that an invisible UUID roll cannot provide.
- **Ruling in the way:** P26/design D4 fixes intelligence at the gene-adjusted species midpoint. Keep the gene-adjusted midpoint so a deliberate edit has a reproducible gameplay effect.
- **Proposals:**
  - **a. Already in the plan** — F2.0, “How genes change behaviour,” ties variation to editable inherited traits — designs D4/D5 and P21/P24–P26 carry the newly approved values.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

### G111. Sight, blind spots and observer geometry

- **Rows:** 2633–2636, 2638–2640, 2642–2644, 2646–2648, 2650–2652, 2654–2656, 2658–2660, 2662–2664, 2666–2668, 2670–2672 (31).
- **What it is:** Species tune radius, cone angles, a close blind area and night vision — these inputs govern which observers or threats an animal can see. deadly nadder uses sight radius in blocks 52. [05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:senses.sightRadius · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:senses.blindSpot]
- **In the paper today:** P3, P15, P22, I4, designs D1, D6 and D10 · verdict row: “Senses. Is sight fully specified?”
- **What Nublar has for the same job:** Built NearbyDinosaurSensor finds nearby entities. Planned F2.6 checks player activity — P15/P22/design D10 add cone, light, distance and size, with a close blind spot set to zero on the six Beta species.
- **Verdict on merit:** Nublar better. Specified sight terms let a keeper understand and reproduce an approach.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.6, “Numbers,” specifies 200-tick notice checks and 20-tick nearby checks. Use P15/P22/design D10 for the additional sight terms.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

### G112. Remembering keepers, harms and crowd eviction

- **Rows:** 855, 1785–1786, 1797 (4).
- **What it is:** A persistent relationship must survive recent-encounter eviction, a crowd arriving and the keeper relogging. The source release history documents regressions in each area. BoD 1.4.2 (18 November 2026): loss of short-term memory could reset a relationship and was fixed. [05 §2 Saved state · Courtship.java:775 · 06 §9 history · 06 §9, MR 1.4.2; SocialBook.java:20]
- **In the paper today:** P1, P1a, P1b, P2, P3, P4, P27, I8, C2, C4, design D1 · verdict row: “Memory. Can harm leave fear of one player after the alarm ends?” · verdict row: “Witnessed events. Does a bystander remember who deliberately hurt a mate?” · verdict row: “Performance. Can one dense group still cost work that grows with the square of its size?”
- **What Nublar has for the same job:** Built Dinosaur is the entity foundation — the paper reports trust data but no working trust writer. Planned D286/F2.6 is per-player trust — approved design D1 adds keeper fear/familiarity, protected rows and capped stranger memory.
- **Verdict on merit:** Nublar better. Bounded keeper histories preserve tame progress when a crowd enters a paddock.
- **Ruling in the way:** P1/P27/design D1 limit saved memory and identify which attackers qualify. Keep the caps and protect the owner, who must remain familiar even in a crowded visitor enclosure.
- **Proposals:**
  - **a. Already in the plan** — D286/F2.6 already tracks trust by player. P1/P27/design D1 and C2/C4 separately specify persistent fear, eviction and crowded-server regression cases.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

### G113. Species elemental and status immunity

- **Rows:** 2735–2764 (30).
- **What it is:** Species data specifies damage or effect immunities individually, so identical exposure can affect one species and leave another unharmed. deadly nadder ignores fire damage according to its body profile. [05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:body.immune.fire · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:body.immune.lava]
- **In the paper today:** P12, design D13 (post-spit protection).
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose.
- **Verdict on merit:** Nublar better. One protection interval after a dose is easier to read than a table of magical resistances.
- **Ruling in the way:** P12/design D13 fixes the blindness interval and immunity window. Keep the timed protection because repeated exposure should leave a player an opportunity to retreat.
- **Proposals:**
  - **a. Already in the plan** — F2.6 already supplies a timed blindness effect for spit. P12/design D13 is the separately accepted 1,200-tick immunity after a full 600-tick dose.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

### G114. Species daily activity windows

- **Rows:** 2765–2774 (10).
- **What it is:** Species declare when their daily cycle is active — the schedule can influence when visitors find a resident awake. deadly nadder follows a day activity schedule. [05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:habit.active · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/whispering_death.json:habit.active]
- **In the paper today:** verdict row: “Data. Can a pack tune AI curves and animation bindings, not only species values?” (species sleep data).
- **What Nublar has for the same job:** Planned F2.4 and F3.3. Animals eat their species diet to meet hunger and use the paddock feeder. DinosaurFeederBlockEntity is the built feeder foundation.
- **Verdict on merit:** Same. Different hours for activity make a dawn visit and a night visit feel different.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — M0.B00, engineering-backlog 577–580, and F2.4 distinguish day, night and cathemeral windows — F2.0 fixes a per-animal hatch offset of up to 500 ticks.
- **Cost and risk:** At most 100 timed state updates per due interval, staggered by ID, with meters published on change. Save game-time deadlines and reject repeated feed or action credit.

### G115. Hearing event tags, ranges and investigation

- **Rows:** 1143, 1925, 2637, 2641, 2645, 2649, 2653, 2657, 2661, 2665, 2669, 2673 (12).
- **What it is:** Event tags identify audible actions, and each species scales the range at which it can hear. The host coefficients differ for a Nadder and a Whispering Death. deadly nadder uses hearing multiplier 1.45. [05 §1 Entity and world routes; 06 §1 · data/faunaengine/tags/game_event/fauna_can_listen.json:values · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:senses.hearingSkill · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/whispering_death.json:senses.hearingSkill]
- **In the paper today:** P11, P14, P23, design D10 · verdict row: “Is hearing fully specified?”
- **What Nublar has for the same job:** Planned F2.6 and approved P14/P23/design D10 use ranges of 6, 12, 18, 20, 24, 64 or 128 blocks times species hearing, with vanilla game events capped at 16 blocks after scaling. P11 carries repeated-source investigation.
- **Verdict on merit:** Nublar better. A named noise and repeated source position let the keeper predict when an animal investigates.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.6 already makes loud acts detectable. P11/P14/P23/design D10 supplies event ranges and repeat-source investigation.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

### G116. Territory radius, exclusion and homebound roaming

- **Rows:** 183, 2676–2677, 2680–2681, 2684–2685, 2688–2689, 2692–2693, 2697, 2701–2702, 2705–2706, 2709–2710, 2713–2714 (20).
- **What it is:** A species defines its territorial radius and whether territorial action is enabled — homebound roaming uses an established home reference. deadly nadder sets territory radius in blocks to 17. [05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:social.territoryRadius · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:social.territorial]
- **In the paper today:** 3.5 Home territory, exile, turf wars.
- **What Nublar has for the same job:** Planned F2.5. Ranked herds travel together, protect young and use group and species limits — D165/D166 exclude fixed home territories and turf wars.
- **Verdict on merit:** Nublar better. Travelling herds and player-built fences do not require invisible territorial borders.
- **Ruling in the way:** D165/D166 exclude home territory and turf wars. Keep the ruling: herds need room to travel, whereas permanent contested home blocks reward staying in one place.
- **Proposals:**
  - **a. Not for Nublar** — Travelling herds and player-built fences do not require invisible territorial borders.
- **Cost and risk:** A claim, bed search or footprint can inspect many blocks — stagger work for 100 residents and cache the result. Save the controller and resident IDs — confirm occupancy on load before awarding capacity.

### G117. Fear multiplier for unfamiliar modded creatures

- **Rows:** 715 (1).
- **What it is:** A server setting can scale a creature’s reaction to unfamiliar entities, separate from adding a species to an explicit prey list. strangerReaction scales fear and hostility toward non-threatening creatures from other mods (default 1.0, range 0.0–1.0). [06 §7 · ModCommonConfig.java:60]
- **In the paper today:** 3.5 Reaction multiplier for other mods’ creatures.
- **What Nublar has for the same job:** Planned F2.0. CORE and ordered activity priorities arbitrate behaviour — data and genes vary thresholds inside eligible activities.
- **Verdict on merit:** Nublar better. Explicit prey and threat lists prevent an unknown decorative mob panicking an entire exhibit.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — Explicit prey and threat lists prevent an unknown decorative mob panicking an entire exhibit.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

### G118. Weight-class float line and buoyant restoring force

- **Rows:** 98, 1696–1703 (9).
- **What it is:** Weight class supplies a target surface line. Lift, damping and righting influence where and how the body settles rather than just switching the animal into a swim animation. From Feather to Titanic, float line takes 0.4, 0.45, 0.5, 0.6, 0.65 respectively. [05 §2 Physical body · fauna/physics.json:weight_classes.*.float_line · 05 §§1–2 Physics sheet · fauna/physics.json:water.lift · 05 §§1–2 Physics sheet · fauna/physics.json:water.damping]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** F2.1 already specifies stable surface swimming without bobbing, and I6 separates enter and exit depths. R02d Mosasaurus is planned — it has no species float line or buoyancy calibration.
- **Verdict on merit:** Theirs better. A calibrated float line keeps a swimmer at a believable height without oscillating at the surface.
- **Ruling in the way:** none. Resolve the open gameplay choice in R02d Mosasaurus before assigning implementation.
- **Proposals:**
  - **a. Decision** — Should a marine species use body-specific float lines when at rest? Today: I6 fixes separate swim/wade crossings but does not assign buoyant rest height. Options: Use one centre line, set one line per species, or take five lines unchanged from the mod. Recommendation: Specify a normalized line per body profile and tune it on Mosasaurus at rest — use 0.5 as a starting test, not a universal waterline. Package: R02d Mosasaurus.
  - **b. Later** — R02d Mosasaurus. Measure the resting waterline at adult and juvenile size against the reference 0.40–0.65 body fractions.
- **Cost and risk:** One restoring calculation per simulated swimmer: zero for 100 land animals or up to 100 for a marine exhibit. Replicate ordinary motion — wrong calibration can cause repeated surface transitions.

### G119. Submerged steering, stroke and glide

- **Rows:** 1690–1695, 1704–1710 (13).
- **What it is:** The water controller applies different steering authority, stroke acceleration, glide loss, sprint and side movement under water. The physics sheet sets water movement parameter turn (turn) to 0.7. [05 §§1–2 Physics sheet · fauna/physics.json:water.turn · 05 §§1–2 Physics sheet · fauna/physics.json:water.stroke · 05 §§1–2 Physics sheet · fauna/physics.json:water.glide_bleed]
- **In the paper today:** verdict row: “Can a species travel under water?”
- **What Nublar has for the same job:** Planned R02d Mosasaurus. F2.1 and I6 specify a depth threshold and a separate shallower exit for surface swimmers.
- **Verdict on merit:** Theirs better. Mosasaurus needs convincing changes of heading and speed in open and shallow water.
- **Ruling in the way:** none. Keep this with R02d Mosasaurus so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — R02d Mosasaurus. Compare one powered stroke with one unpowered glide at the same initial speed — tune turn and damping in the pool before adding rider input.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G120. Surface entry, breach and skimming

- **Rows:** 1711–1714, 1717–1722, 3129 (11).
- **What it is:** Water entry and exit use different shares of the float line. A breach, skim, leap or porpoising action has its own speed and timing gates. The physics sheet sets water movement parameter breach_speed (breach speed) to 0.25. [05 §§1–2 Physics sheet · fauna/physics.json:water.breach_speed · 05 §§1–2 Physics sheet · fauna/physics.json:water.enter_share · 05 §§1–2 Physics sheet · fauna/physics.json:water.exit_share]
- **In the paper today:** I6 · verdict row: “Can a species travel under water?”
- **What Nublar has for the same job:** Planned R02d Mosasaurus. F2.1 and I6 specify a depth threshold and a separate shallower exit for surface swimmers.
- **Verdict on merit:** Theirs better. Different enter and leave depths keep a large paddock swimmer from flickering between gaits.
- **Ruling in the way:** none. Keep this with R02d Mosasaurus so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — R02d Mosasaurus. I6 already carries the gait transition. Keep a separate water-entry test at 0.8 of the float line and an exit test at 0.4 for the later species trial.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G121. Breath reserve and surfacing

- **Rows:** 1715–1716, 3369 (3).
- **What it is:** A diving species carries a finite breath reserve and a low-air threshold, separate from steering or buoyancy. The physics sheet sets water movement parameter breath_ticks (initial diving breath reserve) to 600. [05 §§1–2 Physics sheet · fauna/physics.json:water.breath_ticks · 05 §§1–2 Physics sheet · fauna/physics.json:water.air_low · 05 §§1–2; 06 §§2–6 · MonstrousnightmareEntity.java:40; fauna/species/monstrous_nightmare.json:body]
- **In the paper today:** verdict row: “Can a species travel under water?”
- **What Nublar has for the same job:** Planned R02d Mosasaurus. F2.1 and I6 specify a depth threshold and a separate shallower exit for surface swimmers.
- **Verdict on merit:** Theirs better. A visible return to breathe gives the keeper an enclosure constraint and visitors a predictable surface appearance.
- **Ruling in the way:** none. Resolve the open gameplay choice in R02d Mosasaurus before assigning implementation.
- **Proposals:**
  - **a. Decision** — Must an aquatic reptile periodically surface to breathe? Today: R02d reserves aquatic travel — the plan gives no submerged reserve here. Options: Allow indefinite diving, force a fixed reserve, or vary the reserve by species. Recommendation: Plan a species reserve with a return-to-surface threshold and test 600 ticks in a covered pool before settling the value. Package: R02d Mosasaurus.
- **Cost and risk:** One deadline per submerged breathing animal, with normal movement doing the return-to-surface check. Save remaining air on unload so a reconnect cannot grant a free dive.

### G122. Air steering, attitude and automatic banking

- **Rows:** 858, 1530–1543, 1552–1554, 1557–1559, 1563, 1584–1603, 1617–1624, 1842, 1844–1846, 3366 (55).
- **What it is:** Airborne steering blends pitch, yaw, roll and bank with speed and attitude — AI pursuit and automatic bank use their own response values. The physics sheet sets airborne steering and lift parameter turn_rate (maximum AI turn rate) to 15. [05 §§1–2 Physics sheet · fauna/physics.json:flight.turn_rate · 05 §§1–2 Physics sheet · fauna/physics.json:flight.banking · 05 §§1–2 Physics sheet · fauna/physics.json:ai_bank.max]
- **In the paper today:** L2 (glide and flare only) · verdict row: “Do any species fly?”
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. Smooth bank into a turn and stable recovery are visible from the aviary path as well as the saddle.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Trial one autonomous banked turn and one levelling recovery at low and high speed — use the reference turn-rate value 15 as a comparison.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G123. Airspeed, altitude exchange, glide and stall

- **Rows:** 1544–1551, 1555–1556 (10).
- **What it is:** Climb drains speed, a dive gains it, and the controller has separate stall entry and recovery conditions as the nose angle changes. The physics sheet sets airborne steering and lift parameter glide_bleed (speed lost while gliding) to 0.0011. [05 §§1–2 Physics sheet · fauna/physics.json:flight.glide_bleed · 05 §§1–2 Physics sheet · fauna/physics.json:flight.dive_gain · 05 §§1–2 Physics sheet · fauna/physics.json:flight.stall_angle]
- **In the paper today:** L2 · verdict row: “Do any species fly?”
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. Trading height for speed makes unpowered flight and a slowing approach visibly distinct.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. L2 carries terrain-following glide. Compare the reference glide bleed 0.0011 and stall entry angle 80 degrees during the aviary glide trial.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G124. Takeoff clearance and landing flare

- **Rows:** 1570–1572, 1635–1645, 3139–3140, 3150 (17).
- **What it is:** Takeoff tests headroom and sets the launch impulse. Landing transitions into a flare near the ground, with a bounded number of attempts. The physics sheet sets descent and flare parameter flare_decay (flare decay) to 0.78. [05 §§1–2 Physics sheet · fauna/physics.json:landing.flare_decay · 05 §§1–2 Physics sheet · fauna/physics.json:takeoff.headroom · 05 §2 Engine thresholds · MoveTuning.java:7 (landing_attempts)]
- **In the paper today:** L2.
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. An animal should clear its roof and visibly flare before contacting a perch or the ground.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. L2 carries the flare. Validate launch headroom, one blocked landing and the reference limit of three approach attempts.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G125. Dive braking, impact warning and dive whistle

- **Rows:** 1646–1650, 1826, 1967, 1980, 3247–3248 (10).
- **What it is:** A terrain-ahead probe starts braking according to range and speed. The Fury whistle uses charge and throttle above 0.8 independently of the geometric dive predicate. The physics sheet sets braking before terrain parameter range (range) to 25. [05 §§1–2 Physics sheet · fauna/physics.json:dive_break.range · 05 §§1–2; 06 §1 implementation map · DiveBreakComponent.java:11 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · DragonSoundClientHelper.java:10; NightfuryEntity.java:58]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. A collision warning and pull-out distance protect the flyer in terrain too tight for a deep dive.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Compare one clear and one obstructed dive with the reference 25-block braking range — the unconnected Fury warning is evidence of a failure mode.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G126. Mount entry, dismount, steering and server input

- **Rows:** 171, 725, 771–774, 776, 778–781, 816–818, 820–823, 825–826, 828, 839–840, 845, 883, 1183, 1186, 1190, 1459, 1625–1634, 1803, 1827, 1843, 1850, 1852–1853, 1966, 1968 (47).
- **What it is:** The current rider sends axes, view and action edges for land and air movement, with different conditions for dismounting on the ground and in flight. A saddled unoccupied tame accepts an empty-handed rider with flight restricted by ownership. [06 §§2,5–7 · RidingInteractionHandler.java:13 · 06 §§2,5–7 · RideClientEvents.java:275, fauna/physics.json:throttle.cruise_hold_ticks · 06 §§2,5–7 · KeyBindings.java:13, RideClientEvents.java:222]
- **In the paper today:** L1.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** Theirs better. Server-checked controls and a safe dismount matter wherever a large rideable dinosaur crosses an enclosure.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Use L1 for the seat. Require one authoritative current rider and reject all input from a previously dismounted player.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G127. Throttle, braking and reserve boost

- **Rows:** 1604–1616, 1825, 1830, 1832–1833, 1849 (18).
- **What it is:** Throttle, braking, cruise and overdrive have separate steps and ramp times — the rider and AI can feed the same motion state. The physics sheet sets throttle and overdrive parameter step (step) to 0.2. [05 §§1–2 Physics sheet · fauna/physics.json:throttle.step · 05 §§1–2 Physics sheet · fauna/physics.json:throttle.boost_ramp_ticks · 05 §§1–2 Physics sheet · fauna/physics.json:throttle.cruise_hold_ticks]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** Theirs better. Separate cruise and boost let a rider trade stamina for speed on a planned mount.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Compare cruise, brake and boost as three inputs on one mounted species before adding analogue throttle to all three mounts.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G128. Mounted evasive roll and dodge

- **Rows:** 775, 844, 846, 872, 1573–1583, 1847 (16).
- **What it is:** A directional double-tap can trigger an evasive move with a fixed stamina charge, animation and recovery. A double lateral tap dodges six blocks over 14 ticks for 12 stamina. [06 §§2,5–7 · fauna/physics.json:ride.dodge_distance; 06 §9 BoD 1.4, 2026-10-27 · 05 §§1–2 Physics sheet · fauna/physics.json:ride.dodge_ticks · 05 §§1–2 Physics sheet · fauna/physics.json:ride.dodge_stamina]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** Nublar better. An evasive barrel roll would turn handling a park mount into repeated combat inputs.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Not for Nublar** — An evasive barrel roll would turn handling a park mount into repeated combat inputs.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G129. Unshipped rider fins and vestigial controls

- **Rows:** 819, 1523, 1560–1562, 1831 (6).
- **What it is:** The fin input has tuning, a packet and tracked data, but the sampled build has no bound key or shipped unlock for it. Fins have input, metadata and an unlock translation but no bound key or shipped unlock (dead). [06 §§1–4,8 · FinComponent.java:8, ControlMessageFins.java:15 · 05 §2 Saved state and tracked state · FaunaBase.java:383]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** No dinosaur use. Pteranodon can steer with wings, but the unbound auxiliary-fin control has no species-equivalent use.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Not for Nublar** — Pteranodon can steer with wings, but the unbound auxiliary-fin control has no species-equivalent use.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G130. Ground acceleration, turn and gait response

- **Rows:** 1651–1653, 3367 (4).
- **What it is:** Ground animals accelerate over time, couple turning to current speed and enable species-specific travel actions such as walking through a door. The physics sheet sets ground acceleration and steering parameter accel_time (time to reach ground speed) to 0.75. [05 §§1–2 Physics sheet · fauna/physics.json:ground.accel_time · 05 §§1–2 Physics sheet · fauna/physics.json:ground.turn_speed_coupling · 05 §§1–2; 06 §§2–6 · SpeedStingerEntity.java:35; fauna/species/speed_stinger.json:movement]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built HerdMoveControl, NearbyDinosaurSensor, LeaderTrail and FallbackBudget. F2.0/F2.5 retain game-thread routes and a per-herd fallback budget.
- **Verdict on merit:** Same. Arrival and heading changes must respect an adult’s body size on a narrow paddock path.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — M0.B00 species data has walk and run speeds — F2.3/D411 blends the gaits around the switch speed.
- **Cost and risk:** All 100 may request routes or queries together. Use game-thread budgets, stagger work, reject unloaded chunks and separate profiling from network or save traffic.

### G131. Multi-medium route search and completion budgets

- **Rows:** 1751, 1937, 3108–3122, 3127–3128, 3130, 3148–3149, 3239 (23).
- **What it is:** Movement media have different route costs, clearance and viable transitions. Per-search limits do not cap the finished results drained on a server tick. The maximum visited nodes per search pass is 5000. The splash-down and climb-transition costs include routes unused by shipped animals. [05 §2 Engine thresholds · MoveTuning.java:7 (node_cap) · 05 §2 Engine thresholds · MoveTuning.java:7 (snapshot_pad) · 05 §2 Saved state and tracked state; 06 §§4,5,7 · AsyncSolver.java:66]
- **In the paper today:** 3.5 Path search on worker threads · verdict row: “Pathfinding. Does one route search cover ground, air and water?” · verdict row: “Is there a per-herd cap on new fallback paths each tick?”
- **What Nublar has for the same job:** Built HerdMoveControl, NearbyDinosaurSensor, LeaderTrail and FallbackBudget. F2.0/F2.5 retain game-thread routes and a per-herd fallback budget.
- **Verdict on merit:** Nublar better. A game-thread per-herd budget bounds a mass departure more reliably than draining every worker completion.
- **Ruling in the way:** Paper §3.5, “Path search on worker threads,” keeps searches on the game thread. Keep game-thread budgets because a herd reaching a gate can create a burst of simultaneous path requests.
- **Proposals:**
  - **a. Already in the plan** — F2.4/F2.5, engineering-backlog 4824 and 5139, queue work under the path budget and permit at most one large-species path per herd per tick. (Take now row 3239.)
- **Cost and risk:** At 100 animals a single gate can create simultaneous searches. Built FallbackBudget allows two new fallback paths per herd per tick with a 60-tick member cooldown — no client routes or forced chunk loads.

### G132. Chunk-safe sight and navigation queries

- **Rows:** 1168, 1782, 1954 (3).
- **What it is:** A query must distinguish loaded terrain from terrain that would require a chunk ticket. A shipped fix stopped raycasts from loading chunks and tripping the server watchdog. BoD 1.4.1 (7 November 2026): raycasts that loaded chunks and triggered the watchdog were fixed. [05 §1 Mixins · ClientBlockChangeMixin.java:13 · 06 §9 history · 06 §9, MR 1.4.1 · 05 §§1–2; 06 §1 implementation map · ChunkTickets.java:6; NeoForgeChunkTickets.java:12]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built HerdMoveControl, NearbyDinosaurSensor, LeaderTrail and FallbackBudget. F2.0/F2.5 retain game-thread routes and a per-herd fallback budget.
- **Verdict on merit:** Theirs better. A sight line through an unloaded paddock must not generate terrain and stall the server.
- **Ruling in the way:** none. The implementation detail can be settled in F2.0 sensors and F2.1 combat within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Stop a look or clearance ray at the first unavailable chunk and return unknown — assert zero requested chunk loads for 100 animals facing the simulation boundary. Package: F2.0 sensors and F2.1 combat. Cost at 100 animals: One loadedness check per crossed chunk — zero forced loads and no saved data.
- **Cost and risk:** One loadedness check per chunk crossed, bounded by the query range. A herd at a chunk boundary forces zero loads — clients must not supply visibility results.

### G133. Phase timings, workload staggering and flight diagnostics

- **Rows:** 1794, 1916–1917, 1939, 1970–1971, 3238 (7).
- **What it is:** The phase and navigation monitors measure different server work, and the entity clock can stagger scheduled checks. The earlier release claim of a 33% gain has no matched Nublar workload. FAUNA 1.2 (12 November 2026): the release reported 33 percent higher server performance without a comparable Nublar workload. [06 §9 history · 06 §9, MRF · 05 §1 Entity and world routes; 06 §1 · PerfClock.java:8 · 05 §1 Entity and world routes; 06 §1 · NavStats.java:15]
- **In the paper today:** P20, I5, I8, C4, design D8 · verdict row: “Performance. Can one dense group still cost work that grows with the square of its size?” · verdict row: “Optimization. Is work spread over ticks and by distance?”
- **What Nublar has for the same job:** Planned BH.1, engineering-backlog 6994 onward. Test whole-herd server and client cost — D8/I5 stagger pose work and I8/C4 cover dense memory.
- **Verdict on merit:** Theirs better. A 100-animal trial needs measured phase and route times to identify expensive work.
- **Ruling in the way:** none. The implementation detail can be settled in BH.1 performance within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Record separate server phase and navigation timings with smoothing coefficient 0.025, updated once per measured phase, and expose readings only in diagnostics. Package: BH.1 performance. Cost at 100 animals: One multiply and add per timed phase, independent of the number of idle animals — measure overhead in the 100-animal run.
  - **b. Already in the plan** — BH.1 Load B, engineering-backlog 7003–7022, measures 100 dinosaurs in five herds — F2.4 phases sensors by entity ID (line 4822). (Take now rows 1794, 3238.)
- **Cost and risk:** A few numeric accumulators per measured phase rather than per resident. The 100-animal run pays timer reads — diagnostics stay server-local until an authorized request.

### G134. Animal component lifecycle and saved state

- **Rows:** 857, 1909, 1911–1913, 1919 (6).
- **What it is:** The host sequences interaction, AI, physics, save/load and metadata callbacks. Component order and ownership determine which handler consumes an action and who persists it. Host interaction and rider inputs precede server components and the living event in the animal tick. [05 §1 Entity and world routes; 06 §1 · FaunaBase.java:2770; FaunaTick.java:12; FaunaComponentRegistry.java:20 · 05 §1 Entity and world routes; 06 §1 · FaunaComponentRegistry.java:56; IFaunaComponent.java:7 · 05 §1 Entity and world routes; 06 §1 · DragonBase.java:398; IFaunaInteractionHandler.java:9]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built cross-loader species loading in SpeciesReloadListener (M0.P2/M0.B00). Exact transport and adapter guarantees beyond the species projection need a separate check.
- **Verdict on merit:** Theirs better. A dinosaur restored by a chunk load must resume once with one owner, inventory and condition.
- **Ruling in the way:** none. The implementation detail can be settled in F2.1 entity lifecycle within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Round-trip each registered persistent component once on entity unload/load and verify metadata publication does not recreate an already attached component. Package: F2.1 entity lifecycle. Cost at 100 animals: Linear only in saved components on those 100 saves, with zero extra idle updates.
- **Cost and risk:** A batch of 100 loads or saves performs at most one pass per record. Clients receive the relevant projected fields — UUID deduplication and atomic writes protect against duplicate bodies or lost items.

### G135. Keeper diagnostics and developer overlays

- **Rows:** 1800, 3249 (2).
- **What it is:** The release history ties unexplained AI behaviour to observer feedback. A separate developer key toggles the roost diagnostic display. BoD 1.4 split from the library while shipping senses, memory and social relationships together, with the historical AI-quirks notice giving no measured effect on bug reports. [06 §9 and 08 topic 24 · 06 §9 MR 1.4; 08 topic 24 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · KeyBindings.java:22; ClientForgeEvents.java:43]
- **In the paper today:** P13, I4, design D6 · verdict row: “Readable behaviour. Can a player see what a wild animal wants, or why to wait?”
- **What Nublar has for the same job:** Built DebugStick. F2.6 I4/design D6 plans a keeper-facing explanation of the last detection result.
- **Verdict on merit:** Nublar better. A keeper needs the reason an approach failed without reading another player’s private trust.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.0/F2.6 already provides the Debug Stick and a world-space needs/condition hover. P13 and I4/design D6 carry the new reason and detection readout.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

### G136. Climbing capability and missing traversal implementation

- **Rows:** 1524 (1).
- **What it is:** The Nightmare profile advertises climbing, but no functioning wall-climb route or usable climb physics was found in the studied build. Nightmare declares climbing but the shipped profile lacks usable climb physics and a live AI route (dead). [06 §§1–4,8 · MonstrousnightmareEntity.java:40, fauna/physics.json:ground]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built HerdMoveControl, NearbyDinosaurSensor, LeaderTrail and FallbackBudget. F2.0/F2.5 retain game-thread routes and a per-herd fallback budget.
- **Verdict on merit:** Nublar better. A flag without working wall contacts promises movement that park fences cannot anticipate.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — A flag without working wall contacts promises movement that park fences cannot anticipate.
- **Cost and risk:** All 100 may request routes or queries together. Use game-thread budgets, stagger work, reject unloaded chunks and separate profiling from network or save traffic.

### G137. Dormant species entries and empty guide class

- **Rows:** 1522 (1).
- **What it is:** Deathgripper has an identity and a rider pose but no registered live animal. A user cannot encounter it through the shipped species roster. Deathgripper has a roster ID and rider pose but no entity (dead). [06 §§1–4,8 · DragonType.java:24, assets/bookofdragons/rider_poses/deathgripper.json:seat]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Nublar better. A tablet should list observable species so its chapters can actually be completed.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — Do not show a species until it has an encounter or hatch route, since an empty chapter prevents a visitor completing the guide.
- **Cost and risk:** Zero runtime animals use the dead entry. Do not reserve a required discovery or allocate individual state for it.

### G138. Optional wakes and water-surface rendering

- **Rows:** 1205, 1779 (2).
- **What it is:** A water integration can suppress duplicate wakes and adapts rendering to the optional mod — a historical version also needed a camera-horizon water fix. BoD 1.4.1 (7 November 2026): water showing at the camera horizon on 1.20.1 was corrected. [05 §§1,2 Platform boundary, 06 §§1,8–9 · ForeignWakes.java:25 · 06 §9 history · 06 §9, MR 1.4.1]
- **In the paper today:** 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- **What Nublar has for the same job:** Planned R02d Mosasaurus. F2.1 and I6 specify a depth threshold and a separate shallower exit for surface swimmers.
- **Verdict on merit:** Nublar better. A surface ripple can mark a swimmer without requiring a second water simulation.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — A surface ripple can mark a swimmer without requiring a second water simulation.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G139. Flight turbulence, streaks and procedural motion controls

- **Rows:** 747–750, 1753 (5).
- **What it is:** Clients can scale flight turbulence separately from speed lines or procedural motion, making the sensation of speed configurable. turbulenceStrength scales fast-flight shake (default 1.0, range 0.0–3.0). [06 §7 · ModClientConfig.java:171 · 06 §7 · ModClientConfig.java:174 · 06 §7 · ModClientConfig.java:177]
- **In the paper today:** L1 (comfort).
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. Disabling high-motion embellishments lets more visitors watch or ride a flyer comfortably.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon and D487 riding. Keep separate local switches for bank motion and speed streaks — turning both off must leave the server trajectory identical.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

### G140. Fetching or scavenging for an owner

- **Rows:** 173 (1).
- **What it is:** A particular bonded species can bring found items to its owner — ordinary foraging for the animal's own hunger is a separate behaviour. Level 7 enables Terrible Terror to scavenge and bring items to its owner. [05 §2 Taming, 06 §5 · fauna/species/terrible_terror.json:drives.gates]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A scavenging dinosaur can seek food for itself, but fetching a keeper’s inventory turns it into an item courier.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A scavenging dinosaur can seek food for itself, but fetching a keeper’s inventory turns it into an item courier.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

### G141. Fireproof scalemail item and missing armour effect

- **Rows:** 369, 695 (2).
- **What it is:** The recipe yields an item that survives fire and stacks to 16. Its tooltip advertises wearer immunity, but the equipment effect has no implementation. The fireproof scalemail shaped recipe uses 8 #dragon scales, 1 slime ball to produce 1 fireproof scalemail. [06 §4 Recipes · recipe/fireproof_scalemail.json:pattern · 06 §§1–4 · FireproofScalemailItem.java:17, ModItems.java:139]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing provides scale-based fireproof player armour. F2.1 limits special dinosaur drops to the named tooth, claw and horn.
- **Verdict on merit:** No dinosaur use. A scale sample belongs in a park collection, but crafting fireproof armour from frequently harvested dinosaurs would reward farming hides.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A scale sample belongs in a park collection, but crafting fireproof armour from frequently harvested dinosaurs would reward farming hides.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

### G142. Optional first-person hand gesture integration

- **Rows:** 1141, 1202 (2).
- **What it is:** An optional client hook supplies a first-person arm animation when another compatible mod is present. Punchy integration invokes optional arm poses and clips for caretaker gestures. [05 §§1,2 Platform boundary, 06 §§1,8–9 · ForeignArms.java:38]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.6 includes hand-feeding and its player action. Nothing specifies an optional first-person gesture adapter for a brush or another client animation mod.
- **Verdict on merit:** Gap (Nublar has nothing for it). A visible hand reaching for a calm animal could improve close handling without assigning trust for every click.
- **Ruling in the way:** none. Keep this with F2.6 handling after the grooming decision so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F2.6 handling after the grooming decision. Bind at most one optional first-person hand pose per brush action and use the ordinary client animation if the optional integration is missing.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G143. Animal death drops

- **Rows:** 477–486, 1117 (11).
- **What it is:** Species death tables determine which materials drop and in what quantities, separately from chest loot and from renewable shearing. deadlynadder drops 3–5 deadlynadder scales on death with a 0–1 increment per Looting level. [06 §4 Loot · loot_table/entities/deadlynadder.json:pools · 06 §4 Loot · loot_table/entities/whispering_death.json:pools]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.1 has per-species meat, fresh bones and tissue, and just three special harvested pieces — D535 gives actual deaths a carcass.
- **Verdict on merit:** Nublar better. The carcass system gives predators and keepers a use for a kill without making a scale collection its main reward.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.1 specifies raw and cooked meat, bones and tissue, with only the named toe claw, horn and tooth as special drops — D535 supplies carcass handling.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

### G144. Species-specific prey and the native food web

- **Rows:** 1217–1224, 1871–1872 (10).
- **What it is:** Aquatic and terrestrial prey enter different entity tags. The authored prey list includes ordinary livestock and optionally named species supplied by other mods. The dragnlivestock optional entities entries participate through 2 tags. [06 §§3,4,8; 05 §2 Pack folder index · tags/entity_type/aquatic.json:values; tags/entity_type/dragon_prey.json:values · 05 §2 Pack folder index; 06 §§2–4,8 · tags/entity_type/aquatic.json:values]
- **In the paper today:** design D3, P10, I2 · verdict row: “Hunting. Do pack members coordinate?”
- **What Nublar has for the same job:** Planned F2.0. CORE and ordered activity priorities arbitrate behaviour — data and genes vary thresholds inside eligible activities.
- **Verdict on merit:** Nublar better. Clade-level prey choices and target retention make a predator feed naturally around a large herd.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — M0.B00, engineering-backlog 572–574, defines prey preferences, avoids and never-attacks by clade. F2.5 sets pack roles — P10/I2/design D3 addresses retention.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

### G145. Projectile render geometry and colour over lifetime

- **Rows:** 1487–1494, 2824, 2829, 2834, 2837, 2840, 2843, 2848, 2852, 2855, 2858, 2862, 2866, 2871, 2876, 2882, 2888, 2894, 2899, 2905, 2908, 2911, 2915, 2920, 2926, 2932, 2938, 2940, 2944, 2949, 2952, 2955, 2959, 2964, 2970, 2976, 2982, 2987, 2992, 2997, 3003, 3008, 3014, 3019, 3025, 3030, 3035, 3040, 3044, 3049, 3053, 3056, 3060, 3065, 3070, 3075, 3081, 3087, 3376, 3379–3380, 3393, 3458–3491 (103).
- **What it is:** A visual recipe can draw a billboard, pixel quad, cube, beam or animated model. The curves, colour bands and geometry can change independently of the projectile hit test. An emitter may render a textured billboard with frame timing, optional flat orientation, spin, emissive lifetime and selected blend. The WD rings render settings are unused. [05 §2 Attack field defaults · BillboardRender.java:23, BillboardStrategy.java:16 · 05 §2 Attack field defaults · BeamRender.java:10, BeamStrategy.java:8 · 05 §2 Attack field defaults · ModelRender.java:16, ModelBodyRenderer.java:19]
- **In the paper today:** 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Nublar better. Ordinary billboards can show a splash or spit without supplying meshes, beam materials and animated models for each attack.
- **Ruling in the way:** D69/D355 retain ordinary rendering without a mod-specific shader. Keep the graphics rule, since the six-species park must remain usable on both loaders with ordinary rendering.
- **Proposals:**
  - **a. Not for Nublar** — Ordinary billboards can show a splash or spit without supplying meshes, beam materials and animated models for each attack.
- **Cost and risk:** At 100 distinct skins the primary pressure is client cache or GPU memory — static resources need no animal tick or save. Bound client allocation and never accept appearance data as proof of a hit.

### G146. Particle cooling, lifetime and movement

- **Rows:** 1486, 2820–2823, 2825–2828, 2830–2833, 2835–2836, 2838–2839, 2841–2842, 2844–2847, 2849–2851, 2853–2854, 2856–2857, 2859–2861, 2863–2865, 2867–2870, 2872–2875, 2877–2881, 2883–2887, 2889–2893, 2895–2898, 2900–2904, 2906–2907, 2909–2910, 2912–2914, 2916–2919, 2921–2925, 2927–2931, 2933–2937, 2939, 2941–2943, 2945–2948, 2950–2951, 2953–2954, 2956–2958, 2960–2963, 2965–2969, 2971–2975, 2977–2981, 2983–2986, 2988–2991, 2993–2996, 2998–3002, 3004–3007, 3009–3013, 3015–3018, 3020–3024, 3026–3029, 3031–3034, 3036–3039, 3041–3043, 3045–3048, 3050–3052, 3054–3055, 3057–3059, 3061–3064, 3066–3069, 3071–3074, 3076–3080, 3082–3086, 3419–3427 (221).
- **What it is:** Emitters simulate growth, cooling, fading and an ordered chain of motion modifiers per particle — different emitters within a single attack can use different physics. Visual simulation supports grow-in, cooling, shrink, flicker and optional collision over a default lifetime of 60 ticks. The WD rings motion settings are unused. [05 §2 Attack field defaults · EmitterSim.java:22, ParticleSim.java:11 · 05 §2 Ranged definitions and emitter tuning · attacks/flaming_drool.json:emitters[0].sim · 05 §2 Ranged definitions and emitter tuning · attacks/fury_bolt.json:emitters[4].sim.movement[0]]
- **In the paper today:** 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Nublar better. Visible decay tells visitors an impact has ended without simulating heat and wind on every particle.
- **Ruling in the way:** D69/D355 retain ordinary rendering without a mod-specific shader. Keep the graphics rule, since the six-species park must remain usable on both loaders with ordinary rendering.
- **Proposals:**
  - **a. Not for Nublar** — Visible decay tells visitors an impact has ended without simulating heat and wind on every particle.
- **Cost and risk:** Cost scales with visible particle count, affected light positions and viewers. Keep gameplay collision server-side and cap client emitters or temporary lights — do not persist cosmetic particles.

### G147. Authoritative damage tags and status attribution

- **Rows:** 1142, 1922–1924 (4).
- **What it is:** Damage tags distinguish shots, spikes and ordinary contact attacks so observers and victim effects can process the relevant source. Pack-defined shot damage groups projectiles such as arrows and tridents with optional wind charge. [05 §1 Entity and world routes; 06 §1 · data/faunaengine/tags/damage_type/shot.json:values · 05 §1 Entity and world routes; 06 §1 · data/faunaengine/tags/damage_type/spikes.json:values · 05 §1 Entity and world routes; 06 §1 · data/faunaengine/tags/damage_type/strike.json:values]
- **In the paper today:** P2, P5, P27, designs D1 and D7 · verdict row: “Combat. Does the server place hit parts without a client's rendered pose?”
- **What Nublar has for the same job:** Built Dinosaur as the entity foundation. F2.1/D403 plans server-located body parts — C1 carries the one-set restore test and I8 carries protection against a repeated strike.
- **Verdict on merit:** Same. Recording the actual source of an injury keeps bystanders, friendly fire and owner trust consistent.
- **Ruling in the way:** D403 gives the server authority over body parts. Keep the server authoritative: two visitors looking from opposite sides of a fence must see the same damage outcome.
- **Proposals:**
  - **a. Already in the plan** — D06/F2.1 forwards one source with the struck section and its multiplier — P2/P27/design D1 uses attributable harm.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

### G148. World-level ledgers and offline record ownership

- **Rows:** 1938 (1).
- **What it is:** A version adapter locates persistent world-level ledgers and delegates their serialization, independently of the live entity record. A world-save adapter retrieves persistent ledgers and lets each ledger write itself. [05 §§1–2; 06 §1 implementation map · Saved.java:10; SavedBook.java:7; SavedImpl.java:10]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** B2 approves a park roster with condition and location. Nothing yet specifies an authoritative world index for unloaded specimens — the park membership definition waits for the tablet.
- **Verdict on merit:** Gap (Nublar has nothing for it). A single durable record per animal lets a park roster survive chunk unloading without keeping animals ticking.
- **Ruling in the way:** none. The implementation detail can be settled in Tablet B2 backlog within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Key roster records by dimension and animal UUID and update at spawn, transfer, unload or death — opening the roster must load zero animal chunks. Package: Tablet B2 backlog. Cost at 100 animals: At most one entry per park animal, 100 entries for 100 animals, and no idle polling.
- **Cost and risk:** One UUID-indexed entry per animal, 100 for this park. Writes are event-driven and tablet reads use saved state — reject duplicate identity or a read from another park.

### G149. Entity tracking fields and update precision

- **Rows:** 1972 (1).
- **What it is:** Server state is discretized before being published: position-related motion, angles and reservoirs use different precision so tiny changes need not dirty a field. Tracked motion uses steps of .005, angles .1 degree and reservoirs .5 before publication. [05 §§1–2; 06 §1 implementation map · Quantum.java:3]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built SpeciesReloadListener projects static species information at join. F2.1 plans server-authoritative movement and part state — the ledger's three precision cutoffs are a possible improvement.
- **Verdict on merit:** Theirs better. Quantized fields reduce bandwidth while leaving nearby visitors a stable view of motion.
- **Ruling in the way:** none. The implementation detail can be settled in BH.1 entity sync within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Quantize presentation-only motion to 0.005, rotation to 0.1 degree and stamina to 0.5 before dirty comparison — retain full server precision. Package: BH.1 entity sync. Cost at 100 animals: At most one comparison per field already sampled — 100 still animals send no changed-field packets.
- **Cost and risk:** With 100 tracked animals and multiple observers, bytes scale with recipients and changed fields. Cache static projections, reject oversized or unauthorized input and never persist display-only copies as authority.

### G150. Alternative model replacement, arms and rider-layer compatibility

- **Rows:** 1201, 1783 (2).
- **What it is:** Optional replacement-model handling and a later rider-model compatibility fix affect what a player sees when custom cosmetic layers and mounting meet. BoD 1.4.1 (7 November 2026): rider-model conflicts were corrected. [05 §§1,2 Platform boundary, 06 §§1,8–9 · ForeignModels.java:19 · 06 §9 history · 06 §9, MR 1.4.1]
- **In the paper today:** L1 (seat and rider animations only).
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package. There is no planned alternative model replacement, arms and rider-layer compatibility system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A visitor’s cosmetic model should not disappear merely because the player mounts a dinosaur.
- **Ruling in the way:** none. Keep this with D487 riding so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — D487 riding. Verify one rider with alternate player layers and one vanilla rider share the same seat transform and preserve cosmetics after dismount.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

### G151. Species-specific attacks and hunt approach

- **Rows:** 261, 280, 308, 3368 (4).
- **What it is:** AI can reserve a special attack for a particular situation, gate the approach by reach, and prefer melee while hunting even if ranged fire is available. AI starts its approach at .8 times upcoming strike reach with body widths and a 3.25-block coarse allowance. [05 §2 Melee · OmniMeleeAttackHandler.java:185 · 05 §2 Melee · CombatReach.java:17 · 05 §2 Ranged · Engage.java:91]
- **In the paper today:** P7, P10, P26, I2, designs D3 and D4 · verdict row: “Does a lone hunter's approach vary by individual?”
- **What Nublar has for the same job:** Planned F2.0. CORE and ordered activity priorities arbitrate behaviour — data and genes vary thresholds inside eligible activities.
- **Verdict on merit:** Nublar better. Genes can vary a lone hunter’s approach while a pack retains its roles and target.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.5 provides hunt roles and target selection. P7/P26/design D4 carries individual approach and P10/I2/design D3 carries pursuit after loss of sight.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

### G152. In-game settings and accessibility

- **Rows:** 795, 1749–1750 (3).
- **What it is:** An in-game settings screen exposes client options. Early hints mention accessibility and editing settings but do not identify all the original switches. The client config screen exposes settings by area using lists, sliders, style and wind subpages. [06 §§2,5–7 · DragonConfigScreen.java:26, WindCompatScreen.java:7; ConfigList.java:36; ValueSlider.java:8; DragonSettings.java:8 · 06 §9 history · 06 §9, CF 1.2 hint; ModClientConfig.java:17 · 06 §9 history · 06 §9, CF 1.2 hint; DragonConfigScreen.java:26]
- **In the paper today:** L1 (mount comfort), B1/design D9 (readable guide).
- **What Nublar has for the same job:** D324/D395 in F2.3 plans a client screen-shake off switch and distance falloff tied to Distortion Effects. B1/D9 and L1 carry later reading and mounted comfort work.
- **Verdict on merit:** Same. Accessible text and configurable discomfort effects help a keeper play without modifying a settings file.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D395/F2.3 specifies an adjustable effect for motion comfort — L1 carries later mount comfort. The old release hint gives no exact switch to port. (Take now row 1749.)
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

### G153. Releasing a stored animal atomically

- **Rows:** 210–212, 1975 (4).
- **What it is:** A distant recall can remove a live animal into storage and later materialize it — an unloaded location or rejected destination is a possible failure. A distant call serializes and removes the dragon, then respawns it behind the caller, about 20 blocks up for fliers. [05 §2 Orders, 06 §§4–6 · WhistleStable.java:135 · 05 §2 Orders, 06 §§4–6 · WhistleStable.java:72 · 05 §2 Orders, 06 §§4–6 · WhistleStable.java:156; LegacyStacks.java:7; TerrainUtils.java:13]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage (storage rejected).
- **What Nublar has for the same job:** §3.5 rejects whistle storage. The plan has no pocket-stable item with a two-phase release — D532 prey handling currently concerns physical contacts. There is no planned releasing a stored animal atomically system.
- **Verdict on merit:** Gap (Nublar has nothing for it). If a later transport stores a living animal, a failed release must leave exactly one recoverable animal.
- **Ruling in the way:** none. The implementation detail can be settled in D532 prey handling, only if a transport stores an animal within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — For any later stored-animal release, admit one UUID only after the destination accepts it — if that fails, retain exactly one stored record. Package: D532 prey handling, only if a transport stores an animal. Cost at 100 animals: One transaction per attempted release, no recurring cost for 100 active animals.
  - **b. Not for Nublar** — Do not let a whistle remove a live adult from its paddock on demand — the failure-atomic restore above applies only if a later authorized transport stores it.
- **Cost and risk:** No charge until release. A stored animal needs one authoritative UUID and one commit on the server — roll back if placement fails so 100 transfers cannot create copies.

### G154. Egg-item save upgrades

- **Rows:** 1774 (1).
- **What it is:** The 1.4.1 history reports that old eggs disappeared when egg content was removed. This is evidence of a migration failure, not a surviving hatching mechanic. BoD 1.4.1 (7 November 2026): egg content was removed and older eggs reportedly disappeared. [06 §9 history · 06 §9, wiki dragon-egg attribution; DragonBase.java:307]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F1.9 keeps a species and development state for each egg — the Incubator saves turn time and angle. M0.B00 redirects named species, but there is no specified removed-egg format migration.
- **Verdict on merit:** Theirs better. A world upgrade must preserve a player’s nearly hatched lab egg and its edited genome.
- **Ruling in the way:** none. The implementation detail can be settled in F1.9 eggs and hatching within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — When an egg ID or format changes, migrate its species, genome and incubation progress once — verify a nearly hatched egg yields exactly one original offspring. Package: F1.9 eggs and hatching. Cost at 100 animals: One migration per old egg, zero adult tick or sync cost.
  - **b. Later** — F1.9 eggs and hatching. Exercise the migration with one egg in inventory and one placed beside the Incubator before changing any saved egg identifiers.
- **Cost and risk:** Pay once when a legacy egg is read. No adult tick or rendering impact — retain genome and remaining incubation to prevent a free reroll or two hatchlings.

### G155. Rider HUD layout editor

- **Rows:** 794 (1).
- **What it is:** Players can drag HUD groups to different anchors and retain the positions — eye-level keeper information and mount instruments occupy different display spaces. A drag-and-drop HUD editor snaps anchors to thirds and clamps widgets inside the screen. [06 §§2,5–7 · ModClientConfig.java:345, HudPlacesScreen.java:13; 06 §9 BoD 1.4.2, 2026-11-18]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package. There is no planned rider hud layout editor system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A player with limited vision may need separate anchors, but moving every gauge is not necessary for basic riding.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Try two fixed instrument placements at the smallest supported GUI size before offering free placement.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

### G156. Alternate species model selection

- **Rows:** 753, 1519 (2).
- **What it is:** An optional alternate style uses species-specific substitute art only if the corresponding client model actually exists. nbdDragons lists the species using alternate NBD art when available (default empty list). [06 §7 · ModClientConfig.java:190 · 06 §§1–4,8 · DragonStyles.java:15; DragonStylesScreen.java:18]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355). There is no planned alternate species model selection system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A resource pack can offer a stylistic model without changing the specimen’s genetics.
- **Ruling in the way:** none. Keep this with F2.2 post-Beta resource packs so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F2.2 post-Beta resource packs. Test one optional model override with the same saved genome, keeping the ordinary species model when the asset is missing.
- **Cost and risk:** At 100 distinct skins the primary pressure is client cache or GPU memory — static resources need no animal tick or save. Bound client allocation and never accept appearance data as proof of a hit.

### G157. Despawn and persistence for unloaded wildlife

- **Rows:** 255–257 (3).
- **What it is:** Distance, age and exposure can remove a wild individual. Ownership, a resident claim and other persistence conditions exempt certain animals. Despawn requires 600 ticks of life, more than 64 blocks of separation and 6000 unwatched ticks before a .0005 chance each tick. [05 §2 Wild population · DespawnRule.java:13 · 05 §2 Wild population · FaunaBase.java:3630 · 05 §2 Wild population · FaunaBase.java:3614]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage.
- **What Nublar has for the same job:** Planned F1.1–F1.9. A player obtains a species through fossil or amber, DNA, printed egg and incubation — F2.5 supplies further births.
- **Verdict on merit:** Nublar better. A valuable cloned animal should survive a chunk unload independently of who visits the enclosure.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.5 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Already in the plan** — F2.0/F2.4 save animal needs and use game time across chunk unloads (engineering-backlog 117, 159–161). Keep the park specimen when nobody is nearby.
- **Cost and risk:** Cost follows loaded candidate chunks, structures and eligible players. Do not scan the whole herd or load remote regions — save counts and reject duplicate population registrations.

### G158. Template pool weights and block processors

- **Rows:** 1126, 1128–1129, 3756–3782 (30).
- **What it is:** Template-pool weights select structure pieces and a processor changes blocks as pieces are placed — individual structures reuse this machinery. Pack authors edit weighted structure selection and placement in bod/data/bookofdragons/worldgen/structure_set (5 shipped files). The unnumbered boulder roost template is absent from the shipped cave selection pool. [05 §2 Pack folder index · data/bookofdragons/worldgen/structure_set/roost_barrens.json:structures · 06 §4 Structures · worldgen/processor_list/dragon_spawn.json:processors; DragonSpawnProcessor.java:37 · 06 §4 Structures · worldgen/template_pool/roost_barrens.json:elements[0]; structure/stoker_den.nbt (manifest only)]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils.
- **Verdict on merit:** Same. F4.1 digsite variants can share reusable structure pieces and excavated-site dressing.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F4.1, feature-specs 3841–3876, already requires generated fossil sites with buildings and loot — the biome and template selections should describe those sites.
- **Cost and risk:** A pack or loader creates shared records once — 100 animals reuse them. Client projection changes on reload or join — partial publication or malformed external data is the main risk.

### G159. Airframe tuning by body shape

- **Rows:** 1467–1474 (8).
- **What it is:** Flight body plans adjust separate airborne response coefficients, allowing a flapping, soaring or hovering species to feel different while sharing a controller. The flight plan sets top speed by build (falcon 0.9, condor 0.98, sparrow 0.85, hummingbird 0.75, loong 1.1). [05 §2 Body plans · fauna/physics.json:body_plans.*.top_speed · 05 §2 Body plans · fauna/physics.json:body_plans.*.bank_yaw]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. Differences in turning, dive and lift can give a later flyer its own silhouette in motion.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Use one aerial body profile for the first flyer and test its bank, inertia and lift independently before adding another airframe.
- **Cost and risk:** Five class records or one shared lookup per species — at 100 animals evaluate only on growth or pickup. A client may display the result, but the server owns mass and eligibility.

### G160. Roost habitat mutations, claim footprint and saved module upgrade

- **Rows:** 225–226, 1743 (3).
- **What it is:** An installed habitat module records the archetype and decoration seed. A bounded survey captures the footprint once and older controllers upgrade that footprint into module data. A one-time Manhattan flood out to 32 records the footprint of a generated structure. [05 §2 Roosts, 06 §§2,4 · HabitatModule.java:7 · 05 §2 Roosts, 06 §§2,4 · StructureFootprintModule.java:28; ModBlockEntities.java:12 · 06 §1 Network, §§5–6 · RoostControllerBlockEntity.java:30]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** Gap (Nublar has nothing for it). An authoritative habitat footprint lets a builder test enclosure modifications without resurveying the whole paddock each tick.
- **Ruling in the way:** none. Keep this with F3.1 park fences, after Beta enclosure design so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F3.1 park fences, after Beta enclosure design. Carry the 32-block flood as an upper-bound comparison only if a later park feature measures a closed habitat footprint.
- **Cost and risk:** A claim, bed search or footprint can inspect many blocks — stagger work for 100 residents and cache the result. Save the controller and resident IDs — confirm occupancy on load before awarding capacity.

### G161. Allele dominance and colour blending

- **Rows:** 2–7 (6).
- **What it is:** Paired alleles are resolved by rarity and zygosity. Equal tiers can blend colours, while structural alleles choose a part without a colour blend. The lower of two rarity modifiers wins, turning default allele weights 40/30/20/10 into 64/27/8/1 percent before pool fallback. [05 §2 Genome · ModifierConfig.java:75; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Genome · PaletteLayerResolver.java:103]
- **In the paper today:** verdict row: “Genetics. Does a baby inherit from both parents?” (parental inheritance).
- **What Nublar has for the same job:** Built Dinosaur.getBreedOffspring produces a live baby with the mother’s genes. F2.5 plans two-parent midpoint and spread for numerical traits and one-parent choice for categorical traits.
- **Verdict on merit:** Nublar better. A predictable single-parent choice for each categorical gene lets a breeder see where a colour came from.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.5 chooses a parent for each categorical colour, morph, skin and horn trait. Keep the actual inherited value available for editing in F1.5.
- **Cost and risk:** Two alleles per expressed locus are resolved at hatch or edit. A hundred existing adults need no repeated blend — the server persists the selected expression.

### G162. Offspring mutation and new structural alleles

- **Rows:** 29–32, 2565–2572 (12).
- **What it is:** Dead in BoD: mutation settings apply to inherited alleles, individual palette slots and structural genes, but the shipped offspring factory never calls the crossover path. Dead in BoD, inherited alleles mutate independently at .02 by default. [05 §2 Genome · GeneticsCrossover.java:69 · 05 §2 Genome · GeneticsCrossover.java:156]
- **In the paper today:** verdict row: “Genetics. Does a baby inherit from both parents?” (parental inheritance).
- **What Nublar has for the same job:** Built Dinosaur.getBreedOffspring produces a live baby with the mother’s genes. F2.5 plans two-parent midpoint and spread for numerical traits and one-parent choice for categorical traits.
- **Verdict on merit:** Nublar better. Explicit editing gives the keeper a way to introduce new traits without silently changing a carefully bred line.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — Do not introduce silent random structural changes at hatching — the Sequencer already offers an intentional route to a changed trait.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

### G163. Colour taxonomy and distance calculations

- **Rows:** 15–16, 2226–2564, 3098 (342).
- **What it is:** A circular family and shade taxonomy measures the distance between palettes, while the fine comparison measures component differences. The catalogue entries implement the comparison, separate from the decision to link layers. The taxonomy counts circular distance among six hues twice and adds the maximum saturation, temperature or lightness difference for a coarse match. [05 §2 Genome · PaletteCoord.java:23 · 05 §2 Genome · PaletteCoord.java:40]
- **In the paper today:** P16, design D13 (family choice only).
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Theirs better. A reusable family-distance lookup permits economical variations within a recognisable species coat.
- **Ruling in the way:** P16/design D13 restricts correlated colours to unset layers on a new clone. Keep P16’s fresh-clone limit, since a new family draw must not erase an inherited or edited layer.
- **Proposals:**
  - **a. Already in the plan** — F2.2 exposes primary, secondary and layer colour editing. P16/design D13 covers the fresh-clone choice — the source taxonomy is reference data, with no need to recreate every named shade.
- **Cost and risk:** A pack-wide distance table is computed at reload. One fresh clone looks up its family — 100 loaded adults incur zero updates, and clients do not choose the authoritative coat.

### G164. Keeper cooperation with hunting and live prey

- **Rows:** 113–115, 1410, 1415, 1417, 1420, 1423, 1425, 1429, 1431, 1446, 1452 (13).
- **What it is:** Helping against a real combatant, damaging the animal’s current prey and presenting leashed live prey pay distinct owner-attributed rewards. Defending the animal against an existing enemy credits the player's intervention. [05 §2 Taming, 06 §§2,5 · Knowledge.java:849 · 05 §2 Taming, 06 §§2,5 · FaunaWorldEvents.java:160]
- **In the paper today:** 3.5 Trust credit for a player seen defending a mate.
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Nublar better. Giving social credit for manufactured kills tempts the keeper to create danger inside the paddock.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Not for Nublar** — Avoid hunter-assistance trust and doubled leash-delivery credit — normal hunting can still feed the animal.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

### G165. Learning from keeper actions and witnessed harm

- **Rows:** 1442–1445, 1448, 1450, 1453–1458, 1462, 1465–1466 (15).
- **What it is:** A keeper’s actions separately alter recognition, liking, fear and familiarity. Witnessed harm teaches a fraction of a direct response, while an owner’s surprise response can be damped. A direct blow changes recognition and liking using learned 0.5, like 0.03. [05 §2 Mind, acts · fauna/mind.json:acts.blow · 05 §2 Mind, acts · fauna/mind.json:acts.witness]
- **In the paper today:** P1, P1a, P1b, P2, P3, P4, P27, C2, C4, design D1.
- **What Nublar has for the same job:** Planned F2.0/F2.6, P1/P1a/P2/P4/P27 and design D1. Remember identified attackers and individual keepers, cap the entries, and retain damage history across a relog.
- **Verdict on merit:** Nublar better. Harm should attach to the actual keeper and persist without turning every observed interaction into permanent trust credit.
- **Ruling in the way:** P1/P27/design D1 limit saved memory and identify which attackers qualify. Keep the caps and protect the owner, who must remain familiar even in a crowded visitor enclosure.
- **Proposals:**
  - **a. Already in the plan** — D286/F2.6 already tracks keeper-specific trust. See P1/P2/P27 and design D1 for the separately approved harm, witness and attacker rules.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

### G166. Illustrated controls manual

- **Rows:** 551, 1863–1870 (9).
- **What it is:** Eight fixed spreads explain ground, air, water, fighting, taming, keeping, staff and peaceful controls. They can be read independently of the observation journal. The air manual page illustrates steer, throttle, cruise, boost, brake, strafe, dodge, dive, look, land using 10 entries. [06 §§1,2,6 · RiderManual.java:28, assets/book/rider_manual.json:pages; 06 §9 BoD 1.4, 2026-10-27; 06 §6 manual pages · 06 §§1,6 · book/rider_manual.json:pages; RiderManualSpread.java:20]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Theirs better. A control guide can teach a new keeper how to interact without revealing undiscovered species facts.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Later** — Tablet backlog. Write one control spread for each implemented control family, starting with keeper interaction — leave riding pages until D487 supplies actual controls.
- **Cost and risk:** Eight reference spreads are static client content. One open tablet incurs layout work and no 100-animal scan, save update or private roster disclosure.

### G167. Moving sound loops and crossfades

- **Rows:** 811–813 (3).
- **What it is:** The sound follows a moving source — sample duration is cached and adjusted by pitch so a successor starts near the end of the previous loop. Looping voices follow the moving actor and start muted. [05 §2 Sound · ChannelVoice.java:20 · 05 §2 Sound · TakeLengths.java:20]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.3, D349–352/D405. Species calls play with subtitles, varied pitch and volume — nearest four per species supply the audible herd footsteps.
- **Verdict on merit:** Theirs better. A continuous movement sound should follow the animal smoothly without leaving a second loop when it turns away.
- **Ruling in the way:** none. Keep this with R02e Pteranodon/F2.3 audio so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — R02e Pteranodon/F2.3 audio. Test one tracked flyer at two playback pitches — stop its loop on unload, despawn and loss of tracking.
- **Cost and risk:** Only audible moving sounds have a client loop and cached sample length. One stop on losing the tracker prevents an orphan — no world save or loop-position packet is necessary.

### G168. Village smithy and job-site injection

- **Rows:** 502–506, 1132–1137 (11).
- **What it is:** A smithy enters village template pools and a profession uses the registered work site. These additions can exist independently of wild roost generation or wandering traders. Pack authors edit the weights of village house pool entries in bod/data/minecraft/worldgen/template_pool/village/desert (1 shipped file). [06 §4 Structures · data/minecraft/worldgen/template_pool/village/desert/houses.json:elements · 05 §2 Pack folder index · data/minecraft/worldgen/template_pool/village/desert/houses.json:name]
- **In the paper today:** P19, design D13 (paleontologist only).
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils.
- **Verdict on merit:** Nublar better. A village lab and existing workstation make a better introduction to fossils than a dedicated smithing profession.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F4.1 specifies the paleontologist village lab and an existing lab machine as its workstation, with no separate workstation block.
- **Cost and risk:** Cost follows loaded candidate chunks, structures and eligible players. Do not scan the whole herd or load remote regions — save counts and reject duplicate population registrations.

### G169. Wind-driven lean, chains and membranes

- **Rows:** 721–723, 1667–1689 (26).
- **What it is:** A wind sample separately drives body lean, chain response and membrane amplitude. These are visible even when the aerodynamic force on the animal is unchanged. The physics sheet sets wind response (lean) parameter gust_yaw (gust yaw) to 150. [05 §§1–2 Physics sheet · fauna/physics.json:wind.lean.gust_yaw · 05 §§1–2 Physics sheet · fauna/physics.json:wind.membranes.amplitude]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.3. Species clips drive footfalls and body actions, with reduced distant pose work under P20/I5/design D8.
- **Verdict on merit:** Nublar better. Client-side secondary motion can convey a breeze without changing a dinosaur’s route or applying force to every body segment.
- **Ruling in the way:** none. Keep this with R02e Pteranodon so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Trial one visible wing membrane and one near-viewer chain with the same local wind sample — disable both beyond the pose-work distance band.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

### G170. Energy charges for specific actions

- **Rows:** 1723–1731 (9).
- **What it is:** Distance, jumps, flight, boost and discrete attacks add different exhaustion or stamina costs. The reference may spend for a takeoff before passing its headroom test. Flying accrues .04 exhaustion per block plus .02 per powered tick or .05 per boost tick. [05 §2 Stamina and engine thresholds · FaunaNeedsSystem.java:21 · 05 §2 Stamina and engine thresholds · FaunaBase.java:4564]
- **In the paper today:** L2 (takeoff cost paid before checking headroom).
- **What Nublar has for the same job:** Planned F2.4 and F3.3. Animals eat their species diet to meet hunger and use the paddock feeder. DinosaurFeederBlockEntity is the built feeder foundation.
- **Verdict on merit:** Theirs better. Paying for a committed action exactly once makes a failed takeoff or aborted attack feel fair.
- **Ruling in the way:** none. Keep this with R02e Pteranodon and D487 riding so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — R02e Pteranodon and D487 riding. L2 already records takeoff spending before the headroom check. When designing R02e, compare the other source tariffs, including 0.04 exhaustion per airborne block and 0.02 per powered tick.
- **Cost and risk:** At most 100 timed state updates per due interval, staggered by ID, with meters published on change. Save game-time deadlines and reject repeated feed or action credit.

### G171. Putting down, dropping and throwing prey

- **Rows:** 351 (1).
- **What it is:** The release mode selects a quiet set-down, a falling drop or a throw that inherits an impulse. This is independent of whether a saved capture can be reconnected. Release distinguishes setting down, dropping and flinging, with fling gain two and thrown drag .99. [05 §§1–2 Grip, 06 §5 · GripComponent.java:208, fauna/physics.json:grip.fling; 06 §9 BoD 1.4, 2026-10-27]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D532 candidate (feature-specs 1582), L3. Two contacts and a prey-mass cutoff are carried forward — the candidate has no scheduled implementation.
- **Verdict on merit:** Theirs better. Setting down a captured animal could support feeding or transport while a strong fling would change combat.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep D532 parked — resolve this detail against the anatomy of a selected carrier before committing every species to it.
- **Proposals:**
  - **a. Later** — D532 prey handling. Carry the set-down and drop cases — compare the reference fling gain 2 and drag 0.99 only if throwing has a dinosaur use approved for that species.
- **Cost and risk:** For 100 animals, at most 50 disjoint carrier/victim pairs need joint updates — unpaired animals need no solve. Sync attachment changes, validate both UUIDs and clear stale or duplicated holds.

### G172. Route following, missed arrivals and retries

- **Rows:** 3123–3126, 3131–3138, 3141–3147 (19).
- **What it is:** Partial paths, arrival tolerances and progress checks decide when a follower is stuck or should straighten through a door. Recent failed goals can be avoided temporarily. The arrival tolerance in blocks is 0.5. [05 §2 Engine thresholds · MoveTuning.java:7 (arrival_margin) · 05 §2 Engine thresholds · MoveTuning.java:7 (stuck_replans)]
- **In the paper today:** I1, design D2 · verdict row: “Is there a per-herd cap on new fallback paths each tick?”
- **What Nublar has for the same job:** Built HerdMoveControl, NearbyDinosaurSensor, LeaderTrail and FallbackBudget. F2.0/F2.5 retain game-thread routes and a per-herd fallback budget.
- **Verdict on merit:** Nublar better. A stalled animal must be able to try another route without a herd-wide burst of new searches.
- **Ruling in the way:** Paper §3.5, “Path search on worker threads,” keeps searches on the game thread. Keep game-thread budgets because a herd reaching a gate can create a burst of simultaneous path requests.
- **Proposals:**
  - **a. Already in the plan** — F2.4/F2.5 keep the per-herd fallback budget and retry controls. I1/design D2 defines a separate cornered escape test.
- **Cost and risk:** All 100 may request routes or queries together. Use game-thread budgets, stagger work, reject unloaded chunks and separate profiling from network or save traffic.

### G173. Live editor for rider poses

- **Rows:** 796–802, 1915, 3374 (9).
- **What it is:** A developer picks bones, mirrors a pose and previews it while mounted. A saved profile can be reloaded without rebuilding the animal. The ungated client /riderpose command opens the mount’s pose editor. [06 §§2,5–7 · RiderPoseScreen.java:59, RiderPoseCommand.java:31]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package. There is no planned live editor for rider poses system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A live editable seat pose reduces iteration on large dinosaur models even if ordinary players never open an editor.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Preview one seat and two mirrored leans on each of the three later mount candidates — keep editing local and validate saves in the development environment.
- **Cost and risk:** One local developer and mounted subject at a time. Store profile edits outside world gameplay, never accept arbitrary client file paths and send no herd-wide pose updates.

### G174. Unreachable crucible screen

- **Rows:** 1520 (1).
- **What it is:** The crucible screen is present in the client development resources but has no installed opener. It cannot be used as a survival workstation. The dev-only crucible screen has no installed opener (dead). [06 §§1–4,8 · DevTools.java:6]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A laboratory machine would have a real crafting or sample-processing role — this development screen has no such reachable job.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — Do not add an empty laboratory screen — park machinery already has specific inputs and outputs.
- **Cost and risk:** No opener means zero server ticks or live screens for 100 animals. Registering a new opener would require a real menu with validated player access.

### G175. Damage, explosions and airbursts

- **Rows:** 298–301, 3377, 3428–3433 (11).
- **What it is:** An impact handler can choose an explosion strength from charge and launch speed or trigger at an interpolated airburst distance. This damage-delivery decision is separate from visual emission and temporary light. Explosion strength interpolates over charge and scales by 1+speedGain×max(0,current/launchSpeed−1). [05 §2 Ranged · ExplosionImpact.java:31 · 05 §2 Ranged · ExplosionImpact.java:48]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players (breath arsenal only).
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose.
- **Verdict on merit:** No dinosaur use. A splash of blinding saliva can hit a nearby visitor, but a speed-scaled explosive airburst has no planned dinosaur source.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — Retain the single-target spit effect and ordinary body impacts — an airburst introduces explosive area damage into populated exhibits.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

