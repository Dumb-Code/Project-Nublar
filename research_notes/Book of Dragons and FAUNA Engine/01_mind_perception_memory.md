# What a dragon perceives, knows and remembers

Source audit of FAUNA Engine 1.3 and Book of Dragons 1.4.2 for Minecraft 1.21.1. Player-facing descriptions below are predictions from the supplied Java and data, not playtest observations. No web, build, install or runtime test. I skipped the packed `bookofdragons.core` and all licence and key checks. Java references give decompiler line numbers. In data citations, `species/` and `mind.json` are relative to `bod/data/bookofdragons/fauna/`. Timings are simulation ticks, with 24,000 ticks per in-game day (DayCycle.java:8).

Coverage check: 116 Java source units across the five packages, 151 numeric or trait-scaled leaves in 16 mind blocks, and 416 ordered relation entries across ten species and the template. Each relation selector, type, intensity and position in the list was checked against the local JSON.

## 1. System map and tick ownership

1. Book of Dragons maps each concrete dragon's type to its lower-case species ID and its FAUNA nature. The common body installs a noise listener and constructs the mind. The reload listeners install the species profiles and central tuning. A missing profile gets engine defaults. A name starting with an underscore is skipped, so the template is unused at runtime (DragonBase.java:93, DragonBase.java:285, DragonBase.java:377, DragonType.java:14, DragonType.java:28, DragonNatures.java:54, FaunaBase.java:607, FaunaBase.java:612, FaunaBase.java:774, LiberAnimalium.java:128, LiberAnimalium.java:131, SpeciesProfiles.java:32, SpeciesProfiles.java:67).
2. The common entity's server AI step ticks the mind, then checks absent players every 20 entity ticks. The ticker binds the animal's temperament, species and six stats, advances age by elapsed world time and staggers work by UUID modulo 20. Pausing or entering incapacitation collapses current action. Otherwise identity runs every tick, sight and reservoir refresh every 20, and knowledge, drive scoring, arbitration, behaviour/gaze, manoeuvres and routing every 2 or 8. Steering and actuation still run every active tick (FaunaBase.java:636, FaunaBase.java:647, FaunaTicker.java:75, FaunaTicker.java:92, FaunaTicker.java:117, FaunaTicker.java:156, MindClock.java:9).
3. KNOW cleans stale pair sessions, builds current wants and integrates sight, sounds and faculty events, hurts, kindness, touches, bucks, witnesses and rider urges in that order. It searches missing contacts, assesses approach, pressure, relation, alarm and social reward per contact, settles faculties, ages opinions, computes obedience and evicts live contacts. Drives score the result before a winner publishes signals and moves. This ordering lets new harm affect the next choice in the same think pass (FaunaTicker.java:216, Knowledge.java:617, Knowledge.java:740, Knowledge.java:1058, Knowledge.java:1493, Knowledge.java:1506, FaunaTicker.java:171).
4. All ten have Noises, Bedding, Territory, Larder and Places through the standard nature. Unrideable removes the buck pursuit. Speed Stinger uses that base, Hobgobbler also gets chest and beckon memory, and Terrible Terror gets beckons and pilfering. The other seven use standard. Data additions and capability checks can further change the pursuits. The engine's separate grazer recipe is unused by these ten (Natures.java:69, Natures.java:90, Natures.java:108, Natures.java:144, Nature.java:93, DragonNatures.java:24, DragonNatures.java:54, FaunaMind.java:200).

### Class inventory

Each row names a source unit, its responsibility and its named nested types, where present.

**sense**

- **HearingSense** — Determine range and signal strength per listener (HearingSense.java:8).
- **Perception** — Cache scan results and queue incoming events by type. Nested types include Seen (Perception.java:25).
- **SenseTuning** — Visual penalties, base sound ranges, delays and inbox sizes (SenseTuning.java:8).
- **SightSense** — Score bodies and items against the head direction and local light (SightSense.java:8).
- **TouchSense** — Convert damage into an immediate severity (TouchSense.java:6).

**know**

- **ActMemory** — Per-player counts of repeated and missed acts with elapsed-time decay (ActMemory.java:7).
- **Alarm** — Distance- and confidence-weighted danger, with a decaying peak (Alarm.java:6).
- **Beckons** — Remember or decline a short perch invitation (Beckons.java:8).
- **Bed** — A shelter location, score, origin and time with a tag codec. Nested types include Source (Bed.java:8).
- **Bedding** — Sample enclosure and remember a resting site or roost (Bedding.java:15).
- **Bend** — Convert temperament, harm, social history and current context into a relation (Bend.java:7).
- **BendTuning** — Thresholds for tolerance, retaliation and courtship record count (BendTuning.java:5).
- **Chests** — Keep recently opened container positions and the opening player. Nested types include Chest (Chests.java:12).
- **Company** — Weigh attraction and discomfort around known bodies. Nested types include Source (Company.java:10).
- **CompanyTuning** — Distances and weights for company (CompanyTuning.java:3).
- **Compliance** — Combine bodily and emotional demands with absence and bond (Compliance.java:6).
- **Courage** — Raise bravery and shorten fear when visible pack members are close (Courage.java:9).
- **Courtship** — Choose, remember and reward individual taming requests. Nested types include Act, Ask, Kept, Pay, Rite, TouchFace (Courtship.java:29).
- **CourtshipTuning** — Reward, refusal, repetition and stage thresholds (CourtshipTuning.java:5).
- **Crowding** — Body-width personal space and comfort distance (Crowding.java:5).
- **CrowdingTuning** — Trait-scaled spacing and approach settings (CrowdingTuning.java:5).
- **Demand** — Compare the burden of an order to compliance (Demand.java:5).
- **DriftEstimator** — Extrapolate a last position with bounded time and distance (DriftEstimator.java:5).
- **Faculty** — Extension point for early integration, late settlement and optional persistence (Faculty.java:5).
- **FacultyContext** — Read current stimuli, bodies, food, position estimates and sibling faculties (FacultyContext.java:14).
- **Herd** — Infer group heading, motion and flight from observed members (Herd.java:7).
- **Knowledge** — Build the animal's live model and reconcile its stored opinions. Nested types include Moment, Tempo (Knowledge.java:49).
- **KnowledgePass** — One integration pass's shared context and typed event selection (KnowledgePass.java:15).
- **KnowTuning** — Confidence, alarm, marks, noise, shelter and group constants (KnowTuning.java:6).
- **Larder** — Distinguish ground piles and offers and weigh nearby threatening bodies. Nested types include Morsel, Offer (Larder.java:17).
- **LarderTuning** — Sensitivity to nearby bodies around food (LarderTuning.java:5).
- **Manner** — Convert closing speed, retreat, crouch, gear and duration to pressure (Manner.java:6).
- **MannerTuning** — Weights and time constants for pressure (MannerTuning.java:6).
- **MemorySheet** — Bounds for active and archived social rows (MemorySheet.java:6).
- **Noises** — Accumulate unexplained sounds at their most recent location (Noises.java:7).
- **Obedience** — Track compliance, owner absence, alarm and order post (Obedience.java:9).
- **ObedienceTuning** — Order costs, bond thresholds and absence parameters (ObedienceTuning.java:6).
- **Packmates** — Estimate a pack centre from individual contacts (Packmates.java:10).
- **Pin** — Temporarily override one subject's reading (Pin.java:6).
- **Places** — Merge danger marks and remember recent confinement. Nested types include Mark (Places.java:17).
- **PositionEstimator** — Interface for guessing a contact's location (PositionEstimator.java:5).
- **Representation** — Live sensory history, estimate, pressure and reaction for one UUID (Representation.java:13).
- **SocialBook** — Store per-individual opinions, archive old ones and generalise by kind. Nested types include Lean, Memory, Opinion (SocialBook.java:20).
- **SocialBookTuning** — Social rates, betrayal costs and bond-level conversion (SocialBookTuning.java:6).
- **Territory** — Track claim, roost, displacement and exile (Territory.java:13).
- **Ties** — Score distance from social companions (Ties.java:8).
- **Urges** — Apply the owner's target or stand-down request (Urges.java:12).
- **Vouch** — Use a tame conspecific near a person to soften the person's alarm (Vouch.java:8).
- **Wants** — Current motives and interaction targets supplied by the mind. Nested types include Want (Wants.java:6).

**core**

- **ExpressionSpace** — Enumerate expression keys and suggest near matches (ExpressionSpace.java:15).
- **FaunaMind** — Own the animal's perception, knowledge, behaviour, movement and persistence. Nested types include AbilityReading, BedProbe (FaunaMind.java:97).
- **FaunaTicker** — Schedule phases and move information between them (FaunaTicker.java:25).
- **FaunaTuning** — Named schedule and movement constants, many compiled into literals at call sites (FaunaTuning.java:3).
- **Gaze** — Choose a subject for the head to follow and hold it for a period. Nested types include Hold (Gaze.java:14).
- **GazeTuning** — Timing and weights for looking at a subject (GazeTuning.java:3).
- **Legs** — Movement requests and reports of path failure (Legs.java:9).
- **MindClock** — Reconcile mind age with saved world tick (MindClock.java:5).
- **MindContext** — Expose the current animal's knowledge and needs to drive scoring (MindContext.java:28).
- **MindSheet** — Load and resolve central, species and individual tuning. Nested types include Entry, Loader, Scope (MindSheet.java:29).
- **MindValue** — Read one scalar, interpolated value or derived formula (MindValue.java:5).
- **PairKey** — Canonical identity of a two-animal interaction (PairKey.java:5).
- **PairSession** — Coordinate live two-party encounters, settlement and truce. Nested types include Settlement (PairSession.java:9).
- **Phase** — Scheduler's ordered phase identifiers (Phase.java:3).
- **Regard** — Evaluate a subject's importance to expressions and attention (Regard.java:13).
- **Seeds** — Deterministic draws from individual or pair identity (Seeds.java:5).
- **SeedsTuning** — Mixing constants for deterministic draws (SeedsTuning.java:3).
- **Verbs** — Turn the winning behaviour's requests into motion and engagement. Nested types include FleeLeg (Verbs.java:21).
- **Warnings** — Resolve the subject of a warning (Warnings.java:12).

**api**

- **AnimalHandle** — Contract between the world entity and the mind (AnimalHandle.java:21).
- **Armament** — Data describing the active weapon or ability (Armament.java:3).
- **Arms** — Optional combat capability (Arms.java:7).
- **Beckoned** — Player invitation stimulus (Beckoned.java:5).
- **Buck** — Rider and buck outcome (Buck.java:5).
- **Check** — One taming check with an engagement and conditions. Nested types include Engagement (Check.java:6).
- **Checks** — Registry of named taming checks (Checks.java:12).
- **ContainerOpened** — Player and container location event (ContainerOpened.java:6).
- **DayCycle** — Daily activity phase and individual offset. Nested types include Habit (DayCycle.java:7).
- **Delivery** — Origin and social weight of food or gift (Delivery.java:3).
- **ExpressionKey** — Names for body, drive, rung, beat, mode and pose expressions. Nested types include Body, Edge, Family (ExpressionKey.java:5).
- **Gullet** — Optional food, loot and carrying capability (Gullet.java:6).
- **Halter** — Taming, ownership, riding and command capability with wild fallback. Nested types include Roost, Wild (Halter.java:9).
- **HeardSound** — Sound type, position, source, distance and possible target (HeardSound.java:7).
- **Hurt** — Damage and the attacker's intended mark (Hurt.java:7).
- **Kind** — Entity type, tags and observer-relative species match (Kind.java:5).
- **Kindness** — Giver, delivery mode, desirability and relish (Kindness.java:6).
- **Ladder** — Ordered species checks and their matching criteria. Nested types include StageDef (Ladder.java:12).
- **MoveIntent** — Movement instruction delivered to the entity (MoveIntent.java:5).
- **MoveMode** — Medium of locomotion (MoveMode.java:3).
- **Order** — Keeper command identifiers (Order.java:3).
- **PoseFlag** — Body state flags, including observable startle and flight from danger (PoseFlag.java:3).
- **Relation** — Directional type and intensity with an optional sated response (Relation.java:5).
- **RelationType** — Vocabulary for threat, food, play and company (RelationType.java:3).
- **SensedBody** — World sample of another living body (SensedBody.java:8).
- **SensedItem** — Ground item or offer with provenance (SensedItem.java:7).
- **ShelterProbe** — Sample shelter geometry, roof, enclosure and safety. Nested types include Body, Reading (ShelterProbe.java:9).
- **Signals** — State passed from the mind to the body (Signals.java:3).
- **SoundKind** — Categories of incoming noise (SoundKind.java:3).
- **SpeciesProfile** — Decode and resolve a species' physical, sensory and social defaults. Nested types include Calls, DriveSet, Movement, RelationRule, Senses, Smoothing, Social, Taming (SpeciesProfile.java:22).
- **SpeciesProfiles** — Reload, index and expose species profiles (SpeciesProfiles.java:22).
- **Stance** — Rank competing stances (Stance.java:3).
- **TamingMatrix** — Preferences for particular items and actions (TamingMatrix.java:13).
- **Terrain** — Read local geometry, light and danger (Terrain.java:6).
- **Touch** — Hand action, duration and whether conditions fit. Nested types include Hand (Touch.java:6).
- **Urged** — Request to engage a target (Urged.java:6).
- **Valence** — Preference categories and their numeric weights (Valence.java:6).
- **Wings** — Optional airborne capability with a grounded fallback. Nested types include Grounded (Wings.java:7).
- **Witness** — Third party's record of a blow and its intended target (Witness.java:7).

**debug**

- **DriveAutopsy** — Explain sudden drops in selected drive scores (DriveAutopsy.java:23).
- **FaunaDebug** — Track observers and assemble an animal snapshot (FaunaDebug.java:37).
- **FaunaPoseCommand** — Operator command to force a nearby animal's pose. Nested types include Nearest (FaunaPoseCommand.java:23).
- **FaunaSnapshot** — Diagnostic state including known contacts and recent stimuli. Nested types include Known, Ping (FaunaSnapshot.java:11).
- **MindLog** — Log changes to standings, current drive and social rows (MindLog.java:10).
- **RescueLog** — Conditional rescue flight and grip diagnostics (RescueLog.java:7).
- **StimulusLog** — Bounded recent sound and damage history for debugging. Nested types include Entry (StimulusLog.java:13).
- **TameLog** — Development logging for courtship rewards and surprises (TameLog.java:7).
- **UrgeProbe** — Optional observer of a rider's urge. Nested types include Urge (UrgeProbe.java:8).

**Data and species activation**

- `mind.json` — central values in the sixteen blocks inventoried in §2. Species-level `mind` entries can override a central key (mind.json:knowledge, MindSheet.java:135, SpeciesProfiles.java:76).
- **_template** — authoring example, skipped by the loader (species/_template.json:habit.active, species/_template.json:relations).
- **deadly_nadder** — day profile, 41 ordered relation rules (species/deadly_nadder.json:habit.active, species/deadly_nadder.json:relations, DeadlynadderEntity.java:36).
- **gronckle** — day profile, 41 ordered relation rules (species/gronckle.json:habit.active, species/gronckle.json:relations, GronckleEntity.java:148).
- **hideous_zippleback** — night profile, 39 ordered relation rules (species/hideous_zippleback.json:habit.active, species/hideous_zippleback.json:relations, HideousZipplebackEntity.java:36).
- **hobgobbler** — day profile, 43 ordered relation rules (species/hobgobbler.json:habit.active, species/hobgobbler.json:relations, HobgobblerEntity.java:34).
- **monstrous_nightmare** — day profile, 42 ordered relation rules (species/monstrous_nightmare.json:habit.active, species/monstrous_nightmare.json:relations, MonstrousnightmareEntity.java:63).
- **nightfury** — night profile, 39 ordered relation rules (species/nightfury.json:habit.active, species/nightfury.json:relations, NightfuryEntity.java:70).
- **skrill** — day profile, 40 ordered relation rules (species/skrill.json:habit.active, species/skrill.json:relations, SkrillEntity.java:71).
- **speed_stinger** — night profile, 43 ordered relation rules (species/speed_stinger.json:habit.active, species/speed_stinger.json:relations, SpeedStingerEntity.java:94).
- **terrible_terror** — day profile, 44 ordered relation rules (species/terrible_terror.json:habit.active, species/terrible_terror.json:relations, TerribleTerrorEntity.java:34).
- **whispering_death** — night profile, 43 ordered relation rules (species/whispering_death.json:habit.active, species/whispering_death.json:relations, WhisperingDeathEntity.java:34).
- `fauna/data/faunaengine/tags/game_event/fauna_can_listen.json` — extends the vanilla warden event tag with the engine call (fauna/data/faunaengine/tags/game_event/fauna_can_listen.json:values, FaunaNoiseListener.java:136).
- `bod/data/bookofdragons/tags/entity_type/dragon_prey.json` — 45 listed selectors or entries (bod/data/bookofdragons/tags/entity_type/dragon_prey.json:values).
- `bod/data/bookofdragons/tags/entity_type/toys.json` — 9 listed selectors or entries (bod/data/bookofdragons/tags/entity_type/toys.json:values).
- `bod/data/bookofdragons/tags/entity_type/aquatic.json` — 163 listed selectors or entries (bod/data/bookofdragons/tags/entity_type/aquatic.json:values).
- `bod/data/bookofdragons/tags/entity_type/dragons.json` — 10 listed selectors or entries (bod/data/bookofdragons/tags/entity_type/dragons.json:values).

