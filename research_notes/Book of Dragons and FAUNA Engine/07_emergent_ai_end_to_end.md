# 07 FAUNA Engine: the emergent AI end to end

Clean-room study notes. Both mods are All Rights Reserved. This file describes behaviour, state, steps, formulas and numbers in my own words. No code is copied. Identifiers, json keys and one-line formulas only.

Path abbreviations used in every citation:

- `F/` = `.cache/mod-research/bod-fauna/fauna/net/magister/liberanimalium/fauna/`
- `LA/` = `.cache/mod-research/bod-fauna/fauna/net/magister/liberanimalium/`
- `BOD/` = `.cache/mod-research/bod-fauna/bod/data/bookofdragons/fauna/`
- `BODJ/` = `.cache/mod-research/bod-fauna/bod/net/magister/bookofdragons/`
- `WEB/` = `.cache/mod-research/bod-fauna/web/`

"Inferred" marks a conclusion that the code implies but that I did not trace to one line. "Unused" means no caller or no data that turns it on.

---

## 1. Architecture in one page

### 1.1 Where the mind runs

- Server only. The entity's `customServerAiStep` calls the ticker once per tick (`LA/chassis/FaunaBase.java:647-663`). Every 20 ticks it also drops players that are out of sight and offline, creative or spectator from the live picture (keeps their stored opinion) (`LA/chassis/FaunaBase.java:636-645, 654-656`).
- The vanilla brain is empty (`LA/chassis/FaunaBase.java:632-634`). The whole AI is the FAUNA mind.
- The client gets only outputs: pose bit flags (`setPose`, `LA/chassis/FaunaBase.java:1835`), packed signals (stance, wariness, current activity index, the six trait values, a begging flag, a regard value) (`LA/chassis/FaunaBase.java:1883-1893`), and one-shot expression events (`LA/chassis/FaunaBase.java:1909-1913`). The animation layer reads these. No mind state runs on the client.

### 1.2 The layers and what flows between them

| Layer | Holds | Takes in | Gives out |
|---|---|---|---|
| Identity (temper) | 6 traits 0..1: aggression, bravery, dominance, energy, nervousness, sympathy | entity UUID, species trait bands | trait values to every formula (`F/identity/Temper.java:15-35`) |
| Mind sheet | every tunable number, some as lines `{lo, hi, by}` | `BOD/mind.json`, species `mind` block, the 6 traits, 6 genome stats | a per-individual value (`F/core/MindSheet.java:82-126`) |
| Sense | list of seen bodies with a sight score, seen items, queues of heard sounds, hurts, kindnesses, touches, bucks, witnessed blows, urges (16 each) | world queries, vibration events, interaction events | raw stimuli (`F/sense/Perception.java:124-155, 280-286`) |
| Knowledge | one `Representation` per known entity (live picture), a `SocialBook` (stored opinion rows), faculties (places, larder, bedding, territory, noises, chests, beckons), obedience, courtship | stimuli, temper, cornered flag, current wants | relation per entity (PACK, IGNORES, UNCOMFORTABLE, AFRAID, ATTACKS, RIVAL, EATS, PLAYS_WITH), alarm, presence, crowding, offering, asks (`F/know/Knowledge.java:617-646`) |
| Reservoir | hunger (copied from body), fatigue, company (loneliness) | asleep flag, exertion, "a cared-for mate within cohesion radius" | three 0..1 stores (`F/reservoir/Reservoirs.java:15-25`) |
| Drives | 24 built-in drives, each a bid 0..1 | knowledge + reservoirs + traits | raw bids, then smoothed bids (`F/arbiter/Arbiter.java:54-71`) |
| Arbiter | one holder drive | smoothed bids, species weights, obedience restraint | the winning drive (`F/arbiter/Arbiter.java:73-128`) |
| Behaviour (via a handoff per drive) | one running behaviour (Flee, Hunt, Contest, Shoo, Rest, Play, Solicit...) | holder drive, its subject chosen by the handoff | move verbs: go to, flee, stalk, engage, display, back, escort (`F/core/FaunaMind.java:613-643`, `F/core/Verbs.java:96-193`) |
| Maneuver | one targeted maneuver (close, arc, flank, withdraw, cover, creep, freeze, hold) | a brief: subject, situation, band, urgency, health, strain | waypoints and pace (`F/maneuver/ManeuverRunner.java:20-102`) |
| Move | route follower, async path solver, pocket (confinement) measure | waypoints | a planned route (`F/core/FaunaTicker.java:187-189`) |
| Steer | 16-slot context ring: goal interest, danger from threat points, flock cohesion and separation | route target, threat points, mates, neighbours, temper | a move intent (`F/core/FaunaTicker.java:190-207`, `F/steer/Steering.java:19`) |
| Body (actuate) | locomotion engines | move intent | motion, sprint/glide flags (`F/core/FaunaTicker.java:208-213`) |
| Animation | clips, blends | synced poses and signals | what the player sees |

### 1.3 Order inside one entity tick

`FaunaTicker.ORDER` is the enum order of `Phase` (`F/core/Phase.java`, `F/core/FaunaTicker.java:26`): IDENTITY, SENSE, KNOW, RESERVOIR, DRIVE, ARBITER, BEHAVIOR, MANEUVER, MOVE, STEER, ACTUATE.

| Phase | Runs | Work | Cite |
|---|---|---|---|
| IDENTITY | every tick | temper is cached; rebuilt only if id or species changes | `F/core/FaunaMind.java:345-355` |
| SENSE | every 20 ticks | entity box query at sight radius, sight score, item scan | `F/core/FaunaTicker.java:118, 161-163` |
| KNOW | every think | stale pair sessions swept, knowledge integrate, places, pocket stand, cage rage, startle pose | `F/core/FaunaTicker.java:216-251` |
| RESERVOIR | every 20 ticks | hunger copy, fatigue, loneliness, playful pose | `F/core/FaunaTicker.java:119, 164-167` |
| DRIVE | every think | all drives scored and smoothed | `F/core/FaunaTicker.java:171-174` |
| ARBITER | every think | holder picked, signals published | `F/core/FaunaTicker.java:175-178` |
| BEHAVIOR | every think | behaviour switch or tick, gaze, ability, medium (air or ground) | `F/core/FaunaTicker.java:179-182` |
| MANEUVER | every think | maneuver picked or ticked | `F/core/FaunaTicker.java:183-186` |
| MOVE | every think | route follow | `F/core/FaunaTicker.java:187-189` |
| STEER, ACTUATE | every tick | context steering and apply | `F/core/FaunaTicker.java:190-213` |

- A "think" is every 2 ticks, or every 8 ticks when no player is within max(48, simulation range / 2) blocks (`F/core/FaunaTicker.java:97-120`).
- Each animal's clock is offset by its UUID hash mod 20, so the 20-tick scans of a herd spread over a second (`F/core/FaunaTicker.java:95-96`).
- A downed (incapacitated) animal collapses its behaviour and skips all phases (`F/core/FaunaTicker.java:109-115`).
- Each phase has a server performance clock (`F/core/FaunaTicker.java:145-154`).

### 1.4 Inside KNOW (the part that makes behaviour emerge)

`Knowledge.integrate` (`F/know/Knowledge.java:617-646`) runs, in order: sight (new or re-sighted reps, surprise), sounds (heard reps, unknown sounds become "mysteries"), blows (being hit), meals (being fed), touches, bucks (rodeo), witnesses (blows seen on others), search (walk to last known spot), then per known rep: approach (manner and pressure), pressing (crowding pressure turned into fear or anger), respond (relation bent from stored opinion), loudness (alarm envelope), pay (taming and warming), then faculty settle, then remember (obedience, forgetting, eviction).

### 1.5 The 26 classes that carry it

| Class | Role | Entry point |
|---|---|---|
| `FaunaBase` | entity host; calls the mind; break-out | `LA/chassis/FaunaBase.java:647`, `:3469` |
| `FaunaTicker` | phase order, think rate, far throttle | `F/core/FaunaTicker.java:75, 92, 156, 216` |
| `FaunaMind` | owns all parts; behaviour switch; maneuver brief; cage fear | `F/core/FaunaMind.java:204, 613, 1316, 1340, 1444` |
| `Temper` | 6 traits from UUID within species bands | `F/identity/Temper.java:15` |
| `MindSheet` / `MindValue` | data numbers; `lo/hi/by` lines | `F/core/MindSheet.java:101, 117, 204` |
| `Perception` | stimulus queues and sight scan | `F/sense/Perception.java:124` |
| `SightSense` | sight score | `F/sense/SightSense.java:312` |
| `HearingSense` + `FaunaNoiseListener` | sound range; vibration hook | `F/sense/HearingSense.java`, `LA/body/nav/noise/FaunaNoiseListener.java:144, 169` |
| `WorldSense` | entity and item queries, raycasts | `LA/body/WorldSense.java:437, 481, 502` |
| `Knowledge` | the integrate pass | `F/know/Knowledge.java:617` |
| `Representation` | live picture of one entity | `F/know/Representation.java:291, 334, 457, 480` |
| `SocialBook` | stored opinion rows, tiers, decay, save | `F/know/SocialBook.java:170, 379, 449, 531, 626` |
| `Bend` | relation projection from like, fight share | `F/know/Bend.java:11, 52, 68, 148, 180` |
| `Manner`, `Alarm`, `Courage`, `Crowding` | manner of approach, alarm spike, kin courage, personal space | `F/know/Manner.java:30, 66`, `F/know/Alarm.java:14`, `F/know/Courage.java:13-29`, `F/know/Crowding.java:9-30` |
| `Courtship` | taming ladder and pay | `F/know/Courtship.java:66, 246, 554, 678, 686` |
| `Obedience` / `Compliance` / `Demand` | order refusal | `F/know/Obedience.java:26, 57`, `F/know/Compliance.java:10-33`, `F/know/Demand.java:9` |
| `Larder` | food items, offers, loom | `F/know/Larder.java:99, 188` |
| `Places`, `Bedding`, `Territory` | danger marks, sleep site, home | `F/know/Places.java:54, 85`, `F/know/Bedding.java:35, 72` |
| `Reservoirs` | hunger, fatigue, company | `F/reservoir/Reservoirs.java:15` |
| `Arbiter`, `BidShape`, `Election` | bid shape, smoothing, pre-emption, target switching | `F/arbiter/Arbiter.java:54, 73, 131`, `F/drive/BidShape.java:9-50`, `F/drive/Election.java:18` |
| Drives (`ThreatDrive`, `PreyDrive`, `EnmityDrive`, `RivalDrive`, `SpaceDrive`, `PackDrive`, `RestDrive`, `PlayDrive` and 16 more) | one bid each | `F/drive/ThreatDrive.java:45`, `PreyDrive.java:35`, `EnmityDrive.java:35`, `RivalDrive.java:28`, `SpaceDrive.java:34`, `PackDrive.java:33`, `RestDrive.java:35`, `PlayDrive.java:37` |
| `Natures` | which drives, behaviours and faculties a species has | `F/nature/Natures.java` (STANDARD at top) |
| Behaviours (`Flee`, `Hunt`, `Contest`, `Engage`, `Rest`, `Play`) | act on the holder drive | `F/behavior/Hunt.java:94`, `Contest.java:130`, `Engage.java:195, 313-348` |
| `ManeuverRunner` / `MoveStyles` / `Posture` | approach style choice | `F/maneuver/ManeuverRunner.java:20, 74`, `MoveStyles.java:109, 159`, `Posture.java:13` |
| `Pocket` | flood-fill confinement measure | `F/move/Pocket.java:47, 67, 148` |
| `PairSession` | global pair state: play, spar, territory contest; pecking order | `F/core/PairSession.java:13-14, 40, 88` |
| `FaunaWorldEvents` | broadcasts hurts and kills to nearby minds | `LA/event/FaunaWorldEvents.java:186-199, 207-236, 265-280` |

