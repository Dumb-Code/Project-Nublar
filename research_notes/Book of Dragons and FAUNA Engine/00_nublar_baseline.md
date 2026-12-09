# Nublar baseline: what the plan already holds (for the Book of Dragons and FAUNA Engine comparison)

Date: 2026-12-08. Read-only digest of the plan as of commit 8ac41900. No advice.

**Sources and short names**

| Short | File |
| --- | --- |
| FS | `docs/plan/feature-specs.md` (section = feature id, e.g. FS F2.0) |
| BL | `docs/plan/engineering-backlog.md` (package, Global constraints, Unassigned backlog, Decisions register) |
| HM | `docs/dinosaur-hitboxes-and-movement-design.md` (the authoritative hitbox and movement design; `reports/Dinosaur hitboxes and movement design.md` only points here) |
| SD | `docs/species-data-reference.md` |
| CR | `docs/config-reference.md` |
| PB | `docs/performance-baseline.md` |
| JBP | `docs/java-best-practices.md` |
| REC | `docs/ai-behaviour-genetics-reconciliation.md` (older; several defaults superseded by D-rows, noted where it matters) |
| AIC | `reports/Entity AI and behaviour comparison.md` |
| PFC | `reports/Dinosaur AI and pathfinding plan changes.md` (draft; its sections 2 and 3 were merged into BL F2.4/F2.5) |
| JC3 | `reports/JurassiCraft 3 survey for Beta.md` |
| ARC | `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md` |
| IAF | `reports/Ice and Fire CE and Jupiter review.md` |
| DRI | `reports/Deferred and ruled-out items review.md` |

**Status words.** *Built* = in code today. *Planned* = in a Beta package, not built (all of M2 is "Not started", `docs/project-plan.md`). *R1* = Release 1 package. *Backlog* = BL Unassigned backlog. *Candidate* = BL "Candidates (not decided)". *Out* = lead ruling against. *Pending* = "Lead decision pending" row. Beta species: Tyrannosaurus, Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus. 20 ticks = 1 s.

**Global rules that touch every topic (BL Global constraints)**
- Loaders Fabric + NeoForge, Minecraft 26.2, Java 25. Libraries first: SmartBrainLib 2 (SBL), GeckoLib 5, Balm. Do not copy or fork library code; Nublar code only where no hook exists.
- Config split: TOML for global balance, datapack JSON for per-species data, tags for other mods' items. Every "tune in playtest" number is config. No invented numbers ("not set" + register row).
- Timers use game time, never tick counts; skipped ticks of far entities must not slow needs, cooldowns or herd travel.
- Work only on change; a packet only when a value changes. Every client packet validated on the server.
- Dinosaurs never spawn naturally; cloning is the only source.
- No stand-ins: another species' clip or sound, or a byte copy, counts as missing.
- Glow looks lit with no shader pack (D355). No core shader (D69).
- No new dependency from mod research; build own code from a spec (D434, ARC 1, IAF).

---

## 1. AI architecture

**Rule (BL F2.0 Part A; FS F2.0 "Which activity wins"; REC Brain layout; AIC "Recommended SmartBrainLib 2 activity layout").**
- One shared SBL 2 brain for all species; species differences live in species data plus small override hooks (AIC C1 Keep).
- Activities in priority order (higher wins), CORE always beside them: CORE, AVOID, FIGHT, HUNT, FEED, REST, HERD_TRAVEL, BREED, SOCIAL, IDLE. Spec ladder: 1 Fleeing, 2 Fighting (warning, attack, guarding young), 3 Hunting, 4 Eating/drinking, 5 Resting/sleeping, 6 Travelling with herd, 7 Courting/mating/nesting, 8 Socialising, 9 Idling.
- Each activity has start/stop conditions on memories, no per-tick polling. Missing behaviour leaves the activity empty, next rung runs. Pre-emption = SBL iteration order; exclusion via memory conditions (AIC).
- CORE: look, move, follow parent, join group, need and stress step. Guard young writes `ATTACK_TARGET` (runs in FIGHT). Taming commands are CORE/IDLE start conditions.
- Cross-ladder rules (each its own GameTest): follower leaves a journey for food/water only below 25 %; rests on roaming journey only at critical stamina, on urgent trip when tired; REST does not start while hunger/thirst urgent; tame "stay" blocks HERD_TRAVEL, SOCIAL, BREED only; tame animal keeps its window and calls, FOLLOW pauses while asleep; AVOID and FIGHT ignore the REST schedule.
- REST switches by `SmartBrainSchedule.byDaytime` per `activity_window`.
- Temperament mapping (BL F2.0): aggressive / neutral / passive / scared; columns hunts / fights back and alerts / panics when hurt. Gallimimus scared, Brachiosaurus and Triceratops neutral, three carnivores aggressive when hungry or by gene else neutral. Aggression gene ≥ +50 % makes a fed neutral species aggressive. Only species whose diet includes meat hunt (D390).
- Idle: one SBL `OneRandomBehaviour` over the species `idle_pool` (see topic 14 and 5).
- Attack as one track: display clip, one hit tick with cone test, recovery (BL F2.6 Threat display; AIC C8 adopt-in-part: section track inside one SBL behaviour, no capability framework).
- Mood: aggressive mood (unmet needs/high stress, player in personal space or near young, aggression gene) vs calm mood (FS F2.0 Conflict and moods). Stress band, not contentment, gates aggression, breeding, taming (BL F2.0).
- Interruption examples: damage or threat in reach wakes a sleeper; fleeing Gallimimus does not graze; fight re-weighed every 20 ticks (D523); warning ends with no attack if target leaves personal space.

**Status.** Planned (F2.0 part A, owners F2.4, F2.5, F2.6 fill activities). Today: one task list in `Dinosaur` (FS F2.0 Today); brain on SBL with three fixed groups, `Panic` commented out, manual brain tick to be removed (AIC "Nublar's brain today"; BL Global constraints).

**Ruled out / rejected.**
- Behaviour logic in datapack JSON (Cobblemon-style task configs): Keep Java (AIC C2).
- Brain packages rebuilt per state (MCA): Keep one brain with conditions (AIC C17).
- Per-species goal lists (Naturalist/AC): Keep shared brain (AIC C1).
- Vanilla-goal architecture (JC3): not taken; SBL activities kept (JC3 AI verdict).
- GOAP, HTN, full utility scoring: rejected, fixed ladder, no measured need (PFC 6).
- Full dormancy far from players: Keep distance band instead; dormancy would freeze needs and breeding (AIC C19).
- Second animation controller for look-around: out (BL F2.0 Out of scope; D341).
- Activity-history recorder: rejected (PFC 6).
- Turf wars: Out (FS F2.0, F2.5; `StartTurfWar`, `LargeCarnivoreFight` stay disconnected).

**Not covered.** Utility scores or weights between activities (only fixed order). Any planner or lookahead. Behaviour trees inside an activity beyond SBL behaviours. Per-individual activity order.

---

## 2. Perception

**Rule (FS F2.6 Detection, Numbers; BL F2.6 Detection, Gene effects; FS F2.0).**
- Channels: sight and sound only. No scent in Beta (D16 moot, D48 no scent gene). "Sniff air/ground" clips are idle and detection acts only (FS F2.3 "Why each clip").
- Sight: 20-tick sensor over players in follow range. Sneak scales range × 0.8, floor 2 blocks. Per-species view cone (`view_cone_degrees`, SD; value not set) and cached line of sight.
- Sound: vanilla `VibrationSystem` listener with a species event tag, a radius (not set), 40-tick cooldown. Calls are sound events and game events, so listeners hear them with no new code (BL F2.5 Calls).
- Detection chance 25–85 % by activity (D162): sneak 25 %, walk/stand 40 %, sprint/jump/hit 60 %, loud acts (weapon, block breaking, vehicle, noise) 85 %. Also by distance (scale not set). Rain, snow and snowy biomes shrink the radius.
- Rolls: one roll per awareness episode, kept in an expiring memory. Roll every 200 ticks per player in range (`detection.episode_ticks`, D15); every 20 ticks for a player inside 2 × personal space.
- Every "is a player near" radius ≤ 128 blocks.
- Night: Nocturnal gene gives one sight-range factor; nocturnal/cathemeral see farther at night, diurnal less. No vision gene (D262).
- Modifiers: intelligence adds I points to detection chance (D112); hyper intelligence +15 %; aggressive mood notice range × 1.5 (D102); camouflage: still animal hard to see beyond a range (range not set); thermal detection: detects players through walls within a range ("set in the F2.6 task plan").
- Detection range stays apart from personal space (D165).
- Line of sight memo: SBL `NearbyLivingEntitySensor` with memoised LOS (AIC).
- Prey-side perception: flee species `AVOID_TARGET` from the visible sensor testing a flee list (`flee_list`, not yet in codec, SD); a stalker counts as a threat only within 12 blocks (BL F2.5 Stalking); startle at 6 blocks (`StartleWatch`; FS F2.0 Gallimimus "startled at 6"). Stalk ends when target or its group notices the hunter (D521).
- Lost sight: predator walks to last seen spot and searches there (FS F2.0, F2.6).
- Herbivores look at a still player within 8 blocks; carnivores only after they notice the player (`look_at_player`; FS F2.0 Common to all six, proposal).
- Fire: notices fire within a radius (value open) and moves away (D322).

**Status.** Planned (F2.6 `DetectionService`, F2.7 registers gene effects). Today: no species looks at a player; detection does not work (FS F2.6 Today).

**Ruled out.** Scent and scent trails (D16, D48; FS F2.0/F2.6 Not in Beta). Movement-based vision (Not in Beta; Backlog "movement-based vision"). Vision gene (D262). Engage range per target class (AIC C15 "Consider"; not in plan).