## 2. Mechanics

### Sight, hearing and touch

**Approaching a dragon.** A keeper can cross behind a dragon, crouch to reduce visibility, or approach a Deadly Nadder head-on through the narrow region shaded by its muzzle. Facing a dragon and standing just outside that blind spot can make the keeper *more* visible. Night Fury ignores the darkness term. Hideous Zippleback is active at night but still pays it. These are deterministic thresholds on one sample. The head direction, including head tracking, supplies the axis (inferred play consequences from FaunaBase.java:1031, SightSense.java:12, SightSense.java:81, species/deadly_nadder.json:senses.blindSpot, species/nightfury.json:senses.nightVision, species/hideous_zippleback.json:habit.active, species/hideous_zippleback.json:senses.nightVision).

- **Range and candidate selection.** Ground radius is in blocks. Multiply by 3 in air and by 0.25 asleep, cumulatively. Query a body-centred box, exclude self, dead bodies, creative/spectator players and incapacitated FAUNA animals. Score eye to eye with strict distance < radius. Body light is the greater of raw sky and block brightness at its block. Visual area is width × height. Scan records both hands' maximum menace, armour, leash, owner, possible prey giver, movement medium, peer expression and whether the other mob targets this observer (AnimalHandle.java:32, SpeciesProfile.java:404, SpeciesProfile.java:449, WorldSense.java:437, WorldSense.java:481, WorldSense.java:578, SensedBody.java:403).
- **Score.** Start at `1 − distance/radius`. Subtract angle, muzzle, darkness, smallness, 0.35 for a body in water and 0.45 for a sneaking body. Keep a body only if the result is positive and the ray is clear. Angles are degrees **off the head axis**, measured in 3D. Penalty is zero through the perfect angle, rises linearly to 1 at the larger of the configured peripheral angle and 1.25 × perfect. Within the central blind angle (capped at 0.6 × perfect) subtract up to 0.9, tapering linearly to zero at its edge. Without night vision subtract `0.8 × (1 − light/15)`; subtract `0.3 × (1 − clamp(area/1.08,0,1))` for smallness. Zero facing or coincident eyes have zero angular penalties (SightSense.java:12, SightSense.java:57, SightSense.java:77, SightSense.java:94, SightSense.java:107).
- **Occlusion.** Cheap score first, then cached head clearance from entity eye to sensor eye, then a visual ray from sensor eye to target eye. Visual rays ignore fluids, step through fences/gates by advancing 0.001 block beyond the hit block, stop after eight casts and reject distances over 128 blocks or paths through unloaded chunks. The collider ray for head clearance has different blocking rules. Open-sky brightness uses the sky layer directly for bodies, whereas dropped items use local raw brightness. Inferred: a roof matters more reliably than the time on the clock for the body-darkness term (WorldSense.java:92, WorldSense.java:101, WorldSense.java:131, WorldSense.java:170, WorldSense.java:448, WorldSense.java:473, WorldSense.java:519).
- **Items and offers.** The keeper can hold out an item or leave it on the ground. Positive-craving, dry drops outside the dragon's own hoard are tested at y + 0.25 using their own ray and fixed visual area 0.25. The nearest 16 qualifying drops survive; held offers and touch invitations are appended separately and require a visible holder. Food categories for dragons give favourite or hoard 1, special 0.66, general 0.33, other 0.12 and disliked 0. Dropped-food provenance and a leashed prey animal's holder allow attribution to a person (WorldSense.java:509, WorldSense.java:544, WorldSense.java:582, WorldSense.java:616, SightSense.java:37, Perception.java:59, DragonBase.java:348, DragonBase.java:365, Knowledge.java:1950).
- **Hearing.** The player can attract a glance from outside the viewing cone. Ordinary game events use a per-animal vibration listener on the server. Damage, death, firing/landing a projectile and explosions are combat (24 base blocks). Placement/change/destruction/activation of blocks and opening a container are construction (18). Steps, swim, elytra glide and mounting are locomotion (12). Eat, drink, entity interaction and finishing an item interaction are foraging (6). The engine's vocal event is 20, direct call 128 and directed roar 64. The event tag includes the warden listener tag and the engine call. A registered type still has to pass event validation. It is not a microphone for arbitrary audio playback (NoiseKind.java:10, NoiseKind.java:35, SenseTuning.java:21, FaunaNoiseListener.java:136, fauna/data/faunaengine/tags/game_event/fauna_can_listen.json:values).
- **Ear range.** `R = base × min(skill,2) × (1 − 0.6 × clamp(listener speed/0.25,0,1)) × kin`. Speed is blocks/tick using the full velocity vector. Kin is 0.1 for other same-species sounds and 1 for vocal, call or roar. Accept distance strictly below R, strength is `clamp(1 − distance/R,0,1)`. Ordinary subscription radius is ceil(24 × skill clamped to 1…2), at least 1. Travel takes max(1, ceil(distance/17)) ticks. A selected vibration occupies the travelling slot; its data can survive a save under `noise_listener`. Self, creative, spectator, vibration-dampening sources and crouched STEP are excluded. Anonymous events can pass. VOCAL requires a FAUNA body. Crouching silences a step, not a block break. Armour contributes to visible threat, with no armour term in hearing (HearingSense.java:12, HearingSense.java:25, SenseTuning.java:63, FaunaNoiseListener.java:56, FaunaNoiseListener.java:85, FaunaNoiseListener.java:123, FaunaNoiseListener.java:140, FaunaNoiseListener.java:165).
- **Which dragons actually send a long call.** Among the ten base profiles, only Speed Stinger lists direct CALL triggers: starting the pack, enmity or threat drive. Its ground hold is 54 ticks. The template has the same settings but is excluded by the loader; the other nine base profiles omit calls and default to an empty set. Calling requires an expired hold and Book of Dragons also tests paralysis. A directed ROAR follows a different path: a warning, rival display or shoo warning can name a subject. Ordinary VOCAL is different again: admitted idle, settled-idle or roar voices emit the engine game event, including the fallback roar. Treating 128 blocks as every dragon's ambient call range would overstate its hearing (species/speed_stinger.json:calls, species/speed_stinger.json:callHoldTicks, species/_template.json:calls, SpeciesProfiles.java:69, SpeciesProfile.java:257, FaunaBase.java:1909, FaunaBase.java:1967, DragonBase.java:562, FaunaMind.java:568, Warnings.java:13, FaunaSoundHelper.java:40, FaunaSoundHelper.java:115).
- **What a noise tells the animal.** Ordinary delivery uses current source position if available, or the emitting block centre, and prefers source over projectile owner. Call/roar have a separate immediate nearby-mind broadcast within 256/128 blocks before individual hearing gates. A same-species call or vocal announces the caller; a roar can identify another species and its intended target. A known unseen source gains a position fix with confidence raised to 0.8 if below that, even for a faint accepted sound. An unknown ordinary source remains a mystery. A wakeful mobile-headed listener glances for round(40 × strength) ticks if at least 6, except toward its vehicle. A heard player opening a container also posts the opening location (FaunaNoiseListener.java:169, FaunaBase.java:1234, FaunaBase.java:1926, FaunaBase.java:1945, HeardSound.java:16, Knowledge.java:736, Representation.java:598).
- **Other channels.** Damage locates the attacker without requiring sight; severity is damage divided by 25% of maximum health, saturated at 1, or 1 for nonpositive maximum health. A rider can be located by contact while carried; the estimate stops drifting. Intentional hand contact, gifts, commands and third-party violence have distinct event inputs. Terrain probes read shelter, fluid, light and confinement. No scent trail or smell-source field appears in the supplied perception pass; the “sniff” pursuit approaches a subject to solicit interaction (TouchSense.java:10, Knowledge.java:675, Representation.java:588, Perception.java:25, Knowledge.java:908, Urges.java:16, Bedding.java:35, Natures.java:78, FaunaTicker.java:53).

### From a sighting to a remembered individual

**After the keeper steps behind a wall, the dragon can look where the keeper was going. After a save, it can remember the keeper's treatment without knowing where to look.** The live tracker holds UUID, kind, static and current relation, last fix, velocity, visibility, reachability, presence, salience, alarm, pressure and cached visible properties. A new meeting restores a stored opinion, computes a kind prior, introduces fear or anger for a negative starting relation and applies a stored tolerance band. Each sense scan supplies a new serial. Velocity changes only on a fresh serial, but the intervening think passes refresh the visible contact's fix and retain peak salience (Knowledge.java:690, Knowledge.java:1556, Representation.java:13, Representation.java:520, Representation.java:562, FaunaMind.java:1595).

| State | Update and lifetime |
| --- | --- |
| Location confidence | Visible = 1. Hidden = last fix scale × exp(−age/40) through tick 80, then scale × exp(−2) × 80/age. A hit sets scale to 1. A failed search zeroes scale and presence. Salience keeps the strongest observed stimulus. Estimated displacement is velocity × min(age,40 ticks), capped to one base sight radius. Search starts after 80 ticks unseen, within 3 blocks of the estimate and with sight to mid-body height. Search fails after round(150 × bravery) qualifying ticks (Representation.java:283, Representation.java:462, Representation.java:598, Representation.java:662, Representation.java:672, DriftEstimator.java:12, Knowledge.java:1067, Knowledge.java:1839). |
| Tracker capacity | A hidden nonowner expires after age exceeds species forgetTicks × (1 + 9 × familiarity²), up to ten times baseline. Over capacity, remove eligible hidden nonowners from lowest salience × that same multiplier / ticks since first known. Visible contacts and owner are protected; these removals discard position, not the social row. Every 20 ticks a missing/creative/spectator player who is no longer visible is forgotten with the may-return flag. Nearby death forgets a player with that flag and an ordinary animal without it (Knowledge.java:2026, Knowledge.java:2037, Knowledge.java:1852, FaunaBase.java:636, FaunaWorldEvents.java:186). |
| Active opinion | Per UUID: like, fear and anger range −1…1, familiarity 0…1, bond grows up to 1,000; ritual distinguishes rivalry from ordinary attack. Negative fear × familiarity gives trust; negative anger gives forbearance. A full bond is level 10, level starts at 1, advances each 100 points and caps at 10. A normal note adds 0.05 familiarity; like and fear deltas shrink by (1 − 0.9 × familiarity). Positive gains against an existing negative like are commonly paid at one quarter. Each helper has its own rules: warming, a rite, or direct staging do not all pay that penalty (SocialBook.java:352, SocialBook.java:398, SocialBook.java:445, SocialBook.java:598, SocialBook.java:878, SocialBookTuning.java:58, Knowledge.java:245). |
| Working tier and archive | Each think pressures the working book toward 32, skipping positive-bond and still-tracked rows. Evict lowest familiarity, then lowest positive like + bond, then oldest stamp. Every 48,000 ticks check absence separately, protecting owner, bonded and tracked individuals. Familiarity ≥0.2 qualifies for storage, otherwise drop the row. Archive ceiling 100; evict least familiar, then least positive like + bond. No unconditional 32-row maximum. An archive read can return a worn copy, whereas a sighting or mutation thaws it; a live copy at least as familiar wins (SocialBook.java:117, SocialBook.java:150, SocialBook.java:184, SocialBook.java:220, SocialBook.java:318, SocialBook.java:531, MemorySheet.java:15, mind.json:memory). |
| Absence and grudges | On archival recall, positive fear and anger retain 0.85^days, unbanded negative like retains 0.95^days. Positive like, familiarity, bond, ritual, negative fear/anger and band-protected dislike survive this calculation. Days are elapsed ticks/24,000 from the last-seen stamp or archive fallback. This is lazy archive wear, not a universal daily subtraction from each loaded row. A tracked owner's like can recover at 0.08/2/1,200 per tick up to the relation's pack threshold. Calm habituation every 1,200 ticks at defaults adds 0.05 familiarity and eases fear/anger by 0.02 × (1 + 4 × positive like), with only 0.25 of an excess step taken below zero (SocialBook.java:140, SocialBook.java:170, SocialBook.java:449, SocialBook.java:471, SocialBook.java:589, Knowledge.java:563, Knowledge.java:1095, Knowledge.java:1444, SocialBookTuning.java:7, mind.json:memory). |
| Saved versus reconstructed | Entity NBT saves age and last world tick, reservoirs, opt-in faculty state, working opinions (`Social`), standings bands, bout decisions, kind lessons, archive, timestamps and age-pass time (`SocialBands`, `SocialBouts`, `SocialTaught`, `SocialKept`, `SocialSeen`, `SocialAged`), compliance and courtship. Old `Standings` migrate to fear/anger/ritual. `Climb` stores rung, an outstanding check, successful bucks and first-touch status; repetition/decline counts, pending sensory inboxes, live sightings, temporary fear/anger and a search in progress are outside this save path. The restored clock includes unloaded world ticks, without replaying events that nobody perceived (FaunaBase.java:3915, FaunaBase.java:3956, FaunaMind.java:1595, FaunaMind.java:1615, MindClock.java:9, SocialBook.java:626, SocialBook.java:697, SocialBook.java:753, SocialBook.java:848, Courtship.java:775, ActMemory.java:7). |

**How experience changes the next stranger.** Rules are ordered. A selector matches an exact registry ID, membership in an entity-type tag, or observer-relative same species (identical entity type). First match wins, intensity defaults to 1 and is clamped to 0…1. Unknown relation names are skipped, and no match returns IGNORES 0. An EATS rule can specify a sated type, but none of the eleven supplied relation arrays sets it. A rough-play urge stronger than hunger can turn prey into a play target. The species tables below preserve rule order, including overlaps between individual livestock and the prey tag (Kind.java:14, WorldSense.java:564, SpeciesProfile.java:197, SpeciesProfile.java:234, Relation.java:6, Bend.java:121).

On meeting a non-prey kind, sum the archived/generalised contributions and other known individuals of that type, excluding the current UUID. Positive like contributes like × familiarity to warmth. Negative like contributes its magnitude × familiarity split by positive fear's and anger's proportions, equally if neither dominates. Divide each channel by three acquaintances and saturate at 1. Net warmth can soften a stranger up to IGNORES when it would otherwise newly create PACK. Net hostility can seed fear, attacks or rivalry. Dropping an individual can add its contribution to the saved kind totals. **Inferred:** a keeper can inherit other players' bad first impressions, with no direct encounter between that keeper and dragon (Knowledge.java:1556, SocialBook.java:58, SocialBook.java:101, SocialBook.java:253, SocialBook.java:684, Bend.java:180, mind.json:social.kind_acquaintances).

**How one animal changes its answer.** Live feeling = signed stored feeling + temporary stir, clamped to −1…1. The larger positive feeling chooses fear or attack/ritual rivalry (fear wins a tie); below 0.005 return to the species prior. Like can take a hostile contact through uncomfortable, ignore and pack. First threshold = clamp(intensity,0.2,0.5); pack threshold for hostile kinds = min(first + 0.5 × intensity,0.8) + intensity × reserve. Ignore is the midpoint of first and pack, capped at 0.8. A previous band gets 0.1 slack on the way down. Nonhostile kinds can become PACK at the simpler threshold. Peaceful difficulty maps player-directed attack, rivalry or predation to fear. Calm time, contact with tames and grace after backing away can therefore change reactions without overwriting a species rule (Knowledge.java:193, Knowledge.java:206, Knowledge.java:1237, Knowledge.java:1579, Bend.java:48, Bend.java:68, Bend.java:136, Bend.java:172, BendTuning.java:6).


### Pressure, alarm and courage

**A keeper can make a dragon more wary without hitting it.** The animal observes closing velocity along the line to its own body. Below 0.05 blocks/tick it does not count as approach; above that, approach is speed/0.36 capped at 1. Bearing = 0.15 + 0.85 × approach², multiplied by 0.35 while crouching. The highest menace in either hand counts: sword, axe or trident 0.5, shield 0.25, other nonempty item 0.15. Armour is 0.3 × clamp(armour points/20). Combine the largest of bearing, item and armour with 0.4 × the other two, capped at 1. Persistent pressure rises while advancing, unwinds on retreat and falls more slowly if still armed or occupying the animal's space. Baseline pressure half-life is 80 ticks, modified by nervousness; charge rate is 1/160 per tick before weighting (Manner.java:12, Manner.java:30, Manner.java:44, Manner.java:66, MannerTuning.java:13, WorldSense.java:461, WorldSense.java:578, WorldSense.java:621).