### 1.6 Arbitration in numbers

- Bid curve: `felt = c · x^4 / (x^4 + θ^4)` with ceiling c = 0.7, or 1.0 for urgent drives (threat) (`F/drive/BidShape.java:9-31`). θ is the trait-scaled threshold.
- A cue gate `max(cue, need²)` lets a desperate need bid without a nearby cue (`F/drive/BidShape.java:33-36`).
- Each raw bid × species weight × (1 − obedience restraint) (`F/arbiter/Arbiter.java:61`).
- Smoothing per drive and species: rise is a share of the gap per think (default 0.5), decay a fixed step per tick (default 0.005) (`F/arbiter/Arbiter.java:63-68, 189-195`). Nadder: threat rise 0.85, decay 0.0035; prey rise 0.3 (`BOD/species/deadly_nadder.json:drives.smoothing`).
- Noise floor 0.02. A challenger must beat `max(incumbent, min(1.3 · incumbent, 0.95))` (`F/arbiter/Arbiter.java:91-108, 131-133`).
- A drive with a store (hunger, fatigue, company) and `satiates` gets a random release level of 35 to 75 % of its store at entry. When the store falls to it, the holder lets go (`F/arbiter/Arbiter.java:142-167`).
- Target choice inside a drive keeps the current target unless a new one scores 2× more (`F/drive/Election.java:18-38`).

---

## 2. Scenarios traced through the code

Species for the numbers: Deadly Nadder unless named (`BOD/species/deadly_nadder.json`). Its player relation is AFRAID 0.22, same species PACK 0.6, sight 52 blocks, view cone 40/140°, blind spot 18°, hearing skill 1.45.

Two worked Nadders, A ("bold") and B ("timid"), used below. Their trait values are possible draws inside the Nadder bands (section 3):

| | aggression | bravery | dominance | energy | nervousness | sympathy |
|---|---|---|---|---|---|---|
| A | 0.40 | 0.72 | 0.90 | 0.90 | 0.45 | 0.60 |
| B | 0.12 | 0.42 | 0.60 | 0.60 | 0.78 | 0.92 |

### a. A wild animal first notices a sneaking player against a sprinting one

**What the player sees.** A sneaking player is seen later and does not make the animal turn to its footsteps. If the sneaker is first seen inside 8 blocks, the animal jolts (startled pose). A sprinting player is heard first: the animal turns to investigate the noise, sees the player farther away and shows more alarm, and a timid animal backs off.

**Chain.**

1. Sight every 20 ticks. Score = `1 − d/52` minus angle penalty (0 inside 40°, rising to 1 at 140°), minus muzzle penalty (up to 0.9 inside the 18° blind cone), minus darkness (up to 0.8 by light level), minus smallness (up to 0.3), minus 0.35 in water, minus 0.45 when sneaking. Seen if > 0 (`F/sense/SightSense.java:312-410`). So a sneaking player in front at full light is seen only inside about 0.55 × 52 ≈ 29 blocks; a standing or sprinting one up to 52 (inferred from the formula).
2. Hearing. A step vibration is dropped when the source is sneaking (`LA/body/nav/noise/FaunaNoiseListener.java:160`). Steps are LOCOMOTION, loudness 12; range = 12 × 1.45 × (1 − 0.6 × own-speed share) = 17.4 blocks for a still Nadder (`F/sense/SenseTuning.java:21-37`, `F/sense/HearingSense.java`). A step from a stranger does not create a known individual. It becomes a "mystery" noise (`F/sense/HearingSense` via `F/api/HeardSound.java:16-22`, `F/know/Knowledge.java:742-758`). More than one mystery gives the noise drive a bid of `0.2 · bravery · sqrt((n−1)/19)`: the animal walks to look (`F/drive/NoiseDrive.java:26`).
3. Manner of the approacher. Approach share = closing speed / 0.36 blocks per tick. Bearing = `0.15 + 0.85 · approach²`, × 0.35 when sneaking (`F/know/Manner.java:30-34`, `BOD/mind.json:manner.crouch_discount`). A held weapon or shield adds menace (0.5, 0.25), armour adds up to 0.3 (`F/sense/SenseTuning.java:50-53`, `BOD/mind.json:manner.armour_weight`). Manner above the neutral 0.15 raises alarm reach up to 2× and gain up to 1.8× (`F/know/Manner.java:88-99`, `BOD/mind.json:manner.reach_loud, gain_loud`).
4. Alarm spike = relation intensity × find^0.75 × `1/(1+(d/(52·reach))²)` × gain × (1 − shade) (`F/know/Alarm.java:14-38`). At 20 blocks: sneaking walker ≈ 0.22 × 0.87 = 0.19; sprinter ≈ 0.22 × 0.96 × 1.8 = 0.38.
5. Threat drive: store = sum of alarm × fear share × a distance factor (full inside 24 × (1 + fear/2) blocks, zero at 1.5× that) (`F/drive/ThreatDrive.java:66-92`). θ = lerp(timidity, 0.728, 0.25) × health condition (`F/drive/ThreatDrive.java:60-64`, `F/drive/SurvivalTuning.java` max theta). A: θ 0.594. B: θ 0.451. Urgent bid × weight 1.15: A sneaker 0.012 (below the 0.02 floor), A sprinter 0.165; B sneaker 0.035, B sprinter 0.386.
6. Surprise. A rep that becomes visible after the animal has been awake 100 ticks is "sprung". Surprise = (1 − how well it already knew where the player was) × closeness inside 8 blocks × (1 − trust) (`F/know/Knowledge.java:432-458, 690-724`, `BOD/mind.json:knowledge.startle_ring, settle_in_ticks`). Fear jolt = surprise × nerve gain (0.6..1.4 by nervousness); 90 % of it is a short stir, 10 % is learned into the stored row (`BOD/mind.json:acts.surprise.learned`). Startled pose for 20 ticks (`F/core/FaunaMind.java:405-409`, `F/know/Knowledge.java:460-462`).

**Trait flips.** Nervousness widens surprise and alarm half-life. Bravery moves θ. A sneaker that blunders into 8 blocks gets a bigger jolt from a nervous animal than a sprinter heard from afar. Kin within 16 blocks raise courage and so θ (section h).

**Emergent or scripted.** Emergent. No rule says "sneaking is safer up to X". The trade-off (later detection but bigger surprise when close) falls out of the sight penalty, the silent step, the bearing discount and the surprise formula together.

### b. The same player returns each day with food: fear to acceptance to a tame

**What the player sees.** Day 1: the Nadder backs away, watches, sometimes warns. The player stands calm with food; the Nadder "asks" (the Book shows the ask) for an approach, a meal, a touch. Its warnings fade, it lets the player close, then follows and plays. When it is a packmate and familiar enough, it accepts a mount; after 1 to 3 bucks survived, it is tamed.

**Chain.**

