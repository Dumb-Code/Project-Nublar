# Dinosaur reactions to guns, and NPCs with guns (F4.7 round three)

Research date: 2026-12-25. Tags: **[read]** = read in full or the relevant part (web pages fetched through a condensing tool unless marked raw); **[search]** = search-result summary only, medium or low confidence; **[computed]**; **[inference]**.

Repo paths are under `/home/user/Project-Nublar/`. `J` = `common/src/main/java/net/dumbcode/projectnublar/`. `EB` = `docs/plan/engineering-backlog.md`. `graphify-out/graph.json` does not exist, so search was by grep.

## What does the mod's AI already offer that gun reactions can reuse, and what is missing?

### Takeaway
The code today has herd movement, needs and hunting, but **no hearing, no reaction to being shot beyond a flinch, no retaliation, no herd alarm and no fear of players**. Almost everything a gun would plug into (F2.12, F2.18, F2.21, F4.5) is planned but not built, and the plan has no gunfire sound type: under D713 as written, a herd hearing repeated rifle fire would send a member to walk toward it.

### Cited Findings: code that exists (all [read, raw])
- SmartBrainLib brain. Sensors: water (radius 20), feeder (20), nearby living entities, food items, and fence blocks only when starving; scans are spread over ticks. No hurt-by sensor, no sound listener. (`J/entity/dinosaur/Dinosaur.java:2908-2955`, `J/entity/dinosaur/ai/SensorSpread.java`)
- Activities: core (bank, look, chase walk, set hunting, walk to water/feeder), idle (needs, rest, solo hunt, leader journey, stroll), fight (invalidate target, walk to it, break fence, bite). A panic behaviour is commented out. (`Dinosaur.java:2960-3067`, comment at 2992)
- Target choice: only the hunt (`SoloHuntingBehaviour` with `isHuntTarget`); `isValidTarget` drops dead, other-level, creative/spectator and out-of-follow-range targets. (`Dinosaur.java:2461-2521`)
- Being hurt today: `actuallyHurt` lowers player reputation by 20 (may untame) and starts the flinch animation; `hurtServer` only scales fire damage by the heat gene. No attack target is set. (`Dinosaur.java:4045-4055`, `3930-3937`)
- `getLastHurtByMob` is read only by the reverse-move code and a taming stick check. (`J/entity/dinosaur/ai/behavior/social/ReverseMove.java:311-312`; `Dinosaur.java:3776`)
- Turf war (`StartTurfWar`, `LargeCarnivoreFight`) is not wired in (`LargeCarnivoreFight.java:18` TODO(DEAD)).
- Startle: a survival player, hostile mob or other-herd carnivore that comes within 6 blocks plays `startled`, 400-tick cooldown, checked every 10 ticks. (`J/entity/dinosaur/animation/StartleWatch.java`)
- Parts forward damage to the owner with a damage multiplier. (`J/entity/dinosaur/PartEntity.java:361-363`)
- Vehicle horn fires `GameEvent.INSTRUMENT_PLAY`. (`J/entity/vehicle/VehicleNoise.java:100-113`)

### Cited Findings: species temperament data [read, raw] (`common/src/main/resources/data/projectnublar/species/*.json`)
| Species | flee_or_stand | personal space | activity | intelligence | health / defense |
|---|---|---|---|---|---|
| Velociraptor | stands_or_retreats | 6 | cathemeral | 6-8 | 35 / 4 |
| Dilophosaurus | stands_or_retreats | 6 | cathemeral | 2-4 | 40 / 3 |
| Tyrannosaurus | stands_or_retreats | 10 | cathemeral | 3-4 | 155 / 12 |
| Gallimimus | flees (cornered_defence) | 5 | diurnal | 2-3 | 40 / 2 |
| Triceratops | stands | 8 | diurnal | 1-2 | 140 / 14 |
| Brachiosaurus | defends | 10 | diurnal | 0.5-1 | 300 / 10 |

All have `stress_threshold` 50. None sets `behaviour.hearing`, so every species hears at factor 1.0.