Guardedness = 0.6 × (1 − sympathy) + 0.4 × nervousness; space is max(1 block, width) × 3…8 by guardedness, huddle is that width × (1 + 0.25…1.75). Penetration pressure scales as depth² × manner × confidence. A trusted person can be approached as close as 4 blocks for solicitation. Pressing through a warning, lingering inside it, a directed challenge, a rebuff or confinement can charge a fear/anger response. Enclosure also sours like by up to 0.00008333/tick, modulated by owner bond and goodwill. An offered food or prey and a tame conspecific within 6 blocks of the person can shade alarm, using the stronger reassurance rather than their sum. Vouch uses an estimated position and sympathy; it does not require that the person own the tame animal (Crowding.java:9, Crowding.java:30, Crowding.java:43, Knowledge.java:1187, Knowledge.java:1227, Knowledge.java:1382, Knowledge.java:1917, Vouch.java:12).

**Alarm is about someone.** For a negative relation, spike = intensity × confidence^0.75 × nearness × manner gain × (1 − shade), clamped 0…1. Nearness = 1/(1 + (distance/effective reach)²). Normalised manner above neutral scales reach from 1 to 2 times the sight radius and gain from 1 to 1.8. The envelope retains the larger of the latest spike and the previous peak after decay. Alarm's base half-life is 400 × (0.6 + 0.8 × nervousness) = 240…560 ticks. Anger stir's is 1,200 × (0.6 + 0.8 × aggression) = 720…1,680 ticks. Fear falls faster with nearby allies. The retention over Δ ticks is 0.5^(Δ/half-life). In a corner, up to 5% of current fear transfers toward anger per think against a nonowner. The separately stored learned share is not subject to that short half-life (Alarm.java:14, Alarm.java:38, Manner.java:90, Knowledge.java:229, Knowledge.java:399, Knowledge.java:1091, Knowledge.java:1401, KnowTuning.java:75).

**A dragon can bolt after its pack starts running, or stand firmer because the pack is near.** It publishes STARTLED at a spike ≥0.5 or during a 20-tick surprise. Surprise requires 100 ticks settling in, a newly visible player or negative kind, and little prior confidence about where it would appear. Closeness uses an 8-block ring beyond half the observer's width; own household scales surprise to 0.2; trust suppresses it. A direct blow can also surprise. The neighbour counts recent STARTLED observations within 30 ticks among known nonplayer PACK contacts (household restriction if owned). If their fraction is ≥0.34 **and** their mean horizontal motion reaches 0.05 blocks/tick, it adds that fraction to its threat store and projects a flee threat 24 blocks opposite the mean. The denominator includes remembered pack contacts. There is no copied attacker UUID in that transmission. Inferred: three running mates among ten do not trigger this term; four can, provided their headings do not cancel (Knowledge.java:427, Knowledge.java:460, Knowledge.java:624, Knowledge.java:690, FaunaMind.java:388, FaunaMind.java:405, Representation.java:558, Herd.java:36, ThreatDrive.java:66, ThreatDrive.java:121).

Conversely count only *visible*, nonplayer PACK contacts within 16 blocks for courage. Lift = 0.6 × sympathy × count/(count + 2); courage = bravery + (1 − bravery) × lift. Visible owner's bond adds a further (1 − courage) × 0.6 × bond/1,000. The kin-only fear decay exponent is multiplied by 1 + 1.6 × lift. Two companions give half the asymptotic kin benefit. The label PACK comes from the individual relationship, so an accepted non-kin animal can qualify. Courage influences threat threshold and the share of a wound expressed as anger. These are local observations, not a global courage broadcast (Courage.java:13, Courage.java:29, Knowledge.java:365, Knowledge.java:410, Knowledge.java:1102, ThreatDrive.java:55).

### What one player's acts change

| What the keeper does or sees | Attribution and consequences |
| --- | --- |
| Feeds by hand, drops food, provides live prey, gives a gift | Delivery shares are 1, 0.5, 2 and 1 respectively. Direct dragon feeding identifies the player; eating a drop can credit its giver, and a kill of supplied prey can credit its provider. Wild, tameable animals use the species check pool. An unsupported delivery can record only the time of feeding. Meals use hunger and craving and multiply by relish (favourite 1.5, special 2). Accepted gifts use their own liking base 0.16 rather than meal 0.05. For an owned animal the keeper path can build bond. Otherwise ordinary kindness yields up to 0.08 × delivery share × introduction, eases fear by half the gain, and adds 0.05 familiarity, provided the giver did not just strike it (Delivery.java:3, FeedingInteractionHandler.java:43, FaunaBase.java:2306, FaunaBase.java:2347, FaunaWorldEvents.java:169, Knowledge.java:849, SocialBook.java:367, DragonBase.java:348, mind.json:acts). |
| Holds out a hand or strokes the animal | Hand identity, item/pose fit and held ticks matter. A click during play can count as a catch, a hated groom can be an intrusion, insufficient hold time can do nothing, and a stroke from a non-pack contact can be rebuffed. Intrusion adds 1/3 pressure by default. Accepted touch primarily earns familiarity with a base 0.2, rather than an automatic increment of like. Keeper petting, first trust and a tag victory take separate paths. Whispering Death's touch stage names a brush tag, whereas Skrill hates grooming and has no touch stage (PettingComponent.java:121, TamingInteractionHandler.java:67, Knowledge.java:908, Courtship.java:517, Courtship.java:658, Courtship.java:834, CourtshipTuning.java:5, species/whispering_death.json:taming.stages, species/skrill.json:taming.matrix). |
| Hits the animal | A hit aimed at it gets full blame; in a stray blow keep (1 − goodwill toward striker) × (1 − anger toward intended mark). For a player or other source with no mark, the code assumes intent. A recognised spar follows a different path. Fight share takes average courage/aggression against 0.5 (0.4 cornered), rising across ±0.1, then scales by 0.35 + 0.65 × health fraction. Anger gets severity × share; fear gets severity × (1 − share + share × missing health fraction) × nerve gain. Half of the blow is learned by default, the rest is stir. Betrayal cost uses the greater of wound fraction × min(1, wound fraction/0.25) and 0.25 × min(1, damage/8)², with a 0.03 courtship floor before the attribution multiplier. A settled household contest can waive learning and betrayal. A fresh hit blocks courtship payment for 100 ticks (Hurt.java:16, FaunaWorldEvents.java:259, TouchSense.java:10, Knowledge.java:241, Knowledge.java:768, Knowledge.java:817, Bend.java:11, Bend.java:27, SocialBookTuning.java:46, mind.json:acts.blow, mind.json:taming.careful_ticks). |
| Hurts an ally or defends the dragon | Observers get victim, attacker, intended mark, location and damage/victim max health. Witness acceptance tests clear head, clear visual ray and **base** sight radius; no cone, size, light or sleep multiplier. A cared-for victim is PACK or has like >0.5. Excluding a recognised spar, a deliberate strike on a friend bends the answer to RIVAL for same species or ATTACKS otherwise, with intensity at least min(1,0.4 + severity). Witness learning is 0.25 of defended intensity; an accidental strike instead learns a fraction of attributed anger. A player striking a known enemy can earn DEFEND credit when the species recognises it (base 0.15 × severity before modifiers); a shared hunt has a separate branch. A trusted owner at bond level ≥6 can draw the animal to their side unless ordered STAY. A witnessed kill uses a distinct collider-LOS event before nearby minds forget the dead. No permanent dated witness-event list exists in the social save (FaunaWorldEvents.java:186, FaunaWorldEvents.java:207, Perception.java:130, Knowledge.java:469, Knowledge.java:1001, Knowledge.java:1645, Knowledge.java:1805, Knowledge.java:1830, Bend.java:148, SocialBook.java:626). |
| Sits on or rides a dragon | A mount request has a species stage and rideability gate. Surviving enough buck outcomes advances that player's ceremony; failures can eject. Default target 1…3 successes from mean aggression/dominance. Independently, a tamed body credits each player passenger once every 1,200 entity ticks via RIDE, base 0.018, steady payment with no repeated-act discount. It does not check distance travelled in this branch. Natures and stages distinguish the seven standard dragons from the three unrideables (Knowledge.java:981, Courtship.java:497, Courtship.java:748, FaunaBase.java:2933, FaunaBase.java:4684, Knowledge.java:324, DragonNatures.java:54, mind.json:acts.ride). |
| Gives space, spends time nearby, helps repeatedly | A wild courter can gain company credit when visible **or** estimated within 16 blocks, calm and neither walled in nor recently struck. Familiarity grows toward its temperament line over 15…30 minutes, fear damps gain, following doubles it. Familiarity threshold interpolates 0.25…1.1 by comfort and clamps to 0.3…0.95. Comfort = (dominance + nervousness + 1 − sympathy)/3. The animal can recognise backing off, care, rest, a walk, play or spar through separate checks. A positive-bond keeper slowly becomes forgiven while tracked; a meal alone does not immediately undo betrayal (Knowledge.java:170, Knowledge.java:490, Knowledge.java:563, Knowledge.java:1331, Knowledge.java:1416, Courtship.java:686, Courtship.java:714, SocialBook.java:352). |

**Reward calculation.** For a qualifying act, raw payment = base × units × trait weight × desire factor × repetition factor × fear factor × pace. Weight interpolates 0.4…1.5; e.g. food by sympathy and low aggression, defence by low bravery, touch by sympathy, gift by mean energy/sympathy. Desire factor = 0.5 + 0.5 × want; a recognised request normally sets want to 1 and an unsolicited act to 0, with special handling for DEFEND. Repetition count halves every 1,200 ticks for courtship (6,000 for keeping); retained payment is 0.65^effective count. Fear factor = 1 − 0.5 × positive fear. Familiarity-only acts run at 0.35 pace and require acceptance. Diminish further toward 0.25 as existing like/familiarity approaches 1. A liking act can also pay 0.6 of payment toward familiarity. Satiated acts can still soothe without paying. Keeper bond requires positive like and a tolerated relation, then gains 105 × payment × pre-payment familiarity. The 16-entry setting limits the courtship **rung map** by dropping a lowest rung, distinct from both memory tiers (Courtship.java:554, Courtship.java:609, Courtship.java:658, Courtship.java:678, Courtship.java:706, Courtship.java:757, ActMemory.java:17, Knowledge.java:324, SocialBook.java:379, mind.json:taming, mind.json:bend.remembered_individuals).

**Learned is a fraction, not a fourth emotion.** Surprise, continued pressure and direct blows split additions into temporary stir and stored feeling at 0.1, 0.25 and 0.5 respectively; a witness has its own 0.25 rule described above. A lost fight can add fear and negative like at half that amount; a win clears positive stored fear and can reset negative like. The standing decision can remain effective for 168,000 ticks. Inferred: an animal can return after cooling down, recognise its attacker, and still react differently from a newly spawned animal of the same species (Knowledge.java:229, Knowledge.java:414, Knowledge.java:432, Knowledge.java:823, Knowledge.java:1039, Knowledge.java:1722, Knowledge.java:1750, mind.json:acts).

**Commands after an absence.** A bonded animal can become less responsive without losing bond points. Starting ceiling = 0.15 + 0.15 × steadiness + 0.1 − sympathy; earned bond interpolates toward 1, estrangement suppresses it. Multiply by the hunger, fatigue, fear and anger wear factors, then by 0.5^(ticks absent / (12,000 × bond level^1.5)). Remembered owner confidence can keep refreshing last-sensed time. STAY costs 0.1 + 0.4 × worst alarm, FOLLOW costs 0.1 + 0.5 × owner-site danger × (1 − bravery), FREE costs zero. Saved compliance timestamps and post are distinct from the owner's stored opinion (Knowledge.java:1511, Obedience.java:26, Obedience.java:57, Obedience.java:125, Compliance.java:10, Demand.java:9, mind.json:obedience).

### Place, food, shelter and time

- **An animal investigates a sound without knowing a culprit.** Unknown noises accumulate at the most recent location, with meal noises counted separately. Identified but hidden sources of qualifying activity can also contribute. After 100 quiet ticks, shed 0.025 count per tick and decrease meal count proportionally. An unreachable investigation suppresses repeated noise at that place while it keeps sounding, and drops the suppression after 100 quiet ticks. This faculty has no save override (Noises.java:25, Noises.java:47, Noises.java:61, Noises.java:90, Faculty.java:14).
- **A place can feel dangerous after the attacker leaves.** Heard combat adds strength × 0.03…0.15 according to nervousness. Unattributed injury or a partly excused stray blow also marks a spot. Route scoring adds 8 × local danger; an unreachable route can itself create a 0.5-severity mark (FaunaMind.java:321). Marks within 3 blocks merge up to severity 1; keep eight, displacing the weakest. Danger takes the worst nearby mark within 6 blocks and fades linearly over 6,000 ticks. Mark coordinates, severity and time save; the distinct 3,000-tick confinement boundary does not share that list. Inferred: a fight on the other side of a fence can influence a future route without teaching a specific grudge (Places.java:38, Places.java:54, Places.java:85, Places.java:125, Places.java:138, Places.java:173, Knowledge.java:774, Knowledge.java:799).
- **Food feels less accessible under a threatening body.** Larder filters refused offers, groups ground items into local piles and evaluates the strongest nearby body's contribution from squared penetration, social regard and remembered presence. Guardedness weights that reading from 0.45…0.9. The eight-entry snub cache gives each snubbed item a 6,000-tick timeout. Live offers and piles are rebuilt by the faculty. A Hobgobbler can remember up to four chest tops from heard player openings. New openings refresh a location; later feeding by its opener removes it, appeal halves every 1,200 ticks and entries expire after 24,000. Chest location, opener UUID and tick are saved. Terrible Terror's pilfer pursuit does not give it this chest memory (Larder.java:33, Larder.java:82, Larder.java:99, Larder.java:150, Larder.java:189, Chests.java:20, Chests.java:44, Chests.java:68, Chests.java:95, DragonNatures.java:24).
- **Rest and invitation.** A nearby roof is sampled every 100 ticks; a broader search waits 400 ticks, looks within min(navigation range, half effective sight), uses a grid every 2 blocks and scores a subset of roofed candidates. Score 1.5 qualifies; roosts have their own anchor. The search starts at the pack centre, then territory centre, then self. A keeper's perch invitation expires after 200 ticks when the animal is not perched. Active half-day is independent of night vision: DAY rests in the latter half of 24,000 ticks, NIGHT in the former, with a 2,000-tick ramp and a deterministic individual offset of roughly ±1,000. Bedding and beckons use default no-op faculty persistence in the supplied pass; a Bed codec alone does not save an active bed (Bedding.java:35, Bedding.java:72, Bedding.java:113, Bedding.java:125, Bed.java:8, Beckons.java:20, DayCycle.java:15, DayCycle.java:43, Faculty.java:14, FaunaMind.java:1599).
- **Company and territory.** Known PACK velocities yield a confidence-weighted travel heading. Free animals' social pull ceases beyond 48 blocks of home and fades with age over 24,000 ticks. Territory uses territorial flag, dominance-scaled 16…64-block radius, roost and a 0.05 drift helper conditional on dwelling; the species' declared territoryRadius is used elsewhere for home/contest/confinement. The normal faculty pass supplies no active behaviour, so its dwelling-drift branch is unused on that path. A lost contest can exile the loser for 72,000…168,000 ticks depending on bravery, zeroing its live radius (Territory.java:37, Territory.java:99, ContestHandoff.java:87). These mechanics belong to the dragons' world. Nublar explicitly retains personal space and protection of young (Herd.java:12, Ties.java:12, Territory.java:41, Territory.java:62, Territory.java:94, FaunaBase.java:1001, ContestHandoff.java:87, Pocket.java:69, engineering-backlog.md D165/D166).
- **What reaches the client.** AI integration, world sampling and the social book run on the server. The body publishes stance, wariness, activity, traits, begging and regard plus pose/expression signals; those are enough to show startle, a glance or a rebuff. Book of Dragons also exposes ritual progress fields. A profile sync or an expression is a different data path from saving each individual's opinions. The normal mind publication contains no stream of UUID opinion rows (FaunaBase.java:647, FaunaBase.java:1883, WorldSense.java:437, FaunaMind.java:405, FaunaMind.java:428, Signals.java:3, FaunaBase.java:1835, FaunaBase.java:1919, DragonBase.java:95, FaunaWorldEvents.java:282, FaunaMind.java:1595).


**What the dragon's owner can read.** The actual Book of Dragons relations page has its own request and reply. The server checks ownership, combines live, working and archived acquaintances, sorts by last sighting and sends at most 256 of those, plus an independently assembled same-owner kin list. Each entry carries identity, kind, relation/intensity, like, fear, anger, familiarity, seconds since last sighting, tier, and current fear/anger when a live representation exists. The page shows four stored feelings and overlays current fear/anger. Temperament requires owner bond level 3. A live request refreshes a stored registry page; when the animal is absent, the server can return the owner's last cached page marked offline. This is an on-demand snapshot, not continuous entity synchronization or offline perception (RequestDragonPageMessage.java:55, RequestDragonPageMessage.java:67, RequestDragonPageMessage.java:154, RequestDragonPageMessage.java:215, RequestDragonPageMessage.java:250, RequestDragonPageMessage.java:290, DragonPageMessage.java:181, DragonRelationsSpread.java:215, FaunaBase.java:1883).