**Not covered.** Distance fall-off curve of the detection chance. View-cone, hearing-radius, camouflage and thermal values. Light level (other than night factor) and cover/foliage. Perception between dinosaurs beyond threat/prey sensors. Any alertness/suspicion meter that builds over time (only discrete rolls). Smell of any kind.

---

## 3. Memory

**Rule.**

| What is remembered | Capacity / lifetime | Saved | Source |
| --- | --- | --- | --- |
| Last meal and last drink spot | 1/2/3 spots per need by intelligence I (<4, ≥4, ≥7); spot dropped after 3 in-game days without visit, or if within 8 blocks and gave nothing | Yes (save/reload test) | D385, D386; BL F2.4 Remembered spots |
| Herd food/water position (group memory) | Written by a member, read by leader's journey | — | D385; BL F2.0 herd meal |
| Danger place (took damage, or a group mate died) | Soft path cost within 6 blocks, 24,000 ticks (1 day) | — | D61; BL F2.4 Danger memory |
| Safety part of contentment after a hit | 2,400 ticks | — | D229 |
| Failed-target ring | 64 entries × 600 ticks; intelligence scales lifetime × (1 + 0.05 × I) | — | BL F2.4 Search backoff; D112 |
| Last 16 failed search spots | Foraging drift away from them | — | D386 |
| Per-level change map | Last change time per chunk; >512 chunks drop entries older than 1,200 ticks | No (level unload clears) | BL F2.4 |
| Last seen spot of a lost target | Until search ends | — | FS F2.6 |
| Awareness episode per player | Expiring memory, roll per episode | — | BL F2.6 |
| `AVOID_TARGET` | 100–200 ticks | — | BL F2.6 |
| Panic timer from a hurt herd mate | 100–199 ticks, 8 × 4 × 8 box | — | BL F2.5 |
| Need cooldowns, `HUNT_COOLDOWN`, `SLEEP_COOLDOWN`, `WAKE_LOCK`, `GRAZE_TARGET` | Memories with expiry (SBL `setMemoryWithExpiry`) | Codec registered | BL F2.4 Produces |
| Trust per player (`PLAYER_REPUTATION`) | One capped integer per player, daily decay −10 | — | BL F2.6 Reputation; D286 |
| Owner, tame command, "stay" spot | One synced command value | Yes (spot) | BL F2.6 |
| Fight record (dominance ±10 %) | 24,000 ticks, newest replaces old | Yes (result + end time) | D524 |
| Parents' UUIDs on young | Permanent | Yes | BL F2.5 Young; JC3 B18.17 |
| Last player who hand-filled a feeder | Stored on feeder | — | D495 |
| Sleep offset (±500 ticks) | Rolled at hatch | Yes | D150 |
| Day count, day's hunger/thirst times, days without food/water | — | Yes | D441, D443, D467, D468 |
| Wounds and scars | 8 wounds + 8 scars | Yes | D485 |
| Stress meter | One integer | Yes | BL F2.4 |
| Egg: parents' mix, its drive | — | Yes | D71; D140 |

