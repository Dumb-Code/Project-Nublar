# Dinosaur minds, keepers and herd movement

## Part 1. Systems

[Decisions](#a-every-decision-item) · [Improvements](#b-every-improve-item) · [Missing from the paper](#c-systems-missing-from-the-paper) · [Take now audit](#part-3-checks)

The row numbers refer to the [525-row mind ledger](13a_ledger_mind.md). “In the paper today” includes explicit rejections and partial coverage. Each verdict compares the game rule on its merits. A proposal marked **Already in the plan** includes a dated lead answer even where an older plan paragraph still gives the previous rule.

The [decision paper](../../reports/Book%20of%20Dragons%20and%20FAUNA%20Engine%20for%20the%20plan.md) supplies the P, B, I, C and L identifiers. “Design D” means the [companion design](../../reports/Book%20of%20Dragons%20and%20FAUNA%20Engine%20designs.md). Other D-numbers refer to Nublar decisions. BL cites lines or packages in the [engineering backlog](../../docs/plan/engineering-backlog.md), read alongside the [feature specs](../../docs/plan/feature-specs.md), [species reference](../../docs/species-data-reference.md), [art list](../../docs/plan/art-list.md) and [milestone plan](../../docs/project-plan.md). M2 is planned. Built classes below were located with graphify. Cost figures are operation or storage bounds unless identified as plan targets.

### S1. Brain phases and action lifecycle

- **Rows:** 1, 5, 7, 26, 464 (5 rows).
- **What it is:** The server orders stimulus integration, action selection, movement and cleanup so an interrupted action can release its resources. The server runs an eleven-phase mind in the entity AI step with an empty vanilla brain. Each think integrates sight, sound and faculties, hurt, kindness, hand contact, bucks, witnesses and urges before search, per-contact response, settlement and eviction. The winner starts, receives a target briefing, ticks and reports results until replacement stops it and clears its poses and movement. (FaunaBase.java:632,647 · Phase.java:3 · Knowledge.java:617,1058,1493 · KnowledgePass.java:15 · Drive.java:7 · Behavior.java:5)
- **In the paper today:** §2 verdict “Does a fixed order decide between activities that can both run (a threatened animal flees before it eats)?” · design D1 · I8 · design D3.
- **What Nublar has for the same job:** Planned, F2.0 (BL 3195–3213): CORE runs throughout and the highest eligible of nine activities takes control. Each activity has memory-based start and stop conditions.
- **Verdict on merit:** **Nublar better**. Keeper-visible priorities and timers that survive a reload matter more than replacing a working activity stack with eleven phases.
- **Ruling in the way:** Pathfinding report §6 and AI comparison C2 retain the activity ladder and Java behaviour. Keep the ordering because a fleeing juvenile must reliably yield its meal.
- **Proposals:**

  - a. **Already in the plan** — F2.0 starts and stops activities from memories. F2.5 keeps steering between decisions, design D1 processes player events in arrival order, and I8 prevents a replayed hit after reload. (Take now 5, 7, 26, 464.)

- **Cost and risk:** At 100 active animals full-rate movement can run 100 times per tick while sensors remain staggered. Keep decisions server-side, clear the interrupted target and pose, and never replay a pending hit after a reload.

### S2. Elapsed animal time

- **Rows:** 2, 434 (2 rows).
- **What it is:** Some timers advance from world time across unloading, while others advance only when the animal thinks. A saved age and last world tick advance timers across unloading without replaying unseen events. At the 2-to-8-tick distance boundary an evaluation-counted dwell or smoothing rise takes four times as long in world time while tick-based decay and absolute deadlines keep their rate. (MindClock.java:9 · FaunaMind.java:1595 · FaunaTicker.java:95 · Arbiter.java:54)
- **In the paper today:** §2 verdict “Optimization. Is work spread over ticks and by distance?” · design D8 · design D3.
- **What Nublar has for the same job:** Planned, F2.4 BL 4838 and BH.1 BL 7004: use elapsed game time with capped catch-up, and keep distant needs, growth and breeding at normal speed.
- **Verdict on merit:** **Nublar better**. The same animal should not need four times longer to settle because the nearest player crossed a distance threshold.
- **Ruling in the way:** none. Use the elapsed game clock so resting duration is consistent across the player-distance boundary.
- **Proposals:**

  - a. **Already in the plan** — F2.4 BL 4838 and BH.1 BL 7004 explicitly keep biological timers on game time, with bounded catch-up and normal distant needs. (Take now 2, 434.)

- **Cost and risk:** One saved elapsed-time anchor per animal, 100 for a full herd. Server arithmetic on load does not replay unseen events. Moving between distance tiers or relogging must not reset sleep or path deadlines.

### S3. Staggered thinking and distance tiers

- **Rows:** 3–4 (2 rows).
- **What it is:** Nearby animals make decisions more often, while expensive sensor and needs work is distributed across ticks. Identity runs each active tick and a UUID offset modulo 20 spreads sight and needs refreshes across a second. Knowledge through route following run every 2 ticks near players and every 8 beyond max(48 blocks, half simulation range). (FaunaTicker.java:92 · FaunaTuning.java:4 · FaunaTicker.java:97)
- **In the paper today:** P20 · I5 · design D8 · §2 verdict “Optimization. Is work spread over ticks and by distance?”.
- **What Nublar has for the same job:** Built: HerdMoveControl staggers herd steering by entity ID. Planned, F2.0/F2.6 and design D10: phase the first awareness roll, then roll every 200 ticks or every 20 inside twice personal space.
- **Verdict on merit:** **Same**. Spreading a second of sensor work helps both designs, but halving a distant animal's apparent memory speed would change the exhibit.
- **Ruling in the way:** none. Keep biological deadlines independent of the chosen sensor phase.
- **Proposals:**

  - a. **Already in the plan** — F2.6/design D10 phases first detection by ID. BH.1 preserves normal needs, growth and breeding at a distance. P20 already supplies the distance margin. (Take now 3.)

- **Cost and risk:** With 100 evenly phased animals, a 20-tick refresh averages five per tick; identical phases still bunch. No extra client or save fields. Use elapsed biological time so moving the player over a boundary cannot alter hunger or sleep.

### S4. Collapsed animals

- **Rows:** 6 (1 row).
- **What it is:** An incapacitated animal stops acting immediately and its brain remains suspended until recovery. Entering the downed state collapses the action once and suspends all mind phases until recovery. (FaunaTicker.java:109 · FaunaMind.java:613)
- **In the paper today:** P18 · design D12.
- **What Nublar has for the same job:** Planned, F2.6, P18/design D12: an off-by-default switch lets an eligible tame collapse ahead of the killing hit. Actual deaths follow D535.
- **Verdict on merit:** **Same**. An optional recovery window protects a prized tame without preventing ordinary park deaths.
- **Ruling in the way:** none. Keep P18's optional recovery because a keeper can choose the park's death rules.
- **Proposals:**

  - a. **Already in the plan** — P18/design D12 is the approved optional tame collapse in F2.6.

- **Cost and risk:** At most 100 animals can react to one keeper's input. Validate actor, range and cooldown on the server, persist only earned or ordered state and send feedback only to its intended recipient.

### S5. Stimulus inboxes

- **Rows:** 8 (1 row).
- **What it is:** Separate bounded event queues bridge the gap between a stimulus arriving and the mind's next update. Each gameplay event queue holds 16 entries and drops its oldest entry when another event of that type arrives. (Perception.java:25,198 · SenseTuning.java:47)
- **In the paper today:** design D1 · design D10.
- **What Nublar has for the same job:** Planned, F2.6: design D1 keeps a lossless witness incident queue and D10 keeps one pending noise slot per animal. Neither sets a general bounded inbox for other disposable stimuli.
- **Verdict on merit:** **Theirs better**. A bounded event inbox keeps a crowded feeder or a rapid burst of block changes from monopolising the next animal update.
- **Ruling in the way:** none. Reserve the stricter lossless path for compulsory harm so a burst of low-value events cannot erase an injury.
- **Proposals:**

  - a. **Improve** — Use a 16-entry FIFO per transient sensory channel, coalescing repeat events on overflow and routing mandatory harm and witness updates through their existing lossless handling. Package: F2.0/F2.6. Cost at 100: At most 1,600 transient entries per channel for 100 animals, allocated only on use. (Take now 8.)

- **Cost and risk:** At 100 animals × 16 slots, each transient channel holds at most 1,600 pending records. No client or save payload. Preserve authoritative harm under a flood of disposable footfalls.

### S6. Species repertoires and optional brain faculties

- **Rows:** 9–14, 458–460, 462 (10 rows).
- **What it is:** Each animal class composes the drives and social faculties it can actually run, including ground-only, flying and social variants. Construction creates one drive, behaviour and handoff for each enabled recipe after species additions, removals and capability filters. Hobgobbler adds chests and beckons for Loaf and Perch, Terror adds beckons and Pilfer, and Speed Stinger uses the unrideable base. Dead in the ten shipped species, a separate grazer nature builds a reduced repertoire. Unused in the shipped hosts: faculty inventory accessor (#458), grazer factory accessor (#459), catalogue inspection accessor (#460), nature replacement hook (#462). (Nature.java:93 · Pursuit.java:7 · DragonNatures.java:24 · Natures.java:144 · Natures.java:108 · DragonNatures.java:54)
- **In the paper today:** §2 verdict “Entity code. Can a pack add a new creature with species data alone?” · §2 verdict “Data. Can a pack tune AI curves and animation bindings, not only species values?”.
- **What Nublar has for the same job:** Built: SpeciesData and SpeciesReloadListener resolve registered species from checked data. Unknown keys or invalid values fail validation (species reference, “Keys”). Planned, F2.0: share one activity ladder and read species behaviour values.
- **Verdict on merit:** **Nublar better**. Excluding irrelevant hunting or flying behaviours is valuable, but six Beta dinosaurs can share a ladder without a second plug-in runtime.
- **Ruling in the way:** Pathfinding report §6 and AI comparison C2 retain the activity ladder and Java behaviour. Keep the ordering because a fleeing juvenile must reliably yield its meal.
- **Proposals:**

  - a. **Not for Nublar** — A second plug-in brain and its unused repertoire accessors would duplicate the common dinosaur ladder for every new species.

- **Cost and risk:** Validate per species on load, then read one resolved value per user of it. A herd shares its species records. No per-animal packets or player-written config during play.

### S7. Species profile files and authoring examples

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

### S8. Gene-scaled behaviour values

- **Rows:** 16–18 (3 rows).
- **What it is:** A sheet converts gene or trait inputs to behaviour values, with derived inputs and fallback defaults. A scalar or low/high line resolves against a bound trait with species override before the shared sheet and finally the Java default. Caller-supplied readings such as guardedness use clamped input, missing inputs use 0.5 and integer results round. The mind can scale a line with one of six normalized genome stats, but no shipped mind line uses that input. (MindSheet.java:101,117,135 · MindValue.java:69 · MindValue.java:69,82 · MindSheet.java:203 · MindSheet.java:203,225)
- **In the paper today:** I3 · P21 · P24 · P25 · P26 · design D5.
- **What Nublar has for the same job:** Planned, F2.0, D30/D173 and P21/P24–P26 (design D5): the Java effect chooses its gene and curve, config supplies the endpoints, clone variation is ±5%, and intelligence starts at the species midpoint.
- **Verdict on merit:** **Same**. Editable endpoints give species distinct reactions while a known gene still predicts the behaviour of its offspring.
- **Ruling in the way:** D30 keeps gene effects in Java with data endpoints. Keep it so the Sequencer can explain the effect of each edit.
- **Proposals:**

  - a. **Already in the plan** — I3/design D5 already specifies low/high config values, fixed gene readers and rebuild after a config change. (Take now 16.)

- **Cost and risk:** Validate per species on load, then read one resolved value per user of it. A herd shares its species records. No per-animal packets or player-written config during play.

### S9. Individual temperament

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

### S10. Activity names and diagnostic IDs

- **Rows:** 25, 461 (2 rows).
- **What it is:** A named activity catalogue translates internal pursuit selection into an identifier that diagnostics can display. The catalogue has 25 pursuits but only 24 built-in activity IDs, with extensions up to 255 and Sniff displaying as no activity. Dead in the shipped hosts, the extension hook admits new unique activity names up to 255 total, but no dragon registers the missing sniff ordinal. (Drives.java:8,34 · Natures.java:69 · Drives.java:40,63 · Natures.java:78)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0, BL 3195–3213 and 3265–3299: the active rung has a name for inspection. There is no complete activity-ID coverage check.
- **Verdict on merit:** **Theirs better**. A stable name can catch a working activity being shown as idle without exposing temperament or positions to players.
- **Ruling in the way:** none. A load-time naming check can catch a missing diagnostic without affecting survival behaviour.
- **Proposals:**

  - a. **Improve** — At registry load, check that each visible activity has exactly one stable diagnostic name and round-trips once through its display encoding. Package: F2.0/F2.1. Cost at 100: One pass over activity IDs at load, no entity tick or new packet. (Take now 25.)

- **Cost and risk:** One stable-name check per registered activity on startup. Zero herd tick, save or sync work beyond the existing display encoding; reject ambiguous IDs before a viewer can see a wrong activity.

### S11. Replicating visible mind state

- **Rows:** 394 (1 row).
- **What it is:** Clients receive the current visible mind state while detailed observations, scores and paths remain on the server. The server sends activity, pose bits, 5-bit values for each of six traits, 8-bit wariness, stance, signed regard and feeding/refusal flags, while raw bids, paths and per-UUID rows stay local. (FaunaBase.java:1838,1883 · AnimSignalSync.java:19)
- **In the paper today:** P13 · design D6.
- **What Nublar has for the same job:** Planned, F2.0/F2.1 (BL 3213–3230, 3380–3410): changes in need bands and visible activity reach tracking clients. Exact internal values go to an inspecting Debug Stick holder.
- **Verdict on merit:** **Same**. Sending observable change once is sufficient for a crowded public exhibit and leaves detailed keeper relationships private.
- **Ruling in the way:** none. Keep only visible transitions on the tracking channel and supply private data through authorised inspection.
- **Proposals:**

  - a. **Already in the plan** — F2.0 band-on-change sync and F2.1 debug-status bytes already restrict ordinary traffic to what a viewer can observe. (Take now 394.)

- **Cost and risk:** Up to 100 initial tracking snapshots for one viewer; subsequent packets follow visible state edges. Clients receive no raw bids or position estimates. A late join must see the current state without replaying an old one-shot.

### S12. Activity bidding and preemption

- **Rows:** 30–32, 36 (4 rows).
- **What it is:** Each installed drive competes for one active slot against a smoothed incumbent. Every installed drive scores and one wins from species weight × raw bid × unrestrained share, clamped to 0–1. A rising score closes half its gap per think by default while a falling score loses up to 0.005 per elapsed tick times settlement. The first highest bid above 0.02 can replace a holder at or above max(holder, min(1.3 × holder, 0.95)). Unused in the shipped hosts: unused switch bias (#36). (Arbiter.java:54,73 · DriveContext.java:16 · Arbiter.java:54,187 · species/deadly_nadder.json:drives.smoothing · Arbiter.java:73,131)
- **In the paper today:** §2 verdict “Behaviour choice. Do an animal's traits change which activity wins?” · §2 verdict “Does a fixed order decide between activities that can both run (a threatened animal flees before it eats)?” · §3.5 “Score contest for the whole brain” · I2 · I3 · design D3 · design D5.
- **What Nublar has for the same job:** Planned, F2.0 (BL 3195–3213): CORE runs throughout and the highest eligible of nine activities takes control. Each activity has memory-based start and stop conditions.
- **Verdict on merit:** **Nublar better**. A reliably fleeing hatchling or guarding parent is easier to protect than one whose defence loses a smoothed bid.
- **Ruling in the way:** Pathfinding report §6 and AI comparison C2 retain the activity ladder and Java behaviour. Keep the ordering because a fleeing juvenile must reliably yield its meal.
- **Proposals:**

  - a. **Not for Nublar** — Keep the fixed F2.0 priority for conflicting activities. A global score contest could make a frightened juvenile stay at the feeder.

- **Cost and risk:** A full 25-drive election at 100 animals can mean 2,500 bid evaluations per think. Keep the score vector server-local and transient. A client must never choose which urgent activity wins.

### S13. Need-to-urgency curves

- **Rows:** 27–29, 34, 37 (5 rows).
- **What it is:** A need, a cue and a species multiplier determine how urgently an animal starts or stops looking for a resource or companion. Felt urgency is ceiling × need⁴ divided by need⁴ plus threshold⁴, with threshold floored at 0.0001 and ceilings usually 0.70 or 1. An activity can use the greater of its sensory cue and need squared, so hunger alone can initiate searching. Hunt, Pack and Friend release at a seeded 35–75% of entry hunger or company debt above 0.001, with reseating possible and Rest exempt. (BidShape.java:9 · DriveTuning.java:4 · BidShape.java:33 · Arbiter.java:121,143,156 · RestDrive.java:25)
- **In the paper today:** §2 verdict “Behaviour choice. Do an animal's traits change which activity wins?” · I3 · design D5.
- **What Nublar has for the same job:** Planned, F2.0, BL 3213–3225: need bands change on threshold crossings with hysteresis. I3/design D5 configures endpoints for named effects only.
- **Verdict on merit:** **Nublar better**. Band crossings are easier for a keeper to read on a needs panel, and a juvenile continues fleeing even when its hunger spikes.
- **Ruling in the way:** Pathfinding report §6 and AI comparison C2 retain the activity ladder and Java behaviour. Keep the ordering because a fleeing juvenile must reliably yield its meal.
- **Proposals:**

  - a. **Not for Nublar** — Keep the band rules and their hysteresis. Separate fourth-power curves for every drive and species would make it hard to explain why an animal stopped eating.

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### S14. Keeping and releasing a target

- **Rows:** 33, 35 (2 rows).
- **What it is:** A hunter can ignore a slightly better alternative while immediately abandoning a subject that is no longer viable. An incumbent requiring a subject loses its remaining smoothed score when raw falls to 0.02 or less. A valid incumbent normally holds until a challenger scores twice as high, while an invalid incumbent loses protection. (Arbiter.java:80 · Election.java:13 · PreyDrive.java:79)
- **In the paper today:** I2 · design D3.
- **What Nublar has for the same job:** Planned, F2.0/F2.4, I2/design D3: a valid prey or individually chosen unclaimed spot keeps priority until a challenger scores twice as well. Invalid targets lose protection immediately.
- **Verdict on merit:** **Same**. Holding viable quarry avoids switches inside one herd while an invalid target still releases immediately.
- **Ruling in the way:** none. Keep the same twofold margin for valid quarry and release an invalid target immediately.
- **Proposals:**

  - a. **Already in the plan** — I2/design D3 drops an invalid incumbent and applies the 2× margin only while the old prey or unclaimed site is still eligible. (Take now 33, 35.)

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### S15. Visual detection

- **Rows:** 38–41, 43–46, 49 (9 rows).
- **What it is:** Sight combines range, head angle, posture, target size, muzzle shadow, water and light before exposing observed attributes. Visual evidence starts at 1 minus distance divided by radius and must stay strictly positive after penalties and clearance checks. The 3-D angle to the head incurs zero penalty through the perfect cone then rises linearly to 1 at max(peripheral angle, 1.25 × perfect angle). Body darkness subtracts up to 0.8 × (1 − light/15) using the brighter raw sky or block layer, unless the observer has night vision. (SightSense.java:12,53 · SightSense.java:77 · FaunaBase.java:1031 · SightSense.java:107 · WorldSense.java:448)
- **In the paper today:** P2 · P3 · P15 · P22 · P26 · design D1 · design D10 · §2 verdict “Senses. Is sight fully specified?”.
- **What Nublar has for the same job:** Planned, F2.6, P15/P22/design D10: a positive eye-to-target score, line of sight and D162 activity govern notice. Size costs up to 0.3, water costs 0.35, and darkness costs up to 0.8.
- **Verdict on merit:** **Nublar better**. Correct outdoor night light, a predictable nocturnal exception and one shared witness test matter to keepers approaching a paddock.
- **Ruling in the way:** none. Implement the approved visual score and keep the pending Nocturnal boundary with D10.
- **Proposals:**

  - a. **Already in the plan** — P22/design D10 already fixes range, cone, size, day/night and submerged terms. The separate optional muzzle field is S16. D10 keeps one existing lead question on the Nocturnal threshold, applying any positive value until answered. (Take now 40–41, 43–44.)
  - b. **Improve** — Before a visual ray, reject self, dead or removed candidates and creative or spectator players for survival threat detection, using the existing eligible-player set. Package: F2.6. Cost at 100: At most one cheap eligibility test per existing candidate and fewer rays, no second scan at 100 animals. (Take now 38.)

- **Cost and risk:** At 100 animals and five visitors, 500 pairs can be eligible; the vanilla cache permits at most one ray per new pair per tick. Share the visual result with witnesses. Hidden debug results go only to the authorised viewer.

### S16. Blind spot immediately ahead of the snout

- **Rows:** 42 (1 row).
- **What it is:** An optional narrow region on the head's forward axis reduces sight very close to the muzzle. The central blind cone, capped at 60% of the perfect cone, tapers from a 0.9 penalty on axis to zero at its edge, with an 18° Nadder example. (SightSense.java:94 · species/deadly_nadder.json:senses.blindSpot)
- **In the paper today:** P15 · design D10.
- **What Nublar has for the same job:** Planned, F2.1/F2.6, P15/design D10: the optional species field defaults to 0 for all six Beta species, and the Beta score does not read it.
- **Verdict on merit:** **Same**. Keeping the field dormant avoids an inexplicable blind patch during hand feeding while leaving a future anatomy-specific value possible.
- **Ruling in the way:** P15 adds the field unused. Keep it dormant until a species' head geometry gives a player a visible reason for the blind spot.
- **Proposals:**

  - a. **Already in the plan** — P15/design D10 already records the field unused, zero for all six species.

- **Cost and risk:** Validate per species on load, then read one resolved value per user of it. A herd shares its species records. No per-animal packets or player-written config during play.

### S17. Sight-ray clearance and chunk bounds

- **Rows:** 47 (1 row).
- **What it is:** The visual sample checks clearance at the head as well as the line from eye to eye. A positive candidate gets cached head clearance and a separate fluid-ignoring eye ray that rejects unloaded paths or distance over 128 blocks. (WorldSense.java:92,101,131)
- **In the paper today:** P22 · design D10 · §2 verdict “Senses. Is sight fully specified?”.
- **What Nublar has for the same job:** Planned, F2.6, P15/P22/design D10: a positive eye-to-target score, line of sight and D162 activity govern notice. Size costs up to 0.3, water costs 0.35, and darkness costs up to 0.8.
- **Verdict on merit:** **Theirs better**. The extra bounds on the ray are valuable at an unloaded park edge where a sight check should never bring new chunks into memory.
- **Ruling in the way:** none. An unloaded section should end a sight query without changing the detection formula.
- **Proposals:**

  - a. **Improve** — Terminate the existing eye ray at an unloaded section and never cast beyond the D10 sight range. Sight must issue zero chunk-load requests. Package: F2.6. Cost at 100: One loaded-section test per crossed section only on an existing ray. (Take now 47.)

- **Cost and risk:** One existing ray per new pair/tick in design D10; 100 animals viewing five people could present 500 pairs. Cache by pair, stop at an unloaded section and send only actual notice outcomes.

### S18. Seeing through enclosure slats

- **Rows:** 48 (1 row).
- **What it is:** The eye ray can continue beyond a fence or gate, allowing an observer to recognise a keeper outside a pen. The visual ray steps 0.001 past fences or gates and stops after eight casts, while head clearance uses collider geometry. (WorldSense.java:131,170 · WorldSense.java:131)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.6, P15/P22/design D10: a positive eye-to-target score, line of sight and D162 activity govern notice. Size costs up to 0.3, water costs 0.35, and darkness costs up to 0.8.
- **Verdict on merit:** **Theirs better**. A slatted viewing barrier should let visitors make eye contact without granting a path through the enclosure.
- **Ruling in the way:** P22/design D10 calls vanilla cached line of sight before the score. Reopen only its transparent-fence case: a viewing barrier can safely stop feet while admitting sight.
- **Proposals:**

  - a. **Decision** — Should a keeper be visible through a slatted fence while the same animal cannot walk through it? Today: D10 requires clear sight and F3.1 defines collision, with no explicit slat sight rule. Options: Use normal occlusion, or let sight pass tagged open slats up to eight intersections while opaque panels still block it. Recommendation: Use tagged slats with the eight-intersection cap so a viewing fence can contain an animal and still permit a warning. Package: F2.6/F3.1. (Take now 48.)

- **Cost and risk:** For 100 active sight pairs, eight fence intersections could mean 800 casts in one sample. Cache by pair and tick, reject unloaded sections and share only the resulting notice. Check that sight never enables a strike through a fence.

### S19. Food and hand-offer perception

- **Rows:** 50–52, 419, 502 (5 rows).
- **What it is:** An animal sees dropped food and hands, combines simultaneous offers and distinguishes an eligible meal from the item requested. Dry desirable drops outside the animal’s own hoard get an eye ray to y + 0.25 with visual area 0.25 and local raw light, retaining the nearest 16. The scan appends food offers and touch invitations from visible holders independently of the 16-drop cap. Per holder the highest craving wins, while either hand being edible sets the edible flag even if the higher-scoring offer was an inedible gift. (WorldSense.java:509,519 · Perception.java:59 · WorldSense.java:544,582 · SensedItem.java:7 · Larder.java:99,107)
- **In the paper today:** P6 · design D6 · P1b · design D1.
- **What Nublar has for the same job:** Planned, F2.6, D286/D495 and P6/design D6: a calm, eligible hand meal earns 10 trust, a favourite 15 and a treat 20. The last hand-filler earns 2 for a feeder meal and hopper fills earn zero. D287 also lets a sneaking player holding the right food enter a calm animal's personal space without warning.
- **Verdict on merit:** **Theirs better**. Showing a hungry animal the food before spending it makes feeding clearer, provided one offer cannot attract a whole pen into the same spot.
- **Ruling in the way:** D287 admits a calm, sneaking handler holding food, and D286/P6 reserve trust for feeding. Keep both; a glance can show interest without paying trust.
- **Proposals:**

  - a. **Decision** — Should displaying edible food attract a hungry dinosaur before the keeper feeds it? Today: D287 already recognises held food on a sneaking player, and D286/P6 award credit only on delivery. No feeding-specific head turn is prescribed. Options: Keep delivery only, or allow one calm hungry animal within 6 blocks to face the hand without a path or trust payment. Recommendation: Allow facing only, so the keeper can identify an interested animal without drawing the entire herd. Package: F2.6.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### S20. Event hearing

- **Rows:** 53–55, 57–58, 63–64 (7 rows).
- **What it is:** Hearing carries a server-side vibration over time, filters its source and estimates a position from the resulting strength. Base radii in blocks are 6 for forage, 12 locomotion, 18 building, 24 combat, 20 vocal, 64 roar and 128 direct call. Hearing radius multiplies by skill capped at 2 and by 1 − 0.6 × min(speed/0.25,1), with linear strength down to zero at the edge. Self, spectators, creative players, dampened sources and crouched steps are excluded, while a crouched block break can still be heard. (NoiseKind.java:10 · SenseTuning.java:21 · HearingSense.java:12,25 · HearingSense.java:12 · FaunaNoiseListener.java:140,165)
- **In the paper today:** P14 · P23 · design D10 · §2 verdict “Is hearing fully specified?”.
- **What Nublar has for the same job:** Planned, F2.6, P14/P23/design D10: apply sound-kind radii, species hearing up to 2 and motion down to ×0.4. Vanilla events stop at 16 blocks after scaling and an alarm keeps its range.
- **Verdict on merit:** **Nublar better**. An alarm audible at full range and silence for sneaking footsteps make more sense in a moving herd than applying one speed penalty to everything.
- **Ruling in the way:** none. Use the accepted range after motion scaling and leave the alarm exception intact.
- **Proposals:**

  - a. **Already in the plan** — P14/P23/design D10 already define server events, event radii, motion, quiet footsteps, the vanilla range cap and the alarm exception. (Take now 53–55, 57.)

- **Cost and risk:** 100 animals hearing one event means up to 100 range tests; 100 simultaneous calls can mean 10,000. A listener with a vibration in flight rejects another offer early. Keep validation on the server so muting client audio cannot suppress detection.

### S21. Filtering ordinary herd sounds

- **Rows:** 56 (1 row).
- **What it is:** Ordinary movement made by animals of the same kind is attenuated independently of explicit social calls. Ordinary same-species noise has 0.1 range, while vocal, call and roar retain their normal range. (HearingSense.java:12 · SenseTuning.java:47)
- **In the paper today:** P11 · P14 · P23 · design D10.
- **What Nublar has for the same job:** Planned, F2.6, P14/P23/design D10: apply sound-kind radii, species hearing up to 2 and motion down to ×0.4. Vanilla events stop at 16 blocks after scaling and an alarm keeps its range.
- **Verdict on merit:** **Nublar better**. Suppressing unexplained group footsteps at the investigation stage avoids drowning out a meaningful sound from an unrelated animal of the same species.
- **Ruling in the way:** Design D10 distinguishes a known group or parent from an unfamiliar member of the same species. Keep this filter so an unrelated animal remains audible.
- **Proposals:**

  - a. **Already in the plan** — Design D10's “Do not copy” explicitly replaces FAUNA's ×0.1 same-species sound reduction with group and parent filtering for unexplained noise. Ordinary herd traffic therefore cannot repeatedly launch investigations; P14/P23 preserve alarm range. (Take now 56.)

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### S22. Calls and directed challenges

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

### S23. Walking out to investigate repeated noises

- **Rows:** 147, 181–184 (5 rows).
- **What it is:** Repeated unexplained sounds build one destination that the animal can approach and observe before clearing it. More than one unexplained noise earns 0.20 × bravery × sqrt(clamp((effective count − 1)/19)), with meal noises weighted by hunger. After 100 quiet ticks mystery count falls by 0.025 per tick, reducing its meal portion proportionally. Investigate approaches within 3 blocks or within 9 with clear sight, then looks for round(150 × bravery) ticks and clears the point. (NoiseDrive.java:26 · InvestigateHandoff.java:11 · Noises.java:47,61 · Investigate.java:36 · InvestigateHandoff.java:29)
- **In the paper today:** P11 · P13 · design D6 · design D10.
- **What Nublar has for the same job:** Planned, F2.6, P11/design D10: two unexplained noises within 4 blocks and 200 ticks send one calm group member. It looks for 60 ticks, returns, and takes a 1,200-tick cooldown.
- **Verdict on merit:** **Nublar better**. A keeper can trace one animal's trip out and back, and a whole herd need not inspect the same noise.
- **Ruling in the way:** none. A single claimant and a cooldown give repeated noises a visible, bounded result.
- **Proposals:**

  - a. **Already in the plan** — P11/design D10 already defines the trigger, 200-tick stale slot, 3-block arrival, 60-tick look and cooldown on a failed route. (Take now 147, 182–184.)

- **Cost and risk:** One investigation claim per herd means two budgeted paths for a completed visit (out and back), even with 100 listeners. The slot, origin and route are transient, with no new packets; repeated gate noise encounters the cooldown.

### S24. Orienting to one sound

- **Rows:** 65 (1 row).
- **What it is:** A listener can point its head at a single event without walking over to investigate. An awake listener with a free head looks toward a noise for round(40 × strength) ticks if at least 6, except toward its vehicle. (FaunaBase.java:1234 · HeardSound.java:16)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0/F2.3, BL 3275: idle head look is available. P11/design D10 turns to look on reaching the investigation point, with no initial single-noise glance.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A short head turn would let a keeper see the moment one sound registered without committing an entire dinosaur to a path.
- **Ruling in the way:** none. One idle head turn is worth deciding independently of the already approved walk.
- **Proposals:**

  - a. **Decision** — Should an awake animal glance toward one audible event before a second noise can make it investigate? Today: P11/D10 requires two unexplained sounds for a walk and specifies looking at the destination. Options: Keep the current response, or let the idle head glance for 6–40 ticks after one strong unidentified sound without turning the body. Recommendation: Add the glance so the keeper can tell the first sound registered without starting a path. Package: F2.6/F2.3. (Take now 65.)

- **Cost and risk:** For 100 visible animals client work follows visible poses or one-shot events. Reuse the server action state and send on transitions. Reject duplicate events on reload or replay.

### S25. Direct contact and injury attribution

- **Rows:** 66–67, 126, 422 (4 rows).
- **What it is:** Direct contact identifies a rider or attacker even if the observer never acquired it by sight, and harm changes the resulting opinion. An unseen attacker gets a full position fix on contact and severity saturates at damage divided by one-quarter maximum HP. A meant hit or a hit without another intended mark takes full blame, while a stray retains (1 − goodwill to striker) × (1 − anger toward intended victim). A settled animal surprised by an unseen attacker uses the retained blame share as closeness even outside the 8-block sight-startle ring. (TouchSense.java:10 · Representation.java:598 · Hurt.java:16 · Knowledge.java:799 · Knowledge.java:774,813,432)
- **In the paper today:** P1 · P1a · P27 · design D1 · P2.
- **What Nublar has for the same job:** Planned, F2.6, P1/P1a/P1b/design D1: save fear and familiarity beside each player's trust, age fear during absence, deduct 20 trust for a hit and scale warning distance from ×0.5 to ×1.5.
- **Verdict on merit:** **Same**. Crediting the actual attacker makes fear comprehensible even when the first hit came from behind.
- **Ruling in the way:** none. Preserve identification on direct contact even when a sight roll never ran.
- **Proposals:**

  - a. **Already in the plan** — P1a/P27/design D1 identify the attacker on a direct hit and use damage divided by one quarter of max health, capped at 1, independently of seeing the attacker. (Take now 66.)

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### S26. Inspecting an unfamiliar individual

- **Rows:** 156, 313 (2 rows).
- **What it is:** An animal approaches an unfamiliar visible individual and examines it briefly before deciding how to react. Sniff bids 0.35 × bravery × unfamiliarity × emotional safety × nearness × unaroused share for the nearest visible calm responder, excluding prey and ineligible rivals. A curious animal can stalk if aggression exceeds nerves and record a look every 60 ticks at standoff, suppressing repeat inspection through familiarity. (SniffDrive.java:33 · SniffHandoff.java:14 · SniffHandoff.java:25 · Solicit.java:51)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0, BL 3265–3299: weighted idle acts include looking at a mate or a still player inside 8 blocks for 45–90 ticks. Animals resume travel for the herd or for needs.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A visible inspection of an unfamiliar animal could make a new herd introduction readable without giving every pair a permanent relationship.
- **Ruling in the way:** none. Try a single encounter cue before introducing any lasting individual record.
- **Proposals:**

  - a. **Decision** — Should a calm dinosaur inspect a newcomer once on joining a herd? Today: F2.0 offers general idle looks, with no encounter-specific inspection. Options: Keep general looks, or let one idle member face the newcomer for 40 ticks once per group entry. Recommendation: Try one look with no path, saved friendship or trust change so arrivals are visible at low cost. Package: F2.5.

- **Cost and risk:** One group-entry event can nominate one idle member, without 100 per-animal searches. Keep the 40-tick look transient and reuse head tracking; repeated joining must not yield trust.

### S27. Olfaction and scent trails

- **Rows:** 68 (1 row).
- **What it is:** The action named Sniff inspects a visible subject and has no world scent field to follow. Sniff inspects a visible individual and the senses expose no odour trail or smell source. (SniffDrive.java:33 · Perception.java:25)
- **In the paper today:** §2 verdict “Is there scent?” · P10 · design D3.
- **What Nublar has for the same job:** Planned exclusion, F2.0/F2.6, D16/D48: Beta uses last-seen and heard evidence, with P10's motion estimate. There is no scent channel in either release.
- **Verdict on merit:** **Same**. Neither game needs an invisible scent trail to explain how a lone hunter searches a recently occupied spot.
- **Ruling in the way:** D16/D48 exclude scent from Beta. Keep the exclusion until a track can tell the keeper something sight, sound and the last known position cannot.
- **Proposals:**

  - a. **Not for Nublar** — Keep visual and auditory tracking for Beta under D16/D48. Neither mod supplies a scent implementation for a dinosaur to inherit.

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### S28. Species and clade relations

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

### S29. Maintaining an individual position estimate

- **Rows:** 71–73 (3 rows).
- **What it is:** A live record starts with the subject's prior and stores where it was found, how it moved and how certain the animal is now. A new live UUID loads its opinion, applies its kind prior, seeds hostile fear or anger and reapplies an earned tolerance band. A new scan serial updates velocity, while intervening thinks refresh the visible fix and preserve peak salience. Visible confidence is 1 and a hidden fix decays as exp(−age/40) through tick 80 then as exp(−2) × 80/age times its last fix scale. (Knowledge.java:1556 · Representation.java:13 · Representation.java:520,562 · Perception.java:25 · Representation.java:462,598)
- **In the paper today:** P10 · design D3 · §2 verdict “Does an animal know other animals as individuals, with a graded relation?”.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, P10/design D3: a lone hunter checks up to 40 ticks of the lost quarry's last motion, then its last seen point. A pack retains its shared target.
- **Verdict on merit:** **Same**. One fresh fix for the current quarry is enough for a credible pursuit without tracking the velocity of every herd neighbour.
- **Ruling in the way:** none. Track the current quarry only, using distinct observation times to avoid a spurious zero velocity.
- **Proposals:**

  - a. **Already in the plan** — P10/design D3 samples the current quarry at distinct ticks, 10 ticks apart, before deriving horizontal velocity. (Take now 72.)

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### S30. Predicting and searching for lost prey

- **Rows:** 74–75, 329 (3 rows).
- **What it is:** A lone hunter alternates between pursuit and searching an estimate of where its quarry went. A missing target’s velocity projects its last fix forward at most 40 ticks and at most one base sight radius. After 80 unseen ticks an animal within 3 blocks of a clear estimate searches for round(150 × bravery) qualifying ticks, then zeroes fix and presence. Hunt switches between stalking known prey, hostile engagement and an ALERT search when contact has been absent about 80 ticks, stopping within 3 blocks of the estimate. (PositionEstimator.java:5 · DriftEstimator.java:12 · Knowledge.java:1067 · Representation.java:662,672 · Hunt.java:56,94 · FightHandoff.java:9)
- **In the paper today:** P10 · design D3.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, P10/design D3: a lone hunter checks up to 40 ticks of the lost quarry's last motion, then its last seen point. A pack retains its shared target.
- **Verdict on merit:** **Nublar better**. Searching the projected point and then the last confirmed point gives a lost lone hunter a believable second chance with a bounded number of paths.
- **Ruling in the way:** none. Keep the projection followed by the last confirmed point so a fast turn does not erase the trail.
- **Proposals:**

  - a. **Already in the plan** — P10/design D3 caps projected travel at 40 ticks, gives the prediction and last-seen searches explicit exits, and preserves D389's no-progress watchdog. This also matches the distinct-time sampling in S29. (Take now 74–75, 329.)

- **Cost and risk:** Up to one extra budgeted prediction path per loss for a lone hunter, and none per individual pack member. The two timed sightings and search phase are server-only and transient; an unloaded target must not be pursued as current.

### S31. Memory of an individual keeper

- **Rows:** 79–83, 87, 96–98, 476, 511 (11 rows).
- **What it is:** The animal remembers an individual's fear, familiarity, goodwill and past harm after the immediate reaction has ended. Remembered harm contributes persistent fear of an identified keeper independently of an immediate alarm. On archive recall positive fear and anger retain 0.85 per 24,000 elapsed ticks and unbanded dislike retains 0.95, while trust, familiarity, positive like and bond persist. Separate saved records hold UUID feelings, relation bands, bout decisions, kind lessons, last-seen stamps, archive and age cursor, while transient stirs and positions rebuild. (Knowledge.java:193,229 · SocialBook.java:170 · mind.json:memory.dislike_kept_per_day (0.95) · SocialBook.java:626,697 · FaunaMind.java:1595)
- **In the paper today:** P1 · P1a · P1b · P4 · P27 · C2 · C4 · I8 · design D1 · §2 verdict “Memory. Can harm leave fear of one player after the alarm ends?”.
- **What Nublar has for the same job:** Planned, F2.6, P1/P1a/P1b/design D1: save fear and familiarity beside each player's trust, age fear during absence, deduct 20 trust for a hit and scale warning distance from ×0.5 to ×1.5.
- **Verdict on merit:** **Nublar better**. A keeper can earn trust despite being feared, and returning to the same world should preserve both facts without a diary for every herd pair.
- **Ruling in the way:** D163/D286/D495 define trust acts, with the P1 series adding fear and harm costs. Keep earned care distinct from the distance at which an animal warns.
- **Proposals:**

  - a. **Already in the plan** — P1/design D1 saves player fear and familiarity, retains 0.85 of fear per day away, and C2/C4 cover restart and crowded parks. (Take now 80, 87, 98.)

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### S32. Loading older keeper records

- **Rows:** 99 (1 row).
- **What it is:** When the saved relationship format changes, earned standing can be converted on load instead of being discarded. Old Standings records migrate into fear, anger and the ritual marker on load. (SocialBook.java:753,848)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, BH.1 D391: custom save roots have versions and a round-trip check. C2/design D1 preserves new records over restart, without a specified migration from a trust-only record.
- **Verdict on merit:** **Theirs better**. An existing park should not lose months of care because a save update added two feelings to an existing keeper record.
- **Ruling in the way:** none. Preserving an existing keeper's earned trust warrants a versioned read on load.
- **Proposals:**

  - a. **Improve** — Read an older save with trust but no fear or familiarity as one existing trust row with the new fields at zero, and verify two save/load cycles leave its trust unchanged. Package: F2.6. Cost at 100: One pass over existing keeper records on first load, zero work on later ticks. (Take now 99.)

- **Cost and risk:** One migration per saved record on load, with no ongoing server or client work for 100 animals. Preserve the original trust and never grant it twice.

### S33. Working memory and archive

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

### S34. Expiring and evicting live contacts

- **Rows:** 76–78 (3 rows).
- **What it is:** Live contacts expire, can be evicted under pressure and are handled differently on temporary departure versus permanent death. Hidden nonowners expire after species forget time × (1 + 9 × familiarity²), extending familiar contacts up to tenfold. Above the species target of 6–20, hidden nonowners go first by salience × familiarity multiplier divided by age since first known, leaving all visible contacts and the owner protected. Every 20 ticks the host forgets a hidden offline, creative or spectator player as returnable, treating nearby player deaths as returnable and ordinary animal deaths as final. (Knowledge.java:2026 · Representation.java:480 · Knowledge.java:2037 · Representation.java:476 · FaunaBase.java:636 · FaunaWorldEvents.java:186)
- **In the paper today:** P1 · P27 · I8 · C2 · C4 · design D1 · §2 verdict “Performance. Can one dense group still cost work that grows with the square of its size?” · §2 verdict “Does an animal know other animals as individuals, with a graded relation?”.
- **What Nublar has for the same job:** Planned, F2.6, design D1/I8/C2: protect owners and positive trust across relog, bound optional player rows at 32 even in view, and keep at most eight non-player threat rows. Live presence is transient.
- **Verdict on merit:** **Nublar better**. An actual cap that applies even to visible entries prevents a busy paddock erasing important keeper history or retaining every animal in sight.
- **Ruling in the way:** none. Preserve earned players across departure and cap optional live contacts even when they are visible.
- **Proposals:**

  - a. **Already in the plan** — P1/P27/design D1, C2 and I8 retain earned keeper history across a relog, clear transient evidence, bound optional rows even in view and distinguish attacker groups from individual herd members. (Take now 78.)

- **Cost and risk:** At 100 animals and five visitors the test covers 500 animal–player relationships, plus up to 800 attacker keys. Optional caps still apply in view. Protect earned trust across relog and keep raw relations server-side.

### S35. Learning about an unfamiliar kind

- **Rows:** 89–91 (3 rows).
- **What it is:** The animal generalises from previous encounters with a kind before it knows a new individual. On meeting a non-prey stranger, other individuals and dropped lessons contribute warmth or hostility weighted by familiarity and divided by three acquaintances. For a stranger goodwill can soften hostility as far as ignore, without directly promoting the stranger to PACK. Learned hostility toward animals is associated with the encountered individual and kind, with negative like split between fear and anger or evenly when neither dominates. (SocialBook.java:58,101,253 · Bend.java:180 · SocialBook.java:58 · SocialBook.java:58,253 · Knowledge.java:1556)
- **In the paper today:** P4 · P27 · design D1.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, P4/P27/design D1: forgotten harm seeds at most 20/100 fear for a stranger or attacker species. Up to eight non-player attacker rows use group identity or species.
- **Verdict on merit:** **Nublar better**. A survivor can learn caution around a predator species without all strangers becoming tame after the keeper befriends one animal.
- **Ruling in the way:** none. Keep adverse generalisation capped because caution should transfer more readily than trust.
- **Proposals:**

  - a. **Already in the plan** — P4/P27/design D1 settle negative generalisation, the species fallback and the 20-point cap.

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### S36. Tolerance bands for familiar individuals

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

### S37. Peaceful difficulty and player aggression

- **Rows:** 95 (1 row).
- **What it is:** On Peaceful a player can remain a subject the animal avoids after predatory and rival responses are suppressed. On Peaceful, player-directed attack, rivalry and predation resolve to fear. (Bend.java:172 · Knowledge.java:1266)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing specifies a Peaceful-only response to a player. Planned, F2.6, D13/D488: choose an ordinary species response and respect the player-target switches.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. Converting hostile player responses to fear on Peaceful keeps dinosaurs reactive without turning a family paddock into a source of unavoidable attacks.
- **Ruling in the way:** D488 supplies independent server switches for wild and tame player targeting. Keep those switches authoritative if the lead adds a Peaceful-specific response.
- **Proposals:**

  - a. **Decision** — On Peaceful, should a dinosaur that would attack a player flee from them instead? Today: D488 exposes target switches and D13 defines flight or standing, with no approved Peaceful rewrite. Options: Keep the ordinary switches, disable player attacks silently, or turn player attack into avoidance on Peaceful only. Recommendation: Use avoidance on Peaceful while keeping the species' warning, so visitors see a response without a lethal attack. Package: F2.6. (Take now 95.)

- **Cost and risk:** One server difficulty check per considered player response and up to 100 responses to one visitor. No new save state or client input; difficulty and owner protections must apply before target creation.

### S38. Owner’s relationship page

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

### S39. Reading a keeper’s approach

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

### S40. Personal space and shooing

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

### S41. Reassurance and introductions

- **Rows:** 111–113, 197, 428, 481 (6 rows).
- **What it is:** Reassurance can spread from feeding or a trusted owner to a negatively regarded animal or another person present. A tamed conspecific estimated within 6 blocks of a person can soften that person’s alarm according to sympathy regardless of ownership. A guest’s introduction multiplier is 1 + owner bond/1,000 when the animal sees its own owner within 16 blocks of itself. An owner feeding their tame warms that animal toward visible, negatively regarded housemates or vouched contacts other than the feeder, up to the pack or ignore line. (Vouch.java:12 · Knowledge.java:1392 · Knowledge.java:286,300 · Knowledge.java:901,1579 · SocialBookTuning.java:14)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A known keeper could ease the first meeting between selected animals, but unrestricted introductions would erase the consequences of a badly mixed paddock.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Decision** — Should a familiar keeper be able to introduce two animals safely at a feeder? Today: D286 awards keeper trust and D438 sets species relations, with no positive introduction. Options: Keep species rules, or allow one calm same-species introduction per day that cannot override prey or hostility. Recommendation: Keep species rules for Beta because a feeder visit should not conceal an unsafe species combination. Package: F2.5/F2.6.

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### S42. Alarm and anger over time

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

### S43. Surprise and startle

- **Rows:** 118–120 (3 rows).
- **What it is:** An unexpected nearby contact can trigger a short startle signal and leave some learned caution after the surprise. After 100 elapsed ticks since the first integration, a newly visible player or negative kind can startle within 8 blocks beyond half-width according to misplaced expectation, proximity and trust. Owner or household status multiplies surprise by 0.2, fear rises only by the excess over existing fear, and 10% of the fear and anger increments is learned. A spike at least 0.5 or a recent surprise publishes STARTLED, with surprise lasting 20 ticks. (Knowledge.java:427,464,624 · mind.json:knowledge.settle_in_ticks (100) · Knowledge.java:432,442 · mind.json:knowledge.surprise_anger · FaunaMind.java:405 · PoseFlag.java:3)
- **In the paper today:** P3 · P27 · design D1.
- **What Nublar has for the same job:** Planned, F2.6, P3/design D1: within 6 blocks an unseen player can startle unless trust is above 70% of threshold, previously noticed players use 40%, and a player still in sight cannot startle.
- **Verdict on merit:** **Nublar better**. Recognising the keeper before the final 6 blocks makes a startle avoidable and keeps a familiar handler from frightening the herd repeatedly.
- **Ruling in the way:** none. Keep the noticed-versus-unnoticed distinction so a steady, visible approach does not cause a surprise.
- **Proposals:**

  - a. **Already in the plan** — P3/P27/design D1 define the startle episode and D63 feeds it into the herd alarm. F2.5 BL 5087–5091 assigns the startled reaction at 6 blocks. (Take now 118, 120.)

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### S44. Herd panic and shared escape heading

- **Rows:** 121–122, 327–328 (4 rows).
- **What it is:** A quorum of recently startled, moving packmates can trigger escape along their mean heading. At least 34% of known nonplayer PACK contacts must have startled in 30 ticks, counting only owned packmates for an owned observer, and their running group must supply a usable heading. Mean horizontal velocity of recently startled PACK contacts must reach 0.05 blocks/tick, then a virtual threat 24 blocks behind the heading makes the herd flee along it. A live escape route changes direction after at least 20 ticks and a 22.5° change, avoiding a new solve for every small threat movement. (FaunaMind.java:388 · ThreatDrive.java:66,134 · Herd.java:36 · ThreatDrive.java:121 · Flee.java:34 · SurvivalTuning.java:12)
- **In the paper today:** P8 · design D2 · §2 verdict “Emergent AI. Does a herd's flight pull each member along?”.
- **What Nublar has for the same job:** Planned, F2.5, D63 and P8/design D2: members use the herd's escape heading from the start, then use their own escape if the shared direction is blocked.
- **Verdict on merit:** **Nublar better**. Starting along the herd's heading avoids stragglers even before a third of the group has panicked, while a blocked animal still has an escape.
- **Ruling in the way:** none. Keep shared heading with a blocked-route fallback so the herd can split around a fence.
- **Proposals:**

  - a. **Already in the plan** — P8/design D2 sets shared heading, blocked-heading fallback and a 20-tick or arrival repick. This carries bounded reaiming, with Nublar's own thresholds. (Take now 122, 328.)

- **Cost and risk:** Design D2 reads at most 100 members per shared-heading step, about five reads/tick averaged over 20 ticks. Fallback remains two paths/herd/tick. No saved panic direction or client authority.

### S45. Courage in company

- **Rows:** 123–125, 506 (4 rows).
- **What it is:** Visible kin or an owner can steady a frightened animal and speed recovery after danger. Visible nonplayer PACK contacts within 16 blocks add 0.6 × sympathy × count/(count+2) of missing bravery. The kin lift speeds short-term fear decay by a factor of 1 + 1.6 × lift. A visible owner adds 0.6 × bond/1,000 of remaining courage after the kin contribution. (Courage.java:13 · Knowledge.java:365 · Courage.java:26 · Knowledge.java:1102)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built: DinoGroup records members and the leader, and HerdMoveControl follows the leader's journey. Planned, F2.5 (BL 5034–5085): a separated member returns to its spot at ×1.2 speed. Planned D271/F2.4 adds stress for isolation; group membership confers no instant courage bonus.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A nearby adult or keeper calming a frightened youngster could make reuniting the group valuable without making a herd immune to predators.
- **Ruling in the way:** D13/D485/D488/D523 and P9 constrain standing, protecting young and retaliating when cornered. Keep those exceptions because young, parents and owners need different outcomes.
- **Proposals:**

  - a. **Decision** — Should a youngster calm faster when an adult of its herd returns? Today: D271 already makes isolation a stress cause and D63 spreads alarm, without a separate courage bonus. Options: Let isolation end normally, or double calm recovery for one 1,200-tick stress step after reunion. Recommendation: Keep the ordinary recovery until playtests show youngsters staying frightened after isolation ends. A defender should not neutralise an active predator. Package: F2.4/F2.5.

- **Cost and risk:** For 100 animals, check the changed group on reunion or reuse the existing 1,200-tick stress step. No client signal beyond stress changes or new permanent family record. Splitting and rejoining must not clear panic.

### S46. Fighting back after injury

- **Rows:** 127–129, 142, 424 (5 rows).
- **What it is:** A blow can turn avoidance into hostility and change the victim's feeling about a previously trusted attacker. Fight share ramps across ±0.1 of mean courage and aggression around 0.5, or 0.4 when cornered, times 0.35 + 0.65 × health fraction. Like loss takes the larger of graded wound fraction and 0.25 × min(1,damage/8)², with a 0.03 courting floor before attribution. Enmity weighs hot anger immediately or cooler anger with pressure against a nonritual foe, attenuated by health, belief, 48-block nearness, offers, the owner’s word and 200-tick failed reach. (Bend.java:11,22 · Knowledge.java:410,817 · SocialBookTuning.java:46 · Knowledge.java:833 · EnmityDrive.java:35 · FightHandoff.java:9)
- **In the paper today:** P1a · P9 · P27 · design D1 · design D2 · I1 · P1.
- **What Nublar has for the same job:** Planned, F2.6, D13/D485/D488/D523: species response, young and family protection, owner/target switches and the retreat recheck every 20 ticks constrain retaliation.
- **Verdict on merit:** **Nublar better**. Park visitors need predictable protection from owners' tames, and a wounded or cornered animal must still respond according to its species.
- **Ruling in the way:** D13/D485/D488/D523 and P9 constrain standing, protecting young and retaliating when cornered. Keep those exceptions because young, parents and owners need different outcomes.
- **Proposals:**

  - a. **Already in the plan** — D13/D485/D488/D523 and P9/D2 already define who can stand, retreat or counterattack. P1a handles trust lost to a player hit.

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### S47. Witnesses to harm

- **Rows:** 130–133, 510 (5 rows).
- **What it is:** Nearby witnesses evaluate the attacker, victim, their relationship and whether a strike was intended, accidental or lethal before learning hostility. Hurt fans out to minds in the largest species radius, then checks head clearance, a clear ray and the observer’s base range without a cone or sleep adjustment. A caring witness of an unintended hit learns 25% of its attributed anger without imposing the deliberate-hit hostility floor. A caring witness with a clear incident ray reacts to a kill at severity 1 before the victim is forgotten, projecting RIVAL for same species or ATTACKS for other species. (FaunaWorldEvents.java:207,265 · Perception.java:130 · Knowledge.java:1026,1039 · mind.json:acts.witness.learned (0.25) · FaunaWorldEvents.java:186 · Knowledge.java:1805)
- **In the paper today:** P2 · P27 · design D1 · §3.5 “A standing herd attacking a player together after a witnessed hit” · §2 verdict “Witnessed events. Does a bystander remember who deliberately hurt a mate?”.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, P2/P27/design D1: a group member that can see harm to a mate records the attacker, at roughly a quarter of direct fear and twice that for young.
- **Verdict on merit:** **Nublar better**. Witnesses that actually saw a mate get hurt can recognise the culprit later without an entire exhibit piling onto the player.
- **Ruling in the way:** D63 and P2 spread alarm and attacker recognition without ordering a group attack. Keep that distinction so an incidental hit cannot mobilise the entire paddock.
- **Proposals:**

  - a. **Already in the plan** — P2/P27/design D1 reuse the awake sight result and identify group or parental witnesses. The main queue budgets 512 sight checks per level per tick and handles killing incidents specially. (Take now 130.)

- **Cost and risk:** Design D1 budgets 512 sight checks/level/tick for ordinary incidents. With 100 animals, 100 simultaneous victims can approach 20,000 tests; kills and unload flushes are urgent exceptions. Raw blame records stay off the wire.

### S48. Remembering injuries and other danger sites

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

### S49. Routing around remembered danger

- **Rows:** 137 (1 row).
- **What it is:** A known danger site increases the cost of routing through nearby cells. Each affected route step pays up to 8 times its local danger value. (FaunaMind.java:321 · Places.java:125)
- **In the paper today:** §2 verdict “Does an animal remember places after an encounter?” · design D1.
- **What Nublar has for the same job:** Planned, F2.4, D61 (BL 4831): damage to the animal or a group mate's death puts a soft route cost within 6 blocks for 24,000 ticks. The plan gives no eight-site capacity or 3-block merge rule.
- **Verdict on merit:** **Same**. Both pathfinders make a hazardous route less attractive while still letting the animal pass when a pen offers only one way out.
- **Ruling in the way:** D61 sets a soft path cost for one day. Keep the soft cost because closing the only legal route would trap the herd.
- **Proposals:**

  - a. **Already in the plan** — D61 and F2.4 BL 4831 already apply a soft route cost inside 6 blocks of harm or a mate's death for 24,000 ticks. This is independent of the capacity choice in S48.b.

- **Cost and risk:** At 100 animals each extra destination can become a path request. Use the existing level/herd budgets, discard stale results and keep routes server-local. Block spam must not force immediate solves.

### S50. Begging for food

- **Rows:** 138, 312, 485, 490 (4 rows).
- **What it is:** A hungry animal can pick a holder and wait at a solicitation distance, scaled to body and appetite. Beg selects a known holder by craving, safety, proximity, enthusiasm and like with a 0.15–0.35 ceiling and a 0.35 × safety floor for a requested nonfood offer. Solicit approaches at pace 0.3 in a band to twice standoff, starting at max(4,0.8 × personal space,0.3 × sight × guardedness) and converging to 4 blocks with trust. (BegDrive.java:34,82 · SolicitHandoff.java:14 · Solicit.java:51 · Crowding.java:40)
- **In the paper today:** P6 · P13 · design D6.
- **What Nublar has for the same job:** Planned, F2.6, D286/D495 and P6/design D6: a calm, eligible hand meal earns 10 trust, a favourite 15 and a treat 20. The last hand-filler earns 2 for a feeder meal and hopper fills earn zero. There is no solicitation distance or begging approach.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A short pause and glance at held food could show that a calm hungry dinosaur is ready to feed before a keeper uses an item.
- **Ruling in the way:** none. Keep the feeding hand stationary unless a separate approach proves readable in a crowded pen.
- **Proposals:**

  - a. **Decision** — Should a hungry dinosaur solicit a hand meal beyond looking at the food? Today: P6/D286 reward actual feeding and P13 explains it. There is no separate begging approach. Options: Keep feeding stationary, or permit one idle animal to approach within its own personal-space boundary, at most once per 1,200 ticks. Recommendation: Keep the approach out of Beta because a large animal moving into a service aisle can look like an attack. The facing-only choice is S19.a. Package: F2.6.

- **Cost and risk:** Ten keepers at a fence could attract every one of 100 animals. At most one volunteer per offer keeps paths bounded; never pay trust on display or sync every keeper's held stack.

### S51. Fetching a gift

- **Rows:** 139, 322–323 (3 rows).
- **What it is:** A tame selects an object, collects it and travels back to present it to its owner. Bring activates for a Terror at bond 7 (600 points), bidding 0.30 for a visible gift or 0.55 when already carrying one. Bring approaches a visible gift at pace 0.8 and attempts pickup within body width + 1.5 blocks. A carrying animal tracks its owner, approaches at 0.8 pace and lays the gift down within width + 1.5 blocks. (BringDrive.java:12 · BringHandoff.java:6 · Bring.java:18 · Bring.java:21)
- **In the paper today:** §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A small dinosaur could retrieve dropped bait, but a general fetch command would compete with feeding queues and turn paddocks into item collectors.
- **Ruling in the way:** Paper §3.5 groups fetch with player rescue and perching. Keep fetch out on its own merits: park logistics should run through feeders and gates.
- **Proposals:**

  - a. **Not for Nublar** — A small scavenger could fetch bait, but carrying items across the feeder boundary enables an automated collection route that contributes little to park management.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### S52. Riding and bucking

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

### S53. Order compliance and urgent interruptions

- **Rows:** 141, 292–297, 299–302, 477 (12 rows).
- **What it is:** Stay and Follow are admitted according to demand and retained while a stronger activity interrupts, with gates for refusal, absence and stand-down. Stay or Follow bids 0.70 × listening and Free bids zero, retaining the order during interruption. The temperament ceiling starts at 0.15 + 0.15 × (1 − nerves) + 0.10 × sympathy, interpolates toward 1 with bond/1,000 and falls with estrangement against 0.5. A settled mind obeys when max(0.30, compliance) meets the demand, and an unsettled mind initially accepts. (CommandDrive.java:24 · ObeyHandoff.java:14 · Compliance.java:10 · Knowledge.java:1530 · Obedience.java:57,101 · Demand.java:9)
- **In the paper today:** P13 · P17 · design D6 · design D11 · §2 verdict “Does an order pass or fail against the animal's current compliance?” · §3.5 “Graded obedience”.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, D496 and BL 3211: follow, stay, defend and go there remain set across urgent needs. A staying animal can eat or drink, returns to its saved post and sleeps there. Graded admission has no plan counterpart: P13/design D6 exposes why a command is paused.
- **Verdict on merit:** **Nublar better**. A persistent order that yields to thirst or danger is predictable enough for a keeper to find a missing animal again.
- **Ruling in the way:** D496 reserves four deliberate orders. Keep the owner's instruction legible while higher-priority needs interrupt it.
- **Proposals:**

  - a. **Already in the plan** — D496 and F2.0 BL 3211 explicitly keep a command through food, water and other urgent activities. P13/design D6 explains a paused order. (Take now 141.)

- **Cost and risk:** At most one current order and post per tame, or 100 in a full herd. Sync on change, validate owner/range, and keep a free-roam switch distinct from a confirmed transfer or release.

### S54. Free roaming while keeping ownership

- **Rows:** 298 (1 row).
- **What it is:** Free releases an animal from its current command so that its ordinary drives can win again. Free has zero demand, clears the command bid and can remove the obligation to remain with the owner. (Demand.java:9 · CommandDrive.java:24)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.6, D496: four orders (follow, stay, defend, go there). P17/design D11 requires confirmation to release ownership. The plan has no free-roam order that preserves ownership.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A keeper should be able to return a tame to normal herd life without ordering it to follow or making it wild.
- **Ruling in the way:** D496 names four orders. Reopen the list for free roaming because a tame released from a post should be able to rejoin its herd while keeping its owner.
- **Proposals:**

  - a. **Decision** — Should an owner be able to clear a stay order and leave a tame roaming with its herd without relinquishing ownership? Today: D496 offers four orders and P17/D11 releases ownership after confirmation. Options: Use follow or transfer/release as today, or add a fifth free-roam order that preserves the owner. Recommendation: Add free roam on the order control, so a keeper can return an animal to normal herd life without making it wild. Package: F2.6. (Take now 298.)

- **Cost and risk:** Add one possible value to the existing server-checked command. Up to 100 saved orders already exist; only a change syncs. A free order must never transfer or clear ownership.

### S55. Exploration and wandering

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

### S56. Scavenging dropped food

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

### S57. A body blocking food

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

### S58. Preferred companions

- **Rows:** 145, 189–191, 193, 473, 499 (7 rows).
- **What it is:** An animal can build a company deficit, select a friend and escort that individual instead of merely following its group. Friend seeks a specific individual with like above 0.5, an intact tie and company debt, with a requested visible walk floor of 0.35 × (1 − dominance). The clamped company store gains 1/300 every solitary 20-tick refresh and loses 1/60 near a cared-for individual inside cohesion range, resetting on reload. An estimate’s social tie fades with age over 24,000 ticks and can vanish beyond 48 blocks from home on a Free order. (FriendDrive.java:30 · EscortHandoff.java:7 · Reservoirs.java:15,34 · FaunaTicker.java:29 · Ties.java:12 · CompanyTuning.java:9)
- **In the paper today:** §2 verdict “Does an animal know other animals as individuals, with a graded relation?” · §2 verdict “Social life. Does a ranked leader take the herd on journeys?”.
- **What Nublar has for the same job:** Built: DinoGroup records members and the leader, and HerdMoveControl follows the leader's journey. Planned, F2.5 (BL 5034–5085): a separated member returns to its spot at ×1.2 speed. There is no preferred non-family companion slot.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A visible preference for one companion would distinguish a herd from a crowd, but it should survive separation without comparing every pair.
- **Ruling in the way:** The paper's §2 individual-relations verdict declines an all-neighbour ledger pending a cost study. Reopen the bounded single-companion case because one juvenile's preferred partner costs one link.
- **Proposals:**

  - a. **Decision** — Should an animal have one preferred herd companion that it rests or walks beside? Today: F2.5 stores family, group and leader. The paper declined a general per-animal relationship ledger. Options: Keep group-only ties, or give each animal one same-group companion ID, cleared when it leaves the group. Recommendation: Trial one companion for juveniles only: 100 animals need at most 100 links and keepers can see a familiar pair without a quadratic relation table. Package: F2.5.

- **Cost and risk:** One UUID per member would mean at most 100 stored links for a 100-animal herd rather than 9,900 directed ties. Clear departed members and keep companion IDs out of tracking packets.

### S59. Chest memory and loafing

- **Rows:** 146, 314–316 (4 rows).
- **What it is:** A small animal remembers food-bearing chests and can settle on one even after satisfying its hunger. Heard player openings of qualifying chest tops save up to four locations with opener and time, refreshing duplicates, halving appeal per 1,200 ticks and expiring after 24,000. Feeding by a remembered opener removes that opener’s cached food-chest association. Loaf seeks the top, lands if overhead and sits within 0.25 horizontal blocks while watching the opener, abandoning an inaccessible chest after a near failed approach. (Chests.java:20,44,68,95 · ContainerOpened.java:6 · Chests.java:20 · Kindness.java:6 · Loaf.java:40,74 · LoafHandoff.java:10)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. An animal sleeping on its keeper's food chest would be charming for a small scavenger but gives park storage an incidental husbandry role.
- **Ruling in the way:** none. Keep chests for storage because attracting loungers makes the keeper's service area harder to use.
- **Proposals:**

  - a. **Not for Nublar** — Keep household chests for players. A small scavenger loafing on remembered storage would reward placing containers instead of furnishing a suitable habitat.

- **Cost and risk:** A broad search issued by 100 animals can repeat the same block probes 100 times. Reuse a short-lived result per site, budget retries and keep probes off the wire. Invalidate it when relevant blocks change.

### S60. Pack cohesion and rejoining

- **Rows:** 148, 192 (2 rows).
- **What it is:** Pack attraction brings a separated member back toward familiar group contacts. Pack combines company debt, sympathy, separation beyond cohesion and mean tie-weighted pack intensity, excluding a current play partner and broken ties. Rejoin approaches an estimated centroid of eligible packmates, excluding a play partner, while their confidence-weighted velocities supply a travel heading. (PackDrive.java:33 · RejoinHandoff.java:6 · Rejoin.java:20 · Packmates.java:10)
- **In the paper today:** §2 verdict “Social life. Does a ranked leader take the herd on journeys?”.
- **What Nublar has for the same job:** Built: DinoGroup records members and the leader, and HerdMoveControl follows the leader's journey. Planned, F2.5 (BL 5034–5085): a separated member returns to its spot at ×1.2 speed.
- **Verdict on merit:** **Nublar better**. A leader, assigned place and explicit regrouping produce coherent journeys and make a separated dinosaur findable.
- **Ruling in the way:** none. Keep the assigned regrouping spot because it prevents all stragglers from walking into the leader.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5075–5078 already returns a member outside the area to its own place at ×1.2 and closes slots on arrival.

- **Cost and risk:** One herd summary and at most 100 member reads per refresh avoid 9,900 directed checks. Ordinary movement needs no new packets. Expire stale participation when a member unloads.

### S61. Shoulder perching

- **Rows:** 149, 317–319 (4 rows).
- **What it is:** An invited small animal approaches, lands on a player's shoulder and travels as a passenger. An owner’s beckon toggles an invitation, expiring after 200 ticks unperched or clearing when the animal dismounts or declines. Perch approaches the owner, alights before mounting, gives up after 40 failed close attempts and releases the perch on stop. Dead for Hobgobbler, the nature installs Perch and Beckons but its body profile disables the shoulder action that the Terrible Terror enables. (Beckons.java:20 · Beckoned.java:5 · Perch.java:38,72 · PerchHandoff.java:8 · DragonNatures.java:24 · HobgobblerEntity.java:25)
- **In the paper today:** §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **No dinosaur use**. A hatchling or Compsognathus could fit a shoulder, but portable uncontained exhibit animals bypass the park's handling and enclosure loop.
- **Ruling in the way:** Paper §3.5 declines shoulder perching. Keep that exclusion because portable uncontained young would bypass a safe transfer route.
- **Proposals:**

  - a. **Not for Nublar** — A hatchling riding on a shoulder would let its owner bypass gates and transport it without making a safe route.

- **Cost and risk:** At most 100 animals can react to one keeper's input. Validate actor, range and cooldown on the server, persist only earned or ordered state and send feedback only to its intended recipient.

### S62. Stealing food from a hand

- **Rows:** 150, 320–321 (3 rows).
- **What it is:** A pilferer selects a keeper, snatches the held food and escapes before eating it. A Terror scores edible player-held food by worth × keenness × (1 − like), with threshold 0.60–0.15 by mean bravery and aggression and carry bid 0.70 × keenness. A pilferer sidles at 0.45 pace, then attempts the held item within twice (width + 1), lunging at full pace on a miss. With stolen loot the animal flees until at least 12 blocks from the victim, then stops and eats. (PilferDrive.java:31,50 · PilferHandoff.java:10 · Pilfer.java:54 · Gullet.java:6 · Pilfer.java:39)
- **In the paper today:** §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A small opportunist could snatch a held morsel, but taking inventory without a feed action makes routine park work unreliable.
- **Ruling in the way:** Paper §3.5 declines stealing from the hand. Keep it out because a keeper holding a ration still needs to be able to choose the animal that gets it.
- **Proposals:**

  - a. **Not for Nublar** — Do not give Compsognathus or another small scavenger automatic access to the selected hand slot. Losing food while opening a gate would feel like a control error.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### S63. Juvenile play and tag

- **Rows:** 151, 210, 212–215, 218, 437, 503, 520 (10 rows).
- **What it is:** A juvenile initiates play, takes turns chasing and ends its romp after a time or round limit. Play combines rested, fed, calm and accompanied fractions, with a threshold of 1.5–0.3 from appetite (65% sympathy and 35% energy) and special bids for requested or active play. A successful catch at combined body clearance + 3.75 blocks swaps chaser and chased and can apply a playful shove. A new chaser must separate by 3.75 times catch distance before another contact can count. Unused in the shipped hosts: romp status query (#437). (PlayDrive.java:37,61,89 · PlayHandoff.java:11 · Play.java:185,322 · Play.java:179,187)
- **In the paper today:** I7 · §2 verdict “Does the young animals' tag game say when roles swap and when the next catch counts?”.
- **What Nublar has for the same job:** Planned, F2.5, D107/I7: content young of the same species chase during idle time without damage, touch to swap roles and separate before repeating a catch.
- **Verdict on merit:** **Same**. Sharing roles and requiring separation make two juveniles look as though they are playing the same game.
- **Ruling in the way:** D107 limits social chase to content young of one species with no damage. Keep it so an enrichment interaction cannot start a lethal fight.
- **Proposals:**

  - a. **Already in the plan** — D107/I7 already require a harmless contact, role swap and separation before the next catch. (Take now 213–214.)

- **Cost and risk:** At 100 young there can be at most 50 disjoint tag pairs. Resolve each catch once and reveal only the visible chase or shove. Clear transient roles when either animal leaves.

### S64. Shared pair sessions and expiry

- **Rows:** 200–201 (2 rows).
- **What it is:** A shared pair record makes two participants agree on roles, contact, timeout and outcome. One canonical unordered pair holds a live session with kind, roles, joins, rounds and progress, permitting one shared outcome even if both animals initiate. Stale sessions expire after 12,000 ticks and settlement entries after 48,008, swept once per world tick, with a strike grace of max(20,longest strike + 8). (PairKey.java:5 · PairSession.java:40 · PairSession.java:69,88 · FaunaTicker.java:217)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.5, D107/I7: touch swaps juvenile roles and separation rearms contact. The plan gives no active-pair ownership or stale-session lifetime.
- **Verdict on merit:** **Theirs better**. One session can prevent double outcomes after simultaneous contacts and release a juvenile immediately when its partner unloads.
- **Ruling in the way:** D107 limits social chase to content young of one species with no damage. Keep it so an enrichment interaction cannot start a lethal fight.
- **Proposals:**

  - a. **Improve** — Keep one canonical active tag pair, settle a touch once per tick, and clear the pair when either partner unloads, dies or leaves play. Expire an abandoned record within 200 ticks. Package: F2.5. Cost at 100: At most 50 active disjoint pairs and 50 expiry comparisons per sweep for 100 animals. (Take now 200–201.)

- **Cost and risk:** Store one record per active pair, at most 50 disjoint pairs among 100 participants. Release it on separation or unload. A simultaneous touch must pay or switch roles only once.

### S65. Enrichment toys

- **Rows:** 216 (1 row).
- **What it is:** A young animal can bat an inanimate plaything as a substitute for a responding partner. A nonresponding plaything can be joined on its behalf and batted instead of swapping roles with a living peer. (Play.java:100,177 · PlayDrive.java:186)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A movable enrichment object could make juvenile play visible in a quiet exhibit without needing two youngsters of compatible age.
- **Ruling in the way:** D107 specifies harmless play between content young. Reopen the choice of partner only because an object could offer enrichment to a single juvenile.
- **Proposals:**

  - a. **Decision** — Should a juvenile be able to play with one movable enrichment object when no playmate is nearby? Today: D107 enables only harmless same-species social chase, with no toy or toy ownership. Options: Keep paired play only, or add one claimable ball per session for a calm idle juvenile with no care or trust payout. Recommendation: Trial the ball with one juvenile and one claim so a lone young animal has an observable enrichment activity. Package: F2.5.
  - b. **Needs art** — A pushable, dinosaur-scale paddock enrichment ball model and texture. The Art list has no entry or supplied asset for that object. Toy play waits for the asset and S65.a.

- **Cost and risk:** At most one claimed object per active animal. A single toy admits one claimant. The client draws the toy and normal movement. Save the object once and clear the session on unload to avoid duplication.

### S66. Hunting and choosing prey

- **Rows:** 152, 166, 176–178, 180, 436, 475 (8 rows).
- **What it is:** Hunger unlocks hunting, prey evidence picks a quarry, and failed or absent quarry can redirect the animal to patrol. The chassis begins hunting at food ≤60 and clears the flag only at 100 while the mind separately samples hunger as 1 − food/100 every 20 ticks. A target judged unreachable in the last 200 ticks retains only 25% of its ordinary attraction. Each hunter chooses its own target with no shared quarry or assigned flank slots. Unused in the shipped hosts: food-hunt status query (#436). (FaunaNeedsSystem.java:72 · FaunaBase.java:2479 · PreyDrive.java:91 · SurvivalTuning.java:17 · PreyDrive.java:79 · HuntHandoff.java:20)
- **In the paper today:** I2 · P7 · P10 · design D3 · design D4 · §2 verdict “Hunting. Do pack members coordinate?” · §2 verdict “Does a lone hunter's approach vary by individual?”.
- **What Nublar has for the same job:** Planned, F2.4/F2.5, D438/D520 and I2/design D3: clade and prey preferences govern eligibility, hurt prey gets ×1.5 once, and a valid quarry holds until another scores twice as high.
- **Verdict on merit:** **Nublar better**. The park needs both solitary pursuit and coordinated pack kills, with a clear end when quarry is unreachable.
- **Ruling in the way:** D53/D59/D60 with P7 keep species hunts and allow limited inherited approach variation. Keep their visible differences without making every prey choice an eight-style contest.
- **Proposals:**

  - a. **Already in the plan** — D389, F2.4 BL 4871–4876 and I2/D3 already skip failed quarry, use six reach candidates at most, and put a failed spot in the ring for 600 ticks. (Take now 177.)

- **Cost and risk:** F2.4 tests up to six candidates per eligibility scan; a 100-member pack uses one leader's selection. Budget paths, keep failed spots server-side and never treat a deferred path as evidence that a prey animal is unreachable.

### S67. Catching a falling keeper

- **Rows:** 153, 324–325, 404 (4 rows).
- **What it is:** A flying tame estimates its falling owner's future position, grabs them in flight and seeks a safe landing. A species with Rescue unlocked at bond 9 (800 points) immediately bids 1 when its owner is falling or it already holds its owner. Rescue estimates a moving owner up to 60 ticks ahead, keeps the intercept at least 3 blocks above ground, reaims after 2 blocks and can extend a pass 24 blocks beyond it. After catching the owner the animal stops surging, retries landing every 40 ticks, forces a 12-block descent after 300 ticks and sets the owner down on landing. Unused in the shipped hosts: dormant rescue log (#404). (RescueDrive.java:12 · RescueHandoff.java:5 · Rescue.java:28,109 · Halter.java:9 · Rescue.java:75)
- **In the paper today:** §3.5 “Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players”.
- **What Nublar has for the same job:** Planned after Beta, D487/L1: three rideable species and a species seat locator. Riding controls and combat behaviour have no approved implementation here.
- **Verdict on merit:** **No dinosaur use**. A Pteranodon would be the interception candidate, but reliable mid-air human capture requires a passenger-bearing rescue animal rather than a convincing exhibit flyer.
- **Ruling in the way:** D392/D484 hold flight until the clips exist and D487 puts rideable mounts after Beta. Keep those limits because an exhibit flyer need not carry a human.
- **Proposals:**

  - a. **Not for Nublar** — An exhibit Pteranodon should land and forage safely. Intercepting a falling keeper also needs a reliable human catch and dismount and would turn fall damage into an ownership perk.

- **Cost and risk:** A hundred flyers can each request a route. Budget searches, keep flight geometry server-local and replicate movement through normal tracking. Validate clearance before committing stamina or a passenger.

### S68. Sleep pressure and daily timing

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

### S69. Nutrition-dependent recovery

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

### S70. Turning a meal into health

- **Rows:** 465 (1 row).
- **What it is:** A direct meal divides its nutritional value between immediate healing and replenishing food. A wounded body may spend up to half an item’s nutrition on immediate healing at one HP per nutrition before the remainder restores food at five points per unit. (FaunaNeedsSystem.java:167 · Vitals.java:20)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0/F2.4, BL 3378–3382 and species reference, stats.health_regen_ticks_per_half_heart: contentment scales natural recovery ×1.25 or ×0.5 and species set the base interval.
- **Verdict on merit:** **Nublar better**. A meal can restore condition over time without making hand-feeding an instant combat heal that bypasses the wound clock.
- **Ruling in the way:** D485/P5 give active wounds their own effects and duration, while F2.4 controls natural recovery. Keep the clocks independent of food delivery so stocked meat cannot end the consequences of combat.
- **Proposals:**

  - a. **Not for Nublar** — Do not spend up to half of a food item's nutrition on instant hit points. A stack of meat should not let a keeper heal through repeated combat.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### S71. Meal-healing particles

- **Rows:** 466 (1 row).
- **What it is:** A direct healing meal signals the health gained by emitting heart particles. A healing meal emits one to eight heart particles, rounded up at one particle per two HP healed. (FaunaNeedsSystem.java:192)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0/F2.1, D149 and P5: the hover panel reports condition and an active wound raises the hurt icon's priority. No healing-meal particle display is specified.
- **Verdict on merit:** **Nublar better**. A heart burst during feeding looks like breeding at the very moment the keeper needs to distinguish recovery from courtship.
- **Ruling in the way:** none. Use the wound and needs indicators because heart particles already suggest a social or breeding interaction.
- **Proposals:**

  - a. **Not for Nublar** — Feeding should change the existing welfare and wound displays. Extra hearts at the mouth could be mistaken for breeding or trust gain.

- **Cost and risk:** For 100 visible animals client work follows visible poses or one-shot events. Reuse the server action state and send on transitions. Reject duplicate events on reload or replay.

### S72. Rank contests and surrender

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

### S73. Sparring with a keeper

- **Rows:** 158, 219–220, 283 (4 rows).
- **What it is:** A keeper and a consenting animal can run a sparring bout with special injury and replay rules. A visible player with a spar request within 16 blocks earns 0.35 × nearness or 0.35 throughout an active bout. Only a requesting player opens Spar, displaying at 6–8 blocks for up to 200 ticks or first blow, using actual fight logic and stopping after 240 idle or 1,200 combat ticks. The pair waits 600 ticks before another spar and a recognized session excludes ordinary retaliation and bystander blame. (SparDrive.java:26 · SparHandoff.java:8 · Spar.java:47 · Spar.java:100 · Knowledge.java:790,1026)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. Practising against a predator without injury could teach its reach, but immunity during a keeper spar would undermine danger in a working paddock.
- **Ruling in the way:** Paper §3.5 declines the taming request ladder, which can include a spar. Keep a separate injury-free spar out because ordinary player combat must stay recognisable.
- **Proposals:**

  - a. **Not for Nublar** — A human practice duel would blur the difference between a safe handling interaction and a genuinely dangerous predator strike.

- **Cost and risk:** Store one record per active pair, at most 50 disjoint pairs among 100 participants. Release it on separation or unload. A simultaneous touch must pay or switch roles only once.

### S74. Keeper tag

- **Rows:** 217, 282 (2 rows).
- **What it is:** An animal can respond playfully to a keeper teasing a chase and count a successful interaction toward courtship. Player tag opens with two retreats and 20-tick looks, runs from the player, records hand catches and ends after 240 idle ticks. The FOLLOW check is a game with an interacting player counting 2–4 catches by mean energy and nerves, worth base 0.25 familiarity on completion. (Play.java:254,279 · Courtship.java:728 · DragonChecks.java:9 · Knowledge.java:971)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Planned, F2.5, D107/I7: content young of the same species chase during idle time without damage, touch to swap roles and separate before repeating a catch. The keeper cannot join this animal-only tag game.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A keeper joining a juvenile chase would be a new way to interact, but running from a carnivore is already a threat and hunting signal.
- **Ruling in the way:** D107 limits social chase to content young of one species with no damage. Keep it so an enrichment interaction cannot start a lethal fight.
- **Proposals:**

  - a. **Not for Nublar** — Keep hands-on tag between juveniles. A keeper running past a predator should not have to infer whether a chase is play, warning or predation.

- **Cost and risk:** Store one record per active pair, at most 50 disjoint pairs among 100 participants. Release it on separation or unload. A simultaneous touch must pay or switch roles only once.

### S75. Route failure and recovery

- **Rows:** 159, 240, 242, 385, 453 (5 rows).
- **What it is:** Movement failures accumulate pressure and can trigger local recovery, a new travel mode or a different route. Each failed route adds 0.20 pressure, otherwise it retains 97% per think and drops to zero below 0.001, with 0.50 marking a corner. Unstick tries locomotion recovery, then a mode change, then marks failure and seeks an 8–24-block alternative, advancing after 40 ticks or new failure. Less than 2.5 blocks displacement over 80 ticks triggers up to two replans before failure, and a failed closed goal is suppressed for 40 ticks near that position. Unused in the shipped hosts: route failure counter query (#453). (FaunaMind.java:1413,1432 · SurvivalTuning.java:39 · Unstick.java:35 · UnstickHandoff.java:6 · RouteFollower.java:21 · MoveTuning.java:6)
- **In the paper today:** I1 · P9 · design D2 · §2 verdict “Is there a per-herd cap on new fallback paths each tick?”.
- **What Nublar has for the same job:** Built: ProgressMonitor detects a blocked follower and HerdMoveControl requests fallback, capped at two paths per herd per tick with a 60-tick member cooldown. Planned, F2.4, BL 4824: need walks use a level budget.
- **Verdict on merit:** **Nublar better**. Separating a blocked path from waiting behind a herd mate prevents needless panic and protects the path budget at bottlenecks.
- **Ruling in the way:** D523/I1/design D2 distinguish real escape failure from deferred or cancelled work. Keep this boundary so a busy tick cannot make a cornered adult kick.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5080–5084, 5123–5124 and 5183 cover local stuck recovery and capped fallback. I1/P9/design D2 count real failed escapes and require the test to expose the count. (Take now 159, 240, 242, 385, 453.)

- **Cost and risk:** At 100 animals each extra destination can become a path request. Use the existing level/herd budgets, discard stale results and keep routes server-local. Block spam must not force immediate solves.

### S76. Warning displays

- **Rows:** 162, 199, 488 (3 rows).
- **What it is:** A warning faces the individual causing it and persists until that stimulus clears or an urgent activity takes over. Warn anticipates the strongest fear, enmity or rivalry shadow at 60% of its action threshold, capped at 0.20 before distance and up to 75% relief from like. Warn faces a selected subject’s estimated position and holds a warning display until the warning shadow disappears or a stronger action wins. A diagnostic exposes fear and hostility warning inputs, their thresholds, the 0.2 cap, the 0.6 onset ratio and which side leads. (WarnDrive.java:39 · WarnHandoff.java:7 · Warn.java:26 · FaunaMind.java:968,980)
- **In the paper today:** P1b · P24 · P27 · design D1 · design D5.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, D165/D166 and P1b: each species has personal space, adjusted ×0.5–1.5 toward a keeper. A herd uses its area and has no defended land claim.
- **Verdict on merit:** **Nublar better**. A warning directed at the actual intruder gives a keeper time to back off, and the distance already reflects remembered treatment.
- **Ruling in the way:** none. Keep the current personal-space warning while the paper's standing-species display question remains open.
- **Proposals:**

  - a. **Already in the plan** — D165/D492, BL 5459 and P1b/D1 already make a warning face the noticed visitor at the adjusted personal-space distance. P27/design D1 already records the open standing-species question: until the lead decides otherwise, the animal only faces a remembered non-player attacker. (Take now 199.)

- **Cost and risk:** Per noticed intruder use the existing distance check; at 100 animals an incident can start up to 100 visible displays. Sync only the warning edge. The client must not select whom the animal threatens.

### S77. Hunger and movement costs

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

### S78. Carcass yield and satiation

- **Rows:** 167, 467 (2 rows).
- **What it is:** A kill and a meal delivered directly each supply nutrition, with separate rules for how much the eater retains. Killing believed EATS prey gives round(100 × prey maximum HP / the predator’s configured meal health) food before capping, with 10 HP as the fallback denominator. Supplying food directly by amount also adds half that amount in saturation, with food capped at 100 and saturation capped at the resulting food level. (FaunaWorldEvents.java:173 · FaunaBase.java:2473 · FaunaNeedsSystem.java:201)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.4/F2.5, D535 and BL 4875–4884: a qualifying small kill is swallowed whole, otherwise feeding uses the carcass. Feeding supplies hunger through its own rules.
- **Verdict on merit:** **Nublar better**. A carcass that can feed more than one carnivore serves a pack or a keeper better than awarding the killing animal the whole meal automatically.
- **Ruling in the way:** none. Keep a shared food pool for larger carcasses because the pack needs to eat after the kill.
- **Proposals:**

  - a. **Already in the plan** — D535 and BL 3636 already separate a swallowed small kill from a shared carcass with feeding spots.

- **Cost and risk:** As many as 100 diners can seek a carcass, but every body must hold its own feeding spot. Consume portions on the server once per bite; syncing the carcass state suffices.

### S79. Household relations and pecking order

- **Rows:** 194–196, 209, 427, 509 (6 rows).
- **What it is:** Both animals having any owner establishes a household, even across different owners or parks, and the mind uses this relationship in warming, rivalry and walking. Both animals having any owner qualifies them as household, even if the owners and parks differ. Eligible peaceful same-species contacts gain 0.025 like per 1,200 ticks toward the pack line, subject to a species cap on qualifying established kin. One household judgement lasts 168,000 ticks, and deliberate contest blows during an active or remembered bout suppress normal learned harm and betrayal. (Knowledge.java:1597 · WorldSense.java:437 · Knowledge.java:1476,1672 · species/nightfury.json:social.bonds · Knowledge.java:820,1750,1778)
- **In the paper today:** §2 verdict “Does an animal know other animals as individuals, with a graded relation?”.
- **What Nublar has for the same job:** Built: DinoGroup records members and the leader, and HerdMoveControl follows the leader's journey. Planned, F2.5 (BL 5034–5085): a separated member returns to its spot at ×1.2 speed. There is no shared-owner household relation.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. Treating any two owned animals as housemates would make dangerous species mixes seem safe, even when their keepers and paddocks differ.
- **Ruling in the way:** none. Ownership alone should never make an animal safe to house with an unfamiliar predator.
- **Proposals:**

  - a. **Not for Nublar** — Treating two animals as housemates merely because each has an owner makes cross-park familiarity unreliable. Keep ownership out of dominance and species hostility.

- **Cost and risk:** A dense herd has 9,900 directed animal pairs. Use only the current subject, group or bounded player rows where applicable. Keep live positions off disk and the wire. Relogging must not clear earned fear or duplicate credit.

### S80. Play directed at living prey

- **Rows:** 211 (1 row).
- **What it is:** An animal eligible for rough play can treat a living prey contact as its play target. Roughness from mean dominance and aggression can turn EATS into PLAYS_WITH if play desire exceeds hunger. (Bend.java:121 · PlayDrive.java:89)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.5, D107/I7: content young of the same species chase during idle time without damage, touch to swap roles and separate before repeating a catch.
- **Verdict on merit:** **Nublar better**. A harmless juvenile chase remains recognisable as play in a mixed exhibit, whereas practising on live prey can resemble an unsignalled hunt.
- **Ruling in the way:** D107 limits social chase to content young of one species with no damage. Keep it so an enrichment interaction cannot start a lethal fight.
- **Proposals:**

  - a. **Not for Nublar** — Keep predation as hunting and juvenile chasing harmless under D107. A rough-play substitution against real prey makes the resulting injury hard to interpret.

- **Cost and risk:** Store one record per active pair, at most 50 disjoint pairs among 100 participants. Release it on separation or unload. A simultaneous touch must pay or switch roles only once.

### S81. Home territory

- **Rows:** 221–223 (3 rows).
- **What it is:** A claim has a home centre and a distance gradient that changes the owner's behaviour near the edge. A territorial animal acquires a centre and a 16–64-block dominance-scaled live radius, while owned animals use their roost, home or current position. Home advantage falls linearly to zero at the claim edge and biases roaming toward fresh ground or back inside from the outskirts. Dead on the normal faculty path, dwelling within a claim could move the home centre 5% toward the animal, but the caller passes no active behaviour. (Territory.java:41,62,89 · Territory.java:46 · ExploreHandoff.java:13 · Territory.java:37,54,99)
- **In the paper today:** §3.5 “Home territory, exile, turf wars”.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, D165/D166 and P1b: each species has personal space, adjusted ×0.5–1.5 toward a keeper. A herd uses its area and has no defended land claim.
- **Verdict on merit:** **Nublar better**. Flexible herd areas let keepers rotate paddocks without a former home causing trespass fights.
- **Ruling in the way:** D165/D166 use personal and group space without a defended territory. Keep the rule because a keeper must be able to reconfigure the paddock.
- **Proposals:**

  - a. **Not for Nublar** — A saved home claim and trespass disputes would penalise a keeper moving an established herd into a better enclosure.

- **Cost and risk:** A claimed site per animal can make a moving herd test 100 overlapping home radii. The park already saves group information; no private territorial overlay is required. Rotation between pens must remain possible.

### S82. Exile after a contest

- **Rows:** 224–225 (2 rows).
- **What it is:** A rank contest can banish the loser from a claimed place until its exile expires. A non-household loser withdraws toward 48 blocks and avoids the estimated winner’s location using its own species territory radius for 168,000–72,000 ticks by bravery. Natural territorial radius drops to zero during exile and a territorial wild animal can re-establish a centre at its location when exile expires. (ContestHandoff.java:84 · Territory.java:143 · Territory.java:75,143)
- **In the paper today:** §3.5 “Home territory, exile, turf wars”.
- **What Nublar has for the same job:** Built: DinoGroup tracks rank leadership. Planned, F2.5, D486/D524: a no-damage challenge needs a 10% advantage, has a 1,200–2,400-tick cooldown, and a win/loss moves rank by 10% for one day.
- **Verdict on merit:** **Nublar better**. A rank loss can change who leads while leaving the loser inside the safe fence, especially in a park with only one viable habitat.
- **Ruling in the way:** D165/D166 use personal and group space without a defended territory. Keep the rule because a keeper must be able to reconfigure the paddock.
- **Proposals:**

  - a. **Not for Nublar** — Making a loser leave could force it outside a well-stocked paddock. The loss of rank already gives a visible outcome.

- **Cost and risk:** One herd summary and at most 100 member reads per refresh avoid 9,900 directed checks. Ordinary movement needs no new packets. Expire stale participation when a member unloads.

### S83. Finding and remembering a bed

- **Rows:** 231–234, 236, 238, 487 (7 rows).
- **What it is:** The sleeper probes for a roof, grades possible shelters and confirms it can settle before abandoning a blocked destination. Every 100 ticks a local roof check can register the present ground as a bed or flag a fully enclosed sample for confinement measurement. When needed at most once per 400 ticks, scan every 2-block grid point in a disk of min(nav range,sight/2) around pack, home or self, then test every max(1,floor(roofed/24))th roofed site. After 300 Rest evaluations an animal gives up reaching its bed or pack and can sleep locally, landing if needed and stashing its held loot on ordinary settlement. (Bedding.java:46 · Terrain.java:6 · Bedding.java:72,97,113 · Rest.java:53,77)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0/F2.4, BL 3430 and 4617, herd decision 28: sleep where the herd stops, leaving slots to spread out. Searching for shelter before sleep is explicitly excluded.
- **Verdict on merit:** **Theirs better**. A sheltered bed and a bounded search would make shade and resting space matter without keeping an exhausted animal awake forever.
- **Ruling in the way:** Herd decision 28 and F2.4 BL 4617 exclude shelter search. Reopen only a single bounded attempt because an optional barn should matter without costing a full night of rest.
- **Proposals:**

  - a. **Decision** — Should a sleepy dinosaur favour a reachable sheltered bed before sleeping where it stands? Today: Herd decision 28/F2.4 explicitly makes animals sleep where they stop, with a posting exception for stay. Options: Keep local sleep, or try one nearby shelter site for up to 300 ticks, then settle locally if still safe. Recommendation: Try one site for an unposted adult. The deadline protects welfare when its preferred shelter is blocked. Package: F2.4/F2.5. (Take now 238.)

- **Cost and risk:** A single candidate for 100 sleepy adults still means up to 100 budgeted searches in a window. Keep a failed bed transient; no site packets. A blocked barn or repeated door toggles must not prevent sleep.

### S84. Roost as a home

- **Rows:** 235 (1 row).
- **What it is:** A claimed roost takes priority when a tired animal chooses its sleeping destination. A claimed roost supplies the bed and territory anchor and removing it clears that bed, independently of breeding and eggs. (Bedding.java:35,59 · Halter.java:9)
- **In the paper today:** §3.5 “Wild adult spawning, roosts as homes, whistle storage” · §2 verdict “Nesting. Do animals build nests and lay eggs?”.
- **What Nublar has for the same job:** Planned, F2.4/F2.5, D272 and BL 5069–5075: animals sleep in species windows, with a scaled gap by a resting neighbour. No scored roof-and-bedding search is specified.
- **Verdict on merit:** **Nublar better**. Ground nests and ordinary sleeping sites serve breeding and rest separately, so a single claimable structure need not own both jobs.
- **Ruling in the way:** none. Keep sleep sites separate from a nest's breeding and guarding state.
- **Proposals:**

  - a. **Not for Nublar** — Do not give a bed block exclusive ownership of a dinosaur. The keeper already provides enclosure space and separate breeding nests.

- **Cost and risk:** A broad search issued by 100 animals can repeat the same block probes 100 times. Reuse a short-lived result per site, budget retries and keep probes off the wire. Invalidate it when relevant blocks change.

### S85. Resting near the herd

- **Rows:** 237 (1 row).
- **What it is:** Sleeping animals arrange themselves near familiar packmates instead of all choosing the same point. Without a bed an animal moves within 1.25–2.75 × max(1,width) of its pack centre by guardedness. (Crowding.java:13 · RestHandoff.java:35)
- **In the paper today:** §3.5 “A second sleep-spacing rule”.
- **What Nublar has for the same job:** Planned, F2.5, BL 5069–5075: keep half a block beyond body width by a resting animal. A member also uses its leader's daily sleep offset in F2.0.
- **Verdict on merit:** **Nublar better**. Scaling the resting gap to visible body size prevents big herd members sleeping inside each other without a separate huddle radius.
- **Ruling in the way:** none. Keep one body-scaled resting gap so it also works for mixed ages.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5069–5075 and §3.5 “A second sleep-spacing rule” already give resting neighbours a 0.5-block gap beyond their scaled width.

- **Cost and risk:** One herd summary and at most 100 member reads per refresh avoid 9,900 directed checks. Ordinary movement needs no new packets. Expire stale participation when a member unloads.

### S86. Cornered fight or flight

- **Rows:** 241 (1 row).
- **What it is:** Accumulated evidence that escape is blocked can lower the point at which an animal turns to fight. Each think turns 5% of live fear of a nonowner into anger and lowers the fight line from 0.50 to 0.40. (Knowledge.java:399 · Bend.java:11)
- **In the paper today:** P9 · I1 · design D2.
- **What Nublar has for the same job:** Planned, F2.6, D523/I1 and P9/design D2: count genuine failed flee paths. Only an adult Gallimimus may strike after three consecutive failures, subject to target switches and owner protection.
- **Verdict on merit:** **Nublar better**. A reproducible path-failure count is easier to tune around a real enclosure than a hidden change to a courage score.
- **Ruling in the way:** D13/D485/D488/D523 and P9 constrain standing, protecting young and retaliating when cornered. Keep those exceptions because young, parents and owners need different outcomes.
- **Proposals:**

  - a. **Already in the plan** — I1/P9/design D2 defines the actual failed-path counter and three-failure adult Gallimimus exception. It retains D523's separate retreat test.

- **Cost and risk:** O(1) per terminal escape. Design D2 permits a cornered probe once per 60 ticks via the shared path budget. Count no delayed requests and never turn an owner into a target.

### S87. Measuring an enclosure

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

### S88. Finding space to escape inside a pen

- **Rows:** 247 (1 row).
- **What it is:** A trapped animal can use the measured cells to select a place farther from the threat inside the same enclosure. Inside a trapped pocket the flee target maximizes distance from the threat plus distance from the animal among measured reachable cells. (Pocket.java:148 · Verbs.java:119)
- **In the paper today:** design D2.
- **What Nublar has for the same job:** Planned, F2.5, D40 (BL 5150–5153): a bounded 6,000-block fill confines a fenced herd's journeys to reachable land. P9/I1/design D2 use failed flee attempts for cornering. No flee destination picker reads that cached journey area today.
- **Verdict on merit:** **Theirs better**. One reachable cell can let an animal retreat inside a closed pen without making a second flood fill part of the cornered-fight rule.
- **Ruling in the way:** Design D2 excludes a fresh pocket flood fill for cornering, and P9 counts genuine failed escapes. Keep both: the proposal reads an existing herd area and never invents a failed attempt.
- **Proposals:**

  - a. **Decision** — Should a fleeing animal try a safer reachable cell inside a closed pen before it counts an escape failure? Today: P9/D2 counts actual attempts and D40 measures reachable herd area for journeys. Options: Keep the present candidate choice, or consider one cell from the existing area that increases threat distance, on the same attempt and budget. Recommendation: Try one cached candidate, retaining every D2 success and failure test, so an animal can retreat along the fence without an artificial extra failure. Package: F2.5/F2.6.

- **Cost and risk:** At 100 animals each extra destination can become a path request. Use the existing level/herd budgets, discard stale results and keep routes server-local. Block spam must not force immediate solves.

### S89. Confinement distress, blame and release

- **Rows:** 249–251, 286 (4 rows).
- **What it is:** Confinement can create fear of nearby people, suppress taming and reward the person who releases the animal. Trapped danger builds near the pen centre at about 0.000417 per tick times unspent energy, remaining appetite complement and unbonded share and adds a threat point. A trapped animal can lose up to 0.0000833 like per tick for each visible stranger, moderated by goodwill and owner bond, and wild animals can tell a player they are trapped. A trapped unowned animal blocks normal courtship payment, with a separate reward possible for freeing it. (FaunaMind.java:1444 · ThreatDrive.java:126 · Knowledge.java:1227 · KnowTuning.java:13 · Knowledge.java:253 · Courtship.java:593)
- **In the paper today:** §3.5 “Confinement fear and breaking out of a pen”.
- **What Nublar has for the same job:** Planned, F3.1, D536/F29: only older eligible species can break a qualifying unpowered fence. The raptor and Dilophosaurus break Low Security only, Gallimimus breaks none and no animal breaks live wire.
- **Verdict on merit:** **Nublar better**. A secure healthy exhibit should not blame every passing keeper for its walls, especially when releasing an animal could farm trust.
- **Ruling in the way:** D536 restricts breakage by fence power, security, age and species. Keep those physical constraints so installing a better fence matters.
- **Proposals:**

  - a. **Not for Nublar** — Do not blame passers-by for enclosure walls or pay trust for opening them. Both reward freeing a dangerous animal from a correctly operated paddock.

- **Cost and risk:** Counting passers-by for 100 penned animals would add repeated keeper checks and blame state to save. Omit the mechanic and its release-credit exploit; the existing stress band uses ordinary sync.

### S90. Breaking a paddock boundary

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

### S91. Taming stages and ownership completion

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

### S92. Choosing and expiring species requests

- **Rows:** 257–260, 421, 501, 504 (7 rows).
- **What it is:** The species request catalogue chooses a permitted request from current wants and the player's current rung, then retires stale requests. The ordered species list supplies available checks, delivery modes, hand requirements and matching conditions, and hunger, loneliness, contentment and other wants select among eligible entries. The highest max(desire,0.3) × receptivity weight × 0.35^(recent acts plus missed asks) wins, with list order breaking ties and begging or heed capable of taking precedence. A selected request can time out after 1,200 ticks for a meal, supplied prey, gift or heed, unless the same check is still actively solicited. Unused in the shipped hosts: ritual defence eligibility (#504). (Checks.java:12 · Check.java:6 · Courtship.java:269,404 · ActMemory.java:7 · Courtship.java:277,324 · mind.json:taming.ask_patience_ticks)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels” · §2 verdict “Taming. Does winning trust go through stages with species requests?”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D287/D495: care builds trust to a species-scaled base of 100. Calm presence inside 16 blocks earns 1/minute, with hunger, stress and feeding gates.
- **Verdict on merit:** **Nublar better**. The keeper's next useful act already follows diet and stress; an eleven-request catalogue adds a training curriculum to each exhibit.
- **Ruling in the way:** Paper §3.5 declines the request ladder, bucking minigame and bond levels. Keep basic trust attainable through ordinary care.
- **Proposals:**

  - a. **Not for Nublar** — An election over eleven request types, with posture gates and a 1,200-tick timeout, would compete with meeting the animal's actual care needs.

- **Cost and risk:** Eleven request candidates per choosing subject can mean 1,100 eligibility checks for 100 animals, plus saved per-keeper progress. The simple care rule requires no request packets and no rerollable reward.

### S93. Telling a keeper what an animal wants

- **Rows:** 261, 515, 518 (3 rows).
- **What it is:** A keeper gets a cue when a request first becomes relevant and can inspect the current request and its outcome. The mind announces an untold request when its courter is present and publishes species ritual progress and outcomes for the book or display. A request created out of range can remain untold and its first later present evaluation sends the cue once, independently of choosing a new request. A wild animal sends a per-player hand gesture cue within 32 blocks and withdraws it from players who leave its eligible set. (Courtship.java:294,317 · DragonBase.java:95 · Courtship.java:289,294,317 · PettingComponent.java:124,140)
- **In the paper today:** P13 · design D6 · §2 verdict “Readable behaviour. Can a player see what a wild animal wants, or why to wait?”.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, P13/design D6: one plain reason with no number accompanies the breeding line, including the cause of a paused order or blocked taming gain.
- **Verdict on merit:** **Nublar better**. One readable reason tells a keeper what to change without filling the screen with hidden ritual requirements.
- **Ruling in the way:** D149 as amended by P13 allows one reason beside the breeding line. Keep that limit so hovering over a herd remains readable.
- **Proposals:**

  - a. **Already in the plan** — P13/design D6 already allocates one nonnumeric cause beside the breeding line and delivers it to the relevant viewer. (Take now 261.)

- **Cost and risk:** One reason for the relevant viewer on a state change. Do not broadcast 100 animals' private trust rows. Verify subject, range and expiry before displaying it.

### S94. Credit for repeated care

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

### S95. Respecting a warning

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

### S96. Hand feeding and favourite foods

- **Rows:** 271–272 (2 rows).
- **What it is:** A valid hand meal credits the person who delivered it, with a larger award for the right food. A direct meal credits its player at delivery share 1 and base 0.05, with appetite proportional to craving × (0.1 + 0.9 × hunger). For eligible courting meals the favourite multiplies food units by 1.5 and a special treat by 2. (Delivery.java:3 · Kindness.java:6 · DragonBase.java:348 · Knowledge.java:872)
- **In the paper today:** P6 · design D6 · §2 verdict “Taming. Does winning trust go through stages with species requests?”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D495 and P6/design D6: a calm, eligible hand meal earns 10 trust, a favourite 15 and a treat 20. The last hand-filler earns 2 for a feeder meal and hopper fills earn zero.
- **Verdict on merit:** **Same**. An eligible meal and a species favourite reward attentive feeding in ways the player can repeat intentionally.
- **Ruling in the way:** none. Keep the higher favourite-food rewards because species knowledge is useful during routine care.
- **Proposals:**

  - a. **Already in the plan** — D286 and P6/design D6 already pay 10/15/20 on eligible hand feeding, preserve the hunger and time gates, and credit the player who fed the animal. (Take now 271–272.)

- **Cost and risk:** Server accepts at most one eligible hand-feed per 2,400 ticks per animal, hence up to 100 paid hand-feeds per cooldown interval across 100 animals. Persist trust, debit the food once and tell only its provider.

### S97. Recognizing a food or prey provider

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

### S98. Giving a trinket

- **Rows:** 275 (1 row).
- **What it is:** A proffered nonfood object can satisfy a species request and pay the giver in social credit. An eligible species can accept a gift at share 1 and base 0.16, weighted by mean energy and sympathy, with no new gift request when laden. (Knowledge.java:864 · Courtship.java:451,621)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Nothing in the five plan inputs specifies this behaviour.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A species-specific shiny gift might suit a small collector, but turning valuables into trust would detach taming from animal care.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Not for Nublar** — Trinkets would let a wealthy keeper buy affection without learning diet or managing stress.

- **Cost and risk:** Use nearby-item or feeder candidates already gathered, with up to 100 contenders. Claim and consume once on the server, release failed claims and send normal item/count changes only.

### S99. Quiet time, rest and walks with a keeper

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

### S100. First physical contact

- **Rows:** 280 (1 row).
- **What it is:** A held-out hand can satisfy a species' first-contact test and count toward befriending an unfamiliar animal. A held-out hand must satisfy species item, posture and duration constraints before marking first touch, with a click unable to skip a required hold. (Touch.java:6 · Courtship.java:517)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D287/D495: care builds trust to a species-scaled base of 100. Calm presence inside 16 blocks earns 1/minute, with hunger, stress and feeding gates. There is no physical first-touch gate.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. An observable head or body contact could help a keeper judge approach distance, but reaching the hitbox must never substitute for safe handling.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Not for Nublar** — A mandatory first touch adds a taming gate and rewards reaching into a dangerous enclosure, while crouch and feeding already signal a safe approach.

- **Cost and risk:** Validate reach against the selected animal and keeper; no 100-animal scan. A persistent first-touch ritual would require per-keeper state and reject click spam. The existing food interaction needs neither extra packet nor gesture timer.

### S101. Petting familiar animals

- **Rows:** 281, 519 (2 rows).
- **What it is:** A familiar animal accepts or rejects touch according to contact reach and its present attitude. A tolerated stroke mainly earns familiarity at base 0.2, while hated grooming or an unwanted stroke can add one-third pressure and show a rebuff. A petting hold can continue when the player’s eye is within six blocks of the main body or any multipart hit box, provided the hand and player state remain eligible. (Courtship.java:529 · Knowledge.java:947 · PettingComponent.java:150,168)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D287/D495: care builds trust to a species-scaled base of 100. Calm presence inside 16 blocks earns 1/minute, with hunger, stress and feeding gates. There is no accepted-touch or rebuff interaction.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A familiar animal accepting a touch is a readable reward, provided reaching through the fence cannot become an unlimited source of trust.
- **Ruling in the way:** D286/D495 reserve trust gains for care and D287 handles safe approach. Keep both: an acknowledgment can be visible without changing trust.
- **Proposals:**

  - a. **Decision** — Should a familiar dinosaur accept a keeper's touch without awarding additional trust? Today: D286/D495 award trust for specified care acts only. There is no separate non-paying touch acknowledgment. Options: Keep care as today, or let an already calm familiar animal acknowledge one reachable touch per 1,200 ticks, with no trust payment. Recommendation: Limit this to an optional calm acknowledgment using its existing look so contact is a reward without becoming a grind. Package: F2.6.

- **Cost and risk:** At most 100 animals can react to one keeper's input. Validate actor, range and cooldown on the server, persist only earned or ordered state and send feedback only to its intended recipient.

### S102. Recognizing help in a fight or hunt

- **Rows:** 179, 284–285 (3 rows).
- **What it is:** A keeper who protects an animal or helps run down its quarry can receive credit for participating in the encounter. A player hitting a known enemy can earn a DEFEND act at base 0.15 × severity, weighted by low bravery, even though DEFEND is absent from the elective ask filters. A witnessed player blow on the animal’s actual quarry can pay base 0.15 hunt-together credit, weighted by aggression. A visible HUNT_TOGETHER requester within 16 blocks raises a prey bid to at least 0.35 × need when quarry is available. (Knowledge.java:1001 · Courtship.java:378,613 · Knowledge.java:469 · Courtship.java:620 · PreyDrive.java:35 · DragonChecks.java:15)
- **In the paper today:** §3.5 “Trust credit for a player seen defending a mate” · P2 · design D1.
- **What Nublar has for the same job:** Planned, F2.5/F2.6, P2/P27/design D1: a group member that can see harm to a mate records the attacker, at roughly a quarter of direct fear and twice that for young.
- **Verdict on merit:** **Nublar better**. Preserving a record of who attacked the herd is valuable, while granting trust for a staged rescue would reward putting a tame in danger.
- **Ruling in the way:** D286/D495 specify which acts earn trust. Keep that short list so the fossil-to-paddock loop stays central.
- **Proposals:**

  - a. **Not for Nublar** — Keep the §3.5 deferral of trust for defending a mate. A keeper could repeatedly bring a captive prey or hostile mob to the fence to stage a rescue.

- **Cost and risk:** Work follows delivered events, up to 100 recipients for one event in a crowded pen. Reuse the candidate set, keep transient evidence server-side and coalesce repeated inputs from one source.

### S103. Bond levels and unlocks

- **Rows:** 288–289 (2 rows).
- **What it is:** After ownership, further care builds a bond whose successive levels unlock additional interactions. For a tolerated known player with positive like, a qualifying keeper act adds up to 105 × payment × prior familiarity to bond, capped at 1,000. The level is min(10,1 + floor(bond/100)), so level 6 starts at 500, level 7 at 600, level 9 at 800 and level 10 at 900. (Knowledge.java:324,342 · SocialBook.java:398 · SocialBookTuning.java:58 · MindContext.java:151)
- **In the paper today:** §3.5 “Request ladder, bucking minigame, bond levels” · §2 verdict “Taming. Does winning trust go through stages with species requests?”.
- **What Nublar has for the same job:** Planned, F2.6, D286/D287/D495: care builds trust to a species-scaled base of 100. Calm presence inside 16 blocks earns 1/minute, with hunger, stress and feeding gates.
- **Verdict on merit:** **Nublar better**. One attainable ownership threshold gives the keeper a complete tame without another ten levels of repetitive care.
- **Ruling in the way:** Paper §3.5 declines the request ladder, bucking minigame and bond levels. Keep basic trust attainable through ordinary care.
- **Proposals:**

  - a. **Not for Nublar** — Additional unlocks at ten bond levels would convert routine feeding into a grind for commands the park needs as soon as it has a tame.

- **Cost and risk:** A 1,000-point bond plus ten unlock bands per owned animal would add saved state for up to 100 tames. Current trust already persists; no extra level packets or repeatable unlock rewards are needed.

### S104. Stay, follow and movement orders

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

### S105. Directing a tame in combat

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

### S106. Rider-selected target lock

- **Rows:** 311 (1 row).
- **What it is:** A rider can explicitly select and release a target independently of the mount's automatic reactions. At bond level 6 the controlling rider can explicitly lock a living target other than self or mount within 96 blocks, issue an attack urge, or clear the lock. (LockComponent.java:105,120 · mind.json:social.lock_level (6))
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned after Beta, D487/L1: three rideable species and a species seat locator. Riding controls and combat behaviour have no approved implementation here.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A rider choosing one marked quarry could give late-game mounts precise control in a crowded mixed paddock.
- **Ruling in the way:** D487 puts three rideable mounts after Beta. Keep it so a transport feature does not become a prerequisite for exhibit care.
- **Proposals:**

  - a. **Later** — D487 riding: retain one explicit rider-selected target until invalid or dismounted, with server owner and range checks. Compare against the standard defend order when the three mounts are designed.

- **Cost and risk:** One target per active rider, at most 100 locks for 100 animals. Resolve living target, owner, distance and dismount on the server; a client cannot retain an out-of-range lock.

### S107. Mounted automatic defence

- **Rows:** 516 (1 row).
- **What it is:** A mounted animal may defend its rider without the rider explicitly locking a target. At bond level 6 a ridden tame independently selects the nearest live enemy in strike range after subtracting half the target’s width, excludes the rider and strikes when ready. (LockComponent.java:135,145 · mind.json:social.guard_level (6))
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned after Beta, D487/L1: three rideable species and a species seat locator. Riding controls and combat behaviour have no approved implementation here.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. A dinosaur ridden through a crowded gate should stay under the rider's control instead of choosing a stranger to attack automatically.
- **Ruling in the way:** D487 puts three rideable mounts after Beta. Keep it so a transport feature does not become a prerequisite for exhibit care.
- **Proposals:**

  - a. **Not for Nublar** — A mounted tame should not acquire victims on its own. Leave combat to a future deliberate rider action or the existing defend command when unmounted.

- **Cost and risk:** A mounted guard would check nearby candidates on the server for each ridden animal and retain only the chosen enemy. No independent persistent target or auto-attack sync is needed if the rider must choose.

### S108. Weapon selection and attack commitment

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

### S109. Breaking off a fight

- **Rows:** 335–337, 478, 494 (5 rows).
- **What it is:** Frustration, failure to close or the opponent pursuing can make a combatant disengage or turn again. Outside food hunts, unanswered hits add 0.02 frustration per think, own hits relieve 0.4 and quiet removes 0.005, prompting withdrawal at the patience line and recovery at 55% of it. A combatant hit after it begins backing away turns and commits to the attacker. An engagement compares distance every 30 evaluations and detects failure to gain roughly 0.75 blocks to distinguish an outrunning target. (Engage.java:313,360 · EngageTuning.java:3 · Engage.java:326 · Engage.java:295)
- **In the paper today:** P9 · P21 · design D2 · design D5.
- **What Nublar has for the same job:** Planned, F2.6, D13/D485/D488/D523: species response, young and family protection, owner/target switches and the retreat recheck every 20 ticks constrain retaliation.
- **Verdict on merit:** **Nublar better**. Species retreat, the low-health exception and a measured no-progress timeout are easier to reproduce than frustration accumulating toward an opaque break-off.
- **Ruling in the way:** D13/D485/D488/D523 and P9 constrain standing, protecting young and retaliating when cornered. Keep those exceptions because young, parents and owners need different outcomes.
- **Proposals:**

  - a. **Already in the plan** — D13/D523/P21 keep the retreat ratio and its exceptions. D389 ends a hunt after 200 ticks without progress, and D529 handles post-strike movement.

- **Cost and risk:** D389 needs a best gap, health and elapsed-time check per active hunter. D523 rechecks retreat every 20 ticks (about five per tick for 100 evenly phased fighters). No extra client model or writable combat state.

### S110. Movement-style selection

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

### S111. Closing to body-sized striking distance

- **Rows:** 345, 505 (2 rows).
- **What it is:** A closing animal steers toward a ring around its opponent, allowing space for both bodies and the attack. Close leads a moving target by min(20 ticks,3 × gap in blocks), dwelling in contact below grip 0.5 or passing through beyond the band above it. A maneuver adds clearance for both bodies and sets the outer working radius to at least the inner bound plus the mover’s width. (CloseManeuver.java:48,96 · MoveStyles.java:240 · MoveStyles.java:211,251 · Subject.java:6)
- **In the paper today:** P7 · design D4 · §2 verdict “Movement. Does a walking animal check that its body fits the next space?”.
- **What Nublar has for the same job:** Planned, F2.0/F2.6, BL 3400, D529: size sets reach and fit width, and the post-strike arc uses reach plus 2 blocks. No general outer approach ring one mover-width wide is specified.
- **Verdict on merit:** **Same**. Using both bodies' size prevents a hatchling or a large adult trying to occupy its target's centre.
- **Ruling in the way:** none. Clearance and strike reach should remain separate so large bodies can approach without gaining a longer attack.
- **Proposals:**

  - a. **Improve** — For closing, derive the inner ring from the existing reach between the two scaled bodies and keep the outer approach boundary at least one mover width beyond it, without extending hit reach. Package: F2.5/F2.6. Cost at 100: Two widths and one boundary calculation per target change, at most 100 active hunters. (Take now 505.)

- **Cost and risk:** At most 100 current-target ring calculations on a simultaneous target change. Use the existing size and movement sync; keep hit validation separate so a wider ring never grants longer attack reach.

### S112. Ground circling

- **Rows:** 346 (1 row).
- **What it is:** A fighter can arc sideways around its opponent while retaining striking distance. Arc advances 45–75° on one side and corrects radius fully inside the minimum or by 35% outside, aborting on excessive closure, opening or separation. (ArcManeuver.java:49,76 · ManeuverTuning.java:78)
- **In the paper today:** P7 · design D4.
- **What Nublar has for the same job:** Built: HerdMoveControl steers with a 10-degree-per-tick turn limit. Planned, F2.5/F2.6, D525/D529: combat braking and a 30–90° recovery arc at reach plus 2 blocks.
- **Verdict on merit:** **Same**. A defined recovery arc lets a predator reposition after a strike while giving the keeper a consistent side to evade.
- **Ruling in the way:** none. Keep a fixed recovery side during the encounter so the predator's next motion can be anticipated.
- **Proposals:**

  - a. **Already in the plan** — D529 and BL 5689 already give a predator a 30–90° recovery arc, fixed side through the encounter, at strike reach plus 2 blocks.

- **Cost and risk:** One side and arc target per fighter, at most 100 current arcs. Reuse the existing walk motion and server path budget, keep the choice through the fight and clear it when the encounter ends.

### S113. Rear flanking

- **Rows:** 347 (1 row).
- **What it is:** A flanking approach aims for the opponent's rear and can switch side as the approach develops. Flank samples four legal rearward points over a 60° fan, steps up to 45°, seeks facing dot below −0.15 and reaims if prey turns over 35°. (FlankManeuver.java:34,59 · Ground.java:12)
- **In the paper today:** P7 · design D4.
- **What Nublar has for the same job:** Planned, F2.5, D53/D59/D60 and P7/design D4: lone sprint distance ranges from 6 to 14 blocks with genes, a careful hunter can approach from behind, and pack roles remain set by the leader.
- **Verdict on merit:** **Same**. A careful hunter approaching from behind already gives a lone predator a legible advantage when its quarry looks away.
- **Ruling in the way:** D53/D59/D60 with P7 keep species hunts and allow limited inherited approach variation. Keep their visible differences without making every prey choice an eight-style contest.
- **Proposals:**

  - a. **Already in the plan** — P7/design D4 already permits a careful lone hunter to choose the rear approach, while coordinated packs retain the leader's reserved places.

- **Cost and risk:** At 100 animals each extra destination can become a path request. Use the existing level/herd budgets, discard stale results and keep routes server-local. Block spam must not force immediate solves.

### S114. Retreat footwork

- **Rows:** 348, 441–442, 497 (4 rows).
- **What it is:** Withdrawal chooses separation and possible hops and gives a fleeing animal a defensive posture. Withdraw samples four bearings over 30° for hops of 10–22 blocks by nerves, seeking 1.5 blocks of slack for ten updates, with fear adding up to 24 blocks of combat separation. Dead in the shipped hosts, an accessor exposes the separation requested by a withdrawal. The flee selector permits withdraw or cover and raises its concealment preference from 0.4 to 0.9 as health falls, although the normal Flee behaviour sends a direct escape destination. Unused in the shipped hosts: withdraw hop query (#442). (WithdrawManeuver.java:53,80 · MoveStyles.java:216 · WithdrawManeuver.java:34 · Posture.java:31 · MoveStyles.java:48)
- **In the paper today:** P9 · P21 · design D2 · design D5.
- **What Nublar has for the same job:** Planned, F2.6, D13/D485/D488/D523: species response, young and family protection, owner/target switches and the retreat recheck every 20 ticks constrain retaliation.
- **Verdict on merit:** **Nublar better**. A species-appropriate retreat is easier for a keeper to anticipate than a jump on every withdrawal from striking range.
- **Ruling in the way:** D13/D485/D488/D523 and P9 constrain standing, protecting young and retaliating when cornered. Keep those exceptions because young, parents and owners need different outcomes.
- **Proposals:**

  - a. **Already in the plan** — D13/D523 and P21 govern withdrawal. F2.5 D525 sets species braking rather than giving every animal a retreat hop.

- **Cost and risk:** Check D523 retreat at 20-tick intervals, about five evaluations/tick when 100 combatants are evenly phased. Reuse movement sync; discard the old withdrawal target on unload so it cannot drive a stale hop.

### S115. Hiding, creeping and holding position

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

### S116. Air combat footwork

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

### S117. Choosing ground travel or flight

- **Rows:** 357–358, 440 (3 rows).
- **What it is:** The mind selects ground or air from activity, quarry height, relative speed and how costly a mode switch would be. Ground-oriented activities prefer ground, while quarry flying over 4 blocks above terrain, standing over 16 blocks higher or outrunning ground speed by 1.3× beyond 20 blocks can favour flight. Ground or air preference biases air cost ×2 or ×0.5 and normally holds for two mode-change durations, with willingness from mean bravery and energy over air cost at threshold 0.5. Unused in the shipped hosts: medium bias query (#440). (Medium.java:97 · MediumTuning.java:3 · Medium.java:67,163 · MoveMode.java:3)
- **In the paper today:** L2 · §2 verdict “Do any species fly?”.
- **What Nublar has for the same job:** Planned, R02e, D392/D484 and L2: Pteranodon flight design waits for species clips. Terrain-relative cruising, glide and flare are recorded as references only.
- **Verdict on merit:** **Theirs better**. Separate enter and leave conditions stop a bank or a low perch repeatedly switching gait and consuming movement energy.
- **Ruling in the way:** D392/D484 defer Pteranodon flight design until its clips exist. Keep the gate because size, takeoff and touchdown determine which routes really fit.
- **Proposals:**

  - a. **Later** — R02e Pteranodon flight: use separate entry and exit gates when comparing walking with takeoff. Keep the 4-block airborne-quarry and 1.3× speed references for later evaluation.

- **Cost and risk:** A hundred flyers can each request a route. Budget searches, keep flight geometry server-local and replicate movement through normal tracking. Validate clearance before committing stamina or a passenger.

### S118. Water entry and exit thresholds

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

### S119. Local steering and directional danger

- **Rows:** 360–361, 363, 368 (4 rows).
- **What it is:** A horizontal steering ring balances desired travel against danger sectors and nearby bodies before smoothing the direction. Each active tick 16 horizontal slots gather strongest overlapping interest or danger contributions, with goal interest 1 spread over a quarter ring and no goal yielding hold. The ring blurs adjacent slots at 0.25, blends interest 65% current and 35% previous and favours interest × (1 − danger), interpolating between slots or choosing least-dangerous wanted heading. Threat points within 12 blocks write up to 0.48 danger across a nervousness-dependent 1–3 slots of the 16-slot ring. (ContextRing.java:53,92 · Steering.java:74 · ContextRing.java:108,164,182,199 · Steering.java:146 · SteerTuning.java:71)
- **In the paper today:** §2 verdict “Movement. Does a walking animal check that its body fits the next space?” · §2 verdict “Performance. Can one dense group still cost work that grows with the square of its size?”.
- **What Nublar has for the same job:** Built: HerdMoveControl steers with a 10-degree-per-tick turn limit. Planned, F2.5/F2.6, D525/D529: combat braking and a 30–90° recovery arc at reach plus 2 blocks.
- **Verdict on merit:** **Same**. Local interest and obstacle directions let a large herd pass a bend without asking the pathfinder to steer every step.
- **Ruling in the way:** none. Keep local steering between path requests because a moving neighbour rarely requires a new route.
- **Proposals:**

  - a. **Already in the plan** — F2.5 BL 5034–5035 and 5135 describes built local context steering and planned spine danger. A direction can change without a new global route. (Take now 360.)

- **Cost and risk:** A sixteen-slot ring means up to 1,600 direction slots per full pass for 100 movers, before any neighbour work. Existing herd evaluations are staggered. Keep the ring server-side and never accept client headings.

### S120. Body-sized obstacle and cliff probes

- **Rows:** 362 (1 row).
- **What it is:** An animal samples obstacles and unsafe drops ahead of its moving body before committing to a direction. Each slot samples three points with body/speed-scaled reach, grading obstructions up to 1 and drops beyond three step heights at 0.8. (Steering.java:264 · SteerTuning.java:6)
- **In the paper today:** §2 verdict “Movement. Does a walking animal check that its body fits the next space?”.
- **What Nublar has for the same job:** Built: BodyFit and HerdMoveControl probe the moving body's clearance. Planned, F2.5, BL 5073–5085: grounded nodes use scaled body fit, headroom and support.
- **Verdict on merit:** **Same**. Checking support and clearance at body scale lets both a small juvenile and a heavy adult avoid a ledge without trusting a point-sized route.
- **Ruling in the way:** none. Probe at the animal's current size so a legal hatchling route is not automatically legal for an adult.
- **Proposals:**

  - a. **Already in the plan** — F2.1 BL 3609 and F2.5 BL 5073–5085 already use body-sized clearance and support probing. F2.5 BL 5090–5093 also specifies a 3-block drop limit. (Take now 362.)

- **Cost and risk:** FAUNA's 16 slots × 3 samples × 100 animals can mean 4,800 sample points in one full pass. Reuse Nublar's staggered body probes; keep geometry server-local and never load chunks or step off an unsupported edge for a client.

### S121. Flocking and neighbour weighting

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

### S122. Pace, turning and stopping

- **Rows:** 369–371, 374 (4 rows).
- **What it is:** Energy and turn angle limit pace, and the animal slows as it approaches its destination. Movement urgency scales by individual energy around 0.85–1.15, subject to headroom, then multiplies steering confidence. Ground steering leaves a 25° dead band, reduces speed to 0.5 at 90° and 0.05 by 135°, with an airborne or aquatic 0.35 floor at 90°. Non-ground travel commits to a braking runway of roughly one second of movement with a 0.30 speed floor and releases the commitment when the destination moves sufficiently far. (SteerTuning.java:78 · Steering.java:99 · Steering.java:164 · SteerTuning.java:6 · Approach.java:7 · Steering.java:184)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built: HerdMoveControl limits turns to 10° per tick. Planned, F2.5, D346/D525, BL 5113–5122: acceleration takes 6–30 ticks by species, braking two thirds as long, with distinct attack exceptions.
- **Verdict on merit:** **Nublar better**. Predictable braking at a destination keeps a heavy dinosaur from skating into a visitor while preserving planned species speeds.
- **Ruling in the way:** none. Keep body-size braking because a large animal should need room to stop at a gate.
- **Proposals:**

  - a. **Already in the plan** — D346/D525, BL 5113–5122: turn speed follows motion and sprint acceleration lasts 6–30 ticks by species, with braking at two thirds of that time.

- **Cost and risk:** At 100 animals a constant per-animal update costs at most 100 such updates per due tick. Keep intermediate values server-side and derive visible state from transitions. Repeat actions must be idempotent after load.

### S123. Cruise altitude and smooth flight routes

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

### S124. Landing approaches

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

### S125. Route search across movement modes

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

### S126. Path solver scheduling

- **Rows:** 380–381 (2 rows).
- **What it is:** An asynchronous solver computes paths and returns results to the game thread, where the delivery policy determines the burst size. Immutable solve requests use max(2,half the CPU cores) workers, one pending solve per animal and a generation check to discard stale results. Successful, failed and stale worker results are delivered from a queue that drains without a per-tick quota, with worker faults treated as no path. (SolveRequest.java:7 · AsyncSolver.java:13,33 · AsyncSolver.java:33,66 · RouteFollower.java:497)
- **In the paper today:** §2 verdict “Is there a per-herd cap on new fallback paths each tick?” · §3.5 “Path search on worker threads”.
- **What Nublar has for the same job:** Built: ProgressMonitor detects a blocked follower and HerdMoveControl requests fallback, capped at two paths per herd per tick with a 60-tick member cooldown. Planned, F2.4, BL 4824: need walks use a level budget.
- **Verdict on merit:** **Nublar better**. A hard allowance for path requests protects a herd at a blocked service gate without delivering a burst of completed worker searches in a single tick.
- **Ruling in the way:** Pathfinding report §6 retains vanilla ground search, the game thread and shared budgets. Keep the cap because every blocked member can request a path in the same tick.
- **Proposals:**

  - a. **Already in the plan** — The §2 fallback-quota verdict retains two new fallbacks per herd per tick and the 60-tick per-member cooldown.

- **Cost and risk:** One pending worker solve per animal could leave 100 results for one uncapped delivery tick. The built alternative admits two fallbacks per herd/tick; routes stay server-local and stale results cannot grant movement.

### S127. Path queue diagnostics

- **Rows:** 444–445 (2 rows).
- **What it is:** Two diagnostic accessors report the configured worker pool and the number of finished paths awaiting delivery. Dead in the shipped hosts, a query counts completed path results waiting for delivery, independently of active work. Dead in the shipped hosts, an accessor returns the solver’s configured worker count. (AsyncSolver.java:66,76 · AsyncSolver.java:80)
- **In the paper today:** §2 verdict “Is there a per-herd cap on new fallback paths each tick?”.
- **What Nublar has for the same job:** Planned, BH.1 D297 and BL 7029–7032: measure nodes, search time and re-path spikes. There is no worker pool or completed-worker backlog in Nublar's game-thread design.
- **Verdict on merit:** **Theirs better**. Knowing whether requests are waiting or being admitted explains an apparent failure at a gate without changing the game-thread search budget.
- **Ruling in the way:** Pathfinding report §6 retains vanilla ground search, the game thread and shared budgets. Keep the cap because every blocked member can request a path in the same tick.
- **Proposals:**

  - a. **Improve** — Expose a level counter for waiting, admitted and deferred requests when profiling. Sample once per tick without building a second queue of completed routes. Package: BH.1/F2.5. Cost at 100: Three counters per level, no per-animal allocation or client packets at 100 animals. (Take now 444.)

- **Cost and risk:** Off costs no per-animal sampling. A watched subject has bounded output for its authorised viewer. Keep diagnostics unsaved and reject player-supplied target or pose changes without permission.

### S128. Replanning around gates and blocks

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

### S129. Head gaze and social attention

- **Rows:** 388–390 (3 rows).
- **What it is:** During idle movement an animal can hold its gaze on a selected contact or glance around with no target. An awake animal picks a UUID-staggered 100-tick gaze window, with a 70% creature-look chance when contacts are visible, and holds that subject while aim remains valid. A separate 50% draw can look aside up to ±120° at rest or ±25° moving, toward a point 8 blocks away dropped when passed within 2 horizontally. A signed expression readout compares play/like/kin (floors 0.8/0.5) against bristle/stalk/fear (0.7/0.8), with active engagement forced to −1. (Gaze.java:18,48,77 · GazeTuning.java:3 · Gaze.java:77,89 · GazeTuning.java:9 · Regard.java:18,61 · FaunaTuning.java:19)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, F2.0, BL 3265–3299: weighted idle acts include looking at a mate or a still player inside 8 blocks for 45–90 ticks. Animals resume travel for the herd or for needs.
- **Verdict on merit:** **Same**. A dinosaur looking at a nearby keeper or neighbour conveys attention without sending its complete contact list to the client.
- **Ruling in the way:** none. Keep head look local to a current subject so observing a herd does not expose private relationship data.
- **Proposals:**

  - a. **Already in the plan** — F2.0 BL 3275 already directs a 45–90-tick look at a mate or still player within 8 blocks, with F2.3 head and neck following the look target. (Take now 388.)

- **Cost and risk:** For 100 animals, one held target and expiry per animal avoids drawing 100 new gaze targets each tick. Clients animate existing head look; debug viewers cannot nominate gameplay targets.

### S130. Expression and one-shot animation signals

- **Rows:** 391–393, 395 (4 rows).
- **What it is:** A persistent stance and expression indicate the current action, while short events signal a rebuff, catch or other one-off result. Builder tools derive valid body, drive, rung, beat, mode and pose keys and suggest near-miss names. Contest, shoo, buck and pilfer register named internal rungs, letting expressions address a stage separately from its drive. Separate tracking-client messages deliver momentary events such as a rebuff or a successful catch independently of persistent pose flags. (ExpressionSpace.java:23,41 · ExpressionKey.java:5 · Laddered.java:3 · Ladders.java:17 · FaunaBase.java:1909 · AnimSignalSync.java:43)
- **In the paper today:** §2 verdict “Animation. Are masked layers and blends from the current pose specified?” · C5 · design D6 · P13.
- **What Nublar has for the same job:** Planned, F2.3, BL 4044 onward: GeckoLib locomotion and one-shot actions use available species clips, code-driven look and blends. C5 tests interrupted clips and crossed markers.
- **Verdict on merit:** **Same**. Separate durable poses and momentary gestures allow a keeper to distinguish a warning from incidental movement.
- **Ruling in the way:** none. Fire the gesture once on the state edge so an animal holding its pose does not replay a catch.
- **Proposals:**

  - a. **Already in the plan** — F2.3 explicitly plays a one-shot on the server state edge and C5 tests interruption and crossed markers. No second persistent flag is needed for one gesture. (Take now 395.)

- **Cost and risk:** 100 simultaneous one-shots can produce 100 tracking events per viewer, while held poses need change-only sync. Rebuild the held state on a late join and suppress stale catches or attacks.

### S131. Debug pose preview and pause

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

### S132. Debug taming shortcut

- **Rows:** 407 (1 row).
- **What it is:** An operator can create a fully bonded test animal without performing the ordinary taming progression. The operator-only creative stick sets like to 1, completes/adopts, fills bond to 1,000, supplies an absent saddle and forces stay/rest. (DragonDebugTameStick.java:28,42 · ModItems.java:37)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built: DebugStick provides operator inspection and development controls. F2.6 defines survival trust and BH.1 D391 supplies an operator round-trip check; neither specifies a full-bond-and-saddle shortcut.
- **Verdict on merit:** **Gap (Nublar has nothing for it)**. An explicit test shortcut can save time reproducing an ownership fault, but automatically saddling every subject would hide the state the tester needs to inspect.
- **Ruling in the way:** D391 chose only save round-trip among the earlier JurassiCraft debug tools. Keep the present narrow test scope; a fixture can establish a precise ownership state without a full-bond wand.
- **Proposals:**

  - a. **Not for Nublar** — Keep this combined shortcut out of survival and avoid auto-adding tack in tests; setting the precise owner fixture better isolates an ownership failure.

- **Cost and risk:** Off costs no per-animal sampling. A watched subject has bounded output for its authorised viewer. Keep diagnostics unsaved and reject player-supplied target or pose changes without permission.

### S133. Mind diagnostics and event history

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

### S134. Per-phase performance counters

- **Rows:** 406 (1 row).
- **What it is:** The engine records the time spent in each scheduled server phase, letting a builder separate simulation work from route and movement work. Each scheduled server phase has its own performance clock. (FaunaTicker.java:27,145 · Phase.java:3)
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned, BH.1, D415/D417 (BL 7019–7028): measure SBL sections and herd timings, use spark per system and JFR for slow calls, including a 100-animal load with five herds.
- **Verdict on merit:** **Same**. Both can attribute slow work, and the planned park profile can separate sensor cost from herd and machine work without adding a clock to every animal.
- **Ruling in the way:** D415/D417 use JFR and spark with the existing profiler sections. Keep those tools so comparing two herd captures does not add another timer to each animal.
- **Proposals:**

  - a. **Already in the plan** — BH.1 BL 7019–7028 and D415/D417 already profile by system with SmartBrainLib sections, herd timings, spark and thresholded JFR events. Do not install a parallel timer on each animal. (Take now 406.)

- **Cost and risk:** BH.1 profiles 100 dinosaurs in five herds, three players and 600 other entities. Sampling is server-side and operator-controlled. No gameplay state is saved or synced.

### S135. Route inspection and repeatable paths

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

## Part 2. Decision tables

### A. Every Decision item

| ID | Question | Today’s rule | Recommendation | Package |
| --- | --- | --- | --- | --- |
| [S18.a](#s18-seeing-through-enclosure-slats) | Should a keeper be visible through a slatted fence while the same animal cannot walk through it? | D10 requires clear sight and F3.1 defines collision, with no explicit slat sight rule. | Use tagged slats with the eight-intersection cap so a viewing fence can contain an animal and still permit a warning. | F2.6/F3.1 |
| [S19.a](#s19-food-and-hand-offer-perception) | Should displaying edible food attract a hungry dinosaur before the keeper feeds it? | D287 already recognises held food on a sneaking player, and D286/P6 award credit only on delivery. No feeding-specific head turn is prescribed. | Allow facing only, so the keeper can identify an interested animal without drawing the entire herd. | F2.6 |
| [S24.a](#s24-orienting-to-one-sound) | Should an awake animal glance toward one audible event before a second noise can make it investigate? | P11/D10 requires two unexplained sounds for a walk and specifies looking at the destination. | Add the glance so the keeper can tell the first sound registered without starting a path. | F2.6/F2.3 |
| [S26.a](#s26-inspecting-an-unfamiliar-individual) | Should a calm dinosaur inspect a newcomer once on joining a herd? | F2.0 offers general idle looks, with no encounter-specific inspection. | Try one look with no path, saved friendship or trust change so arrivals are visible at low cost. | F2.5 |
| [S37.a](#s37-peaceful-difficulty-and-player-aggression) | On Peaceful, should a dinosaur that would attack a player flee from them instead? | D488 exposes target switches and D13 defines flight or standing, with no approved Peaceful rewrite. | Use avoidance on Peaceful while keeping the species' warning, so visitors see a response without a lethal attack. | F2.6 |
| [S39.b](#s39-reading-a-keepers-approach) | Should approaching a dinosaur head-on at speed make it warn sooner than moving past at the same speed? | D162/D10 use the player's activity level and D1 uses remembered fear, without a radial speed term. | Keep the current rule for Beta so the existing sneak and familiarity signals remain learnable. | F2.6 |
| [S41.a](#s41-reassurance-and-introductions) | Should a familiar keeper be able to introduce two animals safely at a feeder? | D286 awards keeper trust and D438 sets species relations, with no positive introduction. | Keep species rules for Beta because a feeder visit should not conceal an unsafe species combination. | F2.5/F2.6 |
| [S45.a](#s45-courage-in-company) | Should a youngster calm faster when an adult of its herd returns? | D271 already makes isolation a stress cause and D63 spreads alarm, without a separate courage bonus. | Keep the ordinary recovery until playtests show youngsters staying frightened after isolation ends. A defender should not neutralise an active predator. | F2.4/F2.5 |
| [S48.b](#s48-remembering-injuries-and-other-danger-sites) | How many distinct recently harmful places should one dinosaur retain? | D61 sets a soft cost within 6 blocks for 24,000 ticks after injury or a mate's death, without a distinct-site capacity or merge distance. | Cap at eight and merge within 3 blocks so one hazard cannot fill the record and a second electric gate remains memorable. | F2.4 |
| [S50.a](#s50-begging-for-food) | Should a hungry dinosaur solicit a hand meal beyond looking at the food? | P6/D286 reward actual feeding and P13 explains it. There is no separate begging approach. | Keep the approach out of Beta because a large animal moving into a service aisle can look like an attack. The facing-only choice is S19.a. | F2.6 |
| [S54.a](#s54-free-roaming-while-keeping-ownership) | Should an owner be able to clear a stay order and leave a tame roaming with its herd without relinquishing ownership? | D496 offers four orders and P17/D11 releases ownership after confirmation. | Add free roam on the order control, so a keeper can return an animal to normal herd life without making it wild. | F2.6 |
| [S58.a](#s58-preferred-companions) | Should an animal have one preferred herd companion that it rests or walks beside? | F2.5 stores family, group and leader. The paper declined a general per-animal relationship ledger. | Trial one companion for juveniles only: 100 animals need at most 100 links and keepers can see a familiar pair without a quadratic relation table. | F2.5 |
| [S65.a](#s65-enrichment-toys) | Should a juvenile be able to play with one movable enrichment object when no playmate is nearby? | D107 enables only harmless same-species social chase, with no toy or toy ownership. | Trial the ball with one juvenile and one claim so a lone young animal has an observable enrichment activity. | F2.5 |
| [S83.a](#s83-finding-and-remembering-a-bed) | Should a sleepy dinosaur favour a reachable sheltered bed before sleeping where it stands? | Herd decision 28/F2.4 explicitly makes animals sleep where they stop, with a posting exception for stay. | Try one site for an unposted adult. The deadline protects welfare when its preferred shelter is blocked. | F2.4/F2.5 |
| [S88.a](#s88-finding-space-to-escape-inside-a-pen) | Should a fleeing animal try a safer reachable cell inside a closed pen before it counts an escape failure? | P9/D2 counts actual attempts and D40 measures reachable herd area for journeys. | Try one cached candidate, retaining every D2 success and failure test, so an animal can retreat along the fence without an artificial extra failure. | F2.5/F2.6 |
| [S94.b](#s94-credit-for-repeated-care) | Should hitting an animal lock that keeper out of positive care for 100 ticks? | P1a removes 20 trust and D163 gates gain on stress below 20, with no separate 100-tick lock. | Keep the existing gates because the loss already exceeds an ordinary hand meal and an additional invisible timer would need another explanation. | F2.6 |
| [S101.a](#s101-petting-familiar-animals) | Should a familiar dinosaur accept a keeper's touch without awarding additional trust? | D286/D495 award trust for specified care acts only. There is no separate non-paying touch acknowledgment. | Limit this to an optional calm acknowledgment using its existing look so contact is a reward without becoming a grind. | F2.6 |

### B. Every Improve item

| ID | Rule | Package | Cost at 100 animals |
| --- | --- | --- | --- |
| [S5.a](#s5-stimulus-inboxes) | Use a 16-entry FIFO per transient sensory channel, coalescing repeat events on overflow and routing mandatory harm and witness updates through their existing lossless handling. | F2.0/F2.6 | At most 1,600 transient entries per channel for 100 animals, allocated only on use. |
| [S7.b](#s7-species-profile-files-and-authoring-examples) | Use one validated minimal and one full species example in the F2.0 data tests, including one intentionally invalid key that must give a named error. | F2.0 | Two load-time fixtures and zero runtime work per herd. |
| [S10.a](#s10-activity-names-and-diagnostic-ids) | At registry load, check that each visible activity has exactly one stable diagnostic name and round-trips once through its display encoding. | F2.0/F2.1 | One pass over activity IDs at load, no entity tick or new packet. |
| [S15.b](#s15-visual-detection) | Before a visual ray, reject self, dead or removed candidates and creative or spectator players for survival threat detection, using the existing eligible-player set. | F2.6 | At most one cheap eligibility test per existing candidate and fewer rays, no second scan at 100 animals. |
| [S17.a](#s17-sight-ray-clearance-and-chunk-bounds) | Terminate the existing eye ray at an unloaded section and never cast beyond the D10 sight range. Sight must issue zero chunk-load requests. | F2.6 | One loaded-section test per crossed section only on an existing ray. |
| [S32.a](#s32-loading-older-keeper-records) | Read an older save with trust but no fear or familiarity as one existing trust row with the new fields at zero, and verify two save/load cycles leave its trust unchanged. | F2.6 | One pass over existing keeper records on first load, zero work on later ticks. |
| [S56.b](#s56-scavenging-dropped-food) | For a claimed ground morsel, enter the bite at the existing reachable head-contact boundary and retain arrival through one bite until outside that boundary by 0.5 block. | F2.4 | One distance comparison for each active eater, at most 100 per bite update, no extra path or packet. |
| [S64.a](#s64-shared-pair-sessions-and-expiry) | Keep one canonical active tag pair, settle a touch once per tick, and clear the pair when either partner unloads, dies or leaves play. Expire an abandoned record within 200 ticks. | F2.5 | At most 50 active disjoint pairs and 50 expiry comparisons per sweep for 100 animals. |
| [S68.b](#s68-sleep-pressure-and-daily-timing) | Persist the current window's completed sleep ticks and missed-sleep flag once per save. On reload resume the existing D272 60% test without counting unloaded time as sleep. | F2.4 | One counter and one flag per animal, 100 small records, no new client sync. |
| [S72.b](#s72-rank-contests-and-surrender) | Cancel one active rank challenge when either participant unloads or leaves the group. Settle zero wins and zero losses in that case. | F2.5 | One check per active pair on departure, at most 50 disjoint contests, no extra save writes on cancellation. |
| [S87.b](#s87-measuring-an-enclosure) | Expose the existing reachable-fill result as open, enclosed or cap reached, plus the number of cells visited, on one clicked herd. Issue zero extra fills for inspection. | F2.5 | One cached summary per herd and one on-demand read, even with 100 animals. |
| [S104.b](#s104-stay-follow-and-movement-orders) | After one genuinely failed follow path while the owner is hidden, hold that failed destination for up to 200 ticks. Clear on renewed sight or a changed destination and retain the approved beyond-18 teleport check. | F2.6 | One transient position and expiry for each blocked follower, at most 100, with fewer paths. |
| [S111.a](#s111-closing-to-body-sized-striking-distance) | For closing, derive the inner ring from the existing reach between the two scaled bodies and keep the outer approach boundary at least one mover width beyond it, without extending hit reach. | F2.5/F2.6 | Two widths and one boundary calculation per target change, at most 100 active hunters. |
| [S115.b](#s115-hiding-creeping-and-holding-position) | When choosing the approved ambush site, test the sight line from up to four existing candidates once at start. Prefer a concealed legal candidate and retain the present fallback when none qualifies. | F2.5 | At most four rays per choosing hunter, 400 if 100 lone hunters choose together; paths remain budgeted. |
| [S121.b](#s121-flocking-and-neighbour-weighting) | Extend D2's translation check to ordinary follower cohesion: compare the same 100-member formation at the origin and 10,000 blocks away, and normalize weighted relative offsets by the sum of weights. | F2.5 | One existing neighbour pass, zero extra candidate queries or packets. The translation comparison runs only in tests. |
| [S127.a](#s127-path-queue-diagnostics) | Expose a level counter for waiting, admitted and deferred requests when profiling. Sample once per tick without building a second queue of completed routes. | BH.1/F2.5 | Three counters per level, no per-animal allocation or client packets at 100 animals. |
| [S128.a](#s128-replanning-around-gates-and-blocks) | Mark a route dirty once when a changed collision block intersects its next segment within 8 blocks, then request the replacement through the normal budget. Coalesce repeated edits in the same tick. | F2.5 | Up to 100 nearby active segments checked per edit burst, at most one dirty bit per route, no immediate solve. |
| [S131.a](#s131-debug-pose-preview-and-pause) | Let an operator preview one existing pose on one selected test animal for at most 200 ticks, with explicit release, no effect on AI, no persistence and no new clips. | F2.1/F2.3 | One short-lived override for the watched animal, zero extra checks on the other 99. |
| [S133.b](#s133-mind-diagnostics-and-event-history) | For one operator-watched animal retain up to 12 sensory events for 40 ticks, with channel, source category and actual result. Stop collecting as soon as inspection ends. | F2.1/F2.6 | Twelve short records per watched animal, none for the unobserved herd. Send only on inspection. |
| [S135.b](#s135-route-inspection-and-repeatable-paths) | For one operator-selected animal, pin one destination and add the next three accepted nodes and any corner cut to the existing cursor display. Clear the pin on unload. | F2.5/BH.1 | One watched route and at most four diagnostic positions per request, no herd scan or saved pin. |

### C. Systems missing from the paper

These systems have a **Theirs better** or **Gap** verdict and no paper row or design covering the system.

| ID | System | What is missing |
| --- | --- | --- |
| [S10](#s10-activity-names-and-diagnostic-ids) | Activity names and diagnostic IDs | There is no load-time check that every activity actually selected by the mind has a diagnostic ID. |
| [S18](#s18-seeing-through-enclosure-slats) | Seeing through enclosure slats | The sight design uses cached vanilla occlusion and specifies no rule for seeing through slats that still block movement. |
| [S24](#s24-orienting-to-one-sound) | Orienting to one sound | There is no short head turn for one unexplained sound before the animal can investigate. |
| [S26](#s26-inspecting-an-unfamiliar-individual) | Inspecting an unfamiliar individual | An idle look does not distinguish a first encounter with a new individual. |
| [S32](#s32-loading-older-keeper-records) | Loading older keeper records | The accepted restart check covers new memory records; it does not specify how an older keeper record acquires the new fields. |
| [S37](#s37-peaceful-difficulty-and-player-aggression) | Peaceful difficulty and player aggression | There is no Peaceful-only mapping from player aggression to fear or avoidance. |
| [S41](#s41-reassurance-and-introductions) | Reassurance and introductions | No keeper action introduces a second animal or guest and briefly changes how the tame regards them. |
| [S45](#s45-courage-in-company) | Courage in company | Rejoining a known adult or owner supplies no separate immediate courage or recovery bonus. |
| [S54](#s54-free-roaming-while-keeping-ownership) | Free roaming while keeping ownership | Releasing ownership and giving a movement order are specified; letting a tame resume herd life while keeping its owner is not. |
| [S59](#s59-chest-memory-and-loafing) | Chest memory and loafing | No small dinosaur remembers a food-bearing storage chest as a place to return and loaf. |
| [S64](#s64-shared-pair-sessions-and-expiry) | Shared pair sessions and expiry | Touch and separation are accepted, but the paper does not settle atomic pair ownership or cleanup on unload. |
| [S65](#s65-enrichment-toys) | Enrichment toys | The juvenile chase has no single-animal play object or object claim. |
| [S83](#s83-finding-and-remembering-a-bed) | Finding and remembering a bed | The paper settles resting gaps but does not examine a roof score, bed search or bounded abandonment of a bad shelter. |
| [S106](#s106-rider-selected-target-lock) | Rider-selected target lock | There is no rider-selected target lock, clear action or target lifetime. |
| [S107](#s107-mounted-automatic-defence) | Mounted automatic defence | The paper does not compare a mount choosing a nearby enemy automatically with leaving selection to the rider. |
| [S128](#s128-replanning-around-gates-and-blocks) | Replanning around gates and blocks | No study row assesses invalidating an active local route specifically when the gate or doorway on it changes. |
| [S131](#s131-debug-pose-preview-and-pause) | Debug pose preview and pause | The Debug Stick's detection readout has no time-limited pose override or explicit release. |
| [S132](#s132-debug-taming-shortcut) | Debug taming shortcut | The paper does not assess an operator action that creates a bonded, saddled subject for tests. |
| [S135](#s135-route-inspection-and-repeatable-paths) | Route inspection and repeatable paths | The Debug Stick already reports the path cursor, but no study row covers pinning a route or inspecting how it cuts corners. |

## Part 3. Checks

135 systems. Sum of their row counts: **525**. Ledger rows: **525**. Distinct assigned row numbers: **525**. Unplaced rows: **none**. Rows assigned more than once: **none**.

### Every ledger row marked “Take now”

**69 already in the plan, 25 new, 94 total.** “Already” means the plan or accepted paper carries the proposed park outcome, sometimes with different constants. “New” identifies an additional rule or implementation detail. A decision can recommend keeping the present rule.

| Ledger row | Mechanic | System | Disposition | Part 1 item |
| --- | --- | --- | --- | --- |
| 2 | Mind clock | [S2](#s2-elapsed-animal-time) | Already in the plan | S2.a · Already in the plan |
| 3 | Phase staggering | [S3](#s3-staggered-thinking-and-distance-tiers) | Already in the plan | S3.a · Already in the plan |
| 5 | Continuous movement | [S1](#s1-brain-phases-and-action-lifecycle) | Already in the plan | S1.a · Already in the plan |
| 7 | Stimulus order | [S1](#s1-brain-phases-and-action-lifecycle) | Already in the plan | S1.a · Already in the plan |
| 8 | Inbox budgets | [S5](#s5-stimulus-inboxes) | New | S5.a · Improve |
| 15 | Species profile resolution | [S7](#s7-species-profile-files-and-authoring-examples) | Already in the plan | S7.a · Already in the plan |
| 16 | Tuneable lines | [S8](#s8-gene-scaled-behaviour-values) | Already in the plan | S8.a · Already in the plan |
| 25 | Activity ordinals | [S10](#s10-activity-names-and-diagnostic-ids) | New | S10.a · Improve |
| 26 | Action lifecycle | [S1](#s1-brain-phases-and-action-lifecycle) | Already in the plan | S1.a · Already in the plan |
| 33 | Residual target cancellation | [S14](#s14-keeping-and-releasing-a-target) | Already in the plan | S14.a · Already in the plan |
| 35 | Subject switching | [S14](#s14-keeping-and-releasing-a-target) | Already in the plan | S14.a · Already in the plan |
| 38 | Sight candidates | [S15](#s15-visual-detection) | New | S15.b · Improve |
| 40 | Distance score | [S15](#s15-visual-detection) | Already in the plan | S15.a · Already in the plan |
| 41 | Head-centred cone | [S15](#s15-visual-detection) | Already in the plan | S15.a · Already in the plan |
| 43 | Light and night vision | [S15](#s15-visual-detection) | Already in the plan | S15.a · Already in the plan |
| 44 | Target size | [S15](#s15-visual-detection) | Already in the plan | S15.a · Already in the plan |
| 47 | Ray budget | [S17](#s17-sight-ray-clearance-and-chunk-bounds) | New | S17.a · Improve |
| 48 | See through fences | [S18](#s18-seeing-through-enclosure-slats) | New | S18.a · Decision |
| 53 | Event hearing | [S20](#s20-event-hearing) | Already in the plan | S20.a · Already in the plan |
| 54 | Sound distance by kind | [S20](#s20-event-hearing) | Already in the plan | S20.a · Already in the plan |
| 55 | Moving listener | [S20](#s20-event-hearing) | Already in the plan | S20.a · Already in the plan |
| 56 | Kin sound filter | [S21](#s21-filtering-ordinary-herd-sounds) | Already in the plan | S21.a · Already in the plan |
| 57 | Silent sources | [S20](#s20-event-hearing) | Already in the plan | S20.a · Already in the plan |
| 65 | Noise glance | [S24](#s24-orienting-to-one-sound) | New | S24.a · Decision |
| 66 | Impact sense | [S25](#s25-direct-contact-and-injury-attribution) | Already in the plan | S25.a · Already in the plan |
| 72 | Fresh sight velocity | [S29](#s29-maintaining-an-individual-position-estimate) | Already in the plan | S29.a · Already in the plan |
| 74 | Motion prediction | [S30](#s30-predicting-and-searching-for-lost-prey) | Already in the plan | S30.a · Already in the plan |
| 75 | Failed search | [S30](#s30-predicting-and-searching-for-lost-prey) | Already in the plan | S30.a · Already in the plan |
| 78 | Departure and death | [S34](#s34-expiring-and-evicting-live-contacts) | Already in the plan | S34.a · Already in the plan |
| 80 | Individual fear | [S31](#s31-memory-of-an-individual-keeper) | Already in the plan | S31.a · Already in the plan |
| 87 | Absence wear | [S31](#s31-memory-of-an-individual-keeper) | Already in the plan | S31.a · Already in the plan |
| 95 | Peaceful player relation | [S37](#s37-peaceful-difficulty-and-player-aggression) | New | S37.a · Decision |
| 98 | Social persistence | [S31](#s31-memory-of-an-individual-keeper) | Already in the plan | S31.a · Already in the plan |
| 99 | Legacy standings | [S32](#s32-loading-older-keeper-records) | New | S32.a · Improve |
| 104 | Approach speed | [S39](#s39-reading-a-keepers-approach) | New | S39.b · Decision |
| 118 | Surprise | [S43](#s43-surprise-and-startle) | Already in the plan | S43.a · Already in the plan |
| 120 | Startle signal | [S43](#s43-surprise-and-startle) | Already in the plan | S43.a · Already in the plan |
| 122 | Panic direction | [S44](#s44-herd-panic-and-shared-escape-heading) | Already in the plan | S44.a · Already in the plan |
| 130 | Witness eligibility | [S47](#s47-witnesses-to-harm) | Already in the plan | S47.a · Already in the plan |
| 135 | Danger-map capacity | [S48](#s48-remembering-injuries-and-other-danger-sites) | New | S48.b · Decision |
| 141 | Command drive | [S53](#s53-order-compliance-and-urgent-interruptions) | Already in the plan | S53.a · Already in the plan |
| 147 | Noise drive | [S23](#s23-walking-out-to-investigate-repeated-noises) | Already in the plan | S23.a · Already in the plan |
| 159 | Stuck drive | [S75](#s75-route-failure-and-recovery) | Already in the plan | S75.a · Already in the plan |
| 172 | Failed item snub | [S56](#s56-scavenging-dropped-food) | Already in the plan | S56.a · Already in the plan |
| 173 | Feeding approach hysteresis | [S56](#s56-scavenging-dropped-food) | New | S56.b · Improve |
| 177 | Failed quarry discount | [S66](#s66-hunting-and-choosing-prey) | Already in the plan | S66.a · Already in the plan |
| 182 | Noise fades | [S23](#s23-walking-out-to-investigate-repeated-noises) | Already in the plan | S23.a · Already in the plan |
| 183 | Noise investigation dwell | [S23](#s23-walking-out-to-investigate-repeated-noises) | Already in the plan | S23.a · Already in the plan |
| 184 | Unreachable noise suppression | [S23](#s23-walking-out-to-investigate-repeated-noises) | Already in the plan | S23.a · Already in the plan |
| 199 | Warning display | [S76](#s76-warning-displays) | Already in the plan | S76.a · Already in the plan |
| 200 | Pair coordination | [S64](#s64-shared-pair-sessions-and-expiry) | New | S64.a · Improve |
| 201 | Session timeout | [S64](#s64-shared-pair-sessions-and-expiry) | New | S64.a · Improve |
| 206 | Duel termination | [S72](#s72-rank-contests-and-surrender) | New | S72.b · Improve |
| 213 | Tag transfer | [S63](#s63-juvenile-play-and-tag) | Already in the plan | S63.a · Already in the plan |
| 214 | Tag rearming | [S63](#s63-juvenile-play-and-tag) | Already in the plan | S63.a · Already in the plan |
| 230 | Sleep safety | [S68](#s68-sleep-pressure-and-daily-timing) | Already in the plan | S68.a · Already in the plan |
| 238 | Settling timeout | [S83](#s83-finding-and-remembering-a-bed) | New | S83.a · Decision |
| 240 | Route failure pressure | [S75](#s75-route-failure-and-recovery) | Already in the plan | S75.a · Already in the plan |
| 242 | Unstick ladder | [S75](#s75-route-failure-and-recovery) | Already in the plan | S75.a · Already in the plan |
| 261 | Reading a request | [S93](#s93-telling-a-keeper-what-an-animal-wants) | Already in the plan | S93.a · Already in the plan |
| 268 | Recent harm lockout | [S94](#s94-credit-for-repeated-care) | New | S94.b · Decision |
| 271 | Hand-feeding | [S96](#s96-hand-feeding-and-favourite-foods) | Already in the plan | S96.a · Already in the plan |
| 272 | Favourite and treat | [S96](#s96-hand-feeding-and-favourite-foods) | Already in the plan | S96.a · Already in the plan |
| 298 | Free order | [S54](#s54-free-roaming-while-keeping-ownership) | New | S54.a · Decision |
| 303 | Stay post | [S104](#s104-stay-follow-and-movement-orders) | Already in the plan | S104.a · Already in the plan |
| 304 | Order persistence | [S104](#s104-stay-follow-and-movement-orders) | Already in the plan | S104.a · Already in the plan |
| 307 | Hidden owner patience | [S104](#s104-stay-follow-and-movement-orders) | New | S104.b · Improve |
| 328 | Flee reaim | [S44](#s44-herd-panic-and-shared-escape-heading) | Already in the plan | S44.a · Already in the plan |
| 329 | Hunt contact versus search | [S30](#s30-predicting-and-searching-for-lost-prey) | Already in the plan | S30.a · Already in the plan |
| 360 | Steering ring | [S119](#s119-local-steering-and-directional-danger) | Already in the plan | S119.a · Already in the plan |
| 362 | Ground and cliff probes | [S120](#s120-body-sized-obstacle-and-cliff-probes) | Already in the plan | S120.a · Already in the plan |
| 366 | Cohesion and origin bug | [S121](#s121-flocking-and-neighbour-weighting) | New | S121.b · Improve |
| 378 | Body-sized nodes | [S125](#s125-route-search-across-movement-modes) | Already in the plan | S125.a · Already in the plan |
| 385 | Blocked route recovery | [S75](#s75-route-failure-and-recovery) | Already in the plan | S75.a · Already in the plan |
| 386 | Route invalidation | [S128](#s128-replanning-around-gates-and-blocks) | New | S128.a · Improve |
| 388 | Contact gaze | [S129](#s129-head-gaze-and-social-attention) | Already in the plan | S129.a · Already in the plan |
| 394 | Replication | [S11](#s11-replicating-visible-mind-state) | Already in the plan | S11.a · Already in the plan |
| 395 | One-shot expression events | [S130](#s130-expression-and-one-shot-animation-signals) | Already in the plan | S130.a · Already in the plan |
| 396 | Forced pose | [S131](#s131-debug-pose-preview-and-pause) | New | S131.a · Improve |
| 400 | Stimulus history | [S133](#s133-mind-diagnostics-and-event-history) | New | S133.b · Improve |
| 406 | Phase timers | [S134](#s134-per-phase-performance-counters) | Already in the plan | S134.a · Already in the plan |
| 408 | Pack by species | [S28](#s28-species-and-clade-relations) | Already in the plan | S28.a · Already in the plan |
| 412 | Prey by species | [S28](#s28-species-and-clade-relations) | Already in the plan | S28.a · Already in the plan |
| 413 | Indifference by species | [S28](#s28-species-and-clade-relations) | Already in the plan | S28.a · Already in the plan |
| 416 | Authoring template | [S7](#s7-species-profile-files-and-authoring-examples) | Already in the plan | S7.a · Already in the plan |
| 417 | Species mind binding | [S7](#s7-species-profile-files-and-authoring-examples) | Already in the plan | S7.a · Already in the plan |
| 423 | Anonymous injuries mark ground | [S48](#s48-remembering-injuries-and-other-danger-sites) | Already in the plan | S48.a · Already in the plan |
| 432 | Needs save record | [S77](#s77-hunger-and-movement-costs) | Already in the plan | S77.a · Already in the plan |
| 434 | Mixed evaluation clocks | [S2](#s2-elapsed-animal-time) | Already in the plan | S2.a · Already in the plan |
| 444 | Completed-path backlog gauge | [S127](#s127-path-queue-diagnostics) | New | S127.a · Improve |
| 453 | Route failure counter query | [S75](#s75-route-failure-and-recovery) | Already in the plan | S75.a · Already in the plan |
| 463 | Rest debt persistence | [S68](#s68-sleep-pressure-and-daily-timing) | New | S68.b · Improve |
| 464 | Active action after reload | [S1](#s1-brain-phases-and-action-lifecycle) | Already in the plan | S1.a · Already in the plan |
| 505 | Body-sized approach ring | [S111](#s111-closing-to-body-sized-striking-distance) | New | S111.a · Improve |