1. Meeting. The species word for players is AFRAID 0.22. The stored row starts with fear 0.22 (`F/know/Knowledge.java:193-204, 1556-1577`). A new player's static relation is also bent by the "kind lean" from every other player this animal remembers (section 4.4) (`F/know/Bend.java:180-207`, `F/know/SocialBook.java:58-79`).
2. Courting is on for any player while the animal is tameable and unowned (`F/know/Knowledge.java:119-121`).
3. Every pass while calm: company pay. Familiarity per minute = familiar line ÷ company minutes × damp(fear). Like per minute rises toward the pack line by `0.25 · familiarity · minutes` (`F/know/Courtship.java:686-696`, `F/know/Knowledge.java:1416-1432`). Calm means manner ≤ 0.45 (three times neutral), not being warned off, no territory contest, not hit in the last 100 ticks, not walled in, and visible or within 16 blocks (`F/know/Knowledge.java:490-505, 1416`, `F/know/CourtshipTuning.java` CALM_MANNER, CAREFUL_TICKS).
4. Careful approach: 100 ticks of slow closing (or sneaking outside the respect line) pays a HEED act, units = max(1 − nervousness if closing else nervousness, 0.3) (`F/know/Knowledge.java:1163-1180`, `F/know/Courtship.java:163-170`).
5. Act pay = base × pace × units × weight(receptivity) × ask factor × damp(fear) (`F/know/Courtship.java:678-684`). Bases: meal 0.05, heed 0.12, gift 0.16, defend 0.15, hunt together 0.15 (`BOD/mind.json:acts.*`). Weight = lerp(receptivity, 0.4, 1.5) (`BOD/mind.json:taming.weight`). Ask factor = (0.5 + 0.5 × want) × (1 − recent "had") (`BOD/mind.json:taming.unasked_share`). An asked act pays want 1. Each pay also eases fear and anger by 1.25 × the pay (`F/know/SocialBook.java:379-389`). Gains shrink as like grows: × lerp(like, 1, 0.25) (`F/know/Courtship.java:706-708`).
6. Relation bands while the underlying relation is still negative (AFRAID 0.22): like ≥ 0.22 UNCOMFORTABLE, ≥ 0.275 IGNORES, ≥ 0.33 PACK (`F/know/Bend.java:52-118`, `BOD/mind.json:bend.tolerance_span`). A 0.1 slack keeps a reached band (hysteresis).
7. Ladder (`F/know/Courtship.java:58-84`): rung 0 → 1 when the relation turns PACK. Rung 1 → 2 when familiarity ≥ familiar line = lerp(comfort, 0.25, 1.1), clamped 0.3..0.95 (`BOD/mind.json:taming.familiar_line*`). Non-rideable species tame at rung 2. Rideable species need a rung 3: survive 1 + min(2, floor(3 · (aggression + dominance)/2)) bucks (`F/know/Courtship.java:497-511, 752-755`). Completion calls adopt (`F/know/Knowledge.java:535-538`).
8. Asks: at rung 0 the animal asks only for approach, feeding, hunt-together or gift; at rung 1 anything but approach, rodeo or defend; at rung 2 the rodeo (`F/know/Courtship.java:378-401`). It picks the ask with the highest max(desire, 0.3) × weight(receptivity) × 0.35^(times already given) (`F/know/Courtship.java:404-423`). Desire: meal = hunger, touch = loneliness, tag and spar = contentment, rest = tired, walk = restless (`F/know/Courtship.java:441-454`). An unanswered meal, gift or heed ask lapses after 1200 ticks (`BOD/mind.json:taming.ask_patience_ticks`).

Worked estimate for B with no acts but calm presence (inferred, ignores the had memory): comfort 0.487, familiar line 0.664, company minutes 22.3. Familiarity ≈ 0.0265 per minute. Like ≈ 0.0030 × t² (t in minutes). Fear 0.22 melts in about 6 minutes by the 1.25 rule. PACK at about 10.6 minutes. Familiar line reached at about 25 minutes. Then 2 bucks. Meals and asked acts shorten each stage.

**Every way it fails.**

- Hit the animal: pay is blocked for 100 ticks; like falls by max(0.03 while courting, wound cost) (`F/know/Knowledge.java:241-243, 833-841`, `F/know/SocialBookTuning.java` betrayalCost). Half the blow's fear and anger is learned (`BOD/mind.json:acts.blow.learned`).
- Rush in while it warns: like falls by rising pressure × 0.1 (`F/know/Knowledge.java:1165-1167`, `BOD/mind.json:acts.push.like`).
- Carry a weapon, shield or armour: manner rises above 0.45, so no company pay, no heed pay, and more alarm (`F/know/Representation.java:334-336`).
- Overfeed: after "had" ≥ 0.8 the meal is sated; further meals pay nothing and only soothe (`F/know/Courtship.java:172-182, 569-572`, `BOD/mind.json:taming.sated_had`).
- The animal is penned in: walled-in (trapped and unowned) blocks every pay, and it sours on every stranger it sees (`F/know/Knowledge.java:173, 253-255, 1227-1234`).
- Leave for days: stored fear and anger fall to 0.85 per day away; a negative like recovers at 0.95 per day; positive like and familiarity do not fall (`F/know/SocialBook.java:170-182`). If familiarity is below 0.2 after 2 days unseen, the row is dropped and its lesson goes into the "player kind" lean (`F/know/SocialBook.java:531-587`). The rung survives in the courtship table unless 16 other courters push it out (`F/know/Courtship.java:757-773`).
- Peaceful difficulty: anger toward players reads as fear instead (`F/know/Bend.java` peaceful, `F/know/Knowledge.java:1266`).

**Emergent or scripted.** Mixed. The like, fear and familiarity flow is general. The ladder (3 rungs, rodeo, asks) is a scripted rite on top.

### c. A player hits one member of a group

**What the player sees.** The victim flinches, flees or turns on the player by its own nerve. Every packmate that saw the blow turns hostile at once and may attack. A few minutes later the bystanders are wary again but less angry. Two days later they are calmer still, but not trusting.

**Chain.**

1. Every hurt of any living thing is broadcast to all minds within the largest species sight radius (`LA/event/FaunaWorldEvents.java:207-236, 265-280`). A mind accepts the witness only with a clear sight line and within its own sight radius (`F/sense/Perception.java:212-224`).
2. Victim (`F/know/Knowledge.java:768-847`): severity = damage share; fight share = clamp((mean(courage, aggression) − 0.5 + 0.1)/0.2) × health condition (`F/know/Bend.java:11-15`, `BOD/mind.json:bend.fight_line, fight_band`). Fear jolt = severity × (1 − share + share × (1 − health)) × nerve gain; anger jolt = severity × share; half of each is learned (`F/know/Bend.java:27-29`). Like falls by the wound cost. A: share 0.8, mostly angry. B: share 0, pure fear.
3. Bystander that cares (the victim is PACK to it, or liked above 0.5) (`F/know/Knowledge.java:1830-1833`): the attacker is bent to ATTACKS (or RIVAL if same species) at max(current, 0.4 + severity), and stored anger rises by 0.25 × that (`F/know/Knowledge.java:1024-1054`, `F/know/Bend.java:148-151`, `BOD/mind.json:bend.defend_floor, acts.witness.learned`). This does not read the bystander's courage. Its enmity bid does: θ = lerp(courage, 0.45, 0.12) (`F/drive/EnmityDrive.java:45-47`).
4. A kill seen by a caring bystander bends the killer to ATTACKS at full severity 1.0 (`F/know/Knowledge.java:1805-1814`, `LA/event/FaunaWorldEvents.java:186-196`).
5. Not caring: a stray blow only teaches a little anger (`F/know/Knowledge.java:1039-1046`). Bystanders out of sight only hear combat and mark the place as dangerous (3 to 15 % per blow by nervousness, fades over 6000 ticks) (`F/know/Places.java` integrate, `:54-84, 125-132`).
6. Herd panic: if 34 % or more of packmates were startled in the last 30 ticks, the fraction is added to every member's threat store, and a flee heading is taken from the startled mates' velocities (`F/core/FaunaMind.java:388-403`, `F/drive/ThreatDrive.java:66-76, 94-97`, `F/know/Herd.java:36-56`).
7. Later the same day: the live stir decays (anger half-life 1200 × lerp(aggression, 0.6, 1.4) ticks) (`F/know/KnowTuning.java:85-87`). The stored part stays. For a Nadder the stored fear of players (0.22) usually stays above the stored anger, so the relation returns to AFRAID with a higher alarm (inferred from `F/know/Knowledge.java:206-219`).
8. After two days away: stored fear and anger × 0.72 (0.85²) (`F/know/SocialBook.java:170-182`). If the bystander's familiarity with that player was under 0.2, the row is dropped after 2 days unseen and becomes part of the lean against all players (`F/know/SocialBook.java:101-115, 531-587`).

**Trait flips.** Courage (bravery + kin + sympathy) decides attack against flee. Aggression lengthens grudges. Nervousness lengthens fear.

**Emergent or scripted.** Emergent, with one hard-coded rule: a seen blow on a cared-for animal sets hostility at a floor of 0.4 + severity.

### d. Two animals of the same species meet

**What the player sees.** It depends on the species word. Nadders, Gronckles, Stingers, Terrors meet as packmates and drift together. Night Furies and Skrills keep a distance and push each other off. Nightmares and Whispering Deaths posture, then fight until one yields and leaves.

**Chain.**

1. Species word (`BOD/species/*.json:relations`, target `#fauna:same_species`): PACK 0.55..0.95 for six species, UNCOMFORTABLE 0.55/0.6 for Night Fury and Skrill, RIVAL 0.75/0.6 for Nightmare and Whispering Death.
2. PACK: cohesion pulls inside 2.5 × width × 4 blocks, separation inside 2.5 × width (`F/steer/Flock.java:14-20`). Loneliness fills at 0.0033 per 20 ticks apart and drains at 0.0167 together (`F/reservoir/ReservoirTuning.java`). Pack drive bid = felt(loneliness, θ = 0.75 − 0.5 × sympathy) gated by distance beyond the flock radius (`F/drive/PackDrive.java:33-47`, `BOD/mind.json:drives.pack_theta`).
3. Becoming companions: each 1200 ticks of peaceful sight, a same-species non-pressable mate is warmed by 0.025 (household rate 0.05 ÷ 2 for wild kin) up to the pack line (`F/know/Knowledge.java:1476-1483, 1672-1688`, `BOD/mind.json:acts.household.*`). Playing together warms 0.1 per period (`F/know/Knowledge.java:1485-1489`). Like ≥ 0.5 makes a "friend": the friend drive seeks that individual when lonely, and it is "cared for" (defended) (`F/drive/FriendDrive.java:30-65`). `social.bonds` caps how many friends (Nightmare 1, Night Fury 1) (`BOD/species/monstrous_nightmare.json:social.bonds`, `F/know/Knowledge.java:1686-1700`).
4. UNCOMFORTABLE: the mate is crowdable. Crowding press = (depth inside personal space)² × manner × find (`F/know/Crowding.java:30-33`). Space drive θ = 0.8 − 0.7 × aggression × (1 − sympathy); behaviour Shoo (`F/drive/SpaceDrive.java:34-66`, `F/drive/SocialTuning.java:105-111`). Pressure that persists while warned turns into ritual anger (`F/know/Knowledge.java:1202-1225`).
5. RIVAL: same-species anger is "ritual" (`F/know/Knowledge.java:1593-1595`). Rival drive bid needs ritual anger × alarm × presence × depth inside a territory radius scaled 0.75..1.25 by dominance; θ = 0.7 − 0.5 × aggression; an animal that would yield at its present health does not start (`F/drive/RivalDrive.java:28-71`). Contest: display for 60 ticks (200 if refereed) at a ring 8→4 blocks by confidence; back down if the dominance gap ≤ −0.35; then duel up to 6000 ticks; yield when health ≤ lerp(bravery, 0.65, 0.5) + 0.1 × exchange deficit (`F/behavior/Contest.java:172-224`, `F/behavior/Duel.java:21-32`). Dominance score = 0.5 dominance + 0.3 size + 0.2 health (`F/drive/SocialTuning.java:92-95`). Loser: AFRAID of the winner, like lowered by 0.5 × fear (`F/know/Knowledge.java:1722-1733`), withdraws to 48 blocks and is exiled from the winner's area for 3 to 7 days (`F/nature/ContestHandoff.java:90`, `F/know/KnowTuning.java:50-51`, `F/know/Territory.java:143-149`). Both sides warm by 0.027 per settlement (`F/know/Knowledge.java:1772-1792`), so repeated contests can settle into tolerance (inferred).
6. Sparring between two animals: not found. The spar drive only takes a partner who "asked" for a spar, which only a courting player does (`F/drive/SparDrive.java:26-60`).