**What the head and the group do with those readings.** Gaze makes a deterministic, UUID-staggered choice over a 100-tick window while awake. With visible contacts it attempts a creature look at 70%; otherwise a separate 50% draw can look aside by up to 120° at rest or 25° on the move. Gaze points extend 8 blocks and are passed within 2 horizontally; a moving body must be able to aim at the subject. Company converts sympathy to a coefficient from −1 to 1 and sums linear distance falloffs. A feared/crowded contact pushes with coefficient 0.6 × confidence; otherwise the stronger of earned like and natural preference contributes at coefficient 0.3 × confidence. Negative preference reaches two thirds of the normal range. A visitor standing within 16 blocks of the dragon's visible owner can receive an introduction multiplier of 1 + owner's bond fraction. The resulting confidence and permission are local to this observer (Gaze.java:18, Gaze.java:48, Gaze.java:77, Company.java:14, Company.java:33, Knowledge.java:286, Knowledge.java:300).

**Other routes that consume the same memory.** An owner can urge attack or stand-down on a specific UUID, at strength at least 0.6. An attack request can create a contact even without visual acquisition, while calling off a missing subject closes its joint encounter. Urging lasts 600 ticks. Commands use a default listening floor of 0.3, so FREE with zero demand always clears the threshold. Cared-for packmates also matter to the reservoir refresh. Awake sleep debt rises by (1 + 2 × spent stamina)/1,200 per 20-tick refresh; asleep it falls by 20/fillTicks. Unmet company rises by about 1/300 per refresh and falls by 1/60 in company. Sleep debt saves under `Sleep`. Passive hunger drains 13 food/saturation points per day down to a food floor of 30; `time_floor` is measured in food points. Fully fatigued awake stamina regeneration falls to 0.3 of baseline. The computed crowd-response input is aggression × (1 − sympathy); pilfer boldness is the average of bravery and aggression. Pilfer is a Terrible Terror pursuit in these natures, while normal prey, fear and company drives are shared (Urges.java:16, Knowledge.java:357, Obedience.java:101, Demand.java:9, FaunaTicker.java:29, Reservoirs.java:15, Reservoirs.java:34, FaunaNeedsSystem.java:78, FaunaStaminaSystem.java:38, SocialTuning.java:105, PilferDrive.java:45, DragonNatures.java:31, Natures.java:69).

### Species settings that enable these behaviours

Ground values below assume the base dragon. A variant may supply its own profile. Parser defaults are 24 blocks, 30° perfect / 110° peripheral, 0° blind, no night vision, hearing 1; tracker 6, 1,200 forget ticks, 32-block declared territory radius, territorial true, bonds 0, confinement scale 1 and DAY. Missing values below use those defaults. Bonds of zero put no species limit on the qualifying kin-warmth branch. All eleven omit confinementScale. Sleep/air and LOD adjustments are independent (FaunaBase.java:766, SpeciesProfile.java:404, SpeciesProfile.java:466, SpeciesProfile.java:178, Knowledge.java:1672, DayCycle.java:48).

| Species/profile | Sight blocks | Perfect / peripheral / blind, degrees | Night vision | Ear multiplier | Tracker / forget ticks | Territory blocks / enabled | Bonds | Active | Source |
| --- | ---: | --- | --- | ---: | --- | --- | ---: | --- | --- |
| _template | 24.0 | 30.0 / 110.0 / 0.0 | false | 1.0 | 6 / 1200 | 32.0 / True | 0 | DAY | species/_template.json:senses, species/_template.json:social, species/_template.json:habit.active |
| deadly_nadder | 52.0 | 40.0 / 140.0 / 18.0 | false | 1.45 | 12 / 12000 | 17.0 / True | 0 | DAY | species/deadly_nadder.json:senses, species/deadly_nadder.json:social, species/deadly_nadder.json:habit.active |
| gronckle | 32.0 | 30.0 / 100.0 / 0 | false | 0.8 | 8 / 2400 | 20.0 / False | 0 | DAY | species/gronckle.json:senses, species/gronckle.json:social, species/gronckle.json:habit.active |
| hideous_zippleback | 36.0 | 30.0 / 135.0 / 0 | false | 1.1 | 8 / 3600 | 28.0 / False | 0 | NIGHT | species/hideous_zippleback.json:senses, species/hideous_zippleback.json:social, species/hideous_zippleback.json:habit.active |
| hobgobbler | 20.0 | 40.0 / 140.0 / 0 | false | 1.3 | 16 / 900 | 6.0 / False | 0 | DAY | species/hobgobbler.json:senses, species/hobgobbler.json:social, species/hobgobbler.json:habit.active |
| monstrous_nightmare | 40.0 | 30.0 / 100.0 / 0 | false | 0.9 | 8 / 12000 | 45.0 / True | 1 | DAY | species/monstrous_nightmare.json:senses, species/monstrous_nightmare.json:social, species/monstrous_nightmare.json:habit.active |
| nightfury | 48.0 | 35.0 / 120.0 / 0 | true | 1.3 | 20 / 6000 | 40.0 / True | 1 | NIGHT | species/nightfury.json:senses, species/nightfury.json:social, species/nightfury.json:habit.active |
| skrill | 44.0 | 30.0 / 120.0 / 0 | true | 1.0 | 6 / 6000 | 48.0 / True | 0 | DAY | species/skrill.json:senses, species/skrill.json:social, species/skrill.json:habit.active |
| speed_stinger | 32.0 | 30.0 / 110.0 / 0 | true | 1.2 | 12 / 3600 | 36.0 / True | 0 | NIGHT | species/speed_stinger.json:senses, species/speed_stinger.json:social, species/speed_stinger.json:habit.active |
| terrible_terror | 24.0 | 35.0 / 120.0 / 0 | false | 1.2 | 12 / 1200 | 8.0 / False | 0 | DAY | species/terrible_terror.json:senses, species/terrible_terror.json:social, species/terrible_terror.json:habit.active |
| whispering_death | 24.0 | 25.0 / 100.0 / 0 | true | 1.6 | 8 / 9000 | 40.0 / True | 0 | NIGHT | species/whispering_death.json:senses, species/whispering_death.json:social, species/whispering_death.json:habit.active |

**Which interactions each species actually accepts.** These are available checks in data order. The courtship selects from this pool and maintains its own two rungs for unrideables or three for rideables; the player does not necessarily perform every listed check in sequence. Matrix entries below show explicit act preferences. A blank means the file makes no such override (SpeciesProfile.java:495, Ladder.java:12, Courtship.java:58, Courtship.java:66, Courtship.java:256).