### Cited Findings: planned systems ([read, raw] from EB; none of these is built)
- F2.21 detection (EB 7907-8140): sight and sound only. Base notice chance by activity: sneak 25%, walk 40%, sprint/jump/hit 60%, **loud acts (weapon, block breaking, vehicle, noise) 85%**.
- Hearing (D716, EB 8006): eat 6, step 12, block 18, voice 20, fight 24, roar 64, long call 128 blocks, each × `behaviour.hearing` (0 to 2). A moving listener hears down to 40%. Vanilla game events stop at 16 blocks after factors; Nublar events register with radius 40 or 128. There is no gun sound type.
- Sleepers (D857): a third of each range; woken alone, then rolls notice. A herd alarm wakes the whole group.
- Noise response (D713): one unexplained noise = head glance. Two within 4 blocks inside 200 ticks = one calm member walks there, looks 60 ticks, returns. Investigating is below flee, fight, hunt and sleep.
- Warnings: a standing species warns (2-4 s, Brachiosaurus 9.5 s) before attacking; after damage the warning is skipped.
- Flee or stand (D523, D722): retreat when attacker threat > 1.5-2.5 × own (pair/pack summed); re-check every 20 ticks of a fight; below 30% health retreat. No flee path = 3 failed escapes inside 200 ticks, then it keeps the target. Brachiosaurus and parents guarding young never retreat. Cornered adult Gallimimus attacks after 3 failures (D711).
- "A dinosaur that burns runs away" (D322).
- Herd (F2.18, EB 7434-7450): a **hurt** member gives a 100-199 tick panic only to flee-type mates within 8 blocks sideways and 4 up/down, with no herd alarm (D990). A **startle** on a flee species writes the herd alarm. A fleeing herd runs on one shared heading ±30° (D710); one flight per incident, ending 200 ticks after the last alarm. The alarm reaches other herbivores within 8 blocks; standing species face the threat.
- Bunching (D859): Triceratops and Brachiosaurus herds close up on a hunter, a herd alarm or a hurt member.
- Fear and memory: fear of a player from hits (D700; `hit_fear_base` 20, `hit_fear_scale` 60); mates and parents that see the harm gain 0.25 × that fear (D703), from a queue of at most 512 sight tests per tick; danger places kept 24,000 ticks (D734). Attacker rows for **non-player** attackers only after harm by "another animal or a hostile mob" (D706). A startle adds fear up to 10 (D704).
- Stress (F2.12): inputs are food, water, company and room. No damage or noise input. UNEASY/STRESSED bands at 30/50.
- Growth: a non-adult has no hunt activity (EB 4270); young never do the cornered defence; a player near young provokes parents at any visible distance. Genes: aggression scales notice range 0.85-1.15 and warning cooldown; stress tolerance moves the stress threshold ±15 and the retreat ratio (EB 4890-4902).
- Vehicles (D1159, EB 8183-8188): dinosaurs hear a running engine from far; the horn makes **small dinosaurs run and large carnivores come to look**. No ranges given.
- Triceratops ram into a wall: 2 s stun; "does not walk or attack, but it can fall and be hurt" (audit 767).
- F4.5 dart gun and sleep (EB 10621-10760): points scaled down by body mass; above the threshold the state stops movement and behaviours, uses `isImmobile()` not `setNoAi`, saved with time left; still gets hungry and falls. Caged: brain and paths skipped, clocks frozen, no damage wakes it. Sleep time and thresholds open.
- F4.7 is "parked until D08" in EB and `docs/project-plan.md`, although the lead has now decided kinds and models (shared context). The plan text is stale (for the session that owns the plan).