**Emergent or scripted.** Emergent from the species word plus general rules. The contest has a scripted sequence (display, duel, submit).

### e. A hungry animal finds food that another animal or a player guards

**What the player sees.** A dragon hesitates at a pile while another creature stands on it, and goes for food that nobody stands by. A Terrible Terror snatches food from a player's hand when hungry and bold enough. Nobody defends a pile as theirs.

**Chain.**

1. Food items within sight are scored by craving: favourite 1.0, special 0.66, general 0.33, curiosity 0.12 (`F/sense/SenseTuning.java:54-57`). Items within reach group into piles (`F/know/Larder.java:149-185`).
2. Loom of a pile = worst over known non-prey reps of (depth inside the animal's personal space around the item)² × regard × presence. Regard = max(lerp(manner above neutral, 0.85, 1), alarm). The pile's loom × heed = lerp(guardedness, 0.45, 0.9) (`F/know/Larder.java:188-214`, `BOD/mind.json:larder.loom_heed, loom_presence`).
3. Forage bid = craving × (1 − loom) × nearness × appetite × keenness × 0.7 (`F/drive/ForageDrive.java:30-57`). Keenness = lerp(felt(hunger, prey line), 0.35, 1).
4. Tethered or leashed live prey is "provided" and looms by who stands near it and by the leash holder's manner (`F/know/Knowledge.java:1974-2001`), so bait is taken when the provider steps back (inferred).
5. Pilfer (Terrible Terror only: `BODJ/entity/base/dragon/DragonNatures.java:31-36`): need = offer worth × keenness × (1 − like toward the holder); θ = lerp((bravery + aggression)/2, 0.6, 0.15) (`F/drive/PilferDrive.java:31-48`, `BOD/mind.json:survival.pilfer_theta`). Only food held by a player counts (`F/drive/PilferDrive.java:50-72`).
6. Refused food: a giver whose food was refused is snubbed for 6000 ticks, at most 8 snubs (`F/know/Larder.java:62-71`, `F/know/LarderTuning.java`).

**Where the chain stops.** No drive or behaviour claims or defends a food pile. "Guarding" is only the deterrent effect of presence in the eater's mind.

**Emergent or scripted.** Emergent.

### f. A tamed animal told to stay or follow while hungry, afraid or angry

**What the player sees.** A fresh tame often refuses an order when frightened ("disobeys" feedback), and the player must wait 2 s before giving the same order. A well-bonded tame obeys under the same fear. When it stays, hunger and play are held down; fear is only half held.

**Chain.**

1. Compliance = ceiling × mood × absence (`F/know/Obedience.java:26-53`).
   - Ceiling = nature + (1 − nature) × bond/1000, nature = 0.15 + 0.15 × (1 − nervousness) + 0.1 × sympathy; × (1 − estrangement/0.5) when the owner is negative to it (`F/know/Compliance.java:10-20`, `BOD/mind.json:obedience.c_eq_*`).
   - Mood = product of `1 − w · feltUrgent(need, line)` for hunger (w 0.55, line = prey line), fatigue (0.25, line 0.9), fear (0.75, line = threat θ), anger (0.5, line = rival θ) (`F/know/Compliance.java:22-27`, `F/know/Knowledge.java:1530-1551`).
   - Absence = 0.5^(ticks since the owner was last sensed ÷ (12000 × bond level^1.5)) (`F/know/Compliance.java:29-33`).
2. Demand: stay = 0.1 + 0.4 × worst alarm; follow = 0.1 + 0.5 × danger at the owner's spot × (1 − bravery) (`F/know/Demand.java:9-15`).
3. Obeys if max(compliance, 0.3) ≥ demand (`F/know/Obedience.java:57-59, 107-109`). So below 0.5 worst alarm a stay is always obeyed. A refusal locks that order out for 40 ticks (`LA/chassis/component/CommandComponent.java:198-210`).
4. Every order first calls off fights with housemates and with animals the owner vouches for (`LA/chassis/component/CommandComponent.java:221-226`, `F/know/Knowledge.java:1656-1670`).
5. While ordered (not FREE), drives are restrained by compliance × hold share: prey, forage, play, pack, friend, explore, wander, noise, beg, perch, pilfer, bring held whole; threat and rest held half; space held 0.75 (free 0.5) (`F/core/MindContext.java:180-187`, `F/know/ObedienceTuning.java` held). The command drive bids compliance × 0.7 (`F/drive/CommandDrive.java:24-26`).
6. Rattle-Staff orders skip the check unless threat fear ≥ 0.5 (`LA/chassis/component/CommandComponent.java:177-196`).

Worked: B, bond 0, alarm 0.7 from a skeleton. Nature 0.275. Mood: fear 0.7 vs θ 0.451 → felt 0.85 → factor 0.36. Compliance ≈ 0.10 → listens 0.3. Stay demand 0.38 → refused. Same B at bond 500 (level 6): ceiling 0.64, compliance 0.23 → still 0.3 → refused. At bond 900: ceiling 0.93 × 0.36 = 0.33 → refused (0.33 < 0.38). With the alarm at 0.5: demand 0.3 → obeyed at any bond.

**Emergent or scripted.** Formula-driven refusal from general state. Not a script, but not emergent behaviour either: it is one check per order.

### g. A predator hunts

**What the player sees.** A hungry dragon patrols. It picks the nearest, most visible, least guarded prey, keeps that one unless a much better one appears, and approaches by its own style: a bold one walks straight in, a timid one creeps, both strike at close range. It gives up when it cannot reach or loses track.

**Chain.**

1. Prey bid = felt(max(hunger, provided) × appetite, θ = 0.7 − 0.4 × aggression) × gate(attraction, need) (`F/drive/PreyDrive.java:35-46`). Appetite falls while aroused (`F/drive/Arousal.java:30-50`).
2. Attraction per prey = relation intensity × presence × (0.25 if proved unreachable in the last 200 ticks) × (1 − loom) ÷ (0.5 × d^1.5 + 0.5) (`F/drive/PreyDrive.java:79-102`). Switch only if 2× better (`F/drive/Election.java:18-38`).
3. Hunger changes the relation: a well-fed animal can see prey as a toy (PLAYS_WITH) when it plays rough and play want > hunger (`F/know/Bend.java:121-140`). The species can also define a sated relation (`F/know/Representation.java` staticRelation).
4. Hunt behaviour: out of contact (not visible for 80 ticks) it walks to the estimate and searches with the ALERT pose (`F/behavior/Hunt.java:56-58, 94-112`). In contact it elects a weapon, sets commitment, and asks to "stalk" (HUNT situation) at a band from the engage logic (`F/behavior/Hunt.java:113-129`). No prey: patrol every 40 to 160 ticks by hunger (`F/behavior/Hunt.java:80-85, 137-150`).
5. Style choice (`F/maneuver/ManeuverRunner.java:74-102`, `F/maneuver/MoveStyles.java:109-170`): score = species aptitude × trait prior × posture affinity, +8 % for the incumbent. HUNT posture = (radial 1, tangential 0, covert 0.5 + 0.15 × timidity + 0.1 × being watched, grip 0.19 + 0.1 × aggression) (`F/maneuver/Posture.java:13-20`). Priors: close 0.7 + 0.4 bravery + 0.2 aggression; arc/flank 1.1 − 0.2 bravery + 0.2 nervousness; withdraw 1.2 − 0.4 aggression; cover/creep/freeze 0.8 + 0.5 nervousness − 0.2 bravery; hold 0.7 + 0.3 bravery + 0.3 aggression (`F/maneuver/MoveStyles.java:159-170`). Nadder aptitudes: close/arc/flank 1.1, withdraw/hold 1.0, freeze 0.9, cover 0.8, creep 0.7 (`BOD/species/deadly_nadder.json:movement.styles`).
   - A: close 0.545, withdraw 0.298, flank 0.295, cover 0.293, creep 0.482 → walks straight in.
   - B: close 0.421, creep 0.588 → creeps.
   - Inside spring range, cover, creep and freeze are not allowed; in the air, hold, freeze, cover and creep are not allowed (`F/maneuver/MoveStyles.java:120-126`).
6. Strike: engage and strike at contact range (`F/behavior/Engage.java`). Commitment target = mean(aggression, bravery) × (0.35 + 0.65 health) − observed × nervousness × 1.4; it rises at 0.02..0.12 by bravery and falls twice as fast (`F/behavior/Engage.java:195-208`).
7. Giving up: unreachable gate 0.25 (`F/drive/PreyDrive.java:91`); searching an empty estimate for 150 × bravery ticks marks the target lost (`F/know/Knowledge.java:1061-1089`); find then decays as 80/age (`F/know/Representation.java:462-474`); hunger release at 35 to 75 % of the entry level after a meal (`F/arbiter/Arbiter.java:156-167`).
8. Hunt together: a courting player who asked HUNT_TOGETHER within 16 blocks lifts the bid to 0.35 × need (`F/drive/PreyDrive.java:30-42`); blows by that player on the hunted target pay like (`F/know/Knowledge.java:469-488`).

**Emergent or scripted.** Target choice and style are emergent from scores. There is no pack coordination: no shared target, no flank slots. Each pack member runs its own hunt; any coordination is a side effect of cohesion steering (inferred: no code passes a target between minds).

### h. A cornered or wounded animal

**What the player sees.** A wounded dragon flees sooner and fights less. A dragon that cannot get away (its routes keep failing, or it is penned) turns fearful energy into anger and fights back. With packmates nearby it holds its ground longer and calms faster. Penned long enough, it smashes the blocks around it (if the world rule allows).

**Chain.**

1. Wounds: threat θ × condition(health) = 0.35 + 0.65 × health, so a half-health animal has θ × 0.675 (`F/drive/ThreatDrive.java:60-64`, `F/know/Bend.java:22-25`). Fight share × the same condition (`F/know/Knowledge.java:410-412`).
2. Cornered = stuck pressure ≥ 0.5. Each failed route adds 0.2; each think decays it × 0.97 (`F/core/FaunaMind.java:1413-1433, 1216-1238`). So about 3 failures in a row.
3. While cornered: each think turns 5 % of live fear into anger toward that rep (not toward the owner) (`F/know/Knowledge.java:399-408`, `BOD/mind.json:knowledge.cornered_turn`), and the fight line drops from 0.5 to 0.4 (`F/know/BendTuning.java` CORNERED_LINE, `BOD/mind.json:bend.cornered_relief`). A: cornered fight share 1.0. B: 0 alone; 0.25 with two kin near.
4. In a pen (pocket trapped), flee goes to the cell of the pocket farthest from the threat (`F/core/Verbs.java:119-122`, `F/move/Pocket.java:148`).
5. Courage from kin: visible PACK mates within 16 blocks lift courage by 0.6 × sympathy × kin/(kin + 2) of the missing bravery (`F/know/Courage.java:13-35`). Fear decays faster by a factor 1 + 1.6 × lift (`F/know/Knowledge.java:1103-1104`). A visible owner lifts by 0.6 × bond/1000 (`F/know/Knowledge.java:365-370`).
6. Fight break: frustration rises 0.02 per think while hurt without landing, −0.4 per landed blow, −0.005 otherwise. Past a patience line (not while hunting) the animal backs out to a wide band; if hit while backing out it turns and commits (`F/behavior/Engage.java:313-348`).
7. Cage fear: while trapped, a danger mark grows at the pen centre at 0.00042 per tick × (1 − fatigue) × (1 − hunger) × (1 − owner bond) (`F/core/FaunaMind.java:1444-1453`). It feeds the threat store (`F/drive/ThreatDrive.java:66-76`). When cage danger × fight share ≥ rival θ, the animal breaks blocks within 1.5 blocks every 40 ticks, if the world allows block breaking (`F/core/FaunaMind.java:1461-1465`, `F/core/FaunaTicker.java:246-248`, `LA/chassis/FaunaBase.java:3469-3483`). Trapping is a flood fill against the species territory radius × a confinement scale (`F/move/Pocket.java:67-70`).

**Emergent or scripted.** Emergent. "Cornered" is detected from failure, not from geometry.

### i. Day and night, tiredness, sleep site, roost, waking

**What the player sees.** Day species doze off around dusk at slightly different times each; night species the reverse. A tired dragon looks for a roofed spot near its group, or goes to its roost, and sleeps near its mates. It does not settle while something threatening is close. It wakes when rested or when a stronger need pre-empts the sleep.

**Chain.**

1. Sleep phase: 1 in the inactive half of the day, 0 in the active half, ramping over the last 2000 ticks; each individual shifts its clock by up to ±1000 ticks (`F/api/DayCycle.java:25-46`, `F/core/FaunaMind.java:1547-1549`).
2. Fatigue fills at 0.00083 per 20 ticks (full in one day) × (1 + 2 × exertion); refills while asleep in 6000 − 3000 × energy ticks (`F/reservoir/Reservoirs.java:15-21`, `F/reservoir/ReservoirTuning.java`, `BOD/mind.json:reservoir.sleep_fill_ticks`).
3. Rest bid = felt(fatigue, θ) × safety. θ: asleep 0; else lerp(phase, active θ, inactive θ), active 1.0..0.9 and inactive 0.35..0.2 by languor = 1 − energy (`F/drive/RestDrive.java:35-50`). Safety = 1 − (threat store + anger + per-rep anger alarm + unease from any rep that is too close and not liked) (`F/drive/RestDrive.java:60-73`). A: inactive θ 0.335; B 0.29.
4. Site: a roost if the animal has one (`F/know/Bedding.java:52-62`). Otherwise every 400 ticks it probes roofed standable spots on a 2-block grid (at most 24) within min(nav range, sight/2), centred on the pack centroid, then territory home, then itself (`F/know/Bedding.java:72-110`). A bed must score ≥ 1.5 (`F/know/Bedding.java` confirmBed, `F/know/KnowTuning.java` SHELTER_MIN_SCORE). With no bed it walks to the pack centroid and settles within huddle radius = width × (1 + lerp(guardedness, 0.25, 1.75)) (`F/nature/RestHandoff.java`, `F/know/Crowding.java:13-15`). It gives up walking after 300 ticks and sleeps where it stands (`F/behavior/Rest.java` tick).
5. Ordered to stay: sleeps on its post (`F/nature/RestHandoff.java`).
6. Waking: no special wake rule found. While asleep the rest bid is 0.7 × safety (θ 0), so a rising threat lowers safety and the urgent threat bid passes the pre-emption barrier (inferred from `F/drive/RestDrive.java:46-50` and `F/arbiter/Arbiter.java:91-108`). The sense scan does not check sleep (`F/sense/Perception.java:124-155`), so a sleeping animal still sees (inferred: no gate found).

**Emergent or scripted.** Emergent from fatigue, phase and safety. The day phase is a scripted clock.

### j. A crowd in a small space

**What the player sees.** Packmates bunch and only side-step to avoid body overlap. Animals that are not packmates keep a personal distance and shoo each other when pushed. Tight spots with unfriendly neighbours make an animal restless and unable to rest.

**Chain.**

1. Personal space = max(width, 1) × lerp(guardedness, 3, 8) bodies, guardedness = 0.6 × (1 − sympathy) + 0.4 × nervousness (`F/know/Crowding.java:9-24`, `BOD/mind.json:crowding.*`). A 5.1 bodies, B 4.8.
2. Crowding press per rep = (depth inside space)² × manner × find (`F/know/Crowding.java:30-33`, `F/know/Knowledge.java:1182`).
3. Space drive sums press over crowdable reps: not afraid or hostile, not PACK or PLAYS_WITH, not prey, not afloat, like ≤ 0.5 (`F/drive/SpaceDrive.java:42-56`). So packmates never trigger it.
4. Persistent pressing while warned becomes fear or anger by fight share (`F/know/Knowledge.java:1202-1220`).
5. Packmates: only the flock separation (inside 2.5 × width) and the steering separation of wide visible non-player neighbours (`F/core/FaunaMind.java:373-386`, `F/steer/Flock.java:71-100`).
6. A person standing within 6 blocks of a tamed same-species animal is "vouched for": alarm toward that person is shaded by up to 0.9 × sympathy (`F/know/Vouch.java:12-27`, `F/know/Knowledge.java:1392-1404`).

**Where the chain stops.** No crowd-size limit, no stress from crowding of packmates, no splitting of over-large groups.

### k. A tamed animal's own initiative

**What the player sees.** A content tame invites its owner or a packmate to play (tag or romp). Terrors bring trinkets at bond level 7. Bonded dragons catch a falling owner (bond level 9). A tame that likes its owner turns on whoever hurts the owner, and at bond level 6 joins the owner's fights. Tames grow fond of each other over walks; old quarrels between them stay settled for a week.

**Chain.**

1. Play: contentment = rested × fed × calm × together (`F/drive/PlayDrive.java:69-75`). Bored θ = lerp(appetite, 1.5, 0.3), appetite = 0.65 sympathy + 0.35 energy (`F/drive/PlayDrive.java:61, 89-93`). A: θ 0.654; B: 0.53. Partner: someone who asked, else (aloof animals) a toy, else a person; else the nearest playful mate (`F/drive/PlayDrive.java:117-188`). Played-with cooldown lerp(appetite, 48000, 4800) ticks (`F/drive/SocialTuning.java` playedCooldownTicks).
2. Gifts: bring drive bids 0.55 when carrying, 0.3 when a gift is in sight, only after bond gate (`F/drive/BringDrive.java:12-20`, `BOD/species/terrible_terror.json:drives.gates`). Scripted.
3. Rescue: bids 1.0, instant, when the owner falls or is held, after bond level 9 (`F/drive/RescueDrive.java:12-14`, `BOD/species/deadly_nadder.json:drives.gates`). Scripted.
4. Asking: asks exist only while courting (`F/know/Knowledge.java:119-121, 1326-1343`). A tame "asks" only by begging when a player holds food (beg bid 0.15..0.35 by like) (`F/drive/BegDrive.java:34-127`).
5. Defending the owner: if the owner is liked above 0.5 (cared for), a seen blow on the owner bends the attacker to ATTACKS (scenario c step 3). If the owner hits a non-household animal while not ordered to stay and bond level ≥ 6, the victim is bent to ATTACKS at max(compliance, 0.6) (`F/know/Knowledge.java:1645-1654`, `BOD/mind.json:social.side_level, obedience.word_floor`).
6. Household rules: two tamed animals are "household" (`F/know/Knowledge.java:1597-1603`). Each peaceful 1200 ticks warms by 0.05 × (1 − 0.5 aggression) × 3 if walking together with the owner × (1 + bond) toward a pack line raised by comfort (aloof) (`F/know/Knowledge.java:314-322, 1460-1462`). A housemate fight inside a territory contest or a recent decision teaches nothing and ends in a settled pecking order kept 168000 ticks (`F/know/Knowledge.java:820-832, 1750-1770`, `F/drive/SocialTuning.java` PECKING_ORDER_TICKS). Feeding one tame warms the tames that watch toward the feeder's other tames (`F/know/Knowledge.java:1579-1591`).
7. Jealousy: not in the code (no match for jealous or envy in `LA/`).

**Finding.** "Household" means "both are tamed by anyone", not "same owner": the flag comes from any `TamableAnimal` with an owner (`LA/body/WorldSense.java:437-475`, owned field) and is not compared with the observer's owner (`F/know/Knowledge.java:1597-1603`). Two strangers' tames get household warmth and pecking-order rules. Likely unintended (inferred).

---

## 3. Genetics into mind

### 3.1 What actually feeds traits

- Personality (the 6 traits) comes from the entity UUID, not the genome. Each trait is a hashed draw (`F/core/Seeds.java:408-410`) pushed to the extremes (exponent 0.6), with dominance pulled to the middle (exponent 1.67). Aggression is pulled 60 % toward (energy + bravery)/2 × (1 − sympathy); dominance toward mean(energy, bravery, aggression); nervousness toward (energy − bravery + 1)/2. Then each value is mapped into the species band (`F/identity/Temper.java:15-74`, `BOD/species/*.json:traits`).
- So personality is not inherited. A hatchling gets a fresh UUID and a fresh draw (inferred: no other caller of `Temper.of`; only `F/core/FaunaMind.java:349`).
- The genome sets six attribute scores CON, ATH, AGI, PRW, POT, VIG within species floor and ceiling (`BOD/genetics/deadly_nadder.json:attributes`, `LA/body/stats/FaunaStatSheet.java` effective). The mind sheet can read them as inputs `stat:con` and so on (`F/core/MindSheet.java:33, 90-92, 225-246`). No shipped value uses a `stat:` input (search of `BOD/` and `LA/../data` found none). So genes reach behaviour only through the body: health (fight share, threat θ), speed, size.
- A variant ("deviant") can carry its own species profile, which sets its own trait bands (`LA/chassis/FaunaBase.java:766-775`).

### 3.2 How a line `{lo, hi, by}` resolves

- `by` = a trait name: value = lo + (hi − lo) × trait (`F/core/MindSheet.java:101-115`).
- `by` = `stat:xxx`: same, with the genome stat ÷ 100.
- `by` = a derived reading (courage, boldness, appetite, eagerness, crowd_response, guardedness, comfort, receptivity): the sheet stores no input; the calling code computes the reading and calls `at(reading)` (`F/core/MindSheet.java:35, 117-126, 204-223`). Read without a reading, it returns the midpoint.
- A species file may override any key with a `mind` block (`F/api/SpeciesProfiles.java:76`). No shipped species does.

Readings: courage = bravery + (1 − bravery) × 0.6 × sympathy × kin/(kin+2) (`F/know/Courage.java`); boldness = (bravery + aggression)/2 (`F/drive/PilferDrive.java:45-48`); play appetite = 0.65 sympathy + 0.35 energy; crowd response = aggression × (1 − sympathy); guardedness = 0.6 (1 − sympathy) + 0.4 nervousness; comfort = (dominance + nervousness + 1 − sympathy)/3; receptivity per act (meal = (sympathy + 1 − aggression)/2, heed = (dominance + nervousness)/2, touch = sympathy, tag and walk and ride = energy, spar = (dominance + aggression)/2, rest = (sympathy + 1 − nervousness)/2) (`F/know/Courtship.java:609-626`).

### 3.3 Two worked Nadders

| Value | Formula source | A | B |
|---|---|---|---|
| prey θ | `survival.prey_theta` 0.7→0.3 by aggression | 0.54 | 0.65 |
| rival θ | `drives.rival_theta` 0.7→0.2 | 0.50 | 0.64 |
| pack θ | `drives.pack_theta` 0.75→0.25 by sympathy | 0.45 | 0.29 |
| threat θ alone / with 2 kin | `F/drive/ThreatDrive.java:60` | 0.594 / 0.618 | 0.451 / 0.527 |
| enmity θ | `survival.enmity_theta` 0.45→0.12 by courage | 0.21 | 0.31 |
| fight share / cornered | `F/know/Bend.java:11` | 0.80 / 1.00 | 0 / 0 (0.25 with 2 kin) |
| nerve gain | `F/know/KnowTuning.java:81` | 0.96 | 1.22 |
| alarm half-life (ticks) | 400 × lerp(nerv, 0.6, 1.4) | 384 | 490 |
| anger half-life (ticks) | 1200 × lerp(aggr, 0.6, 1.4) | 1104 | 835 |
| personal space (bodies) | `crowding.space_bodies` | 5.1 | 4.8 |
| space θ | `drives.space_theta` | 0.69 | 0.79 |
| comfort; aloof | `F/know/Courtship.java:714`; ≥ 0.5 | 0.58; yes | 0.49; no |
| familiar line | `taming.familiar_line` | 0.75 | 0.66 |
| meal weight | `taming.weight` | 1.06 | 1.39 |
| obedience nature | `F/know/Compliance.java:10` | 0.29 | 0.28 |
| sleep refill (ticks) | `reservoir.sleep_fill_ticks` | 3300 | 4200 |
| play bored θ | `drives.content_theta` | 0.65 | 0.53 |
| spar hits / bucks to tame | `F/know/Courtship.java:742, 752` | 5 / 2 | 4 / 2 |
| hunt style | section 2g | close | creep |
| search patience (ticks) | 150 × bravery | 108 | 63 |

In play: A walks straight at prey, fights when hit, warms slowly to strangers (aloof), sleeps short and is hard to scare off. B creeps, flees from the same blow, is fed into trust quickly by meals, and needs company sooner.

---

## 4. Memory

### 4.1 Per remembered individual, live (not saved)

`Representation` (`F/know/Representation.java` fields at the top of the file): relation and static relation (with a separate "sated" relation), last known position and velocity, visible flag, alarm spike and envelope, presence envelope, find scale and last fix tick, salience, sight score, pressure (manner of approach), crowding, offering (food shown), provided and loom (live bait), armament, armour, defending, sneaking, playful, owned, leash holder, tethered, provider, leads, apparent size, width and height, unreachable since, quiet relation pair, felt fear and anger, ritual flag, heat (fresh anger), fear and anger stirs, too-close and at-line flags, look and startle ticks, fleeing, challenge window, owner's word, last hurt and fed ticks, search start.

- Capacity: the species `trackerCapacity` (6 to 20), but eviction skips visible reps and the owner, so the cap binds only on unseen ones (`F/know/Knowledge.java:2037-2051`).
- Forgetting: an unseen rep goes after `forgetTicks` × (1 + 9 × familiarity²) (Nadder 12000 ticks, up to 120000 at full familiarity) (`F/know/Knowledge.java:2026-2035`, `F/know/Representation.java:480-482`).
- Find (how sure of the position) = 1 when visible, else e^(−age/40) up to 80 ticks, then 0.135 × 80/age (`F/know/Representation.java:291-293, 462-474`). Hearing it resets find to 0.8 (`F/know/Representation.java:598-610`).

### 4.2 Per remembered individual, stored (saved)

`SocialBook.Opinion` = like (−1..1), fear (−1..1, negative means trust), anger (−1..1), familiarity (0..1), bond (0..1000, never falls), ritual flag (`F/know/SocialBook.java:878-900`). Plus kind (entity type key), band (a held UNCOMFORTABLE, IGNORES or PACK relation), last seen tick, last decided (pecking order) tick.

- Tiers: working rows ("in mind" and short term) and kept rows (long term) (`F/know/SocialBook.java:21-29`).
- Working rows above 32 are put away, least familiar first, skipping bonded and currently known ones (`F/know/SocialBook.java:184-202`, `BOD/mind.json:memory.recent_rows`). So the 32 is soft: everything in view stays.
- Every 2 days, rows unseen for 2 days and not bonded are put away: familiarity ≥ 0.2 → kept; else dropped (`F/know/SocialBook.java:531-587`, `BOD/mind.json:memory.away_days, kept_line`).
- Kept rows: at most 100; over that, the least familiar (then least liked plus bond) is let go (`F/know/SocialBook.java:220-263`).
- A dropped or let-go row is merged into a per-kind lesson ("taught") (`F/know/SocialBook.java:101-115, 253-263`).
- Return: on the next sight the kept row comes back "worn" by days away: fear and anger × 0.85^days; a negative like × 0.95^days unless banded; positive like, familiarity and bond unchanged (`F/know/SocialBook.java:150-182`).
- Taming rungs are a separate table of at most 16 courters (`F/know/Courtship.java:757-773`).

### 4.3 Per place (all from `F/know/Places.java` unless named)

- Danger marks: at most 8; merge within 3 blocks; reach 6 blocks; linear fade over 6000 ticks; path cost × 8 near them; unreachable spots marked 0.5 (`:54-132`, `F/core/FaunaMind.java:321-324`). Saved.
- Fence: a reach circle from the route system, kept 3000 ticks (`:142-178`). Not saved.
- Bed (roofed site or roost) (`F/know/Bedding.java`). Not saved (no save method).
- Territory home and exile area (3 to 7 days) (`F/know/Territory.java`). Not saved.
- Chests seen opened (4, half-life 1200, forget 24000) (`F/know/KnowTuning.java` CHEST_*, `F/know/Chests.java:68-79`). Saved.

### 4.4 Generalisation across a kind

When the animal meets a new individual of a type it knows, the sum over remembered individuals of that type (warmth = like × familiarity; dislike split by fear against anger), divided by 3 acquaintances and capped at 1, shifts the new individual's starting relation (`F/know/SocialBook.java:58-95`, `F/know/Bend.java:180-207`, `BOD/mind.json:social.kind_acquaintances`). Positive net can raise a static relation to IGNORES (never straight to PACK). Negative net above the species intensity turns it AFRAID or hostile. This matches the changelog "positively socializing... improves the default view" (`WEB/modrinth_book-of-dragons.md:188`).

### 4.5 Save format

NBT keys: `Social` [Id, L, F, K, A, B, R, Kd], `SocialBouts` [Id, At], `SocialBands` [Id, T, I], `SocialTaught` [Kd, W, F, A], `SocialKept` [… , T, I, Away], `SocialSeen` [Id, At], `SocialAged` (`F/know/SocialBook.java:626-751`); `Marks` (`F/know/Places.java` save); `Climb` [Id, R, B, T, A] (`F/know/Courtship.java:775-803`); `ComplySeen`, `ComplyPost*` (`F/know/Obedience.java` save); `Sleep` fatigue (`F/reservoir/Reservoirs.java`); `Age`, `LastTicked` (`F/core/MindClock.java`). Order: `F/core/FaunaMind.java:1595-1613`. Live reps, alarms, stirs and pair sessions are not saved, so a reload calms every animal to its stored row (inferred). Pair sessions are one static map for the whole server, not per level (`F/core/PairSession.java:13-14`).

### 4.6 What the player notices over days

- An animal it fed stays friendly after a week away: positive like never decays.
- An animal it scared forgives slowly: fear 0.85 per day, a grudge 0.95 per day.
- A stranger animal that met it only briefly forgets it after 2 days, but carries the lesson into how it greets the next player.
- A long trip lowers obedience: absence half-life 12000 × level^1.5 ticks (level 1: half a day; level 10: about 16 days) (`F/know/Compliance.java:29-33`).

### 4.7 Mod page claims against code

| Claim | Code |
|---|---|
| Short-term memory "around a day" (`WEB/modrinth_fauna-engine.md:29`) | 2 days (`BOD/mind.json:memory.away_days`) |
| Long-term "stored for good" (`WEB/modrinth_fauna-engine.md:30`) | 100 rows, least familiar evicted (`F/know/SocialBook.java:227-231`) |
| 1.2 changelog "0.25 familiarity", "LIKE/FEAR/FAM half-lives every 2 days" (`WEB/modrinth_fauna-engine.md:44`) | 0.2; only fear, anger and negative like decay, by day (`F/know/SocialBook.java:170-182`) |

---

## 5. Emergence test

| Advertised behaviour | Source | Verdict | Evidence |
|---|---|---|---|
| Sees with cones and blind spots; Nadders cannot see straight ahead | `WEB/modrinth_book-of-dragons.md:236-237` | Real, general. The blind spot is a penalty up to 0.9, not blindness: at close range it still sees | `F/sense/SightSense.java:381-396` |
| Hears steps, blocks, projectiles, damage, calls | `:238` | Real, general (vibration events) | `LA/body/nav/noise/FaunaNoiseListener.java:144-188` |
| Likes being touched or not | `:239` | Real, data (groom valence) | `F/know/Knowledge.java:908-979` |
| Remembers every entity with a relationship | `:240` | Real but capped (unseen reps by tracker capacity; rows by tiers) | section 4 |
| Personality per individual within species ranges | `:245` | Real. From UUID, not genes | `F/identity/Temper.java:15` |
| None of it is scripted; it emerges | `:39` | Mostly true for fear, anger, hunting, crowding, contests, sleep. Scripted: taming rite, rescue, bring, order refusal check, contest sequence, panic threshold | sections 2b, 2d, 2k |
| Hunting, resting, exploring, playing, guarding turf | `:39` | Real. Turf only for `territorial` species | `F/drive/RivalDrive.java:42-71` |
| Each dragon has its own taming requirements; all positive acts help | `:247` | Real (asks by species stages; every act pays like) | `F/know/Courtship.java:378-454` |
| Taming does not brainwash; tames fight other tames | `:248` | Real (courting stops; relations to others continue) | `F/know/Knowledge.java:119-121` |
| Look at it to learn what it asks | `:249` | Real (ask told when present; look habituates) | `F/know/Courtship.java:289-320`, `F/know/Knowledge.java:1625-1628` |
| Taming progress resumes later; it can forget you | `:250` | Real (rungs kept, 16 courters; rows drop under 0.2 familiarity) | section 4 |
| Turf wars by territorial dragons | `:255` | Real (contest, exile) | section 2d |
| Obedience grows with bond; antisocial ones ignore orders | `:260-263` | Real, formula | section 2f |
| Hit it and it will not obey until it likes you again | `WEB/wiki/commanding-and-bonding.md:36` | Real (estrangement, slow forgiveness at 0.04 like per 1200 ticks) | `F/know/Compliance.java:10-20`, `F/know/Knowledge.java:563-582` |
| Owner vouches for those introduced | `WEB/modrinth_fauna-engine.md:45` | Real (owner within 16 blocks multiplies pay by 1 + bond; owner's word shades alarm) | `F/know/Knowledge.java:286-304` |
| Socialising with others of a species improves the default view | `WEB/modrinth_book-of-dragons.md:188` | Real, general | section 4.4 |
| Speed Stingers run in packs | `:328` | Real as cohesion of PACK mates; no pack coordination | section 2g |
| Gets unstuck after a few tries | `:244` | Real (stuck drive at pressure 0.5) | `F/drive/StuckDrive.java:19`, `BOD/mind.json:survival.stuck_theta` |
| Gifts taken back to nests | `:251` | Partly checked: Terror bring drive, Hobgobbler chests; nests not traced | `F/drive/BringDrive.java:12` |
| Jealousy | not advertised | Not in code | search of `LA/` |
| Pack hunting with roles | not advertised | Not in code | section 2g |

---

## 6. Cost

### 6.1 Per animal

| Work | Rate | Size | Cite |
|---|---|---|---|
| Entity query, radius = sight (Nadder 52) | 20 ticks | one AABB query; per body a sight score; up to 8 visual raycasts for bodies inside the cone | `LA/body/WorldSense.java:437-490, 101-125` |
| Item query, same radius | 20 ticks | one raycast per craved item | `LA/body/WorldSense.java:502-530` |
| Knowledge integrate | 2 ticks (8 far) | 5 passes over every known rep; nested scans of all reps in kin count, vouch per player rep, shared-toy check per visible animal each 1200 ticks | `F/know/Knowledge.java:617-646, 1610-1618` |
| 24 drive scores | 2 ticks (8 far) | most scan all known reps; the threat store is recomputed by threat, warn, rest safety, play contentment and obedience | `F/drive/ThreatDrive.java:66`, `F/drive/RestDrive.java:60`, `F/drive/PlayDrive.java:69` |
| Steering and flock | every tick | 16 slots; all cared reps; all visible wide reps | `F/core/FaunaMind.java:361-386` |
| Company check | 20 ticks | all known reps | `F/core/FaunaTicker.java:29-41` |
| Path solves | on demand | worker pool, cores ÷ 2 threads | `F/move/AsyncSolver.java:13-14` |
| Pocket flood fill | on suspicion | one global worker, 1024 cells per tick, up to 16384 cells per fill | `F/move/PocketQueue.java:12-14` |
| Hurt broadcast | per hurt event anywhere | one entity query at the largest sight radius; one raycast per nearby mind | `LA/event/FaunaWorldEvents.java:207-236` |

Throttles: far think 8 ticks; 20-tick senses staggered by UUID; per-phase timing (`F/core/FaunaTicker.java:95-120, 145-154`); pair-session sweep once per server tick (`F/core/PairSession.java:88-94`).

### 6.2 At 50 to 100 animals in one area (inferred from the rules above)

- Tracker caps stop working: every visible animal stays a rep, so each mind holds about N reps. Think cost grows with N per animal and N² per area: at 100, roughly 100 × (5 + about 30 drive scans) × 100 rep visits per think, so about 175,000 rep visits per server tick at a 2-tick think.
- Sight raycasts grow with N²: about 100 × 99 cone checks per 20 ticks, with raycasts for the share inside the cone, so several hundred raycasts per tick.
- The social book's soft cap of 32 is exceeded, and the over-cap sort runs every think for every animal.
- A fight in the crowd multiplies hurt events: each hurt costs one query plus up to 100 raycasts.
- One pocket worker for the whole server: 100 animals each needing a fill of up to 16 ticks can wait over a minute for their confinement state.
- Herd panic scales well: one fraction per animal, no messaging.
- Crowding of packmates is handled only by steering separation: no rule thins a dense herd.

---

## 7. What Nublar should take

Read first: `docs/plan/feature-specs.md` F2.0 (lines 1557-2364), F2.4 (2890-3000), F2.5 (3001-3119), F2.6 (3120-3221), F2.7 (3222-3297); `docs/ai-behaviour-genetics-reconciliation.md`; `reports/Entity AI and behaviour comparison.md`; register rows in `docs/plan/engineering-backlog.md`. Search for "not in plan": feature-specs.md and engineering-backlog.md for remember/recognise, habituat, reputation, investigat/curious, surprise, weapon/armour, obedien, steal/pilfer, cage/confine/trapped, familiar.

Rules that stand: no new dependencies (ideas only, own code); SmartBrainLib brains; no home territory (D165, D166); herds open-ended at 50 to 100; loop is fossil, DNA, egg, paddock; taming is a side system.

| Idea | How the engine does it | Nublar today | Verdict | Why it matters in game | Package |
|---|---|---|---|---|---|
| Opinion row per known individual (like, fear, familiarity), tiered memory, familiar ones kept longer | `F/know/SocialBook.java:21-29, 531-587, 878-900` | One capped trust integer per player with −10 per day decay (F2.6 Taming; D163, D286; backlog `PLAYER_REPUTATION`) | worth adding onto Nublar's version | A keeper the animal knows well is greeted calmly after a week away; a stranger is not. Extend the per-player trust row with fear and familiarity; keep it per player only, not per animal, so 100-animal herds pay nothing | F2.6 |
| Habituation: calm presence lowers fear toward that player | `F/know/SocialBook.java:449-460` (0.02 × (1 + 4 like) per 1200 ticks) | Trust rises +1 per minute within 16 blocks (D286); warnings and detection do not soften (F2.6) | worth adding onto Nublar's version | Keepers who visit daily stop getting a warning at the personal-space line; new visitors still do. Read trust in the warning test | F2.6 |
| Surprise jolt: an unseen player first seen inside 8 blocks gives a fright scaled by how unexpected it was | `F/know/Knowledge.java:432-458, 690-724` | Detection roll by activity, startled clip within 6 blocks (F2.5 Animations; F2.6 Numbers) | worth adding onto Nublar's version | Sneaking stays useful but risky: a sneaker who pops up close triggers a startle or flee, not a calm notice. Fits the existing startled clip | F2.6 |
| Manner of approach: closing speed, held weapon or shield, armour raise alarm range and strength | `F/know/Manner.java:30-99`, `F/know/Alarm.java:14-38` | Activity table: sneak 25 %, walk 40 %, sprint 60 %, loud acts including weapon 85 % (F2.6 Numbers) | Nublar equal or stronger | Nublar's table already covers it with one roll; the engine's continuous version costs more for little visible gain | F2.6 |
| Food in hand lowers alarm | `F/know/Knowledge.java:1917-1929` (offering shade up to 0.9) | A calm animal lets a sneaking player with its food into its space (F2.0 Conflict; F2.6 Numbers) | Nublar equal or stronger | Same play result, scripted and cheaper | F2.6 |
| Lessons generalise to a kind (players who hurt it sour its view of all players) | `F/know/SocialBook.java:58-115`, `F/know/Bend.java:180-207` | not in plan (searched reputation, kind, remember, recognise) | gap in Nublar | A park whose staff mistreat animals gets wary animals; a gentle park gets calm ones. One small "people" score per animal, fed by trust rows that are dropped | F2.6 |
| Herd panic: a startled share ≥ 0.34 adds fear to every mate, and flight follows the fleeing mates' mean heading | `F/core/FaunaMind.java:388-403`, `F/know/Herd.java:36-56` | A startled member writes a herd alarm; the herd flees as one (F2.0 Alarms; comparison C18) | worth adding onto Nublar's version | Keep the event write. Take the flee heading from the fleeing mates, not from each animal's own view of the threat, so a Gallimimus herd stampedes as one body instead of scattering | F2.5 |
| Collective defence: mates who see a mate hit turn on the attacker, scaled by their courage | `F/know/Knowledge.java:1024-1054`, `F/drive/EnmityDrive.java:45` | Guard young and eggs; "Herbivores also guard their herd area" (F2.0 The six species); herd alarm | worth adding onto Nublar's version | A player who hits one Triceratops faces the herd, not one animal. Gate by species answer (flee species flee) | F2.0, F2.6 |
| Courage from kin nearby, and faster calming in company | `F/know/Courage.java:13-35`, `F/know/Knowledge.java:1103-1104` | A carnivore adds its group's threat to its own; pack below minimum flees (F2.0; F2.5) | Nublar equal or stronger | The plan already makes groups brave by an explicit, testable ratio | F2.5 |
| Cornered from repeated route failure: fear turns to anger, fight line drops | `F/core/FaunaMind.java:1413-1433`, `F/know/Knowledge.java:399-408` | "An animal with no way out fights on" (D523; F2.0 Conflict) with no method for "no way out" | worth adding onto Nublar's version | Use failed flee paths (3 in a row) as the "no way out" test the plan needs. Cheap and needs no geometry scan | F2.6 |
| Fight frustration: back off when hurt without landing hits, re-engage when hit while backing off | `F/behavior/Engage.java:313-348` | Re-weigh every 20 ticks, retreat at 2× threat or below 30 % health (D523); circling between strikes (D529) | Nublar equal or stronger | Nublar's rule is decided and uses existing clips | F2.6 |
| Approach style chosen per individual from traits and species aptitude (close, creep, flank, freeze, hold) | `F/maneuver/MoveStyles.java:109-170`, `F/maneuver/Posture.java:13-20` | Fixed per species: T. rex stalk at half pace, raptor creep and pounce, pack flank places, ambush by paths (F2.0 Hunting; F2.5 Hunting together; D521) | worth adding onto Nublar's version | Two raptors of one clutch hunt differently: a high-aggression one rushes, a nervous one creeps longer. Drive it from the aggression and intelligence genes, using only the clips that exist | F2.5 |
| Drive bids with trait-scaled thresholds, smoothing, pre-emption barrier 1.3×, target switch only at 2× | `F/drive/BidShape.java:9-31`, `F/arbiter/Arbiter.java:54-133`, `F/drive/Election.java:18-38` | Fixed activity ladder (F2.0 Which activity wins); SBL activity order; hysteresis only on bands (D326) | worth adding onto Nublar's version | Keep the ladder. Add the 2× target-switch rule to prey and food picks, so hunters and grazers stop flip-flopping between two near-equal targets | F2.0 |
| Random release level on a satisfied need (35 to 75 % of entry) | `F/arbiter/Arbiter.java:156-167` | Fixed 75 % full line and 5-minute cooldown (F2.4 When needs fail) | Nublar equal or stronger | Nublar's cooldown already spreads meals; a hover box needs fixed lines | F2.4 |
| Personality as six traits that scale every threshold through `{lo, hi, by}` data lines | `F/identity/Temper.java:15-74`, `F/core/MindSheet.java:101-126` | Behaviour genes (aggression, intelligence, tamability, stress tolerance) plus clone variation; heritable (F2.0 How genes change behaviour) | worth adding onto Nublar's version | Nublar's genes are heritable and editable, so they are stronger. Take only the data pattern: a config value written as "low end, high end, read by gene X", so tuning many thresholds per gene stays data | F2.0 |
| Place memory of danger | `F/know/Places.java:54-132` (8 marks, 6000-tick fade, path cost) | Hurt place memory, soft path cost for 1 day (D61) | Nublar equal or stronger | Decided | F2.4 |
| Confinement detection, cage fear, block breaking when penned | `F/move/Pocket.java`, `F/core/FaunaMind.java:1444-1465` | Fence parity: animals never attack a live fence; only unpowered fences break by species (D536; F2.0 At a glance); enclosure space is not a stress input (F2.0 Not in Beta) | does not fit Nublar | Paddocks are the core loop; a penned animal that breaks out by itself would override fence parity | none |
| Personal space with a radius by temperament, shooing only non-friends | `F/know/Crowding.java:9-33`, `F/drive/SpaceDrive.java:42-66` | Personal space by body size per species (D165); crowding gives no stress (F2.0 Company) | Nublar equal or stronger | Decided and simpler | F2.6 |
| Food loom: others standing at a food source lower its draw | `F/know/Larder.java:188-214` | Feeding spots and turns by dominance and wait time (F2.0 Feeding together) | Nublar equal or stronger | Turn-taking is visible and fair at a shared feeder; loom is invisible | F2.0 |
| Pilfer: steal food from a player's hand | `F/drive/PilferDrive.java:31-72` | not in plan (searched steal, pilfer, thief) | does not fit Nublar | Players rarely hand-carry food among park animals; taming is a side system | none |
| Graded obedience: compliance from bond, mood and absence against an order's demand | `F/know/Compliance.java:10-33`, `F/know/Demand.java:9-15` | Tame commands until hunger or stress breaks the bond; stressed band ends the bond (F2.0 Social life; F2.0 Stress) | does not fit Nublar | Taming is a side system; one stress gate is enough for Beta | F2.6 |
| Taming rite with species asks and a rodeo | `F/know/Courtship.java:66-454` | Trust score, hand-feed, stress below 20 (D163, D286, D495) | does not fit Nublar | Side system; the rite needs asks, UI and clips Nublar does not plan | none |
| Owner urges a tame on the owner's target; tames defend a liked owner | `F/know/Knowledge.java:1645-1654, 1024-1054` | Tame commands follow, stay, defend (F2.0 Social life; F2.6 At a glance) | Nublar equal or stronger | A defend order is enough for a side system | F2.6 |
| Household warmth and a week-long pecking order between tames | `F/know/Knowledge.java:314-322, 1750-1770` | Rank contests and fights move dominance for a day (F2.5; D524) | Nublar equal or stronger | Nublar's rank is for wild herds and paddocks too | F2.5 |
| Contest: display, duel, yield by health floor and dominance gap; loser exiled | `F/behavior/Contest.java:172-266`, `F/behavior/Duel.java:21-32` | Rank contest by display, no damage (F2.5); turf wars not in Beta (F2.0 Not in Beta); no home territory (D166) | does not fit Nublar | Exile needs a home territory, which D166 rules out | none |
| Sleep site: roofed spot near the pack centroid, huddle radius by temperament, individual bedtime offset | `F/know/Bedding.java:72-110`, `F/nature/RestHandoff.java`, `F/api/DayCycle.java:25-46` | Sleep windows per species, ±500 offset, the herd uses the leader's offset (F2.0 Daily routine); drowsy and rouse chances (comparison C12) | Nublar equal or stronger | Herd sleeping together on the leader's offset is the decided look. A huddle radius from the herd's spacing is already in B26 terms | F2.0 |
| Unknown noises make a brave animal investigate | `F/drive/NoiseDrive.java:26`, `F/know/Knowledge.java:742-758` | Sound channel raises detection; herd alarm calls cross species (F2.6 Detection; F2.0 Alarms); idle "curious" clip | worth adding onto Nublar's version | A carnivore that hears a player behind a wall turns and walks to look, instead of only rolling detection. Uses the existing look and walk | F2.6 |
| Think throttle: 2-tick think near players, 8-tick far; 20-tick scans staggered by UUID; per-phase timers | `F/core/FaunaTicker.java:92-154` | S25 slows idle work beyond 128 blocks; sensors 20 t with id offset; spark per system (comparison C7, C19; D417) | Nublar equal or stronger | Decided | BH.1 |
| Visible reps never evicted, so caps fail in crowds | `F/know/Knowledge.java:2037-2051` | Herd size open-ended, 100-animal load test (BH.1 Load B; herd-size rule) | Lesson for Nublar | Any per-individual memory must cap visible entries too, or keep herd mates as one group entry; otherwise cost grows with N² | F2.5, BH.1 |

---

## Open points

- `Steering`, `Gaze`, `Ties`, `Wants`, `Company` and `Urges` were not read line by line. Claims about them are limited to their call sites.
- Whether vision is off while asleep: no gate found in `F/sense/Perception.java:124-155`. Not proved absent elsewhere (for example in the host's `sightDirection`).
- Nests and gift hoarding (`Gullet::stash`) were not traced.
