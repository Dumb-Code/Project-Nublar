# Book of Dragons and FAUNA Engine: designs D1 to D22

Date: 2026-12-09. Status: written to the lead's answers of 2026-12-08; companion to `reports/Book of Dragons and FAUNA Engine for the plan.md`, which lists each decision. This file is the single source for the designs. Nothing here is in the plan yet.

Each design gives what the player sees, state, update steps as pseudo-code in Nublar's own architecture, start values with their source, data and config keys, tests, cost at 100 animals, and what not to copy. The pseudo-code is Nublar's own design; none of it is the mods' code. A value marked "Nublar's own" is a start value for playtest, not a measurement.

Review state: Codex (Astra, xhigh) reviewed D1 to D9 twice before the lead's answers (notes 09 and 10 in `research_notes/Book of Dragons and FAUNA Engine/`), then checked D1 to D13 against the answers (note 12: 54 findings, 6 blockers); all 54 were verified and fixed, and none was rejected. Codex then checked D14 to D22 against the answers, the mod source, the plan and vanilla 26.2 (note 16: 122 findings, 23 blockers). Four Claude Opus agents opened the evidence for each finding and corrected the designs: 110 applied in full, 12 in part, none rejected whole; the log of each finding is with the working copies. Neither fix round has been re-checked, and D1, D2, D5, D6 and D11 carry later additions (N7, N11, N24, N29 and the links to D14, D19 and D21) that no review has seen.

| Design | Package | Decisions it carries |
|---|---|---|
| D1 Keeper memory, and fear of non-player attackers | F2.6, F2.5 | P1, P1a, P1b, P2, P3, P4, P27, N24, I8 |
| D2 Flee and stand as a group | F2.5, F2.6 | P8, P9, N11, I1 |
| D3 Holding a target | F2.4, F2.5, F2.6 | P10, I2 |
| D4 Hunt approach per individual | F2.5 | P7, P26 |
| D5 Gene-scaled values | F2.0 | P21, P24, P25, I3 |
| D6 Readable reasons and food likes | F2.0, F2.6, F2.1 | P6, P13, I4 |
| D7 Wounds with effect | F2.6, F2.1, F2.3 | P5 |
| D8 Spreading work across a herd | F2.1, F2.2, F2.3, BH.1 | P20, I5 |
| D9 Field guide and tablet notes | Unassigned backlog, with the tablet | B1, N20 |
| D10 Senses: sight score, hearing ranges, noise investigation | F2.6 | P11, P14, P15, P22, P23, N1, N3 |
| D11 Giving, releasing and free roaming | F2.6 | P17, N7 |
| D12 Collapse and recovery for a tamed animal | F2.6 | P18 |
| D13 Three small rules: spit immunity, clone colours, paleontologist visit | F2.6, F1.5, F4.1 | P12, P16, P19 |
| D14 Body mass, weight classes and knockback | M0.B00, F2.1 | N13, N30 |
| D15 Water movement: waterline, bank toll and swim sprint | F2.1, F2.4 | N14, N15, N27, I6 |
| D16 Ground movement: reverse, two-block jump, agility gene and sleep debt | F2.1, F1.5, F2.0, F2.4 | N25, N26, N28, N29 |
| D17 Body contact: standing on a back, section push and stuck arrows | F2.1, F2.2, F2.3 | N34, N35, N36 |
| D18 Attention: food look and approach, newcomer look, touch look | F2.6, F2.5 | N2, N4, N12 |
| D19 Places: remembered danger and a remembered bed | F2.4, F2.5, F2.6 | N6, N10 |
| D20 Herd bonds: juvenile companion, keeper introduction, reunion calm | F2.5, F2.0, F2.6, F2.4 | N8, N22, N23 |
| D21 Carrying food and feeding young | F2.4, F2.0, F2.5, F2.3 | N32 |
| D22 Clip aliases, blinking and washable marks | F2.3, F2.6, F2.2 | N16, N17, N19 |

Still open for the lead (40). Until a question is answered the builder uses the default named in it:
- **D9:** when an animal with a note dies or leaves the player's park list, does its note stay readable? Recommendation, and what the builder does until answered: keep it under "Former animals" until the player deletes it; past the cap the oldest former-animal note is dropped first.
- **D10:** N1 list: which blocks go on `projectnublar:see_through`? Proposal: `projectnublar:electric_fence` (the wires), `projectnublar:low_security_electric_fence_post`, `projectnublar:high_security_electric_fence_post`, `#minecraft:fences`, `#minecraft:fence_gates` and `minecraft:iron_bars`. Glass and glass panes stay off (N1 names fences only). Until confirmed: the builder ships this proposal. Values the F2.6 task plan must set, per species: `view_cone_degrees`, `follow_range` and `hearing` (unset in all six files). Until then: no angle penalty, sight range = the follow-range attribute the F2.6 sensor already uses, hearing 1.0.
- **D11:** The bond breaks on hunger or stress (BL F2.6). A roaming animal with no herd gets the "alone" stress cause (D271) like a wild one, so a lone roamer can lose its bond. Keep that, or exempt a roaming animal from the stress break? Until answered: the rule applies unchanged (recommended: it makes "roam free" a choice the keeper must watch).
- **D11:** Eggs and young of a roaming tame that breeds with its herd: wild, or owned by its owner? Until answered: the existing nest rules, young are untamed hatchlings (D17).
- **D14:** Class and adult mass of the six Beta species, proposed, lead to confirm (table in Formulas). Until answered the builder ships the table.
- **D14:** Which mass source? (a) the franchise game-2 masses that D154's growth rule already uses (Dilophosaurus: real 400 kg); (b) the same masses scaled by (model height ÷ source height)³, so a mass matches the in-game body (T. rex 3,820 kg, Velociraptor 425 kg, Triceratops 6,940 kg, Gallimimus 600 kg). Recommendation and default: (a); one mass per species across the plan.
- **D14:** Explosion push: N13 names hits. (a) hits only; vanilla explosion push unchanged; (b) mass also resists explosion push. Recommendation and default: (a).
- **D14:** Knockback curve (B14a leaves it open: "trial the capped log curve on a hatchling and its adult"). (a) the capped log curve with maximum resistance 1.0: adults of 3,162 kg or more (T. rex, Triceratops, Brachiosaurus) are not moved by a hit; (b) the same curve with maximum 0.8: every animal moves at least a fifth as far as a vanilla mob. Recommendation and default: (a), the trial B14a names; (b) is one change of `body.knockback_max_resistance`.
- **D15:** Does the toll also apply where a route steps into wadeable water? (a) yes, every change between land and any water, as N15 is written; (b) only between land and swimming water, so a ford stays as cheap as D383 makes it. Recommendation and default: (a), the row as written; the trial shows whether fords lose too much.
- **D15:** Stamina while swimming calmly (F2.4 sets no swim rate; D260 sets running, walking and rest). (a) as walking: stamina refills, full in 240 s; (b) as running: it drains; (c) as resting. Recommendation and default: (a); only a swim sprint (N27) costs the running drain. Technical start values (toll size, exit gap, settle speed) are config.
- **D16:** N26, young: (a) the rise scales with size ratio, 2 × ratio, capped at 2, so a young animal jumps only when that passes its step height (about from growth 0.5); (b) every age of both species jumps 2 blocks, as the row says. Recommendation: (a), a hatchling a quarter of a block tall clearing 2 blocks reads wrong. Default until answered: (b).
- **D16:** N29, donors: which vanilla animals carry Agility, and with what value? D173 set donors for Stress Tolerance the same way. (a) ocelot +30 %, cat +20 %, rabbit +20 %, turtle −30 %; (b) no donor, the slider only; (c) ocelot +30 % only. In every option Agility gets no trade-off pair: D45's five pairs stay as they are. Recommendation and default: (a).
- **D16:** N25, when does an animal back up? (a) only when it leaves a feeder or drinking spot it faced, or when its next path point is > 120° off its facing and the turn gate finds no room to step-turn; never while fleeing, ridden, or with a threat memory whose target lies behind; (b) as (a), plus a fleeing animal in a dead end; (c) whenever the turn gate stops a turn. Recommendation and default: (a).
- **D17:** Which animals are "large"? (a) current mass ≥ 2,400 kg (`contact.stand_min_mass_kg`), with D14's proposed masses: every adult Tyrannosaurus, Triceratops and Brachiosaurus, and their young from about 66 %, 58 % and 35 % of adult height; Velociraptor, Dilophosaurus and Gallimimus never; (b) adults only (adult band) of species in the heavy or titanic class; (c) box height ≥ 3 blocks. Recommendation and default: (a).
- **D17:** A player who slides off a Brachiosaurus back falls about 5 blocks. (a) normal fall damage; (b) no fall damage for that one fall. Recommendation and default: (a), as for any ledge.
- **D17:** Which animals are "small" for the push? (a) a vanilla `Animal` (passive animals, dinosaur young included) whose box height and width are each ≤ 0.5 × the pusher's box height (the box-relative idea of D535's 25 % swallow rule), its own young and small group mates included; (b) as (a), but never the pusher's own young (saved parents) or a member of its group (group ids compared only when both are set). Monsters and other non-animals are never pushed in either. Recommendation and default: (a), the row as written.
- **D17:** A still large animal beside a paddock fence: (a) no rule: a player may step from its back over a fence, as from any block pillar; (b) the back does not open within 2 blocks of a fence-like block. Recommendation and default: (a), the row as written.
- **D17:** End of a stuck arrow: (a) it falls off visibly (client only, up to 20 ticks, then gone; no entity, no item); (b) it vanishes. Recommendation and default: (a), the row's "drop off".
- **D17:** A Piercing arrow passes through the body and flies on: (a) it leaves none (it did not stay where it hit); (b) it leaves one stuck arrow in each body it passes. Recommendation and default: (a).
- **D17:** On death: (a) the arrows go with the animal; the carcass (`CarcassEntity`, a plain entity, BL:3632) shows none; (b) the carcass keeps and draws them (needs a section-aware carcass renderer). Recommendation and default: (a).
- **D18:** N2: where does a player's held food rank among the F2.4 food sources (dropped items, carcasses, feeders, diet blocks in the grazing band; "the first source with a reachable target wins")? Options: (a) first, within `approach_radius`: a keeper with food beats every other source; (b) after feeders, before diet blocks: a grazing animal walks to the keeper, one with a reachable dropped item, carcass or feeder eats that; (c) last: it walks up only when no other source is reachable, so a herbivore on grass rarely does. The four decided sources keep their order in every option. Recommendation and default until answered: (b).
- **D18:** N2: how many animals walk up to one player at once? Options: (a) every eligible animal, as the row says; they stop round the player at the feed stop or where mates block them; (b) one walker per player at a time (the `FoodAttention` lease below), the others keep looking. Recommendation: (b), so a herd does not crowd and push the keeper. Until answered: (a); the server switch `attention.one_walker_per_player` (false) holds the choice.
- **D19:** N10 "covered": does leaf cover count? Options: (a) any block that blocks motion overhead, leaves included, so a tree crown is a bed; (b) solid blocks only, so only a built roof or overhang counts. Recommendation and default until answered: (a).
- **D19:** BL F2.4 Sleep says "Sleep starts when ... no danger memory exists", and BL F2.4 calls D61's place memory "Danger memory". With N6, read literally, a herd that saw one mate hurt would not sleep for a day. Options: (a) only an active threat stops sleep (the existing hunter-near check); places only cost routes; (b) a live place within range of the spot where it would lie stops sleep there: rest-spot and bed picks skip such spots (part F), and it sleeps anywhere else; if every spot is inside, it lies where it stands without sleep (lost sleep, D105); (c) any live place stops sleep for the day (the plan line read literally; it conflicts with N10's nightly return). Recommendation and default until answered: (b).
- **D19:** N6 prices routes. Should graze spots and a leader's journey targets also avoid places (part D)? Options: (a) no, routes only, as the row says; (b) yes, with the all-skipped fallback, so a herd stops grazing at the gate where a mate was shocked. Recommendation: (b). Until answered: (a).
- **D19:** N8 and N10 both claim a juvenile's rest spot: the companion's side (D20 part C) or its own bed? Options: (a) the companion's side first, as D20 part C writes; that night the Bed is neither written nor counted, and the juvenile goes back to it when apart; (b) the Bed first; the companion lies beside it when it can. Recommendation and default until answered: (a).
- **D19:** Which damage marks a place? D61 says any damage. Options: (a) every damage type; (b) not starvation, thirst or generic kill, which have no place (tag entries `minecraft:starve`, `minecraft:generic_kill`, and `{"id": "projectnublar:thirst", "required": false}` until F2.4 registers that type). Recommendation: (b). Until answered: (a); the tag `projectnublar:no_danger_place` ships empty.
- **D20:** N22 "once per day" counts per what? (a) per newcomer animal (a saved stamp on it); (b) per keeper (new saved player data); (c) per herd. Recommendation and default until answered: (a).
- **D20:** N22: may an introduction take the newcomer out of another herd? (a) yes: it leaves that herd and joins the fed mate's herd; (b) groupless animals only. Recommendation and default until answered: (a). A groupless animal joins the nearest herd by itself within 40 ticks (`JoinGroup.java:43`), so with (b) the keeper only picks between herds for an animal that has none.
- **D20:** N22 "calmly": may the newcomer challenge its new leader at once? (a) yes, by the normal contest margin and cooldown (D524, BL F2.5 part B); (b) no contest from it for one day (24,000 ticks; an absolute end time saved on it, so an unload cannot extend it). Recommendation: (b), no display at the leader on its first day. Until answered: (a), the row as written.
- **D20:** N8: should the companion be of similar age? (a) any juvenile of its species (the least growth gap is still preferred); (b) only within 0.15 growth, so a hatchling never prefers a near-grown juvenile. Recommendation: (b). Until answered: (a), `companion.age_gap` 0.5.
- **D20:** N23 "rejoins": how long must it be apart first? (a) any lost contact (one full contact sweep, part G); (b) at least 600 ticks, so a short stray does not count. Recommendation: (b). Until answered: (a), `reunion.apart_min_ticks` 0.
- **D21:** N32: may young (growth ≤ 0.5) take and carry a piece? (a) yes, as any animal (the row as written); (b) no: a young eats a full turn, since the drawn piece (0.5 block) is larger than a hatchling's head. Recommendation: (b). Until answered: (a), `food_carry.carrier_min_growth` 0. A dropped piece is a food-piece entity, not an item, so no food or genome value is created: players and hoppers cannot take it (technical default).
- **D22:** (Rule 2) Eyes of an animal lying down awake (F2.0 "Resting"): (a) open, and it blinks like any awake animal (N17 as written); (b) closed, as today's eyelid layer shows while resting (`CommonClientClass.java:109`), no blink. Recommendation and default: (a). A sleeping animal keeps its eyes closed either way.
- **D22:** (Rule 3) What washes a mark off? (a) 40 ticks in a row in water (BoD: water only, `paint/paint.json:7-10`); (b) water, or rain on an animal under open sky. Recommendation and default: (a): a keeper's identification mark should not vanish in random weather.
- **D22:** (Rule 3) A new mark on a marked animal: (a) it replaces the colour and restarts the time (the same colour is a refresh); (b) it is refused until the old mark is gone. Recommendation and default: (a).
- **D22:** (Rule 3) How long does a mark last? (a) 72,000 ticks, 3 in-game days (BoD, `paint/paint.json:3`); (b) 24,000, one day; (c) 168,000, 7 days. Recommendation and default: (a).
- **D22:** (Rule 3) Colours: (a) the 16 dye colours; (b) one fixed colour. Recommendation and default: (a).
- **D22:** (Rule 3) The applicator: (a) one "Animal Marker" item. Shapeless recipe: 1 stick + 1 white wool + 1 dye → a marker of that dye's colour with 16 uses. Marker + another dye (shapeless) → the same marker in the new colour, uses kept. At 0 uses it breaks. It is also in the mod's creative tab. (b) the same item with unlimited uses. Recommendation and default: (a).
- **D22:** (Rule 3) Removal before it wears off: (a) the owner sneak-uses any marker on the animal: the mark goes, no use spent; (b) only water and time. Recommendation and default: (a).

Left for the task plans (none needs a lead decision):
- Unset species values: `view_cone_degrees`, `follow_range` and the new `hearing` value (D10). Until set: no angle penalty, sight range from the follow-range attribute, hearing 1.0.
- The "go there" order needs a block-target input other than sneak-use, which D11 takes.
- Favourite and treat for the three herbivores wait for their plant diet tags (D6).
- Pack and herd ids are not saved; after a restart a fear row moves to the new pack when a stored attacker is seen again, else it fades into wariness of the species (D1).
- D13 needs the body layer named in the species palette data, and assumes a visiting paleontologist keeps its profession with no workstation; check both when built.
- D299 (cube cut) stays behind its profile gate and D328 (skip leg IK when not drawn) stays pending (D8).
- A reload never changes a wounded animal's missing health (set without a question, catalogue item B13b): no design holds it; it is a rule for the M0.B00 and F2.1 task plans.
- D16's sleep debt needs F2.4 to save the start of the sleep window and the ticks slept in it; if F2.4 does not, D16 adds both values.
- D17 and D21 read hit parts and mouth points that F2.1 part B and F2.3 have not built yet; D18's head turn shows on screen only once the F2.3 head-look layer exists. Until then each works as server state.
- D22's eyelid and mark layers must stay out of the baked skin key and draw as overlay passes on both render paths; this changes the layer-baking design of 2026-10-08.
- The built `DinoGroup.add` hands the lead to an outranking joiner at once, against the F2.5 rule that only contests change the leader; D20 relies on the rule, so the code needs its own fix in F2.5.

### D1. Keeper memory: what one animal feels about one player, and about the packs that hurt it
Package: F2.6 (with the F2.5 group, the F2.0 `StartleWatch` in `DinoOneShots` and D10's pure sight queries `visual(o, t)` and `sees(o, t)`; D1's calls to them never start a detection roll and never write a Debug Stick line; "noticed this episode" reads the awareness roll's result). Replaces the BL F2.6 "Reputation" bullet and the `PLAYER_REPUTATION` memory with a row per player. Decided (lead, 2026-12-08):
- P1: fear and familiarity per player beside trust; fear fades while the player is away; fear does not slow trust. Adds to D163, D286, D495.
- P1a: harm costs trust: −20 for a hit by that player, −5 for breaking its feeder or eaten tree in its space. Changes D286, D498.
- P1b: the warning and flee line follows the player, 0.5 to 1.5 × personal space, both ways. Changes D165, D218, D287, D492. D102 (aggressive mood) and the stress limit on owner safety stay as named branches.
- P2: every group member that sees a player hurt a mate or its young fears that player, a quarter of a direct hit, doubled for its own young; D10 `sees()`; no group attack. Adds to D63.
- P3: at the 6-block crossing a player in view never startles it; one noticed earlier this episode startles it unless trust > 40 % of the threshold; an unnoticed one unless > 70 %. Changes the FS F2.0 "startled at 6" row for players.
- P4: an adverse-only people prior from forgotten rows, at most 20 starting fear.
- P27: fear of non-player attackers (part J). Adds to D63, D438, D521 and also meets D60 and the BL F2.5 12-block stalker line: a seen waiting ambusher or stalker of a remembered key is a threat inside 12 × scale.
- P27, species prior (lead, 2026-12-08: "the strangers prior, as wariness of a species that hurt it before"): a dropped pack or species row adds to an adverse-only prior for that species, capped at 20 like the people prior (part L).
- P27, display (lead, 2026-12-08): a standing species plays its warning display at an animal it remembers as an attacker inside the grown radius, with no attack unless the existing fight rules start one (part M). Changes the FS F2.6 "warning display: a player or rival that the animal will attack" row: this display is not followed by an attack.
- N24 (lead, 2026-12-08): for 100 ticks after a player hits the animal, that player's care gives it no trust (part B). Adds to P1a.
Still open: none.

**What the plan already has.** Trust per player (D163, D286), the hand-filling keeper of a feeder (D495), herd alarms (D63), stress and a parent attack when its things break (D498), the place where it was hurt or a mate died (D61). This design adds a lasting fear of an identified player, pack or species that harmed the animal or a mate it saw, and a familiarity that decides how long it remembers a player.

**In game.** A daily keeper walks up to a raptor without a screech; a stranger gets one at 6 blocks; a player who hit it hard is warned at about 8. A Triceratops that saw a hard hit on a mate warns that player from up to 8.8 blocks; repeated harm takes the line to 12. A Gallimimus herd that saw a raptor pack attack runs from that pack sooner when it sees one of them waiting, and a raptor first seen inside 6 blocks startles the herd. A Triceratops that a raptor pack bit roars at one of that pack inside its grown radius (8 blocks, up to 12 after a bad bite) and does not charge. A player who hits an animal and feeds it at once sees it eat, but its trust does not rise for 5 s.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `KeeperBook` | UUID → `KeeperRow` | saved on the animal (NBT `KeeperBook`); server only; game-thread-only class |
| `trustCenti` | int, hundredths, 0..100 × the animal's tame threshold (`trust_to_tame` ÷ tamability, D286, D112) | row |
| `trustStamp`, `lastNearSample` | long game time | row |
| `trustNearTicks`, `famNearTicks` | int 0..1,199 | row |
| `fearBase`, `fearAnchor`, `fearCause` | float 0..100, long, byte HIT / WITNESS / WITNESS_YOUNG / BREAK / STARTLE / PRIOR (D6 reads it) | row |
| `familiarity` | int 0..100, never falls | row |
| `lastSeen` | long, last tick `sees(animal, player)` was true; `NEVER` (Long.MIN_VALUE) until the first | row |
| `careLockUntil` | long game time; 0 = none. Set on a hit by this player (N24) | row (saved) |
| `peoplePrior`, `priorAnchor` | float −20..0, long | saved on the animal |
| `ThreatBook` | ≤ 8 rows: key (GROUP id + type + ≤ 4 attacker UUIDs, or TYPE), `fearBase`, `fearAnchor`, `lastSeen` | saved on the animal (NBT `ThreatBook`) |
| `speciesPrior` | ≤ 8 entries: entity type → (prior float −20..0, anchor long) | saved on the animal (in `ThreatBook`) |
| `warningCooldownUntil` | long game time; the existing F2.6 warning cooldown, one per animal, shared by the player warning and part M | saved on the animal |
| witness queue | per level FIFO of incidents: victim group, impacts (attacker id, UUID, key, victim id, victim's parents, sev), candidates; plus an entity id → pending-incident count map for every attacker and victim in the queue | server, not saved |
Every write clamps. Formulas sit in a pure `KeeperRules` class. "Optional row" = trust 0 and not the owner.

**Update.**
```
A. Presence. F2.6 player sight sensor, every 20 ticks, first due phased by entity id.
   For each player inside taming.near_radius (16) from the sensor's range query, seen or not (lead):
     elapsed = (now - lastNearSample <= 40) ? now - lastNearSample : 0;  lastNearSample = now
     famNearTicks += elapsed; at 1,200: familiarity += 1, famNearTicks -= 1,200;
       if stress >= 20: record STALLED_STRESS for p (D6)
     if stress < 20: trustNearTicks += elapsed; at 1,200: trustNearTicks -= 1,200, awardTrust(p, 1),
       fearBase -= calm_fear_step * (1 + calm_trust_boost * trust/cap)
   sighting(row) for each player with `sees(animal, player)`: if lastSeen != NEVER and now - lastSeen > 40:
     fearBase = fearNow (read with the old lastSeen), fearAnchor = now; then lastSeen = now.
B. awardTrust(p, amount): if now < row(p).careLockUntil → gain 0 (N24; every path: hand feed, presence,
   feeder credit, any gesture that pays trust; D6 reads the field); else if stress >= 20 → record
   STALLED_STRESS, gain 0 (D163, all three paths); else
   trustCenti = min(cap*100, trustNow + 100*amount). If the animal is wild and this gain takes p from below
   the threshold to it, the animal tames to p and D493 "first tamed" is granted to p (the only place).
C. Reads (pure). fearNow = fearBase * fear_kept_per_day ^ (max(0, now - max(fearAnchor, lastSeen))/24000),
   lastSeen NEVER counts as fearAnchor. trustNow = max(0, trustCenti - 1000 * whole days since trustStamp);
   a write stores it and advances trustStamp by the consumed days.
D. Player events (server, in arrival order). Every fear change first re-anchors fear.
   accepted hand-feed (one result from the D6 resolver: player, food class): awardTrust(p, taming.feed_trust
     × class factor); fear -= feed_fear_relief; familiarity += feed_familiarity. Nothing else awards it.
   feeder meal (D495, animal-wide cooldown; the caller gives the filler: the feeder's last hand-filler for a bite
     at the feeder, the filler saved on a D21 piece when that piece is eaten): awardTrust(filler, taming.feeder_trust)
   hurt by p (direct or projectile owner), once per hurt event with its final outcome:
     sev = min(1, dmg / (0.25 * maxHealth)), 1 if killed; fear += hit_fear(sev) = 20 + 60*sev;
     familiarity += hit_familiarity; trust -= hit_trust_loss; careLockUntil = max(careLockUntil,
     now + care_lock_ticks) (N24; the row is made if new); record the impact (part E)
   p breaks its feeder or eaten tree in its space: fear += break_fear; trust -= break_trust_loss
   p breaks its nest block or own egg: fear += nest_break_fear (D498 stress step and parent attack unchanged)
E. Witnesses (players and part J alike). Each hurt by an attacker on a member of a group, or on a young
   animal with parents, records one impact. At the end of the tick, one incident per victim group: the
   impacts, and the candidates (members plus the victims' parents, each once).
   A hurt with no attacker (a fence shock, a fall) records a place impact for D19 part A: attacker NONE, no fear
   award, the pending-count map holds the victim only. It is urgent when the victim dies, is flushed when the
   victim leaves the level, and its sight tests share the same per-tick budget.
   The queue runs at witness.checks_per_tick sight tests per level per tick, oldest incident first,
   starting in the hit tick itself, resumable; a busy tick only delays awards.
   A killing blow is never lost:
   - Urgent incident: a hit that kills the victim (`die()` ran), or whose attacker dies or is removed in
     the same tick, is tested in full in the hit tick, ahead of the queue and outside the budget. Bound:
     one victim group, at most G candidates (group_max plus the victims' parents), two `sees()` per
     candidate and impact.
   - Flush: when an entity with a pending count > 0 dies (`die()`) or is about to leave the level
     (despawn, discard, unload: NeoForge `EntityLeaveLevelEvent`, Fabric `ServerEntityEvents.ENTITY_UNLOAD`,
     both fired while it is still in the level), every pending test of its incidents runs at once, in
     that call, outside the budget. An impact not yet built into an incident is built and tested then.
   - Gone: an incident whose attacker or victim is no longer in the level when its turn comes awards
     nothing and is dropped, with no error; a gone candidate is skipped. Death and despawn always flush
     first, so this happens only through a chunk unload, where the other party or the candidates may
     leave the level before the flushed entity.
   For candidate W, per attacker key, impacts in falling sev, skipping impacts where W is the victim:
     W saw it if sees(W, attacker) AND sees(W, victim) at the tick the test runs (D10; its ray goes through
     the vanilla per-tick sight cache; sound and thermal notice do not count). The first seen impact
     gives the award. A test that runs after the hit tick reads the entities where they are then.
   Award, once per (W, attacker key) per incident: fear += round(witness_share × hit_fear(sev)) ×
     (W is a parent of that victim ? 2 : 1); cause WITNESS or WITNESS_YOUNG. No alarm (the hurt writes the
     F2.5 panic timer, D63). No attack: fear only moves the line of part G.
F. Player startle (P3). StartleWatch.inside(id) is still called for every threat inside 6 blocks. At a
   player's crossing: `sees(animal, p)` now → no startle; else a live awareness episode for p that existed before
   this check's roll → startle if trust ≤ 40 % of the cap; else → startle if trust ≤ 70 %. Computed in
   integer hundredths. On a startle: fear += startle_fear × surprise, surprise = (1 - knew) × (1 - trust/cap),
   knew 0.5 or 0. The clip plays only where the Art list marks `startled` Done (Velociraptor, Nublar model);
   else no clip and the flee or warning starts at once.
G. ReactionRule.resolve(animal, entity) → (radius r, exempt). Warning start and cancel, the attack, the flee
   start and D6 read it; D2's player-facing branches read it too.
   player: r = personal_space × clamp(1 + 0.5*fearNow/100 - 0.5*known/100, 0.5, 1.5), known =
     min(100*trust/cap, familiarity). Exempt: the owner while stress < stress_threshold (BL F2.6 owner
     safety); known >= 60, fear < 10 and stress < 20; D287 (calm, sneaking, its food in hand). Branch D102:
     in the aggressive mood a standing species warns at its notice range, as decided, not at r. D492's
     hungry factor applies after this rule. A warning starts when a noticed, non-exempt player is inside r
     and cancels outside r or follow range.
   non-player with a ThreatBook row: r = the species rule's own distance for that entity (the 12-block
     stalker line, also for a seen waiting ambusher of that key; personal space otherwise) ×
     (1 + threat_memory.effect × 0.5 × fearNow/100), applied once. Flee species: the existing flee path
     starts inside r. Standing species: part M. No attack target, no prey-list change. An entity
     whose key has no row uses fearNow = −(its type's species priorNow) (part L), else the species rule. Young, eggs, nests: unchanged.
H. People prior. priorNow = prior × 0.85^((now - priorAnchor)/24000). On an optional-row drop:
   c = clamp(round((trust - fear) × familiarity/100/3), -5, 0); store (clamp(priorNow + c, -cap, 0), now).
   A new row reads fearBase = min(prior cap, -priorNow), cause PRIOR. The cap is at most 20 and is applied
   on insert, on load and after a config change.
I. Keeping players. Rows with trust > 0 and the owner row sit outside the cap (D286 holds; such a row
   reaches trust 0 after ceil(trust / trust_decay_per_day) days away). Optional rows: at most max_rows.
   Once per 24,000 ticks per animal (phased by id), after each insert and on load: drop optional rows with
   away >= away_days and familiarity < keep_familiarity; over the cap evict lowest familiarity, then oldest
   lastSeen, then UUID. The cap runs after the write; a lower cap trims only optional rows.
J. Non-player attackers (ThreatBook). A row is made only by harm: hurt by an animal (a Nublar dinosaur or a
   vanilla Animal) or a hostile mob (Enemy), direct or projectile owner, any group included, or a part E
   award for such an attacker. Key: the attacker's F2.5 group id (with its type and up to 4 attacker UUIDs)
   when it has a group, else its entity type. Fear += hit_fear(sev) when hurt, the part E award when it
   saw; same fading, same sighting rule as part A with `sees(animal, entity)`. Match: an entity in a group matches only a row of that
   group id; if the stored group id no longer exists (restart, split) and the entity's UUID is stored, the
   row re-keys to its current group; an unmatched retired row fades and leaves by the cap. An ungrouped
   entity matches its TYPE row. Reads only when a sensor already lists the entity, skipped when the book
   is empty. At most 8 rows (also trimmed on load and after a config change), oldest lastSeen out;
   a row that leaves (cap or fade below 1) feeds part L.
K. Predator startle (P27). DinoOneShots, every 10 ticks, over the existing sensor output: keep the ids of
   threats (DinoOneShots.isThreat, non-player) with `sees(animal, t)` at the previous check. Per threat, once:
   `sees` now, not before, and inside 6 → surprise startle; else entering 6 (StartleWatch) → approach
   startle. One shared 400-tick cooldown. The book is not read: the first encounter counts.
L. Species prior (P27). priorNow = prior × 0.85^((now - anchor)/24000), per entity type. When a ThreatBook
   row of type T leaves: c = clamp(-round(fearNow/3), -prior_per_drop, 0); store (clamp(priorNow(T) + c,
   -prior_cap, 0), now) together. A new row of type T starts at fearBase = -priorNow(T) before its first
   gain; an entity of type T with no matching row reads it in part G. The entry never makes a type start
   friendlier. At most 8 entries, oldest anchor out. prior_cap is at most 20 and is re-applied on insert,
   on load and after a config change.
M. Display at a remembered attacker (P27). A step inside the D63 standing reaction (face the threat), not a
   FIGHT behaviour. Runs when: a standing species (`flee_or_stand` stand, or a carnivore whose D13
   stand-or-retreat test says stand), awake and not downed (D12), in no fight, hunt or flee; an entity e
   that matches a ThreatBook row (part J; a species-prior-only entity does not count) with sees(animal, e)
   and inside part G's r. Then: face e; if now >= warningCooldownUntil and the species has a Done display
   clip (table below): play it once, facing e; warningCooldownUntil = now + the species warning cooldown
   (D102 halves it in the aggressive mood, as for players). No Done clip: face only.
   Never: ATTACK_TARGET, a fight record (D524), a bluff (D528, which runs only inside a fight), a herd
   alarm, a stress step. A fight starts only by the existing rules (it or its young is hurt, a guarded nest,
   a hunt); D102's "attack after a warning" stays for players only. The clip runs to its end unless a higher
   activity takes over; e leaving r or sight ends the facing after the clip.
   | Species | Clip (art list) | Today |
   | Tyrannosaurus | `roar`, Done (7.5 s) | display |
   | Triceratops | `roar`, Done | display |
   | Brachiosaurus | `roar`, Done | display |
   | Velociraptor (Nublar, Sorna) | threat display: Placeholder (Nublar), none (Sorna) | face only |
   | Dilophosaurus | `intimidate`: Needs conversion | face only |
   Sound: the species' threat sound only where the art list marks it Done; none is Done today, so silent.
```

**Art needed (already rows in the art list; part M works without them).** Velociraptor threat display (screech) clip; Dilophosaurus `intimidate` conversion; a Done threat sound per standing species.

**How part J fits the decided rules.** Unchanged: prey, avoid and never-attack lists (D438) and the D520 prey score (a hunter never reads fear); the flee list's members; the stand-or-retreat ratio and its re-check (D13, D523; fear never enters threat); the danger place (D61); the failed-target ring; the stalk end on notice (D521); the herd alarm (D63), which a startle still writes. Changed in reach only: D60 ambush and the 12-block stalker line, for remembered keys (header). Balance: prey that survived an ambush is harder to ambush again by that pack or species, if it sees the ambusher waiting; `threat_memory.effect` (0..1) scales that down in playtest.

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Calm-minute trust, hand-feed base, feeder, decay | +1, `taming.feed_trust` 10, +2, −10 | trust per 1,200 eligible ticks / feed / meal / day, all behind stress < 20 | Taming speed, as decided | D163, D286, D495 |
| Hit and break trust loss | 20, 5 | trust | Harm undoes taming | P1a |
| Care lock after a hit | 100 | ticks; locked while now < hit + 100 | Feeding right after a hit buys nothing | N24; the mod: `taming.careful_ticks` 100 (CourtshipTuning.java:19), window `now - hurt < 100` (Representation.java:632-633, Knowledge.java:241-242) |
| Calm fear relief | 2 × (1 + 4 × trust/cap) | fear per calm minute | A trusted keeper calms a fright faster | Nublar's own; the mod eases fear 0.02 × (1 + 4 × like) per 1,200 ticks (SocialBookTuning.java:7-9, 19; SocialBook.java:449-458), a different input |
| Hand-feed fear relief, familiarity | 10, 5 | fear, points | One feed undoes a startle | relief Nublar's own (the mod: kindness 0.08, melt 1.25, SocialBook.java:367-387); familiarity `acts.note.familiarity` 0.05 |
| Calm-minute familiarity | 1 | per 1,200 ticks within 16 blocks | Keep line after 20 minutes near | Nublar's own |
| Hit severity | dmg ÷ (0.25 × max health), cap 1 | 0..1 | A sword hit on a raptor is severe | TouchSense.java:10-16 |
| Hit fear, familiarity | 20 + 60 × sev, 5 | fear, points | One hard hit is remembered | Nublar's own (the mod learns 0.5 of a blow, `acts.blow.learned`) |
| Witness fear | 0.25 × hit fear (5..20); × 2 for a parent of the victim | fear | Mates remember who hurt one of them | 0.25: `acts.witness.learned`; applied to the victim's hit fear and × 2: Nublar's own (P2). The mod sets RIVAL or ATTACKS at min(1, max(same-type intensity, 0.4 + dmg ÷ max health)) for an identified attacker and victim (Bend.java:148-150; Knowledge.java:1024-1052) |
| Witness sight tests | 512 | per level per tick | Delays a witness; killing blows and flushes run outside it; only a chunk unload drops one | Nublar's own |
| Break fear | 10 (feeder, tree), 30 (nest, egg) | fear | Wrecking its things is remembered | Nublar's own |
| Fear kept per day away | 0.85 | factor | Fear 80 is 58 after 2 days away | `memory.feeling_kept_per_day` (SocialBook.java:170-181) |
| Away days, keep familiarity, optional player rows | 2, 20, 32 | days, points, rows | A passer-by is forgotten | `memory.away_days`, `kept_line` 0.2, `recent_rows` (SocialBook.java:541-581) |
| Return gap, presence gap | 40, 40 | ticks | | Nublar's own (2 sensor periods) |
| Line scale, keeper line | 0.5..1.5, known 60 and fear < 10 | factor, points | Raptor (6): keeper 3, stranger 6, feared 9 blocks | P1b range; terms Nublar's own |
| Startle trust lines, startle fear | 40 %, 70 %, 10 × surprise | of the cap, fear | | P3; fear `acts.surprise.learned` 0.1. The mod's ring is 8 blocks (`knowledge.startle_ring`), reference only |
| People prior per row, cap, divisor, wear | −5, ≤ 20, 3, 0.85/day | fear | | P4 cap; divisor `social.kind_acquaintances` 3; rest Nublar's own |
| Threat rows, effect | 8, 1.0 | rows, 0..1 | Reaction distance × 1.0..1.5 toward a remembered key | P27 |
| Species prior per drop, cap, divisor, wear, entries | −5, ≤ 20, 3, 0.85/day, 8 | fear, entries | A stranger pack of a species that hurt it is met up to 1.1 × farther | P27 (cap as P4); divisor `social.kind_acquaintances` 3; rest Nublar's own |

**Data and config keys.** No species key (reads `personal_space_radius`, `flee_or_stand`, `follow_range`, `stress_threshold`). TOML, server; out-of-range values clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `keeper_memory.max_rows`, `.away_days`, `.keep_familiarity` | int, double, int | 4..128, 0.5..30, 0..100 | 32, 2, 20 |
| `keeper_memory.fear_kept_per_day`, `.calm_fear_step`, `.calm_trust_boost` | double, int, double | 0..1, 0..20, 0..10 | 0.85, 2, 4 |
| `keeper_memory.feed_fear_relief`, `.feed_familiarity`, `.hit_familiarity` | int | 0..100 | 10, 5, 5 |
| `keeper_memory.hit_fear_base`, `.hit_fear_scale`, `.break_fear`, `.nest_break_fear` | int | 0..100 | 20, 60, 10, 30 |
| `keeper_memory.hit_trust_loss`, `.break_trust_loss` | int | 0..100 | 20, 5 |
| `keeper_memory.care_lock_ticks` | int | 0..1,200 | 100 |
| `keeper_memory.witness_share`, `.witness_young_factor`, `.witness_checks_per_tick` | double, double, int | 0..1, 1..4, 16..4,096 | 0.25, 2, 512 |
| `keeper_memory.line_min`, `.line_max`, `.keeper_known`, `.keeper_max_fear` | double, double, int, int | 0.1..1, 1..3, 0..100, 0..100 | 0.5, 1.5, 60, 10 |
| `keeper_memory.people_prior_cap`, `.people_prior_per_row` | int | 0..20, 0..20 | 20, 5 |
| `startle.surprise_fear` | int | 0..100 | 10 |
| `threat_memory.max_rows`, `.effect` | int, double | 1..8, 0..1 | 8, 1.0 |
| `threat_memory.prior_cap`, `.prior_per_drop` | int | 0..20, 0..20 | 20, 5 |

**Tests.** Each asserts the change happened before any bound.
- Unit `KeeperRules`: fear 80, two reads at day 2 → both 58; 2 days unseen, then two sightings 20 ticks apart → 58 after each, for a player row and a threat row; a row never seen anchors on fearAnchor; trust 50 read at day 3 → 20; presence 1,199 ticks → no gain, 1,200 → +1; a 60-tick gap adds 0; prior −10 at day 0 with a −5 drop at day 1 → −13.5, at day 2 → −11.475; a save with prior −50 or a config cap of 50 → a stranger starts at 20.
- Unit `KeeperBook`: cap 4 with 5 keepers of trust > 0 → all 5 kept; a save with the owner last reloads with the owner and ≤ 32 optional rows; a new row that gains trust in its first write is not evicted.
- GameTest: a calm keeper behind a wall within 16 blocks gains +1 trust per 1,200 ticks and lastSeen does not change; at stress 25 trust stays and familiarity rises; a stressed animal eats from its keeper's feeder → trust unchanged, calm → +2.
- GameTest: a treat hand-feed → trust +20 exactly once; with `taming.feed_trust` 8 → +16; two uses in one tick → one feed; two players inside 2,400 ticks → only the first gains.
- GameTest: tamability −50 % → trust passes 100 and tames at its threshold; D493 granted once, to that player.
- GameTest: a hit costs the player 20 trust; a feeder break 5; each once.
- GameTest, N24 (stress held at 0 by the fixture, feed cooldown reset per case, three animals): hit at tick T then an accepted hand-feed in tick T → it eats, trust gain 0, fear relief and familiarity still apply; feed at T + 99 → gain 0; feed at T + 100 → +10. Presence minute and feeder meal completing at T + 50 → 0; a second hit at T + 60 moves the end to T + 160. Another player's feed at T → +10. Save and reload at T + 50 → still locked to T + 100.
- GameTest: Gallimimus herd of 6, one hit: 3 members that see attacker and victim gain 0.25 × the victim's hit fear; one behind a wall, one asleep, and one that sees the attacker but not the victim behind a wall gain 0.
- GameTest: one tick, five hits on five members at separate places: a member that saw only the fifth hit is credited for it; a struck member credited for another member's hit it saw, never its own; a parent of a hit young gets × 2, a non-parent that saw the same hit × 1.
- GameTest: a Triceratops witness of a hard hit (fear 20) warns the attacker at 8.5 blocks (inside 8.8) and cancels at 8.9; a keeper with known 60 and fear 0 walks to 4 blocks unwarned; a sneaking stranger with food is not warned (D287); the owner at stress above the threshold is warned; in the aggressive mood a standing animal warns the feared player outside its scaled radius (D102).
- GameTest, P3: a player in view enters 6 blocks → no startle; the tick after the player leaves sight (episode live) → startle at trust 40 %, none at 41 %; never noticed → startle at 70 %, none at 71 % (checked without the placeholder Gallimimus `startled` clip: herd alarm and flight).
- GameTest: a stranger with familiarity 10 and trust 0 is gone after the 2-day sweep; familiarity 30 is kept with fear × 0.72.
- GameTest, part J: pack A bites a Gallimimus for 8 (sev 0.8, fear 68) → one row for pack A; a stalking raptor of uninvolved pack B at 14 blocks → no flight; one of pack A → flight (12 × 1.34 = 16.1); effect 0 → no flight from either. After a restart, the stored biter is seen → the row re-keys to its new group; pack B still unmatched. A split leaves the row with the half that keeps the group id.
- GameTest, ambush: the same ambush with pack A (remembered), pack B and effect 0: the waiting pack A ambusher seen at 14 blocks → the prey flees before the spring; pack B and effect 0 → the spring at 6 and a predator startle.
- GameTest, part K: a raptor seen at 10 that walks to 4 → one approach startle; a raptor first revealed at 4 from behind a wall → one surprise startle, with an empty ThreatBook; a remembered Triceratops attacker revealed at 4 → no startle; a pig revealed at 4 → none.
- GameTest, standing route: a Triceratops hurt by a zombie (TYPE row; zombies have no group) faces a zombie between its base and grown radius and stops facing it outside; a skeleton (no row) at that distance → no reaction; effect 0 → no reaction beyond the base radius.
- GameTest, part M: a Triceratops bitten by pack A sees an A member inside r → `roar` once, facing it, warningCooldownUntil set; no ATTACK_TARGET, no fight record, no bluff, no herd alarm through the clip and 200 ticks after; a second display only after the cooldown; a player warning just played → no display until it ends; aggressive mood → cooldown halved, still no attack; pack A bites it → the existing fight starts. A Velociraptor with the same row faces, no clip. A pack C raptor read only through the species prior → no display. A sleeping or downed Triceratops → nothing.
- GameTest: nine attacker keys → 8 rows, oldest out; an iron golem's hit makes no row.
- Unit `KeeperRules`, part L: a pack row of fear 60 leaves → raptor prior −5 (capped per drop); five such drops → −20, never lower; −10 at day 0 with a −5 drop at day 1 → −13.5, at day 2 → −11.475; a save with −50 or a config cap of 50 → −20 on load.
- GameTest, part L: after pack A's row leaves, a stalking raptor of uninvolved pack C at 12.2 blocks → flight (line 12 × 1.025 = 12.3 with prior −5); at 12.4 → none; a zombie at that distance → no change; a new row for pack C starts at fear 5 before its hit; effect 0 → no flight.
- GameTest: `/projectnublar debug roundtrip` keeps KeeperBook and ThreatBook (D391).
- GameTest: a one-hit kill of a Gallimimus in front of its herd of 12, with the queue pre-filled beyond 512 tests: in that tick every member with `sees()` of attacker and victim has its witness fear, the others none. A hard hit queued behind a full queue, then a fatal second hit on the same victim 10 ticks later: the first incident's awards arrive in the second hit's tick, once each. A chunk unload with a queued incident: no award, no error, the queue and the count map empty.
- GameTest, cost: a herd of 100 Gallimimus (`group_max` raised for the test); in one tick a player, a raptor pack and a zombie hit 30 members: the test computes the expected awards from the fixture geometry; assert those awards > 0 and exact, each (witness, key) once, then that the queue drains within ceil(tests / 512) ticks, ≤ 32 optional player rows and ≤ 8 threat rows per animal, 0 KeeperBook payloads. Timing measured apart (JFR).

**Cost.** Rows are per player, per attacking group or per attacker type, never per individual of a group or per herd mate. Averages over a full sensor period for the 5-player fixture, phased by entity id (ids sharing a phase bunch into one tick): 100 animals hold ≤ 500 trust or optional player rows and ≤ 800 threat rows and ≤ 800 species-prior entries (≈ 110 KB heap); 25 player-row updates per tick; threat lookups ≤ 8 per listed entity per scan, only for entities a sensor already found, none for an empty book. Witness work per incident: candidates C × (distinct attackers + impacts scanned) `sees()` calls (at most one ray per new pair per tick, through the vanilla sight cache); awards ≤ C × distinct keys. Worst case, a whole herd of 100 hit in one tick: about 2 × 100 × 100 = 20,000 tests, spread at 512 per tick over 40 ticks; awards arrive late, none lost except through a chunk unload. Unbudgeted work: an urgent incident or a flush costs at most 2 × G `sees()` per impact in its group (G = 100 for the test herd: 198 calls for a one-hit kill, one tick); the worst unbudgeted tick is a sweep or explosion that kills k members of one herd, ≤ 2 × G × k calls, rays capped at one per (candidate, entity) pair by the sight cache, so ≤ G × (k + attackers) rays. Part M: no new scan; it reads part G's result for entities a sensor already lists, and starts at most one clip per animal per warning cooldown (10 to 20 s proposed, FS F2.6; at least 5 s when halved). N24: one long compare per trust award. No new packets (the clip uses the existing animation sync).

**Do not copy.**
- The mod's witness has no cone or sleep check and a kill uses another ray (Perception.java:130-137, FaunaWorldEvents.java:186-191): here a witness needs `sees()` of both attacker and victim.
- The mod keeps one opinion per individual it meets and never evicts visible ones (Knowledge.java:2037-2051): here non-players are one row per group or type, 8 at most.
- The mod's per-kind sum has no decay (SocialBook.java:58-115): here the species prior is adverse-only, capped at 20 and worn 0.85 per day.

### D2. Flee and stand as a group: no-way-out test, shared flee heading, herd defence
Package: F2.6 (Flee or stand, Lost sight and fleeing), F2.5 part A (herd steering) and part B (Calls and alarms). Serves or changes: D523 (gives "an animal with no flee path" its test; BL F2.6 "These never retreat" bullet); D13, D63, D485, D488 (served, unchanged); D40 (served: its reachable-area record keeps 8 extreme cells); D218 (changed for the adult Gallimimus, P9); PFC section 7 question 3 and PFC section 5 "Coordinated flight" (settled, P8).
Decided (lead, 2026-12-08):
- P8: a fleeing herd runs on one shared heading from the start; each animal's own escape is the fallback when its shared path is blocked. Settles PFC question 3. The front, rear, blocked-route and leader-lost scenes still run and must pass. `ai.flee.herd_heading` stays as a switch, on by default.
- P9: after 3 failed escape paths in a row, a cornered adult Gallimimus may kick or bite a threat inside reaction range, behind the existing target switches (D488, owner safety). Young of every species never do. Changes D218 for the adult Gallimimus only. "In a row" has no time window: only an escape, a new threat or the end of that flight resets it.
- N11: an animal in a closed pen first runs to the farthest point it can reach from the threat; only after that does a failed escape count. Adds to P9 and to the D523 count. No new fill: the point comes from the D40 reachable area.
- The D523 failed-escape test (I1) is unchanged.

**In game.** A surprised Gallimimus herd runs as one body. It turns along a fence that blocks its line. An animal whose line would pass the threat breaks off on its own escape. An adult Gallimimus trapped in a small pen first runs to the far side from the threat; there it fails three escapes, then kicks the threat that comes inside its reaction range (`attack1`/`attack2` "Cornered defence", Art Done). A young one keeps trying to flee. A raptor that retreats from a T. rex into a dead end turns and fights on, and retreats when a way opens.

**Assumptions.** (1) One escape attempt is one flee point (BL "Lost sight and fleeing": 16 blocks, re-pick on arrival or every 20 ticks) plus its walk, including any stuck-ladder rungs on that walk. (2) Shared flight uses the existing context steering and adds no path per member. (3) Collective retaliation is not in this design: it would change D13. "Herd defence" means a standing herd stands (D485), a cornered fighter fights on, and a cornered adult Gallimimus defends itself. (4) Flight needs no clip. Gallimimus walk and run are "Needs conversion" and its startled clip is a placeholder (Art). Flight plays whatever the ordinary `MovementGait` selector has, and tests check state and motion, not clips. (5) "Reaction range" is the radius of D1's `ReactionRule.resolve` for that threat: the player branch (P1b: 0.5 to 1.5 × personal space, with its exemptions) or the non-player branch (species rule distance, grown by a ThreatBook row).

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `FLEE_FAILS` | record (threat UUID, episode id, count 0..K, firstFail long game time) | server memory. D523: expiry `fail_window_ticks` after firstFail. P9: no timer; cleared with that threat's AVOID episode |
| far point | (cell BlockPos, area version int, done boolean) | field on the flee behaviour, not saved; reset with the episode |
| `DinoGroup` reachable area (D40) | adds `extremes`: 8 BlockPos and `closed` (the fill ended before its cap) | group field, filled in the existing D40 pass |
| `DEFENDING` | unit | server memory, set and cleared by part 2b; AVOID does not run while it is present |
| `CORNERED` | record (opponent UUID, fight episode id, retestDue long game time) | server memory, expiry `cornered_hold_ticks`; held past expiry while a retest is DELAYED |
| retreat candidate | path + (opponent UUID, fight episode id) | field on the fight behaviour, not saved; dropped on any opponent or activity change |
| `FLEE_MODE` | enum SHARED / OWN, set to SHARED on joining a flight | server memory, expires with `AVOID_TARGET` |
| `DinoGroup.flight` | incident (source UUID), H (unit x, z), last source position Vec3, until and lastStep (long game time) | group field, server only, not saved; cleared on flight end |
| `behaviour.cornered_defence` | boolean | species JSON; true only in `gallimimus.json` |
Nothing is synced. The Debug Stick line adds "cornered".

**Update.**
```
// 1. Escape result. AVOID activity, flee behaviour. Each attempt ends with exactly one terminal result:
//    ESCAPED   path end and walk both gain >= min_gain_blocks of distance from the threat
//    FAILED    no flee point; no path (read only after D19 part C's single retry without the place cost has ended); path gain < min_gain_blocks; or the walk ends stuck after its last ladder rung
//    DELAYED   the path budget, the J16 throttle or FallbackBudget refused the search, or the D19 retry is deferred: attempt stays open, retried next tick
//    CANCELLED activity changed, the threat changed or left: no result
// Counting runs for a D523 retreat from a fight (episode = fight episode; failures count only inside
// fail_window_ticks from the first), and for AVOID of an adult Gallimimus (P9; episode = the AVOID episode
// of that threat, from AVOID_TARGET set to cleared; no window). Never for a young animal's AVOID.
// DELAYED neither counts nor resets.
on FAILED:  if FLEE_FAILS.threat != threat or its episode differs: FLEE_FAILS = (threat, episode, 0, now)
            count += 1; next attempt due at now + retry_ticks
            if count >= fail_count: CORNERED = (threat, episode, now + retest_ticks); clear FLEE_FAILS
on ESCAPED: clear FLEE_FAILS
// A SHARED-mode failure is never FAILED here: the member switches to OWN with zero strikes.

// 1b. Far point (N11). Before the first counted attempt of an episode (both counting paths), once:
if the group's D40 area is missing or not closed, or o is not in it: far point done (no step)
F = the extreme cell with the largest horizontal distance from the threat; tie: the one nearest o
if dist(F, threat) < dist(o, threat) + min_gain_blocks: done                // already as far as it gets
else one path to F (path budget; DELAYED retries next tick) and walk. Done when: o is within
     far_point_arrive_blocks of F; the walk ends stuck after its last ladder rung; there is no path; or the
     D40 area version changes (then F is chosen once more from the new area, still the same step).
// The far-point walk is never ESCAPED or FAILED: FLEE_FAILS is untouched until it is done.
// D40 pass (existing fill, no new cells): for each filled cell keep the max of x, −x, z, −z, x+z, x−z,
// −x+z, −x−z: 8 compares per cell.

// 2a. Cornered fighter (D523). FIGHT activity, conditions read on change.
on CORNERED set: ATTACK_TARGET = opponent if it is still a valid target under the existing rules
                 (alive, D488 switches, owner safety, babies never target players); else clear CORNERED
D523 re-check (existing, every 20 ticks): CORNERED present -> never retreat
// 2b. Cornered adult Gallimimus (P9). Checked each tick of its running flee behaviour (AVOID) or attack
//     behaviour (FIGHT). eligible = adult, CORNERED.opponent == the AVOID threat, threat alive, and
//       player: (r, exempt) = D1 ReactionRule.resolve; not exempt; never the owner; a wild animal needs
//               targeting.wild_target_players, a tamed one targeting.tamed_attack_other_players (D488)
//       other:  on the species flee list; r = D1 ReactionRule.resolve, its non-player branch
//     eligible and distance <= r -> set DEFENDING and ATTACK_TARGET = threat. AVOID requires DEFENDING
//       absent, so FIGHT runs one defence: attack1/attack2 at that one target, no warning (D218).
//     DEFENDING and (not eligible, distance > r, or CORNERED cleared) -> clear DEFENDING and ATTACK_TARGET
//       on that tick; AVOID resumes and the escape attempts continue.
retest at retestDue (absolute game time, phase by entity id): one flee search as a probe, tagged with
       CORNERED's opponent and episode; the path is not set on the navigation. Probe results:
       PATH_AVAILABLE (a path whose end gains >= min_gain_blocks from the opponent) -> clear CORNERED (and DEFENDING),
         keep it as the retreat candidate; a fighter commits it at the next D523 re-check only if it still
         retreats, a Gallimimus commits it at once (its AVOID resumes). The walk is a normal attempt:
         ESCAPED or FAILED is counted after the walk.
       FAILED -> retestDue += retest_ticks, refresh expiry. DELAYED -> keep CORNERED, try next tick.
       A probe or candidate whose tag no longer matches the current opponent and episode is discarded.

// 3. Shared heading H (default; ai.flee.herd_heading). GroupManager.
// The herd alarm (BL F2.5) only writes the members' avoid memories; the flight starts at AVOID entry, so an
// alarm that lands before any member is in AVOID loses nothing.
on member m entering AVOID from source s, or an alarm refresh from s:
  if the group's flight has source s: until = now + 200; m joins (FLEE_MODE = SHARED); return
  if this is an alarm refresh: return                                     // nobody in AVOID yet
  v = m.pos - s.pos; if |v| == 0: return                                  // m flees by own rule
  flight = (s, H = unit(v), until = now + 200); m: FLEE_MODE = SHARED      // one flight per incident
every heading_step_ticks:
  if now > until: end flight; return
  source position = entity position if loaded, else the last kept position
  one fused pass over the group's members (the only member loop of the step):
     for each member in AVOID with FLEE_MODE SHARED: n += 1; sumRel += m.pos - source.pos;
        sumVel += m.velocity; ahead |= (source within front_cone of H and within 16 blocks of m)
  if n == 0: end flight; return                                          // before any division
  if ahead: H = unit(sumRel) if nonzero                                  // emergency re-aim, no turn limit
  else if |sumVel / n| >= mover_speed: H = rotateToward(H, unit(sumVel), max_turn)
member in SHARED, HerdMoveControl steering (at most 10 evaluations per herd per tick, due after max(2, ceil(n/10))):
  steer at m.pos + H * lookahead_blocks; speed 1.4 within 7 blocks of the threat, else 1.25
  ProgressMonitor measure = horizontal distance from the source; stuck -> FallbackBudget path to m.pos + H * 16
  -> OWN when the threat is inside personal space and dot(H, m.pos - source.pos) < 0, or the fallback path FAILED
member in OWN (fallback, or switch off): the BL individual flee; part 1 counts as set above
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| fail_count K | 3 | failed attempts in a row | Tries before a retreating fighter fights on, or an adult Gallimimus defends (P9) | Nublar's own (lead P9: 3); FAUNA adds 0.2 stuck pressure per failed route against a 0.5 line and decays it ×0.97 per think (`F/core/FaunaMind.java:1413-1420`, `F/drive/SurvivalTuning.java:39`) |
| extremes; far_point_arrive_blocks | 8 cells; 2 | cells; blocks | Where a penned animal runs first; when it has arrived | Nublar's own. FAUNA scans every cell of its own pocket fill and scores distance from the threat plus distance from the animal (`F/move/Pocket.java:147-165`, `F/core/Verbs.java:119-122`) |
| fail_window_ticks | 200 | ticks | Older failures do not add up for a retreating fighter (D523); the P9 count has no window | Nublar's own |
| retry_ticks | 10 | ticks | Least gap between counted failures | Nublar's own |
| min_gain_blocks | 4 | blocks | Least distance gain that counts as an escape | Nublar's own |
| retest_ticks; cornered_hold_ticks | 60; 100 | ticks | How often a cornered animal looks for a way out; how long "cornered" lasts with no new failure | Nublar's own |
| mover_speed | 0.05 | blocks/tick, on the mean velocity | Below it, H keeps its value | `F/know/Herd.java:53` (`mean.length() < walking`), `F/know/KnowTuning.java:66` |
| heading_step_ticks | 20 | ticks | How often H is recomputed | the F2.5 manager step |
| max_turn_degrees | 45 | degrees per step | Smooth turns; a full reversal takes 4 steps unless the threat is ahead | Nublar's own |
| front_cone_degrees | 60 | degrees, half-angle | Threat ahead re-aims at once | Nublar's own |
| lookahead_blocks | 8 | blocks | Steering target ahead of each member | Nublar's own |
| flight end | 200 | ticks after the last alarm refresh | Upper end of `AVOID_TARGET` (BL F2.6) | plan |
The FAUNA herd flight, for reference: when the share of known pack mates startled in the last 30 ticks is at least 0.34 (`F/core/FaunaMind.java:388-403`, `F/drive/SurvivalTuning.java:47`) and the startled mates' mean horizontal velocity reaches 0.05 blocks/tick (`F/know/Herd.java:36-53`), the share adds to the threat bid and an avoidance source sits 24 blocks behind that mean heading (`F/drive/ThreatDrive.java:73-75, 121-123, 135-136`). With either gate unmet, the share adds nothing. The animal flees from the mean of its threat points (`F/behavior/Flee.java:71-73`), so that source alone makes it run with its mates. Nublar keeps its event alarm, takes the same speed test on the mean, and steers along H directly.

**Data and config keys.** TOML server, section `ai.flee`, and one species JSON key.
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| species `behaviour.cornered_defence` | boolean | | false; true in `gallimimus.json` | true is allowed only in the Gallimimus file (P9); true in any other species file fails the file and the built-in file is used (D436) |
| `ai.flee.fail_count` | int | 1..10 | 3 | clamp |
| `ai.flee.far_point_arrive_blocks` | double | 1..8 | 2.0 | clamp |
| `ai.flee.fail_window_ticks` | int | 20..2400 | 200 | D523 count only; clamp; raised to fail_count × retry_ticks if below, one log line |
| `ai.flee.retry_ticks` | int | 1..100 | 10 | clamp |
| `ai.flee.min_gain_blocks` | double | 0..16 | 4.0 | clamp, finite |
| `ai.flee.retest_ticks` | int | 20..600 | 60 | clamp |
| `ai.flee.cornered_hold_ticks` | int | 40..2400 | 100 | clamp; raised to retest_ticks + 20 if below, one log line |
| `ai.flee.herd_heading` | boolean | | true | wrong type → default |
| `ai.flee.heading_step_ticks` | int | 10..100 | 20 | clamp |
| `ai.flee.mover_speed` | double | 0.01..0.5 | 0.05 | clamp |
| `ai.flee.max_turn_degrees` | double | 5..180 | 45 | clamp |
| `ai.flee.front_cone_degrees` | double | 0..90 | 60 | clamp |
| `ai.flee.lookahead_blocks` | double | 2..32 | 8 | clamp |

**Tests.**
- Unit, `FleeFailCounter`: 3 FAILED for one threat → cornered; FAILED, FAILED, new threat, FAILED → not; 50 DELAYED between failures change nothing; CANCELLED never counts; ESCAPED resets. D523: FAILED at t 0, 100, 250 → not (window). P9: FAILED at t 0, 300 and 600 with path-budget denials between → cornered; FAILED, FAILED, AVOID episode ends, FAILED → not.
- Unit, `FarPoint`: threat west of a closed area → F is the east extreme; o already in the far corner with the threat in the middle → done at once (not the opposite corner, past the threat); an open area or no group → no step; a new area version → one new pick; a far-point walk leaves FLEE_FAILS at 0 and never gives ESCAPED or FAILED.
- Unit, `HerdFleeHeading`: members shifted by (1,000,000, 0, −1,000,000) give the same H; two members with opposite velocities keep H; coincident members and source give no flight; zero fleeing members end the flight with no division (no NaN); a threat 180° ahead re-aims in one step; with the threat behind, a 180° wanted change takes 4 steps.
- GameTest: a raptor fights a T. rex in a dead-end corridor 3 blocks wide, and its D523 re-check retreats. The search counter shows at least 3 real flee searches. The raptor then has the T. rex as `ATTACK_TARGET` and stays in FIGHT over 3 more re-checks. The far fence is then removed. Two events are asserted apart: within 100 ticks a probe returns PATH_AVAILABLE and `CORNERED` clears; then the raptor walks the committed path, an ESCAPED result is recorded, and it is past the gap within 200 ticks.
- GameTest (tags): a probe is pending against the T. rex when the raptor's opponent becomes a second T. rex: the probe result is discarded and no navigation changes. A raptor whose former pack hunt is cleared while it defends against B keeps B as its target (with D3).
- GameTest: same corridor with `ai.path_budget_per_tick` 0. The denial counter is above 0, no FAILED is counted, and `CORNERED` is never set.
- GameTest (N11 + P9): two adult Gallimimus in a closed 9 × 9 pen (a D40 area) with a no-AI mob from its flee list at one side: the first walk ends within 2 blocks of the far side, with FLEE_FAILS 0 on arrival; only then do 3 FAILED follow, and it attacks the mob once it is inside r, never before the third failure, and its activity is FIGHT, not AVOID. The mob moved outside r: `ATTACK_TARGET` and `DEFENDING` clear on that tick and AVOID resumes. A fence removed: the probe gives PATH_AVAILABLE and it flees. The same mob with a ThreatBook row (D1 part J): attacked at the grown r.
- GameTest (P9, players): wild Gallimimus, `targeting.wild_target_players` true → attacks a player inside r; false → no target. Tamed Gallimimus and a non-owner player: `targeting.tamed_attack_other_players` true → attacks; false → no target; its owner → never. A young Gallimimus and an adult Triceratops in AVOID never get `ATTACK_TARGET`. A Triceratops file with `cornered_defence` true is rejected.
- GameTest (P8 scenes, switch on): 12 Gallimimus. Threat behind: after 60 ticks every SHARED member's heading is within 45° of H. Threat in front: H re-aims in one step. Blocked route (fence across H): the herd turns along it, and a member whose fallback path fails switches to OWN and still gains distance. Leader lost (killed mid-flight): H still updates. Source despawned: the flight ends by `until`. One area hit on 20 members from one source starts exactly 1 flight. An alarm posted on a tick when no member is in AVOID: the flight starts at the first AVOID entry, and members entering AVOID up to 40 ticks later join it (still 1 flight).
- GameTest: `herd_heading` false creates no flight object, and each member uses the individual flee.
- GameTest at 100 (test-only capacity override): 100 Gallimimus, alarm from one side. The test first requires a live shared flight (SHARED members > 0), steering evaluations > 0 and a rising mean distance from the source. Then it checks two separate counters: heading-pass member visits ≤ 100 per heading step (one fused pass), and steering evaluations ≤ 10 per herd per tick (their neighbour reads are counted apart and reported). In the blocked-route fixture at 100 it requires at least 1 fallback grant, and then ≤ 2 grants per tick.

**Cost.** One animal: O(1) per escape attempt; the far point is 8 compares and at most one path per episode, through the path budget (100 penned animals: at most 100 far-point paths, queued by `ai.path_budget_per_tick`, and no fill; the D40 pass adds 8 compares per filled cell, at most 48,000 when it runs); a cornered animal adds one probe search per 60 ticks through the path budget. Herd of 100 in shared flight: one fused pass over the members per 20-tick step (count, relative positions, velocities and the front test together: 100 visits, 5 per tick on average) and one source lookup per step. Steering stays at 10 evaluations per herd per tick (member loops inside each, linear in n, PFC section 4 fact 4), and fallback paths at 2 per herd per tick. One flight per incident, so an area hit costs one flight start, not one per struck member. Nothing compares every member with every other.

**Do not copy.**
- The per-think pressure decay (note 02 fault 5) would make "no way out" depend on player distance; here a game-time window is used.
- FAUNA counts any route failure of any drive (`F/core/FaunaMind.java:1216-1231`). Here only terminal escape results against one threat count.
- A count-divided weighted centre (note 02 fault 4) would move H with world position; here only velocities and relative vectors are used, with a translation test.
- A per-animal startled-share scan (`F/core/FaunaMind.java:388-403`) is n² in a herd of 100; here one heading per herd per 20 ticks.
- FAUNA's far cell adds the distance from the animal itself (`F/move/Pocket.java:147-165`), so an animal already in the far corner is sent to the opposite corner, past the threat. Here only the distance from the threat counts.
- The pocket flood fill and cage breaking (`F/move/PocketQueue.java:12-14`, `F/core/FaunaMind.java:1444-1465`) are not taken: failures only, and fence parity D536.

### D3. Holding a target: switch margin and lost-target search
Package: F2.4 (prey pick, food and water, predator reach tests), F2.5 part B (pack hunting), F2.6 (Lost sight and fleeing). Serves or changes: D520, D389, D62, D55 (served, unchanged; this design defines the D55 "target lost" event, Update 3); D16 (changed for lone hunters, P10); D57, D111, D385, D386 (unchanged: the margin does not touch herd destinations, claims, the queue or the nearest-live-spot choice of a remembered-spot trek); BL F2.5 "Target change" after a herd alarm (kept, exempt from the margin).
Decided (lead, 2026-12-08):
- P10: a lone hunter that loses sight first checks where its prey was heading (up to 40 ticks of movement), then searches the last seen spot. Changes D16 for lone hunters. Packs, and the T. rex pair (a group hunt, D54), keep D16 and D55 unchanged.

**In game.** A lone raptor that runs at one Gallimimus does not turn back and forth when a similar one crosses its path. It changes only for a clearly better prey, for example a hurt young one. A lone grazer that walks to one feeder does not swap to another one nearly as near. A lone raptor that loses a running pig behind a hedge first checks where the pig was heading, then the spot where it last saw it. A pack whose leader loses its prey searches the last seen spot. When the leader finds that spot empty, the whole pack gives up at once.

**Assumptions.** (1) The activity ladder stays. The margin acts inside an activity on one prey, and on one unclaimed destination that an animal picks for itself. (2) The prey score is the plan's (food value ÷ target threat × D520 factors), with no distance term added. Place choices use "nearest" today. Their score here is 1 ÷ (1 + distance in blocks), so all place scores are on one scale (JBP "Brain behaviours").

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| incumbent prey | the existing hunt target memory, tagged with its hunt episode id | server memory (existing) |
| hunt episode id | long, new per hunt start or real switch; the pack hunt record holds the pack's id | field on the hunt behaviour |
| last observed score | double, set at each sight event of the prey | field on the hunt behaviour |
| `TARGET_TRACK` | up to 2 samples (pos Vec3, game time long) from sight events | field on the hunt behaviour, not saved |
| `LOST_TARGET` | record (uuid, lastPos, lostAt long, phase SEARCH / PREDICT, P Vec3, predictExpiry long) | server memory, expiry = hunt end |
| empty-look start | long game time, or none | field on the hunt behaviour; reset as in Update 3 |
| all `ai.target.*` numbers | see Data and config keys | TOML, server |
Nothing is synced or saved. The Debug Stick line shows "lost: search" or "lost: predict".

**Update.**
```
// 0. Sight event. HUNT activity: the hunt behaviour tests LOS to its own target every track_interval_ticks
//    (phased by entity id). Visible: push (pos, now) into TARGET_TRACK and store the last observed score.
//    First failed test: the loss starts (Update 3). Progress for the D389 watchdog comes only from sight events.

// 1. Prey pick. F2.4 prey scan (first due phased by id).
candidates = shared visible list minus failed-target ring, in score order
reach-test them in that order, at most 6 tests per scan (existing cap); best = first that passes, or none
no hunt running and no lockout: target = best (none -> no hunt)
hunt running, incumbent invalid, by reason (existing rules, no election on that scan):
      reach retest failed or D389 watchdog -> hunt ends, target into the failed ring, 50-69 tick lockout
      dead, removed, unloaded, other dimension -> hunt ends, lockout
hunt running, incumbent valid, lone hunter or T. rex pair chaser:
      s = inc visible ? score(inc) : last observed score * lost_score_factor
      switch only if best != none and score(best) >= margin_prey * s
hunt running, pack leader: no margin switch. Its only change is the BL F2.5 one: once per hunt, after a
      herd alarm, to a baby or a stray within 8 blocks of the old target.
on a real switch: end the old episode (clear TARGET_TRACK, LOST_TARGET, the D4 style and waypoint,
      cancel an active ambush or approach); new episode id; new watchdog with the new gap and health;
      a pack leader pushes the new target once to eligible members (BL F2.5 rule)

// 2. Place pick. Only where one animal picks an unclaimed destination for itself, before any claim: a solo
//    animal's feeder, water or food-item choice from a search, or a herd member's on its D36 urgent detour.
//    Not a remembered-spot trek (it keeps the nearest live spot, D385, D386); not a herd journey destination;
//    not once it holds a feeding-spot claim or a queue place (D57, D111: claims free after 5 s or 10 s,
//    30 s turn limit, dominance order stay as they are).
keep the current destination while it still holds food or water (tested before each walk, BL F2.4)
      and score(best) < margin_place * score(current)

// 3. Loss of sight (packs and pairs: D16, D55; lone hunters: Update 4 first).
SEARCH: walk to lastPos and search there with the idle-pool look and sniff acts (no clip needed;
        a missing clip drops out of the pool).
empty look (SEARCH point lastPos, PREDICT point P): within 3 blocks of the point the sight test runs
        every tick. The timer starts on the first tick the hunter is within 3 blocks and has clear sight of it. It resets when that stops being
        true, on a phase change, on a new prey, and when the prey is seen. Search end (empty) = the timer
        reaches search_look_ticks (PREDICT: empty_look_ticks). Time spent walking there never counts.
lone hunter: the D389 watchdog ends the hunt (unchanged); an empty search end does nothing more.
pack, target lost (D55) = the first of: the target is dead, removed, unloaded or in another dimension;
        it enters the failed ring; or the leader's search ends empty.
        -> the manager ends the pack hunt and calls `InvalidateAttackTarget` once on each member whose
           target carries this pack hunt's episode id; the 50-69 tick lockout follows. A member that has
           left HUNT (AVOID, or FIGHT against another opponent) keeps its own target. A member that only
           loses sight itself ends nothing.

// 4. Predict (P10; lone hunters only, never a pack member, pack leader or pair), at loss:
if TARGET_TRACK has 2 samples with distinct times and |horizontal v| >= predict_min_speed and lead > 0:
     v = (p1 - p0) / (t1 - t0); P = p1 + v * predict_lead_ticks, clipped to predict_max_blocks from p1
     phase PREDICT, predictExpiry = now + predict_expiry_ticks; one path search to P (DELAYED waits)
else SEARCH
PREDICT ends -> SEARCH when: the path FAILED; the walk is stuck (BL stuck rule); now >= predictExpiry;
     or the empty-look timer at P (sight to P + half the prey's height) reaches empty_look_ticks.
     Prey seen in any phase -> hunt goes on.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| margin_prey | 2.0 | × score | One D520 factor alone (1.5) does not steal a running hunt | `F/drive/Election.java:14` (2.0, target choice). FAUNA's activity barrier is a different rule, max(h, min(1.3 h, 0.95)) (`F/arbiter/Arbiter.java:131-133`), and is not taken |
| margin_place | 2.0 | × score | A solo grazer changes destination only for one at about half the distance | Nublar's own, after `F/drive/Election.java:14` |
| lost_score_factor | 0.5 | × last observed score | A seen prey takes over from a hidden one more easily | Nublar's own |
| search_look_ticks | 40 | ticks | How long the searcher looks at an empty spot before a pack gives up | Nublar's own |
| track_interval_ticks | 10 | ticks | Sight-event spacing; velocity samples | Nublar's own |
| predict_lead_ticks | 40 | ticks, fixed at loss | how far ahead the hunter guesses | Nublar's own. FAUNA extrapolates by the time elapsed since the last fix, capped at 40 ticks (`F/know/DriftEstimator.java:12-31`) |
| predict_max_blocks | 16 | blocks | cap on the guess | Nublar's own (FAUNA caps at its sight radius, `F/know/DriftEstimator.java:24`) |
| predict_min_speed | 0.05 | blocks/tick | slower prey get the plain search | Nublar's own, same value as `F/know/KnowTuning.java:66` |
| predict_expiry_ticks | 100 | ticks | a stalled prediction cannot outlast this | Nublar's own |
| empty_look_ticks | 20 | ticks | an empty look this long ends the prediction | Nublar's own. FAUNA needs the estimate within 3 blocks and visible for round(150 × bravery) ticks, from 80 ticks unseen (`F/know/Knowledge.java:1067-1085`, `F/behavior/Hunt.java:95-105`) |
| watchdog, failed ring, lockout | 200, 600, 50-69 | ticks | unchanged | BL F2.4 Predator reach tests (D389) |

**Data and config keys.** TOML server, section `ai.target`. No species JSON key.
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `ai.target.margin_prey`, `.margin_place` | double | 1.0..10.0 | 2.0, 2.0 | clamp, finite; 1.0 turns the margin off |
| `ai.target.lost_score_factor` | double | 0.0..1.0 | 0.5 | clamp |
| `ai.target.search_look_ticks` | int | 10..200 | 40 | clamp |
| `ai.target.track_interval_ticks` | int | 2..40 | 10 | clamp |
| `ai.target.predict_lead_ticks` | int | 0..100 | 40 | clamp; 0 skips the predict phase |
| `ai.target.predict_max_blocks` | double | 0..32 | 16.0 | clamp |
| `ai.target.predict_min_speed` | double | 0.0..1.0 | 0.05 | clamp |
| `ai.target.predict_expiry_ticks` | int | 20..400 | 100 | clamp |
| `ai.target.empty_look_ticks` | int | 1..200 | 20 | clamp |

**Tests.**
- Unit, margin rule with an injected scorer: incumbent 1.0, challenger 1.99 keeps; 2.00 switches; a pack leader never switches by margin, even at 3.0; no hunt and no lockout takes best, and no candidate gives no hunt; a hidden incumbent compares with its last observed score × 0.5, and a later health change of the hidden prey does not change that value.
- Unit, predict maths: one sample or equal times give SEARCH; lead 0 gives SEARCH with no path request; P is clipped to 16 blocks.
- GameTest, prey margin with the real scorer and health-driven threat: a hungry T. rex hunts adult Gallimimus A. The test records the scorer's values for A and for each challenger, and asserts that the T. rex switches exactly when the challenger's score is at least 2 × A's.
- GameTest: on a switch, the old target's lost state and D4 waypoint are cleared, and the watchdog's best gap equals the new gap.
- GameTest (B11): a lone raptor's reach retest of prey A fails on the same tick that reachable prey B is in sight. The hunt ends, A is in the failed ring, the lockout runs, and B is not targeted before the lockout ends.
- Unit, empty-look timer: a 60-tick walk to the spot gives 0 counted ticks on arrival; 39 qualifying ticks do not end the search and 40 do; a block placed between hunter and spot at tick 20 resets the count to 0.
- GameTest (R01): a pack member that left the hunt to defend against B keeps B as its target when the pack hunt of A ends; the other members are cleared.
- GameTest: with `ai.target.margin_prey` 3.0, the T. rex keeps A where the 2.0 run switched (the config value is read).
- GameTest: a pack leader changes target once after a herd alarm. A later prey with 3 × the score does not change it.
- GameTest (D55): a pig breaks sight with a raptor pack leader and stops out of sight 20 blocks away. The leader walks to the last seen spot, the search ends empty, and within 1 tick every member has no target and the lockout starts. A member that alone loses sight of the prey does not end the hunt.
- GameTest (D16 kept for packs): a pig runs behind a wall from a raptor pack. The leader's path target is never beyond the last seen spot; no member enters PREDICT.
- GameTest (P10): a pig runs behind a wall at 0.2 blocks/tick from a lone raptor. The raptor's first path target is within 1 block of P. It reaches P, the empty look ends PREDICT, and it walks to the last seen spot. A wall that blocks the path to P sends it to SEARCH within 100 ticks.
- GameTest, place margin: a solo Gallimimus walks to a feeder 12 blocks away. A second feeder 10 blocks away does not change its target; a third at 3 blocks does. A herd member holding a queue place never changes feeder. A solo Gallimimus trekking to remembered water spots at 12 and 10 blocks goes to the 10-block spot (nearest live spot, no margin).
- GameTest at 100: 100 Gallimimus in one herd and 5 hungry raptors. Per scan: incumbent scores ≤ 1 per hunter, reach tests ≤ 6 per hunter, and herd members run no place margin.

**Cost.** One hunter: one LOS test per 10 ticks (it replaces the hunt's own sight check), one per tick only while it looks at an empty spot (at most search_look_ticks + the time to reach clear sight), +1 incumbent score per scan, and, for a lone hunter, at most one extra path per loss. A solo grazer: +1 score per search. Pack of 100: only the leader picks, and the loss event clears members once. A herd of 100 grazers adds nothing (herd destinations and claims are unchanged). No work grows with herd size squared.

**Do not copy.**
- The FAUNA search counts per-think ticks of mind age (note 02 fault 5). Here sight events, phases and expiries use game time, so a far hunter searches as long as a near one.
- FAUNA's `switchBias` species value is never read (note 02 fault 1). Here the margin is a read config value with a test that proves it.
- FAUNA keeps an unreachable prey as a candidate at × 0.25 (`F/drive/PreyDrive.java:95`). Here the failed ring removes it, as the plan says.

### D4. Hunt approach chosen per individual
Package: F2.5 part B (Stalking and ambush, Pack hunting), with two gene values added to the F2.0 `BehaviourGenes` reader. Serves or changes: D54, D521, D522, D525, D112 (served); D431 (unchanged: the slot-against-ring comparison stays, and the leader's approach works with either formation); D53, D59, D60 and the 60-tick pack deadline (changed for edited animals, P7).
Decided (lead, 2026-12-08):
- P7 approach: the genes move the stalk-to-sprint distance (6 to 14 blocks, was 8 in D53, D59), let a very aggressive edited hunter run at once (RUSH), and let a careful one come from behind a prey that faces it (STALK_REAR).
- P7 timing: the genes bias the single F2.5 ambush draw inside 600 to 1,200 ticks (D60) and move the pack leader's attack deadline to 30 to 120 ticks (was 60).
- P7: an unedited animal behaves as decided. So the gene inputs read edits and inheritance only, not hatch clone variation (Gene inputs); at zero shift every number is the plan's (8 blocks, 600 to 1,200 ticks, 60 ticks).
- P26 intelligence: the midpoint of the species range moved by the gene, no roll at hatch. One rating reader serves every D112 user (here, D5 and D10): I = clamp(m × (1 + g_i) × (1.15 if the individual carries hyper intelligence, else 1), 0, 10), m = (`intelligence_rating_min` + `_max`) / 2 (FS F2.0 "Hyper intelligence adds 15 %"). No clone variation and no roll enter I. The style input is the saved gene shift, x_i = clamp(g_i + h, −1, 1) (Gene inputs).
- Clone variation is ± 5 % (`editing.variation_percent` = 5). Rechecked: no unedited animal leaves STALK. The design leaves variation out of x (P7). Even if ± 5 % reached x, the closest case is the rear situation with x_a +0.05 and x_i −0.05: RUSH 0.978 against STALK 0.985. RUSH first wins from the rear at x_a ≥ 0.066 (x_i 0), STALK_REAR from the front at x_i ≥ 0.087 (x_a 0), so the nearest boundary is 6.6 %.

**In game.** Two raptors with different DNA edits hunt differently. One with hoglin DNA breaks into a run from about 11 blocks, or at once when its prey turns away. One with wolf DNA, whose prey faces it, walks in a wide arc at half speed to come from behind, then pounces from about 6.5 blocks. A hurt hunter rushes less. When any prey of the group notices a stalker, every stalk ends at once (D521).

**Assumptions.** (1) Only the T. rex, the Velociraptor and the Dilophosaurus hunt (D390; FS F2.0 profile: the Gallimimus has "Hunting style: None"). (2) The gene inputs are the saved gene fractions, not the 0-10 ratings: a rating capped at 10 lets a raptor (midpoint 7 × 1.15 = 8.05 with hyper intelligence) rise at most 0.24, and the shipped `carried_over.aggression_level` is 80 for every species. (3) Styles are movements, not clips. Each plays through the ordinary `MovementGait` selector. A missing clip changes only what the player sees.

**Gene inputs.** `BehaviourGenes` exposes x_a = clamp(g_a, −1, 1) and x_i = clamp(g_i + h, −1, 1). g is the gene's saved effective fraction after the donor-share rule (G14), from edits and heredity (D428). Hatch clone variation (± 5 %) is left out, and intelligence has no hatch roll (lead), so an unedited lab clone has x = 0 exactly (P7). h = 0.15 when this individual carries the hyper intelligence special gene and its species does not carry it from hatch (`default_special_gene`, BL M0.B00), else 0. So the Velociraptor's innate gene gives no shift, an animal without the gene gives none, and a Dilophosaurus given the gene by edit gets 0.15, the same 15 % the rating reader adds. h is added before the clamp, so x_i never exceeds 1. Clone variation (± 5 %) is a separate draw saved at hatch on the effective stats (BL F1.5 "Per-clone variation rolls at hatch"); it is never written back into g. Hoglin DNA at full effect gives x_a 0.87, wolf DNA x_i 0.75 and chicken DNA x_i −0.5 (FS F2.0 donor table).

**Styles per Beta species (Art status).** STALK = walk at 0.5 to the spring distance d_s, then run. STALK_REAR = the same, via a waypoint behind the prey. RUSH = run now.
| Species | Walk at 0.5 | Run | End of approach | Ambush (D60) |
| --- | --- | --- | --- | --- |
| Tyrannosaurus | `move.walk` Done; its `stalk` clip awaits export (Art: Needs export) and is used only once the export is verified for the model | `run` Done | run into `attack_reach`, then the FIGHT attack | no |
| Velociraptor | `move.walk` Done (D59) | `run` Done | `pounce` Done on the Nublar model, at min(8, d_s); a model with no baked `pounce` runs into `attack_reach` and bites | yes; waits with the idle "stand" act (no clip; Idle 1 is a placeholder) |
| Dilophosaurus | `move.walk` Done | `run` Done | run into `attack_reach`, then bite or `spit` in FIGHT | yes, as raptor |

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `HUNT_STYLE` | enum STALK / STALK_REAR / RUSH | server memory, expiry = hunt end |
| d_s, pounceAt | double, blocks | fields on the hunt behaviour, set at hunt start |
| rear waypoint, prey yaw at pick, STALK_REAR refused | Vec3, float degrees, boolean | fields on the hunt behaviour, cleared by a D3 target change |
| ambush deadline | long game time | the F2.5 ambush behaviour (sole owner) |
| pack call time callAt | long game time | the F2.5 pack hunt record |
| `behaviour.hunt_styles` | list of style names | species JSON |
Nothing is saved or synced. The pose state plays the clips. The Debug Stick line shows the style.

**Update.**
```
// 1. Hunt start. HUNT activity, stalk behaviour start: lone hunter, T. rex pair chaser, pack leader.
//    Members take their slots (or the D431 ring if it wins) and never pick. The pair circler keeps 180°.
d_s = spring_blocks * clamp(1 + 0.5 * x_a - 0.25 * x_i, 0.75, 1.75); pounceAt = min(8, d_s)

// 2. Style choice. At start, and on each 20-tick hunt step (phased by id) when legality changes
//    (d_s or 2 * d_s crossed, stamina falls below or returns to 1/3, health crosses 50 %, the prey turned
//    > 35°, the waypoint reached or refused). Output: the legal style with the highest value in the table
//    below; the current style counts × 1.08; with none legal, STALK.
// 3. Interrupt (D521, event): the target or its group notices the hunter -> every stalk of every hunter
//    on that target (all pack members) ends on that tick. What follows is decided apart: a fleeing target
//    is chased with the gait rule below; a target that stands gets the F2.6 stand-or-retreat test.
// 4. Ends: STALK and STALK_REAR walk at 0.5 to d_s, then run. RUSH runs at once. The raptor pounces at
//    pounceAt; the others run into attack_reach. Then the FIGHT attack (a hunt of a mob has no display).
//    Gait (D525): stamina >= 1/3 may run; below 1/3 the hunter walks (no hunting run); at 0 the chase ends.
// 5. STALK_REAR waypoint W = prey.pos + dir(prey yaw + 180° ± rear_offset, the hunter's side)
//    * (d_s + rear_extra_blocks); one path, charged to ai.path_budget_per_tick; no path -> refused.
// 6. Ambush (D60 trigger and cover unchanged). The F2.5 ambush behaviour alone draws r once from the
//    animal's random and sets deadline = start + 600 + round(600 * u), u = clamp(r + 0.5 * (x_i - x_a), 0, 1).
//    Always inside 600-1,200 ticks; at zero shift u = r. (D5 row 8 must
//    not set a second wait.)
// 7. Pack leader at hunt start: callAt = start + round(60 * clamp(1 + 0.5 * (x_i - x_a), 0.5, 2.0)).
//    All attack when every member holds its place (slot or ring), or at callAt.
```

**Style table.** value = clamp(base + wa × x_a + wi × x_i, 0.6, 1.4) × situation factor. Situation from the prey's body yaw (a player's look yaw): front = the hunter is within 60° of the prey's facing, rear = more than 120° from it, side = between.
| Style | base | wa | wi | front | side | rear | legal only if |
| --- | --- | --- | --- | --- | --- | --- | --- |
| STALK | 1.0 | −0.3 | 0 | 1.0 | 1.0 | 1.0 | always (every hunter) |
| STALK_REAR | 0.8 | −0.6 | +0.8 | 1.15 | 1.0 | not legal | in `hunt_styles`, not refused this hunt |
| RUSH | 0.8 | +0.8 | −0.2 | 0.85 | 1.0 | 1.15 | in `hunt_styles`; distance ≤ 2 × d_s; stamina ≥ 1/3. Also × min(1, 0.5 + health fraction) |
Worked examples (raptor). Zero shift: STALK in every situation (front 1.0 against 0.92 and 0.68). Wolf DNA: STALK_REAR at the front (1.61) and side (1.4), STALK at the rear. Hoglin DNA: RUSH in all three (front 1.19 against STALK 0.74), and still at 25 % health (0.89). Chicken DNA: STALK at the front and side, RUSH at the rear (1.04). Axolotl DNA (x_a 0.15): STALK at the front (0.96 against 0.82) and side, RUSH from the rear (1.06). Polar bear DNA (x_a 0.45): RUSH at the front (0.99 against STALK 0.87) and side (1.16).

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| spring_blocks | 8 | blocks | Stalk-to-run distance at zero shift | plan (D53, D59) |
| spring weights; clamp | 0.5 (x_a), 0.25 (x_i); 0.75..1.75 | × | Aggressive hunters run sooner, clever ones later | Nublar's own. FAUNA widens its spring margin from 2 to 4 blocks with aggression (`F/maneuver/ManeuverTuning.java:66-67`) |
| value clamp | 0.6..1.4 | × | No gene zeroes or more than doubles a style | `F/maneuver/MoveStyles.java:171` |
| style bases, weights, situation factors | table above | × | Which approach an edited hunter takes | Nublar's own |
| current-style bonus | 1.08 | × | No flip between near-equal styles | `F/maneuver/MoveStyles.java:140` |
| re-aim turn | 35 | degrees | A prey turn that re-picks | `F/maneuver/ManeuverTuning.java:28` |
| front / rear cone | 60 / 120 | degrees | What counts as "the prey faces the hunter" | Nublar's own |
| rear_offset, rear_extra, waypoint reached | 45°, 2 blocks, within 2 blocks | degrees, blocks | Where and when the arc ends behind the prey | Nublar's own |
| rush range | 2 × d_s | blocks | No run from farther than 16 blocks at zero shift | Nublar's own |
| ambush and call gene weights; call clamp | 0.5, 0.5; 0.5..2.0 | × | Patient and clever hunters wait longer, aggressive ones shorter | Nublar's own |
| stalk speed | 0.5 | speed setting | unchanged | plan (D59) |

**Data and config keys.**
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| species `behaviour.hunt_styles` | list of `stalk`, `stalk_rear`, `rush`, `ambush`, `pounce` | — | T. rex `[stalk, stalk_rear, rush]`; Velociraptor all five; Dilophosaurus all but `pounce`; others absent | The list must be a subset of a Java capability set per entity type (Beta: T. rex `stalk, stalk_rear, rush`; Velociraptor all five; Dilophosaurus all but `pounce`; Gallimimus, Triceratops, Brachiosaurus none, D390 and FS F2.0 profile). A hunter's list must contain `stalk`. An unknown name, a name outside the set, a hunter's list without `stalk`, or any list on a non-hunter fails the file and the built-in file is used (D436). At run time the pounce also needs `pounce` in the active model's bake table; ambush start checks `ambush` |
| `ai.hunt.spring_blocks` | double | 2..32 | 8.0 | clamp |
| `ai.hunt.spring_weight_aggression`, `.spring_weight_intelligence` | double | 0..2 | 0.5, 0.25 | clamp |
| `ai.hunt.spring_min_factor`, `.spring_max_factor` | double | 0.25..4 | 0.75, 1.75 | clamp; min > max resets both, one log line |
| `ai.hunt.style.<stalk,stalk_rear,rush>.<base,aggression,intelligence>` | double | −2..2 | table above | clamp |
| `ai.hunt.situation.<front,rear>.<stalk,stalk_rear,rush>` | double | 0..3 | table above | clamp |
| `ai.hunt.style_hold_bonus`, `.reaim_degrees`, `.front_cone_degrees`, `.rear_cone_degrees` | double | 1..2, 0..180 | 1.08, 35, 60, 120 | clamp; front ≤ rear |
| `ai.hunt.rear_offset_degrees`, `.rear_extra_blocks`, `.rush_max_factor` | double | 0..90, 0..16, 1..4 | 45, 2, 2.0 | clamp |
| `ai.hunt.ambush_gene_weight`, `.call_gene_weight` | double | 0..2 | 0.5, 0.5 | clamp |

**Tests.**
- Unit, style choice at the variation edge: rear situation, x_a +0.05 and x_i −0.05 gives STALK; x_a 0.065 gives STALK and 0.067 gives RUSH; front, x_i 0.086 gives STALK and 0.088 gives STALK_REAR.
- Unit, style choice: the six worked raptors give the listed winners. With RUSH and STALK_REAR illegal the result is STALK. A style missing from `hunt_styles` never wins.
- Unit, `BehaviourGenes` and the rating reader: hoglin DNA at full effect gives x_a 0.87; the same raptor's rating capped at 10 does not change x_a. Innate: an unedited Velociraptor gives I = 8.05 and x_i = 0. Absent: an unedited Dilophosaurus gives I = 3 and x_i = 0. Acquired: a Dilophosaurus given hyper intelligence by edit gives I = 3.45 and x_i = 0.15; with an intelligence edit already at x_i 1 it stays at 1. An unedited clone with variation draws −5 % and +5 % gives x_a = x_i = 0 and the same I. After save and load, g, the saved variation draw, I and x are unchanged.
- Unit, ambush deadline with injected r = 0, 0.5, 1: unedited 600, 900, 1,200 ticks; chicken-DNA Dilophosaurus 600, 750, 1,050; hoglin-DNA raptor 600, 639, 939.
- Unit, species file: an empty hunter list, a rush-only list, `pounce` on a Dilophosaurus file and any list on a Gallimimus file are rejected, and the built-in file loads. A Velociraptor file with all five loads.
- GameTest (P7, unedited, normal entry: hatched from a lab egg at the shipping `editing.variation_percent` 5, with fixed draws −5 % and +5 %): every hunter walks at 0.5 to 8 blocks; a raptor pounces at 8; an ambush with injected r = 0, 0.5, 1 ends at 600, 900, 1,200 ticks; a pack attacks at the latest 60 ticks after start.
- GameTest: a hoglin-DNA raptor with a sheep facing away 14 blocks off runs at once; 30 blocks off it walks first and runs inside 23 blocks.
- GameTest: a wolf-DNA raptor with a sheep facing it 20 blocks off passes within 2 blocks of a point behind the sheep, then pounces within 6.5 blocks. With a wall behind the sheep it walks straight.
- GameTest (D525): a hoglin-DNA raptor at d_s with stamina 0.34 runs, at exactly 1/3 runs, at 0.32 walks, and at 0 its chase ends. A hunter that crosses d_s during a 20-tick step changes style at that step.
- GameTest (D521): a Gallimimus herd notices a stalking pack: within 1 tick no member is in a stalk (asserted on the stalk state). Then, separately: members with stamina ≥ 1/3 run and one below walks. A Triceratops target that stands instead gets the stand-or-retreat test, and the stalk still ends on the same tick.
- GameTest (D431): with each formation, a hoglin-DNA leader's pack attacks at the latest 34 ticks (round(60 × 0.565)) after start.
- GameTest: a raptor model with no baked `pounce` runs into `attack_reach` and bites; a T. rex with no exported `stalk` clip still stalks at 0.5 with its walk clip.
- GameTest at 100: a pack of 100 Velociraptors (test-only capacity override) hunts one prey: style choices ≤ 1 per 20 ticks (the leader), rear paths 0 for members, and path searches per tick ≤ `ai.path_budget_per_tick`.

**Cost.** One hunter: one choice over at most 3 styles at start and on a legality change (checked on the 20-tick step), and at most one waypoint path per choice through the path budget. Ambush and call time: one formula each per hunt. A pack of 100: one choice and one call time; members add nothing. 100 lone hunters: five choices per tick on average when their ids are uniformly phased over the 20-tick step. If all 100 ids share one phase, up to 100 choices (a few multiplications each) fall on one tick in 20. Their waypoint paths still pass `ai.path_budget_per_tick` and queue for later ticks.

**Do not copy.**
- FAUNA falls back to CLOSE even where CLOSE is excluded (note 02 fault 6). Here the fallback is STALK, which the file check requires of every hunter.
- FAUNA picks each rear angle with no reserved place (`F/maneuver/pattern/FlankManeuver.java`). Here pack members keep the F2.5 places, and only a lone hunter or the pair chaser goes behind.
- FAUNA's cover, freeze and hold need concealment or still poses (`F/maneuver/pattern/CoverManeuver.java:42, 71`, `F/maneuver/pattern/StillManeuver.java:26-37`). Here they are not taken: no clip exists (D53).

### D5. Gene-scaled values: Java effect, data numbers
Package: F2.0 (`BehaviourGenes`, the effect registry, Debug Stick page); called from F1.5 `GenomeEffects.apply`; readers in F2.4 and F2.6. Serves or changes: D30 (kept: the gene and curve of each effect stay in Java), D13 and D112 (retreat ratio, below), D173, D523, D60 (not touched: F2.5 and D4 own the ambush draw).
Decided (lead, 2026-12-08):
- P21: Stress Tolerance moves the retreat ratio, 1.5 to 2.5 around 2, and the drowsy chance, 1/40 to 1/24 per second around 1/30. Extends D13/D112's retreat ratio and D173's gene directions. D523's 20-tick recheck uses the new ratio. Its low-health override and three fight-on exceptions stay in force. F2.4's drowsy roll (BL:4712) uses the same Stress Tolerance gene.
- P24, approved as config start values: aggression scales the F2.6 warning cooldown draw (× 0.67 at +100 %, × 1.33 at −100 %) and the notice (sight) range (+15 % at +100 %, −15 % at −100 %); Stress Tolerance moves the species stress threshold (+15 points at +100 %, −15 at −100 %). Fills the sizes of the BL F2.0 gene rows and D173.
- N29: the Agility gene scales turn rate inside a species range (effect 6; the gene, its Sequencer control and its readers are in design D16 rule 3).
- Clone variation is ± 5 % (`editing.variation_percent` = 5, left open by BL F1.5). It is a saved hatch draw that multiplies the effective stats and is never written back into the gene value; it does not touch the gene percentage that these effects read, so unedited clones get identical values for all six effects; only edits and heredity (D428) spread them.
- P26: an individual's intelligence comes from D4's one rating reader: I = clamp(m × (1 + g_i) × (1.15 if it carries hyper intelligence, else 1), 0, 10), m = (`intelligence_rating_min` + `_max`) / 2; no roll at hatch, no clone variation. D5 reads no intelligence; every D112 intelligence effect reads I from that reader.

**In game.** Two clones of one species differ by their genes: a raptor edited to more aggression warns again sooner and sees players from farther; a calm-bred Triceratops stays calm longer, settles to sleep sooner and stands its ground longer before it retreats. An unedited animal behaves exactly as the plan says. Young inherit the effects with their genes. A server owner changes only the spread number of each effect.

**Rules.**
- D30: in Beta each effect's gene, combine rule and curve (linear in u) are fixed in a Java registry. Data holds only one number per effect, its spread. No data key can name a gene or a curve. Pack-defined bindings stay on the post-Beta D30 backlog row (BL "Gene editing by data pack").
- Personality stays genetic. The input is the saved gene percentage, read through `BehaviourGenes` (never the clipped `carried_over.aggression_level`, 80 for every species). Clone variation and hyper intelligence do not enter it. No second random roll; the engine's per-UUID trait roll is not heritable (note 07 §3.1) and is not taken.
- u = clamp(gene % ÷ 100, −1, 1); an unedited animal has u = 0. Combine rule per effect, in Java: MULTIPLY (base × (1 + spread × u)) or ADD (base + spread × u). The base is always the owner's value, so u = 0 returns it exactly.
- D112 intelligence effects are not converted (already `genes.intelligence.*` in BL F2.0 config); they take I from D4's rating reader (P26). D528 bluff stays in F2.6. The ambush wait stays the F2.5 draw, biased by D4 (P7).

| # | Effect | Gene | Rule | Base (owner) | Spread key | Start value | Reader |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | warning cooldown | aggression | MULTIPLY, sign − | the F2.6 draw, 200 to 400 ticks (BL:5510) | `genes.aggression.warning_cooldown_spread` | 1/3 (set as 1.0 / 3.0) | F2.6 FIGHT warning; D102 halves on top |
| 2 | sight range | aggression | MULTIPLY | R, the sight range that the D10 sight score divides by (`score = 1 − d / R − …`, P22) | `genes.aggression.notice_range_spread` | 0.15 | CORE `DetectionService`, read once per animal from `tuning()`; D102 × 1.5 on top; hearing ranges (P14) are not scaled |
| 3 | stress threshold | stress_tolerance | ADD, rounded half up | `behaviour.stress_threshold` of the loaded species | `genes.stress_tolerance.threshold_spread` | 15 points | F2.4 stress meter; D44 −20 after it |
| 4 | drowsy chance | stress_tolerance | MULTIPLY | 1/30 per second (BL:4712) | `genes.stress_tolerance.drowsy_spread` | 0.25 | F2.4 REST drowsy roll |
| 5 | retreat ratio | stress_tolerance | ADD | `genes.retreat_threat_ratio` (BL:3467, 2) | `genes.stress_tolerance.retreat_ratio_spread` | 0.5 | F2.6 FIGHT stand-or-retreat and the D523 re-weigh |
| 6 | turn rate (N29, design D16 rule 3) | agility | MULTIPLY | species `movement.turn_rate_deg_per_tick` (D16) | `genes.agility.turn_rate_spread` | 0.3 | F2.1 `ContextSteering` turn cost, `TurnEasing.yawStep` and the body catch-up (D16); `GeneTuning` caches the factor, not the angle |

- Effect 2 and the sight sensor: the BL F2.6 sensor lists players "in follow range" (BL:5490). It lists them inside the largest R this animal can have (follow range × (1 + spread) × 1.5 for D102 × any other D10 range factor above 1, at most 128 blocks), then tests each player against the animal's own R. Without this a raised R finds no one beyond the base follow range.
- The config generation is a public read on `NublarConfig`: D14 compares it to recompute knockback resistance after a TOML-only change.
- One config contract: `genes.retreat_threat_ratio` stays the base and always applies; the spread key only adds to it, so no key replaces another. No saved TOML needs a conversion: CF has no `genes.*` key.

**State.**

| Field | Type and range | Lives where |
| --- | --- | --- |
| Effect registry entry (key, gene, rule) | immutable, Java | code (D30) |
| Spread per effect | double | server TOML |
| `GeneTuning` (the factor or offset per effect, and the config generation it was built from) | immutable record | on the animal, server memory; not saved, not synced |

**Update.**
```
// Event: GenomeEffects.apply (F1.5): spawn, load, genome change, growth step.
animal.tuning = GeneTuning.build(registry, configSnapshot, BehaviourGenes.of(genomeEffects))
// Event: server TOML reload -> NublarConfig installs a new snapshot and generation++ in one assignment.
tuning(): if tuning.generation != config.generation: tuning = GeneTuning.build(...)   // records the new generation
          return tuning
// Readers apply the factor or offset to their own base: cooldown = draw(200..400) * tuning.warningFactor()
```
- TOML has no failure path: a number out of range clamps, a wrong type takes its default (CF "Wrong values").
- Debug Stick (operator or creative): a sneak-use cycles one effect per use in the action bar, for example `stress threshold 52 · Stress Tolerance +12 % (u 0.12) · base 50 + 15 u`. Holder only, through the existing exact-number path; no chat (BH.1).

**Formulas and start values.** All spreads are Nublar's own start values, tuned in playtest. Ranges at u = ±1: warning × 1.33 to × 0.67; sight × 0.85 to × 1.15; threshold −15 to +15 points; drowsy 1/40 to 1/24 per second; retreat ratio 1.5 to 2.5.

**Data and config keys** (server TOML; each gets one CF row, `NublarConfigTest`).

| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `genes.aggression.warning_cooldown_spread` | double | 0..0.9 | 1.0 / 3.0 | clamps |
| `genes.aggression.notice_range_spread` | double | 0..0.9 | 0.15 | clamps |
| `genes.stress_tolerance.threshold_spread` | int | 0..50 | 15 | clamps |
| `genes.stress_tolerance.drowsy_spread` | double | 0..0.9 | 0.25 | clamps |
| `genes.stress_tolerance.retreat_ratio_spread` | double | 0..1 | 0.5 | clamps |

No species JSON key (YAGNI, JB "Design limits").

**Tests.**
- Unit: the config spec has no key that names a gene or a curve (registry and spec compared).
- Unit: at gene 0 every effect returns its owner value exactly: drowsy 1.0 / 30.0, retreat from `genes.retreat_threat_ratio`, sight × 1, the species threshold, the unscaled cooldown draw.
- Unit: Stress Tolerance +12 % on base 50 gives 51.8 → 52; a pack species with base 60 at gene 0 gives 60; gene +150 % clamps to u 1 (65); drowsy at +100 % is 1/24 and at −100 % 1/40; `genes.retreat_threat_ratio = 3` at +100 % gives 3.5; sight at aggression −100 % is × 0.85.
- Unit: with every spread set to 0, gene ±100 % gives the owner values (the effect can be switched off by config).
- Unit: a config reload changes the generation; the next `tuning()` rebuilds once; a second read does not.
- GameTest: a player at 1.1 × the base follow range in open daylight: a raptor with aggression +100 % can notice them (score > 0, listed by the sensor); an unedited raptor does not list them.
- GameTest: a raptor with aggression +50 % and a fixed cooldown draw of 300 ticks warns again after 250 ticks; an unedited raptor with the same draw after 300.
- GameTest: a Triceratops with Stress Tolerance +100 % stands against an attacker at 2.3 × its threat; an unedited one retreats.
- GameTest: young of parents at Stress Tolerance +30 % and −30 % read their own gene; save and load give the same values.
- GameTest, 100 Gallimimus, 50 unedited and 50 at aggression +100 %: each rebuilds once at spawn. Set `genes.aggression.notice_range_spread` 0.15 → 0.30, reload, force one read each: exactly one rebuild per animal; edited animals' sight factor goes from × 1.15 to × 1.30, unedited ones stay × 1.

**Cost.** Per tick: one int compare per read. Per rebuild: 6 effects × (1 gene read + 1 multiply-add). 100 animals: 600 per reload, spread over first reads. Memory: about 50 bytes per animal.

**Do not copy.**
- A data key binds any trait or stat to any value (`MindSheet.java:204-223`): in Nublar that would break D30.
- Personality rolled from the UUID (note 07 §3.1): young would not inherit it.

### D6. Readable reasons: the player can see why an animal did what it did
Package: F2.0 (dinosaur hover-box provider), F2.4 (food classes), F3.3 (feeder gauge), F2.6 (feeding, warning, trust), F2.1 (Debug Stick). Serves: D18, D430, D495, D497 (unchanged), D15, D162; reads D1 and D12. Decided (lead, 2026-12-08):
- P13: the hover box shows one reason line in plain words with no numbers, beside the D430 breeding line (both lines when both apply). Changes D149 (icons only).
- P6: a favourite food gives 1.5 × the hand-feed trust (15), a treat 2 × (20), by hand only; an optional refused food, set by no Beta species, is skipped in feeders and from the hand until hunger is urgent. Changes D286's flat +10 and D195 (the feeder gauge keeps food identity, part H). The foods are in the table below.
- P5 (D7): an active wound ranks the hurt icon as if health were 50 %; it takes no text line and the ordinary worst-need ranking stays.
- P18 (D12): a downed animal shows "Collapsed" first; its owner may feed it for hunger only.
- N24 (D1): the player who hit it reads why its care earns no trust for 100 ticks (TRUST_STALLED, cause HIT).
- N7 (D11): the owner of an animal on "roam free" reads that order (ROAMING).

**In game.** Raw beef is a T. rex's favourite and cooked beef its treat: each builds trust faster than mutton. A full T. rex offered beef shakes its head, the beef stays in the hand, and the box says "Won't eat: not hungry". A Gallimimus that saw a player hit its herd mate shows that player "Afraid of you: saw you hurt its herd". A tame Triceratops on "stay" walks off to drink: "Stay order kept: back after it drinks". A tester with the Debug Stick reads "You: last attempt 6 s ago · 22.0 b · sound · 25 % · missed". Exact values stay on the Debug Stick (D149, D18).

**Assumptions.** (1) A hand-feed inside the animal-wide 2,400-tick cooldown, or above hunger 0.75, is refused with the item kept (FS F2.6: feeding "works" only then; D286: no trust). (2) An item in no dinosaur diet gives no reaction (vanilla pass). (3) Order-pause lines show to every player.

**Food classes (lead, 2026-12-08).** Items from each species' diet file (`data/projectnublar/diet/<species>.json`).
| Species | Favourite (× 1.5, +15) | Treat (× 2, +20) | Refused |
| --- | --- | --- | --- |
| Tyrannosaurus | `minecraft:beef` | `minecraft:cooked_beef` | none |
| Velociraptor | `minecraft:chicken` | `minecraft:cooked_chicken` | none |
| Dilophosaurus | `minecraft:porkchop` | `minecraft:cooked_porkchop` | none |
| Triceratops, Brachiosaurus, Gallimimus | none | none | none |
Carnivores: the favourite is the species' own meat raw, the treat the same meat cooked; mutton and every other diet meat is plain food (+10). Herbivores get no picks until their real plant diets (the planned F2.4 diet tags) exist; the picks are proposed then. So no Beta species has a refused food today: the refused-food step and its key stay (the lead approved the mechanism) and no species file uses them yet. Rule for when one does: the animal skips its refused food in feeders and from the hand, except when its hunger band is URGENT or HARMFUL (`needs.band.hunger.urgent`, 0.25), when it eats it as plain food. The Gallimimus diet file has no meat, though FS F2.0 makes it an omnivore (dropped meat, eggs); F2.4 owns that gap.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `orderPause` | byte: NONE, STAY_EATING, STAY_DRINKING, FOLLOW_ASLEEP, FOLLOW_FLEEING | synced entity data, on change |
| `feedOutcome` per player | UUID → (reason byte, expiry), ≤ 8; a ninth evicts the oldest | server memory with expiry; not saved |
| `trustStall` per player | UUID → (STALLED_STRESS, game time), written by D1 `awardTrust`; current 1,200 ticks | server, not saved; same bound and eviction |
| recipient state per player in range | (sent reason incl. NONE, sent expiry, distance band <16 / 16..24, AFRAID latch) | server, not saved; made on range entry or start of tracking; removed on range exit, stop tracking, logout, dimension change |
| `ObservationLog` | 8 slots of primitives, one per actual roll: player UUID, game time, distance, channel (SIGHT, SOUND, THERMAL), D10 reason (OK, OUT_OF_RANGE, NO_LOS, SCORE_NONPOSITIVE; sight only), base %, final %, result (NOTICED, MISSED) | server, not saved, fixed arrays |
| client reason cache | entity id → (reason, expiry) | client; dropped on stop tracking |
`HoverReason` is an enum with explicit `id`, `priority` and lang key (never `ordinal()`); each text variant is its own entry (TRUST_STALLED_HIT, TRUST_STALLED_STRESS, ROAMING_HERD, ROAMING_ALONE), so the payload's reasonId names the line. `ReasonPicker.pick(inputs)` is pure. A reason held by a condition has expiry `Long.MAX_VALUE`.

**Reason list, highest priority first.**
| # | Code | Shown to this player when | Text | Ends |
| --- | --- | --- | --- | --- |
| 0 | COLLAPSED | D12 downed flag set (every player) | "Collapsed" | the animal stands |
| 1 | WARNING_YOU | a personal-space threat display (F2.6) targets this player; not the D497 refusal display | "Warning you: back away" | display ends |
| 2 | REFUSED_* | a current `feedOutcome` for this player | "Won't eat: too stressed" / "Won't eat: not hungry" / "Won't eat: fed too recently" / "Won't eat this" | expiry |
| 3 | TRUST_STALLED | cause HIT: D1 `row(this player).careLockUntil > now`, only the player who hit, any distance in range; read from D1's field. Else a current `trustStall` and the player within 16 blocks; any trust, zero included. HIT first when both hold | HIT: "Trust not rising: you hit it"; stress: "Trust not rising: stressed" | HIT: expiry = `careLockUntil`; stress: expiry or leaving 16 blocks |
| 4 | AFRAID_OF_YOU | D1 fearNow ≥ 30, latched off below 25 (re-read on each recipient scan, since fear fades while unseen); text by `flee_or_stand` and D1 `fearCause` | "Afraid of you" / "Hostile to you"; cause WITNESS: "…: saw you hurt its herd"; WITNESS_YOUNG: "…: saw you hurt its young" | latch off |
| 5 | ORDER_PAUSED | `orderPause` ≠ NONE | "Stay order kept: back after it eats" / "… drinks" / "Follow paused until it wakes" / "Follow paused until it is safe" | pause ends |
| 5 | ROAMING | D11 command ROAM_FREE, owner only; shares 5 with ORDER_PAUSED, as `orderPause` is NONE while roaming | in a group (`GroupManager.groupOf`): "Roaming free with its herd"; else "Roaming free, no herd near" | another order, owner change or release |
| 6 | KNOWS_YOU | familiarity ≥ 50, trust ≥ 50, fear < 10 | "Knows you" | condition false |
The breeding line (D430), mood face and need icons are unchanged; the reason line sits below the breeding line.

**Update.**
```
A. Feed resolver, the one server path for a held food (vanilla interaction: the server resolves the sender
   and checks reach). One use per player per tick. Steps in order; the first match is the outcome:
   0 D12 downed: not the owner → PASS; the owner goes on with steps 3 to 5 and, if accepted, the eat path
     only (hunger, one item, cooldown): no trust, no familiarity, no gesture, no D497 display or snap
   1 item in no dinosaur diet → PASS, no outcome
   2 stress ≥ 20 → STRESSED: D497 as decided (refusal, warning display, stress step, possible snap)
   3 not this species' diet, or a diet item whose food value for it is not above 0 (G21a) → WRONG_FOOD; its refused food while the hunger band is above URGENT → WRONG_FOOD
     (URGENT or HARMFUL: it goes on as plain food, class factor 1)
   4 hunger > 0.75 → NOT_HUNGRY
   5 animal-wide 2,400-tick cooldown running → TOO_RECENT
   6 ACCEPTED: the existing eat path once (hunger += the diet value of that item, one item consumed),
     start the cooldown, then one accepted-feed result (player, class) to D1, which alone awards
     `taming.feed_trust` × class factor, fear relief and familiarity.
   Outcomes go to feedOutcome[player] (refusals: expiry now + 200; ACCEPTED clears it). Refusals keep the
   item. Steps 3 to 5: gesture(player), except while downed.
   F2.4's food search (dropped items) skips the refused food above the URGENT band; feeders use part H.
B. Gesture: one clip request "start if not playing" through the pose state, chosen by the active model set
   from clips the Art list marks Done: T. rex `shakehead`; Velociraptor Nublar model `shakebody` (its head
   shake); Dilophosaurus `head_shake`; Triceratops `headshake`; Brachiosaurus `shakehead`; Gallimimus
   `lookleft` or `lookright`, the side away from the player. Velociraptor Sorna model: none (head shake and
   look clips await export). No usable clip: the ordinary selector plays nothing. No sound, no particle.
   The F2.3 head-look layer, once built, turns the head away for 20 ticks.
C. Order pause. The CORE tame-command step that lets "stay" walk to food or water and pauses follow
   while asleep or in AVOID sets orderPause on entry and NONE on return. On change only.
D. Recipient update. Recompute the pick for one player on any input change: range entry or start of
   tracking; distance band change (read each F2.6 20-tick sensor scan); the sent expiry passing; a feed
   outcome (also an identical one: its expiry moved); a trustStall write; a threat display start or end;
   a D1 row write (trust, familiarity, fear, cause, careLockUntil, trust decay materialised); a stress band
   change; an orderPause change; for the owner only, a D11 command change, owner change or group join or
   leave of this animal (ROAMING_HERD and ROAMING_ALONE are held by condition, expiry Long.MAX_VALUE); a D12 downed flag change; an eviction from feedOutcome or trustStall; and on each
   recipient scan, D1 fearNow crossing the AFRAID on or off line. Send DinoReasonPayload(entityId,
   reasonId, expiry) when (reason, expiry) differs from the sent pair, NONE included. Range exit sends NONE.
   The AFRAID latch is kept while a higher line masks it.
E. Client. The hover-box provider shows COLLAPSED while the synced downed flag is set, else the cached
   reason if now < expiry, else the orderPause line, below the breeding line. Unknown ids: ignore.
F. Observation log. DetectionService (F2.6) writes the player's slot at each actual awareness roll only, as
   D10 says (a sight roll with its visual() reason, base and final; a sound roll; a thermal check, F2.7);
   never for D1's visual() or sees() calls. A new player takes the oldest slot.
G. Debug Stick (creative or operator, existing gate; action bar only, BH.1). One server-side page selector
   per holder, sneak-use advances (shared with D5's tuning page). Observation page: the holder's most
   recent roll while it is in the log, one line per D10 reason:
   OK: "You: 3 s ago · 14.2 b · sight · base 40 % · final 48 % · noticed" (or "missed");
   OUT_OF_RANGE: "… · sight · out of range"; NO_LOS: "… · sight · no line of sight";
   SCORE_NONPOSITIVE: "… · sight · sight score 0 or less"; sound: "… · sound · final 60 % · missed";
   thermal (F2.7, its own channel): "… · thermal · noticed"; no slot: "You: no recent record";
   then "· trust 42 · fear 5 · known 30".
H. Feeder gauge with food identity (extends D195, F3.3). The gauge keeps its total % and the overflow
   slots as decided, and also saves portions by item: an ordered list of (item id, portions), at most 16
   ids; a 17th id and a legacy save's existing fill go to one anonymous bucket that every diet eater may
   use. Filling adds portions under the item's id (overflow stacks keep their item and convert in order).
   An eater debits one portion: the oldest portion it may eat; its refused food only in the URGENT or
   HARMFUL hunger band; anonymous portions always. Total % = the sum, as today. A feeder meal gives the
   D495 credit (+2) to the last hand-filler only, never a class factor; a hopper fill clears the filler.
   A D21 take gives no D495 credit: the credit comes once, when the piece is eaten (D21 part A).
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Favourite, treat factor | 1.5, 2 | × hand-feed trust (+15, +20) | Choosing the right food tames faster | P6; the mod's `taming.meal_favourite` 1.5, `taming.meal_treat` 2 (`mind.json`) |
| Refusal line shown for | 200 | ticks | Long enough to read after a missed feed | Nublar's own (the mod's strip holds 7,000 ms, BookStrip.java:22) |
| Stall line current for | 1,200 | ticks | One calm minute, the D286 trust step | window Nublar's own |
| AFRAID line on, off | 30, 25 | D1 fear | No flicker at the edge | Nublar's own |
| KNOWS_YOU lines | familiarity 50, trust 50, fear < 10 | points | Marks a real keeper | Nublar's own |
| Head turned away | 20 | ticks | Reads as refusal, not threat | Nublar's own |
| Outcome and observation slots | 8, 8 | per animal | One paddock's visitors | Nublar's own |
| Gauge ids per feeder | 16 + anonymous | entries | Bounds feeder save size | Nublar's own |
| Hover range, look time | 24, 5 | blocks, ticks | Unchanged | D149 (the mod: server checks every 2nd tick, 48 blocks, 40 ticks, AskReading.java:26-29, 50-72) |

**Data and config keys.** Diet file `data/projectnublar/diet/<species>.json` gains optional `favourite`, `treat`, `refused`: one item id each. At load each class item id is resolved through the item registry to its description id (the form `valid_food_items` uses, `DietReloadListener`) and must be a key there. A class entry that fails (unknown item, not in the diet, the same item twice, or a `refused` that would leave no other food) is dropped with one log line naming the file; the diet itself still loads. (A whole broken diet file is skipped as today, with no built-in retry.) No Beta diet file sets `refused` today; only `favourite` and `treat` of the three carnivores are set. When F2.4 moves diets to tags, the three keys move with them and the same checks hold. The gesture table is a Java map by model set, checked against the bake (missing clips drop out, BL F2.0). TOML, server:
| Name | Type | Range | Default | Validation rule |
| --- | --- | --- | --- | --- |
| `taming.favourite_factor`, `.treat_factor` | double | 1..4 | 1.5, 2 | clamp |
| `reasons.refusal_show_ticks`, `.stall_show_ticks` | int | 20..2,400 | 200, 1,200 | clamp |
| `reasons.afraid_on`, `.afraid_off` | int | 0..100 | 30, 25 | off < on, else both default |
| `reasons.knows_familiarity`, `.knows_trust` | int | 0..100 | 50, 50 | clamp |
| `debug.observation_slots`, `reasons.outcome_slots` | int | 1..32 | 8, 8 | clamp; fixed at entity creation |

**Tests.** Each asserts the line or state change first.
- Unit `ReasonPicker`: COLLAPSED beats every input, then warning; a current refusal or stall beats AFRAID; HIT beats the stress stall; priorities unique except ORDER_PAUSED and ROAMING, which never hold together.
- Unit diet codec: `minecraft:beef` resolves to `item.minecraft.beef` and matches; a favourite not in the diet, two equal entries, or a refused only food → that entry dropped with one log line, the diet loads; a pack-only diet file with one bad class entry keeps its diet and its other entries.
- GameTest, each carnivore at hunger 0.5: T. rex raw beef → +15, cooked beef after the cooldown → +20; Velociraptor raw chicken → +15, cooked chicken → +20; Dilophosaurus raw porkchop → +15, cooked porkchop → +20; mutton for each → +10. Each feed raises hunger by that item's diet value and takes exactly one item; a treat in a feeder gives its filler +2, not +20.
- GameTest, refused-food mechanism on a GameTest-only diet file (a test species that refuses mutton): at hunger 0.5 mutton by hand → head gesture, mutton kept, "Won't eat this", trust unchanged; at hunger 0.2 (URGENT) the hand feed is eaten for +10.
- GameTest, part H: a feeder filled with 3 mutton then 3 beef: the test species eats the beef portions and skips the mutton at hunger 0.5, eats mutton at 0.2; a Velociraptor at the same feeder eats the mutton first (oldest); the total % matches the old gauge; save and reload keep the portions; a legacy save's fill is anonymous and eaten by both.
- GameTest: raptor at stress 25, player A offers chicken → D497 display plays and stress rises (unchanged); A sees "Won't eat: too stressed", not WARNING_YOU; bystander B at 10 blocks gets no payload.
- GameTest: raptor at hunger 0.9 → `shakebody`, meat kept, NOT_HUNGRY; the same refusal at tick 150 → a new payload with expiry 350; at 350 NONE is sent.
- GameTest: A feeds, B feeds within 2,400 ticks → B refused, TOO_RECENT, B's trust unchanged.
- GameTest: Triceratops offered meat → `headshake`, "Won't eat this"; a stick → no clip, no outcome; Gallimimus refusal → `lookleft` or `lookright`; Sorna raptor refusal → no clip, line shown.
- GameTest: nine players refused in one tick → 8 outcomes kept; the first player's line goes to NONE when evicted.
- GameTest: animal at stress 25, a player with trust 0 at 10 blocks for 1,200 ticks → "Trust not rising: stressed"; the player moves from 16 to 17 blocks → NONE.
- GameTest, HIT (stress held at 0): player A hits the animal at tick T → A gets "Trust not rising: you hit it" with expiry T + 100, also at 20 blocks; player B at 5 blocks never gets it; a second hit at T + 60 sends a new payload with expiry T + 160; at T + 160 A's line goes to the next pick (NONE here); with stress 25 as well, A reads the HIT line, B the stress line.
- GameTest, ROAMING: the owner sets roam free near a herd → the owner reads "Roaming free, no herd near", then "Roaming free with its herd" in the tick it joins; another player reads no order line; the owner sets follow → NONE; one payload per change.
- GameTest: a player hits a Gallimimus hard in front of its herd → a mate that saw it has a row (fear 20) and no line; a second hard hit it sees → "Afraid of you: saw you hurt its herd"; a refused feed by the same player shows the refusal first; a bystander player sees no line; with the player unseen inside 24 blocks the line clears once fear falls below 25, with no other event.
- GameTest, D12 switch on: a downed raptor: every player sees "Collapsed"; a non-owner's food → PASS; the owner's raw chicken at hunger 0.5 → hunger rises, one item used, trust and familiarity unchanged, no gesture; at stress 25 → refused with no display or snap; standing up clears the line. The breeding line and the worst-need icon stay as ranked.
- GameTest: an adult ready to breed with a reason → both the breeding line and the reason line show.
- GameTest: tame Triceratops on stay walks to water → STAY_DRINKING; back on its spot → NONE.
- GameTest: player inside a T. rex's space gets WARNING_YOU while the display runs (with the `roar` clip or with no clip); leaves → NONE at display end. A raptor's warning shows the line also when its placeholder `roar` stand-in is taken out of the clip set.
- GameTest: warning, then refusal, then KNOWS_YOU in order for one tracked player; out of 24 blocks (NONE) and back (line sent again) with the same entity tracked.
- GameTest: no input change for 2,400 ticks with a player at 10 blocks → 0 payloads after the first.
- GameTest: Debug Stick: a player behind cover at 12 blocks → after its next roll the page reads "sight · no line of sight"; an animal at aggression −100 % (sight range 0.85 × follow range) and a player between the two → "out of range"; a dark player in the open → "sight score 0 or less"; in front at 8 blocks after a success → base, final, "noticed", distance within 0.5 blocks; a thermal raptor's F2.7 notice through a wall → a THERMAL slot, never counted as a sight OK; 200 D1 `sees()` calls between rolls → no log write; nine players in range → the evicted holder reads "You: no recent record".
- GameTest, cost: one herd of 100 Gallimimus (`group_max` raised for the test), the 5-player fixture moving in 24 blocks for 2,400 ticks: assert ≥ 1 reason transition and ≥ 1 log write per player first; then payloads only on (reason, expiry) changes. Sequential ids and ids sharing one phase; timing measured apart.

**Cost.** Per sensor pass, per animal, per tracked player in follow range: one distance-band and expiry check, and one log write per actual roll (every 200 ticks per player in range, every 20 inside twice the personal space; a player behind cover still rolls and writes). For the 5-player fixture, averaged over a full 20-tick period (ids sharing a phase bunch into one tick): 100 animals give 25 checks and 2.5 to 25 log writes per tick, all primitive; picks only on input changes; more players scale both linearly. Feeding: one resolver run per use; a feeder debit scans at most 17 portion entries; the gauge saves at most 17 (id, count) pairs per feeder. Network: 1 byte of entity data on an order-pause change; one 13-byte payload to one player per change of that player's (reason, expiry). No new client-to-server packet: feeding and the Debug Stick are item uses the server already resolves and range-checks.

**Do not copy.**
- The mod plays the roar and angry-villager particles for every refusal (RefusalTelegraph.java emit): here a head gesture, and the D497 warning only when stressed.
- The mod refuses all food unless the animal is begging at that player (FeedingInteractionHandler.java:27-34): here each refusal names one cause.
- The mod's debug snapshot is built but never sent (FaunaDebug.java:90): here the Debug Stick page has its own GameTest.

### D7. Wounds that change what the animal can do
Package: F2.6 (rules, config), with F2.1 part B (the damage event of a section part, where D485 stores a decal) and F2.3 (the D92 limp selector). Serves or changes: D485, D06, D158, D523, D524, D528, D72, D430 (unchanged).
Decided (lead, 2026-12-08), P5:
- A leg wound cuts top speed by 30 % for about 2,400 ticks and selects the limp walk where the species has a done limp clip. Adds to D92.
- A head, leg or tail wound cuts strikes from that section to 60 %. Adds to D485.
- A leg-wounded animal counts as hurt prey for D520 (the 1.5 factor, once). Adds to D520.
- An active wound ranks the hurt icon as if health were 50 %. Adds to D149.
- Never for hatchlings and juveniles: only adults (growth above 0.75, BL:3645) take a functional wound.

**Kept as decided.** Section multipliers: head × 1.5, neck × 1.25, torso and legs × 1.0, tail × 0.5 (HM:95, D06). Decals and scars where each hit lands (D485). Limp below 30 % health (D92). D520's hurt factor below 30 % health. The D523 re-weigh and break-off and the D524 half dominance read health only.

**In game.** Two iron-sword hits on a Velociraptor's leg a few seconds apart lame it: it moves slower for about two minutes. A head-wounded T. rex bites softer; a tail-wounded Brachiosaurus whips weaker. A T. rex hunting a herd picks the lamed Gallimimus. A wounded animal at full health shows the hurt icon. A content animal mends sooner. Young animals take decals only.

**State.** One wound record per adult. Three slots: HEAD, LEG, TAIL. Neck and torso keep decal and multiplier only.

| Field | Type and range | Lives where |
| --- | --- | --- |
| `strain[3]` | float ≥ 0, health lost on that section | saved |
| `strainTick[3]` | long, game time of the last strain change | saved |
| `woundEnd[3]` | long, game time; 0 = no wound | saved; in the snapshot |
| `mendFactor[3]` | float, the D109 regen factor stored with each end | saved |
| leg speed modifier | transient attribute modifier `projectnublar:leg_wound` | rebuilt from the record |
| Snapshot `FunctionalWoundSync` | entity id, 3-bit mask, up to 3 end times, ≤ 29 bytes | at most one per event, only when mask or ends changed; on start of tracking |

**Update.** Every event runs the same three steps: collect, rebuild, publish.
```
handle(event):                                    // events: section damage, need step, band change, load, config reload
  before = snapshot()
  if !animal.isAdult(): clearAll()               // clearAll: strain, ends, modifier; growth <= 0.75
  else:
    clearExpired(now)
    if event is DAMAGE: addStrain(event)          // after expiry, so a torso hit still publishes an expiry
    if event is BAND_CHANGE: for each active s:
         woundEnd[s] = now + round((woundEnd[s] - now) * mendFactor[s] / newF); mendFactor[s] = newF
  rebuildEffects()                                // remove only its own modifier; add effects from the final state
  if snapshot() != before: send()                 // one packet per event at most

addStrain(DAMAGE{section, healthLost}):           // one finalised damage event of a section part, after armour (F2.1 part B)
  if !animal.isAdult() || slot(section) == NONE: return            // adults only (growth > 0.75)
  s = slot(section); if woundEnd[s] != 0: return                    // one per section; hits do not extend it
  limit = share * animal.getMaxHealth()
  strain[s] = max(0, strain[s] - limit * (now - strainTick[s]) / leakTicks) + healthLost; strainTick[s] = now
  if strain[s] >= limit: strain[s] = 0; mendFactor[s] = contentment.regenFactor()   // D109: 1.25 / 1.0 / 0.5
                         woundEnd[s] = now + round(mendTicks / mendFactor[s])

rebuildEffects():
  LEG active                 -> speed × (1 − legSpeedCut); D92 limp selector = health < 30 % OR leg wound
  any slot active            -> at the attack track's hit tick (FIGHT, HUNT): damage × strikeFactor when the striking bone (D335) is in an active slot;
                                spit reads the factor at launch and keeps it on the projectile for impact damage only;
                                nausea, poison and blindness keep their own D499 switches and are not scaled
  LEG active                 -> HUNT prey pick: needs.prey_hurt_factor applies once (also when below 30 % health)
  any slot active            -> hurt need ranks as min(health %, 50 %) in the D149 ranking (client reads the mask)
```
- Events: section damage (falls through the D485 decal resolver, the lowest leg; in the far 4-part layout, HM:326, a ray past a missing leg misses as today); the CORE need step every 20 ticks phased by id; the contentment band change; load (validate slots: end 0 or > 0, strain finite and ≥ 0); a growth step that makes the animal an adult (nothing to clear, strain starts at 0).
- Other speed modifiers (the D12 `projectnublar:downed` lock) have their own ids: rebuild never adds or removes them, and their removal never touches the wound. A wound that ends during a collapse is cleared at the next need step from its own `woundEnd`.
- Herd: journeys run at the leader's speed; a leg-wounded follower still catches up (1.2 × 0.7 = 0.84 of base, above the journey's 0.8).
- Hatchlings and juveniles (growth ≤ 0.75): decals only, by the lead's answer. A slowed young animal would also pass the 16-block `FollowParent` line, and no parent rule waits.
- Clips: the Art list marks no limp clip done for any species (Art:286, 494, 540, 755, 972, 1148, 1332: placeholder or missing); the T. rex `injured` needs conversion (Art:297; retarget, Art:173). The leg wound works with no clip: the cut is an attribute, and the ordinary selector plays limp only where the species has a done limp clip, else walk.

**Formulas and start values.**

| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Wound limit | 0.25 | share of max health, as health lost after armour | Raptor (35): 8.75; Triceratops (140): 35 | Nublar's own. BoD counts the accepted part-hit amount toward a flat 6 (`DragonBase.java:472-481`, `nightfury.json:limit`) |
| Leak | limit ÷ 600 | health per tick | A full limit drains in 600 ticks with no hit | Nublar's own rate; BoD drains 0.01 per entity update, 600 updates for 6 (`DragonBase.java:503-505`, `nightfury.json:mend_per_tick`) |
| Mend time | 2,400 | ticks at regen factor 1.0 | 2 min slow or weak | `nightfury.json:grounded_ticks` |
| Mend, content / distressed | 1,920 / 4,800 | ticks | Care shortens it | D109 × 1.25 / × 0.5 |
| Leg speed cut | 0.3 | share of top speed | Slower in every gait | Nublar's own |
| Strike factor | 0.6 | × damage | Weaker strikes | Nublar's own |
| Hover rank value | 50 | % health equivalent | Hurt icon competes with other needs | Nublar's own |

Worked: a Triceratops leg (limit 35) leaks 0.058 health per tick; five 8-health hits after armour in quick succession pass 35, three cannot. The sword example assumes about 5.8 health lost per iron-sword hit on a raptor (vanilla armour rule, inferred).

**Data and config keys** (server TOML).

| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `wounds.share_of_max_health` | double | 0.01..1 | 0.25 | clamps |
| `wounds.leak_ticks` | int | 20..24,000 | 600 | clamps |
| `wounds.mend_ticks` | int | 20..168,000 | 2,400 | clamps |
| `wounds.leg_speed_cut` | double | 0..0.9 | 0.3 | clamps |
| `wounds.strike_factor` | double | 0..1 | 0.6 | clamps |
| `wounds.hover_rank_percent` | int | 1..69 | 50 | clamps |

The Debug Stick shows strain, limit and end tick per slot. Exact times stay off the hover box (D149).

**Tests.**
- GameTest: a raptor leg takes 5 health, no wound; 80 ticks later 5 more (strain 8.83 ≥ 8.75): exactly one wound and one packet, speed × 0.7. The same pair 100 ticks apart (8.54) or 700 ticks apart: no wound.
- GameTest: a head-wounded T. rex bite deals 0.6 × its unwounded bite and its speed is unchanged; a T. rex picks the leg-wounded of two equal full-health Gallimimus; a head-wounded Gallimimus beside an unwounded one gets no prey preference.
- GameTest: a leg wound expires, then a torso hit arrives before the need step: one packet with an empty mask, and the speed cut is gone.
- GameTest: two band changes during one wound (uneasy → content → distressed): the end equals now + remaining × 1.0 / 1.25, then × 1.25 / 0.5 (stored factor used each time).
- GameTest: save during a wound, load after its end: no speed cut on the first tick; a hit on that tick starts fresh strain.
- GameTest: a fall of 10 health strains LEG; a hit aimed at a leg in the far 4-part layout that misses adds nothing.
- GameTest: a head-wounded Dilophosaurus spits; the wound mends while the glob flies; impact damage is 4 × 0.6.
- GameTest: a hatchling (growth 0.3) and a juvenile (growth 0.7) losing half their health on a leg: decal, no wound, no packet; at growth 0.76 the same hits wound.
- GameTest: a leg-wounded raptor of a species with no done limp clip plays walk and moves at 0.7 speed.
- Client GameTest: a full-health leg-wounded Gallimimus with all needs above 70 shows the hurt icon; after the wound ends it shows none.

**Cost.** Per adult: 0 per tick outside events; 3 long compares per need step. 100 animals with balanced ids: on average 15 compares per tick (ids on one residue bunch them on one tick in 20). Packets: at most one per event, only on change. Save: about 60 bytes.

**Do not copy.**
- A tick countdown on the animal (`DragonBase.java:494-495`): a skipped tick would lengthen the wound. Nublar stores an end game time.
- One wound rule on one species with a flat limit (`nightfury.json:part`, `limit`): Nublar scales the limit by max health on every species.

### D8. Spreading client and server work across a herd
Package: F2.1 part B (client leg IK, server neck and tail bend), F2.2 (keyframe frame skip), F2.3 (layer runner, tail lag), BH.1 (distance band, fast-path switches). Serves or changes: D393 and HM:662 (rates unchanged, phased), D299 (stays behind its profile gate), D328 (stays pending), D397, D403.
Decided (lead, 2026-12-08), set without a question (P20): a 4-block margin on each side of every distance line, as config start values:
- the D326 lines: the server distance band at 64 and 128, the part layout at 64, and the client cube cut at 48 only if D299 passes its profile gate. Answers D326 (`perf.d326_gap_blocks`, `detail.d326_gap_blocks`).
- the lines this design adds: D393's client leg IK lines at 32, 48 and 64; the F2.3 layer hold at 32; each F2.2 frame-skip step; the 32-block server bend cadence (HM:662). Adds to D393, F2.2, F2.3 and HM:662 (`detail.added_gap_blocks`, `perf.added_gap_blocks`).
Still open: D299 (cube cut, behind its profile gate) and D328 (skip IK when not drawn); this design does not decide them.

**In game.** In a herd 40 blocks away, the every-other-tick leg work and the every-fourth-tick bend work of a group with spread ids fall on different ticks instead of the same one. Phasing by id is not a limit: animals whose ids share a phase still solve together, and no frame-time gain is promised before the BH.1 profile measures it. An animal grazing on a detail line stops switching leg modes. A herd resting inside 32 blocks costs almost no tail-lag work until something moves.

**What exists, kept.** Sensor and slow-work phase by id (BH.1). Body pose re-solve only on change, cache 10 ticks offset per animal (F2.1 part C). Legs freeze and feet pin when the animal stops (F2.1 part B): the leg rest; nothing is added. D328 skip-if-not-drawn stays pending and separate.

**State.**

| Field | Type and range | Lives where |
| --- | --- | --- |
| Client bands: legs (0 full, 1 half, 2 root shift, 3 none), layers (0 run, 1 hold), skip step (≥ 0), cube cut (0, 1; only if D299 passes) | byte each; unset on spawn and after a qualifying teleport | field on the client entity |
| Render sample counter | int, render frames of this animal | field on the client entity (not ticks) |
| Server bend band (0 every tick, 1 every 4) | byte | field on the server entity |
| Nearest player distance | the BH.1 sensor's value | brain memory (BH.1), re-measured on start of tracking |
| Tail-lag rest flag, still count, held driving pose (posed hip and tail-root bones), held leg capsules, held ground plane | boolean, byte, floats | client entity |
| Bend inputs and output at the last solve (server) | exact copies: root position, yaw history, body-pose bytes, baked spine sample for this tick, growth, bend side; joint angles | server entity |

**Update.**
```
due(gameTime, period, id) = floorMod(gameTime + id, period) == 0       // the BH.1 phase rule
band(d, lines[], was, gap):
  if was unset: return the band of d with no gap                        // first sample from the real distance
  b = was
  while b < lines.length && d >= lines[b] + gap: b++                    // farther only past line + gap
  while b > 0 && d < lines[b-1] - gap: b--                              // nearer only inside line − gap
  return b

// Client tick, per tracked animal (F2.1/F2.2 distance measure unchanged).
// Qualifying teleport: the animal or the camera moved > 16 blocks in one tick (the D397 rule) -> all bands unset,
// the next frame samples a pose and the next tick solves IK.
legBand = band(d, [32, 48, 64], legBand, gapAdded)                     // P20 added lines
if legBand == 1 && !due(level.getGameTime(), 2, id): reuse the last IK result, lerped      // D393 rate
layerBand = band(d, [32], layerBand, gapAdded)                          // hold past 32 (F2.2), as decided
if D299 passed: cubeCut = band(d, [48], cubeCut, gapD326)               // D326 line; else no cube cut
// Render frame: skip step from the F2.2 formula (distance ÷ 20, size rule kept), banded with gapAdded.
// Sample bones when floorMod(sampleCounter + id, skip + 1) == 0 (inferred reading of "skip"); first frame always samples.
// The clip clock and its keyframe events advance every tick whatever the sampling; server events run from the start tick.

// Server: bend band from the BH.1 nearest-player value (gapAdded); BH.1 forced band 0 (target, threat, fence contact) forces every tick.
if bendBand == 1 && !due(gameTime, 4, id): keep the last bend                 // HM:662 rate
// BH.1 distance band [64, 128] and the part layout [64] (HM:326, server-owned) use gapD326.
// Nearest-player latency: start of tracking re-measures at once; a player who teleports while already tracking
// is seen at the next BH.1 sensor run: at most 20 × (1 + band) ticks, so ≤ 60 ticks (stated, tested).
```

**Rest.**
- Client tail lag (visual only): rest when for `chain_rest_updates` ticks the posed driving bones (hip and tail root, after clips and body pose), the posed leg capsules and the ground plane each stay within `chain_rest_eps` of their held values, and the spring's velocity and residual are below `chain_rest_eps`. Every tick and before every draw it compares those three against the held values and wakes on any change or restart; a clip identity or layer weight alone is not trusted. The client switch ships `off` and is set `on` only when the leg-only and ground-plane tests below pass. A resting layer still adds its held state every frame, so it is not "not run" and never fires the 10-tick restart (D397, D403). Any restart event clears the rest. Ten updates last 0.5 s here (client tick, inside 32 blocks).
- Server bend: rest only at a proven fixed point. The bend is a deterministic function f(inputs, previous state) (HM:654). Rest when (a) every input is bit-equal to the previous update's inputs, (b) the previous update's output equals its own starting state (f made no step), and (c) the per-level change map has no change in any chunk that the chain's tested cells touch since that update. Then f returns the held state again, every joint included, so hit parts equal a fresh solve. A moved root, a changed yaw history, a new body-pose byte, a clip that moves any spine joint, a chunk load or unload, or a block change wakes it before the next solve. No threshold, so no drift adds up. If a builder cannot keep f deterministic (for example a solver that reads state outside these inputs), the server bend never rests and only the client rests.

**Formulas and start values.**

| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Gap | 4 | blocks, each side | No mode flicker at a line | `RigLod.java:74-86`, Entity path only (F27) |
| Client rest after | 10 | client ticks (0.5 s) | Tail lag rests | Nublar's whole-chain test; FAUNA counts per link in contact, 10 updates below 0.002 blocks (`AxialChain.java:489-495`, `1069-1083`; 2 s at quarter rate) |
| Client rest threshold | 0.002 | blocks per tick, spring velocity and residual | | `AxialChain.java:494` |
| Half-rate phase | id mod 2 | | legs 32 to 48 | D393 rate; phase form `RigLod.java:98-100` (AxialPass path; FAUNA's leg path through the FAUNA-typed overload is unverified, `RigLod.java:35-37`) |
| Quarter-rate phase | id mod 4 | | server bend past 32 | HM:662 rate |

**Counts.** Balanced fixture (sequential ids), whole group in one band: average per tick. Phasing spreads a balanced group; it is not a hard limit. A same-phase group (all ids ≡ 0 mod 4) keeps today's peak: 200 chains on one tick in 4 at 100 animals.

| Work | Rule | 20 | 50 | 100 |
| --- | --- | --- | --- | --- |
| Client leg IK, 32 to 48 | every 2 ticks | 20 on even ticks → 10 every tick | 50 → 25 | 100 → 50 |
| Server bend past 32 (neck + tail) | every 4 ticks | 40 chains on 1 tick in 4 → 10 | 100 → 24 or 26 | 200 → 50 |
| Tail-lag keep-out tests, resting Gallimimus inside 32 (5 tail parts × (2 leg capsules + ground)) | rest | 300 → 0 + 20 wake checks | 750 → 0 + 50 | 1,500 → 0 + 100 |
| Server bend wake checks for resting chains | rest, per due update | 40 input compares + one change-map read per distinct chunk that the chain's tested cells and their solver neighbours touch: ≤ 4 per chain for a footprint under 16 blocks (≤ 160) | 100 + ≤ 400 | 200 + ≤ 800 |
| Distance searches | BH.1 sensor | 0 new | 0 new | 0 new |

**Data and config keys.**

| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `detail.d326_gap_blocks` (client, cube cut) | int | 0..16 | 4 | clamps |
| `detail.added_gap_blocks` (client, legs, layers, skip) | int | 0..16 | 4 | clamps |
| `perf.d326_gap_blocks` (server, band, part layout) | int | 0..16 | 4 | clamps |
| `perf.added_gap_blocks` (server, bend cadence) | int | 0..16 | 4 | clamps |
| `perf.chain_rest` (server) | enum `on`, `off`, `compare` | | `on` | BH.1 fast-path switch; `compare` solves anyway and logs mismatches |
| `detail.chain_rest` (client) | enum `on`, `off`, `compare` | | `off` until its tests pass | as above |
| `perf.chain_rest_updates` (client) | int | 2..100 | 10 | clamps |
| `perf.chain_rest_eps` (client) | double | 0.0001..0.1 | 0.002 blocks | clamps |

**Tests.**
- Unit `DetailBandTest`, gap 4: unset at 35 gives 1 (no gap on first sample); from 0, 35 stays 0, 36 gives 1; from 1, 29 stays 1, 27 gives 0; from 0, one check at 70 gives 3. Gap 0 gives today's lines.
- Unit: D326 gap 4 with added gap 0: the part layout holds at 66 coming out and the leg band switches at 32 exactly; the reverse setting: the leg band holds at 35 and the part layout switches at 64 exactly.
- Unit `PhaseTest`: sequential ids: 50 due per tick at period 2; 25 at period 4 (24 or 26 chains for 50 animals). Same-residue ids: all due on one tick (documented, not a cap).
- Client GameTest (Fabric, hidden desktop): 100 sequential-id Gallimimus at 40 blocks: every animal solves exactly 100 times in 200 ticks, and the per-tick count is 49 to 51.
- GameTest, `perf.chain_rest = compare`: a grazing herd for 2,400 ticks logs at least one rest, one wake and one fresh solve, and no mismatch (part boxes equal).
- GameTest: a Brachiosaurus tail bent against a log rests; the root moves 0.001 blocks: wake, and the new parts equal a fresh solve; a clip moves only a middle tail joint: no rest; the log is removed: wake on the next due tick and the tail part moves back.
- GameTest: a player teleports next to a band-2 animal from outside tracking range: band 0 and the full layout on the tick tracking starts. A player who already tracks it teleports to 10 blocks: band 0 within 60 ticks, not later.
- GameTest: a tail resting across a four-chunk corner: one wake check reads 4 chunks; a block change in any one of them wakes it.
- Client unit: tail lag, body still 10 ticks with the spring still moving: no rest; spring settled: rest, keep-out tests 0; first turn: step resumes from the held state with < 1° change in that frame.
- Client unit: rest held, then an idle clip moves only a leg (root speed, yaw and layer weights unchanged): wake before the draw and a keep-out test runs; the ground plane drops one block: wake.
- Client unit: first render after spawn and after a 100-block teleport (animal or camera) samples a pose; a footstep marker that falls between two samples still plays once.
- Frame gate: 20 Gallimimus inside 32 blocks keep the F2.3 gate with `detail.chain_rest` on and off.
- Measurement, not a pass mark: the BH.1 profile records frame time for 20 and 100 Gallimimus at 40 blocks, sequential and same-phase ids.

**Cost.** Per animal per tick: ≤ 4 client band calls and ≤ 1 server band call, each walking at most the crossed lines; 1 `due` call per reduced-rate solve; no allocation, no new distance search (the BH.1 sensor gives the server distance).

**Do not copy.**
- The band memo in a static map keyed by boxed entity id (`RigLod.java:17`, `31-33`): Nublar keeps the band on the entity.
- A per-link rest counter with a motion threshold (`AxialChain.java:494`): on the server that could hold a pose that a fresh solve would change.

### D9. Field guide that fills in from watching
Package: Unassigned backlog (the tablet row, BL:7266; not in Beta). Serves or changes: D493, D494.
Decided (lead, 2026-12-08), built with the tablet:
- The tablet hosts the field guide, which fills in per player from watching. Still backlog; nothing in Beta.
- "Species page complete" is a fourth per-species advancement beside D493's three (first hatched, first raised to adult, first tamed). Adds to D493.
- The tablet gets an animated in-hand model. Settles D494 for the tablet. New art for the artist: an Art list row for the tablet model and its clips. The field-guide logic depends on neither, but the tablet is accepted only with the artist's approved, working animated in-hand model.
- N20: the tablet holds private notes of up to 512 characters, one per species page and one per animal in the park list, visible only to the player who wrote them, saved on edit. Adds to B1 and B2.
- Neighbour, designed with the tablet and not here: a list of all the player's park animals with mood, worst needs, wound state and place; what counts as "the player's park" is decided there.

Still open: when an animal with a note dies or leaves the player's park list, does its note stay readable? Recommendation, and what the builder does until answered: keep it under "Former animals" until the player deletes it; past the cap the oldest former-animal note is dropped first.

**In game.** A player who watches a Triceratops herd graze, lie down at dusk and snort a warning finds those facts on its tablet page. Unseen facts show "?". Known facts are hedged at first and plain from 75 % of the page. Each player learns for themself. A new species file fills its own page with no guide code. BoD grants a starter set of facts when a player meets, kills, tames or bonds a dragon and adds learned facts on top (`Lore.java:190-217`); fact-by-fact observation is Nublar's own.

**State.**

| Field | Type and range | Lives where |
| --- | --- | --- |
| Fact id | record: kind (enum), resource id (namespaced, or none), window start and end (ticks, or none); saved and sent as separate fields, never one joined string | codec |
| Catalogue per species | fact ids built at load from species data, only for facts the species can earn; version number | server; sent at login and after each successful reload |
| Known facts | species id → insertion-ordered set of fact ids; ids outside the catalogue kept up to 32 per species and for at most 8 species no longer loaded, oldest dropped (Nublar's own) | saved on the player |
| Progress | known ∩ catalogue ÷ catalogue | computed, never saved |

**Fact kinds.** A kind enters a species' catalogue only when that species can earn it.

| Kind | Built from | Earned when the observer sees |
| --- | --- | --- |
| `met` | — | any qualifying observation of the species |
| `eats` + item id | the same resolved item set that the F2.4 food check uses at runtime (the species diet file and, once they exist, its F2.4 diet tags, BL:4747, 4762), rebuilt with the catalogue at each data and tag reload; today the file's keys are description ids such as `item.minecraft.beef` (`diet/velociraptor.json:2-10`), and a key that resolves to no item is left out with one log line | a bite of that item (F2.4) |
| `refuses` | D497 | a stressed animal refuses food |
| `sleeps` + window | each species window (`sleep_windows`, or the built-in diurnal window) | the animal asleep in its effective window (D150 offset, nocturnal gene) that derives from this species window |
| `warns` | species with a warning display (D230); not Gallimimus (D218) | a warning display (F2.6) |
| `alarm` | flee species only (D218) | a flight with the alarm call |
| `group` | `group_size_min` ≥ 2 | a group of at least max(2, `group_size_min`) adults |
| `hunts` + clade id | meat-eaters (D390): `prey_preferences` clades not in `avoids` or `never_attacks` (D438), and only a clade that some loaded species has | a hunt start on that clade |
| `calms` | D287, D286 | a hand-feed that gains trust |
| `hatch` | only when `hatch_success` > 0 and `features.breeding` is on | a nest egg of the species hatching (F2.5) |

**Update.**
```
observe(player, animal, fact):                       // one check, shared by both hooks
  if knows(player, fact): return                     // set lookup first
  if distanceSq(player, animal) > 32 * 32: return    // 32 blocks: BoD's distance-only encounter, EncounterDetectionSystem.java:8-13
  if angle(player look, animal) > 60°: return        // server-side look check, Nublar's own
  if !clearSight(player eye, animal): return         // one ray, solid blocks block it
  grant(fact), and `met` if new; send one delta tagged with the catalogue version; criteria below

// Hook 1, animal events (eat, refuse, sleep start, warning, alarm flight, hunt start, trust gain, hatch, group formed):
for player in animal's tracking players: observe(player, animal, factFor(event))      // group: once per group, at the leader
// Hook 2, arrival: the F2.6 notice roll already visits each player in follow range (D15).
// On that visit, only for that player: observe(player, animal, met); at a group leader also observe(player, leader, group).
```
- Sync: on login and after each successful reload the server sends the catalogue (version v), then this player's known-fact snapshot (v), then deltas tagged v. A client drops a delta whose version is not its catalogue's.
- Tier: 0 not met; 1 met and progress < 0.75; 2 progress ≥ 0.75 (`Lore.java:32`, `228-229`). Text: lang `guide.projectnublar.fact.<kind>.<tier>`, arguments from species data; unknown facts show "?".
- Criteria: `projectnublar:guide_tier` (species, tier 2) and a separate `projectnublar:guide_complete` (species) that fires only on the change from below 1.0 to 1.0. One advancement per species, "<Species> page complete", uses `guide_complete`, beside the three D493 advancements.

**Private notes (N20).** A text box on each species page and on each animal line of the park list. Only the writer can read it.

| Field | Type and range | Lives where |
| --- | --- | --- |
| species notes | species id → text, at most `tablet.species_note_cap` (64) entries | saved on the player (attachment, copied on death) |
| animal notes | animal UUID → text, at most `tablet.animal_note_cap` (256) entries | saved on the player, as above; never on the animal |
| rate window | count and window start (game time), per player | server memory only |

```
// Client: the box sends SaveTabletNote(kind SPECIES|ANIMAL, id, text) 20 ticks after the last keystroke and on close.
// Opening a page sends RequestTabletNote(kind, id); the server answers with this player's own text, or none.
onSave(player, kind, id, text):                        // server; any failed check drops the packet and keeps the old note
  rate: at most 5 saves or requests per player per 20 ticks (game time); more are dropped, one log line per minute
  player holds a tablet in either hand
  text: at most 512 characters (code points; the codec also caps the read at 2,048 bytes); every character passes
        vanilla's chat-character test or is a line break (no §, no control characters)
  SPECIES: id is a loaded species this player has `met`;  ANIMAL: id is in this player's park list (B2's rule)
  empty text: delete the note
  new entry at the cap: ANIMAL drops the oldest note whose animal is not in the park list; if there is none, or for
                        SPECIES, refuse and show "Note limit reached"
  store; the change is saved with the player (no packet back)
```
- A note never reaches another player: requests return only the asker's own map. Death and the animal's own data are not touched; the park list shows notes whose UUID is no longer listed under "Former animals" (no death hook, no work while the owner is offline).
- Limits: 512 characters (lead). BoD stores up to 100 pages of 1,024 characters (`NotesPad.java:29`, `78`; `SaveNotesMessage.java:13`). Caps, debounce and rate are Nublar's own; keys `tablet.species_note_cap` (int 1..256), `tablet.animal_note_cap` (int 1..2,048), `tablet.note_saves_per_second` (int 1..20, 5), each clamps.

**Tests.**
- Unit, note checks: 512 characters stored; 513 refused, old note kept; `§` or a control character refused; a line break stored; empty text deletes; a 2,049-byte packet fails to decode.
- GameTest: a species the player has not met and an animal outside its park list are refused; with no tablet in hand, refused; 6 saves in 20 ticks store 5.
- GameTest: players A and B write different notes on the same animal; each reads back only their own; B's request for A's species note returns B's own (none).
- GameTest: notes survive save, reload and the writer's death; the animal dies: its note shows under "Former animals"; at the cap a new animal note drops the oldest former-animal note, and with none to drop it is refused.
- Unit: every catalogue entry of the six species has an event that species can make (Gallimimus has `alarm`, no `warns`); a pack species with `hatch_success` 0 has no `hatch`; the `eats` facts equal the F2.4 resolved diet set of each species (today 8 for the raptor); 75 % fires the tier criterion and not completion.
- Unit: two items with the same path and different namespaces round-trip through save, catalogue sync and delta as two facts.
- GameTest: an observer 20 blocks away facing the eating animal gets `eats` and `met` once; one facing away, one behind a stone wall and one at 40 blocks get nothing; a solo T. rex gives no `group`.
- GameTest: five players arrive one by one at a formed group: five look tests, one `group` grant per player who faces it.
- GameTest: one player earns every fact of the Gallimimus catalogue end to end; progress reaches exactly 1.0, completion fires once and grants "Gallimimus page complete"; a second player's page is unaffected.
- GameTest, on a test diet tag: an item added to the tag gives an `eats` fact after reload, a removed one leaves the catalogue; a player who watches a raptor bite a diet item gains its `eats` fact.
- GameTest: reconnect with no new observation shows the same progress; a reload that reorders, removes and brings back a diet entry keeps a connected client equal to the server; a stale delta after a new catalogue is dropped; churn through 20 removed species keeps at most 8 retired species.

**Cost.** Notes: no per-tick work; one map lookup per save or request; at most (64 + 256) × 512 characters per player on disk, sent only one note at a time. Guide: 0 work in an interval with no event and no notice roll. Per event: tracking players × one set lookup, then distance, look and at most one ray per player who lacks the fact. Per notice roll: one set lookup, and the look test only for a player who lacks `met` or `group`. A test counts events, look tests, rays and grants in an active and an idle interval.

**Must exist first.** The tablet item and screen. For acceptance, the approved animated in-hand model (Art list row). The F2.0, F2.4, F2.5 and F2.6 events above. The D438 prey lists.

**Do not copy.** A per-dragon, per-tick loop over every level player with a timestamp map per pair (`DragonDiscoveryEventHandler.java:25`, `36-54`): Nublar works on events and the existing notice roll only.

### D10. Senses: sight score, hearing ranges, noise investigation
Package: F2.6 (Detection), with species keys for F2.1 and an IDLE behaviour for F2.0. Serves or changes: D162, D15, D165, D63 (served); D112 "detection + I points" and F2.7 hyper intelligence "+15 % detection" (served, kept on top of P22's product); BL F2.6 Detection "chance is 25 to 85 % by distance and activity" (the distance scale is now filled); BL F2.6 Detection last bullet and D262 "a nocturnal or cathemeral animal sees farther at night" (changed: graded darkness); BL F2.6 Detection, Sight bullet "Sneak scales range by 0.8, floor 2 blocks." (removed); BL F2.6 Sight "a cached line of sight" (changed: see-through blocks, N1); P11 (added to: the one-noise glance, N3).
Decided (lead, 2026-12-08):
- P22: base visual chance = D162 activity level × sight score. The light term replaces the fixed night sight-range factor. It removes BL F2.6 Detection: "At night, one sight-range factor comes from the Nocturnal gene: a nocturnal or cathemeral animal sees farther at night, and a diurnal one sees less far." The plan's D112 (+ I points) and F2.7 hyper intelligence (+15 points) stay and are added once, with the result held to 0..100 %.
- Darkness: a cathemeral species (T. rex, Velociraptor, Dilophosaurus, D97) takes 0.4 × (1 − light ÷ 15), a diurnal species 0.8 × (1 − light ÷ 15). The Nocturnal gene shrinks this species term: +50 % halves it, +100 % removes it, linear between 0 and +100 %; a negative value adds nothing (lead, D10 answer). Changes D262 to this graded rule. Sleep and activity windows are not touched here (the FS F2.0 Nocturnal row still moves them).
- N1: an animal sees a player through blocks on a see-through list (block tag); it still cannot walk through them. Sight only: attacks, reach and paths keep vanilla's checks.
- N3: one unexplained noise makes an awake animal glance toward it with the existing head look, no path; two start the P11 walk.
- Sneaking: the D162 sneak level (25 %) stays, and so does the small-target term, which a shorter sneaking player raises by itself. The separate range factor goes: BL F2.6 Detection, Sight bullet, "Sneak scales range by 0.8, floor 2 blocks." The mods' 0.45 crouch term (`F/sense/SightSense.java:25`, `F/sense/SenseTuning.java:17`) is not taken.
- P14, P23: hearing range by sound type × the species hearing value; a moving listener hears less far, down to 40 % at a run; alarm calls are never reduced. Fills the unset hearing radius of BL F2.6 Detection "Sound".
- P11: after more than one unexplained noise from one place, a calm animal of any species walks there, looks around and returns. It never overrides fleeing, fighting, hunting or sleeping. New.
- P15: an optional species blind spot, 0 for all six species, stored and checked but not read by the live score. New species key.
Set without a question:
- Vanilla game events reach 16 blocks at most (P14). Block (18) and fight (24) keep their base ranges; after hearing and motion, any vanilla event is cut to 16. Nublar's own events register at their greatest reach (hearing 2): voice 40, roar 128, call 128, alarm call 128.
Still open:
1. N1 list: which blocks go on `projectnublar:see_through`? Proposal: `projectnublar:electric_fence` (the wires), `projectnublar:low_security_electric_fence_post`, `projectnublar:high_security_electric_fence_post`, `#minecraft:fences`, `#minecraft:fence_gates` and `minecraft:iron_bars`. Glass and glass panes stay off (N1 names fences only). Until confirmed: the builder ships this proposal.
Values the F2.6 task plan must set, per species: `view_cone_degrees`, `follow_range` and `hearing` (unset in all six files). Until then: no angle penalty, sight range = the follow-range attribute the F2.6 sensor already uses, hearing 1.0.

**In game.** A keeper outside a wire fence is seen by the animals inside, which still cannot walk through it. A player who walks toward a Triceratops at noon in the open is noticed far off. At midnight, or in a dark cave, the same player gets much closer; a raptor in the same dark loses half as much, and an animal edited to +100 % Nocturnal loses nothing. Seen from the side, or while swimming, a player is noticed later. Breaking a block 15 blocks behind a resting raptor makes it hear; a Gallimimus that runs hears less than one that stands. One block broken behind a hedge makes nearby animals turn their heads toward it for a moment. A player who digs twice there makes one calm Gallimimus walk over, look and sniff, and walk back. If the player is there, the herd's normal startle and alarm follow.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| noise slot | (pos BlockPos, count int 0..`noise_count_cap`, lastHeard long game time) or empty | field on the animal, not saved; one slot per animal; stale (older than `noise_forget_ticks`) on every read counts as empty |
| investigation | (origin Vec3, dest BlockPos, heard long, claim id, lookUntil long or unset, phase OUT / LOOK / BACK) | fields on the InvestigateNoise behaviour, not saved |
| `INVESTIGATE_COOLDOWN` | unit | server memory, expiry `investigate_cooldown_ticks` |
| explained place | (pos, until long game time) or empty | field on the animal, not saved |
| `DinoGroup.investigation` | (member UUID, place, claim id, until long) or empty | group field, not saved: one claim per group |
| `DinoGroup.handled` | ring of `handled_places` (place, until long) | group field, not saved |
| `behaviour.view_cone_degrees`, `follow_range` | planned keys (SR) | species JSON, unset in all six files |
| `behaviour.hearing` | double 0..2 | species JSON, new, optional |
| `projectnublar:see_through` | block tag | data pack; proposal in Still open 1 |
| sight cache | (target id, game tick, result) per observer, up to `sight_cache_size` entries | field on the animal, not saved |
| `behaviour.blind_spot_degrees` | double, ≥ 0 | species JSON, new, optional, 0 in all six files, not read by the score |
Nothing is synced.

**Update.**
```
// 1. Visual sample. visual(o, t): o's view of target t at the current tick -> (los, score, reason).
//    reason OK | OUT_OF_RANGE | NO_LOS | SCORE_NONPOSITIVE. Pure: no roll, no log, no memory write.
//    It does not test sleep: callers do, so a sleeping animal never sees.
R = sight range (follow range × existing factors: weather, aggressive mood 1.5 (D102), aggression gene
    0.85..1.15 (P24; D5 row 2, `genes.aggression.notice_range_spread`)); no sneak factor
d = eye-to-eye distance; if d > R: OUT_OF_RANGE
if not sightRay(o, t) (part 1a; cached per pair per tick): NO_LOS
off = angle between o's head look and t's eyes; outer = view_cone / 2, inner = outer × inner_cone_share
angle = 0 if no view cone; else 0 if off < inner; else 1 if off >= outer; else (off − inner) / (outer − inner)
        // inner = outer gives a step at outer, with no division
small = 0.3 × (1 − min(1, w × h / 1.08))                                         // w, h = target box
water = 0.35 if the target is in water
light = block-and-sky light at the target's block after night darkening (Level.getMaxLocalRawBrightness)
k     = species term (0.4 cathemeral, D97; else 0.8) × (1 − clamp(n, 0, 1)), n = o's Nocturnal gene fraction
score = 1 − d / R − angle − small − water − k × (1 − light / 15)                 // blind spot not read (P15)
reason = OK if score > 0, else SCORE_NONPOSITIVE
sees(o, t) = o awake and visual(o, t).reason == OK. D1 calls sees() (visual() plus the awake check) for presence,
lastSeen and witnesses at the tick it needs, so a sleeping animal neither sights nor witnesses; this changes no roll timer and writes no Debug Stick line.

// 1a. sightRay(o, t): one walk of the blocks between the eyes (vanilla BlockGetter.traverseBlocks),
//     no second ray. Per block: chunk not loaded -> blocked. In `projectnublar:see_through` -> passes,
//     passed += 1; passed > see_through_max_blocks -> blocked. Else its collider shape (as vanilla's
//     LivingEntity.hasLineOfSight, ClipContext.Block.COLLIDER, no fluid) hit by the segment -> blocked.
//     End reached -> clear. The result is kept for (t, this tick); a second ask in the tick reads it.
//     Attack, reach and path checks never call it: they keep vanilla's line of sight and collision.

// 2. Awareness roll (BL F2.6: one per episode, every 200 ticks; every 20 inside 2 × personal space;
//    first due phased by id). o awake, player in follow range:
v = visual(o, player); base = D162 level × v.score if v.reason == OK, else 0       // P22
final = 0 if base == 0, else clamp(base + I / 100 + (0.15 if o carries hyper intelligence), 0, 1)
//    I = the D112 intelligence rating (D4 rating reader). A heard player event (part 3) uses the same
//    final with base = its D162 level. Noticed if a draw < final.
Debug Stick, per actual roll only: reason, base, final, result.
Thermal detection (F2.7) stays its own channel behind walls, by F2.7's range and rule: it makes no visual
sample, and D1 never counts it as sight.

// 3. Hearing. The F2.6 VibrationSystem listener (species event tag, 40-tick cooldown, BL F2.6). The test
//    runs in the User's canReceiveVibration, before vanilla's occlusion ray:
range = base(type) × min(hearing, 2) × move; then min(range, 16) for a vanilla event; min(range, 128)
move  = 1 − 0.6 × min(1, own horizontal speed / 0.25); 1 for `projectnublar:alarm_call` only
heard if range > 0 and distance <= range (distance between block positions, vanilla's measure)
Listener radius = the largest range this animal can have (<= 128). Vanilla picks sections by the event's
radius and filters by the listener's radius (GameEventDispatcher.post, EuclideanGameEventListenerRegistry.
getPostableListenerPosition), so the 16 cut above is what holds the limit.
Vanilla ignore_vibrations_sneaking stays: a sneaking player's steps are silent (VibrationSystem.isValidVibration).
A heard alarm call is a sound only. The alarm reaction stays F2.5's: the herd alarm in the group, and
other herbivore species within 8 blocks (D63); a hurt member's panic box is unchanged.

// 4. Noise investigation (P11) and glance (N3). Note: on each heard event that is unexplained, meaning its source is not
//    in the animal's visible list, not its own group, parent or young, and not inside its explained place
//    or a live place of DinoGroup.handled.
if slot stale or empty or dist(pos, slot.pos) > place_radius: slot = (pos, 1, now)
else slot.count = min(cap, count + 1); slot.lastHeard = now
glance (N3), on the same note: if o is awake, its activity is IDLE and no behaviour holds LOOK_TARGET:
  g = round(40 × (1 − distance / range)); if g >= 6: LOOK_TARGET = the noise position, expiry g ticks.
  // The F2.3 head look layer turns the head; no path, no clip, no packet beyond vanilla's head rotation.
  // A higher activity, or any behaviour that sets LOOK_TARGET, replaces it at once.
// Behaviour InvestigateNoise: IDLE activity (rung 9), tried before the idle pool. AVOID, FIGHT, HUNT,
// FEED, REST, HERD_TRAVEL, BREED and SOCIAL always win; a higher activity that starts stops it.
start if: slot not stale, count >= 2, not explained, stress band calm, no INVESTIGATE_COOLDOWN, and
          DinoGroup.investigation empty, expired or held by a member no longer loaded
  snapshot origin = own position, dest = slot.pos, heard = slot.lastHeard; clear slot
  claim DinoGroup.investigation = (self, dest, new claim id, now + investigate_max_ticks); runFor the same
OUT:  one path to dest (ai.path_budget_per_tick; a denial retries next tick), at the idle wander speed.
      No path, or a path that ends more than 3 blocks from dest: stop.
      Within 3 blocks: lookUntil = now + investigate_look_ticks; idle-pool look and sniff acts (a missing
      clip drops out; with none, the animal stands)
LOOK: at lookUntil: DinoGroup.handled += (dest, now + explained_ticks); explained place = same; phase BACK
BACK: one path to origin through the same budget (a herd member: the existing walk back into the herd area)
stop (any reason: done, preempted, no path, runFor end, death or unload): release the claim if its id is
      still ours; INVESTIGATE_COOLDOWN. Another member reads `handled` at its own start: no herd scan.
// A hidden player found on the way is handled by the existing rules: detection roll, the P3 startle,
// the herd alarm (D63) and the species answer (flee, warn, stand).
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| distance term | 1 − d / R | score | Far players are noticed less | `F/sense/SightSense.java:19-21, 57-59` |
| inner cone | 0.8 × outer half-angle | degrees | Full sight inside it | Nublar's own: one key gives both cones, at FAUNA's least ratio 1.25 (`F/sense/SenseTuning.java:10`, `F/sense/SightSense.java:77-79`) |
| angle penalty | 0 → 1, linear; 0 with no cone | score | Side and rear approaches are noticed later | `F/sense/SightSense.java:61-75` (edge cases tested before the division), `F/sense/SenseTuning.java:11` |
| small target | up to 0.3, reference 1.08 (blocks²) | score | Small or crouched bodies are noticed later | `F/sense/SightSense.java:107-110`, `F/sense/SenseTuning.java:18-19` |
| water | 0.35 | score | A swimmer is noticed later | `F/sense/SightSense.java:24`, `F/sense/SenseTuning.java:16` |
| darkness | k × (1 − light/15); k = 0.4 cathemeral or 0.8 diurnal, × (1 − Nocturnal fraction, 0..1) | score | At night outdoors (light 4) a Triceratops loses 0.587 of its score, a raptor 0.293 | 0.8: `F/sense/SightSense.java:98-105`, `F/sense/SenseTuning.java:14-15`; grades: lead P22 and the D10 answer. FAUNA reads raw sky light (`LA/body/WorldSense.java:448`), so its term does not darken at night outdoors; Nublar uses the darkened light |
| see-through cap | 8 | tagged blocks per ray | A double fence line still lets sight through; a thick hedge of bars does not | Nublar's own count of blocks; FAUNA allows 8 casts, so at most 7 fence or gate blocks per ray (`LA/body/WorldSense.java:101-126`) |
| glance | round(40 × (1 − d/range)) ticks, none below 6 | ticks | A close sound gets a 2-second look, a faint one none | `LA/chassis/FaunaBase.java:1945-1956`, strength `F/sense/HearingSense.java:25-28` |
| seen line | score > 0 | | No notice at 0 or below | `F/sense/SightSense.java:53-55`, `F/sense/SenseTuning.java:9` |
| final chance | base + I points + 15 points (hyper intelligence), 0..100 %; 0 if the visual gate fails | | Clever animals notice more often | plan D112, BL F2.6 "Hyper intelligence: +15 % detection" (read as points, like I) |
| type ranges | eat 6; step, swim 12; block 18; voice 20; fight 24; roar 64; long call 128 | blocks | How far each sound carries | `F/sense/SenseTuning.java:21-38`; lead P14 |
| vanilla event limit | 16 | blocks, after hearing and motion | Block, fight, step and eat sounds stop at 16 | `GameEvent.DEFAULT_NOTIFICATION_RADIUS` (Minecraft 26.2); lead P14 |
| hearing cap | 2.0 | × | Keenest ear | `F/sense/SenseTuning.java:39`, `F/sense/HearingSense.java:17` |
| moving listener | 1 − 0.6 × min(1, speed / 0.25) | × | 40 % at 0.25 blocks/tick or faster | `F/sense/HearingSense.java:14, 30-32`, `F/sense/SenseTuning.java:45` |
| alarm exception | ×1 | | Alarm calls carry while running | lead P14 (FAUNA reduces every kind) |
| place_radius; noise_forget_ticks | 4; 200 | blocks; ticks | What counts as "one place"; when a lone noise is forgotten | Nublar's own (FAUNA keeps one point and counts all unknown sounds, decaying 0.025 per tick after 100 quiet ticks, `F/know/Noises.java:47-82`) |
| trigger | count ≥ 2 | noises | "More than one" | lead P11; FAUNA bids 0.2 × bravery × sqrt((n − 1)/19), 0 at n ≤ 1 (`F/drive/NoiseDrive.java:26-38`) |
| look; cooldown; explained; handled places | 60; 1,200; 600; 4 | ticks; ticks; ticks; places per group | How long it looks, how soon again, how long a checked place is ignored | Nublar's own (FAUNA forgets a checked place after 100 quiet ticks there, `F/know/Noises.java:47-64`) |
| investigate_max_ticks | 800 | ticks | Claim and behaviour lifetime: out, look and back | Nublar's own; the SmartBrainLib behaviour default (60 ticks, `ExtendedBehaviour` runtimeProvider) is too short |
| blind spot | 0.9 × (1 − off/b), b ≤ 0.6 × inner | score | Stored, not read in Beta | `F/sense/SightSense.java:81-96`, `F/sense/SenseTuning.java:12-13` |

**Data and config keys.**
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| species `behaviour.hearing` | double | 0..2 | 1.0 when absent | finite, in range, else the file fails (D436) |
| species `behaviour.blind_spot_degrees` | double | 0..0.6 × inner half-angle | 0 (all six) | > 0 needs `view_cone_degrees`; out of range fails the file |
| `detection.inner_cone_share` | double | 0.1..1 | 0.8 | clamp |
| `detection.small_penalty`, `.water_penalty` | double | 0..1 | 0.3, 0.35 | clamp |
| `detection.dark_penalty.<diurnal,cathemeral>` | double | 0..1 | 0.8, 0.4 | clamp |
| `detection.see_through_max_blocks`, `.sight_cache_size` | int | 0..16, 4..64 | 8, 16 | clamp; 0 turns see-through off |
| `detection.glance_max_ticks`, `.glance_min_ticks` | int | 0..200, 0..200 | 40, 6 | clamp; min > max gives no glance, one log line |
| `detection.hyper_intelligence_points` | double | 0..1 | 0.15 | clamp |
| `detection.hearing_range.<eat,step,block,voice,fight,roar,long_call>` | double | 0..128 | 6, 12, 18, 20, 24, 64, 128 | clamp; base × 2 above a Nublar event's registered radius is cut to it, one log line |
| `detection.vanilla_event_max_blocks` | int | 1..16 | 16 | clamp |
| `detection.hearing_move_floor`, `.hearing_move_speed` | double | 0..1, 0.01..1 | 0.4, 0.25 | clamp |
| `detection.noise_place_radius`, `.noise_forget_ticks`, `.noise_count_cap` | double, int, int | 1..16, 20..2400, 2..20 | 4, 200, 20 | clamp |
| `detection.investigate_look_ticks`, `.investigate_cooldown_ticks`, `.explained_ticks`, `.investigate_max_ticks`, `.handled_places` | int | 20..200, 200..24000, 0..6000, 200..2400, 1..16 | 60, 1200, 600, 800, 4 | clamp; max_ticks raised to look_ticks + 100 if below, one log line |

Sound types to events (the species event tag lists them): eat = `eat`, `drink`; step = `step`, `swim`, `splash`, `hit_ground`; block = `block_place`, `block_destroy`, `fluid_place`, `fluid_pickup`; fight = `entity_damage`, `projectile_shoot`; voice = `projectnublar:voice` (speak, growl, hiss, snort); roar = `projectnublar:roar` (threaten); long call = `projectnublar:call` (gather, contact) and `projectnublar:alarm_call` (warn). The F2.5 calls are these events (BL F2.5 "Calls and alarms"). The alarm has its own event id, which vanilla keeps through delivery (`VibrationInfo`), so a listener can tell it from other calls. Nublar's events register with notification radius 40, 128, 128 and 128.

**Tests.**
- Unit, `SightScore`: a standing player at d = R/2, on axis, light 15, dry gives 0.5; in water 0.15; a crawling player (0.6 × 0.6) loses 0.2. At light 0 the darkness term for a Triceratops is 0.8 at Nocturnal 0, 0.4 at +50 %, 0 at +100 % and 0.8 at −50 %; for a Velociraptor 0.4 at 0 and 0.2 at +50 %. Score ≤ 0 gives SCORE_NONPOSITIVE.
- Unit, cone (120° cone: outer 60°, inner 48°): 47.9° gives 0, 54° gives 0.5, 59.9° gives 0.99, 60° gives 1. With `inner_cone_share` 1: 59.9° gives 0, 60° gives 1, no division. With no cone: 0 at 170°.
- Unit, chance: with I = 0 and no hyper intelligence, final = base at each D162 level. A raptor (I 8.05, hyper intelligence) with base 0.2 gives 0.4305; with base 0.9 gives 1.0. The same raptor with NO_LOS, OUT_OF_RANGE or SCORE_NONPOSITIVE (a dark player) gives 0. The Debug Stick line shows base and final.
- Unit, visual sample: positive geometry with a draw above final gives no notice while sees() is true. A player behind a wall gives NO_LOS and sees() false for a thermal raptor too. A sleeping observer gives sees() false. A D1 call to visual() leaves the roll due time and the Debug Stick log unchanged.
- Unit: the same player at noon and at midnight in open ground (a GameTest sets the time): a Triceratops' score drops by 0.587, a Velociraptor's by 0.293, and R is the same at both times (the old factor is gone).
- Unit: a sneaking player and a standing one at the same spot give the same R; the sneaking box (0.6 × 1.5) adds 0.05 to the small-target term.
- Unit, hearing: `block_destroy` with hearing 1, standing: heard at 16 blocks, not at 17; with hearing 0.5: heard at 9, not at 10; moving at 0.25: heard at 7, not at 8 (18 × 0.4 = 7.2). Hearing 2: `step` to 16 only, `projectnublar:voice` at 40, `projectnublar:roar` at 128. Hearing 0 hears nothing. Hearing 2.5 in a file fails the file.
- GameTest, hearing: a listener of radius 128 next to a section boundary, a `block_destroy` 20 blocks away in a visited section: not heard. A running Gallimimus at 60 blocks hears `projectnublar:alarm_call` and not `projectnublar:call` (gather). A Triceratops that hears a Gallimimus alarm call 20 blocks away gets no D63 reaction; at 6 blocks it does.
- GameTest: a sneaking player's steps 4 blocks behind a Triceratops are not heard; walking steps are.
- GameTest (N1): a player 6 blocks from a raptor behind one line of tagged fence gives OK; behind a stone wall NO_LOS; behind 9 tagged blocks on the ray NO_LOS, behind 8 OK. A player behind the fence inside attack reach is seen, but the raptor gets no hit and no path through. With the fence block removed from the tag, NO_LOS. The ray reads each block once (block reads counted ≤ blocks on the segment).
- GameTest (N3): one `block_destroy` 6 blocks from an idle, awake Gallimimus: LOOK_TARGET is the noise for round(40 × (1 − 6/16)) = 25 ticks, its head yaw turns toward it, and it makes no path. The same at 15 blocks: 3 ticks, below 6, no glance. A sleeping one, one in FEED and one in AVOID: LOOK_TARGET unchanged. A second break from the same place starts the walk (P11).
- Unit, `BlindSpot`: a file with b = 20° and a 120° cone loads, and its score and final chance equal those of b = 0 at 0°, 10° and 30°. A file with b > 0 and no view cone fails; b above 0.6 × inner fails.
- GameTest (P11), fixed seed: a player hidden behind a wall breaks two blocks 60 ticks apart (beyond the 40-tick listener cooldown), 10 blocks from a calm Gallimimus herd. First required: two accepted distinct events at one member, one group claim, one outbound path search, arrival within 3 blocks, a look of 60 ticks, one return path search (counted apart) and arrival within 2 blocks of the origin. Then: no other member leaves for the same noises, and a third break there inside 600 ticks moves nobody. One break alone moves nobody. A stressed animal, a sleeping one and a hungry hunter do not go.
- GameTest (P11, edges): two breaks 24 blocks away (follow range 32 in the test) give a real outward trip. Breaks inside a sealed box: the path fails, the claim is released, the cooldown is set, nobody walks. The investigator is put into REST mid-walk: the behaviour stops, the claim is released, and the cooldown is set.
- GameTest: the investigator meets the hidden player: the P3 startle and the herd alarm fire, and the herd flees (D2).
- GameTest at 100: 100 Gallimimus in one herd; 20 pairs of breaks from one place. First required: at least one completed investigation (departure and return). Then: investigators ≤ 1 at any tick; per event, range tests ≤ 100; noise slots ≤ 1 per animal; path searches = 2 per investigation. Reported apart: listeners per event, and range tests in one tick when all 100 send `projectnublar:call` on one tick.

**Cost.** Sight: one sample per awareness roll or D1 read (a few multiplications and one light read); the line of sight comes from vanilla's per-tick sight cache, so a pair costs at most one ray per tick. Hearing: per event, vanilla visits the chunk columns and section rows that intersect a cube of the event's radius (radius 16: up to 3 × 3 columns; radius 128: up to 17 × 17 columns, each up to 17 rows) and offers the event to each listener there. Each offer is O(1) before our range test; only a heard event costs vanilla's occlusion test (up to 6 block-line rays, usually 1), and a listener with a vibration in flight drops every offer at the first check. 100 animals in one herd: one event heard by all costs 100 range tests and 100 slot updates. If each of 100 animals calls once per 1,200 ticks (F2.5 sets the real timing), that is about 0.08 calls per tick on average, but 10,000 range tests per calling cycle; a same-tick burst of 100 calls costs 10,000 range tests in one tick. See-through: the sight ray walks the same blocks as vanilla's ray, with one tag lookup per block; the cache keeps it at one ray per pair per tick, so 100 animals each sampling one player cost 100 rays, not 800. Glance: one memory write per heard noise per listener. Investigation: one claim per group, so 2 path searches per checked place, not 200.

**Do not copy.**
- FAUNA's darkness reads raw sky light, so at night in the open it adds nothing (`LA/body/WorldSense.java:448`). Here the darkened light is used, which the lead's night rule needs.
- FAUNA restarts a full ray after each fence it passes (`LA/body/WorldSense.java:101-126`), up to 8 rays per sample. Here one walk of the blocks counts the tagged ones.
- FAUNA's mystery count is a single counter for every unknown sound from anywhere (`F/know/Noises.java:47-59`). Here only noises from one place within 4 blocks add up, as P11 says.
- FAUNA forgets a checked place after 100 quiet ticks there (`F/know/Noises.java:47-64`). It scales other same-species sounds by 0.1, except call, roar and vocal (`F/sense/HearingSense.java:12-18`). Nublar uses its own group and parent relation to decide whether a noise is unexplained.

### D11. Giving, releasing and free roaming
Package: F2.6 (taming commands), with F2.5 part A (`JoinGroup`, `GroupManager`). Serves: D163, D286, D488, D493; uses D1's rows and D12's downed state. Decided (lead, 2026-12-08):
- P17: an owner can give a tamed animal to a nearby player, or release it. Input: sneak and use an empty hand on the animal to arm; a plain use switches between give and release; a second sneak-use within 100 ticks confirms. Changes D496's input: owner sneak-use on the animal and plain use while armed are reserved here; the F2.6 task plan binds "go there" to a distinct block-target input.
- N7: a fifth order, "roam free": the animal lives with its herd as an untamed member would and keeps its owner; any other order can be given again (part F). Changes D496 (four orders) and the F2.5 rule "tamed animals stay out of groups" (`JoinGroup.canBeGrouped`).
Still open:
1. The bond breaks on hunger or stress (BL F2.6). A roaming animal with no herd gets the "alone" stress cause (D271) like a wild one, so a lone roamer can lose its bond. Keep that, or exempt a roaming animal from the stress break? Until answered: the rule applies unchanged (recommended: it makes "roam free" a choice the keeper must watch).
2. Eggs and young of a roaming tame that breeds with its herd: wild, or owned by its owner? Until answered: the existing nest rules, young are untamed hatchlings (D17).

**In game.** The owner sneaks and right-clicks its tamed raptor with an empty hand. The action bar says "Give Rex to Alex? Sneak-use again to confirm · use to switch to Release". A second sneak-use within 5 s hands the raptor over: it stays where it stands, Alex sees "Sam gave you Rex", and Sam's clicks now do nothing. Release works the same way and the raptor is wild again. A plain right-click past "go there" sets "Roam free": a tamed Gallimimus walks to the nearest herd, grazes, travels and sleeps with it and flees with it, and stays Sam's; one more right-click and it follows Sam again.

**Assumptions.** (1) Owner plain use with an empty hand cycles the order (BL F2.6), now follow → stay → defend → go there → roam free → follow (roam free last: the four existing orders keep their places); sneak + empty hand is free on a dinosaur (sneak-click is the project's secondary action, as on generators and voltage signs). (2) Nothing existing can carry a recipient choice except the nearest player: no new item, no new screen, no new packet.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `pendingTransfer` | (owner UUID, action GIVE or RELEASE, recipient UUID or none, armTick, expiry = armTick + confirm_ticks) | server memory on the animal, not saved; cleared on confirm, expiry, owner change, collapse, unload |
| `lastTransfer` | long game time, `NEVER` (Long.MIN_VALUE) until the first transfer | saved on the animal |
| `lastOwnerUse` | (player UUID, game time) | server memory on the animal, not saved |
| owner UUID, tame flag, command, stay spot, defend and go-there targets | existing (BL F2.6); command gains ROAM_FREE (one more value of the same synced byte) | existing |

**Update.**
```
A. Interaction filter (vanilla entity interaction, server side: the server resolves the sender, checks reach
   and routes one hand per message). Only a MAIN_HAND message with an empty main hand counts; one per
   player per animal per tick (lastOwnerUse); a second message in that tick is consumed and does nothing.
   Not the owner, or the animal is downed (D12) → PASS for sneak-use (feeding and other uses unchanged).
B. Sneak-use by the owner:
   pending valid = owner == sender and now <= expiry
   no valid pending: arm. recipient = nearest player p != owner, same level, not spectator, alive, within
     transfer.recipient_range (8) of the owner. action = GIVE if a recipient exists, else RELEASE.
     pendingTransfer = (owner, action, recipient, now, now + confirm_ticks); action bar to owner.
   valid pending and now > armTick: confirm. Check now: sender is the owner, main hand empty, the animal
     within reach (vanilla), not downed, lastTransfer == NEVER or now - lastTransfer >= cooldown_ticks;
     GIVE: the armed recipient online, same level, not spectator, alive, within recipient_range of the
     owner. Any failure: clear pending, failure message, nothing changes. Else act (C) once, clear pending.
C. Plain use by the owner while a pending transfer is valid: switch GIVE <-> RELEASE (GIVE only if a
   recipient is found now) and update the action bar; armTick and expiry stay. No valid pending: the order
   cycle as today.
D. Act: one server ownership transition, in one tick.
   both: stop navigation; clear ATTACK_TARGET, defend target, go-there target, follow pause, pendingTransfer;
     the old owner's later command packets fail the existing owner check (BL F2.6). The animal-wide
     feed cooldown is kept. lastTransfer = now. The existing owner, tame and command sync send once.
   GIVE: owner = recipient, tame flag stays; command = STAY, stay spot = the current block.
     D1: the recipient's row is materialised (made with trustStamp = now if new) and set to trust = the tame
     threshold, fear and familiarity kept; the old owner's row materialised, trust 0, fear and familiarity
     kept, now an ordinary row; then D1's optional-row cap runs. No D493 grant.
   RELEASE: owner = none, tame flag cleared, command none, stay spot cleared; the animal is wild, as an
     untamed hatchling is (D17). D1: the old owner's row trust 0; every other row clamped to at most
     threshold − 1, so only a later qualifying gain (D1 awardTrust) can tame it again.
E. Advancement (D493 "first tamed"): only from D1 awardTrust, when that player's own qualifying gain takes a
   wild animal across the threshold. Never on a gift, a release, a load or a read of a stored balance.
F. Roam free (N7). Set by the order cycle (plain use, owner check and one-per-tick guard as in A; a valid
   pending transfer takes plain use first, C). Entering ROAM_FREE: clear the stay spot, defend target,
   go-there target, follow pause and ATTACK_TARGET copied from the owner; stop navigation. Owner UUID and
   tame flag stay.
   Herd: JoinGroup.canBeGrouped(d) = alive, adult, species canFormGroup, and (!tame or command == ROAM_FREE).
   So it joins the nearest group of its species with room within 24 + 2 × body width, scanned every 40
   ticks while groupless; with none, it forms a group with the nearest groupless animal of its species;
   with none, it lives groupless (short wander, as F2.0 allows groupless animals). It may lead or merge by
   dominance like any member. The stay block on HERD_TRAVEL, SOCIAL and BREED and FOLLOW do not apply: the
   activity ladder runs as for a wild animal (graze, travel, rest, flee, alarms, fights, hunts).
   Kept while roaming: owner safety (D1 part G; the owner is exempt while stress < stress_threshold),
   owner-only feeding while downed and the collapse rule (D12; stand-up keeps ROAM_FREE), give and release
   (A to D), the hunger and stress bond break (open 1). D1 presence trust runs for every player as before.
   Leaving ROAM_FREE (any other order, a GIVE, which sets STAY): GroupManager.leave(d) in the same tick (the
   existing leave path re-picks a leader), then the new order as today. RELEASE: it stays in its group as a
   wild member. Owner logout or another dimension: nothing changes; it keeps roaming and its owner. Load:
   ROAM_FREE is saved with the command; JoinGroup runs again.
   Owner's hover box (D6 reason line, owner only, priority of ORDER_PAUSED): "Roaming free with its herd"
   while in a group, else "Roaming free, no herd near". Action bar on the cycle: "{animal}: roam free".
```

**Messages (action bar, translation keys).**
| When | To | Text |
| --- | --- | --- |
| Order set to roam free | owner | "{animal}: roam free" |
| Armed GIVE | owner | "Give {animal} to {player}? Sneak-use again to confirm · use to switch to Release" |
| Armed RELEASE | owner | "Release {animal}? Sneak-use again to confirm · use to switch" (no recipient: "No player near to give to") |
| Given | owner / recipient | "You gave {animal} to {player}" / "{owner} gave you {animal}" |
| Released | owner | "{animal} is wild again" |
| Failed | owner | "{player} is too far away" / "{player} left" / "Wait before passing {animal} on again" / "Not your animal any more" / "Not while it is down" |

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Recipient range | 8 | blocks from the owner | "Standing nearby" | Nublar's own (the mod: 20 blocks between players, GiveDragonMessage.java:40) |
| Confirm window | 100 | ticks from arming, never extended | A stray click never gives an animal away | P17 |
| Transfer cooldown | 1,200 | ticks per animal | No ping-pong of one animal | Nublar's own |
| Owner to animal | vanilla interaction reach | blocks | The owner stands at the animal | the mod: 12 blocks (ReleaseDragonMessage.java:14, 42-46) |
| Herd join scan for a roamer | 24 + 2 × body width; every 40 ticks groupless, 200 as a leader | blocks, ticks | How soon a roamer finds a herd | Nublar's existing `JoinGroup` (JoinGroup.java:39, 43, 71) |
| New owner trust, old owner trust, others on release | tame threshold, 0, ≤ threshold − 1 | trust | Release alone never re-tames | Nublar's own |

**Data and config keys.** No species key. TOML, server; out-of-range values clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `transfer.recipient_range` | double | 2..32 | 8 |
| `transfer.confirm_ticks` | int | 20..400 | 100 |
| `transfer.cooldown_ticks` | int | 0..24,000 | 1,200 |

**Tests.**
- GameTest: owner A sneak-uses its tame raptor with player B at 5 blocks → armed GIVE to B; a second sneak-use 10 ticks later → owner B, tame, command STAY at the block, navigation stopped, targets cleared, B's D1 trust at the threshold with trustStamp now, A's row trust 0 with fear and familiarity unchanged; both messages sent; no D493 grant to B.
- GameTest: two MAIN_HAND sneak-use messages in the arming tick → armed only; an OFF_HAND message → nothing.
- GameTest: arm at 0, plain use at 99 (switch to RELEASE), sneak-use at 101 → nothing transferred, it arms anew.
- GameTest, stale: B walks to 9 blocks before the confirm → "too far", owner unchanged, pending cleared.
- GameTest, replay: after the gift, A's sneak-use, plain use and command packet do nothing; the animal never targets B and no longer copies A's attacker in defend mode.
- GameTest, other dimension: B in the Nether at the same coordinates → not armed as recipient (RELEASE offered); B leaves for the Nether between arm and confirm → "left", owner unchanged. A spectator at 3 blocks is never the recipient.
- GameTest, cooldown: B gives the animal back to A within 1,200 ticks → "Wait before passing…"; after 1,200 ticks it works. A new world at game time 100 can transfer (lastTransfer NEVER).
- GameTest, D12 switch on: a downed raptor → sneak-use does not arm; a pending transfer is cleared at the collapse.
- GameTest, release then re-tame: A gives to B, B releases → wild, tame flag off, command, stay spot and targets cleared, B's trust 0; player C at the threshold cap before the release is now at threshold − 1; save and reload → still wild; C's next calm minute (+1) tames it to C and grants C "first tamed"; player D who already holds it is granted nothing on taming another; B got no grant from the gift.
- GameTest: plain use with nothing armed cycles follow → stay → defend → go there → roam free → follow; a sneak-use with nothing armed arms a transfer and leaves the order; with a transfer armed, plain use switches give and release and leaves the order; setting a go-there destination with the F2.6 block-target input arms no transfer. A non-owner's plain use changes nothing.
- GameTest, roam: a tamed Gallimimus on stay, with a defend target and a go-there target, set to roam free → stay spot and both targets cleared, owner and tame flag kept; a wild herd of 5 at 20 blocks → it is a member within 40 ticks (+ phase), travels on the herd's next journey, flees with it on an alarm, rests with it at night.
- GameTest, roam alone: no herd within range → groupless, short wander, owner kept; a second roaming tame of its species comes near → the two form a group. A herd at group_max → not joined.
- GameTest, leave: a roaming leader of a herd of 6 set to follow → out of the group in the same tick, the herd has a new leader, it follows the owner. GIVE from roam → STAY at its block, out of the group; RELEASE from roam → wild, still a member.
- GameTest, owner rules while roaming: the owner walks into its personal space unwarned, a stranger is warned; D12 switch on: downed while roaming, the owner's food is eaten, a stranger's is not; it stands up roaming and back in its group.
- GameTest, logout: the owner logs out for 24,000 ticks → still a member, owner UUID unchanged; after login, one plain use → follow. `/projectnublar debug roundtrip` keeps ROAM_FREE and it rejoins its herd.
- GameTest: `/projectnublar debug roundtrip` after a gift keeps the new owner and lastTransfer; a pending transfer is not saved.

**Cost.** Event only: one nearest-player search over the level's player list on arm, one re-check on confirm. Roam free: a roaming tame costs what a wild member costs (one JoinGroup scan per 40 ticks while groupless, per 200 as a leader, none as a follower), so 100 roaming tames add nothing a wild herd of 100 does not. No packet beyond the existing owner, tame and command sync.

**Do not copy.**
- The mod's free order only scores the command drive at zero (CommandDrive.java:24-25, Order.java:3-6): here roam free also re-opens herd membership through the existing `JoinGroup`, and leaving it removes the animal from its group in the same tick.
- The mod sends a dragon id for release and dragon and recipient ids for give, and checks ownership and the 12-block and 20-block ranges in separate places (GiveDragonMessage.java:18-29, 32-41; ReleaseDragonMessage.java:14-32, 42-46): here the animal and owner come from a server-validated vanilla interaction, the recipient is chosen on the server, and the one-use-per-tick guard covers repeated interaction messages.

### D12. Collapse and recovery for a tamed animal
Package: F2.6 (taming, server switches). Serves or changes: D104, D523, D496, D467, D156 and F3.3 live bait keep their rules, as stated below.
Decided (lead, 2026-12-08), P18: a server switch, off by default, makes a tamed animal collapse and recover instead of dying. Extends D29 with an off-by-default tamed-collapse switch. An eligible collapse pre-empts a D535 killing hit. Actual deaths still use D535. D524 is written only through the normal end of a real fight. With the switch off nothing below runs.

**In game.** With the switch on, a tamed Velociraptor that takes a killing bite falls and stays down. Nothing it fights or hunts goes on attacking it, and it drops nothing. After about two minutes it stands up weak and goes back to its owner's order. Within one in-game day after that, a killing blow kills it as today. Hunger, thirst, lava, falls and its owner can still kill it.

**The one outcome of a lethal hit.** The decision sits in the animal's own `die(source)`. Vanilla 26.2 calls it only after armour and absorption (`actuallyHurt`) and after a failed totem check, with health at or below 0 (`LivingEntity.hurtServer:1242-1249`). There, before any kill credit, XP, loot, carcass or swallow, it decides once. Vanilla plays the death sound just before `die` (line 1245), so `getDeathSound()` returns the hurt sound when the hit in progress (stored by the animal's `hurtServer` override for that call) will collapse it.
```
die(source):
  if downed: realDeath(source); return                     // a hit that may still kill a downed animal (below)
  if switch && tamed && !liveBait && now >= collapseCooldownUntil && qualifies(source):
    collapse(source); return                               // no super.die: no credit, XP, loot, carcass, swallow
  realDeath(source)                                         // vanilla death, then D535 or carcass as decided
qualifies(source): source.getEntity() (the shooter for a projectile) is a living attacker that is not the owner,
                   and the damage type does not bypass invulnerability (/kill, the void)
```
- Every other death is a real death: hunger and thirst damage (D104), fall, fire, lava, drowning, suffocation, the owner's blow, `/kill`. Effect damage follows vanilla lethality: Poison stops at 1 health (26.2 `PoisonMobEffect`), Wither can kill.
- The attacker reads the result from the victim: a hunter's killing-hit code (D535 swallow, the kill feed) runs only when the victim is dead after the hit. A collapse leaves it alive at 1 health, so nothing is swallowed and nothing is eaten. A real death, also during the cooldown, follows D535 if the victim is small enough and ordinary death otherwise.

**State.**

| Field | Type and range | Lives where |
| --- | --- | --- |
| `downUntil` | long, game time; 0 = standing | saved on the animal |
| `collapseCooldownUntil` | long, game time = `downUntil` + cooldown, set at the collapse | saved |
| downed flag | boolean | synced entity data, on change |
| downed lock | transient speed modifier `projectnublar:downed` (× 0) | rebuilt from `downUntil` |
| `DOWNED` | brain memory, present while down | server memory, rebuilt from `downUntil` |

**Update.**
```
collapse(source):
  setHealth(1); downUntil = now + downTicks; collapseCooldownUntil = downUntil + cooldownTicks
  enterDowned()
  // fights and hunts: an opposing FIGHT behaviour ends through its normal end, which writes D524 once;
  // a hunt-only or shooter-only collapse writes no D524 result. A hunter clears only this hunt's target,
  // gains no food, and writes no failed-target entry (that stays for reach failure and the D389 watchdog).
enterDowned(): DOWNED set; downed lock added; downed flag true; stop navigation; clear its own targets;
               pose: the active model's done `rest` clip held on its last frame, else no clip (stationary idle pose)

// While down: every activity except CORE needs and stress requires DOWNED absent (one shared start condition).
// isTargetable() = false, so hunt and fight sensors skip it and running behaviours stop on their next shouldKeepRunning.
// hurtServer while down: a hit that qualifies() returns false at once (no damage, no knockback, no deadline change,
// no fight record); any other damage applies normally and can reach die() -> realDeath.

// CORE need-and-stress step, every 20 ticks phased by id; also on load and on a server config reload:
if downed && (now >= downUntil || !switch): standUp()
standUp(): remove only the downed lock (D7 rebuilds its own leg-wound modifier from its own deadlines);
           health = max(health, standShare * maxHealth); DOWNED cleared; downed flag false; downUntil = 0
           pose: `getup` only after an actual `rest` hold of a model whose `getup` is done; else none
           the stored command (follow, stay, defend, go there with its destination) is kept and runs again as usual (D496)
// Load with downUntil != 0 and now < downUntil: enterDowned() again (lock, pose, flag), same deadline.
// Load after downUntil: standUp() once on the first step; the cooldown still ends at the saved collapseCooldownUntil.
// Bond lost while down (BL F2.6 hunger or stress break): it stays down to downUntil, then stands up untamed.
```
- No death benefit from a collapse: no carcass (D156), meat, loot, kill credit, kill statistic, kill advancement or live-bait relief. A later real death gives them once, by its own rule.
- Needs while down run at the normal rate (game time; D467 when unloaded). Natural regen continues. The owner may hand-feed it (the existing act; hunger only). Need damage can kill it (D104).
- Hover box: the hurt icon and the D6 reason line "Collapsed" in plain words, first in the reason order while down.
- Clips (Art list, done, per active model): `rest` hold for the Tyrannosaurus (Art:304), the Nublar Velociraptor (`rest`, `restidle`, Art:519) and the Triceratops (Art:989). The Sorna Velociraptor (Art:528-556), Dilophosaurus, Gallimimus and Brachiosaurus have no done lying clip: they keep the stationary idle pose. `getup` is done for the Tyrannosaurus (Art:306) and Brachiosaurus (Art:1173); only the Tyrannosaurus plays it, after its `rest` hold. No death or sleep clip is used: `dead` would read as a carcass.

**Formulas and start values.**

| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Down time | 2,400 | ticks | Two minutes on the ground | Nublar's own. BoD has no fixed time: it ends incapacitation when current health reaches 35 % by any means (`IncapacitationComponent.java:24`, `47-52`) |
| Stand health | 0.15 | share of max health, or more if regen raised it | Stands weak and limps (D92, below 30 %) | Nublar's own; BoD's down line is 15 % (`IncapacitationComponent.java:23`, `54`) |
| Cooldown | 24,000 | ticks after the scheduled stand-up | One collapse per in-game day; no farming | Nublar's own. BoD has none; a repeat during staged recovery resets the stage timer, a fresh recovery rolls a bounded set of impairments, and the count lengthens later stages (`IncapacitationComponent.java:79-108`, `131-156`) |

**Data and config keys** (server TOML).

| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `taming.collapse` | boolean | | false | the lead's switch; read in `die()` and at each need step |
| `taming.collapse_down_ticks` | int | 200..24,000 | 2,400 | clamps |
| `taming.collapse_stand_health_share` | double | 0.01..1 | 0.15 | clamps |
| `taming.collapse_cooldown_ticks` | int | 0..168,000 | 24,000 | clamps |

**Tests** (each on its own animal; regen off unless stated).
- GameTest, switch off: a tamed raptor takes a killing T. rex bite: real death, carcass and drops once, as today.
- GameTest, switch on: the same bite: health 1, downed, no carcass, no drops, no kill statistic; the T. rex's hunt ends, its hunger is unchanged, no D524 record (hunt only).
- GameTest: a tamed raptor in an active fight with a wild raptor collapses: the fight ends once and D524 gives one win and one retreat; an arrow from a skeleton collapses another one with no D524 record.
- GameTest: a tamed raptor holding a totem survives the bite by the totem, with no collapse; a bite that absorption reduces below its health does nothing to the collapse state; a collapse plays the hurt sound and no death sound.
- GameTest: a tamed young animal that fits the D535 size rule collapses and is not swallowed; with the switch off, or during its cooldown, the same bite swallows it (D535) and leaves no carcass.
- GameTest: while down, a verified hostile `hurtServer` call does nothing: same `downUntil`, no record. The owner's sword kills it; lava kills it; hunger 0 damage kills it; `/kill` kills it; Poison leaves it at 1 health.
- GameTest: a fall from a height that deals more than its health kills a tamed raptor outright.
- GameTest: 2,400 ticks (+ ≤ 20) after the collapse it stands with exactly 15 % of max health; with regen on and 40 % reached while down, it stands at 40 %.
- GameTest: each of follow, stay, defend and go there (with a destination) is the same after stand-up and runs.
- GameTest: a leg wound (D7) that outlasts the collapse still slows it after stand-up; one that expired while down does not; a head wound still weakens its bite.
- GameTest: a second killing bite 1,000 ticks after stand-up is a real death, with one set of drops.
- GameTest: switch turned off while down: it stands at the next need step. Save while down, load before `downUntil`: still down, immobile, flag set, stands at the same game time. Load after `downUntil` + 30,000: stands once; the cooldown is already over.
- GameTest: a downed Gallimimus and a downed Sorna Velociraptor stay still with no clip and start no activity; a downed T. rex holds `rest` and plays `getup`; a Nublar Velociraptor holds `rest` and stands with no clip.
- Client GameTest: the hover box of a downed animal shows the hurt icon and "Collapsed".

**Cost.** Switch off: one boolean read per death. On: one check per death; while down, 1 long compare per need step (every 20 ticks). 100 tamed animals with 50 down: on average 2.5 compares per tick with balanced ids. One synced flag change at each collapse and each stand-up.

**Do not copy.**
- It ignores all damage but the owner's and bypassing damage while down, with no time limit (`IncapacitationComponent.java:47-52`, `184-194`): with no regen it never stands. Nublar has a fixed down time and lets need and environment damage through.
- It collapses at 15 % health even without a killing blow (`IncapacitationComponent.java:54`): tames leave fights early.
- Its recovery stages count server ticks (`IncapacitationComponent.java:103-110`): skipped ticks slow them.
- The option is on by default (`ModCommonConfig.java:62-67`): Nublar ships it off.

### D13. Three small rules
Package: F2.6 (rule 1), F1.5 with F1.9 and F2.2 (rule 2), F4.1 with F1.12 (rule 3). Each rule stands alone.
Decided (lead, 2026-12-08):
- P12 (rule 1): after a full 600-tick spit blindness, no new spit blindness for 1,200 ticks; after an early wash, for twice the time the player was blind. Adds to D499.
- P12 follow-up (rule 1): milk ends spit blindness like a wash (no new spit blindness for twice the time blind); death clears both the blindness and the rest period. Adds to D499.
- P16 (rule 2): a new lab clone's unset colour layers may draw from the body's colour family. Changes the independent palette draw (BL F1.5).
- P19 (rule 3): one paleontologist visits each player once after that player's first fossil and sells the existing digsite maps. The visitor's offers are maps only, an exception to the D215 trade table; the D210 rule (no map without a site in range) stays.

#### 1. Spit blindness immunity (P12)
**In game.** Two Dilophosaurus cannot keep a player blind. After a full spit blindness, spit cannot blind the player for one minute; after an early wash in water or a bucket of milk, for twice the time they were blind. A player who dies and respawns can be blinded again at once. Damage, nausea, poison and the bite on a blind target stay as they are.

| State (saved on the player, data attachment not copied on death, so death clears it) | Type |
| --- | --- |
| `spitStart`, `spitEnd` (the spit contribution; 0 = none) | long, game time |
| `immuneUntil` | long, game time |

```
// Spit impact (F2.6 path, unchanged): damage from the projectile's launch snapshot (D7 head-wound factor);
// nausea and poison each by their own D499 switch and gene gate. Only new blindness is gated here:
if blindness switch (D499) && now >= immuneUntil && spitEnd == 0:
  add Blindness 600; spitStart = now; spitEnd = now + 600
// Spit ends (player tick, only while spitEnd != 0; also on a wash and on login):
full run (now >= spitEnd, never removed early): immuneUntil = spitEnd + fullImmuneTicks; spitStart = spitEnd = 0
early end at w: the D499 wash, or no Blindness left before spitEnd (milk removes every effect; also /effect clear):
  immuneUntil = w + 2 * (w − spitStart); spitStart = spitEnd = 0
  a wash removes only the spit's part: if the live Blindness instance ends at spitEnd, remove it and re-add the
  shorter hidden Blindness it carries, with its remaining time; if it ends later (another source), leave it
// Login: effects do not tick while offline, so shift both times by the offline gap: spitStart += gap; spitEnd += gap.
// Death: vanilla removes the effects; the new player starts with spitStart = spitEnd = immuneUntil = 0.
```
- A second spit during spit blindness neither refreshes nor lengthens it (`spitEnd != 0`). Blindness from other sources neither sets nor needs immunity.
- The follow-up bite (BL:5633) reads actual Blindness from any source: an immune player who is not blind gets no bite; one blinded by a potion still does. The 40-tick spit cooldown is unchanged.

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Blindness | 600 | ticks | D499 |
| Immunity after a full run | 1,200 | ticks | P12 (lead). BoD blocks re-application until application + 2 × duration, only 600 ticks after a full run (`Paralysis.java:37-43`, `70-72`) |
| Immunity after an early end (wash or milk) | 2 × time blind | ticks | P12 and its follow-up |

Key: `effects_on_player.spit_blind_immunity_ticks` (server, int 0..24,000, default 1,200, clamps). Tests:
- GameTest: spitter A hits at t; B hits at t + 100: blindness still ends at t + 600; a hit at t + 1,799 deals 4 damage and nausea, no blindness, no bite; a hit at t + 1,800 blinds.
- GameTest: a hit at t, water at t + 200: blindness gone; a hit at t + 599 does not blind; at t + 600 it does.
- GameTest: a hit at t, milk at t + 300: blindness gone; a hit at t + 899 does not blind; at t + 900 it does.
- GameTest: a hit at t, the player dies at t + 100 and respawns; a hit right after respawn blinds (and in a second run, a death at t + 700, inside the full-run window, gives the same result).
- GameTest: a player with a 900-tick potion Blindness is spit at and washed at t + 200: the potion's Blindness stays; and an immune, potion-blind player gets the bite, an immune sighted player does not.
- GameTest: a spit from a head-wounded Dilophosaurus deals 4 × 0.6; with nausea and poison switched off, only damage and blindness apply.
- GameTest: blinded at t, log out at t + 300 for 3,000 ticks: on return 300 ticks of blindness remain and the window ends 1,200 ticks after that.

#### 2. Lab clone colour family (P16)
**In game.** A freshly hatched lab clone's other colours often sit near its body colour. Colours the player edited, colours of bred young and colours of living animals never change.

- "Colour family": the body layer's hue ± `colors.family_hue_span` degrees on the hue circle (0 to 359). It uses the hue ranges the palettes already have (BL F1.5:1634-1639); no new palette key. The anchor layer is the one named `body` in the species palette data (planned F1.5 key); a species without one skips the rule.
- It runs only in the per-clone hatch roll of a lab egg (BL F1.5:1629, called by F1.9). Bred young take each colour layer from one parent (D428, D429), so it never runs for them. A saved animal is never rolled again.

```
// Lab hatch colour roll (F1.5). Resolve existing states first, for every layer including body:
// a morph replaces the roll (D179); an outline layer keeps its HSL offset; an edited layer keeps its edit.
anchorHue = body edited ? its saved hue : body rolled once as today (palette by weight, then H, S, L; neon guard)
for each other layer that is still unset:
  if random < familyChance:
    candidates = its palettes whose hue range meets the circular band anchorHue ± span, with their own weights
    if none: roll as today
    else: pick by weight; hue uniform in (palette hue range ∩ band) on the circle; S and L in range (neon guard)
  else: roll as today
// Then donor palette shifts, once, as today. Skin set (D180), horn set and horn colour (D290) are choice genes: untouched.
```

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Family chance | 0.5 | per unset layer | Nublar's own. BoD links a layer to its anchor at SAME 50, SIMILAR 35, NONE 15 (`deadly_nadder.json` `linkage.rules.body.mode_weights`; `GeneticsSpawner.java:292-325`) |
| Family hue span | 30 | degrees each side | Nublar's own |

Keys (common TOML): `colors.family_chance` (double 0..1, 0.5), `colors.family_hue_span` (int 0..180, 30); both clamp. Tests:
- Unit, fixed seeds: an edited body at hue 359° keeps it; a pattern palette at hue 0 to 3° is eligible and is drawn in at least one of 100 rolls at chance 1; a palette at 180° never is; with chance 1 every drawn hue lies within 359° ± 30° on the circle.
- Unit: with no eligible palette the roll equals today's; a morph roll and an edited pattern layer are unchanged; the neon guard holds on 1,000 rolls; donor shifts apply once.
- GameTest: a bred young never calls the rule (call counter 0); an existing animal loads with the same colours.

#### 3. Paleontologist visit after the first fossil (P19)
**In game.** Soon after a player's first fossil, a paleontologist walks up near them, sells the digsite maps it can find, and leaves after two in-game days. It comes once per player.

| State | Type | Lives where |
| --- | --- | --- |
| `visit` | NONE, PENDING (visit id, next attempt), DONE (visit id) | saved on the player (attachment, copied on death) |
| visit id, `leaveAt` | UUID, long game time | saved on the visitor |

- Trigger: the F1.12 "First fossil" advancement (D137). Its reward function runs `/projectnublar visitor queue @s` (function permission level). On login, a player who has the advancement and state NONE is queued too, so existing players also get their visit. Queue on PENDING or DONE does nothing.
```
queue(player): if NONE -> PENDING(new visit id, nextAttempt = now + (uuid hash mod attemptTicks)); add to the due queue
// Due queue ordered by nextAttempt; only players whose time has come do work.
attempt(player):
  nextAttempt = now + attemptTicks; requeue
  if player not in the Overworld: return                                        // stays PENDING
  for i in 1..sitesPerAttempt: point on the ring ringMin..ringMax from the player (angle and radius drawn)
    skip an unloaded chunk; y = MOTION_BLOCKING_NO_LEAVES; need a solid top, 2 air blocks, no fluid, |y − player y| <= maxYGap
    first valid site: maps = Digsite Map (14 emeralds and a compass) and Species Digsite Map (21 and a compass,
      species by F4.1's selection), prices and search from BL:6654 and F4.1; each only if its destination exists
      within `maps.search_radius_blocks` (D210); if no map: return (stays PENDING)
      create the visitor: paleontologist profession (F4.1), villager xp 1 so vanilla ResetProfession keeps the job,
      visit id, leaveAt = now + stayTicks, home = its spawn point, radius homeRadius, offers = maps
      if level.addFreshEntity(visitor) returned true: visit = DONE(visit id); action-bar line; return
// No site: stays PENDING; next attempt at nextAttempt, no limit, no log line per attempt.
// Visitor: its trade generation stays map-only after trades and level-up; trading is refused once now >= leaveAt;
// it is removed on load or at its first phased 100-tick check after leaveAt.
// A visitor that loads with the id of a player still PENDING sets that player DONE (a save cut between the two).
```
- No feature switch: D29 now holds the breeding switch and the P18 collapse switch only, and P19 adds none. A killed visitor does not come back (DONE).

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Attempt period | 200 | ticks | Nublar's own |
| Ring | 24 to 48 | blocks from the player | Nublar's own; BoD draws each axis −48 to +47, so a site can be on the player (`DrifterSpawnHandler.java:120-123`) |
| Sites per attempt | 8 | | Nublar's own; BoD 10 (`DrifterSpawnHandler.java:120`) |
| Height gap | 16 | blocks | Nublar's own |
| Stay | 48,000 | ticks from the actual spawn | `DrifterSpawnHandler.java:139` |
| Home radius | 16 | blocks around the visitor's spawn | radius from `DrifterSpawnHandler.java:141`; BoD centres it on the player, the spawn centre is Nublar's own |

Keys (server TOML, each clamps): `visitors.paleontologist.attempt_ticks` (20..24,000), `.ring_min_blocks`, `.ring_max_blocks` (8..96; if min > max both take their defaults and the log names them once), `.sites_per_attempt` (1..32), `.max_y_gap_blocks` (1..64), `.stay_ticks` (1,200..168,000), `.home_radius_blocks` (4..64). Tests (sample points pinned by a test seed):
- GameTest: a first fossil on open ground with both destinations in range: one visitor 24 to 48 blocks away within 200 ticks with exactly the two map trades; with one destination, one map; with none, no visitor and still PENDING.
- GameTest: trade with the visitor until it levels up: its offers stay the maps. At `leaveAt` it refuses to trade and is gone within 100 ticks.
- GameTest: a second fossil, a regranted advancement and a repeated queue command give no second visitor; DONE survives death and a restart.
- GameTest: a failed attempt (pillar over open ocean) stays PENDING; the next due attempt uses a land site.
- GameTest: a player who already has the advancement logs in after the update: one visit. Two players earn it on one tick: two visitors.
- GameTest: a save taken after the visitor's insertion and before the player's DONE: on load the visitor sets DONE, no second visitor.
- GameTest: 20 players with PENDING log in together: the first attempts spread over 200 ticks; due-attempt count, sites sampled and visitor checks are counted per tick.

**Cost.** Rule 1: three longs per player; one compare per tick only while a spit blindness runs; otherwise work only on a spit hit, a wash or login. Rule 2: one overlap test per loaded palette of each eligible layer, once per lab hatch. Rule 3: per due player ≤ `sites_per_attempt` (default 8) heightmap reads per 200 ticks; each live visitor one check per 100 ticks until removal; 0 once DONE and departed.

**Do not copy.**
- Rule 3: BoD tries up to ten sites on the iron milestone, and only a success stamps the spawn time; after a failure the player becomes eligible at the next Overworld check where 24,000 ticks have passed since that stamp, at first zero (`DrifterSpawnHandler.java:54-67`, `74-105`). Nublar retries every 200 ticks.
- Rule 1: BoD's window starts at application (`Paralysis.java:43`, `70-72`): Nublar measures from the actual end, by how the blindness ended.

### D14. Body mass, weight classes and knockback
Package: M0.B00 (class file, codec, listener, species `body` block), F2.1 (mass and knockback). Serves: D532 (later readers), D15, D16. Decided (lead, 2026-12-08):
- N13: each species has an adult mass, scaled with growth; a hit moves a light animal more than a heavy one; carrying capacity and load slowing use the mass later. New species value; D532 later.
- N30: one shared file defines weight classes; a species names its class and may override single values. Changes the per-species movement values of M0.B00 and F2.5: the D525 rest-to-full-speed time ("a new species data value holds the time", BL F2.5) and the D382 wade share (BL F2.1 "Start share: 0.55") become class values with species overrides. Walk, run and switch speeds (D292), `stats.speed`, step height (BL F2.5 formula from height), `attack_reach` and `fence_break` (D536) stay per species.
Still open:
1. Class and adult mass of the six Beta species, proposed, lead to confirm (table in Formulas). Until answered the builder ships the table.
2. Which mass source? (a) the franchise game-2 masses that D154's growth rule already uses (Dilophosaurus: real 400 kg); (b) the same masses scaled by (model height ÷ source height)³, so a mass matches the in-game body (T. rex 3,820 kg, Velociraptor 425 kg, Triceratops 6,940 kg, Gallimimus 600 kg). Recommendation and default: (a); one mass per species across the plan.
3. Explosion push: N13 names hits. (a) hits only; vanilla explosion push unchanged; (b) mass also resists explosion push. Recommendation and default: (a).
4. Knockback curve (B14a leaves it open: "trial the capped log curve on a hatchling and its adult"). (a) the capped log curve with maximum resistance 1.0: adults of 3,162 kg or more (T. rex, Triceratops, Brachiosaurus) are not moved by a hit; (b) the same curve with maximum 0.8: every animal moves at least a fifth as far as a vanilla mob. Recommendation and default: (a), the trial B14a names; (b) is one change of `body.knockback_max_resistance`.

**In game.** A keeper's sword hit pushes a Velociraptor hatchling back as far as a vanilla mob, a grown raptor about half as far, and, with the default curve (Still open 4), a grown Triceratops does not move. As a young animal grows, each hit moves it less. A young animal also gets up to speed faster than its adult (D525). Nothing else changes: speeds, damage and health are as decided.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `WeightClassSheet` | map class name → `WeightClass` (4 values) | server memory: the installed sheet (last good kept) and the built-in sheet read once from the jar; not synced |
| `BodyProfile` per species | adult mass kg, acceleration ticks, wade share, waterline (adult values) | in `SpeciesData` (resolved at load), not synced |
| size ratio | double, 1.0 for a neutral adult | entity field, set on each growth step, not saved |
| current mass | double kg | derived on each growth step, not stored |
| knockback resistance | vanilla `KNOCKBACK_RESISTANCE` base value, 0..1 | entity attribute; vanilla saves it; recomputed, never trusted from save |
| last applied generations | species reload generation and config generation (D5), two ints | entity fields, not saved (a load recomputes) |
Records: `WeightClass(double adultMassKg, int accelerationTicks, double wadeShare, double waterline)` and `BodyProfile` (same four fields, resolved). Pure rules in final utility class `BodyMass`: `sizeRatio`, `currentKg`, `knockbackResistance`, `accelerationTicks`, `brakingTicks`. No client sync: knockback is server motion, the client gets the velocity packet, and no client reader of these values exists in Beta. The join projection is unchanged: the plan names size, name, variants (BL 562); the built `SpeciesRegistry.syncPayload` sends id, base height, fossil period and the breeding switch (`SpeciesRegistry.java:276-290`); both keep every field they send today and get no body value.

**Update.**
```
A. Load (M0.B00, on every data load and /reload). WeightClassReloadListener reads the one resource
   projectnublar:body/weight_classes.json (the raw resource id, read with ResourceManager.getResource, so the
   top data pack's copy replaces the file whole). It is ordered before SpeciesReloadListener with the same
   platform ordering that puts fossil sets first. On the first load it also reads the jar's copy once and keeps
   it as the built-in sheet.
   decode: root keys "classes" (required) and "_"-notes; any other key fails the sheet; inside a class every
   key of WeightClass is required, "_" notes skipped, any other key fails. Values checked (Data keys).
   ok      → install, log "Loaded <n> weight classes".
   failed  → keep the last good sheet, log one error naming the file and the messages.
             No last good sheet (first load) → install the built-in sheet; if that fails too, throw
             IllegalStateException (a shipped-file bug, caught by ShippedSpeciesFilesTest before release).
B. Species resolve (inside SpeciesReloadListener.decodeAll, per file), against the sheet A installed in this same
   reload. Animals read only the BodyProfile inside SpeciesData, which SpeciesRegistry.replace publishes in one
   assignment, so no animal mixes a new sheet with old profiles.
   Block "body" is optional (like `movement` and `look`); inside it "weight_class" is required, with optional
   overrides "adult_mass_kg", "acceleration_ticks", "wade_share", "waterline", same ranges.
   block present, class in the installed sheet → BodyProfile = class values, each replaced by its override.
   block present, class not in the installed sheet → the file is broken → D436: the built-in species file;
             log names the file and the class.
   block absent (a pack file written before this block) → every other value of the file stays; the body block of
             the built-in species file is used, one info line. No built-in file (a pack's own species) →
             BodyProfile.FALLBACK, one warning.
   A body block taken from a built-in species file (D436 or block absent) looks its class up in the installed
   sheet, else in the built-in sheet, so a pack sheet that drops a class never leaves a shipped species without
   a profile (ShippedSpeciesFilesTest: every shipped species names a class of the built-in sheet).
   SpeciesData.FALLBACK (no file) gets BodyProfile.FALLBACK: 400 kg, 8 ticks, 0.55, 0.5.
C. Size ratio, mass and knockback (F2.1, the growth-step hook: size change > 0.01 blocks or a new stat, BL F2.1;
   and in the 8-tick growth pass when SpeciesRegistry's reload generation or the config generation (D5) differs
   from the animal's last applied pair; on load the pair is unset, so the first pass recomputes).
   sizeRatio = the one size factor F2.1 computes on the growth step and writes to the `scale` attribute: the D155
               growth curve, F1.5 size gene and variation, the rolled adult height ÷ base_height_blocks and the
               gender weight, each applied once there. Never a box height (Gallimimus: movement box 2.6 high,
               base_height_blocks 3.3, BL 3603-3605; a neutral adult has sizeRatio 1.0).
   massKg    = adultMassKg × sizeRatio³
   resist    = max_resistance × clamp(log10(massKg ÷ m0) ÷ log10(m1 ÷ m0), 0, 1)
   set the KNOCKBACK_RESISTANCE base value to resist (server only) when it differs. Vanilla LivingEntity.knockback
   multiplies the push by (1 − resist). Fence shock keeps its own velocity rule (F3.1); explosions as vanilla
   (Still open 3).
D. Acceleration for the current size (D525 "a young animal uses the time for its own size"):
   BodyMass.accelerationTicks(animal) = max(2, round(profile.accelerationTicks × sizeRatio))
   BodyMass.brakingTicks(animal)      = max(2, round(accelerationTicks(animal) × 2 ÷ 3))
   Every speed ramp calls these two, never the profile value: the D525 ground ramp, D15's swim ramp, D16's reverse.
   The Triceratops charge, Velociraptor pounce and a startle keep their own timing (D525). Minimum 2: no animal
   starts or stops in one tick (D525).
E. Later readers (D532, no behaviour now): BodyMass.currentKg(animal) and profile.adultMassKg(). D532's design
   decides any capacity or load factor and where it is stored.
```
Why the cube: the body scales the same in all three axes (one `scale` attribute), so its volume, and its mass at one density, goes with the cube of the height ratio. The mod does the same: class mass × size³, size = box height ÷ type height (`GripRules.java:50-57`). A hatchling at 0.08 height has 0.000512 of the adult mass.

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Resistance curve | (log10 m − 1) ÷ log10(316.2), clamped 0..1 | | 10 kg moves fully, 100 kg 60 %, 1,000 kg 20 %, ≥ 3,162 kg not at all (Still open 4) | `FaunaStatSheet.java:136-138`: (log10 m − 1) ÷ 2.5 (the mod feeds class mass, not grown mass) |
| m0, m1, max resistance | 10, 3,162, 1.0 | kg, kg, share | Ends of the curve | same line: zero at 10, full at 10^3.5; m1 rounded to 3,162 (Nublar's own) |
| Mass growth law | adult × sizeRatio³ | | Young are much lighter | `GripRules.java:50-57` |
| Class masses light, medium, heavy, titanic | 150, 900, 2,400, 8,000 | kg | Default for a species with no override | the mod's masses have no unit (`bod/data/bookofdragons/fauna/physics.json:215-218`: light 60, medium 900, heavy 2,400, titanic 8,000); reading them as kg is Nublar's calibration; light 60 not taken, 150 Nublar's own |
| Class acceleration ticks (adult) | light 6, medium 8, heavy 20, titanic 30 | ticks | D525's adult start values | D525 |
| Acceleration at current size | max(2, round(adult ticks × sizeRatio)); braking 2/3 of it | ticks | A Velociraptor hatchling (0.08) starts in 2 ticks, a half-grown T. rex in 10 | Nublar's own start for D525's young rule, a playtest proposal like D525 |
| Class wade share, waterline | 0.55, 0.5 for every class | share of body height | D382, N14 starts | D382; N14 (the mod's float line: 0.40 to 0.65 over its five classes, 0.45 to 0.65 over the four that match ours, `physics.json:214-218`, not taken) |

Proposed species values (Still open 1; resistance from the curve):
| Species | Class | Adult mass kg | Hatchling mass kg | What the size data says |
| --- | --- | --- | --- | --- |
| Tyrannosaurus | heavy | 8,400 | 4.3 | game 2 8,400; 4,100 is the 1993 animatronic prop, not the film animal (`codebase-analysis.md:2803`); card 4,100 to 11,000; height 4.0 blocks (`tyrannosaurus_rex.json:37`) |
| Velociraptor | light | 226 | 0.12 | game 2 226; Jurassic-Pedia 68 to 226; film 90; 2.1 blocks |
| Dilophosaurus | medium | 400 | 0.20 | lead: real data, about 400 kg; 3.01 blocks |
| Triceratops | heavy | 12,000 | 6.1 | game 2 12,000; Jurassic-Pedia 5,443 to 9,979; 3.0 blocks |
| Brachiosaurus | titanic | 56,000 | 28.7 | game 2 56,000; Jurassic-Pedia 25,401 to 56,245; 12.43 blocks |
| Gallimimus | light | 450 | 0.23 | game 2 450; Jurassic-Pedia 204 to 454; 3.3 blocks |
Source: `docs/codebase-analysis.md:2757-2839`; the game-2 baseline and the real Dilophosaurus 400 kg are the masses of the D154 growth-time rule (`codebase-analysis.md:2852-2856`). Adult resistance: Velociraptor 0.54, Dilophosaurus 0.64, Gallimimus 0.66, the other three 1.0. Every hatchling 0 except Brachiosaurus 0.18; at infant size (0.32) T. rex 0.58, Triceratops 0.64, Brachiosaurus 0.91, the three small species ≤ 0.07.

**Data and config keys.**
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| class name (key of `classes`) | string | `[a-z0-9_]{1,32}` | | ≥ 1 class; else the sheet fails |
| `adult_mass_kg` (class; species override) | number | 0.1..200,000 | per class | finite, in range, else the file fails |
| `acceleration_ticks` (class; override) | whole number | 1..200 | per class | in range |
| `wade_share`, `waterline` (class; override) | number | 0.2..1.0, 0.2..0.9 | 0.55, 0.5 | in range |
| `body` (species block) | object | | the built-in file's block | optional; absent → the built-in species file's block, other values of the file kept; no built-in file → `BodyProfile.FALLBACK`, one warning |
| `body.weight_class` (species) | string | a class in the installed sheet | | required inside `body`; unknown → D436 built-in file |
| TOML common `body.knockback_mass_zero_kg`, `.knockback_mass_full_kg` | double | 0.1..10,000, 1..1,000,000 | 10, 3,162 | full > zero, else both default, one warning |
| TOML common `body.knockback_max_resistance` | double | 0..1 | 1.0 | clamp |
Species-data reference: add the `body` block, its keys and the class file section; remove the planned D525 per-species time key.

**Tests.**
- Unit `WeightClassSheetCodecTest`: the shipped file decodes; an unknown class key fails naming its path; a `_basis` note passes; `wade_share` 1.5 fails; no classes fails.
- Unit `WeightClassReloadTest`: a good sheet, then a broken one → the first stays installed and one error is logged; first load broken → the built-in sheet; a test pack that replaces the single resource `projectnublar:body/weight_classes.json` with one holding only `light` → installed, and `heavy` is no longer in the installed sheet.
- Unit `SpeciesDataCodecTest` (decodeAll with a sheet and a built-in sheet): an override replaces only its value; a pack species naming `huge` → the built-in species file is used (D436) and the log names the class; with the `light`-only sheet, the shipped Triceratops file → D436, and its built-in block resolves `heavy` from the built-in sheet (adult mass 12,000, acceleration 20); a pack Velociraptor file with no `body` and `max_health` 99 → `max_health` 99 kept and the built-in body profile, one info line; a pack-only species with no `body` → `BodyProfile.FALLBACK` and one warning.
- Unit `BodyMassTest`: sizeRatio 0.5 → mass ÷ 8; resistance at 10, 100, 1,000, 3,162, 0 kg = 0, 0.400006, 0.800012, 1.0, 0 (tolerance 1e-6); zero ≥ full in config → defaults; `accelerationTicks` for adult ticks 20 at sizeRatio 1.0, 0.5, 0.08 = 20, 10, 2, and `brakingTicks` = 13, 7, 2; sizeRatio from a neutral adult Gallimimus (movement box 2.6, base 3.3) = 1.0 and mass 450; with a size gene of +10 % = 1.1 and mass 450 × 1.331.
- Unit `ShippedSpeciesFilesTest`: every shipped species names a class of the shipped sheet.
- GameTest (fixtures: flat stone floor, mobs at rest with zero start velocity, every attribute at its default except the knockback base; the hit is the same `LivingEntity.knockback(0.4, 1, 0, source, damage, false)` call; displacement measured 10 ticks after the hit for every mob): Velociraptor hatchling and adult → the adult's displacement < 60 % of the hatchling's, and the hatchling's equals a vanilla pig's (± 10 %); a Triceratops adult moves < 0.05 blocks (default curve).
- GameTest: a hatchling moved to adult growth by the test helper → its resistance changes on the next growth step; a save and load gives the same value. A test species with no mass override and a second one with an override: a `/reload` with a new class mass changes the first within 8 ticks and not the second. A stationary, fully grown adult: change only `body.knockback_max_resistance` in the TOML → exactly one recompute and the new value.
- GameTest, cost: 100 fully grown, motionless Gallimimus, one `/reload` → 100 recomputes in the next 8 ticks, then 0 over the next 200 ticks; 100 hits in one tick → 100 attribute reads, no allocation in the hit path (measured apart).

**Cost.** Load: one class file and one resolve per species file. Per animal: one cube and one log10 per growth step (at most every 8 ticks, usually far fewer) or per species or config reload; two int compares in the 8-tick growth pass; zero per tick otherwise. `accelerationTicks` is one multiply when a ramp starts. A hit reads one attribute, as vanilla. At 100 animals: ≤ 100 recomputes after a reload, none at rest. No packet. Nothing depends on herd size.

**Do not copy.**
- The mod resists by the class mass, so a hatchling is as hard to push as its adult (`FaunaStatSheet.java:120`): here the grown mass.
- The mod sends the raw physics sheet to clients to re-parse (`LibraryDataSets.java:46`): here nothing is sent; no client reads it.
- A failed first load throws with no fallback (`PhysicsSheetLoader.java:58-62`): here the built-in sheet.
- The mod's five classes also scale health and speed (`FaunaStatSheet.java:100-118`): here classes hold movement and mass only; health and speeds stay species values (B6, B7).

**Art needed.** None.

### D15. Water movement: waterline, bank toll and swim sprint
Package: F2.1 (Wading and swimming, path cost; BL F2.1 "Hitbox, culling and paths"), with F2.4 (stamina) and F2.5 part A (D525 ramp). Serves: D382, D383, D384, D525, I6; reads D14's class values and its `BodyMass.accelerationTicks` / `brakingTicks`. Decided (lead, 2026-12-08):
- N14: a swimming animal settles at a set waterline, start half the body under water, tuned per species. Adds to D382 (BL F2.1: "A swimming animal does not bob like a vanilla mob").
- N15 (trial): a route pays a small toll each time it changes between land and water. Adds to D384.
- N27: an animal that flees or hunts across water swims up to 1.5 times faster, at the sprint stamina cost. Adds to D383.
- I6 (set without a question): swim at the approved depth, return to wading at a lower one, only when grounded.
Still open:
1. Does the toll also apply where a route steps into wadeable water? (a) yes, every change between land and any water, as N15 is written; (b) only between land and swimming water, so a ford stays as cheap as D383 makes it. Recommendation and default: (a), the row as written; the trial shows whether fords lose too much.
2. Stamina while swimming calmly (F2.4 sets no swim rate; D260 sets running, walking and rest). (a) as walking: stamina refills, full in 240 s; (b) as running: it drains; (c) as resting. Recommendation and default: (a); only a swim sprint (N27) costs the running drain.
Technical start values (toll size, exit gap, settle speed) are config.

**In game.** A Triceratops hatchling in a deep pond floats with half its body under, its back and head clear, and comes to rest without bobbing. A Gallimimus walking along a bank where the depth changes every block keeps one gait. A herd heading to a feeder takes one crossing of the river, not three. A Gallimimus fleeing a raptor across a pond swims half again as fast and tires as fast as when it runs; a calm swimmer, or one that comes back into the water calm, does not.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `waterMode` | enum LAND, WADE, SWIM | field, not saved; the SWIM flag is synced in one byte on change only (reuse F2.1's swim signal if it already syncs one) |
| `swimFactor` | double 1.0..1.5 | field, not saved; 1.0 on every entry to and exit from SWIM |
| `floatVelocity` | double blocks/tick | field, not saved; set to the entity's vertical motion on entry to SWIM |
| `column` | last probe: floor top (or DEEP), surface Y (or SUBMERGED), roof Y (or none), feet block pos, game time | field, not saved |
| `wade_share`, `waterline`, `acceleration_ticks` | D14 `BodyProfile` | species data through the class file |
Pure rules in final utility class `WaterMotion` (`swimEntryDepth`, `classify`, `nextMode`, `nextFloat`).

**Update.**
```
P. Column probe (server; one call serves A and B). From the feet cell of the centre column:
   down through contiguous water, at most ceil(enter) + 1 cells: the floor = top of the solid collision shape
        below the last water cell; none found → DEEP (depth > enter, exact value unknown).
   up through contiguous water, at most ceil(h) + 2 cells: surface Y = topmost water cell's y +
        FluidState.getHeight(level, pos); the scan stops at the first non-water cell; if that cell has a
        collision shape the column is ROOFED (roof Y = its bottom); none found in the bound → SUBMERGED.
   Only contiguous water counts, so water under a ledge or in a separate pocket is never read.
   Reprobe when the feet block pos changes, else every 4 ticks (phased by id).
E. Entry depth and class, one function for travel and routing (WaterMotion):
   swimEntryDepth(animal) = wade_share × h, or for a species with a baked neck point (Brachiosaurus) the
        D382 long-neck depth from that point; h = base_height_blocks × D14 sizeRatio.
   classify(geometry, animal) = LAND (no water), WADE (depth ≤ entry), SWIM (depth > entry or DEEP).
   The path evaluator uses the same classify for "wadeable water is walkable ground" and for the 27-neighbour
   shore rule (BL F2.1). The per-search column cache (BL F2.5) holds geometry only; the class is computed per
   animal from it, so cells an adult wades never count as wadeable for its hatchling.
A. Mode (server, every tick while isInWater() or waterMode != LAND), rows checked in order:
   | from        | condition                                                   | to    |
   | any         | no water in the feet cell or the cell above                  | LAND  |
   | LAND, WADE  | depth > entry, or DEEP                                      | SWIM  |
   | LAND        | water at the feet, depth ≤ entry (equality wades, D382)     | WADE  |
   | SWIM        | onGround() and depth < exit (I6)                            | WADE  |
   | first tick after load or spawn (mode not saved), exit ≤ depth ≤ entry | onGround() → WADE, else SWIM |
   exit = entry − min(0.5 × entry, max(exit_gap_min_blocks, exit_gap_share × entry))   (always ≥ entry ÷ 2 > 0)
   Sync the SWIM flag on change. Entering or leaving SWIM sets swimFactor = 1.0.
B. Waterline (server, every tick while SWIM, in F2.1's swim travel that replaces vanilla water travel and its
   jump-bob; vanilla gravity and the AI jump are off while SWIM):
   target = surfaceY − waterline × h (feet height); ROOFED → min(target, roofY − h); SUBMERGED → feetY + 1
        (rise toward the unseen surface). While D384's climb-out kick runs, B is skipped that tick.
   ω  = min(omega_cap, sqrt(g ÷ (waterline × h)))       (per tick; a bigger body settles slower)
   k  = 1 ÷ (1 + ω + 0.48ω² + 0.235ω³)                  (≈ e^−ω; critically damped step, stable for any ω > 0)
   e  = feetY − target;  t = floatVelocity + ω × e
   floatVelocity = (floatVelocity − ω × t) × k
   vy = clamp(target + (e + t) × k − feetY, −0.8, 0.8)
   From rest the feet never pass the line; a body pushed down at 0.8 blocks/tick returns without rising above it.
C. Bank toll (path search). Vanilla A* adds a per-node malus (PathFinder.java:100-106: g = parent g +
   distance(current, neighbour) + neighbour costMalus), which cannot see an edge. Nublar's navigation returns a
   TollPathFinder (createPathFinder) that overrides the protected distance(from, to):
       distance = vanilla distance + (wet(from) != wet(to) ? bank_toll : 0);  wet = classify ≠ LAND (Still open 1)
   so each directed step that changes land ↔ water pays once; swimming along a bank pays nothing more. D383's
   lower wade cost and the water-depth costs stay node costs. Vanilla also adds distance to walkedDistance, so
   each change uses bank_toll blocks of the follow-range length limit; accepted for the trial.
   D384's retry near water runs once more with the toll off as well as the lower water cost; herd journey and
   fallback paths do not retry (BL F2.1).
D. Swim sprint (server, in the swim travel, every tick while SWIM):
   intent   = the D525 gait rule picks the run gait for the current move: an AVOID flee, or a hunt in its run phase
              (D4 step 4: STALK after d_s, RUSH, a chase of fleeing prey). Not a stalk walk, not a fight in place.
   eligible = intent AND stamina > 0 AND (stamina ≥ 1/3 or fleeing)            (D525)
   goal     = eligible ? swim_sprint_factor : 1.0; it changes on the tick eligibility changes.
   swimFactor moves toward goal by (swim_sprint_factor − 1) ÷ BodyMass.accelerationTicks(animal) per tick up,
   by (swim_sprint_factor − 1) ÷ BodyMass.brakingTicks(animal) down, and snaps to goal within one step.
   Swim speed = the calm swim pace × swimFactor.
   Stamina: F2.4's one stamina update uses the running rate (D260) while swimFactor > 1.0, else the calm swim rate
   (Still open 2); stamina never goes below 0.
F. Clip (client): the swim clip plays while the synced SWIM flag is set and the animal moves (today's branch reads
   isInWater, DinoAnimator.java:261-262; a wading animal walks). Its speed = the observed horizontal speed (the
   x − xo, z − zo measure gait.tick reads, DinoAnimator.java:138-141) ÷ the calm swim pace from the synced
   movement speed, clamped 0.5..1.5. A species with no swim clip keeps play()'s existing fallback. Nothing new
   is synced for swimFactor.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Waterline | 0.5 | share of body height under water | Half the body under | N14; the mod's float lines 0.40 to 0.65 by class (`bod/data/bookofdragons/fauna/physics.json:214-218`) not taken |
| g | 0.08 | blocks/tick² | How fast it settles | the mod: ω = sqrt(0.08 ÷ (line × height)) (`WaterEngine.java:316-317`); its damping 0.8 (`physics.json:192`) not taken: critically damped instead (Nublar's own) |
| ω cap | 1.0 | per tick | Fastest settle, small bodies | Nublar's own |
| Vertical speed clamp | ± 0.8 | blocks/tick | No launch out of the water | `WaterEngine.java:157` |
| Settle time, 1 block under to within 0.05 | Velociraptor hatchling 5, Triceratops hatchling 6, Gallimimus 22, T. rex 24, Brachiosaurus 42; waterline 0.9 Brachiosaurus 57; ω cap 0.2 → 24 for any body | ticks | | computed from P and B above |
| Swim entry depth | wade_share × h (0.55), long neck per D382 | | D382, unchanged | D382 |
| Exit gap | min(0.5 × entry, max(0.25 blocks, 0.2 × entry)) | | No flicker on a ragged bank; a hatchling can still leave SWIM | Nublar's own; the mod exits at half its entry depth (`FaunaBase.java:4312, 4351`; `physics.json:207-208`) |
| Bank toll | 4 | path cost per land ↔ water step | One crossing beats two | the mod: 4 in, 4 out (`MoveTuning.java:14-15, 132-133`) |
| Swim sprint factor | 1.5 | × swim pace | Flight and chase in water | N27; the mod: AI sprint × 1.5 (`WaterEngine.java:91`, `physics.json:197`) |
| Sprint ramp | up over `BodyMass.accelerationTicks`, down over `brakingTicks` | ticks | Gallimimus adult 6 up, 4 down; hatchling 2, 2 | D525 through D14 |
| Sprint stamina | the running drain | | Tires as on land | D260 |

**Data and config keys.** From D14's class file (species may override): `waterline` (0.2..0.9, 0.5), `wade_share` (0.2..1.0, 0.55), `acceleration_ticks` (1..200). TOML common, section `water`; out of range clamps:
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `water.bank_toll` | double | 0..32 | 4 | clamp; 0 turns the trial off |
| `water.swim_sprint_factor` | double | 1.0..1.5 | 1.5 | clamp; the lead's cap is 1.5 |
| `water.exit_gap_share`, `.exit_gap_min_blocks` | double | 0.05..0.5, 0..1 | 0.2, 0.25 | clamp; the gap is also capped at half the entry depth |
| `water.omega_cap` | double | 0.2..1.5 | 1.0 | clamp |

**Tests.**
- Unit `WaterMotionTest.nextFloat`: for h ∈ {0.01, 0.168, 3.3, 12.43}, waterline ∈ {0.2, 0.9}, ω cap ∈ {0.2, 1.5}, from 1 block under at rest and from the line at vy −0.8, 600 ticks: the error never changes sign from rest, the feet never rise above the line in the push-down case, |vy| ≤ 0.8 always, final |e| < 1e-6 and |floatVelocity| < 1e-6; h 3.0, waterline 0.5: within 0.05 block by tick 21, not by tick 20.
- Unit `WaterMotionTest.nextMode`, h 2.0 (entry 1.1, exit 0.85), explicit start modes: LAND 1.1 → WADE; LAND 1.11 → SWIM; LAND DEEP → SWIM; SWIM 1.0 grounded → SWIM; SWIM 0.8 not grounded → SWIM; SWIM 0.8 grounded → WADE; SWIM no water → LAND; first tick at 1.0: grounded → WADE, not grounded → SWIM. Hatchling h 0.24: exit 0.066 > 0, and SWIM at 0.05 grounded → WADE.
- Unit `WaterMotionTest.probe` on block fixtures: flowing water (surface = cell y + its fluid height, not the block top); 8-deep water under a Gallimimus → DEEP after ≤ 3 down reads; a roofed flooded cave → ROOFED and target ≤ roof − h; water under an overhang separated by a stone cell → not read.
- Unit `WaterMotionTest.classify`: one column of depth 1.5 → WADE for a Gallimimus adult (entry 1.815), SWIM for its hatchling (0.145) from the same cached geometry; the Brachiosaurus at a depth above 0.55 h but under its neck depth → WADE, and its path evaluator marks the cell walkable.
- Unit `TollPathFinderTest`: on a line of fixed node classes, total cost = base + 0, 4, 8, 16 for 0, 1, 2, 4 changes; a one-cell channel crossing = base + 8; a shallow ford = base + its D383 wade costs + 8; a 10-cell swim along the bank after one entry = base + 4; `bank_toll` 0 → base.
- GameTest, I6: a Gallimimus (h 3.3, entry 1.815, exit 1.565) starts in WADE and walks a bank whose depth alternates 1.7 and 1.9 every block, then a grounded 0.5-deep end: it passes sample points at blocks 4, 8, 12 and 16 within 200 ticks; the mode changes exactly twice (WADE → SWIM once, SWIM → WADE once at the grounded end) and the client shows exactly two clip changes (walk → swim → walk).
- GameTest, toll: a feeder across a river; route A crosses once (2 changes), route B twice over a sand bar island (4 changes) and is 4 cost cheaper without tolls → `bank_toll` 4 picks A, `bank_toll` 0 picks B.
- GameTest, retry: a feeder whose only route is too costly in water for the first search → the first search fails (counted), a second search for the same feeder with the lower water cost and the toll off succeeds and its path is used; a herd journey to the same place runs one search and no retry.
- GameTest, sprint: a calm Gallimimus enters a pond → swimFactor 1.0; a raptor starts a chase → 1.5 after exactly 6 ticks, stamina falls at the running rate (± 5 %); the flee ends → 1.0 within 4 ticks; at stamina 0 while fleeing → goal 1.0 that tick, 1.0 within 4 ticks, stamina never below 0; it leaves the pond sprinting and comes back calm → 1.0 on entry; a T. rex in a stalk walk in water and one below a third stamina in a hunt keep 1.0; a hatchling reaches 1.5 in 2 ticks.
- GameTest, cost: 100 Gallimimus swimming in one lake → per tick ≤ 100 probes of ≤ 9 reads (6 up, 3 down), 0 mode packets while the modes hold; a herd path across a river adds one cached geometry read per node.

**Cost.** Per swimming or wading animal: one probe of ≤ ceil(h) + 2 up and ≤ ceil(entry) + 1 down reads (Gallimimus 6 + 3) when its feet block changes, else every 4 ticks, plus a few multiplies per tick; land animals not in water pay one `isInWater()` test. Path search: one cached geometry read and one compare per node, two class reads per edge in `distance`. One packet per mode change. At 100 swimmers: ≤ 900 block reads per tick when all change block at once, about 225 when settled; nothing grows with herd size squared.

**Do not copy.**
- The mod's swim/walk thresholds are shares of the class float line (`FaunaBase.java:4312, 4351`), so a lower float line also lowers the depth at which it swims: here entry stays D382's wade share and the waterline only sets how high it floats.
- The mod's tolls are fixed constants (`MoveTuning.java:14-15`): here one config value that can turn the trial off.
- The mod settles by a velocity keep factor on top of constant gravity and lift (`WaterEngine.java:154-157, 300-318`): here one critically damped step to a target height, which cannot drift or swing.

**Art needed.** None new. Swim clips are done for Dilophosaurus and Gallimimus; the other four swim rows are already on the art list (export, conversion or check in game). Until then those species play what F2.3's clip availability (`DinoAnimationAvailability`) gives for a missing swim clip; this design adds no clip choice.

### D16. Ground movement: reverse, two-block jump, agility gene and sleep debt
Package: F2.1 (rules 1, 2; the agility readers in steering and turning), F2.3 (the reverse gait and the jump clip), F1.5 with F2.0 (rule 3: gene), F2.4 (rule 4). Each rule stands alone. Serves: D346, D525, D387, D536, D30, D173, D428, D105, D272. Boundary: D47's jump gene (F1.5) stays its own rule and route.
Decided (lead, 2026-12-08):
- N25 (rule 1): an AI animal may back up a few blocks at one third speed before it turns. Adds to D346 and D525.
- N26 (rule 2): Velociraptor and Gallimimus jump a two-block rise of terrain or solid blocks, never a fence or wall block. Changes the one-block step rule of F2.1 (BL F2.5 step height, Gallimimus 1.0) for these two species.
- N29 (rule 3): a new editable, inherited gene scales turn rate inside a species range. Adds a gene to F1.5 and F2.0.
- N28 (rule 4): sleep debt slows stamina recovery, down to 30 % at full debt; D105's halving is the first step of the debt. D525's two stamina lines (below a third: no sprint except to flee; at zero: walk) stay unchanged.
Still open (the builder uses the stated default until answered):
1. N26, young: (a) the rise scales with size ratio, 2 × ratio, capped at 2, so a young animal jumps only when that passes its step height (about from growth 0.5); (b) every age of both species jumps 2 blocks, as the row says. Recommendation: (a), a hatchling a quarter of a block tall clearing 2 blocks reads wrong. Default until answered: (b).
2. N29, donors: which vanilla animals carry Agility, and with what value? D173 set donors for Stress Tolerance the same way. (a) ocelot +30 %, cat +20 %, rabbit +20 %, turtle −30 %; (b) no donor, the slider only; (c) ocelot +30 % only. In every option Agility gets no trade-off pair: D45's five pairs stay as they are. Recommendation and default: (a).
3. N25, when does an animal back up? (a) only when it leaves a feeder or drinking spot it faced, or when its next path point is > 120° off its facing and the turn gate finds no room to step-turn; never while fleeing, ridden, or with a threat memory whose target lies behind; (b) as (a), plus a fleeing animal in a dead end; (c) whenever the turn gate stops a turn. Recommendation and default: (a).

#### 1. Reverse (N25)
**In game.** A Triceratops that has eaten at a feeder in a narrow pen steps back two blocks, slowly, then turns and walks off, instead of grinding its nose along the trough while it turns. A raptor that runs into a dead end backs out, then turns.
```
Starts (server, the F2.5 turn gate, on the tick it stops a turn; triggers as Still open 3, default (a))
  AND the first backward step passes the step test below.
Runs: a REVERSE operation of the dinosaur's own move control, server-owned, set by the reverse behaviour each tick
  (not vanilla strafe: it forces speed modifier 0.25, ends after one tick and turns an unwalkable strafe into
  forward travel, MoveControl.java:50-82, 119-126). Forward input −1, yaw held; TurnEasing holds the body.
  Speed: each tick the backward speed grows by half the D525 forward step, up to walk speed ÷ 3 (so it is reached
  in 2/3 × `BodyMass.accelerationTicks(animal)`, D14); braking over `BodyMass.brakingTicks(animal)`.
  Step test, every tick before the move, on the hitbox (not the herd probe, so a solo animal has it too):
    the box moved by this tick's backward step fits (no collision); every footprint column under it has ground
    (P12c GroundSupport FULL: no rim, no hang); no fence-like block (D387 test) in it; no water deeper than its
    wade depth (D15). Then: no threat memory, no flee, not ridden. Any fails → stop.
  Also stop when the turn gate finds room, after reverse_max_blocks, or after reverse_max_ticks. Then brake and
  do the D346 step-turn. Cooldown: an end game time field, reverse_cooldown_ticks, so it never rocks back and forth.
  Synced boolean REVERSING: set on start, cleared on stop (two writes per reverse, packets on change only).
Clip (client, MovementGait): gait REVERSE only when REVERSING is set AND signed speed along the body facing
  < −0.015 blocks/tick. A backward knockback with REVERSING clear plays the normal gait.
  REVERSE plays the active model's own walk clip backward: the B123b gait clock runs on signed distance, so it
  falls, and the clip is posed at clock mod length. Build check first: the F2.3 gait path poses the walk clip at a
  falling time with no snap at the loop seam, and each foot event fires once per loop. If GeckoLib 5's path
  cannot, REVERSE plays the walk clip forward at the backward speed (the ordinary gait fallback).
```
- Values: walk ÷ 3 and half the forward acceleration per tick (`WalkEngine.java:136-143`); D525 braking; 120°, 3 blocks, 60 ticks, cooldown 100 ticks Nublar's own start values.
- Keys (TOML `movement.reverse`): `max_blocks` double 0..6, 3; `max_ticks` int 0..200, 60; `cooldown_ticks` int 0..1,200, 100; clamp; `max_blocks` 0 turns rule 1 off.
- Tests: GameTest, a Triceratops at a feeder in a 4-wide pen moves backward ≥ 1 block and ≤ 3 (displacement along its facing measured), then turns, never above walk ÷ 3 + 0.01; with a wall right behind it, it does not back up. A threat that appears behind a reversing Triceratops stops it within 1 tick. A reverse that starts 1 block from a rim stops with every footprint column on ground. A fleeing Gallimimus in a dead end never backs. With a rear block whose path type is not WALKABLE (a slab step behind it), a reversing Triceratops moves backward or stops, never forward (vanilla strafe would turn this into forward travel). Unit `MovementGait`: REVERSING set and speed −0.02 → REVERSE with a falling clock; REVERSING clear and speed −0.02 (knockback) → not REVERSE; +0.02 → WALK. Unit gait clock: 30 ticks backward then 30 forward return the clock to its start.
- Cost: one start test when the turn gate stops a turn; per backing tick one box test and ≤ footprint ground reads (≤ 60 ticks). Two synced writes per reverse. None at rest.

#### 2. Two-block jump (N26)
**In game.** A Gallimimus herd crosses a rocky slope by jumping up a two-block ledge; a Velociraptor jumps onto a two-block stone wall top. Neither jumps a fence, a wall block, a gate or an electric fence; a paddock fence holds them exactly as before, also with a mound beside it.
```
Species key movement.two_block_jump (boolean, default false). true is valid only for projectnublar:velociraptor and
  projectnublar:gallimimus; true on any other species fails the file (D436: built-in file, log names the key).
  A new species gets it only by a design decision that adds its id to that list.
Rise limit: 2.0 blocks at every age (Still open 1 default (b)); never more, also for an animal above adult size.
Node expansion (FenceAwareNodeEvaluator overrides getNeighbors, which is public; vanilla's getMobJumpHeight is private
  and its neighbour search is bound to maxUpStep, WalkNodeEvaluator.java:121-155, 229-235, 269-271):
  super.getNeighbors first. Then, for a jumper, for each horizontal direction where super gave no usable node:
  find the landing floor f1 in that column above the node's floor f0 with step height < f1 − f0 ≤ 2.0; if
  JumpEdge.test(f0 node, landing) passes, add the landing node (vanilla's getNode cache, so one node per position).
  No extra malus on the landing node: vanilla nodes are shared by position (NodeEvaluator.java:40-46) and A* adds
  the node's malus on every arrival (PathFinder.java:100-106), so a malus would also charge a walk onto that
  plateau from above. The edge already costs its 3-D length (2.24 for a 2-block rise against 1.41 for a ramp step).
JumpEdge.test (pure rule over a BlockGetter; run at planning and again at launch):
  swept volume = the hitbox at takeoff, at landing and every 0.5 block between, from f0 up to f1 + 0.25 + body
    height (the apex), grown by 1 block horizontally (boundary margin).
  refused if any block in the swept volume is fence-like: vanilla PathType FENCE, BlockTags FENCES, WALLS,
    FENCE_GATES (open or closed), an electric post or wire (isFenceOrWire on the raw state, so D536's fence opening
    never applies), a collision shape taller than 1 block (D387).
  refused if the swept hitbox (without the margin) collides with any block, or the landing is not sturdy: every
    footprint column GroundSupport FULL and the support under the centre isFaceSturdy UP.
Fence tops: for a jumper, a node whose support block is fence-like is BLOCKED (vanilla types a node over a fence
  as walkable), so an animal on a mound beside a fence never steps onto the fence top.
Launch (path follower): the jump edge is the pair (node i, node i+1) with floor rise > step height. Vanilla's own
  trigger starts it (MoveControl.tick: rise > step height and horizontal distance² < max(1, width)); the dinosaur's
  jump then re-runs JumpEdge.test on the live level: pass → vy for (rise + 0.25) under gravity 0.08 and drag 0.98,
  horizontal speed kept; fail → no jump, the path is dropped and planned again. One launch per edge (the node
  index is kept) and none within jump_gap_ticks of the last (an end game time field).
Steering herd followers do not plan jumps; a stuck follower's fallback path (BL F2.5) may contain one.
Clip: Velociraptor, Nublar model: `jump/fall` (Art list: Done). Velociraptor, Sorna model (`jump/fall` Needs export)
  and Gallimimus (Jump Missing): the walk or run clip keeps playing through the jump.
```
- D536 and the fence rules are untouched: no jump edge passes near a fence-like block, and fence breaking keeps its own F29 rule. D47's jump gene ("a strong jump edit can clear the 3-block low-security fence") stays a separate rule on its own route and never uses JumpEdge.
- Values: 2 blocks (`FaunaBase.java:1451-1457`, `FaunaWalkNodeEvaluator.java:24, 38-41`); launch for rise + 0.25 (`WalkEngine.java:32-35`); 1-block margin, 0.5-block sample, jump gap 10 ticks Nublar's own.
- Keys: species `movement.two_block_jump` as above. TOML `movement.jump_gap_ticks` int 0..100, 10, clamp.
- Tests: Unit `JumpEdgeTest`: a 2-block stone rise passes for an adult and a hatchling Gallimimus (default (b)) and for an adult at size ratio 1.2; a 2.5-block and a 3-block rise fail for all three; a 2-block rise topped by an oak fence, a cobblestone wall, an open and a closed gate, or a Low Security post fails; a fence 1 block beside the landing fails; a slab-topped landing fails. Unit: `two_block_jump` true on Triceratops fails the file. Unit, node expansion: the same plateau node reached from above by walking has no jump edge (no launch, cost of a flat step), reached from below has one. GameTest: an adult Velociraptor reaches food on a 2-block ledge with no ramp; with a 1.5-block fence in front of the same ledge it does not jump. A Gallimimus in a Low Security paddock, food outside, a 2-block mound touching the fence and a second one 2 blocks from it: it never leaves in 6,000 ticks. A path planned over a jump edge, then a gate placed in its swept volume: no launch, a new path. A hatchling Gallimimus jumps a 2-block rise (default (b)). A Velociraptor and a Gallimimus lacking a jump edge never jump.
- Cost: only for the two species; a candidate only for a direction where vanilla gave no usable node, ≤ 4 per expanded node; each candidate reads ≤ (ceil(width) + 3)² × (ceil(height) + 4) blocks, failed candidates included; all inside vanilla's per-path node cap, apart from the herd's 2-fallback-searches limit (that counts searches). GameTest, cost: 100 Gallimimus on rough terrain for 1,200 ticks, counters for node expansions, jump candidates, block reads and refusals; recorded before and after the change.

#### 3. Agility gene (N29)
**In game.** A Velociraptor edited to Agility +30 % turns noticeably tighter in a chase; one bred down turns wider. An unedited animal turns as today. Young inherit the gene.
```
Gene registry (F1.5): new number gene `agility`, group core stats (with speed), editable from 70 % DNA with the
  normal slider range (±10 % at 70 % to ±30 % at 100 %), inherited by D428 (midpoint plus the parents' spread).
Effect (D5 registry, D30: gene and curve in Java): effect 6, turn rate, gene agility, MULTIPLY:
  tuning.agilityFactor = 1 + spread × u, u = clamp(gene % ÷ 100, −1, 1)   (cached; D5 generation rule)
  maxTurn = species movement.turn_rate_deg_per_tick (read live from SpeciesData) × tuning.agilityFactor
  So the species range is base × (1 − spread) to base × (1 + spread); a species-only pack reload takes effect at
  once, as only the factor is cached. No clone variation (D5: it reads the gene).
Readers, all with the same maxTurn: Dinosaur.MAX_TURN_PER_TICK (10°, a constant today) is removed;
  ContextSteering's turn cost (MAX_TURN_DEGREES) and TurnEasing.yawStep take maxTurn as a parameter;
  BODY_MAX_STEP becomes max(15°, 1.5 × maxTurn) so the body can still catch up. D346's fall with ground speed
  applies on top of maxTurn (the cap before the speed scaling), so a standing animal still steps through a turn.
```
- Sequencer: the chromosome grid has an "Agility" bar in the core-stats group; the gene control shows the number slider and the donor chips; the Basic view effect panel shows "Agility +12 %"; the hover line reads "Agility · turns faster or slower". New language keys, no new art (the bar and slider are code-drawn).
- Values: spread 0.3 Nublar's own (the mod's turn aptitude spans 3.5 to 9.5° per tick, `physics.json:278-282`, not taken); species base 10° per tick for all six (the built constant).
- Keys: species `movement.turn_rate_deg_per_tick`, number 2..30, optional, default 10. TOML `genes.agility.turn_rate_spread`, double 0..0.6, default 0.3, clamps (≤ 0.6 keeps 1.5 × maxTurn ≥ 15° useful).
- Tests: Unit (D5 suite): gene 0 gives the species base exactly; +100 % gives 13°, −100 % gives 7°; spread 0 gives the base; species bases 8 and 12 at +100 % give 10.4 and 15.6. Unit: a species reload from base 10 to 12 with no config change gives 13 → 15.6 at +100 %. Unit `ContextSteering`: maxTurn 13 → a heading 13° off has no turn cost; maxTurn 7 → it costs 6 × 0.002. Unit `TurnEasing`: maxTurn 13 lands on a 90° target with no overshoot and the body catches up; at walk-pace ground speed the step is the D346 share of 13. Unit, breeding with fixed draws (D428): parents +30 % and −10 %, draw mean 0.8 → young +22 %, mean 0.5 → +10 %. GameTest: the young's egg stores +22 %, the hatched animal keeps it, save and load keep it. GameTest: a sequencer edit to +20 % gives agilityFactor 1.06 on the next tuning build. GameTest: two Velociraptors, Agility +30 % and −30 %, ordered to the same 120° turn at run speed: the first finishes in fewer ticks. Unit: the gene list holds `agility`; an old genome without it reads 0.
- Cost: one multiply per tuning rebuild (D5) and one per maxTurn read, none per tick beyond reading a field.

#### 4. Sleep debt (N28)
**In game.** A raptor kept awake through one night recovers its stamina at half speed the next day, as today; kept awake through a second night, at 30 %. Once it has slept a full sleep, it recovers at normal speed again. Sleep alone does not lift the penalty: a short nap does not.
```
State (saved on the animal): SleepDebt double 0..1; SleepDebtWindow long, the start game time of the last window
  already settled; the F2.4 full-sleep count of the current window and that window's start (saved with it; if
  F2.4 does not save its count, this adds SleepWindowStart and SleepWindowTicks). Not synced (the tired icon shows).
Full sleep (F2.4 count, D272: total sleep ≥ sleep.full_share of the animal's own window, rouses do not reset it):
  the tick the count first reaches the share in window W → sleepDebt = 0, SleepDebtWindow = W.
Window end (the first server tick at or after the end of W, and once on load):
  SleepDebtWindow == W → nothing (already settled); else sleepDebt = min(1, sleepDebt + per_missed_window),
  SleepDebtWindow = W. So each window is settled once: a reload, a rouse or a repeated event cannot charge twice.
  A window that started and ended while the animal was unloaded is not charged (it lived none of it).
  Old save (no SleepDebtWindow): sleepDebt 0, SleepDebtWindow = the current window's start if one runs, else the
  last ended window's.
Stamina recovery (F2.4, each recovery step): rate = the F2.4 rate (120 s at rest, 240 s walking, D260)
  × (1 − (1 − recovery_floor) × sleepDebt), awake or asleep. D105's separate halving is replaced by this factor;
  D105's tired rule (contentment rest part ≤ 50 until the next full sleep) stays and ends on the same event.
```
- Values: floor 0.3 decided (N28; the mod: `spent_regen` 0.3, `mind.json:139-142`, applied as 1 − 0.7 × fatigue, `FaunaStaminaSystem.java:41-44`). Debt per missed window 5/7 is Nublar's own calibration so one missed window gives exactly D105's 0.5 and two reach the floor.
- Keys: TOML `needs.sleep_debt.recovery_floor` double 0..1, 0.3; `needs.sleep_debt.per_missed_window` double 0..1, default 5/7 (written as 0.7142857142857143, the code constant 5.0 / 7.0); clamp.
- Tests: Unit `SleepDebtTest`: debt 0, 5/7, 1 → factor 1, 0.5 (± 1e-9), 0.3; settling window W twice charges once; a full sleep mid-window clears the debt at once and the window end adds nothing; three naps adding to 0.6 of the window → full; 1,200 ticks of a 2,000-tick nap window → full; 1,000 of an 8,000-tick window cut by damage → missed. GameTest: a raptor kept awake one window regains half the stamina of a rested one over 1,200 ticks (± 5 %), after two windows 30 %; a raptor with debt 5/7 asleep recovers at half rate until its count reaches the share, then at full rate. GameTest, reload: at 59 % of the share, save and load, then 2 % more sleep → debt 0; reload after a window end but before it is settled → charged once; reload after it is settled → not charged again; an old save loads with debt 0.
- Cost: one event per animal per window and one at full sleep; one multiply per recovery step. Nothing per tick added.

**Cost at 100 animals.** Reverse and jump work runs only for the animals that start one; jump candidates sit inside vanilla's per-path node cap and are measured by the cost GameTest. Agility and sleep debt are a multiply each. Nothing grows with herd size squared.

**Do not copy.**
- The mod's reverse is a motor input with no rule of its own for when or how far (`WalkEngine.java:136-143`): here an AI backs at most 3 blocks and only in the situations of Still open 3.
- The mod's hop turns only an input path type FENCE into BLOCKED before vanilla's node check (`FaunaWalkNodeEvaluator.java:158-160`); that is no test of the whole jump: here the swept volume with a margin, electric posts and wire on the raw state, gates in any state and shapes taller than one block, at planning and at launch.
- The mod scales recovery by fatigue on every awake tick (`FaunaStaminaSystem.java:41-44`), so an animal that missed no sleep recovers slower late in its day: here debt moves only on a missed window or a full sleep. (Its stamina setter runs on regenerating ticks, but the synced value is quantized to 0.5 first, lines 58, 125-127.)

**Art needed.**
- Gallimimus Jump clip: already on the Art list as Missing ("Jump gene"); it now also serves N26. Until then the gait clip plays through the jump.
- Velociraptor Sorna model `jump/fall`: already on the Art list as Needs export. Until then the Sorna model's gait clip plays through the jump.
- No reverse clip: the walk clip plays backward (B125b: no reverse clip requirement).

### D17. Body contact: standing on a back, section push and stuck arrows
Package: F2.1 part B (rules 1, 2: section parts), F2.2 with F2.3 (rule 3: render layer). Each rule stands alone. Builds on the planned F2.1 part B section parts (BL F2.1 "Scope, part B"; none built yet: today `FenceAwareNodeEvaluator` and the main box only): per-section boxes on both sides every tick from the baked pose, IDs `parentId + i + 1`, chunk-section part buckets, "parts receive hits only". Reads D14's `BodyMass.currentKg(animal)`. Follows D485's wound record for rule 3.
Decided (lead, 2026-12-08):
- N34 (rule 1): a player can stand on the back of a large animal while it stands still. Changes F2.1 hit parts ("target only", BL F2.1 "Parts receive hits only").
- N35 (rule 2): each body section gently pushes players and small animals aside, once per creature. Changes F2.1 collision (main box only).
- N36 (rule 3): up to 24 arrows stay stuck where they hit, move with the body and drop off over time. Adds to D7 and D485.
Still open (the builder uses each default until answered):
1. Which animals are "large"? (a) current mass ≥ 2,400 kg (`contact.stand_min_mass_kg`), with D14's proposed masses: every adult Tyrannosaurus, Triceratops and Brachiosaurus, and their young from about 66 %, 58 % and 35 % of adult height; Velociraptor, Dilophosaurus and Gallimimus never; (b) adults only (adult band) of species in the heavy or titanic class; (c) box height ≥ 3 blocks. Recommendation and default: (a).
2. A player who slides off a Brachiosaurus back falls about 5 blocks. (a) normal fall damage; (b) no fall damage for that one fall. Recommendation and default: (a), as for any ledge.
3. Which animals are "small" for the push? (a) a vanilla `Animal` (passive animals, dinosaur young included) whose box height and width are each ≤ 0.5 × the pusher's box height (the box-relative idea of D535's 25 % swallow rule), its own young and small group mates included; (b) as (a), but never the pusher's own young (saved parents) or a member of its group (group ids compared only when both are set). Monsters and other non-animals are never pushed in either. Recommendation and default: (a), the row as written.
4. A still large animal beside a paddock fence: (a) no rule: a player may step from its back over a fence, as from any block pillar; (b) the back does not open within 2 blocks of a fence-like block. Recommendation and default: (a), the row as written.
5. End of a stuck arrow: (a) it falls off visibly (client only, up to 20 ticks, then gone; no entity, no item); (b) it vanishes. Recommendation and default: (a), the row's "drop off".
6. A Piercing arrow passes through the body and flies on: (a) it leaves none (it did not stay where it hit); (b) it leaves one stuck arrow in each body it passes. Recommendation and default: (a).
7. On death: (a) the arrows go with the animal; the carcass (`CarcassEntity`, a plain entity, BL:3632) shows none; (b) the carcass keeps and draws them (needs a section-aware carcass renderer). Recommendation and default: (a).

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `BACK_OPEN` | boolean | synced entity data, written on change only |
| `stillSince` | long game time | field, not saved |
| `standers` | set of player UUIDs, ≤ players online | server field, not saved; a player leaves it at once on jump-off, dimension change, logout, spectator |
| `StuckArrows` | ≤ 24 × (part byte, rest-frame point 3 × short, direction 2 bytes, kind byte), oldest first | saved (NBT `StuckArrows`); sent whole on change and to a new tracker when not empty |
| `arrowDropAnchor` | long game time; unset while the list is empty | saved with the list |
| part layout column `walkable` | boolean per section | F2.1 part layout table: true for the two torso sections only |
Pure rules: `BackRules` (open, flank pick), `SectionPush` (pick, guard, vector), `StuckArrowList` (add, evict, drop catch-up). Final utility classes or records; the list is an immutable record replaced on change.

#### 1. Standing on a back (N34)
**In game.** A keeper jumps onto a still Triceratops and stands on its back. When the animal starts to walk, the back stops holding the keeper, who slides off the nearer flank and lands beside it. A keeper who walks into the animal's side or stands under a Brachiosaurus passes through as today.
```
Server, every tick (in the existing movement tick, no scan):
  qualifies = alive, not dying, not ridden, onGround, waterMode != SWIM (D15),
              BodyMass.currentKg(animal) ≥ stand_min_mass_kg (D14; Still open 1)
  still     = horizontal ground speed < 0.015 blocks/tick (MovementGait.MOVING_SPEED), |vy| < 0.01 (not falling
              or sliding), yaw change ≤ 2°/tick, and the move control has no operation (move, REVERSE, jump)
              and no turn intent
  stillSince = still ? (stillSince or now) : unset
  open = qualifies AND still AND now − stillSince ≥ open_delay_ticks
  Close before motion: on the tick a move or turn intent appears while BACK_OPEN is set, BACK_OPEN is cleared and
  the move starts on the next tick, so a moving back never carries or lifts a player.
  BACK_OPEN changes → set synced data (one packet per change).
Both sides: a walkable part's canBeCollidedWith(mover) is true only while BACK_OPEN, mover is a Player that is not
  a spectator, not flying, not fall-flying, not riding, AND mover's box bottom ≥ the part's box top − 0.01. Vanilla
  collides with the part's whole box (EntityGetter.java:54-69, Entity.java:2358-2364); the last test makes it
  one-way, so it holds only a player already above the back: sides and underside stay open.
Server contact: each tick, for an open animal, each server player within its union box + 2 blocks whose feet are
  within 0.05 above a walkable part's top and over it → standers. Vanilla's floating check reads the previous
  verticalCollisionBelow and noBlocksAround, which reads blocks only (ServerGamePacketListenerImpl.java:524-527,
  1135-1171), so a still player on a back would read as floating. A common mixin on noBlocksAround returns false
  for a player in some animal's standers (both loaders; verify the target at build).
Release (server): BACK_OPEN goes false → for each stander: slide of slide_speed toward the nearer flank
  (perpendicular to the body yaw, side of the player's offset), if rule 2's guard passes for that push; else the
  other flank; else no slide (the player drops through the non-solid body to the ground under it). The push goes
  to the client as vanilla knockback does (velocity set and marked hurt: one motion packet). standers cleared.
  Then normal gravity and fall damage (Still open 2).
Never: other mobs stand on backs (only players collide); the main box and non-walkable parts stay non-solid.
```
- Values: 1-block margin and 10-tick hold in the mod (`FaunaMultipartComponent.java:177-185, 215-231`) are not needed here (the flag does not depend on a player above); open delay 10 ticks, 2° per tick, slide 0.3 blocks/tick, 0.05 stand tolerance Nublar's own.
- Tests: GameTest, a still adult Triceratops: a test player placed above its torso lands on it and stays 100 ticks and is in `standers`. The animal walks → `BACK_OPEN` false before its first moving tick (the player is carried ≤ 0.01 blocks); the player ends on the ground within 40 ticks, beside the body. Beside a Low Security fence on the near flank, the slide goes to the far flank. A player walking into the torso's side and a player jumping up under a Brachiosaurus belly pass through. A Triceratops dropped from 3 blocks and one sliding after a hit do not open. A Velociraptor and a Triceratops hatchling never open. A zombie dropped on the open back falls through. Unit: with a pack that sets the heavy class mass to 3,000 kg, the line stays at 2,400 (a 2,500 kg Triceratops opens); `stand_min_mass_kg` 3,000 closes it. Client GameTest (hidden desktop, a real client, the server's flight setting off): the player stands on a Brachiosaurus back 200 ticks (past vanilla's 80-tick floating limit) with no kick and no rubber-band; jumps and lands on it again; walks off the edge and falls; changes dimension while on it → no longer a stander.
- Cost: per animal per tick a few compares; per open animal ≤ players-online tests per tick; one packet per open or close. Collision work only for players above an open back.

#### 2. Section push (N35)
**In game.** A Brachiosaurus that turns its long tail near a keeper nudges the keeper aside instead of passing through. Chickens by a Triceratops's legs get edged away, also when a chicken walks into the leg of a standing Triceratops. A herd of Gallimimus walking in a column keeps its spacing as today, and nobody is ever pushed into a live fence or off a cliff.
```
Dinosaur.pushEntities: super.pushEntities() first, unchanged: vanilla's main-box push, both ways, and entity
  cramming (LivingEntity.java:3203-3225, Entity.java:1863-1888). F2.5 relies on it ("Vanilla pushing keeps bodies
  apart", BL F2.5 Paths and stuck). Parts are never pushable and never push (isPushable false), so no vanilla push
  reaches a part. Section push owns only pairs whose main boxes do not touch this step: one impulse owner per pair.
Server, a contact pass per level every push_period_ticks, spread over the ticks by chunk-section hash:
  for each chunk section that holds parts (F2.1 part buckets): a transient 2-block cell grid of its parts;
  candidates = one typed query for vanilla Animal over that section (the class-indexed section storage), kept when
    small (Still open 3), not riding, not a spectator, not a part;
  for each candidate c: the parts in the cells c's box grown by push_margin covers, skipping c's own parts and
    parts whose parent's main box touches c (vanilla owns that pair); per parent, the one part whose grown box
    intersects c and whose centre is nearest c's centre (never the main box, never the first found);
    one push per parent per candidate per pass.
  This covers a moving body and a still body that a moving candidate walks into.
Client, every tick: candidates = the local player only (vanilla: the client pushes only its local player,
  ClientLevel.java:543-548; player motion is client-owned), against this animal's parts, the same pick.
For each picked pair: v = horizontal (c − centre of the part) per axis × min(1, 1 ÷ distance) × push_speed
  guard(c, v) → c.push(v) — never the pusher (one-way), never vertical.
guard(c, v) (server for animals, client for the local player; also the rule 1 slide):
  d = (c's current velocity + v) × 2.2 (ground drag: an impulse travels ≈ 1 ÷ (1 − 0.546) of itself), at least
  0.5 blocks along v. Sweep c's box from where it is to where d puts it, sampled every 0.25 blocks. Refuse when any
  block cell the swept box touches is fence-like (D387 test, electric posts and wire on the raw state, gates in any
  state), fire, lava, cactus, powder snow or in tag projectnublar:no_push_into, or when the ground under any sample
  centre is more than 1 block below c's feet (no push off a ledge, none into the void).
```
- Values: margin 0.2 blocks and 0.05 blocks/tick per axis × min(1, 1/distance), once per target per pass (`FaunaMultipartComponent.java:233-262`); period 4 ticks for animals Nublar's own (players every tick, as vanilla); 2-block cells, 0.25-block samples, drag 0.546 (vanilla ground friction 0.6 × 0.91).
- Player pushes stay client-side as vanilla's are: the server does not compute or check them (a push only moves the pushed player, so ignoring it gains nothing). The client uses the server's values (server config, below).
- Tests: Unit `SectionPushTest`: a target touching three sections gets one push, from the part nearest its centre; a target touching the main box gets none from section push; the vector never passes 0.05 per axis; a target with a lava block 0.4 blocks along v gets none; a target already moving 0.1 blocks/tick toward a fence 0.6 blocks away gets none; a diagonal push past a wire cell gets none; a 2-block drop along v gets none; an animal never picks its own parts. Unit: no_push_into with a misspelled required id → the tag fails to load (logged) and the core checks still refuse lava and a Low Security post; an optional entry for a missing mod block → the tag loads with the rest. GameTest: a chicken beside a walking Triceratops leg moves away and is pushed ≤ 1 time per period; a chicken walking into the tail of a standing Brachiosaurus is pushed; a chicken between a Triceratops and a Low Security fence is not pushed toward the fence; a silverfish and a baby zombie are not pushed; a Triceratops hatchling beside its mother is pushed (default (a)); two Gallimimus with no group are each handled once per pass; a herd of 20 Gallimimus in a column: spacing as before (vanilla push kept), 0 section pushes between adults (not small), and cramming still hurts at the game rule's count. GameTest, both entities: a Gallimimus whose main box and leg part both touch a chicken gives one vanilla impulse each way and no section impulse. Client GameTest: the local player at a Brachiosaurus tail tip is nudged once per tick at most and ends on the inside of the fence behind it, also with a diagonal contact and while walking toward the fence; a client whose own TOML holds push_speed 0.1 uses the server's 0.05.
- Cost: server, per pass, per section holding parts: one grid insert per part, one typed Animal query (dinosaurs in it visited once and dropped by a size compare), per small candidate ≤ 8 cells of parts. Linear in animals plus candidates; no pair loop. GameTest, cost: 50 and 100 Gallimimus in one pen, 20 chickens, 3 players, 1,200 ticks: counters for candidate visits, pairs after dedup, box tests, still animals touched, and the worst tick; the worst tick at 100 stays ≤ 2.2 × the worst at 50.

#### 3. Stuck arrows (N36)
**In game.** Arrows shot into a Triceratops stay in its flank, neck or leg where they hit and move with that part as it walks. With many arrows in it, they fall out faster; a single arrow stays about half a minute, then drops off.
```
Server, on damage that lands (the F2.1 part damage event, the same one D485 uses for a wound):
  cap = arrow_max (read now). cap > 0, direct entity an AbstractArrow (arrow, spectral, tipped), not a trident,
  pierce level 0 (Still open 6) → add (part id of the hit part, the arrow's position in that part's rest frame and
  its motion direction there, both in unscaled model units (÷ growth scale), kind normal | spectral | tipped).
  With the far layout the part stands for all the sections it replaces (D485); the client resolves the bone.
  Insert: while size ≥ cap remove the oldest; append. List was empty → arrowDropAnchor = now.
  An insert never moves the anchor. Mark dirty.
Drop, checked every 20 ticks phased by entity id (≤ 19 ticks late against intervals ≥ 120) and once on load:
  while list not empty and now ≥ anchor + interval(count): anchor += interval(count); remove the oldest; mark dirty.
  Empty → anchor unset.
Load: decode refuses > 24 entries; trim the oldest beyond the current cap (0 clears); then the drop catch-up.
  A cap lowered by a config reload trims at the animal's next drop check.
Send: dirty → one packet with the whole list at the end of the server tick (hits in one tick send once);
  start tracking → one snapshot, only when the list is not empty.
Arrow item: the arrow is discarded on hit as vanilla does for pierce 0 (AbstractArrow.java:494-496); nothing
  spawns, so the list is never ammunition. Vanilla's arrow count (AbstractArrow.java:461-468) stays as vanilla keeps
  it; only AvatarRenderer draws it (ArrowLayer), so a dinosaur shows one arrow per lodged hit.
Death: Still open 7, default (a): the list goes with the animal.
Client: StuckArrowLayer, a GeckoLib 5 GeoRenderLayer in the F2.3 code-layer order after the skin and wound layers.
  The list goes into the render state through a GeckoLib data ticket (the renderer never reads the entity).
  Per arrow, once per list change or detail switch: from the rest-pose model, the ray from the stored point along
  the stored direction picks the first cube face among the bones of every section the part stands for (the D485
  face pick) → (bone, point on that face). addPerBoneRender (the hook GeckoLib's own BlockAndItemGeoLayer uses) on
  that bone: draw vanilla net.minecraft.client.model.object.projectile.ArrowModel with the vanilla arrow, spectral
  or tipped texture, through a vanilla entity cutout render type. Shaft half inside the skin (start value).
  Drawn within arrow_render_distance only. No own shader. A removed arrow falls off (Still open 5, default (a)).
```
- Values: 24 cap, tridents and piercing arrows excluded, oldest dropped first, interval 20 × max(1, 30 − count) ticks: one arrow 580 ticks, 24 arrows one per 120 ticks (`StuckArrows.java:23-37, 70-72, 99-105`); timers in game time here, not tick count; 20-tick check Nublar's own.
- Tests: Unit `StuckArrowListTest`: the 25th arrow evicts the first; with cap 3 the 4th evicts the first; cap 0 adds nothing; drop interval at 1 and 24 arrows = 580 and 120; a hit every 100 ticks never delays the first drop past anchor + 580; a load 1,600 ticks after the anchor with 5 arrows removes 3 (due at + 500, + 1,020, + 1,560) and keeps 2; a saved list of 10 loads as 4 under cap 4; codec round trip keeps every field; a decode with 25 entries is refused. GameTest: 3 arrows into a Triceratops leg, flank and tail → 3 entries with the right parts; a trident and a Piercing I arrow → none; after 580 ticks (+ ≤ 19) with 1 arrow it is gone; save and reload keep the list and the anchor; 3 hits in one tick → 1 packet; a late tracker gets 1 snapshot, a tracker of an animal with none gets none. GameTest, no ammunition: for ordinary, Infinity, creative and Piercing shots, the player's arrows and the item entities in the area are the same after expiry, eviction, death and reload as right after the shots. Client GameTest: an arrow in a walking Triceratops leg moves with the leg bone (its screen position follows the bone across 20 ticks); with the far layout, an arrow at the tail tip stays at the tip bone (within 0.1 block of its posed point) while the tail bends, and still against a fixed world marker while the animal stands; after a switch to the near layout, and after the animal grows from 0.5 to 0.9, it is on the same bone and face point; a client joining later sees the same arrows.
- Cost: an event per arrow hit; per animal with arrows one compare per 20 ticks (≤ 5 per tick at 100 animals); per change one packet of ≤ 24 × 10 bytes + entity id and count (≤ 250 bytes plus the payload id) to each tracker. Client: one ray pick per arrow per list change; ≤ 24 small models per animal in range; at 100 animals in view within 32 blocks that is ≤ 2,400 arrow models only if every animal is full. GameTest, cost: 100 animals with arrows, between deadlines → no list change, ≤ 5 compares per tick.

**Data and config keys** (TOML server, section `contact`, synced to clients by the config loader as `processor.base_run_time_ticks` is, BL:543; out of range clamps):
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `contact.stand_min_mass_kg` | double | 100..100,000 | 2,400 | clamp; its own line: a change to the heavy class mass (D14) does not move it |
| `contact.stand_open_delay_ticks`, `.slide_speed` | int, double | 0..100, 0..1 | 10, 0.3 | clamp |
| `contact.push_margin`, `.push_speed` | double | 0..0.5, 0..0.1 | 0.2, 0.05 | clamp; push_speed 0 turns rule 2 off |
| `contact.push_period_ticks`, `.push_small_ratio` | int, double | 1..20, 0.1..1 | 4, 0.5 | clamp |
| `contact.arrow_max` | int | 0..24 | 24 | clamp; 0 turns rule 3 off and clears lists on load |
| client TOML `render.arrow_render_distance` | int | 8..64 | 32 | clamp |
Block tag `projectnublar:no_push_into` (magma block, sweet berry bush, wither rose): an extension only; the core guard checks are code and do not depend on it. A vanilla id is a required entry (a misspelling fails this tag only, logged as vanilla does, TagLoader.java:76-110); an id from another mod is written `"required": false` and skipped when missing (TagEntry.java:59-76). The part layout table gets the `walkable` column (bake input, F2.1 part B).

**Cost at 100 animals and 5 players.** Standing: O(1) per animal per tick plus ≤ 5 player tests per open animal. Push: one pass per level per period, linear in animals plus small candidates, measured by the cost GameTest; ≤ 100 one-player tests per client. Arrows: work on hits, ≤ 5 compares per tick, and on drops. No loop over herd pairs: nothing grows with the square of the herd.

**Do not copy.**
- The mod scans every player in the level for every body every tick to decide standing (`FaunaMultipartComponent.java:187-212`): here one synced flag from the animal's own stillness.
- The mod's stuck arrows go on a random cube face from a seed, not where they hit (`StuckArrows.java:23-37`, `StuckArrowLayer.java:74-83`): here the hit point in the part's rest frame.
- The mod syncs arrows as a whole CompoundTag in entity data and drops by `tickCount` phase (`StuckArrows.java:88-89, 102`): here a compact record list, one packet per change, and a game-time anchor.
- The mod's push has no guard against fences or ledges (`FaunaMultipartComponent.java:233-247`): here a guard per target.

**Art needed.** None. Vanilla arrow model and textures.

### D18. Attention: food look and approach, newcomer look, touch look
Package: F2.6 (N2, N12), F2.5 part A (N4); all three write the look of the F2.0 CORE behaviour. Serves: D163, D286, D287, D6 part A, D1 part G, D11, D496 (inputs unchanged). Decided (lead, 2026-12-08):
- N2: a hungry, calm animal turns its head to food a nearby player holds and walks up to be fed (look and approach). Adds to D287.
- N4: herd members near a newcomer look at it once when it joins. Nothing is saved. New.
- N12: an empty-hand touch on a calm animal that knows the player makes it turn and look, at most once per 40 ticks. No trust. New.
Still open:
1. N2: where does a player's held food rank among the F2.4 food sources (dropped items, carcasses, feeders, diet blocks in the grazing band; "the first source with a reachable target wins")? Options: (a) first, within `approach_radius`: a keeper with food beats every other source; (b) after feeders, before diet blocks: a grazing animal walks to the keeper, one with a reachable dropped item, carcass or feeder eats that; (c) last: it walks up only when no other source is reachable, so a herbivore on grass rarely does. The four decided sources keep their order in every option. Recommendation and default until answered: (b).
2. N2: how many animals walk up to one player at once? Options: (a) every eligible animal, as the row says; they stop round the player at the feed stop or where mates block them; (b) one walker per player at a time (the `FoodAttention` lease below), the others keep looking. Recommendation: (b), so a herd does not crowd and push the keeper. Until answered: (a); the server switch `attention.one_walker_per_player` (false) holds the choice.

**What the plan already has.** `DinosaurLookAtTarget` (built, CORE, `Dinosaur.java:1192`) turns the vanilla head yaw and pitch toward `LOOK_TARGET` and stops while resting, drinking or dying. That is server state only: the renderer has no head bone pass (`DinosaurRenderer.java:43-46`), so a look shows on screen only once the F2.3 head-look layer (planned, BL "Head look") spreads that yaw and pitch over the neck. F2.0 has the idle act "look at a mate or a still player within 8 blocks" (`behaviour.look_at_player_radius` 8); `look_at_player` is false for the three carnivores until F2.6 detection fires (BL F2.0). This design adds three short look writers and one FEED walk. No clip and no sound.

**In game.** A keeper holds wheat by the Triceratops pen: two hungry Triceratops turn their heads and walk up; each stops where the keeper can reach it and waits. The keeper feeds one; the other keeps waiting. A stranger who stands with wheat sees a hungry Gallimimus come to the edge of its flight distance and stop; the stranger crouches and it comes the rest of the way. When a new Gallimimus joins a herd, the mates near it glance at it one after another for 2 s. A keeper who knows a raptor clicks it with an empty hand: it turns its head to them.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `LOOK_TARGET` | vanilla memory, written with an expiry | server memory (existing) |
| `attention` | (kind FOOD / NEWCOMER / TOUCH, target entity id, the tracker object written, until long) or empty | field on the animal, not saved |
| `pendingNewcomerLooks` | ≤ 4 entries (newcomer id, startAt long, until long); a fifth drops the oldest | field on the animal, not saved |
| approach run | (holder UUID, stop kind FEED / EDGE, lastPathAt long, lastPathPos, lastSeenAt long, waitStart long or unset) | fields on `ApproachFoodHolder`, not saved |
| `blockedHolders` | ≤ 2 entries (player UUID, until long), oldest out | field on the animal, not saved |
| `FoodAttention` | per level: player UUID → (animal UUID, until long); used only when `one_walker_per_player` is true | server, not saved; entry removed on logout, dimension change, animal removal, level unload |
| `FOOD_APPROACH_COOLDOWN` | unit memory, expiry `approach_cooldown_ticks` | server memory |
| `touchLookUntil` | long game time; 0 = none | saved on the animal (NBT `TouchLookUntil`) |
`AttentionKind` is an enum with an explicit priority (never `ordinal()`). Eligibility rules sit in a pure `AttentionRules` class. "Calm" here is stress < 20, the plan's taming meaning (D287, D1 part A), not the CALM band.

**Update.**
```
A. Look writer (all three). look(a, kind, target, ticks) -> boolean:
   false if a is asleep, resting, drinking, dying, downed (D12), in AVOID, FIGHT or HUNT, or in a threat display.
   owned = a.attention is set, not expired, and LOOK_TARGET holds the very tracker object a.attention wrote
     (reference compare). LOOK_TARGET set and not owned -> false (a feeder, water or food walk, a contest
     face-off or a D10 noise glance wrote it); attention set but not owned -> clear attention.
   owned by a kind of higher priority (TOUCH > FOOD > NEWCOMER) -> false.
   else t = new EntityTracker(target, true); LOOK_TARGET = t with expiry ticks; a.attention = (kind, target,
     t, now + ticks); true. A refresh of the same kind and target, while owned, rewrites the expiry of t only.
   Callers act on true only: no cooldown, lease, queue entry or walk starts on false.
B. Food look (N2). F2.6 player sensor, every 20 ticks, first due phased by id. For each player p within
   food_look_radius with sees(a, p) (D10); a species with `look_at_player` false also needs a live awareness
   episode in which a D10 roll noticed p (BL F2.0; sees() alone is not a notice):
     offer(a, p) = the first hand in vanilla order (main, then off) whose stack passes
       FeedResolver.wouldAccept(a, p, stack): D6 part A steps 1 to 5 as a dry run (in a dinosaur diet; stress
       < 20; in this species' diet with a diet value > 0, G21a; its refused food only in URGENT or HARMFUL;
       hunger <= 0.75; no animal-wide feed cooldown). No write. D6 step 0 (owner care of a downed animal)
       stays a feed-only path: a downed animal gets no attention (part A).
     eligible(a, p) = a awake, not downed, not in AVOID/FIGHT/HUNT, offer(a, p) exists.
   Glance: the nearest eligible p, look or refresh (FOOD, p, look_ticks). A running approach looks at its holder.
C. Approach (N2). `ApproachFoodHolder`, a FEED behaviour at the rank of Still open 1 (default: after feeders,
   before diet blocks). Holder: the nearest eligible p within approach_radius that is not in blockedHolders and,
   with one_walker_per_player, whose FoodAttention entry is free, expired or a's. Any species, any age
   (hatchlings need feeding, BL F2.0 Babies). Start, all true:
   - x = ReactionRule.resolve(a, p) (D1 part G). Exempt (owner, keeper line, D287) -> stop kind FEED;
     not exempt -> EDGE: the walk never brings p inside x.r, so it starts no warning or flight;
   - ladder: REST not running; a tame on "stay" may go and returns to its saved spot after (D108, as for food
     and water); a follower on a roaming journey only in the URGENT hunger band (BL F2.0);
   - no FOOD_APPROACH_COOLDOWN; look or refresh (FOOD, p, look_ticks) is true; then take the lease if used.
   runFor(approach_max_ticks). shouldKeepRunning, each tick: p online, same level, alive; eligible(a, p); lease
   still a's (if used; refreshed to now + 40 only when it holds a's UUID); no higher activity; p within
   approach_give_up; lastSeenAt (set by part B's pass when sees(a, p)) within 40 ticks; stop kind re-read every 20 ticks (p crouches with food ->
   FEED; p stands up -> EDGE). FOOD look refreshed every 20 ticks.
   Path: request a path to p when none is live or p moved > 2 blocks since lastPathPos, at most once per 20
   ticks, through the need-walk budget. A budget refusal stays queued and the run goes on; no path, or a path
   whose end cannot meet the stop, is a path failure.
   FEED stop: stop steering when p.isWithinEntityInteractionRange(box, 0) holds for one of a's hit-part boxes
   (the main box until F2.1 parts exist) and the box gap to p is >= approach_min_gap; face p, wait.
   EDGE stop: stop when p's distance, as D1 part G measures it, is <= x.r + approach_edge_margin; face p, wait.
   End (stop): release the lease only if it holds a's UUID; clear WALK_TARGET if this behaviour wrote it; a
   stay tame walks back to its spot. Every end except an accepted feed sets FOOD_APPROACH_COOLDOWN; a path
   failure also puts (p, now + approach_cooldown_ticks) in blockedHolders, so the next start may take another
   holder. Ends: an accepted D6 feed of a; eligible false; at a FEED stop p no longer exempt and inside x.r
   (D1 part G then warns or the flee starts, as decided: D287 "any other act"); give-up distance or 40 ticks
   unseen; a higher activity; path failure; approach_wait_ticks at a stop with no feed; approach_max_ticks.
   No end changes stress, trust or fear.
D. Newcomer look (N4). After each successful GroupManager change, one join event (entrants, residents), residents =
   the target group's members before the change: tryJoin -> ({joiner}, members); tryMerge -> (moved members,
   `into`'s members before the move); create -> two events, each founder the resident of the other. JoinGroup's
   roam-free join (D11) uses tryJoin; D20 part F uses GroupManager.transfer -> ({newcomer}, members), which
   fires once and only on success. Each event is handled once, in its tick; a later rejoin is
   a new event. Sample: up to newcomer_scan_max entrants nearest the first entrant (one pass over the entrants).
   For each resident m, awake and not downed: n = the nearest sampled entrant within newcomer_radius of m, else
   skip; queue (n, startAt = now + (m.id mod 20), until = startAt + look_ticks) unless n is already queued.
   CORE, the head entry with startAt <= now: n present and sees(m, n) -> look(m, NEWCOMER, n, until - now);
   in every case the entry leaves the queue. The next entry starts no earlier than the last one's until; an
   entry past its until drops. A reload drops the queue.
E. Touch look (N12). Server, vanilla entity interaction, a MAIN_HAND message with an empty main hand, one per
   player per animal per tick (the D11 guard). touchLook(a, p): eligible when a is awake, not downed, stress < 20,
   not in AVOID/FIGHT/HUNT, not in a threat display, D6 KNOWS_YOU holds for p (familiarity >= 50, trust >= 50,
   fear < 10) and now >= a.touchLookUntil. Then if look(a, TOUCH, p, look_ticks): touchLookUntil = now +
   touch_cooldown_ticks. No trust, familiarity, fear or stress change on any path.
   1 owner: D11 (sneak-use, plain use while armed) and the D496 order cycle run unchanged; when their step
     accepts the use (no failure message), touchLook(a, p) also runs. It never changes their result.
   2 non-owner, sneaking or not, off hand empty: touchLook(a, p); SUCCESS when it looked, else PASS.
   3 non-owner, an item in the off hand: PASS, no touch; the off-hand message that follows acts (D6 feed, or
     vanilla).
   Client prediction (it decides whether vanilla `Minecraft.startUseItem` sends the off-hand message): an empty
   main hand on a dinosaur returns CONSUME when the off hand is empty or the local player is the synced owner
   (one act per click, D434), else PASS.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Food look radius | 8 | blocks | Who glances at the bucket | BL F2.0 `look_at_player_radius` 8; the mod adds offers from every visible holder (Perception.java:59) |
| Look hold | 40, refreshed per 20-tick pass | ticks | A glance, not a stare | Nublar's own; the mod notes a look every 60 ticks at standoff (SniffHandoff.java:45) |
| Calm | stress < 20 | points | Same line as hand feeding | D287, D1 part A |
| Approach radius, give-up | 8, 10 | blocks | Only a near animal walks over | Nublar's own |
| Feed stop, minimum gap | vanilla entity interaction range from the player's eyes to a part box (3), never closer than 1.0 | blocks | Stops where the hand reaches, never pushes | `Player.isWithinEntityInteractionRange` (26.2 `Player.java:1979-1985`); gap Nublar's own; the mod stops at max(4, 0.8 × personal space, 0.3 × sight × guardedness), easing to 4 with trust (Crowding.java:43-48, CrowdingTuning.java:9-13), arrived within standoff + 0.25, + 0.5 once asking (Solicit.java:57) |
| Edge margin | 1.0 | blocks beyond the D1 line | A stranger is met at the edge, not warned | Nublar's own |
| Approach speed | 0.6 | speed setting | A slow, readable walk | herd graze walk (`FollowFormation.java:51`); the mod walks at pace 0.3 (Solicit.java:66) |
| Wait at the stop, longest walk, cooldown | 200, 600, 1,200 | ticks | No begging loop | Nublar's own |
| Newcomer look radius, entrants sampled, queue | 16, 8, 4 | blocks, entrants, entries | Nearby mates only; a merge costs one look per resident | Nublar's own |
| Touch cooldown | 40 | ticks, never below | Clicking does not spin the head | N12; the mod's pet reach is 6 blocks (PetTuning.java:7), not taken: vanilla reach |
| Knows the player | familiarity 50, trust 50, fear < 10 | points | Same line as the D6 "Knows you" text | D6 |

**Data and config keys.** No species key: `look_at_player` (F2.0) is read as is. TOML, server; out-of-range values clamp unless stated.
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `attention.food_look_radius`, `.approach_radius` | double | 2..16 | 8, 8 | clamp |
| `attention.approach_give_up` | double | 3..24 | 10 | must exceed `approach_radius`, else radius + 2 |
| `attention.approach_min_gap`, `.approach_edge_margin` | double | 0.5..2.5, 0..4 | 1.0, 1.0 | clamp |
| `attention.approach_speed` | double | 0.2..1.2 | 0.6 | clamp |
| `attention.look_ticks` | int | 10..200 | 40 | clamp |
| `attention.touch_cooldown_ticks` | int | 40..1,200 | 40 | clamp (N12: never below 40) |
| `attention.approach_wait_ticks`, `.approach_max_ticks`, `.approach_cooldown_ticks` | int | 20..1,200, 100..2,400, 0..24,000 | 200, 600, 1,200 | wait < max, else both default |
| `attention.newcomer_radius`, `.newcomer_scan_max` | double, int | 4..32, 1..16 | 16, 8 | clamp |
| `attention.one_walker_per_player` | boolean | | false | Still open 2 |

**Tests.** Each asserts the look or walk first, then the bound. Fixtures set stress, hunger, D1 rows (trust, familiarity, fear), detection and growth; foods are from the species' diet file.
- Unit `AttentionRules`: TOUCH beats FOOD beats NEWCOMER; look() returns false and writes nothing while LOOK_TARGET holds a tracker it did not write; a refresh after another writer replaced the tracker leaves it and clears attention; `wouldAccept` false at hunger 0.8, inside the feed cooldown, at stress 20, for a refused food above URGENT, for a diet item of value 0; `offer` takes the off hand when the main hand holds a refused food and the off hand a plain one.
- GameTest (server state): Triceratops at hunger 0.5, a keeper (D1 known 60, fear 0) holds wheat at 6 blocks → LOOK_TARGET tracks the keeper inside 40 ticks; it walks and stops with `isWithinEntityInteractionRange` true and box gap ≥ 1.0; the hand feed is accepted (+10, plain food, D6); no new walk inside the 2,400-tick feed cooldown.
- Client GameTest, written once the F2.3 head-look layer exists: the same scene → the rendered head bone turns to within 20° of the keeper inside 40 ticks.
- GameTest, reaction types (hunger 0.5, stranger trust 0, familiarity 0, fear 0, noticed): crouching with the species' food → a Gallimimus (apple), a Triceratops (wheat), a Velociraptor (chicken) and a hatchling Triceratops each reach the FEED stop with no warning or flight and accept the feed; standing → each stops at the EDGE stop with the player outside r, no warning, no flight; the player then crouches → it comes on to the FEED stop.
- GameTest: the crouching stranger stands up at the FEED stop → the approach ends, cooldown set, the D1 warning (Triceratops) or flight (Gallimimus) follows.
- GameTest, carnivore notice: a Velociraptor with sees() true and a missed roll for the holder → no look, no walk; after a noticed roll → look and walk.
- GameTest, sources (Still open 1 default b): a hungry Gallimimus with a dropped apple at 3 blocks and a keeper with wheat at 6 → eats the apple; on grass with no item, carcass or feeder → walks to the keeper.
- GameTest, ladder: a tame on stay walks to its owner's wheat and back to its saved spot; a journey follower at hunger 0.5 looks and does not walk, at 0.2 walks; a sleeping animal, one at hunger 0.8, at stress 20 → no look, no walk; a hunting raptor → none.
- GameTest, walkers: 6 hungry Gallimimus, one keeper with wheat → all 6 look and all 6 walk, none overlaps the keeper; with `one_walker_per_player` true → exactly 1 walks, and a second keeper → a second walks.
- GameTest, lease (switch true): the walker's path requests are budget-refused for 80 ticks (budget 0 for the test) → it still runs and holds the lease past 60 ticks; a second animal cannot take it; the walker ends → the second takes it within 20 ticks.
- GameTest, holders: keeper A nearer, behind a closed see-through fence; keeper B farther and reachable → it looks at A, the path to A fails, A is blocked, it walks to B, and does not path to A again inside 1,200 ticks.
- GameTest: the keeper walks away to 11 blocks → the approach ends within 20 ticks with cooldown 1,200; a walk waiting 150 ticks at a stop still runs, and ends at 200.
- GameTest, ownership: a feeder walk takes LOOK_TARGET during a food glance → the next pass does not overwrite it; a touch refused because the feeder walk owns the look leaves `touchLookUntil` unchanged.
- GameTest, N4: a groupless Gallimimus joins a herd of 8 → each awake resident within 16 blocks that sees it turns to it once, starts spread over ≤ 20 ticks; one behind a wall or asleep does not; two joiners 5 ticks apart → residents look at both, in order; leave and rejoin → a second round; a merge of 3 into 8 → only the 8 residents look, each at a moved member, and the 3 never look at each other; create → each founder looks at the other; a join at world game time 0 is looked at.
- GameTest, N12: familiarity 60, trust 60, fear 0, empty hands, calm raptor → LOOK_TARGET is the player, also when the non-owner crouches; two players click at ticks 0 and 39 → one look; at 40 → a second; save and reload at tick 20, click at 30 → no look. Trust and familiarity after 4,000 ticks of clicks every 10 ticks equal those of a matched control animal with the player present and no clicks. A stranger → nothing. Non-owner with wheat in the off hand on a Triceratops → the D6 feed happens and no touch look; a torch in the off hand → no touch. Owner: a plain click cycles the order (D496) and looks; a sneak-click arms D11 and looks; a failed confirm (recipient too far) → no look.
- GameTest: stress 20, stress 25, or a threat display → a touch does nothing.
- GameTest, cost: 100 hungry Gallimimus in one herd, 5 players with wheat at the fence for 2,400 ticks → ≥ 1 look and ≥ 1 walk per player first; then part C path requests ≤ 1 per walker per 20 ticks, every search inside the need-walk budget, refused ones queued; a merge of 50 into 50 → ≤ 50 + 8 × 50 distance checks; 0 new packets beyond vanilla head rotation. Timing measured apart.

**Cost.** Part B adds to the existing 20-tick player pass one `sees()` and at most two `wouldAccept` dry runs (resolved diet arrays, F3.3) per player within 8 blocks: for 100 animals and 5 players, phased by id, ≤ 50 cheap checks per tick on average. Part C: walkers ≤ eligible animals within 8 blocks of a holder (default a; ≤ players with the switch), each ≤ 1 path request per 20 ticks, all through the need-walk budget, so search work per tick stays at the budget; linear in walkers. Part D: per join event one pass over the entrants and ≤ 8 distance checks per resident, one `sees()` per queued look at its start, ≤ 4 queued per animal. Part E: event only. No packet: head yaw and pitch use vanilla sync.

**Do not copy.**
- The mod's begging lifts a bid for a non-edible item the animal asked for by touch to at least 0.35 × (1 − the holder's alarm) (BegDrive.java:40-43, 85-90): here only food the D6 resolver would accept.
- The mod's standoff stops at 4 blocks or more (Crowding.java:46-47), outside hand reach: here the walk ends where the feed can happen.
- The mod's inspection walks up to the stranger and may stalk it (SniffHandoff.java:33-34): here a newcomer gets a look only, with no path.
- The mod's petting needs a 10-tick hold and turns the player's camera (PetTuning.java:4, 11): here one click, and the player's view never moves.

**Art needed.** None. All three use the head look. Build dependency, not art: the look shows on screen only after the F2.3 head-look layer; until then it is server head yaw and pitch only, and the GameTests check that state.

### D19. Places: remembered danger and a remembered bed
Package: F2.4 (danger memory, BL "Danger memory"; sleep), F2.5 part A (rest spread, spot picks, journeys), F2.6 (witnesses through D1 part E). Serves: D61, herd decision 28, D108, D384 (one shared retry). Decided (lead, 2026-12-08):
- N6: up to 8 dangerous places per animal, merged within 3 blocks, each for one day; a place where it saw a mate hurt counts; routes cost more near a place; a feeder and an exit stay reachable. Changes D61 (BL F2.4: "a spot where the animal took damage or a group mate died is a soft path cost within 6 blocks. It lasts 24,000 ticks", one spot).
- N10: at rest time an animal checks reachable spots once, prefers a covered one, and returns to it each night while it stays reachable. Changes herd decision 28 ("sleep where they stop") and removes the BL F2.4 and F2.0 "Not in Beta" line "A search for shelter before sleep".
Still open:
1. N10 "covered": does leaf cover count? Options: (a) any block that blocks motion overhead, leaves included, so a tree crown is a bed; (b) solid blocks only, so only a built roof or overhang counts. Recommendation and default until answered: (a).
2. BL F2.4 Sleep says "Sleep starts when ... no danger memory exists", and BL F2.4 calls D61's place memory "Danger memory". With N6, read literally, a herd that saw one mate hurt would not sleep for a day. Options: (a) only an active threat stops sleep (the existing hunter-near check); places only cost routes; (b) a live place within range of the spot where it would lie stops sleep there: rest-spot and bed picks skip such spots (part F), and it sleeps anywhere else; if every spot is inside, it lies where it stands without sleep (lost sleep, D105); (c) any live place stops sleep for the day (the plan line read literally; it conflicts with N10's nightly return). Recommendation and default until answered: (b).
3. N6 prices routes. Should graze spots and a leader's journey targets also avoid places (part D)? Options: (a) no, routes only, as the row says; (b) yes, with the all-skipped fallback, so a herd stops grazing at the gate where a mate was shocked. Recommendation: (b). Until answered: (a).
4. N8 and N10 both claim a juvenile's rest spot: the companion's side (D20 part C) or its own bed? Options: (a) the companion's side first, as D20 part C writes; that night the Bed is neither written nor counted, and the juvenile goes back to it when apart; (b) the Bed first; the companion lies beside it when it can. Recommendation and default until answered: (a).
5. Which damage marks a place? D61 says any damage. Options: (a) every damage type; (b) not starvation, thirst or generic kill, which have no place (tag entries `minecraft:starve`, `minecraft:generic_kill`, and `{"id": "projectnublar:thirst", "required": false}` until F2.4 registers that type). Recommendation: (b). Until answered: (a); the tag `projectnublar:no_danger_place` ships empty.

**In game.** A Gallimimus shocked at the paddock gate walks around that corner for the rest of the day, but still walks through the gate when it is the only way to the feeder. Its mates that saw it happen avoid the corner too. At night a Triceratops herd lies down round its leader, and the members that found a spot under the trees or the barn roof go back to the same spot each night.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `DangerPlaces` | dimension id + ≤ 8 entries (pos packed long, until long game time) | saved on the animal (NBT `DangerPlaces`); dropped on load in another dimension and on a dimension change. Replaces the D61 single spot, which is not built (no migration) |
| `lastOwnMark` | (pos, game time) | field, not saved |
| place impact in the D1 witness queue | (impact id, victim id, victim pos, dimension and hitTime at the hit, attacker id or NONE) | D1 queue, not saved |
| `recentPlaceImpacts` | ≤ 4 (pos, game time), oldest out | field on the victim, not saved |
| `Bed` | (dimension id, pos packed long, covered boolean, failedNights 0..10) or none | saved on the animal (NBT `Bed`) |
| `bedNight` | long: start game time of the sleep window or long rest the last pick ran for | saved |
| `bedTry` | (pos, deadline long) or empty | saved (NBT `BedTry`) |
| roof cache | (column, start height) → covered | `DinoGroup` field for one spread, cleared at its end; not saved |
| spot grid | cell (graze spacing) → reserved spots | `DinoGroup` field, updated on reserve and release; not saved |
Pure rules sit in `DangerRules` (merge, evict, cost) and `BedRules` (choice, covered, failed nights). Nothing is synced.

**Update.**
```
A. Marks (server, event). mark(a, pos, until): until <= now -> no mark. A live place within merge_radius (3D):
   until = max(until, its until), position kept. Else insert; a ninth evicts the earliest until. Expired entries
   drop on every read and on save. A damage type in tag `projectnublar:no_danger_place` (Still open 5) makes no
   mark, for own harm and witnessed harm alike.
   - Own harm: a hurt event: mark(a, a's feet, now + life_ticks), unless lastOwnMark lies within merge_radius
     and is younger than own_gap_ticks.
   - Mate death (D61, unchanged): one pass over the dead animal's group roster: mark(m, victim pos, now + life).
   - Witnessed harm (N6): each hurt of a group member, or of a young with saved parents, records one place impact,
     unless the victim's recentPlaceImpacts holds one within merge_radius younger than witness_gap_ticks. It
     rides D1 part E's incident: same candidates (the victim excluded), budget, urgent rule and flush. An
     attackerless impact is urgent when the victim dies and flushes when the victim leaves the level; D1's
     count map then holds the victim only. Per candidate W and impact: saw = sees(W, victim) at the test tick
     (D10; where D1 tests the same pair in that tick, the sight cache answers). The attacker's visibility does
     not matter for the place; fear stays under D1's own once-per-attacker-key rule. saw -> mark(W, impact pos,
     impact.hitTime + life_ticks), once per (W, impact id), only in W's dimension; an impact with
     hitTime + life_ticks <= now is dropped untested.
B. Route cost. FenceAwareNodeEvaluator, for every path search of animal a with ≥ 1 live place (need walks,
   wanders, journeys, fallback paths, rest and graze walks, flight, D2's far-point run, hunts):
   box = bounds of all places grown by range; a node outside box costs nothing extra; inside,
   extra = max over places of path_cost × (1 − d / range) for d < range (d: node centre to place, 3D).
   It is added to the node's cost malus and never turns a node blocked.
C. Reachability guarantee (a feeder and an exit stay reachable):
   1 the cost is finite, so a costed search finds a path wherever one exists inside its node limit;
   2 one retry per request: a costed search that ends NO_PATH or PARTIAL (end outside the target's close-enough)
     is retried once with the place cost off. Where D384's retry near water applies to the same request, that
     one retry also drops D384's water cost and D15's bank toll: never a second retry. The retry is a new
     search through the same budget, charged by its node limit (BL F2.5). Refused by the budget: DEFERRED, kept
     with its target and run when a slot is free, never a failure (D2 counts a refusal as DELAYED). The request
     ends REACHED, PARTIAL or NO_PATH only after the retry;
   3 places never choose, remove or move a destination unless Still open 3 adds it: food source order, feeder
     and water choice, journey targets and D2's far point are unchanged.
D. Destination picks (Still open 3; off until answered): graze-spot candidates (FollowFormation.pickSpot, 8
   samples) and a leader's journey-target candidates skip a candidate within range of the picker's live places
   (≤ 8 distance checks per candidate); all skipped -> the pick runs again without this filter.
E. Bed: when. Once per sleep window or long rest (herd decision 28: night or long pause), when bedNight differs
   from this rest's start: a herd leader first, at the spread start; each follower in FollowFormation.restSpread's
   once-per-spread pick; a groupless animal, a following tame and a young that follows a parent in a new
   `PickBed` step at REST entry, before it lies down. bedNight = the rest's start (saved: a rouse or a reload
   does not pick again). Not for: a tame on "stay" (D108: it sleeps on its spot; Bed neither used nor written);
   a daytime pause of ≤ 400 ticks (no rest spread: members lie in their slots); an animal already lying.
F. Bed: candidates and choice. Candidates: the Bed (same dimension) and 8 samples: a follower inside herd radius R
   round the leader's chosen spot and within 24 blocks of itself; the leader, a groupless animal and a following
   tame within solo_radius of itself; a young that follows a parent within young_radius of the parent. A test
   may inject the candidates (seeded RandomSource).
   stand(c) = the top of the solid block in c's column within ±1 of the picker's feet (BodyFit's ground rule).
   reach(c) = BodyFit.reachY at stand(c) != NaN for this animal's own box (fit and straight-line reach)
     AND, for a fenced herd, c's column is in the herd's reachable-area fill (BL F2.5, bounded fill of 6,000)
     AND, for a follower, c inside R round the leader's spot AND graze spacing from every reserved spot (the 9
     grid cells round c) AND (Still open 2 default) not within range of a live place. For the Bed only: when only
     the straight-line test fails and the fill (or, unfenced, a path) is the open point, one path search through
     the herd fallback budget decides; refused -> not reached tonight, no failed night.
   covered(c) = a probe of c's column from stand(c) + this animal's height up to roof_reach blocks higher finds a
     block that blocks motion (leaves count, Still open 1); a fluid never counts. ≤ roof_reach reads, cached per
     (column, start height) for the spread.
   Choice, the first that applies:
     1 Bed passes reach and is covered -> Bed.
     2 a covered candidate passes reach -> the roomiest of them; it becomes the Bed when the Bed is absent or
       uncovered (a covered Bed that fails tonight is kept; this spot is for tonight only).
     3 Bed passes reach (uncovered) -> Bed.
     4 the roomiest candidate that passes reach -> tonight only; it becomes the Bed when no Bed exists.
     5 where it stands.
   Failed nights, at most one per night: the Bed fails reach for a reason other than R, spacing or a budget
   refusal -> failedNights += 1 at the pick; a walk to the Bed that misses its deadline -> += 1 at the deadline.
   Lying at the Bed -> failedNights = 0; failedNights reaching fail_nights forgets the Bed. Not counted: a Bed
   outside R (the herd rests elsewhere), a Bed held by another member's reservation, a night beside a companion
   (D20 part C). Neither time nor distance forgets a Bed (N10: while it stays reachable).
   Reserve the chosen spot as the rest spot (group.reserveSpot; the grid updates).
G. Bed: walk and deadline. Walk as today (steer at graze speed 0.6, the herd's budgeted fallback path when stuck).
   bedTry = (spot, deadline), written once at the pick and saved: in a sleep window deadline = min(now +
   deadline_ticks, window end − full_share × window length), never before now (a late pick lies down at once);
   in a long pause now + deadline_ticks. At the deadline, or after 2 failed fallbacks (today's repick count),
   it lies down where it stands (today's "stuck close by: this place is its spot").
H. Spacing and clustering. A bed is an ordinary reserved rest spot: the graze spacing between reserved spots,
   the 0.5-block resting gap (hard minimum w + 0.5 beside a resting body, herd decisions 4 and 24) and the
   10-tick unstack are unchanged. Two beds closer than the graze spacing: the member that picks first keeps
   its bed; the other picks as today and keeps its own bed for later nights.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Places per animal, merge distance | 8, 3 | entries, blocks | One gate cannot fill the memory | N6; the mod: 8 and 3 (KnowTuning.java:35-37, Places.java:60, 71) |
| Place range, life | 6, 24,000 from the hit | blocks, ticks | The soft cost reaches 6 blocks for one day | D61; the mod's mark fades over 6,000 ticks (Places.java:125-130), not taken |
| Path cost | 8 × (1 − d/6) | extra node cost | A detour of a few blocks wins; a long one does not | the mod: 8 × severity × fade × reach (KnowTuning.java:38, Places.java:93-94); severity not taken: a seen hurt counts as its own (N6). The mod adds 0.03 to 0.15 per heard fight, scaled by hearing strength (Places.java:41-48), not taken |
| Own-harm gap, witness gap | 20, 100 | ticks, per place within 3 blocks | Fire or cactus ticks make one mark | Nublar's own |
| Roof reach | 10 | blocks above the body | A tree crown or roof counts | the mod: a solid block within 10 above (api/ShelterProbe.java:25-31) |
| Solo search radius, young radius, candidates | 12, 8, 8 | blocks, blocks, spots | | solo Nublar's own (the mod: min(nav range, sight ÷ 2), Bedding.java:151); young: BL F2.0 Babies (search box 8, lab hatchling 8 blocks); 8 = `HerdArea.SPOT_CANDIDATES` |
| Bed walk deadline | 300, capped to keep full_share of the window | ticks | Never loses the night (a full sleep is 0.6 of the window, D272) | the mod gives up after 300 Rest ticks (Rest.java:58) |
| Failed nights | 3 | nights | A walled-off bed is given up; time alone never forgets it | Nublar's own |
| Bed search | once per rest | | | the mod searches its disk on demand when it has no bed, at most once per 400 ticks (Bedding.java:72-79, RestHandoff.java:27-29), and probes the block it stands on every 100 ticks (Bedding.java:46-52) |

**Data and config keys.** Damage-type tag `projectnublar:no_danger_place`: ships empty (Still open 5); its option (b) entries are required except the thirst type, which is optional until F2.4 registers it. TOML, server; out-of-range values clamp unless stated:
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `danger.max_places` | int | 1..8 | 8 | clamp; a lower value trims on load |
| `danger.merge_radius`, `.range` | double | 0.5..6, 1..16 | 3, 6 | merge < range, else both default |
| `danger.life_ticks` | int | 1,200..72,000 | 24,000 | clamp |
| `danger.path_cost` | double | 0..32 | 8 | clamp; 0 turns route cost off |
| `danger.own_gap_ticks`, `.witness_gap_ticks` | int | 0..200, 0..1,200 | 20, 100 | clamp |
| `bed.roof_reach`, `.solo_radius`, `.young_radius` | int, double, double | 1..32, 4..24, 4..16 | 10, 12, 8 | clamp |
| `bed.deadline_ticks`, `.fail_nights` | int | 60..1,200, 1..10 | 300, 3 | clamp |

**Tests.** Each asserts the mark, cost or bed first, then the bound.
- Unit `DangerRules`: marks 2 blocks apart merge (until = the later, position kept); 4 apart stay two; a ninth evicts the earliest until; a mark with until ≤ now is not made; an entry past `until` is gone on read; cost at d 0, 3, 6 = 8, 4, 0.
- Unit `BedRules`: choice order 1 to 5 with a covered and an uncovered Bed; failed nights count once per night at the pick or the deadline, never for R, spacing, a budget refusal or a companion night; 10 failed nights decode and encode.
- GameTest: a Gallimimus hurt by a cactus row → one place, not one per damage tick; a hit at a second spot 10 blocks away 50 ticks later → a second place; starvation damage → a place (Still open 5 default); with the option (b) tag → none, and the tag loads with the thirst entry missing; a tag with a bad required id fails to load with a log line.
- GameTest: two routes to a feeder, the short one past a place → it takes the long one (≤ 12 blocks longer); the long route walled off → it walks past the place and eats.
- GameTest, guarantee: a paddock whose only gate holds a place and whose node cap makes the costed search fail → one retry without cost reaches the feeder; with the budget full, the retry is DEFERRED and runs later (it arrives; attempts counted, every one inside the budget); near water, one retry drops place and water cost together and no second retry runs; a threat present → the costed flee path goes through the gate and D2 counts no failure.
- GameTest, witness: herd of 6, a mate shocked at a fence (no attacker) → the 3 members with `sees()` of the victim get a place; one behind a wall and one asleep get none; a raptor bite seen → place and D1 fear; a hit from an attacker hidden behind a wall with the victim in view → place, no D1 fear; one raptor hurts mates at two spots 10 blocks apart in one incident → a witness of both gets two places and one D1 award.
- GameTest, delay: a place impact queued behind a full queue for 200 ticks → the place ends at hitTime + 24,000, not later; an impact older than a day when tested → no place. A mate killed by fall damage (no attacker) → urgent: places in that tick.
- GameTest: a mate dies out of sight → every member has a place (D61). An animal moved to the Nether → its places and Bed drop.
- GameTest (Still open 3, option b only): a herd grazing near a place picks no graze spot inside 6 blocks; all 8 candidates inside → it picks anyway.
- GameTest: `/projectnublar debug roundtrip` keeps places, Bed, bedNight and bedTry; after 24,000 ticks the places are gone.
- GameTest, bed (injected candidates: one covered under a leaf canopy, the rest open, all reachable): a Triceratops herd of 5 at night → the member offered the covered spot walks there and lies within 1 block; its Bed holds that spot, covered; save and reload; the next night it lies there again. Cover removed → it uses the spot uncovered while no covered candidate passes; a covered candidate the next night → that one becomes the Bed. A herd leader and a groupless animal each pick and reach their covered spot; a young that follows a parent picks within 8 blocks of it.
- GameTest: the Bed walled off → it lies elsewhere, the Bed kept, failedNights 1; after 3 such nights it is forgotten; a Bed beyond R when the herd rests elsewhere → not used and not counted, the member lies within R. A Bed unused for 4 days and still reachable → used.
- GameTest: a 4-wide and a 2-wide covered gap: the Triceratops does not take the 2-wide one; a covered spot whose route needs a detour around a wall → reached by the Bed's one path search; a pond under an oak crown → the water never counts as a roof; a low roof under a tall canopy → covered.
- GameTest: a pick at window end − 4,000 ticks of an 8,000-tick window caps the deadline at window end − 4,800 (lies down at once); an unbroken window with the bed reached → full sleep (D272) counted apart from the arrival check; a rouse after lying → no new pick.
- GameTest: a tame Triceratops on stay sleeps on its spot with a covered spot 5 blocks away; no Bed written. A following tame picks a Bed.
- GameTest: two members whose beds are 1 block apart → one uses its bed, the other a normal spot, both keep the resting gap, neither counts a failed night.
- GameTest, cost: 100 Gallimimus in one herd, 30 hurt at one fence in one tick → place impacts ≤ 30 and each witness gets its places as D1's budget allows; at the next night's spread: each member visits ≤ 9 candidates, ≤ 9 grid cells per candidate, ≤ 10 roof reads per (column, height) not cached, ≤ 1 path search for its Bed inside the fallback budget; picks spread over ≤ 20 ticks; worst tick and totals reported. Timing measured apart.

**Cost.** Marks: event only; a death costs one roster pass. Place impacts: ≤ 1 per victim per 3-block place per 100 ticks; each rides D1's queue and budget (512 tests per tick) with one `sees(W, victim)` per candidate, a sight-cache hit where D1 tests the same pair. Unbudgeted work follows D1's urgent and flush bound: for k members of one herd killed in one tick, ≤ G × k extra `sees()` calls, nearly all cache hits. Route cost: one box test per node, ≤ 8 distance checks inside it, only for animals with places; at most one retry per request, through the budget. Beds: once per rest per animal, picks phased by id over ≤ 20 ticks (100 members: ≤ 5 per tick); per member ≤ 9 candidates × (≤ 9 grid cells, each holding a few spots because spots keep the graze spacing; ≤ 10 roof reads, cached; the existing reach test), and ≤ 1 path search for its Bed in the fallback budget (2 per herd per tick). The spot grid replaces the all-pairs spacing scan, so a 100-member spread grows linearly. At 100 animals: ≤ 800 places (≈ 14 KB saved). Nothing grows with the square of the herd.

**Do not copy.**
- The mod marks a place for every fight it only hears (Places.java:44-49): here only harm the animal took or saw.
- The mod's marks fade over 6,000 ticks and the weakest is evicted (Places.java:71-80, 125-130): here D61's full day, the oldest out.
- The mod scans every 2-block cell of a disk for roofs (Bedding.java:97-120): here 9 candidates with a bounded column probe once per rest.
- The mod's remembered bed is never saved, so a reload forgets it (G37: the bed codec has no save caller): here it is saved.

**Art needed.** No new art. Existing art-list rows that this design leans on stay open and are not blockers; bed choice, arrival and sleep state are tested without visuals, and a visible rest is checked only on a rig whose rest pose is Done: Dilophosaurus `sleep`, `restidle` (Placeholder) and Sit (rest) (Needs conversion); Triceratops Rest idle, Get up, Sleep (Placeholder); Brachiosaurus Rest idle, Rest (lie down), Sleep (Placeholder); Gallimimus Sleep and Get up (Missing), Sit (rest) and Rest idle (Placeholder).

### D20. Herd bonds: juvenile companion, keeper introduction, reunion calm
Package: F2.5 part A (companion data, rest and walk), F2.0 (D107 play partner), F2.5 part B with F2.6 (introduction), F2.4 (stress step). Serves: D107, I7 (its own row), D265, D271 (unchanged), D286, D438 (unchanged), D524 (unchanged), D19 beds (N10), D18 part D (this design's part F is a join it hears). Decided (lead, 2026-12-08):
- N8: each juvenile keeps one preferred companion and rests, walks and plays beside it; one saved one-way link per juvenile, no pair table (two may prefer each other; several may prefer one). Adds to the F2.5 herd data and to the D107 partner pick. With N10 (D19 Still open 4, default a): a young rests beside its companion first; that night its D19 Bed is neither written nor counted, and it uses the Bed again when the two are apart.
- N22: once per day, a keeper on the D1 keeper line who hand-feeds two animals of one species near each other moves the newcomer into that herd calmly, as a follower (part F). Adds to F2.5 joining (`JoinGroup`) and gives the D286 hand-feed a second, non-trust effect. Contests then run as decided (BL F2.5 part B, D524). Never changes D438 lists, prey picks or fear rows.
- N23: a young animal's no-cause stress relief is doubled for one stress step (1,200 ticks) after it rejoins an adult of its herd or its owner; never with a predator in sight. Changes D265's "−5 per step with no active cause" for that one step; D271 (which animals have the alone cause) is unchanged.
Still open:
1. N22 "once per day" counts per what? (a) per newcomer animal (a saved stamp on it); (b) per keeper (new saved player data); (c) per herd. Recommendation and default until answered: (a).
2. N22: may an introduction take the newcomer out of another herd? (a) yes: it leaves that herd and joins the fed mate's herd; (b) groupless animals only. Recommendation and default until answered: (a). A groupless animal joins the nearest herd by itself within 40 ticks (`JoinGroup.java:43`), so with (b) the keeper only picks between herds for an animal that has none.
3. N22 "calmly": may the newcomer challenge its new leader at once? (a) yes, by the normal contest margin and cooldown (D524, BL F2.5 part B); (b) no contest from it for one day (24,000 ticks; an absolute end time saved on it, so an unload cannot extend it). Recommendation: (b), no display at the leader on its first day. Until answered: (a), the row as written.
4. N8: should the companion be of similar age? (a) any juvenile of its species (the least growth gap is still preferred); (b) only within 0.15 growth, so a hatchling never prefers a near-grown juvenile. Recommendation: (b). Until answered: (a), `companion.age_gap` 0.5.
5. N23 "rejoins": how long must it be apart first? (a) any lost contact (one full contact sweep, part G); (b) at least 600 ticks, so a short stray does not count. Recommendation: (b). Until answered: (a), `reunion.apart_min_ticks` 0.

**What the plan already has.** `JoinGroup` puts a groupless animal into the nearest group of its species with room every 40 ticks; a leader merges into an outranking group every 200; followers never switch (`JoinGroup.java:19-27, 84-119`). Babies are never group members (`JoinGroup.canBeGrouped`, `JoinGroup.java:121-124`; BL F2.5: young count toward the group only as adults): a bred young follows a parent (`FollowParent`: search 8 × 4 × 8, stop at 3, stop following at 16), a lab hatchling follows an adult it finds within 16 blocks, else stays within 8 of its hatch point (BL F2.1). Leadership changes only through contests (BL F2.5 part B); today `DinoGroup.add` hands the lead to an outranking joiner at once (`DinoGroup.java:187-199`). Growth bands: young ≤ 0.5, adult > 0.75 (BL F2.1); BL F2.5 "Adults join a juvenile's fight" calls the ≤ 0.5 band juvenile, and this design does too. A young has no "alone" stress cause (D271). D107 play: content young chase each other with existing clips.

**In game.** Two Triceratops calves of one clutch follow their mother side by side and lie down together at night; when one grows up the other picks a new friend. A keeper the herd knows feeds a lone Gallimimus and then a member of the main herd beside it: the lone one joins that herd as a follower, and the mates glance at it once. A Velociraptor chick that lost its parents for a minute calms down twice as fast when an adult of its pack comes back, but not while a T. rex is in view.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `Companion` | (target UUID, apartSince long game time or `NEVER`) or none; one-way | saved on the juvenile (NBT `Companion`); server only |
| `pickCursor`, `contactCursor`, `nextCompanionPick` | int, int, long | fields, not saved (first due phased by id) |
| `besideMode` | boolean: walks at its companion's side (part D) | field, not saved |
| `CompanionIndex` per level | target UUID → loaded linkers; ≤ one entry per loaded juvenile | server, not saved; entry made on link or linker load, removed on unlink, linker unload or removal |
| `introducedAt` | long game time; `NEVER` (`Long.MIN_VALUE`) when absent, also in old saves | saved on the animal (NBT `IntroducedAt`) |
| `pendingIntro` per level | player UUID → (animal UUID, species, game time); 1 entry per player | server, not saved; removed on logout, dimension change, level unload |
| `Reunion` | inContact boolean, lastContact long or `NEVER`, separatedSince long or `NEVER`, reunionAt long or `NEVER` (absolute), sweepContact boolean | saved on the young (NBT `Reunion`); absent = all `NEVER`, false |
Every time rule tests `x == NEVER` before it subtracts. Pure rules sit in `CompanionRules`, `IntroductionRules` and `ReunionRules`. Nothing is synced.

**Update.**
```
A. Companion pick (N8). Every pick_interval ticks, first due phased by id, while juvenile a (alive, growth <= 0.5,
   not downed, D12) has no Companion. Visit the next pick_candidates raw entries of a's shared nearby-entity
   memory from pickCursor (BL F2.5: no own entity query); the cursor wraps, so every entry is visited within
   ceil(n / pick_candidates) passes. Candidate c: same species, growth <= 0.5, alive, within pick_radius,
   |growth(a) - growth(c)| <= age_gap (Still open 4). Rank: c's Companion names a; then same herdOf (part G;
   both none counts as same); then least growth gap; then nearest. Write a's link only; CompanionIndex add.
B. Companion end. Same cadence while linked. p = level.getEntity(target) (one hash lookup). a clears its own
   link only (never another animal's field) when: a grows past 0.5; p loaded and (not alive, or growth > 0.5);
   or apart: p not in this level, or farther than together_radius -> apartSince = now if NEVER; inside ->
   apartSince = NEVER; apartSince != NEVER and now - apartSince >= apart_ticks -> clear. On p's death or
   removal (die(), discard), every loaded linker in CompanionIndex[p] clears at once; an unloaded linker
   ends by the apart rule. A dimension change of either side is "not in this level".
C. Rest beside (N8). A young picks its rest spot in D19's `PickBed` step at REST entry (D19 part E). In that
   step, before D19's bed choice, if a's Companion p lies or holds a rest spot within 8 blocks:
   beside points = left, right, front, back of p's facing, centre gap g = (w_a + w_p)/2 + 0.5 (the resting gap,
   herd decisions 4 and 24). The first that has BodyFit.reachY != NaN (D19 reach() for an animal with no herd),
   keeps the resting gap (w + 0.5) from every other lying body, and lies within 16 blocks of a's followed adult
   (FollowParent's line; parent safety first) wins. Walk there at graze speed 0.6; lie down on arrival or at
   D19 part G's 300-tick deadline where it stands. A night beside a companion neither writes nor counts a's Bed (D19 part F). None passes,
   or p has not picked yet: D19's bed choice runs as decided (a's Bed, else a pick within young_radius of
   the parent), and p then comes beside a. Adults have no Companion: herd rest spreads, reserved spots and
   beds are unchanged.
D. Walk beside (N8). Young are not formation members, so travel orders and graze spots are unchanged. Every
   20 ticks (with part G): besideMode = p loaded within 8 blocks, p not in besideMode, and p within 16 blocks of
   a's followed adult. In besideMode a's FollowParent target is p's side point nearest a (left or right of p's
   facing, gap g), re-pathed as FollowParent re-paths; else plain FollowParent. One young per check on the game
   thread, so a mutual or circular set always leaves one on plain follow. A young with no adult to follow (a lab
   hatchling inside its 8-block hatch circle) samples its idle wander target within 6 blocks of p, in that circle.
E. Play partner (N8, D107). When the F2.0 Play act starts for content young y: partner = its Companion if
   within the play radius, content and in IDLE; else the pick as decided. Clips are the Play act's: an act whose
   clip is not Done drops out of the idle pool (BL F2.0), so a model with no Done run does not play; its
   companion bond still rests and walks. Turns, touch swap and parting follow I7 (its own plan row).
F. Introduction (N22). Event: D1 receives an accepted hand-feed result from D6 part A step 6 for player p and
   animal b (a downed owner feed gives none); read after D1's awards for that feed.
   keeperLine(x, p) = D1 known(x, p) >= keeper_known (60), fearNow < keeper_max_fear (10), stress < 20 (D1 part G).
   e = pendingIntro[p]. Match: e exists, now - e.time <= window_ticks, a = e's animal loaded in this level, alive,
   not downed, a != b, same species, distance(a, b) <= pair_radius, keeperLine(a, p) and keeperLine(b, p) now.
     Roles: if b has a group, G = it and n = a (the keeper feeds the newcomer first); else G = a's group, n = b.
     Refuse (no change, no stamp) if G is none, n in G, n.isDinoBaby(), n tame and not D11 ROAM_FREE,
     (n.introducedAt != NEVER and now - n.introducedAt < 24,000) (Still open 1), or G.size() + 1 > G.capacity().
     Else GroupManager.transfer(n, G), one game-thread call: re-checks room, removes n from its old group if any
     (Still open 2), puts n in G as a follower (it never takes the lead in this join; only an absent leader
     triggers the election as today), returns true; any failed check returns false and changes nothing.
     On true only: n.introducedAt = now; pendingIntro[p] cleared; one D18 part D newcomer event. If n led its
     old group, that group loses its leader as when a leader leaves (DinoGroup.remove; a pack runs the decided
     BL F2.5 pack-collapse rules). No trust, fear, familiarity, stress, D438 list, prey pick or threat row is
     written; the two feeds keep their own D1 awards. Contests: as decided (Still open 3).
   Every event that does not complete an introduction sets pendingIntro[p] = (b, species, now), replacing e.
G. Reunion contact (N23). Every 20 ticks, first due phased by id, for a young y (growth <= 0.5). Predators are
   not read here; contact is tracked whatever is in sight.
   herdOf(y) = the group of a present saved parent; else the group of the adult y follows (a lab hatchling,
   BL F2.1); else none.
   kin(e) = alive, same species, growth > 0.75, within near_radius of y, and (in herdOf(y), or a saved parent of
   y while herdOf(y) is none).
   contact = a kin among y's saved parents (UUID lookups), the adult y follows, and the next 8 entries of y's
   nearby-entity memory from contactCursor; or y's owner within near_radius with sees(y, owner) (D10).
   contact: sweepContact = true; if !inContact: inContact = true; if lastContact != NEVER and
     now - separatedSince >= apart_min_ticks (Still open 5): reunionAt = now. Then lastContact = now.
   When contactCursor wraps (a full sweep; each check when the memory is empty): if !sweepContact and
     inContact: inContact = false, separatedSince = now. sweepContact = false.
   A young's first contact after hatch, load of an old save or spawn is no reunion (lastContact NEVER).
H. Stress step (F2.4, cadence 1,200 ticks by id, unchanged; runs after part G in the same tick).
   factor = 1. If reunionAt != NEVER: if now - reunionAt <= calm_ticks and no active cause and
   !predatorInSight(y): factor = relief_factor. reunionAt = NEVER (consumed or expired, never twice).
   No active cause: stress -= stress_relief_per_step x factor, clamped at 0 as decided. An active cause adds
   as decided and the window is used up. Live-bait relief, trust and hunting are unchanged.
   predatorInSight(y), only here: over every entry of y's visible-entity memory, first match ends: e is a
   dinosaur whose prey rule can pick y (D438: prey_preferences holds y's clade and never_attacks does not; or
   the BL F2.4 own-species rule: a starving carnivore of y's species outside y's herd and family), or a mob
   whose attack target is y; and sees(y, e) (D10).
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Companion age gap | 0.5 (any juvenile) | growth fraction | Still open 4 (b) would set 0.15 | N8 as written; 0.15 Nublar's own |
| Pick radius, entries per pass, interval | 16, 8, 200 | blocks, raw entries, ticks | Pairs form within seconds | Nublar's own; interval as `JoinGroup` merges (JoinGroup.java:43); the mod scans up to every known contact, returning early at one that wants company (FriendDrive.java:49-65) |
| Apart limit, together radius | 24,000, 16 | ticks, blocks | A day apart ends the bond | the mod's tie fades over 24,000 ticks (Ties.java:13, CompanyTuning.java:8) |
| Beside gap | (w_a + w_p)/2 + 0.5 | blocks | Lies next to it, not on it | herd decisions 4 and 24 (resting gap) |
| Intro window, pair radius | 200, 8 | ticks, blocks | Two feeds in one visit, side by side | Nublar's own |
| Intro repeat | 24,000, fixed | ticks | Once a day | N22 |
| Contest cooldown (Still open 3 (a)) | 1,200 to 2,400 plan; built draw 1,200 to 2,399 | ticks | A newcomer may challenge after a normal cooldown | BL F2.5 part B; `1200 + nextInt(1200)` (ChallengeGroupLeader.java:46) |
| Keeper line | known 60, fear < 10, stress < 20 | points | Only a real keeper introduces | D1 part G, `keeper_known`, `keeper_max_fear` |
| Reunion near, apart minimum | 8, 0 | blocks, ticks | Still open 5 (b) would set 600 | Nublar's own; the mod counts kin within 16 blocks (Courage.java:34-38) |
| Relief factor, calm window | 2, 1,200 | ×, ticks | −10 instead of −5 for one step | N23; the mod speeds fear decay by 1 + 1.6 × lift, lift ≤ 0.6, so ≤ 1.96 (Courage.java:21-27, KnowTuning.java:68-70) |

**Data and config keys.** No species key. TOML, server; out-of-range values clamp unless stated:
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `companion.age_gap` | double | 0..0.5 | 0.5 | clamp |
| `companion.pick_radius`, `.together_radius` | double | 4..32 | 16, 16 | clamp |
| `companion.pick_candidates`, `.pick_interval_ticks` | int | 1..16, 20..1,200 | 8, 200 | clamp |
| `companion.apart_ticks` | int | 1,200..120,000 | 24,000 | clamp |
| `introduction.window_ticks`, `.pair_radius` | int, double | 20..1,200, 2..16 | 200, 8 | clamp |
| `reunion.near_radius`, `.apart_min_ticks`, `.calm_ticks` | double, int, int | 2..16, 0..6,000, 1,200..2,400 | 8, 0, 1,200 | clamp; calm ≥ one stress step |
| `reunion.relief_factor` | double | 1..4 | 2 | clamp |
The once-per-day repeat (24,000) is the decided value, not a key.

**Tests.** Each asserts the effect first, then the bound.
- Unit `CompanionRules`: a candidate naming a beats a nearer one; same herd beats less gap; less gap beats nearer; age_gap 0.15 refuses 0.16 and takes 0.14; growth 0.50 is a juvenile, 0.51 is not (pick and end); `apartSince` resets inside 16 blocks; 23,999 apart keeps, 24,000 clears.
- GameTest: 1 groupless Gallimimus young alone → no link; 3 young (growth 0.10, 0.12, 0.30) → all three linked within 400 ticks, (0.10, 0.12) mutual, 0.30 points at 0.12; `/projectnublar debug roundtrip` and a chunk unload and reload keep the links.
- GameTest: 8 adults nearer than one young candidate → the young links to it within 2 passes (the ninth entry); raw entries visited ≤ 8 per pass.
- GameTest: A→B, C→B; B dies → A and C clear in that tick and relink (A↔C) within 400 ticks; B grows to 0.51 → A clears at the next check; A unloaded while B links to C, then A reloads → C's link unchanged, A's own link ends by the apart rule; old save with a link to a missing UUID → cleared after 24,000 ticks.
- GameTest, rest: two Triceratops calves of one mother at night → the second lies at a centre gap ≤ g + 0.5 from the first and ≥ the resting gap from every lying body; a third calf linked to the same one lies at another beside point; a calf with a reachable Bed whose companion already lies 5 blocks away lies beside the companion, its Bed unchanged and no failed night counted; when the companion has not picked yet, the calf lies on its Bed and the companion comes beside it; a companion 20 blocks from the second calf's mother → it lies by its mother.
- GameTest, walk: mother walks 40 blocks with two linked calves → for ≥ 80 % of sampled ticks the follower is within g + 1 of its companion's side and within 16 of the mother; a mutual pair → exactly one in besideMode each check.
- GameTest, play (Velociraptor, Nublar model: run and pounce Done): 3 content young, A↔B linked → A and B start the chase together; B at stress 25 → A plays with C; a Sorna-model chick → no Play act starts, its companion still walks beside.
- GameTest, N22: Gallimimus herd G of 5 and herd H of 3; a keeper (known 60, fear 0) feeds n in H, then a G member 4 blocks away within 200 ticks → n is in G in that tick as a follower even with dominance 30 % above G's leader, H keeps 2; the G members within 16 blocks glance at n once (D18); the reverse order (G member first, then n) gives the same; n led H → H elects a new leader as when a leader leaves.
- GameTest, N22 refusals (no join, no stamp, then the second feed is the new pending entry): a stranger by D287; fear 15 for one; stress 25 on the first animal between the feeds; the first animal tamed by its feed (not roam free); a NOT_HUNGRY refusal as second feed (no event); feeds 300 ticks apart; 10 blocks apart; a raptor and a Gallimimus; G full (a T. rex into a T. rex pair, capacity 2); a downed owner feed. A tame on D11 roam free joins.
- GameTest, N22 repeat: a fresh animal and an old save with no `IntroducedAt` → first introduction succeeds; a second keeper on the same n 23,999 ticks later → refused; at 24,000 → succeeds; a roundtrip in between keeps the stamp. Each feed gives exactly its usual D1 award.
- GameTest, N22 no other writes: a lone Velociraptor introduced into a raptor pack of 3 (capacity 6) → it is in the pack; every animal's `prey_preferences`, `never_attacks`, ThreatBook and KeeperBook rows equal before and after (except the feeds' own awards); a raptor pack plus a Gallimimus fed by one keeper → no join.
- Unit `ReunionRules`: relief 5 → 10 inside the window with no cause and no predator; 5 with a predator; 0 change with a cause; window opened at the step tick → used by that step, not the next; never two doubled steps for one window; `NEVER` never subtracted.
- GameTest, N23: a raptor chick at stress 40, no cause, lost contact for one sweep, an adult of its parents' pack comes within 8 blocks → next step −10, the step after −5; a ninth-entry adult of the pack → still found within one sweep; a T. rex visible as the ninth entry at the step → −5; a T. rex behind a wall → −10; an adult of another pack within 8 → no window; its pack adult at 12 blocks → no window; continuous contact → never a window; first contact after spawn → none; a roundtrip between reunion and step → still −10; a tame chick whose owner returns → −10.
- GameTest, cost: 100 Gallimimus, 50 young, 40 of them in one 12-block cluster, spawned in one tick, 24,000 ticks → companion raw visits ≤ 8 per free young per 200 ticks, one hash lookup per linked young per 200 ticks; contact ≤ 8 entries + 4 lookups per young per 20 ticks; worst tick ≤ 2 × the per-check work (id phasing); predator scans only at steps with a window; 0 new packets. Timing measured apart.

**Cost.** Companion: ≤ 8 raw entries per free juvenile per 200 ticks; one hash lookup per linked juvenile per 200 ticks; ≤ one UUID link and one index entry per juvenile (100 animals: ≤ 100 links, ≈ 2 KB saved). Rest: ≤ 4 reach tests per lie-down; walk: one side-point target per 20 ticks. Introduction: event only, one map entry per player. Reunion: 50 young × (8 entries + ≤ 4 lookups) ÷ 20 ticks ≈ 30 checks per tick; one full visible-list scan per consumed window (≤ 1 per young per 1,200 ticks). Nothing grows with the square of the herd.

**Do not copy.**
- The mod picks a friend by scanning up to every known animal on each pass (FriendDrive.java:49-65): here one saved link, picked from ≤ 8 entries a pass.
- The mod's company store is not saved, so a reload resets it (Reservoirs.java:34-40 saves only "Sleep"): here the link is saved.
- The mod lets a tame of the same species soften alarm toward any person within 6 blocks, owner or not (Vouch.java:12-25): here only a keeper on the keeper line, and only herd membership changes.
- The mod's owner feeding warms the tame toward every visible disliked housemate (Knowledge.java:901-903, 1579-1590): here no relation value changes.
- The mod counts kin courage over every visible pack contact each pass (Courage.java:33-44): here ≤ 8 entries a check and one event per reunion.

**Art needed.** No new clip. Rest, lie-down and walk use the clips as decided per species. Play (part E) uses D107's run (Velociraptor: pounce) only where Done: the Velociraptor Nublar model has `run` and `pounce` Done; the Velociraptor Sorna model's `run` and `walk` Need export and it has no `pounce`; the Gallimimus `run` and `move.walk` Need conversion (D345). Until those rows are Done, those young do not play (BL F2.0 idle pool rule) and still walk and rest beside their companion. D18's head look shows the newcomer glance.

### D21. Carrying food and feeding young
Package: F2.4 (sources, head contact, eat path), F2.0 (feeding spots and queue), F2.5 part B (parents and young), F2.1 (carcass pool), F2.3 (drawing the piece at the mouth), F3.3 (feeder gauge). Serves: D6 part H, D57 and D111 (rank, wait order, wait ring, claim times, turn limit, the 30-s alternative: unchanged), D160 (need cooldown: unchanged; it starts only when a meal meets the need), D195 (a take debits the gauge as a bite does), D495 (the filler's credit comes when the piece is eaten), D500 and D343 (mouth points, listener only when needed), P20 (draw line margin), D107 (unchanged), D19 danger places (soft cost, unchanged); reads D18's look writer. F2.7 meat components: unchanged, since a piece never becomes an item. Decided (lead, 2026-12-08):
- N32: an animal that gets no place at a feeder or carcass (it joined the queue) takes one piece at its turn and eats it nearby; a carnivore parent carries a piece to its young from any meat source it may eat from (carcass, carnivore feeder, dropped meat). Changes the BL F2.4 head-contact rule ("Eating and drinking count only when the head touches the food, water or feeder"): the take needs head contact, eating a carried piece does not.
Still open:
1. N32: may young (growth ≤ 0.5) take and carry a piece? (a) yes, as any animal (the row as written); (b) no: a young eats a full turn, since the drawn piece (0.5 block) is larger than a hatchling's head. Recommendation: (b). Until answered: (a), `food_carry.carrier_min_growth` 0.
A dropped piece is a food-piece entity, not an item, so no food or genome value is created: players and hoppers cannot take it (technical default).

**What the plan already has.** Sources in order: dropped items, carcasses, feeders, diet blocks (BL F2.4). A feeder or carcass edge gives spots; a hungry animal that finds every spot claimed joins a queue; within a group higher dominance first, then the longest wait; between groups the longest wait; an eater leaves when full, or after 600 ticks while others wait; a herd member with no spot may use other food after 30 s (BL F2.0 "Feeding together", D57, D111). Plant blocks use block claims and dropped items have no claim, so neither has a queue. A bite takes one item and adds its tier value; a scavenger bite takes one share of the carcass pool (species hunger × growth) into hunger with no item (BL F2.1, F2.4). D6 part H: the feeder keeps portions by item plus one anonymous bucket; an eater debits the oldest portion it may eat. Raw meat from a carcass carries a genome component (BL F2.7). Each young saves its parents' UUIDs (BL F2.5). Activity ladder: AVOID, FIGHT, HUNT, FEED, REST, HERD_TRAVEL, … (BL F2.0 part A). Mouth points per species, with the opening point between the front teeth (D500, BL F2.3). Carrying a carcass or a player needs artist clips (BL "Not in Beta", D516); one small piece at the mouth is no body contact and needs no clip.

**In game.** Six Velociraptors at a two-spot Carnivore Feeder: the leader and the next eat at the tray; each of the others, when its turn comes, snatches one chicken and trots 8 to 12 blocks off to eat it, so the line moves fast. A T. rex mother eats at a Triceratops carcass 30 blocks from her nest, picks up one piece of meat and carries it home; her hatchling looks up, and the meat goes from her mouth to the hatchling, which eats it. A full raptor mother whose chick is hungry walks to the feeder, waits her turn, takes one chicken and brings it. A raptor that a player scares while carrying drops the chicken on the ground.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `CarriedFood` | piece (`FoodPiece`), kind TAKE_AWAY / FOR_YOUNG, phase WALK / OFFER, young UUID or none, deadline long (absolute), offerDeadline long or `NEVER`, repickUsed boolean, eatPoint packed long or none | saved on the carrier (NBT `CarriedFood`); server |
| `FoodPiece` | immutable record: display item id, value float > 0 (hunger units), origin FEEDER / CARCASS / DROPPED, filler UUID or none | inside `CarriedFood` or a `FoodPieceEntity`; no ItemStack, no components |
| `CARRIED_ITEM` | ItemStack of the display item, count 1, no components, built new; EMPTY when none | synced entity data, written on take and on end only |
| `FoodPieceEntity` | (FoodPiece, despawnAt long) | entity, saved; drawn by vanilla `ThrownItemRenderer` (it implements `ItemSupplier`) |
| `YoungIndex` per level | parent UUID → loaded young ids | server, not saved |
`CarryKind`, `PieceOrigin` and `CarryPhase` are enums with an explicit `id` for NBT (never `ordinal()`). Pure rules sit in `FoodCarryRules`. One `FoodCarrier` per animal owns every write; each transition first checks that the holder's `CarriedFood` is still that piece, so a second callback in one tick (death, AVOID, a behaviour stop) finds none and does nothing.

**Update.**
```
A. Piece moves (server, game thread).
   take(a, source): only if a.CarriedFood is none, a alive, not downed (D12). piece = source.takeServing(a),
     one call that debits exactly one serving or nothing (Optional):
     feeder: the D6 part H debit of the oldest portion a may eat, anonymous included (the bite order); value =
       a's bite value of it; display = its item (anonymous: the first item of a's diet tag); filler = the
       feeder's last hand-filler (D495) or none (a hopper fill cleared it).
     carcass: one scavenger share of the pool, as a bite (BL F2.1); value = the share; display = the carcass
       species' raw meat item; filler none.
     dropped meat item (parents only, part C): the ItemEntity's stack shrinks by 1 (discarded at 0); value =
       the item's tier value; display = the item; filler none.
     None: false. Else a.CarriedFood = piece; CARRIED_ITEM = new display stack. A take is not a bite: no eat
     path, no hunger, no cooldown.
   eat(x, piece) by the current holder only (the carrier, or the young at a hand-over, or any animal eating a
     FoodPieceEntity): clear the holder's CarriedFood and CARRIED_ITEM (or discard the entity) first; then x's
     eat path once with piece.value (eat clip where Done; the need cooldown only if this meal meets the need,
     BL F2.4, D160). Origin FEEDER with a filler: one D1 feeder meal for x (D495 +2 to the filler, its
     animal-wide cooldown and care lock), here and nowhere else.
   drop(a): FoodPieceEntity(piece) at a's drop point: a's position + horizontal facing × (w/2 + 0.5), on the
     ground there if BodyFit.reachY reaches it, else a's feet (a hand-off drop: the young's feet).
     addFreshEntity true → clear a.CarriedFood and CARRIED_ITEM. False → a keeps it and retries next tick; in
     the death step the piece is lost with one log line.
   FoodPieceEntity: a dropped-food source for animals (F2.4 source order, first), eaten by eat(); despawns at
   despawnAt = spawn + 6,000; no packet besides vanilla spawn and removal.
B. Take-away turn (N32 part 1). When a freed spot goes to the next queued animal q by the existing order (D57,
   D111), the turn is a TAKE when: q joined the queue (every spot was claimed when it came), q not downed,
   q.CarriedFood none, growth(q) >= carrier_min_growth (Still open 1), and the source holds a serving q may
   eat. Else a full turn. The last waiter takes too. Wait ring, rank, claim expiry, the 30-s alternative and
   leaving the queue beyond 8 blocks are unchanged.
   TAKE: q walks to the spot and claims it as today; on head contact take(q, source) at the bite moment of its
   eat clip (Done species; the Gallimimus and the Velociraptor Sorna model take at contact with no clip, as
   their bites do), then releases the claim at once (the queue picks the next).
   Then `EatCarriedFood` (FEED, ahead of ordinary food seeking): eatPoint = the first of 8 samples on a ring of
   eat_away_min..max blocks round the source with BodyFit.reachY != NaN, outside the wait radius, the spots and
   their walk lanes, inside the herd area for a herd member; samples outside every live D19 danger place are
   tried first, the rest after (places stay a soft cost). None: q's own wait point on the 6-block ring
   (outside spots and lanes by D111). Walk at graze speed 0.6 through the need-walk path budget (D19 route
   cost applies); path refused or failed: eat where it stands if outside the spots and lanes, else at its
   wait point. At the point, or at deadline = take time + take_away_max_ticks: eat(q, piece) where it stands.
   Still hungry: it may queue again, as any eater.
C. Parent carry (N32 part 2). Parent: an adult (growth > 0.75) of a carnivore species (the F2.0 hunting set:
   T. rex, Velociraptor, Dilophosaurus) with own young in YoungIndex. Wanted young y: actual growth <= 0.5,
   alive, same level, within carry_range, hunger <= 0.75 (WANTS or lower), not claiming a spot or queued at
   a source; the hungriest, tie nearest.
   Trigger 1, its own meal: at the end of the parent's turn at a carcass or carnivore feeder (full, or the
     turn limit) with a wanted y: take(parent, source) as its last head contact, then release the spot.
   Trigger 2, provide: every 20 ticks, phased by id, a parent with a wanted y, CarriedFood none, not in AVOID,
     FIGHT or HUNT, on no tame stay or follow order, thirst not URGENT: `ProvideForYoung` (FEED, ahead of
     ordinary food seeking, valid while the parent is full). It goes to the first reachable meat source by
     the F2.4 order: dropped meat → take at head contact; carcass or carnivore feeder → claim or queue as any
     eater (D57, D111); at its turn, hungry → it eats its turn as decided and Trigger 1 takes; full → the turn
     is one take.
   Both: kind FOR_YOUNG, young = y, deadline = now + trip_max_ticks, saved.
   `CarryToYoung` (FEED, ahead of ordinary food seeking): path to y at the need-walk speed; re-path only when
   y moved > 2 blocks, at most once per 20 ticks. On entering 8 blocks of y, and again when that look ends
   while still inside 8: look(y, FOOD, parent, 40) through D18's look writer (y only looks).
   At a box gap <= hand_over_gap: y awake, not in AVOID or FIGHT, hunger <= 0.75 → eat(y, piece) (the
   hand-over). Else phase OFFER, offerDeadline = now + offer_wait_ticks (set once); y able before it →
   hand-over; at it → drop(parent) at y's feet (y finds dropped food first, BL F2.4).
   y gone, grown or full on the way: re-pick once (repickUsed); none → drop(parent). deadline → drop(parent).
   One piece per trip.
D. YoungIndex. The young's saved parent UUIDs are the authority (BL F2.5); parents keep no list. A young adds
   itself under each saved parent on hatch and on load, and removes itself on unload, removal, death,
   dimension change or growth past 0.5. A parent absent at hatch, or a young from an old save, is found once
   both are loaded.
E. Ends (ladder: AVOID, FIGHT, HUNT above FEED; REST, HERD_TRAVEL and below rank lower, so a carrier finishes
   first). AVOID or FIGHT start, D12 downed, death (in the death step, once): drop(a). HUNT start, URGENT thirst,
   a tame stay or follow order: TAKE_AWAY → eat(a, piece) where it stands; FOR_YOUNG → drop(a). Dimension
   change: drop(a) before it leaves.
F. Reload. A loaded CarriedFood sets CARRIED_ITEM and resumes its saved phase with its saved absolute
   deadlines; a load itself never eats or drops. TAKE_AWAY walks on to eatPoint (picked again if none saved).
   FOR_YOUNG resolves y again by UUID: gone or no longer wanted → the one re-pick if unused, else drop. A
   deadline that passed while unloaded fires on the first tick, exactly as live.
G. Drawing (F2.3, client). The render state takes CARRIED_ITEM on extract (a vanilla ItemStackRenderState; the
   renderer never reads the entity). A carried-item layer, last in the F2.2 layer order, draws it at the
   species' D500 opening point from the bone-position listener (added only on frames where the animal
   carries, D343), flat across the mouth line, at item_scale world size, dividing out the pose scale. Shown by
   the D8 band() rule on the 32-block line with the P20 4-block margin: on nearer than 28, off farther than 36.
   A species whose D500 mouth points are not yet measured draws no piece; the carry still works unseen.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Pieces per carrier | 1 | piece | One visible piece, no hoard | N32; the mod refuses a second while carrying (CarryComponent.java:28-33) |
| Serving | one bite: a D6 portion at the eater's bite value, or one scavenger share | hunger units | A take is worth what a bite is; nothing is created | BL F2.1, F2.4; D6 part H |
| Eat-away ring | 8..12 | blocks from the source | Eats in sight, out of the line (wait radius 6) | Nublar's own |
| Take-away limit | 400 | ticks | Never wanders off with it | Nublar's own |
| Carrier growth | ≥ 0 (any) | growth fraction | Still open 1 (b) would set 0.5 | N32 as written |
| Carry range | 48 | blocks | A parent does not cross the map; bred young follow within 16 anyway | Nublar's own; FollowParent stops at 16 (BL F2.1) |
| Hand-over gap, offer wait, trip limit | 1.5, 200, 1,200 | blocks, ticks, ticks | Mouth to mouth; a sleeping young finds it on waking | Nublar's own; gap below the arrival 1.75 + w/2 (BL F2.4) |
| Dropped piece life | 6,000 | ticks | Lasts as a dropped item does | vanilla `ItemEntity.LIFETIME` 6,000 |
| Item draw size | 0.5 | blocks | Readable on a T. rex and a raptor | Nublar's own; the mod draws at scale 1 by default (CarrySpec.java:9) with per-rig overrides, dividing out the pose scale (CarriedItemLayer.java:90-94) |
| Draw line | 32, margin 4 | blocks | No flicker at the line | F2.3 layer line; P20 |

**Data and config keys.** No species key ("carnivore" is the F2.0 hunting set). TOML, server unless stated; out-of-range values clamp unless stated:
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `food_carry.eat_away_min`, `.eat_away_max` | double | 6..24 | 8, 12 | min < max, else both default |
| `food_carry.take_away_max_ticks`, `.offer_wait_ticks`, `.trip_max_ticks` | int | 100..2,400, 20..1,200, 200..6,000 | 400, 200, 1,200 | clamp |
| `food_carry.carrier_min_growth` | double | 0..1 | 0 | clamp; takes when growth ≥ it |
| `food_carry.carry_range`, `.hand_over_gap` | double | 16..96, 0.5..3 | 48, 1.5 | clamp |
| `food_carry.item_scale` (client) | double | 0.25..1 | 0.5 | clamp |

**Tests.** Each asserts the move first, then the bound.
- Unit `FoodCarryRules`: TAKE when queued, including the last waiter and a young at growth 0.3; a leader that found a free spot → full turn; carrier_min_growth 0.5 → growth 0.5 full turn, 0.51 TAKE; parent pick takes the hungriest wanted young; a young at hunger 0.8, queued, or growth 0.51 → not wanted.
- GameTest, feeder: Carnivore Feeder seeded with known portions (≥ 2 full turns + 4 servings, one anonymous portion oldest), 2 spots, 4 raptors at hunger 0.5 → the first two eat full turns; the third and fourth turns are TAKEs: the oldest eligible portion (the anonymous one first) falls by 1 each, the spot is free within the eat clip length + 20 ticks, each eats 8 to 12 blocks away and its hunger rises by exactly one bite value; total debits = bites + takes; the queue order equals the F2.0 order test (leader, rank, wait).
- GameTest, carcass: a dead Triceratops carcass with a known pool, 2 spots, 3 T. rex → the third's TAKE lowers the pool by one share; eaten away, hunger + one share; a pool with 0.3 of a share left → the TAKE carries 0.3 and the pool is empty; no item entity at any time.
- GameTest, conservation: a carrier killed, made to flee (AVOID) and downed in the same tick → exactly 1 FoodPieceEntity, CARRIED_ITEM empty, pool or portions debited once; another animal eats the piece → hunger + value once; a player and a hopper cannot take it; it despawns at 6,000.
- Unit `FoodCarrier` (fake source and spawner): take on a depleted source → false, no field; take while carrying → false, source unchanged; spawner returns false → the carrier keeps the piece and drops on the next call; drop then eat in one tick → the eat finds none.
- GameTest, D495: a feeder filled by hand by player P → a TAKE gives P nothing; the eat gives P +2 once; a drop then another raptor eating it gives +2 once (cooldown permitting); a hopper refill between take and eat → the credit still goes to P (filler of that portion); an unload, reload and eat → +2 once.
- GameTest, parent: a T. rex mother at a carcass 30 blocks from her hungry hatchling → after her meal the pool falls by 1 share, she walks to it, the hatchling looks at her once on entry, eats (hunger + one share), she never holds two; the hatchling asleep → the piece lies at its feet after 200 ticks and it eats it on waking; a full raptor mother with a hungry chick 6 blocks away and a Carnivore Feeder 20 blocks away → she queues, takes one portion and hands it over; a Triceratops parent → never carries.
- GameTest, parent ends: the young dies on the way → re-pick once, else the piece is dropped; a trip blocked for 1,200 ticks → dropped; a mother made to hunt mid-trip → dropped; a TAKE_AWAY raptor ordered to follow → eats where it stands.
- GameTest, save: save, unload the chunk and reload (not only the roundtrip command) mid-walk, mid-offer and after the deadline passed while unloaded → the piece is kept, the phase and deadlines are the saved ones, it is eaten or dropped once, no second debit; a young from an old save and a parent absent at hatch → found after both load.
- GameTest, eat point: all ring samples inside a danger place → it eats at one of them; a pen too small for the ring → it eats at its wait point, never on a spot or lane.
- Fabric client GameTest (hidden desktop): an observer that starts tracking mid-carry sees the piece within one tick; the T. rex's piece is drawn at the opening point within 0.1 block while it walks; a species with unmeasured mouth points draws nothing; at 30 → 37 → 30 blocks the piece goes off once past 36 and back once inside 28; CARRIED_ITEM sync is ≤ 32 bytes and carries no component.
- GameTest, cost: 30 raptors (6 parents with 12 young, 12 others) at 2 carnivore feeders and one carcass for 2,400 ticks, young moving → ≤ 1 path request per carrier per 20 ticks within the BL F2.5 budget; carry entity-data writes = 2 per piece; carry transfers counted apart from vanilla item and feeder updates; debits = bites + takes. Timing measured apart.

**Cost.** Event-driven: a take, eat or hand-over is one step; carriers are at most the queue turnovers plus one per parent with a hungry young, not the herd size. A carrier adds one path per trip, re-paths ≤ 1 per 20 ticks through the existing budgets, ≤ 8 reach tests for the eat point. Parent: one YoungIndex read per 20 ticks (≤ its own young). Network: 2 entity-data changes per piece of ≤ 32 bytes; a dropped piece is one vanilla spawn and one removal. Client: one item draw per carrier inside the draw line.

**Do not copy.**
- The mod moves a whole ground stack into the mouth (CarryComponent.java:32-44): here one serving, debited once from a counted source.
- The mod draws the piece at the head bone or a named carry bone with a default offset and per-rig overrides of offset, angle and scale (CarrySpec.java:8-20, CarriedItemLayer.java:47-62): here the measured D500 opening point per species, with no offset table.
- The mod saves where the piece came from as a victim id, which bars stashing it (CarryComponent.java:51-58, 64-68, 120-128): here no stash and no theft; the piece is eaten, handed over or dropped, and only the feeder filler is kept for D495.

**Art needed.** No new clip or model. The take and eat use each species' eat clip where the Art list marks it Done (T. rex, Velociraptor Nublar model, Dilophosaurus, Triceratops `eat1`; Brachiosaurus `eatingtall2`); the Gallimimus Eat row is Missing and the Velociraptor Sorna `eat` Needs export, so they take and eat with no clip until Done, as their bites do. Walking with a piece uses the walk clip; the Velociraptor Sorna `walk` Needs export and the Gallimimus `move.walk` Needs conversion (D345). The carcass piece draws as the species raw meat item: all six raw meat sprites are Ready to import (Art list, F2.1); until imported the piece draws as vanilla `minecraft:beef`. The D500 mouth points per species are F2.3 measuring work; until a species has them its piece is not drawn.

### D22. Clip aliases, blinking and washable marks
Package: F2.3 (rules 1 and 2), F2.6 with F2.2 (rule 3). Each rule stands alone.
Decided (lead, 2026-12-08):
- N16 (rule 1): a species file may point a named action at another existing clip of that species; a bad name fails the file. No template language. Adds to F2.3 clip selection.
- N17 (rule 2): awake animals near the player blink on rigs that have closed-eye layers; a rig without them never blinks. Moving pupils wait for a movable pupil and are not designed here. New.
- N19 (rule 3): an owner can put a washable mark on an animal. It does not touch DNA or the genetic colour layers and wears off; other players see it (G65a: so another visitor can identify it). The overlay and the applicator are new art. New; Art list need.
Still open (the builder uses each default until answered):
1. (Rule 2) Eyes of an animal lying down awake (F2.0 "Resting"): (a) open, and it blinks like any awake animal (N17 as written); (b) closed, as today's eyelid layer shows while resting (`CommonClientClass.java:109`), no blink. Recommendation and default: (a). A sleeping animal keeps its eyes closed either way.
2. (Rule 3) What washes a mark off? (a) 40 ticks in a row in water (BoD: water only, `paint/paint.json:7-10`); (b) water, or rain on an animal under open sky. Recommendation and default: (a): a keeper's identification mark should not vanish in random weather.
3. (Rule 3) A new mark on a marked animal: (a) it replaces the colour and restarts the time (the same colour is a refresh); (b) it is refused until the old mark is gone. Recommendation and default: (a).
4. (Rule 3) How long does a mark last? (a) 72,000 ticks, 3 in-game days (BoD, `paint/paint.json:3`); (b) 24,000, one day; (c) 168,000, 7 days. Recommendation and default: (a).
5. (Rule 3) Colours: (a) the 16 dye colours; (b) one fixed colour. Recommendation and default: (a).
6. (Rule 3) The applicator: (a) one "Animal Marker" item. Shapeless recipe: 1 stick + 1 white wool + 1 dye → a marker of that dye's colour with 16 uses. Marker + another dye (shapeless) → the same marker in the new colour, uses kept. At 0 uses it breaks. It is also in the mod's creative tab. (b) the same item with unlimited uses. Recommendation and default: (a).
7. (Rule 3) Removal before it wears off: (a) the owner sneak-uses any marker on the animal: the mark goes, no use spent; (b) only water and time. Recommendation and default: (a).

#### 1. Clip alias (N16)
**In game.** A species whose artist made one clip that fits two actions can use it for both with one line of data, for example `"call": "roar"` for a species with a roar clip and no call clip. No code change and no copied clip.

**Today.** `AnimationChoice` gives each action an ordered list of candidate clip names; a species plays the first it has, or a random one of those it has for the variant actions attack, eat, drink and idle, else the action's fallback (`AnimationChoice.java:7-16`). The client asks `DinoAnimationAvailability`; the server reads lengths with `DinoAnimationLengths` from the classpath file (`DinoAnimationLengths.java:23-29`), which F2.1's bake replaces with baked tables per model: length, event and hit ticks, moved bones (BL 3710-3715). F2.0 adds a separate server-picked idle pool (`idle_pool`, BL 3227, 3264-3268).

**Aliasable actions**: every `AnimationChoice` name in lower case (`walk`, `run`, `attack`, `flinch`, `roar`, `call`, `sentry`, `startled`, `idle`, `sit`, `rest`, `swim`, `eat`, `drink`, `get_up`, `dead`) and any action F2.3 adds later (for example limp). An `idle` alias replaces the main idle (the first idle candidate: the one `mainIdleOnly`, the get-up fallback and herd travel play); the variant pick and the F2.0 `idle_pool` keep naming their own clips, and a pool entry may name the same clip.

```
// Species file, new optional key:  "animation_aliases": { "call": "roar" }
load (server, inside SpeciesReloadListener.decodeAll, BL 559): the file fails (D436: built-in file used, the log
  names the file and key) if a key is not an action id; a value is not a string of 1..64 characters; no model of
  this species has the value as a baked clip; or the clip fails the action's bake rules on every model that has it
  (an attack alias needs a `hit` marker and a striking bone, D335).
  Keys are action ids, values are clip names: two namespaces. A value is resolved once and never looked up as a
  key, so {"call": "roar", "roar": "call"} is two direct maps; no chain or loop can exist.
resolve(model, action), per active model (Velociraptor Nublar and Sorna JP3 have different clips, BL 3959-3961):
  the alias, if that model's baked table has the clip and it passes the action's bake rules; else today's
  candidates on that model. Cache (entity type, model id, action) → clip, length, events; a species' entries are
  dropped when its aliases change, all entries on a bake or resource reload.
Server-owned actions (every action the server starts or times: attack, flinch, roar, call, sentry, startled, eat,
  drink, get_up, sit, rest, dead): resolve once at the start. The synced pose state (BL 3681-3684: animation id,
  start tick, loop flag) carries that clip id. Pose, length, server events, hit tick and striking bone all come
  from that one baked clip until the action ends, also across a reload during the action.
Client-chosen loops (walk, run, swim, main idle): the client resolves with the alias map it holds.
sync: SpeciesClipAliasesPayload. At login a full snapshot; the client replaces its whole map (never keeps a
  previous server's). After a reload only the species whose effective map (after any D436 fallback) changed,
  each with its full new map (empty = removed); no packet when nothing changed. Codec: species ≤
  SpeciesSyncPayload.MAX_SPECIES; per species the entity type id and ≤ the AnimationChoice count of entries
  (action id as its lower-case name ≤ 32 characters, clip name ≤ 64); a longer string or a count over the bound
  fails the decode; an unknown action id drops that entry with one log line. Never the enum ordinal.
client: a clip its resources lack (a resource pack) → that action's own candidates, then the fallback, visual
  only: the missing clip's client events do not fire; server events are unchanged. One log line per species.
  The bake hash check on join (BL 3713) keeps its own mismatch rule.
```
- An alias can name only a clip of the same species' models, so BL 3268 ("never play another species' clip") holds.
- Tests: Unit, the codec: an unknown action key, a value on no model, and an attack alias to a real clip with no `hit` marker each fail the file and leave the built-in values; an attack alias to a marked clip loads; `{"call": "roar", "roar": "call"}` loads, and each action resolves to the other's native clip. Unit, per model (fixture bake tables): an alias whose clip only the Nublar Velociraptor model has → that model plays it with its length, the Sorna model plays its own candidate with its own length. GameTest (Brachiosaurus: `call` 4.0432 s = 81 ticks, `roar` 9.5 s = 190 ticks, both Done, Art 1171-1172): first assert the two clip ids differ and their lengths are 81 and 190; with a test pack `"call": "roar"` a call one-shot carries clip id `roar` and lasts 190 ticks; a reload that removes the alias during that call leaves it on `roar` to tick 190; the next call is `call`, 81 ticks, on server and client. Client GameTest: after login the client map equals the server's; a no-op reload sends 0 alias packets; a reload whose Brachiosaurus file breaks (D436, built-in has no alias) sends one packet that removes it; joining a second server with no aliases keeps none; a client resource pack lacking `roar` draws the native call while the server still times 190 ticks.
- Cost: validation once per species per reload; one snapshot per login, a packet per reload only on change; resolution cached; no per-tick work.
- Do not copy: FAUNA chains up to 8 templates and, on a loop or a missing template, logs a problem and loads the rest (`BindingSource.java:49`, `120-140`). Nublar has no templates and fails the file.

#### 2. Blink (N17)
**In game.** A Triceratops or Gallimimus near the player, standing or lying down awake (Still open 1), closes its eyes for a moment every 5 to 20 seconds. A sleeping, collapsed (D12) or dead animal does not blink.

**Which rigs blink.** A rig blinks when the active model, skin set and gender has a wired eyelid layer; the check reads the layer list, so a set blinks as soon as F2.2 wires its eyelids. Wired today: Triceratops Nublar (JP) female and male (Art:893, 906) and Gallimimus JP female and male (Art:1279, 1287) (`CommonClientClass.java:109`, `123`, `149`, `165`). Done, not wired: Velociraptor Nublar female (Art:431, `CommonClientClass.java:72`); the male shares the female file only after the artist confirms (Art:423). Ready to import: Gallimimus JW (Art:1301, 1308), Triceratops Sorna (Art:937, 947), Velociraptor Sorna (Art:472, 482). No eyelids: T. rex (Missing, Art:245-246), Dilophosaurus, Brachiosaurus.

```
// Client only. No server timer, no packet, nothing saved.
// Per animal: BlinkClock {long next, long closedUntil}, owned by that animal's DinoAnimator (one per entity),
// never by the shared renderer, so animals never blink in step.
eyesShut = sleeping (the synced sleep state) || downed (D12) || dead   // eyelid shown, no blink
client tick, for each animal whose layers run this tick (the layer runner's client tick, BL 4253-4260):
  if blink_distance == 0 || no eyelid layer on this model, skin and gender || eyesShut
     || distance to camera > blink_distance: closedUntil = 0; continue
  if restart (D397 rule, BL 4260: first tick in view, a move > 16 blocks in one tick, not stepped > 10 ticks):
       next = now + draw(1..400); closedUntil = 0                // open on the restart tick
  else if now >= next: closedUntil = now + close_ticks; next = now + 100 + draw(0..300)
render state extraction: eyelidVisible = eyesShut || now < closedUntil      (Still open 1 (b) adds: || resting)
draw: reads eyelidVisible only and writes nothing.
```

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Gap between blink starts | 100 to 400 | ticks, uniform | `FaunaDispatcher.java:56-65` (the reset draw: 100 + a draw of 0 to 300) |
| First blink after a restart | 1 to 400 | ticks | Nublar's own: never on the restart tick |
| Eyes closed | 3 | ticks | Nublar's own |
| Distance | 32 | blocks to the camera | Nublar's own |

Keys (client TOML, clamp): `detail.blink_distance_blocks` (int 0..64, 32; 0 = no blinking, checked first), `detail.blink_close_ticks` (int 1..10, 3).
- Tests: Unit, `BlinkClock` with injected draws: restart draw 1 → open on the restart tick, closed on ticks +1 to +3, open on +4; restart draw 400 → first closed tick +400, none before; gap draws 0 and 300 → the next start exactly 100 and 400 ticks after the previous one; the observation window runs from the restart tick to +400 + close_ticks − 1, so it holds the last allowed start and all its closed ticks; blink distance 0 → never closed, also at distance 0; sleeping, downed or dead → eyelid visible and the clock not stepped; two animals with different draws keep separate deadlines; two extractions in one tick give the same bit and leave the clock unchanged. Client GameTest: a Triceratops at 10 blocks, standing and lying down awake, shows its eyelid layer for 3 ticks in a row at least once in 401 ticks; at 40 blocks never; a sleeping Triceratops shows it every tick; a Dilophosaurus never draws an eyelid layer; on the baked and the layered render path after a resource reload; the network log shows no packet from blinking.
- Cost: per animal in view, a few compares per client tick and a draw every 100 to 400 ticks; per frame one bit read; nothing on the server.
- Do not copy: FAUNA runs the timer on the server for every animal and sends the blink as an event (`FaunaDispatcher.java:56-65`, `FaunaBase.java:2931`): Nublar keeps it local to the viewer.

#### 3. Washable mark (N19)
**In game.** An owner uses the marker on their animal: a coloured mark appears on its flank, and every player sees it. It wears off after three in-game days (Still open 4); a swim washes it off sooner (Still open 2). The mark never reaches DNA, eggs, clones or the colour layers.

| State | Type | Lives where |
| --- | --- | --- |
| `markColour` | int, 0 = none, else dye id + 1 | synced entity data (on change only); saved on the animal |
| `markUntil` | long, absolute game time | saved on the animal, server only |
| `wetTicks` | int 0..`wash_ticks` | server field, not saved: a load starts it at 0 (at most one more `wash_ticks` of washing) |

```
use (server, mobInteract with the marker; a click on a body part reaches it once, D434):
  not the animal's owner now (F2.6; after a transfer the former owner is not, D11) → refused, item unchanged,
     action bar "Not your animal".
  sneak → remove (Still open 7): if markColour != 0: clearMark(); no use spent; never applies.
  else → apply (Still open 3): if markColour != colour: markColour = colour (one synced change);
     markUntil = now + duration_ticks; wetTicks = 0; one use spent.
server tick of the animal, only while markColour != 0:
  if now >= markUntil: clearMark()
  else if isInWater() (Still open 2 (b): isInWaterOrRain()): wetTicks += 1; if wetTicks >= wash_ticks: clearMark()
  else wetTicks = 0
load: wetTicks = 0; if markColour != 0 && now >= markUntil: clearMark()     (game time; no D-row governs it)
clearMark(), the only way a mark ends: markColour = 0 (one synced change); markUntil = 0; wetTicks = 0
```
- Render order (rules 2 and 3), on both paths: F2.2's baked path, where `applyRenderLayers` returns at once (`2026-10-08-dino-layer-baking-design.md:69-74`), and the layered fallback. Skin (baked texture or layers) → coat overlays → eyelid overlay → mark overlay → wound marks. Eyelid and mark are overlay passes outside the bake: never in the genome bake key, each with the F2.2 overlay bone mask (BL 3925-3930), cleared on a resource reload, drawn with the same vanilla entity render type as `DinoLayer` (no own shader). No mark pass when markColour == 0 or the layout has no mark texture.
- Not genetic: not in the genome, the sequencer or F1.5 colour layers; eggs, young and clones start unmarked.
- Ships when both art rows are Done; GameTests use a test-only marker and texture.

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Duration | 72,000 | ticks | `paint/paint.json:3` (Still open 4) |
| Wet time to wash | 40 ticks in a row | ticks | `paint/paint.json:7-10`; `PaintComponent.java:94-113` counts every wet tick and resets on a dry one (water only in BoD) |
| Marker uses | 16 | uses | Nublar's own (Still open 6) |

Keys (server TOML, clamp): `marks.duration_ticks` (int 1,200..168,000, 72,000), `marks.wash_ticks` (int 1..200, 40), `marks.wash_in_rain` (bool, false; Still open 2).
- Tests: GameTest, through the real `mobInteract` route: the owner marks a tamed raptor → colour set, one use spent, one synced change; a non-owner's use is refused, item and mark unchanged; a use on a body part spends exactly one use; after a GIVE transfer (D11) the former owner's use is refused and the new owner's works; a sneak-use removes the mark, spends nothing and applies nothing; a same-colour refresh moves `markUntil` and sends 0 colour updates, another colour exactly 1. GameTest, washing: 39 wet ticks, 1 dry, 39 wet → kept; 40 in a row → cleared on the 40th; `wash_ticks` 1 → cleared on the first wet tick; 200 → kept at 199, cleared at 200; a new mark after 30 wet ticks needs a fresh 40; rain in the open → kept by default, cleared with `wash_in_rain` true, kept under a roof. GameTest, time and save: the mark ends on the tick of `markUntil`; saved before and loaded after it → cleared on load; saved after 30 wet ticks → needs a full 40 after the load; remove, save, load, reapply → a new mark with its full time. GameTest: genome bytes equal before and after; an egg of a marked parent hatches unmarked. Fabric client GameTest (the client observes; the owner is a server-side test player): the mark layer shows within 2 ticks of the apply, removal clears it, a client that joins after the apply sees it, on the baked and the layered path after a resource reload. Client check on the first real layout whose art row is Done, apart from the test texture: the mark shows on both flanks and from above, and removal leaves no mark texel.
- Cost: one int synced per animal; per marked animal per tick one long compare and one stored-flag read (rain option: two rain checks); 100 marked animals: 200 such reads per tick, no block read. One synced change per colour change and per clear.
- Do not copy: BoD throws the paint (`paint/paint.json:2`, a paintball item), so any player can mark any animal: here only the owner.

**Art needed.**
- Mark overlay texture, one per model texture layout: Tyrannosaurus, Velociraptor Nublar, Velociraptor Sorna (JP3 model, Needs export), Dilophosaurus, Triceratops, Brachiosaurus JP1, Brachiosaurus JP3 (Needs export), Gallimimus. A white patch the game tints, on both flanks and seen from above, flat, no shine. Every other Beta skin set and gender uses its model's overlay only after the artist confirms it shares that UV layout: T. rex Buck male; the Velociraptor crest and quill sets; Dilophosaurus JPTG and JWD; Triceratops Sorna; Brachiosaurus JW; Gallimimus JW. A set with its own layout needs its own overlay.
- Marker item sprite, 16 × 16, vanilla style, with a white part that the game tints with the dye colour.
- For blinking only, not required: eyelid layers for the JP T. rex (Art:245-246), Dilophosaurus and Brachiosaurus.