| Species | Checks in the pool | Groom / live prey override | Source |
| --- | --- | --- | --- |
| _template | MEAL, TOUCH (item=#bookofdragons:brushes, hold_ticks=60, crouched=False), MOUNT | LIKES / — | species/_template.json:taming |
| deadly_nadder | APPROACH, FOLLOW, TOUCH, MEAL, REST, WALK, MOUNT | — / — | species/deadly_nadder.json:taming |
| gronckle | TOUCH, MEAL, REST, WALK, GIFT, MOUNT | LIKES / DISLIKES | species/gronckle.json:taming |
| hideous_zippleback | APPROACH, TOUCH, FOLLOW, MEAL, REST, WALK, MOUNT | LIKES / — | species/hideous_zippleback.json:taming |
| hobgobbler | TOUCH, FOLLOW, MEAL, HUNT, REST, WALK, HUNT_TOGETHER | LIKES / LIKES | species/hobgobbler.json:taming |
| monstrous_nightmare | APPROACH, DEFEND, SPAR, HUNT, MEAL, REST, WALK, HUNT_TOGETHER, GIFT, MOUNT | HATES / LIKES | species/monstrous_nightmare.json:taming |
| nightfury | APPROACH, DEFEND, FOLLOW, TOUCH, MEAL, REST, WALK, GIFT, MOUNT | — / DISLIKES | species/nightfury.json:taming |
| skrill | APPROACH, DEFEND, SPAR, HUNT, MEAL, REST, WALK, HUNT_TOGETHER, GIFT, MOUNT | HATES / LIKES | species/skrill.json:taming |
| speed_stinger | APPROACH, SPAR, FOLLOW, HUNT, MEAL, REST, WALK, HUNT_TOGETHER | DISLIKES / LIKES | species/speed_stinger.json:taming |
| terrible_terror | APPROACH, TOUCH, FOLLOW, MEAL, REST, WALK | LIKES / DISLIKES | species/terrible_terror.json:taming |
| whispering_death | APPROACH, SPAR, TOUCH (item=#bookofdragons:brushes), HUNT, MEAL, REST, WALK, HUNT_TOGETHER, GIFT, MOUNT | — / LIKES | species/whispering_death.json:taming |

**Every ordered relation (416 entries across the eleven files).** Each row lists consecutive rules in source order. A group shares the displayed answer and intensity across its named selectors, without changing precedence. Unqualified IDs here mean `minecraft:`; `#` denotes a tag and `bod:` means `bookofdragons:`. No supplied rule uses a sated override. For example, Night Fury values a cow at 0.9 before its broad prey rule at 0.5; the latter still catches a goat. Reordering a broad tag ahead of an exact match can change that result (SpeciesProfile.java:197, SpeciesProfile.java:234, species/nightfury.json:relations, bod/data/bookofdragons/tags/entity_type/dragon_prey.json:values).

| Species | Answer and intensity ← target selectors, in match order | Source |
| --- | --- | --- |
| _template | IGNORES 0 ← #fauna:same_species | species/_template.json:relations |
| deadly_nadder | PACK 0.6 ← #fauna:same_species · AFRAID 0.22 ← player · AFRAID 0.35 ← #skeletons · UNCOMFORTABLE 0.35 ← zombie, zombie_villager, husk · UNCOMFORTABLE 0.3 ← drowned · AFRAID 0.5 ← creeper · UNCOMFORTABLE 0.3 ← spider, cave_spider · AFRAID 0.35 ← enderman · AFRAID 0.4 ← #raiders · ATTACKS 0.35 ← phantom · AFRAID 0.55 ← iron_golem · AFRAID 0.9 ← warden · EATS 0.9 ← chicken · EATS 0.5 ← parrot, rabbit · EATS 0.45 ← sheep · EATS 0.4 ← fox, goat · EATS 0.3 ← cow · EATS 0.35 ← pig, #bod:dragon_prey · UNCOMFORTABLE 0.45 ← wolf · AFRAID 0.5 ← polar_bear · IGNORES 0 ← cat · UNCOMFORTABLE 0.15 ← villager · UNCOMFORTABLE 0.2 ← horse · UNCOMFORTABLE 0.35 ← bee · UNCOMFORTABLE 0.4 ← bod:nightfury · PLAYS_WITH 0.35 ← bod:gronckle · PLAYS_WITH 0.3 ← bod:hideous_zippleback · UNCOMFORTABLE 0.5 ← bod:monstrousnightmare · AFRAID 0.5 ← bod:skrill · AFRAID 0.55 ← bod:whispering_death · PLAYS_WITH 0.25 ← bod:terrible_terror · UNCOMFORTABLE 0.45 ← bod:speed_stinger · IGNORES 0 ← bod:hobgobbler, #bod:aquatic · PLAYS_WITH 0.35 ← #bod:toys | species/deadly_nadder.json:relations |
| gronckle | PACK 0.7 ← #fauna:same_species · UNCOMFORTABLE 0.15 ← player · AFRAID 0.3 ← #skeletons, zombie, zombie_villager, husk, drowned · AFRAID 0.5 ← creeper · UNCOMFORTABLE 0.3 ← spider, cave_spider · AFRAID 0.35 ← enderman · AFRAID 0.45 ← #raiders · UNCOMFORTABLE 0.4 ← phantom · AFRAID 0.4 ← iron_golem · AFRAID 0.9 ← warden · IGNORES 0 ← slime · EATS 0.9 ← sheep · EATS 0.6 ← cow · EATS 0.55 ← pig · EATS 0.4 ← goat · EATS 0.35 ← chicken · EATS 0.3 ← rabbit · EATS 0.35 ← #bod:dragon_prey · UNCOMFORTABLE 0.4 ← wolf · AFRAID 0.5 ← polar_bear · IGNORES 0 ← fox, cat · UNCOMFORTABLE 0.1 ← villager · IGNORES 0 ← horse, bee · UNCOMFORTABLE 0.35 ← bod:nightfury · PLAYS_WITH 0.35 ← bod:deadlynadder · PLAYS_WITH 0.3 ← bod:hideous_zippleback · AFRAID 0.45 ← bod:monstrousnightmare · AFRAID 0.55 ← bod:skrill · AFRAID 0.6 ← bod:whispering_death · PLAYS_WITH 0.3 ← bod:terrible_terror · AFRAID 0.4 ← bod:speed_stinger · PLAYS_WITH 0.25 ← bod:hobgobbler · IGNORES 0 ← #bod:aquatic · PLAYS_WITH 0.35 ← #bod:toys | species/gronckle.json:relations |
| hideous_zippleback | PACK 0.55 ← #fauna:same_species · AFRAID 0.3 ← player, #skeletons · UNCOMFORTABLE 0.3 ← zombie, zombie_villager, husk, drowned · AFRAID 0.45 ← creeper · UNCOMFORTABLE 0.3 ← spider, cave_spider · AFRAID 0.3 ← enderman · ATTACKS 0.4 ← #raiders · ATTACKS 0.35 ← phantom · AFRAID 0.5 ← iron_golem · AFRAID 0.9 ← warden · EATS 0.6 ← chicken · EATS 0.5 ← rabbit, sheep, pig · EATS 0.45 ← goat · EATS 0.35 ← fox · EATS 0.4 ← cow, #bod:dragon_prey · UNCOMFORTABLE 0.4 ← wolf · UNCOMFORTABLE 0.45 ← polar_bear · IGNORES 0 ← cat · UNCOMFORTABLE 0.2 ← villager · UNCOMFORTABLE 0.3 ← bee · UNCOMFORTABLE 0.4 ← bod:nightfury · PLAYS_WITH 0.3 ← bod:deadlynadder, bod:gronckle · RIVAL 0.4 ← bod:monstrousnightmare · AFRAID 0.5 ← bod:skrill · RIVAL 0.4 ← bod:whispering_death · IGNORES 0 ← bod:terrible_terror · UNCOMFORTABLE 0.4 ← bod:speed_stinger · IGNORES 0 ← bod:hobgobbler, #bod:aquatic · PLAYS_WITH 0.35 ← #bod:toys | species/hideous_zippleback.json:relations |
| hobgobbler | PACK 0.95 ← #fauna:same_species · UNCOMFORTABLE 0.12 ← player · AFRAID 0.6 ← #skeletons, zombie, zombie_villager, husk · AFRAID 0.55 ← drowned · AFRAID 0.6 ← creeper · AFRAID 0.5 ← spider · AFRAID 0.45 ← cave_spider · AFRAID 0.5 ← enderman · AFRAID 0.6 ← #raiders · AFRAID 0.55 ← phantom · AFRAID 0.4 ← iron_golem · AFRAID 0.9 ← warden · AFRAID 0.3 ← slime · EATS 0.8 ← chicken · EATS 0.7 ← rabbit · IGNORES 0 ← sheep, pig · EATS 0.4 ← silverfish · EATS 0.35 ← frog · IGNORES 0 ← cow, #bod:dragon_prey · AFRAID 0.6 ← wolf · AFRAID 0.65 ← polar_bear · AFRAID 0.45 ← cat, ocelot, fox · IGNORES 0 ← villager · UNCOMFORTABLE 0.25 ← bee · IGNORES 0 ← parrot · AFRAID 0.5 ← bod:nightfury · UNCOMFORTABLE 0.3 ← bod:deadlynadder · PLAYS_WITH 0.25 ← bod:gronckle · UNCOMFORTABLE 0.35 ← bod:hideous_zippleback · AFRAID 0.6 ← bod:monstrousnightmare, bod:skrill · AFRAID 0.65 ← bod:whispering_death · PLAYS_WITH 0.35 ← bod:terrible_terror · AFRAID 0.55 ← bod:speed_stinger · IGNORES 0 ← #bod:aquatic · PLAYS_WITH 0.35 ← #bod:toys | species/hobgobbler.json:relations |
| monstrous_nightmare | RIVAL 0.75 ← #fauna:same_species · ATTACKS 0.65 ← player · AFRAID 0.3 ← #skeletons · ATTACKS 0.5 ← zombie, zombie_villager, husk · ATTACKS 0.4 ← drowned, creeper · EATS 0.35 ← spider · EATS 0.3 ← cave_spider · RIVAL 0.35 ← enderman · ATTACKS 0.6 ← #raiders · ATTACKS 0.45 ← phantom · RIVAL 0.5 ← iron_golem · AFRAID 0.85 ← warden · IGNORES 0 ← slime · EATS 0.95 ← cow · EATS 0.85 ← sheep, pig · EATS 0.6 ← goat · EATS 0.5 ← horse · EATS 0.45 ← llama, fox · EATS 0.4 ← chicken · EATS 0.35 ← rabbit · EATS 0.3 ← cat · EATS 0.6 ← #bod:dragon_prey · RIVAL 0.5 ← wolf, polar_bear · ATTACKS 0.35 ← villager · ATTACKS 0.2 ← bee · RIVAL 0.6 ← bod:nightfury · RIVAL 0.45 ← bod:deadlynadder · RIVAL 0.3 ← bod:gronckle · RIVAL 0.4 ← bod:hideous_zippleback · RIVAL 0.7 ← bod:skrill · RIVAL 0.6 ← bod:whispering_death · IGNORES 0 ← bod:terrible_terror · RIVAL 0.4 ← bod:speed_stinger · IGNORES 0 ← bod:hobgobbler, #bod:aquatic · PLAYS_WITH 0.35 ← #bod:toys | species/monstrous_nightmare.json:relations |
| nightfury | UNCOMFORTABLE 0.55 ← #fauna:same_species · AFRAID 0.35 ← player · AFRAID 0.2 ← #skeletons · ATTACKS 0.35 ← zombie, zombie_villager, husk · ATTACKS 0.3 ← drowned · AFRAID 0.45 ← creeper · UNCOMFORTABLE 0.25 ← spider, cave_spider · AFRAID 0.3 ← enderman · ATTACKS 0.45 ← #raiders · ATTACKS 0.4 ← phantom · AFRAID 0.5 ← iron_golem · AFRAID 0.9 ← warden · EATS 0.9 ← cow · EATS 0.85 ← sheep · EATS 0.8 ← pig · EATS 0.45 ← horse, chicken · EATS 0.4 ← rabbit · EATS 0.35 ← fox · EATS 0.5 ← #bod:dragon_prey · UNCOMFORTABLE 0.4 ← wolf · UNCOMFORTABLE 0.5 ← polar_bear · IGNORES 0 ← cat · UNCOMFORTABLE 0.2 ← villager · UNCOMFORTABLE 0.3 ← bee · RIVAL 0.4 ← bod:deadlynadder · UNCOMFORTABLE 0.2 ← bod:gronckle · RIVAL 0.35 ← bod:hideous_zippleback · RIVAL 0.6 ← bod:monstrousnightmare · RIVAL 0.7 ← bod:skrill · RIVAL 0.6 ← bod:whispering_death · IGNORES 0 ← bod:terrible_terror · UNCOMFORTABLE 0.4 ← bod:speed_stinger · IGNORES 0 ← bod:hobgobbler, #bod:aquatic · PLAYS_WITH 0.35 ← #bod:toys | species/nightfury.json:relations |
| skrill | UNCOMFORTABLE 0.6 ← #fauna:same_species · ATTACKS 0.55 ← player · ATTACKS 0.4 ← #skeletons · ATTACKS 0.45 ← zombie, zombie_villager, husk · ATTACKS 0.4 ← drowned · ATTACKS 0.35 ← creeper · EATS 0.3 ← spider, cave_spider · RIVAL 0.4 ← enderman · ATTACKS 0.55 ← #raiders · ATTACKS 0.5 ← phantom · RIVAL 0.5 ← iron_golem · AFRAID 0.85 ← warden · EATS 0.9 ← sheep · EATS 0.8 ← cow · EATS 0.75 ← pig · EATS 0.55 ← goat · EATS 0.5 ← horse · EATS 0.4 ← fox, chicken · EATS 0.35 ← rabbit · EATS 0.3 ← cat · EATS 0.55 ← #bod:dragon_prey · RIVAL 0.45 ← wolf · RIVAL 0.5 ← polar_bear · ATTACKS 0.35 ← villager · IGNORES 0 ← bee · RIVAL 0.7 ← bod:nightfury · RIVAL 0.45 ← bod:deadlynadder · RIVAL 0.3 ← bod:gronckle · RIVAL 0.4 ← bod:hideous_zippleback · RIVAL 0.7 ← bod:monstrousnightmare · RIVAL 0.55 ← bod:whispering_death · IGNORES 0 ← bod:terrible_terror · RIVAL 0.4 ← bod:speed_stinger · IGNORES 0 ← bod:hobgobbler, #bod:aquatic · PLAYS_WITH 0.35 ← #bod:toys | species/skrill.json:relations |
| speed_stinger | PACK 0.8 ← #fauna:same_species · ATTACKS 0.5 ← player · ATTACKS 0.4 ← #skeletons · ATTACKS 0.5 ← zombie, zombie_villager, husk · ATTACKS 0.4 ← drowned · AFRAID 0.45 ← creeper · EATS 0.4 ← spider · EATS 0.35 ← cave_spider · AFRAID 0.35 ← enderman · ATTACKS 0.5 ← #raiders · AFRAID 0.4 ← phantom · AFRAID 0.55 ← iron_golem · AFRAID 0.9 ← warden · EATS 0.3 ← slime · EATS 0.85 ← pig · EATS 0.8 ← sheep · EATS 0.75 ← rabbit · EATS 0.7 ← cow, chicken · EATS 0.6 ← goat · EATS 0.5 ← horse, fox · EATS 0.45 ← llama · EATS 0.4 ← cat · EATS 0.3 ← turtle · EATS 0.6 ← #bod:dragon_prey · RIVAL 0.5 ← wolf · RIVAL 0.4 ← polar_bear · ATTACKS 0.35 ← villager · IGNORES 0 ← bee · AFRAID 0.45 ← bod:nightfury · UNCOMFORTABLE 0.45 ← bod:deadlynadder · UNCOMFORTABLE 0.3 ← bod:gronckle · UNCOMFORTABLE 0.4 ← bod:hideous_zippleback · AFRAID 0.5 ← bod:monstrousnightmare, bod:skrill · AFRAID 0.55 ← bod:whispering_death · ATTACKS 0.3 ← bod:terrible_terror · ATTACKS 0.35 ← bod:hobgobbler · IGNORES 0 ← #bod:aquatic · PLAYS_WITH 0.35 ← #bod:toys | species/speed_stinger.json:relations |
| terrible_terror | PACK 0.8 ← #fauna:same_species · AFRAID 0.28 ← player · AFRAID 0.5 ← #skeletons, zombie, zombie_villager, husk · AFRAID 0.45 ← drowned · AFRAID 0.6 ← creeper · AFRAID 0.45 ← spider · AFRAID 0.4 ← cave_spider · AFRAID 0.5 ← enderman · AFRAID 0.55 ← #raiders · AFRAID 0.5 ← phantom, iron_golem · AFRAID 0.9 ← warden · UNCOMFORTABLE 0.3 ← slime · EATS 0.5 ← silverfish, chicken · EATS 0.45 ← rabbit · EATS 0.4 ← bat, frog · EATS 0.35 ← parrot · IGNORES 0 ← sheep, cow, pig, #bod:dragon_prey · AFRAID 0.5 ← wolf · AFRAID 0.6 ← polar_bear · AFRAID 0.4 ← fox · AFRAID 0.35 ← cat, ocelot · UNCOMFORTABLE 0.15 ← villager · UNCOMFORTABLE 0.2 ← bee · UNCOMFORTABLE 0.35 ← bod:nightfury · PLAYS_WITH 0.3 ← bod:deadlynadder, bod:gronckle · UNCOMFORTABLE 0.3 ← bod:hideous_zippleback · AFRAID 0.5 ← bod:monstrousnightmare · AFRAID 0.55 ← bod:skrill · AFRAID 0.6 ← bod:whispering_death · AFRAID 0.5 ← bod:speed_stinger · PLAYS_WITH 0.35 ← bod:hobgobbler · IGNORES 0 ← #bod:aquatic · PLAYS_WITH 0.35 ← #bod:toys | species/terrible_terror.json:relations |
| whispering_death | RIVAL 0.6 ← #fauna:same_species · ATTACKS 0.55 ← player · ATTACKS 0.4 ← #skeletons · ATTACKS 0.5 ← zombie, zombie_villager, husk · ATTACKS 0.45 ← drowned · ATTACKS 0.35 ← creeper · EATS 0.4 ← spider, cave_spider, silverfish · RIVAL 0.35 ← enderman · ATTACKS 0.5 ← #raiders · UNCOMFORTABLE 0.3 ← phantom · RIVAL 0.5 ← iron_golem · AFRAID 0.8 ← warden · EATS 0.3 ← slime · EATS 0.9 ← sheep · EATS 0.85 ← cow, pig · EATS 0.55 ← goat · EATS 0.5 ← horse · EATS 0.45 ← llama · EATS 0.4 ← fox, chicken, rabbit · EATS 0.3 ← cat · EATS 0.6 ← #bod:dragon_prey · RIVAL 0.45 ← wolf, polar_bear · ATTACKS 0.35 ← villager · IGNORES 0 ← bee · RIVAL 0.6 ← bod:nightfury · RIVAL 0.45 ← bod:deadlynadder · RIVAL 0.35 ← bod:gronckle · RIVAL 0.4 ← bod:hideous_zippleback · RIVAL 0.6 ← bod:monstrousnightmare · RIVAL 0.55 ← bod:skrill · IGNORES 0 ← bod:terrible_terror · RIVAL 0.4 ← bod:speed_stinger · IGNORES 0 ← bod:hobgobbler, #bod:aquatic · PLAYS_WITH 0.35 ← #bod:toys | species/whispering_death.json:relations |

### Central tuning, including every trait-scaled line

The sixteen blocks below give shipped values. Every numeric leaf matches its corresponding Java fallback in these two releases. Each row cites its declaration and one read or derived use. A scalar is constant. A line gives `lo → hi by input`; interpolation is `lo + (hi − lo) × input`. The registry caches resolved entries by species; precedence is species override, central sheet, then fallback. None of the ten base profiles or template supplies its own `mind` override. During a tick the animal supplies six traits and six stats (stats/100, missing stat 0.5). Explicit `at(x)` clamps x; ordinary contextual trait/stat reads use the bound input, or 0.5 when unbound. The named computed readings such as guardedness, appetite and comfort use caller inputs; a plain read of a caller-valued line returns its midpoint. Integers and longs round. Thus the direction of a line matters: more energy shortens sleep fill, more aggression lowers prey threshold (MindSheet.java:35, MindSheet.java:82, MindSheet.java:101, MindSheet.java:117, MindSheet.java:135, MindSheet.java:203, MindSheet.java:254, MindValue.java:69, MindValue.java:82, SpeciesProfiles.java:76, mind.json:reservoir.sleep_fill_ticks, mind.json:survival.prey_theta).


**acts** — Per-event gains, costs and attribution fractions.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| blow.learned | 0.5 | unitless score, fraction or multiplier | mind.json:acts.blow.learned, KnowTuning.java:31, Knowledge.java:828 |
| blow.like | 0.03 | opinion units/event before modifiers | mind.json:acts.blow.like, CourtshipTuning.java:43, Knowledge.java:838 |
| calm.like_boost | 4 | unitless score, fraction or multiplier | mind.json:acts.calm.like_boost, SocialBookTuning.java:9, SocialBook.java:452 |
| calm.past_zero | 0.25 | unitless score, fraction or multiplier | mind.json:acts.calm.past_zero, SocialBookTuning.java:8, SocialBook.java:473 |
| calm.step | 0.02 | unitless score, fraction or multiplier | mind.json:acts.calm.step, SocialBookTuning.java:7, SocialBook.java:452 |
| company.like | 0.006 | opinion units/event before modifiers | mind.json:acts.company.like, CourtshipTuning.java:22, Courtship.java:847 |
| company.warm_per_familiarity | 0.25 | like per familiarity/minute before modifiers | mind.json:acts.company.warm_per_familiarity, CourtshipTuning.java:34, Courtship.java:694 |
| defeat.like_share | 0.5 | unitless score, fraction or multiplier | mind.json:acts.defeat.like_share, SocialBookTuning.java:13, Knowledge.java:1730 |
| defend.like | 0.15 | opinion units/event before modifiers | mind.json:acts.defend.like, CourtshipTuning.java:20, Courtship.java:837 |
| feed.floor_share | 0.25 | unitless score, fraction or multiplier | mind.json:acts.feed.floor_share, SocialBookTuning.java:17, Courtship.java:707 |
| feed.like | 0.05 | opinion units/event before modifiers | mind.json:acts.feed.like, CourtshipTuning.java:10, Courtship.java:835 |
| freed.like | 0.05 | opinion units/event before modifiers | mind.json:acts.freed.like, CourtshipTuning.java:23, Courtship.java:848 |
| gift.like | 0.16 | opinion units/event before modifiers | mind.json:acts.gift.like, CourtshipTuning.java:16, Courtship.java:845 |
| heed.like | 0.12 | opinion units/event before modifiers | mind.json:acts.heed.like, CourtshipTuning.java:27, Courtship.java:838 |
| household.aggression_slows | 0.5 | unitless score, fraction or multiplier | mind.json:acts.household.aggression_slows, BendTuning.java:9, Knowledge.java:319 |
| household.periods_to_friend | 10 | habituation periods | mind.json:acts.household.periods_to_friend, SocialBookTuning.java:28, SocialBookTuning.java:40 |
| household.walk_warmth | 3 | unitless score, fraction or multiplier | mind.json:acts.household.walk_warmth, SocialBookTuning.java:35, Knowledge.java:320 |
| household.wild_kin_slower | 2 | unitless score, fraction or multiplier | mind.json:acts.household.wild_kin_slower, SocialBookTuning.java:29, Knowledge.java:1480 |
| hunt_together.like | 0.15 | opinion units/event before modifiers | mind.json:acts.hunt_together.like, CourtshipTuning.java:15, Courtship.java:844 |
| kindness.fear_melt | 1.25 | unitless score, fraction or multiplier | mind.json:acts.kindness.fear_melt, CourtshipTuning.java:53, Courtship.java:570 |
| kindness.fear_share | 0.5 | unitless score, fraction or multiplier | mind.json:acts.kindness.fear_share, SocialBookTuning.java:15, Knowledge.java:896 |
| kindness.grudge_pay | 0.25 | unitless score, fraction or multiplier | mind.json:acts.kindness.grudge_pay, SocialBookTuning.java:38, SocialBook.java:353 |
| kindness.like | 0.08 | opinion units/event before modifiers | mind.json:acts.kindness.like, SocialBookTuning.java:14, Knowledge.java:896 |
| knowing.pace | 0.35 | unitless score, fraction or multiplier | mind.json:acts.knowing.pace, CourtshipTuning.java:31, Courtship.java:682 |
| liked.familiarity | 0.6 | unitless score, fraction or multiplier | mind.json:acts.liked.familiarity, CourtshipTuning.java:11, Courtship.java:674 |
| note.familiarity | 0.05 | opinion units/event before modifiers | mind.json:acts.note.familiarity, SocialBookTuning.java:12, SocialBook.java:363 |
| press.learned | 0.25 | unitless score, fraction or multiplier | mind.json:acts.press.learned, KnowTuning.java:30, Knowledge.java:422 |
| push.like | 0.1 | opinion units/event before modifiers | mind.json:acts.push.like, CourtshipTuning.java:28, Knowledge.java:1166 |
| ride.like | 0.018 | opinion units/event before modifiers | mind.json:acts.ride.like, CourtshipTuning.java:21, Courtship.java:846 |
| romp.like_share | 0.5 | unitless score, fraction or multiplier | mind.json:acts.romp.like_share, SocialBookTuning.java:25, Knowledge.java:1800 |
| spar.familiarity | 0.3 | opinion units/event before modifiers | mind.json:acts.spar.familiarity, CourtshipTuning.java:14, Courtship.java:841 |
| surprise.learned | 0.1 | unitless score, fraction or multiplier | mind.json:acts.surprise.learned, KnowTuning.java:27, Knowledge.java:449 |
| surprise.owned_share | 0.2 | unitless score, fraction or multiplier | mind.json:acts.surprise.owned_share, KnowTuning.java:28, Knowledge.java:439 |
| tag.familiarity | 0.25 | opinion units/event before modifiers | mind.json:acts.tag.familiarity, CourtshipTuning.java:13, Courtship.java:840 |
| touch.familiarity | 0.2 | opinion units/event before modifiers | mind.json:acts.touch.familiarity, CourtshipTuning.java:12, Courtship.java:839 |
| warmth.patience | 0.5 | unitless score, fraction or multiplier | mind.json:acts.warmth.patience, SocialBookTuning.java:10, SocialBook.java:604 |
| witness.learned | 0.25 | unitless score, fraction or multiplier | mind.json:acts.witness.learned, KnowTuning.java:32, Knowledge.java:1045 |

**bend** — Relation transitions and courtship capacity.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| befriend_slack | 0.1 | unitless score, fraction or multiplier | mind.json:bend.befriend_slack, BendTuning.java:8, Bend.java:73 |
| cornered_relief | 0.2 | unitless score, fraction or multiplier | mind.json:bend.cornered_relief, BendTuning.java:12, BendTuning.java:13 |
| defend_floor | 0.4 | unitless score, fraction or multiplier | mind.json:bend.defend_floor, BendTuning.java:16, Bend.java:150 |
| fight_band | 0.1 | unitless score, fraction or multiplier | mind.json:bend.fight_band, BendTuning.java:11, Bend.java:14 |
| fight_line | 0.5 | unitless score, fraction or multiplier | mind.json:bend.fight_line, BendTuning.java:10, Bend.java:13 |
| remembered_individuals | 16 | courtship rung rows | mind.json:bend.remembered_individuals, BendTuning.java:15, Courtship.java:758 |
| tolerance_pack_max | 0.8 | unitless score, fraction or multiplier | mind.json:bend.tolerance_pack_max, BendTuning.java:7, Bend.java:56 |
| tolerance_span | 0.5 | unitless score, fraction or multiplier | mind.json:bend.tolerance_span, BendTuning.java:6, Bend.java:56 |

**crowding** — Social distance measured against body width.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| guard_sympathy_share | 0.6 | unitless score, fraction or multiplier | mind.json:crowding.guard_sympathy_share, CrowdingTuning.java:8, Crowding.java:20 |
| huddle_bodies | 0.25 → 1.75 by guardedness | additional body widths | mind.json:crowding.huddle_bodies, CrowdingTuning.java:7, Crowding.java:14 |
| solicit_sight_share | 0.3 | unitless score, fraction or multiplier | mind.json:crowding.solicit_sight_share, CrowdingTuning.java:12, Crowding.java:45 |
| solicit_space_fraction | 0.8 | unitless score, fraction or multiplier | mind.json:crowding.solicit_space_fraction, CrowdingTuning.java:9, Crowding.java:44 |
| space_bodies | 3 → 8 by guardedness | body widths | mind.json:crowding.space_bodies, CrowdingTuning.java:6, Crowding.java:10 |

**drives** — Social motive thresholds.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| aloof_line | 0.5 | unitless score, fraction or multiplier | mind.json:drives.aloof_line, SocialTuning.java:20, PlayDrive.java:183 |
| content_theta | 1.5 → 0.3 by appetite | drive threshold (score) | mind.json:drives.content_theta, SocialTuning.java:57, PlayDrive.java:61 |
| pack_theta | 0.75 → 0.25 by sympathy | drive threshold (score) | mind.json:drives.pack_theta, SocialTuning.java:35, FriendDrive.java:39 |
| rival_theta | 0.7 → 0.2 by aggression | drive threshold (score) | mind.json:drives.rival_theta, SocialTuning.java:9, FaunaMind.java:1463 |
| space_theta | 0.8 → 0.1 by crowd_response | drive threshold (score) | mind.json:drives.space_theta, SocialTuning.java:58, SocialTuning.java:110 |

**fatigue** — Effort and recovery.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| exertion | 2 | unitless score, fraction or multiplier | mind.json:fatigue.exertion, ReservoirTuning.java:10, Reservoirs.java:21 |
| spent_regen | 0.3 | unitless score, fraction or multiplier | mind.json:fatigue.spent_regen, ReservoirTuning.java:11, FaunaStaminaSystem.java:43 |

**hunger** — Passive food drain.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| drain_per_day | 13 | food points/game day | mind.json:hunger.drain_per_day, FaunaNeedsSystem.java:24, FaunaNeedsSystem.java:78 |
| time_floor | 30 | food points (passive-drain floor) | mind.json:hunger.time_floor, FaunaNeedsSystem.java:25, FaunaNeedsSystem.java:81 |

**knowledge** — Alarm, courage, surprise and recent urging.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| alarm_half_life_spread | 0.4 | unitless score, fraction or multiplier | mind.json:knowledge.alarm_half_life_spread, KnowTuning.java:16, KnowTuning.java:77 |
| alarm_half_life_ticks | 400 | ticks | mind.json:knowledge.alarm_half_life_ticks, KnowTuning.java:15, KnowTuning.java:76 |
| anger_half_life_ticks | 1200 | ticks | mind.json:knowledge.anger_half_life_ticks, KnowTuning.java:17, KnowTuning.java:86 |
| cornered_turn | 0.05 | unitless score, fraction or multiplier | mind.json:knowledge.cornered_turn, KnowTuning.java:23, Knowledge.java:403 |
| courage_calm | 1.6 | unitless score, fraction or multiplier | mind.json:knowledge.courage_calm, KnowTuning.java:70, Courage.java:26 |
| courage_half_kin | 2 | nearby pack contacts | mind.json:knowledge.courage_half_kin, KnowTuning.java:69, Courage.java:22 |
| courage_lift | 0.6 | unitless score, fraction or multiplier | mind.json:knowledge.courage_lift, KnowTuning.java:68, Courage.java:18 |
| offer_shade_max | 0.9 | unitless score, fraction or multiplier | mind.json:knowledge.offer_shade_max, KnowTuning.java:54, Knowledge.java:301 |
| settle_in_ticks | 100 | ticks | mind.json:knowledge.settle_in_ticks, KnowTuning.java:25, Knowledge.java:624 |
| startle_ring | 8 | blocks | mind.json:knowledge.startle_ring, KnowTuning.java:33, Knowledge.java:429 |
| surprise_anger | 0.5 | unitless score, fraction or multiplier | mind.json:knowledge.surprise_anger, KnowTuning.java:26, Knowledge.java:447 |
| urged_ticks | 600 | ticks | mind.json:knowledge.urged_ticks, KnowTuning.java:21, Knowledge.java:358 |

**larder** — Pressure around food.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| loom_heed | 0.45 → 0.9 by guardedness | unitless score, fraction or multiplier | mind.json:larder.loom_heed, LarderTuning.java:8, Larder.java:213 |
| loom_presence | 0.85 | unitless score, fraction or multiplier | mind.json:larder.loom_presence, LarderTuning.java:9, Larder.java:208 |

**manner** — How a person presents to an animal.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| armour_weight | 0.3 | unitless score, fraction or multiplier | mind.json:manner.armour_weight, MannerTuning.java:10, Manner.java:41 |
| crouch_discount | 0.35 | unitless score, fraction or multiplier | mind.json:manner.crouch_discount, MannerTuning.java:9, Manner.java:33 |
| gain_loud | 1.8 | unitless score, fraction or multiplier | mind.json:manner.gain_loud, MannerTuning.java:17, Manner.java:91 |
| present | 0.15 | unitless score, fraction or multiplier | mind.json:manner.present, MannerTuning.java:7, CourtshipTuning.java:36 |
| reach_loud | 2 | unitless score, fraction or multiplier | mind.json:manner.reach_loud, MannerTuning.java:15, Manner.java:95 |
| soft_max_share | 0.4 | unitless score, fraction or multiplier | mind.json:manner.soft_max_share, MannerTuning.java:11, Manner.java:47 |

**memory** — Opinion storage and recall.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| away_days | 2 | game days | mind.json:memory.away_days, MemorySheet.java:9, MemorySheet.java:24 |
| dislike_kept_per_day | 0.95 | retention factor/game day | mind.json:memory.dislike_kept_per_day, SocialBookTuning.java:39, SocialBook.java:176 |
| feeling_kept_per_day | 0.85 | retention factor/game day | mind.json:memory.feeling_kept_per_day, SocialBookTuning.java:20, SocialBook.java:173 |
| kept_line | 0.2 | unitless score, fraction or multiplier | mind.json:memory.kept_line, MemorySheet.java:10, MemorySheet.java:28 |
| kept_rows | 100 | archived UUIDs | mind.json:memory.kept_rows, MemorySheet.java:8, MemorySheet.java:20 |
| recent_rows | 32 | active UUIDs | mind.json:memory.recent_rows, MemorySheet.java:7, MemorySheet.java:16 |

**obedience** — Listening, demand and absence.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| absence_power | 1.5 | unitless score, fraction or multiplier | mind.json:obedience.absence_power, ObedienceTuning.java:16, Compliance.java:32 |
| absence_ticks | 12000 | ticks | mind.json:obedience.absence_ticks, ObedienceTuning.java:15, Compliance.java:32 |
| baseline | 0.3 | unitless score, fraction or multiplier | mind.json:obedience.baseline, ObedienceTuning.java:17, Obedience.java:102 |
| c_eq_base | 0.15 | unitless score, fraction or multiplier | mind.json:obedience.c_eq_base, ObedienceTuning.java:7, Compliance.java:11 |
| c_eq_steadiness_weight | 0.15 | unitless score, fraction or multiplier | mind.json:obedience.c_eq_steadiness_weight, ObedienceTuning.java:8, Compliance.java:12 |
| c_eq_sympathy_weight | 0.1 | unitless score, fraction or multiplier | mind.json:obedience.c_eq_sympathy_weight, ObedienceTuning.java:9, Compliance.java:13 |
| d_follow_base | 0.1 | unitless score, fraction or multiplier | mind.json:obedience.d_follow_base, ObedienceTuning.java:28, Demand.java:12 |
| d_follow_danger | 0.5 | unitless score, fraction or multiplier | mind.json:obedience.d_follow_danger, ObedienceTuning.java:29, Demand.java:12 |
| d_stay_base | 0.1 | unitless score, fraction or multiplier | mind.json:obedience.d_stay_base, ObedienceTuning.java:26, Demand.java:11 |
| d_stay_threat | 0.4 | unitless score, fraction or multiplier | mind.json:obedience.d_stay_threat, ObedienceTuning.java:27, Demand.java:11 |
| late_line | 0.9 | unitless score, fraction or multiplier | mind.json:obedience.late_line, ObedienceTuning.java:14, Compliance.java:24 |
| quarrel_free | 0.5 | unitless score, fraction or multiplier | mind.json:obedience.quarrel_free, ObedienceTuning.java:25, ObedienceTuning.java:36 |
| quarrel_ordered | 0.75 | unitless score, fraction or multiplier | mind.json:obedience.quarrel_ordered, ObedienceTuning.java:24, ObedienceTuning.java:36 |
| w_anger | 0.5 | unitless score, fraction or multiplier | mind.json:obedience.w_anger, ObedienceTuning.java:12, Compliance.java:26 |
| w_fatigue | 0.25 | unitless score, fraction or multiplier | mind.json:obedience.w_fatigue, ObedienceTuning.java:13, Compliance.java:24 |
| w_fear | 0.75 | unitless score, fraction or multiplier | mind.json:obedience.w_fear, ObedienceTuning.java:11, Compliance.java:25 |
| w_hunger | 0.55 | unitless score, fraction or multiplier | mind.json:obedience.w_hunger, ObedienceTuning.java:10, Compliance.java:23 |
| word_floor | 0.6 | unitless score, fraction or multiplier | mind.json:obedience.word_floor, ObedienceTuning.java:18, Knowledge.java:1651 |

**reservoir** — Sleep recovery.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| sleep_fill_ticks | 6000 → 3000 by energy | ticks | mind.json:reservoir.sleep_fill_ticks, ReservoirTuning.java:8, ReservoirTuning.java:9 |

**rest** — Rest while ordered to stay.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| stay_drowse_ticks | 1200 | ticks | mind.json:rest.stay_drowse_ticks, ComfortTuning.java:15, Obey.java:105 |

**social** — Bond gates, betrayal and generalisation.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| grievous_damage | 8 | health points | mind.json:social.grievous_damage, SocialBookTuning.java:26, SocialBookTuning.java:53 |
| guard_level | 6 | bond level (1–10) | mind.json:social.guard_level, SocialBookTuning.java:33, LockComponent.java:146 |
| kind_acquaintances | 3 | individuals per full kind contribution | mind.json:social.kind_acquaintances, SocialBookTuning.java:24, SocialBook.java:77 |
| lock_level | 6 | bond level (1–10) | mind.json:social.lock_level, SocialBookTuning.java:34, LockComponent.java:109 |
| permanent_band | 0.5 | unitless score, fraction or multiplier | mind.json:social.permanent_band, SocialBookTuning.java:21, BegDrive.java:89 |
| side_level | 6 | bond level (1–10) | mind.json:social.side_level, SocialBookTuning.java:32, Knowledge.java:1650 |
| stickiness | 0.9 | unitless score, fraction or multiplier | mind.json:social.stickiness, SocialBookTuning.java:11, SocialBook.java:358 |

**survival** — Survival motive thresholds.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| enmity_theta | 0.45 → 0.12 by courage | drive threshold (score) | mind.json:survival.enmity_theta, SurvivalTuning.java:21, EnmityDrive.java:46 |
| pilfer_theta | 0.6 → 0.15 by boldness | drive threshold (score) | mind.json:survival.pilfer_theta, SurvivalTuning.java:50, PilferDrive.java:47 |
| prey_theta | 0.7 → 0.3 by aggression | drive threshold (score) | mind.json:survival.prey_theta, SurvivalTuning.java:14, SurvivalTuning.java:61 |
| stuck_theta | 0.5 | drive threshold (score) | mind.json:survival.stuck_theta, SurvivalTuning.java:39, FaunaMind.java:1432 |
| threat_theta_timid | 0.25 | drive threshold (score) | mind.json:survival.threat_theta_timid, SurvivalTuning.java:7, BuckDrive.java:32 |

**taming** — Request, reward, repetition and completion.

| Key within block | Default | Unit | Declaration and use |
| --- | --- | --- | --- |
| ask_line | 0.5 | unitless score, fraction or multiplier | mind.json:taming.ask_line, CourtshipTuning.java:37, Courtship.java:633 |
| ask_patience_ticks | 1200 | ticks | mind.json:taming.ask_patience_ticks, CourtshipTuning.java:69, Courtship.java:336 |
| bond_per_pay | 105 | bond points/payment unit | mind.json:taming.bond_per_pay, CourtshipTuning.java:25, Knowledge.java:346 |
| bucks_min | 1 | successful bucks | mind.json:taming.bucks_min, CourtshipTuning.java:64, Courtship.java:754 |
| bucks_spread | 2 | successful bucks | mind.json:taming.bucks_spread, CourtshipTuning.java:65, Courtship.java:754 |
| careful_ticks | 100 | ticks | mind.json:taming.careful_ticks, CourtshipTuning.java:19, Courtship.java:164 |
| company_follow | 2 | unitless score, fraction or multiplier | mind.json:taming.company_follow, CourtshipTuning.java:30, Courtship.java:691 |
| company_minutes | 15 → 30 by comfort | minutes at 1,200 ticks/min | mind.json:taming.company_minutes, CourtshipTuning.java:29, Courtship.java:699 |
| company_ticks | 1200 | ticks | mind.json:taming.company_ticks, CourtshipTuning.java:17, Courtship.java:134 |
| desire_floor | 0.1 | unitless score, fraction or multiplier | mind.json:taming.desire_floor, CourtshipTuning.java:67, Courtship.java:291 |
| familiar_line | 0.25 → 1.1 by comfort | unitless score, fraction or multiplier | mind.json:taming.familiar_line, CourtshipTuning.java:6, Courtship.java:724 |
| familiar_line_max | 0.95 | unitless score, fraction or multiplier | mind.json:taming.familiar_line_max, CourtshipTuning.java:8, Courtship.java:724 |
| familiar_line_min | 0.3 | unitless score, fraction or multiplier | mind.json:taming.familiar_line_min, CourtshipTuning.java:7, Courtship.java:724 |
| fear_damp | 0.5 | unitless score, fraction or multiplier | mind.json:taming.fear_damp, CourtshipTuning.java:48, Courtship.java:703 |
| had_ask_retain | 0.35 | unitless score, fraction or multiplier | mind.json:taming.had_ask_retain, CourtshipTuning.java:49, Courtship.java:415 |
| had_half_life_ticks | 1200 | ticks | mind.json:taming.had_half_life_ticks, CourtshipTuning.java:50, Courtship.java:43 |
| had_pay_retain | 0.65 | unitless score, fraction or multiplier | mind.json:taming.had_pay_retain, CourtshipTuning.java:41, ActMemory.java:39 |
| heed_floor | 0.3 | unitless score, fraction or multiplier | mind.json:taming.heed_floor, CourtshipTuning.java:47, Knowledge.java:1179 |
| hunger_share | 0.9 | unitless score, fraction or multiplier | mind.json:taming.hunger_share, CourtshipTuning.java:51, Courtship.java:642 |
| idle_want | 0.3 | unitless score, fraction or multiplier | mind.json:taming.idle_want, CourtshipTuning.java:68, Courtship.java:413 |
| keep_half_life_ticks | 6000 | ticks | mind.json:taming.keep_half_life_ticks, CourtshipTuning.java:26, Knowledge.java:61 |
| meal_favourite | 1.5 | unitless score, fraction or multiplier | mind.json:taming.meal_favourite, CourtshipTuning.java:39, DragonBase.java:352 |
| meal_treat | 2 | unitless score, fraction or multiplier | mind.json:taming.meal_treat, CourtshipTuning.java:40, DragonBase.java:350 |
| play_ask | 0.8 | unitless score, fraction or multiplier | mind.json:taming.play_ask, CourtshipTuning.java:52, Courtship.java:637 |
| sated_clear | 0.35 | unitless score, fraction or multiplier | mind.json:taming.sated_clear, CourtshipTuning.java:45, Courtship.java:177 |
| sated_had | 0.8 | unitless score, fraction or multiplier | mind.json:taming.sated_had, CourtshipTuning.java:44, Courtship.java:175 |
| sitting_worth | 0.12 | unitless score, fraction or multiplier | mind.json:taming.sitting_worth, CourtshipTuning.java:42, Courtship.java:602 |
| spar_hits_min | 3 | spar hits | mind.json:taming.spar_hits_min, CourtshipTuning.java:62, Courtship.java:744 |
| spar_hits_spread | 3 | spar hits | mind.json:taming.spar_hits_spread, CourtshipTuning.java:63, Courtship.java:745 |
| tag_catches_min | 2 | tag catches | mind.json:taming.tag_catches_min, CourtshipTuning.java:59, Courtship.java:734 |
| tag_catches_spread | 2 | tag catches | mind.json:taming.tag_catches_spread, CourtshipTuning.java:60, Courtship.java:735 |
| touches_to_insist | 3 | touch attempts | mind.json:taming.touches_to_insist, CourtshipTuning.java:54, CourtshipTuning.java:55 |
| unasked_share | 0.5 | unitless score, fraction or multiplier | mind.json:taming.unasked_share, CourtshipTuning.java:38, Courtship.java:680 |
| weight | 0.4 → 1.5 by receptivity | unitless score, fraction or multiplier | mind.json:taming.weight, CourtshipTuning.java:35, Courtship.java:629 |

### Fixed tuning and derived values

The table gives named fixed values in the five audited packages. The species and central tables above cover editable inputs. A declaration is evidence of a default; several constant lookups appear as numeric literals in the decompilation. The sensor and memory sections identify the corresponding live paths. Within each row the final citation locates the first field listed.

| Area | Fixed values and units | Source |
| --- | --- | --- |
| SenseTuning | `SEEN_THRESHOLD` 0.0 ratio/score, `PERIPHERAL_MIN_RATIO` 1.25 ratio/score, `ANGLE_PENALTY_MAX` 1.0 ratio/score, `BLIND_MAX_SHARE_OF_PERFECT` 0.6 ratio/score, `BLIND_PENALTY_MAX` 0.9 ratio/score | SenseTuning.java:9 |
| SenseTuning | `DARKNESS_PENALTY_MAX` 0.8 ratio/score, `MAX_LIGHT_LEVEL` 15.0 light levels, `WATER_PENALTY` 0.35 ratio/score, `SNEAK_PENALTY` 0.45 ratio/score, `REFERENCE_VISUAL_SIZE` 1.08 block² | SenseTuning.java:14 |
| SenseTuning | `SMALLNESS_PENALTY_MAX` 0.3 ratio/score, `ITEM_VISUAL_SIZE` 0.25 block², `KEENEST_EAR` 2.0 ratio/score, `SOUND_BLOCKS_PER_TICK` 17.0 blocks/tick, `GLANCE_TICKS` 40 ticks | SenseTuning.java:19 |
| SenseTuning | `GLANCE_MIN_TICKS` 6 ticks, `HEARD_FIGHT_MARK_CALM` 0.03 severity × strength, `HEARD_FIGHT_MARK_NERVOUS` 0.15 severity × strength, `HEARING_MOVE_SATURATION` 0.25 blocks/tick, `HEARING_MOVE_PENALTY_MAX` 0.6 ratio/score | SenseTuning.java:42 |
| SenseTuning | `SAME_SPECIES_HEARING` 0.1 ratio/score, `STIMULUS_INBOX` 16 events per category, `HURT_FULL_STRENGTH_FRACTION` 0.25 ratio/score, `WEAPON_MENACE` 0.5 ratio/score, `SHIELD_MENACE` 0.25 ratio/score | SenseTuning.java:47 |
| SenseTuning | `ITEM_MENACE` 0.15 ratio/score, `FULL_ARMOUR_VALUE` 20.0 armour points, `FAVOURITE_CRAVING` 1.0 ratio/score, `SPECIAL_CRAVING` 0.66 ratio/score, `GENERAL_CRAVING` 0.33 ratio/score | SenseTuning.java:52 |
| SenseTuning | `CURIOSITY_CRAVING` 0.12 ratio/score, `ITEM_SCAN_CAP` 16 ground drops | SenseTuning.java:57 |
| CompanyTuning | `PULL_WEIGHT` 0.3 ratio/score, `PUSH_WEIGHT` 0.6 ratio/score, `AVERSION_SHARE` 0.6666667 ratio/score, `HOME_RANGE` 48.0 blocks, `MISS_FADE_TICKS` 24000 ticks | CompanyTuning.java:4 |
| CompanyTuning | `STRAY_WEIGHT` 2.0 ratio/score | CompanyTuning.java:9 |
| CourtshipTuning | `COMFORT_AXES` 3.0 axes, `REST_RING` 8.0 blocks, `COMPANY_RING` 16.0 blocks, `MINUTE_TICKS` 1200.0 ticks, `MINUTE_TICKS_INT` 1200 ticks | CourtshipTuning.java:9 |
| CourtshipTuning | `SATED_COUNT` 3.74 meal-count units, `VANILLA_USE_DELAY_TICKS` 4 ticks, `TOUCH_GRACE_TICKS` 12 ticks, `MOUNT_AFTER_RUNG_TICKS` 20 ticks, `TAG_AXES` 2.0 axes | CourtshipTuning.java:46 |
| CourtshipTuning | `RODEO_AXES` 2.0 axes, `ASK_TELL_RANGE` 32.0 blocks | CourtshipTuning.java:66 |
| CrowdingTuning | `VANILLA_INTERACTION_REACH` 4.5 blocks, `HAND_REACH` 4.0 blocks, `SOLICIT_ARRIVAL_SLACK` 0.25 blocks | CrowdingTuning.java:10 |
| KnowTuning | `FIND_FAST_WINDOW_TICKS` 80 ticks, `FIND_TAU_TICKS` 40.0 ticks, `PREDICT_CAP_TICKS` 40 ticks, `SEARCH_REACH_BODIES` 2.0 body widths, `NOISE_FIND_CEILING` 0.8 ratio/score | KnowTuning.java:7 |
| KnowTuning | `ALARM_PER_CREATURE` 1.0 ratio/score, `ALARM_FIND_EXPONENT` 0.75 ratio/score, `TRAPPED_RISE_PER_TICK` 4.1666668E-4 fraction/tick, `TRAPPED_SOUR_PER_TICK` 8.333333E-5 like/tick, `MEMORY_OF_FAMILIAR` 9.0 ratio/score | KnowTuning.java:13 |
| KnowTuning | `WALKING_PACE` 0.05 blocks/tick, `STANDING_LINE` 0.005 ratio/score, `SURPRISE_TELL_TICKS` 20 ticks, `MARK_RADIUS` 6.0 blocks, `MARK_MERGE_RADIUS` 3.0 blocks | KnowTuning.java:22 |
| KnowTuning | `MARK_LIFETIME_TICKS` 6000 ticks, `MARK_CAPACITY` 8 marks, `MARK_PATH_COST` 8.0 path cost, `MARK_UNREACHABLE` 0.5 ratio/score, `FENCE_LIFETIME_TICKS` 3000 ticks | KnowTuning.java:36 |
| KnowTuning | `CURIOSITY_DWELL_TICKS` 150 ticks, `NOISE_CLEARED_RANGE` 3.0 blocks, `NOISE_SEEN_MULTIPLE` 3.0 ratio/score, `NOISE_SATURATION` 20.0 noise counts, `NOISE_QUIET_TICKS` 100 ticks | KnowTuning.java:41 |
| KnowTuning | `NOISE_DECAY_PER_TICK` 0.025 noise counts/tick, `TERRITORY_MIN_RADIUS` 16.0 blocks, `TERRITORY_MAX_RADIUS` 64.0 blocks, `TERRITORY_DRIFT_EMA` 0.05 ratio/score, `EXILE_MIN_TICKS` 72000 ticks | KnowTuning.java:46 |
| KnowTuning | `EXILE_MAX_TICKS` 168000 ticks, `FRESH_GROUND_CORE_MIN` 0.2 ratio/score, `TERRITORY_INWARD_BIAS_THRESHOLD` 0.7 ratio/score, `GROUND_PROBE_PERIOD` 100 ticks, `GROUND_SCAN_STEP` 2 blocks | KnowTuning.java:51 |
| KnowTuning | `GROUND_CANDIDATE_CAP` 24 candidate target, `SHELTER_MIN_SCORE` 1.5 shelter points, `SHELTER_SEARCH_SHARE` 0.5 ratio/score, `BED_SEARCH_PERIOD` 400 ticks, `VOUCH_RADIUS` 6.0 blocks | KnowTuning.java:57 |
| KnowTuning | `CHEST_HALF_LIFE_TICKS` 1200 ticks, `CHEST_FORGET_TICKS` 24000 ticks, `CHESTS_KEPT` 4 chest locations, `PERCH_INVITE_TICKS` 200 ticks, `HERD_WALK` 0.05 blocks/tick | KnowTuning.java:62 |
| KnowTuning | `COURAGE_RANGE` 16.0 blocks | KnowTuning.java:67 |
| LarderTuning | `SNUB_TICKS` 6000 ticks, `SNUB_CAP` 8 item UUIDs | LarderTuning.java:6 |
| MannerTuning | `REFERENCE_SPEED` 0.36 blocks/tick, `GAIN_PRESENT` 1.0 ratio/score, `PRESS_RISE_PER_TICK` 0.0171794 fraction/tick | MannerTuning.java:12 |
| ObedienceTuning | `D_FREE` 0.0 ratio/score | ObedienceTuning.java:30 |
| SocialBookTuning | `DAY_TICKS` 24000 ticks, `BOND_LEVELS` 10 levels, `BOND_PER_LEVEL` 100.0 bond points/level, `BOND_MAX` 1000.0 bond points | SocialBookTuning.java:18 |
| FaunaTuning | `SENSE_PERIOD` 20 ticks, `THINK_PERIOD` 2 ticks, `RESERVOIR_PERIOD` 20 ticks, `FAR_THINK_DISTANCE` 48.0 blocks, `FAR_THINK_FRACTION` 0.5 ratio/score | FaunaTuning.java:4 |
| FaunaTuning | `FAR_THINK_PERIOD` 8 ticks, `LANDING_RETRY_TICKS` 10 ticks, `ROUTE_PIN_RANGE` 192.0 blocks, `FORCED_ROUTE_TICKS` 1536 ticks, `FORCED_POSE_TICKS` 1536 ticks | FaunaTuning.java:9 |
| FaunaTuning | `SETTLED_GRACE_TICKS` 20 ticks, `FLY_ON_REACH` 0.5 blocks, `DESCENT_GLIDE_RUN` 1.25 ratio, `GLIDE_HOLD_SHARE` 0.5 ratio/score, `REGARD_BRISTLE` 0.7 ratio/score | FaunaTuning.java:14 |
| FaunaTuning | `REGARD_STALK` 0.8 ratio/score, `REGARD_PLAY` 0.8 ratio/score, `REGARD_KIN` 0.5 ratio/score | FaunaTuning.java:19 |
| GazeTuning | `WINDOW_TICKS` 100 ticks, `CREATURE_SHARE` 0.7 ratio/score, `ASIDE_SHARE` 0.5 ratio/score, `ASIDE_DEG` 120.0 degrees, `ASIDE_DEG_WALKING` 25.0 degrees | GazeTuning.java:4 |
| GazeTuning | `GAZE_REACH` 8.0 blocks, `GAZE_NEAR` 2.0 blocks, `WINDOW_SALT` 3 integer, `PICK_SALT` 7 integer, `ASIDE_SALT` 11 integer | GazeTuning.java:9 |
| SeedsTuning | `SALT_STRIDE` 2654435769 integer, `SHIFT_A` 15 integer, `MULTIPLIER` -2048144789 integer, `SHIFT_B` 13 integer, `MIX64_SHIFT_A` 30 integer | SeedsTuning.java:4 |
| SeedsTuning | `MIX64_MULTIPLIER_A` -4658895280553007687 integer, `MIX64_SHIFT_B` 27 integer, `MIX64_MULTIPLIER_B` -7723592293110705685 integer, `MIX64_SHIFT_C` 31 integer | SeedsTuning.java:9 |

- Derived defaults include cornered fight line 0.4, friendship floor 0.2, calm manner 0.45, intrusion pressure 1/3 and directed-roar pressure 2/3 before strength. The roar challenge lasts round(80 × heard strength) ticks. The normal display coefficient is 0.85 and the unheld pressure half-life ranges from 48 to 112 ticks. The code's named social forget threshold 0.25 is **unused** in the supplied eviction path; that path actually uses familiarity ≥0.2. The introduction familiarity scale is 0.1. Other defaults are 0.25 grievous betrayal cost, 0.0267 like per qualifying settlement, 0.05 household like per habituation period and 0.1 play like per qualifying period. Household gain is weighted by aggression, joint walking and owner bond, wild kin progress at half the base rate, and a bond cap of one limits further qualifying kin where the species declares it (BendTuning.java:13, CourtshipTuning.java:36, CourtshipTuning.java:55, KnowTuning.java:12, Representation.java:342, MannerTuning.java:8, SocialBookTuning.java:16, SocialBookTuning.java:27, SocialBookTuning.java:40, SocialBook.java:574, Knowledge.java:314, Knowledge.java:1449, Knowledge.java:1672).
- Shelter samples the centre and the footprint at half body width (minimum 0.5 block). Roof check reaches 10 blocks; a nine-ray upward fan uses slopes 0.45 and 2.5, an eight-direction horizontal ring reaches max(1 block, 2 body widths), and rays sample every 0.5 block. Combine the least roof, enclosure, darkness and dryness across the footprint, subtract the greatest danger and floor the sum at 0 (max 4). This is local terrain knowledge even when no other animal is visible (ShelterProbe.java:9, ShelterProbe.java:24, ShelterProbe.java:35, ShelterProbe.java:74, ShelterProbe.java:84, ShelterProbe.java:110, ShelterProbe.java:132).

### Debugging what the animal knows

The supplied release has a usable forced-pose command. The more detailed mind snapshot has construction and client storage code, but no snapshot sender or call to the snapshot builder was found in the supplied Java. Treat that overlay path as **unused** here. A serialized snapshot type by itself would not establish an in-game HUD (LiberAnimalium.java:120, FaunaPoseCommand.java:29, FaunaDebug.java:90, FaunaSnapshot.java:11, FaunaDebugClient.java:22, FaunaNetwork.java:67).

| Tool | What it can distinguish | Activation, lifetime and limits |
| --- | --- | --- |
| Forced pose | Signal state versus whether the species responds visually | `/fauna force pose <flag> [held]`, permission 2, player source, nearest mind in a 96-block inflated box. Default hold true, expires at 1,536 ticks, false releases. It changes the pose override rather than installing a belief or an attacker (FaunaPoseCommand.java:29, FaunaPoseCommand.java:55, FaunaPoseCommand.java:81). |
| Snapshot and observer switch | Current and estimated coordinates, UUID, standing, visibility, confidence, sight score, age, light, crouch, water, manner, pressure and crowding, plus route, drive scores, movement and pings | Snapshot joins sorted knowledge to the visible scan. Server tracks enabled player UUIDs. Last watcher leaving clears pings. Registered toggle message accepts requests only outside production. Client considers received snapshots fresh for 1,500 ms. Global pause is checked in the ticker; its setter and the client's snapshot acceptance have no runtime caller found here (FaunaDebug.java:37, FaunaDebug.java:72, FaunaDebug.java:90, FaunaDebug.java:115, FaunaDebug.java:165, FaunaDebugToggleMessage.java:24, FaunaDebugClient.java:13, FaunaTicker.java:101). |
| Recent stimuli | Hearing strength versus wound severity and source position | While anyone watches, up to 12 sound/hurt pings per animal, life 40 ticks; separate from the 16-per-event gameplay queues. Clearing observations does not clear feelings (Perception.java:97, Perception.java:111, StimulusLog.java:14, StimulusLog.java:29, StimulusLog.java:54). |
| Decision and taming logs | Why play, rivalry, enmity or prey bids collapsed; changes in standing, chosen drive, surprise, reward and social-book storage | DriveAutopsy compares last raw to current raw when anyone watches: previous ≥0.1, current ≤0.02 and either holder or previous ≥0.25. Its cache clears when unwatched. TameLog is development-gated, MindLog shares the gate and deduplicates standing by UUID pair. RescueLog requires a class named FaunaCommand absent from the supplied debug package. It is dormant here. UrgeProbe receives before/after decisions only if a listener was installed; listener installation is unused in the supplied runtime (DriveAutopsy.java:24, DriveAutopsy.java:33, FaunaTicker.java:171, TameLog.java:7, MindLog.java:17, MindLog.java:27, RescueLog.java:9, Urges.java:50, UrgeProbe.java:14). |

Book of Dragons also registers a debug taming stick. A permission-2 player can interact with a wild dragon to set their like to 1, force the last rung or adopt directly, set bond to 1,000, supply a saddle if the slot is empty and force stay/rest. This tests an already-tamed outcome and bypasses ordinary learning. A fully bonded dragon produced this way is not evidence that feeding or witnessing works (ModItems.java:37, DragonDebugTameStick.java:28, DragonDebugTameStick.java:42).

## 3. Cost and scaling

The following costs are inferred from iteration and allocation sites. They are not measurements. Let N be active animals, V candidates in one animal's broad-phase box, K its live tracked contacts, I accepted ground items, P tracked players, and A active plus stored opinions.

| Work | Cadence, limits and scaling |
| --- | --- |
| World scan | UUID staggering spreads SENSE over 20 ticks; each animal queries living bodies and drops once per scan. The living query is reused by body and offer scans for the same entity tick and exact radius. Raw type/tag sets are cached by entity type and cleared on tag update. Head clearance caches for one tick. Each eligible player also causes a 10-block leash query. Candidate assembly and cheap scoring cost O(V); each surviving body can need up to eight visual casts plus traversed-chunk checks. Candidate and item scoring have separate ray paths. The 16-drop cap follows the world query, scoring and sort, and leaves all held offers eligible (FaunaTicker.java:94, WorldSense.java:101, WorldSense.java:170, WorldSense.java:437, WorldSense.java:481, WorldSense.java:509, WorldSense.java:544, WorldSense.java:582, FaunaWorldEvents.java:73). |
| LOD | Every entity mind tick looks for the nearest player within 1 block beyond max(48 blocks, half the server simulation distance in blocks). Beyond the threshold, KNOW and selection run at 8 ticks instead of 2. Sight, reservoirs, steering, actuation and vibration handling retain their own cadence. Consequently translating or flying farther from the player need not reduce ray volume. Deadlines use elapsed time for many decays, but individual passes and queue deliveries are discrete (FaunaTicker.java:94, FaunaTicker.java:117, AnimalHandle.java:209, FaunaBase.java:1679, FaunaNoiseListener.java:50, Knowledge.java:1095). |
| Within one think | Rewalk cached seen bodies, known contacts, available faculties and event queues. Frozen lists and temporary hash sets are recreated. A new non-prey meeting scans kind-specific contributions by iterating active and kept maps, O(A). Many per-body steps are O(K); vouching for each person can cost O(PK), checking kin bond capacity can rescan K, and testing leashed prey against all bodies can cost O(K²). Ground-pile construction does O(IK + I²); I ≤16 here. Social eviction sorts only when over capacity, up to O(K log K) even when all contacts are protected. Pair-session expiry is called per mind but swept once per distinct game tick; the company field is cached per animal age (Perception.java:42, Knowledge.java:617, Knowledge.java:1382, Knowledge.java:1672, Knowledge.java:1974, Knowledge.java:2037, SocialBook.java:58, Larder.java:150, PairSession.java:88, FaunaMind.java:922). |
| With 50–100 animals | Inferred worst case: with every animal visible to every other, a single scan cycle has N(N−1) directed body observations, 2,450 at 50 or 9,900 at 100, before items, keepers or rays. These are candidate counts, not timings or simultaneous casts. The reverse view can differ. Protected visible rows defeat the nominal species limits of 6–20. Bounded per-animal inboxes cannot bound total world event fan-out; a single hurt queries around the victim using the largest base species sight radius, and each eligible witness tests its own ray. Direct call/roar also fan out before range rejection (Perception.java:42, Knowledge.java:2037, SpeciesProfiles.java:44, FaunaWorldEvents.java:207, FaunaWorldEvents.java:265, FaunaBase.java:1234, FaunaBase.java:1926, Perception.java:130). |
| Habitat and diagnostics | Bed search inspects a two-dimensional grid over its radius before scoring the sampled candidates. `floor(candidateCount/24)` as stride can score all 47 when count is 47; 24 is a target, not a hard cap. Snapshot sorting plus a linear lookup for each known body would be O(K log K + KV) if connected. A single enabled watcher also activates the process-wide stimulus/autopsy guards for ticking animals, not just the animal under inspection (Bedding.java:97, Bedding.java:113, FaunaDebug.java:78, FaunaDebug.java:115, Knowledge.java:2016, DriveAutopsy.java:33, Perception.java:103). |

## 4. Faults, limits and emergent behaviour

- **A witnessed hit can reveal more than sight.** A sleeping or back-turned dragon can qualify for a witness event beyond its effective visual reach or behind its cone. A killing blow uses an observer-to-victim collider ray and the global maximum base radius, with no observer-specific cone/range check in that branch. An ordinary graze uses the visual ray, which passes fences. Inferred: whether a keeper gets blamed at the same spot can depend on whether the victim died. For a paddock rule about *seeing* abuse, share the ordinary visibility result or specify this exception (Perception.java:130, SpeciesProfile.java:437, WorldSense.java:92, WorldSense.java:101, FaunaWorldEvents.java:186, FaunaWorldEvents.java:265).
- **The two memory ceilings protect different things.** Visible contacts and owners escape live eviction; positive bond and tracked opinions escape working-tier pressure. Archiving is bounded, yet the learned-by-kind sum has no decay or negative-feedback term of its own. An early run of similar keepers can bias later strangers until enough contrary evidence accumulates. A zero-row read via `of` sees only the working book; `remembered` sees archived history. A caller using the wrong query can treat a known animal as a stranger (Knowledge.java:2037, SocialBook.java:58, SocialBook.java:101, SocialBook.java:184, SocialBook.java:253, SocialBook.java:318).
- **A forgotten archive can still answer.** Consolidation retains the band's entry; archive overflow clears its stamp but not its separate band immediately. The periodic sweep cleans dangling bands later. Explicit `forget` drops the working row but does not remove a stored row from the kept map. Inferred: for an archived-only UUID, an explicit forget can leave an opinion recoverable; a stale band can briefly answer after an archive eviction. Player logout deliberately preserves opinions and is a different path (SocialBook.java:101, SocialBook.java:220, SocialBook.java:253, SocialBook.java:266, SocialBook.java:567, SocialBook.java:610, Knowledge.java:373, Knowledge.java:1852, FaunaBase.java:636).
- **Harm, gifts and reports are processed by category.** Each FIFO drops its oldest entry at 16 and categories drain in fixed order. Inferred: a gift and a hit in the same think interval may be judged as a gift immediately after a hit even if the keeper gave first. Raising the far interval increases the time over which this can happen. A stray player hit with no target mark receives full blame, so the friendly-fire discount primarily helps attacks whose intended target the engine can identify (Perception.java:198, Knowledge.java:625, Knowledge.java:796, Knowledge.java:849, FaunaWorldEvents.java:259, Hurt.java:16).
- **A weak observation can give strong information.** An accepted sound from a known hidden source can restore confidence to 0.8 regardless of volume and use a current source position after travel. Seeing a sliver in the cone yields visible confidence 1. Inferred: approach can feel binary around the edge, and a hidden moving source can be localised more accurately than the underlying event warrants. Source identification, position accuracy and certainty deserve separate rules (FaunaNoiseListener.java:169, HearingSense.java:25, Knowledge.java:751, Representation.java:291, Representation.java:572, Representation.java:598).
- **Some rates depend on how often the animal thinks.** Archive wear and alarm decay use elapsed time. The cornered fear-to-anger conversion moves 5% per think, so at 100% initial fear, absent other inputs, four near thinks convert about 18.5% versus 5% for one far think over eight ticks (inferred). The class also mixes game time with mind age for some recent-hit gates: hurt stores event mind age, while the keeper-pay path compares with world time. If animal age and world time differ substantially, repeat-hit protection in that path can expire early (Knowledge.java:399, Knowledge.java:324, Knowledge.java:807, FaunaWorldEvents.java:245, MindClock.java:9, FaunaMind.java:1559, FaunaTicker.java:117).
- **Familiar does not mean harmless.** Familiarity deliberately slows memory eviction even when like is negative. Confidence about *where* someone was fades separately. Inferred: a dragon can recognise a feared regular keeper more reliably than a stranger while still losing sight of either; or a keeper standing beside a tame dragon can seem safer even before a direct gift. This combination is useful for park care, provided its cause can be read in play (Representation.java:462, SocialBook.java:352, Knowledge.java:2026, Vouch.java:12).
- **Several apparent features are only data or hooks.** The template is unused. Its values do not fill missing fields in the other ten profiles; those use Java defaults (SpeciesProfiles.java:67, SpeciesProfile.java:413). The grazer nature is unused by these ten. Bed's tag codec has no live bedding save/load caller in the supplied path. The ordinary snapshot pipeline and external urge subscription are unused as described above. A trait-sensitive hostility rule does not by itself prove that a given species fights the player; the species relation, actual perceived individual, learned response and drive bid all intervene (SpeciesProfiles.java:67, Natures.java:108, DragonNatures.java:54, Bed.java:19, Faculty.java:14, FaunaMind.java:1595, FaunaDebug.java:90, UrgeProbe.java:14, Knowledge.java:1251, FaunaTicker.java:171).


## 5. Comparison with Project Nublar

“Nublar today” describes the current **plan** unless the cell explicitly says implemented. F2.6's own implementation note says detection chance and taming do not work in its recorded baseline. The earlier reconciliation and AI survey supply implementation context; newer F2 decisions govern where they disagree, notably scent, vision genes, territory and duration of danger memory. Search covered feature-specs.md, engineering-backlog.md and art-list.md for sight/view cone/LOS, hearing/noise/vibration, last seen/search, danger/attacker/witness/grudge, trust/reputation/familiarity/forgiveness, group panic/courage, debug/observer and keeper/feeder. Package names below refer to the current F sections (feature-specs.md:3159, feature-specs.md:3212, engineering-backlog.md:4828, engineering-backlog.md:5477, ai-behaviour-genetics-reconciliation.md:88, ai-behaviour-genetics-reconciliation.md:308, Entity AI and behaviour comparison.md:205, art-list.md:1354).

| Item | What the mod does | Nublar today | Verdict | Why it matters in game (inferred) | Nublar package |
| --- | --- | --- | --- | --- | --- |
| Basic player detection | Scores head-relative angle, distance, light, water, crouch and size, then requires LOS (SightSense.java:12, WorldSense.java:473). | F2.6 already specifies species cone, cached LOS, sneak range ×0.8, weather, night factor, timed awareness rolls and distinct activity chances. D15, D162, D262 (engineering-backlog.md:5486, feature-specs.md:3159). | Nublar equal or stronger | Nublar already gives the keeper cover, stance, weather and activity choices. | F2.6 Detection |
| Direction of approach | Deadly Nadder loses visual score at the middle of its perfect cone due to an 18° blind spot (SightSense.java:81, species/deadly_nadder.json:senses.blindSpot). | F2.6's per-species cone and nocturnal factor exist; a central muzzle shadow inside that cone is not in plan. D162, D262 (engineering-backlog.md:5487). | worth adding onto Nublar's version | For an anatomically appropriate species, a keeper's approach from the side can be easier for the animal to see than an approach straight ahead. | F2.6 Detection, species data in F2.1 |
| What an animal can hear while moving | Listener motion drops useful range to 40%; ordinary kin noises have 10% range, calls are exempt (HearingSense.java:12). | F2.6 has species event tags, radius and a 40-tick hearing cooldown. D15, D162. Listener-speed masking is not in plan (engineering-backlog.md:5487). | worth adding onto Nublar's version | A stationary lookout can hear a quiet approach while the rest of a moving herd masks it. Keep D63 alarm calls intelligible. | F2.6 Detection |
| Following a lost subject | Estimates motion for at most 40 ticks; confidence falls quickly then slowly; checking an empty predicted spot can end the search (DriftEstimator.java:12, Representation.java:462, Knowledge.java:1067). | F2.0/F2.6 already search the last seen spot, explicitly replacing scent. D16; repeated hunt failure has its own cutoff D389 (feature-specs.md:3162, engineering-backlog.md:7602, engineering-backlog.md:4989). | worth adding onto Nublar's version | An animal can check the next few steps around cover and give up when the spot is visibly empty. | F2.0 hunting and F2.6 detection |
| Keeper identity, feeding and calm time | Distinct givers earn food/companionship credit; recent hurt, satiation and fear change the reward (Knowledge.java:849, Knowledge.java:1416, Courtship.java:554). | F2.6 already has capped trust per player, +1/minute, +10 per qualifying hand-feed, −10/day; F3.3 attributes feeder food to its last human filler. D286, D287, D495, D497 (engineering-backlog.md:5592). | Nublar equal or stronger | The park loop rewards caring for an animal via its feeder, and a neglected animal can refuse a keeper. | F2.6 Taming and F3.3 Feeders |
| Remembering fear separately from familiarity | Signed fear and anger outlast an incident; familiarity resists change and extends the individual's tracker lifetime (Knowledge.java:229, SocialBook.java:352, Representation.java:480). | F2.4 stress and F2.6 per-player trust already exist. Separate persistent fear/anger toward the keeper who caused an incident is not in plan. D163, D286, D498 (engineering-backlog.md:5601, feature-specs.md:1557). | worth adding onto Nublar's version | Two keepers entering the same enclosure can get different reactions without pushing the animal's global stress up for everyone. | F2.6 Taming and threat response |
| Witnessing mistreatment or a defence | Witnessing a blow against a friend can create personal anger at its attacker; defending against an enemy can earn individual credit (Knowledge.java:469, Knowledge.java:1001). | F2.5 guards young and shares alarms; F2.6 defend mode copies an owner's attacker/victim. D63, D165, D496, D498. Lasting eyewitness attribution of a third party's act is not in plan (engineering-backlog.md:5607, feature-specs.md:3157). | gap in Nublar | An animal beside the handling pen has a reason to distrust the person who hurt its companion. | F2.5 group events feeding F2.6 reputation |
| Passing danger through a herd | Samples a startle ratio and requires moving PACK contacts; nearby allies separately raise courage with diminishing returns (FaunaMind.java:388, ThreatDrive.java:134, Courage.java:13). | F2.0/F2.5 already share a herd alarm across species and react by species; carnivores add group threat and reassess. D13, D63, D218, D521, D523 (feature-specs.md:1557, engineering-backlog.md:7654, engineering-backlog.md:5245). | Nublar equal or stronger | The first lookout can move a large herbivore herd, even before one third of its members are seen running. | F2.5 Groups and F2.6 threat response |
| Remembering dangerous and useful places | Eight merging danger marks weaken over 6,000 ticks; food piles and some containers have distinct memories (Places.java:54, Places.java:125, Larder.java:150, Chests.java:44). | F2.4 specifies 6-block danger memory for a full game day; F2.4/F2.5 already retain and share food/water spots, with intelligence-based capacity and expiry. D385, D386 (engineering-backlog.md:4828, engineering-backlog.md:4989). | Nublar equal or stronger | Remembering a feeder or drink site has a direct payoff across the whole herd. | F2.4 Needs and F2.5 Groups |
| Which animals are prey | First-matching tag or type decides the prior. Opinions about other individuals of that kind can influence a stranger, except EATS (SpeciesProfile.java:234, SocialBook.java:58, Bend.java:180). | F2.1/F2.4 use clade prey preferences, avoids and never-attacks. Easier prey rank first. D438, D520. Species-wide blame of later visitors is not in plan (engineering-backlog.md:8206, feature-specs.md:1557). | does not fit Nublar | Extending one keeper's abuse to every visitor with the player entity type obscures responsibility in a multiplayer park. | F2.1 species profiles / F2.6 reputation |
| Explaining a reaction to a tester | A diagnostic row distinguishes observed position, guessed position, confidence and current standing; the owner book separately shows stored feelings and present fear/anger (FaunaDebug.java:115, RequestDragonPageMessage.java:250, DragonRelationsSpread.java:233). | F2.0/F2.1/F2.6 already reserve exact numbers for the Debug Stick and show contentment to players. D18, D149. A per-target last observation and its expiry are not in plan (engineering-backlog.md:5610). | worth adding onto Nublar's version | The tester can tell “never saw the keeper” from “saw the keeper and judged the approach safe.” | F2.1 Debug Stick and F2.6 Detection |
| Home claim, exile, flying and mounting | Territory tracks a home and exile; flight triples sight; seven standard natures support a mount stage (Territory.java:62, SpeciesProfile.java:443, DragonNatures.java:54). | F2.0/F2.6 exclude home territory and Beta flight. D165/D166, D487. Riding later is limited to Triceratops, Gallimimus and Brachiosaurus (feature-specs.md:1557, feature-specs.md:3132). | does not fit Nublar | A keeper raises an animal from fossil, DNA and egg in a paddock. A roaming dragon's range, airborne sensor budget and taming ceremony solve a different problem. | No Beta landing; later riding and Pteranodon separately |

The comparison proposes behaviour only. It requires no FAUNA dependency, model change, new animation, shader or new art. The scale considered here is an open-ended herd, including 50–100 animals; 20 is a test population. The existing Nublar decisions on effects, riding, personal space and group alarms remain the design constraints (engineering-backlog.md D355, D487, D165, D166, D63; feature-specs.md F2.0/F2.6).