### Cited Findings: performance and world
- Server gate for one paddock under 25 ms; full park of 100 dinosaurs at 20 TPS (BH.1 Load B). Sensor cost estimate about 22 ms per tick at 100 dinosaurs with spikes near 440 ms (EB 160, the plan's own estimate). Distance lines need a 4-block margin each side (D803). [read, raw] (EB 119-124, 160)
- **No park staff, security, ranger, hunter or visitor system** in the plan. It does have people: paleontologists (traders) and Paleo-Illagers, pillagers and vindicators that guard digsites (F4.2, EB 10200-10230); and driverless Explorer tours (F4.4) with no passenger NPC system described. [read, raw]

### Inferences
- [inference] Reusable: D716 ranges and species factor, the noise memory, herd alarm and shared heading, stand-or-retreat test, cornered rules, witness queue, danger places, horn behaviour, wall-stun state, F4.5 immobile state.
- [inference] Missing: a gunfire stimulus class that means danger (not curiosity); a herd alarm from a heard shot or near miss; fear of a shooter who has not hit; anything for light, laser, flare, net or stun; player-attacker retaliation after a ranged hit from outside follow range.
- [inference] A human NPC that is not a "hostile mob" would create no attacker memory under D706; the wording needs widening if staff NPCs ever shoot.
- [inference] Because the F2.18 hurt-panic is local (8 blocks), a shot herd member would not move the herd unless gunfire also counts as a startle.

### Gaps
- How `defense` turns into damage reduction was not checked here.
- Whether the vanilla damage path already places any brain memory through SmartBrainLib internals was not checked beyond the mod's sensor list.
- Which F2 packages are merged beyond what the code shows was not confirmed from a status table.

## How far should each gun be heard and what should each kind of dinosaur do?

### Takeaway
Real animals treat gunshots as special mainly because they learn what follows them; hunted populations flee earlier. Games mostly make weapon fire a louder, faster-escalating stimulus with decay, and publish few radii, so Nublar's ranges should hang off its own D716 anchors.

### Cited Findings: ethology
- Gunshots likely matter to hunted species because of association with hunting; in one cited field study, gunshots were the only noises that drew overt escape in bald eagles; concealed sound sources were tolerated more. A response conditioned by trauma is stronger and resists habituation. [read, raw] [Larkin 1994 review](https://www.leg.mn.gov/docs/2015/other/150681/PFEISref_1/Larkin%201994.pdf)
- Repeated noise often reduces response (habituation). [search] [DTIC review](https://apps.dtic.mil/sti/pdfs/ADA305234.pdf); sharp irregular sounds are harder to adapt to than continuous ones [search] [fireworks article](https://a-z-animals.com/articles/fireworks-vs-wildlife-seals-became-vigilant-gulls-got-louder-after-the-blast/)
- Flight initiation distance rises with the distance at which the animal became alert; tolerance to humans varies by species and larger birds tolerate more. [read, raw, partial] [Blumstein et al. 2016](https://blumsteinlab.eeb.ucla.edu/wp-content/uploads/sites/104/2017/05/Blumstein_etal_2016_COBS.pdf)
- Hunted areas show longer flight distances (alpine marmots; impala and kudu in Zimbabwe). [search] [Zenth et al. 2025](https://blumsteinlab.eeb.ucla.edu/wp-content/uploads/sites/104/2025/05/Zenth_etal_2025_WildBiol.pdf), [Tarakini et al. 2014](https://bioone.org/journals/south-african-journal-of-wildlife-research/volume-44/issue-1/056.044.0110/Flight-Behavioural-Responses-to-Sport-Hunting-by-Two-African-Herbivores/10.3957/056.044.0110.full)
- Nested zones (Hediger): flight distance, then defence distance (turns and attacks), then critical distance (freeze). Defensive attack happens when surprised close or cornered. [search] [Critical distance](https://en.wikipedia.org/wiki/Critical_distance_(animals))

### Cited Findings: games and AI design
- theHunter-like patch note: weapon spook radius raised 300 to 400 m, bows 20 to 35 m. Game attribution (probably Way of the Hunter) unconfirmed; the page returned 403 on fetch. [search] [SteamDB note](https://steamdb.info/patchnotes/9380683)
- Alien: Isolation: weapon fire draws the creature much faster than movement; three movement noise levels; sensor readings decay; flashlights and touch weigh heavily; a flamethrower past a threshold forces retreat and changes later behaviour; novice difficulty sharply cuts response to weapon sounds. [read] [Revisiting the AI of Alien: Isolation](https://www.gamedeveloper.com/design/revisiting-the-ai-of-alien-isolation)
- The Last of Us: keyhole-shaped view cones; about 1-2 s in view before spotting, shorter in combat; each sound has a set radius × an archetype multiplier, with occlusion rays; enemies converge on a last known position. [read] [Endure and Survive](https://www.gamedeveloper.com/design/endure-and-survive-the-ai-of-the-last-of-us)
- Monster Hunter: screamer pod stuns some monsters (Yian Kut-Ku), which then enrage and become immune while enraged; flash pods blind; a "limp HP %" sends a monster toward its nest. [search] [MH Wiki](https://monsterhunterwiki.org/wiki/Template:MonsterGameInfoBox), [Yian Kut-Ku](https://www.monsterhunterwiki.org/wiki/Yian_Kut-Ku_(MHWilds))
- Far Cry 2 developers: animals can be scared into running at an enemy camp, and guards then investigate. [search] [GamesRadar interview](https://gamesradar.com/far-cry-2-exclusive-dev-team-interview/4)

### Cited Findings: light, laser, fire
- Deer tend to freeze under sudden bright light at night (vehicle studies, not hand torches); an added light bar reduced freezing. [search] [UGA/SREL](https://srel.uga.edu/headlights-and-hesitation-how-vehicle-lighting-affects-deer-behavior-in-imminent-collision-scenarios/)
- Fish chase laser dots (most of 66 aquarium species; wild wrasse). [search] [study](https://www.mdpi.com/2076-2615/12/13/1684), [Gizmodo](https://gizmodo.com/watch-wild-fish-chase-a-laser-pointer-1839831232). Lasers are used to deter birds and can injure eyes. [search] [sparrow study](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC12880189/). Nothing found for reptiles.
- Jurassic Park (1993): Lex holds the flashlight during the T. rex approach and Grant says to turn it off. [search] [Moviemistakes](https://moviemistakes.com/film690/chronological/page4). Flare use in the films is already covered in `dinosaur_pve_gap_fill.md`.

### Inferences
- [inference] A dinosaur that has never been shot at has no reason to know a gunshot; "startle first, learn fear after harm" matches both the ethology and the mod's fear rows.
- [inference] A burst is one sound to an animal; escalation should come from separate bursts, not bullet count.
- [inference] Big defenders should face or approach, and the Gallimimus should leave; this is what the species data already says.
- [inference] A laser dot is a player toy at most; no evidence supports dinosaurs chasing it. Because it must do something for the shooter anyway (accuracy), a creature effect is optional.

### Gaps
- No developer publishes gunshot radii for Far Cry, RDR2, theHunter or The Isle; no rules found for The Isle, Path of Titans, Jurassic World Evolution (gunfire panic or rampage), Prehistoric Kingdom, ARK wild AI noise, Horizon or Planet Zoo stress from shots. Way of the Hunter herd reaction not confirmed.
- No measured herd reaction-time stagger beyond round one's theHunter article (not re-read).
- No study of elephants or other very large animals reacting to gunfire or to being cornered.
- Alien: Isolation gives no numeric ranges; no Hitman or F.E.A.R. hearing numbers found.

## How do games make armed NPCs fair and cheap?

### Takeaway
Vanilla is the pattern to copy: a sight warm-up, a long wind-up, a random pause, and difficulty-scaled spread. Gun mob mods mostly cut damage and expose accuracy and hearing settings; published shooter practice adds telegraphs, a harmless first shot and no hits from off screen.

### Cited Findings: vanilla 26.2 (decompiled, [read, raw])
- `AbstractSkeleton` / `RangedBowAttackGoal`: range 15 blocks; needs 20 ticks of continuous sight before it holds position; draws 20 ticks; minimum interval 40 ticks, 20 on Hard; arrow speed 1.6, spread value `14 - difficultyId*4` (Easy 10, Normal 6, Hard 2); targets the lower third of the body; strafes, re-rolled every 20 ticks.
- `RangedCrossbowAttackGoal` and the brain behaviour `CrossbowAttack`: charge 25 ticks (1.25 s, `CrossbowItem.getChargeDuration`), then a random 20-39 tick pause, then fire; the goal fires only with line of sight and re-paths every 1-2 s. `CrossbowAttackMob` uses the same difficulty spread.

### Cited Findings: mods
- Guard Villagers (repo at `b7776ef`, 2026-12-15) [read, raw] [source](https://github.com/seymourimadeit/guardvillagers): before firing, guards look for friendlies in a box 6 blocks along the view and move to a new spot instead; config toggle plus an angle value (default -0.9); crossbow range default 8; crossbow spread 0.0; 10-tick pause after charging.
- Recruits (repo at `899874a`, 2026-12-24, Forge) [read, raw] [source](https://github.com/talhanation/recruits): spread = `max(6 - 0.1 × morale, 0)` with a separate ballistic angle for distance and height; team friendly-fire settings block damage between allies.
- Recruits Use Boomsticks: real ammo from inventory, multi-step reloads it will not start if it cannot finish, spread targets across a formation, avoids owner and allies. [read] [Modrinth](https://modrinth.com/mod/recruits-use-boomsticks)
- Mobs TACZ: mobs aim, strafe, reload, use ammo, fall back to melee when empty, drop gun and ammo; mob bullets deal 0.5× damage by default; per-mob gun pools scale with difficulty; babies get none. No accuracy or reaction numbers stated. [read] [CurseForge](https://www.curseforge.com/minecraft/mc-mods/mobs-tacz)
- TaCZ Hostiles: configurable accuracy, sight range, gunshot hearing range with a separate suppressed value, spawn count and gun drop chance. [read] [CurseForge](https://www.curseforge.com/minecraft/mc-mods/tacz-hostiles)
- Dochi's Warfare gives CustomNPCs TACZ, Superb Warfare and Point Blank guns with fixed accuracy or accuracy that ramps against a moving player. [search] [CurseForge](https://www.curseforge.com/minecraft/mc-mods/dochis-warfare)

### Cited Findings: published shooter practice
- Telegraph attacks with a delay, wind-up, sound and flash. [read] [Enemy attacks and telegraphing](https://gamedeveloper.com/design/enemy-attacks-and-telegraphing)
- BioShock: an enemy's first shot reportedly misses; the designer says the real rule is more complex. [search] [PC Gamer](https://www.pcgamer.com/enemies-in-spec-ops-the-line-never-actually-throw-grenades-and-other-game-design-secrets)
- The Last of Us: the companion's shots outside the player's view do no harm; infected pause chases so the player can breathe. [read] [Endure and Survive](https://www.gamedeveloper.com/design/endure-and-survive-the-ai-of-the-last-of-us)
- F.E.A.R.: a few simple squad behaviours (get to cover, advance, search) run by one coordinator that regroups AI periodically; one member suppresses while others move; spoken lines tell the player what the AI is doing; AI dodges when aimed at and blind-fires when pinned. [read, raw, partial] [Orkin, Three States and a Plan](https://pages.cs.wisc.edu/~dyer/cs540/handouts/gdc2006_orkin_jeff_fear.pdf)

### Inferences
- [inference] Cheapness comes from vanilla's own habits: sight checks cached by `getSensing()`, path recompute every 1-2 s, no per-bullet decisions, burst as one server action.
- [inference] Hitscan removes vanilla's dodge window (slow arrows), so a gun NPC needs a longer wind-up and wider spread than a skeleton.

### Gaps
- Superb Warfare, Techguns soldier/turret accuracy, Flan's, MCA, Custom NPCs, Easy NPC and Scorched Guns raiders: no accuracy, reaction or burst values found. ScorchedGuns2 source was not reachable at the guessed address.
- No source for the Halo talk's claim about deliberate misses; no first-hand BioShock source.
- Piglin crossbow use and `RangedAttackGoal` were not separately read (piglins use `CrossbowAttack`, from memory, not verified).

## What is realistic to ship with the guns, and what belongs to later packages?

### Takeaway
Ship with the guns: the gunfire stimulus, hit/dart/net/stun states and the light/flare rules, all as inputs to F2.18/F2.21. Keep NPC work to one optional step (Paleo-Illagers with a gun) and leave staff, hunters and visitors to a later package that does not exist yet.

### Cited Findings
- F2.21 is size XL and depends on F2.6, F2.7, F2.17-F2.20; F4.5 depends on M3 and F4.3; F4.7 has no scope or dependencies written. [read, raw] (EB 7907-7915, 10621, 10789)
- F4.2 already adds Paleo-Illager pillagers and vindicators as digsite guards. [read, raw] (EB 10200-10230)

### Inferences
- [inference] Gun reactions should be written as a small addition to F2.21 (new sound types and one "gunfire" behaviour), so F4.7 should depend on F2.18 and F2.21, or ship a minimal stand-in (startle plus flight) if it comes first.
- [inference] Reaction animations (stagger, net struggle, collapse) need clips; only the T. rex has a `tranqed` clip (`docs/plan/art-list.md:3006`). Agents make no clips; use sleep/rest, `startled`, `roar`, run.

### Gaps
- Lead decisions needed, not inferable: whether park staff, hunters or poachers are wanted at all; whether a darted or netted animal should remember the shooter; whether gunfire near a paddock should raise stress (contentment).

## Proposals for Project Nublar (design suggestions, NOT findings)

Every number here is a proposal [inference] for playtest.

### 1. Hearing ranges (new D716 sound types, × `behaviour.hearing`)
| Type | Weapons | Awake | Running listener (×0.4) [computed] | Sleeper (×0.33) [computed] |
|---|---|---|---|---|
| gun_soft | DAN-Inject, Lindstradt, Big Boar as dart rifle, taser fire | 16 | 6 | 5 |
| gun_suppressed | any gun with silencer (M16, DRD), net gun | 32 | 13 | 11 |
| gun_light | pistol class, flare gun launch | 64 (= roar) | 26 | 21 |
| gun_loud | rifles, shotguns, Marlin | 96 | 38 | 32 |
| gun_heavy | M134, DRD unsuppressed, lethal Big Boar, AT4 launch, explosions, vehicle-mounted fire | 128 (= long call) | 51 | 42 |

- Register these as Nublar events (radius 128); vanilla events stop at 16 blocks. A hearing factor above 1 has no effect past 128 unless the listener radius grows: keep the cap.
- Impact noise: a separate small event at the hit block (18, the block range), so silenced shots that land beside an animal still matter.
- Barrel/length attachments can move a gun one row; a silencer always moves it down to gun_suppressed (M134 and AT4 take none).

### 2. A burst is one event
- One stimulus per shooter per 20 ticks, position = the shooter. Holding the trigger refreshes it; it does not multiply.
- "Episode": shots within 100 ticks of the last belong to it. Levels: first burst = ALERT; second burst or more than 3 s of fire = THREAT. The episode ends 200 ticks after the last shot (matches the D710 flight).
- Gunfire never goes to the D713 investigator for herbivores.
- Habituation: an animal that was never hurt and has had 3 episodes from beyond half range in a day drops to "look only" for gun_light and below. Any hit resets it.

### 3. Temperament groups
SP small predator (raptor, dilophosaurus), LP large predator (T. rex), SH small herbivore (Gallimimus), LH large herbivore (Triceratops), G giant (Brachiosaurus). "Hit" sizes by damage against max health: light under 5%, solid 5-20%, heavy over 20%.

| Stimulus | SP | LP | SH | LH | G |
|---|---|---|---|---|---|
| Shot, outer half of range | pack looks; leader calls | looks, sniffs | herd stops, looks | looks | ignores, head up for gun_heavy |
| Shot, inner half, first burst | backs off beyond 2× personal space | faces, warns | startle: herd flies on one heading | herd bunches, faces | looks |
| Shot, repeated | pack withdraws unless hungry, hunting or with young | goes to look, then warning | keeps fleeing | warns, ram if inside reaction distance | moves away slowly, bunches young |
| Silenced or dart-gun shot | looks | looks | looks; flees if inside 16 | looks | none |
| Near miss (ray within 2 blocks of the body box) | counts as inner-half shot, plus shooter position learned if seen | same | startle | same | looks |
| Light hit | D523 stand/retreat test; if it stands, attack with no warning | turns on shooter | panic + herd startle | faces, charges if reaction distance | turns, warns |
| Solid hit | test with re-check; pack mates join only by the existing pair/pack rule | charges seen shooter | flees | charges | roar, whip/stomp if in reach, else walks off |
| Heavy hit or below 30% health | retreat | retreat (limp) | flee | retreat unless guarding | never retreats (planned rule), moves off |
| Hit, shooter unseen | runs away from the shot direction | searches that way (F2.19 lost-prey search, at most 16 blocks) | herd flees | bunches, faces the shot direction | bunches |
| Dart hit | flinch, ALERT only; reacts to the shooter only if seen (as solid hit, one size lower); no herd alarm | same | same, startle only this animal | same | same |
| Electric stun hit | immobile; on recovery flee | immobile; on recovery retreat 50%, else charge | flee | charge | move off |
| Net | struggle in place; on release flee | on release warn then attack | flee | charge | slowed, no charge or stomp; then move off |
| Flare in flight or burning (10 s) | avoid 12 blocks | approach and look (lure), overrides hunt below a player inside personal space | avoid 16 | face; no charge at the flare | ignores |
| Flashlight in the eyes (inside 12 blocks, held 1 s, at night) | warning at once | approaches the light (film beat) | freeze 1 s then flee | warning | looks away |
| Laser dot | none | none | none | none | none |
| Explosion within 32 | retreat | faces then retreats if within 16 | flee | retreat if within 16, else face | walks off, herd bunches |
| Vehicle-mounted fire | as gun_heavy; the vehicle counts in attacker threat | may charge the vehicle | flee | charge the vehicle | stomp if in reach |

- Carve-outs that already exist and should win: young/eggs guarding, cornered rules (D523/D711), sleeping get-up, burning flight, `targeting.wild_target_players`.
- A flashlight also removes the sight score's darkness term for its holder, so it costs stealth. A lit weapon light is a real trade-off, not a free part. A laser may be left creature-neutral (its effect is on the shooter's accuracy).
- A night-vision or suppressor part gets creature meaning from the two rows above with no new system.

### 4. Herd alarm
- Reuse D710/D859. Gunfire writes the herd alarm only at: inner-half unsuppressed shot (SH), near miss (SH, SP), any hit (SH), solid hit (LH, G). One alarm per herd per episode.
- Stagger: leader reacts at once; each other member 1 to 19 ticks later (the same spread audit 438 uses for alarm screeches), or instantly for anyone hit.
- Cross-species: existing 8-block reach only.

### 5. Tranquilised, stunned, netted
- One shared "incapacitated" state (F4.5's `isImmobile()`), with a cause field: SEDATED (long, sleep clip), STUNNED (short, rest or flinch hold), NETTED (short; giants slowed instead of frozen). No sensing, no noise listening, no warnings while SEDATED or STUNNED; a netted animal still looks and roars.
- Mates treat a fallen member as a hurt member once (local panic for flee types; defenders bunch over it). No repeated alarms from its body.
- On recovery: SEDATED wakes calm, with fear of the shooter only if it saw him; STUNNED and NETTED recover angry or afraid per the table. Add one F2.12 danger place where it was hit.
- Further hits on a SEDATED animal do damage and write witnesses as normal.

### 6. Cost rules
- No per-bullet AI. The server ray already knows its path: test near misses only against dinosaurs in the box around the ray, once per burst.
- One sound event per shooter per 20 ticks; with 20 shooters that is at most 20 events a second [computed].
- Reactions are memories with an expiry, read by existing behaviours; no new sensor, no new scan.
- Decide per herd at the leader; members copy. Beyond the far band, keep only flee/no-flee.
- Queue sight tests for "did it see the shooter" in the planned D703 queue (512 per tick).
- Server switches: `gunfire.reactions` on/off, and each range. Arena servers can turn creature reactions off.

### 7. NPCs: smallest useful feature
**Step 1 (smallest): Paleo-Illager marksman.** A share of the F4.2 digsite pillagers carry one Nublar gun instead of a crossbow. Needs: F4.2 built; a `performRangedAttack` path into the same server fire code as players; a goal copied from `RangedCrossbowAttackGoal`; a pillager hold pose that already exists (crossbow pose) or a lead decision on art; loot rows. Values: see 20 ticks of sight, then an aim tell (sound and glint) 15 ticks; first burst aimed wide; bursts of 3 (rifle), pause 30-50 ticks; spread from vanilla difficulty scaled up at range; mob damage 0.5× (as Mobs TACZ); infinite virtual magazine with a visible reload every 2-3 bursts; no firing with a friendly in a cone 6 blocks ahead (as Guard Villagers); max range 32; drops gun rarely, damaged.
**Step 0 (even cheaper):** make the gun code accept any `LivingEntity` shooter and give a tag `projectnublar:gun_users`, so datapacks and NPC mods (Custom NPCs, Easy NPC, Recruits add-ons) can use the guns. No Nublar NPC needed.
**Later, only if the lead wants them:** park staff and ACU teams (dart, net and taser use on loose dinosaurs; needs a breakout alert, job orders, a player-owned team and claim checks), InGen hunters and poachers (needs spawning rules, factions, loot). None of these systems is in the plan today. Also widen D706 so that armed human NPCs count as attackers.