- Group membership is **not** saved: groups re-form after a restart (AIC herd layer table; PFC 4 fact 8).
- No individual recognition of other dinosaurs beyond group, family (parents' UUIDs) and leader.

**Status.** Planned (F2.4, F2.5, F2.6). Built today: herd groups (unsaved); `IS_HUNGRY` never clears (BL F2.4 defects).

**Ruled out / deferred.** Persisting group membership across restart: deferred until measured (PFC 5). Scent trails (D16).

**Not covered.** Memory of individual players beyond trust/ownership (no memory of who hurt it, no grudges by player). Memory of events (e.g. witnessed kills) other than danger place and fight record. Long-term episodic memory, memory capacity limits by species other than food/water spots. Memory of other animals' identities.

---

## 4. Personality and temperament

**Rule.**
- Species temperament ratings out of 10 (FS F2.0 Behaviour profile): aggression T. rex 7, raptor 7–9, Dilo 5–6, Trike 5–7, Brachio 1–2, Galli 1–3; intelligence 3–4, 6–8, 2–4, 1–2, 0.5–1, 2–3; group tendency and metabolism also rated. Species data has `intelligence_rating_min/max` (SD).
- Temperament class per species (topic 1).
- Per-individual differences come only from:
  - Genes (behaviour, need, stat genes; topic 9): aggression, intelligence, herd/pack size, tamability, Stress Tolerance, nocturnal (FS F2.0 How genes change behaviour).
  - Clone variation rolled at hatch: stats within `editing.variation_percent` ("set in the task plan"), size by gender weights, colours, morph (BL F1.5; FS F1.9). "Two unedited raptors differ a little in behaviour."
  - Abnormal behaviour (one at most, rolled at hatch from edit risk; D44): stresses easily (threshold −20), flipped day and night, loner (max group 1), more aggressive (+30 %, still warns).
  - Fixed sleep offset ±500 ticks (D150); breathing phase and rate a few % off (D360).
  - Dominance from age 0.5, size 0.3, aggression gene 0.2 (`dominance_weights`), plus fight record (D524).
  - Quirks (clucking, sound imitation, llama item carrying, llama spit), every 2–5 min, 50 % heredity (D171).
- Behaviour code reads derived values only, never the raw genome (BL F2.0 `BehaviourGenes`).

**Status.** Planned (F1.5, F2.0, F2.7).

**Ruled out.** Cocoa allergy quirk (FS F2.7). "Lower Threshold Stress" as special gene: became basic number gene Stress Tolerance (D173). Leader stat bonus (D486).

**Not covered.** Personality traits independent of genes (e.g. boldness, curiosity, sociability axes). How an individual's intelligence is chosen within the species min–max range. Personality that changes with experience (except dominance fight record, 1 day). Mood states beyond calm/aggressive and stress bands.

---

## 5. Needs

**Rule (FS F2.0 A healthy dinosaur, When needs fail; FS F2.4; BL F2.0, F2.4).**
- Needs in Beta: hunger, thirst, stamina and sleep, stress. Company is part of stress, not a bar (D52, D271).
- Four bands per need (pure `NeedBands`): satisfied, wants, urgent, harmful. Hunger and thirst lines 0.75 / 0.25 / 0; stamina 0.75 / 0.33 / 0.
- Rates (D258–D261, config): hunger full→empty 2 in-game days, thirst 1 day; stamina empty after 60 s running, full after 120 s at rest (240 s walking); one bite per 60 ticks.
- Maximums: hunger/thirst T. rex 80/70, raptor 27/23, Dilo 27/23, Galli ~40/~35, Trike 67/58, Brachio 160/140 (FS F2.4 Numbers).
- Need cooldown 5 min (6,000 ticks) after a meal or drink; urgent skips it (D160).
- Harmful: hunger 0 → 1 HP per 80 ticks (4 s), aggressive (raptor ~2.3 min, T. rex ~10 min); thirst 0 → 1 HP per 40 ticks (D104). Never attacks a fence for needs.
- Hungry (not starving) animal is short-tempered: warns sooner, attacks if player stays (D492).
- Stamina: chase ends at 0, hunt cooldown 120 s (proposal); new hunt needs stamina > 0.33; below a third no sprint except to flee, at 0 only walks (D525). Tired animal pants (D338).
- Sleep: windows per `activity_window` (D97, D98): T. rex 16,000–21,000 and 7,000–9,000; raptor 20,000–23,000 and 6,000–8,500; Dilo 2,000–5,000 and 8,000–10,000 (cathemeral); herbivores diurnal 16,000–24,000; nocturnal window 4,000–12,000 (D252). Shifted herbivore windows D182. Sleep needs dry ground, no threat in 10 × 5 × 10 box (checked every 20 ticks), not starving (<25 %). Drowsy 1/30 and rouse 1/240 per second in REST (AIC C12). Damage wakes: `WAKE_LOCK` 200 ticks, `SLEEP_COOLDOWN` 6,000–8,000 (damage only, D272). Full sleep = 60 % of own window total (D272). Lost sleep: contentment rest part ≤ 50, stamina regen halved, no stress (D105). Babies one extra nap and longer night sleep (D108). Animal sleeps where it is; herd spreads out and lies down where it stops.
- Stress: one saved integer, step 1,200 ticks offset by id; +2 per active cause (hungry, thirsty, alone); −5 per step with no cause; no drift; max 100; hysteresis 10; live-bait kill −20 (D161, D265). Alone = adult with no other adult of its species in its group (D271). Bands: calm < threshold−20, uneasy, stressed ≥ threshold (default 50 per species, no gender split, D88, D99). Stress 100 does no damage (D103). Stress Tolerance gene raises threshold. Breaking a feeder, nest block or eaten tree inside personal space raises stress (D498).
- Contentment (D100, D109, D110): score 0–100, weights hunger 20, thirst 20, rest 10, company 15, stress 15, health 10, safety 10; capped at lowest part + 50, at 30 if hunger or thirst is 0; bands content ≥ 70, uneasy ≥ 40, distressed; hysteresis 5. Effects: content growth × 1.10, regen × 1.25; distressed growth × 0.75, regen × 0.5. Readout only; never gates breeding, taming, aggression. Recomputed on change only.
- Day and night habit: daily routine tables per species (FS F2.0 healthy routines); call intervals (D101); herbivores no journeys from sunset.
- Healthy-state predicate used by GameTests only (BL F2.0).
- Fire: move away within a radius (value open), out of fire in body box (D322).
- Lysine contingency gene: reserve 3 days, coma, death 1 day later (D169).
- Far animals: one missed day counted max per load; no starving while no player near (D467).

**Status.** Planned (F2.0, F2.4). Today: hunger/thirst/stamina tick with defects (stamina max 0; `IS_HUNGRY` never clears; drinker dies day 3); stress and social do nothing; no fire reaction (FS F2.4 Today).

**Ruled out.** Enclosure space and block comfort as stress inputs (FS F2.0 Not in Beta). Overcrowding stress (D106; group splits instead). Shelter search before sleep (BL F2.0 Out; JC3 B17.28 Defer). Temperature need (D532 Candidate). Disease (Backlog). Lysine Pills (D170). Meal heals to full (JC3 B17.23 Drop). JC3 need pools and thresholds (B17.24, B17.25 Drop).

**Plan inconsistencies (as written).** FS F2.4 "Stress and company" says "Fed and in company −1" and "Alone becomes urgent after 3 in-game days"; FS F2.0, BL F2.4 and D265/D271 say −5 per step and alone counts from the first step.

**Not covered.** Boredom or enrichment need. Play as a need (play is an idle act). Hygiene. Need for space or territory. Need interactions beyond the listed (e.g. thirst lowering energy is stated without a number).

---

## 6. Social

**Rule (FS F2.0, F2.5; BL F2.5 parts A and B; HS spec `docs/superpowers/specs/2026-10-08-herd-movement-redesign.md`).**
- Groups: one species only, never mixed (D63). Sizes (min, range): T. rex 1 (1–2), raptor 3 (3–6), Dilo 1 (1–3), Trike 4 (4–6), Brachio 3 (3–5), Galli 6 (6–12). Herd/pack size genes scale min and max. Young do not count until adult (D246). Above max a group splits into two with own leaders; no crowding stress (D106). Gallimimus 20 is a test value.
- Leaders: one per group, highest dominance (age 0.5, size 0.3, aggression gene 0.2); leader chooses where group goes. Rank contest = threat display, no damage; challenge when a member passes leader by 10 % margin, cooldown 1,200–2,400 ticks; tie to leader; reload keeps leader. Fight record ±10 % for 1 day, half dominance below 30 % health (D524). Leader stat bonus Out (D486).
- Pack collapse: flee to safety, then top two contest (D151). Pack below minimum flees big threats; lone member seeks another pack else lonely.
- Herd travel: journeys every 2–5 min, 156–314 blocks, legs ≤ 24 blocks, target within 8 blocks of height; leader needs 75 % stamina; wedge ≤ 3 abreast, single file in corridors; leader waits ≤ 200 ticks; fenced herd picks targets inside paddock by bounded fill of 6,000 blocks (D40); herd water trip when leader thirst < 75 % (D273); members close up on arrival (D478); hungry pack journeys for prey, fed pack roams near leader (D56). Herd area radius √6 × graze square (Galli 14.4 blocks for 5). Graze spot 30–90 s. Slot spacing personal space + 2 open, + 1 tight; two herds step aside for each other.
- Calls: warn, gather, threaten; contact calls at species interval ±50 % jitter (T. rex 6,000 ticks, raptor and Galli 1,200, others 3,000); lonely halves the interval; babies call twice as often; staggered so no two mates call on one tick (BL F2.0 Ambient calls).
- Alarm spread: hurt member writes panic timer 100–199 ticks to members in 8 × 4 × 8 box; a startle on a flee species writes the herd alarm, herd flees as one; alarm reaches herbivores of other species within 8 blocks (flee species run, standing species face the threat) (D63).
- Herd while leader fights: herd moves a short way, waits, regroups; if threat comes toward herd, flee species' herd flees, standing species' herd stands (D485).
- Personal space radii (D165): T. rex 10, Brachio 10, Trike 8, Dilo 6, raptor 6, Galli 5 blocks (startles at 6). No home territory (D166).
- Play: two content young of one species chase each other with run clip (raptor pounce), no damage, no new clip, adults never join (D107).
- Young and parents: follow parent (SBL `FollowParent` box 8 × 4 × 8, stop at 3, stop following at 16); lab hatchling searches 16 blocks for an adult, else stays within 8 of hatch point; adults guard nest and young; eggs count as young (D219); player near young provokes at any seen distance; adults join a juvenile's fight within 10 ticks via per-level chunk event map (JC3 J9); baby of standing species retreats from larger predator within 8 blocks.
- Feeding together: dominance order within group, longest wait between groups (D57, D111); see topic 5/7.
- Greeting a mate (speak clip), keeping company; sentry by leader.

**Status.** Part A herd travel partly built (herd steps P1–P13 done and reviewed; P12c not built; playtest 6 pending) (BL F2.5 Starting point). Leaders by dominance, packs, nests: not working (FS F2.5 Today). Rest planned.

**Ruled out / deferred.** Turf wars, false eggs (Out). Home territory (D166). Mixed-species groups (D63). Leader stat bonus (D486). Alarm delay by distance (PFC 6 rejected). Width priority between herds (PFC 6 rejected). Coordinated herd flight with shared escape direction: lead lean "shared", deferred to playtest (PFC 7 Q3). Large-herd identity (50–100): lead leans "tail becomes own herd" and "one social herd with movement sub-groups", both after S-1 measurement (PFC 7 Q1, Q2). Travel coordination between groups: deferred (PFC 5).

**Not covered.** Relationships or bonds between specific individuals (friend/rival lists). Social learning. Mourning, grooming, display courtship detail. Inter-species social behaviour beyond alarms and predation. Rivalry persistence beyond the 1-day fight record.

---

## 7. Predation and combat

**Rule.**
- Prey choice: species data three lists, `prey_preferences` (clade → weight), `avoids`, `never_attacks` (D438). Score = food value ÷ target threat, × 1.5 young, × 1.5 below 30 % health, × 1.25 stray (D520). Players and villagers are prey. Only meat-eaters hunt (D390). Starving carnivore may take own species at card weight (T. rex 5 %), never its group or family (D62). Optional prey health ratio (default off; JC3 0.9) (BL F2.4).
- Pack: pack threat = sum of adults in leader's follow range, capped 4 × leader (D58); leader starts hunt, also when a member < 25 % hunger or half the adults want food (D522); member never starts/leads; slots leader 0°, ±60°, ±120°, 180°, radius 6, attack when all at slots or after 60 ticks, slots update every 20 ticks; two-rule ring prototype kept only if it removes code (D431); T. rex pair: one chases, one circles to 180°; Dilophosaurus group hunts together (D54); target change once per hunt after a herd alarm. Hunt end: member at 0 stamina leaves; pack ends when leader's chase ends, target lost, or < half members chase (D55).
- Approach styles: stalk at 0.5 speed beyond 8 blocks (walk clip, T. rex stalk clip), sprint at 8 or raptor pounce (D53, D59); stalk ends when seen (D521); ambush: hungry raptor or Dilo hides in cover by a path near water or feeder for 600–1,200 ticks, springs at prey within 6 blocks (D60).
- Hunt budgets: ≤ 6 reach tests per scan, retest every 40 ticks, 50–69 tick lockout after a hunt, hunt watchdog 200 ticks no progress → end and failed-target 600 ticks (D389); swallow small kill whole if target box ≤ 25 % of hunter height (never player/villager) (D535).
- Attack data (BL F2.1 part B): one `hit` marker per attack clip sets hit tick (bake fails without it); `attack_reach` from striking bone (jaw, horn, claw, tail tip) at hit tick (D335); targets inside reach and inside half the arc from body yaw, damage once each; start arc 90°, turn ≤ 30°/tick. No turning during sweep or stomp. Today every attack hits 20 ticks after start.
- Multipart hitboxes (D06, D158; HM): own part entities (MoreHitboxes design, no jar); square parts: head, neck chain, two torso parts, one per leg, tail chain; no arm or frill parts; counts Galli 12, T. rex 13, Trike 12, Brachio 17, raptor 12, Dilo 11; multipliers head × 1.5, neck × 1.25, torso/legs × 1.0, tail × 0.5; explosions find parts, typed queries return parent once; parts forward same `DamageSource`; one act per click on any part (D434); server truth from baked poses, no server GeckoLib posing, no client-reported boxes (D403); 4 parts past 64 blocks.
- Fight or flee: flee species flee with no warning (D218). Standing species: retreat if attacker threat > 2 × own (carnivores add group threat) (D13, D112). Re-check every 20 ticks with current health; break off below 30 % health while opponent above; Brachio, guarding parent, no-way-out fight on (D523). Defender does not follow past personal space.
- Warning display before attacking a player (topic 8). Bluff charge (D528): Trike, T. rex, raptor, Dilo; chance 1 − aggression ÷ 10; stops `attack_reach` + 2 short; never hurt/aggressive/guarding/hunting. Circling (D529): arc 30°–90° at `attack_reach` + 2 for attack cooldown 20–60 ticks; not Brachio.
- Charge (Triceratops ram): starts only ≥ 6 blocks, aims until within 15° or 15 ticks, warns, runs 7–9 s, path refresh 4–8 ticks (BL F2.6; ARC 2.2). Large species break logs only when charging.
- Dilophosaurus spit: needs target ≤ 10 blocks and 20 ticks LOS; fires at clip tick 7 (D505), 1.5 blocks/tick, aim rises 0.2 × distance; 4 damage, 600 ticks blindness, short nausea, poison with gene; water washes it off (D499); next spit 40 ticks; blind target gets a bite.
- Status effects on player: stomp and close T. rex roar slow ~2 s; each effect has a server switch (D499).
- Wounds and scars (D485): see topic 16.
- Mobs fear: roar scares passive mobs and villagers; villagers flee loose carnivores (D19).
- Fences: animals break only unpowered fences, 50 % per check within 10 blocks: all but Galli break Low Security; T. rex, Trike, Brachio also High Security (D536). Never driven by needs.
- Babies: no hunt activity, bite only, never target players (BL F2.1 Babies).

**Status.** Planned (F2.1 B, F2.4, F2.5 B, F2.6). Today: T. rex hunts only; six `canTarget` overrides drop parent result; one plain box per species, tails and neck tips cannot be hit (REC; BL F2.1 Today).

**Ruled out.** Knockdown and stumble (D527; need fall clips). Grab, shake, throw, carry prey; water ambush; diving for land species (D532 Candidate). Crouch before pounce: waits on clip (D53). Leader stat bonus (D486). Taming by stun (D486, D08). Size-linked hit/health from size alone (BL F1.5 Not in Beta). Client-reported hitboxes (D403). Arm and frill parts (HM). JC3 no-diet-filter hunting (B17.31 Drop). Carcass disease (D527 Candidate). Damage by animals to buildings other than fences (Candidate). Turf wars.

**Not covered.** Combo attacks or attack selection logic between several attack clips per species. Damage types beyond bite/claw/blunt wound kinds. Armour or defence by body part. Prey-specific hunting tactics beyond stalk/ambush/pack slots. Killing blow/finisher. Threat assessment beyond the threat-ratio test.

---

## 8. Taming and the player

**Rule (FS F2.0 Social life, F2.6; BL F2.6 Taming).**
- Only calm animals (stress < 20) gain trust; 100 trust tames (÷ tamability gene, floor 1/4 base). +1 per minute within 16 blocks; hand-feed +10 once per 2,400 ticks per animal, only at hunger ≤ 75 %; decay −10 per day (D163, D286). Feeder trust +2 for the last hand-filler, hopper fill none (D495).
- Sneaking player holding its food may enter personal space with no warning while stress < 20 (D287).
- Stressed animal (stress ≥ 20) refuses food, plays warning, gains a little stress; stressed carnivore may snap (D497).
- Commands: follow, stay, defend, go there (D496); one synced value cycled by owner use with action-bar message. Follow starts at 7, stops at 2, teleports beyond 18; runs to catch up with a gap between limits. Defend copies owner's last attacker or victim (vanilla tamable pattern). Stay: may walk to food/water then return, sleeps on spot.
- Owner safe; bond breaks on hunger or stress; owner safety ends above stress threshold.
- Tamed animal keeps species rhythm (sleeps in window, calls); item carrying quirk for tame animals (llama DNA).
- Packet checks: owner UUID = sender, distance inside follow range, one packet per player per tick.
- Server switches: `targeting.wild_target_players`, `targeting.tamed_attack_other_players`, both on (D488).
- Warnings (FS F2.6 table; D230): T. rex roar; raptor screech (own clip/sounds, only pack leader warns, members hold slots, player leaving makes whole pack drop target); Dilo intimidate display + hoot, then spit; Trike roar then ram wind-up and ram (snort sound); Brachio bellow then tail whip and stomp; Galli no warning, flees, alarm screech. Warning lasts clip length; player inside personal space gets warning at once, answer at clip end; leaving personal space during warning = no hit. Cooldown 200–400 ticks (10–20 s proposal); skipped after damage. Hunt of a mob attacks with no display. Aggressive mood: cooldown halved, standing species attacks outside personal space after a warning.
- Hatchling has no owner, wild (D17).
- Hover box readout for all players (topic 21).
- Species advancement "first tamed" (D493).
- BH.2 check: whether passive trust alone may tame (~200 min) (D433).

**Status.** Planned (F2.6). Today: taming does not work; `PLAYER_REPUTATION` never created; every species plays T. rex roar (FS F2.6 Today).

**Ruled out.** Taming by stun and calming food (D486; waits on guns D08). Owner on hatch without sneaking (BL F1.9 Not in Beta). JC3 10 % infant hand-feed taming (JC3 B19.17 Drop). Zero-stress taming rule (D163). Stolen egg hatching tame (ARC 3). Riding (D487, Backlog).

**Not covered.** Obedience chance or refusal of commands (beyond stress refusal of food). Training, command learning, whistles or command items. Multiple owners or sharing. What a tamed animal does autonomously beyond rhythm, follow/stay/defend/go-there (no jobs, no guarding a place, no fetching). Naming (hover box shows "the given name": Art list, but no rule). Loss of tame through neglect beyond stress/hunger break. Player threat displays toward the animal (intimidation by the player).

---

## 9. Genetics

**Rule (FS F1.5, F2.0 How genes change behaviour, F2.2, F2.7; BL F1.5, F2.5 Heredity, F2.7).**
- Gene model: each gene holds a percent change from species base; value = base × (1 + gene %) × growth factor × clone variation; one rebuild function `GenomeEffects.apply` at spawn, genome change, reload, growth step. Gene definitions are a Java registry in Beta (D30). Donor effects from the "Vanilla Animal DNA Effects" table; donor at 50 % share gives full value, linear below (G14); unsigned = plus (D66). Mob variants change colour only (D65). Villager DNA randomises every gene per use.
- Four groups, all must change the animal: core stats (health, regen, strength, defense, speed, size), needs (stomach, eat rate, thirst, energy), behaviour (aggression, intelligence, herd/pack size, tamability, Stress Tolerance, nocturnal), breeding and survival (fertility, clutch, gestation, immunity, underwater, heat resistance, jump).
- Special genes (7, slots 1 at 50 %, 2 at 75 %, 3 at 100 % DNA; D51): poison (every Dilo from hatch), gender swapping (one-gender group, commits day 8, done day 10), lysine contingency, camouflage (T. rex, raptor, Dilo), bioluminescence (looks only, one glow mask per species), hyper intelligence (doors, chests, dead-fence escape, +15 %; every raptor from hatch), thermal detection (T. rex, raptor, Dilo). Grant command `/projectnublar gene grant` for absent donors.
- Diet genes (grass, mushroom, sniffer torchflower +25 % regen), quirks, donor palette shifts.
- Editing gates (D115, D116, D133, D140, D223): clone 50 %, edit 70 %, gender sure 80 % (30 % random below), attack/defense edits 90 %, donors at 50/75/100 % (max 3); 2 edit slots per new drive, +1 per 3 clones hatched; slider ±10 % at 70 % DNA to ±30 % at 100 %. Server checks every edit packet.
- Risk (D225): s = donor share ÷ 50 %; incubation failure 25 % s² + 2 %/edit; abnormal behaviour 10 % s² + 1 %/edit; trade-off strength min(100 %, 20 % + 60 % s² + 5 %/edit). Five trade-off pairs (D45). Risk panel shows chances only.
- Heredity (D428, D429): number genes = parents' midpoint + roll as wide as parents' difference (vanilla horse form), then clone variation at hatch; clamp to edit limits; choice genes (special gene, morph, skin, colour layers, horn set, horn colour) from one random parent; quirks 50 % per carrying parent; risk behaviour from one parent at 50 %. Egg stores mix at laying (D71); syringe can sample it. Nublar × Sorna raptor: each look trait from a random parent (D249).
- Variation at hatch: stats within `editing.variation_percent` (set in task plan), size by gender weights, colours by palette (about 6 per layer, weighted, HSL ranges; random roll saturation 20–35, lightness 26–38), morph 5 % albino/melanistic as tints (D179).
- Looks: male/female textures; skin set by biome group with largest DNA share (tie → base set), any set at 100 % DNA (D180); raptor crest and quills rules (D248); Triceratops horn set and horn colour as choice genes (D290); colour edit per layer (hue, saturation, opacity, tint strength).
- Reading genes: Sequencer Isolated view (gene list, isolation by donor 100 %), Edit tab basic/advanced, risk panel, egg tooltip (species, donor mix, edits, failure or hatch chance, gender; no rolled traits); Debug Stick names abnormal behaviour; DNA from own dinosaurs via syringe (25–50 %), remains (50 %), egg sample (no harm), raw meat genome (D03, D04).

**Status.** Planned (F1.5 in M1 queue beside F1.4b; F2.7 in M2). Today: edit tab prototype; only gender and size change the animal; 15 of 21 genes have no reader; colours not saved; no server check (FS F1.5 Today; REC).

**Ruled out.** Gene editing by data pack (D30, Backlog). Gene mutation in the Sequencer and sibling-breeding mutation (Backlog). Hybrids (Backlog). Disease risk (Not in Beta). Scent gene (D48). Vision gene (D262). Growth-rate gene (REC G10). Incubator sex lever (D73). Morph textures (D179). JW looks, named raptors, Big/Little Eatie (D87; FS F2.2). Cocoa allergy, Lysine Pills (FS F2.7). Every young rolled at mating (BL F2.5 Not in Beta).

**Not covered.** Dominant/recessive or allele model (genes are continuous values plus choice picks). Linkage between genes. Visible inspection of a live animal's genome without sampling. Genetic disorders other than the 4 abnormal behaviours. Inbreeding effects. Spontaneous mutation in the wild.

---

## 10. Stats and growth

**Rule (FS F2.1; BL F2.1 part A; D11, D12, D154, D155, D485).**

| Stat | T. rex (card) | Raptor | Dilo | Galli | Trike | Brachio |
| --- | --- | --- | --- | --- | --- | --- |
| Health | 155 | 35 | 40 | 40 | 140 | 300 |
| Damage | 16 | 8 | 6 | 3 | 13 | 12 |
| Defense | 12 | 4 | 3 | 2 | 14 | 10 |
| Speed | 0.50 | 0.65 | 0.55 | 0.75 | 0.35 | 0.25 |
| Energy | 203 | 149 | 135 | 203 | 162 | 244 |
| Full size (days) | 45 | 29 | 31 | 31 | 47 | 57 |

- Five species use interim values until real cards (D12). T. rex extras: regen half a heart per 15 ticks, hunger 80, thirst 70.
- Growth smooth, no steps: age = growth clock − birth stamp over `growth_days` × 24,000; growth clock = game time + `skippedTicks` (counts nights skipped by sleep or `/time set`); serum/gene moves birth stamp; computed every 8 ticks; growth-step hook when size changes > 0.01 block. Health follows √growth (25 % grown → 50 % of the way); other stats linear; hatchling start values health 0.08, attack 0.08, speed 0.6 of adult (D485). Contentment changes rate (D109).
- Size: 1 m = 1 block; hatchling 8 %, infant 32 % of adult height (D155); T. rex adult 3.78–6 with gender weights; Trike 3.0 (scale 1.32), Brachio 12.5 (scale 1.61) interim (D11); female Dilo larger. One scale source: 26.2 `scale` attribute for box, parts, renderer (HM Growth). Young ≤ 0.5, adult > 0.75.
- No baby models; adult scales down (FS F2.1 Not in Beta).
- New animal starts at full `max_health` (D435). Attributes written on change only.
- Voice and footsteps scale with growth: voice volume 0.2–1.0, footstep volume 0.1–1.0, footstep pitch 2.5–1.0; hatchlings have own sounds (BL F2.1).

**Status.** Planned (F2.1). Today: placeholder stats; hatch spawns adult; four growth stages; hitbox does not grow (FS F2.1 Today; HM Growth "Code gap").

**Ruled out.** Baby models (D155). Leader stat bonus (D486). Live tuning command for scale and eye height (BL F2.1 Not in Beta). Growth-rate gene (REC G10). Size-linked damage/health beyond the D45 trade-off.

**Not covered.** Ageing past adult, old age, lifespan, death by age. Stat changes by experience or training. Elder/senior behaviour.

---

## 11. Breeding, eggs, nests, hatching, parental care

**Rule (FS F1.9, F2.0, F2.5; BL F1.9, F2.5 part B).**
- Mating gates: calm pair (both under stress threshold), nest or free laying spot in range, fertility roll, full health, no own young under half grown within 16 blocks (D72). Mate search: female polls every 40–79 ticks, rolls 1 in 20, nearest eligible opposite sex within 16 blocks, ≤ 6 path tests, approach ≤ 300 ticks; SBL `BreedWithPartner`. Gestation 24,000 ticks (D153), scaled by gene. No breeding cap (D20). `features.breeding` server switch (D29). Creative Breeding Wand and Birthing Wand.
- Nest: built from vanilla blocks of surroundings by a block tag per biome group (leaves in forest, sand in desert, gravel by water); size by egg class; reused; with `mobGriefing` off or no room, eggs on the ground (D152). Female plays nesting clip (T. rex, raptor) or an idle clip.
- Clutch and nest hatch (D79): T. rex 12–24 at 6 %, raptor 8–13 at 25 %, Dilo 12–24 at 16 %, Galli 15–30 at 15 %, Trike 15–25 at 11 %, Brachio 15–30 at 6 %. Nest egg waits 3 days then 60 s shake (D247); failed nest egg cracks, drops tissue, vanishes (D255). Sniffer DNA egg on moss hatches 15 % slower.
- Lab eggs: egg entity, pushable (D05); per-species egg models (D82); wobble ~4° every 30–90 s in Incubator, seeded so all clients see it with no packet (D81); placed egg shakes at once, 3 stages of 20 s, hatch 60 s after placing (D123); lab hatch 95 % small / 75 % large (D147); no room → retry every 5 s with action-bar message; egg hatches on chunk load if time passed; broken placed egg returns item with genome. Incubation 30 min all species (D130).
- Hatch rolls clone variation and risk behaviour; adds to drive clone count. Bred young 50/50 gender.
- Parental care: guarding nests, eggs, young (topic 6); parents attack player who breaks nest or egg at once (D498).
- Imprinting: none (hatchling wild; no owner on hatch).

**Status.** Planned (F1.9 in M1; F2.5 B). Today: right-clicking an incubated egg spawns an adult; breeding lays one egg sharing mother's genome (FS F1.9, F2.5 Today).

**Ruled out.** Nest model (D152). False eggs (Backlog). Nest bonus or bedding block that speeds hatch (Backlog). Breeding cap (D20). Every young rolled at mating. Scriptable breeding pipeline (BL F2.5 Not in Beta). Light that warms an egg outside an Incubator (D486). Incubator sex lever (D73). Live birth: only Mosasaurus, R1 (D538). Owner on hatch (D17).

**Not covered.** Imprinting on a player or parent. Feeding of young by parents. Teaching young. Egg turning or incubation by parents in the nest. Nest defence radius numbers beyond "sees a player near". Mate choice by traits or dominance.

---

## 12. Movement

**Rule (BL F2.1 part A, F2.5 part A; HM Movement; FS F2.0 Groups and movement).**
- Pathfinder: keep vanilla A* (`GroundPathNavigation`); "Do not write a pathfinder" (HS:151; PFC 2). Fix the arrival test (depends on width; 26.2 has it). Box-aware nodes across the whole body (`FenceAwareNodeEvaluator`, `BodyFit`). Sweep shortcut, symmetric footprint, wide-body start node (D387). Movement box from scaled torso and legs; spacing uses whole model (HM). Corner clearance as soft path cost; spine danger term in follower steering.
- Turning: hard turn gate, soft gate, anti-orbit guard; no turning on the spot: turn rate falls with ground speed, a standing animal turns only while legs step (turn clip or slow walk) (D346); driven from server turn intent.
- Acceleration (D525): rest to full speed Galli and raptor 6 ticks, Dilo 8, Trike and T. rex 20, Brachio 30; braking 2/3 of that; charge, pounce, startle keep own timing. Stamina gait limit (topic 5).
- Speeds: graze walk 0.6, leader graze 0.8, journey 0.8, catch-up 1.2 of base; ground speed quadratic in setting. Walk/run speeds per species open (D292, Pending).
- Step height `max(1, ceil(height ÷ 2) ÷ 2)` (Galli 1.0, Brachio 2.5); fence-like, > 1 block or gapped blocks set 0; slabs and carpets keep the step (D387). Slopes: body pose (topic 15). Jump gene; large dinosaurs cannot jump; strong jump edit clears 3-block fence, never 8-block.
- Water (D291, D382–D384): wade while depth ≤ 0.55 body height; Brachio wades while most of neck above; wade speed ~90 %; wadeable water cheaper on path, deeper water costs more (underwater gene scales); small animals go round deep water; swim with no vanilla bobbing; climb-out to dry ledge in 12 × 4 area, ≤ 6 path tests, kick up within 0.6 blocks, stops after 600 ticks; path retry near water with lower cost; drink while standing in water when very thirsty; hunter follows prey into shallows.
- Trees: per-species block filter pass/break/solid; Brachio, Trike, adult T. rex break leaves; Galli, raptor, Dilo pass; only movement box breaks, above growth cut-off; logs only when charging; `mobGriefing` off → pass leaves, logs solid (HM Tree decisions). Brachio stays in open ground.
- Herd spacing: capsule spacing with circle broad phase; chest rule in line; trail grows with column; view cones for separation and cohesion; ≤ 10 steering evaluations per herd per tick.
- Path budgets: `ai.path_budget_per_tick` 4 (estimate); node multiplier `min(1, cap ÷ (max(follow range, 16) × 16))`, cap 200; second new search in a tick after a failure returns "throttled"; ≤ 1 large-species path per herd per tick; `FallbackBudget` 2 grants per herd per tick, 60-tick member cooldown; per-search column cache; no search below world floor; bounded fill 6,000 for paddock targets.
- Stuck: window counter every 2 ticks, stuck at 60 counted ticks if trying ≥ 1/3; ladder rung tests 8 directions up to 8 steps, random between equal runs, skips hazards; last rung snaps to a clear spot (also near players); `ProgressMonitor` (40 ticks, 0.5 block) asks herd fallback path; node nudge only as a test fallback (D388); hazard escape from cactus, powder snow, fire at cost ≥ 8.
- Flight: Pteranodon is R1 package R02e; no flight design or tasks until clips exist (idle, walk, takeoff, flap, soar, land, dive, fall, air death) (D392, D484). Pointers: JC3 3.1.0 Ludodactylus take-off, landing scan, banking; IaF CE flight stamina (D434).
- Fully aquatic: Mosasaurus R02d, depth and steering note from PK Update 18 (D532).
- Climbing: only an unpowered wire acts as a ladder for any living entity (F26); hyper-intelligent escape over dead fence (D46).

**Status.** Herd movement partly built (P1–P13); rest planned (F2.1 A, F2.5 A). Today: large animal can path through 1-wide gap; no animal swims (sinks and drowns) (BL F2.1 Today).

**Ruled out / deferred.** Second pathfinder in any form (JPS, hierarchy, navmesh, D* Lite, etc.), crowd solvers ORCA/RVO, pathfinding off the game thread ("measure first"), nearest-k neighbour cap, lower guard rate far away, path budget charged on walk target, turn-rate formula (left to implementation) (PFC 6; BL BH.1 Out of scope). Leaves path cost 8 for desperate animal (D486). Presized visited-block mixin unless Brachio test shows lag (D70). Pending: D297 (charge budget by node limit), D298 (short path repair). Deferred until measured: spatial grid, goal field for fixed pen goals, steering cap scaling, node pooling, heading-change cost (PFC 5). Wall climbing: not in plan.

**Not covered.** Wall or tree climbing for any species. Gliding. Burrowing. Jump planning across gaps. Avoidance of steep drops beyond P12c (unbuilt cliff-edge code). Swimming steering for land species beyond climb-out.

---

## 13. Riding and camera

**Rule.**
- Riding: later, for Triceratops, Gallimimus and Brachiosaurus only; Backlog row; no design now (D487). A "ridden" animal fades its body pose to flat (BL F2.1 part C; placeholder mention only).
- Camera: screen shake only (D324, D395, D396, D489, D490): one shake level 0–1 per client; footstep/roar adds amount × (1 − d/range)²; falls to 0 in ~1 s; view moves by level² × smooth noise for roars; footstep is one short downward dip (~1° at feet of mid-size animal, settles ~0.4 s); max roll 4°, tilt 2.5° at level 1; never turns yaw/pitch; × vanilla Distortion Effects; `client.screen_shake` off switch; footsteps/stomps shake only grounded players; T. rex, Trike, Brachio only (D174); young: adults only (start value).
- HUD: hover box (topic 21); no other HUD for dinosaurs. Vehicles have their own seats and camera.

**Status.** Riding Backlog; shake Planned (F2.3).

**Ruled out.** Riding in Beta (D487). Worn gear (saddles) (ARC 3). Vehicle camera distance keys (BL F4.2 Not in Beta). Coloured light flash (D491, Backlog). Bloom/distortion/fog post effects (D355; ARC 3).

**Not covered.** Any riding control, mounted camera, third-person mount view, mounted combat, stamina for riding, rider HUD. Camera zoom-out for large animals. Cinematic camera.

---

## 14. Animation

**Rule (FS F2.3 Animation rules; BL F2.1 part B, F2.2 render cost, F2.3 procedural layers).**
- Runtime: GeckoLib 5 (pin 5.5.8 on both loaders, D412). Two controllers: movement (walk, run) and action (`dino_controller`); no-op secondary controller removed. Triggered animations and keyframe events. No GeckoLib additive mode (drops keyed bones' rest rotation) (D341).
- Pose state: server-owned synced animation id, start tick, loop flag; spawn data carries it (late joiner sees roar at elapsed time); death clip re-sent after chunk reload. Clip request fails if species lacks clip or current clip is exclusive; "start if not playing" and "restart"; hold clip stays on last frame until server clears. Clip events with name, tick, side; server events run from start tick (hit tick, spit release). Crossfade 4 ticks (JC3 J19).
- Bake: Gradle task bakes clip files into tables in the jar (bone positions, clip lengths, event and hit ticks, moved bones); hash check on join; golden test within 0.1 blocks; build fails when a clip is newer than its bake; static keyed bones removed (D336).
- State/speed binding: walk at ≥ 0.05, run at ≥ 0.2 blocks/tick (start values); `MovementGait` play rate follows ground speed (clamp 0.2–2.0); per-species walk/run speeds and switch open (D292); walk-to-run blend by speed on shared cycle phase through a bone updater, visual only, waits for D292 (D411); limp replaces walk below 30 % health (D92).
- Idle pool: weighted acts (stand 6, each clip variant 1, look at mate or still player 2, short wander 2, sit 1 with 3,600 cooldown, greet 1 with 1,200 cooldown, sentry leader, idle graze 2); never same clip twice in a row (D411); stress band scales weights (uneasy sit × 0.5 calls × 2; stressed sit × 0 calls × 3; D99); missing clip drops out of pool (BL F2.0).
- Code layers, in order (D333, D403): 1 clips, 2 head overlay (short head/neck/jaw/tail clips over walk and idle, own clip clock, fade, D341), 3 breathing sway (faster/deeper below 1/3 stamina, D338; per-animal phase and rate, D360; before leg IK, D342), 4 footfall bounce (light, D347), 5 body pose (server), 6 leg IK, 7 neck/tail bend (server), 8 head look (critically damped spring, weight curve over neck bones, per-species limits, double spring for heavy heads), 9 neck reach (drink, eat), 10 tail lag (damped spring per bone, chain lag growing to tip, keep-out of legs and ground via baked leg capsules).
- One layer runner: each layer weight 0–1 with fade, starts from clip pose each frame, writes bones once; nothing carries frame to frame; restart rule (first tick in view, > 16-block move, after weight 0, after > 10 ticks not run) (D397, D403); state stepped on client tick and evaluated by partial tick (D416). Control bone per model keys layer weight at exact times (D348); roar suppression 0.75 (T. rex 0.8).
- Interrupted blend starts from the pose on screen (ARC 2.2).
- Distance: head overlay, bounce, head look, neck reach, tail lag within 32 blocks; past 32 hold last pose; frame skip = distance ÷ 20 (÷ half largest box side for bodies > 2 blocks).
- Clip quality bar and clip check in unit tests (D344): no new seams, no poke-through, no flicker, no foot slide, loops end on first pose, bend budgets per joint; joint fix per model first (D332). Who makes clips: artist; agent placeholders only for upright feet-planted kinds (D331, D516).
- Clip lists per species: 2020 board list + Beta additions + T. rex card extras (startled, shake body, scratch, speak) on every species (FS F2.3).
- Eyelids exist as closed-eye texture layers for sleep and rest (Art list).

**Status.** Planned (F2.1 B, F2.2, F2.3). Today: no head turns, tail never lags; 7 clips with 0 bones; ~25 clips key an older rig; feet slide (shared body speeds); breathing sway adds to every clip with Galli amounts (BL F2.3 Today).

**Ruled out / deferred.** Turn lean (D337; Backlog; after leg IK; ARC start values roll × 0.8–1.3, limit 15–20°). Animation speed by body size (D14, parked/blocked). Blend spaces, weighted idle pools as AzureLib forms, neck reach to a target bone (needs new art), sockets, meshes (D403, D411). Crouch-then-leap (D53). Play clip (D107). Knockdown/stumble clips (D527). Baby model clips. Motion tables needing transition clips (PFC 6). Stride-warp on existing clips: deferred until A-5 sweep shows drift (PFC 5). Pending: Blockbench MCP export (D320), mcblend for artists (D321).

**Not covered.** Blinking or eyelid animation. Facial expression. Procedural ear/frill/crest motion. Look-at between herd mates beyond "look at mate" idle act. Motion matching. Ragdoll or physics bones.

---

## 15. Inverse kinematics

**Rule (BL F2.1 part B and C; HM Anti-clipping and IK; D334, D380, D381, D393, D403, D426).**
- Leg IK: client only, visual only. Keep CHAOS-branch FABRIK solver with knee limits, foot segment and step planner (credits per Mowzie's Mobs terms); rewrite the bone writer as rotation deltas in a GeckoLib bone updater (bones read-only) (D334). CHAOS tail part and `ServerLimb` left out.
- Update rates by distance (D393): ≤ 32 blocks full IK once per tick, lerped per frame; 32–48 every other tick; 48–64 leg root shift up/down to ground, no knee solve; > 64 none. IK weight by gait: full standing, less walking, 30 % running.
- Ground sampler (D381): block-top collision shape under each foot (slabs, stairs by facing, carpets, snow layers, farmland, fence posts, bed under water); 5 points per foot (centre + 4 corners), highest counts; starts at heightmap; unloaded chunk = no ground; replaces raycasts. Bake gives foot spot and leg length.
- Foot target = sampled ground + clip's foot lift (D403). Soft reach near full length, one ratio per species (D426). Target out of reach moves the target, never stretches the leg. Joint limits applied after each solver step; knee keeps its side and plane; straight-at-rest leg bends to species' knee side (unit tests). Legs freeze and feet pin when the animal stops.
- Body pose (D380, part C): server solves lift, pitch, roll each tick; syncs 3 quantised bytes on change; model and torso, neck, tail parts follow; leg parts do not. Biped lifts and rolls, never pitches; quadruped with 3–4 feet lifts, pitches, rolls. Caps: step up 0.35 × L × s, step down 0.9 × L × s, pitch ≤ 12°, roll ≤ 6° (two legs) or 8° (four); species can scale down (Brachio). Rate limits; with no support hold 0.75 s then fade flat; sleeping, dead, ridden or swimming fades flat in ~0.35 s. Re-solve only on move, turn, growth or sample cache expiry (10 ticks, offset per animal). Shows at every distance.
- Neck and tail bend: server tick, deterministic, within joint limits, synced bend-side byte; GeckoLib updater adds delta lerped by partial tick.
- Neck reach (drink/eat): neck base and head pitch add the snout-to-surface height difference within bend budgets.
- Debug view of foot samples, support, tilt, plus cost log.
- Head contact rule for eating and drinking (HM IK decisions).

**Status.** Planned (F2.1 B, C). CHAOS IK code exists on an old branch (HM CHAOS branch code status).

**Ruled out / pending.** Client per-frame solve (CHAOS) and server step planner (replaced). Client refinement of hit parts (HM). Pending: skip IK for animals not drawn last frame (D328). Turn lean (D337).

**Not covered.** Hand/arm IK (grabbing). Look-at IK for eyes. Spine IK on slopes beyond the body pose. IK during swimming. Foot placement on other entities.

---

## 16. Rendering and client performance

**Rule (BL F2.2, F2.3 Dino VFX, BH.1 Low-effects; Risk 8).**
- Gate: 20 Gallimimus on screen ≥ 30 fps minimum PC (Fast) and ≥ 60 fps recommended PC (Fancy); F2.3 all effects within 10 % of F2.2 baseline frame time; Dilo herd of 10 above PR baseline (PB). Targets are Mojang's published tiers, never the developer PC (D284).
- Level of detail: hold last pose beyond 32 blocks; keyframe frame skip by distance; part count 4 past 64 blocks; small-cube cut beyond 48 (D299, Pending; default skip no cubes); distance-switch gaps (D326, Pending). No LOD models.
- Culling: culling box from posed scaled body, under 204,800 blocks³ (Sodium); Brachio neck stays drawn when body off screen.
- Tracking range per species (proposal): 8 chunks Galli, raptor, Dilo; 10 T. rex, Trike; 12 Brachio (today all 10) (BL M0.B00).
- Texture layering: each genome's layers bake on the CPU into one texture → one model pass (D69; layer-baking design spec); tint lift 255 ÷ 195; until then cache per entity; overlay/glow passes use bone masks scanned from textures off render thread; glow via GeckoLib `AutoGlowingGeoLayer` `_glowmask.png`, one per species; one `RenderType` per texture, cached, no core shader, no `sortOnUpload` on opaque; no garbage per frame (exception D343: GeckoLib bone listener objects).
- Overlays (D366–D373): snow, blood (mouth, claws), sand, dirt, mud coats; coverage 0–1 per animal from synced state; 4 steps from a grey fill-order mask per species (body, mouth, claw); patchy, blend with skin (start strengths sand/dirt ~40 %, mud ~60 %, snow ~55–70 %, blood ~55 %); open sky needed for snow and rain wet (D408); wet skin darkens and dries in 20–60 s (D368); layer draws only when coverage > 0.
- Wounds and scars (D485): decal where each hit lands, kind by attack (bite, scratch, bruise), size from attacker's baked rest-pose part × growth (sword/axe 0.4, arrow 0.15 block), spread over cube faces, visible skin only, wraps round thin parts; ≤ 8 wounds (ninth replaces oldest) + ≤ 8 scars; fade as healed, gone at full health or after 1 day; scar permanent after ≥ 20 % max-health hit else fades over 7 days; server stores section, hit point in rest frame, direction, kind, size, rotation, tick; one small packet per new wound; client projects once; one quad per face on `entityTranslucent` decal atlas.
- Carcass ages in 4 tint steps (D526).
- Particles and effects (FS F2.3 matrix; D339–D360, D398–D410, D500–D504): roar spit and saliva, roar breath rings and mist, drink water strands, blood drips, plant bits, foggy breath, yawn/sneeze/snort, footprints (soft ground only), dust (agent sprites, tinted by vanilla block particle colour 30 % paler, by ground strength 1.5/0.5, at foot that landed, walk dust faint, fade near camera), body-impact dust, air trails, splash rings and ripples, Zzz and bubbles, spit glob and splash; effects start at body points (mouth points inside the mouth); bone position listener only on frames where an effect can start; effects within 32 blocks; long-lived particles update every 5th tick beyond 2 blocks and not out of view (D359); no server packet per effect.
- Low effects: client switches particles (all/reduced/none), screen shake, glow; Effects quality preset Low/Medium/High with cost labels (D356); particle switch may follow vanilla (D329, Pending).
- No-shader rule (D355, D69): glow is full-bright texture; no core shader; no post-processing (D491 backlog).

**Status.** Planned (F2.2, F2.3, BH.1). Today: 20 Galli 26–28 fps; 23 passes each; renderer builds layers from the first animal it sees; raptor draws base layer only; no dinosaur effect exists (BL F2.2, F2.3 Today).

**Ruled out.** Single-pass tint table with core shader (D69). Packed pattern sheet; pose replay for overlay passes (BL F2.2 Not in Beta). Bedrock-format particle runtime (ARC 3). Coloured light flash (D491). Dilophosaurus full-skin wound files (D485). Moving light source for bioluminescence (emissive layer only; BL F2.7).

**Not covered.** Instancing or batching across animals. GPU skinning. Impostors or billboards for far herds. Mesh LOD. Shadow handling. Hard per-frame budget for particle counts across a herd (only per-animal caps and fallbacks).

---

## 17. Server performance

**Rule (BL Global constraints, Risks 6–7, F2.4 cost, F2.5 part A, BH.1; PB; HM Performance budget).**
- Targets: one paddock of 20 animals < 25 ms server tick (half budget); 100 dinosaurs at 20 TPS (BH.1 Load B); Load A (20 Galli, 1 player, 300 other entities) 2–3 ms; Load B (100 dinos, 5 herds, 10 large, 3 players, 600 entities) 9–15 ms + repath spikes; herd AI for 20 under 1 ms average, under 5 ms any tick (estimates). Machine gate: four lab machines add < 2 ms tick, client keeps ≥ 90 % fps (D282).
- Method: compare with vanilla on own PC; F3 `Integrated server @ N/T ms` median of three readings; `/debug start/stop` for TPS gates (D284, D285). Peak gates: one method via `/tick query` P50/P95/P99 (D323, Pending). spark for per-system time (D417); JFR events with thresholds for machine, power, herd ticks (D415).
- Staggering: sensor first due time phased by entity id (not `scanRate`, not `onlyScanIf` on modulo); slow-work interval class (needs and stress 20, group join 40/200, grazing scan 40, water scan 60, fence sensor 100, reputation decay 24,000 ticks); due when (game time + id) mod interval = 0.
- Distance band (BH.1): 20-tick sensor sets band 0 (≤ 64 blocks), 1 (≤ 128), 2 (beyond); target, threat or fence contact forces band 0; sensor period `base + band × base`; idle `cooldownFor` grows with band; far animals still walk at full speed and needs change at normal rate. Alternative single far-distance rule open for task plan. Band gaps D326 Pending.
- Scan budgets: shared chunk-section cache or POI search, < 1,000 block reads per animal per second, < 0.1 ms, no aligned spike; section palette pre-check; feeder registry per level keyed by chunk; water sensor only while thirsty; search backoff doubling 20/40 → 600 ticks; change map wakes searches early; graze scan 16 columns within 12 blocks every 40 ticks, < 200 reads; fire check within the scan budget.
- Part scan: chunk-section part buckets (NeoForge `Level.getEntities` mixin; Fabric inject); index heals missed adds; padded query box; parts leave with owner.
- Server safety: level unload clears every per-level map; no static `Entity`/`Level`; no tick mixin on vanilla base classes except `Entity.collide` block filter and part-query mixins (return at first line for non-Nublar); heavy jobs (carcass drops, leaf-breaking charge, fence cascade) queue 8 units per tick per level.
- Fast-path switches per fast path: off switch, compare switch, JVM break property.
- Far-entity mods: pack guide lists Nublar animals as always ticking for ServerCore, DoesPotatoTick, NoTick; Async `synchronizedEntities` (D419, D425). No optimization-mod test matrix (D472).
- Timers: game time, clamp elapsed (e.g. 40 ticks); far paddock keeps needs, growth, breeding at normal rate (test at 200 blocks).
- Entity count: no per-area breeding cap (D20); herd size 20 is a test value, some species may get 50 or 100 (PFC 4); S-1 measurement of 6–12, 20, 50, 100 and five herds of 20 proposed (PFC 4).
- Rule for mod code: still things static geometry; one network object per power grid; work only on change.

**Status.** Planned (F2.4, F2.5, BH.1). Today estimates: block scans ~735,000 reads per tick at 100 dinos ≈ 22 ms, spikes ~440 ms; Load B ~28 ms + spikes; nobody has profiled 26.2 (BL F2.4 Today; BH.1).

**Ruled out / pending.** Pathfinding thread pool (measure first). Offline simulation of unloaded herds (PFC 6). Full dormancy (AIC C19). One random block per second for slow world jobs (Backlog). Pending D297, D298, D323, D326.

**Not covered.** A hard per-tick AI time budget with work deferral across ticks (budgets are counts, not milliseconds, except path budget). Simulation LOD that replaces AI with a cheaper model at distance (only slower sensors). Thread-parallel AI. Entity count caps for a park.

---

## 18. Data

**Rule (BL Global constraints Platform and data, M0.B00; SD; CR; D30, D362, D436, D465).**
- Species file `data/<ns>/species/<species>.json`, one per entity type, replaceable by data pack; blocks root, `stats`, `group`, `breeding`, `growth`, `behaviour`, `movement`, `look`, `diet`, `fossil`, `carried_over`; `_basis` notes; unknown key fails the file (load-condition keys allowed: `fabric:load_conditions`, `neoforge:conditions`). Keys (SD): clade, health, regen, attack, defense, speed (0.05–2.0), energy, hunger, thirst, group min/max, `dominance_weights` (sum 1), clutch min/max, hatch success (nest, lab), incubation minutes, growth days, base height (0.01–15), height range, young ratios, gender size weights, `activity_window`, `sleep_windows`, `shifted_sleep_windows`, `call_interval_ticks`, `stress_threshold`, `flee_or_stand` (flees/stands/stands_or_retreats/defends), `personal_space_radius`, intelligence min/max, `default_special_gene`, tracking range, `follow_range`, `view_cone_degrees`, `attack_reach`, walk/run/switch speeds, `egg_model`, `variants`, `diet`, `prey_preferences`, fossil period/depth/biomes/set/amber weight. Planned keys not yet in codec: `flee_list` (F2.6), `reach_band` (F2.4), `idle_weights` (F2.0), `risk_behaviours` (TOML, F1.5). BL F2.0 adds `idle_pool`, `look_at_player`; F2.3 mouth points; F2.5 acceleration time; D536 fence-break field.
- Validation: value rules after decode (`_min` ≤ `_max`, sizes 0.01–15, no negative stat, speeds in range, hatch 0–1, finite numbers); broken file logs one line naming the file and takes the mod's built-in file (D436); no-record species uses one fallback record with one log line. Key table lists reader package per key.
- Reload: `/reload` applies species changes; a group's capacity change reaches existing herds (fixed with F2.5, D437). Feature switch `features.breeding` needs restart.
- TOML: common, server (scan intervals, size caps, fast-path switches, processor), client (hover box, low effects, screen motion/contrast). Out-of-range numbers clamp; wrong type → default.
- Tags: diet item and block tags per species, food tiers (five tags: free 1, farmed 2.5, effort 5, premium 10, bale 45), `projectnublar:ground/loose`, `ground/soft`, `coats/sand|dirt|mud`, nest material per biome group, breakable leaves, bait (`projectnublar:bait`), plant matter, fossil biome groups. Other mods' blocks and items join through tags.
- Resource pack surface: every particle, sound event and block has a `projectnublar:` id; particle definitions in `particles/<id>.json` (D362); variant textures by path; sounds via `sounds.json`; plants use own models (D365); dust colour follows resource-pack block colour (D357).
- Not data-driven: behaviour logic (Java, AIC C2), gene definitions and effects (Java registry, D30), bake tables (in jar, no pack can override; HM), contentment formula and need bands (TOML, not per species).

**Status.** M0.B00 built and merged (species files, reload listener, validation, config); many keys "planned: <package>" (SD).

**Ruled out.** Datapack gene editing (D30, Backlog). Behaviour configs in JSON (AIC C2). Jupiter config library (IAF; own screen instead). Per-feature worldgen/herd/vehicle switches (D29).

**Not covered.** Data-driven activities, behaviours, perception channels or attack definitions. Per-species idle pool weights format (`idle_weights` format unsettled). Data-driven animation-to-state mapping. Pack-maker-added new species without code (entity types are Java-registered; a file names an existing entity type).

---

## 19. Network

**Rule.**
- Sync only what the renderer needs; 12 need floats stay on server (BL F2.1 Debug status).
- Dinosaur sync items: most urgent need + current activity, 2 bytes on change (debug status); contentment band 2 bits + worst two reasons 1 byte on change to tracking clients; exact numbers only to Debug Stick holder; stress band on change; pose state (anim id, start tick, loop flag) in spawn data; bend-side byte; body pose 3 quantised bytes on change; birth stamp once, `skippedTicks` change one 8-byte packet to all clients; synced `STAMINA` value (read by panting); new wound one small packet, wounds and scars sent on start-tracking; tame command one synced value; join sync sends species data projection (size, name, variants).
- Rules: no value that counts down every tick in synced entity data; sync an end time or flag once (JBP Performance; ARC 2.2). Shared animation state syncs start game time and flags, never per-tick angles (BL F1.10 Sync rules). Effects run on client from synced state and clip events, no packet per effect. Gameplay sounds start from server clip events; late joiners hear a roar at the synced tick with no sound packet.
- Packets validated on server (menu open, slot range, value range); payloads < 32,767 bytes C→S, < 1 MiB S→C. Command packets: owner UUID, distance, one per player per tick.
- Part entity IDs `parentId + i + 1` from a reserved block, set before tracking, never swapped while tracked. Bake table hash in network version check.
- Tracking range per species (topic 16).

**Status.** Planned (F2.0, F2.1, F2.3, F2.6). Today: debug status broadcast to all players (BL F2.1 Today).

**Ruled out.** Client-reported hit boxes (D403). Per-tick animation packets.

**Not covered.** Bandwidth budget per animal or per herd as a number. Delta compression or interest management beyond vanilla tracking range. Client-side prediction of dinosaur movement.

---

## 20. Spawning, despawn, persistence

**Rule.**
- Dinosaurs never spawn naturally; cloning is the only source (BL Global constraints; FS F2.1). Wild animals arise only from hatching (hatchling has no owner, D17) and from breeding in paddocks.
- `MobCategory.CREATURE` with `persistenceRequired` (BL F2.1). No despawn rule.
- `/summon` or spawn egg: species record from data, fallback record if none (Risk 1).
- Carcass decays after 24,000 ticks or when meat pool is empty (D156).
- Live bait animal is tagged and persistent (BL F3.3).
- Unloaded chunks: animals do not starve while no player near; one day counted per load (D467); eggs hatch on load if due; far paddocks keep normal rates when ticking.

**Status.** Planned (F2.1).

**Ruled out.** Natural spawning (global rule). Offline simulation (PFC 6).

**Not covered.** Wild populations, spawning in the world, migration, ecosystem balance. Escape consequences beyond breaking/climbing fences.

---

## 21. Progression and learning about a species

**Rule.**
- Advancements: lab chain (first fossil, amber, DNA tube, species at 50 % genome, edit, embryo, egg, hatch, fully upgraded machine; D137, D148); per species first hatched, first raised to adult, first tamed, no defeat step (D493); park (first paddock, feeder fill, live-bait hunt, Large Generator; D203).
- Knowledge unlocks inside the Sequencer: DNA % gates (clone 50, edit 70, gender 80, attack/defense 90), gene isolation by sequencing donors to 100 %, edit slots by clones hatched, skin set picks at 100 % DNA, mixed raptor looks after unlocking both sets (FS F1.4, F1.5, F2.2). Info card shows period and diet; clone stats (hatched, failed); "Skins 2/5" later, unlock rule open.
- Amber DNA stays unidentified until sequenced (D83).
- Learning a species' state: hover box for every player within 24 blocks after 5 ticks: name, mood face (content/uneasy/distressed), worst need icon(s) (hunger, thirst, tired, lonely, stressed, hurt, threatened), breeding line "Ready" or first failed gate (D149, D430). Visible body and voice cues per state and species (FS F2.0 "What the player can see"). Species page template with a stat box (fence height needed, fences it breaks) (BL F2.1).
- Player guide only: sculk sensors as escape alarms (BL F3.1).
- No first-species rule (D76); no endgame, Beta is a sandbox (D77).

**Status.** Planned (F1.12, F2.0, F2.1, F2.6, F3.4).

**Ruled out / backlog.** Tablet, tracking beacon, guide book, JEI (Backlog; D34, D494). Handheld status panel (JC3 B19.18 Defer). Control-room status board (D28). Park rating or milestone (D77). Bestiary (IAF "What stays out").

**Not covered.** In-game encyclopedia, discovery or observation unlocks, research that reveals behaviour, species knowledge earned by watching animals.

---

## 22. Debug and test tools

**Rule.**
- Debug Stick (creative or operator): action-bar readout "species · activity · worst need (band) · stress band", exact contentment score and parts, "healthy" predicate, abnormal behaviour name; toggle tight herd spacing; spacing message names distances (BL F2.0, F2.1, F2.5). Remove its chat output (BH.1).
- Commands: `/projectnublar debug roundtrip` (save/load diff, D391); `/projectnublar gene grant <player> <gene>`; machine commands (`machine turbo|rig|kit`); `/projectnublar regenfence`. Creative Breeding Wand and Birthing Wand.
- Visual debug: IK foot samples, support, tilt view and cost log (D381); `HerdDebugVisuals` (target and heading).
- GameTests in common code on both loaders for every package; CI runs both GameTest servers; F2.0 GameTests per ladder rung pair and need-band transitions; healthy-state test (6 Galli, 48 × 48, 3 days, sped-up clock) and per species; path tests compare bounding box with fixture blocks each tick (not `BodyFit`); real path-search counter in tests; herd structures `herd_arena`, `herd_track`.
- Client GameTests (Fabric) on a hidden desktop before each human playtest: item models, machine screens, each species spawns and ticks with a screenshot (D434 IF4).
- Unit tests: clip file test, clip check posing every clip with GeckoLib evaluation (D344), speed-sweep foot drift report, bend budgets, heredity spread (D429), `FeedingSpots`, `Contentment`, `BehaviourGenes`, solver guards, layer runner idempotence.
- Fast-path compare switches and JVM break properties; species key table test; asset reference test (IF2); release jars without GameTests (BH.2).
- Profiling: spark, JFR events, `/tick query` (pending D323).

**Status.** Partly built (herd GameTests, one raptor client test, Debug Stick basic); rest planned.

**Ruled out.** Activity-history recorder (PFC 6). Live scale/eye-height tuning command (BL F2.1). Optimization-mod test matrix (D472).

**Not covered.** An in-game AI inspector showing memories, sensor results and activity scores live. Perception cone visualisation. Replay or recording of AI decisions.

---

## 23. Sounds tied to behaviour

**Rule (FS F2.3 Sound rules, per-species tables; BL F2.3 Scope: sounds; D349–D352, D394, D405).**
- Each species has its own full set (~30 sounds, T. rex 53); events: roar/warning, calls (warn, gather, threaten, contact), nest, mating, hatchling, hurt, death, idle breath, eat, drink, sleep, yawn, sneeze, snort, footsteps. One shared carnivore eat sound allowed (D175). Sourced from Jurassic World Evolution 3; placeholders count as missing.
- Behaviour links: warning sounds per species (D230); contact calls at species interval, lonely halves, stressed × 3, uneasy × 2, none while asleep or in AVOID/FIGHT (BL F2.0); call at journey start; alarm call as flee starts; babies twice as often; hatchlings own sounds.
- T. rex action sounds started by code, not keyframes (D394): walk breath every 2–4 walk cycles, walk growl ~1 in 8 cycles, run breath every 2 run cycles, eat growl ≤ once per eat clip, idle growl at call rate while resting; attack breath missing. Other species later.
- Footsteps from GeckoLib keyframe events naming the foot (D409); herd footstep pool: 4 nearest per species voiced, others add to a herd level that makes voiced steps louder (D405).
- Pant breath sound at 0 % stamina (D338). Quirk sounds: cluck, imitated mob sound.
- Gameplay sounds start from server clip events (Dynamic FPS skips frames). Calls are game events (vibration listeners hear them).
- File rules: < 10 s not streamed; loudness target per class; true peak ≤ −1 dBFS; mono for positional (D349, D350). Pitch ± 0.2 random (1.5 hatchling) and random volume in code (D351). Subtitles for roars, calls, threat, hurt, death only (D352). Voice and footsteps scale with growth.

**Status.** Planned (F2.3). Today: only T. rex has sounds; every species plays the T. rex roar (defect); all 37 T. rex entries stream; real T. rex recordings blocked on artist (D91 Pending).

**Ruled out.** Per-creature breathing loop every 62 ticks (JC3 B16.15 Drop). Subtitles for footsteps, eating, breathing (D352).

**Not covered.** Sound-driven behaviour of dinosaurs toward each other beyond alarm and vibration hearing (e.g. calls that summon specific mates, call-and-answer). Dynamic music or ambience by park state. Occlusion or reverb.
